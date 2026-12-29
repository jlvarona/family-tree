package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.ChildRelation.ADOPTED
import com.moxietech.family_tree.domain.ChildRelation.BIRTH
import com.moxietech.family_tree.domain.ChildRelation.FOSTER
import com.moxietech.family_tree.domain.ChildRelation.STEP
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-156: who is related by blood, and which Not specified links were left out. */
class BloodlineTest {

    private val families = mutableListOf<Family>()

    /** A family whose [children] have [relation] (null: Not specified) to every partner. */
    private fun family(vararg partners: String, children: List<String>, relation: ChildRelation? = BIRTH) =
        mixed(*partners, children = children.associateWith { partners.associateWith { relation } })

    private fun mixed(vararg partners: String, children: Map<String, Map<String, ChildRelation?>>) {
        families += Family(
            "F${families.size}", partners.toList(),
            children.mapValues { (_, relations) -> ChildLink(relations.mapNotNull { (parent, relation) -> relation?.let { parent to it } }.toMap()) },
        )
    }

    private val everyone get() = families.flatMap { it.partners + it.children.keys }.toSet()

    private fun of(person: String, people: Set<String> = everyone) = Bloodline.of(person, people, RelationshipGraph(families))

    private fun assertBlood(person: String, vararg relatives: String, leftOut: Int = 0) =
        assertEquals(Bloodline(setOf(person) + relatives, leftOut), of(person), person)

    @Test
    fun siblingsAuntsUnclesAndCousinsOnBothSidesAreIncludedAndPartnersAreNot() {
        family("mumDad", "mumMum", children = listOf("mum", "uncle"))
        family("dadDad", children = listOf("dad", "dadSister"))
        family("mum", "dad", children = listOf("me", "sister"))
        family("uncle", "uncleWife", children = listOf("cousin"))
        family("sister", "brotherInLaw", children = listOf("niece"))
        val mothers = arrayOf("mum", "mumDad", "mumMum", "uncle", "cousin")
        assertBlood("me", *mothers, "dad", "dadDad", "dadSister", "sister", "niece")
        // From the cousin, dad only married in, and his family isn't theirs.
        assertBlood("cousin", *mothers.filter { it != "cousin" }.toTypedArray(), "me", "sister", "niece", "uncleWife")
        assertBlood("uncleWife", "cousin")
    }

    @Test
    fun aHalfSiblingsOtherParentIsLeftOutUnlessRelatedByAPathOfTheirOwn() {
        family("gran", children = listOf("mum", "aunt"))
        family("mum", "dad", children = listOf("me"))
        family("dad", "stranger", children = listOf("halfOne"))
        family("strangerMum", children = listOf("stranger"))
        assertBlood("me", "mum", "dad", "gran", "aunt", "halfOne")
        // Dad also had a child with mum's sister: she is my aunt anyway.
        family("dad", "aunt", children = listOf("halfTwo"))
        assertBlood("me", "mum", "dad", "gran", "aunt", "halfOne", "halfTwo")
    }

    @Test
    fun cousinsWhoMarriedAreBothInAndAnAncestorReachedTwiceIsThereOnce() {
        family("gpa", "gma", children = listOf("ana", "beto"))
        family("ana", children = listOf("cousin1"))
        family("beto", children = listOf("cousin2"))
        family("cousin1", "cousin2", children = listOf("kid"))
        val couple = setOf("gpa", "gma")
        for (person in everyone - couple) assertEquals(everyone, of(person).people, person)
        // The grandparents themselves are only partners.
        assertEquals(everyone - "gma", of("gpa").people)
    }

    @Test
    fun onlyBiologicalLinksAreFollowed() {
        family("bioMum", "bioDad", children = listOf("both"))
        family("newMum", "newDad", children = listOf("both", "onlyAdopted"), relation = ADOPTED)
        family("newMum", children = listOf("theirOwn"))
        family("onlyAdopted", children = listOf("grandchild"))
        assertBlood("both", "bioMum", "bioDad")
        assertBlood("onlyAdopted", "grandchild")
        assertBlood("newMum", "theirOwn")
        families.clear()
        for (relation in listOf(STEP, FOSTER)) family("parent", children = listOf("child$relation"), relation = relation)
        assertBlood("parent")
    }

