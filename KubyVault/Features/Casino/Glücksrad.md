# Glücksrad
Zurück: [[Casino]]

- Großes 3D-Rad auf der Bühne und als Fenster; Räder für **Casino, SMP und Skyblock**. Dreht sich im Leerlauf langsam.
- Casino (`gluecksrad.casino`): Gratis-Dreh **alle 6 h** (SMP und Skyblock ebenso), Serie 48 h, Goldener Dreh alle 7, VIP/Legend 3 Gratis-Drehs,
  Extra-Dreh **85 Juwelen**, **Goldener Dreh 200 Juwelen** (jeder Gewinn doppelt), Ansage ab 100.000 Chips.
- Felder (Gewicht;Gewinn): 10.000–100.000 Chips, 50 Juwelen, Selten-/Farm-/Episch-/Legendär-Keys, Cashback-Booster,
  Goldener Zylinder, **Hauptgewinn 1.000.000 Chips** (Gewicht 1).
- VIP-Rechte: `group.legend`, `kuby.rank.legend`, `kuby.gluecksrad.vip`.
- Grafik: `tools/build_wheel.py`. Fehler behoben: Stern in der Nabe (Textur-Regel 1.21.11).
- Wünsche Luca: erst „ein Glücksrad alle 6 h“, in v2.07 dann „krassere Preise, dafür 24 h“. **Am 13.12.2026 entschieden:
  alle 6 Stunden, Gewinne bleiben** (auf Rückfrage bestätigt, nochmals: „6H bleibt und selbe Gewinne“). `stunden: 6` in allen drei Rädern. Bestehende
  Server-Configs stellt `WheelService.migrateHours` beim Start einmal von 24 auf 6 um (`gluecksrad.zeit-stand: 2`).
  Texte lesen den Wert aus der config, nur der Eintrag in `/hilfe` nennt „6 h“ fest.
- **Gold-Dreh** (jeder 7. Dreh der Serie oder für 200 Juwelen): `Wheel.doubled` verdoppelt Beträge, Schlüssel und
  Booster-Minuten; Kosmetik/Titel nur den Ersatz-Betrag. Fix 13.12.2026 (Luca: „Gewinne werden gar nicht verdoppelt“):
  Die Anzeige nannte überall den einfachen Feldnamen, jetzt `Wheel.goldLabel` („20.000 Chips (x2)“). Felder mit `+`
  werden jetzt auch verdoppelt.
- Stand: Test im Spiel offen.
