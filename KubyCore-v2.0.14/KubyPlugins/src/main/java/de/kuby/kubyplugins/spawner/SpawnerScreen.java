package de.kuby.kubyplugins.spawner;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.spawner.SpawnerService.Quality;
import de.kuby.kubyplugins.spawner.SpawnerService.Spawner;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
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
 * Menüs der Spawner im Look der Skyblock-Generatoren (Lucas Lieblingsstil): ein Spawner (Lager, Erfahrung, Einsammeln,
 * Verkaufen, Upgrade, Veredeln), alle eigenen Spawner (/spawner) und der Spawner-Shop. Bilder: eigene Spawner-Käfige je
 * Tier (Sprites sp_&lt;tier&gt;[_qualität]), solange es die nicht im Pack gibt, der Mob-Generator-Käfig.
 */
public final class SpawnerScreen {

    static final int W = 390;
    static final TextColor STEEL = TextColor.color(0xC8D2E0), DIM = TextColor.color(0x8A96A8), GOLD = TextColor.color(0xF8D35A),
            GREEN = TextColor.color(0x7FE08A), XPC = TextColor.color(0xC8F870), JEWEL = TextColor.color(0x5FE3A0), RED = TextColor.color(0xF27A7A),
            PURPLE = TextColor.color(0xD69AF8);

    private SpawnerScreen() {
    }

    private static KubyPlugins core() {
        return KubyPlugins.get();
    }

    private static SpawnerService ss() {
        return core().spawners();
    }

    /** Spawner-Käfig des Tiers in der Farbe der Qualität; fehlt das Bild, der Mob-Generator-Käfig. */
    public static KitData.Sprite art(EntityType t, Quality q) {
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

    static TextColor color(Quality q) {
        return TextColor.fromHexString(q.color);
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
            case NORMAL -> "Läuft, wenn jemand in der Nähe ist · Premium: Veredeln";
            case SILBER -> "x1,5 Ertrag · Upgrades -20 % · Lager x1,5 · ohne Spieler 50 %";
            case GOLD -> "x2 Ertrag · Lager x2 · ohne Spieler 75 % · verkauft, wenn das Lager voll ist";
            case DIAMANT -> "x3 Ertrag · Lager x3 · läuft immer · Lager voll: verkauft, zahlt direkt aus";
        };
    }

    // =================================================================================================================
    // Ein Spawner
    // =================================================================================================================

    /** Ein Feld im Lager; take = Klick nimmt diese Item-Art ins Inventar (Luca 19.12.). */
    public record Stock(Material icon, String name, long count, Consumer<Player> take) {}

