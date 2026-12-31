package com.moxietech.family_tree.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.format.DateDisplay
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats
import com.moxietech.family_tree.state.AccountMessage
import com.moxietech.family_tree.state.AppState
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Loadable
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.date_format_auto
import family_tree.app.shared.generated.resources.date_format_day_month_year
import family_tree.app.shared.generated.resources.date_format_error
import family_tree.app.shared.generated.resources.date_format_example
import family_tree.app.shared.generated.resources.date_format_month_day_year
import family_tree.app.shared.generated.resources.date_format_month_name
import family_tree.app.shared.generated.resources.date_format_note
import family_tree.app.shared.generated.resources.date_format_offline
import family_tree.app.shared.generated.resources.date_format_saving
import family_tree.app.shared.generated.resources.date_format_selected
import family_tree.app.shared.generated.resources.date_format_title
import family_tree.app.shared.generated.resources.date_format_year_month_day
import family_tree.app.shared.generated.resources.error_try_again
import family_tree.app.shared.generated.resources.loading
import family_tree.app.shared.generated.resources.password_change
import family_tree.app.shared.generated.resources.password_change_note
import family_tree.app.shared.generated.resources.password_change_offline
import family_tree.app.shared.generated.resources.password_change_opening
import family_tree.app.shared.generated.resources.password_changed
import family_tree.app.shared.generated.resources.profile_checking
import family_tree.app.shared.generated.resources.profile_confirmed
import family_tree.app.shared.generated.resources.profile_edit
import family_tree.app.shared.generated.resources.profile_edit_note
import family_tree.app.shared.generated.resources.profile_edit_offline
import family_tree.app.shared.generated.resources.profile_unconfirmed
import family_tree.app.shared.generated.resources.retry
import family_tree.app.shared.generated.resources.settings
import family_tree.app.shared.generated.resources.settings_back
import family_tree.app.shared.generated.resources.settings_email
import family_tree.app.shared.generated.resources.settings_email_unverified
import family_tree.app.shared.generated.resources.settings_name
import family_tree.app.shared.generated.resources.settings_profile
import family_tree.app.shared.generated.resources.settings_security
import family_tree.app.shared.generated.resources.sign_out
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The sample date each choice is shown with: 12 March 1901, whose day and month can't be confused. */
private const val SAMPLE = "1901-03-12"

/**
 * FT-158: the header's account menu: *Settings* and *Sign out*, also when the account couldn't be
 * loaded. In the page rather than a popup, so the web's accessibility tree follows it. It takes
 * the keyboard focus and keeps it (Tab and the arrows go round its items, never to the page
 * behind it); Back, Escape, *Account* or a press beside it close it.
 */
@Composable
internal fun AccountMenu(controller: FamilyTreeController, modifier: Modifier = Modifier) {
    val settings = remember { FocusRequester() }
    val signOut = remember { FocusRequester() }
    var onSignOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { settings.requestFocus() } }
    Box(modifier.fillMaxSize().pointerInput(controller) { detectTapGestures { controller.closeAccountMenu() } }) {
        Column(
            Modifier.align(Alignment.TopEnd).padding(horizontal = screenPadding())
                .background(Palette.surface).border(1.dp, Palette.border)
                .onPreviewKeyEvent { event ->
                    // With two items, forward and back both lead to the other one.
                    if (event.key !in MENU_KEYS) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown) runCatching { (if (onSignOut) settings else signOut).requestFocus() }
                    true
                }
                // A press on the menu's own edge isn't one beside it.
                .pointerInput(Unit) { detectTapGestures { } }
                .width(IntrinsicSize.Max).widthIn(min = 180.dp)
                // Large text in a short window: both actions can still be reached.
                .verticalScroll(rememberScrollState()).padding(4.dp),
        ) {
            MenuItem(Res.string.settings, controller::openSettings, Modifier.focusRequester(settings))
            MenuItem(Res.string.sign_out, controller::signOut, Modifier.focusRequester(signOut).onFocusChanged { onSignOut = it.isFocused })
        }
    }
}

private val MENU_KEYS = setOf(Key.Tab, Key.DirectionDown, Key.DirectionUp)

@Composable
private fun MenuItem(label: StringResource, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(label), modifier = Modifier.fillMaxWidth())
    }
}

