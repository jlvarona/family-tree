package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.GedcomDate
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.domain.UnionEndReason
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.format.DuplicatePersonScorer
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.format.PersonNameFormatter
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.relationships.Family
import com.moxietech.family_tree.relationships.FamilyChoices
import com.moxietech.family_tree.relationships.ParentRelations
import com.moxietech.family_tree.relationships.RelationshipGraph
import com.moxietech.family_tree.relationships.RelationshipProblem
import com.moxietech.family_tree.relationships.RelationshipRules
import com.moxietech.family_tree.relationships.UnionKinds
import com.moxietech.family_tree.tree.DraftShape
import com.moxietech.family_tree.tree.partners
import com.moxietech.family_tree.validation.Validation

/*
 * FT-114: the shared relationship editor (FT-110 contract §2–§6), as plain data and pure
 * functions. Every entry point (Connect to…, Add partner / parent / child / sibling, and
 * FT-120's edits) opens one [RelationshipDraft]; [RelationshipEditor.reduce] applies the
 * user's choices and [RelationshipEditor.check] decides what is missing, what blocks Save,
 * what warns, what is summarized and what would be sent. The controller only adds I/O.
 */

/**
 * What the editor records, seen from the person it started from ([RelationshipDraft.first]):
 * [PARENT] the second person is a parent of the first, [CHILD] a child of the first,
 * [SIBLING] the second person is linked as a sibling of the first (a parent/family link).
 */
enum class RelationshipKind { PARTNERS, PARENT, CHILD, SIBLING }

/** *Add sibling*: which parents the two share (§3.4). No default. */
enum class SharedParents { BOTH, ONE }

/** A child's other parent (§3.3): a person, or *Unspecified* ("Only Ana is known"). */
sealed interface OtherParent {
    data class Person(val id: String) : OtherParent

    data object Unspecified : OtherParent
}

/** Which person a chooser fills. */
enum class PersonSlot {
    /** The second person (a partner, parent, child or sibling). */
    SECOND,

    /** A child's other parent. */
    OTHER_PARENT,
}

/** Partnership fields (§3.2). [ended] has no default when creating. */
data class PartnershipFields(
    val type: UnionType? = null,
    /** FT-131: as the date input reports it (typed text, ISO value, problem). */
    val startDate: DateFieldValue = DateFieldValue(),
    val ended: Boolean? = null,
    val endDate: DateFieldValue = DateFieldValue(),
    val endReason: UnionEndReason = UnionEndReason.UNKNOWN,
)

/** The short person form inside the editor. */
data class NewPersonFields(
    val givenNames: String = "",
    val surnamePaternal: String = "",
    val surnameMaternal: String = "",
    val sex: Sex = Sex.UNKNOWN,
    val isLiving: Boolean = true,
    /** FT-132: optional; a death date only for someone not living. */
    val birthDate: DateFieldValue = DateFieldValue(),
    val deathDate: DateFieldValue = DateFieldValue(),
) {
    fun toInput(): PersonInput = PersonInput(givenNames, surnamePaternal, surnameMaternal, sex, isLiving, birthDate = birthDate, deathDate = deathDate)
}

/** An existing record the editor changes (FT-120 opens these). */
sealed interface EditTarget {
    data class Partnership(val unionId: String, val version: Long) : EditTarget

    data class ChildLink(val unionId: String, val childId: String, val version: Long) : EditTarget
}

/** What the editor shows (§6: each level unwinds on Back). */
sealed interface EditorView {
    data object Form : EditorView

    data class Search(val slot: PersonSlot, val query: String = "") : EditorView

    data class NewPerson(val slot: PersonSlot, val fields: NewPersonFields = NewPersonFields(), val saving: Boolean = false) : EditorView

    /** Choosing a person on the tree (tree screen only); the editor waits behind a banner. */
    data class PickOnTree(val slot: PersonSlot) : EditorView

    /** "Discard this relationship? Nothing has been saved." */
    data object ConfirmDiscard : EditorView
}

/** Why a save or a step failed, localized by the UI. */
enum class EditorError {
    /** Required choices are missing; they are marked. */
    MISSING,

    /** The server refused it as the same person twice. */
    SAME_PERSON,

    /** The server found a cycle. */
    CYCLE,

    /** The child is already in that family (the server's check). */
    DUPLICATE_LINK,

    /** A new family with a child needs approval and can't be queued as one change yet (FT-113, until FT-122). */
    NEEDS_APPROVAL_COMBINED,

    /** A `409` the editor can't explain: someone changed the family meanwhile. */
    CHANGED,

    /**
     * *Load the latest and review* couldn't reach the server (on mobile it may only have the
     * offline copy): nothing changed on screen and the conflict is still open.
     */
    CHANGED_OFFLINE,

    /** Offline or the server unreachable; nothing was saved and nothing is sent later. */
    OFFLINE,
    FORBIDDEN,
    NOT_FOUND,
    INVALID,
    SERVER,

    /** The new person needs a given name. */
    NAME_REQUIRED,

    /** FT-132: the new person's birth or death date can't be read (the field says why). */
    NEW_PERSON_DATE_INVALID,

    /** FT-132: the new person's birth is certainly after their death. */
    NEW_PERSON_DATES_OUT_OF_ORDER,

    /** A person already in the draft was picked on the tree. */
    PICKED_SAME_PERSON,

    /** A private placeholder was picked on the tree. */
    PICKED_PRIVATE,

    /** FT-115: a family was tapped while picking a person (only the other parent can be chosen by family). */
    PICKED_NOT_A_PERSON,

    /** FT-115: a family tapped for the other parent doesn't include the parent already chosen. */
    PICKED_WRONG_FAMILY,
}

