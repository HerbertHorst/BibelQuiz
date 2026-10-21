package com.herberthorst.bibelquiz.games

import androidx.lifecycle.ViewModel
import com.herberthorst.bibelquiz.data.AppStore
import com.herberthorst.bibelquiz.data.Area
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

/** Ergebnis einer ausgewerteten Runde; null solange die Runde läuft. */
enum class RoundResult { WON, LOST }

data class SortUiState(
    val books: List<String> = emptyList(),
    val count: Int = BookGameLevels.START,
    val best: Int = 0,
    val result: RoundResult? = null,
    val solution: List<String> = emptyList(),
    val lutherDiffers: Boolean = false,
)

class SortViewModel(private val store: AppStore, random: Random = Random.Default) : ViewModel() {
    private val game = SortGame(random)

    private val _state = MutableStateFlow(
        SortUiState(count = store.level(Area.SORT, BookGameLevels.START), best = store.best(Area.SORT)),
    )
    val state: StateFlow<SortUiState> = _state.asStateFlow()

    init {
        newRound()
    }

    fun move(from: Int, to: Int) {
        if (_state.value.result != null) return
        _state.update { s ->
            s.copy(books = s.books.toMutableList().apply { add(to, removeAt(from)) })
        }
    }

    fun check() {
        val s = _state.value
        if (s.result != null) return
        if (game.isCorrect(s.books)) {
            val best = maxOf(s.best, s.count)
            val next = BookGameLevels.afterWin(s.count)
            store.setBest(Area.SORT, best)
            store.setLevel(Area.SORT, next)
            _state.value = s.copy(result = RoundResult.WON, best = best, count = next)
        } else {
            val next = game.afterLoss(s.count)
            store.setLevel(Area.SORT, next)
            _state.value = s.copy(
                result = RoundResult.LOST,
                solution = game.solution(s.books),
                lutherDiffers = game.lutherDiffers(s.books),
                count = next,
            )
        }
    }

    fun newRound() {
        _state.update {
            it.copy(books = game.newRound(it.count), result = null, solution = emptyList(), lutherDiffers = false)
        }
    }

    /** Nach "Spielstände zurücksetzen": wieder bei 4 Büchern ohne Rekord beginnen. */
    fun reset() {
        _state.value = SortUiState()
        newRound()
    }
}

/** Letzte Zuordnung, damit die Oberfläche kurz grün/rot aufleuchten kann. */
data class TestamentFeedback(val book: String, val slot: Int, val answer: Testament, val correct: Boolean, val id: Int)

data class TestamentUiState(
    val mode: TestamentMode = TestamentMode.ALL,
    /** Die offen liegenden Bücher in der Mitte; null = Platz leer (Ende von "Alle 66"). */
    val hand: List<String?> = emptyList(),
    /** Verdeckter Nachziehstapel. */
    val deck: List<String> = emptyList(),
    val placedOt: List<String> = emptyList(),
    val placedNt: List<String> = emptyList(),
    val correct: Int = 0,
    val wrong: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val feedback: TestamentFeedback? = null,
) {
    val remaining: Int get() = hand.count { it != null } + deck.size
    val finished: Boolean get() = mode == TestamentMode.ALL && remaining == 0
}

class TestamentViewModel(private val store: AppStore, random: Random = Random.Default) : ViewModel() {
    private val game = TestamentDeck(random)
    private var feedbackId = 0

    private val _state = MutableStateFlow(
        TestamentUiState(
            mode = if (store.testamentEndless) TestamentMode.ENDLESS else TestamentMode.ALL,
            bestStreak = store.best(Area.TESTAMENT),
        ),
    )
    val state: StateFlow<TestamentUiState> = _state.asStateFlow()

    init {
        restart()
    }

    /**
     * Ordnet das Buch auf Platz [slot] dem Testament [answer] zu. Der freie Platz
     * wird aus dem verdeckten Stapel aufgefüllt; ein falsches Buch wandert dort
     * hinein (nicht ganz nach oben).
     */
    private fun inBibleOrder(books: List<String>) = books.sortedBy { BibleBooks.positionOf(it) ?: Int.MAX_VALUE }

    fun assign(slot: Int, answer: Testament) {
        val s = _state.value
        val book = s.hand.getOrNull(slot) ?: return
        val correct = game.isCorrect(book, answer)
        var deck = s.deck
        var placedOt = s.placedOt
        var placedNt = s.placedNt
        if (correct) {
            // In Bibel-Reihenfolge einsortieren; das neueste Buch hebt die Kiste farbig hervor.
            if (answer == Testament.OT) placedOt = inBibleOrder(placedOt + book) else placedNt = inBibleOrder(placedNt + book)
        } else {
            deck = game.reinsert(deck, book)
        }
        if (deck.isEmpty() && s.mode == TestamentMode.ENDLESS) {
            val open = s.hand.filterNotNull().toSet() - book
            deck = game.newDeck().filterNot { it in open }
            placedOt = emptyList()
            placedNt = emptyList()
        }
        val hand = s.hand.toMutableList().apply { this[slot] = deck.firstOrNull() }
        deck = deck.drop(1)
        val streak = if (correct) s.streak + 1 else 0
        val best = maxOf(s.bestStreak, streak)
        if (best > s.bestStreak) store.setBest(Area.TESTAMENT, best)
        _state.value = s.copy(
            hand = hand,
            deck = deck,
            placedOt = placedOt,
            placedNt = placedNt,
            correct = s.correct + if (correct) 1 else 0,
            wrong = s.wrong + if (correct) 0 else 1,
            streak = streak,
            bestStreak = best,
            feedback = TestamentFeedback(book, slot, answer, correct, ++feedbackId),
        )
    }

