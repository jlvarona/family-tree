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

    private class Source(
        private val type: String = "image/jpeg",
        private val size: Long = 4,
        private val bytes: ByteArray = byteArrayOf(1, 2, 3, 4),
        private val failOnSize: Boolean = false,
        private val failOnOpen: Boolean = false,
        private val failAfterBytes: Int? = null,
    ) : PickedSource {
        var opened = false

        override fun contentType() = type

        override fun size(): Long = if (failOnSize) throw SecurityException("no access") else size

        override fun open(): java.io.InputStream {
            if (failOnOpen) throw java.io.FileNotFoundException("gone")
            opened = true
            val limit = failAfterBytes ?: return ByteArrayInputStream(bytes)
            return object : java.io.InputStream() {
                private var read = 0

                override fun read(): Int {
                    if (read >= limit) throw java.io.IOException("download failed")
                    return bytes[read++].toInt() and 0xFF
                }
            }
        }
    }

    private val jpegOnly = listOf("image/jpeg")

    @Test
    fun aReadablePickedImageKeepsItsTypeSizeAndBytes() {
        val picked = readPicked(Source(), jpegOnly, maxBytes = 10)
        assertContentEquals(byteArrayOf(1, 2, 3, 4), picked.bytes)
        assertFalse(picked.readFailed)
    }

    @Test
    fun aProviderThatFailsGivesAnUnreadableFileInsteadOfThrowing() {
        for ((name, source) in listOf(
            "open" to Source(failOnOpen = true),
            "read" to Source(failAfterBytes = 2),
            "size" to Source(failOnSize = true),
        )) {
            val picked = readPicked(source, jpegOnly, maxBytes = 10)
            assertTrue(picked.readFailed, name)
            assertNull(picked.bytes, name)
        }
    }

    @Test
    fun anOversizedOrUnsupportedPickIsNeverOpened() {
        val large = Source(size = 11)
        assertNull(readPicked(large, jpegOnly, maxBytes = 10).bytes)
        assertFalse(large.opened)
        val png = Source(type = "image/png")
        assertNull(readPicked(png, jpegOnly, maxBytes = 10).bytes)
        assertFalse(png.opened)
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
