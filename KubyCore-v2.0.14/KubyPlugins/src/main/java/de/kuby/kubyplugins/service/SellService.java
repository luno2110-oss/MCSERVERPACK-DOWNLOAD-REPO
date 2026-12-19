package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** /sell, /worth und /sellmulti: Verkaufspreise aus der Config plus Multiplikator-Stufen pro Spieler. */
public final class SellService {

    private final KubyPlugins plugin;
    private final File file;
    private final Map<UUID, Integer> levels = new ConcurrentHashMap<>();
    /** Verkaufte Items seit dem Start (Profil „Verkauft“). */
    private final Map<UUID, Long> sold = new ConcurrentHashMap<>();

    public SellService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "sell.yml");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String key : yml.getKeys(false)) {
            levels.put(UUID.fromString(key), yml.getInt(key + ".level"));
            long n = yml.getLong(key + ".verkauft");
            if (n > 0) sold.put(UUID.fromString(key), n);
        }
    }

    public Map<Material, Long> worth() {
        Map<Material, Long> result = new LinkedHashMap<>();
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("worth");
        if (s == null) return result;
        for (String key : s.getKeys(false)) {
            Material m = Material.matchMaterial(key);
            if (m != null) result.put(m, s.getLong(key));
        }
        return result;
    }

    public long sold(UUID id) {
        return sold.getOrDefault(id, 0L);
    }

    public int level(UUID id) {
        return levels.getOrDefault(id, 0);
    }

    public int maxLevel() {
        return plugin.getConfig().getInt("sellmulti.max-level", 10);
    }

    public double multiplier(UUID id) {
        // dazu ein laufender Verkaufs-Booster aus dem XP-Shop (v2.05)
        return (1.0 + level(id) * plugin.getConfig().getDouble("sellmulti.step", 0.05)) * plugin.booster().sellMultiplier(id);
    }

    public long upgradeCost(UUID id) {
        return plugin.getConfig().getLong("sellmulti.base-cost", 500) * (level(id) + 1);
    }

    /** Stufe kaufen. Gibt null bei Erfolg zurück, sonst eine Fehlermeldung. */
    public synchronized String upgrade(UUID id) {
        if (level(id) >= maxLevel()) return "Du hast bereits die Maximalstufe.";
        long cost = upgradeCost(id);
        if (!plugin.economy().withdraw(id, cost)) return "Nicht genug$ (" + Msg.coins(cost) + ").";
        levels.put(id, level(id) + 1);
        save();
        return null;
    }

    // =================================================================================================================
    // Preise für alle Items (Bug-Meldung 14.12.2026: „es sollen alle Items verkauft werden können“)
    // Reihenfolge: 1. worth in der Config (von Hand, /kadmin), 2. Shop-Kurs je Stück mal sell.anteil-shop (folgt der
    // Börse, Verkäufe drücken den Kurs), 3. feste Grundwerte (Erze, Mob-Drops, Natur), 4. aus dem Rezept (Summe der
    // Zutaten), 5. Grundwert nach Seltenheit. Nicht verkaufbar sind nur Admin-Items (Befehlsblock, Spawn-Ei, Barriere …).
    // =================================================================================================================

    private Map<Material, Double> valueCache = new java.util.EnumMap<>(Material.class);
    private Map<Material, Double> buyCache = new java.util.EnumMap<>(Material.class);
    private final java.util.Set<Material> buying = java.util.EnumSet.noneOf(Material.class);
    private long valueAt;
    private Map<Material, List<org.bukkit.inventory.Recipe>> recipes;
    private final java.util.Set<Material> visiting = java.util.EnumSet.noneOf(Material.class);

    /** Wert eines Stücks dieses Materials ohne Stufe und Meta, 0 = nicht verkaufbar. */
    public synchronized double pieceValue(Material m) {
        long now = System.currentTimeMillis();
        if (now - valueAt > 60_000L) {
            valueCache = new java.util.EnumMap<>(Material.class);
            buyCache = new java.util.EnumMap<>(Material.class);
            valueAt = now;
        }
        Double v = valueCache.get(m);
        if (v != null) return v;
        visiting.clear();
        return compute(m);
    }

    private double compute(Material m) {
        Double v = valueCache.get(m);
        if (v != null) return v;
        if (!sellable(m)) {
            valueCache.put(m, 0.0);
            return 0;
        }
        visiting.add(m);
        double r;
        long cfg = plugin.getConfig().getLong("worth." + m.name(), 0);
        if (cfg <= 0) cfg = plugin.getConfig().getLong("worth." + m.name().toLowerCase(java.util.Locale.ROOT), 0);
        if (cfg > 0) r = cfg;
        else {
            double shop = shopValue(m);
            if (shop > 0) r = shop;
            else {
                Double base = BASE.get(m.name());
                r = base != null ? base : recipeValue(m);
                if (r <= 0) r = rarityValue(m);
            }
        }
        visiting.remove(m);
        r = Math.max(0.1, Math.round(r * 100) / 100.0);
        valueCache.put(m, r);
        return r;
    }

    /** Günstigster Shop-Kurs je Stück (Bereiche mit Börse und Wochenend-Shop in $) mal Anteil, 0 = nicht im Shop. */
    private double shopValue(Material m) {
        if (plugin.shop() == null) return 0;
        double share = plugin.getConfig().getDouble("sell.anteil-shop", 0.35), best = 0;
        List<String> secs = new java.util.ArrayList<>(EconomyMarketService.DYNAMIC);
        secs.add(ShopService.WEEKEND);
        for (String sec : secs) {
            for (ShopService.Item it : plugin.shop().items(sec)) {
                if (it.material() != m || it.special() != null || it.amount() <= 0) continue;
                long price = plugin.investments() != null && EconomyMarketService.DYNAMIC.contains(sec)
                        ? plugin.investments().priceOf(it) : it.price();
                double per = price * share / it.amount();
                if (per > 0 && (best <= 0 || per < best)) best = per;
            }
        }
        return best;
    }

    /** Wert aus dem günstigsten Rezept (Werkbank, Ofen, Steinsäge, Schmiede): Summe der Zutaten durch die Menge. */
    private void loadRecipes() {
        if (recipes == null) {
            recipes = new java.util.EnumMap<>(Material.class);
            for (java.util.Iterator<org.bukkit.inventory.Recipe> i = org.bukkit.Bukkit.recipeIterator(); i.hasNext(); ) {
                try {
                    org.bukkit.inventory.Recipe r = i.next();
                    if (r == null || r.getResult().getType().isAir()) continue;
                    recipes.computeIfAbsent(r.getResult().getType(), k -> new java.util.ArrayList<>()).add(r);
                } catch (Throwable ignored) {
                    // einzelne kaputte Rezepte überspringen
                }
            }
        }
    }

    private double recipeValue(Material m) {
        loadRecipes();
        double best = 0;
        for (org.bukkit.inventory.Recipe r : recipes.getOrDefault(m, List.of())) {
            List<org.bukkit.inventory.RecipeChoice> in = new java.util.ArrayList<>();
            if (r instanceof org.bukkit.inventory.ShapedRecipe sr) {
                for (String row : sr.getShape())
                    for (char c : row.toCharArray()) {
                        org.bukkit.inventory.RecipeChoice ch = sr.getChoiceMap().get(c);
                        if (ch != null) in.add(ch);
                    }
            } else if (r instanceof org.bukkit.inventory.ShapelessRecipe sl) in.addAll(sl.getChoiceList());
            else if (r instanceof org.bukkit.inventory.CookingRecipe<?> cr) in.add(cr.getInputChoice());
            else if (r instanceof org.bukkit.inventory.StonecuttingRecipe st) in.add(st.getInputChoice());
            else if (r instanceof org.bukkit.inventory.SmithingTransformRecipe sm) {
                in.add(sm.getBase());
                in.add(sm.getAddition());
            } else continue;
            double sum = 0;
            boolean ok = !in.isEmpty();
            for (org.bukkit.inventory.RecipeChoice ch : in) {
                double v = choiceValue(ch);
                if (v <= 0) {
                    ok = false;
                    break;
                }
                sum += v;
            }
            if (!ok) continue;
            double per = sum / Math.max(1, r.getResult().getAmount());
            if (best <= 0 || per < best) best = per;
        }
        return best;
    }

    private double choiceValue(org.bukkit.inventory.RecipeChoice ch) {
        List<Material> mats = new java.util.ArrayList<>();
        if (ch instanceof org.bukkit.inventory.RecipeChoice.MaterialChoice mc) mats.addAll(mc.getChoices());
        else if (ch instanceof org.bukkit.inventory.RecipeChoice.ExactChoice ec) for (ItemStack i : ec.getChoices()) mats.add(i.getType());
        double best = 0;
        for (Material x : mats) {
            if (x.isAir() || visiting.contains(x)) continue;
            double v = compute(x);
            if (v > 0 && (best <= 0 || v < best)) best = v;
        }
        return best;
    }

    private double rarityValue(Material m) {
        if (plugin.investments() == null) return 1;
        return switch (plugin.investments().rarityOf(m)) {
            case FREQUENT -> 0.5;
            case COMMON -> 1;
            case RARE -> 8;
            case VERY_RARE -> 60;
            case UNIQUE -> 300;
        };
    }

    /** Nur Admin- und Creative-Items sind nicht verkaufbar. */
    public static boolean sellable(Material m) {
        if (m == null || m.isAir() || !m.isItem()) return false;
        String n = m.name();
        return !(n.endsWith("_SPAWN_EGG") || n.contains("COMMAND_BLOCK") || n.startsWith("STRUCTURE_") || n.startsWith("TEST_")
                || n.equals("JIGSAW") || n.equals("BARRIER") || n.equals("LIGHT") || n.equals("DEBUG_STICK") || n.equals("BEDROCK")
                || n.equals("KNOWLEDGE_BOOK") || n.equals("END_PORTAL_FRAME") || n.equals("REINFORCED_DEEPSLATE") || n.equals("SPAWNER")
                || n.equals("TRIAL_SPAWNER") || n.equals("VAULT") || n.equals("PETRIFIED_OAK_SLAB") || n.equals("BUDDING_AMETHYST")
                || n.equals("DRAGON_EGG"));
    }

    /** Feste Grundwerte je Stück für Rohstoffe ohne Rezept und ohne Shop (Erze, Mob-Drops, Natur, Seltenes). */
    static final Map<String, Double> BASE = new java.util.HashMap<>();
    static {
        Object[] t = {
            // Rohstoffe und Erze
            "RAW_IRON", 15, "RAW_GOLD", 22, "RAW_COPPER", 3, "COPPER_INGOT", 4, "CHARCOAL", 2, "LAPIS_LAZULI", 4, "QUARTZ", 4,
            "AMETHYST_SHARD", 3, "ANCIENT_DEBRIS", 900, "NETHERITE_SCRAP", 950, "GLOWSTONE_DUST", 2, "FLINT", 1, "CLAY_BALL", 1,
            "COAL_ORE", 4, "DEEPSLATE_COAL_ORE", 4, "IRON_ORE", 18, "DEEPSLATE_IRON_ORE", 18, "COPPER_ORE", 5, "DEEPSLATE_COPPER_ORE", 5,
            "GOLD_ORE", 26, "DEEPSLATE_GOLD_ORE", 26, "NETHER_GOLD_ORE", 10, "REDSTONE_ORE", 8, "DEEPSLATE_REDSTONE_ORE", 8,
            "LAPIS_ORE", 15, "DEEPSLATE_LAPIS_ORE", 15, "DIAMOND_ORE", 220, "DEEPSLATE_DIAMOND_ORE", 220, "EMERALD_ORE", 130,
            "DEEPSLATE_EMERALD_ORE", 130, "NETHER_QUARTZ_ORE", 5, "OBSIDIAN", 8, "CRYING_OBSIDIAN", 10,
            // Mob-Drops
            "SPIDER_EYE", 3, "SLIME_BALL", 6, "BLAZE_ROD", 15, "GHAST_TEAR", 40, "LEATHER", 4, "FEATHER", 1, "RABBIT_HIDE", 2,
            "RABBIT_FOOT", 15, "PHANTOM_MEMBRANE", 12, "SHULKER_SHELL", 150, "PRISMARINE_SHARD", 2, "PRISMARINE_CRYSTALS", 3,
            "INK_SAC", 2, "GLOW_INK_SAC", 5, "NAUTILUS_SHELL", 40, "HEART_OF_THE_SEA", 500, "TURTLE_SCUTE", 25,
            "ARMADILLO_SCUTE", 10, "BREEZE_ROD", 20, "ECHO_SHARD", 60, "WITHER_SKELETON_SKULL", 400, "NETHER_STAR", 3000,
            "DRAGON_BREATH", 50, "TOTEM_OF_UNDYING", 1500, "TRIDENT", 2500, "ELYTRA", 8000, "HEAVY_CORE", 3000,
            "ENCHANTED_GOLDEN_APPLE", 3000, "SADDLE", 50, "NAME_TAG", 40, "EXPERIENCE_BOTTLE", 5, "ENCHANTED_BOOK", 30,
            "TRIAL_KEY", 30, "OMINOUS_TRIAL_KEY", 150, "SNIFFER_EGG", 300, "DRAGON_HEAD", 1000, "MUSIC_DISC_PIGSTEP", 200,
            "BEEF", 2, "PORKCHOP", 2, "CHICKEN", 1.5, "MUTTON", 2, "RABBIT", 2, "COD", 1.5, "SALMON", 2, "TROPICAL_FISH", 3,
            "PUFFERFISH", 3, "HONEYCOMB", 3, "EGG", 1, "BLUE_EGG", 1, "BROWN_EGG", 1,
            // Natur
            "DIRT", 0.2, "GRASS_BLOCK", 0.5, "SAND", 0.5, "RED_SAND", 0.5, "GRAVEL", 0.5, "NETHERRACK", 0.2, "END_STONE", 1,
            "SOUL_SAND", 1, "SOUL_SOIL", 1, "BASALT", 0.5, "BLACKSTONE", 0.5, "COBBLED_DEEPSLATE", 0.5, "DEEPSLATE", 0.6,
            "TUFF", 0.5, "CALCITE", 1, "ICE", 1, "SNOWBALL", 0.2, "KELP", 0.3, "SUGAR_CANE", 1, "BAMBOO", 0.3, "CACTUS", 1,
            "VINE", 0.3, "LILY_PAD", 1, "NETHER_WART", 1.5, "GLOW_BERRIES", 1, "SWEET_BERRIES", 1, "POISONOUS_POTATO", 0.1,
            "POINTED_DRIPSTONE", 1, "MOSS_BLOCK", 1, "MYCELIUM", 1, "PODZOL", 0.5, "MUD", 0.5, "CLAY", 4, "SNOW_BLOCK", 0.8,
            "PACKED_ICE", 9, "BLUE_ICE", 81, "MAGMA_BLOCK", 2, "SHROOMLIGHT", 3, "BROWN_MUSHROOM", 1, "RED_MUSHROOM", 1,
            "CRIMSON_FUNGUS", 1, "WARPED_FUNGUS", 1, "CHORUS_FLOWER", 5, "SCULK", 1, "SCULK_CATALYST", 30, "SCULK_SHRIEKER", 30,
            "SPONGE", 60, "WET_SPONGE", 60, "COBWEB", 2, "BONE_BLOCK", 9, "GOAT_HORN", 50, "TURTLE_EGG", 20, "FROGSPAWN", 5
        };
        for (int i = 0; i < t.length; i += 2) BASE.put((String) t[i], ((Number) t[i + 1]).doubleValue());
    }

    /**
     * Günstigste Kaufkosten je Stück in $: im Shop (Börsen-Bereiche und Wochenende) oder per Rezept aus Shop-Items
     * gebaut. Unendlich, wenn man es nicht kaufen kann. Bug-Suche 14.12.2026: mit Sell-Axt (bis ×4), Booster (bis ×2),
     * Sellmulti und Wochen-Meta brachte Verkaufen bis zu 5× den Kaufpreis (Geld aus dem Nichts).
     */
    public synchronized double buyCost(Material m) {
        pieceValue(m);   // Cache-Zeit auffrischen
        buying.clear();
        return buyCostOf(m);
    }

    private double buyCostOf(Material m) {
        Double c = buyCache.get(m);
        if (c != null) return c;
        double best = Double.POSITIVE_INFINITY;
        if (plugin.shop() != null) {
            List<String> secs = new java.util.ArrayList<>(EconomyMarketService.DYNAMIC);
            secs.add(ShopService.WEEKEND);
            for (String sec : secs) {
                for (ShopService.Item it : plugin.shop().items(sec)) {
                    if (it.material() != m || it.special() != null || it.amount() <= 0) continue;
                    long price = plugin.investments() != null && EconomyMarketService.DYNAMIC.contains(sec)
                            ? plugin.investments().priceOf(it) : it.price();
                    best = Math.min(best, price / (double) it.amount());
                }
            }
        }
        loadRecipes();
        {
            buying.add(m);
            for (org.bukkit.inventory.Recipe r : recipes.getOrDefault(m, List.of())) {
                double sum = 0;
                boolean ok = false;
                for (org.bukkit.inventory.RecipeChoice ch : ingredients(r)) {
                    double cheapest = Double.POSITIVE_INFINITY;
                    for (Material x : materials(ch)) {
                        if (x.isAir() || buying.contains(x)) continue;
                        cheapest = Math.min(cheapest, buyCostOf(x));
                    }
                    sum += cheapest;
                    ok = true;
                }
                if (ok && sum < Double.POSITIVE_INFINITY) best = Math.min(best, sum / Math.max(1, r.getResult().getAmount()));
            }
            buying.remove(m);
        }
        buyCache.put(m, best);
        return best;
    }

    private static List<org.bukkit.inventory.RecipeChoice> ingredients(org.bukkit.inventory.Recipe r) {
        List<org.bukkit.inventory.RecipeChoice> in = new java.util.ArrayList<>();
        if (r instanceof org.bukkit.inventory.ShapedRecipe sr) {
            for (String row : sr.getShape())
                for (char c : row.toCharArray()) {
                    org.bukkit.inventory.RecipeChoice ch = sr.getChoiceMap().get(c);
                    if (ch != null) in.add(ch);
                }
        } else if (r instanceof org.bukkit.inventory.ShapelessRecipe sl) in.addAll(sl.getChoiceList());
        else if (r instanceof org.bukkit.inventory.CookingRecipe<?> cr) in.add(cr.getInputChoice());
        else if (r instanceof org.bukkit.inventory.StonecuttingRecipe st) in.add(st.getInputChoice());
        else if (r instanceof org.bukkit.inventory.SmithingTransformRecipe sm) {
            in.add(sm.getBase());
            in.add(sm.getAddition());
        }
        return in;
    }

    private static List<Material> materials(org.bukkit.inventory.RecipeChoice ch) {
        List<Material> mats = new java.util.ArrayList<>();
        if (ch instanceof org.bukkit.inventory.RecipeChoice.MaterialChoice mc) mats.addAll(mc.getChoices());
        else if (ch instanceof org.bukkit.inventory.RecipeChoice.ExactChoice ec) for (ItemStack i : ec.getChoices()) mats.add(i.getType());
        return mats;
    }

    /** Auszahlung für einen Stapel mit allen Faktoren, aber nie mehr als 90 % der Kaufkosten (kein Kaufen-Verkaufen-Gewinn). */
    public double payout(UUID id, ItemStack item, double factor) {
        double v = plainValue(item);
        if (v <= 0) return 0;
        double pay = v * multiplier(id) * factor;
        double cost = buyCost(item.getType());
        if (cost < Double.POSITIVE_INFINITY) pay = Math.min(pay, cost * 0.9 * item.getAmount());
        // Verzauberungen erst nach der Kaufpreis-Grenze: der Shop verkauft nur unverzauberte Items
        return pay * enchantFactor(item);
    }

    /**
     * Aufschlag für Verzauberungen (Bug-Meldung 14.12.2026: der Verkaufswert änderte sich durch Verzauberungen nicht):
     * +15 % je Verzauberungsstufe wie bei der Wert-Anzeige ({@link ItemValueService#value}), auch für verzauberte
     * Bücher; Flüche zählen nicht.
     */
    public static double enchantFactor(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 1.0;
        var meta = item.getItemMeta();
        int levels = 0;
        for (var e : meta.getEnchants().entrySet()) if (!e.getKey().isCursed()) levels += e.getValue();
        if (meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm) {
            for (var e : esm.getStoredEnchants().entrySet()) if (!e.getKey().isCursed()) levels += e.getValue();
        }
        return 1.0 + levels * 0.15;
    }

    /** Wert eines Stapels ohne Verkaufs-Stufe (mit Wochen-Meta, Haltbarkeit, Verzauberungen), 0 = nicht verkaufbar oder Sonder-Item. */
    public double stackValue(ItemStack item) {
        return plainValue(item) * enchantFactor(item);
    }

    /** Wie stackValue, aber ohne Verzauberungen. */
    private double plainValue(ItemStack item) {
        if (item == null || special(item)) return 0;
        double unit = pieceValue(item.getType());
        if (unit <= 0) return 0;
        if (plugin.weekly().isMeta(item.getType())) unit *= 1.25;
        short max = item.getType().getMaxDurability();
        if (max > 0 && item.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d && d.hasDamage())
            unit *= Math.max(0.05, 1.0 - d.getDamage() / (double) max);
        // Items aus dem Spawner bringen nur spawner.verkaufs-faktor (Luca 19.12.: Spawner geben zu viel Geld)
        return unit * item.getAmount() * de.kuby.kubyplugins.spawner.SpawnerService.dropFactor(item);
    }

    /** Verkaufswert eines Stücks (mit Wochen-Meta und Verkaufs-Stufe), 0 = nicht verkaufbar. */
    public long unitPrice(UUID id, ItemStack item) {
        if (item == null || item.getAmount() <= 0) return 0;
        return (long) Math.floor(payout(id, item, 1.0) / item.getAmount());
    }

    /** Verkaufswert eines ganzen Stapels mit Verkaufs-Stufe (für Anzeigen). */
    public long stackPrice(UUID id, ItemStack item) {
        return (long) Math.floor(payout(id, item, 1.0));
    }

    /** Verkauft alle verkaufbaren Items aus dem Hauptinventar. Gibt die Auszahlung zurück. */
    public synchronized long sellInventory(Player p) {
        ItemStack[] contents = p.getInventory().getStorageContents();
        // Ausrüstung bleibt liegen: seit alle Items einen Preis haben, verkaufte „Alles verkaufen“ sonst auch Schwert,
        // Spitzhacke, Rüstung, Totem und Tränke (Bug-Suche 14.12.2026). Im Verkaufs-Fenster geht weiter alles.
        ItemStack[] kept = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] != null && gear(contents[i])) {
                kept[i] = contents[i];
                contents[i] = null;
            }
        }
        long payout = sellArray(p, contents, 1.0);
        for (int i = 0; i < contents.length; i++) if (kept[i] != null) contents[i] = kept[i];
        p.getInventory().setStorageContents(contents);
        return payout;
    }

    /** Ausrüstung und Einzelstücke, die „Alles verkaufen“ nicht anfasst (Werkzeug, Waffen, Rüstung, Verzaubertes, Benanntes). */
    public static boolean gear(ItemStack item) {
        if (item.getType().getMaxDurability() > 0 || item.getType().getMaxStackSize() == 1) return true;
        if (!item.hasItemMeta()) return false;
        var meta = item.getItemMeta();
        return meta.hasEnchants() || meta.hasDisplayName()
                || meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm && esm.hasStoredEnchants();
    }

    /**
     * Verkauft den Inhalt eines Behälters (Sell-Axt) mit Wochen-Meta, Verkaufs-Stufe und dem Faktor der Axt.
     * Sonder-Items bleiben liegen. Gibt die Auszahlung zurück.
     */
    public synchronized long sellContainer(Player p, org.bukkit.inventory.Inventory inv, double factor) {
        ItemStack[] contents = inv.getContents();
        long payout = sellArray(p, contents, factor);
        if (payout > 0 || contents.length > 0) inv.setContents(contents);
        return payout;
    }

    /** Verkauft aus einem Feld alle Items mit Wert (setzt sie auf null), zahlt aus und bewegt die Börse. */
    public synchronized long sellArray(Player p, ItemStack[] contents, double factor) {
        double sum = 0;
        long items = 0;
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir()) continue;
            double v = payout(p.getUniqueId(), item, factor);
            if (v <= 0) continue;
            sum += v;
            items += item.getAmount();
            // Verkauf drückt den Kurs an der Börse und damit auch den Shop-Preis (Bug-Meldung 14.12.2026)
            if (plugin.trading() != null) plugin.trading().demandMaterial(item.getType(), item.getAmount(), -1);
            contents[i] = null;
        }
        if (items == 0) return 0;
        long payout = (long) Math.floor(sum);
        if (payout > 0) plugin.economy().deposit(p.getUniqueId(), payout);
        sold.merge(p.getUniqueId(), items, Long::sum);
        save();
        return payout;
    }

    /** Vorschau ohne Verkauf. */
    public long preview(UUID id, ItemStack[] contents) {
        double sum = 0;
        for (ItemStack it : contents) if (it != null) sum += payout(id, it, 1.0);
        return (long) Math.floor(sum);
    }

    /** Eigene Sonder-Items (eigenes Modell oder Plugin-Daten, z. B. Generatoren, Möbel, Kit-Items) und Behälter mit
     *  Inhalt werden nie zum Material-Preis verkauft (sonst wären sie oder ihr Inhalt verloren). */
    public static boolean special(ItemStack item) {
        if (!item.hasItemMeta()) return false;
        var meta = item.getItemMeta();
        if (meta.hasItemModel()) return true;
        for (org.bukkit.NamespacedKey k : meta.getPersistentDataContainer().getKeys()) {
            // die Wert-Anzeige (ItemValueService) und die Spawner-Markierung machen kein Sonder-Item
            if (!k.getKey().equals("item_value") && !k.getKey().equals(de.kuby.kubyplugins.spawner.SpawnerService.DROP_KEY)) return true;
        }
        if (meta instanceof org.bukkit.inventory.meta.BlockStateMeta bsm && bsm.hasBlockState()
                && bsm.getBlockState() instanceof org.bukkit.block.Container box && !box.getInventory().isEmpty()) return true;
        return meta instanceof org.bukkit.inventory.meta.BundleMeta bm && bm.hasItems();
    }

    public synchronized void save() {
        YamlConfiguration yml = new YamlConfiguration();
        levels.forEach((id, lvl) -> yml.set(id + ".level", lvl));
        sold.forEach((id, n) -> yml.set(id + ".verkauft", n));
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("sell.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
