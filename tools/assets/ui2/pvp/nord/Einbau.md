# Kuby SMP · Die zwei Trophäen-Banner

Diese Ergänzung setzt auf Kuby PvP V2 mit Effekte V2 und den sechs Wappen ohne Lichtovale auf. Sie ändert nur den Hintergrund von **Mein Rang** und **Rangliste**. Die beiliegende HTML-Datei läuft offline mit Beispieldaten. Der Server bleibt für Schwellen, Spielerwerte und die Auszahlung zuständig.

## Vorschau und Ebenen

1. **Vorschau.html** öffnen. „Bannerlupe“ vergrößert das Motiv. Über die Reiter im Spielrahmen wechselt die Ansicht. Die Regler außerhalb des Rahmens gehören nur zur Vorschau. „Bannerbewegung“ kann unabhängig von Partikeln und Wappenglanz abgeschaltet werden.
2. **banners.json** enthält die Positionen. Ursprung ist links oben im 1080 × 864 großen Panel. Für das logische Raster durch drei teilen. Die je sechs Originalteile bleiben als Standbild erhalten. Die bewegte Illustration ersetzt nur den angegebenen Ausschnitt. Ihre Breite und Höhe bleiben unverändert.
3. **Mein Rang** verwendet `src/aurora.js`. Die Schleifen für Fahnen, Nordlicht mit Sternen und Wolken dauern 8, 32 und 128 Sekunden. Die Wappen, Texte und die Fortschrittsanzeige bleiben darüber. Beim Aufstieg läuft dieselbe Zeitbasis unter der Inszenierung weiter. Die bisherigen Partikel der beiden Laternen, der Leiste und des Rangs bleiben erhalten.
4. **Rangliste** verwendet `src/podium.js`. Das identische Podest nutzt die sechs erprobten Stoffmasken aus dem Bug-Menü. Die Koordinaten der Animation sind hier um drei Bildpixel nach unten verschoben. Die korrekte Position ergibt sich aus dem Podest im aktuellen Trophäenlayout. Der Himmel liegt hinter den Pokalen. Bänder, Pflanzen, Laternen, Sterne und Metallreflexe sind bereits enthalten. Die früheren sechs Sternquellen und zwei Laternenquellen nur bei laufender Podestanimation auslassen. Feldinhalte und Rangnummern setzt das Plugin weiterhin darüber.
5. Die Szene nur bei sichtbarem Reiter aktualisieren. Die verstrichene Zeit bestimmt das Bild. Für statische Darstellung oder fehlende Animationsunterstützung die ursprünglichen Kacheln verwenden. Den Dialog für die Animation nicht neu öffnen.

## Übergabe der Bewegungen

- **Vollständige Szene** · `Vista.field.renderer(ms, true, true)` erzeugt das aktuell gewählte Panorama ohne Texte und Wappen. Das Canvas wird beim nächsten Aufruf wiederverwendet. `src/scenes.js` zeigt die Zuordnung zu den Kacheln. `makeCanvas` und `TAU` stehen in der Vorschau.
- **Stoff separat** · `cloth/manifest.json` beschreibt acht transparente Bildfolgen mit je 480 Bildern bei 60 Bildern pro Sekunde. Alle beginnen bei Index 0. Für die Texturposition den dortigen Versatz zur linken oberen Ecke der jeweiligen Illustration addieren. Die Angabe `first` vom aktuellen Index abziehen. Im passenden PNG zuerst die Spalten einer Zeile durchlaufen. Alle acht Schleifen dauern 8 Sekunden. Die Grundfläche hierzu über `renderer(ms,true,false)` ohne Stoff rendern. Die Bänder stets genau einmal einsetzen. Ohne freigelegte Fläche bliebe eine zweite starre Stoffkante stehen.
- **Abtastrate** · Die Vorschau folgt der Bildwiederholrate im Browser. Die Bildfolgen sind Quellmaterial. Wie viele Bilder der Minecraft-Client tatsächlich darstellt, muss die Testinstanz zeigen.

## Export und Prüfung

Die mitgelieferten Hilfsskripte benötigen Node.js, Playwright und Chromium oder Edge. Für die normale Vorschau genügt ein Browser. Im entpackten Ordner je acht textfreie Prüfbilder erzeugen und die Bedienung testen.

```sh
node banner-export.cjs halle 60 8
node banner-export.cjs podest 60 8 --ohne-stoff
node test.cjs Vorschau.html
```

Der Export schreibt PNGs und eine timing.json in das Verzeichnis export. Der optionale Schalter `--ohne-glanz` blendet die Pokalreflexe aus. Die normale Ausgabe enthält alle Stoffbahnen. Für einen vollständigen Umlauf wären bei 60 Bildern pro Sekunde 7.680 oder 14.400 Vollbilder nötig. Für die Spielintegration die bewegten Bereiche getrennt halten.

Im Browser wurden 27 Rang- und Listenansichten, alle fünf Aufstiege, die Standbilder, ein schmales Fenster und die Lupe geprüft. Bei der Abnahme im Testclient auch GUI 2, 3, 4 und Auto prüfen. Besonders auf Doppelbilder an den V-förmigen Säumen und auf die Position der Spielernamen achten. Dieses Archiv enthält keinen Server-Build.

