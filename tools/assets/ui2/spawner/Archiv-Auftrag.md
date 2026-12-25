# Kuby UI 2.0 · Spawner

## Aktueller Stand

Für den Lagerwert neben „Lager“ in der Spawnerübersicht steht `storage.icon` auf `assets/menu_gold.png`. Das ist der Originalbarren aus `/menu` in 57 × 48 Pixeln. Verwende dafür das vorhandene Hauptmenü-Symbol mit 19 × 16 GUI-Einheiten bei (229, 27). Die Goldbarren in den Drops und der Kontostand im Spawner-Shop behalten ihre bisherigen Materialzuordnungen.

Bei allen 26 Mob-Typen und vier Materialien sitzen die Köpfe in der Käfigmitte. Die beiden Seitengitter haben jetzt durchgehende Längs- und Querstreben. Die Zwischenräume sind durchsichtig. Die Positionen, Abmessungen und Klickflächen bleiben gleich.

Oben links in „Deine Spawner“ und am Mengenzähler denselben leeren Eisenkäfig verwenden. Für den Titel ist `cage_header` vorgesehen, für die Anzahl `cage_count`. Beide haben eigene kopflose Lichtatlanten. Keine Golem-Grafik hinterlegen. Die Spawner der Mob-Karten und des Lagerdetails behalten den jeweiligen Mobkopf.

Die Glut und Funken bewegen sich beidseitig mit einem leichten Zeitversatz. Die PNGs in `assets/`, die Lichtatlanten in `glut/` und den Renderer `ui/glut.js` gemeinsam aktualisieren. Die alten Atlanten und vorberechneten Bilder würden die Öffnungen verschließen. Bei `patch` den kompletten Bereich auf dem isolierten Sprite inklusive aller Alphawerte ersetzen. Erst dann über der Menükarte zeichnen. `Glut.md` beschreibt das Verfahren. Zum Prüfen in der Käfiglupe „Schachbrett“ oder „Hell“ wählen.

Die Vorschau öffnet „Deine Spawner“ mit Käfiglicht. „Ohne Glut“ zeigt dieselben Köpfe ohne warme Beleuchtung. Der Vergleich und die Dateien in `ui/before/` dienen ausschließlich der Vorschau. Die Items bleiben auf Vanilla. Die Karten, Lagerbalken, Klickflächen und drei Minenanimationen behalten ihre Positionen. Banner.md beschreibt die Anbindung der Mine.

## Aktionssymbole

Die neun großen Motive und sechs kleinen Bedienzeichen stehen einzeln in `assets/control_*.png`. `Bedienung.tsv` enthält Maße für das Pack und für die GUI. Die Positionen stehen in den Layoutdateien. Titelbilder, Spawner, Banner und Klickflächen bleiben erhalten.

- In der Übersicht stehen der Geldbeutel für „Alle verkaufen“, der Pfeil für „Menü“, der Amboss mit Hammer für „Alle aufwerten“ und der Stand mit kleinem Käfig für den Shop.
- Im Lager stehen die offene Truhe für „Einsammeln“, das grüne Fläschchen für „Erfahrung“, die Doppelpfeile für „Upgrade“, der Amethyst für „Veredeln“ und das Sieb für den Drop-Filter. Die Veredelung kostet weiterhin Juwelen. Die Aktion und ihre Währung im Tooltip beibehalten.
- Der Einzelverkauf mit Preis, die Trichterumschaltung, „Kaufen“, „An“ und „Aus“ sowie erreichte Maximalstufen bleiben reine Textschaltflächen. Für gesperrte Käufe dient das kleine Schloss als Zustandsanzeige. Die einfachen Richtungszeichen sind Navigationssymbole.
- Nur die in der jeweiligen Ansicht referenzierten PNGs verwenden. `ui/Buttonbogen.png` ist die Quelle der neun Motive. Bei Bedarf erzeugt `node ui/buttons.cjs` mit sharp alle 15 Grafiken. Den Bogen und das Werkzeug nur für die Entwicklung verwenden.

## Materialien

