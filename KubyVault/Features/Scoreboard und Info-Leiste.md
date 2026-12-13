# Scoreboard und Info-Leiste
Zurück: [[🏠 Start]]

## Scoreboard (Addon KubyScoreboard + Kern)
- Sidebar mit eigener Grafik: goldener Rahmen, **Logo je Modus** („KUBY SMP“ rot mit Pfeilen, „KUBY SURVIVAL“ grün,
  „KUBY SKYBLOCK“, „KUBY CASINO“ in der Casino-Region), Holzranken links/rechts. 1 Texel je Pixel, Sidebar 116 px.
- Alles in **Small Caps**, Beschriftungen weiß, Werte farbig (Rang grau, Kills rot, Tode gold, Keyall gelb, Online grün).
- Icons je Zeile; Survival: Stern (Level), Angel (Job), Token, Haus (Claimblöcke), Spawn, „/bauwelt“.
- Lobby zeigt Spieler je Modus. Zahlen rechts ausgeblendet. Lange Zeilen gekürzt. Ohne Pack: Text-Version.
- **Geld-Zählanimation** (grün/rot, Ton, Abschlusston), auch in der Actionbar. Moduswechsel ohne Zählen.
- Große Beträge „Mio$“/„Mrd$“.

## Info-Leiste (oben, Platz der Bossbar)
- `/bossbar` (auch `/infoleiste`): Elemente Geld, Job, Ort, Uhrzeit, verfolgte Quest; Designs **Wald, Kristall,
  Krone, Frost**; Skyblock 4 eigene Rahmen (Insel, Wolke, Nether, End). Survival-Leiste mit Holz und Blättern.
- Java-only (Bedrock sieht die Werte im Scoreboard).

## Actionbar
- 7 Stellungen in `/settings` (Geld + XP, Nur Geld, Nur XP, Alle Währungen, Koordinaten, Uhrzeit, Aus).

## Dateien
- Code: `service/InfoBar.java`, `ui/HudBar.java`, `service/HotbarDisplay.java`, Addon `KubyScoreboard-v1.0.2`.
- Grafik: `tools/build_sb_pack.py`, `build_sb_casino.py`, `build_infobar_sky.py`, `extract_infobar.py`,
  `tools/assets/infobar`, `infobar_sky`.
- Referenzen: Video „Scoreboard_Money“, „GELD_XP-Anzeige“, Release „Neue-referenzen“ (Info-Leiste).

## Stand
- Fertig. **Offen 5.17:** Sitz des Rahmens bei GUI-Größe 2, 3, 4 im Spiel prüfen.

Verwandt: [[Welten und Modi]] · [[Einstellungen]] · [[Pack-Aufbau]]
