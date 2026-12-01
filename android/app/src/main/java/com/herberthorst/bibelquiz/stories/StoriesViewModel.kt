package com.herberthorst.bibelquiz.stories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herberthorst.bibelquiz.data.AppStore
import com.herberthorst.bibelquiz.data.CatalogImport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Gespeicherter Stand, damit die App nach dem Schließen an derselben Stelle weitermacht. */
@Serializable
data class StorySession(
    val order: List<String> = emptyList(),
    val currentId: String? = null,
    val tipsShown: Int = 0,
    val bookFound: Boolean = false,
    val guesses: List<String> = emptyList(),
    val solved: Boolean = false,
    val gaveUp: Boolean = false,
    /** Schon getroffene Stichwörter (als Wort, damit eine geänderte Reihenfolge nichts verschiebt). */
    val foundKeywords: List<String> = emptyList(),
    val bookHint: String? = null,
    /** Nach Bedeutung erkannt (kleines Sprachmodell). */
    val meaningRecognized: Boolean = false,
)

/** Rückmeldung zu einer abgeschickten Beschreibung. */
data class DescriptionResult(
    val input: String,
    val hits: List<String>,
    val bookHint: String? = null,
    /** Urteil des Sprachmodells; null, solange es noch rechnet oder ausgeschaltet ist. */
    val meaning: Meaning? = null,
)

/** Farbe einer Kachel in der Übersicht. */
enum class StoryStatus { OPEN, SOLVED, GAVE_UP }

data class StoriesUiState(
    val loading: Boolean = true,
    val stories: List<Story> = emptyList(),
    /** Kachel-Übersicht statt einzelner Geschichte. */
    val overview: Boolean = true,
    val current: Story? = null,
    val tipsShown: Int = 0,
    /** Buch schon richtig geraten (bleibt grün, auch wenn das Kapitel noch fehlt). */
    val bookFound: Boolean = false,
    /** Bisherige Versuche zur aktuellen Geschichte, neueste zuletzt. */
    val guesses: List<Guess> = emptyList(),
    val solved: Boolean = false,
    val gaveUp: Boolean = false,
    val solvedIds: Set<String> = emptySet(),
    /** Aufgelöst, ohne zu erraten (gelb), solange nicht später doch gelöst. */
    val gaveUpIds: Set<String> = emptySet(),
    /** Gewählte Stufe; zählt nur, wenn der Katalog mehrere Stufen enthält. */
    val level: StoryLevel = StoryLevel.LEICHT,
    /** Kurze Rückmeldung für die Snackbar (Import usw.). */
    val message: String? = null,
    /** Getroffene Stichwörter der aktuellen Geschichte (Indizes in [keywords]). */
    val found: Set<Int> = emptySet(),
    /** Zuletzt abgeschickte Beschreibung; null, wenn zuletzt eine Bibelstelle geprüft wurde. */
    val lastDescription: DescriptionResult? = null,
    /** Teil des Buchnamens schon erraten, z. B. "Mose" bei 1. Mose. */
    val bookHint: String? = null,
    /** Zählt jedes Abschicken mit (die Ansicht scrollt dann zu den Stichwörtern). */
    val submits: Int = 0,
    /** Nach Bedeutung erkannt (zählt wie genug Stichwörter). */
    val meaningRecognized: Boolean = false,
    /** Sprachmodell vorhanden (null in Tests ohne Modell). */
    val meaningAvailable: Boolean = false,
    /** Einstellung „Auch nach Bedeutung erkennen“. */
    val meaningEnabled: Boolean = true,
) {
    val keywords: List<Keyword> by lazy { current?.let(StoryGame::keywords).orEmpty() }
    val points: Int get() = StoryMatcher.points(keywords, found)
    val neededPoints: Int get() = StoryMatcher.needed(keywords)
    /** Genug Stichwörter getroffen: Auflösen zählt als gelöst. */
    val recognized: Boolean get() = keywordsRecognized || meaningRecognized
    val keywordsRecognized: Boolean get() = StoryMatcher.recognized(keywords, found)
    val tips: List<String> get() = current?.let { StoryGame.tips(it, bookFound) }.orEmpty()
    val visibleTips: List<String> get() = tips.take(tipsShown)
    val canTip: Boolean get() = !finished && tipsShown < tips.size
    /** Geschichte aufgelöst (erraten oder aufgegeben). */
    val finished: Boolean get() = solved || gaveUp
    val lastGuess: Guess? get() = guesses.lastOrNull()
    /** Mit einem knapp danebenliegenden Kapitel aufgelöst (gelb). */
    val nearMiss: Guess? get() = lastGuess?.takeIf { gaveUp && it.near }
    /** Hinweis aus weit danebenliegenden Kapiteln ("früher als 20"). */
    val chapterRange: String? get() = StoryGame.chapterRange(guesses)
    /** Stufen, die im Katalog vorkommen. */
    val levels: List<StoryLevel> get() = StoryLevel.entries.filter { l -> stories.any { it.level == l } }
    /** Mehr als eine Stufe -> Umschalter zeigen. */
    val hasLevels: Boolean get() = levels.size > 1
    /** Gewählte Stufe, falls es sie im Katalog gibt, sonst die erste vorhandene. */
    val activeLevel: StoryLevel get() = if (level in levels) level else levels.firstOrNull() ?: level
    /** Geschichten der gewählten Stufe. */
    val playable: List<Story> get() = if (hasLevels) stories.filter { it.level == activeLevel } else stories
    val solvedCount: Int get() = playable.count { it.id in solvedIds }

    fun status(id: String): StoryStatus = when (id) {
        in solvedIds -> StoryStatus.SOLVED
        in gaveUpIds -> StoryStatus.GAVE_UP
        else -> StoryStatus.OPEN
    }

    /** Jede Geschichte der Stufe ist gelöst oder aufgelöst. */
    val allPlayed: Boolean get() = playable.isNotEmpty() && playable.all { status(it.id) != StoryStatus.OPEN }
}

