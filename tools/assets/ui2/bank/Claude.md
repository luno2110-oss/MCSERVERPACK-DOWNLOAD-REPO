# SMP-Bank · Tresorraum

Entwurf für BankPanel und BankMenus aus bc705a48. Noch kein Einbau. Vorschau.html läuft als einzelne Offline-Datei. DE/EN, Auswahlliste, Pfeile, Bewegung und Klickflächen ausprobieren. Einige Tasten wechseln die Musterseite, alle anderen zeigen nur eine Meldung. Die Muster enthalten keine echten Konten.

## Referenzen

Im entpackten Ordner mit JDK 21 oder neuer `java BankLayout.java` ausführen. Der Standalone-Renderer liest die TSVs, zeichnet mit der mitgelieferten Hauptmenüschrift und vergleicht jeden ARGB-Wert mit refs. Er prüft Grenzen, Zuordnung, Kollisionen und 9er-Raster. Der optionale Schalter --render schreibt Referenzen neu. Für den normalen Test weglassen.

Die 14 Muster je Sprache folgen BankPanel.samples. Layoutkoordinaten sind GUI-Einheiten ab links oben. Die Reihenfolge entspricht der Zeichenreihenfolge. Die Spalte key verbindet den Klickplan mit dem sichtbaren Element. Text.tsv gibt je Textfeld die Maximalbreite und die Schnitte in Reihenfolge an. Dynamische Texte erneut messen, rechtsbündige Werte an der rechten Kante halten, mittige Tasten und Fragen zentrieren. Erst beim kleinsten Schnitt mit … kürzen. Namen und Zahlen wie bisher als Literal behandeln. Keine neuen Schriftzeichen.

Teile.tsv enthält das gleichmäßige Raster pro Bild in Texturpixeln. Erst beim Packen teilen. Keine Kachel über 255 × 150 px oder unter 21 px hoch. Rahmen, beide Teile des X und font aus menu wiederverwenden. Bei Zeichentausch in der eigenen Bank-Familie bleiben. Die Vorlage enthält vollständige PNGs zum pixelgenauen Vergleich.

## Anbindung

- BankMenus behält Rechte, Callbacks, Rücksprünge, ESC, Eingabefelder und die endgültigen Betragsprüfungen. Die Seiten benutzen unverändert 4, 5, 10 und 12 Plätze. Alle 176 Rechtecke entsprechen heute/. Die Musterwerte sind keine Berechtigungsprüfung.
- Übersicht ab y 72 mit Schritt 36. a öffnet, c eröffnet jeweils auf der ganzen Zeile. accept und decline getrennt. Nur bei höchstens vier Zeilen die beiden Hinweise. Sonst Pager statt Hinweisen.
- Konto behält Betrag und Alles separat. Bei gesperrter Einzahlung off111 bei (235,104) ohne Aktion, je nach Grund „Kein Geld“ / „No money“ oder „Konto ist voll“ / „Account is full“. Bei leerem Konto dieselbe Taste bei (235,140) mit „Konto ist leer“ / „Account is empty“. Die sechs unteren Tasten verwenden ihre jeweiligen Callbacks. Bei null off111 und das passende off-Symbol, nur Hinweis. Einladen bei fehlenden Plätzen sperren. Austreten allein sperren. Nur Besitzer dürfen einladen, umbenennen, entfernen und auflösen. Das lange Kontomuster hat wie im Selbsttest künstlich aktive Callbacks.
- Mitglieder ab y 54 mit Schritt 36. Besitzer in Messing, Mitglied in Türkis, offene Einladung als Brief. Onlinezustand auch neben Entfernen zeigen. remove und revoke nur bei vorhandenem Callback. Einladen in zwei Spalten wie bisher mit Eingabe rechts unten.
- Verlauf ab y 72 mit Schritt 16. Bei Geldbewegungen 103 Einheiten für Name und Aktion, sonst 177. Betrag endet bei x 257, Saldo bei 347. Alle acht Arten wie in BankPanel.what. Bei maximalen Beträgen SMALL zulassen, Vorzeichen und Währung erhalten.
- Rückfrage nutzt Ask.heading, title, lines, yes, go und back. Warnung für Auflösen, Entfernen und Austreten gleich platzieren. Die Texte und bis zu vier Zeilen aus dem jeweiligen Ask übernehmen. Titelmitte bei (180,133), erste Zeilenmitte y 153, Abstand 15. Rote Taste rechts bestätigt, links zurück.

## Licht und Bewegung

licht/Icons.json folgt dem Format des Hauptmenüs. Ausschnitte in lokalen Texturpixeln. Pro Symbol floorMod(Welttick + offset, 200) bilden, dann die Dauern der Paare [Bild, Ticks] abziehen. Lokale PNGs unter licht/icons/NAME/00.png usw. Im Rechteck die Textur ersetzen, außerhalb unverändert lesen. Bild 00 ist der Originalausschnitt. Beide Folgen dauern 200 Ticks bei 20 Hz. 41 Bilder für das Rad, 25 für den Münzglanz, zusammen 220.329 Bildpunkte. Ohne Bewegung Originalbilder nehmen.

licht/Bewegung.json beschreibt die Wand bei (9,54). Vor Karten und Schrift licht/src/licht.js mit einem leeren lokalen 1026 × 576 Canvas, Zeit in Sekunden modulo 10, Breite und Höhe aufrufen. Mit destination-in die Maske wand.png anwenden, dann RGB additiv auf die Wand. Nur voll deckende Quellpixel sind freigegeben. Keine Aussparungen für Texte. Beim Aufteilen der Wand die lokalen Gesamtkoordinaten beibehalten. Die Offline-Vorschau begrenzt das Licht auf den sichtbaren Hintergrund der fertigen Referenz anhand der darüberliegenden Bildrechtecke.

## Prüfstand

28 Referenzen und 176 Flächen getestet. Die Vorschau wurde mit simuliertem Canvas in Chakra geprüft. Edge konnte hier keinen Screenshot liefern. Bitte Animation, Helligkeit und Schrift im Browser und im Minecraft-Testzweig prüfen. Luca gibt die Übernahme frei.
