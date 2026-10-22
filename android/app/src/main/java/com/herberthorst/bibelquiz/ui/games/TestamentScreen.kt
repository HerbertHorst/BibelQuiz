package com.herberthorst.bibelquiz.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.runtime.key
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import com.herberthorst.bibelquiz.data.BibleBooks
import kotlinx.coroutines.coroutineScope
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import com.herberthorst.bibelquiz.games.TestamentFeedback
import com.herberthorst.bibelquiz.games.TestamentMode
import com.herberthorst.bibelquiz.games.TestamentUiState
import com.herberthorst.bibelquiz.games.TestamentViewModel
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import com.herberthorst.bibelquiz.ui.components.LocalShowScores
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * "AT oder NT?": In der Mitte liegen mehrere Bücher zur Auswahl. Ein Buch wird nach
 * oben in die AT-Kiste oder nach unten in die NT-Kiste gezogen (oder antippen und
 * dann die Kiste antippen). Richtig = grün und bleibt in der Kiste, falsch = rot und
 * wandert zurück in den verdeckten Stapel. Freie Plätze rücken von dort nach.
 */
@Composable
fun TestamentScreen(viewModel: TestamentViewModel, onMenu: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Stoppuhr pausiert, solange die App im Hintergrund ist.
    LifecycleResumeEffect(viewModel) {
        viewModel.setVisible(true)
        onPauseOrDispose { viewModel.setVisible(false) }
    }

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
            if (LocalShowScores.current || state.mode == TestamentMode.ALL) StatsRow(state, viewModel::elapsed)

            var hover by remember { mutableStateOf<Testament?>(null) }
            var otRect by remember { mutableStateOf(Rect.Zero) }
            var ntRect by remember { mutableStateOf(Rect.Zero) }
            val inset = with(LocalDensity.current) { 28.dp.toPx() }
            // Zielpunkt für "Reinschweben": mittig an der Kante der Kiste zur Mitte hin.
            fun boxEdge(t: Testament): Offset =
                if (t == Testament.OT) Offset(otRect.center.x, otRect.bottom - inset) else Offset(ntRect.center.x, ntRect.top + inset)
            var selected by remember { mutableStateOf<Int?>(null) }
            val feedback = state.feedback
            fun assignSelected(t: Testament) {
                val slot = selected ?: return
                selected = null
                viewModel.assign(slot, t)
            }

            DropBox(
                testament = Testament.OT,
                books = state.placedOt,
                highlighted = hover == Testament.OT,
                newest = feedback?.takeIf { it.correct && it.answer == Testament.OT }?.book,
                onClick = { assignSelected(Testament.OT) },
                modifier = Modifier.weight(1f).onGloballyPositioned { otRect = it.boundsInRoot() },
            )
            Box(Modifier.fillMaxWidth().height(150.dp).zIndex(1f), contentAlignment = Alignment.Center) {
                if (state.finished) {
                    FinishedCard(state, onRestart = viewModel::restart)
                } else {
                    BookHand(
                        state = state,
                        selected = selected,
                        onSelect = { selected = if (selected == it) null else it },
                        onHover = { hover = it },
                        boxEdge = ::boxEdge,
                        onDrop = { slot, t ->
                            selected = null
                            viewModel.assign(slot, t)
                        },
                    )
                }
            }
            DropBox(
                testament = Testament.NT,
                books = state.placedNt,
                highlighted = hover == Testament.NT,
                newest = feedback?.takeIf { it.correct && it.answer == Testament.NT }?.book,
                onClick = { assignSelected(Testament.NT) },
                modifier = Modifier.weight(1f).onGloballyPositioned { ntRect = it.boundsInRoot() },
            )
        }
    }
}