/**
 * FT-158: the signed-in person's own settings: **Profile** (account name and email, in full) and
 * FT-141's **Date format**, with FT-160's **Security** between them. It covers the page, which waits under it unchanged; its way back
 * stays in sight while the rest scrolls, also while the account loads or when it couldn't be.
 */
@Composable
internal fun SettingsScreen(state: AppState, controller: FamilyTreeController) {
    val back = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val announce = LocalAnnouncer.current
    val title = stringResource(Res.string.settings)
    LaunchedEffect(Unit) {
        // The page's own focus ends (a field there would keep a phone's keyboard open), then the way back takes it.
        focus.clearFocus(force = true)
        runCatching { back.requestFocus() }
        announce(title)
    }
    Column(Modifier.fillMaxSize().background(Palette.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = screenPadding(), vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = controller::closeSettings, modifier = Modifier.focusRequester(back)) { Text(stringResource(Res.string.settings_back)) }
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })
        }
        HorizontalDivider(color = Palette.border)
        AccountActionMessage(state.accountMessage, retry = state.account is Loadable.Ready, controller)
        when (val account = state.account) {
            Loadable.Loading -> LoadingPane(Modifier.announced(stringResource(Res.string.loading)))
            is Loadable.Failed -> FailurePane(
                account.failure,
                onRetry = controller::retry,
                backLabel = Res.string.settings_back,
                onBack = controller::closeSettings,
                retryRefusal = true,
            )
            is Loadable.Ready -> Box(Modifier.fillMaxSize()) {
                val scroll = rememberScrollState()
                Column(
                    Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = screenPadding(), vertical = 16.dp).widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    ProfileSection(account.value, offline = account.savedAt != null, state.accountActionStarting, controller)
                    SecuritySection(offline = account.savedAt != null, state.accountActionStarting, controller)
                    DateFormatSection(account.value, offline = account.savedAt != null, state, controller)
                }
                VerticalScrollIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun SectionTitle(text: StringResource) =
    Text(stringResource(text), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })

@Composable
private fun ProfileSection(account: AccountDto, offline: Boolean, starting: AccountAction?, controller: FamilyTreeController) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(Res.string.settings_profile)
        ProfileValue(Res.string.settings_name, account.displayName)
        ProfileValue(Res.string.settings_email, account.email)
        // FT-161: said only when the sign-in says so; an address is never called verified here.
        if (account.emailVerified == false) Text(stringResource(Res.string.settings_email_unverified), color = Palette.accent, fontSize = 13.sp)
        AccountActionButton(
            AccountAction.EDIT_PROFILE, Res.string.profile_edit, Res.string.profile_edit_note,
            offlineNote = Res.string.profile_edit_offline.takeIf { offline }, starting, controller,
        )
    }
}

/** One account detail, wrapped as far as it needs. Not merged with its label: the web's accessibility tree leaves merged text out. */
@Composable
private fun ProfileValue(label: StringResource, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(label), color = Palette.muted, fontSize = 13.sp)
        Text(value)
    }
}

/** FT-160: the way to Keycloak's password change; no password is ever typed here. */
@Composable
private fun SecuritySection(offline: Boolean, starting: AccountAction?, controller: FamilyTreeController) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(Res.string.settings_security)
        AccountActionButton(
            AccountAction.CHANGE_PASSWORD, Res.string.password_change, Res.string.password_change_note,
            offlineNote = Res.string.password_change_offline.takeIf { offline }, starting, controller,
        )
    }
}

/** What Keycloak's page for [action] is for, the way to it, and that it is opening. */
@Composable
private fun AccountActionButton(
    action: AccountAction,
    label: StringResource,
    note: StringResource,
    offlineNote: StringResource?,
    starting: AccountAction?,
    controller: FamilyTreeController,
) {
    if (offlineNote != null) Text(stringResource(offlineNote), color = Palette.accent)
    Text(stringResource(note), color = Palette.muted, fontSize = 13.sp)
    // Not disabled while it opens, which would take the keyboard focus from it; the controller starts one at a time.
    OutlinedButton(onClick = { controller.openAccountAction(action) }) { Text(stringResource(label)) }
    if (starting == action) {
        val opening = stringResource(Res.string.password_change_opening)
        Text(opening, color = Palette.muted, fontSize = 13.sp, modifier = Modifier.announced(opening))
    }
}

