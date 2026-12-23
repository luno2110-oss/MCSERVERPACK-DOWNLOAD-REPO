# Kuby Scoreboard · Java 1.21.11

Diese Übergabe ergänzt das vorhandene KubyScoreboard und KubyUI. Grundlage ist die lokale Kopie KubyScoreboard-v1.0.2. Die ZIP enthält einen Quellcode-Patch und zusätzliche Pack-Dateien. Die Integration gehört zuerst auf einen Testzweig mit passendem Ressourcenpaket.

## Einbau

1. Im aktuellen KubyScoreboard-Modul die Methode `lines` mit der Tabelle unten vergleichen. Bei Änderungen an der Zeilenreihenfolge zuerst die Zuordnung in `KubyHud.make` aktualisieren.
2. Beide Dateien aus `Java` nach `src/main/java/de/kuby/kubyscoreboard/` kopieren. Im Modulverzeichnis `git apply --check --ignore-space-change PFAD/ScoreboardService.patch` und dann denselben Befehl ohne `--check` ausführen. Die zwei Änderungen in `update` wählen den Titel und übernehmen die gemessenen Zeilen. Die neue Schrift darf nach der Breitenberechnung keine alte Kürzungsroutine durchlaufen.
3. `Pack/assets` ins bestehende KubyUI-Pack übernehmen und den Pack-Build so ergänzen, dass er die neuen Dateien beibehält. Erforderlich sind `assets/kubyplugins/font/hud2.json` und 33 PNGs unter `assets/kubyplugins/textures/hud2/`. Die bisherigen sb-Dateien bleiben für die Rückkehr zum alten Layout erhalten.
4. Plugin und Pack zusammen bauen und auf der Testinstanz laden. Das Add-on nutzt den neuen Pfad bei aktiviertem `scoreboard-logo-title` und geladenem Java-Pack. Zur Rückkehr zum bisherigen Design im bestehenden YAML-Abschnitt `scoreboard` den Schlüssel `hud2` auf `false` setzen und das Add-on neu laden. Bedrock und Java ohne Pack behalten ihren bisherigen Pfad.
5. Die Originaldaten, Berechtigungen und der Geldzähler laufen weiter über den Service. Der Renderer liest die bisherigen Textzeilen vor dem Kürzen. Ein unbekannter Modus oder eine unerwartete Zeilenzahl löst den bisherigen Renderer aus. Bei gleichbleibender Anzahl und geänderter Reihenfolge muss die Zuordnung manuell geprüft werden.

## Zuordnung

Die Nummern beginnen bei 1. Leerzeilen und statische Trenner sind in der Zuordnung ausgelassen.

| Modus | Eingang | Ausgabe | Zeilen im bisherigen Service in Anzeigereihenfolge |
|---|---:|---:|---|
| SMP | 15 | 15 | 2, 3 / 5, 6, 7 / 8, 9, 10 / 11, 14 |
| Survival | 14 | 14 | 2, 3, 4 / 6, 7, 8, 9, 10 / 12, 13 |
| Skyblock | 15 | 15 | 2, 3 / 5, 6, 7 / 8, 9, 10 / 11, 14 |
| Hub | 14 | 13 | 2, 4 / „Spieler je Modus“ / 7 bis 10 / 13 |
| Casino | 13 | 12 | 2, 3 / 5, 6 / „Letzter Gewinn“, 9 / 11 |

Der Titel misst 116 GUI-Pixel. Die Grafik beginnt 6 GUI-Pixel links vom Text und ist 123 GUI-Pixel breit. Die Werte enden bei x = 109. Je Modus gibt es sechs Teile für den Rahmen und insgesamt drei Schriften. Die Vorschau zeigt dreifache Auflösung. Beim Verändern der Abstände müssen Pack und HudMetrics zusammenpassen. Lange Werte wechseln in eine schmalere Schrift, danach folgt bei Bedarf ein Auslassungszeichen. „Gens“ steht bei Platzmangel für Generatoren. Unbekannte Zeichen erscheinen als Fragezeichen. Die fünf hinterlegten Rangfarben orientieren sich an der lokalen Konfiguration.

## Prüfung

Die Bilder in `Ansichten` wurden lokal aus dem gelieferten Font, den Texturen und mit `Msg.parse` erzeugt. Alle Zahlen sind Beispieldaten. Der Test `Test/Preview.java` gehört nur zu den Tests. Er benötigt den Klassenpfad des Plugins mit KubyCore, Adventure 4.26.1 und Gson. Aus dem entpackten Verzeichnis starten, damit er `Pack` und `Ansichten` findet. Er prüft die Schriftbreiten, Titelbreite, transparente Textschatten, Geldfarben und Rückfall auf das alte Layout.

Vor einer Freigabe auf einem echten Java-Client 1.21.11 alle fünf Modi bei GUI 2, 3, 4 und Auto prüfen. Besonders auf die Vanilla-Hinterlegung, Ecken, Kachelnähte, HUD-Position und den Übergang zwischen den Modi achten. Geldeingang und -abgang, leeres Team, große Konten, Rangwechsel, Generator-Boost, ausgeschalteten Keyall und Casino-Verluste prüfen. Abschließend ohne Pack testen. Für die Bedrock-Ansicht bleibt das bisherige Design bestehen.
