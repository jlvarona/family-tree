package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.permissions.setUuid
import com.moxietech.family_tree.server.permissions.withJdbc
import kotlinx.serialization.json.JsonObject
import java.security.MessageDigest
import java.sql.ResultSet
import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid

/**
 * FT-113: the creates that take a client request ID (V13 `write_request.operation`). FT-132 (V16):
 * a person create and a person save with life dates.
 */
internal enum class WriteRequestOperation { CREATE_UNION, ADD_CHILD, CREATE_UNION_WITH_CHILD, CREATE_PERSON, SAVE_PERSON }

/**
 * FT-113: retry-safe creates. A client sends a request ID made once per confirmation and
 * reuses it on every retry; the write claims it in its own transaction, after
 * `WriteAccess.begin`, and records what it did there. A repeated delivery (same tree,
 * account and ID) finds that row and returns the same records with no new audit entry,
 * instead of creating another union, link or proposal. Only the request ID tells a retry
 * apart: the same people may form several unions on purpose.
 *
 * Two deliveries at once: the second's insert waits on the first's uncommitted row
 * (`on conflict do nothing`), then sees it committed and replays it, or, if the first
 * rolled back, claims the ID itself. A refused write rolls its claim back too, so a retry
 * of a refused request is decided afresh. Rows are kept [RETENTION_DAYS] days (user
 * decision); each claim first deletes its tree's expired rows.
 */
internal object WriteRequests {

    const val RETENTION_DAYS = 7

    /** What a claim found. */
    sealed interface Claim {
        /** The ID is new: make the write, then [record] its result. */
        data object Fresh : Claim

        /**
         * The ID was used for this same request: these are what it created. FT-132: a person
         * save records its [personId] and, when queued, all its [proposalIds].
         */
        data class Replay(
            val unionId: Uuid?,
            val childId: Uuid?,
            val proposalId: Uuid?,
            val personId: Uuid? = null,
            val proposalIds: List<Uuid> = emptyList(),
        ) : Claim
    }

    /** The request ID of a body, parsed (400 when it isn't a UUID), or null when none was sent. */
    fun requestUuid(raw: String?): Uuid? = raw?.let { parseUuidField("requestId", it) }

