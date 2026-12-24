# Offene Wünsche (Stand 13.12.2026)
Zurück: [[🏠 Start]]

Reihenfolge nach Absprache; vor jedem Punkt kurz mit Luca abstimmen.

## Beta-Vorbereitung
Was für den Start noch fehlt, klärt Luca. Upload separat und nur mit Okay ([[Server und Deploy]]).

## ~~Wumpus-NPC: Animation fehlt~~ (umgesetzt 13.12.2026, Luca prüft im Spiel)
Luca: „Die animation vom Wumpus NPC fehlt“. Ursache: Das Modell hat eine Animation (3,3 s), die Statue war aber ein
einziges starres Item-Modell. Jetzt besteht der Wumpus aus 13 Teilen, die der Server nach der Animation bewegt
(Schleife mit weichem Übergang). Siehe [[NPCs und Personal]].

## ~~Größe und Position präziser einstellen~~ (umgesetzt 13.12.2026, Luca prüft im Spiel)
Luca: „Das ich die Größe und Position Präziser im Menü anpassen kann“, auf Nachfrage: „Es gibt doch schon ein Menü
beim Editor, ich würde sagen erweitere es einfach“. Umgesetzt im „Bewegen“-Menü des Casino-Admins (auch im Editor
unter Welt → „Casino-Teile verschieben“): Schritt 0,01 bis 5, Drehschritt 1°/5°/15°/90°, Größe „fein“ (ein Zehntel),
„Eintippen“ für genaue Werte. Baustein `ui/FineTune.java`, kommt als Nächstes ins Kisten-Menü. Siehe [[Casino]].

## Weltbosse für die legendären Waffen (20.12.2026, zukünftiges Projekt)
Luca: Wie Spieler an Drachenklinge, Götterhammer und Kraftschwert kommen, plant er noch selbst („Event oder Boss“).
Bis dahin nur `/waffe gib`. Mein Vorschlag (20.12.): je Waffe ein Boss (Uralter Drache, Donnerkönig, Blutritter),
erscheint nur, wenn die Waffe frei ist; Ankündigung 10 Min. vorher mit Ort, Bossleiste, skaliert mit Spielern, Waffe an
den meisten Schaden; Waffe kehrt nach 7 Tagen ohne Login des Trägers zurück; Samstag 20 Uhr oder `/waffe boss`.

## Herobrine Infinity (Endlos-Modus) (20.12.2026, später)
Luca: Stufe nach der Rage (nur Unmöglich): Herobrine wird immer stärker und schneller, mehr, verschiedenere und
stärkere Mobs, Angriffe werden irgendwann kombiniert. Eigene Bestenliste: wer die meisten Stufen schafft. „Erstmal nur
die Rage-Stufe“ – Rage ist gebaut (2026-12-20e), Infinity kommt später (Code: `boss/Herobrine.java`, Statistik
`boss/BossStats.java`).

## Magische Schmiede (19.12.2026, verschoben)
Luca: Effekte auf Rüstungen über einen eigenen Tisch (eigenes Rezept, eigenes Fenster), bezahlt mit XP, Coins oder
Juwelen, jeder Effekt mit Stufen. Leder bis Eisen 1 Effekt, Gold und Diamant 2, Netherit 3. Nicht zu stark, Effekte
sollen sich kontern. Mein Vorschlag (19.12.): Rezept Amethyst/Obsidian/Schmiedetisch/Diamant/Kristallblock; Effekte
Vitalität, Pfeilschutz, Blutstiller, Standfest, Dornenhaut, Erholung, Feuerseele, Leichtfuß (Stiefel), Tiefatem (Helm),
je 3 Stufen mit Gesamtgrenze über die ganze Rüstung; Stufe 1 XP, 2 Coins, 3 XP+Coins oder Juwelen; nicht in Duellen.
Offen: welche Modi, Effekte für Waffen, Preise, Rezept. Luca: „erstmal verschieben“.

## ~~Casino auch im SMP~~ (umgesetzt 21.12.2026, Luca prüft im Spiel)
Luca: „das Casino soll es auch in SMP geben. Es soll kein Survival Only ding bleiben die Konten von Survival und SMP
teilen sich nicht. aber nur konten.“ Also: Casino im SMP spielbar, **Chip-Konten je Modus getrennt** (Survival und SMP
teilen sich kein Konto), alles andere (Tische, Regeln, Einstellungen) gemeinsam. Luca 21.12.: „Gleiches Gebäude“ → umgesetzt: SMP-Spieler
kommen mit /casino ins selbe Casino, eigenes Konto `chips-smp` in casino.yml, bleiben auf dem Gelände
(`casino/SmpCasinoGuard.java`), im Casino kein Moduswechsel. Siehe [[Casino]].

## ~~Am Spawn keine Items droppen~~ (umgesetzt 21.12.2026, Luca prüft im Spiel)
Luca: „ich möchte nicht das man als normaler spieler Items am Spawn Dropen kann. aber das soll etwas für später
sein“. Normale Spieler dürfen am Spawn nichts fallen lassen (Team schon). Umgesetzt in `listener/SpawnWorldListener.java`: Q-Drops gesperrt in
Spawnwelten, Lobby und im Radius `spawn.drop-radius` (Standard 40, 0 = aus, Kadmin › Einstellungen › Kampf) um den
Spawn jedes Modus; `kuby.admin` und `kuby.staff` ausgenommen. Beim Tod fallen Items weiter.

