package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Kisten am Spawn: ein Block wird mit /keys kiste set &lt;id&gt; zur Kiste. Rechtsklick öffnet mit einem virtuellen
 * Schlüssel (KeyService) und zeigt den Gewinn als drehende Anzeige über der Kiste, Schleichen + Rechtsklick überspringt
 * die Animation, Linksklick zeigt den Inhalt mit Chancen. Kisten und Gewinne je Modus unter crates.&lt;modus&gt;.&lt;id&gt;
 * (name, key, rewards: "Gewicht;Belohnung;Anzeige"), Orte in crates.yml.
 */
public final class CrateService implements Listener {

    /** Ein Gewinn: Gewicht, Art (coins, tokens, jewels, key, cosmetic, pet, furniture, item, cmd), Wert, Menge, Name. */
    public record Reward(double weight, String kind, String value, long amount, String name) {}

    public record Crate(String mode, String id, String name, String key, List<Reward> rewards) {
        public double total() {
            double t = 0;
            for (Reward r : rewards) t += r.weight();
            return t;
        }

        public double chance(Reward r) {
            return total() == 0 ? 0 : 100.0 * r.weight() / total();
        }
    }

    private final KubyPlugins plugin;
    private final File file;
    /** Block "welt;x;y;z" -> modus:id. */
    private final Map<String, String> places = new LinkedHashMap<>();
    private final Map<String, TextDisplay> labels = new HashMap<>();
    /** Elemental-Modelle über den Kisten (v2.08): Ort -> Anzeige, Ort -> Blickrichtung (Grad). */
    private final Map<String, ItemDisplay> models = new HashMap<>();
    /** Bewegliche Kisten-Modelle (13.12.2026: Animationen der Elemental-, Serien- und V5-Kisten). */
    private final CrateRigs rigs;
    private final Map<String, Float> facing = new HashMap<>();
    private final Set<String> busy = new HashSet<>();
    private final Set<UUID> opening = new HashSet<>();
    /** Wer gerade wo eine Vorschau offen hat (für "Öffnen" aus der Vorschau). */
    private final Map<UUID, String> lastCrateAt = new HashMap<>();

