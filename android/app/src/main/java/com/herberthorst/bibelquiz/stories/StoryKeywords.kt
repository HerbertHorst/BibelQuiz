package com.herberthorst.bibelquiz.stories

import kotlinx.serialization.Serializable

/**
 * Ein Stichwort, das man beim Beschreiben einer Geschichte treffen kann.
 * [word] wird angezeigt, [alternatives] zählen genauso (Umschreibungen, andere Schreibweisen).
 * Ein Kernwort ([core]) zählt doppelt.
 */
@Serializable
data class Keyword(
    val word: String,
    val alternatives: List<String> = emptyList(),
    val core: Boolean = false,
) {
    val variants: List<String> get() = listOf(word) + alternatives
}

/**
 * Textform der Stichwörter für Excel und Editor: ein Stichwort pro Zeile (oder mit Semikolon
 * getrennt), Umschreibungen in Klammern mit Komma getrennt, ein Stern markiert ein Kernwort.
 *   Turm* (Turmbau, Hochhaus)
 *   Sprache (Sprachen, Sprachverwirrung)
 */
object KeywordFormat {

    fun parse(text: String): List<Keyword> = splitTop(text).mapNotNull { part ->
        val open = part.indexOf('(')
        val head = (if (open >= 0) part.substring(0, open) else part).trim()
        val inner = if (open >= 0) part.substring(open + 1).substringBeforeLast(')') else ""
        // Stern am Wort oder hinter der Klammer: "Babel*", "*Babel", "Babel (Babylon)*".
        val core = '*' in head || part.trimEnd().endsWith("*")
        val word = head.trim('*', ' ')
        if (word.isEmpty()) return@mapNotNull null
        val alternatives = inner.split(',', '/', '|').map { it.trim().trim('*', ' ') }.filter { it.isNotEmpty() }
        Keyword(word, alternatives.distinct(), core)
    }

    fun format(keywords: List<Keyword>, separator: String = "\n"): String = keywords.joinToString(separator) { k ->
        buildString {
            append(k.word)
            if (k.core) append('*')
            if (k.alternatives.isNotEmpty()) append(" (").append(k.alternatives.joinToString(", ")).append(')')
        }
    }

    /** Trennt an Zeilenumbruch und Semikolon, aber nicht innerhalb von Klammern. */
    private fun splitTop(text: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        for (c in text) {
            when {
                c == '(' -> { depth++; current.append(c) }
                c == ')' -> { depth = maxOf(0, depth - 1); current.append(c) }
                (c == ';' || c == '\n') && depth == 0 -> { parts += current.toString(); current.clear() }
                c == '\n' -> current.append(',')
                else -> current.append(c)
            }
        }
        parts += current.toString()
        return parts.map { it.trim() }.filter { it.isNotEmpty() }
    }
}

/**
 * Vergleicht eine freie Beschreibung mit den Stichwörtern einer Geschichte, ganz ohne Sprachmodell.
 * Ausführlich mit Beispielen: android/docs/stichwort-regeln.md
 *
 * Ein Wort der Eingabe trifft ein Wort eines Stichworts (Hauptwort oder Umschreibung), wenn
 *  1. es gleich geschrieben ist (Groß/klein egal, ä = ae = a, ö = oe = o, ü = ue = u, ß = ss),
 *  2. der Wortstamm gleich ist (CISTEM: "Könige" = "König", "verwirrt" = "verwirren"),
 *  3. es gleich klingt (ph = f, th = t, dt = t, ck = k, tz = z, qu = kw, x = ks, ie = i, y = i,
 *     c/chr am Anfang = k/kr, doppelte Buchstaben einfach),
 *  4. es ein Tippfehler ist – erster Buchstabe richtig, ganzes Wort:
 *     ab 10 Buchstaben 2 Fehler, ab 7 einer (falsch, fehlt, zu viel, vertauscht);
 *     4 bis 6 Buchstaben nur zwei vertauschte Nachbarn oder eine Nachbartaste auf QWERTZ (nicht Vokal/Vokal),
 *  5. das Stichwort in einem zusammengesetzten Wort steckt (Anfang "Turmbau", Ende "Lehmziegel",
 *     Mitte ab 5 Buchstaben; keine bloßen Vorsilben wie "ver-"),
 *  6. das getippte Wort das Grundwort eines langen Stichworts ist ("Leiter" -> "Himmelsleiter"),
 *  7. zwei getippte Wörter zusammen genau passen ("Turm bau" -> "Turmbau", ohne Tippfehler).
 * Mehrwortige Umschreibungen brauchen alle ihre Wörter. Füllwörter treffen nie.
 * Punkte: Kernwort 2, sonst 1, Allerweltswort 0; ab [RECOGNIZED_POINTS] ist die Geschichte erkannt.
 */
