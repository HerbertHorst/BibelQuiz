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
    /** Stoppuhr für "Alle 66 Bücher". */
    val timer: Stopwatch = Stopwatch(),
    /** Bestzeit für "Alle 66 Bücher" in ms; -1 = noch keine. */
    val bestTime: Long = -1,
) {
    val remaining: Int get() = hand.count { it != null } + deck.size
    val finished: Boolean get() = mode == TestamentMode.ALL && remaining == 0
}

class TestamentViewModel(
    private val store: AppStore,
    random: Random = Random.Default,
    private val clock: () -> Long = monotonicClock,
) : ViewModel() {
    private val game = TestamentDeck(random)
    private var feedbackId = 0
    private var visible = true

    private val _state = MutableStateFlow(
        TestamentUiState(
            mode = if (store.testamentEndless) TestamentMode.ENDLESS else TestamentMode.ALL,
            bestStreak = store.best(Area.TESTAMENT),
            bestTime = store.bestTime(Area.TESTAMENT),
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
        val now = clock()
        var timer = if (s.mode == TestamentMode.ALL) s.timer.start(now) else s.timer
        var bestTime = s.bestTime
        if (s.mode == TestamentMode.ALL && hand.all { it == null } && deck.isEmpty()) {
            timer = timer.pause(now)
            val time = timer.elapsed(now)
            if (bestTime < 0 || time < bestTime) {
                bestTime = time
                store.setBestTime(Area.TESTAMENT, time)
            }
        }
        _state.value = s.copy(
            timer = timer,
            bestTime = bestTime,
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
                timer = Stopwatch(),
            )
        }
    }

    /** Spielzeit bis jetzt (ms). */
    fun elapsed(): Long = _state.value.timer.elapsed(clock())

    /** Die Stoppuhr läuft nur, solange das Spiel zu sehen ist. */
    fun setVisible(visible: Boolean) {
        this.visible = visible
        _state.update { s ->
            val now = clock()
            when {
                !visible -> s.copy(timer = s.timer.pause(now))
                s.timer.started && !s.finished && s.mode == TestamentMode.ALL -> s.copy(timer = s.timer.start(now))
                else -> s
            }
        }
    }

    fun reset() {
        _state.update { it.copy(bestStreak = 0, bestTime = -1) }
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
    val timer: Stopwatch = Stopwatch(),
    /** Bestzeit für alle 66 Bücher in ms; -1 = noch keine. */
    val bestTime: Long = -1,
) {
    val placedCount: Int get() = list.size - if (wrongBook != null) 1 else 0
    val total: Int get() = list.size + deck.size + if (current != null) 1 else 0
    val finished: Boolean get() = list.isNotEmpty() && current == null && wrongBook == null && deck.isEmpty()

    /** Die Liste ohne das falsch abgelegte Buch; darauf beziehen sich Einfüge-Stellen. */
    val placed: List<String> get() = if (wrongBook == null) list else list - wrongBook
}

class InsertSortViewModel(
    private val store: AppStore,
    random: Random = Random.Default,
    private val clock: () -> Long = monotonicClock,
) : ViewModel() {
    private val game = InsertSortGame(random)

    private val _state = MutableStateFlow(
        InsertSortUiState(best = store.insertSortBest, bestTime = store.bestTime(Area.SORT)),
    )
    val state: StateFlow<InsertSortUiState> = _state.asStateFlow()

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
        val timer = s.timer.start(clock())
        if (game.fits(base, book, index)) {
            placed(s.copy(list = list, timer = timer), book, revealed = false)
        } else {
            _state.value = s.copy(
                timer = timer,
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
        if (next.finished) {
            val now = clock()
            val timer = next.timer.pause(now)
            val time = timer.elapsed(now)
            next = next.copy(timer = timer)
            if (next.bestTime < 0 || time < next.bestTime) {
                store.setBestTime(Area.SORT, time)
                next = next.copy(bestTime = time)
            }
        }
        _state.value = next
    }

    fun restart() {
        val deck = game.newDeck()
        _state.update {
            InsertSortUiState(list = deck.take(1), current = deck[1], deck = deck.drop(2), best = it.best, bestTime = it.bestTime)
        }
    }

    /** Spielzeit bis jetzt (ms). */
    fun elapsed(): Long = _state.value.timer.elapsed(clock())

    /** Die Stoppuhr läuft nur, solange das Spiel zu sehen ist. */
    fun setVisible(visible: Boolean) {
        _state.update { s ->
            val now = clock()
            when {
                !visible -> s.copy(timer = s.timer.pause(now))
                s.timer.started && !s.finished -> s.copy(timer = s.timer.start(now))
                else -> s
            }
        }
    }

    fun reset() {
        _state.update { it.copy(best = -1, bestTime = -1) }
        restart()
    }
}
