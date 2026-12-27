package com.moxietech.family_tree.tree

/**
 * FT-150: keeps part of the drawn tree in view, in the layout's own units (the canvas before
 * zoom). It looks at the cards and lines themselves rather than the layout's outer rectangle,
 * whose corners are often empty (a pyramid of ancestors, a row of descendants).
 */
class TreeVisibility(layout: TreeLayout, config: LayoutConfig = LayoutConfig()) {

    private class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

    private val drawn: List<Box> =
        layout.people.map { Box(it.x, it.y, it.x + config.cardWidth, it.y + config.cardHeight) } +
            layout.segments.map { Box(minOf(it.x1, it.x2), minOf(it.y1, it.y2), maxOf(it.x1, it.x2), maxOf(it.y1, it.y2)) }

    /**
     * The shortest move (x, y) of the window [left]..[right] × [top]..[bottom] after which it
     * touches a card or a line; (0, 0) when it already does, or when nothing is drawn.
     */
    fun moveIntoView(left: Float, top: Float, right: Float, bottom: Float): Pair<Float, Float> {
        var best: Pair<Float, Float>? = null
        var bestDistance = Float.MAX_VALUE
        for (box in drawn) {
            val dx = gap(left, right, box.left, box.right)
            val dy = gap(top, bottom, box.top, box.bottom)
            val distance = dx * dx + dy * dy
            if (distance == 0f) return 0f to 0f
            if (distance < bestDistance) {
                bestDistance = distance
                best = dx to dy
            }
        }
        return best ?: (0f to 0f)
    }

    /** How far the window's side start..end moves to reach from..to: negative towards the start. */
    private fun gap(start: Float, end: Float, from: Float, to: Float): Float = when {
        to < start -> to - start
        from > end -> from - end
        else -> 0f
    }
}
