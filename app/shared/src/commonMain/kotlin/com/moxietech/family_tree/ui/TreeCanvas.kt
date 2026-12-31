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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.rememberCoroutineScope
import com.moxietech.family_tree.state.CanvasMove
import com.moxietech.family_tree.state.MoveEnd
import com.moxietech.family_tree.tree.TreeVisibility
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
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
import androidx.compose.ui.layout.Layout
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
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.TextUnit
import kotlinx.coroutines.CoroutineScope
import family_tree.app.shared.generated.resources.zoom_fit
import family_tree.app.shared.generated.resources.zoom_fit_label
import androidx.compose.foundation.layout.PaddingValues
import family_tree.app.shared.generated.resources.zoom_in
import family_tree.app.shared.generated.resources.zoom_out
import family_tree.app.shared.generated.resources.zoom_reset
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.relationships.ParentRelations
import family_tree.app.shared.generated.resources.relation_to_parent

/** FT-152: the gap between the zoom controls and the canvas's edges, and in a canvas too small for it. */
private val CONTROLS_MARGIN = 16.dp
private val CONTROLS_TIGHT_MARGIN = 4.dp

/** The smallest touch target. */
internal val ZOOM_BUTTON_TOUCH = 48.dp

/** The strip of the canvas the zoom controls leave to the tree, beside or above them, for *Fit*. */
private val TREE_RESERVE = 32.dp

/** FT-147: an ended partnership's dots: 3 dp round, 6 dp apart, so still dots at 50% (FT-152: larger below it). */
private const val ENDED_DOT_SIZE = 3f
private const val ENDED_DOT_GAP = 6f

/** FT-147: the same dots when the partnership is selected or a drop target: 5 dp, 8 dp apart. */
private const val ENDED_HIGHLIGHT_DOT_SIZE = 5f
private const val ENDED_HIGHLIGHT_DOT_GAP = 8f

