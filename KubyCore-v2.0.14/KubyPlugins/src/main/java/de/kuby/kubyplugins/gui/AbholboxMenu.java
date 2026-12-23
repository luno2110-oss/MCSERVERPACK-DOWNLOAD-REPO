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
 * was passt. Weitere Seiten gibt es für XP oder Juwelen. Seit 23.12.2026 für alle wieder eine Truhe, mit Pack im neuen
 * Fenster mit Symbol-Leiste (vorher ein eigener Dialog, AbholboxScreen).
 */
public final class AbholboxMenu extends GuiMenu {

    private static final int PAGE = de.kuby.kubyplugins.service.AbholboxService.PAGE;
    private int page;
    /** Bis dahin bestätigt ein zweiter Klick „Alles verkaufen“ (nur in diesem Fenster). */
    private long sellUntil;

    public AbholboxMenu(KubyPlugins plugin) {
        super(plugin, Msg.parse("<dark_gray>" + SmallCaps.of("Abholbox")), 6);
    }

    @Override
    protected String window() {
        return "abholbox";
    }

    @Override
    protected void build(Player p) {
        var box = plugin.abholbox();
        java.util.UUID id = p.getUniqueId();
        // Kopien: die Box stapelt neue Lieferungen auf vorhandene Stapel, das soll beim Klick auffallen
        List<ItemStack> items = box.items(id).stream().map(ItemStack::clone).toList();
        int unlocked = box.unlockedPages(id);
        int shown = Math.max(unlocked, ListMenu.pages(items.size(), PAGE));
        page = Math.max(0, Math.min(page, shown - 1));
        for (int i = 0; i < PAGE && page * PAGE + i < items.size(); i++) {
            int idx = page * PAGE + i;
            ItemStack shownItem = items.get(idx);
            set(i, shownItem.clone(), e -> take(p, idx, shownItem));
        }
        if (items.isEmpty()) {
            set(22, Items.button(styled(), "hilfe", Material.BARRIER, "<gray>Leer", List.of(
                    "<gray>Käufe, XP-Shop, Lieferungen und alles, was bei",
                    "<gray>vollem Inventar nicht passt, landet hier")), null);
        }
        boolean any = !items.isEmpty();
        List<String> state = List.of("<gray>Packt alles ein, was in dein Inventar passt",
                "<gray>Belegt: <white>" + items.size() + " <gray>von <white>" + box.capacity(id) + " Plätzen",
                items.size() > box.capacity(id) ? "<yellow>Mehr als Platz: Shop-Käufe erst nach dem Abholen" : "<dark_gray>Lieferungen gehen nie verloren");
        set(45, Items.button(styled(), any ? "holen" : "holen_grau", Material.CHEST, "<green>Alles abholen", state), e -> {
            sellUntil = 0;
            claim(plugin, p);
            page = 0;
            refresh(p);
        });
        long worth = any ? plugin.sell().preview(id, items.toArray(new ItemStack[0])) : 0;
        boolean armed = worth > 0 && System.currentTimeMillis() < sellUntil;
        set(46, Items.glow(Items.button(styled(), worth > 0 ? "verkaufen" : "verkaufen_grau", Material.EMERALD,
                armed ? "<red>Wirklich alles verkaufen?" : "<gold>Alles verkaufen", List.of(
                        "<gray>Verkauft alles mit Wert für <gold>" + Msg.coins(worth) + "$",
                        "<gray>Sonder-Items bleiben liegen",
                        armed ? "<yellow>Nochmal klicken zum Bestätigen" : "<dark_gray>Zweiter Klick bestätigt")), armed), e -> {
            if (worth <= 0) {
                Msg.send(p, "<gray>In deiner Abholbox ist nichts, das sich verkaufen lässt.");
                Sfx.play(plugin, p, Sfx.Kind.ERROR);
                return;
            }
            // seit dem Zeichnen kann etwas dazugekommen sein: verkauft wird nur, was der Spieler gesehen hat
            boolean same = box.items(id).equals(items);
            if (!same || System.currentTimeMillis() >= sellUntil) {
                sellUntil = System.currentTimeMillis() + 10_000;
            } else {
                sellUntil = 0;
                sellAll(plugin, p);
                page = 0;
            }
            refresh(p);
        });
        List<String> at = List.of("<gray>Seite <white>" + (page + 1) + " <gray>von <white>" + shown);
        if (page > 0) set(48, Items.button(styled(), "links", Material.ARROW, "<gold>Vorherige Seite", at), e -> turn(p, -1));
        if (page + 1 < shown) set(50, Items.button(styled(), "rechts", Material.ARROW, "<gold>Nächste Seite", at), e -> turn(p, 1));
        if (!styled()) addBack(p);
        if (unlocked < box.maxPages()) {
            String more = "<gray>+" + PAGE + " Plätze, gilt in allen Modi", have = "<gray>Freigeschaltet: <white>" + unlocked
                    + " <gray>von <white>" + box.maxPages() + " Seiten";
            set(52, Items.button(styled(), "seite_xp", Material.EXPERIENCE_BOTTLE, "<aqua>Seite " + (unlocked + 1) + " für XP", List.of(
                    "<gray>Kosten: <white>" + Msg.coins(box.cost(unlocked + 1, false)) + " XP", more, have)), e -> unlock(p, false));
            set(53, Items.button(styled(), "seite_juwel", Material.EMERALD, "<#5EE6C8>Seite " + (unlocked + 1) + " für Juwelen", List.of(
                    "<gray>Kosten: <white>" + Msg.coins(box.cost(unlocked + 1, true)) + " Juwelen", more, have)), e -> unlock(p, true));
        }
    }

    private void turn(Player p, int step) {
        page += step;
        refresh(p);
    }

    /** Einen Stapel holen. Hat sich die Box inzwischen geändert, wird nur neu gezeichnet statt etwas anderes zu geben. */
    private void take(Player p, int idx, ItemStack expected) {
        var box = plugin.abholbox();
        java.util.UUID id = p.getUniqueId();
        List<ItemStack> now = box.items(id);
        sellUntil = 0;
        if (idx < now.size() && now.get(idx).equals(expected)) {
            ItemStack it = box.take(id, idx);
            int before = it.getAmount(), left = 0;
            for (ItemStack rest : p.getInventory().addItem(it).values()) {
                left += rest.getAmount();
                box.add(id, rest);
            }
            if (left >= before) {
                Msg.send(p, "<red>Dein Inventar ist voll.");
                Sfx.play(plugin, p, Sfx.Kind.ERROR);
            } else {
                Sfx.play(plugin, p, Sfx.Kind.TRADE);
            }
        }
        refresh(p);
    }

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
        refresh(p);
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