    fun setMode(mode: TestamentMode) {
        store.testamentEndless = mode == TestamentMode.ENDLESS
        _state.update { it.copy(mode = mode) }
        restart()
    }

    fun restart() {
        val deck = game.newDeck()
        _state.update {
            it.copy(
                hand = deck.take(HAND_SIZE),
                deck = deck.drop(HAND_SIZE),
                placedOt = emptyList(),
                placedNt = emptyList(),
                correct = 0,
                wrong = 0,
                streak = 0,
                feedback = null,
            )
        }
    }

    fun reset() {
        _state.update { it.copy(bestStreak = 0) }
        restart()
    }

    companion object {
        /** So viele Bücher liegen gleichzeitig zur Auswahl in der Mitte. */
        const val HAND_SIZE = 3
    }
}

data class InsertSortUiState(
    /** Eingeordnete Bücher; enthält auch ein gerade falsch abgelegtes Buch. */
    val list: List<String> = emptyList(),
    /** Nächstes Buch unten in der Ablage; null solange ein falsches Buch in der Liste liegt. */
    val current: String? = null,
    val deck: List<String> = emptyList(),
    /** Falsch abgelegtes Buch (rot), bis es richtig liegt. */
    val wrongBook: String? = null,
    val mistakes: Int = 0,
    val best: Int = -1,
    /** Zählt jede Ablage hoch, damit die Oberfläche schütteln bzw. grün aufleuchten kann. */
    val eventId: Int = 0,
    val lastPlaced: String? = null,
    /** Das letzte Buch wurde per Antippen an die richtige Stelle gebracht. */
    val revealed: Boolean = false,
) {
    val placedCount: Int get() = list.size - if (wrongBook != null) 1 else 0
    val total: Int get() = list.size + deck.size + if (current != null) 1 else 0
    val finished: Boolean get() = list.isNotEmpty() && current == null && wrongBook == null && deck.isEmpty()

    /** Die Liste ohne das falsch abgelegte Buch; darauf beziehen sich Einfüge-Stellen. */
    val placed: List<String> get() = if (wrongBook == null) list else list - wrongBook
}

class InsertSortViewModel(private val store: AppStore, random: Random = Random.Default) : ViewModel() {
    private val game = InsertSortGame(random)

    private val _state = MutableStateFlow(InsertSortUiState(best = store.insertSortBest))
    val state: StateFlow<InsertSortUiState> = _state.asStateFlow()

    /** Ob "Bücher sortieren" im Modus "Bis fertig" (statt in Stufen) läuft. */
    private val _active = MutableStateFlow(store.sortInsertMode)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    fun setActive(active: Boolean) {
        store.sortInsertMode = active
        _active.value = active
    }

    /** Hilfe: an eingeordneten Büchern steht ihre Nummer in der Bibel. */
    private val _showPosition = MutableStateFlow(store.insertSortShowPosition)
    val showPosition: StateFlow<Boolean> = _showPosition.asStateFlow()

    fun setShowPosition(show: Boolean) {
        store.insertSortShowPosition = show
        _showPosition.value = show
    }

    init {
        restart()
    }

    /** Legt das aktuelle (oder das rote) Buch an Stelle [index] der Liste ohne rotes Buch. */
    fun drop(index: Int) {
        val s = _state.value
        val book = s.wrongBook ?: s.current ?: return
        val base = s.placed
        if (index !in 0..base.size) return
        val list = base.toMutableList().apply { add(index, book) }
        if (game.fits(base, book, index)) {
            placed(s.copy(list = list), book, revealed = false)
        } else {
            _state.value = s.copy(
                list = list,
                current = null,
                wrongBook = book,
                mistakes = s.mistakes + 1,
                eventId = s.eventId + 1,
            )
        }
    }

    /** Das rote Buch fliegt automatisch an die richtige Stelle. */
    fun reveal() {
        val s = _state.value
        val book = s.wrongBook ?: return
        val base = s.placed
        val list = base.toMutableList().apply { add(game.correctIndex(base, book), book) }
        placed(s.copy(list = list), book, revealed = true)
    }

    private fun placed(s: InsertSortUiState, book: String, revealed: Boolean) {
        var next = s.copy(
            current = s.deck.firstOrNull(),
            deck = s.deck.drop(1),
            wrongBook = null,
            eventId = s.eventId + 1,
            lastPlaced = book,
            revealed = revealed,
        )
        if (next.finished && (next.best < 0 || next.mistakes < next.best)) {
            store.insertSortBest = next.mistakes
            next = next.copy(best = next.mistakes)
        }
        _state.value = next
    }

    fun restart() {
        val deck = game.newDeck()
        _state.update {
            InsertSortUiState(list = deck.take(1), current = deck[1], deck = deck.drop(2), best = it.best)
        }
    }

    fun reset() {
        _state.update { it.copy(best = -1) }
        restart()
    }
}
