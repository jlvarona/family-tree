package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.CanvasMove
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * FT-151: the canvas goes to the chosen person. Positions are read from where the cards are
 * drawn: on the canvas alone, then through the real app beside its side panel and under a
 * phone's sheet.
 */
@OptIn(ExperimentalTestApi::class)
class CenterOnPersonTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    // Three generations, wider and taller than any canvas here.
    private val children = (1..12).map { "child$it" }
    private val ids = listOf("ana", "luis") + children + listOf("grandkid", "greatkid", "lastkid")
    private val unions = listOf(
        union("U", "ana", "luis", *children.toTypedArray()),
        union("G", "child12", null, "grandkid"),
        union("GG", "grandkid", null, "greatkid"),
        union("GGG", "greatkid", null, "lastkid"),
    )
    private val people = ids.map { person(it, given = name(it)) }
    private val graph = TreeGraphDto(TREE_ID, people, unions)
    private val config = LayoutConfig()
    private val layout = TreeLayoutEngine.layout(GraphSlice(ids, unions), config)
    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
    private val middle = Offset(350f, 250f)

    private fun name(id: String) = id.replaceFirstChar(Char::uppercase)

    private class Shown(layout: TreeLayout) {
        var move by mutableStateOf<CanvasMove?>(null)
        var layout by mutableStateOf(layout)
        val done = mutableListOf<Long>()
    }

    private fun ComposeUiTest.canvas(viewport: TreeViewport = TreeViewport()): Shown {
        val shown = Shown(layout)
        setContent {
            Box(Modifier.size(700.dp, 500.dp)) {
                TreeCanvas(
                    layout = shown.layout,
                    people = people.associateBy { it.id },
                    viewer = viewer,
                    selectedId = null,
                    rootId = null,
                    onSelect = {},
                    config = config,
                    viewport = viewport,
                    move = shown.move,
                    onMoved = { id, _ -> shown.done += id; if (shown.move?.id == id) shown.move = null },
                )
            }
        }
        waitForIdle()
        return shown
    }

    /** Where a person's card (its name and "Deceased" together) is drawn, also outside the canvas. */
    private fun ComposeUiTest.card(id: String): Rect = onNode(hasText(name(id)) and hasText("Deceased")).fetchSemanticsNode().let { node ->
        val scale = node.layoutInfo.coordinates.let { it.localToRoot(Offset(100f, 0f)).x - it.localToRoot(Offset.Zero).x } / 100f
        val at = node.positionInRoot
        Rect(at.x, at.y, at.x + node.size.width * scale, at.y + node.size.height * scale)
    }

    private fun assertNear(expected: Offset, actual: Offset, message: String, by: Float = 1.5f) =
        assertTrue(abs(expected.x - actual.x) <= by && abs(expected.y - actual.y) <= by, "$message: expected $expected, was $actual")

    @Test
    fun everyoneIsCenteredAlsoAtTheEdgesAtEveryZoom() {
        for (zoom in listOf(0.5f, 1f, 1.5f)) runComposeUiTest {
            val shown = canvas(TreeViewport().apply { this.zoom = zoom })
            listOf("ana", "child1", "child6", "child12", "lastkid").forEachIndexed { i, id ->
                shown.move = CanvasMove(i.toLong(), id, CanvasMove.Kind.CENTER)
                waitForIdle()
                assertNear(middle, card(id).center, "$id at $zoom")
            }
            assertEquals(listOf(0L, 1, 2, 3, 4), shown.done)
        }
    }

    @Test
    fun theCanvasGlidesThereAndAZoomOnTheWayStillEndsInTheMiddle() = runComposeUiTest {
        val viewport = TreeViewport()
        val shown = canvas(viewport)
        val start = card("lastkid").center
        mainClock.autoAdvance = false
        shown.move = CanvasMove(1, "lastkid", CanvasMove.Kind.CENTER)
        mainClock.advanceTimeBy(200)
        val halfway = card("lastkid").center
        assertTrue(halfway.x < start.x - 20f && halfway.x > middle.x + 20f, "on its way: $start, $halfway")
        viewport.zoom = 0.67f
        mainClock.autoAdvance = true
        waitForIdle()
        assertNear(middle, card("lastkid").center, "after the zoom")
    }

    @Test
    fun aHiddenPersonIsBroughtIntoViewAndAVisibleOneMovesNothing() = runComposeUiTest {
        val shown = canvas()
        val before = card("child2")
        shown.move = CanvasMove(1, "child2", CanvasMove.Kind.REVEAL)
        waitForIdle()
        assertEquals(before, card("child2"), "already in view")
        shown.move = CanvasMove(2, "child12", CanvasMove.Kind.REVEAL)
        waitForIdle()
        assertTrue(Rect(0f, 0f, 700f, 500f).contains(card("child12").center), "in view: ${card("child12")}")
        assertEquals(listOf(1L, 2), shown.done)
    }

    @Test
    fun someoneNotDrawnMovesNothingNowOrInALaterView() = runComposeUiTest {
        val shown = canvas()
        shown.layout = TreeLayoutEngine.layout(GraphSlice(listOf("ana", "child1"), listOf(union("U", "ana", null, "child1"))), config)
        waitForIdle()
        val before = card("ana")
        shown.move = CanvasMove(1, "lastkid", CanvasMove.Kind.CENTER)
        waitForIdle()
        assertEquals(before, card("ana"))
        assertEquals(listOf(1L), shown.done, "it doesn't wait for a view that draws them")
    }

    @Test
    fun draggingTheWheelOrAFingerStopsItForGood() {
        val gestures = mapOf<String, ComposeUiTest.() -> Unit>(
            "drag" to { onRoot().performMouseInput { moveTo(Offset(600f, 450f)); press(); moveTo(Offset(590f, 450f)); moveTo(Offset(580f, 450f)); release() } },
            "wheel" to { onRoot().performMouseInput { moveTo(Offset(600f, 450f)); scroll(1f) } },
            // Upwards only: the sideways half stops with it.
            "finger" to { onRoot().performTouchInput { down(Offset(600f, 450f)); moveTo(Offset(600f, 420f)); moveTo(Offset(600f, 400f)); moveTo(Offset(600f, 400f), delayMillis = 500); up() } },
            "finger sideways" to { onRoot().performTouchInput { down(Offset(600f, 450f)); moveTo(Offset(630f, 450f)); moveTo(Offset(650f, 450f)); moveTo(Offset(650f, 450f), delayMillis = 500); up() } },
        )
        for ((name, gesture) in gestures) runComposeUiTest {
            val viewport = TreeViewport()
            val shown = canvas(viewport)
            mainClock.autoAdvance = false
            shown.move = CanvasMove(1, "lastkid", CanvasMove.Kind.CENTER)
            mainClock.advanceTimeBy(150)
            assertTrue(viewport.isScrolling(), "$name: it was moving")
            gesture()
            mainClock.advanceTimeByFrame()
            fun at() = viewport.horizontal.value to viewport.vertical.value
            val stoppedAt = at()
            mainClock.autoAdvance = true
            waitForIdle()
            assertEquals(stoppedAt, at(), "$name: it stays where the user took over")
            assertTrue(card("lastkid").center.x > middle.x + 100f, "$name: not centered")
            assertEquals(listOf(1L), shown.done, name)
            // A later reload of the tree doesn't take it up again.
            shown.layout = shown.layout.copy(width = shown.layout.width + 1f)
            waitForIdle()
            assertEquals(stoppedAt, at(), "$name: after a reload")
        }
    }

    // --- Through the real app ------------------------------------------------------------

    /** The visible canvas's right edge, from the zoom buttons 16 dp inside its corner. */
    private fun ComposeUiTest.canvasRight() = onNodeWithContentDescription("Zoom in").fetchSemanticsNode().boundsInRoot.right + 16f

    private fun ComposeUiTest.assertCentered(id: String, message: String) {
        val expected = (24f + canvasRight()) / 2
        // The button's own bounds may be a little narrower than the column around it.
        assertTrue(abs(expected - card(id).center.x) <= 12f, "$message: $expected, ${card(id)}")
    }

    private fun ComposeUiTest.pressCenter() {
        onNodeWithText("Center tree here").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    @Test
    fun centerTreeHereWorksInTheWholeTreeWithThePanelShownOrHidden() = runComposeUiTest {
        val harness = AppHarness(graph)
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.selectPerson("child9")
        waitForIdle()
        pressCenter()
        assertCentered("child9", "beside the panel")
        assertEquals("child9", harness.controller.state.value.treeScreen?.rootPersonId)
        val centered = card("child9")

        // The reported case: moved away, then the same button again.
        onRoot().performMouseInput { moveTo(Offset(300f, 600f)); press(); for (i in 1..10) moveTo(Offset(300f + 20f * i, 600f)); release() }
        waitForIdle()
        assertTrue(card("child9").left > centered.left + 100f)
        pressCenter()
        assertNear(centered.center, card("child9").center, "again")

        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        harness.controller.centerOn("child3")
        waitForIdle()
        assertCentered("child3", "with the panel hidden")
        assertNull(harness.controller.state.value.treeScreen?.move)
    }

    @Test
    fun aBranchViewIsRebuiltAndThenCentered() = runComposeUiTest {
        val harness = AppHarness(graph, mapOf("descendants" to people.filter { it.id in setOf("grandkid", "greatkid", "lastkid") }))
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("child12")
        harness.controller.showView(TreeViewKind.DESCENDANTS)
        waitForIdle()
        harness.controller.selectPerson("grandkid")
        waitForIdle()
        pressCenter()
        assertCentered("grandkid", "in the new layout")
        onNode(hasText("Child3") and hasText("Deceased")).assertDoesNotExist()
    }

    @Test
    fun backToTreeKeepsThePlaceLeftBehind() = runComposeUiTest {
        val harness = AppHarness(graph, mapOf("person" to people.first { it.id == "child9" }, "events" to emptyList<Any>()))
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("child9")
        waitForIdle()
        harness.controller.selectPerson("child9")
        waitForIdle()
        onRoot().performMouseInput { moveTo(Offset(300f, 600f)); press(); for (i in 1..10) moveTo(Offset(300f + 10f * i, 600f - 3f * i)); release() }
        waitForIdle()
        val left = card("child9")
        harness.controller.navigate(Route.Person(TREE_ID, "child9"))
        waitForIdle()
        onAllNodesWithText("Back to tree").onFirst().performClick()
        waitForIdle()
        assertEquals(left, card("child9"))
    }

    @Test
    fun aRelativeFromThePanelIsBroughtIntoView() = runComposeUiTest {
        val harness = AppHarness(graph)
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.selectPerson("ana")
        waitForIdle()
        assertTrue(card("child12").left > canvasRight(), "out of sight at first")
        // The list's entry, not the card (whose merged text also says "Deceased").
        onNode(hasText("Child12") and !hasText("Deceased")).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals("child12", harness.controller.state.value.treeScreen?.selectedPersonId)
        assertCentered("child12", "brought into view")
    }

    @Test
    fun onAPhoneThePersonIsCenteredAboveTheSheet() = runDesktopComposeUiTest(400, 800) {
        val harness = AppHarness(graph)
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.selectPerson("child9")
        waitForIdle()
        pressCenter()
        val card = card("child9")
        assertTrue(abs(200f - card.center.x) <= 1.5f, "across: $card")
        // The toolbar's last action ends 8 dp above the canvas (a button's touch area is a little taller).
        val canvasTop = onNodeWithText("Activity").fetchSemanticsNode().boundsInRoot.bottom
        val sheetTop = 400f
        assertTrue(card.top >= canvasTop && card.bottom <= sheetTop, "between the toolbar ($canvasTop) and the sheet: $card")
        assertTrue(abs((canvasTop + sheetTop) / 2 - card.center.y) <= 10f, "in the middle of what is left: $card")

        // Without the sheet, the whole canvas counts again.
        harness.controller.selectPerson(null)
        waitForIdle()
        harness.controller.centerOn("child3")
        waitForIdle()
        assertTrue(card("child3").center.y > sheetTop, "the middle of the whole canvas: ${card("child3")}")
    }

    @Test
    fun aSheetPulledUpOverTheTreeGivesWayToThePersonCentered() = runDesktopComposeUiTest(400, 800) {
        val harness = AppHarness(graph)
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.selectPerson("child9")
        waitForIdle()
        val button = { onNodeWithText("Center tree here").fetchSemanticsNode().positionInRoot.y }
        val half = button()
        onNodeWithText("Center tree here").performTouchInput { swipeUp(startY = 0f, endY = -350f) }
        waitForIdle()
        assertTrue(button() < half - 100f, "pulled up from $half: ${button()}")
        pressCenter()
        assertEquals(half, button(), "half way again")
        assertTrue(abs(200f - card("child9").center.x) <= 1.5f && card("child9").bottom <= 400f, "above it: ${card("child9")}")
    }

    // --- PR #97 review ---------------------------------------------------------------------

    private fun ComposeUiTest.sheetTop() = onNodeWithContentDescription("Drag handle").fetchSemanticsNode().positionInRoot.y

    @Test
    fun aRelativeChosenFromASheetPulledUpIsUncovered() = runDesktopComposeUiTest(400, 800) {
        val harness = AppHarness(graph)
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.selectPerson("child12")
        waitForIdle()
        val half = sheetTop()
        onNodeWithText("Center tree here").performTouchInput { swipeUp(startY = 0f, endY = -350f) }
        waitForIdle()
        assertTrue(sheetTop() < half - 100f, "pulled up from $half: ${sheetTop()}")
        onNode(hasText("Ana") and !hasText("Deceased")).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals("ana", harness.controller.state.value.treeScreen?.selectedPersonId)
        val canvasTop = onNodeWithText("Activity").fetchSemanticsNode().boundsInRoot.bottom
        assertEquals(half, sheetTop(), "half way again")
        // In sight means its middle is, as everywhere (the story moves nobody already in sight).
        assertTrue(card("ana").top >= canvasTop && card("ana").center.y <= sheetTop(), "between $canvasTop and ${sheetTop()}: ${card("ana")}")
    }

    @Test
    fun inAShortWindowTheToolbarGivesWayToThePersonUntilTheSheetCloses() {
        // 640: a few pixels are left above the sheet, but no room for a card.
        for (height in listOf(400, 500, 600, 640)) runDesktopComposeUiTest(400, height) {
            val harness = AppHarness(graph)
            setContent { FamilyTreeApp(harness.controller) }
            waitForIdle()
            val before = card("ana")
            harness.controller.selectPerson("ana")
            waitForIdle()
            assertEquals(before, card("ana"), "$height: choosing a card moves nothing")
            val header = onNodeWithText("Account").fetchSemanticsNode().boundsInRoot.bottom

            fun assertUncovered(id: String) = card(id).let {
                assertTrue(it.top >= header && it.bottom <= sheetTop(), "$id at $height, between $header and ${sheetTop()}: $it")
            }
            pressCenter()
            assertUncovered("ana")
            assertTrue(abs(200f - card("ana").center.x) <= 1.5f, "$height: ${card("ana")}")
            onNode(hasText("Child12") and !hasText("Deceased")).performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            assertUncovered("child12")

            onNodeWithText("Activity").assertIsNotDisplayed()
            harness.controller.selectPerson(null)
            waitForIdle()
            onNodeWithText("Activity").assertIsDisplayed()
        }
    }

    @Test
    fun aRelativeChosenWhileAViewFailedDoesNotMoveAnotherView() = runComposeUiTest {
        val harness = AppHarness(graph) // no "ancestors" answer: that view fails
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("ana")
        waitForIdle()
        harness.controller.selectPerson("ana")
        waitForIdle()
        val before = card("child12")
        harness.controller.showView(TreeViewKind.ANCESTORS)
        waitForIdle()
        harness.controller.selectRelative("child12")
        waitForIdle()
        harness.controller.showView(TreeViewKind.FULL)
        waitForIdle()
        assertEquals(before, card("child12"))
    }
}
