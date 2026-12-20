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
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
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
        boolean geschoss = von instanceof Projectile;
        if (von instanceof Projectile pr && pr.getShooter() instanceof Entity sh) von = sh;
        if (!(von instanceof Player sp)) return;
        double dmg = e.getDamage();
        // Unmöglich (Luca 20.12.2026): Pfeile prallen ab, der Streitkolben macht 25 % weniger
        if (k.stufe().unmoeglich()) {
            if (geschoss) {
                t.getWorld().playSound(t.getLocation(), org.bukkit.Sound.ITEM_SHIELD_BLOCK, 1f, 0.6f);
                sp.sendActionBar(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<#B5122B>Pfeile prallen an Herobrine ab."));
                return;
            }
            if (sp.getInventory().getItemInMainHand().getType() == org.bukkit.Material.MACE) dmg *= 0.75;
        }
        if (k.schaden(dmg, von) && t instanceof LivingEntity le) le.playHurtAnimation(0);
    }

    /** Schlägt der unsichtbare Fahrer zu, holt der sichtbare Körper aus. Helfer treffen sich nicht gegenseitig. */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        Herobrine k = arena.kampf();
        if (k == null) return;
        Entity von = e.getDamager();
        if (von instanceof Projectile pr && pr.getShooter() instanceof Entity sh) von = sh;   // Wither-Schädel treffen keine Helfer
        if (k.istKoerper(von)) {
            k.schlag();
            if (e.getEntity() instanceof Player p) k.nahTreffer(p);
        }
        if ((k.istHelfer(von) || k.istKoerper(von)) && (k.istHelfer(e.getEntity()) || k.istKoerper(e.getEntity())))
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
        // Skelett-Reiter (Herobrines Luftangriff) lassen mit 40 % den Seelenbogen fallen, solange es keine 3 gibt
        if (e.getEntity().getPersistentDataContainer().has(new org.bukkit.NamespacedKey(arena.plugin(), "boss_reiter"), PersistentDataType.BYTE)
                && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < 0.4) {
            org.bukkit.inventory.ItemStack bogen = arena.hero().neuerBogen();
            if (bogen != null) {
                e.getDrops().add(bogen);
                for (Player p : arena.teilnehmer())
                    p.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(
                            "<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>Ein Reiter hat einen <#14FFF7>Seelenbogen</#14FFF7> fallen lassen!"));
            }
        }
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

    /** Tod in der Arena: das Kit verschwindet, nur die Beute fällt (kann man dem Helden also per PvP abnehmen). */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent e) {
        if (!arena.istArena(e.getEntity().getWorld())) return;
        Herobrine k = arena.kampf();
        if (k != null) k.spielerTot(e.getEntity());
        if (!arena.kit().gesichert(e.getEntity().getUniqueId())) return;
        e.setKeepInventory(false);
        e.setKeepLevel(true);
        e.setDroppedExp(0);
        e.getDrops().removeIf(it -> !arena.kit().istBeute(it) && !arena.hero().istBogen(it));
        if (!e.getDrops().isEmpty()) for (Player o : arena.teilnehmer())
            o.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(
                    "<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <white>" + e.getEntity().getName() + " <gray>ist gefallen, die Beute liegt am Boden!"));
    }

    /** Wiedereinstieg am alten Ort mit den eigenen Sachen. */
    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        if (!arena.istArena(p.getWorld())) return;
        Location l = arena.rueckOrt(p.getUniqueId());
        if (l != null) {
            e.setRespawnLocation(l);
            arena.vergiss(p.getUniqueId());
        }
        arena.plugin().getServer().getScheduler().runTask(arena.plugin(), () -> {
            if (p.isOnline()) arena.kit().zurueck(p, false);
        });
    }

    /** Eingeloggt: lief kein Kampf mehr (oder war man gar nicht in der Arena), gibt es die eigenen Sachen zurück. */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        arena.plugin().getServer().getScheduler().runTaskLater(arena.plugin(), () -> {
            if (!p.isOnline()) return;
            boolean drin = arena.istArena(p.getWorld());
            if (drin && arena.kampf() != null) return;
            if (drin) arena.zurueck(p);
            else arena.kit().zurueck(p, false);
        }, 20L);
    }

    /** Beim Laden von Arena-Chunks: alte Herobrine-Körper und Helfer ohne laufenden Kampf entfernen. */
    @EventHandler
    public void onEntitiesLoad(org.bukkit.event.world.EntitiesLoadEvent e) {
        if (!arena.istArena(e.getWorld())) return;
        Herobrine k = arena.kampf();
        for (Entity x : e.getEntities())
            if (!(x instanceof Player) && !(x instanceof org.bukkit.entity.Item) && (k == null || (!k.istKoerper(x) && !k.istHelfer(x)))) x.remove();
    }

    // ---------- Sperren in der Arena (Luca 20.12.2026): nichts holen, nichts verschieben ----------

    private boolean gesperrt(Player p) {
        return arena.istArena(p.getWorld()) && arena.kit().gesichert(p.getUniqueId());
    }

    /** Nur /boss (z. B. verlassen) geht, Admins dürfen alles. */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!arena.istArena(p.getWorld()) || p.hasPermission("kuby.admin")) return;
        String cmd = e.getMessage().toLowerCase(java.util.Locale.ROOT);
        if (cmd.startsWith("/boss")) return;
        e.setCancelled(true);
        p.sendActionBar(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<red>Im Kampf gegen Herobrine geht nur /boss."));
    }

    /** Keine Kisten, Endertruhe, Teamkiste, Abholbox, Shops oder Menüs. */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p) || !gesperrt(p)) return;
        InventoryType t = e.getInventory().getType();
        if (t == InventoryType.CRAFTING || t == InventoryType.PLAYER) return;
        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (gesperrt(e.getPlayer())) e.setCancelled(true);
    }

    /** Aufheben nur die Beute (vom gefallenen Helden). */
    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!arena.istArena(e.getEntity().getWorld())) return;
        if (!(e.getEntity() instanceof Player p) || !arena.kit().gesichert(p.getUniqueId()) || (!arena.kit().istBeute(e.getItem().getItemStack()) && !arena.hero().istBogen(e.getItem().getItemStack())))
            e.setCancelled(true);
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
