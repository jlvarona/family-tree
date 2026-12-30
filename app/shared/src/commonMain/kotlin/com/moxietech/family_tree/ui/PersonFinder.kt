package com.moxietech.family_tree.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.state.CardDates
import com.moxietech.family_tree.state.LifeFacts
import com.moxietech.family_tree.state.PersonSearch
import com.moxietech.family_tree.state.Viewer
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.account_close
import family_tree.app.shared.generated.resources.dismiss
import family_tree.app.shared.generated.resources.editor_no_matches
import family_tree.app.shared.generated.resources.find_person
import family_tree.app.shared.generated.resources.find_person_count
import family_tree.app.shared.generated.resources.outside_view
import family_tree.app.shared.generated.resources.show_in_whole_tree
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * FT-153: *Find person*, a panel over the tree screen: a name field and everyone who matches,
 * with their dates to tell namesakes apart. In the page rather than a popup, so the web's
 * accessibility tree follows it. One result is highlighted, and Enter takes it: the first match
 * once something is typed, then whichever the arrow keys move to or the Tab key focuses. The
 * arrows bring the keyboard focus back to the field, so typing goes on at any moment. Every
 * change of the highlight is announced, after typing together with how many were found.
 * Escape and Back close it through [com.moxietech.family_tree.state.FamilyTreeController.closeTopPane],
 * as does a press beside it. It opens [under] its button (a point in the window; the top of
 * the page when null, as on a phone, where the keyboard takes the rest).
 */
