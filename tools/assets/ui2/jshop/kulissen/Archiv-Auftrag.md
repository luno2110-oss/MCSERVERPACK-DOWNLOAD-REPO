# Kuby · Juwelenshop

## Animierte Banner im Juwelenshop

Dieser Stand enthält die drei Spielmodi. Er erweitert die Grafik und lässt die vorhandenen Preise, Freigaben, Größen und Trefferflächen bestehen. Die Darstellung ist eine Referenz für den Einbau in Kuby. Sie ist kein Server-Plugin.

### Vorschau prüfen

Im entpackten Paket Vorschau.html im Browser öffnen. Über „Spielmodus“ und „Ansicht“ das Motiv auswählen. Die Bannerlupe vergrößert den tatsächlichen Ausschnitt. Ein Klick auf das Bild oder Escape führt zurück. „Animationen“ schaltet Umgebungslicht und Effekte gemeinsam aus. Die Einstellung zur Bewegungsreduktion des Geräts wird beim Öffnen beachtet.

| Szene | Aufruf | Sichtkontrolle |
|---|---|---|
| Schatzkammer | SMP oder Survival → Übersicht | Rote Säume bewegen sich, beide Flammen sitzen auf den Haltern. An der Krone und der Kette verlöschen die Lichtpunkte zwischen den Impulsen. |
| Winterburg | Skyblock → Übersicht | Die blauen Fahnen sind oben fixiert, eine Sternschnuppe zieht durch den Himmel. Die Krone bleibt davor. |
| Farmpass | Survival → Farmpass | Gleiche Burg, flacherer Ausschnitt. Monatsbetrag und Status stehen still. |
| Kristallmine | Alle Modi → Juwelen kaufen | Pendelnde Lampen, wandernde Reflexe und Wassertropfen. Die Lore folgt einmal pro 16 Sekunden der Schiene rechts. |
| Weitere Motive | Schlüssel, Ränge, Verschenken, Battlepass im Shop | Je nach Ausschnitt sind Schnee, Eiskanten, Feuerschein und rote Stoffe sichtbar. |

Im Einzel-HTML sind die Direkteinstiege #schatz, #burg, #farm, #mine, #pass, #frost und #sakura verfügbar. Die Lupe und die Auswahlleisten sind Werkzeuge für die Vorschau.

### Ebenen und Timing

1. In jedem Layout mit einem mural die zugehörige Textur aus banners.json verwenden. Die 16-Sekunden-Schleife läuft mit t in Sekunden seit dem Öffnen der Seite. Das Bild bei Sekunde 16 ist wieder Bild 0. Bei Neuzeichnung derselben Seite den Zeitursprung beibehalten. Beim Schließen oder im Hintergrund pausieren. Während der Kaufbestätigung und in der Quittung bleibt die Kulisse still.
2. ui/scenery.js zeichnet die freigestellten Stoffe, die Flammen direkt am Schalenrand und die beweglichen Motivteile. Das Motiv ersetzt den ursprünglichen Hintergrund in genau seinem Rechteck. Die alte Fackelspur wurde aus den Plänen und dem Atlasverzeichnis entfernt. Den früheren Feuereffekt nicht zusätzlich zeichnen. Die sechs programmierten Schatzsterne bleiben in der separaten Effektspur.
3. Vom Motiv zuerst die volle Leinwand zeichnen. Danach wie in ui/elements.js proportional mit cover einpassen, horizontal zentrieren, den vertikalen anchor des Layouts anwenden und an den acht Kanten abschneiden. Bei 3× ist der Maßstab max(3w/Bildbreite, 3h/Bildhöhe). Das Motiv mit #06102b und der deckenden Stärke dim aus dem Layout abdunkeln. Die kleinere Ansicht im Farmpass darf nicht gestaucht werden.
4. Texte, Preise, Symbol, Tickets, Truhen, Podestbeschriftung, Rahmen und Klickflächen bleiben an der bisherigen Stelle. Im Browser wird der Vordergrund einmal separat gezeichnet und danach über jedem Hintergrundbild verwendet. Die Effekte zu den Artikeln liegen zuoberst. Für den Shop-Pass werden zwei eigenständige Ausschnitte nebeneinander verwendet. Die drei HTML-Leinwände sind keine Vorgabe für die Client-Technik.
5. Die WebP-Dateien sind statische Layoutreferenzen. Für die kompakte ZIP sind die Ansichten unter views als Near-Lossless-WebP gespeichert. Für den pixelgenauen Vergleich die HTML mit abgeschalteter Bewegung öffnen. Alle 307 originalen PNG-Ressourcen in ui/assets sind unverändert. Für den Bewegungsverlauf sind ui/scenery.js und die Zeitachse in banners.json maßgeblich. Keine Serverbefehle in Bildfrequenz senden. Die tatsächliche Bildrate beim Einbau hängt vom Client und der Pack-Technik ab. Klicks, GUI-Skalierung und Leistung im Spiel gesondert testen.

### Bildfolgen für den Pack-Bau

