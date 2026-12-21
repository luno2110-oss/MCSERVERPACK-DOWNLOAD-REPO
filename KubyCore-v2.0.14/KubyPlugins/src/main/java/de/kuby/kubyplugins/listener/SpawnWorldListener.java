package de.kuby.kubyplugins.listener;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.Material;

/**
 * Schutz der leeren Spawnwelten (v2.08, Liste worldbuilder.spawn): nichts abbauen oder bauen (Team mit kuby.admin
 * ausgenommen), kein Schaden, kein Hunger, keine natürlichen Mobs, keine Explosionen; wer ins Leere fällt, steht wieder am
 * Spawn seines Modus.
 */
public final class SpawnWorldListener implements Listener {

    private final KubyPlugins plugin;

    public SpawnWorldListener(KubyPlugins plugin) {
        this.plugin = plugin;
        plugin.getConfig().addDefault(DROP_RADIUS, 40);
    }

    /** Radius um den Spawn jedes Modus, in dem normale Spieler nichts fallen lassen dürfen (Luca 13.12.). */
    public static final String DROP_RADIUS = "spawn.drop-radius";

    /** Spawnwelt, Lobby oder nah am Spawn eines Modus. */
    private boolean amSpawn(Location l) {
        if (l == null || l.getWorld() == null) return false;
        if (spawn(l.getWorld()) || plugin.modes().isHub(l.getWorld())) return true;
        int r = plugin.getConfig().getInt(DROP_RADIUS, 40);
        if (r <= 0) return false;
        for (String m : new String[]{de.kuby.kubyplugins.service.ModeService.SURVIVAL,
                de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SKYBLOCK}) {
            Location s = plugin.modes().spawnOf(m);
            if (s != null && s.getWorld() == l.getWorld() && s.distanceSquared(l) <= (double) r * r) return true;
        }
        return false;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onDrop(org.bukkit.event.player.PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("kuby.admin") || p.hasPermission("kuby.staff")) return;
        if (!amSpawn(p.getLocation())) return;
        e.setCancelled(true);
        p.sendActionBar(de.kuby.kubyplugins.util.Msg.parse("<red>Am Spawn kannst du nichts fallen lassen."));
    }

    private boolean spawn(World w) {
        return plugin.worlds() != null && plugin.worlds().isSpawnWorld(w);
    }

    private boolean locked(Player p) {
        return spawn(p.getWorld()) && !p.hasPermission("kuby.admin");
    }

    private void deny(Player p) {
        p.sendActionBar(de.kuby.kubyplugins.util.Msg.parse("<red>Am Spawn kannst du nichts verändern. <gray>Raus: /rtp oder /bauwelt"));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onBreak(BlockBreakEvent e) {
        if (locked(e.getPlayer())) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onPlace(BlockPlaceEvent e) {
        if (locked(e.getPlayer())) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onBucket(PlayerBucketEmptyEvent e) {
        if (locked(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onBucket(PlayerBucketFillEvent e) {
        if (locked(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHanging(HangingBreakByEntityEvent e) {
        if (!spawn(e.getEntity().getWorld())) return;
        if (!(e.getRemover() instanceof Player p) || !p.hasPermission("kuby.admin")) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!spawn(e.getEntity().getWorld())) return;
        if (e.getEntity() instanceof Player) {
            e.setCancelled(true);
        } else if (e instanceof EntityDamageByEntityEvent by && attacker(by) instanceof Player p && !p.hasPermission("kuby.admin")) {
            e.setCancelled(true);   // Rüstungsständer, Rahmen, Figuren am Spawn
        }
    }

    private static Object attacker(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof org.bukkit.entity.Projectile pr) return pr.getShooter();
        return e.getDamager();
    }

    @EventHandler(ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent e) {
        if (spawn(e.getEntity().getWorld()) && e.getFoodLevel() < e.getEntity().getFoodLevel()) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (!spawn(e.getLocation().getWorld())) return;
        switch (e.getSpawnReason()) {
            case NATURAL, REINFORCEMENTS, PATROL, RAID, JOCKEY, MOUNT, VILLAGE_INVASION, TRAP, LIGHTNING -> e.setCancelled(true);
            default -> {
            }
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        if (spawn(e.getLocation().getWorld())) e.blockList().clear();
    }

    @EventHandler
    public void onExplode(BlockExplodeEvent e) {
        if (spawn(e.getBlock().getWorld())) e.blockList().clear();
    }

    // ---------- Deko bleibt (Besitzer 10.12.: „Crops, Blätter nicht despawnen“) ----------
    // In Spawnwelten, im Hub und in Kuby-Regionen: Blätter zerfallen nicht, Ackerboden trocknet nicht aus und wird nicht
    // zertrampelt (sonst fallen die Pflanzen darauf ab), Eis, Schnee und Korallen bleiben.

    private boolean decor(Location l) {
        if (l == null || l.getWorld() == null) return false;
        if (spawn(l.getWorld()) || plugin.modes().isHub(l.getWorld())) return true;
        return plugin.regions() != null && plugin.regions().protectedAt(l);
    }

    @EventHandler(ignoreCancelled = true)
    public void onLeaves(LeavesDecayEvent e) {
        if (decor(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFade(BlockFadeEvent e) {
        if (decor(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTrample(PlayerInteractEvent e) {
        if (e.getAction() == Action.PHYSICAL && e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.FARMLAND
                && decor(e.getClickedBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTrample(EntityInteractEvent e) {
        if (e.getBlock().getType() == Material.FARMLAND && decor(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (e.getTo().getY() >= e.getTo().getWorld().getMinHeight() - 8 || e.getFrom().getBlockY() == e.getTo().getBlockY()) return;
        if (!spawn(e.getTo().getWorld())) return;
        Player p = e.getPlayer();
        Location back = plugin.modes().spawnOf(plugin.modes().modeOf(p.getUniqueId()));
        if (back == null || back.getWorld() == null || !back.getWorld().equals(p.getWorld())) back = p.getWorld().getSpawnLocation().add(0.5, 0, 0.5);
        p.setFallDistance(0);
        de.kuby.kubyplugins.util.Teleports.free(p).teleport(back);
    }
}