/** One opening of the editor. [id] identifies it, so a late answer for another draft is dropped. */
data class RelationshipDraft(
    val id: Long,
    val treeId: String,
    /** The person the editor started from (for an edited partnership: its first partner; for a child link: the child). */
    val first: String,
    val second: String? = null,
    val kind: RelationshipKind? = null,
    /** Connect to…: the named direction question is shown, and nothing is preselected (§3.1). */
    val askDirection: Boolean = false,
    val partnership: PartnershipFields = PartnershipFields(),
    val otherParent: OtherParent? = null,
    /** The family the child joins when several match ([RelationshipCheck.familyOptions]). */
    val familyId: String? = null,
    /**
     * FT-112/FT-142: the child's relationship to each parent answered so far, by person ID. A
     * key is an answer; a null value is "Not specified" (no relationship recorded to that
     * parent). Only the current parents' answers count ([RelationshipCheck.askedParents]).
     */
    val relations: Map<String, ChildRelation?> = emptyMap(),
    val shared: SharedParents? = null,
    val sharedParent: String? = null,
    val editing: EditTarget? = null,
    /** Editing a partnership that had an end date or an end reason. */
    val wasEnded: Boolean = false,
    val view: EditorView = EditorView.Form,
    /** The query and the new-person fields survive leaving and reopening those views. */
    val lastQuery: String = "",
    val newPerson: NewPersonFields = NewPersonFields(),
    val changed: Boolean = false,
    /** Save was pressed with choices missing: they are marked from now on. */
    val showMissing: Boolean = false,
    /** "This is correct": a third biological parent confirmed. Any later change takes it back. */
    val confirmBiologicalParents: Boolean = false,
    val saving: Boolean = false,
    val error: EditorError? = null,
    /** People created inside this draft ("Pedro was added to the tree…"). */
    val createdPeople: List<String> = emptyList(),
    /** The server's duplicate check for the person just created: people they may already be. */
    val possibleDuplicates: List<String> = emptyList(),
    /** The last save sent and its request ID: the same save again reuses the ID (FT-113 retries). */
    val sent: SentSave? = null,
    /** The server asked to confirm a third biological parent for the save in [sent]. */
    val serverWarnsBiologicalParents: Boolean = false,
    /** FT-115: opened as *Add a child to this family* ([EditorStart.AddChildTo]); names the title. */
    val startFamily: String? = null,
    /**
     * FT-116: the person whose card started the flow (the handle's or shortcut's person, the
     * person dropped on a family), kept whatever roles the draft later swaps, so the keyboard
     * focus returns to that card when the flow closes. Null when it started from no card (an
     * edit or *Add a child* from the family details).
     */
    val origin: String? = null,
    /**
     * FT-121: an edited record's values as last read (the partnership fields, or the child's
     * relationship to each parent), so *Load the latest and review* keeps only what the user
     * changed and takes everything else from the latest record instead of writing old values back.
     */
    val loadedPartnership: PartnershipFields? = null,
    val loadedRelations: Map<String, ChildRelation?>? = null,
)

data class SentSave(val plan: SavePlan, val requestId: String)

/** What a Save sends (FT-113 requests, §3.7). */
sealed interface SavePlan {
    data class Partnership(
        val partner1: String,
        val partner2: String,
        val type: UnionType,
        val startDate: String?,
        val endDate: String?,
        val endReason: UnionEndReason?,
    ) : SavePlan

    /** [parents]: the relationship recorded to each parent, in partner order; a parent left out is "Not specified". */
    data class LinkChild(val unionId: String, val child: String, val parents: Map<String, ChildRelation>, val confirm: Boolean) : SavePlan

    data class NewFamilyWithChild(
        val partner1: String,
        val partner2: String?,
        val child: String,
        val parents: Map<String, ChildRelation>,
        val confirm: Boolean,
    ) : SavePlan

    data class UpdatePartnership(
        val unionId: String,
        val version: Long,
        val partner1: String,
        val partner2: String?,
        val type: UnionType,
        val startDate: String?,
        val endDate: String?,
        val endReason: UnionEndReason?,
    ) : SavePlan

    data class UpdateChildRelation(
        val unionId: String,
        val child: String,
        val version: Long,
        val parents: Map<String, ChildRelation>,
        val confirm: Boolean,
    ) : SavePlan
}

/** A required choice still to make, marked once Save was pressed (§3.5). */
enum class Missing { DIRECTION, SECOND, TYPE, ENDED, OTHER_PARENT, FAMILY, RELATION, SHARED, SHARED_PARENT }

/** What blocks Save (§3.5). */
enum class EditorProblem {
    /** Choose two different people. */
    SAME_PERSON,

    /** The other parent is the parent already chosen. */
    PARENT_TWICE,

    /** The child is already a parent or ancestor of a parent. */
    CYCLE,

    /** The child is already in that family; offers to view it. */
    DUPLICATE_LINK,

    /** *Add sibling* for someone with no recorded parents: add a parent first. */
    NO_PARENTS,

    /** The end date is before the start date. */
    DATE_ORDER,

    /** FT-140: a date can't be read; nothing is sent (the API would refuse it too). */
    INVALID_DATE,

    /** The record being edited is no longer in the tree. */
    RECORD_GONE,
}

/** What Save would record, for the plain summary before Save (§3.6). The UI words it. */
sealed interface EditorSummary {
    data class NewPartnership(val partner1: String, val partner2: String, val type: UnionType) : EditorSummary

    /**
     * [parents]: the family's partners (one when the other parent is unspecified); [relations]
     * the relationship to each of them (absent: "Not specified"); [newFamily] when Save records it.
     */
    data class Child(val child: String, val relations: Map<String, ChildRelation>, val parents: List<String>, val newFamily: Boolean) : EditorSummary

    data class PartnershipChanges(val partners: List<String>) : EditorSummary

    data class RelationChange(val child: String, val relations: Map<String, ChildRelation>, val parents: List<String>) : EditorSummary
}

