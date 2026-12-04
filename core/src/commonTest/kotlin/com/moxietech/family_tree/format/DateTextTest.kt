package com.moxietech.family_tree.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** FT-140: dates written the old way (and in the interim editor) to and from the stored ISO form. */
class DateTextTest {

    @Test
    fun theOldWrittenFormsConvertWithTheSameMeaning() {
        mapOf(
            "12 Mar 1901" to "1901-03-12",
            "12 MARCH 1901" to "1901-03-12",
            "12 ene 1901" to "1901-01-12",
            "Mar 1901" to "1901-03",
            "dic 1901" to "1901-12",
            "1901" to "1901",
            "1901-03-12" to "1901-03-12",
            "abt 1890" to "1890~",
            "about Mar 1890" to "1890-03~",
            "circa 1890" to "1890~",
            "c. 1890" to "1890~",
            "bef 12 Mar 1901" to "[..1901-03-12]",
            "before 1901" to "[..1901]",
            "aft 1890" to "[1890..]",
            "after 1890" to "[1890..]",
            "bet 1880 and 1885" to "[1880..1885]",
            // PR #52 review: ends at mixed precision keep their window as a conforming set range.
            "between Mar 1880 AND 1885" to "[1880-03..1885-12]",
            "bet Mar 1901 and 1901" to "[1901-03..1901-12]",
            "bet 1880 and 12 Mar 1885" to "[1880-01-01..1885-03-12]",
            "from 1880 to 1885" to "1880/1885",
            "from 1880" to "1880/..",
            "to 1885" to "../1885",
            "  1901  " to "1901",
            "44" to "0044",
            "-44" to "-0044",
        ).forEach { (text, iso) -> assertEquals(iso, DateText.toIso(text), text) }
    }

    @Test
    fun aStoredValuePassesThroughUnchanged() {
        listOf("1890~", "[..1901]", "1880/..", "[1880..1885]").forEach { assertEquals(it, DateText.toIso(it)) }
    }

    @Test
    fun whatCantBeReadIsNullNeverAGuess() {
        listOf(
            "", "   ", "sometime", "12/03/1901", "31 Feb 1901", "29 Feb 1900", "bet 1885 and 1880", "bet 1880",
            "from 1885 to 1880", "abt", "1901-02-30", "spring 1901", "Smarch 1901",
            "from 29 Feb 1901 to 1902", "from 1900 to 29 Feb 1901", "from 1901-13", "to 30 Feb 1902", "bet 30 Feb 1901 and 1902",
        ).forEach { assertNull(DateText.toIso(it), "\"$it\" can't be read") }
    }

    @Test
    fun theInterimEntryTextReadsBackToTheSameValue() {
        listOf(
            "1901-03-12", "1901-03", "1901", "-0044", "1890~", "1901-03~",
            "[..1901-03-12]", "[1890..]", "[1880..1885]", "1880/1885", "1880/..", "../1885",
        ).forEach { iso -> assertEquals(iso, DateText.toIso(DateText.entryText(iso)), "$iso via \"${DateText.entryText(iso)}\"") }
        assertEquals("12 Mar 1901", DateText.entryText("1901-03-12"))
        assertEquals("abt 1890", DateText.entryText("1890~"))
        assertEquals("bet 1880 and 1885", DateText.entryText("[1880..1885]"))
        assertEquals("from 1880 to 1885", DateText.entryText("1880/1885"))
    }
}
