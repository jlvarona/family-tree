package com.moxietech.family_tree.state

import com.moxietech.family_tree.EVERY_PARENT
import com.moxietech.family_tree.everyParent
import com.moxietech.family_tree.childWith
import com.moxietech.family_tree.childOf
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.UnionEndReason
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.graph
import com.moxietech.family_tree.person
import com.moxietech.family_tree.tree.DraftShape
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * FT-114: the editor's rules for the FT-110 scenarios (contract §3, §7), without I/O.
 *
 *   gp                  ->  ana (birth)                 (family G, one parent)
 *   ana + luis          ->  sofia (birth)               (family AL)
 *   luis + rosa                                          (family LR, a divorce without a date)
 *   carlos, elena, pedro, mateo, diego, ines, tomas      (no relationships)
 *   secret                                               (a private placeholder)
 */
class RelationshipEditorTest {

    private val base: TreeGraphDto = graph(
        listOf("gp", "ana", "luis", "sofia", "rosa", "carlos", "elena", "pedro", "mateo", "diego", "ines", "tomas"),
        union("G", "gp", null, "ana"),
        union("AL", "ana", "luis", "sofia"),
        union("LR", "luis", "rosa", type = "DIVORCED"),
    ).let { g -> g.copy(people = g.people + person("secret").copy(redacted = true, givenNames = "Private")) }

    private fun open(start: EditorStart, graph: TreeGraphDto = base) = assertNotNull(RelationshipEditor.open(1, "t", start, graph))

    private fun RelationshipDraft.with(vararg actions: EditorAction, graph: TreeGraphDto = base): RelationshipDraft =
        actions.fold(this) { draft, action ->
            if (action is EditorAction.SetRelation && action.parent == EVERY_PARENT) {
                RelationshipEditor.check(draft, graph).askedParents.fold(draft) { d, parent ->
                    RelationshipEditor.reduce(d, EditorAction.SetRelation(parent, action.relation), graph)
                }
            } else {
                RelationshipEditor.reduce(draft, action, graph)
            }
        }

    private fun RelationshipDraft.check(graph: TreeGraphDto = base) = RelationshipEditor.check(this, graph)

    private fun every(relation: ChildRelation, vararg parents: String): Map<String, ChildRelation> = parents.associateWith { relation }

    private fun choose(slot: PersonSlot, id: String) = EditorAction.ChoosePerson(slot, id)

    // --- Partnerships (§3.2) -------------------------------------------------------------------------

    @Test
    fun s1PartnershipWithDatesAsksTheDirectionFirstAndNeedsNoChild() {
        val draft = open(EditorStart.Connect("carlos"))
        assertEquals(setOf(Missing.DIRECTION, Missing.SECOND), draft.check().missing)

        val partners = draft.with(choose(PersonSlot.SECOND, "elena"), EditorAction.ChooseKind(RelationshipKind.PARTNERS))
        assertEquals(setOf(Missing.TYPE, Missing.ENDED), partners.check().missing, "no type and no ending are assumed")

        val ready = partners.with(EditorAction.SetType(UnionType.MARRIED), EditorAction.SetStartDate(" 1998 "), EditorAction.SetEnded(false))
        assertEquals(SavePlan.Partnership("carlos", "elena", UnionType.MARRIED, "1998", null, null), ready.check().plan)
        assertEquals(EditorSummary.NewPartnership("carlos", "elena", UnionType.MARRIED), ready.check().summary)
    }

    @Test
    fun anEndingIsRecordedWithoutInventingADate() {
        val draft = open(EditorStart.Shortcut("carlos", RelationshipKind.PARTNERS))
            .with(choose(PersonSlot.SECOND, "elena"), EditorAction.SetType(UnionType.PARTNERS), EditorAction.SetEnded(true))
        // Ended with nothing else filled: reason Unknown, no date.
        assertEquals(SavePlan.Partnership("carlos", "elena", UnionType.PARTNERS, null, null, UnionEndReason.UNKNOWN), draft.check().plan)

        val divorced = draft.with(EditorAction.SetEndReason(UnionEndReason.DIVORCE), EditorAction.SetEndDate("2012"))
        assertEquals(SavePlan.Partnership("carlos", "elena", UnionType.PARTNERS, null, "2012", UnionEndReason.DIVORCE), divorced.check().plan)

        // Not ended: the end date typed before and the reason are not sent.
        val notEnded = divorced.with(EditorAction.SetEnded(false))
        assertEquals(SavePlan.Partnership("carlos", "elena", UnionType.PARTNERS, null, null, null), notEnded.check().plan)

        val backwards = divorced.with(EditorAction.SetStartDate("2015"))
        assertEquals(EditorProblem.DATE_ORDER, backwards.check().problem)
        assertNull(backwards.check().plan)
    }

