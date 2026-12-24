# Survival
Zurück: [[Welten und Modi]]

Ruhiger Farm-Modus mit wenig Geld. Addon **KubySurvival** + Kern. Hilfe `/hilfe` (Karussell, 31 Seiten, 7 Farben).

## Systeme (Werte aus config/Taskliste)
- **Jobs** `/job`: 8 Berufe (Holzfäller, Miner, Gräber, Farmer, Jäger, Angler, Züchter, Verzauberer), Level 1–100,
  Stundenlimit 300 + 15/Level Coins, Lohn +1 %/Level, Wechsel 30 Min Sperre, Wochenauftrag. Holz-Optik.
- **Level** `/level`: 5 XP/aktive Minute + Job-/Quest-XP, Level L braucht 150·L·(L−1) XP, Aufstieg gibt Tokens.
- **Tokens** `/tokens`, `/tokenshop` – siehe [[Shops und Währungen]].
- **Grundstücke** `/claim`: Claim-Axt (Links Ecke 1, Rechts Ecke 2, `/claim ok`), Kosten = Fläche, 500 Startblöcke
  +100/h, max 10 Claims, Seite 5–128. Wiesen-Optik.
- **Markt** `/markt` (Auktionshaus), **Aufträge** `/orders`, **Abholbox** `/abholbox`, **Handel** `/trade`
  - Anbieten (21.12.2026): Fenster „Im Markt anbieten“ (`MarketListMenu`), Items reinlegen = Menge, Preis per
    Eingabe-Dialog. Markt, Orders, Abholbox, Anbieten und Verkaufen sind Truhen mit Symbol-Leiste: [[Neue Truhen]].
  (Handelstisch mit Waage, Geld anbieten +100/+1.000/+10.000, 5-s-Countdown) – je Modus getrennt.
- **Spieler-Warps** `/sw` (50.000/150.000/500.000 Coins), **Kistenläden** `/chestshop` (max 20).
- **Farmwelt** `/farmwelt` (Grenze 6.000, Montag 4 Uhr neu).
- **Farmpass** `/farmpass` (Store: `/farmpass give <Spieler> [Tage]`): Fliegen am Spawn/Grundstück, Werkbank,
  Endertruhe, Wochenkiste, Pets, keine Casino-Steuer.
- **Quests** `/quest` (täglich 3, wöchentlich 3, Geschichte 15 Kapitel, Meilensteine, Team), **Nebenquests**
  `/sidequests` (9 Figuren) – siehe [[Quests und Events]].
- **Bank absturzsicher** (23.12.2026, Zweig `ui2-survival-bank`): `marry/BankBook` bucht in drei gespeicherten Schritten wie
  die SMP-Bank ([[SMP]]), `ModeService.bookNow` ändert das Geld mehrerer Leute (auch offline) in einem Zug. `BankBookCheck`
  bricht an jedem Schritt ab. `bank.yml` hat dasselbe Format wie vorher, dazu `nummer` und `offen`. Unlesbare Konten bleiben
  in der Datei stehen, eine unlesbare Datei sperrt die Bank. Zwischen zwei Buchungen liegen mindestens 0,3 Sekunden.
- **Heiraten** `/marry`, **Bank** `/bank` (Ehe-Konto, Konten mit Freunden), **Gräber** `/grab` (30 Min),
  **Totenkiste**, **Möbel/Sitzen** `/sit`, `/lay`, `/moebel`, **Köpfe** `/heads`, **Rucksack** `/backpack`.
- **Homes**: 1 + je Rang ab Platin + Discord + 2 Farmpass; gesperrt am Spawn (80 Blöcke).
- **Angeln** siehe [[Angeln]], **Casino** siehe [[Casino]].

## Stand
- Großteils fertig, **Test im Spiel offen** (Beta-Checkliste: Claims, Jobs/Level, Angeln, Erfolge, Votes, Hilfe).

Verwandt: [[Menü-Übersicht]] · [[Scoreboard und Info-Leiste]]
- Bug-Suche 14.12.: Grundstücke schützen Kisten-Loren/-Boote (Öffnen und Zerschlagen), Dorfbewohner, Golems, Allays.
  Kistenläden überstehen Explosionen und Feuer. Fisch-Markt: Admin-Entfernen gibt den Fisch dem Verkäufer zurück.
