package com.moxietech.family_tree.ui

import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.childWith
import com.moxietech.family_tree.childOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertCountEquals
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
    private val e = union("E", "elena", null).copy(children = listOf(childOf("sofia", "ADOPTED", "elena")))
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
        fun link(vararg relations: Pair<String, ChildRelation>) = ChildLink(relations.toMap())
        assertTrue(listOf(ChildRelation.ADOPTED, ChildRelation.STEP, ChildRelation.FOSTER).all { isDashedChildLine(link("a" to it)) })
        assertTrue(!isDashedChildLine(link("a" to ChildRelation.BIRTH, "b" to ChildRelation.BIRTH)), "birth lines stay solid")
        assertTrue(!isDashedChildLine(link("a" to ChildRelation.BIRTH)), "FT-142: an unspecified parent keeps the line solid")
        assertTrue(isDashedChildLine(link("a" to ChildRelation.BIRTH, "b" to ChildRelation.STEP)), "any non-biological parent dashes it")
    }

    @Test
    fun aMixedLinkNamesTheParentOfEachNonBiologicalRelationship() = runComposeUiTest {
        // FT-142: Sofía is Ana's biological child and Luis's stepchild in their family.
        val mixed = unions.map { u ->
            if (u.id != "AL") u else u.copy(children = u.children.map { c -> if (c.childId == "sofia") childWith("sofia", "ana" to "BIRTH", "luis" to "STEP") else c })
        }
        val placed = TreeLayoutEngine.layout(GraphSlice(people.keys.toList(), mixed), config)
        canvas(placed, mixed, people, mutableListOf())
        onNodeWithText("Step (Luis)", substring = true).assertExists()
    }

    @Test
    fun aChildsSeveralNonBiologicalFamiliesShareOneReadableLabel() = runComposeUiTest {
        // PR #67 review: Sofía, adopted by Elena and fostered by Carlos, gets one label naming both.
        val foster = union("C", "carlos", null).copy(children = listOf(childOf("sofia", "FOSTER", "carlos")))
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
        // FT-150: the scrolled content starts with the room around the tree.
        fun visible(scroll: androidx.compose.foundation.ScrollState, room: Int, at: Float) =
            room + px(at) >= scroll.value && room + px(at) <= scroll.value + scroll.viewportSize
        assertTrue(viewport.horizontal.value > viewport.room.x && viewport.vertical.value > viewport.room.y, "scrolled on both axes: ${viewport.horizontal.value}, ${viewport.vertical.value}")
        assertTrue(visible(viewport.horizontal, viewport.room.x, far.junctionX), "the family is in view horizontally")
        assertTrue(visible(viewport.vertical, viewport.room.y, far.junctionY), "the family is in view vertically")
    }

    // FT-147: Ana and Pedro divorced, Ana and Luis married since; Elena's partnership with a
    // hidden person; and Ana and Luis's earlier partnership recorded only by its end date.
    private val ended = union("AP", "ana", "pedro", "sofia").copy(endReason = "DIVORCE")
    private val current = union("AL", "ana", "luis", "sofia")
    private val dated = union("AL0", "ana", "luis", type = "PARTNERS").copy(endDate = com.moxietech.family_tree.api.GedcomDateDto("1990", null, null))
    private val withheld = union("EX", "elena", "xavier")
    private val statusUnions = listOf(ended, current, dated, withheld)
    private val statusPeople = listOf("ana", "pedro", "luis", "elena", "sofia").associateWith { person(it, given = it.replaceFirstChar(Char::uppercase)) } +
        ("xavier" to person("xavier", given = "Private").copy(redacted = true))
    private val statusLayout = TreeLayoutEngine.layout(GraphSlice(statusPeople.keys.toList(), statusUnions), config)

    @Test
    fun eachPartnershipNamesItsStatusInWords() = runComposeUiTest {
        canvas(statusLayout, statusUnions, statusPeople, mutableListOf())
        onAllNodesWithContentDescription("Family of Ana and Pedro: Marriage · Ended: divorce").assertCountEquals(1)
        onAllNodesWithContentDescription("Family of Ana and Luis: Marriage · Current").assertCountEquals(1)
        // An end date alone says "Ended"; a reason already does.
        onAllNodesWithContentDescription("Family of Ana and Luis: Partnership · ?–1990 · Ended").assertCountEquals(1)
        // A hidden partner's ending is never claimed either way.
        onAllNodesWithContentDescription("Family of Elena and Private: Marriage · Ending not shown").assertCountEquals(1)
        onAllNodesWithContentDescription("Ended: divorce · Ended", substring = true).assertCountEquals(0)
    }

    @Test
    fun theStatusIsNamedInSpanishToo() {
        val previous = java.util.Locale.getDefault()
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("es"))
        try {
            runComposeUiTest {
                canvas(statusLayout, statusUnions, statusPeople, mutableListOf())
                onAllNodesWithContentDescription("Actual", substring = true).assertCountEquals(1)
                onAllNodesWithContentDescription("Fin no visible", substring = true).assertCountEquals(1)
                onAllNodesWithContentDescription("Terminó", substring = true).assertCountEquals(2)
            }
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun anEndedPartnershipIsDottedAndItsChildLinesStaySolid() = runComposeUiTest {
        canvas(statusLayout, statusUnions, statusPeople, mutableListOf())
        val image = onRoot().captureToImage().toPixelMap()
        fun samples(s: com.moxietech.family_tree.tree.Segment, along: (Float) -> Pair<Float, Float>) =
            (0 until 40).map { i -> along(i / 40f) }.map { (x, y) -> image[(x * density.density).toInt(), (y * density.density).toInt()] }
        fun partnerLine(id: String) = statusLayout.families.single { it.unionId == id }.partnerLine!!
        // Each partner line on both sides of the couple's dot in the middle, clear of it.
        fun leftOf(s: com.moxietech.family_tree.tree.Segment): List<androidx.compose.ui.graphics.Color> {
            val half = (s.x2 - s.x1) / 2 - 9
            return samples(s) { t -> (s.x1 + 1 + t * half) to s.y1 } + samples(s) { t -> (s.x2 - 1 - t * half) to s.y1 }
        }
        // The canvas is drawn over white: a gap reads near white, a line in the connector grey.
        fun gap(c: androidx.compose.ui.graphics.Color) = c.red > 0.95f && c.green > 0.95f && c.blue > 0.95f
        val dottedLine = leftOf(partnerLine("AP"))
        val solidLine = leftOf(partnerLine("AL"))
        assertTrue(dottedLine.any(::gap), "an ended partnership has gaps between its dots")
        assertTrue(dottedLine.any { it.red < 0.7f }, "and dots")
        assertTrue(solidLine.none(::gap), "a current partnership is solid")
        val withheldLine = leftOf(partnerLine("EX"))
        assertTrue(withheldLine.none(::gap), "a withheld partnership is solid")
        assertTrue(withheldLine.first().red > solidLine.first().red, "but lighter than a current one")
        // The ended family's line to Sofía is descent, never dotted.
        val child = statusLayout.families.single { it.unionId == "AP" }.children.single().line
        val childLine = samples(child) { t -> child.x1 to (child.y1 + 2 + t * (child.y2 - child.y1 - 4)) }
        assertTrue(childLine.none(::gap), "the ended family's child line stays solid")
    }

    /** FT-147: colours along [s] on both sides of its middle (clear of the couple's dot), as drawn. */
    private fun androidx.compose.ui.test.ComposeUiTest.alongPartnerLine(s: com.moxietech.family_tree.tree.Segment): List<androidx.compose.ui.graphics.Color> {
        val image = onRoot().captureToImage().toPixelMap()
        val half = (s.x2 - s.x1) / 2 - 9
        return (0 until 40).flatMap { i ->
            val t = i / 40f
            listOf(s.x1 + 1 + t * half, s.x2 - 1 - t * half)
        }.map { x -> image[(x * density.density).toInt(), (s.y1 * density.density).toInt()] }
    }

    private fun isGap(c: androidx.compose.ui.graphics.Color) = c.red > 0.95f && c.green > 0.95f && c.blue > 0.95f

    @Test
    fun aCouplesDivorceAndRemarriageAreDrawnApartInEitherOrder() {
        // PR #80 review: the same two people, ended then married again, must not share one line.
        val divorced = union("D", "ana", "luis").copy(endReason = "DIVORCE")
        val remarried = union("R", "ana", "luis")
        val couple = listOf("ana", "luis").associateWith { person(it, given = it.replaceFirstChar(Char::uppercase)) }
        val alone = TreeLayoutEngine.layout(GraphSlice(couple.keys.toList(), listOf(remarried)), config)
        for (order in listOf(listOf(divorced, remarried), listOf(remarried, divorced))) {
            val layout = TreeLayoutEngine.layout(GraphSlice(couple.keys.toList(), order), config)
            assertEquals(alone.people, layout.people, "cards stay where they are")
            val ended = layout.families.single { it.unionId == "D" }.partnerLine!!
            val current = layout.families.single { it.unionId == "R" }.partnerLine!!
            assertTrue(kotlin.math.abs(ended.y1 - current.y1) >= TreeLayoutEngine.REPEATED_PARTNER_GAP, "separate lines: $ended $current")
            runComposeUiTest {
                canvas(layout, order, couple, mutableListOf())
                assertTrue(alongPartnerLine(ended).any(::isGap), "the divorce keeps its gaps (${order.map { it.id }})")
                assertTrue(alongPartnerLine(current).none(::isGap), "the remarriage is solid (${order.map { it.id }})")
            }
        }
    }

    @Test
    fun aSelectedEndedPartnershipKeepsItsDots() = runComposeUiTest {
        // PR #80 review: the selection highlight never paints an ended line solid.
        canvas(statusLayout, statusUnions, statusPeople, mutableListOf(), selectedFamily = CanvasTarget.Family("AP"))
        val ended = alongPartnerLine(statusLayout.families.single { it.unionId == "AP" }.partnerLine!!)
        assertTrue(ended.any(::isGap), "gaps remain while selected")
        assertTrue(ended.any { it.green > it.red + 0.1f }, "and the dots are in the accent colour")
        // A selected current partnership is still the solid accent bar.
        val current = alongPartnerLine(statusLayout.families.single { it.unionId == "AL" }.partnerLine!!)
        assertTrue(current.none(::isGap))
    }
}
