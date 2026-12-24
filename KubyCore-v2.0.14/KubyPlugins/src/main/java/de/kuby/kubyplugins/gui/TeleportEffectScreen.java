package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.CosmeticService;
import de.kuby.kubyplugins.service.TeleportEffectService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Teleport-Effekte als eigenes Fenster (Luca 21.12.2026). Farbwelt Sternennacht in Indigo: jede Zeile zeigt den Effekt,
 * seine Form („Doppel-Helix“, „Seelen-Sog“ …) mit einem Satz dazu, Seltenheit und Preis; „Vorschau“ schließt das Fenster,
 * spielt die ganze Wartezeit mit Klacken, Partikeln und Abschluss-Explosion am Spieler ab und öffnet es danach wieder.
 * Kaufen und Anlegen laufen wie im Kosmetik-Fenster (zweiter Klick kauft). Ohne Grafik-Pack die Truhe.
 */
public final class TeleportEffectScreen {

    public static final int W = 390, HEIGHT = 290, PER_PAGE = 6;

    static final TextColor STAR = TextColor.color(0xE8E2FF), DIM = TextColor.color(0x9C94C8), GOLD = TextColor.color(0xF4D46A),
            GREEN = TextColor.color(0x8FE6A0), VIOLET = TextColor.color(0xC9A6FF), GRAY = TextColor.color(0x8E8A9E);

    /** Eine Zeile: Effekt, Form, Seltenheit, Zustand und Klicks. */
    public record Row(String name, KitData.Icon icon, String rarity, TextColor rarityColor, String shape, String description,
                      CosmeticsScreen.State state, String status, Consumer<Player> click, Consumer<Player> preview) {}

    public record View(String active, List<Row> rows, Canvas.Paging paging, Consumer<Player> back) {}

    private TeleportEffectScreen() {
    }

    public static Canvas canvas(View v) {
        Canvas c = new Canvas(W).heading("Teleport-Effekte", VIOLET);
        c.box(0, 0, W, 50, KitData.Box.INDIGO);
        c.icon(10, 9, KitData.Icon.ENDER_PEARL, true);
        c.headline(48, 10, "Teleport-Effekte", STAR);
        c.text(48, 33, Canvas.fit("Aktiv: " + (v.active() == null ? "Standard (steigender Ring)" : v.active()), false, 230), DIM, false);
        int bw = Canvas.width("‹ Zurück", true) + 14;
        c.smallButton(W - 10 - bw, 9, bw, KitData.Small.VIOLET, "‹ Zurück", STAR, true);
        if (v.back() != null) c.action(W - 10 - bw, 9, bw, KitData.SMALL_H, v.back(), "Zur Kosmetik");
        c.textRight(W - 10, 33, "Klacken, Funkeln, Ankunft", DIM, false);

        int y = 54;
        for (Row r : Canvas.slice(v.rows(), v.paging(), PER_PAGE)) {
            boolean on = r.state() == CosmeticsScreen.State.ACTIVE;
            c.box(0, y, W, 34, on ? KitData.Box.GOLD : r.state() == CosmeticsScreen.State.LOCKED ? KitData.Box.GRAY : KitData.Box.INDIGO_CARD);
            c.icon(8, y + 9, r.icon(), false);
            int nameW = c.text(30, y + 5, Canvas.fit(r.name(), true, 130), on ? GOLD : STAR, true);
            c.text(30 + nameW + 6, y + 5, Canvas.fit(r.rarity(), false, Math.max(10, 150 - nameW)), r.rarityColor(), false);
            c.text(30, y + 18, List.of(Canvas.Span.bold(r.shape(), VIOLET), Canvas.Span.of(" · " + r.description(), DIM)), 202);
            // rechts: Vorschau und Kaufen/Anlegen
            int pw = 54, sw = 92, sx = W - 8 - sw, px = sx - 4 - pw;
            if (r.preview() != null) {
                c.smallButton(px, y + 9, pw, KitData.Small.DARK, "Vorschau", STAR, false);
                c.action(px, y + 9, pw, KitData.SMALL_H, r.preview(), "Effekt an dir ansehen (3 Sekunden)");
            }
            KitData.Small style = switch (r.state()) {
                case ACTIVE -> KitData.Small.GOLD_ON;
                case OWNED -> KitData.Small.GREEN;
                case ARMED -> KitData.Small.GOLD_ON;
                case LOCKED -> KitData.Small.GOLD_GRAY;
                default -> KitData.Small.GOLD;
            };
            String label = switch (r.state()) {
                case ACTIVE -> "✔ Angelegt";
                case OWNED -> "Anlegen";
                case ARMED -> "Wirklich?";
                case LOCKED -> "Gesperrt";
                default -> "Kaufen";
            };
            c.smallButton(sx, y + 9, sw, style, label, r.state() == CosmeticsScreen.State.LOCKED ? GRAY : STAR, true);
            c.action(sx, y + 9, sw, KitData.SMALL_H, r.click(), r.status());
            y += 36;
        }
        if (v.rows().isEmpty()) c.text(6, y + 4, "In diesem Modus gibt es keine Teleport-Effekte.", DIM, false);
        else c.pager(y + 2, v.paging(), v.rows().size(), PER_PAGE, STAR, DIM);
        return c;
    }

    public static void open(KubyPlugins plugin, Player p) {
        open(plugin, p, 0);
    }

