package com.moxietech.family_tree.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerIcon

/** Seen only with a mouse connected. */
internal actual val grabCursor: PointerIcon = PointerIcon(android.view.PointerIcon.TYPE_GRAB)
internal actual val grabbingCursor: PointerIcon = PointerIcon(android.view.PointerIcon.TYPE_GRABBING)

/** Android counts notches. */
internal actual fun wheelDistance(event: PointerEvent): Offset = event.reportedScroll() * WHEEL_NOTCH_DP
