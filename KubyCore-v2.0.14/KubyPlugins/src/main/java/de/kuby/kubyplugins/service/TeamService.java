package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Locs;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Teams pro Modus. Ein Team gehört zu einem Modus, gleiche Namen sind in verschiedenen Modi erlaubt.
 * Ein Spieler ist nur in dem Modus im Team, in dem es gegründet wurde.
 * Methoden geben bei Fehlern eine Meldung zurück, bei Erfolg null.
 */
public final class TeamService {

    public static final class Team {
        private final String mode;
        private final String name;
        private UUID leader;
        private final Set<UUID> members = new LinkedHashSet<>();
        /** Offiziere (Luca 19.12.2026: Rollen im Team): dürfen einladen, Mitglieder entfernen und das Lager erweitern. */
        private final Set<UUID> officers = new LinkedHashSet<>();
        private final Map<String, String> homes = new LinkedHashMap<>();
        private long bank;
        private long xp;
        private ItemStack[] storage = new ItemStack[54];
        /** Team-Lager (v2.07): zwei gemeinsame Seiten (je 3 Reihen Inhalt + Knopfreihe), gekaufte Reihen. */
        private final Inventory[] pages = new Inventory[2];
        private int extraRows;

        private Team(String mode, String name, UUID leader) {
            this.mode = mode;
            this.name = name;
            this.leader = leader;
            this.members.add(leader);
        }

        public String mode() { return mode; }
        public String name() { return name; }
        public UUID leader() { return leader; }
        public Set<UUID> members() { return Collections.unmodifiableSet(members); }
        public boolean isOfficer(UUID id) { return officers.contains(id); }
        /** Chef oder Offizier. */
        public boolean canManage(UUID id) { return leader.equals(id) || officers.contains(id); }
        public String role(UUID id) { return leader.equals(id) ? "Chef" : officers.contains(id) ? "Offizier" : "Mitglied"; }
        public long bank() { return bank; }
        public long xp() { return xp; }
        public Map<String, String> homes() { return Collections.unmodifiableMap(homes); }
    }

    /** Halter einer Seite des Team-Lagers (ein Inventar je Team und Seite, damit alle denselben Inhalt sehen). */
    public static final class StorageHolder implements InventoryHolder {
        public final Team team;
        public final int page;
        /** Symbole aus dem Pack; Zuschauer, dessen Sprache gilt, wenn alle Englisch spielen (sonst null = Deutsch). */
        boolean pack;
        Player english;

        StorageHolder(Team team, int page) {
            this.team = team;
            this.page = page;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return team.pages[page];
        }
    }

    /** Lagerplätze je Seite (3 Reihen), Seiten, Größe des Fensters (4. Reihe = Knöpfe). */
    public static final int PAGE_SLOTS = 27, PAGES = 2, PAGE_SIZE = 36;

    private final KubyPlugins plugin;
    private final File file;
    private final Map<String, Team> teams = new LinkedHashMap<>();       // modus|name
    private final Map<String, String> memberOf = new HashMap<>();        // modus|uuid -> modus|name
    private final Map<String, String> invites = new HashMap<>();         // modus|uuid -> modus|name
    private final Map<String, Set<String>> allies = new HashMap<>();     // modus|name -> modus|name

