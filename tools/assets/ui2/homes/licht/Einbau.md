# /homes · Abend am See

Entwurf für alle Modi auf Basis der übergebenen Pack-Dateien und der sechs Referenzansichten vom 31.12.2026 (Steckbrief bc705a48). Layout, Übersetzungen, Klickflächen und die ursprünglichen PNGs bleiben erhalten. Nur die drei Quellen homes, meer und ui_xp bekommen Bewegung. Rahmen, Tasten, Karten und Löschdialog behalten ihre bisherige Darstellung.

## Einzelbilder

Bewegung.json enthält unter icons die 13 Motive. Der Schlüssel ist der Ordnername unter icons, source der Dateistamm in homes/pack. Mehrere Motive derselben Quelle gemeinsam anwenden. Die Rechtecke überschneiden sich nicht. Alle Koordinaten zählen lokale Texturpixel bei dreifacher Dichte ab links oben. Die Position der Flasche aus dem Layout übernehmen, da sie vom Text abhängt.

1. Lokale Zeit mit floorMod(Welttick + offset, Summe der Dauern) bestimmen. playlist von vorne lesen. Pro Paar [Bildnummer, Dauer] die Dauer in Ticks abziehen, bis die Restzeit kleiner als die nächste Dauer ist. Dann gilt diese Bildnummer. Ein Tick entspricht 50 ms. Uhr beim Seitenwechsel weiterlaufen lassen.
2. Im Bereich x ≤ u < x+w und y ≤ v < y+h ausschließlich icons/<Motiv>/<Nummer>.png bei (u−x,v−y) lesen. Die Nummer hat mindestens zwei Stellen, z. B. 00 oder 09. Nächsten Texel ohne Glättung nehmen. Auch transparente Werte ersetzen den ursprünglichen Texel vollständig. Erst danach Alpha unter 0,1 verwerfen. Für den Rauch am Kopf muss hinter leeren Stellen wieder der Rahmen erscheinen.
3. Rauch läuft 200 Ticks, Fenster und Laternen 160, Blasen 200 einschließlich Ruhephase. Die erste und letzte 00 bilden zusammen die normale Standzeit am Übergang. Insgesamt 1.040 RGBA-Dateien mit 848.380 Pixeln vor Atlasabständen.

## Licht und Reihenfolge

Die beiden Einträge unter licht gehören zum Bild meer. Jede Graumaske ist 1035 × 216 groß. Den Graukanal als linearen Zahlenwert lesen (0 bis 255, keine sRGB-Umrechnung). Schwarz überspringen. Nur ursprünglich voll deckende Texel erhalten Licht. Die Masken enthalten keine Aussparungen für Beschriftungen.

src/licht.js ist die Referenz. licht(layer, u, v, Welttick, Grauwert) liefert drei additive RGB-Werte in 8-Bit-Farbstufen. Integerkoordinaten verwenden. offset ist bereits in der Funktion enthalten. Bei normierten Farben durch 255 teilen. Nach der Addition begrenzen, Alpha beibehalten. Beide Effekte wiederholen sich nach 240 Ticks. Erst die Bilder mit ihren Ausschnitten und dem Licht, dann Text und Bedienelemente zeichnen. Bei ausgeschalteter Bewegung Originale verwenden und beide Lichtfunktionen auslassen.

## Vorschau

Vorschau.html lokal öffnen. Sie enthält sechs Ansichten, Standbildvergleich, Zeitregler und die Klickflächen aus den TSV-Dateien. Die Zeitachse umfasst zwei vollständige Durchläufe zu je 120 Sekunden. Die Vorschau verwendet die fertigen Referenzbilder. Für den Rauch im Kopf ist der Rahmen in den Vorschaukacheln bereits hinterlegt. Bei der Lichtberechnung schützt ein Vergleich mit dem ursprünglichen meer-Bild darüberliegende Schrift in den fertigen Ansichten. Im Spiel übernimmt die Ebenenreihenfolge diese Aufgabe.

Vor Freigabe im Testzweig besonders die Rauchkante vor dem Rahmen, die englische Flaschenposition sowie das Licht unter beiden Sprachfassungen kontrollieren.
