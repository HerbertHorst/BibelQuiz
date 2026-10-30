"""Baut die Excel-Datei der Rätsel-Geschichten (mit eingebetteten Bildern).

Ablauf:
  python3 drawings.py && python3 drawings_schwer.py   # SVGs neu schreiben
  node render.js drawings build/png 720       # SVGs -> PNG (Playwright)
  python3 build_catalog.py                    # PNGs verkleinern, Excel bauen

Die Excel-Datei landet in app/src/main/assets/stories/ und ist zugleich die
Vorlage, die man in der App speichern, bearbeiten und wieder laden kann.
"""
import io
import json
import pathlib

from openpyxl import Workbook
from openpyxl.drawing.image import Image as XlImage
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.utils import get_column_letter
from PIL import Image

HERE = pathlib.Path(__file__).parent
PNG = HERE / "build" / "png"
OUT = HERE.parent.parent / "app" / "src" / "main" / "assets" / "stories" / "raetsel-geschichten.xlsx"

COLUMNS = [
    ("Nr", 5),
    ("Stufe", 8),
    ("Rätseltitel", 22),
    ("Geschichte", 60),
    ("Buch", 14),
    ("Kapitel", 9),
    ("Auch richtig", 22),
    ("Bibelstelle", 22),
    ("Tipp 1", 32),
    ("Tipp 2", 32),
    ("Tipp 3", 32),
    ("Bild vorher", 28),
    ("Bild nachher", 28),
    ("Auflösung", 26),
    ("Zusammenfassung", 60),
    ("Stichwörter", 48),
]
IMG_W, IMG_H = 192, 120  # Anzeigegröße in Excel (Pixel)

HELP = [
    ("So funktioniert die Tabelle", True),
    ("Jede Zeile im Blatt „Geschichten“ ist eine Rätsel-Geschichte. Neue Zeilen einfach unten anhängen, Zeilen löschen entfernt Geschichten.", False),
    ("", False),
    ("Spalten", True),
    ("Stufe – „leicht“, „mittel“ oder „schwer“. In der App wählt man oben, welche Stufe gespielt wird. Leer = leicht.", False),
    ("Rätseltitel – kurzer Titel, der vor dem Raten zu sehen ist (darf ruhig auf eine falsche Fährte führen).", False),
    ("Geschichte – der Text, der vorgelesen wird. Pflichtfeld.", False),
    ("Buch – das gesuchte Bibelbuch, z. B. „1. Mose“, „Richter“, „Apostelgeschichte“. Pflichtfeld.", False),
    ("Kapitel – das gesuchte Kapitel, z. B. „17“. Mehrere Kapitel mit Bindestrich oder Komma: „1-2“ oder „3, 5“. Pflichtfeld.", False),
    ("Auch richtig – weitere Stellen, die gelten sollen, z. B. „Lukas 5; Matthäus 9“ (mit Semikolon trennen).", False),
    ("Bibelstelle – die Stelle zum Nachlesen auf bibleserver.com, z. B. „1. Samuel 17,1-58“. Leer = Buch + Kapitel.", False),
    ("Tipp 1, Tipp 2, … – eigene Tipps in der Reihenfolge, in der sie aufgedeckt werden (z. B. Orte, Namen). Beliebig viele Tipp-Spalten möglich (Tipp 4, Tipp 5, …).", False),
    ("   Die App gibt immer zuerst „Altes/Neues Testament“ als Tipp und zum Schluss das Bibelbuch – das muss nicht in die Tabelle.", False),
    ("Bild vorher – Bild, das man beim Raten sieht. Bild nachher – Bild nach dem Auflösen. Beide sind freiwillig.", False),
    ("   Bild austauschen: altes Bild anklicken und löschen, dann die Zelle anklicken und ein neues Bild einfügen (Strg+V oder Einfügen → Bilder).", False),
    ("   Es zählt das Bild, dessen linke obere Ecke in der Zelle liegt. Auch „In Zelle platzieren“ (neuere Excel-Versionen) funktioniert.", False),
    ("Auflösung – Titel der Geschichte nach dem Erraten, z. B. „David und Goliath“.", False),
    ("Zusammenfassung – kurze Erklärung, was passiert ist.", False),
    ("Stichwörter – zum Erraten per Beschreibung. Ein Stichwort pro Zeile (oder mit Semikolon getrennt), Umschreibungen in Klammern mit Komma, ein Stern markiert ein Kernwort (zählt doppelt), z. B. „Turm* (Turmbau, Hochhaus)“. Erkannt ist die Geschichte ab 3 Punkten. Leer = Hauptwörter aus Auflösung und Zusammenfassung.", False),
    ("   Leere Stichwörter ergänzt die GitHub-Pipeline beim nächsten Bauen der App automatisch (siehe README).", False),
    ("", False),
    ("In die App laden", True),
    ("Rätsel-Geschichten öffnen → oben rechts ⋮ → „Geschichten aus Excel laden“ und diese Datei wählen.", False),
    ("„Standard wiederherstellen“ holt die mitgelieferten Geschichten zurück.", False),
]


