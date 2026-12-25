package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.service.ShopOffers;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.JewelArt;
import de.kuby.kubyplugins.ui.JewelUi;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.JewelUi.*;

/**
 * Seiten des Juwelenshops (Archiv „Kuby-Juwelenshop-Upgrade“, 23.12.2026) für SMP, Survival und Skyblock: zeichnet nur, was in der
 * {@link View} steht. Maße aus ui/shop.js, special.js und survival.js im Archiv. Preise, Besitz und Klicks: {@link JewelShop}.
 */
public final class JewelPages {
    private JewelPages() {
    }

    public enum Page { HOME, PACKS, RANKS, CRATES, PASS, FARMPASS, TOKENS, FURNITURE, PETS, GIFT, STORE }

    public enum Mode { SMP, SURVIVAL, SKYBLOCK }

    /** Schlüssel im Artikel. skin: Bild (legendaer, episch …), leer = keins. */
    public record Count(String key, String skin, String label, int rgb, int amount) {}

    /** Ein Artikel, fertig gerechnet: Anzeige und Kauf nehmen dieselben Werte. */
    public static final class Item {
        public final String id;
        /** Bild der Quittung (JewelArt „gekauft_…“) oder Möbel-/Pet-Bild. */
        public String art = "";
        public String name = "";
        public int rgb = WHITE;
        public List<String> lines = List.of();
        /** Zu zahlen, ohne Rabatt. */
        public long price, base;
        /** Prozent der Mengenstaffel und der Aktion; es gilt der höhere. */
        public int tier, sale;
        /** Schild der Aktion, leer = keins. */
        public String badge = "";
        public ShopOffers.Deal deal;
        /** Statt „Kaufen“ (Besitz, gesperrt); leer = käuflich. */
        public String note = "";
        public List<Count> keys = List.of();
        public int quantity = 1;
        /** Stufen, Tokens; more: davon Zugabe der Aktion. */
        public long amount, more;
        public long instead;
        /** Pass: „Premium +“, Upgrade für vorhandenes Premium, schon aktiv, Stufe des Empfängers, Season. */
        public boolean plus, upgrade, active;
        public int level, owned, season;

        public Item(String id) {
            this.id = id;
        }

        long savings() {
            return base - price;
        }

        /** Alles, was sich zwischen den beiden Klicks nicht ändern darf. */
        String fingerprint() {
            return id + '|' + price + '|' + base + '|' + quantity + '|' + badge + '|' + keys + '|' + amount + '|' + upgrade + '|' + level + '|' + season
                    + '|' + (deal == null ? "" : deal.id());
        }
    }

    public record StorePack(long amount, String price) {}

    /** Quittung; to null = für sich selbst. */
    public record Receipt(Item item, String to, String extra, String info) {}

    public static final class View {
        public Mode mode = Mode.SMP;
        public Page page = Page.HOME;
        public long jewels;
        /** Name des Beschenkten oder null. */
        public String gift;
        /** Artikel der Seite in ihren festen Plätzen, null = zurzeit nicht im Angebot. */
        public List<Item> items = new ArrayList<>();
        /** Paket mit dem besten Preis-Leistungs-Verhältnis (-1: keins eindeutig vorn) und die Reihenfolge auf der Startseite. */
        public int best = -1;
        public int[] order = {1, 2, 0};
        /** Schlüsselseite: gewähltes Fach, Mengen, Prozente, Beschriftung der Fächer. */
        public int sel;
        public int[] amounts = {1};
        public int[] tiers = {0};
        public List<String> racks = List.of();
        public boolean bundle;
        /** Möbel, Pets. */
        public List<String> tabs = List.of();
        public int tab, pageNo, pages = 1, count;
        public String farmPrice = "", farmNote = "";
        public List<String[]> perks = List.of();
        public long tokens;
        public List<StorePack> store = List.of();
        public String url = "";
        public List<String> online = List.of();
        public String error = "";
        /** ID des Artikels, der auf den zweiten Klick wartet. */
        public String armed = "";
        public Receipt receipt;
    }

    public interface Actions {
        Consumer<Player> page(Page page);

        Consumer<Player> back();

        Consumer<Player> buy(String id);

        Consumer<Player> cancel();

        Consumer<Player> select(int slot);

        Consumer<Player> amount(int n);

        Consumer<Player> tab(int tab);

        Consumer<Player> turn(int page);

        /** Empfänger wählen oder das Schenken beenden. */
        Consumer<Player> gift();

        Consumer<Player> giftTo(String name);

        Consumer<Player> giftName();

