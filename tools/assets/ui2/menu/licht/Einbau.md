# SMP · Licht am Bergkamm

ZIP vollständig entpacken und Vorschau.html lokal öffnen. Oben zwischen acht Zuständen wählen. Standbild zeigt die Originalvorlage, Pause hält den aktuellen Moment. Der Regler umfasst den gesamten Minecraft-Tag in 0,05-s-Schritten. Bei reduzierter Bewegung startet die Vorschau im Standbild.

## Gestaltung und Ebenen

Das kühle Licht des Himmels zieht über die Berge. Zwei Reflexe folgen der blauen Fassung und treffen an den Goldecken ein. Ein schmaler Lichtzug läuft über die Klingen. Auf den Karten wandert ein wärmerer Schimmer zeitversetzt über die hellen Materialflächen. Die goldene Linie am aktiven Reiter bekommt einen kurzen Lichtlauf. Beim Hinweis atmet nur der rote Rand, das weiße Zeichen bleibt stehen.

**Standbild** für sämtliche Effekte ist die unveränderte Grundgrafik ohne Lichtpass. Keine bleibenden Retuschen. Bei ausgeschalteter Bewegung alle Zusatzebenen überspringen, auch den Hinweiszusatz. Zeit null ist bereits animiert. refs enthält die unveränderten Standbilder aller acht Beispiele. Ausschließlich zur Vorschau und zum Vergleich verwenden.

**Alte Partikel** entfallen keine. Im gelieferten Menü sind keine separaten Partikelspuren vorhanden. Die gezeichneten Sterne an Gold und Trank gehören zum Motiv und bleiben. Keine weiteren Staub- oder Funkenebenen zuschalten.

## Übertragung

Bewegung.json enthält pro Beispiel alle sichtbaren Spuren. src/daten.js ist dieselbe Struktur für den Offline-Betrieb. rect ist [x,y,Breite,Höhe] in GUI-Einheiten ab links oben. Für die Textur mit 3 multiplizieren. Die TSV-Dateien inklusive Klickflächen bleiben unverändert. Im Spiel die Schlüssel an die tatsächlich erzeugten Elemente in MenuPanel binden. Keine festen Texte oder Beispielstände übernehmen.

1. Rahmen und Himmel direkt am Grundbild berechnen. Klinge am Asset schwerter, Reiter an marke oder marke_kurz, Karten an das jeweilige Motiv binden. Pro Karte die lokale Bildposition vor der Aufteilung in Glyphen verwenden. Bei dynamischer Reihenfolge gilt phase = ((7 × Kartenindex + 1) mod 10) / 10. Bei unsichtbaren Elementen fällt die Spur aus.
2. src/licht.js ist die Referenz. t = 1200 × GameTime in Sekunden, u = fract(t / seconds + phase). Alle Längen im JS sind lokale 3×-Pixel ab links oben, Pixelmitte bei 0,5. masken/{mask}.png liefert die Gewichtung im Alphakanal. RGB in sRGB-Werten addieren, mit Maskenalpha multiplizieren, auf 255 begrenzen und Zielalpha erhalten. Bei Glyphenwechseln die UVs über die gesamte ursprüngliche Grafik fortsetzen. Schrift, Knöpfe und Hinweise bleiben im Vordergrund. Die Vorschau simuliert das mit ausgesparten Flächen auf den Referenzen.
3. Himmel (40 s) hat ein dreieckiges Helligkeitsprofil max(0, 1 − abs(Y − y) / 58) um die in licht berechnete Höhe y. Rand (30 s) nimmt je Licht max(0, 1 − Abstand / 168). Die übrigen Verläufe verwenden 0, 0,38, 1, 0,38, 0 bei normierten Abständen −1, −0,36, 0, 0,36, 1 mit linearer Interpolation. Außerhalb ist der Beitrag null. Klinge und Karten laufen jeweils 16 s, der aktive Reiter 8 s. Alle großen Effekte bleiben prozedural.
4. hinweis/00.png bis 79.png sind additive RGBA-Einzelbilder mit 51 × 51 Pixeln. Das vorhandene hinweis.png bleibt darunter. Je sichtbarem alert.tab oder alert.tile deckungsgleich auflegen. Index floor(t × 20) mod 80, kein doppeltes Endbild. Bei weiteren Hinweisen dieselbe Folge teilen. Die Nullbilder am Übergang sind beabsichtigt.
5. Alle Perioden teilen 1200 s. Für den Vergleich in der Vorschau bei Pause zwischen den beiden Enden des Reglers wechseln. Die kurzen Lichtzüge blenden vor ihrem Rücklauf vollständig aus.

Keine Änderungen an Navigation, Hitboxen, Hover oder Bildlauf. Einbau durch Claude, Freigabe durch Luca.
