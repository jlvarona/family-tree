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
    fun anEmptyTreeMovesNothing() {
        assertEquals(0f to 0f, TreeVisibility(TreeLayout.EMPTY).moveIntoView(500f, 500f, 600f, 600f))
    }
}
