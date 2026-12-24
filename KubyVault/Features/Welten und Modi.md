# Welten und Modi
Zurück: [[🏠 Start]] · Modi: [[SMP]] · [[Survival]] · [[Skyblock]] · [[Hardcore SMP]] (Testzweig)

## Mechanik
- Modi **Hub (Lobby), SMP, Survival, Skyblock**. Getrennt je Modus: Inventar, Enderchest, Geld, XP, Homes, Abholbox,
  Battlepass, Kosmetik, Kits, Tags, Teams, Freunde, Markt, Orders, Kopfgelder, Quests.
- Grundsatz: **SMP = viel Geld, PvP · Survival = wenig Geld, ruhig, Farmen** (Ordnergruppe 6).
- **Hardcore SMP** (24.12.2026, Testzweig `ui2-hardcore-smp`): fünfter Modus mit 3 Leben je Woche und Sperre nach dem
  Tod, eigene Welt mit Nether und End. Modi stehen seitdem in `ModeService.PLAY_MODES` und `ALL_MODES`, ein neuer Modus
  wird dort eingetragen. Zutritt je Modus über `ModeService.registerGate`. Siehe [[Hardcore SMP]].
- PvP nur in SMP und Skyblock (`pvp.modi`; Skyblock außer am Spawn), Survival und Lobby ohne Spielerschaden.
- Befehle nur im passenden Modus (`modus-befehle`, z. B. `/battlepass` nur SMP, `/marry` und `/pet` nur Survival).
- Je Modus eine **leere Spawnwelt** (`spawn_smp`, `spawn_survival`, geschützt, keine Mobs/Wetter/Hunger) und eine
  **volle Terrain-Welt**. Kein Multiverse nötig. Weitere Welten: `farmwelt` (wöchentlich neu), `angelwelt`, Skyblock-
  Welten (`skyblock_nether`, `skyblock_end`), Bauwelt.
- **Deko bleibt**: kein Blätterzerfall, Ackerboden trocknet nicht aus (Spawnwelten, Hub, Kuby-Regionen;
  `SpawnWorldListener`).
- Hub: Kompass öffnet Modus-Wahl (Dialog mit 3 Karten, darunter die Zeile Hardcore SMP), Sichtbarkeits-Farbstoff, Lobby-Items gesperrt, Modus-NPCs,
  Hub-Editor (Border, Zeit, Wetter, Musik), Bearbeitungsmodus nur mit `kuby.hub.edit`.

## Befehle
- Spieler: `/modus [smp|survival|skyblock]`, `/hub`, `/smp`, `/survival`, `/spawn`, `/rtp`.
- Admin: `/kp welt [einrichten|neu <name> leer|normal|tp|spawnwelt]`, `/kp setspawn`, `/kp setworld`, `/kp create`,
  `/kp modusnpc setzen <modus> [skin] [Name]`, `/kp skyblock einrichten`, `/kp edit`.

## Stand
- 12.12.: alle Welten ohne Backup zurückgesetzt (Wunsch Luca). Offen: `/kp welt einrichten`, Spawns bauen,
  Skyblock-Welt neu einrichten.
- **13.12.2026 Hub-Weltgrenze repariert** (Luca: „nach einem Server Neustart wird die Worldboarder zurückgesetzt
  Spieler Spawnen dort und sterben sofort“): `HubSettingsService.applyAll` setzte bei jedem Start die Größe auf
  `hub-settings.border-size` (60) und ließ die Mitte bei 0/0. Jetzt `applyBorder`: nie kleiner als die aktuelle Grenze
  (Wachsen beim Bauen wird in `hub-settings.border-size` gespeichert), Spawn immer innen (sonst Mitte auf den Spawn),
  kein Grenz-Schaden im Hub, wer draußen steht, kommt alle 2 s zum Spawn. Nur der Hub-Editor setzt die Größe genau.

Verwandt: [[Scoreboard und Info-Leiste]] · [[NPCs und Personal]] · [[Admin]]

## Letzter Ort und /rtp (14.12.2026)

- Beim Betreten und beim Moduswechsel kommt man an seinem letzten Ort im Modus heraus (profiles.yml `<uuid>.orte`),
  sonst am Spawn. Lobby immer Spawn. Schalter `modes.letzter-ort`. Skyblock fragt `placedAtLastLocation`.
- `/rtp` bleibt in der Dimension (Nether/End des Modus), Nether-Suche unter der Decke.
- Bug-Suche 14.12.: Teleporte (/home, /tpa, Freund, Partner, Warp) gehen nie in die Welt eines anderen Modus
  (`ModeService.crossesMode`, geprüft in `Teleports.delayed`). Moduswechsel schließt zuerst offene Fenster. Vote-Coins
  werden in der Lobby erst beim nächsten Moduswechsel ausgezahlt; /daily und Quiz zahlen in der Lobby nach Survival.
- Befehle anderer Modi (config `modus-befehle`) werden in der Befehls-Vorschlagsliste ausgeblendet, samt Aliasen und `plugin:befehl`-Einträgen (21.12.2026, Luca: „in SMP kann man /angeln nicht einmal sehen“). `ModeCommandListener.onSend`, Auffrischen beim Moduswechsel und Betreten. Befehle ohne Rang-Recht blendet Minecraft selbst aus.
- RTP-Menü (21.12.2026): `/rtp` öffnet `RtpScreen` mit Oberwelt, Nether, End; `/rtp <dimension>` direkt. End: `Teleports.findEndCity` sucht mit `locateNearestStructure` eine Endstadt (1300 bis `rtp.end-city-radius` Blöcke) und landet daneben auf Endstein. Große Dimensions-Bilder warten auf Freigabe.
