package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.ActivityEntryDto
import com.moxietech.family_tree.api.ChangeProposalDto
import com.moxietech.family_tree.api.TreeCapabilitiesDto
import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.SourceDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.domain.CitationTarget
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.merge.MergeField
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.tree.CanvasTarget

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>

    /**
     * [savedAt] (FT-022): set when the value came from the mobile offline cache instead of the
     * server, to when it was saved (epoch milliseconds).
     */
    data class Ready<T>(val value: T, val savedAt: Long? = null) : Loadable<T>

    data class Failed(val failure: ApiFailure) : Loadable<Nothing>
}

val <T> Loadable<T>.valueOrNull: T?
    get() = (this as? Loadable.Ready<T>)?.value

/**
 * One tree's canvas: the bundle, the chosen view and root, and the selected person.
 * [instance] identifies this opening of the screen, so a late response for an
 * earlier visit to the same tree is not applied.
 */
data class TreeScreen(
    val treeId: String,
    val instance: Long = 0,
    val tree: Loadable<TreeDto> = Loadable.Loading,
    val graph: Loadable<TreeGraphDto> = Loadable.Loading,
    val view: TreeViewKind = TreeViewKind.FULL,
    val rootPersonId: String? = null,
    /** People in the ancestor, descendant or side branch of the root; null for the full view, *Bloodline* (worked out from [graph]) or no root. */
    val branch: Loadable<Set<String>>? = null,
    val branchKey: BranchKey? = null,
    val selectedPersonId: String? = null,
    /** The result of the owner's last action on this tree; dropped with the screen. */
    val notice: Notice? = null,
    /** The owner's merge in progress (FT-007); dropped with the screen, the session or on success. */
    val merge: MergeState? = null,
    /**
     * FT-014: what the server says this account may do here (`…/capabilities`). Until it
     * arrives, or if it fails, only the owner's controls show ([Viewer.canWrite]).
     */
    val capabilities: Loadable<TreeCapabilitiesDto> = Loadable.Loading,
    /** FT-014: the change-proposal panel, while open; dropped with the screen or the session. */
    val proposals: ProposalsState? = null,
    /** FT-016: the activity pane (owner and whole-tree admins), while open; dropped with the screen or the session. */
    val activity: ActivityState? = null,
    /**
     * FT-115: the highlighted family or child's line ([CanvasTarget.Family] or
     * [CanvasTarget.ChildLink]). FT-120: its family details show in the side panel's place (a
     * sheet on a phone). After a saved relationship it is the new family. Kept beside
     * [selectedPersonId].
     */
    val selectedFamily: CanvasTarget? = null,
    /** FT-115: a drop on empty canvas from this person: *New person as [name]'s partner / child / parent*. */
    val dropMenu: String? = null,
    /**
     * FT-129: the side panel (the selected person, the family details or the relationship
     * editor) is hidden on a wider layout, so the tree takes its width. Hiding never saves or
     * discards: the draft stays in [AppState.editor] and *Resume editing* shows it again.
     * Phones have no side panel and ignore it.
     */
    val sidebarCollapsed: Boolean = false,
    /** FT-151: where the canvas still has to move, until it did ([FamilyTreeController.canvasMoved]). */
    val move: CanvasMove? = null,
    /**
     * FT-149: the latest load of the tree and capabilities, of the bundle and of the branch. The
     * same screen can load again (*Try again*, opened again, after a save) while earlier requests
     * are on their way; only the latest one's answer is taken.
     */
    val treeLoad: Long = 0,
    val graphLoad: Long = 0,
    val branchLoad: Long = 0,
    /** FT-153: what is typed in *Find person* while it is open, or null. */
    val finder: String? = null,
    /** FT-153: the person found who isn't in the view on screen; *Show in whole tree* is offered. */
    val outsideView: String? = null,
    /**
     * FT-162: the family calendar while it is shown in the canvas's place (also while a person
     * opened from it is on screen). The view, root and selection stay as they were under it.
     */
    val calendar: CalendarState? = null,
) {
    /**
     * FT-162: opens the calendar (kept as it is if already open) or closes it. A canvas already
     * on its way to a person stays where it is, so that coming back moves nothing; a move whose
     * view was never drawn still waits for it.
     */
    internal fun withCalendar(shown: Boolean): TreeScreen = when {
        !shown -> copy(calendar = null)
        calendar != null -> this
        else -> {
            val drawn = graph is Loadable.Ready && (branch == null || branch is Loadable.Ready)
            copy(calendar = CalendarState(), move = move.takeUnless { drawn }, outsideView = null)
        }
    }

    /** What no longer applies once the screen changed from [before]. */
    internal fun settledFrom(before: TreeScreen): TreeScreen = withoutStaleMove(before).withoutStaleFind(before)

    /**
     * FT-153: choosing someone or something else, another view or root, or another flow closes
     * *Find person*; the message that someone isn't in the view also ends when its people may have changed.
     */
    private fun withoutStaleFind(before: TreeScreen): TreeScreen {
        if (finder == null && outsideView == null) return this
        val moved = view != before.view || rootPersonId != before.rootPersonId || selectedPersonId != before.selectedPersonId
        val otherFlow = selectedFamily != before.selectedFamily || dropMenu != null || merge != null || proposals != null || activity != null
        val reloaded = graph != before.graph || branch != before.branch
        return copy(
            finder = finder.takeUnless { before.finder != null && (moved || otherFlow) },
            outsideView = outsideView.takeUnless { it == before.outsideView && (moved || reloaded) },
        )
    }

    /**
     * FT-151: a move still waiting (its view may never have been drawn) ends with what it was asked
     * for: bringing someone into view with their selection, the view and its root; a centering
     * once its person is no longer the root. The same view tried again still carries it out.
     */
    internal fun withoutStaleMove(before: TreeScreen): TreeScreen {
        val waiting = move?.takeIf { it.id == before.move?.id } ?: return this
        val stale = when (waiting.kind) {
            CanvasMove.Kind.CENTER -> rootPersonId != before.rootPersonId && waiting.personId != rootPersonId
            CanvasMove.Kind.FIND -> selectedPersonId != before.selectedPersonId || view != before.view || rootPersonId != before.rootPersonId
            CanvasMove.Kind.REVEAL -> selectedPersonId != waiting.personId || view != before.view || rootPersonId != before.rootPersonId
        }
        return if (stale) copy(move = null) else this
    }
}

