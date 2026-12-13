# Hauptmenü
Zurück: [[Menü-Übersicht]]

- `/menu` (auch `/kp befehle`): Dialog wie ein App-Starter, Kopf goldener Titel „Menü“ auf Nachtblau (Farbwelt
  `hub`), Name, Modus, Coins und Juwelen; Schnellknöpfe Spawn, Wildnis, Homes …; Kacheln nach Bereichen (z. B. Alltag
  mit „Börse“).
- **Eigenes Menü je Modus**: SMP rote Kacheln, Survival grün (Angeln, Jobs, Quests, Haustiere, Farmpass, Warps,
  Grundstücke, Heiraten, Bank), Skyblock eigene.
- Einträge aus Registrierung (`registerMainEntry`), damit Addons eigene Kacheln bringen.
- Icons: `tools/build_hub_icons.py` (Sprites `hb_`), `tools/hub_pixel_icons.py`, 3D-Würfel für Blöcke.
- Code `gui/MainMenu.java`, `MainScreen.java`. Stand: fertig, Test im Spiel offen.
