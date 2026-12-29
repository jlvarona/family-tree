package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.person
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * FT-129, through the real tree screen on a wider layout: hiding the panel with a changed draft
 * shows *Resume editing* over the tree, and resuming brings the same draft back. FT-143:
 * selecting something on the tree shows the hidden panel.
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

    @Test
    fun selectingOnTheTreeShowsTheHiddenPanel() = runComposeUiTest {
        // FT-143: after *Hide panel*, choosing a card with the pointer, or a family with the
        // keyboard or a screen reader, brings the panel back with what was chosen.
        val harness = AppHarness(tree)
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
        harness.controller.selectPerson("ana")
        waitForIdle()
        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        onNodeWithContentDescription("Show panel").assertExists()

        onAllNodesWithText("Sofia")[0].performClick()
        waitForIdle()
        assertEquals("sofia", harness.controller.state.value.treeScreen?.selectedPersonId)
        onNodeWithText("Hide panel", substring = true).assertExists()
        onNodeWithContentDescription("Show panel").assertDoesNotExist()

        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        onAllNodesWithContentDescription("Family of Ana and Luis", substring = true)[0]
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(CanvasTarget.Family("AL"), harness.controller.state.value.treeScreen?.selectedFamily)
        onNodeWithText("Hide panel", substring = true).assertExists()

        // Clicking empty canvas (deselecting) leaves a hidden panel hidden.
        onNodeWithText("Hide panel", substring = true).performClick()
        waitForIdle()
        harness.controller.selectFamily(null)
        harness.controller.selectPerson(null)
        waitForIdle()
        onNodeWithContentDescription("Show panel").assertExists()
    }

    @Test
    fun theZoomControlsAreWholeBesideThePanelInAShortWindow() {
        // FT-152 (PR #99 review): too short for a column and, beside the panel, too narrow for a row.
        val family = listOf("ana", "luis") + (1..6).map { "child$it" }
        val wide = TreeGraphDto(TREE_ID, family.map { person(it, it) }, listOf(union("AL", "ana", "luis", *family.drop(2).toTypedArray())))
        val labels = mapOf(
            java.util.Locale.ENGLISH to listOf("Zoom in", "Zoom out", "Reset zoom", "Fit the whole tree"),
            java.util.Locale.forLanguageTag("es") to listOf("Acercar", "Alejar", "Restablecer zoom", "Ajustar todo el árbol"),
        )
        try {
            for ((language, names) in labels) for ((width, height) in listOf(600 to 320, 600 to 360, 640 to 360, 700 to 360, 600 to 480)) for (editing in listOf(false, true)) {
                java.util.Locale.setDefault(language)
                runComposeUiTest {
                    val at = "$language $width x $height, editing $editing"
                    val harness = AppHarness(wide)
                    setContent { Box(Modifier.size(width.dp, height.dp)) { FamilyTreeApp(harness.controller) } }
                    if (editing) harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
                    waitForIdle()
                    val panel = width - if (editing) 440 else 340
                    val buttons = names.map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
                    assertTrue(buttons.all { it.width >= 48f && it.height >= 40f && it.right <= panel && it.bottom <= height }, "$at: $buttons")
                    buttons.forEachIndexed { i, one -> buttons.drop(i + 1).forEach { assertFalse(one.overlaps(it), "$at: $buttons") } }
                    names.forEach { name ->
                        val text = onNodeWithContentDescription(name).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
                        val drawn = mutableListOf<TextLayoutResult>().also { text.action!!(it) }.single()
                        assertTrue(drawn.multiParagraph.maxIntrinsicWidth <= drawn.size.width + 1, "$at: $name is cut off")
                    }

                    fun zoom() = onNodeWithContentDescription(names[2]).fetchSemanticsNode().config[SemanticsProperties.Text].single().text.removeSuffix("%").toInt()
                    assertEquals(100, zoom(), at)
                    onNodeWithContentDescription(names[3]).performClick()
                    waitForIdle()
                    assertTrue(zoom() in 3..99, "$at: Fit was pressed, now ${zoom()}%")
                    onNodeWithContentDescription(names[2]).performClick()
                    waitForIdle()
                    assertEquals(100, zoom(), "$at: Reset was pressed")
                }
            }
        } finally {
            java.util.Locale.setDefault(java.util.Locale.ENGLISH)
        }
    }

    @Test
    fun fitKeepsEveryoneClearOfTheZoomControlsInAShortWindow() {
        // FT-152 (PR #99, second review): the controls left a strip too thin, and the visibility
        // limit then moved the fitted tree out of it, under them.
        val five = (1..5).map { "p$it" }
        val row = TreeGraphDto(TREE_ID, five.map { person(it, it) }, emptyList())
        val family = TreeGraphDto(TREE_ID, five.map { person(it, it) }, listOf(union("U", "p1", "p2", "p3", "p4", "p5")))
        val line = TreeGraphDto(TREE_ID, five.map { person(it, it) }, five.zipWithNext().map { (a, b) -> union("$a$b", a, null, b) })
        for ((name, graph) in mapOf("row" to row, "family" to family, "line" to line))
            for ((width, height) in listOf(640 to 300, 640 to 302, 640 to 304, 637 to 299, 600 to 300, 640 to 270, 700 to 280, 640 to 360)) for (editing in listOf(false, true)) runComposeUiTest {
                val at = "$name in $width x $height, editing $editing"
                val harness = AppHarness(graph)
                setContent { Box(Modifier.size(width.dp, height.dp)) { FamilyTreeApp(harness.controller) } }
                if (editing) harness.controller.openRelationshipEditor(EditorStart.Shortcut("p1", RelationshipKind.PARTNERS))
                waitForIdle()
                onNodeWithContentDescription("Fit the whole tree").performClick()
                waitForIdle()
                val panel = width - if (editing) 440 else 340
                val controls = listOf("Zoom in", "Zoom out", "Reset zoom", "Fit the whole tree").map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
                assertTrue(controls.all { it.width >= 48f && it.height >= 24f }, "$at: $controls")
                five.forEach { id ->
                    val cards = onAllNodesWithText(id).fetchSemanticsNodes().filter { it.positionInRoot.x < panel }.map { it.boundsInRoot }
                    assertTrue(cards.isNotEmpty() && cards.all { it.width > 1f && it.height > 0.5f && it.right < panel }, "$at: $id at $cards")
                    assertTrue(cards.none { card -> controls.any { it.overlaps(card) } }, "$at: $id at $cards behind $controls")
                }
            }
    }

    @Test
    fun aZoomButtonKeepsTheFocusWhenTheControlsAreRearranged() = runComposeUiTest {
        var height by mutableStateOf(600.dp)
        val harness = AppHarness(tree)
        setContent { Box(Modifier.size(600.dp, height)) { FamilyTreeApp(harness.controller) } }
        waitForIdle()
        onNodeWithContentDescription("Fit the whole tree").performSemanticsAction(SemanticsActions.RequestFocus)
        waitForIdle()
        height = 360.dp
        waitForIdle()
        onNodeWithContentDescription("Fit the whole tree").assertIsFocused()
    }
}
