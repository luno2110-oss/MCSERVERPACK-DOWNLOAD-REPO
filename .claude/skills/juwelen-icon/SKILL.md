---
name: juwelen-icon
description: Zeichnet Pixel-Icons im Stil der Juwelenshop-Grafiken (Ränge, Pakete, Krone, Ticket, Kiste) mit gemessenen Rampen, Fase, getönter Kontur, Glanz, Funkeln und Rauschen und prüft das Ergebnis gegen die 10 Referenzen. Verwenden, wenn ein neues Shop-, Rang-, Belohnungs- oder Premium-Icon gezeichnet oder ein vorhandenes in diesen Stil gebracht werden soll („im Stil vom Juwelenshop“, „wertvoller“, „wie die Krone“), oder wenn ein Icon auf Stiltreue geprüft werden soll.
---

# Juwelen-Icon zeichnen

**Hauptreferenz seit 06.12.2026:** der Icon-Bogen des Besitzers („So sollen unsere Icons aussehen“, 55 Icons):
`tools/icon_db/STIL_GPT.md`, Icons in `tools/assets/gpt_icons/`, Messwerte in `tools/icon_db/gpt/`.
- `icon_check.py` prüft standardmäßig gegen diesen Satz (`--satz juwelen` für die alten Werte).
- Neue Icons im Bogen-Stil: `tools/icon_db/gpt_neu.py`, Farbvarianten mit `recolor`.
- Neue Motive **als 3D-Körper** mit `tools/icon_db/kit3d.py` (Beispiele in `gpt_motive3d.py`): Kästen in 3/4-Ansicht
  (`yaw` 30, `pitch` 24), pralle Formen, Fugen über `part`. Flach in 2D gezeichnete Motive hat der Besitzer abgelehnt:
  „Form und Perspektive am Ziel vorbei“.
- Ist das Motiv schon im Bogen, eine Farbvariante bauen statt neu zu zeichnen.

Zusätzliche Stilgrundlage sind 10 Grafiken des Juwelenshops, Pixel für Pixel vermessen:

- Deutung (warum jeder Pixel dort sitzt): `tools/icon_db/STIL_JUWELEN.md`. **Vor dem Zeichnen ganz lesen.**
- Messwerte: `tools/icon_db/juwelen/ANALYSE.md`, `analyse.json`
- Bildtafeln (Original, gemeinte Palette, Materialien, Kontur, Glanz, Helligkeit): `tools/icon_db/juwelen/maps_*.png`
- Allgemeine Regeln aller Referenzen und der Lieblingsstil des Besitzers (Generator-Grafiken): `tools/icon_db/STYLE.md`

## Werkzeuge

| Datei | Zweck |
|---|---|
| `tools/icon_db/juwelen_kit.py` | Zeichnen mit Material und Lichtstufe statt Farbe. `Sprite(w, h)`: `rect`, `disc`, `ring`, `gem`, `fill` (beliebige Form als Punktmenge, Licht nach der Form), `line` (Innenlinie), `gloss`, `sparkle`. Materialien: Gold, Rot, Saphir, Eis, Smaragd, Stahl, Stein, Holz, Feuer und neu Amethyst, Pergament, Glas. Rampen `RAMPS`, Konturfarben `INK`. `render()` setzt Fase, getönte Kontur, Funkeln und Rauschen. Beispiel: `demo()` |
| `tools/icon_db/analyze_icons.py` | misst ein Icon (`python3 tools/icon_db/analyze_icons.py bild.png`). Ohne Argument baut es die Referenz-Analyse neu |
| `tools/icon_db/juwelen_test5.py` | 5 Beispiele nach diesem Workflow (Rang, Menü, UI 18 px, Trank mit Glas, Pokal): Formen mit `poly`/`erode`/`ring_of`, Glas vor Flüssigkeit, Schatten unter Rollen, gebrochene Muster |
| `tools/icon_db/icon_check.py` | prüft ein Icon gegen die Spannen der Referenzen. `!!` = Abweichung, `FEHLER` = kommt in keiner Referenz vor |

