# Kuby SMP · Bewegte Menüsymbole

Entwurf für ffe22c9e. Die einzelne Vorschau.html funktioniert offline. Sie zeigt die Motive gruppiert mit optionalem Kartenlicht. Klick auf eine Karte startet die gemeinsame Uhr bei deren Einsatz. Der Regler deckt die zehn Sekunden der Motivschleife ab. Das Kartenlicht läuft mit seiner eigenen Periode weiter. Standbild zeigt die Originale ohne Licht. Die Vorschau zeigt keine vollständige Menüseite.

## Daten und Wiedergabe

- Icons.json ist nach dem Dateistamm der Vorlage indiziert. x und y zählen ab links oben im jeweiligen Original. w und h sind Breite und Höhe. Alle Maße in Texturpixeln bei dreifacher Dichte. Position und Größe des gesamten Icons beibehalten.
- Pro Eintrag die lokale Zeit mit floorMod(Welttick + offset, 200) bestimmen. Ein Tick dauert 50 ms. playlist enthält Paare [Bildnummer, Dauer in Ticks]. Dauern von der lokalen Zeit abziehen, bis sie kleiner als die nächste Dauer ist. Dann dieses Bild benutzen. Dateinamen zweistellig ab icons/<name>/00.png. Gemeinsame Uhr beim Reiterwechsel beibehalten.
- Zuerst pro Texel die Quelle wählen. Innerhalb des halboffenen Rechtecks [x,x+w) × [y,y+h) ausschließlich das jeweilige Einzelbild bei (u−x,v−y) lesen. Außerhalb das Original lesen. Auch transparente Pixel ersetzen vollständig. Erst danach Alpha unter 0,1 verwerfen und auf die Karte zeichnen. Nächsten Texel ohne Glättung verwenden. Keine Rundung der Ausschnitte auf ganze GUI-Einheiten.
- Bei ausgeschalteter Bewegung Original oder Bild 00 verwenden. Alle hier fehlenden Motive behalten das bisherige Verhalten.
- Nur die 12 Dateien aus masken/ in licht/masken/ übernehmen. Unveränderten Lichtpass anschließend anwenden. Alle anderen Masken und das restliche Menü einschließlich licht.js bleiben unverändert.

## Umfang

26 Icons, 525 unterschiedliche Einzelbilder einschließlich der jeweiligen 00, 3425084 Texturpixel vor Atlasabständen. Alle Listen beginnen und enden bei 00 und wiederholen sich 120-mal pro Minecraft-Tag. Die Drehung des Glücksrads endet nach einer vollen Umdrehung. Der Zeiger bleibt stehen.

Geänderte Masken für turnier, duo_rtp, stats, battlepass, wirtschaft, markt, xp_shop, tagespot, titel, erfolge, kosmetik, cookie_clicker.
