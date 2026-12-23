# Neue Truhen
Zurück: [[UI-Neu Start]] · Verwandt: [[Menü-System]] · [[Shops und Währungen]] · [[Survival]]

Luca, 23.12.2026: zwei Bilder von einem anderen Server (Truhen „MARKT“ und „ORDERS“ mit Titelschild, dunklen Feldern und
Symbolen unten), dazu „sag mir davor Bescheid, dann sag ich, welche bleiben“. Ausgewählt: **Markt, Orders, Abholbox, Anbieten,
Verkaufen** („A ohne Item-Preise“). Den Entwurf hat hier Claude gezeichnet, freigegeben mit „Ja, einbauen“.

Am 24.12.2026 kamen auf Lucas „Alle sechs“ dazu: **Enderchest, Totenkiste, Team-Lager, Rucksack, Kistenladen (Kunde und
Besitzer), Köpfe**. Freigegeben mit „Ja, einbauen“.

**Stand:** Zweig `ui2-truhen`, noch nicht in `main`. Luca testet zuerst auf dem Testserver.

## Was die Knöpfe tun
| Truhe | Leiste (Platz 0 bis 8 der letzten Reihe) |
|---|---|
| Markt | Aktualisieren, Suchen, Sortieren, ◀, –, ▶, Meine Angebote, Abholbox, Item anbieten |
| Orders | Aktualisieren, Suchen, Sortieren, ◀, –, ▶, Meine Orders, Abholbox, Neue Order |
| Abholbox | Alles abholen, Alles verkaufen (zweiter Klick), –, ◀, –, ▶, –, Seite für XP, Seite für Juwelen |
| Anbieten | So geht's (0), Weiter (4), Abbrechen (8) |
| Verkaufen | So geht's (0), Verkaufen (4), Abbrechen (8) |

| Enderchest (6 Reihen) | Info (45), Sortieren (46), Reihe 4 und 5 freischalten (53) |
| Totenkiste (6) | Info (45), Schutz-Stufe (46), nächsten Platz kaufen (53) |
| Team-Lager (4) | Info (27), Seite 1 (30), Seite 2 (32), Erweitern (35) |
| Köpfe (6) | Bereiche in Reihe 1; Suchen (45), Geld (46), ◀ (48), ▶ (50), Schließen (53) |
| Rucksack (1 bis 6) | keine Leiste, je Größe ein eigener Rahmen |
| Laden (Kunde) | links Kaufen (grün), rechts Verkaufen (rot): die ganze Fläche ist anklickbar |
| Dein Laden (6) | Lager (1), Ware (4), Laden schließen (7), Menge (19 bis 25), Verkaufspreis, Kasse, Ankaufspreis |

- Markt und Orders: 36 Einträge je Seite, Reihe 5 bleibt frei. Suche nach deutschem und englischem Namen, Verkäufer und
  Verzauberung. Rechtsklick auf Suchen löscht die Suche.
- Neue Order: Item aus der Liste (oder Suche), dann Menge und Stückpreis. `/orders add` gibt es weiter, beide nutzen
  `OrdersMenu.create`. Was sich nie liefern lässt (Tränke, Bücher, Bedrock …), steht nicht in der Liste (`OrderPickMenu.NEVER`).
- Die Markt-Übersicht vor der Truhe und `AbholboxScreen` (Dialog) sind weg.
- Ohne Pack und auf Bedrock: normale Truhe mit denselben Knöpfen als Minecraft-Items.

## Technik
- Bilder und Symbole: `tools/build_chest2.py` (Rahmen, Titel deutsch und englisch im Bild) und `tools/chest2_icons.py`
  (15 Symbole, 16 px). Beides läuft in `build_ui_pack.py` mit, nach `build_chest_bg.py`.
- Das Bild steht 13 px über das Fenster hinaus: Zeichen in `kuby:chest` ab U+E100 mit `ascent` 26 (13 normal + 13).
- Java: `ChestBg.window(name, englisch)`, `GuiMenu.window()` und `styled()`, `Items.button(pack, symbol, ersatz, …)`,
  `ListMenu` (Suche, Sortierung, Seiten), `TextInput` (Eingabefenster mit mehreren Feldern).
- **Der Titel muss weiß sein.** Der Client malt Fenstertitel ohne Farbe in 404040, ein Bild wird dann fast schwarz.
- Freie Plätze unter den Item-Feldern sind mit einem unsichtbaren Item belegt (`Items.blocked`), sonst landet beim Shift-Klick
  etwas neben den Feldern.
- Zweiter Teil: `tools/build_chest3.py` (Rahmen) mit denselben Symbolen aus `chest2_icons.py`. Alte Truhen ohne `GuiMenu`
  holen sich den Titel mit `ChestBg.windowOr(pack, name, spieler, ersatz)`.
- **Team-Lager:** alle Mitglieder teilen sich ein Inventar. Symbole und Englisch gibt es darin nur, wenn alle Zuschauer das
  Pack haben bzw. Englisch spielen (`TeamService.restyle`); der Rahmen kommt je Spieler über `titleOverride`.
- **Totenkiste:** immer nur ein Zuschauer (`TotenkisteListener`). Vorher hatte jeder eine eigene Kopie, so ließen sich Items
  verdoppeln. Der Besitzer schließt beim Öffnen fremde Zuschauer.
- Tests: `gui/ChestCheck` im SELFTEST, dazu klickt der Test-Spieler in `tools/loadtest/esc_test.js` alle fünf Truhen durch.
