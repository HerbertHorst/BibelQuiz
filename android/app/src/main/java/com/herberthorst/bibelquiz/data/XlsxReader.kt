package com.herberthorst.bibelquiz.data

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Minimaler .xlsx-Leser (ersetzt SheetJS aus der Web-App): liefert je
 * Tabellenblatt die Zeilen als Map "Spaltenname -> Zellwert". Die erste Zeile
 * gilt als Kopfzeile. Formeln werden über ihren zwischengespeicherten Wert gelesen.
 */
object XlsxReader {

    fun read(bytes: ByteArray): Map<String, List<Map<String, String>>> {
        val files = unzip(bytes)
        val workbook = files["xl/workbook.xml"] ?: throw IllegalArgumentException("Keine gültige Excel-Datei.")
        val rels = files["xl/_rels/workbook.xml.rels"]?.let { parse(it) }
        val shared = files["xl/sharedStrings.xml"]?.let { sharedStrings(parse(it)) }.orEmpty()

        val targets = rels?.elements("Relationship")
            ?.associate { it.getAttribute("Id") to it.getAttribute("Target") }
            .orEmpty()

        val result = linkedMapOf<String, List<Map<String, String>>>()
        for (sheet in parse(workbook).elements("sheet")) {
            val name = sheet.getAttribute("name")
            val relId = sheet.getAttribute("r:id").ifEmpty {
                sheet.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
            }
            val target = targets[relId] ?: continue
            val path = if (target.startsWith("/")) target.removePrefix("/") else "xl/$target"
            val xml = files[path] ?: continue
            result[name] = rowsOf(parse(xml), shared)
        }
        return result
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val out = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) out[entry.name] = zip.readBytes()
            }
        }
        return out
    }

    private fun parse(bytes: ByteArray): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes)).documentElement
    }

    private fun Element.elements(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun sharedStrings(root: Element): List<String> =
        root.elements("si").map { si -> si.elements("t").joinToString("") { it.textContent } }

    private fun rowsOf(sheet: Element, shared: List<String>): List<Map<String, String>> {
        val table = sheet.elements("row").map { row ->
            val cells = sortedMapOf<Int, String>()
            for (c in row.elements("c")) {
                val col = columnIndex(c.getAttribute("r")) ?: cells.size
                cells[col] = cellValue(c, shared)
            }
            cells
        }
        if (table.isEmpty()) return emptyList()
        val header = table.first()
        return table.drop(1).map { cells ->
            header.entries.associate { (col, name) -> name.trim() to cells[col].orEmpty() }
        }.filter { row -> row.values.any { it.isNotBlank() } }
    }

    private fun cellValue(c: Element, shared: List<String>): String {
        val type = c.getAttribute("t")
        if (type == "inlineStr") return c.elements("t").joinToString("") { it.textContent }
        val raw = c.elements("v").firstOrNull()?.textContent.orEmpty()
        return when (type) {
            "s" -> raw.toIntOrNull()?.let { shared.getOrNull(it) }.orEmpty()
            else -> raw.removeSuffix(".0")
        }
    }

    /** "C12" -> 2 (0-basiert). */
    private fun columnIndex(ref: String): Int? {
        val letters = ref.takeWhile { it.isLetter() }
        if (letters.isEmpty()) return null
        return letters.fold(0) { acc, ch -> acc * 26 + (ch.uppercaseChar() - 'A' + 1) } - 1
    }
}
