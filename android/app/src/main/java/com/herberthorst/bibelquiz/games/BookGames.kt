package com.herberthorst.bibelquiz.games

import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import kotlin.random.Random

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

/**
 * "Bücher sortieren – bis fertig": Die Bücher kommen einzeln und werden in die
 * wachsende, immer richtig sortierte Liste eingeordnet. Elberfelder- und
 * Luther-Reihenfolge gelten beide als richtig.
 */
class InsertSortGame(private val random: Random = Random.Default) {

    private val order = BibleBooks.ORDER.withIndex().associate { it.value to it.index }
    private val luther = BibleBooks.ORDER_LUTHER.withIndex().associate { it.value to it.index }

    fun newDeck(): List<String> = BibleBooks.ORDER.shuffled(random)

    /** Passt [book] an Stelle [index] der Liste [list]? */
    fun fits(list: List<String>, book: String, index: Int): Boolean {
        if (index !in 0..list.size) return false
        val result = list.toMutableList().apply { add(index, book) }
        return sorted(result, order) || sorted(result, luther)
    }

    /** Die (erste) richtige Stelle für [book]. */
    fun correctIndex(list: List<String>, book: String): Int =
        (0..list.size).firstOrNull { fits(list, book, it) } ?: list.count { order.getValue(it) < order.getValue(book) }

    private fun sorted(list: List<String>, by: Map<String, Int>) =
        list.zipWithNext().all { (a, b) -> by.getValue(a) < by.getValue(b) }
}
