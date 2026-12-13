package com.moxietech.family_tree.tree

import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.relationships.ParentRelations
import com.moxietech.family_tree.state.RelativeLink

/**
 * A partner and the type of their union. The type is shown even when the
 * partner is a redacted placeholder: the server keeps a union's type and links
 * visible and hides only its dates (FT-066).
 */
data class PartnerLink(val personId: String, val unionType: String)

/** A person's immediate family as read from the bundle's unions, for the side panel. */
data class Family(val parents: List<String>, val partners: List<PartnerLink>, val children: List<String>)

fun familyOf(graph: TreeGraphDto, personId: String): Family {
    val known = graph.people.mapTo(HashSet()) { it.id }
    val parents = graph.unions
        .filter { union -> union.children.any { it.childId == personId } }
        .flatMap { it.partners() }
    val own = graph.unions.filter { personId in it.partners() }
    val partners = own.flatMap { union ->
        union.partners().filter { it != personId && it in known }.map { PartnerLink(it, union.type) }
    }.distinct()
    val children = own.flatMap { union -> union.children.map { it.childId } }
    fun List<String>.clean() = filter { it in known && it != personId }.distinct()
    return Family(parents.clean(), partners, children.clean())
}

/**
 * FT-015: a parent whose side the user can open from a person, and the person's relationship
 * to that parent ([relation] is a `ChildRelation` name; FT-112: that parent's own entry, or
 * `RelativeLink.NOT_SPECIFIED` when the link records none to them).
 */
data class ParentSide(val parentId: String, val relation: String)

/**
 * FT-015 "Side of [parent]" shortcuts: one entry per recorded parent of [personId], so the
 * user picks whose side to open and nothing decides which parent is the mother or the
 * father. Partner positions and `sex` carry no meaning here.
 *
 * Birth parents come first, then adoptive, step and foster parents, then parents with no
 * relationship recorded (FT-112);
 * within a relation the bundle's union order and then partner order, only so the list is
 * stable. A parent linked through several unions is listed once, under their closest
 * relation. Hidden parents are included as the bundle's placeholders: the server still
 * redacts their side.
 */
fun parentSidesOf(graph: TreeGraphDto, personId: String): List<ParentSide> {
    val known = graph.people.mapTo(HashSet()) { it.id }
    val best = LinkedHashMap<String, String>()
    graph.unions.forEach { union ->
        union.children.filter { it.childId == personId }.forEach { link ->
            union.partners().filter { it in known && it != personId }.forEach { parent ->
                val current = best[parent]
                val relation = ParentRelations.linkOf(link).relationTo(parent)?.name ?: RelativeLink.NOT_SPECIFIED
                if (current == null || relationRank(relation) < relationRank(current)) best[parent] = relation
            }
        }
    }
    return best.entries
        .mapIndexed { index, (parent, relation) -> Triple(relationRank(relation), index, ParentSide(parent, relation)) }
        .sortedWith(compareBy({ it.first }, { it.second }))
        .map { it.third }
}

private fun relationRank(relation: String): Int = when (relation) {
    ChildRelation.BIRTH.name -> 0
    ChildRelation.ADOPTED.name -> 1
    ChildRelation.STEP.name -> 2
    ChildRelation.FOSTER.name -> 3
    else -> 4
}
