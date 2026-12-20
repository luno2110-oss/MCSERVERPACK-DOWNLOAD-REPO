package de.kuby.kubysmp.waffen;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Enderschwert (Luca 20./21.12.2026): Herobrines zweites Schwert aus der Rage, als legendäre Waffe für Spieler
 * gebalanct (die Boss-Fassung ist viel stärker). Es gibt es nur einmal; der letzte Treffer beim ersten Sieg über
 * Herobrine Rage bekommt es.
 * <pre>
 * Telekette        Rechtsklick                    4 Teleport-Hiebe aus verschiedenen Richtungen, je 3        16 s
 * Teleport-Schritt Schleichen + Rechtsklick       hinter den anvisierten Gegner (16 Blöcke), sonst 8 vor     2 Ladungen, je 12 s
 * Schwerkraft      Schleichen + Linksklick        Gegner in 7 Blöcken hoch und zu Boden geschmettert (6)    28 s
 * Enderbruch       F, nach 8 Kills                Schwert in den Boden, Magiezirkel 10 Blöcke, 6 s Blitze:
 *                                                 je s 3 Schaden, Lähmung, Schwäche, Rüstung −20 %, Drain,
 *                                                 einmal Blindheit; du selbst stehst fest
 * Tausend Hiebe    Schleichen + F, nach 8 Kills   3 s Hiebe auf alle Gegner in 10 Blöcken (8 × 1,5 + Drain)
 * Passiv           5 s ohne Schaden: Regeneration I · jeder Treffer: Drain (Wither I, 8 s)
 * Nachteil         Wasser und Regen schaden dir wie einem Enderman (1 pro Sekunde), solange es in der Hand ist
 * </pre>
 */
public final class Enderschwert implements Listener {

    static final Color LILA = Color.fromRGB(0xB04DFF), DUNKEL = Color.fromRGB(0x2A0A4A), HELL = Color.fromRGB(0xE0B8FF);
    public static final int ULT_KILLS = 8;

    private final Waffen w;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<String, Long> cds = new HashMap<>();
    private final Map<UUID, Integer> schritte = new HashMap<>();
    private final Map<UUID, Long> schritteVoll = new HashMap<>();
    private final Map<UUID, Long> letzterSchaden = new HashMap<>();
    private final Map<UUID, Long> fest = new HashMap<>();
    private final NamespacedKey kBruch;
    private boolean faehigkeit;
    private long tick;

    public Enderschwert(Waffen w) {
        this.w = w;
        this.kBruch = new NamespacedKey(w.plugin(), "ender_bruch");
        w.plugin().getServer().getScheduler().runTaskTimer(w.plugin(), this::takt, 20L, 10L);
    }

    // ---------- Hilfen ----------

    private long now() {
        return System.currentTimeMillis();
    }

    private Integer cd(Player p, String was, int sek) {
        if (w.admin(p)) return null;
        String k = p.getUniqueId() + "|" + was;
        long rest = cds.getOrDefault(k, 0L) - now();
        if (rest > 0) return (int) Math.ceil(rest / 1000.0);
        cds.put(k, now() + sek * 1000L);
        return null;
    }

    private String status(Player p, String was, String name) {
        long r = cds.getOrDefault(p.getUniqueId() + "|" + was, 0L) - now();
        return r <= 0 ? "<#E0B8FF>" + name : "<gray>" + name + " " + (int) Math.ceil(r / 1000.0) + "s";
    }

    private void bar(Player p, String t) {
        p.sendActionBar(mm.deserialize(t));
    }

