package com.moxietech.family_tree.format

import com.moxietech.family_tree.format.DateEntry.Problem
import com.moxietech.family_tree.format.DateEntry.Result
import kotlin.test.Test
import kotlin.test.assertEquals

/** FT-131: dates typed in a person's format and language, read into ISO without changing their meaning. */
class DateEntryTest {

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
        periodWords = "from %1\$s to %2\$s",
    )

    private val spanish = DateLabels(
        months = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sept", "oct", "nov", "dic"),
        about = "hacia %1\$s",
        before = "antes de %1\$s",
        after = "después de %1\$s",
        between = "entre %1\$s y %2\$s",
        period = "%1\$s–%2\$s",
        periodFrom = "desde %1\$s",
        periodTo = "hasta %1\$s",
        bc = "%1\$s a. C.",
        periodWords = "de %1\$s a %2\$s",
    )

    private fun read(text: String, format: DateFormat, labels: DateLabels = english) = DateEntry.read(text, labels, format)

    private fun iso(text: String, format: DateFormat, labels: DateLabels = english) = (read(text, format, labels) as? Result.Valid)?.iso

    @Test
    fun numericDatesFollowTheFormatsOrder() {
        assertEquals("1901-03-12", iso("12/03/1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1901-03-12", iso("12.3.1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1901-03-12", iso("03/12/1901", DateFormat.MONTH_DAY_YEAR))
        assertEquals("1901-03-12", iso("3-12-1901", DateFormat.MONTH_DAY_YEAR))
        assertEquals("1901-03-12", iso("1901/3/12", DateFormat.YEAR_MONTH_DAY))
        assertEquals("1901-03", iso("03/1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1901-03", iso("3/1901", DateFormat.MONTH_DAY_YEAR))
        assertEquals("1901", iso("1901", DateFormat.MONTH_NAME))
        // The same digits mean different days in different formats; nothing is swapped silently.
        assertEquals("1901-12-03", iso("03/12/1901", DateFormat.DAY_MONTH_YEAR))
    }

    @Test
    fun aYearFirstFourDigitDateIsReadInEveryFormat() {
        DateFormat.entries.forEach { assertEquals("1901-03-12", iso("1901-03-12", it), it.name) }
        assertEquals("1901-03-12", iso("1901/03/12", DateFormat.DAY_MONTH_YEAR))
    }

    @Test
    fun monthNamesInEitherLanguage() {
        assertEquals("1901-03-12", iso("12 Mar 1901", DateFormat.MONTH_NAME))
        assertEquals("1901-03-12", iso("12 March 1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1901-03-12", iso("March 12, 1901", DateFormat.MONTH_NAME))
        assertEquals("1901-01-12", iso("12 ene 1901", DateFormat.MONTH_NAME, spanish))
        assertEquals("1901-09", iso("sept 1901", DateFormat.MONTH_NAME, spanish))
        assertEquals("1901-01-12", iso("12 enero 1901", DateFormat.DAY_MONTH_YEAR, spanish))
    }

    @Test
    fun uncertaintyIsTypedWithTheWordsItIsShownWith() {
        assertEquals("1890~", iso("about 1890", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1890~", iso("About  1890", DateFormat.DAY_MONTH_YEAR), "any case and spacing")
        assertEquals("1890~", iso("hacia 1890", DateFormat.DAY_MONTH_YEAR, spanish))
        assertEquals("[..1901-03-12]", iso("before 12/03/1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals("[..1901-03-12]", iso("antes de 12/03/1901", DateFormat.DAY_MONTH_YEAR, spanish))
        assertEquals("[1890..]", iso("después de 1890", DateFormat.DAY_MONTH_YEAR, spanish))
        assertEquals("[1880..1885]", iso("between 1880 and 1885", DateFormat.MONTH_DAY_YEAR))
        assertEquals("[1880..1885]", iso("entre 1880 y 1885", DateFormat.DAY_MONTH_YEAR, spanish))
        assertEquals("[1901-03..1901-12]", iso("between 03/1901 and 1901", DateFormat.DAY_MONTH_YEAR), "a conforming range with the same window")
        assertEquals("1880/1885", iso("1880–1885", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1880/1885", iso("1880 - 1885", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1880/1885", iso("from 1880 to 1885", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1880/1885", iso("de 1880 a 1885", DateFormat.DAY_MONTH_YEAR, spanish))
        assertEquals("1880/..", iso("desde 1880", DateFormat.DAY_MONTH_YEAR, spanish))
        assertEquals("../1885", iso("until 1885", DateFormat.DAY_MONTH_YEAR))
        assertEquals("-0044", iso("45 BC", DateFormat.DAY_MONTH_YEAR))
        assertEquals("-0044-02-05", iso("05/02/45 a. C.", DateFormat.DAY_MONTH_YEAR, spanish))
        // FT-140's written forms are still read.
        assertEquals("1890~", iso("abt 1890", DateFormat.MONTH_DAY_YEAR))
        assertEquals("[1880..1885]", iso("bet 1880 and 1885", DateFormat.MONTH_DAY_YEAR, spanish))
    }

    @Test
    fun aDayThatDoesntExistIsNeverAGuess() {
        assertEquals(Result.Invalid(Problem.IMPOSSIBLE), read("13/03/1901", DateFormat.MONTH_DAY_YEAR), "month 13, not 13 March")
        assertEquals(Result.Invalid(Problem.IMPOSSIBLE), read("31/02/1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.IMPOSSIBLE), read("29/02/1900", DateFormat.DAY_MONTH_YEAR))
        assertEquals("1904-02-29", iso("29/02/1904", DateFormat.DAY_MONTH_YEAR), "a leap day")
        assertEquals(Result.Invalid(Problem.IMPOSSIBLE), read("about 31/04/1901", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.REVERSED), read("between 1885 and 1880", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.REVERSED), read("1885–1880", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.UNREADABLE), read("sometime in spring", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.UNREADABLE), read("12/03/1901/4", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Empty, read("   ", DateFormat.DAY_MONTH_YEAR))
    }

    @Test
    fun whatIsWrittenIntoTheFieldReadsBackToTheSameValue() {
        val values = listOf(
            "1901-03-12", "1901-03", "1901", "1890~", "1901-03~", "[..1901-03-12]", "[1890..]",
            "[1880..1885]", "[1901-03..1901-12]", "1880/1885", "1880/..", "../1885", "-0044", "-0044-02-05",
        )
        for (labels in listOf(english, spanish)) {
            for (format in DateFormat.entries.filter { it != DateFormat.AUTO }) {
                for (value in values) {
                    val text = DateEntry.text(value, labels, format)
                    assertEquals(value, iso(text, format, labels), "$value as \"$text\" in ${format.name}")
                }
            }
        }
    }
    // --- PR #54 review ---------------------------------------------------------------------

    @Test
    fun aSignedYearKeepsItsSignOrIsRefused() {
        assertEquals("-0044-02-05", iso("-0044/2/5", DateFormat.YEAR_MONTH_DAY))
        assertEquals("-0044-02-05", iso("-44-2-5", DateFormat.DAY_MONTH_YEAR), "a signed year is written first, in any format")
        assertEquals("-0044-02", iso("-0044/2", DateFormat.MONTH_DAY_YEAR), "an incomplete edit")
        assertEquals("-0044", iso("-44", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.UNREADABLE), read("--44", DateFormat.DAY_MONTH_YEAR))
        assertEquals(Result.Invalid(Problem.UNREADABLE), read("-44 BC", DateFormat.DAY_MONTH_YEAR), "a sign and an era together")
        // Never the positive year instead.
        listOf("-0044/2/5", "-44-2-5", "-0044/2").forEach { text ->
            DateFormat.entries.filter { it != DateFormat.AUTO }.forEach { format ->
                val read = iso(text, format)
                assertEquals(true, read == null || read.startsWith("-"), "$text in ${format.name} read as $read")
            }
        }
    }

    @Test
    fun aBcLeapDayIsCheckedInItsIsoYear() {
        // 45 BC is ISO year -44, a leap year; AD 45 isn't.
        assertEquals("-0044-02-29", iso("29/02/45 BC", DateFormat.DAY_MONTH_YEAR))
        assertEquals("-0044-02-29", iso("29 feb 45 a. C.", DateFormat.MONTH_NAME, spanish))
        assertEquals(Result.Invalid(Problem.IMPOSSIBLE), read("29/02/46 BC", DateFormat.DAY_MONTH_YEAR), "46 BC (ISO -45) isn't a leap year")
        assertEquals(Result.Invalid(Problem.UNREADABLE), read("0 BC", DateFormat.DAY_MONTH_YEAR), "there is no year 0 BC")
        for (labels in listOf(english, spanish)) {
            for (format in DateFormat.entries.filter { it != DateFormat.AUTO }) {
                val text = DateEntry.text("-0044-02-29", labels, format)
                assertEquals("-0044-02-29", iso(text, format, labels), "\"$text\" in ${format.name}")
            }
        }
    }

    /** FT-144: the reported date, typed as month/day/year, read and written back as March 13, and through the calendar's day numbers unchanged. */
    @Test
    fun theReportedMonthDayYearDateIsMarchThirteenthBothWays() {
        assertEquals("1971-03-13", iso("03/13/1971", DateFormat.MONTH_DAY_YEAR))
        assertEquals("03/13/1971", DateEntry.text("1971-03-13", english, DateFormat.MONTH_DAY_YEAR))
        assertEquals(Result.Invalid(Problem.IMPOSSIBLE), read("03/13/1971", DateFormat.DAY_MONTH_YEAR), "never swapped into 3 December")
        for ((y, m, d) in listOf(Triple(1971, 3, 13), Triple(1971, 1, 1), Triple(1970, 12, 31), Triple(1969, 12, 31), Triple(1968, 2, 29), Triple(1000, 1, 1), Triple(2100, 12, 31))) {
            val day = IsoDates.epochDay(y, m, d)!!
            assertEquals(IsoDate.Point(y, m, d), IsoDates.dayAt(day), "$y-$m-$d")
        }
        assertEquals(-1L, IsoDates.epochDay(1969, 12, 31))
        assertEquals(436L, IsoDates.epochDay(1971, 3, 13))
    }
}