/**
 * FT-160: how an account action ended, over the scrolled part, so it is in sight also when the
 * account couldn't be loaded; that failure then has its own *Try again* ([retry] false).
 */
@Composable
private fun AccountActionMessage(shown: AccountMessage?, retry: Boolean, controller: FamilyTreeController) {
    val message = when (shown) {
        AccountMessage.PASSWORD_CHANGED -> stringResource(Res.string.password_changed)
        AccountMessage.PROFILE_CHECKING -> stringResource(Res.string.profile_checking)
        AccountMessage.PROFILE_CONFIRMED -> stringResource(Res.string.profile_confirmed)
        AccountMessage.PROFILE_UNCONFIRMED -> stringResource(Res.string.profile_unconfirmed)
        AccountMessage.FAILED -> stringResource(Res.string.error_try_again)
        null -> return
    }
    Row(
        Modifier.fillMaxWidth().background(Palette.noticeBackground).padding(horizontal = screenPadding(), vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            message,
            color = if (shown == AccountMessage.FAILED) MaterialTheme.colorScheme.error else Palette.accent,
            modifier = Modifier.weight(1f).announced(message).padding(vertical = 8.dp),
        )
        if (shown == AccountMessage.PROFILE_UNCONFIRMED && retry) {
            TextButton(onClick = { controller.confirmProfile() }) { Text(stringResource(Res.string.retry)) }
        }
    }
}

/**
 * FT-141: each format is a radio choice with the sample date written that way; Automatic shows
 * the format this device's locale gives. A choice applies at once to every date shown and never
 * changes a stored date.
 */
@Composable
private fun DateFormatSection(account: AccountDto, offline: Boolean, state: AppState, controller: FamilyTreeController) {
    val labels = dateLabels()
    val automatic = effectiveDateFormat(DateFormat.AUTO.name)
    val chosen = DateFormats.of(account.dateFormat) ?: DateFormat.AUTO
    val announce = LocalAnnouncer.current
    var said by remember { mutableStateOf(chosen) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(Res.string.date_format_title)
        if (offline) Text(stringResource(Res.string.date_format_offline), color = Palette.accent)
        Column(Modifier.selectableGroup()) {
            DateFormat.entries.forEach { format ->
                val example = DateDisplay.format(SAMPLE, labels, if (format == DateFormat.AUTO) automatic else format)
                val text = stringResource(label(format)) + " · " + stringResource(Res.string.date_format_example, example)
                val selectedText = stringResource(Res.string.date_format_selected, text)
                // A new choice is said; one undone by a failed save leaves that to the error.
                if (chosen == format) LaunchedEffect(chosen) {
                    if (said != chosen && state.dateFormatError == null) announce(selectedText)
                    said = chosen
                }
                // Compose's web accessibility tree shows a radio button without its state, so its
                // name says it there; the apps' screen readers say it themselves.
                val named = if (chosen == format && controller.unwindsWithHistory) Modifier.semantics { contentDescription = selectedText } else Modifier
                Row(
                    // Not disabled while a choice is saved, which would take the keyboard focus
                    // from it; the controller sends one change at a time.
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = chosen == format, role = Role.RadioButton) { controller.setDateFormat(format) }
                        .then(named)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = chosen == format, onClick = null)
                    Text(text, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        if (state.dateFormatSaving) Text(stringResource(Res.string.date_format_saving), color = Palette.muted, fontSize = 13.sp)
        state.dateFormatError?.let {
            val message = stringResource(Res.string.date_format_error)
            Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.revealOnChange(it).announced(message))
        }
        Text(stringResource(Res.string.date_format_note), color = Palette.muted, fontSize = 13.sp)
    }
}

private fun label(format: DateFormat): StringResource = when (format) {
    DateFormat.AUTO -> Res.string.date_format_auto
    DateFormat.DAY_MONTH_YEAR -> Res.string.date_format_day_month_year
    DateFormat.MONTH_DAY_YEAR -> Res.string.date_format_month_day_year
    DateFormat.YEAR_MONTH_DAY -> Res.string.date_format_year_month_day
    DateFormat.MONTH_NAME -> Res.string.date_format_month_name
}