object StoryMatcher {

    /** Ab so vielen Punkten gilt die Geschichte als erkannt (Kernwort = 2 Punkte). */
    const val RECOGNIZED_POINTS = 3
    private const val TYPO_ONE = 7
    private const val TYPO_TWO = 10

    /**
     * Ein Wort der Eingabe bzw. eines Stichworts: normalisiert, als Stamm und als Stamm ohne
     * abgetrenntes "ge-" (für Wortteile, sonst steckte "Gericht" in "Nachricht").
     * [joined] = zwei getippte Wörter zusammengezogen; die zählen nur, wenn sie genau passen.
     */
    private class Token(val plain: String, val stem: String, val root: String, val joined: Boolean = false)

    /** Indizes der Stichwörter, die in [input] vorkommen. */
    fun matches(keywords: List<Keyword>, input: String): Set<Int> {
        val words = tokens(input)
        if (words.isEmpty()) return emptySet()
        // Getrennt geschriebene Wörter auch zusammen prüfen ("Turm bau" -> "turmbau").
        val candidates = withJoined(words)
        return keywords.indices.filter { i ->
            keywords[i].variants.withIndex().any { (n, variant) ->
                // Allerweltswörter als Umschreibung ("Balak (König)") machen kein Stichwort grün.
                if (n > 0 && isGeneric(variant)) return@any false
                val parts = tokens(variant)
                parts.isNotEmpty() && parts.all { part -> candidates.any { wordMatches(it, part) } }
            }
        }.toSet()
    }

    /** Zum Prüfen der Listen: Stichwort-Index -> "Umschreibung <- getipptes Wort". */
    fun explain(keywords: List<Keyword>, input: String): Map<Int, String> {
        val candidates = withJoined(tokens(input))
        val result = mutableMapOf<Int, String>()
        for ((i, keyword) in keywords.withIndex()) for ((n, variant) in keyword.variants.withIndex()) {
            if (n > 0 && isGeneric(variant)) continue
            val parts = tokens(variant)
            if (parts.isEmpty()) continue
            val hits = parts.map { part -> candidates.firstOrNull { wordMatches(it, part) } }
            if (hits.all { it != null }) { result[i] = "$variant <- ${hits.joinToString(" ") { it!!.plain }}"; break }
        }
        return result
    }

    /**
     * Kernwort 2 Punkte, sonst 1. Allerweltswörter und häufige Namen (König, Wasser, Petrus …)
     * werden grün, zählen aber nicht, damit ähnliche Geschichten sich nicht gegenseitig erkennen.
     */
    fun points(keyword: Keyword): Int = when {
        keyword.core -> 2
        isGeneric(keyword.word) -> 0
        else -> 1
    }

    fun points(keywords: List<Keyword>, found: Set<Int>): Int = found.sumOf { i -> keywords.getOrNull(i)?.let(::points) ?: 0 }

    /** Punkte, ab denen die Geschichte erkannt ist (bei sehr wenigen Stichwörtern alle). */
    fun needed(keywords: List<Keyword>): Int = minOf(RECOGNIZED_POINTS, keywords.sumOf(::points)).coerceAtLeast(1)

    /** Ein einzelnes Wort, das in vielen Geschichten vorkommt. */
    fun isGeneric(word: String): Boolean {
        val parts = tokens(word)
        return parts.size == 1 && (parts[0].plain in GENERIC || parts[0].stem in GENERIC_STEMS)
    }

    fun recognized(keywords: List<Keyword>, found: Set<Int>): Boolean =
        keywords.isNotEmpty() && points(keywords, found) >= needed(keywords)

    /**
     * Stichwörter einer Geschichte ohne eigene Liste: Hauptwörter aus Auflösung (Kernwörter)
     * und Zusammenfassung, ohne Füllwörter, höchstens [limit].
     */
    fun autoKeywords(title: String, summary: String, limit: Int = 8): List<Keyword> {
        val result = mutableListOf<Keyword>()
        val stems = mutableSetOf<String>()
        fun add(text: String, core: Boolean) {
            for (raw in Regex("[\\p{L}]+").findAll(text).map { it.value }) {
                if (result.size >= limit) return
                if (!raw.first().isUpperCase() || raw.length < 4) continue
                val t = token(raw)
                if (t.plain in STOPWORDS || t.plain in COMMON || !stems.add(t.stem)) continue
                result += Keyword(raw, core = core)
            }
        }
        add(title, core = true)
        add(summary, core = false)
        return result
    }

