package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.service.ShopService;
import de.kuby.kubyplugins.ui.Aurora.Face;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.ItemShopUi;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.JewelUi.*;

/**
 * Zeichnet den Itemshop nach dem Archiv „Kuby-Itemshop“ (ChatGPT Astra, 24.12.2026): Übersicht, vier Bereiche, Daily Shop,
 * Wochenende, Suche und Rückfrage. Maße wie in shop.js des Archivs. Nur Zeichnen, der Ablauf steht in {@link ShopItemScreen}.
 */
public final class ItemShopPages {

    private ItemShopPages() {
    }

    public static final String HOME = "home", SEARCH = "search";
    /** Reihenfolge und Breite der Reiter. */
    private static final List<String> TABS = List.of("blocks", "food", "redstone", "deco", ShopService.DAILY, ShopService.WEEKEND);
    private static final int[] TAB_W = {50, 45, 56, 48, 47, 74};

    public enum State { BUY, MISSING, BOUGHT, OFF }

    /** art: Material oder Kuby-Werkzeug; trend: Prozent in 24 h (NaN = keiner); missing: was zum Preis fehlt; tip: erste Zeile. */
    public record Card(String art, Material material, String name, int amount, double trend, long price, long missing, State state,
                       String tip, Consumer<Player> click) {}

    /** Rückfrage vor einer Zahlung. card null: Neuwurf am Wochenende. */
    public record Ask(Card card, String title, String sub, String yes, Consumer<Player> confirm) {}

    /** Meldung im Kopf; brief: kürzer, falls text nicht hineinpasst; scene: Bewegung dazu oder null. */
    public record Note(String text, String brief, int rgb, String scene) {}

    public static final class View {
        public String page = HOME, query = "";
        public long coins, jewels, rerollCost;
        public int box, pageNo, pages = 1, total, rerolls, offers = 4;
        /** Artikel je Bereich (Übersicht). */
        public int[] counts = {0, 0, 0, 0};
        public List<Card> cards = List.of();
        public Note note;
        public Ask ask;
        public boolean motions = true, admin;
    }

    public interface Actions {
        Consumer<Player> open(String page);

        Consumer<Player> turn(int page);

        Consumer<Player> back();

        Consumer<Player> close();

        Consumer<Player> search();

        Consumer<Player> box();

        Consumer<Player> sell();

        Consumer<Player> market();

        Consumer<Player> reroll();

        Consumer<Player> edit();
    }

    static int color(String page) {
        return switch (page) {
            case "blocks" -> 0xffbb73;
            case "food" -> 0xaff071;
            case "redstone" -> 0xff7774;
            case "deco" -> 0xf8a5da;
            case ShopService.DAILY -> 0x72ffcb;
            case ShopService.WEEKEND -> 0xedabff;
            default -> AQUA;
        };
    }

    private static String title(String page) {
        return page.equals(HOME) ? "Itemshop" : page.equals(SEARCH) ? "Suche" : ShopService.TITLES.getOrDefault(page, page);
    }

    public static int perPage(String page) {
        return page.equals(ShopService.WEEKEND) ? 4 : page.equals(ShopService.DAILY) ? 6 : 8;
    }

    public static Canvas canvas(View v, Actions a) {
        ItemShopUi u = new ItemShopUi("Shop");
        if (v.ask != null) {
            ask(u, v, a);
            return u.canvas();
        }
        u.plate(v.page, false);
        head(u, v, a);
        if (v.page.equals(HOME)) home(u, v, a);
        else {
            list(u, v, a);
            u.canvas().markBack(a.back());
        }
        return u.canvas();
    }

    // =================================================================================================================
    // Kopf und Leisten
    // =================================================================================================================

    private static String upper(String s) {
        return Canvas.lit(I18n.ctx(s).toUpperCase(Locale.GERMAN));
    }

