package de.kuby.kubysmp.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.StatsService;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stats (nur SMP): Spieler steigern mit Kuby-XP zehn Werte. Wirkung über Attribut-Modifikatoren, die nur gelten,
 * solange der Spieler im SMP und nicht in einem Duell oder Turnier-Match ist (Luca 14.12.; ein Takt jede Sekunde und beim Weltwechsel setzt oder entfernt sie).
 * Flugkunst schiebt Elytra-Flüge leicht an (höchstens 1,75-fach), Ausdauer füllt einen Hunger-Vorrat (bis zu einer
 * zweiten Hungerleiste), der zuerst verbraucht wird. Seit 15.12.: Schwertmeister (Bluten), Bogenschütze und fünf
 * Klassen mit je zwei Priority-Skills (Bonusstufen oder Rabatt). Stufen in plugins/KubySMP/skills.yml.
 */
public final class SkillService {

    /** Speed-Tränke in Prozent Lauftempo. */
    public static final int TEMPO_STEP = 8, SPEED_I = 20, SPEED_II = 40, SPEED_III = 60;

    public enum Skill {
        // Stufenzahl je Wert zwischen 5 und 12 (Luca 14.12.); Leben 10 = eine ganze Leiste, Tempo 5 = Speed II (mit
        // Jäger-Bonus Speed III, Luca 15.12.). Reihenfolge nach Klassen (je zwei nebeneinander im Fenster).
        // capped = Lucas Grenze, dort gibt die Klasse keine Bonusstufen, sondern einen Rabatt (Luca 15.12.)
        STAERKE("Stärke", "Mehr Schaden", KitData.Icon.DIAMOND_SWORD, TextColor.color(0xFF7A7A), false, curve(12, 500, 30000)),
        // Luca 15.12.: Bluten bis 1,5 Herzen je Sekunde (erst 2,5 gewünscht, dann schwächer), auf Stufe 5 dazu
        // +0,35 Angriffstempo, +0,75 Rückstoß, +1 Block Reichweite
        SCHWERT("Schwertmeister", "Gegner bluten lassen", KitData.Icon.NETHERITE_SWORD, TextColor.color(0xE04848), true,
                curve(5, 2000, 40000)),
        BOGEN("Bogenschütze", "Stärkere Pfeile", KitData.Icon.BOW, TextColor.color(0xD8B47A), false, curve(8, 800, 30000)),
        TEMPO("Geschwindigkeit", "Schneller laufen", KitData.Icon.FEATHER, TextColor.color(0xA8E8FF), false,
                new long[]{1500, 3500, 7000, 14000, 28000}),
        VERTEIDIGUNG("Verteidigung", "Mehr Rüstung", KitData.Icon.IRON_CHESTPLATE, TextColor.color(0xC8D4E0), false, curve(6, 1000, 22000)),
        // Luca 19.12.: ohne Klasse eine halbe Leiste (5 Herzen), als Wächter eine volle (10): 5 Grundstufen, 5 Bonusstufen
        LEBEN("Leben", "Mehr Herzen", KitData.Icon.GOLDEN_APPLE, TextColor.color(0xFF9AB0), false, 5,
                new long[]{1000, 1500, 2500, 4000, 6000, 9000, 13000, 18000, 25000, 35000}),
        ABBAU("Abbautempo", "Schneller abbauen", KitData.Icon.DIAMOND_PICKAXE, TextColor.color(0x7FE08A), false, curve(9, 600, 18000)),
        AUSDAUER("Ausdauer", "Hunger-Vorrat", KitData.Icon.COOKED_BEEF, TextColor.color(0xF8B35A), true, curve(10, 600, 18000)),
        FLUG("Flugkunst", "Schneller mit Elytra", KitData.Icon.ELYTRA, TextColor.color(0xE0B8FF), true, curve(12, 1200, 60000)),
        LUNGE("Lungenvolumen", "Länger tauchen", KitData.Icon.NAUTILUS, TextColor.color(0x6FE0D8), false, curve(8, 500, 10000));

        public final String label, line;
        public final KitData.Icon icon;
        public final TextColor color;
        /** Lucas Grenze: keine Bonusstufen über die Klasse, stattdessen Rabatt. */
        public final boolean capped;
        /** Grundstufen ohne Klasse; kleiner als die Preisliste = die übrigen Stufen gibt es nur mit der Klasse. */
        private final int base;
        private final long[] costs;

        Skill(String label, String line, KitData.Icon icon, TextColor color, boolean capped, long[] costs) {
            this(label, line, icon, color, capped, costs.length, costs);
        }

        Skill(String label, String line, KitData.Icon icon, TextColor color, boolean capped, int base, long[] costs) {
            this.base = base;
            this.label = label;
            this.line = line;
            this.icon = icon;
            this.color = color;
            this.capped = capped;
            this.costs = costs;
        }

