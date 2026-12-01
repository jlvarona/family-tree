package com.moxietech.family_tree.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * FT-016: one audit entry in a tree's activity feed (`GET …/activity`), for the tree owner
 * and whole-tree admins only.
 *
 * - [at] is the ISO-8601 instant the change was made; [actorName] the account's display name.
 * - [entityType] and [action] are the stored values (`Person`, …; `CREATE`, `UPDATE`,
 *   `DELETE`). For a child link [entityId] is `{unionId}:{childId}`.
 * - [before] and [after] are the stored snapshots, only for graph records (people, unions,
 *   child links, events, places, sources, citations); other entries carry neither.
 * - [revertsEntryId] names the entry this one reverted, when it was a revert.
 * - [revert] is a `com.moxietech.family_tree.activity.RevertStatus` name: whether this entry
 *   can be reverted now, and if not why.
 */
@Serializable
data class ActivityEntryDto(
    val id: String,
    val treeId: String,
    val at: String,
    val actorAccountId: String,
    val actorName: String,
    val entityType: String,
    val entityId: String,
    val action: String,
    val before: JsonObject? = null,
    val after: JsonObject? = null,
    val revertsEntryId: String? = null,
    val revert: String,
)

/** FT-016: a page of the feed, newest first; [nextBefore] is the cursor for the next (older) page, absent at the end. */
@Serializable
data class ActivityPageDto(
    val entries: List<ActivityEntryDto>,
    val nextBefore: String? = null,
)
