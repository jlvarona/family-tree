package com.moxietech.family_tree.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.state.FamilyDetails
import com.moxietech.family_tree.state.FamilyDetailsView
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.PersonFamilyLink
import com.moxietech.family_tree.state.RemovalError
import com.moxietech.family_tree.state.RemovalState
import com.moxietech.family_tree.state.RemovalTarget
import com.moxietech.family_tree.tree.CanvasTarget
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.children
import family_tree.app.shared.generated.resources.error_forbidden
import family_tree.app.shared.generated.resources.error_invalid
import family_tree.app.shared.generated.resources.error_server
import family_tree.app.shared.generated.resources.family_details_add_child
import family_tree.app.shared.generated.resources.family_details_alone
import family_tree.app.shared.generated.resources.family_details_change
import family_tree.app.shared.generated.resources.family_details_change_label
import family_tree.app.shared.generated.resources.family_details_child_of
import family_tree.app.shared.generated.resources.family_details_close
import family_tree.app.shared.generated.resources.family_details_edit
import family_tree.app.shared.generated.resources.family_details_families
import family_tree.app.shared.generated.resources.family_details_gone
import family_tree.app.shared.generated.resources.family_details_marked
import family_tree.app.shared.generated.resources.family_details_no_children
import family_tree.app.shared.generated.resources.family_details_of
import family_tree.app.shared.generated.resources.family_details_open
import family_tree.app.shared.generated.resources.family_details_open_label
import family_tree.app.shared.generated.resources.family_details_read_only
import family_tree.app.shared.generated.resources.family_details_remove_child
import family_tree.app.shared.generated.resources.family_details_remove_child_label
import family_tree.app.shared.generated.resources.family_details_remove_family
import family_tree.app.shared.generated.resources.family_details_title
import family_tree.app.shared.generated.resources.family_details_with
import family_tree.app.shared.generated.resources.family_remove_blocked
import family_tree.app.shared.generated.resources.family_remove_changed
import family_tree.app.shared.generated.resources.family_remove_child_question
import family_tree.app.shared.generated.resources.family_remove_confirm
import family_tree.app.shared.generated.resources.family_remove_family_question
import family_tree.app.shared.generated.resources.family_remove_gone
import family_tree.app.shared.generated.resources.family_remove_keep
import family_tree.app.shared.generated.resources.family_remove_offline
import family_tree.app.shared.generated.resources.family_remove_referenced
import family_tree.app.shared.generated.resources.family_remove_sending
import family_tree.app.shared.generated.resources.private_person
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** FT-120: what the family details can do; [of] wires them to the controller (tests pass their own). */
internal class FamilyDetailsActions(
    val close: () -> Unit,
    val edit: (EditorStart) -> Unit,
    val askRemoval: (RemovalTarget) -> Unit,
    val confirm: () -> Unit,
    val cancel: () -> Unit,
) {
    companion object {
        fun of(controller: FamilyTreeController) = FamilyDetailsActions(
            close = controller::closeFamilyDetails,
            edit = controller::openRelationshipEditor,
            askRemoval = controller::askRemoval,
            confirm = controller::confirmRemoval,
            cancel = controller::cancelRemoval,
        )
    }
}

/**
 * FT-120: a family's details (FT-110 contract §4): partners, type, dates and ending as the
 * server sends them, the children with how each belongs to the family, and, for someone who
 * may edit relationships, **Edit partnership**, **Add a child**, **Remove partnership** and
 * per child **Change** and **Remove from family**. Actions touching a person hidden from the
 * viewer aren't offered. Removals are confirmed inline, naming the connection and saying no
 * person is deleted; a partnership with children is refused with their names. Viewers see the
 * same facts read-only.
 */
