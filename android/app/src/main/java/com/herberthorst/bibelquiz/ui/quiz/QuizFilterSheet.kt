package com.herberthorst.bibelquiz.ui.quiz

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.herberthorst.bibelquiz.ui.components.holdToTrigger
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.Question
import com.herberthorst.bibelquiz.data.QuizCategories
import com.herberthorst.bibelquiz.quiz.DifficultyRange
import com.herberthorst.bibelquiz.quiz.QuizFilter

/**
 * Bottom-Sheet "Fragen auswählen": Kategorien, Bücher, Schwierigkeit, Wiederholen.
 * Schließen übernimmt die Auswahl.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizFilterSheet(
    questions: List<Question>,
    difficultyMap: Map<String, Int>,
    initial: QuizFilter,
    onApply: (QuizFilter) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var current by remember { mutableStateOf(initial) }
    ModalBottomSheet(
        onDismissRequest = { onApply(current) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        QuizFilterContent(questions, difficultyMap, initial, onChange = { current = it })
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuizFilterContent(
    questions: List<Question>,
    difficultyMap: Map<String, Int>,
    initial: QuizFilter,
    onChange: (QuizFilter) -> Unit,
) {
    val categories = remember(questions) { QuizCategories.fromQuestions(questions) }
    val allCategoryIds = categories.map { it.id }.toSet()
    var selectedCategories by remember { mutableStateOf(initial.categories ?: allCategoryIds) }
    var excluded by remember { mutableStateOf(initial.excludedBooks) }
    var difficulty by remember { mutableStateOf(initial.difficulty) }
    var repeatWrong by remember { mutableStateOf(initial.repeatWrong) }

    val countByCategory = remember(questions) { questions.groupingBy { it.categoryId }.eachCount() }
    val booksInCategories = remember(questions, selectedCategories) {
        questions.filter { it.categoryId in selectedCategories }.map { it.book }.distinct()
    }
    val groups = remember(booksInCategories) { BibleBooks.group(booksInCategories) }

    val filter = QuizFilter(
        categories = selectedCategories.takeIf { it != allCategoryIds },
        // Nur Ausschlüsse merken, die in der aktuellen Auswahl vorkommen.
        excludedBooks = excluded.filter { it in booksInCategories }.toSet(),
        difficulty = difficulty,
        repeatWrong = repeatWrong,
    )
    val matching = remember(filter.poolSignature, questions) { filter.apply(questions, difficultyMap).size }
    SideEffect { onChange(filter) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("Fragen auswählen", style = MaterialTheme.typography.headlineSmall)
            Text(
                if (matching > 0) "$matching Fragen ausgewählt" else "Keine Fragen für diese Auswahl",
                style = MaterialTheme.typography.bodyMedium,
                color = if (matching > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("filterCount"),
            )
        }
        Spacer(Modifier.height(8.dp))
        // Ruhiges Scrollen: kein Gummiband-Effekt am Ende, sanfterer Schwung und
        // keine Restbewegung, die beim Loslassen das Fenster nachzucken lässt.
        CompositionLocalProvider(LocalOverscrollFactory provides null) {
        Column(
            Modifier
                .nestedScroll(remember { CalmSheetScroll() })
                .verticalScroll(rememberScrollState(), flingBehavior = calmFlingBehavior())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Section("Kategorien") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (category in categories) {
                        val selected = category.id in selectedCategories
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedCategories = if (selected) selectedCategories - category.id else selectedCategories + category.id
                            },
                            label = { Text("${category.label}  ·  ${countByCategory[category.id] ?: 0}") },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                            } else null,
                            modifier = Modifier.testTag("category_${category.id}"),
                        )
                    }
                }
            }

            if (groups.isNotEmpty()) {
                Section("Bücher") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (group in groups) {
                            BookGroupCard(
                                group = group,
                                excluded = excluded,
                                onToggleBook = { book ->
                                    excluded = if (book in excluded) excluded - book else excluded + book
                                },
                                onSetAll = { on ->
                                    excluded = if (on) excluded - group.books.toSet() else excluded + group.books
                                },
                            )
                        }
                    }
                }
            }

            Section("Schwierigkeit") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    DifficultyRange.entries.forEachIndexed { index, range ->
                        SegmentedButton(
                            selected = difficulty == range,
                            onClick = { difficulty = range },
                            shape = SegmentedButtonDefaults.itemShape(index, DifficultyRange.entries.size),
                        ) { Text(range.label) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Passt sich beim Spielen an: Richtige Antworten machen eine Frage leichter, falsche schwerer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
                onClick = { repeatWrong = !repeatWrong },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Falsche Fragen wiederholen", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Falsch beantwortete Fragen kommen später in dieser Runde noch einmal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = repeatWrong, onCheckedChange = { repeatWrong = it })
                }
            }

            Text(
                "Zum Weiterspielen einfach dieses Fenster schließen – die Auswahl wird übernommen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ResetHoldButton {
                selectedCategories = allCategoryIds
                excluded = emptySet()
                difficulty = DifficultyRange.ALL
                repeatWrong = false
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("Auswahl zurückgesetzt")
                }
            }
        }
        }
    }
    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 10.dp))
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BookGroupCard(
    group: BibleBooks.BookGroup,
    excluded: Set<String>,
    onToggleBook: (String) -> Unit,
    onSetAll: (Boolean) -> Unit,
) {
    val active = group.books.count { it !in excluded }
    val toggle = when (active) {
        group.books.size -> ToggleableState.On
        0 -> ToggleableState.Off
        else -> ToggleableState.Indeterminate
    }
    // Teilweise gewählte Gruppen starten aufgeklappt, damit man sofort sieht, was fehlt.
    var expanded by rememberSaveable(group.testament) { mutableStateOf(toggle == ToggleableState.Indeterminate) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "caret")

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.medium) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TriStateCheckbox(state = toggle, onClick = { onSetAll(toggle != ToggleableState.On) })
                Column(Modifier.weight(1f)) {
                    Text(group.testament.label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        when {
                            group.books.size == 1 -> if (active == 1) "1 Buch" else "Kein Buch"
                            active == group.books.size -> "Alle ${group.books.size} Bücher"
                            else -> "$active von ${group.books.size} Büchern"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Zuklappen" else "Aufklappen",
                    modifier = Modifier.rotate(rotation),
                )
            }
            AnimatedVisibility(visible = expanded) {
                FlowRow(
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (book in group.books) {
                        val on = book !in excluded
                        FilterChip(
                            selected = on,
                            onClick = { onToggleBook(book) },
                            label = { Text(book) },
                            modifier = Modifier.testTag("book_$book"),
                        )
                    }
                }
            }
        }
    }
}

/** "Auswahl zurücksetzen" erst nach 1,5 Sekunden Gedrückthalten. */
@Composable
private fun ResetHoldButton(onReset: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val progress = remember { Animatable(0f) }
    val reset by rememberUpdatedState(onReset)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("resetFilter")
            .holdToTrigger(true, RESET_HOLD_MS, progress, scope, "Auswahl zurücksetzen") {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                reset()
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRect(scheme.error.copy(alpha = 0.3f), size = size.copy(width = size.width * progress.value))
                    },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Auswahl zurücksetzen – gedrückt halten", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

const val RESET_HOLD_MS = 1500

/** Fängt Restbewegungen der Liste ab, damit das Fenster nicht mitwackelt. */
private class CalmSheetScroll : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        // Nach unten ziehen am Listenanfang darf das Fenster schließen; alles andere bleibt hier.
        if (source == NestedScrollSource.UserInput && available.y > 0f) Offset.Zero else available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/** Standard-Schwung, aber gedämpft, damit die Liste nicht davonrast. */
@Composable
private fun calmFlingBehavior(): FlingBehavior {
    val base = ScrollableDefaults.flingBehavior()
    return remember(base) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float =
                with(base) { performFling(initialVelocity * 0.6f) }
        }
    }
}
