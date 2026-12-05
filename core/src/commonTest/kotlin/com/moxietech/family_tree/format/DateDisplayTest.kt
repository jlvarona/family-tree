package com.moxietech.family_tree.format

import kotlin.test.Test
import kotlin.test.assertEquals

/** FT-140: stored dates shown in words, never as the stored text. */
class DateDisplayTest {

    private val english = DateLabels(
        months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
        about = "about %1\$s",
        before = "before %1\$s",
        after = "after %1\$s",
        between = "between %1\$s and %2\$s",
        period = "%1\$s–%2\$s",
        periodFrom = "from %1\$s",
        periodTo = "until %1\$s",
        bc = "%1\$s BC",
    )

    private val spanish = english.copy(
        months = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sept", "oct", "nov", "dic"),
        about = "hacia %1\$s",
        between = "entre %1\$s y %2\$s",
        bc = "%1\$s a. C.",
    )

    @Test
    fun everyFormIsShownInWords() {
        mapOf(
            "1901-03-12" to "12 Mar 1901",
            "1901-03" to "Mar 1901",
            "1901" to "1901",
            "1890~" to "about 1890",
            "[..1901-03-12]" to "before 12 Mar 1901",
            "[1890..]" to "after 1890",
            "[1880..1885]" to "between 1880 and 1885",
            "1880/1885" to "1880–1885",
            "1880/.." to "from 1880",
            "../1885" to "until 1885",
            "-0044" to "45 BC",
            "0000" to "1 BC",
        ).forEach { (iso, shown) -> assertEquals(shown, DateDisplay.format(iso, english), iso) }
    }

    @Test
    fun theWordsComeFromTheLabelsGiven() {
        assertEquals("12 ene 1901", DateDisplay.format("1901-01-12", spanish))
        assertEquals("hacia 1890", DateDisplay.format("1890~", spanish))
        assertEquals("entre 1880 y 1885", DateDisplay.format("[1880..1885]", spanish))
        assertEquals("45 a. C.", DateDisplay.format("-0044", spanish))
    }

    @Test
    fun aValueFromBeforeIsoStorageIsReadAndAnUnreadableOneShownAsItIs() {
        // An offline copy or an old audit snapshot may still hold the written form.
        assertEquals("about 1890", DateDisplay.format("abt 1890", english))
        assertEquals("sometime in spring", DateDisplay.format("sometime in spring", english))
    }
    @Test
    fun eachFormatWritesTheDayMonthAndYearInItsOrder() {
        // FT-141: the qualifiers stay words in every format; only the date itself changes.
        mapOf(
            DateFormat.DAY_MONTH_YEAR to listOf("12/03/1901", "03/1901", "1901", "about 03/1901", "between 1880 and 1885", "05/02/45 BC"),
            DateFormat.MONTH_DAY_YEAR to listOf("03/12/1901", "03/1901", "1901", "about 03/1901", "between 1880 and 1885", "02/05/45 BC"),
            DateFormat.YEAR_MONTH_DAY to listOf("1901-03-12", "1901-03", "1901", "about 1901-03", "between 1880 and 1885", "0045-02-05 BC"),
            DateFormat.MONTH_NAME to listOf("12 Mar 1901", "Mar 1901", "1901", "about Mar 1901", "between 1880 and 1885", "5 Feb 45 BC"),
        ).forEach { (format, shown) ->
            val values = listOf("1901-03-12", "1901-03", "1901", "1901-03~", "[1880..1885]", "-0044-02-05")
            assertEquals(shown, values.map { DateDisplay.format(it, english, format) }, format.name)
        }
    }

    @Test
    fun yearsKeepEveryQualifierAndNeverClaimMore() {
        mapOf(
            "1901-03-12" to "1901",
            "1901-03" to "1901",
            "1890-05~" to "about 1890",
            "[..1901]" to "before 1901",
            // "before 1901" would exclude January to March 1901: kept as written.
            "[..1901-03-12]" to "before 12 Mar 1901",
            "[1890-06..]" to "after Jun 1890",
            "[1880-03..1885-05]" to "between 1880 and 1885",
            "[1880-03..1880-05]" to "1880",
            "1880-02/1885-11" to "1880–1885",
            "1880-02/.." to "from 1880",
            "-0044-03-15" to "45 BC",
        ).forEach { (stored, shown) -> assertEquals(shown, DateDisplay.formatYears(stored, english), stored) }
        assertEquals("hacia 1890", DateDisplay.formatYears("1890-05-02~", spanish))
        assertEquals("1901", DateDisplay.formatYears("1901-03-12", english, DateFormat.DAY_MONTH_YEAR))
    }
}
