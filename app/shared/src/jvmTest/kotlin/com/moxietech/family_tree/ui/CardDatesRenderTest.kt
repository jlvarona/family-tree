package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.LifeEventDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.CardDates
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-133: dates on rendered tree cards: full where they fit, years otherwise (qualifiers kept),
 * read aloud in words, never on a private placeholder, and turned off with *Show dates*.
 */
@OptIn(ExperimentalTestApi::class)
class CardDatesRenderTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))

    private fun life(person: String, type: String, date: String) = LifeEventDto("$person-$type", person, type, GedcomDateDto(date, null, null))

    private val graph = TreeGraphDto(
        TREE_ID,
        listOf(
            person("ana", given = "Ana"),
            person("luis", given = "Luis Alberto Fernández de la Concepción y Santísima Trinidad"),
            person("hidden", living = true).copy(redacted = true),
        ),
        listOf(union("AL", "ana", "luis", "hidden")),
        listOf(
            life("ana", "BIRTH", "1901-03-12"), life("ana", "DEATH", "1980-06-03"),
            life("luis", "BIRTH", "1890~"),
            // Sent by mistake for a hidden person: never shown.
            life("hidden", "BIRTH", "1990-01-01"),
        ),
    )

    private fun androidx.compose.ui.test.ComposeUiTest.canvas(config: LayoutConfig) {
        val people = graph.people.associateBy { it.id }
        val layout = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), graph.unions), config)
        setContent {
            Box(Modifier.size((layout.width + 40).dp, (layout.height + 40).dp)) {
                TreeCanvas(layout, people, viewer, selectedId = null, rootId = null, onSelect = {}, config = config, cardDates = CardDates.of(graph, viewer))
            }
        }
    }

    @Test
    fun fullDatesWhereTheyFitAndWordsForScreenReaders() = runComposeUiTest {
        canvas(LayoutConfig(cardWidth = 320f))
        onNodeWithText("b. 12 Jun 1901", substring = true).assertDoesNotExist()
        onNodeWithContentDescription("Born 12 Mar 1901. Died 3 Jun 1980").assertExists()
        onNodeWithText("b. 12 Mar 1901  ·  d. 3 Jun 1980", useUnmergedTree = true).assertExists()
        onNodeWithText("b. about 1890", useUnmergedTree = true).assertExists()
        // The long name still has its line; the private placeholder shows no date at all.
        onNodeWithText("Luis Alberto", substring = true, useUnmergedTree = true).assertExists()
        onNodeWithText("1990", substring = true, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithContentDescription("Born 1 Jan 1990", substring = true).assertDoesNotExist()
    }

    @Test
    fun narrowCardsFallBackToYearsKeepingQualifiers() = runComposeUiTest {
        canvas(LayoutConfig(cardWidth = 150f))
        onNodeWithText("b. 1901  ·  d. 1980", useUnmergedTree = true).assertExists()
        onNodeWithText("b. about 1890", useUnmergedTree = true).assertExists()
        // Still read in full.
        onNodeWithContentDescription("Born 12 Mar 1901. Died 3 Jun 1980").assertExists()
    }

    @Test
    fun showDatesHidesThemInPlaceAndIsRemembered() = runComposeUiTest {
        val harness = AppHarness(graph)
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
        harness.controller.showView(com.moxietech.family_tree.navigation.TreeViewKind.FULL)
        waitForIdle()
        // The app writes dates in the platform's format (FT-141), so only the words are checked.
        onNodeWithContentDescription("Died ", substring = true).assertExists()
        val chip = onNodeWithText("Show dates", useUnmergedTree = false)
        chip.assertIsOn()

        chip.performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Show dates").assertIsOff()
        onNodeWithContentDescription("Died ", substring = true).assertDoesNotExist()
        // Each card shows its status line again, in the same place.
        assertEquals(2, onAllNodesWithText("Deceased", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(FamilyTreeController.CARD_DATES_OFF, harness.bridge.storage[FamilyTreeController.CARD_DATES_KEY])
    }
}
