# SMP
Zurück: [[Welten und Modi]]

- PvP-Modus mit viel Geld. Addon **KubySMP** (Kampf, Duelle, Kopfgelder, Trophäen/Ligen, Turniere, Raid-Versicherung);
  über `PvpApi` vom Kern getrennt.
- Befehle: `/duell`, `/turnier`, `/bounty`, `/bounties`, `/rank` (Mein Rang, bis 23.12. `/trophaeen`), `/versichern`, `/rtpqueue` (Duo-RTP),
  `/battlepass`, `/ranking`, `/xpshop`, `/kristaltrade` (Ancient Debris → End-Kristalle).
- Werte: Raid-Versicherung max 50.000 Auszahlung, 1 Auszahlung/Tag, nur selbst gesetzte Kisten; Trophäen Nullsumme
  mit Kill-Sperre gegen Farmen.
- **Stats** (`/skills`, 14.12.2026, Lucas Wunsch, „nur für SMP“): acht Werte mit Kuby-XP steigern, zweiter Klick
  bestätigt. Je Wert 5 bis 12 Stufen (Luca). Stärke (+2 %/Stufe, 12), Verteidigung (+1 Rüstung, 6), Leben (+1 Herz, seit 19.12. 5 Stufen = halbe Leiste, als Wächter 10 =
  eine ganze Leiste, Lucas Grenze), Geschwindigkeit (5 Stufen, Ende = Speed II, Luca: „Speed 2 oder 3“), Ausdauer (10,
  Hunger-Vorrat bis zu einer zweiten Hungerleiste, Lucas Idee), Lungenvolumen (8, 3x Luft), Flugkunst (12, Elytra höchstens
  1,75x, Lucas Grenze seit 15.12., vorher 7 Stufen und 1,25x; kein Schub über 6 Blöcke/Tick), Abbautempo (9, +45 %, meine Idee). Wirkt nur im SMP (flüchtige Attribut-Modifikatoren), **nicht in Duellen und Turnier-Matches** (Luca 14.12.). Code `KubySMP` `SkillService`, `SkillScreen`.
  - **Lauftempo wählbar** (15.12.2026, Luca: „Aus oder Speed 1“): Knopf „Umschalten“ unten im Stats-Fenster (Truhe: Zucker auf Platz 24) und `/skills tempo aus|speed1|speed2|voll|1-5`. Reihe: Aus, jede gekaufte Stufe (+8 %), Speed I (+20 %) ab Stufe 3, voll, wieder Aus. Gespeichert als `tempo` (Prozent) in skills.yml; ein neuer Tempo-Kauf setzt wieder auf voll.
  Kosten 500 bis 35.000 XP je Stufe. Stand: im Spiel zu prüfen (Elytra-Gefühl, Vorrat-Anzeige).
  - **Klassen + Schwertmeister + Bogenschütze** (15.12.2026, Luca, Vorschlag bestätigt): fünf Klassen je zwei Priority-Skills
    (Krieger Stärke/Schwertmeister, Jäger Bogen/Tempo, Wächter Verteidigung/Leben, Bergmann Abbau/Ausdauer, Entdecker
    Flug/Lunge). Ohne Grenze +3 Bonusstufen, mit Lucas Grenze 30 % Rabatt; Tempo-Bonus bis Speed III (Luca). Wahl beim
    ersten `/skills` bzw. `/skills klasse`; 2 Wahlen gratis, dann 550 Juwelen, `kuby.rank.warrior` gratis mit 1 h Pause.
    Bluten 3 s, max. 1,5 Herzen/s (Luca: erst 2,5, dann „schwächer“), kann töten, auch Mobs. Fenster 42-px-Karten,
    passt ohne Scrollen. Speicher: `klasse`, `wechsel`, `wechsel_zeit` in skills.yml.
- **Spawner-System** (15.12.2026, Luca: „Smartspawner-Prinzip im Skyblock-Generator-Style“, nur SMP): Spawner lassen keine
  Mobs frei, Drops und Erfahrung landen im Lager (Rechtsklick, `/spawner`). Stapeln bis 64, Stufen 1–10 (Geld), Silber/Gold/
  Diamant (Juwelen; Gold/Diamant verkaufen automatisch erst bei vollem Lager, Luca), Abbau nur mit Behutsamkeit (Stapel, Stufe, Qualität bleiben im Item), gehört Setzer + SMP-Team,
  alle Spawner umgestellt (auch Dungeons, Luca). Code Kern `spawner/*`, Daten `spawners.yml`, Werte `spawner.*`. Bilder
  `tools/build_spawner_art.py` warten auf Lucas Freigabe. 19.12.: Limit 7 normal / 3 veredelt (+ Rang), „Alle aufwerten“, Filter,
  Trichter, Klick auf Lager-Feld nimmt Items, Spawner-Drops bringen beim Verkauf nur 25 % (auch im Shop, markiert `spawner_drop`). Stand: im Spiel zu prüfen (Preise, Tempo).
  23.12.: Menüs in UI 2.0 (in `main`), siehe [[Pilot Spawner]].
