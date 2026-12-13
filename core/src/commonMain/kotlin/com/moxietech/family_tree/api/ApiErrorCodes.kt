package com.moxietech.family_tree.api

import kotlinx.serialization.Serializable

/**
 * FT-113: machine-readable reasons in an error response's `code`, for errors a client
 * explains or acts on. The message stays English text for logs; clients show their own
 * localized text by code. A code never names a hidden person.
 */
object ApiErrorCodes {
    /** `400`: the same person twice: both partners, or the child as one of the family's partners. */
    const val SAME_PERSON = "SAME_PERSON"

    /** `400`: the child is already a parent or ancestor of one of the family's partners. */
    const val RELATIONSHIP_CYCLE = "RELATIONSHIP_CYCLE"

    /** `409`: the child is already in this family. */
    const val DUPLICATE_CHILD_LINK = "DUPLICATE_CHILD_LINK"

    /** `409`: the child would have more than two biological parents; resend with `confirmBiologicalParents`. */
    const val TOO_MANY_BIOLOGICAL_PARENTS = "TOO_MANY_BIOLOGICAL_PARENTS"

    /** `409`: this request ID was already used for a different request. */
    const val REQUEST_ID_REUSED = "REQUEST_ID_REUSED"

    /** `409`: this request was already saved, but what it created has since been removed. */
    const val REQUEST_ALREADY_APPLIED = "REQUEST_ALREADY_APPLIED"

    /**
     * `403`: a new family with a child needs approval, and a proposal holds one change only
     * (until FT-122). Someone who can approve it must create the family first. FT-132: also a
     * person save whose parts would be partly live and partly queued (only possible for a
     * person hidden from the caller); nothing was written or queued.
     */
    const val NEEDS_APPROVAL_COMBINED = "NEEDS_APPROVAL_COMBINED"

    /**
     * FT-120: `409` on a delete: another record in the tree still refers to this one (a family's
     * children, events or citations; a person's relationships …). Nothing was removed; a stale
     * version has no code.
     */
    const val RECORD_REFERENCED = "RECORD_REFERENCED"

    /**
     * FT-140: `400`: a date field isn't a valid ISO 8601 / EDTF date (`IsoDates`). The message
     * names the field; nothing was written.
     */
    const val INVALID_DATE = "INVALID_DATE"

    /**
     * FT-140: `409` on approving a change proposal queued before ISO dates whose date couldn't
     * be converted. The proposal is unchanged; the reviewer can reject it and the proposer
     * submit it again.
     */
    const val PROPOSAL_DATE_UNREADABLE = "PROPOSAL_DATE_UNREADABLE"

    /**
     * FT-132: `400`: a birth date that is certainly after a death date of the same person (the
     * earliest the birth could be is after the latest the death could be; overlapping uncertain
     * dates pass). Nothing was written.
     */
    const val LIFE_DATES_OUT_OF_ORDER = "LIFE_DATES_OUT_OF_ORDER"

    /**
     * FT-132: a death recorded for someone marked living. `400` when the request itself sets a
     * death date for a living person; `409` when a deceased person is marked living while a death
     * event stays recorded (remove it in the same save, or keep them deceased). Nothing was written.
     */
    const val DEATH_RECORDED = "DEATH_RECORDED"

    /**
     * FT-111 contract (returned from FT-112): `400`: a child link records a relationship to
     * someone who isn't a partner of the family, or names a parent twice. Nothing was written.
     */
    const val PARENT_OUTSIDE_FAMILY = "PARENT_OUTSIDE_FAMILY"

    /**
     * FT-111 contract (returned from FT-112): `409` on a family update that replaces or removes a
     * partner while a child of the family has a relationship recorded to them (user decision,
     * 2026-12-12): no assertion moves to another person or disappears. Nothing was written.
     */
    const val PARENT_RELATION_RECORDED = "PARENT_RELATION_RECORDED"
}

/** The part of an error response a client reads: its [code], when the server gave one. */
@Serializable
data class ApiErrorCodeDto(val code: String? = null)
