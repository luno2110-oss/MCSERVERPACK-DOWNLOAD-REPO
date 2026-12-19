package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.SmallCaps;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * Die eine Abholbox (14.12.2026): alle Seiten, ein Klick auf ein Item holt diesen Stapel, „Alles abholen“ packt ein,
 * was passt. Weitere Seiten gibt es für XP oder Juwelen.
 */
public final class AbholboxMenu extends GuiMenu {

    private static final int PAGE = de.kuby.kubyplugins.service.AbholboxService.PAGE;
    private final int page;

    public AbholboxMenu(KubyPlugins plugin) {
        this(plugin, 0);
    }

    public AbholboxMenu(KubyPlugins plugin, int page) {
        super(plugin, Msg.parse("<dark_gray>" + SmallCaps.of("Abholbox") + " <gray>" + (page + 1)), 6);
        this.page = Math.max(0, page);
    }

    @Override
    protected String chestTheme() {
        return "pickup";
    }

    @Override
    protected void build(Player p) {
        var box = plugin.abholbox();
        java.util.UUID id = p.getUniqueId();
        List<ItemStack> items = box.items(id);
        int unlocked = box.unlockedPages(id);
        int shown = Math.max(unlocked, (items.size() + PAGE - 1) / PAGE);
        for (int i = 0; i < PAGE; i++) {
            int idx = page * PAGE + i;
            if (idx >= items.size()) break;
            set(i, items.get(idx).clone(), e -> {
                ItemStack it = box.take(id, idx);
                if (it == null) return;
                for (ItemStack rest : p.getInventory().addItem(it).values()) box.add(id, rest);
                Sfx.play(plugin, p, Sfx.Kind.TRADE);
                open(p);
            });
        }
        if (items.isEmpty()) {
            set(22, Items.make(Material.BARRIER, "<gray>" + SmallCaps.of("Leer"), List.of(
                    "<gray>Käufe, XP-Shop, Lieferungen und alles, was bei",
                    "<gray>vollem Inventar nicht passt, landet hier")), null);
        }
        for (int i = 45; i < 54; i++) set(i, Items.make(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()), null);
        if (page > 0) set(45, Items.make(Material.ARROW, "<gray>Vorherige Seite", List.of()), e -> new AbholboxMenu(plugin, page - 1).open(p));
        if (page + 1 < shown) set(53, Items.make(Material.ARROW, "<gray>Nächste Seite", List.of()), e -> new AbholboxMenu(plugin, page + 1).open(p));
        set(46, Items.make(Material.BOOK, "<white>Seite " + (page + 1) + " von " + shown, List.of(
                "<gray>Belegt: <white>" + items.size() + " <gray>von <white>" + box.capacity(id) + " Plätzen",
                "<gray>Freigeschaltet: <white>" + unlocked + " <gray>von <white>" + box.maxPages() + " Seiten",
                items.size() > box.capacity(id) ? "<yellow>Mehr als Platz: Shop-Käufe erst nach dem Abholen" : "<dark_gray>Lieferungen gehen nie verloren")), null);
        if (unlocked < box.maxPages()) {
            long xp = box.cost(unlocked + 1, false), jw = box.cost(unlocked + 1, true);
            set(47, Items.make(Material.EXPERIENCE_BOTTLE, "<aqua>Seite " + (unlocked + 1) + " für XP", List.of(
                    "<gray>Kosten: <white>" + Msg.coins(xp) + " XP", "<gray>+" + PAGE + " Plätze, gilt in allen Modi")),
                    e -> unlock(p, false));
            set(48, Items.make(Material.EMERALD, "<#5EE6C8>Seite " + (unlocked + 1) + " für Juwelen", List.of(
                    "<gray>Kosten: <white>" + Msg.coins(jw) + " Juwelen", "<gray>+" + PAGE + " Plätze, gilt in allen Modi")),
                    e -> unlock(p, true));
        }
        set(50, Items.make(Material.CHEST, "<green>" + SmallCaps.of("Alles abholen"), List.of(
                        "<gray>Packt alles ein, was in dein Inventar passt")),
                e -> {
                    claim(plugin, p);
                    new AbholboxMenu(plugin, 0).open(p);
                });
        long worth = items.isEmpty() ? 0 : plugin.sell().preview(id, items.toArray(new ItemStack[0]));
        boolean armed = SELL_ARMED.contains(id);
        set(51, Items.make(Material.EMERALD, "<gold>" + SmallCaps.of(armed ? "Wirklich verkaufen?" : "Alles verkaufen"), List.of(
                        "<gray>Verkauft alles mit Wert für <gold>" + Msg.coins(worth) + "$",
                        "<gray>Sonder-Items bleiben liegen",
                        armed ? "<yellow>Nochmal klicken zum Bestätigen" : "<dark_gray>Zweiter Klick bestätigt")),
                e -> {
                    if (worth <= 0) {
                        Msg.send(p, "<gray>In deiner Abholbox ist nichts, das sich verkaufen lässt.");
                        return;
                    }
                    if (SELL_ARMED.add(id)) {
                        Sfx.play(plugin, p, Sfx.Kind.CLICK);
                        open(p);
                        return;
                    }
                    SELL_ARMED.remove(id);
                    sellAll(plugin, p);
                    new AbholboxMenu(plugin, 0).open(p);
                });
        addBack(p);
    }

