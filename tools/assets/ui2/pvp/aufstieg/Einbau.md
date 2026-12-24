# Kuby UI · Einbau und Abnahme

Für den separaten Testzweig mit Kuby PvP V2, früherem Rangschimmer und Java 1.21.11. Dieses Archiv enthält die Ergänzungen. Es ist kein installierbares Komplettpack. Der Serverstand wurde nicht bearbeitet.

## Update für bereits eingebauten Rangaufstieg

Wenn der Rangaufstieg aus der ersten Ausgabe schon läuft, ersetze nur die 105 PNGs aus **Aufstieg/frames/** unter `tools/assets/ui2/pvp/aufstieg/frames/` und baue das Pack neu. Die Dateinamen, Kennungen, Java-Patches und Zeitpunkte sind unverändert. Die Patches in diesem Fall kein zweites Mal anwenden.

Die Welle am rechten Anschlag startet bei Tick 40. Bei Tick 43 federt die Leiste zurück, bei Tick 46 schlägt die Welle links an. Prüfe bei Tick 49, 52 und 55 beide Lichtströme neben den Rangnamen. Die Funken laufen vor dem weichen Hintergrundlicht. Beim Export dürfen dort keine rechteckigen Flächen für Text aus der fertigen Ebene gelöscht werden.

## Ersteinbau mit einer der beiden Patchdateien

- **Gesamt.patch** passt zum lokal geprüften Stand mit PvpPanel und Rangschimmer. Er enthält die Lichtpartikel und den Rangaufstieg.
- **Aufstieg/Nach-Lichtpartikeln.patch** ist für einen Zweig vorgesehen, der den letzten Patch Kuby-Lichtpartikel.patch bereits unverändert enthält.

Im Stammordner von Kuby die passende Datei zuerst mit `git apply --check` prüfen. Bei Abweichungen die Änderungen anhand der aktuellen Quellen zusammenführen. Im Testzweig mit `git apply` anwenden. Das optionale Java-Testmaterial unter Aufstieg/Tests kommt nicht in die Produktionsquellen.

## Ressourcen

1. Den Inhalt von **Partikel/pack/** nach `tools/assets/ui2/pvp/partikel/pack/` übernehmen. Erwartet sind die 206 nummerierten Texturen unter `assets/kuby/textures/block/fx/motes/` mit je einer .png.mcmeta.
2. Die zwölf Wappenhälften aus **Partikel/basis/** nach `tools/assets/ui2/pvp/teile/` übernehmen. Sie behalten das Licht des ursprünglichen Wappens. Die fest gezeichneten Sterne entfallen, damit die bewegten Partikel sie ersetzen können.
3. **Aufstieg/frames/** nach `tools/assets/ui2/pvp/aufstieg/frames/` kopieren. Das sind 21 transparente Ebenen pro Zielrang. Die Namen bestehen aus Rangindex und Tick. Die erste Zeile enthält die FX-Kennung mit Alpha 1. Beim Optimieren der Grafiken diese Werte exakt erhalten.
4. Menü- und FX-Pack neu bauen. Das Bauwerkzeug kopiert die 105 Aufstiegsbilder nach `assets/kuby/textures/block/fx/rise/`. Die neuen Bilder sind 256 × 256 groß und starten bei (52, 30) im 360 × 288 großen Dialog. Die Vertexshader-Erweiterung unterscheidet die Aufstiegsbilder über Blau 240 bis 244, Grün ist der Tick. Die weiterhin vorhandenen Lichtpartikel verwenden Blau 249.
5. KubyCore und KubySMP gemeinsam bauen. Zuerst auf einem Testsystem mit dieser Packrevision testen. Ein gemeldeter Packstatus bestätigt allein nicht die Revision. Den vorhandenen Pack-Abgleich beibehalten, besonders bei Proxys oder mehreren Packs.

## Verhalten

Die Ranggrenzen kommen im Spiel aus League und den angezeigten Stufen. Die Vorschau nutzt 0, 100, 300, 700, 1.300 und 1.800. Das neue Feld `last-rank-view` in stats.yml speichert den letzten angezeigten Trophäenstand. Beim ersten Laden bestehender Konten wird der aktuelle Stand als Ausgangspunkt übernommen. Neue Konten beginnen wie im Projekt mit 100. So bekommt niemand beim Update einen rückwirkenden Aufstieg.

Nur der Reiter „Mein Rang“ startet die Sequenz, wenn der aktuelle Rang höher ist als der zuletzt angezeigte. Beim Überspringen mehrerer Ligen führt ein Durchlauf direkt zum höchsten erreichten Rang. Ein Abstieg wird beim nächsten Besuch als neuer Ausgangspunkt übernommen. Der Abschluss bestätigt die Anzeige nur bei unverändertem Spielstand. Abbruch vor dem Ende lässt den Aufstieg für den nächsten Besuch offen. Die Belohnungen und die tatsächlichen Trophäen werden von der Animation nicht verändert.

| Zeit | Phase |
| --- | --- |
| 0–2,00 s | Das alte Wappen bleibt sichtbar. Leiste und Trophäenzähler füllen sich. |
| 2,00–3,25 s | Die volle Leiste federt zurück. Eine goldene Welle wirft Funken von beiden Enden auf. Zwei Lichtströme steigen zum Wappen auf. |
| 3,25–4,80 s | Das neue Wappen erscheint mit Lichtwelle und Rangaufstieg-Schriftzug. |
| 4,80–5,50 s | Restfortschritt und Ziel werden sichtbar. Champion zeigt den Höchstrang. |

Der Browser rendert die Animation kontinuierlich und vergrößert das neue Wappen kurz. Der Java-Testpatch nutzt 32 zeitversetzte Zwischenansichten in 110 Ticks und behält die normale Größe des Wappens. Er verwendet den vorhandenen Fenstermechanismus mit planmäßigen Dialogwechseln. Die serverseitige Bildfolge ist damit gröber. Die ersten Schritte laden die reguläre Leiste, die transparenten Aufstiegseffekte kommen ab Tick 40 hinzu. Die Zwischenschritte haben keine aktiven Spielaktionen. Das normale Menü ist am Ende wieder bedienbar. Das ist eine zu testende Last pro Aufstieg, während sich die dauerhaften Partikel im Client wiederholen.

Die Aufstiegssequenz beachtet die bestehende Einstellung für Menüanimationen. Bei ausgeschalteter Animation oder inkompatibler Version führt sie direkt in die normale Ansicht. Die optionalen JVM-Schalter `-Dkuby.ui.noParticles=true` für die wiederkehrenden Partikel und `-Dkuby.ui.rankSweep=true` für den früheren Wappenglanz gelten separat.

## Stand der Prüfung

- Für das Update wurden beide Ströme bei allen fünf Übergängen zwischen 2,52 und 2,83 Sekunden geprüft. In 190 Stichproben blieben die Bahnen neben den Beschriftungen durchgängig sichtbar. Die Alphawerte der 105 exportierten Texturen stimmen beim Vergleich mit derselben Browser-Zeichenmethode mit der Effektebene überein. Ausgenommen sind die fünf Kennpixel für den Shader.

- Der Gesamtpatch ließ sich im Prüfmodus auf den lokalen Quellstand anwenden. Die geänderten Java-Klassen wurden mit Java-21-Ziel und den verwendeten Projektabhängigkeiten kompiliert. 960 Zwischenansichten deckten alle 15 aufsteigenden Rangpaare ab, jeweils an der Schwelle und 34 Trophäen darüber. Die Layoutprüfung meldete keine Abweichungen.
- Die Vorschau wurde mit allen fünf Übergängen getestet. Wiedergabe, Pause, Zeitleiste, Schließen, Einmal-Auslösung, reduzierte Bewegung, sieben Effektbeispiele und die 113 Menüansichten wurden im Browser geprüft. Das isolierte Shader-Experiment mit 16 aneinanderliegenden 256er Testtexturen lief unter WebGL 2 mit angepassten Umgebungsfunktionen.
- Offen bleiben der vollständige Build beider Plugins und des Packs im Projekt, echte Minecraft-Fenster, Nachrichtenvolumen und Bildrate. Bei GUI 2, 3, 4 und Auto prüfen, ob der Client Bilder überspringt oder Scrollpositionen zurücksetzt. ESC, Serverwechsel und Abmeldung während der Aufladung testen. Kein Fenster darf ungewollt erneut erscheinen. Im Testkonto auch unveränderten Stand, neue Trophäen während der Wiedergabe, mehrfaches Öffnen, Serverneustart und separat abgeholte Belohnungen testen.
