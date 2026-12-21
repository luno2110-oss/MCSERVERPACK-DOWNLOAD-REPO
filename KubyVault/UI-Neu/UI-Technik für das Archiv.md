# UI-Technik für das Archiv
Zurück: [[UI-Neu Start]] · Liste aller Menüs: [[UI-Inventar]] · Ablauf: [[Archiv-Import-Plan]]

Was das neue UI-Archiv können muss, damit es in unser System passt. Alle Zahlen stammen aus dem Code
(`ui/Canvas.java`, `ui/KitData.java`, `tools/build_kit.py`, `tools/build_settings.py`, `tools/build_chest_bg.py`;
Stand 21.12.2026).

## 1. Wie ein Menü bei uns entsteht
- Ein Menü ist ein **Paper-Dialog**. Sein Körper ist **Text**: Jedes Grafikteil ist ein Schriftzeichen aus dem Pack
  (Schriften `kuby:k/t*`, `b*` und `i*`). `Canvas` setzt es pixelgenau, `UiDialog` zeigt es.
- Es gibt **keine echten Bilder im Menü**, nur Zeichen. Darum gilt:
  - Kein Grafikteil darf größer als **256 × 256 px** sein. Größere Flächen bauen wir aus Stücken (Ecke, Mitte, Ecke).
  - Sichtbar ist **kein Hover** (Vanilla-Dialoge können das nicht). Ein Klick sitzt auf einem Rechteck
    (`action(x, y, w, h)`), der Tooltip ist Text.
  - **Kein Scrollen** (Regel von Luca, der Server-Test prüft es). Lange Listen blättern mit „‹ 1/3 ›“.
  - **Kein Verlauf und keine Animation** im Bild selbst. Animation geht nur, indem das Menü neu geöffnet wird; die
    Öffnen-Welle ist schon da.
- Truhen-Menüs (wo Items hinein und heraus müssen) sind echte Minecraft-Truhen. Dort ist das Bild ein
  **Fenster-Hintergrund** (siehe Abschnitt 6).
- Ohne Pack und auf Bedrock gibt es Ersatz: Truhe oder Bedrock-Formular. Dort zeigen wir keine Grafik.

## 2. Maßeinheit: GUI-Pixel
- **1 Pixel im Archiv = 1 GUI-Pixel.** Minecraft vergrößert das Menü mit der GUI-Größe (2, 3, 4 …).
  - Bei GUI-Größe 3 wird aus 1 px ein Block von 3 × 3 Bildschirm-Pixeln.
  - Unsere Referenz-Messungen stammen von 4K-Aufnahmen bei GUI-Größe 3.
- Feinere Details als 1 GUI-Pixel sind nicht möglich.
  - Ausnahme: **hochaufgelöste Icons**. Sie kommen als 64 × 64-Quelle und werden als 32-, 16- oder 8-px-Icon gezeigt,
    also mit 2- bis 8-facher Dichte (wie die Kisten-Schlüssel).
- Bilder bitte als **PNG mit RGBA**, harte Pixelkanten, ohne Weichzeichnen. Teiltransparenz sparsam einsetzen,
  denn der Text-Shader verwirft fast durchsichtige Pixel.

## 3. Feste Maße
| Was | Maß | Quelle |
|---|---|---|
| Menü-Breite | **390 px** (64 von 65 Dialogen; einer hat 400) | `W = 390` |
| Menü-Höhe | **288 px** (Hauptmenü, Kadmin-Start), **330 px** (Listen und Kadmin-Seiten), dazu 300, 280, 260, 240 | `UiDialog.show(..., HEIGHT)` |
| Dialog-Körper | höchstens Breite + 64 und ≤ 1024 px | `UiDialog` |
| Textzeile | 9 px hoch, Großbuchstaben 7 px; Minecraft-Schrift, normal oder fett | `ROW = 9`, `CAP = 8` |
| Kasten | Zeilen zu **9 px**, Ecken **8 px** breit, Mittelstücke 32/16/8/4/2/1 px | `ROW`, `CAP`, `SEG` |
| Kasten aus Vorlage (9-Slice) | Vorlage (2n+1) × (2n+1), heute 15 × 15 mit Ecken 7 × 7 | `build_settings.draw_sliced` |
| Großer Knopf | **22 px** hoch, Breite frei | `BTN_H = 22` |
| Kleiner Knopf | **16 px** hoch, Breite frei | `SMALL_H = 16` |
| Hilfe-Knöpfe | 20 px hoch (oben und unten je 1 Zeile frei) | `h_*` |
| Fortschrittsbalken | **7 px** hoch, Breite frei | `BAR_H = 7` |
| Icons | **16 px** (klein) und **32 px** (groß, Kopf-Icon); Vanilla-Items 16/17 und 31/33 Vorschub | `KitData.Icon` |
| Mini-Icons | 8 bis 16 px (z. B. Schalter-Hälften 20 × 14) | `KitData.SmallIcon` |
| Sprites | frei bis 256 × 256 (Bilder, Kacheln, Plaketten) | `KitData.Sprite` |
| Streifen | breite Bänder aus wiederholten Kacheln (Balken, Körper der Info-Leiste) | `KitData.Strip` |
| Truhen-Hintergrund | **176 × (114 + 18 × Reihen)**, Titel bei (8, 6), Slots ab (7, 17) | `build_chest_bg.py` |
| Items im Pack | 16 × 16 (Item-Modelle `kuby:…`), Blockbench-Würfel −16…32 | `Pack-Aufbau` |

