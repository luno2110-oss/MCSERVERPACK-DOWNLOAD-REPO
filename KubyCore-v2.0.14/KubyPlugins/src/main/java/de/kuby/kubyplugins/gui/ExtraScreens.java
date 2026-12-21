package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.EconomyMarketService;
import de.kuby.kubyplugins.service.QuizService;
import de.kuby.kubyplugins.service.ShopService;
import de.kuby.kubyplugins.service.StatsService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Kleinere Dialoge, jeder mit eigener Optik: XP-Shop (/xpshop) leuchtend grün wie Erfahrung, Investments (/investments)
 * als Börsen-Tafel (dunkles Türkis, Gewinne grün, Verluste rot), Duo-RTP (/rtpqueue) als Arena in Glut-Orange und die
 * Quiz-Abstimmung (/quizvote) als Schultafel mit Kreide-Balken. Ohne Pack: die Truhen.
 */
public final class ExtraScreens {

    static final int W = 390;
    static final TextColor XP = TextColor.color(0xC8F870), LIME = TextColor.color(0x9AC860), CREAM = TextColor.color(0xF2F6E8),
            GOLD = TextColor.color(0xF8D35A), GREEN = TextColor.color(0x7FE08A), RED = TextColor.color(0xFF7A7A),
            JEWEL = TextColor.color(0x5FE3A0), WHITE = TextColor.color(0xF4F4F4), DARK = TextColor.color(0x0C140A),
            MINT = TextColor.color(0x6FF0D0), TEALDIM = TextColor.color(0x5EA898), EMBER = TextColor.color(0xFFAA66),
            ASH = TextColor.color(0xC09078), CHALK = TextColor.color(0xEAF4EA), CHALKDIM = TextColor.color(0x9CB8A0);

    // ---- Modelle ----

    /** Ware im XP-Shop: Icon, Name, Farbe, Preis in XP, kaufbar (genug XP), Klick. */

    /** Anlage: Icon, Name, aktiv, Shop-Preis, Anteilspreis, eigene Anteile, Wert, Gewinn, Klicks. */
    public record Stock(org.bukkit.Material icon, String name, boolean active, long price, double share, double mine, long value,
                        long gain, Consumer<Player> small, Consumer<Player> big, Consumer<Player> sell) {}

    public record Portfolio(long value, long invested, long step, List<Stock> stocks, Canvas.Paging paging) {
        public Portfolio(long value, long invested, long step, List<Stock> stocks) {
            this(value, invested, step, stocks, Canvas.Paging.FIRST);
        }
    }

    /** Waren je Börsen-Seite (sechs Zeilen passen ohne Scrollen). */
    static final int STOCKS_PER_PAGE = 6;

    /** Quiz-Kategorie: Name, Icon, Stimmen, eigene Stimme, Klick. */
    public record Category(String name, KitData.Icon icon, int votes, boolean mine, Consumer<Player> vote) {}

    public record Quiz(String active, int questions, List<Category> categories) {}

    /** Wochen-Meta (v2.07): ein Item je Kandidat mit Stimmen, eigene Stimme, aktives Meta. */
    public record MetaItem(org.bukkit.Material item, String name, int votes, boolean mine, boolean active, Consumer<Player> vote) {}

    /** active/activeItem = Meta dieser Woche (null = keins), timeLeft = bis zur nächsten Wahl, back = zurück zum Menü. */
    public record Meta(String active, org.bukkit.Material activeItem, String timeLeft, List<MetaItem> items, Consumer<Player> back) {}

    private final KubyPlugins plugin;

