package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.LifeEventChange
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.SavePersonRequest
import com.moxietech.family_tree.api.UpdatePersonRequest
import com.moxietech.family_tree.domain.EventType
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.life.LifeDate
import com.moxietech.family_tree.life.LifeDates
import com.moxietech.family_tree.life.LifeProblem
import com.moxietech.family_tree.validation.Validation

/**
 * FT-132: one life event field (birth or death) of the Edit person form, over the person's
 * [recorded] events of that type. With one recorded event the field edits it; with none, a date
 * records a new one; with several, nothing is chosen for the user: they pick the one to edit
 * ([chosen]) and the others stay as they are.
 */
data class LifeField(
    val recorded: List<EventDto> = emptyList(),
    /** The recorded event the date edits; null when none is recorded (a new one) or, with several, until one is chosen. */
    val chosen: String? = null,
    val date: DateFieldValue = DateFieldValue(),
    /** For the death of someone being marked living: remove [chosen] in the same save. */
    val remove: Boolean = false,
    /**
     * After *Load the latest*: the event the typed [date] was for is gone (or one was recorded
     * meanwhile where a new event was being typed). The date is kept but applies to nothing until
     * the user chooses a recorded event; it never moves to another event by itself.
     */
    val orphaned: Boolean = false,
) {
    val several: Boolean get() = recorded.size > 1
    val chosenEvent: EventDto? get() = recorded.firstOrNull { it.id == chosen }

    /** Whether the date input is offered: one event to edit, or none recorded yet. */
    val editable: Boolean get() = chosenEvent != null || recorded.isEmpty()

    /** Picks the recorded event [eventId] to edit, showing its stored date; an [orphaned] typed date applies to it instead. */
    fun choose(eventId: String): LifeField {
        val event = recorded.firstOrNull { it.id == eventId } ?: return this
        if (orphaned) return copy(chosen = event.id, orphaned = false, remove = false)
        return copy(chosen = event.id, date = DateFieldValue.stored(event.date?.value), remove = false)
    }

    companion object {
        fun of(recorded: List<EventDto>): LifeField =
            if (recorded.size == 1) LifeField(recorded).choose(recorded.single().id) else LifeField(recorded)
    }
}

/** FT-132: why a person form can't be saved yet; each is explained next to its field. */
enum class PersonFormProblem {
    NAME_REQUIRED,
    BIRTH_DATE_INVALID,
    DEATH_DATE_INVALID,

    /** The birth is certainly after the death (`:core` `LifeDates.outOfOrder`). */
    OUT_OF_ORDER,

    /** Marked living while the one recorded death stays: tick *Remove the recorded death*. */
    DEATH_RECORDED,

    /** Marked living while several deaths are recorded; this form removes one at most. */
    SEVERAL_DEATHS_RECORDED,

    /** The birth being changed was removed meanwhile ([LifeField.orphaned]): choose which recorded birth the date is for. */
    BIRTH_EVENT_REMOVED,

    /** As [BIRTH_EVENT_REMOVED], for the death. */
    DEATH_EVENT_REMOVED,
}

/** FT-132: why the server refused a person save, or couldn't be reached. */
enum class PersonEditError {
    /** A `409` without a code: the person or one of their events changed meanwhile. The form was reloaded; typed values kept. */
    CHANGED,

    /** *Load the latest* couldn't read the person again; the conflict is still open. */
    CHANGED_OFFLINE,
    OUT_OF_ORDER,
    DEATH_RECORDED,
    INVALID_DATE,

    /** Part of the save needed approval and part didn't (a person hidden from the caller). */
    NEEDS_APPROVAL_COMBINED,

    /** Offline or unreachable: nothing was saved, and nothing is sent later. */
    OFFLINE,
    FORBIDDEN,
    NOT_FOUND,
    INVALID,
    SERVER,
}

/** FT-132: a save sent, with the request ID reused while the same save is sent again. */
data class SentPersonSave(val request: SavePersonRequest, val requestId: String)

/**
 * FT-132: one opening of the Edit person form on a person page ([AppState.personEditor]). Session
 * memory only: dropped on sign-out, on leaving the person page and when edit access is lost.
 */
data class PersonEditorState(
    val id: Long,
    val treeId: String,
    val personId: String,
    /** The person as read when the form opened (or after *Load the latest*): versions and stored values. */
    val original: PersonDto,
    val fields: PersonInput,
    val birth: LifeField,
    val death: LifeField,
    val saving: Boolean = false,
    val error: PersonEditError? = null,
    /** Save was pressed: problems are shown and the first one brought into view. */
    val showProblems: Boolean = false,
    /** Cancel or Back with changes: *Discard your changes?* is asked. */
    val confirmDiscard: Boolean = false,
    val sent: SentPersonSave? = null,
) {
    /** Something typed differs from what is stored (a typed date that can't be read counts too). */
    val changed: Boolean
        get() = PersonEditor.check(this).changes || birth.orphaned || death.orphaned ||
            (birth.editable && birth.date.invalid) ||
            (!fields.isLiving && death.editable && death.date.invalid)
}

