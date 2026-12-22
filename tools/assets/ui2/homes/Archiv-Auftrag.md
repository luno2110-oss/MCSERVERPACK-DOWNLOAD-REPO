# Kuby UI 2.0 · /homes

## Auftrag

Setze im Testzweig mit der funktionierenden /menu-Integration genau eine wiederverwendbare Homes-Ansicht um. Erhalte die bestehende Spiellogik und verwende die dort getestete Button-Lösung. Die Seiten entstehen automatisch aus den Daten. Es gibt eine gemeinsame Vorlage und einen einzigen Referenzzustand. Die ZIP enthält Design, Java-Layout und Tests. Sie ist kein installierbares Plugin. Lass main, latest und den Live-Server unberührt.

## So sieht die Seite aus

- `Kuby-Homes.png` zeigt den Zustand aus Lucas Beispiel mit 9 von 30 belegten Plätzen, drei belegten und drei freien Feldern auf Seite 2 von 2. Das Bild dient dem Vergleich. Zahlen und Einträge kommen aus dem Spiel.
- `Vorschau.html` läuft lokal ohne Netzwerk. Die Pfeile blättern. „Neues Home hier“ ergänzt einen Beispieleintrag. Der Stift öffnet in der Vorschau ein Eingabefeld. Ein erster Klick auf den Papierkorb markiert genau dieses Home, ein zweiter löscht es aus den Beispieldaten. „Zurücksetzen“ stellt die Vorschau wieder her. Kauf und Teleport werden nur angedeutet, Spielstände und XP sind nicht verbunden.
- `HomesLayout.java` enthält die gemeinsame Anordnung und die Berechnung der Klickziele. Sie ist unabhängig von Bukkit. Die tatsächliche Integration samt Pack-Registrierung steht noch aus.

## Anbindung

1. `HomesScreen.view` und die echten Callbacks aus dem aktuellen Projekt übernehmen. Die vorhandene Reihenfolge der Homes beibehalten. Den Fallback ohne Pack, Berechtigungen, Limits und Preise, die Chat-Abfrage beim Umbenennen, den Teleport mit Wartezeit und die bestehende Löschbestätigung erhalten.
2. Für den Adapter die Java-Quelle einmalig in das passende Package des Repos einordnen. Je Home ein `HomesLayout.Entry` mit Name, Welt, Blockkoordinaten, `armed` und `rename() != null` bilden. Den gewünschten nullbasierten Seitenindex, das wirkliche Limit und die Texte aus `buy` und `info` an `HomesLayout.View` geben. Die beiden Infotexte im SMP und die drei in Survival sind berücksichtigt. Bei fehlender Kaufoption füllt „Neues Home hier“ die Breite aus.
3. `HomesLayout.build` nimmt als Breitenfunktion etwa `(face, s) -> Aurora.Face.valueOf(face).width(Aurora.letters(s))` entgegen. Für feste Beschriftungen die Übersetzungsfunktion des Projekts übergeben. Dynamische Texte vorher übersetzen, Spielernamen wörtlich behandeln. Nur unterstützte Zeichen verwenden. Deutsch ist die Referenz. Längere Übersetzungen im echten Client prüfen.
4. Die Ebenen in der angegebenen Reihenfolge zeichnen. Bei `Text` ist y die sichtbare Versaloberkante für `Aurora.place`, x ist linksbündig. In `layouts/Homes.tsv` bezieht sich y dagegen auf die obere Kante der Zeichenzelle, also auf y minus `Face.asc`. Das ist die Position für eine direkte Ausgabe der Glyphe. Die Schriftdateien unter `font/` dokumentieren die Aurora-Maße. Bereits vorhandene Zeichen wiederverwenden.
5. Die Trefferflächen aus `Result.hits()` mit der erprobten Button-Lösung aus /menu registrieren. Die Rechtecke beginnen links oben, die rechte und untere Grenze sind exklusiv. Der Bildschirm ist 360 × 288 GUI-Einheiten groß. Trefferflächen folgen den Textzeilen im Abstand von 9. Die Schatten zählen nicht dazu. `layouts/Homes-hits.tsv` enthält die 13 Ziele des Referenzzustands.
6. Bei TELEPORT, RENAME, DELETE und CONFIRM_DELETE verweist `index` auf die Position in der vollständigen Liste des gerenderten Views. Die passenden Callbacks beim Aufbau an den konkreten Datensatz binden. DELETE und CONFIRM_DELETE rufen jeweils genau einmal den ursprünglichen Lösch-Callback auf. Die Prüfung, welches Home markiert ist, bleibt serverseitig. RENAME bleibt bei der Eingabe im Chat. Freie Felder sind wie bisher Hinweise. ADD, BUY und CLOSE rufen die vorhandenen Aktionen auf. PAGE enthält die nullbasierte Zielseite für `paging.goTo()`.

## Automatische Seiten

