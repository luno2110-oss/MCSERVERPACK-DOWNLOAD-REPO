# NPCs und Personal
Zurück: [[🏠 Start]]

## Figuren
- **Casino-Personal** (`/casino npc <rolle> [variante]`): Kasse, Croupier, Dealer, Losbude, Chip-Shop, Barkeeper
  (`/casino barkeeper [1|2]`), **DJ Mia** (blond, graue Strickjacke; öffnet Musik). Animationen: Kasse zählt Scheine,
  Barkeeper poliert Gläser, Mia wippt, Dealer laufen im Bereich.
- **Leute im Casino**: Figuren-Baukasten `tools/build_people.py` (6 Hauttöne, 12 Frisuren, Bärte, Anzüge, Kleider …),
  29 Figuren; Security, Gäste, die trinken, sitzen, telefonieren, verzweifelt sind (`casino/People.java`,
  `resources/people.txt`). KI-Gäste an Tischen.
- **Vincent**: Rundgang-Führer im Casino (Stimme ElevenLabs „Leander“, Sätze `sounds/tour/*.ogg`).
- **Voicelines**: 30 Sätze in 7 Stimmen, positional; **im Beta-Modus stumm** (Luca 08.12.).
- **Modus-NPCs** im Hub (`/kp modusnpc …`), **Fischhändler**, **Priester** (`/kp heiraten priester`), **Bankier**
  (`/kp bank bankier`), **Nebenquest-Figuren** (Fischer Fritz, Bäuerin Berta, Schmied Bruno, Wächterin Wanda,
  Holzfäller Hans … 9 gesamt).
- **Deko**: Discord-Statue Wumpus (`/kp deko discord`, `tools/build_wumpus.py`), Schwert im Stein.
  - Wumpus bewegt sich seit 13.12.2026 nach Lucas Blockbench-Animation (`tools/assets/kuby_models/wumpus.bbmodel`):
    Die gespeicherte Figur trägt die Teile (Kopf, Rumpf, Arme, Beine, Ohren, Augen, Deko), die beim Laden entstehen
    und nicht gespeichert werden (`service/WumpusRig.java`, Daten `resources/deco/wumpus_rig.json`). Seit 13.12. abends mit
    gespiegelten Keyframes wie in Blockbench (vorher liefen Drehungen um X/Y verkehrt herum).
    Bewegt wird nur, wenn ein Spieler im Umkreis von 64 Blöcken ist. Neue Animation in Blockbench → `build_wumpus.py`
    neu laufen lassen (baut Teile und JSON, braucht Pillow).
  - **Neues Modell 13.12.2026** (Luca: „Ersetzte das Alte Wumpus Model mit diesem hier inklusive animationen“,
    wumpus_npc.bbmodel, Blockbench 5): sechs Animationen. `idle` läuft in Schleife, alle 12–30 s eine der anderen
    (animation, look_around, cheer, dance zweimal, bow), Übergänge weich. Auch der Rumpf bewegt sich, darum zeigt die
    Statue selbst ein leeres Modell (`wumpus_koerper`). Gemeinsame Technik für bewegliche Modelle: `tools/rig_build.py`
    (Python) und `service/RigData.java` (Plugin, auch für die Kisten gedacht).

## Dateien
- `casino/CasinoNpc.java`, `DealerAnim.java`, `People.java`, `service/ModeNpcService.java`,
  `tools/add_npc_voice.py`, `tools/add_tour_voice.py`, `tools/build_skins.py`.

## Stand
- Ungetestet im Spiel (CI-Bilder vorhanden). Offen: „Vincents Sprachaufnahmen“ (Taskliste).

Verwandt: [[Casino]] · [[Kino-Engine]] · [[Changelog und Einführung]]