- Kits Mitglied (30 Min), VIP, Ultimate, Warrior, Legend (bis 240 Min). Siehe [[Ränge und Kits]].
- Duelle, Turnier und Trophäen (Mein Rang, Belohnungen, Rangliste) seit 23.12. in UI 2.0 (in `main`), siehe
  [[Pilot PvP]].
- **Ranglisten-Tafeln in der Welt** (23.12.2026, Luca, Vorbild drei Bildschirmfotos eines anderen Servers): Spielzeit
  (alle Modi), Trophäen und Teams (nur SMP-Teams, Summe der Trophäen aller Mitglieder). Plätze 100/10/100, 10 je Seite,
  ZURÜCK/WEITER je Spieler, unten der eigene Platz mit Abstand zu Platz 10 oder zum nächsten Platz. Nutzt die Daten von
  `PlaytimeService`, `StatsService` und `TeamService`, keine eigene Zählung. Aufstellen: [[Admin]]. Code `board/*`,
  Werte `tafeln.*`. Nur vorhandene Schriften, keine neuen Pack-Grafiken. Bedrock: einfacher Text, antippen blättert
  (nie auf Bedrock getestet). Seit 24.12.: von hinten steht eine eigene Rückseite, die eigene Zeile unter „DEIN PLATZ“
  ist zentriert (beides Lucas Wunsch), Einstellen im Menü `/kp editor tafeln`.
- Menü: rote Kacheln (Duelle, Turnier, Trophäen, Versicherung, Stats, Battlepass, Duo-RTP). Guide `/guide` (12 Seiten).
- Prüfung auf Exploits v1.42 (Kampf-Logout-Dupe, Markt, Orders, Kristall-Tausch, Versicherung behoben).
- Stand: Test im Spiel offen (Beta-Checkliste: Kampf, Duell, Turnier, Kopfgeld, Versicherung, Trophäen, Handel).

Verwandt: [[Battlepass und Skypass]] · [[Shops und Währungen]]

## Bankkonten (23.12.2026)
Luca: „für SMP noch ein Bankkonto system ohne Heirat“. Zweig `ui2-smp-bank`, wartet auf Lucas Test.

- `/bank` und `/konto` öffnen im SMP die SMP-Bank, im Survival wie bisher das Ehe- und Freundeskonto. Eigene Datei
  `plugins/KubySMP/smp-bank.yml`, eigenes Geld (nur SMP), kein Bonus für Verheiratete, kein Farmpass-Bonus.
- Werte (`smp-bank` in `config.yml`): 2 Konten je Spieler, 5 Leute je Konto, Einladung gilt 24 Stunden.
- Rechte: Alle Mitglieder zahlen ein und heben ab. Einladen, Entfernen, Umbenennen und Auflösen darf nur der Besitzer.
- Austritt: Das Geld bleibt auf dem Konto. Geht der Besitzer, übernimmt das älteste Mitglied. Wer allein ist, löst auf.
- Auflösen: gleiche Anteile, der Rest geht an den Besitzer. Wer nicht da ist, bekommt es beim nächsten Besuch im SMP.
- Gesperrt im Duell, im Kampf, beim Handeln und in der Boss-Arena. Beim Tod schützt das Konto nichts, weil man im SMP
  dabei kein Geld verliert.
- Code: `kubysmp/bank/`. `BankLedger` ist das Kontobuch ohne Bukkit, `BankCheck` prüft es (auch einzeln startbar),
  `BankService` verbindet es mit dem Server, `BankPanel` zeichnet, `BankMenus` reagiert auf Klicks.
- Buchung in drei gespeicherten Schritten: vormerken, Geldbeutel ändern, abschließen. Nach einem Absturz entscheidet eine
  Buchungsnummer in den Spielerdaten, ob die Buchung zählt. Ist die Datei kaputt, sperrt sich die Bank und lässt sie liegen.
- Bankier: `/kp smpbank bankier` und `/kp smpbank entfernen`. Die Kachel im Hauptmenü nutzt noch das Münzbild.

