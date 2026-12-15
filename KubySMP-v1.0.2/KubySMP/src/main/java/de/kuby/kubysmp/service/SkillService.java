package de.kuby.kubysmp.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.StatsService;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stats (nur SMP): Spieler steigern mit Kuby-XP acht Werte. Wirkung über Attribut-Modifikatoren, die nur gelten,
 * solange der Spieler im SMP und nicht in einem Duell oder Turnier-Match ist (Luca 14.12.; ein Takt jede Sekunde und beim Weltwechsel setzt oder entfernt sie).
 * Flugkunst schiebt Elytra-Flüge leicht an (höchstens 1,75-fach), Ausdauer füllt einen Hunger-Vorrat (bis zu einer
 * zweiten Hungerleiste), der zuerst verbraucht wird. Stufen in plugins/KubySMP/skills.yml.
 */
public final class SkillService {

    public enum Skill {
        // Stufenzahl je Wert zwischen 5 und 12 (Luca 14.12.); Leben 10 = eine ganze Leiste, Tempo 5 = Speed II
        STAERKE("Stärke", "Mehr Schaden", KitData.Icon.DIAMOND_SWORD, TextColor.color(0xFF7A7A), curve(12, 500, 30000)),
        VERTEIDIGUNG("Verteidigung", "Mehr Rüstung", KitData.Icon.IRON_CHESTPLATE, TextColor.color(0xC8D4E0), curve(6, 1000, 22000)),
        LEBEN("Leben", "Mehr Herzen", KitData.Icon.GOLDEN_APPLE, TextColor.color(0xFF9AB0),
                new long[]{1000, 1500, 2500, 4000, 6000, 9000, 13000, 18000, 25000, 35000}),
        TEMPO("Geschwindigkeit", "Schneller laufen", KitData.Icon.FEATHER, TextColor.color(0xA8E8FF),
                new long[]{1500, 3500, 7000, 14000, 28000}),
        AUSDAUER("Ausdauer", "Hunger-Vorrat", KitData.Icon.COOKED_BEEF, TextColor.color(0xF8B35A), curve(10, 600, 18000)),
        LUNGE("Lungenvolumen", "Länger tauchen", KitData.Icon.NAUTILUS, TextColor.color(0x6FE0D8), curve(8, 500, 10000)),
        FLUG("Flugkunst", "Schneller mit Elytra", KitData.Icon.ELYTRA, TextColor.color(0xE0B8FF), curve(12, 1200, 60000)),
        ABBAU("Abbautempo", "Schneller abbauen", KitData.Icon.DIAMOND_PICKAXE, TextColor.color(0x7FE08A), curve(9, 600, 18000));

        public final String label, line;
        public final KitData.Icon icon;
        public final TextColor color;
        private final long[] costs;

        Skill(String label, String line, KitData.Icon icon, TextColor color, long[] costs) {
            this.label = label;
            this.line = line;
            this.icon = icon;
            this.color = color;
            this.costs = costs;
        }

        public int max() {
            return costs.length;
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

        /** XP für den Schritt von Stufe level auf level+1, -1 wenn ausgebaut. */
        public long cost(int level) {
            return level < 0 || level >= costs.length ? -1 : costs[level];
        }

        /** Wirkung auf einer Stufe als kurzer Text, z. B. „+20 % Schaden“. */
        public String effect(int level) {
            if (level <= 0) return "noch keine Wirkung";
            return switch (this) {
                case STAERKE -> "+" + (level * 2) + " % Schaden";
                case VERTEIDIGUNG -> "+" + level + " Rüstung";
                case LEBEN -> "+" + level + (level == 1 ? " Herz" : " Herzen");
                case TEMPO -> "+" + (level * 8) + " %" + (level == max() ? " (wie Speed II)" : " Tempo");
                case AUSDAUER -> "Vorrat " + fmt(level * RESERVE_PER_LEVEL / 2.0) + (level * RESERVE_PER_LEVEL == 2 ? " Keule" : " Keulen");
                case LUNGE -> "Luft hält " + fmt(1 + level * 0.25) + "x so lange";
                case FLUG -> "Elytra " + fmt(flight(level)) + "x so schnell";
                case ABBAU -> "+" + (level * 5) + " % Abbautempo";
            };
        }

        private static String fmt(double v) {
            String s = String.format(java.util.Locale.GERMANY, "%.2f", v);
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            return s.endsWith(",") ? s.substring(0, s.length() - 1) : s;
        }
    }

    /** Hungerpunkte Vorrat je Ausdauer-Stufe: 10 Stufen x 2 = 20 = eine ganze zweite Hungerleiste. */
    public static final int RESERVE_PER_LEVEL = 2;

