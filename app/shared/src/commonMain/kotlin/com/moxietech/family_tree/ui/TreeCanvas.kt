package com.moxietech.family_tree.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.key
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import family_tree.app.shared.generated.resources.connect_drag_hint
import family_tree.app.shared.generated.resources.connect_handle_label
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.state.Viewer
import family_tree.app.shared.generated.resources.life_deaths_differ
import family_tree.app.shared.generated.resources.life_births_differ
import family_tree.app.shared.generated.resources.card_died_spoken
import family_tree.app.shared.generated.resources.card_born_spoken
import family_tree.app.shared.generated.resources.card_deaths_differ
import family_tree.app.shared.generated.resources.card_births_differ
import family_tree.app.shared.generated.resources.card_died
import family_tree.app.shared.generated.resources.card_born
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import com.moxietech.family_tree.state.LifeFacts
import com.moxietech.family_tree.tree.LayoutConfig
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.tree.CanvasHit
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.PartnershipStatus
import com.moxietech.family_tree.tree.PartnershipStatuses
import com.moxietech.family_tree.tree.DraftDrawing
import com.moxietech.family_tree.tree.PlacedChildLink
import com.moxietech.family_tree.tree.PlacedFamily
import com.moxietech.family_tree.tree.Segment
import com.moxietech.family_tree.tree.TreeHitIndex
import com.moxietech.family_tree.tree.TreeLayout
import family_tree.app.shared.generated.resources.child_link_label
import family_tree.app.shared.generated.resources.draft_tag
import family_tree.app.shared.generated.resources.family_target_label
import family_tree.app.shared.generated.resources.partnership_current
import family_tree.app.shared.generated.resources.partnership_withheld
import family_tree.app.shared.generated.resources.union_ended
import family_tree.app.shared.generated.resources.which_family
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.deceased
import family_tree.app.shared.generated.resources.living
import family_tree.app.shared.generated.resources.private_detail
import family_tree.app.shared.generated.resources.private_person
import family_tree.app.shared.generated.resources.zoom_in
import family_tree.app.shared.generated.resources.zoom_out
import family_tree.app.shared.generated.resources.zoom_reset
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.relationships.ParentRelations
import family_tree.app.shared.generated.resources.relation_to_parent

private val ZOOM_STEPS = listOf(0.5f, 0.67f, 0.8f, 1f, 1.25f, 1.5f)

/** FT-147: an ended partnership's dots: 3 dp round, 6 dp apart, so still dots at the smallest zoom. */
private const val ENDED_DOT_SIZE = 3f
private const val ENDED_DOT_GAP = 6f

/** FT-147: the same dots when the partnership is selected or a drop target: 5 dp, 8 dp apart. */
private const val ENDED_HIGHLIGHT_DOT_SIZE = 5f
private const val ENDED_HIGHLIGHT_DOT_GAP = 8f

/** FT-147: a partnership whose ending is withheld from the viewer is drawn lighter. */
private const val WITHHELD_ALPHA = 0.45f

/**
 * FT-115: the tree's zoom and scroll position, kept by the screen rather than the canvas, so
 * they survive the canvas leaving the screen (an editor pane over it) and a reload after a save.
 */
@Stable
internal class TreeViewport {
    var zoom by mutableStateOf(1f)
    val horizontal = ScrollState(0)
    val vertical = ScrollState(0)

    /** FT-116: the person whose card takes the keyboard focus next (the source of a flow that closed). */
    var returnFocusTo by mutableStateOf<String?>(null)

    /**
     * FT-129 (PR #48 review): the scroll offsets the user chose ([holdOffsetAcrossResizes]), kept
     * here with the screen rather than in the canvas, so they outlast the canvas leaving the
     * screen (the activity, proposals, a merge, the add-person form) while it is clamped. They
     * belong to [offsetZoom]; another zoom starts from the offsets shown.
     */
    internal val wantedOffset = intArrayOf(-1, -1)
    internal var offsetZoom = 1f
}

/**
 * FT-129 (PR #48 review): keeps the offset the user chose while the scroll range changes size.
 * A scroll state clamps its value when the viewport grows (the side panel hidden), and that
 * clamped value would stay after the viewport shrinks back. Here a scroll of the user's (or a
 * reveal's) is remembered, a clamp to the end of a smaller range is not, and every change of
 * the range scrolls back to the remembered offset as far as the new range allows. The offset
 * is kept in [store] at [axis] (the screen's [TreeViewport]), so a canvas composed again
 * continues from it.
 */
internal suspend fun ScrollState.holdOffsetAcrossResizes(store: IntArray, axis: Int) {
    // -1: nothing chosen yet (a new viewport, or a new zoom). Until the user scrolls, the offset
    // shown is the choice, also after the zoom's own re-measure clamps it.
    var adopting = store[axis] < 0
    var lastValue = value
    var lastMax = maxValue
    snapshotFlow { value to maxValue }.collect { (current, max) ->
        val resized = max != lastMax
        val scrolled = !resized && current != lastValue
        if (adopting) {
            store[axis] = current
            if (scrolled) adopting = false
        } else if (scrolled && !(current == max && current < store[axis])) {
            store[axis] = current
        }
        lastValue = current
        lastMax = max
        val target = store[axis].coerceAtMost(max)
        if (resized && target != current) scrollTo(target)
    }
}