    public CrateService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "crates.yml");
        this.rigs = new CrateRigs(plugin);
        upgradeContent();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String line : y.getStringList("orte")) {
            int cut = line.lastIndexOf(';');
            if (cut > 0) places.put(line.substring(0, cut), line.substring(cut + 1));
        }
        for (String line : y.getStringList("ausrichtung")) {
            int cut = line.lastIndexOf(';');
            try {
                if (cut > 0) facing.put(line.substring(0, cut), Float.parseFloat(line.substring(cut + 1)));
            } catch (NumberFormatException ignored) {
            }
        }
        Bukkit.getScheduler().runTaskLater(plugin, this::spawnLabels, 40L);
        // Modelle und Schilder werden nicht gespeichert: Entlädt Minecraft den Bereich (niemand in der Nähe), sind sie
        // weg und der Kisten-Block ist eine unsichtbare Barriere (Besitzer 13.12.: „Crate Models werden nicht
        // angezeigt“). Alle 2 Sekunden neu setzen, was in geladenen Bereichen fehlt.
        Bukkit.getScheduler().runTaskTimer(plugin, this::restoreMissing, 100L, 40L);
    }

    /** Fehlende Modelle und Schilder in geladenen Chunks neu setzen (nicht während einer Öffnung). */
    private void restoreMissing() {
        for (String k : new ArrayList<>(places.keySet())) {
            if (busy.contains(k)) continue;
            Location c = centerOf(k);
            if (c == null || !c.getWorld().isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4)) continue;
            TextDisplay t = labels.get(k);
            ItemDisplay m = models.get(k);
            boolean wantModel = plugin.getConfig().getBoolean("crates.modelle", true) && modelOfKey(k) != null;
            if (t == null || !t.isValid() || (wantModel && (m == null || !m.isValid()))) label(k);
        }
    }

    private String modelOfKey(String k) {
        String v = places.get(k);
        if (v == null) return null;
        String[] p = v.split(":", 2);
        Crate cr = p.length < 2 ? null : crate(p[0], p[1]);
        return cr == null ? null : modelOf(cr);
    }

    /**
     * Neue Kisten-Inhalte des Plugins (crates.inhalt-version) in eine ältere config.yml übernehmen: die Kisten des
     * Plugins werden ersetzt bzw. ergänzt, eigene zusätzliche Kisten bleiben. Dazu fehlende Einträge (nach ID) in den
     * Listen, auf die die Kisten zeigen: Schlüsselarten, Titel, Kosmetik, XP-Shop-Schlüssel, SMP-Spielzeit.
     */
    private void upgradeContent() {
        org.bukkit.configuration.file.FileConfiguration cfg = plugin.getConfig();
        java.io.InputStream in = plugin.getResource("config.yml");
        if (in == null) return;
        YamlConfiguration def = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        int want = def.getInt("crates.inhalt-version", 0);
        int have = cfg.isSet("crates.inhalt-version") ? cfg.getInt("crates.inhalt-version") : 0;
        if (have >= want) return;
        int crates = 0;
        for (String mode : List.of(ModeService.SURVIVAL, ModeService.SMP, ModeService.SKYBLOCK)) {
            ConfigurationSection src = def.getConfigurationSection("crates." + mode);
            if (src == null) continue;
            for (String id : src.getKeys(false)) {
                ConfigurationSection c = src.getConfigurationSection(id);
                if (c == null) continue;
                String path = "crates." + mode + "." + id;
                String block = cfg.getString(path + ".block");            // eigener Block bleibt
                cfg.set(path, null);
                for (String key : c.getKeys(true)) if (!c.isConfigurationSection(key)) cfg.set(path + "." + key, c.get(key));
                if (block != null) cfg.set(path + ".block", block);
                crates++;
            }
        }
        // Stand 3 (13.12.2026: SMP 10, Survival 5, Skyblock 3 Kisten): weggefallene Kisten löschen und die Listen, die
        // Schlüssel vergeben oder verkaufen, auf den Stand des Plugins setzen (sonst gäbe es Schlüssel ohne Kiste)
        int removed = 0, reset = 0;
        for (String gone : def.getStringList("crates.entfernt")) {
            String path = "crates." + gone.trim();
            if (cfg.isSet(path)) {
                cfg.set(path, null);
                removed++;
            }
        }
        if (have < 3) {
            for (String list : List.of("playtime.stages.survival", "playtime.stages.smp", "playtime.stages.skyblock", "gluecksrad.casino.felder",
                    "gluecksrad.skyblock.felder", "farmpass.weekly-chest.keys", "xp-shop.angebote.smp.keys", "xp-shop.angebote.skyblock.keys",
                    "jewelshop.survival.items.keys", "jewelshop.smp.items.keys", "jewelshop.skyblock.items.keys", "jewelshop-survival.crates",
                    "jewelshop-survival.packages", "crates.cutscene.schluessel", "keys.ersatz")) {
                if (!def.isSet(list)) continue;
                cfg.set(list, null);
                Object v = def.get(list);
                if (v instanceof ConfigurationSection sec) {
                    for (String key : sec.getKeys(true)) if (!sec.isConfigurationSection(key)) cfg.set(list + "." + key, sec.get(key));
                } else {
                    cfg.set(list, v);
                }
                reset++;
            }
        }
        cfg.set("crates.inhalt-version", want);
        int added = 0;
        for (String list : List.of("keys.types", "tags", "cosmetics", "cosmetics-modes.survival", "xp-shop.angebote.smp.keys",
                "xp-shop.angebote.skyblock.keys", "playtime.stages.smp")) {
            added += mergeById(cfg, def, list);
        }
        plugin.saveConfig();
        plugin.getLogger().info("Kisten: neuer Inhalt (Stand " + want + ") übernommen, " + crates + " Kisten, " + removed + " entfernt, "
                + reset + " Listen neu, " + added + " neue Einträge in Schlüsseln, Titeln, Kosmetik, XP-Shop und Spielzeit.");
    }

    /** Einträge der Plugin-Liste ergänzen, deren ID (Text vor dem ersten ;) in der eigenen Liste fehlt. */
    private static int mergeById(org.bukkit.configuration.file.FileConfiguration cfg, YamlConfiguration def, String path) {
        if (!cfg.isSet(path) || !def.isList(path)) return 0;      // ohne eigene Liste gilt ohnehin die des Plugins
        List<String> mine = new ArrayList<>(cfg.getStringList(path));
        Set<String> ids = new HashSet<>();
        for (String e : mine) ids.add(idOf(e));
        int n = 0;
        for (String e : def.getStringList(path)) {
            if (ids.add(idOf(e))) {
                mine.add(e);
                n++;
            }
        }
        if (n > 0) cfg.set(path, mine);
        return n;
    }

    private static String idOf(String entry) {
        int i = entry.indexOf(';');
        return (i < 0 ? entry : entry.substring(0, i)).trim().toLowerCase(Locale.ROOT);
    }

    // =================================================================================================================
    // Katalog
    // =================================================================================================================

    public List<Crate> crates(String mode) {
        List<Crate> out = new ArrayList<>();
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("crates." + mode);
        if (s == null) return out;
        for (String id : s.getKeys(false)) {
            Crate c = crate(mode, id);
            if (c != null) out.add(c);
        }
        return out;
    }

    public Crate crate(String mode, String id) {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("crates." + mode + "." + id);
        if (c == null) return null;
        List<Reward> rewards = new ArrayList<>();
        for (String raw : c.getStringList("rewards")) {
            String[] p = raw.split(";", 3);
            if (p.length < 2) continue;
            try {
                // Gewicht darf eine Kommazahl sein (z. B. 0.1 für extrem seltene Gewinne wie die FE-15 Elytra)
                Reward r = parse(Double.parseDouble(p[0].trim().replace(',', '.')), p[1].trim(), p.length > 2 ? p[2].trim() : null);
                if (r != null) rewards.add(r);
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Ungültiger Kisten-Gewinn: " + raw);
            }
        }
        return new Crate(mode, id, c.getString("name", id), c.getString("key", id).toLowerCase(Locale.ROOT), rewards);
    }

    private Reward parse(double weight, String s, String name) {
        String[] p = s.split(":");
        String kind = p[0].toLowerCase(Locale.ROOT);
        String value = p.length > 1 ? p[1] : "";
        long amount = 1;
        try {
            switch (kind) {
                case "coins", "tokens", "jewels", "xp" -> {
                    amount = Long.parseLong(value);
                    value = "";
                }
                case "booster" -> {
                    // booster:xp|sell|cashback:Faktor:Minuten
                    if (p.length != 4 || !List.of("xp", "sell", "cashback").contains(value)) return null;
                    Double.parseDouble(p[2]);
                    amount = Long.parseLong(p[3]);
                    value = value + ":" + p[2];
                }
                case "tag" -> {
                    if (value.isEmpty()) return null;
                }
                case "key" -> amount = p.length > 2 ? Long.parseLong(p[2]) : 1;
                case "item" -> {
                    amount = p.length > 2 ? Long.parseLong(p[2]) : 1;
                    // item:MATERIAL:N:sharpness=4,unbreaking=3 (Verzauberungen hinter "|" im Wert)
                    if (p.length > 3) value = value + "|" + p[3];
                }
                case "cmd" -> value = s.substring(4);
                case "cosmetic", "pet", "furniture" -> {
                }
                default -> {
                    return null;
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
        Reward r = new Reward(weight, kind, value, amount, null);
        return new Reward(weight, kind, value, amount, name != null && !name.isEmpty() ? name : autoName(r));
    }

    /** Material eines item-Gewinns (ohne Verzauberungen). */
    public static String material(Reward r) {
        int i = r.value().indexOf('|');
        return i < 0 ? r.value() : r.value().substring(0, i);
    }

    /** Verzauberungen eines item-Gewinns (sharpness=4,unbreaking=3) auf das Item. */
    static void enchant(ItemStack it, Reward r) {
        int i = r.value().indexOf('|');
        if (i < 0) return;
        for (String part : r.value().substring(i + 1).split(",")) {
            String[] kv = part.split("=");
            if (kv.length != 2) continue;
            if (kv[0].trim().equalsIgnoreCase("mob")) {
                // Spawner-Kiste (13.12.2026): item:SPAWNER:1:mob=zombie setzt das Tier im Spawner
                org.bukkit.entity.EntityType type = org.bukkit.Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(kv[1].trim().toLowerCase(Locale.ROOT)));
                if (type != null && it.getItemMeta() instanceof org.bukkit.inventory.meta.BlockStateMeta bsm
                        && bsm.getBlockState() instanceof org.bukkit.block.CreatureSpawner cs) {
                    cs.setSpawnedType(type);
                    bsm.setBlockState(cs);
                    if (r.name() != null) bsm.displayName(Msg.parse("<!italic><yellow>" + Msg.escape(r.name())));
                    it.setItemMeta(bsm);
                }
                continue;
            }
            if (kv[0].trim().equalsIgnoreCase("area")) {
                // Flächen-Werkzeug wie im XP-Shop: baut 3 × 3 bzw. 5 × 5 Blöcke ab (Schutz gilt je Block)
                int area = "5".equals(kv[1].trim()) ? 5 : 3;
                ItemMeta meta = it.getItemMeta();
                meta.getPersistentDataContainer().set(de.kuby.kubyplugins.listener.AreaToolListener.KEY,
                        org.bukkit.persistence.PersistentDataType.INTEGER, area);
                if (r.name() != null) meta.displayName(Msg.parse("<!italic><gold>" + Msg.escape(r.name())));
                meta.lore(List.of(Msg.parse("<!italic><gray>Baut <white>" + area + " × " + area + "</white> Blöcke auf einmal ab"),
                        Msg.parse("<!italic><dark_gray>Schleichen: nur ein Block")));
                it.setItemMeta(meta);
                continue;
            }
            org.bukkit.enchantments.Enchantment e = io.papermc.paper.registry.RegistryAccess.registryAccess()
                    .getRegistry(io.papermc.paper.registry.RegistryKey.ENCHANTMENT)
                    .get(NamespacedKey.minecraft(kv[0].trim().toLowerCase(Locale.ROOT)));
            try {
                if (e != null) it.addUnsafeEnchantment(e, Integer.parseInt(kv[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private String autoName(Reward r) {
        return switch (r.kind()) {
            case "coins" -> Msg.coins(r.amount()) + " Coins";
            case "tokens" -> r.amount() + (r.amount() == 1 ? " Token" : " Tokens");
            case "jewels" -> r.amount() + (r.amount() == 1 ? " Juwel" : " Juwelen");
            case "key" -> {
                KeyService.KeyType t = plugin.keys().type(r.value());
                yield (r.amount() > 1 ? r.amount() + "× " : "") + (t == null ? r.value() : t.full());
            }
            case "cosmetic" -> {
                CosmeticService.Item it = plugin.cosmetics().find(r.value());
                yield it == null ? r.value() : it.label();
            }
            case "item" -> r.amount() + "× " + material(r).toLowerCase(Locale.ROOT).replace('_', ' ');
            case "xp" -> Msg.coins(r.amount()) + " XP";
            case "booster" -> boosterName(r);
            case "tag" -> {
                String d = plugin.tags().displayOf(r.value());
                yield "Titel „" + (d == null ? r.value() : net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                        .plainText().serialize(Msg.parse(d))) + "“";
            }
            default -> r.value();
        };
    }

    /** „Verkaufs-Booster ×2 (30 Min.)“ aus booster:sell:2:30. */
    static String boosterName(Reward r) {
        String[] b = r.value().split(":");
        String what = switch (b[0]) {
            case "xp" -> "XP-Booster";
            case "cashback" -> "Cashback-Booster";
            default -> "Verkaufs-Booster";
        };
        String f = b.length > 1 ? b[1].replace('.', ',').replaceAll(",0$", "") : "2";
        return what + " ×" + f + " (" + r.amount() + " Min.)";
    }

    /** Farbe nach Chance: häufig grau, selten blau, episch lila, sehr selten gold. */
    public static TextColor colorOf(double chance) {
        if (chance >= 15) return TextColor.color(0xD8D8E0);
        if (chance >= 5) return TextColor.color(0x64D8FF);
        if (chance >= 1.5) return TextColor.color(0xD08CFF);
        return TextColor.color(0xF8D35A);
    }

    // =================================================================================================================
    // Orte
    // =================================================================================================================

    private static String key(Block b) {
        return b.getWorld().getName() + ";" + b.getX() + ";" + b.getY() + ";" + b.getZ();
    }

    private Location centerOf(String k) {
        String[] p = k.split(";");
        World w = Bukkit.getWorld(p[0]);
        if (w == null) return null;
        return new Location(w, Integer.parseInt(p[1]) + 0.5, Integer.parseInt(p[2]), Integer.parseInt(p[3]) + 0.5);
    }

    public String set(Block b, String mode, String id) {
        if (crate(mode, id) == null) return "Diese Kiste gibt es in der Config nicht (crates." + mode + "." + id + ").";
        String k = key(b);
        places.put(k, mode + ":" + id);
        save();
        label(k);
        return null;
    }

    public boolean remove(Block b) {
        String k = key(b);
        if (places.remove(k) == null) return false;
        TextDisplay t = labels.remove(k);
        if (t != null) t.remove();
        ItemDisplay md = models.remove(k);
        if (md != null) md.remove();
        rigs.detach(k);
        facing.remove(k);
        save();
        return true;
    }

    public Map<String, String> places() {
        return new LinkedHashMap<>(places);
    }

    /** Aufgestellte Kisten eines Modus: Mitte des Blocks und Name der Kiste (für die Kamerafahrt der Einführung). */
    public List<Map.Entry<Location, String>> placedIn(String mode) {
        List<Map.Entry<Location, String>> out = new java.util.ArrayList<>();
        for (Map.Entry<String, String> e : places.entrySet()) {
            String[] p = e.getValue().split(":", 2);
            if (p.length < 2 || !p[0].equals(mode)) continue;
            Location c = centerOf(e.getKey());
            Crate cr = crate(p[0], p[1]);
            if (c != null && cr != null) out.add(Map.entry(c, cr.name()));
        }
        return out;
    }

    private Crate at(Block b) {
        if (b == null) return null;
        String v = places.get(key(b));
        if (v == null) return null;
        String[] p = v.split(":", 2);
        return crate(p[0], p[1]);
    }

    private void spawnLabels() {
        // Plätze von Kisten, die es nicht mehr gibt (13.12.2026: SMP 10, Survival 5, Skyblock 3), räumen: die
        // unsichtbare Barriere wird Luft
        boolean changed = false;
        for (String k : new ArrayList<>(places.keySet())) {
            String[] p = places.get(k).split(":", 2);
            if (p.length == 2 && crate(p[0], p[1]) != null) continue;
            Location c = centerOf(k);
            if (c != null && c.getBlock().getType() == org.bukkit.Material.BARRIER) c.getBlock().setType(org.bukkit.Material.AIR, false);
            plugin.getLogger().info("Kisten: Platz " + k + " geräumt, die Kiste " + places.get(k) + " gibt es nicht mehr.");
            places.remove(k);
            facing.remove(k);
            changed = true;
        }
        if (changed) save();
        for (String k : places.keySet()) label(k);
    }

    private void label(String k) {
        TextDisplay old = labels.remove(k);
        if (old != null) old.remove();
        Location c = centerOf(k);
        String[] p = places.get(k).split(":", 2);
        Crate cr = crate(p[0], p[1]);
        if (c == null || cr == null) return;
        KeyService.KeyType t = plugin.keys().type(cr.key());
        String color = t == null ? "#F8D35A" : t.color();
        boolean big = model(k, c, cr);
        TextDisplay d = c.getWorld().spawn(c.clone().add(0, big ? 2.15 : 1.55, 0), TextDisplay.class, e -> {
            e.text(Msg.parse("<" + color + "><b>" + Msg.escape(cr.name()) + "</b></" + color + ">\n<gray>Rechtsklick: öffnen\n"
                    + "<gray>Linksklick: Inhalt"));
            e.setBillboard(Display.Billboard.CENTER);
            e.setPersistent(false);
            e.setShadowed(true);
            e.setBackgroundColor(org.bukkit.Color.fromARGB(0x50, 0, 0, 0));
        });
        labels.put(k, d);
    }

    public void removeLabels() {
        labels.values().forEach(org.bukkit.entity.Entity::remove);
        labels.clear();
        models.values().forEach(org.bukkit.entity.Entity::remove);
        for (String k : models.keySet()) rigs.detach(k);
        models.clear();
    }

    public CrateRigs rigs() {
        return rigs;
    }

    /**
     * Modell der Kiste: crates.&lt;modus&gt;.&lt;id&gt;.modell = feuer|wasser|wind|erde|gruen|rot|lila|sakura|drache|royal|
     * chronos|aus. Ohne Eintrag (Besitzer 13.12.2026: „jede Crate ihr eigenes Model“): Survival wie bisher (Vote Grün,
     * Keyall Rot-Gold, Selten Wind, Episch Wasser, Legendär Feuer), SMP Kampf Erde, Kosmetik Lila und die Kisten V5
     * Legendär Drache, Mythisch Royal, Astro Chronos, Skyblock Insel Sakura. Die übrigen sieben bekommen eigene
     * Farbvarianten, sobald Luca sie freigibt; bis dahin das Grundmodell.
     */
    public String modelOf(Crate c) {
        String v = plugin.getConfig().getString("crates." + c.mode() + "." + c.id() + ".modell");
        return normModel(v == null ? defaultModel(c) : v);
    }

    /** Modell einer Kiste ohne Eintrag in der Config (siehe modelOf). */
    private static String defaultModel(Crate c) {
        return switch (c.mode() + ":" + c.id()) {
            case "smp:legendaer" -> "drache";
            case "smp:mythisch" -> "royal";
            case "smp:astro" -> "chronos";
            case "skyblock:insel" -> "sakura";
            // Kisten VII (Luca 13.12.2026, „Hier sind die 7 Crates“): je Kiste ohne eigenes Modell eins
            case "smp:vote" -> "grove";
            case "smp:keyall" -> "honey";
            case "smp:selten" -> "abyss";
            case "smp:episch" -> "phantom";
            case "smp:spawner" -> "kitsune";
            case "skyblock:vote" -> "yule";
            case "skyblock:legendaer" -> "phoenix";
            default -> switch (c.id()) {
                case "legendaer", "mythisch" -> "feuer";
                case "episch", "astro" -> "wasser";
                case "selten" -> "wind";
                case "farm", "kampf", "insel", "spawner" -> "erde";
                case "vote" -> "gruen";
                case "keyall" -> "rot";
                case "kosmetik" -> "lila";
                default -> "aus";
            };
        };
    }

    /** Modellname (auch deutsch oder als Farbe) auf den Namen im Pack; "aus" und Unbekanntes: null. */
    private static String normModel(String v) {
        return switch (v.toLowerCase(Locale.ROOT)) {
            case "sakura", "kirsch" -> "sakura";
            case "drache", "dragon" -> "dragon";
            case "royal", "koenig", "könig" -> "royal";
            case "chronos", "uhr" -> "chronos";
            case "kitsune", "fuchs" -> "kitsune";
            case "abyss", "tiefsee" -> "abyss";
            case "honey", "honig", "biene" -> "honey";
            case "phantom", "geist" -> "phantom";
            case "grove", "hain", "wald" -> "grove";
            case "phoenix", "phönix", "phoenix_" -> "phoenix";
            case "yule", "weihnacht", "weihnachten" -> "yule";
            case "feuer", "fire" -> "fire";
            case "wasser", "water" -> "water";
            case "wind" -> "wind";
            case "erde", "earth" -> "earth";
            case "gruen", "grün", "pink", "pink_green" -> "pink_green";
            case "rot", "gold", "red_golden" -> "red_golden";
            case "lila", "purple", "purple_light_purple" -> "purple_light_purple";
            default -> null;
        };
    }

    /**
     * Die 20 Schlüssel-Bilder von GPT (Luca 14.12.2026, Kuby-Keys.zip): Item-Modell kuby:keys/&lt;name&gt;_key, Menü-Icon
     * KitData.Icon.KEY_&lt;NAME&gt;. Je Kisten-Modell eins, dazu astro und frost ohne eigene Kiste.
     */
    public static final List<String> KEY_ART = List.of("dragon", "chronos", "royal", "sakura", "astro", "frost", "kitsune",
            "abyss", "honey", "phantom", "grove", "phoenix", "yule", "earth", "fire", "water", "wind", "pink_green",
            "purple_light_purple", "red_golden");

    /**
     * Schlüssel-Bild einer Kiste: crates.&lt;modus&gt;.&lt;id&gt;.schluessel (Name aus KEY_ART, auch deutsch wie beim Modell),
     * sonst der Schlüssel zum Modell der Kiste (Drache-Kiste, Drache-Schlüssel); ohne Modell der des Standard-Modells.
     * Nur das Bild: welche Kiste ein Schlüssel öffnet, entscheidet weiter die Schlüssel-Art (Crate.key).
     */
    public String keyArtOf(Crate c) {
        String v = plugin.getConfig().getString("crates." + c.mode() + "." + c.id() + ".schluessel");
        if (v != null) {
            String n = switch (v.toLowerCase(Locale.ROOT)) {
                case "astro", "stern", "planet" -> "astro";
                case "frost", "eis", "schnee" -> "frost";
                default -> normModel(v);
            };
            if (n != null && KEY_ART.contains(n)) return n;
        }
        String m = modelOf(c);
        if (m == null) m = normModel(defaultModel(c));
        return m != null && KEY_ART.contains(m) ? m : null;
    }

    /** Modell über die Kiste stellen; der Block wird unsichtbar (Barriere, bleibt anklickbar). True, wenn ein Modell steht. */
    private boolean model(String k, Location c, Crate cr) {
        ItemDisplay old = models.remove(k);
        if (old != null) old.remove();
        rigs.detach(k);
        String el = plugin.getConfig().getBoolean("crates.modelle", true) ? modelOf(cr) : null;
        Block b = c.getBlock();
        if (el == null) {
            if (b.getType() == org.bukkit.Material.BARRIER) b.setBlockData(blockOf(cr).createBlockData(), false);
            return false;
        }
        if (!facing.containsKey(k)) {
            float yaw = 0;
            if (b.getBlockData() instanceof org.bukkit.block.data.Directional dir) yaw = yawOf(dir.getFacing());
            facing.put(k, yaw);
            save();
        }
        if (b.getType() != org.bukkit.Material.BARRIER) b.setType(org.bukkit.Material.BARRIER, false);
        float yaw = facing.getOrDefault(k, 0f) + (float) plugin.getConfig().getDouble("crates.modell-drehung", 0);
        float scale = (float) plugin.getConfig().getDouble("crates.modell-groesse", 1.0);
        ItemStack it = new ItemStack(org.bukkit.Material.PAPER);
        boolean animated = rigs.has(el) && rigs.bodyModel(el) != null;
        it.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, animated
                ? net.kyori.adventure.key.Key.key(rigs.bodyModel(el))
                : net.kyori.adventure.key.Key.key("kuby", "crate/" + el + "_block"));
        Location at = c.clone().add(0, 0.5, 0);
        at.setYaw(yaw);
        ItemDisplay d = c.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setItemStack(it);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setPersistent(false);
            e.setRotation(yaw, 0);
            e.setViewRange(1.5f);
            if (Math.abs(scale - 1f) > 1e-3) {
                e.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(0, (scale - 1f) * 0.5f, 0),
                        new org.joml.Quaternionf(), new org.joml.Vector3f(scale, scale, scale), new org.joml.Quaternionf()));
            }
        });
        models.put(k, d);
        if (animated) rigs.attach(k, d, el, cr.mode(), cr.key(), scale);
        return true;
    }

    private static float yawOf(org.bukkit.block.BlockFace f) {
        return switch (f) {
            case SOUTH -> 0f;
            case WEST -> 90f;
            case NORTH -> 180f;
            case EAST -> -90f;
            default -> 0f;
        };
    }

    // =================================================================================================================
    // Klicks
    // =================================================================================================================

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK && e.getAction() != Action.LEFT_CLICK_BLOCK) return;
        // Editor-Item in der Hand: der Editor setzt (EditorService), die Kiste öffnet nicht
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && plugin.editor().isPlaceable(e.getItem())) return;
        Crate c = at(e.getClickedBlock());
        if (c == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        // Admin: Schleichen + Linksklick baut die Kiste ab und gibt das Editor-Item zurück
        if (e.getAction() == Action.LEFT_CLICK_BLOCK && p.isSneaking() && p.hasPermission("kuby.admin")) {
            Block b = e.getClickedBlock();
            remove(b);
            b.setType(org.bukkit.Material.AIR);
            plugin.editor().give(p, editorItem(c));
            Msg.send(p, "<green>Kiste <white>" + Msg.escape(c.name()) + "</white> abgebaut. <gray>Mit dem Item wieder setzen.");
            return;
        }
        lastCrateAt.put(p.getUniqueId(), key(e.getClickedBlock()));
        if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
            plugin.crateScreens().preview(p, c, true);
            return;
        }
        open(p, c, e.getClickedBlock(), p.isSneaking());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (at(e.getBlock()) != null) e.setCancelled(true);
    }

    /** Editor-Item: setzt diese Kiste per Rechtsklick (Block nach Wahl in der Config: crates.&lt;modus&gt;.&lt;id&gt;.block). */
    public org.bukkit.inventory.ItemStack editorItem(Crate c) {
        KeyService.KeyType t = plugin.keys().type(c.key());
        String color = t == null ? "#F8D35A" : t.color();
        return plugin.editor().placeable("crate", c.mode() + ":" + c.id(), new org.bukkit.inventory.ItemStack(blockOf(c)),
                "<" + color + "><b>Kiste: " + Msg.escape(c.name()) + "</b>", List.of("<gray>Modus: <white>" + ModeService.label(c.mode()),
                        "<gray>Inhalt: <white>" + c.rewards().size() + " Gewinne", "<dark_gray>Abbauen: Schleichen + Linksklick"));
    }

    /** Block der Kiste: crates.&lt;modus&gt;.&lt;id&gt;.block, sonst Truhe. */
    public org.bukkit.Material blockOf(Crate c) {
        String b = plugin.getConfig().getString("crates." + c.mode() + "." + c.id() + ".block", "CHEST");
        org.bukkit.Material m = org.bukkit.Material.matchMaterial(b);
        return m != null && m.isBlock() ? m : org.bukkit.Material.CHEST;
    }

    /** Editor: Kiste auf den Block setzen (Blickrichtung zum Spieler). */
    public String placeFromEditor(Player p, Block at, String value) {
        String[] v = value.split(":", 2);
        Crate c = v.length < 2 ? null : crate(v[0], v[1]);
        if (c == null) return "Diese Kiste gibt es in der Config nicht mehr.";
        org.bukkit.block.data.BlockData d = blockOf(c).createBlockData();
        if (d instanceof org.bukkit.block.data.Directional dir && dir.getFaces().contains(p.getFacing().getOppositeFace())) {
            dir.setFacing(p.getFacing().getOppositeFace());
        }
        at.setBlockData(d, false);
        facing.put(key(at), yawOf(p.getFacing().getOppositeFace()));
        String err = set(at, c.mode(), c.id());
        if (err != null) {
            at.setType(org.bukkit.Material.AIR);
            return err;
        }
        Msg.send(p, "<green>Kiste <white>" + Msg.escape(c.name()) + "</white> gesetzt. <gray>Abbauen: Schleichen + Linksklick.");
        return null;
    }

    /** Aus der Vorschau öffnen: nur, wenn der Spieler noch an der Kiste steht. */
    public void openFromPreview(Player p, Crate c) {
        String k = lastCrateAt.get(p.getUniqueId());
        Location at = k == null ? null : centerOf(k);
        if (at == null || at.getWorld() != p.getWorld() || at.distanceSquared(p.getLocation()) > 36) {
            Msg.send(p, "<red>Geh dafür zur Kiste am Spawn.");
            return;
        }
        open(p, c, at.getBlock(), p.isSneaking());
    }

    public void open(Player p, Crate c, Block block, boolean skip) {
        UUID id = p.getUniqueId();
        String mode = plugin.modes().modeOf(id);
        if (!mode.equals(c.mode())) {
            Msg.send(p, "<red>Diese Kiste gehört zu " + ModeService.label(c.mode()) + ".");
            return;
        }
        if (opening.contains(id)) return;
        if (c.rewards().isEmpty()) return;
        KeyService.KeyType t = plugin.keys().type(c.key());
        if (!plugin.keys().take(id, mode, c.key(), 1)) {
            Msg.send(p, "<red>Du brauchst einen " + (t == null ? c.key() : t.colored()) + "<red>. <gray>Schlüssel gibt es beim Voten, "
                    + "für Spielzeit, bei Events und im <white>/juwelenshop</white>.");
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            p.playSound(block.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1f, 1f);
            return;
        }
        Reward win = roll(c);
        give(p, c, win);
        plugin.battlepass().count(id, "CRATE", 1, c.key().toUpperCase(java.util.Locale.ROOT));
        String k = key(block);
        if (skip || busy.contains(k)) {
            rigs.open(k, 2.0);
            announce(p, c, win);
            return;
        }
        if (cinematic(p, c, win, block)) {
            rigs.open(k, 3.0);
            return;
        }
        // so lange läuft animate (Drehen, Anzeige, Ausblenden); geöffnet wird immer mit open
        rigs.open(k, 5.6);
        animate(p, c, win, block, k);
    }

    /**
     * Kino-Szene beim Öffnen (Crates, deren Schlüssel man mit Juwelen kauft; mit Grafik-Pack). Die Belohnung ist
     * schon vergeben; am Ende kommt die Meldung im Chat. false = normale Animation.
     */
    private boolean cinematic(Player p, Crate c, Reward win, Block block) {
        if (!plugin.getConfig().getBoolean("crates.cutscene.aktiv", false)) return false;
        List<String> keys = plugin.getConfig().getStringList("crates.cutscene.schluessel");
        if (keys.isEmpty()) keys = List.of("episch", "legendaer", "kosmetik");
        if (!keys.contains(c.key()) || plugin.cinema() == null || !plugin.uiPack().javaPack(p) || plugin.cinema().active(p)) return false;
        double ch = c.chance(win);
        int tier = ch < 1.5 ? 3 : ch < 5 ? 2 : ch < 15 ? 1 : 0;
        ItemStack di = displayItem(c, win);
        net.kyori.adventure.key.Key mk = di.getData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL);
        String model = mk != null ? mk.asString() : di.getType().getKey().toString();
        String shortName = win.name().split(" \\(")[0].replace("ß", "SS");
        if (shortName.length() > 22) shortName = shortName.substring(0, 21) + ".";
        de.kuby.kubyplugins.cinema.V3 crate = new de.kuby.kubyplugins.cinema.V3(block.getX() + 0.5, block.getY(), block.getZ() + 0.5);
        Location pl = p.getLocation();
        de.kuby.kubyplugins.cinema.scenes.CrateReveal s = new de.kuby.kubyplugins.cinema.scenes.CrateReveal(crate,
                new de.kuby.kubyplugins.cinema.V3(pl.getX(), pl.getY(), pl.getZ()), tier, model, shortName,
                String.format(Locale.GERMANY, "%.1f %%", ch), ThreadLocalRandom.current().nextLong());
        de.kuby.kubyplugins.cinema.Cinema.Options o = new de.kuby.kubyplugins.cinema.Cinema.Options();
        o.anchor = block.getLocation().add(0.5, 0, 0.5);
        o.skippable = true;
        o.onEnd = (pp, res) -> {
            if (pp.isOnline()) announce(pp, c, win);
        };
        return plugin.cinema().play(p, s, o);
    }

    private Reward roll(Crate c) {
        // Währungen, die es im Modus der Kiste nicht gibt (Tokens außerhalb von Survival), werden nicht gezogen (v2.05)
        List<Reward> pool = new ArrayList<>();
        double total = 0;
        for (Reward w : c.rewards()) {
            if (("tokens".equals(w.kind()) || "xp".equals(w.kind())) && !ModeService.hasCurrency(c.mode(), w.kind())) continue;
            if ("booster".equals(w.kind()) && w.value().startsWith("xp:") && !ModeService.hasCurrency(c.mode(), "xp")) continue;
            pool.add(w);
            total += w.weight();
        }
        if (pool.isEmpty()) pool = c.rewards();
        double r = ThreadLocalRandom.current().nextDouble() * (total > 0 ? total : 1);
        for (Reward w : pool) {
            r -= w.weight();
            if (r < 0) return w;
        }
        return pool.get(pool.size() - 1);
    }

    private void give(Player p, Crate c, Reward r) {
        UUID id = p.getUniqueId();
        switch (r.kind()) {
            case "coins" -> plugin.modes().depositIn(id, c.mode(), r.amount());
            case "jewels" -> plugin.jewels().add(id, r.amount());
            case "tokens" -> plugin.give("tokens", id, r.amount());
            case "xp" -> plugin.modes().xpIn(id, c.mode(), r.amount());
            case "booster" -> {
                String[] b = r.value().split(":");
                plugin.booster().grant(id, b[0], Double.parseDouble(b[1]), (int) r.amount());
            }
            case "tag" -> {
                if (plugin.tags().has(id, r.value())) {
                    // Titel schon da: Ersatz in Juwelen wie bei doppelter Kosmetik
                    long back = plugin.getConfig().getLong("crates.duplicate-jewels", 10);
                    plugin.jewels().add(id, back);
                    Msg.send(p, "<gray>Diesen Titel hast du schon, dafür gibt es <#5FE3A0>" + back + " Juwelen</#5FE3A0>.");
                } else {
                    plugin.tags().grant(id, r.value());
                }
            }
            case "key" -> plugin.keys().give(id, c.mode(), r.value(), (int) r.amount());
            case "cosmetic" -> {
                CosmeticService.Item it = plugin.cosmetics().find(r.value());
                if (it != null) {
                    if (plugin.cosmetics().owns(id, it)) {
                        // Doppelt: Ersatz in Juwelen
                        long back = plugin.getConfig().getLong("crates.duplicate-jewels", 10);
                        plugin.jewels().add(id, back);
                        Msg.send(p, "<gray>" + it.label() + " hast du schon, dafür gibt es <#5FE3A0>" + back + " Juwelen</#5FE3A0>.");
                    } else {
                        plugin.cosmetics().grant(id, it);
                    }
                }
            }
            case "pet" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "pet give " + p.getName() + " " + r.value());
            case "furniture" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "moebel give " + p.getName() + " " + r.value());
            case "item" -> {
                Material m = Material.matchMaterial(material(r));
                if (m != null) {
                    // volle Menge in Stapeln: "2 Totems" gab sonst nur eins (Stapelgröße 1)
                    long left = Math.min(r.amount(), 64L * 54);
                    while (left > 0) {
                        int n = (int) Math.min(left, m.getMaxStackSize());
                        ItemStack it = new ItemStack(m, n);
                        enchant(it, r);
                        plugin.abholbox().give(p, it);
                        left -= n;
                    }
                }
            }
            case "cmd" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), r.value().replace("%player%", p.getName()));
            default -> {
            }
        }
    }

    private void announce(Player p, Crate c, Reward r) {
        double ch = c.chance(r);
        String col = colorOf(ch).asHexString();
        Msg.send(p, "<#F0A050><b>KISTE</b> <dark_gray>▶ <gray>" + Msg.escape(c.name()) + ": <" + col + "><b>" + Msg.escape(r.name())
                + "</b></" + col + "> <dark_gray>(" + String.format(Locale.GERMANY, "%.1f", ch) + " %)");
        if (ch < 1.5) {
            plugin.notifications().send("notify.crate", "<#F0A050><b>KISTE</b> <dark_gray>▶ <white>" + p.getName() + " <gray>hat <" + col + ">"
                    + Msg.escape(r.name()) + "</" + col + "> <gray>aus der " + Msg.escape(c.name()) + " gezogen!");
        }
        Sfx.play(plugin, p, ch < 5 ? Sfx.Kind.SUCCESS_BIG : Sfx.Kind.SUCCESS);
    }

    /** Anzeige-Item für einen Gewinn in einer Kiste (Schlüssel mit dem Bild der passenden Kiste im Modus der Kiste). */
    public ItemStack displayItem(Crate c, Reward r) {
        ItemStack it = displayItem(r);
        if ("key".equals(r.kind())) plugin.keys().skin(it, c.mode(), r.value());
        return it;
    }

    /** Anzeige-Item für einen Gewinn. */
    public ItemStack displayItem(Reward r) {
        Material m = switch (r.kind()) {
            case "coins" -> Material.GOLD_NUGGET;
            case "tokens" -> Material.AMETHYST_SHARD;
            case "jewels" -> Material.EMERALD;
            case "key" -> Material.TRIAL_KEY;
            case "pet" -> Material.LEAD;
            case "furniture" -> Material.OAK_STAIRS;
            case "item" -> {
                Material x = Material.matchMaterial(material(r));
                yield x == null || !x.isItem() ? Material.CHEST : x;
            }
            case "cosmetic" -> Material.PAPER;
            case "xp" -> Material.EXPERIENCE_BOTTLE;
            case "booster" -> r.value().startsWith("xp:") ? Material.EXPERIENCE_BOTTLE : Material.GOLD_INGOT;
            case "tag" -> Material.NAME_TAG;
            default -> Material.CHEST;
        };
        ItemStack it = new ItemStack(m);
        if (r.kind().equals("item")) enchant(it, r);
        if (r.kind().equals("cosmetic")) {
            CosmeticService.Item ci = plugin.cosmetics().find(r.value());
            ItemMeta meta = it.getItemMeta();
            if (ci != null && ci.model() != null) meta.setItemModel(new NamespacedKey("kuby", "hat/" + ci.model()));
            else meta.setItemModel(NamespacedKey.minecraft("blaze_powder"));
            it.setItemMeta(meta);
        }
        return it;
    }

    private void animate(Player p, Crate c, Reward win, Block block, String k) {
        busy.add(k);
        opening.add(p.getUniqueId());
        Location top = block.getLocation().add(0.5, 1.15, 0.5);
        p.playSound(top, Sound.BLOCK_CHEST_OPEN, 1f, 1f);
        TextDisplay label = labels.get(k);
        if (label != null) label.setTextOpacity((byte) 30);
        ItemDisplay d = top.getWorld().spawn(top, ItemDisplay.class, e -> {
            e.setItemStack(displayItem(c, c.rewards().get(0)));
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.6f, 0.6f, 0.6f), new Quaternionf()));
            e.setTeleportDuration(3);
        });
        int[] delays = {2, 2, 2, 2, 2, 3, 3, 3, 4, 4, 5, 6, 8, 10};
        List<Reward> pool = c.rewards();
        int t = 0;
        for (int i = 0; i < delays.length; i++) {
            t += delays[i];
            final int step = i;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!d.isValid()) return;
                boolean last = step == delays.length - 1;
                Reward show = last ? win : pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
                d.setItemStack(displayItem(c, show));
                d.teleport(top.clone().add(0, step * 0.04, 0));
                top.getWorld().playSound(top, Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 0.8f + step * 0.08f);
            }, t);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            double ch = c.chance(win);
            Location at = d.isValid() ? d.getLocation() : top;
            de.kuby.kubyplugins.util.Fx.particle(plugin, at, ch < 1.5 ? Particle.TOTEM_OF_UNDYING : Particle.HAPPY_VILLAGER, ch < 1.5 ? 60 : 20,
                    0.3, 0.3, 0.3, 0.2);
            at.getWorld().playSound(at, ch < 5 ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
            TextDisplay name = at.getWorld().spawn(at.clone().add(0, 0.55, 0), TextDisplay.class, e -> {
                e.text(Msg.parse("<" + colorOf(ch).asHexString() + "><b>" + Msg.escape(win.name())));
                e.setBillboard(Display.Billboard.CENTER);
                e.setPersistent(false);
            });
            if (p.isOnline()) announce(p, c, win);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                d.remove();
                name.remove();
                if (label != null && label.isValid()) label.setTextOpacity((byte) -1);
                busy.remove(k);
                opening.remove(p.getUniqueId());
                top.getWorld().playSound(top, Sound.BLOCK_CHEST_CLOSE, 0.8f, 1f);
            }, 50L);
        }, t + 4L);
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        List<String> lines = new ArrayList<>();
        places.forEach((k, v) -> lines.add(k + ";" + v));
        y.set("orte", lines);
        List<String> dirs = new ArrayList<>();
        facing.forEach((k, v) -> { if (places.containsKey(k)) dirs.add(k + ";" + v); });
        y.set("ausrichtung", dirs);
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("crates.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
