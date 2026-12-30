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

## Bewegte Arenen (Archiv `Kuby-Duelle-Turnier-Claude.zip`, 25.12.2026)
- Zweig `ui2-duelle-turnier` (baut auf `ui2-itemshop2` auf). Neu ist nur die Bewegung der beiden Banner; Grafiken, Texte, Tasten und
  Klickflächen sind der eingebaute Stand. Auftrag und Code des Entwurfs: `tools/assets/ui2/pvp/arena/` (`Einbau.md`, `arena.js`).
- Duelle: Fahnen, Feuer, Wolken, Vögel, Schnee und Glanz auf dem Eis. Turnier: Fahnen, Girlanden, Feuer, Sonnenstrahlen, Staub.
  Umlauf 16 s, für alle Spieler dieselbe Uhr, läuft beim Blättern weiter.
- **Technik** wie bei den Minen der Spawner ([[Pilot Spawner]]): Art 11 im Text-Shader, Sprites `block/fx/pvp/h3` und `h4` (zusammen
  0,5 MB), Kennung 216 + Reihe, gebaut von `tools/build_ui2_arena.py`. `Ui2.banner(…)` legt je Reihe einen Effekt genau in Zeile und
  Ebene des Standbilds. Die früheren Lichtpunkte auf den beiden Bannern (`DUELS`, `TOURNAMENT`) sind weg.
- Nach einem neuen Entwurf: `arena/ausgabe.py`, dann `build_ui2_arena.py uebernehmen`, Zahlen aus `lage.txt` in den Shader (der Bau
  bricht ab, wenn sie nicht passen), dann `build_ui2_arena.py resourcepack/KubyUI`.
- Ohne Bewegungen, in anderen Versionen und auf Bedrock steht das bisherige Bild.

## Bewegte Trophäen (Archiv `Kuby-Trophaeen-Banner-Claude.zip`, 30.12.2026)
- Seit 30.12.2026 in `main` (Luca: „passt“), Testzweig war `ui2-trophaeen-banner`. Neu ist nur die Bewegung hinter „Mein Rang“ und „Rangliste“; Grafiken, Texte
  und Klickflächen sind unverändert. Auftrag, Code und Teile: `tools/assets/ui2/pvp/nord/`.
- **Mein Rang:** Nordlicht, Sterne, Wolken und Fahnen laufend im Text-Shader (Art 11, Motiv 2, Sprite `block/fx/pvp/h5`). Nur die oberen
  drei Reihen der Halle sind bewegt (`Ui2.layer(…, live, 3)`), auch während des Rangaufstiegs. Wappenglanz und Laternen bleiben.
- **Rangliste:** dieselbe Szene wie „Bug-Jäger“, einen GUI-Pixel tiefer. Darum keine neuen Bildfolgen: Platte `quest_podest` (aus
  `build_ui2_bug.py`) und die Bewegungen `jaeger`. Die alten sechs Sterne und zwei Laternen (`MotionScene.PODIUM`) sind weg.
- **Abweichung:** Umlauf des Nordlichts 32,4 statt 32 s, Wolken 133 statt 128 s. Die Uhr des Clients (GameTime) springt alle 1200 s auf
  null, nur Teiler davon laufen ohne Ruck durch. Podest mit 20 statt 60 Bildern je Sekunde wie im Bug-Menü.
- Nach einem neuen Entwurf: `nord/ausgabe.py <Ordner>`, `NORTH_STARS` aus `lage.txt` in den Shader, Shader ins Pack kopieren (`build_fx.py`),
  dann `build_ui2_arena.py` und `build_ui2_bug.py`.
- Geprüft: Nordlicht auf einer echten Grafikkarte gegen den Entwurf, 12 Zeitpunkte, höchstens 7 von 255 Stufen daneben, rund 0,1 ms je
  Bild (RX 5700 XT). 1.184 Ansichten deutsch und englisch in richtiger Reihenfolge. Im Spiel noch nicht angesehen.
- **Himmel zwischen den Zinnen** (30.12.2026, `aurora.js` von ChatGPT korrigiert): die alte Himmelsmaske kannte je Reihe nur einen
  gespiegelten Rand, das Nordlicht endete zwischen den Türmen rechts an einer waagerechten Kante. Jetzt liefert `skySpans(y)` mehrere
  Abschnitte je Reihe, links und rechts eigene; `nord/ausgabe.py` setzt daraus die Deckkraft 254 im Sprite. Shader und `NORTH_STARS`
  unverändert. Wieder 12 Zeitpunkte gegen den Entwurf: höchstens 7 von 255 Stufen daneben, höchstens 7 Bildpunkte je Bild über 2 Stufen.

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
- 25.12.2026: bewegte Arenen eingebaut, am selben Tag in `main` (Luca: „Passt“). Geprüft: Shader auf einer echten Grafikkarte gegen den Entwurf, je 12 Zeitpunkte:
  höchstens 4 Bildpunkte je Bild sichtbar daneben. 0,14 ms je Bild bei GUI 3, rund 0,6 ms bei GUI 6 (RX 5700 XT). 36 Ansichten deutsch
  und englisch in richtiger Reihenfolge, Standbilder unverändert. Auf dem Testserver von Luca freigegeben.

