# Pilot: Hauptmenü SMP (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot Belohnungen]] · Ablauf: [[Archiv-Import-Plan]]

Zweites Menü aus dem ChatGPT-Archiv: `Kuby-Menu-Test.zip` (22.12.2026), das Hauptmenü `/menu` im **SMP**.
Vorgabe: eigener Testzweig auf dem echten Stand (mit Goldecken und goldenem Scrollbalken), `main`, „latest“ und der
Live-Server bleiben unverändert. Grafiken in dreifacher Dichte unverändert, Inhalt dynamisch aus `MainScreen.View`.

## Wo es liegt
- Seit 22.12.2026 in `main` (vorher Zweig `ui2-menu`, von Luca auf dem lokalen Testserver geprüft).
- Code: `gui/MenuPanel.java` (Aufbau), `ui/MenuArt.java` (erzeugt: Codepunkte, Größen, Vorschub und sichtbare Zeilen
  je Teil), `ui/Canvas.java` (+ `ui2Frame`, `ui2Art`, `auroraHit` mit Höhe), `gui/MainScreen.open` nimmt es im SMP mit
  Pack (andere Modi und ohne Pack wie bisher).
- Pack: `tools/assets/ui2/menu/assets/` (54 Bilder Byte für Byte aus dem Archiv), eingebaut von
  `tools/build_ui2_menu.py` (läuft nach `build_aurora` in `build_headline.main()`): Flächen ab U+F500 in `k/b0..b53`,
  Symbole und Kachelbilder ab U+EB00 in `k/h0..h8`, Texturen unter `k/ui2menu/`. Die Schrift ist die der
  Belohnungs-Seite (gleiche `type0..7.png`, alle 760 Zeichen-Maße geprüft).
- Vergleich: `tools/assets/ui2/menu/layouts` und `refs` (8 Zustände) aus dem Archiv, `Check.java` für Client-Bilder
  (`java Check.java <Zustand> client.png diff.png [x y Toleranz]`).
- Testen im Spiel: `/menu` im SMP (echte Einträge) oder `/kubytest menu2 <Spieler> [Zustand]` mit den Testdaten
  (JustKuby, 1.987.906.976 Coins, 912 Juwelen); Klicks landen dort als „[UI2-Menü] Klick …“ im Server-Log.
  Zustände: SMP, Alltag, Fortschritt, Alltag-Null, Alltag-Lang, Alltag-OhneHinweis, Alltag-11-Seite1, Alltag-11-Seite2.
- Selbsttest: „Hauptmenü UI2 …“ (8 Zustände sowie 0/1/5/6/12 Einträge mit langen Namen und riesigen Beträgen).
  Server-Test lässt sich per Hand auf einem `ui2-*`-Zweig starten und nimmt dann das Plugin aus dessen Build.

## Regeln aus dem Archiv (umgesetzt)
- Raster 5 Spalten, höchstens 10 Karten je Seite; über 5 Einträge zwei Reihen, die obere bekommt den zusätzlichen.
  Karten-Klickfläche 66 × 63, Abstand 69, erste Spalte `9 + (5 − n) · 69 / 2`, Reihen bei y 108 und 180.
- Reiter: drei gleich breite Flächen (114, mit Blättern 94), Hinweis-Punkt auf inaktiven Reitern, deren Einträge
  einen Hinweis haben; im offenen Reiter sitzt der Hinweis auf der Karte. Reiterwechsel springt auf Seite 1.
- Beträge rechtsbündig bis x = 321 (74 breit): FIGURE, dann COMPACT, SMALL, sonst Kurzform mit Tooltip.
- Tasten (Schnellzugriff y 54, Fußleiste y 249): Bild und Text als Gruppe mittig, Abstand 3, wenn knapp 1, sonst
  schmalere Schrift (Enderchest: Abstand 1; Einstellungen: COMPACT mit Abstand 1).
- Klickflächen: Die **Bilder selbst** (Karten, Tasten, Reiter-Teile, Blättern, X, Symbole) und die Texte tragen den
  Klick der Fläche, in der ihre Mitte liegt; nur Rahmen und Reiter-Marke haben keinen. Die kurze Reiterleiste ist in 6 Teile
  zu 48 und das Blätter-Feld in 2 Teile zu 32 geteilt: jedes Teil gehört genau einer Fläche. Dazu liegen über jeder
  Fläche unsichtbare Klickreihen (3 bzw. 7 Zeilen Leerzeichen, `Canvas.auroraHit`) mit je einem durchsichtigen
  1 × 9-Zeichen links und rechts (`MenuArt.HIT`, U+F5FF); warum, steht in [[Lektionen]] (22.12., Klicks in Dialog-Texten).

## Technische Einschränkungen
1. Wie bei [[Pilot Belohnungen]]: 360 breit (andere Menüs 390), dreifache Dichte nur bei GUI 3/6 pixelgenau, 288 hoch
   (bei GUI 4 und 1080 Zeilen mit Bildlaufleiste), Zeichenvorrat der Archiv-Schrift, Dialog-Rahmen vom Client.
2. **Zeilen-Zuordnung:** Große Flächen dürfen höchstens 53 px über ihrer Zeile liegen. Die goldene Marke unter dem
   aktiven Reiter und die Karten berühren sich nur über durchsichtige Ränder; mit dem ganzen Rechteck als Maß rutschten
   die Karten zu früh und der Rahmen lag darüber. Darum zählt je Teil nur der sichtbare Bereich (`MenuArt.top/bot`).
