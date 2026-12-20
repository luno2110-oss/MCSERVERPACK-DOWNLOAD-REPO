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
import java.util.Map;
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

    enum Phase { INTRO, KAMPF, WAECHTER, REITER, TOD, FALSCH, BLUT, WANDEL, RAGE, AUS }

    static final Color SEELE_C = Color.fromRGB(0x14FFF7);
    static final Color SEELE2_C = Color.fromRGB(0x4D7CFF);
    static final Color WEISS = Color.fromRGB(0xE8FBFF);
    // Herobrine Rage: Flammenstufe in Orange, Rot, Schwarz und Tiefrot; Enderschwert violett (Luca 20.12.2026)
    static final Color RAGE_ORANGE = Color.fromRGB(0xFF7A1A);
    static final Color RAGE_ROT = Color.fromRGB(0xD81E10);
    static final Color RAGE_TIEF = Color.fromRGB(0x6E0000);
    static final Color RAGE_SCHWARZ = Color.fromRGB(0x160404);
    static final Color ENDER = Color.fromRGB(0xB04DFF);
    static final Color ENDER2 = Color.fromRGB(0x2A0A4A);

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
    private final Schwierigkeit stufe;
    private long startMs;
    private long letzterTreffer;        // Takt des letzten Treffers am Boss (Heilung nach 5 s ohne Treffer)
    private boolean rage, blutWache, ult1, ult2, kloneAktiv;
    private int rr;                     // reihum: welcher Spieler als Nächstes dran ist (Rage-Raserei)
    private final List<LivingEntity> wache = new ArrayList<>();
    private final List<org.bukkit.block.BlockState> risse = new ArrayList<>();
    private final Set<UUID> gebrochen = new HashSet<>();
    private record Rot(double d, org.bukkit.block.BlockState echt, org.bukkit.block.BlockState neu) {}
    private final List<Rot> rot = new ArrayList<>();

    private Color f1() {
        if (rage) return (t / 6) % 2 == 0 ? RAGE_ORANGE : RAGE_ROT;
        return blut ? WaffenFx.ROT : SEELE_C;
    }

    private Color f2() {
        if (rage) return (t / 9) % 2 == 0 ? RAGE_TIEF : RAGE_SCHWARZ;
        return blut ? WaffenFx.DUNKELROT : SEELE2_C;
    }

    private Particle flamme() {
        return blut ? Particle.FLAME : Particle.SOUL_FIRE_FLAME;
    }

    /** Warnzeit nach Schwierigkeit (Unmöglich: weniger Zeit zum Ausweichen). */
    private int vw(int ticks) {
        return Math.max(4, (int) Math.round(ticks * stufe.warnung));
    }

    public Schwierigkeit stufe() {
        return stufe;
    }
    private int leer;                   // Ticks ohne Teilnehmer
    private final List<LivingEntity> helfer = new ArrayList<>();
    private final List<Entity> deko = new ArrayList<>();
    private final Set<UUID> spielerImKampf = new HashSet<>();

    Herobrine(BossArena arena, Schwierigkeit stufe) {
        this.arena = arena;
        this.stufe = stufe == null ? Schwierigkeit.MITTEL : stufe;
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
        startMs = System.currentTimeMillis();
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
            p.showTitle(Title.title(mm.deserialize("<#14FFF7>Herobrine</#14FFF7>"), mm.deserialize("<gray>hat dich gehört … <dark_gray>(" + stufe.bunt() + "<dark_gray>)"),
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
        letzterTreffer = t;
        if (stufe.unmoeglich()) direktBlut();
    }

    /** Unmöglich (Luca 20.12.2026): die erste Phase fällt weg, es geht sofort in die Blut-Phase. */
    private void direktBlut() {
        phase = Phase.FALSCH;
        unverwundbar = true;
        anhalten(true);
        beuteHammer = !arena.hammerVergeben();
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(mm.deserialize("<#B5122B><b>UNMÖGLICH</b>"), mm.deserialize("<gray>Keine Spielchen mehr."),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
        spaeter(20, () -> {
            if (koerper != null) koerper.teleport(arena.mitte().add(0, 120, 0));
            rotScannen();
        });
        spaeter(40, () -> {
            for (Player p : arena.teilnehmer()) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, false, false, false));
                p.setPlayerTime(18000, false);
                p.setPlayerWeather(org.bukkit.WeatherType.DOWNFALL);
            }
            rotWelle();
        });
        spaeter(80, this::blutAuftritt);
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
        if (!koerper.isValid() || (fahrer != null && !fahrer.isValid() && (phase == Phase.KAMPF || phase == Phase.BLUT || phase == Phase.RAGE))) {
            abbrechen("Herobrine ist verschwunden.");
            return;
        }
        // Bossleiste
        bar.progress((float) Math.max(0, Math.min(1, hp / maxHp)));
        String sub = switch (phase) {
            case WAECHTER -> " <dark_gray>·</dark_gray> <gray>Die Wächter";
            case REITER -> " <dark_gray>·</dark_gray> <gray>Die Reiter";
            case TOD -> " <dark_gray>·</dark_gray> <gray>Aufstieg";
            case BLUT -> blutWache ? " <dark_gray>·</dark_gray> <#E01E2E>Besiege seine Wache" : " <dark_gray>·</dark_gray> <#E01E2E>Blutrausch";
            case WANDEL -> " <dark_gray>·</dark_gray> <#FF7A1A>…";
            case RAGE -> " <dark_gray>·</dark_gray> <#FF7A1A>Flammen";
            default -> zweite ? " <dark_gray>·</dark_gray> <gray>Zorn" : "";
        };
        if (stufe != Schwierigkeit.MITTEL) sub += " <dark_gray>·</dark_gray> " + stufe.bunt();
        bar.name(mm.deserialize((rage ? "<gradient:#FF9A1A:#D81E10:#6E0000><b>Herobrine Rage</b></gradient>"
                : blut ? "<#E01E2E><b>Blut-Herobrine</b></#E01E2E>" : "<#14FFF7><b>Herobrine</b></#14FFF7>") + sub));
        bar.color(rage ? BossBar.Color.YELLOW : blut ? BossBar.Color.RED : unverwundbar ? BossBar.Color.WHITE : (zweite ? BossBar.Color.PURPLE : BossBar.Color.BLUE));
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
            if (blut && !rage) w.spawnParticle(Particle.FALLING_DUST, koerper.getLocation().add(0, 1.4, 0), 3, 0.3, 0.5, 0.3, 0,
                    Material.REDSTONE_BLOCK.createBlockData(), true);
        }
        if (rage) rageAura(ps);
        // Helfer jagen immer einen Spieler (Wither würden sonst die Warden angreifen)
        if (t % 20 == 0) for (LivingEntity e : helfer)
            if (e instanceof org.bukkit.entity.Mob mob && !(e instanceof Warden) && e.isValid() && !(mob.getTarget() instanceof Player))
                mob.setTarget(naechster(e.getLocation(), ps));
        if (blutWache && t % 10 == 0) wacheTakt();
        // Unmöglich und Rage (Enderschwert): heilt sich, wenn 5 s niemand trifft
        if ((stufe.unmoeglich() || rage) && !unverwundbar && (phase == Phase.KAMPF || phase == Phase.BLUT || phase == Phase.RAGE)
                && t - letzterTreffer > 100 && t % 20 == 0 && hp < maxHp) {
            hp = Math.min(maxHp, hp + maxHp * 0.015);
            dustT(koerper.getLocation().add(0, 1, 0), RAGE_ORANGE, WaffenFx.ROT, 1.6f, 14, 0.6);
            p(koerper.getLocation().add(0, 2.2, 0), Particle.HEART, 2, 0.4, 0);
            for (Player p : ps) p.sendActionBar(mm.deserialize("<#E01E2E>Herobrine heilt sich – greif ihn an!"));
        }
        if (phase == Phase.RAGE && beschaeftigt == 0) {
            if (!ult1 && hp <= maxHp * 0.6) enderbruch();
            else if (!ult2 && hp <= maxHp * 0.3) tausendHiebe();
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
        if (hp <= 0 && phase != Phase.TOD && phase != Phase.FALSCH && phase != Phase.WANDEL) {
            if (phase == Phase.BLUT && stufe.rage && !rage) rageWandel();
            else tod();
            return;
        }
        if (phase == Phase.WAECHTER) waechterTakt();
        if (phase == Phase.REITER) reiterTakt();
        // Angriffe
        if (beschaeftigt > 0) beschaeftigt--;
        if ((phase == Phase.KAMPF || phase == Phase.REITER || phase == Phase.BLUT || phase == Phase.RAGE) && beschaeftigt == 0 && t >= naechster) {
            if (phase == Phase.REITER) verfolger(2);
            else if (phase == Phase.RAGE) angriffRage(nah);
            else if (phase == Phase.BLUT) angriffBlut(nah);
            else angriff(ps, nah);
            naechster = t + pause(ps.size());
        }
        if (phase == Phase.RAGE && beschaeftigt == 0) raserei(ps);
    }

    /** Pause bis zum nächsten Angriff: Schwierigkeit, in der Rage zusätzlich schneller je mehr Spieler (Luca). */
    private int pause(int spieler) {
        double basis = rage ? 16 : blut ? 38 : zweite ? 50 : 70;
        double f = stufe.tempo;
        if (rage) f /= 1 + 0.15 * Math.min(6, Math.max(0, spieler - 1));
        return Math.max(6, (int) Math.round(basis * f));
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
        int schlaege = (stufe.unmoeglich() ? 3 : 1) + ThreadLocalRandom.current().nextInt(4);   // Unmöglich: längere Ketten
        int vorlauf = vw(14);
        beschaeftigt = vorlauf + schlaege * 9;
        anhalten(true);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 2f, 0.6f);
        dustT(koerper.getLocation().add(0, 1.2, 0), f1(), f2(), 1.6f, 30, 0.6);
        for (int i = 0; i < schlaege; i++) {
            int ii = i;
            spaeter(vorlauf + i * 9, () -> {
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
        spaeter(vw(10), () -> {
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
                    zielkreis(at, 2.2, vw(20));
                    spaeter(vw(20), () -> {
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
        }.runTaskTimer(arena.plugin(), vw(20), 1L);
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
        // Schwierigkeit (Luca 20.12.2026): Leicht 3 (höchstens 4), Mittel 4 (6), Schwer und Unmöglich 6 (8)
        int anzahl = n <= 6 ? stufe.waechter : Math.min(stufe.waechterMax, stufe.waechter + (n - 5) / 2);
        double wl = 140 * stufe.waechterLeben;
        for (int i = 0; i < anzahl; i++) {
            double a = Math.PI * 2 * i / anzahl;
            Location at = new Location(w, Math.cos(a) * 37 + 0.5, BossArena.BODEN, Math.sin(a) * 37 + 0.5);
            Warden wa = w.spawn(at, Warden.class, x -> {
                x.setPersistent(false);
                x.setRemoveWhenFarAway(false);
                attr(x, Attribute.MAX_HEALTH, wl);
                x.setHealth(wl);
                if (stufe != Schwierigkeit.LEICHT)
                    x.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 1, false, false));
                x.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, PotionEffect.INFINITE_DURATION, stufe == Schwierigkeit.LEICHT ? 2 : 1, false, false));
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
        for (int i = 0; i < stufe.ritter; i++) {          // Schwer und Unmöglich: 4 Skelett-Ritter (Luca)
            double ra = Math.PI * 2 * i / stufe.ritter - Math.PI / 2;
            Location at = new Location(w, Math.cos(ra) * 37 + 0.5, BossArena.BODEN, Math.sin(ra) * 37 + 0.5);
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
        long sek = (System.currentTimeMillis() - startMs) / 1000;
        arena.stats().sieg(arena.teilnehmer(), "herobrine", stufe, sek, rage);
        for (Player p : arena.teilnehmer()) {
            p.sendMessage(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>Besiegt auf " + stufe.bunt() + " <gray>in <white>" + BossStats.zeit(sek)
                    + (rage ? " <gray>· <#FF7A1A>Rage überstanden" : "")));
            p.showTitle(Title.title(mm.deserialize(rage ? "<gradient:#FF9A1A:#D81E10><b>HEROBRINE BESIEGT</b>" : "<#14FFF7><b>HEROBRINE BESIEGT</b>"),
                    mm.deserialize(stufe.bunt() + " <dark_gray>· <gray>In 15 Sekunden geht es zurück."),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            p.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
        rotAus();
        arena.belohne(arena.teilnehmer(), killer(), beuteHammer);
        if (rage) arena.enderschwert(killer());          // erster Sieg über die Rage: Enderschwert (Luca 21.12.2026)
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
        risseZu();
        for (UUID id : gebrochen) {
            Player p = org.bukkit.Bukkit.getPlayer(id);
            if (p != null) bruchWeg(p);
        }
        gebrochen.clear();
        w.setGameRule(org.bukkit.GameRule.NATURAL_REGENERATION, true);
        phase = Phase.AUS;
        if (task != null) task.cancel();
        if (bar != null) for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
        for (LivingEntity e : helfer) if (e.isValid()) e.remove();
        for (LivingEntity e : wache) if (e.isValid()) e.remove();
        for (Entity e : deko) if (e.isValid()) e.remove();
        helfer.clear();
        wache.clear();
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
        if (unverwundbar || phase == Phase.INTRO || phase == Phase.TOD || phase == Phase.FALSCH || phase == Phase.WANDEL) {
            p(koerper.getLocation().add(0, 1, 0), Particle.END_ROD, 6, 0.4, 0.05);
            w.playSound(koerper.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 2f);
            return false;
        }
        hp -= betrag;
        letzterTreffer = t;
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

    /** Nahkampf-Treffer des Fahrers: in der Rage und auf Unmöglich Drain, Schild bricht. */
    public void nahTreffer(Player p) {
        if (rage) drain(p, 160, 0);
        else if (stufe.unmoeglich()) drain(p, 80, 0);
        if ((rage || stufe.unmoeglich()) && p.isBlocking()) schildBruch(p);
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
        spaeter(90, () -> {                     // Geschenk der Götter nach dem Sieg-Titel (Luca 20.12.2026)
            for (Player p : arena.teilnehmer()) if (!p.isDead()) arena.kit().geschenk(p, false);
        });
        // Held: wer in Phase 1 den letzten Treffer gesetzt hat, bekommt die Beute (Luca 20.12.2026).
        // Andere können sie ihm per PvP abnehmen; wer sie nach dem Sieg trägt, behält sie.
        beuteHammer = !arena.hammerVergeben() && stufe != Schwierigkeit.LEICHT;   // Götterhammer nicht auf Leicht
        Player held = held(killer());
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
        letzterTreffer = t;
        if (stufe.unmoeglich()) wacheRufen();
    }

    /** Unmöglich: 4 Wither und 4 Wächter erscheinen, erst danach ist Blut-Herobrine verwundbar (Luca 20.12.2026). */
    private void wacheRufen() {
        blutWache = true;
        unverwundbar = true;
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(Component.empty(), mm.deserialize("<#E01E2E>Besiege erst seine Wache!"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            boolean wither = i % 2 == 0;
            Location at = new Location(w, Math.cos(a) * (wither ? 26 : 36) + 0.5, BossArena.BODEN + (wither ? 6 : 0), Math.sin(a) * (wither ? 26 : 36) + 0.5);
            LivingEntity e;
            if (wither) {
                e = w.spawn(at, org.bukkit.entity.Wither.class, x -> {
                    x.setPersistent(false);
                    x.setRemoveWhenFarAway(false);
                    x.setInvulnerableTicks(0);
                    attr(x, Attribute.MAX_HEALTH, 180);
                    x.setHealth(180);
                    x.getBossBar().setVisible(false);
                    x.customName(mm.deserialize("<#E01E2E>Blutwither"));
                });
            } else {
                e = w.spawn(at, Warden.class, x -> {
                    x.setPersistent(false);
                    x.setRemoveWhenFarAway(false);
                    attr(x, Attribute.MAX_HEALTH, 200);
                    x.setHealth(200);
                    x.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, PotionEffect.INFINITE_DURATION, 0, false, false));
                    x.setGlowing(true);
                    x.customName(mm.deserialize("<#E01E2E>Blutwächter"));
                });
            }
            wache.add(e);
            helfer.add(e);
            WaffenFx.roterBlitz(at);
        }
    }

    private void wacheTakt() {
        int lebend = 0;
        Location kopf = koerper.getLocation().add(0, 1, 0);
        for (LivingEntity e : wache) {
            if (!e.isValid() || e.isDead()) continue;
            lebend++;
            Player nah = naechster(e.getLocation(), arena.teilnehmer());
            if (nah == null) continue;
            if (e instanceof Warden wa) wa.setAnger(nah, 150);
            else if (e instanceof org.bukkit.entity.Mob m && !(m.getTarget() instanceof Player)) m.setTarget(nah);
            w.spawnParticle(Particle.TRAIL, e.getLocation().add(0, 1.5, 0), 4, 0.3, 0.3, 0.3, 0, new Particle.Trail(kopf, WaffenFx.ROT, 20), true);
        }
        if (lebend > 0) return;
        blutWache = false;
        unverwundbar = false;
        helfer.removeAll(wache);
        wache.clear();
        letzterTreffer = t;
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(Component.empty(), mm.deserialize("<#E01E2E>Jetzt ist er verwundbar!"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(400))));
        ton(Sound.ENTITY_WITHER_HURT, 3f, 0.5f);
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
                    zielkreis(at, 1.6, vw(14));
                    spaeter(vw(14) + i * 6L, () -> {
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
        for (int i = 0; i < (stufe.unmoeglich() ? 12 : 8); i++) {
            int ii = i;
            spaeter(4 + i * (stufe.unmoeglich() ? 7L : 10L), () -> {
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
        if ((phase != Phase.BLUT && phase != Phase.RAGE) || koerper == null) return;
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
    /**
     * Wer die Beute hält: der letzte Treffer. Streitkolben bekommt jeder nur einmal (Luca 21.12.2026): hat er schon
     * einen, geht er an einen anderen Kämpfer ohne Streitkolben (der mit dem meisten Schaden).
     */
    private Player held(Player k) {
        if (k == null || beuteHammer || !arena.hatStreitkolben(k.getUniqueId())) return k;
        k.sendMessage(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>Du hast schon einen <#E01E2E>Streitkolben</#E01E2E>, er geht an einen anderen Kämpfer."));
        return beitrag.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .map(e -> org.bukkit.Bukkit.getPlayer(e.getKey()))
                .filter(x -> x != null && x.isOnline() && arena.istArena(x.getWorld()) && !arena.hatStreitkolben(x.getUniqueId()))
                .findFirst().orElse(null);
    }

    private Player killer() {
        Player p = letzter == null ? null : org.bukkit.Bukkit.getPlayer(letzter);
        if (p != null && p.isOnline()) return p;
        return beitrag.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .map(e -> org.bukkit.Bukkit.getPlayer(e.getKey())).filter(x -> x != null && x.isOnline()).findFirst().orElse(null);
    }

    // ---------- Herobrine Rage (Luca 20.12.2026, ab Schwer): Flammenstufe, Drachenschwert und Enderschwert ----------

    /** Blut-Herobrine fällt, statt zu sterben, steigt er in einer Flammensäule auf und wird zur Rage. */
    private void rageWandel() {
        phase = Phase.WANDEL;
        unverwundbar = true;
        anhalten(true);
        beschaeftigt = 0;
        for (LivingEntity e : helfer) if (e.isValid()) e.remove();
        helfer.clear();
        Location m = koerper.getLocation().clone();
        m.setY(BossArena.BODEN);
        for (Player p : arena.teilnehmer()) {
            p.showTitle(Title.title(mm.deserialize("<gradient:#FF9A1A:#D81E10:#6E0000><b>HEROBRINE RAGE</b></gradient>"),
                    mm.deserialize("<gray>Jetzt wird es ernst."), Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofSeconds(1))));
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.MASTER, 1f, 0.5f);
        }
        // Geschenk der Götter mit Netherite, kurz nach dem Rage-Titel (Luca 20.12.2026)
        spaeter(70, () -> {
            for (Player p : arena.teilnehmer()) if (!p.isDead()) arena.kit().geschenk(p, true);
        });
        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (phase == Phase.AUS || koerper == null) {
                    cancel();
                    return;
                }
                Location l = m.clone().add(0, Math.min(4, i * 0.05), 0);
                l.setYaw(i * 14f);
                koerper.teleport(l);
                for (int k = 0; k < 3; k++) {
                    double a = i * 0.3 + k * Math.PI * 2 / 3;
                    Location s = m.clone().add(Math.cos(a) * 1.8, (i % 40) * 0.12, Math.sin(a) * 1.8);
                    dust(s, k == 0 ? RAGE_ORANGE : k == 1 ? RAGE_ROT : RAGE_SCHWARZ, 2f, 2, 0.05);
                }
                p(l.clone().add(0, 1, 0), Particle.FLAME, 12, 0.5, 0.06);
                p(l.clone().add(0, 1, 0), Particle.LARGE_SMOKE, 4, 0.6, 0.02);
                ring(m.clone().add(0, 0.15, 0), i * 0.18, i % 2 == 0 ? RAGE_ORANGE : RAGE_TIEF, 50);
                if (i % 20 == 0) {
                    w.playSound(m, Sound.ENTITY_BLAZE_AMBIENT, 4f, 0.5f);
                    w.playSound(m, Sound.BLOCK_FIRE_AMBIENT, 4f, 0.5f);
                }
                if (i++ >= 100) {
                    cancel();
                    rageAuftritt(m);
                }
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    private void rageAuftritt(Location m) {
        rage = true;
        maxHp = maxHp * 1.1;
        hp = maxHp;
        arena.biom(org.bukkit.block.Biome.NETHER_WASTES);
        p(m.clone().add(0, 1, 0), Particle.EXPLOSION_EMITTER, 3, 1.5, 0);
        p(m.clone().add(0, 1, 0), Particle.FLAME, 400, 2, 0.4);
        p(m.clone().add(0, 1, 0), Particle.LAVA, 80, 2, 0);
        for (int i = 0; i < 4; i++) w.strikeLightningEffect(m.clone().add(Math.cos(i * 1.57) * 4, 0, Math.sin(i * 1.57) * 4));
        w.playSound(m, Sound.ENTITY_WITHER_SPAWN, 5f, 0.4f);
        w.playSound(m, Sound.ENTITY_GENERIC_EXPLODE, 5f, 0.5f);
        if (fahrer != null) {
            fahrer.teleport(m);
            attr(fahrer, Attribute.MOVEMENT_SPEED, 0.43);
            attr(fahrer, Attribute.ATTACK_DAMAGE, 32);
        }
        if (koerper != null) {
            koerper.teleport(m);
            koerper.customName(mm.deserialize("<gradient:#FF9A1A:#D81E10:#6E0000><b>Herobrine Rage"));
            attr(koerper, Attribute.SCALE, 1.35);
            koerper.getEquipment().setItemInMainHand(schwert("<gradient:#B0101E:#2A0006><b>Drachenschwert"));
            koerper.getEquipment().setItemInOffHand(schwert("<gradient:#B04DFF:#2A0A4A><b>Enderschwert"));
        }
        for (Player p : arena.teilnehmer()) p.showBossBar(bar);
        phase = Phase.RAGE;
        unverwundbar = false;
        anhalten(false);
        naechster = t + 30;
        letzterTreffer = t;
    }

    private static ItemStack schwert(String name) {
        ItemStack it = new ItemStack(Material.NETHERITE_SWORD);
        var meta = it.getItemMeta();
        meta.displayName(MiniMessage.miniMessage().deserialize(name));
        meta.setEnchantmentGlintOverride(true);
        it.setItemMeta(meta);
        return it;
    }

    /** Flammen-Aura: Glut, schwarzer Rauch, Asche über der Arena, Ender-Funken am zweiten Schwert. */
    private void rageAura(List<Player> ps) {
        if (koerper == null) return;
        Location k = koerper.getLocation();
        if (t % 2 == 0) {
            p(k.clone().add(0, 1, 0), Particle.FLAME, 4, 0.4, 0.03);
            dustT(k.clone().add(0, 1.2, 0), RAGE_ORANGE, RAGE_SCHWARZ, 1.4f, 3, 0.5);
            if (t % 6 == 0) p(k.clone().add(0, 2, 0), Particle.LARGE_SMOKE, 2, 0.3, 0.02);
            Vector d = k.getDirection().setY(0);
            if (d.lengthSquared() > 0.01) {
                Vector r = d.normalize().crossProduct(new Vector(0, 1, 0)).multiply(-0.5);
                p(k.clone().add(0, 1, 0).add(r), Particle.PORTAL, 4, 0.1, 0.3);
                dust(k.clone().add(0, 1, 0).add(r), ENDER, 0.9f, 1, 0.1);
            }
        }
        if (t % 5 == 0) for (Player p : ps) {
            w.spawnParticle(Particle.ASH, p.getLocation().add(0, 6, 0), 20, 8, 3, 8, 0, null, false);
            if (t % 15 == 0) w.spawnParticle(Particle.LAVA, p.getLocation().add(0, 0.2, 0), 1, 6, 0, 6, 0, null, false);
        }
        if (t % 24 == 0) for (Player p : ps) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.MASTER, 0.6f, 0.6f);
    }

    /**
     * Raserei: zwischen den Angriffen schlägt er fast ununterbrochen zu. Bei mehreren Spielern wird er schneller und
     * springt reihum zu jedem (Luca: jeder Spieler soll aktiv angegriffen werden).
     */
    private void raserei(List<Player> ps) {
        if (ps.isEmpty() || koerper == null) return;
        int iv = Math.max(4, 10 - 2 * (ps.size() - 1));
        if (t % iv != 0) return;
        Player nah = naechster(koerper.getLocation(), ps);
        boolean reihum = (t / iv) % 3 == 0 && ps.size() > 1;
        Player z = reihum ? ps.get(rr++ % ps.size()) : nah;
        if (z == null) return;
        double d2 = z.getLocation().distanceSquared(koerper.getLocation());
        if (d2 > 16) {
            if (!reihum || d2 > 30 * 30) return;
            blink(vor(z, 1.8));
        }
        dreheZu(z);
        swipe((t / iv) % 2 == 0 ? -20 : 24, (t / iv) % 2 == 1, 4, (t / iv) % 2 == 1);
    }

    private void angriffRage(Player nah) {
        boolean nahDran = nah != null && nah.getLocation().distanceSquared(koerper.getLocation()) < 36;
        List<Runnable> pool = new ArrayList<>();
        if (nahDran) {
            pool.add(() -> telekette(nah));
            pool.add(() -> aufspiessen(nah));
            pool.add(() -> wurf(nah));
            pool.add(() -> umkreisen(nah));
        }
        pool.add(this::rageGeschosse);
        pool.add(this::stampf);
        pool.add(this::stampf);
        pool.add(this::rageBlitze);
        if (rageMobs() < 6) pool.add(this::witherRitter);
        pool.add(() -> sprungSlam(zufall()));
        pool.add(() -> sprungSlam(zufall()));
        pool.add(this::spikes);
        pool.add(this::spikes);
        pool.add(() -> aufspiessen(zufall()));
        pool.add(() -> vorTeleport(zufall()));
        pool.add(() -> vorTeleport(zufall()));
        if (!kloneAktiv) pool.add(this::klone);
        pool.add(() -> telekette(zufall()));
        pool.add(this::teleschritt);
        pool.add(this::schwerkraft);
        pool.add(this::wandspruenge);
        pool.add(this::wandspruenge);
        pool.add(() -> durchDash(zufall()));
        pool.add(() -> durchDash(zufall()));
        pool.add(() -> umkreisen(zufall()));
        pool.add(() -> umkreisen(zufall()));
        pool.get(ThreadLocalRandom.current().nextInt(pool.size())).run();
    }

    private Player zufall() {
        List<Player> ps = arena.teilnehmer();
        return ps.isEmpty() ? null : ps.get(ThreadLocalRandom.current().nextInt(ps.size()));
    }

    private boolean da(Player p) {
        return p != null && p.isOnline() && !p.isDead() && arena.istArena(p.getWorld());
    }

    private int rageMobs() {
        int n = 0;
        for (LivingEntity e : helfer) if (e.isValid() && (e instanceof org.bukkit.entity.WitherSkeleton || e instanceof org.bukkit.entity.Wither)) n++;
        return n;
    }

    /** Teleport mit Ender-Wolke an beiden Orten (Körper und Fahrer). */
    private void blink(Location l) {
        if (koerper == null) return;
        Location von = koerper.getLocation().add(0, 1, 0);
        p(von, Particle.REVERSE_PORTAL, 30, 0.4, 0.1);
        dust(von, ENDER, 1.6f, 10, 0.4);
        koerper.teleport(l);
        if (fahrer != null) fahrer.teleport(l);
        p(l.clone().add(0, 1, 0), Particle.PORTAL, 50, 0.4, 0.4);
        dust(l.clone().add(0, 1, 0), ENDER2, 1.8f, 8, 0.4);
        w.playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 1.5f, 0.6f);
    }

    /** Ort neben dem Spieler (Winkel in Bogenmaß um ihn herum), Blick zu ihm. */
    private Location um(Player z, double winkel, double abstand) {
        Location c = z.getLocation();
        Location l = c.clone().add(rotY(new Vector(0, 0, 1), winkel).multiply(abstand));
        l.setY(c.getY());
        if (!l.getBlock().isPassable()) l = c.clone();
        Vector blick = c.toVector().subtract(l.toVector());
        if (blick.lengthSquared() > 0.01) l.setDirection(blick);
        return l;
    }

    /** Ort vor dem Spieler (in Blickrichtung), Blick zu ihm. */
    private Location vor(Player z, double abstand) {
        Vector d = z.getLocation().getDirection().setY(0);
        if (d.lengthSquared() < 0.01) d = new Vector(0, 0, 1);
        return um(z, Math.atan2(-d.getX(), d.getZ()), abstand);
    }

    private Location hinter(Player z, double abstand) {
        Vector d = z.getLocation().getDirection().setY(0);
        if (d.lengthSquared() < 0.01) d = new Vector(0, 0, 1);
        return um(z, Math.atan2(-d.getX(), d.getZ()) + Math.PI, abstand);
    }

    /** Schwung vor Herobrine: Drachenschwert (dunkelrot) oder Enderschwert (violett, linke Hand). */
    private void swipe(double kipp, boolean rueckwaerts, double schaden, boolean ender) {
        if (koerper == null) return;
        if (!ender) {
            blutSwipe(kipp, rueckwaerts, schaden);
            return;
        }
        Location eye = koerper.getLocation().add(0, 1.3, 0);
        List<Location> punkte = WaffenFx.bogen(eye, 70, 1.0, 4.8, kipp, 22);
        if (rueckwaerts) java.util.Collections.reverse(punkte);
        koerper.swingOffHand();
        ton(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.7f);
        ton(Sound.ENTITY_ENDERMAN_SCREAM, 0.5f, 1.6f);
        int n = punkte.size();
        for (int s = 0; s < 3; s++) {
            int von = n * s / 3, bis = n * (s + 1) / 3;
            spaeter(s, () -> {
                for (int i = von; i < bis; i++) {
                    dust(punkte.get(i), i % 2 == 0 ? ENDER : ENDER2, 1.5f, 1, 0.04);
                    if (i % 4 == 0) p(punkte.get(i), Particle.PORTAL, 2, 0.05, 0.2);
                }
            });
        }
        Vector dir = eye.getDirection().setY(0).normalize();
        for (Player p : arena.teilnehmer()) {
            Vector to = p.getLocation().toVector().subtract(koerper.getLocation().toVector()).setY(0);
            if (to.lengthSquared() > 27 || Math.abs(p.getLocation().getY() - koerper.getLocation().getY()) > 3) continue;
            if (to.lengthSquared() > 0.5 && to.normalize().dot(dir) < Math.cos(Math.toRadians(72))) continue;
            treffe(p, schaden);
            WaffenFx.treffer(p.getLocation().add(0, 1, 0), ENDER);
        }
    }

    /** Enderschwert 1: schnelle Hiebe, jeder kommt nach einem Teleport aus einer anderen Richtung. */
    private void telekette(Player ziel) {
        if (!da(ziel)) return;
        int n = stufe.unmoeglich() ? 9 : 6, schritt = Math.max(4, vw(8));
        beschaeftigt = n * schritt + 10;
        anhalten(true);
        ton(Sound.ENTITY_ENDERMAN_STARE, 2f, 0.6f);
        double start = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        for (int i = 0; i < n; i++) {
            int ii = i;
            spaeter(6 + (long) i * schritt, () -> {
                if (!da(ziel)) return;
                blink(um(ziel, start + ii * 2.4, 2.2));
                dreheZu(ziel);
                swipe(ii % 2 == 0 ? -25 : 25, ii % 2 == 1, 4, true);
            });
        }
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /**
     * Umkreisung (Luca 20.12.2026): Herobrine teleportiert sich ununterbrochen rund um einen Spieler, nach jedem Sprung
     * ein Hieb (abwechselnd Drachen- und Enderschwert) mit enormem Schaden. Wegrennen hilft nicht, nur Totems und Heilung.
     */
    private void umkreisen(Player ziel) {
        if (!da(ziel)) return;
        int n = stufe.unmoeglich() ? 22 : 16, schritt = 5;
        beschaeftigt = 20 + n * schritt;
        anhalten(true);
        ton(Sound.ENTITY_ENDER_DRAGON_GROWL, 2f, 1.1f);
        ziel.sendActionBar(mm.deserialize("<#FF2B2B><b>⚠ Herobrine hat dich im Visier!"));
        for (int i = 0; i < 20; i += 2) spaeter(i, () -> {
            if (da(ziel)) {
                WaffenFx.ring(ziel.getLocation(), 2.4, ENDER, 1.6f, 22);
                WaffenFx.ring(ziel.getLocation(), 2.0, RAGE_ROT, 1.4f, 18);
            }
        });
        double start = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        boolean links = ThreadLocalRandom.current().nextBoolean();
        for (int i = 0; i < n; i++) {
            int ii = i;
            spaeter(20 + (long) i * schritt, () -> {
                if (!da(ziel)) return;
                // im Kreis um ihn, mit Sprüngen über die andere Seite, damit man nie weiß, woher der nächste Hieb kommt
                double winkel = start + (links ? 1 : -1) * ii * 1.15 + (ii % 3 == 2 ? Math.PI : 0);
                blink(um(ziel, winkel, 2.0));
                dreheZu(ziel);
                swipe(ii % 2 == 0 ? -28 : 28, ii % 2 == 1, 6, ii % 2 == 1);
                ziel.setVelocity(ziel.getVelocity().multiply(0.3));
            });
        }
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /** Enderschwert 2: Teleport-Schritt, 5 s lang abwechselnd vor und hinter den Spielern (reihum). */
    private void teleschritt() {
        beschaeftigt = 104;
        anhalten(true);
        for (int i = 0; i < 12; i++) {
            int ii = i;
            spaeter(8 + i * 8L, () -> {
                List<Player> ps = arena.teilnehmer();
                if (ps.isEmpty()) return;
                Player z = ps.get(ii % ps.size());
                blink(ii % 2 == 0 ? vor(z, 2) : hinter(z, 2));
                dreheZu(z);
                swipe(ii % 2 == 0 ? 15 : -15, ii % 2 == 1, 3.5, ii % 2 == 1);
            });
        }
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /** Enderschwert 3: wer im Kreis steht, wird hochgehoben und brutal zu Boden geschleudert (Totems sollen platzen). */
    private void schwerkraft() {
        beschaeftigt = 80;
        anhalten(true);
        Location c = koerper.getLocation().clone();
        c.setY(BossArena.BODEN);
        int warn = vw(26);
        ton(Sound.BLOCK_PORTAL_TRIGGER, 3f, 1.4f);
        for (Player p : arena.teilnehmer()) p.sendActionBar(mm.deserialize("<#B04DFF>⚠ Raus aus dem Kreis!"));
        for (int i = 0; i < warn; i += 2) {
            int ii = i;
            spaeter(i, () -> {
                ring(c.clone().add(0, 0.15, 0), 12, ENDER, 80);
                ring(c.clone().add(0, 0.15, 0), 12.0 * ii / warn, ENDER2, 50);
                w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 1, 0), 40, 6, 0.5, 6, 0.02, null, true);
            });
        }
        List<Player> oben = new ArrayList<>();
        spaeter(warn, () -> {
            w.playSound(c, Sound.ENTITY_ENDER_DRAGON_FLAP, 4f, 0.5f);
            for (Player p : arena.teilnehmer()) {
                if (p.getLocation().distanceSquared(c) > 144) continue;
                oben.add(p);
                p.setVelocity(new Vector(0, 1.7, 0));
                w.spawnParticle(Particle.PORTAL, p.getLocation(), 40, 0.3, 1, 0.3, 0.5, null, true);
            }
        });
        spaeter(warn + 14, () -> {
            for (Player p : oben) if (da(p)) {
                p.setVelocity(new Vector(0, -3.6, 0));
                dust(p.getLocation().add(0, 1, 0), ENDER, 2f, 10, 0.4);
            }
            w.playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 3f, 0.6f);
        });
        spaeter(warn + 22, () -> {
            for (Player p : oben) if (da(p)) {
                treffe(p, 15);
                p(p.getLocation(), Particle.EXPLOSION, 2, 0.4, 0);
                WaffenFx.ring(p.getLocation(), 2, ENDER, 1.8f, 24);
                w.playSound(p.getLocation(), Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2f, 0.5f);
            }
            anhalten(false);
        });
    }

    /** Verfolgende Flammen-Geschosse wie vom Seelenbogen (Stufe 2) auf jeden Spieler. */
    private void rageGeschosse() {
        beschaeftigt = 26;
        anhalten(true);
        ton(Sound.ENTITY_BLAZE_SHOOT, 2f, 0.5f);
        ton(Sound.ENTITY_WITHER_SHOOT, 1.5f, 0.6f);
        List<Player> ps = arena.teilnehmer();
        for (int i = 0; i < Math.min(5, ps.size()); i++) {
            Player z = ps.get(i);
            for (int k = 0; k < 2; k++) {
                int kk = k;
                spaeter(vw(8) + k * 6L, () -> {
                    if (koerper == null || !da(z)) return;
                    Vector up = new Vector(ThreadLocalRandom.current().nextDouble(-0.6, 0.6), 0.8, ThreadLocalRandom.current().nextDouble(-0.6, 0.6));
                    kugel(koerper.getLocation().add(0, 1.6, 0), up, 0.6 + kk * 0.05, 140, 9, z);
                });
            }
        }
        spaeter(26, () -> anhalten(false));
    }

    /** Stampfer: der Boden bricht auf (sichtbar), Feuer- und Lavafontänen schießen in der Umgebung hoch. */
    private void stampf() {
        beschaeftigt = 75;
        anhalten(true);
        Location c = koerper.getLocation().clone();
        c.setY(BossArena.BODEN);
        ton(Sound.ENTITY_RAVAGER_ROAR, 4f, 0.5f);
        for (int i = 0; i < 10; i++) {
            int ii = i;
            spaeter(i, () -> {
                if (koerper != null) koerper.teleport(c.clone().add(0, ii < 5 ? ii * 0.4 : (10 - ii) * 0.4, 0));
            });
        }
        spaeter(10, () -> {
            w.playSound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 4f, 0.4f);
            w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 4f, 0.5f);
            p(c.clone().add(0, 0.5, 0), Particle.EXPLOSION_EMITTER, 2, 1, 0);
            aufbrechen(c, 9);
            for (Player p : arena.teilnehmer()) {
                if (p.getLocation().distanceSquared(c) > 49) continue;
                treffe(p, 12);
                Vector v = p.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
                p.setVelocity(v.normalize().multiply(0.8).setY(0.9));
            }
            ThreadLocalRandom r = ThreadLocalRandom.current();
            List<Location> orte = new ArrayList<>();
            for (Player p : arena.teilnehmer()) orte.add(p.getLocation().clone());
            for (int k = 0; k < 10; k++) {
                double a = r.nextDouble(Math.PI * 2), d = 3 + r.nextDouble(16);
                orte.add(c.clone().add(Math.cos(a) * d, 0, Math.sin(a) * d));
            }
            for (int k = 0; k < orte.size(); k++) {
                Location at = orte.get(k);
                at.setY(BossArena.BODEN);
                long t0 = 4 + k * 2L;
                spaeter(t0, () -> zielkreis(at, 2, vw(20)));
                spaeter(t0 + vw(20), () -> fontaene(at));
            }
        });
        spaeter(40, () -> anhalten(false));
    }

    /** Lava- und Feuerfontäne: Schaden, Feuer, hochgeschleudert. */
    private void fontaene(Location at) {
        w.playSound(at, Sound.BLOCK_LAVA_POP, 2f, 0.6f);
        w.playSound(at, Sound.ITEM_FIRECHARGE_USE, 1.5f, 0.6f);
        for (int i = 0; i < 12; i++) {
            int ii = i;
            spaeter(i, () -> {
                Location s = at.clone().add(0, ii * 0.5, 0);
                p(s, Particle.FLAME, 8, 0.25, 0.04);
                p(s, Particle.LAVA, 2, 0.2, 0);
                dustT(s, RAGE_ORANGE, RAGE_TIEF, 2.2f, 3, 0.3);
            });
        }
        for (Player p : arena.teilnehmer()) {
            if (p.getLocation().distanceSquared(at) > 4.5) continue;
            treffe(p, 9);
            p.setFireTicks(Math.max(p.getFireTicks(), 80));
            p.setVelocity(new Vector(0, 1.1, 0));
        }
    }

    /** Boden bricht auf: Risse (nur sichtbar, für 7 s) und hochfliegende Bodenbrocken. */
    private void aufbrechen(Location c, int radius) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        List<org.bukkit.block.BlockState> neu = new ArrayList<>();
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius || r.nextDouble() > 0.45) continue;
                org.bukkit.block.Block b = w.getBlockAt(c.getBlockX() + x, BossArena.BODEN - 1, c.getBlockZ() + z);
                if (!b.getType().isSolid()) continue;
                risse.add(b.getState());
                org.bukkit.block.BlockState s = b.getState();
                double d = Math.sqrt(x * x + z * z);
                s.setType(d < 3 ? Material.MAGMA_BLOCK : r.nextBoolean() ? Material.CRACKED_DEEPSLATE_BRICKS : Material.BLACKSTONE);
                neu.add(s);
                if (r.nextInt(5) == 0) brocken(b.getLocation().add(0.5, 1, 0.5), b.getBlockData());
            }
        for (Player p : arena.teilnehmer()) p.sendBlockChanges(neu);
        spaeterImmer(140, this::risseZu);
    }

    private void risseZu() {
        if (risse.isEmpty()) return;
        List<org.bukkit.block.BlockState> echt = new ArrayList<>();
        for (org.bukkit.block.BlockState s : risse) echt.add(s.getBlock().getState());
        risse.clear();
        for (Player p : arena.teilnehmer()) p.sendBlockChanges(echt);
    }

    /** Ein Bodenbrocken fliegt hoch und fällt (Block-Anzeige, kein echter Block). */
    private void brocken(Location l, org.bukkit.block.data.BlockData data) {
        org.bukkit.entity.BlockDisplay b = w.spawn(l, org.bukkit.entity.BlockDisplay.class, d -> {
            d.setBlock(data);
            d.setTransformation(new Transformation(new Vector3f(-0.3f, 0, -0.3f), new AxisAngle4f(), new Vector3f(0.6f, 0.6f, 0.6f), new AxisAngle4f()));
            d.setTeleportDuration(2);
        });
        deko.add(b);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Vector v = new Vector(r.nextDouble(-0.15, 0.15), r.nextDouble(0.5, 0.9), r.nextDouble(-0.15, 0.15));
        new BukkitRunnable() {
            int i = 0;
            final Location pos = l.clone();

            @Override
            public void run() {
                if (!b.isValid() || i++ > 14 || phase == Phase.AUS) {
                    b.remove();
                    deko.remove(b);
                    cancel();
                    return;
                }
                pos.add(v);
                v.setY(v.getY() - 0.16);
                pos.setYaw(pos.getYaw() + 25);
                b.teleport(pos);
            }
        }.runTaskTimer(arena.plugin(), 0L, 2L);
    }

    /** Blitzgewitter mit unglaublichem Schaden: drei Wellen auf jeden Spieler. */
    private void rageBlitze() {
        beschaeftigt = 50;
        ton(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
        for (int welle = 0; welle < 3; welle++) {
            spaeter(welle * (long) vw(16), () -> {
                for (Player p : arena.teilnehmer()) {
                    Location at = p.getLocation().clone().add(ThreadLocalRandom.current().nextDouble(-1.2, 1.2), 0, ThreadLocalRandom.current().nextDouble(-1.2, 1.2));
                    zielkreis(at, 1.8, vw(14));
                    spaeter(vw(14), () -> {
                        w.strikeLightningEffect(at);
                        p(at.clone().add(0, 0.5, 0), Particle.FLAME, 30, 0.6, 0.1);
                        for (Player o : arena.teilnehmer())
                            if (o.getLocation().distanceSquared(at) < 6.25) {
                                treffe(o, 14);
                                o.setFireTicks(Math.max(o.getFireTicks(), 60));
                            }
                    });
                }
            });
        }
    }

    /** Netherite-Höllenritter (verzauberte Wither-Skelette) und ein Wither. */
    private void witherRitter() {
        beschaeftigt = 30;
        anhalten(true);
        ton(Sound.ENTITY_WITHER_AMBIENT, 3f, 0.5f);
        int n = Math.min(4, 2 + arena.teilnehmer().size() / 2);
        boolean wither = helfer.stream().noneMatch(e -> e.isValid() && e instanceof org.bukkit.entity.Wither);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + ThreadLocalRandom.current().nextDouble();
            Location at = koerper.getLocation().clone().add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
            at.setY(BossArena.BODEN);
            org.bukkit.entity.WitherSkeleton sk = w.spawn(at, org.bukkit.entity.WitherSkeleton.class, x -> {
                x.setPersistent(false);
                x.setShouldBurnInDay(false);
                EntityEquipment eq = x.getEquipment();
                eq.setHelmet(verzaubert(Material.NETHERITE_HELMET));
                eq.setChestplate(verzaubert(Material.NETHERITE_CHESTPLATE));
                eq.setLeggings(verzaubert(Material.NETHERITE_LEGGINGS));
                eq.setBoots(verzaubert(Material.NETHERITE_BOOTS));
                ItemStack s = new ItemStack(Material.NETHERITE_SWORD);
                s.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.SHARPNESS, 5);
                s.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.FIRE_ASPECT, 2);
                eq.setItemInMainHand(s);
                eq.setHelmetDropChance(0);
                eq.setChestplateDropChance(0);
                eq.setLeggingsDropChance(0);
                eq.setBootsDropChance(0);
                eq.setItemInMainHandDropChance(0);
                attr(x, Attribute.MAX_HEALTH, 60);
                x.setHealth(60);
                attr(x, Attribute.FOLLOW_RANGE, 80);
                attr(x, Attribute.MOVEMENT_SPEED, 0.32);
                x.customName(mm.deserialize("<#FF7A1A>Höllenritter"));
            });
            helfer.add(sk);
            p(at.clone().add(0, 1, 0), Particle.FLAME, 60, 0.5, 0.1);
            w.strikeLightningEffect(at);
        }
        if (wither) {
            Location at = koerper.getLocation().clone().add(0, 7, 0);
            org.bukkit.entity.Wither wi = w.spawn(at, org.bukkit.entity.Wither.class, x -> {
                x.setPersistent(false);
                x.setInvulnerableTicks(0);
                attr(x, Attribute.MAX_HEALTH, 200);
                x.setHealth(200);
                x.getBossBar().setVisible(false);
                x.customName(mm.deserialize("<#FF7A1A>Flammenwither"));
            });
            helfer.add(wi);
            p(at, Particle.EXPLOSION_EMITTER, 1, 0, 0);
        }
        spaeter(30, () -> anhalten(false));
    }

    private static ItemStack verzaubert(Material m) {
        ItemStack it = new ItemStack(m);
        it.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.PROTECTION, 4);
        return it;
    }

    /** Sprung und Slam: springt in hohem Bogen zum Spieler und schlägt mit einer Feuerwelle auf. */
    private void sprungSlam(Player ziel) {
        if (!da(ziel)) return;
        int flug = Math.max(12, vw(26));
        beschaeftigt = flug + 24;
        anhalten(true);
        Location von = koerper.getLocation().clone();
        Location nach = ziel.getLocation().clone();
        nach.setY(BossArena.BODEN);
        ton(Sound.ENTITY_RAVAGER_ROAR, 3f, 0.7f);
        zielkreis(nach, 4, flug);
        Vector blick = nach.toVector().subtract(von.toVector()).setY(0);
        for (int i = 1; i <= flug; i++) {
            int ii = i;
            spaeter(i, () -> {
                if (koerper == null) return;
                double f = ii / (double) flug;
                Location l = von.clone().add(nach.clone().subtract(von).toVector().multiply(f)).add(0, Math.sin(f * Math.PI) * 10, 0);
                if (blick.lengthSquared() > 0.01) l.setDirection(blick);
                koerper.teleport(l);
                p(l.clone().add(0, 0.5, 0), Particle.FLAME, 6, 0.3, 0.02);
                dust(l.clone().add(0, 1, 0), f1(), 1.6f, 2, 0.2);
            });
        }
        spaeter(flug + 1, () -> slam(nach, 5, 12));
        spaeter(flug + 24, () -> anhalten(false));
    }

    /** Aufschlag: Explosion, Feuerring, aufgebrochener Boden, Schaden und hochgeschleudert. */
    private void slam(Location c, double r, double dmg) {
        if (fahrer != null) fahrer.teleport(c);
        p(c.clone().add(0, 0.5, 0), Particle.EXPLOSION_EMITTER, 2, 0.5, 0);
        p(c.clone().add(0, 0.5, 0), Particle.FLAME, 120, r / 2, 0.15);
        w.playSound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 4f, 0.5f);
        w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
        for (int k = 0; k < 8; k++) {
            int kk = k;
            spaeter(k, () -> ring(c.clone().add(0, 0.3, 0), 1 + kk * r / 6, kk % 2 == 0 ? RAGE_ORANGE : RAGE_ROT, 40));
        }
        aufbrechen(c, (int) r);
        for (Player p : arena.teilnehmer()) {
            if (p.getLocation().distanceSquared(c) > r * r) continue;
            treffe(p, dmg);
            Vector v = p.getLocation().toVector().subtract(c.toVector()).setY(0);
            if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
            p.setVelocity(v.normalize().multiply(1.0).setY(1.0));
        }
    }

    /** Spikes: Reihen aus Tropfstein-Spitzen schießen aus dem Boden auf jeden Spieler zu. */
    private void spikes() {
        beschaeftigt = 50;
        Location c = koerper.getLocation().clone();
        c.setY(BossArena.BODEN);
        ton(Sound.BLOCK_POINTED_DRIPSTONE_LAND, 3f, 0.5f);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 3f, 0.6f);
        List<Player> ps = arena.teilnehmer();
        for (int pi = 0; pi < Math.min(4, ps.size()); pi++) {
            Vector d = ps.get(pi).getLocation().toVector().subtract(c.toVector()).setY(0);
            if (d.lengthSquared() < 1) d = new Vector(1, 0, 0);
            d.normalize();
            for (int fan = -1; fan <= 1; fan++) {
                Vector dir = rotY(d, fan * 0.3);
                Set<UUID> schon = new HashSet<>();
                for (int k = 1; k <= 10; k++) {
                    Location at = c.clone().add(dir.clone().multiply(1 + k * 2.0));
                    dust(at.clone().add(0, 0.2, 0), RAGE_ORANGE, 1.4f, 2, 0.1);
                    spaeter(vw(10) + k * 2L, () -> spitze(at, 0.9f, 2.4f, 9, schon, false));
                }
            }
        }
    }

    /** Eine Spitze schießt hoch (Block-Anzeige), trifft und schleudert, sinkt dann wieder ein. */
    private void spitze(Location at, float breite, float hoehe, double dmg, Set<UUID> schon, boolean riesig) {
        org.bukkit.entity.BlockDisplay b = w.spawn(at.clone().add(0, -hoehe, 0), org.bukkit.entity.BlockDisplay.class, d -> {
            d.setBlock(org.bukkit.Bukkit.createBlockData("minecraft:pointed_dripstone[thickness=tip,vertical_direction=up]"));
            d.setTransformation(new Transformation(new Vector3f(-breite / 2, 0, -breite / 2), new AxisAngle4f(), new Vector3f(breite, hoehe, breite), new AxisAngle4f()));
            d.setTeleportDuration(3);
            d.setBrightness(new Display.Brightness(12, 12));
        });
        deko.add(b);
        spaeter(1, () -> b.teleport(at.clone().add(0, -0.2, 0)));
        w.spawnParticle(Particle.BLOCK, at.clone().add(0, 0.3, 0), 10, 0.3, 0.1, 0.3, 0, Material.DRIPSTONE_BLOCK.createBlockData(), true);
        w.playSound(at, Sound.BLOCK_POINTED_DRIPSTONE_BREAK, 1f, 0.6f);
        p(at.clone().add(0, 0.5, 0), Particle.FLAME, 4, 0.2, 0.03);
        for (Player p : arena.teilnehmer())
            if (p.getLocation().distanceSquared(at) < (riesig ? 3.2 : 1.8) && schon.add(p.getUniqueId())) {
                treffe(p, dmg);
                p.setVelocity(new Vector(0, 0.9, 0));
            }
        spaeterImmer(riesig ? 50 : 26, () -> {
            if (b.isValid()) b.teleport(at.clone().add(0, -hoehe - 0.2, 0));
        });
        spaeterImmer(riesig ? 54 : 30, () -> {
            b.remove();
            deko.remove(b);
        });
    }

    /** Aufspießen: Zielkreis folgt dem Spieler, dann bohrt sich eine Riesenspitze durch ihn und hält ihn oben fest. */
    private void aufspiessen(Player ziel) {
        if (!da(ziel)) return;
        int folgen = vw(20);
        beschaeftigt = folgen + 50;
        anhalten(true);
        dreheZu(ziel);
        ton(Sound.ENTITY_EVOKER_PREPARE_ATTACK, 3f, 0.5f);
        Location[] ort = {ziel.getLocation().clone()};
        for (int i = 0; i < folgen + 6; i += 2) {
            int ii = i;
            spaeter(i, () -> {
                if (ii < folgen && da(ziel)) ort[0] = ziel.getLocation().clone();
                ring(ort[0].clone().add(0, 0.1, 0), 1.6, ii < folgen ? RAGE_ORANGE : RAGE_ROT, 22);
            });
        }
        spaeter(folgen + 6, () -> {
            Location at = ort[0].clone();
            at.setY(BossArena.BODEN);
            boolean drin = da(ziel) && ziel.getLocation().distanceSquared(at) < 3.2;
            spitze(at, 1.6f, 5f, drin ? 10 : 6, new HashSet<>(), true);
            w.playSound(at, Sound.ENTITY_PLAYER_HURT_SWEET_BERRY_BUSH, 2f, 0.5f);
            if (!drin) return;
            ziel.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 0, false, true, true));
            for (int i = 1; i <= 30; i++) {
                spaeter(i, () -> {
                    if (!da(ziel)) return;
                    Location l = at.clone().add(0, 3.6, 0);
                    l.setYaw(ziel.getLocation().getYaw());
                    l.setPitch(ziel.getLocation().getPitch());
                    ziel.teleport(l);
                    w.spawnParticle(Particle.FALLING_DUST, l.clone().add(0, 0.6, 0), 3, 0.2, 0.3, 0.2, 0, Material.REDSTONE_BLOCK.createBlockData(), true);
                });
            }
        });
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /** Wurf: packt den Spieler und schleudert ihn hoch in die Luft. */
    private void wurf(Player ziel) {
        if (!da(ziel)) return;
        beschaeftigt = 30;
        anhalten(true);
        blink(vor(ziel, 1.6));
        dreheZu(ziel);
        ton(Sound.ENTITY_IRON_GOLEM_ATTACK, 2f, 0.5f);
        spaeter(vw(8), () -> {
            if (!da(ziel) || koerper == null || ziel.getLocation().distanceSquared(koerper.getLocation()) > 20) return;
            koerper.swingMainHand();
            treffe(ziel, 7);
            ziel.setVelocity(new Vector(ThreadLocalRandom.current().nextDouble(-0.3, 0.3), 1.9, ThreadLocalRandom.current().nextDouble(-0.3, 0.3)));
            w.playSound(ziel.getLocation(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 2f, 0.6f);
            for (int i = 0; i < 20; i += 2) spaeter(i, () -> {
                if (da(ziel)) dustT(ziel.getLocation(), RAGE_ORANGE, RAGE_SCHWARZ, 1.6f, 4, 0.3);
            });
        });
        spaeter(30, () -> anhalten(false));
    }

    /** Vor den Spieler teleportieren: kurze Warnung, dann ein gewaltiger Hieb mit Drain II. */
    private void vorTeleport(Player ziel) {
        if (!da(ziel)) return;
        int warn = vw(12);
        beschaeftigt = warn + 16;
        anhalten(true);
        ziel.playSound(ziel.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 1f, 0.8f);
        for (int i = 0; i < warn; i += 2) spaeter(i, () -> {
            if (da(ziel)) WaffenFx.ring(vor(ziel, 1.8), 0.8, ENDER, 1.5f, 12);
        });
        spaeter(warn, () -> {
            if (!da(ziel)) return;
            blink(vor(ziel, 1.8));
            dreheZu(ziel);
            swipe(0, false, 14, false);
            drain(ziel, 160, 1);
        });
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /** Klone: 2–4 Doppelgänger jagen 8 s lang je einen Spieler, schlagen zu und schleudern ihn herum. */
    private void klone() {
        List<Player> ps = arena.teilnehmer();
        if (ps.isEmpty()) return;
        kloneAktiv = true;
        beschaeftigt = 30;
        int n = Math.min(4, 2 + ps.size() / 2);
        ton(Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 3f, 0.5f);
        for (int i = 0; i < n; i++) {
            Player ziel = ps.get(i % ps.size());
            double a = Math.PI * 2 * i / n;
            Location at = koerper.getLocation().clone().add(Math.cos(a) * 2, 0, Math.sin(a) * 2);
            Mannequin k = w.spawn(at, Mannequin.class, x -> {
                x.setProfile(ResolvableProfile.resolvableProfile().name("MHF_Herobrine").build());
                x.setImmovable(true);
                x.setGravity(false);
                x.setPersistent(false);
                x.setInvulnerable(true);
                x.setDescription(Component.empty());
                x.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SWORD));
                x.getEquipment().setItemInOffHand(new ItemStack(Material.NETHERITE_SWORD));
            });
            deko.add(k);
            for (int s = 0; s < 6; s++) WaffenFx.schattenNebel(at.clone().add(0, s * 0.3, 0));
            int versatz = i * 5;
            new BukkitRunnable() {
                int j = 0;

                @Override
                public void run() {
                    if (phase == Phase.AUS || !k.isValid() || j++ > 160) {
                        if (k.isValid()) for (int s = 0; s < 5; s++) WaffenFx.schattenNebel(k.getLocation().add(0, s * 0.3, 0));
                        k.remove();
                        deko.remove(k);
                        kloneAktiv = false;
                        cancel();
                        return;
                    }
                    Player z = da(ziel) ? ziel : naechster(k.getLocation(), arena.teilnehmer());
                    if (z == null) return;
                    Location kl = k.getLocation();
                    Vector zu = z.getLocation().toVector().subtract(kl.toVector());
                    double d = zu.length();
                    Location neu = kl.clone();
                    if (d > 1.6) neu.add(zu.clone().normalize().multiply(Math.min(0.42, d - 1.5)));
                    Vector flach = zu.clone().setY(0);
                    if (flach.lengthSquared() > 0.01) neu.setDirection(flach);
                    k.teleport(neu);
                    if (j % 3 == 0) dustT(neu.clone().add(0, 1, 0), RAGE_SCHWARZ, RAGE_ROT, 1.3f, 2, 0.3);
                    if ((j + versatz) % 18 == 0 && d < 2.6) {
                        if (j % 36 == 0) k.swingMainHand();
                        else k.swingOffHand();
                        treffe(z, 4);
                        Vector weg = z.getLocation().toVector().subtract(neu.toVector()).setY(0);
                        if (weg.lengthSquared() < 0.01) weg = new Vector(1, 0, 0);
                        z.setVelocity(weg.normalize().multiply(1.4).setY(0.7));
                        w.playSound(z.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.5f, 0.6f);
                    }
                }
            }.runTaskTimer(arena.plugin(), 4L, 1L);
        }
    }

    /**
     * Wandsprünge (Luca 20.12.2026): springt hoch und stößt sich in der Luft im Zickzack von Wand zu Wand ab, jeder
     * Abprall schießt eine Flammenkugel, zum Schluss Sturzflug mit Slam auf einen Spieler.
     */
    private void wandspruenge() {
        int sprunge = stufe.unmoeglich() ? 6 : 4;
        int dauer = 9;
        int sturz = vw(14);
        beschaeftigt = sprunge * dauer + sturz + 24;
        anhalten(true);
        ton(Sound.ENTITY_ENDER_DRAGON_FLAP, 3f, 0.6f);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Location m = arena.mitte();
        List<Location> punkte = new ArrayList<>();
        punkte.add(koerper.getLocation().clone());
        double a = r.nextDouble(Math.PI * 2);
        for (int i = 0; i < sprunge; i++) {
            a += Math.PI * (0.7 + r.nextDouble(0.6));      // quer durch die Arena zur gegenüberliegenden Wand
            double rad = 20 + r.nextDouble(12);
            punkte.add(m.clone().add(Math.cos(a) * rad, 7 + r.nextDouble(6), Math.sin(a) * rad));
        }
        for (int s = 0; s < sprunge; s++) {
            Location von = punkte.get(s), nach = punkte.get(s + 1);
            Vector blick = nach.toVector().subtract(von.toVector());
            for (int i = 1; i <= dauer; i++) {
                int ii = i;
                spaeter((long) s * dauer + i, () -> {
                    if (koerper == null) return;
                    double f = ii / (double) dauer;
                    Location l = von.clone().add(nach.clone().subtract(von).toVector().multiply(f)).add(0, Math.sin(f * Math.PI) * 2, 0);
                    l.setDirection(blick);
                    koerper.teleport(l);
                    p(l.clone().add(0, 1, 0), Particle.FLAME, 5, 0.25, 0.02);
                    dust(l.clone().add(0, 1, 0), f1(), 1.7f, 2, 0.2);
                    if (ii == dauer) {                    // Abprall an der „Wand“
                        p(l.clone().add(0, 1, 0), Particle.EXPLOSION, 1, 0, 0);
                        WaffenFx.ring(l, 1.6, RAGE_ORANGE, 1.6f, 18);
                        w.playSound(l, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 2f, 0.6f);
                        Player z = zufall();
                        if (z != null) kugel(l.clone().add(0, 1, 0), z.getLocation().add(0, 1, 0).toVector().subtract(l.toVector()), 0.9, 50, 8, null);
                    }
                });
            }
        }
        long ende = (long) sprunge * dauer;
        spaeter(ende, () -> {
            if (koerper == null) return;
            Player z = zufall();
            Location nach = z != null ? z.getLocation().clone() : m.clone();
            nach.setY(BossArena.BODEN);
            Location von = koerper.getLocation().clone();
            zielkreis(nach, 4.5, sturz);
            for (int i = 1; i <= sturz; i++) {
                int ii = i;
                spaeter(i, () -> {
                    if (koerper == null) return;
                    double f = Math.pow(ii / (double) sturz, 2);
                    koerper.teleport(von.clone().add(nach.clone().subtract(von).toVector().multiply(f)));
                    p(koerper.getLocation().add(0, 1, 0), Particle.FLAME, 8, 0.3, 0.05);
                });
            }
            spaeter(sturz + 1, () -> slam(nach, 5.5, 13));
        });
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /**
     * Durch-Dash (Luca 20.12.2026): eine Linie leuchtet auf, dann rast er in einem Wimpernschlag durch den Spieler.
     * Wer auf der Linie steht, verliert sofort alles: das Totem platzt, egal wie viel Leben man hat. Ausweichen!
     */
    private void durchDash(Player ziel) {
        if (!da(ziel)) return;
        int warn = Math.max(10, vw(22));
        beschaeftigt = warn + 20;
        anhalten(true);
        Location von = koerper.getLocation().clone();
        Vector dir = ziel.getLocation().toVector().subtract(von.toVector()).setY(0);
        if (dir.lengthSquared() < 1) dir = new Vector(1, 0, 0);
        dir.normalize();
        double laenge = Math.min(40, ziel.getLocation().distance(von) + 8);
        Vector d = dir;
        Location blick = von.clone();
        blick.setDirection(d);
        koerper.teleport(blick);
        ton(Sound.ITEM_TRIDENT_RIPTIDE_3, 3f, 0.5f);
        ziel.sendActionBar(mm.deserialize("<#FF2B2B><b>⚠ DASH – weg von der Linie!"));
        for (int i = 0; i < warn; i += 2) {
            int ii = i;
            spaeter(i, () -> {
                for (double s = 1; s <= laenge; s += 0.8) {
                    Location q = von.clone().add(d.clone().multiply(s)).add(0, 0.15, 0);
                    dust(q, ii > warn - 8 ? WaffenFx.HELLROT : RAGE_ROT, ii > warn - 8 ? 1.8f : 1.1f, 1, 0.05);
                }
            });
        }
        spaeter(warn, () -> {
            if (koerper == null) return;
            Set<UUID> getroffen = new HashSet<>();
            for (int s = 1; s <= 4; s++) {
                int ss = s;
                spaeter(s - 1, () -> {
                    if (koerper == null) return;
                    Location l = von.clone().add(d.clone().multiply(laenge * ss / 4.0));
                    l.setDirection(d);
                    koerper.teleport(l);
                    if (fahrer != null) fahrer.teleport(l);
                    for (double k = laenge * (ss - 1) / 4.0; k <= laenge * ss / 4.0; k += 0.5) {
                        Location q = von.clone().add(d.clone().multiply(k)).add(0, 1, 0);
                        WaffenFx.dunkleSpur(q, true);
                        p(q, Particle.FLAME, 2, 0.2, 0.02);
                    }
                    for (Player p : arena.teilnehmer()) {
                        Vector rel = p.getLocation().toVector().subtract(von.toVector()).setY(0);
                        double entlang = rel.dot(d);
                        if (entlang < 0 || entlang > laenge * ss / 4.0 + 1) continue;
                        double quer = rel.clone().subtract(d.clone().multiply(entlang)).length();
                        if (quer > 1.4 || Math.abs(p.getLocation().getY() - von.getY()) > 3 || !getroffen.add(p.getUniqueId())) continue;
                        totemPop(p);
                    }
                });
            }
            ton(Sound.ENTITY_WARDEN_SONIC_BOOM, 2f, 1.2f);
            ton(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.5f);
        });
        spaeter(beschaeftigt, () -> anhalten(false));
    }

    /** Tödlicher Treffer, der durch alles geht: das Totem rettet (und platzt), ohne Totem ist man tot. */
    private void totemPop(Player p) {
        double alles = p.getHealth() + p.getAbsorptionAmount() + 1000;   // geht an Rüstung und Schutz vorbei, Totem rettet noch
        p.damage(alles, org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.SONIC_BOOM)
                .withCausingEntity(koerper).withDirectEntity(koerper).build());
        WaffenFx.treffer(p.getLocation().add(0, 1, 0), WaffenFx.ROT);
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 2f, 0.5f);
        if (rage && !p.isDead()) drain(p, 160, 1);
    }

    // ---------- Ultimates des Enderschwerts ----------

    /**
     * Ultimate 1 „Enderbruch“ (bei 60 % der Rage): das Enderschwert wird in den Boden gerammt, ein Magiezirkel lädt,
     * dann schlagen Hunderte Blitze ein. Lähmung, Rüstungsbruch, Drain II, Schwäche und Blindheit.
     */
    private void enderbruch() {
        ult1 = true;
        int laden = vw(60);
        beschaeftigt = laden + 140;
        anhalten(true);
        Location c = koerper.getLocation().clone();
        c.setY(BossArena.BODEN);
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(mm.deserialize("<gradient:#B04DFF:#2A0A4A><b>ENDERBRUCH</b></gradient>"), mm.deserialize("<gray>Das Enderschwert bebt …"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
        koerper.swingOffHand();
        Vector vorne = koerper.getLocation().getDirection().setY(0);
        if (vorne.lengthSquared() < 0.01) vorne = new Vector(0, 0, 1);
        ItemDisplay schwert = w.spawn(c.clone().add(vorne.normalize().multiply(1.5)).add(0, 1.6, 0), ItemDisplay.class, d -> {
            d.setItemStack(schwert("Enderschwert"));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f((float) Math.toRadians(135), 0, 0, 1),
                    new Vector3f(3.5f, 3.5f, 3.5f), new AxisAngle4f()));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setGlowing(true);
            d.setGlowColorOverride(ENDER);
        });
        deko.add(schwert);
        w.playSound(c, Sound.BLOCK_ANVIL_LAND, 4f, 0.5f);
        w.playSound(c, Sound.BLOCK_END_PORTAL_SPAWN, 4f, 0.6f);
        aufbrechen(c, 5);
        new BukkitRunnable() {
            int i = 0;
            final Map<UUID, Integer> cd = new java.util.HashMap<>();

            @Override
            public void run() {
                if (phase == Phase.AUS || phase == Phase.TOD) {
                    schwert.remove();
                    deko.remove(schwert);
                    cancel();
                    return;
                }
                ThreadLocalRandom r = ThreadLocalRandom.current();
                if (i < laden) {
                    // Magiezirkel: drei drehende Ringe, Runen, aufsteigende Ender-Partikel
                    if (i % 2 == 0) {
                        for (int ringN = 1; ringN <= 3; ringN++) {
                            double rad = ringN * 4.5;
                            for (int k = 0; k < 6 * ringN; k++) {
                                double a = Math.PI * 2 * k / (6 * ringN) + i * 0.04 * (ringN % 2 == 0 ? -1 : 1);
                                dust(c.clone().add(Math.cos(a) * rad, 0.15, Math.sin(a) * rad), ringN == 2 ? RAGE_ROT : ENDER, 1.6f, 1, 0);
                            }
                        }
                        w.spawnParticle(Particle.ENCHANT, c.clone().add(0, 1, 0), 40, 7, 0.3, 7, 1, null, true);
                        w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 0.5, 0), 30, 10, 0.2, 10, 0.05, null, true);
                    }
                    if (i % 20 == 0) {
                        w.playSound(c, Sound.BLOCK_BEACON_POWER_SELECT, 4f, 0.5f);
                        for (Player p : arena.teilnehmer()) p.sendActionBar(mm.deserialize("<#B04DFF><b>ENDERBRUCH in " + ((laden - i) / 20 + 1)));
                    }
                } else if (i < laden + 120) {
                    List<Player> ps = arena.teilnehmer();
                    if (i == laden) {
                        w.playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 5f, 0.5f);
                        for (Player p : ps) {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3, false, true, true));
                            p.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 100, 2, false, true, true));
                            p.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 160, 1, false, true, true));
                            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 0, false, true, true));
                            drain(p, 160, 1);
                            ruestungsBruch(p, 200);
                        }
                    }
                    // Hunderte Blitze: jeder zweite Takt ein echter Blitz-Effekt, dazu je Takt Blitzsäulen aus Partikeln
                    for (int k = 0; k < 4; k++) {
                        Location at;
                        if (k == 0 && i % 5 == 0 && !ps.isEmpty()) at = ps.get(r.nextInt(ps.size())).getLocation().clone();
                        else {
                            double a = r.nextDouble(Math.PI * 2), d = Math.sqrt(r.nextDouble()) * 44;
                            at = c.clone().add(Math.cos(a) * d, 0, Math.sin(a) * d);
                        }
                        at.setY(BossArena.BODEN);
                        if (k == 0 && i % 2 == 0) w.strikeLightningEffect(at);
                        else for (double y = 0; y < 16; y += 0.8)
                            dust(at.clone().add(r.nextDouble(-0.3, 0.3), y, r.nextDouble(-0.3, 0.3)), k % 2 == 0 ? ENDER : WEISS, 1.4f, 1, 0);
                        for (Player p : ps)
                            if (p.getLocation().distanceSquared(at) < 9 && cd.getOrDefault(p.getUniqueId(), 0) <= i) {
                                cd.put(p.getUniqueId(), i + 10);
                                treffe(p, 5);
                            }
                    }
                } else {
                    schwert.remove();
                    deko.remove(schwert);
                    w.playSound(c, Sound.ITEM_TRIDENT_RETURN, 3f, 0.5f);
                    anhalten(false);
                    cancel();
                    return;
                }
                i++;
            }
        }.runTaskTimer(arena.plugin(), 0L, 1L);
    }

    private static final org.bukkit.NamespacedKey BRUCH = new org.bukkit.NamespacedKey("kuby", "rage_bruch");

    /** Rüstungsbruch: halbe Rüstung für eine Weile. */
    private void ruestungsBruch(Player p, int ticks) {
        var a = p.getAttribute(Attribute.ARMOR);
        if (a == null) return;
        a.removeModifier(BRUCH);
        a.addModifier(new org.bukkit.attribute.AttributeModifier(BRUCH, -0.5, org.bukkit.attribute.AttributeModifier.Operation.ADD_SCALAR));
        gebrochen.add(p.getUniqueId());
        p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1f, 0.5f);
        spaeterImmer(ticks, () -> bruchWeg(p));
    }

    private void bruchWeg(Player p) {
        var a = p.getAttribute(Attribute.ARMOR);
        if (a != null) a.removeModifier(BRUCH);
        gebrochen.remove(p.getUniqueId());
    }

    /** Ultimate 2 „Tausend Hiebe“ (bei 30 % der Rage): unzählige Hiebe auf alle Spieler, jeder mit Drain. */
    private void tausendHiebe() {
        ult2 = true;
        int warn = vw(24);
        beschaeftigt = warn + 80;
        anhalten(true);
        for (Player p : arena.teilnehmer())
            p.showTitle(Title.title(mm.deserialize("<gradient:#FF9A1A:#B04DFF><b>TAUSEND HIEBE</b></gradient>"), mm.deserialize("<gray>Bleib in Bewegung!"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
        ton(Sound.ENTITY_ENDER_DRAGON_GROWL, 4f, 0.7f);
        for (int i = 0; i < warn; i += 3) spaeter(i, () -> {
            for (Player p : arena.teilnehmer()) WaffenFx.ring(p.getLocation(), 1.6, (t / 3) % 2 == 0 ? ENDER : RAGE_ROT, 1.5f, 16);
        });
        for (int h = 0; h < 12; h++) {
            int hh = h;
            spaeter(warn + h * 6L, () -> {
                List<Player> ps = arena.teilnehmer();
                if (ps.isEmpty()) return;
                Player bei = ps.get(hh % ps.size());
                if (hh % 2 == 0 && da(bei)) blink(um(bei, hh * 1.7, 2.5));
                ThreadLocalRandom r = ThreadLocalRandom.current();
                for (Player p : ps) {
                    double a = r.nextDouble(Math.PI);
                    Vector quer = new Vector(Math.cos(a), r.nextDouble(-0.6, 0.6), Math.sin(a)).normalize();
                    Location mitte = p.getLocation().add(0, 1, 0);
                    for (double s = -2.2; s <= 2.2; s += 0.25) {
                        Location q = mitte.clone().add(quer.clone().multiply(s));
                        dust(q, hh % 2 == 0 ? ENDER : RAGE_ROT, 1.3f, 1, 0.02);
                        if (((int) (s * 4)) % 4 == 0) dust(q, RAGE_SCHWARZ, 1f, 1, 0.05);
                    }
                    p(mitte, Particle.SWEEP_ATTACK, 1, 0.2, 0);
                    w.playSound(mitte, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.8f + r.nextFloat() * 0.6f);
                    treffe(p, hh == 11 ? 6 : 2.5);
                }
            });
        }
        spaeter(beschaeftigt, () -> anhalten(false));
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
            spaeter(start + vw(30), () -> {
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
        // Schwierigkeit (Luca 20.12.2026): Faktor je Stufe, Rage ×3,2. Unmöglich: Schaden geht auch am Schutz vorbei.
        dmg *= (rage ? 3.2 : blut ? 2.6 : 2.0) * stufe.schaden;
        org.bukkit.damage.DamageType typ = stufe.unmoeglich() ? org.bukkit.damage.DamageType.SONIC_BOOM : org.bukkit.damage.DamageType.INDIRECT_MAGIC;
        if (koerper != null) {
            p.damage(dmg, org.bukkit.damage.DamageSource.builder(typ).withCausingEntity(koerper).withDirectEntity(koerper).build());
        } else p.damage(dmg);
        p(p.getLocation().add(0, 1, 0), flamme(), 8, 0.3, 0.05);
        if ((rage || stufe.unmoeglich()) && p.isBlocking()) schildBruch(p);
        if (rage) drain(p, 160, 0);                    // Enderschwert: jeder Treffer 8 s Drain
        else if (stufe.unmoeglich()) drain(p, 80, 0);
    }

    /** Drain: Wither am Spieler, Herobrine zieht etwas Leben zu sich. */
    private void drain(Player p, int ticks, int stufeDrain) {
        PotionEffect alt = p.getPotionEffect(PotionEffectType.WITHER);
        if (alt == null || alt.getAmplifier() <= stufeDrain)
            p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, ticks, stufeDrain, false, true, true));
        if (koerper == null) return;
        hp = Math.min(maxHp, hp + maxHp * 0.002 * (stufeDrain + 1));
        w.spawnParticle(Particle.TRAIL, p.getLocation().add(0, 1, 0), 6, 0.3, 0.4, 0.3, 0,
                new Particle.Trail(koerper.getLocation().add(0, 1.2, 0), WaffenFx.DUNKELROT, 16), true);
    }

    /** Schild bricht (Unmöglich und Rage): 5 s Abklingzeit. */
    private void schildBruch(Player p) {
        p.setCooldown(Material.SHIELD, 100);
        p.clearActiveItem();
        p.playSound(p.getLocation(), Sound.ITEM_SHIELD_BREAK, 1f, 0.8f);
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
