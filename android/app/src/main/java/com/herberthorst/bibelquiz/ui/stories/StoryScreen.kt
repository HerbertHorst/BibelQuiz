package com.herberthorst.bibelquiz.ui.stories

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.browser.customtabs.CustomTabsIntent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.QuestionSize
import com.herberthorst.bibelquiz.stories.BookNames
import com.herberthorst.bibelquiz.stories.Guess
import com.herberthorst.bibelquiz.stories.GuessPart
import com.herberthorst.bibelquiz.stories.Meaning
import com.herberthorst.bibelquiz.stories.StoriesUiState
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import com.herberthorst.bibelquiz.stories.Story
import com.herberthorst.bibelquiz.stories.StoryGame
import com.herberthorst.bibelquiz.stories.StoryLevel
import com.herberthorst.bibelquiz.stories.StoryStatus
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import com.herberthorst.bibelquiz.ui.components.LocalShowScores
import com.herberthorst.bibelquiz.ui.quiz.passageUrl
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import com.herberthorst.bibelquiz.ui.theme.QuoteStyle
import java.io.File

@Composable
fun StoryScreen(viewModel: StoriesViewModel, questionSize: QuestionSize, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val showScores = LocalShowScores.current
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        viewModel.consumeMessage()
        snackbar.showSnackbar(message)
    }

    val story = state.current
    val playing = !state.overview && story != null
    // Zurück aus einer Geschichte führt zur Übersicht, nicht ins Menü.
    BackHandler(enabled = playing) { viewModel.showOverview() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            val gaveUp = state.playable.count { state.status(it.id) == StoryStatus.GAVE_UP }
            AppTopBar(
                title = "Rätsel-Geschichten",
                subtitle = when {
                    state.playable.isEmpty() -> "Beschreibe die Geschichte"
                    showScores || !playing -> "${state.solvedCount} von ${state.playable.size} erraten" + if (gaveUp > 0) " · $gaveUp aufgelöst" else ""
                    else -> "Beschreiben oder Stelle finden"
                },
                onBack = { if (playing) viewModel.showOverview() else onMenu() },
            ) {
                if (playing) {
                    IconButton(onClick = viewModel::showOverview, modifier = Modifier.testTag("overviewButton")) {
                        Icon(Icons.Rounded.GridView, contentDescription = "Alle Geschichten")
                    }
                }
                StoryMenu(onStartOver = { confirmReset = true })
            }
        },
        bottomBar = {
            when {
                !playing -> Unit
                state.finished -> NextButton(viewModel::next)
                else -> GuessBar(state = state, onGuess = viewModel::submit)
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.hasLevels && !playing) {
                LevelSwitch(levels = state.levels, selected = state.activeLevel, onChange = viewModel::setLevel)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading -> Unit
                    state.stories.isEmpty() -> CenteredMessage(
                        "Keine Geschichten",
                        "Geschichten lassen sich in den Einstellungen unter „Rätsel-Geschichten“ laden oder wiederherstellen.",
                        "Standard wiederherstellen",
                        viewModel::restoreBundled,
                    )
                    !playing -> StoryOverview(state, viewModel, onStartOver = { confirmReset = true })
                    else -> AnimatedContent(
                        targetState = story!!.id,
                        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                        label = "story",
                    ) {
                        StoryContent(state, viewModel, questionSize)
                    }
                }
            }
        }
    }

    if (confirmReset) {
        val level = if (state.hasLevels) " der Stufe „${state.activeLevel.label}“" else ""
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Neu anfangen?") },
            text = { Text("Alle Geschichten$level werden wieder blau (noch nicht gespielt).") },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; viewModel.startOver() }, modifier = Modifier.testTag("confirmReset")) { Text("Zurücksetzen") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Abbrechen") } },
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelSwitch(levels: List<StoryLevel>, selected: StoryLevel, onChange: (StoryLevel) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        levels.forEachIndexed { index, level ->
            SegmentedButton(
                selected = selected == level,
                onClick = { onChange(level) },
                shape = SegmentedButtonDefaults.itemShape(index, levels.size),
                modifier = Modifier.testTag("level${level.label}"),
            ) { Text(level.label) }
        }
    }
}

