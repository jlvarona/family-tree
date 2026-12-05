package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.LifeEventChange
import com.moxietech.family_tree.domain.Sex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.moxietech.family_tree.event as eventOf
import com.moxietech.family_tree.person as personOf

/** FT-132: the person form's rules (life dates as BIRTH/DEATH events, never invented or chosen for the user). */
class PersonEditorTest {

    private val rosa = personOf("rosa", "Rosa", living = false).copy(version = 4)
    private val birth = eventOf("b1", "rosa", "BIRTH", "1890~").copy(version = 2)
    private val death = eventOf("d1", "rosa", "DEATH", "1960").copy(version = 3)

    private fun open(vararg events: com.moxietech.family_tree.api.EventDto) = PersonEditor.open(1, "t", rosa, events.toList())

    @Test
    fun anUnchangedFormSendsNothingAndUntouchedFieldsKeepTheirStoredValues() {
        val state = open(birth, death)
        val check = PersonEditor.check(state)
        assertFalse(check.changes)
        assertFalse(state.changed)
        assertEquals(rosa.bio, check.request!!.person.bio)
        assertEquals(4, check.request!!.person.version)
        assertNull(check.request!!.birth)
    }

    @Test
    fun oneRecordedEventIsEditedAndNoneRecordedMakesANewOne() {
        val edited = open(birth, death).let { it.copy(birth = it.birth.copy(date = DateFieldValue.written("1891"))) }
        assertEquals(LifeEventChange("b1", 2, date = "1891"), PersonEditor.check(edited).request!!.birth)

        val fresh = open().let { it.copy(birth = it.birth.copy(date = DateFieldValue.written("12 Mar 1901"))) }
        assertEquals(LifeEventChange(date = "1901-03-12"), PersonEditor.check(fresh).request!!.birth)

        // Clearing a recorded date keeps the event; an empty field with none recorded sends nothing.
        val cleared = open(birth).let { it.copy(birth = it.birth.copy(date = DateFieldValue())) }
        assertEquals(LifeEventChange("b1", 2, date = null), PersonEditor.check(cleared).request!!.birth)
        assertNull(PersonEditor.check(open()).request!!.birth)
    }

    @Test
    fun withSeveralRecordedDatesNothingIsChosenForTheUser() {
        val other = eventOf("b2", "rosa", "BIRTH", "1892").copy(version = 5)
        val state = open(birth, other)
        assertTrue(state.birth.several)
        assertNull(state.birth.chosen)
        assertFalse(state.birth.editable)
        assertNull(PersonEditor.check(state).request!!.birth)

        val chosen = state.copy(birth = state.birth.choose("b2"))
        assertEquals("1892", chosen.birth.date.iso)
        val changed = chosen.copy(birth = chosen.birth.copy(date = DateFieldValue.written("1893")))
        assertEquals(LifeEventChange("b2", 5, date = "1893"), PersonEditor.check(changed).request!!.birth)
    }

    @Test
    fun invalidAndCertainlyOutOfOrderDatesBlockTheSave() {
        val invalid = open().let { it.copy(birth = it.birth.copy(date = DateFieldValue.written("31 Feb 1900"))) }
        assertEquals(setOf(PersonFormProblem.BIRTH_DATE_INVALID), PersonEditor.check(invalid).problems)
        assertNull(PersonEditor.check(invalid).request)
        assertTrue(invalid.changed)

        val late = open(birth, death).let { it.copy(birth = it.birth.copy(date = DateFieldValue.written("1970"))) }
        assertEquals(setOf(PersonFormProblem.OUT_OF_ORDER), PersonEditor.check(late).problems)

        // Overlapping uncertain dates are possible.
        val close = open(birth, death).let { it.copy(death = it.death.copy(date = DateFieldValue.written("1889"))) }
        assertEquals(emptySet(), PersonEditor.check(close).problems)
    }

    @Test
    fun markingSomeoneLivingNeedsTheRecordedDeathRemoved() {
        val living = open(birth, death).let { it.copy(fields = it.fields.copy(isLiving = true)) }
        assertEquals(setOf(PersonFormProblem.DEATH_RECORDED), PersonEditor.check(living).problems)

        val removed = living.copy(death = living.death.copy(remove = true))
        val request = PersonEditor.check(removed).request!!
        assertTrue(request.person.isLiving)
        assertEquals(LifeEventChange("d1", 3, remove = true), request.death)

        val twoDeaths = PersonEditor.open(1, "t", rosa, listOf(death, eventOf("d2", "rosa", "DEATH", "1961")))
            .let { it.copy(fields = it.fields.copy(isLiving = true)) }
        assertEquals(setOf(PersonFormProblem.SEVERAL_DEATHS_RECORDED), PersonEditor.check(twoDeaths).problems)

        // Deceased with an unknown death date is fine, and a typed death date isn't sent for someone living.
        val deceased = PersonEditor.open(1, "t", personOf("p", living = true), emptyList()).let { it.copy(fields = it.fields.copy(isLiving = false)) }
        assertEquals(emptySet(), PersonEditor.check(deceased).problems)
        val back = deceased.copy(death = deceased.death.copy(date = DateFieldValue.written("1990")), fields = deceased.fields.copy(isLiving = true))
        assertNull(PersonEditor.check(back).request!!.death)
    }

