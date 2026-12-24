package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Virtuelle Kisten-Schlüssel: sie liegen nicht im Inventar, sondern auf einem Konto je Modus (Survival-Schlüssel
 * öffnen nur Survival-Kisten). Arten stehen in keys.types ("id;Name;#Farbe[;Kurzname]"). Vergabe per /keys give (Konsole,
 * Juwelenshop, Votes) oder direkt (Spielzeit, Keyall). Gespeichert in keys.yml.
 */
public final class KeyService {

    /** Eine Schlüsselart: id, kurzer Name (wie die Kiste, z. B. "Episch"), Farbe, Kurzname in Listen (z. B. "Epic-Key"). */
    public record KeyType(String id, String name, String color, String label) {
        /** Voller Name, z. B. "Episch-Schlüssel". */
        public String full() {
            return name + "-Schlüssel";
        }

        /** Voller Name in seiner Farbe (MiniMessage). */
        public String colored() {
            return "<" + color + ">" + full() + "</" + color + ">";
        }
    }

    private final KubyPlugins plugin;
    private final File file;
    /** Schlüssel: modus|uuid, Wert: Schlüsselart -> Anzahl. */
    private final Map<String, Map<String, Integer>> keys = new HashMap<>();

    public KeyService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "keys.yml");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String k : yml.getKeys(false)) {
            ConfigurationSection s = yml.getConfigurationSection(k);
            if (s == null) continue;
            Map<String, Integer> m = new LinkedHashMap<>();
            for (String t : s.getKeys(false)) if (s.getInt(t) > 0) m.put(t, s.getInt(t));
            keys.put(k.replace('_', '|'), m);
        }
    }

    /** Alle Schlüsselarten aus der Config, in ihrer Reihenfolge. */
    public Map<String, KeyType> types() {
        Map<String, KeyType> out = new LinkedHashMap<>();
        for (String raw : plugin.getConfig().getStringList("keys.types")) {
            String[] p = raw.split(";");
            if (p.length < 2) continue;
            String id = p[0].trim().toLowerCase(Locale.ROOT);
            String name = p[1].trim();
            out.put(id, new KeyType(id, name, p.length > 2 ? p[2].trim() : "#F8D35A",
                    p.length > 3 && !p[3].isBlank() ? p[3].trim() : name + "-Key"));
        }
        return out;
    }

    public KeyType type(String id) {
        return id == null ? null : types().get(id.toLowerCase(Locale.ROOT));
    }

    private static String k(String mode, UUID id) {
        return mode + "|" + id;
    }

    public synchronized int count(UUID id, String mode, String key) {
        return keys.getOrDefault(k(mode, id), Map.of()).getOrDefault(key, 0);
    }

    /** Alle Schlüssel eines Spielers in einem Modus (nur Arten mit Anzahl > 0). */
    public synchronized Map<String, Integer> all(UUID id, String mode) {
        return new LinkedHashMap<>(keys.getOrDefault(k(mode, id), Map.of()));
    }

    /**
     * Schlüssel für eine Kiste, die es im Modus nicht gibt, durch den Ersatz aus keys.ersatz.&lt;modus&gt; („alt=neu“)
     * ersetzen (13.12.2026: SMP 10, Survival 5, Skyblock 3 Kisten). Gibt es die Kiste oder keinen Ersatz: unverändert.
     */
    public String resolve(String mode, String key) {
        if (key == null || mode == null) return key;
        String k = key.toLowerCase(Locale.ROOT);
        List<de.kuby.kubyplugins.service.CrateService.Crate> list = plugin.crates() == null ? List.of() : plugin.crates().crates(mode);
        if (list.isEmpty()) return k;
        for (var c : list) if (c.key().equals(k)) return k;
        for (String e : plugin.getConfig().getStringList("keys.ersatz." + mode)) {
            String[] p = e.split("=", 2);
            if (p.length == 2 && p[0].trim().equalsIgnoreCase(k)) return p[1].trim().toLowerCase(Locale.ROOT);
        }
        return k;
    }

    /**
     * Schlüssel-Bild (dragon, fire ... aus CrateService.KEY_ART) für eine Schlüsselart im Modus: das Bild der Kiste, die
     * diesen Schlüssel annimmt (mit keys.ersatz des Modus). Ohne Modus oder ohne passende Kiste dort: die erste Kiste
     * mit dieser Art in SMP, Survival, Skyblock. null, wenn keine Kiste die Art nimmt (dann das alte Schlüssel-Icon).
     * Nur Anzeige: geöffnet wird weiter über die Schlüssel-Art.
     */
    public String art(String mode, String key) {
        if (key == null || plugin.crates() == null) return null;
        String k = key.toLowerCase(Locale.ROOT);
        if (mode != null) {
            String r = resolve(mode, k);
            for (var c : plugin.crates().crates(mode)) if (c.key().equals(r)) return plugin.crates().keyArtOf(c);
        }
        for (String m : List.of(ModeService.SMP, ModeService.SURVIVAL, ModeService.SKYBLOCK))
            for (var c : plugin.crates().crates(m)) if (c.key().equals(k)) return plugin.crates().keyArtOf(c);
        return null;
    }

    /** Menü-Icon des Schlüssels (KitData.Icon.KEY_&lt;BILD&gt;), ohne Bild das alte Schlüssel-Icon. */
    public de.kuby.kubyplugins.ui.KitData.Icon icon(String mode, String key) {
        return iconFor(art(mode, key));
    }

    /** Kit-Icon zu einem Schlüssel-Bild (dragon ...), sonst das alte Schlüssel-Icon. */
    public static de.kuby.kubyplugins.ui.KitData.Icon iconFor(String art) {
        if (art != null) {
            try {
                return de.kuby.kubyplugins.ui.KitData.Icon.valueOf("KEY_" + art.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Pack älter als das Plugin: altes Icon
            }
        }
        return de.kuby.kubyplugins.ui.KitData.Icon.TRIAL_KEY;
    }

    /** Für statische Menüs (ohne Zugriff auf den Dienst): Icon des Schlüssels im Modus, sonst das alte Icon. */
    public static de.kuby.kubyplugins.ui.KitData.Icon iconOf(String mode, String key) {
        KubyPlugins pl = KubyPlugins.get();
        return pl == null || pl.keys() == null ? de.kuby.kubyplugins.ui.KitData.Icon.TRIAL_KEY : pl.keys().icon(mode, key);
    }

    /**
     * Item zeigt den Schlüssel (nur die sichtbare item_model-Komponente: kuby:keys/&lt;bild&gt;_key). Für Anzeige-Items
     * (Öffnen-Animation, Glücksrad, Truhen-Menüs); Material, Name und Daten bleiben. Gibt das Item zurück.
     */
    public org.bukkit.inventory.ItemStack skin(org.bukkit.inventory.ItemStack it, String mode, String key) {
        String a = art(mode, key);
        if (it != null && a != null)
            it.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, net.kyori.adventure.key.Key.key("kuby", "keys/" + a + "_key"));
        return it;
    }

    /** Schlüssel gutschreiben; ist der Spieler gerade in diesem Modus, bekommt er eine Nachricht. */
    public synchronized boolean give(UUID id, String mode, String key, int amount) {
        key = resolve(mode, key);
        KeyType t = type(key);
        if (t == null || amount <= 0) return false;
        keys.computeIfAbsent(k(mode, id), x -> new LinkedHashMap<>()).merge(t.id(), amount, Integer::sum);
        save();
        Player p = Bukkit.getPlayer(id);
        if (p != null && mode.equals(plugin.modes().modeOf(id))) {
            Msg.send(p, "<gray>+" + amount + " " + t.colored() + " <dark_gray>(<click:run_command:'/keys'><gray>/keys</click>)");
            Sfx.play(plugin, p, Sfx.Kind.PING);
        }
        return true;
    }

    /** Je Modus die Schlüsselarten aller Kisten (jede Art einmal), z. B. SMP 10, Survival 5, Skyblock 3. */
    public Map<String, List<String>> crateKeys() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (String mode : List.of(de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SURVIVAL,
                de.kuby.kubyplugins.service.ModeService.SKYBLOCK)) {
            List<String> ks = new java.util.ArrayList<>();
            for (var c : plugin.crates().crates(mode)) {
                KeyType t = type(c.key());
                if (t != null && !ks.contains(t.id())) ks.add(t.id());
            }
            if (!ks.isEmpty()) out.put(mode, ks);
        }
        return out;
    }

    /** Alle Spieler, die schon einmal auf dem Server waren (auch offline). */
    public static List<UUID> everyone() {
        List<UUID> out = new java.util.ArrayList<>();
        for (org.bukkit.OfflinePlayer o : Bukkit.getOfflinePlayers()) if (o.isOnline() || o.hasPlayedBefore()) out.add(o.getUniqueId());
        for (Player p : Bukkit.getOnlinePlayers()) if (!out.contains(p.getUniqueId())) out.add(p.getUniqueId());
        return out;
    }

    /**
     * /keys giveall und Kadmin „Alle Kisten-Keys“ (Besitzer 14.12.2026): jedem Spieler, der je da war, amount Schlüssel
     * jeder Kiste in jedem Modus. Einmal speichern statt je Schlüssel, eine Nachricht je Online-Spieler.
     * Rückgabe: {Spieler, Schlüssel je Spieler}.
     */
    public int[] giveAllCrates(int amount) {
        Map<String, List<String>> per = crateKeys();
        List<UUID> ids = everyone();
        int each = 0;
        for (List<String> l : per.values()) each += l.size();
        if (amount <= 0 || each == 0) return new int[]{0, 0};
        synchronized (this) {
            for (UUID id : ids)
                for (var e : per.entrySet())
                    for (String key : e.getValue()) keys.computeIfAbsent(k(e.getKey(), id), x -> new LinkedHashMap<>()).merge(key, amount, Integer::sum);
            save();
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            Msg.send(p, "<#F0A050><b>SCHLÜSSEL</b> <dark_gray>▶ <white>Geschenk an alle: <gold>" + amount + "×</gold> jeder Kisten-Schlüssel"
                    + " in jedem Modus <dark_gray>(<click:run_command:'/keys'><gray>/keys</click>)");
            Sfx.play(plugin, p, Sfx.Kind.CHIME);
        }
        return new int[]{ids.size(), each * amount};
    }

    public synchronized boolean take(UUID id, String mode, String key, int amount) {
        Map<String, Integer> m = keys.get(k(mode, id));
        int have = m == null ? 0 : m.getOrDefault(key, 0);
        if (have < amount || amount <= 0) return false;
        if (have == amount) m.remove(key);
        else m.put(key, have - amount);
        save();
        return true;
    }

    /** Sammelt das Schreiben (siehe LazySave): viele Änderungen kurz nacheinander schreiben die Datei nur einmal. */
    private final LazySave lazy = new LazySave(this::writeNow);

    public void save() {
        lazy.mark();
    }

    private synchronized void writeNow() {
        YamlConfiguration out = new YamlConfiguration();
        keys.forEach((key, m) -> m.forEach((t, n) -> {
            if (n > 0) out.set(key.replace('|', '_') + "." + t, n);
        }));
        try {
            plugin.getDataFolder().mkdirs();
            out.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("keys.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
