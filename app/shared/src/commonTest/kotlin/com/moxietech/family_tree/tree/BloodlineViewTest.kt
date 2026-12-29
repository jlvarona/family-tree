package com.moxietech.family_tree.tree

import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.childWith
import com.moxietech.family_tree.graph
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.union
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-157: which people, couples and lines *Bloodline* draws, down to the segments. */
class BloodlineViewTest {

    /** [child]'s relationship to each parent; a parent left out is "Not specified". */
    private fun UnionDto.with(child: String, vararg relations: Pair<String, String>) =
        copy(children = children + childWith(child, *relations))

    private fun TreeLayout.card(id: String) = people.single { it.personId == id }
    private fun TreeLayout.family(id: String) = families.single { it.unionId == id }
    private fun TreeLayout.lineOf(union: String, child: String) = family(union).children.single { it.childId == child }

    private val config = LayoutConfig()
    private fun TreeLayout.bottom(id: String) = card(id).let { it.x + config.cardWidth / 2 to it.y + config.cardHeight }

    /**
     * Whether the drawn segments of family [union] lead from [from] to the top of [child]'s card,
     * touching end to end or along a bar, as the eye follows them.
     */
    private fun TreeLayout.leads(union: String, from: Pair<Float, Float>, child: String): Boolean {
        val family = family(union)
        val all = family.lines + family.children.map { it.line }
        fun on(s: Segment, x: Float, y: Float) = TreeHitIndex.segmentDistance(x, y, s.x1, s.y1, s.x2, s.y2) < 0.01f
        fun joined(a: Segment, b: Segment) = on(a, b.x1, b.y1) || on(a, b.x2, b.y2) || on(b, a.x1, a.y1) || on(b, a.x2, a.y2)
        val reached = all.filter { (it.x1 == from.first && it.y1 == from.second) }.toMutableSet()
        while (reached.addAll(all.filter { s -> s !in reached && reached.any { joined(it, s) } })) Unit
        return lineOf(union, child).line in reached
    }

    /**
     * Follows every drawn line of every family, as the eye does, from each place where children's
     * lines start (a card or a couple's dot) and returns the children reached from starts that
     * aren't their own, as "child from parents". Lines that only cross are not joined.
     */
    private fun TreeLayout.misleading(): List<String> {
        class Line(val s: Segment, val parents: Set<String>, val child: String?)
        // Each child's line belongs to the parents it is drawn for; a drop and its bar to those of the child line touching it.
        val lines = ArrayList<Line>()
        val starts = HashMap<Set<String>, MutableList<Segment>>()
        for (family in families) {
            for ((parents, links) in family.children.groupBy { it.drawn.parents.keys.filter { p -> p in family.partnerIds }.toSet() }) {
                val barY = links.first().line.y1
                links.forEach { lines += Line(it.line, parents, it.childId) }
                // Bars of one family that don't overlap may share a height, so take the one over these children.
                val x = links.first().line.x1
                val bar = family.lines.singleOrNull { it != family.partnerLine && it.y1 == barY && it.y2 == barY && x in it.x1..it.x2 }
                val drop = family.lines.single { it.x1 == it.x2 && it.y2 == barY && it.x1 in (bar?.x1 ?: x)..(bar?.x2 ?: x) }
                val own = listOfNotNull(bar, drop)
                own.forEach { lines += Line(it, parents, null) }
                starts.getOrPut(parents) { ArrayList() } += drop
            }
        }
        fun on(s: Segment, x: Float, y: Float) = x in minOf(s.x1, s.x2) - 1f..maxOf(s.x1, s.x2) + 1f && y in minOf(s.y1, s.y2) - 0.01f..maxOf(s.y1, s.y2) + 0.01f
        fun joined(a: Segment, b: Segment) = on(a, b.x1, b.y1) || on(a, b.x2, b.y2) || on(b, a.x1, a.y1) || on(b, a.x2, a.y2)
        val wrong = ArrayList<String>()
        for ((parents, from) in starts) {
            val reached = lines.filter { it.s in from }.toMutableSet()
            val pending = ArrayDeque(reached)
            while (pending.isNotEmpty()) {
                val line = pending.removeFirst()
                lines.forEach { if (it !in reached && joined(it.s, line.s)) { reached += it; pending += it } }
            }
            reached.filter { it.child != null && it.parents != parents }.forEach { wrong += "${it.child} from $parents" }
        }
        return wrong
    }