        /** Zusatztaste: Skyblock Generatoren, Farmpass-Menü. */
        Consumer<Player> extra();
    }

    static final String[] TRUHEN = {"starter", "profi", "royal"};
    private static final int[] TRUHE_X = {108, 180, 252};
    private static final int[] PACK_RGB = {GOLD, 0x75dbff, 0xff788c};
    static final int[] RANK_Y = {58, 106, 155, 203};

    public static Canvas canvas(View v, Actions a) {
        String plate = plate(v);
        JewelUi u = new JewelUi("Juwelenshop");
        if (v.receipt != null) {
            u.plate(plate, true);
            receipt(u, v, a);
            return u.canvas();
        }
        u.plate(plate, false);
        if (calm(v)) u.stages(plate);
        switch (v.page) {
            case HOME -> home(u, v, a);
            case PACKS -> packs(u, v, a);
            case RANKS -> ranks(u, v, a);
            case CRATES -> crates(u, v, a);
            case PASS -> pass(u, v, a);
            case FARMPASS -> farmpass(u, v, a);
            case TOKENS -> tokens(u, v, a);
            case FURNITURE, PETS -> grid(u, v, a);
            case GIFT -> gift(u, v, a);
            case STORE -> store(u, v, a);
        }
        return u.canvas();
    }

    private static String plate(View v) {
        String m = v.mode == Mode.SMP ? "smp" : v.mode == Mode.SURVIVAL ? "surv" : "sky";
        return switch (v.page) {
            case HOME -> "home_" + m;
            case PACKS -> "pakete";
            case RANKS -> v.mode == Mode.SURVIVAL ? "raenge_surv" : "raenge_smp";
            case CRATES -> "keys_" + m;
            case PASS -> v.items.size() > 1 && v.items.get(1) != null && !v.items.get(1).badge.isEmpty() ? "pass_aktion" : "pass";
            case FARMPASS -> "farmpass";
            case TOKENS -> "tokens";
            case FURNITURE -> "moebel";
            case PETS -> "pets";
            case GIFT -> "geschenk";
            case STORE -> "store";
        };
    }

    private static String num(long n) {
        return Msg.coins(n);
    }

    private static boolean calm(View v) {
        return v.armed.isEmpty();
    }

