package com.herberthorst.bibelquiz.games

import androidx.lifecycle.ViewModel
import com.herberthorst.bibelquiz.data.AppStore
import com.herberthorst.bibelquiz.data.Area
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

data class TestamentUiState(
    val books: List<String> = emptyList(),
    val answers: Map<String, Testament> = emptyMap(),
    val count: Int = BookGameLevels.START,
    val best: Int = 0,
    val result: RoundResult? = null,
) {
    val allAnswered: Boolean get() = books.all { it in answers }
}

class TestamentViewModel(private val store: AppStore, random: Random = Random.Default) : ViewModel() {
    private val game = TestamentGame(random)

    private val _state = MutableStateFlow(
        TestamentUiState(
            count = store.level(Area.TESTAMENT, BookGameLevels.START),
            best = store.best(Area.TESTAMENT),
        ),
    )
    val state: StateFlow<TestamentUiState> = _state.asStateFlow()

    init {
        newRound()
    }

    fun choose(book: String, testament: Testament) {
        if (_state.value.result != null) return
        _state.update { it.copy(answers = it.answers + (book to testament)) }
    }

    fun check() {
        val s = _state.value
        if (s.result != null || !s.allAnswered) return
        if (game.allCorrect(s.answers, s.books)) {
            val best = maxOf(s.best, s.count)
            val next = BookGameLevels.afterWin(s.count)
            store.setBest(Area.TESTAMENT, best)
            store.setLevel(Area.TESTAMENT, next)
            _state.value = s.copy(result = RoundResult.WON, best = best, count = next)
        } else {
            val next = game.afterLoss(s.count)
            store.setLevel(Area.TESTAMENT, next)
            _state.value = s.copy(result = RoundResult.LOST, count = next)
        }
    }

    fun newRound() {
        _state.update { it.copy(books = game.newRound(it.count), answers = emptyMap(), result = null) }
    }

    fun reset() {
        _state.value = TestamentUiState()
        newRound()
    }

    fun isCorrect(book: String): Boolean = game.isCorrect(book, _state.value.answers[book])
}
