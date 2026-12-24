package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Locs;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Drei Bereiche auf dem Server: Hub (Lobby), SMP (PvP) und Survival (ruhig).
 * Jeder Modus hat eigene Daten: Inventar, Geld, XP, Trophäen, Kills, Tode, Enderchest und Abholbox.
 * Juwelen bleiben über alle Modi gleich. Beim Wechseln wird der aktuelle Stand gespeichert und der andere geladen.
 */
public final class ModeService {

    public static final String HUB = "hub";
    public static final String SMP = "smp";
    public static final String SURVIVAL = "survival";
    public static final String SKYBLOCK = "skyblock";
    /** Hardcore SMP (24.12.2026): eigener Modus mit Leben und Sperre, Regeln in {@link de.kuby.kubyplugins.hardcore.HardcoreService}. */
    public static final String HARDCORE = "hardcore";
    /** Spielmodi ohne die Lobby, und alle Modi. Neue Modi hier eintragen, dann kennen sie Welten, Teleports und Befehle. */
    public static final List<String> PLAY_MODES = List.of(SMP, SURVIVAL, SKYBLOCK, HARDCORE);
    public static final List<String> ALL_MODES = List.of(HUB, SMP, SURVIVAL, SKYBLOCK, HARDCORE);

    public record Snap(long money, long xp, int trophies, int kills, int deaths, ItemStack[] inv,
                       EnderChestService.State ec, List<ItemStack> ab, Map<String, Map<String, Object>> extras) {}

    private static final int INV_SIZE = 41;

