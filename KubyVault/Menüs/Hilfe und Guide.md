# Hilfe und Guide
Zurück: [[Menü-Übersicht]]

- **Survival-Hilfe** `/hilfe [seite]`: Dialog-Karussell, 31 Seiten nach Referenz, 7 Farbthemen, je Seite Titel,
  „So geht's“, Befehle, Aktions-Knopf (ruft den Befehl). Grafik `tools/build_help_icons.py`, `tools/assets/help_icons`.
- **Guide** `/guide` (SMP; `/hilfe` öffnet dort den Guide; Skyblock eigene 11 Seiten): 12 Seiten Übersicht … Regeln &
  Support. Inhalt in `guide.pages` mit Auszeichnung (`# Überschrift`, `> /befehl - Text`, `[Text](seite)`,
  `{discord}`), Englisch `name-en`/`lines-en`. Grafik `tools/build_guide.py`, `extract_guide.py`.
- **Regeln** `/regeln [n]`: 12 Paragraphen in 8 Farben, Texte in `regeln.yml` (Plugin-Ordner, live änderbar).
  `/report <Spieler> [Grund]` → Team-Bereich.
- **Befehlsliste** `/befehle` (mehrere Seiten, muss alle Befehle enthalten).
- Referenzen: Release „Referenzen“ (Hilfe-Seiten je Feature), „Neue-referenzen“ (Regeln).
