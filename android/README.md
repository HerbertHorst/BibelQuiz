# Bibel Quiz – native Android-App

Native Neufassung der Web-App (Ordner `www/`) mit Kotlin und Jetpack Compose.

## Funktionen
- Endlos-Quiz mit allen mitgelieferten Katalogen; startet direkt im zuletzt genutzten Bereich
- „Fragen auswählen“: Kategorien, Bücher (AT/NT gruppiert), Schwierigkeit, falsche Fragen wiederholen
- Lernspiele „Bücher sortieren“ (Elberfelder und Luther gelten) und „AT oder NT?“
- „Rätsel-Geschichten“: Eine kurze, rätselhafte Geschichte wird vorgelesen. Man beschreibt frei, woran man
  denkt („ein Turm, dann versteht keiner mehr den anderen“), passende Stichwörter werden grün, ab 3 Punkten gilt
  die Geschichte als erkannt und lässt sich direkt auflösen. Wer sich sicher ist, tippt Buch und Kapitel ein.
  Stimmt das Buch, wird es schon grün.
  Liegt das Kapitel höchstens 5 daneben, wird gelb aufgelöst („Knapp daneben!“); weiter weg gibt es den
  Hinweis „früher“ oder „später“.
  Welche Schreibweisen und Tippfehler zählen, steht in [docs/stichwort-regeln.md](docs/stichwort-regeln.md). Gestufte Tipps (erst AT/NT, dann Namen/Orte, zuletzt das Buch),
  je Geschichte eine Zeichnung vorher (falsche Fährte) und eine nachher, Auflösung mit Link zu bibleserver.com.
  Zwei Stufen: „Leicht“ (bekannte Geschichten) und „Schwer“ (unbekanntere Stellen, neutrale Titel, Namen erst im letzten Tipp)
- Kataloge importieren (Excel `.xlsx` oder JSON), löschen, Standard wiederherstellen
- Schwierigkeit passt sich pro Frage an (0–10, wie in der Web-App)
- Hell-/Dunkelmodus

Zurück-Geste: aus jedem Bereich ins Menü, im Menü schließt sie die App.

## Bauen
```
cd android
./gradlew assembleRelease      # APK: app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest    # Unit-, UI- und Screenshot-Tests (Screenshots landen in android/screenshots)
```
Signiert wird mit dem Schlüssel aus `BIBELQUIZ_KEYSTORE` (Pfad zur .jks-Datei) und
`BIBELQUIZ_KEYSTORE_PASSWORD`, Alias `bibelquiz`. Ohne diese Variablen nimmt Gradle den Debug-Schlüssel;
so eine APK lässt sich nicht über eine mit dem Release-Schlüssel signierte installieren.

## GitHub-Pipeline
`.github/workflows/android.yml` läuft bei jedem Push auf `main`, der `android/` ändert (und von Hand unter
„Actions → Android → Run workflow“):
1. Neue und geänderte Rätsel-Geschichten in der Excel bekommen Stichwörter (`tools/stories/keywords.py --update`).
   Neu heißt: Spalte „Stichwörter“ leer. Geändert heißt: die Stichwörter waren automatisch erstellt und die
   Geschichte hat sich seitdem geändert. Selbst eingetragene Stichwörter bleiben stehen.
   Die KI ist GitHub Models (kostenlos über das `GITHUB_TOKEN` der Pipeline); mit dem Secret
   `ANTHROPIC_API_KEY` wird stattdessen Claude benutzt.
2. Tests, dann die signierte APK (als Artefakt des Laufs).
3. Die ergänzten Stichwörter werden auf `main` zurück committet.
4. Gibt es für die `versionName` aus `app/build.gradle.kts` noch kein Release, entsteht „BibelQuiz <Version>“
   mit der APK unter „Releases“. Für ein neues Release also nur die Version erhöhen.

Secrets (Repository → Settings → Secrets and variables → Actions):
`BIBELQUIZ_KEYSTORE_BASE64` (die .jks-Datei als Base64) und `BIBELQUIZ_KEYSTORE_PASSWORD`.

Lokal geht der Stichwort-Schritt auch: `GITHUB_TOKEN=… python3 tools/stories/keywords.py app/src/main/assets/stories/raetsel-geschichten.xlsx --update`
(`--check` zeigt nur, was fehlt).

Die mitgelieferten Kataloge liegen in `app/src/main/assets/catalogs/` (gleiches Format wie `www/data/`).

## Rätsel-Geschichten bearbeiten
Die Geschichten liegen als Excel-Datei mit eingebetteten Bildern in
`app/src/main/assets/stories/raetsel-geschichten.xlsx` (Blatt „Anleitung“ erklärt die Spalten).
In der App lässt sich die Datei über das Menü der Rätsel-Geschichten speichern, bearbeiten und wieder laden.

Die mitgelieferte Datei wird aus `tools/stories/` gebaut (Texte in `stories.json`, `stories_mittel.json` und `stories_schwer.json`, Stichwörter in `keywords.json`,
Zeichnungen in `drawings.py` und `drawings_schwer.py`; die Spalte „Stufe“ trennt leicht und schwer):
```
cd tools/stories
python3 drawings.py && python3 drawings_schwer.py   # SVG-Zeichnungen schreiben
node render.js drawings build/png 720 # SVG -> PNG (Playwright)
python3 build_catalog.py              # Excel-Datei bauen (openpyxl, Pillow)
```
