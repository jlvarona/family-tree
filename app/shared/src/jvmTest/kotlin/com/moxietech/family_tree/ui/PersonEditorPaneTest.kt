package com.moxietech.family_tree.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.event
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.person
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * FT-132: Edit person rendered: several recorded births are listed for the user to choose from
 * (no date is edited until one is chosen), a living/deceased change says what it does to privacy,
 * and marking a deceased person living asks for the recorded death to be removed explicitly.
 */
@OptIn(ExperimentalTestApi::class)
class PersonEditorPaneTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    /** Brings a node into view when it is inside the form's scrolling body (the heading and actions don't scroll). */
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.scrolled() = apply {
        try {
            performScrollTo()
        } catch (_: AssertionError) {
        }
    }

    private val rosa = person("rosa", "Rosa", living = false)

    private fun harness(vararg events: com.moxietech.family_tree.api.EventDto) =
        AppHarness(TreeGraphDto(TREE_ID, listOf(rosa), emptyList()), mapOf("person" to rosa, "events" to events.toList())).also {
            it.controller.navigate(Route.Person(TREE_ID, "rosa"))
            it.controller.openPersonEditor()
            assertNotNull(it.controller.state.value.personEditor)
        }

    @Test
    fun severalRecordedBirthsAreListedAndNothingIsChosenForTheUser() = runComposeUiTest {
        val harness = harness(event("b1", "rosa", "BIRTH", "1890"), event("b2", "rosa", "BIRTH", "1892"))
        setContent {
            val state = harness.controller.state.collectAsState().value.personEditor ?: return@setContent
            PersonEditorPane(state, "Rosa", harness.controller)
        }
        onNodeWithText("2 dates are recorded. Choose the one to edit; the others stay as they are.").assertExists()
        onNodeWithText("1892").scrolled().performClick()
        waitForIdle()
        assertEquals("b2", harness.controller.state.value.personEditor?.birth?.chosen)
        onNode(hasSetTextAction() and androidx.compose.ui.test.hasText("1892", substring = true)).assertExists()
    }

    @Test
    fun markingADeceasedPersonLivingExplainsPrivacyAndAsksToRemoveTheDeath() = runComposeUiTest {
        val harness = harness(event("d1", "rosa", "DEATH", "1960"))
        setContent {
            val state = harness.controller.state.collectAsState().value.personEditor ?: return@setContent
            PersonEditorPane(state, "Rosa", harness.controller)
        }
        onNodeWithText("This person is living").scrolled().performClick()
        waitForIdle()
        onNodeWithText("Marked living, this person’s details are shown only to members whose access covers them.").assertExists()
        onNodeWithText("Save").scrolled().performClick()
        waitForIdle()
        onNodeWithText("A death is recorded for this person. Remove it to mark them living, or keep them deceased.").assertExists()
        onNodeWithText("Remove the recorded death (1960)").scrolled().performClick()
        waitForIdle()
        assertEquals(true, harness.controller.state.value.personEditor?.death?.remove)
    }
}