    private static String sub(View v) {
        String more = v.pages > 1 ? " · Seite " + (v.pageNo + 1) + " / " + v.pages : "";
        return switch (v.page) {
            case HOME -> "SMP · Marktplatz";
            case SEARCH -> v.total + " Treffer";
            case ShopService.WEEKEND -> "Deine persönliche Auswahl" + more;
            case ShopService.DAILY -> v.total + " Angebote für Juwelen" + more;
            default -> v.total + " Artikel · 24-h-Trend";
        };
    }

    private static void head(ItemShopUi u, View v, Actions a) {
        u.left(upper(title(v.page)), 61, 20, 170, TITLE, TITLE_INK);
        if (v.note != null) u.left(SMALL.width(I18n.ctx(v.note.text())) > 166 ? v.note.brief() : v.note.text(), 61, 38, 166, COMPACT, v.note.rgb());
        else u.left(sub(v), 61, 38, 166, REGULAR, SOFT);
        u.right(Msg.coins(v.coins) + " $", 313, 18, 67, FIGURE, GOLD);
        u.right(Msg.coins(v.jewels), 313, 34, 67, FIGURE, GREEN);
        u.hit(324, 14, 24, 24, "Schließen", a.close());
        if (v.page.equals(HOME) && v.admin) u.hit(13, 9, 38, 36, "Shop bearbeiten (nur Admins)", a.edit());
        if (v.page.equals(ShopService.DAILY)) {
            if (v.motions) u.fx("uhr", 0, 0);
            else u.art("zeiger", 19, 16, Canvas.Z_BUTTON);
        }
        if (v.note != null && v.note.scene() != null && !v.page.equals(HOME)) u.fx(v.note.scene(), 0, 0);
        // Daily und Wochenende haben im Entwurf genau eine Seite. Stehen in der config.yml mehr Angebote, blättert der Untertitel.
        if (v.pages > 1 && (v.page.equals(ShopService.DAILY) || v.page.equals(ShopService.WEEKEND)))
            u.hit(61, 32, 166, 12, "Nächste Seite", a.turn((v.pageNo + 1) % v.pages));
    }

    private static void home(ItemShopUi u, View v, Actions a) {
        boolean[] daily = {true, false};
        for (boolean d : daily) {
            int x = d ? 84 : 276;
            String page = d ? ShopService.DAILY : ShopService.WEEKEND;
            u.text(title(page), x, 137.6, 98, FEATURE, d ? 0x83ffcf : 0xf3c1ff);
            u.text(d ? "Täglich um 0 Uhr" : v.offers + " Angebote für dich", x, 149, 98, COMPACT, CREAM);
            u.hit(d ? 10 : 180, 55, 170, 104, title(page), a.open(page));
        }
        if (v.motions) u.fx("start", 0, 0);
        else u.art("zeiger", 72, 101, Canvas.Z_BUTTON);
        for (int i = 0; i < 4; i++) {
            int x = 10 + i * 86;
            String page = TABS.get(i);
            u.text(title(page), x + 41, 218, 76, FEATURE, color(page));
            u.text(v.counts[i] + " Artikel", x + 41, 230, 74, COMPACT, SOFT);
            u.hit(x, 164, 82, 75, title(page), a.open(page));
        }
        String[] names = {"Suche", "Abholbox", "Verkaufen", "Börse"};
        List<Consumer<Player>> acts = List.of(a.search(), a.box(), a.sell(), a.market());
        for (int i = 0; i < 4; i++) {
            int x = 10 + i * 86;
            boolean full = i == 1 && v.box > 0;
            if (full) u.art("box_voll_home", x - 3, 238, Canvas.Z_BUTTON);
            u.text(names[i], x + 50.8, 260.5, 54, STRONG, full ? CREAM : WHITE);
            u.press(x, 246, 82, 29, names[i], acts.get(i));
        }
        if (v.box > 0) u.text(v.box > 999 ? "999" : String.valueOf(v.box), 170, 246, 15, SMALL, GOLD);
    }