@Composable
private fun StatsRow(state: TestamentUiState, elapsed: () -> Long) {
    val colors = LocalQuizColors.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalShowScores.current) {
            Stat(Icons.Rounded.Check, "${state.correct}", colors.correct)
            Stat(Icons.Rounded.Close, "${state.wrong}", colors.wrong)
            Stat(Icons.Rounded.LocalFireDepartment, "Serie ${state.streak}", MaterialTheme.colorScheme.secondary)
            // Bei "Alle 66 Bücher" zählt die Zeit, im Endlos-Modus die beste Serie.
            if (state.mode == TestamentMode.ALL) {
                StopwatchLabel(state.timer.running, elapsed)
            } else {
                Stat(Icons.Rounded.EmojiEvents, "Beste ${state.bestStreak}", MaterialTheme.colorScheme.secondary)
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (state.mode == TestamentMode.ALL) {
            Text(
                "noch ${state.remaining}",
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
                        // Neues Buch steht in Bibel-Reihenfolge, evtl. außerhalb des sichtbaren Bereichs.
                        val requester = remember { BringIntoViewRequester() }
                        if (isNew) LaunchedEffect(book) { requester.bringIntoView() }
                        Surface(
                            color = if (isNew) colors.correct else colors.correctContainer,
                            contentColor = if (isNew) Color.White else colors.onCorrectContainer,
                            shape = CircleShape,
                            modifier = Modifier.bringIntoViewRequester(requester),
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
private fun BookHand(
    state: TestamentUiState,
    selected: Int?,
    onSelect: (Int) -> Unit,
    onHover: (Testament?) -> Unit,
    boxEdge: (Testament) -> Offset,
    onDrop: (Int, Testament) -> Unit,
) {
    var active by remember { mutableStateOf<Int?>(null) }
    val deals = remember { mutableStateMapOf<Int, Int>() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            state.hand.forEachIndexed { slot, book ->
                Box(
                    Modifier.weight(1f).height(96.dp).zIndex(if (active == slot) 2f else 0f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (book == null) {
                        Surface(
                            color = Color.Transparent,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxSize(),
                        ) {}
                    } else {
                        // Ein falsch zugeordnetes Buch kann in denselben Platz zurückkommen
                        // (wenn nichts anderes mehr nachrückt): dann frische Karte statt der weggeflogenen.
                        key(book, deals[slot]) {
                            BookSlot(
                                slot = slot,
                                book = book,
                                selected = selected == slot,
                                onSelect = { onSelect(slot) },
                                onActive = { on -> active = if (on) slot else if (active == slot) null else active },
                                onHover = onHover,
                                boxEdge = boxEdge,
                                onDrop = {
                                    deals[slot] = (deals[slot] ?: 0) + 1
                                    onDrop(slot, it)
                                },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.KeyboardArrowUp, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text("AT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "  Buch ziehen  ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("NT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Eine Buchkarte. Beim Ziehen klebt sie direkt am Finger. Richtig: sie schwebt
 * schrumpfend an die Kante der Kiste und taucht dort ein. Falsch: sie wird rot,
 * rüttelt an Ort und Stelle und fliegt seitlich aus dem Bildschirm.
 */
@Composable
private fun BookSlot(
    slot: Int,
    book: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onActive: (Boolean) -> Unit,
    onHover: (Testament?) -> Unit,
    boxEdge: (Testament) -> Offset,
    onDrop: (Testament) -> Unit,
) {
    val colors = LocalQuizColors.current
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val threshold = with(density) { 70.dp.toPx() }
    val screenWidth = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

    // Fingerposition direkt als State: keine Verzögerung, kein Wegdriften.
    var drag by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    var restCenter by remember { mutableStateOf(Offset.Zero) }
    val anim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scale = remember { Animatable(0.6f) }
    val fade = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }

    // Neues Buch erscheint mit kleinem Aufploppen.
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }

    fun target(y: Float): Testament? = when {
        y < -threshold -> Testament.OT
        y > threshold -> Testament.NT
        else -> null
    }

    fun release() {
        val t = target(drag.y)
        dragging = false
        scope.launch {
            anim.snapTo(drag)
            if (t == null) {
                onHover(null)
                anim.animateTo(Offset.Zero, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
                onActive(false)
                return@launch
            }
            leaving = true
            if (BibleBooks.testamentOf(book) == t) {
                haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                // An die Kante der Kiste schweben, kleiner werden und eintauchen.
                val goal = boxEdge(t) - restCenter
                coroutineScope {
                    launch { anim.animateTo(goal, tween(320, easing = FastOutSlowInEasing)) }
                    launch { scale.animateTo(0.25f, tween(320, easing = FastOutSlowInEasing)) }
                    launch { fade.animateTo(0f, tween(140, delayMillis = 200)) }
                }
            } else {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                wrong = true
                // Nur die Karte rüttelt, dort wo sie losgelassen wurde.
                val here = anim.value
                for (dx in listOf(18f, -16f, 12f, -9f, 5f, 0f)) anim.animateTo(here + Offset(dx, 0f), tween(40))
                val side = if (here.x + restCenter.x < screenWidth / 2) -1f else 1f
                coroutineScope {
                    launch { anim.animateTo(Offset(side * screenWidth, here.y - threshold * 0.3f), tween(300, easing = FastOutLinearInEasing)) }
                    launch { tilt.animateTo(side * 25f, tween(300)) }
                }
            }
            onHover(null)
            onActive(false)
            onDrop(t)
        }
    }

    val cardColor by animateColorAsState(
        when {
            wrong -> colors.wrongContainer
            selected -> scheme.primaryContainer
            else -> scheme.surfaceContainerLowest
        },
        animationSpec = tween(120),
        label = "card",
    )
    val position = if (dragging) drag else anim.value
    Surface(
        color = cardColor,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(2.dp, if (wrong) colors.wrong else if (selected) scheme.primary else scheme.outlineVariant),
        shadowElevation = if (dragging || leaving) 10.dp else 2.dp,
        modifier = Modifier
            .onGloballyPositioned { restCenter = it.boundsInRoot().center }
            .offset { IntOffset(position.x.roundToInt(), position.y.roundToInt()) }
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                alpha = fade.value
                rotationZ = tilt.value
            }
            .fillMaxSize()
            .testTag("handCard$slot")
            .pointerInput(book) {
                detectTapGestures { if (!leaving) onSelect() }
            }
            .pointerInput(book) {
                detectDragGestures(
                    onDragStart = {
                        if (leaving) return@detectDragGestures
                        scope.launch { anim.stop() }
                        drag = anim.value
                        dragging = true
                        onActive(true)
                    },
                    onDragEnd = { if (dragging) release() },
                    onDragCancel = { if (dragging) release() },
                ) { change, amount ->
                    if (!dragging) return@detectDragGestures
                    change.consume()
                    drag += amount
                    onHover(target(drag.y))
                }
            },
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // "1. Korinther" nicht nach der Zahl umbrechen und Wörter nie trennen: lieber kleiner.
            val label = book.replace(". ", ".\u00A0")
            BasicText(
                label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = if (wrong) colors.onWrongContainer else scheme.onSurface,
                ),
                maxLines = if (' ' in label) 2 else 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 18.sp),
            )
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
                when {
                    !LocalShowScores.current -> "Gut gemacht!"
                    state.wrong == 0 -> "Ohne einen einzigen Fehler."
                    else -> "${state.wrong} Fehler unterwegs."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
            )
            if (LocalShowScores.current) TimeSummary(state.timer.elapsed(0), state.bestTime)
            Spacer(Modifier.height(10.dp))
            Button(onClick = onRestart) { Text("Nochmal") }
        }
    }
}
