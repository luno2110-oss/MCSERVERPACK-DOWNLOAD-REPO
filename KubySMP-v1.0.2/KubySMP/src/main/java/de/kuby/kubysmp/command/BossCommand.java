package de.kuby.kubysmp.command;

import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysmp.boss.BossArena;
import de.kuby.kubysmp.boss.Herobrine;
import de.kuby.kubysmp.boss.Stalker;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /boss herobrine: Herobrine-Bosskampf (Luca 20.12.2026). Spieler starten ihn über den Altar, Admins hier:
 * start [Spieler…], stop, arena (neu setzen), info, verlassen, stalker &lt;Spieler&gt; [Art],
 * give &lt;Item|alles&gt; [Anzahl] [Spieler] (Hero-Beute zum Testen, Luca 20.12.2026).
 */
public final class BossCommand implements TabExecutor {

    private final BossArena arena;
    private final Stalker stalker;
    private final de.kuby.kubysmp.boss.BossAltar altar;

    public BossCommand(BossArena arena, Stalker stalker, de.kuby.kubysmp.boss.BossAltar altar) {
        this.arena = arena;
        this.stalker = stalker;
        this.altar = altar;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : (args.length == 1 && !args[0].equalsIgnoreCase("herobrine") ? args[0].toLowerCase(Locale.ROOT) : "info");
        if (sub.equals("verlassen") && s instanceof Player p) {
            if (!arena.istArena(p.getWorld())) {
                Msg.send(s, "<gray>Du bist nicht in der Boss-Arena.");
                return true;
            }
            if (arena.kampf() != null && !p.hasPermission("kuby.admin")) {
                Msg.send(s, "<red>Während des Kampfes gibt es kein Zurück.");
                return true;
            }
            arena.zurueck(p);
            return true;
        }
        if (sub.equals("herausfordern") && s instanceof Player p) {
            // Wer ihn besiegt hat, darf ihn jederzeit wieder rufen (Luca 20.12.2026), ohne Altar
            if (!arena.hatBesiegt(p.getUniqueId()) && !p.hasPermission("kuby.admin")) {
                Msg.send(s, "<gray>Erst wer Herobrine besiegt hat, kann ihn herausfordern. Bis dahin: der Altar.");
                return true;
            }
            String err = altar.herausfordern(p);
            if (err != null) Msg.send(s, "<red>" + err);
            return true;
        }
        if (!s.hasPermission("kuby.admin")) {
            Msg.send(s, "<gray>Herobrine erscheint nur, wer ihn ruft … <dark_gray>(Altar aus Bruchstein, Gold, Netherrack und Feuer)");
            return true;
        }
        switch (sub) {
            case "start" -> {
                List<Player> wer = new ArrayList<>();
                for (int i = 2; i < args.length; i++) {
                    Player p = Bukkit.getPlayerExact(args[i]);
                    if (p != null) wer.add(p);
                }
                if (wer.isEmpty() && s instanceof Player p) wer.add(p);
                String err = arena.starte(wer);
                Msg.send(s, err == null ? "<green>Herobrine erwacht." : "<red>" + err);
            }
            case "stop" -> {
                arena.stoppe();
                Msg.send(s, "<gray>Kampf beendet. Spieler kommen mit <white>/boss verlassen</white> zurück.");
            }
            case "arena" -> {
                String err = arena.arenaSetzen();
                if (err == null) arena.himmelSetzen();
                Msg.send(s, err == null ? "<green>Arena neu gesetzt in " + arena.weltName() + "." : "<red>" + err);
            }
            case "tp" -> {
                if (s instanceof Player p && arena.mitte() != null) arena.teleport(p, arena.mitte());
            }
            case "give" -> {
                // /boss herobrine give <item|alles> [anzahl] [spieler]
                String was = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "alles";
                int n = 1;
                int ziel = 4;
                if (args.length > 3) {
                    try {
                        n = Integer.parseInt(args[3]);
                    } catch (NumberFormatException e) {
                        ziel = 3;          // kein Zahl-Argument: dann ist es der Spieler
                    }
                }
                Player p = args.length > ziel ? Bukkit.getPlayerExact(args[ziel]) : (s instanceof Player pl ? pl : null);
                if (p == null) {
                    Msg.send(s, "<gray>/boss herobrine give <" + String.join("|", de.kuby.kubysmp.boss.HeroItems.TEST_ITEMS) + "> [Anzahl] [Spieler]");
                    return true;
                }
                de.kuby.kubysmp.boss.HeroItems h = arena.hero();
                List<org.bukkit.inventory.ItemStack> items = new ArrayList<>();
                if (was.equals("alles")) {
                    for (String x : List.of("ingot", "orb", "stab", "vorlage", "pfeil")) items.add(h.testItem(x, x.equals("ingot") || x.equals("pfeil") ? 16 : 2));
                    for (int st = 1; st <= 3; st++) items.add(h.testBogen(st));
                } else {
                    org.bukkit.inventory.ItemStack it = h.testItem(was, n);
                    if (it == null) {
                        Msg.send(s, "<red>Unbekannt: " + was + " <gray>(" + String.join(", ", de.kuby.kubysmp.boss.HeroItems.TEST_ITEMS) + ")");
                        return true;
                    }
                    items.add(it);
                }
                arena.core().abholbox().give(p, items.toArray(new org.bukkit.inventory.ItemStack[0]));
                Msg.send(s, "<green>Hero-Beute (" + was + ") an " + p.getName() + " gegeben. <dark_gray>Bögen zählen nicht zum Limit.");
            }
            case "stalker" -> {
                Player p = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : (s instanceof Player pl ? pl : null);
                if (p == null) {
                    Msg.send(s, "<gray>/boss herobrine stalker <Spieler> [" + String.join("|", Stalker.ARTEN) + "]");
                    return true;
                }
                String art = args.length > 3 ? args[3].toLowerCase(Locale.ROOT) : null;
                Msg.send(s, "<gray>Spuk bei " + p.getName() + ": <white>" + stalker.spuk(p, art));
            }
            default -> {
                Herobrine k = arena.kampf();
                Msg.send(s, "<#14FFF7><b>HEROBRINE</b> <dark_gray>▶ <gray>" + (k == null ? "ruht" :
                        "Phase " + k.phaseName() + ", Leben " + (int) k.hp() + "/" + (int) k.maxHp() + ", Kämpfer " + arena.teilnehmer().size()));
                Msg.send(s, "<gray>Arena-Datei: " + (arena.arenaDatei().isFile() ? "<green>da" : "<red>fehlt") + "<gray>, gesetzt: "
                        + (arena.arenaGesetzt() ? "<green>ja" : "<yellow>nein") + "<gray>, Welt: <white>" + arena.weltName());
                Msg.send(s, "<gray>/boss herobrine start [Spieler…] · stop · arena · tp · stalker <Spieler> [Art] · give <Item|alles> [Anzahl] [Spieler] · verlassen · herausfordern");
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) out.add("herobrine");
        else if (args.length == 2) {
            out.add("verlassen");
            out.add("herausfordern");
            if (s.hasPermission("kuby.admin")) out.addAll(List.of("start", "stop", "arena", "tp", "stalker", "give", "info"));
        } else if (args.length >= 3 && s.hasPermission("kuby.admin") && (args[1].equalsIgnoreCase("start") || (args[1].equalsIgnoreCase("stalker") && args.length == 3)))
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        else if (args.length == 4 && args[1].equalsIgnoreCase("stalker")) out.addAll(Stalker.ARTEN);
        else if (args.length == 3 && args[1].equalsIgnoreCase("give") && s.hasPermission("kuby.admin")) out.addAll(de.kuby.kubysmp.boss.HeroItems.TEST_ITEMS);
        else if (args.length == 5 && args[1].equalsIgnoreCase("give") && s.hasPermission("kuby.admin"))
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
