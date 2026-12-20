package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.service.ModeService;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Beschwörungs-Altar aus der Creepypasta (Luca 20.12.2026): bemooster Bruchstein in der Mitte, darauf Netherrack,
 * ringsum 8 Goldblöcke, auf den Goldblöcken im Norden, Süden, Osten und Westen je eine Redstone-Fackel. Wird das
 * Netherrack angezündet, beginnt das Ritual (Gumbos Map musste dafür den Bruchstein in einen Kaktus verwandeln, das
 * Plugin prüft den Altar direkt). Nur im SMP.
 */
public final class BossAltar {

    private static final int[][] RING = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] FACKEL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final BossArena arena;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private boolean ritual;

    public BossAltar(BossArena arena) {
        this.arena = arena;
    }

    /** Ist das Feuer an dieser Stelle auf einem richtigen Altar? */
    public static boolean istAltar(Block feuer) {
        Block nether = feuer.getRelative(0, -1, 0);
        Block mitte = feuer.getRelative(0, -2, 0);
        if (nether.getType() != Material.NETHERRACK || mitte.getType() != Material.MOSSY_COBBLESTONE) return false;
        for (int[] o : RING) if (mitte.getRelative(o[0], 0, o[1]).getType() != Material.GOLD_BLOCK) return false;
        for (int[] o : FACKEL) if (mitte.getRelative(o[0], 1, o[1]).getType() != Material.REDSTONE_TORCH) return false;
        return true;
    }

    /** Vom Listener: Feuer wurde gelegt. True, wenn das Ritual beginnt. */
    public boolean angezuendet(Block feuer, Player wer) {
        World w = feuer.getWorld();
        if (arena.istArena(w) || !arena.core().modes().belongsTo(ModeService.SMP, w)) return false;
        if (!istAltar(feuer)) return false;
        if (ritual || arena.kampf() != null) {
            if (wer != null) wer.sendActionBar(mm.deserialize("<gray>Herobrine ist gerade woanders beschäftigt …"));
            return false;
        }
        if (!arena.arenaDatei().isFile() && !arena.arenaGesetzt()) {
            if (wer != null) wer.sendMessage(mm.deserialize("<red>Der Altar bleibt stumm. <gray>(Admin: Arena-Datei fehlt in plugins/KubySMP/boss/)"));
            return false;
        }
        ritual(feuer.getLocation().add(0.5, 0, 0.5));
        return true;
    }

    /** Herausfordern ohne Altar (für Sieger): Ritual dort, wo der Spieler steht. Null = ok, sonst Fehlertext. */
    public String herausfordern(Player p) {
        return herausfordern(p, Schwierigkeit.MITTEL);
    }

    /** Herausfordern aus dem Boss-Menü mit gewählter Schwierigkeit (Luca 20.12.2026). */
    public String herausfordern(Player p, Schwierigkeit d) {
        if (arena.istArena(p.getWorld()) || !arena.core().modes().belongsTo(ModeService.SMP, p.getWorld()))
            return "Herobrine kann man nur im SMP herausfordern.";
        if (ritual || arena.kampf() != null) return "Herobrine kämpft gerade schon.";
        if (!arena.arenaDatei().isFile() && !arena.arenaGesetzt()) return "Die Arena fehlt noch (Admin).";
        ritual(p.getLocation().clone(), d);
        return null;
    }

    /** Ritual: Blitz, Flammen-Spirale steigt in den Himmel, alle in der Nähe schweben, werden blind und verschwinden. */
    public void ritual(Location feuer) {
        ritual(feuer, Schwierigkeit.MITTEL);
    }

    public void ritual(Location feuer, Schwierigkeit stufe) {
        ritual = true;
        World w = feuer.getWorld();
        w.strikeLightningEffect(feuer);
        for (Player p : nah(feuer)) {
            p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1f, 0.6f);
            p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, 1f, 0.6f);
        }
        arena.plugin().getLogger().info("[Boss] Herobrine-Ritual bei " + w.getName() + " " + feuer.getBlockX() + " " + feuer.getBlockY() + " " + feuer.getBlockZ());
        Color orange = Color.fromRGB(0xFFCF87), rot = Color.fromRGB(0xFF2B2B), glut = Color.fromRGB(0xFF9A26);
        new BukkitRunnable() {
            int i = 0;
            double hoehe = 0, winkel = 0;

            @Override
            public void run() {
                hoehe += 0.5;
                winkel += Math.toRadians(10);
                Location kern = feuer.clone().add(0, 2, 0);
                Location spirale = feuer.clone().add(Math.cos(winkel) * 2, hoehe, Math.sin(winkel) * 2);
                w.spawnParticle(Particle.FLAME, spirale, 40, 0, 0, 0, 0.03, null, true);
                w.spawnParticle(Particle.DUST_COLOR_TRANSITION, spirale, 10, 0.2, 0.2, 0.2, 0, new Particle.DustTransition(orange, glut, 1f), true);
                if (i % 2 == 0) w.spawnParticle(Particle.DUST_COLOR_TRANSITION, kern, 120, 0.3, 30, 0.3, 0, new Particle.DustTransition(glut, rot, 3f), true);
                if (i % 10 == 0) {
                    w.playSound(kern, Sound.AMBIENT_CAVE, 6f, 0.6f);
                    w.spawnParticle(Particle.FLASH, kern, 1, 0, 0, 0, 0, Color.fromRGB(0xFF9233), true);
                }
                List<Player> ps = nah(feuer);
                if (i % 3 == 0) for (Player p : ps) BossArena.ominoes(p);
                // beim Aufsteigen dichter: Wirbel aus ominösen Partikeln um jeden Spieler (Luca 20.12.)
                if (hoehe >= 55) for (Player p : ps) aufstieg(p, i);
                if (hoehe >= 60 && hoehe < 60.5) for (Player p : ps) {
                    p.getWorld().spawnParticle(Particle.TRIAL_SPAWNER_DETECTION, p.getLocation(), 50, 2, 2, 2, 0);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 60, 9, true, false, false));
                }
                if (hoehe >= 75 && hoehe < 75.5) for (Player p : ps)
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0, true, false, false));
                if (hoehe >= 80) {
                    cancel();
                    Block f = feuer.getBlock();
                    if (f.getType() == Material.FIRE) f.setType(Material.AIR);
                    List<Player> rein = new ArrayList<>(ps);
                    for (Player p : rein) {
                        p.playSound(p.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 1f, 0.5f);
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 200, 0, true, false, false));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, true, false, false));
                    }
                    ritual = false;
                    String err = arena.starte(rein, stufe);
                    if (err != null) for (Player p : rein) p.sendMessage(mm.deserialize("<red>" + err));
                }
                i++;
            }
        }.runTaskTimer(arena.plugin(), 10L, 1L);
    }

    private static void aufstieg(Player p, int i) {
        Location l = p.getLocation();
        World w = l.getWorld();
        for (int k = 0; k < 3; k++) {
            double a = Math.toRadians(i * 24 + k * 120);
            for (double y = 0; y < 2.4; y += 0.6) {
                double aa = a + y * 1.3;
                w.spawnParticle(Particle.TRIAL_SPAWNER_DETECTION_OMINOUS, l.clone().add(Math.cos(aa) * 1.1, y, Math.sin(aa) * 1.1), 1, 0, 0, 0, 0, null, true);
            }
        }
        w.spawnParticle(Particle.SOUL_FIRE_FLAME, l.clone().add(0, -0.3, 0), 6, 0.4, 0.1, 0.4, 0.02, null, true);
        if (i % 4 == 0) w.spawnParticle(Particle.TRIAL_SPAWNER_DETECTION_OMINOUS, l.clone().add(0, 1, 0), 25, 0.8, 1, 0.8, 0.05, null, true);
    }

    /** Spieler im Umkreis von 40 Blöcken um den Altar (die mit in die Arena kommen). */
    private List<Player> nah(Location l) {
        List<Player> out = new ArrayList<>();
        for (Player p : l.getWorld().getPlayers())
            if (!p.isDead() && p.getGameMode() != org.bukkit.GameMode.SPECTATOR && p.getLocation().distanceSquared(l) <= 40 * 40) out.add(p);
        return out;
    }
}