    @Test
    fun aBlendedFamilyFollowsEachParentOnTheirOwn() {
        // FT-142: Sofía is Ana and Pedro's; Luis, Ana's partner, is her stepfather and Mateo's father.
        family("ana", "pedro", children = listOf("sofia"))
        mixed("ana", "luis", children = mapOf("sofia" to mapOf("ana" to BIRTH, "luis" to STEP), "mateo" to mapOf("ana" to BIRTH, "luis" to BIRTH)))
        assertBlood("sofia", "ana", "pedro", "mateo")
        assertBlood("mateo", "ana", "luis", "sofia")
        assertBlood("luis", "mateo")
    }

    @Test
    fun aNotSpecifiedLinkCountsOncePerParentAndChildWhenItWouldAddSomeone() {
        mixed("mum", "dad", children = mapOf("me" to mapOf("mum" to BIRTH, "dad" to null)))
        family("mum", "partner", children = listOf("maybeSibling"), relation = null)
        family("maybeSibling", children = listOf("theirChild"), relation = null)
        // Dad above, and the sibling below mum; not the sibling's own child or partner's link, which weren't reached.
        assertBlood("me", "mum", leftOut = 2)
        // The same parent and child in a second family are still one pair.
        family("mum", children = listOf("maybeSibling"), relation = null)
        assertBlood("me", "mum", leftOut = 2)
        // Recorded in one of those families, the pair is joined and the next link comes into reach.
        family("mum", children = listOf("maybeSibling"))
        assertBlood("me", "mum", "maybeSibling", leftOut = 2)
    }

    @Test
    fun aNotSpecifiedLinkBetweenPeopleAlreadyIncludedDoesNotCount() {
        family("gran", children = listOf("mum", "uncle"))
        family("mum", children = listOf("me"))
        family("uncle", children = listOf("me"), relation = null)
        assertBlood("me", "gran", "mum", "uncle")
        // A sibling's Not specified other parent: up from a sibling is never followed.
        mixed("mum", "other", children = mapOf("sibling" to mapOf("mum" to BIRTH, "other" to null)))
        assertBlood("me", "gran", "mum", "uncle", "sibling")
    }

    @Test
    fun aParentAlreadyIncludedCountsWhenTheirOwnAncestorsWouldComeIn() {
        family("gran", children = listOf("mum", "uncle"))
        family("mum", children = listOf("me"))
        family("uncle", "uncleWife", children = listOf("cousin"))
        family("cousin", children = listOf("me"), relation = null)
        // The cousin is in, but as my parent they would bring in their mother.
        assertBlood("me", "gran", "mum", "uncle", "cousin", leftOut = 1)
    }

    @Test
    fun loopsEndAndPeopleOutsideTheTreeAreIgnored() {
        family("a", children = listOf("b"))
        family("b", children = listOf("c"))
        family("c", children = listOf("a"))
        assertBlood("a", "b", "c")
        family("foreign", children = listOf("a", "alsoForeign"))
        family("foreignToo", children = listOf("a"), relation = null)
        assertEquals(Bloodline(setOf("a", "b", "c"), 0), of("a", people = setOf("a", "b", "c")))
        assertEquals(Bloodline(emptySet(), 0), of("foreign", people = setOf("a", "b", "c")))
    }

    /**
     * The count against its definition, on random trees: record each Not specified pair as
     * Biological on its own, and count those that add someone.
     */
    @Test
    fun theCountIsWhatRecordingEachLinkWouldChange() {
        val random = Random(156)
        val relations = listOf(BIRTH, BIRTH, BIRTH, null, null, STEP)
        var counted = 0
        repeat(400) {
            families.clear()
            val people = (0 until 9).map { "p$it" }
            repeat(7) {
                val partners = people.shuffled(random).take(random.nextInt(1, 3))
                val children = (people - partners.toSet()).shuffled(random).take(random.nextInt(1, 3))
                mixed(*partners.toTypedArray(), children = children.associateWith { partners.associateWith { relations.random(random) } })
            }
            val saved = families.toList()
            val pairs = saved.flatMap { family ->
                family.children.flatMap { (child, link) -> family.partners.filter { link.relationTo(it) == null }.map { it to child } }
            }.toSet()
            for (person in people) {
                val actual = of(person, people.toSet())
                val expected = pairs.count { (parent, child) ->
                    val recorded = saved.map { family ->
                        val link = family.children[child]
                        if (parent in family.partners && link != null && link.relationTo(parent) == null) family.withChild(child, link.with(parent, BIRTH)) else family
                    }
                    Bloodline.of(person, people, RelationshipGraph(recorded)).people != actual.people
                }
                assertEquals(expected, actual.notSpecifiedLinks, "$person in $saved")
                counted += expected
            }
        }
        assertTrue(counted > 1000, "the trees have links to count: $counted")
    }
}
