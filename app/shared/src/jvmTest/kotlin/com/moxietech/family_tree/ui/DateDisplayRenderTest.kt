package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.union
import java.util.Locale
import kotlin.test.Test

/** FT-140: stored ISO dates are shown in the app's language, never as stored. */
@OptIn(ExperimentalTestApi::class)
class DateDisplayRenderTest {

    private val dated = union("U", "ana", "luis").copy(
        startDate = GedcomDateDto("1890~", "1888-01-01", "1892-12-31"),
        endDate = GedcomDateDto("1901-03-12", "1901-03-12", "1901-03-12"),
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
    fun datesReadAsWordsInEnglish() = inLocale("en") {
        runComposeUiTest {
            setContent {
                Column {
                    Text(familyDetail(dated))
                    Text(shownDate("[1880..1885]")!!)
                    Text(shownDate("1880/..")!!)
                }
            }
            onNodeWithText("Marriage · about 1890–12 Mar 1901").assertExists()
            onNodeWithText("between 1880 and 1885").assertExists()
            onNodeWithText("from 1880").assertExists()
            listOf("1890~", "[1880", "1880/..", "1901-03-12").forEach { onAllNodesWithText(it, substring = true).assertCountEquals(0) }
        }
    }

    @Test
    fun datesReadAsWordsInSpanish() = inLocale("es") {
        runComposeUiTest {
            setContent {
                Column {
                    Text(shownDate("1890~")!!)
                    Text(shownDate("1901-01-12")!!)
                    Text(shownDate("[1880..1885]")!!)
                }
            }
            onNodeWithText("hacia 1890").assertExists()
            onNodeWithText("12 ene 1901").assertExists()
            onNodeWithText("entre 1880 y 1885").assertExists()
        }
    }
}
