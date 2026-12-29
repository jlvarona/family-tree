package com.moxietech.family_tree.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LayoutTest {

    @Test
    fun phoneWidthsAreCompactAndTabletsAndDesktopsAreNot() {
        assertTrue(isCompactWidth(360.dp))
        assertTrue(isCompactWidth(599.dp))
        assertFalse(isCompactWidth(600.dp))
        assertFalse(isCompactWidth(1280.dp))
    }
}
