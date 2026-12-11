package com.moxietech.family_tree.ui

import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api

/**
 * FT-144: the date input calendar's labels (its month heading and each day's name for screen
 * readers), naming the same day and month the calendar shows.
 *
 * The calendar's days and its selection are UTC days, and Material formats each label from that
 * day's UTC midnight. Android, iOS and desktop format it in UTC, so Material's own formatter is
 * used there. On the web, Compose Material3 1.12 formats with `Date.toLocaleDateString` in the
 * browser's own time zone: anywhere behind UTC, UTC midnight on 1 March 1971 is still 28 February,
 * so the heading read "February 1971" over March's days. No local instant can stand in for the day
 * either, as some zones skipped whole days (Pacific/Apia has no 30 December 2011), so the web
 * formats the same labels itself, explicitly in UTC.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal expect fun calendarDateFormatter(): DatePickerFormatter
