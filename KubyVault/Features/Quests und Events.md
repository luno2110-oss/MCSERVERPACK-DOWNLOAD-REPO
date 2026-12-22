# Quests und Events
Zurück: [[🏠 Start]]

- Quests je Modus getrennt (`quests.yml`, `quests-smp.yml`, `quests-skyblock.yml`, Fortschritt `questdata[-modus].yml`).
  Survival: 3 Tages- aus 17, 3 Wochen- aus 10, Geschichte 15 Kapitel, 7 Meilensteine, Team-Quests, geheime Quests.
  Wechsel 00:00 (Referenz 06:00 – bewusst anders). Key-Belohnungen (9. Feld `key:art:N`), Serie 3/7/14/30/60/100 Tage.
- `/quest [daily|weekly|haupt|meilensteine|team|neben|event|box|streak|top|hilfe]`, `/quest gui`, Admin `/quest reload`.
  Dialog mit roten Ausrufezeichen bei abholbaren Belohnungen.
- Nebenquests `/sidequests`: 9 Figuren (`sidequests.yml`).
- **Events** (`plugins/KubySurvival/events/<id>.yml`): Halloween (23.10.–1.11., 12 Kapitel, Candy Corn, Candy-Shop),
  Silvester, Weihnachten, Ostern, Valentinstag … Admin `/kp event presets|laden|auto|stop|an|aus|sammeln|regen|
  feuerwerk|reset`. Grafik `tools/build_event_art.py`, `build_event_items.py`.
- Weitere Fortschritts-Systeme: Erfolge `/erfolge` (14 Standard), Spielzeit `/playtime` (57 Stufen Survival),
  Tageskalender `/daily` (30 Felder), Tagespot `/dailypot`, Votes `/vote` (2 Juwelen + 250 Coins/Vote, Serien-Bonus).
- Offen: Gnadentag als Option; Event-Sammeln im Spiel prüfen.

Verwandt: [[Survival]] · [[Kisten]] · [[Menü-Übersicht]]

## UI 2.0 (23.12.2026)
Im SMP neues Aussehen aus dem Archiv von Astra, siehe [[Pilot Battlepass und Quests]] (Zweig `ui2-battlepass`).