/** FT-147: a partnership whose ending is withheld from the viewer is drawn lighter. */
private const val WITHHELD_ALPHA = 0.45f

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
 * top, scrollable in both directions, with zoom buttons as in the mockup. FT-150: a mouse drag
 * pans it and the wheel zooms at the pointer (`TreeNavigation.kt`). FT-152: *Fit* shows the whole
 * tree, with simpler cards below 50% (`TreeZoom.kt`).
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
    /** FT-151: the person to center or bring into view; [onMoved] once that is done, stopped or not possible. */
    move: CanvasMove? = null,
    onMoved: (Long, MoveEnd) -> Unit = { _, _ -> },
    /** FT-155: the mini-map and whether the user wants it; null where there is none (a phone). */
    miniMap: MiniMapChoice? = null,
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
    BringIntoView(layout, selectedFamily, viewport, config)
    // FT-150: a whole window on every side, so the scroll range never ends before the tree would
    // leave the view: only [TreeVisibility] limits a pan or moves the point the wheel zooms at.
    // The window rather than the canvas: hiding the side panel then never changes it (FT-129).
    val room = LocalWindowInfo.current.containerSize.let { IntOffset(it.width, it.height) }
    val visibility = remember(layout, config) { TreeVisibility(layout, config) }
    KeepInView(viewport, visibility)
    MoveToPerson(move, layout, config, viewport, onMoved)
    val scope = rememberCoroutineScope()
    var panning by remember { mutableStateOf(false) }
    Box(
        modifier
            .onGloballyPositioned { viewport.canvasTop = it.positionInWindow().y }
            // Always here, as a modifier added during a press wouldn't know the pointer is over it.
            .pointerHoverIcon(if (panning) grabbingCursor else PointerIcon.Default, overrideDescendants = panning)
            .border(BorderStroke(1.dp, Palette.border), RoundedCornerShape(16.dp))
            .background(Palette.surface, RoundedCornerShape(16.dp))
            .pinchToZoom(viewport, scope)
            .wheelToZoom(viewport, scope),
    ) {
        Box(
            Modifier.fillMaxSize()
                .mouseToPan(viewport, scope, onPanning = { panning = it })
                .settled(viewport, room, visibility, density.density, zoom)
                .verticalScroll(viewport.vertical).horizontalScroll(viewport.horizontal)
                .pointerHoverIcon(grabCursor)
                .pointerInput(index) {
                    // Taps that no card or target took, also in the room around the tree.
                    detectTapGestures { offset ->
                        val (x, y) = viewport.toLayoutUnits(offset)
                        when (val hit = index.at(x, y, viewport.zoom)) {
                            CanvasHit.None -> onTarget(null)
                            is CanvasHit.Single -> onTarget(hit.target)
                            is CanvasHit.Ambiguous -> choices = Choices(x, y, hit.targets, onTarget)
                        }
                    }
                },
        ) {
            Box(Modifier.scaled(layout.width, layout.height, zoom, room)) {
                val highlighted = remember(layout, selectedFamily, dropTarget) {
                    highlightedSegments(layout, selectedFamily) + highlightedSegments(layout, dropTarget)
                }
                // FT-152: far out, lines keep the thickness (and dots and dashes the size) they have at 50%.
                val boost = lineBoost(zoom)
                Canvas(Modifier.size(layout.width.dp, layout.height.dp)) {
                    val stroke = 1.5.dp.toPx() * boost
                    fun line(s: Segment, color: Color, width: Float, effect: PathEffect? = null) = drawLine(
                        color = color,
                        start = Offset(s.x1.dp.toPx(), s.y1.dp.toPx()),
                        end = Offset(s.x2.dp.toPx(), s.y2.dp.toPx()),
                        strokeWidth = width,
                        pathEffect = effect,
                    )
                    // FT-121 (contract §4): a non-biological child's line is dashed, and labelled below.
                    val dotted = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx() * boost, 4.dp.toPx() * boost))
                    // FT-147: an ended partnership's line is round dots (unlike the 4/4 child dashes and the
                    // accent 8/6 draft dashes); a withheld one is a lighter solid line. Only the line
                    // between the partners: the drop and the children's bar are descent, never ended.
                    val dots = PathEffect.dashPathEffect(floatArrayOf(0.01f, ENDED_DOT_GAP.dp.toPx() * boost))
                    layout.families.forEach { family ->
                        val status = familyLabels.statuses[family.unionId]
                        family.lines.forEach { segment ->
                            if (segment === family.partnerLine) {
                                when (status) {
                                    PartnershipStatus.ENDED -> drawLine(
                                        color = Palette.connector,
                                        start = Offset(segment.x1.dp.toPx(), segment.y1.dp.toPx()),
                                        end = Offset(segment.x2.dp.toPx(), segment.y2.dp.toPx()),
                                        strokeWidth = ENDED_DOT_SIZE.dp.toPx() * boost,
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
                            line(link.line, Palette.connector, stroke, dotted.takeIf { isDashedChildLine(link.drawn) })
                        }
                    }
                    // FT-147 (PR #80 review): a selected or targeted ended partnership keeps its dots,
                    // larger and in the accent colour, so selection never makes it look current.
                    val endedLines = layout.families.filter { familyLabels.statuses[it.unionId] == PartnershipStatus.ENDED }
                        .mapNotNullTo(HashSet()) { it.partnerLine }
                    val highlightDots = PathEffect.dashPathEffect(floatArrayOf(0.01f, ENDED_HIGHLIGHT_DOT_GAP.dp.toPx() * boost))
                    highlighted.forEach { segment ->
                        if (segment in endedLines) {
                            drawLine(
                                color = Palette.accent,
                                start = Offset(segment.x1.dp.toPx(), segment.y1.dp.toPx()),
                                end = Offset(segment.x2.dp.toPx(), segment.y2.dp.toPx()),
                                strokeWidth = ENDED_HIGHLIGHT_DOT_SIZE.dp.toPx() * boost,
                                cap = StrokeCap.Round,
                                pathEffect = highlightDots,
                            )
                        } else {
                            line(segment, Palette.accent, 4.dp.toPx() * boost)
                        }
                    }
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx() * boost, 6.dp.toPx() * boost))
                    draft?.segments?.forEach { line(it, Palette.accent, 2.5.dp.toPx() * boost, dashes) }
                    drag?.let { d -> line(Segment(d.fromX, d.fromY, d.toX, d.toY), Palette.accent, 2.5.dp.toPx() * boost, dashes) }
                }
                val detail = CardDetail.at(zoom)
                val nameSize = if (detail == CardDetail.NAME) nameSize(zoom) else 0f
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
                            detail = detail,
                            nameSize = nameSize,
                            borderBoost = boost,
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
        // FT-155: away while a connection is dragged, so what it is dropped on is always in sight.
        if (miniMap != null && drag == null) {
            MiniMap(layout, remember(people) { people::containsKey }, selectedId, rootId, config, viewport, visibility, scope, miniMap, Modifier.align(Alignment.BottomStart))
        }
        ZoomControls(
            viewport = viewport,
            onFit = {
                viewport.stopAnimations(scope)
                viewport.fit()
            },
            modifier = Modifier.align(Alignment.BottomEnd).onSizeChanged { viewport.controls = it },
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
            .pointerHoverIcon(PointerIcon.Default)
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
        suspend fun reveal(scroll: ScrollState, units: Float, room: () -> Int) {
            // Before the canvas is measured there is nothing to scroll (and no room yet): wait for its size.
            val size = snapshotFlow { scroll.viewportSize }.first { it > 0 }
            val at = room() + with(density) { (units * viewport.zoom).dp.toPx() }.roundToInt()
            if (at < scroll.value || at > scroll.value + size) scroll.animateScrollTo((at - size / 2).coerceIn(0, scroll.maxValue))
        }
        // Both axes together; the target is consumed only once both have finished, since
        // clearing it (a key of this effect) earlier would cancel the running animations.
        coroutineScope {
            launch { reveal(viewport.horizontal, point.first) { viewport.room.x } }
            launch { reveal(viewport.vertical, point.second) { viewport.room.y } }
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
        .filter { isDashedChildLine(it.drawn) }
        .groupBy { it.childId }
        .mapNotNull { (childId, links) ->
            val relations = links.flatMap { placed ->
                val link = placed.drawn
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
 * FT-020: two-finger pinch zooms within the limits. FT-152: what is between the fingers stays
 * between them, so they also move the canvas. It looks at
 * events before the scroll containers inside (the initial pass) and consumes them only
 * while two or more fingers are down, so one finger still scrolls in both directions.
 */
private fun Modifier.pinchToZoom(viewport: TreeViewport, scope: CoroutineScope): Modifier = pointerInput(viewport) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val from = event.calculateCentroid(useCurrent = false)
                val to = event.calculateCentroid(useCurrent = true)
                if (from.isSpecified && to.isSpecified) {
                    viewport.stopAnimations(scope)
                    viewport.zoomAt(from, event.calculateZoom(), to)
                }
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * Lays the content out at its natural size and draws it scaled, with [room] (px) on every side
 * (FT-150), reporting the scaled size and the room to scrolling.
 */
private fun Modifier.scaled(width: Float, height: Float, zoom: Float, room: IntOffset): Modifier = layout { measurable, _ ->
    val w = width.dp.roundToPx().coerceAtLeast(0)
    val h = height.dp.roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout((w * zoom).roundToInt() + 2 * room.x, (h * zoom).roundToInt() + 2 * room.y) {
        placeable.placeWithLayer(room.x, room.y) {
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
    /** FT-152: what fits at the canvas's zoom, the letters' size for [CardDetail.NAME] and how much thicker the border is. */
    detail: CardDetail = CardDetail.FULL,
    nameSize: Float = 0f,
    borderBoost: Float = 1f,
) {
    val name = viewer.displayName(person)
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (selected || isRoot || dropTarget) Palette.accent else Palette.border
    Column(
        modifier = modifier
            .background(if (dropTarget) Palette.noticeBackground else Palette.surface, shape)
            .border(BorderStroke(((if (dropTarget) 3.dp else if (selected) 2.dp else 1.dp) * borderBoost).coerceAtMost(MAX_BORDER), borderColor), shape)
            .hoverable(interaction)
            // FT-150: a card is pressed, so it doesn't show the canvas's grab hand.
            .pointerHoverIcon(PointerIcon.Default)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        val shownName = name ?: stringResource(Res.string.private_person)
        // A private placeholder never shows dates, whatever was passed (FT-013).
        val dates = life?.takeIf { name != null && !person.redacted }?.let { cardDateLines(it) }
        val status = stringResource(
            when {
                name == null -> Res.string.private_detail
                person.isLiving -> Res.string.living
                else -> Res.string.deceased
            },
        )
        if (detail != CardDetail.FULL) {
            // FT-152: what no longer fits is still read aloud, as at any zoom.
            if (detail == CardDetail.NAME) OverviewName(shownName, nameSize) else Box(Modifier.semantics { text = AnnotatedString(shownName) })
            Box(Modifier.semantics { if (dates != null) contentDescription = dates.spoken else text = AnnotatedString(status) })
            return@Column
        }
        Text(
            shownName,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (dates != null) {
            CardDatesLine(dates)
        } else {
            Text(
                status,
                fontSize = 12.sp,
                color = Palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** FT-152: at most a quarter of a card's height, so a very small card still shows its colour inside. */
private val MAX_BORDER = 16.dp

/** FT-152: only the name, in [size] letters, on as many lines as the card has room for. Larger system text can't push it out. */
@Composable
private fun OverviewName(name: String, size: Float) {
    val fontSize = with(LocalDensity.current) { minOf(size.sp.toDp(), 40.dp).toSp() }
    Text(
        name,
        fontSize = fontSize,
        lineHeight = fontSize * 1.2f,
        fontWeight = FontWeight.SemiBold,
        maxLines = if (size <= 20f) 2 else 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** FT-133: a card's date line in full and in years, and what a screen reader says. */
internal class CardDateLines(val full: String, val years: String, val spoken: String)

/** Birth and death are labelled ("b." / "d."); a part with conflicting records says so instead of picking one. */
@Composable
internal fun cardDateLines(life: LifeFacts): CardDateLines? {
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

/**
 * FT-152: every button but *Fit* keeps the middle of the canvas in place. One layout for every
 * arrangement ([arrangeControls]), so a button keeps the keyboard focus when it changes.
 */
@Composable
private fun ZoomControls(viewport: TreeViewport, onFit: () -> Unit, modifier: Modifier = Modifier) {
    val zoom = viewport.zoom
    // FT-150: the wheel leaves the zoom between two steps; each button goes to the next one its way.
    val larger = nextLarger(zoom)
    val smaller = nextSmaller(zoom, viewport.smallestZoom)
    val buttons: @Composable () -> Unit = {
        ZoomButton(stringResource(Res.string.zoom_in), "+", 18.sp, enabled = larger != null) { larger?.let(viewport::zoomTo) }
        ZoomButton(stringResource(Res.string.zoom_out), "−", 18.sp, enabled = smaller != null) { smaller?.let(viewport::zoomTo) }
        ZoomButton(stringResource(Res.string.zoom_reset), "${(zoom * 100).roundToInt().coerceAtLeast(1)}%", 12.sp, enabled = zoom != 1f) { viewport.zoomTo(1f) }
        ZoomButton(stringResource(Res.string.zoom_fit_label), stringResource(Res.string.zoom_fit), 12.sp, enabled = true, onClick = onFit)
    }
    Layout(
        content = {
            Box(Modifier.background(Palette.surface, RoundedCornerShape(10.dp)).border(BorderStroke(1.dp, Palette.border), RoundedCornerShape(10.dp)))
            buttons()
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val children = measurables.drop(1)
        val at = arrangeControls(
            width = constraints.maxWidth,
            height = constraints.maxHeight,
            count = children.size,
            buttonWidth = children.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) },
            buttonHeight = maxOf(ZOOM_BUTTON_TOUCH.roundToPx(), children.maxOf { it.maxIntrinsicHeight(Constraints.Infinity) }),
            margin = CONTROLS_MARGIN.roundToPx(),
            tightMargin = CONTROLS_TIGHT_MARGIN.roundToPx(),
            reserve = TREE_RESERVE.roundToPx(),
        )
        val frameWidth = at.cellWidth * at.columns
        val frameHeight = at.cellHeight * at.rows
        val frame = measurables.first().measure(Constraints.fixed(frameWidth, frameHeight))
        val placeables = children.map { it.measure(Constraints(maxWidth = at.cellWidth, maxHeight = at.cellHeight)) }
        layout(frameWidth + 2 * at.margin, frameHeight + 2 * at.margin) {
            frame.placeRelative(at.margin, at.margin)
            placeables.forEachIndexed { i, button ->
                button.placeRelative(
                    at.margin + i % at.columns * at.cellWidth + (at.cellWidth - button.width) / 2,
                    at.margin + i / at.columns * at.cellHeight + (at.cellHeight - button.height) / 2,
                )
            }
        }
    }
}

@Composable
internal fun ZoomButton(label: String, text: String, size: TextUnit, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label },
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        Text(text, fontSize = size, maxLines = 1, softWrap = false)
    }
}
