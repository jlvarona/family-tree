package com.moxietech.family_tree.tree

/**
 * FT-150: keeps part of the drawn tree in view, in the layout's own units (the canvas before
 * zoom). It looks at the cards and lines themselves rather than the layout's outer rectangle,
 * whose corners are often empty (a pyramid of ancestors, a row of descendants).
 */
class TreeVisibility(layout: TreeLayout, config: LayoutConfig = LayoutConfig()) {

    /** A card, or a line from one corner to the other. A card or a level or upright line fills its box. */
    private class Shape(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val diagonal: Boolean) {
        val left = minOf(x1, x2)
        val top = minOf(y1, y2)
        val right = maxOf(x1, x2)
        val bottom = maxOf(y1, y2)
    }

    private val drawn: List<Shape> =
        layout.people.map { Shape(it.x, it.y, it.x + config.cardWidth, it.y + config.cardHeight, diagonal = false) } +
            // Partners on different rows are joined by a diagonal, with empty space beside it.
            layout.segments.map { Shape(it.x1, it.y1, it.x2, it.y2, diagonal = it.x1 != it.x2 && it.y1 != it.y2) }

    /**
     * The shortest move (x, y) of the window [left]..[right] × [top]..[bottom] after which it
     * touches a card or a line; (0, 0) when it already does, or when nothing is drawn.
     */
    fun moveIntoView(left: Float, top: Float, right: Float, bottom: Float): Pair<Float, Float> {
        var best: Pair<Float, Float>? = null
        var bestDistance = Float.MAX_VALUE
        for (shape in drawn) {
            val toBox = gap(left, right, shape.left, shape.right) to gap(top, bottom, shape.top, shape.bottom)
            // The box is never farther than the line in it.
            if (toBox.squared() >= bestDistance) continue
            val move = if (shape.diagonal) moveToLine(shape, left, top, right, bottom) else toBox
            val distance = move.squared()
            if (distance == 0f) return 0f to 0f
            if (distance < bestDistance) {
                bestDistance = distance
                best = move
            }
        }
        return best ?: (0f to 0f)
    }

    /** The shortest move of the window that makes it touch the diagonal [line]. */
    private fun moveToLine(line: Shape, left: Float, top: Float, right: Float, bottom: Float): Pair<Float, Float> {
        val dx = line.x2 - line.x1
        val dy = line.y2 - line.y1
        val corners = listOf(left to top, right to top, left to bottom, right to bottom)
        // They touch when their boxes do and the window has corners on both sides of the line.
        val sides = corners.map { (x, y) -> dx * (y - line.y1) - dy * (x - line.x1) }
        val boxesTouch = right >= line.left && left <= line.right && bottom >= line.top && top <= line.bottom
        if (boxesTouch && sides.min() <= 0f && sides.max() >= 0f) return 0f to 0f
        // Otherwise the nearest points include an end of the line or a corner of the window.
        val toEnds = listOf(line.x1 to line.y1, line.x2 to line.y2).map { (x, y) -> gap(left, right, x, x) to gap(top, bottom, y, y) }
        val fromCorners = corners.map { (x, y) ->
            val along = (((x - line.x1) * dx + (y - line.y1) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
            line.x1 + along * dx - x to line.y1 + along * dy - y
        }
        return (toEnds + fromCorners).minBy { it.squared() }
    }

    private fun Pair<Float, Float>.squared() = first * first + second * second

    /** How far the window's side start..end moves to reach from..to: negative towards the start. */
    private fun gap(start: Float, end: Float, from: Float, to: Float): Float = when {
        to < start -> to - start
        from > end -> from - end
        else -> 0f
    }
}
