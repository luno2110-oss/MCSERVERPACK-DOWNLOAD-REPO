package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

/**
 * /feedback (Formular), /bug &lt;Text&gt; (Bug sofort melden, mit Ort und Modus) für Beta-Tester und /kp beta
 * add|remove|liste|alle|export für Admins.
 */
public final class BetaCommand implements CommandExecutor {

    private final KubyPlugins plugin;

    public BetaCommand(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        BetaService beta = plugin.beta();
        if (command.getName().equalsIgnoreCase("feedback")) {
            plugin.feedbackDialog().open(p);
            return true;
        }
        // /bug
        if (!beta.isTester(p) && !p.hasPermission("kuby.admin")) {
            Msg.send(p, "<gray>Bug-Meldungen sind für Beta-Tester. Sonst bitte <yellow>/report <gray>oder <yellow>/support<gray>.");
            return true;
        }
        if (args.length == 0) {
            plugin.bugScreen().open(p);
            return true;
        }
        String text = String.join(" ", args);
        String err = plugin.bugBounty().report(p, BugBounty.Category.SONSTIGES, text, saved -> {
            if (!p.isOnline()) return;
            if (saved == null) {
                Msg.send(p, BugBounty.PREFIX + "<red>Speichern ging gerade nicht. Bitte gleich nochmal versuchen.");
                return;
            }
            Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
            Msg.send(p, BugBounty.PREFIX + "<green>Bug #" + saved.id + " gespeichert. Danke! <gray>Übersicht und Belohnung: "
                    + "<click:run_command:'/bug'><yellow>[/bug]</click>");
        });
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, BugBounty.PREFIX + "<red>" + Msg.escape(err));
        }
        return true;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s.replace("#", "").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** /kp beta … */
    public void admin(Player p, String[] args) {
        BetaService beta = plugin.beta();
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "add", "geben", "remove", "nehmen" -> {
                if (args.length < 3) {
                    Msg.send(p, "<red>/kp beta " + sub + " <Spieler>");
                    return;
                }
                OfflinePlayer t = Bukkit.getOfflinePlayerIfCached(args[2]);
                if (t == null) {
                    Msg.send(p, "<red>Diesen Spieler kennen wir nicht (muss einmal online gewesen sein).");
                    return;
                }
                boolean on = sub.equals("add") || sub.equals("geben");
                beta.setTester(t.getUniqueId(), on);
                Msg.send(p, on ? "<green>" + t.getName() + " ist jetzt Beta-Tester." : "<gray>" + t.getName() + " ist kein Beta-Tester mehr.");
                Player tp = t.getPlayer();
                if (tp != null && on) {
                    Msg.send(tp, "<#7CF5FF><b>BETA</b> <dark_gray>▶ <white>Du bist jetzt Beta-Tester! <gray>Feedback: "
                            + "<click:run_command:'/feedback'><yellow>[/feedback]</click> <gray>· Bugs: <yellow>/bug <Text>");
                    Sfx.play(plugin, tp, Sfx.Kind.EPIC);
                }
            }
            case "rolle", "rollen", "bereich" -> {
                // /kp beta rolle <Spieler> <smp,survival,skyblock,lobby|keine>
                if (args.length < 3) {
                    Msg.send(p, "<red>/kp beta rolle <Spieler> <smp|survival|skyblock|lobby …|keine> <gray>(mehrere mit Komma oder Leerzeichen)");
                    return;
                }
                OfflinePlayer t = Bukkit.getOfflinePlayerIfCached(args[2]);
                if (t == null) {
                    Msg.send(p, "<red>Diesen Spieler kennen wir nicht (muss einmal online gewesen sein).");
                    return;
                }
                if (args.length < 4) {
                    java.util.Set<String> r = beta.rolesOf(t.getUniqueId());
                    Msg.send(p, "<#7CF5FF>" + t.getName() + "<gray>: Aufgabenbereich " + (r.isEmpty() ? "keiner"
                            : String.join(", ", r.stream().map(BugBounty::areaLabel).toList())));
                    return;
                }
                java.util.List<String> want = new java.util.ArrayList<>();
                for (int i = 3; i < args.length; i++) {
                    for (String a : args[i].split(",")) if (!a.isBlank() && !a.equalsIgnoreCase("keine")) want.add(a.trim());
                }
                java.util.Set<String> set = beta.setRoles(t.getUniqueId(), want);
                if (!beta.isTester(t.getUniqueId())) beta.setTester(t.getUniqueId(), true);
                Msg.send(p, "<green>" + t.getName() + ": Aufgabenbereich " + (set.isEmpty() ? "keiner"
                        : String.join(", ", set.stream().map(BugBounty::areaLabel).toList()))
                        + " <gray>(+" + plugin.bugBounty().areaBonus() + " Juwelen je echtem Bug dort)");
            }
            case "liste", "list" -> {
                Msg.send(p, "<#7CF5FF><b>Beta-Tester</b> <gray>(" + beta.testers().size() + (beta.everyone() ? ", alle Spieler sind Tester" : "")
                        + ") · abgeschickt: " + beta.submittedCount());
                for (UUID u : beta.testers()) {
                    BetaService.Answers a = beta.answersOf(u);
                    String n = Bukkit.getOfflinePlayer(u).getName();
                    java.util.Set<String> r = beta.rolesOf(u);
                    Msg.send(p, "<white>" + (n == null ? u : n) + " <dark_gray>· <#7CF5FF>" + (r.isEmpty() ? "ohne Bereich"
                            : String.join(", ", r.stream().map(BugBounty::areaLabel).toList())) + " <dark_gray>· " + (a.submitted > 0 ? "<green>abgeschickt" : "<gray>"
                            + a.values.size() + " Antworten im Entwurf"));
                }
            }
            case "alle" -> {
                boolean on = !beta.everyone();
                plugin.getConfig().set("beta.alle-tester", on);
                plugin.saveConfig();
                Msg.send(p, on ? "<green>Alle Spieler sind jetzt Beta-Tester." : "<gray>Nur noch eingetragene Spieler sind Beta-Tester.");
            }
            case "export" -> {
                try {
                    File f = beta.export();
                    Msg.send(p, "<green>Exportiert: <white>" + f.getPath() + " <gray>(" + beta.submittedCount() + " Formulare, "
                            + plugin.bugBounty().bugs("alle").size() + " Bugs)");
                } catch (IOException e) {
                    Msg.send(p, "<red>Export fehlgeschlagen: " + Msg.escape(e.getMessage()));
                }
            }
            case "bewerten", "rate" -> {
                // /kp beta bewerten <id> <stufe> [doppelt-zu] [Notiz…]
                if (args.length < 4) {
                    Msg.send(p, "<red>/kp beta bewerten <Nr> <normal|schaedlich|gefaehrlich|deep|besonders|doppelt|abgelehnt> [Nr des ersten Funds] [Notiz]");
                    return;
                }
                BugBounty.Severity s = BugBounty.Severity.of(args[3]);
                int id = parse(args[2]);
                if (s == null || id <= 0) {
                    Msg.send(p, "<red>Unbekannte Stufe oder Nummer.");
                    return;
                }
                int from = 4, dup = 0;
                // die Nummer des Originals gibt es nur bei „doppelt“: sonst gehörte eine Zahl am Anfang zur Notiz
                if (s == BugBounty.Severity.DOPPELT && args.length > 4 && parse(args[4]) > 0) {
                    dup = parse(args[4]);
                    from = 5;
                }
                String note = args.length > from ? String.join(" ", java.util.Arrays.copyOfRange(args, from, args.length)) : "";
                String e = plugin.bugBounty().rate(id, s, dup, note, p.getName());
                Msg.send(p, e != null ? "<red>" + e : "<green>Bug #" + id + ": " + s.label + " · " + plugin.bugBounty().bug(id).reward + " Juwelen");
            }
            case "behoben", "fixed" -> {
                String e = args.length < 3 ? "Nutzung: /kp beta behoben <Nr>" : plugin.bugBounty().fixed(parse(args[2]), p.getName());
                Msg.send(p, e != null ? "<red>" + e : "<green>Bug #" + args[2] + " ist behoben.");
            }
            case "gutschrift" -> {
                if (args.length < 4) {
                    Msg.send(p, "<red>/kp beta gutschrift <Spieler> <Juwelen> [Grund]");
                    return;
                }
                OfflinePlayer t = Bukkit.getOfflinePlayerIfCached(args[2]);
                int n = parse(args[3]);
                if (t == null || n <= 0) {
                    Msg.send(p, "<red>Spieler unbekannt oder Betrag ungültig.");
                    return;
                }
                plugin.bugBounty().credit(t.getUniqueId(), t.getName(), n,
                        args.length > 4 ? String.join(" ", java.util.Arrays.copyOfRange(args, 4, args.length)) : "Gutschrift vom Team");
                Msg.send(p, "<green>" + t.getName() + " +" + n + " Juwelen " + (plugin.bugBounty().live() ? "(sofort)" : "(zum offiziellen Start)"));
            }
            case "belohnungen", "status" -> {
                BugBounty bb = plugin.bugBounty();
                java.time.LocalDateTime at = bb.scheduled();
                Msg.send(p, "<#7CF5FF><b>Beta-Belohnungen</b> <gray>Datenbank: <white>" + bb.storeKind() + (bb.error() == null ? "" : " <red>(" + Msg.escape(bb.error()) + ")")
                        + " <gray>· " + (bb.live() ? "<green>Start erfolgt" : at == null ? "<yellow>Auszahlung zum Start (/kp beta start)"
                        : "<yellow>Start automatisch am " + at.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")))
                        + " <gray>· offene Bugs: <white>" + bb.openCount());
                int i = 0;
                for (java.util.Map.Entry<UUID, long[]> e : bb.totals()) {
                    if (i++ >= 15) break;
                    Msg.send(p, "<white>" + bb.nameOf(e.getKey()) + " <dark_gray>· <gold>" + e.getValue()[0] + " offen <dark_gray>· <gray>"
                            + e.getValue()[1] + " ausgezahlt · " + e.getValue()[2] + " Bugs bestätigt");
                }
            }
            case "modus", "mode" -> {
                // Beta-Modus: Casino-Gebäude zu, Test-Casino offen (siehe CasinoService)
                String v = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
                if (v.equals("an") || v.equals("on") || v.equals("aus") || v.equals("off")) {
                    boolean on = v.equals("an") || v.equals("on");
                    plugin.getConfig().set("beta.modus", on);
                    plugin.saveConfig();
                    Msg.send(p, on ? "<green>Beta-Modus an: <gray>Casino-Gebäude zu, gespielt wird im Test-Casino (<white>/casino test</white>)."
                            : "<green>Beta-Modus aus: <gray>das echte Casino ist offen, das Test-Casino zu.");
                } else {
                    boolean on = plugin.getConfig().getBoolean("beta.modus", false);
                    Msg.send(p, "<#7CF5FF><b>Beta-Modus</b> <gray>ist " + (on ? "<green>an" : "<yellow>aus") + "<gray>. "
                            + "<click:run_command:'/kp beta modus " + (on ? "aus" : "an") + "'><white><u>" + (on ? "Ausschalten" : "Einschalten")
                            + "</u></white></click> <dark_gray>· Test-Casino: <white>/casino test");
                }
            }
            case "start" -> {
                BugBounty bb = plugin.bugBounty();
                if (bb.live()) {
                    Msg.send(p, "<gray>Der offizielle Start ist schon erfolgt.");
                } else if (args.length < 3 || !args[2].equalsIgnoreCase("bestaetigen")) {
                    Msg.send(p, "<yellow>Offizieller Start: ab dann bekommen alle Tester ihre Gutschriften beim Einloggen. Wirtschaft vorher zurücksetzen,"
                            + " falls geplant. <click:run_command:'/kp beta start bestaetigen'><red><b>[Jetzt starten]</b></click>");
                } else {
                    bb.start(p.getName());
                    Msg.send(p, "<green>Offizieller Start: Gutschriften werden jetzt ausgezahlt.");
                }
            }
            case "bestenliste", "board" -> {
                String v = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
                if (v.equals("hier") || v.equals("set")) {
                    plugin.betaBoard().set(p.getLocation().add(0, 2.2, 0));
                    Msg.send(p, "<green>Bug-Jäger-Bestenliste steht jetzt hier (Top 10, aktualisiert alle 30 s).");
                } else if (v.equals("aus") || v.equals("off")) {
                    plugin.betaBoard().set(null);
                    Msg.send(p, "<gray>Bug-Jäger-Bestenliste entfernt.");
                } else {
                    plugin.bugScreen().openBoard(p);
                    Msg.send(p, "<gray>Hologramm: <gold>/kp beta bestenliste hier|aus");
                }
            }
            case "zurueck" -> {
                plugin.bugBounty().stop();
                Msg.send(p, "<gray>Wieder in der Beta (nur zum Testen; schon Ausgezahltes bleibt ausgezahlt).");
            }
            default -> Msg.send(p, "<gold>/kp beta add|remove <Spieler> <gray>· <gold>rolle <Spieler> <Bereiche> <gray>· <gold>liste <gray>· <gold>alle <gray>(alle Spieler als Tester an/aus) "
                    + "<gray>· <gold>export <gray>(CSV) · <gold>bewerten <Nr> <Stufe> <gray>· <gold>behoben <Nr> <gray>· <gold>gutschrift <Spieler> <Juwelen> "
                    + "<gray>· <gold>belohnungen <gray>· <gold>bestenliste [hier|aus] <gray>· <gold>start <gray>· Auswertung: <yellow>/kadmin feedback");
        }
    }
}
