# Kuby UI 2.0 · PvP V2 mit persönlichem Rang und Rangliste

Dieses Paket enthält die Gestaltung, einen Java-Referenzrenderer und eine lokale Klickdemo. Die Einbindung in Minecraft steht noch aus. Bitte auf einem Testzweig mit dem vorhandenen UI-2.0-Code von Hauptmenü und Spawner umsetzen. Keine älteren Pack- oder Plugin-Versionen übernehmen.

## Einstieg

- ZIP vollständig entpacken und Vorschau.html im Browser öffnen. Startansicht ist Mein Rang mit Platin und 965 Trophäen. Die drei Reiter im Rahmen und die Wappen sind in der Vorschau anklickbar. Oben lassen sich die Beispieldaten wechseln. Ein Klick auf eine freie Gegnerkarte zeigt eine simulierte Anfrage. Serveraktionen, Verwaltung und Kämpfe laufen nur im Spiel.
- In KubySMP bei `de.kuby.kubysmp.gui.SmpScreens` an `duels(Duels v)`, `tournament(Tournament v)` und `trophies(Trophies v)` ansetzen. Die bisherige Ansicht ohne geladenes Pack erhalten. Bestehende Berechtigungen und serverseitige Aktionen weiterverwenden.
- `Layout.java` erzeugt die Beispiele mit Java 21. Alle Beträge, Namen, Verfügbarkeiten und Listen im Renderer sind Testwerte. Die PNGs in refs sind Vergleichsbilder. Im Plugin jede Ansicht aus den einzelnen Ebenen und aktuellen Daten zusammensetzen.
- `layouts/<Ansicht>.tsv` gibt die Zeichenreihenfolge und die fertigen Positionen in GUI-Einheiten an. `layouts/<Ansicht>-hits.tsv` liefert die davon unabhängigen Klickflächen. Jede Aktion ist ein symbolischer Verweis auf den zuständigen Callback. Niemals einen Befehl aus den sichtbaren Beschriftungen bauen.

## Maße und Texturen

360 × 288 GUI-Einheiten entsprechen 1080 × 864 Pixeln bei GUI 3. Ursprung links oben. Die Bilder aus assets in Originalauflösung einbinden. Vorhandene identische Texturen und Schriftzeichen wiederverwenden. Neue Ressourcen mit freien Zeichenplätzen registrieren und größere Texturen nach dem Verfahren des vorhandenen Packs aufteilen. Schatten und Transparenz an den vier Ecken erhalten.

- Bei den TSV-Koordinaten ist der Außenabstand der Schaltflächen und Karten schon berücksichtigt. Im Java-Renderer zieht sprite dafür drei Einheiten ab. Diesen Abzug nie doppelt anwenden. Klickflächen liegen vertikal im 9er-Raster, auch am X bei x 326, y 18, Breite 20, Höhe 18.
- Gold bei (229, 11) und Juwelen bei (232, 30) bleiben an ihrem Platz. Werte rechtsbündig an x 321 aus den bestehenden Kontodaten. Dafür gegebenenfalls das Ansichtsmodell um die beiden echten Salden ergänzen.
- Die Banner bei Duellen und Turnier bestehen aus drei 116 Einheiten breiten Teilen bei x 6, 122 und 238 ab y 51. Keine Dehnung. Dynamischen Text separat um x 180 zentrieren. Die Schriftmetriken in font gehören zu den acht Atlanten. TSV-Textpositionen bezeichnen die Oberkante der Zeichenzelle, im Renderer rechnet label mit dem jeweiligen Aufstieg. Lange Namen mit der passenden schmaleren Schrift setzen und bei Bedarf kürzen. Im Hover den vollen Namen zeigen.
- Die 16 Köpfe in zwei Größen sind Beispiele. Für das Spiel wenn verfügbar echte Spielerköpfe verwenden oder einen Ersatzkopf stabil pro UUID wählen. Die großen Wappen wappen0 bis wappen5 sind Reserven in hoher Auflösung. Die Liga-Karten nutzen liga0 bis liga5.

## Daten und Klicks

