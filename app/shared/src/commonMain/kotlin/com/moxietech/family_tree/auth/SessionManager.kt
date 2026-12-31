package com.moxietech.family_tree.auth

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.URLDecodeException
import io.ktor.http.parameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.TimeSource

/** What the UI needs to know about the sign-in; never carries tokens. */
sealed interface AuthState {
    /** Reading the URL: a callback to finish, or a session to restore. */
    data object Starting : AuthState

    /** The browser is being sent to Keycloak. */
    data object Redirecting : AuthState

    data class SignedOut(val reason: SignedOutReason? = null) : AuthState

    /** [subject] is the ID token's `sub`, used only to tell sessions apart. */
    data class SignedIn(val subject: String) : AuthState
}

enum class SignedOutReason {
    /** The refresh token or Keycloak session ended, or the API stopped accepting the token. */
    SESSION_EXPIRED,

    /** Keycloak returned an error, or the code exchange failed or returned unusable tokens. */
    SIGN_IN_FAILED,

    /** The callback's `state` was missing, repeated or wrong, or the ID token failed its checks. */
    SIGN_IN_NOT_VERIFIED,

    /** The browser refused sessionStorage or Web Crypto, so sign-in can't run safely. */
    BROWSER_UNSUPPORTED,

    /**
     * FT-148: signed out here, but with no ID token to end the Keycloak session, which may
     * still be active: the next sign-in on this device could continue without credentials.
     */
    PROVIDER_SESSION_MAY_REMAIN,
}

/** What Settings sends the person to Keycloak for; [keycloak] is the action's name there (`kc_action`). */
enum class AccountAction(val keycloak: String) {
    /** FT-160. */
    CHANGE_PASSWORD("UPDATE_PASSWORD"),

    /** FT-161: the account's name and email. */
    EDIT_PROFILE("UPDATE_PROFILE"),
}

/** FT-160: how an [AccountAction] ended, once the browser came back from Keycloak. */
enum class AccountActionOutcome {
    CHANGED,

    /** The user cancelled it at Keycloak, or (a profile edit) left it: nothing is said. */
    CANCELLED,

    /** It couldn't start, or Keycloak didn't confirm the change. */
    FAILED,

    /** FT-161: a profile edit may have been saved, but no verified answer says so: the details have to be read again. */
    UNCONFIRMED,
}

data class AccountActionResult(val action: AccountAction, val outcome: AccountActionOutcome)

sealed interface TokenResult {
    data class Token(val value: String, val sessionEpoch: Long) : TokenResult

    /** The session has ended; [SessionManager.state] is now [AuthState.SignedOut]. */
    data object Expired : TokenResult

    /** Keycloak couldn't be reached; the session is kept and the call can be retried. */
    data object Unavailable : TokenResult
}

/** What the API client needs from the session. */
interface AccessTokenSource {
    suspend fun accessToken(): TokenResult

    /** The API answered `401` to [rejected]: refresh once, or end the session. */
    suspend fun onRejected(rejected: TokenResult.Token): TokenResult

    /** The API rejected a freshly refreshed token too: end the session. */
    fun endSession(rejected: TokenResult.Token)
}

/** What the app controller needs from the sign-in. */
interface AuthSession {
    val state: StateFlow<AuthState>

    /** Finishes a sign-in callback, restores a session after reload, or settles on signed out. */
    suspend fun start()

    /** Sends the browser to sign in; [returnRoute] (a URL fragment) is restored afterwards. */
    suspend fun signIn(returnRoute: String)

    fun signOut()

    /** FT-160: how the last account action ended, until [accountActionShown]; gone with its session. */
    val accountAction: StateFlow<AccountActionResult?>

    fun accountActionShown()

    /** FT-161: fetches a new access token, with the account's details as they are now. False if Keycloak didn't answer. */
    suspend fun renew(): Boolean

