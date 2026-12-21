# Kuby UI 2.0 · Härtetest für /menu

## Auftrag an Claude

Integriere das Hauptmenü des SMP als eigenen Testzweig auf Basis des aktuellen UI2-Piloten mit den korrigierten Goldecken und dem goldenen Scrollbalken. Starte mit dem echten Projektstand. Lass main, latest und den Live-Server unverändert. Dieses Archiv enthält die Gestaltungsreferenz, Bauteile und Prüfwerkzeuge. Es ist kein installierbares Plugin. Es braucht keinen fremden Stand „1.5“.

Die drei Ansichten verwenden die Inhalte der gelieferten SMP-Screenshots und das Fünf-Spalten-Raster des ursprünglichen Entwurfs. Der aktuelle Code nutzt vier Spalten mit bis zu zwölf Kacheln. Für den Test gelten maximal zehn sichtbare Kacheln pro Seite. Falls das echte Menü inzwischen andere Einträge hat, erhalte sie und verwende die folgenden Testdaten nur in einer isolierten Testansicht.

## Einstieg

1. ZIP ganz entpacken und `Vorschau.html` lokal öffnen. Reiter und Seiten wechseln per Mausklick. „Klickflächen“ blendet die vorgesehenen Flächen ein. Die übrigen Einträge zeigen die zugehörige Aktion im unteren Rand. Das X schließt die Vorschau. „Heller Rand“ macht die Transparenz außen sichtbar.
2. Im entpackten Ordner mit einem JDK ab 21 `java Check.java` ausführen. Die Prüfung baut alle acht Ansichten aus den Einzelteilen neu zusammen. Sie vergleicht jeden Bildpunkt, prüft die Symmetrie und Transparenz der Ecken, die festen Bereiche und die 157 Klickrechtecke über alle Ansichten. Ein absichtlich um einen Pixel versetzter Juwel muss erkannt werden.
3. Zum Einbau `assets/`, `font/` und `layouts/` verwenden. Die vollständigen Bilder in `refs/` dienen ausschließlich dem Vergleich. Alle Kontostände, Spielerinformationen, Reiter, Hinweise, Seiten und Einträge bleiben dynamisch. In der Vorschau gibt es keine Spielverbindung.

## Testzustände

Die Ausgangswerte lauten JustKuby, SMP, 1.987.906.976 Coins und 912 Juwelen. Nur das Glücksrad hat einen Hinweis.

| Datei in refs | Erwartetes Ergebnis |
| --- | --- |
| SMP.png | 9 Kacheln in Reihen zu 5 und 4. Hinweis am inaktiven Reiter Alltag. |
| Alltag.png | 10 Kacheln in zwei Reihen zu 5. Hinweis auf dem Glücksrad. |
| Fortschritt.png | 7 Kacheln in Reihen zu 4 und 3. Hinweis am inaktiven Reiter Alltag. |
| Alltag-Null.png | Beide Guthaben stehen auf 0. Die Symbolpositionen bleiben gleich. |
| Alltag-Lang.png | JustKuby_0123456, 9.999.999.999 Coins und 1.234.567 Juwelen. |
| Alltag-OhneHinweis.png | Nur das Ausrufezeichen am Glücksrad entfällt. |
| Alltag-11-Seite1.png | 11 Einträge im Reiter, 10 auf Seite 1. Nur der Pfeil nach rechts ist aktiv. |
| Alltag-11-Seite2.png | Der zusätzliche Eintrag „Test 11“ hat für diesen Test ein Pokalsymbol. Rückweg auf Seite 1. |

Das Testelement gehört nur in den Testdatensatz. Beim Vergleich müssen Sprache, Daten, aktive Seite und Hinweiszustand übereinstimmen. Nutze anschließend die echten Kontostände und Einträge.

## Umsetzung

