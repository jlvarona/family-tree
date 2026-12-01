package com.moxietech.family_tree.server.sources

import com.moxietech.family_tree.api.CreateSourceRequest
import com.moxietech.family_tree.api.SourceDto
import com.moxietech.family_tree.api.UpdateSourceRequest
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.domain.GedcomDate
import com.moxietech.family_tree.domain.SourceId
import com.moxietech.family_tree.domain.SourceType
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.format.GedcomDateParser
import com.moxietech.family_tree.server.collaboration.AuditJson
import com.moxietech.family_tree.server.collaboration.AuditLogRepository
import com.moxietech.family_tree.server.config.DatabaseDispatcher
import com.moxietech.family_tree.server.errors.NotFoundException
import com.moxietech.family_tree.server.errors.ValidationException
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.errors.parseVersionParam
import com.moxietech.family_tree.server.errors.referenced
import com.moxietech.family_tree.server.errors.requireValid
import com.moxietech.family_tree.server.graph.RecordDeletion
import com.moxietech.family_tree.server.graph.Restore
import com.moxietech.family_tree.server.errors.staleVersion
import com.moxietech.family_tree.server.trees.TreeService
import com.moxietech.family_tree.validation.Validation
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import com.moxietech.family_tree.server.permissions.WriteAccess
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection
import kotlin.uuid.Uuid

object SourceService {

