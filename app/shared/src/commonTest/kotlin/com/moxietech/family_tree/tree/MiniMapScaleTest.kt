package com.moxietech.family_tree.tree

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-155: positions and sizes on the mini-map. */
class MiniMapScaleTest {

    private fun assertNear(expected: Pair<Float, Float>, actual: Pair<Float, Float>, by: Float = 0.5f) =
        assertTrue(abs(expected.first - actual.first) <= by && abs(expected.second - actual.second) <= by, "expected $expected, was $actual")

    // JS keeps more digits in a Float than the other targets.
    private fun assertArea(expected: Area, actual: Area, message: String = "") {
        val off = listOf(expected.left - actual.left, expected.top - actual.top, expected.right - actual.right, expected.bottom - actual.bottom)
        assertTrue(off.all { abs(it) <= 0.01f }, "$message expected $expected, was $actual")
    }

    private fun size(bounds: Area) = MiniMapScale.size(bounds, 220f, 140f, 56f, 6f, 0.25f)

    @Test
    fun theDrawingKeepsItsProportionsWithinTheLimits() {
        val (width, height) = size(Area(0f, 0f, 4160f, 2080f))
        assertNear(220f to 116f, width to height)
    }

    @Test
    fun aVeryWideOrTallDrawingIsStretchedAndATinyOneIsNotBlownUp() {
        assertNear(220f to 56f, size(Area(0f, 0f, 100_000f, 500f)), by = 0.01f)
        assertNear(56f to 140f, size(Area(0f, 0f, 208f, 50_000f)), by = 0.01f)
        val one = Area(32f, 32f, 240f, 104f)
        assertNear(64f to 56f, size(one), by = 0.01f)
        val card = MiniMapScale(one, 64f, 56f, 6f, 0.25f).shape(one, 0f)
        assertArea(Area(6f, 19f, 58f, 37f), card, "a quarter of its size, in the middle")
    }

    @Test
    fun aPointGoesToTheMapAndBack() {
        for (bounds in listOf(Area(32f, 32f, 4000f, 900f), Area(-500f, 10f, 100_000f, 510f), Area(0f, 0f, 208f, 72f))) {
            val (width, height) = size(bounds)
            val scale = MiniMapScale(bounds, width, height, 6f, 0.25f)
            val middle = (bounds.left + bounds.right) / 2 to (bounds.top + bounds.bottom) / 2
            assertNear(width / 2 to height / 2, scale.toMap(middle.first, middle.second))
            val (x, y) = scale.toMap(bounds.right, bounds.top)
            assertTrue(x in 0f..width - 5.9f && y in 5.9f..height, "the corner is inside the edge: $x, $y")
            val back = scale.toTree(x, y)
            assertNear(bounds.right to bounds.top, back, by = bounds.width / 10_000)
        }
    }

    @Test
    fun theOutlineStaysOnTheMapAndLargeEnoughToSee() {
        val bounds = Area(0f, 0f, 2000f, 1000f)
        val scale = MiniMapScale(bounds, 212f, 112f, 6f, 0.25f)
        assertArea(Area(56f, 31f, 106f, 56f), scale.outline(Area(500f, 250f, 1000f, 500f), 6f))
        // Far out in the room beside the tree: only the part on the map.
        assertArea(Area(0f, 0f, 16f, 112f), scale.outline(Area(-700f, -5000f, 100f, 5000f), 6f))
        // A sliver at the very corner, or a window tiny beside a huge tree.
        assertArea(Area(206f, 106f, 212f, 112f), scale.outline(Area(2055f, 1055f, 3000f, 3000f), 6f))
        val tiny = scale.outline(Area(1000f, 500f, 1010f, 505f), 6f)
        assertNear(6f to 6f, tiny.width to tiny.height, by = 0.01f)
        assertNear(106.5f to 56.25f, (tiny.left + 3f) to (tiny.top + 3f), by = 0.01f)
    }

    @Test
    fun aCardTooSmallToSeeIsDrawnLargerAroundItsMiddle() {
        val scale = MiniMapScale(Area(0f, 0f, 208_000f, 1000f), 220f, 56f, 6f, 0.25f)
        val card = scale.shape(Area(104_000f, 464f, 104_208f, 536f), 2f)
        assertEquals(2f, card.width, 0.01f)
        assertEquals(scale.toMap(104_104f, 500f).first, (card.left + card.right) / 2, 0.01f)
    }
}