@Composable
private fun StoryMenu(onStartOver: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag("storyMenu")) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Mehr")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Fortschritt zurücksetzen") },
                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                onClick = { open = false; onStartOver() },
                modifier = Modifier.testTag("menuStartOver"),
            )
        }
    }
}


@Composable
private fun StoryContent(state: StoriesUiState, viewModel: StoriesViewModel, questionSize: QuestionSize) {
    val story = state.current ?: return
    var confirmGiveUp by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(state.finished) { if (state.finished) scroll.animateScrollTo(0) }
    // Nach dem Abschicken zu den Stichwörtern scrollen, damit man sieht, was grün geworden ist.
    val keywordsInView = remember { BringIntoViewRequester() }
    LaunchedEffect(state.submits) { if (state.submits > 0 && !state.finished) keywordsInView.bringIntoView() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .verticalScroll(scroll)
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            StoryCard(
                story = story,
                finished = state.finished,
                image = viewModel.imageFile(if (state.finished) story.imageAfter ?: story.imageBefore else story.imageBefore),
                questionSize = questionSize,
            )
            if (state.finished) {
                SolutionCard(story, solved = state.solved, byDescription = state.solved && state.lastGuess?.solved != true, nearMiss = state.nearMiss)
                if (state.keywords.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Stichwörter", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        KeywordChips(state.keywords, state.found, revealAll = true)
                    }
                }
            } else {
                KeywordPanel(state, Modifier.bringIntoViewRequester(keywordsInView))
                GuessHistory(state)
                TipList(state.visibleTips)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = viewModel::revealTip,
                        enabled = state.canTip,
                        modifier = Modifier.weight(1f).testTag("tipButton"),
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.canTip) "Tipp ${state.tipsShown + 1} von ${state.tips.size}" else "Keine Tipps mehr",
                            maxLines = 1,
                        )
                    }
                    if (state.recognized) {
                        // Erkannt: Auflösen zählt als gelöst, ohne Nachfrage.
                        Button(onClick = viewModel::giveUp, modifier = Modifier.testTag("giveUpButton")) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auflösen")
                        }
                    } else {
                        OutlinedButton(onClick = { confirmGiveUp = true }, modifier = Modifier.testTag("giveUpButton")) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auflösen")
                        }
                    }
                }
            }
        }
    }

    if (confirmGiveUp) {
        AlertDialog(
            onDismissRequest = { confirmGiveUp = false },
            title = { Text("Auflösung zeigen?") },
            text = { Text("Die Geschichte zählt dann nicht als gelöst und kommt später noch einmal.") },
            confirmButton = {
                TextButton(onClick = { confirmGiveUp = false; viewModel.giveUp() }, modifier = Modifier.testTag("confirmGiveUp")) { Text("Auflösen") }
            },
            dismissButton = { TextButton(onClick = { confirmGiveUp = false }) { Text("Weiter raten") } },
        )
    }
}

@Composable
private fun StoryCard(story: Story, finished: Boolean, image: File?, questionSize: QuestionSize) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        StoryImage(image)
        Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
            Text(
                if (finished) story.title else story.teaser.ifBlank { "Rätsel-Geschichte" },
                style = MaterialTheme.typography.titleLarge,
                color = if (finished) LocalQuizColors.current.correct else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("storyTitle"),
            )
            Spacer(Modifier.height(8.dp))
            // Nach dem Auflösen eingeklappt (antippen zeigt alles), damit die Auflösung gleich sichtbar ist.
            var expanded by remember(finished) { mutableStateOf(!finished) }
            Text(
                story.text,
                style = QuoteStyle.copy(fontSize = (questionSize.sp - 2).sp, lineHeight = ((questionSize.sp - 2) * 1.45f).sp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (expanded) 1f else 0.7f),
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .testTag("storyText")
                    .then(if (finished) Modifier.clickable { expanded = !expanded } else Modifier),
            )
        }
    }
}

