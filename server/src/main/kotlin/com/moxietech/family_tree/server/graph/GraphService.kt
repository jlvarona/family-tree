package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.LifeEventDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.toDto
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.server.permissions.ReadAccess
import kotlin.uuid.Uuid

object GraphService {

    /**
     * The whole tree in one response (FT-004), for any active member. Three
     * tree-scoped queries: people, unions, and all child links grouped by union,
     * so the cost doesn't grow with one query per union. People and unions go
     * through [ViewerPolicy] exactly as on the separate list routes.
     *
     * The queries share one read-only REPEATABLE READ snapshot, so a person or
     * union committed between them can't appear half-way: no link to a person
     * missing from `people`, and no union dates shown because a newly added
     * living partner was absent from the visibility set. Since FT-013 the membership
     * check and the caller's grant scopes come from the same snapshot ([ReadAccess]).
     * FT-133: a fourth query adds the BIRTH and DEATH events of the people the caller can see,
     * for the tree cards' dates; a hidden person's are never included.
     */
    suspend fun wholeTree(treeId: TreeId, callerAccountId: AccountId): TreeGraphDto =
        ReadAccess.read(treeId, callerAccountId) { tree, policy ->
            val treeUuid = Uuid.parse(tree.id.value)
            val people = PersonRepository.listByTree(treeUuid)
            val hidden = policy.hiddenIds(people)
            val children = UnionRepository.childrenByUnion(treeUuid)
            val visible = people.filterNot { it.id in hidden }.mapTo(HashSet()) { it.id }
            TreeGraphDto(
                treeId = tree.id.value,
                people = people.map(policy::project),
                unions = UnionRepository.listByTree(treeUuid).map { union ->
                    policy.project(union, children[union.id].orEmpty(), hidden)
                },
                lifeEvents = EventRepository.listLifeEventsByTree(treeUuid)
                    .filter { event -> event.personId?.let { it in visible } == true }
                    .map { LifeEventDto(it.id.value, it.personId!!.value, it.type.name, it.date?.toDto()) },
            )
        }
}
