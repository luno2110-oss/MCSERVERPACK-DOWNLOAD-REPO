package de.kuby.kubysmp.boss;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.SkeletonHorse;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import de.kuby.kubysmp.waffen.WaffenFx;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Herobrine (Luca 20.12.2026), nach dem ersten Kampf aus Gumbos Herobrine-Map, als Plugin neu gebaut. Alle Mechaniken
 * der Map sind drin, jeder Angriff kündigt sich aber an (Zielkreis, Aufladen), damit man ausweichen kann.
 * <pre>
 * Leben 400 (+60 % je weiterem Spieler), Bossleiste mit Phase.
 * Angriffe (Wechsel alle 3,5 s, ab Phase 2 alle 2,5 s):
 *   Seelen-Kombo      packt den nächsten Spieler (4 Blöcke) und schlägt 1–4× zu, je 6 Schaden
 *   Seelen-Geschosse  5 Kugeln im Fächer, 16 Blöcke, je 7 Schaden
 *   Himmelssprung     springt hoch, schwebt, 4 verfolgende Kugeln, die explodieren (je 6)
 *   Riesenschwert     5-fach großes Schwert kreist 3 s um ihn, 10 Schaden
 *   Gewitter          4 s lang Zielkreise unter Spielern in 15 Blöcken, 1 s später Blitz + Explosion (8)
 *   Seelenstrahl      (Phase 2) lädt 1 s, Strahl 22 Blöcke mit Explosionen (9), Ende 12
 *   Donnerschock      (Phase 2) Welle um ihn: Blitz, Langsamkeit, Blindheit, 6 Schaden in 8 Blöcken
 * Phasen:
 *   75 %  Illusion: alle Spieler unsichtbar (40 s), 13 unsichtbare Doppelgänger in Diamantrüstung
 *   50 %  Wächter: Herobrine schwebt in der Mitte, unverwundbar, heilt sich; 4 Warden speisen ihn mit Strahlen
 *   30 %  Reiter: Herobrine kreist am Himmel, 2 Skelett-Reiter (Schwert nah, Bogen fern, Pfeile explodieren)
 *   0     Aufstieg und falscher Sieg: „besiegt“, dann färbt sich die Arena blutrot (nur für die Spieler sichtbar)
 *   Blut  Blut-Herobrine (60 % Leben): Angriffe der Drachenklinge (Swipe of Doom, Dark Punisher, Endless Swings,
 *         Last Punish bei 35 %), heilt sich, wenn ein Spieler stirbt. Erst danach ist er wirklich besiegt.
 *         (Statt Gumbos Giga-Herobrine, Luca 20.12.2026)
 * </pre>
 */
public final class Herobrine {

    enum Phase { INTRO, KAMPF, WAECHTER, REITER, TOD, FALSCH, BLUT, AUS }

    static final Color SEELE_C = Color.fromRGB(0x14FFF7);
    static final Color SEELE2_C = Color.fromRGB(0x4D7CFF);
    static final Color WEISS = Color.fromRGB(0xE8FBFF);

    private final BossArena arena;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final World w;
    private Mannequin koerper;
    private Zombie fahrer;
    private BossBar bar;
    private BukkitTask task;
    private Phase phase = Phase.INTRO;
    private double hp, maxHp;
    private long t;
    private int beschaeftigt;           // Ticks, in denen ein Angriff läuft
    private long naechster;
    private boolean frei = true;        // folgt der Körper dem Fahrer?
    private boolean unverwundbar = true;
    private boolean illusion, waechter, reiter, zweite, blut, lastPunish, rotFertig, rotAn;
    private UUID letzter;
    private boolean beuteHammer;
    private final java.util.Map<UUID, Double> beitrag = new java.util.HashMap<>();
    private record Rot(double d, org.bukkit.block.BlockState echt, org.bukkit.block.BlockState neu) {}
    private final List<Rot> rot = new ArrayList<>();

    private Color f1() {
        return blut ? WaffenFx.ROT : SEELE_C;
    }

    private Color f2() {
        return blut ? WaffenFx.DUNKELROT : SEELE2_C;
    }

    private Particle flamme() {
        return blut ? Particle.FLAME : Particle.SOUL_FIRE_FLAME;
    }
    private int leer;                   // Ticks ohne Teilnehmer
    private final List<LivingEntity> helfer = new ArrayList<>();
    private final List<Entity> deko = new ArrayList<>();
    private final Set<UUID> spielerImKampf = new HashSet<>();

    Herobrine(BossArena arena) {
        this.arena = arena;
        this.w = arena.welt();
    }

    boolean laeuft() {
        return phase != Phase.AUS;
    }

    public boolean istKoerper(Entity e) {
        return e != null && ((koerper != null && e.equals(koerper)) || (fahrer != null && e.equals(fahrer)));
    }

    public boolean istHelfer(Entity e) {
        return e != null && (helfer.contains(e) || deko.contains(e));
    }

    // ---------- Start ----------

    void start() {
        int n = Math.max(1, arena.teilnehmer().size());
        maxHp = 400 * (1 + 0.6 * (n - 1));
        hp = maxHp;
        for (Player p : arena.teilnehmer()) spielerImKampf.add(p.getUniqueId());
        bar = BossBar.bossBar(mm.deserialize("<#14FFF7><b>Herobrine</b>"), 1f, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_10);
        task = new BukkitRunnable() {
            @Override
            public void run() {
                tick();
            }
        }.runTaskTimer(arena.plugin(), 1L, 1L);
        intro();
    }

