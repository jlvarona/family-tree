package com.moxietech.family_tree.ui

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import family_tree.app.shared.generated.resources.date_format_error
import family_tree.app.shared.generated.resources.settings
import family_tree.app.shared.generated.resources.account_menu_closed
import family_tree.app.shared.generated.resources.account_menu_open
import family_tree.app.shared.generated.resources.account_menu
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.auth.SignedOutReason
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.state.AppState
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Loadable
import com.moxietech.family_tree.state.valueOrNull
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.app_name
import family_tree.app.shared.generated.resources.join_sign_in_body
import family_tree.app.shared.generated.resources.join_title
import family_tree.app.shared.generated.resources.my_trees
import family_tree.app.shared.generated.resources.offline_banner
import family_tree.app.shared.generated.resources.retry
import family_tree.app.shared.generated.resources.session_expired
import family_tree.app.shared.generated.resources.sign_in
import family_tree.app.shared.generated.resources.sign_in_body
import family_tree.app.shared.generated.resources.sign_in_failed
import family_tree.app.shared.generated.resources.sign_in_not_verified
import family_tree.app.shared.generated.resources.sign_in_title
import family_tree.app.shared.generated.resources.sign_in_unavailable
import family_tree.app.shared.generated.resources.sign_out
import family_tree.app.shared.generated.resources.signed_out_provider_session_may_remain
import family_tree.app.shared.generated.resources.signing_in
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import family_tree.app.shared.generated.resources.error_unexpected
import family_tree.app.shared.generated.resources.dismiss

/**
 * The web workflow (FT-005): sign-in, tree list, tree views and the person
 * page (FT-006). What is shown follows [AppState.auth] first, so nothing from a
 * previous session is rendered while signed out, expired or redirecting.
 */
