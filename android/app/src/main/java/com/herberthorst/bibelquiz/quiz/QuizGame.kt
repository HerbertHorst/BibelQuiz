package com.herberthorst.bibelquiz.quiz

import com.herberthorst.bibelquiz.data.Question
import kotlin.random.Random

/** Eine Frage, wie sie gerade angezeigt wird (Antworten gemischt). */
data class PresentedQuestion(
    val question: Question,
    /** Angezeigte Antworttexte in Slot-Reihenfolge A–D. */
    val choices: List<String>,
    /** Slots der richtigen Antworten (eigene Fragen dürfen mehrere haben). */
    val correctSlots: Set<Int>,
)

/** Eine bereits beantwortete Frage (für "Vorherige Frage ansehen"). */
data class AnsweredQuestion(
    val presented: PresentedQuestion,
    val selectedSlot: Int,
) {
    val wasCorrect: Boolean get() = selectedSlot in presented.correctSlots
}

/**
 * Reine Spiellogik des Endlos-Quiz (ohne Android): Fragenpool ziehen, Antworten
 * mischen und auswerten, Lernstand fortschreiben. Entspricht QuizModeBase.js.
 */
class QuizGame(
    private val random: Random = Random.Default,
) {
    private var remaining: MutableList<Question> = mutableListOf()

    var current: PresentedQuestion? = null
        private set
    var lastAnswered: AnsweredQuestion? = null
        private set
    var answered = 0
        private set
    var correct = 0
        private set
    var total = 0
        private set
    var difficulty: Map<String, Int> = emptyMap()
        private set
    private var signature = ""

    val remainingCount: Int get() = remaining.size
    val isFinished: Boolean get() = current == null

    /** Neue Runde mit allen Fragen, die zum Filter passen. */
    fun startRound(all: List<Question>, filter: QuizFilter, difficultyMap: Map<String, Int>) {
        difficulty = difficultyMap
        remaining = filter.apply(all, difficultyMap).toMutableList()
        total = remaining.size
        answered = 0
        correct = 0
        lastAnswered = null
        signature = filter.poolSignature
        current = null
        next()
    }

    /**
     * Setzt einen gespeicherten Spielstand fort. Fragen, die es nicht mehr gibt
     * (z. B. Katalog gelöscht), werden übersprungen. Gibt false zurück, wenn der
     * Stand nicht zum Filter passt oder leer ist – dann neue Runde starten.
     */
    fun restore(
        session: QuizSession,
        all: List<Question>,
        filter: QuizFilter,
        difficultyMap: Map<String, Int>,
    ): Boolean {
        if (session.signature != filter.poolSignature) return false
        val byKey = all.associateBy { it.key }
        val restoredCurrent = session.current?.let { byKey[it] }
        val restoredRemaining = session.remaining.mapNotNull { byKey[it] }
        if (restoredCurrent == null && restoredRemaining.isEmpty()) return false

        difficulty = difficultyMap
        remaining = restoredRemaining.toMutableList()
        answered = session.answered
        correct = session.correct
        total = session.total
        signature = session.signature
        lastAnswered = null
        current = restoredCurrent?.let { present(it) }
        if (current == null) next()
        return true
    }

    /** Zieht die nächste zufällige Frage; null, wenn der Pool leer ist. */
    fun next(): PresentedQuestion? {
        if (remaining.isEmpty()) {
            current = null
            return null
        }
        val question = remaining.removeAt(random.nextInt(remaining.size))
        return present(question).also { current = it }
    }

    /**
     * Wertet die Antwort im Slot [slot] aus; jede richtige Antwort zählt. Bei aktivem "Falsche Fragen
     * wiederholen" wandert eine falsch beantwortete Frage zurück in den Pool.
     */
    fun answer(slot: Int, repeatWrong: Boolean): AnsweredQuestion {
        val presented = checkNotNull(current) { "Keine aktuelle Frage" }
        val result = AnsweredQuestion(presented, slot)
        answered++
        if (result.wasCorrect) correct++
        difficulty = Difficulty.record(difficulty, presented.question, result.wasCorrect)
        if (!result.wasCorrect && repeatWrong) remaining.add(presented.question)
        lastAnswered = result
        return result
    }

    fun toSession(): QuizSession = QuizSession(
        remaining = remaining.map { it.key },
        current = current?.question?.key,
        answered = answered,
        correct = correct,
        total = total,
        signature = signature,
    )

    private fun present(question: Question): PresentedQuestion {
        val order = question.choices.indices.shuffled(random)
        return PresentedQuestion(
            question = question,
            choices = order.map { question.choices[it] },
            correctSlots = question.correct.map { order.indexOf(it) }.toSet(),
        )
    }
}
