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
    /**
     * Each child of the family and their link to it: membership, with the child's
     * relationship to each partner (FT-111; a partner without one is "Not specified").
     */
    val children: Map<String, ChildLink>,
) {
    /**
     * This family with [child] linked as [relation] to every partner: Milestone A's
     * family-level relation, which the server and the editor still send until FT-112/FT-142.
     */
    fun withChild(child: String, relation: ChildRelation): Family =
        copy(children = children + (child to ChildLink.uniform(partners, relation)))

    /**
     * This family with [partners] instead (FT-111): every child keeps exactly the
     * relationships recorded to the partners who stay, and has none ("Not specified") to a
     * newcomer, so nothing is copied from one parent to another. Check
     * [RelationshipRules.departingPartnerHasRelations] first: a departing partner's recorded
     * relationships would otherwise disappear.
     */
    fun withPartners(partners: List<String>): Family =
        copy(partners = partners, children = children.mapValues { (_, link) -> ChildLink(link.parents.filterKeys { it in partners }) })

    companion object {
        /** A family whose children each have one family-level relation to every partner (Milestone A records). */
        fun uniform(id: String, partners: List<String>, children: Map<String, ChildRelation>): Family =
            Family(id, partners, children.mapValues { (_, relation) -> ChildLink.uniform(partners, relation) })
    }
}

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

    /**
     * The distinct people [child] is recorded as the biological child ([ChildRelation.BIRTH])
     * of, counted per parent across all of the child's families (FT-111): Sofía, biological to
     * Ana and Pedro in their family and to Ana but step to Luis in Ana and Luis's, has two.
     * Only partners of the family count, and "Not specified" never does.
     */
    fun biologicalParentsOf(child: String): Set<String> =
        byId.values.flatMapTo(mutableSetOf()) { family ->
            family.children[child]?.biologicalParents.orEmpty().filter { it in family.partners }
        }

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
     * FT-111 (user decision, 2026-12-12): whether giving family [familyId] the partners
     * [partners] is refused because a partner who leaves (replaced or removed) still has a
     * relationship recorded to a child of the family, which would otherwise move to nobody or
     * disappear (`409`, `ApiErrorCodes.PARENT_RELATION_RECORDED`). Partners whose children's link to them is "Not specified" may leave,
     * and a newcomer starts with no relationship to anyone ([Family.withPartners]). Wired into
     * union updates with the per-parent records (FT-112): on today's family-level records every
     * partner has one, so it would refuse every partner change of a family with children.
     */
    fun departingPartnerHasRelations(graph: RelationshipGraph, familyId: String, partners: List<String>): Boolean {
        val family = graph.family(familyId) ?: return false
        val leaving = family.partners - partners.toSet()
        return family.children.values.any { link -> leaving.any { link.relationTo(it) != null } }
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