    @Test
    fun s6ARepeatedPartnershipListsTheExistingOne() {
        val draft = open(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS)).with(choose(PersonSlot.SECOND, "luis"))
        assertEquals(listOf("AL"), draft.check().existingPartnerships.map { it.id })
    }

    @Test
    fun s22EditingAMigratedDivorceWithoutADate() {
        val draft = open(EditorStart.EditPartnership("LR"))
        assertEquals(PartnershipFields(UnionType.MARRIED, ended = true, endReason = UnionEndReason.DIVORCE), draft.partnership)
        val version = base.unions.single { it.id == "LR" }.version
        assertEquals(
            SavePlan.UpdatePartnership("LR", version, "luis", "rosa", UnionType.MARRIED, null, null, UnionEndReason.DIVORCE),
            draft.check().plan,
        )
        // Not ended on a record that had an end: Save clears both, after saying so.
        val cleared = draft.with(EditorAction.SetEnded(false))
        assertTrue(cleared.check().clearsEnd)
        assertEquals(
            SavePlan.UpdatePartnership("LR", version, "luis", "rosa", UnionType.MARRIED, null, null, null),
            cleared.check().plan,
        )
    }

    @Test
    fun clearingAnEndDateKeepsTheEndingAndItsReason() {
        val dated = base.copy(
            unions = base.unions.map {
                if (it.id == "AL") it.copy(endDate = GedcomDateDto("2012", "2012-01-01", "2012-12-31"), endReason = "DIVORCE") else it
            },
        )
        val draft = open(EditorStart.EditPartnership("AL"), dated).with(EditorAction.SetEndDate(""), graph = dated)
        val plan = draft.check(dated).plan as SavePlan.UpdatePartnership
        assertNull(plan.endDate)
        assertEquals(UnionEndReason.DIVORCE, plan.endReason)
        assertFalse(draft.check(dated).clearsEnd)
    }

    // --- FT-140: typed dates are sent in their stored ISO form ---------------------------------------

    @Test
    fun typedDatesAreSentAsIsoAndAnUnreadableOneBlocksSave() {
        val partners = open(EditorStart.Shortcut("carlos", RelationshipKind.PARTNERS))
            .with(choose(PersonSlot.SECOND, "elena"), EditorAction.SetType(UnionType.MARRIED), EditorAction.SetEnded(true))
        mapOf(
            "abt 1998" to "1998~",
            "12 Mar 1998" to "1998-03-12",
            "bet 1990 and 1995" to "[1990..1995]",
            "from 1990 to 1995" to "1990/1995",
            "1998-03" to "1998-03",
        ).forEach { (typed, iso) ->
            val plan = partners.with(EditorAction.SetStartDate(typed)).check().plan as SavePlan.Partnership
            assertEquals(iso, plan.startDate, typed)
        }
        val ended = partners.with(EditorAction.SetStartDate("1990"), EditorAction.SetEndDate("bef 2012")).check().plan as SavePlan.Partnership
        assertEquals("[..2012]", ended.endDate)

        for (unreadable in listOf("spring 1998", "31 Feb 1998", "1998/03/12")) {
            val check = partners.with(EditorAction.SetStartDate(unreadable)).check()
            assertEquals(EditorProblem.INVALID_DATE, check.problem, unreadable)
            assertNull(check.plan, "nothing is sent")
        }
        // A date that can't be read is the problem shown, before an order it can't establish.
        assertEquals(EditorProblem.INVALID_DATE, partners.with(EditorAction.SetStartDate("2015"), EditorAction.SetEndDate("someday")).check().problem)
    }

    @Test
    fun anEditedPartnershipOpensWithItsStoredDatesAndKeepsThem() {
        val dated = base.copy(
            unions = base.unions.map {
                if (it.id == "AL") it.copy(startDate = GedcomDateDto("1890~", "1888-01-01", "1892-12-31"), endDate = GedcomDateDto("[1910..1915]", "1910-01-01", "1915-12-31")) else it
            },
        )
        val draft = open(EditorStart.EditPartnership("AL"), dated)
        // FT-131: the stored value, untouched; the date input shows it in the person's format.
        assertEquals(DateFieldValue(iso = "1890~"), draft.partnership.startDate)
        assertEquals(DateFieldValue(iso = "[1910..1915]"), draft.partnership.endDate)
        val plan = draft.check(dated).plan as SavePlan.UpdatePartnership
        assertEquals("1890~", plan.startDate, "saved unchanged")
        assertEquals("[1910..1915]", plan.endDate)
    }

    // --- FT-121 S21: Load the latest and review keeps only what the user changed ---------------------

    private fun TreeGraphDto.withUnion(id: String, change: (UnionDto) -> UnionDto) =
        copy(unions = unions.map { if (it.id == id) change(it) else it })

    @Test
    fun s21ReloadingKeepsAnotherWritersChangeTheUserDidNotTouch() {
        val draft = open(EditorStart.EditPartnership("AL")).with(EditorAction.SetType(UnionType.PARTNERS))
        // Meanwhile someone else recorded a start date.
        val latest = base.withUnion("AL") { it.copy(startDate = GedcomDateDto("1955", "1955-01-01", "1955-12-31"), version = 4) }

        val plan = RelationshipEditor.rebase(draft, latest).check(latest).plan as SavePlan.UpdatePartnership
        assertEquals(4, plan.version)
        assertEquals("1955", plan.startDate, "the other writer's date is not erased")
        assertEquals(UnionType.PARTNERS, plan.type, "the user's own change stays")
    }

    @Test
    fun s21ReloadingKeepsTheUsersChangedDateOverTheLatestOne() {
        val draft = open(EditorStart.EditPartnership("AL")).with(EditorAction.SetStartDate("1960"))
        val latest = base.withUnion("AL") {
            it.copy(startDate = GedcomDateDto("1955", "1955-01-01", "1955-12-31"), type = "PARTNERS", version = 4)
        }
        val rebased = RelationshipEditor.rebase(draft, latest)
        val plan = rebased.check(latest).plan as SavePlan.UpdatePartnership
        assertEquals("1960", plan.startDate, "the field the user changed keeps their value")
        assertEquals(UnionType.PARTNERS, plan.type, "an untouched field takes the latest value")

        // A second conflict compares with what was just loaded, not with the first reading.
        val again = base.withUnion("AL") {
            it.copy(startDate = GedcomDateDto("1955", "1955-01-01", "1955-12-31"), type = "UNKNOWN", version = 5)
        }
        val second = RelationshipEditor.rebase(rebased, again).check(again).plan as SavePlan.UpdatePartnership
        assertEquals("1960", second.startDate)
        assertEquals(UnionType.UNKNOWN, second.type)
    }

    @Test
    fun s21ReloadingTakesALatestEndingTheUserDidNotTouch() {
        val draft = open(EditorStart.EditPartnership("AL")).with(EditorAction.SetStartDate("1980"))
        val latest = base.withUnion("AL") {
            it.copy(endDate = GedcomDateDto("2001", "2001-01-01", "2001-12-31"), endReason = "DIVORCE", version = 4)
        }
        val rebased = RelationshipEditor.rebase(draft, latest)
        assertTrue(rebased.wasEnded)
        val plan = rebased.check(latest).plan as SavePlan.UpdatePartnership
        assertEquals("1980", plan.startDate)
        assertEquals("2001", plan.endDate)
        assertEquals(UnionEndReason.DIVORCE, plan.endReason)
    }

    private val endedAl = base.withUnion("AL") {
        it.copy(endDate = GedcomDateDto("2000", "2000-01-01", "2000-12-31"), endReason = "DIVORCE", version = 2)
    }

    @Test
    fun s21AChangedEndDateSurvivesALatestNotEnded() {
        // PR #67 review: the user moves the end date while someone else marks the partnership not ended.
        val draft = open(EditorStart.EditPartnership("AL"), endedAl).with(EditorAction.SetEndDate("2002"), graph = endedAl)
        val latest = endedAl.withUnion("AL") { it.copy(endDate = null, endReason = null, version = 4) }
        val rebased = RelationshipEditor.rebase(draft, latest)
        assertEquals(true, rebased.partnership.ended, "the ending is kept as one answer")
        val plan = rebased.check(latest).plan as SavePlan.UpdatePartnership
        assertEquals("2002", plan.endDate)
        assertEquals(UnionEndReason.DIVORCE, plan.endReason)
        assertEquals(4, plan.version)
    }

    @Test
    fun s21ClearingTheEndingSurvivesALatestEndDate() {
        val draft = open(EditorStart.EditPartnership("AL"), endedAl).with(EditorAction.SetEnded(false), graph = endedAl)
        val latest = endedAl.withUnion("AL") { it.copy(endDate = GedcomDateDto("2005", "2005-01-01", "2005-12-31"), version = 4) }
        val plan = RelationshipEditor.rebase(draft, latest).check(latest).plan as SavePlan.UpdatePartnership
        assertNull(plan.endDate)
        assertNull(plan.endReason)
    }

    @Test
    fun s21AnUntouchedEndingIsTakenWholeFromTheLatest() {
        val draft = open(EditorStart.EditPartnership("AL"), endedAl).with(EditorAction.SetType(UnionType.PARTNERS), graph = endedAl)
        val latest = endedAl.withUnion("AL") { it.copy(endDate = null, endReason = "SEPARATION", version = 4) }
        val rebased = RelationshipEditor.rebase(draft, latest)
        assertEquals(PartnershipFields(UnionType.PARTNERS, ended = true, endReason = UnionEndReason.SEPARATION), rebased.partnership)
    }

    @Test
    fun s21ReloadingAChildLinkKeepsOnlyAChangedRelation() {
        val adoptive = base.copy(unions = base.unions + union("E", "elena", null).copy(children = listOf(childOf("sofia", "ADOPTED", "elena", version = 7))))
        val untouched = open(EditorStart.EditChildLink("E", "sofia"), adoptive)
        val fostered = adoptive.withUnion("E") { it.copy(children = listOf(childOf("sofia", "FOSTER", "elena", version = 9))) }
        assertEquals(mapOf("elena" to ChildRelation.FOSTER), RelationshipEditor.rebase(untouched, fostered).relations)

        val changed = untouched.with(everyParent(ChildRelation.STEP), graph = adoptive)
        val plan = RelationshipEditor.rebase(changed, fostered).check(fostered).plan as SavePlan.UpdateChildRelation
        assertEquals(mapOf("elena" to ChildRelation.STEP), plan.parents)
        assertEquals(9, plan.version)
    }

    // --- Parenthood (§3.3) ---------------------------------------------------------------------------

    @Test
    fun s2AChildOfTwoParentsListsThePartnerFirstAndReusesTheirFamily() {
        val draft = open(EditorStart.Shortcut("ana", RelationshipKind.CHILD)).with(choose(PersonSlot.SECOND, "mateo"))
        assertEquals(listOf("luis"), RelationshipEditor.partnerChoices(draft, base, "ana"))
        assertEquals(setOf(Missing.OTHER_PARENT, Missing.RELATION), draft.check().missing, "the relationship has no default")

        val ready = draft.with(EditorAction.SetOtherParent(OtherParent.Person("luis")), everyParent(ChildRelation.BIRTH))
        assertEquals(SavePlan.LinkChild("AL", "mateo", every(ChildRelation.BIRTH, "ana", "luis"), confirm = false), ready.check().plan)
        assertEquals(EditorSummary.Child("mateo", every(ChildRelation.BIRTH, "ana", "luis"), listOf("ana", "luis"), newFamily = false), ready.check().summary)
    }

    @Test
    fun s3OneKnownParentRecordsAOneParentFamilyWithoutAPlaceholder() {
        val ready = open(EditorStart.Shortcut("pedro", RelationshipKind.CHILD))
            .with(choose(PersonSlot.SECOND, "mateo"), EditorAction.SetOtherParent(OtherParent.Unspecified), everyParent(ChildRelation.BIRTH))
        assertTrue(ready.check().newFamily)
        assertEquals(SavePlan.NewFamilyWithChild("pedro", null, "mateo", every(ChildRelation.BIRTH, "pedro"), confirm = false), ready.check().plan)
        assertEquals(EditorSummary.Child("mateo", every(ChildRelation.BIRTH, "pedro"), listOf("pedro"), newFamily = true), ready.check().summary)
    }

    @Test
    fun s6SeveralFamiliesOfThePairNeedAnExplicitChoice() {
        val twice = base.copy(unions = base.unions + union("AL2", "luis", "ana"))
        val draft = open(EditorStart.Shortcut("ana", RelationshipKind.CHILD), twice)
            .with(choose(PersonSlot.SECOND, "mateo"), EditorAction.SetOtherParent(OtherParent.Person("luis")), everyParent(ChildRelation.BIRTH), graph = twice)
        assertEquals(setOf(Missing.FAMILY), draft.check(twice).missing)
        assertEquals(listOf("AL", "AL2"), draft.check(twice).familyOptions.map { it.id })
        val chosen = draft.with(EditorAction.SetFamily("AL2"), graph = twice)
        assertEquals(SavePlan.LinkChild("AL2", "mateo", every(ChildRelation.BIRTH, "luis", "ana"), confirm = false), chosen.check(twice).plan)
    }

    @Test
    fun theDirectionIsNamedAndSwappingTakesBackTheOtherParent() {
        val asked = open(EditorStart.Connect("ana", "mateo"))
        // "Ana is a parent of Mateo": Mateo is Ana's child.
        val child = asked.with(EditorAction.ChooseKind(RelationshipKind.CHILD), EditorAction.SetOtherParent(OtherParent.Person("luis")))
        assertEquals("ana", child.check().parent)
        assertEquals("mateo", child.check().child)
        val swapped = child.with(EditorAction.Swap)
        assertEquals(RelationshipKind.PARENT, swapped.kind)
        assertEquals("mateo", swapped.check().parent)
        assertNull(swapped.otherParent, "the other parent belonged to the previous parent")
    }

    @Test
    fun replacingTheParentAsksForTheOtherParentAndFamilyAgain() {
        // PR #41 review: Luis, then Rosa as the other parent; Luis corrected to Pedro.
        val draft = open(EditorStart.Shortcut("mateo", RelationshipKind.PARENT))
            .with(choose(PersonSlot.SECOND, "luis"), EditorAction.SetOtherParent(OtherParent.Person("rosa")), everyParent(ChildRelation.ADOPTED))
        assertNotNull(draft.check().plan)
        val corrected = draft.with(EditorAction.OpenSearch(PersonSlot.SECOND), choose(PersonSlot.SECOND, "pedro"))
        assertEquals("pedro", corrected.second)
        assertNull(corrected.otherParent, "Rosa was chosen for Luis")
        assertNull(corrected.check().plan)
        assertEquals(setOf(Missing.OTHER_PARENT, Missing.RELATION), corrected.check().missing, "Pedro's relationship is asked; Luis's answer isn't his")
        assertEquals(ChildRelation.ADOPTED, corrected.relations["luis"], "answers stay with the person they were given for")

        // Connect to…: the direction was answered about the previous person.
        val connected = open(EditorStart.Connect("mateo", "luis")).with(EditorAction.ChooseKind(RelationshipKind.PARENT), EditorAction.SetOtherParent(OtherParent.Unspecified))
        val other = connected.with(choose(PersonSlot.SECOND, "pedro"))
        assertNull(other.kind)
        assertNull(other.otherParent)
        assertTrue(Missing.DIRECTION in other.check().missing)

        // Add child: a corrected child keeps the other parent (the parent didn't change).
        val child = open(EditorStart.Shortcut("ana", RelationshipKind.CHILD))
            .with(choose(PersonSlot.SECOND, "mateo"), EditorAction.SetOtherParent(OtherParent.Person("luis")))
            .with(choose(PersonSlot.SECOND, "diego"))
        assertEquals(OtherParent.Person("luis"), child.otherParent)
    }

    @Test
    fun refusalsBlockSaveAndNameTheProblem() {
        fun childOf(parent: String, child: String, other: OtherParent = OtherParent.Unspecified) =
            open(EditorStart.Shortcut(parent, RelationshipKind.CHILD))
                .with(choose(PersonSlot.SECOND, child), EditorAction.SetOtherParent(other), everyParent(ChildRelation.ADOPTED))
        // S15: Ana is Sofía's parent, so Ana can't be Sofía's child.
        assertEquals(EditorProblem.CYCLE, childOf("sofia", "ana").check().problem)
        // S14: Sofía is already in Ana and Luis's family.
        val duplicate = childOf("ana", "sofia", OtherParent.Person("luis")).check()
        assertEquals(EditorProblem.DUPLICATE_LINK, duplicate.problem)
        assertEquals("AL", duplicate.duplicateFamily)
        // The same adult in both parent slots.
        val draft = open(EditorStart.Shortcut("pedro", RelationshipKind.CHILD)).with(choose(PersonSlot.SECOND, "mateo"))
        val twice = draft.copy(otherParent = OtherParent.Person("pedro"))
        assertEquals(EditorProblem.PARENT_TWICE, twice.check().problem)
        listOf(childOf("sofia", "ana"), duplicate.let { childOf("ana", "sofia", OtherParent.Person("luis")) }, twice).forEach { assertNull(it.check().plan) }
    }

    @Test
    fun aThirdBiologicalParentWarnsUntilConfirmedAndAnAdoptiveFamilyDoesNot() {
        // S4: an adoptive family alongside the birth family.
        val adopted = open(EditorStart.Shortcut("sofia", RelationshipKind.PARENT))
            .with(choose(PersonSlot.SECOND, "elena"), EditorAction.SetOtherParent(OtherParent.Unspecified), everyParent(ChildRelation.ADOPTED))
        assertFalse(adopted.check().warnsBiologicalParents)
        assertEquals(SavePlan.NewFamilyWithChild("elena", null, "sofia", every(ChildRelation.ADOPTED, "elena"), confirm = false), adopted.check().plan)

        val biological = adopted.with(everyParent(ChildRelation.BIRTH))
        assertTrue(biological.check().warnsBiologicalParents)
        val confirmed = biological.copy(confirmBiologicalParents = true)
        assertEquals(SavePlan.NewFamilyWithChild("elena", null, "sofia", every(ChildRelation.BIRTH, "elena"), confirm = true), confirmed.check().plan)
        // Any change takes the confirmation back.
        assertFalse(confirmed.with(everyParent(ChildRelation.BIRTH)).confirmBiologicalParents)
    }

    @Test
    fun changingAnAdoptiveLinkToBiologicalWarnsToo() {
        val adoptive = base.copy(unions = base.unions + union("E", "elena", null).copy(children = listOf(childOf("sofia", "ADOPTED", "elena", version = 7))))
        val draft = open(EditorStart.EditChildLink("E", "sofia"), adoptive)
        assertEquals(mapOf("elena" to ChildRelation.ADOPTED), draft.relations)
        val biological = draft.with(everyParent(ChildRelation.BIRTH), graph = adoptive)
        assertTrue(biological.check(adoptive).warnsBiologicalParents)
        assertEquals(SavePlan.UpdateChildRelation("E", "sofia", 7, every(ChildRelation.BIRTH, "elena"), confirm = false), biological.check(adoptive).plan)
    }

    // --- Per-parent relationships (FT-142) -----------------------------------------------------------

    @Test
    fun eachParentIsAskedOnItsOwnAndNotSpecifiedRecordsNothing() {
        val draft = open(EditorStart.Shortcut("ana", RelationshipKind.CHILD))
            .with(choose(PersonSlot.SECOND, "mateo"), EditorAction.SetOtherParent(OtherParent.Person("luis")))
        assertEquals(listOf("ana", "luis"), draft.check().askedParents)
        val half = draft.with(EditorAction.SetRelation("ana", ChildRelation.BIRTH))
        assertEquals(setOf(Missing.RELATION), half.check().missing, "Luis is still unanswered: nothing is copied from Ana")
        assertNull(half.check().plan)

        val step = half.with(EditorAction.SetRelation("luis", ChildRelation.STEP))
        assertEquals(SavePlan.LinkChild("AL", "mateo", mapOf("ana" to ChildRelation.BIRTH, "luis" to ChildRelation.STEP), confirm = false), step.check().plan)
        assertEquals(mapOf("ana" to ChildRelation.BIRTH, "luis" to ChildRelation.STEP), (step.check().summary as EditorSummary.Child).relations)

        val unspecified = half.with(EditorAction.SetRelation("luis", null))
        assertEquals(SavePlan.LinkChild("AL", "mateo", mapOf("ana" to ChildRelation.BIRTH), confirm = false), unspecified.check().plan, "Not specified is an answer that records nothing")
    }

    @Test
    fun aHiddenParentIsNeverAskedAndAnEditKeepsWhatWasRecordedToThem() {
        val hidden = base.copy(unions = base.unions + union("AS", "ana", "secret").copy(children = listOf(childWith("mateo", "ana" to "BIRTH", "secret" to "ADOPTED", version = 3))))
        val draft = open(EditorStart.EditChildLink("AS", "mateo"), hidden)
        assertEquals(listOf("ana"), draft.check(hidden).askedParents)
        val edited = draft.with(EditorAction.SetRelation("ana", ChildRelation.FOSTER), graph = hidden)
        assertEquals(
            SavePlan.UpdateChildRelation("AS", "mateo", 3, mapOf("ana" to ChildRelation.FOSTER, "secret" to ChildRelation.ADOPTED), confirm = false),
            edited.check(hidden).plan,
        )
        // A new link records nothing to a hidden parent.
        val added = open(EditorStart.AddChildTo("AS", "diego"), hidden).with(everyParent(ChildRelation.BIRTH), graph = hidden)
        assertEquals(SavePlan.LinkChild("AS", "diego", mapOf("ana" to ChildRelation.BIRTH), confirm = false), added.check(hidden).plan)
    }

    @Test
    fun reloadingAChildLinkKeepsOnlyTheParentsTheUserChanged() {
        val mixed = base.withUnion("AL") { it.copy(children = listOf(childWith("sofia", "ana" to "BIRTH", "luis" to "BIRTH", version = 5))) }
        val draft = open(EditorStart.EditChildLink("AL", "sofia"), mixed).with(EditorAction.SetRelation("luis", ChildRelation.STEP), graph = mixed)
        // Meanwhile someone recorded Ana as adoptive.
        val latest = mixed.withUnion("AL") { it.copy(children = listOf(childWith("sofia", "ana" to "ADOPTED", "luis" to "BIRTH", version = 6))) }
        val rebased = RelationshipEditor.rebase(draft, latest)
        assertEquals(mapOf("ana" to ChildRelation.ADOPTED, "luis" to ChildRelation.STEP), rebased.relations)
        assertEquals(6, (rebased.check(latest).plan as SavePlan.UpdateChildRelation).version)
    }

    @Test
    fun aStepparentAddsNoBiologicalParentAndRaisesNoWarning() {
        // Sofía has birth parents Ana and Luis; Rosa and Luis raise her (step to Rosa, biological to Luis).
        val draft = open(EditorStart.Shortcut("sofia", RelationshipKind.PARENT))
            .with(choose(PersonSlot.SECOND, "rosa"), EditorAction.SetOtherParent(OtherParent.Person("luis")), EditorAction.SetFamily("LR"))
            .with(EditorAction.SetRelation("rosa", ChildRelation.STEP), EditorAction.SetRelation("luis", ChildRelation.BIRTH))
        assertFalse(draft.check().warnsBiologicalParents)
        assertNotNull(draft.check().plan)
        assertTrue(draft.with(EditorAction.SetRelation("rosa", ChildRelation.BIRTH)).check().warnsBiologicalParents, "Rosa as a third biological parent asks first")
    }

    // --- Siblings (§3.4) -----------------------------------------------------------------------------

    @Test
    fun s9AFullSiblingJoinsTheSiblingsFamily() {
        val draft = open(EditorStart.Shortcut("sofia", RelationshipKind.SIBLING))
            .with(choose(PersonSlot.SECOND, "ines"), EditorAction.SetShared(SharedParents.BOTH), everyParent(ChildRelation.BIRTH))
        assertEquals(SavePlan.LinkChild("AL", "ines", every(ChildRelation.BIRTH, "ana", "luis"), confirm = false), draft.check().plan)
    }

    @Test
    fun s10AHalfSiblingNeverJoinsTheFamilyWithTheOtherSecondParent() {
        val draft = open(EditorStart.Shortcut("sofia", RelationshipKind.SIBLING))
            .with(choose(PersonSlot.SECOND, "diego"), EditorAction.SetShared(SharedParents.ONE))
        assertEquals(setOf(Missing.SHARED_PARENT, Missing.RELATION), draft.check().missing, "no parent is assumed")
        assertEquals(listOf("ana", "luis"), draft.check().siblingParents)

        val withPedro = draft.with(
            EditorAction.SetSharedParent("ana"),
            EditorAction.SetOtherParent(OtherParent.Person("pedro")),
            everyParent(ChildRelation.BIRTH),
        )
        assertEquals(SavePlan.NewFamilyWithChild("ana", "pedro", "diego", every(ChildRelation.BIRTH, "ana", "pedro"), confirm = false), withPedro.check().plan)
        // Unspecified: Ana alone, still not Ana + Luis.
        val alone = withPedro.with(EditorAction.SetOtherParent(OtherParent.Unspecified))
        assertEquals(SavePlan.NewFamilyWithChild("ana", null, "diego", every(ChildRelation.BIRTH, "ana"), confirm = false), alone.check().plan)
        // Choosing Sofía's own other parent: they are full siblings, in Sofía's family.
        val luis = withPedro.with(EditorAction.SetOtherParent(OtherParent.Person("luis")))
        assertTrue(luis.check().ownFamily)
        assertEquals(setOf(Missing.RELATION), luis.check().missing, "Luis's relationship is asked; Pedro's answer isn't his")
        assertEquals(SavePlan.LinkChild("AL", "diego", every(ChildRelation.BIRTH, "ana", "luis"), confirm = false), luis.with(everyParent(ChildRelation.BIRTH)).check().plan)
    }

    @Test
    fun aSiblingWithNoRecordedParentsAsksForAParentFirst() {
        val draft = open(EditorStart.Shortcut("carlos", RelationshipKind.SIBLING))
        assertEquals(EditorProblem.NO_PARENTS, draft.check().problem)
        assertNull(draft.check().plan)
    }

    // --- Choosers ------------------------------------------------------------------------------------

    @Test
    fun choosersLeaveOutPeopleInTheDraftAndPrivatePlaceholders() {
        val draft = open(EditorStart.Shortcut("ana", RelationshipKind.CHILD)).with(choose(PersonSlot.SECOND, "mateo"))
        val everyone = RelationshipEditor.searchResults(draft, base, "").map { it.id }
        assertFalse("ana" in everyone || "mateo" in everyone || "secret" in everyone)
        assertEquals(listOf("tomas"), RelationshipEditor.searchResults(draft, base, " TOM ").map { it.id })
        // Choosing someone already in the draft is refused and keeps the draft.
        val again = draft.with(choose(PersonSlot.OTHER_PARENT, "mateo"))
        assertEquals(EditorError.PICKED_SAME_PERSON, again.error)
        assertNull(again.otherParent)
    }

    @Test
    fun s8TheNewPersonFormSuggestsPeopleAlreadyInTheTree() {
        val withPedro = base.copy(people = base.people.map { if (it.id == "pedro") it.copy(givenNames = "Pedro", surnamePaternal = "Gómez") else it })
        val draft = open(EditorStart.Shortcut("ana", RelationshipKind.PARTNERS), withPedro).with(EditorAction.OpenNewPerson(PersonSlot.SECOND), graph = withPedro)
        val suggestions = RelationshipEditor.duplicateSuggestions(draft, withPedro, NewPersonFields(givenNames = "Pedro", surnamePaternal = "Gomez"))
        assertEquals("pedro", suggestions.first().personId)
        assertEquals(emptyList(), RelationshipEditor.duplicateSuggestions(draft, withPedro, NewPersonFields(givenNames = " ")))
        // The search and new-person views keep the draft and what was typed.
        val typed = draft.with(EditorAction.SetNewPerson(NewPersonFields(givenNames = "Ped")), graph = withPedro)
        val back = typed.copy(view = EditorView.Form).with(EditorAction.OpenNewPerson(PersonSlot.SECOND), graph = withPedro)
        assertEquals("Ped", (back.view as EditorView.NewPerson).fields.givenNames)
        assertEquals(RelationshipKind.PARTNERS, back.kind)
    }

    // --- FT-115: starting from a family or an empty spot, and the draft's preview ----------------

    @Test
    fun aDropOnACouplesDotPreselectsTheirFamilyWithTheDroppedPersonAsChild() {
        val draft = open(EditorStart.AddChildTo("AL", child = "mateo"))
        assertEquals("AL", draft.startFamily)
        assertEquals(RelationshipKind.CHILD, draft.kind)
        assertEquals("mateo", draft.second)
        assertEquals(OtherParent.Person("luis"), draft.otherParent)
        assertEquals(setOf(Missing.RELATION), draft.check().missing, "only the relationship to the family is asked")
        assertFalse(draft.changed)

        val ready = draft.with(everyParent(ChildRelation.ADOPTED))
        assertEquals(SavePlan.LinkChild("AL", "mateo", every(ChildRelation.ADOPTED, "ana", "luis"), false), ready.check().plan)
        assertEquals(EditorSummary.Child("mateo", every(ChildRelation.ADOPTED, "ana", "luis"), listOf("ana", "luis"), newFamily = false), ready.check().summary)
    }

    @Test
    fun aDropOfAPartnerOnTheirOwnFamilyLeavesTheChildToChoose() {
        val draft = open(EditorStart.AddChildTo("AL", child = "luis"))
        assertNull(draft.second)
        assertTrue(Missing.SECOND in draft.check().missing)
        // A one-parent family: the other parent is Unspecified, never invented.
        val single = open(EditorStart.AddChildTo("G"))
        assertEquals(OtherParent.Unspecified, single.otherParent)
        assertEquals("G", single.familyId)
        // A family that isn't in the tree any more opens nothing.
        assertNull(RelationshipEditor.open(1, "t", EditorStart.AddChildTo("gone"), base))
    }

    @Test
    fun aDropOnEmptyCanvasOpensTheShortPersonFormForTheChosenRelationship() {
        val draft = open(EditorStart.NewPersonAs("ana", RelationshipKind.PARENT))
        assertEquals(EditorView.NewPerson(PersonSlot.SECOND), draft.view)
        assertEquals(RelationshipKind.PARENT, draft.kind)
        assertNull(draft.second)
        assertNull(RelationshipEditor.open(1, "t", EditorStart.NewPersonAs("ana", RelationshipKind.SIBLING), base))
    }

    @Test
    fun theDraftShapeFollowsWhatSaveWouldRecord() {
        fun shape(draft: RelationshipDraft) = RelationshipEditor.draftShape(draft, draft.check())

        // Nothing until both people are known; then a line between them, before the direction is chosen.
        val connect = open(EditorStart.Connect("carlos"))
        assertNull(shape(connect))
        assertEquals(DraftShape.Between("carlos", "elena"), shape(connect.with(choose(PersonSlot.SECOND, "elena"))))

        // A child of Ana and Luis's existing family hangs from that family.
        val child = open(EditorStart.AddChildTo("AL", child = "mateo"))
        assertEquals(DraftShape.ChildOf("mateo", listOf("ana", "luis"), "AL"), shape(child))

        // A new family of Ana and Pedro for Diego: no family yet.
        val half = open(EditorStart.Shortcut("ana", RelationshipKind.CHILD))
            .with(choose(PersonSlot.SECOND, "diego"), EditorAction.SetOtherParent(OtherParent.Person("pedro")))
        assertEquals(DraftShape.ChildOf("diego", listOf("ana", "pedro"), null), shape(half))

        // Refused drafts and edits of saved records draw nothing.
        val cycle = open(EditorStart.Shortcut("sofia", RelationshipKind.CHILD))
            .with(choose(PersonSlot.SECOND, "ana"), EditorAction.SetOtherParent(OtherParent.Unspecified))
        assertNull(shape(cycle))
        assertNull(shape(open(EditorStart.EditPartnership("AL"))))
    }

    @Test
    fun theOriginIsTheCardThatStartedTheFlowWhateverTheRoles() {
        // PR #45 review: a person dropped on a family is the child, not the draft's first person.
        val dropped = open(EditorStart.AddChildTo("AL", "elena"))
        assertEquals("ana", dropped.first)
        assertEquals("elena", dropped.origin)
        assertEquals("elena", dropped.with(EditorAction.Swap).origin, "a role swap keeps it")

        assertEquals("sofia", open(EditorStart.Connect("sofia")).origin)
        assertEquals("rosa", open(EditorStart.Shortcut("rosa", RelationshipKind.PARENT)).origin)
        assertEquals("ana", open(EditorStart.NewPersonAs("ana", RelationshipKind.CHILD)).origin)
        assertNull(open(EditorStart.AddChildTo("AL")).origin, "from the family details: no card")
        assertNull(open(EditorStart.EditPartnership("AL")).origin)
        assertNull(open(EditorStart.EditChildLink("AL", "sofia")).origin)
    }
    @Test
    fun theDateInputsReportIsWhatSaveSends() {
        // FT-131: the UI reads typed text in the person's format; the state keeps its ISO value or its problem.
        val partners = open(EditorStart.Shortcut("carlos", RelationshipKind.PARTNERS))
            .with(choose(PersonSlot.SECOND, "elena"), EditorAction.SetType(UnionType.MARRIED), EditorAction.SetEnded(true))
        val typed = partners.with(
            EditorAction.SetStartDate(DateFieldValue(text = "12/03/1998", iso = "1998-03-12")),
            EditorAction.SetEndDate(DateFieldValue(text = "hacia 2012", iso = "2012~")),
        )
        val plan = typed.check().plan as SavePlan.Partnership
        assertEquals("1998-03-12", plan.startDate)
        assertEquals("2012~", plan.endDate)
        val impossible = partners.with(EditorAction.SetStartDate(DateFieldValue(text = "31/02/1998", problem = com.moxietech.family_tree.format.DateEntry.Problem.IMPOSSIBLE)))
        assertEquals(EditorProblem.INVALID_DATE, impossible.check().problem)
        assertNull(impossible.check().plan)
        // An end date typed and then "not ended": it doesn't count, and it can't block Save.
        val notEnded = partners.with(EditorAction.SetEndDate(DateFieldValue(text = "x", problem = com.moxietech.family_tree.format.DateEntry.Problem.UNREADABLE)), EditorAction.SetEnded(false))
        assertNull((notEnded.check().plan as SavePlan.Partnership).endDate)
    }
}