    public record View(KitData.Sprite art, String name, TextColor color, int stack, int level, int max, String rate, String owner,
                       double fill, String store, double xpFill, String xpStore, List<Stock> stock, String premium, long upgrade,
                       long refine, String refineTo, long value, Consumer<Player> collect, Consumer<Player> sell, Consumer<Player> xp,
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
        UiDialog.show(p, canvas(new View(art(s.type, s.quality), sv.name(s.type, s.quality), color(s.quality), s.stack, s.level, sv.maxLevel(), rate,
                s.owner == null ? "ohne Besitzer" : "gehört " + sv.ownerName(s), fill, store, xpDirect ? 1 : s.xp / Math.max(1, xpCap), xpStore, stock,
                premiumText(s.quality), sv.upgradePrice(s), next == null ? -1 : sv.jewels(next), next == null ? null : next.label, sv.storeValue(s),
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
                }))), 300);
    }

    public static Canvas canvas(View v) {
        Canvas c = new Canvas(W).heading("Spawner", v.color());
        c.box(0, 0, W, 54, KitData.Box.STEEL);
        c.sprite(10 + (32 - v.art().width) / 2, 11 + (32 - v.art().height) / 2, v.art());
        int ow = c.textRight(W - 8, 12, Canvas.fit(v.owner(), false, 130), DIM, false) + 8;
        c.text(50, 12, Canvas.fit(v.name() + (v.stack() > 1 ? " x" + v.stack() : ""), true, W - 58 - ow), v.color(), true);
        c.text(50, 24, Canvas.fit("Stufe " + v.level() + " / " + v.max() + " · " + v.stack() + (v.stack() == 1 ? " Spawner · " : " Spawner gestapelt · ")
                + v.rate(), false, W - 58), STEEL, false);
        c.text(50, 36, Canvas.fit(v.premium(), false, W - 58), DIM, false);
        int y = 60;
        c.box(0, y, W, 52, KitData.Box.STEEL_CARD);
        c.text(10, y + 6, Canvas.caps("Lager"), STEEL, true);
        boolean full = v.fill() >= 0.999;
        c.textRight(W - 10, y + 6, Canvas.fit(v.store(), false, W - 90), full ? RED : STEEL, false);
        c.bar(10, y + 17, W - 20, Math.max(0, Math.min(1, v.fill())), full ? KitData.Fill.GOLD : KitData.Fill.CYAN);
        c.text(10, y + 28, Canvas.caps("Erfahrung"), XPC, true);
        c.textRight(W - 10, y + 28, Canvas.fit(v.xpStore(), false, W - 110), STEEL, false);
        c.bar(10, y + 39, W - 20, Math.max(0, Math.min(1, v.xpFill())), KitData.Fill.GREEN);
        y += 52 + 6;
        int cw = (W - 8) / 3;
        for (int i = 0; i < v.stock().size(); i++) {
            Stock s = v.stock().get(i);
            int x = (i % 3) * (cw + 4), sy = y + (i / 3) * 22;
            c.box(x, sy, cw, 20, KitData.Box.STEEL_CARD);
            c.item(x + 3, sy + 2, s.icon(), false, KitData.Icon.PAPER);
            int nw = c.textRight(x + cw - 6, sy + 6, Canvas.num(s.count()), GOLD, true);
            c.text(x + 22, sy + 6, Canvas.fit(s.name(), false, cw - 28 - nw - 4), STEEL, false);
            c.action(x, sy, cw, 20, s.take(), "Nehmen: " + s.name() + " ins Inventar (so viel hineinpasst)");
        }
        if (v.stock().isEmpty()) {
            c.text(4, y + 2, "Noch keine Drops. Der Spawner läuft, wenn jemand in der Nähe ist.", DIM, false);
            y += 14;
        } else {
            y += ((v.stock().size() + 2) / 3) * 22 + 2;
        }
        int bw = (W - 8) / 3;
        c.smallButton(0, y, bw, KitData.Small.GREEN, "Einsammeln", STEEL, true);
        c.action(0, y, bw, KitData.SMALL_H, v.collect(), "Items ins Inventar (der Rest bleibt im Lager)");
        String sellLabel = v.value() > 0 ? "Verkaufen " + Canvas.num(v.value()) + " $" : "Verkaufen";
        c.smallButton(bw + 4, y, bw, KitData.Small.GOLD, Canvas.fit(sellLabel, true, bw - 10), GOLD, true);
        c.action(bw + 4, y, bw, KitData.SMALL_H, v.sell(), "Alle Items zum Ankaufspreis verkaufen");
        c.smallButton(2 * (bw + 4), y, bw, KitData.Small.DARK, "Erfahrung", XPC, true);
        c.action(2 * (bw + 4), y, bw, KitData.SMALL_H, v.xp(), "Erfahrung einsammeln (Level, repariert mit Reparatur)");
        y += KitData.SMALL_H + 4;
        int hw = (W - 4) / 2;
        String up = v.upgrade() < 0 ? "Höchste Stufe" : "Upgrade " + Canvas.num(v.upgrade()) + " $";
        c.smallButton(0, y, hw, v.upgrade() < 0 ? KitData.Small.DARK : KitData.Small.GOLD, up, v.upgrade() < 0 ? DIM : GOLD, true);
        if (v.upgrade() >= 0) c.action(0, y, hw, KitData.SMALL_H, v.doUpgrade(), "Nächste Stufe: schneller und größeres Lager (gilt für den ganzen Stapel)");
        if (v.refineTo() != null) {
            c.smallButton(hw + 4, y, hw, KitData.Small.DARK, Canvas.fit("Veredeln: " + v.refineTo() + " · " + Canvas.num(v.refine()) + " Juwelen", false, hw - 10),
                    JEWEL, false);
            c.action(hw + 4, y, hw, KitData.SMALL_H, v.doRefine(), "Nächste Qualität für den ganzen Stapel (Stufe und Lager bleiben)");
        } else {
            c.smallButton(hw + 4, y, hw, KitData.Small.DARK, "Beste Qualität", DIM, false);
        }
        y += KitData.SMALL_H + 4;
        int tw = (W - 8) / 3;
        // „Zurück“ am Anfang des Hover-Texts: ESC führt dann ebenfalls dorthin (Luca 19.12.: „mit ESC zurück gehen“)
        c.smallButton(0, y, tw, KitData.Small.DARK, "‹ Alle Spawner", STEEL, false);
        c.action(0, y, tw, KitData.SMALL_H, v.all(), "Zurück zu allen deinen Spawnern (/spawner)");
        c.smallButton(tw + 4, y, tw, KitData.Small.DARK, "Filter", STEEL, false);
        c.action(tw + 4, y, tw, KitData.SMALL_H, v.filter(), "Drops an- und ausschalten: ausgeschaltete kommen nicht ins Lager");
        c.smallButton(2 * (tw + 4), y, tw, v.hopper() ? KitData.Small.GREEN : KitData.Small.DARK, v.hopper() ? "Trichter: an" : "Trichter: aus",
                v.hopper() ? GREEN : DIM, false);
        c.action(2 * (tw + 4), y, tw, KitData.SMALL_H, v.toggleHopper(), "Ein Trichter direkt unter dem Spawner holt Items aus dem Lager (an/aus)");
        return c;
    }

    // =================================================================================================================
    // Filter
    // =================================================================================================================

    public record FilterItem(Material icon, String name, boolean on, Consumer<Player> toggle) {}

    public record FilterView(KitData.Sprite art, String name, TextColor color, List<FilterItem> items, boolean hopper, Consumer<Player> back) {}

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
        UiDialog.show(p, filter(new FilterView(art(s.type, s.quality), sv.name(s.type, s.quality), color(s.quality), items, s.hopper,
                run(pl -> open(pl, s)))), 300);
    }

    public static Canvas filter(FilterView v) {
        Canvas c = new Canvas(W).heading("Spawner-Filter", v.color());
        c.box(0, 0, W, 54, KitData.Box.STEEL);
        c.sprite(10 + (32 - v.art().width) / 2, 11 + (32 - v.art().height) / 2, v.art());
        c.text(50, 12, Canvas.fit(v.name(), true, W - 58 - 70), v.color(), true);
        c.text(50, 24, Canvas.fit("Ausgeschaltete Drops kommen nicht ins Lager.", false, W - 58 - 70), DIM, false);
        c.text(50, 36, Canvas.fit("Trichter " + (v.hopper() ? "an" : "aus") + " · umschalten im Spawner-Menü", false, W - 58 - 70), DIM, false);
        c.smallButton(W - 8 - 60, 30, 60, KitData.Small.DARK, "Zurück", STEEL, false);
        c.action(W - 8 - 60, 30, 60, KitData.SMALL_H, v.back(), "Zurück zum Spawner");
        int y = 60, cw = (W - 4) / 2, ch = 24;
        for (int i = 0; i < v.items().size(); i++) {
            FilterItem it = v.items().get(i);
            int x = (i % 2) * (cw + 4), iy = y + (i / 2) * (ch + 4);
            c.box(x, iy, cw, ch, KitData.Box.STEEL_CARD);
            c.item(x + 4, iy + 4, it.icon(), false, KitData.Icon.PAPER);
            int sw = c.textRight(x + cw - 8, iy + 8, it.on() ? "An" : "Aus", it.on() ? GREEN : RED, true);
            c.text(x + 24, iy + 8, Canvas.fit(it.name(), false, cw - 36 - sw), it.on() ? STEEL : DIM, false);
            c.action(x, iy, cw, ch, it.toggle(), it.name() + (it.on() ? " ausschalten" : " einschalten"));
        }
        if (v.items().isEmpty()) c.text(4, y + 4, "Dieser Spawner gibt nur Erfahrung, da gibt es nichts zu filtern.", DIM, false);
        return c;
    }

    // =================================================================================================================
    // Alle eigenen Spawner (/spawner)
    // =================================================================================================================

    public record Row(KitData.Sprite art, String name, TextColor color, int stack, int level, String store, double fill, String where,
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
            String store = Msg.coins(s.itemCount()) + " Items" + (s.money >= 1 ? " · " + Msg.coins((long) s.money) + " $" : "");
            double fill = s.itemCount() / (double) Math.max(1, cap);
            rows.add(new Row(art(s.type, s.quality), sv.name(s.type, s.quality), color(s.quality), s.stack, s.level, store, fill,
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
        UiDialog.show(p, overview(new OverviewView(rows, stacks, value, collectAll, sellAll, xpAll, run(SpawnerScreen::shop),
                new Canvas.Paging(page, pg -> pl -> {
                    PAGE.put(pl.getUniqueId(), pg);
                    overview(pl);
                }), slots, run(pl -> {
                    feedback(pl, sv.upgradeAll(pl));
                    overview(pl);
                }), run(pl -> new de.kuby.kubyplugins.gui.MainScreen(core()).open(pl)))), 300);
    }

    public static Canvas overview(OverviewView v) {
        Canvas c = new Canvas(W).heading("Spawner", STEEL);
        c.box(0, 0, W, 54, KitData.Box.STEEL);
        KitData.Sprite head = art(EntityType.ZOMBIE, Quality.NORMAL);
        c.sprite(10 + (32 - head.width) / 2, 11 + (32 - head.height) / 2, head);
        c.headline(50, 12, "Deine Spawner", STEEL);
        c.text(50, 26, Canvas.fit(v.slots(), false, W - 58 - 110), DIM, false);
        c.text(50, 38, List.of(Canvas.Span.bold(String.valueOf(v.stacks()), GREEN), Canvas.Span.of(" Spawner · Lager ", DIM),
                Canvas.Span.bold(Canvas.num(v.value()) + " $", GOLD)), W - 58);
        c.textRight(W - 8, 14, "Drops und Erfahrung", DIM, false);
        c.textRight(W - 8, 25, "landen im Spawner", DIM, false);
        int y = 58;
        int cw = (W - 4) / 2, ch = 40;
        int page = v.paging() == null ? 0 : v.paging().page(v.rows().size(), PER), first = page * PER;
        int onPage = Math.max(0, Math.min(PER, v.rows().size() - first));
        for (int j = 0; j < onPage; j++) {
            Row r = v.rows().get(first + j);
            int x = (j % 2) * (cw + 4), cy = y + (j / 2) * (ch + 4);
            c.box(x, cy, cw, ch, KitData.Box.STEEL_CARD);
            c.sprite(x + 4 + (32 - r.art().width) / 2, cy + 4 + (32 - r.art().height) / 2, r.art());
            c.text(x + 40, cy + 6, Canvas.fit(r.name() + (r.stack() > 1 ? " x" + r.stack() : ""), true, cw - 46), r.color(), true);
            c.text(x + 40, cy + 18, "Stufe " + r.level(), DIM, false);
            c.textRight(x + cw - 6, cy + 18, Canvas.fit(r.store(), true, cw - 100), GOLD, true);
            c.bar(x + 40, cy + 29, cw - 46, Math.max(0, Math.min(1, r.fill())), r.fill() >= 0.999 ? KitData.Fill.GOLD : KitData.Fill.CYAN);
            c.action(x, cy, cw, ch, r.open(), "Spawner öffnen · " + r.where());
        }
        y += ((onPage + 1) / 2) * (ch + 4);
        y += c.pager(y, v.paging(), v.rows().size(), PER, STEEL, DIM);
        if (v.rows().isEmpty()) {
            c.box(0, y, W, 44, KitData.Box.STEEL_CARD);
            c.text(10, y + 8, "Du hast noch keinen Spawner gesetzt.", STEEL, true);
            c.text(10, y + 22, "Kauf einen im Shop oder öffne die Spawner-Kiste am Spawn.", DIM, false);
            y += 48;
        }
        int tw = (W - 8) / 3;
        c.smallButton(0, y + 2, tw, KitData.Small.GREEN, "Alle einsammeln", STEEL, true);
        c.action(0, y + 2, tw, KitData.SMALL_H, v.collectAll(), "Items aller Lager ins Inventar");
        c.smallButton(tw + 4, y + 2, tw, KitData.Small.GOLD, "Alle verkaufen", GOLD, true);
        c.action(tw + 4, y + 2, tw, KitData.SMALL_H, v.sellAll(), "Items aller Lager zum Ankaufspreis verkaufen");
        c.smallButton(2 * (tw + 4), y + 2, tw, KitData.Small.DARK, "Alle Erfahrung", XPC, true);
        c.action(2 * (tw + 4), y + 2, tw, KitData.SMALL_H, v.xpAll(), "Erfahrung aller Spawner einsammeln");
        y += KitData.SMALL_H + 4;
        c.smallButton(0, y + 2, tw, KitData.Small.DARK, "‹ Menü", STEEL, false);
        c.action(0, y + 2, tw, KitData.SMALL_H, v.back(), "Zum Menü");
        c.smallButton(tw + 4, y + 2, tw, KitData.Small.GREEN, "Alle aufwerten", STEEL, true);
        c.action(tw + 4, y + 2, tw, KitData.SMALL_H, v.upgradeAll(), "Jeden Spawner um eine Stufe aufwerten, die günstigsten zuerst, so weit dein Geld reicht");
        c.smallButton(2 * (tw + 4), y + 2, tw, KitData.Small.GOLD, "Spawner-Shop ›", GOLD, true);
        c.action(2 * (tw + 4), y + 2, tw, KitData.SMALL_H, v.shop(), "Neue Spawner kaufen");
        return c;
    }

    // =================================================================================================================
    // Shop
    // =================================================================================================================

    public record Offer(KitData.Sprite art, String name, String desc, long price, boolean ok, Consumer<Player> buy) {}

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
            List<String> names = new ArrayList<>();
            for (SpawnerMobs.Drop d : m.drops()) if (names.size() < 3) names.add(de.kuby.kubyplugins.ui.ItemNames.de(d.item()));
            String desc = names.isEmpty() ? "nur Erfahrung" : String.join(", ", names);
            offers.add(new Offer(art(m.type(), Quality.NORMAL), m.name() + "-Spawner", desc, m.price(), coins >= m.price(), run(pl -> {
                feedback(pl, sv.buy(pl, m.type(), 1));
                shop(pl);
            })));
        }
        int page = SHOP_PAGE.getOrDefault(p.getUniqueId(), 0);
        UiDialog.show(p, shop(new ShopView(offers, coins, run(SpawnerScreen::overview), new Canvas.Paging(page, pg -> pl -> {
            SHOP_PAGE.put(pl.getUniqueId(), pg);
            shop(pl);
        }))), 300);
    }

    public static Canvas shop(ShopView v) {
        Canvas c = new Canvas(W).heading("Spawner-Shop", GOLD);
        c.box(0, 0, W, 54, KitData.Box.STEEL);
        KitData.Sprite head = art(EntityType.BLAZE, Quality.GOLD);
        c.sprite(10 + (32 - head.width) / 2, 11 + (32 - head.height) / 2, head);
        c.headline(50, 12, "Spawner-Shop", GOLD);
        c.text(50, 36, List.of(Canvas.Span.bold("1 ", GOLD), Canvas.Span.of("Kaufen  ", DIM), Canvas.Span.bold("2 ", GOLD),
                Canvas.Span.of("Setzen  ", DIM), Canvas.Span.bold("3 ", GOLD), Canvas.Span.of("Stapeln und einsammeln", DIM)));
        c.textRight(W - 8, 12, Canvas.num(v.coins()) + " $", GOLD, true);
        c.smallButton(W - 8 - 60, 30, 60, KitData.Small.DARK, "Zurück", STEEL, false);
        c.action(W - 8 - 60, 30, 60, KitData.SMALL_H, v.back(), "Zurück zu deinen Spawnern");
        int y = 58, cw = (W - 4) / 2, ch = 44;
        int page = v.paging() == null ? 0 : v.paging().page(v.offers().size(), SHOP_PER), first = page * SHOP_PER;
        int onPage = Math.max(0, Math.min(SHOP_PER, v.offers().size() - first));
        for (int i = 0; i < onPage; i++) {
            Offer o = v.offers().get(first + i);
            int x = (i % 2) * (cw + 4), oy = y + (i / 2) * (ch + 3);
            c.box(x, oy, cw, ch, KitData.Box.STEEL_CARD);
            c.sprite(x + 6 + (32 - o.art().width) / 2, oy + 6 + (32 - o.art().height) / 2, o.art());
            c.text(x + 44, oy + 5, Canvas.fit(o.name(), true, cw - 50), STEEL, true);
            c.text(x + 44, oy + 16, Canvas.fit(o.desc(), false, cw - 50), DIM, false);
            c.text(x + 44, oy + 30, Canvas.fit(Canvas.num(o.price()) + " $", true, cw - 116), o.ok() ? GOLD : RED, true);
            c.smallButton(x + cw - 6 - 60, oy + ch - 19, 60, o.ok() ? KitData.Small.GOLD : KitData.Small.DARK, "Kaufen", o.ok() ? GOLD : DIM, true);
            c.action(x, oy, cw, ch, o.ok() ? o.buy() : null, o.name() + " · Drops: " + o.desc() + (o.ok() ? " · kaufen" : " · dir fehlt noch Geld"));
        }
        y += ((onPage + 1) / 2) * (ch + 3);
        c.pager(y + 2, v.paging(), v.offers().size(), SHOP_PER, STEEL, DIM);
        return c;
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        String w = "W".repeat(40);
        List<Stock> stock = new ArrayList<>();
        for (int i = 0; i < 9; i++) stock.add(new Stock(Material.ROTTEN_FLESH, w, 999_999_999L, no));
        reg.accept("Spawner", () -> canvas(new View(art(EntityType.ZOMBIE, Quality.DIAMANT), w, GOLD, 64, 10, 10, w, w, 1, w, 1, w, stock, w + w,
                999_999_999L, 999_999L, "Diamant", 999_999_999L, no, no, no, no, no, no, true, no, no)));
        reg.accept("Spawner leer", () -> canvas(new View(art(EntityType.PIG, Quality.NORMAL), "Schwein-Spawner", STEEL, 1, 1, 10, "6 Mobs/Min",
                "ohne Besitzer", 0, "0 / 128 Items", 0, "0 / 384", List.of(), premiumText(Quality.NORMAL), -1, -1, null, 0, no, no, no, no, null, no,
                false, no, no)));
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < 20; i++) rows.add(new Row(art(EntityType.SKELETON, Quality.values()[i % 4]), w, GOLD, 64, 10, "999.999.999 Items", 0.5, w, no));
        reg.accept("Spawner Übersicht", () -> overview(new OverviewView(rows, 9999, 999_999_999_999L, no, no, no, no, Canvas.Paging.sample(1),
                "Plätze 99/99 · veredelt 99/99", no, no)));
        reg.accept("Spawner Übersicht leer", () -> overview(new OverviewView(List.of(), 0, 0, no, no, no, no, Canvas.Paging.FIRST,
                "Plätze 0/7 · veredelt 0/3", no, no)));
        List<FilterItem> fi = new ArrayList<>();
        for (int i = 0; i < 6; i++) fi.add(new FilterItem(Material.ROTTEN_FLESH, w, i % 2 == 0, no));
        reg.accept("Spawner-Filter", () -> filter(new FilterView(art(EntityType.ZOMBIE, Quality.GOLD), w, GOLD, fi, true, no)));
        reg.accept("Spawner-Filter leer", () -> filter(new FilterView(art(EntityType.BLAZE, Quality.NORMAL), "Lohe-Spawner", STEEL, List.of(), false, no)));
        List<Offer> offers = new ArrayList<>();
        for (int i = 0; i < 26; i++) offers.add(new Offer(art(EntityType.BLAZE, Quality.NORMAL), w, w + w, 999_999_999L, i % 2 == 0, no));
        reg.accept("Spawner-Shop", () -> shop(new ShopView(offers, 999_999_999_999L, no, Canvas.Paging.sample(2))));
    }
}
