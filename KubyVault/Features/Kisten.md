# Kisten und Schlüssel
Zurück: [[🏠 Start]] · Wunsch: [[Offene Wünsche#Kisten-Menü]]

## Zweck und Mechanik
- Eigene Kisten statt Phoenix Crates. **Virtuelle Schlüssel** je Modus (`/keys`, `/crate`), Kisten am Spawn
  (`/keys kiste set <id> [modus]`, `remove`, `list`), Vorschau mit Chancen.
- **18 Kisten** (Luca 13.12.2026: „SMP soll 10 Crates besitzten Survival soll nur 5 Besitzten Skyblock soll nur 3
  haben“): Survival Vote, Keyall, Selten, Episch, Legendär · SMP Vote, Keyall, Selten, Episch, Legendär, Kampf,
  Kosmetik, Mythisch, Astro, Spawner · Skyblock Vote, Insel, Legendär. SELFTEST prüft die Anzahl. Stufen: häufig ≥ 15 %, selten 5–15 %, episch 1,5–5 %, < 1,5 % → Ansage an alle.
- **Schlüsselarten** (`keys.types`): keyall, vote, selten, episch, legendaer, farm, kosmetik, kampf, insel, mythisch,
  astro, spawner (farm/kosmetik bleiben für alte Bestände). **`keys.ersatz.<modus>`** („alt=neu“) tauscht Schlüssel für
  Kisten, die es im Modus nicht gibt (`KeyService.resolve`, z. B. Skyblock selten → insel).
- **Weggefallene Kisten:** `crates.entfernt` + `crates.inhalt-version` 3 löschen sie aus der Server-Config, setzen die
  Schlüssel-Listen neu und räumen alte Plätze am Spawn (Barriere → Luft).
- Gewinnarten: `coins`, `tokens`, `item`, `xp:N`, `booster:xp|sell|cashback:Faktor:Min`, `tag:<Titel>` (doppelt =
  10 Juwelen), Flächen-Werkzeuge `area=3|5`, Kosmetik, Spawner `item:SPAWNER:1:mob=zombie` (`SpawnerItemListener`:
  Tier beim Setzen, mit Behutsamkeit abbaubar).
- **Schlüssel kostenlos erspielbar** (Wunsch Luca: „viele Wege kostenlos, dazu gegen Juwelen“): Quests, Tagesbelohnung
  (Tag 3/7/14/21/30), Battlepass/Skypass, Farmpass-Wochenkiste, Spielzeit, Glücksrad, XP-Shop, Juwelenshop. SELFTEST
  prüft: jede Key-Art kostenlos erreichbar und (außer Vote) kaufbar.
- **Keyall-Timer** (Scoreboard-Anzeige, `keyall`).

## 3D-Modelle (18, je Kiste eins)
- Zuordnung (13.12.2026, „jede Crate ihr eigenes Model“): Survival Vote grün, Keyall rot-gold, Selten Wind, Episch
  Wasser, Legendär Feuer · SMP Kampf Erde, Kosmetik lila, Legendär **Drache**, Mythisch **Royal**, Astro **Chronos**
  (Kisten V5) · Skyblock Insel **Sakura**. Kisten VII (Luca 13.12., Kuby-Seven.zip, `tools/assets/crates_v7`): SMP Vote
  **Grove**, Keyall **Honey**, Selten **Abyss**, Episch **Phantom**, Spawner **Kitsune**, Skyblock Vote **Yule**,
  Legendär **Phoenix** (Zuordnung von Claude gewählt, Luca kann sie mit `modell` ändern). Die früheren Farbvarianten
  (`tools/assets/crates_varianten`) sind damit überholt. Seven-FX.json schlägt Partikel je Kiste vor (noch nicht
  eingebaut), Emissions-Masken gehen in Java-Modellen nicht.
- Elemental: Feuer (Legendär), Wasser (Episch), Wind (Selten), Erde (Farm/Kampf/Insel); zweite Reihe grün (Vote),
  rot-gold (Keyall), lila (Kosmetik). Block wird Barriere, Modell als ItemDisplay darüber (`crates.yml` →
  `ausrichtung`).
- Einstellungen: `crates.<modus>.<id>.modell`, `crates.modelle`, `crates.modell-groesse`, `crates.modell-drehung`.
- Dateien: `tools/build_crate_models.py`, `tools/bbmodel_to_java.py`, Quellen `tools/assets/crates_elemental`,
  `tools/assets/crates_series`; Pack `kuby:crate/<element>_block|_key`.
- **Animationen (seit 13.12.2026):** alle 18 Modelle bewegen sich (`tools/build_crate_rigs.py` → Teile im Pack +
  `resources/crates/rig_<modell>.json`, Plugin `service/CrateRigs.java` mit `RigData`). Ruhe: `idle` (V5 und VII),
  Wackeln (`shake`, einmal alle 5–9 s) bei Spieler mit passendem Schlüssel in 5 Blöcken, `open` beim Öffnen (Deckel
  bleibt offen, solange die Belohnung läuft, schließt langsam). Matrizen über `RigData.transform`, nie
  `setTransformationMatrix` (taumelte, Luca 13.12.: „komplett Kaputt“). Keyframes gespiegelt einlesen wie
  Blockbench (Drehung −x/−y, Verschiebung −x; sonst Deckel durch den Korpus, Lucas Analyse 13.12.). Öffnen: normal
  `full`, seltener Gewinn Wackeln + `open_shaking`/`open_jumping`, Schleichen/Kino `open`; im Stehen ab und zu `360`. Aus mit
  `crates.animationen: false`. Prüfen: `tools/preview3d/rig_preview.py` + `blender_render.py` (Teile-Liste).

## Schlüssel-Bilder (seit 15.12.2026)
- Luca: Kuby-Keys.zip, 20 Schlüssel von GPT (64 px, Design unverändert übernehmen). Quelle `tools/assets/keys_gpt`,
  Bau `tools/build_key_icons.py` (im Pack-Bau): Item-Modelle `kuby:keys/<name>_key`, Menü-Icons `KEY_<NAME>`.
- **Zuordnung = Modell der Kiste** (`CrateService.keyArtOf`): Survival Vote pink_green, Keyall red_golden, Selten wind,
  Episch water, Legendär fire · SMP Vote grove, Keyall honey, Selten abyss, Episch phantom, Legendär dragon, Kampf earth,
  Kosmetik purple_light_purple, Mythisch royal, Astro chronos, Spawner kitsune · Skyblock Vote yule, Legendär phoenix,
  Insel sakura. **astro** und **frost** ohne Kiste. Ändern: `crates.<modus>.<id>.schluessel: astro`.
- Für Schlüssel-Arten ohne Kiste: `KeyService.art(modus, art)` nimmt keys.ersatz und sonst die erste Kiste mit der Art.
- Gezeigt in /keys, Vorschau, Öffnen-Animation, XP-Shop, Juwelenshop, Battlepass/Skypass, Tagesbelohnung,
  Glücksrad-Hauptgewinn, Survival-Event-Shop. Übersicht: `tools/assets/keys_gpt/zuordnung.png`.

## Kino-Szene
- Für Juwelen-Schlüssel (episch, legendär, kosmetik) – **zur Beta aus** (`crates.cutscene.aktiv: false`), unfertig.

## Stand
- Inhalt fertig; **im Spiel prüfen**: Größe/Ausrichtung der Modelle. Offen: Admin-Kisten-Menü (siehe Wunsch).
- 13.12.2026 repariert: Modelle verschwanden, wenn der Bereich entladen wurde (nicht gespeichert, nur beim Start
  gesetzt) → `restoreMissing` setzt sie alle 2 s neu. Rot-gold und Lila waren aus Blockbench-„free“ (Mitte 0) und mit
  Hitbox-Würfel umgewandelt → `bbmodel_to_java.py` verschiebt jetzt und lässt „hitbox“ weg.
- Prüfen ohne Spiel: `blender -b --python tools/preview3d/blender_render.py -- <modell> <textur|-> <bild.png>` zeigt
  Fehler wie Streifen oder Versatz sofort.
- **Neu (13.12.):** vier Kisten V5 von Luca (Kuby-V5.zip: Sakura, Dragon, Royal, Chronos), je ~600–700 Würfel, frei
  gedreht (geht ab 1.21.11), sechs Animationen (shake, open, open_shaking, full, 360, idle). Noch nicht eingebaut.

Verwandt: [[Shops und Währungen]] · [[Battlepass und Skypass]] · [[Kino-Engine]] · [[Cosmetics, Pets und Möbel]]
- 14.12.2026: ItemDisplay-Eigendrehung (180° um Y) ausgeglichen, `RigData.display()`: Deckel am hinteren Scharnier, Flügel bleiben an den Haltern. Die 360-Drehung (Clip `360`, alle 25–45 s, wenn niemand mit Schlüssel nah ist) ist gewollt.
- 14.12.2026: Steuerung nur noch `idle` (Schleife) und `open` (Luca). `shake`, `360`, `full`, `open_shaking`, `open_jumping` bleiben in den Rigs, werden aber nicht gestartet (`CrateRigs.CLIPS`).
- 14.12.2026: `/keys giveall [Anzahl]` und Kadmin › Server › „Alle Kisten-Keys“: allen Spielern (auch offline) je Kiste und Modus Schlüssel (`KeyService.giveAllCrates`, Bestätigung nötig).
- Kisten zittern nach dem Öffnen (21.12.2026, Luca): Quaternion-Vorzeichen sprang bei weit offenem Deckel, jetzt `CrateRigs.sameHemisphere`.
- Das Zittern blieb trotzdem (Luca 23.12.2026). Eigentliche Ursache: `setInterpolationDelay` wurde jeden Tick geschickt, auch bei
  stehendem Deckel, und der Client spielte die letzte Bewegung immer wieder ab (nachgerechnet: 3 bis 17 px Ruckeln bei allen 18
  Kisten). `CrateRigs.show` schickt jetzt nur noch geänderte Haltungen, auch für den Wumpus. Im Spiel noch nicht bestätigt.
