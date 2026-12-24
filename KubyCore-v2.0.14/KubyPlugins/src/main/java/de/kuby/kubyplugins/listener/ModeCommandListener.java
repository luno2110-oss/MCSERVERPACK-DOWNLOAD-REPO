package de.kuby.kubyplugins.listener;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Befehle nur in bestimmten Modi (config: modus-befehle, z. B. battlepass: [smp], marry: [survival]). Wer in einem
 * anderen Modus ist, bekommt eine Meldung statt des Befehls; Admins dürfen überall.
 */
public final class ModeCommandListener implements Listener {

    private final KubyPlugins plugin;

    public ModeCommandListener(KubyPlugins plugin) {
        this.plugin = plugin;
        // Quests gibt es jetzt in jedem Modus (eigene Quests je Modus): alte Einträge "quest: [survival]" anheben.
        boolean changed = false;
        for (String k : new String[]{"quest", "quests"}) {
            String path = "modus-befehle." + k;
            if (List.of("survival").equals(plugin.getConfig().getStringList(path))) {
                plugin.getConfig().set(path, List.of("smp", "survival", "skyblock"));
                changed = true;
            }
        }
        // Seit 23.12.2026 gibt es auch im SMP eine Bank (eigene Konten, KubySMP leitet /bank dort um)
        for (String k : new String[]{"bank", "konto"}) {
            if (List.of("survival").equals(plugin.getConfig().getStringList("modus-befehle." + k))) {
                plugin.getConfig().set("modus-befehle." + k, List.of("smp", "survival"));
                changed = true;
            }
        }
        if (changed) plugin.saveConfig();
    }

    /**
     * Nur Befehle des eigenen Modus und Rangs vorschlagen (Luca 21.12.2026: „in SMP kann man /angeln nicht einmal sehen,
     * wenn man es eintippt“). Befehle ohne Recht blendet Minecraft schon aus; hier fallen dazu die Befehle anderer Modi
     * (modus-befehle, samt Aliasen) und die doppelten „plugin:befehl“-Einträge weg. Admins sehen alles.
     */
    @EventHandler
    public void onSend(org.bukkit.event.player.PlayerCommandSendEvent e) {
        if (e.getPlayer().hasPermission("kuby.admin")) return;
        e.getCommands().removeIf(c -> c.indexOf(':') >= 0);
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("modus-befehle");
        if (s == null) return;
        String mode = plugin.modes().modeOf(e.getPlayer().getUniqueId());
        java.util.Set<String> hide = new java.util.HashSet<>();
        for (String label : s.getKeys(false)) {
            List<String> modes = s.getStringList(label);
            if (modes.isEmpty() || modes.contains(mode)) continue;
            hide.add(label.toLowerCase(Locale.ROOT));
            org.bukkit.command.Command cmd = org.bukkit.Bukkit.getCommandMap().getCommand(label);
            if (cmd != null && !anyAllowed(s, cmd, mode)) {
                hide.add(cmd.getName().toLowerCase(Locale.ROOT));
                for (String a : cmd.getAliases()) hide.add(a.toLowerCase(Locale.ROOT));
            }
        }
        e.getCommands().removeIf(c -> hide.contains(c.toLowerCase(Locale.ROOT)));
    }

    /** Ein Alias desselben Befehls ist im Modus erlaubt (dann den Befehl nicht ganz ausblenden). */
    private static boolean anyAllowed(ConfigurationSection s, org.bukkit.command.Command cmd, String mode) {
        List<String> names = new ArrayList<>(cmd.getAliases());
        names.add(cmd.getName());
        for (String n : names) {
            String k = n.toLowerCase(Locale.ROOT);
            if (!s.contains(k)) continue;
            List<String> modes = s.getStringList(k);
            if (modes.isEmpty() || modes.contains(mode)) return true;
        }
        return false;
    }

    /** Nach dem Betreten (Modus steht dann fest) die Vorschläge neu schicken. */
    @EventHandler
    public void onJoin(org.bukkit.event.player.PlayerJoinEvent e) {
        org.bukkit.entity.Player p = e.getPlayer();
        org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) p.updateCommands();
        }, 40L);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("modus-befehle");
        if (s == null || e.getPlayer().hasPermission("kuby.admin")) return;
        String msg = e.getMessage();
        if (msg.length() < 2) return;
        String label = msg.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        int colon = label.indexOf(':');
        if (colon >= 0) label = label.substring(colon + 1);
        if (!s.contains(label)) return;
        List<String> modes = s.getStringList(label);
        String mode = plugin.modes().modeOf(e.getPlayer().getUniqueId());
        if (modes.isEmpty() || modes.contains(mode)) return;
        e.setCancelled(true);
        List<String> names = new ArrayList<>();
        for (String m : modes) names.add(ModeService.label(m));
        Sfx.play(plugin, e.getPlayer(), Sfx.Kind.ERROR);
        Msg.send(e.getPlayer(), "<red>/" + label + " gibt es nur in " + String.join(" und ", names) + ".");
    }
}
