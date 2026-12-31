package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.auth.AccountActionOutcome
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.DateFieldValue
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.EditorView
import com.moxietech.family_tree.state.PersonSlot
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.state.valueOrNull
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.union
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.birth_date
import kotlinx.coroutines.CompletableDeferred
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-158 (and FT-141's date format): the account menu and Settings, through the real app. */
@OptIn(ExperimentalTestApi::class)
class AccountSettingsTest {

    private val children = (1..14).map { "child$it" }
    private val tree = TreeGraphDto(
        TREE_ID,
        (listOf("ana", "luis") + children).map { person(it, it.replaceFirstChar(Char::uppercase)) },
        listOf(union("AL", "ana", "luis", *children.toTypedArray()).copy(startDate = GedcomDateDto("1901-03-12", "1901-03-12", "1901-03-12"))),
    )

    private fun inLocale(tag: String, block: () -> Unit) {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
        try {
            block()
        } finally {
            Locale.setDefault(before)
        }
    }

    private fun ComposeUiTest.show(harness: AppHarness, width: Int = 1280, height: Int = 800) {
        setContent { Box(Modifier.size(width.dp, height.dp)) { FamilyTreeApp(harness.controller) } }
        waitForIdle()
    }

    private fun ComposeUiTest.press(text: String) {
        onNodeWithText(text).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.key(key: Key) {
        onRoot().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.openSettings() {
        press("Account")
        press("Settings")
        onNodeWithText("Date format").assertExists()
    }

    @Test
    fun theMenuOffersOnlySettingsAndSignOutAndGivesTheFocusBack() = inLocale("en-US") {
        runComposeUiTest {
            show(AppHarness(tree))
            press("Account")
            onNodeWithText("Settings").assertIsFocused()
            onNodeWithText("Sign out").assertIsDisplayed()
            onNodeWithText("Date format").assertDoesNotExist()
            key(Key.Tab)
            onNodeWithText("Sign out").assertIsFocused()

            key(Key.Escape)
            onNodeWithText("Sign out").assertDoesNotExist()
            onNodeWithText("Account").assertIsFocused()

            // A press beside it closes it too, without reaching the tree under it.
            press("Account")
            onRoot().performTouchInput { click(Offset(300f, 600f)) }
            waitForIdle()
            onNodeWithText("Sign out").assertDoesNotExist()
            onNodeWithText("Account").assertIsFocused()

            press("Account")
            press("Account")
            onNodeWithText("Sign out").assertDoesNotExist()
        }
    }

    @Test
    fun theMenuOpensUnderItsButtonAlsoBesideATreesName() = inLocale("en-US") {
        for (width in listOf(1000, 400)) runComposeUiTest {
            show(AppHarness(tree), width = width)
            onNodeWithText("Romero").assertExists()
            press("Account")
            val button = onNodeWithText("Account").fetchSemanticsNode().boundsInRoot
            val item = onNodeWithText("Settings").fetchSemanticsNode().boundsInRoot
            assertTrue(item.left < button.right && button.left < item.right && item.top >= button.bottom - 1f, "$width: $button, $item")
        }
    }

    @Test
    fun choosingAFormatRewritesTheDatesOnScreenAtOnce() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness)
            harness.controller.selectFamily(CanvasTarget.Family("AL"))
            waitForIdle()
            onNodeWithText("03/12/1901–", substring = true).assertExists() // Automatic in en-US

            openSettings()
            onNodeWithText("Automatic, from your language and region · for example 03/12/1901").assertIsSelected()
            onNodeWithText("Day/month/year · for example 12/03/1901").assertExists()
            onNodeWithText("Month/day/year · for example 03/12/1901").assertExists()
            onNodeWithText("Year-month-day · for example 1901-03-12").assertExists()
            press("Month by name · for example 12 Mar 1901")
            onNodeWithText("Month by name · for example 12 Mar 1901").assertIsSelected()
            assertEquals("MONTH_NAME", harness.account.dateFormat)

            press("Back")
            onNodeWithText("12 Mar 1901–", substring = true).assertExists()
        }
    }

    @Test
    fun onTheWebTheChosenFormatSaysSoInItsNameAndWhenItChanges() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree) { bridge.withHistory = true }
            show(harness)
            openSettings()
            onNodeWithContentDescription("Automatic, from your language and region · for example 03/12/1901, selected").assertExists()
            press("Year-month-day · for example 1901-03-12")
            onNodeWithContentDescription("Year-month-day · for example 1901-03-12, selected").assertExists()
            assertEquals("Year-month-day · for example 1901-03-12, selected", harness.bridge.announcements.last())

            harness.dateFormatFailure = ApiFailure.UNAVAILABLE
            press("Day/month/year · for example 12/03/1901")
            assertTrue("couldn’t be saved" in harness.bridge.announcements.last(), "the error isn't replaced by the format that is back")
        }
    }

    @Test
    fun changingThePasswordStartsFromSecurityAndSaysHowItEnded() = inLocale("en-US") {
        for (width in listOf(1280, 360)) runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness, width = width, height = 480)
            openSettings()
            onNodeWithText("Security").assertExists()
            harness.passwordStarts = false
            onNodeWithText("Change password").performScrollTo().performClick()
            waitForIdle()
            onNodeWithText("We found an error, please try again.").assertIsDisplayed()
            assertEquals("We found an error, please try again.", harness.bridge.announcements.last())

            harness.passwordStarts = true
            press("Change password")
            assertEquals(1, harness.passwordChanges)
            onNodeWithText("We found an error, please try again.").assertDoesNotExist()
            onNodeWithText("Your password was changed.").assertDoesNotExist()

            harness.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CANCELLED)
            waitForIdle()
            onNodeWithText("Your password was changed.").assertDoesNotExist()

            harness.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
            waitForIdle()
            onNodeWithText("Your password was changed.").assertIsDisplayed()
            assertEquals("Your password was changed.", harness.bridge.announcements.last())
        }
    }

    @Test
    fun offlineSettingsSayThatAPasswordChangeNeedsAConnection() = inLocale("en-US") {
        for (offline in listOf(true, false)) runComposeUiTest {
            show(AppHarness(tree) { accountSavedAt = if (offline) 0 else null })
            openSettings()
            assertEquals(offline, onAllNodesWithText("Connect to the internet to change your password.").fetchSemanticsNodes().isNotEmpty())
        }
    }

    /** FT-161. */
    @Test
    fun editingTheProfileShowsTheNewDetailsInSettingsAndTheHeader() = inLocale("en-US") {
        for (width in listOf(1280, 360)) runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness, width = width, height = 480)
            openSettings()
            onNodeWithText("ask your administrator", substring = true).assertExists()
            onNodeWithText("Edit profile").performScrollTo().performClick()
            waitForIdle()
            assertEquals(listOf(AccountAction.EDIT_PROFILE), harness.actionsOpened)

            harness.account = harness.account.copy(displayName = "New Name", email = "new@example.com", emailVerified = false)
            harness.renews = false
            harness.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.UNCONFIRMED)
            waitForIdle()
            val unconfirmed = "We couldn’t confirm your latest details, please try again."
            onNodeWithText(unconfirmed).assertIsDisplayed()
            assertEquals(unconfirmed, harness.bridge.announcements.last())
            onNodeWithText("New Name").assertDoesNotExist()

            harness.renews = true
            press("Try again")
            onNodeWithText("Your profile is up to date.").assertIsDisplayed()
            onNodeWithText("New Name").assertExists()
            onNodeWithText("This email address isn’t verified yet.").assertExists()
            assertEquals(1, harness.actionsOpened.size, "only read again")
            // In Settings, and in the header where it has room for one.
            assertEquals(if (width > 600) 2 else 1, onAllNodesWithText("new@example.com").fetchSemanticsNodes().size)

            harness.account = harness.account.copy(emailVerified = true)
            harness.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
            waitForIdle()
            onNodeWithText("This email address isn’t verified yet.").assertDoesNotExist()
        }
    }

    /** FT-161: an answer from the offline copy confirms nothing. */
    @Test
    fun anOfflineCopyIsNotTheLatestProfile() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree) { accountSavedAt = 0 }
            show(harness)
            openSettings()
            onNodeWithText("Connect to the internet to edit your profile.").assertExists()
            harness.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
            waitForIdle()
            onNodeWithText("We couldn’t confirm your latest details, please try again.").assertIsDisplayed()
        }
    }

    @Test
    fun aChangedPasswordIsSaidAlsoWhenTheAccountCannotBeLoaded() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree) { accountFailure = ApiFailure.UNAVAILABLE }
            show(harness)
            harness.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
            waitForIdle()
            onNodeWithText("Your password was changed.").assertIsDisplayed()
        }
    }

    @Test
    fun settingsAreInSpanishToo() = inLocale("es-ES") {
        runComposeUiTest {
            show(AppHarness(tree))
            press("Cuenta")
            onNodeWithText("Cerrar sesión").assertExists()
            press("Ajustes")
            onNodeWithText("Perfil").assertExists()
            onNodeWithText("Seguridad").assertExists()
            onNodeWithText("Cambiar contraseña").assertExists()
            onNodeWithText("Automático, según tu idioma y región · por ejemplo 12/03/1901").assertIsSelected()
            onNodeWithText("Mes con nombre · por ejemplo 12 mar 1901").assertExists()
        }
    }

    @Test
    fun aLongNameAndEmailAreShownInFullWithoutAnyTree() = inLocale("en-US") {
        runComposeUiTest {
            val name = "María de los Ángeles " + "Fernández de Córdoba ".repeat(6).trim()
            val email = "maria." + "x".repeat(150) + "@example.com"
            val harness = AppHarness(tree, extra = mapOf("trees" to emptyList<Any>())) { account = AccountDto("owner", email, name, "en") }
            harness.controller.openTreeList()
            show(harness, width = 360, height = 640)
            assertEquals(Route.Trees, harness.controller.state.value.route)
            openSettings()
            for (value in listOf(name, email)) {
                val node = onNodeWithText(value, substring = true).assertIsDisplayed().fetchSemanticsNode()
                assertTrue(node.size.height > 60 * density.density, "wrapped over several lines")
                val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                onNode(hasText(value), useUnmergedTree = true).fetchSemanticsNode()
                    .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
                assertFalse(layouts.single().hasVisualOverflow, "nothing is cut off")
            }
        }
    }

    @Test
    fun atAShortHeightTheWayBackStaysAndTheChoicesScroll() = inLocale("en-US") {
        runComposeUiTest {
            show(AppHarness(tree), width = 640, height = 360)
            openSettings()
            onNodeWithText("Month by name · for example 12 Mar 1901").performScrollTo().assertIsDisplayed()
            onNodeWithText("Back").assertIsDisplayed()
            press("Account")
            onNodeWithText("Sign out").assertIsDisplayed()
        }
    }

    @Test
    fun anAccountThatIsLoadingOrFailedStillHasTheMenuARetryAndAWayBack() = inLocale("en-US") {
        runComposeUiTest {
            val gate = CompletableDeferred<Unit>()
            val harness = AppHarness(tree) {
                accountGate = gate
                accountFailure = ApiFailure.FORBIDDEN
            }
            show(harness)
            press("Account")
            press("Settings")
            onNodeWithText("Loading", substring = true).assertExists()

            gate.complete(Unit)
            waitForIdle()
            onNodeWithText("Date format").assertDoesNotExist()
            press("Account")
            onNodeWithText("Sign out").assertExists()
            key(Key.Escape)

            harness.accountFailure = null
            press("Try again")
            onNodeWithText("owner@example.com", substring = false, useUnmergedTree = true).let {
                assertNotNull(harness.controller.state.value.account.valueOrNull)
            }
            onNodeWithText("Date format").assertExists()
            press("Back")
            onNodeWithText("Date format").assertDoesNotExist()
        }
    }

    @Test
    fun thePageUnderSettingsIsOutOfReachAndComesBackAsItWas() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness)
            onNodeWithContentDescription("Zoom in").performClick()
            waitForIdle()
            harness.controller.selectPerson("child3")
            waitForIdle()
            fun card() = onNode(hasText("Child3") and hasText("Deceased")).fetchSemanticsNode().boundsInRoot
            val before = card()

            openSettings()
            onNodeWithText("Back").assertIsFocused()
            onNode(hasText("Child3")).assertDoesNotExist()
            onNodeWithText("Add person").assertDoesNotExist()
            // All the way round with Tab: only the header and Settings take the focus.
            repeat(12) {
                key(Key.Tab)
                assertEquals(0, onAllNodes(isFocused() and hasText("Child", substring = true)).fetchSemanticsNodes().size)
                assertTrue(onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty(), "the focus is on something shown")
            }
            harness.controller.setDateFormat(DateFormat.MONTH_NAME)
            waitForIdle()

            key(Key.Escape)
            onNodeWithText("Account").assertIsFocused()
            assertEquals(before, card(), "same zoom and place")
            assertEquals("child3", harness.controller.state.value.treeScreen?.selectedPersonId)
        }
    }

    @Test
    fun whatWasTypedInAFormOfThePageIsKeptAndItsDateStaysTheSameDay() = inLocale("en-US") {
        runComposeUiTest {
            show(AppHarness(tree))
            onNodeWithText("Add person").performScrollTo()
            press("Add person")
            onNode(hasSetTextAction() and hasContentDescription("Given names")).performTextInput("Rosa")
            onNode(hasSetTextAction() and hasText("Birth date", substring = true)).performTextInput("03/04/1901")
            waitForIdle()

            openSettings()
            press("Day/month/year · for example 12/03/1901")
            press("Back")
            onNode(hasSetTextAction() and hasText("Rosa")).assertExists()
            onNode(hasSetTextAction() and hasText("04/03/1901")).assertExists() // 4 March, as typed
        }
    }

    @Test
    fun aDateStillBeingTypedKeepsItsDayWhenTheFormatChanges() = inLocale("en-US") {
        runComposeUiTest {
            var format by mutableStateOf(DateFormat.MONTH_DAY_YEAR)
            var value by mutableStateOf(DateFieldValue())
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(LocalDateFormat provides format) {
                    DateInput(Res.string.birth_date, value, { value = it })
                }
            }
            onNode(hasSetTextAction()).performTextInput("03/04/1901")
            waitForIdle()
            assertEquals("1901-03-04", value.iso)
            format = DateFormat.DAY_MONTH_YEAR
            waitForIdle()
            assertEquals("1901-03-04", value.iso)
            onNode(hasSetTextAction() and hasText("04/03/1901")).assertExists()
        }
    }

    @Test
    fun aFailedSaveComesBackSaysSoAndCanBeTriedAgain() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness)
            openSettings()
            harness.dateFormatFailure = ApiFailure.UNAVAILABLE
            press("Day/month/year · for example 12/03/1901")
            onNodeWithText("couldn’t be saved", substring = true).assertIsDisplayed()
            onNodeWithText("Automatic, from your language and region · for example 03/12/1901").assertIsSelected()
            assertTrue(harness.bridge.announcements.any { "couldn’t be saved" in it })
            harness.dateFormatFailure = null
            press("Day/month/year · for example 12/03/1901")
            onNodeWithText("couldn’t be saved", substring = true).assertDoesNotExist()
            onNodeWithText("Day/month/year · for example 12/03/1901").assertIsSelected()

            // Left before the answer: the page says so, with the way back to Settings.
            val gate = CompletableDeferred<Unit>()
            harness.dateFormatGate = gate
            harness.dateFormatFailure = ApiFailure.UNAVAILABLE
            press("Year-month-day · for example 1901-03-12")
            press("Back")
            gate.complete(Unit)
            waitForIdle()
            onNodeWithText("couldn’t be saved", substring = true).assertIsDisplayed()
            press("Settings")
            onNodeWithText("Day/month/year · for example 12/03/1901").assertIsSelected()
        }
    }

    @Test
    fun aPhoneTurnedWhileSettingsAreOpenShowsNoSheetOverThem() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            var width by mutableStateOf(900)
            setContent { Box(Modifier.size(width.dp, 600.dp)) { FamilyTreeApp(harness.controller) } }
            harness.controller.selectPerson("ana")
            waitForIdle()
            openSettings()
            width = 400
            waitForIdle()
            onNodeWithText("Center tree here").assertDoesNotExist()
            press("Back")
            onNodeWithText("Center tree here").assertExists()
            assertEquals("ana", harness.controller.state.value.treeScreen?.selectedPersonId)
        }
    }

    @Test
    fun escapeClosesTheMenuBeforeAnEditorUnderItAndFocusReturnsToAccount() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness)
            harness.controller.openRelationshipEditor(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS))
            waitForIdle()
            press("Account")
            key(Key.Escape)
            onNodeWithText("Sign out").assertDoesNotExist()
            assertNotNull(harness.controller.state.value.editor, "the editor under the menu is untouched")
            onNodeWithText("Account").assertIsFocused()
            key(Key.Escape)
            assertNull(harness.controller.state.value.editor)
        }
    }

    private fun ComposeUiTest.showLarge(harness: AppHarness, width: Int, height: Int) {
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, fontScale = 2f)) {
                Box(Modifier.size(width.dp, height.dp)) { FamilyTreeApp(harness.controller) }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.addPersonForm(birth: String) {
        onNodeWithText("Add person").performScrollTo()
        press("Add person")
        onNode(hasSetTextAction() and hasContentDescription("Given names")).performTextInput("Rosa")
        onNode(hasSetTextAction() and hasText("Birth date", substring = true)).performTextInput(birth)
        waitForIdle()
    }

    /** PR #107 review: what only a form knows is lost with the web page, so the browser asks first. */
    @Test
    fun aFilledFormUnderSettingsIsAskedAboutBeforeAPasswordChangeLeaves() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree) { bridge.withHistory = true }
            show(harness)
            addPersonForm("03/04/1901")
            openSettings()
            press("Change password")
            assertTrue(harness.bridge.warnsOnLeave)
            press("Back")
            press("Cancel")
            assertFalse(harness.bridge.warnsOnLeave, "nothing left to lose")
        }
        runComposeUiTest {
            val harness = AppHarness(tree) { bridge.withHistory = true }
            show(harness)
            press("My trees")
            assertFalse(harness.bridge.warnsOnLeave)
            onNode(hasSetTextAction() and hasContentDescription("Tree name")).performTextInput("Varona")
            openSettings()
            press("Change password")
            assertTrue(harness.bridge.warnsOnLeave)
        }
    }

    /** PR #107 review: someone else signed in at Keycloak meanwhile; both accounts are drawn in the same place. */
    @Test
    fun onlyTheSameAccountFindsItsDraftAfterAPasswordChange() = inLocale("en-US") {
        for (sameAccount in listOf(true, false)) runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness)
            press("My trees")
            onNode(hasSetTextAction() and hasContentDescription("Tree name")).performTextInput("Secret draft")
            openSettings()
            press("Change password")
            runOnIdle {
                if (sameAccount) {
                    harness.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
                } else {
                    harness.account = AccountDto("other", "other@example.com", "Other", "en")
                    harness.signIn("other")
                }
            }
            waitForIdle()
            if (sameAccount) press("Back")
            onNode(hasSetTextAction() and hasContentDescription("Tree name")).assertIsDisplayed()
            onAllNodesWithText("Secret draft").assertCountEquals(if (sameAccount) 1 else 0)
        }
    }

    @Test
    fun tryingAgainFromSettingsReadsOnlyTheAccountAndKeepsTheFormUnderIt() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree) { accountSavedAt = 0 }
            show(harness)
            addPersonForm("03/04/1901")
            openSettings()
            val gate = CompletableDeferred<Unit>()
            harness.graphGate = gate
            // The server answers with an error first, then as usual.
            harness.accountFailure = ApiFailure.SERVER
            press("Try again")
            onNodeWithText("Date format").assertExists()
            harness.accountFailure = null
            harness.accountSavedAt = null
            press("Try again")
            onNodeWithText("Try again").assertDoesNotExist()
            gate.complete(Unit)
            waitForIdle()
            press("Back")
            onNode(hasSetTextAction() and hasText("Rosa")).assertExists()
            onNode(hasSetTextAction() and hasText("03/04/1901")).assertExists()
        }
    }

    @Test
    fun aFormatThatCouldntBeSavedLeavesAnUnreadableDateUnreadable() = inLocale("en-US") {
        for (fails in listOf(true, false)) runComposeUiTest {
            val harness = AppHarness(tree)
            show(harness)
            addPersonForm("23/04/1901")
            fun wrong() = onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Error)).fetchSemanticsNodes().size
            assertEquals(1, wrong(), "a day/month date can't be read as month/day")
            openSettings()
            val gate = CompletableDeferred<Unit>()
            harness.dateFormatGate = gate
            if (fails) harness.dateFormatFailure = ApiFailure.UNAVAILABLE
            press("Day/month/year · for example 12/03/1901")
            press("Back")
            assertEquals(1, wrong(), "not accepted while the format may still be taken back")
            gate.complete(Unit)
            waitForIdle()
            onNode(hasSetTextAction() and hasText("23/04/1901")).assertExists()
            assertEquals(if (fails) 1 else 0, wrong())
        }
    }

    /** Both dates of a form are read again in the same frame: neither may undo the other. */
    @Test
    fun bothDatesOfAFormAreReadAgainWhenTheFormatIsSaved() = inLocale("en-US") {
        fun ComposeUiTest.type(label: String, text: String) {
            onNode(hasSetTextAction() and hasText(label, substring = true)).performScrollTo().performTextInput(text)
            waitForIdle()
        }
        fun ComposeUiTest.wrong() =
            onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Error)).fetchSemanticsNodes().size
        fun ComposeUiTest.saveDayFirst(harness: AppHarness, delayed: Boolean) {
            assertEquals(2, wrong(), "day/month dates can't be read as month/day")
            openSettings()
            val gate = CompletableDeferred<Unit>()
            if (delayed) harness.dateFormatGate = gate
            press("Day/month/year · for example 12/03/1901")
            press("Back")
            gate.complete(Unit)
            waitForIdle()
            assertEquals(0, wrong())
        }
        for (delayed in listOf(false, true)) {
            // A new person in the relationship editor.
            runComposeUiTest {
                val harness = AppHarness(tree)
                show(harness)
                harness.controller.openRelationshipEditor(EditorStart.NewPersonAs("ana", RelationshipKind.PARTNERS))
                waitForIdle()
                fun form() = assertNotNull(harness.controller.state.value.editor?.view as? EditorView.NewPerson)
                harness.controller.editRelationship(EditorAction.SetNewPerson { it.copy(givenNames = "Rosa", isLiving = false) })
                waitForIdle()
                type("Birth date", "23/04/1901")
                type("Death date", "25/06/1981")
                saveDayFirst(harness, delayed)
                assertEquals("1901-04-23", form().fields.birthDate.iso)
                assertEquals("1981-06-25", form().fields.deathDate.iso)
                assertEquals("Rosa", form().fields.givenNames)
                press("Save person")
                assertNull(harness.controller.state.value.editor?.error)
                assertEquals(listOf<Pair<String?, String?>>("1901-04-23" to "1981-06-25"), harness.peopleCreated.map { it.birthDate to it.deathDate })
            }
            // A partnership's start and end.
            runComposeUiTest {
                val harness = AppHarness(tree)
                show(harness)
                harness.controller.openRelationshipEditor(EditorStart.Shortcut("child1", RelationshipKind.PARTNERS))
                harness.controller.editRelationship(EditorAction.OpenSearch(PersonSlot.SECOND))
                harness.controller.editRelationship(EditorAction.ChoosePerson(PersonSlot.SECOND, "child2"))
                harness.controller.editRelationship(EditorAction.SetEnded(true))
                waitForIdle()
                type("Start date", "23/04/1901")
                type("End date", "25/06/1981")
                saveDayFirst(harness, delayed)
                val fields = assertNotNull(harness.controller.state.value.editor).partnership
                assertEquals("1901-04-23" to "1981-06-25", fields.startDate.iso to fields.endDate.iso)
            }
        }
    }

    /** When a date's field is off the screen while a new format is chosen or saved. */
    private enum class Away { LEFT_BEFORE, LEFT_WHILE_SAVING, BACK_WHILE_SAVING, DEATH_HIDDEN, PHONE_TURNED }

    private fun datesAway(away: Away, birth: String, death: String, sent: Pair<String, String>, shown: Pair<String, String>) = runComposeUiTest {
        val harness = AppHarness(tree)
        val controller = harness.controller
        var width by mutableStateOf(1280)
        setContent { Box(Modifier.size(width.dp, 800.dp)) { FamilyTreeApp(controller) } }
        waitForIdle()
        fun type(label: String, text: String) {
            onNode(hasSetTextAction() and hasText(label, substring = true)).performScrollTo().performTextInput(text)
            waitForIdle()
        }
        fun living(value: Boolean) {
            controller.editRelationship(EditorAction.SetNewPerson { it.copy(isLiving = value) })
            waitForIdle()
        }
        fun leave() {
            controller.editorBack()
            waitForIdle()
            onNodeWithText("Save person").assertDoesNotExist()
        }
        fun reopen() {
            controller.editRelationship(EditorAction.OpenNewPerson(PersonSlot.SECOND))
            waitForIdle()
        }
        controller.openRelationshipEditor(EditorStart.NewPersonAs("ana", RelationshipKind.PARTNERS))
        controller.editRelationship(EditorAction.SetNewPerson { it.copy(givenNames = "Rosa", isLiving = false) })
        waitForIdle()
        type("Birth date", birth)
        type("Death date", death)
        if (away == Away.LEFT_BEFORE) leave()
        if (away == Away.DEATH_HIDDEN) living(true)
        openSettings()
        // The editor becomes a sheet, which is left out under Settings.
        if (away == Away.PHONE_TURNED) width = 400
        waitForIdle()
        val gate = CompletableDeferred<Unit>()
        if (away == Away.LEFT_WHILE_SAVING || away == Away.BACK_WHILE_SAVING) harness.dateFormatGate = gate
        press("Day/month/year · for example 12/03/1901")
        press("Back")
        if (away == Away.LEFT_WHILE_SAVING || away == Away.BACK_WHILE_SAVING) leave()
        if (away == Away.BACK_WHILE_SAVING) reopen()
        gate.complete(Unit)
        waitForIdle()
        if (away == Away.LEFT_BEFORE || away == Away.LEFT_WHILE_SAVING) reopen()
        if (away == Away.DEATH_HIDDEN) living(false)
        onNode(hasSetTextAction() and hasText(shown.first)).assertExists("$away: birth")
        onNode(hasSetTextAction() and hasText(shown.second)).assertExists("$away: death")
        press("Save person")
        assertEquals(listOf<Pair<String?, String?>>(sent), harness.peopleCreated.map { it.birthDate to it.deathDate }, "$away")
    }

    @Test
    fun unreadableDatesAreReadAgainWhenTheirFieldsComeBack() = inLocale("en-US") {
        for (away in Away.entries) datesAway(away, "23/04/1901", "25/06/1981", "1901-04-23" to "1981-06-25", "23/04/1901" to "25/06/1981")
    }

    @Test
    fun readableDatesKeepTheirDayWhenTheirFieldsComeBack() = inLocale("en-US") {
        for (away in Away.entries) datesAway(away, "03/04/1901", "05/06/1981", "1901-03-04" to "1981-05-06", "04/03/1901" to "06/05/1981")
    }

    @Test
    fun theKeyboardStaysInTheMenuWhileItIsOpen() = inLocale("en-US") {
        for (overSettings in listOf(false, true)) runComposeUiTest {
            show(AppHarness(tree))
            if (overSettings) openSettings()
            press("Account")
            val settings = onNode(hasText("Settings") and androidx.compose.ui.test.hasClickAction())
            settings.assertIsFocused()
            key(Key.Tab)
            onNodeWithText("Sign out").assertIsFocused()
            key(Key.Tab)
            settings.assertIsFocused()
            onRoot().performKeyInput { keyDown(Key.ShiftLeft); pressKey(Key.Tab); keyUp(Key.ShiftLeft) }
            waitForIdle()
            onNodeWithText("Sign out").assertIsFocused()
            key(Key.DirectionDown)
            settings.assertIsFocused()
            key(Key.Enter)
            onNodeWithText("Sign out").assertDoesNotExist()
            onNodeWithText("Date format").assertExists()
        }
    }

    @Test
    fun aLongEmailOrLargeTextNeverTakesAccountsRoomInTheHeader() = inLocale("en-US") {
        val long = AccountDto("owner", "maria.fernandez.de.cordoba.y.garcia.romero@example.com", "María", "en")
        for (width in listOf(600, 640)) for (large in listOf(false, true)) runComposeUiTest {
            val harness = AppHarness(tree) { account = long }
            if (large) showLarge(harness, width, 600) else show(harness, width, 600)
            onNodeWithText("Account").assertIsDisplayed()
            press("Account")
            onNodeWithText("Settings").assertIsDisplayed()
            onNodeWithText("Sign out").assertIsDisplayed()
        }
    }

    @Test
    fun aFailedAccountCanBeTriedAgainWithLargeTextInAShortWindow() = inLocale("en-US") {
        for (width in listOf(640, 800)) runComposeUiTest {
            val harness = AppHarness(tree) { accountFailure = ApiFailure.UNAVAILABLE }
            showLarge(harness, width, 360)
            press("Account")
            press("Settings")
            onNodeWithText("Try again").performScrollTo().assertIsDisplayed()
            harness.accountFailure = null
            press("Try again")
            onNodeWithText("Date format").assertExists()
        }
    }

    @Test
    fun aLateSaveErrorLeavesRoomForTheMenuWithLargeText() = inLocale("en-US") {
        for ((width, height) in listOf(360 to 640, 400 to 720)) runComposeUiTest {
            val harness = AppHarness(tree) { accountSavedAt = 0 } // the offline notice above it too
            showLarge(harness, width, height)
            openSettings()
            val gate = CompletableDeferred<Unit>()
            harness.dateFormatGate = gate
            harness.dateFormatFailure = ApiFailure.UNAVAILABLE
            onNodeWithText("Day/month/year", substring = true).performScrollTo().performClick()
            waitForIdle()
            press("Back")
            gate.complete(Unit)
            waitForIdle()
            val message = onNodeWithText("couldn’t be saved", substring = true).fetchSemanticsNode()
            assertTrue(message.size.width > width / 2, "$width: ${message.size}")
            onNodeWithText("Dismiss").performScrollTo().assertIsDisplayed()
            press("Account")
            onNodeWithText("Sign out").assertIsDisplayed()
        }
    }

    @Test
    fun theOutsideMessageDoesntTakeTheFocusFromAccountWhenTheMenuCloses() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            harness.controller.navigate(Route.Tree(TREE_ID, com.moxietech.family_tree.navigation.TreeViewKind.ANCESTORS, "ana"))
            harness.controller.navigate(Route.Tree(TREE_ID, com.moxietech.family_tree.navigation.TreeViewKind.BLOODLINE, "luis"))
            show(harness)
            harness.controller.findPerson("ana")
            waitForIdle()
            onNodeWithText("Show in whole tree").assertIsFocused()
            press("Account")
            key(Key.Escape)
            onNodeWithText("Account").assertIsFocused()
        }
    }
}
