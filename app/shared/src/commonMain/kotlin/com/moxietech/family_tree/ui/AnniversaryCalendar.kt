package com.moxietech.family_tree.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.state.Anniversaries
import com.moxietech.family_tree.state.Anniversary
import com.moxietech.family_tree.state.CalendarDays
import com.moxietech.family_tree.state.CalendarMode
import com.moxietech.family_tree.state.CalendarState
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Occasion
import com.moxietech.family_tree.state.Viewer
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.calendar_birthday
import family_tree.app.shared.generated.resources.calendar_count
import family_tree.app.shared.generated.resources.calendar_day_today
import family_tree.app.shared.generated.resources.calendar_death
import family_tree.app.shared.generated.resources.calendar_empty_day
import family_tree.app.shared.generated.resources.calendar_empty_month
import family_tree.app.shared.generated.resources.calendar_empty_week
import family_tree.app.shared.generated.resources.calendar_leap_day
import family_tree.app.shared.generated.resources.calendar_month
import family_tree.app.shared.generated.resources.calendar_next_month
import family_tree.app.shared.generated.resources.calendar_next_week
import family_tree.app.shared.generated.resources.calendar_original_date
import family_tree.app.shared.generated.resources.calendar_previous_month
import family_tree.app.shared.generated.resources.calendar_previous_week
import family_tree.app.shared.generated.resources.calendar_today
import family_tree.app.shared.generated.resources.calendar_wedding
import family_tree.app.shared.generated.resources.calendar_week
import family_tree.app.shared.generated.resources.calendar_week_range
import family_tree.app.shared.generated.resources.calendar_weekday_1
import family_tree.app.shared.generated.resources.calendar_weekday_2
import family_tree.app.shared.generated.resources.calendar_weekday_3
import family_tree.app.shared.generated.resources.calendar_weekday_4
import family_tree.app.shared.generated.resources.calendar_weekday_5
import family_tree.app.shared.generated.resources.calendar_weekday_6
import family_tree.app.shared.generated.resources.calendar_weekday_7
import family_tree.app.shared.generated.resources.calendar_weekday_letter_1
import family_tree.app.shared.generated.resources.calendar_weekday_letter_2
import family_tree.app.shared.generated.resources.calendar_weekday_letter_3
import family_tree.app.shared.generated.resources.calendar_weekday_letter_4
import family_tree.app.shared.generated.resources.calendar_weekday_letter_5
import family_tree.app.shared.generated.resources.calendar_weekday_letter_6
import family_tree.app.shared.generated.resources.calendar_weekday_letter_7
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** FT-162: reads today's date where the device is ([platformToday]); tests set their own. */
internal val LocalToday = staticCompositionLocalOf<() -> Long> { ::platformToday }

private const val DAY_MILLIS = 86_400_000L

/** How often today is read again, so the calendar follows local midnight and a changed time zone. */
private const val TODAY_CHECK_MILLIS = 10_000L

/**
 * FT-162: the family calendar, in the tree canvas's place. It works on the whole tree's bundle,
 * whichever view it was opened from ([Anniversaries]). The page scrolls as a whole; from 840 dp
 * the month's list stands beside its grid.
 */
