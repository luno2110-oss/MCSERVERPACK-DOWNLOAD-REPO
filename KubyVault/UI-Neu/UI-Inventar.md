# UI-Inventar (automatisch)
Zurück: [[UI-Neu Start]] · Erzeugt von `tools/ui_inventar.py` aus dem Code (nicht von Hand ändern, neu erzeugen). Stand: 21.12.2026.

**75 Dateien mit Dialog-Menüs** (Canvas, Grafik-Pack) mit **156 Bildschirm-Methoden**, dazu **80 Truhen-Menüs** (GuiMenu). Der Server-Test baut daraus 786 Dialog-Varianten.

Spalten: *Bildschirme* = Methoden, die ein Canvas bauen (in Klammern die Überschrift, wenn fest im Code). *Maße* = Breite/Höhe-Konstanten und Dialog-Höhen aus `UiDialog.show`. *Klickflächen* = Anzahl `action(...)` im Code. Stil-Namen = Einträge in `KitData` (siehe [[UI-Technik für das Archiv]]).

## Verwendung der Bausteine über alle Menüs
- **Kästen** (287 verschiedene): GOLD×44, CASINO_DARK×34, GRAY×32, NAVY×27, WOOD_CARD×25, CLOUD_CARD×24, PURPLE×23, STEEL_CARD×18, WOOD×16, STEEL×14, JS_GRAY×12, CLOUD×12, QU_CARD_BROWN×11, JS_GOLD×10, JS_GREEN×9, TEAL×9, RED×9, FELT×8, GREEN×8, FIELD_RED×7, TERMINAL_ROW×7, EMBER_CARD×7, CV_CARD×7, MOSS×7, FIELD_BLACK×6, CASINO×6, SU_GREEN×6, QU_CARD_GOLD×6, TERMINAL×5, FR_CARD×5, JSS_KB×5, QU_HEAD×5, FIELD_GREEN×4, RG_GREEN×4, RG_NAV×4, PAPER×4, CLOVER×4, JS_HEAD×4, PLUM_CARD×4, CV_HEAD×4 … (+247)
- **Knöpfe** (20 verschiedene): DARK×23, GREEN×19, GOLD×19, PURPLE×15, RED_LINE×9, RED×8, TEAL×8, GOLD_LINE×8, H_NAV×5, H_GOLD×2, PURPLE_LINE×2, H_RED, H_GREEN, H_ORANGE, H_GRAY, H_BLUE, H_PINK, TEAL_LINE, BROWN_LINE, GREEN_LINE
- **Kleine Knöpfe** (14 verschiedene): DARK×191, GOLD×87, GREEN×61, GOLD_ON×32, VIOLET×23, GOLD_GRAY×16, TECH×11, TECH_ON×6, SET_BLUE×5, SET_TEAL×3, SET_ORANGE×3, SET_VIOLET×3, SET_GRAY×2, SET_GOLD×2
- **Balken** (9 verschiedene): GOLD×21, CYAN×10, GREEN×10, RED×3, BP_GREEN×2, BP_VIOLET, SP_SKY, BP_GOLD, PURPLE
- **Icons** (101 verschiedene): STAR×33, PAPER×17, EMERALD×16, EXPERIENCE×15, NAME_TAG×15, GRASS_BLOCK×13, GOLD_INGOT×11, BOOK×10, BUNDLE×10, COMPASS×10, CHEST×9, BELL×9, ROULETTE_WHEEL×8, CHEST_BLOCK×8, CLOCK×7, GOLD_NUGGET×7, IRON_SWORD×7, BOOK_PLAIN×7, WRITABLE×6, IRON_CHESTPLATE×6, COMPARATOR×6, BARRIER×5, FEATHER×5, CHIP_GREEN×5, ROD×5, AMETHYST×4, TOTEM×4, SPIDER_EYE×4, DIAMOND_SWORD×4, LILY×4, DIAMOND×3, SPYGLASS×3, SLOT_BIG×3, TRIAL_KEY×3, LEAD×3, OAK_DOOR×3, RED_BED×3, ENDER_CHEST×3, WHITE_BANNER×3, WRITTEN_BOOK×3 … (+61)
- **Mini-Icons** (77 verschiedene): S_CHIP_RED×6, H_RINGS×5, H_PEOPLE×4, S_STAR×3, S_COIN×3, S_CHIP_PINK×3, H_CHEST×3, SET_GEAR×3, H_GRAVE×3, S_NOTE_GOLD×2, H_HAT×2, SET_ENVELOPE×2, SET_BELL×2, SET_EYE×2, SET_OFF_EN_L×2, SET_OFF_L×2, SET_OFF_EN_R×2, SET_OFF_R×2, H_CHART×2, H_REGELN×2, H_COINS×2, S_CHIP_GOLD, S_NOTE, S_MUTE, C_PINK, SET_CHAT, SET_CHAT_SECTION, SET_ON_BLUE_L, SET_ON_BLUE_R, SET_ON_EN_BLUE_L, SET_ON_EN_BLUE_R, SET_ON_ORANGE_L, SET_ON_ORANGE_R, SET_ON_EN_ORANGE_L, SET_ON_EN_ORANGE_R, SET_ON_GOLD_L, SET_ON_GOLD_R, SET_ON_EN_GOLD_L, SET_ON_EN_GOLD_R, SET_ON_TEAL_L … (+37)
- **Sprites** (389 verschiedene): HB_ST_NETHER×7, HB_ONEBLOCK×7, QU_COMPASS×7, QU_MEDAL_S×7, CK_COOKIE×6, CK_M_UPGRADES×6, CK_M_AUFSTIEG×6, HB_INSEL×6, QU_RANK_HEAD×6, HB_SHOP×6, HB_MARKT×6, GN_ERZ×6, CK_M_KLICK×5, JS_EMERALD_PRICE×5, SU_CHECK×5, QU_SHOVEL×5, QU_GIFT×5, HB_MITGLIEDER×5, IB_HUD_GEM×4, QU_T_SIDE×4, QU_M_GOLD×4, QU_S_RANK×4, PT_GIFT×4, JSS_BACK×4, JSS_EMERALD_PRICE×4, QU_COIN×4, QU_BACK×4, GN_GELD×4, HB_IS_LIMITS×4, JS_BACK×3, JS_GIFT×3, HB_ALERT_S×3, FR_MAIL×3, IB_EL_JEWELS×3, HB_WIRTSCHAFT×3, QU_T_WEEKLY×3, QU_T_TEAM×3, HB_DUO_RTP×3, QU_BOX_HEAD×3, HB_S_HOMES×3 … (+349)
- **Streifen** (15 verschiedene): QU_BAR×3, IB_BODY_WALD, IB_BODY_KRISTALL, IB_BODY_KRONE, IB_BODY_FROST, IBS_BODY_INSEL, IBS_BODY_WOLKE, IBS_BODY_NETHER, IBS_BODY_ENDE, PT_GOLD, QU_FILL_GOLD, QU_FILL_CREAM, PF_BAR, PF_FILL_GOLD, PF_FILL_GREEN

## Dialog-Menüs: KubyCore (49 Dateien)

### `de/kuby/kubyplugins/beta/BugScreen.java`
/bug als Fenster mit vier Reitern (v2.07, poliert 13.12.2026, Besitzer: „ich weiß es soll nur einen technischen Nutzen erfüllen, aber ich hasse unfertige Dinge“).
- Bildschirme (1): frame
- Maße: W = 390, PER_PAGE = 5
- Klickflächen: 1 · Blättern, Reiter · 452 Zeilen Code
- Kästen: NAVY×3, GOLD×2, PURPLE, GRAY, WOOD_CARD
- Kleine Knöpfe: TECH_ON, TECH
- Icons: CLOCK, SMITHING_TABLE, PAPER, BARRIER, DIAMOND, SPYGLASS
- Sprites: IB_HUD_GEM×3

### `de/kuby/kubyplugins/beta/FeedbackDialog.java`
Beta-Feedback als Minecraft-Dialog: je Seite ein Kopf (Kit-Grafik: Titel, Seite x von 7, Fortschritt) und darunter die Fragen.
- Bildschirme (1): header („Beta-Feedback“, „Beta-Feedback“)
- Maße: W = 390
- Klickflächen: 0 · 192 Zeilen Code
- Kästen: NAVY
- Balken: GOLD
- Icons: BOOK

### `de/kuby/kubyplugins/beta/RewardPanel.java`
360 x 288 GUI units, origin at the upper left gold corner.
- Klickflächen: 1 · 110 Zeilen Code

