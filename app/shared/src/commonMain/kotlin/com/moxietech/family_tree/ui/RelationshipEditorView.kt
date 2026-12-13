package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.DateText
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import family_tree.app.shared.generated.resources.editor_pick_banner_other_parent
import family_tree.app.shared.generated.resources.editor_pick_banner_for
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.domain.UnionEndReason
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.state.EditTarget
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorError
import com.moxietech.family_tree.state.EditorProblem
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.EditorSummary
import com.moxietech.family_tree.state.EditorView
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Missing
import com.moxietech.family_tree.state.OtherParent
import com.moxietech.family_tree.state.PersonSlot
import com.moxietech.family_tree.state.RelationshipCheck
import com.moxietech.family_tree.state.RelationshipDraft
import com.moxietech.family_tree.state.NewPersonFields
import com.moxietech.family_tree.state.RelationshipEditor
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.state.SharedParents
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.add_parent
import family_tree.app.shared.generated.resources.cancel
import family_tree.app.shared.generated.resources.editor_already_in_tree
import family_tree.app.shared.generated.resources.editor_back
import family_tree.app.shared.generated.resources.editor_clears_end
import family_tree.app.shared.generated.resources.editor_confirm
import family_tree.app.shared.generated.resources.editor_date_hint
import family_tree.app.shared.generated.resources.editor_direction_parent_of
import family_tree.app.shared.generated.resources.editor_direction_partners
import family_tree.app.shared.generated.resources.editor_direction_question
import family_tree.app.shared.generated.resources.editor_discard
import family_tree.app.shared.generated.resources.editor_discard_question
import family_tree.app.shared.generated.resources.editor_end_date
import family_tree.app.shared.generated.resources.editor_end_date_hint
import family_tree.app.shared.generated.resources.editor_ended
import family_tree.app.shared.generated.resources.editor_ended_question
import family_tree.app.shared.generated.resources.editor_error_changed
import family_tree.app.shared.generated.resources.editor_error_changed_offline
import family_tree.app.shared.generated.resources.editor_error_needs_approval
import family_tree.app.shared.generated.resources.editor_error_offline
import family_tree.app.shared.generated.resources.editor_error_offline_person
import family_tree.app.shared.generated.resources.editor_existing_partnerships
import family_tree.app.shared.generated.resources.editor_how_ended
import family_tree.app.shared.generated.resources.editor_keep_editing
import family_tree.app.shared.generated.resources.editor_load_latest
import family_tree.app.shared.generated.resources.editor_missing
import family_tree.app.shared.generated.resources.editor_new_family_note
import family_tree.app.shared.generated.resources.editor_new_person
import family_tree.app.shared.generated.resources.editor_new_person_note
import family_tree.app.shared.generated.resources.editor_no_matches
import family_tree.app.shared.generated.resources.editor_no_parents
import family_tree.app.shared.generated.resources.editor_not_chosen
import family_tree.app.shared.generated.resources.editor_not_ended
import family_tree.app.shared.generated.resources.editor_other_parent
import family_tree.app.shared.generated.resources.editor_own_family
import family_tree.app.shared.generated.resources.editor_partners_of
import family_tree.app.shared.generated.resources.editor_person_created
import family_tree.app.shared.generated.resources.editor_pick_on_tree
import family_tree.app.shared.generated.resources.editor_picked_private
import family_tree.app.shared.generated.resources.editor_problem_cycle_short
import family_tree.app.shared.generated.resources.editor_problem_duplicate_short
import family_tree.app.shared.generated.resources.editor_possible_duplicates
import family_tree.app.shared.generated.resources.editor_problem_cycle
import family_tree.app.shared.generated.resources.editor_problem_invalid_date
import family_tree.app.shared.generated.resources.editor_problem_date_order
import family_tree.app.shared.generated.resources.editor_problem_duplicate
import family_tree.app.shared.generated.resources.editor_problem_gone
import family_tree.app.shared.generated.resources.editor_problem_parent_twice
import family_tree.app.shared.generated.resources.editor_problem_same_person
import family_tree.app.shared.generated.resources.editor_relation
import family_tree.app.shared.generated.resources.editor_relation_hint
import family_tree.app.shared.generated.resources.editor_relationship_type
import family_tree.app.shared.generated.resources.editor_required
import family_tree.app.shared.generated.resources.editor_save_person
import family_tree.app.shared.generated.resources.editor_search
import family_tree.app.shared.generated.resources.editor_search_label
import family_tree.app.shared.generated.resources.editor_second_child
import family_tree.app.shared.generated.resources.editor_second_connect
import family_tree.app.shared.generated.resources.editor_second_parent
import family_tree.app.shared.generated.resources.editor_second_partner
import family_tree.app.shared.generated.resources.editor_second_sibling
import family_tree.app.shared.generated.resources.editor_shared_both
import family_tree.app.shared.generated.resources.editor_shared_one
import family_tree.app.shared.generated.resources.editor_shared_parent
import family_tree.app.shared.generated.resources.editor_shared_question
import family_tree.app.shared.generated.resources.editor_someone_else
import family_tree.app.shared.generated.resources.editor_start_date
import family_tree.app.shared.generated.resources.editor_title_add_child_to
import family_tree.app.shared.generated.resources.editor_discard_question_created
import family_tree.app.shared.generated.resources.editor_picked_not_a_person
import family_tree.app.shared.generated.resources.editor_picked_wrong_family
import family_tree.app.shared.generated.resources.editor_not_in_view
import family_tree.app.shared.generated.resources.editor_summary_child_existing
import family_tree.app.shared.generated.resources.editor_summary_child_new
import family_tree.app.shared.generated.resources.editor_summary_partnership
import family_tree.app.shared.generated.resources.editor_summary_partnership_changes
import family_tree.app.shared.generated.resources.editor_summary_relation_change
import family_tree.app.shared.generated.resources.editor_swap
import family_tree.app.shared.generated.resources.editor_title_child
import family_tree.app.shared.generated.resources.editor_title_connect
import family_tree.app.shared.generated.resources.editor_title_edit_partnership
import family_tree.app.shared.generated.resources.editor_title_edit_relation
import family_tree.app.shared.generated.resources.editor_title_parent
import family_tree.app.shared.generated.resources.editor_title_partner
import family_tree.app.shared.generated.resources.editor_title_sibling
import family_tree.app.shared.generated.resources.editor_unspecified
import family_tree.app.shared.generated.resources.editor_use_person
import family_tree.app.shared.generated.resources.editor_view_relationship
import family_tree.app.shared.generated.resources.editor_warn_biological
import family_tree.app.shared.generated.resources.editor_which_family
import family_tree.app.shared.generated.resources.end_reason_death
import family_tree.app.shared.generated.resources.end_reason_divorce
import family_tree.app.shared.generated.resources.end_reason_separation
import family_tree.app.shared.generated.resources.end_reason_unknown
import family_tree.app.shared.generated.resources.error_forbidden
import family_tree.app.shared.generated.resources.error_invalid
import family_tree.app.shared.generated.resources.error_not_found
import family_tree.app.shared.generated.resources.error_server
import family_tree.app.shared.generated.resources.form_date_invalid
import family_tree.app.shared.generated.resources.form_name_required
import family_tree.app.shared.generated.resources.life_dates_out_of_order
import family_tree.app.shared.generated.resources.given_names
import family_tree.app.shared.generated.resources.is_living
import family_tree.app.shared.generated.resources.names_pair
import family_tree.app.shared.generated.resources.private_person
import family_tree.app.shared.generated.resources.relation_adopted
import family_tree.app.shared.generated.resources.relation_birth
import family_tree.app.shared.generated.resources.relation_foster
import family_tree.app.shared.generated.resources.relation_step
import family_tree.app.shared.generated.resources.retry
import family_tree.app.shared.generated.resources.save
import family_tree.app.shared.generated.resources.sex
import family_tree.app.shared.generated.resources.sex_female
import family_tree.app.shared.generated.resources.sex_male
import family_tree.app.shared.generated.resources.sex_unknown
import family_tree.app.shared.generated.resources.summary_relation_adopted
import family_tree.app.shared.generated.resources.summary_relation_birth
import family_tree.app.shared.generated.resources.summary_relation_foster
import family_tree.app.shared.generated.resources.summary_relation_step
import family_tree.app.shared.generated.resources.surname_maternal
import family_tree.app.shared.generated.resources.surname_paternal
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import family_tree.app.shared.generated.resources.relation_not_specified
import family_tree.app.shared.generated.resources.editor_relation_hidden
import family_tree.app.shared.generated.resources.summary_relation_not_specified
import family_tree.app.shared.generated.resources.summary_parent_relation

