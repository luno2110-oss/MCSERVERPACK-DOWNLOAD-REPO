# Glücksrad
Zurück: [[Casino]]

- Großes 3D-Rad auf der Bühne und als Fenster; Räder für **Casino, SMP und Skyblock**. Dreht sich im Leerlauf langsam.
- Casino (`gluecksrad.casino`): Gratis-Dreh alle 24 h, Serie 48 h, Goldener Dreh alle 7, VIP/Legend 3 Gratis-Drehs,
  Extra-Dreh **85 Juwelen**, **Goldener Dreh 200 Juwelen** (jeder Gewinn doppelt), Ansage ab 100.000 Chips.
- Felder (Gewicht;Gewinn): 10.000–100.000 Chips, 50 Juwelen, Selten-/Farm-/Episch-/Legendär-Keys, Cashback-Booster,
  Goldener Zylinder, **Hauptgewinn 1.000.000 Chips** (Gewicht 1).
- VIP-Rechte: `group.legend`, `kuby.rank.legend`, `kuby.gluecksrad.vip`.
- Grafik: `tools/build_wheel.py`. Fehler behoben: Stern in der Nabe (Textur-Regel 1.21.11).
- Wünsche Luca (Taskliste v2.07): erst „ein Glücksrad alle 6 h“, später „krassere Preise, dafür 24 h“. Die config
  steht auf `stunden: 24` (Casino, SMP, Skyblock). Am 13.12.2026 sagte Luca „alle 6 Stunden“. **Rückfrage offen**, ob
  das trotz der auf 24 h ausgelegten Gewinne gilt (siehe [[Lektionen]]). Der Code liest den Wert aus der config.
- Stand: Test im Spiel offen.