    /** Seelenfeuer-Säule fällt vom Himmel in die Mitte, dann erscheint Herobrine. */
    private void intro() {
        Location m = arena.mitte();
        for (Player p : arena.teilnehmer()) {
            p.showTitle(Title.title(mm.deserialize("<#14FFF7>Herobrine</#14FFF7>"), mm.deserialize("<gray>hat dich gehört …"),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofSeconds(1))));
            p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 20, 2, false, false, false));
            p.removePotionEffect(PotionEffectType.DARKNESS);
            p.playSound(p.getLocation(), Sound.BLOCK_PORTAL_TRAVEL, 0.6f, 0.5f);
            p.showBossBar(bar);
        }
        new BukkitRunnable() {
            double y = 110;

            @Override
            public void run() {
                if (phase == Phase.AUS) {
                    cancel();
                    return;
                }
                Location c = m.clone();
                c.setY(y);
                p(c, flamme(), 50, 1, 0.2);
                dustT(c, f1(), f2(), 2f, 30, 1.0);
                if (((int) y) % 6 == 0) w.playSound(c, Sound.AMBIENT_CAVE, 3f, 0.5f);
                y -= 2;
                if (y <= BossArena.BODEN + 1) {
                    cancel();
                    erscheinen(m);
                }
            }
        }.runTaskTimer(arena.plugin(), 20L, 1L);
    }

    private void erscheinen(Location m) {
        fahrer = w.spawn(m, Zombie.class, z -> {
            z.setInvisible(true);
            z.setSilent(true);
            z.setAdult();
            z.setShouldBurnInDay(false);
            z.setCanPickupItems(false);
            z.setPersistent(false);
            z.setRemoveWhenFarAway(false);
            z.setCollidable(false);
            z.customName(Component.text("Herobrine"));
            z.setCustomNameVisible(false);
            EntityEquipment eq = z.getEquipment();
            eq.clear();
            attr(z, Attribute.MOVEMENT_SPEED, 0.33);
            attr(z, Attribute.FOLLOW_RANGE, 80);
            attr(z, Attribute.ATTACK_DAMAGE, 20);
            attr(z, Attribute.SCALE, 0.6);
            attr(z, Attribute.KNOCKBACK_RESISTANCE, 1);
            attr(z, Attribute.MAX_HEALTH, 1000);
            z.setHealth(1000);
            z.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(arena.plugin(), "boss"), PersistentDataType.BYTE, (byte) 1);
        });
        koerper = w.spawn(m, Mannequin.class, k -> {
            k.setProfile(ResolvableProfile.resolvableProfile().name("MHF_Herobrine").build());
            k.setImmovable(true);
            k.setGravity(false);
            k.setPersistent(false);
            k.setRemoveWhenFarAway(false);
            k.customName(mm.deserialize("<#14FFF7><b>Herobrine"));
            k.setCustomNameVisible(true);
            k.setDescription(Component.empty());
            k.setGlowing(true);
            attr(k, Attribute.MAX_HEALTH, 1024);
            k.setHealth(1024);
            k.getEquipment().setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
            k.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(arena.plugin(), "boss"), PersistentDataType.BYTE, (byte) 1);
        });
        w.strikeLightningEffect(m);
        p(m.clone().add(0, 1, 0), Particle.END_ROD, 260, 2, 0.5);
        p(m.clone().add(0, 1, 0), flamme(), 260, 2, 0.5);
        w.playSound(m, Sound.ENTITY_WITHER_SPAWN, 4f, 0.6f);
        phase = Phase.KAMPF;
        unverwundbar = false;
        naechster = t + 60;
    }

    // ---------- Takt ----------

    private void tick() {
        t++;
        List<Player> ps = arena.teilnehmer();
        for (Player p : ps) if (spielerImKampf.add(p.getUniqueId())) p.showBossBar(bar);
        if (ps.isEmpty()) {
            if (++leer > 600) abbrechen("Alle Kämpfer sind weg.");
            return;
        }
        leer = 0;
        if (phase == Phase.INTRO || koerper == null) return;
        if (!koerper.isValid() || (fahrer != null && !fahrer.isValid() && (phase == Phase.KAMPF || phase == Phase.BLUT))) {
            abbrechen("Herobrine ist verschwunden.");
            return;
        }
        // Bossleiste
        bar.progress((float) Math.max(0, Math.min(1, hp / maxHp)));
        String sub = switch (phase) {
            case WAECHTER -> " <dark_gray>·</dark_gray> <gray>Die Wächter";
            case REITER -> " <dark_gray>·</dark_gray> <gray>Die Reiter";
            case TOD -> " <dark_gray>·</dark_gray> <gray>Aufstieg";
            case BLUT -> " <dark_gray>·</dark_gray> <#E01E2E>Blutrausch";
            default -> zweite ? " <dark_gray>·</dark_gray> <gray>Zorn" : "";
        };
        bar.name(mm.deserialize((blut ? "<#E01E2E><b>Blut-Herobrine</b></#E01E2E>" : "<#14FFF7><b>Herobrine</b></#14FFF7>") + sub));
        bar.color(blut ? BossBar.Color.RED : unverwundbar ? BossBar.Color.WHITE : (zweite ? BossBar.Color.PURPLE : BossBar.Color.BLUE));
        koerper.setHealth(1024);
        // Körper folgt dem (unsichtbaren) Fahrer und blickt zum nächsten Spieler
        Player nah = naechster(koerper.getLocation(), ps);
        if (frei && fahrer != null) {
            Location l = fahrer.getLocation().clone();
            if (nah != null) l.setDirection(nah.getLocation().toVector().subtract(l.toVector()));
            koerper.teleport(l);
            if (t % 20 == 0 && nah != null) fahrer.setTarget(nah);
        }
        // Aura: Seelenfeuer-Augen und Funken
        if (t % 4 == 0) {
            Location kopf = koerper.getEyeLocation();
            Vector d = kopf.getDirection().setY(0).normalize();
            Vector r = d.clone().crossProduct(new Vector(0, 1, 0)).multiply(0.13);
            Location augen = kopf.clone().add(d.clone().multiply(0.3));
            p(augen.clone().add(r), flamme(), 1, 0, 0);
            p(augen.clone().subtract(r), flamme(), 1, 0, 0);
            if (t % 8 == 0) dustT(koerper.getLocation().add(0, 1, 0), f1(), f2(), 1f, 3, 0.5);
            if (blut) w.spawnParticle(Particle.FALLING_DUST, koerper.getLocation().add(0, 1.4, 0), 3, 0.3, 0.5, 0.3, 0,
                    Material.REDSTONE_BLOCK.createBlockData(), true);
        }
        // Blut-Phase: Blutregen und Herzschlag
        if (phase == Phase.BLUT) {
            if (t % 5 == 0) for (Player p : ps) w.spawnParticle(Particle.FALLING_DUST, p.getLocation().add(0, 8, 0), 12, 8, 1, 8, 0,
                    Material.REDSTONE_BLOCK.createBlockData(), false);
            if (t % 30 == 0) for (Player p : ps) {
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.MASTER, 0.5f, 0.5f);
                spaeter(5, () -> p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.MASTER, 0.4f, 0.45f));
            }
            if (!lastPunish && beschaeftigt == 0 && hp <= maxHp * 0.35) lastPunish();
        }
        // Phasen
        if (phase == Phase.KAMPF) {
            if (!illusion && hp <= maxHp * 0.75) illusion();
            else if (!waechter && hp <= maxHp * 0.5) waechterPhase();
            else if (!reiter && hp <= maxHp * 0.3) reiterPhase();
        }
        if (hp <= 0 && phase != Phase.TOD && phase != Phase.FALSCH) {
            tod();
            return;
        }
        if (phase == Phase.WAECHTER) waechterTakt();
        if (phase == Phase.REITER) reiterTakt();
        // Angriffe
        if (beschaeftigt > 0) beschaeftigt--;
        if ((phase == Phase.KAMPF || phase == Phase.REITER || phase == Phase.BLUT) && beschaeftigt == 0 && t >= naechster) {
            if (phase == Phase.REITER) verfolger(2);
            else if (phase == Phase.BLUT) angriffBlut(nah);
            else angriff(ps, nah);
            naechster = t + (blut ? 38 : zweite ? 50 : 70);
        }
    }

    private void angriff(List<Player> ps, Player nah) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        boolean nahDran = nah != null && nah.getLocation().distanceSquared(koerper.getLocation()) < 16;
        List<Runnable> pool = new ArrayList<>();
        if (nahDran) {
            pool.add(() -> kombo(nah));
            pool.add(() -> kombo(nah));
        }
        pool.add(() -> geschosse(nah));
        pool.add(this::himmelssprung);
        pool.add(this::riesenschwert);
        pool.add(this::gewitter);
        pool.add(this::bodenbeben);
        pool.add(() -> meteore(10));
        if (zweite) {
            pool.add(() -> strahl(nah));
            pool.add(() -> strahl(nah));
            pool.add(this::donnerschock);
            pool.add(() -> sektoren(4));
            pool.add(() -> meteore(16));
        }
        pool.get(r.nextInt(pool.size())).run();
    }

    // ---------- Angriffe ----------

    /** Seelen-Kombo: packt den Spieler, zieht ihn vor sich und schlägt 1–4× zu (Seelenfeuer-Bögen). */
    private void kombo(Player ziel) {
        if (ziel == null) return;
        int schlaege = 1 + ThreadLocalRandom.current().nextInt(4);
        beschaeftigt = 14 + schlaege * 9;
        anhalten(true);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 2f, 0.6f);
        dustT(koerper.getLocation().add(0, 1.2, 0), f1(), f2(), 1.6f, 30, 0.6);
        for (int i = 0; i < schlaege; i++) {
            int ii = i;
            spaeter(14 + i * 9, () -> {
                if (!ziel.isOnline() || ziel.isDead() || !arena.istArena(ziel.getWorld())) return;
                Location k = koerper.getLocation();
                Vector d = ziel.getLocation().toVector().subtract(k.toVector()).setY(0);
                if (d.lengthSquared() < 0.01) d = k.getDirection().setY(0);
                d.normalize();
                if (ziel.getLocation().distanceSquared(k) < 36) {          // heranziehen
                    Location vor = k.clone().add(d.clone().multiply(1.8));
                    vor.setY(ziel.getLocation().getY());
                    vor.setDirection(d.clone().multiply(-1));
                    ziel.teleport(vor);
                    treffe(ziel, 6);
                }
                Location blick = k.clone();
                blick.setDirection(d);
                koerper.teleport(blick);
                koerper.swingMainHand();
                bogen(blick, ii % 2 == 0 ? 25 : -25);
                ton(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.6f + ii * 0.15f);
                ton(Sound.ENTITY_BLAZE_HURT, 0.8f, 0.5f);
            });
        }
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /** Seelenfeuer-Bogen vor Herobrine (wie die Schwert-Partikel der Map). */
    private void bogen(Location k, double kipp) {
        Location eye = k.clone().add(0, 1.2, 0);
        Vector dir = eye.getDirection().normalize();
        Vector right = dir.clone().crossProduct(new Vector(0, 1, 0)).normalize();
        Vector up = right.clone().crossProduct(dir).normalize();
        for (int i = 0; i <= 18; i++) {
            double a = Math.toRadians(-75 + 150.0 * i / 18);
            Vector arm = dir.clone().multiply(Math.cos(a)).add(right.clone().multiply(Math.sin(a)))
                    .add(up.clone().multiply(Math.sin(a) * Math.tan(Math.toRadians(kipp)))).normalize();
            for (double r = 1.2; r <= 3.2; r += 0.5) {
                Location q = eye.clone().add(arm.clone().multiply(r));
                p(q, flamme(), 1, 0, 0);
                if (r > 2.6) dustT(q, f1(), f2(), 1.2f, 1, 0);
            }
        }
    }

    /** Seelen-Geschosse: 5 Kugeln im Fächer geradeaus (16 Blöcke), je 7 Schaden. */
    private void geschosse(Player ziel) {
        beschaeftigt = 30;
        anhalten(true);
        Location k = koerper.getLocation();
        Vector d = ziel != null ? ziel.getLocation().toVector().subtract(k.toVector()).setY(0) : k.getDirection().setY(0);
        if (d.lengthSquared() < 0.01) d = new Vector(1, 0, 0);
        d.normalize();
        Location blick = k.clone();
        blick.setDirection(d);
        koerper.teleport(blick);
        ton(Sound.BLOCK_BEACON_POWER_SELECT, 1.5f, 2f);
        Vector dd = d;
        // 10 Ticks Aufladen mit Funken in der Hand
        for (int i = 0; i < 10; i += 2) spaeter(i, () -> dustT(koerper.getLocation().add(dd.clone().multiply(0.6)).add(0, 1.3, 0), f1(), f2(), 1.5f, 6, 0.2));
        spaeter(10, () -> {
            ton(Sound.ENTITY_BLAZE_SHOOT, 1.5f, 1.4f);
            for (int i = -2; i <= 2; i++) {
                Vector v = rotY(dd, Math.toRadians(i * 14));
                kugel(koerper.getLocation().add(0, 1.2, 0), v, 0.6, 27, 7, null);
            }
        });
        spaeter(30, () -> anhalten(false));
    }

    /** Fliegende Seelenkugel (gerade oder verfolgend). Treffer: Schaden und Explosion. */
    private void kugel(Location start, Vector richtung, double tempo, int leben, double schaden, Player verfolge) {
        new BukkitRunnable() {
            final Location l = start.clone();
            Vector v = richtung.clone().normalize().multiply(tempo);
            int i = 0;

            @Override
            public void run() {
                if (phase == Phase.AUS || i++ > leben) {
                    cancel();
                    return;
                }
                if (verfolge != null && verfolge.isOnline() && !verfolge.isDead()) {
                    Vector zu = verfolge.getLocation().add(0, 1, 0).toVector().subtract(l.toVector()).normalize().multiply(tempo);
                    v = v.multiply(0.8).add(zu.multiply(0.2)).normalize().multiply(tempo);
                }
                l.add(v);
                if (!l.getBlock().isPassable()) {
                    knall(l, 2.5, schaden * 0.7);
                    cancel();
                    return;
                }
                p(l, flamme(), 3, 0.05, 0.01);
                dustT(l, f1(), f2(), 1.4f, 2, 0.08);
                if (i % 5 == 0) w.playSound(l, Sound.ENTITY_BLAZE_SHOOT, 0.3f, 2f);
                for (Player p : arena.teilnehmer()) {
                    if (p.getLocation().add(0, 1, 0).distanceSquared(l) < 1.6) {
                        if (verfolge != null) knall(l, 3, schaden);
                        else {
                            treffe(p, schaden);
                            p(l, Particle.SONIC_BOOM, 1, 0, 0);
                            w.playSound(l, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.6f, 2f);
                        }
                        cancel();
                        return;
                    }
                }
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    /** Himmelssprung: springt hoch, schwebt und schickt 4 verfolgende Kugeln, dann landet er. */
    private void himmelssprung() {
        beschaeftigt = 100;
        anhalten(true);
        Location start = koerper.getLocation().clone();
        ton(Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.5f, 1.4f);
        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (phase == Phase.AUS || koerper == null) {
                    cancel();
                    return;
                }
                double hoehe = i < 15 ? i * 0.6 : i < 80 ? 9 + Math.sin(i * 0.2) * 0.3 : Math.max(0, 9 - (i - 80) * 0.5);
                Location l = start.clone().add(0, hoehe, 0);
                Player nah = naechster(l, arena.teilnehmer());
                if (nah != null) l.setDirection(nah.getLocation().toVector().subtract(l.toVector()));
                koerper.teleport(l);
                if (i % 2 == 0) {
                    p(l.clone().add(0, 0.2, 0), flamme(), 4, 0.3, 0.02);
                    ring(l.clone().subtract(0, hoehe - 0.1, 0), 1.5 + Math.min(hoehe, 9) * 0.2, f1(), 12);
                }
                if (i == 25 || i == 37 || i == 49 || i == 61) {
                    List<Player> ps = arena.teilnehmer();
                    if (!ps.isEmpty()) {
                        Player z = ps.get(ThreadLocalRandom.current().nextInt(ps.size()));
                        ton(Sound.ENTITY_BLAZE_SHOOT, 1f, 0.6f);
                        kugel(l.clone().add(0, 1, 0), new Vector(0, 0.5, 0), 0.45, 120, 6, z);
                    }
                }
                if (i == 99) {
                    p(start, Particle.EXPLOSION, 3, 1, 0);
                    w.playSound(start, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2f, 0.6f);
                    anhalten(false);
                    cancel();
                }
                i++;
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    /** Riesenschwert: ein 5-fach großes Schwert wächst und kreist 3 s um ihn (10 Schaden). */
    private void riesenschwert() {
        beschaeftigt = 80;
        anhalten(true);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 2f, 0.5f);
        ton(Sound.ENTITY_PLAYER_ATTACK_STRONG, 2f, 0.6f);
        Location m = koerper.getLocation();
        ItemDisplay schwert = w.spawn(m.clone().add(0, 1, 0), ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.DIAMOND_SWORD));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f((float) Math.toRadians(-90), 0, 0, 1),
                    new Vector3f(0.01f, 0.01f, 0.01f), new AxisAngle4f()));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTeleportDuration(1);
            d.setGlowing(true);
            d.setGlowColorOverride(f1());
        });
        deko.add(schwert);
        spaeter(1, () -> {
            schwert.setInterpolationDelay(0);
            schwert.setInterpolationDuration(10);
            schwert.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f((float) Math.toRadians(-90), 0, 0, 1),
                    new Vector3f(5, 5, 5), new AxisAngle4f()));
        });
        Set<UUID> getroffen = new HashSet<>();
        new BukkitRunnable() {
            int i = 0;
            double winkel = 0;

            @Override
            public void run() {
                if (phase == Phase.AUS || i > 75 || koerper == null) {
                    schwert.remove();
                    deko.remove(schwert);
                    anhalten(false);
                    cancel();
                    return;
                }
                Location c = koerper.getLocation();
                double tempo = i < 12 ? 0.05 : 0.35;
                winkel += tempo;
                Location s = c.clone().add(Math.cos(winkel) * 4, 1.2, Math.sin(winkel) * 4);
                s.setYaw((float) Math.toDegrees(winkel) - 90);
                s.setPitch(0);
                schwert.teleport(s);
                dustT(s, f1(), f2(), 2.5f, 6, 0.4);
                if (i % 2 == 0) dustT(c.clone().add(0, 1, 0), f1(), f2(), 0.6f, 20, 3);
                if (i % 6 == 0) w.playSound(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.5f);
                if (i >= 12) for (Player p : arena.teilnehmer()) {
                    if (p.getLocation().distanceSquared(s) < 9 || p.getLocation().add(0, 1, 0).distanceSquared(s.clone().add(c).multiply(0.5)) < 4) {
                        if (getroffen.add(p.getUniqueId())) {
                            treffe(p, 10);
                            p.setVelocity(p.getLocation().toVector().subtract(c.toVector()).setY(0).normalize().multiply(1.2).setY(0.5));
                            w.playSound(p.getLocation(), Sound.ENTITY_CREAKING_ATTACK, 1.5f, 0.6f);
                        }
                    }
                }
                if (i % 20 == 0) getroffen.clear();
                i++;
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    /** Gewitter: 4 s lang Zielkreise unter Spielern in 15 Blöcken, 1 s später Blitz und Explosion. */
    private void gewitter() {
        beschaeftigt = 20;
        ton(Sound.ENTITY_PARROT_IMITATE_ENDER_DRAGON, 2f, 0.5f);
        p(koerper.getLocation().add(0, 2.5, 0), Particle.ELECTRIC_SPARK, 40, 0.6, 0.2);
        for (int welle = 0; welle < 4; welle++) {
            spaeter(welle * 20L, () -> {
                for (Player p : arena.teilnehmer()) {
                    if (koerper == null || p.getLocation().distanceSquared(koerper.getLocation()) > 225 || !p.isOnGround()) continue;
                    Location at = p.getLocation().clone();
                    zielkreis(at, 2.2, 20);
                    spaeter(20, () -> {
                        if (phase == Phase.AUS) return;
                        p(at.clone().add(0, 0.5, 0), Particle.SONIC_BOOM, 1, 0, 0);
                        for (int y = 0; y < 18; y += 2) p(at.clone().add(0, y, 0), Particle.END_ROD, 3, 0.15, 0.02);
                        w.strikeLightningEffect(at);
                        knall(at, 3, 8);
                    });
                }
            });
        }
    }

    /** Seelenstrahl (Phase 2): lädt 1 s mit Vorschau-Linie, dann rast der Strahl 22 Blöcke mit Explosionen. */
    private void strahl(Player ziel) {
        beschaeftigt = 50;
        anhalten(true);
        Location k = koerper.getLocation();
        Vector d = ziel != null ? ziel.getLocation().toVector().subtract(k.toVector()).setY(0) : k.getDirection().setY(0);
        if (d.lengthSquared() < 0.01) d = new Vector(1, 0, 0);
        Vector dir = d.normalize();
        Location blick = k.clone();
        blick.setDirection(dir);
        koerper.teleport(blick);
        ton(Sound.BLOCK_BEACON_POWER_SELECT, 2f, 0.6f);
        ton(Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.8f);
        for (int i = 0; i < 20; i += 3) {
            spaeter(i, () -> {
                for (double s = 1; s <= 22; s += 1) dust(k.clone().add(0, 0.2, 0).add(dir.clone().multiply(s)), f2(), 1f, 1, 0.05);
            });
        }
        Set<UUID> getroffen = new HashSet<>();
        new BukkitRunnable() {
            int s = 1;

            @Override
            public void run() {
                if (phase == Phase.AUS || s > 22) {
                    if (s > 22) knall(k.clone().add(dir.clone().multiply(22)).add(0, 1, 0), 5, 12);
                    anhalten(false);
                    cancel();
                    return;
                }
                Location at = k.clone().add(0, 1, 0).add(dir.clone().multiply(s));
                if (!at.getBlock().isPassable()) {
                    knall(at, 4, 12);
                    anhalten(false);
                    cancel();
                    return;
                }
                p(at, Particle.SONIC_BOOM, 1, 0, 0);
                dustT(at, f1(), f2(), 2f, 10, 0.2);
                p(at, Particle.END_ROD, 6, 0.4, 0.1);
                if (s % 3 == 0) knallOhne(at, 2.5, 9, getroffen);
                else for (Player p : arena.teilnehmer())
                    if (p.getLocation().add(0, 1, 0).distanceSquared(at) < 2.5 && getroffen.add(p.getUniqueId())) treffe(p, 9);
                s++;
            }
        }.runTaskTimer(arena.plugin(), 20L, 1L);
    }

    /** Donnerschock (Phase 2): Welle um ihn, Blitz, Langsamkeit, Blindheit und 6 Schaden in 8 Blöcken. */
    private void donnerschock() {
        beschaeftigt = 30;
        anhalten(true);
        Location m = koerper.getLocation();
        ton(Sound.BLOCK_END_PORTAL_FRAME_FILL, 2f, 0.5f);
        for (int i = 0; i < 16; i += 2) {
            int ii = i;
            spaeter(i, () -> ring(m.clone().add(0, 0.1, 0), 8 - ii * 0.45, f1(), 40));
        }
        spaeter(16, () -> {
            p(m.clone().add(0, 1, 0), Particle.END_ROD, 300, 0.5, 0.4);
            p(m.clone().add(0, 1, 0), flamme(), 300, 0.5, 0.4);
            for (Player p : arena.teilnehmer()) {
                if (p.getLocation().distanceSquared(m) > 64) continue;
                w.strikeLightningEffect(p.getLocation());
                treffe(p, 6);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 3, true, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, true, true, true));
            }
        });
        spaeter(30, () -> anhalten(false));
    }

    private void verfolger(int n) {
        List<Player> ps = arena.teilnehmer();
        if (ps.isEmpty() || koerper == null) return;
        ton(Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.6f);
        for (int i = 0; i < n; i++) {
            Player z = ps.get(ThreadLocalRandom.current().nextInt(ps.size()));
            kugel(koerper.getLocation().add(0, 1, 0), new Vector(0, -0.3, 0), 0.45, 120, 6, z);
        }
    }

    // ---------- Phasen ----------

    /** 75 %: Illusion. Alle Spieler werden unsichtbar, 8 unsichtbare Doppelgänger in Diamantrüstung mischen sich dazu. */
    private void illusion() {
        illusion = true;
        Location m = koerper.getLocation();
        p(m.clone().add(0, 1, 0), Particle.END_ROD, 300, 0.5, 0.3);
        p(m.clone().add(0, 1, 0), flamme(), 300, 0.5, 0.3);
        w.playSound(m, Sound.ENTITY_WITHER_SPAWN, 3f, 1.2f);
        for (Player p : arena.teilnehmer()) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 800, 0, false, false, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, false, false, false));
            p.showTitle(Title.title(Component.empty(), mm.deserialize("<#14FFF7>Wem kannst du noch trauen?"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
        }
        for (int i = 0; i < 13; i++) {
            double a = Math.PI * 2 * i / 13;
            Location at = m.clone().add(Math.cos(a) * 8, 0, Math.sin(a) * 8);
            Skeleton s = w.spawn(at, Skeleton.class, sk -> {
                sk.setInvisible(true);
                sk.setSilent(true);
                sk.setShouldBurnInDay(false);
                sk.setPersistent(false);
                EntityEquipment eq = sk.getEquipment();
                eq.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
                eq.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
                eq.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
                eq.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
                eq.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
                eq.setHelmetDropChance(0);
                eq.setChestplateDropChance(0);
                eq.setLeggingsDropChance(0);
                eq.setBootsDropChance(0);
                eq.setItemInMainHandDropChance(0);
                attr(sk, Attribute.MAX_HEALTH, 20);
                sk.setHealth(20);
                attr(sk, Attribute.FOLLOW_RANGE, 64);
                sk.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 0, false, false));
            });
            helfer.add(s);
            p(at.clone().add(0, 1, 0), flamme(), 30, 0.3, 0.05);
            spaeter(800, () -> {
                if (s.isValid()) {
                    p(s.getLocation().add(0, 1, 0), flamme(), 20, 0.3, 0.05);
                    s.remove();
                }
                helfer.remove(s);
            });
        }
    }

    /** 50 %: Wächter. Herobrine schwebt unverwundbar in der Mitte und heilt sich, 4 Warden speisen ihn. */
    private void waechterPhase() {
        waechter = true;
        phase = Phase.WAECHTER;
        unverwundbar = true;
        anhalten(true);
        beschaeftigt = 0;
        Location ziel = arena.mitte().add(0, 11, 0);
        Location von = koerper.getLocation().clone();
        for (int i = 0; i <= 40; i++) {
            int ii = i;
            spaeter(i, () -> {
                if (koerper == null) return;
                Location l = von.clone().add(ziel.clone().subtract(von).toVector().multiply(ii / 40.0));
                koerper.teleport(l);
                p(l.clone().add(0, 1, 0), Particle.END_ROD, 3, 0.4, 0.05);
            });
        }
        w.playSound(ziel, Sound.ENTITY_ENDER_DRAGON_GROWL, 4f, 0.6f);
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(Component.empty(), mm.deserialize("<#14FFF7>Besiege die Wächter!"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
        // 4 Wächter; ab 7 Spielern je 2 Spieler einer mehr, höchstens 6 (Luca 20.12.)
        int n = arena.teilnehmer().size();
        int anzahl = n <= 6 ? 4 : Math.min(6, 4 + (n - 5) / 2);
        for (int i = 0; i < anzahl; i++) {
            double a = Math.PI * 2 * i / anzahl;
            Location at = new Location(w, Math.cos(a) * 37 + 0.5, BossArena.BODEN, Math.sin(a) * 37 + 0.5);
            Warden wa = w.spawn(at, Warden.class, x -> {
                x.setPersistent(false);
                x.setRemoveWhenFarAway(false);
                attr(x, Attribute.MAX_HEALTH, 140);
                x.setHealth(140);
                x.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 1, false, false));
                x.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, PotionEffect.INFINITE_DURATION, 1, false, false));
                x.setGlowing(true);
                x.customName(mm.deserialize("<#4D7CFF>Wächter"));
            });
            helfer.add(wa);
            p(at.clone().add(0, 1, 0), Particle.END_ROD, 200, 0.6, 0.3);
            p(at.clone().add(0, 1, 0), flamme(), 200, 0.6, 0.3);
            w.strikeLightningEffect(at);
        }
    }

    private void waechterTakt() {
        List<Warden> leben = new ArrayList<>();
        for (LivingEntity e : helfer) if (e instanceof Warden wa && wa.isValid() && !wa.isDead()) leben.add(wa);
        Location kopf = koerper.getLocation().add(0, 1, 0);
        if (t % 3 == 0) for (Warden wa : leben) {
            Location von = wa.getLocation().add(0, 1.5, 0);
            w.spawnParticle(Particle.TRAIL, von, 6, 0.3, 0.3, 0.3, 0, new Particle.Trail(kopf, f1(), 30), true);
            w.spawnParticle(Particle.TRAIL, von, 4, 0.3, 0.3, 0.3, 0, new Particle.Trail(kopf, WEISS, 30), true);
            Player nah = naechster(wa.getLocation(), arena.teilnehmer());
            if (nah != null && t % 20 == 0) wa.setAnger(nah, 150);
        }
        if (t % 20 == 0 && !leben.isEmpty()) hp = Math.min(maxHp * 0.5, hp + maxHp * 0.01 * leben.size());
        if (t % 6 == 0) {
            p(kopf, flamme(), 8, 0.6, 0.03);
            koerper.teleport(koerper.getLocation().add(0, Math.sin(t * 0.1) * 0.03, 0));
        }
        if (leben.isEmpty()) {
            helfer.removeIf(e -> e instanceof Warden);
            zweite = true;
            landen(Phase.KAMPF);
            for (Player p : arena.teilnehmer())
                p.showTitle(Title.title(Component.empty(), mm.deserialize("<#9A7BFF>Herobrine wird zornig …"),
                        Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
        }
    }

    /** 30 %: Reiter. Herobrine kreist am Himmel (unverwundbar), 2 Skelett-Reiter jagen die Spieler. */
    private void reiterPhase() {
        reiter = true;
        phase = Phase.REITER;
        unverwundbar = true;
        anhalten(true);
        w.playSound(koerper.getLocation(), Sound.ENTITY_WITHER_SPAWN, 3f, 0.8f);
        p(koerper.getLocation().add(0, 1, 0), Particle.END_ROD, 300, 0.5, 0.3);
        for (Player p : arena.teilnehmer())
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20, 0, false, false, false));
        for (int i = 0; i < 2; i++) {
            Location at = new Location(w, i == 0 ? 0.5 : 0.5, BossArena.BODEN, i == 0 ? -37.5 : 37.5);
            Skeleton reiterSk = w.spawn(at, Skeleton.class, sk -> {
                sk.setShouldBurnInDay(false);
                sk.setPersistent(false);
                EntityEquipment eq = sk.getEquipment();
                eq.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
                eq.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
                eq.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
                eq.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
                eq.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
                eq.setHelmetDropChance(0);
                eq.setChestplateDropChance(0);
                eq.setLeggingsDropChance(0);
                eq.setBootsDropChance(0);
                eq.setItemInMainHandDropChance(0);
                attr(sk, Attribute.MAX_HEALTH, 40);
                sk.setHealth(40);
                attr(sk, Attribute.FOLLOW_RANGE, 100);
                attr(sk, Attribute.ATTACK_KNOCKBACK, 1.5);
                sk.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, 0, false, false));
                sk.customName(mm.deserialize("<#4D7CFF>Reiter"));
                sk.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(arena.plugin(), "boss_reiter"), PersistentDataType.BYTE, (byte) 1);
            });
            SkeletonHorse pferd = w.spawn(at, SkeletonHorse.class, h -> {
                h.setTamed(true);
                h.setPersistent(false);
                attr(h, Attribute.MAX_HEALTH, 40);
                h.setHealth(40);
                attr(h, Attribute.MOVEMENT_SPEED, 0.32);
                attr(h, Attribute.EXPLOSION_KNOCKBACK_RESISTANCE, 1);
            });
            pferd.addPassenger(reiterSk);
            helfer.add(reiterSk);
            helfer.add(pferd);
            w.strikeLightningEffect(at);
            p(at.clone().add(0, 1, 0), flamme(), 120, 0.6, 0.2);
        }
    }

    private void reiterTakt() {
        // Herobrine kreist am Himmel
        double a = t * 0.025;
        Location l = arena.mitte().add(Math.cos(a) * 16, 14 + Math.sin(t * 0.05), Math.sin(a) * 16);
        Player nah = naechster(l, arena.teilnehmer());
        if (nah != null) l.setDirection(nah.getLocation().toVector().subtract(l.toVector()));
        koerper.teleport(l);
        if (t % 3 == 0) p(l.clone().add(0, -0.2, 0), flamme(), 3, 0.3, 0.02);
        boolean einer = false;
        for (LivingEntity e : helfer) {
            if (!(e instanceof Skeleton sk) || !sk.isValid() || sk.isDead()) continue;
            einer = true;
            if (t % 10 != 0) continue;
            Player z = naechster(sk.getLocation(), arena.teilnehmer());
            if (z == null) continue;
            sk.setTarget(z);
            boolean fern = z.getLocation().distanceSquared(sk.getLocation()) > 36;
            Material soll = fern ? Material.BOW : Material.DIAMOND_SWORD;
            if (sk.getEquipment().getItemInMainHand().getType() != soll) {
                ItemStack it = new ItemStack(soll);
                if (fern) it.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.POWER, 5);
                sk.getEquipment().setItemInMainHand(it);
            }
            if (sk.getVehicle() instanceof SkeletonHorse h) p(h.getLocation(), flamme(), 6, 0.3, 0.02);
        }
        if (!einer) {
            helfer.removeIf(e -> e instanceof SkeletonHorse || e instanceof Skeleton);
            landen(Phase.KAMPF);
        }
    }

    /** Pfeil eines Reiters schlägt ein: kleine Explosion (vom Listener). */
    public void reiterPfeil(Location l) {
        knall(l, 3, 5);
        p(l, Particle.SONIC_BOOM, 1, 0, 0);
        w.playSound(l, Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1.5f, 0.5f);
    }

    private void landen(Phase danach) {
        Location von = koerper.getLocation().clone();
        Location ziel = fahrer != null ? fahrer.getLocation().clone() : arena.mitte();
        if (fahrer != null && ziel.distanceSquared(arena.mitte()) > 45 * 45) {
            ziel = arena.mitte();
            fahrer.teleport(ziel);
        }
        Location z = ziel;
        for (int i = 0; i <= 30; i++) {
            int ii = i;
            spaeter(i, () -> {
                if (koerper == null) return;
                koerper.teleport(von.clone().add(z.clone().subtract(von).toVector().multiply(ii / 30.0)));
            });
        }
        spaeter(31, () -> {
            if (phase == Phase.AUS) return;
            p(z, Particle.EXPLOSION, 4, 1, 0);
            w.playSound(z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, 0.5f);
            knall(z, 4, 6);
            phase = danach;
            unverwundbar = false;
            anhalten(false);
            naechster = t + 40;
        });
    }

    /** 0 HP: Herobrine steigt drehend in den Himmel und vergeht. */
    private void tod() {
        phase = Phase.TOD;
        unverwundbar = true;
        anhalten(true);
        for (LivingEntity e : helfer) if (e.isValid()) e.remove();
        helfer.clear();
        Location start = koerper.getLocation().clone();
        w.playSound(start, Sound.ENTITY_WITHER_DEATH, 4f, 0.6f);
        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (koerper == null || !koerper.isValid()) {
                    cancel();
                    return;
                }
                Location l = start.clone().add(0, i * 0.3, 0);
                l.setYaw(i * 18f);
                koerper.teleport(l);
                dustT(l.clone().add(0, 0.5, 0), f1(), f2(), 2f, 10, 0.1);
                p(l.clone().add(0, 1, 0), Particle.END_ROD, 8, 0.1, 0.05);
                if (i % 10 == 0) w.playSound(l, Sound.AMBIENT_CAVE, 3f, 0.6f);
                if (i++ >= 70) {
                    p(l.clone().add(0, 1, 0), Particle.END_ROD, 400, 0.3, 0.6);
                    p(l.clone().add(0, 1, 0), Particle.EXPLOSION_EMITTER, 1, 0, 0);
                    w.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
                    cancel();
                    if (blut) sieg();
                    else falscherSieg();
                }
            }
        }.runTaskTimer(arena.plugin(), 20L, 1L);
    }

    private void sieg() {
        for (Player p : arena.teilnehmer()) {
            p.showTitle(Title.title(mm.deserialize("<#14FFF7><b>HEROBRINE BESIEGT</b>"), mm.deserialize("<gray>In 15 Sekunden geht es zurück."),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            p.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
        rotAus();
        arena.belohne(arena.teilnehmer(), killer(), beuteHammer);
        arena.besiegt(arena.teilnehmer());
        arena.plugin().getLogger().info("[Boss] Herobrine besiegt von " + arena.teilnehmer().stream().map(Player::getName).toList());
        beenden();
        spaeterImmer(300, () -> {
            for (Player p : new ArrayList<>(arena.teilnehmer())) arena.zurueck(p, true);
        });
    }

    /** Abbruch (Stopp, alle weg, Neustart): alles weg, Spieler bleiben stehen (Rückweg über /boss verlassen). */
    void abbrechen(String grund) {
        if (phase == Phase.AUS) return;
        for (Player p : arena.teilnehmer()) {
            p.sendActionBar(mm.deserialize("<gray>" + grund));
            p.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
        beenden();
    }

    private void beenden() {
        rotAus();
        phase = Phase.AUS;
        if (task != null) task.cancel();
        if (bar != null) for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
        for (LivingEntity e : helfer) if (e.isValid()) e.remove();
        for (Entity e : deko) if (e.isValid()) e.remove();
        helfer.clear();
        deko.clear();
        if (koerper != null) koerper.remove();
        if (fahrer != null) fahrer.remove();
        koerper = null;
        fahrer = null;
    }

    // ---------- Schaden am Boss ----------

    /** Treffer am Körper oder Fahrer: zieht Leben ab (vom Listener, Schaden schon berechnet). */
    public boolean schaden(double betrag, Entity quelle) {
        if (phase == Phase.AUS || koerper == null) return false;
        if (unverwundbar || phase == Phase.INTRO || phase == Phase.TOD || phase == Phase.FALSCH) {
            p(koerper.getLocation().add(0, 1, 0), Particle.END_ROD, 6, 0.4, 0.05);
            w.playSound(koerper.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 2f);
            return false;
        }
        hp -= betrag;
        if (quelle instanceof Player qp) {
            letzter = qp.getUniqueId();
            beitrag.merge(qp.getUniqueId(), betrag, Double::sum);
        }
        dustT(koerper.getLocation().add(0, 1, 0), f1(), f2(), 1.2f, 6, 0.4);
        return true;
    }

    /** Der unsichtbare Fahrer hat zugeschlagen: der Körper holt mit dem Schwert aus. */
    public void schlag() {
        if (koerper != null) koerper.swingMainHand();
    }

    public double hp() {
        return hp;
    }

    public double maxHp() {
        return maxHp;
    }

    public String phaseName() {
        return phase.name();
    }

    // ---------- Falscher Sieg und Blut-Herobrine (Luca 20.12.2026) ----------

    /** Nach dem ersten „Tod“: alles sieht nach Sieg aus, dann färbt sich die Arena blutrot und er kehrt zurück. */
    private void falscherSieg() {
        phase = Phase.FALSCH;
        unverwundbar = true;
        anhalten(true);
        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
        if (koerper != null) koerper.teleport(arena.mitte().add(0, 120, 0));
        for (Player p : arena.teilnehmer()) {
            p.showTitle(Title.title(mm.deserialize("<#14FFF7><b>HEROBRINE BESIEGT</b>"), mm.deserialize("<gray>In 15 Sekunden geht es zurück."),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            p.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
        rotScannen();
        // Held: wer in Phase 1 den letzten Treffer gesetzt hat, bekommt die Beute (Luca 20.12.2026).
        // Andere können sie ihm per PvP abnehmen; wer sie nach dem Sieg trägt, behält sie.
        beuteHammer = !arena.hammerVergeben();
        Player held = killer();
        if (held != null) spaeter(60, () -> {
            if (!held.isOnline() || !arena.istArena(held.getWorld())) return;
            held.getInventory().addItem(arena.beute(beuteHammer));
            String was = beuteHammer ? "<#FFC83A>Götterhammer</#FFC83A>" : "<#E01E2E>Herobrines Streitkolben</#E01E2E>";
            for (Player p : arena.teilnehmer()) {
                p.sendMessage(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <white>" + held.getName() + " <gray>hat den letzten Treffer gesetzt und hält jetzt den " + was + "."));
                if (!p.equals(held)) p.sendMessage(mm.deserialize("<dark_gray>Wer ihn nach dem Sieg trägt, behält ihn …"));
            }
            held.showTitle(Title.title(mm.deserialize(was), mm.deserialize("<gray>Du bist der Held. Pass gut darauf auf."),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500))));
            held.playSound(held.getLocation(), Sound.ITEM_TOTEM_USE, 0.8f, 1.2f);
        });
        for (int i = 0; i < 4; i++) {
            float laut = 0.4f + i * 0.3f;
            spaeter(120 + i * 14L, () -> {
                for (Player p : arena.teilnehmer()) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.MASTER, laut, 0.5f);
                    spaeterImmer(5, () -> p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.MASTER, laut * 0.8f, 0.45f));
                }
            });
        }
        spaeter(176, () -> {
            for (Player p : arena.teilnehmer()) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, false, false, false));
                p.setPlayerTime(18000, false);
                p.setPlayerWeather(org.bukkit.WeatherType.DOWNFALL);
                p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, SoundCategory.MASTER, 1f, 0.5f);
            }
            rotWelle();
        });
        spaeter(230, this::blutAuftritt);
    }

    /** Blöcke der Arena einlesen (in Scheiben, damit der Server nicht hängt) und die rote Fassung vorbereiten. */
    private void rotScannen() {
        rot.clear();
        rotFertig = false;
        new BukkitRunnable() {
            int x = -56;

            @Override
            public void run() {
                if (phase == Phase.AUS) {
                    cancel();
                    return;
                }
                for (int bis = Math.min(56, x + 7); x <= bis; x++)
                    for (int z = -56; z <= 56; z++)
                        for (int y = 5; y <= 80; y++) {
                            org.bukkit.block.Block b = w.getBlockAt(x, y, z);
                            if (b.getType().isAir()) continue;
                            org.bukkit.block.data.BlockData r = rotFassung(b.getBlockData());
                            if (r == null) continue;
                            org.bukkit.block.BlockState echt = b.getState(), neu = b.getState();
                            neu.setBlockData(r);
                            rot.add(new Rot(Math.sqrt(x * x + z * z), echt, neu));
                        }
                if (x > 56) {
                    rot.sort(Comparator.comparingDouble(Rot::d));
                    rotFertig = true;
                    cancel();
                }
            }
        }.runTaskTimer(arena.plugin(), 1L, 1L);
    }

    private static org.bukkit.block.data.BlockData rotFassung(org.bukkit.block.data.BlockData d) {
        String s = d.getAsString(), name = s, rest = "";
        int k = s.indexOf('[');
        if (k >= 0) {
            name = s.substring(0, k);
            rest = s.substring(k);
        }
        String neu = switch (name) {
            case "minecraft:blackstone" -> "minecraft:nether_wart_block";
            case "minecraft:polished_blackstone_bricks", "minecraft:polished_blackstone" -> "minecraft:red_nether_bricks";
            case "minecraft:chiseled_polished_blackstone" -> "minecraft:chiseled_nether_bricks";
            case "minecraft:polished_blackstone_brick_slab", "minecraft:polished_blackstone_slab" -> "minecraft:red_nether_brick_slab";
            case "minecraft:polished_blackstone_brick_stairs", "minecraft:polished_blackstone_stairs", "minecraft:blackstone_stairs" -> "minecraft:red_nether_brick_stairs";
            case "minecraft:polished_blackstone_brick_wall", "minecraft:polished_blackstone_wall", "minecraft:blackstone_wall" -> "minecraft:red_nether_brick_wall";
            case "minecraft:soul_fire" -> "minecraft:fire";
            case "minecraft:soul_soil" -> "minecraft:netherrack";
            case "minecraft:diamond_block" -> "minecraft:redstone_block";
            default -> null;
        };
        if (neu == null) return null;
        try {
            return org.bukkit.Bukkit.createBlockData(neu + (neu.endsWith("fire") || neu.endsWith("netherrack") || neu.endsWith("block") ? "" : rest));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Rote Welle von der Mitte nach außen (nur für die Spieler sichtbar, die echten Blöcke bleiben). */
    private void rotWelle() {
        new BukkitRunnable() {
            double r = 0;
            int i = 0;

            @Override
            public void run() {
                if (phase == Phase.AUS) {
                    cancel();
                    return;
                }
                if (!rotFertig) return;
                r += 2.2;
                List<org.bukkit.block.BlockState> stueck = new ArrayList<>();
                while (i < rot.size() && rot.get(i).d() <= r) stueck.add(rot.get(i++).neu());
                if (!stueck.isEmpty()) for (Player p : arena.teilnehmer()) p.sendBlockChanges(stueck);
                Location m = arena.mitte();
                for (int k = 0; k < 48; k++) {
                    double a = Math.PI * 2 * k / 48;
                    dust(m.clone().add(Math.cos(a) * r, 0.3, Math.sin(a) * r), WaffenFx.ROT, 2.4f, 1, 0.1);
                }
                if (i >= rot.size()) {
                    rotAn = true;
                    cancel();
                }
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    /** Die echten Blöcke wieder zeigen (Kampfende), Zeit und Wetter wie vorher. */
    private void rotAus() {
        if (blut) arena.biom(org.bukkit.block.Biome.SOUL_SAND_VALLEY);
        if (rot.isEmpty()) return;
        List<org.bukkit.block.BlockState> echt = new ArrayList<>();
        for (Rot r : rot) echt.add(r.echt());
        for (Player p : arena.teilnehmer()) {
            p.sendBlockChanges(echt);
            p.resetPlayerTime();
            p.resetPlayerWeather();
        }
        rot.clear();
        rotAn = false;
    }

    /** Blut-Herobrine kehrt zurück: roter Blitz in der Mitte, volle (neue) Leiste. */
    private void blutAuftritt() {
        Location m = arena.mitte();
        WaffenFx.roterBlitz(m);
        WaffenFx.roterBlitz(m.clone().add(1, 0, 0));
        w.playSound(m, Sound.ENTITY_WITHER_SPAWN, 5f, 0.5f);
        w.playSound(m, Sound.ENTITY_ENDER_DRAGON_GROWL, 5f, 0.5f);
        blut = true;
        arena.biom(org.bukkit.block.Biome.CRIMSON_FOREST);
        maxHp = maxHp * 1.2;          // Blut-Herobrine hält mehr aus als die erste Form (Luca 20.12.)
        hp = maxHp;
        if (fahrer != null) {
            fahrer.teleport(m);
            attr(fahrer, Attribute.MOVEMENT_SPEED, 0.38);
            attr(fahrer, Attribute.ATTACK_DAMAGE, 26);
        }
        if (koerper != null) {
            koerper.teleport(m);
            koerper.setGlowing(false);
            koerper.customName(mm.deserialize("<#E01E2E><b>Blut-Herobrine"));
            attr(koerper, Attribute.SCALE, 1.2);
            koerper.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SWORD));
        }
        for (Player p : arena.teilnehmer()) {
            p.showTitle(Title.title(mm.deserialize("<#E01E2E><b>BLUT-HEROBRINE</b>"), mm.deserialize("<gray>Du dachtest, du hättest gewonnen?"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofSeconds(1))));
            p.showBossBar(bar);
        }
        phase = Phase.BLUT;
        unverwundbar = false;
        anhalten(false);
        naechster = t + 50;
    }

    private void angriffBlut(Player nah) {
        boolean nahDran = nah != null && nah.getLocation().distanceSquared(koerper.getLocation()) < 36;
        List<Runnable> pool = new ArrayList<>();
        // nur eigene Angriffe (Luca 20.12.: die Blut-Phase soll sich anders spielen als die erste)
        if (nahDran) {
            pool.add(() -> blutSwipes(nah));
            pool.add(() -> blutSwipes(nah));
        }
        pool.add(this::darkPunisher);
        pool.add(this::darkPunisher);
        pool.add(this::endlessSwings);
        pool.add(this::blutmarke);
        pool.add(this::blutmarke);
        pool.add(() -> schattenschritt(nah));
        pool.add(() -> schattenschritt(nah));
        pool.add(this::blutnova);
        pool.add(this::blutnova);
        pool.add(this::blutgeysire);
        pool.add(this::blutgeysire);
        pool.add(() -> meteore(24));
        pool.add(() -> sektoren(8));
        pool.add(this::bodenbeben);
        pool.get(ThreadLocalRandom.current().nextInt(pool.size())).run();
    }

    /** Swipe of Doom (wie die Drachenklinge): drei rote Schwünge hintereinander, je 7 Schaden und Feuer. */
    private void blutSwipes(Player ziel) {
        beschaeftigt = 34;
        anhalten(true);
        dreheZu(ziel);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 2f, 0.5f);
        WaffenFx.ring(koerper.getLocation(), 1.5, WaffenFx.ROT, 1.6f, 24);
        double[][] schwuenge = {{-18, 1}, {22, -1}, {62, 1}};
        for (int i = 0; i < 3; i++) {
            double[] s = schwuenge[i];
            spaeter(10 + i * 7L, () -> {
                dreheZu(ziel);
                blutSwipe(s[0], s[1] < 0, 7);
            });
        }
        spaeter(34, () -> anhalten(false));
    }

    /** Ein Schwung im Stil der Drachenklinge vor Herobrine. */
    private void blutSwipe(double kipp, boolean rueckwaerts, double schaden) {
        if (koerper == null) return;
        Location eye = koerper.getLocation().add(0, 1.3, 0);
        List<Location> punkte = WaffenFx.bogen(eye, 70, 1.0, 4.8, kipp, 26);
        if (rueckwaerts) java.util.Collections.reverse(punkte);
        koerper.swingMainHand();
        ton(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
        ton(Sound.ENTITY_BLAZE_SHOOT, 1f, 0.55f);
        ton(Sound.ENTITY_WITHER_SHOOT, 0.6f, 0.6f);
        int n = punkte.size();
        for (int s = 0; s < 4; s++) {
            int von = n * s / 4, bis = n * (s + 1) / 4;
            spaeter(s, () -> {
                for (int i = von; i < bis; i++) WaffenFx.dunkleSpur(punkte.get(i), true);
            });
        }
        Vector dir = eye.getDirection().setY(0).normalize();
        for (Player p : arena.teilnehmer()) {
            Vector to = p.getLocation().toVector().subtract(koerper.getLocation().toVector()).setY(0);
            if (to.lengthSquared() > 27 || Math.abs(p.getLocation().getY() - koerper.getLocation().getY()) > 3) continue;
            if (to.lengthSquared() > 0.5 && to.normalize().dot(dir) < Math.cos(Math.toRadians(72))) continue;
            treffe(p, schaden);
            p.setFireTicks(Math.max(p.getFireTicks(), 40));
            WaffenFx.treffer(p.getLocation().add(0, 1, 0), WaffenFx.BLUT);
        }
    }

    /** Dark Punisher: rote Spirale lädt auf, dann je 3 rote Blitze auf die 2 nächsten Spieler (mit Zielkreis). */
    private void darkPunisher() {
        beschaeftigt = 60;
        anhalten(true);
        ton(Sound.BLOCK_BEACON_POWER_SELECT, 2f, 0.5f);
        ton(Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 1.2f);
        Location l = koerper.getLocation();
        for (int t0 = 0; t0 < 24; t0++) {
            int tt = t0;
            spaeter(t0, () -> {
                for (int i = 0; i < 2; i++) {
                    double a = tt * 0.5 + i * Math.PI;
                    dust(l.clone().add(Math.cos(a) * 1.3, tt * 0.11, Math.sin(a) * 1.3), WaffenFx.ROT, 1.6f, 1, 0);
                    dust(l.clone().add(Math.cos(a + 0.4) * 1.3, tt * 0.11, Math.sin(a + 0.4) * 1.3), WaffenFx.SCHWARZ, 1.3f, 1, 0);
                }
            });
        }
        spaeter(24, () -> {
            List<Player> ziele = new ArrayList<>(arena.teilnehmer());
            ziele.sort(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(l)));
            if (ziele.size() > 2) ziele = ziele.subList(0, 2);
            for (Player z : ziele)
                for (int i = 0; i < 3; i++) {
                    Location at = z.getLocation().clone().add(ThreadLocalRandom.current().nextDouble(-1, 1), 0, ThreadLocalRandom.current().nextDouble(-1, 1));
                    zielkreis(at, 1.6, 14);
                    spaeter(14 + i * 6L, () -> {
                        WaffenFx.roterBlitz(at);
                        for (Player p : arena.teilnehmer())
                            if (p.getLocation().distanceSquared(at) < 4) treffe(p, 6);
                    });
                }
        });
        spaeter(60, () -> anhalten(false));
    }

    /** Endless Swings: 4 s jagt er den nächsten Spieler und schlägt ununterbrochen zu. */
    private void endlessSwings() {
        beschaeftigt = 84;
        ton(Sound.ENTITY_ENDER_DRAGON_GROWL, 2f, 0.8f);
        if (fahrer != null) fahrer.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 84, 2, false, false));
        for (int i = 0; i < 8; i++) {
            int ii = i;
            spaeter(4 + i * 10L, () -> {
                Player nah = naechster(koerper.getLocation(), arena.teilnehmer());
                if (nah == null || nah.getLocation().distanceSquared(koerper.getLocation()) > 30) {
                    dust(koerper.getLocation().add(0, 1, 0), WaffenFx.ROT, 1.5f, 10, 0.5);
                    return;
                }
                dreheZu(nah);
                blutSwipe(ii % 2 == 0 ? -20 : 25, ii % 2 == 1, 5);
            });
        }
    }

    /** Last Punish: 5 s Warnung, dann wächst 8 s lang eine Welle aus roten Blitzen bis 20 Blöcke. */
    private void lastPunish() {
        lastPunish = true;
        beschaeftigt = 270;
        anhalten(true);
        Location mitte = koerper.getLocation().clone();
        double radius = 20;
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(mm.deserialize("<#E01E2E><b>LAST PUNISH</b>"), mm.deserialize("<gray>Lauf!"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
        ton(Sound.ENTITY_ENDER_DRAGON_GROWL, 4f, 0.5f);
        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (phase == Phase.AUS || phase == Phase.TOD) {
                    cancel();
                    return;
                }
                if (i < 100) {
                    WaffenFx.ring(mitte, radius, WaffenFx.ROT, 2f, 120);
                    WaffenFx.ring(mitte, radius * (i % 20) / 20.0, WaffenFx.DUNKELROT, 1.4f, 50);
                    if (i % 20 == 0) {
                        for (Player p : arena.teilnehmer()) p.sendActionBar(mm.deserialize("<#E01E2E><b>LAST PUNISH in " + (5 - i / 20) + "</b>"));
                        w.playSound(mitte, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 4f, 0.5f);
                    }
                } else if (i < 260) {
                    double r = radius * (i - 100) / 160.0;
                    if (i % 2 == 0) for (int k = 0; k < 3; k++) {
                        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
                        double rr = Math.max(0.5, r - ThreadLocalRandom.current().nextDouble(2));
                        WaffenFx.roterBlitz(mitte.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                    }
                    WaffenFx.ring(mitte, r, WaffenFx.ROT, 2f, 24 + (int) (r * 8));
                    if (i % 20 == 0) for (Player p : arena.teilnehmer())
                        if (p.getLocation().distanceSquared(mitte) <= r * r) treffe(p, 6);
                } else {
                    anhalten(false);
                    cancel();
                    return;
                }
                i++;
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    /** Blutmarke (wie der Lichtstrahl der Drachenklinge): rote Säulen folgen allen Spielern, dann bleiben sie stehen und ein roter Blitz schlägt ein. */
    private void blutmarke() {
        beschaeftigt = 50;
        anhalten(true);
        ton(Sound.BLOCK_BEACON_ACTIVATE, 3f, 0.5f);
        ton(Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.5f, 0.6f);
        for (Player p : arena.teilnehmer()) {
            Location[] ort = {p.getLocation().clone()};
            for (int i = 0; i < 45; i += 2) {
                int ii = i;
                spaeter(i, () -> {
                    if (ii < 28 && p.isOnline() && arena.istArena(p.getWorld())) ort[0] = p.getLocation().clone();
                    for (double y = 0; y < 18; y += 0.6)
                        dust(ort[0].clone().add(0, y, 0), ii < 28 ? WaffenFx.ROT : WaffenFx.HELLROT, ii < 28 ? 1.2f : 1.8f, 1, 0.05);
                    if (ii >= 28) WaffenFx.ring(ort[0], 2, WaffenFx.ROT, 1.6f, 20);
                });
            }
            spaeter(46, () -> {
                WaffenFx.roterBlitz(ort[0]);
                for (Player o : arena.teilnehmer()) if (o.getLocation().distanceSquared(ort[0]) < 5) treffe(o, 8);
            });
        }
        spaeter(50, () -> anhalten(false));
    }

    /** Schattenschritt: löst sich in Schattennebel auf, taucht hinter dem Spieler auf und schlägt zu. */
    private void schattenschritt(Player ziel) {
        if (ziel == null) return;
        beschaeftigt = 26;
        anhalten(true);
        Location von = koerper.getLocation().add(0, 1, 0);
        for (int i = 0; i < 6; i++) WaffenFx.schattenNebel(von.clone().add(0, i * 0.3, 0));
        ton(Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
        koerper.teleport(arena.mitte().add(0, 120, 0));
        spaeter(10, () -> {
            if (!ziel.isOnline() || !arena.istArena(ziel.getWorld())) {
                anhalten(false);
                return;
            }
            Vector hinten = ziel.getLocation().getDirection().setY(0);
            if (hinten.lengthSquared() < 0.01) hinten = new Vector(0, 0, 1);
            Location l = ziel.getLocation().clone().subtract(hinten.normalize().multiply(2));
            if (!l.getBlock().isPassable()) l = ziel.getLocation().clone();
            l.setDirection(ziel.getLocation().toVector().subtract(l.toVector()));
            koerper.teleport(l);
            if (fahrer != null) fahrer.teleport(l);
            for (int i = 0; i < 6; i++) WaffenFx.schattenNebel(l.clone().add(0, 0.3 + i * 0.3, 0));
            ziel.playSound(ziel.getLocation(), Sound.ENTITY_WARDEN_ROAR, 1f, 1.4f);
        });
        spaeter(16, () -> {
            dreheZu(ziel);
            blutSwipe(10, false, 8);
        });
        spaeter(26, () -> anhalten(false));
    }

    /** Ein Spieler stirbt in der Blut-Phase: Herobrine trinkt sein Blut (heilt sich, wie das Herz der Drachenklinge). */
    public void spielerTot(Player p) {
        if (phase != Phase.BLUT || koerper == null) return;
        hp = Math.min(maxHp, hp + maxHp * 0.08);
        WaffenFx.treffer(koerper.getLocation().add(0, 1, 0), WaffenFx.ROT);
        w.spawnParticle(Particle.TRAIL, p.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4, 0,
                new Particle.Trail(koerper.getLocation().add(0, 1, 0), WaffenFx.ROT, 30), true);
        for (Player o : arena.teilnehmer())
            o.sendActionBar(mm.deserialize("<#E01E2E>Herobrine trinkt das Blut von " + p.getName() + " …"));
        ton(Sound.ENTITY_WITCH_DRINK, 2f, 0.5f);
    }

    private void dreheZu(Player ziel) {
        if (koerper == null || ziel == null) return;
        Location k = koerper.getLocation();
        Vector d = ziel.getLocation().toVector().subtract(k.toVector()).setY(0);
        if (d.lengthSquared() < 0.01) return;
        k.setDirection(d);
        koerper.teleport(k);
    }

    /** Wer den letzten Treffer gesetzt hat (sonst wer am meisten Schaden gemacht hat). */
    private Player killer() {
        Player p = letzter == null ? null : org.bukkit.Bukkit.getPlayer(letzter);
        if (p != null && p.isOnline()) return p;
        return beitrag.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .map(e -> org.bukkit.Bukkit.getPlayer(e.getKey())).filter(x -> x != null && x.isOnline()).findFirst().orElse(null);
    }

    // ---------- Hilfen ----------

    private void anhalten(boolean an) {
        frei = !an;
        if (fahrer == null) return;
        fahrer.setAI(!an);
        if (!an && koerper != null && phase != Phase.WAECHTER && phase != Phase.REITER) {
            Location l = koerper.getLocation().clone();
            l.setY(Math.max(BossArena.BODEN, l.getY()));
            if (l.getBlock().isPassable() && l.clone().subtract(0, 1, 0).getBlock().isPassable()) l.setY(BossArena.BODEN);
            fahrer.teleport(l);
        }
    }

    // ---------- Flächenangriffe (Luca 20.12.2026: es muss mehr krachen, Unaufmerksamkeit wird bestraft) ----------

    /** Bodenbeben: Herobrine schlägt auf, drei Schockwellen rollen durch die ganze Arena. Wer springt, bleibt heil. */
    private void bodenbeben() {
        beschaeftigt = 90;
        anhalten(true);
        Location c = koerper.getLocation().clone();
        c.setY(BossArena.BODEN);
        ton(Sound.ENTITY_RAVAGER_ROAR, 4f, 0.5f);
        for (Player p : arena.teilnehmer()) p.sendActionBar(mm.deserialize((blut ? "<#E01E2E>" : "<#14FFF7>") + "⚠ Bodenbeben! Spring über die Wellen!"));
        for (int i = 0; i < 20; i += 2) {
            int ii = i;
            spaeter(i, () -> {
                ring(c.clone().add(0, 0.15, 0), 1 + ii * 0.15, f1(), 24);
                dustT(c.clone().add(0, 1, 0), f1(), f2(), 2f, 8, 0.6);
            });
        }
        for (int welle = 0; welle < 3; welle++) {
            long t0 = 20 + welle * 18L;
            Set<UUID> getroffen = new HashSet<>();
            spaeter(t0, () -> {
                w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 4f, 0.5f);
                w.playSound(c, Sound.BLOCK_ANVIL_LAND, 3f, 0.5f);
                p(c.clone().add(0, 0.5, 0), Particle.EXPLOSION_EMITTER, 1, 0, 0);
                knall(c.clone().add(0, 0.5, 0), 4, 8);
            });
            for (int k = 0; k < 60; k++) {
                int kk = k;
                spaeter(t0 + k, () -> {
                    double rad = 2 + kk * 0.8;
                    ring(c.clone().add(0, 0.2, 0), rad, f1(), (int) Math.min(200, rad * 5));
                    if (kk % 3 == 0) ring(c.clone().add(0, 0.6, 0), rad, f2(), (int) Math.min(120, rad * 3));
                    if (kk % 8 == 0) w.playSound(c.clone().add(rad, 0, 0), Sound.BLOCK_DEEPSLATE_BREAK, 2f, 0.5f);
                    for (Player p : arena.teilnehmer()) {
                        double dx = p.getLocation().getX() - c.getX(), dz = p.getLocation().getZ() - c.getZ();
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (Math.abs(d - rad) > 1.1 || !p.isOnGround() || p.getLocation().getY() > c.getY() + 1.2) continue;
                        if (!getroffen.add(p.getUniqueId())) continue;
                        treffe(p, 7);
                        Vector raus = new Vector(dx, 0, dz);
                        if (raus.lengthSquared() < 0.01) raus = new Vector(1, 0, 0);
                        p.setVelocity(raus.normalize().multiply(0.7).setY(0.75));
                    }
                });
            }
        }
        spaeter(30, () -> anhalten(false));
    }

    /** Meteorregen: überall in der Arena (und unter jedem Spieler) Zielkreise, dann schlagen Feuerkugeln ein. */
    private void meteore(int anzahl) {
        beschaeftigt = 60;
        ton(Sound.ENTITY_BLAZE_SHOOT, 4f, 0.4f);
        ton(Sound.ENTITY_WITHER_SHOOT, 3f, 0.5f);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Location m = arena.mitte();
        List<Location> ziele = new ArrayList<>();
        for (Player p : arena.teilnehmer()) ziele.add(p.getLocation().clone());
        while (ziele.size() < anzahl) {
            double a = r.nextDouble(Math.PI * 2), d = Math.sqrt(r.nextDouble()) * 40;
            ziele.add(m.clone().add(Math.cos(a) * d, 0, Math.sin(a) * d));
        }
        for (int i = 0; i < ziele.size(); i++) {
            Location at = ziele.get(i);
            at.setY(BossArena.BODEN);
            long start = i * 2L;
            spaeter(start, () -> zielkreis(at, 3.5, 30));
            for (int k = 0; k < 10; k++) {
                int kk = k;
                spaeter(start + 20 + k, () -> {
                    Location f = at.clone().add(0, 26 - kk * 2.6, 0);
                    p(f, flamme(), 8, 0.35, 0.02);
                    dustT(f, f1(), f2(), 2.6f, 5, 0.45);
                    p(f, Particle.LARGE_SMOKE, 2, 0.2, 0.01);
                });
            }
            spaeter(start + 30, () -> {
                p(at.clone().add(0, 0.5, 0), Particle.EXPLOSION_EMITTER, 1, 0, 0);
                p(at.clone().add(0, 0.5, 0), flamme(), 50, 1.4, 0.12);
                knall(at.clone().add(0, 0.5, 0), 3.8, 10);
            });
        }
    }

    /** Sternfeld: die Arena wird in Felder geteilt, jedes zweite leuchtet auf und explodiert, dann die anderen. */
    private void sektoren(int teile) {
        beschaeftigt = 115;
        Location m = arena.mitte();
        int versatz = ThreadLocalRandom.current().nextInt(2);
        for (int runde = 0; runde < 2; runde++) {
            int par = (versatz + runde) % 2;
            long t0 = runde * 55L;
            spaeter(t0, () -> {
                w.playSound(m, Sound.BLOCK_BEACON_ACTIVATE, 5f, 0.5f);
                for (Player p : arena.teilnehmer()) p.sendActionBar(mm.deserialize((blut ? "<#E01E2E>" : "<#14FFF7>") + "⚠ Raus aus den leuchtenden Feldern!"));
            });
            for (int i = 0; i < 44; i += 4) {
                int ii = i;
                spaeter(t0 + i, () -> markiere(m, teile, par, ii >= 30));
            }
            spaeter(t0 + 44, () -> zuenden(m, teile, par));
        }
    }

    private static boolean imFeld(Location m, Location l, int teile, int par) {
        double a = Math.atan2(l.getZ() - m.getZ(), l.getX() - m.getX());
        if (a < 0) a += Math.PI * 2;
        return ((int) (a / (Math.PI * 2 / teile))) % 2 == par;
    }

    private void markiere(Location m, int teile, int par, boolean dringend) {
        double breite = Math.PI * 2 / teile;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int s = par; s < teile; s += 2) {
            for (double kante : new double[]{s * breite, (s + 1) * breite})
                for (double d = 2; d < 48; d += 1.5)
                    dust(m.clone().add(Math.cos(kante) * d, 0.2, Math.sin(kante) * d), f1(), 1.6f, 1, 0);
            for (int k = 0; k < (dringend ? 26 : 12); k++) {
                double a = (s + r.nextDouble()) * breite, d = 3 + r.nextDouble() * 44;
                dust(m.clone().add(Math.cos(a) * d, 0.3, Math.sin(a) * d), dringend ? f2() : f1(), dringend ? 2.4f : 1.4f, 1, 0.2);
            }
        }
    }

    private void zuenden(Location m, int teile, int par) {
        double breite = Math.PI * 2 / teile;
        for (int s = par; s < teile; s += 2)
            for (double d = 5; d < 48; d += 6) {
                double a = (s + 0.5) * breite;
                Location at = m.clone().add(Math.cos(a) * d, 0.5, Math.sin(a) * d);
                p(at, Particle.EXPLOSION, 2, 1.2, 0);
                p(at, flamme(), 14, 1.8, 0.06);
                dustT(at, f1(), f2(), 2.4f, 6, 1.4);
            }
        w.playSound(m, Sound.ENTITY_GENERIC_EXPLODE, 6f, 0.5f);
        w.playSound(m, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, 0.7f);
        for (Player p : arena.teilnehmer()) {
            if (p.getLocation().distanceSquared(m) > 52 * 52 || !imFeld(m, p.getLocation(), teile, par)) continue;
            w.strikeLightningEffect(p.getLocation());
            treffe(p, 11);
            p.setVelocity(new Vector(0, 0.9, 0));
        }
    }

    /** Blutnova: 2 s Warnring (Radius 12) um Herobrine, dann reißt eine Explosion alles darin um. Weglaufen! */
    private void blutnova() {
        beschaeftigt = 60;
        anhalten(true);
        Location c = koerper.getLocation().clone();
        ton(Sound.ENTITY_WARDEN_SONIC_CHARGE, 4f, 0.5f);
        for (Player p : arena.teilnehmer()) p.sendActionBar(mm.deserialize("<#E01E2E>⚠ Blutnova! Lauf weg!"));
        for (int i = 0; i < 40; i += 2) {
            int ii = i;
            spaeter(i, () -> {
                ring(c.clone().add(0, 0.15, 0), 12, f1(), 70);
                ring(c.clone().add(0, 0.15, 0), 12 * ii / 40.0, f2(), 40);
                dustT(c.clone().add(0, 1.2, 0), f1(), WaffenFx.SCHWARZ, 2.2f, 12, 0.9);
                w.spawnParticle(Particle.FALLING_DUST, c.clone().add(0, 2, 0), 10, 1.5, 1, 1.5, 0, Material.REDSTONE_BLOCK.createBlockData(), true);
            });
        }
        spaeter(40, () -> {
            p(c.clone().add(0, 0.5, 0), Particle.EXPLOSION_EMITTER, 4, 3, 0);
            WaffenFx.roterBlitz(c);
            w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 6f, 0.5f);
            w.playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 4f, 0.6f);
            for (int k = 0; k < 7; k++) {
                int kk = k;
                spaeter(k, () -> ring(c.clone().add(0, 0.4, 0), 2 + kk * 1.7, f1(), 60));
            }
            for (Player p : arena.teilnehmer()) {
                double d = p.getLocation().distance(c);
                if (d > 12) continue;
                treffe(p, 16 * (1 - d / 18));
                Vector v = p.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
                p.setVelocity(v.normalize().multiply(1.4).setY(0.8));
            }
            anhalten(false);
        });
    }

    /** Blutgeysire: von Herobrine aus rasen Reihen von Blutfontänen auf jeden Spieler zu (je drei im Fächer). */
    private void blutgeysire() {
        beschaeftigt = 60;
        Location c = koerper.getLocation().clone();
        c.setY(BossArena.BODEN);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 4f, 0.5f);
        for (Player p : arena.teilnehmer()) {
            Vector d = p.getLocation().toVector().subtract(c.toVector()).setY(0);
            if (d.lengthSquared() < 1) d = new Vector(1, 0, 0);
            d.normalize();
            for (int fan = -1; fan <= 1; fan++) {
                Vector dir = rotY(d, fan * 0.28);
                Set<UUID> schon = new HashSet<>();
                for (int k = 1; k <= 24; k++) {
                    int kk = k;
                    spaeter(10 + k * 2L, () -> {
                        Location at = c.clone().add(dir.clone().multiply(kk * 1.6));
                        w.spawnParticle(Particle.FALLING_DUST, at.clone().add(0, 1.5, 0), 14, 0.3, 1.3, 0.3, 0, Material.REDSTONE_BLOCK.createBlockData(), true);
                        dustT(at.clone().add(0, 1, 0), f1(), f2(), 2.2f, 8, 0.4);
                        p(at, Particle.LAVA, 2, 0.3, 0);
                        if (kk % 3 == 0) w.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.5f);
                        for (Player q : arena.teilnehmer())
                            if (q.getLocation().distanceSquared(at) < 2.8 && schon.add(q.getUniqueId())) {
                                treffe(q, 9);
                                q.setVelocity(new Vector(0, 1.1, 0));
                            }
                    });
                }
            }
        }
    }

    private void treffe(Player p, double dmg) {
        if (!p.isOnline() || p.isDead() || !arena.istArena(p.getWorld())) return;
        // Luca 20.12.: zu wenig Schaden. Das Kit (Schutz IV, Diamant) schluckte fast alles: Herobrines Magie geht
        // jetzt durch die Rüstung (Schutz-Verzauberung wirkt noch), dazu Phase 1 ×2, Blut-Phase ×2,6.
        dmg *= blut ? 2.6 : 2.0;
        if (koerper != null) {
            p.damage(dmg, org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.INDIRECT_MAGIC)
                    .withCausingEntity(koerper).withDirectEntity(koerper).build());
        } else p.damage(dmg);
        p(p.getLocation().add(0, 1, 0), flamme(), 8, 0.3, 0.05);
    }

    /** Explosion ohne Blockschaden: Rückstoß, Schaden, Partikel (wie die Wind-Creeper der Map). */
    private void knall(Location l, double r, double dmg) {
        knallOhne(l, r, dmg, new HashSet<>());
    }

    private void knallOhne(Location l, double r, double dmg, Set<UUID> schon) {
        p(l, Particle.EXPLOSION, 2, 0.5, 0);
        p(l, Particle.END_ROD, 20, 0.6, 0.15);
        dustT(l, f1(), f2(), 1.8f, 12, 0.6);
        w.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.2f);
        for (Player p : arena.teilnehmer()) {
            double d2 = p.getLocation().distanceSquared(l);
            if (d2 > r * r || !schon.add(p.getUniqueId())) continue;
            treffe(p, dmg * (1 - Math.sqrt(d2) / (r + 1)));
            Vector v = p.getLocation().toVector().subtract(l.toVector());
            if (v.lengthSquared() < 0.01) v = new Vector(0, 1, 0);
            p.setVelocity(v.normalize().multiply(0.8).setY(0.55));
        }
    }

    private void zielkreis(Location at, double r, int dauer) {
        for (int i = 0; i < dauer; i += 2) {
            int ii = i;
            spaeter(i, () -> {
                ring(at.clone().add(0, 0.1, 0), r * (1 - ii / (double) dauer) + 0.3, f1(), 18);
                ring(at.clone().add(0, 0.1, 0), r, f2(), 24);
            });
        }
    }

    private void ring(Location c, double r, Color col, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            dust(c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r), col, 1.3f, 1, 0);
        }
    }

    private Player naechster(Location l, List<Player> ps) {
        return ps.stream().filter(p -> p.getWorld().equals(l.getWorld()))
                .min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(l))).orElse(null);
    }

    private static Vector rotY(Vector v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vector(v.getX() * c - v.getZ() * s, v.getY(), v.getX() * s + v.getZ() * c);
    }

    private void ton(Sound s, float vol, float pitch) {
        if (koerper != null) w.playSound(koerper.getLocation(), s, vol, pitch);
    }

    private void spaeter(long ticks, Runnable r) {
        arena.plugin().getServer().getScheduler().runTaskLater(arena.plugin(), () -> {
            if (phase != Phase.AUS) r.run();
        }, ticks);
    }

    private void spaeterImmer(long ticks, Runnable r) {
        arena.plugin().getServer().getScheduler().runTaskLater(arena.plugin(), r, ticks);
    }

    private void p(Location l, Particle part, int n, double spread, double speed) {
        w.spawnParticle(part, l, n, spread, spread, spread, speed, null, true);
    }

    private void dust(Location l, Color c, float size, int n, double spread) {
        w.spawnParticle(Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(c, size), true);
    }

    private void dustT(Location l, Color a, Color b, float size, int n, double spread) {
        w.spawnParticle(Particle.DUST_COLOR_TRANSITION, l, n, spread, spread, spread, 0, new Particle.DustTransition(a, b, size), true);
    }

    private static void attr(LivingEntity e, Attribute a, double wert) {
        var inst = e.getAttribute(a);
        if (inst != null) inst.setBaseValue(wert);
    }
}
