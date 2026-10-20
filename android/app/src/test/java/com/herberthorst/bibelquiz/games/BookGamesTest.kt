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

    @Test
    fun `testament view model keeps correct books and requeues wrong ones`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = TestamentViewModel(store, Random(4))
        assertEquals(66, vm.state.value.deck.size)

        val first = vm.state.value.current!!
        vm.assign(BibleBooks.testamentOf(first))
        assertEquals(65, vm.state.value.deck.size)
        assertTrue(first in vm.state.value.placedOt + vm.state.value.placedNt)
        assertEquals(1, vm.state.value.streak)

        val second = vm.state.value.current!!
        val wrong = if (BibleBooks.testamentOf(second) == Testament.OT) Testament.NT else Testament.OT
        vm.assign(wrong)
        assertEquals(65, vm.state.value.deck.size)
        assertTrue(vm.state.value.deck.indexOf(second) >= TestamentDeck.GAP)
        assertEquals(0, vm.state.value.streak)
        assertEquals(1, vm.state.value.wrong)
        assertEquals(1, store.best(com.herberthorst.bibelquiz.data.Area.TESTAMENT))
    }

    @Test
    fun `all books mode finishes, endless mode refills`() {
        val store = com.herberthorst.bibelquiz.data.AppStore(FakePrefs())
        val vm = TestamentViewModel(store, Random(5))
        repeat(66) { vm.assign(BibleBooks.testamentOf(vm.state.value.current!!)) }
        assertTrue(vm.state.value.finished)
        assertEquals(39, vm.state.value.placedOt.size)
        assertEquals(27, vm.state.value.placedNt.size)
        assertEquals(66, vm.state.value.bestStreak)

        vm.setMode(TestamentMode.ENDLESS)
        repeat(70) { vm.assign(BibleBooks.testamentOf(vm.state.value.current!!)) }
        assertFalse(vm.state.value.finished)
        assertEquals(62, vm.state.value.deck.size)
        assertTrue(store.testamentEndless)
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
