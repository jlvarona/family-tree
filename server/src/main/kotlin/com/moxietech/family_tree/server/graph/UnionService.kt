package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.CreateUnionWithChildRequest
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.domain.Union
import com.moxietech.family_tree.domain.UnionChild
import com.moxietech.family_tree.domain.UnionId
import com.moxietech.family_tree.domain.UnionEndReason
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.relationships.ParentRelations
import com.moxietech.family_tree.relationships.RelationshipProblem
import com.moxietech.family_tree.relationships.UnionKinds
import com.moxietech.family_tree.server.collaboration.ChangeProposalRepository
import com.moxietech.family_tree.server.collaboration.ChangeProposalViews
import com.moxietech.family_tree.server.errors.ForbiddenException
import com.moxietech.family_tree.server.graph.RelationshipChecks.toException
import com.moxietech.family_tree.server.graph.RelationshipChecks.toStored
import kotlinx.serialization.json.JsonPrimitive
import com.moxietech.family_tree.server.collaboration.AuditJson
import com.moxietech.family_tree.server.collaboration.AuditLogRepository
import com.moxietech.family_tree.server.config.DatabaseDispatcher
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.errors.NotFoundException
import com.moxietech.family_tree.server.errors.ValidationException
import com.moxietech.family_tree.server.errors.parseOptionalUuidField
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.errors.parseVersionParam
import com.moxietech.family_tree.server.errors.referenced
import com.moxietech.family_tree.server.errors.requireValid
import com.moxietech.family_tree.server.errors.staleVersion
import com.moxietech.family_tree.server.permissions.GraphGeneration
import com.moxietech.family_tree.server.permissions.ReadAccess
import com.moxietech.family_tree.server.permissions.WriteAccess
import com.moxietech.family_tree.server.permissions.WriteScope
import com.moxietech.family_tree.server.permissions.WriteMode
import com.moxietech.family_tree.server.permissions.WriteOutcome
import com.moxietech.family_tree.server.permissions.ProposalDraft
import com.moxietech.family_tree.server.permissions.applied
import com.moxietech.family_tree.server.collaboration.ProposalPayloads
import com.moxietech.family_tree.proposals.ProposalOperation
import com.moxietech.family_tree.domain.GedcomDate
import kotlinx.serialization.json.JsonObject
import com.moxietech.family_tree.server.trees.TreeService
import com.moxietech.family_tree.validation.Validation
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.postgresql.util.PSQLException
import java.sql.Connection
import java.sql.SQLException
import kotlin.uuid.Uuid

object UnionService {

    /**
     * FT-012: the caller needs live access to at least one partner, and the new union
     * must not let them edit anyone they couldn't before ([WriteScope.requireNoGainedReach]),
     * both decided in the write's transaction.
     */
    suspend fun createUnion(treeId: TreeId, callerAccountId: AccountId, request: CreateUnionRequest): UnionDto =
        createUnionOutcome(treeId, callerAccountId, request, WriteMode.DIRECT).applied()

