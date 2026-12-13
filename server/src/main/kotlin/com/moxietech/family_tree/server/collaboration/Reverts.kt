package com.moxietech.family_tree.server.collaboration

import com.moxietech.family_tree.activity.ActivityRules
import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.CreateCitationRequest
import com.moxietech.family_tree.api.CreateEventRequest
import com.moxietech.family_tree.api.CreatePlaceRequest
import com.moxietech.family_tree.api.CreateSourceRequest
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.PlaceDto
import com.moxietech.family_tree.api.SourceDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.api.UpdateEventRequest
import com.moxietech.family_tree.api.UpdatePersonRequest
import com.moxietech.family_tree.api.UpdatePlaceRequest
import com.moxietech.family_tree.api.UpdateSourceRequest
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.valueOrNull
import com.moxietech.family_tree.format.DateText
import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.graph.EventService
import com.moxietech.family_tree.server.graph.PersonService
import com.moxietech.family_tree.server.graph.PlaceService
import com.moxietech.family_tree.server.graph.Restore
import com.moxietech.family_tree.server.graph.UnionService
import com.moxietech.family_tree.server.permissions.WriteScope
import com.moxietech.family_tree.server.permissions.applied
import com.moxietech.family_tree.server.sources.CitationService
import com.moxietech.family_tree.server.sources.SourceService
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import kotlin.uuid.Uuid

/**
 * FT-016: applies the inverse of one audit entry inside a write transaction [WriteScope]
 * began, through the same service bodies the routes use (so their validation, tenant
 * lookups, versions, authorization and audit all apply):
 * - a create is deleted at the version its entry recorded;
 * - an update writes the stored "before" back at the version its "after" recorded;
 * - a delete is restored from the stored "before" with its original ID, its version
 *   continuing after the deleted one ([Restore]); a citation has no version.
 *
 * [ActivityService.revert] has already checked the entry is revertible and its entity's
 * latest change. A record that changed anyway is the services' stale `409`.
 */
internal object Reverts {

    private val snapshots = Json { ignoreUnknownKeys = true }

    fun apply(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        when (entry.entityType) {
            ActivityRules.PERSON -> person(scope, treeUuid, entry)
            ActivityRules.UNION -> union(scope, treeUuid, entry)
            ActivityRules.UNION_CHILD -> childLink(scope, treeUuid, entry)
            ActivityRules.EVENT -> event(scope, treeUuid, entry)
            ActivityRules.PLACE -> place(scope, treeUuid, entry)
            ActivityRules.SOURCE -> source(scope, treeUuid, entry)
            ActivityRules.CITATION -> citation(scope, treeUuid, entry)
            else -> throw notRevertible()
        }
    }

    private fun person(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        val id = entityUuid(entry.entityId)
        when (entry.action) {
            AuditAction.CREATE ->
                PersonService.deletePersonIn(scope, treeUuid, id, versionParam(after<PersonDto>(entry).version)).applied()
            AuditAction.UPDATE -> {
                val before = before<PersonDto>(entry)
                val request = UpdatePersonRequest(
                    givenNames = before.givenNames,
                    surnamePaternal = before.surnamePaternal,
                    surnameMaternal = before.surnameMaternal,
                    sex = before.sex,
                    isLiving = before.isLiving,
                    bio = before.bio,
                    version = after<PersonDto>(entry).version,
                )
                PersonService.updatePersonIn(scope, treeUuid, id, request).applied()
            }
            AuditAction.DELETE -> PersonService.restorePersonIn(scope, treeUuid, before(entry))
        }
    }

    private fun union(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        val id = entityUuid(entry.entityId)
        when (entry.action) {
            AuditAction.CREATE ->
                UnionService.deleteUnionIn(scope, treeUuid, id, versionParam(after<UnionDto>(entry).version)).applied()
            AuditAction.UPDATE -> {
                val before = before<UnionDto>(entry)
                val request = UpdateUnionRequest(
                    partner1Id = before.partner1Id,
                    partner2Id = before.partner2Id,
                    type = before.type,
                    startDate = before.startDate.snapshotDate(),
                    endDate = before.endDate.snapshotDate(),
                    version = after<UnionDto>(entry).version,
                    endReason = before.endReason,
                    // FT-113: the partners being restored were there before, confirmed then.
                    confirmBiologicalParents = true,
                )
                UnionService.updateUnionIn(scope, treeUuid, id, request).applied()
            }
            AuditAction.DELETE -> {
                val before = before<UnionDto>(entry)
                val request = CreateUnionRequest(
                    partner1Id = before.partner1Id,
                    partner2Id = before.partner2Id,
                    type = before.type,
                    startDate = before.startDate.snapshotDate(),
                    endDate = before.endDate.snapshotDate(),
                    endReason = before.endReason,
                )
                UnionService.createUnionIn(scope, treeUuid, request, restore = Restore.after(id, before.version)).applied()
            }
        }
    }

