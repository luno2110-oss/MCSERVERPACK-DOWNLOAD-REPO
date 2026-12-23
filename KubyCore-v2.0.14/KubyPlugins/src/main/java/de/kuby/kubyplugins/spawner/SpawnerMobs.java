package de.kuby.kubyplugins.spawner;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Tiere der Spawner (SMP, 15.12.2026): Name, Shop-Preis, Erfahrung je Mob und Drops. Die Werte liegen nah an Minecraft
 * (gleiche Drops, gleiche Mengen), damit sich ein Spawner wie eine echte Mob-Farm anfühlt. Jeder Wert lässt sich unter
 * spawner.mobs.&lt;TIER&gt; in der config ändern (preis, xp, name, kaufbar, drops: ["ROTTEN_FLESH:0-2", "IRON_INGOT:1:2.5"]).
 * Tiere ohne Eintrag (z. B. aus selten Dungeon-Spawnern) bekommen einen schlichten Eintrag ohne Drops, nur Erfahrung.
 */
public final class SpawnerMobs {

    /** Ein Drop: Menge min bis max, mit chance Prozent (100 = immer). */
    public record Drop(Material item, int min, int max, double chance) {
        /** Erwartete Menge je Mob. */
        public double mean() {
            return (min + max) / 2.0 * chance / 100.0;
        }
    }

    public record Mob(EntityType type, String name, long price, double xp, List<Drop> drops, boolean buyable) {
        /** Icon im Menü: erster Drop, sonst ein Spawner. */
        public Material icon() {
            return drops.isEmpty() ? Material.SPAWNER : drops.get(0).item();
        }
    }

    private final Map<EntityType, Mob> mobs = new LinkedHashMap<>();

    private record Def(String name, long price, double xp, boolean buyable, String... drops) {}

    /** Standardwerte. Preise: SMP ist der Modus mit viel Geld; ein Spawner (Stufe 1, allein) zahlt sich in etwa 1 bis 2
     *  Tagen Spielzeit ab, gestapelt und mit Stufen schneller. */
    private static final Map<EntityType, Def> DEFAULTS = new LinkedHashMap<>();

