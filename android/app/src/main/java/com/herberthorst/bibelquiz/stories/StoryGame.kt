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
) {
    val solved: Boolean get() = bookPart == GuessPart.CORRECT && chapterPart == GuessPart.CORRECT
    val label: String get() = listOfNotNull(book ?: input.trim(), chapter?.toString()).joinToString(" ")
}

object StoryGame {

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
        return Guess(input, book, chapter, bookPart, chapterPart)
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
