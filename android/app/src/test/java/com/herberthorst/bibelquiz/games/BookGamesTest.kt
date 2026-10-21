package com.herberthorst.bibelquiz.games

import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BookGamesTest {

    @Test
    fun `bible has 39 plus 27 books`() {
        assertEquals(39, BibleBooks.OT.size)
        assertEquals(27, BibleBooks.NT.size)
        assertEquals(66, BibleBooks.ORDER_LUTHER.toSet().size)
    }

    @Test
    fun `new sort round is never already sorted`() {
        val game = SortGame(Random(1))
        repeat(50) {
            val round = game.newRound(4)
            assertEquals(4, round.size)
            assertFalse(game.isCorrect(round))
        }
    }

    @Test
    fun `luther order is accepted as well`() {
        val game = SortGame()
        val elberfelder = listOf("Philemon", "Hebräer", "Jakobus", "1. Petrus")
        val luther = listOf("Philemon", "1. Petrus", "Hebräer", "Jakobus")
        assertTrue(game.isCorrect(elberfelder))
        assertTrue(game.isCorrect(luther))
        assertTrue(game.lutherDiffers(luther))
        assertEquals(elberfelder, game.solution(luther))
        assertFalse(game.isCorrect(listOf("Jakobus", "Philemon", "Hebräer", "1. Petrus")))
    }

    @Test
    fun `levels grow by two and drop by one in sort game`() {
        assertEquals(6, BookGameLevels.afterWin(4))
        assertEquals(66, BookGameLevels.afterWin(65))
        assertEquals(5, SortGame().afterLoss(6))
        assertEquals(4, SortGame().afterLoss(4))
    }

    @Test
    fun `wrong book goes back into the deck but not on top`() {
        val deck = TestamentDeck(Random(3))
        repeat(30) {
            val result = deck.reinsert(listOf("a", "b", "c", "d", "e"), "x")
            assertTrue(result.indexOf("x") >= TestamentDeck.GAP)
            assertEquals(6, result.size)
        }
        assertEquals(listOf("a", "x"), deck.reinsert(listOf("a"), "x"))
    }

    private fun TestamentViewModel.placeRight(slot: Int = 0) =
        assign(slot, BibleBooks.testamentOf(state.value.hand[slot]!!))

    @Test
    fun `testament view model keeps correct books and requeues wrong ones`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = TestamentViewModel(store, Random(4))
        assertEquals(TestamentViewModel.HAND_SIZE, vm.state.value.hand.size)
        assertEquals(66, vm.state.value.remaining)

        // Richtig: bleibt in der Kiste, der Platz wird aus dem Stapel aufgefüllt.
        val first = vm.state.value.hand[1]!!
        val nextFromDeck = vm.state.value.deck.first()
        vm.placeRight(1)
        assertEquals(65, vm.state.value.remaining)
        assertTrue(first in vm.state.value.placedOt + vm.state.value.placedNt)
        assertEquals(nextFromDeck, vm.state.value.hand[1])
        assertEquals(1, vm.state.value.streak)

        // Falsch: zurück in den verdeckten Stapel, nicht sofort wieder sichtbar.
        val second = vm.state.value.hand[0]!!
        val wrong = if (BibleBooks.testamentOf(second) == Testament.OT) Testament.NT else Testament.OT
        vm.assign(0, wrong)
        assertEquals(65, vm.state.value.remaining)
        assertFalse(second in vm.state.value.hand)
        assertTrue(vm.state.value.deck.indexOf(second) >= TestamentDeck.GAP - 1)
        assertEquals(0, vm.state.value.streak)
        assertEquals(1, vm.state.value.wrong)
        assertEquals(1, store.best(com.herberthorst.bibelquiz.data.Area.TESTAMENT))
    }

    @Test
    fun `all books mode finishes, endless mode refills`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = TestamentViewModel(store, Random(5))
        repeat(66) {
            val slot = vm.state.value.hand.indexOfFirst { it != null }
            vm.placeRight(slot)
        }
        assertTrue(vm.state.value.finished)
        assertEquals(39, vm.state.value.placedOt.size)
        assertEquals(27, vm.state.value.placedNt.size)
        // Die Kisten stehen in Bibel-Reihenfolge, nicht in Einwurf-Reihenfolge.
        for (placed in listOf(vm.state.value.placedOt, vm.state.value.placedNt)) {
            assertEquals(placed.sortedBy { BibleBooks.positionOf(it) }, placed)
        }
        assertEquals(66, vm.state.value.bestStreak)

        vm.setMode(TestamentMode.ENDLESS)
        repeat(70) { vm.placeRight(it % TestamentViewModel.HAND_SIZE) }
        assertFalse(vm.state.value.finished)
        assertEquals(3, vm.state.value.hand.filterNotNull().size)
        val open = vm.state.value.hand + vm.state.value.deck
        assertEquals(open.size, open.toSet().size) // keine doppelten Bücher
        assertTrue(store.testamentEndless)
    }

    @Test
    fun `insert sort accepts only fitting positions, also luther order`() {
        val game = InsertSortGame(Random(1))
        val list = listOf("1. Mose", "Psalm", "Matthäus")
        assertTrue(game.fits(list, "Jesaja", 2))
        assertFalse(game.fits(list, "Jesaja", 1))
        assertFalse(game.fits(list, "Jesaja", 3))
        assertEquals(2, game.correctIndex(list, "Jesaja"))
        // Luther stellt Hebräer hinter 3. Johannes; beide Reihenfolgen zählen.
        val nt = listOf("3. Johannes", "Judas")
        assertTrue(game.fits(nt, "Hebräer", 1))
        assertTrue(game.fits(listOf("Philemon", "Jakobus"), "Hebräer", 1))
    }

    @Test
    fun `insert sort view model marks wrong books and reveals the right place`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = InsertSortViewModel(store, Random(7))
        val game = InsertSortGame()
        assertEquals(1, vm.state.value.list.size)
        assertEquals(66, vm.state.value.total)

        val book = vm.state.value.current!!
        val right = game.correctIndex(vm.state.value.list, book)
        vm.drop(1 - right) // die andere Stelle
        assertEquals(book, vm.state.value.wrongBook)
        assertEquals(null, vm.state.value.current)
        assertEquals(1, vm.state.value.mistakes)

        // Rotes Buch woanders hinziehen …
        vm.drop(right)
        assertEquals(null, vm.state.value.wrongBook)
        assertEquals(2, vm.state.value.placedCount)

        // … oder per Antippen an die richtige Stelle fliegen lassen.
        val next = vm.state.value.current!!
        val wrong = (0..2).first { !game.fits(vm.state.value.list, next, it) }
        vm.drop(wrong)
        vm.reveal()
        assertTrue(vm.state.value.revealed)
        assertEquals(3, vm.state.value.placedCount)
        assertEquals(vm.state.value.list.sortedBy { BibleBooks.positionOf(it) }, vm.state.value.list)
    }

    @Test
    fun `insert sort finishes after all books and keeps the best result`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = InsertSortViewModel(store, Random(8))
        val game = InsertSortGame()
        while (!vm.state.value.finished) {
            val s = vm.state.value
            vm.drop(game.correctIndex(s.placed, s.current!!))
        }
        assertEquals(66, vm.state.value.list.size)
        assertEquals(0, store.insertSortBest)
        val list = vm.state.value.list
        assertTrue(list == BibleBooks.ORDER || list == BibleBooks.ORDER_LUTHER)
    }

    @Test
    fun `books are grouped by testament in bible order`() {
        val groups = BibleBooks.group(listOf("Lukas", "Zahlen", "Josua", "1. Mose", "Matthäus"))
        assertEquals(listOf(Testament.OT, Testament.NT, Testament.OTHER), groups.map { it.testament })
        assertEquals(listOf("1. Mose", "Josua"), groups[0].books)
        assertEquals(listOf("Matthäus", "Lukas"), groups[1].books)
        assertNotEquals(0, groups[2].books.size)
    }

    @Test
    fun `sort view model moves books and records the best level`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = SortViewModel(store, Random(2))
        val solution = SortGame().solution(vm.state.value.books)
        // Bücher per move() in die richtige Reihenfolge bringen.
        solution.forEachIndexed { target, book ->
            val from = vm.state.value.books.indexOf(book)
            vm.move(from, target)
        }
        vm.check()
        assertEquals(RoundResult.WON, vm.state.value.result)
        assertEquals(4, vm.state.value.best)
        assertEquals(6, vm.state.value.count)
        assertEquals(4, store.best(com.herberthorst.bibelquiz.data.Area.SORT))
    }
}