/*
 * FT-114: the relationship editor (FT-110 contract §3) as one pane over the tree screen or a
 * person page. Every choice goes to the controller as an [EditorAction]; what is missing,
 * blocked, warned and summarized comes from [RelationshipEditor.check], so this file only
 * words and lays it out. Platform presentation (anchored popover, sheets) is FT-116–FT-118.
 */

/** The editor for [draft]; [canPickOnTree] on the tree screen only. */
@Composable
internal fun RelationshipEditorPane(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    label: (PersonDto) -> String,
    canPickOnTree: Boolean,
    controller: FamilyTreeController,
    notInView: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val peopleById = remember(graph) { graph.people.associateBy { it.id } }
    val privateLabel = stringResource(Res.string.private_person)
    val name: (String?) -> String = { id -> id?.let(peopleById::get)?.let(label) ?: privateLabel }
    val check = remember(draft, graph) { RelationshipEditor.check(draft, graph) }
    // FT-130: each view is an [EditorFrame]: heading and actions fixed, its body scrolling. The
    // frame takes only the height it needs within the pane; the pane itself still fills its
    // place, as the phone sheet's half and full heights are measured from it (FT-117).
    Box(modifier.fillMaxSize().padding(screenPadding()), contentAlignment = Alignment.TopCenter) {
        when (val view = draft.view) {
            EditorView.Form, is EditorView.PickOnTree -> EditorForm(draft, graph, check, name, canPickOnTree, controller, notInView)
            is EditorView.Search -> SearchView(draft, graph, view, label, controller)
            is EditorView.NewPerson -> NewPersonView(draft, graph, view, label, controller)
            EditorView.ConfirmDiscard -> DiscardView(draft, name, controller)
        }
    }
}

