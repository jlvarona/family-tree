package com.moxietech.family_tree.server

import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.domain.UnionId
import com.moxietech.family_tree.server.graph.UnionService

/** FT-112 test support: [relation] recorded to every partner of this union (the former family-level relation). */
fun UnionDto.toEveryParent(relation: String): List<ParentRelationDto> =
    listOfNotNull(partner1Id, partner2Id).map { ParentRelationDto(it, relation) }

/** FT-112 test support: [relation] recorded to each of [parents]. */
fun relationTo(relation: String, vararg parents: String): List<ParentRelationDto> = parents.map { ParentRelationDto(it, relation) }

/** FT-112 test support: no relationship recorded to any parent ("Not specified"). */
val NOT_SPECIFIED: List<ParentRelationDto> = emptyList()

/** FT-112 test support: the link's relationship to [parent], or null for "Not specified". */
fun UnionChildDto.relationTo(parent: String): String? = parents.firstOrNull { it.parentId == parent }?.relation

/** FT-112 test support: the one relation every recorded parent shares, or null. */
val UnionChildDto.sharedRelation: String? get() = parents.map { it.relation }.toSet().singleOrNull()

/**
 * FT-112 test support: the owner records nothing more to [leaving] for every child of [unionId],
 * so that partner may leave the family (`PARENT_RELATION_RECORDED` otherwise).
 */
suspend fun forgetRelationsTo(treeId: TreeId, owner: AccountId, unionId: String, leaving: String) {
    val union = UnionService.listUnions(treeId, owner).single { it.id == unionId }
    for (child in union.children.filter { link -> link.parents.any { it.parentId == leaving } }) {
        UnionService.updateChild(
            treeId, UnionId(unionId), PersonId(child.childId), owner,
            UpdateUnionChildRequest(child.parents.filter { it.parentId != leaving }, child.version),
        )
    }
}
