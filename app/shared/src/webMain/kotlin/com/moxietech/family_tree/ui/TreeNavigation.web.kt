package com.moxietech.family_tree.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.dom.domEventOrNull
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.fromKeyword
import org.w3c.dom.events.WheelEvent

@OptIn(ExperimentalComposeUiApi::class)
internal actual val grabCursor: PointerIcon = PointerIcon.fromKeyword("grab")

@OptIn(ExperimentalComposeUiApi::class)
internal actual val grabbingCursor: PointerIcon = PointerIcon.fromKeyword("grabbing")

/** The browser reports CSS pixels, or lines or pages in some browsers and settings. */
internal actual fun wheelDistance(event: PointerEvent): Offset =
    event.reportedScroll() * wheelUnit((event.domEventOrNull as? WheelEvent)?.deltaMode ?: WheelEvent.DOM_DELTA_PIXEL)

/** CSS pixels in one unit of the wheel event's `deltaMode`. */
internal fun wheelUnit(deltaMode: Int): Float = when (deltaMode) {
    WheelEvent.DOM_DELTA_LINE -> WHEEL_LINE_DP
    WheelEvent.DOM_DELTA_PAGE -> WHEEL_PAGE_DP
    else -> 1f
}

/** Three lines, what a notch usually scrolls, are about one notch in pixels. */
private const val WHEEL_LINE_DP = 33f
private const val WHEEL_PAGE_DP = 600f
