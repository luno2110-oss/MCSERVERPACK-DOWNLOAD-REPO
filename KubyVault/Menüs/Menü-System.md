# Menü-System
Zurück: [[🏠 Start]] · Liste: [[Menü-Übersicht]] · Wunsch: [[Offene Wünsche#Alte Menüs mit eigener UI]]

## Zwei Arten
- **Grafik-Menüs (Dialoge)**: Paper-Dialog mit dem **Dialog-Kit** – Kästen, Kacheln, Reiter, Knöpfe, Balken, Icons
  pixelgenau als Schriftzeichen (Schriften `kuby:k/…`, `ui/Canvas.java`, `UiDialog.java`, generiertes `KitData`).
  Jedes Menü mit **eigener Farbwelt** und Kopf-Grafik; großer Kategorie-Titel (`tools/build_headline.py`).
- **Normale Menüs (Truhen)**: nur wo man Items hineinlegt/herausnimmt oder echte Items zeigt (Markt, Aufträge,
  Abholbox, Verkaufen, Köpfe-Shop, Kasse, Losbude-Kauf). Mit Pack eigene Hintergründe je Menü (`ChestBg`,
  `tools/build_chest_bg.py`); Leiste mit Icon-Knöpfen, siehe [[Referenzen#Normale Menüs]].
- Ohne Pack (oder Bedrock): Truhen-Ersatz bzw. Bedrock-Formular.

## Regeln (Luca + SELFTEST)
- **Kein Scrollen** (Server-Test: 0 von 542 Menüs scrollen); Blättern als Pager „‹ 1/3 ›“ im Kopf.
- **Zurück-Knopf überall** („‹ Zurück“, ohne Verlauf „Schließen“, ESC schließt bei Menüs von außen).
- **Öffnen-Animation**: Welle aus 4 Bildern (`ui.open-animation-ticks: 2`); Shader-Vorhang wieder entfernt (07.12.).
- **Eigener Klang je Menüfamilie** (`MenuSounds`): Läden Ladenglocke, Casino Glockenspiel, Bank Tresor, Fortschritt
  Zaubertisch, Kampf Netherit, Angeln Platschen, Admin Eisenfalltür, Hilfe Buchseite …
- **Nicht zu wiederholter Stil – variieren** (Luca).
- Schriftzellen ≤ 256 px (sonst Kästchen), Vanilla-Icons als eigene Kopie im Pack (`kuby:k/v/…`).
- Hover-Hervorhebung geht in Vanilla-Dialogen nicht (erst mit Client-Mod).

## Technik
- Code: `gui/*` (83 Klassen), `ui/*`, `service/UiPackService.java`, `MenuSounds`.
- Prüfen: `python3 tools/check_fonts.py`, `/kp selftest` („LAYOUT 0 Auffälligkeiten“).

Verwandt: [[Pack-Aufbau]] · [[Grafik-Stil]] · Neue UI: [[UI-Neu Start]] (Maße und Grenzen: [[UI-Technik für das Archiv]])
