package com.herberthorst.bibelquiz.quiz

import com.herberthorst.bibelquiz.data.QuizCategories
import com.herberthorst.bibelquiz.question
import org.junit.Assert.assertEquals
import org.junit.Test

class QuizFilterTest {

    private val zitat = question("z", book = "1. Mose")
    private val allgemein = question("a", book = "Josua", type = "Allgemeine Fragen", intro = "")
    private val zahl = question("n", book = "Zahlen", type = "Allgemeine Fragen", intro = "")
    private val all = listOf(zitat, allgemein, zahl)

    @Test
    fun `numbers questions form their own category`() {
        val categories = QuizCategories.fromQuestions(all)
        assertEquals(listOf("Wer hat gesagt", "Allgemeine Fragen", "Zahlenfragen"), categories.map { it.label })
        assertEquals(QuizCategories.ZAHLEN_ID, zahl.categoryId)
    }

    @Test
    fun `default filter keeps everything`() {
        assertEquals(all, QuizFilter().apply(all, emptyMap()))
    }

    @Test
    fun `category and book filters combine`() {
        val onlyGeneral = QuizFilter(categories = setOf("type:Allgemeine Fragen", QuizCategories.ZAHLEN_ID))
        assertEquals(listOf(allgemein, zahl), onlyGeneral.apply(all, emptyMap()))
        val withoutJosua = onlyGeneral.copy(excludedBooks = setOf("Josua"))
        assertEquals(listOf(zahl), withoutJosua.apply(all, emptyMap()))
    }

    @Test
    fun `difficulty ranges match the web app`() {
        val levels = mapOf("z" to 1, "a" to 4, "n" to 8)
        assertEquals(listOf(zitat), QuizFilter(difficulty = DifficultyRange.EASY).apply(all, levels))
        assertEquals(listOf(allgemein), QuizFilter(difficulty = DifficultyRange.MEDIUM).apply(all, levels))
        assertEquals(listOf(zahl), QuizFilter(difficulty = DifficultyRange.HARD).apply(all, levels))
        // Ohne Lernstand gilt Stufe 5 = Mittel.
        assertEquals(all, QuizFilter(difficulty = DifficultyRange.MEDIUM).apply(all, emptyMap()))
    }

    @Test
    fun `difficulty is clamped between 0 and 10`() {
        var map = emptyMap<String, Int>()
        repeat(12) { map = Difficulty.record(map, zitat, correct = true) }
        assertEquals(0, map["z"])
        repeat(15) { map = Difficulty.record(map, zitat, correct = false) }
        assertEquals(10, map["z"])
    }

    @Test
    fun `repeat option does not change the pool signature`() {
        assertEquals(QuizFilter().poolSignature, QuizFilter(repeatWrong = true).poolSignature)
    }
}
