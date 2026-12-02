package com.moxietech.family_tree.ui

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.activity.ActivityRules
import com.moxietech.family_tree.activity.RevertStatus
import com.moxietech.family_tree.api.ActivityEntryDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.state.ActivityError
import com.moxietech.family_tree.state.ActivityState
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Loadable
import com.moxietech.family_tree.state.PersonProfile
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.activity_by_at
import family_tree.app.shared.generated.resources.activity_changed_fields
import family_tree.app.shared.generated.resources.activity_close
import family_tree.app.shared.generated.resources.activity_created
import family_tree.app.shared.generated.resources.activity_deleted
import family_tree.app.shared.generated.resources.activity_empty
import family_tree.app.shared.generated.resources.activity_entity_citation
import family_tree.app.shared.generated.resources.activity_entity_grant
import family_tree.app.shared.generated.resources.activity_entity_invitation
import family_tree.app.shared.generated.resources.activity_entity_media
import family_tree.app.shared.generated.resources.activity_entity_membership
import family_tree.app.shared.generated.resources.activity_entity_other
import family_tree.app.shared.generated.resources.activity_entity_person
import family_tree.app.shared.generated.resources.activity_entity_place
import family_tree.app.shared.generated.resources.activity_entity_proposal
import family_tree.app.shared.generated.resources.activity_entity_source
import family_tree.app.shared.generated.resources.activity_entity_tree
import family_tree.app.shared.generated.resources.activity_error_changed
import family_tree.app.shared.generated.resources.activity_field_author
import family_tree.app.shared.generated.resources.activity_field_coordinates
import family_tree.app.shared.generated.resources.activity_field_hierarchy
import family_tree.app.shared.generated.resources.activity_field_name
import family_tree.app.shared.generated.resources.activity_field_other
import family_tree.app.shared.generated.resources.activity_field_photo
import family_tree.app.shared.generated.resources.activity_field_publisher
import family_tree.app.shared.generated.resources.activity_field_repository
import family_tree.app.shared.generated.resources.activity_field_title
import family_tree.app.shared.generated.resources.activity_field_type
import family_tree.app.shared.generated.resources.activity_field_url
import family_tree.app.shared.generated.resources.activity_intro
import family_tree.app.shared.generated.resources.activity_is_revert
import family_tree.app.shared.generated.resources.activity_load_more
import family_tree.app.shared.generated.resources.activity_merged
import family_tree.app.shared.generated.resources.activity_refresh
import family_tree.app.shared.generated.resources.activity_revert
import family_tree.app.shared.generated.resources.activity_reverted
import family_tree.app.shared.generated.resources.activity_someone
import family_tree.app.shared.generated.resources.activity_superseded
import family_tree.app.shared.generated.resources.activity_title
import family_tree.app.shared.generated.resources.activity_updated
import family_tree.app.shared.generated.resources.children
import family_tree.app.shared.generated.resources.error_forbidden
import family_tree.app.shared.generated.resources.error_invalid
import family_tree.app.shared.generated.resources.error_not_found
import family_tree.app.shared.generated.resources.error_server
import family_tree.app.shared.generated.resources.error_unavailable
import family_tree.app.shared.generated.resources.given_names
import family_tree.app.shared.generated.resources.life_story
import family_tree.app.shared.generated.resources.loading
import family_tree.app.shared.generated.resources.merge_living_status
import family_tree.app.shared.generated.resources.partners
import family_tree.app.shared.generated.resources.proposal_child_in
import family_tree.app.shared.generated.resources.proposal_event_of
import family_tree.app.shared.generated.resources.proposal_field_event_date
import family_tree.app.shared.generated.resources.proposal_field_event_notes
import family_tree.app.shared.generated.resources.proposal_field_event_place
import family_tree.app.shared.generated.resources.proposal_field_event_subject
import family_tree.app.shared.generated.resources.proposal_field_union_dates
import family_tree.app.shared.generated.resources.proposal_other_record
import family_tree.app.shared.generated.resources.proposal_union_of
import family_tree.app.shared.generated.resources.retry
import family_tree.app.shared.generated.resources.sex
import family_tree.app.shared.generated.resources.surname_maternal
import family_tree.app.shared.generated.resources.surname_paternal
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * FT-016: the activity pane on the tree screen, for the tree owner and whole-tree admins.
 * It renders what the server sent and decides nothing itself: every entry with who made
 * it and when, what changed (field names only, never raw values), and a Revert button
 * only on entries the server marked revertible. People show by their name in the tree
 * (or the localized private label); a removed record by its stored name, as plain text
 * after [PersonProfile.cleanText]; IDs are never shown.
 */