Die Laufzeit zeichnet den Hintergrund direkt aus den unveränderten PNGs. Für einen Offline-Export sind Node.js, Playwright und Chromium bzw. unter Windows alternativ Edge erforderlich. Im entpackten Ordner erzeugt `node banner-export.cjs all 60 2` zwei Prüfphasen je Motiv. `node banner-export.cjs treasury 60` gibt die volle Schatzkammer in 960 Einzelbildern unter export aus. Weitere Kennungen sind castle, mine, ruby und frost. Der optionale letzte Parameter begrenzt die Bildanzahl für Proben. Jede Serie hat eine timing.json.

Die PNGs enthalten nur das Motiv in Originalgröße. Die Texte und Produkte kommen erst im Layout dazu. Für das tatsächliche Pack nur die benötigten Ausschnitte und Änderungen zwischen den Bildern übernehmen. Nicht alle Vollbilder in eine einzige Atlastextur setzen. Ein kompletter Export aller Motive kann mehrere GB belegen.


## Änderungen für die Integration

- Im SMP wechselt die rechte Karte im Battlepass-Shop zum einmaligen Upgrade für 1.450 Juwelen, wenn der Empfänger nur Premium besitzt. Die linke Karte zeigt dann die aktuelle Saisonstufe. Als Schnelltest oben „VIP + Premium“ und „Battlepass“ wählen. Die Übergabe enthält auch die Referenzen `states/SMP-Upgrade.webp` und `states/SMP-Upgrade-erhalten.webp` mit zugehörigen JSON-Dateien.
- Im Banner der Übersicht von SMP und Survival das bisherige Bild gegen `ui/assets/treasury.png` austauschen. In der vorgefertigten Fassung entsprechend `motifs/schatzkammer.png` aktualisieren. Nur eine der beiden Grundlagen verwenden. Bei beiden wurden die sechs eingemalten Sterne links und rechts entfernt. Frühere Textur- und Effektkopien im Pack ersetzen.
- Die sechs neuen Sterne sind im transparenten Atlas `effects/schatzstern.png`. Die neue Datei `effects/cues.json` ersetzt auch die alten Zeitpunkte an den Rändern. Keine zusätzliche alte Funkelspur auf diese Stellen legen.

## Vorschau

Das Archiv komplett entpacken und `Vorschau.html` öffnen. Sie lädt die Grafiken aus `ui/assets`. Wer eine eigenständige HTML-Datei braucht, führt im Ordner `ui` mit Node.js den Befehl `node build.cjs` aus und öffnet die erzeugte `Kuby-Juwelenshop.html`. Beide Varianten funktionieren offline. Die Auswahl über dem Spielmenü und die Leiste darunter sind Testhilfen. Alle Käufe sind simuliert.

## Kosmetik-Key und Mengenrabatte

Die Vorschau öffnet die Übersicht. Unter „Schlüssel“ die rosa Kachel auswählen oder mit dem URL-Fragment `#sakura` direkt zum Kosmetik-Key springen.

### Rabatte bei den Schlüsseln

| Gewählte Menge | Mengenrabatt | Beispielpreis für Kosmetik | Ersparnis in Juwelen |
|---|---|---|---|
| 1 | 0 % | 180 | 0 |
| 3 | 3 % | 524 | 16 |
| 5 | 5 % | 855 | 45 |
| 10 | 10 % | 1.620 | 180 |
| 25 | 15 % | 3.825 | 675 |

