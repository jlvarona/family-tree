package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.relationships.ParentRelations
import com.moxietech.family_tree.tree.CanvasTarget

/**
 * FT-120: what a family-details removal is about. [Child] removes one child's link to the
 * family (*Remove from family*); [Family] removes the partnership record itself (*Remove
 * partnership*). Neither ever deletes a person.
 */
sealed interface RemovalTarget {
    val unionId: String

    data class Child(override val unionId: String, val childId: String) : RemovalTarget

    data class Family(override val unionId: String) : RemovalTarget
}

enum class RemovalError {
    /** *Remove partnership* while the family still has children: refused before sending; nothing cascades. */
    HAS_CHILDREN,

    /** The server's `409` with `ApiErrorCodes.RECORD_REFERENCED`: events or citations still refer to the family. */
    REFERENCED,

    /** Any other `409`: the record changed since it was read; the tree was read again. */
    CHANGED,
    FORBIDDEN,
    NOT_FOUND,

    /** Not sent (or no answer): the confirmation stays and nothing changed; *Remove* tries again. */
    OFFLINE,
    INVALID,
    SERVER,
}

/**
 * FT-120: a removal being confirmed from the family details (FT-110 contract §4). [version] is
 * the record's version as read in the bundle when the confirmation opened; [blockers] the
 * children that keep a partnership from being removed ([RemovalError.HAS_CHILDREN]). Session
 * memory only, like the editor's draft: dropped on sign-out, on leaving the screen and when
 * edit access is lost.
 */
data class RemovalState(
    val id: Long,
    val treeId: String,
    val target: RemovalTarget,
    val version: Long,
    val sending: Boolean = false,
    val error: RemovalError? = null,
    val blockers: List<String> = emptyList(),
) {
    /** Whether *Remove* can be pressed: nothing blocks it, it isn't sending, and a retry makes sense. */
    val canConfirm: Boolean
        get() = !sending && (error == null || error == RemovalError.OFFLINE || error == RemovalError.SERVER)
}

/** One child as the family details list it, with their relationship to each parent ([link]; FT-112). */
data class FamilyChildRow(val childId: String, val link: ChildLink, val version: Long, val marked: Boolean)

/**
 * FT-120: a family as its details show it: the record as the server sent it (types, and dates
 * only when the server shows them), its partners in recorded order, and its children.
 */
data class FamilyDetailsView(val union: UnionDto, val partners: List<String>, val children: List<FamilyChildRow>) {
    val unionId: String get() = union.id
}

/** FT-120: a family listed beside a person, the non-line way into its details. */
/** [asChild]: the person's link to a family they are a child of (their relationship to each parent); null for a partnership. */
data class PersonFamilyLink(val target: CanvasTarget, val union: UnionDto, val otherPartners: List<String>, val asChild: ChildLink?)

object FamilyDetails {
    /** The details for a selected family or child's line; null when the record is no longer in [graph]. */
    fun of(graph: TreeGraphDto, target: CanvasTarget): FamilyDetailsView? {
        val (unionId, marked) = when (target) {
            is CanvasTarget.Family -> target.unionId to null
            is CanvasTarget.ChildLink -> target.unionId to target.childId
            is CanvasTarget.Person -> return null
        }
        val union = graph.unions.firstOrNull { it.id == unionId } ?: return null
        if (marked != null && union.children.none { it.childId == marked }) return null
        return FamilyDetailsView(
            union = union,
            partners = listOfNotNull(union.partner1Id, union.partner2Id),
            children = union.children.map { link ->
                FamilyChildRow(link.childId, ParentRelations.linkOf(link), link.version, link.childId == marked)
            },
        )
    }

    /** Whether [target] names a family (or a child's line of one) recorded in [graph]. */
    fun exists(graph: TreeGraphDto, target: CanvasTarget): Boolean = target !is CanvasTarget.Person && of(graph, target) != null

    /**
     * The families beside [personId], for the selected-person panel and the person page: the
     * ones they are a partner in first, then the ones they are a child of (with that child's
     * line marked), each in the bundle's order.
     */
    fun familiesOf(graph: TreeGraphDto, personId: String): List<PersonFamilyLink> {
        val asPartner = graph.unions.filter { it.partner1Id == personId || it.partner2Id == personId }.map { union ->
            PersonFamilyLink(CanvasTarget.Family(union.id), union, listOfNotNull(union.partner1Id, union.partner2Id) - personId, asChild = null)
        }
        val asChild = graph.unions.mapNotNull { union ->
            val link = union.children.firstOrNull { it.childId == personId } ?: return@mapNotNull null
            PersonFamilyLink(
                CanvasTarget.ChildLink(union.id, personId),
                union,
                listOfNotNull(union.partner1Id, union.partner2Id),
                asChild = ParentRelations.linkOf(link),
            )
        }
        return asPartner + asChild
    }

    /**
     * The confirmation for removing [target] as [graph] has it now, or null when the record is
     * gone. A partnership that still has children opens already refused
     * ([RemovalError.HAS_CHILDREN], naming them): children are never removed with it.
     */
    fun startRemoval(id: Long, treeId: String, graph: TreeGraphDto, target: RemovalTarget): RemovalState? {
        val union = graph.unions.firstOrNull { it.id == target.unionId } ?: return null
        return when (target) {
            is RemovalTarget.Child -> {
                val link = union.children.firstOrNull { it.childId == target.childId } ?: return null
                RemovalState(id, treeId, target, link.version)
            }
            is RemovalTarget.Family -> {
                val children = union.children.map { it.childId }
                RemovalState(id, treeId, target, union.version, error = RemovalError.HAS_CHILDREN.takeIf { children.isNotEmpty() }, blockers = children)
            }
        }
    }

    /** The server's code first: a "still referenced" `409` is explained, any other `409` is a change. */
    fun errorFor(e: ApiException): RemovalError = when {
        e.code == ApiErrorCodes.RECORD_REFERENCED -> RemovalError.REFERENCED
        else -> when (e.failure) {
            ApiFailure.CONFLICT -> RemovalError.CHANGED
            ApiFailure.FORBIDDEN -> RemovalError.FORBIDDEN
            ApiFailure.NOT_FOUND -> RemovalError.NOT_FOUND
            ApiFailure.INVALID -> RemovalError.INVALID
            ApiFailure.UNAVAILABLE -> RemovalError.OFFLINE
            ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER -> RemovalError.SERVER
        }
    }
}
