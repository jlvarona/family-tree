package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.ChildRelation.ADOPTED
import com.moxietech.family_tree.domain.ChildRelation.BIRTH
import com.moxietech.family_tree.domain.ChildRelation.FOSTER
import com.moxietech.family_tree.domain.ChildRelation.STEP
import com.moxietech.family_tree.merge.PersonMerge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * FT-111: a child's relationship to each parent of a family (E11's blended family).
 *
 *   ana + pedro  ->  sofia (biological to both)
 *   ana + luis   ->  sofia (biological to Ana, step to Luis), mateo (step to Ana, biological to Luis)
 *   elena        ->  lucas (foster)                                  (a one-parent family)
 */
class ParentRelationsTest {

    private fun link(vararg parents: Pair<String, ChildRelation>) = ChildLink(parents.toMap())

    private val ap = Family("AP", listOf("ana", "pedro"), mapOf("sofia" to link("ana" to BIRTH, "pedro" to BIRTH)))
    private val al = Family(
        "AL",
        listOf("ana", "luis"),
        mapOf("sofia" to link("ana" to BIRTH, "luis" to STEP), "mateo" to link("ana" to STEP, "luis" to BIRTH)),
    )
    private val e = Family("E", listOf("elena"), mapOf("lucas" to link("elena" to FOSTER)))
    private val graph = RelationshipGraph(listOf(ap, al, e))

    @Test
    fun aBlendedFamilyKeepsEachChildsBiologicalParents() {
        assertEquals(setOf("ana", "pedro"), graph.biologicalParentsOf("sofia"), "Luis is Sofía's stepparent, not a third biological parent")
        assertEquals(setOf("luis"), graph.biologicalParentsOf("mateo"))
        assertEquals(STEP, al.children.getValue("sofia").relationTo("luis"))
        assertEquals(BIRTH, al.children.getValue("mateo").relationTo("luis"), "a sibling's opposite types are their own")
        assertNull(al.children.getValue("sofia").sharedRelation, "no family-level relation once they differ")
    }

    @Test
    fun changingOneParentsRelationshipLeavesTheOtherAndTheSiblingsAlone() {
        val changed = al.copy(children = al.children + ("sofia" to al.children.getValue("sofia").with("luis", ADOPTED)))
        assertEquals(link("ana" to BIRTH, "luis" to ADOPTED), changed.children["sofia"])
        assertEquals(al.children["mateo"], changed.children["mateo"])
        assertEquals(setOf("ana", "pedro"), graph.with(changed).biologicalParentsOf("sofia"))
    }

    @Test
    fun aOneParentFamilyAndSeveralFamiliesForOneChild() {
        assertEquals(emptySet(), graph.biologicalParentsOf("lucas"), "foster is not biological")
        assertEquals(listOf("AP", "AL"), FamilyChoices.familiesOfChild(graph, "sofia").map { it.id })
        assertEquals(listOf("ana", "pedro", "luis"), FamilyChoices.parentsOf(graph, "sofia"), "every parent, whatever the relation")
    }

    @Test
    fun notSpecifiedIsMembershipWithoutAnAssertion() {
        // Sofía linked to Ana and Luis with nothing recorded for Luis.
        val partly = graph.with(al.copy(children = al.children + ("sofia" to link("ana" to BIRTH))))
        val sofia = partly.family("AL")!!.children.getValue("sofia")
        assertNull(sofia.relationTo("luis"))
        assertEquals(setOf("ana", "pedro"), partly.biologicalParentsOf("sofia"))
        assertTrue("sofia" in partly.descendantsOf("luis"), "still Luis's family: branches and side views don't change")
        assertEquals(listOf(ParentRelationDto("ana", "BIRTH")), ParentRelations.toDtos(listOf("ana", "luis"), sofia))
    }

    @Test
    fun aNewPartnerIsNotGivenTheOtherParentsRelationship() {
        val withMarta = e.withPartners(listOf("elena", "marta"))
        assertEquals(link("elena" to FOSTER), withMarta.children["lucas"], "Marta starts as Not specified")
        assertFalse(RelationshipRules.departingPartnerHasRelations(RelationshipGraph(listOf(e)), "E", listOf("elena", "marta")))
    }

    @Test
    fun aPartnerWithARecordedRelationshipCantBeReplacedOrRemoved() {
        assertTrue(RelationshipRules.departingPartnerHasRelations(graph, "AL", listOf("ana", "pedro")), "Luis replaced")
        assertTrue(RelationshipRules.departingPartnerHasRelations(graph, "AL", listOf("ana")), "Luis removed")
        assertFalse(RelationshipRules.departingPartnerHasRelations(graph, "AL", listOf("luis", "ana")), "the same partners in another order")
        // With nothing recorded to Luis, he may leave, and nothing moves to his replacement.
        val notSpecified = al.copy(children = mapOf("sofia" to link("ana" to BIRTH)))
        val g = RelationshipGraph(listOf(notSpecified))
        assertFalse(RelationshipRules.departingPartnerHasRelations(g, "AL", listOf("ana", "pedro")))
        assertEquals(link("ana" to BIRTH), notSpecified.withPartners(listOf("ana", "pedro")).children["sofia"])
    }