/**
 * FT-117 (§5): the editor on a phone, as a bottom sheet over the tree or the person page. It
 * opens half way, so the tree and the draft's preview stay in sight above it, and expands to
 * full height for search and a new person. Back, a swipe down and the scrim go through
 * [FamilyTreeController.closeTopPane] (§6): a nested view returns to the form, a changed draft
 * asks before it is discarded, and the sheet comes back up with the question instead of closing.
 *
 * PR #46 review: the sheet's own Back handling is off, as it only collapses an expanded sheet
 * (leaving search or the new-person form open, and a changed draft unasked); Back goes to the
 * editor instead. Full height waits for the sheet's own first show, which settles half way, so
 * a draft already in search or a new person (after a rotation) opens expanded.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
internal fun RelationshipEditorSheet(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    label: (PersonDto) -> String,
    canPickOnTree: Boolean,
    controller: FamilyTreeController,
    notInView: List<String> = emptyList(),
) {
    val sheet = rememberModalBottomSheetState()
    val fullHeight = draft.view is EditorView.Search || draft.view is EditorView.NewPerson
    // Each swipe or scrim dismissal that leaves the editor open (a question, a view unwound, a
    // save in progress) brings the sheet back.
    var dismissals by remember(draft.id) { mutableIntStateOf(0) }
    LaunchedEffect(dismissals) {
        if (dismissals > 0 && !sheet.isVisible) if (fullHeight) sheet.expand() else sheet.partialExpand()
    }
    LaunchedEffect(draft.id, fullHeight) {
        if (!fullHeight) return@LaunchedEffect
        snapshotFlow { sheet.isVisible && sheet.currentValue == sheet.targetValue }.first { it }
        if (sheet.currentValue != SheetValue.Expanded) sheet.expand()
    }
    ModalBottomSheet(
        onDismissRequest = {
            controller.closeTopPane()
            dismissals++
        },
        sheetState = sheet,
        containerColor = Palette.surface,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        BackHandler { controller.closeTopPane() }
        RelationshipEditorPane(draft, graph, label, canPickOnTree, controller, notInView, Modifier.fillMaxWidth().imePadding())
    }
}

/** The banner shown while the editor waits for a person picked on the tree. */
@Composable
internal fun PickOnTreeBanner(draft: RelationshipDraft, controller: FamilyTreeController, name: (String?) -> String) {
    // FT-117: the banner names whose relationship this is, so the source stays identified while
    // the tree is in view; Cancel (prominent, on the banner) returns to the form.
    val slot = (draft.view as? EditorView.PickOnTree)?.slot
    val child = (if (draft.kind == RelationshipKind.CHILD) draft.second else draft.first).takeIf { slot == PersonSlot.OTHER_PARENT }
    val prompt = when {
        child != null -> stringResource(Res.string.editor_pick_banner_other_parent, name(child))
        else -> stringResource(Res.string.editor_pick_banner_for, name(draft.origin ?: draft.first))
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = screenPadding()).padding(bottom = 12.dp)
            .background(Palette.noticeBackground, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp)
            .announced(prompt),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(prompt, color = Palette.accent, modifier = Modifier.weight(1f))
            TextButton(onClick = { controller.editorBack() }) { Text(stringResource(Res.string.cancel)) }
        }
        draft.error?.let { Text(stringResource(editorErrorMessage(it, draft)), color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun EditorForm(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    check: RelationshipCheck,
    name: (String?) -> String,
    canPickOnTree: Boolean,
    controller: FamilyTreeController,
    notInView: List<String>,
) {
    val first = name(draft.first)
    val marked = if (draft.showMissing) check.missing else emptySet()
    val act = controller::editRelationship
    // FT-115: opened from a family (a drop on its dot): the family names the title.
    val family = draft.startFamily?.let { id -> graph.unions.firstOrNull { it.id == id } }
    val heading = if (family != null) {
        stringResource(Res.string.editor_title_add_child_to, namesOf(listOfNotNull(family.partner1Id, family.partner2Id), name))
    } else {
        title(draft, first)
    }
    val reveal = remember(draft.id) { RevealFirstMissing() }
    EditorFrame(
        header = { Text(heading, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) },
        footer = {
            TextButton(onClick = controller::cancelRelationshipEditor, enabled = !draft.saving) { Text(stringResource(Res.string.cancel)) }
            Button(
                onClick = {
                    reveal.request()
                    controller.saveRelationship()
                },
                enabled = !draft.saving,
            ) { Text(stringResource(Res.string.save)) }
        },
        reveal = reveal,
    ) {
        EditorFormBody(draft, graph, check, name, canPickOnTree, controller, notInView, first, marked, act)
    }
}

/** FT-130: the form's questions, summary and messages, in the frame's scrolling body. */
@Composable
private fun EditorFormBody(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    check: RelationshipCheck,
    name: (String?) -> String,
    canPickOnTree: Boolean,
    controller: FamilyTreeController,
    notInView: List<String>,
    first: String,
    marked: Set<Missing>,
    act: (EditorAction) -> Unit,
) {
    draft.createdPeople.forEach { Note(stringResource(Res.string.editor_person_created, name(it))) }
    if (draft.possibleDuplicates.isNotEmpty()) {
        Note(stringResource(Res.string.editor_possible_duplicates, draft.possibleDuplicates.joinToString(", ") { name(it) }))
    }

    when (val editing = draft.editing) {
        is EditTarget.Partnership -> PartnershipFieldsView(draft, check, marked, act)
        is EditTarget.ChildLink -> RelationChoices(draft, check, name, Missing.RELATION in marked, act)
        null -> {
            if (check.problem == EditorProblem.NO_PARENTS) {
                Note(stringResource(Res.string.editor_no_parents, first))
                OutlinedButton(onClick = {
                    controller.discardAndOpen(EditorStart.Shortcut(draft.first, RelationshipKind.PARENT))
                }) { Text(stringResource(Res.string.add_parent)) }
            } else {
                SecondPerson(draft, name, Missing.SECOND in marked, canPickOnTree, act)
                if (draft.askDirection && draft.second != null) DirectionChoice(draft, first, name(draft.second), Missing.DIRECTION in marked, act)
                when (draft.kind) {
                    RelationshipKind.PARTNERS -> {
                        if (check.existingPartnerships.isNotEmpty() && draft.second != null) {
                            Note(
                                stringResource(
                                    Res.string.editor_existing_partnerships,
                                    stringResource(Res.string.names_pair, first, name(draft.second)),
                                    check.existingPartnerships.map { familyDetail(it) }.joinToString("; "),
                                ),
                            )
                            // FT-120: each existing partnership can be opened instead (the draft saved nothing).
                            check.existingPartnerships.forEach { union ->
                                TextButton(onClick = { controller.viewExistingRelationship(union.id) }, enabled = !draft.saving) {
                                    Text("${stringResource(Res.string.editor_view_relationship)}: ${familyDetail(union)}")
                                }
                            }
                        }
                        PartnershipFieldsView(draft, check, marked, act)
                    }
                    RelationshipKind.PARENT, RelationshipKind.CHILD -> {
                        if (draft.second != null && !draft.askDirection) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(Res.string.editor_direction_parent_of, name(check.parent), name(check.child)), modifier = Modifier.weight(1f))
                                TextButton(onClick = { act(EditorAction.Swap) }) { Text(stringResource(Res.string.editor_swap)) }
                            }
                        }
                        if (check.parent != null) ParenthoodFields(draft, graph, check, name, marked, canPickOnTree, act)
                    }
                    RelationshipKind.SIBLING -> SiblingFields(draft, graph, check, name, marked, canPickOnTree, act)
                    null -> Unit
                }
            }
        }
    }

    check.problem?.takeIf { it != EditorProblem.NO_PARENTS }?.let { problem ->
        val message = problemMessage(problem, draft, check, name)
        // FT-130: a Save refused by a problem shows it, after any question still missing.
        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.revealWhenMissing(true).announced(message))
        // FT-120 (S14): a connection that already exists is refused with a way to it.
        check.duplicateFamily?.let { family ->
            OutlinedButton(onClick = { controller.viewExistingRelationship(family) }, enabled = !draft.saving) {
                Text(stringResource(Res.string.editor_view_relationship))
            }
        }
    }
    val warns = (check.warnsBiologicalParents || draft.serverWarnsBiologicalParents) && !draft.confirmBiologicalParents && check.problem == null
    if (warns) {
        Text(stringResource(Res.string.editor_warn_biological, name(check.child)), color = MaterialTheme.colorScheme.error, modifier = Modifier.revealWhenMissing(true))
        OutlinedButton(onClick = { controller.saveRelationship(confirm = true) }, enabled = !draft.saving) {
            Text(stringResource(Res.string.editor_confirm))
        }
    }
    check.summary?.let { Text(summaryText(it, name), fontWeight = FontWeight.SemiBold) }
    // FT-115: someone in the draft isn't drawn in this view; search found them and the view stays.
    if (notInView.isNotEmpty()) Note(stringResource(Res.string.editor_not_in_view, notInView.joinToString(", ") { name(it) }))
    draft.error?.let { error ->
        val message = stringResource(editorErrorMessage(error, draft))
        // FT-130: a failed save comes into view; for missing answers the first marked question does instead.
        Column(Modifier.revealOnChange(error.takeIf { it != EditorError.MISSING }).announced(message), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            when (error) {
                EditorError.CHANGED, EditorError.CHANGED_OFFLINE ->
                    OutlinedButton(onClick = controller::reloadForReview) { Text(stringResource(Res.string.editor_load_latest)) }
                EditorError.OFFLINE -> OutlinedButton(onClick = { controller.saveRelationship() }) { Text(stringResource(Res.string.retry)) }
                else -> Unit
            }
        }
    }
}

