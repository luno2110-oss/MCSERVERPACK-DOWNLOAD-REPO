package de.kuby.kubysmp.boss;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Skeleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;

/** Ereignisse rund um Herobrine: Altar anzünden, Schaden am Boss, Arena schützen, Tod und Rückkehr. */
public final class BossListener implements Listener {

    private final BossArena arena;
    private final BossAltar altar;
    private final Stalker stalker;

    public BossListener(BossArena arena, BossAltar altar, Stalker stalker) {
        this.arena = arena;
        this.altar = altar;
        this.stalker = stalker;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onIgnite(BlockIgniteEvent e) {
        Block b = e.getBlock();
        Player p = e.getPlayer();
        arena.plugin().getServer().getScheduler().runTask(arena.plugin(), () -> {
            if (b.getType() == org.bukkit.Material.FIRE) altar.angezuendet(b, p);
        });
    }

    /** Treffer am Boss: Ereignis abfangen und Leben in der Bossleiste abziehen. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent e) {
        Entity t = e.getEntity();
        if (stalker.istGeist(t)) {
            e.setCancelled(true);
            return;
        }
        Herobrine k = arena.kampf();
        if (k == null || !k.istKoerper(t)) return;
        e.setCancelled(true);
        if (!(e instanceof EntityDamageByEntityEvent ed)) return;
        Entity von = ed.getDamager();
        if (von instanceof Projectile pr && pr.getShooter() instanceof Entity sh) von = sh;
        if (!(von instanceof Player)) return;
        if (k.schaden(e.getDamage(), von) && t instanceof LivingEntity le) le.playHurtAnimation(0);
    }

    /** Schlägt der unsichtbare Fahrer zu, holt der sichtbare Körper aus. Helfer treffen sich nicht gegenseitig. */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        Herobrine k = arena.kampf();
        if (k == null) return;
        if (k.istKoerper(e.getDamager())) k.schlag();
        if ((k.istHelfer(e.getDamager()) || k.istKoerper(e.getDamager())) && (k.istHelfer(e.getEntity()) || k.istKoerper(e.getEntity())))
            e.setCancelled(true);
    }

    @EventHandler
    public void onArrow(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof AbstractArrow a) || !(a.getShooter() instanceof Skeleton sk)) return;
        if (!sk.getPersistentDataContainer().has(new org.bukkit.NamespacedKey(arena.plugin(), "boss_reiter"), PersistentDataType.BYTE)) return;
        Herobrine k = arena.kampf();
        if (k != null) k.reiterPfeil(a.getLocation());
        a.remove();
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        if (!arena.istArena(e.getEntity().getWorld()) || e.getEntity() instanceof Player) return;
        e.getDrops().clear();
        e.setDroppedExp(0);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (arena.istArena(e.getBlock().getWorld()) && !e.getPlayer().hasPermission("kuby.admin")) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (arena.istArena(e.getBlock().getWorld()) && !e.getPlayer().hasPermission("kuby.admin")) e.setCancelled(true);
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        if (arena.istArena(e.getEntity().getWorld())) e.blockList().clear();
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Herobrine k = arena.kampf();
        if (k != null && arena.istArena(e.getEntity().getWorld())) k.spielerTot(e.getEntity());
    }

    /** Tod in der Arena: Items bleiben (keepInventory), Wiedereinstieg am alten Ort. */
    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        if (!arena.istArena(e.getPlayer().getWorld())) return;
        Location l = arena.rueckOrt(e.getPlayer().getUniqueId());
        if (l != null) {
            e.setRespawnLocation(l);
            arena.vergiss(e.getPlayer().getUniqueId());
        }
    }

    /** Wer in der Arena ausgeloggt hat und kein Kampf läuft, kommt zurück. */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!arena.istArena(p.getWorld())) return;
        arena.plugin().getServer().getScheduler().runTaskLater(arena.plugin(), () -> {
            if (p.isOnline() && arena.istArena(p.getWorld()) && arena.kampf() == null) arena.zurueck(p);
        }, 20L);
    }

    /** Aus der Arena gefallen: zurück in die Mitte. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (e.getTo().getY() > 0 || !arena.istArena(e.getTo().getWorld())) return;
        Location m = arena.mitte();
        if (m != null) {
            e.getPlayer().setFallDistance(0);
            e.getPlayer().teleport(m);
        }
    }
}
