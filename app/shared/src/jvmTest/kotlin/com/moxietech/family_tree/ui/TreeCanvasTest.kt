package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.person
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.CanvasHit
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeHitIndex
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * FT-115 review: the rendered canvas. A tap on a family dot or a child's line goes through the
 * hit index, so overlapping targets ask "Which one?" (the topmost target never takes it);
 * keyboard and screen-reader activation picks the focused target; and a selected family off
 * screen is scrolled into view on both axes.
 */
@OptIn(ExperimentalTestApi::class)
class TreeCanvasTest {

    init {
        // The labels below are the English resources, whatever the machine's language.
        java.util.Locale.setDefault(java.util.Locale.ENGLISH)
    }

    private val config = LayoutConfig()
    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("owner", "owner@example.com", "Owner", "en"))
    private val which = "Which one did you mean?"

    // ana + luis -> sofia (AL), ana + luis again (AL2), elena -> sofia adopted (E).
    private val al = union("AL", "ana", "luis", "sofia")
    private val al2 = union("AL2", "ana", "luis", type = "PARTNERS")
    private val e = union("E", "elena", null).copy(children = listOf(UnionChildDto("sofia", "ADOPTED")))
    private val unions = listOf(al, al2, e)
    private val people = listOf("ana", "luis", "elena", "sofia").associateWith { person(it, given = it.replaceFirstChar(Char::uppercase)) }
    private val layout = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), unions), config)

    private fun androidx.compose.ui.test.ComposeUiTest.canvas(
        layout: TreeLayout,
        unions: List<UnionDto>,
        people: Map<String, com.moxietech.family_tree.api.PersonDto>,
        targets: MutableList<CanvasTarget?>,
        selectedFamily: CanvasTarget? = null,
        viewport: TreeViewport = TreeViewport(),
        size: Pair<Int, Int> = (layout.width.toInt() + 40) to (layout.height.toInt() + 40),
    ) = setContent {
        Box(Modifier.size(size.first.dp, size.second.dp)) {
            TreeCanvas(
                layout = layout,
                people = people,
                viewer = viewer,
                selectedId = null,
                rootId = null,
                onSelect = {},
                config = config,
                viewport = viewport,
                labels = FamilyLabels(unions.associateBy { it.id }),
                selectedFamily = selectedFamily,
                onTarget = { targets += it },
            )
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.tapAt(x: Float, y: Float) =
        onRoot().performTouchInput { click(Offset(x.dp.toPx(), y.dp.toPx())) }

    @Test
    fun aNonBiologicalChildsLineIsDashedAndLabelled() = runComposeUiTest {
        // FT-121 (contract §4, S4/S5): Sofía's adoptive line from Elena is labelled; her birth line is not.
        canvas(layout, unions, people, mutableListOf())
        onNodeWithText("Adopted").assertExists()
        onNodeWithText("Biological").assertDoesNotExist()
        assertTrue(isDashedChildLine("ADOPTED") && isDashedChildLine("STEP") && isDashedChildLine("FOSTER"))
        assertTrue(!isDashedChildLine("BIRTH"), "birth lines stay solid")
    }

    @Test
    fun aChildsSeveralNonBiologicalFamiliesShareOneReadableLabel() = runComposeUiTest {
        // PR #67 review: Sofía, adopted by Elena and fostered by Carlos, gets one label naming both.
        val foster = union("C", "carlos", null).copy(children = listOf(UnionChildDto("sofia", "FOSTER")))
        val both = unions + foster
        val cast = people + ("carlos" to person("carlos", given = "Carlos"))
        val wide = TreeLayoutEngine.layout(GraphSlice(cast.keys.toList(), both), config)
        assertEquals(1, childLineLabels(wide).size, "one label per child")
        canvas(wide, both, cast, mutableListOf())
        onNodeWithText("Adopted · Foster").assertExists()
        onNodeWithText("Adopted").assertDoesNotExist()
    }

    @Test
    fun tappingARepeatedPartnershipsDotAsksWhichOne() = runComposeUiTest {
        val targets = mutableListOf<CanvasTarget?>()
        canvas(layout, unions, people, targets)
        val dot = layout.families.single { it.unionId == "AL" }
        tapAt(dot.junctionX, dot.junctionY)

        onNodeWithText(which).assertExists()
        assertTrue(targets.isEmpty(), "nothing is chosen for the user: $targets")
        onNodeWithText("Partnership", substring = true).performClick()
        assertEquals(listOf<CanvasTarget?>(CanvasTarget.Family("AL2")), targets)
    }

    @Test
    fun tappingAChildsOverlappingLinesAsksWhichOne() = runComposeUiTest {
        val targets = mutableListOf<CanvasTarget?>()
        canvas(layout, unions, people, targets)
        // The middle of the child's line from the couple, where it is drawn as a target.
        val line = layout.families.single { it.unionId == "AL" }.children.single().line
        val x = line.x1
        val y = maxOf(line.y1, line.y2) - 2
        assertIs<CanvasHit.Ambiguous>(TreeHitIndex(layout, config).at(x, y, 1f), "precondition: the lines overlap here")
        tapAt(x, y)

        onNodeWithText(which).assertExists()
        assertTrue(targets.isEmpty(), "nothing is chosen for the user: $targets")
    }

    @Test
    fun theKeyboardAndScreenReadersPickTheFocusedTargetDirectly() = runComposeUiTest {
        val targets = mutableListOf<CanvasTarget?>()
        canvas(layout, unions, people, targets)
        onAllNodesWithContentDescription("Family of Ana and Luis: Partnership", substring = true)[0]
            .performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf<CanvasTarget?>(CanvasTarget.Family("AL2")), targets)
        onNodeWithText(which).assertDoesNotExist()
    }

    @Test
    fun aSelectedFamilyOffScreenIsScrolledIntoViewOnBothAxes() = runComposeUiTest {
        // Ten generations of four couples: wider and taller than a 300 × 200 window.
        val bigUnions = ArrayList<UnionDto>()
        val ids = ArrayList<String>()
        for (g in 0 until 10) for (c in 0 until 4) {
            ids += "p$g-${2 * c}"
            ids += "p$g-${2 * c + 1}"
            if (g < 9) bigUnions += union("u$g-$c", "p$g-${2 * c}", "p$g-${2 * c + 1}", "p${g + 1}-${2 * c}")
        }
        val big = TreeLayoutEngine.layout(GraphSlice(ids, bigUnions), config)
        val far = big.families.maxBy { it.junctionX + it.junctionY }
        val viewport = TreeViewport()
        canvas(
            big, bigUnions, ids.associateWith { person(it) }, mutableListOf(),
            selectedFamily = CanvasTarget.Family(far.unionId), viewport = viewport, size = 300 to 200,
        )
        waitForIdle()

        val density = this.density
        fun px(v: Float) = with(density) { v.dp.toPx() }
        fun visible(scroll: androidx.compose.foundation.ScrollState, at: Float) =
            px(at) >= scroll.value && px(at) <= scroll.value + scroll.viewportSize
        assertTrue(viewport.horizontal.value > 0 && viewport.vertical.value > 0, "scrolled on both axes: ${viewport.horizontal.value}, ${viewport.vertical.value}")
        assertTrue(visible(viewport.horizontal, far.junctionX), "the family is in view horizontally")
        assertTrue(visible(viewport.vertical, far.junctionY), "the family is in view vertically")
    }
}
