package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Locs;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Homes: Grundanzahl plus Bonus. Bonus durch XP-Kauf (bis 3), Voten (+1), /verify (+3).
 * Ein Rang ersetzt nur die Grundanzahl, alle Boni kommen immer dazu.
 */
public final class HomeService implements ModeData {

    public static final int MAX_BOUGHT = 3;

    private final KubyPlugins plugin;
    private final File file;
    private final File perkFile;
    private final YamlConfiguration yml;
    private final YamlConfiguration perks;

    public HomeService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "homes.yml");
        this.perkFile = new File(plugin.getDataFolder(), "homeperks.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
        this.perks = YamlConfiguration.loadConfiguration(perkFile);
    }

    public Map<String, Location> homes(UUID id) {
        Map<String, Location> result = new LinkedHashMap<>();
        ConfigurationSection section = yml.getConfigurationSection(id.toString());
        if (section == null) return result;
        for (String name : section.getKeys(false)) {
            Location loc = Locs.parse(section.getString(name));
            if (loc != null) result.put(name, loc);
        }
        return result;
    }

    public Location get(UUID id, String name) {
        return homes(id).get(sanitize(name));
    }

    /** Orte, an denen keine Homes erlaubt sind (Addons tragen sich ein). Liefert einen Grund oder null. */
    private final java.util.List<java.util.function.Function<Location, String>> blocks = new java.util.ArrayList<>();

    public void registerBlock(java.util.function.Function<Location, String> check) {
        blocks.add(check);
    }

    /** Grund, warum hier kein Home gesetzt werden darf, oder null. */
    public String blockedReason(Location loc) {
        for (java.util.function.Function<Location, String> b : blocks) {
            String reason = b.apply(loc);
            if (reason != null) return reason;
        }
        return null;
    }

    public boolean set(Player player, String rawName, Location loc) {
        String name = sanitize(rawName);
        Map<String, Location> current = homes(player.getUniqueId());
        if (!current.containsKey(name) && current.size() >= limit(player)) return false;
        yml.set(player.getUniqueId() + "." + name, Locs.serialize(loc));
        plugin.questProgress(player, "home", name, 1);
        save();   // gleich schreiben (kleine Datei): sonst lag das neue Home bis zum nächsten Autosave nur im Speicher
        return true;
    }

    /**
     * Home umbenennen (Luca 19.12.2026). Fehlermeldung oder null. Der Ort bleibt, die Reihenfolge rutscht ans Ende.
     */
    public synchronized String rename(UUID id, String rawOld, String rawNew) {
        String from = sanitize(rawOld), to = sanitize(rawNew);
        String loc = yml.getString(id + "." + from);
        if (loc == null) return "Ein Home namens " + rawOld + " gibt es nicht.";
        if (from.equals(to)) return "Das Home heißt schon " + to + ".";
        if (yml.contains(id + "." + to)) return "Ein Home namens " + to + " hast du schon.";
        yml.set(id + "." + from, null);
        yml.set(id + "." + to, loc);
        save();
        return null;
    }

    /** Name, wie er gespeichert wird (nur Buchstaben, Ziffern, _ und -, höchstens 16 Zeichen). */
    public static String cleanName(String raw) {
        return sanitize(raw);
    }

    public void delete(UUID id, String rawName) {
        yml.set(id + "." + sanitize(rawName), null);
        save();
    }

    /**
     * Plätze in SMP und Skyblock: Grundplätze oder Rang (der höhere Wert), dazu immer Voten, /verify und gekaufte
     * Plätze (Luca 22.12.2026; vorher gingen die Boni mit Rang verloren). Der Farmpass zählt nur in Survival.
     */
    public static int total(int base, int rank, boolean voted, boolean verified, int bought) {
        return Math.max(base, rank) + (voted ? 1 : 0) + (verified ? 3 : 0) + bought;
    }

    /** Maximale Anzahl Homes, siehe {@link #total}; Survival rechnet eigen. */
    public int limit(Player player) {
        UUID id = player.getUniqueId();
        if (ModeService.SURVIVAL.equals(plugin.modes().modeOf(id))) return survivalLimit(player);
        int base = plugin.getConfig().getInt("homes.default-limit", 2);
        int rank = 0;
        ConfigurationSection ranks = plugin.getConfig().getConfigurationSection("homes.ranks");
        if (ranks != null) {
            for (String r : ranks.getKeys(false)) {
                if (player.hasPermission("kuby.rank." + r)) rank = Math.max(rank, ranks.getInt(r));
            }
        }
        return total(base, rank, voted(id), verified(id), extraBought(id));
    }

    /** Survival: Grundwert, +1 je Rang ab Platin, +1 für Discord, dazu Farmpass. */
    public int survivalLimit(Player player) {
        UUID id = player.getUniqueId();
        int limit = plugin.getConfig().getInt("homes.survival.base", 1);
        List<String> ranks = plugin.getConfig().getStringList("homes.survival.ranks");
        for (int i = ranks.size() - 1; i >= 0; i--) {
            if (player.hasPermission("kuby.rank." + ranks.get(i))) {
                limit += i + 1;
                break;
            }
        }
        if (verified(id)) limit += plugin.getConfig().getInt("homes.survival.discord-bonus", 1);
        if (plugin.hasPerk("farmpass", id)) limit += plugin.getConfig().getInt("farmpass.extra-homes", 2);
        return limit;
    }

    public synchronized int extraBought(UUID id) {
        return perks.getInt(id + ".xp", 0);
    }

    public synchronized long nextCost(UUID id) {
        return plugin.getConfig().getLong("homes.xp-cost", 500) * (extraBought(id) + 1L);
    }

    /** Kauft einen zusätzlichen Homeplatz mit XP. Gibt null bei Erfolg zurück. */
    public synchronized String buyExtra(Player p) {
        UUID id = p.getUniqueId();
        if (ModeService.SURVIVAL.equals(plugin.modes().modeOf(id))) {
            return "In Survival gibt es mehr Homes über Ränge ab Platin, Discord (/verify) und den Farmpass.";
        }
        if (extraBought(id) >= MAX_BOUGHT) return "Du hast bereits alle " + MAX_BOUGHT + " Erweiterungen gekauft.";
        long cost = nextCost(id);
        var st = plugin.stats().get(id);
        if (st.xp < cost) return "Dir fehlen " + (cost - st.xp) + " XP.";
        st.xp -= cost;
        plugin.stats().save();
        perks.set(id + ".xp", extraBought(id) + 1);
        savePerks();
        return null;
    }

    public synchronized boolean voted(UUID id) {
        return perks.getBoolean(id + ".voted", false);
    }

    public synchronized boolean verified(UUID id) {
        return perks.getBoolean(id + ".verified", false);
    }

    /** Gibt einen Bonus-Platz für eine Abstimmung. */
    public synchronized void grantVote(UUID id) {
        perks.set(id + ".voted", true);
        savePerks();
    }

    /** Gibt drei Bonus-Plätze für die Discord-Verknüpfung. */
    public synchronized void grantVerify(UUID id) {
        perks.set(id + ".verified", true);
        savePerks();
    }

    private synchronized void savePerks() {
        try {
            plugin.getDataFolder().mkdirs();
            perks.save(perkFile);
        } catch (IOException e) {
            plugin.getLogger().warning("homeperks.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    public void save() {
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("homes.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
        savePerks();
    }

    private static String sanitize(String name) {
        String clean = name.replaceAll("[^A-Za-z0-9_-]", "");
        if (clean.isEmpty()) return "base";
        return clean.substring(0, Math.min(16, clean.length()));
    }

    @Override
    public String key() { return "homes"; }

    @Override
    public synchronized Map<String, Object> export(UUID id) {
        Map<String, Object> m = new LinkedHashMap<>();
        ConfigurationSection s = yml.getConfigurationSection(id.toString());
        if (s != null) {
            for (String name : s.getKeys(false)) m.put("home|" + name, s.getString(name));
        }
        m.put("perk|xp", extraBought(id));
        m.put("perk|voted", voted(id));
        m.put("perk|verified", verified(id));
        return m;
    }

    @Override
    public synchronized void importData(UUID id, Map<String, Object> m) {
        // Discord-Verknüpfung gilt fürs ganze Konto: einmal bestätigt bleibt sie in jedem Modus (Haken und Bonus
        // verschwanden sonst nach dem Moduswechsel)
        boolean verified = perks.getBoolean(id + ".verified", false) || (m != null && Boolean.TRUE.equals(m.get("perk|verified")));
        yml.set(id.toString(), null);
        perks.set(id + ".xp", null);
        perks.set(id + ".voted", null);
        perks.set(id + ".verified", null);
        if (m != null) {
            m.forEach((k, v) -> {
                if (k.startsWith("home|")) yml.set(id + "." + k.substring(5), v);
                else if (k.equals("perk|xp")) perks.set(id + ".xp", ModeData.integer(v));
                else if (k.equals("perk|voted")) perks.set(id + ".voted", Boolean.TRUE.equals(v));
            });
        }
        if (verified) perks.set(id + ".verified", true);
        save();
    }
}