@Composable
private fun title(draft: RelationshipDraft, first: String): String = when {
    draft.editing is EditTarget.Partnership -> stringResource(Res.string.editor_title_edit_partnership)
    draft.editing is EditTarget.ChildLink -> stringResource(Res.string.editor_title_edit_relation)
    draft.askDirection -> stringResource(Res.string.editor_title_connect, first)
    else -> when (draft.kind) {
        RelationshipKind.PARTNERS -> stringResource(Res.string.editor_title_partner, first)
        RelationshipKind.PARENT -> stringResource(Res.string.editor_title_parent, first)
        RelationshipKind.CHILD -> stringResource(Res.string.editor_title_child, first)
        RelationshipKind.SIBLING -> stringResource(Res.string.editor_title_sibling, first)
        null -> stringResource(Res.string.editor_title_connect, first)
    }
}

/** The second person and the three ways to choose them. */
@Composable
private fun SecondPerson(
    draft: RelationshipDraft,
    name: (String?) -> String,
    missing: Boolean,
    canPickOnTree: Boolean,
    act: (EditorAction) -> Unit,
) {
    val title = when {
        draft.askDirection -> Res.string.editor_second_connect
        else -> when (draft.kind) {
            RelationshipKind.PARTNERS -> Res.string.editor_second_partner
            RelationshipKind.PARENT -> Res.string.editor_second_parent
            RelationshipKind.CHILD -> Res.string.editor_second_child
            RelationshipKind.SIBLING -> Res.string.editor_second_sibling
            null -> Res.string.editor_second_connect
        }
    }
    Section(title, missing) {
        Text(draft.second?.let(name) ?: stringResource(Res.string.editor_not_chosen), color = if (draft.second == null) Palette.muted else Palette.text)
        ChooserButtons(PersonSlot.SECOND, canPickOnTree, act)
    }
}

