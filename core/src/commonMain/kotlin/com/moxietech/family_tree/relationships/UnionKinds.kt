package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.domain.UnionEndReason
import com.moxietech.family_tree.domain.UnionType

/**
 * FT-113: a union's type and end reason as sent by a client, a stored proposal or an
 * audit snapshot. The former type `DIVORCED` (before V13) is still accepted and read as
 * a marriage that ended in divorce, keeping any end reason given with it, so proposals
 * queued and changes recorded before the migration can still be approved and reverted.
 */
object UnionKinds {

    /** The type no longer stored; read as [UnionType.MARRIED] with [UnionEndReason.DIVORCE]. */
    const val LEGACY_DIVORCED = "DIVORCED"

    data class Parsed(val type: UnionType, val endReason: UnionEndReason?)

    /** Null with [errors] filled when [type] or [endReason] isn't a known value. */
    fun parse(type: String, endReason: String?, errors: MutableList<String>): Parsed? {
        val reason = endReason?.let { raw ->
            UnionEndReason.entries.firstOrNull { it.name == raw } ?: run {
                errors += "Unknown end reason '$raw'"
                return null
            }
        }
        if (type == LEGACY_DIVORCED) return Parsed(UnionType.MARRIED, reason ?: UnionEndReason.DIVORCE)
        val parsed = UnionType.entries.firstOrNull { it.name == type } ?: run {
            errors += "Unknown union type '$type'"
            return null
        }
        return Parsed(parsed, reason)
    }

    /** [type] and [endReason] as a client should read them, legacy values included. */
    fun read(type: String, endReason: String?): Parsed? = parse(type, endReason, mutableListOf())
}
