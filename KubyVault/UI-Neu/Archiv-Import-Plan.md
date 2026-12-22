# Archiv-Import-Plan
Zurück: [[UI-Neu Start]] · Technik: [[UI-Technik für das Archiv]] · Liste: [[UI-Inventar]]

Ablauf für den Agenten, sobald das neue UI-Archiv von ChatGPT da ist (Zwischenphase ab 21.12.2026).

**Seit 22.12.2026** liefert ChatGPT Astra Menü für Menü ein eigenes Archiv (Kreislauf in [[UI-Neu Start]], Maße in
[[Anforderungen an das Archiv (für ChatGPT)]]: 360 × 288, dreifache Dichte). Einbau wie bei [[Pilot Hauptmenü]]; die
Maße in Schritt 3 und die Prüfliste unten (390 breit, keine eigene Schrift) gelten nur noch für alte Menüs.

## Regeln
- **Erst lesen, dann bauen.** Vor dem ersten Bild diese Notizen lesen: [[UI-Neu Start]], [[UI-Technik für das Archiv]],
  [[UI-Inventar]], [[Menü-System]], [[Menü-Übersicht]], [[Grafik-Stil]], [[Lektionen]], [[Vorlieben]].
- **Nichts ins Pack ohne Freigabe von Luca.** Erst Vorschau (Kontaktbogen oder nachgebautes Menü als PNG), dann Okay,
  dann einbauen.
- **Das Archiv ist Vorlage, nicht Gesetz.** Passt etwas technisch nicht (größer als 256 px, Hover, Scrollen,
  Verläufe, eigene Schrift), nehmen wir die nächstbeste Lösung und schreiben die Abweichung hier auf.
- **Repo ist öffentlich:** Lizenz und Herkunft prüfen. Keine fremden Marken, Logos oder Namen (siehe [[Referenzen]]).
  Das rohe Archiv kommt nicht ins Repo, sondern als Release-Anhang oder in `tools/assets/ui_neu/`, nur mit dem, was
  wir wirklich nutzen.
- **Ein Menü nach dem anderen**, nicht alles auf einmal. Nach jedem Menü: Server-Test, SELFTEST mit 0 Fehlern,
  LAYOUT ohne Auffälligkeiten, `tools/check_fonts.py`.

## Es darf sich viel ändern (Luca, 21.12.)
Das Archiv ist nicht nur ein neuer Anstrich. Aufteilung, Knöpfe, Farbwelten und ganze Menüs dürfen anders werden.
Dabei gilt:
- **Keine Funktion geht verloren.** Jeder Knopf und jede Klickfläche aus [[UI-Inventar]] braucht im neuen Entwurf
  einen Platz, oder Luca entscheidet ausdrücklich, dass sie wegfällt. Das kommt als Abgleich in [[Archiv-Inhalt]].
- **Der Code richtet sich nach dem Entwurf, nicht umgekehrt.** Wo die neue Aufteilung mehr verlangt (neue Seiten,
  andere Reiter), wird der Bildschirm im Code umgebaut. Nur technische Grenzen (Abschnitt 1 in
  [[UI-Technik für das Archiv]]) sind fest.
- **Alte Bausteine bleiben, bis kein Menü sie mehr braucht.** Danach räumen wir `KitData` und das Pack auf.
- Das Inventar ist eine Momentaufnahme. Nach jedem Umbau `python3 tools/ui_inventar.py` neu laufen lassen.

## Schritte
1. **Archiv sichten:** Ordner auflisten, je Datei Größe in px, Zweck und Menü notieren. Das Ergebnis kommt nach
   `KubyVault/UI-Neu/Archiv-Inhalt.md` (Tabelle: Datei, Größe, Art, Menü, passt ja/nein, Grund).
2. **Gegen das Inventar abgleichen:** Für jedes Menü aus [[UI-Inventar]] prüfen, ob das Archiv einen Entwurf hat.
   Was fehlt, kommt als Liste in [[Archiv-Inhalt]].
3. **Maße prüfen:** Breite 390, Höhe 288 oder 330, Knöpfe 22 und 16 px, Balken 7 px, Icons 16 und 32 px, Teile ≤ 256 px.
   Abweichungen mit Vorschlag notieren.
4. **Bausteine zuerst:** Farbwelten, Kästen (Farbsatz oder 9-Slice), Knöpfe, Balken und Icons ins Kit
   (`tools/build_kit.py`, `BOXES`/`BUTTONS`/`BAR_FILLS`; Vorlagen nach `tools/assets/ui_neu/` mit eigenem Builder wie
   `build_settings.py`). Danach wird `KitData.java` neu erzeugt, und neue Enum-Namen stehen bereit.
5. **Pilot-Menü:** ein kleines Menü komplett umsetzen, z. B. Einstellungen oder Homes. Vorschau an Luca, dann
   Freigabe.
