package com.moxietech.family_tree.ui

import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api

/**
 * FT-144: the date input calendar's labels (its month heading and each day's name for screen
 * readers), naming the same day and month the calendar shows.
 *
 * The calendar's days and its selection are UTC days, and Material formats each label from that
 * day's UTC midnight. On the web, Compose Material3 1.12 formats with `Date.toLocaleDateString`
 * in the browser's own time zone, so anywhere behind UTC, UTC midnight on 1 March 1971 is still
 * 28 February: the heading read "February 1971" over March's days, and every day's name was the
 * day before. [calendarLabelInstant] hands Material an instant on the same calendar day in the
 * zone it formats in (the identity where it formats in UTC already), so the words always match
 * the grid.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal fun calendarDateFormatter(): DatePickerFormatter = SameDayFormatter(DatePickerDefaults.dateFormatter())

@OptIn(ExperimentalMaterial3Api::class)
private class SameDayFormatter(private val base: DatePickerFormatter) : DatePickerFormatter {
    override fun formatMonthYear(monthMillis: Long?, locale: CalendarLocale): String? =
        base.formatMonthYear(monthMillis?.let(::calendarLabelInstant), locale)

    override fun formatDate(dateMillis: Long?, locale: CalendarLocale, forContentDescription: Boolean): String? =
        base.formatDate(dateMillis?.let(::calendarLabelInstant), locale, forContentDescription)
}

/**
 * The instant to format for the calendar day that starts at UTC [utcMillis], in the time zone this
 * platform's Material formatter writes in: the same instant where that is UTC (Android, iOS,
 * desktop), noon of that day in the browser's zone on the web.
 */
internal expect fun calendarLabelInstant(utcMillis: Long): Long
