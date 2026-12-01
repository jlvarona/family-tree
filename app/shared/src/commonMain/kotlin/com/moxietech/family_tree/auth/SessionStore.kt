package com.moxietech.family_tree.auth

import kotlinx.serialization.Serializable

/**
 * FT-020: where an app keeps its Keycloak session across restarts, so the user stays signed
 * in until the Keycloak session ends (decisions table, "Android client (FT-020)"). Android
 * implements it over a Keystore-encrypted store; the web passes none and keeps tokens in
 * memory only. Implementations throw nothing they can't recover from: a store that fails
 * to load is treated as empty, and a failed save just won't restore after a restart.
 */
interface SessionStore {
    fun load(): StoredSession?

    fun save(session: StoredSession)

    fun clear()
}

/**
 * What survives a restart: the refresh token and the ID-token facts a refresh must keep
 * ([subject], [nonce]) or sign-out needs ([idToken]). [refreshExpiresAtEpochSeconds] is the
 * refresh token's idle expiry in wall-clock time (null when Keycloak set none). Never the
 * access token: a restored session always refreshes first.
 */
@Serializable
data class StoredSession(
    val refreshToken: String,
    val idToken: String,
    val subject: String,
    val nonce: String,
    val refreshExpiresAtEpochSeconds: Long? = null,
)