- Jede Ebene vom Typ **item** nennt in der Spalte asset_or_face den Vanilla-Schlüssel, etwa `minecraft:iron_ingot`. Die vorhandene Darstellung des Itemshops nutzen und das Material anhand seiner ID aus der aktiven Clientversion laden. Das Feld content identifiziert die Größe in der Offline-Vorschau. Die Namen item_*, small_* und loot_* dienen dort als Schlüssel. Das 3D-Inventarmodell für Wolle, Sand und Schädel beibehalten.
- In regulären Lagerzellen sind 17 × 17 GUI-Einheiten vorgesehen, bei sieben bis neun Materialien 11 × 11 und für große Filterplätze 29 × 29. Der Mittelpunkt jeder Grafik bleibt gleich. Die 42 Spawner-Drops verwenden in Lager und Filter durchgehend die Vanilla-Texturen aus der vorhandenen Materialzuordnung. Die Tabelle ui/Material.tsv bleibt unverändert. Die Motive control_* sind ausschließlich für die Bedienung bestimmt.
- Die beschriftete Tafel `ui/Inventar.png` dient nur der Offline-Vorschau. Sowohl die Tafel als auch Clientdateien aus dem Ressourcenpaket heraushalten. Bei Bedarf erzeugt `node ui/preview.cjs <lokale-Client-JAR>` die Tafel aus der eigenen 1.21.11-Installation. Dafür sind sharp und jszip erforderlich. Die fertige HTML funktioniert eigenständig. Bei 3D-Modellen kann die Beleuchtung im Spiel leicht von der Vorschau abweichen.

## Käfige und Bedienung

- In allen Übersichtsseiten die erste Aktionszeile durch eine einzige Schaltfläche „Alle verkaufen“ ersetzen. Das Bild btn_342_28_amber hat seinen Ursprung bei (6,208) inklusive Schatten. Die einzige aktive Fläche dafür beginnt bei (9,207) und misst 342 × 36. Sie löst nur sellAll aus. Die alten Sammelaktionen und deren Tooltipflächen entfallen in dieser Zeile. Die Einzelaktionen im Lager bleiben erhalten.
- Geldbeutel und Beschriftung als gemeinsame Gruppe zentrieren. Die Berechnung steht in Layout.Scene.overview. Der Wert steht kompakt im Kopf und exakt im Tooltip. Die Preise und Berechtigungen bleiben serverseitig. Die untere Dreierreihe bleibt bestehen.
- Alle 104 Käfiggrafiken und die zwei abgeleiteten Symbole für Titel und Zähler aus assets übernehmen. Kaefige.tsv ordnet die 26 Mob-Typen den vier Qualitäten zu. Der Renderer berechnet Schatten zwischen den Blöcken, warme Glut an beiden Seiten und Reflexionen auf dem Metall. Die Umrisse bleiben erhalten. Die Öffnungen im Inneren lassen den jeweiligen Hintergrund durchscheinen. Icons.png zeigt die Übersicht.
- Der Neuaufbau der Grafiken ist optional. Im entpackten Testordner erzeugt `java ui/SpawnerArt.java` die Modelle und die Schaltfläche in Originalauflösung. Die Datei ui/cage.png enthält die unveränderte Käfigvorlage. Die HTML ist eigenständig.


## Auftrag an Claude

Übernimm die vier Ansichten in einem eigenen Testzweig auf Basis des aktuell funktionierenden Hauptmenüs. Verwende das dort bereits im Client geprüfte Verfahren für Buttons, Schrift, Dialog und Ressourcenpaket. Bestehende Callbacks, Rechte, Sortierung, Produktions- und Zahlungslogik bleiben erhalten. Bitte vor einer Freigabe weder main noch latest oder den Live-Server ändern.

Die verbindliche Referenz ist das 360 × 288 GUI-Einheiten große Panel. Bei GUI 3 sind das 1080 × 864 Pixel. Die originalen Goldbeschläge und der Rahmen stammen aus dem erfolgreichen Hauptmenü. Die Demo zeigt Beispieldaten. Ihre Preise, Kontostände und Inventare sind keine Konfigurationsvorgabe.

## In zwei Minuten prüfen

