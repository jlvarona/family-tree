package com.moxietech.family_tree.state

import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.childOf
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.graph
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-120: family details as listed, removal confirmations and how refusals read. */
class FamilyDetailsTest {
    private val adopted = union("u2", "mum", "pedro").copy(children = listOf(childOf("kid", "ADOPTED", "mum", "pedro", version = 7)))
    private val tree = graph(
        listOf("mum", "dad", "pedro", "kid", "sib"),
        union("u1", "mum", "dad", "kid", "sib"),
        adopted,
        union("u3", "mum", null),
    )

    @Test
    fun detailsListPartnersAndChildrenWithTheirRelationAndTheMarkedOne() {
        val details = FamilyDetails.of(tree, CanvasTarget.ChildLink("u2", "kid"))!!
        assertEquals(listOf("mum", "pedro"), details.partners)
        assertEquals(listOf(FamilyChildRow("kid", ChildLink.uniform(listOf("mum", "pedro"), ChildRelation.ADOPTED), 7, marked = true)), details.children)
        assertEquals(listOf("mum"), FamilyDetails.of(tree, CanvasTarget.Family("u3"))!!.partners, "a one-parent family")
    }

    @Test
    fun aRecordNoLongerInTheTreeHasNoDetails() {
        assertNull(FamilyDetails.of(tree, CanvasTarget.Family("gone")))
        assertNull(FamilyDetails.of(tree, CanvasTarget.ChildLink("u3", "kid")), "the child isn't in that family any more")
        assertFalse(FamilyDetails.exists(tree, CanvasTarget.Person("mum")))
    }

    @Test
    fun aPersonsFamiliesListPartnershipsFirstThenTheFamiliesTheyAreAChildOf() {
        val mum = FamilyDetails.familiesOf(tree, "mum")
        assertEquals(listOf("u1", "u2", "u3"), mum.map { it.union.id }, "repeated and one-parent families each listed")
        assertEquals(listOf(listOf("dad"), listOf("pedro"), emptyList()), mum.map { it.otherPartners })
        val kid = FamilyDetails.familiesOf(tree, "kid")
        assertEquals(listOf(CanvasTarget.ChildLink("u1", "kid"), CanvasTarget.ChildLink("u2", "kid")), kid.map { it.target })
        assertEquals(listOf(ChildRelation.BIRTH, ChildRelation.ADOPTED), kid.map { it.asChild?.sharedRelation })
    }

    @Test
    fun aPartnershipWithChildrenOpensRefusedAndAChildLinkAtItsVersion() {
        val family = FamilyDetails.startRemoval(1, "t", tree, RemovalTarget.Family("u1"))!!
        assertEquals(RemovalError.HAS_CHILDREN, family.error)
        assertEquals(listOf("kid", "sib"), family.blockers)
        assertFalse(family.canConfirm)

        val link = FamilyDetails.startRemoval(2, "t", tree, RemovalTarget.Child("u2", "kid"))!!
        assertEquals(7, link.version)
        assertTrue(link.canConfirm)
        assertTrue(FamilyDetails.startRemoval(3, "t", tree, RemovalTarget.Family("u3"))!!.canConfirm)
        assertNull(FamilyDetails.startRemoval(4, "t", tree, RemovalTarget.Child("u3", "kid")))
    }

    @Test
    fun aHiddenChildStillBlocksItsFamilysRemoval() {
        val hidden = tree.copy(people = tree.people.map { if (it.id == "sib") placeholder("sib") else it })
        assertEquals(listOf("kid", "sib"), FamilyDetails.startRemoval(1, "t", hidden, RemovalTarget.Family("u1"))!!.blockers)
    }

    @Test
    fun theReferencedCodeIsToldApartFromAStaleVersion() {
        assertEquals(RemovalError.REFERENCED, FamilyDetails.errorFor(ApiException(ApiFailure.CONFLICT, ApiErrorCodes.RECORD_REFERENCED)))
        assertEquals(RemovalError.CHANGED, FamilyDetails.errorFor(ApiException(ApiFailure.CONFLICT)))
        assertEquals(RemovalError.OFFLINE, FamilyDetails.errorFor(ApiException(ApiFailure.UNAVAILABLE)))
        assertEquals(RemovalError.FORBIDDEN, FamilyDetails.errorFor(ApiException(ApiFailure.FORBIDDEN)))
    }
}
