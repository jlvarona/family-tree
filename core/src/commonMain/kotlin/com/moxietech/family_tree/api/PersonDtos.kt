package com.moxietech.family_tree.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class PersonDto(
    val id: String,
    val treeId: String,
    val givenNames: String,
    val surnamePaternal: String?,
    val surnameMaternal: String?,
    val fullName: String,
    val sex: String,
    val isLiving: Boolean,
    val profileMediaId: String?,
    /** Rich-text bio, or null when redacted (living person outside caller's grants). */
    val bio: String?,
    val version: Long,
    /**
     * FT-013: true when the server returned this person as the private placeholder
     * (a living person no grant of the caller covers). Clients show their localized
     * placeholder from this flag alone, never by guessing from the name or from tree
     * ownership. The wire placeholder name stays `"Private"` for older clients.
     * Omitted when false (absent means a full record), so audit snapshots, which are
     * never redacted, keep their pre-FT-013 shape.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val redacted: Boolean = false,
)

/**
 * FT-132: [birthDate] and [deathDate] (ISO 8601 / EDTF, optional) are saved as the new person's
 * BIRTH and DEATH events in the same transaction; a death date needs `isLiving = false`. A
 * [requestId] (a UUID made once per confirmation, resent on retry) makes the create retry-safe:
 * a repeated delivery returns the same person instead of creating another.
 */
@Serializable
data class CreatePersonRequest(
    val givenNames: String,
    val surnamePaternal: String? = null,
    val surnameMaternal: String? = null,
    val sex: String,
    val isLiving: Boolean,
    val bio: String? = null,
    val birthDate: String? = null,
    val deathDate: String? = null,
    val requestId: String? = null,
)

@Serializable
data class UpdatePersonRequest(
    val givenNames: String,
    val surnamePaternal: String? = null,
    val surnameMaternal: String? = null,
    val sex: String,
    val isLiving: Boolean,
    val bio: String? = null,
    val version: Long,
)

/**
 * FT-132: a change to one of a person's BIRTH or DEATH events inside [SavePersonRequest].
 * - [eventId] null: create an event of that type with [date] (a date is required).
 * - [eventId] set: the stored event of that type, at [version]; its [date] is replaced (null
 *   clears it, keeping the event, its place and notes), or with [remove] it is deleted.
 */
@Serializable
data class LifeEventChange(
    val eventId: String? = null,
    val version: Long? = null,
    val date: String? = null,
    val remove: Boolean = false,
)

/**
 * FT-132 (`PUT …/people/{personId}/with-life-dates`): a person's fields and their life events,
 * saved as one unit in one transaction. [birth] and [death] are null to leave those events as
 * they are. A part that changes nothing is skipped. When the caller can't make the change live
 * (sharing on), every changed part is queued as its own proposal in the same transaction (all or
 * none). [requestId] makes the save retry-safe, as for creates.
 */
@Serializable
data class SavePersonRequest(
    val person: UpdatePersonRequest,
    val birth: LifeEventChange? = null,
    val death: LifeEventChange? = null,
    val requestId: String? = null,
)

/** FT-132: the person as it is after the save (`200`), or as before with the [queued] proposals (`202`). */
@Serializable
data class SavePersonResponse(
    val person: PersonDto,
    val queued: List<ChangeProposalDto> = emptyList(),
)

/** Result of the create-time duplicate check (concept-architecture.md MVP feature). */
@Serializable
data class DuplicateCandidateDto(
    val person: PersonDto,
    val score: Int,
)

@Serializable
data class CreatePersonResponse(
    val person: PersonDto,
    val possibleDuplicates: List<DuplicateCandidateDto> = emptyList(),
)
