package com.moxietech.family_tree.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.text.intl.Locale
import com.moxietech.family_tree.format.IsoDates
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-144: the calendar's labels in a real browser. Material formats them with the browser's own
 * time zone; these hold in every zone, and failed behind UTC (this repository's Windows machine is
 * UTC−7) before the fix: 13 March 1971 opened under "February 1971".
 */
@OptIn(ExperimentalMaterial3Api::class)
class CalendarFormatterWebTest {

    private val formatter = calendarDateFormatter()
    private val english = Locale("en-US")
    private val spanish = Locale("es-ES")

    private fun utc(year: Int, month: Int, day: Int): Long = IsoDates.epochDay(year, month, day)!! * 86_400_000L

    @Test
    fun theReportedDateOpensUnderItsOwnMonth() {
        assertEquals("March 1971", formatter.formatMonthYear(utc(1971, 3, 1), english))
        assertEquals("Saturday, March 13, 1971", formatter.formatDate(utc(1971, 3, 13), english, forContentDescription = true))
    }

    @Test
    fun monthBoundariesLeapDayAndDatesBeforeTheEpoch() {
        assertEquals("January 1971", formatter.formatMonthYear(utc(1971, 1, 1), english))
        assertEquals("December 1970", formatter.formatMonthYear(utc(1970, 12, 1), english))
        assertEquals("Thursday, February 29, 1968", formatter.formatDate(utc(1968, 2, 29), english, forContentDescription = true))
        assertEquals("Wednesday, December 31, 1969", formatter.formatDate(utc(1969, 12, 31), english, forContentDescription = true))
        assertEquals("Tuesday, March 12, 1901", formatter.formatDate(utc(1901, 3, 12), english, forContentDescription = true))
        assertEquals("January 1000", formatter.formatMonthYear(utc(1000, 1, 1), english))
        assertEquals("December 2100", formatter.formatMonthYear(utc(2100, 12, 1), english))
    }

    @Test
    fun spanishLabelsNameTheSameDay() {
        assertEquals("marzo de 1971", formatter.formatMonthYear(utc(1971, 3, 1), spanish))
        assertEquals("sábado, 13 de marzo de 1971", formatter.formatDate(utc(1971, 3, 13), spanish, forContentDescription = true))
    }

    @Test
    fun theInstantIsOnTheSameCalendarDayInTheBrowsersZone() {
        for ((y, m, d) in listOf(Triple(1971, 3, 13), Triple(1971, 3, 1), Triple(1969, 12, 31), Triple(1968, 2, 29), Triple(1000, 1, 1), Triple(2100, 12, 31))) {
            assertEquals("$y-$m-$d", localDay(calendarLabelInstant(utc(y, m, d)).toDouble()), "$y-$m-$d")
        }
    }
}

/** The local calendar day of [millis] as the browser reads it ("1971-3-13"). */
private fun localDay(millis: Double): String =
    js("(function () { var d = new Date(millis); return d.getFullYear() + '-' + (d.getMonth() + 1) + '-' + d.getDate(); })()")
