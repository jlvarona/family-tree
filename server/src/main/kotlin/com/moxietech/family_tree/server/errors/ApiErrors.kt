package com.moxietech.family_tree.server.errors

import com.moxietech.family_tree.api.ApiErrorCodes

/** FT-113: [code] is an `ApiErrorCodes` value the client can act on, or null. */
class ValidationException(val errors: List<String>, val code: String? = null) : RuntimeException(errors.joinToString("; "))

class NotFoundException(message: String) : RuntimeException(message)

/** The caller is authenticated but has no grant covering the requested tree/branch. */
class ForbiddenException(message: String, val code: String? = null) : RuntimeException(message)

/** The request conflicts with existing state, such as a link that already exists (FT-070). */
class ConflictException(message: String, val code: String? = null) : RuntimeException(message)

/**
 * FT-001: an update named a version that is no longer the stored one, because
 * someone else changed the record first (or the caller sent a version it never
 * read). Thrown inside the update's transaction, so the record and the audit log
 * are left untouched; maps to 409.
 */
fun staleVersion(entity: String, id: String): ConflictException =
    ConflictException("$entity $id has been changed since you read it; reload it and try again")

/**
 * FT-001: a delete named a record that another record in the same tree still
 * references (a foreign key or a citation). Nothing is written; maps to 409.
 * The message doesn't say what refers to it. FT-120: it carries
 * [ApiErrorCodes.RECORD_REFERENCED], so a client can tell it from a stale version.
 */
fun referenced(entity: String, id: String): ConflictException =
    ConflictException(
        "$entity $id is still referenced by other records; remove those references first",
        code = ApiErrorCodes.RECORD_REFERENCED,
    )

/**
 * FT-001 delete contract: `?version=N` is required, given once, and N is a
 * positive decimal integer without sign or leading zeros that fits a 64-bit
 * signed long (1..9223372036854775807). Anything else is a 400 with this message.
 */
const val VERSION_PARAM_MESSAGE = "version query parameter must be a single positive integer"

private val POSITIVE_INTEGER = Regex("[1-9][0-9]{0,18}")

fun parseVersionParam(values: List<String>?): Long =
    values?.singleOrNull()?.takeIf { POSITIVE_INTEGER.matches(it) }?.toLongOrNull()
        ?: throw ValidationException(listOf(VERSION_PARAM_MESSAGE))

/**
 * FT-015 side view: `?depth=N` is optional (absent = unlimited); when given it is given
 * once and N is a positive decimal integer without sign or leading zeros that fits a
 * 32-bit signed int (1..2147483647). Anything else is a 400 with this message.
 */
const val DEPTH_PARAM_MESSAGE = "depth query parameter must be a single positive integer"

/** FT-015 side view: `?partners=` is optional (absent = false); when given, once and exactly `true` or `false`. */
const val PARTNERS_PARAM_MESSAGE = "partners query parameter must be a single value, true or false"

private val POSITIVE_INT = Regex("[1-9][0-9]{0,9}")

fun parseDepthParam(values: List<String>?): Int? {
    if (values == null) return null
    return values.singleOrNull()?.takeIf { POSITIVE_INT.matches(it) }?.toIntOrNull()
        ?: throw ValidationException(listOf(DEPTH_PARAM_MESSAGE))
}

fun parsePartnersParam(values: List<String>?): Boolean = when (values?.singleOrNull()) {
    null -> if (values == null) false else throw ValidationException(listOf(PARTNERS_PARAM_MESSAGE))
    "true" -> true
    "false" -> false
    else -> throw ValidationException(listOf(PARTNERS_PARAM_MESSAGE))
}

fun List<String>.requireValid() {
    if (isNotEmpty()) throw ValidationException(this)
}

/**
 * FT-016 activity feed: `?limit=N` is optional (absent = [default]); when given it is given
 * once and N is a positive decimal integer without sign or leading zeros, at most [max].
 * Anything else is a 400 with this message.
 */
const val LIMIT_PARAM_MESSAGE = "limit query parameter must be a single positive integer of at most 100"

fun parseLimitParam(values: List<String>?, default: Int, max: Int): Int {
    if (values == null) return default
    return values.singleOrNull()?.takeIf { POSITIVE_INT.matches(it) }?.toIntOrNull()?.takeIf { it <= max }
        ?: throw ValidationException(listOf(LIMIT_PARAM_MESSAGE))
}