6. **Familien nacheinander** (Reihenfolge mit Luca absprechen): Hauptmenü → Shop/Juwelenshop/XP-Shop → Pässe →
   Fortschritt (Quests, Erfolge, Spielzeit, Bestenlisten) → Modus-Menüs (SMP, Survival, Skyblock) → Casino → Kadmin.
7. **Truhen-Hintergründe** zum Schluss (`build_chest_bg.py`, neue Farbwelten hinten an `THEMES` anhängen).
8. Nach jedem Schritt: TASKLISTE, Changelog (nur sichtbare Änderungen) und Vault pflegen, `tools/ui_inventar.py`
   neu laufen lassen.

## Zuordnung: Menü → Code
Die vollständige Liste mit Bausteinen steht in [[UI-Inventar]], Befehle und Farbwelten in [[Menü-Übersicht]].

| Familie | Haupt-Dateien |
|---|---|
| Hauptmenü, Modus-Wahl | `gui/MainScreen`, `gui/ModeSelectScreen` |
| Einstellungen, Info-Leiste | `gui/SettingsScreen`, `gui/InfoBarScreen` |
| Hilfe, Guide, Regeln, Changelog, Einführung | `service/SurvivalHelp`, `gui/GuideScreen`, `gui/RulesScreen`, `gui/ChangelogScreen`, `intro/IntroScreen` |
| Shops | `gui/JewelShopScreen`, `gui/XpShopScreen`, `gui/ShopItemScreen`, Survival `shop/ShopCanvas`, Skyblock `SkyShopScreen` |
| Pässe | `gui/BattlepassScreen` (Battlepass und Skypass), Survival `farmpass/FarmpassScreen`, `angeln/AngelPassScreen` |
| Fortschritt | `gui/ProgressScreens`, `gui/PlaytimeScreen`, `gui/TopListScreen`, `gui/DailyScreens`, Survival `quests/QuestScreen` |
| Profil, Freunde, Team, Homes | `gui/StatsScreen`, Survival `stats/ProfileScreen`, `gui/FriendsScreen`, `gui/TeamScreen`, `gui/HomesScreen` |
| Kisten, Cosmetics | `gui/CrateScreens`, `gui/CosmeticsScreen`, `gui/KitPreviewScreen` |
| Handel, Börse, Cookie | `gui/TradeScreens`, `gui/TradingScreen`, `gui/KristalTradeScreen`, `cookie/CookieScreen` |
| SMP | `gui/SmpScreens`, `gui/RtpScreen`, `gui/SkillScreen`, SMP `boss/BossScreens`, SMP `gui/SkillScreen` |
| Survival | `claim/ClaimScreen`, `jobs/JobScreen`, `pets/PetScreen`, `shops/WarpScreen`, `marry/MarryScreens`, `angeln/*` |
| Skyblock | `IslandScreen`, `IslandExtraScreen`, `GeneratorScreen`, `OneBlockScreen`, `StageScreen`, `SkyScreen`, `ItemListScreen` |
| Casino | `casino/CasinoScreens`, `casino/ChipShop`, `casino/Losbude`, `casino/WheelScreen`, `service/CasinoAdmin`, `gui/TechnoScreen` |
| Beta, Support | `beta/BugScreen`, `beta/FeedbackDialog`, `support/SupportScreen` |
| Team-Bereich | `staff/StaffScreen` (Kadmin-Start), `staff/KadminScreens` (Seiten-Baukasten `Page`/`Row`/`Btn`) |
| Truhen | 80 `GuiMenu`-Klassen, Hintergründe `ui/ChestBg` |

## Benennung
- Ordner im Archiv je Familie, Dateien `<familie>_<teil>[_<zustand>].png`, zum Beispiel `shop_box_head.png`,
  `shop_btn_buy_on.png`, `shop_icon_emerald_32.png`.
- Neue Kit-Namen in `KitData` mit Präfix der Familie (wie heute `JS_`, `QU_`, `HB_`), damit nichts kollidiert.
- Zustände: `_on` (aktiv), `_off` (aus), `_dis` (gesperrt), `_hl` (hervorgehoben).

## Prüfliste vor jedem Einbau
- [ ] Teil ≤ 256 × 256 px, RGBA, harte Kanten
- [ ] Maße passen zu [[UI-Technik für das Archiv#3. Feste Maße]]
- [ ] Ebenen richtig (verschachtelte Kästen `Z_BOX + 1`)
- [ ] Kein Hover, kein Scrollen und keine eigene Schrift nötig
- [ ] Englische Texte passen auch (Server ist zweisprachig, `I18n`)
- [ ] Ersatz ohne Pack und für Bedrock funktioniert weiter
- [ ] Freigabe von Luca

Verwandt: [[Menü-System]] · [[Pack-Aufbau]]
