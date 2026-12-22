# Kuby UI 2.0 · Quests, Gildenhaus und Battlepass

## Übergabe an Claude

Diese Fassung ersetzt das Paket mit der zentrierten Schatzkammer. Im Questbereich ändern sich fünf Ansichten. Die 37 Battlepass-Ansichten, alle Klickflächen, die Währungsanzeigen und der Rahmen bleiben gegenüber dieser letzten Fassung unverändert. Nutze im Testzweig die erprobte Button-Lösung des Hauptmenüs. Integration und Freigabe im Minecraft-Client stehen aus.

### Quests und Gildenhaus

- `row_trail_66` ist für die Questübersicht mit und ohne verfolgte Quest sowie für die tägliche Serie vorgesehen. `row_guild_66` ist neu und gehört zur Teamquest mit und ohne Team. Für beide Varianten liegen die fertigen Texturen in `assets/`. Die Vorlage aus `originale/` bleibt im Entwurf und hat 2172 × 724 Pixel.
- Beide Texturen messen mit Schatten 1044 × 216 Pixel. Jeweils sechs gleich breite Teile bei gleicher Höhe verwenden. Der Inhaltsbereich ist 342 × 66 GUI-Einheiten groß. Oben links beginnt er bei (9, 55) bzw. in der Teamansicht bei (9, 83). Die TSV-Koordinaten enthalten bereits den Schattenabstand.
- Die gemeinsame Mittelachse ist x = 180, in den Referenzen x = 540. Bei geänderten Texten die Schrift zuerst einpassen und mit `bannerStart` zentrieren. Die Überschrift, der Titel und die Beschreibung haben dieselbe Achse. Bei verfolgter Quest bilden Fortschrittsbalken und Zähler eine Gruppe, Geld- und Token-Belohnungen eine zweite. Auch ohne Tokens bleibt der Geldbetrag samt Symbol zentriert.
- Für die Teamquest das Wappen separat auf derselben Achse einblenden. Bei fehlender Teamzugehörigkeit steht im Banner „Kein Team“. Der Hinweis zum Beitreten erscheint darunter. Bei einem vorhandenen Team die Restzeit aus den aktuellen Daten einsetzen.
- `java QuestArt.java` prüft die Banner anhand der Originale. `java -Drebuild=true QuestArt.java` erneuert die Innenflächen aus den getrennt und proportional skalierten Bildausschnitten. Anschließend `java Layout.java` und `java Check.java` ausführen. In der Vorschau sind die Spielwerte Beispiele.

### Korrektur der Schatzkammer

Beide fertigen Banner aus `assets/` unverändert mit den Maßen aus `Raster.tsv` verwenden. Die Vorlage ist 2172 × 724 Pixel groß. Die beiden Seiten und der Mittelgang werden proportional skaliert und an den dunklen Übergängen überblendet. In den zwei fertigen Grafiken sind die Inhalte bereits für das jeweilige Format angeordnet.

- Beide Banner haben dieselbe Mittelachse bei x = 180 im GUI-Raster. Das entspricht x = 540 in der Referenz. Die Methode `bannerStart` berücksichtigt die sichtbaren Buchstabenränder und beim Freischalten auch das Symbol.
- Der XP-Balken beginnt bei (105, 105) und ist 150 Einheiten breit. Die Aktionsfläche zum Freischalten beginnt bei (105, 126) und misst 150 × 27. Diese Werte gelten auch für die Bestätigung. Der aktive Status bekommt keine Kaufaktion.
- `java Vault.java` prüft die Innenflächen der beiden Banner gegen die unveränderte Vorlage. `java -Drebuild=true Vault.java` aktualisiert bei Bedarf die Innenflächen in den vorhandenen Rahmen. Anschließend die Referenzen mit `java Layout.java` neu aufbauen. `java Check.java` kontrolliert die horizontale Zentrierung in allen 40 Ansichten mit Banner. Für den sichtbaren Text ist höchstens eine halbe GUI-Einheit Rundung erlaubt.

### Änderungen gegenüber Variante B

