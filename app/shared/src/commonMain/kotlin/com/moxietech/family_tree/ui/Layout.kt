package com.moxietech.family_tree.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * FT-020: below this width (Material's compact window class, a phone in portrait) the
 * screens switch to their phone layouts: the selected person in a bottom sheet instead of
 * a side panel, single-column pages and tighter margins. Wider windows (tablets, desktop
 * and the web) keep the desktop-first layouts.
 */
internal val COMPACT_MAX_WIDTH: Dp = 600.dp

internal fun isCompactWidth(width: Dp): Boolean = width < COMPACT_MAX_WIDTH

/** Whether the window is phone-width ([isCompactWidth]); provided by [FamilyTreeApp]. */
internal val LocalCompact = staticCompositionLocalOf { false }

/** The outer margin of screens and panes: tighter on a phone. */
@Composable
internal fun screenPadding(): Dp = if (LocalCompact.current) 12.dp else 24.dp
