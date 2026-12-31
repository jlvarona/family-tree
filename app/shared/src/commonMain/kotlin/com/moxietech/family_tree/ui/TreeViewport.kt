package com.moxietech.family_tree.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.moxietech.family_tree.state.CanvasMove
import com.moxietech.family_tree.state.MoveEnd
import com.moxietech.family_tree.tree.Area
import com.moxietech.family_tree.tree.CanvasTarget
import com.moxietech.family_tree.tree.LayoutConfig
import com.moxietech.family_tree.tree.TreeLayout
import com.moxietech.family_tree.tree.TreeVisibility
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** FT-150: how much of the canvas's edge doesn't count as seeing the tree, in dp on screen. */
private const val VISIBLE_MARGIN_DP = 24f

/** FT-152: the empty space *Fit* leaves around the tree, in dp. */
private const val FIT_MARGIN_DP = 24f

/** FT-151: the space above and below a card, in dp, that counts as room for it over a phone's sheet. */
private const val CARD_MARGIN_DP = 8f

/** FT-155: how much of the tree beside the mini-map, in dp, counts as seeing it. */
private const val PANEL_GAP_DP = 8f

/** FT-151: how long the canvas takes to reach a person, however far. */
private const val MOVE_MILLIS = 450

/**
 * FT-115: the tree's zoom and scroll position, kept by the screen rather than the canvas, so
 * they survive the canvas leaving the screen (an editor pane over it) and a reload after a save.
 *
 * FT-150: the scrolled content is the scaled tree with [room] on every side, so offset
 * (`room.x`, `room.y`) shows the tree's top-left corner in the canvas's. Offsets are pixels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
internal class TreeViewport {
    var zoom by mutableStateOf(1f)
    val horizontal = ScrollState(0)
    val vertical = ScrollState(0)

    /** FT-116: the person whose card takes the keyboard focus next (the source of a flow that closed). */
    var returnFocusTo by mutableStateOf<String?>(null)

    /**
     * FT-129: the offset the user chose, while a smaller canvas (the side panel shown), a wider
     * one or a changed tree can't show it: it comes back once the canvas can. It counts only
     * while the canvas is still where [settle] put it instead ([shown]) and at the same zoom, so
     * a scroll since is the new choice, and so is the offset shown after a zoom. Kept with the
     * screen, so it outlasts the canvas leaving it (the activity, proposals, a merge, the
     * add-person form).
     */
    private class Held(val wanted: Offset, val shown: Offset)

    private var held: Held? = null
    private var settledZoom = 0f

    /** FT-150: the empty space around the tree, set as the canvas is measured. */
    internal var room by mutableStateOf(IntOffset.Zero)
        private set
    private var placed = false
    private var density by mutableStateOf(1f)
    private var visibility by mutableStateOf<TreeVisibility?>(null)

    /** FT-152: the corner the zoom controls take at the canvas's bottom right (px, with the gap beside them). */
    internal var controls by mutableStateOf(IntSize.Zero)

    /** FT-155: where the mini-map's panel is over the canvas (px in it), or null while there is none. */
    internal var panel by mutableStateOf<Rect?>(null)

    /** An offset waiting for the next measure, when the scroll range it belongs to is known. */
    private var requested: Offset? = null

    /** The last offset set here before rounding to pixels, so many small wheel steps don't drift. */
    private var precise: Offset? = null

    /** FT-151: a phone's selected-person sheet while it is open, and the canvas's top in the window (px). */
    internal var sheet by mutableStateOf<SheetState?>(null)
    internal var canvasTop = 0f

    /**
     * FT-151: in a short window the toolbar leaves the canvas no room above the sheet, so it gives
     * way ([givesWayTo]) until the sheet closes. Behind the sheet it can't be used anyway.
     */
    internal var toolbarAway by mutableStateOf(false)

    /** FT-151: the move to a person in progress. */
    internal var moving: Job? = null

    /** Stops a move to a person at once, where it is: the user took over. */
    internal fun stopMove() {
        moving?.cancel()
    }

    /** The offset shown, or the one about to be. */
    val offset: Offset
        get() = requested ?: shown().let { shown -> precise?.takeIf { near(it, shown) } ?: shown }

    private fun shown() = Offset(horizontal.value.toFloat(), vertical.value.toFloat())

    private fun near(a: Offset, b: Offset) = abs(a.x - b.x) <= 1f && abs(a.y - b.y) <= 1f

    /** Moves the canvas to [target], as far as part of the tree stays in view. */
    fun moveTo(target: Offset) {
        held = null
        if (requested != null) requested = target else apply(allowed(target))
    }

    /**
     * Zooms by [factor] within the limits, keeping what is at [point] (px in the canvas) there.
     * FT-152: or bringing it to [to], as a pinch's fingers move.
     */
    fun zoomAt(point: Offset, factor: Float, to: Offset = point) {
        val next = limitedZoom(zoom, factor, smallestZoom)
        if (next != zoom) changeZoom(next, point, to) else if (to != point) moveTo(offset + point - to)
    }

    /** FT-152: the zoom buttons and the reset: to [next], keeping the middle of the canvas in place. */
    fun zoomTo(next: Float) {
        val middle = Offset(horizontal.viewportSize / 2f, vertical.viewportSize / 2f)
        if (next != zoom) changeZoom(next, middle, middle)
    }

    private fun changeZoom(next: Float, point: Offset, to: Offset) {
        requested = anchoredOffset(offset, point, to, Offset(room.x.toFloat(), room.y.toFloat()), next / zoom)
        zoom = next
    }

    private fun fitted(): TreeVisibility.Fit? = visibility?.fit(
        width = horizontal.viewportSize / density,
        height = vertical.viewportSize / density,
        margin = FIT_MARGIN_DP,
        cornerWidth = controls.width / density,
        cornerHeight = controls.height / density,
    )

    /** FT-152: how far one can zoom out by hand: to 50%, or until the whole tree fits if that is less. */
    val smallestZoom: Float
        get() = minOf(ZOOM_STEPS.first(), fitted()?.zoom ?: 1f)

    /** FT-152: shows the whole drawn tree in the middle of the canvas, never above 100%. */
    fun fit() {
        val fit = fitted() ?: return
        val target = Offset(room.x.toFloat(), room.y.toFloat()) + Offset(fit.left, fit.top) * (fit.zoom * density)
        if (fit.zoom == zoom) return moveTo(target)
        requested = target
        zoom = fit.zoom
    }

    /** A point of the scrolled content (px) in the layout's units. */
    fun toLayoutUnits(point: Offset): Pair<Float, Float> =
        (point.x - room.x) / (zoom * density) to (point.y - room.y) / (zoom * density)

    internal val canvasSize: IntSize get() = IntSize(horizontal.viewportSize, vertical.viewportSize)

    /** FT-155: the part of the layout the canvas shows, in its units, or null before it is measured. */
    internal fun visibleArea(): Area? {
        if (horizontal.viewportSize == 0 || vertical.viewportSize == 0) return null
        val start = shown()
        val (left, top) = toLayoutUnits(start)
        val (right, bottom) = toLayoutUnits(start + Offset(horizontal.viewportSize.toFloat(), vertical.viewportSize.toFloat()))
        return Area(left, top, right, bottom)
    }

    /** FT-155: moves the canvas so that [point] (layout units) is in its middle, as far as part of the tree stays in view. */
    internal fun centerAt(point: Offset) =
        moveTo(Offset(room.x - horizontal.viewportSize / 2f, room.y - vertical.viewportSize / 2f) + point * (zoom * density))

    /**
     * Before the content is measured (which may clamp the scroll offsets): the room and the tree
     * it will have, and the offset wanted. The tree stays where it is on screen.
     */
    internal fun prepare(room: IntOffset, visibility: TreeVisibility, density: Float) {
        this.visibility = visibility
        this.density = density
        val moved = if (placed) room - this.room else room
        val wanted = requested ?: held?.takeIf { settledZoom == zoom && it.shown == shown() }?.wanted ?: offset
        requested = wanted + Offset(moved.x.toFloat(), moved.y.toFloat())
        this.room = room
        placed = true
    }

    /** After the content is measured, before it is placed: the offset wanted, as far as the canvas can show it. */
    internal fun settle() {
        val wanted = offset
        val target = allowed(wanted)
        requested = null
        if (!near(target, shown()) || precise != null) apply(target)
        held = if (zoom != settledZoom || near(target, wanted)) null else Held(wanted, shown())
        settledZoom = zoom
    }

    private fun apply(target: Offset) {
        horizontal.dispatchRawDelta((target.x.roundToInt() - horizontal.value).toFloat())
        vertical.dispatchRawDelta((target.y.roundToInt() - vertical.value).toFloat())
        precise = target
    }

    /** [target] within the scroll range, moved the shortest way that keeps part of the tree in view. */
    internal fun allowed(target: Offset): Offset {
        val width = horizontal.viewportSize
        val height = vertical.viewportSize
        fun inRange(o: Offset) = Offset(o.x.coerceIn(0f, horizontal.maxValue.toFloat()), o.y.coerceIn(0f, vertical.maxValue.toFloat()))
        val visibility = visibility
        if (width == 0 || height == 0 || visibility == null) return target
        val start = inRange(target)
        // FT-152: a tree in view as a whole is, however near the edge (*Fit* beside the zoom controls of a tiny canvas).
        val (firstX, firstY) = toLayoutUnits(start)
        val (lastX, lastY) = toLayoutUnits(start + Offset(width.toFloat(), height.toFloat()))
        if (visibility.isWhollyIn(firstX, firstY, lastX, lastY)) return start
        val marginX = minOf(VISIBLE_MARGIN_DP * density, width / 4f)
        val marginY = minOf(VISIBLE_MARGIN_DP * density, height / 4f)
        val (left, top) = toLayoutUnits(Offset(start.x + marginX, start.y + marginY))
        val (right, bottom) = toLayoutUnits(Offset(start.x + width - marginX, start.y + height - marginY))
        val (dx, dy) = visibility.moveIntoView(left, top, right, bottom)
        return if (dx == 0f && dy == 0f) start else inRange(start + Offset(dx, dy) * (zoom * density))
    }

    /**
     * FT-155: whether part of the tree is in view beside [panel], which stands in one of the left
     * corners: to its right, or over or under it.
     */
    internal fun showsTreeBeside(panel: Rect): Boolean {
        val visibility = visibility ?: return true
        val (width, height) = canvasSize
        val marginX = minOf(VISIBLE_MARGIN_DP * density, width / 4f)
        val marginY = minOf(VISIBLE_MARGIN_DP * density, height / 4f)
        val whole = Rect(marginX, marginY, width - marginX, height - marginY)
        val gap = PANEL_GAP_DP * density
        val free = listOf(
            whole.copy(left = maxOf(whole.left, panel.right + gap)),
            whole.copy(bottom = minOf(whole.bottom, panel.top - gap)),
            whole.copy(top = maxOf(whole.top, panel.bottom + gap)),
        )
        return free.any {
            if (it.width <= 0f || it.height <= 0f) return@any false
            val (left, top) = toLayoutUnits(shown() + it.topLeft)
            val (right, bottom) = toLayoutUnits(shown() + it.bottomRight)
            visibility.moveIntoView(left, top, right, bottom) == 0f to 0f
        }
    }

    /** From the canvas's top to the person sheet's (px; negative if the sheet starts above it), or null without one. */
    private fun aboveSheet(): Float? =
        // The sheet's offset is from the window's top. Pulled up over the whole canvas, it counts
        // as half way (the room is the window's size), where it goes back to.
        sheet?.takeIf { it.isVisible }?.let { maxOf(it.requireOffset(), room.y / 2f) - canvasTop }

    /** The height (px) of the canvas that the person sheet leaves visible. */
    private fun visibleHeight(): Float {
        val height = vertical.viewportSize.toFloat()
        return aboveSheet()?.takeIf { it > 0f }?.coerceAtMost(height) ?: height
    }

    /** Makes room above the sheet for a card [cardHeight] (layout units) high, if there isn't. */
    internal suspend fun makeRoom(cardHeight: Float) {
        val above = aboveSheet() ?: return
        if (toolbarAway || above >= (cardHeight * zoom + 2 * CARD_MARGIN_DP) * density) return
        toolbarAway = true
        // The next frame measures the canvas without the toolbar; the one after sees it.
        repeat(2) { withFrameNanos {} }
    }

    /**
     * FT-151: glides until [point] (layout units) is in the middle of the visible canvas, at
     * the current zoom. With [onlyIfHidden], only along the axes on which it is out of sight, or
     * that it takes to get it from behind the mini-map (FT-155). The
     * goal is worked out on every frame, so a zoom or a resize on the way still ends in the
     * middle. Both axes are held as one, so a touch on either stops both.
     */
    internal suspend fun glideTo(point: Offset, onlyIfHidden: Boolean) {
        fun place() = Offset(room.x.toFloat(), room.y.toFloat()) + point * (zoom * density)
        val from = place() - shown()
        var keepX = onlyIfHidden && from.x in 0f..horizontal.viewportSize.toFloat()
        val keepY = onlyIfHidden && from.y in 0f..visibleHeight()
        val panel = panel
        if (keepX && keepY && panel?.contains(from) != true) return
        // Its columns rather than its place, as the move may put it in the other corner. It never
        // reaches the middle of the canvas.
        if (panel != null && from.x < panel.right) keepX = false
        fun goal() = (place() - Offset(horizontal.viewportSize / 2f, visibleHeight() / 2f)).let {
            Offset(if (keepX) horizontal.value.toFloat() else it.x, if (keepY) vertical.value.toFloat() else it.y)
        }
        held = null
        horizontal.scroll {
            val sideways = this
            vertical.scroll {
                val away = shown() - goal()
                animate(1f, 0f, animationSpec = tween(MOVE_MILLIS)) { left, _ ->
                    val next = goal() + away * left
                    sideways.scrollBy((next.x.roundToInt() - horizontal.value).toFloat())
                    scrollBy((next.y.roundToInt() - vertical.value).toFloat())
                }
            }
        }
    }

    /** A zoom or place asked for waits for the next measure. */
    internal val isSettling: Boolean get() = requested != null

    internal fun isScrolling() = horizontal.isScrollInProgress || vertical.isScrollInProgress
}