- Die Staffel gilt auf der Schlüsselseite in SMP, Survival und Skyblock. Jede Schaltfläche zeigt Anzahl und reguläre Stufe. Die aktive Auswahl hat einen blauen Rand. Die Zeile unter Preis und Kaufknopf zeigt den Ausgangspreis und die tatsächliche Ersparnis. Verdrängt eine bessere Preisaktion die Staffel, erscheinen die kleineren Prozentsätze durchgestrichen.
- Es zählt die bestellte Menge eines Artikels pro Kauf. Bei einem vorgepackten Artikel ist die Einheit ein Paket, bei einem einzelnen Schlüssel ein Schlüssel. Im Bild links steht die tatsächliche Schlüsselzahl einschließlich Extras. Ein 5er-Paket in fünf Exemplaren liefert 25 Schlüssel und nutzt den 5er-Rabatt. Auch beim Insel-Paket beide Sorten mit der gekauften Paketmenge multiplizieren. Die eigenständige Kategorie „Vorteilspakete“ bleibt unverändert.
- Pro Kauf gilt die höchste erreichte Stufe. Zwischen dieser Stufe und einer laufenden Preisaktion gewinnt der höhere Prozentsatz. Die Prozentsätze werden nie addiert oder nacheinander angewendet. Zusatzinhalt erhöht die Menge der gelieferten Schlüssel und zählt für die Rabattstufe nicht mit.
- Für Anzeige und Kauf zuerst den Basispreis mit der bestellten Anzahl multiplizieren. Den Endpreis mit dem angewendeten Prozentsatz einmal kaufmännisch auf volle Juwelen runden. Im Servercode den Wertebereich berücksichtigen. Für positive ganzzahlige Werte gilt `max(1, floor((Basisgesamtpreis × (100 − Prozent) + 50) / 100))`. Die Differenz zum Basisgesamtpreis ist die Ersparnis. Mit einer 20-%-Preisaktion kosten 25 Kosmetik-Keys 3.600 Juwelen. Die Ersparnis beträgt 900.
- `ui/offers.js` enthält `quantityTiers`, `tierPercent` und die gemeinsame Berechnung. Die fünf Mengen werden in `ui/goods.js` vorgegeben. `ui/shop.js` enthält die Darstellung in `rack` und `keySizes`. Das Layoutdetail `quantity` beschreibt Eingabe, angewandte Stufe und Endpreis. `Angebote.json` enthält alle 195 Prüffälle aus 13 Schlüsselangeboten, fünf Mengen und drei Varianten.
- In der eingesehenen Fassung von `JewelShopScreen` enthält `AMOUNTS` bisher 1, 5, 10 und 25. Auch 3 zulassen und fünf Klickflächen anhand des aktuellen Layouts setzen. Je Modus die Menge serverseitig validieren. Die Vorschau ergänzt die fehlenden Mengen auch bei den bisherigen Einzelangeboten auf Skyblock und bei Survival-Paketen. Geschenke, Doppelklick, Angebotswechsel sowie Zahlung und Gutschrift auf identische Mengen prüfen. Beim Wechsel der Menge oder Aktion die bisherige Bestätigung verwerfen. Grundpreis, aktive Aktion, Guthaben und Berechtigung vor der Buchung neu prüfen.

### Blütenebene

Die reine Schlüsselgrafik `ui/assets/keycos.png` bleibt erhalten. Die Rahmenstücke `sakura_oben.png` und `sakura_unten.png` sitzen oben links und unten rechts in der kleinen SMP-Kachel und in der vergrößerten Ansicht. Die grafische Referenz samt Geometrie, Klickflächen und Effektpositionen steht unter `states/SMP-Kosmetik-25.webp` und `states/SMP-Kosmetik-25.json`.

Die Schleife `sakurawind` löst in 5,4 Sekunden einzelne Blätter am oberen Zweig ab. `bluetenflug` zeigt alle 9 Sekunden die Bewegung einer Blüte und eines Blatts am unteren Zweig. Beide Instanzen greifen auf dieselben zwei transparenten Atlanten zu. Größe und Zeitversatz stehen in den Plänen. Bei Mengenwechsel den Zeitursprung beibehalten, damit die Blätter ihre Bahn fortsetzen. Die große Bewegung nur beim ausgewählten Kosmetik-Key zeichnen. Bei Bestätigung, Quittung oder deaktivierter Bewegung pausieren. Die Blütenzweige bleiben auch im ruhenden Zustand sichtbar.


## Battlepass und Angebote

Die SMP-Seite „Battlepass“ hat zwei Karten. Die rechte bietet je nach Besitz den Direktkauf oder das Upgrade an. Die Basispreise und der Umfang von 25 Stufen sind festgelegt. Alle Aktionswerte sind einstellbare Vorschläge für die Demo. Kein automatischer Aktionsstart.

| Produkt | Standard | Mehr Inhalt | 20 % Rabatt |
|---|---|---|---|
| Premium | 1.000 Juwelen | 1.000 Juwelen mit 5 zusätzlichen Stufen | 800 Juwelen |
| Premium + | 2.200 Juwelen mit 25 zusätzlichen Stufen | 2.200 Juwelen mit 30 zusätzlichen Stufen insgesamt | 1.760 Juwelen mit 25 zusätzlichen Stufen |
| Upgrade bei vorhandenem Premium | 1.450 Juwelen für weitere 25 Stufen | 1.450 Juwelen für 30 Stufen insgesamt | 1.160 Juwelen für 25 Stufen |

### Kaufzustand je Empfänger und Saison

| Besitz | Linke Karte | Rechte Karte |
|---|---|---|
| Kein Pass | Premium kaufen | Premium und 25 Stufen gemeinsam kaufen |
| Nur Premium | Aktiv, mit aktueller Stufe | 25 Stufen hinzubuchen |
| Premium + | Aktiv | Paket erhalten, kein weiterer Kauf |

