# SMP
Zurück: [[Welten und Modi]]

- PvP-Modus mit viel Geld. Addon **KubySMP** (Kampf, Duelle, Kopfgelder, Trophäen/Ligen, Turniere, Raid-Versicherung);
  über `PvpApi` vom Kern getrennt.
- Befehle: `/duell`, `/turnier`, `/bounty`, `/bounties`, `/trophaeen`, `/versichern`, `/rtpqueue` (Duo-RTP),
  `/battlepass`, `/ranking`, `/xpshop`, `/kristaltrade` (Ancient Debris → End-Kristalle).
- Werte: Raid-Versicherung max 50.000 Auszahlung, 1 Auszahlung/Tag, nur selbst gesetzte Kisten; Trophäen Nullsumme
  mit Kill-Sperre gegen Farmen.
- **Stats** (`/skills`, 14.12.2026, Lucas Wunsch, „nur für SMP“): acht Werte mit Kuby-XP steigern, zweiter Klick
  bestätigt. Je Wert 5 bis 12 Stufen (Luca). Stärke (+2 %/Stufe, 12), Verteidigung (+1 Rüstung, 6), Leben (+1 Herz, 10 =
  eine ganze Leiste, Lucas Grenze), Geschwindigkeit (5 Stufen, Ende = Speed II, Luca: „Speed 2 oder 3“), Ausdauer (10,
  Hunger-Vorrat bis zu einer zweiten Hungerleiste, Lucas Idee), Lungenvolumen (8, 3x Luft), Flugkunst (12, Elytra höchstens
  1,75x, Lucas Grenze seit 15.12., vorher 7 Stufen und 1,25x; kein Schub über 6 Blöcke/Tick), Abbautempo (9, +45 %, meine Idee). Wirkt nur im SMP (flüchtige Attribut-Modifikatoren), **nicht in Duellen und Turnier-Matches** (Luca 14.12.). Code `KubySMP` `SkillService`, `SkillScreen`.
  - **Lauftempo wählbar** (15.12.2026, Luca: „Aus oder Speed 1“): Knopf „Umschalten“ unten im Stats-Fenster (Truhe: Zucker auf Platz 24) und `/skills tempo aus|speed1|speed2|voll|1-5`. Reihe: Aus, jede gekaufte Stufe (+8 %), Speed I (+20 %) ab Stufe 3, voll, wieder Aus. Gespeichert als `tempo` (Prozent) in skills.yml; ein neuer Tempo-Kauf setzt wieder auf voll.
  Kosten 500 bis 35.000 XP je Stufe. Stand: im Spiel zu prüfen (Elytra-Gefühl, Vorrat-Anzeige).
- **Spawner-System** (15.12.2026, Luca: „Smartspawner-Prinzip im Skyblock-Generator-Style“, nur SMP): Spawner lassen keine
  Mobs frei, Drops und Erfahrung landen im Lager (Rechtsklick, `/spawner`). Stapeln bis 64, Stufen 1–10 (Geld), Silber/Gold/
  Diamant (Juwelen; Gold/Diamant verkaufen automatisch erst bei vollem Lager, Luca), Abbau nur mit Behutsamkeit (Stapel, Stufe, Qualität bleiben im Item), gehört Setzer + SMP-Team,
  alle Spawner umgestellt (auch Dungeons, Luca). Code Kern `spawner/*`, Daten `spawners.yml`, Werte `spawner.*`. Bilder
  `tools/build_spawner_art.py` warten auf Lucas Freigabe. Stand: im Spiel zu prüfen (Preise, Tempo).
- Kits Mitglied (30 Min), VIP, Ultimate, Warrior, Legend (bis 240 Min). Siehe [[Ränge und Kits]].
- Menü: rote Kacheln (Duelle, Turnier, Trophäen, Versicherung, Stats, Battlepass, Duo-RTP). Guide `/guide` (12 Seiten).
- Prüfung auf Exploits v1.42 (Kampf-Logout-Dupe, Markt, Orders, Kristall-Tausch, Versicherung behoben).
- Stand: Test im Spiel offen (Beta-Checkliste: Kampf, Duell, Turnier, Kopfgeld, Versicherung, Trophäen, Handel).

Verwandt: [[Battlepass und Skypass]] · [[Shops und Währungen]]
