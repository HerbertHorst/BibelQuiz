package com.herberthorst.bibelquiz.stories

import com.herberthorst.bibelquiz.data.CatalogImport

/** Spalten der Geschichten-Tabelle; Namen ohne Rücksicht auf Groß-/Kleinschreibung und Leerzeichen. */
enum class StoryColumns(vararg val names: String) {
    TEASER("rätseltitel", "titel", "teaser"),
    STORY("geschichte", "text"),
    BOOK("buch"),
    CHAPTERS("kapitel"),
    ALSO("auchrichtig", "alternativen"),
    PASSAGE("bibelstelle", "stelle"),
    IMAGE_BEFORE("bildvorher", "bild1"),
    IMAGE_AFTER("bildnachher", "bild2"),
    TITLE("auflösung", "lösung"),
    SUMMARY("zusammenfassung"),
    LEVEL("stufe", "schwierigkeit", "level"),
    TIP("tipp");

    companion object {
        private fun key(name: String) = name.lowercase().replace(Regex("[\\s_]"), "")

        /** "Tipp 3" -> TIP; unbekannte Spalten -> null. */
        fun of(header: String): StoryColumns? {
            val k = key(header)
            if (Regex("^tipp\\d*$").matches(k)) return TIP
            return entries.firstOrNull { col -> col != TIP && col.names.any { it == k } }
        }

        /** Nummer einer Tipp-Spalte ("Tipp 3" -> 3, "Tipp" -> 0). */
        fun tipNumber(header: String): Int = key(header).removePrefix("tipp").toIntOrNull() ?: 0
    }
}

/** Ergebnis eines Imports: gelesene Geschichten, ihre Bilder und Hinweise zu übersprungenen Zeilen. */
data class StoryImportResult(
    val stories: List<Story>,
    /** Dateiname -> Bild. */
    val images: Map<String, StoryWorkbook.Image>,
    val problems: List<String>,
)

object StoryImport {

    /** "schwer", "Schwer", "hard", "2" -> schwer; alles andere (auch leer) -> leicht. */
    fun isHard(level: String): Boolean = level.trim().lowercase().let { it.startsWith("schw") || it == "hard" || it == "2" }

    fun parse(bytes: ByteArray): StoryImportResult = fromRows(StoryWorkbook.read(bytes))

    fun fromRows(rows: List<StoryWorkbook.Row>): StoryImportResult {
        val stories = mutableListOf<Story>()
        val images = linkedMapOf<String, StoryWorkbook.Image>()
        val problems = mutableListOf<String>()
        val usedIds = HashSet<String>()

        for (row in rows) {
            val values = row.cells.entries.groupBy({ StoryColumns.of(it.key) }, { it })
            fun value(col: StoryColumns) = values[col]?.firstOrNull()?.value?.trim().orEmpty()
            fun image(col: StoryColumns): StoryWorkbook.Image? =
                row.cells.keys.firstOrNull { StoryColumns.of(it) == col }?.let { row.images[it] }

            val text = value(StoryColumns.STORY)
            if (text.isEmpty() && value(StoryColumns.BOOK).isEmpty()) continue
            val line = "Zeile ${row.index + 1}"
            if (text.isEmpty()) {
                problems += "$line: Die Geschichte fehlt."
                continue
            }
            val bookText = value(StoryColumns.BOOK)
            val book = BookNames.find(bookText)
            if (book == null) {
                problems += if (bookText.isEmpty()) "$line: Das Buch fehlt." else "$line: Buch „$bookText“ nicht erkannt."
                continue
            }
            val chapters = BookNames.parseChapters(value(StoryColumns.CHAPTERS))
            if (chapters.isEmpty()) {
                problems += "$line: Das Kapitel fehlt (z. B. „17“ oder „1-2“)."
                continue
            }
            val answer = BookRef(book, chapters)
            val also = value(StoryColumns.ALSO).split(';', '\n').map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { part ->
                BookNames.parseRef(part)?.takeIf { it.chapters.isNotEmpty() }
                    ?: null.also { problems += "$line: „$part“ bei „Auch richtig“ nicht erkannt." }
            }
            val tips = values[StoryColumns.TIP].orEmpty()
                .sortedBy { StoryColumns.tipNumber(it.key) }
                .map { it.value.trim() }
                .filter { it.isNotEmpty() }
            val teaser = value(StoryColumns.TEASER)
            val title = value(StoryColumns.TITLE).ifEmpty { teaser.ifEmpty { answer.label } }

            var id = CatalogImport.slugify(title.ifEmpty { answer.label })
            if (!usedIds.add(id)) {
                var n = 2
                while (!usedIds.add("$id-$n")) n++
                id = "$id-$n"
            }
            fun saveImage(col: StoryColumns, suffix: String): String? {
                val img = image(col) ?: return null
                val name = "${id}_$suffix.${img.extension}"
                images[name] = img
                return name
            }
            stories += Story(
                id = id,
                teaser = teaser,
                text = text,
                answer = answer,
                alsoCorrect = also,
                passage = value(StoryColumns.PASSAGE).ifEmpty { answer.label },
                tips = tips,
                imageBefore = saveImage(StoryColumns.IMAGE_BEFORE, "vorher"),
                imageAfter = saveImage(StoryColumns.IMAGE_AFTER, "nachher"),
                title = title,
                summary = value(StoryColumns.SUMMARY),
                hard = isHard(value(StoryColumns.LEVEL)),
            )
        }
        return StoryImportResult(stories, images, problems)
    }
}
