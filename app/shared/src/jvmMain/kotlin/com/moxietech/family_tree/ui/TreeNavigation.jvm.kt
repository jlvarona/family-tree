package com.moxietech.family_tree.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerIcon
import java.awt.Cursor

/** AWT has no grab hands: the hand and the move cursor stand in for them. */
internal actual val grabCursor: PointerIcon = PointerIcon.Hand
internal actual val grabbingCursor: PointerIcon = PointerIcon(Cursor(Cursor.MOVE_CURSOR))

/** AWT counts notches. */
internal actual fun wheelDistance(event: PointerEvent): Offset = event.reportedScroll() * WHEEL_NOTCH_DP