1. Den Premium-Status und den Bezug des Stufenpakets getrennt je Empfänger und Saison speichern. In der Vorschau heißen diese Werte `pass` und `passPlus`. Der Besitz hängt weder vom erreichten Level noch von normalen Stufenkäufen ab. Bei bisherigen Nutzern bekannte Paketkäufe aus der Kaufhistorie berücksichtigen.
2. Direktkauf und Upgrade verbrauchen denselben einmaligen Paketanspruch. Das Upgrade setzt Premium voraus, belässt den vorhandenen Pass und bucht nur das Stufenpaket hinzu. Bereits erspielte Stufen und Teilfortschritt bleiben erhalten. Bei einer Geschenkbestellung zählt der Empfänger. Nur der Käufer zahlt.
3. Das Upgrade hat einen eigenen Grundpreis von 1.450 Juwelen. Regulär kosten beide Einzelkäufe zusammen 2.450 Juwelen, das direkte Paket kostet 2.200. Beim Wechsel zu einer Aktion deren Wert auf den passenden Grundpreis anwenden. Ohne Aktion gelten exakt 25 Stufen für 1.450 Juwelen.
4. Zum Bestätigen den Preis, den Empfänger, die Saison, den Besitz, die Stufe und das Angebot erneut prüfen. Bei Abweichung die alte Bestätigung verwerfen. Zahlung, Gutschrift und Paketkennzeichen in einem gegen Wiederholung und Parallelkäufe geschützten Vorgang verbuchen. Den kompletten Zuschlag oder gar nichts gewähren.
5. Prüflauf mit 4.758 Juwelen und Stufe 0 durchführen. Nach Premium bleiben 3.758 und nach dem Upgrade 2.308 Juwelen bei Stufe 25. Bei Stufe 75 muss das reguläre Upgrade genau Stufe 100 ergeben, bei 76 bleibt es gesperrt. Ebenso bei 1.449 Juwelen. Nach Direktkauf, Upgrade oder Empfang als Geschenk ist kein zweiter Bezug möglich.

In der Vorschau oben „Angebot“ umstellen und dann den Artikel auswählen. Pro Ansicht kann eine Aktion hervorgehoben werden. Bei den Schlüsseln erfolgt die Auswahl über die Kiste. Beim Blättern durch Möbel und Haustiere erscheinen die Produkte der aktuellen Seite. „XP-Aktion“ ist ein separater bestehender Testfall im SMP.

### Regel für neue Produkte

Für jeden neuen Eintrag die Grundversion und beide Angebotsvarianten vorsehen. `Angebote.json` enthält für alle 285 modusspezifischen Einträge die Demo-Konfiguration, inklusive Mengenstufen 338 Gruppen und insgesamt 1.014 Beispiele. Zusammengehörige Versionen haben dieselbe Produkt-ID. Der Schlüssel für eine Zeile besteht aus Spielmodus, Ansicht, ID, Menge und Besitzbedingung. Bei `battlepass_plus` bezeichnet `requires: premium_without_plus` das Upgrade, die Zeile ohne dieses Feld den Direktkauf ohne vorhandenen Pass. Für Premium + im Besitz beide deaktivieren. Die Schlüssel `off`, `more` und `deal` bezeichnen die Version. Bei externen Produkten sind Preise in Eurocent hinterlegt. Die Vorschau löst keine externen Bestellungen aus.

- `off` verwendet den regulären Preis und Inhalt.
- `more` behält den Preis bei und liefert einen konkreten Zusatz. Der Vorschlag in `ui/offers.js` gibt bei Rängen einen passenden Schlüssel, bei Haustieren Tokens und bei Möbeln ein zweites Exemplar. Beim Farmpass sind zusätzliche Monatstokens vorgesehen. Schlüssel, Token und Store-Juwelen erhalten in der Demo 10 % mehr, auf die nächste ganze Einheit gerundet, mindestens eine Einheit. Bei gemischten Schlüsselpaketen wird der Bonus auf die erste Sorte gebucht. Kleine Mengen mit hohen relativen Zugaben vor einer Freigabe wirtschaftlich prüfen. Dem Empfänger immer die angezeigte Endmenge gutschreiben.
- `deal` behält den Inhalt bei. Die Demo reduziert den fälligen Preis um 20 % und rundet auf ganze Juwelen oder Cent. Bei Rangaufstiegen gilt der Rabatt auf den noch zu zahlenden Betrag. Änderungen der Preislogik und realen Shopaktionen nur nach Freigabe vornehmen.
- Eine Aktionsversion verdrängt die andere. Wenn der Artikel bereits im Besitz ist, die Aktion ausblenden und keine erneute Freischaltung anbieten. Für einen neuen Produkttyp ist in `getOffer` ein ausdrücklicher Bonus erforderlich. Es gibt keinen pauschalen Münzeffekt.

### Integration im Plugin

Die lokale Fassung von `JewelShopScreen` beschränkt `MORE` auf `CRATES` und `PACKS`. Die Passseite und der Kaufpfad sehen bisher nur den einzelnen Pass vor. Beim Einbau diese Einschränkungen im aktuellen Branch prüfen und die Angebotsdaten an allen Stellen aus derselben Berechnung ableiten. Die Demo-IDs `battlepass` und `battlepass_plus` auf die Serverartikel abbilden. Für alle Produktklassen die tatsächlichen IDs, Mengen, Berechtigungen und verfügbaren Zusätze des jeweiligen Modus verwenden.

