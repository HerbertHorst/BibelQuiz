package com.herberthorst.bibelquiz.stories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herberthorst.bibelquiz.data.AppStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
)

data class StoriesUiState(
    val loading: Boolean = true,
    val stories: List<Story> = emptyList(),
    val current: Story? = null,
    val tipsShown: Int = 0,
    /** Buch schon richtig geraten (bleibt grün, auch wenn das Kapitel noch fehlt). */
    val bookFound: Boolean = false,
    /** Bisherige Versuche zur aktuellen Geschichte, neueste zuletzt. */
    val guesses: List<Guess> = emptyList(),
    val solved: Boolean = false,
    val gaveUp: Boolean = false,
    val solvedIds: Set<String> = emptySet(),
    val autoRead: Boolean = true,
    /** Gewählte Stufe; zählt nur, wenn der Katalog mehrere Stufen enthält. */
    val level: StoryLevel = StoryLevel.LEICHT,
    /** Kurze Rückmeldung für die Snackbar (Import usw.). */
    val message: String? = null,
) {
    val tips: List<String> get() = current?.let { StoryGame.tips(it, bookFound) }.orEmpty()
    val visibleTips: List<String> get() = tips.take(tipsShown)
    val canTip: Boolean get() = !finished && tipsShown < tips.size
    /** Geschichte aufgelöst (erraten oder aufgegeben). */
    val finished: Boolean get() = solved || gaveUp
    val lastGuess: Guess? get() = guesses.lastOrNull()
    /** Stufen, die im Katalog vorkommen. */
    val levels: List<StoryLevel> get() = StoryLevel.entries.filter { l -> stories.any { it.level == l } }
    /** Mehr als eine Stufe -> Umschalter zeigen. */
    val hasLevels: Boolean get() = levels.size > 1
    /** Gewählte Stufe, falls es sie im Katalog gibt, sonst die erste vorhandene. */
    val activeLevel: StoryLevel get() = if (level in levels) level else levels.firstOrNull() ?: level
    /** Geschichten der gewählten Stufe. */
    val playable: List<Story> get() = if (hasLevels) stories.filter { it.level == activeLevel } else stories
    val solvedCount: Int get() = playable.count { it.id in solvedIds }
    val allSolved: Boolean get() = !loading && stories.isNotEmpty() && current == null
}

class StoriesViewModel(
    private val store: AppStore,
    private val repository: StoryRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(StoriesUiState(autoRead = store.storyAutoRead, level = store.storyLevel, solvedIds = store.solvedStories))
    val state: StateFlow<StoriesUiState> = _state.asStateFlow()

    private var order: List<String> = emptyList()

    init {
        viewModelScope.launch {
            val stories = withContext(Dispatchers.IO) { repository.load() }
            restore(stories)
        }
    }

    fun imageFile(name: String?) = repository.imageFile(name)

    private fun restore(stories: List<Story>) {
        val session = store.storySession ?: StorySession()
        val ids = stories.map { it.id }
        order = session.order.filter { it in ids } + ids.filter { it !in session.order }.shuffled(random)
        _state.update { it.copy(stories = stories) }
        val current = _state.value.playable.firstOrNull { it.id == session.currentId }
        if (current == null) {
            _state.update { it.copy(loading = false, stories = stories) }
            moveTo(nextId(after = null))
            return
        }
        _state.update {
            it.copy(
                loading = false,
                stories = stories,
                current = current,
                tipsShown = session.tipsShown,
                bookFound = session.bookFound,
                guesses = session.guesses.map { input -> StoryGame.check(current, input) },
                solved = session.solved,
                gaveUp = session.gaveUp,
            )
        }
    }

    /** Nächste noch nicht gelöste Geschichte der gewählten Stufe in der festen Zufallsreihenfolge. */
    private fun nextId(after: String?): String? {
        val solved = _state.value.solvedIds
        val playable = _state.value.playable.map { it.id }.toSet()
        val start = order.indexOf(after) + 1
        return (order.drop(start) + order.take(start)).firstOrNull { it in playable && it !in solved && it != after }
    }

    private fun moveTo(id: String?) {
        _state.update { s ->
            s.copy(
                current = s.stories.firstOrNull { it.id == id },
                tipsShown = 0, bookFound = false, guesses = emptyList(), solved = false, gaveUp = false,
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
        )
    }

    fun guess(input: String): Guess? {
        val s = _state.value
        val story = s.current ?: return null
        if (s.finished || input.isBlank()) return null
        val result = StoryGame.check(story, input)
        val solvedIds = if (result.solved) s.solvedIds + story.id else s.solvedIds
        if (result.solved) store.solvedStories = solvedIds
        _state.update {
            it.copy(
                guesses = it.guesses + result,
                bookFound = it.bookFound || result.bookPart == GuessPart.CORRECT,
                solved = result.solved,
                solvedIds = solvedIds,
            )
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
        if (_state.value.finished) return
        _state.update { it.copy(gaveUp = true) }
        save()
    }

    fun next() = moveTo(nextId(after = _state.value.current?.id))

    /** Stufe wechseln; die angefangene Geschichte kommt später wieder. */
    fun setLevel(level: StoryLevel) {
        if (_state.value.activeLevel == level) return
        store.storyLevel = level
        _state.update { it.copy(level = level) }
        moveTo(nextId(after = null))
    }

    /** Alle Stufen zurücksetzen (Fortschritt in den Einstellungen gelöscht). */
    fun resetProgress() {
        store.solvedStories = emptySet()
        order = order.shuffled(random)
        _state.update { it.copy(solvedIds = emptySet()) }
        moveTo(nextId(after = null))
    }

    /** Geschichten der gewählten Stufe wieder als ungelöst markieren und neu mischen. */
    fun startOver() {
        val playable = _state.value.playable.map { it.id }.toSet()
        val solvedIds = _state.value.solvedIds - playable
        store.solvedStories = solvedIds
        order = order.shuffled(random)
        _state.update { it.copy(solvedIds = solvedIds) }
        moveTo(nextId(after = null))
    }

    fun setAutoRead(enabled: Boolean) {
        store.storyAutoRead = enabled
        _state.update { it.copy(autoRead = enabled) }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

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
            restore(imported.stories)
            var text = "${imported.stories.size} Geschichten geladen."
            if (imported.problems.isNotEmpty()) {
                text += " ${imported.problems.size} Hinweis(e), z. B. ${imported.problems.first()}"
            }
            _state.update { it.copy(message = text) }
        }
    }
}
