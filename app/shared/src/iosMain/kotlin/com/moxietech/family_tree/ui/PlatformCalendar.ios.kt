package com.moxietech.family_tree.ui

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.resetSystemTimeZone

/** Gregorian whatever calendar the device shows. A time zone changed since the app started counts. */
internal actual fun platformToday(): Long {
    NSTimeZone.resetSystemTimeZone()
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
    val now = calendar.components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, fromDate = NSDate())
    return epochDay(now.year.toInt(), now.month.toInt(), now.day.toInt())
}

/** The device's own calendar settings (Settings › General › Language & Region), not only its region. */
internal actual fun platformFirstWeekday(languageTag: String): Int = weekdayFromSundayFirst(NSCalendar.currentCalendar.firstWeekday.toInt())