    suspend fun createSource(treeId: TreeId, callerAccountId: AccountId, request: CreateSourceRequest): SourceDto {
        TreeService.getTreeForTreeWideWriter(treeId, callerAccountId)
        validSource(request.title, request.type, request.date)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                // FT-012: a source is tree-wide; the owner or a whole-tree admin, under locks.
                WriteAccess.beginTreeWide(Uuid.parse(treeId.value), callerAccountId)
                createSourceIn(Uuid.parse(treeId.value), callerAccountId, request)
            }
        }
    }

    /** A source's checked type and parsed date (create and update share the rules). */
    private fun validSource(title: String, rawType: String, rawDate: String?): Pair<SourceType, GedcomDate?> {
        Validation.validateNotBlank("Source title", title).requireValid()
        val type = runCatching { SourceType.valueOf(rawType) }.getOrElse {
            throw ValidationException(listOf("Unknown source type '$rawType'"))
        }
        return type to rawDate?.let { GedcomDateParser.parse(it) }
    }

    /**
     * The source create once the caller is authorized for tree-wide writes in this
     * transaction (the route, or FT-016's revert restoring a deleted source, [restore]).
     */
    internal fun createSourceIn(treeUuid: Uuid, caller: AccountId, request: CreateSourceRequest, restore: Restore? = null): SourceDto {
        val (type, date) = validSource(request.title, request.type, request.date)
        val source = SourceRepository.insert(
            treeId = treeUuid,
            title = request.title,
            type = type,
            author = request.author,
            publisher = request.publisher,
            repository = request.repository,
            url = request.url,
            date = date,
            id = restore?.id ?: Uuid.random(),
            version = restore?.version ?: 1,
        )
        val dto = source.toDto()
        AuditLogRepository.append(
            treeId = treeUuid,
            actorAccountId = Uuid.parse(caller.value),
            entityType = "Source",
            entityId = source.id.value,
            action = AuditAction.CREATE,
            beforeJson = null,
            afterJson = AuditJson.encodeToString(dto),
        )
        return dto
    }

    /**
     * FT-001: replaces a source's fields, owner or whole-tree admin (FT-012), with the same validation
     * as [createSource]. The source is resolved inside [treeId] (another tree's
     * ID is the same 404 as a missing one); a version that is no longer the
     * stored one is a 409 that changes neither the source nor the audit log.
     */
    suspend fun updateSource(
        treeId: TreeId,
        sourceId: SourceId,
        callerAccountId: AccountId,
        request: UpdateSourceRequest,
    ): SourceDto {
        TreeService.getTreeForTreeWideWriter(treeId, callerAccountId)
        val sourceUuid = parseUuidField("sourceId", sourceId.value)
        validSource(request.title, request.type, request.date)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                WriteAccess.beginTreeWide(treeUuid, callerAccountId)
                updateSourceIn(treeUuid, callerAccountId, sourceUuid, request)
            }
        }
    }

    /** The source update once the caller is authorized for tree-wide writes in this transaction. */
    internal fun updateSourceIn(treeUuid: Uuid, caller: AccountId, sourceUuid: Uuid, request: UpdateSourceRequest): SourceDto {
        val (type, date) = validSource(request.title, request.type, request.date)
        val before = SourceRepository.findById(treeUuid, sourceUuid)
            ?: throw NotFoundException("No source with id $sourceUuid")
        if (before.version != request.version) throw staleVersion("Source", before.id.value)
        val after = SourceRepository.update(
            treeId = treeUuid,
            id = sourceUuid,
            expectedVersion = request.version,
            title = request.title,
            type = type,
            author = request.author,
            publisher = request.publisher,
            repository = request.repository,
            url = request.url,
            date = date,
        ) ?: throw staleVersion("Source", before.id.value)
        val dto = after.toDto()
        AuditLogRepository.append(
            treeId = treeUuid,
            actorAccountId = Uuid.parse(caller.value),
            entityType = "Source",
            entityId = after.id.value,
            action = AuditAction.UPDATE,
            beforeJson = AuditJson.encodeToString(before.toDto()),
            afterJson = AuditJson.encodeToString(dto),
        )
        return dto
    }

    /** FT-001: deletes a source no citation uses, owner or whole-tree admin (FT-012), at the current [version] (see `RecordDeletion`). */
    suspend fun deleteSource(treeId: TreeId, sourceId: SourceId, callerAccountId: AccountId, version: List<String>?) {
        TreeService.getTreeForTreeWideWriter(treeId, callerAccountId)
        val sourceUuid = parseUuidField("sourceId", sourceId.value)
        val expected = parseVersionParam(version)
        val treeUuid = Uuid.parse(treeId.value)
        RecordDeletion.guarded("Source", sourceUuid.toString(), RecordDeletion.SOURCE_FOREIGN_KEYS) {
            WriteAccess.beginTreeWide(treeUuid, callerAccountId)
            deleteSourceIn(treeUuid, callerAccountId, sourceUuid, expected)
        }
    }

    /**
     * The source delete once the caller is authorized for tree-wide writes in this
     * transaction; the caller maps a concurrent citation's foreign-key violation
     * ([RecordDeletion.SOURCE_FOREIGN_KEYS]) to a 409.
     */
    internal fun deleteSourceIn(treeUuid: Uuid, caller: AccountId, sourceUuid: Uuid, expected: Long) {
        val before = SourceRepository.findById(treeUuid, sourceUuid)
            ?: throw NotFoundException("No source with id $sourceUuid")
        if (before.version != expected) throw staleVersion("Source", before.id.value)
        if (RecordDeletion.sourceIsReferenced(treeUuid, sourceUuid)) throw referenced("Source", before.id.value)
        if (SourceRepository.delete(treeUuid, sourceUuid, expected) == 0) throw staleVersion("Source", before.id.value)
        AuditLogRepository.append(
            treeId = treeUuid,
            actorAccountId = Uuid.parse(caller.value),
            entityType = "Source",
            entityId = before.id.value,
            action = AuditAction.DELETE,
            beforeJson = AuditJson.encodeToString(before.toDto()),
            afterJson = null,
        )
    }

    suspend fun listSources(treeId: TreeId, callerAccountId: AccountId): List<SourceDto> {
        TreeService.getTreeForReader(treeId, callerAccountId)
        return withContext(DatabaseDispatcher) {
            SourceRepository.listByTree(Uuid.parse(treeId.value))
        }.map { it.toDto() }
    }
}
