package com.herberthorst.bibelquiz.stories

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Schreibt die Geschichten als .xlsx im selben Aufbau wie die mitgelieferte Datei
 * (Blatt „Geschichten“ mit Bildern über den Zellen, Blatt „Anleitung“). So lässt
 * sich der Stand aus der App in Excel weiterbearbeiten und wieder laden.
 */
object StoryWorkbookWriter {

    private val COLUMNS = listOf(
        "Nr" to 5, "Stufe" to 8, "Rätseltitel" to 22, "Geschichte" to 60, "Buch" to 14, "Kapitel" to 9,
        "Auch richtig" to 22, "Bibelstelle" to 22, "Tipp 1" to 32, "Tipp 2" to 32, "Tipp 3" to 32,
        "Bild vorher" to 28, "Bild nachher" to 28, "Auflösung" to 26, "Zusammenfassung" to 60,
        "Stichwörter" to 48,
    )

    private val HELP = listOf(
        "So funktioniert die Tabelle" to true,
        "Jede Zeile im Blatt „Geschichten“ ist eine Rätsel-Geschichte. Neue Zeilen einfach unten anhängen, Zeilen löschen entfernt Geschichten." to false,
        "Stufe – „leicht“, „mittel“ oder „schwer“. Leer = leicht." to false,
        "Rätseltitel – Titel vor dem Raten. Geschichte – der Rätseltext. Buch und Kapitel – die Lösung, z. B. „Richter“ und „4“ (mehrere Kapitel: „1-2“ oder „3, 5“)." to false,
        "Auch richtig – weitere Stellen, mit Semikolon getrennt. Bibelstelle – zum Nachlesen auf bibleserver.com." to false,
        "Tipp 1, Tipp 2, … – eigene Tipps in Aufdeck-Reihenfolge; weitere Spalten Tipp 4, Tipp 5 … sind möglich." to false,
        "Bild vorher / Bild nachher – Bild in die Zelle einfügen; es zählt das Bild, dessen linke obere Ecke in der Zelle liegt." to false,
        "Auflösung – Titel nach dem Erraten. Zusammenfassung – was passiert ist." to false,
        "Stichwörter – zum Erraten per Beschreibung. Ein Stichwort pro Zeile (oder mit Semikolon getrennt), Umschreibungen in Klammern mit Komma, ein Stern markiert ein Kernwort (zählt doppelt), z. B. „Turm* (Turmbau, Hochhaus)“. Erkannt ist die Geschichte ab ${StoryMatcher.RECOGNIZED_POINTS} Punkten. Leer = Hauptwörter aus Auflösung und Zusammenfassung." to false,
        "In die App laden: Einstellungen → Rätsel-Geschichten → Excel laden." to false,
    )

    /** Bildgröße in Excel (Pixel), wie in der mitgelieferten Datei. */
    private const val IMG_W = 192
    private const val IMG_H = 120
    private const val EMU = 9525L