    @Test
    fun aRebaseKeepsWhatWasTypedAgainstTheNewVersions() {
        val typed = open(birth).let { it.copy(fields = it.fields.copy(givenNames = "Rosalía", sex = Sex.FEMALE), birth = it.birth.copy(date = DateFieldValue.written("1891"))) }
        val rebased = PersonEditor.rebase(typed, rosa.copy(version = 5), listOf(birth.copy(version = 7)))
        assertEquals("Rosalía", rebased.fields.givenNames)
        assertEquals(LifeEventChange("b1", 7, date = "1891"), PersonEditor.check(rebased).request!!.birth)
        assertEquals(5, PersonEditor.check(rebased).request!!.person.version)

        // The chosen event is gone: nothing stays chosen against a record that no longer exists.
        val gone = PersonEditor.rebase(typed, rosa.copy(version = 5), emptyList())
        assertNull(gone.birth.chosen)
        assertEquals(LifeEventChange(date = "1891"), PersonEditor.check(gone).request!!.birth)
    }

    @Test
    fun aDateEditNeverMovesToAnotherEventWhenItsEventIsRemoved() {
        val other = eventOf("b2", "rosa", "BIRTH", "1900").copy(version = 5)
        val typed = open(birth, other).let { it.copy(birth = it.birth.choose("b1").copy(date = DateFieldValue.written("1891"))) }
        // Another editor removed b1; only b2 is left.
        val rebased = PersonEditor.rebase(typed, rosa.copy(version = 5), listOf(other))
        assertTrue(rebased.birth.orphaned)
        assertNull(rebased.birth.chosen)
        assertEquals("1891", rebased.birth.date.iso)
        assertTrue(rebased.changed)
        val blocked = PersonEditor.check(rebased)
        assertEquals(setOf(PersonFormProblem.BIRTH_EVENT_REMOVED), blocked.problems)
        assertNull(blocked.request)

        // Only an explicit choice applies the kept date to the surviving birth.
        val chosen = rebased.copy(birth = rebased.birth.choose("b2"))
        assertEquals(LifeEventChange("b2", 5, date = "1891"), PersonEditor.check(chosen).request!!.birth)

        // A new date typed where none was recorded doesn't land on a birth recorded meanwhile.
        val fresh = open().let { it.copy(birth = it.birth.copy(date = DateFieldValue.written("1891"))) }
        val recordedMeanwhile = PersonEditor.rebase(fresh, rosa.copy(version = 5), listOf(other))
        assertTrue(recordedMeanwhile.birth.orphaned)
        assertNull(PersonEditor.check(recordedMeanwhile).request)
    }

    @Test
    fun aRebaseRefreshesWhatTheUserDidntTouch() {
        // Opened with no birth; only the name was changed here.
        val typed = PersonEditor.open(1, "t", rosa, emptyList()).let { it.copy(fields = it.fields.copy(givenNames = "Rosalía")) }
        // Meanwhile another editor recorded a birth and changed the sex and life story.
        val remote = rosa.copy(version = 5, sex = "FEMALE", bio = "Their note")
        val newBirth = eventOf("b9", "rosa", "BIRTH", "1888").copy(version = 1)
        val rebased = PersonEditor.rebase(typed, remote, listOf(newBirth, death))

        assertEquals("Rosalía", rebased.fields.givenNames)
        assertEquals(Sex.FEMALE, rebased.fields.sex)
        assertEquals("Their note", rebased.fields.bio)
        assertEquals("b9", rebased.birth.chosen)
        assertEquals("1888", rebased.birth.date.iso)
        val request = PersonEditor.check(rebased).request!!
        // Only the name is sent as a change: the new birth isn't cleared, the new sex isn't undone.
        assertNull(request.birth)
        assertNull(request.death)
        assertEquals("FEMALE", request.person.sex)
        assertEquals("Their note", request.person.bio)
        assertEquals("Rosalía", request.person.givenNames)
        assertEquals(5, request.person.version)
    }

    @Test
    fun aNewPersonsDatesAreCheckedAndADeathDateIsSentOnlyForSomeoneNotLiving() {
        val input = PersonInput("Ana", "", "", Sex.FEMALE, isLiving = true, birthDate = DateFieldValue.written("1950"), deathDate = DateFieldValue.written("1940"))
        assertEquals(emptySet(), PersonEditor.problemsOfNew(input))
        assertNull(PersonEditor.createRequest(input, "r").deathDate)
        val deceased = input.copy(isLiving = false)
        assertEquals(setOf(PersonFormProblem.OUT_OF_ORDER), PersonEditor.problemsOfNew(deceased))
        assertEquals(
            setOf(PersonFormProblem.NAME_REQUIRED, PersonFormProblem.BIRTH_DATE_INVALID),
            PersonEditor.problemsOfNew(input.copy(givenNames = " ", birthDate = DateFieldValue.written("nope"))),
        )
        val request = PersonEditor.createRequest(deceased.copy(deathDate = DateFieldValue.written("1999")), "r")
        assertEquals("1950", request.birthDate)
        assertEquals("1999", request.deathDate)
        assertEquals("r", request.requestId)
    }
}
