package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Seelenbogen (Luca 20.12.2026): schießt statt Pfeilen Herobrines Verfolgungs-Geschosse. Stufe 1 blau, Stufe 2 orange
 * mit Feuer, schneller, stärker, 25 % Doppelschuss, Stufe 3 violett-blau, extrem schnell, jagt nur Elytra-Flieger und
 * zerbricht deren Elytra, bis sie landen. Jeder Schuss kostet einen Seelenpfeil und eine Hungerkeule. Nur im SMP.
 */
public final class SeelenBogen implements Listener {

    private static final Color BLAU = Color.fromRGB(0x14FFF7), BLAU2 = Color.fromRGB(0x2A6BFF);
    private static final Color ORANGE = Color.fromRGB(0xFF8A1F), ORANGE2 = Color.fromRGB(0xFFD23A);
    private static final Color VIOLETT = Color.fromRGB(0x8A6BFF), VIOLETT2 = Color.fromRGB(0x3D5BFF);

    private final KubyPlugins core;
    private final JavaPlugin plugin;
    private final HeroItems hero;
    private final NamespacedKey keyElytra;
    private final Set<UUID> zerbrochen = new HashSet<>();
    private final MiniMessage mm = MiniMessage.miniMessage();

    public SeelenBogen(KubyPlugins core, JavaPlugin plugin, HeroItems hero) {
        this.core = core;
        this.plugin = plugin;
        this.hero = hero;
        this.keyElytra = new NamespacedKey(plugin, "hero_elytra");
        // Seelenbogen III im Kadmin einstellbar (Luca 21.12.2026), Werte in der KubyCore-config
        core.getConfig().addDefault(CFG_TEMPO, 52L);
        core.getConfig().addDefault(CFG_SCHADEN, 14L);
        core.getConfig().addDefault(CFG_WEITE, 150L);
        core.getConfig().addDefault(CFG_WINKEL, 60L);
        core.getConfig().addDefault(CFG_START, 12L);
        core.getConfig().addDefault(CFG_ANLAUF, 20L);
        core.getConfig().addDefault(CFG_BOOM, 28L);
        starteLock();
    }

    public static final String CFG_TEMPO = "seelenbogen.stufe3.tempo", CFG_SCHADEN = "seelenbogen.stufe3.schaden",
            CFG_WEITE = "seelenbogen.stufe3.reichweite", CFG_WINKEL = "seelenbogen.stufe3.abriss-winkel",
            CFG_START = "seelenbogen.stufe3.start-tempo", CFG_ANLAUF = "seelenbogen.stufe3.anlauf",
            CFG_BOOM = "seelenbogen.stufe3.knall-tempo";   // neuer Schlüssel: 40 war zu spät (Treffer kam vorher)

    /** Ab diesem Tempo (Blöcke/s) gibt es einmal den Überschallknall (Luca 21.12.2026). */
    private double boomTempo3() {
        return Math.max(4, Math.min(120, core.getConfig().getLong(CFG_BOOM, 28))) / 20.0;
    }

    /**
     * Luca 21.12.2026: das Geschoss wird immer schneller (langsam zu schnell), damit man auf kurze Distanz eine Chance hat
     * und auf weite Distanz weiter unter Druck steht. Start-Tempo in Blöcken pro Sekunde.
     */
    private double startTempo3() {
        return Math.max(4, Math.min(120, core.getConfig().getLong(CFG_START, 12))) / 20.0;
    }

    /** Anlauf bis zum vollen Tempo in Ticks (Einstellung in Zehntelsekunden). */
    private int anlauf3() {
        return (int) Math.max(0, Math.min(100, core.getConfig().getLong(CFG_ANLAUF, 20))) * 2;
    }

    /** Ab diesem Winkel (Grad) zwischen Flugrichtung und Ziel reißt der Lock ab. */
    private double abrissWinkel3() {
        return Math.max(10, Math.min(180, core.getConfig().getLong(CFG_WINKEL, 60)));
    }

    /** Tempo in Blöcken pro Tick. */
    private double tempo3() {
        return Math.max(10, Math.min(120, core.getConfig().getLong(CFG_TEMPO, 52))) / 20.0;
    }

    private double schaden3() {
        return Math.max(0, Math.min(100, core.getConfig().getLong(CFG_SCHADEN, 14)));
    }

    private double weite3() {
        return Math.max(20, Math.min(300, core.getConfig().getLong(CFG_WEITE, 150)));
    }

    private boolean aktiv(Player p) {
        if (p.getGameMode() == GameMode.SPECTATOR) return false;
        if (!ModeService.SMP.equals(core.modes().modeOf(p.getUniqueId()))) return false;
        de.kuby.kubysmp.KubySMP smp = de.kuby.kubysmp.KubySMP.get();
        return smp == null || smp.duels() == null || !smp.duels().isDueling(p.getUniqueId());
    }

