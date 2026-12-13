package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.ChildRelation.ADOPTED
import com.moxietech.family_tree.domain.ChildRelation.BIRTH
import com.moxietech.family_tree.domain.ChildRelation.STEP
import com.moxietech.family_tree.domain.UnionEndReason
import com.moxietech.family_tree.domain.UnionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * FT-113: the relationship rules of the FT-110 contract (§3.5).
 *
 *   gp1 + gp2  ->  mum (birth), aunt (birth)
 *   mum + dad  ->  me (birth), sib (adopted)
 *   aunt       ->  cousin (step)              (a one-parent family)
 */
class RelationshipRulesTest {

    private fun family(id: String, vararg partners: String, children: Map<String, ChildRelation> = emptyMap()) =
        Family.uniform(id, partners.toList(), children)

    private val graph = RelationshipGraph(
        listOf(
            family("G", "gp1", "gp2", children = mapOf("mum" to BIRTH, "aunt" to BIRTH)),
            family("P", "mum", "dad", children = mapOf("me" to BIRTH, "sib" to ADOPTED)),
            family("A", "aunt", children = mapOf("cousin" to STEP)),
        ),
    )

    @Test
    fun descendantsFollowEveryRelation() {
        assertEquals(setOf("mum", "aunt", "me", "sib", "cousin"), graph.descendantsOf("gp1"))
        assertEquals(emptySet(), graph.descendantsOf("me"))
    }

    @Test
    fun descendantsTerminateOnCyclicData() {
        val cyclic = RelationshipGraph(listOf(family("X", "a", children = mapOf("b" to BIRTH)), family("Y", "b", children = mapOf("a" to BIRTH))))
        assertEquals(setOf("a", "b"), cyclic.descendantsOf("a"))
    }

    @Test
    fun childLinkProblems() {
        assertEquals(RelationshipProblem.SAME_PERSON, RelationshipRules.childLinkProblem(graph, "P", listOf("mum", "dad"), "dad"))
        assertEquals(RelationshipProblem.DUPLICATE_CHILD_LINK, RelationshipRules.childLinkProblem(graph, "P", listOf("mum", "dad"), "me"))
        // gp1 is an ancestor of mum: gp1 can't be mum's child, by any relation.
        assertEquals(RelationshipProblem.CYCLE, RelationshipRules.childLinkProblem(graph, "P", listOf("mum", "dad"), "gp1"))
        // A family not saved yet (the one-step save) has no links to duplicate.
        assertEquals(RelationshipProblem.CYCLE, RelationshipRules.childLinkProblem(graph, null, listOf("cousin"), "aunt"))
        assertNull(RelationshipRules.childLinkProblem(graph, "A", listOf("aunt"), "me"))
        assertNull(RelationshipRules.childLinkProblem(graph, null, listOf("dad", "stranger"), "cousin"))
    }

    @Test
    fun partnersProblems() {
        assertEquals(RelationshipProblem.SAME_PERSON, RelationshipRules.partnersProblem(graph, "P", listOf("mum", "me")))
        assertEquals(RelationshipProblem.SAME_PERSON, RelationshipRules.partnersProblem(graph, "P", listOf("dad", "dad")))
        // cousin descends from aunt, a child of G.
        assertEquals(RelationshipProblem.CYCLE, RelationshipRules.partnersProblem(graph, "G", listOf("gp1", "cousin")))
        assertNull(RelationshipRules.partnersProblem(graph, "G", listOf("gp1", "stranger")))
    }

    @Test
    fun biologicalParentsCountDistinctPeopleOfBirthLinks() {
        assertEquals(setOf("mum", "dad"), graph.biologicalParentsOf("me"))
        assertEquals(emptySet(), graph.biologicalParentsOf("sib"))
        assertEquals(emptySet(), graph.biologicalParentsOf("cousin"))
    }

    @Test
    fun aThirdBiologicalParentWarns() {
        val withLoner = graph.with(family("L", "loner", children = mapOf("me" to BIRTH)))
        assertTrue(RelationshipRules.tooManyBiologicalParents(graph, withLoner, "me"))
        // Adopted alongside the birth family: no warning.
        val adopted = graph.with(family("L", "loner", children = mapOf("me" to ADOPTED)))
        assertFalse(RelationshipRules.tooManyBiologicalParents(graph, adopted, "me"))
        // A second family of the same two parents adds no one new.
        val again = graph.with(family("P2", "dad", "mum", children = mapOf("me" to BIRTH)))
        assertFalse(RelationshipRules.tooManyBiologicalParents(graph, again, "me"))
        // Changing an adoptive link to biological counts too (computed on the graph after the change).
        val sibBirth = graph.with(family("S", "x", "y", children = mapOf("sib" to BIRTH)))
        val sibChanged = sibBirth.with(family("P", "mum", "dad", children = mapOf("me" to BIRTH, "sib" to BIRTH)))
        assertTrue(RelationshipRules.tooManyBiologicalParents(sibBirth, sibChanged, "sib"))
    }

    @Test
    fun unionKindsReadTheFormerDivorcedType() {
        val errors = mutableListOf<String>()
        assertEquals(UnionKinds.Parsed(UnionType.MARRIED, UnionEndReason.DIVORCE), UnionKinds.parse("DIVORCED", null, errors))
        assertEquals(UnionKinds.Parsed(UnionType.MARRIED, UnionEndReason.DEATH), UnionKinds.parse("DIVORCED", "DEATH", errors))
        assertEquals(UnionKinds.Parsed(UnionType.PARTNERS, null), UnionKinds.parse("PARTNERS", null, errors))
        assertEquals(UnionKinds.Parsed(UnionType.UNKNOWN, UnionEndReason.UNKNOWN), UnionKinds.parse("UNKNOWN", "UNKNOWN", errors))
        assertEquals(emptyList(), errors)
        assertNull(UnionKinds.parse("ENGAGED", null, errors))
        assertNull(UnionKinds.parse("MARRIED", "WIDOWED", errors))
        assertEquals(listOf("Unknown union type 'ENGAGED'", "Unknown end reason 'WIDOWED'"), errors)
    }
}