/** [RelationshipEditor.check]'s answer for a draft and the tree as loaded. */
data class RelationshipCheck(
    val missing: Set<Missing> = emptySet(),
    val problem: EditorProblem? = null,
    /** A third biological parent: Save needs *This is correct* (also when the server says so). */
    val warnsBiologicalParents: Boolean = false,
    /** Non-null when nothing is missing and nothing blocks Save. */
    val plan: SavePlan? = null,
    val summary: EditorSummary? = null,
    /** The parent (or shared parent) and the child of a parenthood, once known. */
    val parent: String? = null,
    val child: String? = null,
    /** The families the child may join (asked only when more than one). */
    val familyOptions: List<UnionDto> = emptyList(),
    /** Save records a new family (§3.3 note). */
    val newFamily: Boolean = false,
    /** The couple's existing partnerships, listed when adding another (§3.2). */
    val existingPartnerships: List<UnionDto> = emptyList(),
    /** A half-sibling's chosen parents are the sibling's own family: they are full siblings (§3.4). */
    val ownFamily: Boolean = false,
    /** *Not ended* on a record that had an end: Save removes the end date and how it ended. */
    val clearsEnd: Boolean = false,
    /** *Add sibling*: the sibling's recorded parents, for the shared-parent choice. */
    val siblingParents: List<String> = emptyList(),
    /** The duplicate family, for *View relationship*. */
    val duplicateFamily: String? = null,
    /**
     * FT-142: the parents whose relationship to the child is asked, one question each, in
     * partner order, once they are known. A parent hidden from the viewer is never asked: a
     * new link records nothing to them, an edited one keeps what was recorded.
     */
    val askedParents: List<String> = emptyList(),
)

/** Where the editor was opened from and with what (§2). */
sealed interface EditorStart {
    /** Connect to…: the second person is chosen next, then the direction question. */
    data class Connect(val first: String, val second: String? = null) : EditorStart

    /** Add partner / parent / child / sibling: the category is named by the shortcut. */
    data class Shortcut(val first: String, val kind: RelationshipKind) : EditorStart

    /** FT-120: edit a partnership's type, dates and ending. */
    data class EditPartnership(val unionId: String) : EditorStart

    /** FT-120: change how a child belongs to a family. */
    data class EditChildLink(val unionId: String, val childId: String) : EditorStart

    /**
     * FT-115: *Add a child to Ana and Luis's family*, the family preselected: a drop on a
     * couple's dot ([child]: the person dropped) or, with FT-120, the family's details.
     */
    data class AddChildTo(val unionId: String, val child: String? = null) : EditorStart

    /**
     * FT-115: a drop on empty canvas, *New person as [first]'s partner / child / parent*:
     * the editor opens at its short person form; once that person is saved, both are filled.
     */
    data class NewPersonAs(val first: String, val kind: RelationshipKind) : EditorStart
}

/** The user's changes to a draft. Navigation (Back, Cancel) is handled by the controller. */
sealed interface EditorAction {
    data class ChooseKind(val kind: RelationshipKind) : EditorAction

    /** Swaps parent and child (§3.1's direction, as an action). */
    data object Swap : EditorAction

    data class SetOtherParent(val choice: OtherParent?) : EditorAction

    data class SetFamily(val unionId: String) : EditorAction

    /** FT-142: the child's relationship to [parent]; null is "Not specified". */
    data class SetRelation(val parent: String, val relation: ChildRelation?) : EditorAction

    data class SetShared(val shared: SharedParents) : EditorAction

    data class SetSharedParent(val personId: String) : EditorAction

    data class SetType(val type: UnionType) : EditorAction

    /** FT-131: the date input's report; [text] alone reads the FT-140 written forms ([DateFieldValue.written]). */
    data class SetStartDate(val value: DateFieldValue) : EditorAction {
        constructor(text: String) : this(DateFieldValue.written(text))
    }

    data class SetEnded(val ended: Boolean) : EditorAction

    data class SetEndDate(val value: DateFieldValue) : EditorAction {
        constructor(text: String) : this(DateFieldValue.written(text))
    }

    data class SetEndReason(val reason: UnionEndReason) : EditorAction

    data class OpenSearch(val slot: PersonSlot) : EditorAction

    data class SetQuery(val query: String) : EditorAction

    data class OpenNewPerson(val slot: PersonSlot) : EditorAction

    data class SetNewPerson(val fields: NewPersonFields) : EditorAction

    data class OpenPickOnTree(val slot: PersonSlot) : EditorAction

    /** A person chosen from search results, the partner list or the duplicate suggestions. */
    data class ChoosePerson(val slot: PersonSlot, val personId: String) : EditorAction
}

/** A possible match for the new person, scored against the people the user can see. */
data class DuplicateSuggestion(val personId: String, val score: Int)

object RelationshipEditor {

    /** Suggestions shown while typing a new person, best first. */
    const val MAX_SUGGESTIONS = 5

    /** Search results shown at once. */
    const val MAX_RESULTS = 30

    /** A fresh draft for [start] on [graph], or null when the records it names aren't there. */
    fun open(id: Long, treeId: String, start: EditorStart, graph: TreeGraphDto): RelationshipDraft? {
        val people = graph.people.mapTo(HashSet()) { it.id }
        val origin = when (start) {
            is EditorStart.Connect -> start.first
            is EditorStart.Shortcut -> start.first
            is EditorStart.NewPersonAs -> start.first
            is EditorStart.AddChildTo -> start.child
            is EditorStart.EditPartnership, is EditorStart.EditChildLink -> null
        }?.takeIf { it in people }
        return opened(id, treeId, start, graph, people)?.copy(origin = origin)
    }

