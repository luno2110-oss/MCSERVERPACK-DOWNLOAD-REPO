package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * LuckPerms-Anbindung (v2.07, Wunsch des Besitzers: „unser Plugin mit LuckPerms zusammen nutzen, wegen Ränge usw.“).
 *
 * <p>Kuby erkennt Ränge über {@code group.<rang>} (setzt LuckPerms für jede Gruppe, auch geerbte) oder
 * {@code kuby.rank.<rang>}; Team-Rollen über {@code kuby.admin}, {@code kuby.support.team}, {@code kuby.staff}. Dieser
 * Dienst legt alle dazu passenden Gruppen in LuckPerms an: Spieler-Ränge im SMP (VIP bis Legend) und in Survival (Platin
 * bis Netherit) als Ketten mit Vererbung, Beta-Tester, Media und das Team (Supporter bis Owner) mit Gewicht, Anzeigename,
 * Präfix und Rechten. Läuft über die normalen LuckPerms-Befehle der Konsole (keine feste Abhängigkeit). Beim Start
 * werden fehlende Gruppen automatisch angelegt ({@code luckperms.automatisch}), bestehende bleiben unverändert;
 * {@code /kp luckperms einrichten} setzt alle Werte erneut.
 *
 * <p>Gruppen stehen in {@code luckperms.gruppen} der Config (eine Zeile je Gruppe):
 * {@code name;gewicht;eltern;anzeige;präfix;recht,recht,…}.
 */
public final class LuckPermsSetup {

    /** Gruppe: Name, Gewicht, Eltern (leer = keine), Anzeigename, Präfix (Farbcodes mit &amp;), Rechte. */
    public record Group(String name, int weight, String parent, String display, String prefix, List<String> perms) {}

    /** Standard, wenn luckperms.gruppen fehlt. */
    static final List<String> DEFAULTS = List.of(
            "beta;5;;Beta-Tester;&b&lBETA &r;kuby.beta",
            "vip;10;;VIP;&e&lVIP &r;kuby.rank.vip",
            "ultimate;20;vip;Ultimate;&b&lULTIMATE &r;kuby.rank.ultimate",
            "warrior;30;ultimate;Warrior;&c&lWARRIOR &r;kuby.rank.warrior",
            "legend;40;warrior;Legend;&6&lLEGEND &r;kuby.rank.legend,kuby.gluecksrad.vip",
            "platin;11;;Platin;&7&lPLATIN &r;kuby.rank.platin",
            "diamant;21;platin;Diamant;&b&lDIAMANT &r;kuby.rank.diamant",
            "smaragd;31;diamant;Smaragd;&a&lSMARAGD &r;kuby.rank.smaragd",
            "netherit;41;smaragd;Netherit;&5&lNETHERIT &r;kuby.rank.netherit",
            "media;50;;Media;&d&lMEDIA &r;kuby.media",
            "builder;60;;Builder;&2&lBUILDER &r;kuby.hub.edit,worldedit.*",
            "supporter;70;;Supporter;&9&lSUPPORT &r;kuby.staff,kuby.report.see",
            "moderator;80;supporter;Moderator;&a&lMOD &r;kuby.support.team,kuby.alerts.see,kuby.alts.see",
            "admin;90;moderator;Admin;&c&lADMIN &r;kuby.admin,kuby.hub.edit",
            "owner;100;admin;Owner;&4&lOWNER &r;*");

    private final KubyPlugins plugin;