/**
 * FT-116: the connection handles of a wider pointer layout. A handle shows on the selected,
 * hovered or focused card; pressing it (click, Enter, a screen reader) opens *Connect to…* from
 * that person ([open]), and dragging it to a person, a family or empty canvas calls [drop] with
 * the target `TreeHitIndex` resolved (null: empty canvas). A drop back on the same person does
 * nothing.
 */
internal class ConnectHandles(val open: (String) -> Unit, val drop: (String, CanvasTarget?) -> Unit)

/** A connection being dragged from [source]'s handle, in layout units. */
private data class Drag(val source: String, val fromX: Float, val fromY: Float, val toX: Float, val toY: Float)

/** What the canvas needs to name families and child lines for screen readers. */
internal class FamilyLabels(
    val unions: Map<String, UnionDto>,
    /** FT-147: each partnership's status for this viewer, filled by [TreeCanvas] from its people. */
    val statuses: Map<String, PartnershipStatus> = emptyMap(),
)

/**
 * Draws a [TreeLayout]: connectors on a Canvas, people as clickable cards on
 * top, scrollable in both directions, with zoom buttons as in the mockup.
 *
 * FT-115: each family has a couple's dot and each child's line a target for the keyboard and
 * screen readers (focusable, named); every tap that no card takes, on those targets too, is
 * resolved by [TreeHitIndex] with generous areas after zoom and scrolling, and overlapping
 * targets ask "Which one?". [selectedFamily] is
 * highlighted with a thicker line and a ring (not colour alone) and brought into view when
 * it changes and is hidden; [draft] is drawn dashed with a "Draft" tag, never as saved.
 */
