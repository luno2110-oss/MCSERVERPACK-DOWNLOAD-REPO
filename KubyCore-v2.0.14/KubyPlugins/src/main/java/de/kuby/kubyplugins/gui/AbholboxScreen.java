package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.AbholboxService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Abholbox (/abholbox) als eigenes Fenster (Wunsch Luca 14.12.: alte Truhen-Menüs bekommen eine eigene Oberfläche).
 * Farbwelt Paketlager in Karton-Braun: Kopf mit Belegung, darunter die Pakete als Kacheln (9 x 5, wie eine Truhenseite,
 * ein Klick holt den Stapel), unten Blättern, „Alles abholen“, „Alles verkaufen“ (zweiter Klick bestätigt) und neue
 * Seiten für XP oder Juwelen. Ohne Grafik-Pack bleibt die Truhe (AbholboxMenu).
 */
public final class AbholboxScreen {

    public static final int W = 390, HEIGHT = 262;
    static final int COLS = 9, ROWS = 5, PER = AbholboxService.PAGE;

    static final TextColor CARTON = TextColor.color(0xF3DDB0), CARTON_DIM = TextColor.color(0xC4A174),
            TAPE = TextColor.color(0xF6C35A), GREEN = TextColor.color(0x9BE38A), CYAN = TextColor.color(0x7FE6E0),
            JEWEL = TextColor.color(0x5FE3A0), GRAY = TextColor.color(0x9A8E80), WHITE = TextColor.color(0xF6F0E6);

    /** Ein Paket: Bild, Name, Anzahl, Klick holt es. */
    public record Parcel(Material item, String name, int amount, Consumer<Player> take) {}

    /**
     * page/pages = Seite, used/capacity = belegte Plätze, unlocked/maxPages = freigeschaltete Seiten, xpCost/jewelCost =
     * Preis der nächsten Seite, worth = Verkaufswert aller Pakete, armed = „Alles verkaufen“ wartet auf Bestätigung.
     */
    public record View(int page, int pages, List<Parcel> parcels, int used, int capacity, int unlocked, int maxPages,
                       long xpCost, long jewelCost, long worth, boolean armed) {}

    public interface Actions {
        IntFunction<Consumer<Player>> goTo();

        Consumer<Player> claimAll();

        Consumer<Player> sellAll();

        Consumer<Player> unlockXp();

        Consumer<Player> unlockJewels();

        Consumer<Player> back();
    }

    private AbholboxScreen() {
    }

