# Kuby · Rangaufstieg und Partikel V2

Die Dateien sind für Claude und einen eigenen Testzweig mit Kuby PvP V2, Rangschimmer und Java 1.21.11 bestimmt. Diese Lieferung enthält Quelländerungen und Packmaterial. Ein Serverstart und ein Deployment gehören nicht zur Lieferung.

## Nur die Ovale entfernen

Die Korrektur ist für alle sechs Ligen gleich. Kopiere die 33 PNGs aus `Partikel/basis/` wie unten aufgeteilt. Die Zielpfade stehen auch in `Dateiliste.json`. Danach das Menüpack mit `tools/build_ui2_menu.py` im normalen Projektablauf neu bauen. Dieser Teilschritt funktioniert unabhängig vom Aufstiegspatch. Ein Kopieren in den fertigen Atlas allein würde beim nächsten Bau überschrieben.

| Dateien | Zahl | Ziel im Projekt |
| --- | ---: | --- |
| nachbar0.png bis nachbar5.png | 6 | `tools/assets/ui2/pvp/pack/` |
| rang0_0.png bis rang5_1.png | 12 | `tools/assets/ui2/pvp/teile/` |
| row_klasse0_0.png bis row_klasse5_1.png | 12 | `tools/assets/ui2/pvp/teile/` |
| box_0_0.png bis box_2_0.png | 3 | `tools/assets/ui2/pvp/teile/` |

Die Seitensymbole werden auch in der Belohnungsansicht genutzt. Darunter liegen die drei Teile des Detailkastens. Der Menübau erzeugt aus den übrigen Teilen die großen Wappen und sechs Kartenstreifen. Die Kontakt- und Metallschatten folgen der Silhouette. Keine zusätzliche Ellipse unter die Grafiken zeichnen. Bei ausgeschalteten Partikeln bleiben die Wappen ohne Funken sichtbar.

## Gesamtes Update mit Animationen

1. Im Stammverzeichnis des Testzweigs genau eine passende Patchdatei mit `git apply --check <Datei>` prüfen. Bei positivem Ergebnis `git apply <Datei>` nutzen. Bei Abweichungen die Änderungen anhand des aktuellen Branches zusammenführen. Bereits eingebaute Teile berücksichtigen.
2. Die 33 Basisbilder wie oben zuordnen. Den Inhalt von `Partikel/pack/` inklusive assets-Unterverzeichnis nach `tools/assets/ui2/pvp/partikel/pack/` übernehmen. Erwartet werden 206 Texturen mit jeweils einer .png.mcmeta. Die Schleifen laufen in der Packvariante mit einem Tick pro Bild ohne Interpolation. Die Kennpixel mit Alpha 1 müssen erhalten bleiben.
3. Die 295 PNGs aus `Aufstieg/frames/` nach `tools/assets/ui2/pvp/aufstieg/frames/` übernehmen. Pro Zielrang liegen 59 transparente Ebenen für Tick 40 bis 98 vor. Größe 256 × 256 bei Position (52, 30) im 360 × 288 großen Dialog. Blau 240 bis 244 kennzeichnet den Zielrang, Grün den Tick. Die wiederkehrenden Lichtpartikel verwenden Blau 249. Keine automatische Bildoptimierung der Kennpixel.
4. Menü und FX mit den Projektwerkzeugen `tools/build_ui2_menu.py` und `tools/build_fx.py` neu erzeugen. KubyCore und KubySMP zusammen bauen. Nur auf der Testinstanz mit exakt dieser Packrevision testen. Den vorhandenen Abgleich für Pack und Client beibehalten.
5. Die Tests unter `Aufstieg/Tests/` gehören ins Testumfeld. Die Java-Generatoren und die Browserquellen sind als Referenz beigefügt. Die fertigen PNGs liegen bei. Zum Einbau müssen sie nicht neu erzeugt werden.

| Ausgangspunkt | Patch |
| --- | --- |
| V1 mit Rangaufstieg bereits installiert | `Update-V1.patch` |
| Lichtpartikel vorhanden, Aufstieg fehlt | `Aufstieg/Nach-Lichtpartikeln.patch` |
| PvP V2 mit ursprünglichem Rangschimmer | `Gesamt.patch` |

## Ablauf und Grenzen

Nur „Mein Rang“ spielt bei genügend Trophäen die Sequenz ab. Der Spielstand kommt aus League und den angezeigten Stufen. Das Feld last-rank-view in stats.yml nimmt beim ersten Laden alter Konten den aktuellen Stand. Bei mehreren übersprungenen Ligen wird der höchste erreichte Rang gezeigt. Abbruch vor dem Ende lässt die Anzeige offen. Bei Abschluss muss der Stand noch stimmen. Die Animation vergibt keine Trophäen und zahlt keine Belohnungen aus.

| Tick | Anzeige |
| --- | --- |
| 0–39 | Altes Wappen, Leiste und Trophäenzähler füllen sich. |
| 40–64 | Die Leiste federt zurück. Licht und Funken steigen an beiden Seiten auf. |
| 65–95 | Das neue Wappen erscheint mit Lichtwelle und Schriftzug. |
| 96–109 | Restfortschritt oder Höchstrang, danach normale Bedienung. |

Der Java-Versuch plant 110 Dialogzustände über 5,5 Sekunden. Das bedeutet bei 20 TPS höchstens 20 geplante Wechsel pro Sekunde. Die Browservorschau animiert zeitbasiert und lässt das Wappen kurz größer werden. Java hält die Wappengröße konstant. Die MP4 zeigt die Browserversion mit 60 fps. Die tatsächliche Bildrate im Spiel und die Netzlast sind noch offen. Bei hoher Last den Tickplan ausdünnen und die Position zeitbasiert beibehalten. Das Abschalten der Menüanimationen muss zur normalen Ansicht führen. JVM-Schalter für isolierte Tests sind `-Dkuby.ui.noParticles=true` und `-Dkuby.ui.rankSweep=true`.

## Prüfung vor der Freigabe

- Geprüft wurden der Gesamtpatch gegen die lokale Projektbasis sowie das V1-Update gegen eine Kopie des alten Standes. Alle 33 Abmessungen stimmen mit den gleichnamigen Projektdateien überein. 3.300 Java-Zwischenansichten aus 15 Rangpaaren mit zwei Kontoständen und 110 Schritten bestanden die Layoutprüfung. Der isolierte WebGL-Test meldete bei 1.048.576 Stichproben keine Abweichungen.
- Die Browservorschau wurde mit 113 Ansichten, fünf Übergängen, neun Effektbeispielen, Pause, Zeitleiste, Schließen und reduzierter Bewegung geprüft. Unter Vergleich liegen direkt gerenderte Beispiele. T20R zeigt Gold zwischen Silber und Platin. T20B1 zeigt die Silberbelohnung unten links.
- Offen bleiben Projekt-Gesamtbuild und echter Minecraft-Test. Alle sechs Ligen mit und ohne Partikel bei GUI 2, 3, 4 und Auto prüfen. Beim Wechsel der Reiter dürfen weder Ovale noch ein zweiter Aufstieg erscheinen. Die Aufladung darf keine Texte oder Funken abschneiden. Bei ESC, Weltwechsel und Abmeldung darf sich kein Fenster erneut öffnen. Dialogwechsel, Datenmenge, Scrollposition, Klicks, Serverneustart und Trophäenänderung während des Ablaufs prüfen.
