package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.MarketService;
import de.kuby.kubyplugins.service.OrderService;
import de.kuby.kubyplugins.ui.ChestBg;
import de.kuby.kubyplugins.util.Items;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Selbsttest der neuen Truhen (Markt, Orders, Abholbox, Anbieten, Verkaufen): Seiten, Suche, Sortierung, Titel, Plätze; dazu der Shop je Modus. */
public final class ChestCheck {

    private ChestCheck() {
    }

    public static void run(KubyPlugins plugin, List<String> fails) {
        try {
            check(plugin, fails);
        } catch (Throwable t) {
            fails.add("Truhen: " + t);
        }
    }

    private static void is(List<String> fails, String what, Object got, Object want) {
        if (!want.equals(got)) fails.add("Truhen: " + what + " ist " + got + " statt " + want);
    }

    private static void check(KubyPlugins plugin, List<String> fails) {
        is(fails, "Seiten bei 0", ListMenu.pages(0, ListMenu.PER), 1);
        is(fails, "Seiten bei 36", ListMenu.pages(36, ListMenu.PER), 1);
        is(fails, "Seiten bei 37", ListMenu.pages(37, ListMenu.PER), 2);
        is(fails, "Suche DIAMANT schw", ListMenu.matches("DIAMANT schw", "Diamantschwert", "DIAMOND_SWORD"), true);
        is(fails, "Suche diamond sword", ListMenu.matches("diamond sword", "Diamantschwert", "DIAMOND_SWORD"), true);
        is(fails, "Suche Holz", ListMenu.matches("Holz", "Diamantschwert", "DIAMOND_SWORD"), false);

        UUID a = new UUID(0, 1);
        List<MarketService.Listing> l = new ArrayList<>(List.of(
                new MarketService.Listing(1, a, "A", new ItemStack(Material.DIRT, 64), 640),
                new MarketService.Listing(2, a, "A", new ItemStack(Material.DIRT, 1), 20),
                new MarketService.Listing(3, a, "A", new ItemStack(Material.DIRT, 10), 1000)));
        int[][] want = {{3, 2, 1}, {1, 2, 3}, {2, 1, 3}, {3, 1, 2}, {1, 2, 3}};
        for (int s = 0; s < MarketMenu.SORTS.size(); s++) {
            l.sort(MarketMenu.order(s));
            is(fails, "Markt " + MarketMenu.SORTS.get(s), l.stream().map(MarketService.Listing::id).toList(),
                    List.of(want[s][0], want[s][1], want[s][2]));
        }
        is(fails, "Stückpreis 640/64", MarketMenu.perPiece(640, 64), "10");
        is(fails, "Stückpreis 10/64", MarketMenu.perPiece(10, 64), "0,16");
        is(fails, "Stückpreis 100000/3", MarketMenu.perPiece(100_000, 3), "33.333");

        List<OrderService.Order> o = new ArrayList<>(List.of(
                new OrderService.Order(1, a, "A", Material.STONE, 5, 10),
                new OrderService.Order(2, a, "A", Material.DIRT, 500, 3),
                new OrderService.Order(3, a, "A", Material.OAK_LOG, 50, 7)));
        int[][] ow = {{3, 2, 1}, {1, 3, 2}, {2, 1, 3}, {2, 3, 1}};
        for (int s = 0; s < OrdersMenu.SORTS.size(); s++) {
            o.sort(OrdersMenu.order(s, m -> m == Material.DIRT ? 1 : 0));
            is(fails, "Orders " + OrdersMenu.SORTS.get(s), o.stream().map(OrderService.Order::id).toList(),
                    List.of(ow[s][0], ow[s][1], ow[s][2]));
        }

        List<Material> pick = OrderPickMenu.materials();
        if (pick.size() < 900) fails.add("Truhen: Item-Auswahl hat nur " + pick.size() + " Items");
        for (Material m : List.of(Material.DIAMOND, Material.OAK_LOG, Material.COBBLESTONE)) {
            if (!pick.contains(m)) fails.add("Truhen: " + m + " fehlt in der Item-Auswahl");
        }
        for (Material m : List.of(Material.BEDROCK, Material.POTION, Material.SPAWNER)) {
            if (pick.contains(m)) fails.add("Truhen: " + m + " darf nicht in der Item-Auswahl stehen");
        }
        for (String w : ChestBg.WINDOWS) {
            ChestBg.window(w, false);
            ChestBg.window(w, true);
        }
        is(fails, "Shop in Survival", plugin.shop().openIn("survival"), false);
        is(fails, "Shop in SMP", plugin.shop().openIn("smp"), true);
        is(fails, "Shop in Skyblock", plugin.shop().openIn("skyblock"), true);
        for (GuideScreen.Page g : new GuideScreen(plugin).pages(false, "survival")) {
            if (g.lines().stream().anyMatch(x -> x.startsWith("> /shop "))) fails.add("Truhen: Guide in Survival nennt /shop (" + g.id() + ")");
        }
        for (boolean pack : new boolean[]{false, true}) {
            ItemStack b = Items.blocked(pack), ja = Items.button(pack, "ja", Material.LIME_CONCRETE, "<green>Weiter", List.of("<gray>x"));
            if (b.isSimilar(ja) || b.isSimilar(new ItemStack(b.getType()))) fails.add("Truhen: gesperrter Platz lässt sich stapeln");
        }
    }
}