    public static Canvas canvas(View v, Actions a) {
        Canvas c = new Canvas(W).heading("Abholbox", TAPE);
        // Kopf: Paketlager
        c.box(0, 0, W, 50, KitData.Box.QU_CARD_BROWN);
        c.icon(10, 9, KitData.Icon.CHEST_BLOCK, true);
        c.headline(48, 10, "Abholbox", CARTON);
        c.text(48, 33, "Käufe und Lieferungen warten hier auf dich", CARTON_DIM, false);
        int bw = Canvas.width("‹ Zurück", true) + 14;
        c.smallButton(W - 10 - bw, 9, bw, KitData.Small.GOLD, "‹ Zurück", TextColor.color(0xF2DA90), true);
        c.action(W - 10 - bw, 9, bw, KitData.SMALL_H, a.back(), "Zum Menü");
        c.textRight(W - 10, 33, List.of(Canvas.Span.bold(v.used() + "", v.used() > v.capacity() ? TAPE : CARTON),
                Canvas.Span.of(" / " + v.capacity() + " Plätze", CARTON_DIM)));

        // Pakete: 9 x 5 Kacheln
        int y = 54, tw = (W - (COLS - 1) * 2) / COLS, th = 28;
        if (v.parcels().isEmpty()) {
            c.box(0, y, W, ROWS * (th + 2) - 2, KitData.Box.QU_CARD_TAN);
            c.icon(W / 2 - 16, y + 40, KitData.Icon.CHEST_BLOCK, true);
            c.textCenter(W / 2, y + 80, "Leer", TextColor.color(0x5A3E22), true);
            c.textCenter(W / 2, y + 94, "Käufe, XP-Shop und Lieferungen landen hier", TextColor.color(0x7A5E40), false);
        }
        for (int i = 0; i < PER && !v.parcels().isEmpty(); i++) {
            int x = (i % COLS) * (tw + 2), ty = y + (i / COLS) * (th + 2);
            if (i < v.parcels().size()) {
                Parcel pc = v.parcels().get(i);
                c.box(x, ty, tw, th, KitData.Box.QU_CARD_TAN);
                c.item(x + (tw - 16) / 2, ty + 4, pc.item(), false, KitData.Icon.BUNDLE);
                if (pc.amount() > 1) c.textRight(x + tw - 3, ty + th - 11, String.valueOf(pc.amount()), WHITE, true);
                c.action(x, ty, tw, th, pc.take(), pc.amount() + "× " + pc.name() + " · Klick: abholen");
            } else {
                boolean locked = v.page() * PER + i >= v.capacity();
                c.box(x, ty, tw, th, locked ? KitData.Box.GRAY : KitData.Box.QU_CARD_BROWN);
            }
        }

        // Unten: Blättern, Abholen, Verkaufen, Seiten freischalten
        y += ROWS * (th + 2) + 4;
        c.box(0, y, W, 48, KitData.Box.QU_CARD_BROWN);
        c.text(10, y + 7, List.of(Canvas.Span.of("Seite ", CARTON_DIM), Canvas.Span.bold((v.page() + 1) + " / " + v.pages(), CARTON),
                Canvas.Span.of("  ·  freigeschaltet " + v.unlocked() + " / " + v.maxPages(), CARTON_DIM)), 250);
        if (v.pages() > 1) c.pagerCompact(W - 10, y + 4, v.page(), v.pages(), a.goTo(), CARTON);
        int by = y + 26, gap = 4;
        int w1 = 120;
        boolean any = !v.parcels().isEmpty() || v.used() > 0;
        if (any) {
            c.smallButton(10, by, w1, KitData.Small.GREEN, "Alles abholen", WHITE, true);
            c.action(10, by, w1, KitData.SMALL_H, a.claimAll(), "Packt alles ein, was in dein Inventar passt");
        } else {
            c.smallButton(10, by, w1, KitData.Small.GOLD_GRAY, "Alles abholen", GRAY, true);
            c.action(10, by, w1, KitData.SMALL_H, null, "Nichts abzuholen");
        }
        int w2 = 124;
        String sell = Canvas.fit(v.armed() ? "Wirklich? " + Msg.coins(v.worth()) + "$" : "Verkaufen · " + Msg.coins(v.worth()) + "$",
                true, w2 - 12);
        if (v.worth() > 0) {
            c.smallButton(10 + w1 + gap, by, w2, v.armed() ? KitData.Small.GOLD_ON : KitData.Small.GOLD, sell,
                    TextColor.color(0xF2DA90), true);
            c.action(10 + w1 + gap, by, w2, KitData.SMALL_H, a.sellAll(), v.armed() ? "Nochmal klicken: alles mit Wert verkaufen"
                    : "Verkauft alles mit Wert, Sonder-Items bleiben liegen (zweiter Klick bestätigt)");
        } else {
            c.smallButton(10 + w1 + gap, by, w2, KitData.Small.GOLD_GRAY, "Verkaufen", GRAY, true);
            c.action(10 + w1 + gap, by, w2, KitData.SMALL_H, null, "Nichts mit Verkaufswert");
        }
        if (v.unlocked() < v.maxPages()) {
            int rx = 10 + w1 + gap + w2 + gap, rest = W - 10 - rx, half = (rest - gap) / 2;
            String xp = "+XP", jw = Canvas.fit("+Juwelen", false, half - 10);
            c.smallButton(rx, by, half, KitData.Small.TECH, xp, CYAN, false);
            c.action(rx, by, half, KitData.SMALL_H, a.unlockXp(), "Seite " + (v.unlocked() + 1) + " für " + Msg.coins(v.xpCost())
                    + " XP (+" + PER + " Plätze, alle Modi)");
            c.smallButton(rx + half + gap, by, half, KitData.Small.VIOLET, jw, JEWEL, false);
            c.action(rx + half + gap, by, half, KitData.SMALL_H, a.unlockJewels(), "Seite " + (v.unlocked() + 1) + " für "
                    + Msg.coins(v.jewelCost()) + " Juwelen (+" + PER + " Plätze, alle Modi)");
        }
        return c;
    }

    /** Spieler, die „Verkaufen“ einmal angeklickt haben (zweiter Klick verkauft). */
    private static final Set<UUID> ARMED = ConcurrentHashMap.newKeySet();

    static String name(ItemStack it) {
        if (it.hasItemMeta() && it.getItemMeta().hasDisplayName()) {
            return PlainTextComponentSerializer.plainText().serialize(it.getItemMeta().displayName());
        }
        return ExtraScreens.prettyItem(it.getType());
    }