- Die Banner `row_vault_51` und `row_vault_80` ersetzen die beiden Portalbilder. Die kleinere Ansicht zeigt Stufe und Pass-XP, die größere das Premium-Angebot. Beide nutzen denselben Ursprung. Die Überschriften bekommen den Farbwert `ffff68` auf der vorhandenen Verlaufsschrift. Die Pass-XP-Leiste nutzt `fill_ffae20_*`.
- Für die Kopfleiste gelten `bp_free12` und `bp_premium12`, für die Reihen `bp_free30` und `bp_premium30`. Die Vorschau der letzten Premium-Stufe verwendet `bp_premium24`. Bitte die transparenten Ränder erhalten. Beide Schilde haben denselben Bezugspunkt. Die Krone ragt oben über die goldene Schildform hinaus.
- Der Premium-Status und das Angebot verwenden `btn_90_16_royal` und `btn_150_23_royal`. Gesperrte, belegte Premium-Felder verwenden `row_cell_40_royal`. Abholbare Felder bleiben goldgelb, abgeholte grün. Die Farben, Sprite-Positionen und Zustandswechsel in `Layout.java` und den TSV-Dateien gehören zusammen.
- Die fünf PNGs in `originale/` sind die hochauflösenden Vorlagen für spätere Bearbeitungen. Für das Ressourcenpaket nur die Komponenten aus `assets/` und die verwendeten Schriften übernehmen.

### Vorschau

Entpacke den vollständigen Ordner und öffne **Vorschau.html**. Die Vorschau im Paket lädt die Bilder aus dem benachbarten Ordner `assets/`. Die separat gelieferte HTML-Datei enthält die Bilder direkt. Oben wechselst du zwischen Quests und Battlepass. Die Auswahl enthält auch Sonderfälle, etwa eine fehlende Teamzugehörigkeit, eine leere Abholbox und den maximalen Pass. Bei Bedarf lassen sich die Aktionsflächen und ein heller Hintergrund einblenden. Die Demo arbeitet ausschließlich mit Beispieldaten. Sie führt keine Serveraktionen aus. Bei Verfolgen, Abholen und geheimen Quests nennt sie die Aktion. Die Kaufvorschau simuliert die Rückfrage und die Premiummarkierung. Kontobuchungen und Stufenaufstiege berechnet weiterhin der Server.

## Verbindliche Layouts

| Im Paket | Im Projekt | Was dynamisch bleibt |
| --- | --- | --- |
| Quests, OhneTracker | QuestDialogs.overview und QuestScreen.Overview | Rang, Serie, Token, Tracker, Zähler und Hinweise |
| Tag, Woche, Story, Meilensteine, Team, Event | QuestDialogs.list und QuestScreen.ListView | Auswahl, Fortschritt, Belohnung, Freigabe und Seiten |
| Serie, Rangliste, Abholbox, Hilfe | streak, ranking, box, help | Beste Serie, Schwellen, Top 10, eigene Platzierung, freie Plätze, Hilfetexte |
| Battlepass, Freigeschaltet, Finale, Max | BattlepassScreen.View und Tab.REWARDS | Saison, Guthaben, sieben Spalten, beide Belohnungsreihen, abholbare Stufen |
| Aufgaben | Tab.QUESTS | Vier Tages- und sechs Wochenziele, Fristen, Pass-XP |
| Premium, Bestaetigen, Stufenwahl, Aktiv | Tab.PREMIUM | Besitz, Preise, Menge, Tageslimit und Bestätigung |

Die Klassennamen beziehen sich auf den lokalen Stand von KubySurvival und KubyPlugins. **Layout.java** ist ein eigenständig ausführbarer Referenzrenderer. Übertrage Positionen und Zustandsregeln in die bestehenden Canvas- und Dialogmethoden. Die Java2D-Demo bleibt außerhalb des Servers. Die Beispielwerte ab dem Kommentar „Isolated fixture data“ sind Testdaten. Für den Betrieb kommen die Werte aus den aktuellen Views, Services und Konfigurationen. Vermeide fest eingebaute Testspielernamen, Beträge, Fristen und Beispielquests.

## Questlogik

