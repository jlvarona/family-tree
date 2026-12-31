package com.moxietech.family_tree.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.moxietech.family_tree.tree.Area
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.MiniMapScale
import com.moxietech.family_tree.tree.PlacedPerson
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeVisibility
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.mini_map_hide
import family_tree.app.shared.generated.resources.mini_map_show
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.compose.resources.stringResource

/** FT-155: the map takes at most this, and at most a third of the canvas on either side. */
private val MAP_MAX_WIDTH = 220.dp
private val MAP_MAX_HEIGHT = 140.dp

/** Where a third of the canvas is less than this, a map would be no help and there is none. */
private val MAP_LEAST_WIDTH = 96.dp
private val MAP_LEAST_HEIGHT = 56.dp

/** The space around the drawing on the map, where the marks at its edges also go. */
private val MAP_INSET = 6.dp

/** The map is never larger than this share of the tree at 100%. */
private const val MAP_LARGEST = 0.25f

/** The width its button needs, at the usual text size, in either language. */
private val BUTTON_ROOM = 128.dp

private val PANEL_MARGIN = 16.dp
private val SMALLEST_CARD = 2.dp
private val SMALLEST_MARK = 5.dp
private val SMALLEST_OUTLINE = 6.dp

/** FT-155: whether the mini-map is shown where it helps, and the user's choice about it. */
internal class MiniMapChoice(val shown: Boolean, val onChange: (Boolean) -> Unit)

/**
 * FT-155: the whole drawing, small, in the canvas's bottom left corner: a shape without a name per
 * person drawn (private people like everyone else), the selected person filled, a ring around the
 * root, and an outline of the visible part. A click centers the canvas there; a drag moves it.
 * Only the pointer uses it: screen readers skip it, as the keyboard and screen readers have the cards
 * and *Find person*. The button under it hides and shows it, and stays put, so it keeps the focus.
 *
 * Nothing is there while the whole tree is visible, or in a canvas with no room beside the zoom
 * controls. It moves to the top corner when it would hide all of the tree still in view, and goes
 * away if it would there too. A press on the map keeps it as it is until it ends, whatever the
 * canvas shows by then. The map is drawn from [layout] once; moving the canvas only draws the outline again.
 */
@Composable
internal fun MiniMap(
    layout: TreeLayout,
    drawn: (String) -> Boolean,
    selectedId: String?,
    rootId: String?,
    config: LayoutConfig,
    viewport: TreeViewport,
    visibility: TreeVisibility,
    scope: CoroutineScope,
    choice: MiniMapChoice,
    align: (Alignment) -> Modifier,
) {
    val bounds = visibility.bounds ?: return
    val density = LocalDensity.current
    // As last measured, so that its place can be decided also while it is away.
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    // Read in the composition itself, the offsets would compose this again on every step of a pan.
    val now by remember(viewport, bounds, density) {
        derivedStateOf {
            val useful = viewport.visibleArea()?.let { bounds !in it } == true
            val size = if (useful) density.mapSize(bounds, viewport.canvasSize, viewport.controls) else null
            size?.let { density.cornerFor(panelSize, viewport)?.let { corner -> MapPlace(it, corner) } }
        }
    }
    var pressed by remember(viewport, bounds) { mutableStateOf<MapPlace?>(null) }
    val place = pressed ?: now ?: return
    // The gestures outlast a change of place, and a press must hold the one on screen as it starts.
    val onScreen by rememberUpdatedState(place)
    val map = place.size
    DisposableEffect(viewport) { onDispose { viewport.panel = null } }
    val people = remember(layout, drawn) { layout.people.filter { drawn(it.personId) } }
    val shape = RoundedCornerShape(10.dp)
    Column(
        align(place.corner)
            .padding(PANEL_MARGIN)
            .onSizeChanged { panelSize = it }
            .onGloballyPositioned { viewport.panel = it.boundsInParent() }
            .widthIn(min = if (choice.shown) map.width else Dp.Unspecified, max = map.free)
            // One width for both, so no strip of canvas beside the smaller one takes a press.
            .width(IntrinsicSize.Max)
            .background(Palette.surface, shape)
            .border(BorderStroke(1.dp, Palette.border), shape),
    ) {
        if (choice.shown) {
            Box(Modifier.fillMaxWidth().height(map.height).clearAndSetSemantics { hideFromAccessibility() }.mapGestures(viewport, bounds, scope) { held -> pressed = if (held) onScreen else null }) {
                Spacer(Modifier.fillMaxSize().peopleShapes(people, bounds, selectedId, rootId, config))
                Spacer(Modifier.fillMaxSize().visibleOutline(viewport, bounds))
            }
        }
        val text = stringResource(if (choice.shown) Res.string.mini_map_hide else Res.string.mini_map_show)
        Box(Modifier.fillMaxWidth().height(ZOOM_BUTTON_TOUCH).padding(horizontal = 8.dp), propagateMinConstraints = true) {
            ZoomButton(text, text, 12.sp, enabled = true) { choice.onChange(!choice.shown) }
        }
    }
}

/** The map's size, and the width there is for it and its button beside the zoom controls. */
private data class MapSize(val width: Dp, val height: Dp, val free: Dp)

/** The map's size and the corner its panel is in. */
private data class MapPlace(val size: MapSize, val corner: Alignment)

/** The bottom left corner, or the top one if a panel of [panel] there hid all of the tree in view; null if both would. */
private fun Density.cornerFor(panel: IntSize, viewport: TreeViewport): Alignment? {
    val margin = PANEL_MARGIN.toPx()
    val bottom = Offset(margin, viewport.canvasSize.height - margin - panel.height)
    return when {
        panel == IntSize.Zero || viewport.showsTreeBeside(Rect(bottom, panel.toSize())) -> Alignment.BottomStart
        viewport.showsTreeBeside(Rect(Offset(margin, margin), panel.toSize())) -> Alignment.TopStart
        else -> null
    }
}

