package de.kuby.kubyskyblock;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyskyblock.command.SkyblockCommand;
import de.kuby.kubyskyblock.listener.SkyblockListener;
import de.kuby.kubyskyblock.service.IslandService;
import de.kuby.kubyskyblock.service.LootService;
import de.kuby.kubyskyblock.service.OneBlockService;
import de.kuby.kubyskyblock.service.ProgressService;
import de.kuby.kubyskyblock.listener.ProgressListener;
import de.kuby.kubyskyblock.command.SkyblockPlayerCommand;
import de.kuby.kubyskyblock.service.StreakService;
import de.kuby.kubyskyblock.service.TemplateService;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Skyblock-Modus: Inseln mit Mitgliedern, Upgrades, Level und Schutz (/insel), Vorlagen, Loot-Inseln, One-Block,
 * Multiplikator-Serie, Checkliste und Erfolge (/skyblock). Braucht KubyCore.
 */
public final class KubySkyblock extends JavaPlugin {

    private static KubySkyblock instance;
    private KubyPlugins core;
    private IslandService islands;
    private StreakService streaks;
    private TemplateService templates;
    private LootService loot;
    private OneBlockService oneblock;
    private ProgressService progress;
    private de.kuby.kubyskyblock.service.GeneratorService generators;
    private de.kuby.kubyskyblock.hud.SkyblockHud hud;
    private de.kuby.kubyskyblock.shop.SkyblockShop jewelShop;
    public de.kuby.kubyskyblock.shop.SkyblockShop jewelShop() { return jewelShop; }
    private SkyblockCommand command;
    private final Map<UUID, Location[]> corners = new HashMap<>();

    public static KubySkyblock get() { return instance; }
    public KubyPlugins core() { return core; }
    public IslandService islands() { return islands; }
    public StreakService streaks() { return streaks; }
    public TemplateService templates() { return templates; }
    public LootService loot() { return loot; }
    public OneBlockService oneblock() { return oneblock; }
    private de.kuby.kubyskyblock.service.SkyShopService shop;
    public de.kuby.kubyskyblock.service.SkyShopService shop() { return shop; }
    private de.kuby.kubyskyblock.service.BiomeIslandService biomes;
    private de.kuby.kubyskyblock.service.LimitService limits;
    private de.kuby.kubyskyblock.service.TopRewardService rewards;
    public de.kuby.kubyskyblock.service.BiomeIslandService biomes() { return biomes; }
    public de.kuby.kubyskyblock.service.LimitService limits() { return limits; }
    public de.kuby.kubyskyblock.service.TopRewardService rewards() { return rewards; }
    public ProgressService progress() { return progress; }
    public de.kuby.kubyskyblock.service.GeneratorService generators() { return generators; }

    private de.kuby.kubyskyblock.service.StageService stages;

    /** Nether- und End-Stufe (eigene Welten mit Stufen-Inseln). */
    public de.kuby.kubyskyblock.service.StageService stages() { return stages; }

    /** Skyblock-Welt oder eine der Stufen-Welten (Nether, End)? */
    public boolean isSkyblockWorld(org.bukkit.World w) {
        if (w == null || core == null) return false;
        // Wird bei sehr vielen Ereignissen gefragt (Blöcke, Wachstum, Bewegung): Name der Skyblock-Welt nur alle
        // 10 Sekunden aus der config lesen, nicht bei jedem Aufruf
        long now = System.currentTimeMillis();
        String sky = skyWorldName;
        if (sky == null || now - skyWorldAt > 10_000) {
            sky = core.modes().worldOf(ModeService.SKYBLOCK);
            skyWorldName = sky;
            skyWorldAt = now;
        }
        if (w.getName().equals(sky)) return true;
        return stages != null && stages.stageOf(w) != null;
    }

    private volatile String skyWorldName;
    private volatile long skyWorldAt;
    public SkyblockCommand command() { return command; }

    /** Ecken, die ein Admin mit dem Werkzeug markiert hat. */
    public Location[] templateCorners(UUID id) {
        Location[] c = corners.get(id);
        return (c == null || c[0] == null || c[1] == null) ? null : c;
    }