- Das Panel misst 360 × 288 GUI-Einheiten. Die Quelldateien verwenden die dreifache Dichte. Bei GUI 3 entspricht das 1080 × 864 Bildpunkten. Der Ursprung liegt links oben im Panel. Die Dialogelemente des Clients liegen außerhalb.
- Jede `layouts/<Ansicht>.tsv` listet die Ebenen von hinten nach vorn. Die vier Spalten x, y, w, h verwenden GUI-Einheiten. Für PNG gilt die linke obere Ecke einschließlich transparenter Ränder und Schatten. Das Bild liegt unter `assets/<asset_or_face>.png`. Die echten Klickflächen stehen separat in `layouts/<Ansicht>-hits.tsv`. Intervallgrenzen rechts und unten sind exklusiv.
- Bei Text ist y die Oberkante der Zeichenzelle. Bei Aufruf von `Aurora.place` die Steighöhe `Face.asc` einmal zu y addieren und x als linksbündige Startposition verwenden. Bei direktem `auroraLabel` y unverändert nutzen. Die Farbe multipliziert die RGB-Kanäle der Schrift. Das Leerzeichen hat 4 GUI-Einheiten Vorschub.
- `font/metrics.tsv` und die acht Schriftatlanten dokumentieren die lokal geprüfte Aurora-Schrift. Ordinalfolge TITLE, FEATURE, STRONG, REGULAR, COMPACT, SMALL, FIGURE, LABEL. Die Schrift des Testservers hat dieselben Maße. Vorhandene Provider wiederverwenden. Vor einer Erweiterung freie Zeichenbereiche ermitteln. Die Grafiken der Belohnungsseite in Ruhe lassen.
- Den festen Haupttitel je nach Sprache aus den beiden `titel_de_*` oder `titel_en_*`-Hälften zusammensetzen. Für andere Übersetzungen den lokalisierten Text über die vorhandene Schrift darstellen. Die übrigen Texte richten sich nach dem Spieler und der Sprache. Der deutsche Vergleich ist der verbindliche Bildtest. Ergänzend englische Bezeichnungen auf Lesbarkeit prüfen.
- `rahmen.png` hat 6 × 8 Zellen zu 180 × 108 physischen Pixeln, wie der Hintergrund der Belohnungsseite. Die Außenstufen sind transparent, 240 Pixel pro Ecke. Nicht auf Schwarz reduzieren. Für große Sprites wie die Reiterleiste beim Packbau mehrere gleich große Abschnitte mit maximal 256 physischen Pixeln pro Glyphenzelle wählen. Offsets und tatsächlichen Vorschub der Glyphen beachten, einschließlich leerer Ränder. Keinen eingebauten Minecraft-Textschatten auf die Bilder legen.
- Die Ursprünge von `gold.png` und `juwelen.png` liegen fest bei (229, 11) und (232, 30). Die Beträge enden beide bei x = 321. Für die Textbreite stehen 74 GUI-Einheiten bereit. Bei längeren Zahlen auf COMPACT, dann SMALL und bei Bedarf auf eine kompakte Zahl mit vollständigem Betrag im Tooltip wechseln.
- Für den Reiterinhalt die dynamischen Listen aus `MainScreen.View` samt Berechtigungen, Modus, Reihenfolge, Tooltips und Callbacks erhalten. Texte und Grafiken an den stabilen Eintrag binden. Die Dateien in `layouts/` enthalten exemplarische Aktionsnamen. Sie sind keine Konsolenbefehle. Bei unbekannten Erweiterungen vorhandenes Sprite oder Icon als Rückfall verwenden. Die anderen Modi behalten bis zu eigener Gestaltung ihr bisheriges Layout.
- Bestehendes Verhalten für leere Reiter, gespeicherte Auswahl und Seitenwechsel erhalten. Für dieses Raster die Anzahl der Seiten und den Ausschnitt gemeinsam mit einer Seitengröße von 10 berechnen. Beim Wechsel auf einen anderen Reiter bei Seite 1 starten. Bei verkürzten Listen auf eine gültige Seite begrenzen. Auch 0, 1, 5, 6, 10, 11 und 12 Einträge prüfen. Für den Test die bestehende Zuordnung des Glücksrads zum SMP-Alltag beibehalten.
- Pro Seite stehen bis zu fünf Karten in einer Reihe. Bei bis zu fünf Einträgen genügt eine Reihe, darüber wird möglichst gleichmäßig auf zwei Reihen verteilt. Die obere Reihe erhält den zusätzlichen Eintrag bei ungerader Anzahl. Für eine Reihe mit n Karten beträgt der erste sichtbare x-Wert `9 + floor((5 - n) * 69 / 2)`. Jede weitere Karte rückt um 69 weiter. Klickfläche 66 × 63 bei y = 108 oder 180. Die Schatten haben je 3 GUI-Einheiten zusätzlichen Rand.
- Beim inaktiven Reiter zeigt ein einziger roter Hinweis an, dass mindestens ein Eintrag im Reiter einen Hinweis hat. Im geöffneten Reiter erscheint der Hinweis direkt an der jeweiligen Kachel. Keine zusätzlichen Klickziele auf dem Symbol.
- Der Helfer `auroraHit` der Belohnungsseite legt zwei Textzeilen an. Für diese Seite brauchen die 27 bzw. 63 GUI-Einheiten hohen Ziele drei bzw. sieben Zeilen im Abstand von neun. Pro Ziel nur eine Aktion registrieren. Die Aktion muss auch beim Klick auf das Symbol und auf den Text greifen.