**Duelle** · 3 Spalten × 5 Reihen. `DUEL_PER = 15` und die vorhandene Seitennavigation behalten. Aktive Anfrage aus `v.challenger()` mit `v.accept()` verbinden. Pro freiem Spieler den Callback `Fighter.challenge()` der richtigen Person verwenden. Belegte Karten bleiben inaktiv. Die Auswahl fordert ohne Einsatz heraus. Für Duelle mit Einsatz bleibt der bisherige Befehl `/duell <Spieler> <Betrag>`. Bei leerer Liste den Hinweis aus Allein anzeigen.

**Turnier** · 3 Spalten × 4 Reihen. `CUP_PER = 12`. Teilnehmer aus `v.entrants()` übernehmen. Auf der zweiten Seite den Indexversatz berücksichtigen. Zustand, Farbe, Preis und Trophäen je Sieg aus `v.state()`, `v.stateColor()`, `v.reward()` und `v.trophiesPerWin()` beziehen. Während der Anmeldung je nach `v.joined()` den passenden Knopf mit `v.toggle()` anbieten. Verwaltung nur bei vorhandenem `v.admin()`. Bei beiden Listen sind die Seitennummern in paging ab null gezählt.

## Drei Reiter im Trophäenmenü

Duelle und Turnier bleiben unverändert. Die bisherige Trophäenansicht wird durch drei Seiten mit demselben Kopf ersetzt. Jeder Wechsel zeichnet den Dialog im gleichen 360er-Raster neu. Das Konto oben rechts bleibt fixiert.

**Mein Rang** ist der Einstieg über Trophäen. Die Beispielansicht `T30R` zeigt Platin. Das große Wappen ist der aktuelle Rang. Die beiden Nachbarwappen öffnen die jeweilige Belohnung über `inspect[i]`. Am Anfang oder Ende der sechs Ligen bleibt die fehlende Seite frei. Die Halle ab (6, 74) ist in drei Spalten und zwei Reihen unterteilt. Die Teilbilder direkt nach TSV zusammenfügen. Pro Rang sind zwei Hälften des zentralen Wappens mit Licht enthalten. Die Zahl unter dem Wappen zeigt alle Trophäen. Balkenfüllung aus `v.progress()` zwischen aktueller und nächster Schwelle berechnen. Champion zeigt die Höchststufe.

**Belohnungen** zeigt sechs Karten in einer Zeile, aufsteigend von links nach rechts. `T30B3` zeigt die Belohnung für Platin. Beim Öffnen über den Reiter zunächst die eigene Liga auswählen. Eine Karte setzt nur die Auswahl. Eine Auszahlung braucht einen eigenen Klick auf Abholen. Im Spiel kann auch eine frühere Liga noch abholbar sein. Immer für jeden Rang den echten Zustand aus dem Modell übernehmen. Die Beispieldaten gehen von bereits abgeholten Vorstufen aus. Die aktuelle Liga und den Abholstatus unabhängig voneinander anzeigen. Nur mit vorhandenem `Rung.claim()` einen Klick registrieren. Die bestehende Beschränkung auf SMP erhalten. Nach erfolgreicher Abholung die aktuellen Daten neu laden. Bei Champion entfällt der Fortschritt zur nächsten Liga. Reale Werte aus den Rungs, dem Liga-Modell und `v.progress()` verwenden.

| Liga | Ab Trophäen | Geld | Juwelen |
| --- | ---: | ---: | ---: |
| Bronze | 0 | 0 | 0 |
| Silber | 100 | 1.000 | 0 |
| Gold | 300 | 2.500 | 5 |
| Platin | 700 | 5.000 | 15 |
| Diamant | 1.300 | 10.000 | 40 |
| Champion | 1.800 | 20.000 | 60 |

Bronze übernimmt die Nullbeträge aus League. Die Demo zeigt den Wechsel zu „abgeholt“ ohne Kontoveränderung. Maßgeblich bleibt die serverseitige Freigabe. Die Vorschau simuliert einzelne Zustände und speichert keinen Fortschritt.

