package com.herberthorst.bibelquiz.ui.quiz

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.quiz.PresentedQuestion
import com.herberthorst.bibelquiz.ui.edit.EditorTarget
import com.herberthorst.bibelquiz.ui.edit.EditsViewModel
import com.herberthorst.bibelquiz.ui.edit.QuestionEditorHost
import androidx.compose.material.icons.rounded.Edit
import com.herberthorst.bibelquiz.quiz.QuizUiState
import com.herberthorst.bibelquiz.quiz.QuizViewModel
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import com.herberthorst.bibelquiz.ui.components.holdToTrigger
import com.herberthorst.bibelquiz.data.QuestionSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.sp
import com.herberthorst.bibelquiz.ui.components.LocalShowScores
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import com.herberthorst.bibelquiz.ui.theme.QuoteStyle

@Composable
fun QuizScreen(viewModel: QuizViewModel, editsViewModel: EditsViewModel, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EditorTarget?>(null) }
    val summary = remember(state.filter, state.total) { state.filter.summary(viewModel.allQuestions) }

    val editMessage by editsViewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(editMessage) {
        editMessage?.let {
            editsViewModel.consumeMessage()
            snackbar.showSnackbar(it)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            AppTopBar(title = "Quiz", subtitle = summary, onBack = onMenu) {
                // Selten gebraucht, daher oben statt im Daumenbereich.
                IconButton(
                    onClick = viewModel::toggleReview,
                    enabled = state.reviewing != null || (state.canReview && state.selectedSlot == null),
                    modifier = Modifier.testTag("reviewButton"),
                ) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = "Vorherige Frage",
                        tint = if (state.reviewing != null) MaterialTheme.colorScheme.secondary else LocalContentColor.current,
                    )
                }
                // Tippfehler entdeckt? Die angezeigte Frage direkt bearbeiten.
                val shown = (state.reviewing?.presented ?: state.current)?.question
                IconButton(
                    onClick = { shown?.let { editing = EditorTarget.existing(it) } },
                    enabled = shown != null,
                    modifier = Modifier.testTag("editQuestion"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Frage bearbeiten")
                }
                IconButton(onClick = { showFilter = true }, modifier = Modifier.testTag("filterButton")) {
                    BadgedBox(badge = { if (state.filter.isCustomized) Badge(containerColor = MaterialTheme.colorScheme.secondary) }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Fragen auswählen")
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.loading -> Unit
                state.noQuestions -> EmptyState(onFilter = { showFilter = true })
                state.finished -> FinishedState(state, onNewRound = viewModel::startRound, onFilter = { showFilter = true })
                else -> QuizContent(
                    state = state,
                    onAnswer = viewModel::answer,
                    onTip = viewModel::showTip,
                    onToggleReview = viewModel::toggleReview,
                    onNext = viewModel::next,
                )
            }
        }
    }

    editing?.let { target -> QuestionEditorHost(editsViewModel, target, onClose = { editing = null }) }

    if (showFilter) {
        QuizFilterSheet(
            questions = viewModel.allQuestions,
            difficultyMap = viewModel.difficultyMap,
            initial = state.filter,
            onApply = {
                viewModel.applyFilter(it)
                showFilter = false
            },
        )
    }
}

@Composable
private fun QuizContent(
    state: QuizUiState,
    onAnswer: (Int) -> Unit,
    onTip: () -> Unit,
    onToggleReview: () -> Unit,
    onNext: () -> Unit,
) {
    val review = state.reviewing
    val presented = review?.presented ?: state.current ?: return
    val selected = review?.selectedSlot ?: state.selectedSlot
    val tipVisible = review != null || state.tipVisible

    Column(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = Triple(presented, selected, tipVisible),
            contentKey = { it.first.question.key + (review != null) },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            modifier = Modifier.weight(1f),
            label = "question",
        ) { (p, sel, tip) ->
            // Inhalt mittig; lange Fragen lassen sich scrollen.
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    if (review != null) ReviewBanner()
                    QuestionCard(
                        p,
                        tipVisible = tip,
                        showBook = tip || state.showBook,
                        size = state.questionSize,
                        canTip = review == null && !tip && p.question.passage.isNotBlank(),
                        onTip = onTip,
                    )
                    Spacer(Modifier.height(4.dp))
                    p.choices.forEachIndexed { slot, text ->
                        AnswerButton(
                            letter = 'A' + slot,
                            text = text,
                            state = answerState(slot, sel, p.correctSlots),
                            enabled = sel == null && review == null,
                            onClick = { onAnswer(slot) },
                            modifier = Modifier.testTag("answer$slot"),
                        )
                    }
                }
            }
        }
        // Unten nur, wenn nötig: zurück aus der vorherigen Frage oder manuell weiter.
        when {
            review != null -> BottomButton("Zurück zur aktuellen Frage", "backToCurrent", onToggleReview)
            state.waitingForNext -> BottomButton("Weiter", "nextButton", onNext)
        }
    }
}

@Composable
private fun ReviewBanner() {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(10.dp))
            Text(
                "Vorherige Frage – nur zum Ansehen",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionCard(
    presented: PresentedQuestion,
    tipVisible: Boolean,
    showBook: Boolean,
    size: QuestionSize,
    canTip: Boolean,
    onTip: () -> Unit,
) {
    val q = presented.question
    val intro = q.introText.trim()
    val text = if (intro.isNotEmpty() && !q.text.startsWith("\"") && !q.text.startsWith("„")) "„${q.text}“" else q.text
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            // Kopfzeile: Einleitung links, kleiner Tipp-Button rechts.
            if (intro.isNotEmpty() || canTip) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 36.dp)) {
                    Text(
                        intro,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (canTip) TipChip(onTip)
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text,
                style = QuoteStyle.copy(fontSize = size.sp.sp, lineHeight = (size.sp * 1.4f).sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("questionText"),
            )
            if (showBook || tipVisible) Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBook) Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CircleShape,
                    modifier = Modifier.testTag("bookChip"),
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(q.book, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (tipVisible) PassageChips(q.passage)
            }
        }
    }
}

