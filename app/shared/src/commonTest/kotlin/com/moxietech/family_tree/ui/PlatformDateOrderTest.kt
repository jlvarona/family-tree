package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.DateFormat
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-141 (PR #53 review): Automatic reads the platform's own short date pattern for the full
 * locale: `java.text` on the JVM and Android, `Intl.DateTimeFormat` in the browser.
 */
class PlatformDateOrderTest {

    @Test
    fun thePlatformsPatternForTheFullLocale() {
        assertEquals(DateFormat.MONTH_DAY_YEAR, platformDateOrder("en-US"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, platformDateOrder("en-GB"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, platformDateOrder("es-US"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, platformDateOrder("es-CA"))
        assertEquals(DateFormat.DAY_MONTH_YEAR, platformDateOrder("es-ES"))
        assertEquals(DateFormat.YEAR_MONTH_DAY, platformDateOrder("ja-JP"))
    }
}
