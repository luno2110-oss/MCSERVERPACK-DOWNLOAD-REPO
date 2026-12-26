# Lektionen
Zurück: [[🏠 Start]]

Was gelernt wurde – technisch und in der Zusammenarbeit. **Nach jeder Aufgabe ergänzen** (Datum, kurz, mit Grund).
Neue Einträge oben. Veraltetes durchstreichen statt löschen.

- 26.12.2026 – **Eine dauerhaft rote Prüfung ist wie keine Prüfung:** Neue Fehler fallen darin nicht auf. Wer eine Spielregel ändert, passt den
  Test im selben Zug an (Droppen am Spawn seit 21.12. gesperrt, `[Inventar-Test]` erwartete es noch frei).
- 26.12.2026 – **Tests mit mehreren Teilen einzeln bewerten.** Klick, Kreativ-Menü und Droppen waren ein gemeinsames Ergebnis; so war nicht zu sehen,
  welcher Teil abweicht. In der Testwelt von „Client-Bilder“ ist `world` auch die Lobby: Droppen ist dort überall gesperrt, nicht nur im Radius.
- 26.12.2026 – **Absichtlich unsichtbare Item-Bilder** gehören in `INVISIBLE` in `tools/build_bedrock_pack.py`, sonst fehlt das Bedrock-Mapping
  ([[Bedrock]]).
- 26.12.2026 – **Bedrock-Test und Client-Bilder auf einem Testzweig:** erst „Build plugins“ abwarten, dann `gh workflow run bedrock-test.yml --ref <zweig>`
  (ebenso `client-bilder.yml`). Sie nehmen dann den Build genau dieses Commits.
- 24.12.2026 – **Bilder, die übereinander liegen, ohne durchsichtigen Rand ausschneiden:** Im Dialog zählt die Zeile, in der ein
  Bild beginnt. 3 px leerer Rand über einer Taste reichten, und sie lag unter dem Preis statt darüber ([[Pilot Itemshop]]).
- 24.12.2026 – **Der Server-Test läuft in einer Zufallswelt.** Über der Truhe konnte ein Block stehen, dann ging sie nicht auf. Tests räumen sich
  ihren Platz jetzt selbst frei.
- 25.12.2026 – **Vor dem Aufspielen prüfen, aus welchem Commit „latest“ stammt.** Zwischen grünem Test und Aufspielen kam eine andere Session mit
  vielen Korrekturen nach `main`; das Testergebnis galt damit nicht mehr. Test, `main` und „latest“ müssen derselbe Commit sein.
- 25.12.2026 – **GitHub-Abfragen sparsam** (`gh run watch -i 45`): alle Sessions teilen sich 5.000 Abfragen je Stunde. „Ende 1“ von `gh run watch`
  kann auch die Sperre sein, nicht ein roter Test.
- 24.12.2026 – **Anzeigen erst zeigen, wenn der Chunk beim Spieler ist** (`Player.isChunkSent`), nicht schon, wenn er auf dem Server geladen ist
  (`World.isChunkLoaded`). Sonst fehlt die Ranglisten-Tafel nach Teleport oder Betreten manchmal, bis man weggeht und wiederkommt. Der mal rote, mal
  grüne Tafel-Test war ein echter Fehler; die erste Deutung „nur die Testwelt“ war falsch. `BoardService` baut die Tafel außerdem neu auf, wenn sie bei
  einem nahen Spieler nicht ankommt (Warnung im Log).
- 24.12.2026 – **Server-Test eines Testzweigs erst starten, wenn „Build plugins“ fertig ist.** Sonst findet er keinen Build und prüft still
  den Stand von `main` (im Protokoll: „Build-Lauf“ ohne Nummer, „Stand: Commit“ zeigt den falschen).
- 24.12.2026 – `main` und einen `ui2-*`-Zweig **nie gleichzeitig hochladen**: Beide Builds schreiben ins Release `ui-packs`, einer
  bricht mit HTTP 404 ab. Erst den einen Build abwarten.
- 24.12.2026 – **Töne an festen Ticks prüfen, wenn sich der Takt einer Animation ändert:** Ein Ton spielt nur, wenn sein Tick
  im Takt vorkommt. Beim Rangaufstieg prüft das jetzt der SELFTEST („SMP Rangaufstieg Töne“).
- 24.12.2026 – **Ein Test, der mal grün und mal rot ist, wird untersucht, nicht nur wiederholt.** Dahinter steckte ein echter
  Fehler: Menü mit ESC geschlossen, dann ein Truhen-Menü per Befehl geöffnet, und ESC führte dort nicht mehr zurück
  (`UiDialog.containerOpened`). Der Test löst den Fall jetzt gezielt aus.
- 24.12.2026 – **Text-Anzeigen (TextDisplay) sind nur von vorn zu sehen.** Alles, um das Spieler herumgehen können, braucht
  eine zweite, um 180 Grad gedrehte Anzeige am selben Ort. Jedem nur die Seite zeigen, vor der er steht (`BoardService.back`).
- 24.12.2026 – **Anordnungen zum Einstellen: den Wert speichern, der nie etwas kaputt macht.** Bei Tafeln im Halbkreis ist
  das der freie Abstand, nicht der Winkel, sonst überschneiden sie sich bei anderer Größe oder anderem Radius.
- 23.12.2026 – **Geld zwischen zwei Dateien bewegen:** Kontostand und Geldbeutel liegen getrennt, ein Absturz dazwischen
  verdoppelt oder verliert Geld. Erst vormerken und speichern, dann den Geldbeutel mit Buchungsnummer speichern, dann
  abschließen. Beim Start entscheidet die Nummer. Den Test an jedem Schritt abbrechen lassen ([[SMP]], `BankCheck`).
- 23.12.2026 – `YamlConfiguration.loadConfiguration` liefert bei einer kaputten Datei einen leeren Stand, das nächste
  Speichern löscht dann alles. Bei Geld mit SnakeYAML lesen und bei Fehlern sperren; dabei `setCodePointLimit` hochsetzen,
  sonst ist ab 3 MB Schluss.
- 23.12.2026 – Klickflächen im Canvas liegen im 9-px-Raster (y und Höhe). Bei 34 px hohen Reihen: Bild 1 px tiefer, Fläche 36.
- 23.12.2026 – **Feine Linien im Pack bei jeder GUI-Größe nachrechnen:** Bilder mit 3-facher Dichte zeigt GUI 4 ungleichmäßig, eine
  1-Punkt-Linie wird mal 1, mal 2 Punkte dick. Liegen die Kanten auf Dritteln eines Pixels, bleibt nur eine Dicke zwischen
  0,5 und 0,5417 Pixel bei GUI 2, 3 und 4 gleichmäßig (8/15).
- 23.12.2026 – Das dunkle Feld hinter der Sidebar verschwindet ohne Shader, wenn alle Texte genau −4 px breit sind
  ([[Pilot Scoreboard]]).
- 23.12.2026 – **Was der Client meldet, im Client-Code nachsehen, nicht raten:** Shift + ESC schien unmöglich, weil Fenster
  keine Tasten melden. Im Client 1.21.11 steht aber, dass er nach dem Schließen alle Tasten neu einliest. So geht es ohne Mod.
