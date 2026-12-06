# Beta-Test: Checkliste für den Server

Ziel: 10 Tester spielen gleichzeitig, wechseln zwischen den Modi, öffnen Menüs und lösen Events aus. Der
Belastungstest in der CI (Release „load-test“) spielt genau das mit 10 Bots nach und muss grün sein.

## Vor dem Start

1. **Paper 1.21.11**, Java 21, mindestens 4 GB RAM für den Server (`-Xmx4G`).
2. **server.properties**
   - `allow-flight=true` (Farmpass-Fliegen, Cutscenes und Moduswechsel heben Spieler kurz an; sonst kickt Minecraft
     mit „Flying is not enabled“)
   - `online-mode=true` (im echten Betrieb nie `false`)
   - `view-distance=8`, `simulation-distance=6` reichen für 10 Spieler gut
   - `max-players=20`
3. **Plugins**: alle Jars aus `KubyPlugins.zip` in `plugins/`, im Log muss „Bukkit plugins (6)“ stehen.
4. **Resource Pack**: `KubyUI-Pack.zip` hochladen (z. B. eigener Webspace), Link und SHA-1 in `server.properties`
   (`resource-pack`, `resource-pack-sha1`, `require-resource-pack=true`). Ohne Pack laufen nur die Truhen-Menüs.
5. **Modi einrichten**: Welten und Spawns für Hub, SMP, Survival und Skyblock (`/kp setspawn`, `/kp setworld`,
   Skyblock mit `/kp skyblock`). Test: `/modus survival`, `/modus skyblock`, `/modus smp`, `/hub`.
6. **Backups**: laufen stündlich von selbst (`/kp backup liste`). Vor dem Start einmal `/kp backup jetzt beta-start`.
7. **Selbsttest**: `/kp selftest` muss „SELFTEST OK“ und „LAYOUT 0 Auffälligkeiten“ melden.
8. **Test-Casino** (das Casino-Gebäude ist zur Beta noch nicht fertig): `/kp beta modus an`. Dann einen Platz in
   Survival suchen, mit der Blaze Rod (`/kp edit`) zwei Ecken setzen, `/casino test region`, an den Eingang stellen,
   `/casino test spawn`. Im Bereich wie gewohnt eine Kassen-Figur (`/casino npc kasse`), Tische und Automaten
   aufstellen (`/casino admin`). `/casino test` zeigt, was noch fehlt. Gespielt wird mit echten Chips; das Gebäude
   (Region `casino`) ist im Beta-Modus für Spieler gesperrt, das Team (`kuby.admin`, Gruppe `builder` mit
   `kuby.casino.bau`) kommt hinein. Ist das Gebäude fertig: `/kp beta modus aus`.

## Tester

- Rolle vergeben: `/kp beta add <Spieler>` (oder alle: `/kp beta alle`), Liste: `/kp beta liste`
- Tester sehen beim Join den Hinweis auf `/feedback` (Formular, 7 Seiten, 42 Sterne-Fragen 1 bis 6 und 9 Textfragen)
  und `/bug <Text>` (Bug sofort melden, Ort und Modus werden mitgespeichert).
- Für das erste abgeschickte Formular gibt es 50 Juwelen (`beta.belohnung-juwelen`), gutgeschrieben zum Start.

## Bug-Belohnungen (Juwelen zum offiziellen Start)

Tester bekommen für jeden bestätigten Bug Juwelen. Die Juwelen werden in einer eigenen Datenbank gesammelt und erst
zum offiziellen Start ausgezahlt, automatisch beim nächsten Einloggen.