@Composable
internal fun PersonFinder(
    query: String,
    graph: TreeGraphDto,
    viewer: Viewer,
    under: Offset?,
    onQuery: (String) -> Unit,
    onFind: (String) -> Unit,
    onClose: () -> Unit,
) {
    val search = remember(graph) { PersonSearch(graph.people) }
    val results = remember(search, query) { search.find(query) }
    // Also while *Show dates* is off: here they tell people apart.
    val dates = remember(graph, viewer) { CardDates.of(graph, viewer) }
    val typed = query.isNotBlank()
    val field = remember { FocusRequester() }
    val list = rememberLazyListState()
    val announcer = LocalAnnouncer.current
    var highlighted by remember(query, results) { mutableStateOf(if (typed) 0 else -1) }
    // Whether the highlight moved since the last change of the text, whose count was then already said.
    var moved by remember(query, results) { mutableStateOf(false) }
    LaunchedEffect(Unit) { field.requestFocus() }
    LaunchedEffect(highlighted, results) {
        val row = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == highlighted }
        val info = list.layoutInfo
        // The highlighted row is brought fully into view, by as little as possible.
        when {
            highlighted <= 0 -> list.scrollToItem(0)
            row == null -> list.scrollToItem(highlighted)
        }
        val at = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == highlighted } ?: return@LaunchedEffect
        val below = at.offset + at.size - info.viewportEndOffset
        if (below > 0) list.scrollBy(below.toFloat()) else if (at.offset < 0) list.scrollBy(at.offset.toFloat())
    }
    val status = when {
        results.isEmpty() -> stringResource(Res.string.editor_no_matches)
        typed -> pluralStringResource(Res.plurals.find_person_count, results.size, results.size)
        else -> null
    }
    // One message, as a second one at the same moment would replace the first.
    val spoken = listOfNotNull(
        status?.takeUnless { moved },
        results.getOrNull(highlighted)?.let(Viewer::fullName),
        results.getOrNull(highlighted)?.let { dates[it.id] }?.let { cardDateLines(it) }?.spoken,
    ).joinToString(". ")
    // Also when it moves to a namesake without dates, who sounds the same.
    LaunchedEffect(spoken, highlighted) { if (spoken.isNotEmpty()) announcer(spoken) }

    fun move(by: Int) {
        if (results.isEmpty()) return
        highlighted = (highlighted + by).coerceIn(0, results.lastIndex)
        moved = true
        // From a result or Close reached with Tab, whose own Enter would do something else.
        field.requestFocus()
    }

    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        Box(Modifier.fillMaxSize().pointerInput(onClose) { detectTapGestures { onClose() } })
        Surface(
            Modifier.imePadding().then(under?.let { Modifier.below(it - origin) } ?: Modifier).padding(horizontal = screenPadding(), vertical = 8.dp).widthIn(max = 440.dp).fillMaxWidth()
                .onPreviewKeyEvent { event ->
                    val down = event.key == Key.DirectionDown
                    if (!down && event.key != Key.DirectionUp) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown) move(if (down) 1 else -1)
                    true
                },
            color = Palette.surface,
            border = BorderStroke(1.dp, Palette.border),
            shape = MaterialTheme.shapes.large,
            shadowElevation = 6.dp,
        ) {
            Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val name = stringResource(Res.string.find_person)
                    // The same message for the apps' screen readers, which read live regions themselves.
                    Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = spoken })
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQuery,
                        label = { Text(name) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        // Nothing typed and no arrow pressed: nobody was looked for yet.
                        keyboardActions = KeyboardActions(onSearch = { results.getOrNull(highlighted)?.let { onFind(it.id) } }),
                        modifier = Modifier.weight(1f).focusRequester(field).semantics { contentDescription = name },
                    )
                    TextButton(onClick = onClose) { Text(stringResource(Res.string.account_close)) }
                }
                status?.let { Text(it, color = Palette.muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                Box(Modifier.weight(1f, fill = false)) {
                    LazyColumn(state = list) {
                        itemsIndexed(results, key = { _, person -> person.id }) { index, person ->
                            ResultRow(
                                person,
                                dates[person.id],
                                highlighted = index == highlighted,
                                onFocus = {
                                    if (highlighted != index) {
                                        highlighted = index
                                        moved = true
                                    }
                                },
                                onClick = { onFind(person.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Placed with its top left corner at [point], moved left as far as it needs to fit. */
private fun Modifier.below(point: Offset) = layout { measurable, constraints ->
    val top = point.y.roundToInt().coerceIn(0, constraints.maxHeight)
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = constraints.maxHeight - top))
    layout(constraints.maxWidth, top + placeable.height) {
        placeable.place(point.x.roundToInt().coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0)), top)
    }
}

/** [highlighted]: what Enter takes. */
@Composable
private fun ResultRow(person: PersonDto, life: LifeFacts?, highlighted: Boolean, onFocus: () -> Unit, onClick: () -> Unit) {
    val dates = life?.let { cardDateLines(it) }
    Column(
        Modifier.fillMaxWidth()
            .background(if (highlighted) Palette.noticeBackground else Palette.surface)
            .then(if (highlighted) Modifier.border(2.dp, Palette.accent) else Modifier)
            .semantics { selected = highlighted }
            .onFocusChanged { if (it.isFocused) onFocus() }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(Viewer.fullName(person))
        dates?.let { Text(it.full, color = Palette.muted, fontSize = 13.sp, modifier = Modifier.semantics { contentDescription = it.spoken }) }
    }
}

/**
 * FT-153: someone found by name isn't in the view on screen, which never changes by itself.
 * [takesFocus]: the search, if opened again since, is closed. [covered]: the account menu or
 * Settings is open, which keeps the focus and gives it back to *Account*, not to this (FT-158).
 */
@Composable
internal fun OutsideViewNotice(name: String, takesFocus: Boolean, covered: Boolean, onShow: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val message = stringResource(Res.string.outside_view, name)
    val show = remember { FocusRequester() }
    // The panel that had the keyboard focus is gone: the way on takes it.
    val isCovered by rememberUpdatedState(covered)
    LaunchedEffect(name, takesFocus) { if (takesFocus && !isCovered) runCatching { show.requestFocus() } }
    Column(
        modifier.fillMaxWidth().background(Palette.noticeBackground, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(message, color = Palette.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.announced(message))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onShow, modifier = Modifier.focusRequester(show)) { Text(stringResource(Res.string.show_in_whole_tree)) }
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dismiss)) }
        }
    }
}