    private fun opened(id: Long, treeId: String, start: EditorStart, graph: TreeGraphDto, people: Set<String>): RelationshipDraft? {
        return when (start) {
            is EditorStart.Connect -> {
                if (start.first !in people) return null
                RelationshipDraft(id, treeId, start.first, second = start.second?.takeIf { it in people }, askDirection = true)
            }
            is EditorStart.Shortcut -> {
                if (start.first !in people) return null
                RelationshipDraft(id, treeId, start.first, kind = start.kind)
            }
            is EditorStart.NewPersonAs -> {
                if (start.first !in people || start.kind == RelationshipKind.SIBLING) return null
                RelationshipDraft(id, treeId, start.first, kind = start.kind, view = EditorView.NewPerson(PersonSlot.SECOND))
            }
            is EditorStart.AddChildTo -> {
                val union = graph.unions.firstOrNull { it.id == start.unionId } ?: return null
                val partners = union.partners()
                // A partner of the family can't be its child: the child is then still to choose.
                val child = start.child?.takeIf { it in people && it !in partners }
                RelationshipDraft(
                    id = id,
                    treeId = treeId,
                    first = union.partner1Id,
                    second = child,
                    kind = RelationshipKind.CHILD,
                    otherParent = union.partner2Id?.let { OtherParent.Person(it) } ?: OtherParent.Unspecified,
                    familyId = union.id,
                    startFamily = union.id,
                )
            }
            is EditorStart.EditPartnership -> {
                val union = graph.unions.firstOrNull { it.id == start.unionId } ?: return null
                val loaded = partnershipOf(union)
                RelationshipDraft(
                    id = id,
                    treeId = treeId,
                    first = union.partner1Id,
                    second = union.partner2Id,
                    kind = RelationshipKind.PARTNERS,
                    partnership = loaded,
                    editing = EditTarget.Partnership(union.id, union.version),
                    wasEnded = loaded.ended == true,
                    loadedPartnership = loaded,
                )
            }
            is EditorStart.EditChildLink -> {
                val union = graph.unions.firstOrNull { it.id == start.unionId } ?: return null
                val link = union.children.firstOrNull { it.childId == start.childId } ?: return null
                val relations = relationsOf(union, link)
                RelationshipDraft(
                    id = id,
                    treeId = treeId,
                    first = link.childId,
                    relations = relations,
                    editing = EditTarget.ChildLink(union.id, link.childId, link.version),
                    loadedRelations = relations,
                )
            }
        }
    }

    /** [draft] after [action]. A change of a value takes back an earlier confirmation and clears the last error. */
    fun reduce(draft: RelationshipDraft, action: EditorAction, graph: TreeGraphDto): RelationshipDraft {
        fun edited(next: RelationshipDraft) = normalize(
            next.copy(changed = true, confirmBiologicalParents = false, serverWarnsBiologicalParents = false, error = null),
            graph,
        )
        fun fields(change: (PartnershipFields) -> PartnershipFields) = edited(draft.copy(partnership = change(draft.partnership)))
        return when (action) {
            is EditorAction.ChooseKind -> {
                if (draft.editing != null || draft.kind == action.kind) return draft
                // The parent changes with the direction, so a chosen other parent and family no longer apply.
                edited(draft.copy(kind = action.kind, otherParent = null, familyId = null, shared = null, sharedParent = null))
            }
            EditorAction.Swap -> when (draft.kind) {
                RelationshipKind.PARENT, RelationshipKind.CHILD -> {
                    if (draft.editing != null) return draft
                    val flipped = if (draft.kind == RelationshipKind.PARENT) RelationshipKind.CHILD else RelationshipKind.PARENT
                    edited(draft.copy(kind = flipped, otherParent = null, familyId = null))
                }
                else -> draft
            }
            is EditorAction.SetOtherParent -> edited(draft.copy(otherParent = action.choice, familyId = null))
            is EditorAction.SetFamily -> edited(draft.copy(familyId = action.unionId))
            is EditorAction.SetRelation -> edited(draft.copy(relations = draft.relations + (action.parent to action.relation)))
            is EditorAction.SetShared -> edited(draft.copy(shared = action.shared, familyId = null))
            is EditorAction.SetSharedParent -> edited(draft.copy(sharedParent = action.personId, otherParent = null, familyId = null))
            is EditorAction.SetType -> fields { it.copy(type = action.type) }
            is EditorAction.SetStartDate -> fields { it.copy(startDate = action.value) }
            is EditorAction.SetEnded -> fields { it.copy(ended = action.ended) }
            is EditorAction.SetEndDate -> fields { it.copy(endDate = action.value) }
            is EditorAction.SetEndReason -> fields { it.copy(endReason = action.reason) }
            is EditorAction.OpenSearch -> draft.copy(view = EditorView.Search(action.slot, draft.lastQuery), error = null)
            is EditorAction.SetQuery -> when (val view = draft.view) {
                is EditorView.Search -> draft.copy(view = view.copy(query = action.query), lastQuery = action.query)
                else -> draft
            }
            is EditorAction.OpenNewPerson -> draft.copy(view = EditorView.NewPerson(action.slot, draft.newPerson), error = null)
            is EditorAction.SetNewPerson -> when (val view = draft.view) {
                is EditorView.NewPerson -> if (view.saving) draft else draft.copy(view = view.copy(fields = action.fields), newPerson = action.fields, error = null)
                else -> draft
            }
            is EditorAction.OpenPickOnTree -> draft.copy(view = EditorView.PickOnTree(action.slot), error = null)
            is EditorAction.ChoosePerson -> {
                if (action.personId in inDraft(draft)) return draft.copy(error = EditorError.PICKED_SAME_PERSON)
                val filled = when (action.slot) {
                    PersonSlot.SECOND -> if (draft.editing != null) draft else replaceSecond(draft, action.personId)
                    PersonSlot.OTHER_PARENT -> draft.copy(otherParent = OtherParent.Person(action.personId), familyId = null)
                }
                edited(filled.copy(view = EditorView.Form))
            }
        }
    }

    /** A stored partnership as the editor's fields. */
    private fun partnershipOf(union: UnionDto): PartnershipFields {
        val kind = UnionKinds.read(union.type, union.endReason)
        return PartnershipFields(
            type = kind?.type ?: UnionType.UNKNOWN,
            startDate = DateFieldValue.stored(union.startDate?.value),
            ended = union.endDate != null || kind?.endReason != null,
            endDate = DateFieldValue.stored(union.endDate?.value),
            endReason = kind?.endReason ?: UnionEndReason.UNKNOWN,
        )
    }

