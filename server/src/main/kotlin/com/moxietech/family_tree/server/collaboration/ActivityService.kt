package com.moxietech.family_tree.server.collaboration

import com.moxietech.family_tree.activity.ActivityRules
import com.moxietech.family_tree.activity.RevertStatus
import com.moxietech.family_tree.api.ActivityEntryDto
import com.moxietech.family_tree.api.ActivityPageDto
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.server.config.DatabaseDispatcher
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.errors.NotFoundException
import com.moxietech.family_tree.server.errors.ValidationException
import com.moxietech.family_tree.server.errors.parseLimitParam
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.graph.isDuplicateUnionChild
import com.moxietech.family_tree.server.permissions.WriteAccess
import com.moxietech.family_tree.server.trees.TreeService
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.postgresql.util.PSQLException
import java.sql.Connection
import java.sql.SQLException
import kotlin.uuid.Uuid

/**
 * FT-016: a tree's activity feed and revert, for the tree owner and whole-tree admins only
 * (decisions table, "Activity feed and revert (FT-016)").
 *
 * Both callers see every person in the tree (`:core` `PersonVisibility`: the owner, and a
 * whole-tree ADMIN covers everyone), so the stored snapshots of graph records are returned
 * as they are; entries of other kinds (access, media, proposals, merges, trees) carry no
 * snapshot, as theirs can hold account and invitation details.
 */
object ActivityService {

    const val DEFAULT_LIMIT = 50
    const val MAX_LIMIT = 100

    private val json = Json

    /**
     * One page of [treeId]'s activity, newest first. Authorization and the page come from one
     * read-only `REPEATABLE READ` snapshot ([TreeService.readManagedTree]); the query values
     * are checked after it: `before` must name an entry of this tree (`400` otherwise) and
     * `limit` is 1..[MAX_LIMIT] (default [DEFAULT_LIMIT]).
     */
    suspend fun page(treeId: TreeId, caller: AccountId, beforeParam: List<String>?, limitParam: List<String>?): ActivityPageDto =
        TreeService.readManagedTree(treeId, caller) { tree ->
            val treeUuid = Uuid.parse(tree.id.value)
            val limit = parseLimitParam(limitParam, DEFAULT_LIMIT, MAX_LIMIT)
            val cursor = beforeParam?.let { values ->
                val raw = values.singleOrNull() ?: throw ValidationException(listOf(CURSOR_MESSAGE))
                AuditLogRepository.find(treeUuid, parseUuidField("before", raw)) ?: throw ValidationException(listOf(CURSOR_MESSAGE))
            }
            val rows = AuditLogRepository.page(treeUuid, cursor, limit + 1)
            val entries = rows.take(limit)
            ActivityPageDto(
                entries = shape(treeUuid, entries),
                nextBefore = if (rows.size > limit) entries.last().id.toString() else null,
            )
        }

