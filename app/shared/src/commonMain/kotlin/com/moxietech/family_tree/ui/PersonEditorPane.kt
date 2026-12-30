package com.moxietech.family_tree.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.state.DateFieldValue
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.LifeField
import com.moxietech.family_tree.state.PersonEditError
import com.moxietech.family_tree.state.PersonEditor
import com.moxietech.family_tree.state.PersonEditorState
import com.moxietech.family_tree.state.PersonFormProblem
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.birth_date
import family_tree.app.shared.generated.resources.cancel
import family_tree.app.shared.generated.resources.death_date
import family_tree.app.shared.generated.resources.death_recorded_problem
import family_tree.app.shared.generated.resources.death_recorded_remove
import family_tree.app.shared.generated.resources.edit_person_heading
import family_tree.app.shared.generated.resources.editor_discard
import family_tree.app.shared.generated.resources.editor_keep_editing
import family_tree.app.shared.generated.resources.error_forbidden
import family_tree.app.shared.generated.resources.error_invalid
import family_tree.app.shared.generated.resources.error_not_found
import family_tree.app.shared.generated.resources.error_server
import family_tree.app.shared.generated.resources.error_unavailable
import family_tree.app.shared.generated.resources.form_date_invalid
import family_tree.app.shared.generated.resources.form_name_required
import family_tree.app.shared.generated.resources.given_names
import family_tree.app.shared.generated.resources.is_living
import family_tree.app.shared.generated.resources.life_date_unknown
import family_tree.app.shared.generated.resources.life_dates
import family_tree.app.shared.generated.resources.life_dates_out_of_order
import family_tree.app.shared.generated.resources.life_dates_unknown_note
import family_tree.app.shared.generated.resources.life_edit_event_removed
import family_tree.app.shared.generated.resources.life_several_recorded
import family_tree.app.shared.generated.resources.life_story
import family_tree.app.shared.generated.resources.living_becomes_deceased_note
import family_tree.app.shared.generated.resources.living_becomes_living_note
import family_tree.app.shared.generated.resources.person_edit_changed
import family_tree.app.shared.generated.resources.person_edit_changed_offline
import family_tree.app.shared.generated.resources.person_edit_discard_question
import family_tree.app.shared.generated.resources.person_edit_load_latest
import family_tree.app.shared.generated.resources.person_edit_needs_approval_combined
import family_tree.app.shared.generated.resources.save
import family_tree.app.shared.generated.resources.several_deaths_problem
import family_tree.app.shared.generated.resources.sex
import family_tree.app.shared.generated.resources.sex_female
import family_tree.app.shared.generated.resources.sex_male
import family_tree.app.shared.generated.resources.sex_unknown
import family_tree.app.shared.generated.resources.surname_maternal
import family_tree.app.shared.generated.resources.surname_paternal
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * FT-132: Edit person over the person page: names, sex, living or deceased, the life story and
 * the birth and death dates, saved as one unit ([FamilyTreeController.savePersonEditor]). It uses
 * FT-130's [EditorFrame] (fixed heading and actions, scrolling questions) on every layout.
 * Several recorded dates of one kind are listed for the user to choose from; nothing is chosen
 * for them. A living/deceased change says what it does to privacy.
 */
