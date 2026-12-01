package com.moxietech.family_tree.activity

import com.moxietech.family_tree.domain.AuditAction
import kotlinx.serialization.json.JsonObject

/** FT-016: whether an activity entry can be reverted now, and if not why. */
enum class RevertStatus {
    /** The entity's latest change, of a kind that can be reverted. */
    AVAILABLE,

    /** A later change to the same record exists: only the latest change can be reverted. */
    SUPERSEDED,

    /** Not revertible by kind: access, media, photos, merges, proposals, trees. */
    UNSUPPORTED,
}

/**
 * FT-016 revert rules shared by the server and clients (decisions table, "Activity feed and
 * revert (FT-016)"). Pure: the server supplies what it read in the transaction.
 */
object ActivityRules {
    const val PERSON = "Person"
    const val UNION = "Union"
    const val UNION_CHILD = "UnionChild"
    const val EVENT = "Event"
    const val PLACE = "Place"
    const val SOURCE = "Source"
    const val CITATION = "Citation"

    /** Graph records: their snapshots are shown in the feed. */
    val graphEntities: Set<String> = setOf(PERSON, UNION, UNION_CHILD, EVENT, PLACE, SOURCE, CITATION)

    /** Snapshot keys that never count as a changed field. */
    private val bookkeeping = setOf("id", "treeId", "version", "fullName", "redacted")

    /**
     * Whether an entry of this kind can be reverted at all: every action on a graph record,
     * except a citation's update (only merges retarget citations, and reverting one would point
     * it back at the merged-away person). A citation is deleted only by reverting its creation.
     */
    fun isRevertibleKind(entityType: String, action: AuditAction): Boolean = when (entityType) {
        PERSON, UNION, UNION_CHILD, EVENT, PLACE, SOURCE -> true
        CITATION -> action != AuditAction.UPDATE
        else -> false
    }

    /**
     * The entry's revert status: [isLatest] is whether no later entry exists for the same
     * entity in the tree; [photoChanged] whether a person update changed the profile photo
     * (photos aren't revertible); [mergedAway] whether a person deletion was a merge's.
     */
    fun status(
        entityType: String,
        action: AuditAction,
        isLatest: Boolean,
        photoChanged: Boolean = false,
        mergedAway: Boolean = false,
    ): RevertStatus = when {
        !isRevertibleKind(entityType, action) || photoChanged || mergedAway -> RevertStatus.UNSUPPORTED
        !isLatest -> RevertStatus.SUPERSEDED
        else -> RevertStatus.AVAILABLE
    }

    /** Whether a person update's snapshots differ in their profile photo. */
    fun photoChanged(before: JsonObject?, after: JsonObject?): Boolean =
        before != null && after != null && before["profileMediaId"] != after["profileMediaId"]

    /**
     * The snapshot keys whose values differ between [before] and [after], in the order they
     * first appear, without bookkeeping keys (IDs, versions, the derived full name). A
     * create or delete lists nothing.
     */
    fun changedFields(before: JsonObject?, after: JsonObject?): List<String> {
        if (before == null || after == null) return emptyList()
        return (before.keys + after.keys).distinct().filter { it !in bookkeeping && before[it] != after[it] }
    }
}
