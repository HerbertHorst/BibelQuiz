package com.herberthorst.bibelquiz.stories

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Liest das Geschichten-Blatt einer .xlsx-Datei samt Bildern. Bilder zählen zu
 * der Zelle, in der ihre linke obere Ecke liegt; auch "In Zelle platzieren"
 * (Rich-Value-Bilder neuerer Excel-Versionen) wird erkannt.
 */
object StoryWorkbook {

    /** Eine Tabellenzeile: 0-basierter Zeilenindex, Spaltenname -> Text, Spaltenname -> Bild. */
    data class Row(val index: Int, val cells: Map<String, String>, val images: Map<String, Image>)

    data class Image(val bytes: ByteArray, val extension: String)

    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    /** Bevorzugt das Blatt "Geschichten", sonst das erste Blatt mit einer Spalte "Geschichte". */
    fun read(bytes: ByteArray): List<Row> {
        val files = unzip(bytes)
        val workbook = files["xl/workbook.xml"]?.let(::parse) ?: throw IllegalArgumentException("Keine gültige Excel-Datei.")
        val shared = files["xl/sharedStrings.xml"]?.let { sharedStrings(parse(it)) }.orEmpty()
        val workbookRels = relationships(files, "xl/workbook.xml")
        val richImages = RichImages(files)

        val sheets = workbook.all("sheet").mapNotNull { sheet ->
            val target = workbookRels[sheet.getAttributeNS(NS_REL, "id")] ?: return@mapNotNull null
            sheet.getAttribute("name") to target
        }
        val ordered = sheets.sortedBy { if (it.first.trim().equals("Geschichten", ignoreCase = true)) 0 else 1 }
        for ((_, path) in ordered) {
            val xml = files[path]?.let(::parse) ?: continue
            val table = cells(xml, shared, richImages)
            val header = table[0] ?: continue
            if (header.values.none { StoryColumns.of(it.text) == StoryColumns.STORY }) continue
            val pictures = drawingImages(files, path)
            return table.filterKeys { it > 0 }.map { (rowIndex, rowCells) ->
                Row(
                    index = rowIndex,
                    cells = header.entries.associate { (col, name) -> name.text.trim() to rowCells[col]?.text.orEmpty() },
                    images = header.entries.mapNotNull { (col, name) ->
                        val image = pictures[rowIndex to col] ?: rowCells[col]?.image ?: return@mapNotNull null
                        name.text.trim() to image
                    }.toMap(),
                )
            }
        }
        throw IllegalArgumentException("Kein Blatt mit einer Spalte „Geschichte“ gefunden.")
    }

    // --- Zellen ---------------------------------------------------------------

    private class Cell(val text: String, val image: Image? = null)

    private fun cells(sheet: Element, shared: List<String>, rich: RichImages): Map<Int, Map<Int, Cell>> {
        val result = sortedMapOf<Int, Map<Int, Cell>>()
        for ((i, row) in sheet.all("row").withIndex()) {
            val rowIndex = row.getAttribute("r").toIntOrNull()?.minus(1) ?: i
            val cells = sortedMapOf<Int, Cell>()
            for (c in row.all("c")) {
                val ref = c.getAttribute("r")
                val col = columnIndex(ref) ?: cells.size
                val vm = c.getAttribute("vm").toIntOrNull()
                cells[col] = Cell(cellValue(c, shared), vm?.let(rich::forValueMetadata))
            }
            result[rowIndex] = cells
        }
        return result
    }

    private fun cellValue(c: Element, shared: List<String>): String {
        val type = c.getAttribute("t")
        if (type == "inlineStr") return c.all("t").joinToString("") { it.textContent }
        if (type == "e") return ""
        val raw = c.all("v").firstOrNull()?.textContent.orEmpty()
        return when (type) {
            "s" -> raw.toIntOrNull()?.let { shared.getOrNull(it) }.orEmpty()
            else -> raw.removeSuffix(".0")
        }
    }

    // --- Bilder über den Zellen (Zeichnungsebene) ---------------------------

    private fun drawingImages(files: Map<String, ByteArray>, sheetPath: String): Map<Pair<Int, Int>, Image> {
        val result = mutableMapOf<Pair<Int, Int>, Image>()
        val sheet = files[sheetPath]?.let(::parse) ?: return result
        val sheetRels = relationships(files, sheetPath)
        for (drawing in sheet.all("drawing")) {
            val drawingPath = sheetRels[drawing.getAttributeNS(NS_REL, "id")] ?: continue
            val xml = files[drawingPath]?.let(::parse) ?: continue
            val media = relationships(files, drawingPath)
            val anchors = xml.children("twoCellAnchor") + xml.children("oneCellAnchor")
            for (anchor in anchors) {
                val from = anchor.all("from").firstOrNull() ?: continue
                val col = from.all("col").firstOrNull()?.textContent?.trim()?.toIntOrNull() ?: continue
                val row = from.all("row").firstOrNull()?.textContent?.trim()?.toIntOrNull() ?: continue
                val embed = anchor.all("blip").firstOrNull()?.getAttributeNS(NS_REL, "embed") ?: continue
                val target = media[embed] ?: continue
                val bytes = files[target] ?: continue
                result.putIfAbsent(row to col, Image(bytes, target.substringAfterLast('.', "png").lowercase()))
            }
        }
        return result
    }

