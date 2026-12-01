package com.moxietech.family_tree.server.sources

import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.CreateCitationRequest
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.domain.Confidence
import com.moxietech.family_tree.domain.Person
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.domain.Union
import com.moxietech.family_tree.media.MediaPurpose
import com.moxietech.family_tree.server.collaboration.AuditJson
import com.moxietech.family_tree.server.collaboration.AuditLogRepository
import com.moxietech.family_tree.server.config.DatabaseDispatcher
import com.moxietech.family_tree.server.errors.NotFoundException
import com.moxietech.family_tree.server.errors.ValidationException
import com.moxietech.family_tree.server.errors.parseOptionalUuidField
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.graph.TreeScopedLookups
import com.moxietech.family_tree.server.graph.ViewerPolicy
import com.moxietech.family_tree.server.media.MediaAttachments
import com.moxietech.family_tree.server.media.mediaInUse
import com.moxietech.family_tree.server.permissions.ReadAccess
import com.moxietech.family_tree.server.permissions.WriteAccess
import com.moxietech.family_tree.server.permissions.WriteMode
import com.moxietech.family_tree.server.permissions.WriteOutcome
import com.moxietech.family_tree.server.permissions.WriteScope
import com.moxietech.family_tree.server.permissions.ProposalDraft
import com.moxietech.family_tree.server.permissions.applied
import com.moxietech.family_tree.server.collaboration.ProposalPayloads
import com.moxietech.family_tree.proposals.ProposalOperation
import com.moxietech.family_tree.server.trees.TreeService
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection
import kotlin.uuid.Uuid

/** FT-002: 400 for a confidence outside [Confidence]'s levels. */
const val CITATION_CONFIDENCE_MESSAGE = "Citation confidence must be 0, 1, 2 or 3"

/**
 * FT-002 citation routes. A citation ties one person, event or union to a source.
 *
 * Writes are authorized per target since FT-012 ([createCitation]) and run in one
 * READ COMMITTED transaction that
 * follows the FT-001 lock contract: the source and the target are each locked
 * `FOR KEY SHARE`, filtered by ID and `tree_id`, before the insert, and the audit
 * entry is written in the same transaction. A row that is missing, in another
 * tree, or deleted by a delete that committed first is the same generic 404.
 *
 * FT-008: an optional `mediaId` (a scan of the source) must be a `READY`
 * `CITATION_SCAN` upload of the same tree, not yet on another citation. It is locked
 * `FOR UPDATE` after the source and target, and checked in the same transaction
 * (404 missing or foreign, 409 not verified, 400 another purpose, 409 in use).
 *
 * Reads are target-scoped and follow [ViewerPolicy.citationsOn]: the citations of a
 * fact are returned only when the caller can see every person the fact is about,
 * and an event whose people are hidden reads as missing (404).
 * There is deliberately no tree-wide citation listing.
 */
object CitationService {

    /**
     * FT-012: the caller needs live access to a person the target is about (the person,
     * a partner of the union, the event's person or a partner of its union), decided in
     * this transaction after the target is locked; an event the caller can't see is the
     * missing-event 404. Sources are tree-wide and may be cited by anyone who can write
     * the citation. Attaching a scan needs the owner or a whole-tree admin, checked
     * before the media is touched (an unattached image is the owner's only).
     */
    suspend fun createCitation(treeId: TreeId, callerAccountId: AccountId, request: CreateCitationRequest): CitationDto =
        createCitationOutcome(treeId, callerAccountId, request, WriteMode.DIRECT).applied()

