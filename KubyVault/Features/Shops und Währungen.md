# Shops und Währungen
Zurück: [[🏠 Start]]

## Währungen
| Währung | Wo | Woher |
|---|---|---|
| Coins/$ | je Modus getrennt | Spielen, Verkaufen, Jobs |
| Juwelen | modusübergreifend | Store (Pakete 500/1.200/2.600 für 4,99/9,99/19,99 €), Votes, Erfolge, Bugs |
| XP (Shop-XP) | SMP, Skyblock | Erze, Mobs, Angeln (`xp-sources`) |
| Tokens | Survival | 1/h aktiv, Tagesbonus, Serie 3/7/14/30 Tage, Vote, Fischbuch |
| Chips | Casino (Survival) | Kasse 1:1 |
| Kekse | Cookie Clicker | eigener Stand |

Juwelen-Maßstab Luca: **1.000 Juwelen = 10 €**.

## Shops
- **Server-Shop** `/shop` (Smaragd-Startseite, Kategorien Blöcke, Essen, Redstone, Deko, Wochenende, Daily Shop;
  Item-Karten 4×2), `/sell`, `/worth`, `/sellmulti` (Verkaufs-Multiplikator), Skyblock eigener Shop. **Nicht in Survival**
  (Luca 24.12.2026): `modus-befehle.shop: [hub, smp, skyblock]`, gilt auch für Admins (`ShopService.openFor`); `/sell`, Markt,
  Kistenläden und Börse bleiben. Zurückholen: `survival` in die Liste schreiben. Neues Aussehen (UI 2.0): [[Pilot Itemshop]].
- **Juwelenshop** `/juwelenshop [raenge|farmpass|crates|pakete|moebel|pets|tokens]`, `gift <Spieler>`; Dialog in SMP,
  Survival und Skyblock (UI 2.0). Kauf in 2 Klicks (8 s), Quittung, Mengenrabatt auf Schlüssel
  (`jewelshop-mengenrabatt`: 3/5/10/15 % ab 3/5/10/25 Stück, der höhere Wert aus Staffel und Aktion zählt). Editor `/kp shop editor survival|smp`.
  Siehe [[Juwelenshop-Dialog]]. Einbau: [[Pilot Juwelenshop]].
- **XP-Shop** `/xpshop` (SMP/Skyblock): Kategorien Geld, Juwelen, Keys, Booster, OP-Tools, PvP, Bauen, Team, Survival.
- **Token-Shop** `/tokenshop` (Survival): Claim-Blöcke (100 = 2, 500 = 8, 2.000 = 25), Job-Booster x1,5 (30 Min = 5),
  Rucksack-Reihen 5–25, Bauhilfen.
- **Chip-Shop** (Casino) siehe [[Kasse und Chip-Shop]].
- **Angebote** (`angebote.liste`, `ShopOffers`): Weihnachten +30 %, Silvester −20 %, Black Friday −30 % …
- **Neon-Rahmen + „★ Bester Wert“** nur auf **einem** Stück je Kategorie (bestes Preis-Leistungs-Verhältnis);
  Glanz nur auf besonderen Stücken (Luca: „nicht einfach auf alles draufklatschen“ sinngemäß).
- Markt, Aufträge, Handel, Börse: siehe [[Survival]] und [[Cookie Clicker und Börse]].

## Grafik
- `tools/build_jewelshop.py`, `build_xpshop.py`, `extract_jewelshop.py`, Shop-Bilder Satz `gi_` aus
  `tools/assets/gpt_icons`; Icon-Stil Skill `juwelen-icon`, `tools/icon_db/STIL_JUWELEN.md`.

## Referenzen
- JUWELENSHOP SURVIVAL / SMP; Releases „Referenzen2“, „Referenz2“ (34 Bilder Survival-Shop).

Verwandt: [[Ränge und Kits]] · [[Kisten]] · [[Battlepass und Skypass]]

## Verkaufen und Abholbox (14.12.2026)

- **Alles verkaufbar:** Preis je Stück aus `SellService.pieceValue`: `worth` in der Config › Shop-Kurs × `sell.anteil-shop`
  (0,35, folgt der Börse) › Grundwerte im Code (`SellService.BASE`) › Rezept › Seltenheit. Admin-Items nie. Verkäufe
  drücken über `trading().demandMaterial` den Kurs und damit den Shop-Preis.
- **Eine Abholbox:** `AbholboxService` (Inhalt je Modus, Seiten für alle Modi in `abholbox_seiten.yml`). Die alte
  Shop-Abholbox (`ShopStorageService`) leert sich beim ersten Zugriff hinein. `abholbox().give(p, items)` = Inventar
  zuerst, Rest in die Box, nie auf den Boden. Seiten 2–5 für XP oder Juwelen. Aussehen seit 23.12.2026: [[Neue Truhen]].
- Bug-Suche 14.12.: Verkaufen höchstens 90 % des billigsten Kaufpreises (`SellService.buyCost`, `payout`), /sell all
  lässt Ausrüstung und Einzelstücke liegen (`SellService.gear`). Tagespot nur Survival-Geld. Börse: Anteile an den
  Modus des Kaufs gebunden (investments.yml `modes`), keine Börse in der Lobby. Juwelenshop hängt bei `keys give` ohne
  Modus den Shop-Modus an (auch beim Verschenken).

## Nicht kaufbar und Suche (15.12.2026)

- Luca: keine Erze und Erz-Produkte (Diamant, Gold, Netherit …), keine Köpfe, Leuchtfeuer, verzauberten Bücher und
  End-Sachen (Elytra, Shulker, Chorus …) im Shop; Verkaufen bleibt. Liste in der config `shop.nicht-kaufbar`
  (`*` als Platzhalter) und `shop.nicht-kaufbar-werkzeuge`; `ShopService.buyable` prüft sie, `items()` filtert für
  Kategorien, Börse, Wochenende und Daily.
- Die Suche läuft nur über Blöcke/Essen/Redstone/Deko und zeigt jedes Item einmal. Wochenende und Daily sind Töpfe
  (Daily-Preise sind Juwelen!) und gehören nicht in die Suche.
