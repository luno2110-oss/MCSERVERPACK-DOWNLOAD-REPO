# UI-Neu: Zwischenphase
Zurück: [[🏠 Start]]

**Stand 21.12.2026:** ChatGPT baut eine komplett neue UI als Archiv (Icons, Designs, Maße für alles). Bis es da ist,
bauen wir keine neuen Menü-Grafiken; danach wird Menü für Menü umgestellt.

## Der Kreislauf für Menüs (Luca, 22.12.2026)
„Menüs machen wir in Zukunft jetzt mit ChatGPT Astra, weil er da einfach etwas stärker ist. Dafür setzt du alles um und
machst das Ganze erst möglich. Ich bewerte und gebe frei. Das ist ein stabiler Kreis.“

| Schritt | Wer | Was |
|---|---|---|
| 1. Wunsch | Luca | nennt das Menü |
| 2. Steckbrief | Claude | Inhalt, Daten, Zustände und Klicks aus dem echten Code, dazu [[Anforderungen an das Archiv (für ChatGPT)]] |
| 3. Entwurf | ChatGPT Astra | Archiv mit Bildern, Maßen, Klickflächen und Referenzbildern |
| 4. Umsetzung | Claude | Testzweig `ui2-<menü>`, Grafik unverändert, Funktionen vollständig, Bild- und Klick-Vergleich, Testserver |
| 5. Freigabe | Luca | testet; „passt“ → Merge nach `main`, sonst zurück zu Schritt 3 (Aussehen) oder 4 (Technik) |

- Claude entwirft **keine Menü-Gestaltung** mehr selbst und ändert Astras Entwurf nicht eigenmächtig. Geht etwas
  technisch nicht, wird es benannt und mit Luca geklärt.
- Kleine Fehler in bestehenden Menüs (Text zu lang, Klick geht nicht) behebt Claude weiter direkt.

## Was ein Agent vorher wissen muss
1. [[UI-Technik für das Archiv]]: wie unsere **alten** Menüs technisch entstehen (UI 2.0 hat andere Maße, siehe Punkt 5) (390 × 288
   bzw. 330 px, Teile ≤ 256 px, Knöpfe 22 und 16 px, Balken 7 px, Icons 16 und 32 px, kein Hover, kein Scrollen).
2. [[UI-Inventar]]: jedes Menü im Code mit Bildschirmen, Maßen, Kästen, Knöpfen, Icons und Beschriftungen. Es wird
   automatisch erzeugt: `python3 tools/ui_inventar.py` (nach Änderungen neu laufen lassen).
3. [[Menü-Übersicht]]: Befehle, Modus und Farbwelt jedes Spieler-Menüs. [[Menü-System]]: die Regeln.
4. [[Archiv-Import-Plan]]: Schritt für Schritt, was nach Ankunft des Archivs passiert, plus Prüfliste und Benennung.
5. [[Anforderungen an das Archiv (für ChatGPT)]]: Vorlage zum Weitergeben an ChatGPT, nach dem Muster
   der ersten beiden Menüs (360 × 288, dreifache Dichte, eigene Schrift).
6. [[Archiv-Inhalt]]: was in jedem Archiv steckt und was davon passt.
7. [[Pilot Belohnungen]]: erstes Menü aus dem Archiv (seit 21.12. in `main`), mit allen technischen Einschränkungen.
8. [[Pilot Hauptmenü]]: `/menu` im SMP aus dem Archiv „Kuby-Menu-Test“ (seit 22.12. in `main`).
9. [[Pilot Homes]]: `/homes` aus dem Archiv „Kuby-Homes“ (seit 22.12. in `main`).
10. [[Pilot Battlepass und Quests]]: Battlepass und SMP-Quests aus dem Archiv „Kuby-Battlepass-Schatzkammer“ (Zweig
    `ui2-battlepass`, seit 23.12. in `main`).