    private static Item item(View v, int i) {
        return i >= 0 && i < v.items.size() ? v.items.get(i) : null;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bausteine
    // ---------------------------------------------------------------------------------------------------------------

    private static void head(JewelUi u, View v, Actions a, String title, String sub) {
        u.left(title.toUpperCase(java.util.Locale.GERMAN), title.length() > 13 ? 60 : 62, 20, 165, TITLE, TITLE_INK);
        u.left(v.gift != null ? "Geschenk für " + v.gift : sub, 62, 38, 161, LABEL, v.gift != null ? GREEN : SOFT);
        if (v.gift != null) u.hit(60, 31, 162, 14, "Geschenk beenden", a.gift());
        u.jewel(275.5, 26.5, v.jewels, FIGURE, 73);
        if (v.page != Page.STORE) u.hit(235, 18, 81, 18, "Juwelen aufladen", a.page(Page.STORE));
        u.hit(324, 18, 24, 18, "Schließen", UiDialog::close);
    }

    /** Untere Zeile: beim Bestätigen Abbrechen, sonst Zurück mit Hinweis oder die breite Taste. */
    private static void footer(JewelUi u, View v, Actions a, String note, int rgb) {
        if (pending(u, v, a)) return;
        if (note.isEmpty()) {
            u.button(109, 259, 142, 19, "dark");
            u.text("Juwelenshop", 189, 268.5, 104, STRONG, WHITE);
            u.hit(109, 259, 142, 19, "Zurück zur Übersicht", a.page(Page.HOME));
            return;
        }
        back(u, 79, a.page(Page.HOME));
        u.right(note, 347, 269, 248, COMPACT, rgb);
    }

    private static void back(JewelUi u, int w, Consumer<Player> to) {
        u.button(12, 259, w, 19, "dark");
        u.text("Zurück", 12 + w / 2.0 + 8, 268.5, w - 26, COMPACT, WHITE);
        u.hit(12, 259, w, 19, "Zurück", to);
    }

    private static boolean pending(JewelUi u, View v, Actions a) {
        if (calm(v)) return false;
        long price = 0;
        for (Item it : v.items) if (it != null && it.id.equals(v.armed)) price = it.price;
        u.button(13, 259, 76, 19, "red");
        u.text("Abbrechen", 51, 268.5, 67, COMPACT, WHITE);
        u.hit(13, 259, 76, 19, "Abbrechen", a.cancel());
        u.right((v.gift != null ? "Für " + v.gift : "Für dich") + " · " + num(price) + " Juwelen · erneut klicken", 346, 269, 248, COMPACT, CREAM);
        u.canvas().markBack(a.cancel());
        return true;
    }

    private static void entry(JewelUi u, int x, int y, int w, int h, String name, String desc, Consumer<Player> click) {
        double cx = x + w / 2.0;
        u.text(name, cx, y + h - 23, w - 9, FEATURE, CREAM);
        u.text(desc, cx, y + h - 10, w - 8, SMALL, SOFT);
        u.hit(x, y, w, h, name, click);
    }

    private static void missing(JewelUi u, double cx, double y, int max) {
        u.text("Zurzeit nicht im Angebot", cx, y, max, COMPACT, SOFT);
    }

    /** Kaufen-Taste mit allen Zuständen: Besitz, Fehlbetrag, Kaufen, Bestätigen. */
    private static void buy(JewelUi u, View v, Actions a, Item o, int x, int y, int w, int h, boolean small, String skin) {
        boolean shut = !o.note.isEmpty(), lack = !shut && v.jewels < o.price, again = !shut && !lack && o.id.equals(v.armed);
        String text = shut ? o.note
                : lack ? (v.page == Page.PACKS ? "Dir fehlen " : "Es fehlen ") + num(o.price - v.jewels)
                : again ? "Bestätigen" : v.gift != null ? "Schenken" : o.upgrade ? "Aufwerten" : "Kaufen";
        boolean on = !shut && !lack, lock = lack && !small;
        u.button(x, y, w, h, !on ? "off" : again ? "green" : skin);
        double cy = y + h / 2.0;
        if (lock) u.art("schloss", x + 4, (int) Math.round(cy - 5.5), Canvas.Z_ICON);
        u.text(text, x + w / 2.0 + (lock ? 5 : 0), cy, w - (lock ? 19 : 7), small || lack ? COMPACT : STRONG, on ? again ? GREEN : CREAM : SOFT);
        if (shut) u.hit(x, y, w, h, o.note, null);
        else u.hit(x, y, w, h, lack ? "Dir fehlen " + num(o.price - v.jewels) + " Juwelen." : Canvas.lit(I18n.ctx(text) + ": " + I18n.ctx(o.name)), a.buy(o.id));
    }

    private static void ribbon(JewelUi u, int x, int y, String text) {
        u.art("band", x - 1, y - 1, Canvas.Z_BUTTON);
        u.text(text, x + 26.5, y + 6.5, 49, SMALL, CREAM);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Seiten
    // ---------------------------------------------------------------------------------------------------------------

    private static void home(JewelUi u, View v, Actions a) {
        String mode = v.mode == Mode.SMP ? "SMP" : v.mode == Mode.SURVIVAL ? "Survival" : "Skyblock";
        head(u, v, a, "Juwelenshop", mode + " · Übersicht");
        if (v.mode == Mode.SKYBLOCK) {
            u.text("Inselränge", 180, 138, 150, FEATURE, CREAM);
            u.hit(10, 58, 340, 96, "Ränge", a.page(Page.RANKS));
            entry(u, 10, 160, 168, 83, "Schlüssel", "Insel- und Legendär-Kisten", a.page(Page.CRATES));
            entry(u, 182, 160, 168, 83, "Juwelen", "Zum Store", a.page(Page.STORE));
            u.text("Generatoren und Booster", 180, 263, 300, STRONG, WHITE);
            u.hit(10, 249, 340, 28, "Generatoren und Booster", a.extra());
            return;
        }
        u.text("Vorteilspakete", 180, 68.5, 145, FEATURE, CREAM);
        for (int j = 0; j < 3; j++) {
            Item o = item(v, v.order[j]);
            if (o == null) continue;
            boolean lead = j == 1 && v.best >= 0;
            String k = TRUHEN[v.order[j]];
            if (lead) u.art("truhe_1_" + k + "_gross", 144, 76, Canvas.Z_BOX);
            else u.art("truhe_" + j + "_" + k, TRUHE_X[j] - 35, 87, Canvas.Z_BOX);
            u.text(o.name, TRUHE_X[j], j != 1 ? 151 : lead ? 140 : 146, 56, STRONG, j == 0 ? 0xf1f6ff : CREAM);
        }
        if (v.best >= 0) {
            u.art("siegel", 141, 143, Canvas.Z_BUTTON);
            u.text("Bester Deal", 180, 152, 55, COMPACT, 0xfff0ad);
        }
        u.hit(10, 58, 340, 111, "Vorteilspakete", a.page(Page.PACKS));
        if (calm(v)) {
            u.fx("schatzkammer", 0, 0);
            if (v.best >= 0) {
                u.fx(v.best == 2 ? "krone" : "truhe_" + TRUHEN[v.best], 0, 0);
                u.fx("siegel", 0, 0);
            }
        }
        if (v.mode == Mode.SMP) {
            entry(u, 10, 173, 110, 70, "Ränge", "Dauerhafte Vorteile", a.page(Page.RANKS));
            entry(u, 125, 173, 110, 70, "Schlüssel", "Für deine Kisten", a.page(Page.CRATES));
            entry(u, 240, 173, 110, 70, "Battlepass", "Premium-Stufen", a.page(Page.PASS));
        } else {
            String[] names = {"Ränge", "Schlüssel", "Farmpass", "Möbel", "Pets", "Tokens"};
            Page[] pages = {Page.RANKS, Page.CRATES, Page.FARMPASS, Page.FURNITURE, Page.PETS, Page.TOKENS};
            for (int i = 0; i < 6; i++) {
                int x = 10 + i % 3 * 115, y = 173 + i / 3 * 37;
                u.text(names[i], x + 71, y + 16.5, 67, STRONG, CREAM);
                u.hit(x, i < 3 ? 171 : 207, 110, 36, names[i], a.page(pages[i]));
            }
        }
        String give = v.gift != null ? "Geschenk beenden" : "Verschenken";
        u.text(give, 106, 263, 130, STRONG, WHITE);
        u.hit(10, 249, 168, 28, give, a.gift());
        u.text("Juwelen kaufen", 278, 263, 130, STRONG, GREEN);
        u.hit(182, 249, 168, 28, "Juwelen kaufen", a.page(Page.STORE));
    }

    private static void packs(JewelUi u, View v, Actions a) {
        head(u, v, a, "Vorteilspakete", "Juwelenshop");
        for (int i = 0; i < 3; i++) {
            Item o = item(v, i);
            int x = 10 + 115 * i, cx = x + 55;
            if (o == null) {
                missing(u, cx, 175, 96);
                continue;
            }
            if (i == v.best) u.art("goldkante", x, 58, Canvas.Z_BOX);
            if (!o.badge.isEmpty()) {
                u.art("eckschild", x + 110 - 41, 57, Canvas.Z_BUTTON);
                boolean off = o.sale > 0 || o.price < o.base;      // für „Rabatt“ ist die Ecke zu schmal
                int cut = off ? -1 : o.badge.lastIndexOf(' ');
                String top = off ? "-" + o.badge.replace(" Rabatt", "") : cut < 0 ? o.badge : o.badge.substring(0, cut), low = cut < 0 ? "" : o.badge.substring(cut + 1);
                u.text(top, x + 110 - 14.5, 66.5, 26, COMPACT, CREAM);
                u.text(low, x + 110 - 13, 75.5, 23, SMALL, GOLD);
            }
            u.text(o.name.toUpperCase(java.util.Locale.GERMAN), cx, 138, 101, TITLE, PACK_RGB[i]);
            int n = Math.min(4, o.keys.size());
            for (int z = 0; z < n; z++) {
                Count k = o.keys.get(z);
                double y = 176 + (z - (n - 1) / 2.0) * (n == 4 ? 12.5 : 15);
                if (!k.skin().isEmpty()) u.art("key14_" + k.skin(), x + 12, (int) Math.round(y - 7), Canvas.Z_ICON);
                u.right(k.amount() + "×", x + 46, y, 19, REGULAR, WHITE);
                u.left(k.label(), x + 49, y, 57, STRONG, k.rgb());
            }
            u.jewel(cx, 215, o.price, FEATURE, 92);
            buy(u, v, a, o, x + 6, 227, 98, 17, false, "gold");
            if (calm(v)) {
                if (i == v.best) u.fx("paketlinie", x, 58);
                if (!o.badge.isEmpty()) u.fx("eckschild", x + 110, 58);
            }
        }
        if (pending(u, v, a)) return;
        u.fx("pakete", 0, 0);
        u.button(111, 259, 138, 19, "gold");
        u.text("Zum Juwelenshop", 189, 268.5, 104, STRONG, CREAM);
        u.hit(111, 259, 138, 19, "Zurück zur Übersicht", a.page(Page.HOME));
    }

    private static void ranks(JewelUi u, View v, Actions a) {
        head(u, v, a, "Ränge", "Juwelenshop");
        for (int i = 0; i < 4; i++) {
            Item o = item(v, i);
            int y = RANK_Y[i];
            if (o == null) {
                missing(u, 220, y + 22, 200);
                continue;
            }
            String l1 = o.lines.isEmpty() ? "" : o.lines.get(0), l2 = o.lines.size() < 2 ? "" : o.lines.get(1);
            u.left(o.name.toUpperCase(java.util.Locale.GERMAN), 93, y + (l2.isEmpty() ? 15 : 11), o.badge.isEmpty() ? 133 : 88, FEATURE, o.rgb);
            u.left(l1, 93, y + (l2.isEmpty() ? 31 : 24), 165, COMPACT, WHITE);
            u.left(l2, 93, y + 35, 166, COMPACT, WHITE);
            if (!o.badge.isEmpty()) {
                ribbon(u, 184, y + 4, o.badge);
                if (calm(v)) u.fx("band", 184, y + 4);
            }
            u.jewel(304, y + 13, o.price, FIGURE, 76);
            buy(u, v, a, o, 263, y + 23, 81, 16, false, v.mode != Mode.SURVIVAL && i == 1 ? "blue" : "gold");
        }
        if (calm(v) && v.mode != Mode.SURVIVAL && item(v, 1) != null) u.fx("eiskrone", 0, 0);
        footer(u, v, a, v.mode == Mode.SKYBLOCK ? "Die Ränge gelten auf Skyblock." : "Beim Aufstieg zahlst du nur die Differenz.", CREAM);
    }

    private static void crates(JewelUi u, View v, Actions a) {
        head(u, v, a, "Schlüssel", "Juwelenshop");
        String m = v.mode == Mode.SMP ? "smp" : v.mode == Mode.SURVIVAL ? "surv" : "sky";
        int n = v.racks.size();
        double w = (340 - 4.0 * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            Item o = item(v, i);
            double x = 10 + i * (w + 4);
            boolean on = i == v.sel;
            if (on) {
                JewelArt.Art art = JewelArt.get("fach_" + m + "_" + i);
                u.art(art.name(), art.x(), 55, Canvas.Z_BOX);
            }
            u.text(v.racks.get(i), x + w / 2, 104, (int) w - 5, COMPACT, o == null ? SOFT : o.rgb);
            u.hit(x, 58, w, 57, v.racks.get(i), a.select(i));
        }
        Item o = item(v, v.sel);
        if (o == null) {
            missing(u, 236, 184, 200);
            footer(u, v, a, "", SOFT);
            return;
        }
        String skin = o.keys.size() > 1 ? "paket" : o.keys.isEmpty() ? "" : o.keys.get(0).skin();
        if (JewelArt.get("bild_" + skin) != null) {
            if (calm(v)) u.artStaged("bild_" + skin, "frei_" + skin, 12, 122, Canvas.Z_BOX);
            else u.art("bild_" + skin, 12, 122, Canvas.Z_BOX);
        }
        int sum = 0;
        for (Count k : o.keys) sum += k.amount();
        u.text(o.keys.size() > 1 ? sum + " Schlüssel" : sum + "× Schlüssel", 65, 232, 99, STRONG, CREAM);
        u.left(o.name, 134, 139, 150, FEATURE, o.rgb);
        if (!o.badge.isEmpty()) {
            ribbon(u, 287, 132, o.badge);
            if (calm(v)) u.fx("band", 287, 132);
        }
        u.left(o.lines.isEmpty() ? "" : o.lines.get(0), 134, 157, 205, COMPACT, WHITE);
        boolean sale = o.sale > o.tier;
        for (int i = 0; i < v.amounts.length; i++) {
            int amount = v.amounts[i], pct = v.tiers[i];
            double x = 134 + i * 41.4, cx = x + 19.2;
            boolean on = amount == o.quantity;
            if (on) {
                JewelArt.Art art = JewelArt.get("menge_" + i);
                u.art(art.name(), art.x(), 170, Canvas.Z_BOX);
            }
            u.text(amount + "×", cx, 181, 35, STRONG, on ? 0xffffff : WHITE);
            boolean weaker = pct > 0 && o.sale > pct;
            u.text(pct > 0 ? "-" + pct + " %" : v.bundle ? "Paket" : "Einzeln", cx, 193, 35, COMPACT, pct == 0 || weaker ? SOFT : on ? 0x9cffe2 : GREEN);
            int rate = Math.max(pct, o.sale);
            u.hit(x, 171, 38.4, 27, amount + (v.bundle ? amount == 1 ? " Paket" : " Pakete" : " Schlüssel") + (rate > 0 ? " · " + rate + " % Rabatt" : ""), a.amount(amount));
        }
        u.jewel(180, 218, o.price, FEATURE, 90);
        buy(u, v, a, o, 230, 207, 108, 22, false, "gold");
        if (o.savings() > 0) {
            u.text((sale ? "Aktion" : "Mengenrabatt") + " · statt " + num(o.base) + " · " + num(o.savings()) + " gespart", 236, 237, 206, COMPACT, sale ? GOLD : GREEN);
        } else if (o.tier == 0) {
            int from = v.amounts.length > 1 ? v.amounts[1] : 1;
            u.text(v.bundle ? "Mengenrabatt ab " + from + " Paketen" : "Mengenrabatt ab " + from + " Schlüsseln", 236, 237, 206, COMPACT, SOFT);
        }
        if (calm(v)) {
            for (int i = 0; i < n; i++) if (v.mode == Mode.SMP && i == 3) u.fx("sakura_fach", 0, 0);
            if (skin.equals("kosmetik")) u.fx("sakura_bild", 0, 0);
            // Fünfer-Bündel, das je Schlüssel billiger ist als der einzelne
            Item one = item(v, 0), five = item(v, 1);
            if (v.mode == Mode.SURVIVAL && one != null && five != null && v.sel == 0 && !one.keys.isEmpty() && !five.keys.isEmpty()
                    && one.keys.get(0).key().equals(five.keys.get(0).key())
                    && five.base * one.keys.get(0).amount() < one.base * five.keys.get(0).amount()) u.fx("fluegel", 0, 0);
        }
        footer(u, v, a, "", SOFT);
    }

    private static void pass(JewelUi u, View v, Actions a) {
        Item one = item(v, 0), two = item(v, 1), any = one != null ? one : two;
        boolean plus = two != null && two.active, prem = one != null && one.active;
        String sub = "Juwelenshop";
        if (plus || prem) sub = (plus ? "Premium + aktiv" : "Premium aktiv") + " · Stufe " + any.level;
        head(u, v, a, "Battlepass", sub);
        for (int i = 0; i < 2; i++) {
            Item o = item(v, i);
            int x = 10 + 172 * i, cx = x + 84;
            u.text(i == 0 ? "PREMIUM" : o != null && o.upgrade ? "UPGRADE" : "PREMIUM +", cx, 138, 150, TITLE, i == 0 ? TITLE_INK : 0xffd55d);
            if (o == null) {
                missing(u, cx, 175, 150);
                continue;
            }
            boolean more = o.more > 0;
            if (!o.badge.isEmpty()) {
                ribbon(u, x + 6, 63, more ? "Mehr Inhalt" : o.badge);
                if (calm(v)) u.fx("band", x + 6, 63);
            }
            if (i == 1 && !o.active) u.text("+" + o.amount + " Stufen sofort", cx, 165, 155, FEATURE, 0xffe77c);
            else u.text("Premium-Belohnungen", cx, 165, 155, STRONG, CREAM);
            String line;
            if (i == 1 && o.active) line = "inkl. Stufenpaket";
            else if (o.price < o.base) line = "Statt " + num(o.base) + " Juwelen";
            else if (o.upgrade) line = o.note.isEmpty() ? "Von Stufe " + o.level + " auf " + (o.level + o.amount) : "Maximal 100 Stufen";
            else if (i == 1) line = more ? (o.amount - o.more) + " Stufen + " + o.more + " Bonusstufen" : "inkl. Premium-Belohnungen";
            else line = "für die ganze Saison";
            u.text(line, cx, 181, 149, COMPACT, SOFT);
            if (o.active) u.text(i == 1 ? "+" + o.owned + " Stufen erhalten" : "Stufe " + o.level + " / 100", cx, 203, 146, FEATURE, GREEN);
            else u.jewel(cx, 203, o.price, FEATURE, 124);
            buy(u, v, a, o, x + 11, 216, 146, 23, false, i == 0 ? "blue" : "gold");
        }
        if (calm(v) && two != null) u.fx(two.badge.isEmpty() ? "premium" : "premium_aktion", 0, 0);
        footer(u, v, a, plus ? "Die zusätzlichen Stufen wurden gutgeschrieben." : prem ? "Das Upgrade ist einmal pro Saison verfügbar."
                : "Dein bisheriger Fortschritt bleibt erhalten.", CREAM);
    }

    private static void farmpass(JewelUi u, View v, Actions a) {
        head(u, v, a, "Farmpass", "Survival · Monatsabo");
        u.text(v.farmPrice, 212, 82, 172, FEATURE, CREAM);
        u.text(v.farmNote, 212, 101, 172, COMPACT, WHITE);
        for (int i = 0; i < Math.min(10, v.perks.size()); i++) {
            double x = 22 + 169 * (i % 2), y = 139 + 22.9 * (i / 2);
            u.left(v.perks.get(i)[0], x, y, 146, STRONG, i % 2 == 0 ? GREEN : AQUA);
            u.left(v.perks.get(i)[1], x, y + 10, 147, SMALL, WHITE);
        }
        if (calm(v)) u.fx("ernte", 0, 0);
        back(u, 80, a.page(Page.HOME));
        u.button(97, 259, 97, 19, "dark");
        u.text("Mein Farmpass", 145.5, 268.5, 88, COMPACT, WHITE);
        u.hit(97, 259, 97, 19, "Farmpass-Menü mit Monats-Pets", a.extra());
        u.button(198, 259, 150, 19, "green");
        u.text("Zum Store", 273, 268.5, 140, COMPACT, GREEN);
        if (v.url.isEmpty()) u.hit(198, 259, 150, 19, "Zurzeit ist kein Store verknüpft.", null);
        else u.link(198, 259, 150, 19, "Öffnet den Store im Browser", v.url);
    }

    private static void tokens(JewelUi u, View v, Actions a) {
        head(u, v, a, "Tokens", "Survival · Dein Stand " + num(v.tokens));
        for (int i = 0; i < 3; i++) {
            Item o = item(v, i);
            int y = 58 + i * 65;
            if (o == null) {
                missing(u, 220, y + 29, 200);
                continue;
            }
            u.left(num(o.amount) + " Tokens", 94, y + 19, 135, FEATURE, o.rgb);
            u.left(per(o.price, o.amount) + " Juwelen pro Token", 94, y + 38, 139, COMPACT, WHITE);
            if (o.instead > o.price) u.left(num(o.price) + " statt " + num(o.instead) + " Juwelen", 94, y + 49, 141, SMALL, GOLD);
            u.jewel(289, y + 18, o.price, FIGURE, 96);
            buy(u, v, a, o, 238, y + 32, 102, 21, false, "gold");
        }
        footer(u, v, a, "", SOFT);
    }

    /** Preis je Token, höchstens zwei Nachkommastellen. */
    private static String per(long price, long n) {
        if (n <= 0) return num(price);
        long cents = Math.round(100.0 * price / n);
        String s = num(cents / 100);
        return cents % 100 == 0 ? s : s + "," + (cents % 10 == 0 ? String.valueOf(cents % 100 / 10) : String.format("%02d", cents % 100));
    }

    private static void grid(JewelUi u, View v, Actions a) {
        boolean pets = v.page == Page.PETS;
        head(u, v, a, pets ? "Haustiere" : "Möbel", (v.tab < v.tabs.size() ? v.tabs.get(v.tab) : "") + " · " + v.count + " Artikel");
        String set = pets ? "pets" : "moebel";
        int n = pets ? 6 : 7;
        double w = (340 - 3.0 * (n - 1)) / n;
        for (int i = 0; i < Math.min(n, v.tabs.size()); i++) {
            double x = 10 + (w + 3) * i;
            if (i == v.tab) {
                JewelArt.Art art = JewelArt.get("reiter_" + set + "_" + i);
                u.art(art.name(), art.x(), 55, Canvas.Z_BOX);
            }
            u.text(v.tabs.get(i), x + w / 2, 67, (int) w - 6, COMPACT, WHITE);
            u.hit(x, 58, w, 18, v.tabs.get(i), a.tab(i));
        }
        for (int i = 0; i < Math.min(8, v.items.size()); i++) {
            Item o = v.items.get(i);
            int x = 10 + i % 4 * 86, y = 80 + 86 * (i / 4);
            u.art("kachel", x - 3, y - 3, Canvas.Z_BOX);
            u.canvas().jewelItem(x + 21, y + 1, o.art, false, Canvas.Z_ICON);
            u.text(o.name, x + 41, y + 44, 77, COMPACT, o.rgb);
            u.jewel(x + 41, y + 55, o.price, COMPACT, 70);
            buy(u, v, a, o, x + 5, y + 64, 72, 14, true, "gold");
        }
        if (v.items.isEmpty()) missing(u, 180, 160, 300);
        if (pending(u, v, a)) return;
        back(u, 79, a.page(Page.HOME));
        boolean l = v.pageNo > 0, r = v.pageNo + 1 < v.pages;
        u.art("blatt_l_" + (l ? "dark" : "off"), 131, 256, Canvas.Z_BUTTON);
        if (l) u.hit(134, 259, 28, 19, "Vorherige Seite", a.turn(v.pageNo - 1));
        u.text("Seite " + (v.pageNo + 1) + " / " + v.pages, 224, 269, 108, COMPACT, WHITE);
        u.art("blatt_r_" + (r ? "dark" : "off"), 282, 256, Canvas.Z_BUTTON);
        if (r) u.hit(285, 259, 28, 19, "Nächste Seite", a.turn(v.pageNo + 1));
    }

    private static void gift(JewelUi u, View v, Actions a) {
        head(u, v, a, "Verschenken", "Empfänger wählen");
        u.left("Wer soll es bekommen?", 134, 81, 208, FEATURE, CREAM);
        u.left("Wähle einen Spieler, der online ist.", 134, 99, 204, COMPACT, SOFT);
        u.left("Spielername", 140, 126.5, 130, COMPACT, SOFT);
        u.hit(134, 117, 141, 18, "Name eingeben", a.giftName());
        u.button(279, 115, 57, 23, "green");
        u.text("Weiter", 307.5, 126.5, 50, COMPACT, GREEN);
        u.hit(279, 117, 57, 18, "Weiter: Name eingeben", a.giftName());
        if (!v.error.isEmpty()) u.left(v.error, 134, 153, 204, COMPACT, RED);
        else u.left(v.online.isEmpty() ? "Gerade ist niemand sonst online." : "Gerade online", 134, 153, 204, COMPACT, GREEN);
        for (int i = 0; i < Math.min(3, v.online.size()); i++) {
            String name = Canvas.lit(v.online.get(i));
            u.button(134 + i * 69, 165, 65, 20, "dark");
            u.text(name, 134 + i * 69 + 32.5, 175, 59, COMPACT, WHITE);
            u.hit(134 + i * 69, 162, 65, 18, name, a.giftTo(v.online.get(i)));
        }
        u.left("Du bezahlst mit deinen Juwelen.", 134, 210, 204, COMPACT, SOFT);
        u.left("Du bestätigst den Kauf im Shop.", 134, 224, 204, COMPACT, SOFT);
        footer(u, v, a, "", SOFT);
    }

    private static void store(JewelUi u, View v, Actions a) {
        head(u, v, a, "Juwelen", "Store");
        u.text("JUWELEN KAUFEN", 180, 135, 222, FEATURE, CREAM);
        for (int i = 0; i < 3; i++) {
            int cx = 65 + 115 * i;
            if (i >= v.store.size()) {
                missing(u, cx, 186, 100);
                continue;
            }
            u.jewel(cx, 175, v.store.get(i).amount(), FEATURE, 95);
            u.text(v.store.get(i).price(), cx, 198, 95, STRONG, CREAM);
        }
        boolean open = !v.url.isEmpty();
        u.button(80, 224, 200, 20, open ? "green" : "off");
        u.text(open ? "Zum Store" : "Zurzeit ist kein Store verknüpft.", 180, 234, 188, open ? STRONG : COMPACT, open ? GREEN : SOFT);
        if (open) u.link(80, 225, 200, 18, "Öffnet den Store im Browser", v.url);
        u.button(108, 259, 144, 19, "dark");
        u.text("Zurück", 188, 268.5, 104, STRONG, WHITE);
        u.hit(108, 259, 144, 19, "Zurück", a.back());
    }

    private static void receipt(JewelUi u, View v, Actions a) {
        Receipt r = v.receipt;
        u.art("quittung", 49, 49, Canvas.Z_BOX);
        String art = "gekauft_" + r.item().art;
        if (JewelArt.get(art) != null) u.art(art, 136, 59, Canvas.Z_ICON);
        else u.canvas().jewelItem(150, 62, r.item().art, true, Canvas.Z_ICON);
        u.fx("lorbeer", 0, 0);
        u.text(r.to() != null ? "GESCHENK VERSCHICKT" : "KAUF ERFOLGREICH", 180, 137, 231, FEATURE, GREEN);
        u.text(r.item().name + " · " + num(r.item().price) + " Juwelen", 180, 155, 228, STRONG, CREAM);
        u.text((r.to() != null ? "Für " + r.to() : "Für dich") + (r.extra().isEmpty() ? "" : " · " + r.extra() + " für dich"), 180, 170, 219, REGULAR, SOFT);
        u.text(r.info(), 180, 186, 231, COMPACT, WHITE);
        u.button(116, 202, 128, 22, "green");
        u.text("Weiter", 180, 213, 119, STRONG, GREEN);
        u.hit(116, 204, 128, 18, "Zurück zum Shop", a.cancel());
        u.canvas().markBack(a.cancel());
    }
}
