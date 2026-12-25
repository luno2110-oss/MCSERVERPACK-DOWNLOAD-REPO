# Käfiglicht im Spawner-Menü

## Wiedergabe

In der HTML vergrößert „Käfiglupe“ die sichtbaren Spawner. Unter „Menü“, „Schachbrett“ und „Hell“ lässt sich der Hintergrund bei laufender oder pausierter Animation wechseln. „Anhalten“ friert das Bild ein. „Animationen“ schaltet zur statischen Fassung. „Ohne Glut“ zeigt die gleichen Köpfe bei neutraler Beleuchtung. Diese Werkzeuge gehören ausschließlich zur Vorschau.

## Zuordnung

- Pro PNG-Ebene mit dem Präfix `cage_` den gleichnamigen Atlas in `glut/` verwenden. Die 104 Spawner sind je 117 × 117 Pixel groß, der leere Titelkäfig 129 × 129 und derselbe leere Käfig für den Zähler 45 × 45. Diese Maße gelten bei GUI 3. Die Tabelle Kaefige.tsv und sämtliche Positionen bleiben gültig.
- Die Animation läuft in acht Sekunden durch. Die normale HTML-Geschwindigkeit 0,65 ist eingerechnet. Die Mine läuft parallel mit 16 Sekunden. Beim Öffnen, Scrollen und Wechsel der Seite dieselbe monotone Uhr weiterverwenden. Bei unsichtbarem Menü die Berechnung aussetzen.
- Die Käfige einer Ansicht in Zeichenreihenfolge ab null zählen, einschließlich Titelbild und Zähler. Der Parameter `slot` versetzt Glut und Funken pro Käfig. Die erste Karte in der Übersicht nutzt daher 2, im Shop 0. Die kleinen Funken steigen hinter den Stäben und den Mobs auf. Keine zusätzlichen Partikel darüberlegen.

## Renderer

`SpawnerArt.openFrame` öffnet die Zwischenräume im Käfig und setzt die hinteren und rechten Streben hinter den Mob. `SpawnerArt.enclose` zeichnet die Seitenstreben, die Querverbindungen und das Dach über Kopf und Licht. `Glut.visibility` schützt die Gesichter und die vorderen Gitter beim Aufsteigen der Funken. Das Licht auf beiden Seiten pulsiert zeitversetzt. Alle Streben sind bereits in den gelieferten Grafiken enthalten.

Die Referenz `ui/glut.js` arbeitet ohne DOM. Jeder Atlas enthält links und in der Mitte zwei RGBA-Lichtstufen ohne feste Funken. Beim Mischen die Farbkanäle vorübergehend mit dem Alphawert multiplizieren. Das dritte Feld ist eine Datenmaske. Rot steuert die Sichtbarkeit eines Funkens, Grün den lokalen Lichtschein, Blau die Zone (1 links, 2 Dach, 3 vorne links, 4 vorne rechts) und Alpha die erlaubten Bildpunkte. Die Maske ohne Farbumrechnung und ohne Glättung lesen.

1. Pro Typ einmal `embers.prepare(rgbaAtlas, seitenlaenge)` ausführen und das Ergebnis wiederverwenden. Die Breite des Atlas beträgt drei Seitenlängen.
2. Pro sichtbarem Spawner `embers.create(mask, ref, slot)` aufrufen. `ref` ist etwa `cage_0_zombie`. Die statische Grafik als RGBA8-Kopie in einem Uint8ClampedArray bereithalten.
3. `fx.paint(kopie, sekunden)` aktualisiert die isolierte Spawner-Grafik samt Alphakanal. Vor jedem Bild den Menüausschnitt ohne Spawner wiederherstellen und den Spawner einmal am Originalursprung darüberzeichnen. Das verhindert schwarze Füllflächen und Nachleuchten früherer Bilder. Bei deaktivierter Animation die statische PNG anzeigen.
4. Bei einem Renderer mit vorberechneten Bildern die Exportvariante unten verwenden. Die HTML zeigt den visuellen Sollzustand. Die tatsächliche Bildfrequenz im Client separat testen. Die vorhandenen Buttons und Klickflächen bleiben erhalten. Keine Dialoge für jedes Bild neu öffnen.

## Fertige Bögen und Export

`Beispiel-Glut/` enthält den vollständigen Zyklus für die erste Zombie-Karte mit 60 Bildern pro Sekunde. Die 480 Bilder sind gegen die Vorschaufunktion geprüft. Weitere Bögen lassen sich aus den mitgelieferten Atlanten mit Node und sharp erzeugen.

```sh
node ui/glut-export.cjs Ausgabe cage_0_zombie 60 2 patch
node ui/glut-export.cjs AusgabeGolem cage_3_iron_golem 60 3 full
node ui/glut-test.cjs
```

Der Export erwartet einen leeren Zielordner, einen Grafiknamen oder `all`, 20, 30 oder 60 Bilder pro Sekunde, den Slot und den Modus. Nur benötigte Bögen erzeugen. Das Manifest enthält Maße, Ursprung und Laufzeit. Den Bildindex über `floor((sekunden % 8) * fps)` berechnen, den Bogen nach start und frames auswählen und die Bilder ab start zeilenweise mit cols Spalten lesen. Es gibt kein doppeltes Schlussbild.

Im Modus `patch` ersetzt der komplette rechteckige Ausschnitt die entsprechenden Pixel des isolierten Spawners an (x, y). Das gilt auch für Pixel mit Alpha 0. Das Manifest kennzeichnet die Operation mit `"blend": "replace"`. Erst danach das fertige Motiv über die Menükarte zeichnen. Im Modus `full` enthält jedes Bild den ganzen Spawner inklusive der durchsichtigen Zwischenräume.

Für einen Neuaufbau der Atlanten sind ein JDK ab 21 und die Dateien im entpackten Testordner ausreichend.

```sh
javac -encoding UTF-8 -d build ui/SpawnerArt.java ui/Glut.java ui/KaefigTest.java
java -cp build Glut
java -cp build KaefigTest
```

## Prüfung

Abgleich.json enthält die Ergebnisse. Alle 106 Motive durchliefen 480 Zeitpunkte. Die Browserprüfung deckte 35 Ansichten mit Käfigen ab, darunter 19 mit gleichzeitig animierter Mine. Das Layout, die Vanilla-Items und die Minenanimation sind unverändert. Im Minecraft-Testzweig die Wiedergabe mit mehreren gleichen Spawnern, geöffneter Lageransicht und ausgeblendeter Animation noch prüfen.
