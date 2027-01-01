package com.moxietech.family_tree.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.LifeEventDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.format.IsoDate
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.state.CalendarMode
import com.moxietech.family_tree.union
import java.util.Locale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-162: the family calendar through the real app, on a desktop window and on a phone. */
@OptIn(ExperimentalTestApi::class)
class AnniversaryCalendarTest {

    private fun day(iso: String) = (IsoDates.parse(iso) as IsoDate.Point).let { IsoDates.epochDay(it.year, it.month!!, it.day!!)!! }
    private fun dated(date: String) = GedcomDateDto(date, null, null)
    private fun name(id: String) = id.replaceFirstChar(Char::uppercase)

    private val children = (1..12).map { "child$it" }
    private val family = TreeGraphDto(
        TREE_ID,
        (listOf("ana", "luis") + children + "outsider").map { person(it, name(it)) } + placeholder("hidden"),
        listOf(
            union("U", "ana", "luis", *children.toTypedArray()).copy(startDate = dated("1952-02-29")),
            union("H", "child1", "hidden").copy(startDate = dated("1980-12-31")),
        ),
        listOf(
            LifeEventDto("1", "ana", "BIRTH", dated("1930-12-31")),
            LifeEventDto("2", "outsider", "BIRTH", dated("1940-12-31")),
            LifeEventDto("3", "luis", "DEATH", dated("1999-12-31")),
            LifeEventDto("4", "hidden", "BIRTH", dated("1990-12-30")),
            LifeEventDto("5", "child2", "BIRTH", dated("1970-01-02")),
        ),
    )
    private val answers = mapOf<String, Any>("person" to person("ana", "Ana"), "events" to emptyList<Any>(), "ancestors" to listOf(person("ana"), person("luis")))

    private var today by mutableStateOf(day("2026-12-31"))