    @Test
    fun biologicalParentsAreCountedPerParent() {
        // Sofía in a third family, Marta + Luis: step to both, then biological to Marta.
        val ml = Family("ML", listOf("marta", "luis"), mapOf("sofia" to link("marta" to STEP, "luis" to STEP)))
        val before = graph.with(ml)
        assertEquals(setOf("ana", "pedro"), before.biologicalParentsOf("sofia"))
        val after = before.with(ml.copy(children = mapOf("sofia" to link("marta" to BIRTH, "luis" to STEP))))
        assertEquals(setOf("ana", "pedro", "marta"), after.biologicalParentsOf("sofia"), "only Marta counts, not her partner")
        assertTrue(RelationshipRules.tooManyBiologicalParents(before, after, "sofia"))
        // Ana counted once, though she is Sofía's biological parent in two families.
        val again = graph.with(al.copy(children = al.children + ("sofia" to link("ana" to BIRTH, "luis" to BIRTH))))
        assertTrue(RelationshipRules.tooManyBiologicalParents(graph, again, "sofia"))
        assertFalse(RelationshipRules.tooManyBiologicalParents(graph, graph, "sofia"))
    }

    @Test
    fun anAssertionForSomeoneOutsideTheFamilyIsNeverCounted() {
        val stray = graph.with(e.copy(children = mapOf("lucas" to link("elena" to FOSTER, "ana" to BIRTH))))
        assertEquals(emptySet(), stray.biologicalParentsOf("lucas"))
        assertEquals(ParentRelationProblem.PARENT_OUTSIDE_FAMILY, ParentRelations.problem(listOf("elena"), link("ana" to BIRTH)))
        assertNull(ParentRelations.problem(listOf("ana", "luis"), link("ana" to BIRTH)))
    }

    @Test
    fun selfParentingAndRoleReversalAreStillRefused() {
        assertEquals(RelationshipProblem.SAME_PERSON, RelationshipRules.childLinkProblem(graph, "AL", al.partners, "ana"))
        // Sofía is Ana's child (by any relation), so Ana can't become Sofía's child.
        val sofiaFamily = Family("S", listOf("sofia"), emptyMap())
        assertEquals(RelationshipProblem.CYCLE, RelationshipRules.childLinkProblem(graph.with(sofiaFamily), "S", listOf("sofia"), "ana"))
        // Also through a step link alone: Mateo is only Ana's stepchild.
        val mateoFamily = Family("M", listOf("mateo"), emptyMap())
        assertEquals(RelationshipProblem.CYCLE, RelationshipRules.childLinkProblem(graph.with(mateoFamily), "M", listOf("mateo"), "ana"))
    }

    @Test
    fun theApiEntriesAreRead() {
        val partners = listOf("ana", "luis")
        assertEquals(
            link("ana" to BIRTH, "luis" to STEP),
            ParentRelations.read(partners, listOf(ParentRelationDto("ana", "BIRTH"), ParentRelationDto("luis", "STEP"))).link,
        )
        assertEquals(ChildLink(), ParentRelations.read(partners, emptyList()).link, "both Not specified")
        assertEquals(
            ParentRelationProblem.UNKNOWN_RELATION,
            ParentRelations.read(partners, listOf(ParentRelationDto("ana", "BIOLOGICAL"))).problem,
        )
        assertEquals(
            ParentRelationProblem.DUPLICATE_PARENT,
            ParentRelations.read(partners, listOf(ParentRelationDto("ana", "BIRTH"), ParentRelationDto("ana", "STEP"))).problem,
        )
        assertEquals(
            ParentRelationProblem.PARENT_OUTSIDE_FAMILY,
            ParentRelations.read(partners, listOf(ParentRelationDto("pedro", "BIRTH"))).problem,
        )
    }

    @Test
    fun milestoneARecordsReadAsTheSameRelationToEveryPartner() {
        val uniform = Family.uniform("AL", listOf("ana", "luis"), mapOf("sofia" to ADOPTED))
        assertEquals(link("ana" to ADOPTED, "luis" to ADOPTED), uniform.children["sofia"])
        assertEquals(ADOPTED, uniform.children.getValue("sofia").sharedRelation)
        assertEquals(link("ana" to BIRTH, "luis" to BIRTH), uniform.withChild("mateo", BIRTH).children["mateo"])
    }

    @Test
    fun mergingTwoChildrenOfTheSameFamily() {
        val survivor = link("ana" to BIRTH)
        assertFalse(PersonMerge.childLinksConflict(survivor, link("luis" to STEP)), "Not specified contradicts nothing")
        assertEquals(link("ana" to BIRTH, "luis" to STEP), PersonMerge.mergedChildLink(survivor, link("luis" to STEP)))
        assertFalse(PersonMerge.childLinksConflict(survivor, link("ana" to BIRTH, "luis" to STEP)))
        assertTrue(PersonMerge.childLinksConflict(survivor, link("ana" to ADOPTED)), "two relationships to the same parent")
        assertFailsWith<IllegalArgumentException> { PersonMerge.mergedChildLink(survivor, link("ana" to ADOPTED)) }
    }

    @Test
    fun mergingAParentMovesTheirAssertionsToTheSurvivor() {
        val sofia = al.children.getValue("sofia")
        assertEquals(link("ana" to BIRTH, "luis2" to STEP), PersonMerge.childLinkAfterParentMerge(sofia, survivorId = "luis2", retiredId = "luis"))
        assertEquals(sofia, PersonMerge.childLinkAfterParentMerge(sofia, survivorId = "luis2", retiredId = "pedro"), "nothing recorded to the retired person")
        assertFailsWith<IllegalArgumentException> { PersonMerge.childLinkAfterParentMerge(sofia, survivorId = "ana", retiredId = "luis") }
    }
}
