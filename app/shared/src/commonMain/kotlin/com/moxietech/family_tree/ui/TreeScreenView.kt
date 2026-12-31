package com.moxietech.family_tree.ui

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import family_tree.app.shared.generated.resources.find_person
import com.moxietech.family_tree.state.MoveEnd
import com.moxietech.family_tree.state.CanvasMove
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.focusable
import androidx.compose.foundation.border
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.state.AppState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.role
import family_tree.app.shared.generated.resources.show_dates
import com.moxietech.family_tree.state.LifeFacts
import com.moxietech.family_tree.state.CardDates
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Loadable
import com.moxietech.family_tree.state.Notice
import com.moxietech.family_tree.state.TreeScreen
import com.moxietech.family_tree.state.Viewer
import com.moxietech.family_tree.tree.GraphSlice
import com.moxietech.family_tree.tree.TreeLayoutEngine
import com.moxietech.family_tree.tree.TreeSlicer
import com.moxietech.family_tree.tree.ParentSide
import com.moxietech.family_tree.tree.familyOf
import com.moxietech.family_tree.tree.parentSidesOf
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.activity_open
import family_tree.app.shared.generated.resources.add_person
import family_tree.app.shared.generated.resources.branch_empty_ancestors
import family_tree.app.shared.generated.resources.branch_empty_descendants
import family_tree.app.shared.generated.resources.branch_empty_side
import family_tree.app.shared.generated.resources.center_here
import family_tree.app.shared.generated.resources.centered_on
import family_tree.app.shared.generated.resources.children
import family_tree.app.shared.generated.resources.choose_person
import family_tree.app.shared.generated.resources.choose_root_prompt
import family_tree.app.shared.generated.resources.deceased
import family_tree.app.shared.generated.resources.dismiss
import family_tree.app.shared.generated.resources.living
import family_tree.app.shared.generated.resources.merge_people
import family_tree.app.shared.generated.resources.merge_review
import family_tree.app.shared.generated.resources.merge_with
import family_tree.app.shared.generated.resources.none_recorded
import family_tree.app.shared.generated.resources.proposals_open
import family_tree.app.shared.generated.resources.notice_duplicates
import family_tree.app.shared.generated.resources.open_page
import family_tree.app.shared.generated.resources.parent_sides
import family_tree.app.shared.generated.resources.parents
import family_tree.app.shared.generated.resources.partners
import family_tree.app.shared.generated.resources.private_detail
import family_tree.app.shared.generated.resources.private_person
import family_tree.app.shared.generated.resources.select_person_hint
import family_tree.app.shared.generated.resources.bloodline_not_specified
import family_tree.app.shared.generated.resources.bloodline_of
import family_tree.app.shared.generated.resources.bloodline_of_person
import family_tree.app.shared.generated.resources.branch_empty_bloodline
import family_tree.app.shared.generated.resources.side_hint
import family_tree.app.shared.generated.resources.view_bloodline
import family_tree.app.shared.generated.resources.side_of
import family_tree.app.shared.generated.resources.side_of_person
import family_tree.app.shared.generated.resources.skipped_links
import family_tree.app.shared.generated.resources.tree_empty
import family_tree.app.shared.generated.resources.tree_empty_owner
import family_tree.app.shared.generated.resources.view_ancestors
import family_tree.app.shared.generated.resources.view_descendants
import family_tree.app.shared.generated.resources.view_full
import family_tree.app.shared.generated.resources.view_side
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.state.BranchKey
import com.moxietech.family_tree.state.EditorView
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.DisposableEffect
import com.moxietech.family_tree.state.RelationshipKind
import com.moxietech.family_tree.state.RelationshipEditor
import com.moxietech.family_tree.tree.DraftDrawing
import com.moxietech.family_tree.tree.DraftShapes
import com.moxietech.family_tree.tree.TreeLayout
import family_tree.app.shared.generated.resources.cancel
import family_tree.app.shared.generated.resources.drop_menu_title
import family_tree.app.shared.generated.resources.drop_new_child
import family_tree.app.shared.generated.resources.drop_new_parent
import family_tree.app.shared.generated.resources.drop_new_partner
import family_tree.app.shared.generated.resources.add_child
import family_tree.app.shared.generated.resources.add_parent
import family_tree.app.shared.generated.resources.add_partner
import family_tree.app.shared.generated.resources.add_sibling
import family_tree.app.shared.generated.resources.connect_to
import family_tree.app.shared.generated.resources.notice_relationship_queued
import family_tree.app.shared.generated.resources.notice_relationship_removed
import family_tree.app.shared.generated.resources.notice_removal_queued
import family_tree.app.shared.generated.resources.notice_relationship_saved
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import family_tree.app.shared.generated.resources.back_to_trees
import family_tree.app.shared.generated.resources.view_calendar

private enum class TreeDialog { ADD_PERSON }

