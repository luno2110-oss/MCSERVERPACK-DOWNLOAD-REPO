package de.kuby.kubyplugins.listener;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Spawner aus der Spawner-Kiste (SMP, 13.12.2026). Minecraft übernimmt das Tier eines Spawner-Items beim Setzen nur für
 * Operatoren; hier wird es für alle gesetzt. Solche Spawner (markiert mit kuby:kisten_spawner) lassen sich mit Behutsamkeit
 * wieder abbauen und behalten ihr Tier. Andere Spawner bleiben wie in Vanilla. Im SMP (Spawner-System, 15.12.2026) gilt
 * stattdessen spawner.SpawnerListener.
 */
public final class SpawnerItemListener implements Listener {

    private final KubyPlugins plugin;
    private final NamespacedKey mark;

    public SpawnerItemListener(KubyPlugins plugin) {
        this.plugin = plugin;
        this.mark = new NamespacedKey(plugin, "kisten_spawner");
    }

    /** Tier aus einem Spawner-Item, null wenn keins gesetzt ist. */
    public static EntityType typeOf(ItemStack it) {
        if (it == null || it.getType() != Material.SPAWNER || !(it.getItemMeta() instanceof BlockStateMeta bsm) || !bsm.hasBlockState()) return null;
        return bsm.getBlockState() instanceof CreatureSpawner cs ? cs.getSpawnedType() : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        EntityType type = typeOf(e.getItemInHand());
        if (type == null || !(e.getBlockPlaced().getState() instanceof CreatureSpawner cs)) return;
        // im SMP übernimmt das Spawner-System (spawner.SpawnerListener)
        if (handled(e.getBlockPlaced())) return;
        cs.setSpawnedType(type);
        cs.getPersistentDataContainer().set(mark, PersistentDataType.STRING, type.getKey().getKey());
        cs.update(true, false);
    }

    // MONITOR: erst wenn feststeht, dass der Abbau durchgeht. Vorher (HIGH, gleich wie der Grundstücksschutz) fiel der
    // Spawner schon heraus, bevor ein fremdes Grundstück den Abbau abbrach: Spawner blieb stehen und lag doppelt
    // als Item da (Bug-Suche 14.12.2026)
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        Player p = e.getPlayer();
        if (b.getType() != Material.SPAWNER || p.getGameMode() == GameMode.CREATIVE || handled(b)) return;
        if (!(b.getState() instanceof CreatureSpawner cs) || !cs.getPersistentDataContainer().has(mark, PersistentDataType.STRING)) return;
        if (!p.getInventory().getItemInMainHand().containsEnchantment(Enchantment.SILK_TOUCH)) return;
        ItemStack drop = new ItemStack(Material.SPAWNER);
        if (drop.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof CreatureSpawner item) {
            item.setSpawnedType(cs.getSpawnedType());
            bsm.setBlockState(item);
            drop.setItemMeta(bsm);
        }
        e.setExpToDrop(0);
        b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), drop);
    }

    /** Welten mit Spawner-System (SMP): dort gilt dessen Setzen und Abbauen. */
    private boolean handled(Block b) {
        return plugin.spawners() != null && plugin.spawners().handles(b.getWorld());
    }
}
