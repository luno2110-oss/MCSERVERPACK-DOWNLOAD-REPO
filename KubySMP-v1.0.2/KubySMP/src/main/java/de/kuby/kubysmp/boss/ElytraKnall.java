package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Elytra-Überschall (Luca 21.12.2026): wer mit der Elytra schneller fliegt als elytra-knall.tempo (Blöcke pro Sekunde,
 * Standard 38, mit Rakete geradeaus sind es etwa 33), durchbricht die Schallmauer: Knall, Schallwelle und Ringe wie beim
 * Seelenbogen III. Solange man so schnell bleibt, zieht eine Dampfspur hinterher. Neu knallen kann es erst, wenn man
 * unter 80 % des Tempos gefallen ist und 3 Sekunden vergangen sind. Das Tempo wird aus der Strecke je Tick gemessen
 * (die Server-Geschwindigkeit von Spielern stimmt im Flug nicht).
 */
public final class ElytraKnall {

    public static final String CFG_TEMPO = "elytra-knall.tempo", CFG_AN = "elytra-knall.an";

    private final KubyPlugins core;
    private final JavaPlugin plugin;
    private final Map<UUID, Location> zuletzt = new HashMap<>();
    private final Map<UUID, Integer> schnell = new HashMap<>();   // Ticks am Stück über dem Tempo
    private final Map<UUID, Boolean> scharf = new HashMap<>();    // darf wieder knallen
    private final Map<UUID, Long> sperre = new HashMap<>();

    public ElytraKnall(KubyPlugins core, JavaPlugin plugin) {
        this.core = core;
        this.plugin = plugin;
        core.getConfig().addDefault(CFG_TEMPO, 38L);
        core.getConfig().addDefault(CFG_AN, true);
    }

    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 20L, 1L);
    }

    private void tick() {
        if (!core.getConfig().getBoolean(CFG_AN, true)) return;
        double grenze = Math.max(10, Math.min(200, core.getConfig().getLong(CFG_TEMPO, 38))) / 20.0;   // Blöcke je Tick
        long jetzt = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (!p.isGliding()) {
                zuletzt.remove(id);
                schnell.remove(id);
                scharf.put(id, true);
                continue;
            }
            Location jetztOrt = p.getLocation();
            Location vorher = zuletzt.put(id, jetztOrt.clone());
            if (vorher == null || vorher.getWorld() != jetztOrt.getWorld()) continue;
            Vector weg = jetztOrt.toVector().subtract(vorher.toVector());
            double tempo = weg.length();
            if (tempo > 12) continue;   // Teleport, kein Flug
            if (tempo < grenze * 0.8) {
                schnell.remove(id);
                scharf.put(id, true);
                continue;
            }
            if (tempo < grenze) {
                schnell.remove(id);
                continue;
            }
            int n = schnell.merge(id, 1, Integer::sum);
            Vector vor = weg.clone().normalize();
            // Dampfspur, solange man über der Schallmauer bleibt
            if (n % 2 == 0) {
                Location hinten = jetztOrt.clone().add(0, 0.5, 0).subtract(vor.clone().multiply(1.2));
                p.getWorld().spawnParticle(Particle.CLOUD, hinten, 3, 0.25, 0.25, 0.25, 0.01, null, true);
                p.getWorld().spawnParticle(Particle.END_ROD, hinten, 1, 0.2, 0.2, 0.2, 0.01, null, true);
            }
            // zwei Ticks am Stück schnell genug, scharf und nicht gesperrt: Knall
            if (n >= 2 && scharf.getOrDefault(id, true) && sperre.getOrDefault(id, 0L) <= jetzt) {
                scharf.put(id, false);
                sperre.put(id, jetzt + 3000);
                Location ort = jetztOrt.clone().add(0, 0.6, 0).subtract(vor.clone().multiply(1.5));
                SeelenBogen.schockwelle(plugin, ort, vor, 1.3);
            }
        }
        zuletzt.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
    }
}
