# Cosmetics, Pets und Möbel
Zurück: [[🏠 Start]]

## Cosmetics
- `/cosmetics`: Dialog mit Reitern Hüte, Trails, Teleport, im SMP Kill-Effekte; „Haustiere ›“. Daten je Modus.
- Teleport-Effekte (21.12.2026): Form folgt aus dem Partikel (`TeleportEffectService.Style`: PORTAL Doppel-Helix, FLASH Blitzschlag, DRAGON_BREATH Drachen-Wellen, SOUL Seelen-Sog, GLOW Funkelkugel, ELECTRIC_SPARK Münzring, ohne Effekt steigender Ring). Wartezeit mit Zahnrad-Klacken und Dur-Akkord (`Teleports.delayed`). Reiter „Teleport“ öffnet `TeleportEffectScreen` mit Vorschau.
- config `cosmetics` (Format `id;TYP;modell;Name;SELTENHEIT;WÄHRUNG;Preis;…`): **45 Hüte, 27 Trails, 10 Teleport-
  Effekte, 8 Kill-Effekte**. Preise Juwelen 30 (Common) / 60 (Rare) / 100 (Epic), manche nur aus Kisten (CRATE),
  Beta-Abzeichen Währung BETA. Dazu `cosmetics-casino`, `cosmetics-modes`.
- Hüte (wie Team-Marker und Admin-Schild) reiten als Anzeige auf dem Spieler. Paper lässt solche Spieler nicht in andere Welten teleportieren, daher setzt `Teleports.free(p)` sie vor jedem Teleport ab (13.12.2026, Bug „Teleport geht nicht“).
- Event-Hüte: Rentiergeweih, Hasenohren, Herz-Haarreif, Kleeblatt-Haarreif.
- Grafik: `tools/build_hats.py`, `build_trail_icons.py`, `tools/assets/trails`. Neue Hüte brauchen den vollen
  Pack-Build für das Menü-Icon (sonst Stern).
- Luca: „Cosmetics überarbeiten“ – wartet auf Blender-Skill (offen).

## Pets
- `/pet` (nur Survival): 49 Haustiere in 5 Seltenheiten (Juwelenshop), Bild im Spiel zum Betrachter gedreht, folgen
  dem Besitzer, unverwundbar. Rang-Pets (Ozelot, Eisbär … ungeprüft vollständig), Farmpass-Monats-Pets.
- Grafik `tools/build_pets.py`. Daten `pets.yml` (KubySurvival).

## Möbel
- 168 Möbel in 7 Reitern als 3D-Modelle aus Vanilla-Texturen (`tools/build_furniture.py`, Modelle
  `tools/furniture_models.py`, Vergleich `--sheet`), Kauf im Survival-Juwelenshop, `/moebel`, Sitzen auf Stühlen.
  Casino-Möbel frei platzierbar (190 Stück).

## Stand
- In der Beta **gesperrt** (Cosmetics, Möbel, Pets). Test im Spiel offen.

Verwandt: [[Shops und Währungen]] · [[Beta]] · [[Grafik-Stil]]
