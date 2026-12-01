package com.herberthorst.bibelquiz.stories

import com.herberthorst.bibelquiz.data.BibleBooks

/** Eine Bibelstelle als Buch plus erlaubte Kapitel, z. B. "Jona" + [1, 2]. */
@kotlinx.serialization.Serializable
data class BookRef(val book: String, val chapters: List<Int>) {
    /** "Jona 1-2", "Markus 2" oder nur "Jona". */
    val label: String
        get() = when {
            chapters.isEmpty() -> book
            chapters.size > 1 && chapters.zipWithNext().all { (a, b) -> b == a + 1 } -> "$book ${chapters.first()}-${chapters.last()}"
            else -> "$book ${chapters.joinToString(", ")}"
        }
}

/**
 * Erkennt Bibelbücher in freier Eingabe: volle Namen (Elberfelder), gängige
 * Abkürzungen ("1Mo", "Apg"), Luther-/Einheitsübersetzungs-Namen ("Genesis",
 * "Kohelet") und eindeutige Anfänge ("Apostel"). Groß-/Kleinschreibung, Punkte,
 * Leerzeichen und Umlaut-Schreibweisen ("Koenige") spielen keine Rolle.
 */
object BookNames {

    private val ALIASES: Map<String, List<String>> = mapOf(
        "1. Mose" to listOf("1mo", "1mos", "genesis", "gen", "gn"),
        "2. Mose" to listOf("2mo", "2mos", "exodus", "ex"),
        "3. Mose" to listOf("3mo", "3mos", "levitikus", "leviticus", "lev"),
        "4. Mose" to listOf("4mo", "4mos", "numeri", "num"),
        "5. Mose" to listOf("5mo", "5mos", "deuteronomium", "dtn"),
        "Josua" to listOf("jos"),
        "Richter" to listOf("ri", "ric", "richt"),
        "Ruth" to listOf("rut", "rt"),
        "1. Samuel" to listOf("1sam", "1sa", "1sm"),
        "2. Samuel" to listOf("2sam", "2sa", "2sm"),
        "1. Könige" to listOf("1kön", "1kö", "1kg", "1kge"),
        "2. Könige" to listOf("2kön", "2kö", "2kg", "2kge"),
        "1. Chronik" to listOf("1chr", "1chron", "1chronika"),
        "2. Chronik" to listOf("2chr", "2chron", "2chronika"),
        "Esra" to listOf("esr"),
        "Nehemia" to listOf("neh"),
        "Esther" to listOf("est", "ester"),
        "Hiob" to listOf("hi", "ijob", "job"),
        "Psalm" to listOf("ps", "psalmen", "psalter"),
        "Sprüche" to listOf("spr", "sprichwörter", "sprüchesalomos"),
        "Prediger" to listOf("pred", "koh", "kohelet", "predigersalomo"),
        "Hoheslied" to listOf("hld", "hohelied", "hoheslied salomos"),
        "Jesaja" to listOf("jes"),
        "Jeremia" to listOf("jer"),
        "Klagelieder" to listOf("klgl", "klag"),
        "Hesekiel" to listOf("hes", "ez", "ezechiel"),
        "Daniel" to listOf("dan", "dn"),
        "Hosea" to listOf("hos"),
        "Joel" to listOf("joe"),
        "Amos" to listOf("am"),
        "Obadja" to listOf("obd", "ob"),
        "Jona" to listOf("jon", "jonas"),
        "Micha" to listOf("mi", "mic"),
        "Nahum" to listOf("nah"),
        "Habakuk" to listOf("hab"),
        "Zephanja" to listOf("zeph", "zef", "zefanja"),
        "Haggai" to listOf("hag", "hagg"),
        "Sacharja" to listOf("sach"),
        "Maleachi" to listOf("mal"),
        "Matthäus" to listOf("mt", "mat", "matth"),
        "Markus" to listOf("mk", "mar", "mark"),
        "Lukas" to listOf("lk", "luk"),
        "Johannes" to listOf("joh"),
        "Apostelgeschichte" to listOf("apg", "apostel", "acta"),
        "Römer" to listOf("röm", "rö"),
        "1. Korinther" to listOf("1kor", "1ko"),
        "2. Korinther" to listOf("2kor", "2ko"),
        "Galater" to listOf("gal"),
        "Epheser" to listOf("eph"),
        "Philipper" to listOf("phil", "php"),
        "Kolosser" to listOf("kol"),
        "1. Thessalonicher" to listOf("1thess", "1th", "1thes"),
        "2. Thessalonicher" to listOf("2thess", "2th", "2thes"),
        "1. Timotheus" to listOf("1tim", "1ti"),
        "2. Timotheus" to listOf("2tim", "2ti"),
        "Titus" to listOf("tit"),
        "Philemon" to listOf("phlm", "philem", "phm"),
        "Hebräer" to listOf("hebr", "heb"),
        "Jakobus" to listOf("jak", "jakbrief"),
        "1. Petrus" to listOf("1petr", "1pt", "1pe"),
        "2. Petrus" to listOf("2petr", "2pt", "2pe"),
        "1. Johannes" to listOf("1joh", "1jo"),
        "2. Johannes" to listOf("2joh", "2jo"),
        "3. Johannes" to listOf("3joh", "3jo"),
        "Judas" to listOf("jud"),
        "Offenbarung" to listOf("offb", "off", "apokalypse", "offenbarungdesjohannes"),
    )