    /**
     * After "Load the latest and review": the draft edits the record at the version just read,
     * and the next Save is a new one (a new request ID). Creating keeps every choice. Editing
     * keeps only the values the user changed from what was loaded; every other value comes from
     * the latest record, so another writer's change is never written back over (FT-121, S21).
     * The ending (ended, end date, end reason) is kept or taken as one unit.
     */
    fun rebase(draft: RelationshipDraft, graph: TreeGraphDto): RelationshipDraft {
        val rebased = when (val target = draft.editing) {
            is EditTarget.Partnership -> graph.unions.firstOrNull { it.id == target.unionId }?.let { union ->
                val latest = partnershipOf(union)
                val loaded = draft.loadedPartnership ?: latest
                val typed = draft.partnership
                fun <T> keep(field: (PartnershipFields) -> T): T = if (field(typed) != field(loaded)) field(typed) else field(latest)
                fun dateChanged(field: (PartnershipFields) -> DateFieldValue): Boolean =
                    field(typed).let { it.invalid || it.iso != field(loaded).iso }
                // PR #67 review: the ending (ended, end date, end reason) is one answer. Taken field by
                // field, a latest "not ended" could hide an end date the user changed, and the save would drop it.
                val endingChanged = typed.ended != loaded.ended || typed.endReason != loaded.endReason || dateChanged { it.endDate }
                val ending = if (endingChanged) typed else latest
                draft.copy(
                    editing = target.copy(version = union.version),
                    partnership = PartnershipFields(
                        type = keep { it.type },
                        startDate = if (dateChanged { it.startDate }) typed.startDate else latest.startDate,
                        ended = ending.ended,
                        endDate = ending.endDate,
                        endReason = ending.endReason,
                    ),
                    wasEnded = latest.ended == true,
                    loadedPartnership = latest,
                )
            }
            is EditTarget.ChildLink -> graph.unions.firstOrNull { it.id == target.unionId }
                ?.children?.firstOrNull { it.childId == target.childId }
                ?.let { link ->
                    val union = graph.unions.first { it.id == target.unionId }
                    val latest = relationsOf(union, link)
                    val loaded = draft.loadedRelations ?: latest
                    // Per parent: an answer the user changed is kept, every other comes from the latest record.
                    fun changed(parent: String) = (parent in draft.relations) && draft.relations[parent] != loaded[parent]
                    draft.copy(
                        editing = target.copy(version = link.version),
                        relations = latest.keys.associateWith { parent -> if (changed(parent)) draft.relations[parent] else latest[parent] },
                        loadedRelations = latest,
                    )
                }
            null -> null
        } ?: draft
        return normalize(rebased.copy(sent = null, error = null, serverWarnsBiologicalParents = false), graph)
    }

    /**
     * PR #41 review: a new second person keeps only the choices that still describe this
     * relationship. When the second person is the parent (*Add parent*), the other parent
     * and the family were chosen for the previous parent, so they are asked again; in
     * Connect to… the direction was answered about someone else, so it is asked again too.
     * The relationship to the family and the partnership fields stay.
     */
    private fun replaceSecond(draft: RelationshipDraft, personId: String): RelationshipDraft {
        if (draft.second == null || draft.second == personId) return draft.copy(second = personId)
        return when {
            draft.askDirection -> draft.copy(second = personId, kind = null, otherParent = null, familyId = null)
            draft.kind == RelationshipKind.PARENT -> draft.copy(second = personId, otherParent = null, familyId = null)
            else -> draft.copy(second = personId)
        }
    }

    /** Drops choices the tree no longer offers (a family that doesn't match, a shared parent who isn't one). */
    private fun normalize(draft: RelationshipDraft, graph: TreeGraphDto): RelationshipDraft {
        val check = check(draft, graph)
        var next = draft
        if (next.familyId != null && check.familyOptions.none { it.id == next.familyId }) next = next.copy(familyId = null)
        if (next.sharedParent != null && next.sharedParent !in check.siblingParents) next = next.copy(sharedParent = null)
        return next
    }

    /** The people the draft names (choosers leave them out, §3.5). */
    fun inDraft(draft: RelationshipDraft): Set<String> = buildSet {
        add(draft.first)
        draft.second?.let(::add)
        (draft.otherParent as? OtherParent.Person)?.id?.let(::add)
        draft.sharedParent?.let(::add)
    }

    fun relationshipGraph(graph: TreeGraphDto): RelationshipGraph = RelationshipGraph(
        graph.unions.map { union ->
            Family(
                id = union.id,
                partners = listOfNotNull(union.partner1Id, union.partner2Id),
                children = union.children.associate { link -> link.childId to ParentRelations.linkOf(link) },
            )
        },
    )

    /** A stored link's relationship to each partner of [union] (null: "Not specified"), as the editor's answers. */
    private fun relationsOf(union: UnionDto, link: UnionChildDto): Map<String, ChildRelation?> {
        val stored = ParentRelations.linkOf(link)
        return union.partners().associateWith { stored.relationTo(it) }
    }

    /**
     * FT-142: the answers for [parents]: the parents to ask (those the viewer can see), whether
     * any of them is still unanswered, and the link Save would record (answers that name a
     * relationship, in partner order; for a hidden parent what the draft loaded).
     */
    private class Answers(val asked: List<String>, val missing: Boolean, val link: ChildLink)

    private fun answers(draft: RelationshipDraft, parents: List<String>, graph: TreeGraphDto): Answers {
        val visible = graph.people.filter { !it.redacted }.mapTo(HashSet()) { it.id }
        val asked = parents.filter { it in visible }
        val recorded = parents.mapNotNull { parent ->
            val relation = if (parent in visible) draft.relations[parent] else draft.loadedRelations?.get(parent)
            relation?.let { parent to it }
        }.toMap()
        return Answers(asked, asked.any { it !in draft.relations }, ChildLink(recorded))
    }

