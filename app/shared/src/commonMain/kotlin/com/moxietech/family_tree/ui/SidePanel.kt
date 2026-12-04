package com.moxietech.family_tree.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.resume_editing
import family_tree.app.shared.generated.resources.resume_editing_hint
import family_tree.app.shared.generated.resources.sidebar_hidden
import family_tree.app.shared.generated.resources.sidebar_hide
import family_tree.app.shared.generated.resources.sidebar_show
import family_tree.app.shared.generated.resources.sidebar_shown
import org.jetbrains.compose.resources.stringResource

/**
 * FT-129: whether the keyboard focus should follow the side panel's next change. Only the
 * user's own *Hide panel*, *Show panel* and *Resume editing* move it (to the reopen control
 * after hiding, to *Hide panel* after showing); the panel opening for a flow or after Back
 * leaves the focus where FT-116 puts it.
 */
internal class SidePanelFocus {
    var pending by mutableStateOf(false)
}

/**
 * FT-129: the wider tree screen's canvas and its side panel. Hidden, the panel leaves a narrow
 * rail with *Show panel* and the canvas takes the width; the panel's [content] isn't composed
 * meanwhile, as everything it shows (the draft, its errors and step) lives in the controller.
 * The state is announced when the user changes it.
 */
@Composable
internal fun SidePanelLayout(
    collapsed: Boolean,
    width: Dp,
    focus: SidePanelFocus,
    onHide: () -> Unit,
    onShow: () -> Unit,
    canvas: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val hideRequester = remember { FocusRequester() }
    val showRequester = remember { FocusRequester() }
    val announce = LocalAnnouncer.current
    val hiddenText = stringResource(Res.string.sidebar_hidden)
    val shownText = stringResource(Res.string.sidebar_shown)
    LaunchedEffect(collapsed) {
        if (focus.pending) {
            focus.pending = false
            announce(if (collapsed) hiddenText else shownText)
            runCatching { (if (collapsed) showRequester else hideRequester).requestFocus() }
        }
    }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) { canvas() }
        VerticalDivider(color = Palette.border)
        if (collapsed) {
            val label = stringResource(Res.string.sidebar_show)
            Column(Modifier.fillMaxHeight().background(Palette.surface).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(
                    onClick = {
                        focus.pending = true
                        onShow()
                    },
                    modifier = Modifier.focusRequester(showRequester).semantics {
                        contentDescription = label
                        stateDescription = hiddenText
                    },
                ) { Text("‹") }
            }
        } else {
            Column(Modifier.width(width).fillMaxHeight().background(Palette.surface)) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            focus.pending = true
                            onHide()
                        },
                        modifier = Modifier.focusRequester(hideRequester).semantics { stateDescription = shownText },
                    ) { Text(stringResource(Res.string.sidebar_hide) + " ›") }
                }
                content(Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}

/** FT-129: shown above the canvas while a relationship draft waits in the hidden panel. */
@Composable
internal fun ResumeEditingBanner(focus: SidePanelFocus, onResume: () -> Unit) {
    val hint = stringResource(Res.string.resume_editing_hint)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = screenPadding()).padding(bottom = 12.dp)
            .background(Palette.noticeBackground, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp)
            .announced(hint),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(hint, color = Palette.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Button(onClick = {
            focus.pending = true
            onResume()
        }) { Text(stringResource(Res.string.resume_editing)) }
    }
}
