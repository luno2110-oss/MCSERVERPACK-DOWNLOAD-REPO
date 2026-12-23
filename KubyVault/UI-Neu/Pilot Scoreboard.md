# Pilot: Scoreboard (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Spawner]] · Feature: [[Scoreboard und Info-Leiste]]

Sechstes Archiv von ChatGPT Astra: `Kuby-Scoreboard-Claude.zip` (23.12.2026). Neues Aussehen für die Sidebar in allen fünf
Fassungen: SMP, Survival, Skyblock, Hub und Casino. Nur für Java-Spieler mit Pack. Am selben Tag ersetzt durch
`Kuby-Scoreboard-Transparent-Claude.zip`: dieselbe Aufteilung, aber durchsichtig, in zwei Fassungen.

- **Klar** ist die einzige Fassung im Spiel (Luca 23.12.2026: „nur das klare Scoreboard“). Der Befehl `/sbstil` ist entfernt.
- **Glas** (abgewählt, Bilder bleiben im Repo): durchscheinende dunkelblaue Fläche mit feinen Goldkanten.
- **Klar**: ohne Fläche, nur Schriftzug, Symbole, Linien und Text. Im Schnee schlecht lesbar.

## Wo es liegt
- Zweig `ui2-scoreboard` (baut auf `ui2-spawner` auf), seit 23.12.2026 in `main` (Luca: „passt, merge es in main“).
- `KubyHud` (Addon KubyScoreboard) schreibt die Zeilen, `HudMetrics` hält Zeichen, Breiten und Kacheln. Werte, Zählen des
  Geldes, Töne und Aktualisierung in `ScoreboardService` sind unverändert.
- Bilder und Schrift: `tools/assets/hud2/pack/`, ins Pack kopiert von `tools/build_hud2.py` (Schrift `kubyplugins:hud2`).
  Klar: Kacheln in `tools/assets/hud2/klar/`, Schrift `kubyplugins:hud2_klar`, Buchstaben wie bei Glas.
  Logos als Vorlage für später in `tools/assets/hud2/logos/`, Auftrag in `Archiv-Auftrag.md`.
- Schalter: `scoreboard.hud2: false` (config von KubyScoreboard) holt das alte Aussehen zurück.

## So funktioniert es
- Rahmen, Schriftzug, Felder und Symbole sind **ein Bild je Modus** (6 Kacheln) und hängen am Titel der Sidebar. Die Zeilen
  enthalten nur Text in eigener Schrift (drei Größen: normal, schmal, klein; erst wenn das nicht reicht, wird gekürzt).
- `KubyHud.make` ordnet die Zeilen aus `ScoreboardService.lines` **nach ihrer Nummer** zu. Wer dort eine Zeile einfügt,
  umstellt oder entfernt, muss `KubyHud` und das Bild nachziehen. Bei unbekannter Zeilenzahl zeichnet das alte Aussehen.

- **Dunkles Feld von Minecraft ausgeschaltet:** Minecraft malt hinter die Sidebar ein dunkles Rechteck, so breit wie der
  breiteste Text plus 4 px. Titel und alle Zeilen (auch leere) sind durch Rückwärts-Abstände genau −4 px breit, das Rechteck
  wird damit 0 px breit. Eine einzige breitere Zeile holt es zurück. Im Client-Code 1.21.11 nachgelesen.

## Abweichungen von der Vorlage
- **Schwarze Kontur um alle Zeichen** (Luca 23.12.2026: „Dünnen schwarzen Rahmen um alle Buchstaben und Zahlen, Satzzeichen“):
  `outlined` in `tools/build_hud2.py` zieht sie beim Pack-Bau um die Buchstaben aus dem Archiv, statt des bläulichen Schattens.
  Die Bilder sind dafür 2 px breiter, `KubyHud.run` zieht das je Zeichen ab.
- **Kontur überall gleich dick:** Die erste Fassung war 1/3 Pixel dick und wurde bei GUI 4 mal 1, mal 2 Bildschirmpunkte breit.
  Das sah wie ein Schatten aus (Luca, Screenshot). Jetzt 8/15 Pixel mit 15 Bildpunkten je Pixel: bei GUI 2, 3 und 4 auf allen
  Seiten genau 1, 2 und 2 Bildschirmpunkte. Einen echten Textschatten gibt es in der Sidebar nicht.
- Rang, Team, Job und One-Block stehen in normaler Schreibweise („VIP“, „KubyBande“) statt in Kapitälchen.
- Die Beschriftungen sind wie bisher nur deutsch, auch für englische Spieler.

## Stand
- 23.12.2026: eingebaut. Lokal geprüft: alle fünf Modi und der Langtest in beiden Fassungen ohne abweichenden
  Pixel, dazu Extremwerte (kein Team,
  Milliarden, lange Namen, Keyall aus, Verlust im Casino). SELFTEST 0 Fehler, ESC und Kisten sortieren mit Test-Spieler
  geprüft (siehe [[Menü-System]]). Im Spiel noch nicht geprüft.
