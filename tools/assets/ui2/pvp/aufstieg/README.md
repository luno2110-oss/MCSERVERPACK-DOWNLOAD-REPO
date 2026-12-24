# Kuby · Effektarchiv V1

Öffne **Kuby-Effektarchiv.html** im Browser. Die Vorschau läuft lokal und enthält Beispieldaten. Der Film **Kuby-Rangaufstieg.mp4** zeigt Platin → Diamant und Diamant → Champion in 1080 × 864.

## Rangaufstieg ausprobieren

Wähle eine der fünf Stufen aus. Mit „Im Menü testen“ landest du mit genügend Trophäen bei den Belohnungen. Öffne dort „Mein Rang“. Das alte Wappen bleibt während des Aufladens sichtbar. Erst nach der Überladung wechselt es. Die restlichen Trophäen zählen zum nächsten Ziel. Besuche die Rangliste und geh zurück. Der Aufstieg ist jetzt bereits gezeigt. Mit „Aufstieg abspielen“ lässt er sich von Hand wiederholen.

Über „Effekte“ kannst du die einzelnen Anwendungen in den PvP-Menüs ansehen. Die beiden Schalter trennen die Lichtpartikel vom Wappenglanz. Die Beispiele enthalten keine Kontodaten und verändern keine Spielstände.

## Inhalt

| Effekt | Wo er läuft | Baustein |
| --- | --- | --- |
| Rangaufstieg | Mein Rang | Aufstieg, Takt und 105 Einzelbilder |
| Rangpartikel | Große Wappen aller sechs Ligen | Particles.java · h0 bis h5 |
| Auswahl | Detailwappen und aktive Belohnungskarte | Particles.java · s0 bis s5 und c0 bis c5 |
| Wappenglanz | Optional über Metall und Edelsteinen | RankFX.java |
| Laternen und Feuer | Arena, Tore und Podest | LANTERN_A, LANTERN_B |
| Eisfunken | Blaues Duelltor | ICE_A, ICE_B |
| Energiespitze | Fortschrittsbalken | PROGRESS |
| Pokalfunkeln | Gold, Silber und Bronze | STAR_A, STAR_B, STAR_C |

**Partikel** enthält die bisherigen Quellen, Grundmotive und 206 Sprite-Animationen mit Metadaten. **Aufstieg** ergänzt das zeitgesteuerte Ereignis mit den fünf Zielfarben. Die Quellen der Browserdemo liegen unter **Aufstieg/src**. **Einbau.md** erklärt die beiden alternativen Patch-Dateien und die Tests.

Zum Wiederverwenden in anderen Menüs kann die Integration beispielsweise `canvas.sparkAt(Canvas.Spark.LANTERN_A, x, y)` oder `canvas.sparkAt(Canvas.Spark.STAR_A, x, y)` einmal beim Aufbau aufrufen. Der Ursprung liegt in der Mitte der gewünschten Lichtquelle. Das Abspielen der wiederkehrenden Animationen übernimmt der Client.
