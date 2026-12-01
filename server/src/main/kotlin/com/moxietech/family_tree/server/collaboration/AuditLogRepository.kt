package com.moxietech.family_tree.server.collaboration

import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.server.db.AuditLogTable
import com.moxietech.family_tree.server.permissions.setUuid
import com.moxietech.family_tree.server.permissions.withJdbc
import org.jetbrains.exposed.v1.core.Key
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Instant
import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid

/** FT-016: one stored audit entry with its actor's display name, as the feed reads it. */
internal data class AuditRecord(
    val id: Uuid,
    val treeId: Uuid,
    val actorAccountId: Uuid,
    val actorName: String,
    val entityType: String,
    val entityId: String,
    val action: AuditAction,
    val beforeJson: String?,
    val afterJson: String?,
    val revertsEntryId: Uuid?,
    val at: Instant,
)

/**
 * Appends one immutable audit entry. Callers invoke this from inside the
 * same Exposed `transaction { }` block as the business mutation it
 * describes (AGENTS.md "Every write is audited") — this function never
 * opens its own transaction, so it always rides along with the caller's.
 *
 * FT-016 adds the activity feed's reads. Every statement filters by `tree_id`.
 */
object AuditLogRepository {

    /** The entry a revert running in the current transaction undoes ([reverting]). */
    private val REVERTS = Key<Uuid>()

    fun append(
        treeId: Uuid,
        actorAccountId: Uuid,
        entityType: String,
        entityId: String,
        action: AuditAction,
        beforeJson: String?,
        afterJson: String?,
    ) {
        val reverts = TransactionManager.currentOrNull()?.getUserData(REVERTS)
        AuditLogTable.insert {
            it[AuditLogTable.id] = Uuid.random()
            it[AuditLogTable.treeId] = treeId
            it[AuditLogTable.actorAccountId] = actorAccountId
            it[AuditLogTable.entityType] = entityType
            it[AuditLogTable.entityId] = entityId
            it[AuditLogTable.action] = action.name
            it[AuditLogTable.beforeJson] = beforeJson
            it[AuditLogTable.afterJson] = afterJson
            it[AuditLogTable.revertsEntryId] = reverts
            it[AuditLogTable.at] = Instant.now()
        }
    }

    /**
     * FT-016: runs [block] (one revert's write) so the entry it appends records [entryId] as
     * the entry it reverted. Inside the caller's transaction; a revert appends one entry.
     */
    internal fun <T> reverting(entryId: Uuid, block: () -> T): T {
        val transaction = TransactionManager.current()
        transaction.putUserData(REVERTS, entryId)
        try {
            return block()
        } finally {
            transaction.removeUserData(REVERTS)
        }
    }

    /**
     * One page of [treeId]'s entries, newest first, ordered by `(at, id)`; with [before], only
     * entries older than it. [limit] rows at most.
     */
    internal fun page(treeId: Uuid, before: AuditRecord?, limit: Int): List<AuditRecord> = withJdbc { connection ->
        val cursor = if (before == null) "" else "and (a.at, a.id) < (?, ?)"
        connection.prepareStatement(
            """
            $SELECT
            where a.tree_id = ? $cursor
            order by a.at desc, a.id desc
            limit ?
            """.trimIndent(),
        ).use { statement ->
            var index = 1
            statement.setUuid(index++, treeId)
            if (before != null) {
                statement.setTimestamp(index++, Timestamp.from(before.at))
                statement.setUuid(index++, before.id)
            }
            statement.setInt(index, limit)
            statement.executeQuery().use { rows -> generateSequence { if (rows.next()) rows.toRecord() else null }.toList() }
        }
    }

    /** The entry [id] in [treeId]; null when it doesn't exist or belongs to another tree. */
    internal fun find(treeId: Uuid, id: Uuid): AuditRecord? = withJdbc { connection ->
        connection.prepareStatement("$SELECT where a.tree_id = ? and a.id = ?").use { statement ->
            statement.setUuid(1, treeId)
            statement.setUuid(2, id)
            statement.executeQuery().use { rows -> if (rows.next()) rows.toRecord() else null }
        }
    }

