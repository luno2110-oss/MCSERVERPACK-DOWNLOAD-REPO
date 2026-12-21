# Cookie Clicker und Börse
Zurück: [[🏠 Start]]

## Cookie Clicker
- `/cookie` (`/keks`), Kern, alle Modi, eigener Stand (keine Coins/XP/Items). Gebäude, Upgrades, Glückskekse,
  Keks-Laden (Vorteile/Items, Preis = Minuten der eigenen Produktion, Tageslimit; nicht in der Lobby). Keks-Station.
- Referenz Release „CookieKlicker“ (92 Bilder, nur Aufbau). Icons `tools/cookie_pixel_icons.py`, `build_cookie_art.py`.
  Luca zu alten Icons: „zu generisch und zu spitz“.

## Börse „KubyTrade“

- **21.12. (Luca: „so hoch treiben, wie er möchte“):** Spielerkäufe/-verkäufe (Long, Short, Shop, Verkauf an den
  Server) bewegen den Kurs **ohne Obergrenze** (`trading.spieler-obergrenze: 0`; technische Grenze 1 Billion). Die
  Simulation (Zufall, Muster, Nachrichten) bleibt bei `trading.kurs.obergrenze` (300 %); liegt der Kurs darüber, kann
  die Simulation ihn nur senken. Risiko: Shop-Preise hängen am Kurs, ein hochgetriebener Kurs verteuert das Item für alle.
- `/investments`: jedes Shop-Item ein Wert mit Kürzel, Kurs alle 10–20 s, simulierter Verlauf mit Chart-Mustern,
  Long/Short, Live-Aktualisierung im offenen Menü. Schalter `trading.*`.
- Stand: Test im Spiel offen.

Verwandt: [[Shops und Währungen]]
- 14.12.2026: Aufstiegs-Bonus ×(2 × Aufstiege) auf Kekse pro Sekunde und pro Klick (`CookieService.ascMult`), Luca wählte die lineare Variante (×2, ×4, ×6 …), nicht Verdoppeln.
- 15.12.2026: **Klick-Streak x1–x10** (Luca: „Die Streak geht bis 10x … ermittelt durch die Clicks per Seconds“), ersetzt
  die alte Combo. Logik in `cookie/CookieStreak` (rein rechnerisch, SELFTEST simuliert Menschen, Autoclicker, Halten).
  Stufen `cookie.streak.stufen` (x10 ab 12,5 Klicks/s über 2 s), Seite „Klick-Streak“ (`/cookie streak`).
  - Autoclicker: >25/s, zu gleichmäßig (40 Abstände <5 % Streuung ab 7/s), 120 s über 9/s ohne Pause → Streak 30 s
    x1 (steigend), Hinweis, Team-Meldung in /tb. Bewusst vorsichtig, damit schnelle Menschen nie getroffen werden.
  - **Halten-Modus**: 450 Juwelen oder ab VIP (`cookie.halten.rang`). Rechtsklick gedrückt halten (Client wiederholt
    alle 4 Ticks), kurz tippen = Menü nach 0,4 s, Shift+Rechtsklick = Menü sofort. Upgrades Klick-Tempo und Erholung
    für Kekse, bleiben beim Aufstieg. Muskel: 20 s Ausdauer, dann Pause (30 → 9 s). Voll ausgebaut x10 ca. 37 % der Zeit.
  - Offen: Test im Spiel, Bedrock-Spieler können vermutlich nicht halten.
- 19.12.2026: Autoclicker-Blocker verbessert (Luca: „funktioniert noch nicht ganz so gut“). Neue Regeln in
  `CookieStreak.manual`: Takt über 20 Blöcke à 25 Klicks, Schnitt 5 s/30 s, viele Klicks im selben Augenblick,
  2 min ohne Mausbewegung (nicht Bedrock), ohne Pause 90 s. Werte `cookie.streak.autoclicker.*`. Zufalls-Clicker mit
  Pausen und bewegter Maus bleiben unerkennbar (wie ein Mensch). Offen: Lucas Beispiel (welcher Autoclicker, welche Rate).