    private static void bar(ItemShopUi u, View v, Actions a) {
        String[] names = {"Zurück", "Suche", v.box > 0 ? "Abholbox (" + v.box + ")" : "Abholbox", "Verkaufen"};
        List<Consumer<Player>> acts = List.of(a.back(), a.search(), a.box(), a.sell());
        for (int i = 0; i < 4; i++) {
            int x = 10 + i * 86;
            boolean full = i == 2 && v.box > 0;
            if (full) u.art("box_voll", x - 3, 252, Canvas.Z_BUTTON);
            u.text(names[i], x + 50.5, 263.5, 54, STRONG, full ? CREAM : i == 1 && v.page.equals(SEARCH) ? SOFT : WHITE);
            u.press(x, 252, 82, 23, names[i], acts.get(i));
        }
    }

    // =================================================================================================================
    // Listen
    // =================================================================================================================

    private static void list(ItemShopUi u, View v, Actions a) {
        if (v.page.equals(SEARCH)) {
            u.left(v.query.isBlank() ? "Name, Material oder Nummer" : Canvas.lit(v.query), 17, 64, 246, STRONG, v.query.isBlank() ? SOFT : WHITE);
            u.text("Suchen", 321.5, 64, 50, STRONG, CREAM);
            u.hit(10, 54, 340, 18, "Neue Suche", a.search());
        } else {
            for (int i = 0, x = 10; i < TABS.size(); x += TAB_W[i++] + 4) {
                String page = TABS.get(i);
                boolean on = page.equals(v.page);
                String name = page.equals("deco") ? "Deko" : page.equals(ShopService.DAILY) ? "Daily" : title(page);
                u.text(name, x + TAB_W[i] / 2.0, 64, TAB_W[i] - 6, STRONG, on ? color(page) : WHITE);
                u.hit(x, 54, TAB_W[i], 18, title(page), on ? null : a.open(page));
            }
        }
        boolean wk = v.page.equals(ShopService.WEEKEND), dl = v.page.equals(ShopService.DAILY);
        int cols = dl ? 3 : 4;
        for (int i = 0; i < Math.min(v.cards.size(), perPage(v.page)); i++) {
            int x = 10 + i % cols * (dl ? 115 : 86), y = wk ? 97 : 78 + i / cols * (dl ? 86 : 75);
            card(u, v.cards.get(i), v.page, x, y);
        }
        if (v.cards.isEmpty()) {
            u.art("leer", 152, 105, Canvas.Z_ICON);
            u.text(v.page.equals(SEARCH) ? "Keine Treffer" : "Gerade keine Angebote", 180, 168, 250, FEATURE, CREAM);
            if (v.page.equals(SEARCH)) u.text("Versuche einen anderen Namen oder eine Nummer.", 180, 189, 315, COMPACT, SOFT);
        }
        if (wk) {
            u.text("Einmal pro Angebot", 180, 86, 298, STRONG, VIOLET);
            boolean can = v.rerolls > 0 && v.jewels >= v.rerollCost;
            u.left(v.rerolls == 1 ? "1 Neuwurf übrig" : v.rerolls + " Neuwürfe übrig", 12, 237, 137, STRONG, CREAM);
            u.art(can ? "wuerfeln" : "wuerfeln_aus", 160, 227, Canvas.Z_BUTTON);
            u.text("Neu würfeln · " + Msg.coins(v.rerollCost) + " Juwelen", 264.5, 237, 160, STRONG, can ? WHITE : SOFT);
            u.press(163, 227, 187, 20, can ? "Neu würfeln" : v.rerolls > 0 ? "Dafür fehlen dir Juwelen" : "Keine Neuwürfe mehr bis zum nächsten Wochenende",
                    can ? a.reroll() : null);
        } else if (!dl) {
            if (v.pages > 1) {
                boolean prev = v.pageNo > 0, next = v.pageNo < v.pages - 1;
                u.art("blatt_l_" + (prev ? "dark" : "off"), 115, 231, Canvas.Z_BUTTON);
                u.art("blatt_r_" + (next ? "dark" : "off"), 216, 231, Canvas.Z_BUTTON);
                u.text("Seite " + (v.pageNo + 1) + " / " + v.pages, 180, 238, 73, COMPACT, CREAM);
                if (prev) u.press(118, 231, 23, 14, "Vorige Seite", a.turn(v.pageNo - 1));
                if (next) u.press(219, 231, 23, 14, "Nächste Seite", a.turn(v.pageNo + 1));
            } else u.art("strich", 51, 238, Canvas.Z_BUTTON);
        }
        bar(u, v, a);
    }