@Composable
internal fun ActivityPane(
    panel: ActivityState,
    graph: TreeGraphDto,
    label: (PersonDto) -> String,
    controller: FamilyTreeController,
) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(screenPadding()), contentAlignment = Alignment.TopCenter) {
        Surface(
            modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
            color = Palette.surface,
            border = BorderStroke(1.dp, Palette.border),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(screenPadding()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(Res.string.activity_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(Res.string.activity_intro), color = Palette.muted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = controller::closeActivity, enabled = panel.busyId == null) {
                        Text(stringResource(Res.string.activity_close))
                    }
                    TextButton(onClick = controller::refreshActivity, enabled = panel.busyId == null) {
                        Text(stringResource(Res.string.activity_refresh))
                    }
                }
                if (panel.reverted) Text(stringResource(Res.string.activity_reverted), color = Palette.accent)
                panel.error?.let { Text(stringResource(activityErrorMessage(it)), color = MaterialTheme.colorScheme.error) }
                when (val entries = panel.entries) {
                    Loadable.Loading -> Text(stringResource(Res.string.loading), color = Palette.muted)
                    is Loadable.Failed -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(failureMessage(entries.failure)), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = controller::refreshActivity) { Text(stringResource(Res.string.retry)) }
                    }
                    is Loadable.Ready -> {
                        if (entries.value.isEmpty()) Text(stringResource(Res.string.activity_empty), color = Palette.muted)
                        val peopleById = graph.people.associateBy { it.id }
                        entries.value.forEach { entry ->
                            HorizontalDivider(color = Palette.border)
                            ActivityRow(entry, panel, graph, peopleById, label, controller)
                        }
                        if (panel.nextBefore != null) {
                            OutlinedButton(onClick = controller::loadMoreActivity, enabled = !panel.loadingMore && !panel.refreshing) {
                                Text(stringResource(if (panel.loadingMore) Res.string.loading else Res.string.activity_load_more))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(
    entry: ActivityEntryDto,
    panel: ActivityState,
    graph: TreeGraphDto,
    peopleById: Map<String, PersonDto>,
    label: (PersonDto) -> String,
    controller: FamilyTreeController,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(headline(entry, graph, peopleById, label), fontWeight = FontWeight.SemiBold)
        val actor = PersonProfile.cleanText(entry.actorName)?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.activity_someone)
        Text(stringResource(Res.string.activity_by_at, actor, shortTime(entry.at)), color = Palette.muted, fontSize = 13.sp)
        val fields = ActivityRules.changedFields(entry.before, entry.after).map { fieldLabel(it) }.distinct()
        if (fields.isNotEmpty()) {
            Text(stringResource(Res.string.activity_changed_fields, fields.map { stringResource(it) }.joinToString(", ")), fontSize = 13.sp)
        }
        if (entry.revertsEntryId != null) Text(stringResource(Res.string.activity_is_revert), color = Palette.muted, fontSize = 13.sp)
        when (entry.revert) {
            RevertStatus.AVAILABLE.name -> OutlinedButton(onClick = { controller.revertActivity(entry.id) }, enabled = panel.busyId == null) {
                Text(stringResource(if (panel.busyId == entry.id) Res.string.loading else Res.string.activity_revert))
            }
            RevertStatus.SUPERSEDED.name -> Text(stringResource(Res.string.activity_superseded), color = Palette.muted, fontSize = 12.sp)
            else -> Unit
        }
    }
}

/** "Added the person Ana", "Changed the union of Ana & Juan", "Merged two people", … */
@Composable
private fun headline(entry: ActivityEntryDto, graph: TreeGraphDto, peopleById: Map<String, PersonDto>, label: (PersonDto) -> String): String {
    if (entry.entityType == "PersonMerge") return stringResource(Res.string.activity_merged)
    val subject = subjectText(entry, graph, peopleById, label)
    return stringResource(
        when (entry.action) {
            "CREATE" -> Res.string.activity_created
            "DELETE" -> Res.string.activity_deleted
            else -> Res.string.activity_updated
        },
        subject,
    )
}

/**
 * The record an entry is about. People are named from the tree when they are still in it,
 * otherwise from the stored snapshot (only the owner and whole-tree admins get these, and
 * they see everyone); other kinds of record by kind only.
 */
@Composable
private fun subjectText(entry: ActivityEntryDto, graph: TreeGraphDto, peopleById: Map<String, PersonDto>, label: (PersonDto) -> String): String {
    val other = stringResource(Res.string.proposal_other_record)
    val snapshot = entry.after ?: entry.before
    fun text(key: String): String? = snapshot.string(key)?.let(PersonProfile::cleanText)?.takeIf { it.isNotBlank() }
    fun person(id: String?): String? = id?.let { peopleById[it] }?.let(label)

    @Composable
    fun unionOf(partners: List<String?>): String =
        stringResource(Res.string.proposal_union_of, partners.filterNotNull().joinToString(" & ") { person(it) ?: other })

    return when (entry.entityType) {
        ActivityRules.PERSON -> stringResource(Res.string.activity_entity_person, person(entry.entityId) ?: text("fullName") ?: other)
        ActivityRules.UNION -> unionOf(listOf(snapshot.string("partner1Id"), snapshot.string("partner2Id")))
        ActivityRules.UNION_CHILD -> stringResource(
            Res.string.proposal_child_in,
            person(entry.entityId.substringAfter(':')) ?: other,
            unionOf(listOf(snapshot.string("partner1Id"), snapshot.string("partner2Id"))),
        )
        ActivityRules.EVENT -> {
            val type = snapshot.string("type")?.let { stringResource(eventLabel(it)) } ?: other
            val about = person(snapshot.string("personId"))
                ?: snapshot.string("unionId")?.let { id -> graph.unions.firstOrNull { it.id == id } }
                    ?.let { unionOf(listOf(it.partner1Id, it.partner2Id)) }
            if (about == null) type else stringResource(Res.string.proposal_event_of, type, about)
        }
        ActivityRules.PLACE -> stringResource(Res.string.activity_entity_place, text("name") ?: other)
        ActivityRules.SOURCE -> stringResource(Res.string.activity_entity_source, text("title") ?: other)
        ActivityRules.CITATION -> stringResource(Res.string.activity_entity_citation)
        "Grant" -> stringResource(Res.string.activity_entity_grant)
        "Invitation" -> stringResource(Res.string.activity_entity_invitation)
        "Membership" -> stringResource(Res.string.activity_entity_membership)
        "Media" -> stringResource(Res.string.activity_entity_media)
        "Tree" -> stringResource(Res.string.activity_entity_tree)
        "ChangeProposal" -> stringResource(Res.string.activity_entity_proposal)
        else -> stringResource(Res.string.activity_entity_other)
    }
}

private fun JsonObject?.string(key: String): String? =
    (this?.get(key) as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull

/** `2026-12-01T14:03:22.123Z` as `2026-12-01 14:03` (UTC). */
internal fun shortTime(at: String): String = at.take(16).replace('T', ' ')

/** The localized name of a stored snapshot key; related keys share one label. */
private fun fieldLabel(key: String): StringResource = when (key) {
    "givenNames" -> Res.string.given_names
    "surnamePaternal" -> Res.string.surname_paternal
    "surnameMaternal" -> Res.string.surname_maternal
    "sex" -> Res.string.sex
    "isLiving" -> Res.string.merge_living_status
    "bio" -> Res.string.life_story
    "profileMediaId" -> Res.string.activity_field_photo
    "partner1Id", "partner2Id" -> Res.string.partners
    "type" -> Res.string.activity_field_type
    "startDate", "endDate" -> Res.string.proposal_field_union_dates
    "children" -> Res.string.children
    "personId", "unionId" -> Res.string.proposal_field_event_subject
    "date" -> Res.string.proposal_field_event_date
    "place" -> Res.string.proposal_field_event_place
    "notes" -> Res.string.proposal_field_event_notes
    "name" -> Res.string.activity_field_name
    "hierarchy" -> Res.string.activity_field_hierarchy
    "latitude", "longitude" -> Res.string.activity_field_coordinates
    "title" -> Res.string.activity_field_title
    "author" -> Res.string.activity_field_author
    "publisher" -> Res.string.activity_field_publisher
    "repository" -> Res.string.activity_field_repository
    "url" -> Res.string.activity_field_url
    else -> Res.string.activity_field_other
}

private fun activityErrorMessage(error: ActivityError): StringResource = when (error) {
    ActivityError.CHANGED -> Res.string.activity_error_changed
    ActivityError.FORBIDDEN -> Res.string.error_forbidden
    ActivityError.NOT_FOUND -> Res.string.error_not_found
    ActivityError.INVALID -> Res.string.error_invalid
    ActivityError.UNAVAILABLE -> Res.string.error_unavailable
    ActivityError.SERVER -> Res.string.error_server
}
