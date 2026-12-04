package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-129, through the real tree screen on a wider layout: hiding the panel with a changed draft
 * shows *Resume editing* over the tree, and resuming brings the same draft back.
 */
@OptIn(ExperimentalTestApi::class)
class WideSidePanelTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val tree = TreeGraphDto(TREE_ID, listOf(person("ana", "Ana"), person("luis", "Luis"), person("sofia", "Sofia")), listOf(union("AL", "ana", "luis", "sofia")))
    private val title = "Add a partner for Ana"

    @Test
    fun aHiddenDraftIsResumedUnchanged() = runComposeUiTest {
        val harness = AppHarness(tree)
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
        harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
        harness.controller.editRelationship(EditorAction.SetType(UnionType.MARRIED))
        waitForIdle()
        val draft = harness.controller.state.value.editor
        onNodeWithText(title).assertExists()

        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        onNodeWithText(title).assertDoesNotExist()
        onNodeWithContentDescription("Show panel").assertExists()
        onNodeWithText("Your relationship draft is hidden. Nothing was saved or discarded.").assertExists()

        onNodeWithText("Resume editing").performClick()
        waitForIdle()
        onNodeWithText(title).assertExists()
        assertEquals(draft, harness.controller.state.value.editor)
    }

    @Test
    fun theSelectedPersonPanelHidesAndComesBackWithTheSelection() = runComposeUiTest {
        val harness = AppHarness(tree)
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
        harness.controller.selectPerson("sofia")
        waitForIdle()
        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        onNodeWithText("Resume editing").assertDoesNotExist()
        onNodeWithContentDescription("Show panel").performClick()
        waitForIdle()
        assertEquals("sofia", harness.controller.state.value.treeScreen?.selectedPersonId)
        onNodeWithText("Hide panel", substring = true).assertExists()
    }
}