    /** A child link's entries are union-shaped snapshots; its entity ID is `{unionId}:{childId}`. */
    private fun childLink(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        val parts = entry.entityId.split(':')
        if (parts.size != 2) throw unreadable()
        val unionUuid = entityUuid(parts[0])
        val childUuid = entityUuid(parts[1])
        fun UnionDto.link(): UnionChildDto =
            children.firstOrNull { runCatching { Uuid.parse(it.childId) }.getOrNull() == childUuid } ?: throw unreadable()
        // FT-112: a snapshot written before per-parent relationships holds one family-level
        // relation and no entries; it is never turned into entries (V17 discarded those links).
        requirePerParent(entry.beforeJson, childUuid)
        requirePerParent(entry.afterJson, childUuid)
        when (entry.action) {
            AuditAction.CREATE -> {
                val version = after<UnionDto>(entry).link().version
                UnionService.deleteChildIn(scope, treeUuid, unionUuid, childUuid, versionParam(version)).applied()
            }
            AuditAction.UPDATE -> {
                val request = UpdateUnionChildRequest(
                    parents = before<UnionDto>(entry).link().parents,
                    version = after<UnionDto>(entry).link().version,
                    // FT-113: a revert restores what was there, confirmed when it was saved.
                    confirmBiologicalParents = true,
                )
                UnionService.updateChildIn(scope, treeUuid, unionUuid, childUuid, request).applied()
            }
            AuditAction.DELETE -> {
                val request = AddUnionChildRequest(
                    childId = childUuid.toString(),
                    parents = before<UnionDto>(entry).link().parents,
                    confirmBiologicalParents = true,
                )
                UnionService.addChildIn(scope, treeUuid, unionUuid, request).applied()
            }
        }
    }

    private fun event(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        val id = entityUuid(entry.entityId)
        when (entry.action) {
            AuditAction.CREATE ->
                EventService.deleteEventIn(scope, treeUuid, id, versionParam(after<EventDto>(entry).version)).applied()
            AuditAction.UPDATE -> {
                val before = before<EventDto>(entry)
                val request = UpdateEventRequest(
                    personId = before.personId,
                    unionId = before.unionId,
                    type = before.type,
                    date = before.date.snapshotDate(),
                    placeId = before.place?.id,
                    notes = before.notes,
                    version = after<EventDto>(entry).version,
                )
                EventService.updateEventIn(scope, treeUuid, id, request).applied()
            }
            AuditAction.DELETE -> {
                val before = before<EventDto>(entry)
                val request = CreateEventRequest(
                    personId = before.personId,
                    unionId = before.unionId,
                    type = before.type,
                    date = before.date.snapshotDate(),
                    placeId = before.place?.id,
                    notes = before.notes,
                )
                EventService.createEventIn(scope, treeUuid, request, restore = Restore.after(id, before.version)).applied()
            }
        }
    }

    /** Places are tree-wide records: the owner or a whole-tree admin. */
    private fun place(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        scope.requireTreeWide()
        val id = entityUuid(entry.entityId)
        when (entry.action) {
            AuditAction.CREATE -> PlaceService.deletePlaceIn(treeUuid, scope.caller, id, after<PlaceDto>(entry).version)
            AuditAction.UPDATE -> {
                val before = before<PlaceDto>(entry)
                val request = UpdatePlaceRequest(
                    name = before.name,
                    hierarchy = before.hierarchy,
                    latitude = before.latitude,
                    longitude = before.longitude,
                    version = after<PlaceDto>(entry).version,
                )
                PlaceService.updatePlaceIn(treeUuid, scope.caller, id, request)
            }
            AuditAction.DELETE -> {
                val before = before<PlaceDto>(entry)
                val request = CreatePlaceRequest(before.name, before.hierarchy, before.latitude, before.longitude)
                PlaceService.createPlaceIn(treeUuid, scope.caller, request, restore = Restore.after(id, before.version))
            }
        }
    }

