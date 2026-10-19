package com.herberthorst.bibelquiz.ui.quiz

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.herberthorst.bibelquiz.quiz.QuizUiState
import com.herberthorst.bibelquiz.quiz.QuizViewModel
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import com.herberthorst.bibelquiz.ui.theme.QuoteStyle

@Composable
fun QuizScreen(viewModel: QuizViewModel, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showFilter by rememberSaveable { mutableStateOf(false) }
    val summary = remember(state.filter, state.total) { state.filter.summary(viewModel.allQuestions) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "Quiz", subtitle = summary, onBack = onMenu) {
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
                    onContinue = viewModel::continueNow,
                    onToggleReview = viewModel::toggleReview,
                )
            }
        }
    }

    if (showFilter) {
        QuizFilterSheet(
            questions = viewModel.allQuestions,
            difficultyMap = viewModel.difficultyMap,
            initial = state.filter,
            onDismiss = { showFilter = false },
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
    onContinue: () -> Unit,
    onToggleReview: () -> Unit,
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
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (review != null) ReviewBanner()
                QuestionCard(p)
                Spacer(Modifier.height(4.dp))
                p.choices.forEachIndexed { slot, text ->
                    AnswerButton(
                        letter = "ABCD"[slot],
                        text = text,
                        state = answerState(slot, sel, p.correctSlot),
                        enabled = sel == null && review == null,
                        onClick = { onAnswer(slot) },
                        modifier = Modifier.testTag("answer$slot"),
                    )
                }
                TipSection(passage = p.question.passage, visible = tip, onReveal = onTip)
            }
        }
        BottomBar(
            reviewing = review != null,
            answered = state.selectedSlot != null,
            canReview = state.canReview && state.selectedSlot == null,
            onToggleReview = onToggleReview,
            onContinue = onContinue,
        )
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

@Composable
private fun QuestionCard(presented: PresentedQuestion) {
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
            if (intro.isNotEmpty()) {
                Text(
                    intro,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text,
                style = QuoteStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("questionText"),
            )
            Spacer(Modifier.height(16.dp))
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = CircleShape) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        q.book,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private enum class AnswerState { NEUTRAL, CORRECT, WRONG, REVEALED, DIMMED }

private fun answerState(slot: Int, selected: Int?, correct: Int): AnswerState = when {
    selected == null -> AnswerState.NEUTRAL
    slot == correct && slot == selected -> AnswerState.CORRECT
    slot == correct -> AnswerState.REVEALED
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TipSection(passage: String, visible: Boolean, onReveal: () -> Unit) {
    if (passage.isBlank()) return
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        AnimatedVisibility(visible = !visible) {
            TextButton(onClick = onReveal, modifier = Modifier.testTag("tipButton")) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tipp: Bibelstelle anzeigen")
            }
        }
        AnimatedVisibility(visible = visible) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Bibelstelle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (part in passage.split(";").map { it.trim() }.filter { it.isNotEmpty() }) {
                        AssistChip(
                            onClick = { openPassage(context, part) },
                            label = { Text(part) },
                            trailingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "In Bibelserver öffnen", modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                trailingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            border = null,
                        )
                    }
                }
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
private fun BottomBar(
    reviewing: Boolean,
    answered: Boolean,
    canReview: Boolean,
    onToggleReview: () -> Unit,
    onContinue: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            reviewing -> Button(onClick = onToggleReview, modifier = Modifier.fillMaxWidth().testTag("backToCurrent")) {
                Text("Zurück zur aktuellen Frage")
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
            else -> {
                OutlinedButton(
                    onClick = onToggleReview,
                    enabled = canReview,
                    modifier = Modifier.testTag("reviewButton"),
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Vorherige")
                }
                Spacer(Modifier.weight(1f))
                AnimatedVisibility(visible = answered, enter = fadeIn(), exit = fadeOut()) {
                    FilledTonalButton(onClick = onContinue, modifier = Modifier.testTag("continueButton")) {
                        Text("Weiter")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishedState(state: QuizUiState, onNewRound: () -> Unit, onFilter: () -> Unit) {
    CenteredMessage(
        icon = Icons.Rounded.EmojiEvents,
        iconTint = MaterialTheme.colorScheme.secondary,
        title = "Runde geschafft!",
        text = "Du hast alle Fragen dieser Auswahl gespielt.\n${state.correct} von ${state.answered} Antworten waren richtig.",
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