    /** Schlüssel -> Buch; jede Schreibweise in beiden Umlaut-Varianten ("oe" und "o"). */
    private val lookup: Map<String, String> = buildMap {
        for (book in BibleBooks.ORDER + "Psalmen") {
            val canonical = if (book == "Psalmen") "Psalm" else book
            for (key in keys(book)) put(key, canonical)
            for (alias in ALIASES[canonical].orEmpty()) for (key in keys(alias)) putIfAbsent(key, canonical)
        }
    }

    private val fullKeys: List<Pair<String, String>> =
        BibleBooks.ORDER.flatMap { book -> keys(book).map { it to book } }

    /** Kleinbuchstaben, ohne Punkte/Leerzeichen; Umlaute als "oe" bzw. "o". */
    private fun keys(text: String): Set<String> {
        val base = text.lowercase().replace("ß", "ss").replace(Regex("[^a-z0-9äöü]"), "")
        val expanded = base.replace("ä", "ae").replace("ö", "oe").replace("ü", "ue")
        val plain = base.replace("ä", "a").replace("ö", "o").replace("ü", "u")
        return setOf(expanded, plain)
    }

    /** Römische Zahl oder Ziffer am Anfang ("I. Mose", "1 Mose") vereinheitlichen. */
    private fun normalizeNumber(text: String): String {
        val t = text.trim()
        val roman = Regex("^(III|II|I)\\.?\\s+(?=\\p{L})", RegexOption.IGNORE_CASE).find(t)
        if (roman != null) return "${roman.groupValues[1].length}${t.substring(roman.range.last + 1)}"
        return t
    }

    /** Buchname aus freiem Text, sonst null. */
    fun find(text: String): String? {
        val keys = keys(normalizeNumber(text))
        if (keys.all { it.isEmpty() }) return null
        for (key in keys) lookup[key]?.let { return it }
        // Eindeutiger Anfang eines vollen Namens, z. B. "Apostelg" oder "Thessa" (dann mehrdeutig).
        for (key in keys) {
            if (key.count { it.isLetter() } < 3) continue
            val hits = fullKeys.filter { it.first.startsWith(key) }.map { it.second }.distinct()
            if (hits.size == 1) return hits.first()
        }
        return null
    }

    /** Nur ein voller Name oder eine bekannte Abkürzung, kein angefangener Name ("Jakob" ist nicht Jakobus). */
    fun findExact(text: String): String? = keys(normalizeNumber(text)).firstNotNullOfOrNull { lookup[it] }

