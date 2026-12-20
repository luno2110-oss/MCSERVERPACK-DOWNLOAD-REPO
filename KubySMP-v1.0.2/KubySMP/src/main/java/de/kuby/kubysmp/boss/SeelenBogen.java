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

    private void schiesse(Player p, Location start, Vector dir, int stufe, double kraft) {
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
        new Geschoss(p, start.clone().add(dir.clone().multiply(0.8)), dir, stufe, kraft).runTaskTimer(plugin, 1L, 1L);
    }

    /** Ein Verfolgungs-Geschoss wie bei Herobrine: lenkt zum Ziel, trifft das erste Lebewesen im Weg. */
    private final class Geschoss extends BukkitRunnable {
        private final Player schuetze;
        private final Location pos;
        private Vector vel;
        private final int stufe;
        private final double tempo, lenk, schaden, reichweite;
        private int leben;
        private LivingEntity ziel;
        private int piep;          // Ticks bis zum nächsten Warnton
        private Location koeder;   // Flares: folgt diesem Punkt statt dem Ziel
        private UUID getaeuscht;   // ... und trifft diesen Spieler dann nicht mehr
        private final Set<UUID> geprueft = new HashSet<>();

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
                case 3 -> {
                    tempo = 3.0;
                    lenk = 0.4;
                    schaden = 14 * kraft;
                    reichweite = 72;
                    leben = 90;
                }
                default -> {
                    tempo = 0.95 * (0.6 + kraft * 0.4);
                    lenk = 0.18;
                    schaden = 8 * kraft;
                    reichweite = 32;
                    leben = 70;
                }
            }
            this.vel = dir.clone().normalize().multiply(tempo);
        }

        @Override
        public void run() {
            if (--leben < 0 || !schuetze.isOnline() || pos.getWorld() == null || !pos.isChunkLoaded()) {
                verpuffen();
                return;
            }
            if (koeder == null && !gueltig(ziel)) ziel = suche();
            // Flares (Luca 21.12.2026): 7 zu 8 folgt das Geschoss den Flares, 1 zu 8 trifft trotzdem
            if (koeder == null && stufe == 3 && ziel instanceof Player q && flaresAktiv(q) && geprueft.add(q.getUniqueId())
                    && ThreadLocalRandom.current().nextInt(8) != 0) {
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
                if (hin.lengthSquared() > 1e-4)
                    vel = vel.clone().normalize().multiply(1 - lenk).add(hin.normalize().multiply(lenk)).normalize().multiply(tempo);
                warnton(hin.length());
            }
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
                    if (e instanceof Player q && (q.getGameMode() == GameMode.SPECTATOR || q.getGameMode() == GameMode.CREATIVE)) continue;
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
            if (stufe == 3) return e instanceof Player q && q.isGliding();
            return true;
        }

        private LivingEntity suche() {
            LivingEntity best = null;
            double bestWert = Double.MAX_VALUE;
            Vector blick = vel.clone().normalize();
            for (Entity e : pos.getWorld().getNearbyEntities(pos, reichweite, reichweite, reichweite)) {
                if (!(e instanceof LivingEntity le) || e.equals(schuetze) || le.isDead()) continue;
                if (stufe == 3) {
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
            if (le == null) return;
            boolean flog = le instanceof Player q && q.isGliding();
            le.damage(schaden, schuetze);
            if (stufe == 2) le.setFireTicks(Math.max(le.getFireTicks(), 80));
            if (stufe == 3 && flog && le instanceof Player q && !le.isDead()) zerbrich(q);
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

    // ---------- Flares (Luca 21.12.2026) ----------
    // Verzauberung für die Elytra (Buch aus dem XP-Shop oder der Legendären Kiste, auf die Elytra ziehen). Wird man
    // von einem Seelenbogen-III-Geschoss anvisiert, zündet F im Flug 8 Flares: jedes Geschoss, das dich gerade jagt
    // (oder in den nächsten 3 s aufschaltet), folgt mit 7 zu 8 den Flares, 1 zu 8 trifft trotzdem. Abklingzeit 30 s.

    public static final NamespacedKey KEY_FLARES = new NamespacedKey("kubysmp", "flares");
    public static final NamespacedKey KEY_FLARES_BUCH = new NamespacedKey("kubysmp", "flares_buch");
    static final int FLARES_CD = 30, FLARES_ANZAHL = 8;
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
                mm.deserialize("<!i><gray>zündest du im Flug mit <white>F</white> 8 Flares."),
                mm.deserialize("<!i><gray>Das Geschoss folgt mit 7 zu 8 den Flares."),
                mm.deserialize("<!i><dark_gray>Abklingzeit 30 s")));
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
        p.sendMessage(mm.deserialize("<#FFB02E>Flares</#FFB02E> <gray>auf die Elytra gebracht. Im Flug mit <white>F</white> zünden, wenn dich ein Seelenbogen III anvisiert."));
    }

    /** F im Flug: Flares zünden (vor allen anderen F-Belegungen). */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onFlares(org.bukkit.event.player.PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (!p.isGliding() || !hatFlares(p.getInventory().getChestplate())) return;
        e.setCancelled(true);
        long jetzt = System.currentTimeMillis();
        long rest = flaresCd.getOrDefault(p.getUniqueId(), 0L) - jetzt;
        if (rest > 0) {
            p.sendActionBar(mm.deserialize("<gray>Flares in <white>" + (rest + 999) / 1000 + " s"));
            return;
        }
        flaresCd.put(p.getUniqueId(), jetzt + FLARES_CD * 1000L);
        flaresBis.put(p.getUniqueId(), jetzt + 3000);
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.5f, 0.8f);
        w.playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1f, 1.6f);
        p.sendActionBar(mm.deserialize("<#FFB02E><b>FLARES</b> <gray>gezündet"));
        Vector flug = p.getVelocity().clone();
        Vector hinten = p.getLocation().getDirection().multiply(-1);
        List<Location> pos = new java.util.ArrayList<>();
        List<Vector> vel = new java.util.ArrayList<>();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < FLARES_ANZAHL; i++) {
            double seite = (i % 2 == 0 ? 1 : -1) * (0.25 + (i / 2) * 0.12);
            Vector quer = hinten.clone().crossProduct(new Vector(0, 1, 0));
            if (quer.lengthSquared() < 0.01) quer = new Vector(1, 0, 0);
            quer.normalize();
            pos.add(p.getLocation().clone().add(0, 0.5, 0));
            vel.add(flug.clone().multiply(0.4).add(hinten.clone().multiply(0.35)).add(quer.multiply(seite)).add(new Vector(0, 0.15 + r.nextDouble() * 0.1, 0)));
        }
        flarePunkte.put(p.getUniqueId(), pos);
        Particle.DustOptions weiss = new Particle.DustOptions(Color.fromRGB(0xFFF2C0), 1.6f);
        Particle.DustOptions orange = new Particle.DustOptions(Color.fromRGB(0xFFB02E), 1.3f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t++ > 60) {
                    flarePunkte.remove(p.getUniqueId());
                    cancel();
                    return;
                }
                for (int i = 0; i < pos.size(); i++) {
                    Location l = pos.get(i);
                    Vector v = vel.get(i);
                    v.multiply(0.93).add(new Vector(0, -0.025, 0));
                    l.add(v);
                    w.spawnParticle(Particle.DUST, l, 2, 0.05, 0.05, 0.05, 0, weiss, true);
                    w.spawnParticle(Particle.DUST, l, 1, 0.1, 0.1, 0.1, 0, orange, true);
                    if (t % 2 == 0) w.spawnParticle(Particle.FLAME, l, 1, 0.02, 0.02, 0.02, 0.01, null, true);
                    if (t % 4 == 0) w.spawnParticle(Particle.FIREWORK, l, 1, 0, 0, 0, 0.02, null, true);
                }
                if (t % 10 == 0) w.playSound(pos.get(0), Sound.BLOCK_FIRE_AMBIENT, 1f, 1.6f);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /** Ein Köder-Punkt der Flares (oder null, wenn keine mehr fliegen). */
    private Location koeder(Player p) {
        List<Location> l = flarePunkte.get(p.getUniqueId());
        if (l == null || l.isEmpty()) return null;
        return l.get(ThreadLocalRandom.current().nextInt(l.size()));
    }

    /** Hinweis bei der Raketen-Warnung (höchstens jede Sekunde). */
    private void flaresHinweis(Player q) {
        if (!hatFlares(q.getInventory().getChestplate())) return;
        long jetzt = System.currentTimeMillis();
        if (warnHinweis.getOrDefault(q.getUniqueId(), 0L) > jetzt) return;
        warnHinweis.put(q.getUniqueId(), jetzt + 1000);
        long rest = flaresCd.getOrDefault(q.getUniqueId(), 0L) - jetzt;
        q.sendActionBar(mm.deserialize(rest > 0 ? "<#FF5A5A>⚠ Raketen-Warnung <dark_gray>· <gray>Flares in " + (rest + 999) / 1000 + " s"
                : "<#FF5A5A>⚠ Raketen-Warnung <dark_gray>· <#FFB02E>[F] Flares zünden"));
    }
}