3. Einträge ohne eigenes Archiv-Bild (neue Addon-Einträge) zeigen das alte Kuby-Icon auf der Karte, bis es ein Bild gibt.
4. Englisch: Titel aus `titel_en_*`, Texte über die Übersetzung; „Glücksrad“ hat noch keine englische Vorlage.

## Stand
- 22.12.2026: eingebaut auf `ui2-menu` (Commit 414c0ae5). Lokal mit eigenem 3-fach-Renderer geprüft: alle 8
  Referenzbilder ohne Abweichung bei Toleranz 2 (bei Toleranz 1 bleiben 19 Pixel im Blätter-Feld: Rundung beim
  Überblenden zweier halbdurchsichtiger Teile), alle 157 Klickflächen gleich.
- 22.12.2026: Luca: „man kann nur die Schrift anklicken“. Behoben (Commit cc5f2347, Bilder tragen den Klick).
  Nachgerechnet mit den Zeichen-Rechtecken: 97,9 % der Klickflächen-Pixel treffen, Karten, Tasten und Fußleiste
  ganz; bei den Reitern fehlen 1 bis 3 px Randstreifen (Schatten der Nachbarknöpfe).
- 22.12.2026 (später, Commit d5342fde): Klickreihen mit durchsichtigen Rand-Zeichen, damit gilt der Fix auch für die
  Belohnungs-Seite (Luca: „Ja, auch beheben“). Mit einem Nachbau der Klick-Suche des Clients gerechnet: Karten vorher
  21-29 %, jetzt 100 %, Reiter und Blättern 98,8-100 %. Selbsttest OK.
- 22.12.2026 (abends): Luca hat `/menu` und `/bug` auf dem lokalen Testserver geprüft („Passt, mergen“). Zweig
  `ui2-menu` nach `main` gemergt, Changelog `2026-12-22a`. Live-Server: noch nicht aufgespielt.

## Bewegtes Licht (seit 30.12.2026 in `main`, Luca: „passt“, Testzweig war `ui2-hauptmenue-bewegt`)
- Archiv „Hauptmenue-Bewegung“ von ChatGPT, unverändert unter `tools/assets/ui2/menu/licht/`. Licht über den Bergen (40 s) und am Rahmen
  (30 s), auf Klingen und Karten (16 s, je Platz versetzt), am aktiven Reiter (8 s), pulsierender Rand am Hinweis (4 s).
- `tools/build_ui2_menulicht.py` legt je Bild ein Sprite `block/fx/mnu/m<Nummer>` an (Bild und Maske), der Text-Shader rechnet das Licht
  aus der Uhr des Clients (Art 12, `menuLight()`; Kennung 180 bis 187 Rahmen je Reihe, 190 bis 199 Platz der Karte). Nur der Hinweis ist
  eine Bildfolge (80 Bilder in einem Sprite). `Canvas.ui2Lit` legt den Effekt in Zeile und Ebene des Standbilds.
- Standbild ohne Bewegungen (andere Version, kein Pack, `-Dkuby.ui.noParticles=true`): Bild für Bild das bisherige Menü.
- Maßgeblich ist `licht.js`: Himmel und Rand fallen dort quadratisch ab (Verlauf nach „rgba(0,0,0,0)“), Einbau.md beschreibt es linear.
- Geprüft auf einer echten Grafikkarte: 8 Zustände zu 12 Zeitpunkten gegen den Entwurf in Edge, höchstens 3 von 255 Stufen Abweichung;
  alle Ebenen deutsch und englisch, 157 Klickflächen unverändert. Im Spiel noch nicht geprüft.
- Himmelsmaske: Die erste Fassung sparte den deutschen Titel und die Textfelder aus, dadurch stand auf Englisch zeitweise ein dunkler Kasten
  neben „MAIN MENU“. Seit der zweiten Fassung (ChatGPT, 30.12.2026) hat sie keine Löcher mehr, denn Text und Symbole liegen im Spiel
  ohnehin über dem Licht. Masken für künftige Menüs deshalb nie um Texte herum aussparen.

### Bewegte Symbole (ebenfalls seit 30.12.2026 in `main`)
- Wunsch von Luca zum bewegten Licht: „Die Icons könnten noch Animiert sein“. Entwurf von ChatGPT, unverändert unter `licht/icons/` und
  `licht/Icons.json`: 21 Karten und fünf kleine Symbole (Spawn, Wildnis, Homes, Enderchest, Einstellungen), 525 Einzelbilder mit 20 Bildern
  je Sekunde, gemeinsame Schleife von 10 s mit Versatz, damit höchstens zwei Karten gleichzeitig laufen. Zwölf Lichtmasken sind neu.
- Die Einzelbilder liegen im Sprite unter Bild und Maske, dazu je Tick die Nummer des Bilds. `rendertype_text.vsh` wählt das Einzelbild aus der
  Uhr des Clients, `menuLight()` ersetzt damit den Ausschnitt und legt danach das Licht darauf. Kleine Symbole: Art 6, kein Licht.
- Neue oder geänderte Symbole: `python tools/build_ui2_menulicht.py`. Passt `MENU_SIZE` im Shader nicht, bricht der Bau ab und nennt die Zeile.
- Geprüft mit dem Spiel-Shader auf einer echten Grafikkarte: jeder der 200 Ticks gegen den Entwurf (deutsch und englisch, höchstens 1 von 255
  Stufen Abweichung), dazu das Licht wie oben (höchstens 3), Standbild pixelgleich, 157 Klickflächen unverändert. Im Spiel noch nicht geprüft.

Verwandt: [[Lektionen]] · [[Vorlieben]]
