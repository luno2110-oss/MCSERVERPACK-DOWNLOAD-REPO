# Anforderungen an das Archiv (für ChatGPT)
Zurück: [[UI-Neu Start]] · Alte Menüs: [[UI-Technik für das Archiv]]

Vorlage zum Weitergeben an ChatGPT Astra, **zusammen mit dem Steckbrief des Menüs** von Claude. Neu geschrieben am
22.12.2026 nach den zwei Archiven, die ohne Umbau passten ([[Pilot Belohnungen]], [[Pilot Hauptmenü]]). Muster zum
Mitgeben: `tools/assets/ui2/menu/` (Bilder, Schrift, Maßblätter, Referenzbilder, Prüfprogramm).

**Fläche**
- Minecraft Java 1.21.11. Das Panel misst **360 × 288 GUI-Einheiten**, Ursprung links oben.
- Alle Bilder in **dreifacher Dichte**: 1 Einheit = 3 Bildpunkte, das Gesamtbild hat 1080 × 864. Breite und Höhe jedes
  Bilds durch 3 teilbar, Positionen immer in ganzen Einheiten.
- PNG, RGBA. Halbdurchsichtige Schatten und Ränder sind erlaubt.
- Rahmen, Schließen-Feld und Schrift vom Hauptmenü wiederverwenden, damit alles zusammengehört. Jede Menü-Familie
  bekommt trotzdem eine eigene Farbwelt.

**Bilder**
- Ein Zeichen im Pack ist höchstens **256 × 256 Bildpunkte** groß. Breitere Bilder so anlegen, dass sie sich in gleich
  große Teile schneiden lassen und jedes Teil nur zu **einem** Knopf gehört.
- Flächen (Rahmen, Karten, Tasten, Reiter) und Symbole als eigene Dateien, ohne eingebackenen Text. Ausnahme: fester
  Haupttitel, dann je einmal Deutsch und Englisch.
- Flächen nicht unnötig übereinanderlegen; durchsichtige Ränder dürfen sich überlappen, sichtbare möglichst nicht.
- Zustände als eigene Bilder: aktiv, inaktiv, gesperrt.
- Jedes Bild mindestens 7 Einheiten hoch (sonst unten durchsichtig auffüllen). Flächen über 50 Einheiten Höhe in Reihen
  teilbar anlegen.

**Schrift**
- Nur die mitgelieferte Schrift (`font/metrics.tsv`, acht Schnitte: TITLE, FEATURE, STRONG, REGULAR, COMPACT, SMALL,
  FIGURE, LABEL). Zeichen, die dort fehlen, erscheinen als „?“; neue Zeichen bitte ausdrücklich nennen.
- Zu jedem Text die Höchstbreite und die Reihenfolge der schmaleren Schnitte angeben. Englisch ist oft länger.

**Klickflächen**
- y und Höhe jeder Klickfläche sind **Vielfache von 9** (Minecraft rechnet in 9 Einheiten hohen Textzeilen).
- Klickflächen überlappen sich nicht. Die ganze Karte oder Taste ist die Fläche, nicht nur Text oder Symbol.

**Geht nicht**
- Hover-Effekte, Scrollen im Menü (lieber Seiten), laufende Animationen, freie Drehung oder Skalierung, Eingabefelder
  mitten im Bild.
- Punktgenau ist das Bild nur bei GUI-Größe 3 und 6. Bei GUI 4 und Full HD ist unten ein Teil erst nach Scrollen des
  Dialogs sichtbar: Wichtiges nach oben.

**Inhalt**
- Keine Funktion aus dem Steckbrief weglassen. Zahlen, Namen, Listen, Rechte und Hinweise sind dynamisch.
- Zustände mit entwerfen: leer, voll, eine Seite zu viel (Blättern), sehr lange Namen und Zahlen, gesperrt, mit und ohne
  Hinweis. Welche es gibt, steht im Steckbrief.

**Lieferung als ZIP**
| Ordner | Inhalt |
|---|---|
| `assets/` | alle Einzelbilder, Namen klein, ohne Umlaute und Leerzeichen |
| `layouts/<Zustand>.tsv` | Ebenen von hinten nach vorn: `kind key x y w h asset_or_face tint content` |
| `layouts/<Zustand>-hits.tsv` | Klickflächen: `key x y w h action label` |
| `refs/<Zustand>.png` | fertiges Gesamtbild je Zustand, 1080 × 864, nur aus den Einzelbildern gebaut |
| `<Menü>Layout.java` | gern dazu, wie bei Homes: der Aufbau als Java ohne Bukkit, dann gilt eine Vorlage für alle Zustände |
| `font/` | nur wenn sich an der Schrift etwas ändert |
| `Claude.md` | Regeln, die man den Bildern nicht ansieht (Mitte, Abstände, Rundung, Kürzen, Raster je Anzahl) |

Vor dem Abgeben prüfen: Aus `assets` und `layouts` zusammengesetzt ergibt sich exakt das Bild in `refs`.

**Stil**
Gefüllte Pixel-Art ohne verwaiste Einzelpixel, Farben aus Rampen, Licht von oben links, Lichter wärmer, Schatten kühler,
Tiefe durch Ebenen, Glühen von innen. Keine fremden Marken, Logos oder Namen.

## Was Claude in den Steckbrief schreibt
1. Menü, Befehl, Modus, wer es sehen darf; Bild des heutigen Standes.
2. Jeder Text und jede Zahl mit echtem Beispiel, kürzestem und längstem Fall, Deutsch und Englisch.
3. Jeder Knopf mit Wirkung, Zuständen und Tooltip; Listen mit möglicher Anzahl.
4. Liste der Testzustände, die als `refs` gebraucht werden.
5. Farbwelt der Familie und was Luca am heutigen Menü stört.
