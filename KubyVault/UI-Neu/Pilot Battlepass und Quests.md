# Pilot: Battlepass und SMP-Quests (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Homes]] · Features: [[Battlepass und Skypass]], [[Quests und Events]]

Viertes Archiv von ChatGPT Astra: `Kuby-Battlepass-Schatzkammer.zip` (23.12.2026). Enthält zwei Menüs mit 60 Ansichten:
Battlepass (Belohnungen, Aufgaben, Premium) und Quests im SMP (Übersicht, sechs Listen, Gildenhaus, Serie, Rangliste,
Abholbox, Hilfe).

## Wo es liegt
- Zweig `ui2-battlepass`, seit 23.12.2026 in `main` (Luca: „passt, merge es in main“).
- `ui/Ui2`: Zeichenbaukasten nach dem Referenzrenderer des Archivs (Kopf, Reihen, Tasten, Balken, Blättern, mittige
  Banner-Texte). Für die nächsten Menüs von Astra zuerst hier nachsehen.
- `gui/BattlepassPanel` (Daten und Klicks weiter aus `BattlepassScreen`), `quests/QuestPanel` (Zeichnen) und
  `quests/QuestSmp` (Daten), aufgerufen aus `QuestDialogs`. **Skypass sowie Quests in Survival und Skyblock bleiben alt.**
- Pack: `tools/assets/ui2/pass/pack/` (243 Bilder), Namen im Code `pass/<name>`. Zeichen: Flächen ab `U+F600` (frei bis
  `U+F7AF`), Symbole hinter den Homes. Gleiche Bilder wie in früheren Menüs bekommen kein neues Zeichen.
- `ui/AuroraInk` wird erzeugt (sichtbarer Rand je Buchstabe), damit Banner nach dem Schriftbild mittig stehen.
- Testen im SMP: `/battlepass` und `/quest`.

## Gelernt
1. **Ebenen in der Reihenfolge der Vorlage:** Schon überlappende Schatten (Reiter über Karte) verschieben Zeilen. `Ui2`
   legt jede Fläche über alle früheren, die sie berührt, nebeneinander liegende auf dieselbe Ebene.
2. **Große Symbole und Teilung:** Die unterste Reihe einer hohen Fläche darf kein Symbol berühren, das weit oben beginnt,
   sonst liegt der Rahmen darüber. Deshalb eigene Teilungen in `SPLIT` (`tools/build_ui2_menu.py`).
3. **Item-Bilder brauchen immer einen Ersatz:** `Canvas.item` mit Ersatz `null` stürzt ab, wenn das Bild fehlt.
4. **Dateinamen mit „secret“ gehen nicht ins Repo** (Schutzregel in `.gitignore`, gegen Zugangsdaten). Die Symbole heißen
   deshalb `geheim24` und `geheim30`. Vor dem Push `git status --ignored` ansehen.

## Abweichungen von der Vorlage
- Meilensteine lassen sich jetzt verfolgen (Taste gab es im Entwurf, vorher nicht im Code). Spielzeit zählt in Stunden.
- Hilfe: „Die verfolgte Quest steht oben in der Übersicht“ statt „erscheint oben im Spiel“, denn die Leiste am
  Bildschirm zeigt Quests nur in Survival.
- Klick auf die verfolgte Hauptquest blendet sie aus (Übersicht zeigt dann den Rang).
- Zählerstände ab 10.000 kurz („16k/50k“), wenn sie sonst abgeschnitten würden.

## Stand
- 23.12.2026: eingebaut. Lokal geprüft: alle 60 Ansichten ohne abweichenden Pixel zur Vorlage, Klickflächen wie in der
  Vorlage, alle 73 SMP-Aufgaben deutsch und englisch, Extremwerte. Hauptmenü und Homes unverändert. Im Spiel noch nicht
  geprüft.
