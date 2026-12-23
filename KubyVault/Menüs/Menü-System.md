# Menü-System
Zurück: [[🏠 Start]] · Liste: [[Menü-Übersicht]] · Wunsch: [[Offene Wünsche#Alte Menüs mit eigener UI]]

## Zwei Arten
- **Grafik-Menüs (Dialoge)**: Paper-Dialog mit dem **Dialog-Kit** – Kästen, Kacheln, Reiter, Knöpfe, Balken, Icons
  pixelgenau als Schriftzeichen (Schriften `kuby:k/…`, `ui/Canvas.java`, `UiDialog.java`, generiertes `KitData`).
  Jedes Menü mit **eigener Farbwelt** und Kopf-Grafik; großer Kategorie-Titel (`tools/build_headline.py`).
- **Normale Menüs (Truhen)**: nur wo man Items hineinlegt/herausnimmt oder echte Items zeigt (Markt, Aufträge,
  Abholbox, Verkaufen, Köpfe-Shop, Kasse, Losbude-Kauf). Mit Pack eigene Hintergründe je Menü (`ChestBg`,
  `tools/build_chest_bg.py`); Leiste mit Icon-Knöpfen, siehe [[Referenzen#Normale Menüs]]. Neuer Look mit Titelschild:
  [[Neue Truhen]].
- Ohne Pack (oder Bedrock): Truhen-Ersatz bzw. Bedrock-Formular.

## Regeln (Luca + SELFTEST)
- **Kein Scrollen** (Server-Test: 0 von 542 Menüs scrollen); Blättern als Pager „‹ 1/3 ›“ im Kopf.
- **Zurück-Knopf überall** („‹ Zurück“, ohne Verlauf „Schließen“).
- **ESC geht eine Seite zurück, Shift + ESC schließt ganz** (Luca 23.12.2026, alle Menüs, siehe unten).
- **Öffnen-Animation**: Welle aus 4 Bildern (`ui.open-animation-ticks: 2`); Shader-Vorhang wieder entfernt (07.12.).
- **Eigener Klang je Menüfamilie** (`MenuSounds`): Läden Ladenglocke, Casino Glockenspiel, Bank Tresor, Fortschritt
  Zaubertisch, Kampf Netherit, Angeln Platschen, Admin Eisenfalltür, Hilfe Buchseite …
- **Nicht zu wiederholter Stil – variieren** (Luca).
- Schriftzellen ≤ 256 px (sonst Kästchen), Vanilla-Icons als eigene Kopie im Pack (`kuby:k/v/…`).
- Hover-Hervorhebung geht in Vanilla-Dialogen nicht (erst mit Client-Mod).

## ESC und Shift + ESC (`ui/EscKey`)
- Minecraft schließt das Fenster bei ESC immer selbst und meldet dem Server nur den **Knopf ganz unten** (Dialog) oder „Fenster
  zu“ (Truhe). Shift meldet es nicht mit, liest aber gleich danach alle gehaltenen Tasten neu ein. Der Server wartet deshalb
  2 Ticks: kommt „schleicht“, bleibt alles zu, sonst geht das vorherige Menü auf.
- Verlauf je Spieler in `UiDialog` (Dialoge und Truhen-Menüs zusammen, höchstens 10 Seiten). Blättern ist kein eigener Schritt,
  das Hauptmenü ist immer der Anfang. Aus einem Befehl geöffnet: ESC schließt.
- Rund 20 Fenster sind so hoch, dass unten kein Knopf passt. Dort merkt der Server das Schließen daran, dass sich der Spieler
  wieder umsieht oder eine Taste drückt (`EscKey.watch`): das vorherige Menü kommt also erst mit der ersten Bewegung.
- **Neue Eingabefenster** immer über `UiDialog.dialog(p, canvas, inputs, …)` bauen: der Zurück-Knopf landet unten und ESC
  löst nie den Hauptknopf aus. `DialogType.notice` nicht verwenden (dort ist der einzige Knopf auch die ESC-Taste).
- Grenzen: In Truhen-Menüs geht die Inventar-Taste (E) denselben Weg wie ESC. Auf dem Mac liest Minecraft die Tasten nicht neu
  ein, dort geht Shift + ESC nur zurück. Wer Schleichen auf „Umschalten“ gestellt hat und gerade schleicht, schließt mit
  ESC ganz. Bedrock: Kreuz schließt wie bisher.
- Test: `tools/loadtest/esc_test.js` spielt das im Server-Test mit einem echten Netzwerk-Spieler durch.

## Kisten sortieren (`listener/ChestSortListener`, `util/ChestSort`)
- Linksklick neben das Fenster mit leerem Mauszeiger (Luca 23.12.2026): Kiste, Fass, Shulker, Kisten-Lore und -Boot,
  Endertruhe, Team-Lager, Rucksack. Gleiche Items werden zusammengelegt, Reihenfolge wie im Kreativ-Inventar. Mit Item am
  Zeiger wird es wie gewohnt fallen gelassen. Schalter `kisten-sortieren`.

## Technik
- Code: `gui/*` (83 Klassen), `ui/*`, `service/UiPackService.java`, `MenuSounds`.
- Prüfen: `python3 tools/check_fonts.py`, `/kp selftest` („LAYOUT 0 Auffälligkeiten“).

Verwandt: [[Pack-Aufbau]] · [[Grafik-Stil]] · Neue UI: [[UI-Neu Start]] (Maße und Grenzen: [[UI-Technik für das Archiv]])