    /**
     * [createCitation], or (FT-014) a proposal for a fact outside the caller's branches. A
     * scan is never proposed: attaching media stays a tree-wide operation (403).
     */
    internal suspend fun createCitationOutcome(
        treeId: TreeId,
        callerAccountId: AccountId,
        request: CreateCitationRequest,
        mode: WriteMode,
    ): WriteOutcome<CitationDto> {
        val tree = TreeService.getTreeForEditor(treeId, callerAccountId)
        val treeUuid = Uuid.parse(tree.id.value)
        validCitation(request)

        return withContext(DatabaseDispatcher) {
            // READ COMMITTED (stated, not assumed): a lock that waited for a delete must
            // re-read the row and find it gone, not fail with a serialization error.
            // Once the source lock is held, a source delete waits for this transaction,
            // so the insert's own foreign-key check on the source can't fail.
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                // FT-012 first: the owner takes no graph lock here, as before; anyone else
                // takes it exclusive, so the target's people and branches stay as decided.
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = false, mode = mode)
                createCitationIn(scope, treeUuid, request)
            }
        }
    }

    private class ValidCitation(val source: Uuid, val target: CitationTargetRef, val confidence: Confidence, val media: Uuid?)

    private fun validCitation(request: CreateCitationRequest): ValidCitation {
        val sourceUuid = parseUuidField("sourceId", request.sourceId)
        val kind = CitationTargetKind.parse(request.targetType)
            ?: throw ValidationException(listOf("Unknown citation target type '${request.targetType}'"))
        val target = CitationTargetRef(kind, parseUuidField("targetId", request.targetId))
        val confidence = Confidence.entries.firstOrNull { it.level == request.confidence }
            ?: throw ValidationException(listOf(CITATION_CONFIDENCE_MESSAGE))
        val mediaUuid = parseOptionalUuidField("mediaId", request.mediaId)
        return ValidCitation(sourceUuid, target, confidence, mediaUuid)
    }

    /** The citation create inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun createCitationIn(
        scope: WriteScope,
        treeUuid: Uuid,
        request: CreateCitationRequest,
        /** FT-016: restoring a deleted citation keeps its ID. */
        restoreId: Uuid? = null,
    ): WriteOutcome<CitationDto> {
        val valid = validCitation(request)
        val target = valid.target
        val sourceUuid = valid.source
        val mediaUuid = valid.media
        if (!CitationRepository.lockSource(treeUuid, sourceUuid)) {
            throw NotFoundException("No source with id $sourceUuid")
        }
        if (!CitationRepository.lockTarget(treeUuid, target)) throw target.kind.notFound(target.id)
        scope.requireFact(
            subjectsOf(treeUuid, target),
            missing = if (target.kind == CitationTargetKind.EVENT) ({ target.kind.notFound(target.id) }) else null,
        )
        if (mediaUuid != null) {
            scope.requireTreeWide()
            MediaAttachments.lockForAttaching(treeUuid, mediaUuid, MediaPurpose.CITATION_SCAN)
            if (CitationRepository.findByMedia(treeUuid, mediaUuid) != null) throw mediaInUse(mediaUuid)
        }
        return scope.tentatively({ ProposalDraft(ProposalOperation.CREATE_CITATION, null, null, ProposalPayloads.of(request)) }) {
            val citation = CitationRepository.insert(
                treeId = treeUuid,
                sourceId = sourceUuid,
                target = target,
                page = request.page,
                confidence = valid.confidence,
                note = request.note,
                mediaId = mediaUuid,
                id = restoreId ?: Uuid.random(),
            )
            val dto = citation.toDto()
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "Citation",
                entityId = citation.id.value,
                action = AuditAction.CREATE,
                beforeJson = null,
                afterJson = AuditJson.encodeToString(dto),
            )
            dto
        }
    }

    /**
     * The citations on one person, event or union, for any active member. The target
     * is resolved in the URL's tree (another tree's ID is the same 404 as a missing
     * one). The target, the people it is about and its citations are read in one
     * read-only REPEATABLE READ snapshot, so visibility is decided on the same data
     * the citations come from.
     *
     * A person or union the caller can't fully see still resolves (its placeholder or
     * links are visible, FT-066), so its list is just empty. An event whose people
     * the caller can't see is omitted from every other response, so here it is the
     * same 404 as a missing event: the route can't confirm a private event exists.
     */
    internal suspend fun listCitations(
        treeId: TreeId,
        kind: CitationTargetKind,
        rawTargetId: String,
        callerAccountId: AccountId,
    ): List<CitationDto> = ReadAccess.read(treeId, callerAccountId) { tree, policy ->
        // FT-013: the membership check and the caller's grant scopes share the snapshot.
        val treeUuid = Uuid.parse(tree.id.value)
        val target = CitationTargetRef(kind, parseUuidField(kind.pathField, rawTargetId))
        val subjects = subjectsOf(treeUuid, target)
        if (target.kind == CitationTargetKind.EVENT && !policy.canSeeAll(subjects)) {
            throw target.kind.notFound(target.id)
        }
        policy.citationsOn(subjects) {
            CitationRepository.listByTarget(treeUuid, target).map { it.toDto() }
        }
    }

    /**
     * FT-016: removes a citation inside a write transaction [scope] began (a revert of the
     * citation's creation; there is no delete route). The caller needs live access to the
     * fact it cites, as for a create; a missing or foreign citation is a 404. Audited as a
     * deletion with the citation as it was. A scan it carried stays stored, unattached.
     */
    internal fun deleteCitationIn(scope: WriteScope, treeUuid: Uuid, citationUuid: Uuid) {
        val before = CitationRepository.findById(treeUuid, citationUuid)
            ?: throw NotFoundException("No citation with id $citationUuid")
        scope.requireFact(subjectsOf(treeUuid, CitationRepository.targetOf(before)))
        if (CitationRepository.delete(treeUuid, citationUuid) == 0) {
            throw NotFoundException("No citation with id $citationUuid")
        }
        AuditLogRepository.append(
            treeId = treeUuid,
            actorAccountId = Uuid.parse(scope.caller.value),
            entityType = "Citation",
            entityId = before.id.value,
            action = AuditAction.DELETE,
            beforeJson = AuditJson.encodeToString(before.toDto()),
            afterJson = null,
        )
    }

    /**
     * The people [target] is about; 404 when the target isn't in [treeId]. Also decides
     * who may read a citation's scan (FT-008, `MediaService`). Call inside a transaction.
     */
    internal fun subjectsOf(treeId: Uuid, target: CitationTargetRef): List<Person> = when (target.kind) {
        CitationTargetKind.PERSON -> listOf(TreeScopedLookups.requirePerson(treeId, target.id))
        CitationTargetKind.UNION -> partnersOf(treeId, TreeScopedLookups.requireUnion(treeId, target.id))
        CitationTargetKind.EVENT -> {
            val event = TreeScopedLookups.requireEvent(treeId, target.id)
            val personId = event.personId
            val unionId = event.unionId
            when {
                personId != null -> listOf(TreeScopedLookups.requirePerson(treeId, Uuid.parse(personId.value)))
                unionId != null -> partnersOf(treeId, TreeScopedLookups.requireUnion(treeId, Uuid.parse(unionId.value)))
                else -> error("Event ${event.id.value} has neither a person nor a union")
            }
        }
    }

    private fun partnersOf(treeId: Uuid, union: Union): List<Person> =
        listOfNotNull(union.partner1Id, union.partner2Id).map { TreeScopedLookups.requirePerson(treeId, Uuid.parse(it.value)) }
}
