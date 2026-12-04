package com.moxietech.family_tree.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** FT-141: the format a person's dates are written in, from their preference and their locale. */
class DateFormatsTest {

    @Test
    fun automaticFollowsTheLocalesRegion() {
        assertEquals(DateFormat.MONTH_DAY_YEAR, DateFormats.effective(DateFormat.AUTO, "en", "US"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "en", "GB"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "es", "MX"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "es", "ES"))
        assertEquals(DateFormat.MONTH_DAY_YEAR, DateFormats.effective(DateFormat.AUTO, "es", "US"), "the region decides, not the language")
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.effective(DateFormat.AUTO, "en", "jp"), "any case")
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "en", "ZZ"), "an unknown region: the most common order")
    }

    @Test
    fun withNoRegionSpanishIsDayFirstAndAnythingElseNamesTheMonth() {
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "es", null))
        assertEquals(DateFormat.MONTH_NAME, DateFormats.effective(DateFormat.AUTO, "en", ""))
        assertEquals(DateFormat.MONTH_NAME, DateFormats.effective(DateFormat.AUTO, "fr", null))
    }

    @Test
    fun aChosenFormatWinsOverTheLocale() {
        DateFormat.entries.filter { it != DateFormat.AUTO }.forEach { chosen ->
            assertEquals(chosen, DateFormats.effective(chosen, "en", "US"))
            assertEquals(chosen, DateFormats.effective(chosen, "es", null))
        }
    }

    @Test
    fun namesAreReadStrictly() {
        assertEquals(DateFormat.MONTH_NAME, DateFormats.of("MONTH_NAME"))
        assertNull(DateFormats.of("month_name"))
        assertNull(DateFormats.of("DMY"))
        assertNull(DateFormats.of(null))
    }
}