    private static void card(ItemShopUi u, Card k, String page, int x, int y) {
        boolean wk = page.equals(ShopService.WEEKEND), dl = page.equals(ShopService.DAILY), big = wk || dl;
        int w = dl ? 110 : 82, h = wk ? 125 : dl ? 82 : 72, d = y + h, size = wk ? 48 : dl ? 29 : 25;
        double mid = x + w / 2.0;
        boolean bought = k.state() == State.BOUGHT, off = k.state() == State.OFF, can = k.state() == State.BUY || off;
        u.art("karte_" + (wk ? "weekend" : dl ? "daily" : "regal"), x - 3, y - 3, Canvas.Z_BOX);
        u.item((int) mid, y + (wk ? 7 : 3), k.art(), k.material(), size, bought || off);
        if (wk && k.art().equals("ENCHANTED_GOLDEN_APPLE") && !bought) u.fx("glanz", x + 17, y + 7);
        if (big) u.left(k.amount() + "×", x + 5, y + 8, 22, COMPACT, CREAM);
        else {
            u.left(k.amount() + "×", x + 4, y + 7, 22, SMALL, CREAM);
            trend(u, k.trend(), x + w - 4, y + 7);
        }
        label(u, k.name(), mid, wk ? y + 71 : dl ? d - 40 : y + 36, w - 6, bought ? SOFT : WHITE);
        int ty = d - (wk ? 40 : dl ? 26 : 23);
        if (dl) {
            u.art("preis", (int) mid - 17, ty - 5, Canvas.Z_TEXT);
            u.left(Msg.coins(k.price()), mid - 4, ty, 48, FIGURE, GREEN);
        } else u.text(Msg.coins(k.price()) + " $", mid, ty, w - 6, wk ? FEATURE : FIGURE, off ? RED : GOLD);
        int bh = wk ? 20 : dl ? 14 : 13, by = d - bh - (wk ? 7 : 3), bw = w - 8;
        Face face = wk ? STRONG : COMPACT;
        String caption = bought ? "Gekauft" : off ? "Aufnehmen" : can ? "Kaufen" : "Fehlen " + Msg.coins(k.missing());
        if (SMALL.width(I18n.ctx(caption)) > bw - 6) caption = "Zu teuer";
        u.button(x + 4, by, bw, bh, !can ? "off" : off ? "red" : dl ? "green" : wk ? "gold" : "blue");
        u.text(caption, mid, by + bh / 2.0, bw - 6, face, can ? CREAM : bought ? GREEN : SOFT);
        u.hit(x, y, w, by - y, k.tip(), null);
        u.press(x + 4, by, bw, bh, k.tip(), can ? k.click() : null);
    }

    /** Trend neben dem Bild; dort sind nur 25 px Platz, darum bei großen Werten ohne Komma. */
    private static void trend(ItemShopUi u, double t, int right, int y) {
        if (Double.isNaN(t)) return;
        double r = Math.round(t * 10) / 10.0;
        String s = r == 0 ? "0 %" : String.format(Locale.GERMANY, Math.abs(r) < 10 ? "%+.1f %%" : "%+.0f %%", r);
        if (SMALL.width(s) > 25) s = s.replace(" ", "");
        u.right(s, right, y, 27, SMALL, r == 0 ? SOFT : r > 0 ? GREEN : RED);
    }

