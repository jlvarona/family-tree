package com.moxietech.family_tree.tree

import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.relationships.Bloodline
import com.moxietech.family_tree.relationships.ParentRelations
import com.moxietech.family_tree.state.RelationshipEditor

/** The people and unions one tree view draws, in the order they should be laid out. */
data class GraphSlice(
    val personIds: List<String>,
    val unions: List<UnionDto>,
    /**
     * FT-157: a child's line stands only for biological links, so it starts from the child's
     * biological parents in the view alone, and a child with none there has no line.
     */
    val biologicalLines: Boolean = false,
    /** FT-157: the Not specified links *Bloodline* left out ([Bloodline.notSpecifiedLinks]). */
    val notSpecifiedLinks: Int = 0,
)

/**
 * Cuts a view out of the whole-tree bundle (FT-004). The bundle is already
 * privacy-shaped by the server: hidden living people are placeholders and
 * unions with a hidden partner have no dates. Slicing only drops people and
 * links, never adds detail, so the union visibility policy carries through.
 *
 * Which people belong to an ancestor, descendant or side view comes from the
 * server's `…/ancestors`, `…/descendants` and `…/side` routes (the recursive CTEs).
 * Those are separate requests from the bundle, so an ID the bundle doesn't
 * know (added in between) is ignored rather than drawn without data.
 */
object TreeSlicer {

    fun full(graph: TreeGraphDto): GraphSlice = GraphSlice(graph.people.map { it.id }, graph.unions)

    /** The root, their ancestors, and the unions that make each ancestor a parent in the view. */
    fun ancestors(graph: TreeGraphDto, rootId: String, ancestorIds: Collection<String>): GraphSlice {
        val include = known(graph, ancestorIds + rootId)
        val unions = graph.unions.mapNotNull { union ->
            val partnerIn = union.partners().any { it in include }
            val children = union.children.filter { it.childId in include }
            if (partnerIn && children.isNotEmpty()) union.copy(children = children) else null
        }
        return GraphSlice(graph.people.map { it.id }.filter { it in include }, unions)
    }

    /**
     * The root, their descendants, and each one's unions with the partner shown,
     * so a child appears under both parents. A partner's other families are not
     * pulled in.
     */
    fun descendants(graph: TreeGraphDto, rootId: String, descendantIds: Collection<String>): GraphSlice {
        val line = known(graph, descendantIds + rootId)
        val unions = graph.unions.mapNotNull { union ->
            if (union.partners().none { it in line }) {
                null
            } else {
                union.copy(children = union.children.filter { it.childId in line })
            }
        }
        val known = graph.people.mapTo(HashSet()) { it.id }
        val include = line + unions.flatMap { it.partners() }.filter { it in known }
        return GraphSlice(graph.people.map { it.id }.filter { it in include }, unions)
    }

    /**
     * FT-015: the side anchored at the root. [sideIds] is the server's `…/side` resolution
     * with partners (the root, their ancestors, every descendant of those, then the
     * direct partners of all of them), so who belongs comes only from the server and the
     * slicer never decides a family role from partner positions.
     *
     * A union is drawn when all its recorded partners are in the side (a couple inside
     * it, or someone with the partner who married in) or when one of its children is,
     * with at least one partner in the side (the parents of a side person); only the
     * children in the side stay linked. So a partner's other unions, children and own
     * parents, and so the other parent's ancestry, are never drawn. Hidden people are
     * the bundle's placeholders and keep their union's type and links.
     */
    fun side(graph: TreeGraphDto, rootId: String, sideIds: Collection<String>): GraphSlice {
        val include = known(graph, sideIds + rootId)
        val unions = graph.unions.mapNotNull { union ->
            val partners = union.partners()
            val children = union.children.filter { it.childId in include }
            val couple = partners.isNotEmpty() && partners.all { it in include }
            val parents = children.isNotEmpty() && partners.any { it in include }
            if (couple || parents) union.copy(children = children) else null
        }
        return GraphSlice(graph.people.map { it.id }.filter { it in include }, unions)
    }

    /**
     * FT-157: the root's blood relatives. Unlike the other views, who belongs is worked out
     * here from the bundle, with FT-156's `:core` rule: the people, their lines and the count
     * then always come from one copy of the tree, also offline.
     *
     * A union is drawn when both its partners are blood relatives (a couple) or when it has a
     * child of blood by one of them. The unions keep every recorded relationship; the layout
     * draws only the biological ones.
     */
    fun bloodline(graph: TreeGraphDto, rootId: String): GraphSlice {
        val blood = Bloodline.of(rootId, graph.people.map { it.id }, RelationshipEditor.relationshipGraph(graph))
        val unions = graph.unions.mapNotNull { union ->
            val partners = union.partners().filter { it in blood.people }
            val children = union.children.filter { child -> child.childId in blood.people && biologicalParents(child, partners).isNotEmpty() }
            if (partners.distinct().size == 2 || children.isNotEmpty()) union.copy(children = children) else null
        }
        return GraphSlice(graph.people.map { it.id }.filter { it in blood.people }, unions, biologicalLines = true, notSpecifiedLinks = blood.notSpecifiedLinks)
    }

    private fun known(graph: TreeGraphDto, ids: Collection<String>): Set<String> {
        val wanted = ids.toSet()
        return graph.people.mapNotNullTo(HashSet()) { person -> person.id.takeIf { it in wanted } }
    }
}

/** Those of [parents] the link records as the child's biological parents. */
internal fun biologicalParents(link: UnionChildDto, parents: List<String>): List<String> =
    ParentRelations.linkOf(link).biologicalParents.let { biological -> parents.filter { it in biological } }

internal fun UnionDto.partners(): List<String> = listOfNotNull(partner1Id, partner2Id)
