package de.kuby.kubysurvival.shops;

import de.kuby.kubyplugins.gui.GuiMenu;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysurvival.KubySurvival;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Kistenladen aus Kundensicht: kaufen und verkaufen. */
public final class ShopMenu extends GuiMenu {

    private final KubySurvival addon;
    private final ChestShopService.Shop shop;

    public ShopMenu(KubySurvival addon, ChestShopService.Shop shop) {
        super(addon.core(), Msg.parse("<dark_blue>Laden"), 3);
        this.addon = addon;
        this.shop = shop;
    }

    @Override
    protected String window() {
        return "laden";
    }

    /** Knopf in der Mitte einer farbigen Fläche: mit Pack zählt die ganze Fläche (3 x 3 Plätze ab first) als Knopf. */
    private void panel(int first, ItemStack button, java.util.function.Consumer<org.bukkit.event.inventory.InventoryClickEvent> action) {
        ShopManageMenu.panel(this::set, styled(), first, button, action);
    }

    @Override
    protected void build(Player p) {
        ChestShopService cs = addon.chestShops();
        if (shop.item == null) return;
        String owner = Bukkit.getOfflinePlayer(shop.owner).getName();
        int stock = cs.stock(shop);
        ItemStack show = shop.item.clone();
        show.setAmount(Math.max(1, Math.min(shop.amount, show.getMaxStackSize())));
        ItemMeta meta = show.getItemMeta();
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        if (meta.lore() != null) lore.addAll(meta.lore());
        lore.add(Msg.item(""));
        lore.add(Msg.item("<gray>Laden von <white>" + (owner == null ? "?" : owner)));
        lore.add(Msg.item("<gray>Menge pro Handel: <white>" + shop.amount));
        lore.add(Msg.item("<gray>Auf Lager: <white>" + stock));
        meta.lore(lore);
        show.setItemMeta(meta);
        set(13, show, null);
        // Stand beim Öffnen merken: ändert der Besitzer Preis, Menge oder Ware, während das Menü offen ist, wird
        // nicht zum neuen Preis gehandelt (früher: Preis kurz vor dem Klick hochsetzen = Kunde zahlt mehr als angezeigt)
        final ChestShopService.Terms terms = ChestShopService.Terms.of(shop);

        if (shop.buyPrice <= 0) {
            if (styled()) panel(0, Items.button(true, "kaufen_grau", Material.GRAY_CONCRETE, "<gray>Kaufen", List.of(
                    "<gray>Dieser Laden verkauft gerade nichts")), null);
        } else {
            boolean ok = stock >= shop.amount;
            panel(0, Items.button(styled(), ok ? "kaufen" : "kaufen_grau", ok ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE, "<green>Kaufen", List.of(
                    "<white>" + shop.amount + "x " + ChestShopService.name(shop.item),
                    "<gray>für <gold>" + Msg.coins(shop.buyPrice) + " Coins", "",
                    ok ? "<yellow>Klick zum Kaufen" : "<red>Ausverkauft")), e -> {
                String err = cs.buy(p, shop, terms);
                if (err != null) Msg.send(p, "<red>" + err);
                else p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
                open(p);
            });
        }
        if (shop.sellPrice <= 0) {
            if (styled()) panel(6, Items.button(true, "verkaufen_grau", Material.GRAY_CONCRETE, "<gray>Verkaufen", List.of(
                    "<gray>Dieser Laden kauft gerade nichts an")), null);
        } else {
            boolean ok = shop.cash >= shop.sellPrice;
            panel(6, Items.button(styled(), ok ? "verkaufen" : "verkaufen_grau", ok ? Material.RED_CONCRETE : Material.GRAY_CONCRETE, "<red>Verkaufen", List.of(
                    "<white>" + shop.amount + "x " + ChestShopService.name(shop.item),
                    "<gray>für <gold>" + Msg.coins(shop.sellPrice) + " Coins", "",
                    ok ? "<yellow>Klick zum Verkaufen" : "<red>Ladenkasse leer")), e -> {
                String err = cs.sell(p, shop, terms);
                if (err != null) Msg.send(p, "<red>" + err);
                else p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.0f);
                open(p);
            });
        }
    }
}
