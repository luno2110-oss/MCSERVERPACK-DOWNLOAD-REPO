package de.kuby.kubyplugins.hardcore;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.hardcore.HardcoreRules.Death;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.WorldService;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hardcore SMP im Spiel: Tod kostet ein Leben und führt in die Lobby, Ausloggen im Kampf zählt als Tod, Totems wirken
 * nicht (Haupt- und Nebenhand, auch andere Items mit Todesschutz), und Portale führen in den eigenen Nether und das
 * eigene End statt in die Welten des SMP.
 */
public final class HardcoreListener implements Listener {

    private final KubyPlugins plugin;
    private final HardcoreService sv;
    private final Map<UUID, Long> hints = new HashMap<>();

    public HardcoreListener(KubyPlugins plugin, HardcoreService sv) {
        this.plugin = plugin;
        this.sv = sv;
    }

    private boolean in(Player p) {
        return ModeService.HARDCORE.equals(plugin.modes().modeOf(p.getUniqueId()));
    }

    /** Höchstens alle 3 Sekunden derselbe Hinweis (Portale melden sich jeden Tick). */
    private void hint(Player p, String text) {
        long now = System.currentTimeMillis();
        Long last = hints.get(p.getUniqueId());
        if (last != null && now - last < 3000) return;
        hints.put(p.getUniqueId(), now);
        Msg.send(p, text);
    }

    // ---------- Totems ----------

    /** Das Ereignis kommt bei jedem tödlichen Schaden, ohne Totem schon abgebrochen. Im Hardcore SMP rettet nichts. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onResurrect(EntityResurrectEvent e) {
        if (!(e.getEntity() instanceof Player p) || !in(p)) return;
        if (!plugin.getConfig().getBoolean("hardcore.keine-totems", true)) return;
        boolean had = !e.isCancelled();
        e.setCancelled(true);
        if (had) Msg.send(p, HardcoreService.TAG + "<red>Totems wirken im Hardcore SMP nicht.");
    }

    // ---------- Tod ----------

    /** Zählt der Tod? Nicht im Kreativ- oder Zuschauermodus, nicht im Admin-Modus, /kill nur, wenn eingestellt. */
    private boolean counts(Player p, PlayerDeathEvent e) {
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return false;
        if (plugin.adminMode() != null && plugin.adminMode().isActive(p)) return false;
        if (e != null && e.getDamageSource().getDamageType() == DamageType.GENERIC_KILL
                && !plugin.getConfig().getBoolean("hardcore.kill-befehl-zaehlt", false)) return false;
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        if (!in(p)) return;
        if (!counts(p, e)) {
            Msg.send(p, HardcoreService.TAG + "<gray>Dieser Tod kostet kein Leben.");
            return;
        }
        lose(p, p.getKiller(), false);
    }

    /** LOWEST: vor KubySMP, das beim Kampf-Logout das Inventar fallen lässt und den Kampf beendet. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        hints.remove(p.getUniqueId());
        if (!in(p) || p.isDead() || !plugin.pvp().inCombat(p.getUniqueId()) || !counts(p, null)) return;
        lose(p, null, true);
    }

    private void lose(Player p, Player killer, boolean quit) {
        UUID id = p.getUniqueId();
        Death d = sv.die(id);
        if (!quit) plugin.stats().get(id).deaths++;   // den Kampf-Logout zählt KubySMP selbst
        if (killer != null && !killer.equals(p) && in(killer)) {
            plugin.stats().get(killer.getUniqueId()).kills++;
            Msg.send(killer, HardcoreService.TAG + "<gray>Du hast <white>" + p.getName() + " <gray>besiegt.");
            Sfx.play(plugin, killer, Sfx.Kind.KILL);
        }
        Msg.send(p, sv.deathText(d));
        int max = sv.cfg().lives();
        String news = quit ? "<white>" + p.getName() + " <gray>hat sich im Kampf ausgeloggt und verliert ein Leben"
                : "<white>" + p.getName() + " <gray>ist gestorben";
        String tail = d.last() ? " <gray>und hat <red>kein Leben <gray>mehr." : " <gray>(noch <white>" + d.livesLeft() + " von " + max + "</white> Leben).";
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (!o.equals(p) && in(o)) Msg.send(o, HardcoreService.TAG + news + tail);
        }
        plugin.getLogger().info("Hardcore SMP: " + p.getName() + (quit ? " (Kampf-Logout)" : "") + " verliert ein Leben, übrig " + d.livesLeft()
                + ", gesperrt " + HardcoreRules.span(d.bannedUntil() - System.currentTimeMillis()) + ".");
    }

    /**
     * Wiedereinstieg: wer gesperrt ist, steht in der Lobby auf und verlässt den Modus (Inventar und Konto des Modus
     * bleiben gespeichert). Ohne Sperre geht es an den Hardcore-Spawn, außer das Bett steht in einer Hardcore-Welt:
     * der Welt-Spawn des Servers und Betten in anderen Modi wären mit dem Hardcore-Inventar die falsche Welt.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        String mode = plugin.modes().modeOf(id);
        Location hub = plugin.modes().spawnOf(ModeService.HUB);
        if (ModeService.HUB.equals(mode)) {
            // im Tod ausgeloggt und beim Betreten in die Lobby gesetzt: dort auch aufstehen
            if (hub != null && !plugin.modes().isHub(e.getRespawnLocation().getWorld())) e.setRespawnLocation(hub);
            return;
        }
        if (!ModeService.HARDCORE.equals(mode)) return;
        if (sv.banned(id)) {
            if (hub != null) e.setRespawnLocation(hub);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!p.isOnline() || !in(p)) return;
                String err = plugin.modes().forceSwitch(p, ModeService.HUB);
                if (err != null) plugin.getLogger().warning("Hardcore SMP: " + p.getName() + " kam nicht in die Lobby: " + err);
            });
            return;
        }
        boolean ownBed = (e.isBedSpawn() || e.isAnchorSpawn()) && plugin.modes().belongsTo(ModeService.HARDCORE, e.getRespawnLocation().getWorld());
        Location spawn = plugin.modes().spawnOf(ModeService.HARDCORE);
        if (!ownBed && spawn != null) e.setRespawnLocation(spawn);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        sv.onJoin(e.getPlayer());
    }

    // ---------- Portale ----------

    /** Ziel eines Portals aus einer Hardcore-Welt. cancel: kein Ziel (Hinweis hint, wenn nicht leer). */
    private record Target(Location to, int search, boolean cancel, String hint) {
    }

