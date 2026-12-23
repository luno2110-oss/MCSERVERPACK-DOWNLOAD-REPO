package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ShopService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Startseite des Shops als Dialog mit eigenen Grafiken. Shop in Smaragd: Kategorien als Karten (Blöcke, Essen, Redstone, Dekoration, Wochenende, Daily Shop),
 * dazu Verkaufen, Suche, Abholbox und Börse. Ohne Pack: ShopMenu. Der Markt ist eine Truhe (MarketMenu).
 */
public final class TradeScreens {

    static final int W = 390;
    static final TextColor EMERALD = TextColor.color(0x6BE08A), MINT = TextColor.color(0xA8E8B8), GOLD = TextColor.color(0xF8D35A),
            AMBER = TextColor.color(0xF2B84A), SAND = TextColor.color(0xE8D2A0), DIM = TextColor.color(0x8A8070), CREAM = TextColor.color(0xF6EEDC),
            DARK = TextColor.color(0x1A1206);

    /** Karte: Bild, Name, Text, Zusatz rechts (z. B. Anzahl), Klick. */
    public record Card(KitData.Sprite art, String name, String desc, String extra, Consumer<Player> click) {}

    private final KubyPlugins plugin;

    public TradeScreens(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private static Consumer<Player> go(Consumer<Player> c) {
        return p -> {
            de.kuby.kubyplugins.ui.UiDialog.close(p);
            c.accept(p);
        };
    }

    // =================================================================================================================
    // Shop
    // =================================================================================================================

    public void shop(Player p) {
        if (!plugin.shop().openFor(p)) {
            de.kuby.kubyplugins.util.Sfx.play(plugin, p, de.kuby.kubyplugins.util.Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + ShopService.CLOSED);
            return;
        }
        var hook = plugin.shopHook(p);
        if (hook != null) {
            hook.open(p);
            return;
        }
        if (!plugin.uiPack().active(p)) {
            new ShopMenu(plugin).open(p);
            return;
        }
        ShopItemScreen items = new ShopItemScreen(plugin);
        List<Card> cats = List.of(
                new Card(KitData.Sprite.HB_C_BLOECKE, "Blöcke", "Bausteine und Baumaterial", n("blocks"), go(pl -> items.open(pl, "blocks", 0))),
                new Card(KitData.Sprite.HB_C_ESSEN, "Essen", "Nahrung für unterwegs", n("food"), go(pl -> items.open(pl, "food", 0))),
                new Card(KitData.Sprite.HB_C_REDSTONE, "Redstone", "Schaltungen und Mechanik", n("redstone"), go(pl -> items.open(pl, "redstone", 0))),
                new Card(KitData.Sprite.HB_C_DEKO, "Dekoration", "Für dein Zuhause", n("deco"), go(pl -> items.open(pl, "deco", 0))),
                new Card(KitData.Sprite.PT_GIFT_BIG, "Wochenende", "Jedes Wochenende neue Angebote", null,
                        go(pl -> items.open(pl, ShopService.WEEKEND, 0))),
                new Card(KitData.Sprite.HB_C_DAILY, "Daily Shop", "Jeden Tag neu, mit Juwelen", null, go(pl -> items.open(pl, ShopService.DAILY, 0))));
        List<Card> tools = new ArrayList<>(List.of(
                new Card(KitData.Sprite.HB_WIRTSCHAFT, "Verkaufen", "Items verkaufen", null, go(pl -> SellMenu.open(plugin, pl))),
                new Card(KitData.Sprite.HB_C_SUCHE, "Suche", "Name, ID oder Material", null, go(pl -> plugin.prompts().ask(pl,
                        "Name, ID, Material oder Nummer eingeben:", text -> items.search(pl, text)))),
                new Card(KitData.Sprite.QU_BOX_HEAD, "Abholbox", "Gekaufte Items", null, go(pl -> new AbholboxMenu(plugin).open(pl))),
                new Card(KitData.Sprite.HB_BOERSE, "Börse", "Kurse und Anteile", null, go(pl -> new ExtraScreens(plugin).investments(pl)))));
        if (p.hasPermission("kuby.admin")) {
            tools.add(new Card(KitData.Sprite.HB_JOBS, "Bearbeiten", "Nur Admins", null, go(pl -> new ShopEditorMenu(plugin).open(pl))));
        }
        UiDialog.show(p, shop(plugin.economy().balance(p.getUniqueId()), cats, tools), 330);
    }

    private String n(String section) {
        int c = plugin.shop().items(section).size();
        return c + " Items";
    }

    public static Canvas shop(long coins, List<Card> cats, List<Card> tools) {
        Canvas c = new Canvas(W).heading("Shop", EMERALD);
        c.box(0, 0, W, 54, KitData.Box.CLOVER);
        c.sprite(10 + (32 - KitData.Sprite.HB_SHOP.width) / 2, 11 + (32 - KitData.Sprite.HB_SHOP.height) / 2, KitData.Sprite.HB_SHOP);
        c.headline(50, 12, "Shop", EMERALD);
        c.text(50, 36, "Preise folgen den Kursen der Börse", MINT, false);
        c.textRight(378, 14, Msg.coins(coins) + " $", GOLD, true);
        c.textRight(378, 26, Canvas.caps("Guthaben"), MINT, false);
        int y = 60, cw = (W - 8) / 3, ch = 60;
        for (int i = 0; i < cats.size(); i++) {
            Card k = cats.get(i);
            int x = (i % 3) * (cw + 4), cy = y + (i / 3) * (ch + 4);
            c.box(x, cy, cw, ch, KitData.Box.LIME_CARD, Canvas.Z_BUTTON);
            c.sprite(x + 6 + (32 - k.art().width) / 2, cy + 6 + (32 - k.art().height) / 2, k.art());
            c.text(x + 42, cy + 9, Canvas.fit(k.name(), true, cw - 48), CREAM, true);
            List<String> d = Canvas.wrap(k.desc(), cw - 48);
            for (int l = 0; l < Math.min(2, d.size()); l++) c.text(x + 42, cy + 21 + 10 * l, d.get(l), MINT, false);
            if (k.extra() != null) c.text(x + 8, cy + ch - 13, k.extra(), EMERALD, false);
            c.action(x, cy, cw, ch, k.click(), k.name() + " · " + k.desc());
        }
        y += ((cats.size() + 2) / 3) * (ch + 4) + 6;
        int tw = (W - 4 * (tools.size() - 1)) / Math.max(1, tools.size()), th = 44;
        for (int i = 0; i < tools.size(); i++) {
            Card k = tools.get(i);
            int x = i * (tw + 4);
            c.box(x, y, tw, th, KitData.Box.LIME, Canvas.Z_BUTTON);
            c.sprite(x + (tw - k.art().width) / 2, y + 2 + Math.max(0, (24 - k.art().height) / 2) - (k.art().height > 28 ? 4 : 0), k.art());
            c.textCenter(x + tw / 2, y + th - 11, Canvas.fit(k.name(), true, tw - 6), CREAM, true);
            c.action(x, y, tw, th, k.click(), k.name() + " · " + k.desc());
        }
        return c;
    }

    // =================================================================================================================
    // Markt
    // =================================================================================================================

    /** Der Markt ist seit 23.12.2026 direkt die Truhe mit allen Angeboten (vorher eine Übersicht davor). */
    public void market(Player p) {
        new MarketMenu(plugin).open(p);
    }

    /** Name eines Items ohne Farben: eigener Name oder deutscher Item-Name. */
    public static String plainName(org.bukkit.inventory.ItemStack it) {
        var meta = it.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        }
        return ExtraScreens.prettyItem(it.getType());
    }

    /** Selbsttest: volle Karten, lange Namen. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        String w = "W".repeat(30);
        List<Card> cats = new ArrayList<>();
        for (int i = 0; i < 6; i++) cats.add(new Card(KitData.Sprite.HB_C_BLOECKE, w, w + w, "999 Items", no));
        List<Card> tools = new ArrayList<>();
        for (int i = 0; i < 5; i++) tools.add(new Card(KitData.Sprite.HB_C_SUCHE, w, w, null, no));
        reg.accept("Shop Start", () -> shop(999_999_999L, cats, tools));
    }
}
