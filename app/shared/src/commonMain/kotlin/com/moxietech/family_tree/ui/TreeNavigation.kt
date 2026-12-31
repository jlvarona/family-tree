package com.moxietech.family_tree.ui

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.exp

/** FT-150: the cursor over canvas that can be dragged, and while it is. */
internal expect val grabCursor: PointerIcon
internal expect val grabbingCursor: PointerIcon

/**
 * FT-150: how far a wheel event scrolls, in dp (positive down and right), whatever unit the
 * platform reports: about 100 for one notch of a mouse wheel, a few for a trackpad's step.
 */
internal expect fun wheelDistance(event: PointerEvent): Offset

/** For platforms that count notches. */
internal const val WHEEL_NOTCH_DP = 100f

/** The scroll the platform reported, added up over the event's pointers, in its own unit. */
internal fun PointerEvent.reportedScroll(): Offset = changes.fold(Offset.Zero) { sum, change -> sum + change.scrollDelta }

/** A mouse moves this far before a press becomes a drag (Compose's own slop for a mouse is under a pixel). */
internal val DRAG_THRESHOLD = 4.dp

/** One 100 dp notch zooms by about 16%. */
private const val WHEEL_ZOOM_RATE = 0.0015f

/** The zoom factor of [distance] dp of wheel: down zooms out, and there and back gives 1. */
internal fun wheelZoomFactor(distance: Float): Float = exp(-distance * WHEEL_ZOOM_RATE)

/** Stops a scroll animation (a reveal or, FT-151, a centering) so it doesn't work against the mouse. */
internal fun TreeViewport.stopAnimations(scope: CoroutineScope) {
    stopMove()
    if (!isScrolling()) return
    scope.launch { horizontal.stopScroll(MutatePriority.UserInput) }
    scope.launch { vertical.stopScroll(MutatePriority.UserInput) }
}

/**
 * FT-150: the main mouse button pressed anywhere on the canvas (a card too) and dragged moves
 * the tree with the pointer. Until the threshold nothing is consumed, so a click still reaches
 * the card or target; after it everything is, so a drag selects nothing. A child that took the
 * drag first (a connection handle, FT-116) keeps it. Touch keeps the scrolling below.
 */
internal fun Modifier.mouseToPan(viewport: TreeViewport, scope: CoroutineScope, onPanning: (Boolean) -> Unit): Modifier = pointerInput(viewport) {
    val threshold = DRAG_THRESHOLD.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
        // The point of the tree pressed stays under the pointer: `offset + pointer` is constant.
        var grabbedAt = down.position
        var grabbedOffset = viewport.offset
        var zoom = viewport.zoom
        var panning = false
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed || !event.buttons.isPrimaryPressed) {
                    if (panning) change.consume()
                    break
                }
                // The wheel (consumed by [wheelToZoom]) may turn during a drag, which goes on from there.
                if (event.type == PointerEventType.Scroll) continue
                if (!panning) {
                    if (change.isConsumed) break
                    if ((change.position - down.position).getDistance() < threshold) continue
                    panning = true
                    onPanning(true)
                    viewport.stopMove()
                    if (viewport.isScrolling()) {
                        viewport.stopAnimations(scope)
                        grabbedOffset = viewport.offset
                        grabbedAt = change.position
                    }
                }
                if (viewport.zoom != zoom) {
                    zoom = viewport.zoom
                    grabbedAt = change.position
                    grabbedOffset = viewport.offset
                }
                viewport.moveTo(grabbedOffset + grabbedAt - change.position)
                change.consume()
            }
        } finally {
            if (panning) onPanning(false)
        }
    }
}

/**
 * FT-150: the wheel (and a trackpad's two-finger swipe, which arrives as wheel events) zooms at
 * the pointer; with Shift it moves the canvas sideways. Taken before the scroll containers and
 * always consumed, so neither the canvas nor the browser page scrolls or zooms with it.
 */
internal fun Modifier.wheelToZoom(viewport: TreeViewport, scope: CoroutineScope): Modifier = pointerInput(viewport) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type != PointerEventType.Scroll) continue
            val distance = wheelDistance(event)
            if (event.keyboardModifiers.isShiftPressed) {
                // Some platforms already turn a Shift+wheel sideways.
                val sideways = if (distance.x != 0f) distance.x else distance.y
                viewport.stopAnimations(scope)
                viewport.moveTo(viewport.offset + Offset(sideways.dp.toPx(), 0f))
            } else if (distance.y != 0f) {
                viewport.stopAnimations(scope)
                viewport.zoomAt(event.changes.first().position, wheelZoomFactor(distance.y))
            }
            event.changes.forEach { it.consume() }
        }
    }
}
