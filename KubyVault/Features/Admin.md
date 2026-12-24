# Admin (Kadmin, /kp, Team-Bereich)
Zurück: [[🏠 Start]]

- **`/kadmin`** (`kuby.admin`): Admin-Panel als Dialog (ohne Pack Truhe): Speichern, Config neu laden, Ankündigung,
  Quiz, Universal-Schlüssel, Einstellungen, Shop, Preisliste, Kits, Beta-Feedback/Bugs (`/kadmin bugs`, `feedback`),
  Warnungen, Wirtschafts-Protokoll, Spielerwerkzeuge, Sicherheit (Backups, Zweitkonto-Erkennung).
- **`/kp`** (operativ): `welt`, `setspawn`, `setworld`, `create`, `edit` (Bearbeitungsmodus), `beta …`, `angel …`,
  `event …`, `skyblock …`, `shop editor`, `modusnpc`, `deko`, `einfuehrung`, `heiraten`, `bank`, `backup
  [liste|jetzt]`, `luckperms`, `bedrock`, `selftest`, `editor` (Config-Editor, v1.63), `befehle`.
- **`/kp tafel`** (23.12.2026): Ranglisten-Tafeln aufstellen. `halbkreis` stellt alle drei um dich herum (vorhandene
  wandern mit), `setzen <spielzeit|trophaeen|teams>` eine einzelne, danach Knöpfe im Chat zum Schieben, Drehen,
  Vergrößern, Löschen. Speicher `plugins/KubyCore/tafeln.yml`.
- **`/kp editor tafeln`** (24.12.2026, Luca: „Abstände, Radius, Größe, Position, Winkel usw anpassen“): Menü für die
  Tafeln. Reiter „Alle“: Halbkreis oder Reihe, Radius, Abstand, Winkel, Größe, Verschieben, Drehen; dazu ein Reiter je
  Tafel. „Eintippen“ für genaue Zahlen, „Im Chat“ für Knöpfe, bei denen man die Tafeln sieht, „Ordnen“ stellt alles genau
  auf seinen Platz. Dasselbe als Befehl: `/kp tafel alle radius|winkel|abstand|form|groesse|drehen|links …|ordnen|hier`.
  Gemerkt wird der freie Abstand, der Winkel folgt daraus: bei mehr Radius oder Größe überschneiden sich die Tafeln nie.
  Einzeln verschobene Tafeln behalten ihren Versatz bis „Ordnen“. Code `BoardArrange` (Rechnung), `BoardEditor` (Menü).
- **`/adminmodus`**: ADMIN über dem Namen, Fliegen, Godmode. **`/kubytest`**: Belastungstest (Klicks, Events).
- **Team-Bereich** `/tb` (`/teambereich`, `/staff`): Kanäle (#allgemein, #moderation, #admin, #ankündigungen),
  Meldungen aus `/report`, Tickets aus `/support`, Spieler-Akten, Kadmin-Reiter. Rollen über Rechte (siehe
  [[Ränge und Kits]]). `/sc` Team-Chat.
- **Casino-Admin** `/casino admin` siehe [[Casino]].
- Backups: stündlich ZIP, 48 Stück + 1/Tag für 14 Tage.
- Regel: neue Befehle müssen in `/befehle` stehen (HelpCommand-Prüfung).

Verwandt: [[Befehle und Rechte]] · [[Server und Deploy]] · [[Beta]]
- `/invsee` und `/endersee` (21.12.2026): Admins nehmen Items aus fremdem Inventar (online) und Enderchest (auch offline). Schutz gegen Doppel: Besitzer-Öffnen und Moduswechsel schließen die Admin-Ansicht vorher (`EnderChestService.closeAdmin`). Klick-Prüfung nutzt `Holder.owner`, nicht den Klickenden.
- Admin-Modus (21.12.2026): Bann = Streitkolben (Key `bann_rute`), Mute-Rute = Lohenrute (Key `mute_rute`). Mute sperrt Chat, Flüster-Befehle und Simple Voice Chat über einen PermissionAttachment `voicechat.speak=false` (SVC prüft die Berechtigung je Sprach-Paket). `/mute`, `/unmute`, Dauer `adminmodus.mute-minuten`, Speicher `mutes.yml`.
- Chat-Quiz (21.12.2026): 1342 Fragen in `resources/quiz_questions.txt`; das Plugin lädt immer die Jar-Datei plus eigene Zeilen aus dem Server-Ordner (Duplikate nach Fragetext raus), sperrt die letzten 300 Fragen. Antworten mit `/` trennen, darum keine Bruch-Antworten wie 3/4.
- Kadmin „Custom Waffen“ (21.12.2026): `gui/WaffenMenu.java`, auch `/waffe menu`. Neue Waffen dort in `eintraege()` ergänzen. Legendäre (Waffen.Typ) nur mit Nachfrage, weil `Waffen.create` das alte Stück entwertet.