## Effektarchiv V1 (24.12.2026, in `main`)
- Archiv „Kuby-Effektarchiv-V1“ von Astra: `Gesamt.patch` passte ohne Abweichung auf `main` (db49d3aa). Quellen und Anleitung
  liegen unter `tools/assets/ui2/pvp/partikel/` (206 Sprite-Animationen, `Particles.java`, `Hero.java`, `RankFX.java`, `art/`) und
  `tools/assets/ui2/pvp/aufstieg/` (105 Bilder `frames/<Rang>_<Tick>.png`, `takt.json`, `Einbau.md`, `README.md`, `src/`).
  Vorschau-HTML (13 MB) und Referenzvideo (5 MB) sind nicht im Repo.
- Lichtpartikel: `Canvas.sceneMotion(Szene, Liga, Leisten-x, Licht, Glanz)` einmal nach dem Zeichnen, einzelne Lichter mit
  `Canvas.sparkAt(Spark, x, y)`. Sprites `block/fx/motes/<n>` (Blau 249, Grün = Nummer), der Client spielt sie selbst ab.
  Die zwölf Wappenhälften in `teile/` haben keine fest gezeichneten Sterne mehr.
- Rangaufstieg: nur im Reiter „Mein Rang“, wenn der Rang höher ist als beim letzten Ansehen (`last-rank-view` in stats.yml,
  alte Konten starten mit dem aktuellen Stand). `UiDialog.showRank` zeigt 32 Zwischenbilder in 110 Ticks
  (`PvpPanel.RISE_TICKS`), ab Tick 40 mit den Bildern `block/fx/rise/<Rang>_<Tick>` (256 × 256 bei 52, 30; Blau 240 bis 244,
  Grün = Tick). Bei ausgeschalteter Menü-Animation, ohne Pack oder mit anderer Version kommt gleich die normale Ansicht.
- Töne (Luca 24.12.: „passende Soundeffekte, wenn man den Rankup bekommt“): `SmpScreens.rankSound` spielt je Schritt
  `Sfx.Kind.RANK_*` (Zähler immer höher, Leiste voll bei Tick 40, Rückstoß 43, Funken 46, Lichtströme 49 bis 59, Blitz 61,
  Fanfare beim neuen Wappen 65, Rest zählt leise hoch). Ohne Animation kommt nur die Fanfare. Die Einstellung „Sounds“ gilt.
  `UiDialog.showRank` hat dafür den Auslöser `cue` (Tick, -1 = ohne Animation).
- Schalter: `-Dkuby.ui.noParticles=true` (keine Partikel), `-Dkuby.ui.rankSweep=true` (früherer Wappenglanz dazu).
- Test: `/kubytest rang <Spieler> <von> <nach> [x<Faktor>]` setzt Trophäen und öffnet „Mein Rang“; mit Faktor steht jeder
  Schritt länger und der Server schreibt `[Rang-Test] Tick <n>`. Braucht `kubytest.erlaubt: true`. Bilder aus der CI gibt es
  dazu nicht: Luca am 24.12. „lass die Bilder weg“, er sieht es sich selbst an (der Ablauf „Effekte im Client“ ist wieder
  entfernt). Im Spiel ungeprüft: Sichtbarkeit der Energiepartikel, Rückstoß der Leiste, Flüssigkeit, Töne.
- **V2 (24.12.2026, seit 24.12. in `main`, Luca „V2 passt“):** `Update-V1.patch` passte. `RISE_TICKS` hat jetzt jeden
  Tick von 0 bis 109, `frames/` 59 Bilder je Zielrang (Tick 40 bis 98). 33 Basisbilder ohne Licht-Ovale (`teile/`, `pack/`);
  keine Ellipse unter die Wappen zeichnen. 55 Partikel-Bilder mit neuem Inhalt (Platin Lichtflügel, Diamant Kristalle,
  Champion Blitze). Die Töne hängen an festen Ticks (`SmpScreens.SOUND_TICKS`), alle liegen im neuen Takt.
  Kosten: die Aufstiegsbilder belegen im Bild-Atlas des Clients 19 statt 7 Millionen Punkte (rund 50 MB mehr Grafikspeicher),
  dazu 20 Fenster je Sekunde. Ruckelt es, den Takt in `RISE_TICKS` ausdünnen, die Bilder dürfen bleiben.
- Pack lokal bauen ohne volles Werkzeug: nur `tools/build_fx.py` und `tools/build_ui2_menu.py` laufen lassen, danach Dateien
  mit gleichen Bildpunkten zurücksetzen (anderes Pillow packt PNGs anders).
