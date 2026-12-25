package de.kuby.kubyplugins.spawner;

import de.kuby.kubyplugins.spawner.SpawnerScreen.FilterItem;
import de.kuby.kubyplugins.spawner.SpawnerScreen.FilterView;
import de.kuby.kubyplugins.spawner.SpawnerScreen.Offer;
import de.kuby.kubyplugins.spawner.SpawnerScreen.OverviewView;
import de.kuby.kubyplugins.spawner.SpawnerScreen.Row;
import de.kuby.kubyplugins.spawner.SpawnerScreen.ShopView;
import de.kuby.kubyplugins.spawner.SpawnerScreen.Stock;
import de.kuby.kubyplugins.spawner.SpawnerScreen.View;
import de.kuby.kubyplugins.spawner.SpawnerService.Quality;
import de.kuby.kubyplugins.ui.Aurora.Face;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.ItemNames;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.Ui2;
import de.kuby.kubyplugins.util.I18n;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.Ui2.*;

/**
 * Zeichnet die vier Spawner-Ansichten in der UI 2.0 (Archive „Kuby-Spawner“ 23.12.2026 und „Kuby-Spawner-Claude“ 25.12.2026, ChatGPT): Übersicht, Shop, Lager und
 * Filter auf 360 × 288. Maße und Texte nach dem Referenzrenderer tools/assets/ui2/spawner/Layout.java, Daten und Klicks kommen
 * aus {@link SpawnerScreen}. Käfige: cage_&lt;Qualität 0..3&gt;_&lt;tier&gt;, Drops: small_ (11 px), item_ (17 px) und loot_ (29 px).
 * Käfige und Mine bewegen sich im Client selbst ({@link Ui2#sprite}).
 */
final class SpawnerPanel {

    private static final int RED = 0xff8588;
    /** Farbe der Unterzeile je Qualität. */
    private static final int[] TINT = {0xfff5dc, 0xdbe7ff, 0xffdb64, 0x77edff};
    static final int FILTER_PER = 10;

