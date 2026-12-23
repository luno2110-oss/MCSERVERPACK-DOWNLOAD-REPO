# Pilot: Scoreboard (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Spawner]] · Feature: [[Scoreboard und Info-Leiste]]

Sechstes Archiv von ChatGPT Astra: `Kuby-Scoreboard-Claude.zip` (23.12.2026). Neues Aussehen für die Sidebar in allen fünf
Fassungen: SMP, Survival, Skyblock, Hub und Casino. Nur für Java-Spieler mit Pack.

## Wo es liegt
- Zweig `ui2-scoreboard` (baut auf `ui2-spawner` auf), noch nicht in `main` (wartet auf Lucas „passt“).
- `KubyHud` (Addon KubyScoreboard) schreibt die Zeilen, `HudMetrics` hält Zeichen, Breiten und Kacheln. Werte, Zählen des
  Geldes, Töne und Aktualisierung in `ScoreboardService` sind unverändert.
- Bilder und Schrift: `tools/assets/hud2/pack/`, ins Pack kopiert von `tools/build_hud2.py` (Schrift `kubyplugins:hud2`).
  Logos als Vorlage für später in `tools/assets/hud2/logos/`, Auftrag in `Archiv-Auftrag.md`.
- Schalter: `scoreboard.hud2: false` (config von KubyScoreboard) holt das alte Aussehen zurück.

## So funktioniert es
- Rahmen, Schriftzug, Felder und Symbole sind **ein Bild je Modus** (6 Kacheln) und hängen am Titel der Sidebar. Die Zeilen
  enthalten nur Text in eigener Schrift (drei Größen: normal, schmal, klein; erst wenn das nicht reicht, wird gekürzt).
- `KubyHud.make` ordnet die Zeilen aus `ScoreboardService.lines` **nach ihrer Nummer** zu. Wer dort eine Zeile einfügt,
  umstellt oder entfernt, muss `KubyHud` und das Bild nachziehen. Bei unbekannter Zeilenzahl zeichnet das alte Aussehen.

## Abweichungen von der Vorlage
- Alles sitzt 1 px weiter rechts und die leere Schlusszeile fehlt. Sonst schaut am rechten und unteren Rand das dunkle Feld
  heraus, das Minecraft hinter die Sidebar malt.
- Rang, Team, Job und One-Block stehen in normaler Schreibweise („VIP“, „KubyBande“) statt in Kapitälchen.
- Die Beschriftungen sind wie bisher nur deutsch, auch für englische Spieler.

## Stand
- 23.12.2026: eingebaut. Lokal geprüft: alle fünf Modi und der Langtest ohne abweichenden Pixel, dazu Extremwerte (kein Team,
  Milliarden, lange Namen, Keyall aus, Verlust im Casino). SELFTEST 0 Fehler, ESC und Kisten sortieren mit Test-Spieler
  geprüft (siehe [[Menü-System]]). Im Spiel noch nicht geprüft.
