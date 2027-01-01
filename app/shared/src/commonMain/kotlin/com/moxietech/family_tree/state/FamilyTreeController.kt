package com.moxietech.family_tree.state

import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.activity.RevertStatus
import com.moxietech.family_tree.api.ApproveProposalRequest
import com.moxietech.family_tree.api.ChangeProposalDto
import com.moxietech.family_tree.proposals.ProposalOperation
import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.CreateUnionWithChildRequest
import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.api.MergePeopleRequest
import com.moxietech.family_tree.api.MergePeopleResponse
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.auth.AuthSession
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.auth.AccountActionOutcome
import com.moxietech.family_tree.auth.BrowserBridge
import com.moxietech.family_tree.auth.BrowserFeatureException
import com.moxietech.family_tree.auth.UrlParts
import com.moxietech.family_tree.cache.CacheOrigin
import com.moxietech.family_tree.cache.OfflineCache
import com.moxietech.family_tree.navigation.InvitationLink
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.client.MediaTransfer
import com.moxietech.family_tree.client.NoMediaTransfer
import com.moxietech.family_tree.client.WriteResult
import com.moxietech.family_tree.api.CreateMediaUploadRequest
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.media.MediaPurpose
import com.moxietech.family_tree.media.MediaRules
import com.moxietech.family_tree.merge.MergeField
import com.moxietech.family_tree.merge.MergeSide
import com.moxietech.family_tree.merge.PersonMerge
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.partners
import com.moxietech.family_tree.validation.Validation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Drives the web workflow: session, routing, loading and the owner's create
 * actions, as one [AppState] for the Compose UI.
 *
 * **No stale user data.** Every load and mutation runs in a per-session
 * [CoroutineScope], a child of the controller's scope. When the session ends,
 * expires or changes subject, that scope is cancelled and the state is replaced
 * by an empty one before anything else happens. A result is applied only if
 * its scope is still the current session's, and tree or person data only to the
 * same opening of that screen ([TreeScreen.instance], [PersonScreen.instance]),
 * so a late response can't land on another session, tree or visit.
 */
