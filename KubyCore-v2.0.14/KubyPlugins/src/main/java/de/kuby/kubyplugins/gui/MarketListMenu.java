package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.casino.CasinoInput;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Im Markt anbieten, so einfach wie möglich (Luca 21.12.2026: „man will 44 Diamanten verkaufen, man geht auf das Fenster
 * wo man das Item reinlegt … die Menge der Items wird als Referenzwert für die endgültige Menge genutzt. Den Preis legt
 * der Spieler dann per Text UI fest und das wars“). Ablauf: Items ins Fenster legen (eine Sorte, höchstens ein Stapel),
 * „Weiter“, Preis für alles eintippen, fertig. Während der Preiseingabe liegen die Items sicher beim Server; bei
 * Abbrechen, falscher Eingabe, Verlassen oder nach einer Minute ohne Eingabe kommen sie zurück (volles Inventar:
 * Abholbox). Echte Items lassen sich nur in einer Truhe ablegen, deshalb ist das Fenster eine Truhe.
 */
public final class MarketListMenu {

    public static final int SIZE = 36, ITEMS = 18, INFO = 27, CONFIRM = 31, CANCEL = 35;

    public static final class Holder implements InventoryHolder {
        public final UUID owner;
        final boolean pack;
        Inventory inv;

        Holder(UUID owner, boolean pack) {
            this.owner = owner;
            this.pack = pack;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    /** Items, die gerade auf ihren Preis warten (je Spieler höchstens ein Angebot). */
    private static final Map<UUID, ItemStack> PENDING = new ConcurrentHashMap<>();

    private MarketListMenu() {
    }

    public static void open(KubyPlugins plugin, Player p) {
        if (PENDING.containsKey(p.getUniqueId())) giveBack(plugin, p.getUniqueId());
        Holder h = new Holder(p.getUniqueId(), plugin.uiPack().javaPack(p));
        h.inv = Bukkit.createInventory(h, SIZE, h.pack ? ChestBg.window("anbieten", I18n.english(p))
                : I18n.english(p) ? I18n.tr(Msg.parse("<dark_gray>Im Markt anbieten")) : Msg.parse("<dark_gray>Im Markt anbieten"));
        for (int i = ITEMS; i < SIZE; i++) h.inv.setItem(i, Items.blocked(h.pack));
        I18n.as(p, () -> {
            h.inv.setItem(INFO, Items.button(h.pack, "hilfe", Material.BOOK, "<gold>So geht's", List.of(
                    "<gray>1. Leg die Items rein, die du verkaufen willst",
                    "<gray>   (eine Sorte, höchstens ein Stapel)",
                    "<gray>2. Klick auf <green>Weiter",
                    "<gray>3. Tipp den Preis für alles ein")));
            h.inv.setItem(CANCEL, Items.button(h.pack, "nein", Material.BARRIER, "<red>Abbrechen", List.of(
                    "<gray>Du bekommst alle Items zurück")));
        });
        refresh(plugin, h.inv);
        p.openInventory(h.inv);
        Sfx.play(plugin, p, Sfx.Kind.OPEN);
    }

    /** Ergebnis der Prüfung: das Angebot (eine Sorte, ein Stapel) oder eine Meldung. */
    private record Check(ItemStack offer, String error) {}

    private static Check check(Inventory inv) {
        ItemStack first = null;
        int total = 0;
        for (int i = 0; i < ITEMS; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            if (first == null) first = it;
            else if (!first.isSimilar(it)) return new Check(null, "Nur eine Sorte pro Angebot");
            total += it.getAmount();
        }
        if (first == null) return new Check(null, "Leg zuerst Items hinein");
        ItemStack offer = first.clone();
        offer.setAmount(Math.min(total, first.getMaxStackSize()));
        return new Check(offer, null);
    }

    public static void refresh(KubyPlugins plugin, Inventory inv) {
        Holder h = (Holder) inv.getHolder();
        I18n.as(Bukkit.getPlayer(h.owner), () -> button(inv, h.pack));   // läuft einen Tick später, ohne Sprach-Kontext
    }

    private static void button(Inventory inv, boolean pack) {
        Check c = check(inv);
        if (c.offer() == null) {
            inv.setItem(CONFIRM, Items.button(pack, "ja_grau", Material.RED_CONCRETE, "<gray>" + c.error(), List.of(
                    "<gray>Die Menge im Fenster ist die Menge im Angebot")));
            return;
        }
        int rest = 0;
        for (int i = 0; i < ITEMS; i++) {
            ItemStack it = inv.getItem(i);
            if (it != null && !it.getType().isAir()) rest += it.getAmount();
        }
        rest -= c.offer().getAmount();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Angebot: <white>" + c.offer().getAmount() + "× " + TradeScreens.plainName(c.offer()));
        if (rest > 0) lore.add("<yellow>" + rest + " zu viel (höchstens ein Stapel), die bekommst du zurück");
        lore.add("<gray>Danach tippst du den Preis für alles ein");
        inv.setItem(CONFIRM, Items.button(pack, "ja", Material.LIME_CONCRETE, "<green>Weiter", lore));
    }

    /** „Weiter“: Angebot beiseitelegen, Rest zurückgeben, Preis abfragen. */
    public static void confirm(KubyPlugins plugin, Player p, Inventory inv) {
        Check c = check(inv);
        if (c.offer() == null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            return;
        }
        String limit = limitError(plugin, p);
        if (limit != null) {
            Msg.send(p, "<red>" + limit);
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            return;
        }
        // genau die Angebotsmenge aus dem Fenster nehmen, der Rest bleibt drin und kommt beim Schließen zurück
        int need = c.offer().getAmount();
        for (int i = 0; i < ITEMS && need > 0; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            int take = Math.min(need, it.getAmount());
            need -= take;
            if (take == it.getAmount()) inv.setItem(i, null);
            else it.setAmount(it.getAmount() - take);
        }
        UUID id = p.getUniqueId();
        ItemStack offer = c.offer();
        PENDING.put(id, offer);
        p.closeInventory();   // gibt den Rest zurück (onClose)
        long shop = plugin.sell().preview(id, new ItemStack[]{offer.clone()});
        long maxPrice = plugin.getConfig().getLong("market.max-preis", 1_000_000_000_000L);
        List<String> lines = new ArrayList<>();
        lines.add("<gray>Preis für alle <white>" + offer.getAmount() + "× " + TradeScreens.plainName(offer) + "<gray>:");
        if (shop > 0) lines.add("<dark_gray>Zum Vergleich: der Shop zahlt " + Msg.coins(shop) + "$");
        CasinoInput.amount(p, "Im Markt anbieten", lines, 1, Math.min(maxPrice, 999_999_999L), "Anbieten",
                (pl, price) -> finish(plugin, pl, price), pl -> giveBack(plugin, pl.getUniqueId()));
        // Fenster mit Escape geschlossen: nach einer Minute zurück
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (PENDING.get(id) == offer) giveBack(plugin, id);
        }, 20L * 60);
    }