@Composable
internal fun FamilyDetailsPane(
    target: CanvasTarget,
    graph: TreeGraphDto,
    removal: RemovalState?,
    label: (PersonDto) -> String,
    canEdit: Boolean,
    actions: FamilyDetailsActions,
    modifier: Modifier = Modifier,
) {
    val peopleById = remember(graph) { graph.people.associateBy { it.id } }
    val privateLabel = stringResource(Res.string.private_person)
    val name: (String?) -> String = { id -> id?.let(peopleById::get)?.let(label) ?: privateLabel }
    val hidden: (String) -> Boolean = { id -> peopleById[id]?.redacted != false }
    val view = remember(graph, target) { FamilyDetails.of(graph, target) }
    Column(
        modifier.background(Palette.surface).verticalScroll(rememberScrollState()).padding(screenPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.family_details_title),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Palette.muted,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            val close = stringResource(Res.string.family_details_close)
            TextButton(onClick = actions.close, modifier = Modifier.semantics { contentDescription = close }) { Text("✕") }
        }
        if (view == null) {
            Text(stringResource(Res.string.family_details_gone), color = Palette.muted)
            return@Column
        }
        val partnerNames = namesOf(view.partners, name)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.family_details_of, partnerNames), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(familyDetail(view.union), color = Palette.muted, fontSize = 14.sp)
        }
        val ownRemoval = removal?.takeIf { it.target.unionId == view.unionId }
        ChildrenList(view, name, hidden, canEdit && ownRemoval == null, actions)
        if (ownRemoval != null) {
            RemovalCard(ownRemoval, partnerNames, name, actions)
        } else if (canEdit) {
            val partnersVisible = view.partners.none(hidden)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // A hidden partner's dates aren't sent, so an edit could overwrite them: not offered.
                if (partnersVisible) {
                    OutlinedButton(onClick = { actions.edit(EditorStart.EditPartnership(view.unionId)) }) {
                        Text(stringResource(Res.string.family_details_edit))
                    }
                }
                OutlinedButton(onClick = { actions.edit(EditorStart.AddChildTo(view.unionId)) }) {
                    Text(stringResource(Res.string.family_details_add_child))
                }
                if (partnersVisible) {
                    OutlinedButton(onClick = { actions.askRemoval(RemovalTarget.Family(view.unionId)) }) {
                        Text(stringResource(Res.string.family_details_remove_family))
                    }
                }
            }
        } else {
            Text(stringResource(Res.string.family_details_read_only), color = Palette.muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ChildrenList(
    view: FamilyDetailsView,
    name: (String?) -> String,
    hidden: (String) -> Boolean,
    editable: Boolean,
    actions: FamilyDetailsActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.children).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.muted)
        if (view.children.isEmpty()) Text(stringResource(Res.string.family_details_no_children), fontSize = 13.sp, color = Palette.muted)
        view.children.forEach { row ->
            val child = name(row.childId)
            // The relation is always written out (never colour or a dash alone); the marked child says so in words.
            val parts = buildList {
                add(child)
                add(stringResource(relationName(row.relation ?: ChildRelation.BIRTH)))
                if (row.marked) add(stringResource(Res.string.family_details_marked))
            }
            Column(
                Modifier.fillMaxWidth().then(
                    if (row.marked) Modifier.background(Palette.noticeBackground, MaterialTheme.shapes.small) else Modifier,
                ).padding(vertical = 4.dp, horizontal = 6.dp),
            ) {
                Text(parts.joinToString(" · "), fontSize = 14.sp, fontWeight = if (row.marked) FontWeight.SemiBold else FontWeight.Normal)
                if (editable && !hidden(row.childId)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val change = stringResource(Res.string.family_details_change_label, child)
                        TextButton(
                            onClick = { actions.edit(EditorStart.EditChildLink(view.unionId, row.childId)) },
                            modifier = Modifier.semantics { contentDescription = change },
                        ) { Text(stringResource(Res.string.family_details_change)) }
                        val remove = stringResource(Res.string.family_details_remove_child_label, child)
                        TextButton(
                            onClick = { actions.askRemoval(RemovalTarget.Child(view.unionId, row.childId)) },
                            modifier = Modifier.semantics { contentDescription = remove },
                        ) { Text(stringResource(Res.string.family_details_remove_child)) }
                    }
                }
            }
        }
    }
}

