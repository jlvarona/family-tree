package com.moxietech.family_tree.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerIcon

/** iPadOS draws its own round pointer. */
internal actual val grabCursor: PointerIcon = PointerIcon.Default
internal actual val grabbingCursor: PointerIcon = PointerIcon.Default

/** iOS reports points. */
internal actual fun wheelDistance(event: PointerEvent): Offset = event.reportedScroll()
