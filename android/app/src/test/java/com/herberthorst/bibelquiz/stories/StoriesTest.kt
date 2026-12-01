package com.herberthorst.bibelquiz.stories

import com.herberthorst.bibelquiz.data.BibleBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class StoriesTest {

    private val bundled = File("src/main/assets/stories/raetsel-geschichten.xlsx").readBytes()

    @Test
    fun `book names, abbreviations and spellings are recognized`() {
        val cases = mapOf(
            "1. Mose" to "1. Mose", "1.mose" to "1. Mose", "1 Mo" to "1. Mose", "Genesis" to "1. Mose", "I. Mose" to "1. Mose",
            "apg" to "Apostelgeschichte", "Apostel" to "Apostelgeschichte", "Apostelgesch" to "Apostelgeschichte",
            "2. Koenige" to "2. Könige", "2 Konige" to "2. Könige", "2kön" to "2. Könige",
            "matthaeus" to "Matthäus", "Mt" to "Matthäus", "psalmen" to "Psalm", "Ps" to "Psalm",
            "jona" to "Jona", "Jonas" to "Jona", "Offb" to "Offenbarung", "1 Joh" to "1. Johannes", "Joh" to "Johannes",
            "Hesekiel" to "Hesekiel", "Ezechiel" to "Hesekiel", "Kohelet" to "Prediger", "Ruth" to "Ruth", "Rut" to "Ruth",
        )
        for ((input, book) in cases) assertEquals(input, book, BookNames.find(input))
        assertNull(BookNames.find("Mose"))
        assertNull(BookNames.find("Xyz"))
        assertEquals(listOf("1. Mose", "2. Mose", "3. Mose", "4. Mose", "5. Mose"), BookNames.ambiguous("Mose"))
        // Jeder volle Name findet sich selbst.
        for (book in BibleBooks.ORDER) assertEquals(book, BookNames.find(book))
    }

    @Test
    fun `input is split into book and chapter`() {
        assertEquals(BookNames.ParsedInput("Jona", 2), BookNames.parseInput("Jona 2"))
        assertEquals(BookNames.ParsedInput("1. Mose", 19), BookNames.parseInput(" 1. Mose 19,26 "))
        assertEquals(BookNames.ParsedInput("apg", 9), BookNames.parseInput("apg9"))
        assertEquals(BookNames.ParsedInput("Daniel", null), BookNames.parseInput("Daniel"))
        assertEquals(listOf(1, 2), BookNames.parseChapters("1-2"))
        assertEquals(listOf(3, 5), BookNames.parseChapters("3, 5"))
        assertEquals(listOf(17), BookNames.parseChapters("17.0"))
        assertEquals(BookRef("Lukas", listOf(5)), BookNames.parseRef("Lukas 5"))
        assertEquals(BookRef("2. Korinther", listOf(11)), BookNames.parseRef("2. Korinther 11"))
        assertEquals(listOf("Josua", "Joel"), BookNames.suggestions("Jo", 2))
        assertTrue("Mose" in BookNames.suggestions("Mo").joinToString())
    }

    private val jona = Story(
        id = "jona", teaser = "Ausgespuckt", text = "…", answer = BookRef("Jona", listOf(1, 2)),
        passage = "Jona 1-2", tips = listOf("Ninive"), title = "Jona", summary = "",
    )
    private val dach = jona.copy(id = "dach", answer = BookRef("Markus", listOf(2)), alsoCorrect = listOf(BookRef("Lukas", listOf(5))))

    @Test
    fun `book turns green before the chapter`() {
        val wrongChapter = StoryGame.check(jona, "Jona 3")
        assertEquals(GuessPart.CORRECT, wrongChapter.bookPart)
        assertEquals(GuessPart.WRONG, wrongChapter.chapterPart)
        assertFalse(wrongChapter.solved)
        assertEquals(GuessPart.MISSING, StoryGame.check(jona, "jona").chapterPart)
        assertTrue(StoryGame.check(jona, "Jona 2,1").solved)
        assertTrue(StoryGame.check(jona, "jon 1").solved)
        assertEquals(GuessPart.WRONG, StoryGame.check(jona, "Daniel 6").bookPart)
        assertNull(StoryGame.check(jona, "Blabla 2").book)
        // Parallelberichte zählen auch.
        assertTrue(StoryGame.check(dach, "Lk 5").solved)
        assertFalse(StoryGame.check(dach, "Lukas 2").solved)
    }

    @Test
    fun `chapters up to five away are near, further ones tell the direction`() {
        // Jona 1-2: Kapitel 3 und 7 sind knapp daneben, 8 nicht mehr.
        assertEquals(1, StoryGame.check(jona, "Jona 3").chapterOffset!! * -1)
        assertTrue(StoryGame.check(jona, "Jona 3").near)
        assertTrue(StoryGame.check(jona, "Jona 7").near)
        val far = StoryGame.check(jona, "Jona 8")
        assertFalse(far.near)
        assertEquals(-6, far.chapterOffset)
        assertNull(StoryGame.check(jona, "Daniel 30").chapterOffset)
        assertNull(StoryGame.check(jona, "Jona 1").chapterOffset)
        // Hinweis aus den weiten Versuchen.
        val ruth = jona.copy(answer = BookRef("Ruth", listOf(12)))
        fun range(vararg inputs: String) = StoryGame.chapterRange(inputs.map { StoryGame.check(ruth, it) })
        assertEquals("früher als 20", range("Rut 20"))
        assertEquals("später als 3", range("Rut 3"))
        assertEquals("zwischen 4 und 20", range("Rut 3", "Rut 20", "Rut 4", "Rut 25"))
        assertNull(range("Rut 9", "Jona 30"))
    }

    @Test
    fun `tips start with testament and end with the book`() {
        assertEquals(
            listOf("Die Geschichte steht im Alten Testament.", "Ninive", "Gesucht ist ein Kapitel im Buch Jona."),
            StoryGame.tips(jona, bookFound = false),
        )
        assertEquals(2, StoryGame.tips(jona, bookFound = true).size)
        assertEquals("Die Geschichte steht im Neuen Testament.", StoryGame.tips(dach, false).first())
    }

    @Test
    fun `bundled workbook has all stories with two pictures each`() {
        val result = StoryImport.parse(bundled)
        assertEquals(emptyList<String>(), result.problems)
        assertEquals(120, result.stories.size)
        assertEquals(240, result.images.size)
        assertEquals(listOf(42, 39, 39), StoryLevel.entries.map { l -> result.stories.count { it.level == l } })
        assertEquals(result.stories.size, result.stories.map { it.id }.toSet().size)
        for (story in result.stories) {
            assertNotNull(story.id, story.imageBefore)
            assertNotNull(story.id, story.imageAfter)
            assertTrue(story.id, story.tips.size == 3)
            assertTrue(story.id, story.summary.isNotBlank())
            assertTrue(story.id, BibleBooks.positionOf(story.answer.book) != null)
        }
        val jona = result.stories.first { it.answer.book == "Jona" }
        assertEquals(listOf(1, 2), jona.answer.chapters)
        val dach = result.stories.first { it.title.startsWith("Der Gelähmte") }
        assertEquals(listOf(BookRef("Lukas", listOf(5)), BookRef("Matthäus", listOf(9))), dach.alsoCorrect)
        // Bilder sind echte PNGs.
        val png = result.images.getValue(jona.imageBefore!!).bytes
        assertEquals(0x89.toByte(), png[0])
    }

    /** Minimal-Excel mit Inline-Texten, wie sie z. B. LibreOffice oder openpyxl schreiben. */
    private fun xlsx(rows: List<List<String>>, extra: Map<String, String> = emptyMap(), sheetXmlExtra: String = ""): ByteArray {
        fun col(i: Int) = ('A' + i).toString()
        val sheetRows = rows.withIndex().joinToString("") { (r, cells) ->
            "<row r=\"${r + 1}\">" + cells.withIndex().joinToString("") { (c, v) ->
                "<c r=\"${col(c)}${r + 1}\" t=\"inlineStr\"><is><t>$v</t></is></c>"
            } + "</row>"
        }
        val files = mapOf(
            "xl/workbook.xml" to """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Anleitung" sheetId="1" r:id="rId1"/><sheet name="Geschichten" sheetId="2" r:id="rId2"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Target="worksheets/sheet1.xml" Type="x"/><Relationship Id="rId2" Target="/xl/worksheets/sheet2.xml" Type="x"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1"><c r="A1" t="inlineStr"><is><t>Hilfe</t></is></c></row></sheetData></worksheet>""",
            "xl/worksheets/sheet2.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheetData>$sheetRows</sheetData>$sheetXmlExtra</worksheet>""",
        ) + extra
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, content) in files) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `rows with problems are skipped and reported, tips in column order`() {
        val result = StoryImport.parse(
            xlsx(
                listOf(
                    listOf("Rätseltitel", "Geschichte", "Buch", "Kapitel", "Tipp 2", "Tipp 1", "Auflösung", "Bild vorher"),
                    listOf("Abgeseilt", "Ein Mann im Korb …", "Apg", "9", "Damaskus", "Saulus", "Flucht", ""),
                    listOf("Ohne Buch", "Text", "", "3", "", "", "", ""),
                    listOf("Falsches Buch", "Text", "Jonas Buch", "3", "", "", "", ""),
                    listOf("Ohne Kapitel", "Text", "Jona", "", "", "", "", ""),
                ),
            ),
        )
        assertEquals(1, result.stories.size)
        val story = result.stories.single()
        assertEquals(BookRef("Apostelgeschichte", listOf(9)), story.answer)
        assertEquals(listOf("Saulus", "Damaskus"), story.tips)
        assertEquals("Apostelgeschichte 9", story.passage)
        assertNull(story.imageBefore)
        assertEquals(3, result.problems.size)
        assertTrue(result.problems[0], result.problems[0].startsWith("Zeile 3"))
    }

    @Test
    fun `picture placed over a cell belongs to that row and column`() {
        val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())
        val drawing = """<xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <xdr:twoCellAnchor editAs="oneCell"><xdr:from><xdr:col>4</xdr:col><xdr:colOff>10</xdr:colOff><xdr:row>1</xdr:row><xdr:rowOff>5</xdr:rowOff></xdr:from><xdr:to><xdr:col>5</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>2</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to>
            <xdr:pic><xdr:blipFill><a:blip r:embed="rIdImg"/></xdr:blipFill></xdr:pic><xdr:clientData/></xdr:twoCellAnchor></xdr:wsDr>"""
        val bytes = xlsx(
            listOf(
                listOf("Geschichte", "Buch", "Kapitel", "Auflösung", "Bild nachher"),
                listOf("Ein Riese …", "1. Samuel", "17", "David und Goliath", ""),
            ),
            extra = mapOf(
                "xl/worksheets/_rels/sheet2.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rIdD" Target="../drawings/drawing1.xml" Type="x"/></Relationships>""",
                "xl/drawings/drawing1.xml" to drawing,
                "xl/drawings/_rels/drawing1.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rIdImg" Target="../media/image7.jpeg" Type="x"/></Relationships>""",
            ),
            sheetXmlExtra = """<drawing r:id="rIdD"/>""",
        ).let { zipWithBinary(it, "xl/media/image7.jpeg", png) }
        val story = StoryImport.parse(bytes).stories.single()
        assertNull(story.imageBefore)
        assertEquals("david-und-goliath_nachher.jpeg", story.imageAfter)
        assertEquals(4, StoryImport.parse(bytes).images.getValue(story.imageAfter!!).bytes.size)
    }

    @Test
    fun `picture placed in a cell (rich value) is found via metadata`() {
        val png = byteArrayOf(1, 2, 3)
        val rows = """<row r="1"><c r="A1" t="inlineStr"><is><t>Geschichte</t></is></c><c r="B1" t="inlineStr"><is><t>Buch</t></is></c><c r="C1" t="inlineStr"><is><t>Kapitel</t></is></c><c r="D1" t="inlineStr"><is><t>Bild vorher</t></is></c></row>
            <row r="2"><c r="A2" t="inlineStr"><is><t>Text</t></is></c><c r="B2" t="inlineStr"><is><t>Daniel</t></is></c><c r="C2"><v>6</v></c><c r="D2" t="e" vm="1"><v>#VALUE!</v></c></row>"""
        val files = mapOf(
            "xl/workbook.xml" to """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Tabelle1" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Target="worksheets/sheet1.xml" Type="x"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$rows</sheetData></worksheet>""",
            "xl/metadata.xml" to """<metadata xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:xlrd="http://schemas.microsoft.com/office/spreadsheetml/2017/richdata"><futureMetadata name="XLRICHVALUE" count="1"><bk><extLst><ext><xlrd:rvb i="0"/></ext></extLst></bk></futureMetadata><valueMetadata count="1"><bk><rc t="1" v="0"/></bk></valueMetadata></metadata>""",
            "xl/richData/rdrichvaluestructure.xml" to """<rvStructures xmlns="http://schemas.microsoft.com/office/spreadsheetml/2017/richdata" count="1"><s t="_localImage"><k n="_rvRel:LocalImageIdentifier" t="i"/><k n="CalcOrigin" t="i"/></s></rvStructures>""",
            "xl/richData/rdrichvalue.xml" to """<rvData xmlns="http://schemas.microsoft.com/office/spreadsheetml/2017/richdata" count="1"><rv s="0"><v>0</v><v>5</v></rv></rvData>""",
            "xl/richData/richValueRel.xml" to """<richValueRels xmlns="http://schemas.microsoft.com/office/spreadsheetml/2022/richvaluerel" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><rel r:id="rId1"/></richValueRels>""",
            "xl/richData/_rels/richValueRel.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Target="../media/image1.png" Type="x"/></Relationships>""",
        )
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, content) in files) {
                zip.putNextEntry(ZipEntry(name)); zip.write(content.toByteArray()); zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry("xl/media/image1.png")); zip.write(png); zip.closeEntry()
        }
        val result = StoryImport.parse(out.toByteArray())
        val story = result.stories.single()
        assertEquals(BookRef("Daniel", listOf(6)), story.answer)
        assertEquals(3, result.images.getValue(story.imageBefore!!).bytes.size)
    }

    private fun zipWithBinary(zip: ByteArray, name: String, bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { target ->
            java.util.zip.ZipInputStream(zip.inputStream()).use { source ->
                while (true) {
                    val entry = source.nextEntry ?: break
                    target.putNextEntry(ZipEntry(entry.name)); target.write(source.readBytes()); target.closeEntry()
                }
            }
            target.putNextEntry(ZipEntry(name)); target.write(bytes); target.closeEntry()
        }
        return out.toByteArray()
    }

    @Test
    fun `repository reads the bundled workbook on first start and exports it`() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        val repo = StoryRepository(dir) { bundled }
        val stories = repo.load()
        assertEquals(120, stories.size)
        assertNotNull(repo.imageFile(stories.first().imageBefore))
        // Export schreibt eine neue Datei, die wieder dieselben Geschichten und Bilder ergibt.
        val again = StoryImport.parse(repo.exportXlsx())
        assertEquals(emptyList<String>(), again.problems)
        assertEquals(stories.map { it.copy(imageBefore = null, imageAfter = null) }, again.stories.map { it.copy(imageBefore = null, imageAfter = null) })
        for ((story, copy) in stories.zip(again.stories)) {
            assertTrue(story.id, repo.imageFile(story.imageBefore)!!.readBytes().contentEquals(again.images.getValue(copy.imageBefore!!).bytes))
            assertTrue(story.id, repo.imageFile(story.imageAfter)!!.readBytes().contentEquals(again.images.getValue(copy.imageAfter!!).bytes))
        }
    }

    @Test
    fun `edited stories are saved, keep their images and survive an app update`() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        var current = bundled
        val repo = StoryRepository(dir) { current }
        val stories = repo.load()
        val changed = stories.first().copy(teaser = "Geändert", imageAfter = "neu.png")
        repo.saveStories(listOf(changed) + stories.drop(2), mapOf("neu.png" to StoryWorkbook.Image(byteArrayOf(1, 2, 3), "png")))
        assertNull(repo.imageFile(stories[1].imageBefore))
        assertTrue(repo.imageFile("neu.png")!!.readBytes().contentEquals(byteArrayOf(1, 2, 3)))
        current = xlsx(listOf(listOf("Geschichte", "Buch", "Kapitel"), listOf("A", "Jona", "1")))
        val loaded = repo.load()
        assertEquals(119, loaded.size)
        assertEquals("Geändert", loaded.first().teaser)
    }

    @Test
    fun `book suggestions work without number and with any umlaut spelling`() {
        for (input in listOf("Könige", "Koenige", "Konige", "kön", "Könige 3")) {
            assertEquals(input, listOf("1. Könige", "2. Könige"), BookNames.suggestions(input))
        }
        assertEquals("Apostelgeschichte", BookNames.suggestions("Apg").first())
        assertTrue(BookNames.suggestions("Joh").containsAll(listOf("Johannes", "1. Johannes")))
        assertEquals(listOf("Matthäus"), BookNames.suggestions("matth"))
        assertEquals("2. Könige 3", BookNames.complete("Konige 3", "2. Könige"))
        assertEquals("Jona ", BookNames.complete("Jo", "Jona"))
    }

    @Test
    fun `level column marks hard stories`() {
        assertEquals(StoryLevel.SCHWER, StoryLevel.parse(" Schwer "))
        assertEquals(StoryLevel.MITTEL, StoryLevel.parse("mittel"))
        assertEquals(StoryLevel.LEICHT, StoryLevel.parse("leicht"))
        assertEquals(StoryLevel.LEICHT, StoryLevel.parse(""))
        val bytes = xlsx(listOf(
            listOf("Stufe", "Geschichte", "Buch", "Kapitel"),
            listOf("schwer", "A", "Jona", "1"),
            listOf("Mittel", "B", "Jona", "2"),
            listOf("", "C", "Jona", "2"),
        ))
        assertEquals(listOf(StoryLevel.SCHWER, StoryLevel.MITTEL, StoryLevel.LEICHT), StoryImport.parse(bytes).stories.map { it.level })
    }

    @Test
    fun `new bundled stories replace old bundled ones but not an own workbook`() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        val small = xlsx(listOf(listOf("Geschichte", "Buch", "Kapitel"), listOf("A", "Jona", "1")))
        var current = small
        val repo = StoryRepository(dir) { current }
        assertEquals(1, repo.load().size)
        // App-Update mit neuer Standard-Datei -> wird übernommen.
        current = bundled
        assertEquals(120, repo.load().size)
        // Eigene Datei geladen -> bleibt auch nach einem weiteren Update.
        repo.importXlsx(small)
        current = xlsx(listOf(listOf("Geschichte", "Buch", "Kapitel"), listOf("A", "Jona", "1"), listOf("B", "Jona", "2")))
        assertEquals(1, repo.load().size)
    }

    @Test
    fun `history keeps images of earlier versions until it is cleared by an import`() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        val repo = StoryRepository(dir) { bundled }
        val stories = repo.load()
        val old = stories.first()
        val changed = old.copy(imageBefore = "neu.png")
        val change = StoryChange(1, old, changed)
        repo.saveStories(listOf(changed) + stories.drop(1), mapOf("neu.png" to StoryWorkbook.Image(byteArrayOf(1), "png")), listOf(change))
        assertNotNull(repo.imageFile(old.imageBefore))
        assertEquals(listOf(change), repo.history())
        repo.importXlsx(bundled)
        assertEquals(emptyList<StoryChange>(), repo.history())
    }
}
