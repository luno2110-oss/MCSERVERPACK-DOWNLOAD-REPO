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
