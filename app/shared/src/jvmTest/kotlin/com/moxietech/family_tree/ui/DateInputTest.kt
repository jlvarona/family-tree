package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.state.DateFieldValue
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.editor_start_date
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * FT-131: the date input, typed in the person's format and the app's language or picked on its
 * calendar, never changing a date's meaning: tidied only on leaving the field, an impossible
 * day refused in words, the calendar keeping uncertainty.
 */
@OptIn(ExperimentalTestApi::class)
class DateInputTest {

    private var value by mutableStateOf(DateFieldValue())
    private var format by mutableStateOf(DateFormat.DAY_MONTH_YEAR)

    private fun inLocale(tag: String, block: () -> Unit) {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
        try {
            block()
        } finally {
            Locale.setDefault(before)
        }
    }

    private fun ComposeUiTest.field(start: DateFieldValue = DateFieldValue()) {
        value = start
        setContent {
            CompositionLocalProvider(LocalDateFormat provides format) {
                Column {
                    DateInput(Res.string.editor_start_date, value, onChange = { value = it })
                    // Somewhere else to move the focus to.
                    TextButton(onClick = {}) { Text("Elsewhere") }
                }
            }
        }
    }

    private fun ComposeUiTest.type(text: String) {
        onNode(hasSetTextAction()).performTextClearance()
        onNode(hasSetTextAction()).performTextInput(text)
        waitForIdle()
    }

    @Test
    fun aDateTypedInTheFormatIsReadAndTidiedOnlyWhenTheFieldIsLeft() = inLocale("en") {
        runComposeUiTest {
            field()
            onNode(hasSetTextAction()).performClick()
            type("1/3/1901")
            assertEquals("1901-03-01", value.iso)
            onNode(hasSetTextAction()).assertTextContains("1/3/1901", substring = true) // not rewritten while typing
            onNodeWithText("Elsewhere").performClick()
            waitForIdle()
            onNode(hasSetTextAction()).assertTextContains("01/03/1901", substring = true)
            assertEquals("1901-03-01", value.iso)
        }
    }

    @Test
    fun aDayThatDoesntExistIsRefusedInWordsAndNeverSwapped() = inLocale("en") {
        runComposeUiTest {
            format = DateFormat.MONTH_DAY_YEAR
            field()
            onNode(hasSetTextAction()).performClick()
            type("13/03/1901")
            assertNull(value.iso, "never read as 13 March")
            onNodeWithText("That day doesn’t exist. Check the day and the month.").assertExists()
            type("sometime")
            onNodeWithText("This date can’t be read", substring = true).assertExists()
            type("between 1885 and 1880")
            onNodeWithText("The first date is after the second.").assertExists()
        }
    }

    @Test
    fun aFormatChangeRedrawsTheDateWithoutChangingIt() = inLocale("en") {
        runComposeUiTest {
            field(DateFieldValue.stored("1901-03-12"))
            onNode(hasSetTextAction()).assertTextContains("12/03/1901", substring = true)
            format = DateFormat.MONTH_DAY_YEAR
            waitForIdle()
            onNode(hasSetTextAction()).assertTextContains("03/12/1901", substring = true)
            format = DateFormat.MONTH_NAME
            waitForIdle()
            onNode(hasSetTextAction()).assertTextContains("12 Mar 1901", substring = true)
            assertEquals("1901-03-12", value.iso)
        }
    }

    @Test
    fun uncertaintyIsTypedInTheAppsLanguage() = inLocale("es") {
        runComposeUiTest {
            field()
            onNode(hasSetTextAction()).performClick()
            type("hacia 1890")
            assertEquals("1890~", value.iso)
            type("de 1880 a 1885")
            assertEquals("1880/1885", value.iso)
            type("entre 1880 y 1885")
            assertEquals("[1880..1885]", value.iso)
        }
    }

    @Test
    fun theCalendarPicksADayAndKeepsTheQualifier() = inLocale("en") {
        runComposeUiTest {
            // "about Mar 1901": the calendar opens on March 1901 with no day chosen.
            field(DateFieldValue.stored("1901-03~"))
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNodeWithText("Tuesday, March 12, 1901").performClick() // each day is a button named in full
            waitForIdle()
            assertEquals("1901-03-12~", value.iso, "still about")
            onNode(hasSetTextAction()).assertTextContains("about 12/03/1901", substring = true)
        }
    }

    @Test
    fun rangesAndPeriodsAreTypedNotPicked() = inLocale("en") {
        runComposeUiTest {
            field(DateFieldValue.stored("[1880..1885]"))
            onNodeWithText("Calendar").assertIsNotEnabled()
            onNodeWithText("Ranges and periods are typed", substring = true).assertExists()
        }
    }
    // --- PR #54 review ---------------------------------------------------------------------

    @Test
    fun aYearTypedWhileTheCalendarIsOpenMovesItThere() = inLocale("en") {
        runComposeUiTest {
            field(DateFieldValue.stored("1901-03"))
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNodeWithText("March 1901").assertExists()
            onNode(hasSetTextAction() and hasText("03/1901", substring = true)).performClick()
            onNode(hasSetTextAction() and hasText("03/1901", substring = true)).performTextClearance()
            onNode(hasSetTextAction() and hasText("Start date", substring = true)).performTextInput("1800")
            waitForIdle()
            onNodeWithText("January 1800").assertExists() // a year alone: its January, no day chosen
            assertEquals("1800", value.iso)
            onNodeWithText("Wednesday, January 15, 1800").performClick()
            waitForIdle()
            assertEquals("1800-01-15", value.iso, "the picked day is in the typed year")
        }
    }

