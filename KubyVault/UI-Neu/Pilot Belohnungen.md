# Pilot: Belohnungen (UI 2.0)
Zurück: [[UI-Neu Start]] · Ablauf: [[Archiv-Import-Plan]] · Inhalt: [[Archiv-Inhalt]]

Erstes Menü aus dem ChatGPT-Archiv: `Kuby-UI-2.0-Belohnungen.zip` (21.12.2026), Seite „Belohnungen“ im `/bug`-Fenster.
Vorgabe von Luca: Grafiken, Schriften, Positionen und Maße **unverändert** übernehmen, keine eigenen Designänderungen,
keine kleinere Auflösung, Spiellogik und Werte bleiben, nur auf einer getrennten Testinstanz, nichts am Live-Server.

## Wo es liegt
- Seit 21.12.2026 in **`main`** (vorher Testzweig `ui2-belohnungen`, damit „latest“ und der Live-Server unberührt blieben).
- Code: `beta/RewardPanel.java`, `ui/Aurora.java` (beide unverändert aus dem Archiv), `ui/KubyType.java`
  (Buchstaben-Tabelle aus „Kuby UI 1.5“; im Archiv nur als fertige Klasse im Test-Jar, nachgebaut und gegen das
  Original geprüft: alle 80 Zeichen, Breiten und Codes gleich), `ui/Canvas.java` (+ `auroraSurface`, `auroraLabel`,
  `auroraSymbol`, `auroraHit`), `beta/BugScreen.rewards` gibt an `RewardPanel.render` weiter.
- Pack: `tools/assets/ui2/belohnungen/` (14 Texturen und `fonts.json` mit 63 Schrift-Providern, Byte für Byte aus
  dem Archiv-Pack), eingebaut von `tools/build_aurora.py` (läuft am Ende von `build_headline.main()` mit).
- Testlauf: Workflow `UI2-Skalen` (eigener Paper-Server nur mit KubyCore, echter Client 1.21.11, Bilder mit GUI 2,
  3, 4, Auto; dazu `kp selftest` mit dem Zweig-Code). Für Zweige `ui2-*` legt „Build plugins“ das Pack in
  „ui-packs“ ab und hängt `KubyPlugins.zip` als Artefakt an.

## Technische Einschränkungen (vor jedem optischen Kompromiss)
1. **Andere Fensterbreite:** Belohnungen ist 360 GUI-Pixel breit, die anderen drei Reiter bei uns 390. Beim
   Reiterwechsel springt die Fensterbreite. Das Archiv setzt den 1.5-Rahmen (`FrameSpec`, 414 breit) voraus, den es
   in unserem Projekt nicht gibt; die anderen Reiter bleiben deshalb in unserem jetzigen Design.
2. **Auflösung 3-fach:** Die Bild-Fläche hat 3 Texturpixel je GUI-Pixel (1080 × 864). Nur bei GUI-Größe 3 (und 6)
   landet jeder Texturpixel genau auf ganzen Bildschirmpixeln. Bei GUI 2 und 4 rechnet Minecraft ohne Glättung um:
   Linien werden ungleich dick, feine Details können flimmern oder verschwinden.
3. **Fensterhöhe:** Die Fläche ist 288 GUI-Pixel hoch, dazu kommen Titelzeile und Rand des Minecraft-Dialogs. Bei
   1920 × 1080 und GUI 4 (das ist dort auch „Auto“) hat das Fenster nur 270 GUI-Pixel Höhe: der Dialog passt nicht
   ganz und Minecraft zeigt eine Bildlaufleiste. Ganz sichtbar erst ab etwa 1300 Bildschirmzeilen bei GUI 4.
4. **Zeichenvorrat:** Die Archiv-Schrift kennt nur ihre eigenen Zeichen (A–Z, a–z, Ziffern, Umlaute, gängige
   Satzzeichen). Andere Zeichen werden zu „?“. Lange Texte (Englisch, lange Aufgaben-Namen) schalten auf schmalere
   Schnitte und werden notfalls mit „…“ gekürzt; sehr große Juwelen-Zahlen als Kurzform mit vollem Wert im Tooltip.