### `de/kuby/kubyplugins/casino/CasinoScreens.java`
Casino-Dialoge im Stil der Referenz-Clips: roter Kopf mit Goldrand und großer Goldschrift, grüner Filz, dunkle Kästen mit Goldrand, kleine Knöpfe.
- Bildschirme (8): roulette („Roulette“), rouletteHistory („Roulette“), slotsPaytable („Slots“), plinko („Plinko“), billard („Billard“), race („Pferderennen“), music („Casino-Musik“), help („Casino“)
- Maße: W = 390
- Klickflächen: 35 · Reiter · 1111 Zeilen Code
- Kästen: CASINO_DARK×18, FELT×8, FIELD_RED×7, FIELD_BLACK×5, FIELD_GREEN×4, CASINO, FELT_VIOLET, FELT_RED, FIELD_FELT_VIOLET, FIELD_FELT_RED, FIELD_FELT
- Kleine Knöpfe: GOLD×9, DARK×9, GOLD_ON×6, GREEN×6, GOLD_GRAY×4, SET_BLUE×2, SET_ORANGE×2, SET_VIOLET×2, SET_GRAY, SET_TEAL, SET_GOLD
- Icons: ROULETTE_WHEEL×2, SLOT_BIG, PLINKO_BIG, BILLARD_BIG, RACE_BIG, JUKEBOX, VINYL
- Mini-Icons: S_CHIP_RED×6, S_STAR×3, S_COIN×3, S_NOTE_GOLD×2, S_CHIP_GOLD, S_NOTE, S_MUTE
- Knöpfe: „‹ Zurück“, „▼  Ball fallen lassen“, „Übung“, „Annehmen (“, „Zurückziehen“, „Aufgeben“, „✗ Zurücknehmen“, „Shop“, „Zu“, „Aktiv“, „Wählen“, „Hinreisen“

### `de/kuby/kubyplugins/casino/ChipShop.java`
Chip-Shop im Casino (v2.07, Wunsch des Besitzers): mit Casino-Chips besondere Kosmetik (eigene Casino-Hüte), Effekte (Spuren, Kill- und Teleport-Effekte), Booster, Ränge und Titel kaufen, von 30.000 bis über 1,5 Mio.
- Bildschirme (2): home („Chip-Shop“), rows („Chip-Shop“)
- Maße: W = 390, HEIGHT = 280, PER_PAGE = 4 · Dialog-Höhe HEIGHT
- Klickflächen: 5 · 732 Zeilen Code
- Kästen: CASINO_DARK×3, JS_GRAY×3, JS_GREEN, JS_GOLD
- Kleine Knöpfe: DARK×2
- Icons: CHEST, STAR
- Mini-Icons: S_CHIP_PINK×3, C_PINK
- Sprites: XS_CHIP_TITLE, JS_BACK
- Knöpfe: „‹“, „›“

### `de/kuby/kubyplugins/casino/Losbude.java`
Losbude wie im Clip ("Lose kaufst du mit Chips · Sofort aufdecken, sofort wissen · Mehrere Sorten, mehrere Preisklassen"): eigenes Fenster (v2.07) mit Bronze-, Silber- und Gold-Los als Karten und dem Gewinnplan, danach d
- Bildschirme (2): home („Losbude“), scratch („Losbude“)
- Maße: W = 390, HEIGHT = 280 · Dialog-Höhe HEIGHT
- Klickflächen: 5 · 373 Zeilen Code
- Kästen: CASINO_DARK×4, JS_GREEN×3, JS_GRAY×3, JS_GOLD
- Sprites: JS_GIFT

### `de/kuby/kubyplugins/casino/WheelScreen.java`
Glücksrad als Fenster (v2.07): links das Rad (Bild wh_ui_&lt;rad&gt;), rechts alle zwölf Felder mit Chance, oben die Serie bis zum Gold-Dreh, unten „Gratis drehen“ oder die Wartezeit, dazu der letzte Gewinn und die letzt
- Bildschirme (1): canvas („GLÜCKS|RAD“)
- Maße: W = 390, HEIGHT = 288
- Klickflächen: 6 · 290 Zeilen Code
- Kästen: JS_GOLD×5, CASINO_DARK×4, JS_VIOLET×2, JS_GREEN×2, JS_GRAY×2
- Sprites: WH_UI_CASINO, WH_UI_SMP

### `de/kuby/kubyplugins/cookie/CookieScreen.java`
Dialoge des Cookie Clickers im Bäckerei-Look (dunkles Holz, goldene Ränder): Übersicht mit Kacheln, Gebäude (x1, x10, x100, Max), Upgrades nach Preis, Erfolge in fünf Bereichen, Aufstieg mit Sternen-Baum, Keks-Laden (Vor
- Bildschirme (11): main („Cookie Clicker“), buildings („Gebäude“), upgrades („Upgrades“), shop („Keks-Laden“), achievements („Erfolge“), confirmAscend („Aufsteigen?“), prestige („Aufstieg“), streak („Klick-Streak“), ranking („Rangliste“), stats („Statistik“), help („Cookie-Hilfe“)
- Maße: W = 400 · Dialog-Höhe 330
- Klickflächen: 25 · Blättern, Reiter · 953 Zeilen Code
- Kästen: WOOD×13, WOOD_CARD×13
- Kleine Knöpfe: DARK×17, GOLD×10, GOLD_ON×5
- Balken: GOLD×2
- Icons: CHEST, STAR, BARRIER
- Sprites: CK_M_UPGRADES×6, CK_M_AUFSTIEG×6, CK_COOKIE×5, CK_M_KLICK×5, CK_M_GEBAEUDE×2, CK_M_ERFOLGE×2, CK_M_LADEN×2, CK_M_RANGLISTE×2, CK_M_STATISTIK×2, CK_M_HILFE×2, HB_ALERT_S, CK_B_OFEN, CK_GOLD
- Knöpfe: „« Übersicht“, „Klick-Streak »“, „Zur Keks-Station“, „‹“, „›“, „«“, „»“, „Aufsteigen“, „Abbrechen“

### `de/kuby/kubyplugins/editor/EditorScreen.java`
/kp editor: Übersicht der Kategorien, je Kategorie die Werkzeuge mit „Holen“ (platzierbares Item) oder „Ausführen“.
- Klickflächen: 2 · 138 Zeilen Code
- Icons: BRUSH×2
- Knöpfe: „Öffnen ›“, „Ausführen“

### `de/kuby/kubyplugins/gui/AbholboxScreen.java`
Abholbox (/abholbox) als eigenes Fenster (Wunsch Luca 14.12.: alte Truhen-Menüs bekommen eine eigene Oberfläche).
- Bildschirme (1): canvas („Abholbox“, „Abholbox“)
- Maße: W = 390, HEIGHT = 262
- Klickflächen: 8 · Blättern · 268 Zeilen Code
- Kästen: QU_CARD_BROWN×3, QU_CARD_TAN×2, GRAY
- Kleine Knöpfe: GOLD×2, GOLD_GRAY×2, GREEN, GOLD_ON, TECH, VIOLET
- Icons: CHEST_BLOCK×2, BUNDLE
- Knöpfe: „‹ Zurück“, „Alles abholen“, „Verkaufen“

### `de/kuby/kubyplugins/gui/BattlepassScreen.java`
Battle-Pass auf dem Dialog-Kit wie in der Referenz: Kopf mit Season-Countdown, Reiter Belohnungen, Aufgaben und Premium.
- Bildschirme (1): canvas
- Maße: W = 390, HEIGHT = 270, PER_PAGE = 7 · Dialog-Höhe HEIGHT
- Klickflächen: 10 · Blättern, Reiter · 771 Zeilen Code
- Kästen: BP_GRAY×3, BP_BTN_GREEN×3, BP_SLOT_GOLD×2, BP_HEAD, BP_LEVEL, BP_FREE, BP_TAB, BP_TAB_ON, BP_PILL_ON, BP_PILL_CUR, BP_QUEST_DAY, BP_BUY_BOX, BP_BTN_VIOLET, SP_HEAD … (+21)
- Balken: BP_GREEN×2, BP_VIOLET, SP_SKY, BP_GOLD
- Icons: BUNDLE×4, GOLD_NUGGET, EXPERIENCE, EMERALD, BP_KEY, PAPER
- Sprites: JS_EMERALD_PRICE×3, BP_TAB_CROWN×2, BP_TICKET, BP_TITLE, BP_FREEPASS, BP_PLAY, BP_TAB_SCROLL, SP_ISLAND, SP_TITLE, SP_FREEPASS, SP_PLAY, SP_TAB_SCROLL, BP_TAB_CHEST, BP_CHECK_BIG … (+5)

### `de/kuby/kubyplugins/gui/ChangelogScreen.java`
Changelog-Fenster (07.12.) im Stil von /regeln: Kopf mit Buch, „NEU AUF KUBY“ und Datum, je Abschnitt ein farbiger Kasten mit Punkten, unten Ältere / Alles klar!
- Bildschirme (1): page („Neu auf Kuby“)
- Maße: W = 390, TEXT_RIGHT = 380, LINE = 10, ITEM = 12
- Klickflächen: 3 · 139 Zeilen Code
- Kästen: RG_GOLD×2, RG_NAV×2, RG_RED, RG_BROWN, RG_GRAY, RG_PURPLE, RG_BLUE, RG_TEAL, RG_GREEN, RG_ALL_GOLD
- Sprites: RG_BOOK

### `de/kuby/kubyplugins/gui/CosmeticsScreen.java`
/cosmetics auf dem Dialog-Kit (Kopf wie die Hilfe-Seiten): Reiter je Art (Hüte, Trails, Kill-Effekte, Teleport) und, wenn es /pet gibt, „Haustiere ›“.
- Bildschirme (1): canvas („Kosmetik“)
- Maße: W = 390, HEIGHT = 330, TW = 127, TH = 44, GAP = 4
- Klickflächen: 5 · Reiter · 316 Zeilen Code
- Kästen: PURPLE×3, GRAY, TEAL, GOLD
- Knöpfe: H_NAV×2
- Kleine Knöpfe: GREEN, DARK, GOLD
- Icons: STAR, EMERALD
- Mini-Icons: H_HAT
- Knöpfe: „›“, „‹“

### `de/kuby/kubyplugins/gui/CrateScreens.java`
Kisten-Menüs auf dem Dialog-Kit: Inhalt einer Kiste mit Chancen (Linksklick auf die Kiste) und /keys mit allen Schlüsseln des Modus.
- Bildschirme (2): preview („Kisten“), keys („Schlüssel“)
- Maße: W = 390, HEIGHT = 330
- Klickflächen: 4 · 258 Zeilen Code
- Kästen: GOLD×4
- Knöpfe: H_GOLD
- Kleine Knöpfe: DARK×3, GOLD_ON
- Icons: TRIAL_KEY×2, EXPERIENCE×2, BUNDLE×2, KEY_, GOLD_NUGGET, AMETHYST, EMERALD, LEAD, OAK_DOOR, STAR, CHIP_GOLD, COIN_STACK, NAME_TAG
- Mini-Icons: H_CHEST×2

### `de/kuby/kubyplugins/gui/DailyScreens.java`
Tageskalender (/daily) als Abreißkalender: 30 Tage auf Papier-Feldern (abgeholt mit Haken, heute golden, jeder zehnte Tag mit Juwelen-Bonus), darunter ein großer Abhol-Knopf.
- Bildschirme (2): calendar („Tageskalender“, „Täglich“), pot („Tagespot“, „Tagespot“)
- Maße: W = 390 · Dialog-Höhe 50
- Klickflächen: 3 · 214 Zeilen Code
- Kästen: CLOVER×3, SKY×2, GOLD×2, PAPER×2, GRAY
- Knöpfe: GREEN, DARK
- Kleine Knöpfe: GREEN, DARK
- Balken: CYAN
- Icons: CLOCK, EMERALD, BP_KEY, GOLD_INGOT, GOLD_BLOCK, PAPER, RABBIT_FOOT, SUNFLOWER

### `de/kuby/kubyplugins/gui/ExtraScreens.java`
Kleinere Dialoge, jeder mit eigener Optik: XP-Shop (/xpshop) leuchtend grün wie Erfahrung, Investments (/investments) als Börsen-Tafel (dunkles Türkis, Gewinne grün, Verluste rot), Duo-RTP (/rtpqueue) als Arena in Glut-O
- Bildschirme (4): investments („Investments“, „Börse“), rtp („Duo-RTP“, „Duo-RTP“), quiz („Quiz-Abstimmung“, „Quiz“), meta („Wochen-Meta“, „Wochen-Meta“)
- Maße: W = 390 · Dialog-Höhe 280/300/330
- Klickflächen: 9 · Blättern · 454 Zeilen Code
- Kästen: GOLD×3, CHALK×2, TERMINAL, TERMINAL_ROW, GRAY, EMBER, EMBER_CARD, WOOD, PAPER, QU_POD_SILVER, QU_POD_GOLD, QU_POD_BRONZE, WOOD_CARD
- Knöpfe: DARK×2, GREEN, RED
- Kleine Knöpfe: GREEN×2, DARK×2, GOLD
- Balken: GOLD×2, GREEN×2
- Icons: RAW_GOLD×2, IRON_SWORD×2, PAPER×2, FIRE_CHARGE, PRISMARINE, MAP, WRITABLE, COMPASS, EXPERIENCE, GRASS_BLOCK, ENDER_EYE, BOOK_PLAIN, HAY_BLOCK, WHEAT … (+1)
- Knöpfe: „alle“, „wählen“, „‹ Zurück“

### `de/kuby/kubyplugins/gui/FriendsScreen.java`
/friends nach der Referenz „Neue-referenzen“: Kopf mit Freunde-Paar, Modus und Plätzen, rechts „Freunde online“; Reiter Freunde, Anfragen (Unter-Reiter Erhalten / Gesendet) und Hinzufügen (Spieler in der Nähe, darunter d
- Bildschirme (1): canvas („Freunde“)
- Maße: W = 390, HEIGHT = 330, ROW_H = 32, ROW_DY = 36, PER_PAGE = 6 · Dialog-Höhe HEIGHT
- Klickflächen: 5 · Blättern, Reiter · 594 Zeilen Code
- Kästen: FR_CARD×5, FR_BTN×3, FR_SUB_OFF×2, FR_TAB_ON, FR_TAB_OFF, FR_SUB_ON, FR_HEAD
- Sprites: FR_MAIL×3, FR_ADD×2, FR_PLANE×2, FR_LOGO, FR_PEOPLE, FR_PEOPLE_TAB, FR_PLUS, FR_LETTER

### `de/kuby/kubyplugins/gui/GuideScreen.java`
Guide (SMP-Hilfe) auf dem Dialog-Kit wie in der Referenz: Kopf mit Buch, „GUIDE“, Seitenname und „Seite n/12“, links die Liste aller Seiten (aktive grün), rechts der Text der Seite.
- Bildschirme (1): canvas („Guide“)
- Maße: W = 390, HEIGHT = 280, MAX_PAGES = 12 · Dialog-Höhe HEIGHT
- Klickflächen: 3 · 413 Zeilen Code
- Kästen: GD_HEAD, GD_NAV_ON, GD_NAV, GD_CONTENT
- Sprites: GD_BOOK, GD_NAV00, GD_NAV01, GD_NAV02, GD_NAV03, GD_NAV04, GD_NAV05, GD_NAV06, GD_NAV07, GD_NAV08, GD_NAV09, GD_NAV10, GD_NAV11

### `de/kuby/kubyplugins/gui/HomesPanel.java`
Homes-Seite in der UI 2.0 (Archiv „Kuby-Homes“, ChatGPT 22.12.2026): 360 × 288 GUI-Pixel.
- Bildschirme (1): render („Homes“)
- Maße: Dialog-Höhe 288
- Klickflächen: 1 · 119 Zeilen Code

### `de/kuby/kubyplugins/gui/InfoBarScreen.java`
/bossbar mit Grafik-Pack nach der Referenz „Neue-referenzen“: Kopf mit Schild und „Leiste An/Aus“, Bereich „Design“ mit Standard und Leiste aus-/einblenden, je Design ein Knopf und eine Vorschau der Leiste mit den eigene
- Bildschirme (1): canvas („Info-Leiste“)
- Maße: W = 390, HEIGHT = 288 · Dialog-Höhe HEIGHT
- Klickflächen: 6 · 354 Zeilen Code
- Kästen: IB_PANEL×2, IB_HEAD, IB_GOLD, IB_GRAY, IB_BTN_ON, IB_BTN_OFF
- Sprites: IB_EYE_ON×2, IB_EL_TIME×2, IB_EL_COINS×2, IB_EL_JEWELS×2, IB_SIGN, IB_REFRESH, IB_HIDE, IB_UP_ON, IB_UP_OFF, IB_DOWN_ON, IB_DOWN_OFF, IB_EYE_OFF, IB_EL_JOB, IB_EL_PLACE … (+25)
- Streifen: IB_BODY_WALD, IB_BODY_KRISTALL, IB_BODY_KRONE, IB_BODY_FROST, IBS_BODY_INSEL, IBS_BODY_WOLKE, IBS_BODY_NETHER, IBS_BODY_ENDE

### `de/kuby/kubyplugins/gui/JewelShopScreen.java`
Juwelenshop im SMP auf dem Dialog-Kit wie in der Referenz: Übersicht mit vier Karten (Ränge, Battlepass, Crates, Vorteilspakete), „Als Geschenk“ und „Zum Store“; Unterseiten mit Zeilen (Rang, Battle Pass, Schlüssel mit M
- Bildschirme (3): home („Juwelenshop“), rows („Juwelenshop“), packs („Juwelenshop“)
- Maße: W = 390, HEIGHT = 280 · Dialog-Höhe HEIGHT
- Klickflächen: 5 · 913 Zeilen Code
- Kästen: JS_GRAY×3, JS_GOLD×2, JS_HEAD×2, JS_GREEN×2, JS_STORE
- Icons: TRIAL_KEY
- Sprites: JS_EMERALD×2, JS_EMERALD_PRICE×2, JS_BACK, JS_EMERALD_BIG, JS_TITLE, JS_CROWN, JS_TICKET, JS_CRATE, JS_CHEST, JS_GIFT, JS_CART, JS_PILL_OFF, JS_PILL_AURAN, JS_PILL_CYBORG … (+1)

### `de/kuby/kubyplugins/gui/KitPreviewScreen.java`
Kit-Vorschau als eigenes Fenster (Luca 21.12.2026, alte Truhen-Menüs bekommen eine eigene Oberfläche).
- Bildschirme (1): canvas („Kit-Vorschau“)
- Maße: W = 390, HEIGHT = 290, PER_PAGE = 12
- Klickflächen: 3 · Blättern · 159 Zeilen Code
- Kästen: STEEL, PLUM_CARD, STEEL_CARD
- Kleine Knöpfe: DARK, GREEN, GOLD_GRAY
- Icons: IRON_SWORD×3, IRON_INGOT, IRON_CHESTPLATE
- Knöpfe: „‹ Zurück“, „Jetzt abholen“

### `de/kuby/kubyplugins/gui/KristalTradeScreen.java`
Kristall-Tausch als eigenes Fenster (v2.07, Wunsch des Besitzers: „Custom-UIs für alle, die wir vergessen haben, z.
- Bildschirme (1): canvas („Kristall-Tausch“, „KRISTALL-TAUSCH“)
- Maße: W = 390, HEIGHT = 230
- Klickflächen: 3 · 140 Zeilen Code
- Kästen: CV_CARD×2, CV_TILE×2, CV_HEAD
- Kleine Knöpfe: VIOLET×2, GOLD, GOLD_GRAY
- Icons: STAR×3
- Knöpfe: „‹ Zurück“

### `de/kuby/kubyplugins/gui/MainScreen.java`
Hauptmenü (/menu) als Dialog im Stil eines App-Starters: Kopf mit goldenem Titel auf Nachtblau, Coins und Juwelen, vier Schnellknöpfe (Spawn, Wildnis, Homes, Enderchest), darunter Bereiche mit großen Kacheln (Icon und Na
- Bildschirme (1): canvas („Hauptmenü“, „Menü“)
- Maße: W = 390, TW = 95, TH = 46, GAP = 3 · Dialog-Höhe 288
- Klickflächen: 4 · Blättern, Reiter · 355 Zeilen Code
- Kästen: RED, TEAL, GREEN, NAVY, PURPLE, HUB
- Knöpfe: GOLD_LINE×5, GREEN×4, TEAL×2, PURPLE×2, DARK
- Kleine Knöpfe: GOLD_ON, DARK
- Icons: GOLD_INGOT×3, EMERALD×3, COMPASS×2, EXPERIENCE×2, GRASS_BLOCK, ENDER_PEARL, RED_BED, ENDER_CHEST, STAR, BOOK, FIRE_CHARGE, FEATHER, CHEST_BLOCK, CLOCK … (+12)
- Sprites: HB_GRUNDSTUECKE×2, HB_INSEL×2, QU_RANK_HEAD×2, HB_DUELLE×2, QU_COMPASS×2, HB_S_HOMES×2, HB_MENU×2, HB_ALERT×2, HB_ANGELN, HB_JOBS, QU_LOGO, HB_HAUSTIERE, JSS_FP_ICON, HB_PORTAL … (+32)

### `de/kuby/kubyplugins/gui/MenuPanel.java`
Hauptmenü im SMP in der UI 2.0 (Archiv „Kuby-Menu-Test“, ChatGPT 22.12.2026): 360 × 288 GUI-Pixel, Ursprung links oben im Panel, Grafiken in dreifacher Dichte (tools/assets/ui2/menu, Pack: tools/build_ui2_menu.py).
- Bildschirme (1): render
- Maße: Dialog-Höhe TEST_ART
- Klickflächen: 1 · Blättern, Reiter · 358 Zeilen Code
- Kästen: RED, NAVY, PURPLE
- Knöpfe: DARK, GOLD_LINE
- Icons: STAR×2, COMPASS×2

### `de/kuby/kubyplugins/gui/ModeSelectScreen.java`
Modus-Wahl als Dialog (Kompass in der Lobby, Modus-NPCs): drei Karten nebeneinander mit Bild, Name, kurzer Beschreibung, Spielern im Modus und „Betreten“.
- Bildschirme (1): canvas („Modus wählen“, „Modus wählen“)
- Maße: W = 390, HEIGHT = 250 · Dialog-Höhe HEIGHT
- Klickflächen: 2 · 102 Zeilen Code
- Kästen: RED, GREEN, TEAL, HUB
- Knöpfe: DARK, GOLD
- Icons: COMPASS×2
- Knöpfe: „Du bist hier“, „Betreten“

### `de/kuby/kubyplugins/gui/PlaytimeScreen.java`
/playtime nach der Referenz „Neue-referenzen“: Kopf mit Geschenk, abgeholten Stufen und aktiver Spielzeit; darunter „Alle abholen“ und die Seiten (3 Stufen je Seite, damit nichts scrollt; die letzte Seite zeigt die letzt
- Bildschirme (1): canvas („Spielzeit“)
- Maße: W = 390, HEIGHT = 285, PER_PAGE = 3, ROW_Y = 81, ROW_H = 60, ROW_DY = 72
- Klickflächen: 6 · 370 Zeilen Code
- Kästen: PT_GRAY×2, PT_IDLE×2, PT_TEAL, PT_GOLD, PT_ORANGE, PT_AMBER, PT_BLUE, PT_PINK, PT_PURPLE, PT_RED, PT_HEAD, PT_CLAIM, PT_PAGER, PT_READY … (+1)
- Sprites: PT_GIFT×4, PT_HOURGLASS×3, PT_GIFT_BIG, PT_NAV_L_ON, PT_NAV_L_OFF, PT_NAV_R_ON, PT_NAV_R_OFF, PT_BAR_READY, PT_BAR_EMPTY
- Streifen: PT_GOLD

### `de/kuby/kubyplugins/gui/ProgressScreens.java`
Drei Dialoge rund um Fortschritt, jeder mit eigener Optik: Erfolge (/erfolge) als Trophäenschrank in Bronze (Karten mit Balken, erreichte golden), Titel (/tags) als Namensschilder in Pflaume (aktiver Titel hervorgehoben,
- Bildschirme (3): achievements („Erfolge“), tags („Titel“), kits („Kits“)
- Maße: W = 390 · Dialog-Höhe 300/330
- Klickflächen: 5 · Blättern · 283 Zeilen Code
- Kästen: GOLD×2, PLUM_CARD×2, STEEL×2, BRONZE, BRONZE_CARD, PLUM, GRAY, STEEL_CARD
- Kleine Knöpfe: DARK×4, GREEN
- Balken: GOLD×2, GREEN
- Icons: STAR×2, IRON_CHESTPLATE×2, NAME_TAG×2, BARRIER
- Knöpfe: „Ablegen“, „Bearbeiten“, „Abholen“, „Vorschau“

### `de/kuby/kubyplugins/gui/RtpScreen.java`
RTP-Menü (Luca 21.12.2026: „RTP-Menü, bei dem man zwischen Oberwelt, Nether und End wählen kann … der RTP im End wäre bei den End Citys … jeder RTP soll ein Bild von der Dimension haben“).
- Bildschirme (1): canvas („Zufalls-Teleport“, „Zufalls-Teleport“)
- Maße: W = 390, HEIGHT = 230 · Dialog-Höhe HEIGHT
- Klickflächen: 2 · 134 Zeilen Code
- Kästen: SKY, MEADOW, MOSS, EMBER_CARD, BRICK, PLUM_CARD, PLUM
- Knöpfe: GREEN, RED, PURPLE
- Kleine Knöpfe: GOLD_GRAY
- Sprites: HB_DUO_RTP, HB_IS_BIOM, HB_ST_NETHER, HB_ST_END
- Knöpfe: „Los!“, „Nicht in diesem Modus“

### `de/kuby/kubyplugins/gui/RulesScreen.java`
/regeln nach der Referenz „Neue-referenzen“: Übersicht mit Regelbuch, „So spielen wir“ und einem Knopf je Paragraph (zwei Spalten, jede Farbe für sich); je Paragraph eine Seite mit Zurück-Knopf, nummerierten Punkten in K
- Bildschirme (2): overview („Serverregeln“), paragraph („§“)
- Maße: W = 390, TEXT_RIGHT = 380, LINE = 10, ITEM = 12
- Klickflächen: 5 · 234 Zeilen Code
- Kästen: RG_GREEN×3, RG_NAV×2, RG_RED, RG_ALL_RED, RG_GOLD, RG_ALL_GOLD, RG_BROWN, RG_ALL_BROWN, RG_GRAY, RG_ALL_GRAY, RG_PURPLE, RG_ALL_PURPLE, RG_BLUE, RG_ALL_BLUE … (+3)
- Sprites: RG_P2, RG_P3, RG_P4, RG_P5, RG_P6, RG_P7, RG_P8, RG_P9, RG_P10, RG_P11, RG_P12, RG_P1, RG_BOOK, RG_BACK

### `de/kuby/kubyplugins/gui/SellMultiScreen.java`
Verkaufs-Bonus (/sellmulti) als eigenes Fenster (Wunsch Luca 14.12.2026: „Dem Sellmulti fehlt noch ein Custom UI Menü“).
- Bildschirme (1): canvas („Verkaufs-Bonus“, „VERKAUFS-BONUS“)
- Maße: W = 390, HEIGHT = 236
- Klickflächen: 5 · 204 Zeilen Code
- Kästen: MOSS×3, MEADOW
- Kleine Knöpfe: GREEN×2, GOLD_GRAY, GOLD, DARK
- Balken: GREEN
- Icons: EMERALD, GOLD_INGOT
- Knöpfe: „‹ Zurück“, „Verkaufen“, „Preise“

### `de/kuby/kubyplugins/gui/SettingsScreen.java`
/settings auf dem Dialog-Kit wie in der Referenz: Kopf mit Zähler "Schalter an", fünf farbige Reiter (Chat, Anfragen, Mitteilungen, Anzeige, Sonstiges), darunter die Schalter als Kacheln zu zweit (AN/AUS-Schalter oder Me
- Bildschirme (2): canvas („Einstellungen“), languageCanvas („Sprache · Language“)
- Maße: W = 390, HEIGHT = 270
- Klickflächen: 4 · Reiter · 440 Zeilen Code
- Kästen: SET_GRAY×3, SET_BLUE, SETF_BLUE, SET_ORANGE, SETF_ORANGE, SET_GOLD, SETF_GOLD, SET_TEAL, SETF_TEAL, SET_VIOLET, SETF_VIOLET, SET_HEAD, SET_BUTTON
- Kleine Knöpfe: SET_BLUE, SET_ORANGE, SET_GOLD, SET_TEAL, SET_VIOLET, SET_GRAY
- Icons: SET_GEAR_BIG
- Mini-Icons: SET_GEAR×3, SET_ENVELOPE×2, SET_BELL×2, SET_EYE×2, SET_OFF_EN_L×2, SET_OFF_L×2, SET_OFF_EN_R×2, SET_OFF_R×2, SET_CHAT, SET_CHAT_SECTION, SET_ON_BLUE_L, SET_ON_BLUE_R, SET_ON_EN_BLUE_L, SET_ON_EN_BLUE_R … (+18)

### `de/kuby/kubyplugins/gui/ShopItemScreen.java`
Die Items eines Shop-Bereichs als Dialog im Stil der Juwelenshop-Referenz: Kopf mit Zurück, Bereich und Guthaben, Reiter für alle Bereiche, Karten 4 x 2 (Bild des Items, Name, Menge, Börsen-Trend, Preis, Knopf „Kaufen“ o
- Bildschirme (1): canvas („Shop“)
- Maße: W = 390, PER_PAGE = 8 · Dialog-Höhe 330
- Klickflächen: 6 · Reiter · 438 Zeilen Code
- Kästen: JSS_KB×2, JSS_HEAD_SHORT, JSS_TAB_BROWN, JSS_TAB_OFF, JSS_GRAY, JSS_K_RARE, JSS_K_COMMON, JSS_K_FURNITURE, JSS_CB_FARM, JSS_CB_GOLD
- Kleine Knöpfe: GOLD, DARK
- Icons: GOLD_NUGGET, PAPER
- Sprites: JSS_BACK, JSS_EMERALD, JSS_EMERALD_PRICE

### `de/kuby/kubyplugins/gui/StatsScreen.java`
/stats [Spieler] auf dem Dialog-Kit: Kacheln mit Icon, Bezeichnung und Wert für den Modus, in dem man gerade ist (Survival: Spielzeit, Coins, Level, Job, abgebaut, Tode, Monster, Fische, Quests, Tokens, Grundstücke, Vote
- Bildschirme (1): canvas („Statistik“)
- Maße: W = 390, HEIGHT = 330, TW = 127, TH = 38
- Klickflächen: 1 · 164 Zeilen Code
- Kästen: GRAY×2
- Knöpfe: H_NAV
- Icons: CLOCK×2, GOLD_NUGGET×2, EXPERIENCE×2, TOTEM×2, PAPER×2, GOLDEN_AXE, IRON_PICKAXE, SPIDER_EYE, COD, WRITTEN_BOOK, AMETHYST, MAP, DIAMOND, STAR … (+2)
- Mini-Icons: H_CHART

### `de/kuby/kubyplugins/gui/TeamScreen.java`
/team als Dialog in Indigo (Gildenhalle): Kopf mit Teamname, Level und Team-XP, drei Felder (Kasse, Lager, Homes) mit Knöpfen (einzahlen, abheben für den Chef, Lager öffnen, Teamhome besuchen oder setzen), Mitglieder als
- Bildschirme (1): canvas („Team“, „Team“)
- Maße: W = 390 · Dialog-Höhe 300
- Klickflächen: 3 · 232 Zeilen Code
- Kästen: INDIGO_CARD×2, INDIGO
- Knöpfe: RED, RED_LINE
- Kleine Knöpfe: DARK×5, GOLD×4, GREEN×2
- Balken: PURPLE
- Icons: WHITE_BANNER, GOLD_INGOT, CHEST_BLOCK, RED_BED

### `de/kuby/kubyplugins/gui/TechnoScreen.java`
Technobunker-Fenster (v2.07, Wunsch des Besitzers: „eine Custom-UI in einem dunklen Techno-Look – mit Techno meine ich Hardtech“): Schwarz und rotes Neon, gekantete Ecken wie Stahlblech (Kästen HX_HEAD, HX_CARD, HX_TILE,
- Bildschirme (1): canvas („Technobunker“)
- Maße: W = 390
- Klickflächen: 17 · 299 Zeilen Code
- Kästen: HX_CARD×4, HX_TILE×2, HX_HEAD
- Kleine Knöpfe: TECH×9, TECH_ON×5, DARK×3
- Balken: RED×2
- Icons: STAR
- Knöpfe: „↻ Neu“, „▶ läuft“, „Wünschen“, „nur DJ“, „Zurückziehen“, „Skip ›“, „Hier“, „−“, „+“, „Entfernen“, „DJ · “, „DJ+ · “

### `de/kuby/kubyplugins/gui/TeleportEffectScreen.java`
Teleport-Effekte als eigenes Fenster (Luca 21.12.2026).
- Bildschirme (1): canvas („Teleport-Effekte“, „Teleport-Effekte“)
- Maße: W = 390, HEIGHT = 290, PER_PAGE = 6 · Dialog-Höhe HEIGHT
- Klickflächen: 3 · Blättern · 186 Zeilen Code
- Kästen: INDIGO, GOLD, GRAY, INDIGO_CARD
- Kleine Knöpfe: GOLD_ON×2, VIOLET, DARK, GREEN, GOLD_GRAY, GOLD
- Icons: ENDER_PEARL, P_PORTAL
- Knöpfe: „‹ Zurück“, „Vorschau“

### `de/kuby/kubyplugins/gui/TopListScreen.java`
Bestenlisten als Ruhmeshalle in Königs-Violett: Podest für die ersten drei (Platz 1 in der Mitte, höher und golden), darunter Plätze 4 bis 10 als Zeilen, ganz unten der eigene Wert.
- Bildschirme (1): canvas
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 0 · 129 Zeilen Code
- Kästen: ROYAL×2, GOLD×2, GRAY, WOOD_CARD, ROYAL_ROW
- Icons: GOLD_INGOT, STAR, TOTEM

### `de/kuby/kubyplugins/gui/TradeScreens.java`
Startseiten von Shop und Markt als Dialoge mit eigenen Grafiken (die Item-Listen bleiben Truhen, weil dort echte Items liegen).
- Bildschirme (2): shop („Shop“, „Shop“), market („Markt“, „Markt“)
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 6 · 236 Zeilen Code
- Kästen: WOOD_CARD×3, CLOVER, LIME_CARD, LIME, WOOD
- Kleine Knöpfe: GOLD×2
- Icons: PAPER
- Sprites: HB_MARKT×5, HB_SHOP×3, HB_C_BLOECKE×2, HB_WIRTSCHAFT×2, HB_C_SUCHE×2, HB_C_ESSEN, HB_C_REDSTONE, HB_C_DEKO, PT_GIFT_BIG, HB_C_DAILY, QU_BOX_HEAD, HB_BOERSE, HB_JOBS, HB_TITEL … (+1)
- Knöpfe: „Abholbox“, „Alle Angebote“

### `de/kuby/kubyplugins/gui/TradingScreen.java`
Börse als Trading-App „KubyTrade“ im dunklen Terminal-Look.
- Bildschirme (2): market („KubyTrade“), list („KubyTrade“)
- Maße: W = 390
- Klickflächen: 14 · Reiter · 740 Zeilen Code
- Kästen: TERMINAL×4, TERMINAL_ROW×4
- Kleine Knöpfe: DARK×12, GOLD×2, GREEN
- Icons: PAPER
- Sprites: HB_TRADE×3
- Knöpfe: „‹“, „›“, „↻“, „×“, „Stornieren“

### `de/kuby/kubyplugins/gui/XpShopScreen.java`
XP-Shop (v2.05) im Stil des Juwelenshops: Übersicht mit Kategorie-Karten, Unterseiten mit Zeilen (Icon, Name, Beschreibung, Preis in XP, Knopf „Kaufen“, zweiter Klick bestätigt).
- Bildschirme (2): home („XP-Shop“), rows („XP-Shop“)
- Maße: W = 390, HEIGHT = 280, PER_PAGE = 4 · Dialog-Höhe HEIGHT
- Klickflächen: 6 · 877 Zeilen Code
- Kästen: JS_HEAD×2, JS_VIOLET, JS_GRAY, JS_GREEN, JS_GOLD
- Kleine Knöpfe: DARK×2
- Icons: EXPERIENCE×4, CHEST×2
- Sprites: XS_TITLE, JS_BACK, JS_PILL_LEGENDARY, JS_PILL_OFF
- Knöpfe: „‹“, „›“

### `de/kuby/kubyplugins/intro/IntroScreen.java`
Dialoge der Einführung (im Hub-Look wie die Modus-Wahl): ein Schritt der Willkommens-Tour, die Einführung eines Modus mit Aufgaben, „Geschafft“ und die Rückfrage beim Überspringen.
- Bildschirme (4): step („Einführung“), mode („Einführung“), done („Einführung“), skip („Einführung überspringen?“)
- Maße: W = 390
- Klickflächen: 9 · 180 Zeilen Code
- Kästen: HUB, NAVY, GREEN, GRAY
- Knöpfe: DARK×4, GOLD×4, RED
- Balken: GOLD
- Icons: COMPASS×2, STAR×2, GRASS_BLOCK×2, CLOCK, BOOK, OAK_DOOR, IRON_PICKAXE
- Knöpfe: „Überspringen“, „Zurück“, „Los geht's“, „Nur diese“, „Alle“

### `de/kuby/kubyplugins/service/CasinoAdmin.java`
Casino-Admin (v2.07, Wunsch des Besitzers: „wie das KAdmin, nur mit Violett-Gold als UI-Textur, mit den Tisch-Kategorien: dort die verschiedenfarbigen Tische holen, individuell einstellen und mit Knöpfen x, y, z verschie
- Bildschirme (1): base („Casino-Admin“)
- Maße: W = 390, HEIGHT = 330, PER = 8, SET_PER = 8, LOG_PER = 14 · Dialog-Höhe HEIGHT
- Klickflächen: 9 · Blättern, Reiter · 1276 Zeilen Code
- Kästen: CV_CARD×5, CV_HEAD×3, CV_TILE
- Kleine Knöpfe: VIOLET×18, GOLD×12, DARK×3, GOLD_ON×3, GREEN×2, GOLD_GRAY
- Icons: ROULETTE_WHEEL×5, CHIP_GREEN×5, STAR×5, SLOT_BIG×2, CHIP_RED×2, COMPARATOR×2, BILLARD_BIG, PLINKO_BIG, EGG_HORSE, CHIP_BLACK, CHIP_PINK, BELL, COMPASS, NAME_TAG
- Knöpfe: „Grün hier“, „Rot hier“, „Violett hier“, „Einstellungen“, „Katalog“

### `de/kuby/kubyplugins/service/SurvivalHelp.java`
Survival-Hilfe als Dialog-Karussell nach der Hilfe-Referenz: eine Seite je Feature mit eigener Farbe, Kopf mit Icon, "So geht's", Befehle und drei Buttons (vorherige Seite, Aktion, nächste Seite).
- Bildschirme (2): screen („Hilfe“), overview („Hilfe“)
- Maße: WIDTH = 320; W = 390 · Dialog-Höhe 288
- Klickflächen: 8 · 579 Zeilen Code
- Kästen: NAVY×2, CASINO, GREEN, GOLD, GRAY, RED, PURPLE, CASINO_DARK
- Knöpfe: H_NAV×2, H_RED, H_GREEN, H_GOLD, H_ORANGE, H_GRAY, H_BLUE, H_PINK
- Mini-Icons: H_REGELN×2, H_EINSTIEG, H_AXE, H_PICKAXE, H_SCROLL, H_MAP, H_FARMWELT, H_COINS, H_EMERALD, H_STALL, H_TOKEN, H_LEVEL, H_NAMETAG, H_FARMPASS … (+22)

### `de/kuby/kubyplugins/spawner/SpawnerScreen.java`
Menüs der Spawner im Look der Skyblock-Generatoren (Lucas Lieblingsstil): ein Spawner (Lager, Erfahrung, Einsammeln, Verkaufen, Upgrade, Veredeln), alle eigenen Spawner (/spawner) und der Spawner-Shop.
- Bildschirme (4): canvas („Spawner“), filter („Spawner-Filter“), overview („Spawner“, „Deine Spawner“), shop („Spawner-Shop“, „Spawner-Shop“)
- Maße: W = 390 · Dialog-Höhe 300
- Klickflächen: 20 · Blättern · 491 Zeilen Code
- Kästen: STEEL_CARD×6, STEEL×4
- Kleine Knöpfe: DARK×12, GOLD×5, GREEN×4
- Balken: GOLD×2, CYAN×2, GREEN
- Icons: PAPER×2
- Sprites: GN_MOB
- Knöpfe: „Einsammeln“, „Erfahrung“, „Beste Qualität“, „‹ Alle Spawner“, „Filter“, „Zurück“, „Alle einsammeln“, „Alle verkaufen“, „Alle Erfahrung“, „‹ Menü“, „Alle aufwerten“, „Spawner-Shop ›“, „Kaufen“

### `de/kuby/kubyplugins/staff/KadminScreens.java`
Kadmin-Seiten als Dialog statt Truhe: ein gemeinsamer Listen-Baustein (Kopf, Knöpfe, Zeilen mit Icon, Text, Wert und Knöpfen, Seiten) für Einstellungen, Config-Editor, Shop, Preisliste, Battlepass, Markt, Teams sowie die
- Bildschirme (3): render („Kadmin“), rateBug („Kadmin“), ask („Kadmin“)
- Maße: W = 390, HEIGHT = 330, PER = 8 · Dialog-Höhe HEIGHT
- Klickflächen: 5 · 1341 Zeilen Code
- Kästen: CASINO×3, CASINO_DARK×2
- Kleine Knöpfe: GOLD_GRAY×3, DARK×3, GREEN, GOLD
- Icons: BOOK×3, SPIDER_EYE×3, GOLD_INGOT×3, NAME_TAG×3, COMPARATOR×3, EMERALD×3, BELL×2, CHEST×2, PAPER, BARRIER, IRON_CHESTPLATE, WHITE_BANNER
- Knöpfe: „‹“, „›“, „‹ Zurück“, „Lesen“, „Bugs (“, „Export“, „Hin“, „Offen (“, „Bewertet“, „In Arbeit (“, „Bearbeitet“, „Archiv“, „Alle“, „Belohnungen“, „‹ Bugs“, „Gutschrift +“, „Start erfolgt ✓“, „Offizieller Start“, „Spieler: WWWWWWWWWWWWWWWW“, „Herkunft: Überweisung an WWWW“, „ab 100.000“, „ab 1 Mio.“, „24 Std.“, „7 Tage“, „Buchungen“, „Erledigt“, „−100“, „−10“, „+10“, „+100“ … (+33)

### `de/kuby/kubyplugins/staff/RankAdmin.java`
Rang-Verwaltung im Kadmin (v2.07, Wunsch des Besitzers: „ein Admin-Menü, wo ich Kontrolle über die Ränge habe“).
- Klickflächen: 0 · 447 Zeilen Code
- Icons: NAME_TAG×4
- Knöpfe: „Ränge“, „Spieler suchen“, „Gruppen“, „Gruppen einrichten“, „Entfernen“, „30 Tage“, „Geben“, „Alle Ränge entfernen“

### `de/kuby/kubyplugins/staff/StaffScreen.java`
Team-Bereich im Casino-Look: roter Kopf mit Goldrand und großer Goldschrift, dunkle Karten mit Goldrand, grüne Reiter, goldene Knöpfe.
- Bildschirme (1): base
- Maße: W = 390, HEIGHT = 288
- Klickflächen: 15 · Blättern, Reiter · 840 Zeilen Code
- Kästen: CASINO_DARK×2, CASINO, FIELD_BLACK
- Kleine Knöpfe: DARK×16, GREEN×4, GOLD×4, GOLD_GRAY, GOLD_ON
- Icons: WRITABLE×2, BELL×2, NAME_TAG×2, SPYGLASS, WRITTEN_BOOK, COMPARATOR, PAPER
- Knöpfe: „Schreiben“, „Suchen“, „Warnungen“

### `de/kuby/kubyplugins/support/SupportScreen.java`
/support nach der Referenz „Neue-referenzen“: Übersicht mit Kopf (Headset, Schriftzug, offene Tickets), drei Karten (Frage stellen, Meine Tickets, Helfer werden bzw.
- Bildschirme (1): canvas („Support“)
- Maße: W = 390, HEIGHT = 350
- Klickflächen: 12 · Reiter · 514 Zeilen Code
- Kästen: SU_GREEN×6, SU_CBTN_GREEN×4, SU_HEAD_GREEN×4, SU_CBTN_PURPLE×3, SU_HEAD_BLUE×3, SU_BLUE×3, SU_LB_GOLD×2, SU_LB_SILVER×2, SU_LB_BRONZE×2, SU_CBTN_BLUE×2, SU_CARD_GREEN×2, SU_HEAD_GOLD×2, SU_LB_GRAY×2, SU_FOOTER×2 … (+11)
- Sprites: SU_CHECK×5, SU_SHIELD×2, SU_PENCIL×2, SU_TICKET_ROW×2, SU_TICKET, SU_BACK, SU_HEADSET, SU_TITLE, SU_QUESTION, SU_TICKETS, SU_TROPHY, SU_DISCORD, SU_CHECK_HEAD, SU_HOURGLASS … (+3)

## Dialog-Menüs: KubySMP (5 Dateien)

### `de/kuby/kubysmp/boss/BossScreens.java`
Boss-Halle als eigenes Fenster (Luca 20.12.2026: „Die GUI soll einer unserer Custom GUIs sein“): Glut und Blutrot, Herobrine-Karte mit den eigenen Siegen je Schwierigkeit, Kacheln für Versammlung und Bestenliste.
- Bildschirme (5): halle („Boss-Halle“), wahl („Herobrine“), bestenliste („Bestenliste“), versammlungen („Versammlung“), runde („Versammlung“)
- Maße: W = 390 · Dialog-Höhe 240/260/300/340
- Klickflächen: 12 · 394 Zeilen Code
- Kästen: GRAY×6, EMBER_CARD×5, GOLD×4, BRONZE_CARD×3, EMBER×2, RED×2, LIME, WOOD_CARD, BRONZE
- Knöpfe: GREEN×4, GOLD×3, RED_LINE×3, DARK×2
- Kleine Knöpfe: DARK×5, GOLD_ON×3, VIOLET, GREEN
- Icons: DIAMOND_SWORD×3, BELL×3, STAR×2, NETHERITE_SWORD
- Knöpfe: „‹ Zurück“, „Gesamt“

### `de/kuby/kubysmp/gui/SkillScreen.java`
Stats (nur SMP) als Trainingsraum: zehn Karten in zwei Spalten (jede Zeile eine Klasse) mit Stufe, Wirkung, Balken und Knopf „Steigern“ (Preis in XP), oben Klasse und Lauftempo.
- Bildschirme (2): canvas („Stats“, „Stats“), classCanvas („Klasse wählen“, „Klasse wählen“)
- Maße: W = 390, CARD_W = 192, CARD_H = 42, GAP = 3 · Dialog-Höhe 300
- Klickflächen: 4 · 408 Zeilen Code
- Kästen: STEEL×2, GOLD×2, STEEL_CARD×2
- Kleine Knöpfe: GOLD×4, GREEN×3, DARK×2
- Balken: GOLD, GREEN
- Icons: STAR×2, EXPERIENCE
- Knöpfe: „Klasse“, „Sicher?“, „Deine“

### `de/kuby/kubysmp/gui/SmpAdminScreens.java`
SMP im Kadmin als Dialog (statt Truhe): Kampf (Kopfgelder, laufende Duelle) und Turnier-Steuerung.
- Klickflächen: 0 · 180 Zeilen Code
- Icons: STAR×2, IRON_SWORD
- Knöpfe: „Entfernen“, „Abbrechen“, „Anmeldung öffnen“, „Starten“, „Ankündigung“, „Standard“, „Test: schießen“, „Test: Ziel sein“

### `de/kuby/kubysmp/gui/SmpScreens.java`
SMP-Dialoge, jeder mit eigener Optik: Trophäen als Liga-Leiter in Frost (aktuelle Liga hervorgehoben, Belohnungen abholen), Duelle als Fechthalle (Herausforderung annehmen, Spieler herausfordern), Turnier als Turnier-Ban
- Bildschirme (5): trophies („Trophäen“, „Ligen“), duels („Duelle“, „Duelle“), tournament („Turnier“, „Turnier“), insurance („Raid-Versicherung“, „Versicherung“), bounties („Steckbriefe“, „Gesucht“)
- Maße: W = 390 · Dialog-Höhe 300/330/50
- Klickflächen: 6 · Blättern · 472 Zeilen Code
- Kästen: RED×3, FROST_CARD×2, GOLD×2, GRAY×2, TERMINAL_ROW×2, FROST, STEEL, STEEL_CARD, ROYAL, TEAL, PAPER
- Knöpfe: RED_LINE, GREEN
- Kleine Knöpfe: DARK×3, GREEN×2, GOLD_ON
- Balken: CYAN
- Icons: STAR×2, IRON_SWORD, DIAMOND_SWORD, TOTEM, IRON_CHESTPLATE, CHEST_BLOCK, DIAMOND, SKULL_BANNER_PATTERN
- Knöpfe: „Abholen!“, „Annehmen“, „Verwaltung (Admin)“

### `de/kuby/kubysmp/gui/WaffenMenu.java`
Kadmin „Custom Waffen“ (Luca 21.12.2026): alle eigenen Waffen und Ausrüstungsteile auf einen Blick, mit „Geben“ an dich selbst oder einen gewählten Spieler (landet in der Abholbox, wenn das Inventar voll ist).
- Klickflächen: 0 · 172 Zeilen Code
- Icons: NETHERITE_SWORD
- Knöpfe: „Wer hat was?“

## Dialog-Menüs: KubySurvival (13 Dateien)

### `de/kuby/kubysurvival/angeln/AngelMarketScreen.java`
Fisch-Markt: Karten 2 x 4 mit Fisch, Sternen, Combo, „1 zu N“, Verkäufer und Preis in Juwelen.
- Bildschirme (1): canvas („Angeln“)
- Klickflächen: 4 · 94 Zeilen Code
- Kästen: NAVY×3, TEAL
- Knöpfe: PURPLE_LINE, PURPLE
- Kleine Knöpfe: DARK×2
- Icons: EMERALD
- Knöpfe: „‹“, „›“

### `de/kuby/kubysurvival/angeln/AngelPassScreen.java`
Angelpass-Dialog: ohne Pass die Vorteile und der Kauf-Knopf, mit Pass Stufe, Fortschritt, Stufe kaufen, alles abholen und die Belohnungen in Seiten zu 15 (5 x 3 Karten).
- Bildschirme (1): canvas („Angeln“)
- Klickflächen: 5 · 144 Zeilen Code
- Kästen: NAVY×3, GREEN×2, PURPLE, GOLD, GRAY
- Knöpfe: PURPLE×2, GREEN
- Kleine Knöpfe: DARK×2
- Balken: GOLD
- Icons: ROD

### `de/kuby/kubysurvival/angeln/AngelScreens.java`
Angel-Menüs als Canvas, Maße aus den Referenz-Clips (GUI-Pixel): Breite 390, Kopf 52 hoch, Kästen mit Titel bei (10, 10) und Text ab x = 12, Kacheln 192 x 34 in zwei Spalten (Abstand 6, Raster 36), Knöpfe 22 hoch.
- Bildschirme (11): main („Angeln“), world („Angeln“), book („Angeln“), detail („Angeln“), rod („Angeln“), shop („Angeln“), baits („Angeln“), dealer („Angeln“), orders („Angeln“), top („Angeln“), help („Angeln“)
- Maße: W = 390; HEIGHT = 470
- Klickflächen: 11 · Blättern, Reiter · 1000 Zeilen Code
- Kästen: NAVY×12, GOLD×6, PURPLE×3, TEAL×3, GREEN×2
- Knöpfe: PURPLE×5, TEAL×4, DARK×3, GOLD×3, GREEN×2, GOLD_LINE×2, PURPLE_LINE, TEAL_LINE, BROWN_LINE
- Balken: GOLD×2, GREEN
- Icons: ROD×4, EMERALD×4, FISH_BOOK×2, BUNDLE×2, BOOK_PLAIN×2, GOLD_HELMET×2, FILLED_MAP×2, BOOK×2, HOPPER×2, EXPERIENCE, COD, ANGEL_GOLD, CHEST

### `de/kuby/kubysurvival/claim/ClaimScreen.java`
/claim als Dialog in Wiesen-Optik: Kopf mit freien Claim-Blöcken, Knöpfe Claim-Axt und Hilfe, eigene Grundstücke als Zeilen mit einer kleinen Grundriss-Skizze (Seitenverhältnis), Größe, Mitte und „Rand zeigen“; vertraute
- Bildschirme (1): canvas („Grundstücke“, „Land“)
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 6 · Blättern, Reiter · 263 Zeilen Code
- Kästen: MOSS×3, MEADOW, GRAY
- Knöpfe: GOLD, DARK
- Kleine Knöpfe: DARK×3, GREEN×2, GOLD_ON
- Icons: OAK_DOOR, LEVER, CHEST_BLOCK, WHEAT, GRASS_BLOCK, GOLDEN_AXE, BOOK_PLAIN
- Knöpfe: „Rand zeigen“

### `de/kuby/kubysurvival/farmpass/FarmpassScreen.java`
/farmpass als Dialog in Feld-Limette mit Reitern Vorteile und Haustiere.
- Bildschirme (1): canvas („Farmpass“, „Farmpass“)
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 3 · Blättern, Reiter · 264 Zeilen Code
- Kästen: LIME_CARD×2, GRAY×2, LIME
- Knöpfe: DARK×3, GREEN×2, GOLD×2
- Kleine Knöpfe: GREEN×2, GOLD_ON, DARK
- Icons: FEATHER×3, LILY×3, CHEST_BLOCK×2, CRAFTING_TABLE×2, ENDER_CHEST×2, EGG×2, IRON_HOE, GOLD_NUGGET, RED_BED, LEAD, GRASS_BLOCK, WRITABLE, ELYTRA, EGG_WOLF
- Knöpfe: „☘ aktiv“, „Zum Store“

### `de/kuby/kubysurvival/graves/GraveCommand.java`
/grab: deine Gräber mit Welt, Koordinaten, Restzeit und Inhalt (Kopf wie die Hilfe-Seiten der Referenz).
- Bildschirme (1): open („Grab“)
- Maße: W = 390 · Dialog-Höhe 120
- Klickflächen: 1 · 88 Zeilen Code
- Kästen: GRAY×3
- Mini-Icons: H_GRAVE×2

### `de/kuby/kubysurvival/jobs/JobScreen.java`
/job als Dialog in Holz-Optik (Werkstatt): Reiter Berufe, Token-Shop und Verzauberungen.
- Bildschirme (3): jobs („Jobs“), shop („Token-Shop“), enchant („Verzauberungen“)
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 6 · Blättern, Reiter · 473 Zeilen Code
- Kästen: WOOD_CARD×5, PURPLE×2, WOOD, GOLD, TEAL
- Kleine Knöpfe: GOLD_ON, DARK, SET_TEAL
- Balken: GOLD×3
- Icons: STAR×2, BOOK×2, WRITABLE×2, IRON_PICKAXE, AMETHYST, CLOCK, BLAZE_POWDER, PAPER, ENCHANTING_TABLE

### `de/kuby/kubysurvival/marry/MarryScreens.java`
Menüs für Heiraten und Bank auf dem Dialog-Kit (Breite 390, Kopf wie die Hilfe-Seiten der Referenz).
- Bildschirme (3): marry („Heiraten“), bank („Bank“), account („Konto“)
- Maße: W = 390; HEIGHT = 330
- Klickflächen: 11 · 453 Zeilen Code
- Kästen: PURPLE×10, GOLD×3, GRAY
- Knöpfe: RED_LINE×4, PURPLE×3, DARK×3, GOLD×3, RED×3, GREEN_LINE
- Kleine Knöpfe: GOLD×2, DARK×2, GREEN
- Mini-Icons: H_RINGS×4, H_PEOPLE×3, H_COINS
- Knöpfe: „Zur Kirche“, „+ “

### `de/kuby/kubysurvival/pets/PetScreen.java`
/pet als Dialog in Blütenrosa: oben das gerufene Haustier (Aufsteigen, Wegschicken), darunter alle Haustiere als Kacheln (eigene zuerst, Lieblinge mit Stern): Bild (Shop-Pets aus dem Pack, sonst das Spawn-Ei), Name, Stat
- Bildschirme (1): canvas („Haustiere“, „Haustiere“)
- Maße: W = 390, PER_PAGE = 15 · Dialog-Höhe 330
- Klickflächen: 5 · Blättern · 230 Zeilen Code
- Kästen: PETAL_CARD×2, PETAL, GOLD, GRAY
- Kleine Knöpfe: DARK×3, GREEN, GOLD_ON
- Icons: EGG, EGG_WOLF, LEAD
- Sprites: JSS_P_ANZUKI
- Knöpfe: „Wegschicken“, „Aufsteigen“, „★“, „✎“

### `de/kuby/kubysurvival/quests/QuestScreen.java`
Quests (/quest) nach der Referenz „Neue-referenzen“: Übersicht mit Kopf (Buch, Schriftzug, Quest-Rang mit Balken, Streak und Tokens), der verfolgten Quest und Kacheln je Bereich (Event, Täglich, Wöchentlich, Hauptquests,
- Bildschirme (6): overview („Quests“), pack, list („Quests“), eventShop („Quests“), sideHead, subHead („Quests“)
- Maße: W = 390, HEIGHT = 390
- Klickflächen: 22 · Reiter · 1291 Zeilen Code
- Kästen: QU_CARD_BROWN×8, QU_CARD_GOLD×6, QU_HEAD×5, QU_BTN_GOLD×4, QU_CARD_GRAY×2, QU_BTN_LINE×2, QU_BTN_WIDE×2, QU_TILE_EVENT, QU_PILL_EVENT, QU_TAB_EVENT, QU_TILE_DAILY, QU_PILL_DAILY, QU_TAB_DAILY, QU_TILE_WEEKLY … (+30)
- Sprites: QU_MEDAL_S×7, QU_SHOVEL×5, QU_GIFT×5, QU_COMPASS×4, QU_COIN×4, QU_BACK×4, QU_MEDAL×3, QU_T_EVENT×2, QU_PILL_I_EVENT×2, QU_TAB_I_EVENT×2, QU_T_DAILY×2, QU_T_WEEKLY×2, QU_T_MAIN×2, QU_T_MILE×2 … (+66)
- Streifen: QU_BAR×3, QU_FILL_GOLD, QU_FILL_CREAM

### `de/kuby/kubysurvival/shop/ShopCanvas.java`
Survival-Juwelenshop auf dem Dialog-Kit wie in der Referenz („Referenz2“): Übersicht mit sechs Karten (Ränge, Farmpass, Crates, Vorteilspakete, Möbel, Pets) und drei Knöpfen (Als Geschenk, Tokens, Zum Store); Unterseiten
- Bildschirme (6): home („Juwelenshop“), farmpass („Juwelenshop“), rows („Juwelenshop“), grid („Juwelenshop“), tokens („Juwelenshop“), packs („Juwelenshop“)
- Maße: W = 390
- Klickflächen: 13 · Reiter · 599 Zeilen Code
- Kästen: JSS_KB×3, JSS_HEAD_SHORT×2, JSS_HEAD×2, JSS_K_FURNITURE, JSS_CB_FARM, JSS_CB_GOLD, JSS_FP_STORE, JSS_FP_STOREBTN, JSS_FP_LIST, JSS_GRAY, JSS_TAB_PINK, JSS_TAB_BROWN, JSS_TAB_OFF
- Sprites: JSS_BACK×3, JSS_EMERALD_PRICE×3, JSS_EMERALD×2, JSS_EMERALD_BIG, JSS_TITLE, JSS_OV_RANKS, JSS_OV_FARM, JSS_OV_CRATE, JSS_OV_PACKS, JSS_OV_FURNITURE, JSS_OV_PETS, JSS_GIFT, JSS_TOKEN, JSS_CART … (+9)

### `de/kuby/kubysurvival/shops/WarpScreen.java`
Spieler-Warps (/sw) nach der Referenz „Neue-referenzen“: Kopf mit Logo, Schriftzug und Coins, Knöpfe Meine Warps / Suchen / Sortieren, Kategorie-Chips (Alles, Mobfarm, Shops, Bücher, Spiele, Parkour), je Warp eine Karte 
- Bildschirme (4): head („Spielerwarps“), smallHead („Spielerwarps“), searchHead („Spielerwarps“), formHead („Spielerwarps“)
- Maße: W = 390, HEIGHT = 330, PER_PAGE = 3
- Klickflächen: 10 · 374 Zeilen Code
- Kästen: PW_TP_GREEN×2, PW_HEAD×2, PW_HEAD_SMALL×2, PW_PAGE_ON×2, PW_PAGE_OFF×2, PW_CARD_GREEN, PW_CARD_PURPLE, PW_CARD_RED, PW_CARD_ORANGE, PW_CARD_BLUE, PW_TP_PURPLE, PW_TP_RED, PW_TP_ORANGE, PW_TP_BLUE … (+15)
- Icons: CHEST, BOOKSHELF
- Sprites: PW_LOGO×2, PW_BACK×2, PW_PORTAL×2, PW_C_ALLES, PW_C_SHOPS, PW_C_BUECHER, PW_C_MOBFARM, PW_C_SPIELE, PW_C_PARKOUR, PW_COIN, PW_TITLE, PW_I_MINE, PW_I_SEARCH, PW_I_SORT … (+11)

### `de/kuby/kubysurvival/stats/ProfileScreen.java`
Profil in Survival (/stats [Spieler]) nach der Referenz „Neue-referenzen“: Kopf mit Avatar, Rang, online und Level (große Ziffern), Reiter Übersicht (Level-Fortschritt, Spielzeit, Rang, Coins, Freunde, Ehe, dabei seit, T
- Bildschirme (1): frame („Profil“)
- Maße: W = 390, HEIGHT = 330 · Dialog-Höhe HEIGHT
- Klickflächen: 1 · Reiter · 411 Zeilen Code
- Kästen: PF_HEAD, PF_TAB_ON, PF_TAB_OFF, PF_PANEL, PF_JOB_MAIN, PF_JOB, PF_FOOTER, PF_RANK, PF_CARD_QUEST, PF_CARD_STREAK, PF_CARD_BEST, PF_CARD_GRAY, PF_CARD_RED, PF_CARD_GOLD … (+1)
- Sprites: PF_TAB_OVERVIEW_ON, PF_TAB_OVERVIEW_OFF, PF_TAB_JOBS_ON, PF_TAB_JOBS_OFF, PF_TAB_QUESTS_ON, PF_TAB_QUESTS_OFF, PF_TAB_WORLD_ON, PF_TAB_WORLD_OFF, PF_AVATAR, PF_RANK, PF_BIG_0, PF_BIG_1, PF_BIG_2, PF_BIG_3 … (+41)
- Streifen: PF_BAR, PF_FILL_GOLD, PF_FILL_GREEN

## Dialog-Menüs: KubySkyblock (8 Dateien)

### `de/kuby/kubyskyblock/gui/GeneratorScreen.java`
Dialoge der Generatoren (sie laufen nur in der UI, ohne Block auf der Insel): ein Generator (Lager, Ertrag, Einsammeln, Verkaufen, Upgrade, Veredeln, Ausbauen), alle Generatoren der Insel als Plätze je Bereich (Insel, Ne
- Bildschirme (4): canvas („Generator“), island („Generatoren“, „Generatoren“), shopCanvas („Generator-Shop“, „Generator-Shop“), shop
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 24 · Blättern · 706 Zeilen Code
- Kästen: STEEL_CARD×7, STEEL×4, GRAY×3
- Kleine Knöpfe: DARK×12, GOLD×6, GREEN×4
- Balken: GOLD×2, CYAN×2
- Icons: PAPER, CHEST, GOLD_NUGGET, EXPERIENCE
- Sprites: GN_ERZ×6, GN_GELD×4, GN_EDELSTEIN, HB_DUO_RTP, JS_GIFT
- Knöpfe: „Einsammeln“, „Verkaufen“, „Veredeln: “, „Ausbauen“, „Alle“, „Alle einsammeln“, „Alle Items verkaufen“, „Shop“, „Premium“, „Insel“, „Zurück“, „Kaufen“

### `de/kuby/kubyskyblock/gui/IslandExtraScreen.java`
Weitere Insel-Dialoge im Himmels-Look: Inseln besuchen (offene Inseln und Biom-Inseln), Preise der Top-Inseln und Limits der eigenen Insel.
- Bildschirme (1): head
- Maße: Dialog-Höhe 330
- Klickflächen: 10 · Reiter · 469 Zeilen Code
- Kästen: CLOUD_CARD×5, CLOUD, GOLD
- Kleine Knöpfe: DARK×9, GOLD×4, GREEN×3, GOLD_ON
- Balken: RED, GOLD, GREEN
- Icons: GRASS_BLOCK×2, EGG_PARROT, EGG_CAMEL, EGG_COW, P_CHERRY_LEAVES, EGG_FROG, EGG_FOX, EGG_HORSE, LILY, OAK_LOG, EGG_ARMADILLO, EGG_BEE, EGG_PANDA, P_SOUL
- Sprites: HB_IS_LIMITS×2, HB_IS_BESUCH, HB_IS_BIOM, HB_IS_POKAL, QU_M_GOLD, QU_M_SILVER, QU_M_BRONZE
- Knöpfe: „Zurück“, „Zufällig“, „‹“, „›“, „Kaufen“

### `de/kuby/kubyskyblock/gui/IslandScreen.java`
/insel als Dialog im Himmels-Look: Kopf mit Name, Level und Platz; Schnellknöpfe (Nach Hause, Zuhause hier, Besucher, Top-Inseln); drei Upgrade-Karten (Größe, Mitglieder, Generator) mit Preis; Mitglieder mit Einladen und
- Bildschirme (5): confirm, access („Rechte & Besucher“), canvas („Insel“, „Insel“), top („Top-Inseln“, „Top-Inseln“), choose
- Maße: W = 390 · Dialog-Höhe 330
- Klickflächen: 24 · Blättern, Reiter · 941 Zeilen Code
- Kästen: CLOUD_CARD×7, CLOUD×5, GOLD×2
- Knöpfe: TEAL×2, GREEN×2, GOLD×2, DARK, PURPLE, RED
- Kleine Knöpfe: DARK×16, GOLD×5, GREEN×5, GOLD_ON×2
- Balken: GOLD
- Icons: GRASS_BLOCK×3
- Sprites: HB_MITGLIEDER×5, HB_INSEL×4, HB_GROESSE×3, HB_GENERATOR×3, QU_RANK_HEAD×3, HB_IS_WACHSTUM×2, HB_IS_SPAWN×2, HB_IS_LIMITS×2, HB_S_HOMES, QU_COMPASS, FR_PEOPLE, QU_S_RANK, IB_EL_JEWELS, QU_M_GOLD … (+4)
- Knöpfe: „Abbrechen“, „« Insel“, „« Zur Insel“, „Sperren“, „Kaufen“, „Entfernen“, „Einladen“, „Verlassen“, „Rechte & Besucher“, „Zurück“, „Preise & Gewinner“, „Inseln besuchen“

### `de/kuby/kubyskyblock/gui/ItemListScreen.java`
Itemliste (Checkliste) von Skyblock als Fenster (v2.05, ersetzt die Truhe): Fortschritt mit Meilensteinen, Reiter je Kategorie (wie im Kreativ-Inventar), Filter Alle/Offen/Gesammelt und ein Raster mit den echten Item-Bil
- Bildschirme (1): canvas
- Maße: W = 390, HEIGHT = 300, COLS = 16, ROWS = 6, PER_PAGE = COLS * ROWS, CELL = 24 · Dialog-Höhe HEIGHT
- Klickflächen: 7 · Reiter · 375 Zeilen Code
- Kästen: CLOUD_CARD×3, CLOUD
- Kleine Knöpfe: DARK×3, SET_BLUE×2
- Balken: CYAN×2
- Icons: BOOK_PLAIN×2, BUNDLE
- Knöpfe: „‹“, „›“

### `de/kuby/kubyskyblock/gui/OneBlockScreen.java`
One-Block-Dialoge im Himmels-Look: alle (höchstens drei) Plattformen mit Besitzer und Beanspruchen, und der Block des eigenen Teams mit Block-XP, sechs Upgrades (Glück, Cooldown, Tempo, XP, Geld, Beute) und XP einzahlen.
- Bildschirme (2): overview („One-Block“, „One-Block“), block („One-Block“)
- Maße: W = 390 · Dialog-Höhe 100/330
- Klickflächen: 13 · 396 Zeilen Code
- Kästen: CLOUD_CARD×4, CLOUD×2, GOLD
- Kleine Knöpfe: DARK×16, GOLD×5, GREEN×3
- Balken: GREEN
- Icons: GRASS_BLOCK
- Sprites: HB_ONEBLOCK×6, HB_OB_GLUECK, HB_OB_COOLDOWN, HB_OB_TEMPO, HB_OB_XP, HB_OB_GELD, HB_OB_BEUTE
- Knöpfe: „Hinreisen“, „Hinreisen gesperrt“, „Upgrades eures Teams“, „Zur Insel“, „+100“, „+1.000“, „Alles“, „Alle Blöcke“, „Freigeben“

### `de/kuby/kubyskyblock/gui/SkyScreen.java`
/skyblock als Dialog in Wolken-Weiß und Himmelblau: Fortschritt der Checkliste (Balken, Knopf öffnet die Truhe mit den echten Items) und alle Erfolge als Karten mit Balken und Belohnung (Geld, XP, Juwelen).
- Bildschirme (1): canvas („Skyblock“, „Skyblock“)
- Maße: W = 390
- Klickflächen: 1 · Blättern · 129 Zeilen Code
- Kästen: CLOUD_CARD×2, CLOUD, GOLD
- Kleine Knöpfe: DARK
- Balken: CYAN×2, GREEN
- Icons: GRASS_BLOCK, BOOK_PLAIN, STAR, FEATHER
- Knöpfe: „Ansehen“

### `de/kuby/kubyskyblock/gui/SkyShopScreen.java`
Skyblock-Shop im Himmels-Look: Bereiche als Reiter, je Item Kaufen (Menge aus der config) und Verkaufen (alle aus dem Inventar), unten „Alles verkaufen“.
- Bildschirme (1): canvas („Skyblock-Shop“, „Shop“)
- Maße: W = 390
- Klickflächen: 7 · Reiter · 198 Zeilen Code
- Kästen: CLOUD_CARD×2, CLOUD
- Kleine Knöpfe: DARK×6, GREEN×2, GOLD_ON, GOLD
- Icons: PAPER
- Sprites: HB_SHOP×2
- Knöpfe: „Kaufen“, „Verkaufen“, „« Zur Insel“, „Alles verkaufen“, „«“, „»“

### `de/kuby/kubyskyblock/gui/StageScreen.java`
Dialog „Stufen“ (/insel stufen, Kachel Stufen): Nether- und End-Stufe mit Stand, allen Bedingungen zum Freischalten (Haken oder was noch fehlt) und Knopf zum Freischalten oder Hinreisen.
- Bildschirme (1): canvas („Stufen“, „Stufen“)
- Maße: Dialog-Höhe 330
- Klickflächen: 5 · 182 Zeilen Code
- Kästen: CLOUD, GOLD, CLOUD_CARD
- Kleine Knöpfe: DARK×4, GOLD×3, GREEN×2
- Sprites: HB_ST_NETHER×4, HB_ST_END
- Knöpfe: „Zurück“

## Truhen-Menüs (GuiMenu)
Normale Minecraft-Truhen: nur wo Items hinein/heraus müssen, sonst Ersatz ohne Pack. Hintergrund mit Pack: `ChestBg` (Spalte *eigener Hintergrund*).

### KubyCore (51)
| Klasse | Datei | Titel | Reihen | eigener Hintergrund |
|---|---|---|---|---|
| CrashMenu | `de/kuby/kubyplugins/casino/CrashMenu.java` | <dark_gray>»</dark_gray> <#F2A02A><b> | 4 |  |
| KasseMenu | `de/kuby/kubyplugins/casino/KasseMenu.java` | <dark_gray>»</dark_gray> <gold><b> | 5 |  |
| AbholboxMenu | `de/kuby/kubyplugins/gui/AbholboxMenu.java` | <dark_gray> | 1 |  |
| AchievementMenu | `de/kuby/kubyplugins/gui/AchievementMenu.java` | <dark_gray>Erfolge | 6 |  |
| AdminBase | `de/kuby/kubyplugins/gui/AdminBase.java` | <dark_red> |  |  |
| AdminMenu | `de/kuby/kubyplugins/gui/AdminMenu.java` | <dark_red> | 5 |  |
| BattlepassEditorMenu | `de/kuby/kubyplugins/gui/BattlepassEditorMenu.java` | <dark_red> | 6 |  |
| BattlepassMenu | `de/kuby/kubyplugins/gui/BattlepassMenu.java` | <dark_gray> | 1 |  |
| ConfigEditorMenu | `de/kuby/kubyplugins/gui/ConfigEditorMenu.java` | <dark_gray> | 6 |  |
| ConfigListMenu | `de/kuby/kubyplugins/gui/ConfigListMenu.java` | <dark_gray> | 6 |  |
| CosmeticsMenu | `de/kuby/kubyplugins/gui/CosmeticsMenu.java` | <dark_gray> | 6 |  |
| DailyMenu | `de/kuby/kubyplugins/gui/DailyMenu.java` | <dark_gray> | 6 |  |
| DailyPotMenu | `de/kuby/kubyplugins/gui/DailyPotMenu.java` | <dark_gray> | 3 |  |
| EditRodMenu | `de/kuby/kubyplugins/gui/EditRodMenu.java` | <dark_gray>Blaze Rod | 3 |  |
| FriendsMenu | `de/kuby/kubyplugins/gui/FriendsMenu.java` | <dark_gray> | 5 |  |
| HomesMenu | `de/kuby/kubyplugins/gui/HomesMenu.java` | <dark_gray> | 5 |  |
| HubEditorMenu | `de/kuby/kubyplugins/gui/HubEditorMenu.java` | <dark_gray>Hub-Editor | 3 |  |
| InvestmentsMenu | `de/kuby/kubyplugins/gui/InvestmentsMenu.java` | <dark_gray> | 5 |  |
| JewelShopMenu | `de/kuby/kubyplugins/gui/JewelShopMenu.java` | <dark_gray> | 3 |  |
| JewelStoreEditorMenu | `de/kuby/kubyplugins/gui/JewelStoreEditorMenu.java` | <dark_gray>Juwelenshop-Editor  | 5 |  |
| JewelStoreMenu | `de/kuby/kubyplugins/gui/JewelStoreMenu.java` | <dark_gray> | 5 |  |
| KitAdminMenu | `de/kuby/kubyplugins/gui/KitAdminMenu.java` | <dark_gray> | 6 |  |
| KitMenu | `de/kuby/kubyplugins/gui/KitMenu.java` | <dark_gray> | 3 |  |
| KitPreviewMenu | `de/kuby/kubyplugins/gui/KitPreviewMenu.java` | <dark_gray> | 3 |  |
| KristalTradeMenu | `de/kuby/kubyplugins/gui/KristalTradeMenu.java` | <dark_gray> | 3 |  |
| LeaderboardMenu | `de/kuby/kubyplugins/gui/LeaderboardMenu.java` | <dark_gray> | 4 |  |
| MainMenu | `de/kuby/kubyplugins/gui/MainMenu.java` | <dark_gray> | 6 |  |
| MarketMenu | `de/kuby/kubyplugins/gui/MarketMenu.java` | <dark_gray> | 6 |  |
| MetaMenu | `de/kuby/kubyplugins/gui/MetaMenu.java` | <dark_gray> | 4 |  |
| ModeSelectMenu | `de/kuby/kubyplugins/gui/ModeSelectMenu.java` | <dark_gray> | 3 |  |
| OrdersMenu | `de/kuby/kubyplugins/gui/OrdersMenu.java` | <dark_gray> | 6 |  |
| PlayerSettingsMenu | `de/kuby/kubyplugins/gui/PlayerSettingsMenu.java` | <dark_gray>Info-Leiste | 3 |  |
| PlaytimeMenu | `de/kuby/kubyplugins/gui/PlaytimeMenu.java` | <dark_gray> | 5 |  |
| QuizVoteMenu | `de/kuby/kubyplugins/gui/QuizVoteMenu.java` | <dark_gray> | 3 |  |
| RankingMenu | `de/kuby/kubyplugins/gui/RankingMenu.java` | <dark_gray> | 4 |  |
| RtpQueueMenu | `de/kuby/kubyplugins/gui/RtpQueueMenu.java` | <dark_gray> | 3 |  |
| Menu | `de/kuby/kubyplugins/gui/RtpScreen.java` | <dark_gray> | 3 |  |
| SellMultiMenu | `de/kuby/kubyplugins/gui/SellMultiMenu.java` | <dark_gray> | 3 |  |
| SettingsMenu | `de/kuby/kubyplugins/gui/SettingsMenu.java` | <dark_gray> | 0 |  |
| ShopEditorMenu | `de/kuby/kubyplugins/gui/ShopEditorMenu.java` | <dark_red> | 4 |  |
| ShopItemEditMenu | `de/kuby/kubyplugins/gui/ShopItemEditMenu.java` | <dark_red> | 4 |  |
| ShopMenu | `de/kuby/kubyplugins/gui/ShopMenu.java` | <dark_gray> | 3 |  |
| ShopSectionEditMenu | `de/kuby/kubyplugins/gui/ShopSectionEditMenu.java` | <dark_red> | 6 |  |
| ShopSectionMenu | `de/kuby/kubyplugins/gui/ShopSectionMenu.java` | <dark_gray> | 3 |  |
| TagsMenu | `de/kuby/kubyplugins/gui/TagsMenu.java` | <dark_gray> | 4 |  |
| TeamMenu | `de/kuby/kubyplugins/gui/TeamMenu.java` | <dark_gray> | 4 |  |
| TeleportEffectMenu | `de/kuby/kubyplugins/gui/TeleportEffectMenu.java` | <dark_gray> | 4 |  |
| WorthEditorMenu | `de/kuby/kubyplugins/gui/WorthEditorMenu.java` | <dark_gray> | 6 |  |
| WorthMenu | `de/kuby/kubyplugins/gui/WorthMenu.java` | <dark_gray> | 6 |  |
| XpShopMenu | `de/kuby/kubyplugins/gui/XpShopMenu.java` | <dark_gray> | 6 |  |
| View | `de/kuby/kubyplugins/staff/StaffMenus.java` | <dark_gray> | 6 |  |

### KubySMP (13)
| Klasse | Datei | Titel | Reihen | eigener Hintergrund |
|---|---|---|---|---|
| Halle | `de/kuby/kubysmp/boss/BossMenu.java` | <dark_gray> | 5 |  |
| HerobrineWahl | `de/kuby/kubysmp/boss/BossMenu.java` | <dark_gray> | 6 |  |
| Bestenliste | `de/kuby/kubysmp/boss/BossMenu.java` | <dark_gray> | 6 |  |
| Versammlungen | `de/kuby/kubysmp/boss/BossMenu.java` | <dark_gray> | 6 |  |
| Runde | `de/kuby/kubysmp/boss/BossMenu.java` | <dark_gray> | 4 |  |
| BountiesMenu | `de/kuby/kubysmp/gui/BountiesMenu.java` | <dark_gray> | 5 |  |
| DuelMenu | `de/kuby/kubysmp/gui/DuelMenu.java` | <dark_gray> | 4 |  |
| InsuranceMenu | `de/kuby/kubysmp/gui/InsuranceMenu.java` | <dark_gray>Raid-Versicherung | 4 |  |
| Chest | `de/kuby/kubysmp/gui/SkillScreen.java` | <dark_gray> | 4 |  |
| ClassChest | `de/kuby/kubysmp/gui/SkillScreen.java` | <dark_gray> | 3 |  |
| TournamentAdminMenu | `de/kuby/kubysmp/gui/TournamentAdminMenu.java` | <dark_red> | 5 |  |
| TournamentMenu | `de/kuby/kubysmp/gui/TournamentMenu.java` | <dark_gray> | 4 |  |
| TrophyMenu | `de/kuby/kubysmp/gui/TrophyMenu.java` | <dark_gray> | 5 |  |

### KubySurvival (14)
| Klasse | Datei | Titel | Reihen | eigener Hintergrund |
|---|---|---|---|---|
| ClaimMenu | `de/kuby/kubysurvival/claim/ClaimMenu.java` | <gold>Grundstücke | 6 |  |
| FarmpassMenu | `de/kuby/kubysurvival/farmpass/FarmpassMenu.java` | <dark_green>☘ Farmpass | 6 |  |
| FarmpassPetMenu | `de/kuby/kubysurvival/farmpass/FarmpassPetMenu.java` | <dark_green>Farmpass-Haustiere | 5 |  |
| HeadMenu | `de/kuby/kubysurvival/heads/HeadMenu.java` | <dark_gray>»</dark_gray> <#B47CF2><b> | 6 |  |
| JobMenu | `de/kuby/kubysurvival/jobs/JobMenu.java` | <dark_green>Jobs | 6 |  |
| TokenShopMenu | `de/kuby/kubysurvival/jobs/TokenShopMenu.java` | <light_purple>Token-Shop | 6 |  |
| PetMenu | `de/kuby/kubysurvival/pets/PetMenu.java` | <gold>Haustiere | 6 |  |
| MilestoneMenu | `de/kuby/kubysurvival/quests/MilestoneMenu.java` | <gold>Meilensteine | 4 |  |
| QuestMenu | `de/kuby/kubysurvival/quests/QuestMenu.java` | <gold>Quests | 6 |  |
| SideQuestMenu | `de/kuby/kubysurvival/quests/SideQuestMenu.java` | <gold>Nebenquests | 5 |  |
| ShopManageMenu | `de/kuby/kubysurvival/shops/ShopManageMenu.java` | <dark_blue>Dein Laden | 5 |  |
| ShopMenu | `de/kuby/kubysurvival/shops/ShopMenu.java` | <dark_blue>Laden | 3 |  |
| WarpMenu | `de/kuby/kubysurvival/shops/WarpMenu.java` | <dark_purple>Deine Warps | 6 |  |
| TokenEnchantMenu | `de/kuby/kubysurvival/tokens/TokenEnchantMenu.java` | <light_purple>Besondere Verzauberungen | 4 |  |

### KubySkyblock (2)
| Klasse | Datei | Titel | Reihen | eigener Hintergrund |
|---|---|---|---|---|
| IslandMenu | `de/kuby/kubyskyblock/gui/IslandMenu.java` | <dark_gray> | 4 |  |
| TemplateMenu | `de/kuby/kubyskyblock/gui/TemplateMenu.java` | <dark_gray> | 3 |  |