@Composable
private fun StoryImage(file: File?) {
    // Die Bilder sind klein (flächige Zeichnungen), daher direkt laden.
    val image = remember(file) { file?.let { runCatching { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }.getOrNull() } } ?: return
    Image(
        image,
        contentDescription = "Zeichnung zur Geschichte",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .testTag("storyImage"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SolutionCard(story: Story, solved: Boolean, byDescription: Boolean = false, nearMiss: Guess? = null) {
    val colors = LocalQuizColors.current
    val context = LocalContext.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (solved) colors.correctContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (solved) colors.onCorrectContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        border = if (nearMiss != null) BorderStroke(2.dp, MaterialTheme.colorScheme.secondary) else null,
        modifier = Modifier.fillMaxWidth().testTag("solution"),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when {
                        solved -> Icons.Rounded.EmojiEvents
                        nearMiss != null -> Icons.Rounded.Check
                        else -> Icons.Rounded.Visibility
                    },
                    contentDescription = null,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        solved && byDescription -> "Richtig erkannt!"
                        solved -> "Richtig erraten!"
                        nearMiss != null -> "Knapp daneben!"
                        else -> "Auflösung"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("solutionTitle"),
                )
            }
            if (nearMiss != null) {
                val off = kotlin.math.abs(nearMiss.chapterOffset ?: 0)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Kapitel ${nearMiss.chapter} liegt nur $off Kapitel daneben.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("nearMissText"),
                )
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PassageChip(story.passage) { openPassage(context, story.passage) }
                for (ref in story.alsoCorrect) PassageChip(ref.label) { openPassage(context, ref.label) }
            }
            if (story.summary.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(story.summary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("summary"))
            }
        }
    }
}

@Composable
private fun PassageChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CircleShape,
        modifier = Modifier.testTag("passage"),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "In Bibelserver öffnen", modifier = Modifier.size(14.dp))
        }
    }
}

private fun openPassage(context: Context, passage: String) {
    val uri = passageUrl(passage).toUri()
    runCatching { CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri) }
        .onFailure { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) } }
}

/** Zwei Felder "Buch" und "Kapitel", die grün/rot werden, plus ein kurzer Hinweis und die bisherigen Versuche. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessFeedback(state: StoriesUiState) {
    val last = state.lastGuess ?: return
    val foundBook = state.guesses.firstOrNull { it.bookPart == GuessPart.CORRECT }?.book
    // "Mose 3" bei 1. Mose: Teil des Buchnamens stimmt, die Nummer fehlt noch.
    val family = state.current?.takeUnless { state.bookFound }?.let { StoryGame.bookFamily(it, last.input) }
    val bookState = when {
        state.bookFound -> GuessPart.CORRECT
        family != null -> GuessPart.MISSING
        else -> GuessPart.WRONG
    }
    val chapterState = when {
        last.bookPart != GuessPart.CORRECT -> GuessPart.MISSING
        else -> last.chapterPart
    }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state.guesses.size) {
        if (last.solved) return@LaunchedEffect
        for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(45))
    }
    Column(Modifier.offset { IntOffset(shake.value.dp.roundToPx(), 0) }.testTag("guessResult"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val bookText = when {
                state.bookFound -> foundBook ?: state.current?.answer?.book.orEmpty()
                family != null -> "?. $family"
                else -> last.book ?: "?"
            }
            PartBox("Buch", bookText, bookState, Modifier.weight(1f).testTag("bookBox"))
            PartBox(
                "Kapitel",
                when (chapterState) {
                    GuessPart.MISSING -> "?"
                    else -> last.chapter?.toString() ?: "?"
                },
                chapterState,
                Modifier.weight(1f).testTag("chapterBox"),
            )
        }
        Text(
            feedbackText(last, state.bookFound, family),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (last.bookPart == GuessPart.CORRECT || family != null) LocalQuizColors.current.correct else LocalQuizColors.current.wrong,
            modifier = Modifier.testTag("feedbackText"),
        )
    }
}

/** Frühere Versuche zur aktuellen Geschichte (der letzte steht unten an der Eingabe). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessHistory(state: StoriesUiState) {
    if (state.guesses.size < 2) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Bisher:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterVertically))
        for (g in state.guesses.dropLast(1).takeLast(8)) {
            val colors = LocalQuizColors.current
            Surface(
                shape = CircleShape,
                color = if (g.bookPart == GuessPart.CORRECT) colors.correctContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(g.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }
}

private fun feedbackText(last: Guess, bookFound: Boolean, family: String? = null): String = when {
    family != null && !bookFound -> "$family stimmt! Welches $family-Buch genau?"
    last.book == null -> {
        val options = BookNames.ambiguous(BookNames.parseInput(last.input).bookText)
        if (options.size > 1) "Welches Buch genau? ${options.joinToString(", ")}" else "Das Buch „${last.input.trim()}“ kenne ich nicht."
    }
    last.bookPart == GuessPart.CORRECT && last.chapterPart == GuessPart.MISSING -> "Das Buch stimmt! Welches Kapitel?"
    last.bookPart == GuessPart.CORRECT -> "Das Buch stimmt – das Kapitel noch nicht. ${direction(last)}".trim()
    bookFound -> "Das Buch hattest du schon richtig."
    else -> "Leider falsch. Versuch es noch einmal."
}

/** Kapitel weit daneben: in welche Richtung es weitergeht. */
private fun direction(last: Guess): String = when {
    last.chapterOffset == null -> ""
    last.chapterOffset > 0 -> "Die Geschichte steht später."
    else -> "Die Geschichte steht früher."
}

