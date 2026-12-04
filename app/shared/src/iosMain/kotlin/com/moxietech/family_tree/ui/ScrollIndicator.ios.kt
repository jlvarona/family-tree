package com.moxietech.family_tree.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The phone apps show no scrollbar: their scrolling is the platform's own. */
@Composable
internal actual fun VerticalScrollIndicator(state: ScrollState, modifier: Modifier) = Unit