    @Test
    fun aYearCanBeTypedInTheCalendar() = inLocale("en") {
        runComposeUiTest {
            field(DateFieldValue.stored("1901-03"))
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNode(hasSetTextAction() and hasText("Go to year", substring = true)).performTextInput("1750")
            waitForIdle()
            onNodeWithText("March 1750").assertExists()
            onNodeWithText("Tuesday, March 10, 1750").performClick()
            waitForIdle()
            assertEquals("1750-03-10", value.iso)
        }
    }
    @Test
    fun clearingTheFieldClearsTheCalendarSoTheSameDayCanBePickedAgain() = inLocale("en") {
        runComposeUiTest {
            field(DateFieldValue.stored("1901-03-12"))
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNode(hasSetTextAction() and hasText("12/03/1901", substring = true)).performTextClearance()
            waitForIdle()
            assertNull(value.iso)
            onNodeWithText("Tuesday, March 12, 1901").performClick()
            waitForIdle()
            assertEquals("1901-03-12", value.iso, "picked again after clearing")
            onNode(hasSetTextAction()).assertTextContains("12/03/1901", substring = true)
        }
    }

    @Test
    fun anUnreadableFieldAlsoClearsTheCalendarSelection() = inLocale("en") {
        runComposeUiTest {
            field(DateFieldValue.stored("1901-03-12"))
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNode(hasSetTextAction() and hasText("12/03/1901", substring = true)).performTextClearance()
            onNode(hasSetTextAction() and hasText("Start date", substring = true)).performTextInput("sometime")
            waitForIdle()
            onNodeWithText("Tuesday, March 12, 1901").performClick()
            waitForIdle()
            assertEquals("1901-03-12", value.iso)
        }
    }

    // --- FT-144: typed dates and the calendar on the same day and month --------------------

    @Test
    fun theReportedDateStaysMarchThirteenthThroughTheCalendar() = inLocale("en") {
        runComposeUiTest {
            format = DateFormat.MONTH_DAY_YEAR
            field()
            onNode(hasSetTextAction()).performClick()
            type("03/13/1971")
            assertEquals("1971-03-13", value.iso)
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNodeWithText("March 1971").assertExists()
            onNodeWithText("Saturday, March 13, 1971", substring = true).assertIsSelected()
            assertEquals("1971-03-13", value.iso, "opening the calendar changes nothing")
            onNodeWithText("Calendar").performClick() // closed again
            waitForIdle()
            onNodeWithText("Elsewhere").performClick()
            waitForIdle()
            onNode(hasSetTextAction()).assertTextContains("03/13/1971", substring = true)
            assertEquals("1971-03-13", value.iso)
            onNodeWithText("Calendar").performClick() // reopened after the field was tidied
            waitForIdle()
            onNodeWithText("March 1971").assertExists()
            onNodeWithText("Saturday, March 13, 1971", substring = true).assertIsSelected()
            assertEquals("1971-03-13", value.iso)
        }
    }

    @Test
    fun typingKeyByKeyWhileTheCalendarIsOpenEndsOnTheTypedDay() = inLocale("en") {
        runComposeUiTest {
            format = DateFormat.MONTH_DAY_YEAR
            field()
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            "03/13/1971".forEach { key ->
                onNode(hasSetTextAction() and hasText("Start date", substring = true)).performTextInput(key.toString())
                waitForIdle()
            }
            assertEquals("1971-03-13", value.iso)
            onNodeWithText("March 1971").assertExists()
            onNodeWithText("Saturday, March 13, 1971", substring = true).assertIsSelected()
        }
    }

    @Test
    fun boundaryDaysAreShownAndPickedAsThemselves() = inLocale("en") {
        runComposeUiTest {
            format = DateFormat.MONTH_DAY_YEAR
            field()
            for ((typed, iso, month, dayName) in listOf(
                listOf("01/01/1971", "1971-01-01", "January 1971", "Friday, January 1, 1971"),
                listOf("12/31/1969", "1969-12-31", "December 1969", "Wednesday, December 31, 1969"),
                listOf("02/29/1968", "1968-02-29", "February 1968", "Thursday, February 29, 1968"),
            )) {
                value = DateFieldValue()
                waitForIdle()
                onNode(hasSetTextAction() and hasText("Start date", substring = true)).performTextInput(typed)
                waitForIdle()
                assertEquals(iso, value.iso)
                onNodeWithText("Calendar").performClick()
                waitForIdle()
                onNodeWithText(month).assertExists()
                onNodeWithText(dayName, substring = true).assertIsSelected()
                onNodeWithText("Calendar").performClick() // closed, so the next one opens fresh
                waitForIdle()
            }
        }
    }

    @Test
    fun pickingAnotherDayWritesThatDayInTheTypedMonth() = inLocale("en") {
        runComposeUiTest {
            format = DateFormat.MONTH_DAY_YEAR
            field()
            onNode(hasSetTextAction()).performClick()
            type("03/13/1971")
            onNodeWithText("Calendar").performClick()
            waitForIdle()
            onNodeWithText("Wednesday, March 31, 1971").performClick()
            waitForIdle()
            assertEquals("1971-03-31", value.iso)
            onNode(hasSetTextAction()).assertTextContains("03/31/1971", substring = true)
        }
    }
}