def small_png(path: pathlib.Path) -> bytes:
    """PNG mit reduzierter Farbpalette (die Zeichnungen sind flächig)."""
    im = Image.open(path).convert("RGB")
    q = im.quantize(colors=96, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    buf = io.BytesIO()
    q.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def main():
    stories = [dict(s, level="leicht") for s in json.loads((HERE / "stories.json").read_text(encoding="utf-8"))]
    # Mittel und schwer sind dieselben Geschichten (gleiche Bilder), schwer nur viel knapper erzählt.
    stories += [dict(s, level="mittel") for s in json.loads((HERE / "stories_mittel.json").read_text(encoding="utf-8"))]
    stories += [dict(s, level="schwer") for s in json.loads((HERE / "stories_schwer.json").read_text(encoding="utf-8"))]
    wb = Workbook()
    ws = wb.active
    ws.title = "Geschichten"
    header_fill = PatternFill("solid", fgColor="22406E")
    for col, (name, width) in enumerate(COLUMNS, start=1):
        cell = ws.cell(row=1, column=col, value=name)
        cell.font = Font(bold=True, color="FFFFFF")
        cell.fill = header_fill
        cell.alignment = Alignment(vertical="center", wrap_text=True)
        ws.column_dimensions[get_column_letter(col)].width = width
    ws.freeze_panes = "D2"
    # Kapitel-Spalte als Text, damit Excel aus "1-2" kein Datum macht (auch in neuen Zeilen).
    ws.column_dimensions[get_column_letter([n for n, _ in COLUMNS].index("Kapitel") + 1)].number_format = "@"

    keywords = json.loads((HERE / "keywords.json").read_text(encoding="utf-8"))
    index = {name: i + 1 for i, (name, _) in enumerate(COLUMNS)}
    wrap = Alignment(wrap_text=True, vertical="top")
    for r, s in enumerate(stories, start=2):
        values = {
            "Nr": r - 1,
            "Stufe": s["level"],
            "Rätseltitel": s["teaser"],
            "Geschichte": s["story"],
            "Buch": s["book"],
            "Kapitel": s["chapters"],
            "Auch richtig": s.get("also", ""),
            "Bibelstelle": s["passage"],
            "Auflösung": s["title"],
            "Zusammenfassung": s["summary"],
            "Stichwörter": keywords.get(s["id"], ""),
        }
        for i, tip in enumerate(s["tips"][:3], start=1):
            values[f"Tipp {i}"] = tip
        for name, value in values.items():
            cell = ws.cell(row=r, column=index[name], value=value)
            cell.alignment = wrap
        # Kapitel als Text, damit Excel aus "1-2" kein Datum macht.
        ws.cell(row=r, column=index["Kapitel"]).number_format = "@"
        ws.row_dimensions[r].height = IMG_H * 0.75 + 6
        for kind, column in (("vorher", "Bild vorher"), ("nachher", "Bild nachher")):
            png = PNG / f"{s['id']}_{kind}.png"
            img = XlImage(io.BytesIO(small_png(png)))
            img.width, img.height = IMG_W, IMG_H
            ws.add_image(img, f"{get_column_letter(index[column])}{r}")

    help_ws = wb.create_sheet("Anleitung")
    help_ws.column_dimensions["A"].width = 120
    for r, (line, bold) in enumerate(HELP, start=1):
        cell = help_ws.cell(row=r, column=1, value=line)
        cell.font = Font(bold=bold, size=13 if bold else 11)
        cell.alignment = Alignment(wrap_text=True)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    wb.save(OUT)
    print(f"{len(stories)} Geschichten -> {OUT} ({OUT.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