@Composable
private fun ChooserButtons(slot: PersonSlot, canPickOnTree: Boolean, act: (EditorAction) -> Unit, searchLabel: StringResource = Res.string.editor_search) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { act(EditorAction.OpenSearch(slot)) }) { Text(stringResource(searchLabel)) }
        if (canPickOnTree) OutlinedButton(onClick = { act(EditorAction.OpenPickOnTree(slot)) }) { Text(stringResource(Res.string.editor_pick_on_tree)) }
        OutlinedButton(onClick = { act(EditorAction.OpenNewPerson(slot)) }) { Text(stringResource(Res.string.editor_new_person)) }
    }
}

/** §3.1: the named direction, nothing preselected. */
@Composable
private fun DirectionChoice(draft: RelationshipDraft, first: String, second: String, missing: Boolean, act: (EditorAction) -> Unit) {
    Section(null, missing, question = stringResource(Res.string.editor_direction_question, first, second)) {
        ChoiceRow(stringResource(Res.string.editor_direction_partners), draft.kind == RelationshipKind.PARTNERS) {
            act(EditorAction.ChooseKind(RelationshipKind.PARTNERS))
        }
        // The second person is the first's child.
        ChoiceRow(stringResource(Res.string.editor_direction_parent_of, first, second), draft.kind == RelationshipKind.CHILD) {
            act(EditorAction.ChooseKind(RelationshipKind.CHILD))
        }
        ChoiceRow(stringResource(Res.string.editor_direction_parent_of, second, first), draft.kind == RelationshipKind.PARENT) {
            act(EditorAction.ChooseKind(RelationshipKind.PARENT))
        }
    }
}

/** §3.2: type, start, ended, end date and how it ended. */
@Composable
private fun PartnershipFieldsView(draft: RelationshipDraft, check: RelationshipCheck, marked: Set<Missing>, act: (EditorAction) -> Unit) {
    val fields = draft.partnership
    Section(Res.string.editor_relationship_type, Missing.TYPE in marked) {
        UnionType.entries.forEach { type ->
            ChoiceRow(stringResource(unionTypeLabel(type.name)), fields.type == type) { act(EditorAction.SetType(type)) }
        }
    }
    // FT-131: typed in the person's format or picked on a calendar; one that can't be read is marked and blocks Save.
    DateInput(Res.string.editor_start_date, fields.startDate, onChange = { act(EditorAction.SetStartDate(it)) })
    Section(null, Missing.ENDED in marked, question = stringResource(Res.string.editor_ended_question)) {
        ChoiceRow(stringResource(Res.string.editor_not_ended), fields.ended == false) { act(EditorAction.SetEnded(false)) }
        ChoiceRow(stringResource(Res.string.editor_ended), fields.ended == true) { act(EditorAction.SetEnded(true)) }
    }
    if (fields.ended == true) {
        DateInput(Res.string.editor_end_date, fields.endDate, onChange = { act(EditorAction.SetEndDate(it)) }, note = stringResource(Res.string.editor_end_date_hint))
        Section(Res.string.editor_how_ended, false) {
            UnionEndReason.entries.forEach { reason ->
                ChoiceRow(stringResource(endReasonLabel(reason)), fields.endReason == reason) { act(EditorAction.SetEndReason(reason)) }
            }
        }
    }
    if (check.clearsEnd) Note(stringResource(Res.string.editor_clears_end))
}

/** §3.3: the other parent, the family and the child's relationship to it. */
@Composable
private fun ParenthoodFields(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    check: RelationshipCheck,
    name: (String?) -> String,
    marked: Set<Missing>,
    canPickOnTree: Boolean,
    act: (EditorAction) -> Unit,
) {
    OtherParentChoice(draft, graph, check.parent, name, Missing.OTHER_PARENT in marked, canPickOnTree, act)
    FamilyChoice(draft, check, name, Missing.FAMILY in marked, act)
    RelationChoices(draft, check, name, Missing.RELATION in marked, act)
}

@Composable
private fun OtherParentChoice(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    parent: String?,
    name: (String?) -> String,
    missing: Boolean,
    canPickOnTree: Boolean,
    act: (EditorAction) -> Unit,
) {
    val partners = remember(draft, graph, parent) { RelationshipEditor.partnerChoices(draft, graph, parent) }
    val chosen = (draft.otherParent as? OtherParent.Person)?.id
    Section(Res.string.editor_other_parent, missing) {
        if (partners.isNotEmpty()) {
            Text(stringResource(Res.string.editor_partners_of, name(parent)), fontSize = 13.sp, color = Palette.muted)
            partners.forEach { partner ->
                val families = FamilyTreeController.unionsForParents(graph, parent ?: "", partner)
                val detail = families.map { familyDetail(it) }.joinToString("; ")
                ChoiceRow(if (detail.isEmpty()) name(partner) else "${name(partner)} · $detail", chosen == partner) {
                    act(EditorAction.SetOtherParent(OtherParent.Person(partner)))
                }
            }
        }
        // Someone chosen another way (search, the tree, a new person) is shown as chosen too.
        if (chosen != null && chosen !in partners) ChoiceRow(name(chosen), true) {}
        ChoiceRow(stringResource(Res.string.editor_unspecified, name(parent)), draft.otherParent == OtherParent.Unspecified) {
            act(EditorAction.SetOtherParent(OtherParent.Unspecified))
        }
        ChooserButtons(PersonSlot.OTHER_PARENT, canPickOnTree, act, searchLabel = Res.string.editor_someone_else)
    }
}

