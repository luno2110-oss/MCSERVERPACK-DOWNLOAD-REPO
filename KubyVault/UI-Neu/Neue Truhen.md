# Neue Truhen
Zurück: [[UI-Neu Start]] · Verwandt: [[Menü-System]] · [[Shops und Währungen]] · [[Survival]]

Luca, 23.12.2026: zwei Bilder von einem anderen Server (Truhen „MARKT“ und „ORDERS“ mit Titelschild, dunklen Feldern und
Symbolen unten), dazu „sag mir davor Bescheid, dann sag ich, welche bleiben“. Ausgewählt: **Markt, Orders, Abholbox, Anbieten,
Verkaufen** („A ohne Item-Preise“). Den Entwurf hat hier Claude gezeichnet, freigegeben mit „Ja, einbauen“.

**Stand:** Zweig `ui2-truhen`, noch nicht in `main`. Luca testet zuerst auf dem Testserver.

## Was die Knöpfe tun
| Truhe | Leiste (Platz 0 bis 8 der letzten Reihe) |
|---|---|
| Markt | Aktualisieren, Suchen, Sortieren, ◀, –, ▶, Meine Angebote, Abholbox, Item anbieten |
| Orders | Aktualisieren, Suchen, Sortieren, ◀, –, ▶, Meine Orders, Abholbox, Neue Order |
| Abholbox | Alles abholen, Alles verkaufen (zweiter Klick), –, ◀, –, ▶, –, Seite für XP, Seite für Juwelen |
| Anbieten | So geht's (0), Weiter (4), Abbrechen (8) |
| Verkaufen | So geht's (0), Verkaufen (4), Abbrechen (8) |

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
- Tests: `gui/ChestCheck` im SELFTEST, dazu klickt der Test-Spieler in `tools/loadtest/esc_test.js` alle fünf Truhen durch.
