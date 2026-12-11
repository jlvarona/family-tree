package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.IsoDates

private const val DAY_MILLIS = 86_400_000L

/**
 * FT-144: Material formats the calendar's labels with `Date.toLocaleDateString` in the browser's
 * time zone, so the label for a calendar day is taken at noon of that same day in that zone, which
 * the formatter names as that day whatever the zone's offset (noon is never skipped by a
 * daylight-saving change). The browser's own `Date` computes it, with the same zone rules the
 * formatter applies.
 */
internal actual fun calendarLabelInstant(utcMillis: Long): Long {
    val day = IsoDates.dayAt(utcMillis.floorDiv(DAY_MILLIS))
    return localNoon(day.year, day.month!!, day.day!!).toLong()
}

/** Noon on [year]-[month]-[day] in the browser's zone, in epoch milliseconds (`setFullYear`: years below 100 stay as written). */
private fun localNoon(year: Int, month: Int, day: Int): Double =
    js("(function () { var d = new Date(2000, 0, 1, 12, 0, 0, 0); d.setFullYear(year, month - 1, day); return d.getTime(); })()")
