package com.herberthorst.bibelquiz.ui.settings

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import com.herberthorst.bibelquiz.ui.edit.NewCatalogDialog
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.BuildConfig
import com.herberthorst.bibelquiz.data.CatalogMeta
import com.herberthorst.bibelquiz.data.CatalogType
import com.herberthorst.bibelquiz.data.ThemeMode
import com.herberthorst.bibelquiz.data.AdvanceDelay
import com.herberthorst.bibelquiz.data.QuestionSize
import com.herberthorst.bibelquiz.ui.theme.QuoteStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.herberthorst.bibelquiz.ui.components.AppTopBar

private data class PickedFile(val name: String, val bytes: ByteArray)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    questionSize: QuestionSize,
    onQuestionSizeChange: (QuestionSize) -> Unit,
    advanceDelay: AdvanceDelay,
    onAdvanceDelayChange: (AdvanceDelay) -> Unit,
    showBook: Boolean,
    onShowBookChange: (Boolean) -> Unit,
    showScores: Boolean,
    onShowScoresChange: (Boolean) -> Unit,
    onProgressReset: () -> Unit,
    onOpenEdits: () -> Unit,
    onBack: () -> Unit,
    /** Bearbeiten-Ansicht eines Fragenkatalogs öffnen. */
    onOpenCatalog: (String) -> Unit = {},
    /** Karte „Rätsel-Geschichten“ (Excel laden/speichern, Editor). */
    storiesSection: (@Composable (SnackbarHostState) -> Unit)? = null,
) {
    val catalogs by viewModel.catalogs.collectAsStateWithLifecycle()
    val editCount by viewModel.editCount.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    var picked by remember { mutableStateOf<PickedFile?>(null) }
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }
    var excelHelp by remember { mutableStateOf(false) }
    var newCatalog by remember { mutableStateOf(false) }
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "katalog.json"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        picked = PickedFile(name, bytes)
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Einstellungen", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsCard("Darstellung") {
                SettingLabel("Farbschema")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    ThemeMode.entries.forEachIndexed { i, mode ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        ) { Text(mode.label) }
                    }
                }
                SettingLabel("Schriftgröße der Frage")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    QuestionSize.entries.forEachIndexed { i, size ->
                        SegmentedButton(
                            selected = questionSize == size,
                            onClick = { onQuestionSizeChange(size) },
                            shape = SegmentedButtonDefaults.itemShape(i, QuestionSize.entries.size),
                            icon = {},
                            modifier = Modifier.testTag("size_${size.name}"),
                        ) { Text("Aa", fontSize = (size.sp - 6).sp, fontFamily = FontFamily.Serif) }
                    }
                }
                Text(
                    "„Selig sind, die Frieden stiften …“",
                    style = QuoteStyle.copy(fontSize = questionSize.sp.sp, lineHeight = (questionSize.sp * 1.4f).sp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                SettingLabel("Weiter zur nächsten Frage nach")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    AdvanceDelay.entries.forEachIndexed { i, delay ->
                        SegmentedButton(
                            selected = advanceDelay == delay,
                            onClick = { onAdvanceDelayChange(delay) },
                            shape = SegmentedButtonDefaults.itemShape(i, AdvanceDelay.entries.size),
                            icon = {},
                            modifier = Modifier.testTag("delay_${delay.name}"),
                        ) { Text(delay.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Text(
                    if (advanceDelay == AdvanceDelay.MANUAL) "Nach dem Antworten erscheint ein „Weiter“-Button." else "Danach kommt die nächste Frage automatisch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
                )
            }

            SettingsCard("Quiz-Hilfen") {
                ListItem(
                    headlineContent = { Text("Bibelbuch anzeigen") },
                    supportingContent = { Text("Zeigt das Buch der Frage schon vor dem Tipp an") },
                    trailingContent = {
                        Switch(
                            checked = showBook,
                            onCheckedChange = onShowBookChange,
                            modifier = Modifier.testTag("showBookSwitch"),
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.clickable { onShowBookChange(!showBook) },
                )
            }

            SettingsCard("Fragenkataloge", "Mitgeliefert oder selbst importiert (Excel oder JSON).") {
                if (catalogs.isEmpty()) {
                    Text(
                        "Noch keine Kataloge installiert.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                catalogs.forEachIndexed { i, meta ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    val (count, books) = counts[meta.id] ?: (meta.questionCount to meta.books.size)
                    ListItem(
                        headlineContent = { Text(meta.title) },
                        supportingContent = {
                            Text("${if (meta.custom) "Eigene Kategorie" else meta.type} · $books Bücher · $count Fragen")
                        },
                        trailingContent = { Icon(Icons.Rounded.ChevronRight, contentDescription = "Bearbeiten") },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        modifier = Modifier.clickable { onOpenCatalog(meta.id) }.testTag("catalog_${meta.id}"),
                    )
                }
                FlowRow(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Importieren")
                    }
                    OutlinedButton(onClick = viewModel::restoreBundled) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Standard")
                    }
                    OutlinedButton(onClick = { newCatalog = true }, modifier = Modifier.testTag("newCatalog")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Neue Kategorie")
                    }
                }
                TextButton(
                    onClick = { excelHelp = true },
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp).testTag("excelHelpButton"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hilfe: So muss die Excel-Tabelle aussehen")
                }
            }

            if (storiesSection != null) {
                SettingsCard("Rätsel-Geschichten", "Als Excel-Tabelle laden und speichern oder direkt in der App bearbeiten.") {
                    storiesSection(snackbar)
                }
            }

            SettingsCard("Eigene Fragen & Änderungen", "Tippfehler korrigieren, Fragen hinzufügen, mit Freunden teilen.") {
                ListItem(
                    headlineContent = { Text("Fragen bearbeiten") },
                    supportingContent = {
                        Text(
                            if (editCount.first + editCount.second == 0) "Noch keine eigenen Änderungen"
                            else "${editCount.first} geändert · ${editCount.second} neu hinzugefügt",
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                    trailingContent = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.clickable(onClick = onOpenEdits).testTag("openEdits"),
                )
            }

            SettingsCard("Lernstand") {
                ListItem(
                    headlineContent = { Text("Punkte und Fehler anzeigen") },
                    supportingContent = { Text("Zähler für richtig/falsch, Serien und Rekorde in Quiz und Lernspielen") },
                    trailingContent = {
                        Switch(
                            checked = showScores,
                            onCheckedChange = onShowScoresChange,
                            modifier = Modifier.testTag("showScoresSwitch"),
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.clickable { onShowScoresChange(!showScores) },
                )
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(
                    icon = Icons.Rounded.Insights,
                    title = "Schwierigkeitsstufen zurücksetzen",
                    subtitle = "Alle Fragen wieder auf „Mittel“",
                    onClick = { confirm = ConfirmAction.ResetDifficulty },
                )
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Spielstände zurücksetzen",
                    subtitle = "Quiz-Runde und Rekorde der Lernspiele",
                    onClick = { confirm = ConfirmAction.ResetProgress },
                )
            }

            Text(
                "Bibel Quiz ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }

    picked?.let { file ->
        ImportDialog(
            file = file,
            catalogs = catalogs,
            onDismiss = { picked = null },
            onImport = { title, type, replaceId ->
                viewModel.import(file.name, file.bytes, title, type, replaceId)
                picked = null
            },
        )
    }

    if (newCatalog) {
        NewCatalogDialog(
            onCreate = { name, style, testament ->
                newCatalog = false
                viewModel.createCatalog(name, style, testament) { onOpenCatalog(it) }
            },
            onDismiss = { newCatalog = false },
        )
    }
    if (excelHelp) ExcelHelpDialog(onDismiss = { excelHelp = false })

    confirm?.let { action ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(action.title) },
            text = { Text(action.text) },
            confirmButton = {
                TextButton(onClick = {
                    when (action) {
                        is ConfirmAction.DeleteCatalog -> viewModel.delete(action.meta)
                        ConfirmAction.ResetDifficulty -> viewModel.resetDifficulty()
                        ConfirmAction.ResetProgress -> {
                            viewModel.resetProgress()
                            onProgressReset()
                        }
                    }
                    confirm = null
                }) { Text(action.confirm) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Abbrechen") } },
        )
    }
}

private sealed class ConfirmAction(val title: String, val text: String, val confirm: String) {
    class DeleteCatalog(val meta: CatalogMeta) :
        ConfirmAction("Katalog löschen?", "„${meta.title}“ wird entfernt. Über „Standard“ lassen sich mitgelieferte Kataloge wiederherstellen.", "Löschen")
    data object ResetDifficulty :
        ConfirmAction("Schwierigkeit zurücksetzen?", "Alle Fragen werden wieder auf die mittlere Stufe gesetzt.", "Zurücksetzen")
    data object ResetProgress :
        ConfirmAction("Spielstände zurücksetzen?", "Die laufende Quiz-Runde und die Rekorde werden gelöscht. Kataloge bleiben erhalten.", "Zurücksetzen")
}

@Composable
private fun SettingsCard(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
        }
        Spacer(Modifier.size(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.selectable(selected = false, onClick = onClick, role = Role.Button),
    )
}

@Composable
private fun ImportDialog(
    file: PickedFile,
    catalogs: List<CatalogMeta>,
    onDismiss: () -> Unit,
    onImport: (title: String, type: CatalogType, replaceId: String?) -> Unit,
) {
    var title by remember { mutableStateOf(file.name.substringBeforeLast('.')) }
    var type by remember { mutableStateOf(CatalogType.ZITATE) }
    var replaceId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Katalog importieren") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(file.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titel") }, singleLine = true)
                Text("Art der Fragen", style = MaterialTheme.typography.titleSmall)
                CatalogType.entries.forEach { t ->
                    RadioRow(selected = type == t, label = t.label) { type = t }
                }
                Text("Ziel", style = MaterialTheme.typography.titleSmall)
                RadioRow(selected = replaceId == null, label = "Als neuen Katalog hinzufügen") { replaceId = null }
                catalogs.forEach { meta ->
                    RadioRow(selected = replaceId == meta.id, label = "Ersetzen: ${meta.title}") {
                        replaceId = meta.id
                        title = meta.title
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onImport(title.trim(), type, replaceId) }, enabled = title.isNotBlank()) { Text("Importieren") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

@Composable
private fun RadioRow(selected: Boolean, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}
