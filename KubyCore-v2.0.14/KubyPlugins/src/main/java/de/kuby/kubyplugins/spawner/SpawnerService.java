package de.kuby.kubyplugins.spawner;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.TeamService;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Spawner-System im SMP (Wunsch Luca 15.12.2026: „Smartspawner-Prinzip im Skyblock-Generator-Style“). Spawner bleiben
 * Blöcke in der Welt, lassen aber keine Mobs mehr frei: Drops und Erfahrung der Mobs landen im Lager des Spawners. Ein
 * Rechtsklick öffnet das Menü (Einsammeln, Verkaufen, Erfahrung, Upgrade, Veredeln).
 * <ul>
 *   <li>Stapeln: gleiche Spawner auf den Spawner klicken (Schleichen = ganze Hand), bis spawner.max-stapel (64).</li>
 *   <li>Stufen 1 bis 10 für Geld: schneller und größeres Lager. Qualitäten Silber, Gold, Diamant für Juwelen wie bei den
 *   Generatoren: mehr Ertrag, günstigere Upgrades, größeres Lager, Gold und Diamant verkaufen selbst, Diamant zahlt direkt
 *   aus. Ohne Spieler in der Nähe läuft ein Spawner nur mit Silber (50 %), Gold (75 %) und Diamant (100 %).</li>
 *   <li>Abbauen nur mit Behutsamkeit (Entscheidung Luca), dann kommt der ganze Stapel mit Stufe und Qualität als ein Item
 *   zurück, das Lager wird ausgezahlt. Ohne Behutsamkeit passiert nichts, es geht nichts verloren.</li>
 *   <li>Schutz: ein gesetzter Spawner gehört dem Spieler, der ihn gesetzt hat. Nur er, sein SMP-Team und Admins dürfen ihn
 *   öffnen, stapeln und abbauen. Spawner aus der Natur (Dungeons) gehören niemandem, bis jemand sie stapelt oder verbessert.
 *   Explosionen zerstören im SMP keine Spawner.</li>
 *   <li>Alle Spawner im SMP laufen so, auch die aus Dungeons und die schon gesetzten (Entscheidung Luca: „alle umstellen“).</li>
 * </ul>
 * Daten: spawners.yml. Gilt in den Modi aus spawner.modi (Standard nur SMP, Entscheidung Luca).
 */
public final class SpawnerService {

    /** Qualität wie bei den Skyblock-Generatoren: Ertrag, Upgrade-Kosten, Lager, Anteil ohne Spieler, Auto-Verkauf, Auto-Auszahlen. */
    public enum Quality {
        NORMAL("", 1.0, 1.0, 1.0, 0.0, false, false, "#C8CED8"),
        SILBER("Silber", 1.5, 0.8, 1.5, 0.5, false, false, "#D8E2EE"),
        GOLD("Gold", 2.0, 0.65, 2.0, 0.75, true, false, "#F8D35A"),
        DIAMANT("Diamant", 3.0, 0.5, 3.0, 1.0, true, true, "#7AE8FF");

        public final String label, color;
        public final double output, upgrade, storage, away;
        public final boolean autoSell, autoCollect;

        Quality(String label, double output, double upgrade, double storage, double away, boolean autoSell, boolean autoCollect, String color) {
            this.label = label;
            this.output = output;
            this.upgrade = upgrade;
            this.storage = storage;
            this.away = away;
            this.autoSell = autoSell;
            this.autoCollect = autoCollect;
            this.color = color;
        }

        public Quality next() {
            return this == DIAMANT ? null : values()[ordinal() + 1];
        }