    /** The newest entry in [treeId] that reverted [revertedId], if any. */
    internal fun findRevertOf(treeId: Uuid, revertedId: Uuid): AuditRecord? = withJdbc { connection ->
        connection.prepareStatement("$SELECT where a.tree_id = ? and a.reverts_entry_id = ? order by a.at desc, a.id desc limit 1")
            .use { statement ->
                statement.setUuid(1, treeId)
                statement.setUuid(2, revertedId)
                statement.executeQuery().use { rows -> if (rows.next()) rows.toRecord() else null }
            }
    }

    /**
     * Of [records], the IDs of those that are their entity's latest entry in [treeId]: no
     * entry for the same entity type and ID comes after them in `(at, id)` order.
     */
    internal fun latestOf(treeId: Uuid, records: List<AuditRecord>): Set<Uuid> {
        if (records.isEmpty()) return emptySet()
        return withJdbc { connection ->
            connection.prepareStatement(
                """
                select distinct on (entity_type, entity_id) id
                from audit_log
                where tree_id = ? and entity_type || chr(31) || entity_id = any (?)
                order by entity_type, entity_id, at desc, id desc
                """.trimIndent(),
            ).use { statement ->
                statement.setUuid(1, treeId)
                val keys = records.map { "${it.entityType}\u001f${it.entityId}" }.distinct().toTypedArray()
                statement.setArray(2, connection.createArrayOf("text", keys))
                statement.executeQuery().use { rows ->
                    generateSequence { if (rows.next()) rows.getObject(1, java.util.UUID::class.java).toKotlinUuid() else null }
                        .toSet()
                }
            }
        }.intersect(records.map { it.id }.toSet())
    }

    /**
     * Of [personIds], those a person merge in [treeId] retired (a `PersonMerge` entry names
     * `{survivor}:{retired}`): their deletion was the merge's, not revertible on its own.
     */
    internal fun mergedAway(treeId: Uuid, personIds: Collection<String>): Set<String> {
        if (personIds.isEmpty()) return emptySet()
        return withJdbc { connection ->
            connection.prepareStatement(
                """
                select distinct split_part(entity_id, ':', 2)
                from audit_log
                where tree_id = ? and entity_type = 'PersonMerge' and split_part(entity_id, ':', 2) = any (?)
                """.trimIndent(),
            ).use { statement ->
                statement.setUuid(1, treeId)
                statement.setArray(2, connection.createArrayOf("text", personIds.distinct().toTypedArray()))
                statement.executeQuery().use { rows -> generateSequence { if (rows.next()) rows.getString(1) else null }.toSet() }
            }
        }
    }

    /**
     * FT-016: serializes reverts of one entity in [treeId] (a transaction-scoped advisory
     * lock), so two reverts of the same record can't both see the same latest entry.
     */
    internal fun lockEntity(treeId: Uuid, entityType: String, entityId: String) = withJdbc { connection ->
        connection.prepareStatement("select pg_advisory_xact_lock(hashtextextended(?, 0))").use { statement ->
            statement.setString(1, "ft016-revert:$treeId:$entityType:$entityId")
            statement.executeQuery().close()
        }
    }

    private const val SELECT = """
        select a.id, a.tree_id, a.actor_account_id, coalesce(acc.display_name, '') as actor_name,
               a.entity_type, a.entity_id, a.action, a.before_json, a.after_json, a.reverts_entry_id, a.at
        from audit_log a
        left join account acc on acc.id = a.actor_account_id
    """

    private fun ResultSet.toRecord() = AuditRecord(
        id = getObject("id", java.util.UUID::class.java).toKotlinUuid(),
        treeId = getObject("tree_id", java.util.UUID::class.java).toKotlinUuid(),
        actorAccountId = getObject("actor_account_id", java.util.UUID::class.java).toKotlinUuid(),
        actorName = getString("actor_name"),
        entityType = getString("entity_type"),
        entityId = getString("entity_id"),
        action = AuditAction.valueOf(getString("action")),
        beforeJson = getString("before_json"),
        afterJson = getString("after_json"),
        revertsEntryId = getObject("reverts_entry_id", java.util.UUID::class.java)?.toKotlinUuid(),
        at = getTimestamp("at").toInstant(),
    )
}
