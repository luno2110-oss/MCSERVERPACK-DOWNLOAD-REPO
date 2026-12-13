# Kisten und Schlüssel
Zurück: [[🏠 Start]] · Wunsch: [[Offene Wünsche#Kisten-Menü]]

## Zweck und Mechanik
- Eigene Kisten statt Phoenix Crates. **Virtuelle Schlüssel** je Modus (`/keys`, `/crate`), Kisten am Spawn
  (`/keys kiste set <id> [modus]`, `remove`, `list`), Vorschau mit Chancen.
- **Je Modus 7 Kisten** (21 gesamt): Survival Vote, Keyall, Selten, Episch, Legendär, Farm, Kosmetik · SMP … Kampf statt
  Farm · Skyblock … Insel statt Farm. Stufen: häufig ≥ 15 %, selten 5–15 %, episch 1,5–5 %, < 1,5 % → Ansage an alle.
- **Schlüsselarten** (`keys.types`): keyall, vote, selten, episch, legendaer, farm, kosmetik, kampf, insel (mit Farbe).
- Gewinnarten: `coins`, `tokens`, `item`, `xp:N`, `booster:xp|sell|cashback:Faktor:Min`, `tag:<Titel>` (doppelt =
  10 Juwelen), Flächen-Werkzeuge `area=3|5`, Kosmetik.
- **Schlüssel kostenlos erspielbar** (Wunsch Luca: „viele Wege kostenlos, dazu gegen Juwelen“): Quests, Tagesbelohnung
  (Tag 3/7/14/21/30), Battlepass/Skypass, Farmpass-Wochenkiste, Spielzeit, Glücksrad, XP-Shop, Juwelenshop. SELFTEST
  prüft: jede Key-Art kostenlos erreichbar und (außer Vote) kaufbar.
- **Keyall-Timer** (Scoreboard-Anzeige, `keyall`).

## 3D-Modelle (7)
- Elemental: Feuer (Legendär), Wasser (Episch), Wind (Selten), Erde (Farm/Kampf/Insel); zweite Reihe grün (Vote),
  rot-gold (Keyall), lila (Kosmetik). Block wird Barriere, Modell als ItemDisplay darüber (`crates.yml` →
  `ausrichtung`).
- Einstellungen: `crates.<modus>.<id>.modell`, `crates.modelle`, `crates.modell-groesse`, `crates.modell-drehung`.
- Dateien: `tools/build_crate_models.py`, `tools/bbmodel_to_java.py`, Quellen `tools/assets/crates_elemental`,
  `tools/assets/crates_series`; Pack `kuby:crate/<element>_block|_key`.
- Animationen (shake/open/jump) liegen in den .bbmodel, **noch nicht eingebaut**.

## Kino-Szene
- Für Juwelen-Schlüssel (episch, legendär, kosmetik) – **zur Beta aus** (`crates.cutscene.aktiv: false`), unfertig.

## Stand
- Inhalt fertig; **im Spiel prüfen**: Größe/Ausrichtung der Modelle. Offen: Admin-Kisten-Menü (siehe Wunsch).

Verwandt: [[Shops und Währungen]] · [[Battlepass und Skypass]] · [[Kino-Engine]] · [[Cosmetics, Pets und Möbel]]
