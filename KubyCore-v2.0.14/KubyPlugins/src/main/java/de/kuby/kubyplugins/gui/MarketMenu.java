package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.MarketService;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.util.SmallCaps;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Markt (/markt): alle Angebote des Modus zum Kaufen, mit Suche, Sortierung und „Meine Angebote“ (siehe ListMenu). */
public final class MarketMenu extends ListMenu<MarketService.Listing> {

    static final List<String> SORTS = List.of("Neueste zuerst", "Älteste zuerst", "Günstigste zuerst", "Teuerste zuerst", "Bester Stückpreis");

    private boolean mine;

    public MarketMenu(KubyPlugins plugin) {
        super(plugin, SmallCaps.of("Markt"), "markt");
    }

    /** Reihenfolge der Angebote; sort = Stelle in SORTS. */
    static Comparator<MarketService.Listing> order(int sort) {
        Comparator<MarketService.Listing> newest = Comparator.comparingInt(MarketService.Listing::id).reversed();
        return switch (sort) {
            case 1 -> newest.reversed();
            case 2 -> Comparator.comparingLong(MarketService.Listing::price).thenComparing(newest);
            case 3 -> Comparator.comparingLong(MarketService.Listing::price).reversed().thenComparing(newest);
            case 4 -> Comparator.comparingDouble((MarketService.Listing l) -> (double) l.price() / Math.max(1, l.item().getAmount()))
                    .thenComparing(newest);
            default -> newest;
        };
    }

    @Override
    protected List<MarketService.Listing> entries(Player p) {
        List<MarketService.Listing> out = new ArrayList<>();
        for (MarketService.Listing l : plugin.market().inMode(plugin.modes().modeOf(p.getUniqueId()))) {
            if (mine && !l.seller().equals(p.getUniqueId())) continue;
            if (!search.isEmpty() && !matches(search, searchText(l.item()), l.sellerName())) continue;
            out.add(l);
        }
        out.sort(order(sort));
        return out;
    }

    @Override
    protected ItemStack icon(Player p, MarketService.Listing l) {
        boolean own = l.seller().equals(p.getUniqueId());
        ItemStack display = l.item().clone();
        ItemMeta meta = display.getItemMeta();
        // die eigene Beschreibung des Items (Waffen, Köder …) bleibt stehen, das Angebot kommt darunter
        List<Component> lore = new ArrayList<>();
        if (meta.lore() != null) lore.addAll(meta.lore());
        if (!lore.isEmpty()) lore.add(Component.empty());
        lore.add(Msg.item("<gray>Verkäufer: <white>" + l.sellerName()));
        lore.add(Msg.item("<gray>Preis: <gold>" + Msg.coins(l.price()) + "$"));
        int n = l.item().getAmount();
        if (n > 1) lore.add(Msg.item("<gray>Pro Stück: <gold>" + perPiece(l.price(), n) + "$"));
        lore.add(Msg.item(own ? "<red>Klick: Angebot zurückziehen" : "<green>Klick: kaufen"));
        meta.lore(lore);
        display.setItemMeta(meta);
        return display;
    }

    /** Preis je Stück, unter 100 mit höchstens zwei Nachkommastellen. */
    static String perPiece(long price, int amount) {
        double each = (double) price / amount;
        if (each >= 100 || price % amount == 0) return Msg.coins(Math.round(each));
        return String.format(java.util.Locale.GERMANY, "%.2f", each);
    }

    @Override
    protected List<String> sorts() {
        return SORTS;
    }

    @Override
    protected String[] empty() {
        return new String[]{"Keine Angebote", "Biete unten rechts selbst etwas an"};
    }

    @Override
    protected void extras(Player p) {
        set(51, Items.glow(Items.button(styled(), "meine", Material.WRITABLE_BOOK, "<yellow>Meine Angebote", List.of(mine
                ? "<yellow>Klick: wieder alle Angebote zeigen" : "<gray>Zeigt nur deine eigenen Angebote")), mine), e -> {
            mine = !mine;
            page = 0;
            refresh(p);
        });
        button(52, "post", Material.CHEST, "<aqua>Abholbox", List.of("<gray>Stapel darin: <white>" + plugin.abholbox().size(p.getUniqueId())),
                () -> new AbholboxMenu(plugin).open(p));
        button(53, "anbieten", Material.GOLD_INGOT, "<green>Item anbieten", List.of("<gray>Items reinlegen, Preis eintippen"),
                () -> MarketListMenu.open(plugin, p));
    }

    @Override
    protected void click(Player p, MarketService.Listing l) {
        if (l.seller().equals(p.getUniqueId())) cancel(p, l.id());
        else buy(p, l.id());
    }

    private void buy(Player p, int id) {
        MarketService.Listing l = plugin.market().get(id);
        if (l == null) {
            fail(plugin, p, "Angebot nicht mehr verfügbar.");
            done(p);
            return;
        }
        if (!plugin.market().modeOf(id).equals(plugin.modes().modeOf(p.getUniqueId()))) {
            fail(plugin, p, "Dieses Angebot gibt es nicht in deinem Modus.");
            done(p);
            return;
        }
        if (!Items.fits(p.getInventory(), l.item())) {
            fail(plugin, p, "Dein Inventar ist zu voll für dieses Angebot.");
            return;
        }
        if (!plugin.economy().withdraw(p.getUniqueId(), l.price())) {
            fail(plugin, p, "Nicht genug$.");
            return;
        }
        String modeOfSold = plugin.market().modeOf(id);
        if (plugin.market().remove(id) == null) {
            plugin.economy().deposit(p.getUniqueId(), l.price());
            fail(plugin, p, "Zu spät, das Angebot wurde gerade verkauft.");
            done(p);
            return;
        }
        // Platz wurde vorher geprüft; sollte trotzdem etwas übrig bleiben, kommt es in die Abholbox (nie doppelt)
        Map<Integer, ItemStack> leftover = p.getInventory().addItem(l.item().clone());
        leftover.values().forEach(rest -> plugin.abholbox().add(p.getUniqueId(), rest));

        int taxPercent = plugin.farmpass(l.seller(), modeOfSold) ? 0 : plugin.getConfig().getInt("market.tax-percent", 5);
        long payout = l.price() - (l.price() / 100 * taxPercent + l.price() % 100 * taxPercent / 100);
        plugin.modes().depositIn(l.seller(), modeOfSold, payout);

        Sfx.play(plugin, p, Sfx.Kind.COIN);
        Msg.send(p, "<green>Gekauft für <gold>" + Msg.coins(l.price()) + "$<green>.");
        var seller = Bukkit.getPlayer(l.seller());
        if (seller != null) {
            Msg.send(seller, "<gold>Dein Angebot wurde verkauft: <white>+" + Msg.coins(payout) + "$ <gray>(nach " + taxPercent + " % Steuer)");
        }
        done(p);
    }

    private void cancel(Player p, int id) {
        MarketService.Listing l = plugin.market().remove(id);
        if (l == null) {
            fail(plugin, p, "Angebot nicht mehr vorhanden.");
            done(p);
            return;
        }
        // volles Inventar: in die Abholbox statt auf den Boden (konnte verloren gehen)
        plugin.abholbox().give(p, l.item().clone());
        Msg.send(p, "<gray>Angebot zurückgezogen.");
        done(p);
    }
}
