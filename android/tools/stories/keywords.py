"""Ergänzt die Spalte „Stichwörter“ der Rätsel-Geschichten-Excel per KI.

Läuft in der GitHub-Pipeline vor dem Bauen der APK, geht aber auch lokal:

  python3 keywords.py ../../app/src/main/assets/stories/raetsel-geschichten.xlsx --check
  python3 keywords.py ../../app/src/main/assets/stories/raetsel-geschichten.xlsx --update

Neue Stichwörter bekommt eine Geschichte, wenn
  * ihre Spalte „Stichwörter“ leer ist, oder
  * die Stichwörter automatisch erstellt wurden und sich die Geschichte seitdem geändert hat.
Selbst eingetragene oder nachbearbeitete Stichwörter bleiben immer stehen. Welche Stichwörter
automatisch sind, steht in keywords-state.json (Prüfsumme der Stichwörter -> Prüfsummen der Geschichten,
mehrere, wenn dieselbe Geschichte in zwei Stufen vorkommt).

KI: mit ANTHROPIC_API_KEY die Claude-API, sonst GitHub Models mit GITHUB_TOKEN (in GitHub
Actions kostenlos mit Tageslimit). Modell änderbar über KEYWORDS_MODEL.

Die Excel-Datei wird nur an den Stichwort-Zellen verändert (Bilder, Formate und alles andere
bleiben unverändert), daher ohne openpyxl, das Bilder beim Speichern verlieren kann.
"""
import argparse
import hashlib
import json
import os
import pathlib
import re
import sys
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from xml.sax.saxutils import escape

HERE = pathlib.Path(__file__).parent
STATE = HERE / "keywords-state.json"
NS = {"m": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}
REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
KEYWORD_HEADER = "Stichwörter"
KEYWORD_NAMES = {"stichwörter", "stichworte", "stichwort", "keywords", "schlüsselwörter", "suchwörter"}
CONTENT_COLUMNS = ["Rätseltitel", "Geschichte", "Buch", "Kapitel", "Auflösung", "Zusammenfassung"]
BATCH = 8


# --- Excel lesen und gezielt schreiben ----------------------------------------------------------

def col_index(letters: str) -> int:
    n = 0
    for ch in letters:
        n = n * 26 + ord(ch.upper()) - 64
    return n - 1


def col_letters(index: int) -> str:
    s = ""
    index += 1
    while index:
        index, rem = divmod(index - 1, 26)
        s = chr(65 + rem) + s
    return s


