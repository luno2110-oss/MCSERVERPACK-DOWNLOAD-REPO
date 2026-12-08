package de.kuby.kubysurvival.angeln;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Canvas.Span;
import de.kuby.kubyplugins.ui.KitData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Angel-Menüs als Canvas, Maße aus den Referenz-Clips (GUI-Pixel): Breite 390, Kopf 52 hoch, Kästen mit
 * Titel bei (10, 10) und Text ab x = 12, Kacheln 192 x 34 in zwei Spalten (Abstand 6, Raster 36), Knöpfe 22 hoch.
 * Nur Darstellung; Daten kommen als View-Records, Klicks über {@link Nav}.
 */
public final class AngelScreens {

    public static final int W = 390;
    /** Alle Angel-Menüs gleich hoch, dann steht der Kopf beim Blättern immer an derselben Stelle. */
    public static final int HEIGHT = 470;

    static final TextColor CYAN = TextColor.color(0x62CDFF), GRAY = TextColor.color(0xA0A0A8),
            LIGHT = TextColor.color(0xCAD2D4), WHITE = TextColor.color(0xF0F0F0), AQUA = TextColor.color(0x6FE3D2),
            GREEN = TextColor.color(0x6CE86E), LCYAN = TextColor.color(0xA3E3F3), ON_TEAL = TextColor.color(0x1C1400),
            ON_GREEN = TextColor.color(0x1C1400), ON_PURPLE = TextColor.color(0xF6ECFF), GOLD_T = TextColor.color(0xF8D35A),
            RED = TextColor.color(0xFF6A6A), TAB = TextColor.color(0xE0E0E0);

    /** Farbthema eines Kastens: Rahmen und Akzentfarbe (Titel, Pfeil). */
    public enum Theme {
        NAVY(KitData.Box.NAVY, 0x62CDFF), GREEN(KitData.Box.GREEN, 0x6CE086), GOLD(KitData.Box.GOLD, 0xF8D35A),
        PURPLE(KitData.Box.PURPLE, 0xCA8AFA), TEAL(KitData.Box.TEAL, 0x6FE3D2);

        final KitData.Box box;
        final TextColor accent;

        Theme(KitData.Box box, int accent) {
            this.box = box;
            this.accent = TextColor.color(accent);
        }
    }

    /** Klick-Ziele der Menüs (AngelMenus). */
    public interface Nav {
        Consumer<Player> main();

        Consumer<Player> book(Water w);

        Consumer<Player> detail(FishSpecies s);

        Consumer<Player> rod();

        Consumer<Player> baits();

        Consumer<Player> dealer();

        Consumer<Player> orders();

        Consumer<Player> top(String tab);

        Consumer<Player> help();

        Consumer<Player> toZone();

        Consumer<Player> buyUpgrade(Upgrade u);

        Consumer<Player> buyAutoSell();

        Consumer<Player> buyAutoSellAll();

        Consumer<Player> toggleAutoSellAll();

        /** Goldene Autoangel kaufen: mit Juwelen (true) oder Coins (false). */
        Consumer<Player> buyAutoAngel(boolean jewels);

        Consumer<Player> toggleAutoAngel();

        Consumer<Player> buyBoost();

        Consumer<Player> pass();

        Consumer<Player> market();

        Consumer<Player> tokenShop();

        Consumer<Player> bait(Bait b, String action);

        Consumer<Player> sell(AngelService.SellMode mode);

        /** Angel-Shop: Reiter 0 Coins, 1 Juwelen. */
        Consumer<Player> shop(int tab);

        /** Angel-Shop auf Reiter tab, Seite page. */
        default Consumer<Player> shop(int tab, int page) {
            return shop(tab);
        }

        /** Angel kaufen ("buy") oder wieder holen ("take"). */
        Consumer<Player> rodAction(Rod r, String action);

        /** Angelwelt: Übersicht der Gewässer. */
        Consumer<Player> world();

        /** Angelwelt auf Seite page (vier Gewässer je Seite). */
        default Consumer<Player> world(int page) {
            return world();
        }

        /** In die Angelwelt reisen: an ein Gewässer (id) oder zum Spawn (null). */
        Consumer<Player> travel(String spot);
    }

    private AngelScreens() {
    }

    // =================================================================================================================
    // Bausteine
    // =================================================================================================================

    /** Kopf: Zurück-Knopf (optional), großes Icon, Titel, Untertitel, rechts ein Wert. */
    static void head(Canvas c, Theme t, Consumer<Player> back, KitData.Icon icon, String title, String sub,
                     List<Span> right) {
        c.box(0, 0, W, 52, t.box);
        int x = 10;
        if (back != null) {
            c.back(11, 9);
            c.action(11, 9, 20, 20, back, "Zurück");
            x = 40;
        }
        c.icon(x, 10, icon, true);
        int tx = back != null ? 78 : 48;
        c.text(tx, 12, title, t.accent, true);
        if (sub != null) c.text(tx, 25, Canvas.fit(sub, false, W - tx - 12 - (right == null ? 0 : Canvas.width(right) + 8)), GRAY, false);
        if (right != null) c.textRight(380, 15, right);
    }

    /** Kachel 192 x 34: Icon, Titel, Untertitel, Pfeil; ganz klickbar mit Tooltip. */
    static void tile(Canvas c, int x, int y, Theme t, KitData.Icon icon, String title, TextColor titleColor,
                     List<Span> sub, boolean arrow, Consumer<Player> click, String hover) {
        c.box(x, y, 192, 34, t.box);
        if (icon != null) c.icon(x + 9, y + 9, icon, false);
        int tx = icon != null ? x + 34 : x + 10;
        int max = (arrow ? x + 174 : x + 184) - tx;
        c.text(tx, sub == null ? y + 13 : y + 6, Canvas.fit(title, true, max), titleColor == null ? t.accent : titleColor, true);
        if (sub != null) c.text(tx, y + 18, sub);
        if (arrow) c.text(x + 178, y + 13, "›", t.accent, false);
        if (click != null) c.action(x, y, 192, 34, click, hover);
    }

    static List<Span> spans(Object... parts) {
        List<Span> out = new ArrayList<>();
        for (int i = 0; i + 1 < parts.length; i += 2) out.add(Span.of((String) parts[i], (TextColor) parts[i + 1]));
        return out;
    }

    /** Reiter: aktiver Reiter türkis, andere dunkel. Gibt die nächste y-Position (unter den Reitern) zurück. */
    static int tabs(Canvas c, int y, List<String> labels, int active, List<Consumer<Player>> clicks) {
        int x = 0;
        for (int i = 0; i < labels.size(); i++) {
            boolean on = i == active;
            int w = Canvas.width(labels.get(i), on) + 16;
            if (x + w > W) {
                x = 0;
                y += 27;
            }
            c.button(x, y, w, on ? KitData.Button.TEAL : KitData.Button.DARK, labels.get(i), on ? ON_TEAL : TAB, on);
            if (!on) c.action(x, y, w, 22, clicks.get(i), labels.get(i));
            x += w + 4;
        }
        return y + 22;
    }

    static int textButton(Canvas c, int x, int y, KitData.Button style, String label, TextColor color, boolean bold,
                          Consumer<Player> click, String hover) {
        int w = Canvas.width(label, bold) + 16;
        c.button(x, y, w, style, label, color, bold);
        if (click != null) c.action(x, y, w, 22, click, hover);
        return w;
    }

    static int textButtonRight(Canvas c, int right, int y, KitData.Button style, String label, TextColor color,
                               boolean bold, Consumer<Player> click, String hover) {
        int w = Canvas.width(label, bold) + 16;
        return textButton(c, right - w, y, style, label, color, bold, click, hover);
    }