    private final KubyPlugins plugin;
    private final File file;
    private final Map<UUID, String> current = new HashMap<>();
    private final Map<UUID, Map<String, Snap>> snaps = new HashMap<>();
    private final List<ModeData> extras = new ArrayList<>();
    /** Letzter Ort je Spieler und Modus (Bug-Meldung 14.12.2026: „Spieler sollen immer an ihrem letzten Ort spawnen“). */
    private final Map<UUID, Map<String, String>> lastLocs = new HashMap<>();
    /** Spieler, die beim letzten Betreten an ihren letzten Ort gesetzt wurden (Skyblock schickt sie dann nicht nach Hause). */
    private final java.util.Set<UUID> atLastLocation = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public ModeService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "profiles.yml");
        extras.add(VANILLA_XP);
        load();
    }

    /**
     * Minecraft-Erfahrung (Level-Leiste) pro Modus (Bug-Meldung 19.12.2026: „Die Minecraft Xp werden zwischen den Modis
     * übertragen“). Export und Import laufen nur in capture/apply, also mit dem Spieler online. Fehlt der Wert (Stand von
     * vor dem Update), bleibt die Leiste beim Einloggen wie sie ist; beim Wechsel setzt switchTo sie dann auf 0.
     */
    private static final ModeData VANILLA_XP = new ModeData() {
        @Override
        public String key() { return "mcxp"; }

        @Override
        public Map<String, Object> export(UUID id) {
            Map<String, Object> m = new HashMap<>();
            Player p = Bukkit.getPlayer(id);
            if (p == null) return m;
            m.put("level", p.getLevel());
            m.put("exp", (double) p.getExp());
            m.put("total", p.getTotalExperience());
            return m;
        }

        @Override
        public void importData(UUID id, Map<String, Object> data) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || data == null || !data.containsKey("level")) return;
            p.setLevel(ModeData.integer(data.get("level")));
            p.setExp((float) Math.max(0, Math.min(0.9999, ModeData.dbl(data.get("exp")))));
            p.setTotalExperience(ModeData.integer(data.get("total")));
        }
    };

    // ---------- Welt und Spawn ----------

    public String worldOf(String mode) {
        return plugin.getConfig().getString("modes." + mode + ".world", mode);
    }

    /** Welt des gesetzten Spawns eines Modus (nur der Name, auch wenn die Welt gerade nicht geladen ist), sonst null. */
    public String spawnWorldOf(String mode) {
        String raw = plugin.getConfig().getString("modes." + mode + ".spawn");
        if (raw == null) return null;
        int i = raw.indexOf(';');
        return i <= 0 ? null : raw.substring(0, i);
    }

    /**
     * Ist w die Oberwelt dieses Modus? Zählt die eingestellte Welt (modes.&lt;modus&gt;.world) und die Welt des gesetzten
     * Spawns: wer mit /kp setspawn den Spawn in einer anders benannten Welt gesetzt hat, spielt dort, also gilt sie.
     */
    public boolean isWorldOf(String mode, World w) {
        if (w == null) return false;
        String n = w.getName();
        // eine eigene Spawnwelt (v2.08, leer und geschützt) ist nicht die Spielwelt: dort keine Claims, Läden, Warps
        return n.equals(worldOf(mode)) || (n.equals(spawnWorldOf(mode)) && !isSpawnWorld(n));
    }

    /** Leere Spawnwelt eines Modus (Liste worldbuilder.spawn, siehe WorldService)? */
    public boolean isSpawnWorld(String name) {
        return name != null && plugin.getConfig().getStringList(WorldService.SPAWN_LIST).contains(name);
    }

    /**
     * Gleicht die eingestellte Welt an den Spawn an, wenn die eingestellte Welt gar nicht geladen ist, der Spawn aber in
     * einer geladenen Welt liegt (typisch: /kp setspawn ohne /kp setworld). Gibt die Anzahl der korrigierten Modi zurück.
     */
    public int healWorlds() {
        int n = 0;
        for (String mode : ALL_MODES) {
            String set = worldOf(mode);
            String sp = spawnWorldOf(mode);
            if (sp == null || sp.equals(set) || isSpawnWorld(sp) || Bukkit.getWorld(set) != null || Bukkit.getWorld(sp) == null) continue;
            if (mode.equals(HARDCORE) && foreignForHardcore(sp)) continue;   // nie die Lobby oder die SMP-Welt übernehmen
            plugin.getConfig().set("modes." + mode + ".world", sp);
            plugin.getLogger().info("Welt von " + label(mode) + " war auf \"" + set + "\" gestellt (nicht geladen), der Spawn liegt in \""
                    + sp + "\": modes." + mode + ".world ist jetzt " + sp + ".");
            n++;
        }
        if (n > 0) plugin.saveConfig();
        return n;
    }

    public boolean isHub(World w) {
        return w != null && w.getName().equals(worldOf(HUB));
    }

    /**
     * Hardcore SMP braucht eigene Welten: die Lobby und die Welten der anderen Modi (samt Nether und End) zählen nicht.
     * Sonst wird die Lobby zur Hardcore-Welt (dort gibt es nie Schaden) oder Hardcore spielt in der SMP-Welt.
     */
    public boolean foreignForHardcore(String world) {
        if (world == null) return false;
        for (String m : ALL_MODES) {
            if (m.equals(HARDCORE)) continue;
            String w = worldOf(m);
            if (world.equals(w) || world.equals(WorldService.netherOf(w)) || world.equals(WorldService.endOf(w))) return true;
        }
        return false;
    }

    public Location spawnOf(String mode) {
        Location loc = Locs.parse(plugin.getConfig().getString("modes." + mode + ".spawn"));
        if (loc != null) return loc;
        World w = Bukkit.getWorld(worldOf(mode));
        return w == null ? null : w.getSpawnLocation().add(0.5, 0, 0.5);
    }

    /** Addons melden hier Aktivitäten, bei denen die Lobby-Regeln für den Spieler aussetzen (z. B. ein Run). */
    private final List<java.util.function.Predicate<org.bukkit.entity.Player>> activities = new ArrayList<>();

    public void registerActivity(java.util.function.Predicate<org.bukkit.entity.Player> check) {
        activities.add(check);
    }

    public boolean hasActivity(org.bukkit.entity.Player p) {
        for (java.util.function.Predicate<org.bukkit.entity.Player> c : activities) {
            if (c.test(p)) return true;
        }
        return false;
    }

    // ---------- Letzter Ort ----------

    private boolean lastLocationOn() {
        return plugin.getConfig().getBoolean("modes.letzter-ort", true);
    }

    /** Gehört die Welt zu diesem Modus (Oberwelt, Spawnwelt, Nether/End wie smp_nether)? */
    public boolean belongsTo(String mode, World w) {
        if (w == null) return false;
        String n = w.getName(), base = worldOf(mode);
        return isWorldOf(mode, w) || n.equals(spawnWorldOf(mode)) || n.startsWith(base + "_");
    }

    /**
     * Würde ein Teleport den Spieler in die Welt eines anderen Spielmodus bringen (SMP, Survival, Skyblock)? Der Modus
     * hängt am Spieler, nicht an der Welt: mit /home, /tpa, Freund- oder Partner-Teleport stand man sonst mit dem
     * Inventar eines Modus in der Welt eines anderen und konnte Items verschieben (Bug-Suche 14.12.2026).
     */
    public boolean crossesMode(UUID id, World target) {
        if (target == null) return false;
        String mode = modeOf(id);
        if (belongsTo(mode, target)) return false;
        for (String m : PLAY_MODES) if (!m.equals(mode) && belongsTo(m, target)) return true;
        return false;
    }

    /** Welt eines anderen Modus (oder der Lobby), in der dieser Modus nichts verloren hat? */
    private boolean foreign(String mode, World w) {
        if (w == null || belongsTo(mode, w)) return false;
        for (String m : ALL_MODES) if (!m.equals(mode) && belongsTo(m, w)) return true;
        return false;
    }

    /** Merkt den Ort des Spielers für den Modus (nicht in der Lobby, nicht tot, nicht in fremden Welten). */
    private void remember(Player p, String mode) {
        if (HUB.equals(mode) || p.isDead() || foreign(mode, p.getWorld())) return;
        lastLocs.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>()).put(mode, Locs.serialize(p.getLocation()));
    }

    /** Letzter Ort im Modus, wenn die Welt geladen und der Platz noch frei ist, sonst null. */
    public synchronized Location lastLocation(UUID id, String mode) {
        if (HUB.equals(mode) || !lastLocationOn()) return null;
        String raw = lastLocs.getOrDefault(id, Map.of()).get(mode);
        Location l = raw == null ? null : Locs.parse(raw);
        if (l == null || l.getWorld() == null || foreign(mode, l.getWorld())) return null;
        var feet = l.getBlock();
        var head = feet.getRelative(org.bukkit.block.BlockFace.UP);
        if (!feet.isPassable() || !head.isPassable() || feet.getType() == org.bukkit.Material.LAVA || head.getType() == org.bukkit.Material.LAVA)
            return null;
        return l;
    }

    /** Wurde der Spieler beim letzten Betreten an seinen letzten Ort gesetzt? */
    public boolean placedAtLastLocation(UUID id) {
        return atLastLocation.contains(id);
    }

    public synchronized String modeOf(UUID id) {
        return current.getOrDefault(id, HUB);
    }

    // ---------- Wechsel ----------

    /** Gibt null bei Erfolg zurück, sonst eine Fehlermeldung. */
    public synchronized String switchTo(Player p, String target) {
        return switchTo(p, target, false);
    }

    /**
     * Wechsel ohne Rückfrage bei Kampf, Handel, Casino oder Zutritts-Sperre: für Regeln, die einen Spieler aus einem Modus
     * holen (Hardcore: wer stirbt, kommt in die Lobby). Nur der fehlende Spawn hält ihn noch auf.
     */
    public synchronized String forceSwitch(Player p, String target) {
        return switchTo(p, target, true);
    }

    /** Zutritt je Modus: liefert eine Meldung, wenn der Spieler gerade nicht hinein darf (sonst null). */
    private final Map<String, java.util.function.Function<Player, String>> gates = new HashMap<>();

    public void registerGate(String mode, java.util.function.Function<Player, String> gate) {
        gates.put(mode, gate);
    }

    private String gate(String mode, Player p) {
        java.util.function.Function<Player, String> g = gates.get(mode);
        return g == null ? null : g.apply(p);
    }

    /** Vergisst den letzten Ort in einem Modus: beim nächsten Betreten geht es an den Spawn. */
    public synchronized void forgetLocation(UUID id, String mode) {
        Map<String, String> m = lastLocs.get(id);
        if (m != null) m.remove(mode);
    }

    private synchronized String switchTo(Player p, String target, boolean force) {
        UUID id = p.getUniqueId();
        String from = modeOf(id);
        Location loc = spawnOf(target);
        if (loc == null) return "Der Spawn für diesen Modus ist noch nicht eingerichtet.";
        if (from.equals(target)) {
            // gleiche Sperren wie beim Wechsel (Kampf, Duell, Handel …) und Teleport mit Wartezeit, sonst Flucht aus dem Kampf
            if (busy(p)) return "Du kannst gerade nicht teleportieren.";
            de.kuby.kubyplugins.util.Teleports.delayed(plugin, p, loc, "Spawn");
            return null;
        }
        if (!force) {
            String closed = gate(target, p);
            if (closed != null) return closed;
            if (busy(p)) return "Du kannst den Modus gerade nicht wechseln.";
            // Chip-Konten sind je Modus getrennt: im Casino kein Wechsel, sonst landen offene Gewinne im anderen Modus
            if (plugin.casino() != null && plugin.casino().inAnyCasino(p.getLocation()) && !p.hasPermission("kuby.admin")) {
                return "Verlass erst das Casino (/spawn), dann kannst du den Modus wechseln.";
            }
        }

        plugin.edit().forget(p);
        // offene Fenster zuerst schließen (Bug-Suche 14.12.2026): Endertruhe, Rucksack oder Totenkiste speichern beim
        // Schließen, sonst landete ihr Inhalt nach dem Wechsel im neuen Modus; das Item am Mauszeiger kommt ins Inventar
        p.closeInventory();
        closeWatchers(p);
        de.kuby.kubyplugins.ui.UiClicks.invalidate(p);   // Knöpfe eines Menüs aus dem alten Modus gelten nicht weiter
        // wartendes Markt-Angebot (Preis-Eingabe offen) zurück ins Inventar dieses Modus, sonst käme es im neuen an
        de.kuby.kubyplugins.gui.MarketListMenu.giveBack(plugin, id);
        plugin.enderchests().closeAdmin(id);   // Admin-Ansicht der Endertruhe vor dem Tausch speichern (sonst Doppel)
        capture(p, from);
        current.put(id, target);
        Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline()) p.updateCommands(); });   // Befehle des neuen Modus vorschlagen
        apply(p, target);
        Snap ts = snaps.getOrDefault(id, Map.of()).get(target);
        if (ts == null || ts.extras() == null || !ts.extras().containsKey(VANILLA_XP.key())) {
            // Minecraft-XP gehören zum alten Modus: im neuen (oder noch nie gespeicherten) Modus bei 0 anfangen
            p.setLevel(0);
            p.setExp(0f);
            p.setTotalExperience(0);
        }
        if (HUB.equals(from)) plugin.visibility().clear(p);
        // zurück an den letzten Ort in diesem Modus (Bug-Meldung 14.12.2026), sonst an den Spawn
        Location last = lastLocation(id, target);
        if (last != null) {
            loc = last;
            atLastLocation.add(id);
        } else atLastLocation.remove(id);
        Location before = p.getLocation();
        de.kuby.kubyplugins.util.Teleports.free(p).teleportAsync(loc);
        plugin.teleportFx().play(p, before);
        plugin.teleportFx().play(p, loc);
        if (HUB.equals(target)) plugin.hubSettings().welcome(p);
        fireEnter(target, p);
        Msg.send(p, "<gray>Du bist jetzt in <white>" + label(target) + "<gray>.");
        if (plugin.votes() != null) plugin.votes().payPending(p);   // Vote-Coins aus der Lobby-Zeit
        save();
        return null;
    }

    /** Prüfungen, ob ein Spieler gerade nicht wechseln darf (Addons können hier eigene eintragen). */
    private final List<java.util.function.Predicate<org.bukkit.entity.Player>> busyChecks = new ArrayList<>();

    public void registerBusyCheck(java.util.function.Predicate<org.bukkit.entity.Player> check) {
        busyChecks.add(check);
    }

    private boolean busy(Player p) {
        for (java.util.function.Predicate<org.bukkit.entity.Player> c : busyChecks) {
            if (c.test(p)) return true;
        }
        return false;
    }

    /** Hooks für Addons, die beim Betreten eines Modus etwas tun (z. B. Skyblock-Insel anlegen). */
    private final java.util.Map<String, List<java.util.function.Consumer<Player>>> enterHooks = new java.util.HashMap<>();
    /** Hooks für jeden Modus-Eintritt (Modus, Spieler), z. B. die Einführung. */
    private final List<java.util.function.BiConsumer<String, Player>> anyEnterHooks = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Mehrere Hooks je Modus möglich (früher ersetzte ein zweiter den ersten). */
    public void onEnter(String mode, java.util.function.Consumer<Player> hook) {
        enterHooks.computeIfAbsent(mode, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(hook);
    }

    public void onEnterAny(java.util.function.BiConsumer<String, Player> hook) {
        anyEnterHooks.add(hook);
    }

    private void fireEnter(String mode, Player p) {
        List<java.util.function.Consumer<Player>> hooks = enterHooks.get(mode);
        if (hooks != null) {
            for (java.util.function.Consumer<Player> h : hooks) h.accept(p);
        }
        for (java.util.function.BiConsumer<String, Player> h : anyEnterHooks) {
            try {
                h.accept(mode, p);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Modus-Eintritt (" + mode + "): " + e);
            }
        }
    }

    // ---------- Währungen und Pässe je Modus (v2.05, Vorgabe des Besitzers) ----------
    //   SMP, Skyblock: Geld, XP, Juwelen          Survival: Geld, Tokens, Juwelen
    //   Battlepass: SMP · Skypass: Skyblock · Farmpass und Angelpass: Survival

    /** Gibt es diese Währung (coins, jewels, xp, tokens) im Modus? Hub: nur Geld und Juwelen. */
    public static boolean hasCurrency(String mode, String currency) {
        if (currency == null) return false;
        return switch (currency.toLowerCase(java.util.Locale.ROOT)) {
            case "xp" -> SMP.equals(mode) || SKYBLOCK.equals(mode) || HARDCORE.equals(mode);
            case "tokens", "token" -> SURVIVAL.equals(mode);
            default -> true;
        };
    }

    public boolean hasCurrency(UUID id, String currency) {
        return hasCurrency(modeOf(id), currency);
    }

    /** Pass des Modus: "battlepass" (SMP), "skypass" (Skyblock), "farmpass" (Survival), sonst null. */
    public static String passOf(String mode) {
        return switch (mode == null ? "" : mode) {
            case SMP -> "battlepass";
            case SKYBLOCK -> "skypass";
            case SURVIVAL -> "farmpass";
            default -> null;
        };
    }

    /** Hinweis für den falschen Modus, z. B. „Tokens gibt es nur in Survival.“ */
    public static String onlyIn(String what, String... modes) {
        List<String> names = new ArrayList<>();
        for (String m : modes) names.add(label(m));
        return what + " gibt es nur " + (names.size() == 1 ? "in " + names.get(0) : "in " + String.join(" und ", names)) + ".";
    }

    public static String label(String mode) {
        return switch (mode) {
            case SMP -> "SMP";
            case SURVIVAL -> "Survival";
            case SKYBLOCK -> "Skyblock";
            case HARDCORE -> "Hardcore SMP";
            default -> "Hub";
        };
    }

    // ---------- Geld und Items für einen bestimmten Modus ----------

    private Snap emptySnap() {
        return new Snap(0, 0, 100, 0, 0, new ItemStack[INV_SIZE], null, new ArrayList<>(), new HashMap<>());
    }

    /**
     * Zahlt Geld in einem bestimmten Modus aus. Ist der Spieler online in diesem Modus, geht es direkt aufs Konto.
     * Sonst landet es im gespeicherten Stand des Modus (wird beim nächsten Betreten geladen). So landet z. B. ein
     * Markt-Verkauf in Survival nicht im SMP-Konto und geht beim Einloggen nicht verloren.
     */
    public synchronized void depositIn(UUID id, String mode, long amount) {
        if (amount == 0) return;
        Player online = Bukkit.getPlayer(id);
        boolean live = mode.equals(modeOf(id));
        if (live) plugin.economy().deposit(id, amount);
        if (live && online != null) return;
        Map<String, Snap> byMode = snaps.computeIfAbsent(id, k -> new HashMap<>());
        Snap sn = byMode.getOrDefault(mode, emptySnap());
        byMode.put(mode, new Snap(sn.money() + amount, sn.xp(), sn.trophies(), sn.kills(), sn.deaths(), sn.inv(), sn.ec(),
                sn.ab(), sn.extras()));
        save();
        // Gutschrift in einem anderen Modus (live läuft sie über das Konto und wird dort protokolliert)
        if (!live && plugin.economyLog() != null) plugin.economyLog().record(id, mode, amount, sn.money() + amount);
    }

    /** XP (Kuby-XP, nicht Vanilla) in einem Modus gutschreiben, gleiche Regeln wie depositIn (z. B. SMP-Glücksrad). */
    public synchronized void xpIn(UUID id, String mode, long amount) {
        if (amount == 0) return;
        Player online = Bukkit.getPlayer(id);
        boolean live = mode.equals(modeOf(id));
        if (live) {
            plugin.stats().get(id).xp += amount;
            plugin.stats().save();
        }
        if (live && online != null) return;
        Map<String, Snap> byMode = snaps.computeIfAbsent(id, k -> new HashMap<>());
        Snap sn = byMode.getOrDefault(mode, emptySnap());
        byMode.put(mode, new Snap(sn.money(), sn.xp() + amount, sn.trophies(), sn.kills(), sn.deaths(), sn.inv(), sn.ec(),
                sn.ab(), sn.extras()));
        save();
    }

    /** Geld eines Spielers in einem Modus: live vom Konto, sonst aus dem gespeicherten Stand (auch offline). */
    public synchronized long moneyIn(UUID id, String mode) {
        if (mode.equals(modeOf(id)) && Bukkit.getPlayer(id) != null) return plugin.economy().balance(id);
        Snap s = snaps.getOrDefault(id, Map.of()).get(mode);
        return s == null ? 0 : s.money();
    }

    /** Legt ein Item in die Abholbox eines bestimmten Modus (gleiche Regeln wie depositIn). */
    public synchronized void abholboxIn(UUID id, String mode, ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        Player online = Bukkit.getPlayer(id);
        boolean live = mode.equals(modeOf(id));
        if (live) plugin.abholbox().add(id, item.clone());
        if (live && online != null) return;
        Map<String, Snap> byMode = snaps.computeIfAbsent(id, k -> new HashMap<>());
        Snap sn = byMode.getOrDefault(mode, emptySnap());
        List<ItemStack> ab = new ArrayList<>(sn.ab());
        ab.add(item.clone());
        byMode.put(mode, new Snap(sn.money(), sn.xp(), sn.trophies(), sn.kills(), sn.deaths(), sn.inv(), sn.ec(), ab, sn.extras()));
        save();
    }

    // ---------- Join und Quit ----------

    public synchronized void onJoin(Player p) {
        UUID id = p.getUniqueId();
        if (!current.containsKey(id)) {
            // Bestehende Spieler werden dem SMP zugeordnet, damit ihr Fortschritt erhalten bleibt
            if (hasLegacyData(p)) {
                capture(p, SMP);
                current.put(id, SMP);
            } else {
                current.put(id, HUB);
            }
            save();
        }
        String mode = modeOf(id);
        if (!HUB.equals(mode) && spawnOf(HUB) != null && plugin.playerSettings() != null
                && !plugin.playerSettings().get(id, "reconnect")) {
            // Auto-Neuverbindung aus: in die Lobby. Der Stand im Modus (so wie er beim Ausloggen war) bleibt gespeichert.
            capture(p, mode);
            current.put(id, HUB);
            mode = HUB;
            save();
        }
        String closed = HUB.equals(mode) || spawnOf(HUB) == null ? null : gate(mode, p);
        if (closed != null) {
            // Zutritt gesperrt (Hardcore: Sperre nach einem Tod): in die Lobby, der Stand im Modus bleibt gespeichert
            capture(p, mode);
            forgetLocation(id, mode);
            current.put(id, HUB);
            mode = HUB;
            save();
            String text = closed;
            Bukkit.getScheduler().runTaskLater(plugin, () -> { if (p.isOnline()) Msg.send(p, "<red>" + text); }, 40L);
        }
        apply(p, mode);
        // Bug-Meldung 14.12.2026: an den letzten Ort statt an den Spawn. Steht der Spieler schon in einer Welt seines
        // Modus (dort hat er ausgeloggt), bleibt er stehen; sonst sein gemerkter Ort im Modus, sonst der Spawn.
        atLastLocation.remove(id);
        if (!HUB.equals(mode) && lastLocationOn() && belongsTo(mode, p.getWorld()) && !isSpawnWorld(p.getWorld().getName())) {
            atLastLocation.add(id);
        } else {
            Location last = lastLocation(id, mode);
            Location loc = last != null ? last : spawnOf(mode);
            if (last != null) atLastLocation.add(id);
            if (loc != null) de.kuby.kubyplugins.util.Teleports.free(p).teleportAsync(loc);
        }
        if (HUB.equals(mode)) plugin.hubSettings().welcome(p);
        fireEnter(mode, p);
    }

    /**
     * Stand aller Spieler, die gerade online sind, in ihren Modus übernehmen (vor jedem Speichern und beim Abschalten).
     * Bug-Meldung 14.12.2026: Beim Neustart schaltet der Server die Plugins ab, bevor er die Spieler trennt, onQuit lief
     * also nie. Beim nächsten Betreten spielte apply() den alten Stand ein: Homes, Battlepass-Kauf und -Fortschritt,
     * Geld, XP, Inventar und Abholbox fielen auf den Stand vom letzten Moduswechsel zurück.
     * Spieler im Duell bleiben aus (sie tragen das Duell-Kit, das Duell stellt ihr Inventar selbst wieder her).
     */
    public synchronized void captureOnline() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!current.containsKey(p.getUniqueId())) continue;
            if (plugin.pvp() != null && plugin.pvp().isDueling(p.getUniqueId())) continue;
            capture(p, modeOf(p.getUniqueId()));
        }
    }

    /** Fremde Zuschauer des Inventars (/invsee) schließen: sie sähen sonst das Inventar des nächsten Modus oder ein totes Fenster. */
    private static void closeWatchers(Player p) {
        for (org.bukkit.entity.HumanEntity v : java.util.List.copyOf(p.getInventory().getViewers())) {
            if (!v.equals(p)) v.closeInventory();
        }
    }

    public synchronized void onQuit(Player p) {
        closeWatchers(p);
        capture(p, modeOf(p.getUniqueId()));
        save();
    }

    private boolean hasLegacyData(Player p) {
        UUID id = p.getUniqueId();
        var st = plugin.stats().get(id);
        if (plugin.economy().balance(id) > 0 || st.xp > 0 || st.kills > 0 || st.deaths > 0 || st.trophies != 100) {
            return true;
        }
        for (ItemStack it : p.getInventory().getContents()) {
            if (it != null && !it.getType().isAir()) return true;
        }
        return false;
    }

    // ---------- Speichern und Laden eines Modus ----------

    private void capture(Player p, String mode) {
        UUID id = p.getUniqueId();
        remember(p, mode);
        var st = plugin.stats().get(id);
        ItemStack[] inv = p.getInventory().getContents().clone();
        for (int i = 0; i < inv.length; i++) {
            if (inv[i] != null) inv[i] = inv[i].clone();
        }
        Snap s = new Snap(plugin.economy().balance(id), st.xp, st.trophies, st.kills, st.deaths, inv,
                plugin.enderchests().exportState(id), plugin.abholbox().items(id), exportExtras(id));
        snaps.computeIfAbsent(id, k -> new HashMap<>()).put(mode, s);
    }

    private void apply(Player p, String mode) {
        UUID id = p.getUniqueId();
        Snap s = snaps.getOrDefault(id, Map.of()).get(mode);
        if (s == null) s = new Snap(0, 0, 100, 0, 0, new ItemStack[INV_SIZE], null, new ArrayList<>(), new HashMap<>());

        plugin.economy().load(id, s.money());
        var st = plugin.stats().get(id);
        st.xp = s.xp();
        st.trophies = s.trophies();
        st.kills = s.kills();
        st.deaths = s.deaths();
        plugin.stats().save();

        p.getInventory().clear();
        p.getInventory().setContents(s.inv().clone());
        plugin.enderchests().importState(id, s.ec());
        plugin.abholbox().importItems(id, s.ab());
        importExtras(id, s.extras());

        if (HUB.equals(mode)) lobbyItems(p);
    }

    /** Lobby-Ausrüstung: Kompass in der Mitte, Farbstoff ganz rechts. */
    public void lobbyItems(Player p) {
        p.getInventory().clear();
        refreshLobby(p);
    }

    public void refreshLobby(Player p) {
        // Beim Betreten und beim Wechsel in die Lobby steht der Spieler noch in der alten Welt (Teleport folgt erst),
        // darum zählt der Modus und nicht die Welt; sonst fehlten Kompass und Farbstoff
        if (!isHub(p.getWorld()) && !HUB.equals(modeOf(p.getUniqueId()))) return;
        p.getInventory().setItem(4, Items.make(Material.COMPASS, "<gold>Modus-Wahl", List.of(
                "<gray>Klick: <white>Modus wählen")));
        p.getInventory().setItem(8, plugin.visibility().dyeItem(p.getUniqueId()));
        // Bearbeitungsmodus nur fürs Team mit eigener Berechtigung (nicht automatisch für alle Ops)
        if (p.hasPermission("kuby.hub.edit")) {
            p.getInventory().setItem(0, Items.make(Material.NETHER_STAR, "<light_purple>Bearbeitungsmodus", List.of(
                    "<gray>Rechtsklick: Hub bearbeiten")));
        } else {
            ItemStack old = p.getInventory().getItem(0);
            if (old != null && old.getType() == Material.NETHER_STAR) p.getInventory().setItem(0, null);
        }
    }

    // ---------- Speicherung ----------

    private void load() {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String key : yml.getKeys(false)) {
            UUID id = UUID.fromString(key);
            String cur = yml.getString(key + ".current");
            if (cur != null) current.put(id, cur);
            ConfigurationSection orte = yml.getConfigurationSection(key + ".orte");
            if (orte != null) for (String m : orte.getKeys(false)) {
                lastLocs.computeIfAbsent(id, k -> new HashMap<>()).put(m, orte.getString(m));
            }
            ConfigurationSection sec = yml.getConfigurationSection(key);
            if (sec == null) continue;
            for (String mode : sec.getKeys(false)) {
                String base = key + "." + mode;
                if (yml.contains(base + ".money")) {
                    snaps.computeIfAbsent(id, k -> new HashMap<>()).put(mode, readSnap(yml, base));
                }
            }
        }
    }

    private Snap readSnap(YamlConfiguration yml, String base) {
        ItemStack[] inv = new ItemStack[INV_SIZE];
        ConfigurationSection is = yml.getConfigurationSection(base + ".inv");
        if (is != null) {
            for (String k : is.getKeys(false)) {
                int idx = Integer.parseInt(k);
                Object o = is.get(k);
                if (idx >= 0 && idx < INV_SIZE && o instanceof ItemStack it) inv[idx] = it;
            }
        }
        boolean[] unlocked = new boolean[45];
        for (int i : yml.getIntegerList(base + ".ec.unlocked")) {
            if (i >= 0 && i < unlocked.length) unlocked[i] = true;
        }
        ItemStack[] ecItems = new ItemStack[45];
        ConfigurationSection es = yml.getConfigurationSection(base + ".ec.items");
        if (es != null) {
            for (String k : es.getKeys(false)) {
                int idx = Integer.parseInt(k);
                Object o = es.get(k);
                if (idx >= 0 && idx < ecItems.length && o instanceof ItemStack it) ecItems[idx] = it;
            }
        }
        List<ItemStack> ab = new ArrayList<>();
        ConfigurationSection as = yml.getConfigurationSection(base + ".ab");
        if (as != null) {
            for (String k : as.getKeys(false)) {
                Object o = as.get(k);
                if (o instanceof ItemStack it) ab.add(it);
            }
        }
        return new Snap(yml.getLong(base + ".money"), yml.getLong(base + ".xp"),
                yml.getInt(base + ".trophies", 100), yml.getInt(base + ".kills"), yml.getInt(base + ".deaths"),
                inv, new EnderChestService.State(unlocked, ecItems), ab, readExtras(yml, base));
    }

    public synchronized void save() {
        write(false);
    }

    /**
     * Stand aller Online-Spieler übernehmen und sofort sicher auf die Platte schreiben. Für Buchungen, die in einer
     * zweiten Datei ein Gegenstück haben (SMP-Bank): alle Spieler zusammen, damit nach einem Absturz auch kurz vorher
     * überwiesenes Geld nur einmal da ist. false = nicht gespeichert, die Buchung muss zurückgenommen werden.
     */
    public synchronized boolean persistNow(UUID id) {
        if (Bukkit.getPlayer(id) == null || !current.containsKey(id)) return false;
        if (plugin.pvp() != null && plugin.pvp().isDueling(id)) return false;
        captureOnline();
        return write(true);
    }

    /**
     * Geld mehrerer Spieler in einem Modus ändern und alles in einem Zug sofort speichern, auch für Leute, die offline oder
     * in einem anderen Modus sind. actor löst die Buchung aus und muss online in diesem Modus sein (sein Spielerstand trägt
     * die Buchungsnummer). false = nichts geändert.
     */
    public synchronized boolean bookNow(UUID actor, String mode, Map<UUID, Long> deltas) {
        if (Bukkit.getPlayer(actor) == null || !mode.equals(modeOf(actor))) return false;
        for (Map.Entry<UUID, Long> e : deltas.entrySet()) {
            UUID id = e.getKey();
            boolean live = mode.equals(modeOf(id));
            if (live && Bukkit.getPlayer(id) != null && plugin.pvp() != null && plugin.pvp().isDueling(id)) return false;
            long money = live ? plugin.economy().balance(id) : moneyIn(id, mode), d = e.getValue();
            if (d < 0 ? money < -d : money > Long.MAX_VALUE - d) return false;
        }
        Map<UUID, Snap> before = new HashMap<>();
        deltas.forEach((id, d) -> {
            Map<String, Snap> byMode = snaps.computeIfAbsent(id, k -> new HashMap<>());
            before.put(id, byMode.get(mode));
            boolean live = mode.equals(modeOf(id));
            if (live) plugin.economy().change(id, d);
            if (live && Bukkit.getPlayer(id) != null) return;   // persistNow übernimmt das Konto
            Snap sn = byMode.getOrDefault(mode, emptySnap());
            long money = live ? plugin.economy().balance(id) : sn.money() + d;
            byMode.put(mode, new Snap(money, sn.xp(), sn.trophies(), sn.kills(), sn.deaths(), sn.inv(), sn.ec(), sn.ab(), sn.extras()));
        });
        boolean saved = persistNow(actor);
        deltas.forEach((id, d) -> {
            boolean live = mode.equals(modeOf(id));
            if (!saved) {
                if (live) plugin.economy().change(id, -d);
                if (before.get(id) == null) snaps.get(id).remove(mode);
                else snaps.get(id).put(mode, before.get(id));
            } else if (plugin.economyLog() != null) {
                plugin.economyLog().record(id, mode, d, live ? plugin.economy().balance(id) : moneyIn(id, mode));
            }
        });
        return saved;
    }

    /** Gespeicherte Zusatzdaten eines Spielers in einem Modus (Stand der letzten Speicherung), nie null. */
    public synchronized Map<String, Object> storedExtra(UUID id, String mode, String key) {
        Snap s = snaps.getOrDefault(id, Map.of()).get(mode);
        Map<String, Object> m = s == null || s.extras() == null ? null : s.extras().get(key);
        return m == null ? Map.of() : m;
    }

    /** Geld im gespeicherten Stand eines Modus, -1 ohne Stand (anders als moneyIn nie das Konto von jetzt). */
    public synchronized long storedMoney(UUID id, String mode) {
        Snap s = snaps.getOrDefault(id, Map.of()).get(mode);
        return s == null ? -1 : s.money();
    }

    private boolean write(boolean sync) {
        YamlConfiguration out = new YamlConfiguration();
        current.forEach((id, mode) -> out.set(id + ".current", mode));
        lastLocs.forEach((id, byMode) -> byMode.forEach((mode, l) -> out.set(id + ".orte." + mode, l)));
        snaps.forEach((id, byMode) -> byMode.forEach((mode, s) -> writeSnap(out, id + "." + mode, s)));
        try {
            de.kuby.kubyplugins.util.SafeFile.write(file, out.saveToString(), sync);
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning("profiles.yml konnte nicht gespeichert werden: " + e.getMessage());
            return false;
        }
    }

    private void writeSnap(YamlConfiguration out, String base, Snap s) {
        out.set(base + ".money", s.money());
        out.set(base + ".xp", s.xp());
        out.set(base + ".trophies", s.trophies());
        out.set(base + ".kills", s.kills());
        out.set(base + ".deaths", s.deaths());
        for (int i = 0; i < s.inv().length; i++) {
            if (s.inv()[i] != null) out.set(base + ".inv." + i, s.inv()[i]);
        }
        List<Integer> unl = new ArrayList<>();
        if (s.ec() != null) {
            for (int i = 0; i < s.ec().unlocked().length; i++) {
                if (s.ec().unlocked()[i]) unl.add(i);
            }
            for (int i = 0; i < s.ec().items().length; i++) {
                if (s.ec().items()[i] != null) out.set(base + ".ec.items." + i, s.ec().items()[i]);
            }
        }
        out.set(base + ".ec.unlocked", unl);
        for (int i = 0; i < s.ab().size(); i++) out.set(base + ".ab." + i, s.ab().get(i));
        writeExtras(out, base, s.extras());
    }

    /** Registriert alle Daten, die pro Modus getrennt sind. */
    public void registerExtras(List<ModeData> list) {
        extras.addAll(list);
    }

    private Map<String, Map<String, Object>> exportExtras(UUID id) {
        Map<String, Map<String, Object>> out = new HashMap<>();
        for (ModeData d : extras) out.put(d.key(), d.export(id));
        return out;
    }

    private void importExtras(UUID id, Map<String, Map<String, Object>> data) {
        for (ModeData d : extras) d.importData(id, data == null ? null : data.get(d.key()));
    }

    /**
     * Liest alle gespeicherten Extras eines Stands, egal ob ihr Dienst schon angemeldet ist.
     * Bug-Meldung 15.12.2026 („Battlepass, Homes usw. nach Neustart und Moduswechsel weg“): load() läuft im Konstruktor,
     * registerExtras() erst später. Früher las readExtras nur angemeldete Dienste, also beim Start gar keine: alle Homes,
     * Battlepass-Käufe, Kits, Tags, Kosmetik, Daily, Investments und Shop-Lager der Stände fielen bei jedem Start weg und
     * wurden beim nächsten Speichern auch aus profiles.yml gelöscht.
     */
    private Map<String, Map<String, Object>> readExtras(YamlConfiguration yml, String base) {
        Map<String, Map<String, Object>> out = new HashMap<>();
        ConfigurationSection all = yml.getConfigurationSection(base + ".x");
        if (all == null) return out;
        for (String key : all.getKeys(false)) {
            ConfigurationSection cs = all.getConfigurationSection(key);
            if (cs == null) continue;
            Map<String, Object> m = new HashMap<>();
            for (String k : cs.getKeys(false)) m.put(k, cs.get(k));
            out.put(key, m);
        }
        return out;
    }

    private void writeExtras(YamlConfiguration out, String base, Map<String, Map<String, Object>> data) {
        if (data == null) return;
        for (Map.Entry<String, Map<String, Object>> e : data.entrySet()) {
            ConfigurationSection cs = out.createSection(base + ".x." + e.getKey());
            e.getValue().forEach(cs::set);
        }
    }
}