- Auf der Übersicht bleiben sieben Bereiche und die Rangliste erreichbar. Die untere Leiste öffnet Abholbox, Serie und Hilfe. Der Timer und die Tokenzahl sind rechtsbündig an x = 321. Ohne verfolgte Quest zeigt der Banner die Rangstufe und den Fortschritt zum nächsten Rang. Ist der nächste Rang null, zeige die erreichte Höchststufe.
- Im SMP führt SIDE wie bisher über sides und secrets zur Chatausgabe. Der lokale Code liefert für ev(id) nur in Survival einen EventService. Deshalb hat das SMP den Leerzustand für Event. Die Survival-NPCs, Eventkapitel und der saisonale Shop behalten ihre bisherigen Ansichten. Die Abholbox in diesem Projektstand erhält eine leere Liste und die Zahl freier Inventarplätze.
- `nav.*` und `tile.*` an die ursprünglichen Bereichsaktionen binden. Tägliche Quests zeigen zwei Karten, wöchentliche Quests und die Geschichte bis zu drei. Für die Hauptquests auf der Seite der aktuellen Aufgabe starten. Bei langen Texten zuerst verfügbare Breite und Schrift messen, dann die existierende Höhenberechnung und den Seitenfokus beibehalten. Die Liste verwendet eine gemeinsame Vorlage. Seitenindizes beginnen intern bei 0.
- Die Aktionsnamen `track:…` und `claim:…` dienen dem Abgleich. Verwende den an der jeweiligen Karte hinterlegten Callback mit dem originalen Service-Schlüssel. Abgeholte und gesperrte Quests haben keine Klickfläche. Bei Teamquests stammen Fortschritt und Frist aus der Teamansicht. Die feste Angabe in der Demo illustriert den Platzbedarf. Die Hilfe ist eine gekürzte deutsche SMP-Fassung. Aktualisiere Zahlen, Ranggrenzen und Zusatzbelohnungen mit den konfigurierten Werten.
- Für mehr als zehn Einträge in der Rangliste die vorhandene Spielerposition und den Hinweis zum zehnten Platz im Fußbereich anzeigen. Die Übersicht zeigt in der Demo zusätzlich die Monatsplatzierung. Verwende dafür verfügbare Rangdaten oder die Beschriftung „Top 10“, falls die Position nicht vorliegt. Zusätzliche Datenbankabfragen bei jedem Neuzeichnen vermeiden.

## Battlepass

- `bp0`, `bp1` und `bp2` entsprechen Actions.tab für REWARDS, QUESTS und PREMIUM. Die Seitennavigation bindet Actions.page. Die nächste Seite entsteht aus den Daten. Im Beispiel ergeben sich für 100 Stufen 15 Seiten. Die letzte Seite zeigt die beiden restlichen Stufen und daneben die Bestandteile der letzten Premium-Belohnung. Verwende dort die tatsächliche Liste aus Cell.rewards.
- Behalte die Slot-Zustände aus BattlepassScreen bei. EMPTY bleibt leer. NO_PREMIUM öffnet Premium, auch auf höheren Stufen. READY und der Abholen-Button rufen einmal Actions.claim auf. CLAIMED und LOCKED erhalten eine reine Hinweisfläche mit leerem Callback und dem vollständigen Tooltip. Für Preise, Mengen und mehrteilige Belohnungen die echten Spielnamen und Werte verwenden. Das Beispiel zeigt die SMP-Standardbelegung. SkyPass hat eine eigene Belegung und bleibt separat.
- Die Aufgaben sind reine Anzeigen. Behalte die automatischen XP-Gutschriften und die ursprünglichen Hovertexte bei. Bewahre für englische Spieler die Texte aus dem Plugin und prüfe die Breite zusätzlich. Enthalten sind deutsche Referenzen.
- `subscribe` ruft Actions.premium auf, `buy` ruft Actions.buy auf. Für `amount` die vorhandenen Deltas −5, −1, +1 und +5 binden. Nur zulässige Schritte aktivieren. Verwende die echte Kaufgrenze, das Guthaben und den Bestätigungszustand des Spielers. Die acht Sekunden verwaltet der bestehende Servercode. Beim Mengenwechsel darf keine alte Bestätigung weitergelten.

## Technische Übergabe

