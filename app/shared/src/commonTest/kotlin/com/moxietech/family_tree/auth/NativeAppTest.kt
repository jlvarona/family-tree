package com.moxietech.family_tree.auth

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-020/FT-021: what the Android and iOS apps share: settings, redirects, picked files, the stored session. */
class NativeAppTest {
    private val redirect = "com.moxietech.familytree:/oauth/callback"

    private fun settings(
        issuer: String = "http://localhost:8081/realms/family-tree",
        apiBaseUrl: String = "http://localhost:8080",
        redirectUri: String = redirect,
    ) = NativeAppConfig(issuer = issuer, clientId = "family-tree-ios", apiBaseUrl = apiBaseUrl, redirectUri = redirectUri)

    @Test
    fun onlyTheRegisteredRedirectIsTakenAsASignInCallback() {
        val config = settings()
        assertTrue(config.isRedirect("$redirect#state=s&code=c"))
        assertTrue(config.isRedirect("$redirect?error=access_denied"))
        assertTrue(config.isRedirect(redirect))
        assertFalse(config.isRedirect("$redirect-evil#code=c"))
        assertFalse(config.isRedirect("com.moxietech.familytree:/other#code=c"))
        assertFalse(config.isRedirect("https://example.com/#code=c"))
    }

    @Test
    fun anAppNeedsAnExplicitApiARedirectAndSafeAddresses() {
        assertTrue(settings().isUsable)
        assertTrue(settings(issuer = "https://id.example.com/realms/f", apiBaseUrl = "https://api.example.com").isUsable)
        assertFalse(settings(apiBaseUrl = "").isUsable)
        assertFalse(settings(redirectUri = " ").isUsable)
        // Plain HTTP only on loopback.
        assertFalse(settings(apiBaseUrl = "http://api.example.com").isUsable)
        assertFalse(settings(issuer = "http://id.example.com/realms/f").isUsable)
    }

    private class Source(
        private val type: String = "image/jpeg",
        private val size: Long = 4,
        private val bytes: ByteArray = byteArrayOf(1, 2, 3, 4),
        private val failOnSize: Boolean = false,
        private val failOnRead: Boolean = false,
    ) : PickedSource {
        var read = false

        override fun contentType() = type

        override fun size(): Long = if (failOnSize) throw IllegalStateException("no access") else size

        override fun read(maxBytes: Long): ByteArray? {
            read = true
            if (failOnRead) throw IllegalStateException("download failed")
            return bytes.takeIf { it.size <= maxBytes }
        }
    }

    private val jpegOnly = listOf("image/jpeg")

    @Test
    fun aReadablePickedImageKeepsItsTypeSizeAndBytes() {
        val picked = readPicked(Source(), jpegOnly, maxBytes = 10)
        assertEquals("image/jpeg", picked.contentType)
        assertEquals(4, picked.size)
        assertContentEquals(byteArrayOf(1, 2, 3, 4), picked.bytes)
        assertFalse(picked.readFailed)
    }

    @Test
    fun aProviderThatFailsGivesAnUnreadableFileInsteadOfThrowing() {
        for ((name, source) in listOf("read" to Source(failOnRead = true), "size" to Source(failOnSize = true))) {
            val picked = readPicked(source, jpegOnly, maxBytes = 10)
            assertTrue(picked.readFailed, name)
            assertNull(picked.bytes, name)
        }
    }

    @Test
    fun anOversizedUnsupportedOrUnsizedPickIsNeverRead() {
        for ((name, source) in listOf(
            "large" to Source(size = 11),
            "png" to Source(type = "image/png"),
            "unknown size" to Source(size = -1),
        )) {
            val picked = readPicked(source, jpegOnly, maxBytes = 10)
            assertNull(picked.bytes, name)
            assertFalse(picked.readFailed, name)
            assertFalse(source.read, name)
        }
    }

    @Test
    fun contentLargerThanReportedIsRefused() {
        val picked = readPicked(Source(size = 4, bytes = ByteArray(11)), jpegOnly, maxBytes = 10)
        assertNull(picked.bytes)
        assertFalse(picked.readFailed)
    }

    private class MemoryValues : SecretValues {
        val values = mutableMapOf<String, String>()

        override fun get(name: String) = values[name]

        override fun put(name: String, value: String) {
            values[name] = value
        }

        override fun remove(name: String) {
            values.remove(name)
        }
    }

    @Test
    fun theStoredSessionRoundTripsAndClears() {
        val values = MemoryValues()
        val store = SecretSessionStore(values)
        assertNull(store.load())
        val session = StoredSession("refresh", "id-token", "user-1", "nonce", refreshExpiresAtEpochSeconds = 1_800_000_000)
        store.save(session)
        assertEquals(session, store.load())
        store.clear()
        assertNull(store.load())
        assertTrue(values.values.isEmpty())
    }

    @Test
    fun aStoredSessionThatDoesNotDecodeReadsAsNone() {
        val values = MemoryValues()
        values.values["session"] = "{not json"
        assertNull(SecretSessionStore(values).load())
    }
}
