# Skyblock
Zurück: [[Welten und Modi]]

- Addon **KubySkyblock**, Version **1.3.0** (Entscheidung Luca 13.12.2026; `plugin.yml` sagt 1.3.0). Der Ordner heißt
  aus Altgründen noch `KubySkyblock-v1.2.0` (Build und i18n-Skript hängen daran), `pom.xml` steht auf 1.0.0. Beides
  ist ohne Wirkung, die CI benennt das Jar in `KubySkyblock.jar` um.
- Insel je Spieler, Welt mit 50.000er Grenze, eigene Nether-/End-Welt (`skyblock_nether`, `skyblock_end`).
- **`/insel`** (auch `/is`): Dialog im Himmels-Look: Nach Hause, Mitglieder, Rollen (Besitzer, Co-Besitzer, Mitglied,
  Gast, Besucher; 7 Rechte), Upgrades, Level, Top-Inseln.
- **Upgrades** in 3 Stufen bis Level 20 (Geld), **Stufe 4** Level 21–50 nur Juwelen (Euro-Maßstab: ganz ausbauen
  10–15 €). Preisfaktoren `insel.preis-faktor` 0,6, `generatoren.kauf-faktor` 0,7.
- **Generatoren** nur in der UI (Entscheidung Luca: kein Block auf der Insel), Shop-Reiter Start/Fortgeschritten/
  Nether/End. Lieblings-Artstyle von Luca: `tools/build_generator_art.py`, `tools/assets/generators`.
- **One-Block** `/oneblock`: 3 Plattformen weit draußen (6.000–20.000 Blöcke), Team beansprucht für 25.000 $.
- Checkliste/Erfolge `/skyblock`, Combo-Tagesrangliste `/combo`, Start-Boost, Loot-Inseln (6 Stufen).
- Eigener Shop, Juwelenshop (UI 2.0, `shop/SkyblockShop`, [[Pilot Juwelenshop]]), Skypass, Scoreboard „KUBY SKYBLOCK“, Guide (11 Seiten).
- Einführung: 20 Blöcke abbauen (200), Generator kaufen (400), Lager einsammeln (300), Bonus 750.
- Luca: „mehr und schnellere Belohnungen wie ein Roblox-Spiel“.
- Einrichten: `/kp skyblock einrichten`. Stand: **Welt nach Reset neu einrichten, Test im Spiel offen**.

Verwandt: [[Battlepass und Skypass]] · [[Kisten]]
- Bug-Suche 14.12.: /oneblock nur im Skyblock-Modus; Sell-Axt in Skyblock gesperrt (eigener Ankauf, /sell);
  Inseln schützen Kisten-Loren und Boote vor Besuchern (`IslandListener.onVehicleDestroy`).