    static KitData.Icon fishIcon(FishSpecies s, boolean known) {
        return KitData.Icon.valueOf((known ? "FISH_" : "FISHX_") + s.id().toUpperCase(java.util.Locale.ROOT));
    }

    // =================================================================================================================
    // Hauptmenü
    // =================================================================================================================

    public record MainView(long points, int level, String rank, long nextLevelPoints, double levelFrac, int catches,
                           int weekCatches, int species, long earned, int bestStreak, int treasures, int jobBonus,
                           int jobLevel, List<FishSpecies> fishOfDay, boolean golden, long goldenSeconds,
                           double luck, double faster, String activeBait, KitData.Icon activeBaitIcon,
                           int activeBaitCount, long fishValue,
                           int ordersDone, boolean hasZone, int rodsOwned, boolean worldReady) {}

    public static Canvas main(MainView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        head(c, Theme.NAVY, null, KitData.Icon.ROD, "ANGELN", v.rank + " · Level " + v.level,
                List.of(Span.of("Angel-Punkte ", GRAY), Span.bold(AngelText.num(v.points), AQUA)));

        // Zur Angel-Zone (nur wenn eingerichtet): kleiner Link im Kopf unter den Punkten
        if (v.hasZone) {
            String zl = "» Zur Angel-Zone";
            c.textRight(380, 30, zl, AQUA, false);
            c.action(380 - Canvas.width(zl, false), 27, Canvas.width(zl, false), 12, nav.toZone(),
                    "+10 % Glück, Mythen-Fische und Schätze");
        }

        // Profil (links) und Heute (rechts) in einem Kasten: das Menü passt so ohne Scrollen auch bei GUI-Größe 3
        // auf 1080p (vorher 422 px hoch, Platz 290; Wunsch des Besitzers: „die Leiste wird dort nicht benötigt“)
        c.box(0, 56, W, 70, KitData.Box.NAVY);
        c.text(10, 66, "Dein Profil", CYAN, true);
        c.textRight(188, 66, v.jobBonus >= 0 ? "Job +" + v.jobBonus + " %" : "ohne Angler-Job", GRAY, false);
        int lw = c.text(12, 80, "Level " + v.level, WHITE, true);
        int bx = 12 + lw + 6;
        c.bar(bx, 80, 188 - bx, v.levelFrac, KitData.Fill.GOLD);
        row2(c, 92, "Fänge", AngelText.num(v.catches) + " · Woche " + AngelText.num(v.weekCatches));
        row2(c, 103, "Fischbuch", v.species + "/" + FishSpecies.ALL.size());
        row2(c, 114, "Verdient", AngelText.money(v.earned));
        c.action(0, 56, 196, 70, nav.top("woche"), v.level >= 100 ? "Höchstes Level erreicht"
                : "Noch " + AngelText.num(v.nextLevelPoints) + " Punkte bis Level " + (v.level + 1)
                + " · Beste Serie x" + v.bestStreak + " · Schätze " + AngelText.num(v.treasures));

        c.text(204, 66, "Heute", CYAN, true);
        c.textRight(380, 66, "+50 % Preis", GREEN, false);
        int fy = 76;
        for (FishSpecies s : v.fishOfDay) {
            c.icon(203, fy, fishIcon(s, true), false);
            c.text(224, fy + 4, Canvas.fit(s.name(), false, 380 - 224), s.rarity().color(), false);
            fy += 17;
        }
        c.textRight(380, 114, v.golden ? "Goldene Stunde noch " + AngelText.duration(v.goldenSeconds)
                : "Goldene Stunde in " + AngelText.duration(v.goldenSeconds), GRAY, false);
        c.action(198, 56, 192, 70, nav.dealer(), "Fische des Tages: +50 % beim Händler");

        // Kacheln in drei Spalten
        int y = 130;
        small(c, 0, y, Theme.NAVY, KitData.Icon.FISH_BOOK, "Fischbuch", v.species + "/" + FishSpecies.ALL.size() + " Arten",
                nav.book(Water.FLUSS), "Alle Arten, Rekorde und wo sie beißen");
        small(c, 1, y, Theme.NAVY, KitData.Icon.ROD, "Rute & Upgrades", "Glück +" + AngelText.dec(Math.round(v.luck)) + " %",
                nav.rod(), "Verbessere deine Angel dauerhaft · Glück +" + AngelText.dec(Math.round(v.luck)) + " %, Tempo +"
                        + AngelText.dec(Math.round(v.faster)) + " %");
        small(c, 2, y, Theme.NAVY, v.activeBaitIcon == null ? KitData.Icon.BUNDLE : v.activeBaitIcon, "Köder",
                v.activeBait == null ? "Kein Köder aktiv" : v.activeBait + " (" + v.activeBaitCount + ")",
                nav.baits(), "Köder kaufen, basteln und wechseln");
        y += 32;
        small(c, 0, y, Theme.NAVY, KitData.Icon.EMERALD, "Fischhändler", "Fische: " + AngelText.money(v.fishValue),
                nav.dealer(), "Fische zum Tagespreis verkaufen");
        small(c, 1, y, Theme.NAVY, KitData.Icon.BOOK_PLAIN, "Tagesaufträge", v.ordersDone + "/3 erledigt",
                nav.orders(), "Drei neue Aufträge jeden Tag");
        small(c, 2, y, Theme.NAVY, KitData.Icon.GOLD_HELMET, "Bestenliste", "Woche & Rekorde",
                nav.top("woche"), "Die besten Angler: Woche, Ränge und Rekorde");
        y += 32;
        small(c, 0, y, Theme.TEAL, Rod.DIAMANT.icon(), "Angel-Shop", v.rodsOwned + "/11 Angeln",
                nav.shop(0), "Holz- bis Netherite-Angel für Coins, jede mit eigenen Vorteilen");
        small(c, 1, y, Theme.PURPLE, Rod.GOETTLICH.icon(), "Juwelen-Angeln", "Rainbow bis Göttlich",
                nav.shop(1), "Die stärksten Angeln, nur für Juwelen: Rainbow, Void, Göttlich");
        small(c, 2, y, Theme.GOLD, Rod.KOSMOS.icon(), "Angelpass", "75 Stufen",
                nav.pass(), "Pass-Vorteile, Belohnungen, Stufen und 3 besondere Angeln");
        y += 32;
        small(c, 0, y, Theme.TEAL, KitData.Icon.FILLED_MAP, "Angelwelt", v.worldReady ? "8 Gewässer" : "nicht eingerichtet",
                nav.world(), "Eigene Welt zum Angeln: Gewässer mit Boni, manche nur mit Angel, Köder und Level");
        small(c, 1, y, Theme.PURPLE, KitData.Icon.EMERALD, "Fisch-Markt", "Seltene Fische",
                nav.market(), "Extrem seltene Fische gegen Juwelen kaufen und anbieten");
        small(c, 2, y, Theme.NAVY, KitData.Icon.BOOK, "So geht's", "Kurz erklärt",
                nav.help(), "Angeln in Survival kurz erklärt");
        return c;
    }