    /** Bücher, die ohne Nummer gleich heißen, z. B. "Mose" -> 1.–5. Mose (für einen Hinweis). */
    fun ambiguous(text: String): List<String> {
        val keys = keys(normalizeNumber(text)).filter { k -> k.count { it.isLetter() } >= 3 }
        return BibleBooks.ORDER.filter { book ->
            keys(book).any { full -> full.firstOrNull()?.isDigit() == true && keys.any { full.drop(1).startsWith(it) } }
        }
    }

    /** Name ohne Nummer, den mehrere Bücher teilen ("Mose", "Könige", "Petrus"), als ganzes Wort. */
    fun isFamilyName(word: String): Boolean {
        val keys = keys(word)
        return BibleBooks.ORDER.any { book ->
            keys(book).any { full -> full.firstOrNull()?.isDigit() == true && full.drop(1) in keys }
        }
    }

    /**
     * Vorschläge für die Eingabe: das erkannte Buch (auch aus Abkürzungen wie „Apg“) und alle
     * Bücher, deren Name mit dem Getippten beginnt – auch ohne Nummer („Kön“ -> 1. und 2. Könige)
     * und egal ob „ö“, „oe“ oder „o“ getippt wird.
     */
    fun suggestions(text: String, limit: Int = 6): List<String> {
        val bookPart = parseInput(text).bookText
        val keys = keys(normalizeNumber(bookPart)).filter { it.isNotEmpty() }
        if (keys.isEmpty()) return emptyList()
        val prefix = BibleBooks.ORDER.filter { book ->
            keys(book).any { full -> keys.any { full.startsWith(it) || full.trimStart { c -> c.isDigit() }.startsWith(it) } }
        }
        return (listOfNotNull(find(bookPart)) + prefix).distinct().take(limit)
    }

    /** Ersetzt den Buchteil der Eingabe durch [book] und behält ein schon getipptes Kapitel. */
    fun complete(text: String, book: String): String {
        val chapter = parseInput(text).chapter
        return if (chapter != null) "$book $chapter" else "$book "
    }

    /** Eingabe zerlegt in Buchteil und (erstes) Kapitel. */
    data class ParsedInput(val bookText: String, val chapter: Int?)

    private val INPUT = Regex("^\\s*((?:[1-3]|i{1,3})?\\.?\\s*\\p{L}[\\p{L} .]*?)\\s*(\\d+)?\\s*(?:[,:].*)?$", RegexOption.IGNORE_CASE)

    fun parseInput(text: String): ParsedInput {
        val m = INPUT.find(text.trim()) ?: return ParsedInput(text.trim(), null)
        return ParsedInput(m.groupValues[1].trim(), m.groupValues[2].toIntOrNull())
    }

    /**
     * Liest eine Stelle wie "Jona 1-2", "Lukas 5" oder "2. Mose 3, 4" als [BookRef];
     * ohne Kapitel sind die Kapitel leer. Unbekanntes Buch -> null.
     */
    fun parseRef(text: String): BookRef? {
        val m = Regex("^\\s*(.*?\\p{L})\\s*([\\d\\s,;\\-–]*)$").find(text.trim()) ?: return null
        val book = find(m.groupValues[1]) ?: return null
        return BookRef(book, parseChapters(m.groupValues[2]))
    }

    /** "1-2" -> [1, 2]; "3, 5" -> [3, 5]; "17" -> [17]; Excel-Zahlen wie "17.0" gehen auch. */
    fun parseChapters(text: String): List<Int> {
        val result = sortedSetOf<Int>()
        for (part in text.split(',', ';', '/').map { it.trim() }.filter { it.isNotEmpty() }) {
            val range = part.split('-', '–').map { it.trim() }
            val from = range.first().toDoubleOrNull()?.toInt() ?: continue
            val to = range.getOrNull(1)?.toDoubleOrNull()?.toInt() ?: from
            if (from <= 0 || to < from || to - from > 150) continue
            result.addAll(from..to)
        }
        return result.toList()
    }
}
