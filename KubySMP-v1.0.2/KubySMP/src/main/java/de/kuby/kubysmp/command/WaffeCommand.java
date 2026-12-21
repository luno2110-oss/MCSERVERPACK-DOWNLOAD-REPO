package de.kuby.kubysmp.command;

import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysmp.waffen.Waffen;
import de.kuby.kubysmp.waffen.WaffenListener;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /waffe: legendäre Waffen im SMP. Jeder sieht, wer die Drachenklinge trägt (/waffe); Admins geben Waffen aus
 * (/waffe gib &lt;drachenklinge|hammer|kraftschwert&gt; [Spieler]). Jede Waffe gibt es nur einmal: eine neue Ausgabe macht
 * das alte Stück wirkungslos.
 */
public final class WaffeCommand implements TabExecutor {

    /** Kadmin-Menü „Custom Waffen“ (wird in KubySMP gesetzt). */
    public static java.util.function.Consumer<Player> menu;

    private final Waffen waffen;
    private final WaffenListener listener;

    public WaffeCommand(Waffen waffen, WaffenListener listener) {
        this.waffen = waffen;
        this.listener = listener;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            Msg.send(s, "<#E01E2E><b>LEGENDÄRE WAFFEN</b> <dark_gray>▶ <gray>" + listener.info());
            Msg.send(s, "<gray>Drachenklinge, Götterhammer und Kraftschwert gibt es je nur einmal auf dem Server (nur SMP).");
            return true;
        }
        if (args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("menü")) {
            if (!s.hasPermission("kuby.admin") || !(s instanceof Player p) || menu == null) {
                Msg.send(s, "<red>Nur Admins im Spiel.");
                return true;
            }
            menu.accept(p);
            return true;
        }
        if (args[0].equalsIgnoreCase("test")) {
            if (!s.hasPermission("kuby.admin") || !(s instanceof Player p)) {
                Msg.send(s, "<red>Nur Admins im Spiel.");
                return true;
            }
            String err = listener.test(p, args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "");
            Msg.send(s, err == null ? "<green>Ausgelöst." : "<gray>" + err);
            return true;
        }
        if (!args[0].equalsIgnoreCase("gib") && !args[0].equalsIgnoreCase("give")) {
            Msg.send(s, "<gray>/waffe <dark_gray>·</dark_gray> /waffe gib <drachenklinge|hammer|kraftschwert> [Spieler]");
            return true;
        }
        if (!s.hasPermission("kuby.admin")) {
            Msg.send(s, "<red>Nur Admins geben legendäre Waffen aus.");
            return true;
        }
        if (args.length < 2) {
            Msg.send(s, "<gray>/waffe gib <drachenklinge|hammer|kraftschwert> [Spieler]");
            return true;
        }
        Waffen.Typ t = Waffen.Typ.of(args[1]);
        if (t == null) {
            Msg.send(s, "<red>Unbekannte Waffe. Möglich: drachenklinge, hammer, kraftschwert");
            return true;
        }
        Player ziel = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : s instanceof Player p ? p : null;
        if (ziel == null) {
            Msg.send(s, "<red>Spieler nicht gefunden.");
            return true;
        }
        var rest = ziel.getInventory().addItem(waffen.create(t));
        rest.values().forEach(i -> ziel.getWorld().dropItemNaturally(ziel.getLocation(), i));
        Msg.send(s, "<green>" + t.id + " an " + ziel.getName() + " gegeben. Ein früheres Stück dieser Waffe ist jetzt wirkungslos.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        String a = args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            for (String x : List.of("info", "gib", "test", "menu")) if (x.startsWith(a)) out.add(x);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("test")) {
            for (String x : List.of("lastpunish", "lichtstrahl", "rotstrahl", "ult", "reset")) if (x.startsWith(a)) out.add(x);
        } else if (args.length == 2 && s.hasPermission("kuby.admin")) {
            for (Waffen.Typ t : Waffen.Typ.values()) if (t.id.startsWith(a)) out.add(t.id);
        } else if (args.length == 3) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase(Locale.ROOT).startsWith(a)) out.add(p.getName());
        }
        return out;
    }
}
