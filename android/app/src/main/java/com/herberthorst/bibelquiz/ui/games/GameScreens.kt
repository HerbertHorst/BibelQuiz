package com.herberthorst.bibelquiz.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import com.herberthorst.bibelquiz.games.RoundResult
import com.herberthorst.bibelquiz.games.SortViewModel
import com.herberthorst.bibelquiz.games.TestamentViewModel
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import com.herberthorst.bibelquiz.ui.components.StatPill
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun SortScreen(viewModel: SortViewModel, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        viewModel.move(from.index - 1, to.index - 1) // Index 0 ist die Kopfzeile
        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }
    val colors = LocalQuizColors.current
    val locked = state.result != null
    // Bei einer gewonnenen Runde zeigt count schon die nächste Stufe.
    val roundSize = state.books.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Bücher sortieren", onBack = onMenu) },
        bottomBar = {
            GameBottomBar(
                result = state.result,
                canCheck = true,
                nextCount = state.count,
                onCheck = viewModel::check,
                onNext = viewModel::newRound,
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                GameHeader(
                    level = roundSize,
                    best = state.best,
                    hint = "Halte ≡ gedrückt und ziehe die Bücher in die Reihenfolge, in der sie in der Bibel stehen.",
                )
            }
            items(state.books, key = { it }) { book ->
                ReorderableItem(reorderState, key = book, enabled = !locked) { dragging ->
                    val index = state.books.indexOf(book)
                    val rowState = when {
                        !locked -> null
                        state.result == RoundResult.WON -> true
                        else -> state.solution.getOrNull(index) == book
                    }
                    val container by animateColorAsState(
                        when (rowState) {
                            true -> colors.correctContainer
                            false -> colors.wrongContainer
                            null -> if (dragging) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        label = "row",
                    )
                    Surface(
                        color = container,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (dragging) 8.dp else 0.dp, MaterialTheme.shapes.medium),
                    ) {
                        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            NumberBadge(index + 1)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                book,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f).padding(vertical = 16.dp),
                            )
                            when (rowState) {
                                true -> Icon(Icons.Rounded.CheckCircle, null, tint = colors.correct, modifier = Modifier.padding(12.dp))
                                false -> Icon(Icons.Rounded.Cancel, null, tint = colors.wrong, modifier = Modifier.padding(12.dp))
                                null -> Icon(
                                    Icons.Rounded.DragHandle,
                                    contentDescription = "Verschieben",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .draggableHandle(
                                            onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                            onDragStopped = { haptics.performHapticFeedback(HapticFeedbackType.GestureEnd) },
                                        )
                                        .padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (state.result == RoundResult.LOST) {
                item(key = "solution") { SolutionCard(state.solution, state.lutherDiffers) }
            }
        }
    }
}

@Composable
private fun SolutionCard(solution: List<String>, lutherDiffers: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Richtige Reihenfolge", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            solution.forEachIndexed { i, book ->
                Text(
                    "${i + 1}. $book  (${BibleBooks.positionOf(book)}. Buch der Bibel)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (lutherDiffers) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "In der Lutherbibel stehen Hebräer und Jakobus an anderer Stelle – diese Anordnung gilt ebenfalls als richtig.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun TestamentScreen(viewModel: TestamentViewModel, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalQuizColors.current
    val locked = state.result != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "AT oder NT?", onBack = onMenu) },
        bottomBar = {
            GameBottomBar(
                result = state.result,
                canCheck = state.allAnswered,
                nextCount = state.count,
                onCheck = viewModel::check,
                onNext = viewModel::newRound,
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                GameHeader(
                    level = state.books.size,
                    best = state.best,
                    hint = "Gehört das Buch zum Alten oder zum Neuen Testament?",
                )
            }
            items(state.books, key = { it }) { book ->
                val answer = state.answers[book]
                val correct = locked && viewModel.isCorrect(book)
                val container = when {
                    !locked -> MaterialTheme.colorScheme.surfaceContainerLowest
                    correct -> colors.correctContainer
                    else -> colors.wrongContainer
                }
                Surface(
                    color = container,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(book, style = MaterialTheme.typography.titleMedium)
                            if (locked && !correct) {
                                Text(
                                    "Richtig: ${BibleBooks.testamentOf(book).label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onWrongContainer,
                                )
                            }
                        }
                        SingleChoiceSegmentedButtonRow(Modifier.width(140.dp)) {
                            listOf(Testament.OT, Testament.NT).forEachIndexed { i, t ->
                                SegmentedButton(
                                    selected = answer == t,
                                    onClick = { viewModel.choose(book, t) },
                                    enabled = !locked || answer == t,
                                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                                    icon = {},
                                    modifier = Modifier.testTag("${book}_${t.short}"),
                                ) { Text(t.short, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHeader(level: Int, best: Int, hint: String) {
    Column(Modifier.padding(bottom = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill(
                icon = Icons.Rounded.Layers,
                label = "Stufe",
                value = "$level Bücher",
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            StatPill(
                icon = Icons.Rounded.EmojiEvents,
                label = "Rekord",
                value = if (best > 0) "$best" else "–",
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NumberBadge(number: Int) {
    Box(
        Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text("$number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun GameBottomBar(
    result: RoundResult?,
    canCheck: Boolean,
    nextCount: Int,
    onCheck: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = LocalQuizColors.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (result) {
                RoundResult.WON -> Text(
                    "Richtig! Weiter mit $nextCount Büchern.",
                    color = colors.correct,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                RoundResult.LOST -> Text(
                    "Leider nicht ganz – schau dir die Markierungen an.",
                    color = colors.wrong,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                null -> Unit
            }
            Button(
                onClick = if (result == null) onCheck else onNext,
                enabled = result != null || canCheck,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("gameAction"),
            ) {
                Text(
                    when (result) {
                        null -> "Prüfen"
                        RoundResult.WON -> "Weiter"
                        RoundResult.LOST -> "Nochmal"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
