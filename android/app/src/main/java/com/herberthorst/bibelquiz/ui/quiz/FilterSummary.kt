package com.herberthorst.bibelquiz.ui.quiz

import com.herberthorst.bibelquiz.data.Question
import com.herberthorst.bibelquiz.data.QuizCategories
import com.herberthorst.bibelquiz.quiz.DifficultyRange
import com.herberthorst.bibelquiz.quiz.QuizFilter

/** Kurze Beschreibung der aktuellen Auswahl, z. B. "Wer hat gesagt · 5 von 13 Büchern". */
fun QuizFilter.summary(questions: List<Question>): String {
    if (!isCustomized) return "Alle Fragen"
    val categories = QuizCategories.fromQuestions(questions)
    val chosen = categories.filter { this.categories == null || it.id in this.categories }
    val parts = mutableListOf<String>()
    parts += when {
        chosen.size == categories.size -> "Alle Kategorien"
        chosen.size == 1 -> chosen.first().label
        else -> "${chosen.size} Kategorien"
    }
    val books = questions.filter { this.categories == null || it.categoryId in this.categories }
        .map { it.book }.distinct()
    val activeBooks = books.count { it !in excludedBooks }
    if (activeBooks < books.size) parts += "$activeBooks von ${books.size} Büchern"
    if (difficulty != DifficultyRange.ALL) parts += difficulty.label
    return parts.joinToString(" · ")
}

val QuizFilter.isCustomized: Boolean
    get() = categories != null || excludedBooks.isNotEmpty() || difficulty != DifficultyRange.ALL