    /**
     * Reverts entry [rawEntryId] of [treeId]: applies its inverse ([Reverts]) in one
     * READ COMMITTED transaction and answers the new entry that records it.
     *
     * - `403` unless the caller is the owner or a whole-tree admin, checked first and again
     *   under the write's locks ([WriteAccess.begin], then tree-wide authority).
     * - `404` for an entry missing or in another tree.
     * - `409` with nothing written when the entry isn't revertible, isn't its entity's latest
     *   change (checked under a per-entity lock, so two reverts can't both pass), when a
     *   record it names no longer exists, when other records now refer to the record (a
     *   delete), or when the stored snapshot can't be replayed.
     */
    suspend fun revert(treeId: TreeId, rawEntryId: String, caller: AccountId): ActivityEntryDto {
        TreeService.getTreeForManager(treeId, caller)
        val treeUuid = Uuid.parse(treeId.value)
        val entryUuid = parseUuidField("entryId", rawEntryId)
        return try {
            withContext(DatabaseDispatcher) {
                transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                    // The graph lock first (shared for the owner, exclusive for an admin), as
                    // every graph writer takes it, then the caller's membership and grants.
                    val scope = WriteAccess.begin(treeUuid, caller, ownerTakesSharedLock = true)
                    scope.requireTreeWide()
                    val entry = AuditLogRepository.find(treeUuid, entryUuid)
                        ?: throw NotFoundException("No activity entry with id $entryUuid")
                    AuditLogRepository.lockEntity(treeUuid, entry.entityType, entry.entityId)
                    when (statusOf(treeUuid, entry, AuditLogRepository.latestOf(treeUuid, listOf(entry)))) {
                        RevertStatus.AVAILABLE -> Unit
                        RevertStatus.SUPERSEDED -> throw ConflictException(SUPERSEDED_MESSAGE)
                        RevertStatus.UNSUPPORTED -> throw Reverts.notRevertible()
                    }
                    try {
                        AuditLogRepository.reverting(entryUuid) { Reverts.apply(scope, treeUuid, entry) }
                    } catch (_: NotFoundException) {
                        throw ConflictException(GONE_MESSAGE)
                    } catch (_: ValidationException) {
                        throw ConflictException(INVALID_MESSAGE)
                    }
                    val created = AuditLogRepository.findRevertOf(treeUuid, entryUuid)
                        ?: error("The revert of $entryUuid wrote no audit entry")
                    shape(treeUuid, listOf(created)).single()
                }
            }
        } catch (e: SQLException) {
            // Raised at a statement after the rollback, as for live writes: a reference
            // committed concurrently with a delete, or a link added meanwhile.
            if (e.isDuplicateUnionChild()) throw ConflictException("This person is already a child of the union")
            if (e.isForeignKeyViolation()) throw ConflictException(REFERENCED_MESSAGE)
            throw e
        }
    }

    /** The DTOs of [records], with their revert status from one query each for latest entries and merges. */
    private fun shape(treeUuid: Uuid, records: List<AuditRecord>): List<ActivityEntryDto> {
        val latest = AuditLogRepository.latestOf(treeUuid, records)
        val merged = AuditLogRepository.mergedAway(
            treeUuid,
            records.filter { it.entityType == ActivityRules.PERSON && it.action == AuditAction.DELETE }.map { it.entityId },
        )
        return records.map { record ->
            val graph = record.entityType in ActivityRules.graphEntities
            ActivityEntryDto(
                id = record.id.toString(),
                treeId = record.treeId.toString(),
                at = record.at.toString(),
                actorAccountId = record.actorAccountId.toString(),
                actorName = record.actorName,
                entityType = record.entityType,
                entityId = record.entityId,
                action = record.action.name,
                before = if (graph) snapshot(record.beforeJson) else null,
                after = if (graph) snapshot(record.afterJson) else null,
                revertsEntryId = record.revertsEntryId?.toString(),
                revert = status(record, record.id in latest, record.entityId in merged).name,
            )
        }
    }

    private fun statusOf(treeUuid: Uuid, record: AuditRecord, latest: Set<Uuid>): RevertStatus {
        val merged = record.entityType == ActivityRules.PERSON && record.action == AuditAction.DELETE &&
            record.entityId in AuditLogRepository.mergedAway(treeUuid, listOf(record.entityId))
        return status(record, record.id in latest, merged)
    }

    private fun status(record: AuditRecord, isLatest: Boolean, mergedAway: Boolean): RevertStatus {
        val photoChanged = record.entityType == ActivityRules.PERSON && record.action == AuditAction.UPDATE &&
            ActivityRules.photoChanged(snapshot(record.beforeJson), snapshot(record.afterJson))
        // FT-140: an update or delete whose snapshot date can't be read can't be written back.
        val unreadableDate = record.action != AuditAction.CREATE && ActivityRules.unreadableDate(snapshot(record.beforeJson))
        val legacyChildLink = ActivityRules.legacyChildLink(record.entityType, record.entityId, snapshot(record.beforeJson), snapshot(record.afterJson))
        return ActivityRules.status(record.entityType, record.action, isLatest, photoChanged, mergedAway, unreadableDate, legacyChildLink)
    }

    private fun snapshot(text: String?): JsonObject? =
        text?.let { runCatching { json.parseToJsonElement(it) as? JsonObject }.getOrNull() }

    private fun SQLException.isForeignKeyViolation(): Boolean =
        generateSequence<Throwable>(this) { it.cause }.filterIsInstance<PSQLException>().any { it.sqlState == "23503" }

    const val CURSOR_MESSAGE = "before query parameter must be a single activity entry ID of this tree"
    const val SUPERSEDED_MESSAGE = "Only the latest change to a record can be reverted"
    const val GONE_MESSAGE = "A record this change refers to no longer exists, so it can't be reverted"
    const val INVALID_MESSAGE = "This change's stored values are no longer valid, so it can't be reverted"
    const val REFERENCED_MESSAGE = "Other records now refer to this record, so the change can't be reverted"
}
