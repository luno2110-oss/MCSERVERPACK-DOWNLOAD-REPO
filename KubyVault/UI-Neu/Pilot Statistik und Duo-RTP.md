# Pilot: Statistik (SMP) und Duo-RTP (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Itemshop]] · Feature: [[SMP]]

Archiv von ChatGPT Astra (25.12.2026): `Kuby-Stats-Duo-RTP-Claude.zip`. Zwei Menüs mit bewegten Bildern: Burg im Abendrot
(Statistik), zwei Portale bei Nacht (Duo-RTP).

## Wo es liegt
- Seit 25.12.2026 in `main` (Luca: „Passt“). Testzweig war `ui2-stats-duo`.
- Statistik: `gui/StatsPage` zeichnet, `gui/StatsScreen` liefert Daten und Wege. Nur im SMP; Survival, Skyblock und Spawn behalten
  die bisherige Ansicht. Ohne Pack: wie bisher.
- Duo-RTP: `gui/DuoScreen` (Ablauf und Darstellung). Ohne Pack: `RtpQueueMenu` (Truhe). `/rtpqueue` tritt weiter direkt bei, das
  Menü kommt über `/menu` (oder `rtpqueue.open-menu` in der config.yml).
- Regeln der Warteschlange unverändert (`service/RtpQueueService`), neu sind nur `state`, `partner` und die Meldung an offene Menüs.
- Stift `ui/DuoUi` (erbt von `JewelUi`), Grafiken `tools/build_ui2_duo.py` (Teile und Bewegungen in `tools/assets/ui2/duo/`),
  Schriften `k/u*`, Code-Seite `ui/DuoArt.java` (erzeugt), Bewegungen `block/fx/duo`.

## Verhalten
- Klicks Statistik: Spielzeit (nur eigenes Profil) `/spielzeit`, Liga-Bild eigenes Profil `/rank`, fremdes `/ranking`, Guthaben und
  Vermögen `/baltop`, Trophäen `/ranking`, Casino `/casino stats`.
- Duo-RTP: sieben Zustände (bereit, sucht, kein sicherer Ort, gefunden, abgelaufen, beschäftigt, im Kampf). Ein offenes Fenster
  wechselt von selbst. Schließen und Zurück verlassen die Warteschlange nicht.
- Namen fahren nur beim Öffnen (eigene Karte) und beim echten Treffer (beide) herein, nicht bei jeder Aktualisierung.

## Technik
- Bewegungen dürfen jetzt UNTER Karten und Texten liegen: `Canvas.duoFx(szene, zeile, reihenfolge)` begrenzt die Textzeile.
  Dazu gehört das Rahmen-Zeichen `U+E07D` (Schrift `kuby:fxb`), das auch nach unten reicht. Mit dem alten `U+E07F` lag im
  Spiel das Portal über dem Trophäen-Schild (Luca, 25.12.2026, behoben).
- Ziehende Wolken (Shader-Art 6, Kennung 247): ein Bild mit Himmel, Wolkenband und Maske, nur die Uhr darin läuft (vier Bilder, der
  Client überblendet). Spart gegenüber fertigen Bildfolgen viele tausend Bilder.
- Kennungen im Shader: 248 und 246 (32 px), 250 (64 px), 247 (Wolken); Shops behalten 251 und 252.
- Klingenlicht: Schriftkacheln je Tick (`DuoArt.flash`), vom Server geschickt wie beim Rangaufstieg.

## Abweichungen von der Vorlage
- Nach einem Treffer schließt sich das Fenster nach 3 Sekunden von selbst: man steht dann schon im Kampf.
- Die Karten fahren in ganzen GUI-Pixeln, die Bilder wechseln 20-mal je Sekunde (mehr zeigt der Client nicht).
- Keine Hover-Reaktionen (Fenster kennen die Maus nicht).
- Sehr große Zahlen werden gekürzt (z. B. 999 Bio. $), damit nie eine Stelle abgeschnitten wird.

## Stand
- 25.12.2026: eingebaut. Alle Zustände deutsch und englisch gezeichnet und mit Astras Bildern verglichen, Ebenen geprüft, Shader auf
  einer echten Grafikkarte übersetzt und gezeichnet. Im Spiel noch nicht angesehen.