/** The desktop-first tree page from the mockup: toolbar, full-width canvas, selected-person panel. */
@Composable
internal fun TreeScreenView(screen: TreeScreen, account: AccountDto, state: AppState, controller: FamilyTreeController, viewport: TreeViewport) {
    val tree = screen.tree
    val graphState = screen.graph
    when {
        // FT-134: Try again, or back to the tree list.
        tree is Loadable.Failed -> FailurePane(tree.failure, onRetry = controller::retry, backLabel = Res.string.back_to_trees, onBack = { controller.navigate(Route.Trees) }, retryRefusal = true)
        graphState is Loadable.Failed -> FailurePane(graphState.failure, onRetry = controller::retry, backLabel = Res.string.back_to_trees, onBack = { controller.navigate(Route.Trees) }, retryRefusal = true)
        tree is Loadable.Ready && graphState is Loadable.Ready -> {
            val viewer = remember(tree.value, account) { Viewer(tree.value, account) }
            TreeContent(screen, graphState.value, viewer, state, controller, viewport)
        }
        else -> LoadingPane()
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TreeContent(
    screen: TreeScreen,
    graph: TreeGraphDto,
    viewer: Viewer,
    state: AppState,
    controller: FamilyTreeController,
    viewport: TreeViewport,
) {
    var dialog by remember(screen.instance) { mutableStateOf<TreeDialog?>(null) }
    val sidePanelFocus = remember(screen.instance) { SidePanelFocus() }
    val peopleById = remember(graph) { graph.people.associateBy { it.id } }
    // FT-133: the cards' dates, from the bundle (no request per card); none while hidden.
    val cardDates = remember(graph, viewer, state.showCardDates) {
        if (state.showCardDates) CardDates.of(graph, viewer) else emptyMap()
    }
    val privateLabel = stringResource(Res.string.private_person)
    val label: (PersonDto) -> String = { viewer.displayName(it) ?: privateLabel }

    // The owner's merge (FT-007) is controller state, so it survives recomposition and is
    // dropped with the screen or the session like every other piece of tree data.
    val merge = screen.merge
    if (merge != null && viewer.canWrite) {
        MergePeoplePane(merge, graph, label, controller)
        return
    }
    // FT-014: the change-proposal panel, offered only when the server's snapshot allows it.
    val proposals = screen.proposals
    if (proposals != null && FamilyTreeController.canUseProposals(screen)) {
        ProposalsPane(proposals, graph, label, controller)
        return
    }
    // FT-016: the activity pane, for the owner and whole-tree admins.
    val activity = screen.activity
    if (activity != null && FamilyTreeController.canUseActivity(screen, viewer)) {
        ActivityPane(activity, graph, label, controller)
        return
    }
    val canEdit = FamilyTreeController.canEditGraph(screen, viewer)
    val editor = state.editor?.takeIf { it.treeId == screen.treeId }
    val content = rememberCanvasContent(screen, graph, peopleById)
    // FT-115: the draft's dashed preview, drawn on this view's layout (§3.6); who it can't draw is named in the editor.
    val layout = (content as? CanvasContent.Ready)?.layout
    val shape = remember(editor, graph) { editor?.let { RelationshipEditor.draftShape(it, RelationshipEditor.check(it, graph)) } }
    val drawing = remember(layout, shape) { if (layout != null && shape != null) DraftShapes.draw(layout, shape) else null }
    val notInView = drawing?.notInView.orEmpty()
    val compact = LocalCompact.current
    // FT-114: on a phone the relationship editor replaces the canvas, except while it waits for
    // a person picked on the tree (a banner then explains, and a tapped card fills the choice).
    // FT-115: on wider screens it takes the side panel's place, so the tree and the draft's
    // preview stay in sight.
    // FT-116 (§6): when a relationship flow started from a card (the editor, or the drop menu
    // before it) closes, the keyboard focus returns to that card: the draft's origin, never one
    // of its relationship roles (PR #45 review: a person dropped on a family is the child).
    val flowSource = if (editor != null) editor.origin else screen.dropMenu
    var lastFlowSource by remember(screen.instance) { mutableStateOf<String?>(null) }
    LaunchedEffect(flowSource) {
        if (flowSource != null) {
            lastFlowSource = flowSource
        } else {
            lastFlowSource?.let { viewport.returnFocusTo = it }
            lastFlowSource = null
        }
    }
    val editing = editor != null && editor.view !is EditorView.PickOnTree
    // FT-117: on a phone the editor is a bottom sheet over the tree (below), so the source and
    // the draft's preview stay in sight; it gives way to the banner while picking on the tree.
    val openEditor: (EditorStart) -> Unit = controller::openRelationshipEditor

    // FT-153: closed without finding anyone, the keyboard focus goes back to its button.
    val findButton = remember { FocusRequester() }
    var findButtonAt by remember { mutableStateOf(Offset.Zero) }
    var finderShown by remember(screen.instance) { mutableStateOf(false) }
    LaunchedEffect(screen.finder != null) {
        if (finderShown && screen.finder == null && screen.move == null && screen.outsideView == null) runCatching { findButton.requestFocus() }
        finderShown = screen.finder != null
    }
    val outside = screen.outsideView?.let(peopleById::get)
    // Its message may come after the search, the account menu or Settings was opened, which then keeps the focus.
    val noticeTakesFocus = screen.finder == null
    val covered = state.accountMenuOpen || state.settingsOpen

    when (dialog) {
        TreeDialog.ADD_PERSON -> AddPersonForm(
            form = state.form,
            controller = controller,
            onSubmit = { input -> controller.createPerson(input) { dialog = null } },
            onDismiss = {
                dialog = null
                controller.clearFormError()
            },
            onEdit = controller::clearFormError,
        )
        null -> Column(Modifier.fillMaxSize()) {
            // FT-114 (PR #41 review): while picking on the tree only the views and the banner
            // stay, so no other flow opens behind the draft and Back unwinds what is shown.
            Column(Modifier.givesWayTo(viewport)) {
                Toolbar(screen, graph, viewer, canEdit && editor == null, label, onDialog = { controller.closeFinder(); dialog = it }, findButton = Modifier.focusRequester(findButton).onGloballyPositioned { findButtonAt = it.boundsInWindow().bottomLeft }, openEditor = openEditor, controller = controller, picking = editor != null, showDates = state.showCardDates)
                // FT-162: the calendar takes the place of everything under the views.
                if (screen.calendar != null) return@Column
                if (editor != null && !editing) PickOnTreeBanner(editor, controller) { id -> id?.let(peopleById::get)?.let(label) ?: privateLabel }
                if (editor == null) screen.notice?.let { NoticeBanner(it, screen, viewer, controller) }
                if (editor == null) screen.dropMenu?.let { source -> peopleById[source]?.let { DropMenuBanner(label(it), controller) } }
                // On a phone the found person's sheet covers this, so it says so itself (below).
                if (outside != null && !(compact && editor == null && screen.selectedPersonId != null)) {
                    OutsideViewNotice(label(outside), noticeTakesFocus, covered, controller::showFoundInWholeTree, controller::dismissOutsideView, Modifier.padding(horizontal = screenPadding()).padding(bottom = 12.dp))
                }
            }
            screen.calendar?.let {
                AnniversaryCalendar(it, graph, viewer, controller, onOpen = { id -> controller.navigate(Route.Person(screen.treeId, id)) })
                return@Column
            }
            val selected = screen.selectedPersonId?.let(peopleById::get)
            val panel: @Composable (Modifier) -> Unit = { modifier ->
                SelectedPersonPanel(
                    person = selected,
                    graph = graph,
                    peopleById = peopleById,
                    viewer = viewer,
                    label = label,
                    onSelect = controller::selectRelative,
                    // PR #41 review: no leaving for a person page while picking on the tree.
                    onOpen = if (editor == null) ({ controller.navigate(Route.Person(screen.treeId, it)) }) else null,
                    onCenter = controller::centerOn,
                    onSide = controller::showSideOf,
                    onBloodline = controller::showBloodlineOf,
                    onMerge = if (viewer.canWrite && graph.people.size >= 2 && editor == null) ({ controller.startMerge(it) }) else null,
                    onRelationship = if (canEdit && editor == null) openEditor else null,
                    onFamily = if (editor == null) controller::openFamilyDetails else null,
                    modifier = modifier,
                )
            }
            // FT-120: a selected family or child's line shows its details in the panel's place.
            val family = screen.selectedFamily?.takeIf { editor == null }
            val details: @Composable (Modifier) -> Unit = { modifier ->
                family?.let { target ->
                    FamilyDetailsPane(target, graph, state.removal?.takeIf { it.treeId == screen.treeId }, label, canEdit, FamilyDetailsActions.of(controller), modifier)
                }
            }
            val margin = screenPadding()
            val canvas: @Composable () -> Unit = {
                CanvasArea(
                    content = content,
                    screen = screen,
                    graph = graph,
                    peopleById = peopleById,
                    viewer = viewer,
                    canEdit = canEdit,
                    controller = controller,
                    viewport = viewport,
                    draft = drawing,
                    onAddPerson = { dialog = TreeDialog.ADD_PERSON },
                    editorOpen = editor != null,
                    cardDates = cardDates,
                    showMiniMap = state.showMiniMap,
                )
            }
            if (compact) {
                // FT-020: on a phone the canvas takes the whole width and the selected person
                // opens in a bottom sheet; dismissing it (or Back) deselects them.
                Box(Modifier.fillMaxSize().padding(start = margin, end = margin, bottom = margin)) { canvas() }
                // FT-158: a sheet is a window of its own, so none shows over Settings (a phone turned
                // while it is open); it is back with the page.
                if (state.settingsOpen) return@Column
                if (family != null) {
                    ModalBottomSheet(onDismissRequest = controller::closeFamilyDetails, containerColor = Palette.surface) {
                        details(Modifier.fillMaxWidth())
                    }
                } else if (selected != null && editor == null) {
                    // FT-151: the canvas centers people in the part this sheet leaves visible.
                    val sheet = rememberModalBottomSheetState()
                    DisposableEffect(sheet) {
                        viewport.sheet = sheet
                        onDispose {
                            viewport.sheet = null
                            viewport.toolbarAway = false
                        }
                    }
                    ModalBottomSheet(onDismissRequest = { controller.selectPerson(null) }, sheetState = sheet, containerColor = Palette.surface) {
                        outside?.let { OutsideViewNotice(label(it), noticeTakesFocus, covered, controller::showFoundInWholeTree, controller::dismissOutsideView, Modifier.padding(horizontal = screenPadding())) }
                        panel(Modifier.fillMaxWidth())
                    }
                }
                if (editing) RelationshipEditorSheet(editor, graph, label, canPickOnTree = true, controller = controller, notInView = notInView)
            } else {
                // FT-129: the side panel can be hidden; the canvas then takes its width, keeping
                // its zoom and scrolling, and an open draft waits in the controller.
                val collapsed = screen.sidebarCollapsed
                if (collapsed && editing) ResumeEditingBanner(sidePanelFocus, onResume = controller::showSidebar)
                SidePanelLayout(
                    collapsed = collapsed,
                    width = when {
                        editing -> 440.dp
                        family != null -> 380.dp
                        else -> 340.dp
                    },
                    focus = sidePanelFocus,
                    onHide = controller::hideSidebar,
                    onShow = controller::showSidebar,
                    canvas = { Box(Modifier.fillMaxSize().padding(start = margin, end = margin, bottom = margin)) { canvas() } },
                ) { modifier ->
                    if (editing) {
                        RelationshipEditorPane(editor, graph, label, canPickOnTree = true, controller = controller, notInView = notInView, modifier = modifier)
                    } else if (family != null) {
                        details(modifier)
                    } else {
                        panel(modifier)
                    }
                }
            }
        }
    }
    // Over the tree screen, whose parent stacks what it holds.
    if (dialog == null) screen.finder?.let { PersonFinder(it, graph, viewer, findButtonAt.takeUnless { compact }, controller::setFinderQuery, controller::findPerson, controller::closeFinder) }
}

@Composable
private fun Toolbar(
    screen: TreeScreen,
    graph: TreeGraphDto,
    viewer: Viewer,
    canEdit: Boolean,
    label: (PersonDto) -> String,
    onDialog: (TreeDialog) -> Unit,
    openEditor: (EditorStart) -> Unit,
    controller: FamilyTreeController,
    findButton: Modifier,
    picking: Boolean = false,
    showDates: Boolean = true,
) {
    val margin = screenPadding()
    if (LocalCompact.current) {
        // On a phone one sideways-scrolling row hid the actions past the screen edge: the
        // views scroll on their own row, the chosen person follows, and the actions wrap.
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = margin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ViewChips(screen, controller, calendarEnabled = !picking)
                if (screen.calendar == null) DatesChip(showDates, controller)
            }
            if (screen.calendar != null) return@Column
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // The picker gives way, so *Find person* stays on screen beside a long name and takes no row of its own.
                Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RootPicker(screen, graph, label, controller)
                }
                FindButton(graph, findButton, controller)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!picking) ToolbarActions(screen, graph, viewer, canEdit, onDialog, openEditor, controller)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = margin, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ViewChips(screen, controller, calendarEnabled = !picking)
            if (screen.calendar != null) return@Row
            RootPicker(screen, graph, label, controller)
            FindButton(graph, findButton, controller)
            // FT-162: after the search, which so stays on screen in a 1024 dp window beside the calendar's chip.
            DatesChip(showDates, controller)
            Spacer(Modifier.width(12.dp))
            if (!picking) ToolbarActions(screen, graph, viewer, canEdit, onDialog, openEditor, controller)
        }
    }
}

