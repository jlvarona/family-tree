package com.moxietech.family_tree.tree

import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.childOf
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * FT-115: families as drawn, what a point on the tree means, and the draft preview.
 *
 *   ana + luis  ->  sofia (birth)            (family AL)
 *   ana + luis                                (family AL2, a repeated partnership, no children)
 *   elena       ->  sofia (adopted)           (family E, one parent: Sofía has two families)
 *   pedro                                     (no family)
 */
class FamilyTargetsTest {

    private val config = LayoutConfig()

    private val al = union("AL", "ana", "luis", "sofia")
    private val al2 = union("AL2", "ana", "luis")
    private val e = union("E", "elena", null).copy(children = listOf(childOf("sofia", "ADOPTED", "elena")))
    private val layout = TreeLayoutEngine.layout(GraphSlice(listOf("ana", "luis", "elena", "sofia", "pedro"), listOf(al, al2, e)), config)
    private val index = TreeHitIndex(layout, config)

    private fun family(id: String) = layout.families.single { it.unionId == id }
    private fun card(id: String) = layout.people.single { it.personId == id }

    @Test
    fun everyFamilyKeepsItsRecordPartnersAndChildLinks() {
        assertEquals(listOf("AL", "AL2", "E"), layout.families.map { it.unionId })
        val couple = family("AL")
        assertEquals(listOf("ana", "luis"), couple.partnerIds)
        // The couple's dot is the middle of the partner line.
        val partnerLine = couple.lines.first()
        assertEquals((partnerLine.x1 + partnerLine.x2) / 2, couple.junctionX)
        assertEquals(listOf(PlacedChildLink("AL", "sofia", ChildLink.uniform(listOf("ana", "luis"), ChildRelation.BIRTH), couple.children.single().line, listOf("ana", "luis"))), couple.children)

        // One parent: the dot is below their card; the child's line keeps its own relation.
        val single = family("E")
        assertEquals(card("elena").x + config.cardWidth / 2, single.junctionX)
        assertEquals(card("elena").y + config.cardHeight + TreeLayoutEngine.SINGLE_PARENT_DOT_GAP, single.junctionY)
        // A tap low on Elena's card is still Elena, even at the smallest zoom.
        assertEquals(CanvasHit.Single(CanvasTarget.Person("elena")), index.at(single.junctionX, card("elena").y + config.cardHeight - 1, 0.5f))
        assertEquals(ChildRelation.ADOPTED, single.children.single().link.relationTo("elena"))

        // The repeated partnership shares the couple's line and dot, with no children's lines.
        assertEquals(couple.junctionX, family("AL2").junctionX)
        assertTrue(family("AL2").children.isEmpty())

        // Every drawn segment belongs to exactly one family record.
        assertEquals(layout.segments, layout.families.flatMap { f -> f.lines + f.children.map { it.line } })
    }

    @Test
    fun aChildLinkSkippedForALoopHasNoTarget() {
        val loop = TreeLayoutEngine.layout(
            GraphSlice(listOf("a", "b"), listOf(union("U1", "a", null, "b"), union("U2", "b", null, "a"))),
            config,
        )
        assertEquals(1, loop.skippedLinks)
        assertEquals(1, loop.families.sumOf { it.children.size })
    }

    @Test
    fun cardsWinInsideTheirBounds() {
        val sofia = card("sofia")
        assertEquals(CanvasHit.Single(CanvasTarget.Person("sofia")), index.at(sofia.x + 5, sofia.y + 5, 1f))
        assertEquals(CanvasHit.None, index.at(layout.width - 1, layout.height - 1, 1f))
    }

    @Test
    fun targetsKeepTheirScreenSizeAtEveryZoom() {
        val single = family("E")
        // About 11 layout units from Elena's dot: inside at 100 % (12), outside at 150 % (8).
        val nearX = single.junctionX - 10
        val nearY = single.junctionY + 5
        assertEquals(CanvasHit.Single(CanvasTarget.Family("E")), index.at(nearX, nearY, 1f))
        assertEquals(CanvasHit.None, index.at(nearX, nearY, 1.5f))
        // About 20 units away: inside only at 50 % (24 units).
        val farX = single.junctionX - 20
        val farY = single.junctionY + 2
        assertEquals(CanvasHit.Single(CanvasTarget.Family("E")), index.at(farX, farY, 0.5f))
        assertEquals(CanvasHit.None, index.at(farX, farY, 1f))
    }