    // ---------- Schuss ----------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p) || !hero.istBogen(e.getBow())) return;
        e.setCancelled(true);
        int stufe = hero.stufe(e.getBow());
        if (!aktiv(p)) {
            p.sendActionBar(mm.deserialize("<red>Der Seelenbogen wirkt nur im SMP."));
            return;
        }
        boolean kreativ = p.getGameMode() == GameMode.CREATIVE;
        if (!kreativ && !nimmPfeil(p)) {
            p.sendActionBar(mm.deserialize("<red>Der Seelenbogen braucht Seelenpfeile."));
            return;
        }
        if (!kreativ) {
            if (p.getFoodLevel() < 2) {
                p.sendActionBar(mm.deserialize("<red>Zu hungrig: jeder Schuss kostet eine Hungerkeule."));
                return;
            }
            p.setFoodLevel(p.getFoodLevel() - 2);
        }
        double kraft = Math.max(0.35, Math.min(1, e.getForce()));
        Location start = p.getEyeLocation();
        Vector dir = start.getDirection();
        if (stufe == 3) {                       // Stinger-Prinzip: nur mit Lock lenkt das Geschoss
            LivingEntity lock = gelockt(p);
            Geschoss g = schiesse(p, start, dir, stufe, kraft);
            if (lock != null) g.festZiel(lock);
            else {
                g.lockModus = true;
                p.sendActionBar(mm.deserialize("<gray>Kein Lock · das Geschoss fliegt geradeaus"));
            }
            p.updateInventory();
            return;
        }
        schiesse(p, start, dir, stufe, kraft);
        if (stufe == 2 && ThreadLocalRandom.current().nextDouble() < 0.25) {
            Vector zweiter = dir.clone().rotateAroundY(Math.toRadians(ThreadLocalRandom.current().nextBoolean() ? 9 : -9));
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (p.isOnline()) schiesse(p, p.getEyeLocation(), zweiter, stufe, kraft);
            }, 3L);
        }
        p.updateInventory();
    }

    /** Einen Seelenpfeil aus dem Inventar nehmen (Zweithand zuerst). */
    private boolean nimmPfeil(Player p) {
        ItemStack off = p.getInventory().getItemInOffHand();
        if (hero.ist(off, "pfeil")) {
            off.setAmount(off.getAmount() - 1);
            return true;
        }
        ItemStack[] inhalt = p.getInventory().getStorageContents();
        for (ItemStack it : inhalt)
            if (hero.ist(it, "pfeil")) {
                it.setAmount(it.getAmount() - 1);
                return true;
            }
        return false;
    }

    /** Ein Verfolgungs-Geschoss von außen (Herobrines Streitkolben): Stufe 1 blau, 2 Feuer, 3 Elytra-Jäger. */
    public void geschoss(Player p, Location start, Vector dir, int stufe) {
        schiesse(p, start, dir, stufe, 1.0);
    }

    private Geschoss schiesse(Player p, Location start, Vector dir, int stufe, double kraft) {
        World w = start.getWorld();
        switch (stufe) {
            case 2 -> {
                w.playSound(start, Sound.ENTITY_BLAZE_SHOOT, 1f, 1.2f);
                w.playSound(start, Sound.ITEM_CROSSBOW_SHOOT, 1f, 0.7f);
            }
            case 3 -> {
                w.playSound(start, Sound.ENTITY_BREEZE_SHOOT, 1f, 0.6f);
                w.playSound(start, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.8f, 1.6f);
            }
            default -> {
                w.playSound(start, Sound.ENTITY_ALLAY_ITEM_THROWN, 1f, 0.6f);
                w.playSound(start, Sound.PARTICLE_SOUL_ESCAPE, 1.4f, 1f);
            }
        }
        Geschoss g = new Geschoss(p, start.clone().add(dir.clone().multiply(0.8)), dir, stufe, kraft);
        g.runTaskTimer(plugin, 1L, 1L);
        return g;
    }

    /** Ein Verfolgungs-Geschoss wie bei Herobrine: lenkt zum Ziel, trifft das erste Lebewesen im Weg. */
    private final class Geschoss extends BukkitRunnable {
        private final Player schuetze;
        private final Location pos;
        private Vector vel;
        private final int stufe;
        private final double tempo, lenk, schaden, reichweite;
        private final double startTempo;   // Stufe 3: beginnt langsam und beschleunigt bis tempo
        private final int anlauf;          // Ticks bis zum vollen Tempo
        private int flug;                  // Ticks seit dem Abschuss (für die Beschleunigung)
        private boolean knall;             // Überschallknall schon passiert
        private int leben;
        private LivingEntity ziel;
        private int piep;          // Ticks bis zum nächsten Warnton
        private Location koeder;   // Flares: folgt diesem Punkt statt dem Ziel
        private UUID getaeuscht;   // ... und trifft diesen Spieler dann nicht mehr
        private int flareGeprueft;  // Nummer der letzten Flare, gegen die schon gewürfelt wurde
        boolean lockModus;          // Stinger: nur das gelockte Ziel, sonst geradeaus (kein Suchen)
        boolean test;               // Raketen-Test: kein Schaden, Elytra bleibt heil
        private int alter;          // Ticks seit dem Abschuss

        void festZiel(LivingEntity z) {
            ziel = z;
            lockModus = true;
        }

        Geschoss(Player schuetze, Location pos, Vector dir, int stufe, double kraft) {
            this.schuetze = schuetze;
            this.pos = pos;
            this.stufe = stufe;
            switch (stufe) {
                case 2 -> {
                    tempo = 1.4 * (0.6 + kraft * 0.4);
                    lenk = 0.22;
                    schaden = 11 * kraft;
                    reichweite = 36;
                    leben = 70;
                }
                case 3 -> {                 // Werte im Kadmin einstellbar (Standard 52 Blöcke/s, 14 Schaden, 150 Blöcke)
                    tempo = tempo3();
                    lenk = 0.4;
                    schaden = schaden3() * kraft;
                    reichweite = weite3();
                    leben = (int) Math.max(90, reichweite / tempo * 1.6 + 20) + anlauf3();
                }
                default -> {
                    tempo = 0.95 * (0.6 + kraft * 0.4);
                    lenk = 0.18;
                    schaden = 8 * kraft;
                    reichweite = 32;
                    leben = 70;
                }
            }
            this.anlauf = stufe == 3 ? anlauf3() : 0;
            this.startTempo = stufe == 3 ? Math.min(startTempo3(), tempo) : tempo;
            this.vel = dir.clone().normalize().multiply(aktTempo());
        }

        /**
         * Überschallknall: Schockwelle als Ring quer zur Flugrichtung, Dampfkegel nach hinten, Knall weit hörbar.
         */
        private void ueberschall() {
            World w = pos.getWorld();
            if (w == null || vel.lengthSquared() < 1e-6) return;
            Vector vor = vel.clone().normalize();
            Vector a = Math.abs(vor.getY()) > 0.9 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
            Vector q1 = vor.clone().crossProduct(a).normalize(), q2 = vor.clone().crossProduct(q1).normalize();
            w.spawnParticle(Particle.SONIC_BOOM, pos, 1, 0, 0, 0, 0, null, true);
            w.spawnParticle(Particle.EXPLOSION, pos, 1, 0, 0, 0, 0, null, true);
            for (int ring = 0; ring < 3; ring++) {
                double r = 0.9 + ring * 0.7;
                Location mitte = pos.clone().subtract(vor.clone().multiply(ring * 0.9));
                for (int i = 0; i < 28; i++) {
                    double t = Math.PI * 2 * i / 28;
                    Vector off = q1.clone().multiply(Math.cos(t) * r).add(q2.clone().multiply(Math.sin(t) * r));
                    Location at = mitte.clone().add(off);
                    Vector raus = off.clone().normalize().multiply(0.12);
                    w.spawnParticle(ring == 0 ? Particle.END_ROD : Particle.CLOUD, at, 0, raus.getX(), raus.getY(), raus.getZ(),
                            ring == 0 ? 1.4 : 1.0, null, true);
                }
            }
            w.spawnParticle(Particle.DUST, pos, 24, 0.4, 0.4, 0.4, 0, new Particle.DustOptions(VIOLETT, 1.6f), true);
            w.playSound(pos, Sound.ENTITY_WARDEN_SONIC_BOOM, org.bukkit.SoundCategory.PLAYERS, 2.2f, 1.6f);
            w.playSound(pos, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, org.bukkit.SoundCategory.PLAYERS, 3.0f, 0.6f);
        }

        /** Tempo jetzt: Stufe 3 steigt sanft an (erst langsam, zum Ende steil), sonst gleich. */
        private double aktTempo() {
            if (anlauf <= 0 || flug >= anlauf) return tempo;
            double t = (double) flug / anlauf;
            return startTempo + (tempo - startTempo) * t * t;
        }

        /** Lenkung passt zum Tempo: langsam heißt auch weniger wendig, sonst wäre es auf kurze Distanz schärfer statt fairer. */
        private double aktLenk() {
            return tempo <= 0 ? lenk : Math.max(0.12, lenk * aktTempo() / tempo);
        }

        @Override
        public void run() {
            if (--leben < 0 || (schuetze != null && !schuetze.isOnline()) || pos.getWorld() == null || !pos.isChunkLoaded()) {
                verpuffen();
                return;
            }
            if (koeder == null && !gueltig(ziel)) ziel = lockModus ? null : suche();
            flug++;
            double tempo = aktTempo(), lenk = aktLenk();
            if (stufe == 3 && anlauf > 0 && !knall && flug > 1 && tempo >= Math.min(boomTempo3(), this.tempo)) {
                knall = true;
                ueberschall();
            }
            if (knall && flug % 2 == 0 && pos.getWorld() != null)   // Kondensstreifen nach dem Knall
                pos.getWorld().spawnParticle(Particle.CLOUD, pos, 1, 0.05, 0.05, 0.05, 0.0, null, true);
            // Flares (Luca 21.12.2026): je Flare folgt das Geschoss mit 7 zu 8 der Flare, 1 zu 8 trifft trotzdem
            if (koeder == null && stufe == 3 && ziel instanceof Player q && flaresAktiv(q) && flareNr(q) != flareGeprueft
                    && (flareGeprueft = flareNr(q)) > 0 && ThreadLocalRandom.current().nextInt(8) != 0) {
                Location k = SeelenBogen.this.koeder(q);
                if (k != null) {
                    koeder = k;
                    getaeuscht = q.getUniqueId();
                    ziel = null;
                }
            }
            if (koeder != null) {
                Vector hin = koeder.toVector().subtract(pos.toVector());
                if (hin.lengthSquared() < 2.0) {
                    einschlag(null);
                    return;
                }
                vel = vel.clone().normalize().multiply(1 - lenk).add(hin.normalize().multiply(lenk)).normalize().multiply(tempo);
            } else if (ziel != null) {
                Vector hin = ziel.getLocation().add(0, ziel.getHeight() * 0.5, 0).toVector().subtract(pos.toVector());
                // Luca 21.12.2026, wie in GTA 5: ist die Kurve zum Ziel zu scharf, reißt der Lock ab und das Geschoss
                // fliegt geradeaus weiter (Winkel im Kadmin einstellbar)
                if (lockModus && stufe == 3 && ++alter > 4 && hin.lengthSquared() > 9 && vel.lengthSquared() > 1e-4
                        && Math.toDegrees(vel.angle(hin)) > abrissWinkel3()) {
                    lockAbriss();
                    return;
                }
                if (hin.lengthSquared() > 1e-4)
                    vel = vel.clone().normalize().multiply(1 - lenk).add(hin.normalize().multiply(lenk)).normalize().multiply(tempo);
                warnton(hin.length());
            }
            if (vel.lengthSquared() > 1e-6) vel = vel.clone().normalize().multiply(tempo);
            int schritte = stufe == 3 ? 5 : 2;
            Vector schritt = vel.clone().multiply(1.0 / schritte);
            World w = pos.getWorld();
            for (int i = 0; i < schritte; i++) {
                pos.add(schritt);
                spur(w);
                if (!pos.getBlock().isPassable()) {
                    einschlag(null);
                    return;
                }
                for (Entity e : w.getNearbyEntities(pos, 0.7, 0.9, 0.7)) {
                    if (!(e instanceof LivingEntity le) || e.equals(schuetze) || e instanceof ArmorStand || le.isDead()) continue;
                    if (getaeuscht != null && e.getUniqueId().equals(getaeuscht)) continue;
                    if (e instanceof Player q && (q.getGameMode() == GameMode.SPECTATOR || q.getGameMode() == GameMode.CREATIVE)
                            && !(test && e.equals(ziel))) continue;
                    einschlag(le);
                    return;
                }
            }
        }

        /**
         * Raketen-Warnung wie das Lock-on im Kampfjet (Luca 20.12.2026: „kein unangenehmes Piepen, so wie in GTA 5“):
         * nur der anvisierte Elytra-Flieger hört einen weichen, hellen Elektro-Ton (Glocken-„Pling“ mit leisem
         * Bit-Anteil für den Elektronik-Klang), kurz und gleichbleibend hoch. Weit weg alle 12 Ticks, je näher desto
         * schneller, ganz nah fast durchgehend (jeden zweiten Tick). Gleiche Tonhöhe, damit es ein Signal bleibt
         * und nicht nervt.
         */
        private void warnton(double abstand) {
            if (!(ziel instanceof Player q) || !q.isGliding()) return;
            flaresHinweis(q);
            if (--piep > 0) return;
            piep = (int) Math.max(2, Math.min(12, Math.round(abstand / 4.0)));
            Location ohr = q.getLocation();
            q.playSound(ohr, Sound.BLOCK_NOTE_BLOCK_PLING, org.bukkit.SoundCategory.PLAYERS, 0.55f, 1.41f);
            q.playSound(ohr, Sound.BLOCK_NOTE_BLOCK_BIT, org.bukkit.SoundCategory.PLAYERS, 0.12f, 1.41f);
        }

        private boolean gueltig(LivingEntity e) {
            if (e == null || !e.isValid() || e.isDead() || !e.getWorld().equals(pos.getWorld())) return false;
            if (testZiele.contains(e.getUniqueId())) return true;
            if (stufe == 3) return e instanceof Player q && q.isGliding();
            return true;
        }

        private LivingEntity suche() {
            LivingEntity best = null;
            double bestWert = Double.MAX_VALUE;
            Vector blick = vel.clone().normalize();
            for (Entity e : pos.getWorld().getNearbyEntities(pos, reichweite, reichweite, reichweite)) {
                if (!(e instanceof LivingEntity le) || e.equals(schuetze) || le.isDead()) continue;
                if (testZiele.contains(e.getUniqueId())) {
                    // Testziele zählen immer
                } else if (stufe == 3) {
                    if (!(e instanceof Player q) || !q.isGliding()) continue;
                } else if (!(e instanceof Enemy) && !(e instanceof Player)) continue;
                if (e instanceof Player q && (q.getGameMode() == GameMode.SPECTATOR || q.getGameMode() == GameMode.CREATIVE)) continue;
                Vector hin = le.getLocation().add(0, le.getHeight() * 0.5, 0).toVector().subtract(pos.toVector());
                double d = hin.length();
                if (d > reichweite || d < 0.1) continue;
                double winkel = blick.angle(hin);
                if (winkel > Math.toRadians(stufe == 3 ? 100 : 70)) continue;
                double wert = d * (1 + winkel * 2);
                if (wert < bestWert) {
                    bestWert = wert;
                    best = le;
                }
            }
            return best;
        }

        private void spur(World w) {
            switch (stufe) {
                case 2 -> {
                    w.spawnParticle(Particle.DUST_COLOR_TRANSITION, pos, 2, 0.06, 0.06, 0.06, 0, new Particle.DustTransition(ORANGE, ORANGE2, 1.4f), true);
                    w.spawnParticle(Particle.FLAME, pos, 1, 0.04, 0.04, 0.04, 0.01, null, true);
                }
                case 3 -> {
                    w.spawnParticle(Particle.DUST_COLOR_TRANSITION, pos, 2, 0.05, 0.05, 0.05, 0, new Particle.DustTransition(VIOLETT, VIOLETT2, 1.3f), true);
                    w.spawnParticle(Particle.END_ROD, pos, 1, 0, 0, 0, 0, null, true);
                }
                default -> {
                    w.spawnParticle(Particle.DUST_COLOR_TRANSITION, pos, 2, 0.06, 0.06, 0.06, 0, new Particle.DustTransition(BLAU, BLAU2, 1.3f), true);
                    w.spawnParticle(Particle.SOUL_FIRE_FLAME, pos, 1, 0.03, 0.03, 0.03, 0.01, null, true);
                }
            }
        }

        private void einschlag(LivingEntity le) {
            cancel();
            World w = pos.getWorld();
            Color a = stufe == 2 ? ORANGE : stufe == 3 ? VIOLETT : BLAU, b = stufe == 2 ? ORANGE2 : stufe == 3 ? VIOLETT2 : BLAU2;
            w.spawnParticle(Particle.DUST_COLOR_TRANSITION, pos, 24, 0.4, 0.4, 0.4, 0, new Particle.DustTransition(a, b, 1.8f), true);
            w.spawnParticle(stufe == 2 ? Particle.FLAME : stufe == 3 ? Particle.END_ROD : Particle.SOUL_FIRE_FLAME, pos, 14, 0.3, 0.3, 0.3, 0.06, null, true);
            w.playSound(pos, stufe == 2 ? Sound.ENTITY_GENERIC_EXPLODE : Sound.ENTITY_BREEZE_WIND_BURST, 0.7f, stufe == 3 ? 1.6f : 1.2f);
            if (test && getaeuscht != null && plugin.getServer().getPlayer(getaeuscht) instanceof Player g)
                g.showTitle(net.kyori.adventure.title.Title.title(mm.deserialize("<#FFB02E><b>AUSGEWICHEN</b>"), mm.deserialize("<gray>Das Geschoss ist der Flare gefolgt")));
            if (le == null) return;
            if (testZiele.contains(le.getUniqueId())) {
                testTreffer(le, schuetze);
                return;
            }
            if (test) {
                if (le instanceof Player q) {
                    q.showTitle(net.kyori.adventure.title.Title.title(mm.deserialize("<#FF3A3A><b>GETROFFEN</b>"), mm.deserialize("<gray>Im Ernstfall wäre deine Elytra jetzt zerbrochen")));
                    q.playSound(q.getLocation(), Sound.ITEM_SHIELD_BREAK, 1f, 0.8f);
                }
                return;
            }
            boolean flog = le instanceof Player q && q.isGliding();
            le.damage(schaden, schuetze);
            if (stufe == 2) le.setFireTicks(Math.max(le.getFireTicks(), 80));
            if (stufe == 3 && flog && le instanceof Player q && !le.isDead()) zerbrich(q);
        }

        /** Lock abgeschüttelt: Geschoss fliegt geradeaus weiter, Ziel und Schütze erfahren es. */
        private void lockAbriss() {
            LivingEntity alt = ziel;
            ziel = null;
            pos.getWorld().spawnParticle(Particle.SMOKE, pos, 8, 0.2, 0.2, 0.2, 0.02, null, true);
            if (alt instanceof Player q) {
                q.playSound(q.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, org.bukkit.SoundCategory.PLAYERS, 0.5f, 0.7f);
                if (test) q.showTitle(net.kyori.adventure.title.Title.title(mm.deserialize("<#6BF07A><b>AUSGEWICHEN</b>"),
                        mm.deserialize("<gray>Kurve zu scharf, der Lock ist abgerissen")));
                else q.sendActionBar(mm.deserialize("<#6BF07A>Lock abgeschüttelt <dark_gray>· <gray>Kurve zu scharf"));
            }
            if (schuetze != null && schuetze.isOnline())
                schuetze.sendActionBar(mm.deserialize("<#FF5A5A>Lock verloren <dark_gray>· <gray>das Ziel hat zu scharf eingelenkt"));
        }

        private void verpuffen() {
            cancel();
            if (pos.getWorld() != null)
                pos.getWorld().spawnParticle(Particle.SMOKE, pos, 6, 0.15, 0.15, 0.15, 0.02, null, true);
        }
    }

    // ---------- Elytra zerbrechen (Stufe 3) ----------

    private boolean kaputt(ItemStack it) {
        return it != null && it.getType() == Material.ELYTRA && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(keyElytra, PersistentDataType.BYTE_ARRAY);
    }

    /** Elytra gegen eine zerbrochene tauschen, die echte steckt in ihr (kommt beim Landen zurück). */
    private void zerbrich(Player p) {
        ItemStack echt = p.getInventory().getChestplate();
        if (echt == null || echt.getType() != Material.ELYTRA || kaputt(echt)) return;
        ItemStack k = new ItemStack(Material.ELYTRA);
        ItemMeta m = k.getItemMeta();
        if (m instanceof Damageable d) d.setDamage(Material.ELYTRA.getMaxDurability() - 1);
        m.displayName(mm.deserialize("<#8A6BFF>Zerbrochene Elytra").decoration(TextDecoration.ITALIC, false));
        m.lore(List.of(mm.deserialize("<gray>Vom Seelenbogen getroffen. Lande,").decoration(TextDecoration.ITALIC, false),
                mm.deserialize("<gray>dann ist deine Elytra wieder heil.").decoration(TextDecoration.ITALIC, false)));
        m.getPersistentDataContainer().set(keyElytra, PersistentDataType.BYTE_ARRAY, echt.serializeAsBytes());
        k.setItemMeta(m);
        p.getInventory().setChestplate(k);
        p.setGliding(false);
        zerbrochen.add(p.getUniqueId());
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.2f, 0.6f);
        p.getWorld().spawnParticle(Particle.DUST_COLOR_TRANSITION, p.getLocation().add(0, 1, 0), 40, 0.5, 0.6, 0.5, 0,
                new Particle.DustTransition(VIOLETT, VIOLETT2, 1.6f), true);
        p.sendActionBar(mm.deserialize("<#8A6BFF>Deine Elytra ist zerbrochen, bis du landest!"));
    }

    private ItemStack echte(ItemStack kaputt) {
        byte[] b = kaputt.getItemMeta().getPersistentDataContainer().get(keyElytra, PersistentDataType.BYTE_ARRAY);
        try {
            return b == null ? new ItemStack(Material.ELYTRA) : ItemStack.deserializeBytes(b);
        } catch (Exception ex) {
            return new ItemStack(Material.ELYTRA);
        }
    }

    private void heile(Player p) {
        ItemStack c = p.getInventory().getChestplate();
        if (kaputt(c)) {
            p.getInventory().setChestplate(echte(c));
            p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_ELYTRA, 1f, 1.2f);
        }
        zerbrochen.remove(p.getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (zerbrochen.contains(p.getUniqueId()) && (p.isOnGround() || p.isInWater())) heile(p);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (kaputt(e.getPlayer().getInventory().getChestplate())) zerbrochen.add(e.getPlayer().getUniqueId());
    }

    /** Stirbt man mit zerbrochener Elytra, fällt die echte. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        zerbrochen.remove(e.getEntity().getUniqueId());
        List<ItemStack> drops = e.getDrops();
        for (int i = 0; i < drops.size(); i++) if (kaputt(drops.get(i))) drops.set(i, echte(drops.get(i)));
        for (ItemStack it : e.getItemsToKeep()) if (kaputt(it)) it.setItemMeta(echte(it).getItemMeta());
        ItemStack c = e.getEntity().getInventory().getChestplate();
        if (kaputt(c)) e.getEntity().getInventory().setChestplate(echte(c));
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (kaputt(e.getCurrentItem()) || kaputt(e.getCursor())) e.setCancelled(true);
        else if (e.getWhoClicked() instanceof Player p && zerbrochen.contains(p.getUniqueId())
                && e.getSlotType() == org.bukkit.event.inventory.InventoryType.SlotType.ARMOR) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (kaputt(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    /** Mit zerbrochener Elytra keine andere Brustplatte per Rechtsklick anlegen (sonst landet die kaputte in der Hand). */
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (!zerbrochen.contains(e.getPlayer().getUniqueId()) || e.getItem() == null) return;
        if (e.getItem().getType().getEquipmentSlot() == EquipmentSlot.CHEST) e.setCancelled(true);
    }

    /**
     * Überschallknall für schnelle Elytra-Flüge (der Seelenbogen III hat seinen eigenen, kleineren in ueberschall()): Schallwelle, Knall und drei Ringe quer zur Flugrichtung, die
     * 9 Ticks lang nach außen wachsen und an der Stelle stehen bleiben. groesse skaliert die Ringe.
     */
    public static void schockwelle(JavaPlugin plugin, Location ort, Vector vor, double groesse) {
        World w = ort.getWorld();
        if (w == null) return;
        Vector a = Math.abs(vor.getY()) > 0.9 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector q1 = vor.clone().crossProduct(a).normalize(), q2 = vor.clone().crossProduct(q1).normalize();
        w.spawnParticle(Particle.SONIC_BOOM, ort, 1, 0, 0, 0, 0, null, true);
        w.spawnParticle(Particle.EXPLOSION, ort, 2, 0.3, 0.3, 0.3, 0, null, true);
        w.spawnParticle(Particle.DUST, ort, 40, 0.6, 0.6, 0.6, 0, new Particle.DustOptions(VIOLETT, 2.2f), true);
        w.playSound(ort, Sound.ENTITY_WARDEN_SONIC_BOOM, org.bukkit.SoundCategory.PLAYERS, 3.0f, 1.5f);
        w.playSound(ort, Sound.ENTITY_GENERIC_EXPLODE, org.bukkit.SoundCategory.PLAYERS, 2.0f, 1.8f);
        w.playSound(ort, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, org.bukkit.SoundCategory.PLAYERS, 4.0f, 0.6f);
        Particle.DustOptions weiss = new Particle.DustOptions(Color.fromRGB(0xF4F0FF), 2.4f);
        Particle.DustOptions lila = new Particle.DustOptions(VIOLETT2, 2.0f);
        new org.bukkit.scheduler.BukkitRunnable() {
            int k;

            @Override
            public void run() {
                if (++k > 9 || ort.getWorld() == null) {
                    cancel();
                    return;
                }
                for (int ring = 0; ring < 3; ring++) {
                    double r = (0.8 + k * (0.55 + ring * 0.25)) * groesse;
                    Location mitte = ort.clone().subtract(vor.clone().multiply((ring * 1.4 + k * 0.15) * groesse));
                    int n = (int) Math.min(64, 18 + r * 7);
                    for (int i = 0; i < n; i++) {
                        double t = Math.PI * 2 * i / n;
                        Location at = mitte.clone().add(q1.clone().multiply(Math.cos(t) * r)).add(q2.clone().multiply(Math.sin(t) * r));
                        w.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, ring == 1 ? lila : weiss, true);
                        if (ring == 0 && k <= 3 && i % 3 == 0) w.spawnParticle(Particle.END_ROD, at, 1, 0, 0, 0, 0.01, null, true);
                        if (ring == 2 && i % 4 == 0) w.spawnParticle(Particle.CLOUD, at, 1, 0, 0, 0, 0.01, null, true);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Flares (Luca 21.12.2026) ----------
    // Verzauberung für die Elytra (Buch aus dem XP-Shop oder der Legendären Kiste, auf die Elytra ziehen). Wird man
    // von einem Seelenbogen-III-Geschoss anvisiert, zündet jedes F im Flug eine Flare (wie beim Kampfjet, so viele
    // man will): jedes Geschoss, das dich jagt, folgt je Flare mit 7 zu 8 der Flare, 1 zu 8 trifft trotzdem.
    // 16 Flares, 60 s nach der letzten ist das Magazin wieder voll.

    public static final NamespacedKey KEY_FLARES = new NamespacedKey("kubysmp", "flares");
    public static final NamespacedKey KEY_FLARES_BUCH = new NamespacedKey("kubysmp", "flares_buch");
    static final int FLARES_CD = 60, FLARES_ANZAHL = 16;
    private final java.util.Map<UUID, Integer> flaresVorrat = new java.util.HashMap<>();
    private final java.util.Map<UUID, Integer> flaresNr = new java.util.HashMap<>();
    private final java.util.Map<UUID, Long> flaresBis = new java.util.HashMap<>();
    private final java.util.Map<UUID, Long> flaresCd = new java.util.HashMap<>();
    private final java.util.Map<UUID, List<Location>> flarePunkte = new java.util.HashMap<>();
    private final java.util.Map<UUID, Long> warnHinweis = new java.util.HashMap<>();

    /** Das Verzauberungsbuch „Flares“: auf eine Elytra ziehen. */
    public static ItemStack flaresBuch() {
        ItemStack it = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta m = it.getItemMeta();
        MiniMessage mm = MiniMessage.miniMessage();
        m.displayName(mm.deserialize("<!i><#FFB02E><b>Verzauberung: Flares"));
        m.lore(List.of(mm.deserialize("<!i><gray>Zieh das Buch auf eine <white>Elytra</white>."),
                mm.deserialize("<!i><gray>Wirst du vom <#8A6BFF>Seelenbogen III</#8A6BFF> anvisiert,"),
                mm.deserialize("<!i><gray>zündet jedes <white>F</white> im Flug eine Flare."),
                mm.deserialize("<!i><gray>Je Flare folgt das Geschoss mit 7 zu 8 der Flare."),
                mm.deserialize("<!i><dark_gray>16 Flares · 1 min nach der letzten wieder voll")));
        m.setEnchantmentGlintOverride(true);
        m.getPersistentDataContainer().set(KEY_FLARES_BUCH, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    static boolean istFlaresBuch(ItemStack it) {
        return it != null && it.getType() == Material.ENCHANTED_BOOK && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(KEY_FLARES_BUCH, PersistentDataType.BYTE);
    }

    static boolean hatFlares(ItemStack it) {
        return it != null && it.getType() == Material.ELYTRA && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(KEY_FLARES, PersistentDataType.BYTE);
    }

    private boolean flaresAktiv(Player p) {
        return flaresBis.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    /** Buch auf die Elytra ziehen (Klick mit dem Buch am Mauszeiger auf eine Elytra). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlaresBuch(InventoryClickEvent e) {
        ItemStack buch = e.getCursor(), ziel = e.getCurrentItem();
        if (!istFlaresBuch(buch) || ziel == null || ziel.getType() != Material.ELYTRA || kaputt(ziel)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (hatFlares(ziel)) {
            p.sendActionBar(mm.deserialize("<gray>Diese Elytra hat schon Flares."));
            return;
        }
        ItemMeta m = ziel.getItemMeta();
        m.getPersistentDataContainer().set(KEY_FLARES, PersistentDataType.BYTE, (byte) 1);
        List<net.kyori.adventure.text.Component> lore = m.lore() == null ? new java.util.ArrayList<>() : new java.util.ArrayList<>(m.lore());
        lore.add(0, mm.deserialize("<!i><#FFB02E>Flares"));
        m.lore(lore);
        ziel.setItemMeta(m);
        e.setCurrentItem(ziel);
        buch.setAmount(buch.getAmount() - 1);
        p.setItemOnCursor(buch.getAmount() <= 0 ? null : buch);
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1.2f);
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.4f);
        p.sendMessage(mm.deserialize("<#FFB02E>Flares</#FFB02E> <gray>auf die Elytra gebracht. Im Flug zündet jedes <white>F</white> eine Flare (16 Stück), wenn dich ein Seelenbogen III anvisiert."));
    }

    /** F im Flug: eine Flare zünden, wie beim Kampfjet nacheinander (Luca 21.12.2026: 16 Stück, 1 min Nachladen). */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onFlares(org.bukkit.event.player.PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (!p.isGliding() || !hatFlares(p.getInventory().getChestplate())) return;
        e.setCancelled(true);
        UUID id = p.getUniqueId();
        long jetzt = System.currentTimeMillis();
        int vorrat = vorrat(p, jetzt);
        if (vorrat <= 0) {
            long rest = flaresCd.getOrDefault(id, 0L) - jetzt;
            p.sendActionBar(mm.deserialize("<gray>Flares leer · nachgeladen in <white>" + (rest + 999) / 1000 + " s"));
            p.playSound(p.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.6f, 1.6f);
            return;
        }
        vorrat--;
        flaresVorrat.put(id, vorrat);
        flaresCd.put(id, jetzt + FLARES_CD * 1000L);         // 60 s nach der letzten Flare wieder voll
        flaresBis.put(id, jetzt + 1500);
        flaresNr.merge(id, 1, Integer::sum);
        int nr = flaresNr.get(id);
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.2f, 1.3f);
        w.playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 0.7f, 1.8f);
        p.sendActionBar(mm.deserialize("<#FFB02E><b>FLARE</b> <gray>· noch <white>" + vorrat + "</white>/" + flaresMax(p)));
        // abwechselnd links und rechts nach hinten ausstoßen
        Vector hinten = p.getLocation().getDirection().multiply(-1);
        Vector quer = hinten.clone().crossProduct(new Vector(0, 1, 0));
        if (quer.lengthSquared() < 0.01) quer = new Vector(1, 0, 0);
        quer.normalize().multiply(nr % 2 == 0 ? 0.35 : -0.35);
        Location l = p.getLocation().clone().add(0, 0.5, 0);
        Vector v = p.getVelocity().clone().multiply(0.4).add(hinten.multiply(0.35)).add(quer)
                .add(new Vector(0, 0.15 + ThreadLocalRandom.current().nextDouble() * 0.1, 0));
        List<Location> liste = flarePunkte.computeIfAbsent(id, k -> new java.util.ArrayList<>());
        liste.add(l);
        Particle.DustOptions weiss = new Particle.DustOptions(Color.fromRGB(0xFFF2C0), 1.6f);
        Particle.DustOptions orange = new Particle.DustOptions(Color.fromRGB(0xFFB02E), 1.3f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t++ > 60) {
                    liste.remove(l);
                    cancel();
                    return;
                }
                v.multiply(0.93).add(new Vector(0, -0.025, 0));
                l.add(v);
                w.spawnParticle(Particle.DUST, l, 2, 0.05, 0.05, 0.05, 0, weiss, true);
                w.spawnParticle(Particle.DUST, l, 1, 0.1, 0.1, 0.1, 0, orange, true);
                if (t % 2 == 0) w.spawnParticle(Particle.FLAME, l, 1, 0.02, 0.02, 0.02, 0.01, null, true);
                if (t % 4 == 0) w.spawnParticle(Particle.FIREWORK, l, 1, 0, 0, 0, 0.02, null, true);
                if (t % 15 == 0) w.playSound(l, Sound.BLOCK_FIRE_AMBIENT, 0.8f, 1.6f);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /** Aktueller Vorrat; 60 s nach der letzten Flare ist das Magazin wieder voll. */
    private int vorrat(Player p, long jetzt) {
        UUID id = p.getUniqueId();
        if (flaresCd.getOrDefault(id, 0L) <= jetzt) flaresVorrat.put(id, flaresMax(p));
        return flaresVorrat.getOrDefault(id, flaresMax(p));
    }

    /** Flares im Magazin (16). */
    private static int flaresMax(Player p) {
        return FLARES_ANZAHL;
    }

    /** Nummer der letzten Flare (jede neue Flare gibt jedem Geschoss einen neuen 7-zu-8-Wurf). */
    private int flareNr(Player p) {
        return flaresNr.getOrDefault(p.getUniqueId(), 0);
    }

    /** Ein Köder-Punkt der Flares (die neueste, oder null, wenn keine mehr fliegt). */
    private Location koeder(Player p) {
        List<Location> l = flarePunkte.get(p.getUniqueId());
        if (l == null || l.isEmpty()) return null;
        return l.get(l.size() - 1);
    }

    /** Hinweis bei der Raketen-Warnung (höchstens jede Sekunde). */
    private void flaresHinweis(Player q) {
        if (!hatFlares(q.getInventory().getChestplate())) return;
        long jetzt = System.currentTimeMillis();
        if (warnHinweis.getOrDefault(q.getUniqueId(), 0L) > jetzt) return;
        warnHinweis.put(q.getUniqueId(), jetzt + 1000);
        int n = vorrat(q, jetzt);
        long rest = flaresCd.getOrDefault(q.getUniqueId(), 0L) - jetzt;
        q.sendActionBar(mm.deserialize(n <= 0 ? "<#FF5A5A>⚠ Raketen-Warnung <dark_gray>· <gray>Flares leer, " + (rest + 999) / 1000 + " s"
                : "<#FF5A5A>⚠ Raketen-Warnung <dark_gray>· <#FFB02E>[F] Flare <gray>(" + n + "/" + flaresMax(q) + ")"));
    }

    // ---------- Lock-on wie beim Stinger in GTA 5 (Luca 21.12.2026) ----------
    // Seelenbogen III spannen und einen Elytra-Flieger (bis 150 Blöcke) in der Bildmitte halten: in 1,5 s baut sich
    // der Lock auf (ruhiges, schneller werdendes Ticken), dann ein durchgehender Ton. Nur mit Lock verfolgt das
    // Geschoss genau dieses Ziel, ohne Lock fliegt es geradeaus. Das Ziel hört schon beim Aufschalten die Warnung.

    static final int LOCK_TICKS = 30;
    private static final double LOCK_WINKEL = Math.toRadians(5), HALTE_WINKEL = Math.toRadians(11);
    private static SeelenBogen instanz;
    private final java.util.Map<UUID, Lock> locks = new java.util.HashMap<>();
    private final Set<UUID> testZiele = new HashSet<>();
    private final java.util.Map<UUID, Integer> testTreffer = new java.util.HashMap<>();
    private long takt;

    private static final class Lock {
        UUID ziel;
        int fortschritt, verloren, ohneBogen, ton, warn;
    }

    public static SeelenBogen get() {
        return instanz;
    }

    void starteLock() {
        instanz = this;
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::lockTakt, 20L, 1L);
    }

    private boolean lockZiel(Player schuetze, Entity e) {
        if (!(e instanceof LivingEntity le) || e.equals(schuetze) || le.isDead() || !le.isValid()) return false;
        if (testZiele.contains(e.getUniqueId())) return true;
        if (!(e instanceof Player q) || !q.isGliding()) return false;
        return q.getGameMode() != GameMode.SPECTATOR && q.getGameMode() != GameMode.CREATIVE;
    }

    private double winkel(Player p, Entity e) {
        Vector hin = e.getLocation().add(0, e.getHeight() * 0.5, 0).toVector().subtract(p.getEyeLocation().toVector());
        return hin.lengthSquared() < 0.01 ? Math.PI : p.getEyeLocation().getDirection().angle(hin);
    }

    private void lockTakt() {
        takt++;
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            boolean spannt = p.isHandRaised() && hero.stufe(p.getActiveItem()) == 3 && aktiv(p);
            Lock l = locks.get(p.getUniqueId());
            if (!spannt) {
                if (l != null && ++l.ohneBogen > 10) locks.remove(p.getUniqueId());   // kurz nach dem Schuss noch gültig
                continue;
            }
            if (l == null) {
                l = new Lock();
                locks.put(p.getUniqueId(), l);
            }
            l.ohneBogen = 0;
            Entity aktuell = l.ziel == null ? null : plugin.getServer().getEntity(l.ziel);
            boolean halten = aktuell != null && lockZiel(p, aktuell) && aktuell.getWorld().equals(p.getWorld())
                    && aktuell.getLocation().distanceSquared(p.getLocation()) < weite3() * weite3()
                    && winkel(p, aktuell) < HALTE_WINKEL && sicht(p, aktuell);
            if (halten) {
                l.verloren = 0;
                if (l.fortschritt < LOCK_TICKS) l.fortschritt++;
            } else {
                if (aktuell != null && ++l.verloren < 8) {        // kurz aus dem Fadenkreuz: Lock hält noch
                    anzeige(p, l, aktuell);
                    continue;
                }
                // neues Ziel in der Bildmitte suchen
                Entity best = null;
                double bw = LOCK_WINKEL;
                for (Entity e : p.getNearbyEntities(weite3(), weite3(), weite3())) {
                    if (!lockZiel(p, e)) continue;
                    double w = winkel(p, e);
                    if (w < bw && sicht(p, e)) {
                        bw = w;
                        best = e;
                    }
                }
                l.ziel = best == null ? null : best.getUniqueId();
                l.fortschritt = 0;
                l.verloren = 0;
                aktuell = best;
                if (best == null) {
                    if (takt % 10 == 0) p.sendActionBar(mm.deserialize("<dark_gray>[ <gray>Ziel suchen <dark_gray>]"));
                    continue;
                }
            }
            anzeige(p, l, aktuell);
        }
    }

    /** Freie Sicht auch über 128 Blöcke (hasLineOfSight gibt dort immer false). */
    private boolean sicht(Player p, Entity e) {
        Location von = p.getEyeLocation();
        Vector hin = e.getLocation().add(0, e.getHeight() * 0.5, 0).toVector().subtract(von.toVector());
        double d = hin.length();
        if (d < 0.5) return true;
        return p.getWorld().rayTraceBlocks(von, hin.normalize(), d, org.bukkit.FluidCollisionMode.NEVER, true) == null;
    }

    /** Töne und Zeichen für Schütze und Ziel während des Aufschaltens. */
    private void anzeige(Player p, Lock l, Entity ziel) {
        boolean fest = l.fortschritt >= LOCK_TICKS;
        // Schütze: weiches Ticken, schneller werdend, gelockt ein durchgehender heller Ton
        if (--l.ton <= 0) {
            if (fest) {
                l.ton = 2;
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BIT, org.bukkit.SoundCategory.PLAYERS, 0.28f, 1.68f);
            } else {
                l.ton = Math.max(3, 9 - l.fortschritt / 5);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BIT, org.bukkit.SoundCategory.PLAYERS, 0.3f, 1.0f);
            }
        }
        int balken = Math.min(5, l.fortschritt * 5 / LOCK_TICKS);
        p.sendActionBar(mm.deserialize(fest ? "<#FF3A3A><b>[ LOCK ]</b> <gray>" + ziel.getName() + " <dark_gray>· <white>schießen"
                : "<#FFD23A>[ " + "▮".repeat(balken) + "<dark_gray>" + "▯".repeat(5 - balken) + "<#FFD23A> ] <gray>aufschalten"));
        // Zeichen am Ziel, nur für den Schützen: gelb zieht sich zusammen, rot = Lock
        if (takt % 2 == 0) {
            Location c = ziel.getLocation().add(0, ziel.getHeight() * 0.5, 0);
            double k = Math.max(1, c.distance(p.getEyeLocation()) / 30);   // weit weg größer zeichnen
            double r = (fest ? 1.0 : 2.6 - 1.6 * l.fortschritt / (double) LOCK_TICKS) * k;
            Particle.DustOptions farbe = new Particle.DustOptions(fest ? Color.fromRGB(0xFF3A3A) : Color.fromRGB(0xFFD23A), (float) Math.min(4, 0.9 * k));
            Vector rechts = p.getEyeLocation().getDirection().crossProduct(new Vector(0, 1, 0));
            if (rechts.lengthSquared() < 0.01) rechts = new Vector(1, 0, 0);
            rechts.normalize();
            Vector hoch = rechts.clone().crossProduct(p.getEyeLocation().getDirection()).normalize();
            for (int i = 0; i < 4; i++) {          // vier Ecken eines Rahmens
                double sx = (i % 2 == 0 ? 1 : -1) * r, sy = (i < 2 ? 1 : -1) * r;
                Location ecke = c.clone().add(rechts.clone().multiply(sx)).add(hoch.clone().multiply(sy));
                p.spawnParticle(Particle.DUST, ecke, 1, 0, 0, 0, 0, farbe, true);
                p.spawnParticle(Particle.DUST, ecke.clone().add(rechts.clone().multiply(-Math.signum(sx) * 0.35 * k)), 1, 0, 0, 0, 0, farbe, true);
                p.spawnParticle(Particle.DUST, ecke.clone().add(hoch.clone().multiply(-Math.signum(sy) * 0.35 * k)), 1, 0, 0, 0, 0, farbe, true);
            }
        }
        // Ziel: Warnung schon beim Aufschalten (weich, wie die Raketen-Warnung)
        if (ziel instanceof Player q && --l.warn <= 0) {
            l.warn = fest ? 5 : 12;
            q.playSound(q.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, org.bukkit.SoundCategory.PLAYERS, 0.4f, fest ? 1.41f : 1.06f);
            q.sendActionBar(mm.deserialize(fest ? "<#FF5A5A>⚠ Du wirst anvisiert <dark_gray>· <gray>LOCK" : "<#FFB02E>⚠ Jemand schaltet auf dich auf"));
        }
    }

    /** Ziel des fertigen Locks dieses Schützen (oder null). */
    private LivingEntity gelockt(Player p) {
        Lock l = locks.remove(p.getUniqueId());
        if (l == null || l.fortschritt < LOCK_TICKS || l.ziel == null) return null;
        Entity e = plugin.getServer().getEntity(l.ziel);
        return e instanceof LivingEntity le && lockZiel(p, e) ? le : null;
    }

    // ---------- Testmodus (Luca 21.12.2026): selbst abschießen oder abgeschossen werden ----------

    /** Abschießen üben: ein Testziel kreist 90 s lang über dir, jeder Treffer zählt, kein echter Schaden. */
    public void testAbschiessen(Player p) {
        if (p.getInventory().firstEmpty() >= 0) {
            ItemStack bogen = hero.testItem("bogen3", 1);
            boolean hat = false;
            for (ItemStack it : p.getInventory().getContents()) if (hero.stufe(it) == 3) hat = true;
            if (!hat && bogen != null) p.getInventory().addItem(bogen);
            ItemStack pf = hero.testItem("pfeil", 1);
            if (pf != null) {
                pf.setAmount(32);
                p.getInventory().addItem(pf);
            }
        }
        testTreffer.put(p.getUniqueId(), 0);
        p.showTitle(net.kyori.adventure.title.Title.title(mm.deserialize("<#8A6BFF><b>RAKETEN-TEST</b>"),
                mm.deserialize("<gray>Spann den Seelenbogen III und halte das Ziel in der Mitte")));
        p.sendMessage(mm.deserialize("<#8A6BFF>Raketen-Test</#8A6BFF> <dark_gray>▶ <gray>Ein Testziel kreist 90 s über dir. Bogen spannen, Ziel in der Bildmitte halten, bis <#FF3A3A>[ LOCK ]</#FF3A3A> steht, dann loslassen. Ohne Lock fliegt der Schuss geradeaus."));
        Location mitte = p.getLocation().clone().add(0, 16, 0);
        long ende = System.currentTimeMillis() + 90_000;
        spawnTestZiel(p, mitte, ende);
    }

    private void spawnTestZiel(Player p, Location mitte, long ende) {
        if (!p.isOnline() || System.currentTimeMillis() > ende) {
            testEnde(p);
            return;
        }
        double start = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        double radius = 26 + ThreadLocalRandom.current().nextDouble(10);
        boolean links = ThreadLocalRandom.current().nextBoolean();
        Location sp = mitte.clone().add(Math.cos(start) * radius, 0, Math.sin(start) * radius);
        org.bukkit.entity.Phantom ph = mitte.getWorld().spawn(sp, org.bukkit.entity.Phantom.class, x -> {
            x.setAI(false);
            x.setSilent(true);
            x.setInvulnerable(true);
            x.setPersistent(false);
            x.setShouldBurnInDay(false);
            x.setGlowing(true);
            x.setSize(2);
            x.customName(mm.deserialize("<#FFD23A>Testziel"));
            x.setCustomNameVisible(true);
        });
        testZiele.add(ph.getUniqueId());
        new BukkitRunnable() {
            double a = start;
            int t = 0;

            @Override
            public void run() {
                if (!ph.isValid() || !p.isOnline() || System.currentTimeMillis() > ende) {
                    testZiele.remove(ph.getUniqueId());
                    boolean getroffen = !ph.isValid();
                    if (ph.isValid()) ph.remove();
                    if (System.currentTimeMillis() > ende || !p.isOnline()) testEnde(p);
                    else if (getroffen)            // neues Testziel nach 3 s
                        plugin.getServer().getScheduler().runTaskLater(plugin, () -> spawnTestZiel(p, mitte, ende), 60L);
                    cancel();
                    return;
                }
                t++;
                double schritt = 0.85 / radius;              // etwa 17 Blöcke pro Sekunde, wie eine Elytra im Gleitflug
                a += links ? schritt : -schritt;
                Location l = mitte.clone().add(Math.cos(a) * radius, Math.sin(t * 0.05) * 3, Math.sin(a) * radius);
                Vector tang = new Vector(-Math.sin(a), 0, Math.cos(a)).multiply(links ? 1 : -1);
                l.setDirection(tang);
                ph.teleport(l);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void testTreffer(LivingEntity ziel, Player schuetze) {
        testZiele.remove(ziel.getUniqueId());
        Location l = ziel.getLocation();
        ziel.getWorld().spawnParticle(Particle.EXPLOSION, l, 3, 0.5, 0.5, 0.5, 0, null, true);
        ziel.getWorld().playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.3f);
        ziel.remove();
        if (schuetze == null) return;
        int n = testTreffer.merge(schuetze.getUniqueId(), 1, Integer::sum);
        schuetze.showTitle(net.kyori.adventure.title.Title.title(mm.deserialize("<#FF3A3A><b>TREFFER</b>"), mm.deserialize("<gray>" + n + " im Test")));
        schuetze.playSound(schuetze.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
    }

    private void testEnde(Player p) {
        Integer n = testTreffer.remove(p.getUniqueId());
        if (n != null && p.isOnline())
            p.sendMessage(mm.deserialize("<#8A6BFF>Raketen-Test</#8A6BFF> <dark_gray>▶ <gray>Vorbei. Treffer: <white>" + n));
    }

    /**
     * Abgeschossen werden: ein unsichtbarer Test-Schütze schaltet auf dich auf, sobald du mit der Elytra fliegst, und
     * schießt drei Seelenbogen-III-Geschosse (7 s Abstand). Kein Schaden, die Elytra bleibt heil; Flares wirken.
     */
    public void testZiel(Player p) {
        p.showTitle(net.kyori.adventure.title.Title.title(mm.deserialize("<#8A6BFF><b>RAKETEN-TEST</b>"),
                mm.deserialize("<gray>Flieg mit der Elytra los, gleich wird auf dich geschossen")));
        p.sendMessage(mm.deserialize("<#8A6BFF>Raketen-Test</#8A6BFF> <dark_gray>▶ <gray>Starte mit der Elytra. Ein Test-Schütze schaltet auf dich auf und schießt 3 Geschosse. Kein Schaden. "
                + (hatFlares(p.getInventory().getChestplate()) ? "Zünde mit <white>F</white> deine Flares." : "Tipp: mit Flares auf der Elytra (<white>/boss flares</white>) kannst du ausweichen.")));
        new BukkitRunnable() {
            int t = 0, schuesse = 0, lock = 0, warn = 0;

            @Override
            public void run() {
                t++;
                if (!p.isOnline() || p.isDead() || t > 20 * 60 || schuesse >= 3) {
                    if (p.isOnline() && schuesse >= 3)
                        plugin.getServer().getScheduler().runTaskLater(plugin, () -> p.sendMessage(mm.deserialize("<#8A6BFF>Raketen-Test</#8A6BFF> <dark_gray>▶ <gray>Fertig.")), 100L);
                    cancel();
                    return;
                }
                if (!p.isGliding()) {
                    lock = 0;
                    if (t % 40 == 0) p.sendActionBar(mm.deserialize("<gray>Flieg mit der Elytra los ..."));
                    return;
                }
                if (lock < LOCK_TICKS + 20) {                // erst 1 s Pause, dann aufschalten
                    lock++;
                    if (lock > 20 && --warn <= 0) {
                        boolean fest = lock >= LOCK_TICKS + 20;
                        warn = fest ? 5 : 12;
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, org.bukkit.SoundCategory.PLAYERS, 0.4f, fest ? 1.41f : 1.06f);
                        p.sendActionBar(mm.deserialize(fest ? "<#FF5A5A>⚠ Du wirst anvisiert <dark_gray>· <gray>LOCK" : "<#FFB02E>⚠ Jemand schaltet auf dich auf"));
                    }
                    return;
                }
                // Schuss aus 55 Blöcken schräg hinter dir
                Vector hinten = p.getLocation().getDirection().setY(0);
                if (hinten.lengthSquared() < 0.01) hinten = new Vector(0, 0, 1);
                hinten.normalize().multiply(-1).rotateAroundY(Math.toRadians(ThreadLocalRandom.current().nextBoolean() ? 35 : -35));
                Location start = p.getLocation().clone().add(hinten.multiply(55)).add(0, -6, 0);
                Vector dir = p.getLocation().toVector().subtract(start.toVector()).normalize();
                start.getWorld().spawnParticle(Particle.END_ROD, start, 30, 0.6, 0.6, 0.6, 0.15, null, true);
                Geschoss g = new Geschoss(null, start, dir, 3, 1.0);
                g.festZiel(p);
                g.test = true;
                g.runTaskTimer(plugin, 1L, 1L);
                start.getWorld().playSound(start, Sound.ENTITY_BREEZE_SHOOT, 1.5f, 0.6f);
                schuesse++;
                lock = LOCK_TICKS + 20 - 140;               // 7 s bis zum nächsten Schuss (inkl. neuem Aufschalten)
            }
        }.runTaskTimer(plugin, 20L, 1L);
    }
}