- 23.12.2026 – ESC löst den Zurück-Knopf eines Fensters aus, und den erkennt `Canvas` am Hover-Text. Dabei zählte „Zurück:
  Jobs“ (Blättern) mit, beinahe auch „Zurücksetzen“ und „Zurückziehen“. Knöpfe an Texten zu erkennen braucht ganze Wörter; hat
  ein Zurück-Knopf einen anderen Hover, `markBack(aktion)` setzen.
- 23.12.2026 – Bei `DialogType.notice` ist der einzige Knopf auch die ESC-Taste: „Anfrage senden“ wurde mit ESC abgeschickt.
- 21.12.2026 – Absturz (StackOverflow) durch Quests: `data()` zahlte beim Tages-/Wochenwechsel Reste aus, `pay()` rief wieder `data()` auf, bevor der neue Tag gesetzt war. Regel: Zustands-Marker (Tag/Woche) **vor** Nebenwirkungen setzen, die denselben Zustand wieder lesen.
- 19.12.2026 – Autoclicker-Erkennung **mit dem 20-Hz-Raster simulieren**, sonst täuscht der Test: die alte Regel
  (Streuung einzelner Abstände unter 5 %) bestand den SELFTEST, griff im Spiel aber kaum, weil das Raster jede
  Maschine „ungleichmäßig“ aussehen lässt. Besser: Dauer von Blöcken aus vielen Klicks vergleichen (Raster mittelt
  sich heraus), Schnitte über 5/30 s. Menschen-Simulation mit Tempo-Schwankung und Pausen, Bots mit und ohne Zufall.
- 15.12.2026 – **Klicks kommen im 20-Hz-Takt an**: der Minecraft-Client verarbeitet Klicks nur einmal je Tick, mehrere
  Klicks eines Ticks kommen zusammen beim Server an. Eine feste Mindestlücke (früher 45 ms im Cookie Clicker) schluckt
  so echte schnelle Klicks; Klick-Abstände sind auf 50 ms gerastert. Autoclicker-Erkennung über die „Streuung“ deshalb
  nur sehr vorsichtig, besser Dauer ohne Pause und Höchstrate. Ein gedrückt gehaltener **Rechtsklick** auf ein Entity
  wird vom Client alle 4 Ticks wiederholt (Linksklick nicht): so erkennt der Server „gedrückt halten“.
- 15.12.2026 – **Pack lokal bauen geht** ohne installiertes Python: Blender-Python plus Pillow/PyYAML per
  `pip install --target <scratch>/pylib` und `PYTHONPATH` dorthin, Vanilla-Assets aus dem Release `vanilla-assets`.
  Dauer ca. 3 Minuten. Der volle Bau schreibt über 1.000 PNGs byte-anders, aber pixelgleich (andere Pillow-Version)
  und `-0.0` statt `0.0` in Möbel-Modellen: danach alles pixel- bzw. JSON-gleiche per `git checkout` zurücksetzen,
  sonst wird der Commit riesig. Windows sperrt Dateien dabei kurz (Virenscanner): `git checkout` notfalls wiederholen.
- 15.12.2026 – Kisten-Schlüssel sind **virtuell** (Konto je Modus, `KeyService`), es gibt kein Schlüssel-Item im
  Inventar. „Schlüssel-Icons einbauen“ heißt also: Menü-Icons (Schrift-Glyphen) und Anzeige-Items (`item_model`),
  nie die Öffnen-Prüfung anfassen. 64-px-Bilder gehen als Schrift-Glyph mit Höhe 16 (bei GUI-Größe 4 genau 1:1).
- 15.12.2026 – `KubySurvival/libs/KubyCore.jar` ist nicht gitignoriert: nach lokalem Addon-Bau wieder löschen.

- 14.12.2026 – exaroton: nur ein UDP-Port → Simple Voice Chat und Geyser (Bedrock) gehen nicht gleichzeitig.
- 13.12.2026 – Cloud-Sitzungen kommen nicht an Lucas PC (Remote Control bietet Cloud-Sitzungen dort keine Ordner an).
  Arbeit direkt auf dem PC macht eine **lokale** Sitzung in der Desktop-App; dort koordiniert ein „MASTER AGENT“
  Lucas Projekte. Vault auf dem PC: Repo per GitHub Desktop klonen, `KubyVault` als Vault öffnen, Obsidian-Git-Plugin.
## Bekannte Lücken (13.12.2026, Vault-Ausbau – beim nächsten Mal klären)
- ~~Casino-Jackpot: config `draw-time: "18:00"`, Taskliste nennt teils 19 Uhr. Was gilt?~~ **Geklärt 13.12.2026,
  Entscheidung Luca: 18 Uhr.** Taskliste angepasst. Die „19 Uhr“ im Hauptmenü gehören zum Tagespot (eigenes Feature).
- ~~Glücksrad: Luca wollte „alle 6 h“, config steht auf 24 h. Gewollt?~~ **Geklärt 13.12.2026, Entscheidung Luca:
  alle 6 Stunden**, auch nach dem Hinweis auf seinen früheren Wunsch „krassere Preise, dafür 24 h“. Die Gewinne bleiben.
  Umgestellt in config und Code, alte Server-Configs werden einmal umgestellt. Nach einem widersprüchlichen „24 h
  lassen“ über den MASTER AGENT hat Luca hier im Chat noch einmal bestätigt: „6H bleibt und selbe Gewinne“.
- ~~KubySkyblock: Ordner im Repo 1.2.0, Taskliste nennt Etappe 4 mit 1.3.0 – Versionsstand prüfen.~~ **Geklärt
  13.12.2026, Entscheidung Luca: 1.3.0** (steht so in `plugin.yml`). Der Ordnername `KubySkyblock-v1.2.0` bleibt
  vorerst, denn `build.yml` und `tools/i18n_extract.py` hängen daran. Umbenennen nur nach Absprache.
- ~~Angelpass/Angelboost: ob noch aktiv, nicht geprüft.~~ **Geklärt 13.12.2026, Entscheidung Luca: beide aktiv.** Im
  Code geprüft: beide sind eingebaut und haben keinen Abschalter.
- Rang-Pets vollständig? DJ/DJ+-Rang (Technobunker): LuckPerms-Gruppe nicht in `luckperms.gruppen`.
- Liste der Truhen-Menüs ohne eigene UI (Sell-Multiplikator, Wochenmeta …) fehlt noch.
- Referenz-Clips (Angeln.Casino.zip) – in welchem Release sie liegen, nicht geprüft.
- Lucas Chat-Wünsche nur aus der Taskliste übernommen; die alte Sitzung wurde nur am Ende gelesen (sparsam).
- Kits-Inhalte, Möbel-/Pet-Listen und Casino-Tischlimits je Farbe stehen nur in der config (nicht abgeschrieben).

## Lektionen
- 13.12.2026 – „Gewinn wird nicht verdoppelt“ kann auch heißen: Die Anzeige zeigt den einfachen Wert. Beim Glücksrad
  wurde das Doppelte gezahlt, aber überall der Feldname angezeigt. Bei Bonus-Gewinnen immer auch prüfen, was der
  Spieler sieht. Auf dem PC gibt es Java 25 und Maven: Reine Rechenklassen lassen sich mit kleinem Stub lokal testen.
