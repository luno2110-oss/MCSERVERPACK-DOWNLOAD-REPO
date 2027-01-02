# Pilot: SMP-Bank (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Hauptmenü]], [[Pilot Homes]] · Regeln: [[Anforderungen an das Archiv (für ChatGPT)]]

`/bank` im SMP als Tresorraum: Tresortür im Kopf, Tresorwand mit vier warmen Lampen im Inhalt. Entwurf
„SMP-Bank-Tresorraum“, liegt unverändert unter `tools/assets/ui2/bank/` (Steckbrief, Vergleichsbilder, Vorschau).

## Wo es liegt
- Zweig `ui2-smp-bank` (02.01.2027), noch **nicht** in `main`. Wartet auf Gegenprüfung und Lucas „passt“.
- `KubySMP/bank/BankPanel`: zeichnet die 14 Zustände. `BankMenus`, `BankService` und `BankLedger` (Geld, Rechte,
  Klickwirkung) sind unverändert.
- Pack: Eintrag `bank/` in `SETS` von `tools/build_ui2_menu.py`, im Code heißen die Bilder `bank/<name>`.
- Bewegung: `tools/build_ui2_menulicht.py` (Plätze 36 bis 38) und Text-Shader, Effekt-Art 8 für die Tresorwand.

## Bewegung
- Tresorrad im Kopf und Münzen neben „Dein Geld“: Einzelbilder mit eigenem Takt, Schleife 10 Sekunden.
- Tresorwand: vier Lampen atmen, ein blauer Schein zieht einmal hin und her, ebenfalls 10 Sekunden.
- Wer Effekte ausgeschaltet hat, sieht das Standbild.

## Gelernt
1. **Große Wand unter dem Rahmen:** Liegt ein hohes Bild nicht im 36er-Raster des Rahmens, landet ein Rahmen-Teil in
   einer späteren Zeile und verdeckt es. Lösung: durchsichtiger Rand oben (`lead` in `SETS`), Wand ab (9, 36).
2. **Hohe Kästen und 45er-Symbole** brauchen mehr, dafür niedrigere Reihen (6 Reihen bzw. 3 zu 15), sonst verdeckt der
   Kasten sein eigenes Symbol.
3. **Mehrreihige bewegte Bilder:** Die Kennung im Zeichen zählt die Reihe (180 + Reihe), sonst sitzt das Licht versetzt.
4. Sehr große Beträge bis 999.999.999.999.999 passen ungekürzt, in kleiner Schrift.

## Zusammenführen mit /homes
Effekt-Art 7 gehört der Bewegung von `/homes` (eigener Zweig). Wer als Zweiter in `main` geht, muss `MENU_SIZE` in
beiden Shadern, `NAMEN` in `build_ui2_menulicht.py` und die Plätze `m36` aufwärts zusammenführen und die Bilder neu bauen.

## Stand
- 02.01.2027: eingebaut. Lokal mit dem Spiel-Shader geprüft: 14 Zustände in Deutsch und Englisch, Abweichung zum Entwurf
  höchstens 2 von 255 (Ausnahme: Schatten am X-Knopf bis 5, so auch im Hauptmenü), 176 Klickflächen wie im Entwurf
  und wie vorher, Schleife ohne Sprung. 42 Seiten durchgeklickt, jede Taste löst ihre eigene Funktion aus. Hauptmenü
  pixelgleich mit `main`. Noch nicht im echten Spiel angesehen.
- 02.01.2027: GitHub grün für Commit 54a2bfeb: Build, Server-Test (1185 Dialoge, 0 Fehler) und UI2-Skalen (Atlas
  8192 x 8192 in allen GUI-Größen, 0 Meldungen). UI2-Skalen öffnet `/bug`, nicht die Bank.
- Die Vorschau im Entwurf grenzt das Licht nur in Rechtecken ab, Schrift leuchtet dort leicht mit. Im Spiel nicht.
