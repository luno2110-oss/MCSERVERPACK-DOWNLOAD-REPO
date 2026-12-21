package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.KitService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Icons;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Kit-Vorschau als eigenes Fenster (Luca 21.12.2026, alte Truhen-Menüs bekommen eine eigene Oberfläche). Farbwelt
 * Waffenkammer in Stahl wie die Kit-Liste, aber als Inventar-Tafel: oben Kit, Abklingzeit, Rang und Zustand, darunter
 * jedes Item als Karte mit Bild, Anzahl und Verzauberungen (verzauberte Karten in Pflaume), unten „Abholen“ und Blättern.
 * Ohne Grafik-Pack bleibt die Truhe (KitPreviewMenu).
 */
public final class KitPreviewScreen {

    public static final int W = 390, HEIGHT = 290, PER_PAGE = 12;

    static final TextColor STEEL = TextColor.color(0xDDE6F0), DIM = TextColor.color(0x93A3B4), GOLD = TextColor.color(0xF4D46A),
            GREEN = TextColor.color(0x9BE38A), RED = TextColor.color(0xFF8A7A), ENCH = TextColor.color(0xD9A8FF),
            GRAY = TextColor.color(0x8E8A84);

    public record Entry(Material item, String name, int amount, String enchants) {}

    public record View(String kit, KitData.Icon icon, String cooldown, String rank, boolean rankOk, String state, boolean ready,
                       List<Entry> items, Canvas.Paging paging, Consumer<Player> claim, Consumer<Player> back) {}

    private KitPreviewScreen() {
    }

    public static Canvas canvas(View v) {
        Canvas c = new Canvas(W).heading("Kit-Vorschau", STEEL);
        c.box(0, 0, W, 50, KitData.Box.STEEL);
        c.icon(10, 9, v.icon(), true);
        c.headline(48, 10, Canvas.fit(v.kit(), true, 200), STEEL);
        List<Canvas.Span> sub = new ArrayList<>();
        sub.add(Canvas.Span.of("alle " + v.cooldown(), DIM));
        if (v.rank() != null) sub.add(Canvas.Span.of("  ·  ab " + v.rank(), v.rankOk() ? DIM : RED));
        c.text(48, 33, sub, 230);
        int bw = Canvas.width("‹ Zurück", true) + 14;
        c.smallButton(W - 10 - bw, 9, bw, KitData.Small.DARK, "‹ Zurück", STEEL, true);
        c.action(W - 10 - bw, 9, bw, KitData.SMALL_H, v.back(), "Zu den Kits");
        c.textRight(W - 10, 33, v.state(), v.ready() ? GREEN : DIM, true);

        int y = 54, cw = (W - 4) / 2;
        List<Entry> page = Canvas.slice(v.items(), v.paging(), PER_PAGE);
        for (int i = 0; i < page.size(); i++) {
            Entry e = page.get(i);
            int x = (i % 2) * (cw + 4), ry = y + (i / 2) * 30;
            boolean ench = e.enchants() != null && !e.enchants().isEmpty();
            c.box(x, ry, cw, 28, ench ? KitData.Box.PLUM_CARD : KitData.Box.STEEL_CARD);
            c.item(x + 6, ry + 6, e.item(), false, KitData.Icon.IRON_INGOT);
            int aw = e.amount() > 1 ? Canvas.width("×" + e.amount(), true) + 4 : 0;
            c.text(x + 27, ry + (ench ? 4 : 10), Canvas.fit(e.name(), true, cw - 33 - aw), STEEL, true);
            if (e.amount() > 1) c.textRight(x + cw - 6, ry + (ench ? 4 : 10), "×" + e.amount(), GOLD, true);
            if (ench) c.text(x + 27, ry + 16, Canvas.fit(e.enchants(), false, cw - 33), ENCH, false);
        }
        if (v.items().isEmpty()) c.text(6, y + 6, "Dieses Kit ist noch leer.", DIM, false);
        int rows = Math.max(1, (page.size() + 1) / 2);
        int by = y + Math.max(rows, 6) * 30 + 2;
        if (v.ready() && v.claim() != null) {
            c.smallButton(0, by, 140, KitData.Small.GREEN, "Jetzt abholen", TextColor.color(0xF4F4F4), true);
            c.action(0, by, 140, KitData.SMALL_H, v.claim(), "Kit ins Inventar packen");
        } else {
            c.smallButton(0, by, 140, KitData.Small.GOLD_GRAY, Canvas.fit(v.state(), true, 128), GRAY, true);
            c.action(0, by, 140, KitData.SMALL_H, null, "Gerade nicht abholbar");
        }
        int pages = Math.max(1, (v.items().size() + PER_PAGE - 1) / PER_PAGE);
        if (pages > 1 && v.paging().goTo() != null) {
            c.pagerCompact(W, by, v.paging().page(v.items().size(), PER_PAGE), pages, v.paging().goTo(), STEEL);
        }
        return c;
    }