    public static void open(KubyPlugins plugin, Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new TeleportEffectMenu(plugin).open(p);
            return;
        }
        UUID me = p.getUniqueId();
        CosmeticService cs = plugin.cosmetics();
        CosmeticsScreen screen = new CosmeticsScreen(plugin);
        List<Row> rows = new ArrayList<>();
        String active = null;
        for (CosmeticService.Item it : cs.catalogue(me)) {
            if (!it.kind().equals("TELEPORT")) continue;
            boolean own = cs.owns(me, it);
            boolean on = it.id().equals(cs.activeId(me, "TELEPORT"));
            if (on) active = it.label();
            boolean locked = !own && (it.currency().special() || plugin.battlepass().level(me) < it.bpLevel());
            CosmeticsScreen.State st = on ? CosmeticsScreen.State.ACTIVE : own ? CosmeticsScreen.State.OWNED
                    : locked ? CosmeticsScreen.State.LOCKED : it.id().equals(CosmeticsScreen.armedOf(me))
                    ? CosmeticsScreen.State.ARMED : CosmeticsScreen.State.BUY;
            String status = switch (st) {
                case ACTIVE -> "Angelegt · Klick: ablegen";
                case OWNED -> "Im Besitz · Klick: anlegen";
                case ARMED -> "Nochmal klicken: kaufen für " + CosmeticsScreen.price(it);
                case LOCKED -> it.bpLevel() > 0 && !it.currency().special() ? "Battlepass-Stufe " + it.bpLevel() + " nötig"
                        : CosmeticsScreen.price(it);
                default -> "Kaufen für " + CosmeticsScreen.price(it);
            };
            TeleportEffectService.Style s = TeleportEffectService.styleOf(it.particle());
            rows.add(new Row(it.label(), CosmeticsScreen.iconOf(it), it.rarity().label, rarityColor(it.rarity()), s.shape,
                    s.description, st, status, pl -> {
                screen.handle(pl, it.id());
                open(plugin, pl, page);
            }, pl -> preview(plugin, pl, s, it.particle(), page)));
        }
        String act = active;
        UiDialog.show(p, canvas(new View(act, rows, new Canvas.Paging(page, n -> pl -> open(plugin, pl, n)),
                pl -> screen.open(pl))), HEIGHT);
    }

    static TextColor rarityColor(CosmeticService.Rarity r) {
        return switch (r) {
            case COMMON -> TextColor.color(0xB8B8C8);
            case RARE -> TextColor.color(0x6FD8FF);
            case EPIC -> TextColor.color(0xE08AFF);
            case LEGENDARY -> GOLD;
        };
    }

    /** Vorschau: Fenster zu, die ganze Wartezeit samt Klacken und Explosion am Spieler, danach das Fenster wieder. */
    static void preview(KubyPlugins plugin, Player p, TeleportEffectService.Style s, Particle pt, int page) {
        UiDialog.close(p);
        Location base = p.getLocation();
        int total = 60;
        int[] t = {0};
        int[] id = {0};
        id[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!p.isOnline()) {
                Bukkit.getScheduler().cancelTask(id[0]);
                return;
            }
            int k = t[0]++;
            if (k < total) {
                plugin.teleportFx().charge(p, base, k, total, s, pt);
                if (k % 20 == 0 && k > 0) p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_COMPARATOR_CLICK, 0.8f, 1.0f);
                else if (k % (k < 20 ? 8 : k < 40 ? 5 : 3) == 0) p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_TRIPWIRE_CLICK_ON, 0.45f, 1.5f);
                if (k % 2 == 0) p.sendActionBar(Msg.parse("<#C9A6FF>Vorschau: <white>" + s.shape));
                return;
            }
            Bukkit.getScheduler().cancelTask(id[0]);
            plugin.teleportFx().chime(p);
            plugin.teleportFx().burst(base, s, pt);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                // nur zurück ins Menü, wenn der Spieler inzwischen nichts anderes offen hat (Truhe, Kiste, Shop)
                if (p.isOnline() && p.getOpenInventory().getTopInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING) {
                    open(plugin, p, page);
                }
            }, 30L);
        }, 0L, 1L).getTaskId();
    }

    /** Selbsttest: alle Zustände, lange Namen, mehrere Seiten, leer. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        List<Row> rows = new ArrayList<>();
        CosmeticsScreen.State[] st = CosmeticsScreen.State.values();
        TeleportEffectService.Style[] ss = TeleportEffectService.Style.values();
        for (int i = 0; i < 9; i++) {
            TeleportEffectService.Style s = ss[i % ss.length];
            rows.add(new Row(i == 2 ? "W".repeat(40) : "Effekt " + i, KitData.Icon.P_PORTAL, "Legendär", GOLD, s.shape,
                    s.description, st[i % st.length], "Status", p -> { }, p -> { }));
        }
        reg.accept("Teleport-Effekte", () -> canvas(new View("Seelen-Wirbel", rows, Canvas.Paging.sample(0), p -> { })));
        reg.accept("Teleport-Effekte 2", () -> canvas(new View(null, rows, Canvas.Paging.sample(1), null)));
        reg.accept("Teleport-Effekte leer", () -> canvas(new View(null, List.of(), Canvas.Paging.FIRST, p -> { })));
    }
}
