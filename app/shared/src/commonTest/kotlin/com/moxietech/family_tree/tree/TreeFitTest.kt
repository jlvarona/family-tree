package com.moxietech.family_tree.tree

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-152: the zoom and place that show the whole tree. Cards are 208 × 72. */
class TreeFitTest {
    private fun tree(vararg at: Pair<Float, Float>) =
        TreeVisibility(TreeLayout(0f, 0f, at.mapIndexed { i, (x, y) -> PlacedPerson("p$i", x, y, 0) }, emptyList(), 0))

    private fun near(expected: Float, actual: Float) = assertTrue(abs(expected - actual) < 0.01f, "expected $expected, was $actual")

    @Test
    fun aSmallTreeIsCenteredAndNotEnlarged() {
        val fit = tree(100f to 50f).fit(1000f, 600f, margin = 24f)!!
        assertEquals(1f, fit.zoom)
        near(500f, 100f + 104f - fit.left)
        near(300f, 50f + 36f - fit.top)
    }

    @Test
    fun aWideAndATallTreeTouchTheMarginOnTheirLongSide() {
        val wide = tree(0f to 0f, 9792f to 300f).fit(1048f, 600f, margin = 24f)!!
        near(0.1f, wide.zoom)
        near(24f, -wide.left * wide.zoom)
        near(300f, (186f - wide.top) * wide.zoom)
        val tall = tree(0f to 0f, 100f to 4928f).fit(1000f, 548f, margin = 24f)!!
        near(0.1f, tall.zoom)
        near(24f, -tall.top * tall.zoom)
        near(500f, (154f - tall.left) * tall.zoom)
    }

    @Test
    fun nobodyEndsUpBehindTheZoomControls() {
        val cards = arrayOf(0f to 0f, 1500f to 1000f)
        val fit = tree(*cards).fit(800f, 500f, margin = 24f, cornerWidth = 90f, cornerHeight = 220f)!!
        cards.forEach { (x, y) ->
            val right = (x + 208f - fit.left) * fit.zoom
            val bottom = (y + 72f - fit.top) * fit.zoom
            assertTrue(right <= 710f || bottom <= 280f, "clear of the corner: $right, $bottom")
            assertTrue((x - fit.left) * fit.zoom >= 23.9f && (y - fit.top) * fit.zoom >= 23.9f && right <= 776.1f && bottom <= 476.1f)
        }
        // Nothing in that corner: the middle of the whole canvas, as without controls.
        val clear = tree(0f to 1000f, 1500f to 0f)
        assertEquals(clear.fit(800f, 500f, 24f), clear.fit(800f, 500f, 24f, 60f, 60f))
    }

    @Test
    fun withoutATreeOrACanvasThereIsNothingToFit() {
        assertNull(tree().fit(800f, 500f, 24f))
        assertNull(tree(0f to 0f).fit(0f, 500f, 24f))
        // A canvas smaller than its margins still gets a usable zoom.
        assertTrue(tree(0f to 0f).fit(40f, 30f, 24f)!!.zoom > 0f)
    }
}
