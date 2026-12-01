package com.moxietech.family_tree.server.graph

import kotlin.uuid.Uuid

/**
 * FT-016: how a revert restores a deleted record: with its original [id], at [version]
 * (the deleted record's last version + 1). Starting again at 1 would let a client that read
 * the record before its deletion write over edits made after the restore, as its old
 * version could become current again; continuing after the deleted version keeps every
 * earlier version stale.
 */
internal data class Restore(val id: Uuid, val version: Long) {
    companion object {
        /** The restore of a record whose last stored version was [deletedVersion]. */
        fun after(id: Uuid, deletedVersion: Long) = Restore(id, deletedVersion + 1)
    }
}
