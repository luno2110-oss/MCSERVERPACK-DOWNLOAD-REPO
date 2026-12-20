package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.service.ModeService;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Herobrine stalkt (Luca 20.12.2026, nach Gumbos Map): Wer Herobrine noch nicht besiegt hat, erlebt im SMP-Oberwelt ab
 * und zu einen Spuk. In der Map passierte das alle 45 Sekunden; hier im Schnitt etwa alle 30 bis 60 Minuten, nachts
 * doppelt so oft, mindestens 10 Minuten Abstand. Alle Spuk-Arten der Map:
 * <pre>
 * starren   Herobrine steht 25–35 Blöcke entfernt und starrt dich an. Schaust du hin: weg, kurz blind.
 * blitz     Blitz schlägt neben dir ein.
 * blaetter  natürliche Blätter um dich verschwinden (kommen nach 3 Minuten wieder, Spieler-Blätter bleiben).
 * dunkel    Dunkelheit und Höhlengeräusch.
 * wither    Blindheit, Wither und Höhlengeräusch (in der Map tödlich, hier mild).
 * schreck   Jumpscare: blind, Mellohi, Herobrine steht direkt vor dir, Wither-Schrei.
 * doppel    Jumpscare: Doppelgänger von dir stehen im Dunkeln um dich herum.
 * </pre>
 * Herobrine sieht dabei nur der betroffene Spieler.
 */
public final class Stalker {

    public static final List<String> ARTEN = List.of("starren", "blitz", "blaetter", "dunkel", "wither", "schreck", "doppel");
    private static final Map<String, Integer> GEWICHT = new LinkedHashMap<>();

    static {
        GEWICHT.put("starren", 34);
        GEWICHT.put("blitz", 12);
        GEWICHT.put("blaetter", 10);
        GEWICHT.put("dunkel", 14);
        GEWICHT.put("wither", 10);
        GEWICHT.put("schreck", 10);
        GEWICHT.put("doppel", 10);
    }

    private final BossArena arena;
    private final Map<UUID, Long> zuletzt = new HashMap<>();
    private final List<Mannequin> geister = new ArrayList<>();
    private final List<Runnable> rueckbau = new ArrayList<>();

    public Stalker(BossArena arena) {
        this.arena = arena;
        new BukkitRunnable() {
            @Override
            public void run() {
                runde();
            }
        }.runTaskTimer(arena.plugin(), 1200L, 1200L);
    }

