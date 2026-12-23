# Rangschimmer für Kuby PvP V2

Ergänzung für den Testzweig mit KubyUI, KubyCore und dem Layout aus PvP V2. Das ZIP enthält nur die zusätzlichen Texturen, den Generator mit den sechs Wappen und einen Java-Baustein für Canvas. Das Pack, die Dialoge und die Spielerwerte bleiben im bestehenden Projekt.

## Einbau

1. Den Inhalt von `pack/` in die Pack-Quellen unter `resourcepack/KubyUI/` übernehmen. Der Pfad im fertigen Pack ist `assets/kuby/textures/block/fx/rank_*.png` samt jeweiliger `.png.mcmeta`. Alle 78 Paare gemeinsam übernehmen. Bei automatischer Neuerstellung diesen Schritt nach dem Bau der übrigen Effekte einplanen. Den vorhandenen Shader im Overlay `fx_1_21_11` beibehalten.
2. `Canvas.inc` innerhalb der Klasse `de.kuby.kubyplugins.ui.Canvas` einfügen. Sie nutzt den vorhandenen Effekt-Typ 3 wie `ICON_BUG`. Ein Wappen zählt als ein Highlight. Die vier bzw. neun Sprites bilden einen einzigen Lichtreflex. Sie haben keine eigene Klickfläche.
3. Im PvP-V2-Renderer von KubySMP in der Trophäenansicht direkt nach den normalen Ebenen und vor dem abschließenden Build genau einen der folgenden Aufrufe ergänzen. Nur bei geladenem, passendem Kuby-Pack und aktivem FX-Pfad für Java 1.21.11 ausführen. Die Freigabe über den vorhandenen Kompatibilitätspfad oder eine Testoption steuern. Bei unklarer Unterstützung oder abgeschalteten Effekten die bestehende statische Darstellung nutzen.

| Ansicht | Aufruf | Bezug in Layout.java |
| --- | --- | --- |
| Mein Rang | `canvas.rankShimmer(t, false);` | Eigene Rangnummer t in rank |
| Belohnungen | `canvas.rankShimmer(sel, true);` | Angewählte Rangnummer sel in rewards |
| Rangliste, Nachbarwappen, kleine Auswahlkarten | Kein Aufruf | Bleiben ruhig |

Reihenfolge der Indizes ab 0 ist Bronze, Silber, Gold, Platin, Diamant, Champion. Beispiel für Platin ist `canvas.rankShimmer(3, false);`. Die statischen Wappen und ihre Schatten bleiben immer erhalten. Bei einem Reiterwechsel nur die passende Ebene im neuen Canvas hinzufügen. Es gibt keinen Server-Timer für das Schimmern.

## Maße und Takt

Das Layout hat 360 × 288 GUI-Einheiten. Die große Maske liegt bei (141, 89) mit 78 × 78, die kleine bei (22, 207) mit 48 × 48. Die Koordinaten beziehen sich auf die linke obere Ecke der V2-Fläche. Bei einem Versatz des Menüs die zwei Startpunkte in Canvas.inc mitverschieben. Jede Kachel hat oben und unten eine unsichtbare zusätzliche Zeile. Die fünf Steuerpixel in der ersten Texturzeile müssen auch beim Optimieren des Packs exakt erhalten bleiben, einschließlich Alpha 1.

Der Client spielt 32 Bewegungsschritte und 60 Ruheticks ab. Bei 20 Ticks pro Sekunde sind das 1,6 Sekunden Licht und 3 Sekunden Pause. Die Texturanimation läuft mit dem Atlas. Beim Öffnen im Spiel kann der erste sichtbare Reflex deshalb später als in der Browserdemo beginnen.

## Prüfen

- Optional im entpackten Ordner mit JDK 21 oder neuer `java RankFX.java` ausführen. Das erneuert die 78 Texturpaare und prüft nach dem Schreiben deren Steuerpixel, Alpha und Kachelübergänge. `java RankFX.java ../sheets` erstellt zusätzlich die zwölf Vorschau-Streifen aus den gespeicherten Texturen.
- Der Baustein wurde mit dem lokalen KubyCore-Canvas für Java 21 kompiliert. Alle zwölf Varianten wurden mit Testinhalt gebaut und alle 78 Sprite-Verweise geprüft. Die visuelle Prüfung in Minecraft steht aus.
- Im Client auf GUI 2, 3, 4 und Auto mindestens zehn Sekunden pro Ansicht beobachten. Besonders auf Nähte, verdeckte Glanzflächen, magentafarbene Pixel, Verschiebungen beim Scrollen und die Zustände nach dem Abholen achten. Beim Wechsel der Klasse unter Belohnungen soll der Lichtreflex dem großen Detailwappen folgen. Auch den statischen Fall ohne FX prüfen.