    static String enchants(ItemStack it) {
        Map<Enchantment, Integer> m = new java.util.LinkedHashMap<>(it.getEnchantments());
        if (it.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta es) m.putAll(es.getStoredEnchants());
        List<String> out = new ArrayList<>();
        for (Map.Entry<Enchantment, Integer> e : m.entrySet()) {
            String n = e.getKey().getKey().getKey().replace('_', ' ');
            n = Character.toUpperCase(n.charAt(0)) + n.substring(1);
            out.add(e.getKey().getMaxLevel() > 1 ? n + " " + roman(e.getValue()) : n);
        }
        return String.join(", ", out);
    }

    static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    public static void open(KubyPlugins plugin, Player p, String kitId) {
        open(plugin, p, kitId, 0);
    }

    public static void open(KubyPlugins plugin, Player p, String kitId, int page) {
        if (!plugin.uiPack().active(p)) {
            new KitPreviewMenu(plugin, kitId).open(p);
            return;
        }
        KitService ks = plugin.kits();
        KitService.Kit kit = ks.kit(kitId);
        if (kit == null) {
            new ProgressScreens(plugin).kits(p);
            return;
        }
        long left = ks.remaining(p.getUniqueId(), kit);
        boolean rankOk = kit.rank().isEmpty() || ks.allowed(p, kit);
        boolean empty = kit.items().isEmpty();
        String state = empty ? "leer" : !rankOk ? "Rang fehlt" : left > 0 ? "wieder in " + KitService.format(left) : "✔ bereit";
        boolean ready = !empty && rankOk && left <= 0;
        List<Entry> items = new ArrayList<>();
        for (ItemStack it : kit.items()) {
            if (it == null || it.getType().isAir()) continue;
            items.add(new Entry(it.getType(), TradeScreens.plainName(it), it.getAmount(), enchants(it)));
        }
        String cd = kit.cooldownMinutes() >= 60 ? (kit.cooldownMinutes() / 60) + " Std." : kit.cooldownMinutes() + " Min.";
        UiDialog.show(p, canvas(new View(kit.name(), Icons.of(kit.icon(), KitData.Icon.IRON_CHESTPLATE), cd,
                kit.rank().isEmpty() ? null : KitService.rankName(kit.rank()), rankOk, state, ready, items,
                new Canvas.Paging(page, n -> pl -> open(plugin, pl, kitId, n)), pl -> {
            String err = ks.claim(pl, kit);
            Sfx.play(plugin, pl, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
            Msg.send(pl, err == null ? "<green>" + kit.name() + " abgeholt!" : "<red>" + err);
            new ProgressScreens(plugin).kits(pl);
        }, pl -> new ProgressScreens(plugin).kits(pl))), HEIGHT);
    }

    /** Selbsttest: volles Kit mit Verzauberungen, zwei Seiten, leer, Rang fehlt. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        List<Entry> items = new ArrayList<>();
        Material[] ms = {Material.DIAMOND_SWORD, Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS,
                Material.DIAMOND_BOOTS, Material.BOW, Material.ARROW, Material.GOLDEN_APPLE, Material.COOKED_BEEF,
                Material.ENDER_PEARL, Material.SHIELD, Material.TOTEM_OF_UNDYING, Material.OAK_LOG, Material.TORCH};
        for (int i = 0; i < ms.length; i++) {
            items.add(new Entry(ms[i], i == 3 ? "W".repeat(50) : ExtraScreens.prettyItem(ms[i]), i % 3 == 0 ? 1 : 16 * (i % 4 + 1),
                    i < 5 ? "Protection IV, Unbreaking III, Mending, Thorns III, Sharpness V" : ""));
        }
        reg.accept("Kit-Vorschau", () -> canvas(new View("Krieger", KitData.Icon.IRON_SWORD, "24 Std.", "Legende", true, "✔ bereit",
                true, items, Canvas.Paging.sample(0), p -> { }, p -> { })));
        reg.accept("Kit-Vorschau 2", () -> canvas(new View("W".repeat(40), KitData.Icon.IRON_SWORD, "30 Min.", "Legende", false,
                "Rang fehlt", false, items, Canvas.Paging.sample(1), p -> { }, p -> { })));
        reg.accept("Kit-Vorschau leer", () -> canvas(new View("Starter", KitData.Icon.IRON_SWORD, "1 Std.", null, true, "leer",
                false, List.of(), Canvas.Paging.FIRST, p -> { }, p -> { })));
    }
}