    fun write(stories: List<Story>, image: (String) -> StoryWorkbook.Image?): ByteArray {
        val tipColumns = maxOf(3, stories.maxOfOrNull { it.tips.size } ?: 0)
        val columns = COLUMNS.filterNot { it.first.startsWith("Tipp ") }.toMutableList().apply {
            val at = indexOfFirst { it.first == "Bild vorher" }
            addAll(at, (1..tipColumns).map { "Tipp $it" to 32 })
        }
        val col = columns.withIndex().associate { (i, c) -> c.first to i }

        val media = mutableListOf<Triple<String, StoryWorkbook.Image, Pair<Int, Int>>>()
        val rows = StringBuilder()
        rows.append(row(1, columns.mapIndexed { i, (name, _) -> cell(i, 1, name, style = 1) }, height = null))
        stories.forEachIndexed { index, story ->
            val r = index + 2
            val values = mutableMapOf(
                "Nr" to (index + 1).toString(),
                "Stufe" to story.level.label.lowercase(),
                "Rätseltitel" to story.teaser,
                "Geschichte" to story.text,
                "Buch" to story.answer.book,
                "Kapitel" to chapters(story.answer.chapters),
                "Auch richtig" to story.alsoCorrect.joinToString("; ") { it.label },
                "Bibelstelle" to story.passage,
                "Auflösung" to story.title,
                "Zusammenfassung" to story.summary,
                "Stichwörter" to KeywordFormat.format(story.keywords),
            )
            story.tips.forEachIndexed { i, tip -> values["Tipp ${i + 1}"] = tip }
            val cells = values.mapNotNull { (name, value) -> col[name]?.let { c -> c to cell(c, r, value, style = if (name == "Kapitel") 3 else 2) } }
                .sortedBy { it.first }.map { it.second }
            val hasImage = listOf(story.imageBefore, story.imageAfter).any { it != null }
            rows.append(row(r, cells, height = if (hasImage) IMG_H * 0.75 + 6 else null))
            for ((name, column) in listOf(story.imageBefore to "Bild vorher", story.imageAfter to "Bild nachher")) {
                val img = name?.let(image) ?: continue
                media += Triple("image${media.size + 1}.${img.extension}", img, (r - 1) to col.getValue(column))
            }
        }

        val sheet = buildString {
            append(XML_HEAD)
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="$NS_REL">""")
            append("""<sheetViews><sheetView workbookViewId="0"><pane xSplit="3" ySplit="1" topLeftCell="D2" activePane="bottomRight" state="frozen"/></sheetView></sheetViews>""")
            append("<cols>")
            columns.forEachIndexed { i, (name, width) ->
                val style = if (name == "Kapitel") """ style="3"""" else ""
                append("""<col min="${i + 1}" max="${i + 1}" width="$width" customWidth="1"$style/>""")
            }
            append("</cols><sheetData>").append(rows).append("</sheetData>")
            if (media.isNotEmpty()) append("""<drawing r:id="rId1"/>""")
            append("</worksheet>")
        }

        val help = buildString {
            append(XML_HEAD)
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols><col min="1" max="1" width="120" customWidth="1"/></cols><sheetData>""")
            HELP.forEachIndexed { i, (text, bold) -> append(row(i + 1, listOf(cell(0, i + 1, text, style = if (bold) 4 else 2)), height = null)) }
            append("</sheetData></worksheet>")
        }

        val drawing = buildString {
            append(XML_HEAD)
            append("""<xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="$NS_REL">""")
            media.forEachIndexed { i, (_, _, at) ->
                val (r, c) = at
                append("""<xdr:oneCellAnchor><xdr:from><xdr:col>$c</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>$r</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from>""")
                append("""<xdr:ext cx="${IMG_W * EMU}" cy="${IMG_H * EMU}"/><xdr:pic><xdr:nvPicPr><xdr:cNvPr id="${i + 2}" name="Bild ${i + 1}"/><xdr:cNvPicPr><a:picLocks noChangeAspect="1"/></xdr:cNvPicPr></xdr:nvPicPr>""")
                append("""<xdr:blipFill><a:blip r:embed="rId${i + 1}"/><a:stretch><a:fillRect/></a:stretch></xdr:blipFill>""")
                append("""<xdr:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="${IMG_W * EMU}" cy="${IMG_H * EMU}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></xdr:spPr></xdr:pic><xdr:clientData/></xdr:oneCellAnchor>""")
            }
            append("</xdr:wsDr>")
        }