- 13.12.2026 – Weitergeleitete Antworten (MASTER AGENT) können veraltet sein oder Lucas direkter Antwort im Chat
  widersprechen (Glücksrad: erst „6 Stunden“ hier, dann „24 h lassen“ weitergeleitet). Bei Widerspruch nichts
  zurückbauen, sondern Luca direkt fragen. Seine Antwort im Chat gilt.
- 13.12.2026 – Lücken-Fragen an Luca vollständig stellen: Die Glücksrad-Frage nannte nur den alten Wunsch „alle 6 h“,
  nicht den späteren „krassere Preise, dafür 24 h“. Vor dem Umsetzen einer Antwort die Taskliste auf spätere Wünsche
  zum selben Punkt prüfen.
- 13.12.2026 – Auf Lucas PC ist kein Python installiert. `tools/check_public.py` lässt sich lokal nicht starten.
  Nachgebildet wird es mit denselben Mustern in PowerShell, oder Luca installiert Python.
  Für einzelne Pack-Skripte gibt es das Python aus Blender 5.3
  (`C:\Program Files\Blender Foundation\Blender 5.3\5.3\python\bin\python.exe`, mit numpy, ohne Pillow). Skripte, die
  keine Bilder schreiben, laufen damit, wenn ein kleiner PIL-Platzhalter vorn im Suchpfad liegt.
- 13.12.2026 – Blockbench-Animationen: Die Keyframe-Drehung wird zur Ruhe-Drehung des Knochens addiert (Euler ZYX,
  ohne Vorzeichenwechsel). Geprüft am Wumpus: Mit Vorzeichenwechsel überschlägt sich das Bein um bis zu 119°, ohne
  tritt es 14–27° aus. Item-Modelle können sich nicht bewegen: Animierte Modelle als Teile je Knochen bauen und vom
  Server mit Matrizen bewegen (`service/WumpusRig.java`, `tools/build_wumpus.py`).
- 13.12.2026 – Vault: Wünsche des Besitzers stehen in TASKLISTE.md direkt am Punkt („Wunsch des Besitzers“ + Zitat) – das ist die günstigste Quelle, nicht der Chat. Werte immer gegen config.yml prüfen, die Taskliste ist manchmal älter.
- 13.12.2026 – Repo bleibt öffentlich: Spieler laden das Grafik-Pack von GitHub-Releases; privat würde das Pack brechen
  und Actions-Minuten begrenzen. Privates nur in gitignorierten Ordnern, vor Commits `tools/check_public.py`.
- 13.12.2026 – Codex liefert Reviews als native GitHub-Reviews mit Inline-Befunden (P0–P2), nicht mit eigener Marke.
- 13.12.2026 – Der Plugin-Ordner auf dem Server heißt `plugins/KubyCore/`, nicht `plugins/KubyPlugins/`.
- 13.12.2026 – Der exaroton-Agent lädt auf „Apfelsaft“ hoch. **Geklärt (Luca, 13.12.2026): Apfelsaft ist der
  aktuelle Beta-Server.**
- 13.12.2026 – Neue Hut-Modelle brauchen für das Menü-Icon den vollen Pack-Build (Schrift-Sprites); ohne ihn zeigt das
  Menü einen Stern.
- 12.12.2026 – Lange Sitzungen: das sichere Schlüssel-Fenster scheitert, wenn die Sitzung zu lang ist → neue Sitzung.
- 12.12.2026 – CI-Kamera ist Zuschauer; Funktionen, die „Spieler in der Nähe“ prüfen, müssen im Test Zuschauer zählen.
- Java-Item-Modelle: Würfel nur −16..32, Drehung nur eine Achse in 22,5°-Schritten.
- Schriftzellen > 256 px zeigen Kästchen → höchstens 128 px je Zeichen.
- Nie den kompletten Pack-Build im Container starten (Absturz), nur Einzel-Skripte.
- 13.12.2026 – Zeilenenden: Taskliste, Vault-Notizen und Java-Dateien sind teils CRLF, teils LF. Nicht mit `sed -i` auf CRLF-Dateien schreiben (Luca sah „2.118 Zeilen gelöscht“, obwohl nur Zeilenenden wechselten); nach jeder Änderung `git diff --stat` prüfen und die alten Zeilenenden wiederherstellen.
- 13.12.2026 – „Menü beim Editor“ für Größe/Position meinte das „Bewegen“-Menü (Casino-Admin, Teile mit x/y/z-Knöpfen). Feinsteuerung ist ein Baustein (`ui/FineTune`), damit sie in jedes Admin-Menü passt.
- 13.12.2026 – Blockbench-Format „free“ hat die Mitte bei 0 (Java: 8) und oft eine Gruppe „hitbox“. Beim Umwandeln +8 auf x/z und die Hitbox weglassen, sonst steht das Modell versetzt und hat Streifen. Vorher mit einem Render gegen die Vorlage prüfen.
- 13.12.2026 – Nicht gespeicherte Anzeige-Entities (setPersistent(false)) verschwinden, wenn der Chunk entladen wird. Wer sie nur beim Start setzt, verliert sie: immer nachsetzen (Timer oder EntitiesLoad).
- 13.12.2026 – Kisten streichen heißt alle Schlüssel-Quellen mitziehen (Spielzeit, Glücksrad, Farmpass, XP-Shop, Juwelenshops, Pakete, Quests, Pass, Tagesbelohnung, Kisten-Gewinne). Server-Configs behalten alte Listen, darum `crates.inhalt-version` erhöhen und die Listen neu setzen; als Netz `keys.ersatz` und ein SELFTEST, dass jeder vergebene Schlüssel eine Kiste öffnet.
- 13.12.2026 – Blockbench-Gruppen können gedreht sein (Drachenflügel, Zahnräder). Das Java-Format kennt keine Gruppen: die Drehung muss in jeden Würfel eingerechnet werden (verschieben + Drehung um mehrere Achsen, ab 1.21.11). Sonst stehen Flügel falsch. Prüfen: Render des Java-Modells gegen Render der .bbmodel, Pixel vergleichen.
- 13.12.2026 – Blockbench 5 (format_version 5.0) speichert Name, Ursprung und Drehung der Gruppen in "groups", der Outliner hat nur UUIDs. Werkzeuge, die nur den Outliner lesen, sehen keine Namen/Drehungen und keine Animation (Animatoren hängen an der UUID). Immer beides zusammenführen.
- 13.12.2026 – Weltgrenzen speichert Minecraft selbst (level.dat). Ein Plugin, das beim Start nur die Größe aus der Config setzt, macht gewachsene Grenzen kleiner und lässt die Mitte bei 0/0: liegt der Spawn außerhalb, sterben Spieler. Beim Setzen nie verkleinern, Spawn innen halten, im Hub keinen Grenz-Schaden.
- 13.12.2026 – Wenn Luca Modelle schickt, die eine wartende Freigabe ersetzen (Kisten VII statt Farbvarianten), die alte Variante als überholt markieren statt beide zu pflegen. Zuordnung selbst sinnvoll wählen (Farbe/Thema zur Seltenheit) und sagen, wie er sie ändert.
- 13.12.2026 – Display-Entities, die per Interpolation bewegt werden, nie mit setTransformationMatrix stellen: Minecraft zerlegt die Matrix per SVD in Drehung links/Größe/Drehung rechts, bei gleichmäßiger Größe ist das nicht eindeutig und springt von Bild zu Bild; der Client blendet dann beide Drehungen getrennt und die Teile taumeln. Selbst zerlegen (RigData.transform: Drehung links, rechts Identität). Und Schleifen wie Wackeln nicht dauernd laufen lassen, Luca empfand das als Spam.
- 13.12.2026 – Blockbench-Keyframes sind gespiegelt: Drehung (-x, -y, +z), Verschiebung (-x, +y, +z) gegenüber der Ruhe-Drehung der Gruppe. Und: ein Prüfwerkzeug, das dieselbe Annahme wie der Code trifft, bestätigt auch denselben Fehler. Immer gegen eine unabhängige Vorlage prüfen (Lucas Bilder, Zahlen aus seiner Analyse, z. B. Scharnier fest, Vorderkante hinter dem Scharnier). Luca hat das mit einer eigenen Video-Analyse gefunden, nicht ich.
- 13.12.2026 – Paper teleportiert Spieler, auf denen etwas reitet (Hut-, Marker- oder Schild-Anzeigen per addPassenger), nicht in eine andere Welt: teleport() gibt still false zurück. Vor jedem Spieler-Teleport `Teleports.free(p)` aufrufen und das Ergebnis von teleportAsync prüfen, statt immer „Teleportiert!“ zu melden. (20.12.2026: beim Herobrine-Bosskampf wieder passiert, darum gilt das für jeden neuen Teleport in Addons, auch `p.teleport` in eigenen Welten.)
- 14.12.2026 – ItemDisplays drehen ihr Modell selbst um 180° um Y, bevor die Transformation wirkt. Drehpunkte aus Blockbench liegen sonst gespiegelt: Rig-Matrizen immer als FLIP·Teil·FLIP (`RigData.display`) setzen. Ein Vorschau-Renderer ohne diese Drehung zeigt alles richtig, darum Prüfungen so rechnen, wie Minecraft zeichnet (`RigData.rendered`), und Lucas Videos als Abnahme nehmen.
- 14.12.2026 – Wenn Luca Muster-Grafiken schickt (Badges), den Stil Pixel für Pixel messen und eigene Bilder dagegen prüfen. Er hat danach aber die fertigen Grafiken selbst geliefert (V2): dann seine Dateien unverändert übernehmen, meine eigenen Zeichnungen wieder entfernen und nur die Einbindung bauen. Grafik-Zeichen in Text weiß und ohne Schatten setzen (`ShadowColor.none()`). Der Listenname gilt für alle Zuschauer gleich, nur Kopf und Fuß lassen sich je Spieler ändern.
- 14.12.2026 – Adventure-Kinder erben die Schrift des Elternteils. Ein Grafik-Zeichen nie als Wurzel nehmen und Text daran hängen (`glyph.append(name)`): der Name kam im Spiel nur als Kästchen. Wurzel leer in `minecraft:default`, Grafik und Text als Geschwister, und einen Test, der den Baum abläuft. Außerdem werden Bossbars über die Tabliste gezeichnet, darum Kopf-Abstand je Spieler aus `activeBossBars()`.

