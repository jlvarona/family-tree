package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.Segment
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * FT-150: a mouse drag pans the canvas and the wheel zooms at the pointer, on the rendered
 * canvas. Positions are read from where the people are drawn, not from the scroll offsets.
 */
@OptIn(ExperimentalTestApi::class)
class TreeNavigationTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val config = LayoutConfig()
    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))

    // Ana and Luis over twelve children: much wider than the canvas, with empty corners at the top.
    private val children = (1..12).map { "child$it" }
    private val wideIds = listOf("ana", "luis") + children
    private val wideUnions = listOf(union("U", "ana", "luis", *children.toTypedArray()))
    private val wide = TreeLayoutEngine.layout(GraphSlice(wideIds, wideUnions), config)
    private val alone = TreeLayoutEngine.layout(GraphSlice(listOf("ana"), emptyList()), config)

    private val width = 700
    private val height = 500
    private val selected = mutableListOf<String>()
    private val targets = mutableListOf<CanvasTarget?>()
    private val opened = mutableListOf<String>()
    private val drops = mutableListOf<Pair<String, CanvasTarget?>>()

    private fun name(id: String) = id.replaceFirstChar(Char::uppercase)

    private fun ComposeUiTest.canvas(viewport: TreeViewport, layout: TreeLayout = wide, unions: List<UnionDto> = wideUnions, selectedId: String? = null) {
        setContent {
            Box(Modifier.size(width.dp, height.dp)) {
                TreeCanvas(
                    layout = layout,
                    people = layout.people.associate { it.personId to person(it.personId, given = name(it.personId)) },
                    viewer = viewer,
                    selectedId = selectedId,
                    rootId = null,
                    onSelect = { selected += it },
                    config = config,
                    viewport = viewport,
                    labels = FamilyLabels(unions.associateBy { it.id }),
                    onTarget = { targets += it },
                    connect = ConnectHandles(open = { opened += it }, drop = { id, target -> drops += id to target }),
                )
            }
        }
        waitForIdle()
    }

    /** Where a person's card is drawn (its merged button), also outside the canvas. */
    private fun ComposeUiTest.card(id: String): Rect = onNodeWithText(name(id)).fetchSemanticsNode().let { node ->
        val scale = node.layoutInfo.coordinates.let { it.localToRoot(Offset(100f, 0f)).x - it.localToRoot(Offset.Zero).x } / 100f
        val at = node.positionInRoot
        Rect(at.x, at.y, at.x + node.size.width * scale, at.y + node.size.height * scale)
    }

    private fun ComposeUiTest.mouseDrag(from: Offset, to: Offset, button: MouseButton = MouseButton.Primary) = onRoot().performMouseInput {
        moveTo(from)
        press(button)
        for (i in 1..10) moveTo(from + (to - from) * (i / 10f))
        release(button)
    }

    private fun ComposeUiTest.wheel(at: Offset, notches: Float) = onRoot().performMouseInput {
        moveTo(at)
        scroll(notches)
    }

    private fun assertNear(expected: Offset, actual: Offset, message: String, by: Float = 1.5f) =
        assertTrue(abs(expected.x - actual.x) <= by && abs(expected.y - actual.y) <= by, "$message: expected $expected, was $actual")

    /** A card or a line is drawn inside the canvas, away from its very edge. */
    private fun ComposeUiTest.assertPartInView(layout: TreeLayout, zoom: Float, message: String) {
        val canvas = Rect(20f, 20f, width - 20f, height - 20f)
        val first = layout.people.first()
        val origin = card(first.personId).topLeft - Offset(first.x, first.y) * zoom
        // Points along each line itself: a diagonal's bounding box is mostly empty.
        fun lineInView(s: Segment): Boolean {
            val from = origin + Offset(s.x1, s.y1) * zoom
            val to = origin + Offset(s.x2, s.y2) * zoom
            val steps = (to - from).getDistance().toInt() + 1
            return (0..steps).any { canvas.contains(from + (to - from) * (it / steps.toFloat())) }
        }
        assertTrue(layout.people.any { card(it.personId).overlaps(canvas) } || layout.segments.any(::lineInView), message)
    }

    @Test
    fun theTreeOpensAtItsTopLeftCornerAsBefore() = runComposeUiTest {
        canvas(TreeViewport())
        val placed = wide.people.first { it.personId == "child1" }
        assertNear(Offset(placed.x, placed.y), card("child1").topLeft, "no room shows at first")
    }

    @Test
    fun draggingEmptyCanvasOrACardMovesTheTreeWithThePointerAndSelectsNothing() = runComposeUiTest {
        canvas(TreeViewport())
        val start = card("child2").topLeft
        mouseDrag(Offset(600f, 450f), Offset(480f, 390f))
        waitForIdle()
        assertNear(start + Offset(-120f, -60f), card("child2").topLeft, "from empty canvas")

        val onCard = card("child2").center
        mouseDrag(onCard, onCard + Offset(70f, 90f))
        waitForIdle()
        assertNear(start + Offset(-50f, 30f), card("child2").topLeft, "from a card")
        assertTrue(selected.isEmpty() && targets.isEmpty(), "a drag selects nothing: $selected $targets")
    }

    @Test
    fun aPressThatBarelyMovesIsStillAClick() = runComposeUiTest {
        canvas(TreeViewport())
        val before = card("child1").topLeft
        val at = card("child1").center
        mouseDrag(at, at + Offset(2f, 2f))
        waitForIdle()
        assertEquals(listOf("child1"), selected)
        mouseDrag(Offset(600f, 450f), Offset(602f, 450f))
        waitForIdle()
        assertEquals(listOf<CanvasTarget?>(null), targets, "a click on empty canvas clears the selection")
        assertEquals(before, card("child1").topLeft, "and nothing moved")
    }

    @Test
    fun onlyTheMainButtonPans() = runComposeUiTest {
        canvas(TreeViewport())
        val before = card("child1").topLeft
        mouseDrag(Offset(600f, 450f), Offset(400f, 300f), MouseButton.Secondary)
        waitForIdle()
        assertEquals(before, card("child1").topLeft)
    }

    @Test
    fun draggingAHandleWithTheMouseConnectsAndNeverPans() = runComposeUiTest {
        canvas(TreeViewport(), selectedId = "child1")
        val before = card("child1")
        mouseDrag(Offset(before.right - 24f, before.top), card("child2").center)
        waitForIdle()
        assertEquals(listOf<Pair<String, CanvasTarget?>>("child1" to CanvasTarget.Person("child2")), drops)
        assertEquals(before, card("child1"), "the canvas stayed")
    }

    @Test
    fun everyoneCanBeMovedToTheMiddleAlsoAtAnEdgeOrInASmallTree() {
        for ((layout, unions) in listOf(wide to wideUnions, alone to emptyList())) for (zoom in listOf(0.5f, 1f, 1.5f)) runComposeUiTest {
            val viewport = TreeViewport().apply { this.zoom = zoom }
            canvas(viewport, layout, unions)
            val middle = Offset(width / 2f, height / 2f)
            layout.people.forEach { placed ->
                runOnIdle { viewport.moveTo(viewport.offset + card(placed.personId).center - middle) }
                waitForIdle()
                assertNear(middle, card(placed.personId).center, "${placed.personId} at $zoom")
            }
        }
    }

    @Test
    fun theTreeCannotBeDraggedOutOfViewInAnyDirection() = runComposeUiTest {
        canvas(TreeViewport())
        val middle = Offset(width / 2f, height / 2f)
        // Also towards the top corners, where the layout's own rectangle is empty.
        for (x in listOf(-300f, 0f, 300f)) for (y in listOf(-240f, 0f, 240f)) {
            repeat(12) { mouseDrag(middle, middle + Offset(x, y)) }
            waitForIdle()
            assertPartInView(wide, 1f, "after dragging by $x, $y")
        }
    }

    @Test
    fun besideADiagonalPartnerLineTheTreeStaysInView() = runComposeUiTest {
        // PR #96 review: X is A's partner and also the partner of F, five generations below, so
        // the two can't share a row and a long diagonal joins them with nothing under it.
        val many = (1..16).map { "c$it" }
        val unions = listOf(
            union("U1", "a", "b", *many.toTypedArray()),
            union("U2", "c16", null, "d"),
            union("U3", "d", null, "e"),
            union("U4", "e", null, "f"),
            union("U5", "a", "x"),
            union("U6", "x", "f"),
        )
        val layout = TreeLayoutEngine.layout(GraphSlice(listOf("a", "b") + many + listOf("d", "e", "f", "x"), unions), config)
        val line = layout.segments.filter { it.x1 != it.x2 && it.y1 != it.y2 }.maxBy { abs(it.x1 - it.x2) }
        assertTrue(abs(line.x1 - line.x2) > width && abs(line.y1 - line.y2) > 100f, "a long diagonal: $line")
        val viewport = TreeViewport()
        canvas(viewport, layout, unions)
        val room = Offset(viewport.room.x.toFloat(), viewport.room.y.toFloat())
        val left = minOf(line.x1, line.x2)
        val right = maxOf(line.x1, line.x2)
        fun yAt(x: Float) = line.y1 + (line.y2 - line.y1) * (x - line.x1) / (line.x2 - line.x1)
        var x = left
        while (x + width <= right) {
            // Just under the line, still inside its bounding box.
            runOnIdle { viewport.moveTo(room + Offset(x, maxOf(yAt(x), yAt(x + width)) + 5f)) }
            waitForIdle()
            assertPartInView(layout, 1f, "under the line at $x")
            x += 50f
        }
    }

    @Test
    fun aClickInTheRoomAroundTheTreeClearsTheSelection() = runComposeUiTest {
        canvas(TreeViewport())
        mouseDrag(Offset(100f, 100f), Offset(400f, 300f))
        onRoot().performMouseInput { click(Offset(20f, 20f)) }
        waitForIdle()
        assertEquals(listOf<CanvasTarget?>(null), targets)
    }

    @Test
    fun aClickStillFindsAFamilyAfterPanningAndZooming() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val family = wide.families.single()
        val ana = wide.people.single { it.personId == "ana" }
        runOnIdle { viewport.moveTo(viewport.offset + card("ana").topLeft - Offset(150f, 100f)) }
        wheel(Offset(300f, 200f), 2f)
        waitForIdle()
        val dot = card("ana").topLeft + Offset(family.junctionX - ana.x, family.junctionY - ana.y) * viewport.zoom
        onRoot().performMouseInput { click(dot) }
        waitForIdle()
        assertEquals(listOf<CanvasTarget?>(CanvasTarget.Family("U")), targets)
    }

    @Test
    fun theWheelZoomsKeepingThePointUnderThePointerInPlace() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val at = card("child2").topLeft
        for (notches in listOf(-1f, -1f, 3f, 1f)) {
            val before = viewport.zoom
            wheel(at, notches)
            waitForIdle()
            assertTrue(if (notches < 0) viewport.zoom > before else viewport.zoom < before, "up zooms in, down out")
            assertNear(at, card("child2").topLeft, "at ${viewport.zoom}")
        }
        assertTrue(viewport.zoom !in listOf(0.5f, 0.67f, 0.8f, 1f, 1.25f, 1.5f), "continuous, not in steps: ${viewport.zoom}")
    }

    @Test
    fun zoomingOutWhereTheTreeWasPannedFarKeepsThePointInPlace() {
        // PR #96 review: each card panned towards the opposite side, where the scroll range used
        // to end before the point could stay under the pointer. The card stays fully on screen.
        val last = wide.people.maxBy { it.x }.personId
        for ((id, to) in listOf(
            "child1" to Offset(480f, 200f), // the tree's left edge, far right
            last to Offset(30f, 200f), // its right edge, far left
            "ana" to Offset(250f, 420f), // its top, far down
            "child6" to Offset(250f, 30f), // its bottom, far up
        )) runComposeUiTest {
            val viewport = TreeViewport()
            canvas(viewport)
            runOnIdle { viewport.moveTo(viewport.offset + card(id).topLeft - to) }
            waitForIdle()
            assertNear(to, card(id).topLeft, "$id panned there")
            val at = card(id).bottomRight - Offset(12f, 12f)
            repeat(8) { wheel(at, 1f) }
            waitForIdle()
            assertTrue(viewport.zoom < 0.5f, "FT-152: this tree only fits further out")
            assertNear(at + (to - at) * viewport.zoom, card(id).topLeft, "$id still under the pointer")
        }
    }

    @Test
    fun manySmallTrackpadStepsDoNotDrift() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val at = card("child2").topLeft
        repeat(60) { wheel(at, -0.03f); waitForIdle() }
        repeat(60) { wheel(at, 0.03f); waitForIdle() }
        assertNear(at, card("child2").topLeft, "after 120 small steps")
        assertEquals(1f, viewport.zoom, 0.001f)
    }

    @Test
    fun zoomingInAtTheFarEdgeNeverShowsAnInBetweenFrame() = runComposeUiTest {
        // There the scroll range must grow before the new offset fits it.
        val viewport = TreeViewport()
        canvas(viewport)
        val last = wide.people.maxBy { it.x }.personId
        runOnIdle { viewport.moveTo(Offset(1e6f, 1e6f)) }
        waitForIdle()
        val at = card(last).bottomRight
        assertTrue(at.x > 0 && at.y > 0, "the pointer is on the canvas: $at")
        mainClock.autoAdvance = false
        wheel(at, -2f)
        repeat(4) {
            mainClock.advanceTimeByFrame()
            assertNear(at, card(last).bottomRight, "frame $it at ${viewport.zoom}")
        }
        assertTrue(viewport.zoom > 1f)
    }

    @Test
    fun atBothZoomLimitsTheWheelChangesNothing() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val whole = viewport.smallestZoom
        assertTrue(whole < 0.5f, "FT-152: until the whole tree fits")
        for ((notches, limit) in listOf(-1f to 1.5f, 1f to whole)) {
            val at = card("child1").center
            repeat(20) { wheel(at, notches) }
            waitForIdle()
            assertEquals(limit, viewport.zoom)
            val there = card("child1")
            repeat(3) { wheel(Offset(600f, 400f), notches) }
            waitForIdle()
            assertEquals(there, card("child1"), "at $limit")
        }
    }

    @Test
    fun aLonePersonStaysInViewWhenZoomingFarFromThem() = runComposeUiTest {
        val viewport = TreeViewport().apply { zoom = 0.5f }
        canvas(viewport, alone, emptyList())
        val pointer = Offset(690f, 490f)
        repeat(12) { wheel(pointer, -1f) }
        waitForIdle()
        assertEquals(1.5f, viewport.zoom)
        assertPartInView(alone, 1.5f, "the visibility limit wins over the pointer: ${card("ana")}")
        assertTrue(card("ana").right >= 20f && card("ana").bottom >= 20f, "enough of the card to grab: ${card("ana")}")
    }

    @Test
    fun shiftAndTheWheelMoveSidewaysWithoutZooming() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val before = card("child3").topLeft
        onRoot().performMultiModalInput {
            key { keyDown(Key.ShiftLeft) }
            mouse {
                moveTo(Offset(300f, 300f))
                scroll(1f)
            }
            key { keyUp(Key.ShiftLeft) }
        }
        waitForIdle()
        assertEquals(1f, viewport.zoom)
        assertNear(before + Offset(-WHEEL_NOTCH_DP, 0f), card("child3").topLeft, "one notch to the right")
    }

    @Test
    fun theWheelDuringADragZoomsAndTheDragGoesOn() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val grabbed = card("child2").topLeft
        onRoot().performMouseInput {
            moveTo(grabbed)
            press()
            moveTo(grabbed + Offset(40f, 40f))
            scroll(-1f)
        }
        waitForIdle()
        onRoot().performMouseInput {
            moveTo(grabbed + Offset(80f, 20f))
            moveTo(grabbed + Offset(90f, 30f))
            release()
        }
        waitForIdle()
        assertTrue(viewport.zoom > 1f)
        assertTrue(selected.isEmpty())
        // The first event after the zoom starts from there, so only the last move counts from it.
        assertNear(grabbed + Offset(50f, 50f), card("child2").topLeft, "still following the pointer", by = 45f)
    }

    @Test
    fun oneFingerStillPansAndAnEmptyCornerComesBack() = runComposeUiTest {
        canvas(TreeViewport())
        val before = card("child2").topLeft
        onRoot().performTouchInput {
            down(Offset(500f, 400f))
            for (i in 1..10) moveTo(Offset(500f - 20f * i, 400f), delayMillis = 100)
            up()
        }
        waitForIdle()
        assertTrue(card("child2").left < before.x - 100f, "a finger scrolls the canvas")
        assertTrue(selected.isEmpty())
        repeat(6) {
            onRoot().performTouchInput {
                down(Offset(100f, 250f))
                for (i in 1..10) moveTo(Offset(100f + 55f * i, 250f))
                up()
            }
            onRoot().performTouchInput {
                down(Offset(350f, 50f))
                for (i in 1..10) moveTo(Offset(350f, 50f + 40f * i))
                up()
            }
        }
        waitForIdle()
        assertPartInView(wide, 1f, "the top left corner of the room holds nothing")
    }

    @Test
    fun aTapWithAFingerStillSelects() = runComposeUiTest {
        canvas(TreeViewport())
        onRoot().performTouchInput { click(card("child1").center) }
        waitForIdle()
        assertEquals(listOf("child1"), selected)
    }

    @Test
    fun theZoomButtonsGoToTheNextStepFromAZoomInBetween() = runComposeUiTest {
        val viewport = TreeViewport().apply { zoom = 1.1f }
        canvas(viewport)
        onNodeWithContentDescription("Zoom in").performClick()
        waitForIdle()
        assertEquals(1.25f, viewport.zoom)
        viewport.zoom = 1.1f
        waitForIdle()
        onNodeWithContentDescription("Zoom out").performClick()
        waitForIdle()
        assertEquals(1f, viewport.zoom)
    }
}
