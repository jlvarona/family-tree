package com.moxietech.family_tree.validation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValidationTest {

    /** A date written the pre-FT-140 way, through the converter into its stored ISO form and bounds. */
    private fun dateOf(text: String) = com.moxietech.family_tree.format.DateText.toIso(text)?.let { com.moxietech.family_tree.format.IsoDates.toGedcomDate(it) }


    @Test
    fun `blank person name is invalid`() {
        assertTrue(Validation.validatePersonName("  ").isNotEmpty())
        assertEquals(emptyList(), Validation.validatePersonName("Juan"))
    }

    @Test
    fun `blank tree name is invalid`() {
        assertTrue(Validation.validateTreeName("").isNotEmpty())
        assertEquals(emptyList(), Validation.validateTreeName("Pérez family"))
    }

    @Test
    fun `email format is checked`() {
        assertTrue(Validation.validateEmail("not-an-email").isNotEmpty())
        assertEquals(emptyList(), Validation.validateEmail("dev@example.com"))
    }

    @Test
    fun `start date after end date is invalid`() {
        val start = dateOf("1900")
        val end = dateOf("1890")
        assertTrue(Validation.validateDateOrder(start, end).isNotEmpty())
        assertEquals(emptyList(), Validation.validateDateOrder(end, start))
    }

    @Test
    fun `two dates in the same year are allowed in either order`() {
        val a = dateOf("1900")
        val b = dateOf("Mar 1900")
        assertEquals(emptyList(), Validation.validateDateOrder(a, a))
        assertEquals(emptyList(), Validation.validateDateOrder(a, b))
        assertEquals(emptyList(), Validation.validateDateOrder(b, a))
    }

    @Test
    fun `overlapping uncertain bounds are allowed`() {
        val start = dateOf("abt 1890")
        val end = dateOf("1889")
        assertEquals(emptyList(), Validation.validateDateOrder(start, end))
        val between = dateOf("bet 1880 and 1885")
        assertEquals(emptyList(), Validation.validateDateOrder(between, dateOf("1881")))
    }

    @Test
    fun `clearly reversed bounds are rejected`() {
        val start = dateOf("12 Mar 1901")
        val end = dateOf("11 Mar 1901")
        assertTrue(Validation.validateDateOrder(start, end).isNotEmpty())
        assertTrue(
            Validation.validateDateOrder(dateOf("abt 1900"), dateOf("1897")).isNotEmpty(),
        )
    }

    @Test
    fun `open ended and unparsed dates are allowed`() {
        // "bef" has no earliest start; "aft" has no latest end: neither can prove a reversal.
        val startBefore = dateOf("bef 1950")
        val endAfter = dateOf("aft 1900")
        assertEquals(emptyList(), Validation.validateDateOrder(startBefore, dateOf("1900")))
        assertEquals(emptyList(), Validation.validateDateOrder(dateOf("1950"), endAfter))
        assertEquals(emptyList(), Validation.validateDateOrder(dateOf("bet 1885 and 1880"), dateOf("1700")))
        assertEquals(emptyList(), Validation.validateDateOrder(null, dateOf("1700")))
        // Known bounds on both sides still apply: after 1950 cannot precede before 1900.
        assertTrue(Validation.validateDateOrder(dateOf("aft 1950"), dateOf("bef 1900")).isNotEmpty())
    }

    @Test
    fun `confidence must be 0 to 3`() {
        assertTrue(Validation.validateConfidence(4).isNotEmpty())
        assertTrue(Validation.validateConfidence(-1).isNotEmpty())
        assertEquals(emptyList(), Validation.validateConfidence(2))
    }
}
