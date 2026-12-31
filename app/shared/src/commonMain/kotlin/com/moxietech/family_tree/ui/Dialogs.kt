package com.moxietech.family_tree.ui

import com.moxietech.family_tree.state.DateFieldValue
import family_tree.app.shared.generated.resources.birth_date
import family_tree.app.shared.generated.resources.death_date
import family_tree.app.shared.generated.resources.life_dates_unknown_note
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.FormState
import com.moxietech.family_tree.state.PersonInput
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.add_person
import family_tree.app.shared.generated.resources.cancel
import family_tree.app.shared.generated.resources.given_names
import family_tree.app.shared.generated.resources.is_living
import family_tree.app.shared.generated.resources.save
import family_tree.app.shared.generated.resources.sex
import family_tree.app.shared.generated.resources.sex_female
import family_tree.app.shared.generated.resources.sex_male
import family_tree.app.shared.generated.resources.sex_unknown
import family_tree.app.shared.generated.resources.surname_maternal
import family_tree.app.shared.generated.resources.surname_paternal
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun TreeFormPane(
    title: String,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    submitting: Boolean,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(screenPadding()), contentAlignment = Alignment.TopCenter) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            color = Palette.surface,
            border = BorderStroke(1.dp, Palette.border),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(screenPadding()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                content()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TextButton(onClick = onCancel, enabled = !submitting) { Text(stringResource(Res.string.cancel)) }
                    Button(onClick = onSubmit, enabled = !submitting) { Text(stringResource(Res.string.save)) }
                }
            }
        }
    }
}

/** FT-160: while [filled], the web asks before a form that keeps its own input is lost with the page. */
@Composable
internal fun UnsavedInput(filled: Boolean, controller: FamilyTreeController) {
    val form = remember { Any() }
    DisposableEffect(controller, filled) {
        controller.setFormUnsaved(form, filled)
        onDispose { controller.setFormUnsaved(form, false) }
    }
}

/** Create a person (`POST …/people`); names are stored in their three parts. */
@Composable
internal fun AddPersonForm(
    form: FormState,
    controller: FamilyTreeController,
    onSubmit: (PersonInput) -> Unit,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    var givenNames by remember { mutableStateOf("") }
    var paternal by remember { mutableStateOf("") }
    var maternal by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf(Sex.UNKNOWN) }
    var living by remember { mutableStateOf(true) }
    var birth by remember { mutableStateOf(DateFieldValue()) }
    var death by remember { mutableStateOf(DateFieldValue()) }
    val labels = sexLabels()
    fun DateFieldValue.isFilled() = iso != null || !text.isNullOrEmpty()
    UnsavedInput(
        listOf(givenNames, paternal, maternal).any { it.isNotEmpty() } || sex != Sex.UNKNOWN || !living || birth.isFilled() || death.isFilled(),
        controller,
    )

    TreeFormPane(
        title = stringResource(Res.string.add_person),
        onSubmit = { onSubmit(PersonInput(givenNames, paternal, maternal, sex, living, birthDate = birth, deathDate = death)) },
        onCancel = onDismiss,
        submitting = form.submitting,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledTextField(Res.string.given_names, givenNames, isError = form.error != null) {
                    givenNames = it
                    onEdit()
                }
                LabeledTextField(Res.string.surname_paternal, paternal) { paternal = it }
                LabeledTextField(Res.string.surname_maternal, maternal) { maternal = it }
                LabeledPicker(Res.string.sex) {
                    Picker(sex, Sex.entries, { labels.getValue(it) }, "", { sex = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = living, onCheckedChange = { living = it })
                    Text(stringResource(Res.string.is_living))
                }
                // FT-132: optional life dates; a death date only for someone not living.
                LifeDateInputs(birth, death, living, onBirth = { birth = it; onEdit() }, onDeath = { death = it; onEdit() })
                FormErrorText(form)
            }
        },
    )
}

/**
 * FT-132: the optional birth date and, for someone not living, the death date (FT-131's date
 * input), with a note that unknown dates stay empty.
 */
@Composable
internal fun LifeDateInputs(
    birth: DateFieldValue,
    death: DateFieldValue,
    living: Boolean,
    onBirth: (DateFieldValue) -> Unit,
    onDeath: (DateFieldValue) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.life_dates_unknown_note), fontSize = 13.sp, color = Palette.muted)
        DateInput(Res.string.birth_date, birth, onBirth)
        if (!living) DateInput(Res.string.death_date, death, onDeath)
    }
}

/**
 * An outlined text field whose label is also its accessible name, so Compose
 * for Web exposes a textbox named after the label through its DOM bridge.
 */
@Composable
internal fun LabeledTextField(
    label: StringResource,
    value: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    onValueChange: (String) -> Unit,
) {
    val name = stringResource(label)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(name) },
        singleLine = true,
        isError = isError,
        supportingText = supportingText,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = name },
    )
}

@Composable
private fun LabeledPicker(title: StringResource, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(title), fontSize = 13.sp, color = Palette.muted)
        content()
    }
}

@Composable
private fun FormErrorText(form: FormState) {
    form.error?.let { Text(stringResource(formErrorMessage(it)), color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun sexLabels(): Map<Sex, String> = mapOf(
    Sex.FEMALE to stringResource(Res.string.sex_female),
    Sex.MALE to stringResource(Res.string.sex_male),
    Sex.UNKNOWN to stringResource(Res.string.sex_unknown),
)
