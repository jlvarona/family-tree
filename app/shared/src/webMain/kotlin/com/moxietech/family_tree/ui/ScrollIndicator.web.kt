package com.moxietech.family_tree.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** FT-130: the desktop and web scrollbar, so a long form shows that it scrolls. */
@Composable
internal actual fun VerticalScrollIndicator(state: ScrollState, modifier: Modifier) {
    VerticalScrollbar(rememberScrollbarAdapter(state), modifier)
}