    // --- Wortvergleich -----------------------------------------------------------

    private fun withJoined(words: List<Token>): List<Token> =
        words + words.zipWithNext { a, b -> token(a.plain + b.plain).let { Token(it.plain, it.stem, it.root, joined = true) } }

    private fun wordMatches(input: Token, key: Token): Boolean {
        if (input.stem == key.stem || input.plain == key.plain) return true
        val a = sound(input.plain)
        val b = sound(key.plain)
        if (a == b) return true
        if (input.joined) return false
        // Tippfehler (Regel 4 oben): ab 7 Buchstaben einer, ab 10 zwei; der erste Buchstabe muss stimmen.
        // Kürzere Wörter ab 4 Buchstaben nur mit vertauschten Nachbarbuchstaben ("Danile") oder einer
        // danebengetippten Taste ("Turn"), sonst wären "Namen" und "Naaman" dasselbe.
        // Nur am ganzen Wort, nicht am Stamm (sonst wäre "sagte" ein Tippfehler von "Wagen").
        val len = key.plain.length
        val allowed = when {
            len >= TYPO_TWO -> 2
            len >= TYPO_ONE -> 1
            else -> 0
        }
        if (a.firstOrNull() != b.firstOrNull()) return compoundMatches(input, key)
        if (allowed > 0 && distance(a, b, allowed) <= allowed) return true
        if (b.length >= 4) {
            val x = collapse(input.plain)
            val y = collapse(key.plain)
            if (swapped(x, y) || slipped(x, y)) return true
        }
        return compoundMatches(input, key)
    }

    private fun compoundMatches(input: Token, key: Token): Boolean {
        // Zusammengesetzte Wörter: "Sprachverwirrung" enthält "sprach" und "verwirr".
        if (key.root.length >= 4 && (compoundContains(input, key.root) || compoundContains(input, key.plain))) return true
        // Grundwort eines zusammengesetzten Stichworts: "Leiter" trifft "Himmelsleiter".
        if (input.plain.length >= 5 && key.plain.length >= input.plain.length + 4 && key.plain.endsWith(input.plain)) return true
        return false
    }

    /** Gleich lang und nur zwei benachbarte Buchstaben vertauscht. */
    private fun swapped(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        val diff = a.indices.filter { a[it] != b[it] }
        return diff.size == 2 && diff[1] == diff[0] + 1 && a[diff[0]] == b[diff[1]] && a[diff[1]] == b[diff[0]]
    }

    /**
     * Gleich lang und nur ein Buchstabe anders, der auf der Tastatur (QWERTZ) direkt daneben liegt.
     * Zwei Vokale zählen nicht ("Josua" ist nicht "Josia").
     */
    private fun slipped(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        val diff = a.indices.filter { a[it] != b[it] }
        if (diff.size != 1) return false
        val (x, y) = a[diff[0]] to b[diff[0]]
        return !(x in VOWELS && y in VOWELS) && neighbours(x, y)
    }

    private const val VOWELS = "aeiou"

    private val KEYBOARD = listOf("qwertzuiop", "asdfghjkl", "yxcvbnm")

    /** Nachbartasten: links/rechts in derselben Reihe und schräg darüber/darunter (versetzte Reihen). */
    private fun neighbours(x: Char, y: Char): Boolean {
        val (rx, cx) = KEYBOARD.withIndex().firstNotNullOfOrNull { (r, row) -> row.indexOf(x).takeIf { it >= 0 }?.let { r to it } } ?: return false
        val (ry, cy) = KEYBOARD.withIndex().firstNotNullOfOrNull { (r, row) -> row.indexOf(y).takeIf { it >= 0 }?.let { r to it } } ?: return false
        return when (ry - rx) {
            0 -> kotlin.math.abs(cx - cy) == 1
            1 -> cy == cx || cy == cx - 1 // Taste darunter liegt halb nach rechts versetzt
            -1 -> cx == cy || cx == cy - 1
            else -> false
        }
    }

