package com.moxietech.family_tree.domain

/**
 * Connects two partners (GEDCOM FAM-style). Relationships always go through a
 * [Union] + [UnionChild], never through direct parent/child columns on
 * [Person] — this is what lets a person have more than one union
 * (remarriage, half-siblings) without special-casing the schema.
 */
data class Union(
    val id: UnionId,
    val treeId: TreeId,
    val partner1Id: PersonId,
    val partner2Id: PersonId?,
    val type: UnionType,
    val startDate: GedcomDate?,
    val endDate: GedcomDate?,
    val version: Long,
    /** FT-113: how the relationship ended, when that is known or stated (see [UnionEndReason]). */
    val endReason: UnionEndReason? = null,
) {
    /** FT-110: "ended" is derived: an end date or an end reason; there is no separate flag. */
    val ended: Boolean get() = endDate != null || endReason != null
}

/**
 * FT-113 (FT-110 contract): the partner relationship's type, shown as Marriage,
 * Partnership and Unknown. How it ended is a separate [UnionEndReason]; the former
 * `DIVORCED` type is a marriage with [UnionEndReason.DIVORCE] (V13, [UnionKinds]).
 */
enum class UnionType {
    MARRIED,
    PARTNERS,
    UNKNOWN,
}

/** FT-113: how a partner relationship ended. [UNKNOWN] means it ended, reason not known. */
enum class UnionEndReason {
    UNKNOWN,
    DIVORCE,
    SEPARATION,
    DEATH,
}

/**
 * A child's membership of a union. FT-112: [parents] holds the child's relationship to each
 * parent (a partner of the union) that has one recorded; a partner missing from it is
 * "Not specified" (FT-111).
 */
data class UnionChild(
    val unionId: UnionId,
    val childId: PersonId,
    val parents: Map<PersonId, ChildRelation>,
    val version: Long,
)

enum class ChildRelation {
    BIRTH,
    ADOPTED,
    STEP,
    FOSTER,
}

data class UnionId(val value: String)