    /** Sources are tree-wide records: the owner or a whole-tree admin. */
    private fun source(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        scope.requireTreeWide()
        val id = entityUuid(entry.entityId)
        when (entry.action) {
            AuditAction.CREATE -> SourceService.deleteSourceIn(treeUuid, scope.caller, id, after<SourceDto>(entry).version)
            AuditAction.UPDATE -> {
                val before = before<SourceDto>(entry)
                val request = UpdateSourceRequest(
                    title = before.title,
                    type = before.type,
                    author = before.author,
                    publisher = before.publisher,
                    repository = before.repository,
                    url = before.url,
                    date = before.date.snapshotDate(),
                    version = after<SourceDto>(entry).version,
                )
                SourceService.updateSourceIn(treeUuid, scope.caller, id, request)
            }
            AuditAction.DELETE -> {
                val before = before<SourceDto>(entry)
                val request = CreateSourceRequest(
                    title = before.title,
                    type = before.type,
                    author = before.author,
                    publisher = before.publisher,
                    repository = before.repository,
                    url = before.url,
                    date = before.date.snapshotDate(),
                )
                SourceService.createSourceIn(treeUuid, scope.caller, request, restore = Restore.after(id, before.version))
            }
        }
    }

    /** A citation's creation and its deletion (by a revert) can be reverted; its update (a merge's) can't. */
    private fun citation(scope: WriteScope, treeUuid: Uuid, entry: AuditRecord) {
        val id = entityUuid(entry.entityId)
        when (entry.action) {
            AuditAction.CREATE -> CitationService.deleteCitationIn(scope, treeUuid, id)
            AuditAction.DELETE -> {
                val before = before<CitationDto>(entry)
                val request = CreateCitationRequest(
                    sourceId = before.sourceId,
                    targetType = before.targetType,
                    targetId = before.targetId,
                    page = before.page,
                    confidence = before.confidence,
                    note = before.note,
                    mediaId = before.mediaId,
                )
                CitationService.createCitationIn(scope, treeUuid, request, restoreId = id).applied()
            }
            AuditAction.UPDATE -> throw notRevertible()
        }
    }

    /** FT-112: [childUuid]'s link in a union-shaped snapshot (when there is one) carries per-parent entries. */
    private fun requirePerParent(text: String?, childUuid: Uuid) {
        if (text == null) return
        val children = runCatching { snapshots.parseToJsonElement(text).jsonObject["children"]?.jsonArray }.getOrNull() ?: throw unreadable()
        val link = children.firstOrNull { child ->
            runCatching { Uuid.parse(child.jsonObject.getValue("childId").jsonPrimitive.content) }.getOrNull() == childUuid
        } ?: return
        if ("parents" !in link.jsonObject) throw unreadable()
    }

    private inline fun <reified T> before(entry: AuditRecord): T = decode(entry.beforeJson)

    private inline fun <reified T> after(entry: AuditRecord): T = decode(entry.afterJson)

    private inline fun <reified T> decode(text: String?): T {
        if (text == null) throw unreadable()
        return try {
            snapshots.decodeFromString<T>(text)
        } catch (_: SerializationException) {
            throw unreadable()
        } catch (_: IllegalArgumentException) {
            throw unreadable()
        }
    }

    private fun entityUuid(raw: String): Uuid = runCatching { Uuid.parse(raw) }.getOrElse { throw unreadable() }

    private fun versionParam(version: Long): List<String> = listOf(version.toString())

    fun notRevertible() = ConflictException("This change can't be reverted")

    private fun unreadable() = ConflictException("This change's stored record can't be read, so it can't be reverted")
}

/**
 * FT-140: a snapshot's date as a write takes it. Snapshots are immutable and may predate ISO
 * storage, holding the old written form ("abt 1890"), which [DateText.toIso] converts; a
 * stored ISO value passes through. One that can't be read is passed on as it is: the entry's
 * revert is unavailable then ([com.moxietech.family_tree.activity.ActivityRules.unreadableDate]),
 * so this is never reached for it.
 */
private fun GedcomDateDto?.snapshotDate(): String? = this?.valueOrNull()?.let { DateText.toIso(it) ?: it }
