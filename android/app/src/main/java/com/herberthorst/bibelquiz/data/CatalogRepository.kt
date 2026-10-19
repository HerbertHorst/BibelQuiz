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

    /** Alle Fragen aller installierten Kataloge, aufbereitet fürs Quiz. */
    fun loadQuestions(): List<Question> {
        val result = mutableListOf<Question>()
        val seen = HashSet<String>()
        for (meta in listInstalled()) {
            val data = getData(meta.id) ?: continue
            for ((category, books) in data) {
                for ((book, questions) in books) {
                    for (raw in questions) {
                        val key = "$category/$book/${raw.question}"
                        if (!seen.add(key)) continue
                        result += Question(
                            key = key,
                            text = raw.question,
                            passage = raw.biblePassageTipp,
                            choices = listOf(raw.choice1, raw.choice2, raw.choice3, raw.choice4),
                            answerIndex = (raw.answer - 1).coerceIn(0, 3),
                            book = book,
                            type = meta.type,
                            introText = meta.introText,
                        )
                    }
                }
            }
        }
        return result
    }

    private fun dataFile(id: String) = File(dir, "${CatalogImport.slugify(id)}.data.json")

    private fun writeIndex(index: List<CatalogMeta>) {
        dir.mkdirs()
        indexFile.writeText(json.encodeToString(CatalogIndex.serializer(), CatalogIndex(index)))
    }
}
