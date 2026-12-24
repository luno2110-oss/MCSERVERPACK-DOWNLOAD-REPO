package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.generator.ChunkGenerator;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Void-Welten für Hub, SMP und Survival. Start: 3x3 Glasplattform mit kleiner Worldborder.
 * Wird in der Nähe der Grenze gebaut, wächst die Grenze. Gilt auch für Schematics und WorldEdit.
 */
public final class WorldService {

    /** Leere Welt ohne Gelände, Höhlen oder Strukturen. */
    public static final class VoidGenerator extends ChunkGenerator {}

    private final KubyPlugins plugin;

    public WorldService(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    /**
     * Welten der Modi nach einem Neustart wieder laden (v2.07): Paper lädt nur die Hauptwelten von selbst, eigene Welten
     * (Skyblock, mit /kp create angelegte) blieben danach weg – „man kann Skyblock nicht mehr einrichten“, weil
     * /kp skyblock einrichten die Welt nicht fand und der Ordner das Neu-Anlegen verhinderte.
     */
    public void loadModeWorlds() {
        java.util.Set<String> names = new java.util.LinkedHashSet<>();
        for (String m : ModeService.ALL_MODES) names.add(plugin.modes().worldOf(m));
        names.addAll(plugin.getConfig().getStringList("worldbuilder.created"));
        names.addAll(plugin.getConfig().getStringList(SPAWN_LIST));
        names.addAll(plugin.getConfig().getStringList(NORMAL_LIST));
        names.addAll(plugin.getConfig().getStringList(NETHER_LIST));
        names.addAll(plugin.getConfig().getStringList(END_LIST));
        for (String m : ModeService.ALL_MODES) {
            String sp = plugin.modes().spawnWorldOf(m);
            if (sp != null) names.add(sp);
        }
        for (String n : names) {
            if (Bukkit.getWorld(n) != null || !new File(new File(Bukkit.getWorldContainer(), n), "level.dat").exists()) continue;
            World w = load(n);
            plugin.getLogger().info(w != null ? "Welt " + n + " geladen" + (isVoid(n) ? " (leer)" : "") + "." : "Welt " + n + " ließ sich nicht laden.");
        }
        for (String n : plugin.getConfig().getStringList(SPAWN_LIST)) {
            World w = Bukkit.getWorld(n);
            if (w != null) calmSpawnWorld(w);
        }
    }

    // ---------- Spawnwelten (v2.08) ----------
    // Je Modus eine leere, geschützte Spawnwelt (dort steht der Spawn) und eine Welt mit Gelände, in der gespielt wird
    // (modes.<modus>.world: /rtp, /bauwelt, Claims, Läden, Warps). Spieler bleiben in der Spawnwelt in ihrem Modus.

    public static final String SPAWN_LIST = "worldbuilder.spawn";
    public static final String NORMAL_LIST = "worldbuilder.normal";
    /** Von uns angelegte Nether- und End-Welten (Hardcore SMP): beim Laden mit der richtigen Umgebung. */
    public static final String NETHER_LIST = "worldbuilder.nether";
    public static final String END_LIST = "worldbuilder.end";

    public boolean isSpawnWorld(String name) {
        return name != null && plugin.getConfig().getStringList(SPAWN_LIST).contains(name);
    }

    public boolean isSpawnWorld(World w) {
        return w != null && isSpawnWorld(w.getName());
    }

    /** Welt als Spawnwelt führen (geschützt, ohne Mobs und Wetter). */
    public void markSpawnWorld(String name) {
        List<String> l = new ArrayList<>(plugin.getConfig().getStringList(SPAWN_LIST));
        if (!l.contains(name)) l.add(name);
        plugin.getConfig().set(SPAWN_LIST, l);
        plugin.saveConfig();
        World w = Bukkit.getWorld(name);
        if (w != null) calmSpawnWorld(w);
    }

    /** Ist die Welt die Spielwelt irgendeines Modus? Solche Welten werden nie zur Spawnwelt. */
    public boolean isPlayWorld(String name) {
        for (String m : ModeService.ALL_MODES) {
            if (plugin.modes().worldOf(m).equals(name)) return true;
        }
        return false;
    }

    private void calmSpawnWorld(World w) {
        // feste Konstanten: getByName("doMobSpawning") findet seit 1.21.11 nichts mehr (Namen mit Großbuchstaben), die
        // Regeln wurden deshalb still gar nicht gesetzt
        w.setGameRule(org.bukkit.GameRule.DO_MOB_SPAWNING, false);
        w.setGameRule(org.bukkit.GameRule.DO_WEATHER_CYCLE, false);
        w.setGameRule(org.bukkit.GameRule.DO_FIRE_TICK, false);
        w.setGameRule(org.bukkit.GameRule.MOB_GRIEFING, false);
        w.setGameRule(org.bukkit.GameRule.DO_DAYLIGHT_CYCLE, false);
        w.setStorm(false);
        w.setThundering(false);
        if (plugin.getConfig().getBoolean("welten.spawn-tag", true)) w.setTime(6000);
    }

    /**
     * Neue Welt anlegen: leer (Plattform aus Stein und Glas bei 0 64 0, für Spawns) oder mit normalem Gelände.
     * Gibt null bei Erfolg zurück, sonst eine Fehlermeldung.
     */
    public String createNamed(String name, boolean empty) {
        return createNamed(name, empty, World.Environment.NORMAL);
    }

    /** Wie {@link #createNamed(String, boolean)}, mit Gelände auch als Nether oder End. */
    public String createNamed(String name, boolean empty, World.Environment env) {
        if (!name.matches("[a-z0-9_\\-]{1,32}")) return "Weltname nur mit a-z, 0-9, _ und - (höchstens 32 Zeichen).";
        if (Bukkit.getWorld(name) != null) return "Die Welt " + name + " ist schon geladen.";
        if (new File(Bukkit.getWorldContainer(), name).exists()) {
            listEnvironment(name, empty ? World.Environment.NORMAL : env);
            World w = load(name);
            return w == null ? "Ein Ordner " + name + " liegt schon da, ließ sich aber nicht laden." : null;
        }
        WorldCreator c = new WorldCreator(name).environment(empty ? World.Environment.NORMAL : env);
        if (empty) c.generator(new VoidGenerator()).generateStructures(false);
        World w;
        try {
            w = c.createWorld();
        } catch (RuntimeException e) {
            return "Die Welt konnte nicht erstellt werden: " + e.getMessage();
        }
        if (w == null) return "Die Welt konnte nicht erstellt werden.";
        String list = empty ? "worldbuilder.created" : NORMAL_LIST;
        List<String> l = new ArrayList<>(plugin.getConfig().getStringList(list));
        if (!l.contains(name)) l.add(name);
        plugin.getConfig().set(list, l);
        if (!empty) listEnvironment(name, env);
        if (empty) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    w.getBlockAt(dx, 63, dz).setType(edge ? Material.GLASS : Material.SMOOTH_STONE, false);
                }
            }
            w.setSpawnLocation(0, 64, 0);
        }
        plugin.saveConfig();
        return null;
    }

    /** Merkt sich Nether und End, damit {@link #load} sie nach einem Neustart mit der richtigen Umgebung lädt. */
    private void listEnvironment(String name, World.Environment env) {
        String list = env == World.Environment.NETHER ? NETHER_LIST : env == World.Environment.THE_END ? END_LIST : null;
        if (list == null) return;
        List<String> l = new ArrayList<>(plugin.getConfig().getStringList(list));
        if (!l.contains(name)) l.add(name);
        plugin.getConfig().set(list, l);
    }

    private World.Environment environmentOf(String name) {
        if (plugin.getConfig().getStringList(NETHER_LIST).contains(name)) return World.Environment.NETHER;
        if (plugin.getConfig().getStringList(END_LIST).contains(name)) return World.Environment.THE_END;
        return World.Environment.NORMAL;
    }

    /** Nether und End eines Modus mit eigenen Welten (Name der Spielwelt plus _nether und _the_end). */
    public static String netherOf(String playWorld) {
        return playWorld + "_nether";
    }

    public static String endOf(String playWorld) {
        return playWorld + "_the_end";
    }

    /**
     * /kp welt einrichten: für SMP und Survival je eine leere Spawnwelt (spawn_smp, spawn_survival) und eine Welt mit
     * Gelände. Vorhandenes bleibt: eine geladene Spielwelt wird nicht ersetzt, ein schon gesetzter Spawn nicht verlegt.
     */
    public List<String> setupModeWorlds() {
        List<String> out = new ArrayList<>();
        for (String m : List.of(ModeService.SMP, ModeService.SURVIVAL, ModeService.HARDCORE)) {
            String label = ModeService.label(m);
            // Spielwelt mit Gelände
            String play = plugin.modes().worldOf(m);
            if (m.equals(ModeService.HARDCORE) && plugin.modes().foreignForHardcore(play)) {
                // z. B. Spawn in der Lobby gesetzt: dann wäre die Lobby die Hardcore-Welt (kein Schaden, falsche Schwierigkeit)
                plugin.getConfig().set("modes." + m + ".world", m);
                out.add("<yellow>" + label + ": Spielwelt war " + play + " (Lobby oder anderer Modus), jetzt " + m);
                play = m;
            }
            if (isSpawnWorld(play) || plugin.getConfig().getStringList("worldbuilder.created").contains(play)) {
                String def = m.equals(ModeService.SMP) ? Bukkit.getWorlds().get(0).getName() : m;
                plugin.getConfig().set("modes." + m + ".world", def);
                out.add("<yellow>" + label + ": Spielwelt war die leere Welt " + play + ", jetzt " + def);
                play = def;
            }
            if (Bukkit.getWorld(play) == null) {
                String err = createNamed(play, false);
                out.add(err == null ? "<green>" + label + ": Welt mit Gelände " + play + " angelegt" : "<red>" + label + ": " + err);
            } else {
                out.add("<gray>" + label + ": Spielwelt " + play + " (vorhanden)");
            }
            if (m.equals(ModeService.HARDCORE)) setupHardcoreDimensions(play, label, out);
            // leere Spawnwelt
            String spawnName = "spawn_" + m;
            if (Bukkit.getWorld(spawnName) == null) {
                String err = createNamed(spawnName, true);
                if (err != null) {
                    out.add("<red>" + label + ": " + err);
                    continue;
                }
                out.add("<green>" + label + ": leere Spawnwelt " + spawnName + " angelegt");
            } else {
                out.add("<gray>" + label + ": Spawnwelt " + spawnName + " (vorhanden)");
            }
            markSpawnWorld(spawnName);
            String sp = plugin.modes().spawnWorldOf(m);
            if (sp == null || Bukkit.getWorld(sp) == null || (m.equals(ModeService.HARDCORE) && plugin.modes().foreignForHardcore(sp))) {
                World sw = Bukkit.getWorld(spawnName);
                plugin.getConfig().set("modes." + m + ".spawn", sw.getName() + ";0.5;64;0.5;0;0");
                out.add("<green>" + label + ": Spawn auf die Plattform in " + spawnName + " gesetzt");
            } else if (!isSpawnWorld(sp)) {
                out.add("<yellow>" + label + ": Spawn liegt noch in " + sp + ". Bau den Spawn in " + spawnName
                        + " und setz ihn dort mit /kp setspawn " + m);
            } else {
                out.add("<gray>" + label + ": Spawn in " + sp + " bleibt");
            }
        }
        plugin.saveConfig();
        return out;
    }

    /**
     * Hardcore SMP hat einen eigenen Nether und ein eigenes End (die Welten des Servers gehören zum SMP), dazu die
     * eingestellte Schwierigkeit (hardcore.schwierigkeit) in allen drei Welten.
     */
    private void setupHardcoreDimensions(String play, String label, List<String> out) {
        String[] names = {netherOf(play), endOf(play)};
        World.Environment[] envs = {World.Environment.NETHER, World.Environment.THE_END};
        for (int i = 0; i < names.length; i++) {
            if (Bukkit.getWorld(names[i]) != null) {
                out.add("<gray>" + label + ": " + names[i] + " (vorhanden)");
                continue;
            }
            String err = createNamed(names[i], false, envs[i]);
            out.add(err == null ? "<green>" + label + ": " + names[i] + " angelegt" : "<red>" + label + ": " + err);
        }
        org.bukkit.Difficulty d;
        try {
            d = org.bukkit.Difficulty.valueOf(plugin.getConfig().getString("hardcore.schwierigkeit", "HARD").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            d = org.bukkit.Difficulty.HARD;
        }
        for (String n : new String[]{play, names[0], names[1]}) {
            World w = Bukkit.getWorld(n);
            if (w != null) w.setDifficulty(d);
        }
    }

    /** Welt eines Modus laden, wenn sie auf der Platte liegt, aber nicht geladen ist; sonst die geladene oder null. */
    public World loadExisting(String mode) {
        String name = plugin.modes().worldOf(mode);
        World w = Bukkit.getWorld(name);
        if (w != null) return w;
        if (!new File(new File(Bukkit.getWorldContainer(), name), "level.dat").exists()) return null;
        return load(name);
    }

    /** Leere Welt (ohne Gelände nachladen)? Von uns angelegt, mit wachsender Grenze oder Skyblock. */
    private boolean isVoid(String name) {
        return plugin.getConfig().getStringList("worldbuilder.created").contains(name)
                || plugin.getConfig().getStringList(SPAWN_LIST).contains(name)
                || plugin.getConfig().getStringList("worldbuilder.auto-border").contains(name)
                || name.equals(plugin.modes().worldOf(ModeService.SKYBLOCK));
    }

    private World load(String name) {
        WorldCreator c = new WorldCreator(name).environment(isVoid(name) ? World.Environment.NORMAL : environmentOf(name));
        if (isVoid(name)) c.generator(new VoidGenerator()).generateStructures(false);
        try {
            return c.createWorld();
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Welt " + name + ": " + e.getMessage());
            return null;
        }
    }

    /** Gibt null bei Erfolg zurück, sonst eine Fehlermeldung. */
    public String create(String mode) {
        String name = plugin.modes().worldOf(mode);
        if (Bukkit.getWorld(name) != null) return "Die Welt " + name + " ist schon geladen.";
        if (new File(Bukkit.getWorldContainer(), name).exists()) {
            // liegt schon auf der Platte (z. B. nach einem Neustart nicht geladen): laden statt Fehler
            if (loadExisting(mode) != null) return null;
            return "Ein Ordner " + name + " existiert schon. Wähle mit /kp setworld einen anderen Namen.";
        }
        World w = new WorldCreator(name)
                .environment(World.Environment.NORMAL)
                .generator(new VoidGenerator())
                .generateStructures(false)
                .createWorld();
        if (w == null) return "Die Welt konnte nicht erstellt werden.";

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                w.getBlockAt(dx, 63, dz).setType(Material.GLASS, false);
            }
        }
        w.setSpawnLocation(0, 64, 0);

        WorldBorder b = w.getWorldBorder();
        b.setCenter(0.5, 0.5);
        b.setSize(startSize(mode));

        plugin.getConfig().set("modes." + mode + ".spawn", null);
        List<String> auto = new ArrayList<>(plugin.getConfig().getStringList("worldbuilder.auto-border"));
        if (!auto.contains(name)) auto.add(name);
        plugin.getConfig().set("worldbuilder.auto-border", auto);
        List<String> made = new ArrayList<>(plugin.getConfig().getStringList("worldbuilder.created"));
        if (!made.contains(name)) made.add(name);
        plugin.getConfig().set("worldbuilder.created", made);
        plugin.saveConfig();
        return null;
    }

    public boolean isAutoBorder(World w) {
        return w != null && plugin.getConfig().getStringList("worldbuilder.auto-border").contains(w.getName());
    }

    /** Prüft einen einzelnen gesetzten Block. */
    public void checkPlacement(World w, int x, int z) {
        if (!isAutoBorder(w)) return;
        WorldBorder b = w.getWorldBorder();
        if (edgeDistance(b, x + 0.5, z + 0.5) <= trigger()) expand(w, b);
    }

    /** Prüft den Randbereich nach einem Schematic- oder WorldEdit-Befehl. Gibt true zurück, wenn gewachsen wurde. */
    public boolean scanAfterBuild(World w) {
        if (!isAutoBorder(w)) return false;
        WorldBorder b = w.getWorldBorder();
        double half = b.getSize() / 2.0;
        Location c = b.getCenter();
        int minX = (int) Math.floor(c.getX() - half);
        int maxX = (int) Math.ceil(c.getX() + half) - 1;
        int minZ = (int) Math.floor(c.getZ() - half);
        int maxZ = (int) Math.ceil(c.getZ() + half) - 1;
        int t = trigger();
        boolean found = false;
        for (int x = minX; x <= maxX && !found; x++) {
            boolean edgeColumn = x - minX < t || maxX - x < t;
            if (edgeColumn) {
                for (int z = minZ; z <= maxZ && !found; z++) found = occupied(w, x, z);
            } else {
                for (int z = minZ; z < minZ + t && !found; z++) found = occupied(w, x, z);
                for (int z = maxZ - t + 1; z <= maxZ && !found; z++) found = occupied(w, x, z);
            }
        }
        if (found) expand(w, b);
        return found;
    }

    private boolean occupied(World w, int x, int z) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return false;
        return w.getHighestBlockYAt(x, z) > w.getMinHeight();
    }

    private boolean expand(World w, WorldBorder b) {
        double size = b.getSize();
        double max = plugin.getConfig().getDouble("worldbuilder.max-size", 1000);
        if (size >= max) return false;
        double step = plugin.getConfig().getDouble("worldbuilder.step", 16);
        b.setSize(Math.min(max, size + 2 * step));
        // Hub: gewachsene Grenze merken, damit sie nach einem Neustart bleibt (Besitzer 13.12.2026)
        if (plugin.modes().isHub(w)) {
            plugin.getConfig().set("hub-settings.border-size", b.getSize());
            plugin.saveConfig();
        }
        return true;
    }

    private double edgeDistance(WorldBorder b, double x, double z) {
        double half = b.getSize() / 2.0;
        Location c = b.getCenter();
        return Math.min(
                Math.min(x - (c.getX() - half), (c.getX() + half) - x),
                Math.min(z - (c.getZ() - half), (c.getZ() + half) - z));
    }

    private int trigger() {
        return plugin.getConfig().getInt("worldbuilder.trigger", 8);
    }

    private double startSize(String mode) {
        if (ModeService.HUB.equals(mode) && plugin.getConfig().contains("hub-settings.border-size")) {
            return plugin.getConfig().getDouble("hub-settings.border-size");
        }
        return plugin.getConfig().getDouble("worldbuilder.start-size", 16);
    }
}
