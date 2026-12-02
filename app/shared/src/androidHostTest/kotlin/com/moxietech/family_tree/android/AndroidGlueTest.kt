package com.moxietech.family_tree.android

import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull

/**
 * FT-020: the Android glue's pure parts, on the JVM host. Redirect matching, the picked-file
 * rules and the persisted session are common (`NativeAppTest`).
 */
class AndroidGlueTest {
    @Test
    fun aPickedImageIsReadOnlyUpToTheCap() {
        val bytes = ByteArray(10) { it.toByte() }
        assertContentEquals(bytes, ByteArrayInputStream(bytes).readAtMost(10))
        assertContentEquals(bytes, ByteArrayInputStream(bytes).readAtMost(20))
        // More content than reported: refused rather than read without limit.
        assertNull(ByteArrayInputStream(bytes).readAtMost(9))
    }
}
