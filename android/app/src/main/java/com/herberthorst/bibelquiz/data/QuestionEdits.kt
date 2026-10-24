package com.herberthorst.bibelquiz.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/** Inhalt einer Frage, wie man ihn im Editor bearbeitet. */
@Serializable
data class QuestionContent(
    val question: String,
    val choices: List<String>,
    /** Indizes der richtigen Antworten in [choices]. */
    val correct: List<Int>,
    val passage: String = "",
) {
    /** Mindestens eine Antwort, keine leeren Texte, mindestens eine richtige Antwort. */
    val isValid: Boolean
        get() = question.isNotBlank() && choices.isNotEmpty() && choices.all { it.isNotBlank() } &&
            correct.isNotEmpty() && correct.all { it in choices.indices }

    fun normalized() = copy(
        question = question.trim(),
        choices = choices.map { it.trim() },
        correct = correct.distinct().sorted(),
        passage = passage.trim(),
    )

    companion object {
        fun from(raw: RawQuestion) = QuestionContent(
            question = raw.question,
            choices = listOf(raw.choice1, raw.choice2, raw.choice3, raw.choice4),
            correct = listOf((raw.answer - 1).coerceIn(0, 3)),
            passage = raw.biblePassageTipp,
        )
    }
}

/**
 * Eine eigene Änderung an den Katalogen: entweder eine geänderte mitgelieferte
 * Frage ([original] gesetzt, [id] = Schlüssel der Originalfrage) oder eine neu
 * hinzugefügte Frage ([original] = null). Die Katalogdateien selbst bleiben
 * unverändert, die Änderungen werden beim Laden darübergelegt.
 */
@Serializable
data class QuestionEdit(
    val id: String,
    val catalogId: String,
    val category: String,
    val book: String,
    val content: QuestionContent,
    val original: QuestionContent? = null,
    val changedAt: Long = 0,
) {
    val added: Boolean get() = original == null

    /** Gleicher Inhalt (Zeitpunkt egal) – dann ist beim Zusammenführen nichts zu entscheiden. */
    fun sameAs(other: QuestionEdit) =
        content.normalized() == other.content.normalized() && book == other.book && catalogId == other.catalogId

    companion object {
        fun newId(): String = "neu/" + UUID.randomUUID().toString()
    }
}

/** Datei zum Teilen: alle eigenen Änderungen. */
@Serializable
data class EditBundle(
    val format: String = FORMAT,
    val version: Int = 1,
    val edits: List<QuestionEdit>,
) {
    companion object {
        const val FORMAT = "bibelquiz-aenderungen"
    }
}

/** Ergebnis beim Laden fremder Änderungen. */
data class MergePlan(
    /** Kann ohne Rückfrage übernommen werden (bei mir noch nicht verändert). */
    val incoming: List<QuestionEdit>,
    /** Habe ich schon genauso. */
    val identical: Int,
    /** Beide haben dieselbe Frage unterschiedlich geändert: (meine, fremde). */
    val conflicts: List<Pair<QuestionEdit, QuestionEdit>>,
)

object EditMerge {
    fun plan(local: List<QuestionEdit>, incoming: List<QuestionEdit>): MergePlan {
        val mine = local.associateBy { it.id }
        val fresh = mutableListOf<QuestionEdit>()
        val conflicts = mutableListOf<Pair<QuestionEdit, QuestionEdit>>()
        var identical = 0
        for (theirs in incoming.distinctBy { it.id }) {
            val own = mine[theirs.id]
            when {
                own == null -> fresh += theirs
                own.sameAs(theirs) -> identical++
                else -> conflicts += own to theirs
            }
        }
        return MergePlan(fresh, identical, conflicts)
    }

    /** Wendet den Plan an; [takeTheirs] sagt je Konflikt-id, ob die fremde Version gewinnt. */
    fun apply(local: List<QuestionEdit>, plan: MergePlan, takeTheirs: Set<String>): List<QuestionEdit> {
        val result = linkedMapOf<String, QuestionEdit>()
        for (e in local) result[e.id] = e
        for (e in plan.incoming) result[e.id] = e
        for ((_, theirs) in plan.conflicts) if (theirs.id in takeTheirs) result[theirs.id] = theirs
        return result.values.toList()
    }
}

/** Speichert die eigenen Änderungen in edits.json im App-Speicher. */
class EditRepository(baseDir: File) {
    private val file = File(baseDir, "edits.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val listSerializer = ListSerializer(QuestionEdit.serializer())

    fun load(): List<QuestionEdit> =
        if (file.exists()) runCatching { json.decodeFromString(listSerializer, file.readText()) }.getOrDefault(emptyList())
        else emptyList()

    fun save(edits: List<QuestionEdit>) {
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(listSerializer, edits))
    }

    fun upsert(edit: QuestionEdit) = save(load().filter { it.id != edit.id } + edit)

    fun remove(id: String) = save(load().filter { it.id != id })

    fun export(edits: List<QuestionEdit> = load()): String =
        json.encodeToString(EditBundle.serializer(), EditBundle(edits = edits))

    /** Liest eine geteilte Datei; wirft eine verständliche Meldung bei falschem Format. */
    fun parseShared(text: String): List<QuestionEdit> {
        val bundle = runCatching { json.decodeFromString(EditBundle.serializer(), text) }.getOrNull()
        require(bundle != null && bundle.format == EditBundle.FORMAT) { "Das ist keine Datei mit geteilten Fragen-Änderungen." }
        return bundle.edits.filter { it.content.isValid }
    }
}