    /** Everything the editor shows and would send for [draft] on [graph]. */
    fun check(draft: RelationshipDraft, graph: TreeGraphDto): RelationshipCheck {
        val rg = relationshipGraph(graph)
        return when (val editing = draft.editing) {
            is EditTarget.Partnership -> checkPartnershipEdit(draft, editing, graph)
            is EditTarget.ChildLink -> checkRelationChange(draft, editing, graph, rg)
            null -> when (draft.kind) {
                null -> RelationshipCheck(missing = setOfNotNull(Missing.DIRECTION, Missing.SECOND.takeIf { draft.second == null }))
                RelationshipKind.PARTNERS -> checkNewPartnership(draft, graph)
                RelationshipKind.PARENT, RelationshipKind.CHILD -> checkParenthood(draft, graph, rg)
                RelationshipKind.SIBLING -> checkSibling(draft, graph, rg)
            }
        }
    }

    /**
     * FT-115: what the draft would add, for the dashed preview on the tree (§3.6), once both
     * people are known and nothing blocks it. Edits of existing records draw nothing (the
     * record is already on the tree); neither does a draft that is refused.
     */
    fun draftShape(draft: RelationshipDraft, check: RelationshipCheck): DraftShape? {
        if (draft.editing != null || check.problem != null) return null
        val second = draft.second ?: return null
        return when (draft.kind) {
            null, RelationshipKind.PARTNERS -> DraftShape.Between(draft.first, second)
            RelationshipKind.PARENT, RelationshipKind.CHILD, RelationshipKind.SIBLING -> {
                val child = check.child ?: return null
                val parent = check.parent ?: return DraftShape.Between(draft.first, second)
                val chosen = when (val plan = check.plan) {
                    is SavePlan.LinkChild -> plan.unionId
                    else -> check.familyOptions.singleOrNull()?.id ?: draft.familyId?.takeIf { id -> check.familyOptions.any { it.id == id } }
                }
                val family = chosen?.let { id -> check.familyOptions.firstOrNull { it.id == id } }
                val parents = family?.partners() ?: listOfNotNull(parent, (draft.otherParent as? OtherParent.Person)?.id)
                DraftShape.ChildOf(child, parents, family?.id)
            }
        }
    }

    /** [start] and [end] are the stored ISO forms (FT-140), what the plan sends. */
    private class Dates(val start: String?, val end: String?, val endReason: UnionEndReason?, val outOfOrder: Boolean, val unreadable: Boolean) {
        val problem: EditorProblem?
            get() = when {
                unreadable -> EditorProblem.INVALID_DATE
                outOfOrder -> EditorProblem.DATE_ORDER
                else -> null
            }
    }

    /**
     * §3.2: *Ended* with nothing filled saves the reason Unknown; *Not ended* clears both.
     * FT-131: the date input reads what is typed in the person's format into the stored ISO
     * form ([DateFieldValue]); a date it couldn't read blocks Save. An end date only counts
     * when the relationship ended.
     */
    private fun dates(fields: PartnershipFields): Dates {
        val ended = fields.ended == true
        val reason = if (ended) fields.endReason else null
        val start = fields.startDate.iso.takeIf { !fields.startDate.invalid }
        val end = if (ended) fields.endDate.iso.takeIf { !fields.endDate.invalid } else null
        val unreadable = fields.startDate.invalid || (ended && fields.endDate.invalid)
        val parsedStart: GedcomDate? = start?.let(IsoDates::toGedcomDate)
        val parsedEnd: GedcomDate? = end?.let(IsoDates::toGedcomDate)
        return Dates(start, end, reason, Validation.validateDateOrder(parsedStart, parsedEnd).isNotEmpty(), unreadable)
    }

    private fun checkNewPartnership(draft: RelationshipDraft, graph: TreeGraphDto): RelationshipCheck {
        val second = draft.second
        val fields = draft.partnership
        val missing = setOfNotNull(
            Missing.SECOND.takeIf { second == null },
            Missing.TYPE.takeIf { fields.type == null },
            Missing.ENDED.takeIf { fields.ended == null },
        )
        val existing = second?.let { FamilyTreeController.unionsForParents(graph, draft.first, it) }.orEmpty()
        val dates = dates(fields)
        val problem = when {
            second == draft.first -> EditorProblem.SAME_PERSON
            else -> dates.problem
        }
        val type = fields.type
        val plan = if (missing.isEmpty() && problem == null && second != null && type != null) {
            SavePlan.Partnership(draft.first, second, type, dates.start, dates.end, dates.endReason)
        } else {
            null
        }
        return RelationshipCheck(
            missing = missing,
            problem = problem,
            plan = plan,
            summary = if (second != null && type != null) EditorSummary.NewPartnership(draft.first, second, type) else null,
            existingPartnerships = existing,
        )
    }

    private fun checkPartnershipEdit(draft: RelationshipDraft, editing: EditTarget.Partnership, graph: TreeGraphDto): RelationshipCheck {
        val union = graph.unions.firstOrNull { it.id == editing.unionId }
            ?: return RelationshipCheck(problem = EditorProblem.RECORD_GONE)
        val fields = draft.partnership
        val dates = dates(fields)
        val type = fields.type ?: UnionType.UNKNOWN
        val partners = listOfNotNull(union.partner1Id, union.partner2Id)
        val missing = setOfNotNull(Missing.ENDED.takeIf { fields.ended == null })
        val problem = dates.problem
        return RelationshipCheck(
            missing = missing,
            problem = problem,
            plan = if (missing.isEmpty() && problem == null) {
                SavePlan.UpdatePartnership(union.id, editing.version, union.partner1Id, union.partner2Id, type, dates.start, dates.end, dates.endReason)
            } else {
                null
            },
            summary = EditorSummary.PartnershipChanges(partners),
            clearsEnd = draft.wasEnded && fields.ended == false,
        )
    }