/** FT-153: also beside a relationship draft and while picking on the tree, neither of which it changes. */
@Composable
private fun FindButton(graph: TreeGraphDto, modifier: Modifier, controller: FamilyTreeController) {
    OutlinedButton(onClick = controller::openFinder, enabled = graph.people.isNotEmpty(), modifier = modifier) {
        Text(stringResource(Res.string.find_person))
    }
}

@Composable
private fun ViewChips(screen: TreeScreen, controller: FamilyTreeController, calendarEnabled: Boolean) {
    TreeViewKind.entries.forEach { kind ->
        FilterChip(
            selected = screen.calendar == null && screen.view == kind,
            onClick = { controller.showView(kind) },
            label = { Text(stringResource(viewLabel(kind))) },
        )
    }
    // FT-162: like the other flows, not beside an open relationship draft.
    FilterChip(
        selected = screen.calendar != null,
        onClick = controller::openCalendar,
        enabled = calendarEnabled || screen.calendar != null,
        label = { Text(stringResource(Res.string.view_calendar)) },
    )
}

/**
 * FT-133: *Show dates*, a checkbox-like chip (its state is announced as checked or not) that
 * shows or hides the cards' dates in every view, remembered on this device or browser.
 */
@Composable
private fun DatesChip(shown: Boolean, controller: FamilyTreeController) {
    FilterChip(
        selected = shown,
        onClick = { controller.setCardDates(!shown) },
        label = { Text(stringResource(Res.string.show_dates)) },
        leadingIcon = if (shown) ({ Text("✓", fontSize = 13.sp) }) else null,
        modifier = Modifier.semantics { role = Role.Checkbox; toggleableState = ToggleableState(shown) },
    )
}

