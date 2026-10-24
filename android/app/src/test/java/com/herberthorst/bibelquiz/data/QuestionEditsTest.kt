package com.herberthorst.bibelquiz.data

import com.herberthorst.bibelquiz.question
import com.herberthorst.bibelquiz.quiz.QuizFilter
import com.herberthorst.bibelquiz.quiz.QuizGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.random.Random

class QuestionEditsTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val noBundled = object : CatalogRepository.BundledCatalogs {
        override fun index() = CatalogIndex()
        override fun data(file: String) = ""
    }

    private fun repoWithOneQuestion(): CatalogRepository {
        val repo = CatalogRepository(temp.root, noBundled)
        val raw = RawQuestion("Es werde Licht!", "1. Mose 1,3", "Gott", "Jesus", "Mose", "Noah", 1)
        repo.addOrReplace(CatalogMeta("zitate-at", "Zitate AT", "Zitate", "Wer hat gesagt:", "zitate"), mapOf("zitate" to mapOf("1. Mose" to listOf(raw))))
        return repo
    }

    private fun content(q: String, vararg choices: String, correct: List<Int> = listOf(0)) =
        QuestionContent(q, choices.toList(), correct)

    @Test
    fun `edits replace the original under the same key and new questions are added`() {
        val repo = repoWithOneQuestion()
        val original = repo.loadQuestions().single()
        val changed = QuestionEdit(
            original.key, "zitate-at", "zitate", "1. Mose",
            content("Es werde Licht.", "Gott", "Jesus", "Engel", correct = listOf(0, 1)),
            original.content,
        )
        val added = QuestionEdit(QuestionEdit.newId(), "zitate-at", "zitate", "Ruth", content("Wo du hingehst …", "Ruth"))
        val questions = repo.loadQuestions(listOf(changed, added))

        val edited = questions.first { it.key == original.key }
        assertEquals("Es werde Licht.", edited.text)
        assertEquals(listOf("Gott", "Jesus", "Engel"), edited.choices)
        assertEquals(setOf(0, 1), edited.correct)
        assertTrue(edited.edited)

        val mine = questions.first { it.added }
        assertEquals("Ruth", mine.book)
        assertEquals("Zitate", mine.type)
        assertEquals("Wer hat gesagt:", mine.introText)
        assertEquals(2, questions.size)
    }

    @Test
    fun `invalid edits are ignored`() {
        val repo = repoWithOneQuestion()
        val key = repo.loadQuestions().single().key
        val bad = QuestionEdit(key, "zitate-at", "zitate", "1. Mose", content("Frage", "a", correct = emptyList()), QuestionContent("x", listOf("y"), listOf(0)))
        assertEquals("Es werde Licht!", repo.loadQuestions(listOf(bad)).single().text)
        assertFalse(content("", "a").isValid)
        assertFalse(content("F", "a", "", correct = listOf(0)).isValid)
        assertTrue(content("F", "nur eine").isValid)
    }

    @Test
    fun `any correct answer counts when several are right`() {
        val q = question("Wer?").copy(correct = setOf(0, 2))
        repeat(10) { seed ->
            val game = QuizGame(Random(seed))
            game.startRound(listOf(q), QuizFilter(), emptyMap())
            val p = game.current!!
            assertEquals(2, p.correctSlots.size)
            assertTrue(game.answer(p.correctSlots.last(), repeatWrong = false).wasCorrect)
        }
    }

    @Test
    fun `merge finds new, identical and conflicting changes`() {
        val base = QuestionContent("F", listOf("a", "b"), listOf(0))
        fun edit(id: String, q: String) = QuestionEdit(id, "k", "c", "Ruth", base.copy(question = q), base, changedAt = 1)
        val mine = listOf(edit("1", "Meins"), edit("2", "Gleich"), edit("3", "Nur bei mir"))
        val theirs = listOf(edit("1", "Seins"), edit("2", "Gleich").copy(changedAt = 99), edit("4", "Nur beim Freund"))

        val plan = EditMerge.plan(mine, theirs)
        assertEquals(listOf("4"), plan.incoming.map { it.id })
        assertEquals(1, plan.identical)
        assertEquals(listOf("Meins" to "Seins"), plan.conflicts.map { it.first.content.question to it.second.content.question })

        val keepMine = EditMerge.apply(mine, plan, takeTheirs = emptySet()).associate { it.id to it.content.question }
        assertEquals(mapOf("1" to "Meins", "2" to "Gleich", "3" to "Nur bei mir", "4" to "Nur beim Freund"), keepMine)
        val takeTheirs = EditMerge.apply(mine, plan, takeTheirs = setOf("1")).associate { it.id to it.content.question }
        assertEquals("Seins", takeTheirs["1"])
    }

    @Test
    fun `shared file round trip and wrong files are rejected`() {
        val repo = EditRepository(temp.root)
        val e = QuestionEdit("neu/x", "k", "c", "Ruth", QuestionContent("F", listOf("a"), listOf(0)))
        repo.upsert(e)
        assertEquals(listOf(e), repo.parseShared(repo.export()))
        assertThrows(IllegalArgumentException::class.java) { repo.parseShared("""{"catalogs":[]}""") }
        assertThrows(IllegalArgumentException::class.java) { repo.parseShared("kein json") }
        repo.remove("neu/x")
        assertTrue(repo.load().isEmpty())
    }
}
