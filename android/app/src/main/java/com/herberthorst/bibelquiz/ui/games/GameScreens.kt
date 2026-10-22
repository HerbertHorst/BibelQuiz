package com.herberthorst.bibelquiz.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.herberthorst.bibelquiz.games.InsertSortViewModel
import com.herberthorst.bibelquiz.games.formatDuration
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import kotlinx.coroutines.delay

/** "Bücher sortieren": alle 66 Bücher nacheinander in die wachsende Liste einordnen. */
@Composable
fun SortScreen(viewModel: InsertSortViewModel, onMenu: () -> Unit) {
    // Stoppuhr pausiert, solange die App im Hintergrund ist.
    LifecycleResumeEffect(viewModel) {
        viewModel.setVisible(true)
        onPauseOrDispose { viewModel.setVisible(false) }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "Bücher sortieren", onBack = onMenu) {
                IconButton(onClick = viewModel::restart) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Neu starten")
                }
            }
        },
    ) { padding ->
        InsertSortBody(viewModel, Modifier.padding(padding).fillMaxSize())
    }
}

/** Laufende Spielzeit; tickt nur, solange die Stoppuhr läuft. */
@Composable
internal fun StopwatchLabel(running: Boolean, elapsed: () -> Long, modifier: Modifier = Modifier) {
    var millis by remember { mutableLongStateOf(elapsed()) }
    LaunchedEffect(running) {
        millis = elapsed()
        while (running) {
            delay(1000 - millis % 1000)
            millis = elapsed()
        }
    }
    Row(modifier.testTag("stopwatch"), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(formatDuration(millis), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun NumberBadge(number: Int) {
    Box(
        Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text("$number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** "Zeit 3:12 · Bestzeit 2:50" (bzw. "Neue Bestzeit!") am Spielende. */
@Composable
internal fun TimeSummary(time: Long, bestTime: Long) {
    Text(
        if (bestTime >= 0 && time > bestTime) "Zeit ${formatDuration(time)} · Bestzeit ${formatDuration(bestTime)}"
        else "Zeit ${formatDuration(time)} · Neue Bestzeit!",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(top = 4.dp).testTag("timeSummary"),
    )
}
