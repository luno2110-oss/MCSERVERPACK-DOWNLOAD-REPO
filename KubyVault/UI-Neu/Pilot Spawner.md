# Pilot: Spawner im SMP (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Battlepass und Quests]] · Feature: [[SMP]]

Fünftes Archiv von ChatGPT Astra: `Kuby-Spawner.zip` (23.12.2026). Vier Menüs mit 19 Ansichten: Übersicht (`/spawner`),
Spawner-Shop, Lager eines Spawners (Rechtsklick) und Drop-Filter.

## Wo es liegt
- Zweig `ui2-spawner` (baut auf `ui2-battlepass` auf), seit 23.12.2026 in `main` (Luca: „passt, merge es in main“).
- `spawner/SpawnerPanel` zeichnet, `spawner/SpawnerScreen` liefert Daten und Klicks. An Preisen, Rechten, Sortierung und
  Lager (`SpawnerService`) wurde nichts geändert.
- `ui/Ui2` nimmt jetzt einen Bildersatz: `new Ui2("Spawner", "spawner/")`.
- Pack: `tools/assets/ui2/spawner/pack/`, Namen im Code `spawner/<name>`. Käfige `cage_<Qualität 0..3>_<tier>` (26 Tiere),
  Drops `item_<material>` (17 px) und `loot_<material>` (29 px). Flächen-Zeichen ab `U+F6C5`, frei noch bis `U+F7AF`.

## Zweite Fassung (Archiv `Kuby-Spawner-Claude.zip`, 25.12.2026)
- Zweig `ui2-spawner2` (baut auf `ui2-battlepassbanner` auf). Auftrag und Referenz: `tools/assets/ui2/spawner/`
  (`Archiv-Auftrag.md`, `Glut.md`, `Banner.md`, `Layout.java`, `ui/glut.js`, `ui/mine.js`).
- **Neu:** Käfige mit offenen Seiten, darin Glut und Funken (Schleife 8 s, jeder Käfig versetzt). Kristallmine mit Wasser, Fackel,
  Laternen, Fernlore, Kristallglanz und Staub (Schleife 16 s) bei leeren Ansichten, im Filter und im Lager.
- **Neu:** Symbole `control_…`, Drops wie im Inventar in drei Größen (`small_` 11, `item_` 17, `loot_` 29 px).
- **Übersicht:** eine breite Taste „Alle verkaufen“. „Alle einsammeln“ und „Alle Erfahrung“ gibt es dort nicht mehr (Vorgabe von
  Astra), im Lager des einzelnen Spawners geht beides weiter.
- **Technik:** keine Bildfolgen. Der Text-Shader rechnet Glut (Art 8) und Mine (Art 9) aus der Uhr des Clients (`GameTime`) in voller
  Bildrate. Im Pack liegen nur 106 Käfige (Bild, helle Stufe, Maske) und 3 Minen (Bild, Lichtkarte, Laternen), zusammen 5 MB.
  Bauen: `tools/build_ui2_spawner.py`. Nach einem neuen Entwurf erst `mine/ausgabe.py`, dann `build_ui2_spawner.py uebernehmen`.
- **Einbau:** `Canvas.liveArt` legt den Effekt in genau die Zeile und Ebene des Standbilds. Clients ohne Bewegung (andere
  Version, Bedrock, ohne Pack) sehen das Standbild.

## Gelernt
1. **Kasten, Karten und Käfige übereinander:** Der Rahmen lässt sich nur 53 px verschieben. In der Übersicht liegen vier
   Ebenen darauf, deshalb hat dieser Satz einen eigenen Rahmen mit 54 px hohen Teilen (`rahmen_hoch`), und Kasten und
   Banner sind so geteilt, dass jede Kartenreihe eigene Teile hat (`SPLIT` in `tools/build_ui2_menu.py`).
2. **Bilder können unten aufgefüllt sein:** `Canvas.ui2Art` prüft jetzt die sichtbare Höhe, nicht die des ganzen Bildes.

## Abweichungen von der Vorlage
- Mehr als 10 Drops im Filter (nur über die config möglich): Seiten statt Überlauf.
- Tiere und Drops ohne Bild von Astra (nur über die config möglich) bekommen das alte Bild.
- Überschrift „YOUR SPAWNERS“ auf Englisch ist in der UI-Schrift geschrieben, dafür lag kein Bild im Archiv.
- Hover-Texte zeigen, was in der Karte gekürzt ist: genaue Werte, Ort, alle Drops, Plätze.

## Stand
- 23.12.2026: eingebaut. Lokal geprüft: alle 19 Ansichten ohne abweichenden Pixel, Klickflächen vollständig, alle 26 Tiere in
  4 Qualitäten, deutsch und englisch, Extremwerte. Hauptmenü, Homes, Battlepass und Quests unverändert. Im Spiel noch
  nicht geprüft.
- 25.12.2026: zweite Fassung eingebaut, am selben Tag in `main` (Luca: „Passt“). Geprüft: 19 Ansichten ohne abweichenden Pixel, 189 Ansichten (alle Tiere und
  Qualitäten, deutsch und englisch) ohne verdeckte Teile, Shader auf einer echten Grafikkarte gegen `glut.js` und `mine.js`: im Mittel
  höchstens 0,2 von 255 daneben, 0,1 ms je Bild bei GUI 3. Auf dem Testserver von Luca freigegeben.