/**
 * FT-151: the canvas is asked to show [personId]'s card. [id] tells one request from the next, so
 * asking for the same person again moves the canvas again. It waits while the view's layout
 * loads; a person that layout doesn't draw moves nothing.
 */
data class CanvasMove(val id: Long, val personId: String, val kind: Kind) {
    enum class Kind {
        /** To the middle of the visible canvas. */
        CENTER,

        /** The same, but only if the card is out of sight. */
        REVEAL,

        /** FT-153: [CENTER] for someone found by name, who may not be in the view and isn't its root. */
        FIND,
    }
}

/** How a [CanvasMove] ended. */
enum class MoveEnd { ARRIVED, STOPPED, NOT_DRAWN }

/**
 * FT-014: the change-proposal panel. [id] identifies this opening and [load] the latest
 * read of [list], so a late answer for an earlier opening or read is dropped. [selected]
 * holds, per pending proposal the caller may review field by field, the field names to
 * approve (all of them at first). [busyId] is the proposal being decided; [outcome] the
 * last decision made here; [error] the last failure, localized by the panel.
 */
data class ProposalsState(
    val id: Long,
    val list: Loadable<List<ChangeProposalDto>> = Loadable.Loading,
    val load: Long = 0,
    val selected: Map<String, Set<String>> = emptyMap(),
    val busyId: String? = null,
    val outcome: ProposalOutcome? = null,
    val error: ProposalError? = null,
)

/**
 * FT-016: the activity pane. [id] identifies this opening and [load] the latest read of the
 * first page, so a late answer for an earlier opening or read is dropped. [entries] holds
 * every page loaded so far, newest first; [nextBefore] is the cursor for older entries
 * (null at the end) and [loadingMore] marks a page in flight. [refreshing] marks a read of
 * the first page in flight: older pages wait for it, as the list and cursor on screen are
 * about to be replaced. [busyId] is the entry being reverted; [reverted] says the last
 * revert here succeeded; [error] is the last failure.
 */
