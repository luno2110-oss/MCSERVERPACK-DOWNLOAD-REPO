package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ShopService;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.entity.Player;

/** Weiche für Shop und Markt: mit Pack der Itemshop ({@link ShopItemScreen}), sonst die Truhe ShopMenu. Der Markt ist immer eine Truhe (MarketMenu). */
public final class TradeScreens {

    private final KubyPlugins plugin;

    public TradeScreens(KubyPlugins plugin) {
        this.plugin = plugin;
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
        new ShopItemScreen(plugin).home(p);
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
}
