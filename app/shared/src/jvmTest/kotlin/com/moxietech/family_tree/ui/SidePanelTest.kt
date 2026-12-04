package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-129: the tree screen's side panel hides behind a *Show panel* rail and comes back, the
 * focus following the user's own toggle, the change announced, and a hidden draft offered
 * again with *Resume editing*.
 */
@OptIn(ExperimentalTestApi::class)
class SidePanelTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.panel(said: MutableList<String>, startCollapsed: Boolean = false, resume: Boolean = false) =
        setContent {
            var collapsed by remember { mutableStateOf(startCollapsed) }
            val focus = remember { SidePanelFocus() }
            CompositionLocalProvider(LocalAnnouncer provides { said += it }) {
                Column(Modifier.size(1000.dp, 700.dp)) {
                    if (resume && collapsed) ResumeEditingBanner(focus) { collapsed = false }
                    SidePanelLayout(
                        collapsed = collapsed,
                        width = 340.dp,
                        focus = focus,
                        onHide = { collapsed = true },
                        onShow = { collapsed = false },
                        canvas = { Box { Text("Canvas") } },
                    ) { modifier -> Box(modifier) { Text("Panel content") } }
                }
            }
        }

    @Test
    fun hidingMovesTheFocusToShowPanelAndShowingBackToHidePanel() = runComposeUiTest {
        val said = mutableListOf<String>()
        panel(said)
        onNodeWithText("Panel content").assertExists()

        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        onNodeWithText("Panel content").assertDoesNotExist()
        onNodeWithText("Canvas").assertExists()
        onNodeWithContentDescription("Show panel").assertIsFocused()

        onNodeWithContentDescription("Show panel").performClick()
        waitForIdle()
        onNodeWithText("Panel content").assertExists()
        onNodeWithText("Hide panel", substring = true).assertIsFocused()
        assertEquals(listOf("Side panel hidden", "Side panel shown"), said)
    }

    @Test
    fun aChangeTheUserDidntMakeMovesNoFocusAndSaysNothing() = runComposeUiTest {
        val said = mutableListOf<String>()
        var collapsed by mutableStateOf(true)
        setContent {
            CompositionLocalProvider(LocalAnnouncer provides { said += it }) {
                SidePanelLayout(collapsed, 340.dp, remember { SidePanelFocus() }, {}, {}, { Text("Canvas") }) { Text("Panel content") }
            }
        }
        collapsed = false // e.g. an editor opened from the tree, or Back showing the discard question
        waitForIdle()
        onNodeWithText("Panel content").assertExists()
        assertEquals(emptyList(), said)
    }

    @Test
    fun resumeEditingShowsTheHiddenDraft() = runComposeUiTest {
        val said = mutableListOf<String>()
        panel(said, startCollapsed = true, resume = true)
        onNodeWithText("Your relationship draft is hidden. Nothing was saved or discarded.").assertExists()
        onNodeWithText("Resume editing").performClick()
        waitForIdle()
        onNodeWithText("Panel content").assertExists()
        onNodeWithText("Resume editing").assertDoesNotExist()
        onNodeWithText("Hide panel", substring = true).assertIsFocused()
        assertEquals(listOf("Your relationship draft is hidden. Nothing was saved or discarded.", "Side panel shown"), said)
    }
}