    static {
        def(EntityType.CHICKEN, "Huhn", 6_000, 2, true, "CHICKEN:1-1", "FEATHER:0-2");
        def(EntityType.PIG, "Schwein", 8_000, 2, true, "PORKCHOP:1-3");
        def(EntityType.SHEEP, "Schaf", 8_000, 2, true, "MUTTON:1-2", "WHITE_WOOL:1-1");
        def(EntityType.COW, "Kuh", 9_000, 2, true, "BEEF:1-3", "LEATHER:0-2");
        def(EntityType.RABBIT, "Kaninchen", 10_000, 2, true, "RABBIT:0-1", "RABBIT_HIDE:0-1", "RABBIT_FOOT:1-1:10");
        def(EntityType.SQUID, "Tintenfisch", 8_000, 2, true, "INK_SAC:1-3");
        def(EntityType.GLOW_SQUID, "Leuchttintenfisch", 20_000, 2, true, "GLOW_INK_SAC:1-3");
        def(EntityType.MOOSHROOM, "Pilzkuh", 15_000, 2, true, "BEEF:1-3", "LEATHER:0-2", "RED_MUSHROOM:1-1:15");
        def(EntityType.ZOMBIE, "Zombie", 15_000, 5, true, "ROTTEN_FLESH:0-2", "IRON_INGOT:1-1:2.5", "CARROT:1-1:1", "POTATO:1-1:1");
        def(EntityType.HUSK, "Wüstenzombie", 15_000, 5, true, "ROTTEN_FLESH:0-2", "IRON_INGOT:1-1:2.5", "SAND:1-1:10");
        def(EntityType.DROWNED, "Ertrunkener", 18_000, 5, true, "ROTTEN_FLESH:0-2", "COPPER_INGOT:1-1:11", "NAUTILUS_SHELL:1-1:1");
        def(EntityType.SKELETON, "Skelett", 15_000, 5, true, "BONE:0-2", "ARROW:0-2");
        def(EntityType.STRAY, "Eiswanderer", 18_000, 5, true, "BONE:0-2", "ARROW:0-2", "SNOWBALL:0-1");
        def(EntityType.SPIDER, "Spinne", 15_000, 5, true, "STRING:0-2", "SPIDER_EYE:1-1:33");
        def(EntityType.CAVE_SPIDER, "Höhlenspinne", 12_000, 5, true, "STRING:0-2", "SPIDER_EYE:1-1:33");
        def(EntityType.SILVERFISH, "Silberfischchen", 5_000, 5, false);
        def(EntityType.CREEPER, "Creeper", 25_000, 5, true, "GUNPOWDER:0-2");
        def(EntityType.SLIME, "Schleim", 30_000, 3, true, "SLIME_BALL:0-2");
        def(EntityType.MAGMA_CUBE, "Magmawürfel", 40_000, 3, true, "MAGMA_CREAM:1-1:25");
        def(EntityType.WITCH, "Hexe", 50_000, 5, true, "REDSTONE:0-2:40", "GLOWSTONE_DUST:0-2:40", "SUGAR:0-2:40", "GLASS_BOTTLE:0-2:40",
                "SPIDER_EYE:0-2:20");
        def(EntityType.ZOMBIFIED_PIGLIN, "Zombifizierter Piglin", 50_000, 5, true, "ROTTEN_FLESH:0-1", "GOLD_NUGGET:0-1", "GOLD_INGOT:1-1:2.5");
        def(EntityType.BLAZE, "Lohe", 60_000, 10, true, "BLAZE_ROD:0-1");
        def(EntityType.ENDERMAN, "Enderman", 80_000, 5, true, "ENDER_PEARL:0-1");
        def(EntityType.GUARDIAN, "Wächter", 100_000, 10, true, "PRISMARINE_SHARD:0-2", "COD:1-1:40", "PRISMARINE_CRYSTALS:1-1:40");
        def(EntityType.WITHER_SKELETON, "Witherskelett", 150_000, 5, true, "COAL:1-1:33", "BONE:0-2", "WITHER_SKELETON_SKULL:1-1:2.5");
        def(EntityType.IRON_GOLEM, "Eisengolem", 250_000, 0, true, "IRON_INGOT:3-5", "POPPY:0-2");
    }

    private static void def(EntityType t, String name, long price, double xp, boolean buyable, String... drops) {
        DEFAULTS.put(t, new Def(name, price, xp, buyable, drops));
    }

    public SpawnerMobs(FileConfiguration cfg) {
        reload(cfg);
    }

    public void reload(FileConfiguration cfg) {
        mobs.clear();
        ConfigurationSection over = cfg.getConfigurationSection("spawner.mobs");
        for (Map.Entry<EntityType, Def> e : DEFAULTS.entrySet()) {
            Def d = e.getValue();
            ConfigurationSection s = over == null ? null : over.getConfigurationSection(e.getKey().name());
            List<String> raw = s != null && s.isList("drops") ? s.getStringList("drops") : List.of(d.drops());
            mobs.put(e.getKey(), new Mob(e.getKey(), s == null ? d.name() : s.getString("name", d.name()),
                    s == null ? d.price() : Math.max(0, s.getLong("preis", d.price())), s == null ? d.xp() : s.getDouble("xp", d.xp()),
                    parse(raw), s == null ? d.buyable() : s.getBoolean("kaufbar", d.buyable())));
        }
        // weitere Tiere nur aus der config
        if (over != null) {
            for (String k : over.getKeys(false)) {
                EntityType t = typeOf(k);
                if (t == null || mobs.containsKey(t)) continue;
                ConfigurationSection s = over.getConfigurationSection(k);
                if (s == null) continue;
                mobs.put(t, new Mob(t, s.getString("name", pretty(t)), Math.max(0, s.getLong("preis", 20_000)), s.getDouble("xp", 5),
                        parse(s.getStringList("drops")), s.getBoolean("kaufbar", false)));
            }
        }
    }