    private fun collapse(word: String): String = word.replace(Regex("(.)\\1+"), "$1")

    /** Schreibweise wie gesprochen: ph/f, th/t, ck/k, ie/i, doppelte Buchstaben. */
    private fun sound(word: String): String = collapse(
        word.replace("ph", "f").replace("th", "t").replace("dt", "t").replace("ck", "k").replace("tz", "z")
            .replace("qu", "kw").replace("x", "ks").replace("ie", "i").replace("y", "i")
            .replace(Regex("^c(?!h)"), "k").replace(Regex("^chr"), "kr"),
    )

    /**
     * [part] als Anfang, Ende oder (ab 5 Buchstaben) Mitte eines längeren Worts. Am Anfang muss genug
     * übrig bleiben ("Turmbau", aber nicht "Jonatan" für "Jona"), am Ende darf davor keine bloße
     * Vorsilbe stehen ("Lehmziegel", aber nicht "vergrub" für "Grube" oder "Zeichen" für "Eiche").
     */
    private fun compoundContains(input: Token, part: String): Boolean {
        val word = input.plain
        if (word.length < part.length + 2) return false
        if (word.startsWith(part)) {
            val rest = word.substring(part.length)
            // Weibliche Form zählt mit ("Königin", "Prophetin").
            return rest == "in" || rest == "innen" || rest.length >= if (part.length >= 5) 3 else 4
        }
        for (whole in listOf(word, input.root)) {
            if (whole.endsWith(part)) {
                val head = whole.dropLast(part.length)
                return head.length >= 3 && head !in PREFIXES
            }
        }
        if (part.length >= 5 && word.indexOf(part) >= 3) return true
        return false
    }

