package com.moxietech.family_tree.ui

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

internal actual fun platformToday(): Long =
    GregorianCalendar().let { epochDay(it[Calendar.YEAR], it[Calendar.MONTH] + 1, it[Calendar.DAY_OF_MONTH]) }

internal actual fun platformFirstWeekday(languageTag: String): Int =
    weekdayFromSundayFirst(Calendar.getInstance(Locale.forLanguageTag(languageTag)).firstDayOfWeek)
