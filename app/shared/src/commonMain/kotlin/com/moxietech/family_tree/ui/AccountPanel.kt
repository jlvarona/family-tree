package com.moxietech.family_tree.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.format.DateDisplay
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats
import com.moxietech.family_tree.state.AppState
import com.moxietech.family_tree.state.FamilyTreeController
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.account_close
import family_tree.app.shared.generated.resources.date_format_auto
import family_tree.app.shared.generated.resources.date_format_day_month_year
import family_tree.app.shared.generated.resources.date_format_error
import family_tree.app.shared.generated.resources.date_format_example
import family_tree.app.shared.generated.resources.date_format_month_day_year
import family_tree.app.shared.generated.resources.date_format_month_name
import family_tree.app.shared.generated.resources.date_format_note
import family_tree.app.shared.generated.resources.date_format_title
import family_tree.app.shared.generated.resources.date_format_year_month_day
import family_tree.app.shared.generated.resources.sign_out
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The sample date each choice is shown with: 12 March 1901, whose day and month can't be confused. */
private const val SAMPLE = "1901-03-12"

/**
 * FT-141: the account menu, an in-page panel under the header (no popup, so the web's
 * accessibility tree follows it): the account, the date format and Sign out. Each format is a
 * radio choice with the sample date written that way; Automatic names the format the platform
 * locale gives. A choice applies at once to every date shown and never changes a stored date.
 * Sign out stays here even when the account couldn't be loaded ([account] null).
 */
@Composable
internal fun AccountPanel(account: AccountDto?, state: AppState, controller: FamilyTreeController, modifier: Modifier = Modifier) {
    val labels = dateLabels()
    val automatic = effectiveDateFormat(DateFormat.AUTO.name)
    val chosen = DateFormats.of(account?.dateFormat) ?: DateFormat.AUTO
    // PR #53 review: bounded by [modifier] to the page's height; the choices scroll and the
    // actions stay at the bottom, so Sign out and Close are reachable at any height.
    Column(modifier.background(Palette.surface).border(1.dp, Palette.border)) {
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = screenPadding(), vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        account?.let { Text(it.email, color = Palette.muted) }
        if (account != null) {
            Text(stringResource(Res.string.date_format_title), fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Column(Modifier.selectableGroup()) {
                DateFormat.entries.forEach { format ->
                    val example = DateDisplay.format(SAMPLE, labels, if (format == DateFormat.AUTO) automatic else format)
                    val text = stringResource(label(format)) + " · " + stringResource(Res.string.date_format_example, example)
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = chosen == format, role = Role.RadioButton, enabled = !state.dateFormatSaving) { controller.setDateFormat(format) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = chosen == format, onClick = null, enabled = !state.dateFormatSaving)
                        Text(text, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            Text(stringResource(Res.string.date_format_note), color = Palette.muted, fontSize = 13.sp)
            state.dateFormatError?.let {
                val message = stringResource(Res.string.date_format_error)
                Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.announced(message))
            }
        }
    }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = screenPadding(), vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = controller::signOut) { Text(stringResource(Res.string.sign_out)) }
        TextButton(onClick = controller::closeAccountPanel) { Text(stringResource(Res.string.account_close)) }
    }
    }
}

private fun label(format: DateFormat): StringResource = when (format) {
    DateFormat.AUTO -> Res.string.date_format_auto
    DateFormat.DAY_MONTH_YEAR -> Res.string.date_format_day_month_year
    DateFormat.MONTH_DAY_YEAR -> Res.string.date_format_month_day_year
    DateFormat.YEAR_MONTH_DAY -> Res.string.date_format_year_month_day
    DateFormat.MONTH_NAME -> Res.string.date_format_month_name
}
