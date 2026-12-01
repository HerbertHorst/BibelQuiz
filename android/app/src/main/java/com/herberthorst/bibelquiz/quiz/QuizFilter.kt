package com.herberthorst.bibelquiz.quiz

import com.herberthorst.bibelquiz.data.Question
import kotlinx.serialization.Serializable

/** Schwierigkeitsbereiche; Stufen wie in der Web-App (0–10, Standard 5). */
@Serializable
enum class DifficultyRange(val label: String, val range: IntRange) {
    ALL("Alle", 0..10),
    EASY("Leicht", 0..2),
    MEDIUM("Mittel", 3..5),
    HARD("Schwer", 6..10),
}

object Difficulty {
    const val MIN = 0
    const val MAX = 10
    const val DEFAULT = 5

    fun level(map: Map<String, Int>, question: Question): Int = map[question.text] ?: DEFAULT

    /** Richtig senkt die Stufe, falsch hebt sie (geklemmt auf 0–10). */
    fun record(map: Map<String, Int>, question: Question, correct: Boolean): Map<String, Int> {
        val current = level(map, question)
        val next = if (correct) (current - 1).coerceAtLeast(MIN) else (current + 1).coerceAtMost(MAX)
        return map + (question.text to next)
    }
}

/**
 * Welche Fragen ins Quiz kommen. Bücher werden als Ausschlussliste gespeichert,
 * damit Bücher aus neu importierten Katalogen automatisch mitspielen.
 */
@Serializable
data class QuizFilter(
    /** Gewählte Kategorien; null = alle. */
    val categories: Set<String>? = null,
    val excludedBooks: Set<String> = emptySet(),
    val difficulty: DifficultyRange = DifficultyRange.ALL,
    val repeatWrong: Boolean = false,
) {
    fun matches(question: Question, difficultyMap: Map<String, Int>): Boolean {
        if (categories != null && question.categoryId !in categories) return false
        if (question.book in excludedBooks) return false
        if (difficulty != DifficultyRange.ALL &&
            Difficulty.level(difficultyMap, question) !in difficulty.range
        ) return false
        return true
    }

    fun apply(questions: List<Question>, difficultyMap: Map<String, Int>): List<Question> =
        questions.filter { matches(it, difficultyMap) }

    /** Teil des Filters, der den Fragenpool bestimmt (ohne "Falsche wiederholen"). */
    val poolSignature: String
        get() = listOf(
            categories?.sorted()?.joinToString("|") ?: "*",
            excludedBooks.sorted().joinToString("|"),
            difficulty.name,
        ).joinToString("#")
}

/** Gespeicherter Spielstand des Quiz. */
@Serializable
data class QuizSession(
    val remaining: List<String>,
    val current: String?,
    val answered: Int,
    val correct: Int,
    val total: Int,
    val signature: String,
)