data class ActivityState(
    val id: Long,
    val entries: Loadable<List<ActivityEntryDto>> = Loadable.Loading,
    val nextBefore: String? = null,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val load: Long = 0,
    val busyId: String? = null,
    val reverted: Boolean = false,
    val error: ActivityError? = null,
)

enum class ActivityError {
    /** A `409`: the change can't be reverted now (a later change, a missing record, references); the list was reloaded. */
    CHANGED,
    FORBIDDEN,
    NOT_FOUND,
    INVALID,
    UNAVAILABLE,
    SERVER,
}

enum class ProposalOutcome { APPLIED, REJECTED, WITHDRAWN }

enum class ProposalError {
    /** A `409`: the proposal was decided meanwhile or its record changed; the list was reloaded. */
    CHANGED,

    /** No field selected for a per-field approval (checked before sending). */
    NO_FIELDS,
    FORBIDDEN,
    NOT_FOUND,
    INVALID,
    UNAVAILABLE,
    SERVER,
}

/**
 * The owner merging two records of one person (FT-007). [id] identifies this
 * opening of the merge, so a late response for an earlier one is dropped.
 *
 * The owner picks [firstId] and [secondId]; both are then fetched fresh
 * ([records]) so the versions sent are the ones reviewed. [survivorId] is the record
 * kept. [choices] holds, for each differing field, the ID of the person whose value
 * is kept; fields that are the same in both need none. [retiredConfirmed] is the
 * owner's explicit confirmation of which record is removed, and is cleared whenever
 * the survivor changes.
 */
data class MergeState(
    val id: Long,
    val firstId: String? = null,
    val secondId: String? = null,
    val records: Loadable<MergeRecords>? = null,
    /**
     * Identifies the latest read of [records]. Only that read may fill them, so a
     * delayed answer from an earlier comparison of the same pair (A/B, A/C, back to
     * A/B) can't replace the newer one.
     */
    val recordsLoad: Long = 0,
    val survivorId: String? = null,
    val choices: Map<MergeField, String> = emptyMap(),
    val retiredConfirmed: Boolean = false,
    val submitting: Boolean = false,
    val error: MergeError? = null,
)

/** The two records as just read from the server, in the order the owner picked them. */
data class MergeRecords(val first: PersonDto, val second: PersonDto) {
    fun byId(id: String?): PersonDto? = listOf(first, second).firstOrNull { it.id == id }

    fun other(id: String?): PersonDto? = when (id) {
        first.id -> second
        second.id -> first
        else -> null
    }
}

enum class MergeError {
    SAME_PERSON,
    SURVIVOR_REQUIRED,
    CHOICES_REQUIRED,
    CONFIRMATION_REQUIRED,

    /** The tree's relationships stop these two from becoming one (see `PersonMerge.relationshipConflicts`). */
    RELATIONSHIPS,

    /** A `409`: a record changed or can't be merged as shown; both were reloaded to review again. */
    CHANGED,
    FORBIDDEN,
    NOT_FOUND,
    INVALID,
    UNAVAILABLE,
    SERVER,
}

data class BranchKey(val view: TreeViewKind, val rootPersonId: String)

/**
 * One opening of a person's page (FT-006). [tree] and [person] decide whether
 * the page can render at all; [graph] (the FT-004 bundle, for family links)
 * and [events] (the person's timeline) load afterwards and fail on their own,
 * so a failed section shows its own retry without hiding the rest. The Sources
 * section ([sources], [citations]) does the same.
 */
