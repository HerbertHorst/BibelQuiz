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
        assertEquals(4, TestamentGame().afterLoss(10))
    }

    @Test
    fun `testament game checks every answer`() {
        val game = TestamentGame()
        val books = listOf("Ruth", "Römer")
        assertTrue(game.allCorrect(mapOf("Ruth" to Testament.OT, "Römer" to Testament.NT), books))
        assertFalse(game.allCorrect(mapOf("Ruth" to Testament.NT, "Römer" to Testament.NT), books))
        assertFalse(game.allCorrect(mapOf("Ruth" to Testament.OT), books))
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