## Vergleich im Minecraft-Client

Im echten Client 1.21.11 die acht deutschen Zustände mit GUI 3 bei 1920 × 1080 als unveränderte PNG aufnehmen. Den Mauszeiger außerhalb des Menüs parken. Im entpackten Verzeichnis zum Beispiel diesen Befehl ausführen.

```text
java Check.java Alltag client.png diff-alltag.png
```

Der Name entspricht dem Referenzbild ohne Dateiendung. Das Werkzeug erwartet ein vollständig sichtbares Panel bei GUI 3. Es nimmt die horizontale Bildmitte und sucht vertikal nach den vier Beschlägen. Alternativ lässt sich die linke obere Ecke explizit angeben. Zum Test einer festen Position dieselben Koordinaten für alle Reiter verwenden. Das folgende Beispiel setzt die Farbtoleranz je Kanal auf 4.

```text
java Check.java Alltag client.png diff-2.png 420 111 4
```

Das Differenzbild markiert Abweichungen in Pink. Eine vorhandene Ausgabedatei wird geschützt. Bei mindestens einer Abweichung liefert der Vergleich Exitcode 1. Bereits minimale Verschiebungen prüfen, selbst bei sehr hohen Prozentwerten. Bei einem fehlenden Hinweis können immer noch über 99,8 % der Bildpunkte stimmen. Die freien Ecken zeigen im Spiel die Welt und werden beim Screenshotvergleich ausgelassen. Diese vier Ecken separat vor hellen und dunklen Hintergründen prüfen. Die lokale Prüfung der Referenzen kontrolliert den Alphakanal exakt.

## Was zur Abnahme gehört

- Drei Reiter mehrfach mit echten Mausklicks wechseln. Außenrahmen, Kopf, Währungssymbole, Schnellzugriff und Fußleiste müssen an identischen Stellen bleiben. Bei jedem Wechsel die x- und y-Koordinaten des Panels protokollieren.
- Alle 26 Kachelziele im SMP, Schnellzugriffe, Fußleiste, X und Pager auf der Testinstanz prüfen. Auch Randbereiche, Lücken und den Zustand nach dem Scrollen testen. Keine echte Auszahlung, Käufe oder produktiven Aktionen für den Test auslösen.
- GUI 2, 3, 4 und Auto bei Full HD sowie GUI 4 bei 2560 × 1440 ansehen. Für GUI 4 und Auto bei Full HD die Erreichbarkeit der unteren Reihe und der Fußleiste durch Scrollen prüfen. Beim Pilot war der sichtbare Bereich dafür zu klein. Den goldenen Scrollbalken kontrollieren.
- Bitte Test-Commit, passende Pack-Version, Screenshots, Differenzbilder, Klickprotokoll, Selbsttest und offene Abweichungen zurückgeben. Die Freigabe für den Live-Stand erfolgt separat.
