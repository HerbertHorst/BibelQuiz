package com.herberthorst.bibelquiz.quiz

import com.herberthorst.bibelquiz.question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizGameTest {

    private val questions = listOf(
        question("q1", book = "1. Mose"),
        question("q2", book = "2. Mose", answerIndex = 2),
        question("q3", book = "Matthäus"),
        question("z1", book = "Zahlen", type = "Allgemeine Fragen", intro = ""),
    )

    @Test
    fun `round contains every matching question exactly once`() {
        val game = QuizGame(Random(1))
        game.startRound(questions, QuizFilter(), emptyMap())
        val seen = mutableListOf<String>()
        while (!game.isFinished) {
            val current = game.current!!
            seen += current.question.text
            game.answer(current.correctSlots.first(), repeatWrong = false)
            game.next()
        }
        assertEquals(questions.map { it.text }.sorted(), seen.sorted())
        assertEquals(4, game.answered)
        assertEquals(4, game.correct)
    }

    @Test
    fun `shuffled choices keep the right answer`() {
        repeat(20) { seed ->
            val game = QuizGame(Random(seed))
            game.startRound(listOf(questions[1]), QuizFilter(), emptyMap())
            val p = game.current!!
            assertEquals("q2-C", p.choices[p.correctSlots.first()])
            assertEquals(p.question.choices.toSet(), p.choices.toSet())
        }
    }

    @Test
    fun `wrong answer is repeated only when the option is on`() {
        val game = QuizGame(Random(3))
        game.startRound(listOf(questions[0]), QuizFilter(), emptyMap())
        val wrongSlot = (game.current!!.correctSlots.first() + 1) % 4
        game.answer(wrongSlot, repeatWrong = true)
        assertEquals("q1", game.next()?.question?.text)

        game.startRound(listOf(questions[0]), QuizFilter(), emptyMap())
        game.answer((game.current!!.correctSlots.first() + 1) % 4, repeatWrong = false)
        assertNull(game.next())
        assertTrue(game.isFinished)
    }

    @Test
    fun `answers update the difficulty level`() {
        val game = QuizGame(Random(4))
        game.startRound(listOf(questions[0]), QuizFilter(), emptyMap())
        game.answer(game.current!!.correctSlots.first(), repeatWrong = false)
        assertEquals(Difficulty.DEFAULT - 1, game.difficulty["q1"])

        game.startRound(listOf(questions[0]), QuizFilter(), game.difficulty)
        game.answer((game.current!!.correctSlots.first() + 1) % 4, repeatWrong = false)
        assertEquals(Difficulty.DEFAULT, game.difficulty["q1"])
    }

    @Test
    fun `saved session continues with the same question`() {
        val game = QuizGame(Random(5))
        game.startRound(questions, QuizFilter(), emptyMap())
        game.answer(game.current!!.correctSlots.first(), repeatWrong = false)
        game.next()
        val session = game.toSession()

        val restored = QuizGame(Random(99))
        assertTrue(restored.restore(session, questions, QuizFilter(), emptyMap()))
        assertEquals(game.current!!.question.key, restored.current!!.question.key)
        assertEquals(game.remainingCount, restored.remainingCount)
        assertEquals(1, restored.answered)
    }

    @Test
    fun `session from another filter is not restored`() {
        val game = QuizGame(Random(6))
        game.startRound(questions, QuizFilter(), emptyMap())
        val other = QuizFilter(excludedBooks = setOf("Matthäus"))
        assertFalse(QuizGame().restore(game.toSession(), questions, other, emptyMap()))
    }

    @Test
    fun `session survives deleted questions`() {
        val game = QuizGame(Random(7))
        game.startRound(questions, QuizFilter(), emptyMap())
        val session = game.toSession()
        val fewer = questions.filter { it.key != session.current }
        val restored = QuizGame(Random(7))
        assertTrue(restored.restore(session, fewer, QuizFilter(), emptyMap()))
        assertTrue(restored.current!!.question in fewer)
    }
}
