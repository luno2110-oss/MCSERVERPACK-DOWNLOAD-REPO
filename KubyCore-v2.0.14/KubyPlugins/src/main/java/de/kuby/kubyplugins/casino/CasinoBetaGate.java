package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.CasinoService;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Beta-Modus (v2.07): das Casino-Gebäude (Region casino) ist noch eine Baustelle. Spieler ohne kuby.admin oder
 * kuby.casino.bau (LuckPerms-Gruppe builder) kommen nicht hinein: Laufen und Teleportieren in die Region werden
 * abgebrochen, wer schon drin steht, landet im Test-Casino (oder bleibt stehen, wenn es keins gibt).
 */
public final class CasinoBetaGate implements Listener {

    private final KubyPlugins plugin;
    private final Map<UUID, Long> told = new HashMap<>();

    public CasinoBetaGate(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private boolean blocked(Player p, Location to) {
        CasinoService cs = plugin.casino();
        if (cs == null || !cs.betaMode()) return false;
        if (p.hasPermission("kuby.admin") || p.hasPermission("kuby.casino.bau")) return false;
        return cs.inRegion(CasinoService.REGION, to);
    }

    private void tell(Player p) {
        long now = System.currentTimeMillis();
        Long last = told.get(p.getUniqueId());
        if (last != null && now - last < 4000) return;
        told.put(p.getUniqueId(), now);
        Msg.send(p, "<#F0A050><b>CASINO</b> <dark_gray>▶ <gray>Hier wird noch gebaut. In der Beta spielst du im Test-Casino: "
                + "<click:run_command:'/casino'><white><u>/casino</u></white></click>");
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onMove(PlayerMoveEvent e) {
        Location to = e.getTo();
        Location from = e.getFrom();
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY() && from.getBlockZ() == to.getBlockZ()) return;
        Player p = e.getPlayer();
        if (!blocked(p, to)) return;
        if (!blocked(p, from)) {
            e.setCancelled(true);                       // an der Grenze stehen bleiben
        } else {
            Location t = plugin.casino().testSpawn();  // schon drin (z. B. eingeloggt): hinaus ins Test-Casino
            if (t != null) de.kuby.kubyplugins.util.Teleports.free(p).teleport(t);
        }
        tell(p);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getTo() == null || !blocked(e.getPlayer(), e.getTo())) return;
        e.setCancelled(true);
        tell(e.getPlayer());
    }
}
