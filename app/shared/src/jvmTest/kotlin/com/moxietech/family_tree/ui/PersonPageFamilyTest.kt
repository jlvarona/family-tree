package com.moxietech.family_tree.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.Loadable
import com.moxietech.family_tree.state.Notice
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-120 (PR #44 review): on the person page, a write's result stays visible while the family
 * details are open, and a family with no relatives to link (one parent, no children) is still
 * listed for its details.
 */
@OptIn(ExperimentalTestApi::class)
class PersonPageFamilyTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val ana = person("ana", "Ana")
    private val alone = TreeGraphDto("tree-1", listOf(ana), listOf(union("U", "ana", null)))
    private val viewer = Viewer(TreeDto("tree-1", "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
    private val label: (PersonDto) -> String = { it.givenNames }
    private val actions = FamilyDetailsActions(close = {}, edit = {}, askRemoval = {}, confirm = {}, cancel = {})

    @Test
    fun aQueuedRemovalIsAnnouncedOverTheFamilyDetails() = runComposeUiTest {
        var dismissed = 0
        setContent {
            FamilyDetailsOverPage(CanvasTarget.Family("U"), alone, null, label, true, Notice.RemovalQueued, { dismissed++ }, actions)
        }
        onNodeWithText("Submitted for approval. Nothing changes on the tree until the branch owner approves it.").assertExists()
        onNodeWithText("Remove partnership").assertExists()
        onNodeWithText("Dismiss").performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun aNoticeIsAlsoSpokenWhereLiveRegionsArentCarried() = runComposeUiTest {
        // FT-116: the web's DOM mirror doesn't carry live regions, so the text goes to the announcer too.
        val said = mutableListOf<String>()
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalAnnouncer provides { said += it }) {
                FamilyDetailsOverPage(CanvasTarget.Family("U"), alone, null, label, true, Notice.RemovalQueued, {}, actions)
            }
        }
        waitForIdle()
        assertEquals(listOf("Submitted for approval. Nothing changes on the tree until the branch owner approves it."), said)
    }

    @Test
    fun aRemovedChildIsAnnouncedWhileItsFamilyStaysOpen() = runComposeUiTest {
        setContent {
            FamilyDetailsOverPage(CanvasTarget.Family("U"), alone, null, label, true, Notice.RelationshipRemoved, {}, actions)
        }
        onNodeWithText("Removed. Everyone involved stays in the tree.").assertExists()
    }

    @Test
    fun aOneParentFamilyWithoutChildrenIsStillListed() = runComposeUiTest {
        val opened = mutableListOf<CanvasTarget>()
        setContent {
            FamilySection(Loadable.Ready(alone), ana, viewer, onOpen = {}, onRetry = {}, onRelationship = null, onFamily = { opened += it })
        }
        onAllNodesWithText("No family links recorded yet.").assertCountEquals(0)
        onNodeWithText("Details").performClick()
        assertEquals(listOf<CanvasTarget>(CanvasTarget.Family("U")), opened)
    }

    @Test
    fun aPersonWithNoFamiliesSaysSo() = runComposeUiTest {
        setContent {
            FamilySection(Loadable.Ready(TreeGraphDto("tree-1", listOf(ana), emptyList())), ana, viewer, {}, {}, null, {})
        }
        onNodeWithText("No family links recorded yet.").assertExists()
        onAllNodesWithText("Details").assertCountEquals(0)
    }
}
