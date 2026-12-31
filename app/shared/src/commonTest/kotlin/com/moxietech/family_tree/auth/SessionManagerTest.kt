package com.moxietech.family_tree.auth

import com.moxietech.family_tree.FakeBridge
import com.moxietech.family_tree.RFC7636_CHALLENGE
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionManagerTest {

    private val config = WebAppConfig(issuer = TEST_ISSUER, clientId = TEST_CLIENT)

    /** Records token-endpoint calls and answers with the next queued response, optionally after a gate. */
    private class TokenEndpoint {
        val calls = mutableListOf<Parameters>()
        val responses = ArrayDeque<Pair<HttpStatusCode, String>>()
        var gate: CompletableDeferred<Unit>? = null
        val entered = CompletableDeferred<Unit>()

        /** FT-134: thrown by the engine instead of answering, as the web engines report a refused fetch. */
        var refusal: Throwable? = null

        val client = HttpClient(
            MockEngine { request ->
                refusal?.let { throw it }
                calls += (request.body as FormDataContent).formData
                gate?.let {
                    entered.complete(Unit)
                    it.await()
                }
                val (status, body) = responses.removeFirst()
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        )
    }

    private var now = 0L
    private val bridge = FakeBridge()
    private val endpoint = TokenEndpoint()

    // The background refresh runs on a scheduler these tests never advance.
    private val idleScope = CoroutineScope(StandardTestDispatcher(TestCoroutineScheduler()))
    private val session = newSession()

    private fun newSession() =
        SessionManager(config, bridge, endpoint.client, idleScope, clock = { now }, nowSeconds = { TEST_NOW })

    private fun pending(): PendingAuthorization =
        Json.decodeFromString(PendingAuthorization.serializer(), bridge.storage.getValue(SessionManager.PENDING_KEY))

    /** The default ID token is a refresh-style one: no nonce, same subject. */
    private fun tokens(
        access: String,
        idToken: String = testJwt(idTokenPayload(nonce = null)),
        refresh: String = "refresh-1",
        expiresIn: Long = 300,
    ) = """{"access_token":"$access","token_type":"Bearer","expires_in":$expiresIn,"refresh_token":"$refresh",""" +
        """"refresh_expires_in":1800,"id_token":"$idToken"}"""

    /** The pending request's nonce, put into the ID token Keycloak would return. */
    private fun idTokenFor(request: PendingAuthorization, payload: (String) -> String = { idTokenPayload(nonce = it) }) =
        testJwt(payload(request.nonce))

    /** Signs in from [route] and lands on the fragment callback with Keycloak's code. */
    private suspend fun signInFrom(route: String = "/trees/t1", expiresIn: Long = 300) {
        bridge.url = "http://localhost:3000/#$route"
        session.signIn(route)
        val request = pending()
        endpoint.responses += HttpStatusCode.OK to tokens("access-1", idTokenFor(request), expiresIn = expiresIn)
        bridge.url = "http://localhost:3000/#state=${request.state}&session_state=x&iss=y&code=code-1"
        session.start()
    }

    private fun assertNoSecretsInUrls() {
        assertFalse(bridge.replacedUrls.any { "code=" in it || "state=" in it }, bridge.replacedUrls.toString())
        assertFalse("code=" in bridge.url || "state=" in bridge.url, bridge.url)
    }

    @Test
    fun signInSendsAWebCryptoS256ChallengeInFragmentMode() = runTest {
        bridge.url = "http://localhost:3000/#/trees/t1"
        session.signIn("/trees/t1")

        val request = pending()
        val sent = UrlParts(bridge.navigations.single())
        val query = sent.queryParameters
        assertEquals(config.authorizationEndpoint, sent.base)
        assertEquals("code", query["response_type"])
        assertEquals("fragment", query["response_mode"])
        assertEquals(TEST_CLIENT, query["client_id"])
        assertEquals("http://localhost:3000/", query["redirect_uri"])
        assertEquals("openid", query["scope"])
        assertEquals("S256", query["code_challenge_method"])
        assertEquals(RFC7636_CHALLENGE, query["code_challenge"])
        assertEquals(listOf(request.codeVerifier), bridge.digestInputs, "Web Crypto hashes the verifier")
        assertEquals(request.state, query["state"])
        assertEquals(request.nonce, query["nonce"])
        assertNull(query["prompt"])
        assertFalse(request.codeVerifier in bridge.navigations.single(), "the verifier must not leave the tab")
        assertEquals(43, request.codeVerifier.length)
        assertEquals("/trees/t1", request.returnRoute)
        assertEquals(AuthState.Redirecting, session.state.value)
    }

    @Test
    fun callbackWithMatchingStateExchangesTheCodeAndRestoresTheRoute() = runTest {
        signInFrom("/trees/t1")

        val form = endpoint.calls.single()
        assertEquals("authorization_code", form["grant_type"])
        assertEquals("code-1", form["code"])
        assertEquals("http://localhost:3000/", form["redirect_uri"])
        assertEquals(TEST_CLIENT, form["client_id"])
        assertEquals(43, form["code_verifier"]!!.length)
        assertNull(form["client_secret"])

        assertEquals(AuthState.SignedIn("user-1"), session.state.value)
        assertEquals("http://localhost:3000/#/trees/t1", bridge.url)
        assertNoSecretsInUrls()
        assertNull(bridge.storage[SessionManager.PENDING_KEY])
        // Only the signed-in flag is stored; tokens stay in memory.
        assertEquals(setOf(SessionManager.ACTIVE_KEY), bridge.storage.keys)
        assertFalse(bridge.storage.values.any { "access-1" in it || "refresh-1" in it })
        assertEquals(TokenResult.Token("access-1", 1), session.accessToken())
    }

    /**
     * A rejected callback never exchanges the code, strips it, and opens the tree
     * list. [callbackUrl] gets the genuine pending state.
     */
    private suspend fun assertRejectedCallback(callbackUrl: (String) -> String) {
        bridge.url = "http://localhost:3000/#/trees/t1"
        session.signIn("/trees/t1")
        bridge.url = callbackUrl(pending().state)
        session.start()

        assertTrue(endpoint.calls.isEmpty(), "no token request")
        assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_NOT_VERIFIED), session.state.value)
        assertEquals("http://localhost:3000/#/", bridge.url)
        assertNoSecretsInUrls()
        assertNull(bridge.storage[SessionManager.PENDING_KEY], "the one-time request is consumed")
        assertEquals(TokenResult.Expired, session.accessToken())
    }

    @Test
    fun callbackWithoutStateIsRejected() = runTest {
        assertRejectedCallback { "http://localhost:3000/#code=code-1&session_state=x" }
    }

    @Test
    fun callbackWithAnotherStateIsRejected() = runTest {
        assertRejectedCallback { "http://localhost:3000/#state=forged&code=code-1" }
    }

    @Test
    fun callbackRepeatingTheGenuineStateIsRejected() = runTest {
        assertRejectedCallback { state -> "http://localhost:3000/#state=$state&state=$state&code=code-1" }
    }

    @Test
    fun callbackWithTwoCodesIsRejected() = runTest {
        assertRejectedCallback { state -> "http://localhost:3000/#state=$state&code=a&code=b" }
    }

    @Test
    fun callbackInTheQueryStringIsRejectedAndStripped() = runTest {
        bridge.url = "http://localhost:3000/#/"
        session.signIn("/")
        val state = pending().state
        bridge.url = "http://localhost:3000/?state=$state&code=code-1#/trees/t1"
        session.start()

        assertTrue(endpoint.calls.isEmpty())
        assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_NOT_VERIFIED), session.state.value)
        assertEquals("http://localhost:3000/#/", bridge.url)
        assertNoSecretsInUrls()
    }

    @Test
    fun replayedCallbackFindsNoPendingRequest() = runTest {
        signInFrom()
        val second = newSession()
        bridge.url = "http://localhost:3000/#state=anything&code=code-1"
        second.start()

        assertEquals(1, endpoint.calls.size)
        assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_NOT_VERIFIED), second.state.value)
    }

    /** Completes a sign-in whose ID token is built from [payload] (given the request nonce). */
    private suspend fun signInWithIdToken(payload: (String) -> String) {
        session.signIn("/")
        val request = pending()
        endpoint.responses += HttpStatusCode.OK to tokens("access-1", idTokenFor(request, payload))
        bridge.url = "http://localhost:3000/#state=${request.state}&code=code-1"
        session.start()
    }

    @Test
    fun idTokenFailingOidcChecksIsRejected() = runTest {
        val cases = listOf<(String) -> String>(
            { idTokenPayload(nonce = "other") },
            { idTokenPayload(nonce = null) },
            { idTokenPayload(nonce = it, iss = "http://localhost:8081/realms/other") },
            { idTokenPayload(nonce = it, aud = "\"family-tree-server\"") },
            { idTokenPayload(nonce = it, exp = TEST_NOW - 3600) },
        )
        for (payload in cases) {
            signInWithIdToken(payload)
            assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_NOT_VERIFIED), session.state.value)
            assertEquals(TokenResult.Expired, session.accessToken())
            assertNull(bridge.storage[SessionManager.ACTIVE_KEY])
        }
    }

    @Test
    fun unusableOrFailedCodeExchangeIsASignInFailure() = runTest {
        val bodies = listOf(
            HttpStatusCode.BadRequest to """{"error":"invalid_grant"}""",
            HttpStatusCode.OK to """{"access_token":"","token_type":"Bearer","expires_in":300}""",
            HttpStatusCode.OK to """{"access_token":"a","token_type":"Bearer","expires_in":0}""",
            HttpStatusCode.OK to "not json",
        )
        for (reply in bodies) {
            session.signIn("/")
            val request = pending()
            endpoint.responses += reply
            bridge.url = "http://localhost:3000/#state=${request.state}&code=code-1"
            session.start()
            assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_FAILED), session.state.value, reply.second)
        }
    }

    @Test
    fun blockedCryptoOrStorageShowsARecoverableError() = runTest {
        bridge.cryptoBlocked = true
        session.signIn("/")
        assertEquals(AuthState.SignedOut(SignedOutReason.BROWSER_UNSUPPORTED), session.state.value)
        assertTrue(bridge.navigations.isEmpty())
        assertNull(bridge.storage[SessionManager.PENDING_KEY])

        bridge.cryptoBlocked = false
        bridge.storageBlocked = true
        session.signIn("/")
        assertEquals(AuthState.SignedOut(SignedOutReason.BROWSER_UNSUPPORTED), session.state.value)
        assertTrue(bridge.navigations.isEmpty())

        bridge.url = "http://localhost:3000/#state=s&code=code-1"
        session.start()
        assertEquals(AuthState.SignedOut(SignedOutReason.BROWSER_UNSUPPORTED), session.state.value)
        assertNoSecretsInUrls()
        assertTrue(endpoint.calls.isEmpty())
    }

    @Test
    fun reloadWhileSignedInAsksKeycloakSilentlyForTheSameRoute() = runTest {
        bridge.storage[SessionManager.ACTIVE_KEY] = "1"
        bridge.url = "http://localhost:3000/#/trees/t1?view=ancestors"
        session.start()

        val sent = UrlParts(bridge.navigations.single())
        assertEquals("none", sent.queryParameters["prompt"])
        assertEquals("/trees/t1?view=ancestors", pending().returnRoute)
        assertTrue(pending().silent)
        assertEquals(AuthState.Redirecting, session.state.value)
    }

    @Test
    fun firstVisitDoesNotRedirect() = runTest {
        session.start()

        assertTrue(bridge.navigations.isEmpty())
        assertEquals(AuthState.SignedOut(), session.state.value)
    }

    @Test
    fun endedKeycloakSessionOnReloadShowsAnExpiredSession() = runTest {
        bridge.storage[SessionManager.ACTIVE_KEY] = "1"
        bridge.url = "http://localhost:3000/#/trees/t1"
        session.start()
        val request = pending()
        bridge.url = "http://localhost:3000/#error=login_required&state=${request.state}"
        session.start()

        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), session.state.value)
        assertNull(bridge.storage[SessionManager.ACTIVE_KEY])
        assertEquals("http://localhost:3000/#/trees/t1", bridge.url)
        assertTrue(endpoint.calls.isEmpty())
    }

    @Test
    fun expiringAccessTokenIsRefreshed() = runTest {
        signInFrom()
        now += 300_000 - SessionManager.REFRESH_SKEW_MS
        endpoint.responses += HttpStatusCode.OK to tokens("access-2", refresh = "refresh-2")

        assertEquals(TokenResult.Token("access-2", 1), session.accessToken())
        val form = endpoint.calls.last()
        assertEquals("refresh_token", form["grant_type"])
        assertEquals("refresh-1", form["refresh_token"])
        assertEquals(TokenResult.Token("access-2", 1), session.accessToken())
        assertEquals(2, endpoint.calls.size)
    }

    @Test
    fun shortLifetimeRefreshesHalfwayInsteadOfImmediately() = runTest {
        signInFrom(expiresIn = 1)

        now = 400
        assertEquals(TokenResult.Token("access-1", 1), session.accessToken())
        assertEquals(1, endpoint.calls.size, "no refresh while more than half the lifetime is left")

        now = 600
        endpoint.responses += HttpStatusCode.OK to tokens("access-2", expiresIn = 1)
        assertEquals(TokenResult.Token("access-2", 1), session.accessToken())
    }

    @Test
    fun refreshedIdTokenForAnotherSubjectEndsTheSession() = runTest {
        signInFrom()
        endpoint.responses += HttpStatusCode.OK to tokens("access-2", testJwt(idTokenPayload(sub = "user-2", nonce = null)))

        assertEquals(TokenResult.Expired, session.onRejected(TokenResult.Token("access-1", 1)))
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), session.state.value)
    }

    @Test
    fun unusableRefreshResponseEndsTheSession() = runTest {
        signInFrom()
        endpoint.responses += HttpStatusCode.OK to """{"access_token":" ","token_type":"Bearer","expires_in":300}"""

        assertEquals(TokenResult.Expired, session.onRejected(TokenResult.Token("access-1", 1)))
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), session.state.value)
    }

    /** Starts a refresh, ends the session while the token request is in flight, then lets it finish. */
    private suspend fun kotlinx.coroutines.test.TestScope.refreshInFlightThen(endSession: () -> Unit): TokenResult {
        signInFrom()
        endpoint.gate = CompletableDeferred()
        endpoint.responses += HttpStatusCode.OK to tokens("access-2", refresh = "refresh-2")
        val refresh = async { session.onRejected(TokenResult.Token("access-1", 1)) }
        endpoint.entered.await()
        endSession()
        endpoint.gate!!.complete(Unit)
        return refresh.await()
    }

    @Test
    fun refreshFinishingAfterSignOutDoesNotRestoreTheSession() = runTest {
        val result = refreshInFlightThen { session.signOut() }

        assertEquals(TokenResult.Expired, result)
        assertEquals(AuthState.SignedOut(), session.state.value)
        assertEquals(TokenResult.Expired, session.accessToken())
        assertTrue(bridge.storage.isEmpty())
    }

    @Test
    fun refreshFinishingAfterExpiryDoesNotRestoreTheSession() = runTest {
        val result = refreshInFlightThen { session.endSession(TokenResult.Token("access-1", 1)) }

        assertEquals(TokenResult.Expired, result)
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), session.state.value)
        assertEquals(TokenResult.Expired, session.accessToken())
        assertNull(bridge.storage[SessionManager.ACTIVE_KEY])
    }

    @Test
    fun malformedCallbackIsRemovedBeforeAnyTokenRequest() = runTest {
        session.signIn("/")
        bridge.url = "http://localhost:3000/#state=%GG&code=code-1"
        session.start()

        assertTrue(endpoint.calls.isEmpty())
        assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_NOT_VERIFIED), session.state.value)
        assertNull(bridge.storage[SessionManager.PENDING_KEY])
        assertNoSecretsInUrls()
    }

    @Test
    fun staleUnauthorizedResponseCannotUseOrExpireAReplacementSession() = runTest {
        signInFrom()
        val stale = assertIs<TokenResult.Token>(session.accessToken())
        session.signOut()
        signInFrom()
        val current = assertIs<TokenResult.Token>(session.accessToken())
        val exchanges = endpoint.calls.size

        assertEquals(TokenResult.Expired, session.onRejected(stale))
        session.endSession(stale)
        assertEquals(current, session.accessToken())
        assertEquals(exchanges, endpoint.calls.size)
    }

    @Test
    fun rejectedRefreshEndsTheSession() = runTest {
        signInFrom()
        endpoint.responses += HttpStatusCode.BadRequest to """{"error":"invalid_grant"}"""

        assertEquals(TokenResult.Expired, session.onRejected(TokenResult.Token("access-1", 1)))
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), session.state.value)
        assertNull(bridge.storage[SessionManager.ACTIVE_KEY])
        assertEquals(TokenResult.Expired, session.accessToken())
    }

    @Test
    fun unreachableKeycloakKeepsTheSession() = runTest {
        signInFrom()
        endpoint.responses += HttpStatusCode.ServiceUnavailable to ""

        assertEquals(TokenResult.Unavailable, session.onRejected(TokenResult.Token("access-1", 1)))
        assertIs<AuthState.SignedIn>(session.state.value)
    }

    @Test
    fun aRefusedFetchToKeycloakIsUnavailableAndKeepsTheSession() = runTest {
        // FT-134: Ktor's JS and Wasm engines report "Failed to fetch" as kotlin.Error, not an Exception.
        signInFrom()
        endpoint.refusal = Error("Fail to fetch")

        assertEquals(TokenResult.Unavailable, session.onRejected(TokenResult.Token("access-1", 1)))
        assertIs<AuthState.SignedIn>(session.state.value)
    }

    @Test
    fun refreshTokenPastItsLifetimeEndsTheSessionWithoutARequest() = runTest {
        signInFrom()
        now += 1_800_000

        assertEquals(TokenResult.Expired, session.accessToken())
        assertEquals(1, endpoint.calls.size)
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), session.state.value)
    }

    // --- FT-020: an app's persisted session -----------------------------------------------

    private class MemoryStore(var saved: StoredSession? = null) : SessionStore {
        var clears = 0

        override fun load() = saved

        override fun save(session: StoredSession) {
            saved = session
        }

        override fun clear() {
            clears++
            saved = null
        }
    }

    private fun appSession(store: SessionStore) =
        SessionManager(config, bridge, endpoint.client, idleScope, clock = { now }, nowSeconds = { TEST_NOW }, store = store)

    private val stored = StoredSession("refresh-saved", testJwt(idTokenPayload(nonce = null)), "user-1", "nonce-1", TEST_NOW + 1800)

    @Test
    fun anAppSavesTheRefreshTokenButNeverTheAccessToken() = runTest {
        val store = MemoryStore()
        val app = appSession(store)
        bridge.url = "http://localhost:3000/#/trees/t1"
        app.signIn("/trees/t1")
        val request = pending()
        endpoint.responses += HttpStatusCode.OK to tokens("access-1", idTokenFor(request))
        bridge.url = "http://localhost:3000/#state=${request.state}&code=code-1"
        app.start()

        assertEquals(AuthState.SignedIn("user-1"), app.state.value)
        val saved = store.saved!!
        assertEquals(listOf("refresh-1", "user-1", request.nonce), listOf(saved.refreshToken, saved.subject, saved.nonce))
        assertEquals(TEST_NOW + 1800, saved.refreshExpiresAtEpochSeconds)
        assertFalse("access-1" in saved.toString())

        app.signOut()
        assertNull(store.saved, "sign-out forgets the saved session")
    }

    @Test
    fun anAppRestoresItsSavedSessionByRefreshingWithoutARedirect() = runTest {
        val store = MemoryStore(stored)
        bridge.storage[SessionManager.ACTIVE_KEY] = "1"
        val app = appSession(store)
        endpoint.responses += HttpStatusCode.OK to tokens("access-2", refresh = "refresh-2")
        app.start()

        assertTrue(bridge.navigations.isEmpty(), "never a prompt=none redirect")
        assertEquals("refresh-saved", endpoint.calls.single()["refresh_token"])
        assertEquals(AuthState.SignedIn("user-1"), app.state.value)
        assertEquals("access-2", assertIs<TokenResult.Token>(app.accessToken()).value)
        assertEquals("refresh-2", store.saved?.refreshToken, "the rotated refresh token is saved")
    }

    @Test
    fun aRefusedOrExpiredSavedSessionSignsOutAndIsForgotten() = runTest {
        val refused = MemoryStore(stored)
        val app = appSession(refused)
        endpoint.responses += HttpStatusCode.BadRequest to """{"error":"invalid_grant"}"""
        app.start()
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), app.state.value)
        assertNull(refused.saved)

        val expired = MemoryStore(stored.copy(refreshExpiresAtEpochSeconds = TEST_NOW - 1))
        val calls = endpoint.calls.size
        val later = appSession(expired)
        later.start()
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), later.state.value)
        assertEquals(calls, endpoint.calls.size, "no request with an expired refresh token")
        assertNull(expired.saved)
    }

    @Test
    fun anAppOfflineAtStartStaysSignedInAndReportsTheServiceUnavailable() = runTest {
        val store = MemoryStore(stored)
        val app = appSession(store)
        endpoint.responses += HttpStatusCode.ServiceUnavailable to ""
        app.start()

        assertEquals(AuthState.SignedIn("user-1"), app.state.value)
        endpoint.responses += HttpStatusCode.ServiceUnavailable to ""
        assertEquals(TokenResult.Unavailable, app.accessToken())
        assertEquals(stored, store.saved, "kept for the next try")

        endpoint.responses += HttpStatusCode.OK to tokens("access-2")
        assertEquals("access-2", assertIs<TokenResult.Token>(app.accessToken()).value)
    }

    @Test
    fun anAppWithNothingSavedShowsTheSignInScreen() = runTest {
        val app = appSession(MemoryStore())
        app.start()
        assertEquals(AuthState.SignedOut(), app.state.value)
        assertTrue(endpoint.calls.isEmpty())
    }

    @Test
    fun returningWithoutFinishingTheSignInShowsTheSignInScreenAgain() = runTest {
        session.signIn("/trees/t1")
        assertEquals(AuthState.Redirecting, session.state.value)
        session.abandonRedirect()
        assertEquals(AuthState.SignedOut(), session.state.value)
        assertNull(bridge.storage[SessionManager.PENDING_KEY])

        // Only a sign-in under way is abandoned.
        signInFrom()
        session.abandonRedirect()
        assertEquals(AuthState.SignedIn("user-1"), session.state.value)
    }

    @Test
    fun anotherResumeWhileTheCodeIsBeingExchangedDoesNotCancelTheSignIn() = runTest {
        bridge.url = "http://localhost:3000/#/trees/t1"
        session.signIn("/trees/t1")
        val request = pending()
        endpoint.gate = CompletableDeferred()
        endpoint.responses += HttpStatusCode.OK to tokens("access-1", idTokenFor(request))
        bridge.url = "http://localhost:3000/#state=${request.state}&code=code-1"
        val callback = async { session.start() }
        endpoint.entered.await()

        // No longer waiting for the browser: an app resumed again here (screen off and on,
        // a recreated activity) must not abandon the exchange of the one-time code.
        assertEquals(AuthState.Starting, session.state.value)
        session.abandonRedirect()
        endpoint.gate!!.complete(Unit)
        callback.await()

        assertEquals(AuthState.SignedIn("user-1"), session.state.value)
        assertEquals(TokenResult.Token("access-1", 1), session.accessToken())
        assertNull(bridge.storage[SessionManager.PENDING_KEY])
    }

    @Test
    fun signOutForgetsTheSessionThenEndsItAtKeycloak() = runTest {
        signInFrom()
        session.signOut()

        assertEquals(AuthState.SignedOut(), session.state.value)
        assertTrue(bridge.storage.isEmpty())
        assertEquals(TokenResult.Expired, session.accessToken())
        val logout = UrlParts(bridge.navigations.last())
        assertEquals(config.endSessionEndpoint, logout.base)
        assertEquals(TEST_CLIENT, logout.queryParameters["client_id"])
        assertTrue(logout.queryParameters["id_token_hint"]!!.isNotEmpty())
        assertNull(logout.queryParameters["post_logout_redirect_uri"])
    }

    @Test
    fun signOutWithoutAnIdTokenSaysTheProviderSessionMayRemain() = runTest {
        // FT-148: a saved session whose ID token is empty, refreshed by a response without one.
        val store = MemoryStore(stored.copy(idToken = ""))
        val app = appSession(store)
        endpoint.responses += HttpStatusCode.OK to
            """{"access_token":"access-2","token_type":"Bearer","expires_in":300,"refresh_token":"refresh-2"}"""
        app.start()
        assertEquals(AuthState.SignedIn("user-1"), app.state.value)

        app.signOut()

        assertEquals(AuthState.SignedOut(SignedOutReason.PROVIDER_SESSION_MAY_REMAIN), app.state.value)
        assertTrue(bridge.navigations.isEmpty(), "no logout without a hint to name the session")
        assertNull(store.saved, "the session is forgotten here all the same")
        assertEquals(TokenResult.Expired, app.accessToken())
    }

    // --- FT-160: changing the password at Keycloak -----------------------------------------

    /** Signs in and goes to Keycloak for a password change; the request it left. */
    private suspend fun goToPasswordChange(manager: SessionManager = session, route: String = "/trees/t1", action: AccountAction = AccountAction.CHANGE_PASSWORD): PendingAuthorization {
        endpoint.responses += HttpStatusCode.OK to tokens("access-2")
        assertTrue(manager.openAccountAction(action, route) { true })
        return pending()
    }

    /** Back from Keycloak with [answer] to [request] (a code unless it names an error). */
    private suspend fun comeBack(request: PendingAuthorization, answer: String, manager: SessionManager = session) {
        bridge.url = "http://localhost:3000/#state=${request.state}&$answer"
        manager.start()
    }

    private suspend fun signedInApp(store: MemoryStore = MemoryStore(stored)): SessionManager {
        endpoint.responses += HttpStatusCode.OK to tokens("access-1")
        return appSession(store).also { it.start() }
    }

    @Test
    fun aPasswordChangeIsAskedOfKeycloakAloneAndTheSessionGoesOn() = runTest {
        signInFrom("/trees/t1")
        val request = goToPasswordChange()
        val query = UrlParts(bridge.navigations.last()).also { assertEquals(config.authorizationEndpoint, it.base) }.queryParameters
        assertEquals("UPDATE_PASSWORD", query["kc_action"])
        assertEquals(listOf("S256", "fragment", request.state), listOf(query["code_challenge_method"], query["response_mode"], query["state"]))
        assertNull(query["prompt"])
        assertEquals(AuthState.SignedIn("user-1"), session.state.value)
        assertEquals("access-2", assertIs<TokenResult.Token>(session.accessToken()).value)
        assertNull(session.accountAction.value?.outcome)
    }

    @Test
    fun aPageLoadedAgainSignsInAndSaysOnlyWhatKeycloakSaid() = runTest {
        val cases = mapOf(
            "&kc_action_status=success" to AccountActionOutcome.CHANGED,
            "&kc_action_status=cancelled" to AccountActionOutcome.CANCELLED,
            "&kc_action_status=error" to AccountActionOutcome.FAILED,
            "&kc_action_status=success&kc_action_status=error" to AccountActionOutcome.FAILED,
            "" to AccountActionOutcome.FAILED,
        )
        for ((status, outcome) in cases) {
            signInFrom("/trees/t1")
            val request = goToPasswordChange()
            val page = newSession()
            endpoint.responses += HttpStatusCode.OK to tokens("access-3", idTokenFor(request))
            comeBack(request, "code=code-2$status", page)
            assertEquals(AuthState.SignedIn("user-1"), page.state.value)
            assertEquals(outcome, page.accountAction.value?.outcome, status)
            assertEquals("http://localhost:3000/#/trees/t1", bridge.url)
        }
        // A plain sign-in says nothing, whatever its answer carries.
        session.signIn("/")
        val request = pending()
        val page = newSession()
        endpoint.responses += HttpStatusCode.OK to tokens("access-4", idTokenFor(request))
        comeBack(request, "code=code-3&kc_action_status=success", page)
        assertNull(page.accountAction.value?.outcome)
    }

    @Test
    fun anErrorOnTheWebIsFollowedByTheSessionKeycloakStillHas() = runTest {
        signInFrom("/trees/t1")
        val request = goToPasswordChange()
        val page = newSession()
        comeBack(request, "error=temporarily_unavailable&kc_action_status=success", page)
        val silent = pending()
        val query = UrlParts(bridge.navigations.last()).queryParameters
        assertEquals("none", query["prompt"])
        assertNull(query["kc_action"], "never asked for again by itself")

        val next = newSession()
        endpoint.responses += HttpStatusCode.OK to tokens("access-3", idTokenFor(silent))
        comeBack(silent, "code=code-3", next)
        assertEquals(AuthState.SignedIn("user-1"), next.state.value)
        assertEquals(AccountActionOutcome.FAILED, next.accountAction.value?.outcome)
        assertEquals("http://localhost:3000/#/trees/t1", bridge.url)

        // Or, if that ended too, by the usual sign-in.
        val again = goToPasswordChange()
        comeBack(again, "error=temporarily_unavailable", newSession())
        val last = newSession()
        comeBack(pending(), "error=login_required", last)
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), last.state.value)
        assertNull(last.accountAction.value?.outcome)
    }

    @Test
    fun anAppGoesOnWithItsSessionHoweverThePasswordChangeEnds() = runTest {
        val app = signedInApp()
        val states = mutableListOf<AuthState>()
        val watching = CoroutineScope(coroutineContext).async(kotlinx.coroutines.Dispatchers.Unconfined) { app.state.collect { states += it } }
        val epoch = assertIs<TokenResult.Token>(app.accessToken()).sessionEpoch

        var request = goToPasswordChange(app)
        endpoint.responses += HttpStatusCode.OK to tokens("access-3", idTokenFor(request))
        comeBack(request, "code=c&kc_action_status=success", app)
        assertEquals(AccountActionOutcome.CHANGED, app.accountAction.value?.outcome)
        assertEquals(TokenResult.Token("access-3", epoch), app.accessToken(), "the same session, with the new tokens")

        request = goToPasswordChange(app)
        comeBack(request, "error=temporarily_unavailable", app)
        assertEquals(AccountActionOutcome.FAILED, app.accountAction.value?.outcome)

        // PR #107 review: without verified tokens nothing says whose password changed.
        for (status in listOf(HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadRequest)) {
            request = goToPasswordChange(app)
            endpoint.responses += status to ""
            comeBack(request, "code=c&kc_action_status=success", app)
            assertEquals(AccountActionOutcome.FAILED, app.accountAction.value?.outcome)
        }
        request = goToPasswordChange(app)
        endpoint.responses += HttpStatusCode.OK to tokens("access-x", idTokenFor(request) { idTokenPayload(nonce = "other") })
        comeBack(request, "code=c&kc_action_status=success", app)
        assertEquals(AccountActionOutcome.FAILED, app.accountAction.value?.outcome)

        // An answer that can't even be read.
        goToPasswordChange(app)
        bridge.url = "http://localhost:3000/#state=%GG&code=code-1"
        app.start()
        assertEquals(AccountActionOutcome.FAILED, app.accountAction.value?.outcome)
        assertEquals("http://localhost:3000/#/trees/t1", bridge.url)
        assertFalse(app.expectsRedirect)

        // A forged answer: no exchange, no claim.
        request = goToPasswordChange(app)
        val calls = endpoint.calls.size
        comeBack(request.copy(state = "forged"), "code=c&kc_action_status=success", app)
        assertEquals(AccountActionOutcome.FAILED, app.accountAction.value?.outcome)
        assertEquals(calls, endpoint.calls.size)
        assertEquals("http://localhost:3000/#/trees/t1", bridge.url)

        assertEquals("access-2", assertIs<TokenResult.Token>(app.accessToken()).value)
        assertEquals(listOf<AuthState>(AuthState.SignedIn("user-1")), states, "the page never went away")
        watching.cancel()
    }

    @Test
    fun anAppStoppedMeanwhileGoesOnWithItsSavedSessionWhateverComesBack() = runTest {
        for (answer in listOf("state=%GG&code=c", "state=forged&code=c", "code")) {
            val store = MemoryStore(stored)
            val request = goToPasswordChange(signedInApp(store))
            // A new process, started by the redirect.
            val app = appSession(store)
            if (answer == "code") endpoint.responses += HttpStatusCode.BadRequest to ""
            endpoint.responses += HttpStatusCode.OK to tokens("access-3")
            bridge.url = "http://localhost:3000/#" + if (answer == "code") "state=${request.state}&code=c&kc_action_status=success" else answer
            app.start()
            assertEquals(AuthState.SignedIn("user-1"), app.state.value, answer)
            assertEquals(AccountActionOutcome.FAILED, app.accountAction.value?.outcome, answer)
            assertEquals("http://localhost:3000/#/trees/t1", bridge.url)
            assertEquals("refresh-1", store.saved?.refreshToken)
        }
    }

    /** PR #107 review: Android starts the app with the redirect, also one the app has stopped waiting for. */
    @Test
    fun anAppStartedByAReturnNobodyWaitsForRestoresItsSavedSession() = runTest {
        for (answer in listOf("late", "state=%GG&code=c", "state=forged&error=access_denied")) {
            val store = MemoryStore(stored)
            val before = signedInApp(store)
            val request = goToPasswordChange(before)
            before.abandonRedirect()
            val app = appSession(store)
            val calls = endpoint.calls.size
            endpoint.responses += HttpStatusCode.OK to tokens("access-3")
            bridge.url = "http://localhost:3000/#" + if (answer == "late") "state=${request.state}&code=late-code&kc_action_status=success" else answer
            app.start()
            assertEquals(AuthState.SignedIn("user-1"), app.state.value, answer)
            assertEquals("refresh-1", store.saved?.refreshToken)
            assertEquals(calls + 1, endpoint.calls.size, "only the saved session is refreshed")
            assertEquals("refresh_token", endpoint.calls.last()["grant_type"])
            assertNull(app.accountAction.value?.outcome)
            assertEquals("http://localhost:3000/#/", bridge.url)
        }
        // With nothing saved there is still no session to go on with.
        val app = appSession(MemoryStore(null))
        bridge.url = "http://localhost:3000/#state=forged&code=c"
        app.start()
        assertEquals(AuthState.SignedOut(SignedOutReason.SIGN_IN_NOT_VERIFIED), app.state.value)
    }

    @Test
    fun aRequestCalledOffLeavesANewerOneAlone() = runTest {
        val app = signedInApp()
        val request = goToPasswordChange(app)
        endpoint.responses += HttpStatusCode.OK to tokens("access-2")
        assertTrue(app.openAccountAction(AccountAction.CHANGE_PASSWORD, "/") { false })
        assertEquals(request.state, pending().state)
        endpoint.responses += HttpStatusCode.OK to tokens("access-3", idTokenFor(request))
        comeBack(request, "code=c&kc_action_status=success", app)
        assertEquals(AccountActionOutcome.CHANGED, app.accountAction.value?.outcome)
    }

    @Test
    fun aReturnAfterTheSessionExpiredNeverReopensIt() = runTest {
        val store = MemoryStore(stored)
        val app = signedInApp(store)
        val request = goToPasswordChange(app)
        app.endSession(assertIs<TokenResult.Token>(app.accessToken()))
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), app.state.value)
        assertFalse(app.expectsRedirect, "the apps leave the message as it is")
        val calls = endpoint.calls.size
        comeBack(request, "code=c&kc_action_status=success", app)
        assertIs<AuthState.SignedOut>(app.state.value)
        assertEquals(calls, endpoint.calls.size, "its code is never exchanged")
        assertNull(store.saved)
        assertNull(app.accountAction.value?.outcome)

        app.signIn("/")
        assertTrue(app.expectsRedirect, "a new sign-in is waited for as usual")
    }

    // --- FT-161: editing the account's name and email ---------------------------------------

    @Test
    fun aProfileEditAsksForItsOwnActionAndSaysHowItEnded() = runTest {
        val app = signedInApp()
        for ((answer, outcome) in mapOf("success" to AccountActionOutcome.CHANGED, "cancelled" to AccountActionOutcome.CANCELLED, "error" to AccountActionOutcome.FAILED)) {
            val request = goToPasswordChange(app, action = AccountAction.EDIT_PROFILE)
            assertEquals("UPDATE_PROFILE", UrlParts(bridge.navigations.last()).queryParameters["kc_action"])
            endpoint.responses += HttpStatusCode.OK to tokens("access-$answer", idTokenFor(request))
            comeBack(request, "code=c&kc_action_status=$answer", app)
            assertEquals(AccountActionResult(AccountAction.EDIT_PROFILE, outcome), app.accountAction.value)
            assertEquals("access-$answer", assertIs<TokenResult.Token>(app.accessToken()).value, "with the details as they are now")
        }
    }

    /** Unlike a password, whether the profile was edited can be read: so it is unconfirmed, not an error. */
    @Test
    fun aProfileEditWithoutAVerifiedAnswerIsUnconfirmedAndKeepsTheSession() = runTest {
        val app = signedInApp()
        for (status in listOf(HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadRequest)) {
            val request = goToPasswordChange(app, action = AccountAction.EDIT_PROFILE)
            endpoint.responses += status to ""
            comeBack(request, "code=c&kc_action_status=success", app)
            assertEquals(AccountActionResult(AccountAction.EDIT_PROFILE, AccountActionOutcome.UNCONFIRMED), app.accountAction.value)
        }
        goToPasswordChange(app, action = AccountAction.EDIT_PROFILE)
        bridge.url = "http://localhost:3000/#state=%GG&code=code-1"
        app.start()
        assertEquals(AccountActionOutcome.UNCONFIRMED, app.accountAction.value?.outcome)
        assertEquals(AuthState.SignedIn("user-1"), app.state.value)

        endpoint.responses += HttpStatusCode.OK to tokens("access-new")
        assertTrue(app.renew())
        assertEquals("access-new", assertIs<TokenResult.Token>(app.accessToken()).value)
        endpoint.responses += HttpStatusCode.ServiceUnavailable to ""
        assertFalse(app.renew())
        assertEquals(AuthState.SignedIn("user-1"), app.state.value)
    }

    @Test
    fun aBrowserClosedDuringAProfileEditIsReportedAsItMayHaveBeenSaved() = runTest {
        val app = signedInApp()
        goToPasswordChange(app, action = AccountAction.EDIT_PROFILE)
        app.abandonRedirect()
        assertEquals(AccountActionResult(AccountAction.EDIT_PROFILE, AccountActionOutcome.CANCELLED), app.accountAction.value)
        assertFalse(app.expectsRedirect)
        // Someone else's sign-in there says nothing of it.
        val request = goToPasswordChange(app, action = AccountAction.EDIT_PROFILE)
        endpoint.responses += HttpStatusCode.OK to tokens("access-b", idTokenFor(request) { idTokenPayload(nonce = request.nonce, sub = "user-2") })
        comeBack(request, "code=c&kc_action_status=success", app)
        assertEquals(AuthState.SignedIn("user-2"), app.state.value)
        assertNull(app.accountAction.value)
    }

    @Test
    fun aClosedBrowserLeavesTheSessionAndExpectsNoRedirect() = runTest {
        val app = signedInApp()
        assertFalse(app.expectsRedirect)
        goToPasswordChange(app)
        assertTrue(app.expectsRedirect)
        app.abandonRedirect()
        assertFalse(app.expectsRedirect)
        assertEquals(AuthState.SignedIn("user-1"), app.state.value)
        assertNull(app.accountAction.value?.outcome)
        assertEquals("access-2", assertIs<TokenResult.Token>(app.accessToken()).value)
    }

    @Test
    fun aPasswordChangeThatCannotStartKeepsTheSession() = runTest {
        val app = signedInApp()
        val opened = bridge.navigations.size
        // Keycloak out of reach.
        endpoint.responses += HttpStatusCode.ServiceUnavailable to ""
        assertFalse(app.openAccountAction(AccountAction.CHANGE_PASSWORD, "/") { true })
        assertEquals(opened, bridge.navigations.size)
        // No browser, a sheet that closes as it opens, and no secure randomness.
        for (failure in listOf<() -> Unit>({ error("no browser") }, { app.abandonRedirect() })) {
            bridge.onNavigate = failure
            endpoint.responses += HttpStatusCode.OK to tokens("access-2")
            assertFalse(app.openAccountAction(AccountAction.CHANGE_PASSWORD, "/") { true })
            assertNull(bridge.storage[SessionManager.PENDING_KEY])
        }
        bridge.onNavigate = {}
        bridge.cryptoBlocked = true
        endpoint.responses += HttpStatusCode.OK to tokens("access-2")
        assertFalse(app.openAccountAction(AccountAction.CHANGE_PASSWORD, "/") { true })
        assertEquals(AuthState.SignedIn("user-1"), app.state.value)
        bridge.cryptoBlocked = false

        // Called off meanwhile.
        val before = bridge.navigations.size
        endpoint.responses += HttpStatusCode.OK to tokens("access-2")
        assertTrue(app.openAccountAction(AccountAction.CHANGE_PASSWORD, "/") { false })
        assertEquals(before, bridge.navigations.size)
        assertFalse(app.expectsRedirect)

        // The session has ended: the usual sign-in, not an error here.
        endpoint.responses += HttpStatusCode.BadRequest to """{"error":"invalid_grant"}"""
        assertTrue(app.openAccountAction(AccountAction.CHANGE_PASSWORD, "/") { true })
        assertEquals(before, bridge.navigations.size)
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), app.state.value)
    }

    @Test
    fun aReturnAfterSignOutNeverReopensTheAccount() = runTest {
        val store = MemoryStore(stored)
        val app = signedInApp(store)
        val request = goToPasswordChange(app)
        app.signOut()
        val calls = endpoint.calls.size
        comeBack(request, "code=c&kc_action_status=success", app)
        assertIs<AuthState.SignedOut>(app.state.value)
        assertEquals(calls, endpoint.calls.size, "its code is never exchanged")
        assertNull(app.accountAction.value?.outcome)

        // Signed out while the code is being exchanged.
        store.saved = stored
        val other = signedInApp(store)
        val late = goToPasswordChange(other)
        endpoint.gate = CompletableDeferred()
        endpoint.responses += HttpStatusCode.OK to tokens("access-3", idTokenFor(late))
        val callback = async { comeBack(late, "code=c&kc_action_status=success", other) }
        endpoint.entered.await()
        other.abandonRedirect()
        other.signOut()
        endpoint.gate!!.complete(Unit)
        callback.await()
        assertIs<AuthState.SignedOut>(other.state.value)
        assertNull(other.accountAction.value?.outcome)
        assertNull(store.saved)
    }

    @Test
    fun someoneElseSigningInAtKeycloakGetsTheirOwnSessionAndNoWordOfTheChange() = runTest {
        val app = signedInApp()
        val old = assertIs<TokenResult.Token>(app.accessToken())
        val request = goToPasswordChange(app)
        endpoint.responses += HttpStatusCode.OK to tokens("access-3", idTokenFor(request) { idTokenPayload(nonce = it, sub = "user-2") })
        comeBack(request, "code=c&kc_action_status=success", app)
        assertEquals(AuthState.SignedIn("user-2"), app.state.value)
        assertNull(app.accountAction.value?.outcome)
        assertEquals(TokenResult.Expired, app.onRejected(old), "nothing of the first account's reaches the second's session")
    }
}
