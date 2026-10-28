package com.herberthorst.bibelquiz.stories

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Hält die Rätsel-Geschichten als Dateien im App-Speicher:
 *   stories/stories.json  -> alle Geschichten (inklusive Änderungen aus dem Editor)
 *   stories/images/       -> Bilder aus der Excel-Datei oder dem Editor
 * Beim ersten Start wird die mitgelieferte Excel-Datei eingelesen. Beim Speichern
 * als Excel wird die Datei aus dem aktuellen Stand neu geschrieben.
 */
class StoryRepository(baseDir: File, private val bundledXlsx: () -> ByteArray) {

    private val dir = File(baseDir, "stories")
    private val imageDir = File(dir, "images")
    private val dataFile = File(dir, "stories.json")
    /** Bis 11.3: die zuletzt geladene Excel-Datei (nur noch zum Erkennen alter Stände). */
    private val sourceFile = File(dir, "source.xlsx")
    /** Verlauf der Änderungen aus dem Editor (neueste zuletzt). */
    private val historyFile = File(dir, "history.json")
    private val historySerializer = ListSerializer(StoryChange.serializer())
    /** Prüfsumme der mitgelieferten Datei, solange weder eigene Datei noch eigene Änderungen da sind. */
    private val bundledMarker = File(dir, "bundled.txt")
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Story.serializer())

    fun load(): List<Story> {
        // Neue App-Version mit geänderten Standard-Geschichten: übernehmen, sofern nichts Eigenes da ist.
        val outdated = if (bundledMarker.exists()) {
            bundledMarker.readText() != bundledHash()
        } else {
            sourceFile.exists() && sourceFile.readBytes().contentHashCode() == BUNDLED_11_1
        }
        if (!dataFile.exists() || outdated) restoreBundled()
        return runCatching { json.decodeFromString(serializer, dataFile.readText()) }.getOrDefault(emptyList())
    }

    fun imageFile(name: String?): File? = name?.let { File(imageDir, it) }?.takeIf { it.exists() }

    /** Liest eine Excel-Datei ein und ersetzt die Geschichten, sofern mindestens eine gültig ist. */
    fun importXlsx(bytes: ByteArray): StoryImportResult = import(bytes, bundled = false)

    fun restoreBundled(): StoryImportResult = import(bundledXlsx(), bundled = true)

    private fun bundledHash(): String = bundledXlsx().contentHashCode().toString()

    private fun import(bytes: ByteArray, bundled: Boolean): StoryImportResult {
        val result = StoryImport.parse(bytes)
        if (result.stories.isEmpty()) return result
        dir.mkdirs()
        imageDir.deleteRecursively()
        imageDir.mkdirs()
        for ((name, image) in result.images) File(imageDir, name).writeBytes(image.bytes)
        dataFile.writeText(json.encodeToString(serializer, result.stories))
        sourceFile.delete()
        historyFile.delete()
        if (bundled) bundledMarker.writeText(bytes.contentHashCode().toString()) else bundledMarker.delete()
        return result
    }

    /** Speichert den Stand aus dem Editor; nicht mehr benutzte Bilder werden entfernt. */
    fun saveStories(
        stories: List<Story>,
        newImages: Map<String, StoryWorkbook.Image>,
        history: List<StoryChange> = history(),
    ) {
        dir.mkdirs()
        imageDir.mkdirs()
        for ((name, image) in newImages) File(imageDir, name).writeBytes(image.bytes)
        dataFile.writeText(json.encodeToString(serializer, stories))
        val kept = history.takeLast(MAX_HISTORY)
        historyFile.writeText(json.encodeToString(historySerializer, kept))
        // Bilder bleiben, solange eine Geschichte oder ein Verlaufseintrag sie braucht (für Rückgängig).
        val used = (stories + kept.flatMap { listOfNotNull(it.before, it.after) })
            .flatMap { listOfNotNull(it.imageBefore, it.imageAfter) }.toSet()
        imageDir.listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
        // Eigene Änderungen: ein App-Update überschreibt sie nicht mehr.
        bundledMarker.delete()
        sourceFile.delete()
    }

    fun history(): List<StoryChange> =
        if (historyFile.exists()) runCatching { json.decodeFromString(historySerializer, historyFile.readText()) }.getOrDefault(emptyList())
        else emptyList()

    /** Der aktuelle Stand als Excel-Datei (mit Bildern), wieder einlesbar über [importXlsx]. */
    fun exportXlsx(): ByteArray = StoryWorkbookWriter.write(load()) { name -> imageFile(name)?.let { file ->
        StoryWorkbook.Image(file.readBytes(), file.extension.lowercase())
    } }

    private companion object {
        /** Prüfsumme der Standard-Datei aus Version 11.1 (damals ohne Markierung gespeichert). */
        const val BUNDLED_11_1 = -1452123105
        const val MAX_HISTORY = 100
    }
}

/** Eine Änderung aus dem Editor: vorher null = neu angelegt, nachher null = gelöscht. */
@Serializable
data class StoryChange(val at: Long, val before: Story?, val after: Story?) {
    val id: String get() = (after ?: before)?.id.orEmpty()
}