## 4. Ebenen
Was weiter oben liegt, wird darüber gezeichnet:
`Z_BOX 0` (Kästen) < `Z_BUTTON 2` < `Z_FILL 3` (Balken-Füllung) < `Z_ICON 4` < `Z_TEXT 5` < `Z_LINE 6` < `Z_FX 9`.

- **Ein Kasten in einem Kasten braucht `Z_BOX + 1`**, sonst überdeckt die Mitte des äußeren Kastens den inneren
  (Lektion vom 21.12.).
- Überlappende Stücke einer Ebene müssen an der Überlappung dieselben Pixel haben.

## 5. Bausteine heute
Die genauen Zählungen pro Menü stehen in [[UI-Inventar]].
- **Kästen** (`KitData.Box`, 288 Stile im Einsatz): Sie werden aus **3 Farben** gezeichnet: heller Rand,
  dunkler Rand, Füllung, dazu 1 px schwarzer Außenrand (`build_kit.BOXES`). Dazu kommen eigene Ecken für Casino,
  Technobunker und Felder sowie 9-Slice-Vorlagen (Einstellungen `set_*`).
  - Jede Menü-Familie hat eine **Farbwelt** mit Kopf- und Karten-Kasten, z. B. `hub`, `wood`/`wood_card`, `cloud`/
    `cloud_card`, `ember`/`ember_card`.
- **Große Knöpfe** (`KitData.Button`, 20 Stile): Füllstile mit 5 Farbstufen (`teal`, `green`, `purple`, `gold`,
  `red`), `dark`, Linienknöpfe `*_line` und Hilfe-Knöpfe `h_*`.
- **Kleine Knöpfe** (`KitData.Small`, 14 Stile): `DARK`, `GOLD`, `GOLD_ON` (aktiv), `GREEN`, `VIOLET`, `GOLD_GRAY`,
  `TECH`/`TECH_ON` und `SET_*`.
- **Balken** (`KitData.Fill`): `gold`, `cyan`, `green`, `purple`, `red`, dazu `bp_*` (Battlepass) und `sp_sky` (Skypass).
- **Icons**: 102 Kit-Icons und 77 Mini-Icons; die Vanilla-Items liegen als eigene Kopie im Pack (`kuby:k/v/…`).
- **Sprites**: 389 benannte Bilder. Die Vorsilbe zeigt die Herkunft:
  `HB_` Hub/Hauptmenü, `QU_` Quests, `CK_` Cookie, `JS_`/`JSS_` Juwelenshop, `IB_`/`IBS_` Info-Leiste, `PT_` Spielzeit,
  `PF_` Profil, `GN_` Generatoren, `SU_` Support …
- **Überschriften**: große Kategorie-Titel als Bild-Schrift (`tools/build_headline.py`, `build_title.py`).
- **Text**: immer die Minecraft-Schrift; eigene Schrift-Dateien (TTF) gehen nicht, nur Bild-Schriften für Titel.

## 6. Was ein neues Archiv liefern sollte, damit es passt
1. **Farbwelten** je Menü-Familie: 3 Randfarben und Füllung je Kasten-Art (Kopf, Karte, Zeile, Feld), dazu Text-
   und Akzentfarben als Hex-Werte.
2. **Kästen** entweder als Farbsatz (wie `BOXES`) oder als **9-Slice-Vorlage** (2n+1 px, Mitte 1 px, Ecken n px).
3. **Knöpfe** für 22 px und 16 px Höhe: Zustände normal, aktiv/an, gesperrt. Als 9-Slice oder als Linker Rand +
   Mitte + Rechter Rand.
4. **Icons**: 16 × 16 und 32 × 32 (gern 64 × 64 als hochaufgelöste Quelle), Stil nach [[Grafik-Stil]].
5. **Kopf-Grafiken und Bilder** (Sprites) ≤ 256 × 256, sonst in Kacheln geteilt.
6. **Balken** 7 px hoch: Hintergrund und Füllung (oben hell, Mitte, unten dunkel).
7. **Truhen-Hintergründe** 176 × (114 + 18 × Reihen) je Reihenzahl 1–6.
8. **Maßblatt je Menü**: Position und Größe jedes Teils in GUI-Pixeln (x, y, w, h) auf 390 × 288 bzw. 390 × 330,
   Knöpfe mit Beschriftung und Ziel.
9. **Dateinamen** klein, ohne Leerzeichen, mit Präfix der Familie (siehe [[Archiv-Import-Plan#Benennung]]).

Verwandt: [[Menü-System]] · [[Pack-Aufbau]] · [[Grafik-Stil]] · [[Lektionen]]
