package com.herberthorst.bibelquiz.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.Screen
import com.herberthorst.bibelquiz.games.InsertSortViewModel
import com.herberthorst.bibelquiz.games.formatDuration
import com.herberthorst.bibelquiz.games.TestamentViewModel
import com.herberthorst.bibelquiz.quiz.QuizViewModel
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import com.herberthorst.bibelquiz.ui.components.LocalShowScores
import com.herberthorst.bibelquiz.ui.quiz.summary
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors

@Composable
fun MenuScreen(
    quizViewModel: QuizViewModel,
    sortViewModel: InsertSortViewModel,
    testamentViewModel: TestamentViewModel,
    storiesViewModel: StoriesViewModel,
    onOpen: (Screen) -> Unit,
) {
    val quiz by quizViewModel.state.collectAsStateWithLifecycle()
    val sort by sortViewModel.state.collectAsStateWithLifecycle()
    val testament by testamentViewModel.state.collectAsStateWithLifecycle()
    val stories by storiesViewModel.state.collectAsStateWithLifecycle()
    val summary = remember(quiz.filter, quiz.total) { quiz.filter.summary(quizViewModel.allQuestions) }
    val showScores = LocalShowScores.current
    val quizProgress = when {
        quiz.loading -> "Fragen werden geladen …"
        quiz.noQuestions -> "Keine Fragen für diese Auswahl"
        quiz.finished && showScores -> "Runde geschafft: ${quiz.correct} von ${quiz.answered} richtig"
        quiz.finished -> "Runde geschafft"
        else -> "Noch ${quiz.remaining + 1} von ${quiz.total} Fragen in dieser Runde"
    }

    // Alles mittig auf dem Bildschirm; bei wenig Platz scrollbar.
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Header()
            QuizHeroCard(summary = summary, progress = quizProgress, onClick = { onOpen(Screen.QUIZ) })
            Text(
                "Lernspiele",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            )
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GameCard(
                    title = "Bücher sortieren",
                    description = "Ordne alle 66 Bücher in die richtige Reihenfolge",
                    icon = Icons.Rounded.SwapVert,
                    record = if (!showScores) null else if (sort.bestTime >= 0) "Bestzeit: ${formatDuration(sort.bestTime)}" else "Noch kein Rekord",
                    tint = MaterialTheme.colorScheme.primaryContainer,
                    onTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { onOpen(Screen.SORT) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                GameCard(
                    title = "AT oder NT?",
                    description = "Ziehe die Bücher in die richtige Kiste",
                    icon = Icons.Rounded.ViewAgenda,
                    record = if (!showScores) null else if (testament.bestStreak > 0) "Beste Serie: ${testament.bestStreak}" else "Noch kein Rekord",
                    tint = MaterialTheme.colorScheme.secondaryContainer,
                    onTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { onOpen(Screen.TESTAMENT) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            StoriesCard(
                record = if (!showScores || stories.stories.isEmpty()) null else "${stories.solvedCount} von ${stories.stories.size} gelöst",
                onClick = { onOpen(Screen.STORIES) },
            )
            SettingsRow(onClick = { onOpen(Screen.SETTINGS) })
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(LocalQuizColors.current.heroStart),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = null,
                tint = Color(0xFFE6B04F),
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Bibel Quiz", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Wie gut kennst du die Bibel?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuizHeroCard(summary: String, progress: String, onClick: () -> Unit) {
    val colors = LocalQuizColors.current
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)))
                .padding(22.dp),
        ) {
            Text(
                "ENDLOS-QUIZ",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFF1CF85),
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text("Weiterspielen", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
            }
            Spacer(Modifier.height(4.dp))
            Text(progress, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6B04F), contentColor = Color(0xFF2A1D00)),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Los geht's", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GameCard(
    title: String,
    description: String,
    icon: ImageVector,
    record: String?,
    tint: Color,
    onTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Box(
                Modifier.size(44.dp).clip(MaterialTheme.shapes.medium).background(tint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = onTint)
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (record == null) return@Column
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    record,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Breite Karte für die Rätsel-Geschichten (unter den beiden kleinen Lernspielen). */
@Composable
private fun StoriesCard(record: String?, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("storiesCard"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Rätsel-Geschichten", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Hör die Geschichte und finde Buch und Kapitel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (record != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(record, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsRow(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Einstellungen & Kataloge", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Design, eigene Fragen importieren, Lernstand",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
