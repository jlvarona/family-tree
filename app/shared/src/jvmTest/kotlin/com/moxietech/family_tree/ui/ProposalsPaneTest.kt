package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.ChangeProposalDto
import com.moxietech.family_tree.api.ProposalFieldDto
import com.moxietech.family_tree.api.TreeCapabilitiesDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test

/**
 * FT-122: a new family with a child, queued as one proposal, is described in the proposals pane
 * as its two parts in plain language: the family (partners, type) and the child with each
 * parent's relationship. Names come from the tree, so a person hidden from the reviewer stays
 * "Private", and no ID is ever shown.
 */
@OptIn(ExperimentalTestApi::class)
class ProposalsPaneTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val hiddenId = "7d3c1a52-hidden-child"
    private val graph = TreeGraphDto(TREE_ID, listOf(person("ana", "Ana"), person("luis", "Luis"), placeholder(hiddenId)), emptyList())

    private fun entry(parent: String, relation: String) =
        JsonObject(mapOf("parentId" to JsonPrimitive(parent), "relation" to JsonPrimitive(relation)))

    private val combined = ChangeProposalDto(
        id = "p1",
        treeId = TREE_ID,
        operation = "CREATE_UNION_WITH_CHILD",
        status = "PENDING",
        reason = "OUTSIDE_BRANCH",
        proposerAccountId = "member",
        createdAt = "2026-12-13T00:00:00Z",
        fields = listOf(
            ProposalFieldDto(
                field = "RECORD",
                proposed = JsonObject(
                    mapOf(
                        "partner1Id" to JsonPrimitive("ana"),
                        "partner2Id" to JsonPrimitive("luis"),
                        "type" to JsonPrimitive("UNKNOWN"),
                        "startDate" to JsonNull,
                        "endDate" to JsonNull,
                        "endReason" to JsonNull,
                        "childId" to JsonPrimitive(hiddenId),
                        "parents" to JsonArray(listOf(entry("ana", "BIRTH"), entry("luis", "STEP"))),
                    ),
                ),
            ),
        ),
        canReview = true,
        version = 1,
    )

    @Test
    fun aCombinedProposalNamesTheFamilyAndTheChildWithoutRevealingAHiddenPerson() = runComposeUiTest {
        val harness = AppHarness(
            graph,
            extra = mapOf(
                "capabilities" to TreeCapabilitiesDto(TREE_ID, isOwner = true, canEdit = true, canWriteTreeWide = true, canReview = true, proposals = true),
                "proposals" to listOf(combined),
            ),
        )
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
        waitForIdle()
        harness.controller.openProposals()
        waitForIdle()

        onNodeWithText("Add a new family with a child").assertExists()
        onNodeWithText("The new family").assertExists()
        onNodeWithText("Ana · Luis · Unknown", substring = true).assertExists()
        onNodeWithText("The child").assertExists()
        onNodeWithText("Private · Ana: Biological, Luis: Step").assertExists()
        // One decision for the whole change: no per-field choice.
        onNodeWithText("Approve").assertExists()
        onAllNodesWithText("hidden-child", substring = true).assertCountEquals(0)
    }
}