@Composable
private fun FamilyChoice(draft: RelationshipDraft, check: RelationshipCheck, name: (String?) -> String, missing: Boolean, act: (EditorAction) -> Unit) {
    if (check.familyOptions.size > 1) {
        Section(Res.string.editor_which_family, missing) {
            check.familyOptions.forEach { family ->
                val partners = listOfNotNull(family.partner1Id, family.partner2Id).joinToString(" + ") { name(it) }
                ChoiceRow("$partners · ${familyDetail(family)}", draft.familyId == family.id) { act(EditorAction.SetFamily(family.id)) }
            }
        }
    }
    if (check.newFamily) {
        val parents = listOfNotNull(check.parent, (draft.otherParent as? OtherParent.Person)?.id)
        Note(stringResource(Res.string.editor_new_family_note, namesOf(parents, name)))
    }
    if (check.ownFamily) Note(stringResource(Res.string.editor_own_family, name(draft.first)))
}

/**
 * FT-142: one question per parent the viewer can see, each with Biological, Adopted, Step,
 * Foster and Not specified, none preselected for a new link. Only an unanswered parent's
 * question is marked when Save finds it missing.
 */
@Composable
private fun RelationChoices(draft: RelationshipDraft, check: RelationshipCheck, name: (String?) -> String, missing: Boolean, act: (EditorAction) -> Unit) {
    check.askedParents.forEach { parent ->
        val answered = parent in draft.relations
        val chosen = draft.relations[parent]
        Section(null, missing && !answered, question = stringResource(Res.string.editor_relation, name(parent))) {
            ChildRelation.entries.forEach { option ->
                ChoiceRow(stringResource(relationName(option)), answered && chosen == option) { act(EditorAction.SetRelation(parent, option)) }
            }
            ChoiceRow(stringResource(Res.string.relation_not_specified), answered && chosen == null) { act(EditorAction.SetRelation(parent, null)) }
        }
    }
    if (check.askedParents.isNotEmpty()) Text(stringResource(Res.string.editor_relation_hint), fontSize = 13.sp, color = Palette.muted)
    if (draft.editing is EditTarget.ChildLink && draft.loadedRelations.orEmpty().keys.any { it !in check.askedParents }) {
        Note(stringResource(Res.string.editor_relation_hidden))
    }
}

/** §3.4: which parents are shared, then the family or the half-sibling's other parent. */
@Composable
private fun SiblingFields(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    check: RelationshipCheck,
    name: (String?) -> String,
    marked: Set<Missing>,
    canPickOnTree: Boolean,
    act: (EditorAction) -> Unit,
) {
    val first = name(draft.first)
    Section(null, Missing.SHARED in marked, question = stringResource(Res.string.editor_shared_question, first, draft.second?.let(name) ?: "…")) {
        ChoiceRow(stringResource(Res.string.editor_shared_both), draft.shared == SharedParents.BOTH) { act(EditorAction.SetShared(SharedParents.BOTH)) }
        ChoiceRow(stringResource(Res.string.editor_shared_one), draft.shared == SharedParents.ONE) { act(EditorAction.SetShared(SharedParents.ONE)) }
    }
    when (draft.shared) {
        SharedParents.BOTH -> {
            FamilyChoice(draft, check, name, Missing.FAMILY in marked, act)
            RelationChoices(draft, check, name, Missing.RELATION in marked, act)
        }
        SharedParents.ONE -> {
            if (check.siblingParents.size > 1) {
                Section(Res.string.editor_shared_parent, Missing.SHARED_PARENT in marked) {
                    check.siblingParents.forEach { parent ->
                        ChoiceRow(name(parent), draft.sharedParent == parent) { act(EditorAction.SetSharedParent(parent)) }
                    }
                }
            }
            if (check.parent != null) {
                OtherParentChoice(draft, graph, check.parent, name, Missing.OTHER_PARENT in marked, canPickOnTree, act)
                FamilyChoice(draft, check, name, Missing.FAMILY in marked, act)
            }
            RelationChoices(draft, check, name, Missing.RELATION in marked, act)
        }
        null -> Unit
    }
}

/** Search the whole tree; choosing someone returns to the draft. */
@Composable
private fun SearchView(draft: RelationshipDraft, graph: TreeGraphDto, view: EditorView.Search, label: (PersonDto) -> String, controller: FamilyTreeController) {
    val act = controller::editRelationship
    EditorFrame(
        header = {
            TextButton(onClick = { controller.editorBack() }) { Text("← " + stringResource(Res.string.editor_back)) }
            LabeledTextField(Res.string.editor_search_label, view.query) { act(EditorAction.SetQuery(it)) }
        },
        footer = null,
    ) {
        val results = remember(draft, graph, view.query) { RelationshipEditor.searchResults(draft, graph, view.query) }
        if (results.isEmpty()) Text(stringResource(Res.string.editor_no_matches), color = Palette.muted)
        Column(Modifier.selectableGroup()) {
            results.forEach { person ->
                Text(
                    label(person),
                    modifier = Modifier.fillMaxWidth()
                        .selectable(selected = false, role = Role.Button) { act(EditorAction.ChoosePerson(view.slot, person.id)) }
                        .padding(vertical = 10.dp),
                )
            }
        }
        draft.error?.let { Text(stringResource(editorErrorMessage(it, draft)), color = MaterialTheme.colorScheme.error, modifier = Modifier.revealOnChange(it)) }
    }
}