## XP-Quellen erhöht (19.12.2026)
Tester: XP zu schwer. `xp-sources` etwa x3 (Diamant 40, Eisen 6, Zombie 4, Enderman 12 …), fehlende Quellen ergänzt
(Deepslate-Erze, Kupfer, Spinnen, Plünderer, Warden …), dazu 10 XP pro aktiver Minute (`xp-sources.per-minute`, gilt
auch in Skyblock). Bestehende Server übernehmen die Werte einmal (Merker `xp-sources.stand-1912`).

## Legendäre Waffen (20.12.2026)
Luca wollte Drachenklinge (Lifesteal, Artefakt des Drachenreichs), Götterhammer (Mace) und Kraftschwert, nur SMP, jede
nur einmal auf dem Server; Werte, Abklingzeiten und Bedienung durfte ich festlegen. Code: KubySMP `waffen/`, Befehl
`/waffe`. Jede Ausgabe vergibt eine neue Instanz-ID, ältere Stücke zerfallen beim Benutzen. Waffen auf dem Boden sind
unzerstörbar und fallen nicht ins Nichts. Blöcke „fliegen“ nur als Bild (FallingBlock ohne Platzieren), die Welt bleibt
heil. Bedienung: Rechtsklick = erster Angriff, Schleichen + Rechtsklick = zweiter, F = Ult (Drachenklinge), Schleichen
halten = Super Jump (Hammer). Alle Werte stehen oben in `WaffenListener.java`. Markierung der Träger: Locator-Bar-Symbole über `/waypoint modify … style set kuby:…` (Pack `assets/kuby/waypoint_style/`), Klinge = Totenkopf, Hammer = blutende Krone und rotes Leuchten (Team-Farbe auf jedem Scoreboard, die Seitenleiste nutzt eigene Scoreboards), Kraftschwert = roter Totenkopf mit Krone und roter Lichtstrahl alle 10 Minuten. Nachgeschärft 20.12.: Fähigkeiten treffen alle Mobs/Tiere (nicht Dorfbewohner, eigene Haustiere, NPCs ohne KI); Admin-Modus testet ohne Abklingzeiten (`Waffen.admin`, `/waffe test …`); Blöcke werden echt herausgerissen und nach 30 s wiederhergestellt. Hammer-Geschichte: Kulturgut der alten Blitzgötter, Himmel gegen Dämonen, Berge spalten. 2. Runde 20.12.: Kraftschwert Dark Sprint + Ult Holder of the Hill (8 Kills), Hammer-Ult Revenge from the Sky (5 Kills); Zähler `hammer.ult`/`kraftschwert.ult` in waffen.yml. Offen: Texturen, wie man sie bekommt.

## Herobrine-Bosskampf (20.12.2026)

Nach dem ersten Kampf aus „Gumbo's Herobrine Map“ (Luca: alle Mechaniken behalten, nur „das Potential von einem
Plugin ausnutzen“; die Giga-Herobrine-Phase fand er goofy, sie fehlt bewusst). Code: `KubySMP/.../boss/`
(BossArena = Welt `<smp-welt>_boss` + Arena + Teilnehmer, Herobrine = Kampf, BossAltar = Ritual, Stalker = Spuk vorher,
BossListener, Befehl `/boss herobrine`). Die Arena ist Gumbos Bauwerk und **darf nicht ins öffentliche Repo**: die
Strukturdatei `herobrine_arena.nbt` wird privat geliefert und von Hand nach `plugins/KubySMP/boss/` gelegt.
Altar = Creepypasta-Altar (bemooster Bruchstein, Netherrack, 8 Gold, 4 Redstone-Fackeln, anzünden); Gumbo musste
dafür einen Kaktus-Trick nutzen, das Plugin prüft den Altar direkt. Stalker läuft nur für Spieler, die Herobrine noch
nicht besiegt haben (`boss/zustand.yml`). Statt Gumbos Giga-Phase (Luca: zu goofy) und seiner Fake-Spawn-Falle:
falscher Sieg, dann Blut-Herobrine in einer blutrot gefärbten Arena (nur Anzeige für die Kämpfer) mit den Angriffen der
Drachenklinge (nur eigene Angriffe, damit sie sich anders spielt) und Karmesinwald-Biom statt Wirrwald (Gumbo nutzte das
Wirrwald-Biom für den blauen Nebel). In der Arena kämpft jeder mit demselben Kit (eigene Sachen gesichert in `boss/inventare/`, kommen danach zurück),
alles andere ist gesperrt (Befehle außer /boss, Kisten, Menüs, Drop, Aufheben). Beute: der letzte Treffer in Phase 1
bekommt den Götterhammer (später den verzauberten Mace), PvP bleibt an, beim Tod fällt sie, wer sie nach dem Sieg trägt,
behält sie. Erster eigener Sieg 250.000 Coins und 10.000 XP, Wiederholungen 10.000 Coins und 1.000 XP. Skills wirken in
der Arena nicht (`SkillService.active`). Gumbos Arena steht im Biom Seelensandtal (Tag, Regen) unter einer Glaskuppel
(zweite private Datei `herobrine_himmel.nbt`); Flächenangriffe Bodenbeben, Meteorregen, Sternfeld, in Blut Blutnova
und Blutgeysire; 4 Warden, ab 7 Spielern je 2 Spieler einer mehr (max. 6).
Herobrines Angriffe sind Magie und gehen durch die Rüstung (sonst schluckt das Kit mit Schutz IV fast alles).
Seelenbogen (max. 3, von Skelett-Reitern, 40 %): Verfolgungs-Geschosse in 3 Stufen (blau / orange mit Feuer /
violett gegen Elytra-Flieger, zerbricht die Elytra bis zur Landung). Hero Ingots (2–5 je Sieger), Spectrical Orb
(letzter Treffer an Blut-Herobrine), Vorlage, Heronite-Stab und Seelenpfeile, siehe `boss/HeroItems.java`. Sieger fordern ihn mit `/boss herobrine herausfordern`. Offen: Test im Spiel, Erlaubnis von Gumbo, Endlos-Modus.