class StoriesViewModel(
    private val store: AppStore,
    private val repository: StoryRepository,
    private val random: Random = Random.Default,
    /** Erkennung nach Bedeutung; null = gibt es nicht (z. B. in Tests). */
    private val meaning: StoryMeaning? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        StoriesUiState(
            level = store.storyLevel, solvedIds = store.solvedStories, gaveUpIds = store.gaveUpStories,
            meaningAvailable = meaning != null, meaningEnabled = store.meaningRecognition,
        ),
    )
    val state: StateFlow<StoriesUiState> = _state.asStateFlow()

    /** Verlauf der Änderungen aus dem Editor, neueste zuletzt. */
    private val _history = MutableStateFlow(emptyList<StoryChange>())
    val history: StateFlow<List<StoryChange>> = _history.asStateFlow()

    private var order: List<String> = emptyList()
    /** Änderungen nacheinander auf die Platte schreiben. */
    private val saveLock = Mutex()

    init {
        viewModelScope.launch {
            val stories = withContext(Dispatchers.IO) { repository.load() }
            _history.value = withContext(Dispatchers.IO) { repository.history() }
            restore(stories)
            prepareMeaning()
        }
    }

    private val meaningOn: Boolean get() = meaning != null && store.meaningRecognition

    /** Vektoren der Geschichten im Hintergrund vorberechnen. */
    private fun prepareMeaning() {
        val m = meaning ?: return
        if (!store.meaningRecognition) return
        val stories = _state.value.stories
        viewModelScope.launch(Dispatchers.Default) { m.prepare(stories) }
    }

    /** Einstellung geändert. */
    fun setMeaningRecognition(on: Boolean) {
        store.meaningRecognition = on
        _state.update { it.copy(meaningEnabled = on) }
        if (on) prepareMeaning()
    }

    fun imageFile(name: String?) = repository.imageFile(name)

    private fun restore(stories: List<Story>) {
        val session = store.storySession ?: StorySession()
        val ids = stories.map { it.id }
        order = session.order.filter { it in ids } + ids.filter { it !in session.order }.shuffled(random)
        _state.update { it.copy(stories = stories) }
        val current = _state.value.playable.firstOrNull { it.id == session.currentId }
        if (current == null) {
            _state.update { it.copy(loading = false) }
            moveTo(null)
            return
        }
        _state.update {
            it.copy(
                loading = false,
                current = current,
                tipsShown = session.tipsShown,
                bookFound = session.bookFound,
                guesses = session.guesses.map { input -> StoryGame.check(current, input) },
                solved = session.solved,
                gaveUp = session.gaveUp,
                bookHint = session.bookHint,
                meaningRecognized = session.meaningRecognized,
            )
        }
        val keywords = _state.value.keywords
        _state.update { it.copy(found = keywords.indices.filter { i -> keywords[i].word in session.foundKeywords }.toSet()) }
    }

    /** Nächste Geschichte der Stufe: erst die noch nie gespielten (blau), dann die aufgelösten (gelb). */
    private fun nextId(after: String?): String? {
        val s = _state.value
        val playable = s.playable.map { it.id }.toSet()
        val start = order.indexOf(after) + 1
        val candidates = (order.drop(start) + order.take(start)).filter { it in playable && it != after }
        return candidates.firstOrNull { s.status(it) == StoryStatus.OPEN }
            ?: candidates.firstOrNull { s.status(it) == StoryStatus.GAVE_UP }
    }

    private fun moveTo(id: String?) {
        _state.update { s ->
            s.copy(
                current = s.stories.firstOrNull { it.id == id },
                tipsShown = 0, bookFound = false, guesses = emptyList(), solved = false, gaveUp = false,
                found = emptySet(), lastDescription = null, bookHint = null, meaningRecognized = false,
            )
        }
        save()
    }

    private fun save() {
        val s = _state.value
        store.storySession = StorySession(
            order = order,
            currentId = s.current?.id,
            tipsShown = s.tipsShown,
            bookFound = s.bookFound,
            guesses = s.guesses.map { it.input },
            solved = s.solved,
            gaveUp = s.gaveUp,
            foundKeywords = s.found.mapNotNull { s.keywords.getOrNull(it)?.word },
            bookHint = s.bookHint,
            meaningRecognized = s.meaningRecognized,
        )
    }

    /** Eine Kachel antippen: die angefangene Geschichte geht weiter, jede andere beginnt neu. */
    fun open(id: String) {
        if (_state.value.current?.id != id || _state.value.finished) moveTo(id)
        _state.update { it.copy(overview = false) }
    }

    fun showOverview() = _state.update { it.copy(overview = true) }

    /**
     * Eingabe abschicken: eine Bibelstelle wird wie bisher geprüft, alles andere gilt als
     * Beschreibung der Geschichte. Gibt bei einer Bibelstelle das Ergebnis zurück, sonst null.
     */
    fun submit(input: String): Guess? {
        if (input.isBlank() || _state.value.finished) return null
        _state.update { it.copy(submits = it.submits + 1) }
        if (StoryGame.isReference(input)) {
            describe(input)
            return guess(input)
        }
        describe(input)
        val s = _state.value
        val hits = StoryMatcher.matches(s.keywords, input)
        val hint = s.current?.let { StoryGame.bookFamily(it, input) }.takeUnless { s.bookFound }
        _state.update {
            it.copy(
                lastDescription = DescriptionResult(
                    input = input.trim(),
                    hits = hits.sorted().map { i -> s.keywords[i].word },
                    bookHint = hint,
                ),
                bookHint = hint ?: it.bookHint,
            )
        }
        save()
        judgeMeaning(input)
        return null
    }

    /** Beschreibung zusätzlich vom Sprachmodell bewerten lassen (im Hintergrund, dauert ca. 0,1 s). */
    private fun judgeMeaning(input: String) {
        val m = meaning ?: return
        if (!meaningOn) return
        val s = _state.value
        val story = s.current ?: return
        val stories = s.stories
        val points = s.points
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { runCatching { m.judge(stories, story, input, points) }.getOrDefault(Meaning.NONE) }
            _state.update {
                if (it.current?.id != story.id || it.finished) return@update it
                val last = it.lastDescription?.takeIf { d -> d.input == input.trim() }
                it.copy(
                    lastDescription = last?.copy(meaning = result) ?: it.lastDescription,
                    meaningRecognized = it.meaningRecognized || result == Meaning.RECOGNIZED,
                )
            }
            if (result == Meaning.RECOGNIZED) save()
        }
    }

    /** Getroffene Stichwörter werden grün und bleiben es. */
    private fun describe(text: String) {
        val s = _state.value
        if (s.finished || s.current == null || text.isBlank()) return
        val hits = StoryMatcher.matches(s.keywords, text)
        if (hits.all { it in s.found }) return
        _state.update { it.copy(found = it.found + hits) }
        save()
    }

    fun guess(input: String): Guess? {
        val s = _state.value
        val story = s.current ?: return null
        if (s.finished || input.isBlank()) return null
        val result = StoryGame.check(story, input)
        if (result.near) return nearMiss(story, result)
        // "Mose 3" bei 1. Mose: das Buch ist noch offen, aber "Mose" stimmt schon.
        val hint = if (result.bookPart == GuessPart.CORRECT) null else StoryGame.bookFamily(story, input)
        val solvedIds = if (result.solved) s.solvedIds + story.id else s.solvedIds
        val gaveUpIds = if (result.solved) s.gaveUpIds - story.id else s.gaveUpIds
        if (result.solved) {
            store.solvedStories = solvedIds
            store.gaveUpStories = gaveUpIds
        }
        _state.update {
            it.copy(
                lastDescription = null,
                guesses = it.guesses + result,
                bookFound = it.bookFound || result.bookPart == GuessPart.CORRECT,
                bookHint = hint ?: it.bookHint,
                solved = result.solved,
                solvedIds = solvedIds,
                gaveUpIds = gaveUpIds,
            )
        }
        save()
        return result
    }

    /** Kapitel knapp daneben: aufgelöst, aber gelb (nicht ganz erraten). */
    private fun nearMiss(story: Story, result: Guess): Guess {
        val s = _state.value
        val gaveUpIds = if (story.id in s.solvedIds) s.gaveUpIds else s.gaveUpIds + story.id
        store.gaveUpStories = gaveUpIds
        _state.update {
            it.copy(lastDescription = null, guesses = it.guesses + result, bookFound = true, gaveUp = true, gaveUpIds = gaveUpIds)
        }
        save()
        return result
    }

    fun revealTip() {
        if (!_state.value.canTip) return
        _state.update { it.copy(tipsShown = it.tipsShown + 1) }
        save()
    }

    fun giveUp() {
        val s = _state.value
        val story = s.current ?: return
        if (s.finished) return
        if (s.recognized) {
            // Genug Stichwörter: per Beschreibung gelöst.
            val solvedIds = s.solvedIds + story.id
            val gaveUpIds = s.gaveUpIds - story.id
            store.solvedStories = solvedIds
            store.gaveUpStories = gaveUpIds
            _state.update { it.copy(solved = true, solvedIds = solvedIds, gaveUpIds = gaveUpIds) }
            save()
            return
        }
        val gaveUpIds = if (story.id in s.solvedIds) s.gaveUpIds else s.gaveUpIds + story.id
        store.gaveUpStories = gaveUpIds
        _state.update { it.copy(gaveUp = true, gaveUpIds = gaveUpIds) }
        save()
    }

    /** Nächste Geschichte; sind alle gespielt, zurück zur Übersicht. */
    fun next() {
        val id = nextId(after = _state.value.current?.id)
        moveTo(id)
        if (id == null) showOverview()
    }

    /** Stufe wechseln; die angefangene Geschichte kommt später wieder. */
    fun setLevel(level: StoryLevel) {
        if (_state.value.activeLevel == level) return
        store.storyLevel = level
        _state.update { it.copy(level = level) }
        moveTo(null)
    }

    /** Alle Stufen zurücksetzen (Fortschritt in den Einstellungen gelöscht). */
    fun resetProgress() {
        store.solvedStories = emptySet()
        store.gaveUpStories = emptySet()
        order = order.shuffled(random)
        _state.update { it.copy(solvedIds = emptySet(), gaveUpIds = emptySet()) }
        moveTo(null)
    }

    /** Geschichten der gewählten Stufe wieder blau machen und neu mischen. */
    fun startOver() {
        val playable = _state.value.playable.map { it.id }.toSet()
        val solvedIds = _state.value.solvedIds - playable
        val gaveUpIds = _state.value.gaveUpIds - playable
        store.solvedStories = solvedIds
        store.gaveUpStories = gaveUpIds
        order = order.shuffled(random)
        _state.update { it.copy(solvedIds = solvedIds, gaveUpIds = gaveUpIds) }
        moveTo(null)
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    // --- Bearbeiten und Excel (aus der Katalog-Verwaltung) -------------------------------

    /** Neue Id für eine neue Geschichte, aus der Auflösung gebildet. */
    fun newId(title: String): String {
        val base = CatalogImport.slugify(title.ifBlank { "geschichte" })
        val used = _state.value.stories.map { it.id }.toSet()
        if (base !in used) return base
        return generateSequence(2) { it + 1 }.map { "$base-$it" }.first { it !in used }
    }

    /**
     * Speichert eine geänderte oder neue Geschichte. Neue Bilder kommen als Bytes mit,
     * die Id bleibt beim Bearbeiten gleich (der Lernstand bleibt erhalten).
     */
    fun saveStory(story: Story, imageBefore: StoryWorkbook.Image? = null, imageAfter: StoryWorkbook.Image? = null) {
        // Neue Dateinamen, damit ein geändertes Bild nicht aus einem Zwischenspeicher kommt.
        val stamp = System.currentTimeMillis()
        val images = mutableMapOf<String, StoryWorkbook.Image>()
        var saved = story
        if (imageBefore != null) {
            val name = "${story.id}_vorher_$stamp.${imageBefore.extension}"
            images[name] = imageBefore
            saved = saved.copy(imageBefore = name)
        }
        if (imageAfter != null) {
            val name = "${story.id}_nachher_$stamp.${imageAfter.extension}"
            images[name] = imageAfter
            saved = saved.copy(imageAfter = name)
        }
        val before = _state.value.stories.firstOrNull { it.id == saved.id }
        if (before == saved && images.isEmpty()) return
        updateStories(images, StoryChange(System.currentTimeMillis(), before, saved)) { list ->
            val index = list.indexOfFirst { it.id == saved.id }
            if (index >= 0) list.toMutableList().apply { set(index, saved) } else list + saved
        }
    }

    fun deleteStory(id: String) {
        val before = _state.value.stories.firstOrNull { it.id == id } ?: return
        updateStories(emptyMap(), StoryChange(System.currentTimeMillis(), before, null)) { list -> list.filter { it.id != id } }
    }

    /** Macht eine Änderung aus dem Verlauf rückgängig und entfernt sie aus dem Verlauf. */
    fun undo(change: StoryChange) {
        val history = _history.value
        if (change !in history) return
        updateStories(emptyMap(), history = history - change) { list ->
            val before = change.before
            val index = list.indexOfFirst { it.id == change.id }
            when {
                before == null -> list.filter { it.id != change.id }
                index >= 0 -> list.toMutableList().apply { set(index, before) }
                else -> list + before
            }
        }
        _state.update { it.copy(message = "Änderung rückgängig gemacht.") }
    }

    private fun updateStories(
        images: Map<String, StoryWorkbook.Image>,
        record: StoryChange? = null,
        history: List<StoryChange> = _history.value + listOfNotNull(record),
        change: (List<Story>) -> List<Story>,
    ) {
        _history.value = history.takeLast(100)
        val kept = _history.value
        val stories = change(_state.value.stories)
        _state.update { s ->
            val current = s.current?.let { c -> stories.firstOrNull { it.id == c.id } }
            val words = s.found.mapNotNull { s.keywords.getOrNull(it)?.word }.toSet()
            val keywords = current?.let(StoryGame::keywords).orEmpty()
            s.copy(stories = stories, current = current, found = keywords.indices.filter { keywords[it].word in words }.toSet())
        }
        if (_state.value.current == null) moveTo(null)
        viewModelScope.launch(Dispatchers.IO) { saveLock.withLock { repository.saveStories(stories, images, kept) } }
    }

    fun importXlsx(bytes: ByteArray) = replaceStories { repository.importXlsx(bytes) }

    fun restoreBundled() = replaceStories { repository.restoreBundled() }

    suspend fun exportXlsx(): ByteArray = withContext(Dispatchers.IO) { repository.exportXlsx() }

    private fun replaceStories(action: () -> StoryImportResult) {
        viewModelScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { action() } }
            val imported = result.getOrElse {
                _state.update { s -> s.copy(message = "Fehler beim Laden: ${it.message ?: it.javaClass.simpleName}") }
                return@launch
            }
            if (imported.stories.isEmpty()) {
                val reason = imported.problems.firstOrNull() ?: "Spalten prüfen: Geschichte, Buch, Kapitel."
                _state.update { it.copy(message = "Keine gültigen Geschichten gefunden. $reason") }
                return@launch
            }
            store.storySession = null
            _history.value = emptyList()
            restore(imported.stories)
            var text = "${imported.stories.size} Geschichten geladen."
            if (imported.problems.isNotEmpty()) {
                text += " ${imported.problems.size} Hinweis(e), z. B. ${imported.problems.first()}"
            }
            _state.update { it.copy(message = text, overview = true) }
        }
    }
}
