package com.moxietech.family_tree.tree

/**
 * FT-115: what a relationship draft would add, in terms of the people and family on the
 * tree (FT-110 §3.6 "a dashed line on the tree, not stored"). Nothing here is saved.
 */
sealed interface DraftShape {
    /** A partnership, or two people whose relationship's direction isn't chosen yet. */
    data class Between(val first: String, val second: String) : DraftShape

    /** [child] joins the family [familyId] of [parents], or a new family of them when [familyId] is null. */
    data class ChildOf(val child: String, val parents: List<String>, val familyId: String?) : DraftShape
}

/** The dashed segments for a draft, where its tag goes, and the people it names that this view doesn't show. */
data class DraftDrawing(
    val segments: List<Segment>,
    val labelX: Float,
    val labelY: Float,
    val notInView: List<String>,
)

object DraftShapes {

    /**
     * Where [shape] is drawn on [layout]. When anyone it names isn't in this view, nothing
     * is drawn and [DraftDrawing.notInView] names them, so the editor can say so instead of
     * changing the view (FT-115: off-canvas targets stay reachable through search).
     */
    fun draw(layout: TreeLayout, shape: DraftShape, config: LayoutConfig = LayoutConfig()): DraftDrawing {
        val placed = layout.people.associateBy { it.personId }
        val named = when (shape) {
            is DraftShape.Between -> listOf(shape.first, shape.second)
            is DraftShape.ChildOf -> listOf(shape.child) + shape.parents
        }.distinct()
        val missing = named.filter { it !in placed }
        if (missing.isNotEmpty()) return DraftDrawing(emptyList(), 0f, 0f, missing)
        if (shape is DraftShape.ChildOf && shape.parents.isEmpty()) return DraftDrawing(emptyList(), 0f, 0f, emptyList())

        fun centre(id: String): Pair<Float, Float> = placed.getValue(id).let { it.x + config.cardWidth / 2 to it.y + config.cardHeight / 2 }
        fun top(id: String): Pair<Float, Float> = placed.getValue(id).let { it.x + config.cardWidth / 2 to it.y }

        val segments = ArrayList<Segment>()
        fun line(from: Pair<Float, Float>, to: Pair<Float, Float>) {
            segments += Segment(from.first, from.second, to.first, to.second)
        }
        // Lines run between card centres and are drawn under the cards, so only the gap between them shows.
        val label: Pair<Float, Float> = when (shape) {
            is DraftShape.Between -> {
                val a = centre(shape.first)
                val b = centre(shape.second)
                line(a, b)
                midpoint(a, b)
            }
            is DraftShape.ChildOf -> {
                val family = shape.familyId?.let { id -> layout.families.firstOrNull { it.unionId == id } }
                val junction = when {
                    family != null -> family.junctionX to family.junctionY
                    shape.parents.size >= 2 -> {
                        val a = centre(shape.parents[0])
                        val b = centre(shape.parents[1])
                        line(a, b)
                        midpoint(a, b)
                    }
                    else -> centre(shape.parents.first())
                }
                val child = top(shape.child)
                line(junction, child)
                midpoint(junction, child)
            }
        }
        return DraftDrawing(segments, label.first, label.second, emptyList())
    }

    private fun midpoint(a: Pair<Float, Float>, b: Pair<Float, Float>) = (a.first + b.first) / 2 to (a.second + b.second) / 2
}