1. Beim zweiten Klick die gewählte Variante, den ursprünglichen Preis, die Saison, den Besitzer, das Geschenkziel, vorhandenes Premium, Guthaben und die vollständig verfügbaren Stufen erneut prüfen. Bei Wechsel des Empfängers oder der Bedingungen die Bestätigung verwerfen.
2. Premium und Stufen gemeinsam und genau einmal freischalten. Die Stufen sofort zum bisherigen Stand des Empfängers addieren. XP-Fortschritt bewahren. In der Demo ist bei Stufe 100 Schluss. Wenn die komplette Zugabe nicht mehr hineinpasst, bleibt der Kauf gesperrt. Die Vorschau simuliert kein Tageskonto. Das bestehende Tageslimit im Plugin mit der vorgesehenen Paketregel abgleichen und den Kauf sperren, wenn die Stufen nicht vollständig gewährt werden dürfen.
3. `BattlepassService.grantPremium` setzt im untersuchten Stand nur Premium. Der separate Kauf über `buyLevels` hat einen eigenen Preis- und Limitpfad. Einen gemeinsamen Vorgang für das Paket implementieren, der den Käufer genau einmal mit dem Paketpreis belastet und dem Empfänger beide Bestandteile gutschreibt. Bei Fehlern den Zustand vollständig zurücksetzen. Doppelklicks, Wiederholungen und Saisonwechsel testen.
4. Zum Gegenprüfen ausgehend von 4.758 Juwelen und Stufe 0 sind bei Standardkauf von Premium + danach 2.558 Juwelen und Stufe 25 zu erwarten. Beim Verschenken erhält ausschließlich die Zielperson Pass und Stufen. Die Berechnung bei ermäßigtem Preis und mit Bonus getrennt prüfen.

### Pixelgrafiken und Bewegung

- `ui/assets/passplus.png` zeigt das geflügelte Ticket ohne Krone. Das Layout dreht es um den Mittelpunkt um weitere 5 Grad nach links. `Ticket-Premium-Plus.png` ist die bereits gedrehte, transparente Alternative auf 456 × 312 Pixeln. Im fertigen Sprite keine zweite Drehung anwenden. Für die Standardkarte bei GUI 3 dieses Sprite auf die 0,822-fache Größe und mittig auf (798, 288) setzen, mit Aktionsband auf die 0,679-fache Größe bei (798, 306). Die Referenz in `ui/special.js` verwendet die Ausgangsgrafik mit `rotationDeg`.
- Ultimate bei SMP und Skyblock verwendet die Textur `frost.png`, einen schmalen eisblauen Rahmen und die Animation `eiskrone`. Ein vorhandenes Angebotsband bekommt zuerst seinen kurzen Akzent. Die anderen Ränge behalten ihre Farbgebung.
- Die goldenen Flügel des neuen Tickets werden vom Stern aus beleuchtet. Die Sterne um die drei Truhen verwenden `funkeln`. Die Sterne bei Krone und Halskette verwenden `schatzstern`. Beide laufen auf derselben transparenten Ebene. Instanzposition, Größe und Phasenversatz stehen in den Plänen. Keine alten zusätzlichen festen Stern-Sprites auf die Truhen zeichnen. Die statischen Bilder in `views` und `motifs` zeigen die Grundlage ohne Animationen.


## Dateien und Prüffälle

| Ordner | Inhalt |
|---|---|
| `ui` | Zeichenfunktionen, Schriftmetriken, Vorschau, Testdaten und einzelne PNG-Texturen |
| `views` | 21 statische WebP-Ansichten zur Orientierung |
| `layout` | Ebenen in Zeichenreihenfolge und aktive Klickflächen je Ansicht als JSON |
| `states` | Fünf Paketansichten, drei Zustände für Premium +, zwei für das Upgrade und der Kosmetik-Key bei 25× |
| `effects` | 18 transparente Effektatlanten mit Zeitplan in `cues.json` und Maßen in `manifest.json` |
| `motifs` | Die fertige Schatzkammer, drei Einzelmotive, die Truhengruppe und das separate Schild als transparente PNGs |

Die drei Betriebsarten haben eigene Einstiege. In SMP und Survival führt die Schatzkammer zu den Paketen. Survival ergänzt Möbel, Pets, Tokens und den Farmpass. Skyblock bietet Inselränge, Schlüssel und den Store. Der Katalog umfasst 190 Möbel und 49 Haustiere. Die Seitenzahl ergibt sich aus dem gefilterten Katalog und acht Plätzen je Seite.

Als schneller Prüffall eignen sich 4.758 Juwelen und das Profi-Paket ohne Aktion. Beim ersten Klick bleibt das Guthaben gleich. Nach dem zweiten Klick stehen noch 3.358 Juwelen und der Käufer erhält drei epische, einen legendären und zwei seltene Schlüssel. Beim Verschenken erhält der gewählte Spieler die Schlüssel. Ein Wechsel des Testkontos setzt die Vorschau zurück.

## Schatzkammer auf der Startseite

Die Änderungen gegenüber der Pixelart-Fassung betreffen die Startseiten von SMP und Survival. Skyblock hat einen eigenen Einstieg. Der gesamte Banner öffnet die bekannte Paketauswahl. Ein Klick auf eine Truhe löst keinen Kauf aus. Die Paketseite kennzeichnet den Preis-Leistungs-Sieger zusätzlich mit einer feinen Goldkante.

