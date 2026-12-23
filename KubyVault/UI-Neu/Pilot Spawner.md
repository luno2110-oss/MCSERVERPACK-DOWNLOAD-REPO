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