class FamilyTreeController(
    private val session: AuthSession,
    private val api: FamilyTreeApi,
    private val bridge: BrowserBridge,
    private val scope: CoroutineScope,
    /** FT-008: presigned transfers to and from photo storage (no session token). */
    private val transfer: MediaTransfer = NoMediaTransfer,
    /** FT-008: encoded bytes [AppState.photos] may hold; older, unused images are dropped first. */
    private val photoCacheBytes: Long = DEFAULT_PHOTO_CACHE_BYTES,
    /**
     * FT-022: the mobile offline cache, when the platform has one; [api] is then its
     * `CachingFamilyTreeApi`. It follows the session's account and keeps profile photos.
     */
    private val offline: OfflineCache? = null,
) {
    private val _state = MutableStateFlow(
        AppState(
            showCardDates = bridge.preferenceGet(CARD_DATES_KEY) != CARD_DATES_OFF,
            showMiniMap = bridge.preferenceGet(MINI_MAP_KEY) != MINI_MAP_OFF,
        ),
    )
    val state: StateFlow<AppState> = _state.asStateFlow()

    /**
     * FT-134: the last resort for a failure no operation handled. Each operation maps its own
     * failures (API errors to its screen's messages); anything else reaching the session's
     * coroutines is shown as the standard "something went wrong" message instead of escaping
     * as an uncaught error with its stack trace. Nothing of it is logged or displayed: causes
     * may quote URLs, tokens or personal data. Cancellation never arrives here.
     */
    internal val lastResort = CoroutineExceptionHandler { _, _ -> _state.update { it.copy(unexpectedFailure = true) } }

    private var sessionScope: CoroutineScope = newSessionScope()
    private var subject: String? = null
    private var nextInstance = 1L

    /**
     * FT-116: the history entries (marked fragments) this page added for something open
     * ([Route.withOpenMarker]); a Back that leaves one unwinds a step, and one this page didn't
     * add (a reload, Forward after it was left) is only unmarked.
     */
    private val openEntries = mutableSetOf<String>()

    /** FT-160: the forms on screen holding input only they know of, for the web's leave prompt. */
    private val unsavedForms = MutableStateFlow(emptySet<Any>())

    fun setFormUnsaved(form: Any, unsaved: Boolean) = unsavedForms.update { if (unsaved) it + form else it - form }

    /** FT-116: [BrowserBridge.historyBack] was called to remove an entry; its hashchange unwinds nothing. */
    private var removingOpenEntry = false

    fun start() {
        // First, before the session reads the URL: an invitation link's token leaves the
        // address bar (and so the history entry and any sign-in return route) at once.
        takeInvitationFromUrl()
        bridge.onHashChange(::onLocationChanged)
        if (bridge.unwindsWithHistory) {
            // FT-116: the browser's history follows what is open, and a changed draft asks
            // before the tab reloads or closes.
            scope.launch {
                _state.map { HistoryKey(it.auth is AuthState.SignedIn, it.route, topLayer(it)) }.distinctUntilChanged().collect { syncHistory() }
            }
            scope.launch {
                combine(_state, unsavedForms) { state, forms -> forms.isNotEmpty() || state.hasUnsavedWork }.distinctUntilChanged().collect { bridge.setLeaveWarning(it) }
            }
        }
        scope.launch { session.state.collect { onAuth(it) } }
        scope.launch { session.accountAction.collect { showAccountAction() } }
        scope.launch { session.start() }
    }

    fun signIn() {
        val route = _state.value.route.toFragment()
        scope.launch { session.signIn(route) }
    }

    fun signOut() {
        dropInvitation()
        // FT-116: signing out leaves the page at once; a draft it drops never asks first.
        bridge.setLeaveWarning(false)
        leaveOpenEntries()
        resetSession()
        _state.value = AppState(auth = AuthState.SignedOut(), route = _state.value.route, showCardDates = _state.value.showCardDates, showMiniMap = _state.value.showMiniMap)
        session.signOut()
    }

    /**
     * FT-148: before signing out leaves for Keycloak's end-session page, the history entry kept
     * for something open (FT-116, e.g. the account menu *Sign out* is pressed in) is only
     * unmarked in place, never removed with `history.back()`: a Back issued after the page
     * started leaving cancels that navigation, so the Keycloak session would stay and the next
     * sign-in would be silent. With nothing marked, [syncHistory] has nothing to remove when the
     * signed-out state arrives. The plain entry under it stays, which costs one repeated Back.
     */
    private fun leaveOpenEntries() {
        openEntries.clear()
        removingOpenEntry = false
        if (!bridge.unwindsWithHistory) return
        val url = UrlParts(bridge.currentUrl())
        if (url.fragmentIsRoute && Route.hasOpenMarker(url.fragment)) {
            bridge.replaceUrl(url.base + "#" + Route.withoutOpenMarker(url.fragment))
        }
    }

    /**
     * FT-020: the system Back button on an app. An open pane on the tree screen (a merge,
     * the proposals or the activity) closes first, unless it is busy sending, then the selected
     * person is deselected. True when Back was used here, false when the app should go back
     * in its history instead.
     */
    fun closeTopPane(): Boolean = when (topLayer(_state.value)) {
        // FT-158: the account menu, over everything, closes first, then Settings; nothing under them changes.
        Layer.ACCOUNT_MENU -> true.also { closeAccountMenu() }
        Layer.SETTINGS -> true.also { closeSettings() }
        // FT-153: *Find person* lies over the tree and a draft beside it, which it leaves alone.
        Layer.FINDER -> true.also { closeFinder() }
        // FT-114: the relationship editor unwinds first (§6), on the tree and on a person page.
        // FT-129: when the draft stays open (a nested view unwound, the discard question), a
        // hidden side panel is shown again so the step Back took is visible.
        Layer.EDITOR -> editorBack().also { if (_state.value.editor != null) showSidebar() }
        // FT-132: Edit person closes (asking first when changed) before anything on the page.
        Layer.PERSON_EDITOR -> cancelPersonEditor()
        // FT-120 (§6): a removal's confirmation closes before the family details it belongs to;
        // while it is being sent, Back waits for the answer.
        Layer.REMOVAL -> true.also { if (_state.value.removal?.sending != true) cancelRemoval() }
        Layer.PAGE_FAMILY -> true.also { closeFamilyDetails() }
        Layer.DROP_MENU -> true.also { cancelDropMenu() }
        Layer.MERGE -> true.also { cancelMerge() }
        Layer.PROPOSALS -> true.also { closeProposals() }
        Layer.ACTIVITY -> true.also { closeActivity() }
        Layer.FAMILY -> true.also { selectFamily(null) }
        Layer.PERSON -> true.also { selectPerson(null) }
        null -> false
    }

    /**
     * FT-117: whether [closeTopPane] has something to close in [state]. The apps enable their
     * Back handling only while this or a route to go back to is true, so Android's predictive
     * back-to-home (and leaving the app) is the system's otherwise.
     */
    fun hasOpenLayer(state: AppState = _state.value): Boolean = topLayer(state) != null

    /** What Back closes next on the screen shown ([closeTopPane]), or null when nothing is open. */
    private fun topLayer(state: AppState): Layer? {
        if (state.accountMenuOpen) return Layer.ACCOUNT_MENU
        if (state.settingsOpen) return Layer.SETTINGS
        if (state.route is Route.Tree && state.treeScreen?.finder != null) return Layer.FINDER
        // FT-162: the calendar covers the draft, the selection and its panel, so Back leaves them
        // alone; an open merge, proposals or activity pane covers the calendar.
        val calendarShown = (state.route as? Route.Tree)?.calendar == true
        if (state.editor != null && !calendarShown) return Layer.EDITOR
        if (state.personEditor != null) return Layer.PERSON_EDITOR
        if (state.removal != null) return Layer.REMOVAL
        val route = state.route
        if (route is Route.Person) {
            val page = state.personScreen?.takeIf { isOnRoute(route, it) }
            return if (page?.selectedFamily != null) Layer.PAGE_FAMILY else null
        }
        val screen = state.treeScreen?.takeIf { route is Route.Tree } ?: return null
        return when {
            screen.dropMenu != null -> Layer.DROP_MENU
            screen.merge != null -> Layer.MERGE
            screen.proposals != null -> Layer.PROPOSALS
            screen.activity != null -> Layer.ACTIVITY
            calendarShown -> null
            screen.selectedFamily != null -> Layer.FAMILY
            screen.selectedPersonId != null -> Layer.PERSON
            else -> null
        }
    }

    private enum class Layer { ACCOUNT_MENU, SETTINGS, FINDER, EDITOR, PERSON_EDITOR, REMOVAL, PAGE_FAMILY, DROP_MENU, MERGE, PROPOSALS, ACTIVITY, FAMILY, PERSON }

    private data class HistoryKey(val signedIn: Boolean, val route: Route, val layer: Layer?)

    /**
     * FT-116 (§6): on the web, while something is open on the screen shown (signed in), the
     * current history entry is a marked copy of the route, added on top of the plain one; once
     * nothing is open it is removed (`history.back()`, or only unmarked when this page didn't
     * add it). So browser Back closes one thing at a time, then leaves the screen, and Forward
     * to a marked entry reopens nothing and never replays a save.
     */
    private fun syncHistory() {
        if (removingOpenEntry) return
        val url = UrlParts(bridge.currentUrl())
        if (!url.fragmentIsRoute || url.fragment.isEmpty()) return
        val state = _state.value
        if (Route.parse(url.fragment) != state.route) return
        val open = state.auth is AuthState.SignedIn && topLayer(state) != null
        val marked = Route.hasOpenMarker(url.fragment)
        when {
            open && !marked -> {
                val entry = Route.withOpenMarker(url.fragment)
                openEntries += entry
                bridge.setHash(entry)
            }
            !open && marked && url.fragment in openEntries -> {
                openEntries -= url.fragment
                removingOpenEntry = true
                bridge.historyBack()
            }
            !open && marked -> bridge.replaceUrl(url.base + "#" + Route.withoutOpenMarker(url.fragment))
        }
    }

    /** FT-116: the platform's Back is the browser's history (the web), see [BrowserBridge.unwindsWithHistory]. */
    val unwindsWithHistory: Boolean get() = bridge.unwindsWithHistory

    /** FT-116: a live-region text on screen, for platforms whose live regions don't reach screen readers. */
    fun announce(text: String) = bridge.announce(text)

    fun navigate(route: Route) {
        if (route != _state.value.route) bridge.setHash(route.toFragment())
        showRoute(route)
    }

    /**
     * FT-022: the offline banner's "Try again". What is on screen came from the offline cache
     * (so it isn't a failure [retry] would fetch again): it is all read from the server again.
     */
    fun refresh() {
        val current = _state.value
        if (current.auth !is AuthState.SignedIn) return
        reloadAccount()
        // FT-158: over Settings only what Settings shows is read again. Reading the page under it
        // would take its forms away while it loads, and what was typed in them.
        if (current.settingsOpen) return
        if (current.route == Route.Trees || current.trees !is Loadable.Loading) loadTrees()
        current.treeScreen?.takeIf { current.route is Route.Tree }?.let { loadTreeScreen(it.instance) }
        current.personScreen?.takeIf { isOnRoute(current.route, it) }?.let { loadPersonScreen(it.instance) }
    }

    /**
     * FT-141: the account's own date format. It applies at once to every date shown (the
     * account in state changes before the answer), and the server's answer then confirms it. If
     * the save fails, the previous format comes back and Settings says so. Only one
     * change is sent at a time; a late answer for another session is dropped.
     */
    fun setDateFormat(format: DateFormat) {
        val ready = _state.value.account as? Loadable.Ready ?: return
        val current = ready.value
        if (_state.value.dateFormatSaving || current.dateFormat == format.name) return
        dateFormatChanges++
        // FT-158: an account from the offline copy stays marked as one until the server answers.
        _state.update { it.copy(account = ready.copy(value = current.copy(dateFormat = format.name)), dateFormatSaving = true, dateFormatError = null) }
        val shownRead = accountShown
        inSession { owner ->
            try {
                val saved = api.updateDateFormat(format.name)
                // PR #53 review: advanced again on completion, so a read begun while this was pending is stale too.
                dateFormatChanges++
                applyIf(owner) { state ->
                    // FT-161: details read since the change was sent are newer than those in its answer.
                    val newer = (state.account as? Loadable.Ready)?.takeIf { accountShown != shownRead && it.value.id == saved.id }
                    state.copy(
                        account = newer?.copy(value = newer.value.copy(dateFormat = saved.dateFormat)) ?: Loadable.Ready(saved),
                        dateFormatSaving = false,
                    )
                }
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                dateFormatChanges++
                applyIf(owner) { state ->
                    val shown = state.account as? Loadable.Ready
                    state.copy(
                        account = if (shown?.value?.id == current.id) shown.copy(value = shown.value.copy(dateFormat = current.dateFormat)) else state.account,
                        dateFormatSaving = false,
                        dateFormatError = e.failure,
                    )
                }
            }
        }
    }

    fun dismissDateFormatError() = _state.update { it.copy(dateFormatError = null) }

    /**
     * FT-141 (PR #53 review): advanced when a date-format change starts and again when it ends,
     * so an account read begun before it or while it was pending can tell it is stale.
     */
    private var dateFormatChanges = 0L

    /** FT-158: the header's *Account* button: opens the account menu, or closes it. */
    fun toggleAccountMenu() = _state.update { it.copy(accountMenuOpen = !it.accountMenuOpen) }

    /** FT-158: Back, Escape or a press beside the menu. */
    fun closeAccountMenu() = _state.update { it.copy(accountMenuOpen = false) }

    /** FT-158: the menu's *Settings*: the menu closes and the screen opens over the page, which keeps its state. */
    fun openSettings() = _state.update { it.copy(accountMenuOpen = false, settingsOpen = true, accountMessage = it.accountMessage?.takeIf(AccountMessage::lasts)) }

    /** FT-158: Back or Escape: the page under Settings is shown again as it was left; a message read here goes. */
    fun closeSettings() = _state.update { it.withoutSettings().copy(dateFormatError = null, accountMessage = it.accountMessage?.takeIf(AccountMessage::lasts)) }

    /**
     * FT-160, FT-161: Settings' *Change password* and *Edit profile*: Keycloak's own form, in the browser that signs in. The
     * page and its drafts stay as they are on the apps; the web asks before leaving a changed one.
     * Settings closed before the browser opens calls it off for good, also if it is opened again.
     */
    fun openAccountAction(action: AccountAction) {
        val current = _state.value
        if (current.auth !is AuthState.SignedIn || current.accountActionStarting != null) return
        val request = ++actionRequest
        val wanted = { _state.value.accountActionStarting != null && actionRequest == request }
        _state.update { it.copy(accountActionStarting = action, accountMessage = null) }
        inSession { owner ->
            val started = session.openAccountAction(action, current.route.toFragment(), wanted)
            if (wanted()) applyIf(owner) { it.copy(accountActionStarting = null, accountMessage = if (started) it.accountMessage else AccountMessage.FAILED) }
        }
    }

    /** Tells the latest [openAccountAction] from one called off and still waiting. */
    private var actionRequest = 0L

    /** FT-160: back from Keycloak, in either order with the session's own state: Settings says how it ended. */
    private fun showAccountAction() {
        if (subject == null || _state.value.auth !is AuthState.SignedIn) return
        val (action, outcome) = session.accountAction.value ?: return
        session.accountActionShown()
        _state.update {
            val message = when (outcome) {
                AccountActionOutcome.FAILED -> AccountMessage.FAILED
                AccountActionOutcome.CHANGED -> if (action == AccountAction.CHANGE_PASSWORD) AccountMessage.PASSWORD_CHANGED else null
                AccountActionOutcome.CANCELLED, AccountActionOutcome.UNCONFIRMED -> null
            }
            it.copy(accountMenuOpen = false, settingsOpen = true, accountMessage = message)
        }
        if (action != AccountAction.EDIT_PROFILE) return
        when (outcome) {
            // The sign-in the browser came back with already has the new details.
            AccountActionOutcome.CHANGED -> confirmProfile(renewed = true)
            AccountActionOutcome.UNCONFIRMED -> confirmProfile()
            // Left before the end: nothing more to say, but an edit saved by then shows.
            AccountActionOutcome.CANCELLED, AccountActionOutcome.FAILED -> inSession { owner -> readLatestAccount(owner) }
        }
    }

    /**
     * FT-161: reads the account again after a profile edit and says whether what Settings shows
     * is the latest. Its *Try again* only reads: the edit itself is never sent again. The server
     * takes the details from the access token, so a new one is fetched first unless [renewed].
     */
    fun confirmProfile(renewed: Boolean = false) {
        if (_state.value.auth !is AuthState.SignedIn || _state.value.accountMessage == AccountMessage.PROFILE_CHECKING) return
        val check = ++profileChecks
        _state.update { it.copy(accountMessage = AccountMessage.PROFILE_CHECKING) }
        inSession { owner ->
            val read = readLatestAccount(owner, renewed)
            applyIf(owner) {
                if (it.accountMessage != AccountMessage.PROFILE_CHECKING || check != profileChecks) return@applyIf it
                // Only of what is on screen, and only when the server says it is what this sign-in has: not an
                // offline copy, nor an answer that doesn't say (a server from before FT-161 keeps the former name).
                val shown = it.account as? Loadable.Ready
                val confirmed = read is Loadable.Ready && read.savedAt == null &&
                    shown != null && shown.savedAt == null && shown.value.matchesSignIn == true
                it.copy(accountMessage = if (confirmed) AccountMessage.PROFILE_CONFIRMED else AccountMessage.PROFILE_UNCONFIRMED)
            }
        }
    }

    /**
     * The account read with a new access token ([renewed] when it is one already); null if there is
     * none. Tokens tell their time in whole seconds, so the server may already hold the former details
     * from another session's token of the same second: one more, from a later second, settles it.
     */
    private suspend fun readLatestAccount(owner: CoroutineScope, renewed: Boolean = false): Loadable<AccountDto>? {
        if (!renewed && !session.renew()) return null
        val read = readAccount(owner)
        if ((read as? Loadable.Ready)?.value?.matchesSignIn != false || read.savedAt != null) return read
        delay(TOKEN_TIME_STEP_MILLIS)
        return if (session.renew()) readAccount(owner) else null
    }

    /** Tells the latest [confirmProfile] from one for an earlier edit, still reading. */
    private var profileChecks = 0L

    /** The account read again on request; details still to be confirmed (FT-161) are confirmed by it. */
    private fun reloadAccount() {
        if (_state.value.accountMessage == AccountMessage.PROFILE_UNCONFIRMED) confirmProfile() else loadAccount()
    }

    /** FT-158: the header's way to the tree list, which also leaves the menu and Settings. */
    fun openTreeList() {
        _state.update { it.withoutSettings() }
        navigate(Route.Trees)
    }

    /** FT-134: the unexpected-failure message's *Try again*: it goes, and what is shown is read again. */
    fun recoverFromUnexpectedFailure() {
        _state.update { it.copy(unexpectedFailure = false) }
        refresh()
    }

    fun dismissUnexpectedFailure() = _state.update { it.copy(unexpectedFailure = false) }

    /** Fetches what failed on the page on screen again; FT-149: nothing of another tree left behind. */
    fun retry() {
        val current = _state.value
        val routeTree = treeOf(current.route)
        if (current.account is Loadable.Failed) reloadAccount()
        if (current.trees is Loadable.Failed) loadTrees()
        current.treeScreen?.takeIf { current.route is Route.Tree }?.let { screen ->
            if (screen.tree is Loadable.Failed || screen.graph is Loadable.Failed) {
                loadTreeScreen(screen.instance)
            } else if (screen.branch is Loadable.Failed) {
                loadBranch(screen.instance, force = true)
            }
            screen.merge?.takeIf { it.records is Loadable.Failed }?.let { loadMergeRecords(screen.instance, it.id) }
        }
        // FT-008: images that failed to load are fetched again (a fresh short-lived link each time).
        // FT-022: an open citation scan is fetched again online-only, like the first time.
        val scans = current.personScreen?.let { page -> page.openScans.map { PhotoKey(page.treeId, it) } }.orEmpty().toSet()
        current.photos.filterValues { it is Loadable.Failed }.keys.filter { routeTree != null && Route.sameId(it.treeId, routeTree) }.forEach { key ->
            _state.update { it.copy(photos = it.photos - key) }
            loadPhoto(key.treeId, key.mediaId, keepOffline = key !in scans)
        }
        // Only the profile on screen is retried; one left behind (e.g. after "Back to tree") isn't.
        current.personScreen?.takeIf { isOnRoute(current.route, it) }?.let { page ->
            if (page.person is Loadable.Failed || page.tree is Loadable.Failed) {
                loadPersonScreen(page.instance)
            } else {
                // Only the failed sections are fetched again; the rest stays on screen.
                if (page.graph is Loadable.Failed) loadPersonFamily(page.instance)
                if (page.events is Loadable.Failed) loadPersonTimeline(page.instance)
                if (page.sources is Loadable.Failed || page.citations.values.any { it is Loadable.Failed }) {
                    loadPageCitations(page.instance, retryFailed = true)
                }
            }
        }
    }

    // --- FT-129: hiding and showing the side panel -----------------------------------------

    /**
     * Hides the tree screen's side panel (wider layouts). Selection, zoom, scrolling and an
     * open draft stay as they are; nothing is saved or discarded.
     */
    /**
     * FT-133: shows or hides the dates on tree cards in every view, remembered on this device or
     * browser. Presentation only: nothing is loaded or saved on the server, and the layout (so
     * the viewport) stays as it is, since cards keep their size.
     */
    fun setCardDates(shown: Boolean) {
        if (_state.value.showCardDates == shown) return
        _state.update { it.copy(showCardDates = shown) }
        bridge.preferenceSet(CARD_DATES_KEY, if (shown) CARD_DATES_ON else CARD_DATES_OFF)
    }

    /** FT-155: shows or hides the tree's mini-map, remembered on this device like [setCardDates]. */
    fun setMiniMap(shown: Boolean) {
        if (_state.value.showMiniMap == shown) return
        _state.update { it.copy(showMiniMap = shown) }
        bridge.preferenceSet(MINI_MAP_KEY, if (shown) MINI_MAP_ON else MINI_MAP_OFF)
    }

    fun hideSidebar() = setSidebarCollapsed(true)

    /** Shows the side panel again; with a draft open this is *Resume editing*. */
    fun showSidebar() = setSidebarCollapsed(false)

    private fun setSidebarCollapsed(collapsed: Boolean) {
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        if (screen.sidebarCollapsed != collapsed) updateTreeScreen(screen.instance) { it.copy(sidebarCollapsed = collapsed) }
    }

    fun selectPerson(personId: String?) {
        // FT-114: while the editor waits for *Pick on tree*, a tapped card fills its slot instead.
        // FT-129: the draft's form it returns to is shown, even if the panel was hidden meanwhile.
        val draft = _state.value.editor
        val picking = draft?.view as? EditorView.PickOnTree
        if (draft != null && picking != null) {
            if (personId != null) {
                pickOnTree(draft, picking, personId)
                showSidebar()
            }
            return
        }
        if (_state.value.removal?.sending == true) return
        _state.update { it.copy(removal = null) }
        // FT-143: choosing someone shows the side panel if it was hidden (an open draft takes its
        // place, unchanged); deselecting leaves the panel as it is.
        updateTreeScreen(null) {
            it.copy(selectedPersonId = personId, selectedFamily = null, sidebarCollapsed = it.sidebarCollapsed && personId == null)
        }
    }

    /**
     * FT-115: a family or a child's line tapped or focused on the tree ([CanvasTarget.Family]
     * or [CanvasTarget.ChildLink]; null deselects). It is highlighted, and FT-120 shows its
     * family details in the side panel's place; the selected person stays. While the editor
     * waits for the other parent picked on the tree, a family of the parent fills that choice.
     * FT-143: choosing a family shows the side panel if it was hidden; an unknown family, a
     * removal being sent and deselecting change nothing about it.
     */
    fun selectFamily(target: CanvasTarget?) {
        if (target is CanvasTarget.Person) return selectPerson(target.personId)
        val draft = _state.value.editor
        val picking = draft?.view as? EditorView.PickOnTree
        if (draft != null && picking != null) {
            if (target != null) {
                pickFamilyOnTree(draft, picking, target)
                showSidebar()
            }
            return
        }
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        val graph = screen.graph.valueOrNull
        val known = when (target) {
            null -> true
            is CanvasTarget.Family -> graph?.unions?.any { it.id == target.unionId } == true
            is CanvasTarget.ChildLink -> graph?.unions?.any { u -> u.id == target.unionId && u.children.any { it.childId == target.childId } } == true
            is CanvasTarget.Person -> false
        }
        if (!known || _state.value.removal?.sending == true) return
        // FT-120: a removal being confirmed belongs to the family it was asked on.
        if (target != screen.selectedFamily) _state.update { it.copy(removal = null) }
        // FT-143: a family or child's line chosen (again, too) shows the hidden side panel; deselecting doesn't.
        updateTreeScreen(screen.instance) { it.copy(selectedFamily = target, sidebarCollapsed = it.sidebarCollapsed && target == null) }
    }

    // --- FT-120: family details and removing relationships --------------------------------

    /**
     * Opens the family details for [target] ([CanvasTarget.Family], or a
     * [CanvasTarget.ChildLink] marking that child) from a list instead of the tree's lines: the
     * selected-person panel on the tree screen, the family card on a person page. Not while the
     * editor is open.
     */
    fun openFamilyDetails(target: CanvasTarget) {
        if (target is CanvasTarget.Person) return
        val current = _state.value
        if (current.editor != null || current.removal?.sending == true) return
        when (val route = current.route) {
            is Route.Tree -> selectFamily(target)
            is Route.Person -> {
                val page = current.personScreen?.takeIf { isOnRoute(route, it) } ?: return
                val graph = page.graph.valueOrNull ?: return
                if (!FamilyDetails.exists(graph, target)) return
                _state.update { it.copy(removal = null) }
                updatePersonScreen(page.instance) { it.copy(selectedFamily = target) }
            }
            else -> Unit
        }
    }

    /** Closes the family details (and any confirmation in them); on the tree the family is deselected. */
    fun closeFamilyDetails() {
        if (_state.value.removal?.sending == true) return
        _state.update { it.copy(removal = null) }
        when (val route = _state.value.route) {
            is Route.Tree -> updateTreeScreen(null) { it.copy(selectedFamily = null) }
            is Route.Person -> _state.value.personScreen?.takeIf { isOnRoute(route, it) }?.let { page ->
                updatePersonScreen(page.instance) { it.copy(selectedFamily = null) }
            }
            else -> Unit
        }
    }

    /**
     * *Remove from family* or *Remove partnership*: opens the confirmation for [target] at the
     * version shown. A partnership with children opens refused, naming them; nothing cascades.
     */
    fun askRemoval(target: RemovalTarget) {
        val current = _state.value
        if (current.editor != null || current.removal?.sending == true || !canEditRelationships()) return
        val treeId = routeTreeId() ?: return
        val graph = editorGraph(treeId) ?: return
        val removal = FamilyDetails.startRemoval(nextInstance++, treeId, graph, target) ?: return
        _state.update { it.copy(removal = removal) }
    }

    /** Cancel, *Keep it*, Back or Escape: the confirmation closes and nothing is sent. */
    fun cancelRemoval() = _state.update { if (it.removal?.sending == true) it else it.copy(removal = null) }

    /**
     * Sends the confirmed removal at the version read. Applied: the screen says so and reloads
     * (no person is deleted). Queued: it says it was submitted for approval and nothing is
     * redrawn. Offline: the confirmation stays and nothing changed; *Remove* tries again. A
     * stale version reloads the tree. A late answer for another session is dropped.
     */
    fun confirmRemoval() {
        val removal = _state.value.removal ?: return
        if (!removal.canConfirm || _state.value.editor != null) return
        if (!canEditRelationships()) {
            _state.update { if (it.removal?.id == removal.id) it.copy(removal = null) else it }
            return
        }
        if (editorGraph(removal.treeId) == null) return
        _state.update { if (it.removal?.id == removal.id) it.copy(removal = removal.copy(sending = true, error = null)) else it }
        inSession { owner ->
            val result = try {
                when (val target = removal.target) {
                    is RemovalTarget.Child -> api.deleteChild(removal.treeId, target.unionId, target.childId, removal.version)
                    is RemovalTarget.Family -> api.deleteUnion(removal.treeId, target.unionId, removal.version)
                }
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                val error = FamilyDetails.errorFor(e)
                _state.update { state ->
                    state.removal?.takeIf { it.id == removal.id }?.let { state.copy(removal = it.copy(sending = false, error = error)) } ?: state
                }
                if (error == RemovalError.CHANGED || error == RemovalError.NOT_FOUND) refreshEditorScreens(removal.treeId)
                return@inSession
            }
            if (isCurrent(owner)) finishRemoval(removal, queued = result is WriteResult.Queued)
        }
    }

    private fun finishRemoval(removal: RemovalState, queued: Boolean) {
        _state.update { if (it.removal?.id == removal.id) it.copy(removal = null) else it }
        val notice = if (queued) Notice.RemovalQueued else Notice.RelationshipRemoved
        val target = removal.target
        // A removed partnership closes its details; a removed child leaves the family's details open.
        fun next(selected: CanvasTarget?): CanvasTarget? = when {
            queued || selected == null || unionOf(selected) != target.unionId -> selected
            target is RemovalTarget.Family -> null
            selected is CanvasTarget.ChildLink && target is RemovalTarget.Child && selected.childId == target.childId -> CanvasTarget.Family(target.unionId)
            else -> selected
        }
        val route = _state.value.route
        _state.value.treeScreen?.takeIf { it.treeId == removal.treeId }?.let { screen ->
            if (route is Route.Tree) updateTreeScreen(screen.instance) { it.copy(notice = notice, selectedFamily = next(it.selectedFamily)) }
            if (!queued) refreshTree(screen.instance)
        }
        _state.value.personScreen?.takeIf { it.treeId == removal.treeId && isOnRoute(route, it) }?.let { page ->
            updatePersonScreen(page.instance) { it.copy(notice = notice, selectedFamily = next(it.selectedFamily)) }
            if (!queued) loadPersonFamily(page.instance)
        }
    }

    /**
     * *View relationship* from the editor (an existing partnership of the pair, or the family a
     * child is already in): the draft, which saved nothing, is left for that family's details.
     */
    fun viewExistingRelationship(unionId: String) {
        val draft = _state.value.editor ?: return
        if (draft.saving) return
        _state.update { if (it.editor?.id == draft.id) it.copy(editor = null) else it }
        openFamilyDetails(CanvasTarget.Family(unionId))
    }

    /**
     * FT-115: a connection dragged from [sourceId] and dropped on [target] (null: empty canvas),
     * resolved by `tree/TreeHitIndex`. On a person: *Connect to…* with both people. On a
     * couple's dot, a family line or a child's line: *Add a child to that family* with
     * [sourceId] as the child (still to choose when they are a partner of it). On empty
     * canvas: the *New person as…* choices ([dropMenu]). The drag gesture itself is
     * FT-116–FT-118's; nothing here depends on how the drop was made.
     */
    fun drop(sourceId: String, target: CanvasTarget?) {
        val current = _state.value
        val screen = current.treeScreen?.takeIf { current.route is Route.Tree } ?: return
        if (current.editor != null || screen.dropMenu != null) return
        val graph = screen.graph.valueOrNull ?: return
        val source = graph.people.firstOrNull { it.id == sourceId } ?: return
        if (source.redacted) return
        when (target) {
            null -> {
                if (screen.merge != null || screen.proposals != null || screen.activity != null || !canEditRelationships()) return
                updateTreeScreen(screen.instance) { it.copy(dropMenu = sourceId) }
            }
            is CanvasTarget.Person -> {
                if (target.personId == sourceId) return
                val second = graph.people.firstOrNull { it.id == target.personId }?.takeIf { !it.redacted }?.id
                openRelationshipEditor(EditorStart.Connect(sourceId, second))
            }
            is CanvasTarget.Family -> openRelationshipEditor(EditorStart.AddChildTo(target.unionId, sourceId))
            is CanvasTarget.ChildLink -> openRelationshipEditor(EditorStart.AddChildTo(target.unionId, sourceId))
        }
    }

    /** FT-115: *New person as [name]'s partner / child / parent*, chosen from the drop menu. */
    fun chooseNewPersonAs(kind: RelationshipKind) {
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        val source = screen.dropMenu ?: return
        updateTreeScreen(screen.instance) { it.copy(dropMenu = null) }
        openRelationshipEditor(EditorStart.NewPersonAs(source, kind))
    }

    fun cancelDropMenu() = updateTreeScreen(null) { it.copy(dropMenu = null) }

    fun showView(view: TreeViewKind) {
        val screen = _state.value.treeScreen ?: return
        // FT-162: from the calendar, the view it was opened from is shown again exactly as it was left.
        val returning = screen.calendar != null && view == screen.view
        val root = if (returning) screen.rootPersonId else screen.rootPersonId ?: screen.selectedPersonId
        navigate(Route.Tree(screen.treeId, view, root))
    }

    // --- FT-162: the family calendar -----------------------------------------------------

    /**
     * Shows the calendar in the canvas's place, on the current month with today selected. The
     * view, root, selection and viewport stay for the way back. Like the other flows it waits
     * until an open relationship draft is saved or discarded.
     */
    fun openCalendar() {
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        if (screen.calendar != null || _state.value.editor != null) return
        navigate(Route.Tree(screen.treeId, screen.view, screen.rootPersonId, calendar = true))
    }

    /** *Month*, *Week* or *Today*, which selects today; the other two keep the selected day. */
    fun showCalendar(mode: CalendarMode) = updateCalendar { it.copy(mode = mode, day = it.day.takeIf { _ -> mode != CalendarMode.TODAY }) }

    /** Selects [day] (days since 1970-01-01); null is today, whichever day that is. */
    fun selectCalendarDay(day: Long?) = updateCalendar { it.copy(day = day) }

    private fun updateCalendar(change: (CalendarState) -> CalendarState) = updateTreeScreen(null) { it.copy(calendar = it.calendar?.let(change)) }

    /** The person page's way back when the page itself couldn't be loaded: to the calendar it was opened from, or the tree. */
    fun leavePersonPage() {
        val personScreen = _state.value.personScreen ?: return
        if (!backToCalendar(personScreen.treeId)) navigate(Route.Tree(personScreen.treeId))
    }

    private fun backToCalendar(treeId: String): Boolean {
        val screen = _state.value.treeScreen?.takeIf { it.treeId == treeId && it.calendar != null } ?: return false
        navigate(Route.Tree(treeId, screen.view, screen.rootPersonId, calendar = true))
        return true
    }

    fun centerOn(personId: String) {
        val screen = _state.value.treeScreen ?: return
        navigate(Route.Tree(screen.treeId, screen.view, personId))
        moveCanvas(personId, CanvasMove.Kind.CENTER)
    }

    /**
     * FT-151: a relative chosen from the side panel's lists: selected like a tapped card, and
     * brought into view if the current view draws them out of sight.
     */
    fun selectRelative(personId: String) {
        val picking = _state.value.editor?.view is EditorView.PickOnTree
        selectPerson(personId)
        if (!picking) revealSelected(personId)
    }

    private fun revealSelected(personId: String) {
        // A selection refused (a removal being sent) moves nothing.
        if (_state.value.treeScreen?.selectedPersonId == personId) moveCanvas(personId, CanvasMove.Kind.REVEAL)
    }

    private fun moveCanvas(personId: String, kind: CanvasMove.Kind) {
        val move = CanvasMove(nextInstance++, personId, kind)
        updateTreeScreen(null) { it.copy(move = move) }
    }

    /**
     * FT-151: the canvas finished the move [id] (or the user stopped it, or the person isn't
     * drawn; FT-153: which is said when they were looked for by name).
     */
    fun canvasMoved(id: Long, end: MoveEnd = MoveEnd.ARRIVED) = updateTreeScreen(null) { screen ->
        val move = screen.move?.takeIf { it.id == id } ?: return@updateTreeScreen screen
        val outside = move.kind == CanvasMove.Kind.FIND && end == MoveEnd.NOT_DRAWN
        screen.copy(move = null, outsideView = if (outside) move.personId else screen.outsideView)
    }

    // --- FT-153: finding a person by name ------------------------------------------------

    /** Opens *Find person* over the tree. A relationship draft stays as it is, also while it waits for a pick. */
    fun openFinder() {
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        if (screen.graph.valueOrNull == null || screen.merge != null || screen.proposals != null || screen.activity != null) return
        updateTreeScreen(screen.instance) { it.copy(finder = it.finder ?: "", dropMenu = null) }
    }

    fun setFinderQuery(query: String) = updateTreeScreen(null) { if (it.finder != null) it.copy(finder = query) else it }

    fun closeFinder() = updateTreeScreen(null) { it.copy(finder = null) }

    /**
     * A result chosen: the person is selected and centered in the view as it is. While the
     * relationship editor waits for a pick on the tree they are only centered, so finding
     * someone never fills in the draft. When the view doesn't draw them, the canvas says so
     * ([canvasMoved]) once it is loaded, and *Show in whole tree* is offered.
     */
    fun findPerson(personId: String) {
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        val people = screen.graph.valueOrNull?.people ?: return
        if (people.none { it.id == personId && !it.redacted } || _state.value.removal?.sending == true) return
        if (_state.value.editor?.view !is EditorView.PickOnTree) selectPerson(personId)
        // A branch view still waiting for its person draws nobody.
        val nobodyDrawn = screen.view != TreeViewKind.FULL && people.none { it.id == screen.rootPersonId }
        updateTreeScreen(screen.instance) {
            it.copy(
                finder = null,
                outsideView = personId.takeIf { nobodyDrawn },
                move = if (nobodyDrawn) null else CanvasMove(nextInstance++, personId, CanvasMove.Kind.FIND),
            )
        }
    }

    /** *Show in whole tree*: the person found ([TreeScreen.outsideView]) centered there, with the root unchanged. */
    fun showFoundInWholeTree() {
        val screen = _state.value.treeScreen?.takeIf { _state.value.route is Route.Tree } ?: return
        val personId = screen.outsideView ?: return
        navigate(Route.Tree(screen.treeId, TreeViewKind.FULL, screen.rootPersonId))
        moveCanvas(personId, CanvasMove.Kind.FIND)
    }

    fun dismissOutsideView() = updateTreeScreen(null) { it.copy(outsideView = null) }

    /**
     * FT-015 "Side of [parent]": opens the side view anchored at [parentId], a parent the
     * user chose from the selected person's panel. The selection stays, so the person the
     * user started from stays highlighted in the parent's side. FT-151: the parent is centered.
     */
    fun showSideOf(parentId: String) {
        val screen = _state.value.treeScreen ?: return
        navigate(Route.Tree(screen.treeId, TreeViewKind.SIDE, parentId))
        moveCanvas(parentId, CanvasMove.Kind.CENTER)
    }

    /** FT-157 "Bloodline of [person]": their blood relatives, with the person centered and the selection kept. */
    fun showBloodlineOf(personId: String) {
        val screen = _state.value.treeScreen ?: return
        navigate(Route.Tree(screen.treeId, TreeViewKind.BLOODLINE, personId))
        moveCanvas(personId, CanvasMove.Kind.CENTER)
    }

    /**
     * From a person page to the tree it belongs to, as it was left: the same view, root and place
     * (FT-151), with that person selected and brought into view only if hidden. A tree not
     * opened before opens centered on them. FT-162: from a person opened in the calendar, back to
     * the calendar, and the tree under it keeps its own selection.
     */
    fun backToTree() {
        val personScreen = _state.value.personScreen ?: return
        if (backToCalendar(personScreen.treeId)) return
        val screen = _state.value.treeScreen?.takeIf { it.treeId == personScreen.treeId }
        navigate(
            Route.Tree(personScreen.treeId, screen?.view ?: TreeViewKind.FULL, screen?.rootPersonId ?: personScreen.personId),
        )
        selectPerson(personScreen.personId)
        if (screen != null) revealSelected(personScreen.personId)
    }

    /**
     * From a person page to the tree centred on that person, keeping the view
     * last used there (FT-006 "Show in tree"), with the person selected.
     */
    fun showInTree() {
        val personScreen = _state.value.personScreen ?: return
        val screen = _state.value.treeScreen?.takeIf { it.treeId == personScreen.treeId }
        navigate(Route.Tree(personScreen.treeId, screen?.view ?: TreeViewKind.FULL, personScreen.personId))
        selectPerson(personScreen.personId)
        moveCanvas(personScreen.personId, CanvasMove.Kind.CENTER)
    }

    /** Opens a relative's page in the same tree; the URL changes, so back returns here. */
    fun openPerson(personId: String) {
        val personScreen = _state.value.personScreen ?: return
        navigate(Route.Person(personScreen.treeId, personId))
    }

    fun dismissNotice() = updateTreeScreen(null) { it.copy(notice = null) }

    fun clearFormError() = _state.update { it.copy(form = FormState(submitting = it.form.submitting)) }

    fun createTree(name: String, onCreated: () -> Unit) {
        if (Validation.validateTreeName(name).isNotEmpty()) return formError(FormError.NAME_REQUIRED)
        submit { owner, version ->
            val tree = api.createTree(name.trim())
            if (!isCurrent(owner)) return@submit
            loadTrees()
            // Open the new tree unless the user has moved on meanwhile.
            if (formIsCurrent(owner, version)) {
                onCreated()
                navigate(Route.Tree(tree.id))
            }
        }
    }

    fun createPerson(input: PersonInput, onCreated: () -> Unit) {
        val screen = _state.value.treeScreen ?: return
        // FT-132: the life dates are checked here as on the server; each field also says why.
        newPersonFormError(PersonEditor.problemsOfNew(input))?.let { return formError(it) }
        submit { owner, version ->
            val response = api.createPerson(screen.treeId, personCreateRequest(input))
            lastPersonCreate = null
            val viewer = viewerFor(currentScreen(screen.instance))
            updateScreen(owner, screen.instance) { current ->
                current.copy(
                    selectedPersonId = response.person.id,
                    notice = response.possibleDuplicates.takeIf { it.isNotEmpty() }?.let { candidates ->
                        Notice.PossibleDuplicates(
                            createdPersonId = response.person.id,
                            candidates = candidates.map { DuplicateMatch(it.person.id, viewer?.displayName(it.person)) },
                        )
                    },
                )
            }
            if (formIsCurrent(owner, version)) onCreated()
            if (isCurrent(owner)) refreshTree(screen.instance)
        }
    }

    // --- FT-114: the relationship editor -------------------------------------------------

    /**
     * Opens the shared relationship editor (FT-110 contract §2) over the tree screen or a
     * person page, when this account may edit relationships there. One draft at a time; it
     * lives in [AppState.editor] until saved, discarded, the tree is left or the session ends.
     */
    fun openRelationshipEditor(start: EditorStart) {
        val current = _state.value
        // FT-129: a hidden draft is never replaced; asking for another flow shows it again
        // (*Resume editing*), where Cancel offers the usual discard question.
        if (current.editor != null) {
            if (current.editor.view !is EditorView.PickOnTree) showSidebar()
            return
        }
        if (current.removal?.sending == true) return
        // FT-132: Edit person open on the page is finished or cancelled first.
        if (current.personEditor != null) return
        val treeId = routeTreeId() ?: return
        // A merge, the proposals or the activity pane on screen is closed first (one flow at a time).
        val panes = current.treeScreen?.takeIf { current.route is Route.Tree }
        if (panes != null && (panes.merge != null || panes.proposals != null || panes.activity != null)) return
        if (!canEditRelationships()) return
        val graph = editorGraph(treeId) ?: return
        val draft = RelationshipEditor.open(nextInstance++, treeId, start, graph) ?: return
        _state.update { state ->
            // FT-115: the drop menu, if open, is replaced by the flow it led to.
            // FT-120: so does a removal's confirmation in the family details it was opened from.
            // FT-129: a flow started while the side panel is hidden shows it, as the editor lives there.
            state.copy(
                editor = draft,
                removal = null,
                // FT-153: someone just found no longer moves the canvas, whose end would take the editor's focus.
                treeScreen = state.treeScreen?.let { it.copy(dropMenu = null, sidebarCollapsed = false, finder = null, move = it.move?.takeUnless { move -> move.kind == CanvasMove.Kind.FIND }) },
            )
        }
    }

    /** A change the user made in the editor; ignored while it saves. */
    fun editRelationship(action: EditorAction) {
        val draft = _state.value.editor ?: return
        if (draft.saving || (draft.view as? EditorView.NewPerson)?.saving == true) return
        val graph = editorGraph(draft.treeId) ?: return
        // Picking on the tree is offered on the tree screen only.
        if (action is EditorAction.OpenPickOnTree && _state.value.route !is Route.Tree) return
        updateEditor(draft.id) { RelationshipEditor.reduce(it, action, graph) }
    }

    /**
     * Back, Escape or the editor's ← (§6): a nested view (search, new person, picking on the
     * tree, the discard question) returns to the editor with the draft intact; the editor
     * itself closes when nothing changed and asks before discarding otherwise. Nothing is
     * ever saved on Back. True when the editor was open.
     */
    fun editorBack(): Boolean {
        val draft = _state.value.editor ?: return false
        val next: RelationshipDraft? = when (val view = draft.view) {
            is EditorView.NewPerson -> if (view.saving) draft else draft.copy(view = EditorView.Form, error = null)
            is EditorView.Search, is EditorView.PickOnTree, EditorView.ConfirmDiscard -> draft.copy(view = EditorView.Form, error = null)
            EditorView.Form -> closeOrAsk(draft)
        }
        _state.update { if (it.editor?.id == draft.id) it.copy(editor = next) else it }
        return true
    }

    /** Cancel or ✕: leaves the flow, asking first when something changed. */
    fun cancelRelationshipEditor() {
        val draft = _state.value.editor ?: return
        if (draft.view != EditorView.Form) {
            editorBack()
            return
        }
        _state.update { if (it.editor?.id == draft.id) it.copy(editor = closeOrAsk(draft)) else it }
    }

    /**
     * Leaves this draft for another flow (*Add parent* offered when a sibling has no recorded
     * parents). Nothing was saved, so nothing is lost but the draft's own choices.
     */
    fun discardAndOpen(start: EditorStart) {
        val draft = _state.value.editor ?: return
        if (draft.saving) return
        _state.update { if (it.editor?.id == draft.id) it.copy(editor = null) else it }
        openRelationshipEditor(start)
    }

    /** "Discard": the draft is dropped; nothing was saved. */
    fun discardRelationshipDraft() {
        _state.update { if (it.editor?.view == EditorView.ConfirmDiscard) it.copy(editor = null) else it }
    }

    private fun closeOrAsk(draft: RelationshipDraft): RelationshipDraft? = when {
        draft.saving -> draft
        draft.changed -> draft.copy(view = EditorView.ConfirmDiscard, error = null)
        else -> null
    }

    /**
     * Saves the draft once nothing is missing, nothing blocks it and a third biological
     * parent is confirmed ([confirm]: *This is correct*). Creates carry a request ID made
     * once per save and reused while the same save is sent again (FT-113), so a retry after
     * a lost response never saves twice; the draft, and so the ID and any confirmation,
     * never outlives the session. A late answer for another draft or session is dropped.
     */
    fun saveRelationship(confirm: Boolean = false) {
        val current = _state.value.editor ?: return
        if (current.saving || current.view != EditorView.Form) return
        val graph = editorGraph(current.treeId) ?: return
        if (!canEditRelationships()) {
            closeEditor(current.id)
            return
        }
        val draft = if (confirm) current.copy(confirmBiologicalParents = true) else current
        val check = RelationshipEditor.check(draft, graph)
        val plan = check.plan
        val needsConfirmation = (check.warnsBiologicalParents || draft.serverWarnsBiologicalParents) && !draft.confirmBiologicalParents
        if (plan == null || needsConfirmation) {
            updateEditor(draft.id) { it.copy(showMissing = true, error = if (check.missing.isNotEmpty()) EditorError.MISSING else null) }
            return
        }
        val requestId = draft.sent?.takeIf { it.plan == plan }?.requestId ?: newRequestId()
        val sending = draft.copy(saving = true, error = null, showMissing = true, sent = SentSave(plan, requestId))
        _state.update { if (it.editor?.id == draft.id) it.copy(editor = sending) else it }
        inSession { owner ->
            val result = try {
                send(sending.treeId, plan, requestId)
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (isCurrent(owner)) updateEditor(sending.id) { failedSave(it, e) }
                return@inSession
            }
            if (!isCurrent(owner)) return@inSession
            // FT-115: an applied save selects the family it recorded; a queued one draws and selects nothing.
            val saved = (result as? WriteResult.Applied)?.value?.id?.let { CanvasTarget.Family(it) }
            finishEditor(sending, if (result is WriteResult.Queued) Notice.RelationshipQueued else Notice.RelationshipSaved, saved)
        }
    }

    private suspend fun send(treeId: String, plan: SavePlan, requestId: String): WriteResult<UnionDto> = when (plan) {
        is SavePlan.Partnership -> api.createUnion(
            treeId,
            CreateUnionRequest(
                partner1Id = plan.partner1,
                partner2Id = plan.partner2,
                type = plan.type.name,
                startDate = plan.startDate,
                endDate = plan.endDate,
                endReason = plan.endReason?.name,
                requestId = requestId,
            ),
        )
        is SavePlan.LinkChild -> api.addChild(
            treeId,
            plan.unionId,
            AddUnionChildRequest(plan.child, parentDtos(plan.parents), requestId, plan.confirm),
        )
        // §3.3: a family recorded from parenthood has an unknown type; FT-122: queued as one proposal when it needs approval.
        is SavePlan.NewFamilyWithChild -> api.createUnionWithChild(
            treeId,
            CreateUnionWithChildRequest(
                partner1Id = plan.partner1,
                partner2Id = plan.partner2,
                type = UnionType.UNKNOWN.name,
                childId = plan.child,
                parents = parentDtos(plan.parents),
                requestId = requestId,
                confirmBiologicalParents = plan.confirm,
            ),
        )
        is SavePlan.UpdatePartnership -> api.updateUnion(
            treeId,
            plan.unionId,
            UpdateUnionRequest(
                partner1Id = plan.partner1,
                partner2Id = plan.partner2,
                type = plan.type.name,
                startDate = plan.startDate,
                endDate = plan.endDate,
                version = plan.version,
                endReason = plan.endReason?.name,
            ),
        )
        is SavePlan.UpdateChildRelation -> api.updateChild(
            treeId,
            plan.unionId,
            plan.child,
            UpdateUnionChildRequest(parentDtos(plan.parents), plan.version, plan.confirm),
        )
    }

    private fun parentDtos(parents: Map<String, ChildRelation>): List<ParentRelationDto> =
        parents.map { (parent, relation) -> ParentRelationDto(parent, relation.name) }

    private fun failedSave(draft: RelationshipDraft, e: ApiException): RelationshipDraft {
        val done = draft.copy(saving = false)
        return if (e.code == ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS) {
            done.copy(serverWarnsBiologicalParents = true, confirmBiologicalParents = false, error = null)
        } else {
            done.copy(error = editorErrorFor(e))
        }
    }

    /** Applied or queued: the editor closes and the screen it was over says so and reloads. */
    private fun finishEditor(draft: RelationshipDraft, notice: Notice, saved: CanvasTarget? = null) {
        if (_state.value.editor?.id != draft.id) return
        _state.update { it.copy(editor = null) }
        val route = _state.value.route
        _state.value.treeScreen?.takeIf { it.treeId == draft.treeId }?.let { screen ->
            // The selected person and the viewport stay; the canvas brings the new family into view if it is hidden.
            // FT-120: an edit opened from a child's line keeps that line selected.
            if (route is Route.Tree) {
                updateTreeScreen(screen.instance) {
                    it.copy(notice = notice, selectedFamily = saved?.takeIf { s -> unionOf(it.selectedFamily) != unionOf(s) } ?: it.selectedFamily)
                }
            }
            refreshTree(screen.instance)
        }
        _state.value.personScreen?.takeIf { it.treeId == draft.treeId && isOnRoute(route, it) }?.let { page ->
            updatePersonScreen(page.instance) { it.copy(notice = notice) }
            loadPersonFamily(page.instance)
        }
    }

    /**
     * "Load the latest and review" after a conflict: the tree is read again, the draft keeps
     * every choice and now edits the record as it is ([RelationshipEditor.rebase]).
     */
    fun reloadForReview() {
        val draft = _state.value.editor ?: return
        if (draft.saving || (draft.error != EditorError.CHANGED && draft.error != EditorError.CHANGED_OFFLINE)) return
        updateEditor(draft.id) { it.copy(error = null, saving = true) }
        inSession { owner ->
            // PR #41 review: through the cache-aware load, so an answer from the mobile offline
            // copy is recognized as such and never taken for the latest version.
            val result = load { sortedGraph(api.graph(draft.treeId).also { requireRoute(it.treeId, draft.treeId) }) }
            if (!isCurrent(owner)) return@inSession
            val graph = (result as? Loadable.Ready)?.takeIf { it.savedAt == null }?.value
            if (graph == null) {
                // Offline (a saved copy, or nothing reachable): nothing on screen changes and the
                // conflict stays open, with the choices kept, until the server answers.
                val failure = (result as? Loadable.Failed)?.failure
                val error = if (failure == null || failure == ApiFailure.UNAVAILABLE) {
                    EditorError.CHANGED_OFFLINE
                } else {
                    editorErrorFor(ApiException(failure))
                }
                updateEditor(draft.id) { it.copy(saving = false, error = error) }
                return@inSession
            }
            _state.value.treeScreen?.takeIf { it.treeId == draft.treeId }?.let { screen ->
                updateTreeScreen(screen.instance) { it.copy(graph = Loadable.Ready(graph)) }
            }
            _state.value.personScreen?.takeIf { it.treeId == draft.treeId }?.let { page ->
                updatePersonScreen(page.instance) { it.copy(graph = Loadable.Ready(graph)) }
            }
            updateEditor(draft.id) { RelationshipEditor.rebase(it.copy(saving = false), graph) }
        }
    }

    /**
     * *New person…* inside the editor: a separate write that saves the person at once (§3.6),
     * then fills the slot and returns to the draft. A failure keeps what was typed; nothing is
     * queued or sent later.
     */
    fun createPersonInEditor() {
        val draft = _state.value.editor ?: return
        val view = draft.view as? EditorView.NewPerson ?: return
        if (view.saving) return
        if (!canEditRelationships()) {
            closeEditor(draft.id)
            return
        }
        val fields = view.fields
        val problems = PersonEditor.problemsOfNew(fields.toInput())
        val problem = when {
            PersonFormProblem.NAME_REQUIRED in problems -> EditorError.NAME_REQUIRED
            PersonFormProblem.BIRTH_DATE_INVALID in problems || PersonFormProblem.DEATH_DATE_INVALID in problems -> EditorError.NEW_PERSON_DATE_INVALID
            PersonFormProblem.OUT_OF_ORDER in problems -> EditorError.NEW_PERSON_DATES_OUT_OF_ORDER
            else -> null
        }
        if (problem != null) {
            updateEditor(draft.id) { it.copy(error = problem) }
            return
        }
        updateEditor(draft.id) { it.copy(view = view.copy(saving = true), error = null) }
        inSession { owner ->
            val response = try {
                api.createPerson(draft.treeId, personCreateRequest(fields.toInput()))
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (isCurrent(owner)) {
                    updateEditor(draft.id) { current ->
                        val nested = current.view as? EditorView.NewPerson
                        current.copy(view = nested?.copy(saving = false) ?: current.view, error = editorErrorFor(e))
                    }
                }
                return@inSession
            }
            lastPersonCreate = null
            if (!isCurrent(owner)) return@inSession
            val created = response.person
            updateEditor(draft.id) { current ->
                val graph = editorGraph(current.treeId)?.let { it.copy(people = it.people + created) } ?: return@updateEditor current
                RelationshipEditor.reduce(current.copy(view = EditorView.Form), EditorAction.ChoosePerson(view.slot, created.id), graph).copy(
                    createdPeople = current.createdPeople + created.id,
                    newPerson = NewPersonFields(),
                    possibleDuplicates = response.possibleDuplicates.map { it.person.id },
                )
            }
            refreshEditorScreens(draft.treeId)
        }
    }

    // --- FT-132: new people's life dates and Edit person ----------------------------------

    /**
     * The last person create sent and its request ID: the same form sent again (a retry after a
     * lost answer) reuses the ID, so the server returns the person it created instead of a second
     * one. Any other create gets a new ID; a success forgets it.
     */
    private var lastPersonCreate: Pair<CreatePersonRequest, String>? = null

    private fun personCreateRequest(input: PersonInput): CreatePersonRequest {
        val request = PersonEditor.createRequest(input, requestId = null)
        val requestId = lastPersonCreate?.takeIf { it.first == request }?.second ?: newRequestId()
        lastPersonCreate = request to requestId
        return request.copy(requestId = requestId)
    }

    private fun newPersonFormError(problems: Set<PersonFormProblem>): FormError? = when {
        PersonFormProblem.NAME_REQUIRED in problems -> FormError.NAME_REQUIRED
        PersonFormProblem.BIRTH_DATE_INVALID in problems || PersonFormProblem.DEATH_DATE_INVALID in problems -> FormError.DATE_INVALID
        PersonFormProblem.OUT_OF_ORDER in problems -> FormError.LIFE_DATES_OUT_OF_ORDER
        else -> null
    }

    /**
     * FT-132: opens Edit person over the person page on screen, for a person the caller may see
     * and an account that may edit there (the server decides each save; out of their branches it
     * is queued). One flow at a time: not while the relationship editor, a family's details or a
     * removal is open. Needs the page's events, so recorded life dates are shown, never guessed.
     */
    fun openPersonEditor() {
        val current = _state.value
        if (current.editor != null || current.personEditor != null || current.removal != null) return
        val route = current.route as? Route.Person ?: return
        val page = current.personScreen?.takeIf { isOnRoute(route, it) } ?: return
        if (page.selectedFamily != null) return
        val account = current.account.valueOrNull ?: return
        val tree = page.tree.valueOrNull ?: return
        if (!canEditPerson(page, Viewer(tree, account))) return
        val person = page.person.valueOrNull ?: return
        val events = page.events.valueOrNull ?: return
        _state.update { it.copy(personEditor = PersonEditor.open(nextInstance++, page.treeId, person, events), accountMenuOpen = false) }
    }

    /** A change typed in Edit person; ignored while it saves. Any open question or error goes. */
    fun editPerson(change: (PersonEditorState) -> PersonEditorState) {
        val state = _state.value.personEditor ?: return
        if (state.saving) return
        updatePersonEditor(state.id) { current ->
            val keep = current.error == PersonEditError.CHANGED || current.error == PersonEditError.CHANGED_OFFLINE
            change(current).copy(error = current.error.takeIf { keep }, confirmDiscard = false)
        }
    }

    /**
     * Saves Edit person as one unit (FT-132 save unit: the person and their birth and death events
     * in one request and one transaction). Problems are shown instead while any remain; an
     * unchanged form just closes. The request ID is made once per save and reused while the same
     * save is sent again, so a retry after a lost answer never saves twice or duplicates an event.
     * Applied: the page shows the person, timeline and family again. Queued: the page says so and
     * shows nothing new. A failure keeps everything typed; nothing is resent on its own.
     */
    fun savePersonEditor() {
        val state = _state.value.personEditor ?: return
        if (state.saving) return
        val check = PersonEditor.check(state)
        val request = check.request
        if (request == null) {
            updatePersonEditor(state.id) { it.copy(showProblems = true, confirmDiscard = false) }
            return
        }
        if (!check.changes) {
            closePersonEditor(state.id)
            return
        }
        val requestId = state.sent?.takeIf { it.request == request }?.requestId ?: newRequestId()
        updatePersonEditor(state.id) { it.copy(saving = true, error = null, confirmDiscard = false, sent = SentPersonSave(request, requestId)) }
        inSession { owner ->
            val response = try {
                api.savePerson(state.treeId, state.personId, request.copy(requestId = requestId))
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (isCurrent(owner)) updatePersonEditor(state.id) { it.copy(saving = false, error = personEditErrorFor(e)) }
                return@inSession
            }
            if (!isCurrent(owner)) return@inSession
            closePersonEditor(state.id)
            val applied = response.queued.isEmpty()
            val notice = if (applied) Notice.PersonSaved else Notice.PersonQueued(response.queued.size)
            val route = _state.value.route
            _state.value.personScreen?.takeIf { it.treeId == state.treeId && Route.sameId(it.personId, state.personId) && isOnRoute(route, it) }?.let { page ->
                updatePersonScreen(page.instance) { it.copy(notice = notice, person = if (applied) Loadable.Ready(response.person) else it.person) }
                if (applied) {
                    loadPersonTimeline(page.instance)
                    loadPersonFamily(page.instance)
                }
            }
            if (applied) _state.value.treeScreen?.takeIf { it.treeId == state.treeId }?.let { refreshTree(it.instance) }
        }
    }

    /**
     * After a `409` without a code: *Load the latest* reads the person and their events again and
     * keeps what was typed against them ([PersonEditor.rebase]). An answer from the mobile offline
     * copy is never taken for the latest; the conflict stays open.
     */
    fun reloadPersonEditor() {
        val state = _state.value.personEditor ?: return
        if (state.saving || (state.error != PersonEditError.CHANGED && state.error != PersonEditError.CHANGED_OFFLINE)) return
        updatePersonEditor(state.id) { it.copy(saving = true, error = null) }
        inSession { owner ->
            val person = load { api.person(state.treeId, state.personId).also { requireRoute(it.id, state.personId) } }
            val events = if (person is Loadable.Ready && person.savedAt == null) load { api.events(state.treeId, state.personId) } else null
            if (!isCurrent(owner)) return@inSession
            val fresh = (person as? Loadable.Ready)?.takeIf { it.savedAt == null }?.value
            val freshEvents = (events as? Loadable.Ready)?.takeIf { it.savedAt == null }?.value
            if (fresh == null || freshEvents == null) {
                val failure = (person as? Loadable.Failed)?.failure ?: (events as? Loadable.Failed)?.failure
                val error = if (failure == null || failure == ApiFailure.UNAVAILABLE) PersonEditError.CHANGED_OFFLINE else personEditErrorFor(ApiException(failure))
                updatePersonEditor(state.id) { it.copy(saving = false, error = error) }
                return@inSession
            }
            val route = _state.value.route
            _state.value.personScreen?.takeIf { it.treeId == state.treeId && Route.sameId(it.personId, state.personId) && isOnRoute(route, it) }?.let { page ->
                updatePersonScreen(page.instance) { it.copy(person = Loadable.Ready(fresh), events = Loadable.Ready(freshEvents)) }
            }
            if (fresh.redacted) {
                closePersonEditor(state.id)
                return@inSession
            }
            updatePersonEditor(state.id) { PersonEditor.rebase(it.copy(saving = false), fresh, freshEvents) }
        }
    }

    /** Cancel, ✕, Back or Escape: closes Edit person, asking first when something was changed. Nothing is saved. */
    fun cancelPersonEditor(): Boolean {
        val state = _state.value.personEditor ?: return false
        when {
            state.saving -> Unit
            state.confirmDiscard -> updatePersonEditor(state.id) { it.copy(confirmDiscard = false) }
            state.changed -> updatePersonEditor(state.id) { it.copy(confirmDiscard = true, error = null) }
            else -> closePersonEditor(state.id)
        }
        return true
    }

    /** "Discard": the changes are dropped; nothing was saved. */
    fun discardPersonEditor() {
        val state = _state.value.personEditor ?: return
        if (state.confirmDiscard && !state.saving) closePersonEditor(state.id)
    }

    private fun updatePersonEditor(id: Long, change: (PersonEditorState) -> PersonEditorState) = _state.update { state ->
        val editor = state.personEditor
        if (editor == null || editor.id != id) state else state.copy(personEditor = change(editor))
    }

    private fun closePersonEditor(id: Long) = _state.update { if (it.personEditor?.id == id) it.copy(personEditor = null) else it }

    /**
     * FT-115: a family tapped while picking the other parent on the tree: a family of the
     * chosen parent fills the other parent (its other partner, or *Unspecified* for a
     * one-parent family) and the family together. Anything else is explained, not guessed.
     */
    private fun pickFamilyOnTree(draft: RelationshipDraft, view: EditorView.PickOnTree, target: CanvasTarget) {
        val graph = editorGraph(draft.treeId) ?: return
        val unionId = when (target) {
            is CanvasTarget.Family -> target.unionId
            is CanvasTarget.ChildLink -> target.unionId
            is CanvasTarget.Person -> return pickOnTree(draft, view, target.personId)
        }
        val union = graph.unions.firstOrNull { it.id == unionId } ?: return
        val parent = RelationshipEditor.check(draft, graph).parent
        if (view.slot != PersonSlot.OTHER_PARENT) {
            updateEditor(draft.id) { it.copy(error = EditorError.PICKED_NOT_A_PERSON) }
            return
        }
        if (parent == null || parent !in union.partners()) {
            updateEditor(draft.id) { it.copy(error = EditorError.PICKED_WRONG_FAMILY) }
            return
        }
        val other = union.partners().firstOrNull { it != parent }?.let { OtherParent.Person(it) } ?: OtherParent.Unspecified
        updateEditor(draft.id) { current ->
            val withParent = RelationshipEditor.reduce(current, EditorAction.SetOtherParent(other), graph)
            RelationshipEditor.reduce(withParent, EditorAction.SetFamily(union.id), graph).copy(view = EditorView.Form)
        }
    }

    /** Picking on the tree (§3, *Pick on tree*): a private placeholder or someone already chosen is refused. */
    private fun pickOnTree(draft: RelationshipDraft, view: EditorView.PickOnTree, personId: String) {
        val graph = editorGraph(draft.treeId) ?: return
        val person = graph.people.firstOrNull { it.id == personId } ?: return
        updateEditor(draft.id) {
            if (person.redacted) it.copy(error = EditorError.PICKED_PRIVATE) else RelationshipEditor.reduce(it, EditorAction.ChoosePerson(view.slot, personId), graph)
        }
    }

    /** Whether this account may add or change relationships on the screen shown now (UI only; the server decides). */
    fun canEditRelationships(): Boolean {
        val current = _state.value
        val account = current.account.valueOrNull ?: return false
        return when (val route = current.route) {
            is Route.Tree -> current.treeScreen?.takeIf { it.treeId == route.treeId }?.let { screen ->
                viewerFor(screen)?.let { canEditGraph(screen, it) }
            } ?: false
            is Route.Person -> current.personScreen?.takeIf { isOnRoute(route, it) }?.let { page ->
                page.tree.valueOrNull?.let { canEditFromPage(page, Viewer(it, account)) }
            } ?: false
            else -> false
        }
    }

    fun dismissPersonNotice() {
        val page = _state.value.personScreen ?: return
        updatePersonScreen(page.instance) { it.copy(notice = null) }
    }

    private fun routeTreeId(): String? = when (val route = _state.value.route) {
        is Route.Tree -> route.treeId
        is Route.Person -> route.treeId
        else -> null
    }

    /** The tree the editor checks against: the screen on the current route, for the draft's tree. */
    private fun editorGraph(treeId: String): TreeGraphDto? {
        val current = _state.value
        return when (val route = current.route) {
            is Route.Tree -> current.treeScreen?.takeIf { it.treeId == treeId && route.treeId == treeId }?.graph?.valueOrNull
            is Route.Person -> current.personScreen?.takeIf { it.treeId == treeId && isOnRoute(route, it) }?.graph?.valueOrNull
            else -> null
        }
    }

    private fun refreshEditorScreens(treeId: String) {
        val route = _state.value.route
        _state.value.treeScreen?.takeIf { it.treeId == treeId }?.let { refreshTree(it.instance) }
        _state.value.personScreen?.takeIf { it.treeId == treeId && isOnRoute(route, it) }?.let { loadPersonFamily(it.instance) }
    }

    private fun updateEditor(id: Long, change: (RelationshipDraft) -> RelationshipDraft) = _state.update { state ->
        val draft = state.editor
        if (draft == null || draft.id != id) state else state.copy(editor = change(draft))
    }

    private fun closeEditor(id: Long) = _state.update { if (it.editor?.id == id) it.copy(editor = null) else it }

    // --- FT-011: accepting an invitation link ---------------------------------------------

    /**
     * The invitation of the join page on screen, held for this tab only: in memory, and in
     * sessionStorage so it survives the sign-in redirect. Kept until a definitive answer
     * (accepted, or refused with `404`/`409`/`403`/`400`), sign-out, or leaving the page.
     */
    private var invitation: InvitationLink? = null

    /**
     * Accepts the invitation on the join page with the signed-in account; the server
     * decides who that is (token issuer and subject) and checks everything again. On
     * success the trees are reloaded and the tree opens. FT-149: everything read of that tree
     * before joining (a refusal, an answer still on its way, an offline copy) is dropped first.
     */
    fun acceptInvitation() {
        val screen = _state.value.joinScreen ?: return
        if (screen.accepting || _state.value.route != Route.JoinTree(screen.treeId)) return
        val link = invitationFor(screen.treeId)
            ?: return updateJoin(screen.instance) { it.copy(hasInvitation = false, error = null) }
        updateJoin(screen.instance) { it.copy(accepting = true, error = null) }
        inSession { owner ->
            try {
                api.redeemInvitation(link.treeId, link.token)
                if (invitation === link) dropInvitation()
                offline?.forgetTree(link.treeId)
                if (!isCurrent(owner)) return@inSession
                loadTrees()
                _state.update { if (Route.sameId(it.treeScreen?.treeId.orEmpty(), link.treeId)) it.copy(treeScreen = null) else it }
                val route = _state.value.route
                if (_state.value.joinScreen?.instance == screen.instance) {
                    navigate(Route.Tree(link.treeId))
                } else if ((route is Route.Tree && Route.sameId(route.treeId, link.treeId)) || (route is Route.Person && Route.sameId(route.treeId, link.treeId))) {
                    // The user went back to the tree before the answer came: its page loads again.
                    showRoute(route)
                }
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                val retryable = e.failure in RETRYABLE_JOIN_FAILURES
                if (!retryable && invitation === link) dropInvitation()
                if (isCurrent(owner)) {
                    updateJoin(screen.instance) {
                        it.copy(accepting = false, hasInvitation = retryable, error = joinErrorFor(e.failure))
                    }
                }
            }
        }
    }

    /**
     * Takes an invitation link's token out of the address bar: the URL is replaced by the
     * bare join route before anything else reads it, malformed links included. A
     * well-formed link is kept for this tab (replacing any earlier one). True when the URL
     * was a link.
     */
    private fun takeInvitationFromUrl(): Boolean {
        val url = UrlParts(bridge.currentUrl())
        if (!url.fragmentIsRoute || !InvitationLink.isLink(url.fragment)) return false
        val route = Route.parse(url.fragment)
        bridge.replaceUrl(url.base + "#" + route.toFragment())
        dropInvitation()
        InvitationLink.parse(url.fragment)?.let(::keepInvitation)
        return true
    }

    private fun keepInvitation(link: InvitationLink) {
        invitation = link
        try {
            bridge.sessionSet(INVITATION_KEY, link.encode())
        } catch (e: BrowserFeatureException) {
            // Kept in memory only: accepting works in this page, but not across a sign-in redirect.
        }
    }

    /** The held invitation for [treeId] (restored after a sign-in redirect), or null; one for another tree is dropped. */
    private fun invitationFor(treeId: String): InvitationLink? {
        if (invitation == null) {
            invitation = try {
                bridge.sessionGet(INVITATION_KEY)?.let(InvitationLink::decode)
            } catch (e: BrowserFeatureException) {
                null
            }
        }
        val held = invitation ?: return null
        if (Route.sameId(held.treeId, treeId)) return held
        dropInvitation()
        return null
    }

    private fun dropInvitation() {
        invitation = null
        bridge.sessionRemove(INVITATION_KEY)
    }

    private fun updateJoin(instance: Long, change: (JoinScreen) -> JoinScreen) = _state.update { state ->
        val screen = state.joinScreen
        if (screen == null || screen.instance != instance) state else state.copy(joinScreen = change(screen))
    }

    // --- FT-007: merging two records of one person (owner only) ------------------------

    /**
     * Opens the merge on the tree screen, for the owner only, with one or both
     * records already chosen (from the duplicate notice or the selected person).
     */
    fun startMerge(firstId: String? = null, secondId: String? = null) {
        val screen = _state.value.treeScreen ?: return
        // FT-114 (PR #41 review): one flow at a time; a relationship draft (also while picking
        // on the tree) is finished or discarded first, so Back always unwinds what is shown.
        if (_state.value.editor != null) return
        if (viewerFor(screen)?.canWrite != true) return
        val merge = MergeState(id = nextInstance++).withPeople(firstId, secondId)
        updateTreeScreen(screen.instance) { it.copy(merge = merge, activity = null) }
        loadMergeRecords(screen.instance, merge.id)
    }

    fun chooseFirstForMerge(personId: String) = chooseMergePeople { it.withPeople(personId, it.secondId) }

    fun chooseSecondForMerge(personId: String) = chooseMergePeople { it.withPeople(it.firstId, personId) }

    /** The record that is kept. Changing it asks again which record is removed. */
    fun chooseSurvivor(personId: String) = updateMerge(null, null) { merge ->
        if (merge.records?.valueOrNull?.byId(personId) == null) merge else merge.copy(survivorId = personId, retiredConfirmed = false, error = null)
    }

    /** For a differing [field], keep the value of [personId] (one of the two records). */
    fun chooseMergeValue(field: MergeField, personId: String) = updateMerge(null, null) { merge ->
        if (merge.records?.valueOrNull?.byId(personId) == null) merge else merge.copy(choices = merge.choices + (field to personId), error = null)
    }

    fun confirmRetired(confirmed: Boolean) = updateMerge(null, null) { it.copy(retiredConfirmed = confirmed, error = null) }

    fun cancelMerge() = updateTreeScreen(null) { if (it.merge?.submitting == true) it else it.copy(merge = null) }

    /**
     * Sends the owner's decision: both reviewed versions and, for every field that
     * differs, the side whose value is kept. Checked here first (survivor, every
     * difference chosen, retired record confirmed, no relationship blocker), so the
     * request only goes out complete. A `409` reloads both records and the tree and
     * asks the owner to review again.
     */
    fun submitMerge() {
        val screen = _state.value.treeScreen ?: return
        val merge = screen.merge ?: return
        if (merge.submitting) return
        val records = merge.records?.valueOrNull ?: return
        val survivor = records.byId(merge.survivorId) ?: return mergeError(MergeError.SURVIVOR_REQUIRED)
        val retired = records.other(survivor.id) ?: return mergeError(MergeError.SURVIVOR_REQUIRED)
        val differing = differingFields(survivor, retired)
        if (differing.any { merge.choices[it] != survivor.id && merge.choices[it] != retired.id }) {
            return mergeError(MergeError.CHOICES_REQUIRED)
        }
        if (!merge.retiredConfirmed) return mergeError(MergeError.CONFIRMATION_REQUIRED)
        val graph = screen.graph.valueOrNull
        if (graph != null && PersonMerge.relationshipConflicts(survivor.id, retired.id, graph.unions).isNotEmpty()) {
            return mergeError(MergeError.RELATIONSHIPS)
        }
        val request = MergePeopleRequest(
            survivorId = survivor.id,
            survivorVersion = survivor.version,
            retiredId = retired.id,
            retiredVersion = retired.version,
            choices = differing.associate { field ->
                field.name to (if (merge.choices[field] == survivor.id) MergeSide.SURVIVOR else MergeSide.RETIRED).name
            },
        )
        updateMerge(screen.instance, merge.id) { it.copy(submitting = true, error = null) }
        inSession { owner ->
            try {
                val result = api.mergePeople(screen.treeId, request)
                if (isCurrent(owner)) onMerged(screen, merge.id, result)
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                if (e.failure == ApiFailure.CONFLICT) {
                    // The values or relationships may have changed: review everything again.
                    updateMerge(screen.instance, merge.id) {
                        it.copy(submitting = false, error = MergeError.CHANGED, choices = emptyMap(), retiredConfirmed = false)
                    }
                    loadMergeRecords(screen.instance, merge.id)
                    refreshTree(screen.instance)
                } else {
                    updateMerge(screen.instance, merge.id) { it.copy(submitting = false, error = mergeErrorFor(e.failure)) }
                }
            }
        }
    }

    /**
     * After a merge: the merge and the duplicate notice (which may name the retired
     * record) are dropped, the survivor replaces the retired person as selection and
     * root, the tree reloads, and the survivor's page opens. If the owner has left the
     * tree meanwhile, only the reload happens.
     */
    private fun onMerged(screen: TreeScreen, mergeId: Long, result: MergePeopleResponse) {
        val survivorId = result.survivor.id
        val retiredId = result.retiredId
        val current = currentScreen(screen.instance)
        if (current?.merge?.id == mergeId) {
            updateTreeScreen(screen.instance) {
                it.copy(
                    merge = null,
                    notice = null,
                    selectedPersonId = survivorId,
                    rootPersonId = if (it.rootPersonId == retiredId) survivorId else it.rootPersonId,
                )
            }
        }
        refreshTree(screen.instance)
        val route = _state.value.route
        if (current?.merge?.id != mergeId || route !is Route.Tree || route.treeId != screen.treeId) return
        // Replace a root that no longer exists first, so "back" from the profile lands on a valid view.
        if (route.rootPersonId == retiredId) navigate(route.copy(rootPersonId = survivorId))
        navigate(Route.Person(screen.treeId, survivorId))
    }

    private fun chooseMergePeople(change: (MergeState) -> MergeState) {
        val screen = _state.value.treeScreen ?: return
        val merge = screen.merge ?: return
        if (merge.submitting) return
        val changed = change(merge)
        if (changed == merge) return
        updateMerge(screen.instance, merge.id) { changed }
        loadMergeRecords(screen.instance, merge.id)
    }

    /** New picks drop everything decided about the previous pair. */
    private fun MergeState.withPeople(firstId: String?, secondId: String?): MergeState =
        if (firstId == this.firstId && secondId == this.secondId && records != null) {
            this
        } else {
            MergeState(
                id = id,
                firstId = firstId,
                secondId = secondId,
                error = if (firstId != null && firstId == secondId) MergeError.SAME_PERSON else null,
            )
        }

    /** Fetches both chosen records fresh, so the versions sent are the ones the owner reviews. */
    private fun loadMergeRecords(instance: Long, mergeId: Long) {
        val screen = currentScreen(instance) ?: return
        val merge = screen.merge?.takeIf { it.id == mergeId } ?: return
        val first = merge.firstId ?: return
        val second = merge.secondId ?: return
        if (first == second) return
        // A fresh generation per read: the IDs alone don't tell two reads of the same pair apart.
        val load = nextInstance++
        updateMerge(instance, mergeId) { it.copy(records = Loadable.Loading, recordsLoad = load) }
        inSession { owner ->
            val records = load {
                fun checked(person: PersonDto, id: String) = person.also {
                    requireRoute(it.treeId, screen.treeId)
                    requireRoute(it.id, id)
                }
                MergeRecords(checked(api.person(screen.treeId, first), first), checked(api.person(screen.treeId, second), second))
            }
            if (!isCurrent(owner)) return@inSession
            updateMerge(instance, mergeId) { current ->
                if (current.recordsLoad == load) current.copy(records = records) else current
            }
            // FT-008: the owner compares the photos themselves before choosing one.
            records.valueOrNull?.let { pair ->
                listOfNotNull(pair.first.profileMediaId, pair.second.profileMediaId).forEach { loadPhoto(screen.treeId, it, keepOffline = true) }
            }
        }
    }

    /** Changes the merge if it is still [mergeId] on tree screen [instance] (any, when null). */
    private fun updateMerge(instance: Long?, mergeId: Long?, change: (MergeState) -> MergeState) = updateTreeScreen(instance) { screen ->
        val merge = screen.merge
        if (merge == null || (mergeId != null && merge.id != mergeId)) screen else screen.copy(merge = change(merge))
    }

    private fun mergeError(error: MergeError) = updateMerge(null, null) { it.copy(error = error) }

    // --- FT-008: profile photos ---------------------------------------------------------

    /**
     * Opens the file chooser for the person on screen (owner only, and only for a person
     * whose details they can see). Call straight from the click: browsers only open a
     * file chooser during a user gesture.
     */
    fun choosePhoto() {
        val page = editablePhotoPage() ?: return
        // The cap goes to the browser, which checks File.size before opening the file.
        bridge.pickFile(MediaRules.SUPPORTED_CONTENT_TYPES, MediaRules.MAX_UPLOAD_BYTES) { file -> onPhotoPicked(page.instance, file) }
    }

    /** FT-023: whether the person page offers *Take photo* (the mobile apps, on a device with a camera). */
    val canTakePhoto: Boolean get() = bridge.canTakePhoto

    /**
     * FT-023: takes the photo with the camera for the person on screen; it then goes through the
     * same checks and upload as a chosen file. Nothing happens if the user cancels.
     */
    fun takePhoto() {
        if (!bridge.canTakePhoto) return
        val page = editablePhotoPage() ?: return
        bridge.takePhoto(MediaRules.MAX_UPLOAD_BYTES) { file -> onPhotoPicked(page.instance, file) }
    }

    /** Retries the failed step of the last photo change, reusing what already succeeded. */
    fun retryPhoto() {
        val page = editablePhotoPage() ?: return
        val photo = page.photo ?: return
        when {
            photo.removing -> removePhoto()
            photo.pending != null -> runPhotoChange(page.instance, photo.pending)
        }
    }

    fun dismissPhotoError() {
        val page = _state.value.personScreen ?: return
        if (page.photo?.busy == true) return
        updatePersonScreen(page.instance) { it.copy(photo = null) }
    }

    // --- FT-006 follow-up: citations and their scans on the person page --------------

    /**
     * Opens a citation scan shown on the person page and fetches it through a
     * short-lived link (once; the bounded photo cache keeps it). Only a scan of a
     * citation the page lists for the caller can be opened. At most [MAX_OPEN_SCANS]
     * stay open; opening another closes the oldest, so the images on screen stay within
     * the cache.
     */
    fun showScan(mediaId: String) {
        val page = _state.value.personScreen?.takeIf { isOnRoute(_state.value.route, it) } ?: return
        if (mediaId in page.openScans) return
        val person = page.person.valueOrNull ?: return
        val viewer = pageViewer(page) ?: return
        val view = PersonSources.view(person, viewer, page.events, page.graph, page.sources, page.citations)
        if ((view as? SourcesView.Listed)?.entries?.none { it.mediaId == mediaId } != false) return
        updatePersonScreen(page.instance) { it.copy(openScans = (it.openScans + mediaId).takeLast(MAX_OPEN_SCANS)) }
        // FT-022: scans stay online-only; only profile photos are kept for offline use.
        loadPhoto(page.treeId, mediaId, keepOffline = false)
    }

    /** Closes a scan. One that failed to load is forgotten, so a later retry doesn't fetch it. */
    fun hideScan(mediaId: String) {
        val page = _state.value.personScreen ?: return
        updatePersonScreen(page.instance) { it.copy(openScans = it.openScans - mediaId) }
        val key = PhotoKey(page.treeId, mediaId)
        if (_state.value.photos[key] is Loadable.Failed) _state.update { it.copy(photos = it.photos - key) }
    }

    /**
     * Requests what the Sources section needs and doesn't have yet: the tree's sources
     * and the citations of every fact on the page ([PersonSources.citedFacts]). Called
     * when the person, the timeline, the family or the account arrives, so each fact's
     * citations are requested as soon as the fact is known. Nothing is requested before
     * the account is known (the viewer decides what may be requested), nor for a hidden
     * person or a union with a hidden partner. Failed parts are fetched again only on
     * [retryFailed]. The requests run in the page's [CitationWork]: at most
     * [MAX_ACTIVE_CITATION_REQUESTS] at once, cancelled with the page.
     */
    private fun loadPageCitations(instance: Long, retryFailed: Boolean = false) {
        val page = currentPersonScreen(instance) ?: return
        val person = page.person.valueOrNull ?: return
        val viewer = pageViewer(page) ?: return
        val facts = PersonSources.citedFacts(person, page.events.valueOrNull, page.graph.valueOrNull, viewer)
        if (facts.isEmpty()) return
        if (page.sources == null || (retryFailed && page.sources is Loadable.Failed)) {
            updatePersonScreen(instance) { it.copy(sources = Loadable.Loading) }
            inCitationWork(instance) { owner ->
                val sources = load { api.sources(page.treeId) }
                if (isCurrent(owner)) updatePersonScreen(instance) { it.copy(sources = sources) }
            }
        }
        val wanted = facts.map { it.target }.filter { target ->
            when (page.citations[target]) {
                null -> true
                is Loadable.Failed -> retryFailed
                else -> false
            }
        }
        if (wanted.isEmpty()) return
        updatePersonScreen(instance) { current -> current.copy(citations = current.citations + wanted.associateWith { Loadable.Loading }) }
        wanted.forEach { target ->
            inCitationWork(instance) { owner ->
                // Through load, so a list from the offline cache keeps its saved time (FT-022).
                val result: Loadable<List<CitationDto>> = when (val loaded = load { api.citations(page.treeId, target) }) {
                    // A fact that is gone, or an event the server now hides, has nothing to show.
                    Loadable.Failed(ApiFailure.NOT_FOUND) -> Loadable.Ready(emptyList())
                    else -> loaded
                }
                if (isCurrent(owner)) updatePersonScreen(instance) { it.copy(citations = it.citations + (target to result)) }
            }
        }
    }

    /**
     * The citation and source requests of one person page ([instance]): a scope that is a
     * child of the session's, and a fixed number of permits. Queued requests wait for a
     * permit inside the scope, so cancelling it stops both running and queued work.
     */
    private class CitationWork(val instance: Long, val scope: CoroutineScope, val permits: Semaphore)

    private var citationWork: CitationWork? = null

    /**
     * Runs [block] in the page's [CitationWork] once a permit is free, if that page and
     * session are still current by then. A different page replaces (and cancels) the work.
     */
    private fun inCitationWork(instance: Long, block: suspend (CoroutineScope) -> Unit) {
        val owner = sessionScope
        val work = citationWork?.takeIf { it.instance == instance && it.scope.isActive } ?: run {
            cancelCitationWork()
            CitationWork(
                instance,
                CoroutineScope(owner.coroutineContext + SupervisorJob(owner.coroutineContext[Job])),
                Semaphore(MAX_ACTIVE_CITATION_REQUESTS),
            ).also { citationWork = it }
        }
        work.scope.launch {
            work.permits.withPermit {
                if (isCurrent(owner) && currentPersonScreen(instance) != null) block(owner)
            }
        }
    }

    /** Stops the person page's citation and source requests, running and queued. */
    private fun cancelCitationWork() {
        citationWork?.scope?.cancel()
        citationWork = null
    }

    private fun pageViewer(page: PersonScreen): Viewer? {
        val tree = page.tree.valueOrNull ?: return null
        val account = _state.value.account.valueOrNull ?: return null
        return Viewer(tree, account)
    }

    /** Removes the person's profile photo (the image stays stored, unattached; owner-readable only). */
    fun removePhoto() {
        val page = editablePhotoPage() ?: return
        val person = page.person.valueOrNull ?: return
        if (person.profileMediaId == null) return
        updatePersonScreen(page.instance) { it.copy(photo = PhotoUpload(busy = true, removing = true)) }
        inSession { owner ->
            try {
                val current = currentPersonScreen(page.instance)?.person?.valueOrNull ?: return@inSession
                val updated = api.setProfilePhoto(page.treeId, current.id, null, current.version)
                if (isCurrent(owner)) updatePersonScreen(page.instance) { it.copy(person = Loadable.Ready(updated), photo = null) }
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                if (e.failure == ApiFailure.CONFLICT) reloadPerson(page.instance)
                updatePersonScreen(page.instance) {
                    it.copy(photo = PhotoUpload(error = photoErrorFor(e.failure, PhotoStep.ATTACH), removing = true))
                }
            }
        }
    }

    /**
     * Fetches an image this session may read into [AppState.photos], once per tree and media ID.
     * [keepOffline] (FT-022): true for profile photos, which the mobile offline cache keeps and
     * serves while offline; false for citation scans, which stay online-only.
     */
    fun loadPhoto(treeId: String, mediaId: String, keepOffline: Boolean) {
        val key = PhotoKey(treeId, mediaId)
        val existing = _state.value.photos[key]
        if (existing is Loadable.Ready) {
            putPhoto(key, existing) // most recently used again
            return
        }
        if (existing == Loadable.Loading) return
        putPhoto(key, Loadable.Loading)
        inSession { owner ->
            val result = load {
                val fetch: suspend () -> ByteArray = {
                    val link = api.mediaDownload(treeId, mediaId)
                    if (!Route.sameId(link.mediaId, mediaId)) throw ApiException(ApiFailure.NOT_FOUND)
                    transfer.download(link.url)
                }
                // FT-022: a profile photo is kept for offline use, and the kept copy shown offline.
                val cache = offline?.takeIf { keepOffline }
                cache?.photo(treeId, mediaId, fetch) ?: fetch()
            }
            if (isCurrent(owner)) putPhoto(key, result)
        }
    }

    private fun onPhotoPicked(instance: Long, file: PickedFile) {
        val page = currentPersonScreen(instance) ?: return
        if (page.photo?.busy == true) return
        val format = MediaRules.formatOf(file.contentType)
        val bytes = file.bytes
        // The reported size decides first: an oversized file was never read (bytes null).
        val error = when {
            // FT-020: a file the platform couldn't read says so, not "too large" or "unsupported".
            file.readFailed -> PhotoError.UNREADABLE
            format == null -> PhotoError.UNSUPPORTED_TYPE
            file.size <= 0 || bytes?.isEmpty() == true -> PhotoError.INVALID_IMAGE
            !MediaRules.isSizeAllowed(file.size) || bytes == null || !MediaRules.isSizeAllowed(bytes.size.toLong()) -> PhotoError.TOO_LARGE
            else -> null
        }
        if (error != null || format == null || bytes == null) {
            updatePersonScreen(instance) { it.copy(photo = PhotoUpload(error = error)) }
            return
        }
        runPhotoChange(instance, PendingPhoto(format.contentType, bytes))
    }

    private enum class PhotoStep { UPLOAD, VERIFY, ATTACH }

    /**
     * Presign → `PUT` straight to storage → finalize → attach at the person's current
     * version. Each step's result is kept in [PendingPhoto] so a retry skips what
     * already succeeded; finalizing again is safe on the server.
     */
    private fun runPhotoChange(instance: Long, start: PendingPhoto) {
        val page = currentPersonScreen(instance) ?: return
        if (page.photo?.busy == true) return
        updatePersonScreen(instance) { it.copy(photo = PhotoUpload(busy = true, pending = start)) }
        inSession { owner ->
            var pending = start
            var step = PhotoStep.UPLOAD
            try {
                val mediaId = pending.mediaId ?: run {
                    val upload = api.createMediaUpload(
                        page.treeId,
                        CreateMediaUploadRequest(MediaPurpose.PROFILE_PHOTO.name, pending.contentType, pending.bytes.size.toLong()),
                    )
                    transfer.upload(upload.upload, pending.bytes)
                    upload.media.id
                }
                pending = pending.withMedia(mediaId)
                step = PhotoStep.VERIFY
                api.finalizeMedia(page.treeId, mediaId)
                step = PhotoStep.ATTACH
                val current = currentPersonScreen(instance)?.person?.valueOrNull ?: return@inSession
                val updated = api.setProfilePhoto(page.treeId, current.id, mediaId, current.version)
                if (!isCurrent(owner)) return@inSession
                updatePersonScreen(instance) { it.copy(person = Loadable.Ready(updated), photo = null) }
                updated.profileMediaId?.let { loadPhoto(page.treeId, it, keepOffline = true) }
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                val error = photoErrorFor(e.failure, step)
                // What a retry starts from: a failed transfer or an upload the server didn't
                // accept starts over; otherwise the upload is reused.
                val retryFrom = when {
                    error == PhotoError.INVALID_IMAGE -> null
                    step == PhotoStep.UPLOAD || (step == PhotoStep.VERIFY && e.failure == ApiFailure.CONFLICT) -> pending.withMedia(null)
                    else -> pending
                }
                if (error == PhotoError.CHANGED) reloadPerson(instance)
                updatePersonScreen(instance) { it.copy(photo = PhotoUpload(error = error, pending = retryFrom)) }
            }
        }
    }

    /** Re-reads the person on screen after a `409`, so a retry uses the version now stored. */
    private suspend fun reloadPerson(instance: Long) {
        val page = currentPersonScreen(instance) ?: return
        val person = load {
            api.person(page.treeId, page.personId).also {
                requireRoute(it.treeId, page.treeId)
                requireRoute(it.id, page.personId)
            }
        }
        if (person is Loadable.Ready) {
            updatePersonScreen(instance) { it.copy(person = person) }
            person.value.profileMediaId?.let { loadPhoto(page.treeId, it, keepOffline = true) }
        }
    }

    private fun photoErrorFor(failure: ApiFailure, step: PhotoStep): PhotoError = when {
        step == PhotoStep.UPLOAD && failure in setOf(ApiFailure.UNAVAILABLE, ApiFailure.FORBIDDEN, ApiFailure.NOT_FOUND) ->
            PhotoError.UPLOAD_FAILED
        step == PhotoStep.VERIFY && failure == ApiFailure.INVALID -> PhotoError.INVALID_IMAGE
        step == PhotoStep.VERIFY && failure == ApiFailure.CONFLICT -> PhotoError.UPLOAD_FAILED
        step == PhotoStep.ATTACH && failure == ApiFailure.CONFLICT -> PhotoError.CHANGED
        failure == ApiFailure.FORBIDDEN -> PhotoError.FORBIDDEN
        failure == ApiFailure.NOT_FOUND -> PhotoError.NOT_FOUND
        failure == ApiFailure.UNAVAILABLE -> PhotoError.UNAVAILABLE
        else -> PhotoError.SERVER
    }

    /** The person page on screen, if its person is loaded, visible, and the caller may change it. */
    private fun editablePhotoPage(): PersonScreen? {
        val page = _state.value.personScreen?.takeIf { isOnRoute(_state.value.route, it) } ?: return null
        val tree = page.tree.valueOrNull ?: return null
        val account = _state.value.account.valueOrNull ?: return null
        val person = page.person.valueOrNull ?: return null
        val viewer = Viewer(tree, account)
        return page.takeIf { viewer.canWrite && viewer.canSeeDetails(person) }
    }

    /**
     * Stores [value] as the most recently used image, then evicts least recently used
     * entries until the cache is within [photoCacheBytes] of encoded data and
     * [MAX_CACHED_PHOTOS] entries. Images on screen (the person page's photo and open
     * citation scans, both records of an open merge) and the one just stored are never evicted, so the
     * previews in use stay; an evicted image is fetched again when it's next shown.
     */
    private fun putPhoto(key: PhotoKey, value: Loadable<ByteArray>) = _state.update { state ->
        val photos = LinkedHashMap(state.photos)
        photos.remove(key)
        photos[key] = value
        val pinned = photosOnScreen(state) + key
        fun bytes() = photos.values.sumOf { (it as? Loadable.Ready)?.value?.size?.toLong() ?: 0L }
        val candidates = photos.keys.filter { it !in pinned }.iterator()
        while ((bytes() > photoCacheBytes || photos.size > MAX_CACHED_PHOTOS) && candidates.hasNext()) {
            photos.remove(candidates.next())
        }
        state.copy(photos = photos)
    }

    private fun photosOnScreen(state: AppState): Set<PhotoKey> = buildSet {
        state.personScreen?.let { page ->
            page.person.valueOrNull?.profileMediaId?.let { add(PhotoKey(page.treeId, it)) }
            page.openScans.forEach { add(PhotoKey(page.treeId, it)) }
        }
        state.treeScreen?.let { screen ->
            screen.merge?.records?.valueOrNull?.let { pair ->
                listOfNotNull(pair.first.profileMediaId, pair.second.profileMediaId).forEach { add(PhotoKey(screen.treeId, it)) }
            }
        }
    }

    private fun onAuth(auth: AuthState) {
        if (auth is AuthState.SignedIn) {
            if (auth.subject == subject) {
                _state.update { it.copy(auth = auth) }
                showAccountAction()
                return
            }
            resetSession()
            subject = auth.subject
            // FT-022: before anything loads, so every answer is kept for this account only.
            offline?.onSignedIn(auth.subject)
            val route = currentRoute()
            _state.value = AppState(auth = auth, route = route, showCardDates = _state.value.showCardDates, showMiniMap = _state.value.showMiniMap)
            loadAccount()
            showRoute(route)
            showAccountAction()
        } else {
            subject = null
            resetSession()
            // FT-022: signed out or ended: nothing of the session stays on the device.
            // Starting and Redirecting are on the way to a session, not the end of one.
            if (auth is AuthState.SignedOut) offline?.onSignedOut()
            _state.value = AppState(auth = auth, route = currentRoute(), showCardDates = _state.value.showCardDates, showMiniMap = _state.value.showMiniMap)
        }
    }

    private fun onLocationChanged() {
        // A link pasted into this tab while already on its join page still refreshes the page.
        val tookLink = takeInvitationFromUrl()
        val route = currentRoute()
        val removedOwnEntry = removingOpenEntry
        removingOpenEntry = false
        if (route != _state.value.route || tookLink) {
            // FT-158: an address followed to another page shows that page, not Settings over it.
            _state.update { it.withoutSettings() }
            showRoute(route, fromAddress = true)
        } else if (!removedOwnEntry && bridge.unwindsWithHistory) {
            // FT-116: the user went Back from the entry something open kept: one step unwinds
            // (§6), and the next state decides whether the screen keeps an entry again.
            val fragment = UrlParts(bridge.currentUrl()).fragment
            if (!Route.hasOpenMarker(fragment) && openEntries.remove(Route.withOpenMarker(fragment))) closeTopPane()
        }
        if (bridge.unwindsWithHistory) syncHistory()
    }

    /** [fromAddress]: the address changed by itself (a link, Back or Forward), not by [navigate]. */
    private fun showRoute(route: Route, fromAddress: Boolean = false) {
        formVersion++
        // Every route change leaves the person page on screen (a person route opens a new
        // one), so its citation and source requests stop, running or queued.
        cancelCitationWork()
        // FT-011: the invitation lives only as long as its join page.
        if (route !is Route.JoinTree) dropInvitation()
        // FT-114: a draft belongs to its tree; leaving the tree drops it (nothing was saved).
        val routeTree = treeOf(route)
        _state.update { state ->
            // PR #41 review: picking on the tree ends when the tree screen does; the draft
            // returns to its form (as Back would), so Save works on the person page.
            val editor = state.editor?.takeIf { routeTree != null && Route.sameId(it.treeId, routeTree) }
                ?.let { if (it.view is EditorView.PickOnTree && route !is Route.Tree) it.copy(view = EditorView.Form, error = null) else it }
            // FT-115: the drop menu belongs to the tree screen on display; FT-153: so does Find person.
            val treeScreen = state.treeScreen?.let { if ((it.dropMenu != null || it.finder != null) && (route !is Route.Tree || route.calendar)) it.copy(dropMenu = null, finder = null) else it }
            // FT-120: a removal's confirmation belongs to the screen it was asked on.
            // FT-132: Edit person belongs to the person page it was opened on.
            state.copy(route = route, form = FormState(), joinScreen = null, editor = editor, treeScreen = treeScreen, removal = null, personEditor = null)
        }
        if (_state.value.auth !is AuthState.SignedIn) return
        when (route) {
            is Route.JoinTree -> {
                val screen = JoinScreen(route.treeId, nextInstance++, hasInvitation = invitationFor(route.treeId) != null)
                _state.update { it.copy(joinScreen = screen) }
            }
            Route.Trees -> {
                _state.update { it.copy(treeScreen = null, personScreen = null) }
                if (_state.value.trees !is Loadable.Ready) loadTrees()
            }
            is Route.Tree -> {
                val screen = _state.value.treeScreen
                if (screen == null || screen.treeId != route.treeId) {
                    // FT-151: a link that names a root person opens centered on them.
                    val move = route.rootPersonId?.let { CanvasMove(nextInstance++, it, CanvasMove.Kind.CENTER) }
                    val fresh = TreeScreen(route.treeId, nextInstance++, view = route.view, rootPersonId = route.rootPersonId, move = move, calendar = if (route.calendar) CalendarState() else null)
                    _state.update { it.copy(treeScreen = fresh) }
                    loadTreeScreen(fresh.instance)
                } else {
                    updateTreeScreen(screen.instance) { it.copy(view = route.view, rootPersonId = route.rootPersonId).withCalendar(route.calendar) }
                    // FT-151: so does one followed within the same tree. Back to the view and root
                    // already here (from a person page) keeps the place left behind.
                    if (fromAddress && route.rootPersonId != null && (route.view != screen.view || route.rootPersonId != screen.rootPersonId)) {
                        moveCanvas(route.rootPersonId, CanvasMove.Kind.CENTER)
                    }
                    // FT-149: opened again after it couldn't be loaded (access may have changed since).
                    if (screen.tree is Loadable.Failed || screen.graph is Loadable.Failed) {
                        loadTreeScreen(screen.instance)
                    } else {
                        loadBranch(screen.instance, force = false)
                    }
                }
            }
            is Route.Person -> {
                val page = PersonScreen(route.treeId, route.personId, nextInstance++)
                _state.update { it.copy(personScreen = page) }
                loadPersonScreen(page.instance)
            }
        }
    }

    private fun treeOf(route: Route): String? = when (route) {
        is Route.Tree -> route.treeId
        is Route.Person -> route.treeId
        else -> null
    }

    /** FT-161: the reads of the account asked for, and the latest whose answer from the server was shown: an earlier one's, arriving later, isn't. */
    private var accountReads = 0L
    private var accountShown = 0L

    private fun loadAccount() = inSession { owner -> readAccount(owner) }

    private suspend fun readAccount(owner: CoroutineScope): Loadable<AccountDto> {
        val read = ++accountReads
        val started = dateFormatChanges
        val shownBefore = accountShown
        val result = load { api.me() }
        val superseded = when {
            result !is Loadable.Ready -> read != accountReads
            // PR #109 review: an offline copy never keeps a server's answer out, whichever was asked for first.
            result.savedAt != null -> accountShown != shownBefore
            else -> read < accountShown
        }
        if (superseded) return result
        if (result is Loadable.Ready && result.savedAt == null) accountShown = read
        applyIf(owner) { state ->
            // PR #53 review: a read that began before a date-format change (or while one is saving)
            // keeps the format chosen since; only the change's own answer sets it.
            val shown = state.account.valueOrNull
            val stale = started != dateFormatChanges || state.dateFormatSaving
            val account = if (stale && result is Loadable.Ready && shown != null && shown.id == result.value.id) {
                Loadable.Ready(result.value.copy(dateFormat = shown.dateFormat), result.savedAt)
            } else if (result is Loadable.Failed && shown != null && result.failure !in REFUSALS) {
                // FT-158: an account already shown stays when reading it again fails: a failure page
                // in its place would drop the page's unsaved work. Refusals still show.
                state.account
            } else {
                result
            }
            state.copy(account = account)
        }
        // Citations wait for the viewer: request them now if a person page is still open.
        if (isCurrent(owner) && result is Loadable.Ready) {
            _state.value.personScreen?.takeIf { isOnRoute(_state.value.route, it) }?.let { loadPageCitations(it.instance) }
        }
        return result
    }

    /** FT-149: the latest [loadTrees]; a list asked for earlier (before joining a tree) never replaces its answer. */
    private var treesLoad = 0L

    private fun loadTrees() {
        val load = ++treesLoad
        inSession { owner ->
            val result = load { api.trees().sortedBy { it.name.lowercase() } }
            if (treesLoad == load) applyIf(owner) { it.copy(trees = result) }
        }
    }

    private fun loadTreeScreen(instance: Long) {
        val screen = currentScreen(instance) ?: return
        val load = nextInstance++
        updateTreeScreen(instance) { it.copy(tree = Loadable.Loading, graph = Loadable.Loading, capabilities = Loadable.Loading, treeLoad = load) }
        inSession { owner ->
            val tree = load { api.tree(screen.treeId) }
            updateScreen(owner, instance) { if (it.treeLoad == load) it.copy(tree = tree) else it }
        }
        // FT-014: the server's capability snapshot decides which controls show; a failure
        // leaves only the owner's controls (the server authorizes every write regardless).
        inSession { owner ->
            val capabilities = load { api.capabilities(screen.treeId).also { requireRoute(it.treeId, screen.treeId) } }
            if (currentScreen(instance)?.treeLoad != load) return@inSession
            updateScreen(owner, instance) { it.copy(capabilities = capabilities) }
            // FT-114 (§3.6): losing edit access closes an open relationship editor; nothing writes after it.
            if (isCurrent(owner) && capabilities.valueOrNull?.canEdit == false) dropEditorOf(screen.treeId)
        }
        refreshTree(instance)
    }

    // --- FT-014: change proposals --------------------------------------------------------

    /**
     * Opens the proposal panel when the server's capability snapshot says sharing is on
     * and this account can propose or review. What it lists, and what each proposal shows,
     * is decided by the server; the panel only renders it.
     */
    fun openProposals() {
        val screen = _state.value.treeScreen ?: return
        // FT-114 (PR #41 review): one flow at a time; a relationship draft (also while picking
        // on the tree) is finished or discarded first, so Back always unwinds what is shown.
        if (_state.value.editor != null) return
        if (!canUseProposals(screen)) return
        val panel = ProposalsState(id = nextInstance++)
        updateTreeScreen(screen.instance) { it.copy(proposals = panel, merge = null, activity = null) }
        loadProposals(screen.instance, panel.id)
    }

    fun closeProposals() = updateTreeScreen(null) { if (it.proposals?.busyId != null) it else it.copy(proposals = null) }

    fun refreshProposals() {
        val screen = _state.value.treeScreen ?: return
        val panel = screen.proposals ?: return
        updateProposals(screen.instance, panel.id) { it.copy(error = null, outcome = null) }
        loadProposals(screen.instance, panel.id)
    }

    /** Selects or clears one field of a proposal the caller may review field by field. */
    fun toggleProposalField(proposalId: String, field: String) = updateProposals(null, null) { panel ->
        val proposal = panel.list.valueOrNull?.firstOrNull { it.id == proposalId }
        if (proposal == null || !isPerField(proposal) || proposal.fields.none { it.field == field } || panel.busyId != null) {
            panel
        } else {
            val current = panel.selected[proposalId].orEmpty()
            val next = if (field in current) current - field else current + field
            panel.copy(selected = panel.selected + (proposalId to next), error = null)
        }
    }

    /** Approves the selected fields (all of a whole-record proposal) at the version shown. */
    fun approveProposal(proposalId: String) {
        val panel = _state.value.treeScreen?.proposals ?: return
        val proposal = panel.list.valueOrNull?.firstOrNull { it.id == proposalId } ?: return
        if (!proposal.canReview) return
        val fields = if (isPerField(proposal)) {
            val chosen = panel.selected[proposalId].orEmpty()
            proposal.fields.map { it.field }.filter { it in chosen }.ifEmpty {
                updateProposals(null, panel.id) { it.copy(error = ProposalError.NO_FIELDS) }
                return
            }
        } else {
            null
        }
        decideProposal(proposal, ProposalOutcome.APPLIED) { api.approveProposal(it, proposal.id, ApproveProposalRequest(proposal.version, fields)) }
    }

    fun rejectProposal(proposalId: String) {
        val proposal = _state.value.treeScreen?.proposals?.list?.valueOrNull?.firstOrNull { it.id == proposalId } ?: return
        if (!proposal.canReview) return
        decideProposal(proposal, ProposalOutcome.REJECTED) { api.rejectProposal(it, proposal.id, proposal.version) }
    }

    fun withdrawProposal(proposalId: String) {
        val proposal = _state.value.treeScreen?.proposals?.list?.valueOrNull?.firstOrNull { it.id == proposalId } ?: return
        if (!proposal.canWithdraw) return
        decideProposal(proposal, ProposalOutcome.WITHDRAWN) { api.withdrawProposal(it, proposal.id, proposal.version) }
    }

    /**
     * Sends one decision. Success replaces the proposal with the server's answer (and an
     * approval reloads the tree). A `409` means the proposal or its record changed: the
     * list and the tree reload so the reviewer sees the current state and decides again.
     */
    private fun decideProposal(proposal: ChangeProposalDto, outcome: ProposalOutcome, send: suspend (String) -> ChangeProposalDto) {
        val screen = _state.value.treeScreen ?: return
        val panel = screen.proposals ?: return
        if (panel.busyId != null) return
        updateProposals(screen.instance, panel.id) { it.copy(busyId = proposal.id, error = null, outcome = null) }
        inSession { owner ->
            try {
                val decided = send(screen.treeId)
                if (!isCurrent(owner)) return@inSession
                updateProposals(screen.instance, panel.id) { current ->
                    // A withdrawal answers with the proposer's own values only (no references);
                    // the record names stay as last read until the list below is read again.
                    fun merged(old: ChangeProposalDto) = if (decided.references.isEmpty()) decided.copy(references = old.references) else decided
                    current.copy(
                        busyId = null,
                        outcome = outcome,
                        list = current.list.valueOrNull?.let { list -> Loadable.Ready(list.map { if (it.id == decided.id) merged(it) else it }) } ?: current.list,
                    )
                }
                // Read the list again, so every proposal shows the server's current shaping.
                loadProposals(screen.instance, panel.id)
                if (outcome == ProposalOutcome.APPLIED) refreshTree(screen.instance)
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                updateProposals(screen.instance, panel.id) { it.copy(busyId = null, error = proposalErrorFor(e.failure)) }
                if (e.failure == ApiFailure.CONFLICT || e.failure == ApiFailure.NOT_FOUND) {
                    loadProposals(screen.instance, panel.id)
                    refreshTree(screen.instance)
                }
            }
        }
    }

    private fun loadProposals(instance: Long, panelId: Long) {
        val screen = currentScreen(instance) ?: return
        val read = nextInstance++
        updateProposals(instance, panelId) { it.copy(load = read, list = if (it.list is Loadable.Ready) it.list else Loadable.Loading) }
        inSession { owner ->
            val list = load { api.proposals(screen.treeId).filter { Route.sameId(it.treeId, screen.treeId) } }
            updateScreen(owner, instance) { current ->
                val panel = current.proposals
                if (panel == null || panel.id != panelId || panel.load != read) {
                    current
                } else {
                    // Keep earlier choices for proposals still shown; new reviewable ones start with every field.
                    val selected = list.valueOrNull.orEmpty()
                        .filter { it.canReview && isPerField(it) }
                        .associate { p -> p.id to (panel.selected[p.id] ?: p.fields.map { it.field }.toSet()) }
                    current.copy(proposals = panel.copy(list = list, selected = selected))
                }
            }
        }
    }

    private fun updateProposals(instance: Long?, panelId: Long?, change: (ProposalsState) -> ProposalsState) = updateTreeScreen(instance) {
        val panel = it.proposals
        if (panel == null || (panelId != null && panel.id != panelId)) it else it.copy(proposals = change(panel))
    }

    private fun proposalErrorFor(failure: ApiFailure): ProposalError = when (failure) {
        ApiFailure.CONFLICT -> ProposalError.CHANGED
        ApiFailure.FORBIDDEN -> ProposalError.FORBIDDEN
        ApiFailure.NOT_FOUND -> ProposalError.NOT_FOUND
        ApiFailure.INVALID -> ProposalError.INVALID
        ApiFailure.UNAVAILABLE, ApiFailure.SESSION_EXPIRED -> ProposalError.UNAVAILABLE
        ApiFailure.SERVER -> ProposalError.SERVER
    }

    // --- FT-016: activity feed and revert -------------------------------------------------

    /**
     * Opens the activity pane for the tree owner or a whole-tree admin ([canUseActivity]).
     * What it lists and which entries can be reverted is decided by the server.
     */
    fun openActivity() {
        val screen = _state.value.treeScreen ?: return
        // FT-114 (PR #41 review): one flow at a time; a relationship draft (also while picking
        // on the tree) is finished or discarded first, so Back always unwinds what is shown.
        if (_state.value.editor != null) return
        if (!canUseActivity(screen, viewerFor(screen))) return
        val panel = ActivityState(id = nextInstance++)
        updateTreeScreen(screen.instance) { it.copy(activity = panel, proposals = null, merge = null) }
        loadActivity(screen.instance, panel.id)
    }

    fun closeActivity() = updateTreeScreen(null) { if (it.activity?.busyId != null) it else it.copy(activity = null) }

    /** Reads the first page again (older pages loaded before are dropped). */
    fun refreshActivity() {
        val screen = _state.value.treeScreen ?: return
        val panel = screen.activity ?: return
        if (panel.busyId != null) return
        updateActivity(screen.instance, panel.id) { it.copy(error = null, reverted = false) }
        loadActivity(screen.instance, panel.id)
    }

    /**
     * Appends the next older page, when there is one, none is loading and the first page
     * isn't being read again: while a refresh is in flight the list and cursor on screen are
     * about to be replaced, so a page requested from them could drop what the refresh brings.
     */
    fun loadMoreActivity() {
        val screen = _state.value.treeScreen ?: return
        val panel = screen.activity ?: return
        val before = panel.nextBefore ?: return
        if (panel.entries !is Loadable.Ready || panel.loadingMore || panel.refreshing) return
        val read = panel.load
        updateActivity(screen.instance, panel.id) { it.copy(loadingMore = true, error = null) }
        inSession { owner ->
            try {
                val page = api.activity(screen.treeId, before = before)
                if (!isCurrent(owner)) return@inSession
                updateActivity(screen.instance, panel.id) { current ->
                    val shown = current.entries.valueOrNull
                    // Applied only to the list it was requested from: a first-page read started
                    // since (a refresh or a revert) replaces the list, and this page is dropped.
                    if (current.load != read || current.refreshing || current.nextBefore != before || shown == null) {
                        current
                    } else {
                        val known = shown.mapTo(HashSet()) { it.id }
                        val older = page.entries.filter { Route.sameId(it.treeId, screen.treeId) && it.id !in known }
                        current.copy(entries = Loadable.Ready(shown + older), nextBefore = page.nextBefore, loadingMore = false)
                    }
                }
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                updateActivity(screen.instance, panel.id) { current ->
                    if (current.load != read) current else current.copy(loadingMore = false, error = activityErrorFor(e.failure))
                }
            }
        }
    }

    /**
     * Reverts one entry the server marked revertible. Success reloads the list and the tree;
     * a `409` (a later change, a record gone, references) or `404` reloads the list so the
     * caller sees the current state.
     */
    fun revertActivity(entryId: String) {
        val screen = _state.value.treeScreen ?: return
        val panel = screen.activity ?: return
        if (panel.busyId != null) return
        val entry = panel.entries.valueOrNull?.firstOrNull { it.id == entryId } ?: return
        if (entry.revert != RevertStatus.AVAILABLE.name) return
        updateActivity(screen.instance, panel.id) { it.copy(busyId = entryId, error = null, reverted = false) }
        inSession { owner ->
            try {
                api.revertActivity(screen.treeId, entryId)
                if (!isCurrent(owner)) return@inSession
                updateActivity(screen.instance, panel.id) { it.copy(busyId = null, reverted = true) }
                loadActivity(screen.instance, panel.id)
                refreshTree(screen.instance)
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (!isCurrent(owner)) return@inSession
                updateActivity(screen.instance, panel.id) { it.copy(busyId = null, error = activityErrorFor(e.failure)) }
                if (e.failure == ApiFailure.CONFLICT || e.failure == ApiFailure.NOT_FOUND) loadActivity(screen.instance, panel.id)
            }
        }
    }

    private fun loadActivity(instance: Long, panelId: Long) {
        val screen = currentScreen(instance) ?: return
        val read = nextInstance++
        // A page of older entries in flight is dropped when it lands (its read is stale).
        updateActivity(instance, panelId) {
            it.copy(
                load = read,
                loadingMore = false,
                refreshing = true,
                entries = if (it.entries is Loadable.Ready) it.entries else Loadable.Loading,
            )
        }
        inSession { owner ->
            val page = load { api.activity(screen.treeId) }
            updateScreen(owner, instance) { current ->
                val panel = current.activity
                if (panel == null || panel.id != panelId || panel.load != read) {
                    current
                } else {
                    val entries = when (page) {
                        is Loadable.Ready -> Loadable.Ready(page.value.entries.filter { Route.sameId(it.treeId, screen.treeId) })
                        is Loadable.Failed -> page
                        Loadable.Loading -> Loadable.Loading
                    }
                    current.copy(activity = panel.copy(entries = entries, nextBefore = page.valueOrNull?.nextBefore, refreshing = false))
                }
            }
        }
    }

    private fun updateActivity(instance: Long?, panelId: Long?, change: (ActivityState) -> ActivityState) = updateTreeScreen(instance) {
        val panel = it.activity
        if (panel == null || (panelId != null && panel.id != panelId)) it else it.copy(activity = change(panel))
    }

    private fun activityErrorFor(failure: ApiFailure): ActivityError = when (failure) {
        ApiFailure.CONFLICT -> ActivityError.CHANGED
        ApiFailure.FORBIDDEN -> ActivityError.FORBIDDEN
        ApiFailure.NOT_FOUND -> ActivityError.NOT_FOUND
        ApiFailure.INVALID -> ActivityError.INVALID
        ApiFailure.UNAVAILABLE, ApiFailure.SESSION_EXPIRED -> ActivityError.UNAVAILABLE
        ApiFailure.SERVER -> ActivityError.SERVER
    }

    /**
     * Reloads the bundle (and branch) after opening or changing the tree. The
     * current graph stays on screen while it loads; a failure replaces it, so a
     * tree the caller can no longer read (403/404) or can't reach isn't left
     * showing with live controls, and the failure offers a retry. An answer to an
     * earlier request is dropped (FT-149).
     */
    private fun refreshTree(instance: Long) {
        val screen = currentScreen(instance) ?: return
        val load = nextInstance++
        updateTreeScreen(instance) { it.copy(graphLoad = load) }
        inSession { owner ->
            val graph = load { sortedGraph(api.graph(screen.treeId)) }
            updateScreen(owner, instance) { if (it.graphLoad == load) it.copy(graph = graph) else it }
        }
        loadBranch(instance, force = true)
    }

    /**
     * Fetches the root's ancestors, descendants or side (FT-015: the side anchored at the
     * root, with direct partners) for the current view, when it needs them. A response
     * for another view or root than the one now on screen is dropped (`branchKey`), as is one
     * to an earlier request for the same (`branchLoad`, FT-149), and requests run in the session, so signing out cancels them.
     */
    private fun loadBranch(instance: Long, force: Boolean) {
        val screen = currentScreen(instance) ?: return
        val root = screen.rootPersonId
        // FT-157: *Bloodline* is worked out from the bundle, so it asks for nothing.
        if (screen.view == TreeViewKind.FULL || screen.view == TreeViewKind.BLOODLINE || root == null) {
            updateTreeScreen(instance) { it.copy(branch = null, branchKey = null) }
            return
        }
        val key = BranchKey(screen.view, root)
        if (!force && screen.branchKey == key && screen.branch !is Loadable.Failed) return
        val load = nextInstance++
        updateTreeScreen(instance) {
            it.copy(branchKey = key, branchLoad = load, branch = if (it.branchKey == key && it.branch is Loadable.Ready) it.branch else Loadable.Loading)
        }
        inSession { owner ->
            val result = load {
                val people = when (key.view) {
                    TreeViewKind.ANCESTORS -> api.ancestors(screen.treeId, root)
                    TreeViewKind.DESCENDANTS -> api.descendants(screen.treeId, root)
                    TreeViewKind.SIDE -> api.side(screen.treeId, root, includePartners = true)
                    TreeViewKind.FULL, TreeViewKind.BLOODLINE -> error("This view has no branch to load")
                }
                people.map { it.id }.toSet()
            }
            updateScreen(owner, instance) { current ->
                if (current.branchKey == key && current.branchLoad == load) current.copy(branch = result) else current
            }
        }
    }

    /**
     * Loads a person page: the tree, then the person, then the family bundle and
     * the timeline side by side. A record that doesn't belong to the route's
     * tree is treated as not found, so a wrong-tree URL never shows another
     * tree's data even if a response were mismatched. When the tree or person
     * fails, nothing else is requested.
     */
    private fun loadPersonScreen(instance: Long) {
        val target = currentPersonScreen(instance) ?: return
        // A full reload starts the Sources section over, so earlier requests stop.
        cancelCitationWork()
        updatePersonScreen(instance) {
            it.copy(
                tree = Loadable.Loading,
                person = Loadable.Loading,
                graph = Loadable.Loading,
                events = Loadable.Loading,
                sources = null,
                citations = emptyMap(),
                openScans = emptyList(),
            )
        }
        inSession { owner ->
            val tree = load { api.tree(target.treeId).also { requireRoute(it.id, target.treeId) } }
            val person = if (tree is Loadable.Failed) {
                tree
            } else {
                load {
                    api.person(target.treeId, target.personId).also {
                        requireRoute(it.treeId, target.treeId)
                        requireRoute(it.id, target.personId)
                    }
                }
            }
            if (!isCurrent(owner)) return@inSession
            if (person is Loadable.Failed) {
                updatePersonScreen(instance) { it.copy(tree = tree, person = person, graph = person, events = person) }
                return@inSession
            }
            updatePersonScreen(instance) { it.copy(tree = tree, person = person) }
            loadPersonCapabilities(instance)
            loadPersonFamily(instance)
            loadPersonTimeline(instance)
            loadPageCitations(instance)
            // FT-008: the server sends a photo ID only for a person this caller may see.
            (person as? Loadable.Ready)?.value?.profileMediaId?.let { loadPhoto(target.treeId, it, keepOffline = true) }
        }
    }

    /** FT-114: whether the page offers the relationship shortcuts (the server authorizes every write). */
    private fun loadPersonCapabilities(instance: Long) {
        val target = currentPersonScreen(instance) ?: return
        inSession { owner ->
            val capabilities = load { api.capabilities(target.treeId).also { requireRoute(it.treeId, target.treeId) } }
            if (!isCurrent(owner)) return@inSession
            updatePersonScreen(instance) { it.copy(capabilities = capabilities) }
            if (capabilities.valueOrNull?.canEdit == false) dropEditorOf(target.treeId)
        }
    }

    /** FT-114/FT-120: edit access was lost: the editor and a removal's confirmation close; the details stay, read-only. */
    private fun dropEditorOf(treeId: String) = _state.update { state ->
        state.copy(
            editor = state.editor?.takeUnless { it.treeId == treeId },
            removal = state.removal?.takeUnless { it.treeId == treeId && !it.sending },
            personEditor = state.personEditor?.takeUnless { it.treeId == treeId && !it.saving },
        )
    }

    private fun unionOf(target: CanvasTarget?): String? = when (target) {
        is CanvasTarget.Family -> target.unionId
        is CanvasTarget.ChildLink -> target.unionId
        else -> null
    }

    private fun loadPersonFamily(instance: Long) {
        val target = currentPersonScreen(instance) ?: return
        updatePersonScreen(instance) { it.copy(graph = Loadable.Loading) }
        inSession { owner ->
            val graph = load { api.graph(target.treeId).also { requireRoute(it.treeId, target.treeId) } }
            if (!isCurrent(owner)) return@inSession
            updatePersonScreen(instance) { it.copy(graph = graph) }
            // The person's unions are now known: their citations can be requested.
            if (graph is Loadable.Ready) loadPageCitations(instance)
        }
    }

    private fun loadPersonTimeline(instance: Long) {
        val target = currentPersonScreen(instance) ?: return
        updatePersonScreen(instance) { it.copy(events = Loadable.Loading) }
        inSession { owner ->
            val events = load { api.events(target.treeId, target.personId) }
            if (!isCurrent(owner)) return@inSession
            updatePersonScreen(instance) { it.copy(events = events) }
            // The timeline's events are now known: their citations can be requested.
            if (events is Loadable.Ready) loadPageCitations(instance)
        }
    }

    private fun currentPersonScreen(instance: Long): PersonScreen? =
        _state.value.personScreen?.takeIf { it.instance == instance && isOnRoute(_state.value.route, it) }

    /**
     * The server accepts dashed and hex-only UUIDs in any case and answers with
     * the canonical form, so UUIDs are compared by identity ([Route.sameId]).
     */
    private fun requireRoute(returned: String, requested: String) {
        if (!Route.sameId(returned, requested)) throw ApiException(ApiFailure.NOT_FOUND)
    }

    /** Runs a form action; an [ApiException] becomes the form's localized error. */
    private var formVersion = 0L

    private fun submit(block: suspend (CoroutineScope, Long) -> Unit) {
        if (_state.value.form.submitting) return
        val version = ++formVersion
        _state.update { it.copy(form = FormState(submitting = true)) }
        inSession { owner ->
            try {
                block(owner, version)
            } catch (t: Throwable) {
                val e = t.asApiFailure()
                if (formIsCurrent(owner, version)) formError(formErrorFor(e))
            } finally {
                if (formIsCurrent(owner, version)) _state.update { it.copy(form = it.form.copy(submitting = false)) }
            }
        }
    }

    private fun formIsCurrent(owner: CoroutineScope, version: Long): Boolean =
        isCurrent(owner) && formVersion == version

    private fun formError(error: FormError) = _state.update { it.copy(form = FormState(error = error)) }

    private fun currentScreen(instance: Long): TreeScreen? = _state.value.treeScreen?.takeIf { it.instance == instance }

    /** Changes the tree screen if it is still [instance] (any screen when null). */
    private fun updateTreeScreen(instance: Long?, change: (TreeScreen) -> TreeScreen) = _state.update { state ->
        val screen = state.treeScreen
        if (screen == null || (instance != null && screen.instance != instance)) state else state.copy(treeScreen = change(screen).settledFrom(screen))
    }

    private fun updateScreen(owner: CoroutineScope, instance: Long, change: (TreeScreen) -> TreeScreen) {
        if (isCurrent(owner)) updateTreeScreen(instance, change)
    }

    /** Changes the person page only if it is still [instance] and still the current route. */
    private fun updatePersonScreen(instance: Long, change: (PersonScreen) -> PersonScreen) = _state.update { state ->
        val page = state.personScreen
        if (page == null || page.instance != instance || !isOnRoute(state.route, page)) state else state.copy(personScreen = change(page))
    }

    private fun isOnRoute(route: Route, page: PersonScreen): Boolean =
        route is Route.Person && route.treeId == page.treeId && route.personId == page.personId

    /** Launches [block] in the current session's scope, passing that scope as its owner token. */
    private fun inSession(block: suspend (CoroutineScope) -> Unit) {
        val owner = sessionScope
        owner.launch { block(owner) }
    }

    private fun isCurrent(owner: CoroutineScope): Boolean = owner === sessionScope && owner.isActive

    private fun applyIf(owner: CoroutineScope, change: (AppState) -> AppState) {
        if (isCurrent(owner)) _state.update(change)
    }

    private fun newSessionScope(): CoroutineScope =
        CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]) + lastResort)

    private fun resetSession() {
        cancelCitationWork()
        sessionScope.cancel()
        sessionScope = newSessionScope()
    }

    private fun currentRoute(): Route = Route.parse(UrlParts(bridge.currentUrl()).fragment)

    private fun viewerFor(screen: TreeScreen?): Viewer? {
        val tree = screen?.tree?.valueOrNull ?: return null
        val account = _state.value.account.valueOrNull ?: return null
        return Viewer(tree, account)
    }

    /** [block]'s result; FT-022: marked with when it was saved if the offline cache answered it. */
    /**
     * FT-134: a write's failure as its own screen shows it. An API error is itself; anything
     * outside the API's contract (a bug, an engine error) is [ApiFailure.SERVER], so the
     * operation that failed clears its busy state and shows its inline error, keeping its draft
     * and request ID, and the user decides whether to try again: nothing is resent by itself.
     * Cancellation is never a failure.
     */
    private fun Throwable.asApiFailure(): ApiException = when (this) {
        is CancellationException -> throw this
        is ApiException -> this
        else -> ApiException(ApiFailure.SERVER)
    }

    private suspend fun <T> load(block: suspend () -> T): Loadable<T> {
        val origin = CacheOrigin()
        return try {
            val value = withContext(origin) { block() }
            Loadable.Ready(value, savedAt = origin.savedAt)
        } catch (e: ApiException) {
            Loadable.Failed(e.failure)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // FT-134: anything else failing a read is that read's failure, with its own Retry.
            Loadable.Failed(ApiFailure.SERVER)
        }
    }

    companion object {
        /** FT-161: after this long a new token is from a later second than one just received. */
        private const val TOKEN_TIME_STEP_MILLIS = 1000L

        /** FT-158: answers that replace an account already shown; any other failure to read it again keeps it. */
        private val REFUSALS = setOf(ApiFailure.SESSION_EXPIRED, ApiFailure.FORBIDDEN, ApiFailure.NOT_FOUND)

        /** FT-133: the [BrowserBridge.preferenceGet] key and values of [AppState.showCardDates]. */
        internal const val CARD_DATES_KEY = "family-tree.card-dates"
        internal const val CARD_DATES_ON = "shown"
        internal const val CARD_DATES_OFF = "hidden"

        /** FT-155: the same for [AppState.showMiniMap]. */
        internal const val MINI_MAP_KEY = "family-tree.mini-map"
        internal const val MINI_MAP_ON = "shown"
        internal const val MINI_MAP_OFF = "hidden"

        /** Images kept for display at once (FT-008); the least recently used is dropped first. */
        internal const val MAX_CACHED_PHOTOS = 40

        /** Citation and source requests a person page runs at once; the rest wait their turn. */
        const val MAX_ACTIVE_CITATION_REQUESTS = 4

        /**
         * Citation scans open on a person page at once. With the profile photo that is the
         * three images [DEFAULT_PHOTO_CACHE_BYTES] has room for at the upload limit.
         */
        const val MAX_OPEN_SCANS = 2

        /**
         * Encoded image bytes kept for display (FT-008). Room for the three images a screen
         * can show at the 20 MiB upload limit, plus recently viewed ones.
         */
        const val DEFAULT_PHOTO_CACHE_BYTES: Long = 64L * 1024 * 1024

        /** People in name order, so the layout and pickers are stable between reloads. */
        internal fun sortedGraph(graph: TreeGraphDto): TreeGraphDto =
            graph.copy(people = graph.people.sortedWith(compareBy({ Viewer.sortKey(it).lowercase() }, { it.id })))

        /**
         * The unions whose partners are exactly these parents (either order), or,
         * with no second parent, the single-partner unions of [parentId]. A pair can
         * have several (married, divorced, remarried); the user picks one.
         */
        fun unionsForParents(graph: TreeGraphDto, parentId: String, otherParentId: String?): List<UnionDto> =
            graph.unions.filter { union ->
                if (otherParentId == null) {
                    union.partner1Id == parentId && union.partner2Id == null
                } else {
                    setOf(union.partner1Id, union.partner2Id) == setOf(parentId, otherParentId)
                }
            }

        /** The profile fields that differ between two records (FT-007), by the `:core` rule the server applies. */
        /**
         * FT-014: every active member can read their own proposals and withdraw a pending
         * one, including after losing their editing grant. The server filters the list.
         */
        fun canUseProposals(screen: TreeScreen): Boolean =
            screen.capabilities.valueOrNull?.proposals == true

        /**
         * FT-016: whether to offer the activity pane: the server's snapshot says owner or
         * whole-tree admin (tree-wide writes), or the owner until it arrives or if it failed.
         */
        fun canUseActivity(screen: TreeScreen, viewer: Viewer?): Boolean =
            screen.capabilities.valueOrNull?.canWriteTreeWide ?: (viewer?.canWrite == true)

        /**
         * FT-014: whether to show the graph create and link controls: the server's snapshot
         * (contributors, branch owners and admins included), or the owner's controls until
         * it arrives or if it failed. Merges and photos stay owner-only ([Viewer.canWrite]).
         */
        fun canEditGraph(screen: TreeScreen, viewer: Viewer): Boolean = screen.capabilities.valueOrNull?.canEdit ?: viewer.canWrite

        /** FT-114: [canEditGraph] for a person page's relationship shortcuts. */
        fun canEditFromPage(page: PersonScreen, viewer: Viewer): Boolean = page.capabilities.valueOrNull?.canEdit ?: viewer.canWrite

        /** FT-014: whether a proposal is approved field by field (an update), not as a whole record. */
        fun isPerField(proposal: ChangeProposalDto): Boolean =
            ProposalOperation.entries.firstOrNull { it.name == proposal.operation }?.isPerField ?: false

        fun differingFields(first: PersonDto, second: PersonDto): Set<MergeField> =
            PersonMerge.differingFields(PersonMerge.profileOf(first.toDomain()), PersonMerge.profileOf(second.toDomain()))

        internal fun mergeErrorFor(failure: ApiFailure): MergeError = when (failure) {
            ApiFailure.CONFLICT -> MergeError.CHANGED
            ApiFailure.FORBIDDEN -> MergeError.FORBIDDEN
            ApiFailure.NOT_FOUND -> MergeError.NOT_FOUND
            ApiFailure.INVALID -> MergeError.INVALID
            ApiFailure.UNAVAILABLE -> MergeError.UNAVAILABLE
            ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER -> MergeError.SERVER
        }

        /** FT-011: sessionStorage key of the invitation held across the sign-in redirect. */
        internal const val INVITATION_KEY = "family-tree.invitation"

        /** Failures after which the invitation may still be valid, so its token is kept for a retry. */
        private val RETRYABLE_JOIN_FAILURES = setOf(ApiFailure.UNAVAILABLE, ApiFailure.SERVER, ApiFailure.SESSION_EXPIRED)

        internal fun joinErrorFor(failure: ApiFailure): JoinError = when (failure) {
            ApiFailure.NOT_FOUND, ApiFailure.INVALID -> JoinError.NOT_VALID
            ApiFailure.CONFLICT, ApiFailure.FORBIDDEN -> JoinError.CANNOT_ACCEPT
            ApiFailure.UNAVAILABLE -> JoinError.UNAVAILABLE
            ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER -> JoinError.SERVER
        }

        /** FT-114: the server's error code first, when it names something the editor explains. */
        internal fun editorErrorFor(e: ApiException): EditorError = when (e.code) {
            ApiErrorCodes.RELATIONSHIP_CYCLE -> EditorError.CYCLE
            ApiErrorCodes.SAME_PERSON -> EditorError.SAME_PERSON
            ApiErrorCodes.DUPLICATE_CHILD_LINK -> EditorError.DUPLICATE_LINK
            ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER -> EditorError.NEW_PERSON_DATES_OUT_OF_ORDER
            ApiErrorCodes.INVALID_DATE, ApiErrorCodes.DEATH_RECORDED -> EditorError.NEW_PERSON_DATE_INVALID
            // FT-112: the family's partners changed since it was read, so the relationships name someone else now.
            ApiErrorCodes.PARENT_OUTSIDE_FAMILY, ApiErrorCodes.PARENT_RELATION_RECORDED -> EditorError.CHANGED
            else -> when (e.failure) {
                ApiFailure.CONFLICT -> EditorError.CHANGED
                ApiFailure.FORBIDDEN -> EditorError.FORBIDDEN
                ApiFailure.NOT_FOUND -> EditorError.NOT_FOUND
                ApiFailure.INVALID -> EditorError.INVALID
                ApiFailure.UNAVAILABLE -> EditorError.OFFLINE
                ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER -> EditorError.SERVER
            }
        }

        /** FT-113: a new request ID, made once per save. */
        @OptIn(ExperimentalUuidApi::class)
        internal fun newRequestId(): String = Uuid.random().toString()

        /** FT-132: the server's code first, for the life-date refusals the form explains. */
        internal fun formErrorFor(e: ApiException): FormError = when (e.code) {
            ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER -> FormError.LIFE_DATES_OUT_OF_ORDER
            ApiErrorCodes.INVALID_DATE, ApiErrorCodes.DEATH_RECORDED -> FormError.DATE_INVALID
            else -> formErrorFor(e.failure)
        }

        /** FT-132: why a person save failed, by the server's code first. */
        internal fun personEditErrorFor(e: ApiException): PersonEditError = when (e.code) {
            ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER -> PersonEditError.OUT_OF_ORDER
            ApiErrorCodes.DEATH_RECORDED -> PersonEditError.DEATH_RECORDED
            ApiErrorCodes.INVALID_DATE -> PersonEditError.INVALID_DATE
            ApiErrorCodes.NEEDS_APPROVAL_COMBINED -> PersonEditError.NEEDS_APPROVAL_COMBINED
            ApiErrorCodes.REQUEST_ID_REUSED, ApiErrorCodes.REQUEST_ALREADY_APPLIED -> PersonEditError.CHANGED
            else -> when (e.failure) {
                ApiFailure.CONFLICT -> PersonEditError.CHANGED
                ApiFailure.FORBIDDEN -> PersonEditError.FORBIDDEN
                ApiFailure.NOT_FOUND -> PersonEditError.NOT_FOUND
                ApiFailure.INVALID -> PersonEditError.INVALID
                ApiFailure.UNAVAILABLE -> PersonEditError.OFFLINE
                ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER -> PersonEditError.SERVER
            }
        }

        /**
         * FT-132: whether the person page offers Edit person: a person the caller may see, the
         * page's events loaded (recorded life dates are shown, never guessed) and edit access
         * (out of their branches a save is queued). The server decides every save.
         */
        fun canEditPerson(page: PersonScreen, viewer: Viewer): Boolean {
            val person = page.person.valueOrNull ?: return false
            return canEditFromPage(page, viewer) && viewer.canSeeDetails(person) && page.events is Loadable.Ready
        }

        internal fun formErrorFor(failure: ApiFailure): FormError = when (failure) {
            ApiFailure.CONFLICT, ApiFailure.INVALID -> FormError.INVALID
            ApiFailure.FORBIDDEN -> FormError.FORBIDDEN
            ApiFailure.NOT_FOUND -> FormError.NOT_FOUND
            ApiFailure.UNAVAILABLE -> FormError.UNAVAILABLE
            ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER -> FormError.SERVER
        }
    }
}
