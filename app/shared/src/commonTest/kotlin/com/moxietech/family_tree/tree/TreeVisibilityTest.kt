package com.moxietech.family_tree.tree

import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-150: what "part of the drawn tree stays in view" means, on the cards and lines themselves. */
class TreeVisibilityTest {

    private val config = LayoutConfig()

    // Two parents above, one child below: the bottom corners of the layout are empty.
    private val layout = TreeLayoutEngine.layout(GraphSlice(listOf("a", "b", "c"), listOf(union("U", "a", "b", "c"))), config)
    private val visibility = TreeVisibility(layout, config)
    private fun card(id: String) = layout.people.single { it.personId == id }

    @Test
    fun aWindowTouchingACardOrALineStays() {
        val a = card("a")
        assertEquals(0f to 0f, visibility.moveIntoView(a.x - 50, a.y - 50, a.x + 1, a.y + 1))
        // Between the generations only the line to the child is in the window.
        val line = layout.families.single().children.single().line
        val y = (line.y1 + line.y2) / 2
        assertEquals(0f to 0f, visibility.moveIntoView(line.x1 - 5, y - 1, line.x1 + 5, y + 1))
    }

    @Test
    fun anEmptyCornerInsideTheLayoutIsOutOfView() {
        val c = card("c")
        val (dx, dy) = visibility.moveIntoView(0f, c.y + 10, 20f, c.y + 30)
        assertTrue(dx != 0f || dy != 0f, "nothing is drawn beside the child")
    }

    @Test
    fun theMoveIsTheShortestOneOnBothAxes() {
        val a = card("a")
        // Up and left of the first card by 30 and 40.
        assertEquals(30f to 40f, visibility.moveIntoView(a.x - 130, a.y - 140, a.x - 30, a.y - 40))
        val c = card("c")
        assertEquals(0f to -25f, visibility.moveIntoView(c.x, c.y + config.cardHeight + 25, c.x + 10, c.y + config.cardHeight + 100))
    }

    @Test
    fun aDiagonalLineCountsItselfNotItsBoundingBox() {
        // From (0, 0) to (400, 300): 3-4-5, so distances to it are whole numbers.
        for (line in listOf(Segment(0f, 0f, 400f, 300f), Segment(400f, 300f, 0f, 0f))) {
            val family = PlacedFamily("U", listOf("a", "b"), 200f, 150f, listOf(line), emptyList(), line)
            val diagonal = TreeVisibility(TreeLayout(400f, 300f, emptyList(), listOf(line), 0, listOf(family)))
            fun move(left: Float, top: Float, right: Float, bottom: Float) = diagonal.moveIntoView(left, top, right, bottom)
            fun assertMove(x: Float, y: Float, actual: Pair<Float, Float>) {
                assertEquals(x, actual.first, 0.01f)
                assertEquals(y, actual.second, 0.01f)
            }
            // Crossed by the line with no end or corner on it.
            assertEquals(0f to 0f, move(190f, 140f, 210f, 160f))
            // Above and below it, 50 away at the nearest corner, inside the bounding box.
            assertMove(-30f, 40f, move(230f, 60f, 260f, 110f))
            assertMove(30f, -40f, move(140f, 190f, 170f, 240f))
            // Past an end, the end is nearest.
            assertMove(-10f, -20f, move(410f, 320f, 500f, 400f))
        }
    }

    @Test
    fun anEmptyTreeMovesNothing() {
        assertEquals(0f to 0f, TreeVisibility(TreeLayout.EMPTY).moveIntoView(500f, 500f, 600f, 600f))
    }
}