@Composable
private fun RootPicker(screen: TreeScreen, graph: TreeGraphDto, label: (PersonDto) -> String, controller: FamilyTreeController) {
    // FT-015: in the side view the chosen person is the side's anchor; FT-157: the bloodline's too.
    Text(
        stringResource(
            when (screen.view) {
                TreeViewKind.SIDE -> Res.string.side_of
                TreeViewKind.BLOODLINE -> Res.string.bloodline_of
                else -> Res.string.centered_on
            },
        ),
        color = Palette.muted,
        fontSize = 13.sp,
    )
    Picker(
        selected = screen.rootPersonId?.let { id -> graph.people.firstOrNull { it.id == id } },
        options = graph.people,
        label = label,
        placeholder = stringResource(Res.string.choose_person),
        onSelect = { controller.centerOn(it.id) },
        enabled = graph.people.isNotEmpty(),
        // FT-153: its open list would push *Find person*, or the way to someone outside the view, off a short window.
        closedBy = (screen.finder != null) to screen.outsideView,
    )
}

@Composable
private fun ToolbarActions(
    screen: TreeScreen,
    graph: TreeGraphDto,
    viewer: Viewer,
    canEdit: Boolean,
    onDialog: (TreeDialog) -> Unit,
    openEditor: (EditorStart) -> Unit,
    controller: FamilyTreeController,
) {
    // FT-014: adding people and relationships follow the server's capability snapshot,
    // so contributors reach them (out-of-branch changes are queued for review); merging
    // stays with the owner. FT-114: Connect to… starts from the selected person.
    if (canEdit) {
        Button(onClick = { onDialog(TreeDialog.ADD_PERSON) }) { Text(stringResource(Res.string.add_person)) }
        val source = screen.selectedPersonId
        OutlinedButton(
            onClick = { source?.let { openEditor(EditorStart.Connect(it)) } },
            enabled = source != null,
        ) { Text(stringResource(Res.string.connect_to)) }
    }
    if (viewer.canWrite) {
        OutlinedButton(
            onClick = { controller.startMerge() },
            enabled = graph.people.size >= 2,
        ) { Text(stringResource(Res.string.merge_people)) }
    }
    if (FamilyTreeController.canUseProposals(screen)) {
        OutlinedButton(onClick = controller::openProposals) { Text(stringResource(Res.string.proposals_open)) }
    }
    if (FamilyTreeController.canUseActivity(screen, viewer)) {
        OutlinedButton(onClick = controller::openActivity) { Text(stringResource(Res.string.activity_open)) }
    }
}

