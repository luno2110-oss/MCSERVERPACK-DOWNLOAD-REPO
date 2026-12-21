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
import java.util.UUID;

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
        // /boss ohne Angabe: Boss-Menü (Luca 20.12.2026)
        if (s instanceof Player mp && (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("menu")))) {
            if (arena.istArena(mp.getWorld()) && arena.kampf() != null) Msg.send(s, "<gray>Im Kampf geht nur <white>/boss verlassen</white> (nach dem Kampf).");
            else de.kuby.kubysmp.boss.BossMenu.oeffnen(mp, arena, altar);
            return true;
        }
        // /boss raketentest abschiessen|ziel: Seelenbogen III ausprobieren (Luca 21.12.2026)
        if (args.length >= 1 && args[0].equalsIgnoreCase("raketentest")) {
            if (!(s instanceof Player pl) || !pl.hasPermission("kuby.admin")) {
                Msg.send(s, "<red>Nur für Admins im Spiel.");
                return true;
            }
            de.kuby.kubysmp.boss.SeelenBogen sb = de.kuby.kubysmp.boss.SeelenBogen.get();
            String was = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
            if (sb == null) Msg.send(s, "<red>Seelenbogen nicht geladen.");
            else if (was.startsWith("ab")) sb.testAbschiessen(pl);
            else if (was.startsWith("ziel") || was.startsWith("abgeschossen")) sb.testZiel(pl);
            else Msg.send(s, "<gray>/boss raketentest abschiessen <dark_gray>· selbst auf ein Testziel schießen\n<gray>/boss raketentest ziel <dark_gray>· selbst beschossen werden (Elytra)");
            return true;
        }
        // /boss flares|pulsiv <Spieler> [Anzahl]: Verzauberungsbuch für die Elytra (XP-Shop, Legendäre Kiste, Luca 21.12.2026)
        if (args.length >= 1 && (args[0].equalsIgnoreCase("flares") || args[0].equalsIgnoreCase("pulsiv"))) {
            boolean pulsiv = args[0].equalsIgnoreCase("pulsiv");
            if (s instanceof Player pl && !pl.hasPermission("kuby.admin")) {
                Msg.send(s, "<red>Keine Berechtigung.");
                return true;
            }
            Player ziel = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : (s instanceof Player pl ? pl : null);
            if (ziel == null) {
                Msg.send(s, "<gray>/boss " + (pulsiv ? "pulsiv" : "flares") + " <Spieler> [Anzahl]");
                return true;
            }
            int n = 1;
            try {
                if (args.length > 2) n = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
            } catch (NumberFormatException ignored) {
            }
            org.bukkit.inventory.ItemStack buch = pulsiv ? de.kuby.kubysmp.boss.PulsivBoost.pulsivBuch() : de.kuby.kubysmp.boss.SeelenBogen.flaresBuch();
            buch.setAmount(n);
            arena.core().abholbox().give(ziel, buch);
            String nm = pulsiv ? "<#8A6BFF><b>Pulsive Boost</b>" : "<#FFB02E><b>Flares</b>";
            Msg.send(ziel, "<gray>Du hast " + (n == 1 ? "ein Verzauberungsbuch" : n + " Verzauberungsbücher") + " " + nm + " <gray>bekommen. Zieh es auf deine Elytra (nur Flares <i>oder</i> Pulsive Boost).");
            if (!s.equals(ziel)) Msg.send(s, "<green>" + (pulsiv ? "Pulsive-Boost" : "Flares") + "-Buch an " + ziel.getName() + " gegeben.");
            return true;
        }
        // /boss fe15 <Spieler> [grund]: eine der 5 FE-15 Elytren (Legendäre Kiste, später zweiter End-Boss); ausverkauft =
        // Ersatz: beide Verzauberungsbücher. /boss fe15 info: wer hat welche
        if (args.length >= 1 && args[0].equalsIgnoreCase("fe15")) {
            if (s instanceof Player pl && !pl.hasPermission("kuby.admin")) {
                Msg.send(s, "<red>Keine Berechtigung.");
                return true;
            }
            org.bukkit.plugin.java.JavaPlugin smp = org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(getClass());
            if (args.length > 1 && args[1].equalsIgnoreCase("info")) {
                org.bukkit.configuration.file.YamlConfiguration y = org.bukkit.configuration.file.YamlConfiguration
                        .loadConfiguration(new java.io.File(smp.getDataFolder(), "fe15.yml"));
                Msg.send(s, "<gradient:#FF3B3B:#FFB02E><b>FE-15</b></gradient> <gray>ausgegeben: <white>" + y.getInt("ausgegeben", 0) + "/"
                        + de.kuby.kubysmp.boss.PulsivBoost.FE15_MAX);
                org.bukkit.configuration.ConfigurationSection l = y.getConfigurationSection("liste");
                if (l != null) for (String k : l.getKeys(false)) Msg.send(s, "<dark_gray>Nr. " + k + " <gray>" + Msg.escape(l.getString(k, "")));
                return true;
            }
            Player ziel = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : (s instanceof Player pl ? pl : null);
            if (ziel == null) {
                Msg.send(s, "<gray>/boss fe15 <Spieler> [Grund] <dark_gray>· <gray>/boss fe15 info");
                return true;
            }
            String grund = args.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)) : (s instanceof Player ? "Admin " + s.getName() : "Kiste");
            org.bukkit.inventory.ItemStack fe = de.kuby.kubysmp.boss.PulsivBoost.neueFe15(smp, ziel.getName(), grund);
            if (fe == null) {
                arena.core().abholbox().give(ziel, de.kuby.kubysmp.boss.SeelenBogen.flaresBuch());
                arena.core().abholbox().give(ziel, de.kuby.kubysmp.boss.PulsivBoost.pulsivBuch());
                Msg.send(ziel, "<gray>Alle 5 <gradient:#FF3B3B:#FFB02E><b>FE-15 Elytren</b></gradient> <gray>sind schon vergeben. Als Ersatz bekommst du die Bücher <#FFB02E>Flares</#FFB02E> und <#8A6BFF>Pulsive Boost</#8A6BFF>.");
                if (!s.equals(ziel)) Msg.send(s, "<yellow>FE-15 ausverkauft, " + ziel.getName() + " bekam die beiden Bücher.");
                return true;
            }
            arena.core().abholbox().give(ziel, fe);
            int nr = de.kuby.kubysmp.boss.PulsivBoost.fe15Ausgegeben(smp);
            Bukkit.broadcast(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<gradient:#FF3B3B:#FFB02E><b>FE-15 ELYTRA!</b></gradient> <white>"
                    + Msg.escape(ziel.getName()) + " <gray>hat die <white>Nr. " + nr + "</white> von " + de.kuby.kubysmp.boss.PulsivBoost.FE15_MAX + " bekommen!"));
            for (Player o : Bukkit.getOnlinePlayers()) o.playSound(o.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.1f);
            if (!s.equals(ziel)) Msg.send(s, "<green>FE-15 Nr. " + nr + " an " + ziel.getName() + " gegeben.");
            return true;
        }
        if (s instanceof Player mp && args.length >= 1 && args[0].equalsIgnoreCase("versammlung")) {
            de.kuby.kubysmp.boss.BossMenu.versammlung(mp, arena, altar);
            return true;
        }
        if (s instanceof Player mp && args.length >= 1 && args[0].equalsIgnoreCase("beitreten")) {
            Player host = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
            String err = host == null ? "Diesen Gastgeber gibt es nicht (mehr)." : arena.versammlung().beitreten(mp, host.getUniqueId());
            if (err != null) Msg.send(s, "<red>" + err);
            else de.kuby.kubysmp.boss.BossMenu.versammlung(mp, arena, altar);
            return true;
        }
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
                // /boss herobrine start [leicht|mittel|schwer|unmoeglich] [Spieler…]
                List<Player> wer = new ArrayList<>();
                de.kuby.kubysmp.boss.Schwierigkeit d = de.kuby.kubysmp.boss.Schwierigkeit.MITTEL;
                for (int i = 2; i < args.length; i++) {
                    de.kuby.kubysmp.boss.Schwierigkeit x = de.kuby.kubysmp.boss.Schwierigkeit.von(args[i]);
                    if (x != null) {
                        d = x;
                        continue;
                    }
                    Player p = Bukkit.getPlayerExact(args[i]);
                    if (p != null) wer.add(p);
                }
                if (wer.isEmpty() && s instanceof Player p) wer.add(p);
                String err = arena.starte(wer, d);
                Msg.send(s, err == null ? "<green>Herobrine erwacht (" + d.bunt() + "<green>)." : "<red>" + err);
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
            case "reset" -> reset(s, args);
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
                Msg.send(s, "<gray>/boss (Menü) · /boss herobrine start [leicht|mittel|schwer|unmoeglich] [Spieler…] · stop · arena · tp · stalker <Spieler> [Art] · give <Item|alles> [Anzahl] [Spieler] · reset <was> [Spieler|alle] · verlassen · herausfordern");
            }
        }
        return true;
    }

    /**
     * /boss herobrine reset <hammer|enderschwert|besiegt|streitkolben|stats|alles> [Spieler|alle] [bestaetigen]
     * „alles“ für einen Spieler: besiegt, streitkolben, stats. „alles alle“ dazu Götterhammer und Enderschwert. Alles,
     * was alle Spieler betrifft, braucht „bestaetigen“ am Ende.
     */
    private void reset(CommandSender s, String[] args) {
        List<String> arten = List.of("hammer", "enderschwert", "besiegt", "streitkolben", "stats", "alles");
        String was = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
        if (!arten.contains(was)) {
            Msg.send(s, "<gray>/boss herobrine reset <white><hammer|enderschwert|besiegt|streitkolben|stats|alles> [Spieler|alle] [bestaetigen]");
            Msg.send(s, "<dark_gray>hammer/enderschwert: Beute wieder frei · besiegt: Altar-Freigabe · streitkolben: Sperre · stats: Siege, Zeiten, Versuche");
            return;
        }
        boolean global = was.equals("hammer") || was.equals("enderschwert");
        String wer = args.length > 3 ? args[3] : global ? "alle" : null;
        if (wer == null) {
            Msg.send(s, "<red>Für wen? <gray>/boss herobrine reset " + was + " <Spieler|alle>");
            return;
        }
        UUID id = null;
        String name = "alle Spieler";
        if (!wer.equalsIgnoreCase("alle")) {
            if (global) {
                Msg.send(s, "<red>" + was + " gibt es nur einmal auf dem Server: <gray>/boss herobrine reset " + was);
                return;
            }
            org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(wer);
            if (op == null) {
                Msg.send(s, "<red>Spieler „" + wer + "“ ist unbekannt.");
                return;
            }
            id = op.getUniqueId();
            name = op.getName() == null ? wer : op.getName();
        } else if (!global && !(args.length > 4 && args[4].equalsIgnoreCase("bestaetigen"))) {
            Msg.send(s, "<yellow>Das betrifft alle Spieler. <gray>Zum Ausführen: <white>/boss herobrine reset " + was + " alle bestaetigen");
            return;
        }
        List<String> done = new ArrayList<>();
        List<String> teile = was.equals("alles") ? (id == null ? List.of("hammer", "enderschwert", "besiegt", "streitkolben", "stats")
                : List.of("besiegt", "streitkolben", "stats")) : List.of(was);
        for (String t : teile) {
            if (t.equals("stats")) {
                arena.stats().zuruecksetzen(id);
                done.add("Statistik gelöscht");
            } else {
                done.add(arena.zuruecksetzen(t, id));
            }
        }
        Msg.send(s, "<green>Boss-Reset (" + name + "): <gray>" + String.join(", ", done) + ".");
        arena.plugin().getLogger().info("[Boss] Reset " + was + " für " + name + " durch " + s.getName());
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) out.addAll(List.of("herobrine", "menu", "versammlung", "beitreten", "raketentest", "flares", "pulsiv", "fe15"));
        if (args.length == 2 && args[0].equalsIgnoreCase("raketentest")) out.addAll(List.of("abschiessen", "ziel"));
        else if (args.length == 2 && args[0].equalsIgnoreCase("beitreten"))
            for (de.kuby.kubysmp.boss.Versammlung.Runde r : arena.versammlung().offen()) out.add(r.name());
        else if (args.length == 2) {
            out.add("verlassen");
            out.add("herausfordern");
            if (s.hasPermission("kuby.admin")) out.addAll(List.of("start", "stop", "arena", "tp", "stalker", "give", "info", "reset"));
        } else if (args.length == 3 && s.hasPermission("kuby.admin") && args[1].equalsIgnoreCase("reset")) {
            out.addAll(List.of("hammer", "enderschwert", "besiegt", "streitkolben", "stats", "alles"));
        } else if (args.length == 4 && s.hasPermission("kuby.admin") && args[1].equalsIgnoreCase("reset")) {
            out.add("alle");
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (args.length == 5 && s.hasPermission("kuby.admin") && args[1].equalsIgnoreCase("reset")) {
            out.add("bestaetigen");
        } else if (args.length >= 3 && s.hasPermission("kuby.admin") && args[1].equalsIgnoreCase("start")) {
            out.addAll(List.of("leicht", "mittel", "schwer", "unmoeglich"));
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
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
