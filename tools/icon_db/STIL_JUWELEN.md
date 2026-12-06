# Juwelenshop-Stil: warum jeder Pixel dort sitzt

Grundlage: die 10 Grafiken `tools/assets/jewelshop/art_{rank_vip, rank_platin, rank_devil, rank_legend, pack_starter,
pack_profi, pack_ultimate, crown, ticket, crate}.png` (23 bis 48 px). Die Zahlen hat `tools/icon_db/analyze_icons.py`
gemessen (`juwelen/ANALYSE.md`). Bildtafeln je Icon: `juwelen/maps_<name>.png`, alle zusammen: `juwelen/uebersicht.png`.
Hier steht, was die Zahlen bedeuten und warum der Zeichner es so gemacht hat.

## 1. Größe und Dichte: viel Information auf wenig Fläche

- Die Grafiken sind 23 bis 48 px groß und füllen ihre Bounding-Box zu 45 bis 88 %. Sie sind also nicht klein und leer
  wie Minecraft-Items (16 px), sondern **dicht**: auf jeden Pixel kommt im Mittel ein harter Farbwechsel zu jedem
  zweiten Nachbarn (Detaildichte 0,33 bis 0,66).
- Gleichfarbige Flecken sind im Mittel nur **1,2 bis 2,8 px** groß. Große glatte Flächen gibt es nicht. Selbst das
  flache Ticket ist aufgeteilt in Perforation, Stern, Lichtkante und Schatten.
- **Warum:** In Menüs werden die Grafiken in 1- bis 2-facher GUI-Größe gezeigt. Viel kleine Struktur wirkt dort
  „wertvoll“ und glitzernd, genau das soll ein Shop für Echtgeld-Juwelen ausstrahlen.

## 2. Rauschen: jeder Pixel hat seine eigene Farbe

- 1.007 von 1.123 Pixeln der Starter-Truhe haben eine eigene Farbe. Fasst man ähnliche Farben zusammen, bleiben **15 bis
  49 gemeinte Farben**. Die einzelnen Pixel weichen im Mittel um **6,7 bis 9,2** (RGB-Abstand) davon ab.
- Das Rauschen ist kein Muster (Dithering 0 bis 1,2 %) und bleibt innerhalb der Stufe. Gold bleibt Gold, es flimmert
  nur leicht.
- **Warum:** Flächen wirken dadurch gemalt und metallisch statt am Computer gefüllt. Bei Gold und Edelsteinen sieht es
  aus wie eine unruhige, glänzende Oberfläche.
- **Für neue Icons:** zuerst sauber mit wenigen Rampenstufen zeichnen. Ganz am Ende kommt ein leichtes
  Helligkeitsrauschen dazu (`juwelen_kit.render(noise=…)`, Ziel: Messwert 5 bis 10). Kontur, Glanzpixel und
  Funkel-Kerne bleiben ruhig.

## 3. Kontur: selektiv, getönt, meist 1 px

- 59 bis 99 % der Randpixel sind dunkel (Mittel 82 %). Wo die Kontur fehlt, gibt es immer einen Grund:
  - **Eigenleuchtendes** hat keine Kontur. Die Flammen der Legend-Krone (40 % offene Kante) und die Funkeln haben nur
    ihre eigene dunkelste Farbe als Rand. Licht hat keinen Umriss.
  - **Überlaufendes** (Edelsteine, die aus der Ultimate-Truhe fallen: 49 % offen) ist lose und wirkt so weniger
    „gestanzt“.
- Die Kontur ist 1 px (64 bis 81 %). Sie ist 2 px dick, wo dahinter ein Schatten anschließt (Teufel: 3 bis 4 px, weil
  der ganze Körper dunkel ist). Die Kontur verschmilzt dort mit dem Schatten, statt eine Linie neben den Schatten zu
  setzen.
- **Getönt nach Material**, nie reines Schwarz: neben Gold warmes Braunschwarz `#0A0601`, neben Stahl, Stein und
  Saphir kühles Blauschwarz `#0C0E1C`, neben Rot `#1F0303`, neben Grün `#042203`.
  **Warum:** So gehört die Kontur zum Material. Auf dem dunklen Kasten des Menüs wirkt sie wie ein Schatten des Objekts
  und nicht wie ein Strich.