@Composable
internal fun TreeCanvas(
    layout: TreeLayout,
    people: Map<String, PersonDto>,
    viewer: Viewer,
    selectedId: String?,
    rootId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    config: LayoutConfig = LayoutConfig(),
    viewport: TreeViewport = remember { TreeViewport() },
    labels: FamilyLabels = FamilyLabels(emptyMap()),
    selectedFamily: CanvasTarget? = null,
    onTarget: (CanvasTarget?) -> Unit = {},
    draft: DraftDrawing? = null,
    connect: ConnectHandles? = null,
    /** FT-133: the dates each visible card shows ([com.moxietech.family_tree.state.CardDates]); empty while hidden. */
    cardDates: Map<String, LifeFacts> = emptyMap(),
) {
    val zoom = viewport.zoom
    val index = remember(layout, config) { TreeHitIndex(layout, config) }
    var choices by remember(layout) { mutableStateOf<Choices?>(null) }
    var drag by remember(layout) { mutableStateOf<Drag?>(null) }
    // Handles go away when a flow opens or editing isn't allowed: a drag in progress ends with nothing.
    LaunchedEffect(connect == null) { if (connect == null) drag = null }
    // While dragging, the target under the pointer is outlined (never the source itself).
    val dropTarget = drag?.let { d ->
        (index.at(d.toX, d.toY, zoom) as? CanvasHit.Single)?.target?.takeIf { it != CanvasTarget.Person(d.source) }
    }
    val focusRequesters = remember(layout) { mutableMapOf<String, FocusRequester>() }
    LaunchedEffect(viewport.returnFocusTo, layout) {
        val id = viewport.returnFocusTo ?: return@LaunchedEffect
        // A card no longer drawn (another view, a removed person) takes nothing.
        focusRequesters[id]?.let { runCatching { it.requestFocus() } }
        viewport.returnFocusTo = null
    }
    val privateLabel = stringResource(Res.string.private_person)
    // FT-147: every partnership's status from what this viewer sees (hidden partners withhold it).
    val familyLabels = remember(labels, people) {
        FamilyLabels(labels.unions, labels.unions.mapValues { PartnershipStatuses.of(it.value, people) })
    }
    val nameOf: (String) -> String = { id -> people[id]?.let(viewer::displayName) ?: privateLabel }
    val density = LocalDensity.current
    // FT-129 (PR #48 review): a wider canvas (the side panel hidden) clamps the scroll offset;
    // the offset the user chose comes back when the canvas narrows again. A zoom starts afresh.
    LaunchedEffect(viewport, zoom) {
        if (viewport.offsetZoom != zoom) {
            viewport.offsetZoom = zoom
            viewport.wantedOffset.fill(-1)
        }
        launch { viewport.horizontal.holdOffsetAcrossResizes(viewport.wantedOffset, 0) }
        launch { viewport.vertical.holdOffsetAcrossResizes(viewport.wantedOffset, 1) }
    }
    BringIntoView(layout, selectedFamily, viewport, config)
    Box(
        modifier
            .border(BorderStroke(1.dp, Palette.border), RoundedCornerShape(16.dp))
            .background(Palette.surface, RoundedCornerShape(16.dp))
            .pinchToZoom(current = { viewport.zoom }, onZoom = { viewport.zoom = it }),
    ) {
        Box(Modifier.fillMaxSize().verticalScroll(viewport.vertical).horizontalScroll(viewport.horizontal)) {
            Box(
                Modifier.scaled(layout.width, layout.height, zoom)
                    .pointerInput(index) {
                        // Taps that no card or target took: inside the scaled content, so already in layout units (dp).
                        detectTapGestures { offset ->
                            val x = with(density) { offset.x.toDp().value }
                            val y = with(density) { offset.y.toDp().value }
                            when (val hit = index.at(x, y, viewport.zoom)) {
                                CanvasHit.None -> onTarget(null)
                                is CanvasHit.Single -> onTarget(hit.target)
                                is CanvasHit.Ambiguous -> choices = Choices(x, y, hit.targets, onTarget)
                            }
                        }
                    },
            ) {
                val highlighted = remember(layout, selectedFamily, dropTarget) {
                    highlightedSegments(layout, selectedFamily) + highlightedSegments(layout, dropTarget)
                }
                Canvas(Modifier.size(layout.width.dp, layout.height.dp)) {
                    val stroke = 1.5.dp.toPx()
                    fun line(s: Segment, color: Color, width: Float, effect: PathEffect? = null) = drawLine(
                        color = color,
                        start = Offset(s.x1.dp.toPx(), s.y1.dp.toPx()),
                        end = Offset(s.x2.dp.toPx(), s.y2.dp.toPx()),
                        strokeWidth = width,
                        pathEffect = effect,
                    )
                    // FT-121 (contract §4): a non-biological child's line is dashed, and labelled below.
                    val dotted = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                    // FT-147: an ended partnership's line is round dots (unlike the 4/4 child dashes and the
                    // accent 8/6 draft dashes); a withheld one is a lighter solid line. Only the line
                    // between the partners: the drop and the children's bar are descent, never ended.
                    val dots = PathEffect.dashPathEffect(floatArrayOf(0.01f, ENDED_DOT_GAP.dp.toPx()))
                    layout.families.forEach { family ->
                        val status = familyLabels.statuses[family.unionId]
                        family.lines.forEach { segment ->
                            if (segment === family.partnerLine) {
                                when (status) {
                                    PartnershipStatus.ENDED -> drawLine(
                                        color = Palette.connector,
                                        start = Offset(segment.x1.dp.toPx(), segment.y1.dp.toPx()),
                                        end = Offset(segment.x2.dp.toPx(), segment.y2.dp.toPx()),
                                        strokeWidth = ENDED_DOT_SIZE.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect = dots,
                                    )
                                    PartnershipStatus.WITHHELD -> line(segment, Palette.connector.copy(alpha = WITHHELD_ALPHA), stroke)
                                    else -> line(segment, Palette.connector, stroke)
                                }
                            } else {
                                line(segment, Palette.connector, stroke)
                            }
                        }
                        family.children.forEach { link ->
                            line(link.line, Palette.connector, stroke, dotted.takeIf { isDashedChildLine(link.link) })
                        }
                    }
                    // FT-147 (PR #80 review): a selected or targeted ended partnership keeps its dots,
                    // larger and in the accent colour, so selection never makes it look current.
                    val endedLines = layout.families.filter { familyLabels.statuses[it.unionId] == PartnershipStatus.ENDED }
                        .mapNotNullTo(HashSet()) { it.partnerLine }
                    val highlightDots = PathEffect.dashPathEffect(floatArrayOf(0.01f, ENDED_HIGHLIGHT_DOT_GAP.dp.toPx()))
                    highlighted.forEach { segment ->
                        if (segment in endedLines) {
                            drawLine(
                                color = Palette.accent,
                                start = Offset(segment.x1.dp.toPx(), segment.y1.dp.toPx()),
                                end = Offset(segment.x2.dp.toPx(), segment.y2.dp.toPx()),
                                strokeWidth = ENDED_HIGHLIGHT_DOT_SIZE.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = highlightDots,
                            )
                        } else {
                            line(segment, Palette.accent, 4.dp.toPx())
                        }
                    }
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                    draft?.segments?.forEach { line(it, Palette.accent, 2.5.dp.toPx(), dashes) }
                    drag?.let { d -> line(Segment(d.fromX, d.fromY, d.toX, d.toY), Palette.accent, 2.5.dp.toPx(), dashes) }
                }
                layout.people.forEach { placed ->
                    val person = people[placed.personId] ?: return@forEach
                    key(placed.personId) {
                        val cardInteraction = remember { MutableInteractionSource() }
                        val handleInteraction = remember { MutableInteractionSource() }
                        val requester = remember { FocusRequester() }
                        focusRequesters[placed.personId] = requester
                        PersonCard(
                            person = person,
                            viewer = viewer,
                            selected = placed.personId == selectedId,
                            isRoot = placed.personId == rootId,
                            life = cardDates[placed.personId],
                            onClick = { onSelect(placed.personId) },
                            modifier = Modifier.offset(placed.x.dp, placed.y.dp)
                                .size(config.cardWidth.dp, config.cardHeight.dp)
                                .focusRequester(requester),
                            interaction = cardInteraction,
                            dropTarget = dropTarget == CanvasTarget.Person(placed.personId),
                        )
                        // FT-116: the handle follows its card in the focus order. Private
                        // placeholders get none, like every other relationship action.
                        if (connect != null && !person.redacted) {
                            val cardHovered by cardInteraction.collectIsHoveredAsState()
                            val cardFocused by cardInteraction.collectIsFocusedAsState()
                            val handleHovered by handleInteraction.collectIsHoveredAsState()
                            val handleFocused by handleInteraction.collectIsFocusedAsState()
                            val shown = placed.personId == selectedId || cardHovered || cardFocused || handleHovered ||
                                handleFocused || drag?.source == placed.personId
                            if (shown) {
                                ConnectHandle(
                                    placed = placed,
                                    name = nameOf(placed.personId),
                                    config = config,
                                    interaction = handleInteraction,
                                    onOpen = { connect.open(placed.personId) },
                                    onDrag = { x, y ->
                                        val from = handleCenter(placed, config)
                                        drag = Drag(placed.personId, from.first, from.second, x, y)
                                    },
                                    onEnd = {
                                        val ended = drag
                                        drag = null
                                        if (ended != null) {
                                            when (val hit = index.at(ended.toX, ended.toY, viewport.zoom)) {
                                                CanvasHit.None -> connect.drop(ended.source, null)
                                                is CanvasHit.Single -> if (hit.target != CanvasTarget.Person(ended.source)) connect.drop(ended.source, hit.target)
                                                is CanvasHit.Ambiguous -> choices = Choices(ended.toX, ended.toY, hit.targets) { connect.drop(ended.source, it) }
                                            }
                                        }
                                    },
                                    onCancel = { drag = null },
                                )
                            }
                        }
                    }
                }
                remember(layout) { childLineLabels(layout) }.forEach { ChildLineLabel(it, nameOf) }
                layout.families.forEach { family ->
                    family.children.forEach { link ->
                        ChildLinkTarget(link, familyLabels, nameOf, selected = selectedFamily == CanvasTarget.ChildLink(link.unionId, link.childId), onTarget)
                    }
                    FamilyDot(family, familyLabels, nameOf, selected = selectedFamily == CanvasTarget.Family(family.unionId), onTarget)
                }
                draft?.takeIf { it.segments.isNotEmpty() }?.let { DraftTag(it) }
                choices?.let { open ->
                    Box(Modifier.offset(open.x.dp, open.y.dp)) {
                        DropdownMenu(expanded = true, onDismissRequest = { choices = null }) {
                            Text(
                                stringResource(Res.string.which_family),
                                fontSize = 13.sp,
                                color = Palette.muted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                            open.targets.forEach { target ->
                                DropdownMenuItem(
                                    text = { Text(targetLabel(target, familyLabels, nameOf)) },
                                    onClick = {
                                        choices = null
                                        open.onPick(target)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (drag != null) {
            Text(
                stringResource(Res.string.connect_drag_hint),
                fontSize = 13.sp,
                color = Palette.accent,
                modifier = Modifier.align(Alignment.TopCenter).padding(12.dp)
                    .background(Palette.surface, RoundedCornerShape(8.dp))
                    .border(BorderStroke(1.dp, Palette.accent), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        ZoomControls(
            zoom = zoom,
            onZoom = { viewport.zoom = it },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

/** Overlapping targets at a tap or a drop, offered by name; [onPick] takes the one chosen. */
private class Choices(val x: Float, val y: Float, val targets: List<CanvasTarget>, val onPick: (CanvasTarget) -> Unit)

private const val HANDLE_DP = TreeHitIndex.TARGET_DP

/** FT-117: the handle's touch area, Android's minimum touch target, around its smaller circle. */
private const val HANDLE_TOUCH_DP = 48f
private const val HANDLE_CIRCLE_DP = 28f

/** FT-116: a handle's centre, on its card's top-right corner (clear of partners' and children's lines), in layout units. */
private fun handleCenter(placed: com.moxietech.family_tree.tree.PlacedPerson, config: LayoutConfig): Pair<Float, Float> =
    placed.x + config.cardWidth - HANDLE_DP to placed.y

/**
 * FT-116: a card's connection handle: a named button (click, Enter, Space or a screen reader
 * opens *Connect to…*) that is also dragged, reporting the pointer in layout units (the content
 * is scaled, so positions inside it already are). A drag takes the gesture from the scrolling.
 */
@Composable
private fun ConnectHandle(
    placed: com.moxietech.family_tree.tree.PlacedPerson,
    name: String,
    config: LayoutConfig,
    interaction: MutableInteractionSource,
    onOpen: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
) {
    val (cx, cy) = handleCenter(placed, config)
    val left = cx - HANDLE_TOUCH_DP / 2
    val top = cy - HANDLE_TOUCH_DP / 2
    val label = stringResource(Res.string.connect_handle_label, name)
    val density = LocalDensity.current
    Box(
        Modifier.offset(left.dp, top.dp)
            .size(HANDLE_TOUCH_DP.dp)
            .pointerInput(placed.personId) {
                detectDragGestures(
                    onDrag = { change, _ ->
                        change.consume()
                        val x = left + with(density) { change.position.x.toDp().value }
                        val y = top + with(density) { change.position.y.toDp().value }
                        onDrag(x, y)
                    },
                    onDragEnd = onEnd,
                    onDragCancel = onCancel,
                )
            }
            .hoverable(interaction)
            .semantics { contentDescription = label }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onOpen),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(HANDLE_CIRCLE_DP.dp)
                .indication(interaction, LocalIndication.current)
                .background(Palette.accent, CircleShape)
                .border(BorderStroke(2.dp, Palette.surface), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("+", color = Palette.surface, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

/** The segments of the highlighted family (all its lines and children's lines) or child's line. */
private fun highlightedSegments(layout: TreeLayout, target: CanvasTarget?): List<Segment> = when (target) {
    is CanvasTarget.Family -> layout.families.filter { it.unionId == target.unionId }.flatMap { f -> f.lines + f.children.map { it.line } }
    is CanvasTarget.ChildLink -> layout.families.flatMap { it.children }
        .filter { it.unionId == target.unionId && it.childId == target.childId }.map { it.line }
    else -> emptyList()
}

/**
 * FT-115: when the selected family changes (a tap, or the family a save recorded), it is
 * scrolled into view only if it is hidden; once it is on the layout, later reloads leave
 * the viewport alone. A new selection during the scroll restarts it for the new target.
 */
@Composable
private fun BringIntoView(layout: TreeLayout, selected: CanvasTarget?, viewport: TreeViewport, config: LayoutConfig) {
    var pending by remember { mutableStateOf<CanvasTarget?>(null) }
    LaunchedEffect(selected) { pending = selected }
    val density = LocalDensity.current
    LaunchedEffect(pending, layout) {
        val target = pending ?: return@LaunchedEffect
        val point = targetPoint(layout, target, config) ?: return@LaunchedEffect
        val zoom = viewport.zoom
        val x = with(density) { (point.first * zoom).dp.toPx() }.roundToInt()
        val y = with(density) { (point.second * zoom).dp.toPx() }.roundToInt()
        suspend fun reveal(scroll: ScrollState, at: Int) {
            // Before the canvas is measured there is nothing to scroll: wait for its size.
            val size = snapshotFlow { scroll.viewportSize }.first { it > 0 }
            if (at < scroll.value || at > scroll.value + size) scroll.animateScrollTo((at - size / 2).coerceIn(0, scroll.maxValue))
        }
        // Both axes together; the target is consumed only once both have finished, since
        // clearing it (a key of this effect) earlier would cancel the running animations.
        coroutineScope {
            launch { reveal(viewport.horizontal, x) }
            launch { reveal(viewport.vertical, y) }
        }
        pending = null
    }
}

/** Where a family (its dot) or a child's line (its middle) is, in layout units. */
internal fun targetPoint(layout: TreeLayout, target: CanvasTarget, config: LayoutConfig = LayoutConfig()): Pair<Float, Float>? = when (target) {
    is CanvasTarget.Family -> layout.families.firstOrNull { it.unionId == target.unionId }?.let { it.junctionX to it.junctionY }
    is CanvasTarget.ChildLink -> layout.families.flatMap { it.children }
        .firstOrNull { it.unionId == target.unionId && it.childId == target.childId }
        ?.line?.let { (it.x1 + it.x2) / 2 to (it.y1 + it.y2) / 2 }
    is CanvasTarget.Person -> layout.people.firstOrNull { it.personId == target.personId }
        ?.let { it.x + config.cardWidth / 2 to it.y + config.cardHeight / 2 }
}

private val TARGET = TreeHitIndex.TARGET_DP.dp

/** A couple's dot: drawn small, focusable and tappable over a finger-sized area, named for screen readers. */
@Composable
private fun FamilyDot(
    family: PlacedFamily,
    labels: FamilyLabels,
    nameOf: (String) -> String,
    selected: Boolean,
    onTarget: (CanvasTarget?) -> Unit,
) {
    val description = familyLabel(family.unionId, family.partnerIds, labels, nameOf)
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.offset((family.junctionX - TreeHitIndex.TARGET_DP / 2).dp, (family.junctionY - TreeHitIndex.TARGET_DP / 2).dp)
            .size(TARGET)
            .keyboardTarget(description, selected, onFocus = { focused = it }) { onTarget(CanvasTarget.Family(family.unionId)) },
        contentAlignment = Alignment.Center,
    ) {
        if (focused) FocusRing()
        Canvas(Modifier.size(if (selected) 14.dp else 8.dp)) {
            drawCircle(Palette.surface)
            drawCircle(if (selected) Palette.accent else Palette.connector)
            if (selected) drawCircle(Palette.surface, radius = size.minDimension / 4)
        }
    }
}

/** A child's line: an invisible finger-sized target at its middle, named "Sofía: Adopted, family of Ana and Luis". */
@Composable
private fun ChildLinkTarget(
    link: PlacedChildLink,
    labels: FamilyLabels,
    nameOf: (String) -> String,
    selected: Boolean,
    onTarget: (CanvasTarget?) -> Unit,
) {
    val description = childLinkLabel(link.unionId, link.childId, link.link, labels, nameOf)
    val s = link.line
    val height = minOf(TreeHitIndex.TARGET_DP, kotlin.math.abs(s.y2 - s.y1))
    if (height <= 0f) return
    val midY = (s.y1 + s.y2) / 2
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.offset((s.x1 - TreeHitIndex.TARGET_DP / 2).dp, (midY - height / 2).dp)
            .size(TARGET, height.dp)
            .keyboardTarget(description, selected, onFocus = { focused = it }) { onTarget(CanvasTarget.ChildLink(link.unionId, link.childId)) },
    ) {
        if (focused) FocusRing()
    }
}

/**
 * A family or child's-line target for the keyboard and screen readers only: focusable,
 * activated with Enter or Space, and a named button with a click action. It takes no pointer
 * input, so a tap falls through to the canvas, where [TreeHitIndex] resolves it and
 * overlapping targets (a repeated partnership's dots, a child's lines from two families)
 * ask "Which one?" instead of the topmost one taking it. Focus picks one target, so the
 * keyboard and screen readers choose it directly by its name.
 */
private fun Modifier.keyboardTarget(
    description: String,
    selected: Boolean,
    onFocus: (Boolean) -> Unit,
    activate: () -> Unit,
): Modifier = this
    .semantics {
        contentDescription = description
        role = Role.Button
        this.selected = selected
        onClick { activate(); true }
    }
    .onFocusChanged { onFocus(it.isFocused) }
    .onKeyEvent { event ->
        val activates = event.type == KeyEventType.KeyUp &&
            (event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Spacebar)
        if (activates) activate()
        activates
    }
    .focusable()

/** The keyboard focus indicator of a family or child's-line target (it has no ripple). */
@Composable
private fun FocusRing() {
    Box(Modifier.fillMaxSize().border(BorderStroke(2.dp, Palette.accent), RoundedCornerShape(50)))
}

/**
 * FT-121 (contract §4): adopted, step and foster children's lines are dashed and labelled; birth
 * lines stay solid. FT-112/FT-142: a line is dashed when any parent's recorded relationship is
 * not biological; a line with only biological or unspecified relationships stays solid.
 */
internal fun isDashedChildLine(link: ChildLink): Boolean = link.parents.values.any { it != ChildRelation.BIRTH }

/**
 * One non-biological relationship in a child's line label: [parent] is named when the parents
 * of that family have different relationships recorded ("Step (Luis)"), and null when they all
 * share it ("Adopted").
 */
internal data class LineRelation(val relation: ChildRelation, val parent: String? = null)

/**
 * One label per child with non-biological lines: every line into a child ends at the same point
 * on its card, so the child's distinct relations are listed together ("Adopted · Foster", in the
 * order of the families) instead of one label per line painting over another (PR #67 review).
 * [x], [y]: the lines' end (the top centre of the child's card), in layout units.
 */
internal data class ChildLineLabelSpec(val childId: String, val x: Float, val y: Float, val relations: List<LineRelation>)

internal fun childLineLabels(layout: TreeLayout): List<ChildLineLabelSpec> =
    layout.families.flatMap { it.children }
        .filter { isDashedChildLine(it.link) }
        .groupBy { it.childId }
        .mapNotNull { (childId, links) ->
            val relations = links.flatMap { placed ->
                val link = placed.link
                val shared = link.sharedRelation?.takeIf { relation -> placed.parents.all { link.relationTo(it) == relation } }
                if (shared != null) {
                    listOf(LineRelation(shared))
                } else {
                    placed.parents.mapNotNull { parent -> link.relationTo(parent)?.takeIf { it != ChildRelation.BIRTH }?.let { LineRelation(it, parent) } }
                }
            }.distinct()
            val end = links.first().line
            relations.takeIf { it.isNotEmpty() }?.let { ChildLineLabelSpec(childId, end.x2, maxOf(end.y1, end.y2), it) }
        }

/**
 * The relations written beside a child's non-biological lines, just above the child's card, so
 * the dashes don't carry them alone. Screen readers already hear each in its line's own name.
 */
@Composable
private fun ChildLineLabel(label: ChildLineLabelSpec, nameOf: (String) -> String) {
    val names = label.relations.map { part ->
        val relation = stringResource(relationName(part.relation))
        part.parent?.let { stringResource(Res.string.relation_to_parent, relation, nameOf(it)) } ?: relation
    }
    Text(
        names.joinToString(" · "),
        fontSize = 11.sp,
        color = Palette.muted,
        maxLines = 1,
        modifier = Modifier
            .semantics { hideFromAccessibility() }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.place((label.x + 4f).dp.roundToPx(), (label.y - 2f).dp.roundToPx() - placeable.height)
                }
            }
            .background(Palette.surface, RoundedCornerShape(4.dp))
            .padding(horizontal = 3.dp),
    )
}

/** The "Draft" tag on a draft's dashed line: text, so the state doesn't rely on colour or dashes alone. */
@Composable
private fun DraftTag(drawing: DraftDrawing) {
    val text = stringResource(Res.string.draft_tag)
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = Palette.accent,
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    // Centred on the line's middle.
                    placeable.place(drawing.labelX.dp.roundToPx() - placeable.width / 2, drawing.labelY.dp.roundToPx() - placeable.height / 2)
                }
            }
            .background(Palette.surface, RoundedCornerShape(6.dp))
            .border(BorderStroke(1.dp, Palette.accent), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun familyLabel(unionId: String, partnerIds: List<String>, labels: FamilyLabels, nameOf: (String) -> String): String {
    val names = namesOf(partnerIds) { id -> id?.let(nameOf).orEmpty() }
    val union = labels.unions[unionId] ?: return names
    // FT-147: the status in words too, so it never relies on the line alone. An ending reason
    // already says "Ended: …"; an end date alone adds "Ended".
    val status = when (labels.statuses[unionId]) {
        PartnershipStatus.CURRENT -> stringResource(Res.string.partnership_current)
        PartnershipStatus.ENDED -> if (unionEndLabel(union.type, union.endReason) == null) stringResource(Res.string.union_ended) else null
        PartnershipStatus.WITHHELD -> stringResource(Res.string.partnership_withheld)
        null -> null
    }
    val detail = listOfNotNull(familyDetail(union), status).joinToString(" · ")
    return stringResource(Res.string.family_target_label, names, detail)
}

/**
 * FT-115: a child's line names its own relation to that family only, so a child with an
 * adoptive and a birth family is never described as having one type for both parents.
 */
@Composable
private fun childLinkLabel(unionId: String, childId: String, link: ChildLink, labels: FamilyLabels, nameOf: (String) -> String): String {
    val union = labels.unions[unionId]
    val partners = listOfNotNull(union?.partner1Id, union?.partner2Id)
    val parents = namesOf(partners) { id -> id?.let(nameOf).orEmpty() }
    val kind = parentRelationsLabel(partners, link) { id -> id?.let(nameOf).orEmpty() }
    return stringResource(Res.string.child_link_label, nameOf(childId), kind, parents)
}

@Composable
private fun targetLabel(target: CanvasTarget, labels: FamilyLabels, nameOf: (String) -> String): String = when (target) {
    is CanvasTarget.Person -> nameOf(target.personId)
    is CanvasTarget.Family -> familyLabel(target.unionId, labels.unions[target.unionId]?.let { listOfNotNull(it.partner1Id, it.partner2Id) }.orEmpty(), labels, nameOf)
    is CanvasTarget.ChildLink -> childLinkLabel(
        target.unionId,
        target.childId,
        labels.unions[target.unionId]?.children?.firstOrNull { it.childId == target.childId }?.let(ParentRelations::linkOf) ?: ChildLink(),
        labels,
        nameOf,
    )
}

/**
 * FT-020: two-finger pinch zooms between the smallest and largest zoom step. It looks at
 * events before the scroll containers inside (the initial pass) and consumes them only
 * while two or more fingers are down, so one finger still scrolls in both directions.
 */
private fun Modifier.pinchToZoom(current: () -> Float, onZoom: (Float) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val factor = event.calculateZoom()
                if (factor != 1f) onZoom(pinchedZoom(current(), factor))
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

/** The zoom after a pinch by [factor], kept within the zoom steps. */
internal fun pinchedZoom(zoom: Float, factor: Float): Float = (zoom * factor).coerceIn(ZOOM_STEPS.first(), ZOOM_STEPS.last())

/** Lays the content out at its natural size and draws it scaled, reporting the scaled size to scrolling. */
private fun Modifier.scaled(width: Float, height: Float, zoom: Float): Modifier = layout { measurable, _ ->
    val w = width.dp.roundToPx().coerceAtLeast(0)
    val h = height.dp.roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout((w * zoom).roundToInt(), (h * zoom).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = zoom
            scaleY = zoom
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

@Composable
private fun PersonCard(
    person: PersonDto,
    viewer: Viewer,
    selected: Boolean,
    isRoot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
    /** FT-116: the card a dragged connection would be dropped on (outlined thicker, and tinted). */
    dropTarget: Boolean = false,
    /** FT-133: the recorded life dates to show, or null (none, hidden from the viewer, or dates turned off). */
    life: LifeFacts? = null,
) {
    val name = viewer.displayName(person)
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (selected || isRoot || dropTarget) Palette.accent else Palette.border
    Column(
        modifier = modifier
            .background(if (dropTarget) Palette.noticeBackground else Palette.surface, shape)
            .border(BorderStroke(if (dropTarget) 3.dp else if (selected) 2.dp else 1.dp, borderColor), shape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(
            name ?: stringResource(Res.string.private_person),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // A private placeholder never shows dates, whatever was passed (FT-013).
        val dates = life?.takeIf { name != null && !person.redacted }?.let { cardDateLines(it) }
        if (dates != null) {
            CardDatesLine(dates)
        } else {
            Text(
                stringResource(
                    when {
                        name == null -> Res.string.private_detail
                        person.isLiving -> Res.string.living
                        else -> Res.string.deceased
                    },
                ),
                fontSize = 12.sp,
                color = Palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** FT-133: a card's date line in full and in years, and what a screen reader says. */
private class CardDateLines(val full: String, val years: String, val spoken: String)

/** Birth and death are labelled ("b." / "d."); a part with conflicting records says so instead of picking one. */
@Composable
private fun cardDateLines(life: LifeFacts): CardDateLines? {
    val births = life.born?.let { stringResource(Res.string.card_born, shownDate(it).orEmpty()) }
        ?: if (life.birthsDiffer) stringResource(Res.string.card_births_differ) else null
    val deaths = life.died?.let { stringResource(Res.string.card_died, shownDate(it).orEmpty()) }
        ?: if (life.deathsDiffer) stringResource(Res.string.card_deaths_differ) else null
    if (births == null && deaths == null) return null
    val birthYears = life.born?.let { stringResource(Res.string.card_born, shownYears(it).orEmpty()) } ?: births
    val deathYears = life.died?.let { stringResource(Res.string.card_died, shownYears(it).orEmpty()) } ?: deaths
    val spokenBirth = life.born?.let { stringResource(Res.string.card_born_spoken, shownDate(it).orEmpty()) }
        ?: if (life.birthsDiffer) stringResource(Res.string.life_births_differ) else null
    val spokenDeath = life.died?.let { stringResource(Res.string.card_died_spoken, shownDate(it).orEmpty()) }
        ?: if (life.deathsDiffer) stringResource(Res.string.life_deaths_differ) else null
    return CardDateLines(
        full = listOfNotNull(births, deaths).joinToString(CARD_DATE_SEPARATOR),
        years = listOfNotNull(birthYears, deathYears).joinToString(CARD_DATE_SEPARATOR),
        spoken = listOfNotNull(spokenBirth, spokenDeath).joinToString(". "),
    )
}

private const val CARD_DATE_SEPARATOR = "  ·  "

/**
 * FT-133: the full dates where they fit the card's width, otherwise the years (which keep
 * "about", "before" and ranges); still too long, it ends with an ellipsis. The card keeps its
 * size either way, so the layout and the viewport never move. Read aloud in words.
 */
@Composable
private fun CardDatesLine(lines: CardDateLines) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontSize = 12.sp)
    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = lines.spoken }) {
        val width = constraints.maxWidth
        val fits = remember(lines.full, width) {
            measurer.measure(lines.full, style, maxLines = 1, softWrap = false).size.width <= width
        }
        Text(
            if (fits) lines.full else lines.years,
            style = style,
            color = Palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ZoomControls(zoom: Float, onZoom: (Float) -> Unit, modifier: Modifier = Modifier) {
    val index = ZOOM_STEPS.indexOfFirst { it >= zoom }.let { if (it < 0) ZOOM_STEPS.lastIndex else it }
    val zoomIn = stringResource(Res.string.zoom_in)
    val zoomOut = stringResource(Res.string.zoom_out)
    val reset = stringResource(Res.string.zoom_reset)
    Column(
        modifier
            .background(Palette.surface, RoundedCornerShape(10.dp))
            .border(BorderStroke(1.dp, Palette.border), RoundedCornerShape(10.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextButton(
            onClick = { onZoom(ZOOM_STEPS[(index + 1).coerceAtMost(ZOOM_STEPS.lastIndex)]) },
            enabled = index < ZOOM_STEPS.lastIndex,
            modifier = Modifier.semantics { contentDescription = zoomIn },
        ) { Text("+", fontSize = 18.sp) }
        TextButton(
            onClick = { onZoom(ZOOM_STEPS[(index - 1).coerceAtLeast(0)]) },
            enabled = index > 0,
            modifier = Modifier.semantics { contentDescription = zoomOut },
        ) { Text("−", fontSize = 18.sp) }
        TextButton(
            onClick = { onZoom(1f) },
            enabled = zoom != 1f,
            modifier = Modifier.semantics { contentDescription = reset },
        ) { Text("${(zoom * 100).roundToInt()}%", fontSize = 12.sp) }
    }
}
