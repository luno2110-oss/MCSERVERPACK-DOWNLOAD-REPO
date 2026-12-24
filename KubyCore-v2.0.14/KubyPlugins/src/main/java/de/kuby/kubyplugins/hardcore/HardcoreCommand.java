package de.kuby.kubyplugins.hardcore;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.command.ModeSwitchCommand;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * /hardcore: betritt den Modus (im Modus: zeigt Leben, Sperre und Regeln), /hardcore info zeigt sie überall.
 * Admins: /kp hardcore info|leben|entsperren|reset|streak|minuten|woche|liste.
 */
public final class HardcoreCommand implements TabExecutor {

    private final KubyPlugins plugin;
    private final HardcoreService sv;

    public HardcoreCommand(KubyPlugins plugin, HardcoreService sv) {
        this.plugin = plugin;
        this.sv = sv;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Nur Spieler können diesen Befehl nutzen.");
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        boolean inMode = ModeService.HARDCORE.equals(plugin.modes().modeOf(p.getUniqueId()));
        switch (sub) {
            case "info", "regeln", "leben", "status", "hilfe" -> HardcoreScreen.open(plugin, p);
            case "betreten", "join", "" -> {
                if (inMode) HardcoreScreen.open(plugin, p);
                else ModeSwitchCommand.go(plugin, p, ModeService.HARDCORE);
            }
            default -> Msg.send(p, "<gray>/hardcore <dark_gray>- <gray>betreten · <white>/hardcore info <dark_gray>- <gray>Leben, Sperre und Regeln");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) for (String s : List.of("info", "betreten")) if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
        return out;
    }

    // ---------- Admin: /kp hardcore ... ----------

    private UUID find(Player admin, String name) {
        Player on = Bukkit.getPlayerExact(name);
        if (on != null) return on.getUniqueId();
        OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(name);
        if (off != null) return off.getUniqueId();
        Msg.send(admin, "<red>Spieler " + name + " nicht gefunden.");
        return null;
    }

    private static String nameOf(UUID id) {
        String n = Bukkit.getOfflinePlayer(id).getName();
        return n == null ? id.toString().substring(0, 8) : n;
    }

    private void line(Player admin, UUID id) {
        HardcoreService.View v = sv.view(id);
        Msg.send(admin, "<gray>· <white>" + nameOf(id) + "<gray>: Leben <white>" + v.lives() + " von " + v.maxLives() + "</white>, "
                + (v.banned() ? "<red>gesperrt noch " + HardcoreRules.span(v.banLeft()) : "<green>frei") + "<gray>, Streak <white>" + v.streak()
                + "</white> (Rekord " + v.best() + "), gespielt <white>" + v.minutes() + " von " + v.minMinutes() + " Min</white>, Tode gesamt "
                + v.deathsTotal());
    }

    /** args[0] ist „hardcore“. */
    public void admin(Player p, String[] args) {
        if (!p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur Admins.");
            return;
        }
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (sub.equals("liste") || sub.equals("list")) {
            Map<UUID, HardcoreService.View> all = sv.all();
            Msg.send(p, "<gold>Hardcore SMP: " + all.size() + " Spieler");
            int n = 0;
            for (UUID id : all.keySet()) {
                if (n++ >= 30) {
                    Msg.send(p, "<gray>… und " + (all.size() - 30) + " weitere");
                    break;
                }
                line(p, id);
            }
            return;
        }
        if (sub.isEmpty() || args.length < 3) {
            Msg.send(p, "<gold>Hardcore SMP (Admin)");
            Msg.send(p, "<white>/kp hardcore info <Spieler> <gray>Leben, Sperre, Streak");
            Msg.send(p, "<white>/kp hardcore leben <Spieler> <Zahl> <gray>Leben setzen");
            Msg.send(p, "<white>/kp hardcore entsperren <Spieler> <gray>Sperre aufheben");
            Msg.send(p, "<white>/kp hardcore reset <Spieler> [alles] <gray>volle Leben, keine Sperre (alles: auch Streak)");
            Msg.send(p, "<white>/kp hardcore streak <Spieler> <Zahl> <gray>· <white>minuten <Spieler> <Zahl>");
            Msg.send(p, "<white>/kp hardcore woche <Spieler> <gray>Wochenwechsel jetzt abrechnen (Test)");
            Msg.send(p, "<white>/kp hardcore liste <gray>alle Spieler · Welten: <white>/kp welt einrichten");
            return;
        }
        UUID id = find(p, args[2]);
        if (id == null) return;
        String name = nameOf(id);
        Integer num = null;
        if (args.length > 3) {
            try {
                num = Integer.parseInt(args[3]);
            } catch (NumberFormatException ignored) {
            }
        }
        switch (sub) {
            case "info" -> line(p, id);
            case "leben", "lives" -> {
                if (num == null) { Msg.send(p, "<red>Nutzung: /kp hardcore leben <Spieler> <Zahl>"); return; }
                int now = sv.setLives(id, num);
                Msg.send(p, "<green>" + name + " hat jetzt " + now + " Leben.");
                line(p, id);
            }
            case "entsperren", "unban" -> {
                Msg.send(p, sv.unban(id) ? "<green>Sperre von " + name + " aufgehoben." : "<gray>" + name + " war nicht gesperrt.");
                line(p, id);
            }
            case "reset" -> {
                boolean all = args.length > 3 && args[3].equalsIgnoreCase("alles");
                sv.reset(id, all);
                Msg.send(p, "<green>" + name + ": volle Leben, keine Sperre" + (all ? ", Streak und Spielzeit auf 0." : "."));
            }
            case "streak" -> {
                if (num == null) { Msg.send(p, "<red>Nutzung: /kp hardcore streak <Spieler> <Zahl>"); return; }
                sv.setStreak(id, num);
                line(p, id);
            }
            case "minuten", "minutes" -> {
                if (num == null) { Msg.send(p, "<red>Nutzung: /kp hardcore minuten <Spieler> <Zahl>"); return; }
                sv.setMinutes(id, num);
                line(p, id);
            }
            case "woche", "week" -> {
                boolean paid = sv.endWeekNow(id);
                Msg.send(p, paid ? "<green>Woche von " + name + " abgerechnet: Belohnung ausgezahlt."
                        : "<gray>Woche von " + name + " abgerechnet: keine Belohnung (Tod oder zu wenig gespielt).");
                line(p, id);
            }
            default -> Msg.send(p, "<red>Unbekannt. <gray>/kp hardcore zeigt die Befehle.");
        }
    }
}
