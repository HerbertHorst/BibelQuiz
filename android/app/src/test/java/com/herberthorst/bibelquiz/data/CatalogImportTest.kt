package com.herberthorst.bibelquiz.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CatalogImportTest {

    private val q = """{"question":"Es werde Licht!","biblePassageTipp":"1.Mose 1,3","choice1":"Gott","choice2":"Jesus","choice3":"Mose","choice4":"Noah","answer":1}"""

    @Test
    fun `json with categories and books`() {
        val text = """{"Zitate_AT":{"1.Mose":[$q,$q]}}"""
        val result = CatalogImport.parse("x.json", text.toByteArray(), "Mein Katalog", CatalogType.ZITATE)
        assertEquals("mein-katalog", result.meta.id)
        assertEquals(listOf("1. Mose"), result.meta.books)
        assertEquals(2, result.meta.questionCount)
        assertEquals("Wer hat gesagt:", result.meta.introText)
        assertEquals("Zitate_AT", result.meta.category)
    }

    @Test
    fun `json with books only (old app format)`() {
        val text = """{"1. Mose":[$q],"Lukas":[$q]}"""
        val result = CatalogImport.parse("alt.json", text.toByteArray(), "Alt", CatalogType.ALLGEMEIN)
        assertEquals(listOf("1. Mose", "Lukas"), result.meta.books)
        assertEquals("alt", result.meta.category)
    }

    @Test
    fun `flat json list goes into one book named like the title`() {
        val result = CatalogImport.parse("l.json", "[$q]".toByteArray(), "Liste", CatalogType.WO_STEHT)
        assertEquals(listOf("Liste"), result.meta.books)
        assertEquals("Wo steht:", result.meta.introText)
    }

    @Test
    fun `incomplete rows are skipped`() {
        val broken = """{"question":"Ohne Antwort","choice1":"a","choice2":"b","choice3":"c","choice4":"d","answer":7}"""
        val result = CatalogImport.parse("x.json", "[$q,$broken]".toByteArray(), "X", CatalogType.ZITATE)
        assertEquals(1, result.meta.questionCount)
        assertEquals(1, result.skippedIncomplete)
        assertNull(CatalogImport.rowToQuestion(mapOf("question" to "nur Text")))
    }

    @Test
    fun `names are normalized`() {
        assertEquals("2. Samuel", CatalogImport.normalizeBookName("2.Samuel"))
        assertEquals("1. Mose", CatalogImport.normalizeBookName("1. Mose"))
        assertEquals("Matthäus", CatalogImport.normalizeBookName("Matthäus"))
        assertEquals("zitate-uebersicht-gross", CatalogImport.slugify("Zitate Übersicht – groß"))
    }

    @Test
    fun `excel file with one sheet per book`() {
        val bytes = xlsx(
            "1.Mose" to listOf(
                listOf("question", "biblePassageTipp", "choice1", "choice2", "choice3", "choice4", "answer"),
                listOf("Es werde Licht!", "1.Mose 1,3", "Gott", "Jesus", "Mose", "Noah", "1"),
                listOf("Unvollständig", "", "a", "", "c", "d", "2"),
            ),
            "Lukas" to listOf(
                listOf("question", "biblePassageTipp", "choice1", "choice2", "choice3", "choice4", "answer"),
                listOf("Frage", "Lk 1,1", "a", "b", "c", "d", "4"),
            ),
        )
        val result = CatalogImport.parse("k.xlsx", bytes, "Excel", CatalogType.ZITATE)
        assertEquals(listOf("1. Mose", "Lukas"), result.meta.books)
        assertEquals(2, result.meta.questionCount)
        assertEquals(1, result.skippedIncomplete)
        val lukas = result.data.getValue("excel").getValue("Lukas").single()
        assertEquals(4, lukas.answer)
        assertEquals("Lk 1,1", lukas.biblePassageTipp)
    }

    @Test
    fun `excel column names ignore case and spaces`() {
        val bytes = xlsx(
            "Johannes" to listOf(
                listOf("Question", "Choice 1", "CHOICE2", "choice3", "Choice4", "Answer", "BiblePassageTipp", "Notiz"),
                listOf("Im Anfang war …", "das Wort", "Licht", "Gott", "Leben", "1", "Joh 1,1", "egal"),
            ),
        )
        val result = CatalogImport.parse("k.xlsx", bytes, "Excel", CatalogType.ZITATE)
        val q = result.data.getValue("excel").getValue("Johannes").single()
        assertEquals("das Wort", q.choice1)
        assertEquals("Joh 1,1", q.biblePassageTipp)
        assertEquals(1, q.answer)
    }

    /** Baut eine minimale .xlsx mit Shared Strings (Text) und Zahlenzellen. */
    private fun xlsx(vararg sheets: Pair<String, List<List<String>>>): ByteArray {
        val shared = mutableListOf<String>()
        fun cell(ref: String, value: String): String =
            if (value.toIntOrNull() != null) {
                """<c r="$ref"><v>$value</v></c>"""
            } else {
                val idx = shared.indexOf(value).takeIf { it >= 0 } ?: shared.size.also { shared += value }
                """<c r="$ref" t="s"><v>$idx</v></c>"""
            }
        val sheetXml = sheets.map { (_, rows) ->
            val body = rows.mapIndexed { r, row ->
                val cells = row.mapIndexedNotNull { c, v -> if (v.isEmpty()) null else cell("${'A' + c}${r + 1}", v) }
                """<row r="${r + 1}">${cells.joinToString("")}</row>"""
            }.joinToString("")
            """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$body</sheetData></worksheet>"""
        }
        val workbook = """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""" +
            sheets.mapIndexed { i, (name, _) -> """<sheet name="$name" sheetId="${i + 1}" r:id="rId${i + 1}"/>""" }.joinToString("") +
            "</sheets></workbook>"
        val rels = """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            sheets.indices.joinToString("") { """<Relationship Id="rId${it + 1}" Type="worksheet" Target="worksheets/sheet${it + 1}.xml"/>""" } +
            "</Relationships>"
        val sst = """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            shared.joinToString("") { "<si><t>$it</t></si>" } + "</sst>"

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
            put("xl/workbook.xml", workbook)
            put("xl/_rels/workbook.xml.rels", rels)
            put("xl/sharedStrings.xml", sst)
            sheetXml.forEachIndexed { i, xml -> put("xl/worksheets/sheet${i + 1}.xml", xml) }
        }
        return out.toByteArray()
    }
}