- Die äußere Klickfläche beginnt bei (10, 58) und misst 340 × 111 GUI-Einheiten. Darin liegt das Motiv bei (12, 60) mit 336 × 107. Die Datei `ui/assets/treasury.png` hat 1008 × 336 Pixel. In GUI 3 die oberen 1008 × 321 Pixel anzeigen und die untersten 15 Pixel ausblenden. Bei anderen Maßstäben denselben Ausschnitt proportional zeichnen.
- Die drei Sockel sind Teil der Schatzkammer. Die Truhen liegen auf eigenen Ebenen mit den Mittelpunkten (324, 346), (540, 306), (756, 346) im 1080 × 864-Gesamtbild. Die äußeren Sprites `*_small` messen 87 × 68 Pixel und werden in GUI 3 auf 174 × 136 gesetzt. Das mittlere Sprite `*_hero` misst 98 × 76 und erscheint in 196 × 152. Für die Truhen und ihre Reflexe immer den nächsten Pixel ohne Glättung verwenden.
- In `ui/shop.js` verwaltet `treasureBanner` die Ebenen. `bundleValue` vergleicht den Einzelwert der enthaltenen Schlüssel je Juwel. Schlüssel ohne Preis zählen mit null. `stageOrder` setzt den besten Gegenwert auf Gold, den zweiten auf Silber und den dritten auf Bronze. Mit dem Beispielkatalog ergibt das von links nach rechts Profi, Ultimate und Starter. Bei höchstens 1 % Abstand zur zweitbesten Option bleiben alle drei gleich groß und das Schild entfällt. Im Spiel weiterhin die Konditionen und Befugnisse des Servers verwenden.
- Die Mitte des Schriftzugs liegt bei x = 180 und y = 68,5 in GUI-Einheiten. Die Ebenen für Sockelbeschriftung und Band erzeugt `stageLabels`. Die separaten Sterne werden zeitversetzt animiert. Bewegliche Akzente stehen im Abschnitt Animationen.
- Die Kategorien darunter beginnen bei y = 173. In SMP ist es eine Reihe mit 70 Einheiten Höhe. In Survival sind es zwei Reihen mit je 33 Einheiten und 4 Einheiten Abstand. Die Klickflächen aus `layout/SMP-home.json` und `layout/Survival-home.json` zusammen mit den Grafiken übernehmen. Der unterste Bereich für Geschenke und Juwelen bleibt an seiner Position.

### Fertige Motive

Die PNGs im Ordner `motifs` sind Alternativen für die entsprechenden Ebenen. Die fertige Ansicht `schatzkammer.png` enthält den Rahmen mit Schatten, Hintergrund, Truhen und deutsche Texte. In GUI 3 beginnt sie im Gesamtbild bei (21, 165) und misst 1038 × 351 Pixel. Die Datei dient zugleich dem Bildvergleich. Für Übersetzungen und wechselnde Angebote die einzelnen Ebenen verwenden.

Die transparente Gruppe `home-trio.png` enthält nur die drei Truhen für die oben gezeigte Reihenfolge. In GUI 3 bei (36, 180) einfügen. `deal.png` beginnt bei (414, 421) und enthält das deutsche Schild. Keine Einzelebenen zusätzlich über die gleichen fertigen Motive legen.

Auf der Paketseite entsprechen `starter.png`, `profi.png` und `royal.png` in diesem Ordner je 100 × 78 GUI-Einheiten. Die Mittelpunkte liegen bei x = 65, 180 und 295 sowie y = 95. Das rote Aktionsband erscheint nur bei einer aktiven Aktion.

## Animationen im Juwelenshop

Der Shop zeigt jeweils einen inhaltlichen Akzent. Die Umgebung und das versetzte Funkeln laufen unabhängig. Die Animationen verändern weder Preise noch Kaufzustände. Beim Einbau die bisherigen pauschalen Glanzstreifen dieses Shops entfernen. Die Umgebungs- und Effektebenen empfangen keine Klicks.

