package com.moxietech.family_tree.auth

import kotlinx.serialization.json.Json

/**
 * FT-020/FT-021: a platform's protected storage for small strings (Android: Keystore-encrypted
 * preferences; iOS: the Keychain). [get] gives null for a missing or unreadable value; [put]
 * throws when the value couldn't be written.
 */
interface SecretValues {
    fun get(name: String): String?

    fun put(name: String, value: String)

    fun remove(name: String)
}

/**
 * The signed-in session kept across restarts (decisions table, "Android client (FT-020)",
 * "iOS client (FT-021)"): the refresh token and ID-token facts as one value in [values].
 * Sign-out and every ended session clear it (`SessionManager`). A value that doesn't decode
 * reads as no session.
 */
class SecretSessionStore(private val values: SecretValues) : SessionStore {
    private val json = Json { ignoreUnknownKeys = true }

    override fun load(): StoredSession? =
        values.get(KEY)?.let { runCatching { json.decodeFromString(StoredSession.serializer(), it) }.getOrNull() }

    override fun save(session: StoredSession) = values.put(KEY, json.encodeToString(StoredSession.serializer(), session))

    override fun clear() = values.remove(KEY)

    private companion object {
        const val KEY = "session"
    }
}
