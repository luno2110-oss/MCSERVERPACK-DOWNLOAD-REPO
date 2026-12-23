package de.kuby.kubyscoreboard;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.plugin.java.JavaPlugin;

/** Sidebar-Scoreboard als Addon von KubyPlugins. */
public final class KubyScoreboard extends JavaPlugin {

    @Override
    public void onEnable() {
        if (!(getServer().getPluginManager().getPlugin("KubyCore") instanceof KubyPlugins core)) {
            getLogger().severe("KubyCore fehlt oder ist nicht geladen. Addon wird deaktiviert.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        saveDefaultConfig();
        ScoreboardService service = new ScoreboardService(this, core);
        getServer().getPluginManager().registerEvents(new ScoreboardListener(this, service), this);
        core.setMoneyProvider(service::moneyText);
        org.bukkit.command.PluginCommand style = getCommand("sbstil");
        if (style != null) {
            style.setExecutor((sender, c, label, args) -> {
                String look = args.length > 0 ? args[0].toLowerCase(java.util.Locale.ROOT) : "";
                if (!look.equals("glas") && !look.equals("klar")) {
                    sender.sendMessage(de.kuby.kubyplugins.util.Msg.parse("<gray>Scoreboard: <white>/sbstil glas <gray>oder <white>/sbstil klar"));
                    return true;
                }
                getConfig().set("scoreboard.hud2-look", look);
                saveConfig();
                sender.sendMessage(de.kuby.kubyplugins.util.Msg.parse("<green>Scoreboard für alle auf „" + look + "“ gestellt."));
                return true;
            });
            style.setTabCompleter((sender, c, label, args) -> args.length == 1 ? java.util.List.of("glas", "klar") : java.util.List.of());
        }
        getLogger().info("KubyScoreboard aktiv.");
    }
}