@Composable
internal fun AnniversaryCalendar(
    state: CalendarState,
    graph: TreeGraphDto,
    viewer: Viewer,
    controller: FamilyTreeController,
    onOpen: (String) -> Unit,
) {
    val anniversaries = remember(graph, viewer) { Anniversaries.of(graph, viewer) }
    val people = remember(graph) { graph.people.associateBy { it.id } }
    val readToday = LocalToday.current
    val today by produceState(readToday(), readToday) {
        while (true) {
            value = readToday()
            delay(TODAY_CHECK_MILLIS)
        }
    }
    val firstWeekday = Locale.current.toLanguageTag().let { tag -> remember(tag) { platformFirstWeekday(tag) } }
    val dates = rememberDayNames()
    val day = state.day ?: today
    fun select(chosen: Long) = controller.selectCalendarDay(chosen.takeIf { it != today })
    val entries: @Composable (Long) -> Unit = { shown -> DayEntries(anniversaries.on(shown), shown, people, viewer, onOpen) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        // The selected day stays in sight when a mode is shown, also coming back from a person page: its
        // cell in the grid, otherwise its heading with what follows, never more than the page can show.
        val cell = remember { BringIntoViewRequester() }
        val list = remember { BringIntoViewRequester() }
        val firstEntry = with(LocalDensity.current) { Rect(0f, 0f, 1f, minOf(160.sp.toPx(), maxHeight.toPx())) }
        LaunchedEffect(state.mode) {
            withFrameNanos {}
            if (state.mode == CalendarMode.MONTH) cell.bringIntoView() else list.bringIntoView(firstEntry)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = screenPadding()).padding(bottom = screenPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeChips(state.mode, controller)
            when (state.mode) {
                CalendarMode.MONTH -> {
                    val month = CalendarDays.month(day)
                    // Announced only as the day's heading changes, which names the month too.
                    Period(dates.month(day), Res.string.calendar_previous_month, Res.string.calendar_next_month, announce = false) { step ->
                        select(CalendarDays.plusMonths(day, step))
                    }
                    if (month.all { anniversaries.on(it).isEmpty() }) Text(stringResource(Res.string.calendar_empty_month), color = Palette.muted)
                    // A day chosen on a small screen: its list comes into view under the grid.
                    var chosen by remember { mutableStateOf(0) }
                    LaunchedEffect(chosen) {
                        if (chosen > 0) {
                            withFrameNanos {}
                            list.bringIntoView(firstEntry)
                        }
                    }
                    val grid: @Composable (Modifier) -> Unit = { modifier ->
                        MonthGrid(month, firstWeekday, day, today, anniversaries, dates, cell, modifier) { select(it); chosen++ }
                    }
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            grid(Modifier.weight(1f).widthIn(max = 640.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DayHeading(day, today, dates, anniversaries.on(day).size, announce = true)
                                entries(day)
                            }
                        }
                    } else {
                        grid(Modifier.widthIn(max = 640.dp).fillMaxWidth())
                        Column(Modifier.bringIntoViewRequester(list), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DayHeading(day, today, dates, anniversaries.on(day).size, announce = true)
                            entries(day)
                        }
                    }
                }
                CalendarMode.WEEK -> {
                    val week = CalendarDays.week(day, firstWeekday)
                    val range = stringResource(Res.string.calendar_week_range, shownDate(iso(week.first())).orEmpty(), shownDate(iso(week.last())).orEmpty())
                    Period(range, Res.string.calendar_previous_week, Res.string.calendar_next_week, announce = true) { step -> select(day + 7 * step) }
                    if (week.all { anniversaries.on(it).isEmpty() }) Text(stringResource(Res.string.calendar_empty_week), color = Palette.muted)
                    week.forEach { shown ->
                        Column(if (shown == day) Modifier.bringIntoViewRequester(list) else Modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DayHeading(shown, today, dates, anniversaries.on(shown).size, announce = false)
                            entries(shown)
                        }
                    }
                }
                CalendarMode.TODAY -> {
                    Column(Modifier.bringIntoViewRequester(list), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DayHeading(today, today, dates, anniversaries.on(today).size, announce = true)
                        entries(today)
                    }
                }
            }
        }
    }
}

private fun iso(day: Long): String = IsoDates.dayAt(day).iso

/** The names of months and days in the platform's language, always of the calendar's own day (FT-144). */
@OptIn(ExperimentalMaterial3Api::class)
private class DayNames(private val locale: CalendarLocale) {
    private val formatter = calendarDateFormatter()

    /** "December 2026". */
    fun month(day: Long): String = formatter.formatMonthYear(day * DAY_MILLIS, locale).orEmpty().replaceFirstChar(Char::uppercase)