/** Null where the map and its button don't fit beside the zoom controls, or before the canvas is measured. */
private fun Density.mapSize(bounds: Area, canvas: IntSize, controls: IntSize): MapSize? {
    if (controls == IntSize.Zero) return null
    // The controls' size has their own margin. The middle of the canvas, where people are centered, stays clear.
    val free = minOf((canvas.width - controls.width).toDp(), canvas.width.toDp() / 2) - PANEL_MARGIN
    val maxWidth = minOf(MAP_MAX_WIDTH, canvas.width.toDp() / 3, free)
    val maxHeight = minOf(MAP_MAX_HEIGHT, canvas.height.toDp() / 3)
    val fits = maxWidth >= MAP_LEAST_WIDTH && maxHeight >= MAP_LEAST_HEIGHT && free >= BUTTON_ROOM * fontScale &&
        maxHeight + ZOOM_BUTTON_TOUCH + PANEL_MARGIN * 2 <= canvas.height.toDp()
    if (!fits) return null
    val (width, height) = MiniMapScale.size(bounds, maxWidth.value, maxHeight.value, MAP_LEAST_HEIGHT.value, MAP_INSET.value, MAP_LARGEST)
    return MapSize(width.dp, height.dp, free)
}

private fun Density.scaleOf(bounds: Area, size: Size) = MiniMapScale(bounds, size.width, size.height, MAP_INSET.toPx(), MAP_LARGEST * density)

private fun Area.toRect() = Rect(left, top, right, bottom)

/** The people, in a layer and a path of their own, so moving the canvas doesn't draw them one by one again. */
private fun Modifier.peopleShapes(people: List<PlacedPerson>, bounds: Area, selectedId: String?, rootId: String?, config: LayoutConfig): Modifier =
    graphicsLayer {}.drawWithCache {
        val scale = scaleOf(bounds, size)
        fun shapeOf(person: PlacedPerson, smallest: Float) =
            scale.shape(Area(person.x, person.y, person.x + config.cardWidth, person.y + config.cardHeight), smallest).toRect()
        val everyone = Path().apply { people.forEach { addRect(shapeOf(it, SMALLEST_CARD.toPx())) } }
        val selected = people.firstOrNull { it.personId == selectedId }?.let { shapeOf(it, SMALLEST_MARK.toPx()) }
        val root = people.firstOrNull { it.personId == rootId }?.let { shapeOf(it, SMALLEST_MARK.toPx()).inflate(2.dp.toPx()) }
        onDrawBehind {
            drawPath(everyone, Palette.connector)
            selected?.let { drawRect(Palette.accent, it.topLeft, it.size) }
            root?.let { drawRect(Palette.accent, it.topLeft, it.size, style = Stroke(1.5.dp.toPx())) }
        }
    }

private fun Modifier.visibleOutline(viewport: TreeViewport, bounds: Area): Modifier = drawBehind {
    val visible = viewport.visibleArea() ?: return@drawBehind
    val line = 1.5.dp.toPx()
    val outline = scaleOf(bounds, size).outline(visible, SMALLEST_OUTLINE.toPx()).toRect().deflate(line / 2)
    drawRect(Palette.accent, outline.topLeft, outline.size, alpha = 0.08f)
    drawRect(Palette.accent, outline.topLeft, outline.size, style = Stroke(line))
}

/**
 * A press that doesn't move centers the canvas on that point when it ends. A drag that starts in
 * the outline takes it along from where it was grabbed; one that starts elsewhere brings the
 * canvas to the pointer first. The visibility limit (FT-150) applies to both. [onHold] says when a
 * press starts and when it ends in any way.
 */
private fun Modifier.mapGestures(viewport: TreeViewport, bounds: Area, scope: CoroutineScope, onHold: (Boolean) -> Unit): Modifier = pointerInput(viewport, bounds) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val mouse = down.type == PointerType.Mouse
        if (mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
        down.consume()
        val scale = scaleOf(bounds, Size(size.width.toFloat(), size.height.toFloat()))
        fun treeAt(point: Offset) = scale.toTree(point.x, point.y).let { Offset(it.first, it.second) }
        val threshold = if (mouse) DRAG_THRESHOLD.toPx() else viewConfiguration.touchSlop
        var grabbed: Offset? = null
        onHold(true)
        try {
            while (true) {
                val event = awaitPointerEvent()
                // The wheel over the map zooms the canvas (`wheelToZoom`), also during a drag.
                if (event.type == PointerEventType.Scroll) continue
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                // A second finger made it a pinch.
                if (change.isConsumed) break
                val ended = !change.pressed || (mouse && !event.buttons.isPrimaryPressed)
                change.consume()
                if (ended) {
                    if (grabbed == null) {
                        viewport.stopAnimations(scope)
                        viewport.centerAt(treeAt(change.position))
                    }
                    break
                }
                if (grabbed == null) {
                    if ((change.position - down.position).getDistance() < threshold) continue
                    viewport.stopAnimations(scope)
                    val at = treeAt(down.position)
                    grabbed = viewport.visibleArea()
                        ?.takeIf { scale.outline(it, SMALLEST_OUTLINE.toPx()).toRect().contains(down.position) }
                        ?.let { Offset((it.left + it.right) / 2, (it.top + it.bottom) / 2) - at }
                        ?: Offset.Zero
                }
                viewport.centerAt(treeAt(change.position) + grabbed)
            }
        } finally {
            onHold(false)
        }
    }
}