1. **Melden**: `/bug` öffnet ein Fenster (Art des Bugs, Beschreibung, eigene Meldungen mit Status und die bisher
   gesammelten Juwelen). `/bug <Text>` geht auch direkt. Automatisch angehängt: Ort, Modus, TPS und MSPT, Ping,
   Java oder Bedrock, Spielerzahl, Gegenstand in der Hand und die letzten 5 Befehle (bei `/msg` ohne Inhalt).
   Ähnliche Meldungen werden erkannt („ähnlich wie #12“). Grenzen: 15 Meldungen am Tag, 30 s Abstand, mindestens 10
   Zeichen.
2. **Bewerten** (Team): Kadmin → Beta-Feedback → **Bugs** (`/kadmin bugs`), Filter Offen / Bewertet / Alle.
   „Bewerten“ zeigt Text und Diagnose, die Stufe ist nach der Art schon vorgeschlagen:

   | Stufe | Juwelen | Beispiel |
   |---|---|---|
   | Normal | 100 | Tippfehler, Anzeige, fehlende Grafik, Textur oder Sound |
   | Schädlich | 300 | Funktion falsch, Glitch, Lag, es gibt einen Umweg |
   | Gefährlich | 550 | Feature kaputt, Absturz, Items oder Fortschritt weg |
   | Deep Exploit | 1000 | Juwelen, Tokens, XP oder Geld ohne die dafür gebauten Systeme |
   | Besonders | 2000 | fand nicht mal der Code-Test |
   | Doppelt | 10 | schon gemeldet (Nummer des ersten Funds eintragen) |
   | Kein Bug | 0 | |

   **Aufgabenbereich**: jeder echte Bug (Normal bis Besonders) im eigenen Bereich bringt **+300** dazu
   (`beta.belohnung.aufgabenbereich`). Bereiche setzen: `/kp beta rolle <Spieler> survival,skyblock` (smp, survival,
   skyblock, lobby; `keine` löscht), oder per LuckPerms-Recht `kuby.beta.bereich.<bereich>`. Der Tester wählt im
   /bug-Fenster „Wo ist der Bug?“ (vorgewählt: wo er gerade ist), das Team kann es beim Bewerten korrigieren.
   Keine Obergrenze je Spieler (`max-pro-spieler: 0`; alte Server werden beim Start umgestellt). Neu bewerten ändert die Gutschrift. „Behoben ✔“ markiert erledigte Bugs. Der
   Melder bekommt sofort Bescheid (offline beim nächsten Einloggen). Per Befehl: `/kp beta bewerten <Nr> <Stufe>
   [Nr des ersten Funds] [Notiz]`, `/kp beta behoben <Nr>`, `/kp beta gutschrift <Spieler> <Juwelen> [Grund]`
   (z. B. für gute Vorschläge), `/kp beta belohnungen` (Summen je Tester).
3. **Offizieller Start**: Kadmin → Bugs → Belohnungen → „Offizieller Start“ oder `/kp beta start`, oder automatisch
   zum Zeitpunkt `beta.offizieller-start: "2027-01-10 18:00"`. Ab dann bekommt jeder seine Juwelen beim nächsten
   Einloggen (Titel, Sound, Chat); jede Gutschrift wird genau einmal ausgezahlt. **Reihenfolge**: zuerst Wirtschaft
   und Welten zurücksetzen (falls geplant), dann starten.

**Datenbank**: Standard ist SQLite (`plugins/KubyCore/beta-belohnungen.db`). Die Datei liegt außerhalb der Welten,
ein Welt-Reset löscht sie nicht. Beim Umzug auf einen neuen Server die Datei mitkopieren. Mit eigener MySQL- oder
MariaDB-Datenbank (`beta.datenbank.typ: mysql`, Host, Name, Benutzer, Passwort) teilen sich Beta- und Start-Server
die Daten direkt. Ohne Treiber fällt das Plugin auf `beta-belohnungen.yml` zurück (Meldung im Log und bei
`/kp beta belohnungen`). Optional `beta.discord-webhook`: neue Bugs und Bewertungen landen in einem Discord-Kanal.

## Während des Tests

- Kadmin → Sicherheit → **Beta-Feedback** (`/kadmin feedback`): Durchschnitt je Frage, Textantworten, Bugs
  (Hinreisen, Erledigt).
- Kadmin → **Warnungen** und **Wirtschaft**: auffällige Buchungen (große Gutschriften, schnelles Geld).
- `/tps` und `/mspt` im Auge behalten (Belastungstest: 18 bis 20 TPS mit 10 Bots, die dauernd Menüs klicken, Events
  auslösen und das Angel-Minispiel spielen).
- Selbst nachspielen, was der Belastungstest macht (nur Konsole und Admins): `/kubytest klicks 3` (jeder Spieler klickt
  3 zufällige Knöpfe im offenen Menü), `/kubytest events` (alle Events einmal auslösen, auch eine Minispiel-Runde für
  bis zu 3 Spieler in Survival).

## Danach

- `/kp beta export` schreibt alles als `plugins/KubyCore/beta-export.csv` (Excel: Semikolon, UTF-8): Formulare, Bugs
  mit Stufe, Juwelen und Diagnose, Summen je Tester.
- Backup ziehen, dann Wirtschaft zurücksetzen oder übernehmen (Entscheidung des Besitzers).
