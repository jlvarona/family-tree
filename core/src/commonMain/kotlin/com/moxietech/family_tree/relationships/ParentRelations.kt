package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.UnionChild

/**
 * FT-111: how one child belongs to one family. Membership is the link itself (the family's
 * `UnionChild`); [parents] records the child's relationship to each parent of that family,
 * keyed by the parent's person ID, never by a partner slot, so the assertion follows the
 * person it is about. A partner of the family with no entry is "Not specified": the child
 * still belongs to the family (branches, side views and access are unchanged), and that
 * partner is not a biological parent. Nothing is ever filled in for a partner: adding a
 * second partner leaves the children's link to them "Not specified" until someone chooses.
 *
 * The entries are part of the link record: one version, one audit entry and one proposal
 * per change of the link (user decision, 2026-12-12).
 */
data class ChildLink(val parents: Map<String, ChildRelation> = emptyMap()) {

    /** The relationship recorded to [parent], or null for "Not specified". */
    fun relationTo(parent: String): ChildRelation? = parents[parent]

    /** The parents this link records as biological ([ChildRelation.BIRTH]). */
    val biologicalParents: Set<String> get() = parents.filterValues { it == ChildRelation.BIRTH }.keys

    /** The one relation every recorded parent shares, or null when they differ or none is recorded. */
    val sharedRelation: ChildRelation? get() = parents.values.toSet().singleOrNull()

    /** This link with [parent]'s relationship set to [relation] (null: "Not specified"), the others unchanged. */
    fun with(parent: String, relation: ChildRelation?): ChildLink =
        ChildLink(if (relation == null) parents - parent else parents + (parent to relation))

    companion object {
        /** The same [relation] to every partner in [partners]. */
        fun uniform(partners: List<String>, relation: ChildRelation): ChildLink = ChildLink(partners.associateWith { relation })
    }
}

/** Why the parent entries of a child link can't be saved (FT-111). */
enum class ParentRelationProblem {
    /** A relation name that isn't one of [ChildRelation]. */
    UNKNOWN_RELATION,

    /** The same parent listed twice. */
    DUPLICATE_PARENT,

    /** A relationship recorded to someone who isn't a partner of the family. */
    PARENT_OUTSIDE_FAMILY,
}

/** The parent entries read from a request: the [link], or the [problem] that refuses them. */
data class ParentRelationsRead(val link: ChildLink? = null, val problem: ParentRelationProblem? = null)

object ParentRelations {

    /**
     * Reads [entries] (a child link's `parents` as sent) for a family with [partners]: every
     * entry names a partner of the family, once, with a known relation. Partners left out are
     * "Not specified". Unknown relations first, then duplicates, then outsiders.
     */
    fun read(partners: List<String>, entries: List<ParentRelationDto>): ParentRelationsRead {
        val relations = entries.map { entry -> ChildRelation.entries.firstOrNull { it.name == entry.relation } }
        if (relations.any { it == null }) return ParentRelationsRead(problem = ParentRelationProblem.UNKNOWN_RELATION)
        if (entries.map { it.parentId }.toSet().size != entries.size) return ParentRelationsRead(problem = ParentRelationProblem.DUPLICATE_PARENT)
        if (entries.any { it.parentId !in partners }) return ParentRelationsRead(problem = ParentRelationProblem.PARENT_OUTSIDE_FAMILY)
        return ParentRelationsRead(link = ChildLink(entries.zip(relations).associate { (entry, relation) -> entry.parentId to relation!! }))
    }

    /** What is wrong with [link] for a family with [partners], or null: a relationship to someone outside the family. */
    fun problem(partners: List<String>, link: ChildLink): ParentRelationProblem? =
        if (link.parents.keys.any { it !in partners }) ParentRelationProblem.PARENT_OUTSIDE_FAMILY else null

    /** [dto]'s entries as a [ChildLink]; an entry with a relation this version doesn't know is left out. */
    fun linkOf(dto: UnionChildDto): ChildLink = ChildLink(
        dto.parents.mapNotNull { entry -> ChildRelation.entries.firstOrNull { it.name == entry.relation }?.let { entry.parentId to it } }.toMap(),
    )

    /** A stored link's entries as a [ChildLink]. */
    fun linkOf(child: UnionChild): ChildLink = ChildLink(child.parents.mapKeys { (parent, _) -> parent.value })

    /** [link] as the API sends it: one entry per recorded parent, in [partners] order ("Not specified" partners left out). */
    fun toDtos(partners: List<String>, link: ChildLink): List<ParentRelationDto> =
        partners.mapNotNull { parent -> link.relationTo(parent)?.let { ParentRelationDto(parent, it.name) } }
}