/** The short person form; possible matches are offered while typing (the `:core` duplicate check). */
@Composable
private fun NewPersonView(draft: RelationshipDraft, graph: TreeGraphDto, view: EditorView.NewPerson, label: (PersonDto) -> String, controller: FamilyTreeController) {
    val act = controller::editRelationship
    val fields = view.fields
    val reveal = remember(draft.id) { RevealFirstMissing() }
    EditorFrame(
        header = { TextButton(onClick = { controller.editorBack() }, enabled = !view.saving) { Text("← " + stringResource(Res.string.editor_back)) } },
        footer = {
            Button(
                onClick = {
                    reveal.request()
                    controller.createPersonInEditor()
                },
                enabled = !view.saving,
            ) { Text(stringResource(Res.string.editor_save_person)) }
        },
        reveal = reveal,
    ) { NewPersonBody(draft, graph, view, label, fields, act) }
}

/** FT-130: the short person form's fields and matches, in the frame's scrolling body. */
@Composable
private fun NewPersonBody(
    draft: RelationshipDraft,
    graph: TreeGraphDto,
    view: EditorView.NewPerson,
    label: (PersonDto) -> String,
    fields: NewPersonFields,
    act: (EditorAction) -> Unit,
) {
    Note(stringResource(Res.string.editor_new_person_note))
    // FT-130 (PR #50 review): each Save person without a name brings this field into view.
    val nameMissing = draft.error == EditorError.NAME_REQUIRED
    LabeledTextField(Res.string.given_names, fields.givenNames, modifier = Modifier.revealWhenMissing(nameMissing), isError = nameMissing) {
        act(EditorAction.SetNewPerson(fields.copy(givenNames = it)))
    }
    LabeledTextField(Res.string.surname_paternal, fields.surnamePaternal) { act(EditorAction.SetNewPerson(fields.copy(surnamePaternal = it))) }
    LabeledTextField(Res.string.surname_maternal, fields.surnameMaternal) { act(EditorAction.SetNewPerson(fields.copy(surnameMaternal = it))) }
    Section(Res.string.sex, false) {
        listOf(Sex.FEMALE to Res.string.sex_female, Sex.MALE to Res.string.sex_male, Sex.UNKNOWN to Res.string.sex_unknown).forEach { (sex, text) ->
            ChoiceRow(stringResource(text), fields.sex == sex) { act(EditorAction.SetNewPerson(fields.copy(sex = sex))) }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = fields.isLiving, onCheckedChange = { act(EditorAction.SetNewPerson(fields.copy(isLiving = it))) })
        Text(stringResource(Res.string.is_living))
    }
    LifeDateInputs(
        fields.birthDate,
        fields.deathDate,
        fields.isLiving,
        onBirth = { act(EditorAction.SetNewPerson(fields.copy(birthDate = it))) },
        onDeath = { act(EditorAction.SetNewPerson(fields.copy(deathDate = it))) },
    )
    val suggestions = remember(draft, graph, fields) { RelationshipEditor.duplicateSuggestions(draft, graph, fields) }
    if (suggestions.isNotEmpty()) {
        Section(Res.string.editor_already_in_tree, false) {
            val byId = graph.people.associateBy { it.id }
            suggestions.forEach { suggestion ->
                val person = byId[suggestion.personId] ?: return@forEach
                OutlinedButton(onClick = { act(EditorAction.ChoosePerson(view.slot, person.id)) }, enabled = !view.saving) {
                    Text(stringResource(Res.string.editor_use_person, label(person)))
                }
            }
        }
    }
    // A failure with no particular field (offline, refused) comes into view; a missing name reveals its field instead.
    draft.error?.let { Text(stringResource(editorErrorMessage(it, draft)), color = MaterialTheme.colorScheme.error, modifier = Modifier.revealOnChange(it.takeIf { e -> e != EditorError.NAME_REQUIRED })) }
}

@Composable
private fun DiscardView(draft: RelationshipDraft, name: (String?) -> String, controller: FamilyTreeController) {
    // FT-115: a person created in this flow is already saved; discarding keeps them in the tree.
    val question = if (draft.createdPeople.isEmpty()) {
        stringResource(Res.string.editor_discard_question)
    } else {
        stringResource(Res.string.editor_discard_question_created, draft.createdPeople.joinToString(", ") { name(it) })
    }
    EditorFrame(
        header = { Text(question, style = MaterialTheme.typography.titleMedium) },
        footer = {
            TextButton(onClick = { controller.editorBack() }) { Text(stringResource(Res.string.editor_keep_editing)) }
            Button(onClick = controller::discardRelationshipDraft) { Text(stringResource(Res.string.editor_discard)) }
        },
    ) {}
}

