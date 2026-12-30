package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.format.DateEntry
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.IsoDate
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.state.DateFieldValue
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.calendar
import family_tree.app.shared.generated.resources.date_calendar
import family_tree.app.shared.generated.resources.date_calendar_closed
import family_tree.app.shared.generated.resources.date_calendar_open
import family_tree.app.shared.generated.resources.date_calendar_ranges
import family_tree.app.shared.generated.resources.date_calendar_year
import family_tree.app.shared.generated.resources.date_calendar_year_range
import family_tree.app.shared.generated.resources.date_error_impossible
import family_tree.app.shared.generated.resources.date_error_reversed
import family_tree.app.shared.generated.resources.date_error_unreadable
import family_tree.app.shared.generated.resources.date_input_hint
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val DAY_MILLIS = 86_400_000L

/** FT-145: the date the empty field shows as its example (13 March 1971: day and month differ, so the order shows). */
private const val PLACEHOLDER_DATE = "1971-03-13"

/** The calendar's years: rapid year navigation in its year grid; earlier dates are typed. */
private val CALENDAR_YEARS = 1000..2100

/**
 * FT-131: a date typed in the person's format (FT-141) and the app's language, or picked on an
 * inline calendar. Typing is never rewritten under the caret; a valid date is tidied into its
 * written form when the field loses focus, and redrawn if the format changes, the stored value
 * unchanged. Uncertainty is typed ("about 1890", "between 1880 and 1885", "1880–1885"). The
 * calendar sets a single date and keeps its qualifier (about, before, after); it never fills a
 * missing day or month on its own. Ranges and periods are typed.
 *
 * [onChange] receives what the field reads as ([DateFieldValue]): what was typed, its ISO
 * value, or why it can't be read, shown under the field.
 *
 * FT-145: the label stays above the field, an empty field shows a gray example in that format
 * (13 March 1971), and a calendar icon inside the field opens and closes the calendar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateInput(
    label: StringResource,
    value: DateFieldValue,
    onChange: (DateFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val labels = dateLabels()
    val format = LocalDateFormat.current
    val shown = value.text ?: value.iso?.let { DateEntry.text(it, labels, format) }.orEmpty()
    val examples = listOf("1901-03-12", "1890~", "[1880..1885]", "1880/1885").map { DateEntry.text(it, labels, format) }
    // FT-145: the gray example in an empty field, in the person's format and the app's language.
    val example = DateEntry.text(PLACEHOLDER_DATE, labels, format)
    var calendarOpen by remember { mutableStateOf(false) }
    val current = value.iso?.takeIf { !value.invalid }?.let(IsoDates::parse)
    val single: IsoDate.Point? = when (current) {
        is IsoDate.Point -> current
        is IsoDate.Before -> current.point
        is IsoDate.After -> current.point
        else -> null
    }
    val calendarFits = current == null || single != null

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val error = value.problem?.let { problem ->
            when (problem) {
                DateEntry.Problem.UNREADABLE -> stringResource(Res.string.date_error_unreadable, examples[0], examples[1])
                DateEntry.Problem.IMPOSSIBLE -> stringResource(Res.string.date_error_impossible)
                DateEntry.Problem.REVERSED -> stringResource(Res.string.date_error_reversed)
            }
        }
        // FT-145: the field holds its own text, so its label can stay above it and the format's
        // example show in gray while it is empty. What the user types goes to [onChange]; a
        // change from outside (tidied on leaving the field, another format, a picked day) is
        // written back. The example is a placeholder only: it is never the field's text.
        val field = rememberTextFieldState(shown)
        // FT-158: the format the text was last read in.
        var typedIn by remember { mutableStateOf(format) }
        val latestFormat by rememberUpdatedState(format)
        val latestShown by rememberUpdatedState(shown)
        val latestChange by rememberUpdatedState(onChange)
        val latestRead by rememberUpdatedState { typed: String -> read(typed, labels, format) }
        LaunchedEffect(shown) {
            if (field.text.toString() != shown) field.setTextAndPlaceCursorAtEnd(shown)
        }
        LaunchedEffect(field) {
            snapshotFlow { field.text.toString() }.collect { typed ->
                if (typed != latestShown) {
                    typedIn = latestFormat
                    latestChange(latestRead(typed))
                }
            }
        }
        // FT-158: what was typed was read in the format it was typed in. When the format changes, a
        // date keeps its day and month and is written the new way (never left looking like another
        // day). Text that couldn't be read is tried again as it stands, but only once the format is
        // saved: a failed save takes it back, and the text must then be as invalid as before.
        val saved = LocalDateFormatSaved.current
        LaunchedEffect(format, saved) {
            if (typedIn == format || (value.invalid && !saved)) return@LaunchedEffect
            typedIn = format
            val typed = value.text ?: return@LaunchedEffect
            if (value.invalid) onChange(read(typed, labels, format)) else if (value.iso != null) onChange(value.copy(text = null))
        }
        val calendarName = stringResource(Res.string.date_calendar)
        val openText = stringResource(if (calendarOpen) Res.string.date_calendar_open else Res.string.date_calendar_closed)
        OutlinedTextField(
            state = field,
            label = { Text(stringResource(label)) },
            labelPosition = TextFieldLabelPosition.Attached(alwaysMinimize = true),
            placeholder = { Text(example, color = Palette.muted) },
            trailingIcon = {
                IconButton(
                    onClick = { calendarOpen = !calendarOpen },
                    enabled = calendarFits,
                    // A 48 dp touch target: the field's icon slot would otherwise keep it at 40.
                    modifier = Modifier.size(48.dp).semantics {
                        stateDescription = openText
                        if (calendarFits) {
                            if (calendarOpen) collapse { calendarOpen = false; true } else expand { calendarOpen = true; true }
                        }
                    },
                ) { Icon(painterResource(Res.drawable.calendar), contentDescription = calendarName) }
            },
            isError = error != null,
            lineLimits = TextFieldLineLimits.SingleLine,
            supportingText = {
                val hint = stringResource(Res.string.date_input_hint, examples[0], examples[1], examples[2], examples[3])
                Text(listOfNotNull(error ?: hint, note).joinToString(" "), modifier = if (error != null) Modifier.announced(error) else Modifier)
            },
            modifier = Modifier.fillMaxWidth().onFocusChanged { focus ->
                // Tidied only on leaving the field, so the caret, deletion and paste are never disturbed.
                if (!focus.isFocused && value.text != null && value.iso != null && !value.invalid) onChange(value.copy(text = null))
            },
        )
        if (!calendarFits) Text(stringResource(Res.string.date_calendar_ranges, examples[2]), color = Palette.muted, style = MaterialTheme.typography.bodySmall)
        if (calendarOpen && calendarFits) {
            val exact = single?.takeIf { it.day != null && it.year in CALENDAR_YEARS }
            val month = single?.takeIf { it.year in CALENDAR_YEARS }
            val state = rememberDatePickerState(
                initialSelectedDateMillis = exact?.let { millis(it.year, it.month!!, it.day!!) },
                // A partial date opens on its month or year, nothing selected: no day is filled in.
                initialDisplayedMonthMillis = month?.let { millis(it.year, it.month ?: 1, 1) },
                yearRange = CALENDAR_YEARS,
            )
            // PR #54 review: a valid date typed while the calendar is open moves it there; a day is
            // selected only for an exact date, so a year or a month alone fills nothing in.
            // An empty, unreadable or out-of-range field clears the selection (PR #54 review), so picking
            // the day that was selected before is a new choice; the month shown stays where it was.
            LaunchedEffect(single) {
                val target = single?.takeIf { it.year in CALENDAR_YEARS }
                if (target == null) {
                    state.selectedDateMillis = null
                    return@LaunchedEffect
                }
                millis(target.year, target.month ?: 1, 1)?.let { state.displayedMonthMillis = it }
                state.selectedDateMillis = target.day?.let { millis(target.year, target.month!!, it) }
            }
            LaunchedEffect(state.selectedDateMillis) {
                val picked = state.selectedDateMillis ?: return@LaunchedEffect
                if (exact != null && picked == millis(exact.year, exact.month!!, exact.day!!)) return@LaunchedEffect
                val point = IsoDates.dayAt(picked / DAY_MILLIS)
                // The qualifier stays: picking a day for "about 1890" gives "about <that day>".
                val date: IsoDate = when (current) {
                    is IsoDate.Point -> point.copy(approximate = current.approximate)
                    is IsoDate.Before -> IsoDate.Before(point)
                    is IsoDate.After -> IsoDate.After(point)
                    else -> point
                }
                IsoDates.parse(date.iso)?.let { onChange(DateFieldValue(iso = it.iso)) }
                calendarOpen = false
            }
            // Direct year entry in the picker: the year grid is for nearby years, this for any other one.
            var yearText by remember { mutableStateOf("") }
            val goToYear = yearText.toIntOrNull()
            OutlinedTextField(
                value = yearText,
                onValueChange = { typed ->
                    yearText = typed.filter(Char::isDigit).take(4)
                    val year = yearText.toIntOrNull()?.takeIf { it in CALENDAR_YEARS } ?: return@OutlinedTextField
                    val shownMonth = IsoDates.dayAt(state.displayedMonthMillis / DAY_MILLIS).month ?: 1
                    millis(year, shownMonth, 1)?.let { state.displayedMonthMillis = it }
                },
                label = { Text(stringResource(Res.string.date_calendar_year)) },
                singleLine = true,
                isError = goToYear != null && yearText.length == 4 && goToYear !in CALENDAR_YEARS,
                supportingText = { Text(stringResource(Res.string.date_calendar_year_range, CALENDAR_YEARS.first, CALENDAR_YEARS.last)) },
            )
            // FT-144: labels that name the days the calendar shows, also on the web behind UTC.
            val dateFormatter = remember { calendarDateFormatter() }
            DatePicker(state = state, dateFormatter = dateFormatter, showModeToggle = false, title = null, headline = null)
        }
    }
}

private fun read(typed: String, labels: com.moxietech.family_tree.format.DateLabels, format: DateFormat): DateFieldValue =
    when (val result = DateEntry.read(typed, labels, format)) {
        DateEntry.Result.Empty -> DateFieldValue(text = typed)
        is DateEntry.Result.Valid -> DateFieldValue(text = typed, iso = result.iso)
        is DateEntry.Result.Invalid -> DateFieldValue(text = typed, problem = result.problem)
    }

private fun millis(year: Int, month: Int, day: Int): Long? = IsoDates.epochDay(year, month, day)?.let { it * DAY_MILLIS }
