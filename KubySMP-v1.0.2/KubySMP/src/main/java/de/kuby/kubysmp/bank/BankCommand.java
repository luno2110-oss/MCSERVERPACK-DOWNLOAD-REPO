package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /bank im SMP (und /smpbank): Menü, einzahlen, abheben, einladen, annehmen, ablehnen. Der Befehl /bank gehört KubySurvival;
 * {@link #share} legt sich davor und reicht ihn in allen anderen Modi unverändert weiter.
 */
public final class BankCommand implements TabExecutor {

    private static final List<String> SUBS = List.of("konten", "einzahlen", "abheben", "einladen", "annehmen", "ablehnen");

    private final KubyPlugins core;
    private final BankService bank;
    private final BankMenus menus;

    public BankCommand(KubyPlugins core, BankService bank, BankMenus menus) {
        this.core = core;
        this.bank = bank;
        this.menus = menus;
    }

    /** /bank teilen: im SMP diese Bank, sonst der bisherige Befehl. Erst aufrufen, wenn alle Plugins geladen sind. */
    public void share() {
        PluginCommand cmd = Bukkit.getPluginCommand("bank");
        if (cmd == null || cmd.getExecutor() instanceof Shared) return;
        cmd.setExecutor(new Shared(cmd.getExecutor(), cmd.getTabCompleter()));
        cmd.setTabCompleter((TabCompleter) cmd.getExecutor());
    }

    private final class Shared implements TabExecutor {
        private final CommandExecutor run;
        private final TabCompleter complete;

        private Shared(CommandExecutor run, TabCompleter complete) {
            this.run = run;
            this.complete = complete;
        }

        private boolean smp(CommandSender s) {
            return s instanceof Player p && ModeService.SMP.equals(core.modes().modeOf(p.getUniqueId()));
        }

        @Override public boolean onCommand(CommandSender s, Command c, String label, String[] args) {
            return smp(s) ? BankCommand.this.onCommand(s, c, label, args) : run.onCommand(s, c, label, args);
        }

        @Override public List<String> onTabComplete(CommandSender s, Command c, String label, String[] args) {
            if (smp(s)) return BankCommand.this.onTabComplete(s, c, label, args);
            return complete == null ? null : complete.onTabComplete(s, c, label, args);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Nur Spieler können diesen Befehl nutzen.");
            return true;
        }
        if (!bank.smp(p)) {
            menus.say(p, "Diese Bank gibt es nur im SMP.", null);
            return true;
        }
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "" -> menus.open(p);
            case "konten", "list", "accounts" -> list(p);
            case "einzahlen", "deposit" -> book(p, args, true);
            case "abheben", "withdraw" -> book(p, args, false);
            case "einladen", "invite" -> {
                Integer acc = args.length < 2 ? null : pick(p, args, 2);
                if (args.length < 2) usage(p);
                else if (acc != null) menus.invite(p, acc, args[1]);
            }
            case "annehmen", "accept" -> {
                if (args.length < 2) usage(p);
                else menus.accept(p, number(args[1]));
            }
            case "ablehnen", "decline" -> {
                if (args.length < 2) usage(p);
                else menus.decline(p, number(args[1]));
            }
            default -> usage(p);
        }
        return true;
    }

    private void usage(Player p) {
        Msg.send(p, "<gray>/bank öffnet das Menü. Dazu: <white>/bank konten<gray>, <white>/bank einzahlen <betrag> [Konto]<gray>, <white>/bank abheben <betrag> [Konto]<gray>, <white>/bank einladen <spieler> [Konto]");
    }

    private static int number(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void list(Player p) {
        bank.payOut(p);
        List<BankLedger.Account> own = bank.ledger().of(p.getUniqueId());
        if (own.isEmpty()) Msg.send(p, "<gray>Du hast noch kein Bankkonto.");
        for (BankLedger.Account a : own) {
            Msg.send(p, "<white>" + Msg.escape(a.name()) + "<gray>: <gold>" + BankPanel.cash(a.balance()) + " <gray>· " + String.join(", ", a.members().values()));
        }
        for (BankLedger.Account a : bank.ledger().invitesOf(p.getUniqueId(), System.currentTimeMillis())) bank.sendInvite(p, a);
    }

    private void book(Player p, String[] args, boolean in) {
        if (args.length < 2) {
            usage(p);
            return;
        }
        long amount = BankMenus.amount(args[1]);
        if (amount <= 0) {
            menus.say(p, "Das ist kein gültiger Betrag.", null);
            return;
        }
        Integer acc = pick(p, args, 2);
        if (acc != null) menus.pay(p, acc, in, amount);
    }

    /** Konto nach Name ab args[from]; ohne Name nur, wenn es genau eins gibt. */
    private Integer pick(Player p, String[] args, int from) {
        List<BankLedger.Account> own = bank.ledger().of(p.getUniqueId());
        String name = args.length > from ? String.join(" ", Arrays.copyOfRange(args, from, args.length)) : null;
        List<BankLedger.Account> hits = own.stream().filter(a -> name == null || a.name().equalsIgnoreCase(name)).toList();
        if (hits.size() == 1) return hits.get(0).id;
        menus.say(p, own.isEmpty() ? "Du hast noch kein Bankkonto." : hits.isEmpty() ? "So ein Konto hast du nicht." : "Schreib den Namen des Kontos dazu.", null);
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p) || !bank.smp(p)) return List.of();
        List<String> out = new ArrayList<>();
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 1) out.addAll(SUBS);
        else if (args.length == 2 && sub.equals("einladen")) {
            for (Player o : Bukkit.getOnlinePlayers()) if (p.canSee(o) && bank.smp(o)) out.add(o.getName());
        } else if (args.length == 3 && List.of("einzahlen", "abheben", "einladen").contains(sub)) {
            for (BankLedger.Account a : bank.ledger().of(p.getUniqueId())) out.add(a.name());
        }
        String start = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(start));
        return out;
    }
}
