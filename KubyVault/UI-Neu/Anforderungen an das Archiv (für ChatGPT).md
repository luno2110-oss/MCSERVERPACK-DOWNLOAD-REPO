# Anforderungen an das Archiv (für ChatGPT)
Zurück: [[UI-Neu Start]] · Ausführlich: [[UI-Technik für das Archiv]]

Zum Weitergeben an ChatGPT, damit das UI-Archiv ohne Umbau in unser Minecraft-Menüsystem passt. Kurz gefasst:

**Technik**
- Minecraft Java 1.21.11, Menüs als Paper-Dialog. Jede Grafik ist ein Schriftzeichen aus dem Resourcepack.
- Es gibt **kein Hover, kein Scrollen, keine Verläufe zur Laufzeit, keine eigenen Schriftarten** (nur Minecraft-Schrift,
  normal und fett; große Titel als Pixel-Bild).
- **1 Bild-Pixel = 1 GUI-Pixel** (Minecraft vergrößert ×2 bis ×4). Pixel-Art mit harten Kanten, PNG mit RGBA,
  keine weichen Kanten und kaum Halbtransparenz.
- Kein einzelnes Bild größer als **256 × 256 px**. Größere Flächen als Bausteine liefern: Ecken + streckbare Mitte.

**Maße**
- Menü-Fläche **390 × 288 px** (Startseiten) oder **390 × 330 px** (Listen, Verwaltung).
- Kästen als **9-Slice-Vorlage**, z. B. 15 × 15 mit Ecken 7 × 7 und 1 px streckbarer Mitte (oder: Randfarben hell /
  dunkel / Füllung als Hex). Kasten-Zeilen sind 9 px hoch.
- Knöpfe **22 px** und **16 px** hoch, Breite streckbar (linker Rand, Mitte, rechter Rand), je Zustand normal,
  aktiv, gesperrt.
- Fortschrittsbalken **7 px** hoch (Hintergrund und Füllung).
- Icons **16 × 16** und **32 × 32** (gern zusätzlich 64 × 64 als Quelle), 1 px dunkle Kontur, Licht von oben links,
  3D-Körper in 3/4-Ansicht.
- Truhen-Fenster (wo Items hinein und heraus) im Vanilla-Raster: **176 × (114 + 18 × Reihen)**, Slots 18 px,
  erster Slot bei (7, 17).

**Pro Menü bitte**
- ein Gesamtbild in Originalgröße (390 × 288 oder 390 × 330)
- ein Maßblatt mit x, y, Breite und Höhe jedes Teils sowie der Beschriftung und Funktion jedes Knopfs
- die einzelnen Teile als eigene PNGs, benannt `<familie>_<teil>[_<zustand>].png` (z. B. `shop_btn_buy_on.png`)
- eine Farbliste (Hex) für Ränder, Flächen, Text und Akzente

**Menü-Liste**
Alle Menüs mit Befehlen stehen in [[Menü-Übersicht]]. Die Liste mit allen 155 Bildschirmen und ihren Knöpfen steht
in [[UI-Inventar]].

**Stil**
Gefüllte Pixel-Art ohne verwaiste Einzelpixel. Farben aus Rampen mit 3 bis 5 Stufen, Lichter wärmer, Schatten kühler.
Tiefe durch Ebenen, Glühen von innen, Funken und Nieten wie bei den Skyblock-Generator-Grafiken (Lieblingsstil).
Jede Menü-Familie bekommt eine eigene Farbwelt, damit nicht alles gleich aussieht. **Keine fremden Marken, Logos
oder Namen.**