@Composable
fun FamilyTreeApp(controller: FamilyTreeController) {
    val state by controller.state.collectAsState()
    FamilyTreeTheme {
        // FT-020: phone-width windows get the compact layouts (LocalCompact). The safe-drawing
        // padding keeps content clear of an app's status and navigation bars; on the web and
        // the desktop it is zero.
        // FT-116 (§6): Escape unwinds like Back (the editor, a menu or pane, then the selection)
        // and never leaves the screen; a field or menu that uses Escape itself gets it first.
        Surface(Modifier.fillMaxSize(), color = Palette.background) {
            EscapeRoot(keepsFocus = controller.unwindsWithHistory, onEscape = controller::closeTopPane) {
                BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    // FT-116: live-region texts are also announced through the platform (the web).
                    CompositionLocalProvider(LocalCompact provides isCompactWidth(maxWidth), LocalAnnouncer provides controller::announce) {
                        when (val auth = state.auth) {
                            AuthState.Starting, AuthState.Redirecting -> LoadingPane(message = Res.string.signing_in)
                            is AuthState.SignedOut ->
                                SignInScreen(auth.reason, invited = state.route is Route.JoinTree, onSignIn = controller::signIn)
                            // FT-160: an app can go straight from one account to another; what was typed
                            // in the first one's forms must never be the second one's to see.
                            is AuthState.SignedIn -> key(auth.subject) { SignedInShell(state, controller) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * FT-116: Escape calls [onEscape] (what is open closes; with nothing open, nothing happens).
 * Key events reach only a focused node and its ancestors, but on the web a click doesn't move
 * the keyboard focus, and a focused control removed by the flow it opened (a connection handle)
 * leaves none (PR #45 review). So with [keepsFocus] this root takes the focus whenever nothing
 * inside holds it; a focused control, field or open menu still gets the key first.
 */
@Composable
internal fun EscapeRoot(keepsFocus: Boolean, onEscape: () -> Boolean, content: @Composable () -> Unit) {
    val requester = remember { FocusRequester() }
    var lost by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(false) }
    // Something may have taken the focus since it was lost: it keeps it.
    if (keepsFocus) LaunchedEffect(lost) { if (!held) runCatching { requester.requestFocus() } }
    val focus = if (keepsFocus) {
        Modifier.focusRequester(requester).onFocusChanged {
            held = it.hasFocus
            if (!it.hasFocus) lost++
        }.focusable()
    } else {
        Modifier
    }
    Box(
        Modifier.fillMaxSize()
            .onKeyEvent { it.type == KeyEventType.KeyDown && it.key == Key.Escape && onEscape() }
            .then(focus),
    ) { content() }
}

@Composable
private fun SignInScreen(reason: SignedOutReason?, invited: Boolean, onSignIn: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(Res.string.app_name), fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            // FT-011: an invitation link opened while signed out says what signing in is for.
            Text(stringResource(if (invited) Res.string.join_title else Res.string.sign_in_title), fontSize = 18.sp, textAlign = TextAlign.Center)
            Text(
                stringResource(if (invited) Res.string.join_sign_in_body else Res.string.sign_in_body),
                color = Palette.muted,
                textAlign = TextAlign.Center,
            )
            val message = when (reason) {
                SignedOutReason.SESSION_EXPIRED -> Res.string.session_expired
                SignedOutReason.SIGN_IN_FAILED -> Res.string.sign_in_failed
                SignedOutReason.SIGN_IN_NOT_VERIFIED -> Res.string.sign_in_not_verified
                SignedOutReason.BROWSER_UNSUPPORTED -> Res.string.sign_in_unavailable
                SignedOutReason.PROVIDER_SESSION_MAY_REMAIN -> Res.string.signed_out_provider_session_may_remain
                null -> null
            }
            if (message != null) {
                Text(
                    stringResource(message),
                    modifier = Modifier.fillMaxWidth().background(Palette.noticeBackground, MaterialTheme.shapes.medium)
                        .padding(12.dp),
                    color = Palette.accent,
                    textAlign = TextAlign.Center,
                )
            }
            Button(onClick = onSignIn) { Text(stringResource(Res.string.sign_in)) }
        }
    }
}

@Composable
private fun SignedInShell(state: AppState, controller: FamilyTreeController) {
    // FT-141: every date below is written in the account's format (Automatic: the platform locale's).
    // The account menu's and Settings' state is the controller's, so Back and Escape close them first (FT-158).
    CompositionLocalProvider(
        LocalDateFormat provides effectiveDateFormat(state.account.valueOrNull?.dateFormat),
        LocalDateFormatSaved provides !state.dateFormatSaving,
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(state, state.account.valueOrNull, controller, accountOpen = state.accountMenuOpen, onAccount = controller::toggleAccountMenu)
            HorizontalDivider(color = Palette.border)
            Banners {
                state.offlineSince?.let { OfflineBanner(it, onRefresh = controller::refresh) }
                if (state.unexpectedFailure) UnexpectedFailureBanner(controller)
                if (state.dateFormatError != null && !state.settingsOpen) DateFormatFailureBanner(controller)
            }
            // FT-158: before the page in the keyboard's order (drawn over it), so Tab goes on from
            // Account to its menu.
            Box(Modifier.fillMaxSize()) {
                if (state.accountMenuOpen) AccountMenu(controller, Modifier.zIndex(1f))
                if (state.settingsOpen) SettingsScreen(state, controller)
                PageUnderSettings(covered = state.settingsOpen) {
                // FT-115: zoom and scroll belong to the open tree, so they outlast the canvas leaving
                // the screen (a pane over it, a reload after a save). FT-151: also a visit to a person
                // page, so *Back to tree* shows the place left behind.
                val treeViewport = remember(state.treeScreen?.instance) { TreeViewport() }
                when (val account = state.account) {
                    Loadable.Loading -> LoadingPane()
                    is Loadable.Failed -> FailurePane(account.failure, onRetry = controller::retry)
                    is Loadable.Ready -> when (val route = state.route) {
                        Route.Trees -> TreeListScreen(state.trees, state.form, controller)
                        is Route.Tree -> state.treeScreen?.takeIf { it.treeId == route.treeId }
                            ?.let { TreeScreenView(it, account.value, state, controller, treeViewport) }
                            ?: LoadingPane()
                        is Route.Person -> state.personScreen
                            ?.takeIf { it.treeId == route.treeId && it.personId == route.personId }
                            ?.let { PersonPage(it, account.value, controller) }
                            ?: LoadingPane()
                        is Route.JoinTree -> state.joinScreen
                            ?.takeIf { it.treeId == route.treeId }
                            ?.let { JoinTreeScreen(it, controller) }
                            ?: LoadingPane()
                    }
                }
                }
            }
        }
    }
}

/**
 * FT-158: the route's page. While Settings [covered] it, it stays composed and measured, since
 * its forms, scrolling and zoom live in it, but it isn't placed: nothing of it is drawn, pressed,
 * focused, read by a screen reader or announced until Settings closes.
 */
@Composable
private fun PageUnderSettings(covered: Boolean, content: @Composable () -> Unit) {
    val hidden by rememberUpdatedState(covered)
    Box(
        Modifier.fillMaxSize()
            .focusProperties { onEnter = { if (hidden) cancelFocusChange() } }
            .focusGroup()
            .then(if (covered) Modifier.clearAndSetSemantics {} else Modifier)
            .layout { measurable, constraints ->
                val page = measurable.measure(constraints)
                layout(page.width, page.height) { if (!covered) page.place(0, 0) }
            },
    ) {
        CompositionLocalProvider(LocalAnnouncer provides if (covered) SILENT else LocalAnnouncer.current, content = content)
    }
}

private val SILENT: (String) -> Unit = {}

/**
 * FT-158: the messages above the page. Together they take at most two fifths of the height left
 * and scroll in it, so the page and the account menu keep room, also with large text.
 */
@Composable
private fun Banners(content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxWidth()
            .layout { measurable, constraints ->
                val banners = measurable.measure(constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight * 2 / 5))
                layout(banners.width, banners.height) { banners.place(0, 0) }
            }
            .verticalScroll(scroll),
        content = content,
    )
}

/** One message with its actions beside it, or below it when they don't fit. */
@Composable
private fun Banner(text: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().background(Palette.noticeBackground).padding(horizontal = screenPadding(), vertical = 4.dp).then(modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Palette.accent, fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = actions)
    }
}

/** FT-158: a date format chosen in Settings couldn't be saved, and Settings was left before the answer. */
@Composable
private fun DateFormatFailureBanner(controller: FamilyTreeController) {
    val text = stringResource(Res.string.date_format_error)
    Banner(text, Modifier.announced(text)) {
        TextButton(onClick = controller::openSettings) { Text(stringResource(Res.string.settings)) }
        TextButton(onClick = controller::dismissDateFormatError) { Text(stringResource(Res.string.dismiss)) }
    }
}

/**
 * FT-134: the last-resort message for a failure no screen handled: standard and localized,
 * never the error's own text, with *Try again* (what is shown is read again) and *Dismiss*.
 */
@Composable
private fun UnexpectedFailureBanner(controller: FamilyTreeController) {
    val text = stringResource(Res.string.error_unexpected)
    Banner(text, Modifier.announced(text)) {
        TextButton(onClick = controller::recoverFromUnexpectedFailure) { Text(stringResource(Res.string.retry)) }
        TextButton(onClick = controller::dismissUnexpectedFailure) { Text(stringResource(Res.string.dismiss)) }
    }
}

/** FT-022: the server couldn't be reached; what is shown is the offline copy saved at [savedAt]. */
@Composable
private fun OfflineBanner(savedAt: Long, onRefresh: () -> Unit) {
    Banner(stringResource(Res.string.offline_banner, shortTime(Instant.fromEpochMilliseconds(savedAt).toString()))) {
        TextButton(onClick = onRefresh) { Text(stringResource(Res.string.retry)) }
    }
}

@Composable
private fun Header(state: AppState, account: AccountDto?, controller: FamilyTreeController, accountOpen: Boolean = false, onAccount: () -> Unit = {}) {
    val compact = LocalCompact.current
    Row(
        modifier = Modifier.fillMaxWidth().background(Palette.surface).padding(horizontal = screenPadding(), vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
    ) {
        // FT-158: Account is measured first, so nothing beside it (a long name or email, large
        // text) can take its room; it stays at the end, over its menu.
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)) {
            // FT-020: on a phone the tree's name (or "My trees" to go back) takes the app name's place.
            if (!compact || state.route == Route.Trees) {
                Text(
                    stringResource(Res.string.app_name),
                    modifier = Modifier.clickable(role = Role.Button) { controller.openTreeList() },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            if (state.route != Route.Trees) {
                Text(
                    stringResource(Res.string.my_trees),
                    modifier = Modifier.clickable(role = Role.Button) { controller.openTreeList() },
                    color = Palette.accent,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val treeName = when (state.route) {
                is Route.Tree -> state.treeScreen?.tree?.valueOrNull?.name
                is Route.Person -> state.personScreen?.tree?.valueOrNull?.name
                Route.Trees, is Route.JoinTree -> null
            }
            if (treeName != null) {
                Text(treeName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (account != null && !compact) {
                // At most half of what is left, so the tree's name keeps the other half; Settings has it in full.
                val half = Modifier.layout { measurable, constraints ->
                    val email = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth / 2))
                    layout(email.width, email.height) { email.place(0, 0) }
                }
                Text(account.email, half, color = Palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // FT-158: the account menu (Settings, Sign out), in the page below the header.
        val expanded = stringResource(if (accountOpen) Res.string.account_menu_open else Res.string.account_menu_closed)
        val button: @Composable () -> Unit = { Text(stringResource(Res.string.account_menu)) }
        // FT-158: when the menu or Settings closes the focus comes back here, except from the
        // menu into Settings, which takes it.
        val accountFocus = remember { FocusRequester() }
        var before by remember { mutableStateOf(accountOpen to state.settingsOpen) }
        LaunchedEffect(accountOpen, state.settingsOpen) {
            val (menuWasOpen, settingsWereOpen) = before
            before = accountOpen to state.settingsOpen
            val opensSettings = state.settingsOpen && !settingsWereOpen
            val leavesSettings = settingsWereOpen && !state.settingsOpen
            if (!accountOpen && !opensSettings && (menuWasOpen || leavesSettings)) runCatching { accountFocus.requestFocus() }
        }
        val described = Modifier.focusRequester(accountFocus).semantics { stateDescription = expanded }
        if (compact) {
            TextButton(onClick = onAccount, modifier = described, content = { button() })
        } else {
            OutlinedButton(onClick = onAccount, modifier = described, content = { button() })
        }
    }
}
