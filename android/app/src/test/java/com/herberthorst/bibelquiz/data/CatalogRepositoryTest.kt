package com.herberthorst.bibelquiz.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CatalogRepositoryTest {

    @get:Rule
    val temp = TemporaryFolder()

    /** Die echten mitgelieferten Kataloge aus src/main/assets. */
    private val assets = File("src/main/assets/catalogs")
    private val bundled = object : CatalogRepository.BundledCatalogs {
        override fun index() = Json { ignoreUnknownKeys = true }
            .decodeFromString(CatalogIndex.serializer(), File(assets, "index.json").readText())
        override fun data(file: String) = File(assets, file).readText()
    }

    @Test
    fun `bundled catalogs are seeded once with all questions`() {
        val repo = CatalogRepository(temp.root, bundled)
        repo.ensureSeeded()
        assertEquals(listOf("zitate-at", "zitate-nt", "allgemeine-fragen"), repo.listInstalled().map { it.id })
        val questions = repo.loadQuestions()
        assertEquals(834 + 196 + 258, questions.size)
        assertTrue(questions.all { it.correct.single() in 0..3 && it.choices.size == 4 })
        assertEquals(239, questions.count { it.categoryId == QuizCategories.ZAHLEN_ID })

        // Gelöschte Kataloge kommen beim nächsten Start nicht zurück ...
        repo.remove("zitate-nt")
        CatalogRepository(temp.root, bundled).ensureSeeded()
        assertEquals(2, repo.listInstalled().size)
        // ... aber über "Standard wiederherstellen".
        repo.restoreBundled()
        assertEquals(3, repo.listInstalled().size)
    }

    @Test
    fun `imported catalog replaces one with the same id`() {
        val repo = CatalogRepository(temp.root, bundled)
        val raw = RawQuestion("F", "", "a", "b", "c", "d", 2)
        repo.addOrReplace(CatalogMeta("eigen", "Eigen", "Zitate"), mapOf("eigen" to mapOf("Ruth" to listOf(raw))))
        repo.addOrReplace(CatalogMeta("eigen", "Eigen 2", "Zitate"), mapOf("eigen" to mapOf("Ruth" to listOf(raw, raw.copy(question = "G")))))
        assertEquals(listOf("Eigen 2"), repo.listInstalled().map { it.title })
        assertEquals(2, repo.loadQuestions().size)
        assertEquals(1, repo.loadQuestions().first().correct.single())
    }
}
