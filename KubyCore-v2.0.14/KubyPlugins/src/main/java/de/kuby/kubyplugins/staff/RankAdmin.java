package de.kuby.kubyplugins.staff;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.LuckPermsSetup;
import de.kuby.kubyplugins.staff.KadminScreens.Btn;
import de.kuby.kubyplugins.staff.KadminScreens.Page;
import de.kuby.kubyplugins.staff.KadminScreens.Row;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Rang-Verwaltung im Kadmin (v2.07, Wunsch des Besitzers: „ein Admin-Menü, wo ich Kontrolle über die Ränge habe“).
 * Unter der Haube LuckPerms: Spieler-Ränge (SMP VIP bis Legend, Survival Platin bis Netherit), Sonder-Gruppen (Beta,
 * Media, Builder) und Team (Supporter bis Owner) geben, auf 30 Tage geben oder entfernen. In einer Rang-Kette ersetzt
 * ein neuer Rang den alten (aus VIP wird Legend, nicht beides). Admin und Owner vergeben nur Owner oder OP.
 *
 * <p>Welche Gruppen ein Spieler direkt hat (auch offline, mit Ablaufzeit), liest die LuckPerms-API per Reflexion
 * (keine feste Abhängigkeit). Geändert wird über die normalen {@code lp user … parent …}-Befehle der Konsole.
 */
public final class RankAdmin {