    /** [createUnion], or (FT-014, [WriteMode.PROPOSE]) a proposal. */
    internal suspend fun createUnionOutcome(
        treeId: TreeId,
        callerAccountId: AccountId,
        request: CreateUnionRequest,
        mode: WriteMode,
    ): WriteOutcome<UnionDto> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val valid = validUnion(request)
        val requestId = WriteRequests.requestUuid(request.requestId)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                // Waits for a person merge in this tree, so a retired partner is a 404 (FT-007).
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
                retrySafe(scope, treeUuid, requestId, WriteRequestOperation.CREATE_UNION, null, ProposalPayloads.of(request)) {
                    createUnionIn(scope, treeUuid, request.copy(requestId = null), valid)
                }
            }
        }
    }

    /**
     * FT-113: [write] once per [requestId] (none: always). A repeated delivery of the same
     * request returns what the first one created, shaped for the caller now, with no new
     * audit entry; a delivery with another body is a `409`.
     */
    private fun retrySafe(
        scope: WriteScope,
        treeUuid: Uuid,
        requestId: Uuid?,
        operation: WriteRequestOperation,
        target: String?,
        body: JsonObject,
        write: () -> WriteOutcome<UnionDto>,
    ): WriteOutcome<UnionDto> {
        if (requestId == null) return write()
        val caller = Uuid.parse(scope.caller.value)
        when (val claim = WriteRequests.claim(treeUuid, caller, requestId, operation, WriteRequests.fingerprint(operation, target, body))) {
            is WriteRequests.Claim.Replay -> return replay(scope, treeUuid, claim)
            WriteRequests.Claim.Fresh -> Unit
        }
        val outcome = write()
        when (outcome) {
            is WriteOutcome.Applied -> {
                val unionUuid = Uuid.parse(outcome.value.id)
                val childUuid = if (operation == WriteRequestOperation.CREATE_UNION) null else body.childUuid()
                WriteRequests.record(treeUuid, caller, requestId, unionUuid, childUuid, null)
            }
            is WriteOutcome.Proposed -> WriteRequests.record(treeUuid, caller, requestId, null, null, Uuid.parse(outcome.proposal.id))
        }
        return outcome
    }

    private fun JsonObject.childUuid(): Uuid = Uuid.parse((getValue("childId") as JsonPrimitive).content)

    /** What a request created, as it is now: the union (and the link), or the queued proposal. */
    private fun replay(scope: WriteScope, treeUuid: Uuid, claim: WriteRequests.Claim.Replay): WriteOutcome<UnionDto> {
        claim.proposalId?.let { id ->
            val record = ChangeProposalRepository.find(treeUuid, id) ?: throw WriteRequests.alreadyApplied()
            return WriteOutcome.Proposed(ChangeProposalViews.forProposer(record))
        }
        val unionUuid = claim.unionId ?: throw WriteRequests.alreadyApplied()
        val union = UnionRepository.findById(treeUuid, unionUuid) ?: throw WriteRequests.alreadyApplied()
        val children = UnionRepository.childrenOf(treeUuid, unionUuid)
        if (claim.childId != null && children.none { it.childId.value == claim.childId.toString() }) throw WriteRequests.alreadyApplied()
        return WriteOutcome.Applied(projectForCaller(scope, treeUuid, union, children))
    }

    /** The union create inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun createUnionIn(
        scope: WriteScope,
        treeUuid: Uuid,
        request: CreateUnionRequest,
        valid: ValidUnion = validUnion(request),
        /** FT-016: restoring a deleted union keeps its ID and continues its version. */
        restore: Restore? = null,
    ): WriteOutcome<UnionDto> {
        TreeScopedLookups.requirePerson(treeUuid, valid.partner1)
        valid.partner2?.let { TreeScopedLookups.requirePerson(treeUuid, it) }
        scope.requireRelationship(valid.partners)
        return scope.tentatively({ ProposalDraft(ProposalOperation.CREATE_UNION, null, null, ProposalPayloads.of(request)) }) {
            val union = UnionRepository.insert(
                treeId = treeUuid,
                partner1Id = valid.partner1,
                partner2Id = valid.partner2,
                type = valid.type,
                startDate = valid.startDate,
                endDate = valid.endDate,
                endReason = valid.endReason,
                id = restore?.id ?: Uuid.random(),
                version = restore?.version ?: 1,
            )
            // New partners change branches that include partners (FT-010).
            GraphGeneration.advance(treeUuid)
            scope.requireNoGainedReach()
            val dto = union.toDto(children = emptyList())
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "Union",
                entityId = union.id.value,
                action = AuditAction.CREATE,
                beforeJson = null,
                afterJson = AuditJson.encodeToString(dto),
            )
            projectForCaller(scope, treeUuid, union, emptyList())
        }
    }

    /** A union's validated fields (create and update share the rules). */
    internal class ValidUnion(
        val partner1: Uuid,
        val partner2: Uuid?,
        val type: UnionType,
        val startDate: GedcomDate?,
        val endDate: GedcomDate?,
        val endReason: UnionEndReason?,
    ) {
        val partners: List<Uuid> get() = listOfNotNull(partner1, partner2)
    }

    private fun validUnion(request: CreateUnionRequest): ValidUnion =
        validUnion(request.partner1Id, request.partner2Id, request.type, request.startDate, request.endDate, request.endReason)

    private fun validUnion(
        partner1Id: String,
        partner2Id: String?,
        rawType: String,
        start: String?,
        end: String?,
        rawEndReason: String?,
    ): ValidUnion {
        val partner1Uuid = parseUuidField("partner1Id", partner1Id)
        val partner2Uuid = parseOptionalUuidField("partner2Id", partner2Id)
        // Compare parsed IDs, so two spellings of one UUID count as the same person (FT-070).
        if (partner1Uuid == partner2Uuid) throw samePartners()
        val kind = unionKind(rawType, rawEndReason)
        val startDate = DateFields.parse("startDate", start)
        val endDate = DateFields.parse("endDate", end)
        Validation.validateDateOrder(startDate, endDate).requireValid()
        return ValidUnion(partner1Uuid, partner2Uuid, kind.type, startDate, endDate, kind.endReason)
    }

    /** FT-113: the type and end reason, the former `DIVORCED` read as a marriage ended in divorce. */
    private fun unionKind(rawType: String, rawEndReason: String?): UnionKinds.Parsed {
        val errors = mutableListOf<String>()
        return UnionKinds.parse(rawType, rawEndReason, errors) ?: throw ValidationException(errors)
    }

    private fun samePartners() = ValidationException(listOf("A union's two partners must be different people"), ApiErrorCodes.SAME_PERSON)

    /** FT-012: the caller needs live access to a partner or the child, and no gained reach. */
    suspend fun addChild(
        treeId: TreeId,
        unionId: UnionId,
        callerAccountId: AccountId,
        request: AddUnionChildRequest,
    ): UnionDto = addChildOutcome(treeId, unionId, callerAccountId, request, WriteMode.DIRECT).applied()

    /** [addChild], or (FT-014) a proposal. */
    internal suspend fun addChildOutcome(
        treeId: TreeId,
        unionId: UnionId,
        callerAccountId: AccountId,
        request: AddUnionChildRequest,
        mode: WriteMode,
    ): WriteOutcome<UnionDto> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        RelationshipChecks.requireKnownRelations(request.parents)
        val unionUuid = parseUuidField("unionId", unionId.value)
        val requestId = WriteRequests.requestUuid(request.requestId)
        // The duplicate check runs after the transaction has rolled back, so the 409
        // is never produced inside the failed write (FT-070).
        return duplicateChildAsConflict(unionUuid) {
            withContext(DatabaseDispatcher) {
                transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                    val treeUuid = Uuid.parse(treeId.value)
                    // A new child link is an ancestry edge: serialized with person merges (FT-007).
                    val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
                    val body = ProposalPayloads.json.encodeToJsonElement(AddUnionChildRequest.serializer(), request) as JsonObject
                    retrySafe(scope, treeUuid, requestId, WriteRequestOperation.ADD_CHILD, unionUuid.toString(), body) {
                        addChildIn(scope, treeUuid, unionUuid, request.copy(requestId = null))
                    }
                }
            }
        }
    }

    /**
     * FT-113: a new family and [CreateUnionWithChildRequest.childId]'s link to it in one READ
     * COMMITTED transaction, through the same union and child-link bodies (locks, checks,
     * generation, one audit entry each), so either both are saved or neither is. FT-122: when
     * either part needs review ([WriteMode.PROPOSE]) both are queued as one
     * [ProposalOperation.CREATE_UNION_WITH_CHILD] proposal, approved or rejected as a whole.
     * With proposals off, the usual `403` refusals apply.
     */
    internal suspend fun createUnionWithChildOutcome(
        treeId: TreeId,
        callerAccountId: AccountId,
        request: CreateUnionWithChildRequest,
        mode: WriteMode,
    ): WriteOutcome<UnionDto> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val valid = validUnion(request.union)
        RelationshipChecks.requireKnownRelations(request.parents)
        val childUuid = parseUuidField("childId", request.childId)
        if (childUuid in valid.partners) throw RelationshipProblem.SAME_PERSON.toException()
        val requestId = WriteRequests.requestUuid(request.requestId)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
                val body = ProposalPayloads.json.encodeToJsonElement(CreateUnionWithChildRequest.serializer(), request) as JsonObject
                retrySafe(scope, treeUuid, requestId, WriteRequestOperation.CREATE_UNION_WITH_CHILD, null, body) {
                    createUnionWithChildIn(scope, treeUuid, request.copy(requestId = null), valid, childUuid)
                }
            }
        }
    }

    /**
     * FT-122: the one-step save inside a write transaction [scope] began: live, queued as one
     * proposal ([WriteScope.together]) or an approved proposal's replay in
     * [WriteMode.REVIEW], where each part's reviewer and proposer-exposure checks apply and a
     * part that fails rolls both back.
     */
    internal fun createUnionWithChildIn(scope: WriteScope, treeUuid: Uuid, request: CreateUnionWithChildRequest): WriteOutcome<UnionDto> {
        val valid = validUnion(request.union)
        RelationshipChecks.requireKnownRelations(request.parents)
        val childUuid = parseUuidField("childId", request.childId)
        return createUnionWithChildIn(scope, treeUuid, request, valid, childUuid)
    }

    private fun createUnionWithChildIn(
        scope: WriteScope,
        treeUuid: Uuid,
        request: CreateUnionWithChildRequest,
        valid: ValidUnion,
        childUuid: Uuid,
    ): WriteOutcome<UnionDto> {
        if (childUuid in valid.partners) throw RelationshipProblem.SAME_PERSON.toException()
        return scope.together({
            ProposalDraft(ProposalOperation.CREATE_UNION_WITH_CHILD, null, null, ProposalPayloads.of(request))
        }) {
            val union = createUnionIn(scope, treeUuid, request.union, valid).applied()
            addChildIn(scope, treeUuid, Uuid.parse(union.id), request.child).applied()
        }
    }

    /** FT-070: a duplicate child link, detected after the rollback, is a 409. */
    internal inline fun <T> duplicateChildAsConflict(unionUuid: Uuid, block: () -> T): T = try {
        block()
    } catch (e: SQLException) {
        if (e.isDuplicateUnionChild()) {
            throw ConflictException("This person is already a child of union $unionUuid", ApiErrorCodes.DUPLICATE_CHILD_LINK)
        }
        throw e
    }

    /** The child-link create inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun addChildIn(scope: WriteScope, treeUuid: Uuid, unionUuid: Uuid, request: AddUnionChildRequest): WriteOutcome<UnionDto> {
        RelationshipChecks.requireKnownRelations(request.parents)
        // Resolve the union before parsing the body's child ID: a missing union
        // stays a 404 even when childId is malformed (PR #3).
        val union = TreeScopedLookups.requireUnion(treeUuid, unionUuid)
        val childUuid = parseUuidField("childId", request.childId)
        TreeScopedLookups.requirePerson(treeUuid, childUuid)
        scope.requireRelationship(union.partnerUuids() + childUuid)
        // FT-014: a link that already exists would be the FT-070 409 on insert; a proposal for
        // it is refused the same way rather than queued.
        if (UnionRepository.findChild(treeUuid, unionUuid, childUuid) != null) {
            throw ConflictException("This person is already a child of union $unionUuid", ApiErrorCodes.DUPLICATE_CHILD_LINK)
        }
        // FT-112: each relationship names a partner of this family (read once the branch allows it),
        // as the partners are under the relationships lock, so none leaves before this commits.
        val partners = RelationshipChecks.lockedPartners(treeUuid, unionUuid, union.partnerUuids())
        val link = RelationshipChecks.readParents(partners, request.parents)
        // FT-113: the same person twice, a cycle, or a third biological parent unconfirmed.
        RelationshipChecks.requireChildLink(scope, treeUuid, unionUuid, childUuid, link, request.confirmBiologicalParents)
        return scope.tentatively({
            ProposalDraft(ProposalOperation.ADD_CHILD, unionUuid.toString(), null, ProposalPayloads.of(request))
        }) {
            UnionRepository.addChild(
                treeId = treeUuid,
                unionId = unionUuid,
                childId = childUuid,
                parents = link.toStored(),
            )
            GraphGeneration.advance(treeUuid)
            // Attaching an existing person (and their descendants) below a union is how a
            // member could pull people into their branch: refused unless nobody new.
            scope.requireNoGainedReach()
            val children = UnionRepository.childrenOf(treeUuid, unionUuid)
            val dto = union.toDto(children)
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "UnionChild",
                entityId = "$unionUuid:$childUuid",
                action = AuditAction.CREATE,
                beforeJson = null,
                afterJson = AuditJson.encodeToString(dto),
            )
            projectForCaller(scope, treeUuid, union, children)
        }
    }

    /**
     * FT-001: replaces a union's fields with the same validation as
     * [createUnion]. The union is resolved inside [treeId] before the body's
     * partner IDs are parsed, so a missing union stays a 404 (as in [addChild]);
     * both partners must be in the same tree. A version that is no longer the
     * stored one is a 409 that changes neither the union nor the audit log.
     * Child links keep their own versions: the audit's before and after carry the
     * same child list, read once in this transaction.
     *
     * FT-012: the caller needs live access to a partner of the stored union and to a
     * partner of the replacement, and the change must not widen their reach (a partner
     * swap can pull a person into a branch that includes partners).
     */
    suspend fun updateUnion(
        treeId: TreeId,
        unionId: UnionId,
        callerAccountId: AccountId,
        request: UpdateUnionRequest,
    ): UnionDto = updateUnionOutcome(treeId, unionId, callerAccountId, request, WriteMode.DIRECT).applied()

    /** [updateUnion], or (FT-014) a proposal. */
    internal suspend fun updateUnionOutcome(
        treeId: TreeId,
        unionId: UnionId,
        callerAccountId: AccountId,
        request: UpdateUnionRequest,
        mode: WriteMode,
    ): WriteOutcome<UnionDto> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val unionUuid = parseUuidField("unionId", unionId.value)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                // Taken before the union's row lock, in the same order as a merge (FT-007).
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
                updateUnionIn(scope, treeUuid, unionUuid, request)
            }
        }
    }

    /** The union update inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun updateUnionIn(scope: WriteScope, treeUuid: Uuid, unionUuid: Uuid, request: UpdateUnionRequest): WriteOutcome<UnionDto> {
        val before = TreeScopedLookups.requireUnion(treeUuid, unionUuid)
        // The stored union, from this transaction, before anything in the body counts
        // (FT-012): a caller outside the branch learns nothing about the body's values.
        scope.requireRelationship(before.partnerUuids())
        val kind = unionKind(request.type, request.endReason)
        val startDate = DateFields.parse("startDate", request.startDate)
        val endDate = DateFields.parse("endDate", request.endDate)
        Validation.validateDateOrder(startDate, endDate).requireValid()
        val partner1Uuid = parseUuidField("partner1Id", request.partner1Id)
        val partner2Uuid = parseOptionalUuidField("partner2Id", request.partner2Id)
        if (partner1Uuid == partner2Uuid) throw samePartners()
        TreeScopedLookups.requirePerson(treeUuid, partner1Uuid)
        partner2Uuid?.let { TreeScopedLookups.requirePerson(treeUuid, it) }
        scope.requireRelationship(listOfNotNull(partner1Uuid, partner2Uuid))
        // FT-013: the union keeps its ID, events, citations and scans; taking a hidden
        // partner out of it would let them be read through the remaining partners.
        scope.requireNoHiddenSubjectRemoved(
            before.partnerUuids().map { TreeScopedLookups.requirePerson(treeUuid, it) },
            listOfNotNull(partner1Uuid, partner2Uuid),
        )
        if (before.version != request.version) throw staleVersion("Union", before.id.value)
        // FT-113: new partners must not be the family's children or below them, nor give a
        // biological child a third biological parent unless confirmed.
        val partners = listOfNotNull(partner1Uuid, partner2Uuid)
        // FT-112: and a partner with a relationship recorded to a child never leaves.
        if (partners.toSet() != before.partnerUuids().toSet()) RelationshipChecks.requirePartners(treeUuid, unionUuid, partners)
        return scope.tentatively({
            ProposalDraft(ProposalOperation.UPDATE_UNION, unionUuid.toString(), before.version, ProposalPayloads.of(request))
        }) {
            val after = UnionRepository.update(
                treeId = treeUuid,
                id = unionUuid,
                expectedVersion = request.version,
                partner1Id = partner1Uuid,
                partner2Id = partner2Uuid,
                type = kind.type,
                startDate = startDate,
                endDate = endDate,
                endReason = kind.endReason,
            ) ?: throw staleVersion("Union", before.id.value)
            // Partners can change (FT-010).
            GraphGeneration.advance(treeUuid)
            scope.requireNoGainedReach()
            val children = UnionRepository.childrenOf(treeUuid, unionUuid)
            val dto = after.toDto(children)
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "Union",
                entityId = after.id.value,
                action = AuditAction.UPDATE,
                beforeJson = AuditJson.encodeToString(before.toDto(children)),
                afterJson = AuditJson.encodeToString(dto),
            )
            projectForCaller(scope, treeUuid, after, children)
        }
    }

    /**
     * FT-001: changes how [childId] belongs to [unionId] (FT-112: its relationship to each parent). FT-012: the
     * caller needs live access to a partner or the child. The union and child are the link's identity, taken from the path and
     * resolved inside [treeId]; a link that doesn't exist there is a 404. A
     * version that is no longer the link's stored one is a 409 that changes
     * neither the link nor the audit log. Audited as "UnionChild" with the same
     * entity ID and union-shaped snapshots as the link's creation.
     */
    suspend fun updateChild(
        treeId: TreeId,
        unionId: UnionId,
        childId: PersonId,
        callerAccountId: AccountId,
        request: UpdateUnionChildRequest,
    ): UnionDto = updateChildOutcome(treeId, unionId, childId, callerAccountId, request, WriteMode.DIRECT).applied()

    /** [updateChild], or (FT-014) a proposal. */
    internal suspend fun updateChildOutcome(
        treeId: TreeId,
        unionId: UnionId,
        childId: PersonId,
        callerAccountId: AccountId,
        request: UpdateUnionChildRequest,
        mode: WriteMode,
    ): WriteOutcome<UnionDto> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val unionUuid = parseUuidField("unionId", unionId.value)
        val childUuid = parseUuidField("childId", childId.value)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                // Not for a merge (that holds its links already) but for a grant-scope
                // rebuild, which must not run while the edge changes (FT-010).
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
                updateChildIn(scope, treeUuid, unionUuid, childUuid, request)
            }
        }
    }

    /** The child-link update inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun updateChildIn(
        scope: WriteScope,
        treeUuid: Uuid,
        unionUuid: Uuid,
        childUuid: Uuid,
        request: UpdateUnionChildRequest,
    ): WriteOutcome<UnionDto> {
        val union = TreeScopedLookups.requireUnion(treeUuid, unionUuid)
        val link = UnionRepository.findChild(treeUuid, unionUuid, childUuid)
            ?: throw NotFoundException("No child $childUuid in union $unionUuid")
        scope.requireRelationship(union.partnerUuids() + childUuid)
        // FT-012: the body's relationships only once the branch allows the change.
        RelationshipChecks.requireKnownRelations(request.parents)
        val entityId = "$unionUuid:$childUuid"
        if (link.version != request.version) throw staleVersion("Child link", entityId)
        val partners = RelationshipChecks.lockedPartners(treeUuid, unionUuid, union.partnerUuids())
        val relationships = RelationshipChecks.readParents(partners, request.parents)
        // FT-113: becoming biological to a parent can give the child a third biological parent.
        RelationshipChecks.requireChildLink(
            scope, treeUuid, unionUuid, childUuid, relationships, request.confirmBiologicalParents, previous = ParentRelations.linkOf(link),
        )
        return scope.tentatively({
            ProposalDraft(ProposalOperation.UPDATE_CHILD, entityId, link.version, ProposalPayloads.of(request))
        }) {
            if (!UnionRepository.updateChild(treeUuid, unionUuid, childUuid, request.version, relationships.toStored())) {
                throw staleVersion("Child link", entityId)
            }
            // Every relation counts today, but the relationships are part of the edge (FT-010).
            GraphGeneration.advance(treeUuid)
            // Every relation counts in a branch, so this can't widen anyone's reach;
            // checked anyway so a future relation rule can't skip it.
            scope.requireNoGainedReach()
            val updated = UnionRepository.findChild(treeUuid, unionUuid, childUuid)
                ?: error("Child link $entityId was just updated but cannot be read back")
            // One read of the sibling links, taken after this link's row lock is held,
            // with only the targeted link swapped between its original and updated value.
            // Two separate reads could straddle a sibling's commit and attribute that
            // sibling's change to this entry (FT-001 review).
            val siblings = UnionRepository.childrenOf(treeUuid, unionUuid)
            fun withLink(value: UnionChild) = siblings.map { if (it.childId == value.childId) value else it }
            val dto = union.toDto(withLink(updated))
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "UnionChild",
                entityId = entityId,
                action = AuditAction.UPDATE,
                beforeJson = AuditJson.encodeToString(union.toDto(withLink(link))),
                afterJson = AuditJson.encodeToString(dto),
            )
            projectForCaller(scope, treeUuid, union, withLink(updated))
        }
    }

    /**
     * FT-001: deletes a union with no child links, events or citations at the
     * current [version] (see [RecordDeletion]). FT-012: the caller needs live access
     * to a partner, and the removal must not widen their reach. The audit's before
     * is the union with its (necessarily empty) child list.
     */
    suspend fun deleteUnion(treeId: TreeId, unionId: UnionId, callerAccountId: AccountId, version: List<String>?) {
        deleteUnionOutcome(treeId, unionId, callerAccountId, version, WriteMode.DIRECT).applied()
    }

    /** [deleteUnion], or (FT-014) a proposal. */
    internal suspend fun deleteUnionOutcome(
        treeId: TreeId,
        unionId: UnionId,
        callerAccountId: AccountId,
        version: List<String>?,
        mode: WriteMode,
    ): WriteOutcome<Unit> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val unionUuid = parseUuidField("unionId", unionId.value)
        val treeUuid = Uuid.parse(treeId.value)
        return RecordDeletion.guarded("Union", unionUuid.toString(), RecordDeletion.UNION_FOREIGN_KEYS) {
            val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
            deleteUnionIn(scope, treeUuid, unionUuid, version)
        }
    }

    /** The union delete inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun deleteUnionIn(scope: WriteScope, treeUuid: Uuid, unionUuid: Uuid, version: List<String>?): WriteOutcome<Unit> {
        val before = TreeScopedLookups.requireUnion(treeUuid, unionUuid)
        scope.requireRelationship(before.partnerUuids())
        // FT-012: the version is checked only once the branch allows the delete.
        val expected = parseVersionParam(version)
        if (before.version != expected) throw staleVersion("Union", before.id.value)
        return scope.tentatively({
            ProposalDraft(ProposalOperation.DELETE_UNION, unionUuid.toString(), before.version, JsonObject(emptyMap()))
        }) {
            // FT-014 review fix: only on the authorized path; a union's events and citations
            // can be hidden from a proposer, so a queued delete never reports them.
            if (RecordDeletion.unionIsReferenced(treeUuid, unionUuid)) throw referenced("Union", before.id.value)
            if (UnionRepository.delete(treeUuid, unionUuid, expected) == 0) throw staleVersion("Union", before.id.value)
            if (RecordDeletion.isCited(treeUuid, RecordDeletion.UNION, unionUuid)) throw referenced("Union", before.id.value)
            // FT-113: a request that created this union never replays it again.
            WriteRequests.forgetUnion(treeUuid, unionUuid)
            GraphGeneration.advance(treeUuid)
            // Removing a link only shrinks branches, but it can leave a person the caller
            // created without relationships, which would make them the caller's again.
            scope.requireNoGainedReach()
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "Union",
                entityId = before.id.value,
                action = AuditAction.DELETE,
                beforeJson = AuditJson.encodeToString(before.toDto(emptyList())),
                afterJson = null,
            )
        }
    }

    /**
     * FT-001: removes one child link at the link's current [version]. FT-012: the
     * caller needs live access to a partner or the child, and no gained reach.
     * Nothing references a link, so only a missing or stale link
     * fails. Audited as "UnionChild" with a union-shaped before: one read of the
     * remaining links, taken after the DELETE, plus the removed link as it was.
     */
    suspend fun deleteChild(
        treeId: TreeId,
        unionId: UnionId,
        childId: PersonId,
        callerAccountId: AccountId,
        version: List<String>?,
    ) {
        deleteChildOutcome(treeId, unionId, childId, callerAccountId, version, WriteMode.DIRECT).applied()
    }

    /** [deleteChild], or (FT-014) a proposal. */
    internal suspend fun deleteChildOutcome(
        treeId: TreeId,
        unionId: UnionId,
        childId: PersonId,
        callerAccountId: AccountId,
        version: List<String>?,
        mode: WriteMode,
    ): WriteOutcome<Unit> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val unionUuid = parseUuidField("unionId", unionId.value)
        val childUuid = parseUuidField("childId", childId.value)
        val treeUuid = Uuid.parse(treeId.value)
        return RecordDeletion.guarded("Child link", "$unionUuid:$childUuid", emptySet()) {
            val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
            deleteChildIn(scope, treeUuid, unionUuid, childUuid, version)
        }
    }

    /** The child-link delete inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun deleteChildIn(
        scope: WriteScope,
        treeUuid: Uuid,
        unionUuid: Uuid,
        childUuid: Uuid,
        version: List<String>?,
    ): WriteOutcome<Unit> {
        val entityId = "$unionUuid:$childUuid"
        val union = TreeScopedLookups.requireUnion(treeUuid, unionUuid)
        val link = UnionRepository.findChild(treeUuid, unionUuid, childUuid)
            ?: throw NotFoundException("No child $childUuid in union $unionUuid")
        scope.requireRelationship(union.partnerUuids() + childUuid)
        // FT-012: the version is checked only once the branch allows the delete.
        val expected = parseVersionParam(version)
        if (link.version != expected) throw staleVersion("Child link", entityId)
        return scope.tentatively({
            ProposalDraft(ProposalOperation.DELETE_CHILD, entityId, link.version, JsonObject(emptyMap()))
        }) {
            if (UnionRepository.deleteChild(treeUuid, unionUuid, childUuid, expected) == 0) {
                throw staleVersion("Child link", entityId)
            }
            // FT-113: a request that created this link never replays it, nor a later one of the same key.
            WriteRequests.forgetChildLink(treeUuid, unionUuid, childUuid)
            GraphGeneration.advance(treeUuid)
            scope.requireNoGainedReach()
            val remaining = UnionRepository.childrenOf(treeUuid, unionUuid)
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "UnionChild",
                entityId = entityId,
                action = AuditAction.DELETE,
                beforeJson = AuditJson.encodeToString(union.toDto(remaining + link)),
                afterJson = null,
            )
        }
    }

    /**
     * One snapshot for the membership check, the caller's grant scopes (FT-013), people
     * and unions, so a living partner committed between the queries can't be missing
     * from the hidden set (FT-004 review).
     */
    suspend fun listUnions(treeId: TreeId, callerAccountId: AccountId): List<UnionDto> =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            val treeUuid = Uuid.parse(tree.id.value)
            val hidden = policy.hiddenIds(PersonRepository.listByTree(treeUuid))
            UnionRepository.listByTree(treeUuid).map { union ->
                policy.project(union, UnionRepository.childrenOf(treeUuid, Uuid.parse(union.id.value)), hidden)
            }
        }
}

