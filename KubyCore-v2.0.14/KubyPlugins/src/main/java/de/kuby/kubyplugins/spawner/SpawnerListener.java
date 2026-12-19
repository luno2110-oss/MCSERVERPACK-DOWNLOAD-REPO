package de.kuby.kubyplugins.spawner;

import com.destroystokyo.paper.event.entity.PreSpawnerSpawnEvent;
import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Spawner im SMP: keine freien Mobs mehr (Spawn wird abgefangen, der Spawner wird dabei übernommen), Rechtsklick öffnet
 * das Menü oder stapelt, Setzen meldet den Spawner an, Abbauen nur mit Behutsamkeit und nur für Besitzer, Team und
 * Admins, Explosionen lassen Spawner stehen. Spawn-Eier ändern im SMP keinen Spawner (sonst wäre aus einem Zombie- ein
 * Eisengolem-Spawner geworden).
 */
public final class SpawnerListener implements Listener {

    private final KubyPlugins plugin;
    private final SpawnerService service;

    public SpawnerListener(KubyPlugins plugin, SpawnerService service) {
        this.plugin = plugin;
        this.service = service;
    }

    // ---------- keine freien Mobs ----------

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreSpawn(PreSpawnerSpawnEvent e) {
        Block b = e.getSpawnerLocation().getBlock();
        if (!service.handles(b.getWorld())) return;
        e.setCancelled(true);
        e.setShouldAbortSpawn(true);
        service.track(b);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawn(SpawnerSpawnEvent e) {
        if (e.getSpawner() == null || !service.handles(e.getSpawner().getWorld())) return;
        e.setCancelled(true);
        service.track(e.getSpawner().getBlock());
    }

    // ---------- Rechtsklick: Menü oder stapeln ----------

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        // schon abgelehnt (z. B. geschützter Bereich am Spawn)
        if (e.useInteractedBlock() == org.bukkit.event.Event.Result.DENY) return;
        Block b = e.getClickedBlock();
        if (b == null || b.getType() != Material.SPAWNER || !service.handles(b.getWorld())) return;
        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        // Spawn-Eier ändern im SMP keinen Spawner
        if (hand.getType().name().endsWith("_SPAWN_EGG")) {
            e.setCancelled(true);
            Msg.send(p, "<red>Spawn-Eier ändern hier keinen Spawner. <gray>Neue Spawner gibt es im Shop: /spawner");
            return;
        }
        boolean spawnerInHand = hand.getType() == Material.SPAWNER;
        // mit einem Block in der Hand schleichen: normal daneben bauen
        if (p.isSneaking() && !spawnerInHand && hand.getType().isBlock() && !hand.getType().isAir()) return;
        SpawnerService.Spawner s = service.track(b);
        if (s == null) return;
        e.setCancelled(true);
        if (!service.inMode(p)) return;
        if (spawnerInHand) {
            String err = service.stack(p, s, hand, p.isSneaking());
            if (err != null) {
                Sfx.play(plugin, p, Sfx.Kind.ERROR);
                Msg.send(p, "<red>" + err);
            } else {
                Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
                Msg.actionBar(p, "<green>Gestapelt: <white>" + service.name(s.type, s.quality) + " x" + s.stack);
            }
            return;
        }
        if (!service.canUse(p, s)) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>Dieser Spawner gehört " + service.ownerName(s) + ".");
            return;
        }
        Sfx.play(plugin, p, Sfx.Kind.OPEN);
        SpawnerScreen.open(p, s);
    }

    // ---------- Setzen ----------

    /** Limit (Luca 19.12.): 7 normale und 3 veredelte gesetzte Spawner, mehr mit Rang. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlaceLimit(BlockPlaceEvent e) {
        Block b = e.getBlockPlaced();
        if (b.getType() != Material.SPAWNER || !service.handles(b.getWorld())) return;
        SpawnerService.Info info = service.read(e.getItemInHand());
        if (info == null) return;
        String err = service.limitCheck(e.getPlayer(), info.quality() != SpawnerService.Quality.NORMAL);
        if (err == null) return;
        e.setCancelled(true);
        Sfx.play(plugin, e.getPlayer(), Sfx.Kind.ERROR);
        Msg.send(e.getPlayer(), "<red>" + err);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Block b = e.getBlockPlaced();
        if (b.getType() != Material.SPAWNER || !service.handles(b.getWorld())) return;
        SpawnerService.Info info = service.read(e.getItemInHand());
        if (info == null) return;
        service.place(b, e.getPlayer(), info);
        Msg.actionBar(e.getPlayer(), "<green>" + service.name(info.type(), info.quality()) + (info.count() > 1 ? " x" + info.count() : "")
                + " läuft. <gray>Rechtsklick: Lager");
    }

    // ---------- Abbauen ----------

    /** Schutz: HIGH wie Grundstücke und Inseln, damit ein Abbruch vor dem Auszahlen (MONITOR) feststeht. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakCheck(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (b.getType() != Material.SPAWNER || !service.handles(b.getWorld())) return;
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE && p.hasPermission("kuby.admin")) return;
        SpawnerService.Spawner s = service.track(b);
        if (s == null) return;
        if (!service.canUse(p, s)) {
            e.setCancelled(true);
            Msg.send(p, "<red>Dieser Spawner gehört " + service.ownerName(s) + ".");
            return;
        }
        if (!p.getInventory().getItemInMainHand().containsEnchantment(Enchantment.SILK_TOUCH)) {
            e.setCancelled(true);
            Msg.send(p, "<red>Spawner lassen sich nur mit Behutsamkeit abbauen. <gray>Es geht nichts verloren.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (b.getType() != Material.SPAWNER || !service.handles(b.getWorld())) return;
        SpawnerService.Spawner s = service.at(b);
        e.setExpToDrop(0);
        e.setDropItems(false);
        if (s == null) return;
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE) {
            service.forget(s);
            return;
        }
        service.broken(p, s);
    }

    // ---------- Explosionen ----------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent e) {
        keep(e.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        keep(e.blockList());
    }

    private void keep(List<Block> blocks) {
        blocks.removeIf(b -> b.getType() == Material.SPAWNER && service.handles(b.getWorld()));
    }

    // ---------- Anzeige ----------

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        if (service.handles(e.getWorld())) service.chunkLoaded(e.getChunk());
    }
}
