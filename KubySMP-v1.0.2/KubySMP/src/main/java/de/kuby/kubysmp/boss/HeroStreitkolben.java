package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Herobrines Streitkolben (Luca 21.12.2026): zwei seiner Angriffe und eine Ult, nur im SMP.
 * <pre>
 * Rechtsklick               3 Seelen-Geschosse (blau, wie Seelenbogen Stufe 1), verfolgen Gegner        Abklingzeit 7 s
 * Schleichen + Rechtsklick  Himmelssprung: hoch in die Luft, Sturz, Aufschlag mit Blitz                 Abklingzeit 24 s
 *                           (10 Schaden in 6 Blöcken, Blitz auf bis zu 5 Gegner in 8 Blöcken, hochgeschleudert)
 * F (nach 6 Kills)          Ult „Rage“, 20 s: Feuer-Geschosse wie Seelenbogen Stufe 2, Sprung lädt in 8 s
 * </pre>
 * Kills für die Ult zählen auf dem Streitkolben selbst (bleiben also beim Weitergeben).
 */
public final class HeroStreitkolben implements Listener {

    public static final NamespacedKey KEY = new NamespacedKey("kubysmp", "hero_streitkolben");
    static final NamespacedKey KILLS = new NamespacedKey("kubysmp", "hero_streitkolben_kills");
    static final int ULT_KILLS = 6;
    private static final int CD_GESCHOSS = 7, CD_SPRUNG = 24, CD_SPRUNG_RAGE = 8, ULT_SEK = 20;
    private static final Color GOLD = Color.fromRGB(0xFFE14A), BLAU = Color.fromRGB(0x14FFF7), ROT = Color.fromRGB(0xFF7A1A);

    private final KubyPlugins core;
    private final JavaPlugin plugin;
    private final SeelenBogen bogen;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<String, Long> abklingen = new HashMap<>();
    private final Map<UUID, Long> rageBis = new HashMap<>();
    private final Set<UUID> springt = new HashSet<>();

    public HeroStreitkolben(KubyPlugins core, JavaPlugin plugin, SeelenBogen bogen) {
        this.core = core;
        this.plugin = plugin;
        this.bogen = bogen;
    }

