package com.herberthorst.bibelquiz.ui.edit

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.CatalogBooks
import com.herberthorst.bibelquiz.data.MergePlan
import com.herberthorst.bibelquiz.data.Question
import com.herberthorst.bibelquiz.data.QuestionEdit
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Öffnet den Editor für [target] und speichert über das [EditsViewModel]. */
@Composable
fun QuestionEditorHost(viewModel: EditsViewModel, target: EditorTarget, onClose: () -> Unit) {
    val catalogs by viewModel.catalogs.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val edits by viewModel.edits.collectAsStateWithLifecycle()
    var newCatalog by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<String?>(null) }
    val q = target.question
    QuestionEditorDialog(
        target = target,
        catalogs = catalogs,
        books = { id ->
            CatalogBooks.allowed(catalogs.firstOrNull { it.id == id }, questions.orEmpty().filter { it.catalogId == id }.map { it.book })
        },
        canRevert = q != null && edits.any { it.id == q.key },
        onSave = { content, catalogId, book ->
            viewModel.save(target, content, catalogId, book)
            onClose()
        },
        onRevert = {
            q?.let { viewModel.revert(it.key) }
            onClose()
        },
        onDismiss = onClose,
        onNewCatalog = { newCatalog = true },
        selectCatalog = created,
    )
    if (newCatalog) {
        NewCatalogDialog(
            onCreate = { name, style, testament ->
                newCatalog = false
                viewModel.createCatalog(name, style, testament) { created = it }
            },
            onDismiss = { newCatalog = false },
        )
    }
}

/**
 * "Fragen bearbeiten": Suche über alle Fragen, Liste der eigenen Änderungen und
 * neuen Fragen, Teilen und Laden von Änderungen (mit Zusammenführen).
 */
