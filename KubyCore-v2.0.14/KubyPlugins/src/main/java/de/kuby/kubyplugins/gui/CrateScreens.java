package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.CosmeticService;
import de.kuby.kubyplugins.service.CrateService;
import de.kuby.kubyplugins.service.CrateService.Crate;
import de.kuby.kubyplugins.service.CrateService.Reward;
import de.kuby.kubyplugins.service.KeyService;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Canvas.Span;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.Ui;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Kisten-Menüs auf dem Dialog-Kit: Inhalt einer Kiste mit Chancen (Linksklick auf die Kiste) und /keys mit allen
 * Schlüsseln des Modus. Ohne Pack gibt es den Inhalt als Chat-Liste.
 */
public final class CrateScreens {

    private static final int W = 390, HEIGHT = 330;
    private static final TextColor ACCENT = Ui.Theme.ORANGE.accent, GRAY = TextColor.color(0xA0A0AC),
            LIGHT = TextColor.color(0xE4E4EA), WHITE = TextColor.color(0xF4F4F4), DIM = TextColor.color(0x80808A),
            ON = TextColor.color(0x201400), NAV = TextColor.color(0xC0C4CB);

    /** Eine Zeile im Inhalt: Icon, Name, Chance in Prozent. */
    public record Line(KitData.Icon icon, String name, double chance) {}

    /** keyIcon: Schlüssel-Bild der Kiste (KitData.Icon.KEY_…, Luca 14.12.2026). */
    public record PreviewView(String name, TextColor color, List<Line> lines, int keys, boolean atCrate, KitData.Icon keyIcon) {
        public PreviewView(String name, TextColor color, List<Line> lines, int keys, boolean atCrate) {
            this(name, color, lines, keys, atCrate, KitData.Icon.TRIAL_KEY);
        }
    }

    /** Eine Kiste in /keys: Schlüsselname, Farbe, Anzahl und Schlüssel-Bild der Kiste. */
    public record KeyRow(String crateId, String keyName, TextColor color, int count, KitData.Icon icon) {
        public KeyRow(String crateId, String keyName, TextColor color, int count) {
            this(crateId, keyName, color, count, KitData.Icon.TRIAL_KEY);
        }
    }

    public record KeysView(String modeLabel, List<KeyRow> rows) {}

    private final KubyPlugins plugin;