/** What a person form would save, and what keeps it from being saved. */
data class PersonEditCheck(
    val problems: Set<PersonFormProblem>,
    /** The save to send; null while there are problems. */
    val request: SavePersonRequest?,
    /** Whether the save changes anything (an unchanged save sends nothing). */
    val changes: Boolean,
)

/**
 * FT-132: the person form's rules, pure (the controller sends what [check] builds). Life dates are
 * the person's BIRTH and DEATH events: a date is never invented, a death never read from a
 * relationship's end, and between several recorded events nothing is chosen for the user. The
 * checks are `:core` `LifeDates`, the same the server enforces.
 */
object PersonEditor {

    fun open(id: Long, treeId: String, person: PersonDto, events: List<EventDto>): PersonEditorState = PersonEditorState(
        id = id,
        treeId = treeId,
        personId = person.id,
        original = person,
        fields = fieldsOf(person),
        birth = LifeField.of(LifeDates.recorded(events, person.id, EventType.BIRTH)),
        death = LifeField.of(LifeDates.recorded(events, person.id, EventType.DEATH)),
    )

    /**
     * After a conflict, the person and events as they are now. Only what the user actually
     * changed (relative to what the form had loaded) is kept; every untouched field and life
     * date takes the latest stored value, so newly loaded data never turns into a change on the
     * next Save. Versions and recorded events are the new ones. A chosen event that is gone is
     * unchosen; a new single recorded event is chosen, with the date the user typed if they did.
     */
    fun rebase(state: PersonEditorState, person: PersonDto, events: List<EventDto>): PersonEditorState {
        fun rebased(field: LifeField, type: EventType): LifeField {
            val recorded = LifeDates.recorded(events, person.id, type)
            val loaded = field.chosenEvent?.date?.value
            val dateEdited = field.orphaned || field.date.invalid || field.date.iso != loaded ||
                (field.chosenEvent == null && !field.date.text.isNullOrBlank())
            val kept = field.chosen?.takeIf { id -> recorded.any { it.id == id } }
            if (dateEdited) {
                // The typed date stays tied to the event it was typed for (PR #55 review).
                return when {
                    kept != null -> field.copy(recorded = recorded, chosen = kept, orphaned = false)
                    recorded.isEmpty() -> field.copy(recorded = recorded, chosen = null, orphaned = false, remove = false)
                    else -> field.copy(recorded = recorded, chosen = null, orphaned = true, remove = false)
                }
            }
            val fresh = kept?.let { LifeField(recorded).choose(it) } ?: LifeField.of(recorded)
            // A removal ticked for an event that is gone is dropped: the user ticks the one now recorded.
            return if (field.remove && kept != null) fresh.copy(remove = true) else fresh
        }
        val loaded = fieldsOf(state.original)
        val latest = fieldsOf(person)
        val typed = state.fields
        fun <T> keep(field: (PersonInput) -> T): T = if (field(typed) != field(loaded)) field(typed) else field(latest)
        return state.copy(
            original = person,
            fields = typed.copy(
                givenNames = keep { it.givenNames },
                surnamePaternal = keep { it.surnamePaternal },
                surnameMaternal = keep { it.surnameMaternal },
                sex = keep { it.sex },
                isLiving = keep { it.isLiving },
                bio = keep { it.bio },
            ),
            birth = rebased(state.birth, EventType.BIRTH),
            death = rebased(state.death, EventType.DEATH),
            sent = null,
        )
    }

    fun fieldsOf(person: PersonDto): PersonInput = PersonInput(
        givenNames = person.givenNames,
        surnamePaternal = person.surnamePaternal.orEmpty(),
        surnameMaternal = person.surnameMaternal.orEmpty(),
        sex = Sex.entries.firstOrNull { it.name == person.sex } ?: Sex.UNKNOWN,
        isLiving = person.isLiving,
        bio = person.bio.orEmpty(),
    )