@Composable
private fun PartBox(label: String, value: String, part: GuessPart, modifier: Modifier = Modifier) {
    val colors = LocalQuizColors.current
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when (part) {
            GuessPart.CORRECT -> colors.correctContainer
            GuessPart.WRONG -> colors.wrongContainer
            GuessPart.MISSING -> scheme.surfaceContainerLowest
        },
        label = "partContainer",
    )
    val border = when (part) {
        GuessPart.CORRECT -> colors.correct
        GuessPart.WRONG -> colors.wrong
        GuessPart.MISSING -> scheme.outlineVariant
    }
    val content = when (part) {
        GuessPart.CORRECT -> colors.onCorrectContainer
        GuessPart.WRONG -> colors.onWrongContainer
        GuessPart.MISSING -> scheme.onSurface
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        contentColor = content,
        border = BorderStroke(if (part == GuessPart.MISSING) 1.dp else 2.dp, border),
        modifier = modifier,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.75f))
                Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            when (part) {
                GuessPart.CORRECT -> Icon(Icons.Rounded.Check, contentDescription = "richtig", tint = colors.correct)
                GuessPart.WRONG -> Icon(Icons.Rounded.Close, contentDescription = "falsch", tint = colors.wrong)
                GuessPart.MISSING -> Unit
            }
        }
    }
}