    /**
     * FT-160: sends the browser to Keycloak's own page for [action] on the signed-in account, unless
     * [wanted] says no by the time it can. The session stays as it is meanwhile. False when it
     * couldn't start and the session goes on; an ended session shows in [state] instead.
     */
    suspend fun openAccountAction(action: AccountAction, returnRoute: String, wanted: () -> Boolean): Boolean
}

/**
 * Browser sign-in against Keycloak with the authorization code flow and PKCE
 * (S256), for the public `family-tree-web` client.
 *
 * - **Request.** [signIn] takes `state`, `nonce` and the code verifier from Web
 *   Crypto randomness and hashes the verifier with Web Crypto. It stores them,
 *   with the route to return to, as one pending record in sessionStorage, then
 *   navigates to Keycloak with `response_mode=fragment`, so the code comes back
 *   in the URL fragment and never reaches a server log or `Referer`.
 * - **Callback.** [start] consumes the pending record once and immediately
 *   replaces the URL, removing every callback parameter. The code is exchanged
 *   only when exactly one `state` matches the record. Anything else (no state,
 *   a wrong or repeated one, a response in the query string) returns to the
 *   tree list with a "couldn't be verified" message.
 * - **Tokens** must be a usable Bearer response (RFC 6749 §5.1). The ID token's
 *   issuer, audience/`azp`, expiry and nonce are checked before the session
 *   exists (OIDC Core §3.1.3.7); a refreshed ID token must also keep the same
 *   subject (§12.2). Tokens live in memory only. A sessionStorage flag lets a
 *   reload ask Keycloak again with `prompt=none`; `login_required` there means
 *   the Keycloak session has ended. FT-020: an app (Android) passes a
 *   [SessionStore] instead, which keeps the refresh token encrypted across
 *   restarts; [start] then restores by refreshing, never with `prompt=none`.
 * - **Expiry.** The access token is refreshed before it expires (in the
 *   background, before calls, and once after an API `401`). After every token
 *   request returns, the response is used only if the same session is still
 *   current, so a sign-out or expiry during the request can't bring the
 *   credentials back.
 * - **Account actions** (FT-160, FT-161) are the same request with Keycloak's `kc_action`, so a
 *   password or a new address is only ever typed at Keycloak. The live session (an app's; a web page is gone
 *   by then) is kept until verified tokens for it replace its own, whatever comes back.
 * - **Sign-out** clears everything locally first, then ends the Keycloak
 *   session at its end-session endpoint with `id_token_hint`.
 *
 * Nothing here logs tokens, codes or claims.
 */