@Composable
internal fun PersonEditorPane(state: PersonEditorState, displayName: String, controller: FamilyTreeController, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (state.confirmDiscard) {
            EditorFrame(
                header = { Text(stringResource(Res.string.person_edit_discard_question), style = MaterialTheme.typography.titleMedium) },
                footer = {
                    TextButton(onClick = { controller.cancelPersonEditor() }) { Text(stringResource(Res.string.editor_keep_editing)) }
                    Button(onClick = controller::discardPersonEditor) { Text(stringResource(Res.string.editor_discard)) }
                },
                modifier = Modifier.padding(screenPadding()),
            ) {}
            return@Box
        }
        val reveal = remember(state.id) { RevealFirstMissing() }
        EditorFrame(
            header = {
                Text(
                    stringResource(Res.string.edit_person_heading, displayName),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            footer = {
                TextButton(onClick = { controller.cancelPersonEditor() }, enabled = !state.saving) { Text(stringResource(Res.string.cancel)) }
                Button(
                    onClick = {
                        reveal.request()
                        controller.savePersonEditor()
                    },
                    enabled = !state.saving,
                ) { Text(stringResource(Res.string.save)) }
            },
            modifier = Modifier.padding(screenPadding()),
            reveal = reveal,
        ) { PersonEditorBody(state, controller) }
    }
}

@Composable
private fun PersonEditorBody(state: PersonEditorState, controller: FamilyTreeController) {
    val fields = state.fields
    val problems = if (state.showProblems) PersonEditor.check(state).problems else emptySet()
    val edit = controller::editPerson
    val nameMissing = PersonFormProblem.NAME_REQUIRED in problems
    LabeledTextField(
        Res.string.given_names,
        fields.givenNames,
        modifier = Modifier.revealWhenMissing(nameMissing),
        isError = nameMissing,
        supportingText = if (nameMissing) ({ Text(stringResource(Res.string.form_name_required)) }) else null,
    ) { value -> edit { it.copy(fields = it.fields.copy(givenNames = value)) } }
    LabeledTextField(Res.string.surname_paternal, fields.surnamePaternal) { value -> edit { it.copy(fields = it.fields.copy(surnamePaternal = value)) } }
    LabeledTextField(Res.string.surname_maternal, fields.surnameMaternal) { value -> edit { it.copy(fields = it.fields.copy(surnameMaternal = value)) } }

    Text(stringResource(Res.string.sex), fontSize = 13.sp, color = Palette.muted)
    Column(Modifier.selectableGroup()) {
        listOf(Sex.FEMALE to Res.string.sex_female, Sex.MALE to Res.string.sex_male, Sex.UNKNOWN to Res.string.sex_unknown).forEach { (sex, text) ->
            RadioRow(stringResource(text), fields.sex == sex) { edit { it.copy(fields = it.fields.copy(sex = sex)) } }
        }
    }

    CheckRow(stringResource(Res.string.is_living), fields.isLiving) { living -> edit { it.copy(fields = it.fields.copy(isLiving = living)) } }
    // Living status decides who sees this person's details: said explicitly when it changes.
    if (fields.isLiving != state.original.isLiving) {
        val note = if (fields.isLiving) Res.string.living_becomes_living_note else Res.string.living_becomes_deceased_note
        Text(stringResource(note), fontSize = 13.sp, color = Palette.accent)
    }

    Text(stringResource(Res.string.life_dates), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
    Text(stringResource(Res.string.life_dates_unknown_note), fontSize = 13.sp, color = Palette.muted)
    LifeFieldInput(
        Res.string.birth_date,
        state.birth,
        invalid = PersonFormProblem.BIRTH_DATE_INVALID in problems,
        orphanShown = PersonFormProblem.BIRTH_EVENT_REMOVED in problems,
        onChange = { field -> edit { it.copy(birth = field) } },
    )
    if (!fields.isLiving) {
        LifeFieldInput(
            Res.string.death_date,
            state.death,
            invalid = PersonFormProblem.DEATH_DATE_INVALID in problems,
            orphanShown = PersonFormProblem.DEATH_EVENT_REMOVED in problems,
            onChange = { field -> edit { it.copy(death = field) } },
        )
    } else if (!state.original.isLiving) {
        DeathWhileLiving(state, problems) { field -> edit { it.copy(death = field) } }
    }
    if (PersonFormProblem.OUT_OF_ORDER in problems) {
        Text(stringResource(Res.string.life_dates_out_of_order), color = MaterialTheme.colorScheme.error, modifier = Modifier.revealWhenMissing(true))
    }

    Text(stringResource(Res.string.life_story), fontSize = 13.sp, color = Palette.muted)
    val storyLabel = stringResource(Res.string.life_story)
    OutlinedTextField(
        value = fields.bio,
        onValueChange = { value -> edit { it.copy(fields = it.fields.copy(bio = value)) } },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = storyLabel },
    )

    state.error?.let { error ->
        Column(Modifier.revealOnChange(error), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(personEditErrorMessage(error)), color = MaterialTheme.colorScheme.error, modifier = Modifier.announced(stringResource(personEditErrorMessage(error))))
            if (error == PersonEditError.CHANGED || error == PersonEditError.CHANGED_OFFLINE) {
                TextButton(onClick = controller::reloadPersonEditor, enabled = !state.saving) { Text(stringResource(Res.string.person_edit_load_latest)) }
            }
        }
    }
}