    public TeamService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "teams.yml");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String key : yml.getKeys(false)) {
            String tk = key.contains("|") ? key : "smp|" + key;          // altes Format gehört zum SMP
            String mode = tk.substring(0, tk.indexOf('|'));
            String name = tk.substring(tk.indexOf('|') + 1);
            String leaderRaw = yml.getString(key + ".leader");
            if (leaderRaw == null) continue;
            Team t = new Team(mode, name, UUID.fromString(leaderRaw));
            t.members.clear();
            for (String m : yml.getStringList(key + ".members")) t.members.add(UUID.fromString(m));
            for (String m : yml.getStringList(key + ".officers")) {
                UUID o = UUID.fromString(m);
                if (t.members.contains(o) && !o.equals(t.leader)) t.officers.add(o);
            }
            String oldHome = yml.getString(key + ".home");
            if (oldHome != null) t.homes.put("home", oldHome);
            var hs = yml.getConfigurationSection(key + ".homes");
            if (hs != null) for (String h : hs.getKeys(false)) t.homes.put(h, hs.getString(h));
            t.bank = yml.getLong(key + ".bank");
            t.xp = yml.getLong(key + ".xp");
            t.extraRows = Math.max(0, yml.getInt(key + ".lager-reihen"));
            var st = yml.getConfigurationSection(key + ".storage");
            if (st != null) {
                for (String slot : st.getKeys(false)) {
                    try {
                        int i = Integer.parseInt(slot);
                        if (i >= 0 && i < 54) t.storage[i] = st.getItemStack(slot);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            teams.put(tk, t);
            for (String a : yml.getStringList(key + ".allies")) {
                allies.computeIfAbsent(tk, k -> new HashSet<>()).add(a.contains("|") ? a : "smp|" + a);
            }
            for (UUID m : t.members) memberOf.put(mode + "|" + m, tk);
        }
    }

    private String mode(UUID id) {
        return plugin.modes().modeOf(id);
    }

    private String mkey(UUID id) {
        return mode(id) + "|" + id;
    }

    private static String key(Team t) {
        return t.mode + "|" + t.name;
    }

    /** Im selben Team in irgendeinem Modus (für die Lobby). */
    public boolean sameTeamAnyMode(UUID a, UUID b) {
        for (String m : ModeService.PLAY_MODES) {
            String ta = memberOf.get(m + "|" + a);
            if (ta != null && ta.equals(memberOf.get(m + "|" + b))) return true;
        }
        return false;
    }

    public Team of(UUID id) {
        String tk = memberOf.get(mkey(id));
        return tk == null ? null : teams.get(tk);
    }

    public int maxMembers() {
        return plugin.getConfig().getInt("team.max-members", 5);
    }

    // ---------- Team-Level ----------

    public static long xpFor(int level) {
        return 200L * level * (level - 1);
    }

    public int maxLevel() {
        return Math.max(1, plugin.getConfig().getInt("team.max-level", 10));
    }

    public int level(Team t) {
        int l = 1;
        while (l < maxLevel() && xpFor(l + 1) <= t.xp) l++;
        return l;
    }

    /** Plätze im Team: Grundwert plus je Level (team.members-per-level). */
    public int maxMembers(Team t) {
        return maxMembers() + (level(t) - 1) * plugin.getConfig().getInt("team.members-per-level", 1);
    }

    /** Team-Homes: 1, dazu eins je zwei Level (höchstens 5). */
    public int homeLimit(Team t) {
        return Math.min(5, 1 + (level(t) - 1) / 2);
    }

    /** Reihen im Team-Lager: 1, dazu eine je zwei Level, dazu gekaufte Reihen (höchstens 6 = zwei Seiten zu 3 Reihen). */
    public int storageRows(Team t) {
        return Math.min(6, 1 + (level(t) - 1) / 2 + t.extraRows);
    }

    /** Preis der nächsten Lager-Reihe aus der Teamkasse (team.lager.preise, je Reihe 2 bis 6), -1 = voll. */
    public long expandCost(Team t) {
        int rows = storageRows(t);
        if (rows >= 6) return -1;
        List<Long> prices = plugin.getConfig().getLongList("team.lager.preise");
        if (prices.isEmpty()) prices = List.of(10_000L, 25_000L, 50_000L, 100_000L, 200_000L);
        return prices.get(Math.max(0, Math.min(prices.size() - 1, rows - 1)));
    }

    /**
     * Team-Lager um eine Reihe erweitern (v2.07, Wunsch des Besitzers: „Spieler sollen die Teamkiste erweitern können, höchstens
     * zwei Seiten mit 3 Reihen, die 4. für die Knöpfe“): nur der Teamchef, bezahlt aus der Teamkasse.
     */
    public synchronized String expandStorage(Player p) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.canManage(p.getUniqueId())) return "Nur Chef und Offiziere können das Lager erweitern.";
        long cost = expandCost(t);
        if (cost < 0) return "Das Team-Lager ist schon voll ausgebaut (zwei Seiten).";
        if (t.bank < cost) return "In der Teamkasse fehlen " + Msg.coins(cost - t.bank) + "$ (Preis " + Msg.coins(cost) + "$). Einzahlen: /team bank <Betrag>";
        syncStorage(t);
        t.bank -= cost;
        t.extraRows++;
        save();
        for (int pg = 0; pg < PAGES; pg++) if (t.pages[pg] != null) renderPage(t, pg);
        reopenAfterExpand(t);
        for (UUID m : t.members) {
            Player q = Bukkit.getPlayer(m);
            // ab der 4. Reihe liegt die neue Reihe auf Seite 2: dazusagen, sonst wirkt der Kauf wie verpufft (Bug-Meldung 14.12.2026)
            if (q != null) Msg.send(q, "<gold>Team-Lager erweitert: <white>" + storageRows(t) + " von 6 Reihen</white> <gray>("
                    + Msg.coins(cost) + "$ aus der Teamkasse)." + (storageRows(t) > 3 ? " <yellow>Die neue Reihe ist auf Seite 2." : ""));
        }
        return null;
    }

    /**
     * Nach dem Erweitern alle offenen Lager-Seiten schließen und auf der Seite mit der neuen Reihe wieder öffnen
     * (Bug-Meldung 14.12.2026: „gekaufte Upgrades werden nicht freigeschaltet“; die 4. Reihe liegt auf Seite 2, die
     * offene Seite 1 zeigte sie nicht und behielt den alten Titel).
     */
    private void reopenAfterExpand(Team t) {
        List<Player> viewers = new ArrayList<>();
        for (Inventory inv : t.pages) {
            if (inv == null) continue;
            for (var v : new ArrayList<>(inv.getViewers())) if (v instanceof Player p) viewers.add(p);
        }
        if (viewers.isEmpty()) return;
        int page = Math.min(PAGES - 1, (storageRows(t) - 1) / 3);
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            for (Player p : viewers) if (p.isOnline()) p.closeInventory();
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                synchronized (TeamService.this) {
                    syncStorage(t);
                    for (int pg = 0; pg < PAGES; pg++) if (t.pages[pg] != null && t.pages[pg].getViewers().isEmpty()) t.pages[pg] = null;
                }
                for (Player p : viewers) {
                    if (p.isOnline() && of(p.getUniqueId()) == t) openStorage(p, page);
                }
            });
        });
    }

    /** Team-XP für ein Mitglied (z. B. aktive Spielzeit). Aufstiege werden dem Team gemeldet. */
    public synchronized void addXp(UUID member, long amount) {
        Team t = of(member);
        if (t == null || amount <= 0) return;
        int before = level(t);
        int rowsBefore = storageRows(t);
        // wächst das Lager durch den Aufstieg, erst den offenen Inhalt sichern (wie beim Kauf einer Reihe)
        t.xp += amount;
        boolean grows = storageRows(t) > rowsBefore;
        if (grows) {
            t.xp -= amount;
            syncStorage(t);
            t.xp += amount;
        }
        int after = level(t);
        if (grows) {
            // Sperrscheiben der neuen Reihe durch echten Lagerplatz ersetzen (waren sonst herausnehmbar)
            for (int pg = 0; pg < PAGES; pg++) if (t.pages[pg] != null) renderPage(t, pg);
        }
        if (after > before) {
            for (UUID m : t.members) {
                Player p = Bukkit.getPlayer(m);
                if (p != null) Msg.send(p, "<gold><b>Team-Level " + after + "!</b> <gray>Jetzt " + maxMembers(t) + " Plätze, "
                        + homeLimit(t) + " Team-Homes, Lager mit " + storageRows(t) + " Reihen.");
            }
        }
    }

    public String create(Player p, String rawName) {
        UUID id = p.getUniqueId();
        if (of(id) != null) return "Du bist schon in einem Team.";
        String name = clean(rawName);
        if (name.length() < 3) return "Teamname: mindestens 3 Zeichen (Buchstaben, Zahlen, _).";
        String mode = mode(id);
        if (teams.containsKey(mode + "|" + name)) return "Dieser Teamname ist in diesem Modus vergeben.";
        long cost = plugin.getConfig().getLong("team.create-cost", 1000);
        if (!plugin.economy().withdraw(id, cost)) {
            return "Gründen kostet " + Msg.coins(cost) + "$.";
        }
        Team t = new Team(mode, name, id);
        teams.put(key(t), t);
        memberOf.put(mkey(id), key(t));
        save();
        return null;
    }

    public String invite(Player inviter, Player target) {
        Team t = of(inviter.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.canManage(inviter.getUniqueId())) return "Nur Chef und Offiziere können einladen.";
        if (target.equals(inviter)) return "Du kannst dich nicht selbst einladen.";
        if (!mode(target.getUniqueId()).equals(t.mode)) return "Dieser Spieler ist gerade in einem anderen Modus.";
        if (of(target.getUniqueId()) != null) return "Dieser Spieler ist schon in einem Team.";
        if (!plugin.playerSettings().get(target.getUniqueId(), "team.invites")
                && !plugin.friends().areFriends(inviter.getUniqueId(), target.getUniqueId())) {
            return target.getName() + " nimmt gerade keine Team-Anfragen an.";
        }
        if (t.members.size() >= maxMembers(t)) return "Dein Team ist voll.";
        invites.put(mkey(target.getUniqueId()), key(t));
        return null;
    }

    public String accept(UUID id) {
        if (of(id) != null) return "Du bist schon in einem Team.";
        String tk = invites.remove(mkey(id));
        if (tk == null) return "Keine offene Einladung.";
        Team t = teams.get(tk);
        if (t == null) return "Dieses Team existiert nicht mehr.";
        if (t.members.size() >= maxMembers(t)) return "Das Team ist inzwischen voll.";
        t.members.add(id);
        memberOf.put(mkey(id), tk);
        save();
        return null;
    }

    public String leave(UUID id) {
        Team t = of(id);
        if (t == null) return "Du hast kein Team.";
        t.members.remove(id);
        t.officers.remove(id);
        memberOf.remove(mkey(id));
        if (t.members.isEmpty()) {
            payOut(t, id);
            teams.remove(key(t));
        } else if (t.leader.equals(id)) {
            // ein Offizier wird zuerst Chef, sonst das älteste Mitglied
            t.leader = t.officers.isEmpty() ? t.members.iterator().next() : t.officers.iterator().next();
            t.officers.remove(t.leader);
        }
        save();
        return null;
    }

    public String disband(Player p) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.leader.equals(p.getUniqueId())) return "Nur der Teamchef kann das Team auflösen.";
        payOut(t, p.getUniqueId());
        for (UUID m : t.members) memberOf.remove(t.mode + "|" + m);
        teams.remove(key(t));
        save();
        return null;
    }

    /** Kasse und Lager eines aufgelösten Teams gehen an den, der es auflöst (bzw. als Letzter geht). */
    private void payOut(Team t, UUID to) {
        if (t.bank > 0) plugin.modes().depositIn(to, t.mode, t.bank);
        t.bank = 0;
        for (Inventory inv : t.pages) {
            if (inv == null) continue;
            for (org.bukkit.entity.HumanEntity v : List.copyOf(inv.getViewers())) v.closeInventory();
        }
        syncStorage(t);
        for (ItemStack it : t.storage) if (it != null && !it.getType().isAir()) plugin.modes().abholboxIn(to, t.mode, it);
        t.storage = new ItemStack[54];
    }

    public String setHome(Player p) {
        return setHome(p, "home");
    }

    public String setHome(Player p, String rawName) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        String name = clean(rawName).toLowerCase();
        if (name.isEmpty()) name = "home";
        if (!t.homes.containsKey(name) && t.homes.size() >= homeLimit(t)) {
            return "Euer Team-Level erlaubt " + homeLimit(t) + " Team-Home(s). Lösch eins oder steigt im Level auf.";
        }
        String blocked = plugin.homes().blockedReason(p.getLocation());
        if (blocked != null) return blocked;
        t.homes.put(name, Locs.serialize(p.getLocation()));
        save();
        return null;
    }

    public String delHome(Player p, String rawName) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (t.homes.remove(clean(rawName).toLowerCase()) == null) return "Dieses Team-Home gibt es nicht.";
        save();
        return null;
    }

    public Location homeOf(UUID id) {
        Team t = of(id);
        if (t == null || t.homes.isEmpty()) return null;
        return homeOf(id, t.homes.containsKey("home") ? "home" : t.homes.keySet().iterator().next());
    }

    public Location homeOf(UUID id, String name) {
        Team t = of(id);
        if (t == null) return null;
        String raw = t.homes.get(clean(name).toLowerCase());
        return raw == null ? null : Locs.parse(raw);
    }

    /** Abheben aus der Kasse (nur Teamchef). */
    public String withdraw(Player p, long amount) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.leader.equals(p.getUniqueId())) return "Nur der Teamchef kann abheben.";
        if (amount <= 0 || amount > t.bank) return "In der Kasse sind " + Msg.coins(t.bank) + "$.";
        t.bank -= amount;
        plugin.economy().deposit(p.getUniqueId(), amount);
        save();
        return null;
    }

    /** Mitglied entfernen (nur Teamchef). */
    public String kick(Player p, UUID target) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.canManage(p.getUniqueId())) return "Nur Chef und Offiziere können Mitglieder entfernen.";
        if (target.equals(p.getUniqueId())) return "Du kannst dich nicht selbst entfernen.";
        if (!t.leader.equals(p.getUniqueId()) && t.canManage(target)) return "Offiziere können nur normale Mitglieder entfernen.";
        if (!t.members.remove(target)) return "Dieser Spieler ist nicht in deinem Team.";
        t.officers.remove(target);
        memberOf.remove(t.mode + "|" + target);
        Player kicked = Bukkit.getPlayer(target);
        if (kicked != null) {
            for (Inventory inv : t.pages) if (inv != null && inv.getViewers().contains(kicked)) kicked.closeInventory();
            Msg.send(kicked, "<red>Du wurdest aus dem Team " + t.name + " entfernt.");
        }
        save();
        return null;
    }

    /**
     * Rolle vergeben (nur Chef, Luca 19.12.2026): "offizier", "mitglied" oder "chef" (Chef-Rolle übergeben, der alte Chef
     * wird Offizier). Fehlermeldung oder null.
     */
    public synchronized String setRole(Player p, UUID target, String role) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.leader.equals(p.getUniqueId())) return "Nur der Teamchef kann Rollen vergeben.";
        if (!t.members.contains(target)) return "Dieser Spieler ist nicht in deinem Team.";
        if (target.equals(p.getUniqueId())) return "Deine eigene Rolle kannst du nicht ändern.";
        switch (role.toLowerCase(java.util.Locale.ROOT)) {
            case "offizier", "officer", "vize" -> t.officers.add(target);
            case "mitglied", "member" -> t.officers.remove(target);
            case "chef", "leader", "anführer" -> {
                t.officers.remove(target);
                t.officers.add(t.leader);
                t.leader = target;
            }
            default -> { return "Rollen: offizier, mitglied oder chef."; }
        }
        save();
        Player q = Bukkit.getPlayer(target);
        if (q != null) Msg.send(q, "<gold>Deine Rolle im Team " + t.name + ": <white>" + t.role(target));
        return null;
    }

    /** Team-Lager öffnen (alle Mitglieder, nur im Modus des Teams), erste Seite. */
    public String openStorage(Player p) {
        return openStorage(p, 0);
    }

    /** Seite (0 oder 1) des Team-Lagers öffnen. */
    public synchronized String openStorage(Player p, int page) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        int pg = Math.max(0, Math.min(PAGES - 1, page));
        if (pg == 1 && storageRows(t) <= 3) return "Seite 2 gibt es ab der 4. Reihe – erweitere das Lager.";
        if (t.pages[pg] == null) {
            t.pages[pg] = Bukkit.createInventory(new StorageHolder(t, pg), PAGE_SIZE,
                    Msg.parse("<dark_gray>Team-Lager " + t.name + (storageRows(t) > 3 ? " · Seite " + (pg + 1) + "/2" : "")));
            restyle(t.pages[pg], p);
            renderPage(t, pg);
        } else if (restyle(t.pages[pg], p)) {
            syncStorage(t);   // erst den Stand der Zuschauer übernehmen, dann neu füllen
            renderPage(t, pg);
        }
        p.openInventory(t.pages[pg]);
        return null;
    }

    /** Freie Plätze (Index im Lager) sind die ersten storageRows * 9. */
    public boolean unlocked(Team t, int page, int slot) {
        return slot >= 0 && slot < PAGE_SLOTS && page * PAGE_SLOTS + slot < storageRows(t) * 9;
    }

    public static final int INFO_SLOT = 27, PREV_SLOT = 30, NEXT_SLOT = 32, EXPAND_SLOT = 35;

    /**
     * Seite neu füllen: Lagerplätze, gesperrte Plätze, Knopfreihe. Alle Mitglieder teilen sich ein Fenster, darum gibt es
     * die Symbole aus dem Pack nur, wenn alle Zuschauer das Pack haben, und Englisch nur, wenn alle Englisch spielen.
     */
    private void renderPage(Team t, int pg) {
        Inventory inv = t.pages[pg];
        if (inv == null) return;
        StorageHolder h = (StorageHolder) inv.getHolder(false);
        de.kuby.kubyplugins.util.I18n.as(h.english, () -> renderPage(t, pg, inv, h.pack));
    }

    /** Aussehen an die Zuschauer anpassen (joining: kommt gerade dazu, oder null). true = hat sich geändert. */
    private boolean restyle(Inventory inv, Player joining) {
        StorageHolder h = (StorageHolder) inv.getHolder(false);
        List<Player> all = new ArrayList<>();
        for (var v : inv.getViewers()) if (v instanceof Player q) all.add(q);
        if (joining != null) all.add(joining);
        if (all.isEmpty()) return false;
        boolean pack = all.stream().allMatch(plugin.uiPack()::javaPack);
        Player english = all.stream().allMatch(de.kuby.kubyplugins.util.I18n::english) ? all.get(0) : null;
        boolean changed = pack != h.pack || (english == null) != (h.english == null);
        h.pack = pack;
        h.english = english;
        return changed;
    }

    private void renderPage(Team t, int pg, Inventory inv, boolean pack) {
        int rows = storageRows(t);
        long cost = expandCost(t);
        for (int i = 0; i < PAGE_SLOTS; i++) {
            int idx = pg * PAGE_SLOTS + i;
            if (idx < rows * 9) {
                ItemStack cur = inv.getItem(i);
                if (cur == null || isLockItem(cur)) inv.setItem(i, t.storage[idx]);
            } else {
                inv.setItem(i, Items.button(pack, "schloss", Material.GRAY_STAINED_GLASS_PANE, "<gray>Gesperrter Platz",
                        cost < 0 ? List.of() : List.of("<dark_gray>Erweitern: Knopf unten rechts", "<dark_gray>Nächste Reihe: <yellow>" + Msg.coins(cost) + "$")));
            }
        }
        for (int i = PAGE_SLOTS; i < PAGE_SIZE; i++) inv.setItem(i, Items.blocked(pack));
        inv.setItem(INFO_SLOT, Items.button(pack, "info", Material.CHEST, "<gold>Team-Lager " + t.name, List.of(
                "<gray>Reihen: <white>" + rows + " von 6", "<gray>Seite: <white>" + (pg + 1) + (rows > 3 ? " von 2" : ""),
                "<gray>Teamkasse: <yellow>" + Msg.coins(t.bank) + "$")));
        if (pg == 1) inv.setItem(PREV_SLOT, Items.button(pack, "links", Material.ARROW, "<yellow>‹ Seite 1", List.of("<gray>Zur ersten Seite")));
        if (pg == 0) inv.setItem(NEXT_SLOT, rows > 3
                ? Items.button(pack, "rechts", Material.ARROW, "<yellow>Seite 2 ›", List.of("<gray>Zur zweiten Seite"))
                : Items.button(pack, "rechts_grau", Material.GRAY_DYE, "<gray>Seite 2 gesperrt", List.of("<dark_gray>Ab der 4. Reihe")));
        inv.setItem(EXPAND_SLOT, cost < 0
                ? Items.button(pack, "stern", Material.NETHER_STAR, "<gold>Voll ausgebaut", List.of("<gray>Zwei Seiten mit je 3 Reihen"))
                : Items.button(pack, "ausbauen", Material.ANVIL, "<green>Lager erweitern: +1 Reihe", List.of(
                "<gray>Kosten: <yellow>" + Msg.coins(cost) + "$ <gray>aus der Teamkasse", "<gray>In der Kasse: <white>" + Msg.coins(t.bank) + "$",
                rows == 3 ? "<aqua>Die 4. Reihe öffnet Seite 2" : "<gray>Danach " + (rows + 1) + " von 6 Reihen", "", "<yellow>Klick (nur Chef und Offiziere)")));
    }

    private static boolean isLockItem(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return false;
        var meta = it.getItemMeta();
        if (it.getType() == Material.PAPER) return meta.hasItemModel() && meta.getItemModel().toString().equals("kuby:truhe/schloss");
        return (it.getType() == Material.GRAY_STAINED_GLASS_PANE || it.getType() == Material.BLACK_STAINED_GLASS_PANE) && meta.hasDisplayName();
    }

    /** Lager-Inhalt aus den offenen Seiten übernehmen (nur freie Plätze; Knöpfe und Sperren nicht). */
    private void syncStorage(Team t) {
        for (int pg = 0; pg < PAGES; pg++) {
            Inventory inv = t.pages[pg];
            if (inv == null) continue;
            for (int i = 0; i < PAGE_SLOTS; i++) {
                int idx = pg * PAGE_SLOTS + i;
                if (unlocked(t, pg, i)) t.storage[idx] = inv.getItem(i);
            }
        }
    }

    /** Beim Schließen einer Seite: übernehmen und speichern; ohne Zuschauer die Seite verwerfen (nächstes Öffnen neu). */
    public synchronized void storageClosed(Team t) {
        syncStorage(t);
        save();
        // Seiten ohne Zuschauer verwerfen: beim nächsten Öffnen frisch (Titel „Seite 1/2“ nach dem Erweitern)
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            synchronized (TeamService.this) {
                for (int pg = 0; pg < PAGES; pg++) {
                    Inventory inv = t.pages[pg];
                    if (inv == null) continue;
                    if (inv.getViewers().isEmpty()) {
                        syncStorage(t);
                        t.pages[pg] = null;
                    } else if (restyle(inv, null)) {
                        syncStorage(t);
                        renderPage(t, pg);
                    }
                }
            }
        });
    }

    /** Klick auf einen Knopf der Knopfreihe. */
    public void storageButton(Player p, Team t, int page, int slot) {
        switch (slot) {
            case PREV_SLOT -> {
                if (page == 1) flip(p, t, 0);
            }
            case NEXT_SLOT -> {
                if (page == 0) {
                    if (storageRows(t) > 3) flip(p, t, 1);
                    else Msg.send(p, "<gray>Seite 2 gibt es ab der 4. Reihe. Erweitern: der Knopf unten rechts.");
                }
            }
            case EXPAND_SLOT -> {
                String err = expandStorage(p);
                if (err != null) {
                    Msg.send(p, "<red>" + err);
                    p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
                } else {
                    p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_ANVIL_USE, 0.6f, 1.3f);
                    // Titel zeigt jetzt „Seite 1/2“: Seiten neu anlegen, wenn niemand mehr drin ist
                }
            }
            default -> {
            }
        }
    }

    private void flip(Player p, Team t, int page) {
        syncStorage(t);
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            String err = openStorage(p, page);
            if (err != null) Msg.send(p, "<red>" + err);
            else p.playSound(p.getLocation(), org.bukkit.Sound.ITEM_BOOK_PAGE_TURN, 0.7f, 1.1f);
        });
    }

    /** Geld direkt in die Teamkasse (XP-Shop), ohne es dem Spieler abzuziehen. Fehlermeldung oder null. */
    public synchronized String addToBank(UUID player, long amount) {
        Team t = of(player);
        if (t == null) return "Du hast kein Team.";
        if (amount <= 0) return "Ungültiger Betrag.";
        t.bank += amount;
        save();
        return null;
    }

    public String deposit(Player p, long amount) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (amount <= 0) return "Ungültiger Betrag.";
        if (!plugin.economy().withdraw(p.getUniqueId(), amount)) return "Nicht genug$.";
        t.bank += amount;
        save();
        return null;
    }

    /** Verbündet das eigene Team mit einem anderen im selben Modus. Nur der Teamchef kann das. */
    public synchronized String ally(Player p, String otherName) {
        Team t = of(p.getUniqueId());
        if (t == null) return "Du hast kein Team.";
        if (!t.leader.equals(p.getUniqueId())) return "Nur der Teamchef kann Allianzen schließen.";
        Team other = teams.get(t.mode + "|" + clean(otherName));
        if (other == null) return "Dieses Team gibt es nicht.";
        if (other == t) return "Du kannst nicht mit dir selbst verbündet sein.";
        allies.computeIfAbsent(key(t), k -> new HashSet<>()).add(key(other));
        allies.computeIfAbsent(key(other), k -> new HashSet<>()).add(key(t));
        save();
        return null;
    }

    public synchronized boolean areAllied(Team a, Team b) {
        if (a == null || b == null) return false;
        return allies.getOrDefault(key(a), Set.of()).contains(key(b));
    }

    public synchronized List<Team> all() {
        return new ArrayList<>(teams.values());
    }

    /** Admin: Team ohne Rückfrage auflösen. */
    public synchronized String adminDisband(Team t) {
        if (teams.remove(key(t)) == null) return "Team nicht gefunden.";
        // Kasse und Lager gehen an den Leiter, wie beim Auflösen durch den Spieler (waren sonst weg)
        payOut(t, t.leader);
        for (UUID m : t.members) memberOf.remove(t.mode + "|" + m);
        save();
        return null;
    }

    /** Sammelt das Schreiben (siehe LazySave): viele Änderungen kurz nacheinander schreiben die Datei nur einmal. */
    private final LazySave lazy = new LazySave(this::writeNow);

    public void save() {
        lazy.mark();
    }

    private synchronized void writeNow() {
        YamlConfiguration out = new YamlConfiguration();
        for (Team t : teams.values()) {
            String k = key(t);
            out.set(k + ".leader", t.leader.toString());
            out.set(k + ".members", t.members.stream().map(UUID::toString).toList());
            out.set(k + ".officers", t.officers.stream().map(UUID::toString).toList());
            for (Map.Entry<String, String> h : t.homes.entrySet()) out.set(k + ".homes." + h.getKey(), h.getValue());
            out.set(k + ".bank", t.bank);
            out.set(k + ".xp", t.xp);
            syncStorage(t);
            ItemStack[] content = t.storage;
            for (int i = 0; i < content.length; i++) {
                if (content[i] != null && !content[i].getType().isAir()) out.set(k + ".storage." + i, content[i]);
            }
            if (t.extraRows > 0) out.set(k + ".lager-reihen", t.extraRows);
            out.set(k + ".allies", List.copyOf(allies.getOrDefault(k, Set.of())));
        }
        try {
            plugin.getDataFolder().mkdirs();
            out.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("teams.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    private static String clean(String name) {
        String clean = name.replaceAll("[^A-Za-z0-9_]", "");
        return clean.substring(0, Math.min(16, clean.length()));
    }
}
