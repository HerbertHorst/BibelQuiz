package com.herberthorst.bibelquiz.ui.stories

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.stories.BookNames
import com.herberthorst.bibelquiz.stories.BookRef
import com.herberthorst.bibelquiz.stories.KeywordFormat
import com.herberthorst.bibelquiz.stories.StoryMatcher
import com.herberthorst.bibelquiz.ui.theme.LocalQuizColors
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import com.herberthorst.bibelquiz.stories.Story
import com.herberthorst.bibelquiz.stories.StoryChange
import com.herberthorst.bibelquiz.ui.edit.HistoryRow
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import com.herberthorst.bibelquiz.stories.StoryLevel
import com.herberthorst.bibelquiz.stories.StoryWorkbook
import com.herberthorst.bibelquiz.ui.components.AppTopBar
import java.io.File

/** Liste aller Rätsel-Geschichten zum Bearbeiten, mit Suche und Stufen-Filter. */
@Composable
fun StoryEditsScreen(viewModel: StoriesViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<StoryLevel?>(null) }
    var editing by remember { mutableStateOf<Story?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    val history by viewModel.history.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "Geschichten bearbeiten", subtitle = "${state.stories.size} Geschichten", onBack = onBack) {
                IconButton(onClick = { showHistory = true }, modifier = Modifier.testTag("storyHistory")) {
                    Icon(Icons.Rounded.History, contentDescription = "Verlauf")
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Neue Geschichte") },
                modifier = Modifier.testTag("addStory"),
            )
        },
    ) { padding ->
        val needle = query.trim().lowercase()
        val shown = state.stories.filter { s ->
            (filter == null || s.level == filter) && (needle.isEmpty() ||
                listOf(s.teaser, s.title, s.text, s.passage).any { it.lowercase().contains(needle) })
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
                    placeholder = { Text("Titel, Text oder Bibelstelle suchen …") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Suche leeren") }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("searchStories"),
                )
            }
            if (state.levels.size > 1) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Alle") })
                        for (level in state.levels) {
                            FilterChip(selected = filter == level, onClick = { filter = level }, label = { Text(level.label) })
                        }
                    }
                }
            }
            if (shown.isEmpty()) {
                item { Text("Keine Treffer", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(shown, key = { it.id }) { story ->
                StoryRow(story) { editing = story }
            }
        }
    }

    if (showHistory) StoryHistoryDialog(history, onUndo = viewModel::undo, onDismiss = { showHistory = false })

    val target = editing
    if (target != null || creating) {
        StoryEditorDialog(
            story = target,
            imageFile = viewModel::imageFile,
            defaultLevel = filter ?: state.activeLevel,
            onSave = { story, before, after ->
                viewModel.saveStory(if (target == null) story.copy(id = viewModel.newId(story.title)) else story, before, after)
                editing = null
                creating = false
            },
            onDelete = {
                target?.let { viewModel.deleteStory(it.id) }
                editing = null
            },
            onDismiss = {
                editing = null
                creating = false
            },
        )
    }
}

