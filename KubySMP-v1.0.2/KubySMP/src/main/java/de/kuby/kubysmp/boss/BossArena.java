package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.structure.Structure;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Boss-Arena (Luca 20.12.2026): eigene leere Welt „&lt;smp-welt&gt;_boss“ (zählt damit zum SMP), darin die Arena aus
 * Gumbos Herobrine-Map. Die Arena-Datei liegt NICHT im Repo (fremdes Bauwerk, Repo ist öffentlich): sie kommt von Hand
 * nach {@code plugins/KubySMP/boss/herobrine_arena.nbt} und wird beim ersten Kampf (oder mit /boss arena) gesetzt.
 * Mitte der Arena ist (0, BODEN, 0), Boden-Oberkante y 17, Decke (Barrieren) y 78, Radius etwa 52.
 */
public final class BossArena {

    /** Stehhöhe auf dem Arena-Boden */
    public static final int BODEN = 18;
    public static final int RADIUS = 50;
    /** Strukturgröße 113 × 76 × 113 ab (-56, 5, -56) */
    private static final int OX = -56, OY = 5, OZ = -56;

    private final KubyPlugins core;
    private final de.kuby.kubysmp.waffen.Waffen waffen;
    private final JavaPlugin plugin;
    private final File ordner, stateFile;
    private final Map<UUID, Location> rueck = new HashMap<>();
    private Herobrine kampf;
    private BossKit kit;
    private HeroItems hero;
    private final java.util.Map<UUID, List<org.bukkit.inventory.ItemStack>> nachher = new java.util.HashMap<>();
    private long letzterKampf;
    private final BossStats stats;
    private final Versammlung versammlung;
    /** Schwierigkeit des laufenden (oder letzten) Kampfes */
    private Schwierigkeit stufe = Schwierigkeit.MITTEL;

    public BossArena(KubyPlugins core, JavaPlugin plugin, de.kuby.kubysmp.waffen.Waffen waffen) {
        this.core = core;
        this.waffen = waffen;
        this.plugin = plugin;
        this.ordner = new File(plugin.getDataFolder(), "boss");
        this.stateFile = new File(ordner, "zustand.yml");
        ordner.mkdirs();
        // existiert die Welt schon, gleich laden (wer darin ausgeloggt hat, landet sonst in der Standardwelt)
        if (new File(Bukkit.getWorldContainer(), weltName()).isDirectory()) welt();
        kit = new BossKit(this);
        hero = new HeroItems(plugin, stateFile);
        stats = new BossStats(ordner);
        versammlung = new Versammlung(this);
    }

    public BossStats stats() {
        return stats;
    }

    public Versammlung versammlung() {
        return versammlung;
    }

    public Schwierigkeit stufe() {
        return stufe;
    }

    public HeroItems hero() {
        return hero;
    }

    public BossKit kit() {
        return kit;
    }

    public KubyPlugins core() {
        return core;
    }

    public JavaPlugin plugin() {
        return plugin;
    }

    public String weltName() {
        return core.modes().worldOf(ModeService.SMP) + "_boss";
    }

    public boolean istArena(World w) {
        return w != null && w.getName().equals(weltName());
    }

    public World welt() {
        World w = Bukkit.getWorld(weltName());
        if (w == null) {
            w = new WorldCreator(weltName()).generator(new LeereWelt()).environment(World.Environment.NORMAL)
                    .generateStructures(false).createWorld();
            if (w == null) return null;
        }
        w.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        w.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        w.setGameRule(GameRule.KEEP_INVENTORY, true);      // Tod in der Arena: Items bleiben (Rückweg wäre sonst weg)
        w.setGameRule(GameRule.MOB_GRIEFING, false);
        w.setGameRule(GameRule.DO_FIRE_TICK, false);
        w.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
        w.setTime(1000);
        w.setStorm(true);
        w.setWeatherDuration(Integer.MAX_VALUE / 2);
        w.setAutoSave(true);
        return w;
    }

