package com.herberthorst.bibelquiz.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.CatalogBooks
import com.herberthorst.bibelquiz.data.CatalogMeta
import com.herberthorst.bibelquiz.data.CatalogType
import androidx.compose.material3.RadioButton
import com.herberthorst.bibelquiz.data.QuestionContent
import com.herberthorst.bibelquiz.data.QuestionEdit
import com.herberthorst.bibelquiz.ui.components.AppTopBar

/**
 * Bearbeiten-Ansicht eines Fragenkatalogs: Suche und Buch-Filter über seine Fragen,
 * neue Frage, Verlauf der eigenen Änderungen und Löschen des ganzen Katalogs.
 */
@Composable
fun CatalogEditScreen(viewModel: EditsViewModel, catalogId: String, onBack: () -> Unit) {
    val catalogs by viewModel.catalogs.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val edits by viewModel.edits.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val meta = catalogs.firstOrNull { it.id == catalogId }
    val own = remember(questions, catalogId) { questions.orEmpty().filter { it.catalogId == catalogId } }
    val books = remember(own) { BibleBooks.group(own.map { it.book }).flatMap { it.books } }
    var query by remember { mutableStateOf("") }
    var book by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<EditorTarget?>(null) }
    var history by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val catalogEdits = edits.filter { it.catalogId == catalogId }

    LaunchedEffect(catalogId) { viewModel.refreshCatalogs() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = meta?.title ?: "Katalog",
                subtitle = "${own.size} Fragen · ${books.size} Bücher",
                onBack = onBack,
            ) {
                IconButton(onClick = { history = true }, modifier = Modifier.testTag("catalogHistory")) {
                    Icon(Icons.Rounded.History, contentDescription = "Verlauf")
                }
                IconButton(onClick = { confirmDelete = true }, enabled = meta != null, modifier = Modifier.testTag("deleteCatalog")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Katalog löschen")
                }
            }
        },
        floatingActionButton = {
            if (meta != null) {
                ExtendedFloatingActionButton(
                    onClick = { editing = EditorTarget(null, catalogId, book.orEmpty(), QuestionContent("", emptyList(), emptyList())) },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Neue Frage") },
                    modifier = Modifier.testTag("addCatalogQuestion"),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val needle = query.trim().lowercase()
        val shown = own.filter { q ->
            (book == null || q.book == book) &&
                (needle.isEmpty() || q.text.lowercase().contains(needle) || q.choices.any { it.lowercase().contains(needle) })
        }
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Frage oder Antwort suchen …") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Suche leeren") }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("searchCatalog"),
                )
            }
            if (books.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = book == null, onClick = { book = null }, label = { Text("Alle") }) }
                        items(books) { b ->
                            FilterChip(selected = book == b, onClick = { book = if (book == b) null else b }, label = { Text(b) })
                        }
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (own.isEmpty()) "Noch keine Fragen. Tippe auf „Neue Frage“." else "Keine Treffer",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(shown, key = { it.key }) { q ->
                QuestionRow(q, onClick = { editing = EditorTarget.existing(q) })
            }
        }
    }

    editing?.let { target -> QuestionEditorHost(viewModel, target, onClose = { editing = null }) }
    if (history) {
        QuestionHistoryDialog(
            title = meta?.title ?: "Katalog",
            edits = catalogEdits,
            onUndo = viewModel::revert,
            onDismiss = { history = false },
        )
    }
    if (confirmDelete && meta != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Katalog wirklich löschen?") },
            text = {
                Text(
                    "Bist du sicher? „${meta.title}“ mit ${own.size} Fragen wird komplett gelöscht, " +
                        "auch deine Änderungen und eigenen Fragen darin." +
                        if (meta.custom) "" else " Über „Standard“ lässt sich der mitgelieferte Katalog wiederherstellen.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteCatalog(catalogId)
                        onBack()
                    },
                    modifier = Modifier.testTag("confirmDeleteCatalog"),
                ) { Text("Löschen", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}

/** Verlauf: eigene Änderungen und neue Fragen eines Katalogs, neueste zuerst, jeweils rückgängig zu machen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionHistoryDialog(title: String, edits: List<QuestionEdit>, onUndo: (String) -> Unit, onDismiss: () -> Unit) {
    var undo by remember { mutableStateOf<QuestionEdit?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Verlauf")
                            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Schließen") } },
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            LazyColumn(
                Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (edits.isEmpty()) {
                    item { Text("Noch keine Änderungen in diesem Katalog.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(edits.sortedByDescending { it.changedAt }, key = { it.id }) { edit ->
                    HistoryRow(
                        heading = "${edit.book} · ${if (edit.added) "neue Frage" else "geändert"} · ${formatDate(edit.changedAt)}",
                        undoLabel = if (edit.added) "Frage löschen" else "Rückgängig",
                        onUndo = { undo = edit },
                        tag = "historyRow",
                    ) {
                        val original = edit.original
                        if (original == null) {
                            ContentPreview(edit.content)
                        } else {
                            for (line in describeChanges(original, edit.content)) Text(line, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
    undo?.let { edit ->
        AlertDialog(
            onDismissRequest = { undo = null },
            title = { Text(if (edit.added) "Eigene Frage löschen?" else "Änderung rückgängig machen?") },
            text = { Text(if (edit.added) "Die Frage wird entfernt." else "Die Frage bekommt wieder ihren ursprünglichen Inhalt.") },
            confirmButton = {
                TextButton(onClick = { undo = null; onUndo(edit.id) }, modifier = Modifier.testTag("confirmUndo")) {
                    Text(if (edit.added) "Löschen" else "Rückgängig")
                }
            },
            dismissButton = { TextButton(onClick = { undo = null }) { Text("Abbrechen") } },
        )
    }
}

/** Ein Eintrag im Verlauf (Fragen und Rätsel-Geschichten). */
@Composable
fun HistoryRow(heading: String, undoLabel: String, onUndo: () -> Unit, tag: String, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(heading, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            content()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = onUndo) { Text(undoLabel) }
            }
        }
    }
}

/** Neue eigene Kategorie: Name, Art der Fragen und erlaubte Bücher (AT, NT oder alle). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCatalogDialog(onCreate: (name: String, style: CatalogType, testament: String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(CatalogType.ALLGEMEIN) }
    var testament by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Neue Kategorie") },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Abbrechen") } },
                    actions = {
                        TextButton(
                            onClick = { onCreate(name, style, testament) },
                            enabled = name.isNotBlank(),
                            modifier = Modifier.testTag("createCatalog"),
                        ) { Text("Anlegen") }
                    },
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name, z. B. Gleichnisse") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("newCatalogName"),
                )
                Text("Art der Fragen", style = MaterialTheme.typography.titleSmall)
                for (type in CatalogType.entries) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = style == type, onClick = { style = type })
                        Text(type.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text("Welche Bücher stehen zur Auswahl?", style = MaterialTheme.typography.titleSmall)
                val options = listOf("AT" to "Altes Testament", "NT" to "Neues Testament", "" to "Alle")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((value, label) in options) {
                        FilterChip(
                            selected = testament == value,
                            onClick = { testament = value },
                            label = { Text(label) },
                            modifier = Modifier.testTag("newCatalogTestament_${value.ifEmpty { "alle" }}"),
                        )
                    }
                }
                val count = CatalogBooks.allowed(CatalogMeta("", "", "", testament = testament), emptyList()).size
                Text(
                    "$count Bücher zur Auswahl. Die Kategorie erscheint im Quiz unter ihrem Namen, sobald sie Fragen hat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
