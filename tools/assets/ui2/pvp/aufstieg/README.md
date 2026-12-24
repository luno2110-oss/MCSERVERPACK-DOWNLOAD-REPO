# Kuby · Effektarchiv V2

Öffne die separat bereitgestellte **Kuby-Effektarchiv-V2.html** im Browser. Die Vorschau läuft lokal und enthält Beispieldaten. Der Film **Kuby-Rangaufstieg-60fps.mp4** zeigt Platin → Diamant und Diamant → Champion in 1080 × 864.

## Neu in V2

Alle sechs Ligen sind frei von flachen Lichtovalen. Der Ordner **Nur-Ovale** enthält dieselben 33 Basisbilder mit ihren relativen Zielpfaden. Für eine reine Grafikkorrektur dessen Inhalte im Testzweig übernehmen und das Menüpack neu aufbauen. Bei der vollständigen Installation dieselben Dateien nur einmal kopieren. Details in Einbau.md.

Platin bekommt bewegte türkise Lichtflügel, Diamant fallende Kristalle und Champion violette und goldene Blitze. Die 60-fps-Vorschau und das Java-Testfenster haben getrennte Zeitsteuerungen.

## Rangaufstieg ausprobieren

Wähle eine der fünf Stufen aus. Mit „Im Menü testen“ landest du mit genügend Trophäen bei den Belohnungen. Öffne dort „Mein Rang“. Das alte Wappen bleibt während des Aufladens sichtbar. Erst nach der Überladung wechselt es. Die restlichen Trophäen zählen zum nächsten Ziel. Besuche die Rangliste und geh zurück. Der Aufstieg ist jetzt bereits gezeigt. Mit „Aufstieg abspielen“ lässt er sich von Hand wiederholen.

Über „Effekte“ kannst du die einzelnen Anwendungen in den PvP-Menüs ansehen. Die beiden Schalter trennen die Lichtpartikel vom Wappenglanz. Die Beispiele enthalten keine Kontodaten und verändern keine Spielstände.

## Inhalt

| Effekt | Wo er läuft | Baustein |
| --- | --- | --- |
| Rangaufstieg | Mein Rang | Aufstieg, Takt und 295 Einzelbilder |
| Rangpartikel | Große Wappen aller sechs Ligen | Particles.java · h0 bis h5 |
| Auswahl | Detailwappen und aktive Belohnungskarte | Particles.java · s0 bis s5 und c0 bis c5 |
| Wappenglanz | Optional über Metall und Edelsteinen | RankFX.java |
| Laternen und Feuer | Arena, Tore und Podest | LANTERN_A, LANTERN_B |
| Eisfunken | Blaues Duelltor | ICE_A, ICE_B |
| Energiespitze | Fortschrittsbalken | PROGRESS |
| Pokalfunkeln | Gold, Silber und Bronze | STAR_A, STAR_B, STAR_C |

**Partikel** enthält die bisherigen Quellen, Grundmotive und 206 Sprite-Animationen mit Metadaten. **Aufstieg** ergänzt das zeitgesteuerte Ereignis mit den fünf Zielfarben. Unter **Aufstieg/src** finden sich die wesentlichen Zeichenroutinen der Demo. **Einbau.md** erklärt die drei alternativen Patch-Dateien und die Tests.

Zum Wiederverwenden in anderen Menüs kann die Integration beispielsweise `canvas.sparkAt(Canvas.Spark.LANTERN_A, x, y)` oder `canvas.sparkAt(Canvas.Spark.STAR_A, x, y)` einmal beim Aufbau aufrufen. Der Ursprung liegt in der Mitte der gewünschten Lichtquelle. Das Abspielen der wiederkehrenden Animationen übernimmt der Client.
