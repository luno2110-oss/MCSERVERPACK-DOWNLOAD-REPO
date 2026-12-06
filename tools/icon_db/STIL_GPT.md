# Icon-Bogen des Besitzers („So sollen unsere Icons aussehen“)

Stand 06.12.2026. Der Besitzer hat einen Bogen mit 55 Icons geschickt (mit ChatGPT erstellt) und festgelegt: **so sollen
unsere Icons aussehen.** Dieser Bogen ist ab jetzt die Hauptreferenz für neue Icons. Die Juwelenshop-Analyse
(`STIL_JUWELEN.md`) bleibt gültig, denn die Messwerte beider Sätze liegen sehr nah beieinander.

## Dateien

| Was | Wo |
|---|---|
| Originalbogen | `tools/assets/gpt_icons/quelle/bogen_1.png` (2172 x 724, hochskaliert, weiche KI-Kanten) |
| 55 Icons, pixelgenau | `tools/assets/gpt_icons/art_<name>.png`, ausgeschnitten mit `tools/extract_gpt_icons.py` |
| Messwerte | `tools/icon_db/gpt/analyse.json`, `ANALYSE.md` (`python3 tools/icon_db/analyze_icons.py --satz gpt`) |
| Neue Icons im Stil | `tools/icon_db/gpt_neu.py` -> `tools/icon_db/gpt/neu/`, Kontaktbogen `tools/icon_db/gpt/uebersicht.png` |
| Prüfung | `python3 tools/icon_db/icon_check.py neu.png` (Standard-Referenz ist jetzt dieser Bogen) |

Der Ordner `tools/assets/gpt_icons` steht **nicht** in `build_jewelshop.SETS`. Ins Pack kommt erst etwas, wenn der Besitzer
es freigibt.

## Ausschneiden

Ein Original-Pixel ist 3,22 Bildpunkte groß (FFT der Helligkeitskanten, x und y gleich). Das Verfahren je Icon:

1. Rasterphase suchen: Kanten liegen auf Zellgrenzen.
2. Mitte jeder Zelle per Median lesen.
3. Hintergrund `#211810` wird durchsichtig.
4. Zellen, die **dunkler** als der Hintergrund sind, sind halb getroffene Kontur und bleiben stehen. Ohne diese Regel
   fehlt die Kontur an 40 % des Randes.

## Was den Stil ausmacht (gemessen, Mittel über 55)

- **Größe 26 bis 45 px**, meist 35 bis 40, Füllgrad 0,65. Kästen in 3/4-Ansicht: Deckel hell, Front mittel,
  Seite dunkel.
- **Kontur 1 px**, fast schwarz und nach dem Material getönt:
  - Gold und Holz `#150B05`;
  - Violett `#1C0725`;
  - Stahl `#111217`;
  - Rot `#1C0604`.
  Dunkler Randanteil 0,60 (Juwelenshop 0,82). Die Kontur ist fast überall geschlossen, kleine Lücken bleiben nur, wo
  helles Licht auf die Kante trifft.
- **Fase weicher als im Juwelenshop**: innen oben im Mittel +29 (Juwelenshop +38). Im Kit heißt das:
  `render(fase=(0.10, -0.06))`.
- **Farben:**
  - gemeint sind 39 Farben je Icon, Rauschen 8,8 RGB;
  - Rampen satt bis zur vorletzten Stufe, Licht creme bzw. eisweiß;
  - Gold wandert um +33° im Farbton (wie Juwelenshop);
  - Holz ist helles Orange-Gold (`holz_hell`), Fugen dunkelbraun.
- **Innenlinien 0,15** (weniger als Juwelenshop 0,25), dafür mehr Glanz (0,066) als kurze helle Ketten an der Lichtkante.
- **Detail 0,44**, Fleckgröße 1,7 px, Einzelpixel-Anteil 0,47: dicht, aber jede Fläche hat 2 bis 3 klare Stufen.
- **Symmetrie:** Form 0,84, Farbe 0,25. Werkzeuge liegen schräg (Schlüssel, Spitzhacke, Angel), deshalb ist die Form
  dort asymmetrisch.
- **Funkeln:**
  - nur bei Wertvollem (Edelsteine, Bücher, Schlüssel, Laterne, Feuer);
  - 4-Spitzen-Sterne in 7, 5 und 3 px;
  - ein Kern in der Farbe des Motivs.
- **Leuchten:**
  - Laterne, Lagerfeuer und Buch leuchten von innen;
  - die Teile nahe der Mitte werden heller;
  - leuchtende Teile haben keine Kontur.

## Zwei Wege zu neuen Icons

1. **Farbvariante** (`recolor` in `gpt_neu.py`): Eine Farbfamilie eines Bogen-Icons wird nach dem Helligkeitsrang auf
   eine andere Rampe gelegt. Kontur, Fase, Glanz und Rauschen bleiben original. Das ist der beste Weg, wenn das Motiv
   schon existiert, etwa Kistenschlüssel je Seltenheit, Tränke, Geschenke oder Banner. Die sehr dunkle Stufe einer Rampe
   weglassen (`amethyst_hell`), sonst kippt der Stein in Linien.
2. **Neues Motiv** mit `juwelen_kit`:
   - Rampen `holz_hell`, `eisen` und `leder` kommen aus dem Bogen;
   - `fill` mit `amp` 0,25 bis 0,35 (weiche Wölbung);
   - `render(noise=10, fase=FASE)`;
   - große glatte Flächen (Herz, Stern, Ticket) mit `noise=8`, sonst erkennt die Prüfung Dithering.

Stand der neuen Icons: 15 Varianten mit 0 Abweichungen, 8 neue Motive ohne Fehler. Die kleinen Abweichungen betreffen
meist die Kontur, die etwas vollständiger ist als im Bogen.
