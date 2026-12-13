# Crash
Zurück: [[Casino]]

- Bildschirm aus Anzeigen vor dunkler Wand: „BEREIT“, „Warte auf Einsätze..“ / „Einsätze — 9s“, Kurs „1,45x“,
  „Letzte Runden“.
- Werte (`casino.crash`): Einsatz 10–100.000, Countdown 10 s, Kurs = e^(0,07·s + 0,003·s²) (2x ≈ 8 s, 5x ≈ 14 s,
  20x ≈ 21 s), max 50x (Auto-Auszahlung), Hausvorteil 3 % (Rückfluss 97 %). Crash-Punkt steht beim Start fest.
- Spieler: Rechtsklick/Menü einsteigen, `/cashout` aussteigen.
- Aufbau: `/casino crash bildschirm [Breite] [Höhe]` (Standard 6×3), `/casino crash titel|runden` verschieben.
- Stand: Test im Spiel offen.