    /** "ROTTEN_FLESH:0-2" oder "IRON_INGOT:1-1:2.5" (Menge min-max, Chance in Prozent). Unbekanntes wird übersprungen. */
    static List<Drop> parse(List<String> raw) {
        List<Drop> out = new ArrayList<>();
        for (String r : raw) {
            String[] a = r.trim().split(":");
            Material m = Material.matchMaterial(a[0]);
            if (m == null || !m.isItem() || m.isAir()) continue;
            int min = 1, max = 1;
            double chance = 100;
            try {
                if (a.length > 1) {
                    String[] mm = a[1].split("-");
                    min = Integer.parseInt(mm[0].trim());
                    max = mm.length > 1 ? Integer.parseInt(mm[1].trim()) : min;
                }
                if (a.length > 2) chance = Double.parseDouble(a[2].trim().replace(',', '.'));
            } catch (NumberFormatException ex) {
                continue;
            }
            out.add(new Drop(m, Math.max(0, Math.min(min, max)), Math.max(min, max), Math.max(0, Math.min(100, chance))));
        }
        return List.copyOf(out);
    }

    public static EntityType typeOf(String key) {
        if (key == null) return null;
        try {
            return EntityType.valueOf(key.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Name ohne Eintrag: „magma_cube“ → „Magma Cube“. */
    static String pretty(EntityType t) {
        StringBuilder b = new StringBuilder();
        for (String w : t.name().toLowerCase(Locale.ROOT).split("_")) {
            if (w.isEmpty()) continue;
            if (!b.isEmpty()) b.append(' ');
            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return b.toString();
    }

    /** Englischer Name zu einem Standardnamen („Lohe“ → „Blaze“); eigene Namen aus der config bleiben. */
    public static String english(EntityType t, String name) {
        Def d = t == null ? null : DEFAULTS.get(t);
        return d != null && d.name().equals(name) ? pretty(t) : name;
    }

    /** Eintrag für ein Tier, nie null (unbekannte Tiere: keine Drops, nur Erfahrung). */
    public Mob of(EntityType t) {
        Mob m = mobs.get(t);
        if (m != null) return m;
        return new Mob(t, t == null ? "Spawner" : pretty(t), 20_000, 5, List.of(), false);
    }

    public boolean known(EntityType t) {
        return mobs.containsKey(t);
    }

    public List<Mob> all() {
        return new ArrayList<>(mobs.values());
    }

    /** Kaufbare Tiere, günstigste zuerst. */
    public List<Mob> shop() {
        List<Mob> out = new ArrayList<>();
        for (Mob m : mobs.values()) if (m.buyable() && m.price() > 0) out.add(m);
        out.sort((a, b) -> Long.compare(a.price(), b.price()));
        return out;
    }

    /**
     * Drops für n Mobs. Bis 400 Mobs wird einzeln gewürfelt wie in Minecraft, darüber (lange offline, große Stapel)
     * anteilig nach der erwarteten Menge, damit ein Tick nicht tausende Würfe macht.
     */
    public static Map<Material, Long> roll(Mob mob, long n) {
        Map<Material, Long> out = new EnumMap<>(Material.class);
        if (n <= 0) return out;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (Drop d : mob.drops()) {
            long got = 0;
            if (n > 400) {
                double exp = d.mean() * n;
                got = (long) Math.floor(exp);
                if (r.nextDouble() < exp - got) got++;
            } else {
                for (long k = 0; k < n; k++) {
                    if (d.chance() < 100 && r.nextDouble() * 100 >= d.chance()) continue;
                    got += d.min() + (d.max() > d.min() ? r.nextInt(d.max() - d.min() + 1) : 0);
                }
            }
            if (got > 0) out.merge(d.item(), got, Long::sum);
        }
        return out;
    }
}
