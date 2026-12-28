package com.moxietech.family_tree.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.navigation.Route
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.back_to_tree
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-134: a page that couldn't load shows the standard localized message with Try again and a
 * way back, announced, and never the failure's own text.
 */
@OptIn(ExperimentalTestApi::class)
class FailureRecoveryTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    @Test
    fun aFailedPageOffersTryAgainAndAWayBack() = runComposeUiTest {
        var retried = 0
        var back = 0
        val said = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalAnnouncer provides { said += it }) {
                FailurePane(ApiFailure.UNAVAILABLE, onRetry = { retried++ }, backLabel = Res.string.back_to_tree, onBack = { back++ })
            }
        }
        val message = "The server can’t be reached. Check your connection and try again."
        onNodeWithText(message).assertExists()
        onNodeWithText("Try again").performClick()
        onNodeWithText("Back to tree").performClick()
        assertEquals(1, retried)
        assertEquals(1, back)
        assertEquals(listOf(message), said)
        // Nothing of an engine's error ever reaches the page.
        listOf("Fail to fetch", "Exception", "at io.ktor", "http://", "https://").forEach {
            onAllNodesWithText(it, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun aRefusedTreeOffersTryAgainAndTheWayBackAlsoOnAPersonPage() {
        // FT-149: whichever read is refused, on the tree and on a page inside it.
        for (failure in listOf(ApiFailure.FORBIDDEN, ApiFailure.NOT_FOUND)) for (read in listOf("tree", "graph", "person page")) runComposeUiTest {
            val harness = AppHarness(TreeGraphDto(TREE_ID, emptyList(), emptyList()), mapOf((if (read == "graph") read else "tree") to failure))
            if (read == "person page") harness.controller.navigate(Route.Person(TREE_ID, "ana"))
            setContent { FamilyTreeApp(harness.controller) }
            waitForIdle()
            val refusal = if (failure == ApiFailure.FORBIDDEN) "You don’t have permission to do this." else "This page doesn’t exist or you don’t have access to it."
            onNodeWithText(refusal).assertIsDisplayed()
            onNodeWithText("Try again").assertIsDisplayed()
            onNodeWithText("Back to your trees").performClick()
            assertEquals(Route.Trees, harness.controller.state.value.route, "$failure $read")
        }
    }

    @Test
    fun aMissingRecordOffersOnlyTheWayBack() = runComposeUiTest {
        setContent { FailurePane(ApiFailure.NOT_FOUND, onRetry = {}, backLabel = Res.string.back_to_tree, onBack = {}) }
        onAllNodesWithText("Try again").assertCountEquals(0)
        onNodeWithText("Back to tree").assertExists()
    }
}
