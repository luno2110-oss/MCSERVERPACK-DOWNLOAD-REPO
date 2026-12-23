# Pilot: Duelle, Turnier und Trophäen im SMP (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Scoreboard]] · Feature: [[SMP]]

Zwei Archive von ChatGPT Astra (23.12.2026): `Kuby-PvP-V2-Claude.zip` (Duelle, Turnier, Trophäen mit den drei Reitern
**Mein Rang**, **Belohnungen**, **Rangliste**) und `Kuby-Rangschimmer-Claude.zip` (Lichtschimmer über dem großen Wappen). Der
Schimmer ist ein Zusatz zum PvP-Menü, darum sind beide zusammen eingebaut.

## Wo es liegt
- Zweig `ui2-pvp` (baut auf `ui2-scoreboard` auf), seit 23.12.2026 in `main` (Luca: „passt, merge es in main“).
- KubySMP: `gui/PvpPanel` zeichnet, `gui/SmpScreens` liefert Daten und Klicks, `gui/TrophyBoard` macht aus der sortierten
  Liste Top 10 und eigenen Platz. Ohne Pack bleiben die Truhen (`DuelMenu`, `TournamentMenu`, `TrophyMenu`).
- `/rank` öffnet „Mein Rang“ (Luca 23.12.; ersetzt `/trophaeen`, das nur Text in den Chat schrieb).
- `/ranking` öffnet den Reiter „Rangliste“: KubySMP meldet ihn mit `registerTrophyRanking` beim Core an. Ohne KubySMP kommt
  wie bisher `TopListScreen`. `/baltop` ist unverändert.
- Pack: `tools/assets/ui2/pvp/` (`teile/` = Archiv-Teile, die `build_ui2_menu.py` zusammensetzt, `pack/`, `karten/`). Zeichen ab
  `U+EE37` und `U+ED82`.
- Schimmer: `tools/assets/ui2/pvp/schimmer/`, kopiert von `build_fx.py`, gezeigt mit `Canvas.rankShimmer(liga, klein)`. Ein
  Lichtlauf dauert 1,6 s, danach 3 s Pause. Nur mit Java 1.21.11 sichtbar, sonst bleibt das Wappen still.

## Gelernt
1. **Kanten an die Rahmenreihen legen:** Kulisse, Wappen und Kasten kamen in Teilen, deren Kanten versetzt zu den 36 px hohen
   Rahmenreihen lagen. Übereinander reichte der Weg von 53 px nicht. Lösung: Teile zu einem Bild zusammensetzen, das an einer
   Rahmenreihe anfängt (`PVP_JOIN`), dann stören sich die Ebenen nicht.
2. **Karten, die sich mit Schatten überlappen**, als einen Streifen je Auswahl bauen statt sechs Ebenen.

## Abweichungen von der Vorlage
- Frühere Ligen mit offener Belohnung zeigen „Abholbar“ (im Archiv gab es nur abgeholte Vorstufen).
- Köpfe sind die 16 Ersatzköpfe von Astra, je Spieler immer derselbe (nach UUID), keine echten Skins.
- Laufendes Turnier heißt weiter „Läuft · Runde 2“. Englische Überschriften sind in der UI-Schrift geschrieben.

## Stand
- 23.12.2026: eingebaut. Lokal geprüft: alle 113 Ansichten ohne abweichenden Pixel, Klickflächen vollständig, deutsch und
  englisch, Extremwerte; Schimmer liegt auf allen 12 Wappen richtig. Ältere Menüs unverändert. Im Spiel noch nicht geprüft.