- **Innenlinien** (7 bis 46 % der Fläche) sind dunkler als die Fläche, aber heller als die Kontur (Helligkeit 21 bis
  35 statt 5 bis 15). Sie trennen Teile (Deckel/Korpus, Krone/Samt, Band/Holz). **Warum:** So bleibt erkennbar, was
  außen und was innen ist.

## 4. Licht: oben links, und die Fase macht die Form

- Die Lichtseite ist bei allen 10 Icons links: links ist um +4 bis +37 heller als rechts. Oben ist meist heller als
  unten, außer wenn unten ein heller Sockel steht.
- Den stärksten Effekt hat die **Fase**: die Pixelreihe direkt innen an der Kontur. Oben und links ist sie um bis zu
  +78 Helligkeit heller als unten und rechts (Ticket: oben 193, unten 142; Krone: oben 167, unten 91).
  **Warum:** Jede Form bekommt so eine Kante wie gegossenes Metall. Das ist der Hauptgrund, warum die Icons
  plastisch und „teuer“ wirken.
- **Glanz** (sehr hell, wenig gesättigt) macht 0,3 bis 14 % der Fläche aus. Er sitzt als Kette von 1 bis 2 px entlang
  der Lichtkante (Kronenreif, Ticketrand) oder als einzelner Punkt oben links auf runden Flächen und Steinen. Rechts
  davon oder darunter liegt fast immer ein dunkler Pixel. **Warum:** Glanz wirkt nur neben Dunkel. Ein heller Pixel
  ohne dunklen Nachbarn wäre nur eine hellere Fläche.
- **Symmetrie:** Die Form ist zu 75 bis 99 % spiegelgleich, die Farbe nur zu 12 bis 62 %. Licht, Glanz und Funkeln
  brechen die Symmetrie absichtlich (STYLE.md Regel 4).

## 5. Rampen je Material

| Material | Stufen | Verlauf dunkel -> hell | Besonderheit |
|---|---|---|---|
| Gold | 13 bis 20 | `#9C4200` `#CC6801` `#E98001` `#F8AD02` `#F8E308` `#F9F43D` `#FAF689` `#F9F7CC` | Farbton +25 bis +40° (Rotbraun -> Zitrone), Sättigung fällt erst oben auf 0,2 bis 0,45 (Creme-Licht) |
| Rot/Samt | 5 bis 9 | `#680312` `#830414` `#B00617` `#D10B19` `#E31117` `#F93E1E` | Farbton nur +9° Richtung Orange, Sättigung bleibt 1,0. Rot wird heller, nie rosa |
| Saphir | 8 bis 19 | `#012A59` `#001EC2` `#003AEC` `#0258F7` `#037AF4` `#039DF5` `#33F2FA` `#B0F0F8` | Licht kippt nach Cyan (-17 bis -28°), Kern mit einem weißen Pixel |
| Eis/Diamant | 5 bis 10 | `#006A87` `#0296B0` `#03B0C2` `#02C9D8` `#07E4EB` `#6AF2F5` `#C0EFF8` | obere Hälfte sehr hell, Sättigung fällt auf 0,2 |
| Smaragd | 7 | `#053704` `#035708` `#01760C` `#019714` `#02B81B` `#06DF36` | Farbton +15° Richtung Gelbgrün |
| Stahl | 7 | `#25293E` `#373B52` `#585B74` `#80849B` `#AEB3C2` `#D5D9E2` `#F5F8F9` | kühles Blaugrau, Licht fast weiß mit Cyan-Hauch |
| Holz | 4 bis 7 | `#481B05` `#5C2813` `#672A00` `#823700` `#964500` | kleine Spanne, Maserung als Innenlinien |
| Feuer | 13 | `#AB2901` `#D84C00` `#DC6E00` `#F68402` `#F7C104` `#FADD20` `#F8EA62` | eigenleuchtend: Kern gelb, Spitzen rot, keine Kontur |

Allgemein:
- **Gold** braucht viele Stufen, weil Metall Licht spiegelt. Neben dem tiefsten Orange liegt direkt ein heller Glanz.
- **Rot** braucht wenige Stufen, weil Samt matt ist.
- **Steine** springen hart von Navy zu Eisweiß, weil Licht durch sie hindurchgeht.

