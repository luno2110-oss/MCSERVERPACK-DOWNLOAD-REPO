# Cookie Clicker und Börse
Zurück: [[🏠 Start]]

## Cookie Clicker
- `/cookie` (`/keks`), Kern, alle Modi, eigener Stand (keine Coins/XP/Items). Gebäude, Upgrades, Glückskekse,
  Keks-Laden (Vorteile/Items, Preis = Minuten der eigenen Produktion, Tageslimit; nicht in der Lobby). Keks-Station.
- Referenz Release „CookieKlicker“ (92 Bilder, nur Aufbau). Icons `tools/cookie_pixel_icons.py`, `build_cookie_art.py`.
  Luca zu alten Icons: „zu generisch und zu spitz“.

## Börse „KubyTrade“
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