1. ZIP entpacken und Vorschau.html lokal öffnen. Wähle im ersten Feld die Ansichten oder klicke direkt die Karten an. Trichter und Drop-Zustände bleiben pro Spawner für die Dauer der Vorschau erhalten. Käufe, Verkauf, Entnahme, Erfahrung und Upgrades zeigen die vorgesehene Aktion als Text. In den beiden künstlichen Maximaltests gibt es keine Änderung von Spielwerten.
2. Im entpackten Ordner mit einem JDK ab 21 `java Check.java` starten. Das prüft 19 deutsche Referenzzustände aus PNG-Ebenen, Schrift und TSV, die 149 Klickflächen sowie Zuordnungen für 26 Mob-Typen und 42 Materialien. Alle 104 Mob-Käfige werden auf Zuordnung, Größe und Deckkraft im Kern geprüft. Eine absichtliche Verschiebung des Lagersymbols um einen Bildpunkt muss erkannt werden.
3. `Layout.java` enthält den ausführbaren Layoutcode mit isolierten Testdaten für die vier Ansichten. `java Layout.java` schreibt die Dateien in layouts und refs neu. Zum Testen auf einer Kopie arbeiten und die gelieferten Vergleichsbilder unverändert aufbewahren. `Check.java` allein ist lesend. Die Browserdemo ist eigenständig und verwendet eingebettete Daten. Für den vollständigen Neuaufbau im entpackten Testordner Layout.java und Demo.java gemeinsam kompilieren, dann Layout und Demo starten. Demo schreibt die übrigen Zustände nach ../sim. Danach `node ui/pages.cjs` und `node ui/build.cjs Vorschau.html` ausführen.

Das Bild refs/Golemvergleich.png und die zugehörigen TSVs sind ein separater Vergleich mit der Vorlage. Alle sechs Karten beziehen ihre Werte aus derselben Methode wie die gemischte Übersicht. Der Vergleich nutzt fiktive Stapel für sieben Seiten und dient allein der Bildprüfung. Die klickbare Demo startet mit sieben unterschiedlichen Spawnern auf zwei Seiten.

## Anbindung

Der abgeglichene Projektstand liegt in de.kuby.kubyplugins.spawner. Bei Abweichungen zur neueren Version im Zweig sind die echten View-Daten, Spielerrechte, Texte und Aktionen maßgeblich. Dieses Designpaket enthält Bausteine und Layoutlogik für die Integration. Es ist kein Plugin und installiert nichts.

| SpawnerScreen | Layout.Scene | Inhalt | Aktion |
| --- | --- | --- | --- |
| overview(OverviewView) | overview | 6 Karten, 2 Spalten und 3 Reihen | rows[i].open, sellAll, back, upgradeAll, shop |
| shop(ShopView) | shop | 8 Angebote, 2 Spalten und 4 Reihen | offers[i].buy bei ok, back |
| canvas(View) | detail | Lager, XP, bis zu 9 Materialien | stock[i].take, collect, sell, xp, doUpgrade, doRefine, all, filter, toggleHopper |
| filter(FilterView) | filter | Eine Zeile pro zwei Materialien | items[i].toggle, back |

