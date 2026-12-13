package com.moxietech.family_tree.tree

import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.relationships.UnionKinds

/**
 * FT-147: how a partnership's line is drawn and named on the tree.
 *
 * - [ENDED]: an end date or an end reason is recorded (FT-113's "ended"), whatever its order
 *   among the person's partnerships; nothing is inferred from a later marriage.
 * - [CURRENT]: neither is recorded.
 * - [WITHHELD]: a partner is hidden from the viewer, so the server sends no end date or reason
 *   (`ViewerPolicy`) and the app can't tell; it is never shown as current or ended.
 */
enum class PartnershipStatus { CURRENT, ENDED, WITHHELD }

object PartnershipStatuses {
    /**
     * [union]'s status for a viewer who sees [people] (the bundle's people as the server shaped
     * them). A partner who is a placeholder (`redacted`) or not among [people] withholds it.
     */
    fun of(union: UnionDto, people: Map<String, PersonDto>): PartnershipStatus {
        val partners = listOfNotNull(union.partner1Id, union.partner2Id)
        if (partners.any { people[it]?.redacted != false }) return PartnershipStatus.WITHHELD
        val ended = union.endDate != null || UnionKinds.read(union.type, union.endReason)?.endReason != null
        return if (ended) PartnershipStatus.ENDED else PartnershipStatus.CURRENT
    }
}
