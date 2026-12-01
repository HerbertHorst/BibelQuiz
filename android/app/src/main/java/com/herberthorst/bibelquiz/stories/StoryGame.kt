package com.herberthorst.bibelquiz.stories

import com.herberthorst.bibelquiz.data.BibleBooks
import kotlinx.serialization.Serializable

/** Eine Rätsel-Geschichte, wie sie aus der Excel-Tabelle gelesen wird. */
@Serializable
data class Story(
    val id: String,
    /** Titel vor dem Raten, darf auf eine falsche Fährte führen. */
    val teaser: String,
    /** Der vorgelesene Text. */
    val text: String,
    /** Gesuchte Stelle (Buch + erlaubte Kapitel). */
    val answer: BookRef,
    /** Weitere Stellen, die auch als richtig gelten (Parallelberichte). */
    val alsoCorrect: List<BookRef> = emptyList(),
    /** Stelle zum Nachlesen auf bibleserver.com. */
    val passage: String,
    /** Eigene Tipps aus der Tabelle, in Aufdeck-Reihenfolge. */
    val tips: List<String> = emptyList(),
    /** Dateinamen der Bilder im Geschichten-Ordner, falls vorhanden. */
    val imageBefore: String? = null,
    val imageAfter: String? = null,
    /** Titel nach dem Auflösen. */
    val title: String,
    val summary: String,
    /** Stufe aus der Tabelle (leer = leicht). */
    val level: StoryLevel = StoryLevel.LEICHT,
    /** Stichwörter zum Erraten per Beschreibung; leer = automatisch aus Auflösung und Zusammenfassung. */
    val keywords: List<Keyword> = emptyList(),
) {
    val refs: List<BookRef> get() = listOf(answer) + alsoCorrect
}

@Serializable
enum class StoryLevel(val label: String) {
    LEICHT("Leicht"), MITTEL("Mittel"), SCHWER("Schwer");

    companion object {
        /** "schwer"/"hard" -> SCHWER, "mittel"/"medium" -> MITTEL, alles andere (auch leer) -> LEICHT. */
        fun parse(text: String): StoryLevel = text.trim().lowercase().let {
            when {
                it.startsWith("schw") || it == "hard" -> SCHWER
                it.startsWith("mitt") || it == "medium" -> MITTEL
                else -> LEICHT
            }
        }
    }
}

enum class GuessPart { CORRECT, WRONG, MISSING }

/** Bewertung einer Eingabe wie "Jona 2". */
data class Guess(
    val input: String,
    /** Erkanntes Buch oder null, wenn der Name unbekannt ist. */
    val book: String?,
    val chapter: Int?,
    val bookPart: GuessPart,
    val chapterPart: GuessPart,
    /**
     * Buch richtig, Kapitel falsch: Abstand zum nächsten richtigen Kapitel (positiv = die Geschichte
     * steht später, negativ = früher), sonst null.
     */
    val chapterOffset: Int? = null,
) {
    val solved: Boolean get() = bookPart == GuessPart.CORRECT && chapterPart == GuessPart.CORRECT
    /** Kapitel knapp daneben (höchstens [StoryGame.CHAPTER_TOLERANCE]): wird gelb aufgelöst. */
    val near: Boolean get() = chapterOffset != null && kotlin.math.abs(chapterOffset) <= StoryGame.CHAPTER_TOLERANCE
    val label: String get() = listOfNotNull(book ?: input.trim(), chapter?.toString()).joinToString(" ")
}

object StoryGame {

    /** So viele Kapitel daneben gilt noch als „fast richtig“. */
    const val CHAPTER_TOLERANCE = 5

