package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.EditorView
import com.moxietech.family_tree.state.PersonSlot
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * FT-117 (§5, §6): on a phone the relationship editor is a bottom sheet over the tree. Swiping
 * it down closes an unchanged draft; a changed one brings the sheet back with the discard
 * question, and keeping it returns to the complete draft.
 */
@OptIn(ExperimentalTestApi::class)
class EditorSheetTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val tree = TreeGraphDto(TREE_ID, listOf(person("ana", "Ana"), person("luis", "Luis"), person("sofia", "Sofia")), listOf(union("AL", "ana", "luis", "sofia")))
    private val title = "Add a partner for Ana"

    private fun androidx.compose.ui.test.ComposeUiTest.phone(harness: AppHarness) = setContent {
        // Narrower than 600 dp: the phone layouts.
        Box(Modifier.size(400.dp, 800.dp)) { FamilyTreeApp(harness.controller) }
    }

    @Test
    fun theEditorOpensAsASheetWithTheTreeStillThere() = runComposeUiTest {
        val harness = AppHarness(tree)
        phone(harness)
        harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
        waitForIdle()
        onNodeWithText(title).assertExists()
        onNodeWithText("Sofia", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun pickingOnTheTreeNamesWhoseRelationshipItIsAndCancelReturnsToTheSheet() = runComposeUiTest {
        val harness = AppHarness(tree)
        phone(harness)
        harness.controller.openRelationshipEditor(EditorStart.Connect("sofia"))
        harness.controller.editRelationship(EditorAction.OpenPickOnTree(PersonSlot.SECOND))
        waitForIdle()
        onNodeWithText("Connecting Sofia: tap a person on the tree to choose them.").assertExists()
        onNodeWithText("Cancel").performClick()
        waitForIdle()
        assertEquals(EditorView.Form, harness.controller.state.value.editor?.view)
        onNodeWithText("Connect Sofia to someone").assertExists()
    }

    @Test
    fun swipingDownAnUnchangedDraftClosesIt() = runComposeUiTest {
        val harness = AppHarness(tree)
        phone(harness)
        harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
        waitForIdle()
        onNodeWithText(title).performTouchInput { swipeDown() }
        waitForIdle()
        assertNull(harness.controller.state.value.editor)
        onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun swipingDownAChangedDraftAsksAndKeepingItKeepsEverything() = runComposeUiTest {
        val harness = AppHarness(tree)
        phone(harness)
        harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
        harness.controller.editRelationship(EditorAction.SetType(UnionType.MARRIED))
        waitForIdle()
        onNodeWithText(title).performTouchInput { swipeDown() }
        waitForIdle()
        assertEquals(EditorView.ConfirmDiscard, harness.controller.state.value.editor?.view)
        onNodeWithText("Discard this relationship? Nothing has been saved.").assertExists()

        onNodeWithText("Keep editing").performClick()
        waitForIdle()
        val draft = assertNotNull(harness.controller.state.value.editor)
        assertEquals(EditorView.Form, draft.view)
        assertEquals(UnionType.MARRIED, draft.partnership.type, "the complete draft is kept")
        onNodeWithText(title).assertExists()
    }
}