    public File arenaDatei() {
        return new File(ordner, "herobrine_arena.nbt");
    }

    /** Gumbos Glaskuppel am Himmel (eigene Datei, wie die Arena nicht im öffentlichen Repo). */
    public File himmelDatei() {
        return new File(ordner, "herobrine_himmel.nbt");
    }

    public boolean himmelGesetzt() {
        return YamlConfiguration.loadConfiguration(stateFile).getBoolean("himmel-gesetzt", false);
    }

    /** Glaskuppel setzen (x/z ±200, y 128–224). Fehlt die Datei, bleibt der Himmel leer. */
    public void himmelSetzen() {
        File f = himmelDatei();
        World w = welt();
        if (!f.isFile() || w == null) return;
        try {
            Structure s = Bukkit.getStructureManager().loadStructure(f);
            s.place(new Location(w, -200, 128, -200), false, StructureRotation.NONE, Mirror.NONE, 0, 1f, new Random());
        } catch (IOException e) {
            plugin.getLogger().warning("[Boss] Himmel-Datei unlesbar: " + e.getMessage());
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        y.set("himmel-gesetzt", true);
        try {
            y.save(stateFile);
        } catch (IOException ignored) {
        }
        plugin.getLogger().info("[Boss] Glaskuppel gesetzt");
    }

    /** Reste alter Kämpfe (Herobrine-Körper, Helfer) aus der Arena entfernen, bevor ein neuer Kampf beginnt. */
    public void aufraeumen(World w) {
        for (int cx = -4; cx <= 3; cx++) for (int cz = -4; cz <= 3; cz++) w.getChunkAt(cx, cz).load(true);
        for (org.bukkit.entity.Entity e : w.getEntities())
            if (!(e instanceof Player) && (kampf == null || !kampf.laeuft() || (!kampf.istKoerper(e) && !kampf.istHelfer(e)))) e.remove();
    }

    public boolean arenaGesetzt() {
        return YamlConfiguration.loadConfiguration(stateFile).getBoolean("arena-gesetzt", false);
    }

    /** Arena aus der Datei setzen. Null = ok, sonst Fehlertext. */
    public String arenaSetzen() {
        File f = arenaDatei();
        if (!f.isFile()) return "Arena-Datei fehlt: plugins/KubySMP/boss/herobrine_arena.nbt";
        World w = welt();
        if (w == null) return "Boss-Welt konnte nicht erstellt werden.";
        for (int cx = -4; cx <= 3; cx++) for (int cz = -4; cz <= 3; cz++) w.getChunkAt(cx, cz).load(true);
        try {
            Structure s = Bukkit.getStructureManager().loadStructure(f);
            s.place(new Location(w, OX, OY, OZ), false, StructureRotation.NONE, Mirror.NONE, 0, 1f, new Random());
        } catch (IOException e) {
            return "Arena-Datei unlesbar: " + e.getMessage();
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        y.set("arena-gesetzt", true);
        try {
            y.save(stateFile);
        } catch (IOException ignored) {
        }
        plugin.getLogger().info("[Boss] Herobrine-Arena gesetzt in " + w.getName());
        return null;
    }

    /**
     * Biom der Arena setzen und an die Spieler schicken: Wirrwald (blau, normal) oder Karmesinwald (rot, Blut-Herobrine).
     * Das Biom färbt Nebel und Himmel, wie in Gumbos Map.
     */
    public void biom(org.bukkit.block.Biome b) {
        World w = welt();
        if (w == null) return;
        if (w.getBiome(0, BODEN, 0).equals(b)) return;
        for (int x = OX; x < OX + 113; x += 4)
            for (int z = OZ; z < OZ + 113; z += 4)
                for (int y = 0; y < 96; y += 4) w.setBiome(x, y, z, b);
        for (int cx = -4; cx <= 3; cx++) for (int cz = -4; cz <= 3; cz++) w.refreshChunk(cx, cz);
    }

    public Location mitte() {
        World w = welt();
        return w == null ? null : new Location(w, 0.5, BODEN, 0.5);
    }

    /** Einstiegspunkte im Kreis (Radius 24), Blick zur Mitte. */
    public Location einstieg(int i, int n) {
        double a = Math.PI * 2 * i / Math.max(1, n) + Math.PI / 2;
        Location l = new Location(welt(), Math.cos(a) * 24 + 0.5, BODEN, Math.sin(a) * 24 + 0.5);
        l.setDirection(new org.bukkit.util.Vector(-Math.cos(a), 0, -Math.sin(a)));
        return l;
    }

    // ---------- Kampf ----------

    public Herobrine kampf() {
        return kampf != null && kampf.laeuft() ? kampf : null;
    }

    public long letzterKampf() {
        return letzterKampf;
    }

    /** Startet den Kampf (Mittel) mit diesen Spielern. Null = ok, sonst Fehlertext. */
    public String starte(List<Player> spieler) {
        return starte(spieler, Schwierigkeit.MITTEL);
    }

    /** Startet den Kampf auf einer Schwierigkeit (Boss-Menü, Luca 20.12.2026). Null = ok, sonst Fehlertext. */
    public String starte(List<Player> spieler, Schwierigkeit d) {
        if (kampf() != null) return "Herobrine kämpft gerade schon gegen andere Spieler.";
        if (spieler.isEmpty()) return "Niemand da, der kämpfen könnte.";
        if (!arenaGesetzt()) {
            String err = arenaSetzen();
            if (err != null) return err;
        }
        World w = welt();
        if (w == null) return "Boss-Welt fehlt.";
        letzterKampf = System.currentTimeMillis();
        stufe = d == null ? Schwierigkeit.MITTEL : d;
        // Unmöglich: keine natürliche Regeneration (Luca 20.12.2026)
        w.setGameRule(GameRule.NATURAL_REGENERATION, !stufe.unmoeglich());
        // wie in Gumbos Map: Seelensandtal (blauer Nebel), Tag, Regen und die Glaskuppel am Himmel
        biom(org.bukkit.block.Biome.SOUL_SAND_VALLEY);
        if (!himmelGesetzt()) himmelSetzen();
        aufraeumen(w);
        List<Player> rein = new ArrayList<>(spieler);
        int drin = 0;
        for (int i = 0; i < rein.size(); i++) {
            Player p = rein.get(i);
            Location alt = p.getLocation().clone();
            boolean schonDa = istArena(p.getWorld());
            Location ziel = einstieg(i, rein.size()).add(0, 34, 0);   // von hoch oben mit Sanftem Fall hinein (Luca)
            if (!schonDa && !teleport(p, ziel)) {
                p.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<red>Herobrine konnte dich nicht holen (Teleport blockiert)."));
                plugin.getLogger().warning("[Boss] Teleport in die Arena fehlgeschlagen: " + p.getName());
                continue;
            }
            if (!schonDa) rueck.put(p.getUniqueId(), alt);
            p.setFallDistance(0);
            p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING, 20 * 20, 0, true, false, true));
            kit.ausruesten(p);
            ankunft(p);
            drin++;
        }
        if (drin == 0) return "Niemand konnte in die Arena gebracht werden.";
        stats.versuch(teilnehmer(), "herobrine");
        kampf = new Herobrine(this, stufe);
        kampf.start();
        return null;
    }

