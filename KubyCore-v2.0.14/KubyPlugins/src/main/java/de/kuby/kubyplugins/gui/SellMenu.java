package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.ChestBg;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Verkaufs-Fenster: Items in die oberen drei Reihen legen, unten bestätigen. Nicht verkaufbare Items kommen zurück. */
public final class SellMenu {

    public static final int SIZE = 45, STORAGE = 27, INFO = 36, CONFIRM = 40, CANCEL = 44;

    public static final class Holder implements InventoryHolder {
        public final UUID owner;
        final boolean pack;
        Inventory inv;

        Holder(UUID owner, boolean pack) {
            this.owner = owner;
            this.pack = pack;
        }

        @Override
        public Inventory getInventory() { return inv; }
    }

    private SellMenu() {}

    public static void open(KubyPlugins plugin, Player p) {
        Holder h = new Holder(p.getUniqueId(), plugin.uiPack().javaPack(p));
        h.inv = Bukkit.createInventory(h, SIZE, h.pack ? ChestBg.window("verkaufen", I18n.english(p))
                : I18n.english(p) ? I18n.tr(Msg.parse("<dark_gray>Verkaufen")) : Msg.parse("<dark_gray>Verkaufen"));
        for (int i = STORAGE; i < SIZE; i++) h.inv.setItem(i, Items.blocked(h.pack));
        I18n.as(p, () -> {
            h.inv.setItem(INFO, Items.button(h.pack, "hilfe", Material.BOOK, "<gold>So geht's", List.of(
                    "<gray>1. Leg die Items rein, die du verkaufen willst",
                    "<gray>2. Klick auf <green>Verkaufen",
                    "<gray>Was keinen Preis hat, bekommst du zurück")));
            h.inv.setItem(CANCEL, Items.button(h.pack, "nein", Material.BARRIER, "<red>Abbrechen", List.of(
                    "<gray>Du bekommst alle Items zurück")));
        });
        refresh(plugin, h.inv);
        p.openInventory(h.inv);
        Sfx.play(plugin, p, Sfx.Kind.OPEN);
    }

    public static void refresh(KubyPlugins plugin, Inventory inv) {
        Holder h = (Holder) inv.getHolder();
        long preview = preview(plugin, h.owner, inv);
        boolean ok = preview > 0;
        // läuft einen Tick nach dem Klick, dort gibt es keinen Sprach-Kontext mehr
        I18n.as(Bukkit.getPlayer(h.owner), () -> inv.setItem(CONFIRM, Items.button(h.pack, ok ? "verkaufen" : "verkaufen_grau",
                ok ? Material.LIME_CONCRETE : Material.RED_CONCRETE, ok ? "<green>Verkaufen" : "<gray>Nichts zum Verkaufen", List.of(
                        "<gray>Vorschau: <gold>" + Msg.coins(preview) + "$",
                        "<gray>Nicht verkaufbare Items gehen zurück"))));
    }

    private static long preview(KubyPlugins plugin, UUID id, Inventory inv) {
        ItemStack[] c = new ItemStack[STORAGE];
        for (int i = 0; i < STORAGE; i++) c[i] = inv.getItem(i);
        return plugin.sell().preview(id, c);
    }

    public static void confirm(KubyPlugins plugin, Player p, Inventory inv) {
        ItemStack[] c = new ItemStack[STORAGE];
        for (int i = 0; i < STORAGE; i++) c[i] = inv.getItem(i);
        long payout = plugin.sell().sellArray(p, c, 1.0);
        for (int i = 0; i < STORAGE; i++) inv.setItem(i, c[i]);
        if (payout > 0) {
            Sfx.play(plugin, p, Sfx.Kind.COIN);
            Msg.send(p, "<green>Verkauft für <gold>" + Msg.coins(payout) + "$");
        } else {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<gray>Keine verkaufbaren Items gefunden.");
        }
        p.closeInventory();
    }

    /** Gibt alle Items im Fenster zurück. Was nicht passt, geht in die Abholbox. */
    public static void returnItems(KubyPlugins plugin, Player p, Inventory inv) {
        for (int i = 0; i < STORAGE; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null) continue;
            inv.setItem(i, null);
            p.getInventory().addItem(it).values().forEach(rest -> plugin.abholbox().add(p.getUniqueId(), rest));
        }
    }
}
