package com.herberthorst.bibelquiz.data

import kotlinx.serialization.Serializable

/** Eine Frage so, wie sie in den Katalog-Dateien steht (Format der alten Web-App). */
@Serializable
data class RawQuestion(
    val question: String,
    val biblePassageTipp: String = "",
    val choice1: String,
    val choice2: String,
    val choice3: String,
    val choice4: String,
    val answer: Int,
)

/** Katalogdaten: Kategorie -> Buch -> Fragen. */
typealias CatalogData = Map<String, Map<String, List<RawQuestion>>>

@Serializable
data class CatalogMeta(
    val id: String,
    val title: String,
    val type: String,
    val introText: String = "",
    val category: String = "",
    val file: String = "",
    val books: List<String> = emptyList(),
    val questionCount: Int = 0,
    val generatedAt: String = "",
    /** "AT", "NT" oder leer (alle Bücher); bestimmt die Buchauswahl im Editor. */
    val testament: String = "",
    /** Selbst in der App angelegte Kategorie (Fragen liegen als eigene Fragen vor). */
    val custom: Boolean = false,
)

@Serializable
data class CatalogIndex(val catalogs: List<CatalogMeta> = emptyList())

/** Typ-Voreinstellungen beim Import; bestimmen den Einleitungstext. */
enum class CatalogType(val type: String, val introText: String, val label: String) {
    ZITATE("Zitate", "Wer hat gesagt:", "Wer hat gesagt (Zitate)"),
    WO_STEHT("Wo steht", "Wo steht:", "Wo steht"),
    ALLGEMEIN("Allgemeine Fragen", "", "Allgemeine Fragen / Zahlen"),
}

/** Aufbereitete Frage, wie das Quiz sie benutzt. */
data class Question(
    /** Eindeutiger Schlüssel (Kategorie/Buch/Fragetext) für den Spielstand. */
    val key: String,
    val text: String,
    val passage: String,
    /** Antwortmöglichkeiten (mindestens eine; eigene Fragen können mehr oder weniger als vier haben). */
    val choices: List<String>,
    /** Indizes der richtigen Antworten in [choices]; mindestens eine. */
    val correct: Set<Int>,
    val book: String,
    val type: String,
    val introText: String,
    /** Herkunft, damit Änderungen der Frage zugeordnet werden können. */
    val catalogId: String = "",
    val category: String = "",
    /** Selbst geändert bzw. selbst hinzugefügt (siehe [QuestionEdit]). */
    val edited: Boolean = false,
    val added: Boolean = false,
) {
    val content: QuestionContent get() = QuestionContent(text, choices, correct.sorted(), passage)

    /** Quiz-Kategorie, zu der die Frage gehört (siehe [QuizCategories]). */
    val categoryId: String get() = QuizCategories.idFor(type, book)
}

/** Eine auswählbare Quiz-Kategorie, z. B. "Wer hat gesagt" oder "Zahlenfragen". */
data class QuizCategory(val id: String, val label: String)

object QuizCategories {
    const val ZAHLEN_BOOK = "Zahlen"
    const val ZAHLEN_TYPE = "Allgemeine Fragen"
    const val ZAHLEN_ID = "zahlen"

    /**
     * Fragen aus dem Buch "Zahlen" der Allgemeinen Fragen bilden eine eigene
     * Kategorie "Zahlenfragen"; alles andere wird nach Katalog-Typ gruppiert.
     */
    fun idFor(type: String, book: String): String =
        if (type == ZAHLEN_TYPE && book == ZAHLEN_BOOK) ZAHLEN_ID else "type:$type"

    /** Alle Kategorien der übergebenen Fragen, in stabiler Reihenfolge. */
    fun fromQuestions(questions: List<Question>): List<QuizCategory> {
        val result = linkedMapOf<String, QuizCategory>()
        for (q in questions) {
            val id = q.categoryId
            if (id in result) continue
            result[id] = QuizCategory(id, labelFor(id, q.introText, q.type))
        }
        // Zahlenfragen ans Ende, damit die "großen" Kategorien vorne stehen.
        return result.values.sortedBy { if (it.id == ZAHLEN_ID) 1 else 0 }
    }

    private fun labelFor(id: String, introText: String, type: String): String {
        if (id == ZAHLEN_ID) return "Zahlenfragen"
        // Eigene Kategorien heißen so, wie sie angelegt wurden.
        if (CatalogType.entries.none { it.type == type } && type.isNotBlank()) return type
        val intro = introText.trim().removeSuffix(":").trim()
        return intro.ifEmpty { type.ifEmpty { "Sonstige" } }
    }
}