    public void setCorner(UUID id, int which, Location l) {
        corners.computeIfAbsent(id, k -> new Location[2])[which - 1] = l;
    }

    @Override
    public void onEnable() {
        if (!(getServer().getPluginManager().getPlugin("KubyCore") instanceof KubyPlugins c)) {
            getLogger().severe("KubyCore fehlt oder ist nicht geladen. KubySkyblock wird deaktiviert.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        instance = this;
        core = c;
        de.kuby.kubyskyblock.gui.SkyScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.ItemListScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.IslandScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.GeneratorScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.OneBlockScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.SkyShopScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.command.ComboCommand.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.IslandExtraScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubyskyblock.gui.StageScreen.samples(core::registerSelfTestCanvas);
        saveDefaultConfig();
        // Upgrades mit 20 Level: alte Standard-Werte der config ersetzen, bevor Inseln und One-Block ihre Stände laden
        de.kuby.kubyskyblock.service.UpgradeLevels.updateConfig(this);
        islands = new IslandService(this, core);
        biomes = new de.kuby.kubyskyblock.service.BiomeIslandService(this, core);
        limits = new de.kuby.kubyskyblock.service.LimitService(this);
        rewards = new de.kuby.kubyskyblock.service.TopRewardService(this, core);
        streaks = new StreakService(this, core);
        // Belastungstest: Glücksfunde für alle Spieler in Skyblock
        core.registerTestEvent("Skyblock: Glücksfunde", () -> {
            for (org.bukkit.entity.Player p : getServer().getOnlinePlayers()) {
                if (!de.kuby.kubyplugins.service.ModeService.SKYBLOCK.equals(core.modes().modeOf(p.getUniqueId()))) continue;
                StreakService.Tier[] ts = StreakService.Tier.values();
                streaks.find(p, null, ts[java.util.concurrent.ThreadLocalRandom.current().nextInt(ts.length)]);
            }
        });
        templates = new TemplateService(this);
        loot = new LootService(this, core);
        oneblock = new OneBlockService(this, core);
        progress = new ProgressService(this, core);
        generators = new de.kuby.kubyskyblock.service.GeneratorService(this, core);
        // Inselpunkte für Upgrades und Generatoren (einmalig nachtragen, config-stand 8)
        if (getConfig().getInt("config-stand", 0) < 8) {
            int n = islands.migrateBonus();
            getConfig().set("config-stand", 8);
            saveConfig();
            if (n > 0) getLogger().info("Inselpunkte: Upgrades und Generatoren bei " + n + " Inseln nachgetragen.");
        }
        // Generatoren laufen nur noch in der UI: alte Guide-Zeilen im Kern ersetzen (einmalig, config-stand 9)
        if (getConfig().getInt("config-stand", 0) < 9) {
            String base = "guide.modi.skyblock.pages.generatoren.";
            boolean changed = false;
            for (String[] r : new String[][]{{"lines", "> Aufstellen auf der Insel, Rechtsklick öffnet ihn", "> Laufen sofort im Menü, kein Block auf der Insel"},
                    {"lines-en", "> Place them on your island, right click opens them", "> They run right away in the menu, no block needed"}}) {
                java.util.List<String> l = new java.util.ArrayList<>(core.getConfig().getStringList(base + r[0]));
                int k = l.indexOf(r[1]);
                if (k >= 0) {
                    l.set(k, r[2]);
                    core.getConfig().set(base + r[0], l);
                    changed = true;
                }
            }
            if (changed) core.saveConfig();
            getConfig().set("config-stand", 9);
            saveConfig();
        }
        // Combo bis x100 in 2-Stunden-Runden (Wunsch des Besitzers): alte Standardwerte ersetzen (einmalig, config-stand 10)
        if (getConfig().getInt("config-stand", 0) < 10) {
            String cb = "belohnungen.combo.";
            if (getConfig().getDouble(cb + "max", 10.0) == 10.0) getConfig().set(cb + "max", 100.0);
            if (getConfig().getDouble(cb + "max-prime", 15.0) == 15.0) getConfig().set(cb + "max-prime", 100.0);
            if (!getConfig().contains(cb + "fenster-stunden")) getConfig().set(cb + "fenster-stunden", 2);
            if (getConfig().getDouble("belohnungen.gluecksfund.combo-plus", 0.002) == 0.002) getConfig().set("belohnungen.gluecksfund.combo-plus", 0.0005);
            getConfig().set("config-stand", 10);
            saveConfig();
        }
        // Shop aufgefüllt (v2.07, Beta): neue Items und Bereich Deko in bestehende Configs übernehmen, ohne geänderte
        // Preise anzufassen (einmalig, config-stand 11)
        if (getConfig().getInt("config-stand", 0) < 11) {
            int n = de.kuby.kubyskyblock.service.SkyShopService.mergeDefaults(getConfig());
            getConfig().set("config-stand", 11);
            saveConfig();
            if (n > 0) getLogger().info("Skyblock-Shop: " + n + " neue Angebote übernommen.");
        }
        stages = new de.kuby.kubyskyblock.service.StageService(this, core);
        shop = new de.kuby.kubyskyblock.service.SkyShopService(this, core);
        core.registerShop(ModeService.SKYBLOCK, new KubyPlugins.ShopHook() {
            @Override
            public void open(org.bukkit.entity.Player p) {
                de.kuby.kubyskyblock.gui.SkyShopScreen.open(p);
            }

            @Override
            public long sellAll(org.bukkit.entity.Player p) {
                return shop.sellAll(p);
            }
        });
        command = new SkyblockCommand(this);

        core.modes().onEnter(ModeService.SKYBLOCK, p -> islands.ensureIsland(p));
        // Werte für Skyblock-Quests (stat:...) und Erfolge
        core.registerStat("island_level", id -> {
            var i = islands.islandOf(id);
            return i == null ? 0L : islands.levelOf(i);
        });
        core.registerStat("island_points", id -> {
            var i = islands.islandOf(id);
            return i == null ? 0L : i.points;
        });
        core.registerStat("island_members", id -> {
            var i = islands.islandOf(id);
            return i == null ? 0L : (long) i.everyone().size();
        });
        core.registerStat("generators", id -> {
            var i = islands.islandOf(id);
            return i == null || generators == null ? 0L : (long) generators.count(i.slot);
        });
        core.registerStat("island_rank", id -> (long) islands.rank(islands.islandOf(id)));
        core.registerStat("island_stage", id -> {
            var i = islands.islandOf(id);
            return i == null ? 0L : (long) i.stage;
        });
        core.registerStat("generator_slots", id -> {
            var i = islands.islandOf(id);
            return i == null || generators == null ? 0L : (long) generators.totalSlots(i);
        });
        // Texte fürs Scoreboard (schnell: nur Nachschlagen in Maps)
        core.registerText("sb_boost", id -> {
            var i = islands.islandOf(id);
            double[] b = i == null || generators == null ? null : generators.boost(i.slot);
            return b == null ? "" : "x" + de.kuby.kubyskyblock.service.GeneratorService.fmt(b[0]) + " "
                    + de.kuby.kubyplugins.service.KitService.format((long) b[1] - System.currentTimeMillis());
        });
        core.registerText("sb_oneblock", id -> {
            if (oneblock == null) return "";
            var t = oneblock.team(id);
            if (t == null) return "";
            var pf = oneblock.claimOf(t);
            return (pf == null ? "Stufe " : "#" + (pf.index + 1) + " · Stufe ") + oneblock.progress(t).total();
        });
        core.registerKpSub("skyblock", command);
        editorCategory();
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.GRASS_BLOCK, "Insel",
                "Zuhause, Mitglieder, Upgrades und Level", de.kuby.kubyskyblock.gui.IslandScreen::open));
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.GOLD_INGOT, "Top-Inseln",
                "Die besten Inseln nach Level", de.kuby.kubyskyblock.gui.IslandScreen::top));
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.OAK_SIGN, "Besuchen",
                "Offene Inseln anderer Spieler und Biom-Inseln", de.kuby.kubyskyblock.gui.IslandExtraScreen::visit));
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.BOOK, "Checkliste",
                "Alle Items sammeln, Erfolge und Meilensteine", pl -> new de.kuby.kubyskyblock.gui.ItemListScreen(core).open(pl)));
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.BLAST_FURNACE, "Generatoren",
                "Geld, XP und Items von selbst: kaufen, läuft sofort, einsammeln", de.kuby.kubyskyblock.gui.GeneratorScreen::island));
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.CRYING_OBSIDIAN, "Stufen",
                "Nether- und End-Stufe: eigene Inseln, neue Generatoren", de.kuby.kubyskyblock.gui.StageScreen::open));
        core.registerMainEntry(ModeService.SKYBLOCK, new KubyPlugins.MainEntry(org.bukkit.Material.GRASS_BLOCK, "One-Block",
                "Block fürs Team beanspruchen, Block-XP sammeln, Glück, Tempo und Bonus verbessern", de.kuby.kubyskyblock.gui.OneBlockScreen::open));
        getServer().getPluginManager().registerEvents(new SkyblockListener(this, core), this);
        getServer().getPluginManager().registerEvents(new ProgressListener(this, core), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyskyblock.listener.IslandListener(this, core), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyskyblock.gui.LootEditMenu.Events(), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyskyblock.listener.GeneratorListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyskyblock.listener.LimitListener(this, core), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyskyblock.listener.StageListener(this, core), this);
        // Insel-Leiste oben (wie in Survival, eigene Rahmen und Elemente; Einstellungen in /bossbar)
        hud = new de.kuby.kubyskyblock.hud.SkyblockHud(this, core);
        getServer().getPluginManager().registerEvents(hud, this);
        jewelShop = new de.kuby.kubyskyblock.shop.SkyblockShop(core);
        getServer().getPluginManager().registerEvents(jewelShop, this);
        core.registerJewelShop(ModeService.SKYBLOCK, new KubyPlugins.JewelShopHook() {
            @Override
            public boolean open(org.bukkit.entity.Player p, String sub) {
                return jewelShop.open(p, sub);
            }

            @Override
            public boolean gift(org.bukkit.entity.Player p, org.bukkit.entity.Player target) {
                return jewelShop.gift(p, target);
            }
        });
        jewelShop.samples("Skyblock-Juwelenshop", de.kuby.kubyskyblock.shop.SkyblockShop.PAGES, core::registerSelfTestCanvas);
        core.registerSelfTestCheck("Skyblock-Juwelenshop Ebenen", () -> jewelShop.checkLayers(de.kuby.kubyskyblock.shop.SkyblockShop.PAGES));
        if (getCommand("skyblock") != null) getCommand("skyblock").setExecutor(new SkyblockPlayerCommand(core));
        var combo = getCommand("combo");
        if (combo != null) combo.setExecutor(new de.kuby.kubyskyblock.command.ComboCommand(this, core));
        var obc = getCommand("oneblock");
        if (obc != null) {
            var oc = new de.kuby.kubyskyblock.command.OneBlockCommand(this, core);
            obc.setExecutor(oc);
            obc.setTabCompleter(oc);
        }
        var insel = getCommand("insel");
        if (insel != null) {
            var ic = new de.kuby.kubyskyblock.command.IslandCommand(this, core);
            insel.setExecutor(ic);
            insel.setTabCompleter(ic);
        }
        getServer().getScheduler().runTaskTimer(this, islands::saveIfDirty, 6000L, 6000L);
        // vor jedem Backup mitspeichern
        core.registerSaver(() -> {
            if (streaks != null) streaks.save();
            if (islands != null) islands.save();
            if (biomes != null) biomes.save();
            if (rewards != null) rewards.save();
            if (loot != null) loot.save();
            if (progress != null) progress.save();
            if (generators != null) generators.save();
            if (oneblock != null) oneblock.save();
        });
        // Checkliste und Serien auch zwischendurch sichern (vorher nur beim Abschalten, bei einem Absturz war alles weg)
        getServer().getScheduler().runTaskTimer(this, () -> {
            if (progress != null) progress.save();
            if (streaks != null) streaks.save();
        }, 6600L, 6000L);
        // Preise der Top-Inseln alle 5 Minuten prüfen, Biom-Inseln stündlich (inaktive freigeben)
        getServer().getScheduler().runTaskTimer(this, rewards::tick, 1200L, 6000L);
        getServer().getScheduler().runTaskTimer(this, biomes::tick, 2400L, 72_000L);
        getLogger().info("KubySkyblock aktiv.");
    }

    @Override
    public void onDisable() {
        if (hud != null) hud.shutdown();
        if (streaks != null) streaks.save();
        if (islands != null) islands.save();
        if (biomes != null) biomes.save();
        if (rewards != null) rewards.save();
        if (loot != null) loot.save();
        if (progress != null) progress.save();
        if (generators != null) {
            generators.save();
        }
        if (oneblock != null) {
            oneblock.removeHolograms();
            oneblock.save();
        }
        de.kuby.kubyskyblock.service.DataFiles.shutdown();
    }

    /** /kp editor → Skyblock: Aufbau-Werkzeuge und Loot-Tabellen. Große Eingriffe brauchen einen zweiten Klick. */
    private void editorCategory() {
        de.kuby.kubyplugins.editor.EditorService ed = core.editor();
        if (ed == null) return;
        ed.registerCategory(new de.kuby.kubyplugins.editor.EditorService.Category("skyblock", "Skyblock",
                "Einrichten, One-Blocks, Biom- und Loot-Inseln, Insel-Vorlagen, Loot", org.bukkit.Material.GRASS_BLOCK, () -> {
            java.util.List<de.kuby.kubyplugins.editor.EditorService.Tool> out = new java.util.ArrayList<>();
            out.add(new de.kuby.kubyplugins.editor.EditorService.Tool("einrichten", "Alles einrichten",
                    "Welt, Spawn-Insel, Spawn, One-Blocks und Loot-Inseln auf einmal", org.bukkit.Material.BEACON, true,
                    p -> p.performCommand("kp skyblock einrichten")));
            out.add(new de.kuby.kubyplugins.editor.EditorService.Tool("oneblock", "One-Block-Plattformen aufbauen",
                    "Baut die One-Block-Plattformen in dieser Welt", org.bukkit.Material.DIRT, true,
                    p -> p.performCommand("kp skyblock oneblock setup")));
            out.add(new de.kuby.kubyplugins.editor.EditorService.Tool("biome", "Biom-Inseln bauen",
                    "Baut die Biom-Inseln aus der Config (eine je Tick)", org.bukkit.Material.OAK_SAPLING, true,
                    p -> p.performCommand("kp skyblock biominseln")));
            out.add(new de.kuby.kubyplugins.editor.EditorService.Tool("loot", "10 Loot-Inseln erzeugen",
                    "Neue Loot-Inseln in dieser Welt", org.bukkit.Material.CHEST_MINECART, true,
                    p -> p.performCommand("kp skyblock loot generate 10")));
            out.add(de.kuby.kubyplugins.editor.EditorService.Tool.give("werkzeug", "Vorlagen-Werkzeug",
                    "Ecken markieren, dann /kp skyblock template save <id>", org.bukkit.Material.STICK,
                    p -> p.performCommand("kp skyblock tool")));
            out.add(de.kuby.kubyplugins.editor.EditorService.Tool.of("vorlagen", "Insel-Vorlagen anzeigen",
                    "Alle Vorlagen im Chat", org.bukkit.Material.MAP, p -> p.performCommand("kp skyblock template list")));
            for (String tier : loot().tiers()) {
                out.add(de.kuby.kubyplugins.editor.EditorService.Tool.open("loot-" + tier, "Loot bearbeiten: " + tier,
                        "Inhalt der Loot-Kisten dieser Stufe", org.bukkit.Material.BARREL,
                        p -> p.performCommand("kp skyblock loot edit " + tier)));
            }
            return out;
        }));
    }
}
