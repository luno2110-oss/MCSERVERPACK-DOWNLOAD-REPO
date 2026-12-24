# Pilot: Juwelenshop in SMP, Survival und Skyblock (UI 2.0)
Zurück: [[UI-Neu Start]] · Vorgänger: [[Pilot PvP]] · Feature: [[Shops und Währungen]] · Menü: [[Juwelenshop-Dialog]]

Archiv von ChatGPT Astra (23.12.2026): `Kuby-Juwelenshop-Upgrade-Claude.zip`. „Nur dieser Shop wird neu gestaltet. Bugfenster und
Vermögensrangliste bleiben unverändert.“

## Wo es liegt
- Seit 24.12.2026 in `main` (Luca: „passt“), ohne das Effektarchiv V2. Testzweig war `ui2-juwelenshop-upgrade` (mit V2).
- `gui/JewelShop` ist der gemeinsame Ablauf (Auswahl, Kauf in zwei Klicks, Verschenken, Quittung), `gui/JewelPages` zeichnet,
  `ui/JewelUi` ist der Stift dafür. Je Modus eine Klasse mit den Artikeln: `gui/JewelShopScreen` (SMP), `shop/SurvivalShop`
  (KubySurvival, ersetzt auch `ShopCanvas`), `shop/SkyblockShop` (KubySkyblock, neu). Ohne Pack bleibt der Truhen-Shop.
- Mengenrabatt: `service/ShopPricing`, Config `jewelshop-mengenrabatt` (3 = 3 %, 5 = 5 %, 10 = 10 %, 25 = 15 %). Läuft eine
  Preisaktion, gilt der höhere Prozentsatz, nie beide.
- Battlepass „Premium +“: `jewelshop-smp.battlepass-plus` (2.200, Upgrade 1.450, 25 Stufen). `BattlepassService.buyPack` prüft,
  bezahlt und schaltet in einem Schritt frei. Einmal je Saison.
- Grafiken: `tools/build_ui2_jshop.py` (Teile in `tools/assets/ui2/jshop/`), Schriften `k/j0` bis `k/j8`, `k/j36`, `k/j72`, `k/j90`,
  Code-Seite `ui/JewelArt.java` (erzeugt). Läuft in `build_headline.py` mit.
- Bewegungen: Sprites `block/fx/shop/a<n>` (32 px, Blau 252) und `b<n>` (64 px, Blau 251), Art 5 im Text-Shader. Lage und Größe
  stehen auf Bruchteile eines Pixels genau in der ersten Bildzeile. Nur mit Java 1.21.11 sichtbar.

## Feste Plätze
Die Bilder stehen fest, darum haben Ränge, Schlüssel, Pakete und Tokens feste Plätze nach ihrer ID in der Config. Fehlt eine ID, steht
dort „Zurzeit nicht im Angebot“, eine unbekannte ID meldet die Konsole einmal.

## Abweichungen von der Vorlage
- Skyblock-Übersicht hat zusätzlich die Taste „Generatoren und Booster“, sonst wäre dieser Laden nicht mehr zu finden.
- Farmpass hat zusätzlich „Mein Farmpass“ (Monats-Pets) und behält die Daily-Quests in der Liste.
- Hover-Bewegungen gibt es nicht (das Fenster kennt die Maus nicht). Einmalige Bewegungen laufen als ruhige Schleife (9,6 s).
- Aktionen (`angebote`) gelten wie bisher nur im SMP.
- Zeigt der Beschenkte sich nicht mehr online, endet das Geschenk. Es wird nie still für sich selbst weitergekauft.

## Stand
- 24.12.2026: eingebaut. Ohne Server geprüft: 764 Ansichten deutsch und englisch, arm und reich, Bestätigen, Quittung, Geschenk,
  Aktionen, Pass-Zustände, alle Möbel- und Pet-Seiten. Shader im Browser (WebGL) übersetzt. Auf dem
  lokalen Testserver von Luca angesehen und freigegeben, danach in `main`.
