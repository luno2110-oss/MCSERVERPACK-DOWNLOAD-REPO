package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Juwelenshop pro Modus (Survival, SMP und Skyblock). Kategorien und Artikel stehen in der config.yml unter jewelshop.
 * Kategorietypen: ITEMS (Artikel kaufen mit Juwelen), PACKAGES (Juwelen-Pakete), PLACEHOLDER (Barriere).
 * Nur Ränge, Keys und Juwelen haben Inhalt. Alles andere ist vorbereitet und wird im Editor aktiviert.
 */
public final class JewelStoreService {

    public record Cat(String id, String name, Material icon, String type, boolean active) {}

    public record Item(String id, String name, Material icon, long price, String command, String lore) {}

    private final KubyPlugins plugin;
    /** Kategorien, die Addons im Code anmelden (z. B. Möbel aus KubySurvival): Modus -> Kategorie -> Artikel. */
    private final java.util.Map<String, java.util.Map<Cat, java.util.function.Supplier<List<Item>>>> extra =
            new java.util.concurrent.ConcurrentHashMap<>();

    public JewelStoreService(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    /** Addons: eigene Kategorie (Typ ITEMS) mit Artikeln aus dem Code, erscheint hinter denen aus der config.yml. */
    public void registerCategory(String mode, Cat cat, java.util.function.Supplier<List<Item>> items) {
        extra.computeIfAbsent(normalize(mode), k -> new java.util.LinkedHashMap<>()).put(cat, items);
    }

    public static String normalize(String mode) {
        // v2.07: Skyblock hat einen eigenen Shop (jewelshop.skyblock), vorher lief es auf den Survival-Shop
        if (ModeService.SKYBLOCK.equals(mode)) return ModeService.SKYBLOCK;
        return ModeService.SMP.equals(mode) ? ModeService.SMP : ModeService.SURVIVAL;
    }

    private static Material icon(String raw) {
        try {
            return Material.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Material.CHEST;
        }
    }

    public List<Cat> categories(String mode) {
        List<Cat> out = new ArrayList<>();
        for (String raw : plugin.getConfig().getStringList("jewelshop." + normalize(mode) + ".categories")) {
            String[] p = raw.split(";", 5);
            if (p.length < 5) continue;
            out.add(new Cat(p[0].trim(), p[1].trim(), icon(p[2]), p[3].trim().toUpperCase(Locale.ROOT),
                    Boolean.parseBoolean(p[4].trim())));
        }
        out.addAll(extra.getOrDefault(normalize(mode), java.util.Map.of()).keySet());
        return out;
    }

    public List<Item> items(String mode, String catId) {
        for (var e : extra.getOrDefault(normalize(mode), java.util.Map.of()).entrySet()) {
            if (e.getKey().id().equals(catId)) return e.getValue().get();
        }
        List<Item> out = new ArrayList<>();
        for (String raw : plugin.getConfig().getStringList("jewelshop." + normalize(mode) + ".items." + catId)) {
            String[] p = raw.split(";", 6);
            if (p.length < 6) continue;
            try {
                out.add(new Item(p[0].trim(), p[1].trim(), icon(p[2]), Long.parseLong(p[3].trim()), p[4].trim(), p[5].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    /** Gibt null bei Erfolg zurück. */
    public String buy(Player p, String mode, Item it) {
        return buyFor(p, p, mode, it);
    }

    /** Kauf für einen anderen Spieler (Geschenk): bezahlt wird mit den Juwelen von payer. Null bei Erfolg. */
    public String buyFor(Player payer, Player target, String mode, Item it) {
        if (target == null || !target.isOnline()) return "Verschenken geht nur an Spieler, die gerade online sind.";
        if (!plugin.jewels().take(payer.getUniqueId(), it.price())) {
            return "Dir fehlen " + (it.price() - plugin.jewels().balance(payer.getUniqueId())) + " Juwelen.";
        }
        // mehrere Befehle mit | getrennt (Pakete, v2.07)
        for (String part : it.command().split("\\|")) {
            String cmd = part.trim().replace("%player%", target.getName());
            if (cmd.isEmpty()) continue;
            // Schlüssel ohne Modus-Angabe landen im Modus dieses Shops, nicht im Modus, in dem der Beschenkte gerade
            // spielt (Bug-Suche 14.12.2026: Survival-Schlüssel an einen Freund im SMP verschenkt = Schlüssel im SMP)
            if (cmd.toLowerCase(Locale.ROOT).startsWith("keys give ") && cmd.split("\\s+").length == 5) {
                cmd = cmd + " " + normalize(mode);
            }
            String run = cmd;
            Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), run));
        }
        return null;
    }

    public void toggle(String mode, int idx) {
        String key = "jewelshop." + normalize(mode) + ".categories";
        List<String> list = new ArrayList<>(plugin.getConfig().getStringList(key));
        if (idx < 0 || idx >= list.size()) return;
        String[] p = list.get(idx).split(";", 5);
        if (p.length < 5) return;
        boolean now = !Boolean.parseBoolean(p[4].trim());
        list.set(idx, p[0] + ";" + p[1] + ";" + p[2] + ";" + p[3] + ";" + now);
        plugin.getConfig().set(key, list);
        plugin.saveConfig();
    }

    /** Format: id;Name;ICON;Preis;Befehl;Lore. Gibt null bei Erfolg zurück. */
    public String addItem(String mode, String catId, String raw) {
        String[] p = raw.split(";", 6);
        if (p.length < 6) return "Format: id;Name;ICON;Preis;Befehl;Lore";
        try {
            Long.parseLong(p[3].trim());
        } catch (NumberFormatException e) {
            return "Der Preis muss eine Zahl sein.";
        }
        String key = "jewelshop." + normalize(mode) + ".items." + catId;
        List<String> list = new ArrayList<>(plugin.getConfig().getStringList(key));
        list.add(raw.trim());
        plugin.getConfig().set(key, list);
        plugin.saveConfig();
        return null;
    }

    public void removeItem(String mode, String catId, int idx) {
        String key = "jewelshop." + normalize(mode) + ".items." + catId;
        List<String> list = new ArrayList<>(plugin.getConfig().getStringList(key));
        if (idx < 0 || idx >= list.size()) return;
        list.remove(idx);
        plugin.getConfig().set(key, list);
        plugin.saveConfig();
    }
}