    /** Prüft eine Eingabe gegen alle richtigen Stellen der Geschichte. */
    fun check(story: Story, input: String): Guess {
        val parsed = BookNames.parseInput(input)
        val book = BookNames.find(parsed.bookText)
        val chapter = parsed.chapter
        val matching = story.refs.filter { it.book == book }
        val bookPart = if (matching.isEmpty()) GuessPart.WRONG else GuessPart.CORRECT
        val chapterPart = when {
            chapter == null -> GuessPart.MISSING
            matching.any { chapter in it.chapters } -> GuessPart.CORRECT
            else -> GuessPart.WRONG
        }
        val offset = if (chapter != null && chapterPart == GuessPart.WRONG) {
            matching.flatMap { it.chapters }.minByOrNull { kotlin.math.abs(it - chapter) }?.minus(chapter)
        } else null
        return Guess(input, book, chapter, bookPart, chapterPart, offset)
    }

    /** Stichwörter der Geschichte (eigene oder automatisch gebildete). */
    fun keywords(story: Story): List<Keyword> =
        story.keywords.ifEmpty { StoryMatcher.autoKeywords(story.title, story.summary) }

    /**
     * Ist die Eingabe eine Bibelstelle ("Jona 2", "Apg 3", "Rut")? Sonst gilt sie als Beschreibung.
     * Ohne Kapitel zählt nur ein voller Buchname, damit "Jakob" nicht als Jakobus gilt.
     */
    fun isReference(input: String): Boolean {
        val parsed = BookNames.parseInput(input)
        if (parsed.bookText.trim().split(Regex("\\s+")).size > 3) return false
        if (parsed.chapter == null) return BookNames.findExact(parsed.bookText) != null
        // Mit Kapitel auch "Mose 3", damit der Hinweis „Welches Buch genau?“ kommt.
        return BookNames.find(parsed.bookText) != null || BookNames.ambiguous(parsed.bookText).size > 1
    }

    /**
     * Was die weit danebenliegenden Kapitel schon verraten, z. B. "später als 3", "früher als 20"
     * oder "zwischen 3 und 20"; null ohne solche Versuche.
     */
    fun chapterRange(guesses: List<Guess>): String? {
        val far = guesses.filter { it.chapterOffset != null && !it.near }
        val after = far.filter { it.chapterOffset!! > 0 }.maxOfOrNull { it.chapter!! }
        val before = far.filter { it.chapterOffset!! < 0 }.minOfOrNull { it.chapter!! }
        return when {
            after != null && before != null -> "zwischen $after und $before"
            after != null -> "später als $after"
            before != null -> "früher als $before"
            else -> null
        }
    }

    /**
     * Teil des richtigen Buchnamens, z. B. "Mose" bei 1. Mose, wenn die Eingabe ihn ohne Nummer nennt
     * ("Mose", "Mose 3", "Kön 2" oder "Mose" in einer Beschreibung). Sonst null.
     */
    fun bookFamily(story: Story, input: String): String? {
        val bookText = BookNames.parseInput(input).bookText
        val candidates = buildList {
            if (bookText.trim().split(Regex("\\s+")).size <= 2) add(bookText)
            addAll(input.split(Regex("[^\\p{L}]+")).filter(BookNames::isFamilyName))
        }
        for (text in candidates) {
            val options = BookNames.ambiguous(text)
            if (options.size < 2) continue
            val book = story.refs.firstOrNull { it.book in options }?.book ?: continue
            return book.substringAfter(". ")
        }
        return null
    }

    /**
     * Tippstufen: zuerst AT/NT, dann die eigenen Tipps, zum Schluss das Buch
     * (entfällt, wenn das Buch schon erraten ist).
     */
    fun tips(story: Story, bookFound: Boolean): List<String> = buildList {
        when (BibleBooks.testamentOf(story.answer.book)) {
            BibleBooks.Testament.OT -> add("Die Geschichte steht im Alten Testament.")
            BibleBooks.Testament.NT -> add("Die Geschichte steht im Neuen Testament.")
            BibleBooks.Testament.OTHER -> Unit
        }
        addAll(story.tips)
        if (!bookFound) add("Gesucht ist ein Kapitel im Buch ${story.answer.book}.")
    }
}
