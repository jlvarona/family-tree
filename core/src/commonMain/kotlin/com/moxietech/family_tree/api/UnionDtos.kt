package com.moxietech.family_tree.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class UnionDto(
    val id: String,
    val treeId: String,
    val partner1Id: String,
    val partner2Id: String?,
    val type: String,
    val startDate: GedcomDateDto?,
    val endDate: GedcomDateDto?,
    val children: List<UnionChildDto>,
    val version: Long,
    /**
     * FT-113: how the relationship ended (`UNKNOWN`, `DIVORCE`, `SEPARATION`, `DEATH`), or
     * null. Hidden with the dates when a partner is hidden from the caller. Read [type] and
     * this through `UnionKinds.read`, which also understands the former `DIVORCED` type.
     * Always encoded (null too), so responses and audit snapshots read alike; the default
     * only lets JSON from before FT-113 decode.
     */
    @EncodeDefault val endReason: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class UnionChildDto(
    val childId: String,
    /**
     * FT-112: the child's relationship to each parent of the family, one entry per recorded
     * parent in partner order; a partner without one is "Not specified" (FT-111). Always
     * encoded; the default only lets audit snapshots written before FT-112 decode, and their
     * family-level `relation` is never turned into entries (such a snapshot can't be reverted).
     */
    @EncodeDefault val parents: List<ParentRelationDto> = emptyList(),
    /**
     * The child link's own version (FT-001), sent back in [UpdateUnionChildRequest] and
     * on delete. An opaque change token: it increases but can skip numbers, and a
     * deleted and recreated link never gets an earlier link's value (V5). Always
     * encoded; the default only lets JSON from before FT-001 still decode.
     */
    @EncodeDefault val version: Long = 1,
)

/**
 * FT-111/FT-112: a child's relationship to one parent of the family,
 * [parentId] a partner of the family and [relation] a `ChildRelation` name (`BIRTH`, shown
 * as Biological, `ADOPTED`, `STEP`, `FOSTER`). A child link carries one per recorded parent
 * as `parents`, replacing the family-level `relation`; a partner without one is "Not
 * specified". Read through `ParentRelations.read`, which refuses unknown relations, a parent
 * listed twice and a parent outside the family.
 */
@Serializable
data class ParentRelationDto(
    val parentId: String,
    val relation: String,
)

/**
 * FT-113: [requestId] (optional) is a UUID the client makes once per confirmation and
 * reuses on every retry of it; a repeated delivery returns the first result instead of
 * creating another union. The same ID with a different body is a `409`.
 */
@Serializable
data class CreateUnionRequest(
    val partner1Id: String,
    val partner2Id: String? = null,
    val type: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val endReason: String? = null,
    val requestId: String? = null,
)

/**
 * Replaces a union's fields (same shape as [CreateUnionRequest]); [version] is the one last
 * read (FT-001). FT-113: new partners that would give one of the family's biological
 * children more than two biological parents are a `409`
 * ([ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS]) until sent again with [confirmBiologicalParents].
 */
@Serializable
data class UpdateUnionRequest(
    val partner1Id: String,
    val partner2Id: String? = null,
    val type: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val version: Long,
    val endReason: String? = null,
    val confirmBiologicalParents: Boolean = false,
)

/**
 * [requestId] as in [CreateUnionRequest]. FT-113: a link that would give the child more
 * than two biological parents is a `409` ([ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS])
 * until it is sent again with [confirmBiologicalParents].
 */
@Serializable
data class AddUnionChildRequest(
    val childId: String,
    /** FT-112: the child's relationship to each parent of the family (see [ParentRelationDto]); none: all "Not specified". */
    val parents: List<ParentRelationDto>,
    val requestId: String? = null,
    val confirmBiologicalParents: Boolean = false,
)

/**
 * FT-113: a new family (partners, type, dates) and [childId]'s link to it, saved in one
 * transaction (`POST …/unions/with-child`): both or nothing. [requestId] and
 * [confirmBiologicalParents] as in [AddUnionChildRequest]. FT-122: when either part would
 * need approval, both are queued as one `CREATE_UNION_WITH_CHILD` proposal (`202`), approved
 * or rejected as a whole.
 */
@Serializable
data class CreateUnionWithChildRequest(
    val partner1Id: String,
    val partner2Id: String? = null,
    val type: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val endReason: String? = null,
    val childId: String,
    /** FT-112: as in [AddUnionChildRequest]; each entry names one of the new family's partners. */
    val parents: List<ParentRelationDto>,
    val requestId: String? = null,
    val confirmBiologicalParents: Boolean = false,
) {
    val union: CreateUnionRequest get() = CreateUnionRequest(partner1Id, partner2Id, type, startDate, endDate, endReason)

    val child: AddUnionChildRequest get() = AddUnionChildRequest(childId, parents, confirmBiologicalParents = confirmBiologicalParents)
}

/**
 * Changes how a child belongs to a union. The union and child are the link's
 * identity and come from the path, so only the relationships can change (FT-001).
 * FT-112: [parents] replaces every entry of the link (one version for the whole link).
 */
@Serializable
data class UpdateUnionChildRequest(
    val parents: List<ParentRelationDto>,
    val version: Long,
    /** FT-113: as in [AddUnionChildRequest]. */
    val confirmBiologicalParents: Boolean = false,
)

/**
 * A date: its stored ISO 8601 / EDTF [value] (FT-140) and the sortable range derived from
 * it. Clients show it through `DateDisplay`, never as it is stored.
 *
 * [value] is read under its earlier name `displayText` too, so audit snapshots and offline
 * copies written before FT-140 still decode; their text is the old written form, which
 * `DateText.toIso` converts.
 */
@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class GedcomDateDto(
    @JsonNames("displayText") val value: String,
    val earliestIso: String?,
    val latestIso: String?,
)
