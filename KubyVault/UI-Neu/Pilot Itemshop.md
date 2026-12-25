# Pilot: Itemshop im SMP (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Juwelenshop]] · Feature: [[Shops und Währungen]]

Archiv von ChatGPT Astra (24.12.2026): `Kuby-Itemshop-Claude.zip`. Übersicht mit zwei Marktständen (Daily Shop, Wochenende),
vier Bereiche, Suche, Rückfrage.

## Wo es liegt
- Seit 24.12.2026 in `main` (Luca: „Passt, mergen“), zusammen mit der Pack-Reparatur aus `ui2-audit-performance` (Commit
  `4d391c30`: neun Menü-Schriften laden wieder). Testzweig war `ui2-itemshop`.
- `gui/ShopItemScreen` ist der Ablauf (Öffnen, Suche, Kauf, Rückfragen), `gui/ItemShopPages` zeichnet, `ui/ItemShopUi` ist der
  Stift (erbt von `JewelUi`). `TradeScreens.shop` ist nur noch die Weiche. Ohne Pack: `ShopMenu`/`ShopSectionMenu` (Truhe).
- Grafiken: `tools/build_ui2_ishop.py` (Teile in `tools/assets/ui2/ishop/`), Schriften `k/s0` bis `k/s8`, `k/s36`, `k/s72`,
  `k/s90`, Code-Seite `ui/ItemShopArt.java` (erzeugt). Läuft in `build_headline.py` nach dem Juwelenshop.
- Bewegungen wie im Juwelenshop (`block/fx/shop`), Nummern ab 128. Darunter gehören sie dem Juwelenshop.
- 492 Artikelbilder in 25, 29, 48 und 58 px. Im Editor ergänzte Items ohne Bild bekommen das bisherige Item-Bild.

## Bewegter Abendmarkt (Archiv `Kuby-Itemshop-Animiert-Claude.zip`, 25.12.2026)
- Zweig `ui2-itemshop2` (baut auf `ui2-juwelenshop2` auf). Neu ist nur das Bild oben in der Übersicht, alles andere im Archiv ist der
  eingebaute Stand. Auftrag: `tools/assets/ui2/ishop/Einbau.md`, Code des Entwurfs: `tools/assets/ui2/ishop/markt/market.js`.
- Wolken (Umlauf 60 s), Vögel, Fahnen, Wimpel, Markisen, Laub, Laternen, Fenster und Wasserfall (Umlauf 20 s) hinter Uhr, Geschenk und
  Schildern. Die alten Effekte `lantern` und `cascade` sind weg, das steckt jetzt im Bild.
- **Technik** wie bei den Kulissen im Juwelenshop ([[Pilot Juwelenshop]]): Motiv 5, Sprite `block/fx/stg/k5.png` (0,7 MB), Szene
  `market()` im Text-Shader. Die Deckkraft des Grundbilds trägt zwei Masken (Himmel, Wasserfall).
- Nach einem neuen Entwurf: `markt/ausgabe.py`, dann `build_ui2_kulisse.py markt`, dann Juwelenshop und Itemshop neu bauen.
- Ohne Bewegungen, in anderen Versionen und auf Bedrock steht das bisherige Bild.

## Verhalten
- Normaler Kauf mit einem Klick, das Item liegt in der Abholbox, Meldung gut 2 Sekunden im Kopf (Fehler zusätzlich im Chat).
- Rückfrage nur vor „Aufnehmen“ (vom Markt genommen, Preis × `economy.reactivate-multiplier`) und vor dem Neuwurf.
- Steigt der Kurs, während das Fenster offen ist, wird nicht gekauft, sondern der neue Preis gezeigt.
- ESC aus Abholbox oder Verkaufen baut die Shop-Seite neu (`Canvas.onReturn`), sonst stünden dort alte Zahlen.
- Admins kommen über das Stand-Bild oben links in der Übersicht zum Shop-Editor.
- Englisch: Vanilla-Namen aus der Material-ID (`ItemNames.en`), eigene Items behalten ihren Namen.

## Abweichungen von der Vorlage
- Keine Hover-Reaktionen, kein Flug des Pakets zur Abholbox (Fenster kennen die Maus und einzelne Ereignisse nicht).
  Funken an der Abholbox und beim Neuwurf laufen, solange die Meldung steht.
- Die Suche fragt den Text in einem eigenen kleinen Eingabefenster ab.
- Abholbox und Verkaufen bleiben Truhen ([[Neue Truhen]]), die Börse ist unverändert.
- Mehr als 4 Wochenend- oder 6 Daily-Angebote (Config) blättern über einen Klick auf den Untertitel.

## Stand
- 24.12.2026: eingebaut. Ohne Server geprüft: alle Seiten deutsch und englisch auf Ebenen, alle 492 Namen passen (beide Sprachen)
  auf die Karten. Auf dem lokalen Testserver von Luca angesehen und freigegeben.
- 25.12.2026: bewegter Abendmarkt eingebaut, am selben Tag in `main` (Luca: „Passt“). Geprüft: Shader auf einer echten Grafikkarte gegen den Entwurf, 12 Zeitpunkte:
  im Mittel 0,1 von 255 daneben, einzelne Punkte am Saum der Markisen. 0,1 ms je Bild bei GUI 3, 0,4 ms bei GUI 6 (RX 5700 XT). 72
  Ansichten deutsch und englisch in richtiger Reihenfolge. Auf dem Testserver von Luca freigegeben.
