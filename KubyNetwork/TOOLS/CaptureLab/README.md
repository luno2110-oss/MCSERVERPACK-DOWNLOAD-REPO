# Capture Lab · Video zu Blockbench

Lokales Werkzeug für die Geometrie eines statischen, quaderförmigen Modells. Die Aufnahme bleibt außerhalb des Repositorys. Python ab 3.10, NumPy, FFmpeg mit libx264 und ffprobe im PATH. Nur eigene oder freigegebene Medien verwenden.

## Reproduzierbarer Test

```sh
python capture.py demo testlauf
```

Der Zielordner muss neu sein. Die Demo erzeugt ein H.264-Video mit 16 Ansichten, flachem Grün und bekannten Projektionspunkten. 12 Ansichten bestimmen die Hülle. Vier weitere liefern Kontrollsilhouetten. Die Kalibrierpunkte sind synthetisch und präziser als handgesetzte Punkte. Der gleiche Strahltest erzeugt Referenz und Kontrollrender. Die Volumenprüfung vergleicht separat mit den ursprünglichen Quadern. Erst nach dem ersten Versuch wurde die Kantenprüfung optimiert. Die vier Ansichten sind daher kein unabhängiger Nachweis für neue Videos.

![Referenz, Rekonstruktion und Abweichung](example/comparison.png)

Links steht die Referenz, mittig die Projektion des rekonstruierten Modells und rechts der Vergleich. Rot fehlt im Modell, Blau ist überschüssig. IoU ist Schnittmenge geteilt durch Vereinigungsmenge. In diesem Testlauf wurden 804 von 804 Voxel erfasst und 26 hinzugefügt. 15 editierbare Quader bilden die Hülle. Der Export enthält eine neutrale Platzhaltertextur.

- [Blockbench-Testmodell](example/hull.bbmodel)
- [Messwerte](example/benchmark.json)

## Eigene Aufnahme

```sh
python capture.py index walk.mkv aufnahme --start 5 --seconds 60 --count 32
python capture.py extract walk.mkv aufnahme/views.json
python capture.py solve aufnahme/views.json rekonstruktion
```

1. Nach dem Indexieren die Kontaktübersicht contact.png von links oben zeilenweise lesen. Die Vorauswahl bevorzugt Kontrastkanten in Zeitfenstern. Sie erkennt keine Blickrichtung und garantiert keine Schärfe. Bildzeiten sind Näherungen. Zwischen den Befehlen die Datei views.json bearbeiten.
2. In views.json mindestens drei deutlich verschiedene vollständige Ansichten als role **fit** und mindestens eine weitere als **check** markieren. Rest auf **skip** lassen. Bei instabiler Pose oder verdeckten Teilen andere Frames wählen. Mit extract die gewählten Einzelbilder in Originalauflösung holen. Nur bei einfarbigem Hintergrund z. B. `--key 00ff00 --tolerance 70` ergänzen. Andernfalls für jedes Bild eine deckende Schwarzweiß-PNG im selben Format mit dem angegebenen mask-Dateinamen erstellen. Weiß ist Objekt, Schwarz Hintergrund. Am Rand Platz lassen.
3. Das Raster grid in XYZ festlegen (1 bis 128 pro Achse, Y oben, Ursprung an der unteren Ecke des Arbeitsvolumens). Eine bekannte Strecke bestimmt die Skalierung. Für jedes gewählte Bild unter points mindestens sechs, besser zehn oder mehr gut verteilte, nicht koplanare Punkte [X,Y,Z,u,v] in denselben Weltkoordinaten und Bildpixeln eintragen. Beispiel für einen Punkt ist [4,12,5,131,72]. Pixelursprung links oben. Marker dürfen auch in der Umgebung liegen. Die Kameralösung geht von einer perspektivischen Kamera ohne Linsenverzeichnung aus. Unbekannte 3D-Punkte erfordern zuerst eine separate Kamerarekonstruktion oder einen bekannten Bezugsrahmen.
4. Mit solve die Hülle und report.json erzeugen. Das Werkzeug stoppt bei degenerierter Kalibrierung, mehr als 2 Pixel RMS, leeren Masken oder unwirksamen Kontrollwinkeln. Vergleichsbilder einzeln prüfen. Für Änderungen einen neuen Zielordner wählen. Hohe Auflösungen und viele Quader verlängern die Berechnung.
5. Die Originalszene in Blockbench kontrollieren. Verdeckte Einschnitte und Hohlräume bleiben oft gefüllt. Gedrehte Teile sind gerastert. Bones, UVs, Animationen und Originaltexturen werden nicht erzeugt. Keine automatische Veröffentlichung. Vor einer Übergabe Messwerte und bekannte Abweichungen dokumentieren.

Die Eingabe ist eine lokale Datei. Die GitHub-Routine für Code-Reviews verarbeitet keine Videodateien.

