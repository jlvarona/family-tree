package com.moxietech.family_tree.ui

import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api

/**
 * FT-144: the web's calendar labels, written as Material's web formatter writes them
 * (`Date.toLocaleDateString` with the options its default skeletons ask for: "yMMMM", "yMMMd",
 * "yMMMMEEEEd") but with `timeZone: 'UTC'`, the zone the calendar's days are in. The browser's own
 * zone never takes part, so every day is named as itself, also one that zone skipped.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal actual fun calendarDateFormatter(): DatePickerFormatter = UtcCalendarFormatter

@OptIn(ExperimentalMaterial3Api::class)
private object UtcCalendarFormatter : DatePickerFormatter {
    override fun formatMonthYear(monthMillis: Long?, locale: CalendarLocale): String? =
        monthMillis?.let { utcMonthYear(it.toDouble(), locale.toLanguageTag()) }

    override fun formatDate(dateMillis: Long?, locale: CalendarLocale, forContentDescription: Boolean): String? =
        dateMillis?.let {
            if (forContentDescription) utcLongDate(it.toDouble(), locale.toLanguageTag())
            else utcShortDate(it.toDouble(), locale.toLanguageTag())
        }
}

/** "yMMMM": "March 1971". */
private fun utcMonthYear(millis: Double, tag: String): String =
    js("new Date(millis).toLocaleDateString(tag, { timeZone: 'UTC', year: 'numeric', month: 'long' })")

/** "yMMMd": "Mar 13, 1971". */
private fun utcShortDate(millis: Double, tag: String): String =
    js("new Date(millis).toLocaleDateString(tag, { timeZone: 'UTC', year: 'numeric', month: 'short', day: 'numeric' })")

/** "yMMMMEEEEd": "Saturday, March 13, 1971". */
private fun utcLongDate(millis: Double, tag: String): String =
    js("new Date(millis).toLocaleDateString(tag, { timeZone: 'UTC', year: 'numeric', month: 'long', weekday: 'long', day: 'numeric' })")
