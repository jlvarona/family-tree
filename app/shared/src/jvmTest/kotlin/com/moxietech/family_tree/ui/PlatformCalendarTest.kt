package com.moxietech.family_tree.ui

import java.util.TimeZone
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-162: the device's first day of the week and its own date. */
class PlatformCalendarTest {
    @Test
    fun theWeekStartsWhereTheRegionStartsIt() {
        assertEquals(listOf(7, 7, 1, 1), listOf("en-US", "es-MX", "en-GB", "es-ES").map(::platformFirstWeekday))
    }

    @Test
    fun todayIsTheDevicesOwnDate() {
        val before = TimeZone.getDefault()
        try {
            // 26 hours apart, so these two never share a date.
            fun todayIn(zone: String) = TimeZone.setDefault(TimeZone.getTimeZone(zone)).let { platformToday() }
            val difference = todayIn("Pacific/Kiritimati") - todayIn("Etc/GMT+12")
            assertTrue(difference in 1..2, "$difference")
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertTrue(abs(platformToday() - System.currentTimeMillis() / 86_400_000) <= 1)
        } finally {
            TimeZone.setDefault(before)
        }
    }
}
