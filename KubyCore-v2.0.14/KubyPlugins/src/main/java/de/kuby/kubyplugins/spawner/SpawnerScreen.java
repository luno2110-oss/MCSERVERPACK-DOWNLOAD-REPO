package de.kuby.kubyplugins.spawner;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.spawner.SpawnerService.Quality;
import de.kuby.kubyplugins.spawner.SpawnerService.Spawner;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Menüs der Spawner: ein Spawner (Lager, Erfahrung, Einsammeln, Verkaufen, Upgrade, Veredeln), Drop-Filter, alle eigenen
 * Spawner (/spawner) und der Spawner-Shop. Hier Daten und Klicks, gezeichnet wird in {@link SpawnerPanel} (UI 2.0).
 */
public final class SpawnerScreen {

    private SpawnerScreen() {
    }

    private static KubyPlugins core() {
        return KubyPlugins.get();
    }

    private static SpawnerService ss() {
        return core().spawners();
    }

    /** Altes Käfig-Bild für Tiere ohne Bild in der UI 2.0; fehlt auch das, der Mob-Generator-Käfig. */
    static KitData.Sprite art(EntityType t, Quality q) {
        String suffix = q == null || q == Quality.NORMAL ? "" : "_" + q.name();
        if (t != null) {
            try {
                return KitData.Sprite.valueOf("SP_" + t.name() + suffix);
            } catch (IllegalArgumentException ignored) {
                // noch kein eigenes Bild
            }
        }
        try {
            return KitData.Sprite.valueOf("GN_MOB" + suffix);
        } catch (IllegalArgumentException e) {
            return KitData.Sprite.GN_MOB;
        }
    }

    private static Consumer<Player> run(Consumer<Player> c) {
        return p -> {
            UiDialog.close(p);
            c.accept(p);
        };
    }