data class PersonScreen(
    val treeId: String,
    val personId: String,
    val instance: Long = 0,
    val tree: Loadable<TreeDto> = Loadable.Loading,
    val person: Loadable<PersonDto> = Loadable.Loading,
    val graph: Loadable<TreeGraphDto> = Loadable.Loading,
    val events: Loadable<List<EventDto>> = Loadable.Loading,
    /** The owner's profile-photo change in progress or failed (FT-008); dropped with the page. */
    val photo: PhotoUpload? = null,
    /**
     * FT-114: what this account may do in the tree (`…/capabilities`), for the relationship
     * shortcuts. Until it arrives, or if it fails, only the owner's controls show.
     */
    val capabilities: Loadable<TreeCapabilitiesDto> = Loadable.Loading,
    /** FT-114: the result of a relationship saved from this page; dropped with the page. */
    val notice: Notice? = null,
    /**
     * The tree's sources, which label the citations below. Null until requested: only
     * once the account is known and the person is visible to the caller.
     */
    val sources: Loadable<List<SourceDto>>? = null,
    /**
     * Citations on the facts of this page (FT-002 routes): the person, each timeline
     * event once [events] loaded, and each of the person's unions once [graph] loaded.
     * Each target loads and fails on its own; only requested targets have an entry.
     */
    val citations: Map<CitationTarget, Loadable<List<CitationDto>>> = emptyMap(),
    /**
     * Citation scans the user opened on this page, oldest first (media IDs). Only these
     * are fetched, and at most `FamilyTreeController.MAX_OPEN_SCANS` at once, so the
     * images on screen stay within the photo cache.
     */
    val openScans: List<String> = emptyList(),
    /**
     * FT-120: the family whose details are open over this page ([CanvasTarget.Family], or a
     * [CanvasTarget.ChildLink] marking one child), from the family card's list; dropped with the page.
     */
    val selectedFamily: CanvasTarget? = null,
)

/**
 * FT-008: one profile-photo change on a person page. [busy] while requests run;
 * [error] after a failure. [pending] keeps what a retry needs so it resumes where it
 * stopped: the chosen file, and the upload's media ID once it was sent to the store
 * (a retry then finalizes and attaches it instead of uploading again). [removing] is
 * a "remove photo" request rather than an upload.
 */
data class PhotoUpload(
    val busy: Boolean = false,
    val error: PhotoError? = null,
    val pending: PendingPhoto? = null,
    val removing: Boolean = false,
)

class PendingPhoto(val contentType: String, val bytes: ByteArray, val mediaId: String? = null) {
    fun withMedia(id: String?) = PendingPhoto(contentType, bytes, id)
}

enum class PhotoError {
    /** Not a JPEG or PNG (checked before anything is sent). */
    UNSUPPORTED_TYPE,

    /** FT-020: the device couldn't read the chosen file (its provider failed); nothing was sent. */
    UNREADABLE,

    /** Over `MediaRules.MAX_UPLOAD_BYTES` (checked before anything is sent). */
    TOO_LARGE,

    /** The server didn't accept the file as a valid image; choose another. */
    INVALID_IMAGE,

    /** The person changed meanwhile; the page was reloaded and a retry uses the new version. */
    CHANGED,

    /** Sending the file to photo storage failed (network, CORS, expired link); retry uploads again. */
    UPLOAD_FAILED,
    FORBIDDEN,
    NOT_FOUND,
    UNAVAILABLE,
    SERVER,
}

/** An image cached for display, per tree and media ID (FT-008). */
data class PhotoKey(val treeId: String, val mediaId: String)

enum class FormError {
    NAME_REQUIRED,

    /** FT-132: a birth or death date that can't be read (the field says why). */
    DATE_INVALID,

    /** FT-132: the birth is certainly after the death. */
    LIFE_DATES_OUT_OF_ORDER,
    FORBIDDEN,
    NOT_FOUND,
    INVALID,
    UNAVAILABLE,
    SERVER,
}

/** What Settings says of an account action (FT-160, FT-161). */
enum class AccountMessage {
    PASSWORD_CHANGED,

    /** FT-161: back from a profile edit; the account is being read again. */
    PROFILE_CHECKING,

    /** The name and email shown are the latest. */
    PROFILE_CONFIRMED,

    /** They may not be: they couldn't be read again. Kept until they are, also while Settings is closed. */
    PROFILE_UNCONFIRMED,

    FAILED;

