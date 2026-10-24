package com.herberthorst.bibelquiz.stories

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Hält die Rätsel-Geschichten als Dateien im App-Speicher:
 *   stories/stories.json  -> alle Geschichten
 *   stories/images/       -> Bilder aus der Excel-Datei
 *   stories/source.xlsx   -> die zuletzt geladene Excel-Datei (zum Speichern/Bearbeiten)
 * Beim ersten Start wird die mitgelieferte Excel-Datei eingelesen.
 */
class StoryRepository(baseDir: File, private val bundledXlsx: () -> ByteArray) {

    private val dir = File(baseDir, "stories")
    private val imageDir = File(dir, "images")
    private val dataFile = File(dir, "stories.json")
    private val sourceFile = File(dir, "source.xlsx")
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Story.serializer())

    fun load(): List<Story> {
        if (!dataFile.exists()) restoreBundled()
        return runCatching { json.decodeFromString(serializer, dataFile.readText()) }.getOrDefault(emptyList())
    }

    fun imageFile(name: String?): File? = name?.let { File(imageDir, it) }?.takeIf { it.exists() }

    /** Liest eine Excel-Datei ein und ersetzt die Geschichten, sofern mindestens eine gültig ist. */
    fun importXlsx(bytes: ByteArray): StoryImportResult {
        val result = StoryImport.parse(bytes)
        if (result.stories.isEmpty()) return result
        dir.mkdirs()
        imageDir.deleteRecursively()
        imageDir.mkdirs()
        for ((name, image) in result.images) File(imageDir, name).writeBytes(image.bytes)
        dataFile.writeText(json.encodeToString(serializer, result.stories))
        sourceFile.writeBytes(bytes)
        return result
    }

    fun restoreBundled(): StoryImportResult = importXlsx(bundledXlsx())

    /** Die aktuell verwendete Excel-Datei (mitgeliefert oder zuletzt geladen). */
    fun exportXlsx(): ByteArray = if (sourceFile.exists()) sourceFile.readBytes() else bundledXlsx()
}