    public void stoppe() {
        if (kampf != null) kampf.abbrechen("Der Kampf wurde beendet.");
        kampf = null;
        World w = Bukkit.getWorld(weltName());
        if (w != null) w.setGameRule(GameRule.NATURAL_REGENERATION, true);
    }

    /** Spieler aus der Arena zurück an seinen alten Ort (oder den SMP-Spawn). */
    public void zurueck(Player p) {
        zurueck(p, false);
    }

    /** Zurück an den alten Ort, eigene Sachen zurück (Beute nur nach einem Sieg). */
    public void zurueck(Player p, boolean behalteBeute) {
        kit.zurueck(p, behalteBeute);
        List<org.bukkit.inventory.ItemStack> extra = nachher.remove(p.getUniqueId());
        if (extra != null && !extra.isEmpty()) core.abholbox().give(p, extra.toArray(new org.bukkit.inventory.ItemStack[0]));
        Location l = rueck.remove(p.getUniqueId());
        if (l == null || l.getWorld() == null) l = core.modes().spawnOf(ModeService.SMP);
        if (l != null) teleport(p, l);
    }

    /**
     * Teleport in eine andere Welt: Paper bricht ihn still ab, wenn auf dem Spieler etwas reitet (Hut, Team-Marker,
     * Admin-Schild) oder er selbst reitet. Darum vorher absetzen (die Dienste setzen ihre Anzeige danach wieder auf).
     */
    public boolean teleport(Player p, Location l) {
        if (p.isInsideVehicle()) p.leaveVehicle();
        de.kuby.kubyplugins.util.Teleports.free(p);
        for (org.bukkit.entity.Entity e : new ArrayList<>(p.getPassengers())) p.removePassenger(e);
        boolean ok = p.teleport(l, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
        return ok && p.getWorld().equals(l.getWorld());
    }

    /** Ominöse Prüfungs-Partikel um den Spieler (wie beim ominösen Trial Spawner), beim Ritual und bei der Ankunft. */
    public static void ominoes(Player p) {
        Location l = p.getLocation();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            l.getWorld().spawnParticle(org.bukkit.Particle.TRIAL_SPAWNER_DETECTION_OMINOUS,
                    l.clone().add(Math.cos(a) * 1.2, 0.1 + (i % 3) * 0.6, Math.sin(a) * 1.2), 1, 0.05, 0.1, 0.05, 0, null, true);
        }
    }

