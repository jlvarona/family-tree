package com.moxietech.family_tree.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntOffset
import com.moxietech.family_tree.tree.TreeVisibility
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** FT-150: how much of the canvas's edge doesn't count as seeing the tree, in dp on screen. */
private const val VISIBLE_MARGIN_DP = 24f

/**
 * FT-115: the tree's zoom and scroll position, kept by the screen rather than the canvas, so
 * they survive the canvas leaving the screen (an editor pane over it) and a reload after a save.
 *
 * FT-150: the scrolled content is the scaled tree with [room] on every side, so offset
 * (`room.x`, `room.y`) shows the tree's top-left corner in the canvas's. Offsets are pixels.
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

    /** FT-150: the empty space around the tree, set as the canvas is measured. */
    internal var room = IntOffset.Zero
        private set
    private var placed = false
    private var density = 1f
    private var visibility: TreeVisibility? = null

    /** An offset waiting for the next measure, when the scroll range it belongs to is known. */
    private var requested: Offset? = null

    /** The last offset set here before rounding to pixels, so many small wheel steps don't drift. */
    private var precise: Offset? = null

    /** The offset shown, or the one about to be. */
    val offset: Offset
        get() = requested ?: shown().let { shown -> precise?.takeIf { near(it, shown) } ?: shown }

    private fun shown() = Offset(horizontal.value.toFloat(), vertical.value.toFloat())

    private fun near(a: Offset, b: Offset) = abs(a.x - b.x) <= 1f && abs(a.y - b.y) <= 1f

    /** Moves the canvas to [target], as far as part of the tree stays in view. */
    fun moveTo(target: Offset) {
        if (requested != null) requested = target else apply(allowed(target))
    }

    /** Zooms by [factor] within the limits, keeping what is at [point] (px in the canvas) there. */
    fun zoomAt(point: Offset, factor: Float) {
        val from = zoom
        val to = pinchedZoom(from, factor)
        if (to == from) return
        val origin = Offset(room.x.toFloat(), room.y.toFloat())
        requested = (offset + point - origin) * (to / from) + origin - point
        zoom = to
    }

    /** A point of the scrolled content (px) in the layout's units. */
    fun toLayoutUnits(point: Offset): Pair<Float, Float> =
        (point.x - room.x) / (zoom * density) to (point.y - room.y) / (zoom * density)

    /** Before the content is measured: the room and the tree it will have. The tree stays where it is. */
    internal fun prepare(room: IntOffset, visibility: TreeVisibility, density: Float) {
        this.visibility = visibility
        this.density = density
        val moved = if (placed) room - this.room else room
        if (moved != IntOffset.Zero) {
            val from = offset
            fun next(axis: Int, shown: Float, by: Int): Float {
                if (wantedOffset[axis] < 0) return shown + by
                wantedOffset[axis] = (wantedOffset[axis] + by).coerceAtLeast(0)
                return wantedOffset[axis].toFloat()
            }
            requested = Offset(next(0, from.x, moved.x), next(1, from.y, moved.y))
        }
        this.room = room
        placed = true
    }

    /** After the content is measured, before it is placed: the requested offset, in the new range. */
    internal fun settle() {
        val target = allowed(offset)
        requested = null
        if (!near(target, shown()) || precise != null) apply(target)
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
        val marginX = minOf(VISIBLE_MARGIN_DP * density, width / 4f)
        val marginY = minOf(VISIBLE_MARGIN_DP * density, height / 4f)
        val (left, top) = toLayoutUnits(Offset(start.x + marginX, start.y + marginY))
        val (right, bottom) = toLayoutUnits(Offset(start.x + width - marginX, start.y + height - marginY))
        val (dx, dy) = visibility.moveIntoView(left, top, right, bottom)
        return if (dx == 0f && dy == 0f) start else inRange(start + Offset(dx, dy) * (zoom * density))
    }

    internal fun isScrolling() = horizontal.isScrollInProgress || vertical.isScrollInProgress
}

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

/**
 * FT-150: touch and other scrolling run freely, as before; if they end with nothing of the tree
 * in view (an empty corner of the room), the canvas moves back until part of it is.
 */
@Composable
internal fun KeepInView(viewport: TreeViewport, visibility: TreeVisibility) {
    LaunchedEffect(viewport, visibility) {
        snapshotFlow { if (viewport.isScrolling()) null else IntOffset(viewport.horizontal.value, viewport.vertical.value) }.collect { at ->
            if (at == null) return@collect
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
