package com.moxietech.family_tree.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.text.intl.Locale
import com.moxietech.family_tree.format.IsoDates
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-144: the calendar's labels in a real browser. Material formats them with the browser's own
 * time zone; these hold in every zone, and failed behind UTC (this repository's Windows machine is
 * UTC−7) before the fix: 13 March 1971 opened under "February 1971". The browser's zone can't be
 * set from a test (Chrome on Windows ignores `TZ`), so [inBrowserZone] makes every
 * `toLocaleDateString` that names no zone use the given one, as a browser in that zone would.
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
    fun theShortLabelIsMaterialsAbbreviatedDate() {
        assertEquals("Mar 13, 1971", formatter.formatDate(utc(1971, 3, 13), english))
    }

    @Test
    fun daysTheBrowsersZoneSkippedAreNamedAsThemselves() {
        // Samoa skipped 30 December 2011 and Kiribati's Line Islands 31 December 1994 (date line moves).
        for (zone in listOf("Pacific/Apia", "Pacific/Kiritimati", "America/Phoenix", "Pacific/Pago_Pago", "UTC")) {
            inBrowserZone(zone) {
                assertEquals("Friday, December 30, 2011", formatter.formatDate(utc(2011, 12, 30), english, forContentDescription = true), zone)
                assertEquals("Dec 30, 2011", formatter.formatDate(utc(2011, 12, 30), english), zone)
                assertEquals("Saturday, December 31, 1994", formatter.formatDate(utc(1994, 12, 31), english, forContentDescription = true), zone)
                assertEquals("December 1994", formatter.formatMonthYear(utc(1994, 12, 1), english), zone)
                assertEquals("March 1971", formatter.formatMonthYear(utc(1971, 3, 1), english), zone)
                assertEquals("sábado, 13 de marzo de 1971", formatter.formatDate(utc(1971, 3, 13), spanish, forContentDescription = true), zone)
            }
        }
    }

    @Test
    fun theZoneOverrideTakesEffect() {
        // Guards the test above: Apia went from 29 to 31 December 2011 at 10:00 UTC, so noon UTC on the
        // 30th is already the 31st there, and still the 30th in Phoenix.
        val noonOnThe30th = (utc(2011, 12, 30) + 12 * 3_600_000L).toDouble()
        inBrowserZone("Pacific/Apia") { assertEquals("12/31/2011", defaultZoneDate(noonOnThe30th)) }
        inBrowserZone("America/Phoenix") { assertEquals("12/30/2011", defaultZoneDate(noonOnThe30th)) }
    }

    private fun inBrowserZone(zone: String, block: () -> Unit) {
        overrideDefaultZone(zone)
        try {
            block()
        } finally {
            restoreDefaultZone()
        }
    }
}

/** Makes `Date.prototype.toLocaleDateString` use [zone] when its options name none. */
private fun overrideDefaultZone(zone: String): Unit =
    js("""(function () {
        var original = globalThis.__ftOriginalToLocaleDateString || Date.prototype.toLocaleDateString;
        globalThis.__ftOriginalToLocaleDateString = original;
        Date.prototype.toLocaleDateString = function (locales, options) {
            var o = Object.assign({}, options || {});
            if (!o.timeZone) o.timeZone = zone;
            return original.call(this, locales, o);
        };
    })()""")

private fun restoreDefaultZone(): Unit =
    js("""(function () {
        if (globalThis.__ftOriginalToLocaleDateString) Date.prototype.toLocaleDateString = globalThis.__ftOriginalToLocaleDateString;
    })()""")

/** [millis] as `toLocaleDateString` writes it with no zone named ("12/31/2011"). */
private fun defaultZoneDate(millis: Double): String =
    js("new Date(millis).toLocaleDateString('en-US')")
