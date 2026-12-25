# Kuby PvP · Duelle und Turnier

Diese Übergabe ergänzt ausschließlich die beiden Banner. Die bestehende Spiellogik, die Originalgrafiken der Menüs, die Texte und alle Klickflächen bleiben erhalten. Die HTML-Datei läuft offline und benutzt lokale Beispieldaten. Der Einbau ins Plugin und ein Test im Minecraft-Client stehen noch aus.

## Schnell ansehen

Vorschau.html im Browser öffnen. Die Auswahl rechts führt durch sechs Duell- und acht Turnierzustände. In der Bannerlupe lassen sich der Text und die Animation ausblenden. Bei aktivierter Systemoption für reduzierte Bewegung startet die Vorschau mit dem Originalbild. Über „Banner animieren“ lässt sich die Bewegung einschalten.

Die Bewegungsreferenz zeigt beide Banner mit 60 Bildern pro Sekunde. Nach 6,5 Sekunden blendet sie die Beispieltexte aus und zum Ende wieder ein. Im Menü bleiben die Texte immer sichtbar. Vier PNG-Beispiele je Motiv zeigen den Hintergrund zu den Zeitpunkten 0, 1, 2 und 3 Sekunden.

## Zuordnung im bestehenden Projekt

| Motiv | Original in Pixeln | Logische Breite × Höhe | Anfang im Dialog | Textur-IDs |
| --- | --- | --- | --- | --- |
| Duelle | 1044 × 153 | 348 × 51 | x 6, y 51 | banner_0_0 bis banner_0_2 |
| Turnier | 1044 × 207 | 348 × 69 | x 6, y 51 | banner_1_0 bis banner_1_2 |

- Der Dialog misst 360 × 288 logische Einheiten. Die Vorschau verwendet 1080 × 864 Pixel. Die drei Streifen beginnen bei x 6, 122 und 238. Ein Streifen umfasst 116 logische Einheiten oder 348 Bildpixel.
- Original enthält die sechs ursprünglichen Streifen sowie je ein zusammengesetztes Banner ohne Schrift. Die Zuordnung zu jeder Variante steht in banners.json. Die Einträge unter foreground sind die darüber gezeichneten Ebenen in logischen Dialogkoordinaten.
- Die Bilder unter Beispiele und die vom Exporter erzeugten Dateien sind frei von Beschriftungen, Preisen und Buttons. Originale dynamische Texte und die Annahme-Schaltfläche darüber zeichnen. Das Menü und die Beispieldaten in Quelle/pvp.json dienen nur als Referenz für Position und Funktion.
- Für alle drei Streifen eines Motivs denselben Frameindex verwenden. Die Seite mit fortlaufender Zeit wechseln, damit der Wind beim Blättern weiterläuft. Die neue Bewegung ersetzt vorhandene Funken auf den beiden Bannern. Alte Partikeleffekte dort deaktivieren, sobald die neue Ebene aktiv ist.
- Bei eingeschalteter Bewegung wird nur das deckende Innere ab 17 Pixeln Abstand vom Rand neu gezeichnet. Außenkontur und Transparenz bleiben erhalten. Für die statische Variante direkt die Originalstreifen verwenden.

## Bewegungsablauf

Die Quelle liegt in Quelle/arena.js. makeArena(source, name) erwartet das zusammengesetzte Original als Canvas und einen der Namen Duelle oder Turnier. Der zurückgegebene Renderer erhält die verstrichene Zeit in Millisekunden und optional zwei Schalter für Partikel und Stoff. Er schreibt in dasselbe Canvas. Ein benötigtes Einzelbild vor dem nächsten Aufruf sichern.

Ein Zyklus dauert 16 Sekunden. Flammen wachsen an den vorhandenen Feuerstellen aus den Schalen. Glut, Licht an den Wänden und nachlaufende Funken gehören zu derselben Feuerstelle. Die Befestigungen der Fahnen bleiben fixiert. Der Wind ist entlang der Mauer zeitversetzt.

Bei Duelle enden die Wolken an der Bergsilhouette. Die Eiskristalle bleiben fest, die Lichtreflexe laufen über ihre Facetten. Im Turnier bewegen sich zusätzlich die vier Stoffgirlanden. Die Lichtstrahlen folgen der Sonnenseite der Arena.

## PNG-Export für die Integration

Für die HTML-Vorschau werden weder Node.js noch ein Server benötigt. Die lokalen Werkzeuge setzen Node.js, Playwright und Chromium, Chrome oder Edge voraus. Die Befehle im entpackten Hauptordner ausführen.

```sh
node banner-export.cjs Duelle 60 8
node banner-export.cjs Turnier 60 8 --tiles
node banner-export.cjs Duelle 20 loop --tiles
node banner-export.cjs Turnier 20 loop --tiles
```

Der zweite Parameter bestimmt die Abtastrate. Der dritte gibt die Zahl der zu exportierenden Bilder oder mit loop den gesamten Zyklus an. Eine Schleife bei 20 Bildern pro Sekunde enthält 320 Zeitpunkte, bei 60 sind es 960. Der letzte Zeitpunkt vor dem Neustart ist der letzte Frame. Das Startbild nie doppelt anhängen.

- --tiles erzeugt drei synchron geschnittene Streifen pro Zeitpunkt. Ohne diesen Schalter wird ein vollständiges Motiv gespeichert.
- --ohne-stoff hält die Fahnen und Girlanden an. --ohne-partikel unterdrückt die kleinen Funken, Vögel, Schneeflocken und Staublichter.
- Der Export landet im Unterordner export mit einer timing.json. Ein langer Export kann mehrere hundert MB an Rohmaterial erzeugen. Zuerst eine kleine Sequenz prüfen. Für ein Ressourcenpaket nur tatsächlich benötigte Bereiche und Bilder verwenden. Die Abtastrate beschreibt die exportierten Daten. Welche Rate der Spielclient erreicht, muss dort geprüft werden.

## Vorschau neu bauen und prüfen

```sh
node Quelle/build.cjs ../Vorschau.html
node test.cjs
```

Pruefung.txt dokumentiert den Browserlauf. Er vergleicht alle 14 Zustände mit den ursprünglichen Ebenen, prüft die unveränderten Ränder, die Rückkehr zum Startbild nach 16 Sekunden und die Bewegung an ausgewählten Stellen. Er testet auch Seitenwechsel, Anfrage, Anmeldung und Abmeldung, Schließen und Öffnen, Bannerlupe, Mobilbreite und reduzierte Bewegung.

Im Testclient zusätzlich GUI 2, 3, 4 und Auto prüfen. Besonders auf die beiden Streifengrenzen, die Fahnenspitzen vor dem Mauerwerk und die Annahme-Schaltfläche im Duell achten. Auf dem Live-Server wurde nichts geändert.