@OptIn(ExperimentalTime::class)
class SessionManager(
    private val config: WebAppConfig,
    private val bridge: BrowserBridge,
    private val http: HttpClient,
    private val scope: CoroutineScope,
    private val clock: () -> Long = monotonicMillis(),
    private val nowSeconds: () -> Long = { Clock.System.now().epochSeconds },
    /**
     * FT-020: an app's persisted session (Android). With one, [start] restores the saved
     * session by refreshing it instead of a silent `prompt=none` redirect, and every
     * installed session is saved and every ended one cleared. Null on the web.
     */
    private val store: SessionStore? = null,
) : AccessTokenSource, AuthSession {

    private val _state = MutableStateFlow<AuthState>(AuthState.Starting)
    override val state: StateFlow<AuthState> = _state.asStateFlow()

    private var session: Session? = null
    private var refreshJob: Job? = null
    private val refreshLock = Mutex()

    /** Bumped whenever a sign-in starts or a session ends, so late responses can tell they're stale. */
    private var epoch = 0L

    private val _accountAction = MutableStateFlow<AccountActionResult?>(null)
    override val accountAction: StateFlow<AccountActionResult?> = _accountAction.asStateFlow()

    /** FT-160: what the browser is open for at Keycloak, until it comes back. */
    private var awaitedAction: AccountAction? = null

    /**
     * FT-160: whether a redirect now can belong to something this session asked for. An app
     * ignores any other one while signed in, as following it would only lose the page, and once
     * signed out, where it is a late one whose request has been dropped.
     */
    val expectsRedirect: Boolean
        get() = (session == null && _state.value !is AuthState.SignedOut) || runCatching { bridge.sessionGet(PENDING_KEY) }.getOrNull() != null

    override suspend fun start() {
        val url = UrlParts(bridge.currentUrl())
        val callback = try {
            callbackOf(url)
        } catch (e: URLDecodeException) {
            val pending = runCatching { takePending(url) }.getOrNull()
            awaitedAction = null
            rejectCallback(url, pending)
            return
        }
        try {
            when {
                callback != null -> completeCallback(url, callback)
                store != null -> restore(store)
                bridge.sessionGet(ACTIVE_KEY) == ACTIVE_VALUE ->
                    authorize(returnRoute = if (url.fragmentIsRoute) url.fragment else "", silent = true)
                else -> _state.value = AuthState.SignedOut()
            }
        } catch (e: BrowserFeatureException) {
            fail(SignedOutReason.BROWSER_UNSUPPORTED)
        }
    }

    override suspend fun signIn(returnRoute: String) = authorize(returnRoute, silent = false)

    /**
     * FT-020: the user came back to the app without finishing sign-in (they closed the
     * browser tab). The pending request is dropped and the sign-in screen shows again; a
     * callback can't arrive for it any more, as the browser only returns through one.
     * Only waiting for the browser ([AuthState.Redirecting]) is abandoned: once a callback
     * is being processed the state is [AuthState.Starting], so a later resume can't cancel
     * a code exchange already under way.
     *
     * FT-160: an account action left that way is dropped too; the session goes on. FT-161: a
     * profile edit left so may have been saved before (at a page asking to confirm the address,
     * say), so it is reported, for the details to be read again.
     */
    fun abandonRedirect() {
        awaitedAction?.let { action ->
            awaitedAction = null
            bridge.sessionRemove(PENDING_KEY)
            if (action == AccountAction.EDIT_PROFILE) _accountAction.value = AccountActionResult(action, AccountActionOutcome.CANCELLED)
            return
        }
        if (_state.value != AuthState.Redirecting) return
        epoch++
        bridge.sessionRemove(PENDING_KEY)
        _state.value = AuthState.SignedOut()
    }

    /**
     * FT-020: restores [store]'s saved session by refreshing it. A fresh token signs in; a
     * refused or expired refresh token clears the store (session expired); Keycloak out of
     * reach keeps the session signed in without an access token, so every API call reports
     * the service unavailable until a refresh (retried in the background) succeeds.
     */
    private suspend fun restore(store: SessionStore) {
        val saved = runCatching { store.load() }.getOrNull()
        if (saved == null) {
            _state.value = AuthState.SignedOut()
            return
        }
        val now = clock()
        val restored = Session(
            epoch = ++epoch,
            accessToken = "",
            accessExpiresAt = now,
            refreshAt = now,
            refreshToken = saved.refreshToken,
            refreshExpiresAt = saved.refreshExpiresAtEpochSeconds?.let { now + (it - nowSeconds()) * 1000 },
            idToken = saved.idToken,
            subject = saved.subject,
            nonce = saved.nonce,
        )
        session = restored
        when (refresh(seen = restored)) {
            is TokenResult.Token -> _state.value = AuthState.SignedIn(saved.subject)
            TokenResult.Unavailable -> if (session === restored) {
                scheduleRefresh(restored)
                _state.value = AuthState.SignedIn(saved.subject)
            }
            // The refresh ended the session (and cleared the store) already.
            TokenResult.Expired -> Unit
        }
    }

    /**
     * Forgets the session in this tab, then ends the Keycloak session. Keycloak
     * shows its own signed-out page, because the realm lists no post-logout
     * redirect URI for `family-tree-web`.
     *
     * FT-148: without an ID token (none, or an empty one kept from a refresh that
     * returned none) there is nothing to name the Keycloak session with, so the
     * user is told it may still be active ([SignedOutReason.PROVIDER_SESSION_MAY_REMAIN])
     * instead of being sent to a logout that can't end it.
     */
    override fun signOut() {
        val idToken = session?.idToken?.takeIf { it.isNotEmpty() }
        clearSession()
        bridge.sessionRemove(PENDING_KEY)
        _state.value = AuthState.SignedOut(if (idToken == null) SignedOutReason.PROVIDER_SESSION_MAY_REMAIN else null)
        if (idToken != null) {
            bridge.navigate(
                URLBuilder(config.endSessionEndpoint).apply {
                    parameters.append("client_id", config.clientId)
                    parameters.append("id_token_hint", idToken)
                }.buildString(),
            )
        }
    }

    override fun accountActionShown() {
        _accountAction.value = null
    }

    override suspend fun renew(): Boolean = session?.let { refresh(it) } is TokenResult.Token

    override suspend fun openAccountAction(action: AccountAction, returnRoute: String, wanted: () -> Boolean): Boolean {
        val seen = session ?: return true
        _accountAction.value = null
        // Asks Keycloak first: out of reach, the browser would only show its own error page; an
        // ended session signs out here, with the usual message.
        when (refresh(seen)) {
            is TokenResult.Token -> Unit
            TokenResult.Unavailable -> return false
            TokenResult.Expired -> return true
        }
        val subject = session?.subject ?: return true
        // Called off meanwhile: a newer request may be under way already, and isn't touched.
        if (!wanted()) return true
        val requestEpoch = ++epoch
        val url = try {
            prepareAuthorization(requestEpoch, returnRoute, silent = false, ActionRequest(action, subject))
        } catch (e: CancellationException) {
            if (epoch == requestEpoch) bridge.sessionRemove(PENDING_KEY)
            throw e
        } catch (e: BrowserFeatureException) {
            if (epoch != requestEpoch) return true
            bridge.sessionRemove(PENDING_KEY)
            return false
        } ?: return true
        if (!wanted()) {
            bridge.sessionRemove(PENDING_KEY)
            return true
        }
        awaitedAction = action
        try {
            bridge.navigate(url)
        } catch (e: Throwable) {
            // No browser to open it in.
            awaitedAction = null
            bridge.sessionRemove(PENDING_KEY)
        }
        // A sheet that couldn't open has reported itself closed already (iOS).
        return awaitedAction != null
    }

    override suspend fun accessToken(): TokenResult {
        val current = session ?: return TokenResult.Expired
        if (clock() < current.refreshAt) return current.credential()
        val refreshed = refresh(seen = current)
        // Keycloak unreachable but the token hasn't expired yet: keep using it.
        if (refreshed == TokenResult.Unavailable && session === current && clock() < current.accessExpiresAt) {
            return current.credential()
        }
        return refreshed
    }

    override suspend fun onRejected(rejected: TokenResult.Token): TokenResult {
        val current = session ?: return TokenResult.Expired
        if (current.epoch != rejected.sessionEpoch) return TokenResult.Expired
        if (current.accessToken != rejected.value) return current.credential()
        return refresh(seen = current)
    }

    override fun endSession(rejected: TokenResult.Token) {
        if (session?.credential() == rejected) expire()
    }

    /** The authorization URL, with its one-time request stored; null when something newer took over meanwhile. */
    private suspend fun prepareAuthorization(requestEpoch: Long, returnRoute: String, silent: Boolean, action: ActionRequest?): String? {
        val verifier = Pkce.randomToken(bridge, Pkce.VERIFIER_BYTES)
        val pending = PendingAuthorization(
            state = Pkce.randomToken(bridge, Pkce.STATE_BYTES),
            codeVerifier = verifier,
            nonce = Pkce.randomToken(bridge, Pkce.STATE_BYTES),
            redirectUri = UrlParts(bridge.currentUrl()).base,
            returnRoute = returnRoute,
            silent = silent,
            action = action,
        )
        val challenge = Pkce.s256Challenge(bridge, verifier)
        if (epoch != requestEpoch) return null
        bridge.sessionSet(PENDING_KEY, json.encodeToString(PendingAuthorization.serializer(), pending))
        return URLBuilder(config.authorizationEndpoint).apply {
            parameters.append("response_type", "code")
            parameters.append("response_mode", "fragment")
            parameters.append("client_id", config.clientId)
            parameters.append("redirect_uri", pending.redirectUri)
            parameters.append("scope", "openid")
            parameters.append("state", pending.state)
            parameters.append("nonce", pending.nonce)
            parameters.append("code_challenge", challenge)
            parameters.append("code_challenge_method", "S256")
            if (silent) parameters.append("prompt", "none")
            if (action != null && action.outcome == null) parameters.append("kc_action", action.action.keycloak)
        }.buildString()
    }

    private suspend fun authorize(returnRoute: String, silent: Boolean, action: ActionRequest? = null) {
        val requestEpoch = ++epoch
        try {
            val url = prepareAuthorization(requestEpoch, returnRoute, silent, action) ?: return
            _state.value = AuthState.Redirecting
            bridge.navigate(url)
        } catch (e: CancellationException) {
            if (epoch == requestEpoch) bridge.sessionRemove(PENDING_KEY)
            throw e
        } catch (e: BrowserFeatureException) {
            if (epoch == requestEpoch) {
                bridge.sessionRemove(PENDING_KEY)
                fail(SignedOutReason.BROWSER_UNSUPPORTED)
            }
        }
    }

    private suspend fun completeCallback(url: UrlParts, callback: Callback) {
        // One-time use: a replayed or forged callback finds nothing to match.
        val pending = takePending(url)
        // FT-020 review: no longer waiting for the browser but finishing its answer, so
        // abandonRedirect (an app resumed again meanwhile) can't cancel the exchange.
        // FT-160: a session still here (a password change on an app) isn't touched by it.
        awaitedAction = null
        if (session == null) _state.value = AuthState.Starting
        val params = callback.parameters
        val states = params.getAll("state").orEmpty()
        val error = params.getAll("error").orEmpty()
        val code = params.getAll("code").orEmpty().singleOrNull()?.takeIf { it.isNotEmpty() }
        // Exactly one matching state, and exactly one code or one error.
        val wellFormed = pending != null && !callback.inQuery && states.size == 1 &&
            constantTimeEquals(pending.state, states.single()) &&
            (if (error.isEmpty()) code != null else error.size == 1)
        if (pending == null || !wellFormed) {
            rejectCallback(url, pending)
            return
        }
        // Only a verified response restores the route it was started from.
        if (pending.returnRoute.isNotEmpty()) bridge.replaceUrl(url.base + "#" + pending.returnRoute)

        // Only what Keycloak says of the action counts; coming back signed in proves no change.
        val outcome = pending.action?.let {
            it.outcome ?: when (params.getAll("kc_action_status").orEmpty().singleOrNull().takeIf { error.isEmpty() }) {
                "success" -> AccountActionOutcome.CHANGED
                "cancelled" -> AccountActionOutcome.CANCELLED
                else -> AccountActionOutcome.FAILED
            }
        }
        if (error.isNotEmpty() && outcome != null && !pending.silent) {
            resumeAfterAction(pending, outcome)
            return
        }
        if (error.isNotEmpty()) {
            val ended = pending.silent && error.single() in SILENT_SIGN_IN_REQUIRED
            fail(if (ended) SignedOutReason.SESSION_EXPIRED else SignedOutReason.SIGN_IN_FAILED)
            return
        }
        if (code == null) return fail(SignedOutReason.SIGN_IN_NOT_VERIFIED)

        val epochAtRequest = epoch
        val result = requestTokens(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to pending.redirectUri,
            "client_id" to config.clientId,
            "code_verifier" to pending.codeVerifier,
        )
        // Signed out or restarted while the exchange ran: drop the response.
        if (epoch != epochAtRequest) return
        val response = (result as? TokenCall.Success)?.response
        if (response == null) {
            if (outcome != null && hasOwnSession) resumeAfterAction(pending, outcome) else fail(SignedOutReason.SIGN_IN_FAILED)
            return
        }
        val claims = response.idToken?.let(IdTokens::parse)
        if (claims == null || !IdTokens.isValid(claims, config, nowSeconds(), pending.nonce, requireNonce = true)) {
            rejectCallback(url, pending)
            return
        }
        // FT-160: new tokens for the account already here go on with its session; someone else
        // who signed in at Keycloak meanwhile gets one of their own, and no word of the change.
        val same = session?.takeIf { it.subject == claims.subject }
        if (session != null && same == null) epoch++
        install(response, previous = same, subject = claims.subject, nonce = pending.nonce)
        report(pending.action, outcome, claims.subject)
        try {
            bridge.sessionSet(ACTIVE_KEY, ACTIVE_VALUE)
        } catch (e: BrowserFeatureException) {
            // Signed in for this page; a reload just won't restore the session.
        }
        _state.value = AuthState.SignedIn(claims.subject)
    }

    /** The one-time request, gone from storage, as the answer's code and state are from the address, whatever happens next. */
    private fun takePending(url: UrlParts): PendingAuthorization? = try {
        bridge.sessionGet(PENDING_KEY)?.let(::decodePending)
    } finally {
        bridge.sessionRemove(PENDING_KEY)
        bridge.replaceUrl(url.base + "#/")
    }

    /** FT-160: an app's session, here or saved, doesn't depend on what a password change brings back. */
    private val hasOwnSession: Boolean get() = session != null || store != null

    /**
     * An answer that can't be read or trusted ends a sign-in, but not the session a password change
     * started from, nor an app's saved one when nothing was asked for (a late answer that started the app).
     */
    private suspend fun rejectCallback(url: UrlParts, pending: PendingAuthorization?) {
        if (pending?.action != null && hasOwnSession) {
            bridge.replaceUrl(url.base + "#" + pending.returnRoute)
            // Nothing in it can be believed, so it may also be the answer to a saved edit (FT-161).
            resumeAfterAction(pending, AccountActionOutcome.CHANGED)
        } else if (session == null) {
            val saved = store?.takeIf { own -> runCatching { own.load() }.getOrNull() != null }
            if (pending == null && saved != null) return restore(saved)
            fail(SignedOutReason.SIGN_IN_NOT_VERIFIED)
        }
    }

    /**
     * FT-160: back from an account action without new tokens: on with the session here, an app's
     * saved one, or (the web) the one Keycloak may still have, asked for silently. Without them
     * nothing says whose account it was (someone else may have signed in at Keycloak), so a
     * change is never confirmed here. A password change is then an error; whether a profile was
     * edited can be found out by reading it (FT-161).
     */
    private suspend fun resumeAfterAction(pending: PendingAuthorization, outcome: AccountActionOutcome) {
        val request = pending.action ?: return
        val known = when {
            outcome != AccountActionOutcome.CHANGED -> outcome
            request.action == AccountAction.EDIT_PROFILE -> AccountActionOutcome.UNCONFIRMED
            else -> AccountActionOutcome.FAILED
        }
        if (session == null) {
            if (store == null) return authorize(pending.returnRoute, silent = true, request.copy(outcome = known))
            restore(store)
        }
        report(request, known, session?.subject)
    }

    /** Only to the account that asked. */
    private fun report(request: ActionRequest?, outcome: AccountActionOutcome?, subject: String?) {
        _accountAction.value = if (request != null && outcome != null && request.subject == subject) AccountActionResult(request.action, outcome) else null
    }

    /** Exchanges the refresh token of [seen]; one refresh at a time. */
    private suspend fun refresh(seen: Session): TokenResult = refreshLock.withLock {
        val current = session ?: return@withLock TokenResult.Expired
        if (current.epoch != seen.epoch) return@withLock TokenResult.Expired
        // Another caller refreshed while this one waited for the lock.
        if (current !== seen) return@withLock current.credential()
        val refreshToken = current.refreshToken
        val refreshExpired = current.refreshExpiresAt?.let { clock() >= it } ?: false
        if (refreshToken == null || refreshExpired) {
            expire()
            return@withLock TokenResult.Expired
        }
        val result = requestTokens(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to config.clientId,
        )
        // Signed out, expired or replaced while the request ran: never install its tokens.
        // FT-160: replaced by newer tokens of the same session, those are the answer.
        if (session !== current) return@withLock session?.takeIf { it.epoch == current.epoch }?.credential() ?: TokenResult.Expired
        when (result) {
            is TokenCall.Success -> {
                val idToken = result.response.idToken
                val idOk = idToken == null || IdTokens.parse(idToken)?.let {
                    IdTokens.isValid(it, config, nowSeconds(), current.nonce, requireNonce = false, current.subject)
                } == true
                if (idOk) {
                    install(result.response, previous = current, subject = current.subject, nonce = current.nonce)
                    TokenResult.Token(result.response.accessToken, current.epoch)
                } else {
                    expire()
                    TokenResult.Expired
                }
            }
            TokenCall.Rejected -> {
                expire()
                TokenResult.Expired
            }
            TokenCall.Unavailable -> TokenResult.Unavailable
        }
    }

    private fun install(response: TokenResponse, previous: Session?, subject: String, nonce: String) {
        val now = clock()
        val lifetime = response.expiresIn * 1000
        // Refresh ahead of expiry, but for very short lifetimes no earlier than halfway.
        val lead = minOf(REFRESH_SKEW_MS, lifetime / 2)
        val next = Session(
            epoch = previous?.epoch ?: epoch,
            accessToken = response.accessToken,
            accessExpiresAt = now + lifetime,
            refreshAt = now + lifetime - lead,
            refreshToken = response.refreshToken ?: previous?.refreshToken,
            // Keycloak reports 0 for tokens without an idle limit.
            refreshExpiresAt = when {
                response.refreshExpiresIn != null && response.refreshExpiresIn > 0 -> now + response.refreshExpiresIn * 1000
                response.refreshToken == null -> previous?.refreshExpiresAt
                else -> null
            },
            idToken = response.idToken ?: previous?.idToken.orEmpty(),
            subject = subject,
            nonce = nonce,
        )
        session = next
        persist(next, now)
        scheduleRefresh(next)
    }

    /** FT-020: saves [current] for the next start (an app with a [store]); best effort. */
    private fun persist(current: Session, now: Long) {
        val target = store ?: return
        val refreshToken = current.refreshToken
        runCatching {
            if (refreshToken == null) {
                target.clear()
            } else {
                target.save(
                    StoredSession(
                        refreshToken = refreshToken,
                        idToken = current.idToken,
                        subject = current.subject,
                        nonce = current.nonce,
                        refreshExpiresAtEpochSeconds = current.refreshExpiresAt?.let { nowSeconds() + (it - now) / 1000 },
                    ),
                )
            }
        }
    }

    /** Refreshes ahead of expiry so an idle tab notices an ended session and drops its data. */
    private fun scheduleRefresh(target: Session) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            delay((target.refreshAt - clock()).coerceAtLeast(MIN_REFRESH_DELAY_MS))
            while (session === target) {
                if (refresh(seen = target) != TokenResult.Unavailable) break
                delay(RETRY_DELAY_MS)
            }
        }
    }

    private fun expire() {
        clearSession()
        // FT-160: with its session ended, a password change still open in the browser can't bring it back.
        bridge.sessionRemove(PENDING_KEY)
        _state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
    }

    private fun fail(reason: SignedOutReason) {
        clearSession()
        _state.value = AuthState.SignedOut(reason)
    }

    private fun clearSession() {
        epoch++
        session = null
        awaitedAction = null
        _accountAction.value = null
        refreshJob?.cancel()
        refreshJob = null
        bridge.sessionRemove(ACTIVE_KEY)
        // FT-020: an ended session never comes back after a restart.
        runCatching { store?.clear() }
    }

    private suspend fun requestTokens(vararg form: Pair<String, String>): TokenCall {
        val response = try {
            http.submitForm(
                url = config.tokenEndpoint,
                formParameters = parameters { form.forEach { (name, value) -> append(name, value) } },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Network failure. The cause isn't logged: it may quote the request.
            return TokenCall.Unavailable
        }
        val status = response.status.value
        return when {
            status in 200..299 -> {
                val decoded = try {
                    json.decodeFromString(TokenResponse.serializer(), response.bodyAsText())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    null
                }
                if (decoded != null && decoded.isUsable()) TokenCall.Success(decoded) else TokenCall.Rejected
            }
            status == 400 || status == 401 -> TokenCall.Rejected
            else -> TokenCall.Unavailable
        }
    }

    private fun decodePending(text: String): PendingAuthorization? =
        try {
            json.decodeFromString(PendingAuthorization.serializer(), text)
        } catch (e: Exception) {
            null
        }

    private class Session(
        val epoch: Long,
        val accessToken: String,
        val accessExpiresAt: Long,
        val refreshAt: Long,
        val refreshToken: String?,
        val refreshExpiresAt: Long?,
        val idToken: String,
        val subject: String,
        val nonce: String,
    ) {
        fun credential() = TokenResult.Token(accessToken, epoch)
    }

    private sealed interface TokenCall {
        class Success(val response: TokenResponse) : TokenCall

        /** Refused (400/401) or a 2xx without usable tokens. */
        data object Rejected : TokenCall

        data object Unavailable : TokenCall
    }

    /** Authorization response parameters, from the fragment (requested) or the query (never requested). */
    internal class Callback(val parameters: Parameters, val inQuery: Boolean)

    companion object {
        internal const val PENDING_KEY = "family-tree.oidc.pending"
        internal const val ACTIVE_KEY = "family-tree.oidc.active"
        private const val ACTIVE_VALUE = "1"

        /** Refresh this long before the access token's expiry (or halfway, for shorter lifetimes). */
        internal const val REFRESH_SKEW_MS = 30_000L
        private const val MIN_REFRESH_DELAY_MS = 1_000L
        private const val RETRY_DELAY_MS = 30_000L

        private val CALLBACK_KEYS = listOf("code", "state", "error")

        /** `prompt=none` errors meaning "the Keycloak session is gone, sign in again". */
        private val SILENT_SIGN_IN_REQUIRED = setOf(
            "login_required", "interaction_required", "consent_required", "account_selection_required",
        )

        private val json = Json { ignoreUnknownKeys = true }

        internal fun callbackOf(url: UrlParts): Callback? {
            if (!url.fragmentIsRoute) {
                val fragment = url.fragmentParameters
                if (CALLBACK_KEYS.any { it in fragment.names() }) return Callback(fragment, inQuery = false)
            }
            val query = url.queryParameters
            return if (CALLBACK_KEYS.any { it in query.names() }) Callback(query, inQuery = true) else null
        }

        fun monotonicMillis(): () -> Long {
            val start = TimeSource.Monotonic.markNow()
            return { start.elapsedNow().inWholeMilliseconds }
        }
    }
}

/** The one-time sign-in request kept in sessionStorage between the redirect and the callback. */
@Serializable
internal data class PendingAuthorization(
    val state: String,
    val codeVerifier: String,
    val nonce: String,
    val redirectUri: String,
    val returnRoute: String,
    val silent: Boolean,
    /** FT-160: this request is an account action, or the silent sign-in after one. */
    val action: ActionRequest? = null,
)

/** FT-160: what the account ([subject]) asked for; [outcome] once Keycloak has answered. */
@Serializable
internal data class ActionRequest(val action: AccountAction, val subject: String, val outcome: AccountActionOutcome? = null)
