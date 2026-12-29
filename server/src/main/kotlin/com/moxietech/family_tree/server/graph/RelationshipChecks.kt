package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.relationships.Family
import com.moxietech.family_tree.relationships.ParentRelationProblem
import com.moxietech.family_tree.relationships.ParentRelations
import com.moxietech.family_tree.relationships.RelationshipGraph
import com.moxietech.family_tree.relationships.RelationshipProblem
import com.moxietech.family_tree.relationships.RelationshipRules
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.errors.ValidationException
import com.moxietech.family_tree.server.errors.parseUuidField
import com.moxietech.family_tree.server.permissions.WriteMode
import com.moxietech.family_tree.server.permissions.WriteScope
import kotlin.uuid.Uuid

/**
 * FT-113: the `:core` [RelationshipRules] checked in a relationship write's transaction,
 * after its authorization checks and before it changes anything. The tree's relationships
 * are read under [GraphWriteLock.relationships], so no other shape-checked write commits
 * between the check and this write's commit.
 *
 * - A cycle or the same person twice is a `400`, a duplicate link a `409`, each with its
 *   `ApiErrorCodes` code.
 * - More than two biological parents is a `409` ([ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS])
 *   until the request confirms it. A reviewer approving a proposal ([WriteMode.REVIEW])
 *   confirms by approving; a revert restores what was there, confirmed then.
 */
internal object RelationshipChecks {

    /** [read] for a write's checks: under [GraphWriteLock.relationships], as stored now. */
    fun load(treeUuid: Uuid): RelationshipGraph {
        GraphWriteLock.relationships(treeUuid)
        return read(treeUuid)
    }

    /**
     * Every family of [treeUuid] with its partners and child links (FT-112: per parent), without
     * a lock: for a read in its own snapshot (FT-156).
     */
    fun read(treeUuid: Uuid): RelationshipGraph {
        val links = UnionRepository.childrenByUnion(treeUuid)
        return RelationshipGraph(
            UnionRepository.listByTree(treeUuid).map { union ->
                Family(
                    id = union.id.value,
                    partners = listOfNotNull(union.partner1Id.value, union.partner2Id?.value),
                    children = links[union.id].orEmpty().associate { it.childId.value to ParentRelations.linkOf(it) },
                )
            },
        )
    }

    /**
     * Linking [child] to [unionUuid] with [link]'s relationships: a new link, or (FT-112)
     * new relationships for an existing one when [previous] is its stored link. Only a
     * relationship that makes someone a biological parent who wasn't one in this link can
     * add a biological parent, so nothing else is checked (or locked) for a change.
     */
    fun requireChildLink(
        scope: WriteScope,
        treeUuid: Uuid,
        unionUuid: Uuid,
        child: Uuid,
        link: ChildLink,
        confirmed: Boolean,
        previous: ChildLink? = null,
    ) {
        val newBiological = link.biologicalParents - previous?.biologicalParents.orEmpty()
        val warns = newBiological.isNotEmpty() && !confirmed && scope.mode != WriteMode.REVIEW
        if (previous != null && !warns) return
        val graph = load(treeUuid)
        val family = graph.family(unionUuid.toString()) ?: return
        if (previous == null) {
            RelationshipRules.childLinkProblem(graph, family.id, family.partners, child.toString())?.let { throw it.toException(unionUuid) }
        }
        if (warns) {
            val after = graph.with(family.copy(children = family.children + (child.toString() to link)))
            if (RelationshipRules.tooManyBiologicalParents(graph, after, child.toString())) {
                throw ConflictException(TOO_MANY_BIOLOGICAL_PARENTS_MESSAGE, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS)
            }
        }
    }

    /**
     * Giving [unionUuid] the partners [partners] (only when they change). FT-112: a partner who
     * leaves (replaced or removed) while a child has a relationship recorded to them is a `409`
     * ([ApiErrorCodes.PARENT_RELATION_RECORDED], user decision 2026-12-12); a newcomer starts
     * with no relationship to any child, so a partner change never adds a biological parent.
     */
    fun requirePartners(treeUuid: Uuid, unionUuid: Uuid, partners: List<Uuid>) {
        val graph = load(treeUuid)
        val ids = partners.map { it.toString() }
        RelationshipRules.partnersProblem(graph, unionUuid.toString(), ids)?.let { throw it.toException(unionUuid) }
        if (RelationshipRules.departingPartnerHasRelations(graph, unionUuid.toString(), ids)) {
            throw ConflictException(PARENT_RELATION_RECORDED_MESSAGE, ApiErrorCodes.PARENT_RELATION_RECORDED)
        }
    }