    private static void feedback(Player p, String err) {
        Sfx.play(core(), p, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
        if (err != null) Msg.send(p, "<red>" + err);
    }

    private static String premiumText(Quality q) {
        return switch (q) {
            case NORMAL -> "Der Spawner läuft, wenn jemand in der Nähe ist.";
            case SILBER -> "×1,5 Ertrag · Upgrades -20 % · Lager ×1,5 · ohne Spieler 50 %";
            case GOLD -> "×2 Ertrag · Lager ×2 · ohne Spieler 75 % · verkauft, wenn das Lager voll ist";
            case DIAMANT -> "×3 Ertrag · Lager ×3 · läuft immer · Lager voll: verkauft, zahlt direkt aus";
        };
    }

    // =================================================================================================================
    // Ein Spawner
    // =================================================================================================================

    /** Ein Feld im Lager; take = Klick nimmt diese Item-Art ins Inventar (Luca 19.12.). */
    public record Stock(Material icon, String name, long count, Consumer<Player> take) {}

    /** name: Tier ohne „-Spawner“; owner null: ohne Besitzer; refineTo null: beste Qualität. */
    public record View(EntityType type, Quality quality, String name, int stack, int level, int max, String rate, String owner,
                       double fill, String store, double xpFill, String xpStore, List<Stock> stock, String premium, long upgrade,
                       long refine, Quality refineTo, long value, Consumer<Player> collect, Consumer<Player> sell, Consumer<Player> xp,
                       Consumer<Player> doUpgrade, Consumer<Player> doRefine, Consumer<Player> all, boolean hopper,
                       Consumer<Player> filter, Consumer<Player> toggleHopper) {}

    public static void open(Player p, Spawner s) {
        SpawnerService sv = ss();
        String err = sv.guard(p, s);
        if (err != null) {
            feedback(p, err);
            return;
        }
        sv.produce(s, System.currentTimeMillis());
        sv.updateDisplay(s);
        long cap = sv.capacity(s), xpCap = sv.xpCapacity(s);
        String store;
        double fill;
        fill = s.itemCount() / (double) Math.max(1, cap);
        store = Msg.coins(s.itemCount()) + " / " + Msg.coins(cap) + " Items" + (s.money >= 1 ? " · " + Msg.coins((long) s.money) + " $" : "");
        boolean xpDirect = s.quality.autoCollect;
        String xpStore = xpDirect ? "Geht direkt an den Besitzer (online)" : Msg.coins((long) s.xp) + " / " + Msg.coins(xpCap);
        List<Stock> stock = new ArrayList<>();
        s.items.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(9)
                .forEach(e -> {
                    Material m = e.getKey();
                    stock.add(new Stock(m, de.kuby.kubyplugins.ui.ItemNames.de(m), e.getValue(), run(pl -> {
                        feedback(pl, sv.take(pl, s, m));
                        open(pl, s);
                    })));
                });
        Quality next = s.quality.next();
        String rate = SpawnerService.fmt(Math.round(sv.mobsPerMinute(s) * 10) / 10.0) + " Mobs/Min";
        View v = new View(s.type, s.quality, sv.mobs().of(s.type).name(), s.stack, s.level, sv.maxLevel(), rate,
                s.owner == null ? null : sv.ownerName(s), fill, store, xpDirect ? 1 : s.xp / Math.max(1, xpCap), xpStore, stock,
                premiumText(s.quality), sv.upgradePrice(s), next == null ? -1 : sv.jewels(next), next, sv.storeValue(s),
                run(pl -> {
                    feedback(pl, sv.collect(pl, s));
                    open(pl, s);
                }),
                run(pl -> {
                    feedback(pl, sv.sell(pl, s));
                    open(pl, s);
                }),
                run(pl -> {
                    String e2 = sv.takeXp(pl, s);
                    if (e2 != null) feedback(pl, e2);
                    open(pl, s);
                }),
                run(pl -> {
                    feedback(pl, sv.upgrade(pl, s));
                    open(pl, s);
                }),
                next == null ? null : run(pl -> {
                    feedback(pl, sv.refine(pl, s));
                    open(pl, s);
                }),
                run(SpawnerScreen::overview), s.hopper, run(pl -> filter(pl, s)),
                run(pl -> {
                    feedback(pl, sv.toggleHopper(pl, s));
                    open(pl, s);
                }));
        UiDialog.show(p, I18n.as(p, () -> SpawnerPanel.detail(v)), 288);
    }

    // =================================================================================================================
    // Filter
    // =================================================================================================================

    public record FilterItem(Material icon, String name, boolean on, Consumer<Player> toggle) {}

    public record FilterView(EntityType type, Quality quality, String name, List<FilterItem> items, boolean hopper, Consumer<Player> back,
                             Canvas.Paging paging) {}

    private static final Map<UUID, Integer> FILTER_PAGE = new ConcurrentHashMap<>();

    public static void filter(Player p, Spawner s) {
        SpawnerService sv = ss();
        String err = sv.guard(p, s);
        if (err != null) {
            feedback(p, err);
            return;
        }
        List<FilterItem> items = new ArrayList<>();
        for (SpawnerMobs.Drop d : sv.mobs().of(s.type).drops()) {
            Material m = d.item();
            if (items.stream().anyMatch(i -> i.icon() == m)) continue;
            items.add(new FilterItem(m, de.kuby.kubyplugins.ui.ItemNames.de(m), !s.blocked.contains(m), run(pl -> {
                feedback(pl, sv.toggleFilter(pl, s, m));
                filter(pl, s);
            })));
        }
        FilterView v = new FilterView(s.type, s.quality, sv.mobs().of(s.type).name(), items, s.hopper, run(pl -> open(pl, s)),
                new Canvas.Paging(FILTER_PAGE.getOrDefault(p.getUniqueId(), 0), pg -> pl -> {
                    FILTER_PAGE.put(pl.getUniqueId(), pg);
                    filter(pl, s);
                }));
        UiDialog.show(p, I18n.as(p, () -> SpawnerPanel.filter(v)), 288);
    }

    // =================================================================================================================
    // Alle eigenen Spawner (/spawner)
    // =================================================================================================================

    /** items: Stück im Lager, money: schon verkauftes Geld im Spawner. */
    public record Row(EntityType type, Quality quality, String name, int stack, int level, long items, long money, double fill, String where,
                      Consumer<Player> open) {}

    public record OverviewView(List<Row> rows, int stacks, long value, Consumer<Player> collectAll, Consumer<Player> sellAll,
                               Consumer<Player> xpAll, Consumer<Player> shop, Canvas.Paging paging, String slots,
                               Consumer<Player> upgradeAll, Consumer<Player> back) {}

    private static final Map<UUID, Integer> PAGE = new ConcurrentHashMap<>();
    static final int PER = 6;

    public static void overview(Player p) {
        SpawnerService sv = ss();
        if (!sv.inMode(p)) {
            feedback(p, "Spawner gibt es nur im SMP.");
            return;
        }
        long now = System.currentTimeMillis();
        List<Spawner> mine = sv.ownedBy(p);
        List<Row> rows = new ArrayList<>();
        int stacks = 0;
        long value = 0;
        for (Spawner s : mine) {
            sv.produce(s, now);
            stacks += s.stack;
            value += sv.storeValue(s);
            long cap = sv.capacity(s);
            double fill = s.itemCount() / (double) Math.max(1, cap);
            rows.add(new Row(s.type, s.quality, sv.mobs().of(s.type).name(), s.stack, s.level, s.itemCount(), (long) s.money, fill,
                    s.world + " " + s.x + " " + s.y + " " + s.z, run(pl -> open(pl, s))));
        }
        Consumer<Player> collectAll = run(pl -> {
            boolean got = false;
            for (Spawner s : sv.ownedBy(pl)) got |= sv.collect(pl, s) == null;
            Sfx.play(core(), pl, got ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
            if (!got) Msg.send(pl, "<gray>Alle Lager sind leer (oder dein Inventar ist voll).");
            overview(pl);
        });
        Consumer<Player> sellAll = run(pl -> {
            boolean sold = false;
            for (Spawner s : sv.ownedBy(pl)) sold |= sv.sell(pl, s) == null;
            Sfx.play(core(), pl, sold ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
            if (!sold) Msg.send(pl, "<gray>Es gibt nichts zu verkaufen.");
            overview(pl);
        });
        Consumer<Player> xpAll = run(pl -> {
            boolean got = false;
            for (Spawner s : sv.ownedBy(pl)) got |= sv.takeXp(pl, s) == null;
            if (!got) feedback(pl, "Es ist noch keine Erfahrung da.");
            overview(pl);
        });
        int page = PAGE.getOrDefault(p.getUniqueId(), 0);
        int[] lim = sv.limits(p), used = sv.used(p.getUniqueId());
        String slots = p.hasPermission("kuby.admin") ? "Plätze unbegrenzt (Admin)"
                : "Plätze " + used[0] + "/" + lim[0] + " · veredelt " + used[1] + "/" + lim[1];
        OverviewView v = new OverviewView(rows, stacks, value, collectAll, sellAll, xpAll, run(SpawnerScreen::shop),
                new Canvas.Paging(page, pg -> pl -> {
                    PAGE.put(pl.getUniqueId(), pg);
                    overview(pl);
                }), slots, run(pl -> {
                    feedback(pl, sv.upgradeAll(pl));
                    overview(pl);
                }), run(pl -> new de.kuby.kubyplugins.gui.MainScreen(core()).open(pl)));
        UiDialog.show(p, I18n.as(p, () -> SpawnerPanel.overview(v)), 288);
    }

    // =================================================================================================================
    // Shop
    // =================================================================================================================

    /** name: Tier ohne „-Spawner“; drops: höchstens drei (count und take ungenutzt). */
    public record Offer(EntityType type, String name, List<Stock> drops, long price, boolean ok, Consumer<Player> buy) {}

    public record ShopView(List<Offer> offers, long coins, Consumer<Player> back, Canvas.Paging paging) {}

    private static final Map<UUID, Integer> SHOP_PAGE = new ConcurrentHashMap<>();
    static final int SHOP_PER = 8;

    public static void shop(Player p) {
        SpawnerService sv = ss();
        if (!sv.inMode(p)) {
            feedback(p, "Spawner gibt es nur im SMP.");
            return;
        }
        long coins = core().economy().balance(p.getUniqueId());
        List<Offer> offers = new ArrayList<>();
        for (SpawnerMobs.Mob m : sv.mobs().shop()) {
            List<Stock> drops = new ArrayList<>();
            for (SpawnerMobs.Drop d : m.drops())
                if (drops.size() < 3) drops.add(new Stock(d.item(), de.kuby.kubyplugins.ui.ItemNames.de(d.item()), 0, null));
            offers.add(new Offer(m.type(), m.name(), drops, m.price(), coins >= m.price(), run(pl -> {
                feedback(pl, sv.buy(pl, m.type(), 1));
                shop(pl);
            })));
        }
        int page = SHOP_PAGE.getOrDefault(p.getUniqueId(), 0);
        ShopView v = new ShopView(offers, coins, run(SpawnerScreen::overview), new Canvas.Paging(page, pg -> pl -> {
            SHOP_PAGE.put(pl.getUniqueId(), pg);
            shop(pl);
        }));
        UiDialog.show(p, I18n.as(p, () -> SpawnerPanel.shop(v)), 288);
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        String w = "W".repeat(40);
        List<Stock> stock = new ArrayList<>();
        for (int i = 0; i < 9; i++) stock.add(new Stock(Material.ROTTEN_FLESH, w, 999_999_999L, no));
        reg.accept("Spawner", () -> SpawnerPanel.detail(new View(EntityType.ZOMBIE, Quality.DIAMANT, w, 64, 10, 10, w, w, 1, w, 1, w, stock, w + w,
                999_999_999L, 999_999L, Quality.DIAMANT, 999_999_999L, no, no, no, no, no, no, true, no, no)));
        reg.accept("Spawner leer", () -> SpawnerPanel.detail(new View(EntityType.PIG, Quality.NORMAL, "Schwein", 1, 1, 10, "6 Mobs/Min",
                null, 0, "0 / 128 Items", 0, "0 / 384", List.of(), premiumText(Quality.NORMAL), -1, -1, null, 0, no, no, no, no, null, no,
                false, no, no)));
        for (int n : new int[]{1, 4, 6})
            reg.accept("Spawner " + n + " Drops", () -> SpawnerPanel.detail(new View(EntityType.WITCH, Quality.GOLD, "Hexe", 12, 5, 10, "165,1 Mobs/Min",
                    "Spieler", 0.7, "8.450 / 12.288 Items · 1.250 $", 0.3, "13.045 / 36.864", stock.subList(0, n), premiumText(Quality.GOLD), 150_000, 1000,
                    Quality.DIAMANT, 26_480, no, no, no, no, no, no, false, no, no)));
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < 20; i++) rows.add(new Row(EntityType.SKELETON, Quality.values()[i % 4], w, 64, 10, 999_999_999L, 999_999_999L, i / 19.0, w, no));
        reg.accept("Spawner Übersicht", () -> SpawnerPanel.overview(new OverviewView(rows, 9999, 999_999_999_999L, no, no, no, no, Canvas.Paging.sample(1),
                "Plätze 99/99 · veredelt 99/99", no, no)));
        reg.accept("Spawner Übersicht leer", () -> SpawnerPanel.overview(new OverviewView(List.of(), 0, 0, no, no, no, no, Canvas.Paging.FIRST,
                "Plätze 0/7 · veredelt 0/3", no, no)));
        // ohne eigenes Bild: Tier und Drop nur über die config möglich
        reg.accept("Spawner Übersicht fremd", () -> SpawnerPanel.overview(new OverviewView(List.of(new Row(EntityType.PANDA, Quality.GOLD, "Panda", 2, 3, 12, 0,
                1, "smp 1 2 3", no)), 2, 5, no, no, no, no, Canvas.Paging.FIRST, "Plätze 1/7 · veredelt 0/3", no, no)));
        for (int n : new int[]{2, 6, 8, 10, 14}) {
            List<FilterItem> fi = new ArrayList<>();
            for (int i = 0; i < n; i++) fi.add(new FilterItem(i % 3 == 2 ? Material.BAMBOO : Material.ROTTEN_FLESH, w, i % 2 == 0, no));
            reg.accept("Spawner-Filter " + n, () -> SpawnerPanel.filter(new FilterView(EntityType.ZOMBIE, Quality.GOLD, w, fi, true, no, Canvas.Paging.sample(1))));
        }
        reg.accept("Spawner-Filter leer", () -> SpawnerPanel.filter(new FilterView(EntityType.SILVERFISH, Quality.NORMAL, "Silberfischchen", List.of(), false, no,
                Canvas.Paging.FIRST)));
        List<Offer> offers = new ArrayList<>();
        for (int i = 0; i < 26; i++) offers.add(new Offer(EntityType.BLAZE, w, i % 3 == 0 ? List.of() : stock.subList(0, 3), 999_999_999L, i % 2 == 0, no));
        reg.accept("Spawner-Shop", () -> SpawnerPanel.shop(new ShopView(offers, 999_999_999_999L, no, Canvas.Paging.sample(2))));
        reg.accept("Spawner-Shop leer", () -> SpawnerPanel.shop(new ShopView(List.of(), 0, no, Canvas.Paging.FIRST)));
    }
}