    /** „Abbrechen“: Fenster zu (gibt die Items zurück, siehe onClose) und wieder zum Markt. */
    public static void cancel(KubyPlugins plugin, Player p) {
        p.closeInventory();
        new MarketMenu(plugin).open(p);
    }

    private static void finish(KubyPlugins plugin, Player p, long price) {
        ItemStack offer = PENDING.remove(p.getUniqueId());
        if (offer == null) {
            Msg.send(p, "<red>Das Angebot ist abgelaufen, die Items hast du zurückbekommen.");
            return;
        }
        String limit = limitError(plugin, p);
        if (limit != null) {
            Msg.send(p, "<red>" + limit);
            give(plugin, p.getUniqueId(), offer);
            return;
        }
        plugin.market().add(p.getUniqueId(), p.getName(), offer, price);
        Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
        Msg.send(p, "<green>" + offer.getAmount() + "× " + TradeScreens.plainName(offer) + " für <gold>" + Msg.coins(price)
                + "$ <green>im Markt angeboten.");
    }

    /** Null, wenn noch ein Angebot frei ist, sonst die Meldung (gleiche Grenze wie /markt sell). */
    static String limitError(KubyPlugins plugin, Player p) {
        int max = plugin.getConfig().getInt("market.max-listings", 10);
        if (plugin.farmpass(p.getUniqueId(), plugin.modes().modeOf(p.getUniqueId()))) max = Math.max(max, plugin.getConfig().getInt("farmpass.market-listings", 15));
        long own = plugin.market().inMode(plugin.modes().modeOf(p.getUniqueId())).stream()
                .filter(l -> l.seller().equals(p.getUniqueId())).count();
        return own >= max ? "Du hast schon " + max + " Angebote. Zieh eins zurück, bevor du ein neues einstellst." : null;
    }

    /** Wartendes Angebot zurückgeben (Abbrechen, Escape, Verlassen). */
    public static void giveBack(KubyPlugins plugin, UUID id) {
        ItemStack offer = PENDING.remove(id);
        if (offer == null) return;
        give(plugin, id, offer);
        Player p = Bukkit.getPlayer(id);
        if (p != null) Msg.send(p, "<gray>Nicht angeboten, die Items hast du zurückbekommen.");
    }

    /** Server stoppt: alle wartenden Angebote zurückgeben. */
    public static void giveBackAll(KubyPlugins plugin) {
        for (UUID id : new java.util.ArrayList<>(PENDING.keySet())) giveBack(plugin, id);
    }

    private static void give(KubyPlugins plugin, UUID id, ItemStack it) {
        Player p = Bukkit.getPlayer(id);
        if (p == null) {
            plugin.abholbox().add(id, it);
            return;
        }
        p.getInventory().addItem(it).values().forEach(rest -> plugin.abholbox().add(id, rest));
    }

    /** Fenster zu: was noch drin liegt, zurück ins Inventar (volles Inventar: Abholbox). */
    public static void returnItems(KubyPlugins plugin, Player p, Inventory inv) {
        for (int i = 0; i < ITEMS; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null) continue;
            inv.setItem(i, null);
            give(plugin, p.getUniqueId(), it);
        }
    }
}
