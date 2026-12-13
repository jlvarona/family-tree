package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.domain.ChildRelation.ADOPTED
import com.moxietech.family_tree.domain.ChildRelation.BIRTH
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * FT-114: what the relationship editor offers (FT-110 §3.3–§3.4).
 *
 *   ana + luis   ->  sofia (birth)          (family AL)
 *   ana + luis   ->                          (family AL2, a second partnership)
 *   ana + pedro  ->  diego (birth)          (family AP)
 *   pedro        ->  lucas (adopted)         (family P, one parent)
 */
class FamilyChoicesTest {

    private val graph = RelationshipGraph(
        listOf(
            Family.uniform("AL", listOf("ana", "luis"), mapOf("sofia" to BIRTH)),
            Family.uniform("AL2", listOf("luis", "ana"), emptyMap()),
            Family.uniform("AP", listOf("ana", "pedro"), mapOf("diego" to BIRTH)),
            Family.uniform("P", listOf("pedro"), mapOf("lucas" to ADOPTED)),
        ),
    )

    @Test
    fun familiesMatchTheExactPartnersInEitherOrder() {
        assertEquals(listOf("AL", "AL2"), FamilyChoices.familiesOf(graph, listOf("luis", "ana")).map { it.id })
        assertEquals(listOf("P"), FamilyChoices.familiesOf(graph, listOf("pedro")).map { it.id })
        // Ana alone has no one-parent family; the same person twice matches nothing.
        assertEquals(emptyList(), FamilyChoices.familiesOf(graph, listOf("ana")))
        assertEquals(emptyList(), FamilyChoices.familiesOf(graph, listOf("ana", "ana")))
    }

    @Test
    fun parentsAndPartnersAreListedOnceInFamilyOrder() {
        assertEquals(listOf("ana", "luis"), FamilyChoices.parentsOf(graph, "sofia"))
        assertEquals(emptyList(), FamilyChoices.parentsOf(graph, "ana"))
        assertEquals(listOf("luis", "pedro"), FamilyChoices.partnersOf(graph, "ana"))
        assertEquals(listOf("ana"), FamilyChoices.partnersOf(graph, "pedro"))
    }

    @Test
    fun aHalfSiblingNeverJoinsTheFamilyWithTheOtherSecondParent() {
        // Diego, Sofía's half-brother through Ana: Ana + Pedro, never Ana + Luis.
        assertEquals(listOf("AP"), FamilyChoices.halfSiblingFamilies(graph, "ana", "pedro").map { it.id })
        assertFalse(FamilyChoices.isOwnFamily(graph, "sofia", "ana", "pedro"))
        // Unspecified other parent: Ana's one-parent family, none yet.
        assertEquals(emptyList(), FamilyChoices.halfSiblingFamilies(graph, "ana", null))
        // Choosing Sofía's own other parent: they are full siblings.
        assertTrue(FamilyChoices.isOwnFamily(graph, "sofia", "ana", "luis"))
    }
}