    public CrateScreens(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private static TextColor hex(String c) {
        TextColor t = TextColor.fromHexString(c);
        return t == null ? TextColor.color(0xF8D35A) : t;
    }

    /** Icon eines Gewinns in einer Kiste: Schlüssel mit dem Bild ihrer Kiste im Modus dieser Kiste. */
    public KitData.Icon iconOf(Crate c, Reward r) {
        return "key".equals(r.kind()) ? plugin.keys().icon(c.mode(), r.value()) : iconOf(r);
    }

    public KitData.Icon iconOf(Reward r) {
        return switch (r.kind()) {
            case "coins" -> KitData.Icon.GOLD_NUGGET;
            case "tokens" -> KitData.Icon.AMETHYST;
            case "jewels" -> KitData.Icon.EMERALD;
            case "key" -> plugin.keys().icon(null, r.value());
            case "pet" -> KitData.Icon.LEAD;
            case "furniture" -> KitData.Icon.OAK_DOOR;
            case "cosmetic" -> {
                CosmeticService.Item it = plugin.cosmetics().find(r.value());
                yield it == null ? KitData.Icon.STAR : CosmeticsScreen.iconOf(it);
            }
            case "item" -> itemIcon(CrateService.material(r));
            case "xp" -> KitData.Icon.EXPERIENCE;
            case "booster" -> r.value().startsWith("xp:") ? KitData.Icon.EXPERIENCE
                    : r.value().startsWith("cashback:") ? KitData.Icon.CHIP_GOLD : KitData.Icon.COIN_STACK;
            case "tag" -> KitData.Icon.NAME_TAG;
            default -> KitData.Icon.BUNDLE;
        };
    }

    /** Icon eines Items: gleicher Name im Kit, sonst ein ähnliches (Totem, Spawn-Eier, Eimer ...), sonst ein Beutel. */
    public static KitData.Icon itemIcon(String material) {
        String m = material.toUpperCase(Locale.ROOT);
        String alias = switch (m) {
            case "TOTEM_OF_UNDYING" -> "TOTEM";
            case "EXPERIENCE_BOTTLE" -> "EXPERIENCE";
            case "ENCHANTED_GOLDEN_APPLE" -> "GOLDEN_APPLE";
            case "LAVA_BUCKET", "WATER_BUCKET" -> "BUCKET";
            case "NETHERITE_SCRAP" -> "NETHERITE_INGOT";
            case "SNIFFER_EGG" -> "EGG_SNIFFER";
            case "DIAMOND_LEGGINGS", "DIAMOND_BOOTS" -> "DIAMOND_CHESTPLATE";
            case "NETHERITE_HELMET", "NETHERITE_LEGGINGS", "NETHERITE_BOOTS" -> "NETHERITE_CHESTPLATE";
            case "DIAMOND_SHOVEL" -> "IRON_SHOVEL";
            case "DIAMOND_HOE", "NETHERITE_HOE" -> "GOLDEN_HOE";
            case "NETHERITE_AXE" -> "DIAMOND_AXE";
            case "BEACON", "NETHER_STAR" -> "END_CRYSTAL";
            case "BEETROOT_SEEDS", "PUMPKIN_SEEDS", "MELON_SEEDS" -> "WHEAT_SEEDS";
            case "SPRUCE_LOG", "BIRCH_LOG", "JUNGLE_LOG" -> "OAK_LOG";
            case "SPRUCE_SAPLING", "BIRCH_SAPLING", "JUNGLE_SAPLING", "CHERRY_SAPLING" -> "OAK_SAPLING";
            case "STONE" -> "COBBLESTONE";
            case "DIRT", "MYCELIUM" -> "GRASS_BLOCK";
            case "POTATO" -> "CARROT";
            case "NETHER_WART", "SUGAR_CANE", "CACTUS" -> "WHEAT";
            default -> m.endsWith("_SPAWN_EGG") ? "EGG_" + m.substring(0, m.length() - "_SPAWN_EGG".length()) : m;
        };
        try {
            return KitData.Icon.valueOf(alias);
        } catch (IllegalArgumentException e) {
            return KitData.Icon.BUNDLE;
        }
    }

    // =================================================================================================================
    // Inhalt
    // =================================================================================================================

    public void preview(Player p, Crate c, boolean atCrate) {
        KeyService.KeyType t = plugin.keys().type(c.key());
        int keys = plugin.keys().count(p.getUniqueId(), c.mode(), c.key());
        if (!plugin.uiPack().active(p)) {
            Msg.send(p, "<#F0A050><b>" + Msg.escape(c.name()) + "</b> <dark_gray>▶ <gray>Du hast " + keys + " Schlüssel. Inhalt:");
            for (Reward r : c.rewards()) {
                Msg.send(p, "<dark_gray>• <" + CrateService.colorOf(c.chance(r)).asHexString() + ">" + Msg.escape(r.name())
                        + " <dark_gray>" + String.format(Locale.GERMANY, c.chance(r) < 1 ? "%.2f" : "%.1f", c.chance(r)) + " %");
            }
            return;
        }
        List<Line> lines = new ArrayList<>();
        for (Reward r : c.rewards()) lines.add(new Line(iconOf(c, r), r.name(), c.chance(r)));
        lines.sort((a, b) -> Double.compare(b.chance(), a.chance()));
        PreviewView v = new PreviewView(c.name(), t == null ? TextColor.color(0xF8D35A) : hex(t.color()), lines, keys, atCrate,
                KeyService.iconFor(plugin.crates().keyArtOf(c)));
        UiDialog.show(p, preview(v, pl -> {
            de.kuby.kubyplugins.ui.UiDialog.close(pl);
            plugin.crates().openFromPreview(pl, c);
        }, this::keys), HEIGHT);
    }

    public static Canvas preview(PreviewView v, Consumer<Player> open, Consumer<Player> keys) {
        Canvas c = new Canvas(W).heading("Kisten", net.kyori.adventure.text.format.TextColor.color(0xF0A050));
        c.box(0, 0, W, 51, KitData.Box.GOLD);
        c.smallIcon(13, 16, KitData.SmallIcon.H_CHEST);
        c.text(41, 15, v.name().toUpperCase(Locale.ROOT), v.color(), true);
        c.text(41, 28, "Das kann drin sein, mit Chance", GRAY, false);
        String kt = v.keys() + " Schlüssel";
        int kw = Canvas.width(kt, true);
        c.icon(378 - kw - 19, 17, v.keyIcon(), false);
        c.textRight(378, 21, List.of(Span.bold(kt, v.keys() > 0 ? WHITE : GRAY)));
        // kompakt (ohne Scrollen): Knöpfe oben im Inhalt-Kasten, Zeilen 16 hoch, höchstens 24 Einträge
        int y = 53, max = 24;
        int n = Math.min(max, v.lines().size()), rows = Math.max(1, (n + 1) / 2);
        int h = 22 + 16 * rows + 2;
        c.box(0, y, W, h, KitData.Box.GOLD);
        c.text(9, y + 8, "INHALT", ACCENT, true);
        int bx = 378;
        String kl = "Deine Schlüssel";
        int kw2 = Canvas.width(kl, false) + 16;
        bx -= kw2;
        c.smallButton(bx, y + 4, kw2, KitData.Small.DARK, kl, NAV, false);
        c.action(bx, y + 4, kw2, KitData.SMALL_H, keys, "Alle deine Schlüssel (/keys)");
        if (v.atCrate()) {
            boolean can = v.keys() > 0;
            String label = can ? "Öffnen" : "Kein Schlüssel";
            int w = Canvas.width(label, can) + 18;
            bx -= w + 4;
            c.smallButton(bx, y + 4, w, can ? KitData.Small.GOLD_ON : KitData.Small.DARK, label, can ? ON : DIM, can);
            if (can) c.action(bx, y + 4, w, KitData.SMALL_H, open, "Kiste mit einem Schlüssel öffnen · Rechtsklick öffnet, "
                    + "Schleichen + Rechtsklick ohne Animation");
        }
        for (int i = 0; i < n; i++) {
            Line l = v.lines().get(i);
            int col = i / rows, row = i % rows;
            int x = 8 + col * 190, ly = y + 21 + row * 16;
            boolean more = i == n - 1 && v.lines().size() > n;
            if (more) {
                c.text(x + 19, ly + 4, "+" + (v.lines().size() - n + 1) + " weitere", DIM, false);
                continue;
            }
            c.icon(x, ly, l.icon(), false);
            String pct = String.format(Locale.GERMANY, l.chance() < 1 ? "%.2f %%" : "%.1f %%", l.chance());
            int pw = Canvas.width(pct, false);
            c.text(x + 19, ly + 4, Canvas.fit(l.name(), true, 180 - 19 - pw - 6), CrateService.colorOf(l.chance()), true);
            c.textRight(x + 180, ly + 4, pct, DIM, false);
        }
        return c;
    }

    // =================================================================================================================
    // /keys
    // =================================================================================================================

    public void keys(Player p) {
        String mode = plugin.modes().modeOf(p.getUniqueId());
        List<KeyRow> rows = new ArrayList<>();
        List<Crate> crates = plugin.crates().crates(mode);
        for (Crate cr : crates) {
            KeyService.KeyType t = plugin.keys().type(cr.key());
            rows.add(new KeyRow(cr.id(), t == null ? cr.key() : t.full(), t == null ? TextColor.color(0xF8D35A) : hex(t.color()),
                    plugin.keys().count(p.getUniqueId(), mode, cr.key()), KeyService.iconFor(plugin.crates().keyArtOf(cr))));
        }
        if (!plugin.uiPack().active(p)) {
            p.performCommand("keys liste");
            return;
        }
        UiDialog.show(p, keys(new KeysView(ModeService.label(mode), rows), id -> pl -> {
            Crate cr = plugin.crates().crate(plugin.modes().modeOf(pl.getUniqueId()), id);
            if (cr != null) preview(pl, cr, false);
        }, pl -> {
            de.kuby.kubyplugins.ui.UiDialog.close(pl);
            pl.performCommand("spawn");
        }), HEIGHT);
    }

    public static Canvas keys(KeysView v, java.util.function.Function<String, Consumer<Player>> show, Consumer<Player> spawn) {
        Canvas c = new Canvas(W).heading("Schlüssel", net.kyori.adventure.text.format.TextColor.color(0xF0A050));
        c.box(0, 0, W, 51, KitData.Box.GOLD);
        c.smallIcon(13, 16, KitData.SmallIcon.H_CHEST);
        c.text(41, 15, "SCHLÜSSEL", Ui.Theme.ORANGE.title, true);
        c.text(41, 28, "Deine Kisten-Schlüssel in " + v.modeLabel(), GRAY, false);
        int total = 0;
        for (KeyRow r : v.rows()) total += r.count();
        c.textRight(378, 21, List.of(Span.bold(total + " insgesamt", total > 0 ? WHITE : GRAY)));
        int y = 53;
        int h = 22 + 22 * Math.max(1, v.rows().size()) + 2;
        c.box(0, y, W, h, KitData.Box.GOLD);
        c.text(9, y + 9, "KISTEN AM SPAWN", ACCENT, true);
        if (v.rows().isEmpty()) c.text(12, y + 23, "In diesem Modus gibt es keine Kisten.", LIGHT, false);
        for (int i = 0; i < v.rows().size(); i++) {
            KeyRow r = v.rows().get(i);
            int ry = y + 19 + 22 * i;
            c.icon(10, ry + 1, r.icon(), false);
            c.text(30, ry + 5, r.keyName(), r.color(), true);
            String n = r.count() + "×";
            c.text(200, ry + 5, n, r.count() > 0 ? WHITE : DIM, true);
            String l = "Inhalt ›";
            int w = Canvas.width(l, true) + 14;
            c.smallButton(380 - w, ry + 1, w, KitData.Small.DARK, l, LIGHT, true);
            c.action(380 - w, ry + 1, w, KitData.SMALL_H, show.apply(r.crateId()), "Was in der Kiste sein kann");
        }
        y += h + 3;
        String label = "Zu den Kisten";
        int w = Canvas.width(label, true) - 1 + 24;
        c.button(0, y, w, KitData.Button.H_GOLD, label, ON, true);
        c.action(0, y, w, KitData.BTN_H, spawn, "Zum Spawn teleportieren");
        c.text(4, y + 28, "Schlüssel gibt es beim Voten, für Spielzeit, bei Events und im Juwelenshop.", DIM, false);
        return c;
    }
}
