# Bibel Quiz – native Android-App

Native Neufassung der Web-App (Ordner `www/`) mit Kotlin und Jetpack Compose.

## Funktionen
- Endlos-Quiz mit allen mitgelieferten Katalogen; startet direkt im zuletzt genutzten Bereich
- „Fragen auswählen“: Kategorien, Bücher (AT/NT gruppiert), Schwierigkeit, falsche Fragen wiederholen
- Lernspiele „Bücher sortieren“ (Elberfelder und Luther gelten) und „AT oder NT?“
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
