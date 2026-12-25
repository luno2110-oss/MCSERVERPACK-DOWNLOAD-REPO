# Pilot: Bug-Menü (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Statistik und Duo-RTP]] · Feature: [[Beta]]

Archiv von ChatGPT Astra (25.12.2026): `Kuby-Bugmenue-Claude.zip`. Das ganze `/bug` als ein Satz: Melden, Auswahl von Art und
Bereich, Meine Bugs, Einzelansicht, Bug-Jäger, dazu Bewegung für die Seite Belohnungen.

## Wo es liegt
- Testzweig `ui2-bugmenue` (baut auf `ui2-stats-duo` auf), wartet auf Lucas Test.
- `beta/BugScreen` (Ablauf und Seiten), `beta/RewardPanel` (Inhalt der Belohnungen, Kopf und Reiter kommen aus `BugScreen.page`).
- Stift `ui/BugUi` (erbt von `JewelUi`), Grafiken `tools/build_ui2_bug.py` (Teile in `tools/assets/ui2/bug/`), Schriften `k/v*`,
  Code-Seite `ui/BugArt.java` (erzeugt), Bewegungen `block/fx/bug`.
- Neue Vorlage aufnehmen: `tools/assets/ui2/bug/ausgabe/` (Browser zeichnet Astras Code Bild für Bild), danach
  `build_ui2_bug.py aufnehmen <Ordner>`.

## Verhalten
- Der Entwurf (Art, Bereich, Text) bleibt bei Auswahl, Reiterwechsel, Abbruch der Eingabe und Fehlern erhalten. Er endet mit
  Zurück, Schließen, Verlassen des Servers oder erfolgreichem Speichern.
- Beim Speichern steht „Wird gespeichert …“, ein zweiter Klick zählt nicht. Danach öffnet sich „Meine Bugs“ mit der neuen Meldung
  oben und kurzem Funkeln. Fehler erscheinen rot unter dem Textfeld.
- Zeichen, die die Schrift nicht kennt, werden nur in der Anzeige ersetzt. Gespeichert wird der Text unverändert.
- Regeln, Belohnungen und Grenzen sind unverändert (siehe [[Beta]]).

## Technik
- Shader-Art 7: mehrere Wolkenbänder mit eigener Geschwindigkeit in einem Bild, dahinter eine Maske (Pokale, Berge). Kennung 247 mit
  Nummer 2 (Nacht), 3 (Bug-Jäger), 4 (Belohnungen); 32-px-Kacheln 248 ab 208 und 246, 64-px-Kacheln 250 ab 12.
- Kacheln über 255 GUI-Pixel Breite brauchen die dritte Stelle im Steuer-Pixel (4,0). Ohne sie lag der Himmel verschoben über Schild
  und Kappe (vom Shader-Test gefunden).
- `build_ui2_bug.py` baut auch die Platten der Questbanner ([[Pilot Battlepass und Quests]]); große Kacheln (250) enden vor 128.
- Die Aurora-Schrift kennt jetzt `#` (Nummer 95), in beiden Kopien (`belohnungen/` und `menu/font/`).

## Abweichungen von der Vorlage
- Text schreiben öffnet ein eigenes Eingabe-Fenster (Spiel-Grenze: kein Tippen im gezeichneten Feld).
- Bewegung mit 20 statt 60 Bildern je Sekunde, keine Hover-Reaktionen.
- Lange Namen werden kleiner geschrieben oder mit „…“ gekürzt, große Zahlen verkürzt.

## Stand
- 25.12.2026: eingebaut. Alle Seiten deutsch und englisch gezeichnet und mit Astras Bildern verglichen, Ebenen geprüft, Bewegungen mit
  dem echten Shader gezeichnet. Im Spiel noch nicht angesehen.
