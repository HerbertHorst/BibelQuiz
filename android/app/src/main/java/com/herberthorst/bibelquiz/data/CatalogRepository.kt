package com.herberthorst.bibelquiz.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Verwaltet die installierten Kataloge als Dateien im App-Speicher:
 *   catalogs/index.json  -> Metadaten aller Kataloge
 *   catalogs/<id>.json   -> Katalogdaten { Kategorie: { Buch: [Frage] } }
 * Beim ersten Start werden die mitgelieferten Kataloge aus den Assets kopiert.
 */
class CatalogRepository(
    baseDir: File,
    private val bundled: BundledCatalogs,
) {
    /** Quelle der mitgelieferten Kataloge (in der App: Assets). */
    interface BundledCatalogs {
        fun index(): CatalogIndex
        fun data(file: String): String
    }

    private val dir = File(baseDir, "catalogs")
    private val indexFile = File(dir, "index.json")
    private val seededFlag = File(dir, ".seeded")

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val dataSerializer = MapSerializer(
        String.serializer(),
        MapSerializer(String.serializer(), ListSerializer(RawQuestion.serializer())),
    )

    fun listInstalled(): List<CatalogMeta> =
        if (indexFile.exists()) {
            runCatching { json.decodeFromString(CatalogIndex.serializer(), indexFile.readText()).catalogs }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }

    fun getData(id: String): CatalogData? {
        val file = dataFile(id)
        if (!file.exists()) return null
        return runCatching { json.decodeFromString(dataSerializer, file.readText()) }.getOrNull()
    }

    fun addOrReplace(meta: CatalogMeta, data: CatalogData) {
        dir.mkdirs()
        dataFile(meta.id).writeText(json.encodeToString(dataSerializer, data))
        val index = listInstalled().filter { it.id != meta.id } + meta
        writeIndex(index)
    }

    /** Legt eine eigene, leere Kategorie an und gibt ihre Id zurück. [testament]: "AT", "NT" oder leer. */
    fun createCustom(title: String, style: CatalogType, testament: String): String {
        val used = listInstalled().map { it.id }.toSet()
        val base = "eigene-" + CatalogImport.slugify(title)
        val id = if (base !in used) base else generateSequence(2) { it + 1 }.map { "$base-$it" }.first { it !in used }
        addOrReplace(
            CatalogMeta(id = id, title = title, type = title, introText = style.introText, category = title, testament = testament, custom = true),
            emptyMap(),
        )
        return id
    }

    fun remove(id: String) {
        dataFile(id).delete()
        writeIndex(listInstalled().filter { it.id != id })
    }

    /** Lädt einmalig die mitgelieferten Kataloge; spätere Löschungen bleiben bestehen. */
    fun ensureSeeded() {
        if (seededFlag.exists()) return
        restoreBundled()
        seededFlag.writeText("1")
    }

    /** Spielt alle mitgelieferten Kataloge (neu) ein; eigene Kataloge bleiben. */
    fun restoreBundled() {
        dir.mkdirs()
        for (meta in bundled.index().catalogs) {
            val data = runCatching { json.decodeFromString(dataSerializer, bundled.data(meta.file)) }.getOrNull()
                ?: continue
            addOrReplace(meta, data)
        }
    }

    /**
     * Alle Fragen aller installierten Kataloge, aufbereitet fürs Quiz. Eigene
     * Änderungen ([edits]) ersetzen die Originalfrage (gleicher Schlüssel, damit
     * Lernstand und Spielstand erhalten bleiben); neue Fragen kommen dazu.
     */
    fun loadQuestions(edits: List<QuestionEdit> = emptyList()): List<Question> {
        val byId = edits.associateBy { it.id }
        val result = mutableListOf<Question>()
        val seen = HashSet<String>()
        val metas = listInstalled()
        for (meta in metas) {
            val data = getData(meta.id) ?: continue
            for ((category, books) in data) {
                for ((book, questions) in books) {
                    for (raw in questions) {
                        val key = "$category/$book/${raw.question}"
                        if (!seen.add(key)) continue
                        val edit = byId[key]?.takeIf { !it.added && it.content.isValid }
                        result += question(key, edit?.content ?: QuestionContent.from(raw), book, meta, category, edit != null, false)
                    }
                }
            }
        }
        val metaById = metas.associateBy { it.id }
        for (edit in edits) {
            if (!edit.added || !edit.content.isValid || !seen.add(edit.id)) continue
            val meta = metaById[edit.catalogId] ?: continue
            result += question(edit.id, edit.content, edit.book, meta, edit.category, edited = false, added = true)
        }
        return result
    }

    private fun question(
        key: String,
        content: QuestionContent,
        book: String,
        meta: CatalogMeta,
        category: String,
        edited: Boolean,
        added: Boolean,
    ) = Question(
        key = key,
        text = content.question,
        passage = content.passage,
        choices = content.choices,
        correct = content.correct.toSet(),
        book = book,
        type = meta.type,
        introText = meta.introText,
        catalogId = meta.id,
        category = category,
        edited = edited,
        added = added,
    )

    private fun dataFile(id: String) = File(dir, "${CatalogImport.slugify(id)}.data.json")

    private fun writeIndex(index: List<CatalogMeta>) {
        dir.mkdirs()
        indexFile.writeText(json.encodeToString(CatalogIndex.serializer(), CatalogIndex(index)))
    }
}
