package de.kuby.kubyplugins.listener;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.EnderChestService;
import de.kuby.kubyplugins.service.TeamService;
import de.kuby.kubyplugins.util.ChestSort;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.block.BlockState;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Linksklick ins Leere neben dem Fenster sortiert die offene Kiste (Luca 23.12.2026): Kisten, Fässer, Shulkerkisten,
 * Kisten-Loren und -Boote, Endertruhe und Team-Lager (der Rucksack macht es selbst, KubySurvival). Mit einem Item am
 * Mauszeiger bleibt es beim Fallenlassen. Menüs und Fenster mit eigener Bedeutung (Händler, Verkaufen, Trichter) nicht.
 */
public final class ChestSortListener implements Listener {

    private final KubyPlugins plugin;
    private final Map<UUID, Long> last = new HashMap<>();

    public ChestSortListener(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    /** Linksklick neben das Fenster mit leerem Mauszeiger? */
    public static boolean outside(InventoryClickEvent e) {
        return e.getSlotType() == InventoryType.SlotType.OUTSIDE && e.getClick() == ClickType.LEFT && e.getCursor().getType().isAir();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!outside(e) || !(e.getWhoClicked() instanceof Player p)) return;
        if (!plugin.getConfig().getBoolean("kisten-sortieren", true)) return;
        Inventory top = e.getView().getTopInventory();
        InventoryHolder h = top.getHolder(false);
        Runnable sort;
        if (h instanceof EnderChestService.Holder eh) {
            if (eh.admin || !eh.owner.equals(p.getUniqueId())) return;
            sort = () -> ChestSort.sort(top, EnderChestService.SIZE, i -> plugin.enderchests().isUnlocked(eh.owner, i));
        } else if (h instanceof TeamService.StorageHolder th) {
            sort = () -> ChestSort.sort(top, TeamService.PAGE_SLOTS, i -> plugin.teams().unlocked(th.team, th.page, i));
        } else {
            boolean chest = switch (top.getType()) {
                case CHEST, BARREL, SHULKER_BOX, ENDER_CHEST -> true;
                default -> false;
            };
            // nur echte Kisten der Welt: Menüs haben einen eigenen oder gar keinen Besitzer
            if (!chest || !(h instanceof BlockState || h instanceof DoubleChest || h instanceof Entity)) return;
            sort = () -> ChestSort.sort(top);
        }
        long now = System.currentTimeMillis();
        Long before = last.put(p.getUniqueId(), now);
        if (before != null && now - before < 250) return;
        sort.run();
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        last.remove(e.getPlayer().getUniqueId());
    }
}
