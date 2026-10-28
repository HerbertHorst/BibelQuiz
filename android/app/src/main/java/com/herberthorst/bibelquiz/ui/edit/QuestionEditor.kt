package com.herberthorst.bibelquiz.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.CatalogMeta
import com.herberthorst.bibelquiz.data.QuestionContent
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors

/** Höchstzahl an Antwortmöglichkeiten im Editor. */
private const val MAX_CHOICES = 6

private data class ChoiceDraft(val id: Int, val text: String, val correct: Boolean)

/**
 * Bildschirmfüllender Editor für eine Frage: Fragetext, Antworten (hinzufügen,
 * entfernen, mehrere dürfen richtig sein) und Bibelstelle. Für neue Fragen
 * zusätzlich Katalog und Buch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionEditorDialog(
    target: EditorTarget,
    catalogs: List<CatalogMeta>,
    books: (catalogId: String) -> List<String>,
    /** Gibt es eine eigene Änderung, die man zurücknehmen kann? */
    canRevert: Boolean,
    onSave: (content: QuestionContent, catalogId: String, book: String) -> Unit,
    onRevert: () -> Unit,
    onDismiss: () -> Unit,
    /** Öffnet „Neue Kategorie“; die angelegte Kategorie wird über [selectCatalog] gewählt. */
    onNewCatalog: (() -> Unit)? = null,
    selectCatalog: String? = null,
) {
    var question by remember { mutableStateOf(target.content.question) }
    var passage by remember { mutableStateOf(target.content.passage) }
    var catalogId by remember { mutableStateOf(target.catalogId.ifEmpty { catalogs.firstOrNull()?.id.orEmpty() }) }
    var book by remember { mutableStateOf(target.book) }
    var nextId by remember { mutableStateOf(target.content.choices.size) }
    val choices = remember {
        mutableStateListOf<ChoiceDraft>().apply {
            target.content.choices.forEachIndexed { i, text -> add(ChoiceDraft(i, text, i in target.content.correct)) }
            if (isEmpty()) {
                // Neue Frage: vier leere Antworten, die erste ist richtig.
                repeat(4) { add(ChoiceDraft(it, "", it == 0)) }
                nextId = 4
            }
        }
    }
    LaunchedEffect(selectCatalog) { if (selectCatalog != null) catalogId = selectCatalog }
    val allowedBooks = books(catalogId)
    // Buch passt nicht mehr zur gewählten Kategorie (z. B. AT-Buch in NT-Katalog): neu wählen.
    LaunchedEffect(catalogId, allowedBooks) { if (target.isNew && book.isNotBlank() && book !in allowedBooks) book = "" }
    val content = QuestionContent(
        question = question,
        choices = choices.map { it.text },
        correct = choices.indices.filter { choices[it].correct },
        passage = passage,
    )
    val problem = when {
        question.isBlank() -> "Fragetext fehlt."
        choices.any { it.text.isBlank() } -> "Jede Antwortmöglichkeit braucht einen Text."
        choices.none { it.correct } -> "Mindestens eine Antwort muss richtig sein."
        target.isNew && (catalogId.isEmpty() || book.isBlank()) -> "Katalog und Buch wählen."
        else -> null
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(if (target.isNew) "Neue Frage" else "Frage bearbeiten") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Abbrechen") }
                    },
                    actions = {
                        TextButton(
                            onClick = { onSave(content, catalogId, book) },
                            enabled = problem == null,
                            modifier = Modifier.testTag("saveQuestion"),
                        ) { Text("Speichern") }
                    },
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (target.isNew) {
                    Picker(
                        label = "Katalog (Kategorie)",
                        value = catalogs.firstOrNull { it.id == catalogId }?.title.orEmpty(),
                        options = catalogs.map { it.id to it.title },
                        onPick = { catalogId = it },
                        tag = "catalogPicker",
                        extra = onNewCatalog?.let { "+ Neue Kategorie …" to it },
                    )
                    Picker(
                        label = "Buch",
                        value = book,
                        options = allowedBooks.map { it to it },
                        onPick = { book = it },
                        tag = "bookPicker",
                    )
                } else {
                    Text(
                        target.book,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Frage") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("questionField"),
                )
                Text("Antworten – Häkchen = richtig", style = MaterialTheme.typography.titleSmall)
                choices.forEachIndexed { index, choice ->
                    ChoiceRow(
                        index = index,
                        choice = choice,
                        canRemove = choices.size > 1,
                        onChange = { choices[index] = it },
                        onRemove = { choices.removeAt(index) },
                    )
                }
                if (choices.size < MAX_CHOICES) {
                    OutlinedButton(
                        onClick = { choices.add(ChoiceDraft(nextId++, "", false)) },
                        modifier = Modifier.testTag("addChoice"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Antwort hinzufügen")
                    }
                }
                OutlinedTextField(
                    value = passage,
                    onValueChange = { passage = it },
                    label = { Text("Bibelstelle für den Tipp (freiwillig)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (problem != null) {
                    Text(problem, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (canRevert) {
                    val added = target.question?.added == true
                    OutlinedButton(onClick = onRevert, modifier = Modifier.testTag("revertQuestion")) {
                        Icon(if (added) Icons.Rounded.DeleteOutline else Icons.Rounded.Restore, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (added) "Eigene Frage löschen" else "Original wiederherstellen")
                    }
                }
                Spacer(Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    index: Int,
    choice: ChoiceDraft,
    canRemove: Boolean,
    onChange: (ChoiceDraft) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalQuizColors.current
    Surface(
        color = if (choice.correct) colors.correctContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = choice.correct,
                onCheckedChange = { onChange(choice.copy(correct = it)) },
                modifier = Modifier.testTag("correct$index"),
            )
            OutlinedTextField(
                value = choice.text,
                onValueChange = { onChange(choice.copy(text = it)) },
                label = { Text("Antwort ${'A' + index}") },
                modifier = Modifier.weight(1f).testTag("choice$index"),
            )
            IconButton(onClick = onRemove, enabled = canRemove, modifier = Modifier.testTag("removeChoice$index")) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Antwort entfernen")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Picker(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    tag: String,
    /** Zusätzlicher Eintrag am Ende, z. B. „Neue Kategorie“. */
    extra: Pair<String, () -> Unit>? = null,
) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable).testTag(tag),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((id, title) in options) {
                DropdownMenuItem(text = { Text(title) }, onClick = { onPick(id); open = false })
            }
            if (extra != null) {
                DropdownMenuItem(
                    text = { Text(extra.first, color = MaterialTheme.colorScheme.primary) },
                    onClick = { open = false; extra.second() },
                    modifier = Modifier.testTag("${tag}New"),
                )
            }
        }
    }
}

/** Kurzansicht einer Frage (für Änderungsliste und Zusammenführen). */
@Composable
fun ContentPreview(content: QuestionContent, modifier: Modifier = Modifier) {
    val colors = LocalQuizColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(content.question, style = MaterialTheme.typography.bodyMedium)
        content.choices.forEachIndexed { i, c ->
            val right = i in content.correct
            Text(
                (if (right) "✓ " else "• ") + c,
                style = MaterialTheme.typography.bodySmall,
                color = if (right) colors.correct else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (content.passage.isNotBlank()) {
            Text("Tipp: ${content.passage}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