@Composable
private fun StoryRow(story: Story, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("storyRow_${story.id}"),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "${story.level.label} · ${story.answer.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(story.title, style = MaterialTheme.typography.titleSmall)
            Text(
                story.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class TipDraft(val id: Int, val text: String)

/** Eine weitere richtige Stelle im Editor (Buch aus der Liste, Kapitel als Text). */
private data class AlsoDraft(val id: Int, val book: String, val chapters: String)

/** Neu gewähltes Bild oder das vorhandene (Dateiname); null = kein Bild. */
private sealed interface ImageDraft {
    data class Existing(val name: String) : ImageDraft
    data class Picked(val image: StoryWorkbook.Image) : ImageDraft
}

/**
 * Bildschirmfüllender Editor für eine Geschichte, aufgebaut wie der Fragen-Editor:
 * Stufe, Rätseltitel, Geschichte, Lösung (Buch + Kapitel), Tipps, Auflösung und Bilder.
 * [story] null = neue Geschichte.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryEditorDialog(
    story: Story?,
    imageFile: (String?) -> File?,
    defaultLevel: StoryLevel,
    onSave: (story: Story, imageBefore: StoryWorkbook.Image?, imageAfter: StoryWorkbook.Image?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var level by remember { mutableStateOf(story?.level ?: defaultLevel) }
    var teaser by remember { mutableStateOf(story?.teaser.orEmpty()) }
    var text by remember { mutableStateOf(story?.text.orEmpty()) }
    var book by remember { mutableStateOf(story?.answer?.book.orEmpty()) }
    var chapters by remember { mutableStateOf(story?.answer?.let { BookRef("", it.chapters).label.trim() }.orEmpty()) }
    var nextAlso by remember { mutableStateOf(story?.alsoCorrect?.size ?: 0) }
    val also = remember {
        mutableStateListOf<AlsoDraft>().apply {
            story?.alsoCorrect?.forEachIndexed { i, ref -> add(AlsoDraft(i, ref.book, BookRef("", ref.chapters).label.trim())) }
        }
    }
    var passage by remember { mutableStateOf(story?.passage.orEmpty()) }
    var title by remember { mutableStateOf(story?.title.orEmpty()) }
    var summary by remember { mutableStateOf(story?.summary.orEmpty()) }
    var keywordText by remember { mutableStateOf(KeywordFormat.format(story?.keywords.orEmpty())) }
    var tryText by remember { mutableStateOf("") }
    var before by remember { mutableStateOf<ImageDraft?>(story?.imageBefore?.let { ImageDraft.Existing(it) }) }
    var after by remember { mutableStateOf<ImageDraft?>(story?.imageAfter?.let { ImageDraft.Existing(it) }) }
    var nextTip by remember { mutableStateOf(story?.tips?.size ?: 0) }
    val tips = remember { mutableStateListOf<TipDraft>().apply { story?.tips?.forEachIndexed { i, t -> add(TipDraft(i, t)) } } }
    var confirmDelete by remember { mutableStateOf(false) }

    val chapterList = BookNames.parseChapters(chapters)
    val alsoFilled = also.filter { it.book.isNotBlank() || it.chapters.isNotBlank() }
    val alsoRefs = alsoFilled.filter { it.book.isNotBlank() }.map { BookRef(it.book, BookNames.parseChapters(it.chapters)) }
    val problem = when {
        text.isBlank() -> "Die Geschichte fehlt."
        book.isBlank() -> "Buch wählen."
        chapterList.isEmpty() -> "Kapitel als Zahl angeben, z. B. 3 oder 1-2."
        alsoRefs.size < alsoFilled.size -> "Weitere richtige Bibelstelle: Buch wählen."
        alsoFilled.any { it.chapters.isNotBlank() && BookNames.parseChapters(it.chapters).isEmpty() } ->
            "Weitere richtige Bibelstelle: Kapitel als Zahl angeben, z. B. 3 oder 1-2."
        title.isBlank() -> "Auflösung (Titel) fehlt."
        else -> null
    }
    fun build() = Story(
        id = story?.id.orEmpty(),
        teaser = teaser.trim(),
        text = text.trim(),
        answer = BookRef(book, chapterList),
        alsoCorrect = alsoRefs,
        passage = passage.trim().ifEmpty { BookRef(book, chapterList).label },
        tips = tips.map { it.text.trim() }.filter { it.isNotEmpty() },
        imageBefore = (before as? ImageDraft.Existing)?.name,
        imageAfter = (after as? ImageDraft.Existing)?.name,
        title = title.trim(),
        summary = summary.trim(),
        level = level,
        keywords = KeywordFormat.parse(keywordText),
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(if (story == null) "Neue Geschichte" else "Geschichte bearbeiten") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Abbrechen") }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                onSave(build(), (before as? ImageDraft.Picked)?.image, (after as? ImageDraft.Picked)?.image)
                            },
                            enabled = problem == null,
                            modifier = Modifier.testTag("saveStory"),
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
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    StoryLevel.entries.forEachIndexed { i, l ->
                        SegmentedButton(
                            selected = level == l,
                            onClick = { level = l },
                            shape = SegmentedButtonDefaults.itemShape(i, StoryLevel.entries.size),
                            modifier = Modifier.testTag("editLevel_${l.name}"),
                        ) { Text(l.label) }
                    }
                }
                Field("Rätseltitel (vor dem Raten, darf in die Irre führen)", teaser, { teaser = it }, "teaserField")
                Field("Geschichte", text, { text = it }, "textField", minLines = 4)
                Text("Lösung", style = MaterialTheme.typography.titleSmall)
                BookPicker(book, tag = "storyBookPicker") { book = it }
                Field("Kapitel (z. B. 3 oder 1-2)", chapters, { chapters = it }, "chapterField", singleLine = true, number = true)
                Text("Weitere richtige Bibelstellen (freiwillig)", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Eine zweite Stelle, die ebenfalls als richtig zählt, z. B. derselbe Bericht in einem anderen Evangelium. Ohne Kapitel zählt das ganze Buch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                also.forEachIndexed { index, ref ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1.4f)) {
                            BookPicker(ref.book, label = "${index + 2}. Bibelstelle", tag = "alsoBook$index") { also[index] = ref.copy(book = it) }
                        }
                        OutlinedTextField(
                            value = ref.chapters,
                            onValueChange = { also[index] = ref.copy(chapters = it) },
                            label = { Text("Kapitel") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("alsoChapter$index"),
                        )
                        IconButton(onClick = { also.removeAt(index) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Bibelstelle entfernen")
                        }
                    }
                }
                OutlinedButton(onClick = { also.add(AlsoDraft(nextAlso++, "", "")) }, modifier = Modifier.testTag("addAlso")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Weitere richtige Bibelstelle")
                }
                Field("Bibelstelle zum Nachlesen (z. B. Jona 1,1-17)", passage, { passage = it }, "passageField", singleLine = true)
                Text("Tipps – werden der Reihe nach aufgedeckt", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Ohne eigene Tipps erzeugt die App welche (Altes/Neues Testament, Buch).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                tips.forEachIndexed { index, tip ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = tip.text,
                            onValueChange = { tips[index] = tip.copy(text = it) },
                            label = { Text("Tipp ${index + 1}") },
                            modifier = Modifier.weight(1f).testTag("tip$index"),
                        )
                        IconButton(onClick = { tips.removeAt(index) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Tipp entfernen")
                        }
                    }
                }
                OutlinedButton(onClick = { tips.add(TipDraft(nextTip++, "")) }, modifier = Modifier.testTag("addTip")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tipp hinzufügen")
                }
                Text("Auflösung", style = MaterialTheme.typography.titleSmall)
                Field("Titel nach dem Auflösen", title, { title = it }, "titleField", singleLine = true)
                Field("Zusammenfassung", summary, { summary = it }, "summaryField", minLines = 3)
                Text("Stichwörter zum Beschreiben", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Ein Stichwort pro Zeile, Umschreibungen in Klammern, * = Kernwort (zählt doppelt). " +
                        "Erkannt ist die Geschichte ab ${StoryMatcher.RECOGNIZED_POINTS} Punkten. " +
                        "Leer = Hauptwörter aus Titel und Zusammenfassung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Field("z. B. Turm* (Turmbau, Hochhaus)", keywordText, { keywordText = it }, "keywordsField", minLines = 4)
                val keywords = remember(keywordText, title, summary) {
                    KeywordFormat.parse(keywordText).ifEmpty { StoryMatcher.autoKeywords(title, summary) }
                }
                Field("Ausprobieren: Geschichte beschreiben", tryText, { tryText = it }, "keywordTryField")
                val found = remember(keywords, tryText) { StoryMatcher.matches(keywords, tryText) }
                KeywordChips(keywords, found, revealAll = true)
                if (tryText.isNotBlank()) {
                    val points = StoryMatcher.points(keywords, found)
                    val recognized = StoryMatcher.recognized(keywords, found)
                    Text(
                        if (recognized) "Erkannt ($points Punkte)" else "Noch nicht erkannt ($points von ${StoryMatcher.needed(keywords)} Punkten)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (recognized) LocalQuizColors.current.correct else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("keywordTryResult"),
                    )
                }
                Text("Bilder", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ImageSlot("Vorher", before, imageFile, Modifier.weight(1f)) { before = it }
                    ImageSlot("Nachher", after, imageFile, Modifier.weight(1f)) { after = it }
                }
                if (problem != null) {
                    Text(problem, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (story != null) {
                    OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("deleteStory")) {
                        Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Geschichte löschen")
                    }
                }
                Spacer(Modifier.size(24.dp))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Geschichte löschen?") },
            text = { Text("„${story?.title}“ wird aus dem Katalog entfernt. Über „Standard wiederherstellen“ kommen die mitgelieferten Geschichten zurück.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }, modifier = Modifier.testTag("confirmDelete")) { Text("Löschen") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    tag: String,
    singleLine: Boolean = false,
    minLines: Int = 1,
    number: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookPicker(value: String, label: String = "Buch", tag: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable).testTag(tag),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (book in BibleBooks.ORDER) {
                DropdownMenuItem(text = { Text(book) }, onClick = { onPick(book); open = false })
            }
        }
    }
}

@Composable
private fun ImageSlot(
    label: String,
    draft: ImageDraft?,
    imageFile: (String?) -> File?,
    modifier: Modifier,
    onChange: (ImageDraft?) -> Unit,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        val type = context.contentResolver.getType(uri).orEmpty()
        val extension = when {
            type.endsWith("png") -> "png"
            type.endsWith("webp") -> "webp"
            type.endsWith("gif") -> "gif"
            else -> "jpg"
        }
        onChange(ImageDraft.Picked(StoryWorkbook.Image(bytes, extension)))
    }
    val bitmap: ImageBitmap? = remember(draft) {
        runCatching {
            when (draft) {
                is ImageDraft.Existing -> imageFile(draft.name)?.let { BitmapFactory.decodeFile(it.path) }
                is ImageDraft.Picked -> BitmapFactory.decodeByteArray(draft.image.bytes, 0, draft.image.bytes.size)
                null -> null
            }?.asImageBitmap()
        }.getOrNull()
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Surface(
            onClick = { picker.launch("image/*") },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).testTag("image$label"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(bitmap, contentDescription = "Bild $label", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Text("Bild wählen", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (draft != null) {
            TextButton(onClick = { onChange(null) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Bild entfernen") }
        }
    }
}

/** Verlauf der Änderungen an den Geschichten, neueste zuerst, jeweils rückgängig zu machen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryHistoryDialog(history: List<StoryChange>, onUndo: (StoryChange) -> Unit, onDismiss: () -> Unit) {
    var undo by remember { mutableStateOf<StoryChange?>(null) }
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.GERMANY) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Verlauf")
                            Text("Rätsel-Geschichten", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                if (history.isEmpty()) {
                    item { Text("Noch keine Änderungen.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(history.reversed(), key = { "${it.at}:${it.id}" }) { change ->
                    val what = when {
                        change.before == null -> "neu"
                        change.after == null -> "gelöscht"
                        else -> "geändert"
                    }
                    HistoryRow(
                        heading = "${(change.after ?: change.before)?.title.orEmpty()} · $what · ${format.format(Date(change.at))}",
                        undoLabel = when (what) {
                            "neu" -> "Wieder entfernen"
                            "gelöscht" -> "Wiederherstellen"
                            else -> "Rückgängig"
                        },
                        onUndo = { undo = change },
                        tag = "storyHistoryRow",
                    ) {
                        for (line in describeStoryChange(change)) Text(line, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    undo?.let { change ->
        AlertDialog(
            onDismissRequest = { undo = null },
            title = { Text("Rückgängig machen?") },
            text = {
                Text(
                    when {
                        change.before == null -> "Die neue Geschichte „${change.after?.title}“ wird wieder entfernt."
                        change.after == null -> "„${change.before.title}“ wird wiederhergestellt."
                        else -> "„${change.before.title}“ bekommt wieder den Stand vor dieser Änderung."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { undo = null; onUndo(change) }, modifier = Modifier.testTag("confirmStoryUndo")) { Text("Rückgängig") }
            },
            dismissButton = { TextButton(onClick = { undo = null }) { Text("Abbrechen") } },
        )
    }
}

/** Was sich an einer Geschichte geändert hat, in kurzen Zeilen. */
internal fun describeStoryChange(change: StoryChange): List<String> {
    val before = change.before
    val after = change.after
    if (before == null) return listOf("Neue Geschichte: ${after?.answer?.label.orEmpty()}", after?.text.orEmpty().take(120))
    if (after == null) return listOf("Gelöscht: ${before.answer.label}", before.text.take(120))
    val lines = mutableListOf<String>()
    fun diff(label: String, a: String, b: String) {
        if (a != b) lines += "$label: „${a.take(80)}“ → „${b.take(80)}“"
    }
    diff("Stufe", before.level.label, after.level.label)
    diff("Rätseltitel", before.teaser, after.teaser)
    diff("Geschichte", before.text, after.text)
    diff("Lösung", before.answer.label, after.answer.label)
    diff("Weitere Stellen", before.alsoCorrect.joinToString("; ") { it.label }, after.alsoCorrect.joinToString("; ") { it.label })
    diff("Bibelstelle", before.passage, after.passage)
    diff("Tipps", before.tips.joinToString(" | "), after.tips.joinToString(" | "))
    diff("Titel", before.title, after.title)
    diff("Zusammenfassung", before.summary, after.summary)
    diff("Stichwörter", KeywordFormat.format(before.keywords, "; "), KeywordFormat.format(after.keywords, "; "))
    if (before.imageBefore != after.imageBefore) lines += "Bild vorher geändert"
    if (before.imageAfter != after.imageAfter) lines += "Bild nachher geändert"
    return lines.ifEmpty { listOf("Keine inhaltliche Änderung") }
}