    private void ankunft(Player p) {
        new org.bukkit.scheduler.BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (!p.isOnline() || !istArena(p.getWorld()) || i++ > 160 || (i > 20 && p.isOnGround())) { cancel(); return; }
                ominoes(p);
                if (i == 1) p.getWorld().spawnParticle(org.bukkit.Particle.TRIAL_SPAWNER_DETECTION_OMINOUS, p.getLocation(), 80, 1.5, 0.3, 1.5, 0.02, null, true);
            }
        }.runTaskTimer(plugin, 2L, 2L);
    }

    public Location rueckOrt(UUID id) {
        Location l = rueck.get(id);
        return l != null && l.getWorld() != null ? l : core.modes().spawnOf(ModeService.SMP);
    }

    public void vergiss(UUID id) {
        rueck.remove(id);
    }

    public List<Player> teilnehmer() {
        World w = Bukkit.getWorld(weltName());
        List<Player> out = new ArrayList<>();
        if (w == null) return out;
        for (Player p : w.getPlayers())
            if (!p.isDead() && p.getGameMode() != org.bukkit.GameMode.SPECTATOR) out.add(p);
        return out;
    }

    /** Wer Herobrine schon besiegt hat (der Stalker lässt ihn dann in Ruhe). */
    public boolean hatBesiegt(UUID id) {
        return YamlConfiguration.loadConfiguration(stateFile).getStringList("besiegt").contains(id.toString());
    }

    public void besiegt(List<Player> spieler) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        List<String> l = new ArrayList<>(y.getStringList("besiegt"));
        for (Player p : spieler) if (!l.contains(p.getUniqueId().toString())) l.add(p.getUniqueId().toString());
        y.set("besiegt", l);
        try {
            y.save(stateFile);
        } catch (IOException ignored) {
        }
    }

    /**
     * Admin-Reset (Luca 21.12.2026: „Status vom Boss-System zurücksetzen, damit der Götterhammer wieder für den nächsten
     * Spieler verfügbar ist, und allgemein Stats und Fortschritt“). Einmalige Beute: hammer, enderschwert. Listen je
     * Spieler: besiegt (Altar-Freigabe, Stalker), streitkolben; id null = alle. Gibt eine kurze Meldung zurück.
     */
    public String zuruecksetzen(String was, UUID id) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        String out;
        switch (was) {
            case "hammer" -> {
                y.set("erster-sieg", null);
                y.set("erster-sieger", null);
                out = "Götterhammer ist wieder Beute beim nächsten Sieg";
            }
            case "enderschwert" -> {
                y.set("enderschwert", null);
                y.set("enderschwert-sieger", null);
                out = "Enderschwert ist wieder Beute beim nächsten Rage-Sieg";
            }
            case "besiegt", "streitkolben" -> {
                if (id == null) y.set(was, null);
                else {
                    List<String> l = new ArrayList<>(y.getStringList(was));
                    l.remove(id.toString());
                    y.set(was, l);
                }
                out = (was.equals("besiegt") ? "Altar-Freigabe" : "Streitkolben-Sperre") + " gelöscht";
            }
            default -> {
                return null;
            }
        }
        try {
            y.save(stateFile);
        } catch (IOException ex) {
            return "Fehler beim Speichern: " + ex.getMessage();
        }
        return out;
    }

    /** Hat der Spieler schon einmal Herobrines Streitkolben bekommen? Jeder nur einmal (Luca 21.12.2026). */
    public boolean hatStreitkolben(UUID id) {
        return YamlConfiguration.loadConfiguration(stateFile).getStringList("streitkolben").contains(id.toString());
    }

    private void streitkolbenVermerken(UUID id) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        List<String> l = new ArrayList<>(y.getStringList("streitkolben"));
        if (!l.contains(id.toString())) l.add(id.toString());
        y.set("streitkolben", l);
        try {
            y.save(stateFile);
        } catch (IOException ignored) {
        }
    }

    /**
     * Enderschwert (Luca 21.12.2026): der letzte Treffer beim allerersten Sieg über Herobrine Rage bekommt es (legendäre
     * Waffe, gibt es nur einmal). Kommt nach der Rückgabe der eigenen Sachen.
     */
    public void enderschwert(Player killer) {
        if (killer == null) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        if (y.getBoolean("enderschwert", false)) return;
        y.set("enderschwert", true);
        y.set("enderschwert-sieger", killer.getUniqueId().toString());
        try {
            y.save(stateFile);
        } catch (IOException ignored) {
        }
        nachher.computeIfAbsent(killer.getUniqueId(), k -> new ArrayList<>()).add(waffen.create(de.kuby.kubysmp.waffen.Waffen.Typ.ENDERSCHWERT));
        Bukkit.broadcast(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <white>"
                + killer.getName() + " <gray>hat Herobrine Rage den letzten Treffer gegeben und erhält das <gradient:#E0B8FF:#B04DFF><b>Enderschwert</b></gradient>!"));
    }

    /** Wurde der Götterhammer schon gewonnen? Danach ist die Beute Herobrines Streitkolben. */
    public boolean hammerVergeben() {
        return YamlConfiguration.loadConfiguration(stateFile).getBoolean("erster-sieg", false);
    }

    /** Beute für den Helden (letzter Treffer in Phase 1): Götterhammer, solange keiner ihn gewonnen hat. */
    public org.bukkit.inventory.ItemStack beute(boolean hammer) {
        return kit.alsBeute(hammer ? waffen.create(de.kuby.kubysmp.waffen.Waffen.Typ.HAMMER) : streitkolben());
    }

    /**
     * Sieg (Luca 20.12.2026): Wer die Beute am Ende trägt, behält sie (liegt sie am Boden, bekommt sie der letzte
     * Treffer). Beim Götterhammer wird der Sieg vermerkt und angesagt. Erster Sieg 250.000 Coins und 10.000 XP, danach 10.000 / 1.000.
     */
    public void belohne(List<Player> spieler, Player killer, boolean hammer) {
        net.kyori.adventure.text.minimessage.MiniMessage mm = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();
        Player halter = null;
        for (Player p : spieler) for (org.bukkit.inventory.ItemStack it : p.getInventory().getContents())
            if (kit.istBeute(it)) halter = p;
        // Streitkolben: jeder nur einmal (Luca 21.12.2026). Hat der Träger schon einen, zerfällt dieser zu Asche.
        if (halter != null && !hammer && hatStreitkolben(halter.getUniqueId())) {
            for (org.bukkit.inventory.ItemStack it : halter.getInventory().getContents())
                if (kit.istBeute(it)) it.setAmount(0);
            halter.sendMessage(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>Du hast schon einen <#E01E2E>Streitkolben</#E01E2E>, dieser zerfällt zu Asche."));
            halter = null;
        }
        if (halter == null && killer != null && (hammer || !hatStreitkolben(killer.getUniqueId()))) {
            halter = killer;
            killer.getInventory().addItem(beute(hammer));
        }
        if (halter != null && !hammer) streitkolbenVermerken(halter.getUniqueId());
        if (halter != null) {
            if (hammer) {
                YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
                y.set("erster-sieg", true);
                y.set("erster-sieger", halter.getUniqueId().toString());
                try {
                    y.save(stateFile);
                } catch (IOException ignored) {
                }
            }
            Bukkit.broadcast(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <white>" + halter.getName() + " <gray>trägt nach dem Sieg "
                    + (hammer ? "den <#FFC83A>Götterhammer</#FFC83A>" : "<#E01E2E>Herobrines Streitkolben</#E01E2E>") + " davon!"));
            plugin.getLogger().info("[Boss] Beute (" + (hammer ? "Götterhammer" : "Streitkolben") + ") an " + halter.getName());
        }
        // Hero Ingots (2–5 je Sieger) und der Spectrical Orb für den letzten Treffer an Blut-Herobrine; sie kommen nach
        // der Rückgabe der eigenen Sachen (sonst würde das gesicherte Inventar sie überschreiben)
        java.util.concurrent.ThreadLocalRandom rnd = java.util.concurrent.ThreadLocalRandom.current();
        for (Player p : spieler) {
            int n = rnd.nextInt(stufe.barrenVon, stufe.barrenBis + 1);
            nachher.computeIfAbsent(p.getUniqueId(), k -> new ArrayList<>()).add(hero.barren(n));
            p.sendMessage(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>Du bekommst <#14FFF7>" + n + " Hero Ingots</#14FFF7>."));
        }
        if (killer != null) {
            nachher.computeIfAbsent(killer.getUniqueId(), k -> new ArrayList<>()).add(hero.orb());
            Bukkit.broadcast(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <white>" + killer.getName()
                    + " <gray>hat Blut-Herobrine den letzten Treffer gegeben und erhält den <#8A6BFF>Spectrical Orb</#8A6BFF>!"));
        }
        // Belohnung je Schwierigkeit, bei jedem Sieg (Luca 21.12.2026): Leicht 50.000 / 5.600, Mittel 250.000 / 10.000,
        // Schwer 750.000 / 30.000 + 3 zufällige Schlüssel, Unmöglich 1,2 Mio. / 85.000 + 5 Schlüssel + 1.100 Juwelen
        List<String> keyArten = core.keys().crateKeys().getOrDefault(ModeService.SMP, List.of());
        for (Player p : spieler) {
            UUID id = p.getUniqueId();
            core.modes().depositIn(id, ModeService.SMP, stufe.coins);
            core.modes().xpIn(id, ModeService.SMP, stufe.xp);
            StringBuilder sb = new StringBuilder("<green>" + String.format(java.util.Locale.GERMANY, "%,d", stufe.coins) + " Coins</green>, <aqua>"
                    + String.format(java.util.Locale.GERMANY, "%,d", stufe.xp) + " XP</aqua>");
            if (stufe.schluessel > 0 && !keyArten.isEmpty()) {
                java.util.Map<String, Integer> gezogen = new java.util.LinkedHashMap<>();
                for (int i = 0; i < stufe.schluessel; i++) gezogen.merge(keyArten.get(rnd.nextInt(keyArten.size())), 1, Integer::sum);
                List<String> namen = new ArrayList<>();
                for (var e : gezogen.entrySet()) {
                    core.keys().give(id, ModeService.SMP, e.getKey(), e.getValue());
                    var t = core.keys().type(e.getKey());
                    namen.add(e.getValue() + "× " + (t == null ? e.getKey() : t.colored() + "<gray>"));
                }
                sb.append(", <gold>").append(stufe.schluessel).append(" Schlüssel</gold> <dark_gray>(").append(String.join(", ", namen)).append("<dark_gray>)");
            }
            if (stufe.juwelen > 0) {
                core.jewels().add(id, stufe.juwelen);
                sb.append(", <#5FE3A0>").append(String.format(java.util.Locale.GERMANY, "%,d", stufe.juwelen)).append(" Juwelen</#5FE3A0>");
            }
            p.sendMessage(mm.deserialize("<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>Belohnung (" + stufe.bunt() + "<gray>): " + sb));
        }
    }

    private static void gib(Player p, org.bukkit.inventory.ItemStack it) {
        for (org.bukkit.inventory.ItemStack rest : p.getInventory().addItem(it).values())
            p.getWorld().dropItemNaturally(p.getLocation(), rest);
    }

    public static org.bukkit.inventory.ItemStack streitkolben() {
        org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(org.bukkit.Material.MACE);
        org.bukkit.inventory.meta.ItemMeta m = it.getItemMeta();
        net.kyori.adventure.text.minimessage.MiniMessage mm = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();
        m.displayName(mm.deserialize("<!i><#E01E2E><b>Herobrines Streitkolben"));
        m.lore(List.of(mm.deserialize("<!i><gray>Beute aus dem Kampf gegen Herobrine"),
                mm.deserialize("<!i>"),
                mm.deserialize("<!i><#14FFF7>Rechtsklick <gray>· 3 Seelen-Geschosse"),
                mm.deserialize("<!i><#14FFF7>Schleichen + Rechtsklick <gray>· Himmelssprung mit Blitz"),
                mm.deserialize("<!i><#FF7A1A>F <gray>(nach " + HeroStreitkolben.ULT_KILLS + " Kills) · <#FF7A1A>Rage</#FF7A1A>: Feuer-Geschosse,"),
                mm.deserialize("<!i><gray>Sprung lädt schneller (20 s)"),
                mm.deserialize("<!i><dark_gray>Nur im SMP · jeder bekommt ihn nur einmal")));
        m.getPersistentDataContainer().set(HeroStreitkolben.KEY, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
        m.addEnchant(org.bukkit.enchantments.Enchantment.DENSITY, 5, true);
        m.addEnchant(org.bukkit.enchantments.Enchantment.WIND_BURST, 3, true);
        m.addEnchant(org.bukkit.enchantments.Enchantment.FIRE_ASPECT, 2, true);
        m.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true);
        m.addEnchant(org.bukkit.enchantments.Enchantment.MENDING, 1, true);
        it.setItemMeta(m);
        return it;
    }

    public void shutdown() {
        if (kampf != null) kampf.abbrechen("Der Server startet neu.");
        World w = Bukkit.getWorld(weltName());
        if (w != null) for (Player p : new ArrayList<>(w.getPlayers())) zurueck(p);
    }
}
