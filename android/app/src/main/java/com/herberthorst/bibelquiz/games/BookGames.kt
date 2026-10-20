package com.herberthorst.bibelquiz.games

import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import kotlin.random.Random

/** Gemeinsame Stufen-Regeln: Start mit 4 Büchern, +2 pro fehlerfreier Runde. */
object BookGameLevels {
    const val START = 4
    const val STEP = 2
    val MAX = BibleBooks.ORDER.size

    fun afterWin(count: Int): Int = (count + STEP).coerceAtMost(MAX)
}

/**
 * "Bücher sortieren": eine zufällige Auswahl in die richtige Reihenfolge bringen.
 * Elberfelder- und Luther-Reihenfolge gelten beide als richtig.
 */
class SortGame(private val random: Random = Random.Default) {

    private val order = BibleBooks.ORDER.withIndex().associate { it.value to it.index }
    private val luther = BibleBooks.ORDER_LUTHER.withIndex().associate { it.value to it.index }

    /** Gemischte Auswahl von [count] Büchern, die nicht schon richtig sortiert ist. */
    fun newRound(count: Int): List<String> {
        val subset = BibleBooks.ORDER.shuffled(random).take(count)
        if (count < 2) return subset
        var shuffled: List<String>
        do {
            shuffled = subset.shuffled(random)
        } while (isCorrect(shuffled))
        return shuffled
    }

    /** Richtige Lösung (Elberfelder), wie sie nach einem Fehler gezeigt wird. */
    fun solution(books: List<String>): List<String> = books.sortedBy { order.getValue(it) }

    fun isCorrect(books: List<String>): Boolean =
        books == solution(books) || books == books.sortedBy { luther.getValue(it) }

    /** Unterscheiden sich Elberfelder- und Luther-Lösung für diese Auswahl? */
    fun lutherDiffers(books: List<String>): Boolean =
        solution(books) != books.sortedBy { luther.getValue(it) }

    /** Nach einem Fehler nur eine Stufe zurück (wie V7.1 der Web-App). */
    fun afterLoss(count: Int): Int = (count - 1).coerceAtLeast(BookGameLevels.START)
}

/** Spielvarianten für "AT oder NT?". */
enum class TestamentMode(val label: String) { ALL("Alle 66 Bücher"), ENDLESS("Endlos") }

/**
 * "AT oder NT?": Offen liegende Bücher werden in die Kiste AT oder NT gezogen.
 * Richtig bleibt in der Kiste, falsch wandert zurück in den verdeckten Stapel –
 * aber nicht direkt nach oben, damit man es nicht sofort noch einmal sieht.
 */
class TestamentDeck(private val random: Random = Random.Default) {

    fun newDeck(): List<String> = BibleBooks.ORDER.shuffled(random)

    fun isCorrect(book: String, answer: Testament): Boolean = BibleBooks.testamentOf(book) == answer

    /** Legt ein falsch zugeordnetes Buch frühestens an Position [GAP] zurück. */
    fun reinsert(deck: List<String>, book: String): List<String> {
        val from = minOf(GAP, deck.size)
        val index = if (from >= deck.size) deck.size else random.nextInt(from, deck.size + 1)
        return deck.toMutableList().apply { add(index, book) }
    }

    companion object {
        const val GAP = 3
    }
}
