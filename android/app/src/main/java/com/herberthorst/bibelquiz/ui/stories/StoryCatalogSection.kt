package com.herberthorst.bibelquiz.ui.stories

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

/**
 * Inhalt der Karte „Rätsel-Geschichten“ in der Katalog-Verwaltung: Excel laden und
 * speichern, Standard wiederherstellen und den Editor öffnen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryCatalogSection(viewModel: StoriesViewModel, snackbar: SnackbarHostState, onOpenEditor: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmRestore by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        viewModel.importXlsx(bytes)
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(XLSX_MIME)) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = runCatching {
                val bytes = viewModel.exportXlsx()
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
            }.isSuccess
            snackbar.showSnackbar(if (ok) "Excel-Datei gespeichert." else "Speichern hat nicht geklappt.")
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        viewModel.consumeMessage()
        snackbar.showSnackbar(message)
    }

    Column {
        if (state.meaningAvailable) {
            ListItem(
                headlineContent = { Text("Auch nach Bedeutung erkennen (Test)") },
                supportingContent = {
                    Text("Ein kleines Sprachmodell auf dem Handy erkennt Beschreibungen auch ohne passende Stichwörter. Ohne Internet.")
                },
                trailingContent = {
                    Switch(
                        checked = state.meaningEnabled,
                        onCheckedChange = viewModel::setMeaningRecognition,
                        modifier = Modifier.testTag("meaningSwitch"),
                    )
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier.clickable { viewModel.setMeaningRecognition(!state.meaningEnabled) },
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        ListItem(
            headlineContent = { Text("Geschichten bearbeiten") },
            supportingContent = {
                val counts = state.levels.joinToString(" · ") { l -> "${state.stories.count { it.level == l }} ${l.label.lowercase()}" }
                Text(if (state.stories.isEmpty()) "Keine Geschichten geladen" else "${state.stories.size} Geschichten ($counts)")
            },
            leadingContent = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
            trailingContent = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            modifier = Modifier.clickable(onClick = onOpenEditor).testTag("openStoryEdits"),
        )
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.testTag("storyExcelLoad")) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Excel laden")
            }
            OutlinedButton(
                onClick = { saver.launch("raetsel-geschichten.xlsx") },
                enabled = state.stories.isNotEmpty(),
                modifier = Modifier.testTag("storyExcelSave"),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Excel speichern")
            }
            OutlinedButton(onClick = { confirmRestore = true }, modifier = Modifier.testTag("storyRestore")) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Standard")
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Standard-Geschichten wiederherstellen?") },
            text = { Text("Eigene Änderungen und geladene Excel-Dateien werden durch die mitgelieferten Geschichten ersetzt.") },
            confirmButton = {
                TextButton(onClick = { confirmRestore = false; viewModel.restoreBundled() }) { Text("Wiederherstellen") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Abbrechen") } },
        )
    }
}