    private fun checkRelationChange(
        draft: RelationshipDraft,
        editing: EditTarget.ChildLink,
        graph: TreeGraphDto,
        rg: RelationshipGraph,
    ): RelationshipCheck {
        val union = graph.unions.firstOrNull { it.id == editing.unionId }
        val family = rg.family(editing.unionId)
        if (union == null || family == null || editing.childId !in family.children) return RelationshipCheck(problem = EditorProblem.RECORD_GONE)
        val answers = answers(draft, family.partners, graph)
        if (answers.missing) return RelationshipCheck(missing = setOf(Missing.RELATION), child = editing.childId, askedParents = answers.asked)
        val link = answers.link
        val after = rg.with(family.withChild(editing.childId, link))
        val warns = RelationshipRules.tooManyBiologicalParents(rg, after, editing.childId)
        return RelationshipCheck(
            warnsBiologicalParents = warns,
            plan = SavePlan.UpdateChildRelation(union.id, editing.childId, editing.version, link.parents, draft.confirmBiologicalParents),
            summary = EditorSummary.RelationChange(editing.childId, link.parents, family.partners),
            child = editing.childId,
            askedParents = answers.asked,
        )
    }

    private fun checkParenthood(draft: RelationshipDraft, graph: TreeGraphDto, rg: RelationshipGraph): RelationshipCheck {
        val parent = if (draft.kind == RelationshipKind.CHILD) draft.first else draft.second
        val child = if (draft.kind == RelationshipKind.CHILD) draft.second else draft.first
        return checkChildLink(draft, graph, rg, parent, child, Missing.OTHER_PARENT)
    }

    /**
     * The shared part of parenthood and *Add sibling* (one shared parent): [parent] and the
     * draft's other parent name a family of exactly those people, reused (asked when
     * several) or recorded new.
     */
    private fun checkChildLink(
        draft: RelationshipDraft,
        graph: TreeGraphDto,
        rg: RelationshipGraph,
        parent: String?,
        child: String?,
        otherMissing: Missing,
        siblingParents: List<String> = emptyList(),
        extraMissing: Set<Missing> = emptySet(),
        ownFamilyOf: String? = null,
    ): RelationshipCheck {
        val other = (draft.otherParent as? OtherParent.Person)?.id
        val missing = buildSet {
            addAll(extraMissing)
            if (draft.second == null) add(Missing.SECOND)
            if (parent != null && draft.otherParent == null) add(otherMissing)
        }
        val parents = listOfNotNull(parent, other).distinct()
        val options = if (parent != null && draft.otherParent != null && other != parent) {
            FamilyChoices.familiesOf(rg, parents).mapNotNull { family -> graph.unions.firstOrNull { it.id == family.id } }
        } else {
            emptyList()
        }
        val chosen = when {
            options.size == 1 -> options.single().id
            else -> draft.familyId?.takeIf { id -> options.any { it.id == id } }
        }
        val needsFamily = options.size > 1 && chosen == null
        // The relationship is asked of each parent known so far (the chosen family's partners are the same people).
        val answers = answers(draft, chosen?.let { id -> rg.family(id)?.partners } ?: parents, graph)
        val allMissing = missing + setOfNotNull(Missing.FAMILY.takeIf { needsFamily }, Missing.RELATION.takeIf { answers.missing || parent == null })
        val ownFamily = ownFamilyOf != null && parent != null && draft.otherParent != null &&
            FamilyChoices.isOwnFamily(rg, ownFamilyOf, parent, other)
        val base = RelationshipCheck(
            missing = allMissing,
            parent = parent,
            child = child,
            familyOptions = options,
            newFamily = parent != null && draft.otherParent != null && options.isEmpty() && other != parent,
            ownFamily = ownFamily,
            siblingParents = siblingParents,
            askedParents = answers.asked,
        )
        if (parent == null || child == null) return base
        // Problems are reported as soon as the people involved are known, before every choice is made.
        val problem: EditorProblem? = when {
            parent == child || other == child -> EditorProblem.SAME_PERSON
            other != null && other == parent -> EditorProblem.PARENT_TWICE
            else -> when (RelationshipRules.childLinkProblem(rg, chosen, parents, child)) {
                RelationshipProblem.SAME_PERSON -> EditorProblem.SAME_PERSON
                RelationshipProblem.CYCLE -> EditorProblem.CYCLE
                RelationshipProblem.DUPLICATE_CHILD_LINK -> EditorProblem.DUPLICATE_LINK
                null -> null
            }
        }
        val link = answers.link
        val familyKnown = draft.otherParent != null && !needsFamily
        val warns = problem == null && familyKnown && link.biologicalParents.isNotEmpty() && run {
            val family = chosen?.let(rg::family) ?: Family(NEW_FAMILY, parents, emptyMap())
            RelationshipRules.tooManyBiologicalParents(rg, rg.with(family.withChild(child, link)), child)
        }
        val plan = if (allMissing.isEmpty() && problem == null) {
            if (chosen != null) {
                SavePlan.LinkChild(chosen, child, link.parents, draft.confirmBiologicalParents)
            } else {
                SavePlan.NewFamilyWithChild(parent, other, child, link.parents, draft.confirmBiologicalParents)
            }
        } else {
            null
        }
        return base.copy(
            problem = problem,
            warnsBiologicalParents = warns,
            plan = plan,
            summary = if (!answers.missing && familyKnown) {
                EditorSummary.Child(child, link.parents, chosen?.let { id -> rg.family(id)?.partners } ?: parents, newFamily = chosen == null)
            } else {
                null
            },
            duplicateFamily = chosen.takeIf { problem == EditorProblem.DUPLICATE_LINK },
        )
    }

