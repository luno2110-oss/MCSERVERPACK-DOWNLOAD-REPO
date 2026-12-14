package de.kuby.kubyplugins.util;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

public final class Teleports {

    private Teleports() {}

    /** Teleport nach Wartezeit. Wer sich in dieser Zeit bewegt, wird abgebrochen. */
    public static void delayed(KubyPlugins plugin, Player player, Location target, String label) {
        delayed(plugin, player, () -> target, label);
    }

    /** Wie oben, das Ziel wird aber erst nach der Wartezeit bestimmt (z. B. ein Spieler, der weiterläuft). Null bricht ab. */
    public static void delayed(KubyPlugins plugin, Player player, java.util.function.Supplier<Location> where, String label) {
        if (plugin.pvp().inCombat(player.getUniqueId())) {
            Msg.send(player, "<red>Im Kampf kannst du nicht teleportieren.");
            return;
        }
        if (plugin.pvp().isDueling(player.getUniqueId())) {
            Msg.send(player, "<red>Im Duell kannst du nicht teleportieren.");
            return;
        }
        int delay = plugin.getConfig().getInt("homes.teleport-delay-seconds", 3);
        Location start = player.getLocation();
        Msg.send(player, "<gray>Teleport zu <white>" + label + " <gray>in <white>" + delay
                + "s<gray>, bleib stehen...");

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (plugin.pvp().inCombat(player.getUniqueId()) || plugin.pvp().isDueling(player.getUniqueId())) {
                Msg.send(player, "<red>Teleport abgebrochen, du bist in einen Kampf geraten.");
                return;
            }
            Location now = player.getLocation();
            boolean moved = start.getWorld() != now.getWorld() || start.distanceSquared(now) > 0.25;
            if (moved) {
                Msg.send(player, "<red>Teleport abgebrochen, du hast dich bewegt.");
                return;
            }
            Location target = where.get();
            if (target == null) return;
            if (plugin.modes().crossesMode(player.getUniqueId(), target.getWorld())) {
                Msg.send(player, "<red>Das Ziel liegt in einem anderen Spielmodus. Wechsle zuerst mit /modus dorthin.");
                return;
            }
            Location before = player.getLocation();
            free(player).teleportAsync(target).thenAccept(ok -> {
                if (!ok) {
                    Msg.send(player, "<red>Teleport hat nicht geklappt, versuch es gleich nochmal.");
                    return;
                }
                plugin.teleportFx().play(player, before);
                plugin.teleportFx().play(player, target);
                Msg.send(player, "<green>Teleportiert!");
            });
        }, delay * 20L);
    }

    /**
     * Setzt Anzeigen ab, die auf dem Spieler reiten (Hut, Team-Marker, Admin-Schild). Paper teleportiert Spieler mit
     * Mitfahrern nicht in eine andere Welt: der Teleport schlägt dann still fehl. Die Dienste setzen ihre Anzeige im
     * nächsten Tick wieder auf. Gibt den Spieler zurück, damit es vor jeden Teleport passt: free(p).teleport(ziel).
     */
    public static Player free(Player p) {
        for (org.bukkit.entity.Entity e : p.getPassengers()) {
            if (e instanceof org.bukkit.entity.Display) p.removePassenger(e);
        }
        return p;
    }

    public static void spawn(KubyPlugins plugin, Player player) {
        org.bukkit.Location target = plugin.modes().spawnOf(plugin.modes().modeOf(player.getUniqueId()));
        if (target == null) {
            Msg.send(player, "<red>Der Spawn für diesen Modus ist noch nicht eingerichtet.");
            return;
        }
        delayed(plugin, player, target, "Spawn");
    }

    public static void randomTeleport(KubyPlugins plugin, Player player) {
        World world = rtpWorld(plugin, player);
        if (world == null) {
            Msg.send(player, "<red>Welt nicht gefunden.");
            return;
        }
        boolean nether = world.getEnvironment() == World.Environment.NETHER, end = world.getEnvironment() == World.Environment.THE_END;
        int radius = nether ? plugin.getConfig().getInt("rtp.nether-radius", 1000)
                : end ? plugin.getConfig().getInt("rtp.end-radius", 1500) : plugin.getConfig().getInt("rtp.radius", 5000);
        int tries = end ? 30 : nether ? 20 : 10;
        for (int attempt = 0; attempt < tries; attempt++) {
            int x = ThreadLocalRandom.current().nextInt(-radius, radius);
            int z = ThreadLocalRandom.current().nextInt(-radius, radius);
            Location loc = nether ? findSafeNether(world, x, z) : findSafe(world, x, z);
            if (loc != null) {
                delayed(plugin, player, loc, "Zufallsort");
                return;
            }
        }
        Msg.send(player, "<red>Kein sicherer Ort gefunden, versuch es nochmal.");
    }

    /**
     * Welt für /rtp (Bug-Meldung 14.12.2026: im Nether landete man in der Oberwelt): steht der Spieler im Nether oder End
     * seines Modus (Weltname beginnt mit der Modus-Welt, z. B. smp_nether), bleibt er in dieser Dimension. Sonst die
     * Oberwelt des Modus.
     */
    public static World rtpWorld(KubyPlugins plugin, Player player) {
        String base = plugin.modes().worldOf(plugin.modes().modeOf(player.getUniqueId()));
        World here = player.getWorld();
        if (here.getEnvironment() != World.Environment.NORMAL && here.getName().startsWith(base)) return here;
        return Bukkit.getWorld(base);
    }

    /** Nether: von oben nach unten unter der Decke suchen, Füße und Kopf frei, fester Boden ohne Lava, Magma oder Feuer. */
    static Location findSafeNether(World world, int x, int z) {
        world.getChunkAt(new Location(world, x, 64, z)).load(true);
        int top = Math.min(world.getMaxHeight(), 127) - 3;
        for (int y = top; y > world.getMinHeight() + 5; y--) {
            Material feet = world.getType(x, y, z), head = world.getType(x, y + 1, z), ground = world.getType(x, y - 1, z);
            if (!feet.isAir() || !head.isAir()) continue;
            if (!ground.isSolid() || ground == Material.MAGMA_BLOCK || ground == Material.BEDROCK || ground == Material.CACTUS) continue;
            if (world.getType(x, y - 2, z) == Material.LAVA && !ground.isOccluding()) continue;
            return new Location(world, x + 0.5, y, z + 0.5);
        }
        return null;
    }

    /** Zufälliger sicherer Ort ohne Teleport, z. B. für Duo-RTP. Null, wenn keiner gefunden wurde. */
    public static Location randomSafeLocation(KubyPlugins plugin) {
        World world = Bukkit.getWorld(plugin.getConfig().getString("rtp.world", "world"));
        if (world == null) return null;
        int radius = plugin.getConfig().getInt("rtp.radius", 5000);
        for (int attempt = 0; attempt < 10; attempt++) {
            int x = ThreadLocalRandom.current().nextInt(-radius, radius);
            int z = ThreadLocalRandom.current().nextInt(-radius, radius);
            Location loc = findSafe(world, x, z);
            if (loc != null) return loc;
        }
        return null;
    }

    private static Location findSafe(World world, int x, int z) {
        world.getChunkAt(new Location(world, x, 64, z)).load(true);
        int y = world.getHighestBlockYAt(x, z);
        Material ground = world.getType(x, y, z);
        if (!ground.isSolid() || ground == Material.CACTUS
                || ground == Material.MAGMA_BLOCK || ground.name().endsWith("LEAVES")) {
            return null;
        }
        return new Location(world, x + 0.5, y + 1, z + 0.5);
    }
}
