package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * FT-129 (PR #48 review): hiding the side panel widens the canvas, which clamps a scroll offset
 * near the right edge; showing the panel again returns to the part of the tree the user was on.
 */
@OptIn(ExperimentalTestApi::class)
class SidePanelViewportTest {

    private val config = LayoutConfig()
    private val children = (1..24).map { "c$it" }
    private val people = (listOf("a", "b") + children).associateWith { person(it) }
    private val unions = listOf(union("U", "a", "b", *children.toTypedArray()))
    private val layout = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), unions), config)
    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))

    @Test
    fun anOffsetNearTheRightEdgeComesBackWhenThePanelIsShownAgain() = runComposeUiTest {
        val viewport = TreeViewport()
        var collapsed by mutableStateOf(false)
        setContent {
            androidx.compose.foundation.layout.Box(Modifier.size(1280.dp, 700.dp)) {
                SidePanelLayout(collapsed, 440.dp, SidePanelFocus(), {}, {}, canvas = {
                    TreeCanvas(layout, people, viewer, selectedId = null, rootId = null, onSelect = {}, config = config, viewport = viewport)
                }) { androidx.compose.foundation.layout.Box(it) }
            }
        }
        waitForIdle()
        val scroll = viewport.horizontal
        assertTrue(scroll.maxValue > 1000, "the layout is wider than the canvas: ${scroll.maxValue}")
        runOnIdle { runBlocking { scroll.scrollTo(scroll.maxValue - 10) } }
        waitForIdle()
        val chosen = scroll.value

        collapsed = true
        waitForIdle()
        assertTrue(scroll.value <= chosen, "a wider canvas can only show up to its own end")

        collapsed = false
        waitForIdle()
        assertEquals(chosen, scroll.value, "the same part of the tree as before hiding")
    }

    @Test
    fun theOffsetSurvivesTheCanvasLeavingWhileThePanelIsHidden() = runComposeUiTest {
        // PR #48 review: Activity, Proposals, a merge or the add-person form replace the canvas
        // for a while; the screen's viewport keeps the offset the user chose meanwhile.
        val viewport = TreeViewport()
        var collapsed by mutableStateOf(false)
        var canvasShown by mutableStateOf(true)
        setContent {
            androidx.compose.foundation.layout.Box(Modifier.size(1280.dp, 700.dp)) {
                SidePanelLayout(collapsed, 440.dp, SidePanelFocus(), {}, {}, canvas = {
                    if (canvasShown) TreeCanvas(layout, people, viewer, selectedId = null, rootId = null, onSelect = {}, config = config, viewport = viewport)
                }) { androidx.compose.foundation.layout.Box(it) }
            }
        }
        waitForIdle()
        val scroll = viewport.horizontal
        runOnIdle { runBlocking { scroll.scrollTo(scroll.maxValue - 10) } }
        waitForIdle()
        val chosen = scroll.value

        collapsed = true
        waitForIdle()
        canvasShown = false // e.g. the activity pane opens
        waitForIdle()
        canvasShown = true // and closes
        waitForIdle()
        collapsed = false
        waitForIdle()
        assertEquals(chosen, scroll.value, "the same part of the tree as before hiding")
    }

    @Test
    fun anotherZoomStartsFromTheOffsetShown() = runComposeUiTest {
        val viewport = TreeViewport()
        var collapsed by mutableStateOf(false)
        setContent {
            androidx.compose.foundation.layout.Box(Modifier.size(1280.dp, 700.dp)) {
                SidePanelLayout(collapsed, 440.dp, SidePanelFocus(), {}, {}, canvas = {
                    TreeCanvas(layout, people, viewer, selectedId = null, rootId = null, onSelect = {}, config = config, viewport = viewport)
                }) { androidx.compose.foundation.layout.Box(it) }
            }
        }
        waitForIdle()
        runOnIdle { runBlocking { viewport.horizontal.scrollTo(viewport.horizontal.maxValue - 10) } }
        waitForIdle()
        collapsed = true
        waitForIdle()
        viewport.zoom = 0.8f
        waitForIdle()
        val shown = viewport.horizontal.value
        collapsed = false
        waitForIdle()
        assertEquals(shown, viewport.horizontal.value, "an offset chosen at another zoom isn't restored")
    }

    @Test
    fun aScrollWhileHiddenIsKeptWhenThePanelComesBack() = runComposeUiTest {
        val viewport = TreeViewport()
        var collapsed by mutableStateOf(true)
        setContent {
            androidx.compose.foundation.layout.Box(Modifier.size(1280.dp, 700.dp)) {
                SidePanelLayout(collapsed, 440.dp, SidePanelFocus(), {}, {}, canvas = {
                    TreeCanvas(layout, people, viewer, selectedId = null, rootId = null, onSelect = {}, config = config, viewport = viewport)
                }) { androidx.compose.foundation.layout.Box(it) }
            }
        }
        waitForIdle()
        val chosen = viewport.room.x + 300
        runOnIdle { runBlocking { viewport.horizontal.scrollTo(chosen) } }
        waitForIdle()
        collapsed = false
        waitForIdle()
        assertEquals(chosen, viewport.horizontal.value)
    }

    /** What the canvas shows of the tree, in the layout's units (which are pixels here, at 100%). */
    private fun TreeViewport.shows(): Boolean {
        val left = horizontal.value - room.x
        val top = vertical.value - room.y
        fun inView(x1: Float, y1: Float, x2: Float, y2: Float) =
            x2 >= left && x1 <= left + horizontal.viewportSize && y2 >= top && y1 <= top + vertical.viewportSize
        return layout.people.any { inView(it.x, it.y, it.x + config.cardWidth, it.y + config.cardHeight) } ||
            layout.segments.any { inView(minOf(it.x1, it.x2), minOf(it.y1, it.y2), maxOf(it.x1, it.x2), maxOf(it.y1, it.y2)) }
    }

    private fun TreeViewport.at() = horizontal.value to vertical.value

    /** The panel hidden, and the tree dragged so that its point [treeX], [treeY] is at [x], [y] in the canvas. */
    private fun ComposeUiTest.panelHidden(viewport: TreeViewport, treeX: Float, treeY: Float, x: Float, y: Float): PanelAndCanvas {
        val shown = PanelAndCanvas()
        setContent {
            androidx.compose.foundation.layout.Box(Modifier.size(1280.dp, 700.dp)) {
                SidePanelLayout(shown.collapsed, 440.dp, SidePanelFocus(), {}, {}, canvas = {
                    if (shown.canvas) TreeCanvas(layout, people, viewer, selectedId = null, rootId = null, onSelect = {}, config = config, viewport = viewport)
                }) { androidx.compose.foundation.layout.Box(it) }
            }
        }
        waitForIdle()
        runOnIdle { viewport.moveTo(Offset(viewport.room.x + treeX - x, viewport.room.y + treeY - y)) }
        waitForIdle()
        return shown
    }

    private class PanelAndCanvas {
        var collapsed by mutableStateOf(true)
        var canvas by mutableStateOf(true)
    }

    @Test
    fun theTreeStaysInViewWhenThePanelTakesTheSpaceItWasIn() = runComposeUiTest {
        // PR #96 review: dragged far right with the panel hidden, the tree was only where the
        // panel then opened, and the canvas went back to that offset with nothing in view.
        val viewport = TreeViewport()
        val first = layout.people.minBy { it.x }
        val panel = panelHidden(viewport, first.x, first.y, x = 756f, y = first.y)
        val chosen = viewport.at()
        assertEquals(viewport.room.x + first.x.toInt() - 756, chosen.first, "the drag went as far as asked")

        repeat(2) {
            panel.collapsed = false
            waitForIdle()
            assertTrue(viewport.horizontal.viewportSize < 756, "the panel covers where the tree was")
            assertTrue(viewport.shows(), "part of the tree is in view beside the panel: ${viewport.at()}")
            panel.canvas = false // e.g. the activity pane opens and closes
            waitForIdle()
            panel.canvas = true
            waitForIdle()
            assertTrue(viewport.shows())
            panel.collapsed = true
            waitForIdle()
            assertEquals(chosen, viewport.at(), "hiding the panel shows what the user chose again")
        }
    }

    @Test
    fun aCorrectionOnTheOtherAxisIsUndoneTooWhenThePanelHides() = runComposeUiTest {
        // Only the parents are in view, at the right, with their children just below the canvas:
        // the nearest part of the tree is then down, although only the width changes.
        val viewport = TreeViewport()
        val parent = layout.people.filter { it.personId in listOf("a", "b") }.minBy { it.x }
        val panel = panelHidden(viewport, parent.x, parent.y, x = 800f, y = 595f)
        val chosen = viewport.at()
        panel.collapsed = false
        waitForIdle()
        assertTrue(viewport.shows(), "part of the tree is in view: ${viewport.at()}")
        assertTrue(viewport.vertical.value != chosen.second, "it moved vertically")
        panel.collapsed = true
        waitForIdle()
        assertEquals(chosen, viewport.at())
    }

    @Test
    fun aMoveOrAZoomBesideThePanelIsTheNewChoice() {
        val first = layout.people.minBy { it.x }
        for (change in listOf<(TreeViewport) -> Unit>(
            { it.moveTo(it.offset + Offset(40f, 0f)) },
            { runBlocking { it.horizontal.scrollTo(it.horizontal.value + 40) } },
            { it.zoom = 1.25f },
        )) runComposeUiTest {
            val viewport = TreeViewport()
            val panel = panelHidden(viewport, first.x, first.y, x = 756f, y = first.y)
            panel.collapsed = false
            waitForIdle()
            runOnIdle { change(viewport) }
            waitForIdle()
            val chosen = viewport.at()
            panel.collapsed = true
            waitForIdle()
            assertEquals(chosen, viewport.at(), "the earlier offset isn't restored")
        }
    }
}
