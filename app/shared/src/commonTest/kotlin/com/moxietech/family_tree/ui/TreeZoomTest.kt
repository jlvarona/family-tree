package com.moxietech.family_tree.ui

import androidx.compose.ui.geometry.Offset
import com.moxietech.family_tree.tree.PlacedPerson
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeVisibility
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-152: the zoom limits and steps, and keeping a point in place. */
class TreeZoomTest {

    @Test
    fun pinchingStaysWithinTheLimits() {
        assertEquals(1.2f, limitedZoom(1f, 1.2f, 0.5f), 0.0001f)
        assertEquals(0.5f, limitedZoom(0.6f, 0.5f, 0.5f))
        assertEquals(1.5f, limitedZoom(1.4f, 2f, 0.5f))
        assertEquals(0.13f, limitedZoom(0.2f, 0.1f, 0.13f))
    }

    @Test
    fun belowTheSmallestZoomItCanOnlyGrowAndNeverJumps() {
        // Fitted beside the panel; the panel was hidden since, so the tree would now fit larger.
        assertEquals(0.13f, limitedZoom(0.13f, 0.9f, 0.2f))
        assertEquals(0.143f, limitedZoom(0.13f, 1.1f, 0.2f), 0.0001f)
        assertNull(nextSmaller(0.13f, 0.2f))
    }

    @Test
    fun theStepsReachTheWholeTreeAndComeBack() {
        val whole = 0.13f
        val down = generateSequence(1.5f) { nextSmaller(it, whole) }.toList()
        assertEquals(listOf(1.5f, 1.25f, 1f, 0.8f, 0.67f, 0.5f), down.take(6))
        assertEquals(whole, down.last())
        assertTrue(down.zipWithNext().all { (a, b) -> b < a && b > a / 1.6f }, "even steps: $down")
        val up = generateSequence(whole) { nextLarger(it) }.toList()
        assertEquals(1.5f, up.last())
        assertTrue(up.zipWithNext().all { (a, b) -> b > a && b < a * 1.6f }, "even steps: $up")
        assertTrue(up.containsAll(listOf(0.5f, 1f)), "$up")
        // A tree that fits at 50% stops there, as before.
        assertNull(nextSmaller(0.5f, 0.5f))
        assertEquals(1.25f, nextLarger(1.1f))
        assertEquals(1f, nextSmaller(1.1f, 0.5f))
    }

    @Test
    fun cardsLoseTheirTextInTwoSteps() {
        assertEquals(listOf(CardDetail.FULL, CardDetail.FULL, CardDetail.NAME, CardDetail.NAME, CardDetail.PLAIN), listOf(1f, 0.5f, 0.49f, 0.25f, 0.24f).map(CardDetail::at))
    }

    @Test
    fun aPointStaysInPlaceUntilTheTreeWouldLeaveTheView() {
        val origin = Offset(1000f, 800f)
        val from = Offset(1200f, 900f)
        val point = Offset(300f, 200f)
        // The point of the tree under (300, 200), in its own units: (500, 300).
        val still = anchoredOffset(from, point, point, origin, 2f)
        assertEquals(Offset(1000f, 600f), still + point - origin)
        val moved = anchoredOffset(from, point, Offset(340f, 170f), origin, 2f)
        assertEquals(Offset(1000f, 600f), moved + Offset(340f, 170f) - origin)

        // A lone card up left of a 600 × 400 canvas's middle leaves the view when that is kept
        // at twice the size; the limit then moves the canvas back to the card's edge.
        val tree = TreeVisibility(TreeLayout(208f, 72f, listOf(PlacedPerson("ana", 0f, 0f, 0)), emptyList(), 0))
        val middle = Offset(300f, 200f)
        val kept = anchoredOffset(Offset(150f, 0f), middle, middle, Offset.Zero, 2f) / 2f
        assertTrue(kept.x > 208f, "out of view: $kept")
        val (dx, dy) = tree.moveIntoView(kept.x, kept.y, kept.x + 300f, kept.y + 200f)
        assertTrue(abs(kept.x + dx - 208f) < 0.01f && kept.y + dy <= 72f, "back to the card: $dx, $dy")
    }

    private fun controls(width: Int, height: Int) =
        arrangeControls(width, height, count = 4, buttonWidth = 58, buttonHeight = 48, margin = 16, tightMargin = 4, reserve = 32)

    @Test
    fun theZoomControlsAreAColumnThenARowThenTwoByTwo() {
        assertEquals(ControlsArrangement(1, 4, 58, 48, 16), controls(700, 500))
        assertEquals(ControlsArrangement(4, 1, 58, 48, 16), controls(700, 200))
        assertEquals(ControlsArrangement(4, 1, 58, 48, 4), controls(245, 150))
        assertEquals(ControlsArrangement(2, 2, 58, 48, 4), controls(211, 183))
    }

    @Test
    fun theZoomControlsLeaveTheTreeAStrip() {
        for (width in 111..400) for (height in 90..300) {
            val at = controls(width, height)
            val beside = width - at.columns * at.cellWidth - 2 * at.margin
            val above = height - at.rows * at.cellHeight - 2 * at.margin
            assertTrue(beside >= 0 && above >= 0, "inside $width x $height: $at")
            assertTrue(at.cellWidth >= 48 && at.cellHeight >= 24, "buttons of a usable size in $width x $height: $at")
            assertTrue(maxOf(beside, above) >= 32, "room for the tree in $width x $height: $at")
        }
    }
}
