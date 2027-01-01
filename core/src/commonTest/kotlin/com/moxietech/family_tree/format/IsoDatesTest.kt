package com.moxietech.family_tree.format

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertIs
import kotlin.test.assertNull

/** FT-140: the stored date forms, their validity and their sortable bounds. */
class IsoDatesTest {

    /** FT-162. */
    @Test
    fun aDateAllowsTheExactDaysWithinItsBounds() {
        val day = IsoDate.Point(1901, 3, 12)
        fun allows(text: String) = IsoDates.allows(IsoDates.parse(text)!!, day)
        for (text in listOf("1901-03-12", "1901-03", "1901", "1903~", "[..1901-03-12]", "[1901..]", "[1901-03-10..1901-03-12]")) assertTrue(allows(text), text)
        for (text in listOf("1901-03-11", "1901-04", "1902", "1904~", "[..1900]", "[1901-03-13..]")) assertFalse(allows(text), text)
    }

    private fun bounds(text: String): Pair<LocalDate?, LocalDate?> = IsoDates.parse(text)!!.let { it.earliest to it.latest }

    private fun d(text: String) = LocalDate.parse(text)

    @Test
    fun everySupportedFormRoundTripsAsItsOwnCanonicalText() {
        listOf(
            "1901-03-12", "1901-03", "1901", "0001", "0000", "-0044",
            "1890~", "1901-03~", "1901-03-12~",
            "[..1901-03-12]", "[1890..]", "[1880..1885]", "[1880-05..1881-02]", "[1880-05-01..1881-02-28]",
            "1880/1885", "1880/..", "../1885", "1901-03-12/1901-04", "1901-03/1901", "1901/1901-03",
        ).forEach { text -> assertEquals(text, IsoDates.parse(text)?.iso, text) }
    }

    @Test
    fun boundsFollowThePrecisionAndTheQualifier() {
        assertEquals(d("1901-03-12") to d("1901-03-12"), bounds("1901-03-12"))
        assertEquals(d("1901-02-01") to d("1901-02-28"), bounds("1901-02"))
        assertEquals(d("1904-02-01") to d("1904-02-29"), bounds("1904-02"))
        assertEquals(d("1901-01-01") to d("1901-12-31"), bounds("1901"))
        assertEquals(d("1888-01-01") to d("1892-12-31"), bounds("1890~"), "about widens by two years either side")
        assertEquals(null to d("1901-03-12"), bounds("[..1901-03-12]"))
        assertEquals(d("1890-01-01") to null, bounds("[1890..]"))
        assertEquals(d("1880-01-01") to d("1885-12-31"), bounds("[1880..1885]"))
        assertEquals(d("1880-01-01") to d("1885-12-31"), bounds("1880/1885"))
        assertEquals(d("1880-01-01") to null, bounds("1880/.."))
        assertEquals(null to d("1885-12-31"), bounds("../1885"))
    }

    @Test
    fun aRangeAndAPeriodAreDifferentThings() {
        // GEDCOM's BET … AND (one uncertain date) versus FROM … TO (it lasted): never the same value.
        assertIs<IsoDate.Between>(IsoDates.parse("[1880..1885]"))
        assertIs<IsoDate.Period>(IsoDates.parse("1880/1885"))
    }

    @Test
    fun impossibleOrMalformedDatesAreRefused() {
        listOf(
            "", " 1901", "1901 ", "1901-3-12", "01-03-1901", "12 Mar 1901", "abt 1890", "1901-13", "1901-00",
            "1901-02-29", "1900-02-29", "1901-04-31", "1901-02-30", "1901-03-12T10:00",
            "[1885..1880]", "1885/1880", "../..", "[..]", "[1890~..1895]", "1890~/1895", "1890?", "19010",
            "-4714", "1901-03-1",
            // PR #52 review: a written period end that isn't a possible date is invalid, never an open end.
            "1901-02-29/1902", "1900/1901-02-29", "1901-13/..", "../1902-02-30",
            // EDTF set rule 7: both ends of a set range at the same precision.
            "[1880-05..1881-02-28]", "[1880..1881-02]", "[1901-03..1901]",
        ).forEach { text -> assertNull(IsoDates.parse(text), "\"$text\" is not a valid stored date") }
    }

    @Test
    fun anOverlappingWindowIsInOrderAndOnlyAReversedOneIsRefused() {
        // From March 1901 until some time in 1901: possible, so valid (PR #52 review).
        assertEquals(d("1901-03-01") to d("1901-12-31"), bounds("1901-03/1901"))
        assertEquals(d("1901-01-01") to d("1901-03-31"), bounds("1901/1901-03"))
        assertNull(IsoDates.parse("1902/1901-03"), "wholly reversed")
        assertNull(IsoDates.parse("[1901-04..1901-03]"))
    }

    @Test
    fun aRangeWrittenAtMixedPrecisionBecomesAConformingRangeWithTheSameWindow() {
        fun point(text: String) = IsoDates.parse(text) as IsoDate.Point
        assertEquals("[1901-03..1901-12]", IsoDates.between(point("1901-03"), point("1901"))?.iso)
        assertEquals("[1880-01-01..1885-03-12]", IsoDates.between(point("1880"), point("1885-03-12"))?.iso)
        assertEquals("[1904-02-01..1904-02-29]", IsoDates.between(point("1904-02"), point("1904-02-29"))?.iso, "a leap February ends on the 29th")
        assertEquals("[1880..1885]", IsoDates.between(point("1880"), point("1885"))?.iso, "same precision unchanged")
        assertNull(IsoDates.between(point("1902"), point("1901-03")), "reversed")
        val widened = IsoDates.parse(IsoDates.between(point("1901-03"), point("1901"))!!.iso)!!
        assertEquals(d("1901-03-01") to d("1901-12-31"), widened.earliest to widened.latest)
    }

    @Test
    fun leapDaysFollowTheGregorianRules() {
        assertEquals("2000-02-29", IsoDates.parse("2000-02-29")?.iso)
        assertEquals("1904-02-29", IsoDates.parse("1904-02-29")?.iso)
        assertNull(IsoDates.parse("1900-02-29"), "a century year not divisible by 400")
        assertNull(IsoDates.parse("1903-02-29"))
    }

    @Test
    fun historicalYearsStayWithinTheStorableRange() {
        assertEquals(d("-0044-01-01") to d("-0044-12-31"), bounds("-0044"))
        assertNull(IsoDates.parse("-4713"), "its first day is before 4714-11-24 BC, the storage limit")
        assertEquals("-4712", IsoDates.parse("-4712")?.iso)
    }

    @Test
    fun theDomainValueCarriesTheCanonicalTextAndBounds() {
        val date = IsoDates.toGedcomDate("[1880..1885]")!!
        assertEquals("[1880..1885]", date.value)
        assertEquals(d("1880-01-01"), date.earliest)
        assertEquals(d("1885-12-31"), date.latest)
        assertNull(IsoDates.toGedcomDate("abt 1890"))
    }
}
