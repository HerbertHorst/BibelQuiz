# Bibel Quiz – native Android-App

Native Neufassung der Web-App (Ordner `www/`) mit Kotlin und Jetpack Compose.

## Funktionen
- Endlos-Quiz mit allen mitgelieferten Katalogen; startet direkt im zuletzt genutzten Bereich
- „Fragen auswählen“: Kategorien, Bücher (AT/NT gruppiert), Schwierigkeit, falsche Fragen wiederholen
- Lernspiele „Bücher sortieren“ (Elberfelder und Luther gelten) und „AT oder NT?“
- „Rätsel-Geschichten“: Eine kurze, rätselhafte Geschichte wird vorgelesen, man tippt Buch und Kapitel ein.
  Stimmt das Buch, wird es schon grün. Gestufte Tipps (erst AT/NT, dann Namen/Orte, zuletzt das Buch),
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
Die Release-APK ist derzeit mit dem Debug-Schlüssel signiert (Test-Build). Für den Play Store
in `app/build.gradle.kts` einen eigenen Signaturschlüssel eintragen.

Die mitgelieferten Kataloge liegen in `app/src/main/assets/catalogs/` (gleiches Format wie `www/data/`).

## Rätsel-Geschichten bearbeiten
Die Geschichten liegen als Excel-Datei mit eingebetteten Bildern in
`app/src/main/assets/stories/raetsel-geschichten.xlsx` (Blatt „Anleitung“ erklärt die Spalten).
In der App lässt sich die Datei über das Menü der Rätsel-Geschichten speichern, bearbeiten und wieder laden.

Die mitgelieferte Datei wird aus `tools/stories/` gebaut (Texte in `stories.json` und `stories_schwer.json`,
Zeichnungen in `drawings.py` und `drawings_schwer.py`; die Spalte „Stufe“ trennt leicht und schwer):
```
cd tools/stories
python3 drawings.py && python3 drawings_schwer.py   # SVG-Zeichnungen schreiben
node render.js drawings build/png 720 # SVG -> PNG (Playwright)
python3 build_catalog.py              # Excel-Datei bauen (openpyxl, Pillow)
```
