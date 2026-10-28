package com.herberthorst.bibelquiz.ui.stories

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.herberthorst.bibelquiz.stories.StoriesUiState
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import com.herberthorst.bibelquiz.stories.Story
import com.herberthorst.bibelquiz.stories.StoryStatus
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Farben der Kacheln: blau = noch nicht gespielt, grün = erraten, gelb = aufgelöst ohne zu erraten. */
private data class TileColors(val accent: Color, val container: Color, val content: Color)

@Composable
private fun tileColors(status: StoryStatus): TileColors {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val quiz = LocalQuizColors.current
    return when (status) {
        StoryStatus.SOLVED -> TileColors(quiz.correct, quiz.correctContainer, quiz.onCorrectContainer)
        StoryStatus.GAVE_UP -> if (dark) TileColors(Color(0xFFFFC94D), Color(0xFF4A3A0A), Color(0xFFFFE7A8))
        else TileColors(Color(0xFFC99400), Color(0xFFFFF0C2), Color(0xFF3D2E00))
        StoryStatus.OPEN -> if (dark) TileColors(Color(0xFF8CB8FF), Color(0xFF1B3358), Color(0xFFD8E5FF))
        else TileColors(Color(0xFF2F6BD8), Color(0xFFDCE7FF), Color(0xFF0B2A5E))
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Alle Geschichten der Stufe als Kacheln zum Auswählen. */
@Composable
internal fun StoryOverview(state: StoriesUiState, viewModel: StoriesViewModel, onStartOver: () -> Unit) {
    val stories = state.playable
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("storyOverview"),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (state.allPlayed) AllDoneBanner(state, onStartOver) else Legend()
        }
        items(stories, key = { it.id }) { story ->
            StoryTile(story, state.status(story.id), viewModel.imageFile(story.imageBefore)) { viewModel.open(story.id) }
        }
    }
}

@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        for ((status, label) in listOf(StoryStatus.OPEN to "offen", StoryStatus.SOLVED to "erraten", StoryStatus.GAVE_UP to "aufgelöst")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(tileColors(status).accent, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AllDoneBanner(state: StoriesUiState, onStartOver: () -> Unit) {
    val colors = LocalQuizColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.correctContainer,
        contentColor = colors.onCorrectContainer,
        modifier = Modifier.fillMaxWidth().testTag("allDone"),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.correct, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Alle Geschichten gespielt!", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${state.solvedCount} von ${state.playable.size} erraten.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onStartOver, modifier = Modifier.testTag("newRound")) { Text("Neue Runde") }
        }
    }
}

@Composable
private fun StoryTile(story: Story, status: StoryStatus, image: File?, onClick: () -> Unit) {
    val colors = tileColors(status)
    val bitmap by produceState<ImageBitmap?>(null, image) { value = image?.let { loadThumbnail(it) } }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(2.dp, colors.accent),
        modifier = Modifier.testTag("storyTile_${story.id}"),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).background(MaterialTheme.colorScheme.surfaceContainer)) {
                bitmap?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
                val badge = when (status) {
                    StoryStatus.SOLVED -> Icons.Rounded.Check
                    StoryStatus.GAVE_UP -> Icons.Rounded.Visibility
                    StoryStatus.OPEN -> null
                }
                if (badge != null) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).background(colors.accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(badge, contentDescription = if (status == StoryStatus.SOLVED) "erraten" else "aufgelöst", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    story.teaser.ifBlank { "Rätsel-Geschichte" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // Der Titel verrät die Lösung, daher erst nach dem Spielen.
                if (status != StoryStatus.OPEN && story.title.isNotBlank() && story.title != story.teaser) {
                    Text(
                        story.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.content.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Verkleinert geladenes Vorschaubild, damit die Liste flüssig bleibt. */
private suspend fun loadThumbnail(file: File): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 360) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    }.getOrNull()
}