/** The confirmation, the refusal or the failure of a removal, read out as it changes. */
@Composable
private fun RemovalCard(
    removal: RemovalState,
    partnerNames: String,
    name: (String?) -> String,
    actions: FamilyDetailsActions,
) {
    val question = when (val target = removal.target) {
        is RemovalTarget.Child -> stringResource(Res.string.family_remove_child_question, name(target.childId), partnerNames)
        is RemovalTarget.Family -> stringResource(Res.string.family_remove_family_question, partnerNames)
    }
    val message = when (removal.error) {
        null -> question
        RemovalError.HAS_CHILDREN -> stringResource(Res.string.family_remove_blocked, removal.blockers.joinToString(", ") { name(it) })
        else -> stringResource(removalErrorMessage(removal.error))
    }
    Surface(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        color = Palette.noticeBackground,
        border = BorderStroke(1.dp, Palette.border),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            // Offline: the question stays above the error, so it's clear what *Remove* will do again.
            if (removal.error == RemovalError.OFFLINE || removal.error == RemovalError.SERVER) Text(question, fontSize = 13.sp, color = Palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (removal.sending) {
                    Text(stringResource(Res.string.family_remove_sending), color = Palette.muted)
                } else {
                    if (removal.canConfirm) {
                        Button(onClick = actions.confirm) { Text(stringResource(Res.string.family_remove_confirm)) }
                    }
                    OutlinedButton(onClick = actions.cancel) { Text(stringResource(Res.string.family_remove_keep)) }
                }
            }
        }
    }
}

private fun removalErrorMessage(error: RemovalError): StringResource = when (error) {
    RemovalError.HAS_CHILDREN -> Res.string.family_remove_blocked
    RemovalError.REFERENCED -> Res.string.family_remove_referenced
    RemovalError.CHANGED -> Res.string.family_remove_changed
    RemovalError.NOT_FOUND -> Res.string.family_remove_gone
    RemovalError.OFFLINE -> Res.string.family_remove_offline
    RemovalError.FORBIDDEN -> Res.string.error_forbidden
    RemovalError.INVALID -> Res.string.error_invalid
    RemovalError.SERVER -> Res.string.error_server
}

/**
 * FT-120: the families beside a person, each with a **Details** button: the way into family
 * details without selecting a line (keyboard, screen readers, the person page).
 */
@Composable
internal fun PersonFamilies(
    personId: String,
    graph: TreeGraphDto,
    name: (String?) -> String,
    onOpen: (CanvasTarget) -> Unit,
) {
    val families = remember(graph, personId) { FamilyDetails.familiesOf(graph, personId) }
    if (families.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.family_details_families).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.muted)
        families.forEach { family -> PersonFamilyRow(family, name, onOpen) }
    }
}

@Composable
private fun PersonFamilyRow(family: PersonFamilyLink, name: (String?) -> String, onOpen: (CanvasTarget) -> Unit) {
    val detail = familyDetail(family.union)
    val others = namesOf(family.otherPartners, name)
    val text = when {
        family.asChild != null -> stringResource(
            Res.string.family_details_child_of,
            others,
            stringResource(relationName(family.asChild)),
        )
        family.otherPartners.isEmpty() -> stringResource(Res.string.family_details_alone, detail)
        else -> stringResource(Res.string.family_details_with, others, detail)
    }
    val partners = namesOf(listOfNotNull(family.union.partner1Id, family.union.partner2Id), name)
    val openLabel = stringResource(Res.string.family_details_open_label, partners)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = { onOpen(family.target) }, modifier = Modifier.semantics { contentDescription = openLabel }) {
            Text(stringResource(Res.string.family_details_open))
        }
    }
}