## 6. Funkeln: Leben um die Form

- 2 bis 4 Funkeln je Icon (Krone 4, Ticket 4, Kiste 2). Alle sind **4-Spitzen-Sterne** (Kreuzanteil 0,7 bis 1,0) in
  drei Größen: 7, 5 und 3 px. In einem Icon sind die Größen nie gleich.
- Aufbau von innen nach außen:
  - Kern reines Hellweiß (`#FCFCFC`), immer mittig;
  - innen die helle Akzentfarbe;
  - die Spitzen in einer **dunklen** Stufe der Akzentfarbe (Ticket `#086794`, Krone `#4D4012`).
  So läuft das Funkeln ohne Kontur in den Hintergrund aus.
- Die Akzentfarbe ist die **Gegenfarbe** des Motivs: das gelbe Ticket hat cyanblaue Funkeln, die rote Kiste
  gelb-orange, die goldene Krone gelb-weiße.
- Platzierung: in die Ecken der Bounding-Box, wo die Form Luft lässt, nie gespiegelt. Ein Stern berührt oft die
  Silhouette und „sitzt“ so auf der Kante.
- Statt Sternen hat die Ultimate-Truhe Glitzerstaub: 6 einzelne lose Pixel. **Warum:** Sie ist so voll, dass ein
  großer Stern die Form verdecken würde.

## 7. Materialtexturen im Detail

- **Holz (Truhen):** Bretter als Innenlinien im Abstand 3 bis 4 px, eine Linie absichtlich gebrochen. Die Lichtkante
  sitzt nur oben am Deckel. Eisenbänder sind 2 bis 3 px breit mit 1 px Glanz oben links und Nieten als heller Punkt
  mit dunklem Pixel rechts darunter.
- **Edelsteine:** Rautenschliff. Die Tafel ist mittel hell, die Facette oben links am hellsten, die unten rechts am
  dunkelsten. Ein weißer Glanzpixel sitzt oben links, ein Gegenlicht unten rechts (Licht tritt durch den Stein). Um den
  Stein läuft eine Fassung in seiner dunkelsten Stufe.
- **Samt (Krone):** dunkles Weinrot, eine hellere, orange getönte Bahn quer (Falte), keine Glanzpixel. Matt bleibt matt.
- **Stein (Sockel):** zwei Blöcke mit Fuge, die Oberkante hell (creme getönt, warm vom Licht), Kontur kühl.
- **Feuer:** Zungen aus 2 bis 3 px breiten Spitzen. Der Kern wird zur Spitze hin heller. An den Spitzen sitzt ein
  einzelner dunkelroter Pixel, der verlöschende Funke.

## 8. Einzelpixel: jeder hat eine Rolle

- 24 bis 69 % der Pixel bilden einen eigenen Fleck (nach Zusammenfassung). Sie teilen sich etwa gleich auf:
  - Glanz (heller als alle Nachbarn);
  - dunkler Akzent (Fuge, Niete, Kerbe);
  - Übergang zwischen zwei Stufen, damit die Stufenkante nicht als gerade Linie läuft (Kantenbruch).
- Rauschen ohne Rolle gibt es nicht. Wo ein einzelner Pixel steht, ändert er die Form, das Licht oder das Material.

## 9. Was das für neue Icons heißt (Kurzfassung)

1. Groß und dicht zeichnen (32 bis 48 px für Shop-Grafiken), Silhouette erst, klar in 16 px lesbar.
2. Material je Teil wählen, Rampe aus Abschnitt 5, Licht oben links.
3. Fase setzen: Reihe innen an der Kontur oben/links +1 bis 2 Stufen, unten/rechts -1.
4. Kontur 1 px, nach Material getönt. Eigenleuchtendes ohne Kontur. Innenlinien heller als die Kontur.
5. Glanz als Kette entlang der Lichtkante und je Stein ein weißer Punkt, immer mit dunklem Nachbarn.
6. 2 bis 4 Funkeln in der Gegenfarbe, drei Größen, asymmetrisch in die freien Ecken.
7. Zum Schluss leichtes Rauschen (5 bis 10), dann prüfen: `python3 tools/icon_db/icon_check.py neu.png`.
