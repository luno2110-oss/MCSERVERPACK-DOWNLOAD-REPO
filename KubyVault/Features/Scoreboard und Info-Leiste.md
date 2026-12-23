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

- **Neues Aussehen (UI 2.0, 23.12.2026)** für Java mit Pack aus dem Archiv von Astra: [[Pilot Scoreboard]] (Zweig
  `ui2-scoreboard`). Das alte bleibt für `scoreboard.hud2: false`; Bedrock und Spieler ohne Pack sehen weiter Text.

## Info-Leiste (oben, Platz der Bossbar)
- `/bossbar` (auch `/infoleiste`): Elemente Geld, Job, Ort, Uhrzeit, verfolgte Quest; Designs **Wald, Kristall,
  Krone, Frost**; Skyblock 4 eigene Rahmen (Insel, Wolke, Nether, End). Survival-Leiste mit Holz und Blättern.
- Java-only (Bedrock sieht die Werte im Scoreboard).

## Tabliste (seit 14.12.2026, Lucas Vorlagen Kuby-Tabliste.zip und V2)
- Kern `service/TabListService`, als einziger Teil des Projekts für Kopf, Fuß, Listennamen und Reihenfolge zuständig.
- Grafiken **von Luca**, unverändert im Pack `assets/kubytab` (Schrift `kubytab:ui`): 16 Badges U+E800–E80F, Haken E810,
  Logo E811 (50 hoch, ascent 43), Banner E812 (52 hoch, ascent 44). Zeichen und Namensfarben in `ui/TabArt`
  (aus `tools/assets/tabliste/zeichen.json`, `rangfarben.json`), Vorlage `vorlage_v2.png`. Gruppen moderator → mod,
  supporter → support.
- Kopf: 5 Leerzeilen, Logo, Leerzeile, „✦ NETZWERK · MODUS · PING ✦“. Andere Modi zeigen das Scoreboard-Logo.
- Zeile: Badge, Name in Rangfarbe, [Clan] (Team, gekürzt ab 10 Zeichen), Addon-Symbole, Haken bei Discord. Grafiken weiß
  und ohne Textschatten (`ShadowColor.none()`), sonst färbt Minecraft sie nach.
- Sortiert über `setPlayerListOrder` (Gewicht), Spalten verteilt Minecraft (max. 20 Zeilen, 56 = 19/19/18).
- Fuß: 5 Leerzeilen, Banner, Leerzeile, /vote · /juwelenshop · /discord als Text.
- Schalter `tabliste.aktiv / grafik / banner / intervall-ticks`. Ohne Pack: Text („VIP Name“).
- Tab-Fix 14.12.: Logos je Modus (SMP `kubytab:ui` E811, Hub/Survival/Skyblock `kubytab:modi` E820–E822). Name,
  Clan, Statistik als eigene Komponenten in `minecraft:default` (sonst erben sie die Grafik-Schrift → Kästchen).
  Leerzeilen über dem Logo je Spieler nach Anzahl der Bossbars (`TabListService.linesAbove`). Listennamen als Text,
  solange ein Java-Spieler online das Pack abgelehnt hat (`UiPackService.refused`).
- Köpfe in der Liste zeichnet Minecraft nur bei verschlüsselter Verbindung (online-mode=true, kein Proxy ohne
  Verschlüsselung). Fehlen sie, liegt es am Server, nicht an Kuby.
- Offen: im Spiel alle vier Modi mit zwei Spielern, GUI-Größe 2 und 3, hell und dunkel.

## Actionbar
- 7 Stellungen in `/settings` (Geld + XP, Nur Geld, Nur XP, Alle Währungen, Koordinaten, Uhrzeit, Aus).

## Dateien
- Code: `service/InfoBar.java`, `ui/HudBar.java`, `service/HotbarDisplay.java`, Addon `KubyScoreboard-v1.0.2`.
- Tabliste: Pack `assets/kubytab` (Lucas Grafiken), Vorlage `tools/assets/tabliste/`.
- Grafik: `tools/build_sb_pack.py`, `build_sb_casino.py`, `build_infobar_sky.py`, `extract_infobar.py`,
  `tools/assets/infobar`, `infobar_sky`.
- Referenzen: Video „Scoreboard_Money“, „GELD_XP-Anzeige“, Release „Neue-referenzen“ (Info-Leiste).

## Stand
- Fertig. **Offen 5.17:** Sitz des Rahmens bei GUI-Größe 2, 3, 4 im Spiel prüfen.

Verwandt: [[Welten und Modi]] · [[Einstellungen]] · [[Pack-Aufbau]]
