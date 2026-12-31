package com.moxietech.family_tree.tree

/**
 * FT-155: where the tree's drawing, [bounds] in layout units, goes on a mini-map of [width] ×
 * [height]. Lengths on the map are in any one unit (the screen uses pixels); [inset] stays free
 * along its edges and [largest] is how much a layout unit may take at most, so a tiny tree isn't
 * blown up. Each side has its own scale ([size] stretches a very wide or tall tree).
 */
class MiniMapScale(private val bounds: Area, private val width: Float, private val height: Float, inset: Float, largest: Float) {
    private val scaleX = minOf(largest, (width - 2 * inset).coerceAtLeast(1f) / bounds.width)
    private val scaleY = minOf(largest, (height - 2 * inset).coerceAtLeast(1f) / bounds.height)
    private val originX = (width - bounds.width * scaleX) / 2
    private val originY = (height - bounds.height * scaleY) / 2

    fun toMap(x: Float, y: Float): Pair<Float, Float> =
        originX + (x - bounds.left) * scaleX to originY + (y - bounds.top) * scaleY

    fun toTree(x: Float, y: Float): Pair<Float, Float> =
        bounds.left + (x - originX) / scaleX to bounds.top + (y - originY) / scaleY

    /** [area] on the map, at least [smallest] wide and high around its middle. */
    fun shape(area: Area, smallest: Float): Area {
        val (left, top) = toMap(area.left, area.top)
        val (right, bottom) = toMap(area.right, area.bottom)
        val growX = maxOf(0f, smallest - (right - left)) / 2
        val growY = maxOf(0f, smallest - (bottom - top)) / 2
        return Area(left - growX, top - growY, right + growX, bottom + growY)
    }

    /**
     * The outline of the [visible] part of the canvas: the part of it on the map, as the canvas
     * also shows the empty room around the tree, and never too small to see or off the map.
     */
    fun outline(visible: Area, smallest: Float): Area {
        val (left, top) = toMap(visible.left, visible.top)
        val (right, bottom) = toMap(visible.right, visible.bottom)
        val (x1, x2) = within(left, right, width, smallest)
        val (y1, y2) = within(top, bottom, height, smallest)
        return Area(x1, y1, x2, y2)
    }

    private fun within(from: Float, to: Float, end: Float, smallest: Float): Pair<Float, Float> {
        val start = from.coerceIn(0f, end)
        val stop = to.coerceIn(0f, end)
        val length = minOf(end, smallest)
        if (stop - start >= length) return start to stop
        val first = ((start + stop - length) / 2).coerceIn(0f, end - length)
        return first to first + length
    }

    companion object {
        /**
         * The map's size for a drawing of [bounds]: the drawing's proportions within [maxWidth] ×
         * [maxHeight], but never under [smallest] on a side: a generation of hundreds would
         * otherwise be a line too thin to see or press.
         */
        fun size(bounds: Area, maxWidth: Float, maxHeight: Float, smallest: Float, inset: Float, largest: Float): Pair<Float, Float> {
            val scale = minOf(largest, (maxWidth - 2 * inset) / bounds.width, (maxHeight - 2 * inset) / bounds.height)
            fun side(length: Float, most: Float) = maxOf(length * scale + 2 * inset, smallest).coerceAtMost(most)
            return side(bounds.width, maxWidth) to side(bounds.height, maxHeight)
        }
    }
}
