# Plinko und Pferderennen
Zurück: [[Casino]]

## Plinko
- Brett aus Anzeigen, Fenster: Risiko-Stufen, Gewinn je Fach (Tooltip), Einsatz-Chips 10/50/100/500/1k/5k, „Eigen“
  (bis 5.000, nach erstem Jackpot dreifach), „Ball fallen lassen“, „Zuletzt“ (10 Kugeln).
- Rückfluss je Stufe 95–97 % (SELFTEST). Aufbau: `/casino plinko automat [Größe]`. Grafik `tools/build_plinko.py`.

## Pferderennen
- „wie im Casino, nicht wirklich Pferderennen“ (Luca). Wand-Bildschirm „PFERDERENNEN“, 6 Spuren, Startboxen,
  Toto-Tafel mit Sieg-/Platzquote, Quoten mit 5 % Hausvorteil, Countdown 25 s ab erster Wette.
- Pixel-Pferde 32×32, 6 Felle, Jockeys in Rennfarben (`tools/build_race.py`). Fehler behoben: Pferde liefen rückwärts.
- Aufbau: `/casino rennen bildschirm [Größe]`.

Stand: beide Test im Spiel offen.
