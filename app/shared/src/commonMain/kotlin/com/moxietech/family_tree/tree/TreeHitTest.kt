package com.moxietech.family_tree.tree

import kotlin.math.floor
import kotlin.math.sqrt

/** FT-115: something on the tree a tap, a focus or a drop can mean. */
sealed interface CanvasTarget {
    data class Person(val personId: String) : CanvasTarget

    /** A family: its couple's dot, partner line, drop or children's bar. */
    data class Family(val unionId: String) : CanvasTarget

    /** One child's line down from a family's bar. */
    data class ChildLink(val unionId: String, val childId: String) : CanvasTarget
}

/** What is at a point: nothing, one target, or several overlapping ones to choose between. */
sealed interface CanvasHit {
    data object None : CanvasHit

    data class Single(val target: CanvasTarget) : CanvasHit

    /** Overlapping targets of the same kind, nearest first; the UI asks which one is meant. */
    data class Ambiguous(val targets: List<CanvasTarget>) : CanvasHit
}

/**
 * FT-115: hit testing for a [TreeLayout], in the layout's own units (the canvas before zoom).
 * Callers convert a pointer position to those units first: Compose already does so inside
 * the scaled content, and scrolling only moves that content.
 *
 * Targets are generous and independent of how thin a line is drawn: a dot or a line is hit
 * within half of [TARGET_DP] measured on screen, so the area grows in layout units when
 * zoomed out. Cards are hit inside their bounds. When several kinds are within reach, a
 * card wins over a couple's dot, a dot over a child's line, and a child's line over the rest
 * of a family's lines; overlapping targets of the winning kind are all returned
 * ([CanvasHit.Ambiguous]) rather than guessed.
 *
 * Built once per layout: items sit in a grid of [CELL] units, so a query looks at one cell.
 */
class TreeHitIndex(layout: TreeLayout, private val config: LayoutConfig = LayoutConfig()) {

    private class Item(
        val target: CanvasTarget,
        val rank: Int,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
    )

    private val items = ArrayList<Item>()
    private val cells = HashMap<Long, MutableList<Int>>()

    init {
        layout.people.forEach { p ->
            add(Item(CanvasTarget.Person(p.personId), RANK_PERSON, p.x, p.y, p.x + config.cardWidth, p.y + config.cardHeight))
        }
        layout.families.forEach { family ->
            val target = CanvasTarget.Family(family.unionId)
            add(Item(target, RANK_DOT, family.junctionX, family.junctionY, family.junctionX, family.junctionY))
            family.lines.forEach { s -> add(Item(target, RANK_LINE, s.x1, s.y1, s.x2, s.y2)) }
            family.children.forEach { link ->
                val s = link.line
                add(Item(CanvasTarget.ChildLink(link.unionId, link.childId), RANK_CHILD, s.x1, s.y1, s.x2, s.y2))
            }
        }
    }

    private fun add(item: Item) {
        val index = items.size
        items += item
        // Indexed with the largest reach (the smallest zoom), so one cell answers any query.
        val left = cell(minOf(item.x1, item.x2) - MAX_REACH)
        val right = cell(maxOf(item.x1, item.x2) + MAX_REACH)
        val top = cell(minOf(item.y1, item.y2) - MAX_REACH)
        val bottom = cell(maxOf(item.y1, item.y2) + MAX_REACH)
        for (cx in left..right) for (cy in top..bottom) cells.getOrPut(key(cx, cy)) { ArrayList() } += index
    }

    /** What is at ([x], [y]) in layout units, shown at [zoom]. */
    fun at(x: Float, y: Float, zoom: Float): CanvasHit {
        val reach = reach(zoom)
        val candidates = cells[key(cell(x), cell(y))] ?: return CanvasHit.None
        var bestRank = Int.MAX_VALUE
        val found = HashMap<CanvasTarget, Float>()
        for (i in candidates) {
            val item = items[i]
            if (item.rank > bestRank) continue
            val distance = distance(item, x, y)
            val within = if (item.rank == RANK_PERSON) distance == 0f else distance <= reach
            if (!within) continue
            if (item.rank < bestRank) {
                bestRank = item.rank
                found.clear()
            }
            val known = found[item.target]
            if (known == null || distance < known) found[item.target] = distance
        }
        return when (found.size) {
            0 -> CanvasHit.None
            1 -> CanvasHit.Single(found.keys.single())
            else -> CanvasHit.Ambiguous(found.entries.sortedBy { it.value }.map { it.key })
        }
    }

    private fun distance(item: Item, x: Float, y: Float): Float = if (item.rank == RANK_PERSON) {
        val dx = maxOf(item.x1 - x, 0f, x - item.x2)
        val dy = maxOf(item.y1 - y, 0f, y - item.y2)
        sqrt(dx * dx + dy * dy)
    } else {
        segmentDistance(x, y, item.x1, item.y1, item.x2, item.y2)
    }

    companion object {
        /** The smallest target on screen, in dp, at [MIN_ZOOM] and above (a finger-sized area). */
        const val TARGET_DP = 24f

        /** The reach is largest here; FT-152: at a smaller zoom targets shrink with the tree, or they would all overlap. */
        const val MIN_ZOOM = 0.5f

        private const val CELL = 128f
        private const val MAX_REACH = TARGET_DP / 2 / MIN_ZOOM
        private const val RANK_PERSON = 0
        private const val RANK_DOT = 1
        private const val RANK_CHILD = 2
        private const val RANK_LINE = 3

        /** Half the target size on screen, in layout units at [zoom]. */
        fun reach(zoom: Float): Float = TARGET_DP / 2 / zoom.coerceAtLeast(MIN_ZOOM)

        private fun cell(v: Float): Int = floor(v / CELL).toInt()

        private fun key(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xffffffffL)

        internal fun segmentDistance(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
            val dx = x2 - x1
            val dy = y2 - y1
            val lengthSquared = dx * dx + dy * dy
            val t = if (lengthSquared == 0f) 0f else (((px - x1) * dx + (py - y1) * dy) / lengthSquared).coerceIn(0f, 1f)
            val cx = x1 + t * dx - px
            val cy = y1 + t * dy - py
            return sqrt(cx * cx + cy * cy)
        }
    }
}
