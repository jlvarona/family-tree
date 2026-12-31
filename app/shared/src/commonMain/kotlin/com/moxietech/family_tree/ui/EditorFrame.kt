package com.moxietech.family_tree.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * FT-130: the relationship editor's frame, for every view (the form, search, a new person, the
 * discard question). The [header] (the heading, or ← Back) and the [footer] (Save and Cancel)
 * stay in place; the [body] between them scrolls on its own, with a visible scrollbar where the
 * platform draws one, so the actions are always reachable and never cover a field, the summary
 * or an error. The frame takes only the height it needs, up to what its container offers.
 */
@Composable
internal fun EditorFrame(
    header: @Composable ColumnScope.() -> Unit,
    footer: (@Composable FlowRowScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    reveal: RevealFirstMissing = remember { RevealFirstMissing() },
    body: @Composable ColumnScope.() -> Unit,
) {
    val padding = screenPadding()
    Surface(
        modifier = modifier.widthIn(max = 600.dp).fillMaxWidth(),
        color = Palette.surface,
        border = BorderStroke(1.dp, Palette.border),
        shape = MaterialTheme.shapes.large,
    ) {
        BoxWithConstraints {
            // Very little height (a short window, a large zoom): the heading scrolls with the
            // questions, so the actions keep their place rather than being squeezed out.
            val headerScrolls = maxHeight < SHORT_FRAME_HEIGHT
            val headerBlock: @Composable ColumnScope.() -> Unit = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { header() }
            }
            Column {
                if (!headerScrolls) {
                    Column(Modifier.fillMaxWidth().padding(start = padding, end = padding, top = padding, bottom = 12.dp)) { headerBlock() }
                }
                // Only as tall as its content, and no taller than what is left between header and footer.
                Box(Modifier.weight(1f, fill = false)) {
                    CompositionLocalProvider(LocalRevealFirstMissing provides reveal) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(scroll)
                                .padding(start = padding, end = padding, top = if (headerScrolls) padding else 0.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            if (headerScrolls) headerBlock()
                            body()
                        }
                    }
                    // As tall as the body shown, never stretching it (a fillMaxHeight here would push
                    // the footer to the bottom of the container).
                    Box(Modifier.matchParentSize()) { VerticalScrollIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight()) }
                }
                if (footer != null) {
                    HorizontalDivider(color = Palette.border)
                    // Wraps rather than pushing an action out of reach when the labels are long.
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = padding, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) { footer() }
                }
            }
        }
    }
}

/** FT-130: below this frame height the heading scrolls with the questions; the actions stay. */
internal val SHORT_FRAME_HEIGHT = 320.dp

/**
 * FT-130: a scrollbar beside [state]'s content where the platform draws one (desktop and the
 * web); the phone apps keep their own scrolling and show none.
 */
@Composable
internal expect fun VerticalScrollIndicator(state: ScrollState, modifier: Modifier)

/**
 * FT-130: after a Save refused for missing answers, the first question still missing scrolls
 * into view. [request] is called by Save; the first marked question composed claims it.
 */
internal class RevealFirstMissing {
    var attempt by mutableIntStateOf(0)
        private set
    internal var claimed = 0

    fun request() {
        attempt++
    }
}

private val LocalRevealFirstMissing = compositionLocalOf<RevealFirstMissing?> { null }

/** FT-130: brings this question into view when it is the first one still [missing] after Save. */
@Composable
internal fun Modifier.revealWhenMissing(missing: Boolean): Modifier {
    val reveal = LocalRevealFirstMissing.current ?: return this
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(reveal.attempt, missing) {
        if (missing && reveal.attempt > reveal.claimed) {
            reveal.claimed = reveal.attempt
            requester.bringIntoView()
        }
    }
    return bringIntoViewRequester(requester)
}

/** FT-130: brings this message into view each time [key] changes to something shown (an error, a problem). */
@Composable
internal fun Modifier.revealOnChange(key: Any?): Modifier {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        // Something that has just appeared has no place to scroll to until it has been laid out.
        withFrameNanos { }
        requester.bringIntoView()
    }
    return bringIntoViewRequester(requester)
}