    public LuckPermsSetup(KubyPlugins plugin) {
        this.plugin = plugin;
        if (plugin.getConfig().getBoolean("luckperms.automatisch", true)) {
            // nach dem Start, wenn LuckPerms seine Gruppen geladen hat
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (!installed()) return;
                List<Group> missing = new ArrayList<>();
                for (Group g : groups()) if (!exists(g.name())) missing.add(g);
                if (missing.isEmpty()) return;
                plugin.getLogger().info("LuckPerms: lege " + missing.size() + " fehlende Kuby-Gruppen an (" + names(missing) + ")");
                apply(missing, Bukkit.getConsoleSender());
            }, 20L * 15);
        }
    }

    public boolean installed() {
        return Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
    }

    /** Gruppen aus der Config (oder Standard). Kaputte Zeilen werden übersprungen. */
    public List<Group> groups() {
        List<String> raw = plugin.getConfig().getStringList("luckperms.gruppen");
        if (raw.isEmpty()) raw = DEFAULTS;
        return parse(raw);
    }

    static List<Group> parse(List<String> raw) {
        List<Group> out = new ArrayList<>();
        for (String line : raw) {
            String[] f = line.split(";", -1);
            if (f.length < 6 || !f[0].matches("[a-z0-9_-]+")) continue;
            int w;
            try {
                w = Integer.parseInt(f[1].trim());
            } catch (NumberFormatException e) {
                continue;
            }
            List<String> perms = new ArrayList<>();
            for (String pm : f[5].split(",")) if (!pm.isBlank()) perms.add(pm.trim());
            out.add(new Group(f[0].trim().toLowerCase(Locale.ROOT), w, f[2].trim().toLowerCase(Locale.ROOT), f[3].trim(), f[4], perms));
        }
        return out;
    }

    /** Gibt es die Gruppe in LuckPerms (über die LuckPerms-API, ohne feste Abhängigkeit)? */
    public boolean exists(String group) {
        try {
            Class<?> prov = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object lp = prov.getMethod("get").invoke(null);
            Object gm = lp.getClass().getMethod("getGroupManager").invoke(lp);
            Object g = gm.getClass().getMethod("getGroup", String.class).invoke(gm, group);
            return g != null;
        } catch (Throwable e) {
            return false;
        }
    }

    /** LuckPerms-Befehle für eine Gruppe (öffentlich für den Selbsttest). */
    public static List<String> commands(Group g) {
        List<String> c = new ArrayList<>();
        c.add("lp creategroup " + g.name());
        c.add("lp group " + g.name() + " setweight " + g.weight());
        if (!g.display().isEmpty()) c.add("lp group " + g.name() + " setdisplayname " + g.display().replace(" ", "_"));
        if (!g.parent().isEmpty()) c.add("lp group " + g.name() + " parent add " + g.parent());
        if (!g.prefix().isEmpty()) {
            c.add("lp group " + g.name() + " meta removeprefix " + g.weight());
            c.add("lp group " + g.name() + " meta setprefix " + g.weight() + " \"" + g.prefix().replace("\"", "") + "\"");
        }
        for (String pm : g.perms()) c.add("lp group " + g.name() + " permission set " + pm + " true");
        return c;
    }

    /** Befehle nacheinander in die Konsole geben (LuckPerms arbeitet sie der Reihe nach ab). */
    private void apply(List<Group> gs, CommandSender report) {
        List<String> all = new ArrayList<>();
        // erst alle Gruppen anlegen, dann Eltern setzen (Eltern müssen existieren)
        for (Group g : gs) all.add("lp creategroup " + g.name());
        for (Group g : gs) for (String c : commands(g)) if (!c.startsWith("lp creategroup")) all.add(c);
        int[] i = {0};
        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            for (int k = 0; k < 8 && i[0] < all.size(); k++) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), all.get(i[0]++));
            if (i[0] >= all.size()) {
                task.cancel();
                if (report instanceof Player p && p.isOnline()) {
                    Msg.send(p, "<green>LuckPerms: " + gs.size() + " Gruppen eingerichtet (" + all.size() + " Befehle). <gray>Prüfen: <yellow>/lp listgroups");
                }
            }
        }, 1L, 2L);
    }

    private static String names(List<Group> gs) {
        StringBuilder sb = new StringBuilder();
        for (Group g : gs) sb.append(sb.length() == 0 ? "" : ", ").append(g.name());
        return sb.toString();
    }

    /** /kp luckperms [einrichten|befehle] */
    public void admin(Player p, String[] args) {
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        List<Group> gs = groups();
        switch (sub) {
            case "einrichten", "setup" -> {
                if (!installed()) {
                    Msg.send(p, "<red>LuckPerms ist nicht installiert. <gray>LuckPerms-Bukkit in plugins/ legen und neu starten.");
                    return;
                }
                Msg.send(p, "<gray>Richte " + gs.size() + " Gruppen in LuckPerms ein …");
                apply(gs, p);
            }
            case "befehle" -> {
                Msg.send(p, "<gold>LuckPerms-Befehle für alle Kuby-Gruppen <gray>(stehen auch im Server-Log):");
                for (Group g : gs) for (String c : commands(g)) {
                    plugin.getLogger().info(c);
                    Msg.send(p, "<white>/" + Msg.escape(c));
                }
            }
            default -> {
                boolean on = installed();
                Msg.send(p, "<gold>LuckPerms: " + (on ? "<green>installiert" : "<red>nicht installiert")
                        + " <gray>· automatisch einrichten: " + (plugin.getConfig().getBoolean("luckperms.automatisch", true) ? "an" : "aus"));
                for (Group g : gs) {
                    String state = !on ? "<gray>?" : exists(g.name()) ? "<green>✔" : "<red>fehlt";
                    Msg.send(p, state + " <white>" + g.name() + " <dark_gray>· Gewicht " + g.weight() + (g.parent().isEmpty() ? "" : " · erbt " + g.parent())
                            + " · <gray>" + String.join(", ", g.perms()));
                }
                Msg.send(p, "<gray>Einrichten: <yellow>/kp luckperms einrichten <gray>· Befehle zeigen: <yellow>/kp luckperms befehle"
                        + " <gray>· Rang geben: <yellow>/lp user <Name> parent add <gruppe>");
            }
        }
    }

    /** Selbsttest: Standard-Gruppen lesbar, Eltern existieren, keine doppelten Namen, Rang-Ketten wie in der Config. */
    public List<String> selfTest() {
        List<String> err = new ArrayList<>();
        List<Group> gs = groups();
        java.util.Set<String> names = new java.util.HashSet<>();
        for (Group g : gs) if (!names.add(g.name())) err.add("Gruppe doppelt: " + g.name());
        for (Group g : gs) if (!g.parent().isEmpty() && !names.contains(g.parent())) err.add(g.name() + " erbt von unbekannter Gruppe " + g.parent());
        for (String r : plugin.getConfig().getStringList("ranks.order")) if (!names.contains(r)) err.add("Rang " + r + " (ranks.order) fehlt in luckperms.gruppen");
        for (String r : plugin.getConfig().getStringList("homes.survival.ranks")) if (!names.contains(r)) err.add("Rang " + r + " (homes.survival.ranks) fehlt");
        if (!names.contains("admin")) err.add("Gruppe admin fehlt");
        if (parse(DEFAULTS).size() != DEFAULTS.size()) err.add("Standard-Gruppen nicht lesbar");
        return err;
    }
}