/** A required group: a fieldset with its legend; a missing choice is marked in text, not colour alone. */
@Composable
private fun Section(title: StringResource?, missing: Boolean, question: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val legend = question ?: title?.let { stringResource(it) }
        // FT-130 (PR #50 review): Save reveals the question and its marker, a small rectangle that
        // always fits, rather than the whole group, which can be taller than a short frame.
        Column(Modifier.revealWhenMissing(missing), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (legend != null) Text(legend, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (missing) Text("⚠ " + stringResource(Res.string.editor_required), color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
        content()
    }
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = Palette.accent, fontSize = 14.sp)
}

/** "Marriage · 1998–2012 · Ended: divorce": the type always; dates only as the server sends them. */
@Composable
internal fun familyDetail(union: UnionDto): String {
    val parts = mutableListOf(stringResource(unionTypeLabel(union.type)))
    val start = shownDate(union.startDate?.value)
    val end = shownDate(union.endDate?.value)
    if (start != null || end != null) parts += "${start ?: "?"}–${end ?: ""}"
    unionEndLabel(union.type, union.endReason)?.let { parts += stringResource(it) }
    return parts.joinToString(" · ")
}

@Composable
internal fun namesOf(ids: List<String>, name: (String?) -> String): String = when (ids.size) {
    0 -> ""
    1 -> name(ids.single())
    else -> stringResource(Res.string.names_pair, name(ids[0]), name(ids[1]))
}

@Composable
private fun summaryText(summary: EditorSummary, name: (String?) -> String): String = when (summary) {
    is EditorSummary.NewPartnership -> stringResource(
        Res.string.editor_summary_partnership,
        namesOf(listOf(summary.partner1, summary.partner2), name),
        stringResource(unionTypeLabel(summary.type.name)),
    )
    is EditorSummary.Child -> stringResource(
        if (summary.newFamily) Res.string.editor_summary_child_new else Res.string.editor_summary_child_existing,
        name(summary.child),
        namesOf(summary.parents, name),
        parentRelationsText(summary.parents, summary.relations, name),
    )
    is EditorSummary.PartnershipChanges -> stringResource(Res.string.editor_summary_partnership_changes, namesOf(summary.partners, name))
    is EditorSummary.RelationChange -> stringResource(
        Res.string.editor_summary_relation_change,
        name(summary.child),
        namesOf(summary.parents, name),
        parentRelationsText(summary.parents, summary.relations, name),
    )
}

/** "Ana: biological; Luis: step", one entry per parent, "not specified" where nothing is recorded. */
@Composable
private fun parentRelationsText(parents: List<String>, relations: Map<String, ChildRelation>, name: (String?) -> String): String =
    parents.map { parent ->
        val relation = relations[parent]?.let(::relationAdjective) ?: Res.string.summary_relation_not_specified
        stringResource(Res.string.summary_parent_relation, name(parent), stringResource(relation))
    }.joinToString("; ")

@Composable
private fun problemMessage(problem: EditorProblem, draft: RelationshipDraft, check: RelationshipCheck, name: (String?) -> String): String = when (problem) {
    EditorProblem.SAME_PERSON -> stringResource(Res.string.editor_problem_same_person)
    EditorProblem.PARENT_TWICE -> stringResource(Res.string.editor_problem_parent_twice, name(check.parent))
    EditorProblem.CYCLE -> stringResource(Res.string.editor_problem_cycle, name(check.child), name(check.parent))
    EditorProblem.DUPLICATE_LINK -> stringResource(Res.string.editor_problem_duplicate, name(check.child))
    EditorProblem.NO_PARENTS -> stringResource(Res.string.editor_no_parents, name(draft.first))
    EditorProblem.DATE_ORDER -> stringResource(Res.string.editor_problem_date_order)
    EditorProblem.INVALID_DATE -> stringResource(Res.string.editor_problem_invalid_date)
    EditorProblem.RECORD_GONE -> stringResource(Res.string.editor_problem_gone)
}

internal fun editorErrorMessage(error: EditorError, draft: RelationshipDraft): StringResource = when (error) {
    EditorError.MISSING -> Res.string.editor_missing
    EditorError.SAME_PERSON, EditorError.PICKED_SAME_PERSON -> Res.string.editor_problem_same_person
    EditorError.CYCLE -> Res.string.editor_problem_cycle_short
    EditorError.DUPLICATE_LINK -> Res.string.editor_problem_duplicate_short
    EditorError.NEEDS_APPROVAL_COMBINED -> Res.string.editor_error_needs_approval
    EditorError.CHANGED -> Res.string.editor_error_changed
    EditorError.CHANGED_OFFLINE -> Res.string.editor_error_changed_offline
    EditorError.OFFLINE -> if (draft.view is EditorView.NewPerson) Res.string.editor_error_offline_person else Res.string.editor_error_offline
    EditorError.FORBIDDEN -> Res.string.error_forbidden
    EditorError.NOT_FOUND -> Res.string.error_not_found
    EditorError.INVALID -> Res.string.error_invalid
    EditorError.SERVER -> Res.string.error_server
    EditorError.NAME_REQUIRED -> Res.string.form_name_required
    EditorError.NEW_PERSON_DATE_INVALID -> Res.string.form_date_invalid
    EditorError.NEW_PERSON_DATES_OUT_OF_ORDER -> Res.string.life_dates_out_of_order
    EditorError.PICKED_PRIVATE -> Res.string.editor_picked_private
    EditorError.PICKED_NOT_A_PERSON -> Res.string.editor_picked_not_a_person
    EditorError.PICKED_WRONG_FAMILY -> Res.string.editor_picked_wrong_family
}

internal fun relationName(relation: ChildRelation): StringResource = when (relation) {
    ChildRelation.BIRTH -> Res.string.relation_birth
    ChildRelation.ADOPTED -> Res.string.relation_adopted
    ChildRelation.STEP -> Res.string.relation_step
    ChildRelation.FOSTER -> Res.string.relation_foster
}

private fun relationAdjective(relation: ChildRelation): StringResource = when (relation) {
    ChildRelation.BIRTH -> Res.string.summary_relation_birth
    ChildRelation.ADOPTED -> Res.string.summary_relation_adopted
    ChildRelation.STEP -> Res.string.summary_relation_step
    ChildRelation.FOSTER -> Res.string.summary_relation_foster
}

private fun endReasonLabel(reason: UnionEndReason): StringResource = when (reason) {
    UnionEndReason.UNKNOWN -> Res.string.end_reason_unknown
    UnionEndReason.DIVORCE -> Res.string.end_reason_divorce
    UnionEndReason.SEPARATION -> Res.string.end_reason_separation
    UnionEndReason.DEATH -> Res.string.end_reason_death
}