        /** Grundstufen ohne Klasse. */
        public int max() {
            return base;
        }

        /** Höchste Stufe mit Klassen-Bonus. */
        public int maxBonus() {
            if (base < costs.length) return costs.length;
            return costs.length + (capped ? 0 : BONUS_LEVELS);
        }

        /** Preise von first bis last, gleichmäßig ansteigend (jede Stufe um denselben Faktor), auf runde Zahlen. */
        private static long[] curve(int levels, long first, long last) {
            long[] out = new long[levels];
            for (int i = 0; i < levels; i++) {
                double v = first * Math.pow((double) last / first, i / (double) (levels - 1));
                long step = v < 1000 ? 50 : v < 10000 ? 250 : 500;
                out[i] = Math.max(step, Math.round(v / step) * step);
            }
            return out;
        }

        /** XP für den Schritt von Stufe level auf level+1 (Bonusstufen je 40 % teurer als die vorige), -1 wenn ausgebaut. */
        public long cost(int level) {
            if (level < 0 || level >= maxBonus()) return -1;
            if (level < costs.length) return costs[level];
            double v = costs[costs.length - 1] * Math.pow(1.4, level - costs.length + 1);
            return Math.round(v / 500) * 500;
        }

        /** Wirkung auf einer Stufe als kurzer Text, z. B. „+20 % Schaden“. */
        public String effect(int level) {
            if (level <= 0) return "noch keine Wirkung";
            return switch (this) {
                case STAERKE -> "+" + (level * 2) + " % Schaden";
                case SCHWERT -> "Bluten " + fmt(bleedHearts(level)) + " Herzen/s";
                case BOGEN -> "+" + (level * BOW_STEP) + " % Pfeilschaden";
                case VERTEIDIGUNG -> "+" + level + " Rüstung";
                case LEBEN -> "+" + level + (level == 1 ? " Herz" : " Herzen");
                case TEMPO -> tempoAt(level) == SPEED_II ? "+40 % (wie Speed II)" : tempoAt(level) == SPEED_III
                        ? "+60 % (wie Speed III)" : "+" + tempoAt(level) + " % Tempo";
                case AUSDAUER -> "Vorrat " + fmt(level * RESERVE_PER_LEVEL / 2.0) + (level * RESERVE_PER_LEVEL == 2 ? " Keule" : " Keulen");
                case LUNGE -> "Luft hält " + fmt(1 + level * 0.25) + "x so lange";
                case FLUG -> "Elytra " + fmt(flight(level)) + "x so schnell";
                case ABBAU -> "+" + (level * 5) + " % Abbautempo";
            };
        }

        /** Ausführliche Wirkung (Hover, Truhe): bei den zwei neuen Skills alle Teile. */
        public String detail(int level) {
            if (level <= 0) return line;
            return switch (this) {
                case SCHWERT -> "Bluten " + fmt(bleedHearts(level)) + " Herzen/s für " + BLEED_SECONDS + " s, +"
                        + fmt(level * 0.07) + " Angriffstempo, +" + fmt(level * 0.15) + " Rückstoß, +" + fmt(level * 0.2)
                        + " Reichweite";
                case BOGEN -> "+" + (level * BOW_STEP) + " % Schaden, +" + (level * BOW_STEP) + " % Reichweite, "
                        + (level * BOW_STEP) + " % schneller gespannt";
                default -> effect(level);
            };
        }

        static String fmt(double v) {
            String s = String.format(java.util.Locale.GERMANY, "%.2f", v);
            while (s.contains(",") && s.endsWith("0")) s = s.substring(0, s.length() - 1);
            return s.endsWith(",") ? s.substring(0, s.length() - 1) : s;
        }
    }

    /** Hungerpunkte Vorrat je Ausdauer-Stufe: 10 Stufen x 2 = 20 = eine ganze zweite Hungerleiste. */
    public static final int RESERVE_PER_LEVEL = 2;

    /** Bonusstufen der Priority-Skills einer Klasse (Luca: „ugf 2-5“, Vorschlag 3 bestätigt 15.12.). */
    public static final int BONUS_LEVELS = 3;
    /** Rabatt der Klasse auf Skills mit Lucas Grenze (Schwertmeister, Ausdauer, Flugkunst). */
    public static final double CLASS_DISCOUNT = 0.30;
    /** Klassenwechsel: erste Wahl und erster Wechsel kostenlos, dann Juwelen; Warrior (und höher) gratis mit 1 h Pause. */
    public static final int SWITCH_JEWELS = 550, FREE_SWITCHES = 2;
    public static final long WARRIOR_COOLDOWN_MS = 60 * 60 * 1000L;
    public static final String WARRIOR_PERM = "kuby.rank.warrior";
    /** Bogenschütze: je Stufe +4 % Schaden, Reichweite und Spanntempo. */
    public static final int BOW_STEP = 4;
    /** Bluten dauert 3 Sekunden, ein neuer Treffer startet es neu (stapelt nicht). */
    public static final int BLEED_SECONDS = 3;