class Workbook:
    def __init__(self, path: pathlib.Path):
        self.path = path
        with zipfile.ZipFile(path) as z:
            self.infos = z.infolist()
            self.files = {i.filename: z.read(i.filename) for i in self.infos}
        self.sheet_path = self._find_sheet()
        self.xml = self.files[self.sheet_path].decode("utf-8")
        self.shared = self._shared_strings()
        self.rows = self._read_rows()
        self.header = {text.strip(): col for col, text in self.rows.get(1, {}).items() if text.strip()}

    def _find_sheet(self) -> str:
        wb = ET.fromstring(self.files["xl/workbook.xml"])
        rels = ET.fromstring(self.files["xl/_rels/workbook.xml.rels"])
        targets = {r.get("Id"): r.get("Target") for r in rels}
        sheets = [(s.get("name"), targets[s.get(f"{{{REL_NS}}}id")]) for s in wb.iter(f"{{{NS['m']}}}sheet")]
        sheets.sort(key=lambda s: 0 if s[0].strip().lower() == "geschichten" else 1)
        target = sheets[0][1]
        return target.lstrip("/") if target.startswith("/") else "xl/" + target

    def _shared_strings(self) -> list:
        data = self.files.get("xl/sharedStrings.xml")
        if not data:
            return []
        root = ET.fromstring(data)
        return ["".join(t.text or "" for t in si.iter(f"{{{NS['m']}}}t")) for si in root.findall("m:si", NS)]

    def _read_rows(self) -> dict:
        root = ET.fromstring(self.xml)
        rows = {}
        for row in root.iter(f"{{{NS['m']}}}row"):
            r = int(row.get("r"))
            cells = {}
            for c in row.findall("m:c", NS):
                letters = re.match(r"[A-Z]+", c.get("r")).group(0)
                t = c.get("t")
                if t == "s":
                    v = c.find("m:v", NS)
                    text = self.shared[int(v.text)] if v is not None and v.text else ""
                elif t == "inlineStr":
                    text = "".join(x.text or "" for x in c.iter(f"{{{NS['m']}}}t"))
                else:
                    v = c.find("m:v", NS)
                    text = v.text if v is not None and v.text else ""
                    if text.endswith(".0"):
                        text = text[:-2]
                cells[col_index(letters)] = text
            rows[r] = cells
        return rows

    def keyword_column(self) -> int:
        for name, col in self.header.items():
            if name.lower().replace(" ", "") in KEYWORD_NAMES:
                return col
        col = max(self.header.values()) + 1
        self.set_cell(1, col, KEYWORD_HEADER, style_from=max(self.header.values()))
        self.header[KEYWORD_HEADER] = col
        self._ensure_col_width(col, 48)
        return col

    def stories(self):
        """(Zeilennummer, Spaltenname -> Text) für jede Zeile mit Geschichte."""
        names = {col: name for name, col in self.header.items()}
        for r in sorted(self.rows):
            if r == 1:
                continue
            values = {names[c]: v for c, v in self.rows[r].items() if c in names}
            if values.get("Geschichte", "").strip():
                yield r, values

    def set_cell(self, r: int, col: int, text: str, style_from: int | None = None):
        ref = f"{col_letters(col)}{r}"
        p = self._prefix()
        row_re = re.compile(rf'<{p}row\b[^>]*\br="{r}"[^>]*?(/>|>(.*?)</{p}row>)', re.S)
        m = row_re.search(self.xml)
        if m is None:
            raise ValueError(f"Zeile {r} nicht gefunden")
        body = m.group(2) or ""
        cell_re = re.compile(rf'<{p}c\b[^>]*\br="([A-Z]+){r}"[^>]*?(?:/>|>.*?</{p}c>)', re.S)
        cells = [(col_index(c.group(1)), c) for c in cell_re.finditer(body)]
        style = ""
        source = next((c for i, c in cells if i == (style_from if style_from is not None else col)), None)
        if source is None and style_from is None:
            source = next((c for i, c in reversed(cells) if i < col), None)
        if source is not None:
            s = re.search(r'\bs="(\d+)"', source.group(0))
            style = f' s="{s.group(1)}"' if s else ""
        value = escape(text)
        new = f'<{p}c r="{ref}" t="inlineStr"{style}><{p}is><{p}t xml:space="preserve">{value}</{p}t></{p}is></{p}c>'
        existing = next((c for i, c in cells if i == col), None)
        if existing is not None:
            body = body[:existing.start()] + new + body[existing.end():]
        else:
            after = next((c for i, c in cells if i > col), None)
            at = after.start() if after is not None else len(body)
            body = body[:at] + new + body[at:]
        open_tag = m.group(0)[: m.group(0).index(">") + 1]
        if open_tag.endswith("/>"):
            open_tag = open_tag[:-2] + ">"
        open_tag = re.sub(r'\sspans="[^"]*"', "", open_tag)
        self.xml = self.xml[: m.start()] + open_tag + body + f"</{p}row>" + self.xml[m.end():]
        self.rows.setdefault(r, {})[col] = text
        self._ensure_dimension(col)

    def _prefix(self) -> str:
        m = re.search(r"<(\w+:)?sheetData\b", self.xml)
        return m.group(1) or "" if m else ""

    def _ensure_dimension(self, col: int):
        m = re.search(r'<(\w+:)?dimension ref="([A-Z]+)(\d+):([A-Z]+)(\d+)"', self.xml)
        if m and col_index(m.group(4)) < col:
            new = f'{m.group(2)}{m.group(3)}:{col_letters(col)}{m.group(5)}'
            self.xml = self.xml[: m.start(2)] + new + self.xml[m.end(5):]

    def _ensure_col_width(self, col: int, width: int):
        p = self._prefix()
        tag = f'<{p}col min="{col + 1}" max="{col + 1}" width="{width}" customWidth="1"/>'
        if re.search(rf"<{p}cols>", self.xml):
            self.xml = self.xml.replace(f"</{p}cols>", tag + f"</{p}cols>", 1)
        else:
            self.xml = self.xml.replace(f"<{p}sheetData", f"<{p}cols>{tag}</{p}cols><{p}sheetData", 1)

    def save(self):
        self.files[self.sheet_path] = self.xml.encode("utf-8")
        tmp = self.path.with_suffix(".tmp.xlsx")
        with zipfile.ZipFile(tmp, "w") as z:
            for info in self.infos:
                z.writestr(info, self.files[info.filename], compress_type=info.compress_type)
        tmp.replace(self.path)