## 14.12.2026: Items nie auf den Boden

Wenn Items bei vollem Inventar „verschwinden“, liegt das fast immer an `addItem(..).values().forEach(drop…)`. Im ganzen
Projekt (Kern und Addons) nach diesem Muster suchen und auf `abholbox().give(p, …)` umstellen. Zwei Speicher für
dasselbe (zwei Abholboxen) verwirren Spieler: zusammenlegen und den alten beim ersten Zugriff leeren.

## 14.12.2026: Neue Fenster prüfen

Neues Dialog-Fenster: Proben in `SelfTest` registrieren (`samples(canvas)`, mit Extremwerten). Danach im Server-Test
nach `SELFTEST LAYOUT <Fenstername>` suchen: dort steht, wenn Text aus dem Fenster ragt (Layout zählt nicht als Fehler,
also extra nachsehen). Lange Texte mit `Canvas.fit(text, bold, breite)` kürzen. Keine Ingame-Bilder (siehe Vorlieben).

## 14.12.2026: Bug-Suche – wiederkehrende Fehlerarten

- **Geld zwischen den Modi:** `economy().deposit/withdraw` gelten für den Modus, in dem der Spieler *gerade* ist. Alles,
  was zeitversetzt zahlt (Ziehungen, Abbruch-Erstattungen, Geschenke, Anteile), muss den Modus beim Kauf merken und mit
  `modes().depositIn(id, modus, betrag)` zahlen. In der Lobby nichts auszahlen (Lobby-Konto ist nutzlos): nach Survival
  oder bis zum nächsten Moduswechsel warten.
- **Event-Reihenfolge:** Was beim Abbauen etwas fallen lässt (Spawner, Totenkiste), braucht `ignoreCancelled = true`
  und eine Priorität *nach* dem Grundstücksschutz (HIGH): sonst fällt es heraus, obwohl der Abbau abgebrochen wird.
- **Loren und Boote** lösen kein `EntityDamageByEntityEvent` beim Zerstören aus, nur `VehicleDestroyEvent`: Schutz extra.
- **Addons kompilieren lokal nicht:** CI ist dort die Compile-Prüfung; javac-Ausgabe in eine Datei und den Exit-Code prüfen.
- **Blöcke per Code setzen** (z. B. `/totenkiste`): erst ein `BlockPlaceEvent` auslösen und bei Abbruch zurücksetzen,
  sonst umgeht es Grundstücke, Inseln und Spawnschutz.
- **Server-Neustart: Plugins gehen aus, bevor die Spieler getrennt werden** (14.12.2026): `PlayerQuitEvent` erreicht unsere
  Plugins beim Stoppen nie. Alles, was nur beim Ausloggen gesichert wird, muss auch in `onDisable`/`saveData` laufen
  (hier: `ModeService.captureOnline()`), sonst spielt der nächste Join einen alten Stand ein (Homes, Battlepass, Geld weg).
- **Gekaufte Upgrades an einem Block** (Totenkiste) nicht mit dem Block löschen: beim Versetzen gehen sie sonst verloren.
- 15.12.2026 – **perl/sed mit `|` als Trenner:** steht im Muster `\|`, wird daraus bei `s|…|…|` eine Oder-Verzweigung,
  die leer am Dateianfang passt: der neue Text landet oben in der Datei. Für Ersetzungen im Code das Edit-Werkzeug
  oder einen anderen Trenner (`s#…#…#`) nehmen.
- 15.12.2026 – **Spawner abfangen:** `PreSpawnerSpawnEvent` (Paper) abbrechen und `setShouldAbortSpawn(true)` setzen,
  dann startet der Spawner seine Wartezeit neu, ohne ein Mob zu erzeugen; der Spawner dreht sich weiter. Deko-Spawner in
  Spawnwelt und geschützten Bereichen nicht übernehmen, sonst werden sie zu Gratis-Lagern.
- 15.12.2026 – **Shop-Töpfe nicht in die Suche:** Wochenende und Daily Shop sind Vorrat für eigene Angebote, Daily-Preise
  sind Juwelen. Wer über alle `ShopService.SECTIONS` sucht, zeigt sie als $-Angebote doppelt (Bohrer 250.000 $ und 80 „$“).
  Neue Listen über Shop-Items immer mit `shop().items(sec)` (filtert die Sperrliste), nicht direkt über `sections`.