/** One life date: with several recorded events, a choice of which to edit first; the date input once there is one to edit. */
@Composable
private fun LifeFieldInput(label: StringResource, field: LifeField, invalid: Boolean, orphanShown: Boolean, onChange: (LifeField) -> Unit) {
    if (field.several || field.orphaned) {
        Text(stringResource(label), fontSize = 13.sp, color = Palette.muted)
        if (field.orphaned) {
            val typed = field.date.textIn(LocalDateFormat.current)?.takeIf { it.isNotBlank() } ?: shownDate(field.date.iso).orEmpty()
            Text(
                stringResource(Res.string.life_edit_event_removed, typed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.revealWhenMissing(orphanShown),
            )
        } else {
            Text(stringResource(Res.string.life_several_recorded, field.recorded.size), fontSize = 13.sp)
        }
        Column(Modifier.selectableGroup()) {
            field.recorded.forEach { event ->
                RadioRow(recordedDate(event), field.chosen == event.id) { onChange(field.choose(event.id)) }
            }
        }
    }
    if (field.editable) {
        DateInput(label, field.date, { value: DateFieldValue -> onChange(field.copy(date = value)) }, modifier = Modifier.revealWhenMissing(invalid))
        if (invalid && field.date.problem == null) Text(stringResource(Res.string.form_date_invalid), color = MaterialTheme.colorScheme.error)
    }
}

/** A deceased person being marked living: the recorded death must be removed explicitly, in the same save. */
@Composable
private fun DeathWhileLiving(state: PersonEditorState, problems: Set<PersonFormProblem>, onChange: (LifeField) -> Unit) {
    val death = state.death
    val event = death.chosenEvent
    if (death.several) {
        Text(stringResource(Res.string.several_deaths_problem), color = MaterialTheme.colorScheme.error, modifier = Modifier.revealWhenMissing(PersonFormProblem.SEVERAL_DEATHS_RECORDED in problems))
        return
    }
    if (event == null) return
    CheckRow(stringResource(Res.string.death_recorded_remove, recordedDate(event)), death.remove) { onChange(death.copy(remove = it)) }
    if (PersonFormProblem.DEATH_RECORDED in problems) {
        Text(stringResource(Res.string.death_recorded_problem), color = MaterialTheme.colorScheme.error, modifier = Modifier.revealWhenMissing(true))
    }
}

@Composable
private fun recordedDate(event: EventDto): String = shownDate(event.date?.value) ?: stringResource(Res.string.life_date_unknown)

/** A checkbox whose whole row, label included, toggles it (one target for touch and screen readers). */
@Composable
private fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text)
    }
}

@Composable
private fun RadioRow(text: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text)
    }
}

internal fun personEditErrorMessage(error: PersonEditError): StringResource = when (error) {
    PersonEditError.CHANGED -> Res.string.person_edit_changed
    PersonEditError.CHANGED_OFFLINE -> Res.string.person_edit_changed_offline
    PersonEditError.OUT_OF_ORDER -> Res.string.life_dates_out_of_order
    PersonEditError.DEATH_RECORDED -> Res.string.death_recorded_problem
    PersonEditError.INVALID_DATE -> Res.string.form_date_invalid
    PersonEditError.NEEDS_APPROVAL_COMBINED -> Res.string.person_edit_needs_approval_combined
    PersonEditError.OFFLINE -> Res.string.error_unavailable
    PersonEditError.FORBIDDEN -> Res.string.error_forbidden
    PersonEditError.NOT_FOUND -> Res.string.error_not_found
    PersonEditError.INVALID -> Res.string.error_invalid
    PersonEditError.SERVER -> Res.string.error_server
}
