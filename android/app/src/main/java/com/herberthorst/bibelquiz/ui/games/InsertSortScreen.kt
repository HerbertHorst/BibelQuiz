package com.herberthorst.bibelquiz.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.games.InsertSortUiState
import com.herberthorst.bibelquiz.games.InsertSortViewModel
import com.herberthorst.bibelquiz.ui.components.LocalShowScores
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Ein gerade gezogenes Buch; [pointer] in Root-Koordinaten. */
private data class DragState(val book: String, val pointer: Offset, val grab: Offset, val size: IntSize)

/** Wo das gezogene Buch landen würde: Index in der Liste ohne rotes Buch und Y der Einfügelinie. */
private data class DropTarget(val index: Int, val lineY: Float)

/**
 * "Bücher sortieren – bis fertig": Unten liegt das nächste Buch. Es wird in die
 * (scrollbare) Liste gezogen; eine Linie zeigt, wo es landet. Falsch = rot und
 * schütteln; dann woanders hinziehen oder unten antippen, damit es an die richtige
 * Stelle fliegt.
 */
@Composable
internal fun InsertSortBody(viewModel: InsertSortViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val showPosition by viewModel.showPosition.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val edge = with(density) { 72.dp.toPx() }
    val spacing = with(density) { 8.dp.toPx() }

    var origin by remember { mutableStateOf(Offset.Zero) }
    var listBounds by remember { mutableStateOf(Rect.Zero) }
    var drag by remember { mutableStateOf<DragState?>(null) }
    var target by remember { mutableStateOf<DropTarget?>(null) }

    fun updateTarget() {
        val d = drag ?: return
        target = dropTarget(d, state, listState, listBounds, spacing)
    }

    fun startDrag(book: String, coordinates: LayoutCoordinates?, local: Offset) {
        val pos = coordinates?.positionInRoot() ?: return
        drag = DragState(book, pos + local, local, coordinates.size)
        updateTarget()
        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    }

    fun moveDrag(amount: Offset) {
        drag = drag?.let { it.copy(pointer = it.pointer + amount) }
        updateTarget()
    }

    fun endDrag() {
        val t = target
        drag = null
        target = null
        if (t != null) {
            haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
            viewModel.drop(t.index)
        }
    }

    // Am oberen/unteren Rand der Liste automatisch weiterscrollen.
    val dragging = drag != null
    LaunchedEffect(dragging) {
        while (dragging) {
            val y = drag?.pointer?.y ?: break
            val speed = when {
                y < listBounds.top + edge -> -((listBounds.top + edge - y) / edge).coerceAtMost(1.5f) * 22f
                y in (listBounds.bottom - edge)..listBounds.bottom -> ((y - listBounds.bottom + edge) / edge) * 22f
                else -> 0f
            }
            if (speed != 0f) {
                listState.scrollBy(speed)
                updateTarget()
            }
            withFrameNanos { }
        }
    }

    // Nach "richtige Stelle zeigen" zum Buch scrollen.
    LaunchedEffect(state.eventId) {
        if (state.revealed) {
            val index = state.list.indexOf(state.lastPlaced)
            if (index >= 0) listState.animateScrollToItem((index - 2).coerceAtLeast(0))
        }
    }

    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            ProgressRow(state)
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.End) {
                FilterChip(
                    selected = showPosition,
                    onClick = { viewModel.setShowPosition(!showPosition) },
                    label = { Text("Hilfe: Bibel-Nr. zeigen") },
                    leadingIcon = if (showPosition) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    modifier = Modifier.testTag("positionHint"),
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .onGloballyPositioned { listBounds = it.boundsInRoot() }
                        .testTag("insertList"),
                ) {
                    item(key = "top") { Spacer(Modifier.height(0.dp)) }
                    items(state.list, key = { it }) { book ->
                        BookRow(
                            book = book,
                            number = state.list.indexOf(book) + 1,
                            // Die Nummer verrät die Lösung, daher nicht am roten Buch.
                            biblePosition = if (showPosition && book != state.wrongBook) BibleBooks.positionOf(book) else null,
                            wrong = book == state.wrongBook,
                            justPlaced = book == state.lastPlaced && state.wrongBook == null,
                            eventId = state.eventId,
                            hidden = drag?.book == book,
                            onDragStart = { coords, local -> startDrag(book, coords, local) },
                            onDrag = ::moveDrag,
                            onDragEnd = ::endDrag,
                            modifier = Modifier.animateItem(),
                        )
                    }
                    item(key = "bottom") { Spacer(Modifier.height(4.dp)) }
                }
                target?.let { t ->
                    InsertLine(y = t.lineY - listBounds.top)
                }
            }
            Tray(
                state = state,
                dragging = drag?.book == state.current && drag != null,
                onDragStart = { coords, local -> state.current?.let { startDrag(it, coords, local) } },
                onDrag = ::moveDrag,
                onDragEnd = ::endDrag,
                onReveal = viewModel::reveal,
                onRestart = viewModel::restart,
            )
        }

        // Das gezogene Buch schwebt als kleines Schild über dem Finger, damit es
        // wenig verdeckt und die Einfügelinie darunter sichtbar bleibt.
        drag?.let { d ->
            val p = d.pointer - origin
            val gap = with(density) { 16.dp.toPx() }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .testTag("dragBook")
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        layout(placeable.width, placeable.height) {
                            val x = (p.x - placeable.width / 2f).coerceIn(0f, (constraints.maxWidth - placeable.width).toFloat().coerceAtLeast(0f))
                            val above = p.y - placeable.height - gap
                            val y = if (above >= 0f) above else p.y + gap
                            placeable.place(x.roundToInt(), y.roundToInt())
                        }
                    },
            ) {
                Text(
                    d.book,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

private fun dropTarget(
    drag: DragState,
    state: InsertSortUiState,
    listState: LazyListState,
    bounds: Rect,
    spacing: Float,
): DropTarget? {
    val y = drag.pointer.y
    // Zurück auf die Ablage = abbrechen.
    if (y > bounds.bottom) return null
    val placed = state.placed
    val items = listState.layoutInfo.visibleItemsInfo.filter { it.key is String && it.key in placed && it.key != drag.book }
    if (items.isEmpty()) return DropTarget(0, bounds.top + spacing)
    val local = y - bounds.top
    val below = items.firstOrNull { it.offset + it.size / 2f > local }
    return if (below != null) {
        DropTarget(placed.indexOf(below.key as String), bounds.top + below.offset - spacing / 2)
    } else {
        val last = items.last()
        DropTarget(placed.indexOf(last.key as String) + 1, bounds.top + last.offset + last.size + spacing / 2)
    }
}

@Composable
private fun InsertLine(y: Float) {
    val color = MaterialTheme.colorScheme.secondary
    Row(
        Modifier
            .offset { IntOffset(0, y.roundToInt() - 6) }
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("insertLine"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).background(color, CircleShape))
        Box(Modifier.weight(1f).height(4.dp).background(color, RoundedCornerShape(2.dp)))
        Box(Modifier.size(12.dp).background(color, CircleShape))
    }
}

@Composable
private fun ProgressRow(state: InsertSortUiState) {
    val colors = LocalQuizColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Layers, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("${state.placedCount} / ${state.total} eingeordnet", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        if (!LocalShowScores.current) return@Row
        Icon(Icons.Rounded.Close, null, tint = colors.wrong, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("${state.mistakes} Fehler", style = MaterialTheme.typography.labelLarge)
        if (state.best >= 0) {
            Spacer(Modifier.width(14.dp))
            Icon(Icons.Rounded.EmojiEvents, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Bestwert ${state.best}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BookRow(
    book: String,
    number: Int,
    biblePosition: Int?,
    wrong: Boolean,
    justPlaced: Boolean,
    eventId: Int,
    hidden: Boolean,
    onDragStart: (LayoutCoordinates?, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalQuizColors.current
    val scheme = MaterialTheme.colorScheme
    val shake = remember { Animatable(0f) }
    var flash by remember { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(eventId) {
        if (wrong) {
            for (x in listOf(16f, -14f, 11f, -8f, 5f, -2f, 0f)) shake.animateTo(x, tween(45))
        } else if (justPlaced) {
            flash = true
            delay(900)
            flash = false
        }
    }
    val container by animateColorAsState(
        when {
            wrong -> colors.wrongContainer
            flash -> colors.correctContainer
            else -> scheme.surfaceContainerLowest
        },
        label = "row",
    )
    Surface(
        color = container,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (wrong) 2.dp else 1.dp, if (wrong) colors.wrong else scheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (hidden) 0.25f else 1f)
            .graphicsLayer { translationX = shake.value * density }
            .onGloballyPositioned { coords = it }
            .testTag("insertItem_$book")
            .then(
                if (wrong) {
                    Modifier.pointerInput(book) {
                        detectDragGestures(
                            onDragStart = { onDragStart(coords, it) },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd,
                        ) { change, amount ->
                            change.consume()
                            onDrag(amount)
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(number)
            Spacer(Modifier.width(12.dp))
            Text(
                book,
                style = MaterialTheme.typography.titleMedium,
                color = if (wrong) colors.onWrongContainer else scheme.onSurface,
                modifier = Modifier.weight(1f).padding(vertical = 13.dp),
            )
            if (biblePosition != null) {
                Surface(color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer, shape = CircleShape) {
                    Text(
                        "$biblePosition. Buch",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp).testTag("biblePosition"),
                    )
                }
            }
            if (wrong) {
                Icon(Icons.Rounded.DragIndicator, contentDescription = "Verschieben", tint = colors.wrong)
            }
        }
    }
}

@Composable
private fun BookCard(book: String, container: Color, border: Color, modifier: Modifier = Modifier) {
    Surface(
        color = container,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(2.dp, border),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            Text(
                book,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun Tray(
    state: InsertSortUiState,
    dragging: Boolean,
    onDragStart: (LayoutCoordinates?, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onReveal: () -> Unit,
    onRestart: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalQuizColors.current
    Surface(color = scheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                state.finished -> {
                    Text("Alle ${state.total} Bücher eingeordnet!", style = MaterialTheme.typography.titleLarge)
                    Text(
                        when {
                            !LocalShowScores.current -> "Gut gemacht!"
                            state.mistakes == 0 -> "Ohne einen einzigen Fehler."
                            else -> "${state.mistakes} Fehler unterwegs."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onRestart, modifier = Modifier.testTag("insertRestart")) { Text("Nochmal") }
                }
                state.wrongBook != null -> {
                    Text(
                        "Falsch! Ziehe das rote Buch woanders hin – oder:",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.wrong,
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = onReveal,
                        color = Color.Transparent,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(2.dp, colors.wrong.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().height(64.dp).testTag("revealButton"),
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoFixHigh, null, tint = colors.wrong)
                            Spacer(Modifier.width(8.dp))
                            Text("Hier tippen: an die richtige Stelle", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                state.current != null -> {
                    Text(
                        "Ziehe das Buch an die richtige Stelle",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    val book = state.current
                    BookCard(
                        book = book,
                        container = scheme.surfaceContainerLowest,
                        border = scheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .alpha(if (dragging) 0f else 1f)
                            .onGloballyPositioned { coords = it }
                            .testTag("trayBook")
                            .pointerInput(book) {
                                detectDragGestures(
                                    onDragStart = { onDragStart(coords, it) },
                                    onDragEnd = onDragEnd,
                                    onDragCancel = onDragEnd,
                                ) { change, amount ->
                                    change.consume()
                                    onDrag(amount)
                                }
                            },
                    )
                }
            }
        }
    }
}
