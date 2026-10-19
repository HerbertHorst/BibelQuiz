package com.herberthorst.bibelquiz.data

/** Kanonische Reihenfolge der Bibelbücher (deutsche Elberfelder-Namen). */
object BibleBooks {
    /** AT inkl. Schreibvariante "Psalmen", damit Katalognamen erkannt werden. */
    private val OT_WITH_VARIANTS = listOf(
        "1. Mose", "2. Mose", "3. Mose", "4. Mose", "5. Mose",
        "Josua", "Richter", "Ruth", "1. Samuel", "2. Samuel",
        "1. Könige", "2. Könige", "1. Chronik", "2. Chronik",
        "Esra", "Nehemia", "Esther", "Hiob", "Psalm", "Psalmen",
        "Sprüche", "Prediger", "Hoheslied", "Jesaja", "Jeremia",
        "Klagelieder", "Hesekiel", "Daniel", "Hosea", "Joel", "Amos",
        "Obadja", "Jona", "Micha", "Nahum", "Habakuk", "Zephanja",
        "Haggai", "Sacharja", "Maleachi",
    )

    val NT = listOf(
        "Matthäus", "Markus", "Lukas", "Johannes", "Apostelgeschichte",
        "Römer", "1. Korinther", "2. Korinther", "Galater", "Epheser",
        "Philipper", "Kolosser", "1. Thessalonicher", "2. Thessalonicher",
        "1. Timotheus", "2. Timotheus", "Titus", "Philemon", "Hebräer",
        "Jakobus", "1. Petrus", "2. Petrus", "1. Johannes", "2. Johannes",
        "3. Johannes", "Judas", "Offenbarung",
    )

    /** Die 39 Bücher des AT ohne Schreibvarianten. */
    val OT = OT_WITH_VARIANTS.filter { it != "Psalmen" }

    /** Alle 66 Bücher in Elberfelder/Schlachter-Reihenfolge. */
    val ORDER = OT + NT

    /**
     * Luther: im NT stehen Hebräer und Jakobus nach den Johannesbriefen
     * (vor Judas). Wird im Sortierspiel ebenfalls als richtig akzeptiert.
     */
    val ORDER_LUTHER = OT + listOf(
        "Matthäus", "Markus", "Lukas", "Johannes", "Apostelgeschichte",
        "Römer", "1. Korinther", "2. Korinther", "Galater", "Epheser",
        "Philipper", "Kolosser", "1. Thessalonicher", "2. Thessalonicher",
        "1. Timotheus", "2. Timotheus", "Titus", "Philemon",
        "1. Petrus", "2. Petrus", "1. Johannes", "2. Johannes", "3. Johannes",
        "Hebräer", "Jakobus", "Judas", "Offenbarung",
    )

    private val otIndex = OT_WITH_VARIANTS.withIndex().associate { it.value to it.index }
    private val ntIndex = NT.withIndex().associate { it.value to it.index }
    private val orderIndex = ORDER.withIndex().associate { it.value to it.index }

    enum class Testament(val label: String, val short: String) {
        OT("Altes Testament", "AT"),
        NT("Neues Testament", "NT"),
        OTHER("Sonstige", "–"),
    }

    fun testamentOf(book: String): Testament = when (book) {
        in otIndex -> Testament.OT
        in ntIndex -> Testament.NT
        else -> Testament.OTHER
    }

    /** 1-basierte Position eines Buchs in der Bibel (Elberfelder), sonst null. */
    fun positionOf(book: String): Int? = orderIndex[book]?.plus(1)

    data class BookGroup(val testament: Testament, val books: List<String>)

    /** Teilt Bücher in AT / NT / Sonstige ein, jeweils in Bibel-Reihenfolge. */
    fun group(books: Collection<String>): List<BookGroup> {
        val byTestament = books.distinct().groupBy { testamentOf(it) }
        return Testament.entries.mapNotNull { t ->
            val list = byTestament[t] ?: return@mapNotNull null
            val sorted = when (t) {
                Testament.OT -> list.sortedBy { otIndex.getValue(it) }
                Testament.NT -> list.sortedBy { ntIndex.getValue(it) }
                Testament.OTHER -> list.sorted()
            }
            BookGroup(t, sorted)
        }
    }
}
