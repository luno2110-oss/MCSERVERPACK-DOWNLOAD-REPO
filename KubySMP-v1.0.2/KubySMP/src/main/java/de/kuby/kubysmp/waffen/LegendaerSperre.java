package de.kuby.kubysmp.waffen;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Legendäre Waffen bleiben am Spieler (Luca 21.12.2026): nicht in Truhen, Endertruhe, Shulker, Fässer, Trichter,
 * Bündel, Rahmen, Rüstungsständer oder sonst einen Container. Wer eine trägt, ist dadurch immer markiert.
 * Im Admin-Modus erlaubt.
 */
final class LegendaerSperre implements Listener {

    private final Waffen w;
    private final MiniMessage mm = MiniMessage.miniMessage();

    LegendaerSperre(Waffen w) {
        this.w = w;
    }

    private boolean leg(ItemStack it) {
        return it != null && !it.getType().isAir() && w.typ(it) != null;
    }

    private static boolean bundle(ItemStack it) {
        return it != null && it.getType().name().endsWith("BUNDLE");
    }

    /** Eigenes Inventar (ohne fremden Container oben)? */
    private static boolean eigenes(Inventory top) {
        InventoryType t = top.getType();
        return t == InventoryType.CRAFTING || t == InventoryType.CREATIVE || t == InventoryType.PLAYER;
    }

    private void nein(Player p) {
        p.sendActionBar(mm.deserialize("<#FF5A5A>Legendäre Waffen bleiben bei dir. <gray>Nicht in Container."));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || w.admin(p)) return;
        ItemStack cur = e.getCurrentItem(), cursor = e.getCursor();
        // Bündel: weder die Waffe ins Bündel noch das Bündel auf die Waffe
        if ((leg(cursor) && bundle(cur)) || (bundle(cursor) && leg(cur))) {
            e.setCancelled(true);
            nein(p);
            return;
        }
        Inventory top = e.getView().getTopInventory();
        if (eigenes(top)) return;
        boolean obenGeklickt = e.getClickedInventory() != null && e.getClickedInventory().equals(top);
        boolean sperren = false;
        // Shift-Klick aus dem eigenen Inventar nach oben
        if (!obenGeklickt && e.isShiftClick() && leg(cur)) sperren = true;
        // Mit der Waffe am Mauszeiger oben ablegen
        if (obenGeklickt && leg(cursor)) sperren = true;
        // Zahlentaste / F: Waffe aus der Hotbar oder Zweithand in einen oberen Platz tauschen
        if (obenGeklickt && (e.getClick() == ClickType.NUMBER_KEY || e.getClick() == ClickType.SWAP_OFFHAND)) {
            ItemStack h = e.getClick() == ClickType.NUMBER_KEY ? p.getInventory().getItem(e.getHotbarButton())
                    : p.getInventory().getItemInOffHand();
            if (leg(h)) sperren = true;
        }
        // Doppelklick sammelt nichts nach oben, aber MOVE_TO_OTHER_INVENTORY sicherheitshalber abfangen
        if (e.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && leg(cur) && !obenGeklickt) sperren = true;
        if (sperren) {
            e.setCancelled(true);
            nein(p);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || w.admin(p) || !leg(e.getOldCursor())) return;
        Inventory top = e.getView().getTopInventory();
        if (eigenes(top)) return;
        int oben = top.getSize();
        for (int slot : e.getRawSlots())
            if (slot < oben) {
                e.setCancelled(true);
                nein(p);
                return;
            }
    }

    /** Trichter und Trichterloren saugen fallen gelassene Waffen nicht ein. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onTrichter(org.bukkit.event.inventory.InventoryPickupItemEvent e) {
        if (leg(e.getItem().getItemStack())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onUmlagern(org.bukkit.event.inventory.InventoryMoveItemEvent e) {
        if (leg(e.getItem())) e.setCancelled(true);
    }

    /** Nicht in Rahmen hängen. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onRahmen(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof ItemFrame f) || w.admin(e.getPlayer())) return;
        if (f.getItem().getType() != Material.AIR) return;
        ItemStack h = e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND ? e.getPlayer().getInventory().getItemInMainHand()
                : e.getPlayer().getInventory().getItemInOffHand();
        if (leg(h)) {
            e.setCancelled(true);
            nein(e.getPlayer());
        }
    }

    /** Nicht an Rüstungsständer geben. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onStaender(PlayerArmorStandManipulateEvent e) {
        if (!(e.getRightClicked() instanceof ArmorStand) || w.admin(e.getPlayer())) return;
        if (leg(e.getPlayerItem())) {
            e.setCancelled(true);
            nein(e.getPlayer());
        }
    }
}