    /** Selbsttest: Hauptmenü mit langen Namen und großen Zahlen (muss ohne Scrollen passen). */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        Nav nav = (Nav) java.lang.reflect.Proxy.newProxyInstance(Nav.class.getClassLoader(), new Class<?>[]{Nav.class},
                (o, m, a) -> m.getReturnType() == Consumer.class ? no : m.getName().equals("toString") ? "Nav" : null);
        List<FishSpecies> day = new ArrayList<>(FishSpecies.ALL.subList(0, Math.min(2, FishSpecies.ALL.size())));
        for (boolean zone : new boolean[]{false, true}) {
            reg.accept("Angeln Hauptmenü" + (zone ? " mit Zone" : ""), () -> main(new MainView(99_999_999L, 100,
                    "WWWWWWWWWWWW", 0, 1.0, 9_999_999, 99_999, FishSpecies.ALL.size(), 999_999_999_999L, 999, 99_999, 50,
                    100, day, zone, 86_399, 999, 999, "WWWWWWWWWWWWWWWW", null, 999, 999_999_999_999L, 3, zone, 11, true), nav));
        }
    }

    /** Kachel 128 x 30 in einer von drei Spalten (0, 1, 2): Icon, Titel, eine Zeile darunter; ganz klickbar. */
    static void small(Canvas c, int col, int y, Theme t, KitData.Icon icon, String title, String sub,
                      Consumer<Player> click, String hover) {
        int x = col * 131;
        c.box(x, y, 128, 30, t.box);
        if (icon != null) c.icon(x + 7, y + 7, icon, false);
        int tx = x + 28, max = 128 - 28 - 5;
        c.text(tx, y + 6, Canvas.fit(title, true, max), t.accent, true);
        c.text(tx, y + 17, Canvas.fit(sub, false, max), GRAY, false);
        c.action(x, y, 128, 30, click, hover);
    }

    private static void row2(Canvas c, int y, String label, String value) {
        c.text(12, y, label, GRAY, false);
        c.textRight(188, y, value, WHITE, false);
    }

    // =================================================================================================================
    // Angelwelt
    // =================================================================================================================

    /** Voraussetzung eines Gewässers: Text und ob sie erfüllt ist. */
    public record SpotReq(String text, boolean ok) {}

    public record SpotCard(String id, String name, int color, String water, FishSpecies icon, String bonus,
                           List<SpotReq> reqs, boolean open, boolean here) {}

    public record WorldView(List<SpotCard> cards, int level, boolean ready, int page) {
        public WorldView(List<SpotCard> cards, int level, boolean ready) {
            this(cards, level, ready, 0);
        }
    }

    /** Gewässer je Seite: zwei Reihen zu zwei Karten, darunter Blättern und Knöpfe, ohne Scrollen. */
    static final int SPOTS_PER = 4;

    public static Canvas world(WorldView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        long open = v.cards.stream().filter(SpotCard::open).count();
        head(c, Theme.TEAL, nav.main(), KitData.Icon.FILLED_MAP, "ANGELWELT",
                v.ready ? open + "/" + v.cards.size() + " Gewässer offen · jedes anders gut" : "Noch nicht eingerichtet",
                List.of(Span.of("Level ", GRAY), Span.bold(String.valueOf(v.level), AQUA)));
        int page = Canvas.clampPage(v.page, v.cards.size(), SPOTS_PER);
        List<SpotCard> shown = Canvas.slice(v.cards, page, SPOTS_PER);
        for (int i = 0; i < shown.size(); i++) {
            SpotCard s = shown.get(i);
            int x = (i % 2) * 198, y = 58 + (i / 2) * 94;
            c.box(x, y, 192, 90, s.open ? (s.here ? KitData.Box.GOLD : Theme.TEAL.box) : KitData.Box.NAVY);
            if (s.icon != null) c.icon(x + 8, y + 8, fishIcon(s.icon, true), false);
            TextColor name = TextColor.color(s.color);
            c.text(x + 30, y + 7, Canvas.fit(s.name, true, 154), s.open ? name : GRAY, true);
            c.text(x + 30, y + 18, Canvas.fit(s.water, false, 154), GRAY, false);
            c.text(x + 8, y + 31, Canvas.fit(s.bonus, false, 176), s.open ? GREEN : LIGHT, false);
            int ry = y + 43;
            for (SpotReq r : s.reqs) {
                c.text(x + 8, ry, Canvas.fit((r.ok ? "✓ " : "✗ ") + r.text, false, 176), r.ok ? GREEN : RED, false);
                ry += 11;
            }
            if (v.ready && s.open) {
                textButtonRight(c, x + 184, y + 62, KitData.Button.TEAL, s.here ? "Hier" : "Hinreisen", ON_TEAL, true,
                        nav.travel(s.id), "Zum " + s.name);
            } else {
                c.textRight(x + 184, y + 69, v.ready ? "Gesperrt" : "Bald", GRAY, false);
            }
        }
        int by = 58 + ((shown.size() + 1) / 2) * 94;
        by += c.pager(by, page, Canvas.pages(v.cards.size(), SPOTS_PER), nav::world, LIGHT, GRAY);
        if (v.ready) {
            textButton(c, 0, by, KitData.Button.DARK, "Zum Spawn der Angelwelt", TAB, false, nav.travel(null),
                    "Spawn-Insel mit Stegen zu allen Gewässern");
        }
        textButtonRight(c, W, by, KitData.Button.DARK, "Zurück", TAB, false, nav.main(), "Zum Angel-Menü");
        return c;
    }

    // =================================================================================================================
    // Fischbuch
    // =================================================================================================================

    public record BookEntry(FishSpecies species, int caught, double best) {}

    public record BookView(Water water, List<BookEntry> entries, int pageCaught, boolean pageDone, int total,
                           long pageCoins, long pageTokens) {}

    public static Canvas book(BookView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        int pageSize = v.entries.size();
        boolean full = v.pageCaught >= pageSize;
        // Belohnung gibt es einmal je Seite; wer sie schon hat (alte, kleinere Seite), sieht nur den Stand
        String sub = v.pageCaught + "/" + pageSize + " gefangen · " + (full ? "Seite komplett ✓"
                : v.pageDone ? "Belohnung schon erhalten"
                : "volle Seite: " + AngelText.money(v.pageCoins) + " + " + v.pageTokens + " Tokens");
        head(c, Theme.NAVY, nav.main(), KitData.Icon.FISH_BOOK, v.water.upper(), sub,
                List.of(Span.bold(v.total + "/" + FishSpecies.ALL.size(), AQUA)));
        List<String> labels = new ArrayList<>();
        List<Consumer<Player>> clicks = new ArrayList<>();
        for (Water w : Water.values()) {
            labels.add(w.label);
            clicks.add(nav.book(w));
        }
        int y = tabs(c, 54, labels, v.water.ordinal(), clicks) + 14;
        for (int i = 0; i < v.entries.size(); i++) {
            BookEntry e = v.entries.get(i);
            FishSpecies s = e.species;
            boolean known = e.caught > 0;
            int tx = (i % 2) * 198, ty = y + (i / 2) * 36;
            String subText = known ? s.rarity().label + " · " + e.caught + "x" + (e.best > 0 ? " · bis " + AngelText.kg(e.best) : "")
                    : s.rarity().label + " · noch offen";
            tile(c, tx, ty, Theme.NAVY, fishIcon(s, known), known ? s.name() : "???", s.rarity().color(),
                    spans(subText, GRAY), true, nav.detail(s), "Mehr zu diesem Fisch");
        }
        return c;
    }

    // =================================================================================================================
    // Fisch-Details
    // =================================================================================================================

    public record DetailView(FishSpecies species, int caught, double best, String recordName, double recordKg,
                             long minPrice, long maxPrice, int bonus, boolean inZoneOnly) {}

    public static Canvas detail(DetailView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        FishSpecies s = v.species;
        boolean known = v.caught > 0;
        c.box(0, 0, W, 52, KitData.Box.NAVY);
        c.back(11, 9);
        c.action(11, 9, 20, 20, nav.book(s.water()), "Zurück zum Fischbuch");
        c.icon(40, 10, fishIcon(s, known), true);
        c.text(78, 12, known ? s.name() : "???", s.rarity().color(), true);
        c.text(78, 25, s.rarity().label + " · " + s.water().label, GRAY, false);
        c.textRight(380, 15, List.of(Span.of(known ? v.caught + "x gefangen" : "noch nicht gefangen", known ? AQUA : GRAY)));

        c.box(0, 54, W, 74, KitData.Box.NAVY);
        c.text(10, 64, "Wo sie beißen", CYAN, true);
        c.text(12, 78, "Gewässer", GRAY, false);
        c.textRight(380, 78, v.inZoneOnly ? "Nur in der Angel-Zone" : s.water().label, WHITE, false);
        c.text(12, 89, "Tageszeit", GRAY, false);
        c.textRight(380, 89, s.night() ? "Beißt nachts doppelt so oft" : "Tag und Nacht", WHITE, false);
        c.text(12, 100, "Gewicht", GRAY, false);
        c.textRight(380, 100, AngelText.kg(s.minKg()) + " bis " + AngelText.kg(s.maxKg()), WHITE, false);
        c.text(12, 111, "Preis beim Händler", GRAY, false);
        c.textRight(380, 111, List.of(Span.of(AngelText.money(v.minPrice) + " bis " + AngelText.money(v.maxPrice), AQUA),
                Span.of(v.bonus > 0 ? "  +" + v.bonus + " %" : "", GREEN)));

        c.box(0, 139, W, 52, KitData.Box.NAVY);
        c.text(10, 149, "Rekorde", CYAN, true);
        c.text(12, 163, "Dein schwerster", GRAY, false);
        c.textRight(380, 163, v.best > 0 ? AngelText.kg(v.best) : "-", WHITE, false);
        c.text(12, 174, "Server-Rekord", GRAY, false);
        c.textRight(380, 174, v.recordName == null ? "noch keiner" : v.recordName + " · " + AngelText.kg(v.recordKg),
                GOLD_T, false);
        return c;
    }

    // =================================================================================================================
    // Rute & Upgrades
    // =================================================================================================================

    public record RodView(double luck, double faster, double treasure, int[] levels, boolean autoSell,
                          long autoSellTokens, String armed, long coins, long tokens, boolean autoSellAll, boolean autoSellAllOn,
                          long autoSellAllJewels, long jewels, long boostLeft, long boostTokens, long boostMinutes, boolean half,
                          boolean autoAngel, boolean autoAngelOn, long autoAngelCoins, long autoAngelJewels, Featured feat) {
        public RodView(double luck, double faster, double treasure, int[] levels, boolean autoSell, long autoSellTokens, String armed,
                       long coins, long tokens, boolean autoSellAll, boolean autoSellAllOn, long autoSellAllJewels, long jewels,
                       long boostLeft, long boostTokens, long boostMinutes, boolean half) {
            this(luck, faster, treasure, levels, autoSell, autoSellTokens, armed, coins, tokens, autoSellAll, autoSellAllOn,
                    autoSellAllJewels, jewels, boostLeft, boostTokens, boostMinutes, half, false, true, 5_000_000, 350, Featured.NONE);
        }

        public RodView(double luck, double faster, double treasure, int[] levels, boolean autoSell, long autoSellTokens, String armed,
                       long coins, long tokens) {
            this(luck, faster, treasure, levels, autoSell, autoSellTokens, armed, coins, tokens, false, false, 250, 0, 0, 450, 5, false);
        }
    }

    /**
     * Neon und Angebot wie im Juwelen-, XP- und Token-Shop: je Bereich nur das eine hervorgehobene Stück (key, z. B.
     * "rod:void", "up:GROSSFANG", "autoangel", "bait:GOLD"). badge: Angebots-Schild oder null, off: Rabatt in %, more:
     * „mehr zum selben Preis“ in % (nur Köder).
     */
    public record Featured(String key, String badge, int off, int more) {
        public static final Featured NONE = new Featured(null, null, 0, 0);

        public static Featured of(String key, de.kuby.kubyplugins.service.ShopOffers.Deal d) {
            if (d == null) return new Featured(key, null, 0, 0);
            var t = d.type();
            return new Featured(key, d.badge(false), t == de.kuby.kubyplugins.service.ShopOffers.Type.DISCOUNT ? d.percent() : 0,
                    t == de.kuby.kubyplugins.service.ShopOffers.Type.MORE ? d.percent() : 0);
        }

        boolean is(String k) {
            return key != null && key.equals(k);
        }

        /** Preis des Stücks k, mit Rabatt, wenn es das hervorgehobene ist (wie ShopOffers.Deal.price). */
        long price(String k, long p) {
            return is(k) && off > 0 && p > 0 ? Math.max(1, Math.round(p * (100 - off) / 100.0)) : p;
        }

        long amount(String k, long n) {
            return is(k) && more > 0 ? n + Math.round(n * more / 100.0) : n;
        }

        /** Schild: lang für große Karten, kurz für kleine. */
        String tag(boolean small) {
            return badge != null ? "★ " + badge : small ? "★ TOP" : "★ BESTER WERT";
        }
    }

    static final TextColor TAG = TextColor.color(0xFFE27A), ON_GOLD = TextColor.color(0x1C1400);

    /** „5 Mio“, „2,5 Mio“, sonst „125.000$“. */
    static String shortMoney(long v) {
        return v >= 1_000_000 ? AngelText.dec(Math.floor(v / 100_000.0) / 10.0) + " Mio" : AngelText.money(v);
    }

    /** Schild rechtsbündig in einer Zeile; gibt die Breite zurück, die der Text links davon frei lassen muss. */
    private static int tagRight(Canvas c, int right, int y, String tag) {
        c.textRight(right, y, tag, TAG, false);
        return Canvas.width(tag, false) + 6;
    }

    /** Angelpass: Coin- und Token-Preise beim Angeln halbiert (Juwelen nicht). */
    static long cost(long price, boolean half) {
        return half ? (price + 1) / 2 : price;
    }

    public static Canvas rod(RodView v, Nav nav) {
        // Karten in zwei Spalten (v2.07): vorher eine lange Liste, die scrollen musste
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        // Kopf: Werte der Angel statt eigenem Kasten (spart Höhe)
        head(c, Theme.NAVY, nav.main(), KitData.Icon.ROD, "Rute & Upgrades", null, null);
        int tx = nav.main() != null ? 78 : 48;
        c.text(tx, 25, List.of(Span.of("Glück ", GRAY), Span.bold("+" + AngelText.dec(Math.round(v.luck)) + " %", WHITE),
                Span.of("  Wartezeit ", GRAY), Span.bold("-" + AngelText.dec(Math.round(v.faster)) + " %", WHITE),
                Span.of("  Schatz ", GRAY), Span.bold(AngelText.dec(v.treasure) + " %", WHITE)));
        c.text(tx, 35, Canvas.fit("Angel-Zone: +10 % Glück, -10 % Wartezeit · gilt für jede Angel", false, W - tx - 12), LIGHT, false);

        // oben die Goldene Autoangel über die ganze Breite, darunter 4 Reihen zu 2 Karten (passt ohne Scrollen)
        autoAngelCard(c, 46, v, nav);
        int i = 0;
        for (Upgrade u : Upgrade.values()) {
            int lv = v.levels[u.ordinal()];
            int x = (i % 2) * 198, y = ROD_Y + (i / 2) * ROD_ROW;
            i++;
            String key = "up:" + u.name();
            boolean feat = v.feat.is(key) && lv < u.max;
            card(c, x, y, u.icon, u.label, CYAN, lv + "/" + u.max, feat ? null : "Jetzt: " + u.effect(lv));
            if (feat) {
                c.highlight(x, y, 192, 52, Canvas.Highlight.NEON_LEGEND);
                int tw = tagRight(c, x + 184, y + 17, v.feat.tag(true));
                c.text(x + 28, y + 17, Canvas.fit("Jetzt: " + u.effect(lv), false, 156 - tw), LIGHT, false);
            }
            if (lv < u.max) {
                boolean armed = key.equals(v.armed);
                String label = armed ? "Nochmal!" : "Kaufen · " + AngelText.money(v.feat.price(key, cost(u.price(lv), v.half)));
                int bw = textButtonRight(c, x + 186, y + 27, KitData.Button.GREEN, label, ON_GREEN, true, nav.buyUpgrade(u),
                        "Nächste Stufe: " + u.effect(lv + 1) + " · Zweimal klicken zum Kaufen");
                c.text(x + 8, y + 34, Canvas.fit("→ " + u.effect(lv + 1), false, 192 - 8 - bw - 14), GREEN, false);
            } else {
                c.text(x + 8, y + 34, "Höchste Stufe erreicht", GOLD_T, false);
            }
        }
        // Auto-Verkauf
        int x = (i % 2) * 198, y = ROD_Y + (i / 2) * ROD_ROW;
        i++;
        card(c, x, y, KitData.Icon.HOPPER, "Auto-Verkauf", CYAN, null, "Fische bis Ungewöhnlich sofort verkauft");
        if (v.autoSell) {
            c.textRight(x + 184, y + 34, "Aktiv ✓", GREEN, true);
        } else {
            boolean armed = "autosell".equals(v.armed);
            textButtonRight(c, x + 186, y + 27, KitData.Button.PURPLE, armed ? "Nochmal!" : "Kaufen · " + cost(v.autoSellTokens, v.half) + " Tokens",
                    ON_PURPLE, true, nav.buyAutoSell(), "Zweimal klicken zum Kaufen · Du hast " + v.tokens + " Tokens");
        }
        // Auto-Verkauf Plus (Juwelen): alle Fische
        x = (i % 2) * 198;
        y = ROD_Y + (i / 2) * ROD_ROW;
        i++;
        card(c, x, y, KitData.Icon.HOPPER, "Auto-Verkauf Plus", TextColor.color(0x5FE3A0), null, "Alle Fische außer Silber, Gold, Diamant");
        if (v.autoSellAll) {
            textButtonRight(c, x + 186, y + 27, v.autoSellAllOn ? KitData.Button.GREEN : KitData.Button.PURPLE,
                    v.autoSellAllOn ? "An ✓" : "Aus", v.autoSellAllOn ? ON_GREEN : ON_PURPLE, true, nav.toggleAutoSellAll(),
                    "Klick: an- oder ausschalten");
        } else {
            boolean armed = "autosellall".equals(v.armed);
            textButtonRight(c, x + 186, y + 27, KitData.Button.PURPLE, armed ? "Nochmal!" : "Kaufen · " + v.autoSellAllJewels + " Juwelen",
                    ON_PURPLE, true, nav.buyAutoSellAll(), "Zweimal klicken zum Kaufen · Du hast " + AngelText.num(v.jewels) + " Juwelen");
        }
        // Angelboost (Tokens): +400 % Glück
        x = (i % 2) * 198;
        y = ROD_Y + (i / 2) * ROD_ROW;
        i++;
        card(c, x, y, KitData.Icon.EXPERIENCE, "Angelboost", GOLD_T, null,
                v.boostLeft > 0 ? "Aktiv: noch " + AngelText.duration(v.boostLeft) : "+400 % Glück für " + v.boostMinutes + " Minuten");
        boolean armedB = "boost".equals(v.armed);
        textButtonRight(c, x + 186, y + 27, KitData.Button.PURPLE, armedB ? "Nochmal!" : "Kaufen · " + cost(v.boostTokens, v.half) + " Tokens",
                ON_PURPLE, true, nav.buyBoost(), "+400 % Glück für " + v.boostMinutes + " Minuten, nochmal kaufen verlängert · Zweimal klicken"
                        + " · Du hast " + v.tokens + " Tokens");
        // letzte Zelle: Doppelfang im Token-Shop
        x = (i % 2) * 198;
        y = ROD_Y + (i / 2) * ROD_ROW;
        card(c, x, y, KitData.Icon.COD, "Doppelfang", TextColor.color(0xD6A4FF), null, "Chance auf zwei Fische auf einmal");
        textButtonRight(c, x + 186, y + 27, KitData.Button.PURPLE_LINE, "Im Token-Shop ›", TextColor.color(0xD6A4FF), false,
                nav.tokenShop(), "Doppelfang gibt es im Token-Shop");
        return c;
    }

    /** Rute & Upgrades: erste Reihe der Karten und Abstand der Reihen (Autoangel-Karte darüber). */
    static final int ROD_Y = 100, ROD_ROW = 54;

    /** Goldene Autoangel: breite Gold-Karte mit Gold-Knöpfen (Coins oder Juwelen), danach An/Aus. */
    private static void autoAngelCard(Canvas c, int y, RodView v, Nav nav) {
        String key = AngelService.AUTO_ANGEL;
        c.box(0, y, W, 52, KitData.Box.GOLD);
        boolean feat = v.feat.is(key) && !v.autoAngel;
        if (feat) c.highlight(0, y, W, 52, Canvas.Highlight.NEON_LEGEND);
        c.icon(10, y + 10, KitData.Icon.ANGEL_GOLD, true);
        int tw = c.text(50, y + 6, "Goldene Autoangel", GOLD_T, true);
        if (feat) c.text(50 + tw + 6, y + 6, v.feat.tag(false), TAG, false);
        c.text(50, y + 17, Canvas.fit("Holt beim Biss selbst ein und wirft neu aus · bleib in der Nähe stehen", false, W - 62), LIGHT, false);
        if (v.autoAngel) {
            c.text(50, y + 34, "Freigeschaltet ✓", GREEN, true);
            textButtonRight(c, 380, y + 27, v.autoAngelOn ? KitData.Button.GOLD : KitData.Button.GOLD_LINE, v.autoAngelOn ? "An ✓" : "Aus",
                    v.autoAngelOn ? ON_GOLD : GOLD_T, true, nav.toggleAutoAngel(), "Klick: an- oder ausschalten");
            return;
        }
        long jw = v.feat.price(key, v.autoAngelJewels), co = v.feat.price(key, cost(v.autoAngelCoins, v.half));
        boolean aj = "autoangel:j".equals(v.armed), ac = "autoangel:c".equals(v.armed);
        int bw = textButtonRight(c, 380, y + 27, KitData.Button.GOLD, aj ? "Nochmal!" : AngelText.num(jw) + " Juwelen", ON_GOLD, true,
                nav.buyAutoAngel(true), "Zweimal klicken zum Kaufen · Du hast " + AngelText.num(v.jewels) + " Juwelen");
        int cw = textButtonRight(c, 380 - bw - 4, y + 27, KitData.Button.GOLD, ac ? "Nochmal!" : shortMoney(co) + " Coins", ON_GOLD, true,
                nav.buyAutoAngel(false), "Zweimal klicken zum Kaufen (" + AngelText.money(co) + ") · Du hast " + AngelText.money(v.coins));
        c.textRight(380 - bw - cw - 12, y + 34, "Kaufen:", GRAY, false);
    }

    /** Karte 192 x 52 für Rute & Upgrades: Icon, Titel, rechts oben die Stufe, darunter eine Zeile (null: keine). */
    private static void card(Canvas c, int x, int y, KitData.Icon icon, String title, TextColor color, String level, String line) {
        c.box(x, y, 192, 52, KitData.Box.NAVY);
        c.icon(x + 8, y + 5, icon, false);
        c.text(x + 28, y + 6, Canvas.fit(title, true, level == null ? 156 : 126), color, true);
        if (level != null) c.textRight(x + 184, y + 6, level, GRAY, false);
        if (line != null) c.text(x + 28, y + 17, Canvas.fit(line, false, 156), LIGHT, false);
    }

    // =================================================================================================================
    // Angel-Shop
    // =================================================================================================================

    /**
     * @param owned   gekauft (je Rod.ordinal)
     * @param carried im Inventar (je Rod.ordinal)
     * @param inHand  Shop-Angel in der Hand oder null
     */
    public record ShopView(int tab, boolean[] owned, boolean[] carried, Rod inHand, long coins, long jewels, String armed, boolean half,
                           int page, Featured feat) {
        public ShopView(int tab, boolean[] owned, boolean[] carried, Rod inHand, long coins, long jewels, String armed, boolean half,
                        int page) {
            this(tab, owned, carried, inHand, coins, jewels, armed, half, page, Featured.NONE);
        }

        public ShopView(int tab, boolean[] owned, boolean[] carried, Rod inHand, long coins, long jewels, String armed, boolean half) {
            this(tab, owned, carried, inHand, coins, jewels, armed, half, 0);
        }

        public ShopView(int tab, boolean[] owned, boolean[] carried, Rod inHand, long coins, long jewels, String armed) {
            this(tab, owned, carried, inHand, coins, jewels, armed, false, 0);
        }
    }

    /** Ruten je Shop-Seite: Coins-Reiter drei Reihen zu zwei, Juwelen-Reiter zwei große Karten (kein Scrollen). */
    static final int RODS_PER = 6, PREMIUM_PER = 2;

    public static Canvas shop(ShopView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        boolean jew = v.tab == 1;
        head(c, jew ? Theme.PURPLE : Theme.TEAL, nav.main(), KitData.Icon.ROD, "Angel-Shop",
                "Jede Angel hat eigene Vorteile, zusätzlich zu den Upgrades",
                jew ? List.of(Span.of("Juwelen ", GRAY), Span.bold(AngelText.num(v.jewels), TextColor.color(0x5FE3A0)))
                        : List.of(Span.of("Coins ", GRAY), Span.bold(AngelText.money(v.coins), GOLD_T)));
        int y = tabs(c, 56, List.of("Angeln für Coins", "Juwelen-Angeln"), v.tab, List.of(nav.shop(0), nav.shop(1))) + 6;
        List<Rod> list = new ArrayList<>();
        for (Rod r : Rod.values()) if (r.jewels == jew && !r.pass()) list.add(r);
        int per = jew ? PREMIUM_PER : RODS_PER;
        int page = Canvas.clampPage(v.page, list.size(), per), pages = Canvas.pages(list.size(), per);
        List<Rod> shown = Canvas.slice(list, page, per);
        java.util.function.IntFunction<Consumer<Player>> go = pg -> nav.shop(v.tab, pg);
        // Blätter-Knöpfe rechts neben den Reitern: kostet keine eigene Zeile
        c.pagerCompact(W, 59, page, pages, go, LIGHT);
        if (!jew) {
            int i = 0;
            for (Rod r : shown) {
                int x = (i % 2) * 198, cy = y + (i / 2) * 52;
                rodCard(c, x, cy, r, v, nav);
                i++;
            }
            int by = y + ((shown.size() + 1) / 2) * 52 + 2;
            c.text(4, by, v.inHand == null ? "Nimm eine Shop-Angel in die Hand, dann gelten ihre Vorteile."
                    : "In der Hand: " + v.inHand.label + " · " + v.inHand.stats(), v.inHand == null ? GRAY : LCYAN, false);
        } else {
            int cy = y;
            for (Rod r : shown) {
                premiumCard(c, cy, r, v, nav);
                cy += 110;
            }
        }
        return c;
    }

    private static void rodCard(Canvas c, int x, int y, Rod r, ShopView v, Nav nav) {
        boolean owned = v.owned[r.ordinal()], carried = v.carried[r.ordinal()];
        boolean hand = r == v.inHand;
        KitData.Box box = hand ? KitData.Box.GREEN : owned ? KitData.Box.TEAL : KitData.Box.NAVY;
        c.box(x, y, 192, 50, box);
        c.icon(x + 8, y + 17, r.icon(), false);
        String key = "rod:" + r.id;
        boolean armed = key.equals(v.armed);
        boolean feat = v.feat.is(key) && !owned;
        long price = v.feat.price(key, cost(r.price, v.half));
        if (feat) c.highlight(x, y, 192, 50, Canvas.Highlight.NEON_LEGEND);
        String status = armed ? "Nochmal!" : hand ? "in der Hand" : carried ? "dabei ✓" : owned ? "Holen ›" : AngelText.money(price);
        TextColor sc = armed ? GOLD_T : hand || carried ? GREEN : owned ? AQUA : GOLD_T;
        int sw = Canvas.width(status, true);
        c.text(x + 30, y + 7, Canvas.fit(r.label, true, 150 - sw), r.textColor(), true);
        c.textRight(x + 184, y + 7, status, sc, true);
        c.text(x + 30, y + 19, Canvas.fit(r.stats(), false, 154), GRAY, false);
        int tw = feat ? tagRight(c, x + 184, y + 31, v.feat.tag(true)) : 0;
        c.text(x + 30, y + 31, Canvas.fit(r.shortPerk(), false, 154 - tw), LIGHT, false);
        String hover = r.label + ": " + r.stats() + ". " + r.perk + (owned ? (carried ? "" : " Klick: wieder ins Inventar.")
                : " Zweimal klicken zum Kaufen (" + AngelText.money(price) + ").");
        if (!carried || !owned) c.action(x, y, 192, 50, nav.rodAction(r, owned ? "take" : "buy"), hover);
        else c.action(x, y, 192, 50, null, hover);
    }

    private static void premiumCard(Canvas c, int y, Rod r, ShopView v, Nav nav) {
        boolean owned = v.owned[r.ordinal()], carried = v.carried[r.ordinal()];
        KitData.Box box = r == Rod.GOETTLICH ? KitData.Box.GOLD : KitData.Box.PURPLE;
        c.box(0, y, W, 106, box);
        String key = "rod:" + r.id;
        boolean feat = v.feat.is(key) && !owned;
        long price = v.feat.price(key, r.price);
        if (feat) c.highlight(0, y, W, 106, box == KitData.Box.GOLD ? Canvas.Highlight.NEON_LEGEND : Canvas.Highlight.NEON_VIOLET);
        c.icon(12, y + 14, r.icon(), true);
        int lw = c.text(54, y + 10, r.label, r.textColor(), true);
        if (feat) c.text(54 + lw + 6, y + 10, v.feat.tag(false), TAG, false);
        List<String> lines = new ArrayList<>(Canvas.wrap("Glück +" + AngelText.dec(r.luck) + " % · Wartezeit -" + AngelText.dec(r.faster) + " %"
                + (r.treasure > 0 ? " · Schatz +" + AngelText.dec(r.treasure) + " %" : ""), W - 66));
        List<String> extra = new ArrayList<>();
        if (r.weight > 0) extra.add("+" + r.weight + " Gewichtswürfe");
        if (r.doubleCatch > 0) extra.add(r.doubleCatch + " % Doppelfang");
        if (r.points > 0) extra.add("+" + r.points + " % Punkte");
        if (r.coins > 0) extra.add("+" + r.coins + " % Coins je Fang");
        if (!extra.isEmpty()) lines.addAll(Canvas.wrap(String.join(" · ", extra), W - 66));
        lines.addAll(Canvas.wrap(r.perk + " Unzerstörbar.", W - 66));
        for (int i = 0; i < lines.size() && i < 5; i++) c.text(54, y + 24 + 11 * i, lines.get(i), i == 0 ? WHITE : LIGHT, false);
        int by = y + 80;
        if (!owned) {
            boolean armed = key.equals(v.armed);
            textButtonRight(c, 380, by, KitData.Button.PURPLE, armed ? "Nochmal klicken zum Kaufen!" : "Kaufen · " + AngelText.num(price) + " Juwelen",
                    ON_PURPLE, true, nav.rodAction(r, "buy"), "Zweimal klicken zum Kaufen · Du hast " + AngelText.num(v.jewels) + " Juwelen");
        } else if (!carried) {
            textButtonRight(c, 380, by, KitData.Button.TEAL, "Holen", ON_TEAL, true, nav.rodAction(r, "take"), "Wieder ins Inventar");
        } else {
            c.textRight(380, by + 7, r == v.inHand ? "In der Hand ✓" : "Dabei ✓", GREEN, true);
        }
    }

    // =================================================================================================================
    // Köder
    // =================================================================================================================

    public record BaitView(int[] counts, Bait active, boolean[] canCraft, String[] missing, String armed, boolean half, Featured feat) {
        public BaitView(int[] counts, Bait active, boolean[] canCraft, String[] missing, String armed, boolean half) {
            this(counts, active, canCraft, missing, armed, half, Featured.NONE);
        }

        public BaitView(int[] counts, Bait active, boolean[] canCraft, String[] missing, String armed) {
            this(counts, active, canCraft, missing, armed, false);
        }
    }

    public static Canvas baits(BaitView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        head(c, Theme.NAVY, nav.main(), KitData.Icon.BUNDLE, "Köder", "Ein aktiver Köder wird bei jedem Fang verbraucht", null);
        int y = 54;
        for (Bait b : Bait.values()) {
            boolean on = v.active == b;
            int n = v.counts[b.ordinal()];
            c.box(0, y, W, 61, on ? KitData.Box.TEAL : KitData.Box.NAVY);
            String key = "bait:" + b.name();
            boolean feat = v.feat.is(key);
            if (feat) c.highlight(0, y, W, 61, Canvas.Highlight.NEON_LEGEND);
            c.icon(11, y + 10, b.icon, false);
            int tw = c.text(34, y + 8, b.label, CYAN, true);
            if (on) tw += 4 + c.text(34 + tw + 4, y + 8, "aktiv", AQUA, false);
            if (feat) c.text(34 + tw + 6, y + 8, v.feat.tag(false), TAG, false);
            c.text(34, y + 19, effect(b.effect));
            c.textRight(380, y + 8, "Im Beutel: " + n, GRAY, false);
            int bx = 35;
            if (on) {
                bx += textButton(c, bx, y + 33, KitData.Button.TEAL_LINE, "Abnehmen", TextColor.color(0x7FE6DA), false,
                        nav.bait(b, "use"), "Köder abnehmen") + 4;
            } else if (n > 0) {
                bx += textButton(c, bx, y + 33, KitData.Button.TEAL, "Benutzen", ON_TEAL, true, nav.bait(b, "use"),
                        "Diesen Köder an die Angel") + 4;
            }
            boolean armed = ("buy:" + b.name()).equals(v.armed);
            bx += textButton(c, bx, y + 33, KitData.Button.GOLD_LINE, armed ? "Nochmal klicken!" : v.feat.amount(key, 10) + "x kaufen · "
                            + AngelText.money(v.feat.price(key, cost(b.price10, v.half))),
                    TextColor.color(0xF6CB4C), false, nav.bait(b, "buy"), "Zweimal klicken zum Kaufen") + 4;
            String craftHover = v.missing[b.ordinal()] == null ? "Basteln aus: " + recipe(b) : "Dir fehlt: " + v.missing[b.ordinal()];
            textButton(c, bx, y + 33, KitData.Button.BROWN_LINE, b.craftAmount + "x basteln", TextColor.color(0xE8A060),
                    false, nav.bait(b, "craft"), craftHover);
            y += 66;      // 4 Reihen passen ohne Scrollen (vorher 72: 324 von 318 px)
        }
        return c;
    }

    static String recipe(Bait b) {
        List<String> parts = new ArrayList<>();
        b.recipe.forEach((m, n) -> parts.add(n + "x " + AngelService.materialName(m)));
        return String.join(", ", parts);
    }

    /** Effekt-Text: Zahlen mit Vorzeichen grün, Rest grau. */
    static List<Span> effect(String text) {
        List<Span> out = new ArrayList<>();
        for (String part : text.split("(?<=, )")) {
            int sp = part.indexOf(" % ");
            if ((part.startsWith("+") || part.startsWith("-")) && sp > 0) {
                out.add(Span.of(part.substring(0, sp + 2), GREEN));
                out.add(Span.of(part.substring(sp + 2), GRAY));
            } else {
                out.add(Span.of(part, GRAY));
            }
        }
        return out;
    }

    // =================================================================================================================
    // Fischhändler
    // =================================================================================================================

    public record DealerView(long value, long budgetLeft, long valueSmall, long valueRare, long valueDay,
                             List<FishSpecies> fishOfDay, int jobBonus, boolean golden, String lastSale) {}

    public static Canvas dealer(DealerView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        head(c, Theme.GREEN, nav.main(), KitData.Icon.EMERALD, "Fischhändler",
                v.budgetLeft > 0 ? "Diese Stunde noch " + AngelText.money(v.budgetLeft) + " zum vollen Preis"
                        : "Stundenbudget voll: Fische bringen gerade weniger",
                List.of(Span.bold(AngelText.money(v.value), TextColor.color(0x6CE086))));
        tile(c, 0, 54, Theme.GREEN, KitData.Icon.EMERALD, "Alles verkaufen", null, spans("Alle Fische im Inventar", GRAY),
                true, nav.sell(AngelService.SellMode.ALLES), "Verkauft alle Fische · " + AngelText.money(v.value));
        tile(c, 198, 54, Theme.NAVY, fishIcon(FishSpecies.byId("hering"), true), "Nur die kleinen", null, null,
                true, nav.sell(AngelService.SellMode.KLEINE), "Die Seltenen behältst du · " + AngelText.money(v.valueSmall));
        tile(c, 0, 90, Theme.PURPLE, fishIcon(FishSpecies.byId("hecht"), true), "Nur die seltenen", null, spans("Ab Selten aufwärts", GRAY),
                true, nav.sell(AngelService.SellMode.SELTENE), "Verkauft nur die wertvollen Fische · " + AngelText.money(v.valueRare));
        List<Span> day = new ArrayList<>();
        for (int i = 0; i < v.fishOfDay.size(); i++) {
            if (i > 0) day.add(Span.of(", ", GRAY));
            day.add(Span.of(v.fishOfDay.get(i).name(), v.fishOfDay.get(i).rarity().color()));
        }
        tile(c, 198, 90, Theme.GOLD, null, "Fische des Tages +50 %", null, day, false,
                nav.sell(AngelService.SellMode.TAGESFISCHE), "Verkauft nur die Fische des Tages · " + AngelText.money(v.valueDay));

        c.box(0, 135, W, 141, KitData.Box.NAVY);
        c.text(10, 145, v.golden ? "Preise heute · Goldene Stunde +50 %" : "Preise heute", CYAN, true);
        c.textRight(380, 145, "Angler-Job: +" + Math.max(0, v.jobBonus) + " %", GRAY, false);
        int y = 154;
        for (Rarity r : Rarity.values()) {
            FishSpecies sample = null;
            for (FishSpecies s : FishSpecies.ALL) {
                if (s.rarity() == r) {
                    sample = s;
                    break;
                }
            }
            if (sample != null) c.icon(12, y, fishIcon(sample, true), false);
            c.text(34, y + 4, r.label, r.color(), true);
            long f = 100 + Math.max(0, v.jobBonus) + (v.golden ? 50 : 0);
            c.textRight(380, y + 4, AngelText.money(Math.round(r.minPrice * f / 100.0)) + " bis "
                    + AngelText.money(Math.round(r.maxPrice * f / 100.0)), LIGHT, false);
            y += 18;
        }
        if (v.lastSale != null) c.textCenter(W / 2, 284, v.lastSale, GREEN, false);
        else c.textCenter(W / 2, 284, Canvas.fit("Sterne und Gewicht zählen · Silber x3 · Gold x8 · Diamant x25", false, W - 20), GRAY, false);
        return c;
    }

    // =================================================================================================================
    // Tagesaufträge
    // =================================================================================================================

    public record OrderView(List<AngelProfile.Order> orders, boolean bonusDone, long secondsLeft) {}

    public static Canvas orders(OrderView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        head(c, Theme.GOLD, nav.main(), KitData.Icon.BOOK_PLAIN, "Tagesaufträge",
                "Neue Aufträge in " + AngelText.duration(v.secondsLeft), null);
        int y = 54;
        int done = 0;
        for (AngelProfile.Order o : v.orders) {
            if (o.finished) done++;
            c.box(0, y, W, 43, KitData.Box.NAVY);
            c.text(12, y + 8, Canvas.fit(AngelService.orderTitle(o), true, 330), CYAN, true);
            c.textRight(380, y + 8, o.finished ? "Erledigt ✓" : "Läuft", o.finished ? GREEN : GRAY, false);
            c.bar(12, y + 20, 40, o.goal == 0 ? 0 : Math.min(1.0, (double) o.done / o.goal),
                    o.finished ? KitData.Fill.GREEN : KitData.Fill.GOLD);
            c.text(58, y + 20, o.type.equals("sell") ? AngelText.money(o.done) + "/" + AngelText.money(o.goal)
                    : o.done + "/" + o.goal, LCYAN, false);
            c.textRight(380, y + 20, AngelText.money(o.money) + " · " + o.points + " Punkte", LIGHT, false);
            y += 54;
        }
        c.box(0, y, W, 43, KitData.Box.PURPLE);
        c.icon(11, y + 13, KitData.Icon.CHEST, false);
        c.text(34, y + 8, "Bonus für alle drei", TextColor.color(0xCA8AFA), true);
        c.text(34, y + 20, "1 Token und 3 Köder", GRAY, false);
        c.textRight(380, y + 8, v.bonusDone ? "Erhalten ✓" : done + "/3", v.bonusDone ? GREEN : GRAY, false);
        return c;
    }

    // =================================================================================================================
    // Bestenliste
    // =================================================================================================================

    public static final List<String> TOP_TABS = List.of("woche", "raenge", "faenge", "rekorde");

    public record TopView(String tab, List<AngelService.TopEntry> entries, int ownPlace, String ownValue) {}

    public static Canvas top(TopView v, Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        head(c, Theme.GOLD, nav.main(), KitData.Icon.GOLD_HELMET, "Bestenliste", "Aktualisiert alle zwei Minuten", null);
        List<Consumer<Player>> clicks = new ArrayList<>();
        for (String t : TOP_TABS) clicks.add(nav.top(t));
        int active = Math.max(0, TOP_TABS.indexOf(v.tab));
        tabs(c, 54, List.of("Woche", "Ränge", "Fänge", "Rekorde"), active, clicks);
        String title = switch (v.tab) {
            case "raenge" -> "Die höchsten Angel-Level";
            case "faenge" -> "Die meisten Fänge insgesamt";
            case "rekorde" -> "Die schwersten Fänge (seltene zuerst)";
            default -> "Die meisten Fänge diese Woche";
        };
        c.box(0, 90, W, 140, KitData.Box.GOLD);
        c.text(10, 100, title, GOLD_T, true);
        int y = 114;
        if (v.entries.isEmpty()) c.text(12, y, "Noch keine Einträge.", GRAY, false);
        for (int i = 0; i < v.entries.size() && i < 10; i++) {
            AngelService.TopEntry e = v.entries.get(i);
            TextColor rc = i == 0 ? TextColor.color(0xF8D35A) : i == 1 ? TextColor.color(0xF0F0F0)
                    : i == 2 ? TextColor.color(0xF0B080) : GRAY;
            c.text(12, y, (i + 1) + ".", rc, i < 3);
            c.text(34, y, e.name(), WHITE, false);
            c.textRight(380, y, Canvas.fit(e.value(), false, 220), LCYAN, false);
            y += 11;
        }
        if (v.ownPlace > 10) {
            c.text(10, 236, "Du: Platz " + v.ownPlace, GRAY, false);
            c.textRight(380, 236, v.ownValue, LCYAN, false);
        }
        return c;
    }

    // =================================================================================================================
    // Hilfe
    // =================================================================================================================

    public static Canvas help(Nav nav) {
        Canvas c = new Canvas(W).heading("Angeln", net.kyori.adventure.text.format.TextColor.color(0x55FCFC));
        head(c, Theme.NAVY, nav.main(), KitData.Icon.BOOK, "So funktioniert's", "Angeln in Survival kurz erklärt", null);
        String[][] parts = {
                {"Angeln", "Wirf die Angel ins Wasser. Wenn es zieht, holst du ein."},
                {"", "Jeder Fang bringt Angel-Punkte für dein Level."},
                {"Gewässer", "Fluss, Ozean, warm, kalt, Sumpf: je Biom andere Fische."},
                {"", "Mythen-Fische und Schätze in der Angel-Zone und Angelwelt."},
                {"Sterne", "Schwerere Fische haben mehr Sterne und bringen mehr Geld."},
                {"Glück", "Glück macht seltene Fische häufiger: Level, Glückshaken,"},
                {"", "Köder, Angel-Zone und der Angler-Job erhöhen es."},
                {"Händler", "Verkaufe beim Fischhändler. Pro Stunde gibt es ein Budget"},
                {"", "zum vollen Preis, danach weniger. Fische des Tages +50 %."},
                {"Goldene", "Jeden Tag eine Stunde mit +50 % auf alle Fische."},
                {"Aufträge", "Drei Tagesaufträge, für alle drei gibt es einen Bonus."},
                {"Fischbuch", "Fang alle 12 Arten einer Seite für eine Belohnung."},
                {"Angel-Shop", "14 Angeln mit eigenen Vorteilen (Holz bis Netherite für"},
                {"", "Coins, Rainbow, Void und Göttlich für Juwelen). Sie gelten,"},
                {"", "solange du mit der Angel fischst, zusätzlich zu Upgrades."},
                {"Angelwelt", "Eigene Welt mit 8 Gewässern, jedes anders gut. Die besten"},
                {"", "verlangen eine Angel, einen aktiven Köder und ein Level."},
        };
        c.box(0, 54, W, 12 + parts.length * 11 + 10, KitData.Box.NAVY);
        int y = 64;
        for (String[] p : parts) {
            if (!p[0].isEmpty()) c.text(12, y, p[0], CYAN, true);
            c.text(80, y, p[1], LIGHT, false);
            y += 11;
        }
        return c;
    }

    /** Für Tooltips: Komponente aus Zeilen. */
    static Component lines(String... lines) {
        Component out = Component.empty();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out = out.append(Component.newline());
            out = out.append(Component.text(lines[i], i == 0 ? NamedTextColor.WHITE : NamedTextColor.GRAY));
        }
        return out;
    }
}