    fun check(state: PersonEditorState): PersonEditCheck {
        val fields = state.fields
        val problems = mutableSetOf<PersonFormProblem>()
        if (Validation.validatePersonName(fields.givenNames).isNotEmpty()) problems += PersonFormProblem.NAME_REQUIRED
        if (state.birth.editable && state.birth.date.invalid) problems += PersonFormProblem.BIRTH_DATE_INVALID
        if (!fields.isLiving && state.death.editable && state.death.date.invalid) problems += PersonFormProblem.DEATH_DATE_INVALID
        if (state.birth.orphaned) problems += PersonFormProblem.BIRTH_EVENT_REMOVED
        if (!fields.isLiving && state.death.orphaned) problems += PersonFormProblem.DEATH_EVENT_REMOVED

        val birth = change(state.birth, living = false)
        val death = change(state.death, living = fields.isLiving)
        val deaths = state.death.recorded
        val lifeProblems = LifeDates.problems(
            wasLiving = state.original.isLiving,
            isLiving = fields.isLiving,
            setsDeath = death != null && !death.remove && death.date != null,
            deathsKept = deaths.size - (if (death?.remove == true) 1 else 0) + (if (death != null && death.eventId == null) 1 else 0),
            births = after(state.birth, birth),
            deaths = after(state.death, death),
        )
        if (LifeProblem.OUT_OF_ORDER in lifeProblems) problems += PersonFormProblem.OUT_OF_ORDER
        if (LifeProblem.LIVING_WITH_DEATH_RECORD in lifeProblems) {
            problems += if (deaths.size > 1) PersonFormProblem.SEVERAL_DEATHS_RECORDED else PersonFormProblem.DEATH_RECORDED
        }

        val person = personRequest(state)
        val original = state.original
        val personChanged = person.givenNames != original.givenNames ||
            person.surnamePaternal != original.surnamePaternal ||
            person.surnameMaternal != original.surnameMaternal ||
            person.sex != original.sex ||
            person.isLiving != original.isLiving ||
            person.bio != original.bio
        val changes = personChanged || birth != null || death != null
        val request = if (problems.isEmpty()) SavePersonRequest(person, birth, death) else null
        return PersonEditCheck(problems, request, changes)
    }

    /** The person's fields as sent: an untouched field is sent exactly as stored, so it never counts as a change. */
    private fun personRequest(state: PersonEditorState): UpdatePersonRequest {
        val fields = state.fields
        val stored = fieldsOf(state.original)
        val original = state.original
        return UpdatePersonRequest(
            givenNames = if (fields.givenNames == stored.givenNames) original.givenNames else fields.givenNames.trim(),
            surnamePaternal = if (fields.surnamePaternal == stored.surnamePaternal) original.surnamePaternal else fields.surnamePaternal.trim().ifEmpty { null },
            surnameMaternal = if (fields.surnameMaternal == stored.surnameMaternal) original.surnameMaternal else fields.surnameMaternal.trim().ifEmpty { null },
            sex = fields.sex.name,
            isLiving = fields.isLiving,
            bio = if (fields.bio == stored.bio) original.bio else fields.bio.ifBlank { null },
            version = original.version,
        )
    }

    /**
     * The change to one life field: a new event for a date typed where none is recorded, the
     * chosen event's new date (clearing it keeps the event), or its removal. For someone marked
     * living only a removal of the death is sent; a typed death date is not.
     */
    private fun change(field: LifeField, living: Boolean): LifeEventChange? {
        val event = field.chosenEvent
        if (event == null) {
            if (living || field.recorded.isNotEmpty()) return null
            return field.date.iso?.takeIf { !field.date.invalid }?.let { LifeEventChange(date = it) }
        }
        if (living) return if (field.remove) LifeEventChange(event.id, event.version, remove = true) else null
        if (field.date.invalid) return null
        return if (field.date.iso != event.date?.value) LifeEventChange(event.id, event.version, date = field.date.iso) else null
    }

    private fun after(field: LifeField, change: LifeEventChange?): List<LifeDate> =
        field.recorded.mapNotNull { event ->
            when {
                change == null || change.eventId != event.id -> LifeDate(event.date?.value)
                change.remove -> null
                else -> LifeDate(change.date, changed = true)
            }
        } + listOfNotNull(change?.takeIf { it.eventId == null }?.let { LifeDate(it.date, changed = true) })

    /** FT-132: what keeps a new person (Add person, or *New person…* in the relationship editor) from being saved. */
    fun problemsOfNew(input: PersonInput): Set<PersonFormProblem> = buildSet {
        if (Validation.validatePersonName(input.givenNames).isNotEmpty()) add(PersonFormProblem.NAME_REQUIRED)
        if (input.birthDate.invalid) add(PersonFormProblem.BIRTH_DATE_INVALID)
        if (!input.isLiving && input.deathDate.invalid) add(PersonFormProblem.DEATH_DATE_INVALID)
        if (!input.isLiving && LifeDates.outOfOrder(input.birthDate.iso, input.deathDate.iso)) add(PersonFormProblem.OUT_OF_ORDER)
    }

    /** The create request of a new person without problems ([problemsOfNew]); a death date only for someone deceased. */
    fun createRequest(input: PersonInput, requestId: String?): CreatePersonRequest = CreatePersonRequest(
        givenNames = input.givenNames.trim(),
        surnamePaternal = input.surnamePaternal.trim().ifEmpty { null },
        surnameMaternal = input.surnameMaternal.trim().ifEmpty { null },
        sex = input.sex.name,
        isLiving = input.isLiving,
        birthDate = input.birthDate.iso,
        deathDate = input.deathDate.iso.takeIf { !input.isLiving },
        requestId = requestId,
    )
}
