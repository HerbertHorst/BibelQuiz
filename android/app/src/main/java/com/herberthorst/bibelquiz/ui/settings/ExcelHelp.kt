package com.herberthorst.bibelquiz.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Spalten der Excel-Vorlage mit Erklärung (siehe CatalogImport.rowToQuestion). */
private val COLUMNS = listOf(
    "question" to "die Frage bzw. das Zitat",
    "choice1 … choice4" to "die vier Antwortmöglichkeiten (alle vier ausfüllen)",
    "answer" to "Nummer der richtigen Antwort: 1, 2, 3 oder 4",
    "biblePassageTipp" to "Bibelstelle für den Tipp, z. B. 1. Mose 5,32 (freiwillig)",
)

private val EXAMPLE = listOf(
    listOf("question", "choice1", "choice2", "choice3", "choice4", "answer", "biblePassageTipp"),
    listOf("Wie hießen die Söhne von Noah?", "Sem, Ham und Jafet", "Seth, Enos und Kenan", "Jered und Henoch", "Henoch und Seth", "1", "1. Mose 5,32"),
    listOf("Wer baute die Arche?", "Abraham", "Noah", "Mose", "Josua", "2", "1. Mose 6,14"),
)

/** Erklärt, wie eine Excel-Datei für eigene Fragen aufgebaut sein muss. */
@Composable
fun ExcelHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("So baust du die Excel-Tabelle") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).testTag("excelHelp"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Step(1, "Ein Tabellenblatt pro Bibelbuch", "Der Name des Blatts ist das Buch, z. B. „1. Mose“ oder „Johannes“. So landen die Fragen beim richtigen Buch im Filter.")
                Step(2, "Erste Zeile: Spaltennamen", "Diese Namen (Groß-/Kleinschreibung egal), die Reihenfolge ist beliebig. Weitere Spalten werden ignoriert.")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((name, meaning) in COLUMNS) {
                        Row {
                            Code(name, Modifier.width(132.dp))
                            Text(meaning, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                Step(3, "Ab Zeile 2: eine Frage pro Zeile", "Zeilen ohne Frage, mit leerer Antwortmöglichkeit oder ohne gültige Nummer bei answer werden übersprungen. Die App sagt nach dem Import, wie viele das waren.")
                Text("Beispiel (Blatt „1. Mose“)", style = MaterialTheme.typography.titleSmall)
                ExampleTable()
                Step(4, "Als .xlsx speichern", "Excel, LibreOffice oder Google Tabellen („Herunterladen als Microsoft Excel“). Alte .xls- oder .csv-Dateien gehen nicht.")
                Step(5, "Importieren", "Unter Fragenkataloge auf „Importieren“ tippen, Datei wählen, Titel vergeben und die Art der Fragen wählen: Zitate („Wer hat gesagt:“), „Wo steht“ oder allgemeine Fragen.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Verstanden") } },
    )
}

@Composable
private fun Step(number: Int, title: String, text: String) {
    Column {
        Text("$number. $title", style = MaterialTheme.typography.titleSmall)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Code(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

/** Kleine Excel-Ansicht; seitlich scrollbar, weil sie breiter als der Dialog ist. */
@Composable
private fun ExampleTable() {
    val line = MaterialTheme.colorScheme.outlineVariant
    Surface(
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, line),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            for (col in EXAMPLE.first().indices) {
                Column {
                    EXAMPLE.forEachIndexed { row, cells ->
                        val header = row == 0
                        Text(
                            cells[col],
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = if (header) FontFamily.Monospace else null,
                            fontWeight = if (header) FontWeight.Bold else null,
                            maxLines = 1,
                            modifier = Modifier
                                .then(if (header) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh) else Modifier)
                                .border(0.5.dp, line)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .width(widthOf(col)),
                        )
                    }
                }
            }
        }
    }
}

private fun widthOf(col: Int) = when (col) {
    0 -> 190.dp
    5 -> 52.dp
    6 -> 100.dp
    else -> 130.dp
}
