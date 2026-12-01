package com.herberthorst.bibelquiz.stories

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.float
import java.text.Normalizer
import kotlin.math.sqrt

/**
 * Erkennung nach Bedeutung (Test ab 12.4).
 *
 * Ein kleines Sprachmodell (multilingual-e5-small, auf deutsche Wörter gekürzt, ca. 33 MB) rechnet
 * Beschreibung und jede Geschichte (Titel, Zusammenfassung, Stichwörter) in Zahlenreihen um. Je ähnlicher
 * die Bedeutung, desto näher liegen sie beieinander. Alles läuft auf dem Handy, ohne Internet.
 *
 * Regeln (gemessen an 162 Testbeschreibungen, siehe docs/stichwort-regeln.md):
 * - **Erkannt**: Die gesuchte Geschichte ist die ähnlichste von allen, Ähnlichkeit mindestens [RECOGNIZED],
 *   Abstand zur zweitbesten mindestens [MARGIN], die Eingabe hat mindestens [MIN_WORDS] Inhaltswörter
 *   und es ist schon mindestens 1 Stichwortpunkt getroffen.
 * - **Nah dran**: Die Geschichte ist unter den 3 ähnlichsten und die Ähnlichkeit ist mindestens [NEAR].
 */
enum class Meaning { NONE, NEAR, RECOGNIZED }

/** Rechnet Texte in normierte Vektoren um. */
fun interface TextEmbedder {
    fun embed(text: String): FloatArray
}

object MeaningRules {
    const val RECOGNIZED = 0.83f
    const val MARGIN = 0.015f
    const val NEAR = 0.82f
    const val MIN_WORDS = 3

    private val filler = setOf(
        "der", "die", "das", "ein", "eine", "einen", "einem", "einer", "und", "oder", "in", "im", "mit", "von", "zu",
        "zum", "zur", "auf", "an", "am", "aus", "bei", "nach", "für", "über", "unter", "um", "wird", "werden", "ist",
        "sind", "hat", "haben", "es", "er", "sie", "wir", "ich", "du", "sich", "den", "dem", "des", "dann", "aber",
        "weil", "dass", "als", "wie", "so", "auch", "nicht", "noch", "nur", "alle",
    )

    fun contentWords(text: String): Int = Regex("\\p{L}+").findAll(text.lowercase()).count { it.value !in filler }

    /** Text, für den die Geschichte steht (wie im Test: Titel, Zusammenfassung, alle Stichwörter). */
    fun storyText(story: Story): String {
        val words = StoryGame.keywords(story).flatMap { listOf(it.word) + it.alternatives }.joinToString(" ")
        return "${story.title}. ${story.summary} Stichwörter: $words"
    }

    /**
     * [similarities]: Ähnlichkeit der Beschreibung zu jeder Geschichte, [target] die gesuchte.
     */
    fun judge(similarities: FloatArray, target: Int, input: String, keywordPoints: Int): Meaning {
        if (similarities.isEmpty() || target !in similarities.indices) return Meaning.NONE
        val order = similarities.indices.sortedByDescending { similarities[it] }
        val own = similarities[target]
        val rank = order.indexOf(target)
        val second = order.getOrNull(1)?.let { similarities[it] } ?: -1f
        if (rank == 0 && own >= RECOGNIZED && own - second >= MARGIN && contentWords(input) >= MIN_WORDS && keywordPoints >= 1) {
            return Meaning.RECOGNIZED
        }
        if (rank < 3 && own >= NEAR && contentWords(input) >= 2) return Meaning.NEAR
        return Meaning.NONE
    }
}

/**
 * Hält die Vektoren aller Geschichten (einmal berechnet, dann zwischengespeichert) und bewertet Beschreibungen.
 * [embedder] wird erst beim ersten Gebrauch geladen; schlägt das fehl, bleibt die Bedeutungserkennung aus.
 */
open class StoryMeaning(private val load: () -> TextEmbedder) {
    private val lock = Mutex()
    private var embedder: TextEmbedder? = null
    private var failed = false
    private val vectors = HashMap<String, FloatArray>()