/** FT-115: what the canvas shows for the current view, computed once for the canvas and the draft preview. */
private sealed interface CanvasContent {
    data object Empty : CanvasContent

    data object ChooseRoot : CanvasContent

    data object Loading : CanvasContent

    data class Failed(val failure: com.moxietech.family_tree.client.ApiFailure) : CanvasContent

    data class Ready(val slice: GraphSlice, val layout: TreeLayout) : CanvasContent
}

@Composable
private fun rememberCanvasContent(screen: TreeScreen, graph: TreeGraphDto, peopleById: Map<String, PersonDto>): CanvasContent {
    if (graph.people.isEmpty()) return CanvasContent.Empty
    val root = screen.rootPersonId
    val slice: GraphSlice = when (screen.view) {
        TreeViewKind.FULL -> remember(graph) { TreeSlicer.full(graph) }
        TreeViewKind.BLOODLINE -> {
            if (root == null || root !in peopleById) return CanvasContent.ChooseRoot
            remember(graph, root) { TreeSlicer.bloodline(graph, root) }
        }
        else -> {
            if (root == null || root !in peopleById) return CanvasContent.ChooseRoot
            // FT-151: another root's people are never laid out (or centered on) for this one.
            if (screen.branchKey != BranchKey(screen.view, root)) return CanvasContent.Loading
            when (val branch = screen.branch) {
                null, Loadable.Loading -> return CanvasContent.Loading
                is Loadable.Failed -> return CanvasContent.Failed(branch.failure)
                is Loadable.Ready -> remember(graph, screen.view, root, branch.value) {
                    when (screen.view) {
                        TreeViewKind.ANCESTORS -> TreeSlicer.ancestors(graph, root, branch.value)
                        TreeViewKind.SIDE -> TreeSlicer.side(graph, root, branch.value)
                        else -> TreeSlicer.descendants(graph, root, branch.value)
                    }
                }
            }
        }
    }
    val layout = remember(slice) { TreeLayoutEngine.layout(slice) }
    return remember(slice, layout) { CanvasContent.Ready(slice, layout) }
}

