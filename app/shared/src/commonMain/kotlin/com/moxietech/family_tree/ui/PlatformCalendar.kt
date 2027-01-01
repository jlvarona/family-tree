package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.IsoDates

/** FT-162: today's date in the device's own time zone, as days since 1970-01-01. */
internal expect fun platformToday(): Long

/**
 * FT-162: the day a week starts on in the device's region, 1 (Monday) to 7 (Sunday).
 * [languageTag] (BCP 47, such as `es-MX`) is the platform's current locale.
 */
internal expect fun platformFirstWeekday(languageTag: String): Int

internal fun epochDay(year: Int, month: Int, day: Int): Long = IsoDates.epochDay(year, month, day)!!

/** The platforms that count weekdays from Sunday (1) to Saturday (7). */
internal fun weekdayFromSundayFirst(day: Int): Int = (day + 5).mod(7) + 1