| Auslöser | Ablauf |
|---|---|
| Startseite in SMP und Survival | Beide Fackeln sind im animierten Motiv verankert. Bei eindeutigem Preis-Leistungs-Sieger startet die Hervorhebung nach 500 ms. Bei Ultimate leuchtet das Schloss auf und goldene Flügel öffnen sich an der Krone. Nach 20 ms Pause folgt die Kante des Siegels. Der Zyklus dauert 9,6 s inklusive Ruhezeit. |
| Schätze links und rechts | Sechs versetzte Instanzen von `schatzstern` wachsen, wandern und verlöschen ganz. Pro Durchlauf folgen auf 3.000 ms Zeichendauer 1.200 ms Pause. Drei Positionen pro Seite. Mittelpunkte im Gesamtbild links (81, 314), (182, 369), (201, 396) und rechts (967, 313), (945, 338), (885, 383). Positionen, Größen und Versatz aus dem passenden Plan übernehmen. Bei ausgeschalteter Bewegung bleiben die Seiten frei von Sternen. |
| Andere Truhe gewinnt | Die beste Truhe rückt in die Mitte. Starter bekommt einen Münzreflex und Profi einen blauen Facettenglanz. Die Flügel gehören nur zur gekrönten Truhe. Bei weniger als oder genau 1 % Vorsprung entfällt die Auszeichnung. |
| Maus über einer Truhe oder Tastaturfokus auf einem zugeordneten Button | Die Münzen von Starter, die Saphire von Profi oder die verschiedenfarbigen Steine von Ultimate fangen das Licht auf. Nach 145 ms Verweildauer oder unmittelbar bei Tastaturfokus ersetzt der Impuls die automatische Betonung. Mindestens 1450 ms Abstand zwischen zwei solchen Reaktionen. Gleiche laufende Impulse nicht neu auslösen. Keine Warteschlange aufbauen. |
| Vorteilspakete | Das beste Angebot erhält die schmale Goldkante. Die Trennlinie führt einmal zum Paketinhalt. Das rote Band folgt erst danach und nur bei einer konkreten Aktion. Beim Wechsel der Aktion neu prüfen. |
| Ränge, Schlüssel, Battlepass | Einmalig entlang des sichtbaren Bonusbands. Bei Mehrmenge nur dann, wenn nach Rundung tatsächlich mehr Schlüssel geliefert werden. Die linke Karte reagiert nur ohne Premium. Die Flügel der rechten Karte können auch beim verfügbaren Upgrade leuchten. Bei Paketbesitz und bei zu wenig freien Stufen entfällt der Impuls. |
| Survival | Die 5er-Auswahl für Epic erhält einen violetten Flügelimpuls, wenn ihr Stückpreis günstiger ist. Die 250er-Token bekommen den grünen Blattakzent nur beim allein günstigsten Stückpreis. Keine Animation für den gesamten Katalog. |
| Bestätigung und Abschluss | Vor der Entscheidung bleibt die Oberfläche still. Erst nach erfolgreichem Kauf oder Geschenk erscheinen einmalig Lorbeerzweige. Bei Abbruch, fehlendem Guthaben oder Fehler entfällt der Lorbeer. Beim erneuten Zeichnen derselben Quittung keinen zweiten Impuls starten. |

### Technische Einbindung

1. Die Dateien `ui/vfx.js` und `ui/regie.js` sind die zeichnerische und zeitliche Referenz für Zusatz- und Produkteffekte. Die HTML erzeugt ihre Effekte direkt mit diesen Funktionen. Die PNG-Atlanten sind eine alternative Quelle für den Pack-Bau. Pro Instanz nur einen der beiden Wege verwenden.
2. In `effects/manifest.json` stehen die 18 transparenten PNG-Atlanten mit 2.290 Phasen. In `effects/cues.json` stehen 75 Kombinationen aus Spielmodus, Ansicht, Aktion, Besitz und gegebenenfalls Stückzahl. Die normale Zuordnung findet sich außerdem unter `motion` und `interaction` in den Layout- und Statusdateien. Diese Einträge beschreiben dieselben Instanzen. Für einen konkreten Zustand genau einen passenden Plan laden.
3. Das Menü misst 360 × 288 GUI-Einheiten. Nur die Effektfelder `x, y, w, h` sind bereits auf 1080 × 864 Referenzpixel umgerechnet. Sie geben das Zielrechteck ab der linken oberen Ecke des Panels an. Für GUI-Einheiten durch drei teilen und bei anderen Größen mit demselben Faktor wie das Panel skalieren. `mirror` spiegelt nur innerhalb des Zielrechtecks. Die Atlanten selbst sind kompakt und werden mit Nearest Neighbor ohne Glättung gezeichnet. Transparenz per Source-over mischen. Die Animation an dasselbe Panel und dieselbe Scrollposition binden.
4. Zeit in Millisekunden ab Szenenbeginn oder Auswahl messen. Vor `at` nichts anzeigen. Danach `dt = elapsed - at + (offset oder 0)`. Falls vorhanden, `dt` modulo `loop` nehmen. Bei `dt >= duration` die Ebene leeren. Andernfalls gilt `i = floor(dt × frames / duration)`. Von links oben zeilenweise lesen. Die Spalte ist `i % columns`, die Zeile `floor(i / columns)`. Mit `frameWidth` und `frameHeight` multiplizieren, um den Quellausschnitt zu erhalten. Leere Felder am Ende ignorieren. Alte Phasen vollständig entfernen.
5. Die Beispielwerte im Katalog sind für Tests. Im Plugin Gewinner, aktive Aktionen, Mengen und Besitz mit den echten Angebotsdaten prüfen. Bei geänderten Artikelpositionen die Zielrechtecke an die jeweilige neue Position binden. Wenn der Client keine Hoverereignisse liefert, die optionale Interaktion bei einer tatsächlichen Auswahl zeigen oder weglassen.
6. In der Vorschau lässt sich die Bewegung unter dem Menü abschalten. Beim Verlassen die Bewegung beenden. Werden keine passenden Animationen unterstützt, die statische Oberfläche behalten. Keine Dialoge pro Frame neu öffnen und keine Käufe, Flags oder Serverbefehle durch einen Animationstimer auslösen. Die Atlanten sind Vorlagen für den Import. Bildrate und Darstellung anschließend im Minecraft-Client prüfen.