/** The union's partners as UUIDs (one or two). */
internal fun Union.partnerUuids(): List<Uuid> = listOfNotNull(partner1Id, partner2Id).map { Uuid.parse(it.value) }

/**
 * FT-012: a union write's response, shaped by [ViewerPolicy] like a read now that
 * members other than the owner write: a union with a partner hidden from the caller
 * keeps its type and links but not its dates (FT-066). The owner's response is the
 * union as stored. Call inside the write's transaction, after the change: since FT-013
 * the caller's grant scopes are read as the graph now is ([WriteScope.viewer]).
 */
private fun projectForCaller(scope: WriteScope, treeUuid: Uuid, union: Union, children: List<UnionChild>): UnionDto {
    if (scope.isOwner) return union.toDto(children)
    val policy = scope.viewer()
    val partners = union.partnerUuids().mapNotNull { PersonRepository.findById(treeUuid, it) }
    return policy.project(union, children, policy.hiddenIds(partners))
}

private const val UNIQUE_VIOLATION = "23505"
private const val UNION_CHILD_PRIMARY_KEY = "union_child_pkey"

/**
 * True only for PostgreSQL's unique violation on `union_child`'s primary key
 * (union_id, child_id); every other database error keeps propagating as a 500.
 */
internal fun SQLException.isDuplicateUnionChild(): Boolean =
    generateSequence<Throwable>(this) { it.cause }
        .filterIsInstance<PSQLException>()
        .any { it.sqlState == UNIQUE_VIOLATION && it.serverErrorMessage?.constraint == UNION_CHILD_PRIMARY_KEY }