- Übersichts- und Shopseite aus Canvas.Paging und der aktuellen Liste bestimmen. Index ab 0, Anzeige ab 1. `first = page * per`. Leere Listen und verkürzte letzte Seite auf gültige Indizes begrenzen. Den Index beim Zurückkehren wie bisher erhalten. Es gibt je Liste genau eine wiederverwendbare Vorlage.
- Die Karten in der Übersicht beginnen bei x = 13 oder 182 und y = 54 + 45 × Reihe. Ihre aktive Fläche misst 165 × 45. Im Shop bleiben x = 9 oder 182 und 169 × 45 erhalten. Ein Klick löst die Aktion genau einmal aus. Das kleine Kaufen-Feld ist Bestandteil der Angebotskarte. Der Kauf umfasst einen Spawner. Bei fehlendem Guthaben gesperrte Karte mit Schloss und rotem Preis zeichnen. Es gibt dann keine Kaufaktion. Den vollständigen Drop-Text ggf. per Hover erhalten. Der echte Server prüft weiterhin den Vorgang.
- Die Übersicht zeigt oben rechts die Summe der Spawner aus allen Stapeln neben einem kleinen Käfig und darunter den kompakten Lagerwert neben einem Barren. Den exakten Lagerwert im Tooltip für „Alle verkaufen“ und die Platzangaben in den Tooltips der Karten, des Shops und der Aufwertungsaktion erhalten. Die Platzangabe zählt Blöcke. Der Shop zeigt dort das aktuelle Guthaben neben dem Goldbarren. Keine zusätzlichen Guthabenwerte erfinden. Der Währungsbetrag im Shop und der Lagerwert enden rechts bei x = 321. Oben rechts liegt der Schließen-Button mit Trefferfläche (326,18,20,18). Die externe Dialogschaltfläche und den Scrollbalken dem vorhandenen Clientaufbau überlassen.
- Die Übersicht verwendet kurze Mob-Namen und das Veredelungspräfix. Den ganzen Servernamen und den Ort in den Tooltip übernehmen. Alle sechs Karten verwenden row_box. Die Käfige haben je nach Grundstufe, Silber, Gold oder Diamant ein anderes Metall. Bei langen Bezeichnungen zuerst die Schrift verkleinern, den Multiplikator und die Stufe reservieren, dann bei Bedarf mit Ellipse kürzen. Zahlen, Preise und Positionen vollständig im Hover verfügbar halten. Im Shop die ausgeschriebenen Drop-Namen aus Offer.desc verwenden und die kompakten deutschen Formen in shortDrops bei Bedarf übernehmen.
- Für Mob-Grafiken am besten EntityType und Quality explizit durch die Views weitergeben, sofern nur die alte Sprite-Referenz vorliegt. In Zuordnung.tsv steht pro EntityType und Material das passende Asset. Kaefige.tsv ordnet jedem Typ seine vier fertigen RGBA-Sprites (117 × 117 px) in derselben Reihenfolge wie Layout.quality zu. Verwende jeweils eine einzige dieser Grafiken in der Übersicht und im Lagerkopf. Im Shop ist die Grundstufe dargestellt. Die Einzelmodelle mob_* sind optionale Ansichten ohne Käfig. Im Filter sind weiterhin die ursprünglichen Drops zu sehen. Für neue Typen ohne Grafik auf das vorhandene Sprite oder Material-Icon zurückfallen. Der Silberfisch bleibt im Standardsortiment ohne Kaufangebot und ohne Item-Drops. Englische Texte über die bestehende Übersetzung lösen. Für die festen Überschriften gibt es die Titelhälften liste, shop, lager und filter sowie storage und filteren.
- In der Einzelansicht bei 1 bis 4 Materialien zwei Spalten, bei 5 bis 9 drei Spalten verwenden. Ab 7 Einträgen die dichte Ansicht nutzen. Die Sortierung und Begrenzung auf 9 liefert das bestehende View. Jeder Bestand hat eine eigene take-Aktion. Der Lagerwert beim Verkaufen, die XP-Direktauszahlung, der Besitzer, die Rate und der Qualitätshinweis kommen aus dem View. Bei upgrade < 0 bzw. refineTo == null den jeweiligen Button deaktivieren. Die Anzeige am Juwel bezeichnet die Veredelungskosten für den Stapel.
- Die Filteransicht verarbeitet 0 bis 10 Einträge in zwei Spalten. Die Standarddefinitionen liefern maximal fünf Drop-Arten pro Mob. Bei einer Servererweiterung mit mehr als zehn Materialien den vorhandenen Pager ergänzen. Ausgeschaltete Drops betreffen die weitere Produktion. Trichterstatus im Filter anzeigen und in der Einzelansicht umschalten. ESC soll wie im aktuellen Projekt zum vorherigen Menü führen. Den nötigen Hover-Präfix „Zurück“ erhalten.
- Prüfe bei langen Lokalisierungen, unbekannten Materialien oder Sonderzeichen den vorhandenen Fallback im Projekt. Die Demo nutzt den deutschen Aurora-Zeichensatz und feste Testtexte.

## Grafik und Koordinaten

