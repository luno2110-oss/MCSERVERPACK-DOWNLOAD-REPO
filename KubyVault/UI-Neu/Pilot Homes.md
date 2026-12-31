# Pilot: Homes (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Hauptmenü]] · Regeln: [[Anforderungen an das Archiv (für ChatGPT)]]

Drittes Menü von ChatGPT Astra: `Kuby-Homes.zip` (22.12.2026), `/homes` in allen Modi. Erstes Archiv, das den Aufbau
als Java-Klasse mitliefert (`HomesLayout`): eine Vorlage, die Seiten entstehen aus den Daten.

## Wo es liegt
- Seit 22.12.2026 in `main` (vorher Zweig `ui2-homes`, von Luca auf dem lokalen Testserver geprüft).
- `gui/HomesScreen` (Daten und Klicks wie vorher), `gui/HomesLayout` (Anordnung aus dem Archiv, nur Package ergänzt),
  `gui/HomesPanel` (zeichnet die Ebenen und hängt die Klicks an). Ohne Pack weiter `HomesMenu`.
- Pack: `tools/assets/ui2/homes/pack/`, eingebaut von `tools/build_ui2_menu.py`. Neue Menüs kommen dort als weiterer
  Eintrag in `SETS` (immer hinten anhängen), im Code heißen die Bilder `homes/<name>`. Rahmen, Schließen-Feld und
  Schrift sind bytegleich mit dem Hauptmenü und werden mitbenutzt.
- Testen: `/homes` oder `/kubytest homes2` (Beispieldaten des Archivs, Klicks nur als Meldung).

## Gelernt
1. **Hohe Bilder teilen:** Das Bild im Kasten „Mehr Homes“ ist 72 hoch. Der Text oben im Kasten zieht es in eine frühe
   Zeile, das unterste Rahmen-Teil kann nicht folgen (höchstens 53 px) und lag darüber. Lösung: im Pack zwei Reihen zu
   36, das Bild selbst bleibt gleich.
2. **Kleine Bilder auffüllen:** Zeichen müssen mindestens 7 GUI-Pixel hoch sein (ascent bis 7), sonst lädt Minecraft
   die ganze Schrift nicht. Der Goldbalken (4 hoch) bekommt beim Packbau unten durchsichtigen Rand. `check_fonts.py`
   findet so etwas.
3. Bilder brauchen keinen eigenen Klick mehr, die Klickreihen mit `MenuArt.HIT` decken jede Fläche ganz ab.

## Stand
- 22.12.2026: eingebaut (Commit da642485). Lokal geprüft: 9 Zustände (0, 5, 9, 30 Homes, kein Platz, lange Namen, Löschen
  markiert, Survival, Englisch) gleich mit dem Aufbau aus den Einzelbildern, alle Klickflächen zu 100 %.
- 22.12.2026 (abends): Luca: „passt overall“. Nach `main` gemergt, Changelog `2026-12-22b`. Live-Server: noch nicht.
- Dabei gefunden (Luca): Mit Rang 30 plus 3 gekauften Plätzen blieb es bei 30. `HomeService.limit` nahm den höheren Wert
  aus Rang und Grundplatz + Bonus. Jetzt `HomeService.total`: Grundplätze oder Rang (der höhere Wert), **dazu
  immer** Voten (+1), /verify (+3), gekaufte Plätze (bis 3), in SMP und Skyblock. Luca: „Ja, auch
  dazuzählen“. Legend kommt so auf 37. Der Farmpass (+2) zählt nur in Survival (Luca: „nur was für Survival“),
  ebenso Markt-Steuer, 15 Markt-Angebote und Casino-Steuer: `KubyPlugins.farmpass(id, modus)`; `HomesMenu` (ohne Pack) hat dafür 6 Reihen.

## Bewegung (31.12.2026, Testzweig `ui2-homes-bewegt`, noch nicht freigegeben)
- Archiv „Homes-Bewegung“ von ChatGPT („Abend am See“), unverändert unter `tools/assets/ui2/homes/licht/` (ohne Vorschau): Rauch und
  Fenster an beiden Häusern, drei Laternen, Schimmer auf dem See, Sterne, Blasen in der XP-Flasche. 13 Motive, 1.040 Einzelbilder.
  Rahmen, Karten, Tasten und Löschen bleiben ruhig.
- `tools/build_ui2_menulicht.py` legt die Sprites `block/fx/mnu/m36` (Haus), `m37` (Mehr Homes) und `m38` (Flasche) an: Bild, darunter die
  Maske (Rot See, Grün Sterne, Blau Nummer des Motivs), darunter je Motiv eine Zeile mit Lage, Raster und Bildnummer je Tick. Anders als
  die Symbole im Hauptmenü (ein Motiv, 200 Ticks) sind so mehrere Motive je Bild und eigene Schleifenlängen möglich. Alle Längen müssen
  in die Runde von 2400 Ticks passen.
- Im Shader Art 7 (`homesLight()`), angebunden in `HomesPanel` über `Canvas.ui2Lit`. Bilder mit mehreren Reihen bekommen dort die Kennung
  180 + Reihe („Mehr Homes“ hat zwei zu 36), einreihige 190 + Platz.
- Standbild ohne Bewegungen (andere Version, kein Pack, `-Dkuby.ui.noParticles=true`): pixelgleich mit vorher.
- Geprüft mit dem Spiel-Shader auf einer echten Grafikkarte: Seite 1, Seite 2 und Löschen, deutsch und englisch, 1.416 Zeitpunkte gegen den
  Entwurf (alle 1.040 Einzelbilder), höchstens 1 von 255 Stufen Abweichung. Klickflächen und Hauptmenü unverändert. Im Spiel noch nicht geprüft.
- Zwischen zwei Ticks läuft das Licht im Spiel weich weiter, der Entwurf rechnet in ganzen Ticks. Beim Vergleichen nur ganze Ticks nehmen.
