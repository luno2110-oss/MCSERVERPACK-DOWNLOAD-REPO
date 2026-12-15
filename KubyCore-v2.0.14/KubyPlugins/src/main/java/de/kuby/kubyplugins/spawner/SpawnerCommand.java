package de.kuby.kubyplugins.spawner;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /spawner: eigene Spawner (Übersicht), /spawner shop. Admins: /spawner give &lt;Spieler&gt; &lt;Tier&gt; [Anzahl] [Stufe]
 * [Qualität], /spawner reload (Tiere aus der config neu lesen).
 */
public final class SpawnerCommand implements TabExecutor {

    private final KubyPlugins plugin;

    public SpawnerCommand(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        SpawnerService sv = plugin.spawners();
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("give") || sub.equals("geben")) {
            if (!sender.hasPermission("kuby.admin")) {
                Msg.send(sender, "<red>Dafür fehlen dir die Rechte.");
                return true;
            }
            if (args.length < 3) {
                Msg.send(sender, "<gray>/spawner give <Spieler> <Tier> [Anzahl] [Stufe] [normal|silber|gold|diamant]");
                return true;
            }
            Player t = Bukkit.getPlayerExact(args[1]);
            EntityType type = SpawnerMobs.typeOf(args[2]);
            if (t == null || type == null || !type.isSpawnable() || !type.isAlive()) {
                Msg.send(sender, "<red>Spieler oder Tier unbekannt.");
                return true;
            }
            int n = args.length > 3 ? parse(args[3], 1) : 1;
            int lvl = args.length > 4 ? parse(args[4], 1) : 1;
            SpawnerService.Quality q = args.length > 5 ? SpawnerService.Quality.of(args[5]) : SpawnerService.Quality.NORMAL;
            n = Math.max(1, Math.min(sv.maxStack(), n));
            lvl = Math.max(1, Math.min(sv.maxLevel(), lvl));
            plugin.abholbox().give(t, lvl == 1 && q == SpawnerService.Quality.NORMAL ? sv.plain(type, n) : sv.item(type, n, lvl, q));
            Msg.send(sender, "<green>" + t.getName() + " hat " + n + "x " + sv.name(type, q) + " (Stufe " + lvl + ") bekommen.");
            return true;
        }
        if (sub.equals("reload")) {
            if (!sender.hasPermission("kuby.admin")) {
                Msg.send(sender, "<red>Dafür fehlen dir die Rechte.");
                return true;
            }
            sv.mobs().reload(plugin.getConfig());
            Msg.send(sender, "<green>Spawner-Tiere neu geladen (" + sv.mobs().all().size() + ").");
            return true;
        }
        if (!(sender instanceof Player p)) {
            Msg.send(sender, "<gray>/spawner give <Spieler> <Tier> [Anzahl] [Stufe] [Qualität]");
            return true;
        }
        if (!sv.inMode(p)) {
            Msg.send(p, "<red>Spawner gibt es nur im SMP. <gray>/smp");
            return true;
        }
        if (sub.equals("shop") || sub.equals("kaufen")) SpawnerScreen.shop(p);
        else SpawnerScreen.overview(p);
        return true;
    }

    private static int parse(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        boolean admin = sender.hasPermission("kuby.admin");
        if (args.length == 1) {
            out.add("shop");
            if (admin) {
                out.add("give");
                out.add("reload");
            }
        } else if (admin && args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (admin && args.length == 3 && args[0].equalsIgnoreCase("give")) {
            for (SpawnerMobs.Mob m : plugin.spawners().mobs().all()) out.add(m.type().name().toLowerCase(Locale.ROOT));
        } else if (admin && args.length == 6 && args[0].equalsIgnoreCase("give")) {
            for (SpawnerService.Quality q : SpawnerService.Quality.values()) out.add(q.name().toLowerCase(Locale.ROOT));
        }
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
