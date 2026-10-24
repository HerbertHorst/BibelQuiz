package com.herberthorst.bibelquiz.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.Normalizer

/** Ergebnis eines Imports: fertiger Katalog plus Hinweise zu übersprungenen Zeilen. */
data class ImportResult(
    val meta: CatalogMeta,
    val data: CatalogData,
    val skippedIncomplete: Int = 0,
)

/**
 * Wandelt hochgeladene Dateien (JSON oder Excel) in einen Katalog um.
 * Entspricht catalogImport.js / catalogConverter.mjs der Web-App.
 */
object CatalogImport {

    fun slugify(text: String): String {
        val replaced = text.lowercase()
            .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        val noAccents = Normalizer.normalize(replaced, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return noAccents.replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "katalog" }
    }

    /** "1.Mose" -> "1. Mose"; andere Namen bleiben unverändert. */
    fun normalizeBookName(name: String): String =
        name.trim().replace(Regex("^(\\d+)\\.\\s*"), "$1. ")

    /**
     * Liest eine Datei. [fileName] entscheidet über das Format (.json oder .xlsx).
     * [id] ersetzt einen bestehenden Katalog, sonst wird aus dem Titel eine id gebildet.
     */
    fun parse(
        fileName: String,
        bytes: ByteArray,
        title: String,
        type: CatalogType,
        id: String? = null,
    ): ImportResult {
        val catalogId = id ?: slugify(title)
        val base = CatalogMeta(
            id = catalogId,
            title = title.ifBlank { catalogId },
            type = type.type,
            introText = type.introText,
            category = catalogId,
            file = "$catalogId.json",
        )
        return if (fileName.lowercase().endsWith(".json")) {
            fromJson(bytes.toString(Charsets.UTF_8), base)
        } else {
            fromSheets(XlsxReader.read(bytes), base)
        }
    }

    // --- JSON ---------------------------------------------------------------

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Akzeptiert drei Formen: flache Liste, { Buch: [Fragen] } oder
     * { Kategorie: { Buch: [Fragen] } }.
     */
    fun fromJson(text: String, base: CatalogMeta): ImportResult {
        val root = json.parseToJsonElement(text)
        var skipped = 0
        fun questions(el: JsonElement): List<RawQuestion> =
            (el as? JsonArray).orEmpty().mapNotNull { q ->
                rowToQuestion(jsonRow(q)).also { if (it == null) skipped++ }
            }

        val data: Map<String, Map<String, List<RawQuestion>>> = when {
            root is JsonArray -> mapOf(base.category to mapOf(base.title to questions(root)))
            root is JsonObject && root.values.firstOrNull() is JsonArray ->
                mapOf(base.category to root.mapKeys { normalizeBookName(it.key) }.mapValues { questions(it.value) })
            root is JsonObject -> root.mapValues { (_, books) ->
                (books as? JsonObject).orEmpty()
                    .mapKeys { normalizeBookName(it.key) }
                    .mapValues { questions(it.value) }
            }
            else -> throw IllegalArgumentException("Unbekanntes JSON-Format.")
        }
        val cleaned = data.mapValues { (_, books) -> books.filterValues { it.isNotEmpty() } }
            .filterValues { it.isNotEmpty() }
        return ImportResult(metaFor(base, cleaned), cleaned, skipped)
    }

    private fun jsonRow(el: JsonElement): Map<String, String> =
        (el as? JsonObject).orEmpty().mapValues { (_, v) ->
            (v as? JsonPrimitive)?.contentOrNull.orEmpty()
        }

    // --- Excel --------------------------------------------------------------

    /** Ein Tabellenblatt je Buch, erste Zeile = Spaltennamen. */
    fun fromSheets(sheets: Map<String, List<Map<String, String>>>, base: CatalogMeta): ImportResult {
        val books = linkedMapOf<String, List<RawQuestion>>()
        var skipped = 0
        for ((sheetName, sheetRows) in sheets) {
            val rows = sheetRows.map(::canonicalColumns)
            val list = rows.mapNotNull { row ->
                rowToQuestion(row).also { if (it == null && row["question"].orEmpty().isNotBlank()) skipped++ }
            }
            if (list.isNotEmpty()) books[normalizeBookName(sheetName)] = list
        }
        val data = mapOf(base.category to books)
        return ImportResult(metaFor(base, data), data, skipped)
    }

    private val COLUMNS = listOf("question", "choice1", "choice2", "choice3", "choice4", "answer", "biblePassageTipp")
        .associateBy { it.lowercase() }

    /** Spaltennamen ohne Rücksicht auf Groß-/Kleinschreibung und Leerzeichen ("Choice 1" = "choice1"). */
    private fun canonicalColumns(row: Map<String, String>): Map<String, String> =
        row.mapKeys { (name, _) -> COLUMNS[name.lowercase().replace(" ", "")] ?: name }

    /** Eine Zeile -> gültige Frage oder null (fehlende Antwort/Auswahl). */
    fun rowToQuestion(row: Map<String, String>): RawQuestion? {
        val question = row["question"].orEmpty().trim()
        val choices = (1..4).map { row["choice$it"].orEmpty().trim() }
        val answer = row["answer"].orEmpty().trim().toDoubleOrNull()?.toInt()
        if (question.isEmpty() || choices.any { it.isEmpty() } || answer == null || answer !in 1..4) {
            return null
        }
        return RawQuestion(
            question = question,
            biblePassageTipp = row["biblePassageTipp"].orEmpty().trim(),
            choice1 = choices[0],
            choice2 = choices[1],
            choice3 = choices[2],
            choice4 = choices[3],
            answer = answer,
        )
    }

    private fun metaFor(base: CatalogMeta, data: CatalogData): CatalogMeta {
        val books = data.values.flatMap { it.keys }.distinct()
        val count = data.values.sumOf { b -> b.values.sumOf { it.size } }
        return base.copy(
            category = data.keys.firstOrNull() ?: base.category,
            books = books,
            questionCount = count,
            generatedAt = java.time.LocalDate.now().toString(),
        )
    }
}