- **Laden im Konstruktor vor dem Anmelden der Teile** (15.12.2026): `ModeService.load()` lief, bevor `registerExtras` die
  Dienste kannte, und las deshalb keine Extras; beim nächsten Speichern waren sie aus der Datei verschwunden. Beim Laden
  nie nur das lesen, was gerade angemeldet ist, sondern alles, was in der Datei steht.
- **Eigener Schaden über `damage(…, DamageSource)`** (15.12.2026, Bluten): löst wieder Schadens-Events aus und setzt die
  Schutzzeit nach Treffern. Darum nur auf `ENTITY_ATTACK` reagieren (Bluten ist MAGIC), `noDamageTicks` vorher auf 0 und
  danach zurück, Tempo danach zurücksetzen (kein Rückstoß). Mit `withCausingEntity` zählt der Kill für den Angreifer.
- **Lokal bauen ohne Python** (15.12.2026): auf Lucas PC gibt es kein Python; KubySMP baut mit dem Kern-Jar, kurz nach
  `libs/KubyCore.jar` kopiert (nicht ignoriert, danach wieder löschen). `check_public.py` läuft dann nur in der CI.
- 19.12.2026 – Ertrag senken: Nur den Ankaufspreis im eigenen System zu senken reicht nicht, wenn man die Items einsammeln und im
  normalen Verkaufs-Shop verkaufen kann. Lösung: Items markieren (PDC) und im SellService denselben Faktor anwenden; die Markierung
  in `SellService.special` erlauben, sonst gelten die Items als unverkäuflich.

- 19.12.2026 – Geänderte Standardwerte in config.yml kommen nicht auf den Server: `saveDefaultConfig` behält die alte
  Datei, und `getLong(pfad, 0)` mit eigenem Ersatzwert schaut nicht in die mitgelieferten Standardwerte. Für eine
  Balance-Änderung die Werte einmal aus `getConfig().getDefaults()` übernehmen und einen Merker setzen. Dasselbe gilt
  für Kits (eigene Datei kits-config.yml).
- 20.12.2026 – Fähigkeiten, die nur Spieler und Monster treffen, wirken beim Testen „kaputt“ (Luca testet allein an Tieren).
  Kampf-Fähigkeiten treffen alle Mobs; zum Testen braucht es einen Admin-Weg ohne Abklingzeit und Bedingungen.
- 20.12.2026 – Rechtsklick-Fähigkeiten: Zielt man auf ein Wesen, kommt nur PlayerInteractEntityEvent, kein PlayerInteractEvent. Beide abfangen.
  Mehrere schnelle Fähigkeitstreffer: vorher `setNoDamageTicks(0)`, sonst schluckt die Unverwundbarkeit sie.
- 20.12.2026 – Command-Maps nachbauen: Befehle mit einem Python-Leser aus den Befehlsblöcken ziehen (Regionsdateien),
  nach Ketten gruppieren, dann jede Mechanik als Plugin-Code neu bauen. Luca will dabei nichts weglassen, nur besser
  umsetzen (Ankündigung, nur für einen Spieler sichtbare Figuren, Wiederherstellen statt Zerstören).
  Fremde Bauwerke aus Maps nie ins öffentliche Repo, sondern privat liefern.
- 20.12.2026 – Bossschaden gegen volle Diamant-Rüstung mit Schutz IV kommt nur zu etwa 13 % an (Rüstung ~65 %, Schutz 64 %). Statt Faktoren hochzudrehen, Schaden als Magie (DamageSource INDIRECT_MAGIC mit Verursacher) austeilen: geht durch die Rüstung, Schutz wirkt noch.
- 20.12.2026 – Boss-Halle erst als Truhen-Menü (GuiMenu) gebaut, obwohl es für Spieler mit Pack eigene Fenster gibt (Canvas + UiDialog, Vorlagen `SmpScreens`, `TopListScreen`). Luca: „Die GUI soll einer unserer Custom GUIS sein.“ Neue Menüs gleich als Canvas bauen, die Truhe nur als Rückfall (`uiPack().active(p)` prüfen).
- 20.12.2026 – „Nach jedem Sieg“ im Bosskampf meint die Stufensiege im Kampf (falscher Sieg, Rage-Wandel), nicht das Ende: nach dem Ende gibt es kein Kit mehr. Kit-Items immer mit der Marke boss_kit erzeugen (`BossKit.kit`), sonst gelten sie als eigene Sachen.
- 21.12.2026 – Neue Einträge in der Standard-config.yml (Kisten-Gewinne, XP-Shop) erreichen einen laufenden Server nicht: `saveDefaultConfig` schreibt nur, wenn keine config.yml da ist, Listen werden nicht ergänzt. Luca dazu immer die Zeilen nennen, die auf dem Server nachgetragen werden müssen.
- 21.12.2026 – Anzeige-Drehungen (ItemDisplay/Transformation): q und -q sind dieselbe Drehung, der Client blendet aber zwischen den Zahlen. Bei Winkeln nahe 180° (offener Kisten-Deckel) springt das Vorzeichen und das Teil dreht sich einmal herum → Zittern. Immer das Vorzeichen passend zur letzten Drehung wählen (`CrateRigs.sameHemisphere`).
- 21.12.2026 – **Kästen in Kästen brauchen `Canvas.Z_BOX + 1`.** Gleiche Ebene: die Glyphen werden nach Ebene und dann nach x sortiert, die Mittelstücke der äußeren Karte überdecken die Mitte des inneren Kastens, übrig bleiben nur die Ränder (Klammern, Strichlinien). So waren Boss-Halle und RTP-Menü kaputt. Die erste Vermutung (große Klickfläche über der Karte) war falsch; Klickflächen nur auf Knöpfe und Kacheln zu legen, ist trotzdem sauberer.
- 21.12.2026 – Simple Voice Chat stummschalten ohne API-Abhängigkeit: Berechtigung `voicechat.speak` per PermissionAttachment auf false setzen (explizit gesetzt schlägt auch OP).

- 21.12.2026 (UI 2.0): ChatGPT-Archive bauen auf ChatGPTs eigenem Teststand („Kuby UI 1.5“) auf, der Klassen hat, die es bei uns nicht gibt (`KubyType`, `FrameSpec`, `KubyLayout`). Nur das übernehmen, was das Menü wirklich braucht; fehlende Klassen aus dem Test-Jar nachbauen und gegen das Original prüfen (javap + Vergleichsprogramm). Fertige Pack-Teile Byte für Byte übernehmen (`tools/build_aurora.py`), nicht neu rechnen. Test auf Zweig `ui2-*`, damit „latest“ und der Live-Server unberührt bleiben.
- 21.12.2026 – **9-Slice-Sprites brauchen eine Mitte:** `left + right < width` und `top + bottom < height`, sonst lehnt der Client (1.21.11) die mcmeta ab und zeichnet lila-schwarz („no horizontal center slice“). Der Scrollbalken war so seit v2.07 kaputt. Bei Grafikfehlern im Spiel zuerst das Client-Log (`client_*.log` der CI-Bilder) nach „Unable to parse metadata“ durchsuchen. Ränder lassen sich je Seite angeben (`{"left":2,"top":3,"right":2,"bottom":5}`).
- 22.12.2026 (UI 2.0 Hauptmenü) – **Zeilen-Zuordnung mit sichtbaren Rändern rechnen:** Große Grafiken mit
  durchsichtigem Rand (Schatten der Karten, Marke unter dem Reiter) überdecken sich als Rechteck, obwohl sich kein
  sichtbarer Pixel berührt. Dann schiebt `assignLines` die Karte eine Zeile früher, der Rahmen darunter kann nicht
  folgen (höchstens 53 px Verschiebung) und liegt am Ende über der Karte. Lösung: je Teil nur die sichtbaren Zeilen als
  `top/bottom` angeben (aus dem Bild berechnet, `MenuArt`). Prüfen lässt sich so etwas lokal ohne Client: Canvas als
  JSON ausgeben und in 3-facher Dichte nachzeichnen, dann Pixel für Pixel gegen das Referenzbild vergleichen.
