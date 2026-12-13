# Roulette
Zurück: [[Casino]]

- Tisch wie in Las Vegas (v1.98), Kessel mit echter Tiefe (v2.00). Farben grün/rot (High Roller)/violett (Elite),
  mehrere Tische je Farbe möglich.
- Dialog: Einfach (Rot / Grün·0 / Schwarz), Chips 10–1.000, eigener Betrag, „Letzte Einsätze wiederholen“, „Alle
  zurücknehmen“; **Experte**: Zahlenraster 0–36, Kolonnen 2:1, Dutzende, 1–18/19–36, Gerade/Ungerade.
- Werte (`casino.roulette`): Wartezeit 20 s, Mindesteinsatz 10, max 100.000 je Spieler/Runde, Reichweite 12 Blöcke,
  **Blitz-Zahlen** 1–3 je Runde (Volltreffer x2–x5), Volltreffer ohne Blitz 31:1. Rot: 3 Booster-Felder, Violett bis 5.
- Offene Einsätze kommen nach Absturz zurück. Croupier: „Faites vos jeux“, „Rien ne va plus“.
- Aufbau: Mitte der Tischplatte anschauen, `/casino roulette-tisch [rot|violett] [Breite] [Tiefe]` (Standard 10×8),
  `/casino npc croupier`. Spieler: `/roulette`.
- Grafik: `tools/build_roulette_vegas.py`, Klänge `tools/build_roulette_sfx.py`.
- Stand: Test im Spiel offen. Rack-Drehung nachgebessert (v2.07, Bilder Luca).