- Der Rahmen belegt 360 × 288 GUI-Einheiten, bei GUI 3 also 1080 × 864 Bildpunkte. Pro Ansicht enthält `layouts/Name.tsv` alle Ebenen von hinten nach vorn einschließlich der Schattenränder. `layouts/demo` enthält weitere Testzustände. Die 17 PNGs unter refs dienen ausschließlich dem Vergleich. Im Spiel werden nur Komponenten aus assets und font benötigt.
- PNG-Koordinaten sind die linken oberen Ecken der gesamten Textur in GUI-Einheiten. Die automatischen Schattenabstände des Renderers sind in der TSV bereits berücksichtigt. Kein zweiter Schatten. Transparente Außenecken im RGBA-Format beibehalten. Die vier Goldbeschläge sind gespiegelt und vollständig.
- `Raster.tsv` enthält die Zellgrößen je Textur in physischen Pixeln und die Schritte in GUI-Einheiten. Die 243 Bilddateien ergeben 392 Zellen vor dem Abgleich mit dem vorhandenen Pack. Vorhandene identische Bilder und Schriftprovider wiederverwenden. Neue Einträge in einem freien Namensraum registrieren. Die Zeichenbelegung aus dem aktuellen Projekt übernehmen. Große Grafiken passend zu den Rasterwerten teilen, dann ohne Zwischenraum ausgeben.
- Bei Text bezeichnet y die Oberkante der Zeichenzelle. Für Aurora.place die Steighöhe aus font/metrics.tsv einmal addieren. Bei direktem auroraLabel y unverändert nutzen. Leerzeichen haben vier Einheiten Vorschub. Die Schriftfarbe multipliziert die RGB-Kanäle der Glyphen. Umlaute und Sonderzeichen vor dem Anzeigen prüfen.
- `layouts/Name-hits.tsv` verwendet gesonderte Rechtecke. Rechts und unten sind exklusiv, y und h durch 9 teilbar. Verwende das im Hauptmenü getestete Zeilenverfahren. Ein Rechteck löst genau einen Callback aus. X schließt den Dialog. Seitentasten berücksichtigen die Grenzen der aktuellen Liste.

## Prüfung mit JDK 21 oder neuer

Im entpackten Ordner zuerst `java Check.java` starten. Das setzt die Ebenen mit der gelieferten Schrift erneut zusammen und vergleicht jeden Bildpunkt der 17 Referenzen. Es prüft auch die 43 zusätzlichen Layouts auf Geometrie, Rahmen und Klickflächen. Der Kontrolltest verschiebt absichtlich das Flammensymbol um einen Pixel im Arbeitsspeicher. `java Audit.java` kontrolliert die Texturmaße und schreibt Raster.tsv. Die ausgegebenen transparenten Innenflächen sind Prüfkandidaten, etwa zwischen Bogensehne und Bogen. `java Layout.java` baut die deutschen Referenzen und TSV-Dateien neu und überschreibt diese.

Für den echten Client bei GUI 3 vollständige verlustfreie Screenshots mit identischen Testdaten aufnehmen. Im Vergleichsmodus einen freien Ausgabepfad für die Differenz wählen.

```text
java Check.java Quests client-quests.png diff-quests.png
java Check.java Battlepass client-pass.png diff-pass.png
java Check.java Premium client-premium.png diff-premium.png
```

Der Abgleich sucht die Höhe anhand der vier Beschläge, nimmt horizontale Zentrierung an und markiert Abweichungen in Magenta. Die transparenten Eckpixel zeigen die Welt und werden im Screenshotvergleich übersprungen. Optional können x, y und die RGB-Toleranz pro Kanal hinter dem Ausgabepfad stehen. Standard ist 4.

Teste GUI 2, 3, 4 und Auto bei Full HD sowie GUI 4 bei 1440p. Prüfe Klicks nach dem Scrollen, Rückkehr zur richtigen Seite, 0 und 1.234.567 Juwelen, leere Listen, lange Namen, Aufgaben vor und nach dem Abholen, aktiviertes Premium, fehlende Juwelen und den Ablauf der acht Sekunden. Erst nach Freigabe veröffentlichen.
