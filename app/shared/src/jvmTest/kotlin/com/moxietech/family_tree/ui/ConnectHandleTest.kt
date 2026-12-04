package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * FT-116: the connection handles of a wider pointer layout. A handle shows on the selected,
 * hovered or focused card and is a named button for the keyboard and screen readers; dragging
 * it draws a preview and drops on a person, a family or empty canvas (nothing on the source
 * itself); and the source card takes the focus back when a flow closes.
 */
@OptIn(ExperimentalTestApi::class)
class ConnectHandleTest {

    init {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val config = LayoutConfig()
    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
    private val unions = listOf(union("AL", "ana", "luis", "sofia"))
    private val people: Map<String, PersonDto> =
        listOf("ana", "luis", "sofia", "elena").associateWith { person(it, given = it.replaceFirstChar(Char::uppercase)) } +
            ("hidden" to placeholder("hidden"))
    private val layout = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), unions), config)
    private val opened = mutableListOf<String>()
    private val drops = mutableListOf<Pair<String, CanvasTarget?>>()
    private val handles = ConnectHandles(open = { opened += it }, drop = { source, target -> drops += source to target })

    private fun handleLabel(name: String) = "Connect $name to someone: drag to a person or a family, or press to choose"

    private fun place(id: String) = layout.people.single { it.personId == id }

    /** The handle's centre: its card's top-right corner, inset by one handle width. */
    private fun handleAt(id: String) = place(id).let { (it.x + config.cardWidth - 24f) to it.y }

    private fun cardCenter(id: String) = place(id).let { (it.x + config.cardWidth / 2) to (it.y + config.cardHeight / 2) }

    private fun androidx.compose.ui.test.ComposeUiTest.canvas(
        selectedId: String? = null,
        connect: ConnectHandles? = handles,
        viewport: TreeViewport = TreeViewport(),
    ) = setContent {
        // Taller than the layout, so there is empty canvas below the cards to drop on.
        Box(Modifier.size((layout.width + 40).dp, (layout.height + 200).dp)) {
            TreeCanvas(
                layout = layout,
                people = people,
                viewer = viewer,
                selectedId = selectedId,
                rootId = null,
                onSelect = {},
                config = config,
                viewport = viewport,
                labels = FamilyLabels(unions.associateBy { it.id }),
                connect = connect,
            )
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.drag(from: Pair<Float, Float>, to: Pair<Float, Float>) =
        onRoot().performTouchInput {
            down(Offset(from.first.dp.toPx(), from.second.dp.toPx()))
            val steps = 12
            for (i in 1..steps) {
                val x = from.first + (to.first - from.first) * i / steps
                val y = from.second + (to.second - from.second) * i / steps
                moveTo(Offset(x.dp.toPx(), y.dp.toPx()))
            }
            up()
        }

    @Test
    fun theSelectedCardsHandleIsANamedButtonThatOpensConnectTo() = runComposeUiTest {
        canvas(selectedId = "ana")
        onAllNodesWithContentDescription("Connect", substring = true).assertCountEquals(1)
        onNodeWithContentDescription(handleLabel("Ana")).performClick()
        assertEquals(listOf("ana"), opened)
        assertTrue(drops.isEmpty())
    }

    @Test
    fun hoveringACardShowsItsHandle() = runComposeUiTest {
        canvas()
        onAllNodesWithContentDescription("Connect", substring = true).assertCountEquals(0)
        val (x, y) = cardCenter("elena")
        onRoot().performMouseInput { moveTo(Offset(x.dp.toPx(), y.dp.toPx())) }
        onNodeWithContentDescription(handleLabel("Elena")).assertExists()
    }

    @Test
    fun noHandlesWithoutEditingOrOnAHiddenPerson() = runComposeUiTest {
        canvas(selectedId = "hidden")
        onAllNodesWithContentDescription("Connect", substring = true).assertCountEquals(0)
    }

    @Test
    fun noHandlesWhenConnectingIsntOffered() = runComposeUiTest {
        canvas(selectedId = "ana", connect = null)
        onAllNodesWithContentDescription("Connect", substring = true).assertCountEquals(0)
    }

    @Test
    fun draggingToAnotherPersonDropsOnThem() = runComposeUiTest {
        canvas(selectedId = "elena")
        drag(handleAt("elena"), cardCenter("sofia"))
        waitForIdle()
        assertEquals(listOf<Pair<String, CanvasTarget?>>("elena" to CanvasTarget.Person("sofia")), drops)
        assertTrue(opened.isEmpty(), "a drag is not a press")
    }

    @Test
    fun draggingToAFamilyDropsOnTheFamily() = runComposeUiTest {
        canvas(selectedId = "elena")
        val dot = layout.families.single { it.unionId == "AL" }
        drag(handleAt("elena"), dot.junctionX to dot.junctionY)
        waitForIdle()
        assertEquals(listOf<Pair<String, CanvasTarget?>>("elena" to CanvasTarget.Family("AL")), drops)
    }

    @Test
    fun draggingToEmptyCanvasOffersANewPerson() = runComposeUiTest {
        canvas(selectedId = "elena")
        drag(handleAt("elena"), 20f to layout.height + 150f)
        waitForIdle()
        assertEquals(listOf<Pair<String, CanvasTarget?>>("elena" to null), drops)
    }

    @Test
    fun droppingBackOnTheSourceDoesNothing() = runComposeUiTest {
        canvas(selectedId = "elena")
        drag(handleAt("elena"), cardCenter("elena"))
        waitForIdle()
        assertTrue(drops.isEmpty(), "$drops")
        assertTrue(opened.isEmpty())
    }

    @Test
    fun aDragShowsTheDropHintWhileItLasts() = runComposeUiTest {
        canvas(selectedId = "elena")
        val (fx, fy) = handleAt("elena")
        val (tx, ty) = cardCenter("sofia")
        onRoot().performTouchInput {
            down(Offset(fx.dp.toPx(), fy.dp.toPx()))
            moveTo(Offset(((fx + tx) / 2).dp.toPx(), ((fy + ty) / 2).dp.toPx()))
            moveTo(Offset(tx.dp.toPx(), ty.dp.toPx()))
        }
        onNodeWithText("Drop on a person or a family to connect, or on empty space to add a new person.").assertExists()
        onRoot().performTouchInput { up() }
        onNodeWithText("Drop on a person or a family to connect", substring = true).assertDoesNotExist()
    }

    @Test
    fun theSourceCardTakesTheFocusBackWhenAFlowCloses() = runComposeUiTest {
        val viewport = TreeViewport()
        canvas(viewport = viewport)
        viewport.returnFocusTo = "elena"
        waitForIdle()
        onNodeWithText("Elena").assertIsFocused()
        assertEquals(null, viewport.returnFocusTo, "asked once")
    }
}