- 22.12.2026 – **Unsichtbare Klickflächen in Dialog-Texten (1.21.11, im Client-Code nachgelesen):** Der Client prüft
  Leerzeichen (Space-Provider) sehr wohl, aber je Textzeile nur innerhalb des Rechtecks, das die **Bild-Zeichen**
  dieser Zeile aufspannen (`ActiveTextCollector.findElementUnderCursor`, `Font.PreparedTextBuilder.bounds`). Eine Zeile
  nur aus Leerzeichen ist nie klickbar, eine mit Schrift nur auf deren Höhe und Breite. Im UI-2.0-Hauptmenü und auf der
  Belohnungs-Seite ließ sich darum fast nur die Schrift anklicken. Lösung: links und rechts in jede Klickreihe ein
  durchsichtiges Bild-Zeichen (1 × 9 px, `MenuArt.HIT`). Bei mehreren Treffern gewinnt die spätere Zeile, in einer Zeile
  das Leerzeichen vor dem Bild.
- 22.12.2026 – **Ursache erst belegen, dann als sicher melden:** Die erste Erklärung („Leerzeichen zählen gar nicht“) war
  nur aus Lucas Test geschlossen und falsch, stand aber schon in Vault und Commit. Verhalten des Clients im Release
  `client-sources` (dekompilierte Klassen) nachlesen und den Nachbau zuerst am kaputten Stand prüfen: er muss den
  gemeldeten Fehler zeigen.
- 22.12.2026 – **Testserver unabhängig von der Claude-Sitzung starten:** Aus einem Sitzungs-Befehl gestartet (auch per
  `Start-Process`) war er plötzlich weg, ohne Fehler im Log, vermutlich mit der Sitzung beendet. Besser
  `explorer.exe "<Ordner>\Start.bat"`: dann gehört das Fenster zu Windows, Luca kann dort `stop` eintippen.
- 22.12.2026 – **Laufende Programme nie mit voller Befehlszeile ausgeben:** die des Minecraft-Clients enthält das
  Anmelde-Token. Nur Id, Name und Startzeit abfragen oder gezielt nach dem Server-Jar filtern.
- 22.12.2026 – **Käufe nie in ein „höherer Wert gilt“ stecken:** Gekaufte Home-Plätze verschwanden mit Rang hinter
  `Math.max(Grundwert + Bonus, Rang)`. Was Spieler bezahlen, immer obendrauf rechnen, und bei Menüs mit Kauf-Knopf auch
  den Fall „höchster Rang und alles gekauft“ prüfen.
- 23.12.2026 – **Alle Zustände der Vorlage vergleichen, nicht nur die Bilder:** Das Battlepass-Archiv hatte 17 Bilder, aber 60
  Aufbau-Listen (`layouts/*.tsv`). Der Vergleich mit allen fand falsche Ebenen, die man im Bild kaum sieht. Dazu echte
  Aufgaben aus der yml und Extremwerte durchlaufen lassen: so fiel ein Absturz bei fehlendem Item-Bild auf.
- 23.12.2026 – **Viele Ebenen übereinander vorher ausrechnen:** Jedes Teil lässt sich höchstens 53 px verschieben, und jede
  Ebene kostet eine Zeile (9 px). Bei Rahmen, Kasten, Karte und Bild zuerst die Teilungen durchrechnen (siehe
  [[Pilot Spawner]]), statt Teilungen auszuprobieren.
- 23.12.2026 – **Bildkanten an die Rahmenreihen legen:** Liegen große Bilder übereinander, müssen ihre Teile an denselben
  Höhen anfangen wie die 36 px hohen Rahmenreihen, sonst reichen 53 px Weg nicht (siehe [[Pilot PvP]]).
- 23.12.2026 – **Zusatz-Archive prüfen, ob die Grundlage da ist:** Der Rangschimmer setzte ein Menü voraus, das noch nicht im
  Projekt war. Erst suchen (auch im Codex-Ordner), dann beides zusammen einbauen und es Luca sagen.
- 23.12.2026 – **Anzeigen nur bei echter Änderung bewegen:** `setInterpolationDelay` geht immer an den Client, auch mit gleichem
  Wert (`force = true`), und startet dort die letzte Bewegung neu. In Dauerschleifen vorher mit `getTransformation()` vergleichen
  (`CrateRigs.same`). Client-Verhalten im Quelltext (Release „client-sources“) nachlesen und nachrechnen, statt zu raten.
- 23.12.2026 – **Bilder in Truhen-Titeln immer weiß färben:** Der Client nimmt für Fenstertitel ohne Farbe 404040 und färbt damit
  auch Schrift-Bilder. `ChestBg.window` setzt deshalb Weiß.
- 23.12.2026 – **Ein Tick später gibt es keinen Sprach-Kontext mehr:** Texte, die über `runTask` neu gebaut werden (Vorschau beim
  Verkaufen und Anbieten), brauchen `I18n.as(spieler, …)`, sonst sehen englische Spieler deutschen Text.
- 23.12.2026 – **Englische Texte mit echten Sätzen prüfen:** `i18n_extract.py` meldet nur fehlende Vorlagen. Ob ein Satz halb
  übersetzt herauskommt, zeigt erst `I18n.tr` mit dem fertigen Text.
- 24.12.2026 – **Fenster mit gespeichertem Inhalt nie doppelt öffnen:** Hat jeder Zuschauer eine eigene Kopie, verdoppeln sich
  Items (Totenkiste). Entweder ein gemeinsames Inventar (Team-Lager) oder nur ein Zuschauer.
- 24.12.2026 – **Vor einer Antwort nachsehen, was ein Befehl je Modus tut:** `/sell` öffnet in Survival die Truhe „Verkaufen“,
  keinen Shop. Einen eigenen Shop (`ShopHook`) meldet nur Skyblock an.
- 23.12.2026 – **Große Tafeln aus Text-Anzeigen bauen:** Der Hintergrund einer Anzeige mit einem Leerzeichen ist genau 5 x 10
  Pixel (von 2 links bis 3 rechts der Mitte, unten am Ursprung), Text beginnt bei 1 - Breite/2; ein Pixel ist 0,025 Blöcke.
  Durchscheinende Flächen nie überlappen lassen (Reihenfolge wechselt je nach Blick), sondern nebeneinander legen.
  Spalten mit normalen (4 px) und fetten (5 px) Leerzeichen ausrichten: geht ohne Pack und spart Anzeigen. Code `BoardLayout`.
- 23.12.2026 – **Klicks auf Anzeigen:** Linksklick über `PlayerArmSwingEvent` und Schnitt des Blicks mit der Fläche (geht aus jeder
  Entfernung); Rechtsklick in die Luft meldet der Client nicht, dafür braucht es `Interaction`-Flächen.
