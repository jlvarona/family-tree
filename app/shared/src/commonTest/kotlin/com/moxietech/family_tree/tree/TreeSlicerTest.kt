package com.moxietech.family_tree.tree

import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.graph
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TreeSlicerTest {

    // Grandparents gp1+gp2 → mum; mum+dad → kid; dad+second → half; kid+spouse → grandkid.
    private val family = graph(
        listOf("gp1", "gp2", "mum", "dad", "second", "kid", "half", "spouse", "grandkid"),
        union("u1", "gp1", "gp2", "mum"),
        union("u2", "mum", "dad", "kid"),
        union("u3", "dad", "second", "half"),
        union("u4", "kid", "spouse", "grandkid"),
    )

    @Test
    fun ancestorsKeepTheRootTheirAncestorsAndTheUnionsBetweenThem() {
        val slice = TreeSlicer.ancestors(family, "kid", listOf("mum", "dad", "gp1", "gp2"))

        assertEquals(listOf("gp1", "gp2", "mum", "dad", "kid"), slice.personIds)
        assertEquals(listOf("u1", "u2"), slice.unions.map { it.id })
        assertEquals(listOf("kid"), slice.unions.single { it.id == "u2" }.children.map { it.childId })
    }

    @Test
    fun descendantsShowPartnersButNotTheirOtherFamilies() {
        val slice = TreeSlicer.descendants(family, "mum", listOf("kid", "grandkid"))

        assertEquals(listOf("mum", "dad", "kid", "spouse", "grandkid"), slice.personIds)
        assertEquals(listOf("u2", "u4"), slice.unions.map { it.id })
        assertTrue("half" !in slice.personIds && "second" !in slice.personIds)
    }

    @Test
    fun idsMissingFromTheBundleAreIgnored() {
        val slice = TreeSlicer.ancestors(family, "kid", listOf("mum", "added-after-the-bundle"))

        assertEquals(listOf("mum", "kid"), slice.personIds)
        assertEquals(listOf("u2"), slice.unions.map { it.id })
    }

    @Test
    fun slicingKeepsTheServersRedactedUnionAsIs() {
        val redacted = family.copy(
            people = family.people.map { if (it.id == "kid") placeholder("kid") else it },
            unions = family.unions.map { if (it.id == "u4") it.copy(startDate = null, endDate = null) else it },
        )
        val dated = redacted.copy(
            unions = redacted.unions.map {
                if (it.id == "u1") it.copy(startDate = GedcomDateDto("1950", "1950-01-01", "1950-12-31")) else it
            },
        )

        val slice = TreeSlicer.descendants(dated, "gp1", listOf("mum", "kid", "grandkid"))

        assertEquals(dated.unions.single { it.id == "u4" }, slice.unions.single { it.id == "u4" })
        assertEquals("1950", slice.unions.single { it.id == "u1" }.startDate?.value)
    }

    // FT-015. Mum's side, as the server resolves it with partners: gp1, gp2, mum, aunt,
    // cousin, kid, grandkid, then the direct partners dad, spouse and gpX last. Dad's own
    // parents (dadMum + dadDad), his other union and his half child are outside it.
    private val sides = graph(
        listOf("gp1", "gp2", "gpX", "dadMum", "dadDad", "mum", "dad", "second", "aunt", "cousin", "kid", "half", "spouse", "grandkid"),
        union("u1", "gp1", "gp2", "mum", "aunt"),
        union("u2", "mum", "dad", "kid"),
        union("u3", "dad", "second", "half"),
        union("u4", "kid", "spouse", "grandkid"),
        union("u5", "dadMum", "dadDad", "dad"),
        union("u6", "aunt", null, "cousin"),
        union("u7", "gp2", "gpX"),
    )
    private val mumSide = listOf("gp1", "gp2", "mum", "aunt", "cousin", "kid", "grandkid", "dad", "spouse", "gpX")

    @Test
    fun sideKeepsTheServersPeopleAndTheirUnionsButNotTheOtherParentsAncestry() {
        val slice = TreeSlicer.side(sides, "mum", mumSide)

        assertEquals(listOf("gp1", "gp2", "gpX", "mum", "dad", "aunt", "cousin", "kid", "spouse", "grandkid"), slice.personIds)
        // u3 (dad's other family) and u5 (dad's own parents) are not drawn: dad is in the
        // side only as mum's partner. u7 is gp2 with a partner who is in the side.
        assertEquals(listOf("u1", "u2", "u4", "u6", "u7"), slice.unions.map { it.id })
        assertTrue(listOf("dadMum", "dadDad", "second", "half").none { it in slice.personIds })
        assertEquals(listOf("mum", "aunt"), slice.unions.single { it.id == "u1" }.children.map { it.childId })
    }

    @Test
    fun sideKeepsOnlyChildrenInsideTheSide() {
        // A server answer without partners: dad is out, so his union with mum is drawn as
        // her parenthood of kid only, and his other union not at all.
        val slice = TreeSlicer.side(sides, "mum", listOf("gp1", "gp2", "mum", "aunt", "cousin", "kid", "grandkid"))

        assertTrue("dad" !in slice.personIds)
        assertEquals(listOf("u1", "u2", "u4", "u6"), slice.unions.map { it.id })
        assertEquals(listOf("kid"), slice.unions.single { it.id == "u2" }.children.map { it.childId })
    }

    @Test
    fun sideKeepsHiddenParentsAndTheirRedactedUnionsAsSent() {
        // As a reader without grants gets it: living mum and dad are placeholders and the
        // union between them has no dates, but its type and child links are unchanged.
        val redacted = sides.copy(
            people = sides.people.map { if (it.id == "mum" || it.id == "dad") placeholder(it.id) else it },
            unions = sides.unions.map { if (it.id == "u2") it.copy(type = "DIVORCED", startDate = null, endDate = null) else it },
        )

        val slice = TreeSlicer.side(redacted, "mum", mumSide)

        assertTrue("mum" in slice.personIds && "dad" in slice.personIds)
        assertEquals(redacted.unions.single { it.id == "u2" }, slice.unions.single { it.id == "u2" })
        assertEquals(redacted.unions.single { it.id == "u1" }, slice.unions.single { it.id == "u1" })
    }

    @Test
    fun sideOfAPersonWithoutRelativesIsJustThem() {
        val slice = TreeSlicer.side(sides, "second", listOf("second"))

        assertEquals(listOf("second"), slice.personIds)
        assertTrue(slice.unions.isEmpty())
    }

    @Test
    fun familyListsParentsPartnersWithUnionTypeAndChildren() {
        assertEquals(
            Family(listOf("mum", "dad"), listOf(PartnerLink("spouse", "MARRIED")), listOf("grandkid")),
            familyOf(family, "kid"),
        )
        assertEquals(
            Family(emptyList(), listOf(PartnerLink("mum", "MARRIED"), PartnerLink("second", "MARRIED")), listOf("kid", "half")),
            familyOf(family, "dad"),
        )
    }

    @Test
    fun parentSidesListEveryParentWithBirthParentsFirst() {
        // kid: birth parents mum + dad, adopted into the union of carer + spouse, step through second's union.
        val g = graph(
            listOf("mum", "dad", "carer", "other", "second", "kid"),
            union("adoptive", "carer", "other", "kid").let { u -> u.copy(children = u.children.map { c -> c.copy(parents = c.parents.map { it.copy(relation = "ADOPTED") }) }) },
            union("step", "second", null, "kid").let { u -> u.copy(children = u.children.map { c -> c.copy(parents = c.parents.map { it.copy(relation = "STEP") }) }) },
            union("birth", "dad", "mum", "kid"),
        )

        assertEquals(
            listOf(
                ParentSide("dad", "BIRTH"),
                ParentSide("mum", "BIRTH"),
                ParentSide("carer", "ADOPTED"),
                ParentSide("other", "ADOPTED"),
                ParentSide("second", "STEP"),
            ),
            parentSidesOf(g, "kid"),
        )
    }

    @Test
    fun aParentLinkedTwiceIsListedOnceUnderTheClosestRelation() {
        val g = graph(
            listOf("mum", "dad", "kid"),
            union("foster", "mum", null, "kid").let { u -> u.copy(children = u.children.map { c -> c.copy(parents = c.parents.map { it.copy(relation = "FOSTER") }) }) },
            union("birth", "mum", "dad", "kid"),
        )

        assertEquals(listOf(ParentSide("mum", "BIRTH"), ParentSide("dad", "BIRTH")), parentSidesOf(g, "kid"))
    }

    @Test
    fun parentSidesKeepHiddenParentsAndSkipUnknownOnes() {
        val g = graph(listOf("hidden", "kid"), union("u", "hidden", "not-in-bundle", "kid"))
            .let { it.copy(people = it.people.map { p -> if (p.id == "hidden") placeholder("hidden") else p }) }

        assertEquals(listOf(ParentSide("hidden", "BIRTH")), parentSidesOf(g, "kid"))
        assertTrue(parentSidesOf(family, "gp1").isEmpty())
    }

    @Test
    fun redactedPartnerKeepsTheUnionType() {
        // As the server sends it to a non-owner: placeholder partner, union type kept, dates removed.
        val redacted = graph(
            listOf("me", "hidden"),
            union("u", "me", "hidden", type = "DIVORCED"),
        ).let { g -> g.copy(people = g.people.map { if (it.id == "hidden") placeholder("hidden") else it }) }

        assertEquals(listOf(PartnerLink("hidden", "DIVORCED")), familyOf(redacted, "me").partners)
    }
}