    private SpawnerPanel() {
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Namen
    // ---------------------------------------------------------------------------------------------------------------

    private static boolean en() {
        return I18n.context();
    }

    /** „Zombie“, „Diamant-Eisengolem“, englisch „Diamond Iron Golem“. */
    private static String mob(EntityType t, String name, Quality q) {
        if (!en()) return q.label.isEmpty() ? name : q.label + "-" + name;
        String n = SpawnerMobs.english(t, name);
        return q == Quality.NORMAL ? n : quality(q) + " " + n;
    }

    private static String spawner(String mob) {
        return mob + (en() ? " Spawner" : "-Spawner");
    }

    static String quality(Quality q) {
        if (!en()) return q.label;
        return switch (q) {
            case NORMAL -> "";
            case SILBER -> "Silver";
            case GOLD -> "Gold";
            case DIAMANT -> "Diamond";
        };
    }

    private static String item(Material m, String name) {
        if (!en() || m == null || !name.equals(ItemNames.de(m))) return name;
        String raw = switch (m) {
            case CHICKEN, PORKCHOP, MUTTON, BEEF, RABBIT, COD -> "Raw ";
            default -> "";
        };
        StringBuilder b = new StringBuilder(raw);
        for (String w : m.name().toLowerCase(Locale.ROOT).split("_")) {
            if (b.length() > raw.length()) b.append(' ');
            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return b.toString();
    }

    /** Fertiger Text, den das Menü nicht noch einmal übersetzt. */
    private static String lit(String s) {
        return Canvas.lit(s);
    }

    private static String plural(long n) {
        return num(n) + (en() ? n == 1 ? " spawner" : " spawners" : " Spawner");
    }

    /** Mehrzeiliger Hinweis; Zeilen sind schon übersetzt oder werden es hier. */
    private static Component tip(String first, String... more) {
        TextComponent.Builder b = Component.text().append(Component.text(I18n.ctx(first), NamedTextColor.WHITE));
        for (String s : more)
            if (s != null && !s.isEmpty()) b.append(Component.newline()).append(Component.text(I18n.ctx(s), NamedTextColor.GRAY));
        return b.build();
    }

    /** Lagerwert kurz: ab einer Million „2,4 Mio. $“ (abgerundet). */
    static String shortValue(long v) {
        int exp = v >= 1_000_000_000_000L ? 12 : v >= 1_000_000_000L ? 9 : v >= 1_000_000L ? 6 : 0;
        if (exp == 0) return num(v) + " $";
        String n = java.math.BigDecimal.valueOf(v).movePointLeft(exp).setScale(1, java.math.RoundingMode.DOWN).stripTrailingZeros().toPlainString();
        return (en() ? n : n.replace('.', ',')) + (exp == 6 ? en() ? "M $" : " Mio. $" : exp == 9 ? en() ? "B $" : " Mrd. $" : en() ? "T $" : " Bio. $");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bausteine
    // ---------------------------------------------------------------------------------------------------------------

    private static Ui2 ui(String heading) {
        return new Ui2(heading, "spawner/");
    }

    /** Käfig mit der Mitte bei x, y; Tiere ohne eigenes Bild (nur über die config möglich) bekommen das alte Bild. */
    private static void cage(Ui2 u, EntityType t, Quality q, int x, int y) {
        String name = "cage_" + q.ordinal() + "_" + (t == null ? "" : t.name().toLowerCase(Locale.ROOT));
        if (u.has(name)) {
            u.mid(name, x, y);
            return;
        }
        KitData.Sprite s = SpawnerScreen.art(t, q);
        u.canvas().sprite(x - s.width / 2, y - s.height / 2, s);
    }

    private static void material(Ui2 u, String set, Material m, int x, int y) {
        String name = set + m.name().toLowerCase(Locale.ROOT);
        if (u.has(name)) {
            u.mid(name, x, y);
            return;
        }
        boolean big = set.equals("loot_");
        u.canvas().item(x - (big ? 16 : 8), y - (big ? 16 : 8), m, big, KitData.Icon.BUNDLE);
    }

    private static void empty(Ui2 u, int y, String title, String text) {
        u.sprite("mine_90", 9, y);
        u.center(AXIS, y + 29, title, FEATURE, 266, CREAM);
        u.center(AXIS, y + 50, text, REGULAR, 278, WHITE);
    }

    /** Lagerbalken einer Karte mit Prozent. */
    private static void load(Ui2 u, int x, int y, double part) {
        double f = Math.max(0, Math.min(1, part));
        u.sprite("track", x, y);
        if (!(f > 0)) return;
        int len = f == 1 ? 108 : Math.max(1, Math.min(107, (int) Math.round(f * 108))), at = x + 2;
        for (int bit = 64; bit > 0; bit >>= 1) {
            if ((len & bit) == 0) continue;
            u.sprite("load_" + (f == 1 ? 1 : 0) + "_" + bit, at, y + 2);
            at += bit;
        }
        if (f > .8) u.sprite("pct_shade", x + 85, y + 1);
        u.right(x + 108, y + 1, 23, (f == 1 ? 100 : Math.min(99, Math.round(100 * f))) + "%", SMALL, WHITE);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Übersicht (/spawner)
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas overview(OverviewView v) {
        Ui2 u = ui("Spawner");
        u.header("cage_header", en() ? "YOUR SPAWNERS" : "liste", "Drops und Erfahrung landen im Spawner", SOFT);
        u.mid("cage_count", 238, 19);
        u.left(248, 15, 73, lit(plural(v.stacks())), STRONG, CREAM);
        u.mid("menu_gold", 238, 35);
        String label = en() ? "Store: " : "Lager: ", cash = shortValue(v.value());
        Face f = STRONG.width(label + cash) <= 73 ? STRONG : COMPACT.width(label + cash) <= 73 ? COMPACT : SMALL;
        u.left(248, f == SMALL ? 30 : 31, 73, lit(label.trim()), f, SOFT);
        u.right(321, f == SMALL ? 30 : 31, 73 - f.width(label), lit(cash), f, GOLD);
        u.hit(229, 9, 92, 36, null, tip(plural(v.stacks()), v.slots(), (en() ? "Storage value: " : "Lagerwert: ") + num(v.value()) + " $"));
        u.sprite("row_tray", 8, 52);
        int page = v.paging() == null ? 0 : v.paging().page(v.rows().size(), SpawnerScreen.PER), first = page * SpawnerScreen.PER;
        for (int j = 0; j < SpawnerScreen.PER && first + j < v.rows().size(); j++) {
            Row r = v.rows().get(first + j);
            int x = 13 + j % 2 * 169, y = 54 + 45 * (j / 2);
            u.sprite("row_box", x, y + 2);
            cage(u, r.type(), r.quality(), x + 23, y + 22);
            String name = mob(r.type(), r.name(), r.quality()), count = r.stack() > 1 ? " ×" + r.stack() : "";
            u.left(x + 46, y + 6, 113, lit(cut(name, 113 - SMALL.width(count)) + count), LABEL, CREAM);
            String level = (en() ? "Level " : "Stufe ") + r.level(), items = num(r.items()) + (en() ? " items" : " Items");
            String money = r.money() > 0 ? num(r.money()) + " $" : null;
            u.left(x + 46, y + 19, 43, lit(level), REGULAR, SOFT);
            u.right(x + 158, y + 19, 68, lit(items), STRONG, GOLD);
            load(u, x + 46, y + 30, r.fill());
            u.hit(x, y, 165, 45, r.open(), tip(spawner(name) + count, level, (en() ? "Storage: " : "Lager: ") + items + (money == null ? "" : " · " + money),
                    r.where(), "Klicken zum Öffnen"));
        }
        if (v.rows().isEmpty()) empty(u, 76, "Noch keine Spawner", "Hol dir im Spawner-Shop deinen ersten Spawner.");
        arrows(u, page, Canvas.pages(v.rows().size(), SpawnerScreen.PER), v.paging());
        int sale = AXIS - (26 + LABEL.width(tr("Alle verkaufen"))) / 2;
        u.sprite("btn_342_28_amber", 9, 211);
        u.sprite("control_cashbag", sale, 215);
        u.left(sale + 26, 221, 300, "Alle verkaufen", LABEL, CREAM);
        u.hit(9, 207, 342, 36, v.sellAll(), tip("Items aller Lager zum Ankaufspreis verkaufen", num(v.value()) + " $"));
        u.button(9, 243, 111, 36, "dark", "control_return", "Menü", CREAM, v.back(), "Zurück zum Menü");
        u.button(125, 243, 111, 36, "dark", "control_smith", "Alle aufwerten", CREAM, v.upgradeAll(),
                "Jeden Spawner um eine Stufe aufwerten, die günstigsten zuerst, so weit dein Geld reicht");
        u.button(240, 243, 111, 36, "amber", "control_market", "Spawner-Shop", CREAM, v.shop(), tip("Neue Spawner kaufen", v.slots()));
        return u.canvas();
    }

    /** Pfeile links und rechts der Seitenzahl; ohne weitere Seite grau und ohne Klick. */
    private static void arrows(Ui2 u, int page, int pages, Canvas.Paging paging) {
        u.sprite("btn_pager", 142, 190);
        u.center(AXIS, 194, "Seite " + (page + 1) + " / " + pages, STRONG, 70, SOFT);
        for (int a : new int[]{-1, 1}) {
            boolean live = page + a >= 0 && page + a < pages && paging != null && paging.goTo() != null;
            int x = 167 + a * 60;
            u.sprite(live ? "btn_arrow" : "btn_stop", x, 190);
            u.mid((a < 0 ? "control_prev" : "control_next") + (live ? "" : "_off"), x + 13, 197);
            if (live) u.hit(x, 189, 26, 18, paging.goTo().apply(page + a), a < 0 ? "Vorherige Seite" : "Nächste Seite");
        }
    }

    /** Auf max Pixel der kleinsten Schrift gekürzt. */
    private static String cut(String s, int max) {
        s = de.kuby.kubyplugins.ui.Aurora.letters(s);
        if (SMALL.width(s) <= max) return s;
        while (!s.isEmpty() && SMALL.width(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s.stripTrailing() + "…";
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Shop
    // ---------------------------------------------------------------------------------------------------------------

    /** Drops einer Karte; was nicht passt, wird mit kurzen Namen geschrieben (ganz im Tooltip). */
    private static String shortDrops(String full) {
        if (en() || COMPACT.width(de.kuby.kubyplugins.ui.Aurora.letters(full)) <= 117) return full;
        return full.replace("Rohes Kaninchen, Kaninchenfell, Hasenpfote", "Fleisch, Fell, Hasenpfote")
                .replace("Rohes Rindfleisch", "Rind").replace("Rohes Hammelfleisch", "Hammel").replace("Weiße Wolle", "Wolle")
                .replace("Verrottetes Fleisch", "Fleisch").replace("Eisenbarren", "Eisen").replace("Kupferbarren", "Kupfer")
                .replace("Nautilusschale", "Schale").replace("Redstone-Staub", "Redstone").replace("Glowstonestaub", "Glowstone")
                .replace("Goldklumpen, Goldbarren", "Nugget, Goldbarren")
                .replace("Prismarinscherbe, Roher Kabeljau, Prismarinkristalle", "Scherbe, Fisch, Kristalle")
                .replace("Witherskelettschädel", "Witherschädel");
    }

    static Canvas shop(ShopView v) {
        Ui2 u = ui("Spawner-Shop");
        u.header("shop", "shop", "Kaufen · Setzen · Stapeln · Einsammeln", SOFT);
        u.sprite("gold", 229, 11);
        String coins = num(v.coins()) + " $";
        u.wallet(16, lit(SMALL.width(coins) <= 74 ? coins : shortValue(v.coins())), GOLD);
        u.right(321, 34, 87, "Dein Guthaben", REGULAR, SOFT);
        int per = SpawnerScreen.SHOP_PER, page = v.paging() == null ? 0 : v.paging().page(v.offers().size(), per), first = page * per;
        for (int j = 0; j < per && first + j < v.offers().size(); j++) {
            Offer o = v.offers().get(first + j);
            int x = 9 + 173 * (j % 2), y = 54 + 45 * (j / 2);
            String mob = mob(o.type(), o.name(), Quality.NORMAL), name = spawner(mob), drops;
            if (o.drops().isEmpty()) drops = I18n.ctx("Nur Erfahrung");
            else {
                List<String> l = new ArrayList<>();
                for (Stock d : o.drops()) l.add(item(d.icon(), d.name()));
                drops = String.join(", ", l);
            }
            u.sprite("row_0", x, y + 2);
            cage(u, o.type(), Quality.NORMAL, x + 23, y + 22);
            u.left(x + 46, y + 6, 117, lit(SMALL.width(de.kuby.kubyplugins.ui.Aurora.letters(name)) <= 117 ? name : mob), LABEL, CREAM);
            u.left(x + 46, y + 17, 117, lit(shortDrops(drops)), COMPACT, SOFT);
            u.left(x + 46, y + 29, 66, lit(num(o.price()) + " $"), FIGURE, o.ok() ? GOLD : RED);
            u.sprite("btn_45_13_" + (o.ok() ? "gold" : "off"), x + 117, y + 26);
            if (o.ok()) u.center(x + 139, y + 29, "Kaufen", STRONG, 41, GOLD);
            else u.mid("control_lock", x + 139, y + 32);
            u.hit(x, y, 169, 45, o.ok() ? o.buy() : null, tip(name + " · " + num(o.price()) + " $", "Drops: " + drops,
                    o.ok() ? "Klicken: 1 Spawner kaufen" : "Dafür reicht dein Geld noch nicht"));
        }
        if (v.offers().isEmpty()) empty(u, 99, "Keine Angebote", "Aktuell sind keine Spawner im Angebot.");
        u.button(9, 252, 111, 27, "dark", "control_prev", "Meine Spawner", WHITE, v.back(), "Zurück zu deinen Spawnern");
        if (v.paging() != null && v.paging().goTo() != null)
            u.pager(235, 252, 27, page, Canvas.pages(v.offers().size(), per), v.paging().goTo());
        return u.canvas();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Lager eines Spawners
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas detail(View v) {
        Ui2 u = ui("Spawner");
        int q = v.quality().ordinal();
        String mob = mob(v.type(), v.name(), v.quality());
        String stats = " ×" + v.stack() + (en() ? " · Level " : " · Stufe ") + v.level() + "/" + v.max();
        String name = SMALL.width(de.kuby.kubyplugins.ui.Aurora.letters(spawner(mob) + stats)) <= 156 ? spawner(mob) : cut(mob, 156 - SMALL.width(stats));
        u.header(null, en() ? "storage" : "lager", lit(name + stats), TINT[q]);
        cage(u, v.type(), v.quality(), 38, 27);
        String owner = v.owner() == null ? en() ? "No owner" : "Ohne Besitzer" : (en() ? "Owned by " : "Gehört ") + v.owner();
        u.right(321, 16, 90, lit(v.owner() != null && SMALL.width(de.kuby.kubyplugins.ui.Aurora.letters(owner)) > 90 ? v.owner() : owner), STRONG, CREAM);
        u.right(321, 34, 90, v.rate(), REGULAR, AQUA);
        u.sprite("mine_51", 9, 55);
        u.left(20, 62, 54, "Lager", STRONG, AQUA);
        u.right(246, 62, 172, v.store(), REGULAR, v.fill() >= .999 ? RED : WHITE);
        u.meter(20, 73, 225, v.fill(), false, false);
        u.left(20, 83, 56, "Erfahrung", STRONG, GREEN);
        u.right(246, 83, 168, v.xpStore(), REGULAR, WHITE);
        u.meter(20, 94, 225, v.xpFill(), true, false);
        u.center(AXIS, 111, v.premium(), REGULAR, 333, SOFT);
        List<Stock> stock = v.stock();
        boolean dense = stock.size() > 6;
        int cols = stock.size() > 4 ? 3 : 2, w = cols == 2 ? 169 : 111, step = dense ? 18 : 27, top = stock.size() <= cols ? 135 : 126;
        for (int j = 0; j < stock.size(); j++) {
            Stock s = stock.get(j);
            int x = 9 + j % cols * (cols == 2 ? 173 : 115), y = top + j / cols * step;
            u.sprite("btn_" + w + "_" + (dense ? 15 : 24) + "_dark", x, y + 1);
            material(u, dense ? "small_" : "item_", s.icon(), x + 13, y + step / 2);
            String count = num(s.count());
            int max = cols == 2 ? 68 : 47;
            Face f = STRONG.width(count) <= max ? STRONG : COMPACT.width(count) <= max ? COMPACT : SMALL;
            u.left(x + 25, y + step / 2 - 3, w - 34 - f.width(count), lit(item(s.icon(), s.name())), REGULAR, CREAM);
            u.right(x + w - 6, y + step / 2 - 3, max, lit(count), STRONG, GOLD);
            u.hit(x, y, w, step, s.take(), tip(item(s.icon(), s.name()) + " · " + count, "Klicken: ins Inventar nehmen (so viel hineinpasst)"));
        }
        if (stock.isEmpty()) {
            u.center(AXIS, 142, "Noch keine Drops", FEATURE, 300, CREAM);
            u.center(AXIS, 160, "Neue Drops landen hier im Lager.", REGULAR, 300, SOFT);
        }
        u.button(9, 189, 111, 27, "green", "control_take", "Einsammeln", WHITE, v.collect(), "Items ins Inventar (der Rest bleibt im Lager)");
        String sell = en() ? "Sell" : "Verkaufen";
        u.button(125, 189, 111, 27, "gold", null, lit(v.value() > 0 ? sell + " " + num(v.value()) + " $" : sell), GOLD, v.sell(),
                tip("Alle Items zum Ankaufspreis verkaufen", num(v.value()) + " $"));
        u.button(240, 189, 111, 27, "dark", "control_elixir", "Erfahrung", GREEN, v.xp(), "Erfahrung einsammeln (Level, repariert mit Reparatur)");
        boolean up = v.upgrade() >= 0, fine = v.refineTo() != null;
        u.button(9, 216, 169, 27, up ? "gold" : "off", up ? "control_level" : null, up ? lit("Upgrade · " + num(v.upgrade()) + " $") : "Höchste Stufe", up ? GOLD : DIM,
                up ? v.doUpgrade() : null, up ? tip("Nächste Stufe: schneller und größeres Lager (gilt für den ganzen Stapel)", num(v.upgrade()) + " $") : null);
        u.button(182, 216, 169, 27, fine ? "violet" : "off", fine ? "control_facet" : null,
                fine ? lit((en() ? "Refine · " : "Veredeln · ") + quality(v.refineTo()) + " · " + num(v.refine())) : "Beste Qualität", fine ? WHITE : DIM,
                fine ? v.doRefine() : null, fine ? tip("Nächste Qualität für den ganzen Stapel (Stufe und Lager bleiben)",
                        num(v.refine()) + (en() ? " jewels" : " Juwelen")) : null);
        u.button(9, 252, 111, 27, "dark", "control_prev", "Alle Spawner", WHITE, v.all(), "Zurück zu allen deinen Spawnern (/spawner)");
        u.button(125, 252, 111, 27, "dark", "control_sieve", "Drop-Filter", WHITE, v.filter(), "Drops an- und ausschalten: ausgeschaltete kommen nicht ins Lager");
        u.button(240, 252, 111, 27, v.hopper() ? "green" : "dark", null, hopper(v.hopper()), v.hopper() ? GREEN : SOFT, v.toggleHopper(),
                "Ein Trichter direkt unter dem Spawner holt Items aus dem Lager (an/aus)");
        return u.canvas();
    }

    private static String hopper(boolean on) {
        return lit(en() ? "Hopper: " + (on ? "on" : "off") : "Trichter: " + (on ? "an" : "aus"));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Filter
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas filter(FilterView v) {
        Ui2 u = ui("Spawner-Filter");
        u.header("filtergross", en() ? "filteren" : "filter", lit(spawner(mob(v.type(), v.name(), v.quality()))), TINT[v.quality().ordinal()]);
        long on = v.items().stream().filter(FilterItem::on).count();
        u.right(321, 16, 87, lit(on + " / " + v.items().size() + (en() ? " active" : " aktiv")), STRONG, GREEN);
        u.right(321, 34, 87, hopper(v.hopper()), REGULAR, v.hopper() ? AQUA : SOFT);
        int page = v.paging() == null ? 0 : v.paging().page(v.items().size(), FILTER_PER), pages = Canvas.pages(v.items().size(), FILTER_PER);
        List<FilterItem> items = v.items().subList(page * FILTER_PER, Math.min(v.items().size(), (page + 1) * FILTER_PER));
        if (items.isEmpty()) {
            empty(u, 96, "Nur Erfahrung", "Bei diesem Spawner gibt es keine Drops zu filtern.");
        } else {
            int rows = (items.size() + 1) / 2;
            boolean dense = rows >= 4;
            int step = dense ? 27 : 36, h = rows <= 2 ? 90 : dense ? 51 : 63, top = rows == 5 ? 108 : rows >= 3 ? 126 : 162, start = rows < 3 ? 59 : 55;
            u.sprite("mine_" + h, 9, start);
            int mid = h == 51 ? 126 : AXIS;
            u.center(mid, start + h / 2 - 13, "Welche Drops behalten?", FEATURE, 213, CREAM);
            u.center(mid, start + h / 2 + 6, "Nur aktive Drops landen im Lager.", REGULAR, 218, WHITE);
            for (int j = 0; j < items.size(); j++) {
                FilterItem it = items.get(j);
                int x = 9 + 173 * (j % 2), y = top + j / 2 * step;
                String name = item(it.icon(), it.name());
                u.sprite("btn_169_" + (dense ? "24" : "32") + "_dark", x, y + (dense ? 1 : 2));
                material(u, dense ? "item_" : "loot_", it.icon(), x + 21, y + step / 2);
                u.left(x + 37, y + step / 2 - 3, 86, lit(name), STRONG, it.on() ? CREAM : SOFT);
                u.chip("btn_34_14_" + (it.on() ? "green" : "off"), x + 126, y + step / 2 - 7);
                u.center(x + 143, y + step / 2 - 3, lit(it.on() ? en() ? "On" : "An" : en() ? "Off" : "Aus"), STRONG, 30, it.on() ? GREEN : RED);
                u.hit(x, y, 169, step, it.toggle(), tip(name, it.on() ? "Klicken: ausschalten" : "Klicken: einschalten"));
            }
        }
        u.button(9, 252, 111, 27, "dark", "control_prev", "Zum Lager", WHITE, v.back(), "Zurück zum Spawner");
        if (pages > 1 && v.paging() != null && v.paging().goTo() != null) {
            u.pager(235, 252, 27, page, pages, v.paging().goTo());
        } else {
            u.mid("hopper", 147, 265);
            u.left(163, 262, 182, "Trichter im Lager umschalten", REGULAR, SOFT);
        }
        return u.canvas();
    }
}
