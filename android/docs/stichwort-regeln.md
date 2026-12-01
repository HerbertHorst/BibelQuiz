# Regeln für das Erraten per Beschreibung

So entscheidet die App bei den Rätsel-Geschichten, ob eine Eingabe ein Stichwort trifft und wann
eine Geschichte erkannt ist. Alles läuft auf dem Handy, ohne Sprachmodell und ohne Internet.
Der Code dazu steht in `app/src/main/java/com/herberthorst/bibelquiz/stories/StoryKeywords.kt`
(`StoryMatcher`) und `StoryGame.kt`.

## Bibelstelle oder Beschreibung?

Nach dem Bestätigen prüft die App zuerst, ob die Eingabe eine Bibelstelle ist:

- Höchstens 3 Wörter und ein bekanntes Buch mit Kapitel („Jona 2“, „1. Mose 11“, „Apg 3“)
  oder ein voller Buchname ohne Kapitel („Jona“, „Rut“). Angefangene Namen ohne Kapitel zählen nicht,
  damit „Jakob“ nicht als Jakobus gilt.
- Alles andere ist eine Beschreibung.

Auch eine Bibelstelle wird zusätzlich gegen die Stichwörter geprüft.

### Teil des Buchs

Steht die Geschichte in einem Buch mit Nummer (1.–5. Mose, 1./2. Samuel, 1./2. Könige, 1./2. Chronik,
1./2. Korinther, 1./2. Thessalonicher, 1./2. Timotheus, 1./2. Petrus, 1.–3. Johannes), deckt schon der
Name ohne Nummer einen Teil auf: „Mose“, „Mose 3“, „2. Mose 3“ (falsche Nummer), „Kön“ oder „Mose“ mitten
in einer Beschreibung zeigt beim Buch „?. Mose“. In einer Beschreibung muss der Name als ganzes Wort
dastehen.

## Wann trifft ein Wort ein Stichwort?

Ein Stichwort hat ein Hauptwort und Umschreibungen in Klammern, z. B. `Turm* (Turmbau, Hochhaus)`.
Es wird grün, wenn eine der Schreibweisen getroffen wird. Besteht eine Umschreibung aus mehreren Wörtern
(„nicht verstehen“), müssen alle diese Wörter irgendwo in der Eingabe vorkommen.

Jedes Wort der Eingabe wird mit jedem Wort der Stichwörter verglichen. Es trifft, wenn eine dieser
Regeln passt (der Reihe nach):

1. **Gleich geschrieben.** Groß/klein und Satzzeichen zählen nicht. ä = ae = a, ö = oe = o,
   ü = ue = u, ß = ss, é/è/ê = e.
2. **Gleicher Wortstamm.** Endungen werden abgeschnitten (deutscher Stemmer CISTEM):
   „Könige“ = „König“, „verwirrt“ = „verwirren“, „Ziegeln“ = „Ziegel“.
   „ge-“ fällt bei Partizipien weg („gebetet“ = „beten“).
3. **Gleicher Klang.** Diese Schreibweisen gelten als gleich: ph = f, th = t, dt = t, ck = k,
   tz = z, qu = kw, x = ks, ie = i, y = i, c am Wortanfang = k, chr am Anfang = kr.
   Doppelte Buchstaben zählen einfach („Golliath“ = „Goliat“, „Filister“ = „Philister“,
   „Zigel“ = „Ziegel“, „Babilon“ = „Babylon“).
4. **Tippfehler.** Der erste Buchstabe muss immer stimmen. Verglichen wird das ganze Wort, nicht der Stamm.
   - Stichwort ab 10 Buchstaben: bis zu 2 Fehler.
   - 7 bis 9 Buchstaben: 1 Fehler.
   - Ein Fehler ist: ein Buchstabe falsch, einer fehlt, einer zu viel oder zwei Nachbarn vertauscht
     („Nebukadnezer“, „zerstreun“, „Schleudr“).
   - 4 bis 6 Buchstaben: nur zwei vertauschte Nachbarbuchstaben („Danile“, „Sprahce“) oder **eine
     danebengetippte Taste** auf der Tastatur (QWERTZ): links/rechts daneben oder schräg darüber/darunter,
     z. B. „Turn“ = „Turm“, „Babwl“ = „Babel“. Zwei Vokale zählen dabei nicht als Nachbarn
     („Josua“ ist nicht „Josia“).
   - Unter 4 Buchstaben: keine Tippfehler.

   Kurze Wörter sind absichtlich strenger, sonst wäre „Namen“ gleich „Naaman“ und „gewann“ gleich „Gewand“.
