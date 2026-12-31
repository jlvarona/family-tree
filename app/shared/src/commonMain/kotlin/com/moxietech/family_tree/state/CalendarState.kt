package com.moxietech.family_tree.state

import com.moxietech.family_tree.format.IsoDates

enum class CalendarMode { MONTH, WEEK, TODAY }

/**
 * FT-162: the family calendar of one tree. [day] is the selected day (days since 1970-01-01);
 * null is today, so it moves on at local midnight. Dropped with its [TreeScreen].
 */
data class CalendarState(val mode: CalendarMode = CalendarMode.MONTH, val day: Long? = null)

/** FT-162: the calendar's days, all as days since 1970-01-01: no time zone takes part. Weekdays are 1 (Monday) to 7. */
object CalendarDays {
    fun weekday(day: Long): Int = (day + 3).mod(7L).toInt() + 1

    /** The seven days of [day]'s week, which starts on [firstWeekday]. */
    fun week(day: Long, firstWeekday: Int): List<Long> {
        val start = day - (weekday(day) - firstWeekday).mod(7)
        return List(7) { start + it }
    }

    /** Every day of [day]'s month. */
    fun month(day: Long): List<Long> {
        val date = IsoDates.dayAt(day)
        val month = date.month!!
        return (first(date.year, month)..<first(date.year, month + 1)).toList()
    }

    /** [day] in the month [months] later (or earlier): the same day of the month, or that month's last. */
    fun plusMonths(day: Long, months: Int): Long {
        val date = IsoDates.dayAt(day)
        return month(first(date.year, date.month!! + months)).let { it[minOf(date.day!!, it.size) - 1] }
    }

    /** The first of [month], which may run over into the years around [year]. */
    private fun first(year: Int, month: Int): Long = IsoDates.epochDay(year + (month - 1).floorDiv(12), (month - 1).mod(12) + 1, 1)!!
}
