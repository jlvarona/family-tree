package com.moxietech.family_tree.ui

import kotlin.test.assertNull
import kotlin.test.assertNotNull
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.union
import com.moxietech.family_tree.state.valueOrNull
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FT-141: the account menu's date format, through the real app: each choice shows the sample
 * date written that way, a choice applies at once to dates on screen, and Sign out is there.
 */
@OptIn(ExperimentalTestApi::class)
class AccountPanelTest {

    private val tree = TreeGraphDto(
        TREE_ID,
        listOf(person("ana", "Ana"), person("luis", "Luis")),
        listOf(union("AL", "ana", "luis").copy(startDate = GedcomDateDto("1901-03-12", "1901-03-12", "1901-03-12"))),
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

    @Test
    fun choosingAFormatRewritesTheDatesOnScreenAtOnce() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
            harness.controller.selectFamily(com.moxietech.family_tree.tree.CanvasTarget.Family("AL"))
            waitForIdle()
            // Automatic in en-US: month/day/year.
            onNodeWithText("03/12/1901–", substring = true).assertExists()

            onNodeWithText("Account").performClick()
            waitForIdle()
            onNodeWithText("Automatic, from your language and region · for example 03/12/1901").assertIsSelected()
            onNodeWithText("Day/month/year · for example 12/03/1901").assertExists()
            onNodeWithText("Year-month-day · for example 1901-03-12").assertExists()
            onNodeWithText("Sign out").assertExists()

            onNodeWithText("Month by name · for example 12 Mar 1901").performClick()
            waitForIdle()
            onNodeWithText("Month by name · for example 12 Mar 1901").assertIsSelected()
            onNodeWithText("12 Mar 1901–", substring = true).assertExists() // the family line, rewritten at once
            assertEquals("MONTH_NAME", harness.controller.state.value.account.valueOrNull?.dateFormat)
        }
    }

    @Test
    fun theAccountMenuIsInSpanishToo() = inLocale("es-ES") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
            waitForIdle()
            onNodeWithText("Cuenta").performClick()
            waitForIdle()
            onNodeWithText("Automático, según tu idioma y región · por ejemplo 12/03/1901").assertIsSelected()
            onNodeWithText("Mes con nombre · por ejemplo 12 mar 1901").assertExists()
        }
    }
    // --- PR #53 review ----------------------------------------------------------------------

    @Test
    fun atAShortHeightSignOutAndCloseStayOnScreenAndTheChoicesScroll() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            setContent { Box(Modifier.size(640.dp, 360.dp)) { FamilyTreeApp(harness.controller) } }
            waitForIdle()
            onNodeWithText("Account").performClick()
            waitForIdle()
            onNodeWithText("Sign out").assertIsDisplayed()
            onNodeWithText("Close").assertIsDisplayed()
            onNodeWithText("Month by name · for example 12 Mar 1901").performScrollTo().assertIsDisplayed()
            onNodeWithText("Sign out").assertIsDisplayed()
        }
    }

    @Test
    fun escapeClosesTheAccountPanelBeforeAnEditorUnderItAndFocusReturnsToAccount() = inLocale("en-US") {
        runComposeUiTest {
            val harness = AppHarness(tree)
            setContent { Box(Modifier.size(1280.dp, 800.dp)) { FamilyTreeApp(harness.controller) } }
            harness.controller.openRelationshipEditor(com.moxietech.family_tree.state.EditorStart.Shortcut("ana", com.moxietech.family_tree.state.RelationshipKind.PARTNERS))
            waitForIdle()
            onNodeWithText("Account").performClick()
            waitForIdle()
            onRoot().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithText("Date format").assertDoesNotExist()
            assertNotNull(harness.controller.state.value.editor, "the editor under the panel is untouched")
            onNodeWithText("Account").assertIsFocused()

            // Alone, too: Escape closes the panel, and a second Escape the editor.
            onNodeWithText("Account").performClick()
            waitForIdle()
            onRoot().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithText("Date format").assertDoesNotExist()
            onRoot().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            assertNull(harness.controller.state.value.editor)
        }
    }
}