5. **Zusammengesetzte Wörter.** Das Stichwort steckt in einem längeren Wort:
   - am Anfang: „Turmbau“ trifft „Turm“, „Königin“ trifft „König“. Danach müssen noch mindestens 3 Buchstaben
     folgen (bei Stichwörtern unter 5 Buchstaben mindestens 4), damit „Jonatan“ nicht „Jona“ trifft.
   - am Ende: „Lehmziegel“ trifft „Ziegel“. Davor müssen mindestens 3 Buchstaben stehen, die keine
     Vorsilbe sind (ver-, zer-, ent-, auf-, aus-, ein-, mit-, nach-, vor-, über-, unter- …), damit
     „vergrub“ nicht „Grube“ und „Zeichen“ nicht „Eiche“ trifft.
   - in der Mitte: nur Stichwörter ab 5 Buchstaben, ab dem 4. Buchstaben („Sprachverwirrung“ trifft „verwirr“).
6. **Grundwort.** Ein getipptes Wort ab 5 Buchstaben trifft ein mindestens 4 Buchstaben längeres Stichwort,
   das damit endet: „Leiter“ trifft „Himmelsleiter“.
7. **Getrennt geschrieben.** Zwei aufeinanderfolgende Wörter werden auch zusammen geprüft („Turm bau“ =
   „Turmbau“), aber nur nach Regel 1 bis 3, ohne Tippfehler.

Füllwörter (der, die, und, ein, …) treffen nie etwas.

## Punkte und „Geschichte erkannt“

- Kernwort (mit `*` markiert): 2 Punkte.
- Normales Stichwort: 1 Punkt.
- Allerweltswörter und häufige Namen als Hauptwort (Gott, König, Wasser, Haus, Petrus, David, Mose …):
  werden grün, zählen aber 0 Punkte. Als Umschreibung in Klammern machen sie gar nichts grün.
  So erkennen sich ähnliche Geschichten nicht gegenseitig.
- **Ab 3 Punkten ist die Geschichte erkannt.** Dann löst „Auflösen“ ohne Nachfrage auf und die Geschichte
  zählt als gelöst. Hat eine Geschichte zusammen weniger als 3 Punkte, reichen alle.
- Stichwörter werden erst beim Bestätigen grün und bleiben grün.

## Kontrolle

`BundledKeywordsTest` prüft bei jedem Bauen:

- jede mitgelieferte Geschichte wird an ihrer Zusammenfassung erkannt,
- die Zusammenfassung einer anderen Geschichte erkennt höchstens 1 % der Paare (derzeit 60 von 6480,
  meist verwandte Geschichten wie Josef und der Becher),
- typische Beschreibungen mit und ohne Tippfehler werden erkannt.

## Erkennung nach Bedeutung (Test ab 12.4)

Zusätzlich zu den Stichwörtern kann ein kleines Sprachmodell auf dem Handy die Beschreibung bewerten
(Einstellungen → Rätsel-Geschichten → „Auch nach Bedeutung erkennen (Test)“, standardmäßig an).
Code: `stories/StoryMeaning.kt` (Regeln, Tokenizer), `stories/OnnxEmbedder.kt` (Modellaufruf).

- Modell: multilingual-e5-small (MIT-Lizenz), int8, Wort-Tabelle auf ca. 25.000 deutsche Wortteile gekürzt,
  33 MB in `assets/meaning/`. Läuft mit ONNX Runtime auf der CPU, ohne Internet. Nur 64-Bit-ARM-Handys.
- Jede Geschichte wird als „Titel. Zusammenfassung Stichwörter: alle Stichwörter und Umschreibungen“
  in einen Vektor umgerechnet (einmal beim Öffnen der Rätsel, im Hintergrund), die Beschreibung ebenso.
  Verglichen wird mit allen Geschichten (gleiche Auflösung zählt einmal).
- **Nach Bedeutung erkannt** (zählt wie 3 Punkte), wenn alles gilt:
  - die gesuchte Geschichte ist die ähnlichste von allen,
  - Ähnlichkeit mindestens 0,83 und mindestens 0,015 vor der zweitbesten,
  - mindestens 3 Inhaltswörter (ohne der, die, und, ist, hat …),
  - mindestens 1 Stichwortpunkt ist schon getroffen.
- **Du bist nah dran**: die Geschichte ist unter den 3 ähnlichsten und die Ähnlichkeit ist mindestens 0,82
  (mindestens 2 Inhaltswörter). Das ist nur ein Hinweis, es zählt nicht als erkannt.
- Bibeltext wird nicht verwendet: Im Test (Elberfelder 1905) wurde die Erkennung damit schlechter.

`StoryMeaningModelTest` prüft mit dem echten Modell: Tokenizer wie in Python, 162 Testbeschreibungen
(`src/test/resources/beschreibungen.tsv`): alle 81 normalen und mindestens 62 der 81 umschriebenen werden
(mit Stichwörtern oder Bedeutung) erkannt, keine wird als andere Geschichte erkannt, vage Sätze
(„jemand wird geheilt und lobt gott“) werden nie erkannt.
