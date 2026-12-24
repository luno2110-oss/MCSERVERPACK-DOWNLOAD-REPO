# Battlepass und Skypass
Zurück: [[🏠 Start]]

- **Battlepass** (SMP, `/battlepass`) und **Skypass** (Skyblock, `/skypass`): je 100 Stufen, Free + Premium.
  Survival hat stattdessen den **Farmpass** (siehe [[Survival]]).
- Werte (`battlepass`): Season-Start 2026-10-01, 90 Tage, **Premium 1.000 Juwelen** (rückwirkend), **Stufe kaufen 100
  Juwelen**, 250 Punkte je Stufe, täglich 4 und wöchentlich 6 Aufgaben (Wechsel 00:00 / Montag).
- Aufgaben-Typen: Kills, Abbau, Drops, Sammeln … (Pools `quests-daily`, `quests-weekly`).
- Belohnungsart `KEY`: Free abwechselnd Vote/Selten/Kampf bzw. Insel/Keyall, Premium bis Legendär (Stufe 50: 1x,
  Stufe 100: 2x).
- Dialog: Kopf mit Ticket, Season-Restzeit, Reiter Belohnungen (7 Stufen je Seite), Aufgaben, Premium. Ohne Pack
  Truhen-Menü. Editor: `gui/BattlepassEditorMenu.java`.
- Grafik: `tools/build_battlepass.py`, `extract_battlepass.py`, `build_skypass.py`, Assets `tools/assets/battlepass`.
- Referenz: Release „Referenzen2“ (Chaos SMP, nur Aufbau übernehmen).
- Stand: fertig, Test im Spiel offen.

Verwandt: [[SMP]] · [[Skyblock]] · [[Kisten]]

## UI 2.0 (23.12.2026)
Im SMP neues Aussehen aus dem Archiv von Astra, siehe [[Pilot Battlepass und Quests]] (seit 23.12. in `main`).
- **Premium +** (im Juwelenshop, `jewelshop-smp.battlepass-plus`, [[Pilot Juwelenshop]]): Premium und 25 Stufen für 2.200 Juwelen, Upgrade für 1.450, einmal je Saison.