    public ExtraScreens(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    // =================================================================================================================
    // XP-Shop
    // =================================================================================================================

    /** /xpshop: neuer XP-Shop mit Kategorien (XpShopScreen, v2.05). */
    public void xpShop(Player p) {
        plugin.xpShopScreen().open(p);
    }

    // =================================================================================================================
    // Investments
    // =================================================================================================================

    public void investments(Player p) {
        investments(p, 0);
    }

    public void investments(Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new InvestmentsMenu(plugin).open(p);
            return;
        }
        if (plugin.trading() != null) {
            new TradingScreen(plugin).open(p);
            return;
        }
        UUID id = p.getUniqueId();
        EconomyMarketService inv = plugin.investments();
        long step = plugin.getConfig().getLong("economy.invest-step", 1000);
        double value = 0;
        long invested = 0;
        List<Stock> list = new ArrayList<>();
        for (String sec : EconomyMarketService.DYNAMIC) {
            for (ShopService.Item it : plugin.shop().items(sec)) {
                double v = inv.valueOf(id, it.id());
                long cost = inv.costOf(id, it.id());
                value += v;
                invested += cost;
                String name = it.name() != null ? Canvas.clean(it.name()) : nice(it.material());
                list.add(new Stock(it.material(), name, inv.isActive(it.id()), inv.priceOf(it),
                        inv.sharePrice(it.id()), inv.sharesOf(id, it.id()), Math.round(v), Math.round(v - cost),
                        pl -> invest(pl, it, step, page), pl -> invest(pl, it, step * 10, page), pl -> {
                    String err = plugin.investments().sellShares(pl.getUniqueId(), it.id());
                    Msg.send(pl, err == null ? "<green>Anteile verkauft." : "<red>" + err);
                    Sfx.play(plugin, pl, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
                    investments(pl, page);
                }));
            }
        }
        UiDialog.show(p, investments(new Portfolio(Math.round(value), invested, step, list,
                new Canvas.Paging(page, pg -> pl -> investments(pl, pg)))), 330);
    }

    private void invest(Player p, ShopService.Item it, long amount, int page) {
        String err = plugin.investments().invest(p.getUniqueId(), it.id(), amount);
        Msg.send(p, err == null ? "<green>" + Msg.coins(amount) + "$ investiert." : "<red>" + err);
        Sfx.play(plugin, p, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
        investments(p, page);
    }

    static String nice(Material m) {
        String s = m.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String signed(long v) {
        return (v >= 0 ? "+" : "−") + Msg.coins(Math.abs(v)) + "$";
    }

    public static Canvas investments(Portfolio v) {
        Canvas c = new Canvas(W).heading("Investments", MINT);
        c.box(0, 0, W, 54, KitData.Box.TERMINAL);
        c.icon(10, 11, KitData.Icon.RAW_GOLD, true);
        c.headline(50, 12, "Börse", MINT);
        c.text(50, 36, "Anteile an Shop-Waren · Kurse schwanken", TEALDIM, false);
        long gain = v.value() - v.invested();
        c.textRight(378, 10, Msg.coins(v.value()) + "$", CREAM, true);
        c.textRight(378, 21, Canvas.caps("Depotwert"), TEALDIM, false);
        c.textRight(378, 36, signed(gain), gain >= 0 ? GREEN : RED, true);
        // Tabellenkopf
        int y = 60;
        c.text(30, y, Canvas.caps("Ware"), TEALDIM, false);
        c.textRight(176, y, Canvas.caps("Kurs"), TEALDIM, false);
        c.textRight(244, y, Canvas.caps("Wert"), TEALDIM, false);
        c.text(252, y, Canvas.caps("Kaufen · Verkaufen"), TEALDIM, false);
        y += 11;
        for (Stock s : Canvas.slice(v.stocks(), v.paging(), STOCKS_PER_PAGE)) {
            c.box(0, y, W, 30, s.active() ? KitData.Box.TERMINAL_ROW : KitData.Box.GRAY);
            c.item(7, y + 7, s.icon(), false, KitData.Icon.RAW_GOLD);
            int pw = c.textRight(176, y + 6, Canvas.num(s.price()) + "$", CREAM, false);
            c.text(30, y + 6, Canvas.fit(Canvas.lit(s.name()), true, Math.min(110, 176 - pw - 30 - 6)), s.active() ? CREAM : CHALKDIM, true);
            c.text(30, y + 17, Canvas.fit(String.format(Locale.GERMANY, "%.2f Anteile", s.mine()), false, 100), TEALDIM, false);
            c.textRight(176, y + 17, String.format(Locale.GERMANY, "%.2f", s.share()), TEALDIM, false);
            c.textRight(244, y + 6, Canvas.num(s.value()) + "$", CREAM, false);
            c.textRight(244, y + 17, signed(s.gain()), s.gain() >= 0 ? GREEN : RED, false);
            int bx = 252;
            String a = "+" + short_(v.step()), b = "+" + short_(v.step() * 10);
            int aw = Canvas.width(a, false) + 10, bw2 = Canvas.width(b, false) + 10;
            if (s.active()) {
                c.smallButton(bx, y + 7, aw, KitData.Small.GREEN, a, WHITE, false);
                c.action(bx, y + 7, aw, KitData.SMALL_H, s.small(), Msg.coins(v.step()) + "$ investieren");
                c.smallButton(bx + aw + 3, y + 7, bw2, KitData.Small.GREEN, b, WHITE, false);
                c.action(bx + aw + 3, y + 7, bw2, KitData.SMALL_H, s.big(), Msg.coins(v.step() * 10) + "$ investieren");
            } else {
                c.text(bx, y + 11, "gesperrt", CHALKDIM, false);
            }
            if (s.mine() > 0) {
                int sx = W - 8 - 30;
                c.smallButton(sx, y + 7, 30, KitData.Small.DARK, "alle", RED, false);
                c.action(sx, y + 7, 30, KitData.SMALL_H, s.sell(), "Alle Anteile verkaufen");
            }
            y += 30 + 2;
        }
        if (v.stocks().isEmpty()) c.text(4, y, "Gerade gibt es keine Waren mit Anteilen.", TEALDIM, false);
        else c.pager(y + 2, v.paging(), v.stocks().size(), STOCKS_PER_PAGE, CREAM, TEALDIM);
        return c;
    }

    /** 1.000 → 1k, 10.000 → 10k (kurz für Knöpfe). */
    static String short_(long v) {
        if (v >= 1_000_000 && v % 1_000_000 == 0) return v / 1_000_000 + "M";
        if (v >= 1000 && v % 1000 == 0) return v / 1000 + "k";
        return Msg.coins(v);
    }

    // =================================================================================================================
    // Duo-RTP
    // =================================================================================================================

    public void rtp(Player p) {
        if (!plugin.uiPack().active(p)) {
            new RtpQueueMenu(plugin).open(p);
            return;
        }
        boolean queued = plugin.rtpQueue().inQueue(p.getUniqueId());
        UiDialog.show(p, rtp(queued, pl -> {
            String err = plugin.rtpQueue().join(pl);
            if (err != null) Msg.send(pl, "<red>" + err);
            rtp(pl);
        }, pl -> {
            String err = plugin.rtpQueue().leave(pl.getUniqueId());
            Msg.send(pl, err == null ? "<gray>Aus der Warteschlange entfernt." : "<red>" + err);
            rtp(pl);
        }), 220);
    }

    public static Canvas rtp(boolean queued, Consumer<Player> join, Consumer<Player> leave) {
        Canvas c = new Canvas(W).heading("Duo-RTP", EMBER);
        c.box(0, 0, W, 54, KitData.Box.EMBER);
        c.icon(10, 11, KitData.Icon.FIRE_CHARGE, true);
        c.headline(50, 12, "Duo-RTP", EMBER);
        c.text(50, 36, "Zwei Spieler, ein Zufallsort, ein Kampf", ASH, false);
        int y = 60;
        c.box(0, y, W, 80, KitData.Box.EMBER_CARD);
        // Du gegen jemanden
        c.icon(70, y + 14, KitData.Icon.IRON_SWORD, true);
        c.title(W / 2 - Canvas.titleWidth("VS") / 2, y + 22, "VS", true, null);
        c.icon(W - 70 - 32, y + 14, KitData.Icon.IRON_SWORD, true);
        c.textCenter(86, y + 52, "Du", CREAM, true);
        c.textCenter(W - 86, y + 52, queued ? "wird gesucht …" : "?", queued ? EMBER : ASH, true);
        c.textCenter(W / 2, y + 66, queued ? "Du wartest. Sobald jemand beitritt, geht es los." : "Nicht in der Warteschlange.",
                queued ? GOLD : ASH, false);
        y += 80 + 8;
        int bw = (W - 3) / 2;
        c.button(0, y, bw, queued ? KitData.Button.DARK : KitData.Button.GREEN);
        if (queued) c.textCenter(bw / 2, y + 7, "Wartet …", ASH, true);
        else {
            c.textFlat(bw / 2 - Canvas.width("Beitreten", true) / 2, y + 7, "Beitreten", DARK, true);
            c.action(0, y, bw, 22, join, "In die Warteschlange");
        }
        c.button(bw + 3, y, bw, queued ? KitData.Button.RED : KitData.Button.DARK);
        c.text(bw + 3 + bw / 2 - Canvas.width("Verlassen", true) / 2, y + 7, "Verlassen", queued ? WHITE : ASH, true);
        if (queued) c.action(bw + 3, y, bw, 22, leave, "Warteschlange verlassen");
        return c;
    }

    // =================================================================================================================
    // Quiz-Abstimmung
    // =================================================================================================================

    static KitData.Icon quizIcon(String cat) {
        return switch (cat) {
            case "physik" -> KitData.Icon.PRISMARINE;
            case "mathe" -> KitData.Icon.MAP;
            case "deutsch" -> KitData.Icon.WRITABLE;
            case "geografie" -> KitData.Icon.COMPASS;
            case "chemie" -> KitData.Icon.EXPERIENCE;
            case "minecraft" -> KitData.Icon.GRASS_BLOCK;
            default -> KitData.Icon.ENDER_EYE;
        };
    }

    public void quiz(Player p) {
        if (!plugin.uiPack().active(p)) {
            new QuizVoteMenu(plugin).open(p);
            return;
        }
        QuizService q = plugin.quiz();
        Map<String, Integer> tally = q.tally();
        String mine = q.myVote(p.getUniqueId());
        List<Category> cats = new ArrayList<>();
        for (String cat : QuizService.CATEGORIES) {
            cats.add(new Category(cat, quizIcon(cat), tally.getOrDefault(cat, 0), cat.equals(mine), pl -> {
                String err = plugin.quiz().vote(pl.getUniqueId(), cat);
                Sfx.play(plugin, pl, err == null ? Sfx.Kind.PING : Sfx.Kind.ERROR);
                Msg.send(pl, err == null ? "<green>Stimme für " + cat + " gespeichert." : "<red>" + err);
                quiz(pl);
            }));
        }
        UiDialog.show(p, quiz(new Quiz(q.activeCategory(), q.questionCount(), cats)), 280);
    }

    public static Canvas quiz(Quiz v) {
        Canvas c = new Canvas(W).heading("Quiz-Abstimmung", CHALK);
        c.box(0, 0, W, 54, KitData.Box.CHALK);
        c.icon(10, 11, KitData.Icon.BOOK_PLAIN, true);
        c.headline(50, 12, "Quiz", CHALK);
        c.text(50, 36, "Welche Kategorie kommt nächste Woche?", CHALKDIM, false);
        int y = 60;
        c.text(4, y, Canvas.fit("Aktuell: " + (v.active() == null ? "alle Kategorien" : cap(v.active())) + " · " + v.questions()
                + " Fragen · Auswertung montags 00:05", false, W - 8), CHALK, false);
        y += 14;
        int total = 0;
        for (Category cat : v.categories()) total += cat.votes();
        for (Category cat : v.categories()) {
            c.box(0, y, W, 28, cat.mine() ? KitData.Box.GOLD : KitData.Box.CHALK);
            c.icon(7, y + 6, cat.icon(), false);
            c.text(30, y + 10, cap(cat.name()), cat.mine() ? GOLD : CHALK, true);
            double f = total == 0 ? 0 : cat.votes() / (double) total;
            c.bar(130, y + 10, 160, f, cat.mine() ? KitData.Fill.GOLD : KitData.Fill.GREEN);
            c.textRight(332, y + 10, cat.votes() + (cat.votes() == 1 ? " Stimme" : " Stimmen"), CHALKDIM, false);
            if (cat.mine()) c.textRight(382, y + 10, "✔ du", GREEN, true);
            else {
                c.smallButton(340, y + 6, 44, KitData.Small.DARK, "wählen", CHALK, false);
                c.action(0, y, W, 28, cat.vote(), "Für " + cap(cat.name()) + " stimmen");
            }
            y += 28 + 3;
        }
        return c;
    }

    // =================================================================================================================
    // Wochen-Meta (v2.07: eigenes Fenster statt Truhe)
    // =================================================================================================================

    public void meta(Player p) {
        if (!plugin.uiPack().active(p)) {
            new MetaMenu(plugin).open(p);
            return;
        }
        var w = plugin.weekly();
        Map<org.bukkit.Material, Integer> tally = w.tally();
        org.bukkit.Material mine = w.myVote(p.getUniqueId());
        org.bukkit.Material active = w.activeMeta();
        List<MetaItem> items = new ArrayList<>();
        for (org.bukkit.Material m : w.candidates()) {
            items.add(new MetaItem(m, prettyItem(m), tally.getOrDefault(m, 0), m == mine, m == active, pl -> {
                String err = plugin.weekly().vote(pl.getUniqueId(), m);
                Sfx.play(plugin, pl, err == null ? Sfx.Kind.PING : Sfx.Kind.ERROR);
                Msg.send(pl, err == null ? "<green>Stimme für " + prettyItem(m) + " gespeichert." : "<red>" + err);
                meta(pl);
            }));
        }
        UiDialog.show(p, meta(new Meta(active == null ? null : prettyItem(active), active, timeLeft(),
                items, pl -> new MainScreen(plugin).open(pl))), 300);
    }

    /** Zeit bis zur nächsten Wahl (Montag 00:05 Berliner Zeit), z. B. „3 T 4 Std“. */
    static String timeLeft() {
        java.time.ZonedDateTime now = java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Berlin"));
        java.time.ZonedDateTime next = now.with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY))
                .withHour(0).withMinute(5).withSecond(0).withNano(0);
        if (!next.isAfter(now)) next = next.plusWeeks(1);
        long min = java.time.Duration.between(now, next).toMinutes();
        long d = min / 1440, h = (min % 1440) / 60, m = min % 60;
        return d > 0 ? d + " T " + h + " Std" : h > 0 ? h + " Std " + m + " Min" : m + " Min";
    }

    static String prettyItem(org.bukkit.Material m) {
        String n = de.kuby.kubyplugins.ui.ItemNames.de(m);
        return n != null ? n : cap(m.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '));
    }

    static final TextColor WOOD_LIGHT = TextColor.color(0xF6E2B8), WOOD_DIM = TextColor.color(0xC9A57A),
            HARVEST = TextColor.color(0xF2C94C), INK = TextColor.color(0x4A3420), INK_DIM = TextColor.color(0x7A5E40);

    /**
     * Wochen-Meta als Markt-Wahltafel (neu 21.12.2026, Luca 14.12.: „das Meta menü sieht sehr Unpassend aus“): Holzbrett
     * oben mit Zurück, ein Papier-Aushang mit dem Meta dieser Woche und der Zeit bis zur nächsten Wahl, darunter das
     * Siegerpodest (die drei Items mit den meisten Stimmen, Platz 1 in der Mitte und höher) und die übrigen Kandidaten als
     * Holz-Kacheln in vier Spalten. Die eigene Stimme ist golden, ein Klick auf ein anderes Item stimmt um.
     */
    public static Canvas meta(Meta v) {
        Canvas c = new Canvas(W).heading("Wochen-Meta", HARVEST);
        // Kopf: Holzbrett
        c.box(0, 0, W, 50, KitData.Box.WOOD);
        c.icon(10, 9, KitData.Icon.HAY_BLOCK, true);
        c.headline(48, 10, "Wochen-Meta", WOOD_LIGHT);
        c.text(48, 33, "Die Wahl entscheidet: +25 % Verkaufspreis", WOOD_DIM, false);
        int bw = Canvas.width("‹ Zurück", true) + 14;
        c.smallButton(W - 10 - bw, 9, bw, KitData.Small.GOLD, "‹ Zurück", TextColor.color(0xF2DA90), true);
        if (v.back() != null) c.action(W - 10 - bw, 9, bw, KitData.SMALL_H, v.back(), "Zum Menü");
        c.textRight(W - 10, 33, "Neue Wahl in " + v.timeLeft(), WOOD_LIGHT, false);

        // Aushang: Meta dieser Woche und eigene Stimme
        int y = 54;
        MetaItem mine = null;
        int total = 0;
        for (MetaItem it : v.items()) {
            total += it.votes();
            if (it.mine()) mine = it;
        }
        c.box(0, y, W, 40, KitData.Box.PAPER);
        if (v.activeItem() != null) c.item(9, y + 6, v.activeItem(), true, KitData.Icon.WHEAT);
        else c.icon(9, y + 6, KitData.Icon.BARRIER, true);
        c.text(44, y + 7, Canvas.caps("Diese Woche im Meta"), INK_DIM, true);
        c.text(44, y + 21, Canvas.fit(v.active() == null ? "Noch keins, die erste Wahl läuft" : v.active() + "  ·  +25 %",
                true, 190), INK, true);
        c.textRight(W - 10, y + 7, Canvas.caps("Deine Stimme"), INK_DIM, true);
        c.textRight(W - 10, y + 21, Canvas.fit(mine == null ? "noch keine, klick ein Item" : mine.name(), true, 150),
                mine == null ? INK_DIM : INK, true);

        // Siegerpodest: die drei mit den meisten Stimmen (Platz 2 links, 1 Mitte, 3 rechts)
        List<MetaItem> sorted = new ArrayList<>(v.items());
        sorted.sort((x, z) -> Integer.compare(z.votes(), x.votes()));
        y += 44;
        int pw = (W - 8) / 3;
        int[] order = {1, 0, 2};
        int[] lift = {10, 0, 16};
        KitData.Box[] pods = {KitData.Box.QU_POD_SILVER, KitData.Box.QU_POD_GOLD, KitData.Box.QU_POD_BRONZE};
        String[] place = {"2.", "1.", "3."};
        for (int k = 0; k < 3; k++) {
            int idx = order[k];
            if (idx >= sorted.size()) continue;
            MetaItem it = sorted.get(idx);
            int x = k * (pw + 4), py = y + lift[k], ph = 58 - lift[k];
            c.box(x, py, pw, ph, it.mine() ? KitData.Box.GOLD : pods[k]);
            c.text(x + 7, py + 6, place[k], it.mine() ? GOLD : WHITE, true);
            c.item(x + pw / 2 - 8, py + 5, it.item(), false, KitData.Icon.PAPER);
            c.textCenter(x + pw / 2, py + 24, Canvas.fit(it.name(), true, pw - 12), WHITE, true);
            String votes = it.votes() + (it.votes() == 1 ? " Stimme" : " Stimmen");
            c.textCenter(x + pw / 2, py + ph - 13, it.mine() ? "✔ du · " + votes : votes, it.mine() ? GREEN : WOOD_LIGHT, it.mine());
            if (!it.mine()) c.action(x, py, pw, ph, it.vote(), "Für " + it.name() + " stimmen (" + votes + ")");
        }

        // Übrige Kandidaten: Holz-Kacheln in vier Spalten
        y += 62;
        int cols = 4, tw = (W - 3 * 4) / cols, n = 0;
        for (int i = 3; i < sorted.size() && i < 3 + 16; i++, n++) {
            MetaItem it = sorted.get(i);
            int x = (n % cols) * (tw + 4), ty = y + (n / cols) * 28;
            c.box(x, ty, tw, 26, it.mine() ? KitData.Box.GOLD : KitData.Box.WOOD_CARD);
            c.item(x + 5, ty + 5, it.item(), false, KitData.Icon.PAPER);
            c.text(x + 25, ty + 4, Canvas.fit(it.name(), false, tw - 29), it.mine() ? GOLD : WOOD_LIGHT, false);
            double f = total == 0 ? 0 : it.votes() / (double) total;
            c.barFlat(x + 25, ty + 15, tw - 46, f, it.mine() ? KitData.Fill.GOLD : KitData.Fill.GREEN);
            c.textRight(x + tw - 5, ty + 14, it.mine() ? "✔" : String.valueOf(it.votes()), it.mine() ? GREEN : WOOD_DIM, true);
            if (!it.mine()) c.action(x, ty, tw, 26, it.vote(), "Für " + it.name() + " stimmen (" + it.votes()
                    + (it.votes() == 1 ? " Stimme)" : " Stimmen)"));
        }
        if (v.items().isEmpty()) c.text(4, y, "Gerade gibt es keine Kandidaten.", WOOD_DIM, false);
        return c;
    }

    /** Selbsttest: Wochen-Meta mit 14 Kandidaten, langen Namen und eigener Stimme. */
    public static void metaSamples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        List<MetaItem> items = new ArrayList<>();
        org.bukkit.Material[] ms = {org.bukkit.Material.WHEAT, org.bukkit.Material.CARROT, org.bukkit.Material.POTATO, org.bukkit.Material.CACTUS,
                org.bukkit.Material.SUGAR_CANE, org.bukkit.Material.PUMPKIN, org.bukkit.Material.MELON_SLICE, org.bukkit.Material.BAMBOO,
                org.bukkit.Material.COCOA_BEANS, org.bukkit.Material.NETHER_WART, org.bukkit.Material.KELP, org.bukkit.Material.SWEET_BERRIES,
                org.bukkit.Material.CHORUS_FRUIT, org.bukkit.Material.GLOW_BERRIES};
        for (int i = 0; i < ms.length; i++) {
            items.add(new MetaItem(ms[i], i == 3 ? "W".repeat(40) : prettyItem(ms[i]), i * 37, i == 2, i == 5, p -> { }));
        }
        reg.accept("Wochen-Meta", () -> meta(new Meta("Kürbis", org.bukkit.Material.PUMPKIN, "3 T 4 Std", items, p -> { })));
        reg.accept("Wochen-Meta ohne", () -> meta(new Meta(null, null, "12 Min", items.subList(0, 3), null)));
        reg.accept("Wochen-Meta eins", () -> meta(new Meta(null, null, "6 T 23 Std", items.subList(0, 1), p -> { })));
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