    // Ana and Luis; Ana's stepchild Teo (Luis's by blood) and their own Eva. Rosa is Luis's first partner.
    private val blended = graph(
        listOf("ana", "luis", "rosa", "teo", "eva", "gran"),
        union("G", "gran", null, "ana"),
        union("AL", "ana", "luis").with("eva", "ana" to "BIRTH", "luis" to "BIRTH").with("teo", "ana" to "STEP", "luis" to "BIRTH"),
        union("LR", "luis", "rosa").with("teo", "luis" to "BIRTH", "rosa" to "BIRTH"),
    )

    @Test
    fun aChildHangsFromTheirBloodParentAloneAndTheStepchildIsNotDrawn() {
        val slice = TreeSlicer.bloodline(blended, "ana")
        assertEquals(listOf("ana", "eva", "gran"), slice.personIds)
        assertEquals(listOf("G", "AL"), slice.unions.map { it.id })

        val layout = TreeLayoutEngine.layout(slice)
        assertEquals(listOf("ana"), layout.family("AL").partnerIds)
        assertNull(layout.family("AL").partnerLine)
        assertTrue(layout.leads("AL", layout.bottom("ana"), "eva"))
    }

    @Test
    fun halfSiblingsAreDrawnUnderTheParentTheyShare() {
        val slice = TreeSlicer.bloodline(blended, "teo")
        // Rosa and Luis are both Teo's parents; Eva is reached through Luis, Ana and her mother aren't.
        assertEquals(listOf("luis", "rosa", "teo", "eva"), slice.personIds)

        val layout = TreeLayoutEngine.layout(slice)
        assertEquals(setOf("luis", "rosa"), layout.family("LR").partnerIds.toSet())
        assertTrue(layout.leads("AL", layout.bottom("luis"), "eva"))
        // Recorded in both families, Teo's biological link to Luis is drawn in each, never as Ana's stepchild.
        assertTrue(layout.families.flatMap { it.children }.all { link -> link.drawn.parents.values.all { it.name == "BIRTH" } })
    }

    // Cousins Ana and Beto are partners. Cata is Ana's by blood and Beto's stepchild, Dina is
    // theirs, Elio is Beto's by blood and adopted by Ana.
    private val cousins = graph(
        listOf("gran", "p1", "p2", "ana", "beto", "cata", "dina", "elio"),
        union("G", "gran", null, "p1", "p2"),
        union("P1", "p1", null, "ana"),
        union("P2", "p2", null, "beto"),
        union("AB", "ana", "beto")
            .with("cata", "ana" to "BIRTH", "beto" to "STEP")
            .with("dina", "ana" to "BIRTH", "beto" to "BIRTH")
            .with("elio", "ana" to "ADOPTED", "beto" to "BIRTH"),
    )

    @Test
    fun aCoupleOfBloodRelativesKeepsItsLineAndEachChildStartsFromTheirBiologicalParents() {
        val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(cousins, "gran"))
        val family = layout.family("AB")
        val line = family.partnerLine!!
        val middle = (line.x1 + line.x2) / 2 to (line.y1 + line.y2) / 2

        // Each child is reached from their own parents only: the bars never touch each other.
        val starts = mapOf("ana" to layout.bottom("ana"), "beto" to layout.bottom("beto"), "both" to middle)
        val reached = listOf("cata", "dina", "elio").associateWith { child -> starts.filterValues { layout.leads("AB", it, child) }.keys }
        assertEquals(mapOf("cata" to setOf("ana"), "dina" to setOf("both"), "elio" to setOf("beto")), reached)