        public static Quality of(String s) {
            if (s == null) return NORMAL;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return NORMAL;
            }
        }
    }

    public static final class Spawner {
        public final String world;
        public final int x, y, z;
        public EntityType type;
        public UUID owner;
        public int stack = 1, level = 1;
        public Quality quality = Quality.NORMAL;
        public final Map<Material, Long> items = new EnumMap<>(Material.class);
        public double xp, money, progress;
        public long last;
        /** Filter (Luca 19.12.): diese Drops werden gar nicht erst gelagert. */
        public final java.util.Set<Material> blocked = java.util.EnumSet.noneOf(Material.class);
        /** Trichter unter dem Spawner holt Items aus dem Lager (vom Besitzer im Menü eingeschaltet). */
        public boolean hopper;

        Spawner(String world, int x, int y, int z, EntityType type) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
        }

        public String key() {
            return key(world, x, y, z);
        }

        public static String key(String w, int x, int y, int z) {
            return w + ";" + x + ";" + y + ";" + z;
        }

        public long itemCount() {
            long n = 0;
            for (long v : items.values()) n += v;
            return n;
        }

        public Location location() {
            World w = Bukkit.getWorld(world);
            return w == null ? null : new Location(w, x, y, z);
        }
    }

    /** Inhalt eines Spawner-Items: Tier, Anzahl Spawner darin, Stufe, Qualität. */
    public record Info(EntityType type, int count, int level, Quality quality) {
        /** Schlichter Spawner (Kiste, Shop): stapelt auf jeden Spawner desselben Tiers. */
        public boolean plain() {
            return level <= 1 && quality == Quality.NORMAL;
        }
    }

    private final KubyPlugins plugin;
    private final SpawnerMobs mobs;
    private final File file;
    private final NamespacedKey mobKey, countKey, levelKey, qualityKey;
    private final Map<String, Spawner> spawners = new LinkedHashMap<>();
    private final Map<String, UUID> displays = new HashMap<>();
    private boolean dirty;
    /** Markiert Items aus dem Spawner (Luca 19.12.: „Spawner geben extrem viel Geld“): sie bringen beim Verkauf nur
     *  spawner.verkaufs-faktor (25 %), auch im normalen Verkaufs-Shop. */
    private static NamespacedKey dropKey;
    private static volatile double sellFactor = 0.25;

    public SpawnerService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.mobs = new SpawnerMobs(plugin.getConfig());
        this.file = new File(plugin.getDataFolder(), "spawners.yml");
        this.mobKey = new NamespacedKey(plugin, "spawner_mob");
        this.countKey = new NamespacedKey(plugin, "spawner_count");
        this.levelKey = new NamespacedKey(plugin, "spawner_level");
        this.qualityKey = new NamespacedKey(plugin, "spawner_quality");
        dropKey = new NamespacedKey(plugin, "spawner_drop");
        sellFactor = Math.max(0, Math.min(1, plugin.getConfig().getDouble("spawner.verkaufs-faktor", 0.25)));
        load();
        long period = Math.max(2, plugin.getConfig().getLong("spawner.tick-sekunden", 10)) * 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, period, period);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (dirty) save();
        }, 1200L, 1200L);
        plugin.registerSaver(this::save);
    }

    public SpawnerMobs mobs() {
        return mobs;
    }

    // =================================================================================================================
    // Einstellungen
    // =================================================================================================================

    /** Gilt das Spawner-System in dieser Welt (Modi aus spawner.modi, Standard nur SMP)? */
    public boolean handles(World w) {
        if (w == null || !plugin.getConfig().getBoolean("spawner.an", true)) return false;
        // leere Spawnwelt des Modus: dort keine Spawner-Lager (Deko-Spawner wären sonst Gratis-Lager für alle)
        if (plugin.modes().isSpawnWorld(w.getName())) return false;
        List<String> modes = plugin.getConfig().getStringList("spawner.modi");
        if (modes.isEmpty()) modes = List.of(ModeService.SMP);
        for (String m : modes) if (plugin.modes().belongsTo(m.toLowerCase(Locale.ROOT), w)) return true;
        return false;
    }

    /** Ist der Spieler gerade in einem Modus mit Spawner-System? */
    public boolean inMode(Player p) {
        List<String> modes = plugin.getConfig().getStringList("spawner.modi");
        if (modes.isEmpty()) modes = List.of(ModeService.SMP);
        String mode = plugin.modes().modeOf(p.getUniqueId());
        for (String m : modes) if (m.equalsIgnoreCase(mode)) return true;
        return false;
    }

    public int maxStack() {
        return Math.max(1, plugin.getConfig().getInt("spawner.max-stapel", 64));
    }

    public int maxLevel() {
        return Math.max(1, plugin.getConfig().getInt("spawner.max-stufe", 10));
    }

    private double intervalBase() {
        return Math.max(1, plugin.getConfig().getDouble("spawner.intervall-sekunden", 20));
    }

    private double mobsPerCycle() {
        return Math.max(0.1, plugin.getConfig().getDouble("spawner.mobs-pro-zyklus", 2));
    }

    /** Plätze {normal, veredelt} mit dem besten Rang (Luca 19.12.: 7 normale, 3 veredelte, mehr mit VIP, Warrior, Legend).
     *  Gezählt werden gesetzte Spawner-Blöcke, ein Stapel zählt als einer. */
    public int[] limits(Player p) {
        int n = plugin.getConfig().getInt("spawner.limit.normal", 7), v = plugin.getConfig().getInt("spawner.limit.veredelt", 3);
        Map<String, int[]> ranks = new LinkedHashMap<>();
        ConfigurationSection r = plugin.getConfig().getConfigurationSection("spawner.limit.raenge");
        if (r != null) {
            for (String k : r.getKeys(false)) {
                List<Integer> l = r.getIntegerList(k);
                ranks.put(k, new int[]{l.isEmpty() ? 0 : l.get(0), l.size() > 1 ? l.get(1) : 0});
            }
        } else {
            ranks.put("vip", new int[]{2, 1});
            ranks.put("ultimate", new int[]{3, 1});
            ranks.put("warrior", new int[]{4, 2});
            ranks.put("legend", new int[]{6, 3});
        }
        int bn = 0, bv = 0;
        for (Map.Entry<String, int[]> e : ranks.entrySet()) {
            if (p.hasPermission("group." + e.getKey()) || p.hasPermission("kuby.rank." + e.getKey())) {
                bn = Math.max(bn, e.getValue()[0]);
                bv = Math.max(bv, e.getValue()[1]);
            }
        }
        return new int[]{n + bn, v + bv};
    }

    /** Gesetzte Spawner dieses Besitzers: {normal, veredelt}. */
    public int[] used(UUID owner) {
        int[] u = new int[2];
        for (Spawner s : spawners.values()) if (owner.equals(s.owner)) u[s.quality == Quality.NORMAL ? 0 : 1]++;
        return u;
    }

    /** Hat p noch einen Platz frei (refined = für einen veredelten Spawner)? Null = ja, sonst der Grund. */
    public String limitCheck(Player p, boolean refined) {
        if (p.hasPermission("kuby.admin")) return null;
        int[] lim = limits(p), u = used(p.getUniqueId());
        int i = refined ? 1 : 0;
        if (u[i] < lim[i]) return null;
        return "Du hast schon " + u[i] + " von " + lim[i] + (refined ? " veredelten" : " normalen")
                + " Spawnern gesetzt. Stapel lieber auf einen vorhandenen (zählt nicht extra) oder hol dir mehr Plätze mit einem Rang.";
    }

    /** Ein Spawner ohne Besitzer würde p gehören: braucht einen freien Platz. */
    private String claimCheck(Player p, Spawner s) {
        return s.owner == null ? limitCheck(p, s.quality != Quality.NORMAL) : null;
    }

    public int range() {
        return Math.max(4, plugin.getConfig().getInt("spawner.reichweite", 32));
    }

    // =================================================================================================================
    // Werte je Stufe
    // =================================================================================================================

    /** Sekunden je Zyklus (ein Zyklus = mobs-pro-zyklus Mobs je Spawner im Stapel). */
    public double interval(int level) {
        double speed = 1 + (Math.max(1, level) - 1) * plugin.getConfig().getDouble("spawner.tempo-pro-stufe", 0.12);
        return Math.max(1, intervalBase() / speed);
    }

    /** Mobs je Minute (mit Stapel und Qualität, ohne Spieler-Faktor). */
    public double mobsPerMinute(Spawner s) {
        return mobsPerMinute(s.level, s.stack, s.quality);
    }

    public double mobsPerMinute(int level, int stack, Quality q) {
        return 60.0 / interval(level) * mobsPerCycle() * stack * q.output;
    }

    /** Lager in Items: Wert der Stufe je Spawner, mal Stapel, mal Qualität. */
    public long capacity(Spawner s) {
        return capacity(s.level, s.stack, s.quality);
    }

    public long capacity(int level, int stack, Quality q) {
        List<Integer> l = plugin.getConfig().getIntegerList("spawner.lager");
        if (l.isEmpty()) l = List.of(128, 192, 256, 384, 512, 640, 768, 1024, 1280, 1600);
        int per = l.get(Math.max(0, Math.min(level - 1, l.size() - 1)));
        return Math.round(per * (double) stack * q.storage);
    }

    /** Erfahrung, die das Lager fasst (Punkte). */
    public long xpCapacity(Spawner s) {
        return capacity(s) * 3;
    }

    /** Preis der nächsten Stufe (-1 = höchste). Hängt vom Tier ab, nicht vom Stapel. */
    public long upgradePrice(Spawner s) {
        if (s.level >= maxLevel()) return -1;
        List<Long> l = plugin.getConfig().getLongList("spawner.upgrade-kosten");
        if (l.isEmpty()) l = List.of(0L, 2_000L, 5_000L, 12_000L, 25_000L, 50_000L, 100_000L, 200_000L, 400_000L, 800_000L);
        double mobFactor = Math.max(0.25, mobs.of(s.type).price() / 20_000.0);
        double factor = Math.max(0.05, plugin.getConfig().getDouble("spawner.upgrade-faktor", 1.0));
        return Math.max(50, Math.round(l.get(Math.min(s.level, l.size() - 1)) * mobFactor * s.quality.upgrade * factor / 50.0) * 50);
    }

    /** Juwelen für das Veredeln auf diese Qualität. */
    public long jewels(Quality q) {
        return plugin.getConfig().getLong("spawner.qualitaeten." + q.name().toLowerCase(Locale.ROOT),
                switch (q) {
                    case SILBER -> 200;
                    case GOLD -> 500;
                    case DIAMANT -> 1000;
                    default -> 0;
                });
    }

    /** Anzeigename: „Gold-Zombie-Spawner“. */
    public String name(EntityType t, Quality q) {
        String n = mobs.of(t).name() + "-Spawner";
        return q == null || q == Quality.NORMAL ? n : q.label + "-" + n;
    }

    // =================================================================================================================
    // Spawner in der Welt
    // =================================================================================================================

    public Spawner at(Block b) {
        return spawners.get(Spawner.key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
    }

    /** Spawner an diesem Block, ein Spawner aus der Natur wird dabei übernommen (ohne Besitzer). Null, wenn es dort keinen gibt. */
    public Spawner track(Block b) {
        if (b.getType() != Material.SPAWNER || !handles(b.getWorld())) return null;
        Spawner s = at(b);
        if (s != null) return s;
        // geschützte Bereiche (Spawn, Casino): Deko-Spawner bleiben Deko
        if (plugin.regions() != null && plugin.regions().protectedAt(b.getLocation())) return null;
        if (!(b.getState() instanceof CreatureSpawner cs) || cs.getSpawnedType() == null) return null;
        s = new Spawner(b.getWorld().getName(), b.getX(), b.getY(), b.getZ(), cs.getSpawnedType());
        s.last = System.currentTimeMillis();
        spawners.put(s.key(), s);
        dirty = true;
        return s;
    }

    /** Spawner neu setzen (Platzieren eines Items). */
    public Spawner place(Block b, Player owner, Info info) {
        Spawner s = new Spawner(b.getWorld().getName(), b.getX(), b.getY(), b.getZ(), info.type());
        s.owner = owner == null ? null : owner.getUniqueId();
        s.stack = Math.max(1, Math.min(maxStack(), info.count()));
        s.level = Math.max(1, Math.min(maxLevel(), info.level()));
        s.quality = info.quality();
        s.last = System.currentTimeMillis();
        spawners.put(s.key(), s);
        if (b.getState() instanceof CreatureSpawner cs) {
            cs.setSpawnedType(info.type());
            cs.update(true, false);
        }
        dirty = true;
        updateDisplay(s);
        return s;
    }

    public List<Spawner> all() {
        return new ArrayList<>(spawners.values());
    }

    /** Spawner, die p bedienen darf und die ihm oder seinem Team gehören (für /spawner). */
    public List<Spawner> ownedBy(Player p) {
        List<Spawner> out = new ArrayList<>();
        for (Spawner s : spawners.values()) if (s.owner != null && mine(p, s.owner)) out.add(s);
        out.sort((a, b) -> {
            int c = Integer.compare(b.stack, a.stack);
            return c != 0 ? c : a.key().compareTo(b.key());
        });
        return out;
    }

    private boolean mine(Player p, UUID owner) {
        if (owner.equals(p.getUniqueId())) return true;
        TeamService.Team t = plugin.teams() == null ? null : plugin.teams().of(p.getUniqueId());
        return t != null && ModeService.SMP.equals(t.mode()) && t.members().contains(owner);
    }

    /** Darf p diesen Spawner bedienen (öffnen, stapeln, abbauen)? Ohne Besitzer jeder. */
    public boolean canUse(Player p, Spawner s) {
        return s.owner == null || mine(p, s.owner) || p.hasPermission("kuby.admin");
    }

    public String ownerName(Spawner s) {
        if (s.owner == null) return "niemandem";
        String n = Bukkit.getOfflinePlayer(s.owner).getName();
        return n == null ? "einem anderen Spieler" : n;
    }

    /** Wird bei jedem Klick neu geprüft (wie bei den Generatoren): gibt es ihn noch, ist p im Modus, darf p ihn bedienen? */
    public String guard(Player p, Spawner s) {
        if (spawners.get(s.key()) != s) return "Diesen Spawner gibt es nicht mehr.";
        if (!inMode(p)) return "Spawner gibt es nur im SMP.";
        if (!canUse(p, s)) return "Dieser Spawner gehört " + ownerName(s) + ".";
        return null;
    }

    /** Ohne Besitzer: wer ihn verbessert oder stapelt, übernimmt ihn. */
    private void claim(Player p, Spawner s) {
        if (s.owner != null) return;
        s.owner = p.getUniqueId();
        Msg.send(p, "<green>Dieser Spawner gehört jetzt dir. <gray>Nur du und dein Team können ihn öffnen und abbauen.");
    }

    // =================================================================================================================
    // Items
    // =================================================================================================================

    /** Schlichte Spawner (Stufe 1, Normal) zum Stapeln, wie aus Kiste und Shop. */
    public ItemStack plain(EntityType t, int amount) {
        ItemStack it = item(t, 1, 1, Quality.NORMAL);
        it.setAmount(Math.max(1, Math.min(64, amount)));
        return it;
    }

    /** Spawner-Item. Ein Stapel mit Stufe oder Qualität (count &gt; 1 oder verbessert) ist ein einzelnes Item. */
    public ItemStack item(EntityType t, int count, int level, Quality q) {
        ItemStack it = new ItemStack(Material.SPAWNER);
        if (it.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof CreatureSpawner cs) {
            cs.setSpawnedType(t);
            bsm.setBlockState(cs);
            it.setItemMeta(bsm);
        }
        ItemMeta m = it.getItemMeta();
        boolean packed = count > 1 || level > 1 || q != Quality.NORMAL;
        m.displayName(Msg.item("<" + q.color + "><b>" + name(t, q) + "</b>" + (count > 1 ? " <white>x" + count : "")
                + (level > 1 ? " <gray>Stufe " + level : "")));
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        SpawnerMobs.Mob mob = mobs.of(t);
        lore.add(Msg.item("<gray>Mobs kommen nicht frei: Drops und Erfahrung"));
        lore.add(Msg.item("<gray>landen im Lager des Spawners (Rechtsklick)."));
        if (!mob.drops().isEmpty()) {
            List<String> names = new ArrayList<>();
            for (SpawnerMobs.Drop d : mob.drops()) if (names.size() < 3) names.add(de.kuby.kubyplugins.ui.ItemNames.de(d.item()));
            lore.add(Msg.item("<dark_gray>Drops: <gray>" + String.join(", ", names)));
        }
        if (q != Quality.NORMAL) lore.add(Msg.item("<" + q.color + ">Premium: x" + fmt(q.output) + " Ertrag, Upgrades -" + Math.round((1 - q.upgrade) * 100) + " %"));
        lore.add(Msg.item("<dark_gray>Setzen: läuft sofort (nur im SMP)."));
        lore.add(Msg.item("<dark_gray>Auf einen gleichen Spawner klicken: stapeln."));
        m.lore(lore);
        if (q != Quality.NORMAL) m.setEnchantmentGlintOverride(true);
        PersistentDataContainer pdc = m.getPersistentDataContainer();
        pdc.set(mobKey, PersistentDataType.STRING, t.name());
        if (packed) {
            pdc.set(countKey, PersistentDataType.INTEGER, Math.max(1, count));
            pdc.set(levelKey, PersistentDataType.INTEGER, Math.max(1, level));
            pdc.set(qualityKey, PersistentDataType.STRING, q.name());
        }
        it.setItemMeta(m);
        return it;
    }

    /** Item aus dem Spawner: markiert, bringt beim Verkauf nur spawner.verkaufs-faktor (auch im Verkaufs-Shop). */
    public ItemStack drop(Material m, int n) {
        ItemStack it = new ItemStack(m, n);
        ItemMeta meta = it.getItemMeta();
        if (meta == null || dropKey == null || sellFactor >= 1) return it;
        meta.getPersistentDataContainer().set(dropKey, PersistentDataType.BYTE, (byte) 1);
        meta.lore(List.of(Msg.item("<dark_gray>Aus dem Spawner · Verkauf " + Math.round(sellFactor * 100) + " %")));
        it.setItemMeta(meta);
        return it;
    }

    /** Verkaufs-Faktor eines Items: Spawner-Drops spawner.verkaufs-faktor, alles andere 1 (für den SellService). */
    public static double dropFactor(ItemStack it) {
        if (dropKey == null || it == null || !it.hasItemMeta()) return 1;
        return it.getItemMeta().getPersistentDataContainer().has(dropKey, PersistentDataType.BYTE) ? sellFactor : 1;
    }

    /** Name des Drop-Schlüssels (der SellService zählt solche Items nicht als Sonder-Items). */
    public static final String DROP_KEY = "spawner_drop";

    /** Ist das ein Spawner-Item mit Tier? Auch Spawner aus der Kiste (Tier im Block-Zustand). Null = nein. */
    public Info read(ItemStack it) {
        if (it == null || it.getType() != Material.SPAWNER || !it.hasItemMeta()) return null;
        ItemMeta m = it.getItemMeta();
        PersistentDataContainer pdc = m.getPersistentDataContainer();
        EntityType t = SpawnerMobs.typeOf(pdc.get(mobKey, PersistentDataType.STRING));
        if (t == null && m instanceof BlockStateMeta bsm && bsm.hasBlockState() && bsm.getBlockState() instanceof CreatureSpawner cs) {
            t = cs.getSpawnedType();
        }
        if (t == null) return null;
        return new Info(t, Math.max(1, pdc.getOrDefault(countKey, PersistentDataType.INTEGER, 1)),
                Math.max(1, pdc.getOrDefault(levelKey, PersistentDataType.INTEGER, 1)),
                Quality.of(pdc.getOrDefault(qualityKey, PersistentDataType.STRING, "NORMAL")));
    }

    // =================================================================================================================
    // Stapeln
    // =================================================================================================================

    /**
     * Spawner aus der Hand auf den Spawner stapeln (all = ganze Hand). Schlichte Spawner stapeln immer; ein Stapel-Item
     * mit Stufe oder Qualität nur auf einen Spawner mit genau derselben Stufe und Qualität, sonst gingen bezahlte Upgrades
     * verloren. Null bei Erfolg, sonst der Grund.
     */
    public String stack(Player p, Spawner s, ItemStack hand, boolean all) {
        String err = guard(p, s);
        if (err != null) return err;
        Info info = read(hand);
        if (info == null) return "Das ist kein Spawner mit Tier.";
        if (info.type() != s.type) return "Nur gleiche Spawner lassen sich stapeln (" + mobs.of(s.type).name() + ").";
        if (!info.plain() && (info.level() != s.level || info.quality() != s.quality)) {
            return "Dieser Spawner hat Stufe " + info.level() + (info.quality() == Quality.NORMAL ? "" : " und " + info.quality().label)
                    + ". Er passt nur auf einen Spawner mit derselben Stufe und Qualität. Setz ihn einzeln.";
        }
        int room = maxStack() - s.stack;
        if (room <= 0) return "Der Stapel ist voll (" + maxStack() + " Spawner).";
        int items = all ? hand.getAmount() : 1;
        // ein Item kann mehrere Spawner enthalten: nur so viele Items nehmen, wie ganz hineinpassen
        int take = Math.min(items, room / info.count());
        if (take <= 0) return "Dafür ist kein Platz mehr: im Stapel sind noch " + room + " frei, das Item enthält " + info.count() + ".";
        String lim = claimCheck(p, s);
        if (lim != null) return lim;
        produce(s, System.currentTimeMillis());
        claim(p, s);
        s.stack += take * info.count();
        hand.setAmount(hand.getAmount() - take);
        dirty = true;
        updateDisplay(s);
        return null;
    }

    // =================================================================================================================
    // Produktion
    // =================================================================================================================

    private void tick() {
        long now = System.currentTimeMillis();
        List<Spawner> gone = new ArrayList<>();
        for (Spawner s : spawners.values()) {
            World w = Bukkit.getWorld(s.world);
            if (w != null && w.isChunkLoaded(s.x >> 4, s.z >> 4) && w.getBlockAt(s.x, s.y, s.z).getType() != Material.SPAWNER) {
                gone.add(s);
                continue;
            }
            produce(s, now);
            if (w != null && w.isChunkLoaded(s.x >> 4, s.z >> 4)) {
                feedHopper(s, w);
                updateDisplay(s);
            }
        }
        for (Spawner s : gone) forget(s);
        if (!spawners.isEmpty()) dirty = true;
    }

    /** Trichter direkt unter dem Spawner (wenn eingeschaltet): Items aus dem Lager hineinlegen, so viele passen,
     *  höchstens spawner.trichter-pro-tick je Durchlauf (Luca 19.12.: „durch Hopper ablaufen lassen“). */
    private void feedHopper(Spawner s, World w) {
        if (!s.hopper || s.items.isEmpty()) return;
        Block below = w.getBlockAt(s.x, s.y - 1, s.z);
        if (below.getType() != Material.HOPPER || !(below.getState() instanceof org.bukkit.block.Hopper h)) return;
        org.bukkit.inventory.Inventory inv = h.getInventory();
        int budget = Math.max(1, plugin.getConfig().getInt("spawner.trichter-pro-tick", 64));
        boolean moved = false;
        for (Map.Entry<Material, Long> e : new ArrayList<>(s.items.entrySet())) {
            if (budget <= 0) break;
            int n = (int) Math.min(Math.min(budget, e.getValue()), e.getKey().getMaxStackSize());
            int back = 0;
            for (ItemStack r : inv.addItem(drop(e.getKey(), n)).values()) back += r.getAmount();
            int put = n - back;
            if (put > 0) {
                moved = true;
                budget -= put;
                long left = e.getValue() - put;
                if (left <= 0) s.items.remove(e.getKey());
                else s.items.put(e.getKey(), left);
            }
            if (back > 0) break;
        }
        if (moved) dirty = true;
    }

    /** Ist ein Spieler in der Nähe (wie bei Minecraft-Spawnern, aber weiter)? */
    private boolean playerNear(Spawner s) {
        World w = Bukkit.getWorld(s.world);
        if (w == null) return false;
        double r = range(), r2 = r * r;
        Location c = new Location(w, s.x + 0.5, s.y + 0.5, s.z + 0.5);
        for (Player p : w.getPlayers()) {
            if (p.getGameMode() == org.bukkit.GameMode.SPECTATOR) continue;
            if (p.getLocation().distanceSquared(c) <= r2) return true;
        }
        return false;
    }

    /** Bis jetzt produzieren (auch beim Öffnen des Menüs). */
    public void produce(Spawner s, long now) {
        // Klicks im Menü (Fehler-Klicks, Spammen) holen höchstens alle 5 s nach (Luca 20.12.: Spammen von „Veredeln“
        // bei vollen Plätzen legte sichtbar Drops nach); die Menge hängt nur an der Zeit, nicht an den Klicks
        if (now - s.last < 5000) return;
        double dt = Math.max(0, (now - s.last) / 1000.0);
        s.last = now;
        if (dt <= 0 || s.type == null) return;
        // höchstens 7 Tage nachholen (z. B. nach langer Pause des Servers)
        dt = Math.min(dt, 7 * 24 * 3600);
        double factor = playerNear(s) ? 1.0 : s.owner == null ? 0 : s.quality.away;
        if (factor <= 0) return;
        s.progress += dt * factor / interval(s.level) * mobsPerCycle() * s.stack * s.quality.output;
        long n = (long) Math.floor(s.progress);
        if (n <= 0) return;
        s.progress -= n;
        SpawnerMobs.Mob mob = mobs.of(s.type);
        // Erfahrung
        double addXp = n * mob.xp();
        Player op = s.owner == null ? null : Bukkit.getPlayer(s.owner);
        if (s.quality.autoCollect && op != null && inMode(op)) {
            s.xp += addXp;
            int whole = (int) Math.min(Integer.MAX_VALUE, (long) s.xp);
            if (whole > 0) {
                op.giveExp(whole, true);
                s.xp -= whole;
            }
        } else {
            s.xp = Math.min(xpCapacity(s), s.xp + addXp);
        }
        // Drops
        Map<Material, Long> made = SpawnerMobs.roll(mob, n);
        made.keySet().removeAll(s.blocked);
        if (made.isEmpty()) return;
        long room = capacity(s) - s.itemCount();
        if (s.quality.autoSell) {
            // Gold und Diamant (Luca 15.12.): erst ins Lager, verkauft wird erst, wenn das Lager voll ist. So kommen
            // keine ständigen kleinen Zahlungen; selbst verkaufen geht vorher jederzeit.
            for (Map.Entry<Material, Long> e : made.entrySet()) s.items.merge(e.getKey(), e.getValue(), Long::sum);
            if (s.itemCount() >= capacity(s)) autoSellFull(s);
            return;
        }
        for (Map.Entry<Material, Long> e : made.entrySet()) {
            if (room <= 0) break;
            long put = Math.min(room, e.getValue());
            s.items.merge(e.getKey(), put, Long::sum);
            room -= put;
        }
    }

    /** Volles Lager eines Gold- oder Diamant-Spawners verkaufen. Diamant zahlt direkt an den Besitzer aus, Gold legt das
     *  Geld im Spawner bereit. Nicht verkaufbare Items bleiben liegen (höchstens so viele, wie ins Lager passen). */
    void autoSellFull(Spawner s) {
        double value = 0;
        for (Map.Entry<Material, Long> e : new ArrayList<>(s.items.entrySet())) {
            double unit = unitValue(s.owner, e.getKey());
            if (unit <= 0) continue;
            value += unit * e.getValue();
            s.items.remove(e.getKey());
        }
        long cap = capacity(s), over = s.itemCount() - cap;
        for (Map.Entry<Material, Long> e : new ArrayList<>(s.items.entrySet())) {
            if (over <= 0) break;
            long cut = Math.min(over, e.getValue());
            if (cut >= e.getValue()) s.items.remove(e.getKey());
            else s.items.put(e.getKey(), e.getValue() - cut);
            over -= cut;
        }
        if (value <= 0) return;
        if (s.quality.autoCollect && s.owner != null) {
            s.money += value;
            long whole = (long) s.money;
            if (whole > 0) {
                plugin.modes().depositIn(s.owner, ModeService.SMP, whole);
                s.money -= whole;
                Player op = Bukkit.getPlayer(s.owner);
                if (op != null && inMode(op))
                    Msg.send(op, "<#9AD8FF>Lager voll: <white>" + name(s.type, s.quality) + " <gray>hat für <gold>"
                            + Msg.coins(whole) + " $ <gray>verkauft.");
            }
        } else {
            s.money = Math.min(Math.max(cap * 50.0, 1_000_000), s.money + value);
        }
    }

    /** Ankaufswert eines Stücks (mit Verkaufs-Stufe des Besitzers), 0 = nicht verkaufbar. */
    private double unitValue(UUID id, Material m) {
        if (plugin.sell() == null) return 0;
        return plugin.sell().payout(id == null ? new UUID(0, 0) : id, new ItemStack(m), sellFactor);
    }

    // =================================================================================================================
    // Menü-Aktionen
    // =================================================================================================================

    /** Items ins Inventar, so viele hineinpassen; der Rest bleibt im Lager (nichts auf den Boden, die Abholbox läuft
     *  bei großen Lagern sonst voll). Null bei Erfolg, sonst der Grund. */
    public String collect(Player p, Spawner s) {
        String err = guard(p, s);
        if (err != null) return err;
        produce(s, System.currentTimeMillis());
        long moved = 0;
        boolean full = false;
        for (Map.Entry<Material, Long> e : new ArrayList<>(s.items.entrySet())) {
            long left = e.getValue();
            while (left > 0) {
                int n = (int) Math.min(left, e.getKey().getMaxStackSize());
                Map<Integer, ItemStack> rest = p.getInventory().addItem(drop(e.getKey(), n));
                int back = 0;
                for (ItemStack r : rest.values()) back += r.getAmount();
                left -= n - back;
                moved += n - back;
                if (back > 0) {
                    full = true;
                    break;
                }
            }
            if (left <= 0) s.items.remove(e.getKey());
            else s.items.put(e.getKey(), left);
            if (full) break;
        }
        long coins = (long) s.money;
        if (coins > 0) {
            plugin.economy().deposit(p.getUniqueId(), coins);
            s.money -= coins;
        }
        dirty = true;
        updateDisplay(s);
        if (moved == 0 && coins == 0) return full ? "Dein Inventar ist voll." : "Im Lager liegen keine Items.";
        plugin.questProgress(p, "spawner_collect", s.type.name(), moved);
        Msg.send(p, "<#9AD8FF>Eingesammelt: " + (moved > 0 ? "<white>" + Msg.coins(moved) + " Items " : "")
                + (coins > 0 ? "<gold>" + Msg.coins(coins) + " $ " : "") + (full ? "<yellow>(Inventar voll, der Rest bleibt im Spawner)" : ""));
        return null;
    }

    /** Erfahrung einsammeln (Level-Leiste, mit Reparatur durch Mending). */
    public String takeXp(Player p, Spawner s) {
        String err = guard(p, s);
        if (err != null) return err;
        produce(s, System.currentTimeMillis());
        int whole = (int) Math.min(Integer.MAX_VALUE, (long) s.xp);
        if (whole <= 0) return "Es ist noch keine Erfahrung da.";
        p.giveExp(whole, true);
        s.xp -= whole;
        dirty = true;
        updateDisplay(s);
        Sfx.play(plugin, p, Sfx.Kind.LEVEL_UP);
        Msg.send(p, "<green>+" + Msg.coins(whole) + " Erfahrung <gray>aus dem Spawner.");
        return null;
    }

    /** Wert des Lagers (Items zum Ankaufspreis plus fertiges Geld). */
    public long storeValue(Spawner s) {
        double v = s.money;
        for (Map.Entry<Material, Long> e : s.items.entrySet()) v += unitValue(s.owner, e.getKey()) * e.getValue();
        return (long) v;
    }

    /** Items des Lagers verkaufen (nicht verkaufbare bleiben liegen). */
    public String sell(Player p, Spawner s) {
        String err = guard(p, s);
        if (err != null) return err;
        produce(s, System.currentTimeMillis());
        double value = 0;
        long n = 0;
        for (Map.Entry<Material, Long> e : new ArrayList<>(s.items.entrySet())) {
            double unit = unitValue(p.getUniqueId(), e.getKey());
            if (unit <= 0) continue;
            value += unit * e.getValue();
            n += e.getValue();
            s.items.remove(e.getKey());
        }
        long coins = (long) value + (long) s.money;
        s.money -= (long) s.money;
        if (coins <= 0) return "Es gibt nichts zu verkaufen.";
        plugin.economy().deposit(p.getUniqueId(), coins);
        dirty = true;
        updateDisplay(s);
        plugin.questProgress(p, "spawner_sell", s.type.name(), coins);
        Msg.send(p, "<#9AD8FF>Verkauft: <white>" + Msg.coins(n) + " Items <gray>für <gold>" + Msg.coins(coins) + " $");
        return null;
    }

    public String upgrade(Player p, Spawner s) {
        String err = guard(p, s);
        if (err != null) return err;
        long price = upgradePrice(s);
        if (price < 0) return "Das ist schon die höchste Stufe.";
        String lim = claimCheck(p, s);
        if (lim != null) return lim;
        if (!plugin.economy().withdraw(p.getUniqueId(), price)) return "Dafür brauchst du " + Msg.coins(price) + " $.";
        produce(s, System.currentTimeMillis());
        claim(p, s);
        s.level++;
        dirty = true;
        updateDisplay(s);
        Sfx.play(plugin, p, Sfx.Kind.LEVEL_UP);
        plugin.questProgress(p, "spawner_upgrade", s.type.name(), 1);
        return null;
    }

    /** Veredeln: nächste Qualität für Juwelen (Stufe, Stapel und Lager bleiben). */
    public String refine(Player p, Spawner s) {
        String err = guard(p, s);
        if (err != null) return err;
        Quality next = s.quality.next();
        if (next == null) return "Das ist schon die beste Qualität.";
        long cost = jewels(next);
        // aus Normal wird veredelt: braucht einen veredelten Platz (beim Besitzer, ohne Besitzer bei p)
        if (s.quality == Quality.NORMAL && !p.hasPermission("kuby.admin")) {
            UUID owner = s.owner == null ? p.getUniqueId() : s.owner;
            Player op = Bukkit.getPlayer(owner);
            int[] lim = limits(op != null ? op : p), u = used(owner);
            if (u[1] >= lim[1]) return (owner.equals(p.getUniqueId()) ? "Du hast" : ownerName(s) + " hat") + " schon " + u[1] + " von "
                    + lim[1] + " veredelten Spawnern. Mehr Plätze gibt es mit einem Rang.";
        } else {
            String lim = claimCheck(p, s);
            if (lim != null) return lim;
        }
        if (!plugin.jewels().take(p.getUniqueId(), cost)) return "Dafür brauchst du " + cost + " Juwelen.";
        produce(s, System.currentTimeMillis());
        claim(p, s);
        s.quality = next;
        dirty = true;
        updateDisplay(s);
        Sfx.play(plugin, p, Sfx.Kind.SUCCESS_BIG);
        return null;
    }

    /** Eine Item-Art aus dem Lager ins Inventar, so viel hineinpasst (Klick auf das Feld im Menü, Luca 19.12.). */
    public String take(Player p, Spawner s, Material m) {
        String err = guard(p, s);
        if (err != null) return err;
        long left = s.items.getOrDefault(m, 0L);
        if (left <= 0) return "Davon ist nichts mehr im Lager.";
        long moved = 0;
        while (left > 0) {
            int n = (int) Math.min(left, m.getMaxStackSize());
            int back = 0;
            for (ItemStack r : p.getInventory().addItem(drop(m, n)).values()) back += r.getAmount();
            left -= n - back;
            moved += n - back;
            if (back > 0) break;
        }
        if (left <= 0) s.items.remove(m);
        else s.items.put(m, left);
        if (moved == 0) return "Dein Inventar ist voll.";
        dirty = true;
        updateDisplay(s);
        plugin.questProgress(p, "spawner_collect", s.type.name(), moved);
        Msg.send(p, "<#9AD8FF>Genommen: <white>" + Msg.coins(moved) + "x " + de.kuby.kubyplugins.ui.ItemNames.de(m)
                + (left > 0 ? " <yellow>(Inventar voll, der Rest bleibt im Spawner)" : ""));
        return null;
    }

    /** Alle eigenen Spawner um je eine Stufe aufwerten, die billigsten zuerst, so weit das Geld reicht (Luca 19.12.). */
    public String upgradeAll(Player p) {
        if (!inMode(p)) return "Spawner gibt es nur im SMP.";
        List<Spawner> list = new ArrayList<>();
        for (Spawner s : ownedBy(p)) if (canUse(p, s) && upgradePrice(s) >= 0) list.add(s);
        if (list.isEmpty()) return ownedBy(p).isEmpty() ? "Du hast noch keinen Spawner gesetzt." : "Alle deine Spawner haben schon die höchste Stufe.";
        list.sort(java.util.Comparator.comparingLong(this::upgradePrice));
        long now = System.currentTimeMillis(), spent = 0;
        int done = 0;
        for (Spawner s : list) {
            long price = upgradePrice(s);
            if (!plugin.economy().withdraw(p.getUniqueId(), price)) break;
            produce(s, now);
            s.level++;
            spent += price;
            done++;
            updateDisplay(s);
        }
        if (done == 0) return "Für das günstigste Upgrade brauchst du " + Msg.coins(upgradePrice(list.get(0))) + " $.";
        dirty = true;
        plugin.questProgress(p, "spawner_upgrade", "ALL", done);
        Sfx.play(plugin, p, Sfx.Kind.LEVEL_UP);
        Msg.send(p, "<green>" + done + (done == 1 ? " Spawner" : " Spawner") + " um eine Stufe aufgewertet für <gold>" + Msg.coins(spent) + " $<green>."
                + (done < list.size() ? " <gray>Für die übrigen " + (list.size() - done) + " reicht das Geld nicht." : ""));
        return null;
    }

    /** Einen Drop im Filter an- oder ausschalten. */
    public String toggleFilter(Player p, Spawner s, Material m) {
        String err = guard(p, s);
        if (err != null) return err;
        produce(s, System.currentTimeMillis());
        if (!s.blocked.remove(m)) s.blocked.add(m);
        dirty = true;
        return null;
    }

    /** Trichter unter dem Spawner an- oder ausschalten. */
    public String toggleHopper(Player p, Spawner s) {
        String err = guard(p, s);
        if (err != null) return err;
        s.hopper = !s.hopper;
        dirty = true;
        Msg.send(p, s.hopper ? "<green>Trichter an: <gray>Ein Trichter direkt unter dem Spawner holt jetzt Items aus dem Lager."
                : "<gray>Trichter aus: Die Items bleiben im Spawner.");
        return null;
    }

    /** Spawner kaufen (schlichter Spawner ins Inventar, Rest in die Abholbox). */
    public String buy(Player p, EntityType t, int amount) {
        if (!inMode(p)) return "Spawner gibt es nur im SMP.";
        SpawnerMobs.Mob mob = mobs.of(t);
        if (!mobs.known(t) || !mob.buyable() || mob.price() <= 0) return "Diesen Spawner gibt es nicht im Shop.";
        int n = Math.max(1, Math.min(64, amount));
        long price = mob.price() * n;
        if (!plugin.economy().withdraw(p.getUniqueId(), price)) return "Dafür brauchst du " + Msg.coins(price) + " $.";
        plugin.abholbox().give(p, plain(t, n));
        Msg.send(p, "<green>" + n + "x " + name(t, Quality.NORMAL) + " gekauft. <gray>Setz ihn hin oder klick ihn auf einen gleichen Spawner.");
        return null;
    }

    // =================================================================================================================
    // Abbauen
    // =================================================================================================================

    /**
     * Abbau mit Behutsamkeit ist durch (nach dem Schutz): Lager auszahlen (Items ins Inventar, was nicht passt, wird zum
     * Ankaufspreis verkauft; Erfahrung an den Spieler), dann der ganze Stapel als ein Item.
     */
    public void broken(Player p, Spawner s) {
        produce(s, System.currentTimeMillis());
        long sold = 0;
        for (Map.Entry<Material, Long> e : new ArrayList<>(s.items.entrySet())) {
            long left = e.getValue();
            while (left > 0) {
                int n = (int) Math.min(left, e.getKey().getMaxStackSize());
                int back = 0;
                for (ItemStack r : p.getInventory().addItem(drop(e.getKey(), n)).values()) back += r.getAmount();
                left -= n - back;
                if (back > 0) break;
            }
            if (left > 0) sold += (long) (unitValue(p.getUniqueId(), e.getKey()) * left);
        }
        s.items.clear();
        sold += (long) s.money;
        if (sold > 0) {
            plugin.economy().deposit(p.getUniqueId(), sold);
            Msg.send(p, "<gray>Was nicht ins Inventar passte, wurde für <gold>" + Msg.coins(sold) + " $ <gray>verkauft.");
        }
        int xp = (int) Math.min(Integer.MAX_VALUE, (long) s.xp);
        if (xp > 0) p.giveExp(xp, true);
        ItemStack drop = s.stack == 1 && s.level == 1 && s.quality == Quality.NORMAL ? plain(s.type, 1) : item(s.type, s.stack, s.level, s.quality);
        forget(s);
        plugin.abholbox().give(p, drop);
        Msg.send(p, "<green>" + name(s.type, s.quality) + (s.stack > 1 ? " x" + s.stack : "") + " abgebaut. <gray>Stufe und Qualität bleiben im Item.");
    }

    /** Daten und Anzeige entfernen (Block weg). */
    public void forget(Spawner s) {
        spawners.remove(s.key());
        UUID d = displays.remove(s.key());
        if (d != null) {
            Entity e = Bukkit.getEntity(d);
            if (e != null) e.remove();
        }
        dirty = true;
    }

    // =================================================================================================================
    // Anzeige über dem Spawner
    // =================================================================================================================

    /** Schwebende Schrift über dem Spawner: Tier, Stapel, Stufe, Lager. Nicht gespeichert (nach Neustart neu). */
    public void updateDisplay(Spawner s) {
        if (!plugin.getConfig().getBoolean("spawner.anzeige", true)) return;
        World w = Bukkit.getWorld(s.world);
        if (w == null || !w.isChunkLoaded(s.x >> 4, s.z >> 4)) return;
        UUID id = displays.get(s.key());
        Entity e = id == null ? null : Bukkit.getEntity(id);
        net.kyori.adventure.text.Component text = Msg.item("<" + s.quality.color + "><b>" + name(s.type, s.quality) + "</b>"
                + (s.stack > 1 ? " <white>x" + s.stack : "") + "\n<gray>Stufe " + s.level + " · " + lagerText(s));
        if (e instanceof TextDisplay td && td.isValid()) {
            td.text(text);
            return;
        }
        Location at = new Location(w, s.x + 0.5, s.y + 1.45, s.z + 0.5);
        TextDisplay td = w.spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.text(text);
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(0x50, 0, 0, 0));
            d.setViewRange(0.35f);
        });
        displays.put(s.key(), td.getUniqueId());
    }

    private String lagerText(Spawner s) {
        long cap = capacity(s), n = s.itemCount();
        int pct = (int) Math.min(100, Math.round(100.0 * n / Math.max(1, cap)));
        String money = s.money >= 1 ? " · <gold>" + Msg.coins((long) s.money) + " $" : "";
        return (pct >= 100 ? "<red>Lager voll" : "Lager " + pct + " %") + money + "<gray> · Rechtsklick";
    }

    /** Chunk geladen: Anzeigen der Spawner darin aufstellen. */
    public void chunkLoaded(org.bukkit.Chunk ch) {
        String w = ch.getWorld().getName();
        for (Spawner s : spawners.values()) {
            if (s.world.equals(w) && (s.x >> 4) == ch.getX() && (s.z >> 4) == ch.getZ()) {
                Bukkit.getScheduler().runTask(plugin, () -> updateDisplay(s));
            }
        }
    }

    public void shutdown() {
        for (UUID id : displays.values()) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
        displays.clear();
        save();
    }

    public static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.GERMANY, "%.2f", v);
    }

    // =================================================================================================================
    // Speichern
    // =================================================================================================================

    private void load() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("spawner");
        if (root == null) return;
        for (String k : root.getKeys(false)) {
            ConfigurationSection c = root.getConfigurationSection(k);
            if (c == null) continue;
            EntityType t = SpawnerMobs.typeOf(c.getString("tier"));
            String w = c.getString("welt");
            if (t == null || w == null) continue;
            Spawner s = new Spawner(w, c.getInt("x"), c.getInt("y"), c.getInt("z"), t);
            String o = c.getString("besitzer");
            try {
                s.owner = o == null || o.isEmpty() ? null : UUID.fromString(o);
            } catch (IllegalArgumentException e) {
                s.owner = null;
            }
            s.stack = Math.max(1, c.getInt("stapel", 1));
            s.level = Math.max(1, c.getInt("stufe", 1));
            s.quality = Quality.of(c.getString("qualitaet"));
            s.xp = c.getDouble("xp");
            s.money = c.getDouble("geld");
            s.progress = c.getDouble("fortschritt");
            s.last = c.getLong("zuletzt", System.currentTimeMillis());
            s.hopper = c.getBoolean("trichter");
            for (String m : c.getStringList("filter")) {
                Material mat = Material.matchMaterial(m);
                if (mat != null) s.blocked.add(mat);
            }
            ConfigurationSection it = c.getConfigurationSection("lager");
            if (it != null) {
                for (String m : it.getKeys(false)) {
                    Material mat = Material.matchMaterial(m);
                    if (mat != null) s.items.put(mat, it.getLong(m));
                }
            }
            spawners.put(s.key(), s);
        }
    }

    public synchronized void save() {
        YamlConfiguration out = new YamlConfiguration();
        int i = 0;
        for (Spawner s : spawners.values()) {
            String b = "spawner." + (i++) + ".";
            out.set(b + "welt", s.world);
            out.set(b + "x", s.x);
            out.set(b + "y", s.y);
            out.set(b + "z", s.z);
            out.set(b + "tier", s.type.name());
            if (s.owner != null) out.set(b + "besitzer", s.owner.toString());
            out.set(b + "stapel", s.stack);
            out.set(b + "stufe", s.level);
            out.set(b + "qualitaet", s.quality.name());
            out.set(b + "xp", s.xp);
            out.set(b + "geld", s.money);
            out.set(b + "fortschritt", s.progress);
            out.set(b + "zuletzt", s.last);
            if (s.hopper) out.set(b + "trichter", true);
            if (!s.blocked.isEmpty()) out.set(b + "filter", s.blocked.stream().map(Material::name).sorted().toList());
            s.items.forEach((m, n) -> out.set(b + "lager." + m.name(), n));
        }
        try {
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            out.save(tmp);
            java.nio.file.Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().warning("spawners.yml: " + e.getMessage());
        }
    }
}