    /** Damerau-Levenshtein-Abstand, bricht ab, sobald er größer als [max] ist. */
    private fun distance(a: String, b: String, max: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > max) return max + 1
        val rows = a.length + 1
        val cols = b.length + 1
        val d = Array(rows) { IntArray(cols) }
        for (i in 0 until rows) d[i][0] = i
        for (j in 0 until cols) d[0][j] = j
        for (i in 1 until rows) {
            var best = Int.MAX_VALUE
            for (j in 1 until cols) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, d[i - 2][j - 2] + 1)
                d[i][j] = v
                best = minOf(best, v)
            }
            if (best > max) return max + 1
        }
        return d[a.length][b.length]
    }

    // --- Wörter -----------------------------------------------------------------

    private fun tokens(text: String): List<Token> =
        Regex("[\\p{L}\\d]+").findAll(text).map { token(it.value) }.filter { it.plain.isNotEmpty() && it.plain !in STOPWORDS }.toList()

    private fun token(word: String): Token {
        val plain = normalize(word)
        return Token(plain, GermanStemmer.stem(plain), GermanStemmer.stem(plain, stripGe = false))
    }

    /** Vorsilben, die mit einem Wort kein zusammengesetztes Wort bilden ("verschlang" ist keine Schlange). */
    private val PREFIXES = setOf(
        "ver", "zer", "ent", "emp", "miss", "auf", "aus", "ein", "mit", "nach", "vor", "weg", "hin", "her", "uber",
        "unter", "durch", "wider", "wieder", "zuruck", "voll", "abge", "ange", "aufge", "ausge", "einge", "vorge",
    )

    /** Kleinbuchstaben, Umlaute als Grundvokal (auch "oe", "ae", "ue" getippt), ß als ss. */
    fun normalize(word: String): String = word.lowercase()
        .replace("ä", "a").replace("ö", "o").replace("ü", "u").replace("ß", "ss")
        .replace("ae", "a").replace("oe", "o").replace("ue", "u")
        .replace(Regex("[éèê]"), "e").replace(Regex("[^a-z0-9]"), "")

    /** Füllwörter, die nie ein Stichwort treffen sollen. */
    private val STOPWORDS = setOf(
        "der", "die", "das", "den", "dem", "des", "ein", "eine", "einen", "einem", "einer", "eines",
        "und", "oder", "aber", "doch", "denn", "weil", "dass", "als", "wie", "wenn", "dann", "da", "so",
        "zu", "zum", "zur", "im", "in", "ins", "an", "am", "auf", "aus", "bei", "mit", "nach", "von", "vom",
        "vor", "fur", "uber", "unter", "um", "durch", "gegen", "ohne", "bis", "seit", "hinter", "neben",
        "er", "sie", "es", "ich", "du", "wir", "ihr", "ihm", "ihn", "ihnen", "sich", "sein", "seine",
        "seinen", "seinem", "seiner", "ihre", "ihren", "ihrem", "ihrer", "mein", "dein", "unser",
        "ist", "sind", "war", "waren", "wird", "werden", "wurde", "wurden", "hat", "haben", "hatte",
        "hatten", "kann", "konnte", "will", "wollte", "soll", "sollte", "muss", "musste",
        "nicht", "kein", "keine", "auch", "noch", "schon", "nur", "sehr", "ganz", "alle", "alles",
        "man", "was", "wer", "wo", "allen", "allem", "aller", "jeder", "jede", "jeden", "viele", "vielen", "dort", "hier", "jemand", "etwas", "dieser", "diese", "dieses",
        "geschichte", "bibel", "glaube", "glaub", "vielleicht", "irgendwie", "irgendwas",
    )

    /** Wörter und Namen, die in vielen Bibelgeschichten vorkommen. */
    private val GENERIC = setOf(
        "gott", "gotter", "herr", "herrn", "jesus", "jesu", "christus", "engel", "himmel", "erde", "geist", "teufel",
        "konig", "konigin", "konigs", "pharao", "prophet", "propheten", "priester", "hohepriester", "junger", "apostel",
        "mann", "manner", "frau", "frauen", "kind", "kinder", "sohn", "sohne", "tochter", "vater", "mutter", "eltern",
        "bruder", "schwester", "familie", "diener", "knecht", "magd", "volk", "leute", "menschen", "israel", "israeliten",
        "jerusalem", "tempel", "stadt", "haus", "land", "berg", "feld", "weg", "wasser", "see", "meer", "fluss",
        "feuer", "stein", "steine", "brot", "wein", "essen", "trinken", "nacht", "nachts", "tag", "tage", "morgen", "abend",
        "tot", "tod", "toten", "sterben", "starb", "gestorben", "leben", "lebendig", "beten", "gebet", "zeichen", "wunder",
        "krank", "heilen", "geheilt", "gesund", "fest", "freude", "angst", "furcht", "weinen", "krieg", "kampf", "sieg",
        "feinde", "soldaten", "schwert", "gold", "silber", "geld", "kleider", "tur", "hand", "hande", "augen", "kopf",
        "david", "mose", "moses", "aaron", "abraham", "jakob", "josef", "petrus", "simon", "paulus", "saulus", "saul",
        "samuel", "elia", "elias", "elisa", "elischa", "salomo", "johannes", "maria", "daniel", "josua",
    )
    private val GENERIC_STEMS = GENERIC.map(GermanStemmer::stem).toSet()

    /** Häufige Hauptwörter, die als automatisches Stichwort nichts verraten. */
    private val COMMON = setOf("gott", "gottes", "herr", "herrn", "jesus", "jesu", "volk", "mann", "frau", "leute", "menschen", "israel", "israeliten")
}

/**
 * Stammformreduktion CISTEM (Weissweiler & Fraser 2017) für deutsche Wörter,
 * hier ohne Rücksicht auf Groß-/Kleinschreibung, weil Eingaben am Handy oft klein sind.
 */
object GermanStemmer {

    /** [stripGe]: "ge-" von Partizipien abtrennen ("geheilt" -> "heil"), nicht bei "gesund" oder "Gesetz". */
    fun stem(input: String, stripGe: Boolean = true): String {
        var word = input.lowercase().replace("ü", "u").replace("ö", "o").replace("ä", "a").replace("ß", "ss")
        if (stripGe && word.length >= 6 && word.startsWith("ge") && (word.endsWith("t") || word.endsWith("en"))) word = word.substring(2)
        word = word.replace("sch", "$").replace("ei", "%").replace("ie", "&")
        word = Regex("(.)\\1").replace(word) { "${it.groupValues[1]}*" }
        while (word.length > 3) {
            if (word.length > 5) {
                if (word.endsWith("em") || word.endsWith("er") || word.endsWith("nd")) {
                    word = word.dropLast(2)
                    continue
                }
            }
            if (word.endsWith("t") || word.endsWith("e") || word.endsWith("s") || word.endsWith("n")) {
                word = word.dropLast(1)
                continue
            }
            break
        }
        word = Regex("(.)\\*").replace(word) { it.groupValues[1].repeat(2) }
        return word.replace("&", "ie").replace("%", "ei").replace("$", "sch")
    }
}