private enum class AnswerState { NEUTRAL, CORRECT, WRONG, REVEALED, DIMMED }

private fun answerState(slot: Int, selected: Int?, correct: Set<Int>): AnswerState = when {
    selected == null -> AnswerState.NEUTRAL
    slot in correct && slot == selected -> AnswerState.CORRECT
    slot in correct -> AnswerState.REVEALED
    slot == selected -> AnswerState.WRONG
    else -> AnswerState.DIMMED
}

@Composable
private fun AnswerButton(
    letter: Char,
    text: String,
    state: AnswerState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalQuizColors.current
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when (state) {
            AnswerState.CORRECT -> colors.correctContainer
            AnswerState.REVEALED -> colors.correctContainer
            AnswerState.WRONG -> colors.wrongContainer
            else -> scheme.surfaceContainerLowest
        },
        label = "answerContainer",
    )
    val border = when (state) {
        AnswerState.CORRECT, AnswerState.REVEALED -> colors.correct
        AnswerState.WRONG -> colors.wrong
        else -> scheme.outlineVariant
    }
    val content = when (state) {
        AnswerState.CORRECT, AnswerState.REVEALED -> colors.onCorrectContainer
        AnswerState.WRONG -> colors.onWrongContainer
        AnswerState.DIMMED -> scheme.onSurface.copy(alpha = 0.45f)
        AnswerState.NEUTRAL -> scheme.onSurface
    }
    val badgeColor = when (state) {
        AnswerState.CORRECT, AnswerState.REVEALED -> colors.correct
        AnswerState.WRONG -> colors.wrong
        AnswerState.DIMMED -> scheme.surfaceContainerHigh
        AnswerState.NEUTRAL -> scheme.primaryContainer
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(if (state == AnswerState.NEUTRAL || state == AnswerState.DIMMED) 1.dp else 2.dp, border),
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                when (state) {
                    AnswerState.CORRECT, AnswerState.REVEALED ->
                        Icon(Icons.Rounded.Check, contentDescription = "richtig", tint = Color.White, modifier = Modifier.size(20.dp))
                    AnswerState.WRONG ->
                        Icon(Icons.Rounded.Close, contentDescription = "falsch", tint = Color.White, modifier = Modifier.size(20.dp))
                    else -> Text(
                        letter.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (state == AnswerState.DIMMED) content else scheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = content, modifier = Modifier.weight(1f))
        }
    }
}

/** Bibelstellen als antippbare Chips (öffnen bibleserver.com). */
@Composable
private fun PassageChips(passage: String) {
    val context = LocalContext.current
    for (part in passage.split(";").map { it.trim() }.filter { it.isNotEmpty() }) {
        Surface(
            onClick = { openPassage(context, part) },
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = CircleShape,
            modifier = Modifier.testTag("passage"),
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(part, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "In Bibelserver öffnen", modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** Öffnet die Stelle auf bibleserver.com (Elberfelder), wie in der Web-App. */
fun passageUrl(passage: String): String {
    val formatted = passage.trim().replaceFirst(" ", "")
    return "https://www.bibleserver.com/ELB/" + android.net.Uri.encode(formatted)
}

private fun openPassage(context: Context, passage: String) {
    val uri = passageUrl(passage).toUri()
    runCatching { CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri) }
        .onFailure { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) } }
}

@Composable
private fun BottomButton(label: String, tag: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(56.dp)
            .testTag(tag),
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
    }
}

/** Kleiner Tipp-Button oben in der Fragenbox; erst nach kurzem Gedrückthalten. */
@Composable
private fun TipChip(onReveal: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val reveal by rememberUpdatedState(onReveal)
    Surface(
        shape = CircleShape,
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        modifier = Modifier
            .height(36.dp)
            .testTag("tipButton")
            .holdToTrigger(true, TIP_HOLD_MS, progress, scope, "Tipp anzeigen") {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                reveal()
            },
    ) {
        Box(contentAlignment = Alignment.CenterStart) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRect(scheme.secondary.copy(alpha = 0.45f), size = size.copy(width = size.width * progress.value))
                    },
            )
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tipp", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** So lange muss der Tipp-Button gehalten werden. */
const val TIP_HOLD_MS = 500

@Composable
private fun FinishedState(state: QuizUiState, onNewRound: () -> Unit, onFilter: () -> Unit) {
    CenteredMessage(
        icon = Icons.Rounded.EmojiEvents,
        iconTint = MaterialTheme.colorScheme.secondary,
        title = "Runde geschafft!",
        text = "Du hast alle Fragen dieser Auswahl gespielt." +
            if (LocalShowScores.current) "\n${state.correct} von ${state.answered} Antworten waren richtig." else "",
    ) {
        Button(onClick = onNewRound, modifier = Modifier.testTag("newRound")) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Neue Runde")
        }
        OutlinedButton(onClick = onFilter) { Text("Andere Fragen auswählen") }
    }
}

@Composable
private fun EmptyState(onFilter: () -> Unit) {
    CenteredMessage(
        icon = Icons.Rounded.SearchOff,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        title = "Keine Fragen gefunden",
        text = "Für diese Auswahl gibt es keine Fragen. Wähle andere Kategorien, Bücher oder eine andere Schwierigkeit.",
    ) {
        Button(onClick = onFilter) { Text("Fragen auswählen") }
    }
}

@Composable
private fun CenteredMessage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    text: String,
    actions: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            actions()
        }
    }
}