5. **Dialog-Rahmen von Minecraft:** Titel, Hintergrund-Abdunklung und Ränder um den Dialog zeichnet der Client selbst;
   die Vorschau im Archiv zeigt nur die Fläche.
6. **Kein Hover, kein Scrollen:** Reiter, X und Tooltips sind unsichtbare Klickflächen über der Grafik.
   Bis 22.12.2026 trafen davon nur 26 % (X) bis 53 % (Reiter), im Wesentlichen um die Schrift herum; behoben auf Zweig
   `ui2-menu` (Commit d5342fde, durchsichtige Rand-Zeichen, siehe [[Lektionen]]), auf `main` erst mit dessen Merge.
7. **Packgröße:** +1,7 MB (Pack jetzt rund 27 MB).

## Stand
- 21.12.2026: eingebaut auf `ui2-belohnungen`, Bilder je GUI-Größe für Lucas Vergleich mit der Vorschau.
- Ergebnis Testlauf (UI2-Skalen, echter Client 1.21.11, 1920 × 1080): GUI 3 deckt sich zu 99,66 % mit
  `refs/Belohnungen.png` (Toleranz 12, nur leichte Tönung durch den Dialog); einzige echte Abweichung „Meine Bugs (1)“
  gegen „Meine Bugs“ (Testdaten). GUI 2 passt ganz ins Fenster. GUI 4 = Auto bei 1080 Zeilen: unten abgeschnitten,
  Bildlaufleiste. GUI 4 bei 2560 × 1440 passt ganz. Selbsttest mit Zweig-Code: 629 Dialoge, 0 Fehler, LAYOUT 0.
- Nebenbefund (alt, nicht durch UI 2.0): die Bildlaufleiste der Dialoge erschien in 1.21.11 lila-schwarz (fehlende
  Textur). Ursache im Client-Log: „Nine-sliced texture has no horizontal center slice: 3 + 3 >= 6“ für
  `widget/scroller`. Am 21.12. behoben (Ränder je Seite 2/3/2/5 in `tools/build_scroller.py`), auf `main` und im Zweig.
- 21.12.2026 (spät): Archiv „Kuby-UI2-Goldecken“ eingebaut. Nur `k/aurora/landscape.png` neu: die vier goldenen
  Beschläge sind eine geschlossene Treppe, außerhalb der Stufen transparent (je Ecke 240 px, Rest deckend), die
  blauen Schienen reichen bis an die Beschläge. Texte, Icons, Klickflächen und Schriften unverändert. Nachbau:
  `tools/assets/ui2/belohnungen/goldecken/` (`java de/kuby/kubyplugins/ui/AuroraFrame.java original.png
  aurora_corner.png neu.png`, prüft die Quelle per SHA-256), Ergebnis bytegleich mit dem Archiv. UI2-Skalen macht
  dazu Bilder vor dunklem Stein (Steinkasten um die Kamera, Umgebung per `clone` gesichert) und bei GUI 4/Auto
  ganz nach unten gescrollt (`xdotool`). Lokaler Testserver: Ordner `Dokumente\Kuby-Testserver` auf Lucas PC
  (nicht im Repo, `Start.bat`, `pack-url: auto`; nur KubyCore).
- 21.12.2026: Luca hat auf dem lokalen Testserver selbst geprüft („passt, merge es in main“). Zweig
  `ui2-belohnungen` nach `main` gemergt, Changelog `2026-12-21t`. Der Workflow `UI2-Skalen` bleibt für künftige
  Zweige `ui2-*` (Bilder je GUI-Größe, vor Himmel und Stein).
- Danach noch offen (kein Hindernis für den Merge): Klicks im Spiel von Hand, englische Texte, Zustand nach Auszahlung,
  Juwelen 0 / 1.234.567. Erst danach Merge nach `main` und Verfahren auf weitere Menüs übertragen.
