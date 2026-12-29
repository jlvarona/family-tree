package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.BloodlineDto
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.CreatePersonResponse
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.CreateEventRequest
import com.moxietech.family_tree.api.LifeEventChange
import com.moxietech.family_tree.api.SavePersonRequest
import com.moxietech.family_tree.api.SavePersonResponse
import com.moxietech.family_tree.api.UpdateEventRequest
import com.moxietech.family_tree.domain.Event
import com.moxietech.family_tree.domain.EventType
import com.moxietech.family_tree.domain.GedcomDate
import com.moxietech.family_tree.life.LifeDate
import com.moxietech.family_tree.life.LifeDates
import com.moxietech.family_tree.life.LifeProblem
import com.moxietech.family_tree.server.collaboration.ChangeProposalRepository
import com.moxietech.family_tree.server.collaboration.ChangeProposalViews
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.errors.ForbiddenException
import com.moxietech.family_tree.server.errors.NotFoundException
import com.moxietech.family_tree.api.DuplicateCandidateDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.SetProfilePhotoRequest
import com.moxietech.family_tree.api.UpdatePersonRequest
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.AuditAction
import com.moxietech.family_tree.domain.Branch
import com.moxietech.family_tree.domain.BranchDirection
import com.moxietech.family_tree.domain.Person
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.media.MediaPurpose
import com.moxietech.family_tree.relationships.Bloodline
import com.moxietech.family_tree.server.collaboration.AuditJson
import com.moxietech.family_tree.server.collaboration.AuditLogRepository
import com.moxietech.family_tree.server.config.DatabaseDispatcher
import com.moxietech.family_tree.server.errors.ValidationException
import com.moxietech.family_tree.server.errors.parseDepthParam
import com.moxietech.family_tree.server.errors.parseOptionalUuidField
import com.moxietech.family_tree.server.errors.parsePartnersParam
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.media.MediaAttachments
import com.moxietech.family_tree.server.media.mediaInUse
import com.moxietech.family_tree.server.permissions.GrantScopeRepository
import com.moxietech.family_tree.server.permissions.GraphGeneration
import com.moxietech.family_tree.server.permissions.ReadAccess
import com.moxietech.family_tree.server.permissions.WriteAccess
import com.moxietech.family_tree.server.permissions.WriteMode
import com.moxietech.family_tree.server.permissions.WriteOutcome
import com.moxietech.family_tree.server.permissions.WriteScope
import com.moxietech.family_tree.server.permissions.ProposalDraft
import com.moxietech.family_tree.server.permissions.applied
import com.moxietech.family_tree.server.collaboration.ProposalPayloads
import com.moxietech.family_tree.proposals.ProposalOperation
import kotlinx.serialization.json.JsonObject
import com.moxietech.family_tree.server.errors.parseVersionParam
import com.moxietech.family_tree.server.errors.referenced
import com.moxietech.family_tree.server.errors.requireValid
import com.moxietech.family_tree.server.errors.staleVersion
import com.moxietech.family_tree.server.trees.TreeService
import com.moxietech.family_tree.validation.Validation
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection
import java.sql.SQLException
import kotlin.uuid.Uuid

/** V6: the deferred constraint keeping each media row the photo of at most one person. */
internal const val PROFILE_MEDIA_UNIQUE = "person_profile_media_id_key"

object PersonService {

    suspend fun createPerson(
        treeId: TreeId,
        callerAccountId: AccountId,
        request: CreatePersonRequest,
    ): Pair<Person, List<DuplicateCandidateDto>> = createPersonResult(treeId, callerAccountId, request).let { it.person to it.duplicates }

    /** What [createPerson] answers: [dto] is the response's person, shaped for the caller. */
    internal class CreatedPerson(val person: Person, val dto: PersonDto, val duplicates: List<DuplicateCandidateDto>)

    /** The `POST …/people` response. */
    suspend fun createPersonResponse(treeId: TreeId, callerAccountId: AccountId, request: CreatePersonRequest): CreatePersonResponse =
        createPersonResult(treeId, callerAccountId, request).let { CreatePersonResponse(it.dto, it.duplicates) }

