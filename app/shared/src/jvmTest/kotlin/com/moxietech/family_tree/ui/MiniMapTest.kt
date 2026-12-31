package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.CanvasMove
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.Area
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.MiniMapScale
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.tree.TreeVisibility
import com.moxietech.family_tree.union
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** FT-155: the mini-map on the rendered canvas; where the canvas is, is read from where people are drawn. */
@OptIn(ExperimentalTestApi::class)
class MiniMapTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
    private val config = LayoutConfig()

    // Ana and Luis, their twelve children, and a grandchild of the first.
    private val children = (1..12).map { "child$it" }
    private val ids = listOf("ana", "luis") + children + "grandchild"
    private val unions = listOf(union("U", "ana", "luis", *children.toTypedArray()), union("V", "child1", null, "grandchild"))
    private val wide = TreeLayoutEngine.layout(GraphSlice(ids, unions), config)

    private var size by mutableStateOf(DpSize(900.dp, 600.dp))
    private var shown by mutableStateOf(true)
    private var selected by mutableStateOf<String?>(null)
    private var root by mutableStateOf<String?>(null)
    private var redacted by mutableStateOf(emptySet<String>())
    private var move by mutableStateOf<CanvasMove?>(null)
    private var family by mutableStateOf<CanvasTarget?>(null)
    private val taps = mutableListOf<Any?>()
    private val drops = mutableListOf<Pair<String, CanvasTarget?>>()

    private fun name(id: String) = id.replaceFirstChar(Char::uppercase)

    private fun ComposeUiTest.canvas(viewport: TreeViewport, layout: TreeLayout = wide) {
        setContent {
            Box(Modifier.size(size)) {
                TreeCanvas(
                    layout = layout,
                    people = layout.people.associate { it.personId to person(it.personId, given = name(it.personId)).copy(redacted = it.personId in redacted) },
                    viewer = viewer,
                    selectedId = selected,
                    rootId = root,
                    onSelect = { taps += it },
                    onTarget = { taps += it },
                    config = config,
                    viewport = viewport,
                    connect = ConnectHandles(open = {}, drop = { id, target -> drops += id to target }),
                    miniMap = MiniMapChoice(shown) { shown = it },
                    move = move,
                    onMoved = { _, _ -> move = null },
                    selectedFamily = family,
                )
            }
        }
        waitForIdle()
    }

    private val hide = "Hide mini-map"
    private val show = "Show mini-map"
    private fun ComposeUiTest.isThere(label: String) = onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty()

    /** The map, right over its button and as wide. */
    private fun ComposeUiTest.map(layout: TreeLayout = wide): Rect {
        val button = onNodeWithContentDescription(hide).fetchSemanticsNode().boundsInRoot
        // The button is 48 high, with 8 beside it.
        val bottom = button.center.y - 24f
        val height = MiniMapScale.size(TreeVisibility(layout, config).bounds!!, minOf(220f, size.width.value / 3), minOf(140f, size.height.value / 3), 56f, 6f, 0.25f).second
        return Rect(button.left - 8f, bottom - height, button.right + 8f, bottom)
    }

    private fun ComposeUiTest.onMap(x: Float, y: Float): Offset {
        val map = map()
        val (mx, my) = MiniMapScale(TreeVisibility(wide, config).bounds!!, map.width, map.height, 6f, 0.25f).toMap(x, y)
        return map.topLeft + Offset(mx, my)
    }

    private fun ComposeUiTest.onMap(id: String) = wide.people.first { it.personId == id }.let { onMap(it.x + config.cardWidth / 2, it.y + config.cardHeight / 2) }

    private fun ComposeUiTest.card(id: String): Offset = onNodeWithText(name(id)).fetchSemanticsNode().let { node ->
        val scale = node.layoutInfo.coordinates.let { it.localToRoot(Offset(100f, 0f)).x - it.localToRoot(Offset.Zero).x } / 100f
        node.positionInRoot + Offset(node.size.width.toFloat(), node.size.height.toFloat()) * (scale / 2)
    }

    private val middle get() = Offset(size.width.value / 2, size.height.value / 2)

    private fun assertNear(expected: Offset, actual: Offset, message: String, by: Float = 1.5f) =
        assertTrue(abs(expected.x - actual.x) <= by && abs(expected.y - actual.y) <= by, "$message: expected $expected, was $actual")

    @Test
    fun aClickCentersTheCanvasThereAndSelectsNothing() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        for (id in listOf("child9", "ana", "grandchild", "child12")) {
            val at = onMap(id)
            onRoot().performMouseInput { click(at) }
            waitForIdle()
            assertNear(middle, card(id), id, by = 2f)
        }
        assertEquals(1f, viewport.zoom)
        assertEquals(emptyList(), taps, "nothing under the map is pressed")
    }

    @Test
    fun aClickCentersAtOtherZoomsAndWithAFinger() {
        for (zoom in listOf(0.6f, 1.5f)) runComposeUiTest {
            canvas(TreeViewport().apply { this.zoom = zoom })
            val at = onMap("child7")
            onRoot().performTouchInput { click(at) }
            waitForIdle()
            assertNear(middle, card("child7"), "at $zoom", by = 2f)
        }
    }

    @Test
    fun draggingFollowsThePointerAsItMoves() = runComposeUiTest {
        canvas(TreeViewport())
        val from = onMap("child5")
        val to = onMap("child10")
        onRoot().performMouseInput {
            moveTo(from)
            press()
            for (i in 1..5) moveTo(from + (to - from) * (i / 10f))
        }
        waitForIdle()
        val half = (wide.people.first { it.personId == "child5" }.x + wide.people.first { it.personId == "child10" }.x) / 2
        assertNear(middle, card("child5") + Offset(half - wide.people.first { it.personId == "child5" }.x, 0f), "half way, still pressed", by = 2f)
        onRoot().performMouseInput {
            for (i in 6..10) moveTo(from + (to - from) * (i / 10f))
            release()
        }
        waitForIdle()
        assertNear(middle, card("child10"), "at the end", by = 2f)
        assertEquals(emptyList(), taps)
    }

    @Test
    fun draggingTheOutlineTakesItFromWhereItWasGrabbed() = runComposeUiTest {
        canvas(TreeViewport())
        onMap("child6").let { at -> onRoot().performMouseInput { click(at) } }
        waitForIdle()
        val grabbed = onMap("child6") + Offset(20f, 5f)
        val before = card("child6")
        // 14 px on the map, and what they are in the tree.
        val step = onMap("child7").x - onMap("child6").x
        onRoot().performMouseInput {
            moveTo(grabbed)
            press()
            for (i in 1..10) moveTo(grabbed + Offset(step * i / 10f, 0f))
            release()
        }
        waitForIdle()
        assertNear(before, card("child7"), "moved by a card, without a jump", by = 2f)
    }

    @Test
    fun aDragPastTheEdgeKeepsPartOfTheTreeInView() = runComposeUiTest {
        canvas(TreeViewport())
        val from = onMap("child6")
        onRoot().performMouseInput {
            moveTo(from)
            press()
            for (i in 1..10) moveTo(from + Offset(60f * i, 0f))
            release()
        }
        waitForIdle()
        assertTrue(card("child12").x + config.cardWidth / 2 >= 20f, "still in view: ${card("child12")}")
    }

    /** The accent-coloured pixels on the map: the outline, and the marks. */
    private fun ComposeUiTest.accentBox(within: Rect): Rect? {
        val pixels = onRoot().captureToImage().toPixelMap()
        fun isAccent(c: Color) = abs(c.red - Palette.accent.red) + abs(c.green - Palette.accent.green) + abs(c.blue - Palette.accent.blue) < 0.12f
        val hits = (within.top.toInt()..<within.bottom.toInt()).flatMap { y -> (within.left.toInt()..<within.right.toInt()).filter { isAccent(pixels[it, y]) }.map { it to y } }
        if (hits.isEmpty()) return null
        return Rect(hits.minOf { it.first }.toFloat(), hits.minOf { it.second }.toFloat(), hits.maxOf { it.first } + 1f, hits.maxOf { it.second } + 1f)
    }

    private fun ComposeUiTest.assertOutlineMatches(viewport: TreeViewport, message: String) {
        val map = map()
        val bounds = TreeVisibility(wide, config).bounds!!
        // From where a card is drawn, not from the viewport's own idea of it.
        val placed = wide.people.first()
        val center = card(placed.personId)
        fun tree(x: Float, y: Float) = placed.x + config.cardWidth / 2 + (x - center.x) / viewport.zoom to placed.y + config.cardHeight / 2 + (y - center.y) / viewport.zoom
        val (left, top) = tree(0f, 0f)
        val (right, bottom) = tree(size.width.value, size.height.value)
        val expected = MiniMapScale(bounds, map.width, map.height, 6f, 0.25f).outline(Area(left, top, right, bottom), 6f)
        val actual = accentBox(map)!!.translate(-map.topLeft)
        assertNear(Offset(expected.left, expected.top), actual.topLeft, "$message, top left", by = 2f)
        assertNear(Offset(expected.right, expected.bottom), actual.bottomRight, "$message, bottom right", by = 2f)
    }

    @Test
    fun theOutlineFollowsPanningZoomingAndResizing() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        assertOutlineMatches(viewport, "opened")
        onRoot().performMouseInput {
            moveTo(Offset(600f, 500f))
            press()
            for (i in 1..10) moveTo(Offset(600f - 50f * i, 500f - 20f * i))
            release()
        }
        waitForIdle()
        assertOutlineMatches(viewport, "panned")
        onRoot().performMouseInput {
            moveTo(Offset(500f, 200f))
            scroll(-2f)
        }
        waitForIdle()
        assertTrue(viewport.zoom > 1.1f)
        assertOutlineMatches(viewport, "zoomed")
        size = DpSize(700.dp, 480.dp)
        waitForIdle()
        assertOutlineMatches(viewport, "resized")
    }

    @Test
    fun theSelectedPersonIsFilledAndTheRootRinged() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        fun around(id: String) = onMap(id).let { Rect(it.x - 9f, it.y - 9f, it.x + 10f, it.y + 10f) }
        // The view is at the left; these two are far from its outline.
        assertEquals(null, accentBox(around("child9")))
        assertEquals(null, accentBox(around("child11")))
        selected = "child9"
        root = "child11"
        waitForIdle()
        val filled = accentBox(around("child9"))!!
        val ring = accentBox(around("child11"))!!
        assertTrue(ring.width > filled.width && ring.height > filled.height, "$ring around the shape, $filled in its place")
        val pixels = onRoot().captureToImage().toPixelMap()
        val inRing = onMap("child11")
        assertFalse(pixels[inRing.x.toInt(), inRing.y.toInt()] == Palette.accent, "hollow")
    }

    @Test
    fun aPrivatePersonLooksLikeAnyoneElse() = runComposeUiTest {
        canvas(TreeViewport())
        val map = map()
        fun picture() = onRoot().captureToImage().toPixelMap().let { p -> (map.top.toInt()..<map.bottom.toInt()).flatMap { y -> (map.left.toInt()..<map.right.toInt()).map { p[it, y] } } }
        val before = picture()
        redacted = setOf("child8")
        waitForIdle()
        assertEquals(before, picture())
    }

    @Test
    fun itIsAwayWhileTheWholeTreeIsVisible() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        assertTrue(isThere(hide))
        onNodeWithContentDescription("Fit the whole tree").performClick()
        waitForIdle()
        assertFalse(isThere(hide) || isThere(show), "all in view")
        onNodeWithContentDescription("Reset zoom").performClick()
        waitForIdle()
        assertTrue(isThere(hide))
    }

    @Test
    fun theButtonHidesAndShowsItAndKeepsTheFocus() = runComposeUiTest {
        canvas(TreeViewport())
        val where = map()
        onNodeWithContentDescription(hide).performSemanticsAction(SemanticsActions.RequestFocus)
        onNodeWithContentDescription(hide).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithContentDescription(show).assertIsFocused()
        // Its place is the canvas's again.
        onRoot().performMouseInput { click(where.topCenter + Offset(0f, 5f)) }
        assertEquals(1, taps.size)
        onNodeWithContentDescription(show).performClick()
        waitForIdle()
        assertTrue(isThere(hide))
    }

    @Test
    fun itNeverMeetsTheZoomControlsNorLeavesTheCanvas() {
        var withMap = 0
        for (width in listOf(200, 288, 330, 380, 450, 620)) for (height in listOf(120, 170, 200, 240, 300, 500)) runComposeUiTest {
            size = DpSize(width.dp, height.dp)
            canvas(TreeViewport())
            if (!isThere(hide)) return@runComposeUiTest
            withMap++
            val map = map()
            val panel = Rect(16f, map.top, map.right, height - 16f)
            assertTrue(panel.top >= 0f && panel.right <= width, "$width x $height: $panel")
            val controls = listOf("Zoom in", "Zoom out", "Reset zoom", "Fit the whole tree").map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
            assertTrue(controls.none { it.overlaps(panel) }, "$width x $height: $panel over $controls")
        }
        assertTrue(withMap >= 6, "only $withMap sizes had one")
    }

    @Test
    fun aConnectionDraggedOverItsPlaceDropsOnTheCanvas() = runComposeUiTest {
        selected = "child3"
        val viewport = TreeViewport()
        canvas(viewport)
        // Someone's card behind the map.
        val map = map()
        runOnIdle { viewport.moveTo(viewport.offset + card("child2") - map.center) }
        waitForIdle()
        val handle = onNodeWithContentDescription("Connect Child3 to", substring = true).fetchSemanticsNode().boundsInRoot.center
        onRoot().performMouseInput {
            moveTo(handle)
            press()
            for (i in 1..10) moveTo(handle + (map.center - handle) * (i / 10f))
        }
        waitForIdle()
        assertFalse(isThere(hide), "away, so the card is in sight")
        onRoot().performMouseInput { release() }
        waitForIdle()
        assertEquals(listOf<Pair<String, CanvasTarget?>>("child3" to CanvasTarget.Person("child2")), drops)
        assertTrue(isThere(hide))
    }

    /** The panel as drawn: the map, if shown, and its button. */
    private fun ComposeUiTest.panel(viewport: TreeViewport): Rect {
        val label = if (isThere(hide)) hide else show
        val button = onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot
        return viewport.panel!!.also { assertTrue(it.contains(button.center), "$it holds $button") }
    }

    private fun cardAt(center: Offset, zoom: Float) =
        Rect(center - Offset(config.cardWidth, config.cardHeight) * (zoom / 2), Size(config.cardWidth, config.cardHeight) * zoom)

    /** Some of [card] is on the canvas and not behind the panel. */
    private fun showsBeside(card: Rect, panel: Rect?): Boolean {
        val seen = card.intersect(Rect(0f, 0f, size.width.value, size.height.value))
        if (seen.width <= 0f || seen.height <= 0f) return false
        return panel == null || seen.left < panel.left || seen.top < panel.top || seen.right > panel.right || seen.bottom > panel.bottom
    }

    // PR #106 review.
    @Test
    fun theLastCardInViewIsNeverAllBehindTheMap() {
        val row = TreeLayoutEngine.layout(GraphSlice((1..12).map { "row$it" }, emptyList()), config)
        for (map in listOf(true, false)) for (canvas in listOf(DpSize(900.dp, 600.dp), DpSize(460.dp, 220.dp))) runComposeUiTest {
            shown = map
            size = canvas
            val viewport = TreeViewport().apply { zoom = 0.5f }
            canvas(viewport, row)
            panel(viewport)
            var moved = 0
            // The rightmost card to every place over the corner, as a pan leaves it.
            for (x in listOf(-40f, 0f, 30f, 70f, 100f, 140f)) for (y in 10..canvas.height.value.toInt() step 24) {
                val from = card("row12")
                val to = Offset(x, y.toFloat())
                runOnIdle { viewport.moveTo(viewport.offset + from - to) }
                waitForIdle()
                val panel = viewport.panel
                // Up to the other corner, or away where that would hide the card too.
                if (panel == null || panel.top < 20f) moved++
                val cards = row.people.map { cardAt(card(it.personId), viewport.zoom) }
                assertTrue(cards.any { showsBeside(it, panel) }, "map $map, $canvas, at $to: ${cards.last()} behind $panel")
            }
            assertTrue(moved > 0, "map $map, $canvas: the panel gave way")
            // Back in the middle, it is in its corner again.
            runOnIdle { viewport.moveTo(viewport.offset + card("row6") - middle) }
            waitForIdle()
            assertEquals(size.height.value - 16f, panel(viewport).bottom, 1f)
        }
    }

    @Test
    fun aRelativeBehindTheMapIsBroughtIntoViewAndAVisibleOneStays() = runComposeUiTest {
        val viewport = TreeViewport().apply { zoom = 0.8f }
        canvas(viewport)
        val behind = viewport.panel!!.center
        runOnIdle { viewport.moveTo(viewport.offset + card("child4") - behind) }
        waitForIdle()
        assertNear(behind, card("child4"), "behind the map")
        val beside = card("child6")
        assertTrue(beside.x in 0f..900f && beside.y in 0f..600f)
        move = CanvasMove(1, "child6", CanvasMove.Kind.REVEAL)
        waitForIdle()
        assertNear(beside, card("child6"), "in sight, it stays")
        move = CanvasMove(2, "child4", CanvasMove.Kind.REVEAL)
        waitForIdle()
        assertNear(Offset(middle.x, behind.y), card("child4"), "brought out")
        assertFalse(viewport.panel!!.contains(card("child4")))
    }

    @Test
    fun aRelativeAboveAShortCanvasDoesNotEndBehindTheMap() = runComposeUiTest {
        size = DpSize(600.dp, 220.dp)
        val viewport = TreeViewport()
        canvas(viewport)
        // In the map's columns, but out of sight over the canvas.
        runOnIdle { viewport.moveTo(viewport.offset + card("child4") - Offset(100f, -60f)) }
        waitForIdle()
        move = CanvasMove(1, "child4", CanvasMove.Kind.REVEAL)
        waitForIdle()
        assertNear(middle, card("child4"), "clear of it")
    }

    @Test
    fun aFamilyBehindTheMapIsBroughtIntoView() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport)
        val dot = wide.families.first { it.unionId == "V" }
        val child = wide.people.first { it.personId == "child1" }
        fun dotAt() = card("child1") + Offset(dot.junctionX - child.x - config.cardWidth / 2, dot.junctionY - child.y - config.cardHeight / 2)
        val behind = viewport.panel!!.center
        runOnIdle { viewport.moveTo(viewport.offset + dotAt() - behind) }
        waitForIdle()
        assertNear(behind, dotAt(), "behind the map")
        family = CanvasTarget.Family("V")
        waitForIdle()
        assertNear(Offset(middle.x, behind.y), dotAt(), "brought out")
    }

    @Test
    fun aDragGoesOnWhileTheWholeTreeIsInView() = runComposeUiTest {
        val row = TreeLayoutEngine.layout(GraphSlice(listOf("row1", "row2", "row3"), emptyList()), config)
        val viewport = TreeViewport()
        canvas(viewport, row)
        // The right edge of the tree is just out of view.
        runOnIdle { viewport.moveTo(viewport.offset + card("row3") - Offset(850f, 300f)) }
        waitForIdle()
        val start = card("row3")
        val scale = TreeVisibility(row, config).bounds!!.let { bounds -> map(row).let { MiniMapScale(bounds, it.width, it.height, 6f, 0.25f) } }
        val from = map(row).center
        val seen = mutableListOf<Boolean>()
        onRoot().performMouseInput {
            moveTo(from)
            press()
        }
        for (i in 1..20) {
            onRoot().performMouseInput { moveTo(from + Offset(5f * i, 0f)) }
            // A frame is drawn with the canvas there.
            waitForIdle()
            assertTrue(isThere(hide), "still there at step $i")
            seen += row.people.all { p -> cardAt(card(p.personId), 1f).let { it.left >= 0f && it.right <= 900f } }
        }
        assertTrue(seen.any { it } && !seen.last(), "through the whole tree in view and past it: $seen")
        val moved = scale.toTree(100f, 0f).first - scale.toTree(0f, 0f).first
        assertNear(start - Offset(moved, 0f), card("row3"), "all the way", by = 2f)
        onRoot().performMouseInput {
            moveTo(from + Offset(50f, 0f))
        }
        waitForIdle()
        assertTrue(isThere(hide))
        onRoot().performMouseInput { release() }
        waitForIdle()
        assertFalse(isThere(hide), "released with everyone in view, it goes")
    }

    @Test
    fun aPressHoldsTheMapWhereItIsAfterItMovedOrWasResized() = runComposeUiTest {
        val row = TreeLayoutEngine.layout(GraphSlice((1..12).map { "row$it" }, emptyList()), config)
        val viewport = TreeViewport().apply { zoom = 0.8f }
        canvas(viewport, row)
        val scale = { TreeVisibility(row, config).bounds!!.let { bounds -> map(row).let { MiniMapScale(bounds, it.width, it.height, 6f, 0.25f) } } }
        fun pressAndRelease(message: String) {
            val before = panel(viewport)
            val at = map(row).center
            val target = scale().let { s -> map(row).let { s.toTree(at.x - it.left, at.y - it.top) } }
            onRoot().performMouseInput {
                moveTo(at)
                press()
            }
            // A frame is drawn with the map held.
            waitForIdle()
            assertEquals(before, panel(viewport), "$message: held in place")
            onRoot().performMouseInput { release() }
            waitForIdle()
            val first = row.people.first { it.personId == "row6" }
            val offset = Offset(first.x + config.cardWidth / 2 - target.first, first.y + config.cardHeight / 2 - target.second) * viewport.zoom
            assertNear(Offset(size.width.value, size.height.value) / 2f + offset, card("row6"), "$message: centered there")
        }
        pressAndRelease("at the bottom")
        val bottom = panel(viewport)
        // Only the last card is left in view, over the corner.
        runOnIdle { viewport.moveTo(viewport.offset + card("row12") - bottom.center) }
        waitForIdle()
        assertTrue(panel(viewport).top < 20f, "moved to the top")
        pressAndRelease("at the top")
        assertEquals(bottom, panel(viewport), "and back once released")
        pressAndRelease("at the bottom again")
        size = DpSize(500.dp, 420.dp)
        waitForIdle()
        assertTrue(panel(viewport).width < bottom.width, "smaller")
        pressAndRelease("resized")
    }

    @Test
    fun screenReadersMeetOnlyItsButton() = runComposeUiTest {
        canvas(TreeViewport())
        fun count(node: SemanticsNode): Int =
            if (SemanticsProperties.HideFromAccessibility in node.config) node.children.size.also { assertEquals(0, it) } else 1 + node.children.sumOf(::count)
        val with = count(onRoot().fetchSemanticsNode())
        onNodeWithContentDescription(hide).performClick()
        waitForIdle()
        assertEquals(with, count(onRoot().fetchSemanticsNode()))
    }

    private fun ComposeUiTest.app(width: Int): AppHarness {
        val harness = AppHarness(TreeGraphDto(TREE_ID, ids.map { person(it, given = name(it)) }, unions))
        setContent { Box(Modifier.size(width.dp, 760.dp)) { FamilyTreeApp(harness.controller) } }
        waitForIdle()
        return harness
    }

    @Test
    fun inTheAppTheChoiceIsRememberedAndAPhoneHasNone() {
        runComposeUiTest {
            val harness = app(1000)
            onNodeWithContentDescription(hide).performClick()
            waitForIdle()
            assertTrue(isThere(show))
            assertEquals(FamilyTreeController.MINI_MAP_OFF, harness.bridge.storage[FamilyTreeController.MINI_MAP_KEY])
        }
        runComposeUiTest {
            app(420)
            assertTrue(isThere("Zoom in"))
            assertFalse(isThere(hide) || isThere(show))
        }
    }
}
