package com.moxietech.family_tree.android

import com.moxietech.family_tree.auth.SessionStore
import com.moxietech.family_tree.auth.StoredSession
import kotlinx.serialization.json.Json

/**
 * FT-020: the signed-in session kept across restarts (decisions table, "Android client
 * (FT-020)"): the refresh token and ID-token facts as one encrypted value in [SecureStore].
 * Sign-out and every ended session clear it (`SessionManager`).
 */
internal class AndroidSessionStore(private val secure: SecureStore) : SessionStore {
    private val json = Json { ignoreUnknownKeys = true }

    override fun load(): StoredSession? =
        secure.get(KEY)?.let { runCatching { json.decodeFromString(StoredSession.serializer(), it) }.getOrNull() }

    override fun save(session: StoredSession) = secure.put(KEY, json.encodeToString(StoredSession.serializer(), session))

    override fun clear() = secure.remove(KEY)

    private companion object {
        const val KEY = "session"
    }
}