    /** Herzen Bluten je Sekunde: gleichmäßig bis 1,5 auf Stufe 5 (Lucas Grenze 15.12.). */
    public static double bleedHearts(int level) {
        return 1.5 * Math.min(level, Skill.SCHWERT.max()) / Skill.SCHWERT.max();
    }

    /** Lauftempo in Prozent auf einer Stufe: 8 % je Grundstufe (5 = Speed II), die Bonusstufen bis Speed III. */
    public static int tempoAt(int level) {
        int base = Skill.TEMPO.max();
        if (level <= base) return Math.max(0, level) * TEMPO_STEP;
        int extra = Math.min(level - base, BONUS_LEVELS);
        return SPEED_II + (int) Math.round((SPEED_III - SPEED_II) * extra / (double) BONUS_LEVELS);
    }

    /** Die fünf Klassen, je zwei Priority-Skills (Luca 15.12.). */
    public enum Klasse {
        KRIEGER("Krieger", "Nahkampf mit dem Schwert", KitData.Icon.NETHERITE_SWORD, TextColor.color(0xFF6A5A), Skill.STAERKE, Skill.SCHWERT),
        JAEGER("Jäger", "Bogen und Tempo", KitData.Icon.BOW, TextColor.color(0xD8B47A), Skill.BOGEN, Skill.TEMPO),
        WAECHTER("Wächter", "Viel aushalten", KitData.Icon.DIAMOND_CHESTPLATE, TextColor.color(0x8FD0FF), Skill.VERTEIDIGUNG, Skill.LEBEN),
        BERGMANN("Bergmann", "Abbauen und durchhalten", KitData.Icon.NETHERITE_PICKAXE, TextColor.color(0x7FE08A), Skill.ABBAU, Skill.AUSDAUER),
        ENTDECKER("Entdecker", "Fliegen und tauchen", KitData.Icon.COMPASS, TextColor.color(0xE0B8FF), Skill.FLUG, Skill.LUNGE);

        public final String label, line;
        public final KitData.Icon icon;
        public final TextColor color;
        public final Skill a, b;

        Klasse(String label, String line, KitData.Icon icon, TextColor color, Skill a, Skill b) {
            this.label = label;
            this.line = line;
            this.icon = icon;
            this.color = color;
            this.a = a;
            this.b = b;
        }

        public boolean has(Skill s) {
            return s == a || s == b;
        }

        /** Was die Klasse einem ihrer Skills bringt: „+3 Stufen“ oder „30 % billiger“. */
        public static String perk(Skill s) {
            return s.capped ? Math.round(CLASS_DISCOUNT * 100) + " % billiger" : "+" + (s.maxBonus() - s.max()) + " Stufen";
        }

        public static Klasse parse(String s) {
            if (s == null) return null;
            String a = s.toLowerCase(java.util.Locale.ROOT).replace("ä", "ae");
            for (Klasse k : values()) {
                if (k.name().equalsIgnoreCase(a) || k.label.equalsIgnoreCase(s)) return k;
            }
            return null;
        }
    }

    /** Elytra-Faktor auf einer Stufe: gleichmäßig bis 1,75 auf der höchsten Stufe (Lucas Grenze, 15.12.; vorher 1,25). */
    public static double flight(int level) {
        return 1 + 0.75 * level / Skill.FLUG.max();
    }

    /** Takt der Flugkunst in Ticks und die Elytra-Bremse von Minecraft (0,99 je Tick). */
    private static final int FLIGHT_TICKS = 5;
    private static final double DRAG_N = Math.pow(0.99, FLIGHT_TICKS);

    /** Ein blutendes Wesen: wer es verursacht hat, Schaden je Sekunde (Lebenspunkte), restliche Sekunden. */
    private record Bleed(UUID attacker, double perSecond, int left) {}

    private final KubyPlugins plugin;
    private final File file;
    private final Map<UUID, EnumMap<Skill, Integer>> levels = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> reserve = new ConcurrentHashMap<>();
    /** Selbst gewähltes Lauftempo in Prozent (0 = aus); fehlt = volle Stufe (Luca 15.12.). */
    private final Map<UUID, Integer> tempoWahl = new ConcurrentHashMap<>();
    private final Map<UUID, Klasse> klasse = new ConcurrentHashMap<>();
    /** Wie oft gewählt (erste Wahl zählt mit) und wann zuletzt. */
    private final Map<UUID, Integer> wechsel = new ConcurrentHashMap<>();
    private final Map<UUID, Long> wechselZeit = new ConcurrentHashMap<>();
    private final Map<UUID, Bleed> bleeds = new ConcurrentHashMap<>();
    private final Map<UUID, Location> lastPos = new HashMap<>();
    private final Map<Skill, NamespacedKey> keys = new EnumMap<>(Skill.class);
    private final NamespacedKey swordSpeed, swordKnock, swordReach;
    private boolean dirty;