## Kisten-Menü
Ein **komplettes Admin-Menü für jede Kiste**, in dem sich *alles* anpassen lässt:
- Inhalte und Chancen (Items aus dem Inventar hineinlegen, Chancen ändern)
- Größe, Drehung, Position (x/y/z in kleinen Schritten), Modell
- Hologramm: Text, Höhe, an/aus
- Schlüssel, Animation
- **Beim Öffnen verschwindet das Hologramm über der Kiste und kommt am Ende des Zuges wieder.**
Siehe [[Kisten]].

## ~~Bug-Fenster polieren~~ (umgesetzt 13.12.2026, Luca prüft im Spiel)
Luca: „ich weiß es soll nur einen technischen Nutzen erfüllen, aber ich hasse unfertige Dinge.“ Umgesetzt: vier
Reiter, Meldungen als Karten mit Status-Symbol, Bestenliste mit Podest, Belohnungen mit Abzeichen. Feedback abwarten.
Siehe [[Beta]].

## Ränge, die nicht verkauft werden
Luca hat Ränge gesehen, die nicht zum Verkauf stehen. Geprüft: alle 8 Spieler-Ränge (VIP–Legend, Platin–Netherit)
haben einen Kauf-Befehl. **Offen:** welche Ränge Luca meint (Screenshot erbeten).

## Alte Menüs mit eigener UI
**22.12.2026:** Entwürfe kommen ab jetzt von ChatGPT Astra, Claude setzt um (Kreislauf in [[UI-Neu Start]]). Gilt auch
für das Kisten-Menü und das RTP-Menü.

**14.12. (Luca, wörtlich):** „Dem Sellmulti fehlt noch ein Menü und das Meta menü sieht sehr Unpassend aus“ → zuerst
diese beiden: Sell-Multi bekommt ein eigenes **Custom-UI-Fenster im Kuby-Stil** (Präzisierung Luca: „Dem Sellmulti fehlt noch ein Custom UI menü“; **erledigt 14.12.2026, lokale Session: `gui/SellMultiScreen.java`**), Wochenmeta-Menü neu gestalten (passend zum Rest).

**21.12.2026 (lokale Session):** Wochen-Meta neu als Markt-Wahltafel mit Siegerpodest (`ExtraScreens.meta`),
Abholbox als Paketlager-Fenster (`gui/AbholboxScreen.java`), Teleport-Effekte (`TeleportEffectScreen`, mit Vorschau)
und Kit-Vorschau (`KitPreviewScreen`). Noch ohne eigenes Fenster: /worth, Markt-Aufträge, Casino-Kasse,
Admin-Menüs (Turnier-Admin, Editoren).

Alte Features ohne eigene Oberfläche bekommen eine: **Sell-Multiplikator (erledigt 14.12.2026: `SellMultiScreen`), Wochenmeta** und weitere (erst Liste aller
Standard-Truhen-Menüs erstellen). **Nicht zu wiederholter Stil – variieren.** Manche Menüs als „normale“ UI, siehe
[[Referenzen#Normale Menüs]].

## Neue Referenzen
Luca hat neue Referenzen, die er zeigen möchte – nach der Beta-Vorbereitung. Ablegen unter [[Referenzen]].

## Java und Bedrock wieder verbinden, mit Simple Voice Chat (14.12.2026, Zukunft)
Luca: Der Server ist erstmal Java-only (Geyser/Floodgate entfernt), weil wir Simple Voice Chat nutzen und keine
Komplikationen wollen. In Zukunft eine Verbindung beider Seiten ansteuern, zusammen mit Simple Voice Chat und dem
Server. Offen: wie Geyser und Voice Chat nebeneinander laufen (exaroton hat nur einen UDP-Port). Siehe [[Bedrock]].

## Hardcore-SMP (21.12.2026, Basis gebaut am 24.12.2026)
Luca am 21.12.: „Hardcore SMP: Tot = 24H Ban“. Am 24.12. neu festgelegt: 3 Leben je Woche, jeder Tod 1 Stunde Sperre,
letztes Leben = gesperrt für die restliche Woche, keine Totems, Belohnung für jede Woche ohne Tod mit Streak.
Die Basis steht im Testzweig `ui2-hardcore-smp`, siehe [[Hardcore SMP]]. Werte bestätigt, Ränge verkürzen die Sperre
nicht (Luca 24.12.: „Nein, für alle gleich“). Offen: Test im Spiel und der Teil DANACH (kein Shop, keine Duelle oder Wettbewerbe, nur Leaderboard für die
Standardwerte).

## Drei kleine Minigames (21.12.2026, Zukunft)
Luca: „3 kleine Minigames: Bedwars / Buildbattle / Murder Mystery“. Eigene Arenen, Warteschlange, Belohnungen.
Offen: Lobby-NPCs, Spielerzahl, Belohnungen (Coins/XP), ob auch für Bedrock.

## Kuby RPG – ein MMORPG (21.12.2026, Zukunft)
Luca: „Kuby RPG - Ein MMORPG“. Großes eigenes Projekt (Klassen, Quests, Dungeons, Level). Vor dem Start mit Luca ein
Konzept abstimmen.

## Weiter offen (älter)
Beta-Willkommen + Rundgang im Aufgabenbereich, Einführung, Cosmetics überarbeiten, Scrollbalken mit Funken,
Kisten-Animationen, Dungeons (Survival), Menü-Icon Beta-Kappe.

- RTP-Menü-Bilder (21.12.2026): Entwurf `tools/build_rtp_art.py` → `tools/assets/rtp/` (Oberwelt, Nether, End-Stadt,
  je 112 x 72 px, Bogen `rtp_bogen.png`). Luca fand sie gut, der Baum im Nether-Bild ist
  korrigiert. Noch nicht im Pack; seit 22.12. offen, ob sie so ins alte RTP-Menü kommen oder Astra das Menü neu entwirft.
