# Casino
Zurück: [[🏠 Start]] · Spiele: [[Roulette]] · [[Blackjack]] · [[Slots]] · [[Poker]] · [[Crash]] · [[Glücksrad]] ·
[[Losbude]] · [[Plinko und Pferderennen]] · [[Billard]] · [[Kasse und Chip-Shop]] · [[Technobunker]]

## Zweck und Mechanik
- **Survival und SMP** (SMP seit 21.12.2026, Luca: „Gleiches Gebäude“): **Chip-Konten je Modus getrennt**
  (casino.yml `chips` = Survival, `chips-smp` = SMP; `CasinoService.acct()` wählt nach aktuellem Modus), Tische,
  Jackpot und Regeln gemeinsam. SMP-Spieler behalten ihr SMP-Inventar und bleiben auf dem Casino-Gelände
  (`casino/SmpCasinoGuard.java`: Grenze stoppt, draußen → Casino-Eingang; zurück mit /spawn). Im Casino kein
  Moduswechsel (`ModeService.switchTo`), damit offene Gewinne nicht im anderen Modus landen. Poker, Barkeeper und
  Goldene-Zeit-Ansage gelten für beide Modi.
- Für Bedrock gesperrt (`casino.bedrock-gesperrt: true`). Region `casino`, VIP-Lounge `casino-vip`,
  Test-Casino `casino-test` (Beta).
- Grundprinzip (Ordnergruppe 1): **keine GUI-Spiele**, sondern physische Tische/Automaten aus Anzeigen (ItemDisplay),
  Dealer-NPCs; Menüs nur zum Setzen (Dialog-Kit).
- Währung **Chips**, **1 Chip = 1 Coin**, Auszahlsteuer 5 % (`cashout-tax-percent`, Farmpass: in Survival keine).
- **Jackpot**: Start 10.000, 1 % jedes Einsatzes (`jackpot-share: 0.01`), Ziehung Samstag (`draw-day: SATURDAY`,
  `draw-time: "18:00"`) unter allen, die seit der letzten Ziehung gespielt haben. Ticker-Hologramm zählt hoch.
  **18 Uhr gilt** (Entscheidung Luca, 13.12.2026). Nicht verwechseln: Der **Tagespot** (SMP, `dailypot.draw-hour: 19`)
  zieht täglich um 19 Uhr. Das ist ein eigenes Feature.
- **Boni**: Serie +0,2x je Sieg (max 2,5x), High Roller +0,5x (max 8x), Cashback 3 % grün / 3,5 % rot / 3,75 % violett,
  Comeback ab 3 Niederlagen +25 %, **Goldene Zeit** 17–22 Uhr x2 (max 250.000 Bonus/Tag).
- **Tischfarben**: Grün (Standard), Rot (High Roller), Violett (Elite) – höhere Limits, mehr Booster-Felder.
- Juwelen-Einsatz nur Blackjack ab Rang VIP (50–10.000, 50.000/Tag).
- **VIP-Lounge**: Gruppe legend oder Top 10 nach Plus; 500 Gratis-Chips täglich; Barkeeper.
- **Musik**: 3 Notenblock-Songs (Brisk Casino Swing, Mid-Night Lounge, Late-night Lounge) + freischaltbare Songs
  (Drop 0,5 %/Runde, Quests, Chip-Shop); `/music` (12 Schallplatten); DJ Mia. Siehe [[NPCs und Personal]].
- **KI-Gäste** an Tischen (max 3, nur wenn ein Spieler ≤ 28 Blöcke nah), **Voicelines** (30 Sätze, 7 Stimmen).
- **Rundgang** mit Vincent (Kino-Engine, Stimme ElevenLabs „Leander“, 13 Sätze) – im Beta-Modus aus.
- Rangliste „Am meisten Plus“ (`/casino stats`), Casino-Scoreboard in der Region (Logo „KUBY CASINO“).

## Befehle und Rechte
- Spieler: `/casino` (Hilfe/Reise), `/casino regeln [spiel]`, `/casino stats`, `/roulette`, `/poker`, `/cashout`,
  `/music`, `/gluecksrad`.
- Admin: `/casino admin` (Casino-Admin violett-gold: Reiter Aufbau, Teil bewegen 0,01–5 Blöcke, Drehschritt 1°–90°,
  Größe „fein“, „Eintippen“ für genaue Werte (Feinsteuerung 13.12., `ui/FineTune`, auch im Editor unter Welt),
  Einstellungen je Kategorie), `/casino npc <rolle> [variante]`, `/casino holo eingang|ranking`, `/casino test [region|spawn]`.
- Bau im gesperrten Gebäude: `kuby.admin` oder `kuby.casino.bau` (Gruppe builder).

## Grafik und Dateien
- Code: `KubyCore…/casino/*` (48 Klassen), `service/Casino*.java`. Pack: `tools/build_casino.py`,
  `build_casino_px.py`, `build_casino_jazz.py`, `build_casino_songs.py`, `build_sb_casino.py` (Scoreboard),
  `build_logos.py` (Schriftzüge PLINKO/CRASH/PFERDERENNEN/GLÜCKSRAD als Bild), `build_people.py` (Figuren).
- Dialog-Kit-Kästen: roter Kopf mit Fase, Filz, dunkel mit Goldrand; Titelschrift `kuby:title`.

## Lucas Vorgaben
- Casino musste zur Beta nicht fertig sein (06.12.). Beta: Gebäude zu, **Test-Casino** offen, keine Voicelines.
- „stell dir vor, du arbeitest an einem GTA-Titel“ (Leute im Casino). Dealer sollen laufen, mehr Animationen.
- Möbel im Casino frei platzierbar (190 Stück aus dem Möbel-Katalog).

## Referenzen
- Referenz-Clips „Angeln.Casino.zip“ (CASINO REF), Release [mp4_referenzen](https://github.com/luno2110-oss/mcserverpack-download-repo/releases/tag/mp4_referenzen) (ungeprüft, ob dort).

## Stand
- Code fertig, **alle Spiele „Test im Spiel offen“**. Gebäude unfertig (Beta-Modus).

Verwandt: [[Beta]] · [[NPCs und Personal]] · [[Kino-Engine]] · [[Shops und Währungen]] · [[Survival]]