@Composable
fun EditsScreen(viewModel: EditsViewModel, onBack: () -> Unit) {
    val edits by viewModel.edits.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val merge by viewModel.merge.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<EditorTarget?>(null) }
    val byKey = remember(questions) { questions.orEmpty().associateBy { it.key } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let(viewModel::importShared)
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "Fragen bearbeiten", onBack = onBack) {
                IconButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.testTag("importEdits")) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = "Änderungen laden")
                }
                IconButton(
                    onClick = { shareEdits(context, viewModel.exportText()) },
                    enabled = edits.isNotEmpty(),
                    modifier = Modifier.testTag("shareEdits"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Änderungen teilen")
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val first = viewModel.catalogs.value.firstOrNull()?.id.orEmpty()
                    editing = EditorTarget(null, first, "", com.herberthorst.bibelquiz.data.QuestionContent("", emptyList(), emptyList()))
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Neue Frage") },
                modifier = Modifier.testTag("addQuestion"),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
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
                    modifier = Modifier.fillMaxWidth().testTag("searchQuestions"),
                )
            }
            if (query.trim().length >= 2) {
                val needle = query.trim().lowercase()
                val hits = questions.orEmpty().filter { q ->
                    q.text.lowercase().contains(needle) || q.choices.any { it.lowercase().contains(needle) }
                }
                item { SectionTitle(if (hits.isEmpty()) "Keine Treffer" else "${hits.size} Treffer – antippen zum Bearbeiten") }
                items(hits.take(100), key = { "hit:" + it.key }) { q ->
                    QuestionRow(q, onClick = { editing = EditorTarget.existing(q) })
                }
            } else {
                val changed = edits.filter { !it.added }.sortedByDescending { it.changedAt }
                val added = edits.filter { it.added }.sortedByDescending { it.changedAt }
                item {
                    Text(
                        "Mitgelieferte Fragen bleiben unverändert gespeichert; deine Änderungen liegen darüber und lassen sich jederzeit zurücknehmen oder mit Freunden teilen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item { SectionTitle("Geändert (${changed.size})") }
                if (changed.isEmpty()) item { EmptyHint("Noch nichts geändert. Suche eine Frage oder tippe im Quiz auf den Stift.") }
                items(changed, key = { "edit:" + it.id }) { edit ->
                    EditRow(edit, onClick = { byKey[edit.id]?.let { editing = EditorTarget.existing(it) } })
                }
                item { SectionTitle("Neu hinzugefügt (${added.size})") }
                if (added.isEmpty()) item { EmptyHint("Noch keine eigenen Fragen.") }
                items(added, key = { "add:" + it.id }) { edit ->
                    EditRow(edit, onClick = { byKey[edit.id]?.let { editing = EditorTarget.existing(it) } })
                }
            }
        }
    }

    editing?.let { target -> QuestionEditorHost(viewModel, target, onClose = { editing = null }) }
    merge?.let { plan -> MergeDialog(plan, onDone = viewModel::resolve, onCancel = viewModel::cancelMerge) }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun QuestionRow(q: Question, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                q.book + when {
                    q.added -> " · eigene Frage"
                    q.edited -> " · geändert"
                    else -> ""
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(q.text, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Eine Änderung mit Vorher/Nachher, damit nachvollziehbar ist, was anders ist. */
@Composable
private fun EditRow(edit: QuestionEdit, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("editRow"),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "${edit.book} · ${formatDate(edit.changedAt)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            val original = edit.original
            if (original == null) {
                ContentPreview(edit.content)
            } else {
                for (line in describeChanges(original, edit.content)) {
                    Text(line, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Kurze Beschreibung, was sich gegenüber dem Original geändert hat. */
fun describeChanges(before: com.herberthorst.bibelquiz.data.QuestionContent, after: com.herberthorst.bibelquiz.data.QuestionContent): List<String> {
    val lines = mutableListOf<String>()
    if (before.question != after.question) lines += "Frage: „${before.question}“ → „${after.question}“"
    val n = maxOf(before.choices.size, after.choices.size)
    for (i in 0 until n) {
        val b = before.choices.getOrNull(i)
        val a = after.choices.getOrNull(i)
        val letter = 'A' + i
        when {
            b == null -> lines += "Antwort $letter neu: „$a“"
            a == null -> lines += "Antwort $letter entfernt: „$b“"
            a != b -> lines += "Antwort $letter: „$b“ → „$a“"
        }
    }
    if (before.correct.toSet() != after.correct.toSet()) {
        fun letters(c: List<Int>) = c.sorted().joinToString(", ") { ('A' + it).toString() }
        lines += "Richtig: ${letters(before.correct)} → ${letters(after.correct)}"
    }
    if (before.passage != after.passage) lines += "Bibelstelle: „${before.passage}“ → „${after.passage}“"
    return lines.ifEmpty { listOf("Keine inhaltliche Änderung") }
}

internal fun formatDate(millis: Long): String =
    if (millis <= 0) "" else DateFormat.getDateInstance(DateFormat.MEDIUM, java.util.Locale.GERMANY).format(Date(millis))

/** Schickt die Änderungen als Datei über das Teilen-Menü (Messenger, E-Mail …). */
private fun shareEdits(context: android.content.Context, json: String) {
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "bibelquiz-aenderungen.json").apply { writeText(json) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Bibel Quiz: meine Fragen-Änderungen")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Änderungen teilen").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/**
 * Zusammenführen: Beide haben dieselbe Frage geändert. Für jede Frage wird
 * meine und die fremde Version gezeigt; man tippt die an, die bleiben soll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeDialog(plan: MergePlan, onDone: (Set<String>) -> Unit, onCancel: () -> Unit) {
    val choice = remember { mutableStateMapOf<String, Boolean>() } // id -> fremde Version?
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Änderungen zusammenführen") },
                    navigationIcon = { IconButton(onClick = onCancel) { Icon(Icons.Rounded.Close, "Abbrechen") } },
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Button(
                        onClick = { onDone(choice.filterValues { it }.keys) },
                        enabled = choice.size == plan.conflicts.size,
                        modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("mergeDone"),
                    ) {
                        Text(
                            if (choice.size == plan.conflicts.size) "Übernehmen"
                            else "Noch ${plan.conflicts.size - choice.size} Frage(n) entscheiden",
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    buildString {
                        append("${plan.conflicts.size} Frage(n) wurden bei euch beiden unterschiedlich geändert. Tippe jeweils an, welche Version bleiben soll.")
                        if (plan.incoming.isNotEmpty()) append(" ${plan.incoming.size} weitere Änderung(en) werden ohne Rückfrage übernommen.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                plan.conflicts.forEachIndexed { i, (mine, theirs) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${i + 1}. ${mine.book}", style = MaterialTheme.typography.titleSmall)
                        VersionCard("Meine Version", mine, selected = choice[mine.id] == false, tag = "mine$i") { choice[mine.id] = false }
                        VersionCard("Vom Freund", theirs, selected = choice[mine.id] == true, tag = "theirs$i") { choice[mine.id] = true }
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionCard(label: String, edit: QuestionEdit, selected: Boolean, tag: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.weight(1f))
                if (selected) Text("✓ gewählt", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
            }
            ContentPreview(edit.content)
        }
    }
}
