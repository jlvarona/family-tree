package com.moxietech.family_tree.android

import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-020: the Android glue's pure parts, on the JVM host. */
class AndroidGlueTest {
    private val redirect = "com.moxietech.familytree:/oauth/callback"

    @Test
    fun onlyTheRegisteredRedirectIsTakenAsASignInCallback() {
        assertTrue(isRedirect("$redirect#state=s&code=c", redirect))
        assertTrue(isRedirect("$redirect?error=access_denied", redirect))
        assertTrue(isRedirect(redirect, redirect))
        assertFalse(isRedirect("$redirect-evil#code=c", redirect))
        assertFalse(isRedirect("com.moxietech.familytree:/other#code=c", redirect))
        assertFalse(isRedirect("https://example.com/#code=c", redirect))
    }

    @Test
    fun aPickedImageIsReadOnlyUpToTheCap() {
        val bytes = ByteArray(10) { it.toByte() }
        assertContentEquals(bytes, ByteArrayInputStream(bytes).readAtMost(10))
        assertContentEquals(bytes, ByteArrayInputStream(bytes).readAtMost(20))
        // More content than reported: refused rather than read without limit.
        assertNull(ByteArrayInputStream(bytes).readAtMost(9))
    }
}
