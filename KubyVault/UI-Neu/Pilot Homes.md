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