    val lasts: Boolean get() = this == PROFILE_CHECKING || this == PROFILE_UNCONFIRMED
}

data class FormState(
    val submitting: Boolean = false,
    val error: FormError? = null,
)

sealed interface Notice {
    /**
     * The person was created; the server's duplicate check found these near-matches,
     * each of which the owner can review for a merge with [createdPersonId] (FT-007).
     */
    data class PossibleDuplicates(val createdPersonId: String, val candidates: List<DuplicateMatch>) : Notice

    /** FT-114: the relationship editor saved its change ("Saved."). */
    data object RelationshipSaved : Notice

    /**
     * FT-014/FT-114: the server queued the relationship as a proposal for the tree owner or
     * the branch owner to review (`202`); nothing in the tree changed yet.
     */
    data object RelationshipQueued : Notice

    /** FT-120: a child's link or a partnership was removed; every person stays in the tree. */
    data object RelationshipRemoved : Notice

    /** FT-120: the removal was queued as a proposal (`202`); nothing on the tree changes until it is approved. */
    data object RemovalQueued : Notice

    /** FT-132: Edit person saved the person and their life dates. */
    data object PersonSaved : Notice

    /**
     * FT-132: Edit person's changes were queued as proposals (`202`), one per changed part, for
     * the tree owner or the branch owner to review; nothing on the page changed yet.
     */
    data class PersonQueued(val parts: Int) : Notice
}

/** One near-match from the duplicate check; [name] is null when the UI should show the private placeholder. */
data class DuplicateMatch(val personId: String, val name: String?)

/**
 * Everything the web UI renders. Every field except [auth] and [route] holds
 * the signed-in user's data and is reset whenever the session ends or changes.
 */
