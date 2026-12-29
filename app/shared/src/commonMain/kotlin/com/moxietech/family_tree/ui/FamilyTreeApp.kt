package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.layout.width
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
                            is AuthState.SignedIn -> SignedInShell(state, controller)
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
    // The account panel's state is the controller's, so Back and Escape close it first (PR #53 review).
    CompositionLocalProvider(LocalDateFormat provides effectiveDateFormat(state.account.valueOrNull?.dateFormat)) {
        Column(Modifier.fillMaxSize()) {
            Header(state, state.account.valueOrNull, controller, accountOpen = state.accountPanelOpen, onAccount = controller::toggleAccountPanel)
            HorizontalDivider(color = Palette.border)
            state.offlineSince?.let { OfflineBanner(it, onRefresh = controller::refresh) }
            if (state.unexpectedFailure) UnexpectedFailureBanner(controller)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val panelHeight = maxHeight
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
                // PR #53 review: over the page and no taller than it, so Sign out and Close stay reachable.
                if (state.accountPanelOpen) {
                    AccountPanel(state.account.valueOrNull, state, controller, Modifier.fillMaxWidth().heightIn(max = panelHeight))
                }
            }
        }
    }
}

/**
 * FT-134: the last-resort message for a failure no screen handled: standard and localized,
 * never the error's own text, with *Try again* (what is shown is read again) and *Dismiss*.
 */
@Composable
private fun UnexpectedFailureBanner(controller: FamilyTreeController) {
    val text = stringResource(Res.string.error_unexpected)
    Row(
        modifier = Modifier.fillMaxWidth().background(Palette.noticeBackground).padding(horizontal = 16.dp, vertical = 8.dp).announced(text),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text, color = Palette.accent, modifier = Modifier.weight(1f))
        TextButton(onClick = controller::recoverFromUnexpectedFailure) { Text(stringResource(Res.string.retry)) }
        TextButton(onClick = controller::dismissUnexpectedFailure) { Text(stringResource(Res.string.dismiss)) }
    }
}

/** FT-022: the server couldn't be reached; what is shown is the offline copy saved at [savedAt]. */
@Composable
private fun OfflineBanner(savedAt: Long, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Palette.noticeBackground).padding(horizontal = screenPadding(), vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(Res.string.offline_banner, shortTime(Instant.fromEpochMilliseconds(savedAt).toString())),
            modifier = Modifier.weight(1f),
            color = Palette.accent,
            fontSize = 13.sp,
        )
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
        // FT-020: on a phone the tree's name (or "My trees" to go back) takes the app name's place.
        if (!compact || state.route == Route.Trees) {
            Text(
                stringResource(Res.string.app_name),
                modifier = Modifier.clickable(role = Role.Button) { controller.navigate(Route.Trees) },
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        if (state.route != Route.Trees) {
            Text(
                stringResource(Res.string.my_trees),
                modifier = Modifier.clickable(role = Role.Button) { controller.navigate(Route.Trees) },
                color = Palette.accent,
                fontWeight = FontWeight.Medium,
            )
        }
        val treeName = when (state.route) {
            is Route.Tree -> state.treeScreen?.tree?.valueOrNull?.name
            is Route.Person -> state.personScreen?.tree?.valueOrNull?.name
            Route.Trees, is Route.JoinTree -> null
        }
        if (treeName != null) {
            Text(treeName, Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        if (account != null && !compact) {
            Text(account.email, color = Palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(4.dp))
        // FT-141: the account menu (date format, sign out), an in-page panel below the header.
        val expanded = stringResource(if (accountOpen) Res.string.account_menu_open else Res.string.account_menu_closed)
        val button: @Composable () -> Unit = { Text(stringResource(Res.string.account_menu)) }
        // PR #53 review: when the panel closes (Close, Back, Escape) the focus comes back here.
        val accountFocus = remember { FocusRequester() }
        var wasOpen by remember { mutableStateOf(accountOpen) }
        LaunchedEffect(accountOpen) {
            if (wasOpen && !accountOpen) runCatching { accountFocus.requestFocus() }
            wasOpen = accountOpen
        }
        val described = Modifier.focusRequester(accountFocus).semantics { stateDescription = expanded }
        if (compact) {
            TextButton(onClick = onAccount, modifier = described, content = { button() })
        } else {
            OutlinedButton(onClick = onAccount, modifier = described, content = { button() })
        }
    }
}
