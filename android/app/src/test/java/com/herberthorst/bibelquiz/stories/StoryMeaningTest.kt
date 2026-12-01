package com.herberthorst.bibelquiz.stories

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MeaningRulesTest {
    private fun sims(vararg v: Float) = floatArrayOf(*v)

    @Test
    fun `recognized needs clear first place, enough words and one keyword point`() {
        val input = "ein hirtenjunge tötet einen riesen mit einem stein"
        assertEquals(Meaning.RECOGNIZED, MeaningRules.judge(sims(0.86f, 0.83f, 0.80f), 0, input, 1))
        assertEquals("ohne Stichwortpunkt", Meaning.NEAR, MeaningRules.judge(sims(0.86f, 0.83f, 0.80f), 0, input, 0))
        assertEquals("zu knapp vor Platz 2", Meaning.NEAR, MeaningRules.judge(sims(0.86f, 0.855f, 0.80f), 0, input, 1))
        assertEquals("zu wenig Inhaltswörter", Meaning.NEAR, MeaningRules.judge(sims(0.86f, 0.83f), 0, "der riese stein", 1))
        assertEquals("nicht unter den ersten 3", Meaning.NONE, MeaningRules.judge(sims(0.83f, 0.86f, 0.85f, 0.84f), 0, input, 1))
        assertEquals("zu unähnlich", Meaning.NONE, MeaningRules.judge(sims(0.80f, 0.70f), 0, input, 1))
    }
}

/** Läuft mit dem echten Modell aus den Assets (Desktop-Fassung von ONNX Runtime). */
class StoryMeaningModelTest {
    private val assets = File("src/main/assets/meaning")
    private val tokenizer = UnigramTokenizer(File(assets, "tokenizer.json").readText())
    private val embedder by lazy { OnnxEmbedder(File(assets, "model.onnx").readBytes(), tokenizer) }

    @Test
    fun `tokenizer splits words like the Python reference`() {
        // Erwartete Ids aus Hugging Face tokenizers mit derselben tokenizer.json.
        val cases = mapOf(
            "query: die bauen einen riesen turm" to intArrayOf(0, 39, 795, 12, 60, 6, 15190, 1085, 6, 3895, 32, 1166, 37, 2),
            "passage: Der Turmbau zu Babel. Gott verwirrte ihre Sprache." to
                intArrayOf(0, 10881, 12, 805, 1973, 2827, 33, 311, 23879, 5, 9548, 365, 5461, 5092, 3518, 15454, 5, 2),
            "Nebukadnezar, Schadrach & Abed-Nego im Feuerofen!" to
                intArrayOf(0, 534, 8723, 4023, 2680, 4, 10424, 1542, 176, 440, 56, 4635, 9, 557, 1553, 403, 21343, 2017, 32, 36, 2),
            "Zachäus  klettert auf   einen Maulbeerfeigenbaum" to
                intArrayOf(0, 17532, 630, 185, 353, 13208, 18, 450, 1085, 592, 173, 289, 52, 1207, 3326, 310, 253, 2),
            "Wolkenkratzer 153 Fische – „Handy“" to intArrayOf(0, 10988, 690, 5030, 2015, 14833, 22137, 13, 43, 118, 13575, 876, 134, 2),
        )
        for ((text, ids) in cases) assertArrayEquals(text, ids, tokenizer.encode(text))
    }

    @Test
    fun `model gives the same similarities as the Python reference`() {
        val q = embedder.embed("query: die bauen einen riesen turm")
        val babel = embedder.embed("passage: Der Turmbau zu Babel. Gott verwirrte ihre Sprache.")
        val jona = embedder.embed("passage: Jona und der große Fisch")
        assertEquals(0.80129f, dot(q, babel), 0.01f)
        assertEquals(0.76708f, dot(q, jona), 0.01f)
    }

