package com.moxietech.family_tree.relationships

/**
 * FT-114 (FT-110 contract §3.3–§3.4): which families the relationship editor offers. Pure
 * reads of a [RelationshipGraph], in the graph's family order, so the editor and its tests
 * agree on what is listed and in which order. Nothing here picks a family silently: when
 * several match, the editor asks.
 */
object FamilyChoices {

    /** The families whose partners are exactly [parents] (one or two people, in either order). */
    fun familiesOf(graph: RelationshipGraph, parents: List<String>): List<Family> {
        val wanted = parents.toSet()
        if (wanted.isEmpty() || wanted.size != parents.size) return emptyList()
        return graph.families.filter { it.partners.size == parents.size && it.partners.toSet() == wanted }
    }

    /** The families [child] belongs to, by any relation. */
    fun familiesOfChild(graph: RelationshipGraph, child: String): List<Family> =
        graph.families.filter { child in it.children }

    /** [child]'s distinct parents (the partners of every family the child belongs to), each once. */
    fun parentsOf(graph: RelationshipGraph, child: String): List<String> =
        familiesOfChild(graph, child).flatMap { it.partners }.filter { it != child }.distinct()

    /**
     * [person]'s partners, each once, in the order of their families: the editor lists them
     * first when choosing a child's other parent (§3.3).
     */
    fun partnersOf(graph: RelationshipGraph, person: String): List<String> =
        graph.families.filter { person in it.partners }.flatMap { it.partners }.filter { it != person }.distinct()

    /**
     * *Add sibling* (§3.4) with one shared parent: the families of [sharedParent] and
     * [otherParent] (null: only the shared parent is known). Never a family of the shared
     * parent with someone else, so a half-sibling is never linked to the other family.
     */
    fun halfSiblingFamilies(graph: RelationshipGraph, sharedParent: String, otherParent: String?): List<Family> =
        familiesOf(graph, listOfNotNull(sharedParent, otherParent))

    /**
     * Whether choosing [otherParent] with [sharedParent] for a half-sibling names a family
     * [sibling] already belongs to: "That is Sofía's own family, so they are full siblings."
     */
    fun isOwnFamily(graph: RelationshipGraph, sibling: String, sharedParent: String, otherParent: String?): Boolean =
        halfSiblingFamilies(graph, sharedParent, otherParent).any { sibling in it.children }
}