    private fun shown(
        width: Int = 1280, height: Int = 800, locale: String = "en-US", graph: TreeGraphDto = family, fontScale: Float = 1f,
        extra: Map<String, Any> = answers, test: ComposeUiTest.(AppHarness) -> Unit,
    ) {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(locale))
        try {
            runDesktopComposeUiTest(width, height) {
                val app = AppHarness(graph, extra)
                setContent {
                    CompositionLocalProvider(LocalToday provides { today }, LocalDensity provides Density(1f, fontScale)) {
                        FamilyTreeApp(app.controller)
                    }
                }
                waitForIdle()
                test(app)
            }
        } finally {
            Locale.setDefault(before)
        }
    }

    private fun ComposeUiTest.press(text: String) {
        onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.pressNamed(description: String) {
        onNode(hasContentDescription(description) and hasClickAction()).performScrollTo().performClick()
        waitForIdle()
    }

    private val dayCells = isSelectable() and SemanticsMatcher("names a day") { node ->
        node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { emptyList() }.any { "20" in it }
    }

    @Test
    fun itOpensOnTheCurrentMonthWithTodaySelectedForTheWholeTree() = shown { app ->
        app.controller.navigate(Route.Tree(TREE_ID, TreeViewKind.ANCESTORS, "child1"))
        waitForIdle()
        onAllNodesWithText("Outsider").assertCountEquals(0)
        press("Calendar")
        onNodeWithText("December 2026").assertIsDisplayed()
        onAllNodes(dayCells).assertCountEquals(31)
        // The marker's count is the visible people's: the hidden spouse's marriage and birthday aren't in it.
        onNodeWithContentDescription("Thursday, December 31, 2026, today, 3 anniversaries").assertIsSelected()
        onNodeWithContentDescription("Wednesday, December 30, 2026").assertExists()
        // Everything of a busy day, with its original date, for people outside the branch too.
        for (text in listOf("Ana", "Outsider", "Luis", "Original date: 12/31/1930", "Original date: 12/31/1999", "Anniversary of death")) onNodeWithText(text).assertExists()
        onAllNodesWithText("Birthday").assertCountEquals(2)
        onAllNodesWithText("Private", substring = true).assertCountEquals(0)
        // An empty day says so.
        pressNamed("Wednesday, December 30, 2026")
        onNodeWithText("No anniversaries on this day.").assertExists()
    }

    @Test
    fun weekAndMonthKeepTheDayAcrossTheYearAndTodayComesBack() = shown { app ->
        press("Calendar")
        press("Week")
        // In the United States the week starts on Sunday.
        onNodeWithText("12/27/2026 – 01/02/2027").assertIsDisplayed()
        onNodeWithText("Sunday, December 27, 2026").assertExists()
        onNodeWithText("Saturday, January 2, 2027").assertExists()
        onNodeWithText("Child2").assertExists()
        onAllNodesWithText("No anniversaries on this day.").assertCountEquals(5)
        pressNamed("Next week")
        onNodeWithText("01/03/2027 – 01/09/2027").assertIsDisplayed()
        onNodeWithText("No anniversaries this week.").assertExists()
        press("Month")
        onNodeWithText("January 2027").assertIsDisplayed()
        onNodeWithContentDescription("Thursday, January 7, 2027").assertIsSelected()
        pressNamed("Next month")
        onNodeWithText("February 2027").assertIsDisplayed()
        onNodeWithText("No anniversaries this month.").assertExists()
        press("Today")
        onNodeWithText("Thursday, December 31, 2026, today").assertIsDisplayed()
        onNodeWithText("Outsider").assertExists()
        onAllNodesWithText("Sunday, December 27, 2026").assertCountEquals(0)
        press("Month")
        assertNull(app.controller.state.value.treeScreen!!.calendar!!.day)
    }

    @Test
    fun theWeekStartsOnMondayWhereItDoesAndEverythingIsInSpanish() = shown(locale = "es-ES") {
        press("Calendario")
        onNodeWithContentDescription("Jueves, 31 de diciembre de 2026, hoy, 3 aniversarios").assertIsSelected()
        onNodeWithText("Diciembre 2026").assertIsDisplayed()
        press("Semana")
        onNodeWithText("28/12/2026 – 03/01/2027").assertIsDisplayed()
        onNodeWithText("Lunes, 28 de diciembre de 2026").assertExists()
        onNodeWithText("Aniversario de fallecimiento").assertExists()
    }

    @Test
    fun aLeapDayWeddingShowsOnceOnMarchFirstWithBothSpouses() {
        for ((date, week) in listOf("2027-03-01" to "Monday, March 1, 2027", "2028-02-29" to "Tuesday, February 29, 2028")) {
            today = day(date)
            shown {
                press("Calendar")
                for (mode in listOf("Month", "Week", "Today")) {
                    press(mode)
                    onNodeWithText("$week, today").assertExists()
                    onAllNodesWithText("Wedding anniversary").assertCountEquals(1)
                    onNodeWithText("Original date: 02/29/1952").assertExists()
                    onNodeWithText("Ana").assertExists()
                    onNodeWithText("Luis").assertExists()
                    onAllNodesWithText("February 29, shown on March 1 this year").assertCountEquals(if (date.startsWith("2027")) 1 else 0)
                }
            }
        }
    }

    @Test
    fun todayMovesOnAtLocalMidnightAndAChosenDayStays() = shown { app ->
        press("Calendar")
        press("Today")
        today = day("2027-01-01")
        mainClock.advanceTimeBy(11_000)
        waitForIdle()
        onNodeWithText("Friday, January 1, 2027, today").assertIsDisplayed()
        press("Month")
        pressNamed("Saturday, January 2, 2027, 1 anniversary")
        today = day("2027-01-02")
        mainClock.advanceTimeBy(11_000)
        waitForIdle()
        onNodeWithContentDescription("Saturday, January 2, 2027, today, 1 anniversary").assertIsSelected()
        assertEquals(day("2027-01-02"), app.controller.state.value.treeScreen!!.calendar!!.day)
    }

    /** Where a card is drawn and how large, so also at which zoom. */
    private fun ComposeUiTest.card(name: String): Pair<Offset, Offset> = onNode(hasText(name) and hasText("Deceased")).fetchSemanticsNode().layoutInfo.coordinates
        .let { it.localToRoot(Offset.Zero) to it.localToRoot(Offset(100f, 100f)) }

    private fun near(a: Pair<Offset, Offset>, b: Pair<Offset, Offset>) =
        listOf(a.first.x - b.first.x, a.first.y - b.first.y, a.second.x - b.second.x, a.second.y - b.second.y).all { abs(it) <= 1f }

    @Test
    fun theTreeComesBackWhereItWasAlsoAfterAProfile() {
        // Ancestors with a selection off center; the whole tree without one, also on a phone.
        for ((width, view, selected) in listOf(Triple(1280, TreeViewKind.ANCESTORS, "luis"), Triple(1280, TreeViewKind.FULL, null), Triple(400, TreeViewKind.FULL, null))) shown(width) { app ->
            val root = "child1".takeIf { view != TreeViewKind.FULL }
            app.controller.navigate(Route.Tree(TREE_ID, view, root))
            waitForIdle()
            repeat(2) { onNodeWithContentDescription("Zoom in").performClick() }
            app.controller.setCardDates(false)
            onRoot().performMouseInput { moveTo(Offset(200f, 600f)); press(); moveBy(Offset(37f, -20f)); moveBy(Offset(40f, -33f)); release() }
            waitForIdle()
            app.controller.selectPerson(selected)
            waitForIdle()
            val before = card("Ana")
            press("Calendar")
            onAllNodes(hasText("Ana") and hasText("Deceased")).assertCountEquals(0)
            press("Week")
            press("Today")
            press("Ana")
            assertEquals(Route.Person(TREE_ID, "ana"), app.controller.state.value.route)
            press("Back to calendar")
            assertEquals(CalendarMode.TODAY, app.controller.state.value.treeScreen!!.calendar!!.mode)
            press(if (view == TreeViewKind.FULL) "Whole tree" else "Ancestors")
            mainClock.advanceTimeBy(1_000)
            waitForIdle()
            val after = card("Ana")
            assertTrue(near(before, after), "$width $view: $before, then $after")
            assertEquals(selected, app.controller.state.value.treeScreen!!.selectedPersonId)
            assertEquals(root, app.controller.state.value.treeScreen!!.rootPersonId)
        }
    }

    @Test
    fun onASmallPhoneWithLargeTextEverythingIsReachable() = shown(width = 360, height = 640, fontScale = 2f) {
        press("Calendar")
        val root = onRoot().fetchSemanticsNode().boundsInRoot
        for (cell in onAllNodes(dayCells).fetchSemanticsNodes()) {
            assertTrue(cell.size.width >= 44 && cell.size.height >= 48, "${cell.size}")
            assertTrue(cell.positionInRoot.x >= 0 && cell.positionInRoot.x + cell.size.width <= root.right)
        }
        // A day chosen brings its list into view under the grid.
        pressNamed("Wednesday, December 30, 2026")
        onNodeWithText("No anniversaries on this day.").assertIsDisplayed()
        pressNamed("Thursday, December 31, 2026, today, 3 anniversaries")
        onNodeWithText("Ana").assertIsDisplayed()
        press("Outsider")
    }

    /** Nothing of it is scrolled away. */
    private fun SemanticsNodeInteraction.assertWhollyInView() = fetchSemanticsNode().let {
        assertTrue(it.boundsInRoot.height >= it.size.height - 1 && it.size.height > 0, "${it.boundsInRoot} of ${it.size}")
    }

    /** PR #111 review: the scrolling that reaches a control comes before its press, never before the checks. */
    @Test
    fun theSelectedDayStaysInViewWhenTheModeChanges() {
        for ((width, height, scale) in listOf(Triple(360, 640, 1f), Triple(360, 640, 2f), Triple(1280, 420, 1f))) shown(width, height, fontScale = scale) {
            press("Calendar")
            onNodeWithContentDescription("Thursday, December 31, 2026, today, 3 anniversaries").assertWhollyInView()
            pressNamed("Next month")
            pressNamed("Saturday, January 2, 2027, 1 anniversary")
            // The last day of its week.
            press("Week")
            onNodeWithText("Saturday, January 2, 2027").assertWhollyInView()
            onNodeWithText("Child2").assertIsDisplayed()
            // Back from a person page too.
            press("Child2")
            press("Back to calendar")
            onNodeWithText("Saturday, January 2, 2027").assertWhollyInView()
            press("Today")
            onNodeWithText("Thursday, December 31, 2026, today").assertWhollyInView()
            // The last day of its month, in the grid's last row.
            press("Month")
            pressNamed("Next month")
            pressNamed("Sunday, January 31, 2027")
            press("Week")
            onNodeWithText("Sunday, January 31, 2027").assertWhollyInView()
            press("Month")
            onNodeWithContentDescription("Sunday, January 31, 2027").assertIsSelected().assertWhollyInView()
        }
    }

    /** PR #111 review: read from the picture, as the names are hidden from screen readers. */
    @Test
    fun theWeekdayNamesAreNeverCutOff() {
        for (locale in listOf("en-US", "es-ES")) for ((width, scale) in listOf(360 to 1f, 360 to 2f, 320 to 2f, 1280 to 1f)) shown(width, 800, locale, fontScale = scale) {
            press(if (locale == "en-US") "Calendar" else "Calendario")
            onNodeWithText("December 2026", ignoreCase = true).takeIf { locale == "en-US" }?.performScrollTo()
            onNodeWithText("Diciembre 2026").takeIf { locale == "es-ES" }?.performScrollTo()
            waitForIdle()
            // The second week is whole in both regions.
            val cells = onAllNodes(dayCells).fetchSemanticsNodes().groupBy { it.boundsInRoot.top }.toSortedMap().values.toList()
            val columns = cells[1].sortedBy { it.boundsInRoot.left }
            assertEquals(7, columns.size)
            val bottom = cells[0].first().boundsInRoot.top.toInt() - 4
            val pixels = onRoot().captureToImage().toPixelMap()
            val background = pixels[1, bottom]
            val widths = columns.map { column ->
                val from = column.boundsInRoot.left.toInt()
                val to = column.boundsInRoot.right.toInt() - 1
                val ink = (from..to).filter { x -> (bottom - (12 * scale).toInt()..bottom).any { y -> pixels[x, y] != background } }
                assertTrue(ink.isNotEmpty(), "$locale $width $scale: no name")
                assertTrue(ink.first() > from && ink.last() < to, "$locale $width $scale: cut off at ${ink.first()}..${ink.last()} of $from..$to")
                ink.last() - ink.first()
            }
            // Whole names where there is room, not just letters.
            if (scale == 1f) assertTrue(widths.max() >= 16, "$locale $width: only letters, $widths")
        }
    }

    @Test
    fun theKeyboardChoosesDaysAndOpensPeople() = shown { app ->
        press("Calendar")
        fun go(from: String, key: Key, to: String) {
            onNodeWithContentDescription(from).requestFocus()
            onRoot().performKeyInput { pressKey(key); pressKey(Key.Enter) }
            waitForIdle()
            onNodeWithContentDescription(to).assertIsSelected()
        }
        go("Wednesday, December 30, 2026", Key.DirectionLeft, "Tuesday, December 29, 2026")
        // Over the end of a week, a week up, and no further than the month.
        go("Saturday, December 5, 2026", Key.DirectionRight, "Sunday, December 6, 2026")
        go("Tuesday, December 15, 2026", Key.DirectionUp, "Tuesday, December 8, 2026")
        go("Tuesday, December 1, 2026", Key.DirectionLeft, "Tuesday, December 1, 2026")
        press("Today")
        onNode(hasText("Outsider") and hasClickAction()).requestFocus()
        onRoot().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(Route.Person(TREE_ID, "outsider"), app.controller.state.value.route)
    }

    @Test
    fun aFailedLoadOffersRetryAndAWayBackNeverAnEmptyCalendar() = shown(extra = answers + ("graph" to ApiFailure.UNAVAILABLE)) { app ->
        app.controller.navigate(Route.Tree(TREE_ID, calendar = true))
        waitForIdle()
        onNodeWithText("Try again").assertIsDisplayed()
        onNodeWithText("Back to your trees").assertIsDisplayed()
        onAllNodesWithText("No anniversaries", substring = true).assertCountEquals(0)
    }

    @Test
    fun theSearchStaysOnScreenBesideTheChip() = shown(1024) {
        for (text in listOf("Calendar", "Find person")) {
            val button = onNode(hasText(text) and hasClickAction()).fetchSemanticsNode()
            assertTrue(button.positionInRoot.x >= 0 && button.positionInRoot.x + button.size.width <= 1024, text)
        }
    }

    @Test
    fun onlyTheViewsStayAndTheChipWaitsForADraft() = shown { app ->
        press("Calendar")
        for (text in listOf("Show dates", "Find person", "Add person", "Hide panel")) onAllNodesWithText(text).assertCountEquals(0)
        press("Whole tree")
        app.controller.selectPerson("ana")
        app.controller.openRelationshipEditor(com.moxietech.family_tree.state.EditorStart.Shortcut("ana", com.moxietech.family_tree.state.RelationshipKind.CHILD))
        waitForIdle()
        onNodeWithText("Calendar").assertIsNotEnabled()
    }
}
