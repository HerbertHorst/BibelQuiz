package com.herberthorst.bibelquiz.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herberthorst.bibelquiz.AppContainer
import com.herberthorst.bibelquiz.data.AdvanceDelay
import com.herberthorst.bibelquiz.data.QuestionSize
import com.herberthorst.bibelquiz.data.Question
import com.herberthorst.bibelquiz.data.QuizCategories
import com.herberthorst.bibelquiz.data.QuizCategory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class QuizUiState(
    val loading: Boolean = true,
    val current: PresentedQuestion? = null,
    /** Gewählter Slot nach dem Antworten; null solange offen. */
    val selectedSlot: Int? = null,
    val tipVisible: Boolean = false,
    /** Gerade angesehene vorherige Frage (schreibgeschützt). */
    val reviewing: AnsweredQuestion? = null,
    val canReview: Boolean = false,
    val answered: Int = 0,
    val correct: Int = 0,
    val total: Int = 0,
    val remaining: Int = 0,
    val filter: QuizFilter = QuizFilter(),
    val noQuestions: Boolean = false,
    /** Bibelbuch schon vor dem Tipp anzeigen (Hilfe, standardmäßig aus). */
    val showBook: Boolean = false,
    val questionSize: QuestionSize = QuestionSize.NORMAL,
    val advanceDelay: AdvanceDelay = AdvanceDelay.TWO,
) {
    /** Beantwortet und im manuellen Modus: wartet auf "Weiter". */
    val waitingForNext: Boolean get() = selectedSlot != null && advanceDelay == AdvanceDelay.MANUAL
    val finished: Boolean get() = !loading && current == null && !noQuestions
}

class QuizViewModel(
    private val container: AppContainer,
    random: Random = Random.Default,
) : ViewModel() {

    private val store = container.store
    private val game = QuizGame(random)
    private var questions: List<Question> = emptyList()
    private var advanceJob: Job? = null
    private var pendingAdvance = false

    private val _state = MutableStateFlow(QuizUiState(filter = store.quizFilter))
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    /** Für den Filter-Dialog: alle Fragen und Kategorien. */
    val allQuestions: List<Question> get() = questions
    val categories: List<QuizCategory> get() = QuizCategories.fromQuestions(questions)
    val difficultyMap: Map<String, Int> get() = game.difficulty

    init {
        viewModelScope.launch {
            container.questions.filterNotNull().collect { loaded ->
                val first = questions.isEmpty()
                questions = loaded
                if (first) resumeOrStart() else refresh()
            }
        }
    }

    private fun resumeOrStart() {
        val filter = store.quizFilter
        val session = store.quizSession
        val restored = session != null && game.restore(session, questions, filter, store.difficulty)
        if (!restored) game.startRound(questions, filter, store.difficulty)
        publish(selectedSlot = null)
    }

    /**
     * Fragen wurden neu geladen (Import, Bearbeiten): Runde mit den neuen Inhalten
     * fortsetzen. Eine gerade beantwortete Frage wird dabei weitergeschaltet.
     */
    private fun refresh() {
        val answered = _state.value.selectedSlot != null
        cancelAdvance()
        val filter = store.quizFilter
        if (!game.restore(game.toSession(), questions, filter, store.difficulty)) {
            game.startRound(questions, filter, store.difficulty)
        } else if (answered) {
            game.next()
        }
        publish(selectedSlot = null)
    }

    /** Neue Runde mit dem aktuellen Filter. */
    fun startRound() {
        cancelAdvance()
        game.startRound(questions, store.quizFilter, store.difficulty)
        publish(selectedSlot = null)
    }

    fun applyFilter(filter: QuizFilter) {
        val poolChanged = filter.poolSignature != store.quizFilter.poolSignature
        store.quizFilter = filter
        if (poolChanged) startRound() else _state.update { it.copy(filter = filter) }
    }

    fun answer(slot: Int) {
        val s = _state.value
        if (s.current == null || s.selectedSlot != null || s.reviewing != null) return
        game.answer(slot, store.quizFilter.repeatWrong)
        store.difficulty = game.difficulty
        publish(selectedSlot = slot, tipVisible = true)
        val wait = store.advanceDelay.millis ?: return // manuell: wartet auf next()
        advanceJob = viewModelScope.launch {
            delay(wait)
            advance()
        }
    }

    /** Manuell weiter zur nächsten Frage. */
    fun next() {
        if (_state.value.selectedSlot == null) return
        advanceJob?.cancel()
        advance()
    }

    fun setQuestionSize(size: QuestionSize) {
        store.questionSize = size
        _state.update { it.copy(questionSize = size) }
    }

    fun setAdvanceDelay(delay: AdvanceDelay) {
        store.advanceDelay = delay
        _state.update { it.copy(advanceDelay = delay) }
    }

    fun setShowBook(show: Boolean) {
        store.showBook = show
        _state.update { it.copy(showBook = show) }
    }

    fun showTip() = _state.update { it.copy(tipVisible = true) }

    /** Vorherige Frage ansehen bzw. zurück zur aktuellen. */
    fun toggleReview() {
        val s = _state.value
        if (s.reviewing != null) {
            _state.update { it.copy(reviewing = null) }
            if (pendingAdvance) advance()
        } else {
            val previous = when {
                s.selectedSlot != null -> null // die aktuelle Antwort ist ja noch sichtbar
                else -> game.lastAnswered
            } ?: return
            _state.update { it.copy(reviewing = previous) }
        }
    }

    private fun advance() {
        advanceJob = null
        if (_state.value.reviewing != null) {
            pendingAdvance = true
            return
        }
        pendingAdvance = false
        game.next()
        publish(selectedSlot = null)
    }

    private fun cancelAdvance() {
        advanceJob?.cancel()
        advanceJob = null
        pendingAdvance = false
    }

    private fun publish(selectedSlot: Int?, tipVisible: Boolean = false) {
        store.quizSession = game.toSession()
        _state.value = QuizUiState(
            loading = false,
            current = game.current,
            selectedSlot = selectedSlot,
            tipVisible = tipVisible,
            reviewing = null,
            canReview = game.lastAnswered != null,
            answered = game.answered,
            correct = game.correct,
            total = game.total,
            remaining = game.remainingCount,
            filter = store.quizFilter,
            noQuestions = game.total == 0,
            showBook = store.showBook,
            questionSize = store.questionSize,
            advanceDelay = store.advanceDelay,
        )
    }

    companion object {
        /** Standard-Pause nach einer Antwort, dann geht es automatisch weiter. */
        val ADVANCE_DELAY_MS: Long = AdvanceDelay.TWO.millis!!
    }
}
