package com.moxietech.family_tree.life

import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.domain.EventType
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.validation.Validation

/** FT-132: one BIRTH or DEATH date as it would be after a save: [iso] (null when unknown), and whether this save [changed] it. */
data class LifeDate(val iso: String?, val changed: Boolean = false)

/** FT-132: why a person save's life dates can't be saved as they are. */
enum class LifeProblem {
    /** A birth certainly after a death ([LifeDates.outOfOrder]). */
    OUT_OF_ORDER,

    /** The save records a death date for someone it leaves living. */
    DEATH_WHILE_LIVING,

    /** A deceased person is marked living while a death event stays recorded. */
    LIVING_WITH_DEATH_RECORD,
}

/**
 * FT-132: the rules for a person's life dates, shared by the server (which enforces them) and
 * the clients (which explain them before Save). Life dates are the person's BIRTH and DEATH
 * events; nothing here invents a date, picks between conflicting events or reads a death from
 * a relationship's end.
 */
object LifeDates {

    /** A person's recorded events of [type] (BIRTH or DEATH), in the order given. */
    fun recorded(events: List<EventDto>, personId: String, type: EventType): List<EventDto> =
        events.filter { it.personId == personId && it.type == type.name }

    /**
     * Certainly out of order: the earliest the birth could be is after the latest the death could
     * be. Uncertain dates whose windows overlap, open ends, unknown and unreadable dates pass
     * (the same rule as a union's start and end, `Validation.validateDateOrder`).
     */
    fun outOfOrder(birth: String?, death: String?): Boolean {
        val b = birth?.let(IsoDates::toGedcomDate) ?: return false
        val d = death?.let(IsoDates::toGedcomDate) ?: return false
        return Validation.validateDateOrder(b, d).isNotEmpty()
    }

    /**
     * Whether a pair this save touches is certainly out of order. Pairs of dates the save leaves
     * as they were are not its concern: an existing inconsistency doesn't block an unrelated edit.
     */
    fun outOfOrder(births: List<LifeDate>, deaths: List<LifeDate>): Boolean =
        births.any { b -> deaths.any { d -> (b.changed || d.changed) && outOfOrder(b.iso, d.iso) } }

    /**
     * What blocks a save. [wasLiving] and [isLiving] are the living flag before and after;
     * [setsDeath] whether the save creates a death event or changes one's date; [deathsKept] how
     * many death events stay recorded after it; [births] and [deaths] the dates after it.
     */
    fun problems(
        wasLiving: Boolean,
        isLiving: Boolean,
        setsDeath: Boolean,
        deathsKept: Int,
        births: List<LifeDate>,
        deaths: List<LifeDate>,
    ): Set<LifeProblem> = buildSet {
        if (isLiving && setsDeath) add(LifeProblem.DEATH_WHILE_LIVING)
        if (isLiving && !wasLiving && deathsKept > 0) add(LifeProblem.LIVING_WITH_DEATH_RECORD)
        if (outOfOrder(births, deaths)) add(LifeProblem.OUT_OF_ORDER)
    }
}