- 24.12.2026 – **`check_public.py` und `i18n_extract.py` laufen mit dem Blender-Python** (reine Textskripte, kein Pillow
  nötig). Der Eintrag vom 13.12. („lässt sich lokal nicht starten“) gilt dafür nicht mehr.
- 24.12.2026 – **Neuer Modus: an einer Stelle eintragen.** Die Modi standen als feste Listen in sieben Klassen (Welten,
  Teams, Freunde, Spawn-Schutz, `/kp`). Seit dem Hardcore SMP gibt es `ModeService.PLAY_MODES` und `ALL_MODES`; neue
  Modi dort eintragen und nach weiteren festen Listen suchen (`SMP, SURVIVAL, SKYBLOCK`).
- 24.12.2026 – **Neue config-Schlüssel statt Listen erweitern:** `saveDefaultConfig` ergänzt eine vorhandene `config.yml`
  nicht. Ein neuer Eintrag in einer alten Liste (z. B. `pvp.modi`) käme auf dem Server nie an. Eigener Schlüssel mit
  Standardwert im Code (`hardcore.pvp`) wirkt sofort.
- 24.12.2026 – **Regeln mit Zeit als reine Klasse bauen** (`HardcoreRules`: Stand + Zeitpunkt rein, neuer Stand raus).
  So prüft der SELFTEST Wochenwechsel, Zeitumstellung und Grenzfälle mit festen Daten. Auszahlungen im SELFTEST über
  eine austauschbare Senke laufen lassen (`HardcoreService.dryRun`), sonst bekäme ein erfundener Spieler echte Coins.
- 24.12.2026 – **Übersetzung: keine Rechnung mitten im Text.** `"… <green>" + a * b + " XP"` schneidet der Extraktor
  ab, die Vorlage passt dann nicht. Wert vorher in eine Variable legen.
- 24.12.2026 – **Ein Modus mit eigener Welt darf beim Spawn-Setzen keine fremde Welt übernehmen.** Luca setzte auf dem
  Testserver `/kp setspawn hardcore` in der Lobby; weil die Hardcore-Welt noch nicht geladen war, zog der Befehl die Welt
  mit: die Lobby war danach die Hardcore-Welt, dort gibt es nie Schaden („ich bekomme keinen Schaden, /kill geht nicht“).
  Jetzt: `ModeService.foreignForHardcore` (Lobby und Welten der anderen Modi samt Nether/End), `/kp setspawn hardcore`
  lehnt dort ab, `healWorlds` übernimmt sie nicht, `/kp welt einrichten` stellt Welt und Spawn wieder richtig.
- 24.12.2026 – **Server-Test für einen Testzweig von Hand starten.** Der automatische Lauf nach dem Build prüft immer
  die Jars von `main` (auch wenn der Zweig `ui2-` heißt). Für den Zweig: `gh workflow run server-test.yml --ref <zweig>`.
- 24.12.2026 – **Vor dem Aufspielen nachsehen, was auf dem Testserver liegt.** Dort lag der Sammelzweig `ui2-alles`;
  ein einzelner Zweig hätte die anderen Tests entfernt. Deshalb dazu mischen (`ui2-alles-hardcore`).
- 24.12.2026 – **Ein Ablauf nur auf einem Testzweig startet nicht von Hand.** `workflow_dispatch` und `workflow_run` lesen
  die Datei vom Hauptzweig. Für einen Testzweig `on: push` mit Zweig-Filter nehmen und im Lauf auf den Build desselben
  Commits warten (`gh run list -w "Build plugins" -c $GITHUB_SHA -s success`).
- 24.12.2026 – **Pack-Teile lokal neu bauen:** ein anderes Pillow schreibt dieselben Bildpunkte als andere Datei. Nach dem
  Bauen jede geänderte PNG mit dem Stand im Repo vergleichen und gleiche zurücksetzen, sonst ändert der Commit das halbe Pack.
- 24.12.2026 – **Bilder einer Animation im Test-Client:** Zeitlupe allein reicht nicht, der Server muss jeden Schritt ins Log
  schreiben und der Lauf wartet darauf, sonst trifft das Bild bei langsamer Software-Grafik den falschen Schritt.
- 24.12.2026 – **„Kein Schaden“ zuerst am Spieler prüfen, nicht am Code:** `profiles.yml` (`current`) sagt, in welchem Modus
  er wirklich ist, die config sagt, welche Welt Lobby ist. Auf dem Testserver lagen Lobby, SMP und Survival alle in `world`
  (`/kp setspawn hub` in der SMP-Welt), der Lobby-Schutz galt dadurch überall. Seitdem gilt er bei geteilter Welt nur im
  Lobby-Modus (`ModeListener.safe`). Erst danach etwas als „repariert“ melden, wenn der Spieler im richtigen Modus war.
- 24.12.2026 – **Fenster ohne Server prüfen:** Plugin-Objekt per `Unsafe` ohne Konstruktor anlegen, nur Config und die paar nötigen
  Dienste setzen, dann alle Seiten in allen Zuständen zeichnen (Aktionen, 0 Juwelen, Englisch). Findet Überdeckungen, fehlende
  Höhen und deutsche Reste in Sekunden statt in einem Server-Lauf.
- 24.12.2026 – **Text-Shader vor dem Hochladen übersetzen:** ein Fehler darin macht beim Spieler alle Schriften kaputt. Eine kleine
  WebGL2-Seite (Kopf `#version 300 es`, Minecraft-Importe durch Platzhalter ersetzt) übersetzt ihn und zeigt die Lage der Bilder.
- 24.12.2026 – **Undurchsichtige Bildstücke nicht über Text legen, der weiter oben beginnt:** spätere Zeilen liegen immer darüber.
  Das Stück erst unter dem Text anfangen lassen (`Canvas.covered()` meldet es).

## 24.12.2026: Bug- und Performance-Prüfung

- **Erst `git fetch`, dann prüfen:** der lokale `main` kann weit hinter `origin/main` liegen (andere Sitzungen pushen).
  Funde aus altem Stand vor dem Beheben am aktuellen Code gegenprüfen (ein gemeldeter Totenkisten-Dupe war schon behoben).
- **Pack-Dateinamen nur klein** (`[a-z0-9/._-]`): ein einziger Großbuchstabe in einem Schrift-Eintrag lässt den Client
  die ganze Schrift verwerfen (`k/h0` bis `k/h8` fehlten wegen `tinyCup.png`). `check_fonts.py` prüft das jetzt.
- **Block-Atlas: Breite und Höhe durch 16 teilbar.** Eine einzige Textur mit ungerader Größe (49 x 16, 254 x 127) setzt
  die Mipmap-Stufe des ganzen Atlas auf 0, die Welt flimmert dann bei allen. Reine Schrift-Bilder gehören nicht in
  Ordner, die `atlases/blocks.json` einsammelt.
- **Schriften kosten Ladezeit je Eintrag:** der Client dekodiert das Bild für jeden Bitmap-Eintrag einzeln, also je
  Verschiebung neu (54 Verschiebungen x 158 Bilder = 848 Megapixel). Deshalb `tools/pack_zip.py` (streichen, was nie
  gezeichnet wird; Tabelle aus dem SELFTEST mit `tools/font_usage.py`). Optik bleibt gleich: gleiche Position, nur
  eine frühere Zeile.
