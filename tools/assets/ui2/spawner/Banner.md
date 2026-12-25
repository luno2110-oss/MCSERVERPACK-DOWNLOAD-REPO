# Kuby Spawner · Kristallmine

## Umfang

Dieses Dokument beschreibt die drei bestehenden Minenanimationen. Claude.md enthält die Änderungen an den Mob-Grafiken und am Verkauf. Das Paket installiert kein Plugin.

## Vorschau

Vorschau.html offline öffnen und oben „Drop-Filter“ wählen. Der Drop-Filter zeigt die große Mine. Nach etwa zwei Sekunden kommt auf der hinteren Brücke aus dem linken Tunnel eine kleine Lore mit Grubenlicht. In der Bannerlupe ist die Fahrt unter „Fernbrücke“ zu sehen. „Hexe“ führt zur mittleren Variante mit fünf Drops. „Lager“ zeigt den kurzen Ausschnitt mit beiden Balken. Das Auswahlfeld enthält auch die leere Übersicht und den leeren Shop. Die gefüllte Übersicht und der gefüllte Shop haben im Original keine Mine.

Die Schaltflächen über und unter dem Fenster dienen nur der Vorschau. „Animationen“ schaltet direkt auf die statische Originalgrafik. In der Lupe friert „Anhalten“ das aktuelle Bild ein. Es gibt keine Verbindung zu einem Konto oder Server.

## Zuordnung

| Textur in assets | Ordner in fx | Pixel bei GUI 3 | Ansichten der Demo |
| --- | --- | --- | --- |
| mine_90.png | Filter | 1044 × 288 | 69 mit großem Filter oder leerer Ansicht |
| mine_63.png | Hexe | 1044 × 207 | 64 Filterzustände mit fünf Einträgen |
| mine_51.png | Details | 1044 × 171 | 19 Lager- und Filterzustände |

Die Auswahl hängt an der tatsächlich gezeichneten Textur. Der Dateiname beschreibt die Innenhöhe in GUI-Einheiten, die PNG enthält zusätzlich den Rand. Die drei Ausschnitte unterscheiden sich bei Beschnitt und Helligkeit. Keine dieser Texturen strecken. Die Position der Ebene aus dem jeweiligen Layout beibehalten. In fx/manifest.json enthält pages pro Ansicht den Ebenenindex und den Ursprung in physischen Pixeln bei GUI 3. Lokale Spritekoordinaten beziehen sich auf die linke obere Ecke dieser Ebene. Im logischen Raster ist der Skalierungsfaktor 3. Zwischenwerte erst beim Zeichnen runden.

## Wiedergabe

1. Die Referenz ist ui/mine.js mit create(source, ref). Der Aufruf frame(t) gibt ein wiederverwendetes Canvas mit der gesamten textfreien Mine aus. t läuft bei der Standardgeschwindigkeit von 0 bis unter 16 Sekunden. Der Faktor 0,65 ist darin schon enthalten. Bei unterschiedlichen Bildraten die Zeit aus einer monotonen Uhr nehmen. Beim Umschalten zwischen Filtern die Phase erhalten.
2. Pro Bild die Mine unter Schrift, Balken und Klickflächen einsetzen. Der unveränderte äußere Rand misst 17 Pixel. In der Vorschau wird lediglich das Innere ausgetauscht und danach werden die darüberliegenden Ebenen zurückgezeichnet. Beim Schließen oder Ausblenden der Seite die Berechnung anhalten.
3. Der vollständige Ablauf umfasst Wasser, die kleine Lore auf der Fernbrücke, Tropfen, Pendel, Fackel, Licht auf Stein und Schienen, Funken, Staub und nacheinander aufleuchtende Kristallfacetten. Die vordere Lore bleibt geparkt. Im kompakten Lager bleibt die linke Fläche für die Werte ruhig.
4. Zum Übernehmen entweder vollständige Bilder ausgeben oder das Motiv aus Einzelteilen aufbauen. Beim vollständigen Bild keine weiteren Effekte darüberlegen. Beim Aufbau aus Teilen die bereinigte base.png im jeweiligen fx-Ordner verwenden. Die statische Mine hat bereits eine Flamme und Laternen. Sie dient als Rückfallbild bei deaktivierter Animation.
5. Die 25 Spritebögen liefern Flamme, pendelnde Laternen und Reflexe separat. Die übrigen Effekte und die Helligkeitsänderungen werden in ui/mine.js berechnet. Das Manifest enthält Platzierung, Reihenfolge, Dauer und Startzeit. Frames zeilenweise ab links oben lesen. Spalte ist Frameindex modulo cols, Zeile ist ganzzahliger Quotient. Nur frames Bilder sind gültig. Ein Durchlauf beginnt bei startMs. Bei loop die lokale Zeit modulo periodMs nehmen, sonst nur im angegebenen Zeitfenster zeichnen. Der Index ist der abgerundete Wert aus lokaler Zeit in Sekunden mal fps. source-over nutzt den Alphakanal. Bei lighter nur das Licht addieren, Schwarz trägt nichts bei. Für getrennte Sprites den Ausschnitt ohne Nachbarpixel abtasten.
6. Das Material ist für den vorhandenen Renderer aufzubereiten. Die Spritebögen sind keine direkt installierbaren Minecraft-Animationen. Vor der Übernahme in den Client prüfen, welche Bildrate und welcher Speicherbedarf im verwendeten Dialogsystem tragbar sind. Für ein niedriges Zeitbudget die Ausgabefrequenz reduzieren und die Laufzeit beibehalten. Keine Dialoge pro Frame neu öffnen.

## Werkzeuge

Alle Befehle im entpackten Hauptordner ausführen. Für die fertige HTML genügen Browser und Datei. Der Neubau braucht Node.js. Die Tests und der Export benutzen Playwright mit Chromium oder Edge. Für die Atlasprüfung und den Export der Bögen wird außerdem sharp benötigt.

- `node ui/build.cjs Test.html` erstellt die Vorschau aus dem mitgelieferten Quellstand.
- `node ui/check.cjs` prüft Bögen, Positionen, Bewegung, Schleifenübergang, Rahmen, Deckung, Navigation und schmale Ansicht.
- `node ui/frames.cjs Filter Einzelbilder 60 360 2` rendert zwei vollständige PNGs der großen Mine ab Sekunde sechs. Statt Filter funktionieren auch Hexe und Details. Ohne die letzten beiden Zahlen wird ein ganzer Zyklus ausgegeben. Ein leeres Zielverzeichnis nutzen. Bei 60 Hz entstehen pro Motiv 960 PNGs.
- `node ui/export.cjs NeueBoegen 20` erzeugt die Einzelteile mit 20 Bildern pro Sekunde neu. 30 und 60 sind ebenfalls vorgesehen.
- `java Check.java` prüft die statischen Vergleichsbilder und Klickflächen. Die bisherigen Hinweise zur Einbindung stehen in Claude.md.

## Abnahme

Abgleich.json enthält die Prüfergebnisse der aktuellen Version. Alle 168 Ansichten wurden im Browser gezeichnet. Sieben repräsentative Ansichten wurden auf Bewegung und korrekte Überlagerung geprüft. Die Abnahme in Minecraft steht aus. Im Client GUI 2, 3, 4 und Auto, leere Lager, Filterwechsel und lesbare Lagerwerte testen. Die ersten und letzten Bilder eines Zyklus sind benachbarte Zeitpunkte. Kein doppeltes Schlussbild anhängen.