- Pro Ansicht enthält `layouts/Name.tsv` alle Ebenen von hinten nach vorn. Maße x, y, w und h sind GUI-Einheiten inklusive transparenter Außenränder. PNGs liegen in assets. Schattierung und Licht sind bereits enthalten. Über die PNGs keinen zusätzlichen Minecraft-Schlagschatten legen.
- `layouts/Name-hits.tsv` enthält die unabhängigen Klickflächen. Rechts und unten exklusiv. y und h sind Vielfache von 9. Je 9 Einheiten eine Zeile des bestehenden Hit-Verfahrens verwenden und je Rechteck eine Aktion registrieren. Die Text- und Bildebenen alleine bilden keine Hitbox. Die Namen in action bezeichnen Bindungen an vorhandene Callbacks.
- Raster.tsv gibt pro Sprite einen möglichen Schnitt in ganze GUI-Einheiten an. `rahmen` nutzt 6 × 8 Zellen zu 180 × 108 physischen Pixeln. Die langen Balken nutzen drei Teile zu 225 × 18 Pixeln. Die Kanten im Alphakanal bewahren. Bereits vorhandene, identische Assets und Schriftprovider wiederverwenden. Neue Sprites im eigenen Namensraum registrieren, freie Codepoints vorher im Zielpack ermitteln und den tatsächlichen Vorschub jeder Zelle ausgleichen.
- Die neue Übersicht nutzt Scene.spawnerBar mit track (112 × 9), Füllung ab (2,2) mit 108 Einheiten Nutzbreite aus load_0_* bzw. load_1_* und rechtsbündigen Prozenten. Leere Lager ohne Prozenttext anzeigen. Ab mehr als 80 % erhält der Text einen dunklen Hintergrund. Die Übersicht zeigt beide Seitenpfeile, deaktivierte Pfeile haben keine Klickfläche. Die vier Aktionsbuttons liegen bei y = 207 und 243 mit je 36 Einheiten Klickhöhe.
- Die Füllbalken der Einzelansicht mit dem Hintergrund rail_225 zeichnen. Einen GUI-Punkt innerhalb der Schiene beginnen. Die Füllung aus Zweierpotenzen der Breiten 1 bis 128 zusammensetzen. Beispiele und Rundung stehen in Scene.meter. Cyan steht für das Lager, Gold für voll, Grün für XP.
- Text-y in der TSV bezeichnet die Oberkante der Zeichenzelle. Für Aurora.place die Steighöhe aus font/metrics.tsv einmal addieren. Bei direktem auroraLabel y unverändert nutzen. Die Schriftfarbe multipliziert kanalweise das RGB der Glyphen. Leerzeichen haben 4 GUI-Einheiten Vorschub.
- Die Bilder unter refs dienen nur zum Abgleich. Pack, Login und Welt brauchen weder die Vollbilder noch HTML, Java-Prüfwerkzeuge oder den Übersichtsprint der Icons.

## Clientprüfung nach dem Einbau

Bei GUI 3 mit identischen deutschen Testdaten und vollständig sichtbarem Panel je ein unkomprimiertes PNG aufnehmen. Der Mauszeiger liegt außerhalb des Panels. Beispiele im entpackten Ordner ausführen.

```text
java Check.java Uebersicht client.png diff.png
java Check.java Shop shop.png diff-shop.png
java Check.java Details lager.png diff-lager.png
java Check.java Filter filter.png diff-filter.png
```

Der zweite Dateiname ist jeweils das Screenshot-PNG, der dritte ein neuer Ausgabepfad. Das Werkzeug sucht die Höhe mittels Eckbeschlägen und nimmt horizontale Zentrierung an. Optional x, y und RGB-Toleranz hinter dem Ausgabepfad angeben. Standardwert 4 pro Kanal. Transparente Außenecken zeigen die Welt und werden beim Screenshotvergleich ausgelassen. Abweichungen erscheinen in Magenta.

Außerdem GUI 2, 4 und Auto bei Full HD sowie GUI 4 bei 1440p testen. Bei zu kleiner Dialoghöhe bis zu den unteren Aktionen scrollen und Klicks nach dem Scrollen prüfen. Für den Wechsel zwischen 6 und 7 Spawnern bzw. 8 und 9 Angeboten, sehr lange Namen, volle Lager, Höchststufe, Filter ohne Items, fehlendes Geld, Trichterwechsel und Zurück per ESC echte Mausklicks im Testclient prüfen. Erst ein solcher Clientlauf bestätigt das Verhalten in Minecraft.