    /** §3.4: *Add sibling* records the second person as a child of a family of the first person's parents. */
    private fun checkSibling(draft: RelationshipDraft, graph: TreeGraphDto, rg: RelationshipGraph): RelationshipCheck {
        val sibling = draft.first
        val child = draft.second
        val siblingParents = FamilyChoices.parentsOf(rg, sibling)
        if (siblingParents.isEmpty()) return RelationshipCheck(problem = EditorProblem.NO_PARENTS)
        return when (draft.shared) {
            null -> RelationshipCheck(
                missing = setOfNotNull(Missing.SHARED, Missing.SECOND.takeIf { child == null }, Missing.RELATION),
                siblingParents = siblingParents,
            )
            SharedParents.BOTH -> {
                val families = FamilyChoices.familiesOfChild(rg, sibling)
                val options = families.mapNotNull { family -> graph.unions.firstOrNull { it.id == family.id } }
                val chosen = options.singleOrNull()?.id ?: draft.familyId?.takeIf { id -> options.any { it.id == id } }
                val family = chosen?.let(rg::family)
                val answers = answers(draft, family?.partners.orEmpty(), graph)
                val missing = setOfNotNull(
                    Missing.SECOND.takeIf { child == null },
                    Missing.FAMILY.takeIf { chosen == null },
                    Missing.RELATION.takeIf { family == null || answers.missing },
                )
                val base = RelationshipCheck(
                    missing = missing,
                    child = child,
                    familyOptions = options,
                    siblingParents = siblingParents,
                    askedParents = answers.asked,
                )
                if (child == null || family == null) return base
                val problem = when {
                    child == sibling -> EditorProblem.SAME_PERSON
                    else -> when (RelationshipRules.childLinkProblem(rg, family.id, family.partners, child)) {
                        RelationshipProblem.SAME_PERSON -> EditorProblem.SAME_PERSON
                        RelationshipProblem.CYCLE -> EditorProblem.CYCLE
                        RelationshipProblem.DUPLICATE_CHILD_LINK -> EditorProblem.DUPLICATE_LINK
                        null -> null
                    }
                }
                val link = answers.link
                val warns = problem == null && link.biologicalParents.isNotEmpty() &&
                    RelationshipRules.tooManyBiologicalParents(rg, rg.with(family.withChild(child, link)), child)
                base.copy(
                    problem = problem,
                    warnsBiologicalParents = warns,
                    plan = if (missing.isEmpty() && problem == null) {
                        SavePlan.LinkChild(family.id, child, link.parents, draft.confirmBiologicalParents)
                    } else {
                        null
                    },
                    summary = if (answers.missing) null else EditorSummary.Child(child, link.parents, family.partners, newFamily = false),
                    parent = family.partners.firstOrNull(),
                    duplicateFamily = family.id.takeIf { problem == EditorProblem.DUPLICATE_LINK },
                )
            }
            SharedParents.ONE -> {
                // With one recorded parent there is nothing to choose.
                val shared = draft.sharedParent ?: siblingParents.singleOrNull()
                val check = checkChildLink(
                    draft = draft,
                    graph = graph,
                    rg = rg,
                    parent = shared,
                    child = child,
                    otherMissing = Missing.OTHER_PARENT,
                    siblingParents = siblingParents,
                    extraMissing = setOfNotNull(Missing.SHARED_PARENT.takeIf { shared == null }),
                    ownFamilyOf = sibling,
                )
                if (child != null && child == sibling) check.copy(problem = EditorProblem.SAME_PERSON, plan = null) else check
            }
        }
    }

    /**
     * People a chooser may offer for [slot]: visible people (a private placeholder has no
     * name to recognize) not already in the draft, matching [query] by name, in name order.
     */
    fun searchResults(draft: RelationshipDraft, graph: TreeGraphDto, query: String): List<PersonDto> {
        val excluded = inDraft(draft)
        val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        return graph.people
            .filter { !it.redacted && it.id !in excluded }
            .filter { person ->
                val name = PersonNameFormatter.fullName(person.givenNames, person.surnamePaternal, person.surnameMaternal).lowercase()
                words.all { it in name }
            }
            .take(MAX_RESULTS)
    }

    /**
     * §3.3: the parent's existing partners, listed first for the other parent (each with
     * their partnerships), leaving out people already in the draft.
     */
    fun partnerChoices(draft: RelationshipDraft, graph: TreeGraphDto, parent: String?): List<String> {
        if (parent == null) return emptyList()
        val excluded = inDraft(draft) - setOfNotNull((draft.otherParent as? OtherParent.Person)?.id)
        val visible = graph.people.filter { !it.redacted }.mapTo(HashSet()) { it.id }
        return FamilyChoices.partnersOf(relationshipGraph(graph), parent).filter { it in visible && it !in excluded }
    }

    /**
     * The existing duplicate check while typing a new person (`:core` [DuplicatePersonScorer],
     * the server's rule), against the people the user can see only.
     */
    fun duplicateSuggestions(draft: RelationshipDraft, graph: TreeGraphDto, fields: NewPersonFields): List<DuplicateSuggestion> {
        if (fields.givenNames.isBlank()) return emptyList()
        val excluded = inDraft(draft)
        return graph.people
            .filter { !it.redacted && it.id !in excluded }
            .map { existing ->
                DuplicateSuggestion(
                    existing.id,
                    DuplicatePersonScorer.score(
                        candidateGivenNames = fields.givenNames.trim(),
                        candidateSurnamePaternal = fields.surnamePaternal.trim().ifEmpty { null },
                        candidateSurnameMaternal = fields.surnameMaternal.trim().ifEmpty { null },
                        candidateBirthDate = null,
                        candidateParentIds = emptySet(),
                        existing = existing.toDomain(),
                        existingBirthDate = null,
                        existingParentIds = emptySet(),
                    ),
                )
            }
            .filter { it.score >= DuplicatePersonScorer.WARNING_THRESHOLD }
            .sortedByDescending { it.score }
            .take(MAX_SUGGESTIONS)
    }

    private const val NEW_FAMILY = "new-family"
}