/** The height the messages above the canvas leave to it: room for the zoom controls and a card. */
private val CANVAS_ROOM = 96.dp

/** One line of a message, which stays in sight however short the window is. */
private val NOTE_LINE = 28.dp

/**
 * The messages above the canvas (PR #101 review). In a short window they take only what
 * [CANVAS_ROOM] leaves and scroll there, also with the keyboard, so the tree and its controls
 * always have a place. [key]: what the messages are about; another one starts at the top.
 */
@Composable
private fun CanvasNotes(key: Any?, content: @Composable ColumnScope.() -> Unit) {
    val scroll = remember(key) { ScrollState(0) }
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.layout { measurable, constraints ->
            val room = if (constraints.hasBoundedHeight) {
                (constraints.maxHeight - CANVAS_ROOM.roundToPx()).coerceAtLeast(NOTE_LINE.roundToPx()).coerceAtMost(constraints.maxHeight)
            } else {
                constraints.maxHeight
            }
            val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = room))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (focused) Modifier.border(1.dp, Palette.accent) else Modifier)
                .onFocusChanged { focused = it.hasFocus }
                .verticalScroll(scroll)
                .focusable(enabled = scroll.maxValue in 1..<Int.MAX_VALUE),
            content = content,
        )
        Box(Modifier.matchParentSize()) { VerticalScrollIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight()) }
    }
}