    /** "Thursday, December 31, 2026". */
    fun day(day: Long): String = formatter.formatDate(day * DAY_MILLIS, locale, forContentDescription = true).orEmpty().replaceFirstChar(Char::uppercase)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberDayNames(): DayNames {
    // Material gives its calendar's locale only through this state.
    val locale = rememberDatePickerState().locale
    return remember(locale) { DayNames(locale) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeChips(mode: CalendarMode, controller: FamilyTreeController) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            CalendarMode.MONTH to Res.string.calendar_month,
            CalendarMode.WEEK to Res.string.calendar_week,
            CalendarMode.TODAY to Res.string.calendar_today,
        ).forEach { (choice, label) ->
            FilterChip(selected = mode == choice, onClick = { controller.showCalendar(choice) }, label = { Text(stringResource(label)) })
        }
    }
}

/** The month or week shown, between the buttons to the one before and after it. */
@Composable
private fun Period(title: String, previous: StringResource, next: StringResource, announce: Boolean, onStep: (Int) -> Unit) {
    Row(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StepButton("‹", stringResource(previous)) { onStep(-1) }
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() }.then(if (announce) Modifier.announced(title) else Modifier),
        )
        StepButton("›", stringResource(next)) { onStep(1) }
    }
}

@Composable
private fun StepButton(sign: String, name: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = name }) {
        Text(sign, fontSize = 18.sp, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun MonthGrid(
    month: List<Long>,
    firstWeekday: Int,
    selected: Long,
    today: Long,
    anniversaries: Anniversaries,
    dates: DayNames,
    selectedCell: BringIntoViewRequester,
    modifier: Modifier,
    onSelect: (Long) -> Unit,
) {
    // The arrow keys go from day to day and week to week within the month, beside Tab.
    val focus = remember(month.size) { List(month.size) { FocusRequester() } }
    fun Modifier.arrows(index: Int) = focusRequester(focus[index]).onKeyEvent { event ->
        val step = when (event.key) {
            Key.DirectionLeft -> -1
            Key.DirectionRight -> 1
            Key.DirectionUp -> -7
            Key.DirectionDown -> 7
            else -> return@onKeyEvent false
        }
        if (event.type == KeyEventType.KeyDown) focus.getOrNull(index + step)?.requestFocus()
        true
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        WeekdayNames(firstWeekday)
        CalendarDays.week(month.first(), firstWeekday).first().let { start -> (start..month.last()).chunked(7) }.forEach { week ->
            Row {
                repeat(7) { column ->
                    val day = week.getOrNull(column)?.takeIf { it >= month.first() }
                    if (day == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        val place = Modifier.weight(1f).then(if (day == selected) Modifier.bringIntoViewRequester(selectedCell) else Modifier)
                        DayCell(day, day == selected, day == today, anniversaries.on(day).size, dates, place.arrows((day - month.first()).toInt())) { onSelect(day) }
                    }
                }
            }
        }
    }
}

/** The weekdays over the grid: short names ("Mon"), or only letters for all seven where one wouldn't fit its column. */
@Composable
private fun WeekdayNames(firstWeekday: Int) {
    val short = listOf(
        Res.string.calendar_weekday_1, Res.string.calendar_weekday_2, Res.string.calendar_weekday_3, Res.string.calendar_weekday_4,
        Res.string.calendar_weekday_5, Res.string.calendar_weekday_6, Res.string.calendar_weekday_7,
    ).map { stringResource(it) }
    val letters = listOf(
        Res.string.calendar_weekday_letter_1, Res.string.calendar_weekday_letter_2, Res.string.calendar_weekday_letter_3, Res.string.calendar_weekday_letter_4,
        Res.string.calendar_weekday_letter_5, Res.string.calendar_weekday_letter_6, Res.string.calendar_weekday_letter_7,
    ).map { stringResource(it) }
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.merge(fontSize = 12.sp, textAlign = TextAlign.Center)
    // Every day says its own weekday to a screen reader.
    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
        // A little less than the column, so that two names never touch.
        val room = with(LocalDensity.current) { (maxWidth / 7 - 4.dp).toPx() }
        val fits = remember(measurer, short, style, room) { short.all { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= room } }
        Row {
            repeat(7) { column ->
                Text(
                    (if (fits) short else letters)[(firstWeekday - 1 + column) % 7],
                    modifier = Modifier.weight(1f),
                    color = Palette.muted,
                    style = style,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun DayCell(day: Long, selected: Boolean, isToday: Boolean, count: Int, dates: DayNames, modifier: Modifier, onSelect: () -> Unit) {
    val description = dayDescription(day, isToday, dates, count)
    val shape = MaterialTheme.shapes.small
    Column(
        modifier.padding(1.dp).heightIn(min = 48.dp).clip(shape)
            .background(if (selected) Palette.accent else Palette.surface)
            .border(if (isToday) 2.dp else 1.dp, if (isToday) Palette.accent else Palette.border, shape)
            .selectable(selected = selected, role = Role.Button, onClick = onSelect)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            IsoDates.dayAt(day).day.toString(),
            color = if (selected) Color.White else Palette.text,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
        // The mark of a day with anniversaries; an empty day keeps its place.
        Box(Modifier.padding(top = 4.dp).size(7.dp).background(if (count == 0) Color.Transparent else if (selected) Color.White else Palette.accent, CircleShape))
    }
}

@Composable
private fun dayName(day: Long, isToday: Boolean, dates: DayNames): String =
    dates.day(day).let { if (isToday) stringResource(Res.string.calendar_day_today, it) else it }

/** "Thursday, December 31, 2026, today, 2 anniversaries". */
@Composable
private fun dayDescription(day: Long, isToday: Boolean, dates: DayNames, count: Int): String =
    dayName(day, isToday, dates) + if (count == 0) "" else ", " + pluralStringResource(Res.plurals.calendar_count, count, count)

@Composable
private fun DayHeading(day: Long, today: Long, dates: DayNames, count: Int, announce: Boolean) {
    val spoken = dayDescription(day, day == today, dates, count)
    Text(
        dayName(day, day == today, dates),
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() }.then(if (announce) Modifier.announced(spoken) else Modifier),
    )
}

/** Everything on one day: the occasion, the original date and a link to each person. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayEntries(entries: List<Anniversary>, day: Long, people: Map<String, PersonDto>, viewer: Viewer, onOpen: (String) -> Unit) {
    if (entries.isEmpty()) {
        Text(stringResource(Res.string.calendar_empty_day), color = Palette.muted, fontSize = 14.sp)
        return
    }
    val shownOnMarchFirst = IsoDates.dayAt(day).month == 3
    entries.forEach { entry ->
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().background(Palette.surface, MaterialTheme.shapes.medium)
                .border(1.dp, Palette.border, MaterialTheme.shapes.medium).padding(12.dp),
        ) {
            Text(
                stringResource(
                    when (entry.occasion) {
                        Occasion.BIRTHDAY -> Res.string.calendar_birthday
                        Occasion.WEDDING -> Res.string.calendar_wedding
                        Occasion.DEATH -> Res.string.calendar_death
                    },
                ),
                color = Palette.muted,
                fontSize = 13.sp,
            )
            FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
                entry.personIds.forEachIndexed { index, id ->
                    if (index > 0) Text("&", color = Palette.muted, modifier = Modifier.padding(horizontal = 4.dp))
                    val person = people[id] ?: return@forEachIndexed
                    TextButton(onClick = { onOpen(id) }, modifier = Modifier.widthIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 4.dp)) { Text(viewer.displayName(person).orEmpty(), fontWeight = FontWeight.SemiBold) }
                }
            }
            Text(stringResource(Res.string.calendar_original_date, shownDate(entry.date.iso).orEmpty()), fontSize = 14.sp)
            if (entry.onLeapDay && shownOnMarchFirst) Text(stringResource(Res.string.calendar_leap_day), color = Palette.accent, fontSize = 14.sp)
        }
    }
}
