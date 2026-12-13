package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.relationships.Family
import com.moxietech.family_tree.relationships.RelationshipGraph
import com.moxietech.family_tree.relationships.RelationshipProblem
import com.moxietech.family_tree.relationships.RelationshipRules
import com.moxietech.family_tree.server.errors.ConflictException
import com.moxietech.family_tree.server.errors.ValidationException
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

    /** Every family of [treeUuid] with its partners and child links, as stored now. */
    fun load(treeUuid: Uuid): RelationshipGraph {
        GraphWriteLock.relationships(treeUuid)
        val links = UnionRepository.childrenByUnion(treeUuid)
        return RelationshipGraph(
            UnionRepository.listByTree(treeUuid).map { union ->
                Family.uniform(
                    id = union.id.value,
                    partners = listOfNotNull(union.partner1Id.value, union.partner2Id?.value),
                    children = links[union.id].orEmpty().associate { it.childId.value to it.relation },
                )
            },
        )
    }

    /** Linking [child] to [unionUuid] with [relation] (a new link, or a changed relation when [relinking]). */
    fun requireChildLink(
        scope: WriteScope,
        treeUuid: Uuid,
        unionUuid: Uuid,
        child: Uuid,
        relation: ChildRelation,
        confirmed: Boolean,
        relinking: Boolean = false,
    ) {
        val warns = relation == ChildRelation.BIRTH && !confirmed && scope.mode != WriteMode.REVIEW
        // A changed relation can only add a biological parent: nothing to check (or lock) otherwise.
        if (relinking && !warns) return
        val graph = load(treeUuid)
        val family = graph.family(unionUuid.toString()) ?: return
        if (!relinking) {
            RelationshipRules.childLinkProblem(graph, family.id, family.partners, child.toString())?.let { throw it.toException(unionUuid) }
        }
        if (warns) {
            val after = graph.with(family.withChild(child.toString(), relation))
            if (RelationshipRules.tooManyBiologicalParents(graph, after, child.toString())) {
                throw ConflictException(TOO_MANY_BIOLOGICAL_PARENTS_MESSAGE, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS)
            }
        }
    }

    /**
     * Giving [unionUuid] the partners [partners] (only when they change). New partners are
     * new biological parents of the family's biological children, so each of them is
     * checked like a new link (PR #40 review).
     */
    fun requirePartners(scope: WriteScope, treeUuid: Uuid, unionUuid: Uuid, partners: List<Uuid>, confirmed: Boolean) {
        val graph = load(treeUuid)
        val ids = partners.map { it.toString() }
        RelationshipRules.partnersProblem(graph, unionUuid.toString(), ids)?.let { throw it.toException(unionUuid) }
        if (confirmed || scope.mode == WriteMode.REVIEW) return
        val family = graph.family(unionUuid.toString()) ?: return
        // Today's records hold one family-level relation, which applies to the new partners too.
        val relations = family.children.mapValues { (_, link) -> link.sharedRelation }
        val after = graph.with(Family.uniform(family.id, ids, relations.filterValues { it != null }.mapValues { it.value!! }))
        val warns = relations.any { (child, relation) ->
            relation == ChildRelation.BIRTH && RelationshipRules.tooManyBiologicalParents(graph, after, child)
        }
        if (warns) throw ConflictException(TOO_MANY_BIOLOGICAL_PARENTS_MESSAGE, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS)
    }

    /** [unionUuid]: the family a duplicate link names, as the FT-070 message always has. */
    fun RelationshipProblem.toException(unionUuid: Uuid? = null): RuntimeException = when (this) {
        RelationshipProblem.SAME_PERSON -> ValidationException(listOf(SAME_PERSON_MESSAGE), ApiErrorCodes.SAME_PERSON)
        RelationshipProblem.CYCLE -> ValidationException(listOf(CYCLE_MESSAGE), ApiErrorCodes.RELATIONSHIP_CYCLE)
        RelationshipProblem.DUPLICATE_CHILD_LINK -> ConflictException(duplicateMessage(unionUuid), ApiErrorCodes.DUPLICATE_CHILD_LINK)
    }

    fun duplicateMessage(unionUuid: Uuid?) = "This person is already a child of union $unionUuid"

    const val SAME_PERSON_MESSAGE = "A child can't be one of the family's partners, and a family's partners must be different people"
    const val CYCLE_MESSAGE = "This child is already a parent or ancestor of one of the family's partners"
    const val TOO_MANY_BIOLOGICAL_PARENTS_MESSAGE =
        "The child would have more than two biological parents; send the request again with confirmBiologicalParents to save it"
}