    /** null: die Welt gehört nicht zum Hardcore SMP, das Portal geht uns nichts an. */
    private Target target(Location from, boolean end) {
        World w = from.getWorld();
        if (w == null || !plugin.modes().belongsTo(ModeService.HARDCORE, w)) return null;
        String base = plugin.modes().worldOf(ModeService.HARDCORE);
        boolean inNether = w.getName().equals(WorldService.netherOf(base)), inEnd = w.getName().equals(WorldService.endOf(base));
        if (!w.getName().equals(base) && !inNether && !inEnd) return new Target(null, 0, true, "");   // Spawnwelt: keine Portale
        if (end) {
            if (inEnd) {
                Location spawn = plugin.modes().spawnOf(ModeService.HARDCORE);
                return spawn == null ? new Target(null, 0, true, "") : new Target(spawn, 0, false, "");
            }
            World t = Bukkit.getWorld(WorldService.endOf(base));
            if (t == null || inNether) return new Target(null, 0, true, "Das End ist im Hardcore SMP noch nicht eingerichtet.");
            platform(t);
            return new Target(new Location(t, 100.5, 49, 0.5, 90f, 0f), 0, false, "");
        }
        if (inEnd) return new Target(null, 0, true, "");
        World t = Bukkit.getWorld(inNether ? base : WorldService.netherOf(base));
        if (t == null) return new Target(null, 0, true, "Der Nether ist im Hardcore SMP noch nicht eingerichtet.");
        double f = inNether ? 8.0 : 1.0 / 8.0;
        double y = Math.max(t.getMinHeight() + 2, Math.min(from.getY(), (inNether ? t.getMaxHeight() : 126) - 4));
        return new Target(new Location(t, from.getX() * f, y, from.getZ() * f, from.getYaw(), from.getPitch()), inNether ? 128 : 16, false, "");
    }

    /** Plattform im End wie in Vanilla: 5 × 5 Obsidian, darüber drei Blöcke Luft. */
    private static void platform(World end) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                end.getBlockAt(100 + dx, 48, dz).setType(Material.OBSIDIAN, false);
                for (int dy = 1; dy <= 3; dy++) end.getBlockAt(100 + dx, 48 + dy, dz).setType(Material.AIR, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        Target t = target(e.getFrom(), e.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL);
        if (t == null) return;
        if (t.cancel()) {
            e.setCancelled(true);
            if (!t.hint().isEmpty()) hint(e.getPlayer(), HardcoreService.TAG + "<red>" + t.hint());
            return;
        }
        e.setTo(t.to());
        if (t.search() > 0) {
            e.setSearchRadius(t.search());
            e.setCanCreatePortal(true);
        } else {
            e.setCanCreatePortal(false);
        }
    }

    /** Tiere, Items und Loren reisen genauso (sonst landen sie in den Welten des SMP). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityPortal(EntityPortalEvent e) {
        Target t = target(e.getFrom(), e.getFrom().getBlock().getType() == Material.END_PORTAL);
        if (t == null) return;
        if (t.cancel()) {
            e.setCancelled(true);
            return;
        }
        e.setTo(t.to());
        if (t.search() > 0) e.setSearchRadius(t.search());
    }
}
