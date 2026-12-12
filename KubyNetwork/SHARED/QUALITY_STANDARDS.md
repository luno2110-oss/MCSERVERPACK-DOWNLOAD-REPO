# Qualitätsstandards

## Grundsätze
Qualität vor Tempo · keine unangekündigten Vereinfachungen · höchste Referenztreue bei freigegebenen Vorlagen ·
jede Abweichung dokumentieren · gegenseitige Reviews · keine erfundenen Testergebnisse oder Genauigkeitsangaben.

## Abnahme Code (Claude prüft, ChatGPT reviewt)
- CI grün: Build, Server-Test mit „SELFTEST OK“, 0 Fehlern und „[Scrollen] gesamt: 0 von N“, Bedrock-Test.
- Spieler-Update: neue Version oben in `changelog.yml` (max. 4 Abschnitte, 10 Punkte).
- Keine Zugangsdaten im Code oder Repo.

## Abnahme Grafik (ChatGPT prüft, Claude reviewt technisch)
- Stilregeln aus `CLAUDE.md` und `tools/icon_db/STYLE.md` (1-px-Kontur, Rampen 3–5 Stufen, Licht oben links …);
  Icons mit `python3 tools/icon_db/icon_check.py` prüfen (0 Fehler).
- Visueller Vergleich: Kontaktbogen neu vs. Referenz in 1x/2x/8x in `REVIEWS/`.
- Modelle: Java-Grenzen (−16..32, eine Drehachse, 22,5°-Schritte), Textur ≤ 1024 px, keine fehlenden UVs.
- Neue Grafik erst nach Freigabe des Besitzers ins Pack.

## Review-Datei (`REVIEWS/<datum>_<thema>.md`)
Gegenstand · Prüfer · Kriterien · Befund je Kriterium (erfüllt / nicht erfüllt / Abweichung) · Belege (Bild, Log).