    /** Einmal pro Minute: jeder passende Spieler hat eine kleine Chance auf einen Spuk. */
    private void runde() {
        long jetzt = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!passt(p)) continue;
            Long z = zuletzt.get(p.getUniqueId());
            if (z != null && jetzt - z < 10 * 60_000L) continue;
            long zeit = p.getWorld().getTime();
            boolean nacht = zeit > 13000 && zeit < 23000;
            if (ThreadLocalRandom.current().nextInt(nacht ? 25 : 50) != 0) continue;
            spuk(p, null);
        }
    }

    private boolean passt(Player p) {
        World w = p.getWorld();
        return w.getEnvironment() == World.Environment.NORMAL && !arena.istArena(w)
                && arena.core().modes().belongsTo(ModeService.SMP, w)
                && ModeService.SMP.equals(arena.core().modes().modeOf(p.getUniqueId()))
                && p.getGameMode() != org.bukkit.GameMode.SPECTATOR && !p.isDead()
                && !arena.hatBesiegt(p.getUniqueId());
    }

    /** Spuk auslösen (art null = zufällig). Gibt die Art zurück. */
    public String spuk(Player p, String art) {
        if (art == null) {
            int sum = GEWICHT.values().stream().mapToInt(Integer::intValue).sum(), r = ThreadLocalRandom.current().nextInt(sum);
            for (Map.Entry<String, Integer> e : GEWICHT.entrySet()) {
                r -= e.getValue();
                if (r < 0) {
                    art = e.getKey();
                    break;
                }
            }
        }
        zuletzt.put(p.getUniqueId(), System.currentTimeMillis());
        switch (art) {
            case "blitz" -> blitz(p);
            case "blaetter" -> blaetter(p);
            case "dunkel" -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 100, 0, true, false, false));
                hoehle(p);
            }
            case "wither" -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0, true, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 0, true, false, false));
                hoehle(p);
            }
            case "schreck" -> schreck(p);
            case "doppel" -> doppel(p);
            default -> {
                art = "starren";
                starren(p);
            }
        }
        return art;
    }

    // ---------- Spuk-Arten ----------

    /** Herobrine starrt aus der Ferne. Schaut der Spieler genau hin, ist er weg und der Spieler kurz blind. */
    private void starren(Player p) {
        Location ort = null;
        for (int v = 0; v < 12 && ort == null; v++) {
            double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2), d = 25 + ThreadLocalRandom.current().nextDouble(10);
            Location l = p.getLocation().clone().add(Math.cos(a) * d, 0, Math.sin(a) * d);
            Block top = p.getWorld().getHighestBlockAt(l);
            if (top.isLiquid() || Math.abs(top.getY() - p.getLocation().getY()) > 20) continue;
            ort = top.getLocation().add(0.5, 1, 0.5);
        }
        if (ort == null) return;
        Mannequin m = geist(p, ort, "MHF_Herobrine");
        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (!m.isValid() || !p.isOnline() || !p.getWorld().equals(m.getWorld()) || i++ > 1800
                        || p.getLocation().distanceSquared(m.getLocation()) > 80 * 80) {
                    weg(m);
                    cancel();
                    return;
                }
                Location l = m.getLocation();
                l.setDirection(p.getEyeLocation().toVector().subtract(m.getEyeLocation().toVector()));
                m.teleport(l);
                Vector zu = m.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector());
                if (i > 10 && zu.normalize().dot(p.getEyeLocation().getDirection()) > 0.993 && p.hasLineOfSight(m)) {
                    weg(m);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, true, false, false));
                    hoehle(p);
                    cancel();
                }
            }
        }.runTaskTimer(arena.plugin(), 1L, 1L);
    }

    private void blitz(Player p) {
        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2), d = 3 + ThreadLocalRandom.current().nextDouble(6);
        Location l = p.getWorld().getHighestBlockAt(p.getLocation().clone().add(Math.cos(a) * d, 0, Math.sin(a) * d)).getLocation().add(0.5, 1, 0.5);
        p.getWorld().strikeLightningEffect(l);
    }

    /** Natürliche Blätter im Umkreis von 10 Blöcken verschwinden, nach 3 Minuten wachsen sie wieder. */
    private void blaetter(Player p) {
        Map<Block, BlockData> weg = new LinkedHashMap<>();
        Location c = p.getLocation();
        for (int x = -10; x <= 10 && weg.size() < 600; x++)
            for (int y = -6; y <= 14 && weg.size() < 600; y++)
                for (int z = -10; z <= 10 && weg.size() < 600; z++) {
                    Block b = c.getWorld().getBlockAt(c.getBlockX() + x, c.getBlockY() + y, c.getBlockZ() + z);
                    if (b.getBlockData() instanceof Leaves lv && !lv.isPersistent()) weg.put(b, b.getBlockData().clone());
                }
        if (weg.isEmpty()) {
            spuk(p, "dunkel");
            return;
        }
        for (Block b : weg.keySet()) b.setType(Material.AIR, false);
        p.playSound(p.getLocation(), Sound.BLOCK_AZALEA_LEAVES_BREAK, SoundCategory.AMBIENT, 1f, 0.5f);
        hoehle(p);
        Runnable zurueck = () -> {
            for (Map.Entry<Block, BlockData> e : weg.entrySet())
                if (e.getKey().getType().isAir()) e.getKey().setBlockData(e.getValue(), false);
        };
        rueckbau.add(zurueck);
        Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
            if (rueckbau.remove(zurueck)) zurueck.run();
        }, 3600L);
    }

    /** Jumpscare: blind, Mellohi, Herobrine steht plötzlich direkt vor dir, Wither-Schrei. */
    private void schreck(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 80, 0, true, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 9, true, false, false));
        p.playSound(p.getLocation(), Sound.MUSIC_DISC_MELLOHI, SoundCategory.AMBIENT, 1f, 0.5f);
        p.playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, SoundCategory.AMBIENT, 0.6f, 0.5f);
        Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
            if (!p.isOnline()) return;
            Vector d = p.getLocation().getDirection().setY(0);
            if (d.lengthSquared() < 0.01) d = new Vector(0, 0, 1);
            Location vor = p.getLocation().clone().add(d.normalize().multiply(1.6));
            vor.setDirection(d.clone().multiply(-1));
            Mannequin m = geist(p, vor, "MHF_Herobrine");
            p.stopSound(Sound.MUSIC_DISC_MELLOHI);
            p.removePotionEffect(PotionEffectType.BLINDNESS);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, SoundCategory.AMBIENT, 1f, 0.5f);
            p.playSound(p.getLocation(), Sound.BLOCK_BELL_RESONATE, SoundCategory.AMBIENT, 1f, 0.5f);
            Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
                weg(m);
                p.removePotionEffect(PotionEffectType.SLOWNESS);
                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20, 0, true, false, false));
            }, 18L);
        }, 70L);
    }

    /** Jumpscare: im Dunkeln stehen Doppelgänger von dir im Kreis und starren dich an. */
    private void doppel(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 140, 0, true, false, false));
        p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, SoundCategory.AMBIENT, 1f, 0.5f);
        List<Mannequin> kreis = new ArrayList<>();
        Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
            if (!p.isOnline()) return;
            int n = 6;
            double start = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            for (int i = 0; i < n; i++) {
                double a = start + Math.PI * 2 * i / n, d = 5 + ThreadLocalRandom.current().nextDouble(4);
                Location l = p.getLocation().clone().add(Math.cos(a) * d, 0, Math.sin(a) * d);
                Block top = l.getWorld().getHighestBlockAt(l);
                if (Math.abs(top.getY() - p.getLocation().getY()) < 4) l = top.getLocation().add(0.5, 1, 0.5);
                l.setDirection(p.getLocation().toVector().subtract(l.toVector()));
                kreis.add(geist(p, l, p.getName()));
            }
        }, 30L);
        Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
            for (Mannequin m : kreis) weg(m);
            if (!p.isOnline()) return;
            p.removePotionEffect(PotionEffectType.DARKNESS);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, SoundCategory.AMBIENT, 1f, 0.5f);
            p.playSound(p.getLocation(), Sound.BLOCK_BELL_RESONATE, SoundCategory.AMBIENT, 1f, 0.5f);
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20, 0, true, false, false));
        }, 130L);
    }

    // ---------- Hilfen ----------

    /** Figur, die nur dieser Spieler sieht. */
    private Mannequin geist(Player fuer, Location l, String skin) {
        Mannequin m = l.getWorld().spawn(l, Mannequin.class, k -> {
            k.setVisibleByDefault(false);
            k.setProfile(ResolvableProfile.resolvableProfile().name(skin).build());
            k.setImmovable(true);
            k.setGravity(false);
            k.setInvulnerable(true);
            k.setSilent(true);
            k.setPersistent(false);
            k.setCustomNameVisible(false);
            k.setDescription(Component.empty());
        });
        fuer.showEntity(arena.plugin(), m);
        geister.add(m);
        return m;
    }

    private void weg(Mannequin m) {
        geister.remove(m);
        if (m.isValid()) m.remove();
    }

    private void hoehle(Player p) {
        p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, SoundCategory.AMBIENT, 1f, 0.5f);
    }

    public boolean istGeist(org.bukkit.entity.Entity e) {
        return e instanceof Mannequin m && geister.contains(m);
    }

    public void shutdown() {
        for (Mannequin m : new ArrayList<>(geister)) if (m.isValid()) m.remove();
        geister.clear();
        for (Runnable r : new ArrayList<>(rueckbau)) r.run();
        rueckbau.clear();
    }
}
