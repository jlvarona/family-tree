package com.moxietech.family_tree.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.LifeEventDto
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.union
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-153: *Find person* through the real app, with the keyboard, beside a draft and on a phone. */
@OptIn(ExperimentalTestApi::class)
class PersonFinderTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val children = (1..30).map { "child%02d".format(it) }
    private val graph = TreeGraphDto(
        TREE_ID,
        listOf(person("ana", given = "Ana", paternal = "Muñoz")) +
            children.map { person(it, given = it.replaceFirstChar(Char::uppercase), paternal = "Muñoz") } +
            listOf(person("jose1", given = "José", paternal = "Gómez"), person("jose2", given = "José", paternal = "Gómez"), placeholder("secret")),
        listOf(union("U", "ana", null, *children.toTypedArray())),
        lifeEvents = listOf(LifeEventDto("b1", "jose1", "BIRTH", GedcomDateDto("1890", "1890-01-01", "1890-12-31")), LifeEventDto("b2", "jose2", "BIRTH", GedcomDateDto("1925", "1925-01-01", "1925-12-31"))),
    )

    /** With a browser's history, as on the web, where the app's root takes the focus when nothing holds it. */
    private fun webApp() = AppHarness(graph).also { it.bridge.withHistory = true }

    private fun ComposeUiTest.field() = onNode(hasSetTextAction())

    private fun ComposeUiTest.open() {
        onNodeWithText("Find person").performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key, times: Int = 1) = repeat(times) {
        onNode(isFocused()).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.card(name: String): Rect =
        onNode(hasText(name) and hasText("Deceased")).fetchSemanticsNode().boundsInRoot

    @Test
    fun theKeyboardAloneFindsSomeoneAndEndsOnTheirCard() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        open()
        field().assertIsFocused()
        field().performTextInput("munoz")
        onNodeWithText("31 people found").assertIsDisplayed()

        // Down through more results than fit, stopping at the ends, and back up. The field keeps the focus.
        press(Key.DirectionDown, 40)
        onNode(isSelected() and hasText("Child30 Muñoz")).assertIsDisplayed()
        press(Key.DirectionUp, 40)
        onNode(isSelected() and hasText("Ana Muñoz")).assertIsDisplayed()
        field().assertIsFocused()

        // Keys that arrive faster than frames are drawn all count.
        field().performKeyInput { repeat(20) { pressKey(Key.DirectionDown) } }
        waitForIdle()
        press(Key.Enter)
        val screen = harness.controller.state.value.treeScreen!!
        assertEquals("child20", screen.selectedPersonId)
        assertNull(screen.finder)
        assertNull(screen.move)
        assertTrue("Child20 Muñoz" in harness.bridge.announcements, "the highlighted result is said: ${harness.bridge.announcements}")
        val middle = (24f + onNodeWithContentDescription("Zoom in").fetchSemanticsNode().boundsInRoot.right + 16f) / 2
        assertTrue(abs(middle - card("Child20 Muñoz").center.x) <= 12f, "centered: $middle, ${card("Child20 Muñoz")}")
        onNode(isFocused() and hasText("Child20 Muñoz")).assertIsDisplayed()
    }

    @Test
    fun enterTakesTheFirstMatchOnceSomethingIsTypedAndEscapeReturnsToTheButton() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        open()
        press(Key.Enter)
        assertNull(harness.controller.state.value.treeScreen?.selectedPersonId, "nobody was looked for")
        press(Key.Escape)
        assertNull(harness.controller.state.value.treeScreen?.finder)
        onNodeWithText("Find person").assertIsFocused()

        press(Key.Enter)
        field().performTextInput("CHILD07")
        press(Key.Enter)
        assertEquals("child07", harness.controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun namesakesShowTheirDatesAlsoWithoutDatesOnTheCardsAndHiddenPeopleNeverShow() = runComposeUiTest {
        val harness = webApp()
        harness.controller.setCardDates(false)
        setContent { FamilyTreeApp(harness.controller) }
        open()
        field().performTextInput("jose")
        onNode(hasText("b. 1890", substring = true) and hasClickAction()).assertIsDisplayed()
        onNode(hasText("b. 1925", substring = true) and hasClickAction()).assertIsDisplayed()
        harness.controller.setFinderQuery("private")
        waitForIdle()
        onNodeWithText("No one you can see in the tree matches.").assertIsDisplayed()
    }

    @Test
    fun someoneOutsideTheViewIsOfferedInTheWholeTree() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("ana")
        harness.controller.showView(TreeViewKind.BLOODLINE)
        waitForIdle()
        open()
        field().performTextInput("jose")
        press(Key.Enter)
        onNodeWithText("José Gómez isn’t in this view.").assertIsDisplayed()
        assertEquals(TreeViewKind.BLOODLINE, harness.controller.state.value.treeScreen?.view)
        onNodeWithText("Show in whole tree").assertIsFocused()

        press(Key.Enter)
        val screen = harness.controller.state.value.treeScreen!!
        assertEquals(TreeViewKind.FULL to "ana", screen.view to screen.rootPersonId)
        assertEquals("jose1", screen.selectedPersonId)
        assertNull(screen.move)
        onNodeWithText("José Gómez isn’t in this view.").assertDoesNotExist()
    }

    @Test
    fun aDraftBesideTheTreeStays() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.openRelationshipEditor(EditorStart.Connect("ana"))
        waitForIdle()
        val draft = assertNotNull(harness.controller.state.value.editor)
        open()
        harness.controller.findPerson("child09")
        waitForIdle()
        assertEquals(draft, harness.controller.state.value.editor)
        assertNull(harness.controller.state.value.treeScreen?.move, "centered")
    }

    @Test
    fun onAPhoneTheSheetSaysSomeoneIsOutsideTheView() = runDesktopComposeUiTest(400, 800) {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("ana")
        harness.controller.showView(TreeViewKind.BLOODLINE)
        waitForIdle()
        open()
        field().performTextInput("jose")
        onNode(hasText("b. 1925", substring = true) and hasClickAction()).performClick()
        waitForIdle()
        onNodeWithText("José Gómez isn’t in this view.").assertIsDisplayed()
        onNodeWithText("Show in whole tree").performClick()
        waitForIdle()
        assertEquals("jose2", harness.controller.state.value.treeScreen?.selectedPersonId)
        assertEquals(TreeViewKind.FULL, harness.controller.state.value.treeScreen?.view)
        assertNull(harness.controller.state.value.treeScreen?.move, "carried out in the whole tree")
    }

    @Test
    fun onANarrowPhoneTheButtonStaysOnScreenBesideALongName() = runDesktopComposeUiTest(360, 800) {
        val long = person("long", given = "María de los Ángeles Guadalupe", paternal = "Fernández de Córdoba")
        val harness = AppHarness(graph.copy(people = graph.people + long))
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("long")
        waitForIdle()
        val button = onNodeWithText("Find person").fetchSemanticsNode()
        assertTrue(button.boundsInRoot.right <= 360f && button.size.width >= 100, "whole: ${button.boundsInRoot} of ${button.size}")
        assertTrue(button.size.height <= 48, "on one line: ${button.size}")
    }

    private val few = TreeGraphDto(TREE_ID, listOf(person("ana", given = "Ana"), person("bea", given = "Bea"), person("carla", given = "Carla")), emptyList())

    /** PR #102 review: a focused result's own Enter took them, not the one the arrows had moved to. */
    @Test
    fun enterTakesWhoeverTheArrowsReachedAlsoAfterTab() = runComposeUiTest {
        val harness = AppHarness(few).also { it.bridge.withHistory = true }
        setContent { FamilyTreeApp(harness.controller) }
        open()
        field().performTextInput("a")
        press(Key.Tab, 2)
        onNode(isFocused() and hasText("Ana")).assertIsDisplayed()
        press(Key.DirectionDown)
        assertEquals("Bea", harness.bridge.announcements.last())
        field().assertIsFocused()
        press(Key.Enter)
        assertEquals("bea", harness.controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun aResultFocusedWithTabIsTheOneHighlighted() = runComposeUiTest {
        val harness = AppHarness(few).also { it.bridge.withHistory = true }
        setContent { FamilyTreeApp(harness.controller) }
        open()
        field().performTextInput("a")
        press(Key.Tab, 3)
        onNode(isFocused() and isSelected() and hasText("Bea")).assertIsDisplayed()
        assertEquals("Bea", harness.bridge.announcements.last())
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals("carla", harness.controller.state.value.treeScreen?.selectedPersonId)
    }

    /** PR #102 review: typing changed whom Enter takes without saying so. */
    @Test
    fun typingSaysWhomEnterTakesNow() = runComposeUiTest {
        val harness = AppHarness(few).also { it.bridge.withHistory = true }
        setContent { FamilyTreeApp(harness.controller) }
        open()
        val before = harness.bridge.announcements.size
        field().performTextInput("a")
        waitForIdle()
        press(Key.DirectionDown)
        field().performTextInput("r")
        waitForIdle()
        assertEquals(listOf("3 people found. Ana", "Bea", "1 person found. Carla"), harness.bridge.announcements.drop(before))
        // The apps' screen readers read the live region instead.
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and hasContentDescription("1 person found. Carla")).assertExists()
        press(Key.Enter)
        assertEquals("carla", harness.controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun movingToANamesakeWithoutDatesIsSaidToo() = runComposeUiTest {
        val twins = TreeGraphDto(TREE_ID, listOf(person("a1", given = "Ana"), person("a2", given = "Ana"), person("a3", given = "Ana")), emptyList())
        val harness = AppHarness(twins)
        setContent { FamilyTreeApp(harness.controller) }
        open()
        field().performTextInput("ana")
        waitForIdle()
        press(Key.DirectionDown, 2)
        assertEquals(listOf("3 people found. Ana", "Ana", "Ana"), harness.bridge.announcements.takeLast(3))
    }

    /** PR #102 review: the card found first took the focus from the search opened again meanwhile. */
    @Test
    fun aSearchOpenedAgainDuringTheMoveKeepsTheFocus() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        open()
        field().performTextInput("child20")
        waitForIdle()
        mainClock.autoAdvance = false
        field().performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(80)
        assertNotNull(harness.controller.state.value.treeScreen?.move, "still on its way")
        harness.controller.openFinder()
        mainClock.advanceTimeBy(1_000)
        mainClock.autoAdvance = true
        waitForIdle()
        assertNull(harness.controller.state.value.treeScreen?.move, "arrived")
        field().assertIsFocused()
        field().performTextInput("ana")
        assertEquals("ana", harness.controller.state.value.treeScreen?.finder)
    }

    /** The same for the message that someone isn't in the view, which waits until the search is closed. */
    @Test
    fun theOutsideMessageLeavesTheFocusToASearchOpenedAgain() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("ana")
        harness.controller.showView(TreeViewKind.BLOODLINE)
        waitForIdle()
        mainClock.autoAdvance = false
        harness.controller.findPerson("jose1")
        harness.controller.openFinder()
        mainClock.advanceTimeBy(1_000)
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals("jose1", harness.controller.state.value.treeScreen?.outsideView)
        field().assertIsFocused()
        press(Key.Escape)
        onNodeWithText("Show in whole tree").assertIsFocused()
    }

    /** Nor from an editor opened meanwhile: the move ends there. */
    @Test
    fun anEditorOpenedDuringTheMoveEndsIt() = runComposeUiTest {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        waitForIdle()
        mainClock.autoAdvance = false
        harness.controller.findPerson("child20")
        mainClock.advanceTimeBy(80)
        assertNotNull(harness.controller.state.value.treeScreen?.move, "still on its way")
        harness.controller.openRelationshipEditor(EditorStart.Connect("ana"))
        assertNull(harness.controller.state.value.treeScreen?.move)
        mainClock.advanceTimeBy(1_000)
        mainClock.autoAdvance = true
        waitForIdle()
        onNode(isFocused() and hasText("Child20 Muñoz")).assertDoesNotExist()
    }

    /** PR #102 review: the root picker's open list left the search and the way on no room. */
    @Test
    fun theRootPickersListGivesWayInAShortWindow() = runDesktopComposeUiTest(1280, 360) {
        val harness = webApp()
        setContent { FamilyTreeApp(harness.controller) }
        harness.controller.centerOn("ana")
        harness.controller.showView(TreeViewKind.BLOODLINE)
        waitForIdle()
        onNode(hasText("Ana Muñoz") and hasText("  ▾")).performClick()
        waitForIdle()
        onNode(hasText("Child30 Muñoz") and !hasText("Deceased")).assertExists("the list is open")
        open()
        field().performTextInput("jose")
        waitForIdle()
        onNode(hasText("b. 1890", substring = true) and hasClickAction()).assertIsDisplayed()
        press(Key.Enter)
        onNodeWithText("Show in whole tree").assertIsDisplayed()
    }
}
