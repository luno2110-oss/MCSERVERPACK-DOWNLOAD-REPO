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
| 3D-Kit für neue Motive | `tools/icon_db/kit3d.py` (Grundkörper, 3/4-Ansicht, Fugen, Lichtkanten), Motive `gpt_motive3d.py` |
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
2. **Neues Motiv als 3D-Körper** mit `kit3d.py`, die Motive stehen in `gpt_motive3d.py`. Der Besitzer hat die
   erste, flach gezeichnete Fassung abgelehnt: „Form und Perspektive am Ziel vorbei“. Die Regeln dafür:
   - Ansicht wie im Bogen:
     - Kästen mit `yaw` 30 und `pitch` 24: Deckel hell, Front mittel, Seite dunkel;
     - runde Dinge leicht von oben (`pitch` 14 bis 18), damit Öffnung und Dicke sichtbar sind (Krone, Pokal);
     - flache Dinge (Herz, Stern, Ticket) mit `rot` gedreht und gekippt.
   - Körper prall bauen: Kantenradius `r`, Herz und Stern ausgezogen mit großem `r`.
   - `part` trennt Teile. Zwischen Teilen setzt das Kit automatisch eine dunkle Fuge, an außen liegenden Knicken eine
     Lichtkante.
   - Muster (Bretter, Ziegel, Rillen) über `lines`, zum Beispiel `planks(...)`, mit `skip` einmal brechen.
   - Größe über `scale`, bis das Motiv 34 bis 42 px füllt wie der Bogen.
   - Danach Funkeln setzen und `render(noise=8..10, fase=(0.05, -0.03))`. Die Fase im Bild ist nur noch ein Hauch,
     die Form kommt aus dem Licht.
   - Perforation und feine Muster nicht im Takt von 2 px, sonst meldet die Prüfung Dithering.

Die erste 2D-Fassung ist zum Vergleich in `tools/icon_db/gpt/vorher_nachher.png` festgehalten.

Stand der neuen Icons: 15 Varianten mit 0 Abweichungen, 8 neue Motive (3D) ohne Fehler. Die kleinen Abweichungen
betreffen die Kontur (etwas vollständiger als im Bogen) und das Rauschen (etwas ruhiger).