    @Test
    fun `test descriptions are recognized by keywords or meaning, without false recognitions`() = runBlocking {
        val stories = StoryImport.parse(File("src/main/assets/stories/raetsel-geschichten.xlsx").readBytes()).stories
        val unique = stories.distinctBy { it.title }
        val meaning = StoryMeaning { embedder }
        val start = System.nanoTime()
        meaning.prepare(stories)
        println("Vektoren für ${unique.size} Geschichten: ${(System.nanoTime() - start) / 1_000_000} ms")
        val lines = File("src/test/resources/beschreibungen.tsv").readLines().filter { it.isNotBlank() }.map { it.split("\t") }
        val recognized = mutableMapOf("normal" to 0, "umschrieben" to 0)
        val byMeaning = mutableMapOf("normal" to 0, "umschrieben" to 0)
        val wrong = mutableListOf<String>()
        var time = 0L
        for ((idx, type, text) in lines) {
            val target = unique[idx.toInt() - 1]
            val kw = StoryGame.keywords(target)
            val found = StoryMatcher.matches(kw, text)
            val t0 = System.nanoTime()
            val m = meaning.judge(stories, target, text, StoryMatcher.points(kw, found))
            time += System.nanoTime() - t0
            val byKeywords = StoryMatcher.recognized(kw, found)
            if (byKeywords || m == Meaning.RECOGNIZED) recognized[type] = recognized[type]!! + 1
            if (!byKeywords && m == Meaning.RECOGNIZED) { byMeaning[type] = byMeaning[type]!! + 1; println("NUR BEDEUTUNG: ${target.title} <- $text") }
            // Als eine andere Geschichte "nach Bedeutung erkannt"? (Stichwortpunkte der anderen Geschichte zählen)
            for (other in unique) {
                if (other.title == target.title) continue
                val okw = StoryGame.keywords(other)
                val pts = StoryMatcher.points(okw, StoryMatcher.matches(okw, text))
                if (pts >= 1 && meaning.judge(stories, other, text, pts) == Meaning.RECOGNIZED) wrong += "$text -> ${other.title}"
            }
        }
        println("Erkannt (Stichwörter oder Bedeutung): $recognized, davon nur durch Bedeutung: $byMeaning")
        println("Zeit pro Beschreibung: ${time / lines.size / 1_000_000} ms; falsch erkannt: ${wrong.size}\n" + wrong.joinToString("\n"))
        assertEquals(81, recognized["normal"])
        assertTrue("umschrieben: $recognized", recognized["umschrieben"]!! >= 62)
        assertTrue(wrong.joinToString("\n"), wrong.size <= 2)
    }

    @Test
    fun `vague descriptions are not recognized`() = runBlocking {
        val stories = StoryImport.parse(File("src/main/assets/stories/raetsel-geschichten.xlsx").readBytes()).stories
        val meaning = StoryMeaning { embedder }
        val vague = listOf(
            "keine ahnung", "hallo", "jesus", "ein wunder", "ein mann geht in eine stadt und redet mit leuten",
            "jesus macht ein wunder und alle staunen", "jemand wird geheilt und lobt gott", "ein prophet redet mit dem könig",
            "eine frau hilft einem mann", "jemand stirbt und wird begraben", "ein engel erscheint in der nacht",
        )
        for (text in vague) for (story in stories.distinctBy { it.title }) {
            val kw = StoryGame.keywords(story)
            val pts = StoryMatcher.points(kw, StoryMatcher.matches(kw, text))
            if (StoryMatcher.recognized(kw, StoryMatcher.matches(kw, text))) continue
            assertTrue("$text -> ${story.title}", meaning.judge(stories, story, text, pts) != Meaning.RECOGNIZED)
        }
    }

    @Test
    fun `sentences used in the screenshots behave as shown`() = runBlocking {
        val stories = StoryImport.parse(File("src/main/assets/stories/raetsel-geschichten.xlsx").readBytes()).stories
        val meaning = StoryMeaning { embedder }
        fun judge(title: String, text: String): Meaning {
            val story = stories.first { it.title == title }
            val kw = StoryGame.keywords(story)
            return runBlocking { meaning.judge(stories, story, text, StoryMatcher.points(kw, StoryMatcher.matches(kw, text))) }
        }
        assertEquals(Meaning.NEAR, judge("Petrus geht auf dem Wasser", "die jünger sind im boot"))
        val speisung = "ein junge gibt sein essen her und tausende leute werden satt und es bleiben zwölf körbe übrig"
        val kw = StoryGame.keywords(stories.first { it.title == "Die Speisung der Fünftausend" })
        assertTrue(!StoryMatcher.recognized(kw, StoryMatcher.matches(kw, speisung)))
        assertEquals(Meaning.RECOGNIZED, judge("Die Speisung der Fünftausend", speisung))
    }

    private fun dot(a: FloatArray, b: FloatArray) = a.indices.fold(0f) { s, i -> s + a[i] * b[i] }
}
