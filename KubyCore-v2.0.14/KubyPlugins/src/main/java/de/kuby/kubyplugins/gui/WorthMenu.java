package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.SmallCaps;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class WorthMenu extends GuiMenu {

    public WorthMenu(KubyPlugins plugin) {
        super(plugin, Msg.parse("<dark_gray>" + SmallCaps.of("Preisliste")), 6);
    }

    @Override
    protected String chestTheme() {
        return "shop";
    }

    @Override
    protected void build(Player p) {
        double mult = plugin.sell().multiplier(p.getUniqueId());
        int slot = 0;
        // Seit 14.12.2026 ist jedes Item verkaufbar: gezeigt werden die Preise der Items in deinem Inventar
        java.util.Set<Material> seen = new java.util.LinkedHashSet<>();
        for (org.bukkit.inventory.ItemStack it : p.getInventory().getStorageContents())
            if (it != null && !it.getType().isAir()) seen.add(it.getType());
        if (seen.isEmpty()) seen.addAll(plugin.sell().worth().keySet());
        for (Material m : seen) {
            if (slot >= 45) break;
            double v = plugin.sell().pieceValue(m);
            if (v <= 0) continue;
            String price = v >= 10 ? Msg.coins(Math.round(v)) : String.format(Locale.GERMANY, "%.2f", v);
            set(slot++, Items.make(m, "<gold>" + SmallCaps.of(m.name().replace('_', ' ')), List.of(
                    "<gray>Grundpreis: <gold>" + price + "$ <dark_gray>/ Stück",
                    "<gray>Dein Multiplikator: <green>x" + String.format(Locale.GERMANY, "%.2f", mult),
                    "<dark_gray>Shop-Items folgen dem Börsenkurs")), null);
        }
        set(51, Items.make(Material.EMERALD, "<green>" + SmallCaps.of("Alles verkaufen"), List.of(
                        "<gray>Verkauft alle Items aus deinem Inventar, die einen Preis haben",
                        "<dark_gray>Werkzeug, Waffen, Rüstung und Einzelstücke bleiben")),
                e -> {
                    long payout = plugin.sell().sellInventory(p);
                    Msg.send(p, payout > 0
                            ? "<green>Verkauft für <gold>" + Msg.coins(payout) + "$"
                            : "<gray>Keine verkaufbaren Items gefunden.");
                    open(p);
                });
        addBack(p);
    }
}
