package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.childWith
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.tree.TreeSlicer
import com.moxietech.family_tree.union
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-157: *Bloodline* as the app shows it: its lines, picker, notice and empty message. */
@OptIn(ExperimentalTestApi::class)
class BloodlineRenderTest {

    private val before = Locale.getDefault()

    init {
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun restore() = Locale.setDefault(before)

    // Cousins Ana and Beto are partners; Cata is Ana's by blood and Beto's stepchild. Zoe is
    // nobody's; Yago's only link, to Beto, says nothing; Teo's stepfather Saul is no relative.
    private val graph = TreeGraphDto(
        TREE_ID,
        listOf("gran", "pilar", "quim", "ana", "beto", "cata", "yago", "zoe", "rita", "saul", "teo").map { id -> person(id, given = id.replaceFirstChar(Char::uppercase)) },
        listOf(
            union("G", "gran", null, "pilar", "quim"),
            union("P", "pilar", null, "ana"),
            union("Q", "quim", null, "beto"),
            union("AB", "ana", "beto").copy(
                children = listOf(childWith("cata", "ana" to "BIRTH", "beto" to "STEP")),
            ),
            union("RS", "rita", "saul").copy(children = listOf(childWith("teo", "rita" to "BIRTH", "saul" to "STEP"))),
            union("B", "beto", null).copy(children = listOf(childWith("yago"))),
        ),
    )

    private fun card(name: String) = hasText(name) and hasText("Deceased")

    private fun ComposeUiTest.app(root: String?, width: Int = 1280): AppHarness {
        val harness = AppHarness(graph)
        harness.controller.navigate(Route.Tree(TREE_ID, TreeViewKind.BLOODLINE, root))
        setContent { Box(Modifier.size(width.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
        waitForIdle()
        return harness
    }

    @Test
    fun aStepchildOfACoupleOfCousinsHangsByASolidLineFromTheBiologicalParentAlone() = runDesktopComposeUiTest(1100, 700) {
        val slice = TreeSlicer.bloodline(graph, "gran")
        val config = LayoutConfig()
        val layout = TreeLayoutEngine.layout(slice, config)
        val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
        val viewport = TreeViewport()
        setContent {
            Box(Modifier.size(1100.dp, 700.dp)) {
                TreeCanvas(layout, graph.people.associateBy { it.id }, viewer, selectedId = null, rootId = "gran", onSelect = {}, config = config, viewport = viewport, labels = FamilyLabels(graph.unions.associateBy { it.id }))
            }
        }
        waitForIdle()
        val image = onRoot().captureToImage().toPixelMap()
        val left = viewport.room.x - viewport.horizontal.value
        val top = viewport.room.y - viewport.vertical.value
        /** How much of the way between two points (layout units) is drawn in the connector's colour. */
        fun drawn(x1: Float, y1: Float, x2: Float, y2: Float): Float {
            val hits = (0..200).count { i ->
                val x = (left + x1 + (x2 - x1) * i / 200).roundToInt()
                val y = (top + y1 + (y2 - y1) * i / 200).roundToInt()
                (-2..2).any { d -> listOf(image[(x + d).coerceIn(0, image.width - 1), y], image[x, (y + d).coerceIn(0, image.height - 1)]).any { it.near(Palette.connector) } }
            }
            return hits / 201f
        }
        val people = layout.people.associateBy { it.personId }
        val couple = layout.families.single { it.unionId == "AB" }
        val line = couple.children.single().line
        fun bottom(id: String) = people.getValue(id).let { it.x + config.cardWidth / 2 to it.y + config.cardHeight }
        val (ax, ay) = bottom("ana")
        val (bx, by) = bottom("beto")
        val p = couple.partnerLine!!

        assertTrue(drawn(line.x1, line.y1 + 3, line.x2, line.y2 - 3) > 0.98f, "Cata's line is solid")
        assertTrue(drawn(ax, ay + 3, ax, line.y1) > 0.98f, "from Ana's card")
        assertTrue(drawn(bx, by + 3, bx, by + 20) < 0.1f, "nothing from Beto's")
        assertTrue(drawn((p.x1 + p.x2) / 2, p.y1 + 8, (p.x1 + p.x2) / 2, by + 20) < 0.1f, "nor from the couple's dot")
        assertTrue(drawn(p.x1 + 2, p.y1, p.x2 - 2, p.y2) > 0.6f, "the couple keeps its line")
        onNodeWithText("Step", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    private fun Color.near(other: Color) = listOf(red - other.red, green - other.green, blue - other.blue).all { abs(it) < 0.12f }

    @Test
    fun familyDetailsStillShowBothRelationships() = runComposeUiTest {
        val harness = app("gran")
        onNode(card("Beto")).assertExists()
        harness.controller.selectFamily(CanvasTarget.Family("AB"))
        waitForIdle()
        onNodeWithText("Ana: Biological, Beto: Step", substring = true).assertExists()
    }

    @Test
    fun aNoticeCountsTheNotSpecifiedLinksAndGoesWithThem() = runComposeUiTest {
        val harness = app("gran")
        onNodeWithText("1 parent and child relationship is Not specified", substring = true).assertExists()
        onNode(card("Yago")).assertDoesNotExist()
        harness.controller.centerOn("ana")
        waitForIdle()
        // Ana's relatives include her uncle's line, so it still counts; Zoe has nobody.
        onNodeWithText("Not specified", substring = true).assertExists()
        harness.controller.centerOn("zoe")
        waitForIdle()
        onNodeWithText("Not specified", substring = true).assertDoesNotExist()
        onNode(card("Zoe")).assertExists()
        onNodeWithText("No blood relatives are recorded for this person yet.").assertExists()
    }

    @Test
    fun bothMessagesLeaveRoomForTheTreeInAShortWindow() {
        // PR #101 review: Yago has the count and the empty message; Zoe only the latter.
        for ((height, name) in listOf(320 to "yago", 360 to "yago", 320 to "zoe")) runDesktopComposeUiTest(600, height) {
            val harness = AppHarness(graph)
            harness.controller.navigate(Route.Tree(TREE_ID, TreeViewKind.BLOODLINE, name))
            setContent { Box(Modifier.size(600.dp, height.dp)) { FamilyTreeApp(harness.controller) } }
            waitForIdle()
            val fit = onNodeWithContentDescription("Fit the whole tree")
            val shownFit = fit.getBoundsInRoot()
            assertTrue(shownFit.height >= 24.dp, "Fit at $height for $name: $shownFit")
            fit.performClick()
            waitForIdle()
            val card = onNode(card(name.replaceFirstChar(Char::uppercase))).getBoundsInRoot()
            // In its own proportions, so whole: nothing of it is cut off.
            assertTrue(card.height >= 20.dp && abs(card.width / card.height - 208f / 72f) < 0.05f, "card at $height for $name: $card")
            // The text that doesn't fit is a scroll away, also with the keyboard.
            val message = onNodeWithText("No blood relatives are recorded for this person yet.")
            message.performScrollTo().assertIsDisplayed()
            if (name == "yago") {
                val count = onNodeWithText("Not specified", substring = true)
                count.performScrollTo()
                val top = count.getBoundsInRoot().top
                val notes = onNode(hasScrollAction() and hasAnyChild(hasText("Not specified", substring = true)))
                notes.requestFocus()
                notes.performKeyInput { pressKey(Key.PageDown) }
                waitForIdle()
                assertTrue(count.fetchSemanticsNode().positionInRoot.y < top.value, "Page Down scrolls the messages at $height")
            }
        }
    }

    @Test
    fun thePanelOpensTheSelectedPersonsBloodline() = runComposeUiTest {
        val harness = app(null)
        onNodeWithText("Bloodline of").assertExists()
        harness.controller.showView(TreeViewKind.FULL)
        harness.controller.selectPerson("teo")
        waitForIdle()
        onNode(hasText("Bloodline of Teo") and hasClickAction()).performClick()
        waitForIdle()
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.BLOODLINE, "teo"), harness.controller.state.value.route)
        onNode(card("Rita")).assertExists()
        // Not by blood: his stepfather is named in the panel but has no card.
        onNode(card("Saul")).assertDoesNotExist()
        onNodeWithText("Saul").assertExists()
    }

    @Test
    fun itSpeaksSpanish() {
        Locale.setDefault(Locale.forLanguageTag("es"))
        runComposeUiTest {
            app("gran")
            onNode(hasText("Familia de sangre") and hasClickAction()).assertExists()
            onNodeWithText("Familia de sangre de").assertExists()
            onNodeWithText("1 relación entre progenitor e hijo está Sin especificar", substring = true).assertExists()
        }
    }
}
