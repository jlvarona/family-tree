package com.moxietech.family_tree.ui

import com.moxietech.family_tree.childOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.FamilyDetails
import com.moxietech.family_tree.state.RemovalState
import com.moxietech.family_tree.state.RemovalTarget
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-120: the rendered family details. Editors get the explicit actions, viewers the same facts
 * read-only; a confirmation names the connection and says nobody is deleted; a partnership with
 * children is refused with their names; nothing touching a hidden person is offered.
 */
@OptIn(ExperimentalTestApi::class)
class FamilyDetailsPaneTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val graph = TreeGraphDto(
        "tree-1",
        listOf(person("ana", "Ana"), person("luis", "Luis"), person("sofia", "Sofía"), placeholder("hidden")),
        listOf(
            union("AL", "ana", "luis").copy(
                children = listOf(childOf("sofia", "ADOPTED", "ana", "luis"), childOf("hidden", "BIRTH", "ana", "luis")),
                startDate = null,
            ),
        ),
    )
    private val label: (PersonDto) -> String = { if (it.redacted) "Private" else it.givenNames }
    private val edits = mutableListOf<EditorStart>()
    private val removals = mutableListOf<RemovalTarget>()
    private var confirmed = 0
    private val actions = FamilyDetailsActions(
        close = {},
        edit = { edits += it },
        askRemoval = { removals += it },
        confirm = { confirmed++ },
        cancel = {},
    )

    private fun androidx.compose.ui.test.ComposeUiTest.pane(canEdit: Boolean, removal: RemovalState? = null, target: CanvasTarget = CanvasTarget.Family("AL")) =
        setContent { FamilyDetailsPane(target, graph, removal, label, canEdit, actions) }

    @Test
    fun editorsGetEveryActionAndNothingForAHiddenChild() = runComposeUiTest {
        pane(canEdit = true)
        onNodeWithText("Family of Ana and Luis").assertExists()
        onNodeWithText("Sofía · Adopted").assertExists()
        onNodeWithText("Private · Biological").assertExists()
        // One Change and one Remove from family: Sofía's; none for the hidden child.
        onAllNodesWithText("Change").assertCountEquals(1)
        onAllNodesWithText("Remove from family").assertCountEquals(1)

        onNodeWithContentDescription("Change how Sofía belongs to this family").performClick()
        onNodeWithContentDescription("Remove Sofía from this family").performClick()
        onNodeWithText("Edit partnership").performClick()
        onNodeWithText("Add a child").performClick()
        onNodeWithText("Remove partnership").performClick()
        assertEquals(
            listOf(EditorStart.EditChildLink("AL", "sofia"), EditorStart.EditPartnership("AL"), EditorStart.AddChildTo("AL")),
            edits,
        )
        assertEquals(listOf(RemovalTarget.Child("AL", "sofia"), RemovalTarget.Family("AL")), removals)
    }

    @Test
    fun viewersSeeTheSameFactsReadOnly() = runComposeUiTest {
        pane(canEdit = false, target = CanvasTarget.ChildLink("AL", "sofia"))
        onNodeWithText("Sofía · Adopted · selected").assertExists()
        onNodeWithText("You can view this family but not change it.").assertExists()
        onAllNodesWithText("Change").assertCountEquals(0)
        onAllNodesWithText("Remove partnership").assertCountEquals(0)
    }

    @Test
    fun aConfirmationNamesTheChildAndSaysTheyStay() = runComposeUiTest {
        val removal = FamilyDetails.startRemoval(1, "tree-1", graph, RemovalTarget.Child("AL", "sofia"))
        pane(canEdit = true, removal = removal)
        onNodeWithText("Remove Sofía from Ana and Luis’s family? Sofía stays in the tree; only this link is removed.").assertExists()
        onNodeWithText("Remove").performClick()
        assertEquals(1, confirmed)
    }

    @Test
    fun aPartnershipWithChildrenIsRefusedWithTheirNames() = runComposeUiTest {
        val removal = FamilyDetails.startRemoval(1, "tree-1", graph, RemovalTarget.Family("AL"))
        pane(canEdit = true, removal = removal)
        onNodeWithText("This family still has children: Sofía, Private. Remove them from the family first, or keep it.").assertExists()
        onAllNodesWithText("Remove").assertCountEquals(0)
        onNodeWithText("Keep it").assertExists()
    }
}
