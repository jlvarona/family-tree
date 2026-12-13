package com.moxietech.family_tree.tree

import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-147: a partnership's status comes from its own recorded ending and what the viewer may see. */
class PartnershipStatusTest {

    private val people = listOf("ana", "pedro", "luis", "sofia").associateWith { person(it) }
    private fun date(value: String) = GedcomDateDto(value, null, null)

    @Test
    fun aDivorceFollowedByARemarriageIsEndedThenCurrentWithAllChildrenKept() {
        val pedro = union("AP", "ana", "pedro", "sofia").copy(endReason = "DIVORCE")
        val luis = union("AL", "ana", "luis", "sofia")
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(pedro, people))
        assertEquals(PartnershipStatus.CURRENT, PartnershipStatuses.of(luis, people))
        // Styling never changes the graph: both families keep their child.
        val layout = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), listOf(pedro, luis)), LayoutConfig())
        assertEquals(setOf("AP", "AL"), layout.families.filter { f -> f.children.any { it.childId == "sofia" } }.map { it.unionId }.toSet())
    }

    @Test
    fun anEndReasonWithoutADateOrAnEndDateWithoutAReasonIsEnded() {
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(union("U", "ana", "luis").copy(endReason = "UNKNOWN"), people))
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(union("U", "ana", "luis").copy(endReason = "DEATH"), people))
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(union("U", "ana", "luis").copy(endDate = date("2012")), people))
        // A start date alone is no ending.
        assertEquals(PartnershipStatus.CURRENT, PartnershipStatuses.of(union("U", "ana", "luis").copy(startDate = date("1998")), people))
    }

    @Test
    fun theFormerDivorcedTypeReadsAsEnded() {
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(union("U", "ana", "pedro", type = "DIVORCED"), people))
    }

    @Test
    fun repeatedPartnershipsOfTheSameCoupleEachKeepTheirOwnStatus() {
        val first = union("AL1", "ana", "luis").copy(endReason = "DIVORCE")
        val again = union("AL2", "ana", "luis")
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(first, people))
        assertEquals(PartnershipStatus.CURRENT, PartnershipStatuses.of(again, people))
    }

    @Test
    fun aHiddenPartnerWithholdsTheStatusAndNeverClaimsCurrent() {
        // The server sends no ending for a union with a hidden partner; the app must not call it current.
        val hidden = people + ("pedro" to person("pedro").copy(redacted = true))
        assertEquals(PartnershipStatus.WITHHELD, PartnershipStatuses.of(union("AP", "ana", "pedro"), hidden))
        // Nor guess from anything that did arrive.
        assertEquals(PartnershipStatus.WITHHELD, PartnershipStatuses.of(union("AP", "ana", "pedro").copy(endReason = "DIVORCE"), hidden))
        // A partner the viewer has no record of withholds it too.
        assertEquals(PartnershipStatus.WITHHELD, PartnershipStatuses.of(union("AX", "ana", "unknown"), people))
    }

    @Test
    fun aSingleParentFamilyHasAStatusButNoPartnerLine() {
        val single = union("S", "ana", null, "sofia").copy(endReason = "SEPARATION")
        assertEquals(PartnershipStatus.ENDED, PartnershipStatuses.of(single, people))
        val layout = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), listOf(single, union("AL", "ana", "luis"))), LayoutConfig())
        assertNull(layout.families.single { it.unionId == "S" }.partnerLine)
        val couple = layout.families.single { it.unionId == "AL" }
        val line = assertNotNull(couple.partnerLine)
        assertTrue(couple.lines.any { it === line }, "the partner line is one of the family's lines")
        assertEquals(line.y1, line.y2, "the line between the partners")
    }
}