@Composable
private fun CanvasArea(
    content: CanvasContent,
    screen: TreeScreen,
    graph: TreeGraphDto,
    peopleById: Map<String, PersonDto>,
    viewer: Viewer,
    canEdit: Boolean,
    controller: FamilyTreeController,
    viewport: TreeViewport,
    draft: DraftDrawing?,
    onAddPerson: () -> Unit,
    /** FT-116: a relationship editor is open (also while picking on the tree): no handles. */
    editorOpen: Boolean = false,
    /** FT-133: the dates each visible card shows ([CardDates]); empty while dates are hidden. */
    cardDates: Map<String, LifeFacts> = emptyMap(),
    showMiniMap: Boolean = true,
) {
    val (slice, layout) = when (content) {
        CanvasContent.Empty -> {
            MessagePane(
                message = if (canEdit) Res.string.tree_empty_owner else Res.string.tree_empty,
                actionLabel = if (canEdit) Res.string.add_person else null,
                onAction = if (canEdit) onAddPerson else null,
            )
            return
        }
        CanvasContent.ChooseRoot -> {
            MessagePane(Res.string.choose_root_prompt)
            return
        }
        CanvasContent.Loading -> {
            LoadingPane()
            return
        }
        is CanvasContent.Failed -> {
            FailurePane(content.failure, onRetry = controller::retry)
            return
        }
        is CanvasContent.Ready -> content.slice to content.layout
    }
    val labels = remember(graph) { FamilyLabels(graph.unions.associateBy { it.id }) }
    Column {
        CanvasNotes(key = listOf(screen.view, screen.rootPersonId)) {
            if (layout.skippedLinks > 0) {
                Text(
                    stringResource(Res.string.skipped_links, layout.skippedLinks),
                    color = Palette.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (screen.view == TreeViewKind.SIDE) {
                Text(
                    stringResource(Res.string.side_hint),
                    color = Palette.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (slice.notSpecifiedLinks > 0) {
                Text(
                    pluralStringResource(Res.plurals.bloodline_not_specified, slice.notSpecifiedLinks, slice.notSpecifiedLinks),
                    color = Palette.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (screen.view != TreeViewKind.FULL && slice.personIds.size <= 1) {
                Text(
                    stringResource(
                        when (screen.view) {
                            TreeViewKind.ANCESTORS -> Res.string.branch_empty_ancestors
                            TreeViewKind.SIDE -> Res.string.branch_empty_side
                            TreeViewKind.BLOODLINE -> Res.string.branch_empty_bloodline
                            else -> Res.string.branch_empty_descendants
                        },
                    ),
                    color = Palette.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
        TreeCanvas(
            layout = layout,
            people = peopleById,
            viewer = viewer,
            selectedId = screen.selectedPersonId,
            rootId = screen.rootPersonId,
            onSelect = controller::selectPerson,
            modifier = Modifier.fillMaxSize(),
            viewport = viewport,
            labels = labels,
            selectedFamily = screen.selectedFamily,
            onTarget = controller::selectFamily,
            draft = draft,
            cardDates = cardDates,
            move = screen.move,
            onMoved = { id, end ->
                // FT-153: the keyboard goes on from the card found, now in the middle, unless the
                // user moved away. The latest state decides: the search may be open again by now.
                val now = controller.state.value
                now.treeScreen?.takeIf { it.finder == null && !now.accountMenuOpen && !now.settingsOpen }?.move
                    ?.takeIf { it.id == id && it.kind == CanvasMove.Kind.FIND && end == MoveEnd.ARRIVED }
                    ?.let { viewport.returnFocusTo = it.personId }
                controller.canvasMoved(id, end)
            },
            // FT-155: a phone has no room for it.
            miniMap = if (LocalCompact.current) null else MiniMapChoice(showMiniMap, controller::setMiniMap),
            // FT-116: handles on wider pointer layouts only; a phone uses the tap path, and no
            // handle shows while a flow is open.
            connect = if (canEdit && !LocalCompact.current && !editorOpen && screen.dropMenu == null) {
                ConnectHandles(open = { controller.openRelationshipEditor(EditorStart.Connect(it, null)) }, drop = controller::drop)
            } else {
                null
            },
        )
    }
}

/**
 * FT-115: after a drop on empty canvas, *New person as [name]'s partner / child / parent*
 * (§2). Choosing one opens the editor at its short person form; Cancel or Back closes it.
 */
@Composable
private fun DropMenuBanner(source: String, controller: FamilyTreeController) {
    val title = stringResource(Res.string.drop_menu_title, source)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = screenPadding()).padding(bottom = 12.dp)
            .background(Palette.noticeBackground, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp)
            .announced(title),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = Palette.accent, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { controller.chooseNewPersonAs(RelationshipKind.PARTNERS) }) { Text(stringResource(Res.string.drop_new_partner, source)) }
            OutlinedButton(onClick = { controller.chooseNewPersonAs(RelationshipKind.CHILD) }) { Text(stringResource(Res.string.drop_new_child, source)) }
            OutlinedButton(onClick = { controller.chooseNewPersonAs(RelationshipKind.PARENT) }) { Text(stringResource(Res.string.drop_new_parent, source)) }
            TextButton(onClick = controller::cancelDropMenu) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

@Composable
private fun NoticeBanner(notice: Notice, screen: TreeScreen, viewer: Viewer, controller: FamilyTreeController) {
    val privateLabel = stringResource(Res.string.private_person)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = screenPadding()).padding(bottom = 12.dp)
            .background(Palette.noticeBackground, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (notice) {
            Notice.RelationshipSaved, Notice.RelationshipRemoved, Notice.PersonSaved, is Notice.PersonQueued -> {
                val message = stringResource(if (notice == Notice.RelationshipRemoved) Res.string.notice_relationship_removed else Res.string.notice_relationship_saved)
                Text(message, color = Palette.accent, modifier = Modifier.weight(1f).announced(message))
            }
            Notice.RelationshipQueued, Notice.RemovalQueued -> {
                val message = stringResource(if (notice == Notice.RemovalQueued) Res.string.notice_removal_queued else Res.string.notice_relationship_queued)
                Text(message, color = Palette.accent, modifier = Modifier.weight(1f).announced(message))
                if (FamilyTreeController.canUseProposals(screen)) {
                    TextButton(onClick = controller::openProposals) { Text(stringResource(Res.string.proposals_open)) }
                }
            }
            is Notice.PossibleDuplicates -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.notice_duplicates), color = Palette.accent)
                notice.candidates.forEach { candidate ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(candidate.name ?: privateLabel, color = Palette.accent)
                        // FT-007: the owner can review a merge of the new person with each match.
                        if (viewer.canWrite) {
                            TextButton(onClick = { controller.startMerge(notice.createdPersonId, candidate.personId) }) {
                                Text(stringResource(Res.string.merge_review))
                            }
                        }
                    }
                }
            }
        }
        TextButton(onClick = controller::dismissNotice) { Text(stringResource(Res.string.dismiss)) }
    }
}

@Composable
private fun SelectedPersonPanel(
    person: PersonDto?,
    graph: TreeGraphDto,
    peopleById: Map<String, PersonDto>,
    viewer: Viewer,
    label: (PersonDto) -> String,
    onSelect: (String) -> Unit,
    onOpen: ((String) -> Unit)?,
    onCenter: (String) -> Unit,
    onSide: (String) -> Unit,
    onBloodline: (String) -> Unit,
    onMerge: ((String) -> Unit)?,
    onRelationship: ((EditorStart) -> Unit)?,
    onFamily: ((CanvasTarget) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.background(Palette.surface).verticalScroll(rememberScrollState()).padding(screenPadding()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (person == null) {
            Text(stringResource(Res.string.select_person_hint), color = Palette.muted)
        } else {
            PersonSummary(person, graph, peopleById, viewer, label, onSelect, onOpen, onCenter, onSide, onBloodline)
            // FT-120: each of the person's families opens its details, without selecting a line.
            if (onFamily != null) {
                val privateLabel = stringResource(Res.string.private_person)
                PersonFamilies(person.id, graph, { id -> id?.let(peopleById::get)?.let(label) ?: privateLabel }, onFamily)
            }
            if (onRelationship != null) RelationshipShortcuts(person.id, onRelationship)
            if (onMerge != null) {
                OutlinedButton(onClick = { onMerge(person.id) }) { Text(stringResource(Res.string.merge_with)) }
            }
        }
    }
}

@Composable
private fun PersonSummary(
    person: PersonDto,
    graph: TreeGraphDto,
    peopleById: Map<String, PersonDto>,
    viewer: Viewer,
    label: (PersonDto) -> String,
    onSelect: (String) -> Unit,
    onOpen: ((String) -> Unit)?,
    onCenter: (String) -> Unit,
    onSide: (String) -> Unit,
    onBloodline: (String) -> Unit,
) {
    val visible = viewer.canSeeDetails(person)
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label(person), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(
                    when {
                        !visible -> Res.string.private_detail
                        person.isLiving -> Res.string.living
                        else -> Res.string.deceased
                    },
                ),
                color = Palette.muted,
                fontSize = 13.sp,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onOpen != null) Button(onClick = { onOpen(person.id) }) { Text(stringResource(Res.string.open_page)) }
            OutlinedButton(onClick = { onCenter(person.id) }) { Text(stringResource(Res.string.center_here)) }
            OutlinedButton(onClick = { onBloodline(person.id) }) { Text(stringResource(Res.string.bloodline_of_person, label(person))) }
        }
        val family = remember(graph, person.id) { familyOf(graph, person.id) }
        FamilySection(Res.string.parents, family.parents.map { it to null }, peopleById, label, onSelect)
        // FT-015: one "Side of …" per recorded parent; the user picks, nothing infers mother or father.
        val sides = remember(graph, person.id) { parentSidesOf(graph, person.id) }
        if (sides.isNotEmpty()) SideShortcuts(sides, peopleById, label, onSide)
        // The union type stays visible next to a private partner; only dates are redacted.
        FamilySection(
            Res.string.partners,
            family.partners.map { it.personId to stringResource(unionTypeLabel(it.unionType)) },
            peopleById,
            label,
            onSelect,
        )
        FamilySection(Res.string.children, family.children.map { it to null }, peopleById, label, onSelect)
    }
}

/** FT-114: the selected person's relationship shortcuts, all opening the one editor (§2). */
@Composable
internal fun RelationshipShortcuts(personId: String, onRelationship: (EditorStart) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onRelationship(EditorStart.Connect(personId)) }) { Text(stringResource(Res.string.connect_to)) }
        listOf(
            RelationshipKind.PARTNERS to Res.string.add_partner,
            RelationshipKind.PARENT to Res.string.add_parent,
            RelationshipKind.CHILD to Res.string.add_child,
            RelationshipKind.SIBLING to Res.string.add_sibling,
        ).forEach { (kind, text) ->
            OutlinedButton(onClick = { onRelationship(EditorStart.Shortcut(personId, kind)) }) { Text(stringResource(text)) }
        }
    }
}