    /** Ketten: ein neuer Rang ersetzt die anderen derselben Kette. */
    static final List<List<String>> CHAINS = List.of(
            List.of("vip", "ultimate", "warrior", "legend"),
            List.of("platin", "diamant", "smaragd", "netherit"),
            List.of("supporter", "moderator", "admin", "owner"));
    /** Abschnitte der Spieler-Seite: Titel, Gruppen. */
    static final List<Map.Entry<String, List<String>>> SECTIONS = List.of(
            Map.entry("SMP-Rang", CHAINS.get(0)),
            Map.entry("Survival-Rang", CHAINS.get(1)),
            Map.entry("Sonder", List.of("beta", "media", "builder")),
            Map.entry("Team", CHAINS.get(2)));
    static final List<String> OWNER_ONLY = List.of("admin", "owner");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.of("Europe/Berlin"));

    /** Direkte Gruppe eines Spielers: Name, Ablauf (null = dauerhaft). */
    public record Member(String group, Instant expiry) {}

    private final KubyPlugins plugin;
    private final KadminScreens screens;
    private final Map<UUID, Integer> page = new HashMap<>();

    public RankAdmin(KubyPlugins plugin, KadminScreens screens) {
        this.plugin = plugin;
        this.screens = screens;
    }

    private LuckPermsSetup lp() {
        return plugin.luckPerms();
    }

    private void back(Player p) {
        if (plugin.staffMenus() != null) plugin.staffMenus().kadmin(p);
    }

    // =================================================================================================================
    // Übersicht: Spieler online
    // =================================================================================================================

    public void open(Player p) {
        open(p, page.getOrDefault(p.getUniqueId(), 0));
    }

    public void open(Player p, int pg) {
        boolean on = lp() != null && lp().installed();
        List<LuckPermsSetup.Group> gs = lp() == null ? List.of() : lp().groups();
        List<Row> rows = new ArrayList<>();
        if (on) {
            List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
            online.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
            for (Player o : online) {
                rows.add(new Row(Material.PLAYER_HEAD, o.getName(), null, summary(o, gs), top(o, gs), color(top(o, gs), gs),
                        List.of(new Btn("Ränge", true, pl -> player(pl, o.getUniqueId(), o.getName()), "Ränge von " + o.getName())),
                        pl -> player(pl, o.getUniqueId(), o.getName()), "Ränge von " + o.getName()));
            }
        }
        List<Btn> topBtns = new ArrayList<>();
        topBtns.add(new Btn("Spieler suchen", true, on ? this::search : null, on ? "Auch offline: Name eingeben" : "LuckPerms fehlt"));
        topBtns.add(new Btn("Gruppen", false, on ? this::groups : null, "Alle Gruppen mit Präfix und Rechten"));
        topBtns.add(new Btn("Gruppen einrichten", false, pl -> screens.confirm(pl, "Gruppen neu einrichten",
                "Alle " + gs.size() + " Kuby-Gruppen in LuckPerms neu setzen (Gewicht, Präfix, Rechte)", "Einrichten", q -> {
                    lp().admin(q, new String[]{"luckperms", "einrichten"});
                    open(q);
                }, this::open), "Fehlende Gruppen anlegen, Werte neu setzen"));
        int pages = Math.max(1, (rows.size() + KadminScreens.PER - 1) / KadminScreens.PER);
        int cur = Math.max(0, Math.min(pg, pages - 1));
        page.put(p.getUniqueId(), cur);
        List<Row> slice = rows.subList(Math.min(rows.size(), cur * KadminScreens.PER), Math.min(rows.size(), (cur + 1) * KadminScreens.PER));
        screens.show(p, new Page(KitData.Icon.NAME_TAG, "Ränge", on ? rows.size() + " online · Rang geben, entfernen, auf Zeit"
                : "LuckPerms ist nicht installiert", topBtns, slice, cur, pages,
                cur > 0 ? pl -> open(pl, cur - 1) : null, cur + 1 < pages ? pl -> open(pl, cur + 1) : null, this::back,
                on ? "Niemand online. Mit „Spieler suchen“ auch Offline-Spieler bearbeiten."
                        : "LuckPerms-Bukkit in plugins/ legen und neu starten. Danach legt Kuby die Gruppen selbst an."));
    }

    /** Höchste Gruppe (nach Gewicht), die ein Online-Spieler hat, auch geerbt. */
    static String top(Player o, List<LuckPermsSetup.Group> gs) {
        LuckPermsSetup.Group best = null;
        for (LuckPermsSetup.Group g : gs) {
            if (o.hasPermission("group." + g.name()) && (best == null || g.weight() > best.weight())) best = g;
        }
        return best == null ? "Spieler" : best.display();
    }

    private static String summary(Player o, List<LuckPermsSetup.Group> gs) {
        List<String> chain = new ArrayList<>();
        for (List<String> c : CHAINS) {
            String hit = null;
            for (String g : c) if (o.hasPermission("group." + g)) hit = g;
            if (hit != null) chain.add(display(hit, gs));
        }
        for (String g : List.of("beta", "media", "builder")) if (o.hasPermission("group." + g)) chain.add(display(g, gs));
        return chain.isEmpty() ? "kein Rang" : String.join(" · ", chain);
    }

    static String display(String group, List<LuckPermsSetup.Group> gs) {
        for (LuckPermsSetup.Group g : gs) if (g.name().equals(group)) return g.display().isEmpty() ? group : g.display();
        return group;
    }

    /** Farbe aus dem Präfix (&-Code), sonst gold. */
    static TextColor color(String display, List<LuckPermsSetup.Group> gs) {
        for (LuckPermsSetup.Group g : gs) {
            if (!g.display().equals(display) && !g.name().equals(display)) continue;
            String pre = g.prefix();
            for (int i = 0; i + 1 < pre.length(); i++) {
                if (pre.charAt(i) != '&') continue;
                TextColor c = legacy(pre.charAt(i + 1));
                if (c != null) return c;
            }
        }
        return KadminScreens.GOLD_SOFT;
    }

    private static TextColor legacy(char c) {
        return switch (Character.toLowerCase(c)) {
            case '0' -> TextColor.color(0x555555);
            case '1' -> TextColor.color(0x3B5BFF);
            case '2' -> TextColor.color(0x2EAA3A);
            case '3' -> TextColor.color(0x2AB0B0);
            case '4' -> TextColor.color(0xD02A2A);
            case '5' -> TextColor.color(0xB04ADB);
            case '6' -> TextColor.color(0xFFAA00);
            case '7' -> TextColor.color(0xB8B8B8);
            case '8' -> TextColor.color(0x777777);
            case '9' -> TextColor.color(0x6B7BFF);
            case 'a' -> TextColor.color(0x6BF07A);
            case 'b' -> TextColor.color(0x55FFFF);
            case 'c' -> TextColor.color(0xFF5555);
            case 'd' -> TextColor.color(0xFF77FF);
            case 'e' -> TextColor.color(0xFFFF55);
            case 'f' -> TextColor.color(0xFFFFFF);
            default -> null;
        };
    }

    private void search(Player p) {
        screens.ask(p, "Spieler suchen", "Name (auch offline, muss schon einmal auf dem Server gewesen sein)", "", 16, (pl, name) -> {
            String n = name == null ? "" : name.trim();
            if (n.isEmpty()) {
                open(pl);
                return;
            }
            Player on = Bukkit.getPlayerExact(n);
            if (on != null) {
                player(pl, on.getUniqueId(), on.getName());
                return;
            }
            OfflinePlayer o = Bukkit.getOfflinePlayerIfCached(n);
            if (o == null || !o.hasPlayedBefore()) {
                Sfx.play(plugin, pl, Sfx.Kind.ERROR);
                Msg.send(pl, "<red>Kein Spieler „" + Msg.escape(n) + "“ bekannt.");
                open(pl);
                return;
            }
            player(pl, o.getUniqueId(), o.getName() == null ? n : o.getName());
        }, this::open);
    }

    // =================================================================================================================
    // Ein Spieler: alle Gruppen mit Geben / 30 Tage / Entfernen
    // =================================================================================================================

    public void player(Player p, UUID id, String name) {
        load(id).whenComplete((list, err) -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!p.isOnline()) return;
            if (err != null || list == null) {
                Msg.send(p, "<red>LuckPerms-Daten von " + Msg.escape(name) + " nicht lesbar" + (err == null ? "" : ": " + Msg.escape(String.valueOf(err.getMessage()))));
                open(p);
                return;
            }
            screens.show(p, playerPage(p, id, name, list, lp().groups(), canTeam(p)));
        }));
    }

    static boolean canTeam(Player p) {
        return p.isOp() || p.hasPermission("group.owner");
    }

    /** Seite eines Spielers (öffentlich für den Selbsttest; p null = ohne Klicks). */
    Page playerPage(Player viewer, UUID id, String name, List<Member> direct, List<LuckPermsSetup.Group> gs, boolean team) {
        Map<String, Member> has = new HashMap<>();
        for (Member m : direct) has.put(m.group(), m);
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<String, List<String>> sec : SECTIONS) {
            for (String g : sec.getValue()) {
                if (gs.stream().noneMatch(x -> x.name().equals(g))) continue;
                Member m = has.get(g);
                String inherited = null;
                if (m == null) for (Member d : direct) if (inherits(d.group(), g, gs)) inherited = d.group();
                String sub = sec.getKey() + " · " + (m != null ? (m.expiry() == null ? "hat er dauerhaft" : "bis " + DATE.format(m.expiry()))
                        : inherited != null ? "geerbt über " + display(inherited, gs) : "—");
                boolean locked = OWNER_ONLY.contains(g) && !team;
                List<Btn> bs = new ArrayList<>();
                if (m != null) {
                    bs.add(new Btn("Entfernen", false, locked ? null : pl -> change(pl, id, name, g, "remove", m.expiry() != null),
                            locked ? "Nur der Owner" : display(g, gs) + " entfernen"));
                } else {
                    bs.add(new Btn("30 Tage", false, locked ? null : pl -> change(pl, id, name, g, "temp", false),
                            locked ? "Nur der Owner" : display(g, gs) + " für 30 Tage"));
                    bs.add(new Btn("Geben", true, locked ? null : pl -> {
                        if (sec.getKey().equals("Team")) screens.confirm(pl, display(g, gs) + " geben",
                                name + " bekommt die Team-Rolle " + display(g, gs) + " mit allen Rechten", "Geben",
                                q -> change(q, id, name, g, "add", false), q -> player(q, id, name));
                        else change(pl, id, name, g, "add", false);
                    }, locked ? "Nur der Owner" : display(g, gs) + " dauerhaft geben"));
                }
                rows.add(new Row(m != null ? Material.LIME_DYE : inherited != null ? Material.LIGHT_BLUE_DYE : Material.GRAY_DYE,
                        display(g, gs), m != null || inherited != null ? color(g, gs) : KadminScreens.DIM, sub, null, null, bs, null, null));
            }
        }
        int per = KadminScreens.PER;
        int pages = Math.max(1, (rows.size() + per - 1) / per);
        UUID vid = viewer == null ? null : viewer.getUniqueId();
        int cur = vid == null ? 0 : Math.max(0, Math.min(page.getOrDefault(vid, 0) >= 100 ? page.get(vid) - 100 : 0, pages - 1));
        List<Row> slice = rows.subList(Math.min(rows.size(), cur * per), Math.min(rows.size(), (cur + 1) * per));
        List<Btn> topBtns = List.of(new Btn("Alle Ränge entfernen", false, direct.isEmpty() ? null : pl -> screens.confirm(pl,
                "Alle Ränge entfernen", name + " verliert alle Kuby-Gruppen (" + direct.size() + ")", "Entfernen", q -> {
                    for (Member d : direct) if (!OWNER_ONLY.contains(d.group()) || canTeam(q)) run(q, id, d.group(), "remove", d.expiry() != null);
                    reopen(q, id, name);
                }, q -> player(q, id, name)), "Alle direkten Gruppen weg"));
        return new Page(KitData.Icon.NAME_TAG, name, direct.isEmpty() ? "Keine Kuby-Gruppe · grün = hat er, blau = geerbt"
                : direct.size() + " Gruppen direkt · grün = hat er, blau = geerbt", topBtns, slice, cur, pages,
                cur > 0 ? pl -> {
                    page.put(pl.getUniqueId(), 100 + cur - 1);
                    player(pl, id, name);
                } : null,
                cur + 1 < pages ? pl -> {
                    page.put(pl.getUniqueId(), 100 + cur + 1);
                    player(pl, id, name);
                } : null,
                pl -> {
                    page.put(pl.getUniqueId(), 0);
                    open(pl);
                }, null);
    }

    /** Erbt Gruppe a (über ihre Eltern-Kette) Gruppe b? */
    static boolean inherits(String a, String b, List<LuckPermsSetup.Group> gs) {
        String cur = a;
        for (int guard = 0; guard < 16 && cur != null && !cur.isEmpty(); guard++) {
            String c = cur;
            LuckPermsSetup.Group g = gs.stream().filter(x -> x.name().equals(c)).findFirst().orElse(null);
            if (g == null) return false;
            if (g.parent().equals(b)) return true;
            cur = g.parent();
        }
        return false;
    }

    private void change(Player p, UUID id, String name, String group, String how, boolean temp) {
        if (OWNER_ONLY.contains(group) && !canTeam(p)) {
            Msg.send(p, "<red>Admin und Owner vergibt nur der Owner.");
            return;
        }
        if (id.equals(p.getUniqueId()) && CHAINS.get(2).contains(group)) {
            Msg.send(p, "<red>Deine eigene Team-Rolle änderst du hier nicht (sonst sperrst du dich aus). Das geht über die Konsole.");
            return;
        }
        if (!how.equals("remove")) {
            // in einer Kette ersetzt der neue Rang die anderen
            for (List<String> chain : CHAINS) {
                if (!chain.contains(group)) continue;
                for (String other : chain) {
                    if (other.equals(group) || OWNER_ONLY.contains(other) && !canTeam(p)) continue;
                    run(p, id, other, "remove", false);
                    run(p, id, other, "remove", true);
                }
            }
        }
        run(p, id, group, how, temp);
        String disp = display(group, lp().groups());
        String what = switch (how) {
            case "add" -> name + " ist jetzt " + disp;
            case "temp" -> name + " ist jetzt 30 Tage " + disp;
            default -> name + " ist nicht mehr " + disp;
        };
        Msg.send(p, "<green>" + Msg.escape(what) + ".");
        Sfx.play(plugin, p, how.equals("remove") ? Sfx.Kind.CLICK : Sfx.Kind.SUCCESS);
        plugin.getLogger().info("[Ränge] " + p.getName() + ": " + what);
        if (plugin.staff() != null) plugin.staff().event("info", p.getName() + ": " + what);
        Player t = Bukkit.getPlayer(id);
        if (t != null && !t.equals(p) && !how.equals("remove")) Msg.send(t, "<gold>Du hast jetzt den Rang <white>" + Msg.escape(disp)
                + (how.equals("temp") ? " <gray>(30 Tage)" : "") + "<gold>!");
        reopen(p, id, name);
    }

    private static void run(Player by, UUID id, String group, String how, boolean temp) {
        String cmd = switch (how) {
            case "add" -> "lp user " + id + " parent add " + group;
            case "temp" -> "lp user " + id + " parent addtemp " + group + " 30d accumulate";
            default -> "lp user " + id + " parent " + (temp ? "removetemp " : "remove ") + group;
        };
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    /** LuckPerms speichert im Hintergrund: kurz warten, dann neu zeigen. */
    private void reopen(Player p, UUID id, String name) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) player(p, id, name);
        }, 12L);
    }

    // =================================================================================================================
    // Gruppen-Übersicht
    // =================================================================================================================

    private void groups(Player p) {
        List<LuckPermsSetup.Group> gs = lp().groups();
        List<Row> rows = groupRows(gs, g -> {
            int n = 0;
            for (Player o : Bukkit.getOnlinePlayers()) if (o.hasPermission("group." + g)) n++;
            return n;
        }, g -> lp().exists(g));
        int pg = Math.max(0, page.getOrDefault(p.getUniqueId(), 0) >= 200 ? page.get(p.getUniqueId()) - 200 : 0);
        int pages = Math.max(1, (rows.size() + KadminScreens.PER - 1) / KadminScreens.PER);
        int cur = Math.min(pg, pages - 1);
        List<Row> slice = rows.subList(Math.min(rows.size(), cur * KadminScreens.PER), Math.min(rows.size(), (cur + 1) * KadminScreens.PER));
        screens.show(p, new Page(KitData.Icon.NAME_TAG, "Gruppen", gs.size() + " Kuby-Gruppen · Zahl = online mit dieser Gruppe",
                List.of(), slice, cur, pages,
                cur > 0 ? pl -> {
                    page.put(pl.getUniqueId(), 200 + cur - 1);
                    groups(pl);
                } : null,
                cur + 1 < pages ? pl -> {
                    page.put(pl.getUniqueId(), 200 + cur + 1);
                    groups(pl);
                } : null,
                pl -> {
                    page.put(pl.getUniqueId(), 0);
                    open(pl);
                }, null));
    }

    static List<Row> groupRows(List<LuckPermsSetup.Group> gs, java.util.function.ToIntFunction<String> online,
                               java.util.function.Predicate<String> exists) {
        List<Row> rows = new ArrayList<>();
        List<LuckPermsSetup.Group> sorted = new ArrayList<>(gs);
        sorted.sort(Comparator.comparingInt(LuckPermsSetup.Group::weight).reversed());
        for (LuckPermsSetup.Group g : sorted) {
            boolean ok = exists.test(g.name());
            String sub = (ok ? "Gewicht " + g.weight() : "fehlt in LuckPerms") + (g.parent().isEmpty() ? "" : " · erbt " + display(g.parent(), gs))
                    + " · " + String.join(", ", g.perms());
            rows.add(new Row(ok ? Material.NAME_TAG : Material.BARRIER, g.display() + "  (" + g.name() + ")", color(g.name(), gs), sub,
                    String.valueOf(online.applyAsInt(g.name())), KadminScreens.GRAY, List.of(), null, null));
        }
        return rows;
    }

    // =================================================================================================================
    // LuckPerms-API (Reflexion)
    // =================================================================================================================

    /** Direkte Gruppen (group.x-Knoten mit Wert true) eines Spielers, auch offline. */
    public CompletableFuture<List<Member>> load(UUID id) {
        try {
            ClassLoader cl = Bukkit.getPluginManager().getPlugin("LuckPerms").getClass().getClassLoader();
            Class<?> prov = Class.forName("net.luckperms.api.LuckPermsProvider", true, cl);
            Class<?> lpApi = Class.forName("net.luckperms.api.LuckPerms", true, cl);
            Class<?> um = Class.forName("net.luckperms.api.model.user.UserManager", true, cl);
            Class<?> holder = Class.forName("net.luckperms.api.model.PermissionHolder", true, cl);
            Class<?> node = Class.forName("net.luckperms.api.node.Node", true, cl);
            Object api = prov.getMethod("get").invoke(null);
            Object users = lpApi.getMethod("getUserManager").invoke(api);
            CompletableFuture<?> f = (CompletableFuture<?>) um.getMethod("loadUser", UUID.class).invoke(users, id);
            var getNodes = holder.getMethod("getNodes");
            var getKey = node.getMethod("getKey");
            var getValue = node.getMethod("getValue");
            var getExpiry = node.getMethod("getExpiry");
            return f.thenApply(user -> {
                List<Member> out = new ArrayList<>();
                try {
                    for (Object n : (Collection<?>) getNodes.invoke(user)) {
                        String key = String.valueOf(getKey.invoke(n)).toLowerCase(Locale.ROOT);
                        if (!key.startsWith("group.") || !Boolean.TRUE.equals(getValue.invoke(n))) continue;
                        String g = key.substring(6);
                        if (g.equals("default")) continue;
                        out.add(new Member(g, (Instant) getExpiry.invoke(n)));
                    }
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
                return out;
            });
        } catch (Throwable e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    /** Seiten ohne Spieler und ohne LuckPerms bauen (alle Gruppen, lange Namen, Ablauf, Erben). */
    public static List<Page> samples(KubyPlugins plugin) {
        List<LuckPermsSetup.Group> gs = plugin.luckPerms() == null ? List.of() : plugin.luckPerms().groups();
        RankAdmin r = new RankAdmin(plugin, null);
        List<Member> some = List.of(new Member("legend", null), new Member("beta", Instant.now().plusSeconds(86400L * 30)),
                new Member("moderator", null));
        List<Page> out = new ArrayList<>();
        out.add(r.playerPage(null, UUID.randomUUID(), "W".repeat(16), some, gs, true));
        out.add(r.playerPage(null, UUID.randomUUID(), "Neuling", List.of(), gs, false));
        out.add(new Page(KitData.Icon.NAME_TAG, "Gruppen", gs.size() + " Kuby-Gruppen", List.of(),
                groupRows(gs, g -> 999, g -> !g.equals("media")).subList(0, Math.min(KadminScreens.PER, gs.size())), 0, 2, null, p -> { }, p -> { }, null));
        return out;
    }
}