    /** Bilder "in der Zelle" (Excel 365): vm-Attribut -> Metadaten -> Rich Value -> Bilddatei. */
    private class RichImages(private val files: Map<String, ByteArray>) {
        private val richValueIndexByVm: List<Int> by lazy {
            val metadata = files["xl/metadata.xml"]?.let(::parse) ?: return@lazy emptyList()
            val future = metadata.all("futureMetadata").firstOrNull { it.getAttribute("name") == "XLRICHVALUE" }
            val rvbIndices = future?.all("bk")?.map { bk -> bk.all("rvb").firstOrNull()?.getAttribute("i")?.toIntOrNull() ?: -1 }.orEmpty()
            val valueMetadata = metadata.all("valueMetadata").firstOrNull() ?: return@lazy emptyList()
            valueMetadata.all("bk").map { bk ->
                val v = bk.all("rc").firstOrNull()?.getAttribute("v")?.toIntOrNull() ?: return@map -1
                rvbIndices.getOrNull(v) ?: v
            }
        }

        private val imageKeyPosition: Map<Int, Int> by lazy {
            val structures = files["xl/richData/rdrichvaluestructure.xml"]?.let(::parse) ?: return@lazy emptyMap()
            structures.all("s").withIndex().associate { (i, s) ->
                i to s.all("k").indexOfFirst { it.getAttribute("n") == "_rvRel:LocalImageIdentifier" }
            }
        }

        private val richValues: List<Element> by lazy {
            files["xl/richData/rdrichvalue.xml"]?.let(::parse)?.all("rv").orEmpty()
        }

        private val imageTargets: List<String?> by lazy {
            val rels = relationships(files, "xl/richData/richValueRel.xml")
            files["xl/richData/richValueRel.xml"]?.let(::parse)?.all("rel")?.map { rels[it.getAttributeNS(NS_REL, "id")] }.orEmpty()
        }

        fun forValueMetadata(vm: Int): Image? {
            val rvIndex = richValueIndexByVm.getOrNull(vm - 1) ?: (vm - 1)
            val rv = richValues.getOrNull(rvIndex) ?: return null
            val structure = rv.getAttribute("s").toIntOrNull() ?: 0
            val keyPos = imageKeyPosition[structure]?.takeIf { it >= 0 } ?: 0
            val relIndex = rv.all("v").getOrNull(keyPos)?.textContent?.trim()?.toIntOrNull() ?: return null
            val target = imageTargets.getOrNull(relIndex) ?: return null
            val bytes = files[target] ?: return null
            return Image(bytes, target.substringAfterLast('.', "png").lowercase())
        }
    }

    // --- XML-Helfer -------------------------------------------------------------

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val out = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) out[entry.name.removePrefix("/")] = zip.readBytes()
            }
        }
        return out
    }

    private fun parse(bytes: ByteArray): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes)).documentElement
    }

    /** Alle Nachfahren mit diesem lokalen Namen (Präfix egal). */
    private fun Element.all(local: String): List<Element> {
        val nodes = getElementsByTagNameNS("*", local)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun Element.children(local: String): List<Element> {
        val nodes = childNodes
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }.filter { (it.localName ?: it.tagName) == local }
    }

    /** Beziehungen einer Teil-Datei (Id -> absoluter Pfad im Archiv). */
    private fun relationships(files: Map<String, ByteArray>, part: String): Map<String, String> {
        val dir = part.substringBeforeLast('/', "")
        val relsPath = "$dir/_rels/${part.substringAfterLast('/')}.rels".removePrefix("/")
        val xml = files[relsPath]?.let(::parse) ?: return emptyMap()
        return xml.all("Relationship").associate { rel ->
            rel.getAttribute("Id") to resolve(dir, rel.getAttribute("Target"))
        }
    }

    private fun resolve(dir: String, target: String): String {
        if (target.startsWith("/")) return target.removePrefix("/")
        val parts = (if (dir.isEmpty()) emptyList() else dir.split('/')).toMutableList()
        for (segment in target.split('/')) {
            when (segment) {
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                ".", "" -> Unit
                else -> parts += segment
            }
        }
        return parts.joinToString("/")
    }

    private fun sharedStrings(root: Element): List<String> =
        root.all("si").map { si -> si.all("t").joinToString("") { it.textContent } }

    /** "C12" -> 2 (0-basiert). */
    private fun columnIndex(ref: String): Int? {
        val letters = ref.takeWhile { it.isLetter() }
        if (letters.isEmpty()) return null
        return letters.fold(0) { acc, ch -> acc * 26 + (ch.uppercaseChar() - 'A' + 1) } - 1
    }
}