Zwei Spalten und drei Zeilen ergeben sechs Felder. Bei noch freien Plätzen zeigt das vorhandene Plugin bis zu zwei freie Karten bei gerader und bis zu drei bei ungerader Home-Anzahl. Diese zählen zur Seitenzahl. Weitere Plätze erscheinen als Zahl im Hinweisbereich. Das Layout übernimmt diese Berechnung. Keine Schleife über das gesamte Ranglimit zum Erzeugen leerer Seiten anlegen.

| Belegt | Limit | Freie Karten | Weitere freie Plätze | Seiten |
| --- | --- | --- | --- | --- |
| 0 | 30 | 2 | 28 | 1 |
| 4 | 30 | 2 | 24 | 1 |
| 5 | 30 | 3 | 22 | 2 |
| 6 | 6 | 0 | 0 | 1 |
| 6 | 30 | 2 | 22 | 2 |
| 9 | 30 | 3 | 18 | 2 |
| 30 | 30 | 0 | 0 | 5 |

Nach dem Löschen die gewünschte Seite wieder auf den gültigen Bereich begrenzen. Wenn nur eine Seite existiert, entfallen beide Pfeile. Die Position der Informationsleiste bleibt dabei fest.

## Ressourcenpaket

- `assets/` enthält die Bausteine für das Layout. `pack/` enthält dieselben Bilder in gleich großen Glyphenzellen mit transparentem Ausgleich am Rand, soweit erforderlich. Nur die benötigten Pack-Dateien unter einem eigenen Homes-Pfad einbauen. Gleichnamige Icons anderer Ansichten nicht überschreiben. Insbesondere ist `gold` hier ein Füllstück des Balkens. Den identischen Rahmen, Schließen-Knopf und die Schrift von /menu möglichst wiederverwenden.
- `Tiles.tsv` gibt je Grafik Spalte, Zeile, lokalen Versatz, Zellenmaße und Vorschub in GUI-Einheiten an. Je Bild einen Bitmap-Provider mit den Zeilen und Spalten der Tabelle registrieren. Neue Zeichenbereiche im aktuellen Pack auf Überschneidungen prüfen. Die bestehende Vertikalverschiebung des Canvas anwenden. Jede Zelle bei x + dx und y + dy ansetzen. Den Vorschub getrennt von der Zellbreite behandeln. Auf diese Weise bleiben alle Teile lückenlos.
- Die Ausgabe enthält 96 Zellen von höchstens 255 × 255 Grafikpixeln. `java PackTiles.java` erzeugt diese Daten bei Bedarf aus den Bausteinen neu. Die gesamte Referenz ist kein einzelnes Pack-Sprite.
- Die Welt ist in der Anzeige farblich abgesetzt. Bei sehr langen Koordinaten haben die Zahlen Vorrang. Der Tooltip enthält immer den vollständigen Namen, die Welt und alle drei Werte. Lange Namen im Sichtfeld verkürzen, im Serverdatensatz unverändert lassen.

## Prüfung und Übergabe

Im entpackten Ordner mit einem JDK ab 21 ausführen.

```text
javac -encoding UTF-8 HomesLayout.java Vorschau.java
java -Djava.awt.headless=true Vorschau
```

Der Test prüft 1.110 Kombinationen von Listenlängen, Limits, Seiten und Kaufzuständen sowie zusätzliche Grenzfälle. Er kontrolliert die eindeutige Erreichbarkeit aller Teleportziele, Überschneidungen, die Zuordnung der Löschbestätigung, die vier Goldecken und die Übereinstimmung mit dem Referenzbild. Mit `--render` schreibt Vorschau die drei Referenzdateien neu. Für einen unabhängigen Vergleich die erhaltenen Referenzen unverändert lassen.

Im Minecraft-Client 1.21.11 mit identischen deutschen Daten bei GUI 3 und vollständig sichtbarem Panel eine PNG ohne Mauszeiger über dem Menü aufnehmen. Der folgende Aufruf sucht die vertikale Position des mittig erwarteten Panels. Optional folgen x, y und die Farbtoleranz je Kanal. Der Standardwert ist 4.

```text
java Vergleich.java client.png diff.png
```

Das Differenzbild markiert Abweichungen pink. Ein vorhandenes Ausgabebild wird geschützt. Bei Abweichungen endet der Vergleich mit Code 1. Transparente Außenecken zeigen die Welt und werden im Screenshotvergleich ausgelassen. Vor hellem und dunklem Untergrund prüfen.

Vor der Übergabe echte Klicks auf die Kachel, ihre beiden kleinen Tasten, Pfeile, X und die Zwischenräume im Testsystem prüfen. Besonders wichtig sind das letzte Home der letzten Seite, eine nicht verfügbare Kaufoption und das Scrollen bei GUI 4 und Auto in Full HD. GUI 2, 3 und 4 bei 1440p ergänzen. Bitte Test-Commit, Clientbilder, Differenzbild und offene Abweichungen zurückgeben.