    /** Spieler, die „Alles verkaufen“ einmal angeklickt haben (zweiter Klick verkauft). */
    private static final java.util.Set<java.util.UUID> SELL_ARMED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Verkauft alles mit Wert aus der Abholbox (Luca 19.12.2026: „einen Sell button für die Abholbox“), Sonder-Items und
     * Unverkäufliches bleiben drin. Gibt die Auszahlung zurück.
     */
    public static long sellAll(KubyPlugins plugin, Player p) {
        java.util.UUID id = p.getUniqueId();
        ItemStack[] arr = plugin.abholbox().takeAll(id).toArray(new ItemStack[0]);
        long paid = plugin.sell().sellArray(p, arr, 1.0);
        List<ItemStack> keep = new java.util.ArrayList<>();
        for (ItemStack it : arr) if (it != null && !it.getType().isAir()) keep.add(it);
        plugin.abholbox().importItems(id, keep);
        Msg.send(p, paid > 0 ? "<green>Abholbox verkauft für <gold>" + Msg.coins(paid) + "$" : "<gray>Nichts verkauft.");
        Sfx.play(plugin, p, paid > 0 ? Sfx.Kind.TRADE : Sfx.Kind.ERROR);
        return paid;
    }

    private void unlock(Player p, boolean jewels) {
        String err = plugin.abholbox().unlock(p, jewels);
        Sfx.play(plugin, p, err == null ? Sfx.Kind.LEVEL_UP : Sfx.Kind.ERROR);
        Msg.send(p, err == null ? "<green>Neue Seite in deiner Abholbox freigeschaltet!" : "<red>" + err);
        open(p);
    }

    /** Packt alle Items aus der Abholbox ins Inventar. Was nicht passt, bleibt in der Abholbox. */
    public static int claim(KubyPlugins plugin, Player p) {
        List<ItemStack> items = plugin.abholbox().takeAll(p.getUniqueId());
        int left = 0;
        for (ItemStack it : items) {
            Map<Integer, ItemStack> rest = p.getInventory().addItem(it);
            for (ItemStack r : rest.values()) {
                plugin.abholbox().add(p.getUniqueId(), r);
                left++;
            }
        }
        int moved = items.size() - left;
        Msg.send(p, moved > 0 ? "<green>" + moved + " Stapel abgeholt." : "<gray>Nichts abzuholen.");
        if (moved > 0) Sfx.play(plugin, p, Sfx.Kind.TRADE);
        if (left > 0) Msg.send(p, "<red>" + left + " Stapel passen nicht ins Inventar und bleiben in der Abholbox.");
        return moved;
    }
}
