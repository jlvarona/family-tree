package com.moxietech.family_tree.life

import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.domain.EventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LifeFactsTest {

    @Test
    fun onlyCertainConflictsAreOutOfOrder() {
        assertTrue(LifeDates.outOfOrder("1901-03-12", "1890"))
        assertTrue(LifeDates.outOfOrder("1901", "1900-12-31"))
        // Overlapping uncertain windows pass.
        assertFalse(LifeDates.outOfOrder("1890~", "1889"))
        assertFalse(LifeDates.outOfOrder("[1880..1885]", "1882"))
        assertFalse(LifeDates.outOfOrder("1900", "1900"))
        // Same day is possible.
        assertFalse(LifeDates.outOfOrder("1900-05-01", "1900-05-01"))
        // Open ends, unknown and unreadable dates pass.
        assertFalse(LifeDates.outOfOrder("[..1890]", "1850"))
        assertTrue(LifeDates.outOfOrder("[1890..]", "1850"))
        assertFalse(LifeDates.outOfOrder(null, "1850"))
        assertFalse(LifeDates.outOfOrder("1900", null))
        assertFalse(LifeDates.outOfOrder("not a date", "1850"))
        // A "before" death bound and an "after" birth bound.
        assertTrue(LifeDates.outOfOrder("[1901..]", "[..1900]"))
        // BC years.
        assertTrue(LifeDates.outOfOrder("-0010", "-0044"))
        assertFalse(LifeDates.outOfOrder("-0044", "-0010"))
    }

    @Test
    fun onlyPairsTheSaveTouchesCount() {
        val oldBirth = LifeDate("1950", changed = false)
        val oldDeath = LifeDate("1940", changed = false)
        assertFalse(LifeDates.outOfOrder(listOf(oldBirth), listOf(oldDeath)))
        assertTrue(LifeDates.outOfOrder(listOf(oldBirth.copy(changed = true)), listOf(oldDeath)))
        assertTrue(LifeDates.outOfOrder(listOf(oldBirth), listOf(oldDeath.copy(changed = true))))
        // Two recorded births: a new death conflicting with either is out of order.
        assertTrue(LifeDates.outOfOrder(listOf(LifeDate("1900"), LifeDate("1960")), listOf(LifeDate("1950", changed = true))))
        assertFalse(LifeDates.outOfOrder(emptyList(), listOf(LifeDate("1950", changed = true))))
    }

    @Test
    fun problemsOfASave() {
        fun problems(
            wasLiving: Boolean = false,
            isLiving: Boolean = false,
            setsDeath: Boolean = false,
            deathsKept: Int = 0,
            births: List<LifeDate> = emptyList(),
            deaths: List<LifeDate> = emptyList(),
        ) = LifeDates.problems(wasLiving, isLiving, setsDeath, deathsKept, births, deaths)

        assertEquals(emptySet(), problems())
        // Deceased with an unknown death date.
        assertEquals(emptySet(), problems(wasLiving = true, isLiving = false))
        assertEquals(setOf(LifeProblem.DEATH_WHILE_LIVING), problems(isLiving = true, wasLiving = true, setsDeath = true, deathsKept = 1))
        assertEquals(setOf(LifeProblem.LIVING_WITH_DEATH_RECORD), problems(wasLiving = false, isLiving = true, deathsKept = 1))
        // Removing the death event in the same save resolves it.
        assertEquals(emptySet(), problems(wasLiving = false, isLiving = true, deathsKept = 0))
        // An inconsistency already stored (living with a death record) doesn't block other edits.
        assertEquals(emptySet(), problems(wasLiving = true, isLiving = true, deathsKept = 1))
        assertEquals(
            setOf(LifeProblem.OUT_OF_ORDER),
            problems(births = listOf(LifeDate("1950", changed = true)), deaths = listOf(LifeDate("1940"))),
        )
    }

    @Test
    fun recordedPicksThePersonsEventsOfOneType() {
        fun event(id: String, person: String?, type: EventType) =
            EventDto(id, "t", person, if (person == null) "u" else null, type.name, null, null, null, 1)
        val events = listOf(
            event("1", "p", EventType.BIRTH),
            event("2", "p", EventType.DEATH),
            event("3", "q", EventType.BIRTH),
            event("4", null, EventType.BIRTH),
            event("5", "p", EventType.BIRTH),
        )
        assertEquals(listOf("1", "5"), LifeDates.recorded(events, "p", EventType.BIRTH).map { it.id })
        assertEquals(listOf("2"), LifeDates.recorded(events, "p", EventType.DEATH).map { it.id })
    }
}
