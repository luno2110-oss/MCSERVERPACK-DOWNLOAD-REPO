package de.kuby.kubysmp.waffen;

import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysmp.waffen.Waffen.Typ;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Wirkung der legendären Waffen im SMP (Luca 20.12.2026). Werte (Schaden in Halbherzen vor Rüstung, Abklingzeit):
 * <pre>
 * Drachenklinge  Swipe of Doom    Rechtsklick                 3 Schwünge je 4 Schaden, Bogen 140°, 5 Blöcke, Feuer   12 s
 *                Dark Punisher    Schleichen + Rechtsklick    1,2 s Aufladen, 2 Ziele (14 Blöcke), je 3 Blitze à 3   30 s
 *                Endless Swings   F, nach 12 Kills            10 s: Schwung-Spuren 4, Wurf-Sichel 6 + Drain 2  Ladung
 *                Last Punish      Tod des Besitzers           5 s Warnung, 8 s Welle bis 16 Blöcke, 3 + 0,5 je Kill (max 12) pro s
 *                Kill             +1 Herz (max 10), weg beim Tod
 * Götterhammer   God Slam         Rechtsklick                 Blitzring, Krater Radius 6 (8 Schaden), Erdspalte 14 Blöcke (6)   20 s
 *                Super Jump       Schleichen 1,5 s, loslassen Sprung ~15 Blöcke, Landung = Himmelssturz (Radius 4, 6)   12 s
 *                Thors Rage       Schleichen + Rechtsklick    8 s, alle 0,8 s Blitze auf bis zu 3 Ziele (4 Schaden, Langsamkeit II,
 *                                                             Rüstung -30 %), +1,5 Reichweite; selbst: keine Rüstung, langsamer   45 s
 * Blöcke werden echt aus dem Boden gerissen und kommen nach 30 s zurück. Admin-Modus: keine Abklingzeit, Ult immer.
 *                Passiv           Gegner in 16 Blöcken leuchten; in der Hand doppelter Fallschaden
 *                Revenge from the Sky  F, nach 5 Kills      1,5 s Sturm, dann ein Blitz auf jeden Gegner in 20 Blöcken: 16 Schaden   Ladung
 * Kraftschwert   Spiral Defence   Rechtsklick                 4 s Klingen-Sphäre, 3 Schaden alle 0,5 s, Rückstoß, Pfeile weg   20 s
 *                Dark Sprint      Schleichen + Rechtsklick    Schatten-Dash 9 Blöcke durch Gegner (4 Schaden, Dunkelheit 2 s), 2 Ladungen   15 s
 *                Holder of the Hill  F, nach 8 Kills          15 s: 8 Blitze, Stärke V, Resistenz III, 10 Extra-Herzen,
 *                                                             jeder Schlag = schwarz-blauer Swipe (5 Schaden)   Ladung
 *                Passiv           erster Mace-Treffer eines Gegners (20 s) nur 25 %
 *                Kill             Regeneration I 30 s, 5 Extra-Herzen (60 s), Stärke II 10 s
 * </pre>
 */
public final class WaffenListener implements Listener {

    private final Waffen w;
    private final WaffenFx fx;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> ultBis = new HashMap<>();
    private final Map<UUID, Long> ultWurf = new HashMap<>();
    private final Map<UUID, Long> sneakStart = new HashMap<>();
    private final Set<UUID> rage = new HashSet<>();
    private final Map<UUID, Long> sturz = new HashMap<>();
    private final Map<UUID, Long> gottBis = new HashMap<>();        // Holder of the Hill
    private final Map<UUID, Long> gottSchlag = new HashMap<>();
    private final Map<UUID, Integer> sprints = new HashMap<>();     // Dark Sprint: Ladungen
    private final Map<UUID, Long> sprintVoll = new HashMap<>();     // ... wann wieder beide da sind
    private final Map<UUID, Long> letzterKlick = new HashMap<>();
    private final Set<UUID> himmel = new HashSet<>();
    private final Map<String, Long> maceTreffer = new HashMap<>();
    private final Set<UUID> laedt = new HashSet<>();
    private boolean faehigkeit;     // Schaden aus einer Fähigkeit (kein Passiv darauf)
    private long tick;
    /** wer gerade welches Symbol in der Locator-Bar trägt (Totenkopf, blutende Krone, Totenkopf mit Krone) */
    private final Map<UUID, String> wegpunkte = new HashMap<>();
    private static final String GLOW_TEAM = "kw_hammer_rot";
    private UUID glowend;           // Träger des Götterhammers (rot leuchtend)

    private final NamespacedKey kHerzen, kRageRuestung, kRageTempo, kRageReichweite, kBruch, kAbsorb;

    private final Enderschwert ender;

    public WaffenListener(Waffen w) {
        this.w = w;
        this.fx = new WaffenFx(w);
        var pl = w.plugin();
        this.ender = new Enderschwert(w);
        pl.getServer().getPluginManager().registerEvents(ender, pl);
        pl.getServer().getPluginManager().registerEvents(new LegendaerSperre(w), pl);
        kHerzen = new NamespacedKey(pl, "drachen_herzen");
        kRageRuestung = new NamespacedKey(pl, "thor_ruestung");
        kRageTempo = new NamespacedKey(pl, "thor_tempo");
        kRageReichweite = new NamespacedKey(pl, "thor_reichweite");
        kBruch = new NamespacedKey(pl, "thor_bruch");
        kAbsorb = new NamespacedKey(pl, "kraft_absorb");
        pl.getServer().getScheduler().runTaskTimer(pl, this::takt, 20L, 10L);
    }

    // ---------- Hilfen ----------

    private long now() {
        return System.currentTimeMillis();
    }

    /** Abklingzeit prüfen und starten. Null = bereit, sonst Restsekunden. */
    private Integer cd(Player p, String was, int sekunden) {
        if (w.admin(p)) return null;        // Admin-Modus: keine Abklingzeiten (zum Testen)
        String k = p.getUniqueId() + "|" + was;
        long rest = cooldowns.getOrDefault(k, 0L) - now();
        if (rest > 0) return (int) Math.ceil(rest / 1000.0);
        cooldowns.put(k, now() + sekunden * 1000L);
        return null;
    }

    private int rest(Player p, String was) {
        long r = cooldowns.getOrDefault(p.getUniqueId() + "|" + was, 0L) - now();
        return r <= 0 ? 0 : (int) Math.ceil(r / 1000.0);
    }

    private void bar(Player p, String text) {
        p.sendActionBar(mm.deserialize(text));
    }

    private boolean feind(Player owner, Entity e) {
        if (!(e instanceof LivingEntity le) || e.equals(owner) || e instanceof ArmorStand || le.isDead()) return false;
        if (e instanceof Player t) {
            if (t.getGameMode() == GameMode.CREATIVE || t.getGameMode() == GameMode.SPECTATOR) return false;
            return w.aktiv(t);
        }
        // Mobs und Tiere ja, Dorfbewohner/Händler (oft NPCs), unverwundbare und eigene Haustiere nicht
        if (e instanceof org.bukkit.entity.AbstractVillager || e.isInvulnerable()) return false;
        if (e instanceof org.bukkit.entity.Tameable tm && owner.getUniqueId().equals(tm.getOwnerUniqueId())) return false;
        return !(e instanceof org.bukkit.entity.Mob mob) || mob.hasAI();
    }

    private void treffen(Player owner, LivingEntity t, double schaden) {
        faehigkeit = true;
        try {
            t.setNoDamageTicks(0);          // sonst schluckt die Unverwundbarkeit nach einem Treffer Folgetreffer (3er-Swipe)
            t.damage(schaden, owner);
        } finally {
            faehigkeit = false;
        }
    }

    private void ton(Location l, Sound s, float vol, float pitch) {
        l.getWorld().playSound(l, s, vol, pitch);
    }

