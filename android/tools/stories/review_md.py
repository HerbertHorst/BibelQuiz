"""Schreibt eine Lese- und Prüfliste aller Rätsel-Geschichten mit dem Bibeltext dazu.

Aufruf: python3 review_md.py <GerElb1905.csv> <ziel.md>

Die CSV ist die Elberfelder Übersetzung von 1905 (gemeinfrei) aus
github.com/scrollmapper/bible_databases (formats/csv/GerElb1905.csv).
Sie zählt Kapitel und Verse wie englische Bibeln; wo das von den deutschen
Stellenangaben abweicht, steht die Umrechnung in KJV_RANGES.
"""
import csv
import json
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).parent

BOOKS = {
    "1. Mose": "Genesis", "2. Mose": "Exodus", "3. Mose": "Leviticus", "4. Mose": "Numbers", "5. Mose": "Deuteronomy",
    "Josua": "Joshua", "Richter": "Judges", "Ruth": "Ruth", "1. Samuel": "I Samuel", "2. Samuel": "II Samuel",
    "1. Könige": "I Kings", "2. Könige": "II Kings", "1. Chronik": "I Chronicles", "2. Chronik": "II Chronicles",
    "Esra": "Ezra", "Nehemia": "Nehemiah", "Ester": "Esther", "Jesaja": "Isaiah", "Jeremia": "Jeremiah",
    "Hesekiel": "Ezekiel", "Daniel": "Daniel", "Jona": "Jonah", "Matthäus": "Matthew", "Markus": "Mark",
    "Lukas": "Luke", "Johannes": "John", "Apostelgeschichte": "Acts",
}
# Deutsche Stelle -> Kapitel/Verse in der CSV (englische Zählung).
KJV_RANGES = {
    "Nehemia 4,1-17": [(4, 1, 23)],
    "4. Mose 17,16-28": [(17, 1, 13)],
    "Daniel 4,1-34": [(4, 1, 37)],
}


def load_bible(path):
    verses = {}
    with open(path, encoding="utf-8") as f:
        for row in csv.DictReader(f):
            verses[(row["Book"], int(row["Chapter"]), int(row["Verse"]))] = row["Text"]
    return verses


def ranges(passage):
    """'1. Samuel 17,1-58' -> [(17, 1, 58)], 'Jona 1-2' -> [(1, 1, None), (2, 1, None)]."""
    if passage in KJV_RANGES:
        return KJV_RANGES[passage]
    ref = passage.rsplit(" ", 1)[1]
    if "," in ref:
        chapter, verses = ref.split(",")
        first, _, last = verses.partition("-")
        return [(int(chapter), int(first), int(last or first))]
    first, _, last = ref.partition("-")
    return [(c, 1, None) for c in range(int(first), int(last or first) + 1)]


def bible_text(verses, passage):
    book = BOOKS[re.sub(r" [\d,\-]+$", "", passage)]
    lines = []
    for chapter, first, last in ranges(passage):
        v = first
        while (book, chapter, v) in verses and (last is None or v <= last):
            lines.append(f"[{chapter},{v}] {verses[(book, chapter, v)]}")
            v += 1
    if not lines:
        raise SystemExit(f"Kein Bibeltext für {passage}")
    return " ".join(lines)


def quote(text):
    return "> " + text


def main():
    verses = load_bible(sys.argv[1])
    out = pathlib.Path(sys.argv[2])
    leicht = json.loads((HERE / "stories.json").read_text(encoding="utf-8"))
    mittel = {s["id"]: s for s in json.loads((HERE / "stories_mittel.json").read_text(encoding="utf-8"))}
    schwer = json.loads((HERE / "stories_schwer.json").read_text(encoding="utf-8"))

    md = ["# Rätsel-Geschichten zum Prüfen", "",
          "Zu jeder Geschichte steht der Bibeltext (Elberfelder 1905) zum Abgleichen. "
          "Mittel und Schwer sind dieselben Geschichten, nur unterschiedlich knapp erzählt.", ""]

    md += ["## Mittel und Schwer", ""]
    for i, s in enumerate(schwer, 1):
        m = mittel[s["id"]]
        md += [f"### {i}. {s['title']} ({s['passage']})", "",
               f"**Schwer** – „{s['teaser']}“  ", f"_{s['story']}_  ", "Tipps: " + " · ".join(s["tips"]), "",
               f"**Mittel** – „{m['teaser']}“  ", f"_{m['story']}_  ", "Tipps: " + " · ".join(m["tips"]), "",
               f"**Zusammenfassung:** {s['summary']}", "",
               "**Bibeltext:**", "", quote(bible_text(verses, s["passage"])), "", "---", ""]

    md += ["## Leicht", ""]
    for i, s in enumerate(leicht, 1):
        md += [f"### {i}. {s['title']} ({s['passage']})", "",
               f"„{s['teaser']}“  ", f"_{s['story']}_  ", "Tipps: " + " · ".join(s["tips"]), "",
               f"**Zusammenfassung:** {s['summary']}", "",
               "**Bibeltext:**", "", quote(bible_text(verses, s["passage"])), "", "---", ""]

    out.write_text("\n".join(md), encoding="utf-8")
    print(f"{len(schwer)} + {len(leicht)} Geschichten -> {out} ({out.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
