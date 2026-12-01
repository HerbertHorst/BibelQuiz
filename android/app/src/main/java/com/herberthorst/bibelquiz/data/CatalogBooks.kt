package com.herberthorst.bibelquiz.data

/** Welche Bücher in einem Katalog erlaubt sind (für die Buchauswahl im Fragen-Editor). */
object CatalogBooks {

    /** Testament des Katalogs: ausdrücklich gesetzt oder aus Titel/Kategorie erkannt; null = alle Bücher. */
    fun testament(meta: CatalogMeta): BibleBooks.Testament? {
        when (meta.testament.uppercase()) {
            "AT" -> return BibleBooks.Testament.OT
            "NT" -> return BibleBooks.Testament.NT
        }
        val text = "${meta.title} ${meta.category}".lowercase()
        return when {
            "altes testament" in text || text.trimEnd().endsWith("_at") -> BibleBooks.Testament.OT
            "neues testament" in text || text.trimEnd().endsWith("_nt") -> BibleBooks.Testament.NT
            else -> null
        }
    }

    /**
     * Erlaubte Bücher in Bibel-Reihenfolge; Einträge des Katalogs, die keine Bibelbücher
     * sind (z. B. „Zahlen“), kommen ans Ende.
     */
    fun allowed(meta: CatalogMeta?, catalogBooks: Collection<String>): List<String> {
        val bible = when (meta?.let { testament(it) }) {
            BibleBooks.Testament.OT -> BibleBooks.OT
            BibleBooks.Testament.NT -> BibleBooks.NT
            else -> BibleBooks.ORDER
        }
        val other = catalogBooks.filter { BibleBooks.testamentOf(it) == BibleBooks.Testament.OTHER }.distinct().sorted()
        return bible + other
    }
}
