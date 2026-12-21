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
        int delay = Math.max(0, plugin.getConfig().getInt("homes.teleport-delay-seconds", 3));
        Location start = player.getLocation();
        int total = delay * 20;
        // Wartezeit hörbar und sichtbar (Luca 21.12.): Zahnrad-Klacken, Partikel in der Form des Effekts, Leiste
        java.util.UUID id = player.getUniqueId();
        Integer old = RUNNING.remove(id);
        if (old != null) Bukkit.getScheduler().cancelTask(old);
        int[] tick = {0};
        int task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Integer me = RUNNING.get(id);
            if (!player.isOnline()) {
                stop(id, me);
                return;
            }
            if (plugin.pvp().inCombat(id) || plugin.pvp().isDueling(id)) {
                stop(id, me);
                plugin.teleportFx().cancelSound(player);
                player.sendActionBar(Msg.parse("<red>Teleport abgebrochen: Kampf"));
                Msg.send(player, "<red>Teleport abgebrochen, du bist in einen Kampf geraten.");
                return;
            }
            Location now = player.getLocation();
            if (start.getWorld() != now.getWorld() || start.distanceSquared(now) > 0.25) {
                stop(id, me);
                plugin.teleportFx().cancelSound(player);
                player.sendActionBar(Msg.parse("<red>Teleport abgebrochen: du hast dich bewegt"));
                return;
            }
            int t = tick[0]++;
            if (t < total) {
                plugin.teleportFx().charge(player, start, t, total);
                if (t % 2 == 0) player.sendActionBar(Msg.parse(bar(label, t, total)));
                return;
            }
            stop(id, me);
            plugin.teleportFx().chime(player);
            finish(plugin, player, where);
        }, 0L, 1L).getTaskId();
        RUNNING.put(id, task);
    }

    /** Laufende Wartezeiten je Spieler (ein neuer Teleport ersetzt den alten). */
    private static final java.util.Map<java.util.UUID, Integer> RUNNING = new java.util.concurrent.ConcurrentHashMap<>();

    private static void stop(java.util.UUID id, Integer task) {
        if (task == null) return;
        RUNNING.remove(id, task);
        Bukkit.getScheduler().cancelTask(task);
    }

    /** „Teleport zu Home  ■■■■■□□□□□  1,4 s“ */
    private static String bar(String label, int t, int total) {
        int n = 12, full = (int) Math.round(n * t / (double) total);
        String left = String.format(java.util.Locale.GERMANY, "%.1f", (total - t) / 20.0);
        return "<gray>Teleport zu <white>" + Msg.escape(label) + "  <#7FE6E0>" + "■".repeat(full) + "<dark_gray>"
                + "■".repeat(n - full) + "  <white>" + left + " s <dark_gray>· bleib stehen";
    }

    private static void finish(KubyPlugins plugin, Player player, java.util.function.Supplier<Location> where) {
        {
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
                player.sendActionBar(Msg.parse("<green>Teleportiert!"));
            });
        }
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

    /** Dimensionen für das RTP-Menü (/rtp, Luca 21.12.2026). */
    public enum Dim { OVERWORLD, NETHER, END }

    /** Welt der Dimension im Modus des Spielers (Oberwelt = Modus-Welt, Nether/End = Welt wie smp_nether); null = gibt es nicht. */
    public static World dimWorld(KubyPlugins plugin, Player player, Dim d) {
        String base = plugin.modes().worldOf(plugin.modes().modeOf(player.getUniqueId()));
        if (base == null) return null;
        if (d == Dim.OVERWORLD) return Bukkit.getWorld(base);
        World.Environment env = d == Dim.NETHER ? World.Environment.NETHER : World.Environment.THE_END;
        World best = null;
        for (World w : Bukkit.getWorlds()) {
            if (w.getEnvironment() != env || !w.getName().startsWith(base)) continue;
            if (best == null || w.getName().length() < best.getName().length()) best = w;
        }
        return best;
    }

    /**
     * RTP in eine gewählte Dimension. Im End landet man bei einer Endstadt (Luca: „Der RTP im End wäre dann bei den End
     * Citys“): zufällige Richtung in den äußeren Inseln, nächste Endstadt suchen, daneben auf Endstein landen.
     */
    public static void randomTeleport(KubyPlugins plugin, Player player, Dim d) {
        World world = dimWorld(plugin, player, d);
        if (world == null) {
            Msg.send(player, "<red>Diese Dimension gibt es in deinem Modus nicht.");
            return;
        }
        if (d == Dim.END) {
            player.sendActionBar(Msg.parse("<#C9A6FF>Suche eine Endstadt …"));
            Location loc = findEndCity(world, plugin.getConfig().getInt("rtp.end-city-radius", 4000));
            if (loc == null) {
                Msg.send(player, "<red>Keine Endstadt gefunden, versuch es nochmal.");
                return;
            }
            delayed(plugin, player, loc, "Endstadt");
            return;
        }
        randomTeleport(plugin, player, world);
    }

    /** Endstadt suchen und daneben einen sicheren Platz auf Endstein (nicht auf dem Turm) nehmen. */
    static Location findEndCity(World world, int radius) {
        java.util.concurrent.ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 4; attempt++) {
            double a = r.nextDouble(Math.PI * 2);
            int dist = r.nextInt(1300, Math.max(1400, radius));
            Location origin = new Location(world, Math.cos(a) * dist, 64, Math.sin(a) * dist);
            org.bukkit.util.StructureSearchResult res = world.locateNearestStructure(origin,
                    org.bukkit.generator.structure.Structure.END_CITY, 24, false);
            if (res == null) continue;
            Location c = res.getLocation();
            Location fallback = null;
            for (int ring = 14; ring <= 42; ring += 7) {
                for (int k = 0; k < 12; k++) {
                    double b = k * Math.PI / 6 + ring;
                    int x = c.getBlockX() + (int) Math.round(Math.cos(b) * ring), z = c.getBlockZ() + (int) Math.round(Math.sin(b) * ring);
                    Location loc = findSafe(world, x, z);
                    if (loc == null) continue;
                    if (world.getType(loc.getBlockX(), loc.getBlockY() - 1, loc.getBlockZ()) == Material.END_STONE) {
                        loc.setDirection(c.toVector().subtract(loc.toVector()).setY(0));
                        return loc;
                    }
                    if (fallback == null) fallback = loc;
                }
            }
            if (fallback != null) return fallback;
        }
        return null;
    }

    public static void randomTeleport(KubyPlugins plugin, Player player) {
        World world = rtpWorld(plugin, player);
        if (world == null) {
            Msg.send(player, "<red>Welt nicht gefunden.");
            return;
        }
        randomTeleport(plugin, player, world);
    }

    private static void randomTeleport(KubyPlugins plugin, Player player, World world) {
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
