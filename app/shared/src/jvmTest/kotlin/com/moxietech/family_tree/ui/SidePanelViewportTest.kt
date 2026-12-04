package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
        runOnIdle { runBlocking { viewport.horizontal.scrollTo(300) } }
        waitForIdle()
        collapsed = false
        waitForIdle()
        assertEquals(300, viewport.horizontal.value)
    }
}