    private static final Pattern GAP = Pattern.compile("[\\s-]");
    private static final Pattern JOINT = Pattern.compile("(bretter|stamm|schiefer|ziegel|fliesen|kapsel|druckplatte|sensor|schiene|sternchen|busch|laub"
            + "|setzling|korallenblock|lagerfeuer|holzzaun|falltür|hängeschild|schild|fläschchen|treppe|stufe|block|keramik)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    /** Name auf der Karte: eine Zeile bis 15 Zeichen, sonst zwei, getrennt an der Lücke nächst der Mitte oder an der Wortfuge. */
    static void label(ItemShopUi u, String name, double x, double y, int max, int rgb) {
        String[] l = lines(I18n.ctx(name), max);
        if (l.length == 1) {
            u.text(Canvas.lit(l[0]), x, y, max, l[0].length() <= 15 ? STRONG : COMPACT, rgb);
            return;
        }
        u.text(Canvas.lit(l[0]), x, y - 4, max, COMPACT, rgb);
        u.text(Canvas.lit(l[1]), x, y + 4, max, COMPACT, rgb);
    }

    static String[] lines(String s, int max) {
        if (s.length() <= 15 && COMPACT.width(s) <= max) return new String[]{s};
        int cut = -1;
        Matcher m = GAP.matcher(s);
        while (m.find()) {
            int at = m.start() + (m.group().equals("-") ? 1 : 0);
            if (at > 1 && at < s.length() - 1 && (cut < 0 || wide(s, at) < wide(s, cut))) cut = at;
        }
        // Wörter ohne Lücke, dazu solche, die auch nach der Lücke nicht passen
        Matcher j = JOINT.matcher(s);
        if ((cut < 0 || wide(s, cut) > max) && j.find() && j.start() >= 3 && (cut < 0 || wide(s, j.start()) < wide(s, cut))) cut = j.start();
        if (cut < 0) return new String[]{s};
        String a = s.substring(0, cut), b = s.substring(cut).strip();
        boolean word = !a.endsWith("-") && !Character.isWhitespace(s.charAt(cut)) && !a.endsWith(" ");
        return new String[]{a.stripTrailing() + (word ? "-" : ""), b};
    }

    private static int wide(String s, int cut) {
        return Math.max(SMALL.width(s.substring(0, cut).strip()) + 3, SMALL.width(s.substring(cut).strip()));
    }

    // =================================================================================================================
    // Rückfrage
    // =================================================================================================================

    private static void ask(ItemShopUi u, View v, Actions a) {
        Ask q = v.ask;
        u.plate("frage_" + v.page, false);
        // die Seite dahinter: dieselben Texte, fast schwarz
        u.left(upper(title(v.page)), 61, 20, 170, TITLE, 0x2a2622);
        u.left(sub(v), 61, 38, 166, REGULAR, 0x1e2235);
        u.right(Msg.coins(v.coins) + " $", 313, 18, 67, FIGURE, 0x2b2722);
        u.right(Msg.coins(v.jewels), 313, 34, 67, FIGURE, 0x142b2a);
        if (q.card() != null) u.item(180, 65, q.card().art(), q.card().material(), 58, false);
        u.text(q.title(), 180, 140, 240, FEATURE, CREAM);
        u.text(q.sub(), 180, 161, 242, REGULAR, WHITE);
        u.text("Abbrechen", 108.5, 200.5, 86, STRONG, WHITE);
        u.text(q.yes(), 229.5, 200.5, 130, STRONG, CREAM);
        u.press(61, 188, 95, 25, "Abbrechen", a.back());
        u.press(160, 188, 139, 25, q.yes(), q.confirm());
        u.canvas().markBack(a.back());
    }
}