        val extensions = media.map { it.second.extension }.toSet()
        val files = linkedMapOf(
            "[Content_Types].xml" to contentTypes(extensions, media.isNotEmpty()),
            "_rels/.rels" to rels("rId1" to ("$NS_REL/officeDocument" to "xl/workbook.xml")),
            "xl/workbook.xml" to XML_HEAD + """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="$NS_REL"><sheets><sheet name="Geschichten" sheetId="1" r:id="rId1"/><sheet name="Anleitung" sheetId="2" r:id="rId2"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to rels(
                "rId1" to ("$NS_REL/worksheet" to "worksheets/sheet1.xml"),
                "rId2" to ("$NS_REL/worksheet" to "worksheets/sheet2.xml"),
                "rId3" to ("$NS_REL/styles" to "styles.xml"),
            ),
            "xl/styles.xml" to STYLES,
            "xl/worksheets/sheet1.xml" to sheet,
            "xl/worksheets/sheet2.xml" to help,
        )
        if (media.isNotEmpty()) {
            files["xl/worksheets/_rels/sheet1.xml.rels"] = rels("rId1" to ("$NS_REL/drawing" to "../drawings/drawing1.xml"))
            files["xl/drawings/drawing1.xml"] = drawing
            files["xl/drawings/_rels/drawing1.xml.rels"] =
                rels(*media.mapIndexed { i, (name, _, _) -> "rId${i + 1}" to ("$NS_REL/image" to "../media/$name") }.toTypedArray())
        }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, text) in files) {
                zip.putNextEntry(ZipEntry(name)); zip.write(text.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
            for ((name, img, _) in media) {
                zip.putNextEntry(ZipEntry("xl/media/$name")); zip.write(img.bytes); zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    /** [1, 2, 3] -> "1-3", [3, 5] -> "3, 5". */
    private fun chapters(list: List<Int>): String = when {
        list.size > 1 && list.zipWithNext().all { (a, b) -> b == a + 1 } -> "${list.first()}-${list.last()}"
        else -> list.joinToString(", ")
    }

    private fun row(r: Int, cells: List<String>, height: Double?): String {
        val ht = height?.let { """ ht="$it" customHeight="1"""" }.orEmpty()
        return """<row r="$r"$ht>${cells.joinToString("")}</row>"""
    }

    private fun cell(col: Int, row: Int, text: String, style: Int): String =
        """<c r="${columnName(col)}$row" s="$style" t="inlineStr"><is><t xml:space="preserve">${escape(text)}</t></is></c>"""

    private fun columnName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, 'A' + rem)
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun escape(text: String) = text
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        .filter { it == '\n' || it == '\t' || it >= ' ' }

    private fun rels(vararg items: Pair<String, Pair<String, String>>): String = XML_HEAD +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        items.joinToString("") { (id, t) -> """<Relationship Id="$id" Type="${t.first}" Target="${t.second}"/>""" } +
        "</Relationships>"

    private fun contentTypes(extensions: Set<String>, drawing: Boolean): String = XML_HEAD +
        """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
        """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/>""" +
        extensions.joinToString("") { """<Default Extension="$it" ContentType="${imageType(it)}"/>""" } +
        """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
        """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
        """<Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
        """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
        (if (drawing) """<Override PartName="/xl/drawings/drawing1.xml" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>""" else "") +
        "</Types>"

    private fun imageType(ext: String) = when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        else -> "image/png"
    }

    private const val XML_HEAD = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    /** 0 Standard, 1 Kopfzeile (fett, weiß auf blau), 2 umbrechen oben, 3 wie 2 als Text („1-2“ bleibt Text), 4 fett groß. */
    private val STYLES = XML_HEAD + """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
        """<fonts count="3"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><b/><sz val="13"/><name val="Calibri"/></font></fonts>""" +
        """<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF22406E"/></patternFill></fill></fills>""" +
        """<borders count="1"><border/></borders><cellStyleXfs count="1"><xf/></cellStyleXfs>""" +
        """<cellXfs count="5"><xf/>""" +
        """<xf fontId="1" fillId="2" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>""" +
        """<xf applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>""" +
        """<xf numFmtId="49" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>""" +
        """<xf fontId="2" applyFont="1" applyAlignment="1"><alignment wrapText="1"/></xf>""" +
        """</cellXfs></styleSheet>"""
}