    /** Fenster öffnen; ohne Grafik-Pack die Truhe. */
    public static void open(KubyPlugins plugin, Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new AbholboxMenu(plugin, page).open(p);
            return;
        }
        var box = plugin.abholbox();
        UUID id = p.getUniqueId();
        List<ItemStack> items = box.items(id);
        int unlocked = box.unlockedPages(id);
        int pages = Math.max(1, Math.max(unlocked, (items.size() + PER - 1) / PER));
        int pg = Math.max(0, Math.min(page, pages - 1));
        List<Parcel> parcels = new ArrayList<>();
        for (int i = 0; i < PER; i++) {
            int idx = pg * PER + i;
            if (idx >= items.size()) break;
            ItemStack it = items.get(idx);
            parcels.add(new Parcel(it.getType(), name(it), it.getAmount(), pl -> {
                ItemStack got = plugin.abholbox().take(id, idx);
                if (got != null) {
                    for (ItemStack rest : pl.getInventory().addItem(got).values()) plugin.abholbox().add(id, rest);
                    Sfx.play(plugin, pl, Sfx.Kind.TRADE);
                }
                open(plugin, pl, pg);
            }));
        }
        long worth = items.isEmpty() ? 0 : plugin.sell().preview(id, items.toArray(new ItemStack[0]));
        boolean nextExists = unlocked < box.maxPages();
        View v = new View(pg, pages, parcels, items.size(), box.capacity(id), unlocked, box.maxPages(),
                nextExists ? box.cost(unlocked + 1, false) : 0, nextExists ? box.cost(unlocked + 1, true) : 0, worth,
                ARMED.contains(id));
        UiDialog.show(p, canvas(v, new Actions() {
            public IntFunction<Consumer<Player>> goTo() {
                return n -> pl -> open(plugin, pl, n);
            }

            public Consumer<Player> claimAll() {
                return pl -> {
                    AbholboxMenu.claim(plugin, pl);
                    open(plugin, pl, 0);
                };
            }

            public Consumer<Player> sellAll() {
                return pl -> {
                    if (ARMED.add(pl.getUniqueId())) {
                        Sfx.play(plugin, pl, Sfx.Kind.CLICK);
                    } else {
                        ARMED.remove(pl.getUniqueId());
                        AbholboxMenu.sellAll(plugin, pl);
                    }
                    open(plugin, pl, 0);
                };
            }

            public Consumer<Player> unlockXp() {
                return pl -> unlock(plugin, pl, false, pg);
            }

            public Consumer<Player> unlockJewels() {
                return pl -> unlock(plugin, pl, true, pg);
            }

            public Consumer<Player> back() {
                return pl -> {
                    ARMED.remove(pl.getUniqueId());
                    new MainScreen(plugin).open(pl);
                };
            }
        }), HEIGHT);
    }

    private static void unlock(KubyPlugins plugin, Player p, boolean jewels, int page) {
        String err = plugin.abholbox().unlock(p, jewels);
        Sfx.play(plugin, p, err == null ? Sfx.Kind.LEVEL_UP : Sfx.Kind.ERROR);
        Msg.send(p, err == null ? "<green>Neue Seite in deiner Abholbox freigeschaltet!" : "<red>" + err);
        open(plugin, p, page);
    }

    /** Selbsttest: leer, halb voll, voll mit Überlauf, letzte Seite freigeschaltet, riesige Zahlen. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Actions no = new Actions() {
            public IntFunction<Consumer<Player>> goTo() {
                return n -> p -> { };
            }

            public Consumer<Player> claimAll() {
                return p -> { };
            }

            public Consumer<Player> sellAll() {
                return p -> { };
            }

            public Consumer<Player> unlockXp() {
                return p -> { };
            }

            public Consumer<Player> unlockJewels() {
                return p -> { };
            }

            public Consumer<Player> back() {
                return p -> { };
            }
        };
        Material[] ms = {Material.DIAMOND, Material.OAK_LOG, Material.IRON_INGOT, Material.GOLDEN_APPLE, Material.ELYTRA,
                Material.COBBLESTONE, Material.EMERALD, Material.NETHERITE_SWORD, Material.WHEAT};
        List<Parcel> half = new ArrayList<>(), full = new ArrayList<>();
        for (int i = 0; i < 20; i++) half.add(new Parcel(ms[i % ms.length], "Paket " + i, 1 + (i * 7) % 64, p -> { }));
        for (int i = 0; i < PER; i++) full.add(new Parcel(ms[i % ms.length], i == 3 ? "W".repeat(60) : "Paket " + i, 64, p -> { }));
        reg.accept("Abholbox leer", () -> canvas(new View(0, 1, List.of(), 0, 45, 1, 5, 5000, 200, 0, false), no));
        reg.accept("Abholbox halb", () -> canvas(new View(0, 2, half, 20, 90, 2, 5, 12000, 400, 3480, false), no));
        reg.accept("Abholbox voll", () -> canvas(new View(1, 3, full, 130, 90, 2, 5, 12000, 400, 999_999_999, true), no));
        reg.accept("Abholbox alle Seiten", () -> canvas(new View(4, 5, half, 200, 225, 5, 5, 0, 0, 12, false), no));
    }
}
