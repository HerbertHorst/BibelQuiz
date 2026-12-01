package com.herberthorst.bibelquiz.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogBooksTest {

    @Test
    fun `books follow the testament of the catalog`() {
        val at = CatalogMeta("zitate-at", "Wer hat gesagt – Altes Testament", "Zitate", category = "Zitate_AT")
        val nt = CatalogMeta("zitate-nt", "Wer hat gesagt – Neues Testament", "Zitate", category = "Zitate_NT")
        val all = CatalogMeta("allgemeine-fragen", "Allgemeine Fragen", "Allgemeine Fragen", category = "Allgemeine_Fragen")
        assertEquals(BibleBooks.OT, CatalogBooks.allowed(at, listOf("1. Mose")))
        assertEquals(BibleBooks.NT, CatalogBooks.allowed(nt, listOf("Lukas")))
        val general = CatalogBooks.allowed(all, listOf("Ruth", "Zahlen"))
        assertEquals(BibleBooks.ORDER + "Zahlen", general)
        // Eigene Kategorie mit ausdrücklichem Testament.
        assertEquals(BibleBooks.NT, CatalogBooks.allowed(CatalogMeta("eigene-x", "Gleichnisse", "Gleichnisse", testament = "NT"), emptyList()))
    }

    @Test
    fun `own categories are listed under their own name`() {
        val q = Question("k", "?", "", listOf("a"), setOf(0), "Lukas", "Gleichnisse", "")
        assertTrue(QuizCategories.fromQuestions(listOf(q)).single().label == "Gleichnisse")
    }
}
