package com.moxietech.family_tree.api

import kotlinx.serialization.Serializable

@Serializable
data class TreeDto(
    val id: String,
    val name: String,
    val ownerAccountId: String,
    val version: Long,
)

@Serializable
data class CreateTreeRequest(
    val name: String,
)

@Serializable
data class AccountDto(
    val id: String,
    val email: String,
    val displayName: String,
    val locale: String,
    /**
     * FT-141: the account's date format (`DateFormat` name; `AUTO` follows the platform's
     * locale). Defaults for an answer from before FT-141 (an offline copy).
     */
    val dateFormat: String = "AUTO",
    /** FT-161: whether [email] is verified, as the caller's sign-in says; null in an answer from before it. */
    val emailVerified: Boolean? = null,
)

/** FT-141: `PUT /api/v1/me/date-format`: the caller's own date format (`DateFormat` name). */
@Serializable
data class UpdateDateFormatRequest(val dateFormat: String)