- **Ausdünnen ist aus, die Tabelle fehlt mit Absicht:** der SELFTEST im UI2-Skalen-Lauf baut 717 Dialoge, der im
  Server-Test mit allen Addons 1091. Eine Tabelle aus dem kleineren Lauf ließ 18 Grafiken weg. Vor dem Einschalten die
  Tabelle aus dem Server-Test holen und trotzdem bedenken: gezeichnet wird auch außerhalb des Selbsttests.
- **Viele Pushes hintereinander verstopfen die Tests:** jeder Push auf `ui2-*` startet den langen Client-Test. Überholte
  Läufe abbrechen, und nicht mit `gh run watch` warten (das verbraucht das Anfrage-Limit von GitHub in Minuten).
- **`LazySave` für Datendateien:** `save()` merkt nur vor, geschrieben wird gesammelt alle 2 s und beim Stopp. Neue
  Dienste mit eigener YAML-Datei gleich so bauen, statt bei jeder Änderung die ganze Datei zu schreiben.
- **`onDisable` bricht beim ersten Fehler ab:** jeder Schritt läuft jetzt in `off(...)`. Im Abschalten nie
  `runTask` aufrufen (wirft `IllegalPluginAccessException`), vorher `plugin.isEnabled()` prüfen.
- **Fenster mit echten Items** (Verkaufen, Markt-Angebot, Handel, Totenkiste): beim Server-Stopp kommt kein
  Schließen-Ereignis, die Items müssen in `onDisable` vor `saveData()` zurück (`returnOpenItems`).
- **Datei nicht bei jeder Änderung schreiben:** `LazySave` (vormerken, alle 2 s und bei jedem Speichern schreiben).
  Neue Dienste mit großer YAML-Datei gleich so bauen.
- **`GameRule.getByName("doMobSpawning")` liefert seit 1.21.11 null:** die Konstanten nehmen (`GameRule.DO_MOB_SPAWNING`).
- **Shader ohne Spiel prüfen:** mit `moderngl` lässt sich `rendertype_text` auf der echten Grafikkarte übersetzen und zeichnen
  (Vanilla-Includes aus dem Client-Jar einsetzen). Findet Tippfehler und falsche Lage vor dem ersten Test im Spiel.
- **Lange, langsame Bewegungen** (Wolken) nicht als Bildfolge: `interpolate: true` in der `.mcmeta` überblendet auch die
  Steuer-Pixel, daraus wird eine weiche Uhr mit vier Bildern (siehe [[Pilot Statistik und Duo-RTP]]).
- **`lang/en.tsv` nicht sortieren:** die Datei ist nicht streng alphabetisch, ein Neusortieren ändert 1.400 Zeilen und stört
  andere Zweige. Neue Zeilen nur einfügen.
- **Offenes Menü und Teleport:** Live-Menüs prüfen die Blickrichtung. Meldungen vor dem Teleport schicken, danach ist sie anders.
- **Ebenen im Spiel (1.21.11):** eine Textzeile liegt nur dann sicher über einer früheren, wenn sich ihre Rahmen schneiden. Sonst
  rutscht sie tiefer. Effekte, die UNTER etwas liegen sollen, brauchen `U+E07D` (Rahmen nach oben und unten), Effekte obenauf
  `U+E07F`. Eine Vorschau, die nur nach Zeilen zeichnet, sieht diesen Fehler nicht.
- **Steuer-Pixel haben nur 0 bis 255:** eine Bewegung breiter als 255 GUI-Pixel lief über und lag verschoben im Bild. Die Vorschau
  zeigte es nicht, erst der echte Shader. Neue Bewegungen immer mit `moderngl` gegen die Platte zeichnen.
- **Neues Zeichen in der Aurora-Schrift:** sie liegt zweimal im Repo (`belohnungen/` und `menu/font/` mit `metrics.tsv`). Beide ändern,
  dann Aurora, Menüs, Juwelenshop, Itemshop und Duo in dieser Reihenfolge neu bauen (Juwelenshop räumt den Ordner `fx/shop` leer).
- **Bewegung in ein bestehendes `Ui2`-Menü einbauen:** der Rahmen liegt in Reihen, die im Text spät kommen, und deckt Effekte zu. Die
  Prüfung `covered()` meldet das nicht. Rahmen und Bild als Platte bauen (Reihen bis 90 px nach oben gezogen).
- **Licht, das ein Entwurf addiert:** der Client kann nur normal überblenden. Ist der Untergrund bekannt, Farbe und Deckkraft je
  Bildpunkt so ausrechnen, dass dasselbe herauskommt (`licht()` in `tools/assets/ui2/schatz/ausgabe/ausgabe.js`). Deckkraft
  mindestens 28 von 255, darunter zeigt der Text-Shader nichts.
- **Bewegung ohne Bildfolgen:** der Text-Shader von 1.21.11 darf `globals.glsl` einbinden und bekommt damit `GameTime` (Anteil von 24.000
  Ticks, läuft auch zwischen den Ticks). Damit lassen sich Effekte je Bildpunkt rechnen, in voller Bildrate und mit wenigen MB statt
  zehntausender Bilder. Schleifen müssen glatt in 1.200 s aufgehen (8 s, 16 s). Beispiel: `tools/build_ui2_spawner.py`.
- **Effekt an die Stelle eines Bildes:** `Canvas.liveArt` nimmt Zeile und Ebene vom Standbild. Dann stimmt die Reihenfolge überall,
  wo sie für das Standbild stimmt, und ohne Bewegung bleibt einfach das Bild stehen.
- **Grafikkarten-Zeit messen:** einzelne Bilder schwanken stark (die Karte taktet herunter). Viele Wiederholungen in einem Aufruf
  zeichnen und teilen.
- **Großes Bild hinter fertigem Inhalt bewegen:** Kulisse in Streifen je Kachelreihe teilen, jeder Streifen eine Textzeile nach seinen
  Kacheln. Was auf der Platte vor der Kulisse gemalt ist, als durchsichtigen Vordergrund ins Sprite legen. Vorher alle Auflagen prüfen:
  Bilder mit eingebranntem Hintergrund (Schlüssel im Juwelenshop) decken die Bewegung sonst zu. Beispiel: `tools/build_ui2_kulisse.py`.
- **Neues Archiv zu einem fertigen Menü:** zuerst mit dem alten Archiv vergleichen. Oft ist nur ein Teil neu, der Rest bleibt unangetastet.
- **Entwurf arbeitet auf ganzen Bildpunkten:** im Shader ebenfalls auf ganze Punkte runden und wie JavaScript runden (`jround`), dann
  stimmt die Bewegung fast Punkt für Punkt. Masken ohne eigenes Bild passen in die Deckkraft des Grundbilds (nahe 255 bleiben).
- **Farben nach jedem Schritt runden wie der Entwurf** (`Uint8ClampedArray`): im Shader mit 0 bis 255 rechnen und nach jedem Auftrag
  runden, dann bleibt auch bei vielen schwachen Lichtern höchstens eine Stufe Unterschied. Bei genau halben Werten ein Tausendstel
  dazugeben, sonst springt die Grafikkarte auf die andere Reihe (Girlanden im Turnier). Beispiel: `tools/build_ui2_arena.py`.
