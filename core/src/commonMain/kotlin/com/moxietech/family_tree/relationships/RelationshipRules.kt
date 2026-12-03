package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.domain.ChildRelation

/**
 * FT-113 (FT-110 contract §3.5): the graph rules every relationship write checks, on the
 * server in the write's transaction and in the editor before sending. People and families
 * are plain IDs, so both the server's records and the client's bundle can build a
 * [RelationshipGraph].
 */
data class Family(
    val id: String,
    /** One or two partners. */
    val partners: List<String>,
    /** Each child of the family and how they belong to it. */
    val children: Map<String, ChildRelation>,
)

class RelationshipGraph(families: Collection<Family>) {
    private val byId: Map<String, Family> = families.associateBy { it.id }
    private val familiesOfPartner: Map<String, List<Family>> =
        families.flatMap { family -> family.partners.map { it to family } }.groupBy({ it.first }, { it.second })

    fun family(id: String): Family? = byId[id]

    val families: Collection<Family> get() = byId.values

    /**
     * Everyone below [person] through any child link (birth, adopted, step or foster),
     * [person] excluded. Each person is expanded once, so cyclic data still terminates.
     */
    fun descendantsOf(person: String): Set<String> {
        val found = mutableSetOf<String>()
        val queue = ArrayDeque(listOf(person))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            for (family in familiesOfPartner[next].orEmpty()) {
                for (child in family.children.keys) if (found.add(child)) queue += child
            }
        }
        return found
    }

    /** The distinct people who are [child]'s partners-as-parents in a family where the child is [ChildRelation.BIRTH]. */
    fun biologicalParentsOf(child: String): Set<String> =
        byId.values.filter { it.children[child] == ChildRelation.BIRTH }.flatMapTo(mutableSetOf()) { it.partners }

    /** This graph with [family] added or replaced. */
    fun with(family: Family): RelationshipGraph = RelationshipGraph(byId.values.filter { it.id != family.id } + family)
}

/** Why a relationship can't be saved, as an API error code ([com.moxietech.family_tree.api.ApiErrorCodes]). */
enum class RelationshipProblem {
    /** The child is one of the family's partners, or the same person is in both partner slots. */
    SAME_PERSON,

    /** The child is already a parent or ancestor of one of the family's partners. */
    CYCLE,

    /** The child is already in this family. */
    DUPLICATE_CHILD_LINK,
}

object RelationshipRules {

    /** The most biological parents a child can have without the editor confirming it. */
    const val MAX_BIOLOGICAL_PARENTS = 2

    /**
     * What blocks linking [child] to a family with [partners] ([familyId] null: a family
     * not saved yet), or null. Same person first, then a duplicate link, then a cycle.
     */
    fun childLinkProblem(graph: RelationshipGraph, familyId: String?, partners: List<String>, child: String): RelationshipProblem? {
        if (child in partners) return RelationshipProblem.SAME_PERSON
        if (familyId != null && graph.family(familyId)?.children?.containsKey(child) == true) {
            return RelationshipProblem.DUPLICATE_CHILD_LINK
        }
        val below = graph.descendantsOf(child)
        if (partners.any { it in below }) return RelationshipProblem.CYCLE
        return null
    }

    /**
     * What blocks giving family [familyId] the partners [partners] (an edit that changes
     * them), or null: a child of the family as a partner, or a partner below one of its
     * children.
     */
    fun partnersProblem(graph: RelationshipGraph, familyId: String, partners: List<String>): RelationshipProblem? {
        if (partners.size != partners.toSet().size) return RelationshipProblem.SAME_PERSON
        val children = graph.family(familyId)?.children?.keys.orEmpty()
        if (partners.any { it in children }) return RelationshipProblem.SAME_PERSON
        if (children.any { child -> graph.descendantsOf(child).any { it in partners } }) return RelationshipProblem.CYCLE
        return null
    }

    /**
     * Whether [after] (the graph once the change is made) gives [child] more than
     * [MAX_BIOLOGICAL_PARENTS] distinct biological parents while [before] didn't
     * already. A warning: saving needs the editor's confirmation (FT-110 §3.5).
     */
    fun tooManyBiologicalParents(before: RelationshipGraph, after: RelationshipGraph, child: String): Boolean {
        val now = after.biologicalParentsOf(child)
        return now.size > MAX_BIOLOGICAL_PARENTS && now != before.biologicalParentsOf(child)
    }
}