    private fun embedder(): TextEmbedder? {
        if (embedder == null && !failed) embedder = runCatching(load).onFailure { failed = true }.getOrNull()
        return embedder
    }

    /** Vektoren vorab berechnen, damit die erste Beschreibung schnell geht. */
    open suspend fun prepare(stories: List<Story>) = lock.withLock {
        val e = embedder() ?: return@withLock
        for (s in stories.distinctBy { it.title }) {
            val text = MeaningRules.storyText(s)
            if (text !in vectors) vectors[text] = e.embed("passage: $text")
        }
    }

    open suspend fun judge(stories: List<Story>, target: Story, input: String, keywordPoints: Int): Meaning = lock.withLock {
        val e = embedder() ?: return@withLock Meaning.NONE
        val unique = stories.distinctBy { it.title }
        val q = e.embed("query: ${input.trim()}")
        val sims = FloatArray(unique.size) { i ->
            val text = MeaningRules.storyText(unique[i])
            dot(q, vectors.getOrPut(text) { e.embed("passage: $text") })
        }
        MeaningRules.judge(sims, unique.indexOfFirst { it.title == target.title }, input, keywordPoints)
    }

    private fun dot(a: FloatArray, b: FloatArray): Float {
        var s = 0f
        for (i in a.indices) s += a[i] * b[i]
        return s
    }
}

/**
 * SentencePiece-Unigram-Tokenizer für tokenizer.json (Format von Hugging Face), wie bei XLM-RoBERTa/e5:
 * NFKC-Normalisierung, Leerzeichen als "▁", dann die Zerlegung mit der höchsten Gesamtwahrscheinlichkeit (Viterbi).
 */
class UnigramTokenizer(json: String, private val maxLength: Int = 256) {
    private val pieces = HashMap<String, Int>()
    private val scores: FloatArray
    private val maxPiece: Int
    private val unkId: Int
    private val unkScore: Float

    init {
        val root = Json.parseToJsonElement(json).jsonObject
        val model = root["model"]!!.jsonObject
        val vocab = model["vocab"]!!.jsonArray
        scores = FloatArray(vocab.size)
        var longest = 1
        vocab.forEachIndexed { i, entry ->
            val pair = entry as JsonArray
            val piece = pair[0].jsonPrimitive.content
            scores[i] = pair[1].jsonPrimitive.float
            if (i > 3) pieces.putIfAbsent(piece, i)
            if (piece.length > longest) longest = piece.length
        }
        maxPiece = longest
        unkId = model["unk_id"]?.jsonPrimitive?.int ?: 3
        unkScore = (scores.minOrNull() ?: 0f) - 10f
    }

    fun encode(text: String): IntArray {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC).trim().replace(Regex("\\s+"), " ")
        val s = "▁" + normalized.replace(' ', '▁')
        val n = s.length
        val best = FloatArray(n + 1) { Float.NEGATIVE_INFINITY }
        val from = IntArray(n + 1)
        val id = IntArray(n + 1)
        best[0] = 0f
        for (i in 0 until n) {
            if (best[i] == Float.NEGATIVE_INFINITY) continue
            var matched = false
            for (len in 1..minOf(maxPiece, n - i)) {
                val p = pieces[s.substring(i, i + len)] ?: continue
                if (len == 1) matched = true
                val score = best[i] + scores[p]
                if (score > best[i + len]) { best[i + len] = score; from[i + len] = i; id[i + len] = p }
            }
            if (!matched) {
                val score = best[i] + unkScore
                if (score > best[i + 1]) { best[i + 1] = score; from[i + 1] = i; id[i + 1] = unkId }
            }
        }
        val out = ArrayList<Int>()
        var pos = n
        while (pos > 0) { out += id[pos]; pos = from[pos] }
        out.reverse()
        val body = out.take(maxLength - 2)
        return (listOf(0) + body + listOf(2)).toIntArray()
    }
}

/** Vektor normieren (Länge 1), damit das Skalarprodukt die Kosinus-Ähnlichkeit ist. */
fun FloatArray.normalized(): FloatArray {
    var sum = 0f
    for (v in this) sum += v * v
    val len = sqrt(sum).takeIf { it > 0f } ?: 1f
    return FloatArray(size) { this[it] / len }
}