### Kurzer Funktionstest

- In SMP die Startseite ohne Mausbewegung öffnen und bis zum Ende der Siegelanimation warten. Danach nacheinander über Profi und Starter gehen. Es erscheinen keine fallenden Münzen oder dauerhaften Lichtovale.
- Bei den Paketen „Mehr Inhalt“ wählen und den Zielartikel wechseln. Das rote Band zeigt die zusätzliche Menge. Die goldene Linie folgt dem besten Gegenwert.
- In der Paketauswahl den ersten Klick abbrechen. Erst nach der erfolgreichen zweiten Bestätigung darf der Lorbeer erscheinen. Bei abgeschalteten Animationen bleiben Beschriftungen, Auszeichnung und alle Käufe bedienbar.


## Übergabe

- Das Fenster misst 360 × 288 GUI-Einheiten, der Export bei GUI 3 beträgt 1080 × 864 px. Die Dateinamen unter `views` und `layout` stimmen bis auf die Endung überein.
- Die Zieldateien sind die vorhandenen Shop-Ansichten in KubyPlugins und KubySurvival. Bei der Übernahme gegen den aktuellen Branch prüfen. Diese Übergabe beschreibt die Gestaltung und die neuen Angebotsfälle für die spätere Integration. Die Angebots-IDs in der Demo sind lokal. Vorhandene View-Daten, Commands, englische Texte, Rechte, Beta-Sperren, Spielerauflösung, Abos, Angebotszeit, Preisberechnung, Gutschrift und Kaufprüfung bleiben im Plugin. Den Fallback ohne Pack weiterführen.
- Für SMP die bestehenden Seiten HOME, RANKS, PASS, CRATES, PACKS in JewelShopScreen verwenden. Für Survival die Konfiguration jewelshop-survival und die originalen Artikel aus FurnitureCatalog und PetService nutzen. Die Skyblock-Ansichten sind ein Entwurf für den dortigen Katalog. Die bestehende Inventarlogik beim Einbau berücksichtigen.
- Geschenkziel und Besitz immer beim Empfänger prüfen. Das Guthaben und der Bonus aus EXTRA gehören dem Käufer. Kauft der Empfänger jetzt selbst, wird er offline oder ändert sich das Angebot, vor dem Abbuchen erneut prüfen. Serveraktion je Kauf nur einmal auslösen. Das Demo-Zeitfenster für den zweiten Klick beträgt 8 Sekunden. Mengenwechsel und Seitenwechsel verwerfen es.
- Der externe Store ist in der Vorschau absichtlich ohne Link. Im Plugin nur gültige konfigurierte Links verwenden und bei leerer URL deaktivieren. Preisbeispiele und Testnamen aus der Vorschau nie als Serverdaten verwenden. Bei abgerundeten Mehrmengen den effektiven Inhalt vom Server übernehmen.
- Die drei neuen offenen Truhen liegen in ui/assets. starter.png hat Goldmünzen, profi.png ausschließlich blaue Steine, royal.png mehrere Edelsteinfarben. Sie gehören zu starter, profi und ultimate. Alle Gegenstände am Fuß sind fest mit der Textur verbunden, es gibt keine zusätzlichen Drops. Die Auszahlung enthält die aufgelisteten Schlüssel. ultimate.png ist eine Rangkrone und keine Pakettruhe.
- Icons per center-contain skalieren, die Banner per cover mit einem einheitlichen Faktor wie in elements.js. Den Ausschnitt über anchor verschieben. Nicht strecken. Karten und Kopf behalten die transparenten äußeren Ecken. Bei Hintergründen und Texten unterschiedliche Ebenen beibehalten. Die Bilder in views sind nur Prüfvorlagen.
- Koordinaten von Klickflächen, Kästen, Eingaben und Hintergründen beginnen links oben. Icons sind mittig verankert. Text verwendet y als Mitte, x je nach align. Schriftbreiten stehen in ui/catalog.json. Bei den Kasten-Texturen die 24 px breiten Ränder im 3×-Raster erhalten und die äußere Schattenzugabe von 9 px einplanen, siehe canvas.js.
- In Minecraft vor einer Freigabe mit GUI 2, 3, 4 und Auto prüfen. Bereits beim 360 × 288-Piloten konnte der Dialog auf Full HD und GUI 4 scrollen. Schließen, Tabwechsel, Klickbereiche, Besitz, echte Abbuchung im Test, Geschenke, Doppelklick, Ablauf, Seitenenden, fehlendes Pack, lange Übersetzungen sowie 0 und 1.234.567 Juwelen getrennt testen.