/**
 * FT-015: a button per parent opening the side anchored at that parent. Non-birth links
 * say how the person belongs to the parent's union (adopted, step, foster).
 */
@Composable
private fun SideShortcuts(
    sides: List<ParentSide>,
    peopleById: Map<String, PersonDto>,
    label: (PersonDto) -> String,
    onSide: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.parent_sides).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.muted)
        sides.forEach { side ->
            val parent = peopleById[side.parentId] ?: return@forEach
            val text = stringResource(Res.string.side_of_person, label(parent))
            val relation = relationLabel(side.relation)?.let { stringResource(it) }
            OutlinedButton(onClick = { onSide(parent.id) }) {
                Text(if (relation == null) text else "$text · $relation", fontSize = 13.sp)
            }
        }
    }
}

/** [entries] are person IDs with an optional detail shown after the name. */
@Composable
private fun FamilySection(
    title: StringResource,
    entries: List<Pair<String, String?>>,
    peopleById: Map<String, PersonDto>,
    label: (PersonDto) -> String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(title).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.muted)
        if (entries.isEmpty()) {
            Text(stringResource(Res.string.none_recorded), fontSize = 13.sp, color = Palette.muted)
        }
        entries.forEach { (id, detail) ->
            val relative = peopleById[id] ?: return@forEach
            Text(
                if (detail == null) label(relative) else "${label(relative)} · $detail",
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onSelect(relative.id) }
                    .padding(vertical = 6.dp),
            )
        }
    }
}

private fun viewLabel(kind: TreeViewKind): StringResource = when (kind) {
    TreeViewKind.FULL -> Res.string.view_full
    TreeViewKind.ANCESTORS -> Res.string.view_ancestors
    TreeViewKind.DESCENDANTS -> Res.string.view_descendants
    TreeViewKind.SIDE -> Res.string.view_side
    TreeViewKind.BLOODLINE -> Res.string.view_bloodline
}
