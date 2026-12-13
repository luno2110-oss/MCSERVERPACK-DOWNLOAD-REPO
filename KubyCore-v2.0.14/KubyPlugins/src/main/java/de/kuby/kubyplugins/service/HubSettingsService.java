package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;

import java.util.List;

/** Einstellungen der Hub-Welt: Border, Tageszeit, Wetter, Musik und Begrüßung. Werden beim Start und bei Änderungen angewendet. */
public final class HubSettingsService {

    public static final List<String> WEATHER = List.of("CLEAR", "RAIN", "THUNDER");
    public static final List<Integer> TIMES = List.of(1000, 6000, 12000, 18000);

    private final KubyPlugins plugin;

    public HubSettingsService(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    public double border() { return plugin.getConfig().getDouble("hub-settings.border-size", 60); }
    public int time() { return plugin.getConfig().getInt("hub-settings.time", 6000); }
    public boolean timeLock() { return plugin.getConfig().getBoolean("hub-settings.time-lock", true); }
    public String weather() { return plugin.getConfig().getString("hub-settings.weather", "CLEAR").toUpperCase(java.util.Locale.ROOT); }
    public boolean weatherLock() { return plugin.getConfig().getBoolean("hub-settings.weather-lock", true); }
    public String music() { return plugin.getConfig().getString("hub-settings.music", ""); }
    public String joinText() { return plugin.getConfig().getString("hub-settings.join-text", "<gold>Willkommen in der Lobby!"); }

    public void set(String key, Object value) {
        plugin.getConfig().set("hub-settings." + key, value);
        plugin.saveConfig();
    }

    public World world() {
        return Bukkit.getWorld(plugin.modes().worldOf(ModeService.HUB));
    }

    /** Wendet alle Einstellungen auf die Hub-Welt an (die Weltgrenze wird dabei nicht verkleinert). */
    public void applyAll() {
        World w = world();
        if (w == null) return;
        applyBorder(w, false);
        w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, !timeLock());
        w.setGameRule(GameRule.DO_WEATHER_CYCLE, !weatherLock());
        w.setTime(time());
        applyWeather(w);
    }

    /**
     * Weltgrenze des Hubs (Besitzer 13.12.2026: „nach einem Server Neustart wird die Worldboarder zurückgesetzt Spieler
     * Spawnen dort und sterben sofort“). Früher setzte jeder Start die Größe auf hub-settings.border-size (60) und
     * ließ die Mitte bei 0/0: eine beim Bauen gewachsene Grenze schrumpfte, und lag der Spawn außerhalb, starben die
     * Spieler an der Grenze. Jetzt: Größe = die größere von Einstellung und aktueller Grenze (exact = genau die
     * Einstellung, nur aus dem Hub-Editor), der Spawn liegt immer innen (sonst Mitte auf den Spawn), die Grenze
     * macht im Hub keinen Schaden, und wer draußen steht, kommt zum Spawn ({@link #rescue}).
     */
    public void applyBorder(World w, boolean exact) {
        WorldBorder b = w.getWorldBorder();
        double size = exact ? border() : Math.max(border(), b.getSize() >= 5.9e7 ? 0 : b.getSize());
        if (size < 20) size = 20;
        org.bukkit.Location s = plugin.modes().spawnOf(ModeService.HUB);
        if (s != null && s.getWorld() != null && s.getWorld().equals(w)) {
            double half = size / 2.0 - 4;
            org.bukkit.Location c = b.getCenter();
            if (Math.abs(s.getX() - c.getX()) > half || Math.abs(s.getZ() - c.getZ()) > half) b.setCenter(s.getX(), s.getZ());
        }
        if (Math.abs(b.getSize() - size) > 1e-6) b.setSize(size);
        if (!exact && size > border()) set("border-size", size);
        b.setDamageAmount(0);
        b.setDamageBuffer(0);
        startRescue();
    }

    private org.bukkit.scheduler.BukkitTask rescueTask;

    private void startRescue() {
        if (rescueTask != null) return;
        rescueTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            World w = world();
            if (w != null) for (Player p : w.getPlayers()) rescue(p);
        }, 40L, 40L);
    }

    /** Spieler außerhalb der Hub-Grenze zum Hub-Spawn bringen. */
    public void rescue(Player p) {
        World w = world();
        if (w == null || !p.getWorld().equals(w) || w.getWorldBorder().isInside(p.getLocation())) return;
        org.bukkit.Location s = plugin.modes().spawnOf(ModeService.HUB);
        if (s != null && w.getWorldBorder().isInside(s)) de.kuby.kubyplugins.util.Teleports.free(p).teleport(s);
    }

    private void applyWeather(World w) {
        switch (weather()) {
            case "RAIN" -> { w.setStorm(true); w.setThundering(false); }
            case "THUNDER" -> { w.setStorm(true); w.setThundering(true); }
            default -> { w.setStorm(false); w.setThundering(false); }
        }
    }

    /** Begrüßung beim Betreten der Hub-Welt. */
    public void welcome(Player p) {
        String m = music();
        if (!m.isBlank()) p.playSound(p.getLocation(), m, SoundCategory.MUSIC, 1f, 1f);
        String t = joinText();
        if (!t.isBlank()) Msg.send(p, t);
    }
}
