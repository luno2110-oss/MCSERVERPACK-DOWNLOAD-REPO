package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.CasinoService;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.RegionService;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Casino auch im SMP (Luca 21.12.: „Gleiches Gebäude“): SMP-Spieler kommen mit /casino in das Casino in der
 * Survival-Welt, behalten ihr SMP-Inventar und spielen mit ihrem eigenen SMP-Chip-Konto. Damit sie mit SMP-Sachen nicht
 * in Survival spielen, bleiben sie auf dem Casino-Gelände (Regionen casino, casino-test und die VIP-Lounge): an der
 * Grenze ist Schluss, wer doch draußen landet, steht wieder am Casino-Eingang. Zurück geht es mit /spawn.
 */
public final class SmpCasinoGuard implements Listener {

    private final KubyPlugins plugin;
    private final Map<UUID, Long> told = new HashMap<>();

    public SmpCasinoGuard(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private String[] regions() {
        return new String[]{CasinoService.REGION, CasinoService.TEST_REGION,
                plugin.getConfig().getString("casino.vip.region", "casino-vip")};
    }

    /** Welt des Casinos (Welt einer der Casino-Regionen). */
    private boolean casinoWorld(Location l) {
        if (l == null || l.getWorld() == null || plugin.regions() == null) return false;
        for (String id : regions()) {
            RegionService.Region r = plugin.regions().find(id);
            if (r != null && r.world().equals(l.getWorld().getName())) return true;
        }
        return false;
    }

    private boolean inCasino(Location l) {
        CasinoService cs = plugin.casino();
        if (cs == null) return false;
        for (String id : regions()) if (cs.inRegion(id, l)) return true;
        return false;
    }

    /** SMP-Spieler (ohne Team) außerhalb des Casino-Geländes in der Casino-Welt. */
    private boolean outside(Player p, Location l) {
        if (p.hasPermission("kuby.admin")) return false;
        if (!ModeService.SMP.equals(plugin.modes().modeOf(p.getUniqueId()))) return false;
        return casinoWorld(l) && !inCasino(l);
    }

    private void tell(Player p) {
        long now = System.currentTimeMillis();
        Long last = told.get(p.getUniqueId());
        if (last != null && now - last < 4000) return;
        told.put(p.getUniqueId(), now);
        Msg.send(p, "<#F0A050><b>CASINO</b> <dark_gray>▶ <gray>Als SMP-Spieler bleibst du im Casino. Zurück ins SMP: "
                + "<click:run_command:'/spawn'><white><u>/spawn</u></white></click>");
    }

    /** Eingang des Casinos, das gerade offen ist; null, wenn er fehlt oder selbst nicht auf dem Gelände liegt. */
    private Location entrance() {
        CasinoService cs = plugin.casino();
        if (cs == null) return null;
        Location t = cs.betaMode() ? cs.testSpawn() : cs.spawn();
        return t != null && inCasino(t) ? t : null;
    }

    private void bounce(Player p) {
        if (!p.isOnline() || !outside(p, p.getLocation())) return;
        Location t = entrance();
        if (t == null) t = plugin.modes().spawnOf(ModeService.SMP);
        if (t == null) return;
        de.kuby.kubyplugins.util.Teleports.free(p).teleport(t);
        tell(p);
    }

    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent e) {
        told.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onMove(PlayerMoveEvent e) {
        Location to = e.getTo();
        Location from = e.getFrom();
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY() && from.getBlockZ() == to.getBlockZ()) return;
        Player p = e.getPlayer();
        if (!outside(p, to)) return;
        if (!outside(p, from)) {
            e.setCancelled(true);                       // an der Grenze stehen bleiben
            tell(p);
        } else {
            bounce(p);
        }
    }

    /** Nach jedem Teleport einen Tick später prüfen (dann ist ein Moduswechsel schon durch). */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> bounce(p), 2L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> bounce(p), 20L);
    }
}