data class AppState(
    val auth: AuthState = AuthState.Starting,
    /**
     * FT-133: whether tree cards show recorded birth and death dates (on unless the user hid
     * them). A presentation preference kept on this device or browser
     * ([BrowserBridge.preferenceGet]); it outlives sessions and changes no data or permission.
     */
    val showCardDates: Boolean = true,
    /** FT-155: whether the tree's mini-map is shown where it helps; remembered on this device like [showCardDates]. */
    val showMiniMap: Boolean = true,
    val route: Route = Route.Trees,
    val account: Loadable<AccountDto> = Loadable.Loading,
    val trees: Loadable<List<TreeDto>> = Loadable.Loading,
    val treeScreen: TreeScreen? = null,
    val personScreen: PersonScreen? = null,
    val form: FormState = FormState(),
    /**
     * FT-008: images fetched through short-lived presigned URLs, as encoded bytes (the
     * UI decodes them). Only images the server let this session read; cleared with the
     * session like everything else, and capped in size.
     */
    val photos: Map<PhotoKey, Loadable<ByteArray>> = emptyMap(),
    /** FT-011: the join page, while the route is `#/trees/{treeId}/join`. */
    val joinScreen: JoinScreen? = null,
    /**
     * FT-114: the relationship editor's draft, over the tree screen or a person page of its
     * tree. Session memory only: dropped on sign-out, on leaving the tree and when the
     * session ends, and never written to storage.
     */
    val editor: RelationshipDraft? = null,
    /**
     * FT-120: a removal confirmed from the family details on screen (tree screen or person
     * page of its tree). Dropped on sign-out, on any change of route, with the family details
     * and when edit access is lost.
     */
    val removal: RemovalState? = null,
    /**
     * FT-132: the Edit person form over the person page of its person. Session memory only:
     * dropped on sign-out, on any change of route and when edit access is lost.
     */
    val personEditor: PersonEditorState? = null,
    /**
     * FT-134: an operation failed in a way no screen handles (a last-resort catch, never an
     * API error, which its own screen shows). The app shows a standard localized message with
     * *Try again*; no detail of the failure is kept here or shown.
     */
    val unexpectedFailure: Boolean = false,
    /** FT-141: the account's date format is being saved (shown at once, before the answer). */
    val dateFormatSaving: Boolean = false,
    /** FT-141: the last date-format change failed and was undone; Settings says so, or a message over the page once it is closed. */
    val dateFormatError: ApiFailure? = null,
    /**
     * FT-158: the header's account menu (*Settings*, *Sign out*) is open. It is the top layer for
     * Back and Escape ([FamilyTreeController.closeTopPane]): it closes before anything under it.
     */
    val accountMenuOpen: Boolean = false,
    /**
     * FT-158: the Settings screen is open, over whatever the route shows. It is a layer rather
     * than a route, so the page under it, its unsaved work included, is there again on Back.
     */
    val settingsOpen: Boolean = false,
    /** FT-160: the account action whose page at Keycloak is about to open. */
    val accountActionStarting: AccountAction? = null,
    /** FT-160: how the last account action ended; Settings says so until it is closed. */
    val accountMessage: AccountMessage? = null,
) {
    /** The account menu and Settings closed; an account action Settings was still starting is called off with it (FT-160). */
    fun withoutSettings(): AppState = copy(accountMenuOpen = false, settingsOpen = false, accountActionStarting = null)

    /** What leaving the page would lose, apart from the forms that keep their own input ([FamilyTreeController.setFormUnsaved]). */
    val hasUnsavedWork: Boolean
        get() = editor?.changed == true || personEditor?.changed == true ||
            treeScreen?.merge?.let { it.survivorId != null || it.choices.isNotEmpty() } == true

    /**
     * FT-022: when what is on screen came from the mobile offline cache, the oldest saved time
     * among it (epoch milliseconds); null when it all came from the server. Only the data the
     * current route shows counts, so the banner goes once that has been read online again and
     * comes back on returning to a screen shown from the saved copy.
     */
    val offlineSince: Long?
        get() {
            val shown = buildList<Loadable<*>?> {
                add(account)
                // FT-158: Settings covers the page and shows only the account.
                if (!settingsOpen) when (val current = route) {
                    Route.Trees -> add(trees)
                    is Route.Tree -> treeScreen?.takeIf { it.treeId == current.treeId }?.let { screen ->
                        addAll(listOf(screen.tree, screen.graph, screen.capabilities, screen.branch.takeIf { screen.calendar == null }))
                    }
                    is Route.Person -> personScreen?.takeIf { it.treeId == current.treeId && it.personId == current.personId }?.let { page ->
                        addAll(listOf(page.tree, page.person, page.graph, page.events, page.sources, page.capabilities))
                        addAll(page.citations.values)
                    }
                    is Route.JoinTree -> Unit
                }
            }
            return shown.mapNotNull { (it as? Loadable.Ready<*>)?.savedAt }.minOrNull()
        }
}

/**
 * FT-011: one opening of the join page for an invitation to [treeId]. [hasInvitation]
 * is whether this tab still holds the link's token (it is dropped after a definitive
 * answer, on sign-out and when leaving the page). The token itself is never in the state.
 */
data class JoinScreen(
    val treeId: String,
    val instance: Long = 0,
    val hasInvitation: Boolean,
    val accepting: Boolean = false,
    val error: JoinError? = null,
)

enum class JoinError {
    /** `404` (or `400`): unknown, expired, revoked, already used, or another tree's. The token is dropped. */
    NOT_VALID,

    /** `409` or `403`: this account can't accept it (already a member, the person is taken, another verified email). Dropped. */
    CANNOT_ACCEPT,

    /** The API couldn't be reached; the token is kept for a retry. */
    UNAVAILABLE,

    /** Any other failure; the token is kept for a retry. */
    SERVER,
}

/**
 * A person's fields in a form: Add person, *New person…* in the relationship editor and (FT-132)
 * Edit person. [birthDate] and [deathDate] are optional (FT-132): unknown stays empty, and a
 * death date applies only to someone not living. [bio] is edited on Edit person only.
 */
data class PersonInput(
    val givenNames: String,
    val surnamePaternal: String,
    val surnameMaternal: String,
    val sex: Sex,
    val isLiving: Boolean,
    val bio: String = "",
    val birthDate: DateFieldValue = DateFieldValue(),
    val deathDate: DateFieldValue = DateFieldValue(),
)