Bilder der Hero-Items (20.12.): Lucas finale 16-px-PNGs (Hero-Icons-V6) bytegenau, Modelle `kuby:hero/<name>`, Quelle `tools/assets/hero_items/`, Build `tools/build_hero_items.py` (in `build_ui_pack.py` eingehängt). Selbst gezeichnete Entwürfe wollte Luca nicht („normaler Minecraft-Style“), er liefert lieber fertige Bilder.
Munition bleibt knapp (1 Orb = 2 Seelenpfeile), so gewollt (Luca 20.12.). Admin-Test: `/boss herobrine give <Item|alles> [Anzahl] [Spieler]`, Bögen ohne Limit-Zählung.
Raketen-Warnung (20.12.): anvisierte Elytra-Flieger hören einen weichen Lock-on-Ton wie in GTA 5 (nur sie): Pling 0,55 + Bit 0,12, Tonhöhe fest 1,41, Takt Abstand/4 Ticks (2 bis 12). Erst war es reines Bit-Piepen, Luca fand das unangenehm.

Boss-Halle und Schwierigkeiten (20.12., Changelog 2026-12-20e): `/boss` öffnet die Boss-Halle (eigenes Fenster `boss/BossScreens.java`, ohne Pack die Truhen aus `boss/BossMenu.java`):
Siege je Stufe, Bestzeiten, Bestenliste (Siege oder schnellste Zeit), Herobrine erneut rufen mit Schwierigkeitswahl
(Leicht / Mittel / Schwer, darunter /// Unmöglich ///) und die Versammlung (`boss/Versammlung.java`, Anfrage mit
Klick-Beitreten, Gastgeber startet). Werte je Stufe in `boss/Schwierigkeit.java`, Statistik in
`plugins/KubySMP/boss/statistik.yml`. Ab Schwer folgt nach der Blut-Phase **Herobrine Rage** (Flammenstufe, Drachen- und
Enderschwert, viele Teleport-Angriffe, Durch-Dash mit sofortigem Totem-Pop, Wandsprünge, Umkreisung, Ultimates
Enderbruch und Tausend Hiebe). Unmöglich beginnt direkt in der Blut-Phase mit Wither-/Wächter-Wache. Luca will, dass
Herobrine in der Rage „richtig Druck macht“: wenig Pausen, jeder Spieler wird aktiv angegriffen. Ausgleich: „Geschenk der Götter“ nach jedem Stufensieg (5 Totems, je 1 Trank, Goldäpfel auf 32 wenn unter 10, volle Heilung), ab Rage Netherite statt Diamant (`BossKit.geschenk`). Herobrines Streitkolben (21.12., `boss/HeroStreitkolben.java`): Rechtsklick 3 Seelen-Geschosse, Schleichen + Rechtsklick Himmelssprung mit Blitz, F nach 6 Kills Ult „Rage“ (Feuer-Geschosse, Sprung lädt schneller); jeder bekommt ihn nur einmal. Belohnung je Stufe fest in `Schwierigkeit` (Leicht 50k/5.600 XP bis Unmöglich 1,2 Mio./85.000 XP + 5 Keys + 1.100 Juwelen), bei jedem Sieg. Enderschwert (21.12.): vierte legendäre Waffe (`waffen/Enderschwert.java`), letzter Treffer beim ersten Sieg über die Rage; Telekette, Teleport-Schritt, Schwerkraft, Ults Enderbruch/Tausend Hiebe, Nachteil Wasser. Flares (21.12.): Elytra-Verzauberung per Buch (XP-Shop, Legendäre Kiste, `/boss flares`), jedes F im Flug zündet eine Flare (16 im Magazin, 1 min nach der letzten wieder voll), je Flare 7/8 Chance, dass ein Seelenbogen-III-Geschoss ihr folgt. Neue Shop-/Kisten-Einträge kommen nur mit einer neuen config.yml auf den Server (vorhandene Server-Config wird nicht ergänzt). Legendäre Waffen dürfen in keinen Container (`LegendaerSperre`), Markierung zählt fürs ganze Inventar (Luca 21.12.). Seelenbogen III (21.12.): Lock-on wie der Stinger in GTA 5 (aufschalten, dann schießen; ohne Lock geradeaus), Geschoss 2,6 Blöcke/Tick, Reichweite 150 Blöcke; Testmodus `/boss raketentest abschiessen|ziel`. Kadmin › Seelenbogen stellt Tempo, Schaden, Reichweite und Abriss-Winkel (zu scharfe Kurve = Lock reißt ab, Standard 60°) ein (`seelenbogen.stufe3.*` in der KubyCore-config).- Killserie (21.12.2026, Luca): nach 5 gewerteten Kills ohne Tod gibt jeder weitere Kill Stärke II (1:30) und Regeneration II (5 s). `KubySMP CombatListener.streak`, config `pvp.killstreak.*`, im Einstellungs-Menü „Kampf & Trophäen“ (zum Testen „Killserie ab“ auf 1). Tod und Ausloggen setzen zurück.
- Admin-Reset (21.12.2026): `/boss herobrine reset <hammer|enderschwert|besiegt|streitkolben|stats|alles> [Spieler|alle] [bestaetigen]`. hammer/enderschwert machen die einmalige Beute wieder frei (zustand.yml), besiegt = Altar-Freigabe, stats = statistik.yml. Für alle Spieler nur mit „bestaetigen“.
- Seelenbogen III beschleunigt (21.12.2026): Start-Tempo 12 Blöcke/s, quadratisch in 2 s auf 52 (Kadmin: Start-Tempo, Anlauf, End-Tempo). Lenkung skaliert mit dem Tempo, damit langsam auch weniger wendig heißt.
- Überschallknall (21.12.2026): ab `seelenbogen.stufe3.boom-tempo` (40) einmal Ringe quer zur Flugrichtung, SONIC_BOOM, Knall; danach Kondensstreifen.
- (entfernt 21.12.2026) Pulsive Boost: zweite Elytra-Verzauberung, exklusiv mit Flares (`PulsivBoost.java`, Keys `kubysmp:pulsiv`, `pulsiv_buch`, `heronite_rakete`). Heronite-Rakete: 8 Raketen + Spectrical Orb = 3, Rechtsklick im Flug = Stoß mit `SeelenBogen.schockwelle`, 90 s Cooldown, max 3 im Inventar. Hinweis: neue XP-Shop- und Kisten-Zeilen kommen auf bestehenden Servern erst, wenn die Listen in der Server-config ergänzt werden.
- (entfernt 21.12.2026) FE-15 Elytra: Flares + Pulsiv zusammen (Key `kubysmp:fe15` = "nr:uuid"), 22 Flares (`SeelenBogen.flaresMax`), 5 Raketen (`PulsivBoost.maxRaketen(p)`), max 5 auf dem Server (`fe15.yml`). Legendäre Kiste Gewicht 0.1, `CrateService` nimmt seitdem Kommazahl-Gewichte. Zweiter End-Boss soll sie später vergeben.
- (entfernt 21.12.2026, Luca: „stört nur“) Elytra-Überschall: `boss/ElytraKnall.java`, Tempo aus Strecke je Tick (Player#getVelocity stimmt im Flug nicht), Knall über `SeelenBogen.schockwelle`, Grenze `elytra-knall.tempo` 38 b/s. Pulsive Boost und FE-15 hat Luca am selben Tag wieder verworfen.