@Composable
private fun TipList(tips: List<String>) {
    if (tips.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("tips")) {
        tips.forEachIndexed { i, tip ->
            AnimatedVisibility(visible = true, enter = expandVertically() + fadeIn()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Tipp ${i + 1}: ", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(tip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** Eingabe unten über der Tastatur: Vorschläge, Textfeld, Prüfen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessBar(state: StoriesUiState, onGuess: (String) -> Guess?) {
    var input by rememberSaveable(state.current?.id, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    val focus = LocalFocusManager.current
    var chapter by rememberSaveable(state.current?.id) { mutableStateOf("") }
    // Nach dem richtigen Buch: zwei Felder (Buch fest, Kapitel als Zahl). Antippen des Buchs erlaubt wieder freie Eingabe.
    var freeInput by rememberSaveable(state.current?.id) { mutableStateOf(false) }
    val foundBook = state.guesses.lastOrNull { it.bookPart == GuessPart.CORRECT }?.book
    fun submit() {
        if (input.text.isBlank()) return
        val result = onGuess(input.text)
        input = TextFieldValue("")
        if (result == null) return
        if (result.bookPart == GuessPart.CORRECT) freeInput = false
        if (result.solved) focus.clearFocus()
    }
    fun submitChapter() {
        val book = foundBook ?: return
        if (chapter.isBlank()) return
        val result = onGuess("$book $chapter") ?: return
        chapter = ""
        if (result.solved) focus.clearFocus()
    }
    val suggestions = remember(input.text) {
        val parsed = BookNames.parseInput(input.text)
        val known = BookNames.find(parsed.bookText)
        val options = if (input.text.isBlank()) emptyList() else BookNames.suggestions(input.text)
        when {
            // Buch eindeutig und schon fertig getippt ("Johannes " oder "Johannes 3"): nichts mehr vorschlagen.
            known != null && options.size <= 1 && (parsed.chapter != null || input.text.endsWith(" ")) -> emptyList()
            known != null && options == listOf(known) && parsed.bookText.equals(known, ignoreCase = true) -> emptyList()
            else -> options
        }
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Ergebnis direkt über dem Eingabefeld, damit es auch bei offener Tastatur zu sehen ist.
            when {
                state.lastDescription != null -> DescriptionFeedback(state)
                foundBook != null && !freeInput -> ChapterFeedback(state)
                else -> GuessFeedback(state)
            }
            if (suggestions.isNotEmpty() && (foundBook == null || freeInput)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (book in suggestions) {
                        Surface(
                            onClick = {
                                val text = BookNames.complete(input.text, book)
                                input = TextFieldValue(text, TextRange(text.length))
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.testTag("suggestion_$book"),
                        ) {
                            Text(book, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }
            if (foundBook != null && !freeInput) {
                ChapterInput(
                    book = foundBook,
                    chapter = chapter,
                    onChapter = { chapter = it.filter(Char::isDigit).take(3) },
                    onSubmit = ::submitChapter,
                    onChangeBook = { freeInput = true },
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        label = { Text("Beschreiben oder Buch und Kapitel") },
                        placeholder = { Text("z. B. Turm, Sprachen … oder Jona 2") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        modifier = Modifier.weight(1f).testTag("guessInput"),
                    )
                    Spacer(Modifier.width(10.dp))
                    CheckButton(enabled = input.text.isNotBlank(), onClick = ::submit)
                }
            }
        }
    }
}

@Composable
private fun CheckButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.size(56.dp).testTag("guessButton"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) {
        Icon(Icons.Rounded.Check, contentDescription = "Prüfen")
    }
}

/** Kurze Rückmeldung im Kapitel-Modus (das Buch steht schon grün im Feld darunter). */
@Composable
private fun ChapterFeedback(state: StoriesUiState) {
    val last = state.lastGuess ?: return
    val colors = LocalQuizColors.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state.guesses.size) {
        if (last.solved) return@LaunchedEffect
        for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(45))
    }
    val (text, right) = when {
        last.bookPart == GuessPart.CORRECT && last.chapterPart == GuessPart.WRONG -> "Kapitel ${last.chapter} stimmt nicht. ${direction(last)}".trim() to false
        last.bookPart == GuessPart.CORRECT -> "Das Buch stimmt! Welches Kapitel?" to true
        else -> feedbackText(last, state.bookFound) to false
    }
    Row(
        Modifier.offset { IntOffset(shake.value.dp.roundToPx(), 0) }.testTag("guessResult"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (right) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = null,
            tint = if (right) colors.correct else colors.wrong,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (right) colors.correct else colors.wrong,
            modifier = Modifier.testTag("feedbackText"),
        )
    }
}

/** Buch schon erraten: Buch steht fest (grün), getippt wird nur noch das Kapitel mit Zahlentastatur. */
@Composable
private fun ChapterInput(book: String, chapter: String, onChapter: (String) -> Unit, onSubmit: () -> Unit, onChangeBook: () -> Unit) {
    val colors = LocalQuizColors.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(book) { runCatching { focus.requestFocus() } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onChangeBook,
            shape = MaterialTheme.shapes.extraSmall,
            color = colors.correctContainer,
            contentColor = colors.onCorrectContainer,
            border = BorderStroke(2.dp, colors.correct),
            modifier = Modifier.weight(1.4f).height(56.dp).testTag("bookFixed"),
        ) {
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Buch", style = MaterialTheme.typography.labelSmall, color = colors.onCorrectContainer.copy(alpha = 0.75f))
                    Text(book, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Rounded.Check, contentDescription = "Buch richtig", tint = colors.correct)
            }
        }
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = chapter,
            onValueChange = onChapter,
            singleLine = true,
            label = { Text("Kapitel") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.weight(1f).focusRequester(focus).testTag("chapterInput"),
        )
        Spacer(Modifier.width(10.dp))
        CheckButton(enabled = chapter.isNotBlank(), onClick = onSubmit)
    }
}

/** Stichwörter zur Geschichte: graue „?“-Felder, die beim Beschreiben grün werden. */
@Composable
private fun KeywordPanel(state: StoriesUiState, modifier: Modifier = Modifier) {
    if (state.keywords.isEmpty()) return
    val colors = LocalQuizColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.testTag("keywordPanel")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Stichwörter", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                "${state.found.size} von ${state.keywords.size}",
                style = MaterialTheme.typography.labelLarge,
                color = if (state.found.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else colors.correct,
                modifier = Modifier.testTag("keywordCount"),
            )
        }
        KeywordChips(state.keywords, state.found, revealAll = false)
        val range = state.chapterRange
        if (range != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("chapterHint")) {
                Text("Kapitel", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
                    Text(range, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
        val hint = state.bookHint
        if (hint != null && !state.bookFound) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("bookHint")) {
                Text("Buch", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Surface(shape = CircleShape, color = colors.correctContainer, contentColor = colors.onCorrectContainer, border = BorderStroke(1.5.dp, colors.correct)) {
                    Text("?. $hint", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Welches $hint-Buch?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        AnimatedVisibility(visible = state.recognized, enter = expandVertically() + fadeIn()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = colors.correctContainer,
                contentColor = colors.onCorrectContainer,
                border = BorderStroke(1.5.dp, colors.correct),
                modifier = Modifier.fillMaxWidth().testTag("recognized"),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.correct, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            if (state.keywordsRecognized) "Geschichte erkannt!" else "Geschichte nach Bedeutung erkannt!",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "Tippe auf „Auflösen“, wenn du dir sicher bist. Die Bibelstelle kannst du auch noch eingeben.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

/** Rückmeldung zu einer abgeschickten Beschreibung, direkt über dem Eingabefeld. */
@Composable
private fun DescriptionFeedback(state: StoriesUiState) {
    val last = state.lastDescription ?: return
    val colors = LocalQuizColors.current
    val book = last.bookHint
    val meaning = last.meaning
    val hit = last.hits.isNotEmpty() || book != null || meaning == Meaning.NEAR || meaning == Meaning.RECOGNIZED
    val base = when {
        last.hits.isNotEmpty() && book != null -> "Getroffen: ${last.hits.joinToString(", ")} · Buch: $book stimmt!"
        last.hits.isNotEmpty() -> "Getroffen: ${last.hits.joinToString(", ")}"
        book != null -> "$book stimmt! Welches $book-Buch genau?"
        else -> null
    }
    // Sprachmodell: "nah dran" oder "erkannt" ergänzt die Stichwort-Rückmeldung.
    val text = when (meaning) {
        Meaning.RECOGNIZED -> listOfNotNull(base, "Nach Bedeutung erkannt!").joinToString(" · ")
        Meaning.NEAR -> listOfNotNull(base, "Du bist nah dran!").joinToString(" · ")
        else -> base ?: "Kein Stichwort getroffen. Beschreib es mit anderen Worten."
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("descriptionResult")) {
        Icon(
            if (hit) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = null,
            tint = if (hit) colors.correct else colors.wrong,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (hit) colors.correct else colors.wrong,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("feedbackText"),
        )
    }
}

@Composable
private fun NextButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(56.dp)
            .testTag("nextStory"),
    ) {
        Text("Nächste Geschichte", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
    }
}

@Composable
private fun CenteredMessage(title: String, text: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAction) { Text(action) }
    }
}
