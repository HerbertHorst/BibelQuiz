package com.herberthorst.bibelquiz.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import com.herberthorst.bibelquiz.games.TestamentMode
import com.herberthorst.bibelquiz.games.TestamentUiState
import com.herberthorst.bibelquiz.games.TestamentViewModel
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * "AT oder NT?": In der Mitte liegt ein Stapel Bücher. Das oberste Buch wird nach
 * oben in die AT-Kiste oder nach unten in die NT-Kiste gezogen (Antippen einer
 * Kiste geht auch). Richtig = grün und bleibt in der Kiste, falsch = rot und
 * wandert zurück in den Stapel.
 */
@Composable
fun TestamentScreen(viewModel: TestamentViewModel, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "AT oder NT?", onBack = onMenu) {
                IconButton(onClick = viewModel::restart) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Neu starten")
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TestamentMode.entries.forEachIndexed { i, mode ->
                    SegmentedButton(
                        selected = state.mode == mode,
                        onClick = { if (state.mode != mode) viewModel.setMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(i, TestamentMode.entries.size),
                    ) { Text(mode.label) }
                }
            }
            StatsRow(state)

            var hover by remember { mutableStateOf<Testament?>(null) }
            val feedback = state.feedback

            DropBox(
                testament = Testament.OT,
                books = state.placedOt,
                highlighted = hover == Testament.OT,
                newest = feedback?.takeIf { it.correct && it.answer == Testament.OT }?.book,
                onClick = { viewModel.assign(Testament.OT) },
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.fillMaxWidth().height(150.dp).zIndex(1f), contentAlignment = Alignment.Center) {
                if (state.finished) {
                    FinishedCard(state, onRestart = viewModel::restart)
                } else {
                    BookStack(
                        state = state,
                        onHover = { hover = it },
                        onDrop = { viewModel.assign(it) },
                    )
                }
            }
            DropBox(
                testament = Testament.NT,
                books = state.placedNt,
                highlighted = hover == Testament.NT,
                newest = feedback?.takeIf { it.correct && it.answer == Testament.NT }?.book,
                onClick = { viewModel.assign(Testament.NT) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatsRow(state: TestamentUiState) {
    val colors = LocalQuizColors.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Stat(Icons.Rounded.Check, "${state.correct}", colors.correct)
        Stat(Icons.Rounded.Close, "${state.wrong}", colors.wrong)
        Stat(Icons.Rounded.LocalFireDepartment, "Serie ${state.streak}", MaterialTheme.colorScheme.secondary)
        Stat(Icons.Rounded.EmojiEvents, "Beste ${state.bestStreak}", MaterialTheme.colorScheme.secondary)
        if (state.mode == TestamentMode.ALL) {
            Text(
                "noch ${state.deck.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Stat(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DropBox(
    testament: Testament,
    books: List<String>,
    highlighted: Boolean,
    newest: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalQuizColors.current
    val scheme = MaterialTheme.colorScheme
    val tint = if (testament == Testament.OT) scheme.primary else scheme.secondary
    val container by animateColorAsState(
        if (highlighted) tint.copy(alpha = 0.18f) else scheme.surfaceContainerLowest,
        label = "box",
    )
    Surface(
        onClick = onClick,
        color = container,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(if (highlighted) 3.dp else 1.5.dp, if (highlighted) tint else tint.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth().testTag("box_${testament.short}"),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = tint, shape = CircleShape) {
                    Text(
                        testament.short,
                        color = if (testament == Testament.OT) scheme.onPrimary else scheme.onSecondary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(testament.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${books.size}", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            if (books.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Bücher hierher ziehen",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            } else {
                FlowRow(
                    Modifier.verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (book in books) {
                        val isNew = book == newest
                        Surface(
                            color = if (isNew) colors.correct else colors.correctContainer,
                            contentColor = if (isNew) Color.White else colors.onCorrectContainer,
                            shape = CircleShape,
                        ) {
                            Text(
                                book,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookStack(
    state: TestamentUiState,
    onHover: (Testament?) -> Unit,
    onDrop: (Testament) -> Unit,
) {
    val book = state.current ?: return
    val colors = LocalQuizColors.current
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { 70.dp.toPx() }
    val offset = remember(book) { Animatable(Offset.Zero, Offset.VectorConverter) }
    // Rot aufleuchten, wenn das gerade abgelegte Buch falsch war.
    val lastWrong = state.feedback?.takeIf { !it.correct }
    var showWrong by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lastWrong?.id) {
        if (lastWrong != null) {
            showWrong = lastWrong.book
            kotlinx.coroutines.delay(900)
            showWrong = null
        }
    }

    fun target(y: Float): Testament? = when {
        y < -threshold -> Testament.OT
        y > threshold -> Testament.NT
        else -> null
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Hinweise links und rechts
        Column(Modifier.align(Alignment.CenterStart), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = scheme.primary)
            Text("AT", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
            Spacer(Modifier.height(8.dp))
            Text("NT", style = MaterialTheme.typography.labelMedium, color = scheme.secondary)
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = scheme.secondary)
        }
        // Angedeuteter Stapel: Rückseiten ohne Titel, damit man nicht vorausschaut.
        val behind = minOf(2, state.deck.size - 1)
        for (i in behind downTo 1) {
            Surface(
                color = scheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .size(width = 230.dp, height = 96.dp)
                    .offset(y = (i * 7).dp)
                    .graphicsLayer { scaleX = 1f - i * 0.05f },
            ) {}
        }
        val wrong = showWrong != null
        val cardColor by animateColorAsState(
            if (wrong) colors.wrongContainer else scheme.surfaceContainerLowest,
            animationSpec = tween(150),
            label = "card",
        )
        Surface(
            color = cardColor,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(2.dp, if (wrong) colors.wrong else scheme.outlineVariant),
            modifier = Modifier
                .offset { IntOffset(offset.value.x.roundToInt(), offset.value.y.roundToInt()) }
                .size(width = 240.dp, height = 96.dp)
                .rotate(offset.value.x / 40f)
                .shadow(if (offset.value != Offset.Zero) 12.dp else 3.dp, MaterialTheme.shapes.large)
                .testTag("currentBook")
                .pointerInput(book) {
                    detectDragGestures(
                        onDragEnd = {
                            val t = target(offset.value.y)
                            onHover(null)
                            scope.launch {
                                if (t == null) {
                                    offset.animateTo(Offset.Zero, spring())
                                } else {
                                    haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    onDrop(t)
                                }
                            }
                        },
                        onDragCancel = {
                            onHover(null)
                            scope.launch { offset.animateTo(Offset.Zero, spring()) }
                        },
                    ) { change, drag ->
                        change.consume()
                        scope.launch {
                            offset.snapTo(offset.value + drag)
                            val t = target(offset.value.y)
                            onHover(t)
                        }
                    }
                },
        ) {
            Column(
                Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    showWrong ?: book,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = if (wrong) colors.onWrongContainer else scheme.onSurface,
                )
                if (showWrong != null) {
                    Text(
                        "Falsch – kommt später nochmal",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.wrong,
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishedCard(state: TestamentUiState, onRestart: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Alle 66 Bücher sortiert!", style = MaterialTheme.typography.titleLarge)
            Text(
                if (state.wrong == 0) "Ohne einen einzigen Fehler." else "${state.wrong} Fehler unterwegs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = onRestart) { Text("Nochmal") }
        }
    }
}