        // Both relationships stay on the record behind the line.
        assertEquals("STEP", layout.lineOf("AB", "cata").link.relationTo("beto")?.name)
        assertEquals(3, layout.families.single { it.unionId == "AB" }.children.size)
        val bars = family.lines.filter { it.y1 == it.y2 && it != line }.map { it.y1 }
        assertTrue(bars.all { a -> bars.all { b -> a == b || abs(a - b) >= 10f } }, "bars apart: $bars")
    }

    @Test
    fun theBarsOfEachParentsManyChildrenStayApartWhereTheyPassOverEachOther() {
        val kids = listOf("a", "b", "c").flatMap { kind -> (1..3).map { "$kind$it" } }
        val couple = kids.fold(union("AB", "ana", "beto")) { u, kid ->
            when (kid[0]) {
                'a' -> u.with(kid, "ana" to "BIRTH", "beto" to "STEP")
                'b' -> u.with(kid, "ana" to "BIRTH", "beto" to "BIRTH")
                else -> u.with(kid, "ana" to "STEP", "beto" to "BIRTH")
            }
        }
        val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(graph(listOf("gran", "ana", "beto") + kids, union("G", "gran", null, "ana", "beto"), couple), "gran"))
        val line = layout.family("AB").partnerLine!!
        val starts = mapOf('a' to layout.bottom("ana"), 'b' to ((line.x1 + line.x2) / 2 to (line.y1 + line.y2) / 2), 'c' to layout.bottom("beto"))

        val bars = layout.family("AB").lines.filter { it.y1 == it.y2 && it != line }
        assertEquals(3, bars.map { it.y1 }.distinct().size, "one height for each set of parents: $bars")
        assertTrue(bars.any { a -> bars.any { b -> a != b && a.x1 < b.x2 && b.x1 < a.x2 } }, "they do pass over each other here")
        kids.forEach { kid -> assertTrue(layout.leads("AB", starts.getValue(kid[0]), kid), kid) }
    }

    /** Where the lines of family AB start: on Ana's card, on Beto's, or at the couple's dot. */
    private fun TreeLayout.startsOfAB(): Map<String, List<Pair<Float, Float>>> {
        val family = family("AB")
        val line = family.partnerLine!!
        fun under(id: String) = card(id).let { card ->
            family.lines.filter { it.x1 == it.x2 && it.y1 == card.y + config.cardHeight && it.x1 in card.x..card.x + config.cardWidth }.map { it.x1 to it.y1 }
        }
        return mapOf("ana" to under("ana"), "beto" to under("beto"), "both" to listOf((line.x1 + line.x2) / 2 to (line.y1 + line.y2) / 2))
    }

    /** Gran's bloodline, her children Ana and Beto being partners; a kid's first letter says whose they are: a, b(oth) or c (Beto's). */
    private fun coupleWith(kids: List<String>, vararg more: UnionDto): TreeLayout {
        val couple = kids.fold(union("AB", "ana", "beto")) { u, kid ->
            u.with(kid, "ana" to if (kid[0] == 'c') "STEP" else "BIRTH", "beto" to if (kid[0] == 'a') "STEP" else "BIRTH")
        }
        val g = graph(listOf("gran", "ana", "beto") + kids, union("G", "gran", null, "ana", "beto"), couple, *more)
        return TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "gran"))
    }

    private fun TreeLayout.assertEachKidHangsFromTheirOwn(kids: List<String>) {
        val starts = startsOfAB()
        kids.forEach { kid ->
            val reached = starts.filterValues { points -> points.any { leads("AB", it, kid) } }.keys
            assertEquals(setOf(mapOf('a' to "ana", 'b' to "both", 'c' to "beto").getValue(kid[0])), reached, "$kid of $kids")
        }
    }

    @Test
    fun aStepchildRightUnderTheCouplesDotDoesNotJoinTheCouplesLine() {
        // PR #101 review: the fourth of Ana's own children stands right below the couple's dot.
        val kids = listOf("a1", "a2", "a3", "a4", "b1", "b2")
        val layout = coupleWith(kids)
        val dot = layout.family("AB").junctionX
        assertEquals(dot, layout.card("a4").x + config.cardWidth / 2, "the case this test is about")
        layout.assertEachKidHangsFromTheirOwn(kids)
    }

    @Test
    fun noMixOfChildrenJoinsAnotherParentsLine() {
        for (a in 0..5) for (b in 0..5) for (c in 0..5) {
            val kids = List(a) { "a$it" } + List(b) { "b$it" } + List(c) { "c$it" }
            coupleWith(kids).assertEachKidHangsFromTheirOwn(kids)
        }
    }

    @Test
    fun childrenOfAnotherPartnershipDoNotJoinTheCouplesLineEither() {
        // Ana's own children are recorded with an outsider, who isn't drawn, instead of as Beto's stepchildren.
        for (order in listOf(true, false)) for (a in 0..5) for (b in 0..5) for (c in 0..3) {
            val own = List(a) { "a$it" }
            val both = List(b) { "b$it" }
            val betos = List(c) { "c$it" }
            val families = listOf(union("AX", "ana", "x", *own.toTypedArray()), union("AB", "ana", "beto", *both.toTypedArray()), union("BY", "beto", "y", *betos.toTypedArray()))
            val g = graph(listOf("gran", "ana", "beto", "x", "y") + own + both + betos, union("G", "gran", null, "ana", "beto"), *(if (order) families else families.reversed()).toTypedArray())
            val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "gran"))
            for (family in layout.families) for (other in layout.families) {
                if (family.partnerIds.toSet() == other.partnerIds.toSet()) continue
                for (child in family.children) for (drop in other.lines.filter { it.x1 == it.x2 }) {
                    val joined = abs(drop.x1 - child.line.x1) < 10f && maxOf(child.line.y1, drop.y1) < minOf(child.line.y2, drop.y2)
                    assertTrue(!joined, "${child.childId} runs into ${other.unionId} with $a, $b and $c children")
                }
                // The dot of a parent alone stays on their own line.
                if (family.partnerLine == null && family.children.isNotEmpty()) assertTrue(family.lines.any { it.x1 == it.x2 && it.x1 == family.junctionX })
            }
        }
    }

    @Test
    fun childrenEachUnderTheOtherParentStillHangFromTheirOwn() {
        // Partners themselves, so they stand side by side: Beto's under Ana, Ana's under Beto.
        val kids = listOf("c1", "a1")
        val layout = coupleWith(kids, union("K", "c1", "a1"))
        assertEquals(layout.card("ana").x, layout.card("c1").x, "the case this test is about")
        assertEquals(layout.card("beto").x, layout.card("a1").x)
        layout.assertEachKidHangsFromTheirOwn(kids)
    }

    @Test
    fun aCoupleOfBloodRelativesWithoutChildrenIsDrawnAndAnOutsidersMarriageIsNot() {
        val g = graph(
            listOf("gran", "ana", "beto", "rosa"),
            union("G", "gran", null, "ana", "beto"),
            union("AB", "ana", "beto"),
            union("BR", "beto", "rosa"),
        )
        val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "gran"))
        assertEquals(listOf("G", "AB"), layout.families.map { it.unionId })
        assertTrue(layout.family("AB").partnerLine != null)
    }

    @Test
    fun theSameCoupleInTheWholeTreeIsDrawnAsBefore() {
        val layout = TreeLayoutEngine.layout(TreeSlicer.full(cousins))
        val family = layout.family("AB")
        assertEquals(1, family.lines.filter { it.y1 == it.y2 && it != family.partnerLine }.map { it.y1 }.distinct().size)
        assertEquals(layout.lineOf("AB", "cata").link, layout.lineOf("AB", "cata").drawn)
    }

    @Test
    fun aNonBiologicalLinkBetweenTwoPeopleInTheViewHasNoLine() {
        // Teo is Ana's by blood and was adopted by his aunt Eva; both are in Gran's bloodline.
        val g = graph(
            listOf("gran", "ana", "eva", "teo"),
            union("G", "gran", null, "ana", "eva"),
            union("A", "ana", null, "teo"),
            union("E", "eva", null).with("teo", "eva" to "ADOPTED"),
        )
        val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "gran"))
        assertEquals(listOf("G", "A"), layout.families.map { it.unionId })
        assertEquals(4, layout.people.size)
    }

    @Test
    fun aStepLinkNeverCountsAsALoopNorMovesAnyone() {
        // Bad old data: Kid is recorded as the step parent of their own grandmother.
        val g = graph(
            listOf("gran", "ana", "kid"),
            union("G", "gran", null, "ana"),
            union("A", "ana", null, "kid"),
            union("K", "kid", null).with("gran", "kid" to "STEP"),
        )
        val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "ana"))
        assertEquals(0, layout.skippedLinks)
        assertEquals(listOf(0, 1, 2), listOf("gran", "ana", "kid").map { layout.card(it).generation })
        assertEquals(1, TreeLayoutEngine.layout(TreeSlicer.full(g)).skippedLinks)
    }

    @Test
    fun aStepLinkInsideADrawnCoupleNeverHidesABiologicalLine() {
        // Bad old data again: Kid is Ana's stepchild and also recorded as her biological parent.
        val g = graph(
            listOf("ana", "beto", "kid", "gran"),
            union("G", "gran", null, "ana", "beto"),
            union("AB", "ana", "beto").with("kid", "beto" to "BIRTH", "ana" to "STEP"),
            union("K", "kid", null, "ana"),
        )
        val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "gran"))
        assertTrue(layout.leads("AB", layout.bottom("beto"), "kid"))
        assertEquals(0, layout.skippedLinks)
        assertEquals(1, TreeLayoutEngine.layout(TreeSlicer.full(g)).skippedLinks)
    }

    @Test
    fun hiddenPeopleStayPlaceholdersWithTheirLines() {
        val redacted = blended.copy(people = blended.people.map { if (it.id == "luis") placeholder("luis") else it })
        val slice = TreeSlicer.bloodline(redacted, "teo")
        assertEquals(TreeSlicer.bloodline(blended, "teo"), slice)
    }

    @Test
    fun notSpecifiedLinksAreLeftOutAndCounted() {
        val g = graph(listOf("ana", "x", "y", "eva"), union("U", "ana", "x").with("eva", "x" to "BIRTH"), union("Y", "y", null).with("ana"))
        val slice = TreeSlicer.bloodline(g, "ana")
        assertEquals(listOf("ana"), slice.personIds)
        assertTrue(slice.unions.isEmpty())
        assertEquals(2, slice.notSpecifiedLinks)
    }

    @Test
    fun aChildRecordedInTwoFamiliesHasALineOfTheirOwnFromEach() {
        // PR #101 review: Teo is Luis and Rosa's, and also recorded with Luis and his stepmother Ana, whose Eva is Luis's.
        for (order in listOf(listOf("ana", "luis", "rosa"), listOf("ana", "rosa", "luis"))) {
            val g = blended.copy(people = blended.people.sortedBy { order.indexOf(it.id) })
            val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, "teo"))
            assertEquals(emptyList(), layout.misleading(), "$order")
            val (one, other) = listOf("LR", "AL").map { layout.lineOf(it, "teo").line }
            assertTrue(abs(one.x2 - other.x2) >= 24f, "two lines into Teo's card: $one, $other")
            val card = layout.card("teo")
            assertTrue(listOf(one, other).all { it.x2 in card.x..card.x + config.cardWidth && it.y2 == card.y })
        }
        // Neither family says it all: Kid is Ana's in one and Beto's in the other, each with a child of their own.
        val apart = graph(
            listOf("gran", "ana", "beto", "a", "kid", "b"),
            union("G", "gran", null, "ana", "beto"), union("A", "ana", "x", "a", "kid"), union("B", "beto", "y", "kid", "b"),
        )
        assertEquals(emptyList(), TreeLayoutEngine.layout(TreeSlicer.bloodline(apart, "gran")).misleading())
    }

    @Test
    fun noLineLeadsToSomeoneElsesChildInAnyFamily() {
        // Random families, always the same ones: second partners, stepchildren, children recorded twice, couples of relatives.
        val random = Random(11)
        var checked = 0
        repeat(400) { round ->
            val (g, root) = randomFamily(random, relatives = round % 2 == 0)
            val layout = TreeLayoutEngine.layout(TreeSlicer.bloodline(g, root))
            // Records that can't be put in rows (a partner of both a parent and their child) may still have touching lines.
            val rows = layout.people.associate { it.personId to it.generation }
            if (layout.families.any { family -> family.partnerIds.map(rows::get).distinct().size > 1 }) return@repeat
            checked++
            assertEquals(emptyList(), layout.misleading(), "round $round, bloodline of $root")
        }
        assertTrue(checked > 380, "$checked")
    }

    private fun randomFamily(random: Random, relatives: Boolean): Pair<TreeGraphDto, String> {
        val people = mutableListOf("g0", "g1")
        val unions = ArrayList<UnionDto>()
        fun someone() = "p${people.size}".also { people += it }
        var generation = List(random.nextInt(2, 5)) { someone() }
        unions += generation.fold(union("U0", "g0", "g1")) { u, child -> u.with(child, "g0" to "BIRTH", "g1" to "BIRTH") }
        repeat(2) {
            val next = ArrayList<String>()
            val left = generation.toMutableList()
            while (left.isNotEmpty()) {
                val a = left.removeAt(0)
                val b = if (relatives && left.isNotEmpty() && random.nextInt(4) == 0) left.removeAt(random.nextInt(left.size)) else someone()
                val children = List(random.nextInt(0, 4)) { someone() }
                unions += children.fold(union("U${unions.size}", a, b)) { u, child ->
                    val kind = random.nextInt(5)
                    u.with(child, a to if (kind == 4) "STEP" else "BIRTH", b to if (kind == 3) "STEP" else "BIRTH")
                }
                next += children
                if (random.nextInt(3) == 0) {
                    val x = someone()
                    val more = List(random.nextInt(0, 3)) { someone() }
                    val second = more.fold(union("U${unions.size}", a, x)) { u, child -> u.with(child, a to "BIRTH", x to "BIRTH") }
                    unions += children.filter { random.nextInt(3) == 0 }.fold(second) { u, child -> u.with(child, a to "BIRTH", x to "STEP") }
                    next += more
                }
            }
            generation = next
        }
        // Someone and a relative or in-law of any other generation, but never their own ancestor.
        fun ancestors(id: String): Set<String> = unions.filter { u -> u.children.any { it.childId == id } }.flatMap { it.partners() }.flatMap { ancestors(it) + it }.toSet()
        if (relatives) {
            val (a, b) = people.shuffled(random)
            if (a !in ancestors(b) && b !in ancestors(a)) unions += union("M", a, b).with(someone(), a to "BIRTH", b to "BIRTH")
        }
        return graph(people.shuffled(random), *unions.toTypedArray()) to people.random(random)
    }
}
