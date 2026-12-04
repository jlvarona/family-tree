package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.union
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * FT-130: the relationship editor's heading and Save/Cancel stay in place while its questions
 * scroll, at small laptop heights and at 200% zoom, in English and Spanish; a refused Save
 * brings the first missing question into view; the last question is never under the actions.
 */
@OptIn(ExperimentalTestApi::class)
class EditorFrameTest {

    private val tree = TreeGraphDto(
        TREE_ID,
        listOf(person("ana", "Ana"), person("luis", "Luis"), person("sofia", "Sofia"), person("pablo", "Pablo")),
        listOf(union("AL", "ana", "luis", "sofia"), union("AP", "ana", "pablo")),
    )

    private fun ComposeUiTest.screen(harness: AppHarness, width: Dp, height: Dp) =
        setContent { Box(Modifier.size(width, height)) { FamilyTreeApp(harness.controller) } }

    /** Bounds of a node that is placed and on screen (an unplaced node's bounds are NaN, which compare as true). */
    private fun SemanticsNodeInteraction.bounds(): DpRect = assertIsDisplayed().getUnclippedBoundsInRoot()

    private fun inLocale(tag: String, block: () -> Unit) {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
        try {
            block()
        } finally {
            Locale.setDefault(before)
        }
    }

    /** The add-child form with its other parent and family questions: the longest new-relationship form. */
    private fun AppHarness.longestChildForm() {
        controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.CHILD))
    }

    @Test
    fun atASmallLaptopHeightTheActionsStayOnScreenAndSaveRevealsTheFirstMissingQuestion() = inLocale("en") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            screen(harness, 1024.dp, 600.dp)
            harness.longestChildForm()
            waitForIdle()
            val heading = onNodeWithText("Add a child for Ana").bounds()
            val save = onNodeWithText("Save").bounds()
            assertTrue(save.bottom <= 600.dp, "Save is on screen: $save")
            assertTrue(onNodeWithText("Cancel").bounds().bottom <= 600.dp)
            assertTrue(heading.top >= 0.dp && heading.bottom < save.top)

            onNodeWithText("Save").performClick()
            waitForIdle()
            val required = onAllNodesWithText("Required", substring = true).onFirst().bounds()
            assertTrue(required.top >= heading.bottom && required.bottom <= save.top, "the first missing question is in view: $required")
            assertTrue(onNodeWithText("Save").bounds() == save, "the actions didn't move")
        }
    }

    @Test
    fun theLastQuestionScrollsClearOfTheActions() = inLocale("en") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            screen(harness, 1280.dp, 720.dp)
            harness.controller.openRelationshipEditor(EditorStart.EditPartnership("AL"))
            harness.controller.editRelationship(EditorAction.SetEnded(true))
            waitForIdle()
            onNodeWithText("Divorce").performScrollTo()
            waitForIdle()
            val last = onNodeWithText("Divorce").bounds()
            val save = onNodeWithText("Save").bounds()
            assertTrue(last.bottom <= save.top, "the last choice ($last) isn't under the actions ($save)")
        }
    }

    @Test
    fun atTwoHundredPercentZoomInSpanishTheActionsStayReachable() = inLocale("es") {
        runComposeUiTest {
            // 1280×720 at 200%: a 640×360 dp window, still the wider layout with its side panel.
            val harness = AppHarness(tree)
            screen(harness, 640.dp, 360.dp)
            harness.longestChildForm()
            waitForIdle()
            val save = onNodeWithText("Guardar").bounds()
            assertTrue(save.bottom <= 360.dp, "Guardar is on screen: $save")
            assertTrue(onNodeWithText("Cancelar").bounds().bottom <= 360.dp)
            onNodeWithText("Guardar").performClick()
            waitForIdle()
            val required = onAllNodesWithText("Obligatorio", substring = true).onFirst().bounds()
            assertTrue(required.bottom <= save.top && required.top >= 0.dp, "the first missing question is in view: $required")
        }
    }
    // --- PR #50 review: reveals that hold at the 200% size, from any scroll position --------

    @Test
    fun saveRevealsTheFirstMissingQuestionAfterScrollingBelowIt() = inLocale("en") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            screen(harness, 640.dp, 360.dp)
            harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
            waitForIdle()
            onNodeWithText("Save").performClick()
            waitForIdle()
            onAllNodesWithText("Required", substring = true).onFirst().assertIsDisplayed()

            // Lower in the form, then Save again: the first missing question comes back into view.
            onNodeWithText("Not ended, or not known").performScrollTo()
            waitForIdle()
            onNodeWithText("Save").performClick()
            waitForIdle()
            onAllNodesWithText("Required", substring = true).onFirst().assertIsDisplayed()
        }
    }

    @Test
    fun savePersonWithoutANameRevealsTheNameFieldEveryTime() = inLocale("en") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            screen(harness, 640.dp, 360.dp)
            harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
            harness.controller.editRelationship(EditorAction.OpenNewPerson(com.moxietech.family_tree.state.PersonSlot.SECOND))
            waitForIdle()
            onNodeWithText("This person is living").performScrollTo()
            waitForIdle()
            onNodeWithText("Save person").performClick()
            waitForIdle()
            onNodeWithText("Given names").assertIsDisplayed()

            onNodeWithText("This person is living").performScrollTo()
            waitForIdle()
            onNodeWithText("Save person").performClick() // the same error again: still revealed
            waitForIdle()
            onNodeWithText("Given names").assertIsDisplayed()
        }
    }
}
