package com.moxietech.family_tree.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** FT-162: the browser's first day of the week, and the table for browsers without week data. */
class PlatformCalendarWebTest {
    @Test
    fun theWeekStartsWhereTheRegionStartsIt() {
        val expected = mapOf("en-US" to 7, "es-MX" to 7, "en-GB" to 1, "es-ES" to 1, "ar-EG" to 6)
        for ((tag, first) in expected) {
            assertEquals(first, platformFirstWeekday(tag), tag)
            assertEquals(first, firstWeekdayOf(tag.substringAfter('-')), tag)
        }
        // A language alone: its likely region.
        assertEquals(7, platformFirstWeekday("en"))
        assertEquals(1, platformFirstWeekday("es"))
    }
}
