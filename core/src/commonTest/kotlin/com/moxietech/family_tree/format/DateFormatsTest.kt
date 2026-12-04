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
        // PR #53 review: language and region together, as CLDR's es-US d/M/y.
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "es", "US"), "Spanish in the US is day/month/year")
        assertEquals(DateFormat.MONTH_DAY_YEAR, DateFormats.effective(DateFormat.AUTO, "fil", "PH"))
        assertEquals(DateFormat.MONTH_DAY_YEAR, DateFormats.effective(DateFormat.AUTO, "EN", "us"), "any case")
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.effective(DateFormat.AUTO, "en", "CA"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.effective(DateFormat.AUTO, "fr", "CA"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.effective(DateFormat.AUTO, "zh", "US"), "a year-first language keeps its order")
        // PR #53 review: no region forces its order on every language (CLDR es is day-first).
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "es", "CA"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "es", "JP"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "en", "LT"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.effective(DateFormat.AUTO, "sv", "SE"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.effective(DateFormat.AUTO, "sv", "FI"), "Swedish is year-first anywhere")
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
    fun thePlatformsOwnOrderDecidesWhenKnown() {
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.effective(DateFormat.AUTO, "en", "US", platformOrder = DateFormat.DAY_MONTH_YEAR))
        assertEquals(DateFormat.MONTH_NAME, DateFormats.effective(DateFormat.MONTH_NAME, "en", "US", platformOrder = DateFormat.YEAR_MONTH_DAY), "a chosen format still wins")
    }

    @Test
    fun aPlatformPatternGivesItsOrder() {
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.orderOfPattern("d/M/yy"))
        assertEquals(DateFormat.MONTH_DAY_YEAR, DateFormats.orderOfPattern("M/d/yy"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.orderOfPattern("y-MM-dd"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, DateFormats.orderOfPattern("y. MM. dd."))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.orderOfPattern("dd.MM.yyyy"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, DateFormats.orderOfPattern("d 'de' MMMM 'de' y"), "quoted text is skipped")
        assertEquals(DateFormat.MONTH_DAY_YEAR, DateFormats.orderOfPattern("mdy"), "formatted parts")
        assertNull(DateFormats.orderOfPattern("MMM y"))
        assertNull(DateFormats.orderOfPattern(""))
    }

    @Test
    fun namesAreReadStrictly() {
        assertEquals(DateFormat.MONTH_NAME, DateFormats.of("MONTH_NAME"))
        assertNull(DateFormats.of("month_name"))
        assertNull(DateFormats.of("DMY"))
        assertNull(DateFormats.of(null))
    }
}