    @Test
    fun aChildsLineWinsOverTheFamilysOtherLines() {
        val simple = TreeLayoutEngine.layout(GraphSlice(listOf("mum", "dad", "kid"), listOf(union("U", "mum", "dad", "kid"))), config)
        val link = simple.families.single().children.single().line
        // Next to where the drop from the couple meets the child's line: both are within reach.
        assertEquals(CanvasHit.Single(CanvasTarget.ChildLink("U", "kid")), TreeHitIndex(simple, config).at(link.x1 + 2, link.y1 + 2, 1f))
    }

    @Test
    fun aChildOfTwoFamiliesHasTwoLinesToChooseFrom() {
        val sofia = card("sofia")
        val hit = assertIs<CanvasHit.Ambiguous>(index.at(sofia.x + config.cardWidth / 2 + 2, sofia.y - 4, 1f))
        assertEquals(setOf(CanvasTarget.ChildLink("AL", "sofia"), CanvasTarget.ChildLink("E", "sofia")), hit.targets.toSet())
    }

    @Test
    fun overlappingFamiliesAreOfferedNotGuessed() {
        val couple = family("AL")
        val hit = assertIs<CanvasHit.Ambiguous>(index.at(couple.junctionX, couple.junctionY, 1f))
        assertEquals(setOf(CanvasTarget.Family("AL"), CanvasTarget.Family("AL2")), hit.targets.toSet())
    }

    @Test
    fun hitTestingStaysQuickOnALargeTree() {
        // 40 generations of 50 couples, each couple with one child marrying into the next row.
        val unions = ArrayList<UnionDto>()
        val people = ArrayList<String>()
        for (g in 0 until 40) for (c in 0 until 25) {
            val a = "p$g-${2 * c}"
            val b = "p$g-${2 * c + 1}"
            people += a
            people += b
            if (g < 39) unions += union("u$g-$c", a, b, "p${g + 1}-${2 * c}")
        }
        val start = TimeSource.Monotonic.markNow()
        val big = TreeLayoutEngine.layout(GraphSlice(people, unions), config)
        val bigIndex = TreeHitIndex(big, config)
        var hits = 0
        for (f in big.families) {
            if (bigIndex.at(f.junctionX, f.junctionY, 1f) != CanvasHit.None) hits++
        }
        assertEquals(big.families.size, hits)
        assertTrue(start.elapsedNow() < 10.seconds, "layout, index and ${big.families.size} queries took ${start.elapsedNow()}")
    }

    @Test
    fun aDraftIsDrawnBetweenThePeopleOrFromTheFamily() {
        val between = DraftShapes.draw(layout, DraftShape.Between("pedro", "elena"), config)
        assertEquals(1, between.segments.size)
        assertTrue(between.notInView.isEmpty())

        val existing = DraftShapes.draw(layout, DraftShape.ChildOf("pedro", listOf("ana", "luis"), "AL"), config)
        val fromDot = existing.segments.single()
        assertEquals(family("AL").junctionX to family("AL").junctionY, fromDot.x1 to fromDot.y1)
        assertEquals(card("pedro").y, fromDot.y2, "the line ends at the child's card")

        // A new family of two parents: the line between them, then down to the child.
        assertEquals(2, DraftShapes.draw(layout, DraftShape.ChildOf("pedro", listOf("elena", "luis"), null), config).segments.size)
    }

    @Test
    fun aDraftNamingSomeoneOutsideTheViewDrawsNothingAndNamesThem() {
        val drawing = DraftShapes.draw(layout, DraftShape.ChildOf("tomas", listOf("ana", "luis"), "AL"), config)
        assertTrue(drawing.segments.isEmpty())
        assertEquals(listOf("tomas"), drawing.notInView)
    }
}