## Workflow

1. **Auftrag klären:** Was ist das Motiv, wo erscheint es (Shop-Zeile 40 px, Kachel 32 px, Liste 16 px), welche
   Akzentfarbe hat der Kasten dahinter? Die Funkeln bekommen die Gegenfarbe des Motivs.
2. **Referenzen ansehen:** `tools/icon_db/juwelen/uebersicht.png` und die 1 bis 2 ähnlichsten `maps_*.png` öffnen
   (Krone für Metall und Steine, Truhen für Holz und Eisen, Ticket für flache Dinge, Legend für Feuer).
3. **Silhouette:** Form auf 32 bis 48 px, Füllgrad 0,5 bis 0,85, symmetrisch, wo das Motiv es ist. Zuerst als Maske
   anlegen und in 16 px prüfen, ob sie lesbar ist.
4. **Material je Teil:** in `juwelen_kit` mit `rect`, `disc`, `ring` oder `gem` und der passenden Rampe aus `RAMPS`.
   Neues Material nur mit 5 bis 8 Stufen nach den Regeln in STIL_JUWELEN.md Abschnitt 5:
   - Metall: lang, Farbton wandert;
   - Stoff: kurz und matt;
   - Stein: harter Sprung nach Eisweiß.
5. **Innenlinien** (`line`) zwischen Teilen und für Struktur (Bretter, Fugen, Perforation). Wiederholung gleichmäßig,
   einmal bewusst brechen.
6. **Glanz:** eine Kette von 1 bis 2 px an der Lichtkante, je runder Fläche und Stein ein weißer Punkt oben links.
   Immer mit einem dunklen Nachbarn rechts oder unten.
7. **Funkeln:** 2 bis 4 Sterne in drei Größen (7, 5, 3), asymmetrisch in freie Ecken. Bei sehr vollen Motiven nur
   Glitzerstaub (einzelne Pixel).
8. **Rendern:** `img = sprite.render(noise=11, seed=…)`. Fase und getönte Kontur kommen automatisch, Eigenleuchtendes
   (Material in `EMISSIVE`) bekommt keine Kontur.
9. **Prüfen:** `python3 tools/icon_db/icon_check.py neu.png`. Ziel: 0 Fehler, höchstens 1 bis 2 begründete
   Abweichungen. Typische Ursachen:
   - Fase negativ: Licht kommt falsch herum;
   - Rauschen zu klein: `noise` erhöhen;
   - Kontur zu wenig: Teile ohne `INK`.
10. **Vergleichen:** einen Kontaktbogen bauen mit dem neuen Icon neben 2 bis 3 Referenzen, in 1x, 2x und 8x, auf dem
    dunklen Kastenton (`#281E14`). Ansehen, nicht nur messen: Wirkt es gleich dicht, gleich teuer, gleich hell?
11. **Abgeben:** das PNG nach `tools/assets/<satz>/art_<name>.png` legen (wird automatisch als Sprite `<präfix>_<name>`
    ins Pack gebaut, siehe `build_jewelshop.SETS`). Pack neu bauen wie in CLAUDE.md und dem Besitzer den Kontaktbogen
    zeigen.

## Nicht tun

- Kein reines `#000000` oder `#FFFFFF` in Flächen. Kontur ist getönt, Licht endet bei 0xFA bis 0xFC.
- Keine halbtransparenten Kantenpixel und keine Kantenglättung. Alpha nur für Funkel-Schimmer.
- Kein Dithering. Rauschen ist Helligkeitsflimmern je Pixel, kein Schachbrett.
- Keine großen glatten Flächen über etwa 6 px ohne Stufe, Linie oder Glanz.
- Keine Funkeln gleicher Größe oder gespiegelt angeordnet.