    internal suspend fun createPersonResult(
        treeId: TreeId,
        callerAccountId: AccountId,
        request: CreatePersonRequest,
    ): CreatedPerson {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        Validation.validatePersonName(request.givenNames).requireValid()
        val sex = runCatching { Sex.valueOf(request.sex) }.getOrElse {
            throw ValidationException(listOf("Unknown sex '${request.sex}'"))
        }
        // FT-132: optional life dates, saved as the new person's BIRTH and DEATH events.
        val birth = DateFields.parse("birthDate", request.birthDate)
        val death = DateFields.parse("deathDate", request.deathDate)
        if (request.isLiving && death != null) throw deathWhileLiving()
        if (LifeDates.outOfOrder(birth?.value, death?.value)) throw lifeDatesOutOfOrder()
        val requestId = WriteRequests.requestUuid(request.requestId)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                // FT-012: any member who can contribute may add a person. It starts with no
                // relationship, created by the caller, so it is theirs to attach. The graph
                // lock (shared for the owner, exclusive otherwise) also excludes a grant-scope
                // rebuild while the person is added (FT-010).
                val scope = WriteAccess.begin(Uuid.parse(treeId.value), callerAccountId, ownerTakesSharedLock = true)
                val caller = Uuid.parse(callerAccountId.value)
                // FT-132: a repeated delivery returns the person it created (as it is now), never a second one.
                val claim = requestId?.let {
                    val body = ProposalPayloads.json.encodeToJsonElement(CreatePersonRequest.serializer(), request) as JsonObject
                    val operation = WriteRequestOperation.CREATE_PERSON
                    WriteRequests.claim(Uuid.parse(treeId.value), caller, it, operation, WriteRequests.fingerprint(operation, null, body))
                }
                if (claim is WriteRequests.Claim.Replay) {
                    val created = claim.personId?.let { PersonRepository.findById(Uuid.parse(treeId.value), it) }
                        ?: throw WriteRequests.alreadyApplied()
                    // Shaped by what the caller may see now, like a read: knowing the original
                    // payload doesn't authorize reading what others changed since (PR #55 review).
                    return@transaction CreatedPerson(created, scope.viewer().project(created), emptyList())
                }
                val existing = PersonRepository.listByTree(Uuid.parse(treeId.value))
                // FT-013: scored only against the people this caller may see.
                val duplicates = scope.viewer().duplicateCandidates(
                    givenNames = request.givenNames,
                    surnamePaternal = request.surnamePaternal,
                    surnameMaternal = request.surnameMaternal,
                    existing = existing,
                )

                val person = PersonRepository.insert(
                    treeId = Uuid.parse(treeId.value),
                    givenNames = request.givenNames,
                    surnamePaternal = request.surnamePaternal,
                    surnameMaternal = request.surnameMaternal,
                    sex = sex,
                    isLiving = request.isLiving,
                    bio = request.bio,
                    createdByAccountId = Uuid.parse(callerAccountId.value),
                )
                // A new person joins every whole-tree grant scope (FT-010).
                GraphGeneration.advance(Uuid.parse(treeId.value))

                AuditLogRepository.append(
                    treeId = Uuid.parse(treeId.value),
                    actorAccountId = Uuid.parse(callerAccountId.value),
                    entityType = "Person",
                    entityId = person.id.value,
                    action = AuditAction.CREATE,
                    beforeJson = null,
                    afterJson = AuditJson.encodeToString(person.toDto()),
                )
                val personUuid = Uuid.parse(person.id.value)
                birth?.let { EventService.createForNewPerson(scope, Uuid.parse(treeId.value), personUuid, EventType.BIRTH, it) }
                death?.let { EventService.createForNewPerson(scope, Uuid.parse(treeId.value), personUuid, EventType.DEATH, it) }
                requestId?.let { WriteRequests.recordPerson(Uuid.parse(treeId.value), caller, it, personUuid, emptyList()) }

                // The caller's own new record, exactly as they sent it.
                CreatedPerson(person, person.toDto(), duplicates)
            }
        }
    }

    /**
     * FT-001: replaces a person's editable fields. FT-012: the caller needs live access
     * to the stored person ([WriteAccess]), decided in the write's transaction. The
     * person is resolved inside [treeId] (another tree's ID is the same 404 as a missing
     * one), and [UpdatePersonRequest.version] must still be the stored version:
     * otherwise the update is a 409 that changes neither the person nor the
     * audit log. The write and its before/after audit share one transaction. The
     * response goes through [ViewerPolicy] like a read.
     */
    suspend fun updatePerson(
        treeId: TreeId,
        personId: PersonId,
        callerAccountId: AccountId,
        request: UpdatePersonRequest,
    ): PersonDto = updatePersonOutcome(treeId, personId, callerAccountId, request, WriteMode.DIRECT).applied()

    /** [updatePerson], or (FT-014, [WriteMode.PROPOSE]) a proposal when the caller can't make it live. */
    internal suspend fun updatePersonOutcome(
        treeId: TreeId,
        personId: PersonId,
        callerAccountId: AccountId,
        request: UpdatePersonRequest,
        mode: WriteMode,
    ): WriteOutcome<PersonDto> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val personUuid = parseUuidField("personId", personId.value)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = false, mode = mode)
                updatePersonIn(scope, treeUuid, personUuid, request)
            }
        }
    }

    /**
     * The person update inside a write transaction that [scope] began: the live write, the
     * proposal (FT-014 propose mode) and an approved proposal's replay (review mode) share it.
     */
    internal fun updatePersonIn(scope: WriteScope, treeUuid: Uuid, personUuid: Uuid, request: UpdatePersonRequest): WriteOutcome<PersonDto> {
        val before = TreeScopedLookups.requirePerson(treeUuid, personUuid)
        scope.requirePerson(personUuid)
        // FT-012: the path establishes the target, so the branch decision comes
        // before the body's values: a caller outside the branch learns nothing about them.
        Validation.validatePersonName(request.givenNames).requireValid()
        val sex = runCatching { Sex.valueOf(request.sex) }.getOrElse {
            throw ValidationException(listOf("Unknown sex '${request.sex}'"))
        }
        // FT-013: a writer who can't see this living person can't mark them deceased,
        // which would open their earlier photo, events and citations to every member.
        scope.requireNotRevealedByDeath(before, request.isLiving)
        if (before.version != request.version) throw staleVersion("Person", before.id.value)
        return scope.tentatively({
            ProposalDraft(ProposalOperation.UPDATE_PERSON, personUuid.toString(), before.version, ProposalPayloads.of(request))
        }) {
            val after = PersonRepository.update(
                treeId = treeUuid,
                id = personUuid,
                expectedVersion = request.version,
                givenNames = request.givenNames,
                surnamePaternal = request.surnamePaternal,
                surnameMaternal = request.surnameMaternal,
                sex = sex,
                isLiving = request.isLiving,
                bio = request.bio,
            ) ?: throw staleVersion("Person", before.id.value)
            val dto = after.toDto()
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "Person",
                entityId = after.id.value,
                action = AuditAction.UPDATE,
                beforeJson = AuditJson.encodeToString(before.toDto()),
                afterJson = AuditJson.encodeToString(dto),
            )
            scope.viewer().project(after)
        }
    }

    /**
     * FT-132 (`PUT …/people/{personId}/with-life-dates`): a person's fields and their BIRTH and
     * DEATH events saved as one unit, in one READ COMMITTED transaction through the existing
     * person and event bodies ([updatePersonIn], [EventService.createEventIn],
     * [EventService.updateEventIn], [EventService.deleteEventIn]), so locks, checks, versions and
     * one audit entry per changed record apply as for separate writes, and a failure rolls
     * everything back. Parts that change nothing are skipped (no audit, no proposal); the person's
     * version is still checked.
     *
     * With proposals on ([WriteMode.PROPOSE]) and a caller who can't make it live, every changed
     * part is stored as its own proposal in this transaction: all queued or none. A save that
     * would be partly live and partly queued (only for a person hidden from the caller) is a `403`
     * ([ApiErrorCodes.NEEDS_APPROVAL_COMBINED]) with nothing written. A [SavePersonRequest.requestId]
     * makes it retry-safe ([WriteRequests]).
     */
    internal suspend fun savePersonOutcome(
        treeId: TreeId,
        personId: PersonId,
        callerAccountId: AccountId,
        request: SavePersonRequest,
        mode: WriteMode,
    ): SavePersonResponse {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val personUuid = parseUuidField("personId", personId.value)
        val requestId = WriteRequests.requestUuid(request.requestId)

        return withContext(DatabaseDispatcher) {
            transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                val treeUuid = Uuid.parse(treeId.value)
                // An event create waits for a person merge in this tree, as on its own route (FT-007).
                val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
                val caller = Uuid.parse(callerAccountId.value)
                val claim = requestId?.let {
                    val body = ProposalPayloads.json.encodeToJsonElement(SavePersonRequest.serializer(), request) as JsonObject
                    val operation = WriteRequestOperation.SAVE_PERSON
                    WriteRequests.claim(treeUuid, caller, it, operation, WriteRequests.fingerprint(operation, personUuid.toString(), body))
                }
                if (claim is WriteRequests.Claim.Replay) {
                    replaySave(scope, treeUuid, claim)
                } else {
                    savePersonIn(scope, treeUuid, personUuid, request.copy(requestId = null)).also { saved ->
                        requestId?.let { WriteRequests.recordPerson(treeUuid, caller, it, personUuid, saved.queued.map { p -> Uuid.parse(p.id) }) }
                    }
                }
            }
        }
    }

    /** FT-132: what a repeated person save did, as it is now: its queued proposals, or the person. */
    private fun replaySave(scope: WriteScope, treeUuid: Uuid, claim: WriteRequests.Claim.Replay): SavePersonResponse {
        val person = claim.personId?.let { PersonRepository.findById(treeUuid, it) } ?: throw WriteRequests.alreadyApplied()
        val queued = claim.proposalIds.map { id ->
            ChangeProposalRepository.find(treeUuid, id)?.let(ChangeProposalViews::forProposer) ?: throw WriteRequests.alreadyApplied()
        }
        return SavePersonResponse(scope.viewer().project(person), queued)
    }

    /** One BIRTH or DEATH change of a person save, validated against the person's stored events. */
    private class LifePlan(val type: EventType, val event: Event?, val date: GedcomDate?, val remove: Boolean) {
        val dateChanged: Boolean get() = event == null || event.date?.value != date?.value
        val changes: Boolean get() = remove || dateChanged

        /** The dates of [type] after the save, given the stored events of that type. */
        fun after(recorded: List<Event>): List<LifeDate> =
            recorded.mapNotNull { stored ->
                when {
                    stored.id != event?.id -> LifeDate(stored.date?.value)
                    remove -> null
                    else -> LifeDate(date?.value, changed = dateChanged)
                }
            } + listOfNotNull(if (event == null) LifeDate(date?.value, changed = true) else null)
    }

    private fun lifePlan(field: String, change: LifeEventChange, type: EventType, recorded: List<Event>): LifePlan {
        val date = DateFields.parse("$field.date", change.date)
        val rawId = change.eventId
        if (rawId == null) {
            if (change.remove) throw ValidationException(listOf("$field.remove needs the eventId of the event to remove"))
            if (date == null) throw ValidationException(listOf("$field needs a date to record a new event"))
            return LifePlan(type, null, date, remove = false)
        }
        val eventUuid = parseUuidField("$field.eventId", rawId)
        val event = recorded.firstOrNull { it.id.value == eventUuid.toString() } ?: throw NotFoundException("No event with id $eventUuid")
        val version = change.version ?: throw ValidationException(listOf("$field.version is required with an eventId"))
        if (event.version != version) throw staleVersion("Event", event.id.value)
        return LifePlan(type, event, date, change.remove)
    }

    private fun LifePlan.apply(scope: WriteScope, treeUuid: Uuid, personUuid: Uuid): WriteOutcome<*> {
        val stored = event ?: return EventService.createEventIn(
            scope,
            treeUuid,
            CreateEventRequest(personId = personUuid.toString(), type = type.name, date = date?.value),
        )
        val eventUuid = Uuid.parse(stored.id.value)
        return if (remove) {
            EventService.deleteEventIn(scope, treeUuid, eventUuid, listOf(stored.version.toString()))
        } else {
            // Only the date changes: the event keeps its place, notes, ID and citations.
            EventService.updateEventIn(
                scope,
                treeUuid,
                eventUuid,
                UpdateEventRequest(
                    personId = personUuid.toString(),
                    type = type.name,
                    date = date?.value,
                    placeId = stored.placeId?.value,
                    notes = stored.notes,
                    version = stored.version,
                ),
            )
        }
    }

    /** The person save inside a write transaction [scope] began ([savePersonOutcome]). */
    internal fun savePersonIn(scope: WriteScope, treeUuid: Uuid, personUuid: Uuid, request: SavePersonRequest): SavePersonResponse {
        TreeScopedLookups.requirePerson(treeUuid, personUuid)
        // FT-012: the branch decision comes before the body's values.
        scope.requirePerson(personUuid)
        // Serializes person saves: each validates the life dates against the stored ones and
        // writes in one step, so two saves changing different events can't both pass against
        // the old opposite date (PR #55 review). Taken before any event row; FOR NO KEY UPDATE
        // doesn't block event and union writers' FOR KEY SHARE on the person.
        val before = PersonRepository.lockForNoKeyUpdate(treeUuid, personUuid) ?: throw NotFoundException("No person with id $personUuid")
        val update = request.person
        Validation.validatePersonName(update.givenNames).requireValid()
        val sex = runCatching { Sex.valueOf(update.sex) }.getOrElse {
            throw ValidationException(listOf("Unknown sex '${update.sex}'"))
        }
        if (before.version != update.version) throw staleVersion("Person", before.id.value)
        // A person hidden from the caller shows no events; their IDs are never confirmed.
        val hidden = !scope.viewer().canSee(before)
        if (hidden && (request.birth?.eventId != null || request.death?.eventId != null)) throw NotFoundException("No such event")
        // A hidden person's stored dates never take part in the checks either: comparing a
        // guessed date against them would reveal them through the result (PR #55 review). The
        // checks use only what the request says; a reviewer who can see the person decides on
        // the queued parts, and a living hidden person can't be given a death live.
        val stored = if (hidden) emptyList() else EventRepository.listByPerson(treeUuid, personUuid)
        val births = stored.filter { it.type == EventType.BIRTH }
        val deaths = stored.filter { it.type == EventType.DEATH }
        val birth = request.birth?.let { lifePlan("birth", it, EventType.BIRTH, births) }
        val death = request.death?.let { lifePlan("death", it, EventType.DEATH, deaths) }

        val setsDeath = death != null && !death.remove && death.dateChanged && death.date != null
        val deathsKept = deaths.size - (if (death?.remove == true) 1 else 0) + (if (death != null && death.event == null) 1 else 0)
        val problems = LifeDates.problems(
            wasLiving = before.isLiving,
            isLiving = update.isLiving,
            setsDeath = setsDeath,
            deathsKept = deathsKept,
            births = birth?.after(births) ?: births.map { LifeDate(it.date?.value) },
            deaths = death?.after(deaths) ?: deaths.map { LifeDate(it.date?.value) },
        )
        if (LifeProblem.DEATH_WHILE_LIVING in problems) throw deathWhileLiving()
        if (LifeProblem.LIVING_WITH_DEATH_RECORD in problems) {
            throw ConflictException("A death is recorded for this person; remove it in the same save or keep them deceased", ApiErrorCodes.DEATH_RECORDED)
        }
        if (LifeProblem.OUT_OF_ORDER in problems) throw lifeDatesOutOfOrder()

        // A hidden person's fields are never compared with the request: skipping an "unchanged"
        // update would tell the caller their guess matched the private values (PR #55 review).
        // Their person part always goes through the update (live or queued), like the plain PUT.
        val personChanged = hidden ||
            update.givenNames != before.givenNames ||
            update.surnamePaternal != before.surnamePaternal ||
            update.surnameMaternal != before.surnameMaternal ||
            sex != before.sex ||
            update.isLiving != before.isLiving ||
            update.bio != before.bio
        val outcomes = buildList {
            if (personChanged) add(updatePersonIn(scope, treeUuid, personUuid, update))
            birth?.takeIf { it.changes }?.let { add(it.apply(scope, treeUuid, personUuid)) }
            death?.takeIf { it.changes }?.let { add(it.apply(scope, treeUuid, personUuid)) }
        }
        val queued = outcomes.filterIsInstance<WriteOutcome.Proposed>().map { it.proposal }
        if (queued.isNotEmpty() && queued.size != outcomes.size) {
            throw ForbiddenException(mixedSaveMessage(scope.tree.id.value), ApiErrorCodes.NEEDS_APPROVAL_COMBINED)
        }
        val now = PersonRepository.findById(treeUuid, personUuid) ?: before
        return SavePersonResponse(scope.viewer().project(now), queued)
    }

    fun mixedSaveMessage(treeId: String) =
        "Part of this person save needs approval in tree $treeId and part doesn't; save the changes one at a time"

    private fun deathWhileLiving() =
        ValidationException(listOf("A person marked living can't have a death date"), ApiErrorCodes.DEATH_RECORDED)

    private fun lifeDatesOutOfOrder() =
        ValidationException(listOf("The birth date is after the death date"), ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER)

    /**
     * FT-008: sets or removes a person's profile photo
     * (`PUT …/people/{personId}/profile-photo`). One READ COMMITTED transaction that
     * first takes [GraphWriteLock] (through [WriteAccess.begin]: shared for the owner,
     * exclusive for anyone else), so it can't interleave with a merge; then
     * the media is locked and checked in the URL's tree (404 missing or foreign,
     * 409 not verified, 400 another purpose, 409 already another person's photo),
     * then the person is resolved in the same tree (404) and updated at the version
     * the client read (409 stale), and the before/after audit is written. A replaced
     * photo stays stored as unattached media; only the owner can still read it.
     *
     * FT-012: the caller needs live access to the person. Attaching an image needs the
     * owner or a whole-tree admin, checked before the media is touched: an unattached
     * image (a replaced or unchosen photo) is the owner's only, and attaching it to a
     * person a member can see would expose it. Removing a photo needs only the person.
     */
    suspend fun setProfilePhoto(
        treeId: TreeId,
        personId: PersonId,
        callerAccountId: AccountId,
        request: SetProfilePhotoRequest,
    ): PersonDto {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val personUuid = parseUuidField("personId", personId.value)
        val treeUuid = Uuid.parse(treeId.value)
        var mediaUuid: Uuid? = null
        return try {
            withContext(DatabaseDispatcher) {
                transaction(transactionIsolation = Connection.TRANSACTION_READ_COMMITTED) {
                    // First statement, before any row lock (FT-007 order): a merge holds the
                    // tree exclusive and locks people before the survivor's photo foreign key
                    // touches the media row, so taking media then person here could deadlock
                    // with it. Waiting here, the assignment runs after the merge and then sees
                    // the merged result (survivor: stale version 409; retired person: 404).
                    val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true)
                    // FT-012: the person (a plain read, no lock) and the branch decision come
                    // before the body's media ID is parsed or any media row is touched. The
                    // conditional update below still catches a concurrent change (409).
                    val before = TreeScopedLookups.requirePerson(treeUuid, personUuid)
                    scope.requirePerson(personUuid)
                    mediaUuid = parseOptionalUuidField("mediaId", request.mediaId)
                    val attached = mediaUuid
                    if (attached != null) {
                        scope.requireTreeWide()
                        MediaAttachments.lockForAttaching(treeUuid, attached, MediaPurpose.PROFILE_PHOTO)
                        val holder = PersonRepository.findByProfileMedia(treeUuid, attached)
                        if (holder != null && Uuid.parse(holder.id.value) != personUuid) throw mediaInUse(attached)
                    }
                    if (before.version != request.version) throw staleVersion("Person", before.id.value)
                    val after = PersonRepository.setProfileMedia(treeUuid, personUuid, request.version, attached)
                        ?: throw staleVersion("Person", before.id.value)
                    val dto = after.toDto()
                    AuditLogRepository.append(
                        treeId = treeUuid,
                        actorAccountId = Uuid.parse(callerAccountId.value),
                        entityType = "Person",
                        entityId = after.id.value,
                        action = AuditAction.UPDATE,
                        beforeJson = AuditJson.encodeToString(before.toDto()),
                        afterJson = AuditJson.encodeToString(dto),
                    )
                    scope.viewer().project(after)
                }
            }
        } catch (e: SQLException) {
            // The deferred one-photo-per-media constraint is checked at commit. The media
            // lock makes it unreachable from this route; kept so it is a 409, never a 500.
            val attached = mediaUuid
            if (attached != null && e.isUniqueViolation(PROFILE_MEDIA_UNIQUE)) throw mediaInUse(attached)
            throw e
        }
    }

    /**
     * FT-001: deletes an unreferenced person at the current [version] (see
     * [RecordDeletion] for the steps and references). FT-012: the caller needs live
     * access to the person. Referenced or stale is a 409 that writes nothing; success
     * audits before = the person, after = null, in the same transaction.
     */
    suspend fun deletePerson(treeId: TreeId, personId: PersonId, callerAccountId: AccountId, version: List<String>?) {
        deletePersonOutcome(treeId, personId, callerAccountId, version, WriteMode.DIRECT).applied()
    }

    /** [deletePerson], or (FT-014) a proposal. */
    internal suspend fun deletePersonOutcome(
        treeId: TreeId,
        personId: PersonId,
        callerAccountId: AccountId,
        version: List<String>?,
        mode: WriteMode,
    ): WriteOutcome<Unit> {
        TreeService.getTreeForEditor(treeId, callerAccountId)
        val personUuid = parseUuidField("personId", personId.value)
        val treeUuid = Uuid.parse(treeId.value)
        return RecordDeletion.guarded("Person", personUuid.toString(), RecordDeletion.PERSON_FOREIGN_KEYS) {
            // First, before the person's row lock: a grant-scope rebuild (which needs
            // FOR KEY SHARE on the people it stores) never runs while this holds the
            // person FOR UPDATE (FT-010). Shared for the owner, exclusive otherwise.
            val scope = WriteAccess.begin(treeUuid, callerAccountId, ownerTakesSharedLock = true, mode = mode)
            deletePersonIn(scope, treeUuid, personUuid, version)
        }
    }

    /** The person delete inside a write transaction [scope] began (live, proposal or approved replay). */
    internal fun deletePersonIn(scope: WriteScope, treeUuid: Uuid, personUuid: Uuid, version: List<String>?): WriteOutcome<Unit> {
        val before = TreeScopedLookups.requirePerson(treeUuid, personUuid)
        scope.requirePerson(personUuid)
        // FT-012: the version is checked only once the branch allows the delete.
        val expected = parseVersionParam(version)
        if (before.version != expected) throw staleVersion("Person", before.id.value)
        return scope.tentatively({
            ProposalDraft(ProposalOperation.DELETE_PERSON, personUuid.toString(), before.version, JsonObject(emptyMap()))
        }) {
            // FT-014 review fix: the reference check runs only on the authorized path (a live
            // delete or an approved replay). A person's references can be facts hidden from
            // the caller (a private event, a union with a hidden partner), so answering a
            // proposer "still referenced" would confirm they exist; a queued delete of a
            // referenced person is refused when a reviewer approves it.
            if (RecordDeletion.personIsReferenced(treeUuid, personUuid)) throw referenced("Person", before.id.value)
            // The person's cached grant-scope rows are derived and cascade with it (V7).
            if (PersonRepository.delete(treeUuid, personUuid, expected) == 0) throw staleVersion("Person", before.id.value)
            if (RecordDeletion.isCited(treeUuid, RecordDeletion.PERSON, personUuid)) throw referenced("Person", before.id.value)
            WriteRequests.forgetPerson(treeUuid, personUuid)
            GraphGeneration.advance(treeUuid)
            AuditLogRepository.append(
                treeId = treeUuid,
                actorAccountId = Uuid.parse(scope.caller.value),
                entityType = "Person",
                entityId = before.id.value,
                action = AuditAction.DELETE,
                beforeJson = AuditJson.encodeToString(before.toDto()),
                afterJson = null,
            )
        }
    }

    /**
     * FT-016: restores a deleted person from its audit snapshot [before], with its original
     * ID, inside a write transaction [scope] began (a revert). Like [createPerson] any member
     * who can contribute may add a person, and the person starts with no relationship: a
     * person is deleted only when nothing referred to it. The profile photo isn't restored
     * (photos aren't revertible); the image stays stored as unattached media. The restored
     * person counts as created by the reverting caller. Its version continues after the
     * deleted one ([Restore]), so an update a client prepared before the deletion stays a
     * stale 409.
     */
    internal fun restorePersonIn(scope: WriteScope, treeUuid: Uuid, before: PersonDto): PersonDto {
        Validation.validatePersonName(before.givenNames).requireValid()
        val sex = runCatching { Sex.valueOf(before.sex) }.getOrElse {
            throw ValidationException(listOf("Unknown sex '${before.sex}'"))
        }
        val restore = Restore.after(parseUuidField("personId", before.id), before.version)
        val person = PersonRepository.insert(
            treeId = treeUuid,
            givenNames = before.givenNames,
            surnamePaternal = before.surnamePaternal,
            surnameMaternal = before.surnameMaternal,
            sex = sex,
            isLiving = before.isLiving,
            bio = before.bio,
            createdByAccountId = Uuid.parse(scope.caller.value),
            id = restore.id,
            version = restore.version,
        )
        GraphGeneration.advance(treeUuid)
        scope.requireNoGainedReach()
        AuditLogRepository.append(
            treeId = treeUuid,
            actorAccountId = Uuid.parse(scope.caller.value),
            entityType = "Person",
            entityId = person.id.value,
            action = AuditAction.CREATE,
            beforeJson = null,
            afterJson = AuditJson.encodeToString(person.toDto()),
        )
        return scope.viewer().project(person)
    }

    /**
     * FT-013: every person of the tree through [ViewerPolicy]. The membership check, the
     * caller's grant scopes and the people come from one read-only snapshot ([ReadAccess]),
     * as do the other person reads below.
     */
    suspend fun listPeople(treeId: TreeId, callerAccountId: AccountId): List<PersonDto> =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            PersonRepository.listByTree(Uuid.parse(tree.id.value)).map(policy::project)
        }

    suspend fun getPerson(treeId: TreeId, personId: PersonId, callerAccountId: AccountId): PersonDto =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            policy.project(TreeScopedLookups.requirePerson(Uuid.parse(tree.id.value), parseUuidField("personId", personId.value)))
        }

    /** 404 when the anchor isn't in [treeId], rather than an empty list that hides the mistake. */
    suspend fun ancestorsOf(treeId: TreeId, personId: PersonId, callerAccountId: AccountId): List<PersonDto> =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            val treeUuid = Uuid.parse(tree.id.value)
            val personUuid = parseUuidField("personId", personId.value)
            TreeScopedLookups.requirePerson(treeUuid, personUuid)
            PersonRepository.ancestorsOf(personUuid, treeUuid).map(policy::project)
        }

    /** 404 when the anchor isn't in [treeId], rather than an empty list that hides the mistake. */
    suspend fun descendantsOf(treeId: TreeId, personId: PersonId, callerAccountId: AccountId): List<PersonDto> =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            val treeUuid = Uuid.parse(tree.id.value)
            val personUuid = parseUuidField("personId", personId.value)
            TreeScopedLookups.requirePerson(treeUuid, personUuid)
            PersonRepository.descendantsOf(personUuid, treeUuid).map(policy::project)
        }

    /**
     * FT-015: the side view anchored at [personId]: the anchor and its ancestors up to
     * `depth` generations (absent = unlimited), then every descendant of those people
     * with no limit, then, only when `partners=true`, the direct partners of everyone
     * found, last (`BranchDirection.SIDE`, decisions table "Side branches"). Nothing is
     * walked upward from a partner, so the other parent's ancestry stays out.
     *
     * The anchor is explicit: the server never picks a parent or infers a family role
     * from partner positions. Resolution is the grant CTE ([GrantScopeRepository.resolveBranch],
     * which matches `:core` `BranchResolution`) on this read's own `REPEATABLE READ`
     * snapshot, filtered by [treeId] at every step; the people go through the caller's
     * viewer policy like every other read. Unlike the ancestor and descendant routes the
     * result includes the anchor. The query values are checked after the membership
     * check (`400`), then the anchor (`404` when it isn't in [treeId]).
     */
    suspend fun sideOf(
        treeId: TreeId,
        personId: PersonId,
        callerAccountId: AccountId,
        depthParam: List<String>?,
        partnersParam: List<String>?,
    ): List<PersonDto> =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            val treeUuid = Uuid.parse(tree.id.value)
            val personUuid = parseUuidField("personId", personId.value)
            val depth = parseDepthParam(depthParam)
            val includePartners = parsePartnersParam(partnersParam)
            TreeScopedLookups.requirePerson(treeUuid, personUuid)
            val branch = Branch(PersonId(personUuid.toString()), BranchDirection.SIDE, depth, includePartners)
            val side = GrantScopeRepository.resolveBranch(treeUuid, branch).mapTo(HashSet()) { it.toString() }
            PersonRepository.listByTree(treeUuid).filter { it.id.value in side }.map(policy::project)
        }

    /**
     * FT-156: the blood relatives of [personId] ([Bloodline]: that person, their biological
     * ancestors and all biological descendants of those), and how many "Not specified" links
     * were left out. The `:core` rule itself runs on the tree's people and families as this
     * read's `REPEATABLE READ` snapshot has them, filtered by [treeId]; the people go through
     * the caller's viewer policy as in [sideOf]. A person outside [treeId] is a `404`. It is a
     * view only: grants and home branches never use it.
     */
    suspend fun bloodlineOf(treeId: TreeId, personId: PersonId, callerAccountId: AccountId): BloodlineDto =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            val treeUuid = Uuid.parse(tree.id.value)
            val personUuid = parseUuidField("personId", personId.value)
            TreeScopedLookups.requirePerson(treeUuid, personUuid)
            val people = PersonRepository.listByTree(treeUuid)
            val bloodline = Bloodline.of(personUuid.toString(), people.map { it.id.value }, RelationshipChecks.read(treeUuid))
            BloodlineDto(people.filter { it.id.value in bloodline.people }.map(policy::project), bloodline.notSpecifiedLinks)
        }
}
