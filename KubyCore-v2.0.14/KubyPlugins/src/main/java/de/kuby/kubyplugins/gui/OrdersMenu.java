package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.OrderService;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.util.SmallCaps;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

/** Orders (/orders): Gesuche anderer Spieler beliefern, eigene aufgeben und abbrechen (siehe ListMenu). */
public final class OrdersMenu extends ListMenu<OrderService.Order> {

    static final List<String> SORTS = List.of("Neueste zuerst", "Höchster Stückpreis", "Was ich liefern kann", "Größte Menge");

    private boolean mine;

    public OrdersMenu(KubyPlugins plugin) {
        super(plugin, SmallCaps.of("Orders"), "orders");
    }

    /** Reihenfolge der Orders; sort = Stelle in SORTS, have = wie viele der Spieler davon dabei hat. */
    static Comparator<OrderService.Order> order(int sort, ToIntFunction<Material> have) {
        Comparator<OrderService.Order> newest = Comparator.comparingInt(OrderService.Order::id).reversed();
        Comparator<OrderService.Order> price = Comparator.comparingLong(OrderService.Order::unitPrice).reversed().thenComparing(newest);
        return switch (sort) {
            case 1 -> price;
            case 2 -> Comparator.comparing((OrderService.Order o) -> have.applyAsInt(o.material()) == 0).thenComparing(price);
            case 3 -> Comparator.comparingInt(OrderService.Order::amount).reversed().thenComparing(newest);
            default -> newest;
        };
    }

    @Override
    protected List<OrderService.Order> entries(Player p) {
        List<OrderService.Order> out = new ArrayList<>();
        for (OrderService.Order o : plugin.orders().inMode(plugin.modes().modeOf(p.getUniqueId()))) {
            if (mine && !o.buyer().equals(p.getUniqueId())) continue;
            if (!search.isEmpty() && !matches(search, ExtraScreens.prettyItem(o.material()), o.material().name(), o.buyerName())) continue;
            out.add(o);
        }
        java.util.Map<Material, Integer> have = new java.util.HashMap<>();
        out.sort(order(sort, m -> have.computeIfAbsent(m, k -> Items.countPlain(p.getInventory(), k))));
        return out;
    }

    @Override
    protected ItemStack icon(Player p, OrderService.Order o) {
        boolean own = o.buyer().equals(p.getUniqueId());
        int have = own ? 0 : Items.countPlain(p.getInventory(), o.material());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Gesucht von: <white>" + o.buyerName());
        lore.add("<gray>Preis pro Stück: <gold>" + Msg.coins(o.unitPrice()) + "$");
        if (!own) lore.add("<gray>Du hast dabei: <white>" + have);
        lore.add(own ? "<red>Klick: Order abbrechen ($ zurück)" : have > 0 ? "<green>Klick: liefern (Items aus deinem Inventar)"
                : "<dark_gray>Nichts davon im Inventar");
        ItemStack it = Items.make(o.material(), "<gold>" + name(o.material()) + " <gray>× " + Msg.coins(o.amount()), lore);
        it.setAmount(Math.max(1, Math.min(o.amount(), o.material().getMaxStackSize())));
        return it;
    }

    @Override
    protected List<String> sorts() {
        return SORTS;
    }

    @Override
    protected String[] empty() {
        return new String[]{"Keine Orders", "Gib unten rechts selbst eine auf"};
    }

    @Override
    protected void extras(Player p) {
        set(51, Items.glow(Items.button(styled(), "meine", Material.WRITABLE_BOOK, "<yellow>Meine Orders", List.of(mine
                ? "<yellow>Klick: wieder alle Orders zeigen" : "<gray>Zeigt nur deine eigenen Orders")), mine), e -> {
            mine = !mine;
            page = 0;
            refresh(p);
        });
        button(52, "post", Material.CHEST, "<aqua>Abholbox", List.of("<gray>Hier landen deine gelieferten Items",
                "<gray>Stapel darin: <white>" + plugin.abholbox().size(p.getUniqueId())), () -> new AbholboxMenu(plugin).open(p));
        button(53, "gesuch", Material.PAPER, "<green>Neue Order", List.of("<gray>Item wählen, Menge und Preis eintippen"),
                () -> new OrderPickMenu(plugin).open(p));
    }

    @Override
    protected void click(Player p, OrderService.Order o) {
        if (o.buyer().equals(p.getUniqueId())) cancel(p, o.id());
        else fill(p, o.id());
    }

