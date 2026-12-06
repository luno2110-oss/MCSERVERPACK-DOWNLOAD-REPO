package de.kuby.kubysurvival.quests;

import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysurvival.KubySurvival;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** /quest [daily|weekly|haupt|meilensteine|team|neben|abholen|box|streak|top|verfolgen <Quest>|aus|gui|hilfe].
 * Ohne Argument der Quest-Dialog (mit Pack) oder das Truhen-Menü. */
public final class QuestCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("daily", "weekly", "haupt", "meilensteine", "team", "neben", "event", "abholen", "box", "streak", "top", "aus", "gui", "hilfe");

    private final KubySurvival addon;

    public QuestCommand(KubySurvival addon) {
        this.addon = addon;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase();
        if (sub.equals("reload") && sender.hasPermission("kuby.admin")) {
            for (QuestService q : addon.allQuests()) q.loadDefs();
            Msg.send(sender, "<green>quests.yml, quests-smp.yml und quests-skyblock.yml neu geladen.");
            return true;
        }
        if (!(sender instanceof Player p)) return true;
        QuestService q = addon.quests(p) != null ? addon.quests(p) : addon.quests();
        UUID id = p.getUniqueId();
        QuestDialogs dlg = addon.questDialogs();
        boolean ui = dlg != null && dlg.usable(p);
        switch (sub) {
            case "" -> {
                if (ui) dlg.overview(p);
                else new QuestMenu(addon).open(p);
            }
            case "gui", "menü", "menu" -> {
                if (dlg == null) return true;
                if (dlg.toggleChest(p)) {
                    Msg.send(p, "<gray>/quest öffnet jetzt das <white>Truhen-Menü<gray>. Nochmal <white>/quest gui<gray> für das neue Fenster.");
                    new QuestMenu(addon).open(p);
                } else if (dlg.open(p)) {
                    Msg.send(p, "<gray>/quest öffnet jetzt wieder das <white>neue Fenster<gray>.");
                } else {
                    Msg.send(p, "<gray>Das neue Fenster braucht das Kuby-Ressourcenpaket. Ohne Paket bleibt es beim Truhen-Menü.");
                }
            }
            case "event" -> {
                if (ui) dlg.list(p, QuestScreen.Area.EVENT, 0);
                else Msg.send(p, "<gray>Gerade läuft kein Quest-Event.");
            }
            case "haupt", "hauptquests", "story", "geschichte" -> {
                if (ui) dlg.list(p, QuestScreen.Area.MAIN, 0);
                else new QuestMenu(addon).open(p);
            }
            case "meilensteine", "meilenstein", "milestones" -> {
                if (ui) dlg.list(p, QuestScreen.Area.MILE, 0);
                else new MilestoneMenu(addon).open(p);
            }
            case "team" -> {
                if (ui) dlg.list(p, QuestScreen.Area.TEAM, 0);
                else new QuestMenu(addon).open(p);
            }
            case "neben", "nebenquests", "side" -> {
                if (ui) dlg.sides(p);
                else new SideQuestMenu(addon).open(p);
            }
            case "box", "abholbox" -> {
                if (ui) dlg.box(p);
                else if (q.claimAll(p) == 0) Msg.send(p, "<gray>Gerade gibt es nichts abzuholen.");
            }
            case "hilfe", "help", "?" -> {
                if (ui) dlg.help(p, 0);
                else help(p);
            }
            case "daily", "tag", "täglich" -> {
                if (ui) {
                    dlg.list(p, QuestScreen.Area.DAILY, 0);
                    return true;
                }
                Msg.send(p, "<yellow><b>Tages-Quests</b> <gray>(neue in " + QuestMenu.untilMidnight() + ")");
                for (QuestService.Def d : q.dailies(id)) line(p, "d:" + d.id(), d);
            }
            case "weekly", "woche", "wöchentlich" -> {
                if (ui) {
                    dlg.list(p, QuestScreen.Area.WEEKLY, 0);
                    return true;
                }
                Msg.send(p, "<aqua><b>Wochen-Quests</b> <gray>(neue jeden Montag)");
                for (QuestService.Def d : q.weeklies(id)) line(p, "w:" + d.id(), d);
            }
            case "abholen", "claim" -> {
                int n = q.claimAll(p);
                if (n == 0) Msg.send(p, "<gray>Gerade gibt es nichts abzuholen. Schau mit <white>/quest</white> nach deinen Quests.");
            }
            case "streak", "serie" -> {
                if (ui) {
                    dlg.streak(p);
                    return true;
                }
                int s = q.streak(id);
                Msg.send(p, "<gold>Deine Serie: <white>" + s + (s == 1 ? " Tag" : " Tage") + " <gray>(beste: " + q.bestStreak(id) + ")");
                Msg.send(p, "<gray>Hol jeden Tag mindestens eine Tages-Quest ab. Die erste am Tag bringt <gold>"
                        + Msg.coins(q.streakBonus()) + " Coins <gray>je Serientag extra (bis 30 Tage).");
                StringBuilder sb = new StringBuilder();
                q.streakRewards().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
                    if (sb.length() > 0) sb.append("<dark_gray>, ");
                    sb.append(e.getKey() <= s ? "<green>" : "<white>").append(e.getKey()).append(" Tage <light_purple>+").append(e.getValue());
                });
                if (sb.length() > 0) Msg.send(p, "<gray>Tokens bei: " + sb);
                StringBuilder kb = new StringBuilder();
                q.streakKeys().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
                    if (kb.length() > 0) kb.append("<dark_gray>, ");
                    kb.append(e.getKey() <= s ? "<green>" : "<white>").append(e.getKey()).append(" Tage ").append(q.keysText(e.getValue()));
                });
                if (kb.length() > 0) Msg.send(p, "<gray>Keys bei: " + kb);
            }
            case "top", "rangliste" -> {
                if (ui) {
                    dlg.ranking(p, false);
                    return true;
                }
                Msg.send(p, "<gold><b>Quest-Rangliste</b>");
                int i = 1;
                for (Map.Entry<UUID, Long> e : q.top(10)) {
                    String name = Bukkit.getOfflinePlayer(e.getKey()).getName();
                    Msg.send(p, "<gold>" + i++ + ". <white>" + (name == null ? "?" : name) + " <gray>– " + Msg.coins(e.getValue()) + " Quests");
                }
                if (i == 1) Msg.send(p, "<gray>Noch hat niemand eine Quest geschafft.");
                Msg.send(p, "<gray>Du: <white>" + q.total(id) + " Quests");
            }
            case "verfolgen", "track" -> {
                if (args.length < 2) {
                    Msg.send(p, "<red>Nutzung: /quest verfolgen <Quest> <gray>(oder im Menü anklicken)");
                    return true;
                }
                q.setTracked(id, args[1]);
                QuestService.Track t = q.track(id);
                Msg.send(p, t != null && t.key().equals(args[1]) ? "<green>Wird jetzt oben angezeigt: <white>" + t.def().name()
                        : "<red>Diese Quest kannst du gerade nicht verfolgen.");
            }
            case "aus", "off" -> {
                q.setTracked(id, "-");
                Msg.send(p, "<gray>Die Quest-Anzeige oben ist aus. Mit <white>/quest</white> schaltest du sie im Menü wieder an.");
            }
            default -> help(p);
        }
        return true;
    }

    private void line(Player p, String key, QuestService.Def d) {
        QuestService q = addon.quests(p) != null ? addon.quests(p) : addon.quests();
        UUID id = p.getUniqueId();
        String state = q.isClaimed(id, key) ? "<green>✔"
                : q.isDone(id, key) ? "<click:run_command:'/quest abholen'><gold>[Abholen]</click>"
                : "<click:run_command:'/quest verfolgen " + key + "'><hover:show_text:'Oben anzeigen'><gray>"
                + Msg.coins(q.progressOf(id, key)) + "/" + Msg.coins(d.amount()) + "</hover></click>";
        Msg.send(p, "<white>" + Msg.escape(d.name()) + " <dark_gray>– <gray>" + Msg.escape(d.task()) + " " + state);
    }

    private void help(Player p) {
        Msg.send(p, "<gold><b>Quests</b>");
        String[][] lines = {
                {"/quest", "Quest-Menü"},
                {"/quest daily", "Tages-Quests"},
                {"/quest weekly", "Wochen-Quests"},
                {"/quest haupt", "Hauptquests"},
                {"/quest meilensteine", "Meilensteine"},
                {"/quest team", "Team-Quests"},
                {"/quest neben", "Nebenquests"},
                {"/quest abholen", "Belohnungen abholen"},
                {"/quest streak", "Deine Serie"},
                {"/quest top", "Rangliste"},
                {"/quest aus", "Anzeige oben ausschalten"},
                {"/quest gui", "Fenster oder Truhen-Menü"}};
        for (String[] l : lines) Msg.send(p, "<click:suggest_command:'" + l[0] + "'><white>" + l[0] + "</click> <gray>" + l[1]);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) for (String s : SUBS) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        return out;
    }
}
