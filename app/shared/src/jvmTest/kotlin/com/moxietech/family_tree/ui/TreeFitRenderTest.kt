package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.CanvasMove
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-152: *Fit*, the zoom buttons and the pinch on the rendered canvas, read from where people are drawn. */
@OptIn(ExperimentalTestApi::class)
class TreeFitRenderTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
    private val children = (1..12).map { "child$it" }
    private val wide = TreeLayoutEngine.layout(GraphSlice(listOf("ana", "luis") + children, listOf(union("U", "ana", "luis", *children.toTypedArray()))))
    private val alone = TreeLayoutEngine.layout(GraphSlice(listOf("ana"), emptyList()))

    // Fourteen generations, one child each.
    private val line = (1..14).map { "gen$it" }
    private val tall = TreeLayoutEngine.layout(GraphSlice(line, line.zipWithNext().mapIndexed { i, (a, b) -> union("L$i", a, null, b) }))

    private var size by mutableStateOf(DpSize(700.dp, 500.dp))
    private var move by mutableStateOf<CanvasMove?>(null)

    private fun name(id: String) = id.replaceFirstChar(Char::uppercase)

    private fun ComposeUiTest.canvas(viewport: TreeViewport, layout: TreeLayout = wide) {
        setContent {
            Box(Modifier.size(size)) {
                TreeCanvas(
                    layout = layout,
                    people = layout.people.associate { it.personId to person(it.personId, given = name(it.personId)) },
                    viewer = viewer,
                    selectedId = null,
                    rootId = null,
                    onSelect = {},
                    viewport = viewport,
                    move = move,
                    onMoved = { _, _ -> move = null },
                )
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.card(id: String): Rect = onNodeWithText(name(id)).fetchSemanticsNode().let { node ->
        val scale = node.layoutInfo.coordinates.let { it.localToRoot(Offset(100f, 0f)).x - it.localToRoot(Offset.Zero).x } / 100f
        val at = node.positionInRoot
        Rect(at.x, at.y, at.x + node.size.width * scale, at.y + node.size.height * scale)
    }

    private fun ComposeUiTest.button(label: String) = onNodeWithContentDescription(label)

    private fun ComposeUiTest.press(label: String) {
        button(label).performClick()
        waitForIdle()
    }

    private val fit = "Fit the whole tree"
    private val middle get() = Offset(size.width.value / 2, size.height.value / 2)

    private fun assertNear(expected: Offset, actual: Offset, message: String, by: Float = 1.5f) =
        assertTrue(abs(expected.x - actual.x) <= by && abs(expected.y - actual.y) <= by, "$message: expected $expected, was $actual")

    @Test
    fun fitShowsEveryoneClearOfTheControlsFromAnywhere() {
        for (canvas in listOf(DpSize(700.dp, 500.dp), DpSize(360.dp, 560.dp), DpSize(800.dp, 200.dp), DpSize(211.dp, 183.dp), DpSize(111.dp, 183.dp)))
            for ((tree, layout) in mapOf("wide" to wide, "tall" to tall)) for (start in listOf(0.3f, 1f, 1.5f)) runComposeUiTest {
                size = canvas
                val viewport = TreeViewport().apply { zoom = start }
                canvas(viewport, layout)
                runOnIdle { viewport.moveTo(Offset(1e6f, 1e6f)) }
                waitForIdle()
                press(fit)
                assertTrue(viewport.zoom < 0.5f, "$tree needs less than 50%")
                // The margin is smaller in a small canvas.
                val beside = minOf(20f, canvas.width.value / 8 - 1)
                val above = if (canvas.height < 200.dp) 8f else 12f
                val inside = Rect(beside, above, canvas.width.value - beside, canvas.height.value - above)
                val controls = listOf("Zoom in", "Zoom out", "Reset zoom", fit).map { button(it).fetchSemanticsNode().boundsInRoot }
                assertTrue(controls.all { it.width >= 48f && it.height >= 40f && it.right <= canvas.width.value && it.bottom <= canvas.height.value }, "every button is whole: $controls")
                layout.people.forEach { placed ->
                    val card = card(placed.personId)
                    assertTrue(inside.contains(card.topLeft) && inside.contains(card.bottomRight), "$tree in $canvas: ${placed.personId} at $card")
                    assertTrue(controls.none { it.overlaps(card) }, "$tree in $canvas: ${placed.personId} behind the controls")
                }
            }
    }

    @Test
    fun theControlsLeaveTheTreeRoomInEverySmallCanvas() {
        for (width in listOf(111, 151, 200, 245, 270, 320)) for (height in listOf(100, 123, 135, 160, 200, 226)) for ((tree, layout) in mapOf("wide" to wide, "tall" to tall)) runComposeUiTest {
            size = DpSize(width.dp, height.dp)
            canvas(TreeViewport(), layout)
            press(fit)
            val controls = listOf("Zoom in", "Zoom out", "Reset zoom", fit).map { button(it).fetchSemanticsNode().boundsInRoot }
            assertTrue(controls.all { it.width >= 48f && it.height >= 24f && it.left >= 0f && it.top >= 0f }, "$width x $height: $controls")
            val whole = Rect(0f, 0f, width.toFloat(), height.toFloat())
            val cards = layout.people.map { card(it.personId) }
            val extent = maxOf(cards.maxOf { it.right } - cards.minOf { it.left }, cards.maxOf { it.bottom } - cards.minOf { it.top })
            assertTrue(extent >= 20f, "$tree in $width x $height is only $extent large")
            layout.people.forEach { placed ->
                val card = card(placed.personId)
                assertTrue(whole.contains(card.topLeft) && whole.contains(card.bottomRight), "$tree in $width x $height: ${placed.personId} at $card")
                assertTrue(controls.none { it.overlaps(card) }, "$tree in $width x $height: ${placed.personId} at $card behind $controls")
            }
        }
    }

    @Test
    fun aSmallTreeIsCenteredAtItsFullSize() = runComposeUiTest {
        val viewport = TreeViewport().apply { zoom = 1.5f }
        canvas(viewport, alone)
        press(fit)
        assertEquals(1f, viewport.zoom)
        assertNear(middle, card("ana").center, "in the middle")
        // Again at the same zoom, from another place.
        runOnIdle { viewport.moveTo(viewport.offset + Offset(200f, 150f)) }
        waitForIdle()
        press(fit)
        assertNear(middle, card("ana").center, "back in the middle")
    }

    @Test
    fun fitWorksWithTheKeyboard() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        button(fit).performSemanticsAction(SemanticsActions.RequestFocus)
        button(fit).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(viewport.smallestZoom, viewport.zoom)
        assertTrue(viewport.zoom < 0.5f)
    }

    @Test
    fun theButtonsAndTheResetKeepTheMiddleInPlace() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        runOnIdle { viewport.moveTo(viewport.offset + card("child6").center - middle) }
        waitForIdle()
        for (label in listOf("Zoom in", "Zoom in", "Zoom out", "Reset zoom", "Zoom out", "Zoom out", "Zoom out", "Zoom out", "Zoom in", "Reset zoom")) {
            // Below 100% the scroll range could otherwise pull it away.
            if (label == "Reset zoom" && viewport.zoom == 1f) continue
            press(label)
            assertNear(middle, card("child6").center, "$label to ${viewport.zoom}")
        }
        assertEquals(1f, viewport.zoom)
    }

    @Test
    fun theVisibilityLimitWinsOverTheMiddle() = runComposeUiTest {
        val viewport = TreeViewport().apply { zoom = 0.5f }
        canvas(viewport, alone)
        // The card up in the corner, far from the middle.
        runOnIdle { viewport.moveTo(viewport.offset + card("ana").topLeft - Offset(-60f, 0f)) }
        waitForIdle()
        repeat(5) { press("Zoom in") }
        assertEquals(1.5f, viewport.zoom)
        assertTrue(card("ana").right >= 20f && card("ana").bottom >= 20f, "still in view: ${card("ana")}")
    }

    @Test
    fun zoomingOutStopsWhereTheWholeTreeFits() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        var presses = 0
        while (viewport.zoom != viewport.smallestZoom) {
            press("Zoom out")
            assertTrue(++presses < 15, "still at ${viewport.zoom}")
        }
        button("Zoom out").assertIsNotEnabled()
        val whole = viewport.zoom
        press(fit)
        assertEquals(whole, viewport.zoom)
        press("Zoom in")
        assertTrue(viewport.zoom > whole && viewport.zoom < 0.5f, "a step, not a jump: ${viewport.zoom}")
        button("Zoom out").assertIsEnabled()
    }

    @Test
    fun aTreeThatFitsAtHalfSizeStillStopsThere() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport, alone)
        repeat(3) { press("Zoom out") }
        assertEquals(0.5f, viewport.zoom)
        button("Zoom out").assertIsNotEnabled()
    }

    /** Two fingers move from [from] to [to], in steps. */
    private fun ComposeUiTest.pinch(from: Pair<Offset, Offset>, to: Pair<Offset, Offset>) {
        onRoot().performTouchInput {
            down(0, from.first)
            down(1, from.second)
            for (i in 1..20) {
                updatePointerTo(0, from.first + (to.first - from.first) * (i / 20f))
                updatePointerTo(1, from.second + (to.second - from.second) * (i / 20f))
                move()
            }
            up(0)
            up(1)
        }
        waitForIdle()
    }

    @Test
    fun aPinchKeepsWhatIsBetweenTheFingersThere() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val at = card("child2").center
        val apart = Offset(60f, 0f)
        pinch((at - apart) to (at + apart), (at - apart * 0.5f) to (at + apart * 0.5f))
        assertEquals(0.5f, viewport.zoom, 0.02f)
        assertNear(at, card("child2").center, "fingers closing", by = 3f)

        // Opening again while the hand moves: the card goes with it.
        val moved = at + Offset(80f, -60f)
        pinch((at - apart * 0.5f) to (at + apart * 0.5f), (moved - apart) to (moved + apart))
        assertEquals(1f, viewport.zoom, 0.04f)
        assertNear(moved, card("child2").center, "fingers opening and moving", by = 4f)
    }

    @Test
    fun aPinchStopsWhereTheWholeTreeFits() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        repeat(3) { pinch(Offset(100f, 250f) to Offset(600f, 250f), Offset(320f, 250f) to Offset(380f, 250f)) }
        assertEquals(viewport.smallestZoom, viewport.zoom)
        assertTrue(viewport.zoom < 0.5f)
    }

    @Test
    fun onlyFitFits() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        assertEquals(1f, viewport.zoom, "opening")
        press(fit)
        val narrow = viewport.zoom
        size = DpSize(1000.dp, 500.dp)
        waitForIdle()
        assertEquals(narrow, viewport.zoom, "a wider canvas (the panel hidden) keeps the zoom")
        assertTrue(viewport.smallestZoom > narrow)
        button("Zoom out").assertIsNotEnabled()
        // The wheel goes on from there without a jump.
        onRoot().performMouseInput {
            moveTo(Offset(300f, 250f))
            scroll(-0.2f)
        }
        waitForIdle()
        assertTrue(viewport.zoom > narrow && viewport.zoom < narrow * 1.1f, "$narrow to ${viewport.zoom}")
        press(fit)
        assertTrue(viewport.zoom > narrow * 1.2f, "asked again, it uses the room")
        size = DpSize(700.dp, 500.dp)
        val before = viewport.zoom
        waitForIdle()
        assertEquals(before, viewport.zoom, "and a narrower one too")
    }

    @Test
    fun fitStopsAMoveToAPerson() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        mainClock.autoAdvance = false
        move = CanvasMove(1, "child12", CanvasMove.Kind.CENTER)
        repeat(8) { mainClock.advanceTimeByFrame() }
        assertTrue(viewport.isScrolling(), "on its way")
        button(fit).performClick()
        mainClock.autoAdvance = true
        waitForIdle()
        val people = wide.people.map { card(it.personId) }
        assertNear(Offset(people.minOf { it.left }, 0f), Offset(700f - people.maxOf { it.right }, 0f), "centered, not moved on")
    }

    @Test
    fun farOutCardsShowALargerNameThenNothingAndAreReadAloudTheSame() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        fun spoken() = onNodeWithText("Child6").fetchSemanticsNode().config.let { it.getOrNull(SemanticsProperties.Text)?.map { t -> t.text } to it.getOrNull(SemanticsProperties.ContentDescription) }
        fun letters(): Float? = onNodeWithText("Child6", useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.let { action ->
            mutableListOf<TextLayoutResult>().also { action.action!!(it) }.single().layoutInput.style.fontSize.value
        }
        val full = spoken()
        assertEquals(14f, letters())
        for (zoom in listOf(0.45f, 0.3f)) {
            runOnIdle { viewport.zoom = zoom }
            waitForIdle()
            assertTrue(letters()!! * zoom in 9f..13f, "readable at $zoom: ${letters()}")
            assertEquals(full, spoken(), "at $zoom")
        }
        runOnIdle { viewport.zoom = 0.2f }
        waitForIdle()
        assertEquals(null, letters(), "no text drawn")
        assertEquals(full, spoken(), "at 20%")
    }
}