    private void fill(Player p, int id) {
        OrderService.Order o = plugin.orders().get(id);
        if (o == null) {
            fail(plugin, p, "Diese Order existiert nicht mehr.");
            done(p);
            return;
        }
        int have = Items.countPlain(p.getInventory(), o.material());
        if (have == 0) {
            fail(plugin, p, "Davon hast du nichts im Inventar: " + name(o.material()));
            return;
        }
        if (!plugin.orders().modeOf(id).equals(plugin.modes().modeOf(p.getUniqueId()))) {
            fail(plugin, p, "Diese Order gehört zu einem anderen Modus.");
            done(p);
            return;
        }
        int n = Math.min(have, o.amount());
        String orderMode = plugin.orders().modeOf(id);
        // nur unveränderte Items (früher zählten auch umbenannte, wurden aber nicht entnommen: Geld ohne Lieferung)
        if (!Items.takePlain(p.getInventory(), o.material(), n)) {
            fail(plugin, p, "Geliefert werden nur unveränderte Items (nicht umbenannt oder verzaubert).");
            done(p);
            return;
        }
        plugin.orders().fill(id, n);

        // Liefern in Stacks, damit die Abholbox saubere Stacks enthält
        int max = o.material().getMaxStackSize();
        for (int left = n; left > 0; left -= max) {
            plugin.modes().abholboxIn(o.buyer(), orderMode, new ItemStack(o.material(), Math.min(max, left)));
        }

        // Stückpreis und Menge sind beim Anlegen begrenzt und vorab bezahlt; trotzdem ohne Überlauf rechnen
        long gross;
        try {
            gross = Math.multiplyExact((long) n, o.unitPrice());
        } catch (ArithmeticException ex) {
            gross = Long.MAX_VALUE;
        }
        int pct = plugin.farmpass(p.getUniqueId(), orderMode) ? 0 : plugin.getConfig().getInt("market.tax-percent", 5);
        long tax = gross / 100 * pct + gross % 100 * pct / 100;
        plugin.economy().deposit(p.getUniqueId(), gross - tax);
        Sfx.play(plugin, p, Sfx.Kind.COIN);
        Msg.send(p, "<green>Geliefert: <white>" + n + "x <green>für <gold>" + Msg.coins(gross - tax) + "$");

        var buyer = Bukkit.getPlayer(o.buyer());
        if (buyer != null) {
            Msg.send(buyer, "<gold>Deine Order wurde geliefert. Hol die Items mit <white>/abholbox<gold> ab.");
        }
        done(p);
    }

    private void cancel(Player p, int id) {
        String orderMode = plugin.orders().modeOf(id);
        OrderService.Order o = plugin.orders().cancel(id);
        if (o == null) {
            fail(plugin, p, "Order nicht mehr vorhanden.");
        } else {
            // Geld in den Modus des Orders zurück (bei offenem Menü und Moduswechsel landete es sonst im falschen Modus)
            plugin.modes().depositIn(o.buyer(), orderMode, o.remainingTotal());
            Msg.send(p, "<gray>Order abgebrochen, <gold>" + Msg.coins(o.remainingTotal()) + "$ <gray>zurück.");
        }
        done(p);
    }

    /** Neue Order aufgeben: prüft Menge und Preis, bucht den Gesamtpreis ab. Gibt die Fehlermeldung zurück, sonst null. */
    public static String create(KubyPlugins plugin, Player p, Material m, long amount, long price) {
        long maxPrice = plugin.getConfig().getLong("orders.max-preis", 1_000_000_000L);
        if (amount <= 0 || amount > 2304 || price <= 0 || price > maxPrice) {
            return "Menge (1-2304) und Preis (1 bis " + Msg.coins(maxPrice) + ") prüfen.";
        }
        // früher ohne Überlaufschutz: riesiger Stückpreis ergab einen winzigen Gesamtpreis (Geld aus dem Nichts)
        long total;
        try {
            total = Math.multiplyExact(amount, price);
        } catch (ArithmeticException ex) {
            return "Der Gesamtpreis ist zu hoch.";
        }
        // Obergrenze je Spieler: orders.yml wuchs sonst unbegrenzt und wird bei jeder Order ganz neu geschrieben
        int maxOrders = plugin.getConfig().getInt("orders.max-je-spieler", 20);
        long mine = plugin.orders().all().stream().filter(o -> o.buyer().equals(p.getUniqueId())).count();
        if (mine >= maxOrders) return "Du hast schon " + mine + " offene Orders (höchstens " + maxOrders + ").";
        if (!plugin.economy().withdraw(p.getUniqueId(), total)) {
            return "Du brauchst <gold>" + Msg.coins(total) + "$ <red>für diese Order.";
        }
        plugin.orders().add(p.getUniqueId(), p.getName(), m, (int) amount, price);
        Msg.send(p, "<green>Order online: <white>" + amount + "x " + name(m)
                + " <gray>für je <gold>" + Msg.coins(price) + "$ <gray>(<gold>" + Msg.coins(total) + "<gray> hinterlegt)");
        return null;
    }
}