# --- Was braucht neue Stichwörter? --------------------------------------------------------------

def digest(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()[:16]


def normalize_keywords(text: str) -> str:
    return "\n".join(line.strip() for line in text.replace(";", "\n").splitlines() if line.strip())


def content_hash(values: dict) -> str:
    tips = [v for k, v in sorted(values.items()) if k.lower().startswith("tipp")]
    parts = [values.get(c, "").strip() for c in CONTENT_COLUMNS] + [t.strip() for t in tips]
    return digest("␟".join(parts))


def load_state() -> dict:
    if STATE.exists():
        return json.loads(STATE.read_text(encoding="utf-8"))
    return {"auto": {}}


def save_state(state: dict):
    state["auto"] = {k: sorted(set(v)) for k, v in sorted(state["auto"].items())}
    STATE.write_text(json.dumps(state, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def todo(wb: Workbook, state: dict):
    """Zeilen, die (neue) Stichwörter brauchen: (Zeile, Werte, Grund)."""
    col = wb.keyword_column()
    name = next(n for n, c in wb.header.items() if c == col)
    for r, values in wb.stories():
        current = normalize_keywords(values.get(name, ""))
        if not current:
            yield r, values, "keine Stichwörter"
            continue
        known = state["auto"].get(digest(current))
        if known is not None and content_hash(values) not in known:
            yield r, values, "Geschichte geändert"


# --- KI -----------------------------------------------------------------------------------------

PROMPT = """Du schreibst Stichwörter für ein Bibel-Rätselspiel auf Deutsch. Die Spieler lesen eine rätselhafte
Kurzgeschichte und beschreiben in eigenen Worten, welche biblische Geschichte gemeint ist. Jedes Stichwort,
das sie treffen, wird grün. Die App erkennt schon Beugungen, Tippfehler und zusammengesetzte Wörter,
du musst also keine Formen wie Plural oder Fälle aufzählen.

Regeln:
- 6 bis 8 Stichwörter pro Geschichte, je eines pro Zeile.
- Format: Wort (Umschreibung, Umschreibung, ...). Ein Stern direkt hinter dem Wort macht es zum Kernwort.
- 1 bis 3 Kernwörter: das, woran man die Geschichte sofort erkennt (seltene Namen, besondere Dinge, Orte).
  Häufige Namen wie David, Mose, Petrus, Paulus, Elia sind keine Kernwörter.
- Umschreibungen: Wörter, die ein Spieler stattdessen tippen würde, Alltagswörter, andere Schreibweisen
  der Namen aus Luther, Elberfelder und Einheitsübersetzung (z. B. Goliath, Goliat).
- Keine allgemeinen Wörter wie Gott, Herr, Jesus, Mann, Frau, Volk, Israel als Stichwort.
- Nur was wirklich in der Bibelstelle vorkommt.

Beispiel für „Der Turmbau zu Babel“ (1. Mose 11):
Turm* (Turmbau, Hochhaus, Wolkenkratzer, Bauwerk)
Babel* (Babylon)
Sprache (Sprachen, sprechen, Sprachverwirrung, verstehen)
verwirren (durcheinander, Verwirrung)
Ziegel (Backstein, Lehm, Mörtel, Asphalt)
zerstreuen (verstreut, Himmelsrichtungen, zogen weg)

Antworte nur mit einem JSON-Array, ein Objekt pro Geschichte: [{"nr": <Nr>, "stichwoerter": "<Zeilen mit \\n>"}]

Geschichten:
"""


def describe(nr: int, values: dict) -> str:
    tips = [v for k, v in sorted(values.items()) if k.lower().startswith("tipp") and v.strip()]
    lines = [f"Nr {nr}: {values.get('Auflösung', '')} ({values.get('Bibelstelle') or values.get('Buch', '') + ' ' + values.get('Kapitel', '')})"]
    lines.append(f"  Rätseltext: {values.get('Geschichte', '')}")
    if tips:
        lines.append(f"  Tipps: {' | '.join(tips)}")
    lines.append(f"  Zusammenfassung: {values.get('Zusammenfassung', '')}")
    return "\n".join(lines)


def ask_claude(prompt: str) -> str:
    import anthropic

    client = anthropic.Anthropic()
    response = client.beta.messages.create(
        model=os.environ.get("KEYWORDS_MODEL", "claude-opus-5-5"),
        max_tokens=16000,
        output_config={"effort": "medium"},
        betas=["server-side-fallback-2026-07-01"],
        fallbacks="default",
        messages=[{"role": "user", "content": prompt}],
    )
    if response.stop_reason == "refusal":
        raise RuntimeError("Claude hat die Anfrage abgelehnt.")
    return "".join(b.text for b in response.content if b.type == "text")


def ask_github_models(prompt: str) -> str:
    body = json.dumps({
        "model": os.environ.get("KEYWORDS_MODEL", "openai/gpt-4.1"),
        "messages": [{"role": "user", "content": prompt}],
        "temperature": 0.2,
    }).encode("utf-8")
    request = urllib.request.Request(
        "https://models.github.ai/inference/chat/completions",
        data=body,
        headers={
            "Authorization": f"Bearer {os.environ['GITHUB_TOKEN']}",
            "Content-Type": "application/json",
            "Accept": "application/json",
        },
    )
    with urllib.request.urlopen(request, timeout=300) as response:
        data = json.loads(response.read())
    return data["choices"][0]["message"]["content"]


def generate(items: list) -> dict:
    """Zeile -> Stichwort-Text, für [(Zeile, Werte)]."""
    if os.environ.get("ANTHROPIC_API_KEY"):
        ask, name = ask_claude, "Claude"
    elif os.environ.get("GITHUB_TOKEN"):
        ask, name = ask_github_models, "GitHub Models"
    else:
        raise SystemExit("Weder ANTHROPIC_API_KEY noch GITHUB_TOKEN gesetzt.")
    result = {}
    for start in range(0, len(items), BATCH):
        chunk = items[start:start + BATCH]
        prompt = PROMPT + "\n\n".join(describe(r, v) for r, v in chunk)
        print(f"{name}: Stichwörter für {len(chunk)} Geschichte(n) ...", flush=True)
        answer = ask(prompt)
        match = re.search(r"\[.*\]", answer, re.S)
        if not match:
            raise RuntimeError(f"Keine JSON-Antwort: {answer[:300]}")
        for entry in json.loads(match.group(0)):
            text = normalize_keywords(str(entry.get("stichwoerter", "")))
            r = int(entry.get("nr", 0))
            if text and r in dict(chunk):
                result[r] = text
    return result


# --- Ablauf -------------------------------------------------------------------------------------

def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("xlsx", type=pathlib.Path)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--check", action="store_true", help="nur anzeigen, was neue Stichwörter braucht")
    mode.add_argument("--update", action="store_true", help="fehlende Stichwörter per KI ergänzen")
    mode.add_argument("--mark-auto", action="store_true", help="alle jetzigen Stichwörter als automatisch merken")
    args = parser.parse_args()

    wb = Workbook(args.xlsx)
    state = load_state()
    col = wb.keyword_column()

    if args.mark_auto:
        for r, values in wb.stories():
            text = normalize_keywords(wb.rows.get(r, {}).get(col, ""))
            if text:
                state["auto"].setdefault(digest(text), []).append(content_hash(values))
        save_state(state)
        print(f"{len(state['auto'])} Stichwort-Listen als automatisch gemerkt.")
        return

    items = list(todo(wb, state))
    for r, values, reason in items:
        print(f"Zeile {r}: {values.get('Auflösung') or values.get('Geschichte', '')[:40]} – {reason}")
    if not items:
        print("Alle Geschichten haben aktuelle Stichwörter.")
        return
    if args.check:
        return

    generated = generate([(r, v) for r, v, _ in items])
    values_by_row = {r: v for r, v, _ in items}
    for r, text in generated.items():
        wb.set_cell(r, col, text)
        state["auto"].setdefault(digest(text), []).append(content_hash(values_by_row[r]))
    missing = [r for r, _, _ in items if r not in generated]
    if generated:
        wb.save()
        save_state(state)
    print(f"{len(generated)} Geschichte(n) mit neuen Stichwörtern.")
    if missing:
        print(f"Keine Antwort für Zeile(n) {missing}.", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