    public static boolean ist(ItemStack it) {
        if (it == null || it.getType() != Material.MACE || !it.hasItemMeta()) return false;
        ItemMeta m = it.getItemMeta();
        if (m.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE)) return true;
        // ältere Stücke ohne Marke am Namen erkennen
        return m.hasDisplayName() && "Herobrines Streitkolben".equals(PlainTextComponentSerializer.plainText().serialize(m.displayName()));
    }

    private boolean aktiv(Player p) {
        return p.getGameMode() != GameMode.SPECTATOR && ModeService.SMP.equals(core.modes().modeOf(p.getUniqueId()));
    }

    private boolean rage(Player p) {
        return rageBis.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    /** Restzeit in Sekunden oder 0 (dann wird die Abklingzeit gesetzt). */
    private long bereit(Player p, String was, int sek) {
        String k = p.getUniqueId() + "|" + was;
        long rest = abklingen.getOrDefault(k, 0L) - System.currentTimeMillis();
        if (rest > 0) return (rest + 999) / 1000;
        abklingen.put(k, System.currentTimeMillis() + sek * 1000L);
        return 0;
    }

    private void bar(Player p, String text) {
        p.sendActionBar(mm.deserialize(text));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        if (!ist(p.getInventory().getItemInMainHand()) || !aktiv(p)) return;
        if (e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable() && !p.isSneaking()) return;
        e.setCancelled(true);
        if (p.isSneaking()) himmelssprung(p);
        else geschosse(p);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        ItemStack it = p.getInventory().getItemInMainHand();
        if (!ist(it) || !aktiv(p)) return;
        e.setCancelled(true);
        if (rage(p)) return;
        int kills = kills(it);
        boolean test = p.hasPermission("kuby.admin") && p.getGameMode() == GameMode.CREATIVE;
        if (kills < ULT_KILLS && !test) {
            bar(p, "<gray>Rage braucht <white>" + ULT_KILLS + " Kills</white> mit dem Streitkolben <dark_gray>(" + kills + "/" + ULT_KILLS + ")");
            return;
        }
        setzeKills(it, 0);
        rageBis.put(p.getUniqueId(), System.currentTimeMillis() + ULT_SEK * 1000L);
        abklingen.remove(p.getUniqueId() + "|sprung");      // Sprung sofort wieder bereit
        p.showTitle(Title.title(mm.deserialize("<gradient:#FF9A1A:#D81E10:#6E0000><b>RAGE</b></gradient>"),
                mm.deserialize("<gray>Feuer-Geschosse · Sprung lädt schneller"),
                Title.Times.times(Duration.ofMillis(150), Duration.ofSeconds(2), Duration.ofMillis(400))));
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.4f, 0.7f);
        w.playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1.4f, 0.6f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || !rage(p)) {
                    if (p.isOnline()) bar(p, "<gray>Rage ist vorbei.");
                    cancel();
                    return;
                }
                Location l = p.getLocation();
                double a = t * 0.35;
                for (int k = 0; k < 2; k++) {
                    double b = a + k * Math.PI;
                    w.spawnParticle(Particle.FLAME, l.clone().add(Math.cos(b) * 0.8, 0.2 + (t % 20) * 0.09, Math.sin(b) * 0.8), 1, 0, 0, 0, 0);
                }
                if (t % 4 == 0) w.spawnParticle(Particle.DUST, l.clone().add(0, 1, 0), 3, 0.4, 0.6, 0.4, 0, new Particle.DustOptions(ROT, 1.4f));
                if (t % 20 == 0) bar(p, "<#FF7A1A><b>RAGE</b> <gray>noch " + (rageBis.get(p.getUniqueId()) - System.currentTimeMillis() + 999) / 1000 + " s");
                t++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Angriff 1: Seelen-Geschosse ----------

    private void geschosse(Player p) {
        long rest = bereit(p, "geschoss", CD_GESCHOSS);
        if (rest > 0) {
            bar(p, "<gray>Seelen-Geschosse in <white>" + rest + " s");
            return;
        }
        int stufe = rage(p) ? 2 : 1;
        Location aug = p.getEyeLocation();
        Vector blick = aug.getDirection();
        for (int i = -1; i <= 1; i++) {
            Vector d = blick.clone().rotateAroundY(Math.toRadians(14 * i)).add(new Vector(0, 0.08, 0));
            int ii = i;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (p.isOnline()) bogen.geschoss(p, p.getEyeLocation(), d, stufe);
            }, 1L + (ii + 1) * 3L);
        }
        p.getWorld().spawnParticle(Particle.DUST, aug.clone().add(blick.clone().multiply(0.8)), 12, 0.3, 0.3, 0.3, 0,
                new Particle.DustOptions(stufe == 2 ? ROT : BLAU, 1.5f));
    }

    // ---------- Angriff 2: Himmelssprung mit Blitz ----------

    private void himmelssprung(Player p) {
        long rest = bereit(p, "sprung", rage(p) ? CD_SPRUNG_RAGE : CD_SPRUNG);
        if (rest > 0) {
            bar(p, "<gray>Himmelssprung in <white>" + rest + " s");
            return;
        }
        World w = p.getWorld();
        Vector vor = p.getLocation().getDirection().setY(0);
        if (vor.lengthSquared() > 0.01) vor.normalize().multiply(0.5);
        p.setVelocity(vor.setY(2.3));
        springt.add(p.getUniqueId());
        w.playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.2f, 1.6f);
        w.playSound(p.getLocation(), Sound.ENTITY_BREEZE_JUMP, 1.4f, 0.7f);
        w.spawnParticle(Particle.EXPLOSION, p.getLocation(), 1, 0, 0, 0, 0);
        new BukkitRunnable() {
            int t = 0;
            boolean sturz = false;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead() || !p.getWorld().equals(w) || t++ > 120) {
                    springt.remove(p.getUniqueId());
                    cancel();
                    return;
                }
                Location l = p.getLocation();
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, l, 3, 0.2, 0.1, 0.2, 0.01);
                w.spawnParticle(Particle.DUST, l.clone().add(0, 0.5, 0), 2, 0.25, 0.3, 0.25, 0, new Particle.DustOptions(rage(p) ? ROT : BLAU, 1.3f));
                // oben angekommen (oder nach 1 s): Sturz nach unten
                if (!sturz && (t > 20 || p.getVelocity().getY() < 0.1) && t > 6) {
                    sturz = true;
                    p.setVelocity(p.getVelocity().setY(-2.6));
                    w.playSound(l, Sound.ITEM_TRIDENT_RIPTIDE_3, 1.2f, 0.7f);
                }
                if (sturz && (p.isOnGround() || l.clone().subtract(0, 0.3, 0).getBlock().isSolid())) {
                    cancel();
                    aufschlag(p, l);
                    plugin.getServer().getScheduler().runTaskLater(plugin, () -> springt.remove(p.getUniqueId()), 10L);
                }
            }
        }.runTaskTimer(plugin, 2L, 1L);
    }

    private void aufschlag(Player p, Location c) {
        World w = c.getWorld();
        w.strikeLightningEffect(c);
        w.spawnParticle(Particle.EXPLOSION_EMITTER, c, 1, 0, 0, 0, 0);
        w.spawnParticle(Particle.ELECTRIC_SPARK, c.clone().add(0, 0.3, 0), 80, 3, 0.3, 3, 0.4);
        w.spawnParticle(Particle.DUST, c.clone().add(0, 0.3, 0), 60, 3, 0.2, 3, 0, new Particle.DustOptions(GOLD, 1.8f));
        w.playSound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.5f, 0.6f);
        w.playSound(c, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.5f, 1.1f);
        for (int k = 0; k < 6; k++) {
            int kk = k;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                for (int i = 0; i < 36; i++) {
                    double a = Math.PI * 2 * i / 36, r = 1 + kk;
                    w.spawnParticle(Particle.DUST, c.clone().add(Math.cos(a) * r, 0.2, Math.sin(a) * r), 1, 0, 0, 0, 0,
                            new Particle.DustOptions(kk % 2 == 0 ? BLAU : GOLD, 1.4f));
                }
            }, k);
        }
        int blitze = 0;
        for (Entity e : w.getNearbyEntities(c, 8, 5, 8)) {
            if (!(e instanceof LivingEntity le) || e.equals(p) || e instanceof ArmorStand || le.isDead()) continue;
            if (e instanceof Player q && (q.getGameMode() == GameMode.SPECTATOR || q.getGameMode() == GameMode.CREATIVE)) continue;
            double d = e.getLocation().distance(c);
            if (d <= 6) {
                le.damage(10, p);
                Vector v = e.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (v.lengthSquared() < 0.01) v = new Vector(0.1, 0, 0);
                le.setVelocity(v.normalize().multiply(0.9).setY(0.9));
            }
            if (blitze < 5) {
                blitze++;
                w.strikeLightningEffect(e.getLocation());
                le.damage(4, p);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent e) {
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL && e.getEntity() instanceof Player p && springt.contains(p.getUniqueId()))
            e.setCancelled(true);
    }

    // ---------- Ult-Ladung: Kills mit dem Streitkolben ----------

    @EventHandler
    public void onKill(EntityDeathEvent e) {
        Player k = e.getEntity().getKiller();
        if (k == null || e.getEntity().equals(k)) return;
        ItemStack it = k.getInventory().getItemInMainHand();
        if (!ist(it) || !aktiv(k) || rage(k)) return;
        int n = Math.min(ULT_KILLS, kills(it) + 1);
        setzeKills(it, n);
        bar(k, n >= ULT_KILLS ? "<#FF7A1A><b>Rage bereit!</b> <gray>Drück <white>F" : "<gray>Rage: <white>" + n + "/" + ULT_KILLS + " Kills");
        if (n >= ULT_KILLS) k.playSound(k.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.4f);
    }

    static int kills(ItemStack it) {
        Integer n = it.getItemMeta().getPersistentDataContainer().get(KILLS, PersistentDataType.INTEGER);
        return n == null ? 0 : n;
    }

    static void setzeKills(ItemStack it, int n) {
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(KILLS, PersistentDataType.INTEGER, n);
        it.setItemMeta(m);
    }
}