    private boolean feind(Player owner, Entity e) {
        if (!(e instanceof LivingEntity le) || e.equals(owner) || e instanceof ArmorStand || le.isDead()) return false;
        if (e instanceof Player t) {
            if (t.getGameMode() == GameMode.CREATIVE || t.getGameMode() == GameMode.SPECTATOR) return false;
            return w.aktiv(t);
        }
        if (e instanceof org.bukkit.entity.AbstractVillager || e.isInvulnerable()) return false;
        if (e instanceof org.bukkit.entity.Tameable tm && owner.getUniqueId().equals(tm.getOwnerUniqueId())) return false;
        return !(e instanceof org.bukkit.entity.Mob mob) || mob.hasAI();
    }

    private List<LivingEntity> feinde(Player p, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r, r))
            if (feind(p, e) && e.getLocation().distanceSquared(p.getLocation()) <= r * r) out.add((LivingEntity) e);
        return out;
    }

    private void treffen(Player owner, LivingEntity t, double dmg) {
        faehigkeit = true;
        try {
            t.setNoDamageTicks(0);
            t.damage(dmg, owner);
        } finally {
            faehigkeit = false;
        }
    }

    private static void dust(Location l, Color c, float s, int n, double spread) {
        l.getWorld().spawnParticle(Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(c, s), true);
    }

    private static void drain(LivingEntity t, int ticks) {
        t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, ticks, 0, true, true, true));
    }

    /** Lila Hieb vor dem Spieler (Bogen aus Partikeln). */
    private void hieb(Player p, Location von, Vector richtung) {
        Location eye = von.clone().add(0, 1.3, 0);
        eye.setDirection(richtung);
        for (Location l : WaffenFx.bogen(eye, 70, 0.6, 2.6, Math.random() * 60 - 30, 14)) {
            dust(l, LILA, 1.3f, 1, 0.02);
            if (Math.random() < 0.3) dust(l, DUNKEL, 1.6f, 1, 0.02);
        }
        von.getWorld().playSound(von, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
    }

    private LivingEntity anvisiert(Player p, double weite) {
        RayTraceResult r = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getEyeLocation().getDirection(), weite, 1.2,
                e -> feind(p, e));
        return r != null && r.getHitEntity() instanceof LivingEntity le ? le : null;
    }

    private void blink(Player p, Location ziel) {
        dust(p.getLocation().add(0, 1, 0), LILA, 1.6f, 20, 0.4);
        p.getWorld().spawnParticle(Particle.PORTAL, p.getLocation().add(0, 1, 0), 30, 0.3, 0.6, 0.3, 0.4);
        p.teleport(ziel);
        p.getWorld().playSound(ziel, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
        dust(ziel.clone().add(0, 1, 0), HELL, 1.4f, 16, 0.4);
    }

    // ---------- Eingaben (von WaffenListener) ----------

    void rechtsklick(Player p) {
        if (p.isSneaking()) teleportSchritt(p);
        else telekette(p);
    }

    void swap(Player p) {
        if (w.ultEnder < ULT_KILLS && !w.admin(p)) {
            bar(p, "<gray>Ult braucht " + ULT_KILLS + " Kills (" + w.ultEnder + "/" + ULT_KILLS + ").");
            return;
        }
        w.ultEnder = 0;
        w.save();
        if (p.isSneaking()) tausendHiebe(p);
        else enderbruch(p);
    }

    String anzeige(Player p) {
        int lad = schritte.getOrDefault(p.getUniqueId(), 2);
        return status(p, "kette", "Telekette") + " <dark_gray>| " + (lad > 0 ? "<#E0B8FF>Schritt ×" + lad : "<gray>Schritt") + " <dark_gray>| "
                + status(p, "schwer", "Schwerkraft") + " <dark_gray>| "
                + (w.ultEnder >= ULT_KILLS ? "<#B04DFF>Ult bereit [F]" : "<gray>Ult " + w.ultEnder + "/" + ULT_KILLS);
    }

    void kill(Player killer) {
        if (w.ultEnder >= ULT_KILLS) return;
        w.ultEnder++;
        w.save();
        if (w.ultEnder == ULT_KILLS)
            de.kuby.kubyplugins.util.Msg.send(killer, "<#B04DFF><b>ENDERSCHWERT</b> <dark_gray>▶ <gray>Ult bereit: <white>F</white> Enderbruch, <white>Schleichen + F</white> Tausend Hiebe.");
    }

    // ---------- Telekette ----------

    private void telekette(Player p) {
        LivingEntity ziel = anvisiert(p, 12);
        if (ziel == null) {
            LivingEntity best = null;
            double bd = 64;
            for (LivingEntity le : feinde(p, 8)) {
                double d = le.getLocation().distanceSquared(p.getLocation());
                if (d < bd) {
                    bd = d;
                    best = le;
                }
            }
            ziel = best;
        }
        if (ziel == null) {
            bar(p, "<gray>Kein Gegner in Reichweite.");
            return;
        }
        Integer r = cd(p, "kette", 16);
        if (r != null) {
            bar(p, "<gray>Telekette in " + r + " s");
            return;
        }
        LivingEntity t = ziel;
        double[] winkel = {180, 90, 270, 0};       // hinten, links, rechts, vorne
        for (int i = 0; i < winkel.length; i++) {
            double a = winkel[i];
            w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), () -> {
                if (!p.isOnline() || p.isDead() || !t.isValid() || t.isDead() || !t.getWorld().equals(p.getWorld())) return;
                Vector blick = t.getLocation().getDirection().setY(0);
                if (blick.lengthSquared() < 0.01) blick = new Vector(0, 0, 1);
                Vector off = blick.normalize().rotateAroundY(Math.toRadians(a)).multiply(1.8);
                Location l = t.getLocation().clone().add(off);
                if (!l.getBlock().isPassable() || !l.clone().add(0, 1, 0).getBlock().isPassable()) l = t.getLocation().clone().add(off.multiply(0.5));
                l.setDirection(t.getLocation().toVector().subtract(l.toVector()));
                blink(p, l);
                hieb(p, l, l.getDirection());
                treffen(p, t, 3);
                drain(t, 160);
            }, 1L + i * 5L);
        }
    }

    // ---------- Teleport-Schritt ----------

    private void teleportSchritt(Player p) {
        UUID id = p.getUniqueId();
        if (schritteVoll.getOrDefault(id, 0L) <= now()) schritte.put(id, 2);
        int lad = w.admin(p) ? 2 : schritte.getOrDefault(id, 2);
        if (lad <= 0) {
            bar(p, "<gray>Teleport-Schritt in " + (int) Math.ceil((schritteVoll.get(id) - now()) / 1000.0) + " s");
            return;
        }
        if (lad == 2) schritteVoll.put(id, now() + 12_000);
        schritte.put(id, lad - 1);
        LivingEntity t = anvisiert(p, 16);
        Location ziel;
        if (t != null) {
            Vector blick = t.getLocation().getDirection().setY(0);
            if (blick.lengthSquared() < 0.01) blick = new Vector(0, 0, 1);
            ziel = t.getLocation().clone().subtract(blick.normalize().multiply(1.5));
            if (!ziel.getBlock().isPassable()) ziel = t.getLocation().clone();
            ziel.setDirection(t.getLocation().toVector().subtract(ziel.toVector()));
            t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20, 1, true, false, false));
        } else {
            Vector dir = p.getLocation().getDirection().setY(0);
            if (dir.lengthSquared() < 0.01) return;
            dir.normalize();
            Location l = p.getLocation().clone();
            for (int i = 0; i < 16; i++) {
                Location n = l.clone().add(dir.clone().multiply(0.5));
                if (!n.getBlock().isPassable() || !n.clone().add(0, 1, 0).getBlock().isPassable()) break;
                l = n;
            }
            ziel = l;
        }
        blink(p, ziel);
        bar(p, "<#E0B8FF>Teleport-Schritt <gray>· noch " + (lad - 1) + " Ladung" + (lad - 1 == 1 ? "" : "en"));
    }

    // ---------- Schwerkraft (Schleichen + Linksklick) ----------

    @EventHandler(ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent e) {
        Player p = e.getPlayer();
        if (!p.isSneaking() || w.inHand(p) != Waffen.Typ.ENDERSCHWERT || !w.aktiv(p)) return;
        // nur in die Luft: steht ein Gegner direkt vor dem Spieler, ist es ein normaler Schlag
        if (anvisiert(p, 3.5) != null) return;
        List<LivingEntity> ziele = feinde(p, 7);
        if (ziele.isEmpty()) return;
        Integer r = cd(p, "schwer", 28);
        if (r != null) {
            bar(p, "<gray>Schwerkraft in " + r + " s");
            return;
        }
        World wo = p.getWorld();
        Location c = p.getLocation();
        wo.playSound(c, Sound.ENTITY_SHULKER_SHOOT, 1.5f, 0.5f);
        wo.playSound(c, Sound.BLOCK_BEACON_POWER_SELECT, 1f, 0.6f);
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            dust(c.clone().add(Math.cos(a) * 7, 0.2, Math.sin(a) * 7), LILA, 1.4f, 1, 0);
        }
        for (LivingEntity t : ziele) {
            t.setVelocity(new Vector(0, 1.1, 0));
            t.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 18, 2, true, false, false));
            wo.spawnParticle(Particle.REVERSE_PORTAL, t.getLocation().add(0, 1, 0), 30, 0.3, 0.6, 0.3, 0.05);
        }
        w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), () -> {
            wo.playSound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.6f, 0.7f);
            for (LivingEntity t : ziele) {
                if (!t.isValid() || t.isDead()) continue;
                t.removePotionEffect(PotionEffectType.LEVITATION);
                t.setVelocity(new Vector(0, -2.4, 0));
                w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), () -> {
                    if (!t.isValid() || t.isDead()) return;
                    dust(t.getLocation().add(0, 0.2, 0), DUNKEL, 2f, 20, 0.8);
                    t.getWorld().spawnParticle(Particle.EXPLOSION, t.getLocation(), 1, 0, 0, 0, 0);
                    treffen(p, t, 6);
                }, 6L);
            }
        }, 20L);
    }

    // ---------- Ult 1: Enderbruch ----------

    private void enderbruch(Player p) {
        Location c = p.getLocation().clone();
        World wo = c.getWorld();
        p.showTitle(Title.title(mm.deserialize("<gradient:#E0B8FF:#B04DFF:#2A0A4A><b>ENDERBRUCH</b></gradient>"), mm.deserialize("<gray>Das Schwert bricht die Welt"),
                Title.Times.times(Duration.ofMillis(150), Duration.ofSeconds(2), Duration.ofMillis(400))));
        wo.playSound(c, Sound.BLOCK_END_PORTAL_SPAWN, 1.2f, 0.8f);
        wo.playSound(c, Sound.ITEM_TRIDENT_THUNDER, 1.5f, 0.6f);
        fest.put(p.getUniqueId(), now() + 6000);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 5, true, false, true));
        double r = 10;
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead() || t > 120) {
                    fest.remove(p.getUniqueId());
                    cancel();
                    return;
                }
                // Magiezirkel
                if (t % 4 == 0) {
                    for (int i = 0; i < 60; i++) {
                        double a = Math.PI * 2 * i / 60 + t * 0.02;
                        dust(c.clone().add(Math.cos(a) * r, 0.15, Math.sin(a) * r), LILA, 1.3f, 1, 0);
                        if (i % 3 == 0) dust(c.clone().add(Math.cos(-a * 2) * r * 0.6, 0.15, Math.sin(-a * 2) * r * 0.6), DUNKEL, 1.5f, 1, 0);
                    }
                    wo.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 0.5, 0), 20, 0.3, 0.3, 0.3, 0.2);
                }
                // Blitze im Zirkel
                if (t % 3 == 0) {
                    for (int k = 0; k < 2; k++) {
                        double a = Math.random() * Math.PI * 2, d = Math.random() * r;
                        Location l = c.clone().add(Math.cos(a) * d, 0, Math.sin(a) * d);
                        l.setY(wo.getHighestBlockYAt(l) + 1);
                        wo.strikeLightningEffect(l);
                    }
                }
                if (t % 20 == 0) {
                    for (Entity e : wo.getNearbyEntities(c, r, 6, r)) {
                        if (!feind(p, e) || e.getLocation().distanceSquared(c) > r * r) continue;
                        LivingEntity le = (LivingEntity) e;
                        wo.strikeLightningEffect(le.getLocation());
                        treffen(p, le, 3);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 2, true, true, true));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40, 0, true, true, true));
                        drain(le, 60);
                        if (t == 0) le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0, true, true, true));
                        ruestungsBruch(le);
                    }
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    private void ruestungsBruch(LivingEntity le) {
        AttributeInstance ai = le.getAttribute(Attribute.ARMOR);
        if (ai == null) return;
        if (ai.getModifier(kBruch) == null)
            ai.addModifier(new AttributeModifier(kBruch, -0.2, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
        w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), () -> {
            AttributeInstance a = le.getAttribute(Attribute.ARMOR);
            if (a != null && a.getModifier(kBruch) != null) a.removeModifier(kBruch);
        }, 140L);
    }

    // ---------- Ult 2: Tausend Hiebe ----------

    private void tausendHiebe(Player p) {
        p.showTitle(Title.title(mm.deserialize("<gradient:#E0B8FF:#B04DFF><b>TAUSEND HIEBE</b></gradient>"), mm.deserialize(""),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1500), Duration.ofMillis(300))));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WITHER_SHOOT, 1f, 1.6f);
        for (int i = 0; i < 8; i++) {
            w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), () -> {
                if (!p.isOnline() || p.isDead()) return;
                for (LivingEntity t : feinde(p, 10)) {
                    Vector v = new Vector(Math.random() - 0.5, 0, Math.random() - 0.5);
                    if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
                    Location von = t.getLocation().clone().subtract(v.normalize().multiply(1.5));
                    hieb(p, von, t.getLocation().toVector().subtract(von.toVector()));
                    treffen(p, t, 1.5);
                    drain(t, 40);
                }
            }, 2L + i * 7L);
        }
    }

    // ---------- Passiv und Nachteil ----------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (faehigkeit || !(e.getDamager() instanceof Player an) || !(e.getEntity() instanceof LivingEntity t)) return;
        if (w.inHand(an) != Waffen.Typ.ENDERSCHWERT || !w.aktiv(an)) return;
        drain(t, 160);                           // jeder Treffer: 8 s Drain
        dust(t.getLocation().add(0, 1, 0), LILA, 1.2f, 6, 0.3);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p) letzterSchaden.put(p.getUniqueId(), now());
    }

    private void takt() {
        tick += 10;
        for (Player p : w.plugin().getServer().getOnlinePlayers()) {
            if (w.inHand(p) != Waffen.Typ.ENDERSCHWERT || !w.aktiv(p)) continue;
            // 5 s ohne Schaden: Regeneration
            if (now() - letzterSchaden.getOrDefault(p.getUniqueId(), 0L) > 5000)
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 30, 0, true, false, true));
            // Nachteil: Wasser und Regen schaden wie einem Enderman
            if (tick % 20 == 0 && (p.isInWaterOrRain() || p.isInWater())) {
                p.damage(1);
                p.getWorld().spawnParticle(Particle.PORTAL, p.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0.2);
            }
            // während des Enderbruchs fest im Boden
            Long f = fest.get(p.getUniqueId());
            if (f != null && f > now()) p.setVelocity(new Vector(0, Math.min(0, p.getVelocity().getY()), 0));
        }
    }
}