    /**
     * FT-112 (PR #82 review): the partners of [unionUuid] as they are once this write holds
     * [GraphWriteLock.relationships], which every partner change takes before its check, so no
     * partner can leave between this read and the write's commit. [authorized] are the partners
     * the write's branch checks used; if the family has changed since, the write is a `409`
     * (nothing written) rather than recording a relationship to someone who has left.
     */
    fun lockedPartners(treeUuid: Uuid, unionUuid: Uuid, authorized: List<Uuid>): List<Uuid> {
        GraphWriteLock.relationships(treeUuid)
        val current = TreeScopedLookups.requireUnion(treeUuid, unionUuid).partnerUuids()
        if (current.toSet() != authorized.toSet()) throw ConflictException(FAMILY_CHANGED_MESSAGE)
        return current
    }

    /**
     * FT-112: [entries] (a request's `parents`) read for a family with [partners]: IDs parsed
     * and canonical, each a partner once, relations known. Unknown relations are the usual
     * unknown-value `400`; a parent twice or outside the family a `400`
     * ([ApiErrorCodes.PARENT_OUTSIDE_FAMILY]).
     */
    fun readParents(partners: List<Uuid>, entries: List<ParentRelationDto>): ChildLink {
        val canonical = entries.map { it.copy(parentId = parseUuidField("parentId", it.parentId).toString()) }
        val read = ParentRelations.read(partners.map { it.toString() }, canonical)
        return when (read.problem) {
            null -> read.link!!
            ParentRelationProblem.UNKNOWN_RELATION -> throw unknownRelation(entries)
            ParentRelationProblem.DUPLICATE_PARENT, ParentRelationProblem.PARENT_OUTSIDE_FAMILY ->
                throw ValidationException(listOf(PARENT_OUTSIDE_FAMILY_MESSAGE), ApiErrorCodes.PARENT_OUTSIDE_FAMILY)
        }
    }

    /** FT-112: the relation names in [entries], checked before anything is read (a malformed body is refused first). */
    fun requireKnownRelations(entries: List<ParentRelationDto>) {
        if (entries.any { entry -> ChildRelation.entries.none { it.name == entry.relation } }) throw unknownRelation(entries)
    }

    private fun unknownRelation(entries: List<ParentRelationDto>): ValidationException {
        val raw = entries.first { entry -> ChildRelation.entries.none { it.name == entry.relation } }.relation
        return ValidationException(listOf("Unknown child relation '$raw'"))
    }

    /** [link] as the repository stores it. */
    fun ChildLink.toStored(): Map<Uuid, ChildRelation> = parents.mapKeys { (parent, _) -> Uuid.parse(parent) }

    /** [unionUuid]: the family a duplicate link names, as the FT-070 message always has. */
    fun RelationshipProblem.toException(unionUuid: Uuid? = null): RuntimeException = when (this) {
        RelationshipProblem.SAME_PERSON -> ValidationException(listOf(SAME_PERSON_MESSAGE), ApiErrorCodes.SAME_PERSON)
        RelationshipProblem.CYCLE -> ValidationException(listOf(CYCLE_MESSAGE), ApiErrorCodes.RELATIONSHIP_CYCLE)
        RelationshipProblem.DUPLICATE_CHILD_LINK -> ConflictException(duplicateMessage(unionUuid), ApiErrorCodes.DUPLICATE_CHILD_LINK)
    }

    fun duplicateMessage(unionUuid: Uuid?) = "This person is already a child of union $unionUuid"

    const val SAME_PERSON_MESSAGE = "A child can't be one of the family's partners, and a family's partners must be different people"
    const val PARENT_RELATION_RECORDED_MESSAGE =
        "A partner leaving this family still has a relationship recorded to one of its children; change those first"
    const val FAMILY_CHANGED_MESSAGE = "This family's partners changed while saving; load it again and review"
    const val PARENT_OUTSIDE_FAMILY_MESSAGE = "Each relationship must name a different partner of the family"
    const val CYCLE_MESSAGE = "This child is already a parent or ancestor of one of the family's partners"
    const val TOO_MANY_BIOLOGICAL_PARENTS_MESSAGE =
        "The child would have more than two biological parents; send the request again with confirmBiologicalParents to save it"
}