11. [[Pilot Spawner]]: Spawner-Übersicht, Shop, Lager und Drop-Filter aus dem Archiv „Kuby-Spawner“ (Zweig `ui2-spawner`,
    seit 23.12. in `main`).
12. [[Pilot Scoreboard]]: Sidebar aller fünf Modi aus dem Archiv „Kuby-Scoreboard-Claude“ (Zweig `ui2-scoreboard`, seit 23.12.
    in `main`).
13. [[Pilot PvP]]: Duelle, Turnier und Trophäen mit Rangschimmer aus den Archiven „Kuby-PvP-V2“ und „Kuby-Rangschimmer“ (Zweig
    `ui2-pvp`, seit 23.12. in `main`).
14. [[Neue Truhen]]: Markt, Orders, Abholbox, Anbieten und Verkaufen mit Titelschild und Symbol-Leiste (seit 24.12. in `main`).
15. [[Pilot Juwelenshop]]: Juwelenshop in SMP, Survival und Skyblock aus dem Archiv „Kuby-Juwelenshop-Upgrade“ (Zweig
    `ui2-juwelenshop-upgrade`, seit 24.12. in `main`).
16. [[Pilot Itemshop]]: Itemshop im SMP aus dem Archiv „Kuby-Itemshop“ (seit 24.12. in `main`).
17. [[Pilot Statistik und Duo-RTP]]: `/stats` im SMP und Duo-RTP aus dem Archiv „Kuby-Stats-Duo-RTP“ (seit 25.12.2026 in `main`).
18. [[Pilot Bug-Menü]]: das ganze `/bug` aus dem Archiv „Kuby-Bugmenue“ (seit 25.12.2026 in `main`).
19. Bewegte Questbanner im SMP: siehe [[Pilot Battlepass und Quests]] (seit 25.12.2026 in `main`).
20. Bewegte Schatzkammer im Battlepass: ebenfalls [[Pilot Battlepass und Quests]] (seit 25.12.2026 in `main`).
21. Spawner, zweite Fassung mit glimmenden Käfigen und bewegter Mine: [[Pilot Spawner]] (seit 25.12.2026 in `main`).
22. Juwelenshop mit bewegten Kulissen: [[Pilot Juwelenshop]] (seit 25.12.2026 in `main`).
23. Itemshop mit bewegtem Abendmarkt: [[Pilot Itemshop]] (seit 25.12.2026 in `main`).
24. Duelle und Turnier mit bewegten Arenen: [[Pilot PvP]] (seit 25.12.2026 in `main`).
25. „Mein Rang“ und „Rangliste“ mit bewegtem Nordlicht und Podest: [[Pilot PvP]] (seit 30.12.2026 in `main`).
26. Hauptmenü mit bewegtem Licht und bewegten Symbolen: [[Pilot Hauptmenü]] (seit 30.12.2026 in `main`).
27. SMP-Bank als bewegter Tresorraum: [[Pilot SMP-Bank]] (Zweig `ui2-smp-bank`, noch nicht in `main`).

## Zahlen (Code, 21.12.2026)
- 73 Dateien mit Grafik-Dialogen (Canvas) und 155 Bildschirm-Methoden; der Server-Test baut 786 Dialog-Varianten.
- 80 Truhen-Menüs (`GuiMenu`).
- Bausteine im Einsatz: 288 Kasten-Stile, 20 große und 14 kleine Knopf-Stile, 9 Balken, 102 Icons, 77 Mini-Icons,
  389 Sprites, 15 Streifen.

## Feste Regeln (Luca)
- Neue Grafik erst nach **Freigabe durch Luca** ins Pack.
- Neue Menüs sind immer unsere Canvas-Dialoge; Truhen nur, wo Items hinein und heraus müssen.
- Kein Scrollen, „‹ Zurück“ überall, jede Familie mit eigener Farbwelt, Stil variieren (siehe [[Vorlieben]]).

Verwandt: [[Pack-Aufbau]] · [[Grafik-Stil]] · [[Lektionen]]