    /** Elytra-Faktor auf einer Stufe: gleichmäßig bis 1,75 auf der höchsten Stufe (Lucas Grenze, 15.12.; vorher 1,25). */
    public static double flight(int level) {
        return 1 + 0.75 * level / Skill.FLUG.max();
    }

    /** Takt der Flugkunst in Ticks und die Elytra-Bremse von Minecraft (0,99 je Tick). */
    private static final int FLIGHT_TICKS = 5;
    private static final double DRAG_N = Math.pow(0.99, FLIGHT_TICKS);

    private final KubyPlugins plugin;
    private final File file;
    private final Map<UUID, EnumMap<Skill, Integer>> levels = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> reserve = new ConcurrentHashMap<>();
    /** Selbst gewähltes Lauftempo in Prozent (0 = aus); fehlt = volle Stufe (Luca 15.12.). */
    private final Map<UUID, Integer> tempoWahl = new ConcurrentHashMap<>();
    private final Map<UUID, Location> lastPos = new HashMap<>();
    private final Map<Skill, NamespacedKey> keys = new EnumMap<>(Skill.class);
    private boolean dirty;

    public SkillService(KubyPlugins plugin, org.bukkit.plugin.Plugin owner) {
        this.plugin = plugin;
        this.file = new File(owner.getDataFolder(), "skills.yml");
        for (Skill s : Skill.values()) keys.put(s, new NamespacedKey(owner, "skill_" + s.name().toLowerCase(java.util.Locale.ROOT)));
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
                int lv = Math.max(0, Math.min(s.max(), y.getInt(id + "." + s.name().toLowerCase(java.util.Locale.ROOT))));
                if (lv > 0) m.put(s, lv);
            }
            levels.put(u, m);
            int r = y.getInt(id + ".vorrat");
            if (r > 0) reserve.put(u, r);
            if (y.isInt(id + ".tempo")) tempoWahl.put(u, Math.max(0, y.getInt(id + ".tempo")));
        }
        Bukkit.getScheduler().runTaskTimer(owner, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) apply(p);
            if (dirty) save();
        }, 40L, 20L);
        Bukkit.getScheduler().runTaskTimer(owner, this::flightTick, 20L, FLIGHT_TICKS);
    }

    public int level(UUID id, Skill s) {
        EnumMap<Skill, Integer> m = levels.get(id);
        return m == null ? 0 : m.getOrDefault(s, 0);
    }

    public boolean inSmp(Player p) {
        return ModeService.SMP.equals(plugin.modes().modeOf(p.getUniqueId()));
    }

    /** Stats wirken: im SMP und nicht im Duell (auch Turnier-Matches laufen als Duell). */
    public boolean active(Player p) {
        if (!inSmp(p)) return false;
        de.kuby.kubysmp.KubySMP smp = de.kuby.kubysmp.KubySMP.get();
        return smp == null || smp.duels() == null || !smp.duels().isDueling(p.getUniqueId());
    }

    /** Eine Stufe kaufen. Null bei Erfolg, sonst der Grund. */
    public synchronized String upgrade(Player p, Skill s) {
        if (!inSmp(p)) return "Stats steigerst du im SMP.";
        int lv = level(p.getUniqueId(), s);
        long cost = s.cost(lv);
        if (cost < 0) return s.label + " ist schon ausgebaut.";
        StatsService.Stats st = plugin.stats().get(p.getUniqueId());
        if (st.xp < cost) return "Dir fehlen noch " + Msg.coins(cost - st.xp) + " XP.";
        st.xp -= cost;
        plugin.stats().save();
        levels.computeIfAbsent(p.getUniqueId(), k -> new EnumMap<>(Skill.class)).put(s, lv + 1);
        if (s == Skill.TEMPO) tempoWahl.remove(p.getUniqueId());
        dirty = true;
        save();
        apply(p);
        return null;
    }

    /** Admin: Stufen eines Spielers zurücksetzen (ohne XP-Erstattung). */
    public synchronized void reset(UUID id) {
        levels.remove(id);
        reserve.remove(id);
        tempoWahl.remove(id);
        dirty = true;
        Player p = Bukkit.getPlayer(id);
        if (p != null) apply(p);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Wirkung
    // ---------------------------------------------------------------------------------------------------------------

    /** Setzt die Modifikatoren nach Stufe (im SMP) bzw. entfernt sie (anderswo). */
    public void apply(Player p) {
        boolean on = active(p);
        UUID id = p.getUniqueId();
        set(p, Attribute.ATTACK_DAMAGE, Skill.STAERKE, on ? level(id, Skill.STAERKE) * 0.02 : 0,
                AttributeModifier.Operation.ADD_SCALAR);
        set(p, Attribute.ARMOR, Skill.VERTEIDIGUNG, on ? level(id, Skill.VERTEIDIGUNG) : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.MAX_HEALTH, Skill.LEBEN, on ? level(id, Skill.LEBEN) * 2.0 : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.MOVEMENT_SPEED, Skill.TEMPO, on ? tempoPercent(id) / 100.0 : 0,
                AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        set(p, Attribute.OXYGEN_BONUS, Skill.LUNGE, on ? level(id, Skill.LUNGE) * 0.25 : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(p, Attribute.BLOCK_BREAK_SPEED, Skill.ABBAU, on ? level(id, Skill.ABBAU) * 0.05 : 0,
                AttributeModifier.Operation.ADD_SCALAR);
        // Herzen über dem neuen Maximum kappt Minecraft selbst
    }

    /** Alle Modifikatoren weg (beim Abschalten des Plugins). */
    public void clear(Player p) {
        for (Attribute a : new Attribute[]{Attribute.ATTACK_DAMAGE, Attribute.ARMOR, Attribute.MAX_HEALTH,
                Attribute.MOVEMENT_SPEED, Attribute.OXYGEN_BONUS, Attribute.BLOCK_BREAK_SPEED}) {
            AttributeInstance ai = p.getAttribute(a);
            if (ai == null) continue;
            for (NamespacedKey k : keys.values()) ai.removeModifier(k);
        }
    }

    private void set(Player p, Attribute attr, Skill s, double amount, AttributeModifier.Operation op) {
        AttributeInstance ai = p.getAttribute(attr);
        if (ai == null) return;
        NamespacedKey key = keys.get(s);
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
    // Lauftempo selbst wählen: aus, jede gekaufte Stufe, dazu Speed I (+20 %) ab Stufe 3 (Luca 15.12.)
    // ---------------------------------------------------------------------------------------------------------------

    /** Prozent je Tempo-Stufe und die Werte, die den Speed-Tränken entsprechen. */
    public static final int TEMPO_STEP = 8, SPEED_I = 20, SPEED_II = 40;

    /** Wählbare Tempi in Prozent bei einer gekauften Stufe, aufsteigend: 0 (aus), 8, 16, 20 (Speed I), 24, ... */
    public static java.util.List<Integer> tempoChoices(int level) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        out.add(0);
        for (int i = 1; i <= level; i++) {
            int pct = i * TEMPO_STEP;
            if (pct > SPEED_I && !out.contains(SPEED_I)) out.add(SPEED_I);
            out.add(pct);
        }
        return out;
    }

    /** Volle Wirkung der gekauften Stufe in Prozent. */
    public int tempoFull(UUID id) {
        return level(id, Skill.TEMPO) * TEMPO_STEP;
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
        return "+" + pct + " %";
    }

    /** Wert aus einem Befehl: aus, voll, speed1, speed2, 1 bis 5 (Stufe) oder Prozent wie 20%. -1 = unbekannt. */
    public int parseTempo(UUID id, String arg) {
        String a = arg.toLowerCase(java.util.Locale.ROOT).replace(" ", "").replace("_", "");
        switch (a) {
            case "aus", "off", "0" -> { return 0; }
            case "voll", "an", "on", "max" -> { return tempoFull(id); }
            case "speed1", "speedi", "s1" -> { return SPEED_I; }
            case "speed2", "speedii", "s2" -> { return SPEED_II; }
            default -> { }
        }
        try {
            if (a.endsWith("%")) return Integer.parseInt(a.substring(0, a.length() - 1));
            int lv = Integer.parseInt(a);
            return lv >= 1 && lv <= Skill.TEMPO.max() ? lv * TEMPO_STEP : -1;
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
        Map<UUID, Boolean> ids = new HashMap<>();
        levels.keySet().forEach(k -> ids.put(k, true));
        reserve.keySet().forEach(k -> ids.put(k, true));
        tempoWahl.keySet().forEach(k -> ids.put(k, true));
        for (UUID id : ids.keySet()) {
            EnumMap<Skill, Integer> m = levels.get(id);
            if (m != null) m.forEach((s, lv) -> y.set(id + "." + s.name().toLowerCase(java.util.Locale.ROOT), lv));
            int r = reserve(id);
            if (r > 0) y.set(id + ".vorrat", r);
            Integer t = tempoWahl.get(id);
            if (t != null) y.set(id + ".tempo", t);
        }
        try {
            file.getParentFile().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("skills.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