    public SkillService(KubyPlugins plugin, org.bukkit.plugin.Plugin owner) {
        this.plugin = plugin;
        this.file = new File(owner.getDataFolder(), "skills.yml");
        for (Skill s : Skill.values()) keys.put(s, new NamespacedKey(owner, "skill_" + s.name().toLowerCase(java.util.Locale.ROOT)));
        swordSpeed = new NamespacedKey(owner, "skill_schwert_tempo");
        swordKnock = new NamespacedKey(owner, "skill_schwert_rueckstoss");
        swordReach = new NamespacedKey(owner, "skill_schwert_reichweite");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String id : y.getKeys(false)) {
            UUID u;
            try {
                u = UUID.fromString(id);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            EnumMap<Skill, Integer> m = new EnumMap<>(Skill.class);
            for (Skill s : Skill.values()) {
                int lv = Math.max(0, Math.min(s.maxBonus(), y.getInt(id + "." + s.name().toLowerCase(java.util.Locale.ROOT))));
                if (lv > 0) m.put(s, lv);
            }
            levels.put(u, m);
            int r = y.getInt(id + ".vorrat");
            if (r > 0) reserve.put(u, r);
            if (y.isInt(id + ".tempo")) tempoWahl.put(u, Math.max(0, y.getInt(id + ".tempo")));
            Klasse k = y.isString(id + ".klasse") ? Klasse.parse(y.getString(id + ".klasse")) : null;
            if (k != null) klasse.put(u, k);
            if (y.getInt(id + ".wechsel") > 0) wechsel.put(u, y.getInt(id + ".wechsel"));
            if (y.getLong(id + ".wechsel_zeit") > 0) wechselZeit.put(u, y.getLong(id + ".wechsel_zeit"));
        }
        Bukkit.getScheduler().runTaskTimer(owner, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) apply(p);
            bleedTick();
            if (dirty) save();
        }, 40L, 20L);
        Bukkit.getScheduler().runTaskTimer(owner, () -> {
            flightTick();
            bleedParticles();
        }, 20L, FLIGHT_TICKS);
    }

    /** Gekaufte Stufe (kann über der Grenze der jetzigen Klasse liegen, dann wirkt nur bis dahin). */
    public int stored(UUID id, Skill s) {
        EnumMap<Skill, Integer> m = levels.get(id);
        return m == null ? 0 : m.getOrDefault(s, 0);
    }

    /** Wirksame Stufe: gekauft, höchstens bis zur Grenze mit der jetzigen Klasse. */
    public int level(UUID id, Skill s) {
        return Math.min(stored(id, s), max(id, s));
    }

    /** Höchste Stufe für diesen Spieler (mit Klassen-Bonus). */
    public int max(UUID id, Skill s) {
        Klasse k = klasse.get(id);
        return k != null && k.has(s) ? s.maxBonus() : s.max();
    }

    /** Preis der nächsten Stufe für diesen Spieler (mit Klassen-Rabatt), -1 wenn ausgebaut. */
    public long cost(UUID id, Skill s) {
        int lv = stored(id, s);
        if (lv >= max(id, s)) return -1;
        long c = s.cost(lv);
        Klasse k = klasse.get(id);
        if (c > 0 && s.capped && k != null && k.has(s)) c = Math.max(50, Math.round(c * (1 - CLASS_DISCOUNT) / 50.0) * 50);
        return c;
    }

    public Klasse klasse(UUID id) {
        return klasse.get(id);
    }

    public boolean inSmp(Player p) {
        return ModeService.SMP.equals(plugin.modes().modeOf(p.getUniqueId()));
    }

    /** Stats wirken: im SMP, nicht im Duell (auch Turnier-Matches laufen als Duell) und nicht im Bosskampf (Luca 20.12.2026). */
    public boolean active(Player p) {
        if (!inSmp(p)) return false;
        de.kuby.kubysmp.KubySMP smp = de.kuby.kubysmp.KubySMP.get();
        if (smp != null && smp.bossArena() != null && smp.bossArena().istArena(p.getWorld())) return false;
        return smp == null || smp.duels() == null || !smp.duels().isDueling(p.getUniqueId());
    }

    /** Eine Stufe kaufen. Null bei Erfolg, sonst der Grund. */
    public synchronized String upgrade(Player p, Skill s) {
        if (!inSmp(p)) return "Stats steigerst du im SMP.";
        UUID id = p.getUniqueId();
        if (klasse.get(id) == null) return "Wähle zuerst eine Klasse.";
        int lv = stored(id, s);
        long cost = cost(id, s);
        if (cost < 0) return s.label + " ist schon ausgebaut.";
        StatsService.Stats st = plugin.stats().get(id);
        if (st.xp < cost) return "Dir fehlen noch " + Msg.coins(cost - st.xp) + " XP.";
        st.xp -= cost;
        plugin.stats().save();
        levels.computeIfAbsent(id, k -> new EnumMap<>(Skill.class)).put(s, lv + 1);
        if (s == Skill.TEMPO) tempoWahl.remove(id);
        dirty = true;
        save();
        apply(p);
        return null;
    }

    /** Admin: Stufen eines Spielers zurücksetzen (ohne XP-Erstattung). Die Klasse bleibt. */
    public synchronized void reset(UUID id) {
        levels.remove(id);
        reserve.remove(id);
        tempoWahl.remove(id);
        dirty = true;
        Player p = Bukkit.getPlayer(id);
        if (p != null) apply(p);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Klassen: erste Wahl und erster Wechsel kostenlos, danach 550 Juwelen; Warrior-Rang (und Legend, erbt ihn)
    // immer kostenlos, aber höchstens einmal je Stunde (Luca 15.12.)
    // ---------------------------------------------------------------------------------------------------------------

    /** Was der nächste Wechsel kostet: Juwelen (0 = kostenlos) und Wartezeit in ms (Warrior). */
    public record SwitchPrice(long jewels, long waitMs, boolean warrior) {
        public String label() {
            if (waitMs > 0) return "Wieder in " + Math.max(1, (waitMs + 59_999) / 60_000) + " Min.";
            return jewels <= 0 ? "Kostenlos" : Msg.coins(jewels) + " Juwelen";
        }
    }

    public SwitchPrice switchPrice(Player p) {
        UUID id = p.getUniqueId();
        if (wechsel.getOrDefault(id, 0) < FREE_SWITCHES) return new SwitchPrice(0, 0, false);
        if (p.hasPermission(WARRIOR_PERM)) {
            long wait = wechselZeit.getOrDefault(id, 0L) + WARRIOR_COOLDOWN_MS - System.currentTimeMillis();
            return new SwitchPrice(0, Math.max(0, wait), true);
        }
        return new SwitchPrice(SWITCH_JEWELS, 0, false);
    }

    /** Klasse wählen oder wechseln. Null bei Erfolg, sonst der Grund. */
    public synchronized String choose(Player p, Klasse k) {
        if (!inSmp(p)) return "Klassen wählst du im SMP.";
        UUID id = p.getUniqueId();
        if (k == klasse.get(id)) return "Das ist schon deine Klasse.";
        SwitchPrice price = switchPrice(p);
        if (price.waitMs() > 0) return "Als Warrior wechselst du kostenlos, aber nur einmal je Stunde. " + price.label();
        if (price.jewels() > 0 && !plugin.jewels().take(id, price.jewels())) {
            return "Dir fehlen Juwelen: " + Msg.coins(price.jewels()) + " nötig, du hast " + Msg.coins(plugin.jewels().balance(id)) + ".";
        }
        klasse.put(id, k);
        wechsel.merge(id, 1, Integer::sum);
        wechselZeit.put(id, System.currentTimeMillis());
        tempoWahl.remove(id);
        dirty = true;
        save();
        apply(p);
        return null;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Wirkung
    // ---------------------------------------------------------------------------------------------------------------

    /** Setzt die Modifikatoren nach Stufe (im SMP) bzw. entfernt sie (anderswo). */
    public void apply(Player p) {
        boolean on = active(p);
        UUID id = p.getUniqueId();
        set(p, Attribute.ATTACK_DAMAGE, keys.get(Skill.STAERKE), on ? level(id, Skill.STAERKE) * 0.02 : 0,
                AttributeModifier.Operation.ADD_SCALAR);
        set(p, Attribute.ARMOR, keys.get(Skill.VERTEIDIGUNG), on ? level(id, Skill.VERTEIDIGUNG) : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.MAX_HEALTH, keys.get(Skill.LEBEN), on ? level(id, Skill.LEBEN) * 2.0 : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.MOVEMENT_SPEED, keys.get(Skill.TEMPO), on ? tempoPercent(id) / 100.0 : 0,
                AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        set(p, Attribute.OXYGEN_BONUS, keys.get(Skill.LUNGE), on ? level(id, Skill.LUNGE) * 0.25 : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.BLOCK_BREAK_SPEED, keys.get(Skill.ABBAU), on ? level(id, Skill.ABBAU) * 0.05 : 0,
                AttributeModifier.Operation.ADD_SCALAR);
        int sw = on ? level(id, Skill.SCHWERT) : 0;
        set(p, Attribute.ATTACK_SPEED, swordSpeed, round(sw * 0.07), AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.ATTACK_KNOCKBACK, swordKnock, round(sw * 0.15), AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.ENTITY_INTERACTION_RANGE, swordReach, round(sw * 0.2), AttributeModifier.Operation.ADD_NUMBER);
        // Herzen über dem neuen Maximum kappt Minecraft selbst
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }

    /** Alle Modifikatoren weg (beim Abschalten des Plugins). */
    public void clear(Player p) {
        for (Attribute a : new Attribute[]{Attribute.ATTACK_DAMAGE, Attribute.ARMOR, Attribute.MAX_HEALTH,
                Attribute.MOVEMENT_SPEED, Attribute.OXYGEN_BONUS, Attribute.BLOCK_BREAK_SPEED, Attribute.ATTACK_SPEED,
                Attribute.ATTACK_KNOCKBACK, Attribute.ENTITY_INTERACTION_RANGE}) {
            AttributeInstance ai = p.getAttribute(a);
            if (ai == null) continue;
            for (NamespacedKey k : keys.values()) ai.removeModifier(k);
            ai.removeModifier(swordSpeed);
            ai.removeModifier(swordKnock);
            ai.removeModifier(swordReach);
        }
    }

    private void set(Player p, Attribute attr, NamespacedKey key, double amount, AttributeModifier.Operation op) {
        AttributeInstance ai = p.getAttribute(attr);
        if (ai == null) return;
        AttributeModifier cur = ai.getModifier(key);
        if (amount == 0) {
            if (cur != null) ai.removeModifier(key);
            return;
        }
        if (cur != null && cur.getAmount() == amount && cur.getOperation() == op) return;
        if (cur != null) ai.removeModifier(key);
        ai.addTransientModifier(new AttributeModifier(key, amount, op));
    }

    /**
     * Flugkunst: alle 5 Ticks die Fluggeschwindigkeit leicht erhöhen. Der Faktor ist so gewählt, dass sich das
     * Gleichgewicht aus Bremse und Schub bei {@link #flight} (höchste Stufe: 1,75-fach) einpendelt.
     */
    private void flightTick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            Location now = p.getLocation();
            Location before = lastPos.put(id, now);
            if (!p.isGliding() || before == null || before.getWorld() != now.getWorld()) continue;
            int lv = level(id, Skill.FLUG);
            if (lv <= 0 || !active(p) || p.isInWater()) continue;
            Vector v = now.toVector().subtract(before.toVector()).multiply(1.0 / FLIGHT_TICKS);
            double speed = v.length();
            // nur im echten Flug (kein Start, kein Teleport). Ab 6 Blöcken je Tick (430 km/h) kein Schub mehr: sonst
            // kommt das Laden der Welt nicht hinterher (bei 1,75x ginge ein Sturzflug weit darüber hinaus)
            if (speed < 0.3 || speed > 6.0) continue;
            double ratio = flight(lv);
            double m = (1 - (1 - DRAG_N) / ratio) / DRAG_N;
            p.setVelocity(v.multiply(m));
        }
    }

    public void forget(UUID id) {
        lastPos.remove(id);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Schwertmeister: Bluten (Luca 15.12.: hört nicht bei einem halben Herz auf, kann töten, wirkt auch auf Mobs)
    // ---------------------------------------------------------------------------------------------------------------

    /** Schwerttreffer: das Ziel blutet 3 Sekunden (ein neuer Treffer startet neu, stapelt nicht). */
    public void bleed(Player attacker, LivingEntity target) {
        int lv = level(attacker.getUniqueId(), Skill.SCHWERT);
        if (lv <= 0 || !active(attacker) || target == attacker) return;
        if (target instanceof Player tp && !bleedable(tp)) return;
        boolean fresh = !bleeds.containsKey(target.getUniqueId());
        bleeds.put(target.getUniqueId(), new Bleed(attacker.getUniqueId(), bleedHearts(lv) * 2, BLEED_SECONDS));
        if (fresh && target instanceof Player tp) showBleed(tp, BLEED_SECONDS);
    }

    public boolean bleeding(UUID id) {
        return bleeds.containsKey(id);
    }

    /** Spieler bluten nur im SMP außerhalb von Duellen und nicht im Kreativ- oder Zuschauermodus. */
    private boolean bleedable(Player p) {
        return active(p) && p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR;
    }

    /** Jede Sekunde: Schaden durch Bluten. Rüstung schützt nicht, der Kill zählt für den Angreifer. */
    private void bleedTick() {
        for (Iterator<Map.Entry<UUID, Bleed>> it = bleeds.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Bleed> e = it.next();
            Entity ent = Bukkit.getEntity(e.getKey());
            Bleed b = e.getValue();
            if (!(ent instanceof LivingEntity le) || !le.isValid() || le.isDead()
                    || (le instanceof Player tp && !bleedable(tp))) {
                it.remove();
                continue;
            }
            Player att = Bukkit.getPlayer(b.attacker());
            DamageSource src = att != null && att.getWorld() == le.getWorld()
                    ? DamageSource.builder(DamageType.MAGIC).withCausingEntity(att).withDirectEntity(att).build()
                    : DamageSource.builder(DamageType.MAGIC).build();
            // ohne Rückstoß und ohne die kurze Schutzzeit nach einem Treffer zu verändern (sonst würde das Bluten
            // die nächsten Schwertschläge schlucken)
            Vector vel = le.getVelocity();
            int noDmg = le.getNoDamageTicks();
            le.setNoDamageTicks(0);
            le.damage(b.perSecond(), src);
            le.setNoDamageTicks(noDmg);
            le.setVelocity(vel);
            int left = b.left() - 1;
            if (left <= 0 || le.isDead()) it.remove();
            else e.setValue(new Bleed(b.attacker(), b.perSecond(), left));
            if (le instanceof Player tp && !le.isDead()) showBleed(tp, Math.max(0, left));
        }
    }

    /** Rote Tropfen an blutenden Wesen (alle 5 Ticks). */
    private void bleedParticles() {
        if (bleeds.isEmpty()) return;
        Particle.DustOptions red = new Particle.DustOptions(Color.fromRGB(150, 10, 16), 1.1f);
        for (UUID id : bleeds.keySet()) {
            if (!(Bukkit.getEntity(id) instanceof LivingEntity le) || !le.isValid()) continue;
            Location at = le.getLocation().add(0, le.getHeight() * 0.6, 0);
            le.getWorld().spawnParticle(Particle.DUST, at, 4, le.getWidth() * 0.3, le.getHeight() * 0.25,
                    le.getWidth() * 0.3, 0, red);
            le.getWorld().spawnParticle(Particle.FALLING_DUST, at, 1, 0.15, 0.1, 0.15, 0,
                    org.bukkit.Material.REDSTONE_BLOCK.createBlockData());
        }
    }

    private void showBleed(Player p, int seconds) {
        if (plugin.hotbar() == null) return;
        Component c = Msg.parse(seconds > 0 ? "<dark_red>♥ <red>Du blutest <gray>(" + seconds + " s)" : "<gray>Das Bluten hat aufgehört.");
        plugin.hotbar().flash(p, c, 25, 2);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bogenschütze: mehr Schaden, mehr Reichweite, schneller gespannt (je Stufe 4 %)
    // ---------------------------------------------------------------------------------------------------------------

    /** Faktor auf die Spannkraft (schneller voll gespannt): 1,32 heißt, mit 76 % Spannung schon volle Kraft. */
    public double bowDraw(Player p) {
        return 1 + level(p.getUniqueId(), Skill.BOGEN) * BOW_STEP / 100.0;
    }

    /** Faktor auf Reichweite (Pfeiltempo) und auf den Schaden. */
    public double bowRange(Player p) {
        return bowDraw(p);
    }

    public double bowDamage(Player p) {
        return bowDraw(p);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Lauftempo selbst wählen: aus, jede gekaufte Stufe, dazu Speed I (+20 %) ab Stufe 3 (Luca 15.12.)
    // ---------------------------------------------------------------------------------------------------------------

    /** Wählbare Tempi in Prozent bei einer Stufe, aufsteigend: 0 (aus), 8, 16, 20 (Speed I), 24, ... */
    public static java.util.List<Integer> tempoChoices(int level) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        out.add(0);
        for (int i = 1; i <= level; i++) {
            int pct = tempoAt(i);
            if (pct > SPEED_I && !out.contains(SPEED_I)) out.add(SPEED_I);
            if (!out.contains(pct)) out.add(pct);
        }
        return out;
    }

    /** Volle Wirkung der Stufe in Prozent. */
    public int tempoFull(UUID id) {
        return tempoAt(level(id, Skill.TEMPO));
    }

    /** Wirksames Lauftempo in Prozent: die Wahl des Spielers, höchstens die gekaufte Stufe. */
    public int tempoPercent(UUID id) {
        int full = tempoFull(id);
        Integer w = tempoWahl.get(id);
        return w == null ? full : Math.min(w, full);
    }

    /** Wählt ein Tempo (wird auf die gekaufte Stufe begrenzt; volle Stufe = keine Begrenzung). */
    public void setTempo(Player p, int pct) {
        UUID id = p.getUniqueId();
        if (pct >= tempoFull(id)) tempoWahl.remove(id);
        else tempoWahl.put(id, Math.max(0, pct));
        dirty = true;
        apply(p);
    }

    /** Nächste Wahl im Kreis: aus, Stufe für Stufe, voll, wieder aus. Gibt das neue Tempo zurück. */
    public int cycleTempo(Player p) {
        UUID id = p.getUniqueId();
        java.util.List<Integer> ch = tempoChoices(level(id, Skill.TEMPO));
        int cur = tempoPercent(id), next = ch.get(0);
        for (int v : ch) if (v > cur) {
            next = v;
            break;
        }
        setTempo(p, next);
        return tempoPercent(id);
    }

    /** Text zu einem Tempo, z. B. „Aus“, „+16 %“, „Speed I (+20 %)“. */
    public static String tempoLabel(int pct) {
        if (pct <= 0) return "Aus";
        if (pct == SPEED_I) return "Speed I (+20 %)";
        if (pct == SPEED_II) return "Speed II (+40 %)";
        if (pct == SPEED_III) return "Speed III (+60 %)";
        return "+" + pct + " %";
    }

    /** Wert aus einem Befehl: aus, voll, speed1-3, 1 bis 8 (Stufe) oder Prozent wie 20%. -1 = unbekannt. */
    public int parseTempo(UUID id, String arg) {
        String a = arg.toLowerCase(java.util.Locale.ROOT).replace(" ", "").replace("_", "");
        switch (a) {
            case "aus", "off", "0" -> { return 0; }
            case "voll", "an", "on", "max" -> { return tempoFull(id); }
            case "speed1", "speedi", "s1" -> { return SPEED_I; }
            case "speed2", "speedii", "s2" -> { return SPEED_II; }
            case "speed3", "speediii", "s3" -> { return SPEED_III; }
            default -> { }
        }
        try {
            if (a.endsWith("%")) return Integer.parseInt(a.substring(0, a.length() - 1));
            int lv = Integer.parseInt(a);
            return lv >= 1 && lv <= Skill.TEMPO.maxBonus() ? tempoAt(lv) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Ausdauer: Hunger-Vorrat
    // ---------------------------------------------------------------------------------------------------------------

    public int reserveMax(UUID id) {
        return level(id, Skill.AUSDAUER) * RESERVE_PER_LEVEL;
    }

    public int reserve(UUID id) {
        return Math.min(reserve.getOrDefault(id, 0), reserveMax(id));
    }

    /** Hunger sinkt: zuerst den Vorrat verbrauchen. Gibt den neuen Hungerwert zurück. */
    public int onHungerDrop(Player p, int oldLevel, int newLevel) {
        UUID id = p.getUniqueId();
        int have = reserve(id);
        if (have <= 0 || newLevel >= oldLevel) return newLevel;
        int use = Math.min(oldLevel - newLevel, have);
        reserve.put(id, have - use);
        dirty = true;
        showReserve(p);
        return newLevel + use;
    }

    /** Essen über die volle Leiste hinaus: Überschuss in den Vorrat. */
    public void onOverflow(Player p, int overflow) {
        UUID id = p.getUniqueId();
        int max = reserveMax(id), have = reserve(id);
        if (overflow <= 0 || max <= 0 || have >= max) return;
        reserve.put(id, Math.min(max, have + overflow));
        dirty = true;
        showReserve(p);
    }

    public void onDeath(UUID id) {
        if (reserve.remove(id) != null) dirty = true;
    }

    /** Tod oder Verlassen: Bluten endet. */
    public void stopBleeding(UUID id) {
        bleeds.remove(id);
    }

    private void showReserve(Player p) {
        int max = reserveMax(p.getUniqueId()), have = reserve(p.getUniqueId());
        if (max <= 0 || plugin.hotbar() == null) return;
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < max / 2; i++) bar.append(i * 2 + 1 < have ? "<#F8B35A>■" : i * 2 < have ? "<#B07A3A>■" : "<dark_gray>■");
        Component c = Msg.parse("<gray>Hunger-Vorrat " + bar + " <white>" + have + "/" + max);
        plugin.hotbar().flash(p, c, 40, 1);
    }

    // ---------------------------------------------------------------------------------------------------------------

    public synchronized void save() {
        dirty = false;
        YamlConfiguration y = new YamlConfiguration();
        java.util.Set<UUID> ids = new java.util.HashSet<>();
        ids.addAll(levels.keySet());
        ids.addAll(reserve.keySet());
        ids.addAll(tempoWahl.keySet());
        ids.addAll(klasse.keySet());
        ids.addAll(wechsel.keySet());
        for (UUID id : ids) {
            EnumMap<Skill, Integer> m = levels.get(id);
            if (m != null) m.forEach((s, lv) -> y.set(id + "." + s.name().toLowerCase(java.util.Locale.ROOT), lv));
            int r = reserve(id);
            if (r > 0) y.set(id + ".vorrat", r);
            Integer t = tempoWahl.get(id);
            if (t != null) y.set(id + ".tempo", t);
            Klasse k = klasse.get(id);
            if (k != null) y.set(id + ".klasse", k.name().toLowerCase(java.util.Locale.ROOT));
            Integer w = wechsel.get(id);
            if (w != null) y.set(id + ".wechsel", w);
            Long wz = wechselZeit.get(id);
            if (wz != null) y.set(id + ".wechsel_zeit", wz);
        }
        try {
            file.getParentFile().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("skills.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
