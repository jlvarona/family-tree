package com.moxietech.family_tree.ui

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.click
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-116 (PR #45 review): Escape reaches the app even when a mouse click opened a flow and the
 * control clicked went away with it (a connection handle), as a click moves no focus.
 */
@OptIn(ExperimentalTestApi::class)
class EscapeRootTest {

    private fun androidx.compose.ui.test.ComposeUiTest.flow(keepsFocus: Boolean): () -> Int {
        var open by mutableStateOf(false)
        var escapes = 0
        setContent {
            EscapeRoot(keepsFocus = keepsFocus, onEscape = { (open).also { if (it) { open = false; escapes++ } } }) {
                // Like the handle: the button that opens the flow isn't there while it is open.
                if (open) Text("Editor") else Button(onClick = { open = true }) { Text("Open") }
            }
        }
        onNodeWithText("Open").performMouseInput { click() }
        onNodeWithText("Editor").assertExists()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        return { escapes }
    }

    @Test
    fun escapeClosesAFlowOpenedWithAClickOnAControlThatWentAway() = runComposeUiTest {
        val escapes = flow(keepsFocus = true)
        onNodeWithText("Editor").assertDoesNotExist()
        onNodeWithText("Open").assertExists()
        assertEquals(1, escapes())
    }

    @Test
    fun withoutTheFallbackNothingHoldsTheFocusToReceiveIt() = runComposeUiTest {
        // The control: the review's failure, kept on the apps, whose Back doesn't need it.
        val escapes = flow(keepsFocus = false)
        onNodeWithText("Editor").assertExists()
        assertEquals(0, escapes())
    }
}