**Rangliste** zeigt die zehn Spieler mit den meisten Trophäen und die eigene Platzierung. `T30L` ist die gefüllte Vorlage. Platz 1 steht erhöht in der Mitte, Platz 2 links, Platz 3 rechts. Namen, Werte und Platznummern bleiben unabhängig von der Kulisse. Die Bildteile beginnen bei (6, 73). Bei fehlenden Spielern „Noch frei“ auf dem Podest bzw. einen Strich in den Zeilen setzen. In den sieben Zeilen folgen die Plätze 4 bis 7 links und 8 bis 10 rechts. Die goldene Zeile unten rechts zeigt die eigene Position auch außerhalb der Top 10. Bei fehlendem Eintrag „Noch kein Platz“ verwenden. Bei extrem langen Zahlen entfällt das kleine Symbol auf den seitlichen Sockeln, der Zahlenwert bleibt vollständig.

Für `/ranking` gibt es im Core schon `TopListScreen.trophies(Player)` und `StatsService.topTrophies(int)`. Die bisherige Abfrage mit 10 Einträgen reicht für die eigene Position außerhalb der Top 10 nicht aus. Beim Öffnen den sortierten Stand einmal vollständig lesen. Beide Ansichten sollten dieselbe Reihenfolge und Datenquelle verwenden. Die Top 10 und die eigene Position aus derselben Liste bestimmen. Bei Gleichstand die vorhandene Reihenfolge übernehmen. Das Beispiel `TrophyBoard.java` ist ein unabhängiger Helfer, den Paketnamen beim Einbau ergänzen. Namensauflösung nur für die ersten zehn Spieler über die vorhandene Funktion. Der folgende Aufruf passt zur aktuell vorliegenden Implementierung, die die Liste bereits vollständig sortiert.

```java
var all = plugin.stats().topTrophies(Integer.MAX_VALUE).stream()
    .map(e -> new TrophyBoard.Score(e.getKey(), e.getValue().trophies))
    .toList();
var view = TrophyBoard.fromSorted(all, p.getUniqueId(), TopListScreen::name);
```

Der Reiter öffnet die Trophäenrangliste. Beim direkten Aufruf von `/ranking` die Rangliste als Einstiegsreiter verwenden, wenn das SMP-Menü verfügbar ist. Den Rückweg zwischen Core und SMP über die vorhandene Menüregistrierung lösen. Keine neue zyklische Abhängigkeit einführen. `/baltop` unverändert lassen.

## Beispiele und Prüfung

Der Name `T30B3` setzt sich aus T, Ligaindex 3, Abholstatus 0, Belohnungen B und ausgewähltem Ligaindex 3 zusammen. 0 bedeutet offen, 1 bedeutet abgeholt. R steht für den persönlichen Rang, L für die Rangliste. Test1 ist leer, Test2 hat zwei Spieler, Test3 verwendet sehr lange Namen und Zahlen. Die Dateien in layouts decken alle 113 Varianten ab. Die ZIP enthält eine Auswahl fertiger Referenzbilder. Mit `java Layout.java` lassen sich alle Varianten lokal erzeugen.

## Prüfung vor der Freigabe

Im entpackten Ordner mit JDK 21 oder neuer ausführen.

```sh
java Check.java
java TrophyBoard.java
```

Der Selbsttest prüft die gespeicherten Referenzen und Klickflächen. Zum Neuerzeugen der Referenzen und Tabellen in einer Arbeitskopie `java Layout.java` ausführen. Für einen Screenshot mit denselben Beispieldaten bei GUI 3 funktioniert der Vergleich so.

```sh
java Check.java T30L client.png diff.png
```

Der Vergleich sucht das horizontal zentrierte, vollständig sichtbare Panel. Optional x und y des Ursprungs und danach die Farbtoleranz angeben. Der Standardwert ist 4. Für die Differenzgrafik einen freien Dateinamen wählen. Abweichungen sind magenta markiert. Geänderte Kontostände und Köpfe zählen ebenfalls als Unterschiede.

Im Client zusätzlich GUI 2, 3, 4 und Auto prüfen. Bei knapper Höhe bis an beide Enden scrollen und Klicks nach dem Scrollen testen. Ausprobieren mit leerer Liste, Seitenwechsel, langen Namen, belegten Gegnern, abgelaufenen Anfragen, Turnier ohne Adminrechte sowie Abholung vor und nach einem erneuten Öffnen. Keine doppelte Auszahlung zulassen. Abschließend den bisherigen Dialog-Selbsttest laufen lassen.