    private void later(long ticks, Runnable r) {
        w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), r, ticks);
    }

    private static void mod(LivingEntity e, Attribute a, NamespacedKey key, double wert, AttributeModifier.Operation op) {
        AttributeInstance ai = e.getAttribute(a);
        if (ai == null) return;
        ai.removeModifier(key);
        if (wert != 0) ai.addModifier(new AttributeModifier(key, wert, op, EquipmentSlotGroup.ANY));
    }

    private static void unmod(LivingEntity e, Attribute a, NamespacedKey key) {
        AttributeInstance ai = e.getAttribute(a);
        if (ai != null) ai.removeModifier(key);
    }

    private boolean klickBlock(PlayerInteractEvent e) {
        return e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable() && !e.getPlayer().isSneaking();
    }

    // ---------- Takt (alle 0,5 s) ----------

    private void takt() {
        tick++;
        if (tick % 4 == 0)          // alte Stücke bekommen die neue Beschreibung
            for (Player pl : w.plugin().getServer().getOnlinePlayers()) w.aktualisiere(pl.getInventory().getItemInMainHand());
        // Besitzer der Drachenklinge suchen
        Player halter = null;
        for (Player p : Bukkit.getOnlinePlayers()) if (w.hatKlinge(p)) halter = p;
        if (halter != null && !halter.getUniqueId().equals(w.besitzer)) {
            w.besitzer = halter.getUniqueId();
            w.kills = 0;
            w.herzen = 0;
            w.ult = 0;
            w.save();
            Msg.send(halter, "<#E01E2E><b>DRACHENKLINGE</b> <dark_gray>▶ <gray>Das Artefakt des Drachenreichs gehört jetzt dir. "
                    + "Jeder Kill gibt ein Herz. Alle 10 Minuten verrät dich ein Lichtstrahl.");
            ton(halter.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 0.8f);
        }
        if (halter == null && w.besitzer != null) {
            Player alt = Bukkit.getPlayer(w.besitzer);
            if (alt != null) {          // online, hat sie aber nicht mehr (weggelegt, verloren)
                unmod(alt, Attribute.MAX_HEALTH, kHerzen);
                w.besitzer = null;
                w.kills = 0;
                w.herzen = 0;
                w.save();
            }
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            boolean hatHerzen = halter != null && p.equals(halter) && w.aktiv(p) && w.herzen > 0;
            if (hatHerzen) mod(p, Attribute.MAX_HEALTH, kHerzen, 2.0 * w.herzen, AttributeModifier.Operation.ADD_NUMBER);
            else unmod(p, Attribute.MAX_HEALTH, kHerzen);
        }
        Player hammer = null, kraft = null, enderT = null;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (w.hat(p, Typ.HAMMER)) hammer = p;
            if (w.hat(p, Typ.KRAFTSCHWERT)) kraft = p;
            if (w.hat(p, Typ.ENDERSCHWERT)) enderT = p;
        }
        // Symbole in der Locator-Bar (Luca 20.12.): Drachenklinge = Totenkopf, Götterhammer = blutende Krone,
        // Kraftschwert = roter Totenkopf mit Krone. Trägt einer mehrere, zählt die Klinge vor dem Schwert vor dem Hammer.
        Map<UUID, String> soll = new HashMap<>();
        // Enderschwert (21.12.): Standard-Symbol in Lila, solange es im Inventar ist
        if (enderT != null && w.aktiv(enderT)) soll.put(enderT.getUniqueId(), "default|B04DFF");
        if (hammer != null && w.aktiv(hammer)) soll.put(hammer.getUniqueId(), "kuby:krone_blut");
        if (kraft != null && w.aktiv(kraft)) soll.put(kraft.getUniqueId(), "kuby:totenkopf_krone");
        if (halter != null && w.aktiv(halter)) soll.put(halter.getUniqueId(), "kuby:totenkopf");
        for (var it = wegpunkte.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (e.getValue().equals(soll.get(e.getKey()))) continue;
            Player alt = Bukkit.getPlayer(e.getKey());
            if (alt != null && !soll.containsKey(e.getKey())) {
                konsole("waypoint modify " + alt.getName() + " style reset");
                konsole("waypoint modify " + alt.getName() + " color reset");
            }
            it.remove();
        }
        for (var e : soll.entrySet()) {
            if (wegpunkte.containsKey(e.getKey())) continue;
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) continue;
            String[] sc = e.getValue().split("\\|");
            konsole("waypoint modify " + p.getName() + " style " + ("default".equals(sc[0]) ? "reset" : "set " + sc[0]));
            konsole("waypoint modify " + p.getName() + " color hex " + (sc.length > 1 ? sc[1] : "FFFFFF"));
            wegpunkte.put(e.getKey(), e.getValue());
        }
        // Götterhammer: der Träger leuchtet rot (Farbe über ein Team auf dem Scoreboard jedes Zuschauers)
        UUID glowSoll = hammer != null && w.aktiv(hammer) ? hammer.getUniqueId() : null;
        if (!java.util.Objects.equals(glowSoll, glowend) && glowend != null) {
            Player alt = Bukkit.getPlayer(glowend);
            if (alt != null) alt.setGlowing(false);
        }
        glowend = glowSoll;
        if (hammer != null && glowSoll != null) hammer.setGlowing(true);
        glowTeams(glowSoll == null ? null : hammer.getName());
        // Lichtstrahl alle 10 Minuten: Drachenklinge golden, Kraftschwert rot (5 Minuten versetzt)
        if (halter != null && w.aktiv(halter) && tick % 1200 == 0) lichtstrahl(halter, false);
        if (kraft != null && w.aktiv(kraft) && tick % 1200 == 600) lichtstrahl(kraft, true);
        if (enderT != null && w.aktiv(enderT) && tick % 1200 == 300) lichtstrahl(enderT, Enderschwert.LILA, Enderschwert.HELL, "<#B04DFF><b>ENDERSCHWERT</b>");
        // Anzeige und Passiv je Spieler
        if (tick % 2 == 0) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                Typ t = w.inHand(p);
                if (t == null) continue;
                if (!w.aktiv(p)) {
                    bar(p, "<gray>Legendäre Waffen wirken nur im SMP (nicht im Duell).");
                    continue;
                }
                switch (t) {
                    case DRACHENKLINGE -> {
                        boolean u = ultBis.getOrDefault(p.getUniqueId(), 0L) > now();
                        bar(p, "<#E01E2E>❤ +" + w.herzen + " <dark_gray>| " + status(p, "swipe", "Swipe") + " <dark_gray>| "
                                + status(p, "punisher", "Punisher") + " <dark_gray>| "
                                + (u ? "<#FF3A3A><b>ULT AKTIV</b>" : w.ult >= Waffen.ULT_KILLS ? "<#FF3A3A>Ult bereit [F]" : "<gray>Ult " + w.ult + "/" + Waffen.ULT_KILLS));
                    }
                    case HAMMER -> {
                        bar(p, status(p, "slam", "God Slam") + " <dark_gray>| " + status(p, "jump", "Super Jump") + " <dark_gray>| "
                                + (rage.contains(p.getUniqueId()) ? "<#7FC8FF><b>THORS RAGE</b>" : status(p, "rage", "Thors Rage")));
                        for (Entity e : p.getNearbyEntities(16, 10, 16))
                            if (e instanceof Player t2 && feind(p, t2))
                                t2.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 30, 0, true, false, false));
                    }
                    case KRAFTSCHWERT -> bar(p, status(p, "spiral", "Spiral Defence") + " <dark_gray>| <#FF9A3D>Mace Dominance");
                    case ENDERSCHWERT -> bar(p, ender.anzeige(p));
                }
            }
        }
        if (tick % 120 == 0) maceTreffer.values().removeIf(t -> now() - t > 20_000);
    }

    private String status(Player p, String key, String name) {
        int r = rest(p, key);
        return r == 0 ? "<#7FE08A>" + name + " ✔" : "<gray>" + name + " " + r + "s";
    }

    private void konsole(String cmd) {
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        } catch (RuntimeException ignored) {
            // ohne Waypoint-Befehl (ältere Version) einfach ohne Symbol
        }
    }

    // ---------- Lichtstrahl ----------

    private void glowTeams(String name) {
        Set<org.bukkit.scoreboard.Scoreboard> boards = new HashSet<>();
        boards.add(Bukkit.getScoreboardManager().getMainScoreboard());
        for (Player o : Bukkit.getOnlinePlayers()) boards.add(o.getScoreboard());
        for (var sb : boards) {
            org.bukkit.scoreboard.Team t = sb.getTeam(GLOW_TEAM);
            if (name == null) {
                if (t != null) t.unregister();
                continue;
            }
            if (t == null) {
                t = sb.registerNewTeam(GLOW_TEAM);
                t.color(net.kyori.adventure.text.format.NamedTextColor.RED);
            }
            for (String e : new ArrayList<>(t.getEntries())) if (!e.equals(name)) t.removeEntry(e);
            if (!t.hasEntry(name)) t.addEntry(name);
        }
    }

    private void lichtstrahl(Player p, boolean rot) {
        if (rot) lichtstrahl(p, WaffenFx.ROT, WaffenFx.HELLROT, "<#FF3A3A><b>KRAFTSCHWERT</b>");
        else lichtstrahl(p, WaffenFx.GOLD, WaffenFx.HELLGOLD, "<#FFC83A><b>DRACHENKLINGE</b>");
    }

    private void lichtstrahl(Player p, org.bukkit.Color farbe, org.bukkit.Color hell, String titel) {
        Location mitte = p.getLocation().clone();
        mitte.setY(Math.floor(mitte.getY()) + 0.05);
        for (Player o : Bukkit.getOnlinePlayers())
            if (w.aktiv(o)) Msg.send(o, titel + " <dark_gray>▶ <gray>Ein Lichtstrahl verrät <white>"
                    + p.getName() + "</white> bei <white>X " + mitte.getBlockX() + " / Z " + mitte.getBlockZ() + "</white>!");
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t < 50) {                     // Zirkel wächst auf 3,5 Blöcke
                    double r = 3.5 * t / 50.0;
                    WaffenFx.ring(mitte, r, farbe, 1.4f, 18 + (int) (r * 14));
                    WaffenFx.ring(mitte, r * 0.62, hell, 1.0f, 10 + (int) (r * 8));
                    if (r > 1) runen(mitte, r, t);
                    if (t % 10 == 0) ton(mitte, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.2f, 0.6f + t / 100f);
                } else if (t < 66) {              // sammelt sich unter dem Spieler
                    double r = 3.5 * (1 - (t - 50) / 16.0);
                    WaffenFx.ring(mitte, r, farbe, 1.6f, 30);
                    WaffenFx.p(mitte.clone().add(0, 0.2, 0), Particle.END_ROD, 3, 0.3, 0.02);
                    if (t == 60) ton(mitte, Sound.BLOCK_BEACON_POWER_SELECT, 2f, 0.7f);
                } else if (t < 106) {             // riesiger Lichtstrahl
                    if (t == 66) {
                        for (Player o : Bukkit.getOnlinePlayers())
                            if (w.aktiv(o) && o.getWorld().equals(mitte.getWorld()))
                                o.playSound(o.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 0.6f);
                        ton(mitte, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 1.4f);
                    }
                    for (double y = 0; y < 90; y += 0.8) {
                        Location q = mitte.clone().add(0, y, 0);
                        WaffenFx.dust(q, farbe, 3.2f, 1, 0.25);
                        if (((int) y) % 3 == 0) WaffenFx.dust(q, hell, 2.4f, 1, 0.1);
                    }
                    WaffenFx.p(mitte.clone().add(0, 1, 0), Particle.END_ROD, 6, 0.6, 0.15);
                } else {
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    private static void runen(Location mitte, double r, int t) {
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6 + t * 0.05;
            Location q = mitte.clone().add(Math.cos(a) * r * 0.8, 0.15, Math.sin(a) * r * 0.8);
            WaffenFx.p(q, Particle.ENCHANT, 2, 0.1, 0.3);
        }
    }

    // ---------- Klicks ----------

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (w.alt(hand)) {
            altesStueck(p, hand);
            return;
        }
        Typ t = w.inHand(p);
        if (t == null) return;
        boolean rechts = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
        if (!rechts || klickBlock(e)) return;
        if (!w.aktiv(p)) {
            bar(p, "<gray>Legendäre Waffen wirken nur im SMP (nicht im Duell).");
            return;
        }
        e.setCancelled(true);
        rechtsklick(p, t);
    }

    /** Rechtsklick auf ein Wesen (Tier, Mob, Spieler) löst die Fähigkeit genauso aus wie in die Luft. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(org.bukkit.event.player.PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Typ t = w.inHand(p);
        if (t == null || !w.aktiv(p)) return;
        e.setCancelled(true);
        rechtsklick(p, t);
    }

    private void rechtsklick(Player p, Typ t) {
        Long last = letzterKlick.get(p.getUniqueId());
        if (last != null && now() - last < 150) return;     // Luft- und Wesen-Klick im selben Moment
        letzterKlick.put(p.getUniqueId(), now());
        switch (t) {
            case DRACHENKLINGE -> {
                if (ultBis.getOrDefault(p.getUniqueId(), 0L) > now()) {
                    wurfSichel(p);
                    return;
                }
                if (p.isSneaking()) darkPunisher(p);
                else swipeOfDoom(p);
            }
            case HAMMER -> {
                if (p.isSneaking()) {
                    sneakStart.remove(p.getUniqueId());
                    thorsRage(p);
                } else godSlam(p);
            }
            case KRAFTSCHWERT -> {
                if (p.isSneaking()) darkSprint(p);
                else spiralDefence(p);
            }
            case ENDERSCHWERT -> ender.rechtsklick(p);
        }
    }

    private void altesStueck(Player p, ItemStack hand) {
        p.getInventory().setItemInMainHand(null);
        Msg.send(p, "<gray>Dieses Stück ist zu Staub zerfallen: Es gibt die Waffe nur einmal, und ein neues Stück wurde ausgegeben.");
        ton(p.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 0.6f);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        Typ typ = w.inHand(p);
        if (typ == null) return;
        e.setCancelled(true);
        if (!w.aktiv(p)) return;
        if (typ == Typ.HAMMER) {
            revengeFromTheSky(p);
            return;
        }
        if (typ == Typ.KRAFTSCHWERT) {
            holderOfTheHill(p);
            return;
        }
        if (typ == Typ.ENDERSCHWERT) {
            ender.swap(p);
            return;
        }
        if (ultBis.getOrDefault(p.getUniqueId(), 0L) > now()) return;
        if (w.ult < Waffen.ULT_KILLS && !w.admin(p)) {
            bar(p, "<gray>Endless Swings braucht " + Waffen.ULT_KILLS + " Kills (" + w.ult + "/" + Waffen.ULT_KILLS + ").");
            return;
        }
        w.ult = 0;
        w.save();
        ultBis.put(p.getUniqueId(), now() + 10_000);
        p.showTitle(Title.title(mm.deserialize("<#E01E2E><b>ENDLESS SWINGS</b>"), mm.deserialize("<gray>Schwingen und Rechtsklick")));
        ton(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.6f);
        ton(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.6f, 1.6f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead() || ultBis.getOrDefault(p.getUniqueId(), 0L) <= now()) {
                    cancel();
                    return;
                }
                Location l = p.getLocation().add(0, 1, 0);
                for (int i = 0; i < 3; i++) {
                    double a = t * 0.3 + i * Math.PI * 2 / 3;
                    WaffenFx.dunkleSpur(l.clone().add(Math.cos(a) * 0.9, Math.sin(t * 0.2) * 0.6, Math.sin(a) * 0.9), false);
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 2L);
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent e) {
        if (e.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Player p = e.getPlayer();
        if (w.inHand(p) == Typ.KRAFTSCHWERT && gottBis.getOrDefault(p.getUniqueId(), 0L) > now() && w.aktiv(p)) {
            Long last = gottSchlag.get(p.getUniqueId());
            if (last != null && now() - last < 350) return;
            gottSchlag.put(p.getUniqueId(), now());
            double kipp = ThreadLocalRandom.current().nextDouble(-40, 40);
            einSwipe(p, kipp, ThreadLocalRandom.current().nextBoolean(), true);
            return;
        }
        if (w.inHand(p) != Typ.DRACHENKLINGE || ultBis.getOrDefault(p.getUniqueId(), 0L) <= now() || !w.aktiv(p)) return;
        bleibendeSpur(p);
    }

    // ---------- Drachenklinge ----------

    /** Swipe of Doom: drei Schwünge hintereinander (Luca 20.12.), je 4 Schaden und 2 s Feuer. */
    private void swipeOfDoom(Player p) {
        Integer r = cd(p, "swipe", 12);
        if (r != null) {
            bar(p, "<gray>Swipe of Doom in " + r + " s");
            return;
        }
        double[][] schwuenge = {{-18, 1}, {22, -1}, {62, 1}};    // Neigung, Richtung (links nach rechts / zurück)
        for (int i = 0; i < 3; i++) {
            double[] s = schwuenge[i];
            later(i * 7L, () -> {
                if (p.isOnline() && !p.isDead() && w.inHand(p) == Typ.DRACHENKLINGE) einSwipe(p, s[0], s[1] < 0, false);
            });
        }
    }

    /** Ein Schwung: blau = schwarz-elektroblau (Holder of the Hill, 5 Schaden, kein Feuer), sonst Drachenklinge. */
    private void einSwipe(Player p, double kipp, boolean rueckwaerts, boolean blau) {
        Location eye = p.getEyeLocation().subtract(0, 0.35, 0);
        List<Location> punkte = WaffenFx.bogen(eye, 70, 1.0, 4.6, kipp, 26);
        if (rueckwaerts) java.util.Collections.reverse(punkte);
        ton(eye, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, blau ? 0.8f : 0.5f);
        if (blau) {
            ton(eye, Sound.ENTITY_BREEZE_SHOOT, 1f, 0.6f);
            ton(eye, Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.8f);
        } else {
            ton(eye, Sound.ENTITY_BLAZE_SHOOT, 1f, 0.55f);
            ton(eye, Sound.ENTITY_WITHER_SHOOT, 0.5f, 0.6f);
            ton(eye, Sound.BLOCK_FIRE_AMBIENT, 1.5f, 0.6f);
        }
        // die Spur läuft in 4 Ticks über den Bogen (sieht wie ein Schwung aus)
        int n = punkte.size();
        for (int s = 0; s < 4; s++) {
            int von = n * s / 4, bis = n * (s + 1) / 4;
            later(s, () -> {
                for (int i = von; i < bis; i++) {
                    if (blau) WaffenFx.blaueSpur(punkte.get(i), true);
                    else WaffenFx.dunkleSpur(punkte.get(i), true);
                }
            });
        }
        Vector dir = eye.getDirection().setY(0).normalize();
        for (Entity e : p.getNearbyEntities(5, 3, 5)) {
            if (!feind(p, e)) continue;
            Vector to = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
            if (to.lengthSquared() > 25 || (to.lengthSquared() > 0.5 && to.normalize().dot(dir) < Math.cos(Math.toRadians(72)))) continue;
            LivingEntity le = (LivingEntity) e;
            treffen(p, le, blau ? 5 : 4);
            if (!blau) le.setFireTicks(Math.max(le.getFireTicks(), 40));
            WaffenFx.treffer(le.getLocation().add(0, 1, 0), blau ? WaffenFx.ELEKTRO : WaffenFx.BLUT);
        }
    }

    private void darkPunisher(Player p) {
        Integer r = cd(p, "punisher", 30);
        if (r != null) {
            bar(p, "<gray>Dark Punisher in " + r + " s");
            return;
        }
        laedt.add(p.getUniqueId());
        ton(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 0.5f);
        ton(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 1f, 1.2f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead()) {
                    laedt.remove(p.getUniqueId());
                    cancel();
                    return;
                }
                Location l = p.getLocation();
                if (t < 24) {                   // Aufladen: rote Spirale nach oben
                    for (int i = 0; i < 2; i++) {
                        double a = t * 0.5 + i * Math.PI;
                        WaffenFx.dust(l.clone().add(Math.cos(a) * 1.1, t * 0.09, Math.sin(a) * 1.1), WaffenFx.ROT, 1.5f, 1, 0);
                        WaffenFx.dust(l.clone().add(Math.cos(a + 0.4) * 1.1, t * 0.09, Math.sin(a + 0.4) * 1.1), WaffenFx.SCHWARZ, 1.2f, 1, 0);
                    }
                    t++;
                    return;
                }
                cancel();
                laedt.remove(p.getUniqueId());
                List<LivingEntity> ziele = new ArrayList<>();
                for (Entity e : p.getNearbyEntities(14, 8, 14)) if (feind(p, e)) ziele.add((LivingEntity) e);
                // Spieler zuerst, dann die nächsten Mobs
                ziele.sort(Comparator.comparing((LivingEntity z) -> !(z instanceof Player)).thenComparingDouble(z -> z.getLocation().distanceSquared(l)));
                if (ziele.size() > 2) ziele = ziele.subList(0, 2);
                if (ziele.isEmpty()) {          // niemand da: die Blitze schlagen vor dem Spieler ein
                    Vector d = l.getDirection().setY(0).normalize();
                    for (int i = 0; i < 3; i++) {
                        Location at = l.clone().add(d.clone().multiply(4 + i * 2.5));
                        later(i * 5L, () -> blitzEinschlag(p, at, null));
                    }
                    return;
                }
                for (LivingEntity z : ziele)
                    for (int i = 0; i < 3; i++) later(i * 6L, () -> {
                        if (!z.isValid() || z.isDead()) return;
                        Location at = z.getLocation().add(ThreadLocalRandom.current().nextDouble(-0.8, 0.8), 0,
                                ThreadLocalRandom.current().nextDouble(-0.8, 0.8));
                        blitzEinschlag(p, at, z);
                    });
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    private void blitzEinschlag(Player p, Location at, LivingEntity ziel) {
        WaffenFx.roterBlitz(at);
        fx.reissen(at, 2.0, 2, 0.9, 12);
        ton(at, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);
        if (ziel != null && feind(p, ziel)) treffen(p, ziel, 3);
    }

    /** Ult: Schwung-Spur, die 3 s stehen bleibt und alles verletzt, was sie berührt. */
    private void bleibendeSpur(Player p) {
        Location eye = p.getEyeLocation().subtract(0, 0.3, 0);
        double kipp = ThreadLocalRandom.current().nextDouble(-35, 35);
        List<Location> punkte = WaffenFx.bogen(eye, 65, 1.0, 4.2, kipp, 20);
        ton(eye, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.6f);
        ton(eye, Sound.ENTITY_BLAZE_SHOOT, 0.5f, 0.7f);
        Map<UUID, Long> getroffen = new HashMap<>();
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t > 60 || !p.isOnline()) {
                    cancel();
                    return;
                }
                if (t % 3 == 0) for (Location l : punkte) WaffenFx.dunkleSpur(l, false);
                if (t % 2 == 0) for (Entity e : eye.getWorld().getNearbyEntities(punkte.get(punkte.size() / 2), 5, 4, 5)) {
                    if (!feind(p, e) || getroffen.getOrDefault(e.getUniqueId(), 0L) > now()) continue;
                    Location c = e.getLocation().add(0, 1, 0);
                    for (Location l : punkte)
                        if (l.distanceSquared(c) < 1.3) {
                            getroffen.put(e.getUniqueId(), now() + 600);
                            treffen(p, (LivingEntity) e, 4);
                            break;
                        }
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    /** Ult: Sichel fliegt Richtung Fadenkreuz; Treffer = Schaden und Drain (stiehlt Leben, Wither). */
    private void wurfSichel(Player p) {
        if (ultWurf.getOrDefault(p.getUniqueId(), 0L) > now()) return;
        ultWurf.put(p.getUniqueId(), now() + 700);
        Location start = p.getEyeLocation().subtract(0, 0.2, 0);
        Vector dir = start.getDirection().normalize();
        Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vector(1, 0, 0);
        Vector rechts = right.normalize();
        ton(start, Sound.ENTITY_WITHER_SHOOT, 1f, 0.8f);
        ton(start, Sound.ITEM_TRIDENT_THROW, 1f, 0.5f);
        Set<UUID> getroffen = new HashSet<>();
        new BukkitRunnable() {
            int t = 0;
            final Location pos = start.clone();

            @Override
            public void run() {
                if (t > 18 || !p.isOnline()) {
                    cancel();
                    return;
                }
                pos.add(dir.clone().multiply(1.3));
                if (pos.getBlock().getType().isSolid()) {
                    WaffenFx.p(pos, Particle.LARGE_SMOKE, 10, 0.4, 0.02);
                    cancel();
                    return;
                }
                for (int i = -5; i <= 5; i++) {
                    double s = i / 5.0;
                    Location q = pos.clone().add(rechts.clone().multiply(s * 1.3)).add(dir.clone().multiply(-s * s * 0.7));
                    WaffenFx.dunkleSpur(q, true);
                }
                for (Entity e : pos.getWorld().getNearbyEntities(pos, 1.6, 1.6, 1.6)) {
                    if (!feind(p, e) || !getroffen.add(e.getUniqueId())) continue;
                    LivingEntity le = (LivingEntity) e;
                    treffen(p, le, 6);
                    le.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0, true, true, true));
                    var max = p.getAttribute(Attribute.MAX_HEALTH);
                    if (max != null) p.setHealth(Math.min(max.getValue(), p.getHealth() + 2));
                    WaffenFx.dust(le.getLocation().add(0, 1, 0), WaffenFx.ROT, 1.6f, 12, 0.35);
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    /** Passiv: Der Besitzer stirbt. 5 s Warnung, dann 8 s eine Welle aus Blitzen bis 16 Blöcke. */
    private void lastPunish(Location mitte, int kills, String name) {
        double radius = 16;
        double schaden = Math.min(12, 3 + kills * 0.5);
        for (Player o : mitte.getWorld().getPlayers())
            if (o.getLocation().distanceSquared(mitte) < 26 * 26 && w.aktiv(o))
                o.showTitle(Title.title(mm.deserialize("<#E01E2E><b>LAST PUNISH</b>"),
                        mm.deserialize("<gray>Die Drachenklinge rächt " + name + ". Lauf!")));
        ton(mitte, Sound.ENTITY_ENDER_DRAGON_GROWL, 3f, 0.5f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t < 100) {                  // Warnung: roter Kreis, Countdown
                    WaffenFx.ring(mitte, radius, WaffenFx.ROT, 2f, 90);
                    WaffenFx.ring(mitte, radius * (t % 20) / 20.0, WaffenFx.DUNKELROT, 1.4f, 40);
                    if (t % 20 == 0) {
                        int s = 5 - t / 20;
                        for (Player o : mitte.getWorld().getPlayers())
                            if (o.getLocation().distanceSquared(mitte) < 26 * 26)
                                o.sendActionBar(mm.deserialize("<#E01E2E><b>LAST PUNISH in " + s + "</b>"));
                        ton(mitte, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 3f, 0.5f);
                    }
                } else if (t < 260) {           // 8 s Welle, wächst linear
                    double r = radius * (t - 100) / 160.0;
                    if (t % 2 == 0) for (int i = 0; i < 3; i++) {
                        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
                        double rr = Math.max(0.5, r - ThreadLocalRandom.current().nextDouble(2));
                        Location at = mitte.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                        WaffenFx.roterBlitz(at);
                        if (i == 0) fx.reissen(at, 1.6, 2, 1.1, 6);
                    }
                    WaffenFx.ring(mitte, r, WaffenFx.ROT, 2f, 20 + (int) (r * 8));
                    if (t % 20 == 0) for (Player o : mitte.getWorld().getPlayers()) {
                        if (o.getLocation().distanceSquared(mitte) > r * r || !w.aktiv(o)) continue;
                        if (o.getGameMode() == GameMode.CREATIVE || o.getGameMode() == GameMode.SPECTATOR) continue;
                        faehigkeit = true;
                        try {
                            o.damage(schaden);
                        } finally {
                            faehigkeit = false;
                        }
                    }
                } else {
                    cancel();
                    return;
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    // ---------- Götterhammer ----------

    /**
     * God Slam (Luca 20.12.: „mächtig genug, Berge zu spalten“): Hammer hebt sich, Blitz in den Träger, dann Einschlag
     * mit Blitzring, echtem Krater (Radius 6) und einer Erdspalte 14 Blöcke in Blickrichtung. 8 Schaden im Kreis, 6 an
     * der Spalte, Gegner fliegen hoch.
     */
    private void godSlam(Player p) {
        Integer r = cd(p, "slam", 20);
        if (r != null) {
            bar(p, "<gray>God Slam in " + r + " s");
            return;
        }
        Location start = p.getLocation();
        ton(start, Sound.ITEM_TRIDENT_THUNDER, 1.5f, 0.6f);
        ton(start, Sound.BLOCK_BEACON_POWER_SELECT, 1.2f, 1.6f);
        // Aufladen: Funken sammeln sich am Hammer, ein Blitz fährt in den Träger
        for (int i = 0; i < 8; i++) {
            int ii = i;
            later(i, () -> {
                Location l = p.getLocation().add(0, 2.2, 0);
                for (int k = 0; k < 4; k++) {
                    double a = ii * 0.8 + k * Math.PI / 2;
                    WaffenFx.dust(l.clone().add(Math.cos(a) * (1.8 - ii * 0.2), -ii * 0.1, Math.sin(a) * (1.8 - ii * 0.2)), WaffenFx.DONNER, 1.6f, 1, 0);
                }
                WaffenFx.p(l, Particle.ELECTRIC_SPARK, 6, 0.3, 0.1);
            });
        }
        later(8L, () -> {
            if (!p.isOnline() || p.isDead()) return;
            Location m = p.getLocation();
            WaffenFx.goldBlitz(m);
            ton(m, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, 0.5f);
            ton(m, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
            ton(m, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 0.8f);
            fx.reissen(m, 6, 3, 1.3, 90);
            WaffenFx.p(m.clone().add(0, 0.3, 0), Particle.EXPLOSION_EMITTER, 1, 0, 0);
            for (int s = 0; s < 8; s++) {
                int ss = s;
                later(s, () -> {
                    WaffenFx.ring(m, 0.8 + ss * 0.8, WaffenFx.DONNER, 2f, 26 + ss * 7);
                    WaffenFx.ring(m, 0.5 + ss * 0.8, WaffenFx.HELLGOLD, 1.4f, 18 + ss * 6);
                });
            }
            // Blitzring: 8 Blitze um den Krater; steht ein Gegner in 10 Blöcken, schlägt der Blitz genau bei ihm ein
            List<LivingEntity> nahe = ziele(p, 10, 8);
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8;
                Location ring = m.clone().add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
                LivingEntity z = i < nahe.size() ? nahe.get(i) : null;
                later(2L + i * 2L, () -> {
                    if (z != null && z.isValid() && !z.isDead()) {
                        WaffenFx.goldBlitz(z.getLocation());
                        treffen(p, z, 3);
                    } else WaffenFx.goldBlitz(ring);
                });
            }
            Set<UUID> getroffen = new HashSet<>();
            for (Entity e : p.getNearbyEntities(6, 4, 6)) {
                if (!feind(p, e) || e.getLocation().distanceSquared(m) > 36) continue;
                getroffen.add(e.getUniqueId());
                treffen(p, (LivingEntity) e, 8);
                Vector out = e.getLocation().toVector().subtract(m.toVector()).setY(0);
                if (out.lengthSquared() < 0.01) out = new Vector(0.1, 0, 0);
                e.setVelocity(out.normalize().multiply(1.2).setY(1.3));
            }
            erdspalte(p, m, getroffen);
        });
    }

    /** Erdspalte: reißt Schritt für Schritt den Boden in Blickrichtung auf, mit Blitzen entlang der Spalte. */
    private void erdspalte(Player p, Location m, Set<UUID> getroffen) {
        Vector d = m.getDirection().setY(0);
        if (d.lengthSquared() < 1e-3) d = new Vector(1, 0, 0);
        Vector dir = d.normalize();
        new BukkitRunnable() {
            int i = 3;

            @Override
            public void run() {
                if (i > 16 || !p.isOnline()) {
                    cancel();
                    return;
                }
                Location at = m.clone().add(dir.clone().multiply(i));
                fx.reissen(at, 1.3, 4, 1.4, 9);
                WaffenFx.p(at.clone().add(0, 0.5, 0), Particle.ELECTRIC_SPARK, 10, 0.6, 0.15);
                if (i % 4 == 0) WaffenFx.goldBlitz(at);
                ton(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 0.9f + i * 0.02f);
                for (Entity e : at.getWorld().getNearbyEntities(at, 1.8, 3, 1.8)) {
                    if (!feind(p, e) || !getroffen.add(e.getUniqueId())) continue;
                    treffen(p, (LivingEntity) e, 6);
                    e.setVelocity(new Vector(0, 1.2, 0));
                }
                i++;
            }
        }.runTaskTimer(w.plugin(), 2L, 1L);
    }

    private void thorsRage(Player p) {
        if (rage.contains(p.getUniqueId())) return;
        Integer r = cd(p, "rage", 45);
        if (r != null) {
            bar(p, "<gray>Thors Rage in " + r + " s");
            return;
        }
        rage.add(p.getUniqueId());
        mod(p, Attribute.ARMOR, kRageRuestung, -1.0, AttributeModifier.Operation.ADD_SCALAR);
        mod(p, Attribute.ARMOR_TOUGHNESS, kRageRuestung, -1.0, AttributeModifier.Operation.ADD_SCALAR);
        mod(p, Attribute.ATTACK_SPEED, kRageTempo, -0.35, AttributeModifier.Operation.ADD_SCALAR);
        mod(p, Attribute.ENTITY_INTERACTION_RANGE, kRageReichweite, 1.5, AttributeModifier.Operation.ADD_NUMBER);
        p.showTitle(Title.title(mm.deserialize("<#7FC8FF><b>THORS RAGE</b>"), mm.deserialize("<gray>Ohne Rüstung, aber mit Donner")));
        ton(p.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 2f, 0.8f);
        WaffenFx.goldBlitz(p.getLocation());
        fx.reissen(p.getLocation(), 3, 1, 0.8, 20);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t >= 160 || !p.isOnline() || p.isDead()) {
                    rageEnde(p);
                    cancel();
                    return;
                }
                WaffenFx.p(p.getLocation().add(0, 1, 0), Particle.ELECTRIC_SPARK, 4, 0.5, 0.05);
                if (t % 3 == 0) {                // Blitze zucken um den Träger
                    double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
                    Location l = p.getLocation().add(Math.cos(a) * 1.2, 2.4, Math.sin(a) * 1.2);
                    for (int k = 0; k < 5; k++) WaffenFx.dust(l.clone().add(0, -k * 0.45, 0).add(ThreadLocalRandom.current().nextDouble(-0.2, 0.2), 0, 0), WaffenFx.DONNER, 1.2f, 1, 0);
                }
                if (t % 16 == 0) {               // alle 0,8 s: Blitze auf bis zu 3 Gegner, sonst in die Umgebung
                    List<LivingEntity> ziele = new ArrayList<>();
                    for (Entity e : p.getNearbyEntities(12, 8, 12)) if (feind(p, e)) ziele.add((LivingEntity) e);
                    ziele.sort(Comparator.comparing((LivingEntity z) -> !(z instanceof Player)).thenComparingDouble(z -> z.getLocation().distanceSquared(p.getLocation())));
                    if (ziele.isEmpty()) {
                        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2), rr = ThreadLocalRandom.current().nextDouble(3, 9);
                        Location at = p.getLocation().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                        WaffenFx.goldBlitz(at);
                        fx.reissen(at, 1.8, 2, 1.0, 10);
                    }
                    for (int i = 0; i < Math.min(3, ziele.size()); i++) {
                        LivingEntity z = ziele.get(i);
                        WaffenFx.goldBlitz(z.getLocation());
                        fx.reissen(z.getLocation(), 1.5, 2, 0.9, 8);
                        treffen(p, z, 4);
                        z.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, true, true, true));
                        mod(z, Attribute.ARMOR, kBruch, -0.3, AttributeModifier.Operation.ADD_SCALAR);
                        later(120L, () -> unmod(z, Attribute.ARMOR, kBruch));
                    }
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    private void rageEnde(Player p) {
        rage.remove(p.getUniqueId());
        unmod(p, Attribute.ARMOR, kRageRuestung);
        unmod(p, Attribute.ARMOR_TOUGHNESS, kRageRuestung);
        unmod(p, Attribute.ATTACK_SPEED, kRageTempo);
        unmod(p, Attribute.ENTITY_INTERACTION_RANGE, kRageReichweite);
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent e) {
        Player p = e.getPlayer();
        if (w.inHand(p) != Typ.HAMMER || !w.aktiv(p)) {
            sneakStart.remove(p.getUniqueId());
            return;
        }
        if (e.isSneaking()) {
            if (!p.isOnGround() || rest(p, "jump") > 0) return;
            sneakStart.put(p.getUniqueId(), now());
            new BukkitRunnable() {
                int t = 0;

                @Override
                public void run() {
                    Long s = sneakStart.get(p.getUniqueId());
                    if (s == null || !p.isOnline() || !p.isSneaking()) {
                        cancel();
                        return;
                    }
                    boolean voll = now() - s >= 1500;
                    WaffenFx.ring(p.getLocation(), voll ? 1.2 : 0.4 + (now() - s) / 1500.0 * 0.8, voll ? WaffenFx.HELLGOLD : WaffenFx.DONNER, 1.1f, 14);
                    if (voll && t % 4 == 0) WaffenFx.p(p.getLocation().add(0, 0.2, 0), Particle.ELECTRIC_SPARK, 4, 0.4, 0.05);
                    t++;
                }
            }.runTaskTimer(w.plugin(), 0L, 2L);
            return;
        }
        Long s = sneakStart.remove(p.getUniqueId());
        if (s == null || now() - s < 1500) return;
        if (cd(p, "jump", 12) != null) return;
        ton(p.getLocation(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.5f, 0.7f);
        later(6L, () -> {           // kleine Verzögerung, damit es nicht aus Versehen passiert
            if (!p.isOnline() || p.isDead() || w.inHand(p) != Typ.HAMMER) return;
            Vector d = p.getLocation().getDirection().setY(0);
            if (d.lengthSquared() > 0) d.normalize().multiply(0.5);
            p.setVelocity(d.setY(2.0));
            WaffenFx.goldBlitz(p.getLocation());
            fx.reissen(p.getLocation(), 2.5, 2, 0.9, 16);
            ton(p.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 1.5f, 0.8f);
            sturz.put(p.getUniqueId(), now() + 12_000);
        });
    }

    /** Landung nach dem Super Jump: Himmelssturz (Blitz, Krater Radius 4, 6 Schaden), dafür kein Fallschaden. */
    private void himmelssturz(Player p) {
        Location m = p.getLocation();
        WaffenFx.goldBlitz(m);
        ton(m, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3f, 0.6f);
        ton(m, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.8f);
        fx.reissen(m, 4, 2, 1.1, 45);
        WaffenFx.ring(m, 4, WaffenFx.DONNER, 2f, 40);
        for (Entity e : p.getNearbyEntities(4, 3, 4)) {
            if (!feind(p, e) || e.getLocation().distanceSquared(m) > 16) continue;
            treffen(p, (LivingEntity) e, 6);
            Vector out = e.getLocation().toVector().subtract(m.toVector()).setY(0);
            if (out.lengthSquared() < 0.01) out = new Vector(0.1, 0, 0);
            e.setVelocity(out.normalize().multiply(0.9).setY(0.9));
        }
    }

    // ---------- Kraftschwert ----------

    private void spiralDefence(Player p) {
        Integer r = cd(p, "spiral", 20);
        if (r != null) {
            bar(p, "<gray>Spiral Defence in " + r + " s");
            return;
        }
        ton(p.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 1.2f, 1.2f);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (t >= 80 || !p.isOnline() || p.isDead()) {
                    cancel();
                    return;
                }
                Location c = p.getLocation().add(0, 1, 0);
                // sechs Klingen jagen auf einer Kugel um den Spieler (Spirale hoch und runter, Luca 20.12.: schneller, mehr)
                for (int k = 0; k < 6; k++) {
                    double richtung = k % 2 == 0 ? 1 : -1;     // drei rechts herum, drei links herum
                    double phase = richtung * t * 0.62 + k * Math.PI / 3;
                    double hoehe = Math.sin(t * 0.2 + k * 1.1) * 0.95;
                    double ring = Math.sqrt(1 - hoehe * hoehe) * 2.8;
                    for (int s = 0; s < 6; s++) {
                        double a = phase - richtung * s * 0.11;
                        Location q = c.clone().add(Math.cos(a) * ring, hoehe * 2.8 * 0.6, Math.sin(a) * ring);
                        WaffenFx.dust(q, s == 0 ? WaffenFx.HELLGOLD : s < 3 ? WaffenFx.GOLD : WaffenFx.ORANGE, s == 0 ? 1.7f : 1.2f - s * 0.08f, 1, 0);
                    }
                    if (t % 2 == k % 2) WaffenFx.p(c.clone().add(Math.cos(phase) * ring, hoehe * 1.7, Math.sin(phase) * ring), Particle.SWEEP_ATTACK, 1, 0, 0);
                }
                if (t % 3 == 0) WaffenFx.p(c, Particle.CRIT, 6, 1.4, 0.3);
                if (t % 4 == 0) ton(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.6f, 1.1f + (t % 8) * 0.06f);
                if (t % 10 == 0) {
                    ton(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.3f);
                    for (Entity e : p.getNearbyEntities(3.3, 3, 3.3)) {
                        if (e instanceof Projectile pr && !(p.equals(pr.getShooter()))) {
                            WaffenFx.p(e.getLocation(), Particle.CRIT, 6, 0.2, 0.1);
                            e.remove();
                            continue;
                        }
                        if (!feind(p, e)) continue;
                        treffen(p, (LivingEntity) e, 3);
                        WaffenFx.treffer(e.getLocation().add(0, 1, 0), WaffenFx.HELLGOLD);
                        Vector out = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
                        if (out.lengthSquared() > 0.01) e.setVelocity(out.normalize().multiply(0.7).setY(0.3));
                    }
                }
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    /** Nächste Gegner: Spieler zuerst, dann Mobs, höchstens max. */
    private List<LivingEntity> ziele(Player p, double r, int max) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r * 0.6, r))
            if (feind(p, e) && e.getLocation().distanceSquared(p.getLocation()) <= r * r) out.add((LivingEntity) e);
        out.sort(Comparator.comparing((LivingEntity z) -> !(z instanceof Player)).thenComparingDouble(z -> z.getLocation().distanceSquared(p.getLocation())));
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    /**
     * Dark Sprint (Luca 20.12.): Der Träger wird zu Nebel und gleitet in 5 Ticks bis zu 9 Blöcke weit, durch Gegner
     * hindurch (je 4 Schaden, Dunkelheit 2 s). 2 Ladungen, beide sind 15 s nach dem ersten Dash wieder da.
     */
    private void darkSprint(Player p) {
        UUID id = p.getUniqueId();
        if (sprintVoll.getOrDefault(id, 0L) <= now()) sprints.put(id, 2);
        int lad = sprints.getOrDefault(id, 2);
        if (lad <= 0 && !w.admin(p)) {
            bar(p, "<gray>Dark Sprint in " + (int) Math.ceil((sprintVoll.get(id) - now()) / 1000.0) + " s");
            return;
        }
        if (!w.admin(p)) {
            if (lad == 2) sprintVoll.put(id, now() + 15_000);
            sprints.put(id, lad - 1);
            bar(p, "<#9A7BFF>Dark Sprint <gray>· noch " + (lad - 1) + " Ladung" + (lad - 1 == 1 ? "" : "en"));
        }
        Vector dir = p.getEyeLocation().getDirection();
        dir.setY(Math.max(-0.3, Math.min(0.45, dir.getY()))).normalize();
        // Weg bis zum ersten Hindernis (Füße und Kopf müssen frei sein)
        Location start = p.getLocation();
        List<Location> weg = new ArrayList<>();
        for (double s = 0.5; s <= 9.0; s += 0.5) {
            Location q = start.clone().add(dir.clone().multiply(s));
            if (!q.getBlock().isPassable() || !q.clone().add(0, 1, 0).getBlock().isPassable()) break;
            weg.add(q);
        }
        ton(start, Sound.ENTITY_PHANTOM_FLAP, 1.5f, 0.6f);
        ton(start, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.5f);
        ton(start, Sound.PARTICLE_SOUL_ESCAPE, 2f, 0.7f);
        WaffenFx.schattenNebel(start.clone().add(0, 1, 0));
        WaffenFx.p(start.clone().add(0, 1, 0), Particle.SQUID_INK, 12, 0.4, 0.05);
        if (weg.isEmpty()) return;
        p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 8, 0, false, false, false));
        Set<UUID> getroffen = new HashSet<>();
        int n = weg.size();
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead() || t >= 5) {
                    if (p.isOnline()) {
                        p.setFallDistance(0);
                        p.removePotionEffect(PotionEffectType.INVISIBILITY);
                        WaffenFx.p(p.getLocation().add(0, 1, 0), Particle.REVERSE_PORTAL, 25, 0.4, 0.1);
                        ton(p.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1f, 0.8f);
                    }
                    cancel();
                    return;
                }
                int von = n * t / 5, bis = Math.max(von, n * (t + 1) / 5 - 1);
                for (int i = von; i <= bis; i++) {
                    Location q = weg.get(i).clone().add(0, 1, 0);
                    WaffenFx.schattenNebel(q);
                    for (Entity e : q.getWorld().getNearbyEntities(q, 1.3, 1.4, 1.3)) {
                        if (!feind(p, e) || !getroffen.add(e.getUniqueId())) continue;
                        LivingEntity le = (LivingEntity) e;
                        treffen(p, le, 4);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 40, 0, true, true, true));
                        WaffenFx.treffer(le.getLocation().add(0, 1, 0), WaffenFx.SCHATTEN);
                        ton(le.getLocation(), Sound.ENTITY_VEX_CHARGE, 1f, 0.6f);
                    }
                }
                Location ziel = weg.get(bis).clone();
                ziel.setYaw(p.getLocation().getYaw());
                ziel.setPitch(p.getLocation().getPitch());
                p.teleport(ziel);
                p.setVelocity(dir.clone().multiply(0.25));
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    /**
     * Holder of the Hill (Ult Kraftschwert, 8 Kills): 8 Blitze schlagen im Kreis ein, 15 s Gott: Stärke V, Resistenz III,
     * 10 Extra-Herzen; jeder Schlag ist ein schwarz-elektroblauer Swipe.
     */
    private void holderOfTheHill(Player p) {
        if (gottBis.getOrDefault(p.getUniqueId(), 0L) > now()) return;
        if (w.ultKraft < Waffen.KRAFT_ULT_KILLS && !w.admin(p)) {
            bar(p, "<gray>Holder of the Hill braucht " + Waffen.KRAFT_ULT_KILLS + " Kills (" + w.ultKraft + "/" + Waffen.KRAFT_ULT_KILLS + ").");
            return;
        }
        if (!w.admin(p)) {
            w.ultKraft = 0;
            w.save();
        }
        gottBis.put(p.getUniqueId(), now() + 15_000);
        p.showTitle(Title.title(mm.deserialize("<#2EC8FF><b>HOLDER OF THE HILL</b>"), mm.deserialize("<gray>15 Sekunden ein Gott")));
        ton(p.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 2f, 0.6f);
        ton(p.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.8f, 1.4f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            later(i * 2L, () -> {
                Location at = p.getLocation().add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
                at.getWorld().strikeLightningEffect(at);
                for (double y = 0; y < 10; y += 0.5)
                    WaffenFx.dust(at.clone().add(0, y, 0), y % 1 == 0 ? WaffenFx.ELEKTRO : WaffenFx.SCHWARZ, 1.8f, 1, 0.06);
                WaffenFx.p(at.clone().add(0, 0.3, 0), Particle.ELECTRIC_SPARK, 15, 0.4, 0.15);
            });
        }
        later(16L, () -> {
            if (!p.isOnline() || p.isDead()) return;
            p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 300, 4, true, true, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 300, 2, true, true, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 300, 4, true, true, true));
            WaffenFx.ring(p.getLocation(), 4, WaffenFx.ELEKTRO, 2f, 48);
            WaffenFx.p(p.getLocation().add(0, 1, 0), Particle.END_ROD, 30, 0.5, 0.25);
        });
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead() || gottBis.getOrDefault(p.getUniqueId(), 0L) <= now()) {
                    gottBis.remove(p.getUniqueId());
                    if (p.isOnline()) bar(p, "<gray>Holder of the Hill ist vorbei.");
                    cancel();
                    return;
                }
                Location l = p.getLocation();
                for (int k = 0; k < 2; k++) {        // Krone aus Blitzen über dem Kopf, Ring am Boden
                    double a = t * 0.25 + k * Math.PI;
                    WaffenFx.dust(l.clone().add(Math.cos(a) * 0.5, 2.35, Math.sin(a) * 0.5), WaffenFx.ELEKTRO, 1.2f, 1, 0);
                    WaffenFx.dust(l.clone().add(Math.cos(-a) * 1.3, 0.1, Math.sin(-a) * 1.3), WaffenFx.SCHWARZ, 1.6f, 1, 0);
                }
                if (t % 4 == 0) WaffenFx.p(l.clone().add(0, 1.1, 0), Particle.ELECTRIC_SPARK, 3, 0.45, 0.05);
                t++;
            }
        }.runTaskTimer(w.plugin(), 0L, 2L);
    }

    /**
     * Revenge from the Sky (Ult Götterhammer, 5 Kills): 1,5 s Gewitter über dem Träger, Zielkreise unter jedem Gegner in
     * 20 Blöcken, dann trifft jeden genau ein Blitz (16 Schaden, Krater). Ohne Gegner schlagen 6 Blitze rundum ein.
     */
    private void revengeFromTheSky(Player p) {
        if (himmel.contains(p.getUniqueId())) return;
        if (w.ultHammer < Waffen.HAMMER_ULT_KILLS && !w.admin(p)) {
            bar(p, "<gray>Revenge from the Sky braucht " + Waffen.HAMMER_ULT_KILLS + " Kills (" + w.ultHammer + "/" + Waffen.HAMMER_ULT_KILLS + ").");
            return;
        }
        if (!w.admin(p)) {
            w.ultHammer = 0;
            w.save();
        }
        himmel.add(p.getUniqueId());
        p.showTitle(Title.title(mm.deserialize("<#7FC8FF><b>REVENGE FROM THE SKY</b>"), mm.deserialize("<gray>Der Himmel richtet")));
        ton(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
        ton(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 0.6f);
        ton(p.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.8f, 0.6f);
        p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 20, 0, false, false, false));
        org.bukkit.Color wolke = org.bukkit.Color.fromRGB(0x3A3F55);
        new BukkitRunnable() {
            int t = 0;
            List<LivingEntity> ziele = ziele(p, 20, 12);

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead()) {
                    himmel.remove(p.getUniqueId());
                    cancel();
                    return;
                }
                Location l = p.getLocation();
                if (t < 30) {
                    // Gewitterwolke wächst über dem Träger, Funken fallen auf den Hammer
                    double r = 2 + t * 0.3;
                    for (int i = 0; i < 10; i++) {
                        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2), rr = Math.sqrt(ThreadLocalRandom.current().nextDouble()) * r;
                        Location c = l.clone().add(Math.cos(a) * rr, 11 + ThreadLocalRandom.current().nextDouble(-0.4, 0.4), Math.sin(a) * rr);
                        WaffenFx.dust(c, i % 3 == 0 ? WaffenFx.SCHATTEN : wolke, 3f, 1, 0.2);
                        if (i == 0) WaffenFx.p(c, Particle.ELECTRIC_SPARK, 4, 0.5, 0.1);
                    }
                    WaffenFx.ring(l.clone().add(0, 2.4, 0), 0.6 + (t % 6) * 0.15, WaffenFx.DONNER, 1.1f, 10);
                    if (t % 10 == 0) ziele = ziele(p, 20, 12);
                    for (LivingEntity z : ziele) {              // Zielkreis unter jedem Gegner, zieht sich zusammen
                        if (!z.isValid()) continue;
                        WaffenFx.ring(z.getLocation(), 2.2 - t * 0.06, WaffenFx.HELLGOLD, 1.4f, 16);
                        if (t % 3 == 0) WaffenFx.ring(z.getLocation(), 0.4, WaffenFx.ELEKTRO, 1.2f, 6);
                    }
                    if (t % 8 == 0) ton(l, Sound.BLOCK_BEACON_AMBIENT, 1.5f, 1.4f + t * 0.02f);
                    t++;
                    return;
                }
                cancel();
                himmel.remove(p.getUniqueId());
                if (ziele.isEmpty()) {
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI * 2 * i / 6 + ThreadLocalRandom.current().nextDouble(0.5);
                        double rr = ThreadLocalRandom.current().nextDouble(4, 11);
                        Location at = l.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                        later(i * 3L, () -> himmelsBlitz(p, at, null));
                    }
                    return;
                }
                int i = 0;
                for (LivingEntity z : ziele) {
                    later(i++ * 2L, () -> {
                        if (z.isValid() && !z.isDead()) himmelsBlitz(p, z.getLocation(), z);
                    });
                }
            }
        }.runTaskTimer(w.plugin(), 0L, 1L);
    }

    private void himmelsBlitz(Player p, Location at, LivingEntity ziel) {
        at.getWorld().strikeLightningEffect(at);
        at.getWorld().strikeLightningEffect(at);
        for (double y = 0; y < 22; y += 0.5) {
            Location q = at.clone().add(ThreadLocalRandom.current().nextDouble(-0.3, 0.3), y, ThreadLocalRandom.current().nextDouble(-0.3, 0.3));
            WaffenFx.dust(q, y % 1 == 0 ? WaffenFx.HELLGOLD : WaffenFx.DONNER, 2.4f, 1, 0.05);
        }
        WaffenFx.p(at.clone().add(0, 0.5, 0), Particle.EXPLOSION_EMITTER, 1, 0, 0);
        WaffenFx.p(at.clone().add(0, 0.5, 0), Particle.END_ROD, 40, 0.3, 0.35);
        WaffenFx.p(at.clone().add(0, 0.3, 0), Particle.ELECTRIC_SPARK, 40, 1.0, 0.3);
        for (int s = 0; s < 5; s++) {
            int ss = s;
            later(s, () -> WaffenFx.ring(at, 0.6 + ss * 0.7, WaffenFx.DONNER, 1.8f, 18 + ss * 6));
        }
        fx.reissen(at, 2.5, 3, 1.2, 22);
        ton(at, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 3f, 0.6f);
        ton(at, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.6f);
        if (ziel != null && feind(p, ziel)) {
            treffen(p, ziel, 16);
            ziel.setVelocity(new Vector(0, 0.8, 0));
            WaffenFx.treffer(ziel.getLocation().add(0, 1, 0), WaffenFx.HELLGOLD);
        }
    }


    // ---------- Schaden, Kills, Tod ----------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (faehigkeit || !(e.getEntity() instanceof Player opfer) || !(e.getDamager() instanceof Player an)) return;
        // Mace Dominance: der erste Mace-Treffer eines Gegners macht nur 25 % Schaden
        if (an.getInventory().getItemInMainHand().getType() == org.bukkit.Material.MACE && w.inHand(opfer) == Typ.KRAFTSCHWERT && w.aktiv(opfer)) {
            String k = opfer.getUniqueId() + "|" + an.getUniqueId();
            Long last = maceTreffer.get(k);
            maceTreffer.put(k, now());
            if (last == null || now() - last > 20_000) {
                e.setDamage(e.getDamage() * 0.25);
                WaffenFx.p(opfer.getLocation().add(0, 1.2, 0), Particle.ENCHANTED_HIT, 12, 0.4, 0.1);
                bar(opfer, "<#FF9A3D>Mace Dominance: erster Mace-Treffer abgewehrt");
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL || !(e.getEntity() instanceof Player p)) return;
        Long s = sturz.remove(p.getUniqueId());
        if (s != null && s > now()) {           // Landung nach dem Super Jump
            e.setCancelled(true);
            himmelssturz(p);
            return;
        }
        if (w.inHand(p) == Typ.HAMMER && w.aktiv(p)) e.setDamage(e.getDamage() * 2);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        Player opfer = e.getEntity();
        Player killer = opfer.getKiller();
        // Besitzer der Drachenklinge stirbt: Herzen weg, Last Punish
        boolean warBesitzer = opfer.getUniqueId().equals(w.besitzer) && (w.hatKlinge(opfer) || hatKlingeInDrops(e));
        if (warBesitzer && w.aktiv(opfer)) {
            int k = w.kills;
            unmod(opfer, Attribute.MAX_HEALTH, kHerzen);
            w.kills = 0;
            w.herzen = 0;
            w.save();
            lastPunish(opfer.getLocation().clone(), k, opfer.getName());
        }
        if (rage.contains(opfer.getUniqueId())) rageEnde(opfer);
        ultBis.remove(opfer.getUniqueId());
        gottBis.remove(opfer.getUniqueId());
        if (killer == null || killer.equals(opfer) || !w.aktiv(killer)) return;
        if (w.hatKlinge(killer)) {
            w.kills++;
            w.herzen = Math.min(Waffen.MAX_HERZEN, w.herzen + 1);
            w.ult = Math.min(Waffen.ULT_KILLS, w.ult + 1);
            w.save();
            WaffenFx.dust(killer.getLocation().add(0, 1, 0), WaffenFx.BLUT, 2f, 20, 0.5);
            ton(killer.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1.5f, 1f);
            bar(killer, "<#E01E2E>+1 Herz <gray>(" + w.herzen + "/" + Waffen.MAX_HERZEN + ") · Ult " + w.ult + "/" + Waffen.ULT_KILLS);
            if (w.ult == Waffen.ULT_KILLS) Msg.send(killer, "<#E01E2E><b>ENDLESS SWINGS</b> <dark_gray>▶ <gray>Voll geladen. Drück <white>F</white> mit der Klinge in der Hand.");
        }
        if (w.hat(killer, Typ.HAMMER) && w.ultHammer < Waffen.HAMMER_ULT_KILLS) {
            w.ultHammer++;
            w.save();
            if (w.ultHammer == Waffen.HAMMER_ULT_KILLS)
                Msg.send(killer, "<#7FC8FF><b>REVENGE FROM THE SKY</b> <dark_gray>▶ <gray>Bereit. Drück <white>F</white> mit dem Hammer in der Hand.");
        }
        if (w.hat(killer, Typ.KRAFTSCHWERT) && w.ultKraft < Waffen.KRAFT_ULT_KILLS) {
            w.ultKraft++;
            w.save();
            if (w.ultKraft == Waffen.KRAFT_ULT_KILLS)
                Msg.send(killer, "<#2EC8FF><b>HOLDER OF THE HILL</b> <dark_gray>▶ <gray>Bereit. Drück <white>F</white> mit dem Kraftschwert in der Hand.");
        }
        if (w.hat(killer, Typ.ENDERSCHWERT)) ender.kill(killer);
        Typ t = w.inHand(killer);
        if (t == Typ.HAMMER) {
            opfer.getWorld().strikeLightningEffect(opfer.getLocation());
            killer.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 0, true, true, true));
            killer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 1, true, true, true));
        } else if (t == Typ.KRAFTSCHWERT) {
            killer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 600, 0, true, true, true));
            killer.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1, true, true, true));
            mod(killer, Attribute.MAX_ABSORPTION, kAbsorb, 10, AttributeModifier.Operation.ADD_NUMBER);
            killer.setAbsorptionAmount(Math.max(killer.getAbsorptionAmount(), 10));
            later(1200L, () -> {
                unmod(killer, Attribute.MAX_ABSORPTION, kAbsorb);
            });
            WaffenFx.p(killer.getLocation().add(0, 1, 0), Particle.HEART, 5, 0.5, 0);
        }
    }

    private boolean hatKlingeInDrops(PlayerDeathEvent e) {
        for (ItemStack it : e.getDrops()) if (w.echteKlinge(it)) return true;
        return false;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (rage.contains(p.getUniqueId())) rageEnde(p);
        unmod(p, Attribute.MAX_HEALTH, kHerzen);
        unmod(p, Attribute.MAX_ABSORPTION, kAbsorb);
        sneakStart.remove(p.getUniqueId());
        ultBis.remove(p.getUniqueId());
        if (wegpunkte.remove(p.getUniqueId()) != null) {
            konsole("waypoint modify " + p.getName() + " style reset");
            konsole("waypoint modify " + p.getName() + " color reset");
        }
        if (p.getUniqueId().equals(glowend)) {
            p.setGlowing(false);
            glowend = null;
        }
    }

    // ---------- Die Waffen dürfen nicht verloren gehen ----------

    @EventHandler
    public void onItemSpawn(ItemSpawnEvent e) {
        Item it = e.getEntity();
        if (!w.echt(it.getItemStack())) return;
        it.setInvulnerable(true);
        it.setUnlimitedLifetime(true);
        it.setGlowing(true);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!it.isValid()) {
                    cancel();
                    return;
                }
                if (it.getLocation().getY() < it.getWorld().getMinHeight() + 2) {   // ins Nichts gefallen: zurück nach oben
                    Location l = it.getLocation();
                    Location oben = it.getWorld().getHighestBlockAt(l).getLocation().add(0.5, 1.5, 0.5);
                    if (oben.getY() <= it.getWorld().getMinHeight() + 2) oben = it.getWorld().getSpawnLocation();
                    it.setVelocity(new Vector());
                    it.teleport(oben);
                }
            }
        }.runTaskTimer(w.plugin(), 20L, 20L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Item it && w.echt(it.getItemStack())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemBurn(EntityCombustEvent e) {
        if (e.getEntity() instanceof Item it && w.echt(it.getItemStack())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDespawn(ItemDespawnEvent e) {
        if (w.echt(e.getEntity().getItemStack())) e.setCancelled(true);
    }

    /** Fliegende Bild-Blöcke setzen sich nie in die Welt. */
    @EventHandler(ignoreCancelled = true)
    public void onLand(EntityChangeBlockEvent e) {
        if (e.getEntity() instanceof FallingBlock fb && fb.getPersistentDataContainer().has(w.keyFx, PersistentDataType.BYTE)) {
            e.setCancelled(true);
            fb.remove();
        }
    }

    public void shutdown() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (rage.contains(p.getUniqueId())) rageEnde(p);
            unmod(p, Attribute.MAX_HEALTH, kHerzen);
            unmod(p, Attribute.MAX_ABSORPTION, kAbsorb);
            if (p.getUniqueId().equals(glowend)) p.setGlowing(false);
        }
        glowTeams(null);
        fx.allesZurueck();
        w.save();
    }

    /** Admin-Test (/waffe test): Passive ohne Tod oder Wartezeit auslösen. */
    public String test(Player p, String was) {
        switch (was) {
            case "lastpunish" -> lastPunish(p.getLocation().clone(), w.kills, p.getName());
            case "lichtstrahl" -> lichtstrahl(p, false);
            case "rotstrahl" -> lichtstrahl(p, true);
            case "ult" -> {
                w.ult = Waffen.ULT_KILLS;
                w.ultHammer = Waffen.HAMMER_ULT_KILLS;
                w.ultKraft = Waffen.KRAFT_ULT_KILLS;
                w.save();
            }
            case "reset" -> {
                cooldowns.keySet().removeIf(k -> k.startsWith(p.getUniqueId() + "|"));
                sprints.remove(p.getUniqueId());
                sprintVoll.remove(p.getUniqueId());
            }
            default -> {
                return "Möglich: lastpunish, lichtstrahl, rotstrahl, ult, reset";
            }
        }
        return null;
    }

    /** Für den Befehl: Kurzinfo. */
    public String info() {
        String n = w.besitzerName();
        return n == null ? "Die Drachenklinge hat gerade keinen Träger." : "Träger der Drachenklinge: " + n + " · Kills " + w.kills
                + " · +" + w.herzen + " Herzen · Ult " + w.ult + "/" + Waffen.ULT_KILLS
                + " · Hammer-Ult " + w.ultHammer + "/" + Waffen.HAMMER_ULT_KILLS + " · Kraft-Ult " + w.ultKraft + "/" + Waffen.KRAFT_ULT_KILLS;
    }

}