    /**
     * A SHA-256 of [operation], its path [target] and [body] (the request without its ID;
     * keys in declaration order, so the same request always gives the same text).
     */
    fun fingerprint(operation: WriteRequestOperation, target: String?, body: JsonObject): String {
        val text = "${operation.name}\n${target.orEmpty()}\n${JsonObject(body - "requestId")}"
        return MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray()).joinToString("") { "%02x".format(it) }
    }

    fun claim(treeId: Uuid, account: Uuid, requestId: Uuid, operation: WriteRequestOperation, fingerprint: String): Claim = withJdbc { c ->
        c.prepareStatement("delete from write_request where tree_id = ? and created_at < now() - make_interval(days => ?)").use { st ->
            st.setUuid(1, treeId)
            st.setInt(2, RETENTION_DAYS)
            st.executeUpdate()
        }
        // Twice at most: a row deleted between the insert and the read (expired meanwhile) is claimed again.
        repeat(2) {
            val inserted = c.prepareStatement(
                """
                insert into write_request (tree_id, account_id, request_id, operation, fingerprint)
                values (?, ?, ?, ?, ?)
                on conflict do nothing
                """.trimIndent(),
            ).use { st ->
                st.setUuid(1, treeId)
                st.setUuid(2, account)
                st.setUuid(3, requestId)
                st.setString(4, operation.name)
                st.setString(5, fingerprint)
                st.executeUpdate()
            }
            if (inserted == 1) return@withJdbc Claim.Fresh
            val existing = c.prepareStatement(
                """
                select operation, fingerprint, union_id, child_id, proposal_id, person_id, proposal_ids from write_request
                where tree_id = ? and account_id = ? and request_id = ?
                """.trimIndent(),
            ).use { st ->
                st.setUuid(1, treeId)
                st.setUuid(2, account)
                st.setUuid(3, requestId)
                st.executeQuery().use { rs -> if (rs.next()) rs.toStored() else null }
            }
            if (existing != null) {
                if (existing.operation != operation.name || existing.fingerprint != fingerprint) {
                    throw ConflictException(REUSED_MESSAGE, ApiErrorCodes.REQUEST_ID_REUSED)
                }
                return@withJdbc existing.replay
            }
        }
        error("Request ID $requestId could not be claimed")
    }

    /** What the claimed request created, in the same transaction as the write. */
    fun record(treeId: Uuid, account: Uuid, requestId: Uuid, unionId: Uuid?, childId: Uuid?, proposalId: Uuid?) = withJdbc { c ->
        c.prepareStatement(
            """
            update write_request set union_id = ?, child_id = ?, proposal_id = ?
            where tree_id = ? and account_id = ? and request_id = ?
            """.trimIndent(),
        ).use { st ->
            if (unionId == null) st.setNull(1, java.sql.Types.OTHER) else st.setUuid(1, unionId)
            if (childId == null) st.setNull(2, java.sql.Types.OTHER) else st.setUuid(2, childId)
            if (proposalId == null) st.setNull(3, java.sql.Types.OTHER) else st.setUuid(3, proposalId)
            st.setUuid(4, treeId)
            st.setUuid(5, account)
            st.setUuid(6, requestId)
            check(st.executeUpdate() == 1) { "Request ID $requestId was claimed but is missing" }
        }
    }

    /** FT-132: what a claimed person save did: the person, and the proposals it queued (if any). */
    fun recordPerson(treeId: Uuid, account: Uuid, requestId: Uuid, personId: Uuid, proposalIds: List<Uuid>) = withJdbc { c ->
        c.prepareStatement(
            """
            update write_request set person_id = ?, proposal_ids = ?
            where tree_id = ? and account_id = ? and request_id = ?
            """.trimIndent(),
        ).use { st ->
            st.setUuid(1, personId)
            st.setArray(2, c.createArrayOf("uuid", proposalIds.map { java.util.UUID.fromString(it.toString()) }.toTypedArray()))
            st.setUuid(3, treeId)
            st.setUuid(4, account)
            st.setUuid(5, requestId)
            check(st.executeUpdate() == 1) { "Request ID $requestId was claimed but is missing" }
        }
    }

    /**
     * FT-132: [personId] was deleted (or retired by a merge): requests that created or saved it no
     * longer replay, also once a revert restores it with the same ID, as for [forgetUnion].
     */
    fun forgetPerson(treeId: Uuid, personId: Uuid) = withJdbc { c ->
        c.prepareStatement("update write_request set person_id = null where tree_id = ? and person_id = ?").use { st ->
            st.setUuid(1, treeId)
            st.setUuid(2, personId)
            st.executeUpdate()
        }
    }

    /**
     * A child link of [unionId] and [childId] was deleted: requests that created it no longer
     * replay, even when the same link is created again later (another incarnation of the same
     * key) or restored by a revert. Their results are cleared in the delete's transaction, so
     * a retry is a `409` ([ApiErrorCodes.REQUEST_ALREADY_APPLIED]). PR #40 review.
     */
    fun forgetChildLink(treeId: Uuid, unionId: Uuid, childId: Uuid) = forget(treeId, unionId, childId)

    /** [unionId] was deleted: as [forgetChildLink], for every request that created it (alone or with a child). */
    fun forgetUnion(treeId: Uuid, unionId: Uuid) = forget(treeId, unionId, null)

    private fun forget(treeId: Uuid, unionId: Uuid, childId: Uuid?) = withJdbc { c ->
        c.prepareStatement(
            """
            update write_request set union_id = null, child_id = null
            where tree_id = ? and union_id = ?${if (childId != null) " and child_id = ?" else ""}
            """.trimIndent(),
        ).use { st ->
            st.setUuid(1, treeId)
            st.setUuid(2, unionId)
            childId?.let { st.setUuid(3, it) }
            st.executeUpdate()
        }
    }

    /** A replayed request whose records have since been removed: never created again. */
    fun alreadyApplied(): ConflictException = ConflictException(ALREADY_APPLIED_MESSAGE, ApiErrorCodes.REQUEST_ALREADY_APPLIED)

    const val REUSED_MESSAGE = "This request ID was already used for a different request"
    const val ALREADY_APPLIED_MESSAGE = "This request was already saved, and what it created has since been removed"

    private class Stored(val operation: String, val fingerprint: String, val replay: Claim.Replay)

    private fun ResultSet.toStored() = Stored(
        operation = getString(1),
        fingerprint = getString(2),
        replay = Claim.Replay(uuid(3), uuid(4), uuid(5), uuid(6), uuids(7)),
    )

    private fun ResultSet.uuids(index: Int): List<Uuid> =
        (getArray(index)?.array as? Array<*>)?.map { (it as java.util.UUID).toKotlinUuid() }.orEmpty()

    private fun ResultSet.uuid(index: Int): Uuid? = getObject(index, java.util.UUID::class.java)?.toKotlinUuid()
}
