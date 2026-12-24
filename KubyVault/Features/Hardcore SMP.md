# Hardcore SMP
Zurück: [[Welten und Modi]] · verwandt: [[SMP]]

Stand 24.12.2026: **Basis gebaut, Testzweig `ui2-hardcore-smp`, im Spiel noch nicht getestet, nicht in `main`.**

## Lucas Auftrag (24.12.2026)
- BASIS: keine Totems · 3 Leben jede Woche · jeder Tod = 1 Stunde Sperre vom Hardcore SMP · letztes Leben weg = gesperrt
  für die restliche Woche · jede Woche ohne Tod gibt Coins und XP.
- Zusatz von Luca: „man baut eine Streak auf, jede weitere Woche erhöht den Multiplikator jedes mal um +1“, „ab einzelnen
  Streak-Meilensteinen erhält man Juwelen oder auch mal einen Rang für eine Woche oder einen Monat“. Coins und XP gehen
  aufs **Hardcore-Konto**.
- Leitlinie von Luca: „eine eher Skill-konzentrierte Art des normalen SMPs, somit weniger Boni für den Charakter und dafür
  mehr, um das Überleben und das PvP zu belohnen“.
- DANACH (noch **nicht** gebaut): kein Shop · keine Duelle oder andere Wettbewerbssysteme · nur Leaderboard für die
  Standardwerte.

## Mechanik (gebaut)
- Eigener Modus `hardcore` wie die anderen: eigene Welt (`hardcore`, dazu `hardcore_nether` und `hardcore_the_end`),
  eigenes Inventar, Enderchest, Geld und XP. Betreten: `/hardcore` (auch `/hc`), `/modus hardcore` oder die Modus-Wahl
  (breite Zeile unter den drei Karten, im Truhen-Menü Platz 22).
- **Leben:** 3 je Woche (Montag 00:00 Uhr, Zeitzone Europe/Berlin). **Sperre** gilt nur für den Modus, nicht für den
  Server: Wer stirbt, landet in der Lobby und kommt 1 Stunde nicht hinein. Mit dem letzten Leben bis zum Wochenwechsel,
  mindestens aber die volle Stunde (Tod 10 Minuten vor Montag: Sperre bis 00:50 Uhr, die Leben sind dann schon wieder da).
- **Kein Leben kostet:** Tod im Kreativ- oder Zuschauermodus, im Admin-Modus und durch `/kill` (umstellbar). Der normale
  Tod eines Admins zählt, damit Luca testen kann.
- **Kampf-Logout** kostet ein Leben (KubySMP lässt dabei das Inventar fallen). Das Inventar fällt bei jedem Tod zu Boden,
  die Totenkiste gibt es dort nicht.
- **Totems** wirken nicht (Haupt- und Nebenhand, `EntityResurrectEvent`), mit Hinweis an den Spieler.
- **Woche ohne Tod:** nur wer mindestens 120 aktive Minuten gespielt hat. Dann Streak +1 und Belohnung
  Grundwert mal Streak (2.500 Coins und 500 XP mal 1, 2, 3 …). Ein Tod setzt die Streak auf 0. Eine Woche mit zu wenig
  Spielzeit (ohne Tod) pausiert die Streak nur. Ausgezahlt wird auch an Spieler, die gerade nicht online sind; die
  Meldung kommt beim nächsten Betreten.
- **Meilensteine** (von Luca am 24.12.2026 bestätigt, in der config): 2 Wochen 50 Juwelen · 4 Wochen 100 Juwelen und Rang VIP 7 Tage ·
  8 Wochen 250 Juwelen und Rang VIP 30 Tage. Rang über einen Konsolen-Befehl (`hardcore.belohnung.rang-befehl`, LuckPerms).
- **Anzeige:** Fenster `/hardcore info` (Leben als Herzen, Zutritt, Streak, Spielzeit-Balken, Belohnung, Regeln),
  Scoreboard mit Leben und Streak, Zeile unter dem Namen, Hinweis beim Betreten, erstes Betreten öffnet die Regeln.
- PvP ist an (`hardcore.pvp`), Schwierigkeit Schwer (`hardcore.schwierigkeit`).

## Befehle
- Spieler: `/hardcore`, `/hardcore info`.
- Admin: `/kp hardcore info|leben|entsperren|reset [alles]|streak|minuten|woche <Spieler>` und `/kp hardcore liste`.
  `woche` rechnet den Wochenwechsel für einen Spieler sofort ab (Test-Modus). Welten anlegen: `/kp welt einrichten`
  (repariert auch, wenn die Lobby oder die Welt eines anderen Modus als Hardcore-Welt eingetragen war; `/kp setspawn
  hardcore` geht dort nicht). In Spawnwelten, in der Lobby und im Admin-Modus gibt es keinen Schaden; `/kill` kostet
  kein Leben (`hardcore.kill-befehl-zaehlt: false`).

## Technik
- Paket `de.kuby.kubyplugins.hardcore`: `HardcoreRules` (reine Regeln ohne Bukkit, mit festen Zeitpunkten prüfbar),
  `HardcoreService` (Stand je Spieler in `hardcore.yml`, Auszahlung über eine austauschbare Senke), `HardcoreListener`
  (Tod, Totems, Respawn, Portale), `HardcoreScreen`, `HardcoreCommand`, `HardcoreCheck` (SELFTEST).
- `ModeService`: Listen `PLAY_MODES` und `ALL_MODES`, Zutritt je Modus (`registerGate`), `forceSwitch` (Wechsel ohne
  Rückfrage nach dem Tod). Wer gesperrt im Hardcore SMP ausloggt, landet beim Betreten in der Lobby.
- `WorldService`: Nether und End je Modus (`worldbuilder.nether`, `worldbuilder.end`), Portale verbindet der Listener.
- Werte: Abschnitt `hardcore:` in der `config.yml` des Kerns.

## Offen
- Test im Spiel: Tod und Sperre, Totems, Kampf-Logout, Portale (Nether und End brauchen `allow-nether` und das End am
  Server), Welten anlegen, Scoreboard-Zeilen.
- Luca hat am 24.12.2026 bestätigt („Passt so“): Mindest-Spielzeit 120 Minuten, 2.500 Coins und 500 XP mal Streak,
  die Meilensteine oben, keine Obergrenze für den Multiplikator.
- Ränge verkürzen die Sperre **nicht** (Luca 24.12.2026: „Nein, für alle gleich“). So ist es gebaut, keine Ausnahme
  für Ränge einbauen.
- DANACH: Shop sperren (Zweig `ui2-truhen` hat dafür `modus-befehle.shop` und `ShopService.openFor`), Juwelenshop,
  Markt und Orders im Hardcore SMP prüfen, Leaderboard (Zweig `ui2-leaderboards`). Duelle, Turnier, Kopfgelder,
  Battlepass, Quests, Skills, Glücksrad und Cookie-Shop sind dort schon jetzt nicht erreichbar.
- Später: eigenes Scoreboard-Bild und Logo (bis dahin das SMP-Logo im alten Rahmen), Modus-NPC in der Lobby, eigenes
  Menü von Astra.

- 24.12.2026: Auf einem Server, auf dem Lobby und SMP dieselbe Welt haben, gab es in keinem Modus Schaden (nicht nur in
  Hardcore). Seitdem gilt der Lobby-Schutz bei geteilter Welt nur für Spieler im Lobby-Modus (`ModeListener.safe`).
  Schaden in Hardcore gibt es in der Welt `hardcore` (nach `/rtp`), nicht auf der Spawn-Plattform `spawn_hardcore`.