/**
 * The offset that shows at [to] what [offset] showed at [point] (px in the canvas), once the tree,
 * which starts at [origin] in the scrolled content, is [ratio] times as large.
 */
internal fun anchoredOffset(offset: Offset, point: Offset, to: Offset, origin: Offset, ratio: Float): Offset =
    (offset + point - origin) * ratio + origin - to

/**
 * FT-150: measures the scrolled content with its new zoom, room or size and puts the canvas at
 * the matching offset in the same pass, so a zoom at the pointer never shows an in-between
 * frame. Every such change also ends with part of the tree in view, whatever caused it.
 */
internal fun Modifier.settled(viewport: TreeViewport, room: IntOffset, visibility: TreeVisibility, density: Float, zoom: Float): Modifier =
    layout { measurable, constraints ->
        // Scrolling only moves the content: reading the offsets here must not measure again.
        Snapshot.withoutReadObservation { viewport.prepare(room, visibility, density) }
        val placeable = measurable.measure(constraints)
        // [zoom] is only read so that every zoom measures again, also one that keeps the size.
        if (zoom > 0f) Snapshot.withoutReadObservation { viewport.settle() }
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/** FT-151: takes no height while the canvas needs it ([TreeViewport.toolbarAway]), keeping the content's state. */
internal fun Modifier.givesWayTo(viewport: TreeViewport): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    if (viewport.toolbarAway) layout(placeable.width, 0) {} else layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/**
 * FT-150: touch and other scrolling run freely, as before; if they end with nothing of the tree
 * in view (an empty corner of the room), the canvas moves back until part of it is.
 */
@Composable
internal fun KeepInView(viewport: TreeViewport, visibility: TreeVisibility) {
    LaunchedEffect(viewport, visibility) {
        snapshotFlow { if (viewport.isScrolling()) null else IntOffset(viewport.horizontal.value, viewport.vertical.value) }.collect { at ->
            // FT-152: a zoom just asked for isn't measured yet: [at] is still the old one's, and
            // [TreeViewport.settle] applies the same limit to the new one.
            if (at == null || viewport.isSettling) return@collect
            val target = viewport.allowed(Offset(at.x.toFloat(), at.y.toFloat()))
            val x = target.x.roundToInt()
            val y = target.y.roundToInt()
            // A new gesture cancels only the animations, not this watch.
            coroutineScope {
                if (abs(x - at.x) > 1) launch { viewport.horizontal.animateScrollTo(x) }
                if (abs(y - at.y) > 1) launch { viewport.vertical.animateScrollTo(y) }
            }
        }
    }
}

/**
 * FT-151: carries out [move] once this layout is on the canvas at its size (beside the side
 * panel, after a phone's sheet came to rest), then reports it with [onMoved], also when the
 * person isn't drawn here or the user stopped it. A layout that changes on the way starts it again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoveToPerson(
    move: CanvasMove?,
    layout: TreeLayout,
    config: LayoutConfig,
    viewport: TreeViewport,
    onMoved: (Long, MoveEnd) -> Unit,
) {
    LaunchedEffect(move?.id, layout) {
        if (move == null) return@LaunchedEffect
        val point = targetPoint(layout, CanvasTarget.Person(move.personId), config)
        var end = MoveEnd.NOT_DRAWN
        if (point != null) {
            // Its own job: a gesture cancels the move, not this effect, which then reports it.
            coroutineScope {
                val moving = launch {
                    // By the next frame the canvas is measured with this layout and its new size.
                    withFrameNanos {}
                    val center = move.kind != CanvasMove.Kind.REVEAL
                    // Pulled up to full height, the sheet hides whoever the canvas is asked to show.
                    viewport.sheet?.takeIf { it.currentValue == SheetValue.Expanded && it.hasPartiallyExpandedState }?.partialExpand()
                    snapshotFlow { viewport.sheet?.let { it.isVisible && it.currentValue == it.targetValue && !it.isAnimationRunning } != false }.first { it }
                    viewport.makeRoom(config.cardHeight)
                    viewport.glideTo(Offset(point.first, point.second), onlyIfHidden = !center)
                }
                viewport.moving = moving
                moving.join()
                end = if (moving.isCancelled) MoveEnd.STOPPED else MoveEnd.ARRIVED
            }
        }
        onMoved(move.id, end)
    }
}
