package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * In der Beta gesperrte Bereiche (v2.07, Wunsch des Besitzers): Cosmetics, Möbel und Pets sind noch nicht fertig. Gilt,
 * solange beta.modus an ist; welche Bereiche, steht in beta.gesperrt. Das Team (kuby.admin) kommt trotzdem hinein, damit
 * es weiterbauen und testen kann.
 *
 * <p>Gesperrt wird an zwei Stellen: die Befehle (/cosmetics, /pet, /moebel und ihre Aliase) und die Fenster selbst
 * (CosmeticsScreen, PetScreen, Möbel- und Pet-Seite im Juwelenshop), damit auch Knöpfe in anderen Menüs nicht hineinführen.
 */
public final class BetaLocks implements Listener {

    public static final String COSMETICS = "cosmetics", FURNITURE = "moebel", PETS = "pets";

    /** Befehl (ohne /, klein) -> Bereich. */
    private static final Map<String, String> COMMANDS = Map.ofEntries(
            Map.entry("cosmetics", COSMETICS), Map.entry("cosmetic", COSMETICS), Map.entry("kosmetik", COSMETICS),
            Map.entry("pet", PETS), Map.entry("pets", PETS), Map.entry("haustier", PETS), Map.entry("haustiere", PETS),
            Map.entry("moebel", FURNITURE), Map.entry("möbel", FURNITURE), Map.entry("furniture", FURNITURE));

    private final KubyPlugins plugin;

    public BetaLocks(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    /** Ist der Bereich gerade gesperrt (Beta an und in beta.gesperrt)? */
    public static boolean locked(String feature) {
        KubyPlugins pl = KubyPlugins.get();
        if (pl == null || !pl.getConfig().getBoolean("beta.modus", false)) return false;
        List<String> list = pl.getConfig().getStringList("beta.gesperrt");
        for (String s : list) if (s.trim().equalsIgnoreCase(feature)) return true;
        return false;
    }

    /**
     * Für Fenster und Knöpfe: true = gesperrt (der Spieler bekommt die Meldung), dann nicht öffnen. Das Team darf immer.
     */
    public static boolean blocked(Player p, String feature) {
        if (p == null || p.hasPermission("kuby.admin") || !locked(feature)) return false;
        Msg.send(p, "<#C8A2FF>" + label(feature) + " <gray>kommen nach der Beta. <dark_gray>(In der Beta noch gesperrt)");
        de.kuby.kubyplugins.util.Sfx.play(KubyPlugins.get(), p, de.kuby.kubyplugins.util.Sfx.Kind.ERROR);
        return true;
    }

    public static String label(String feature) {
        return switch (feature) {
            case COSMETICS -> "Cosmetics";
            case FURNITURE -> "Möbel";
            case PETS -> "Haustiere";
            default -> feature;
        };
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        String msg = e.getMessage();
        if (msg.length() < 2) return;
        String cmd = msg.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        int colon = cmd.indexOf(':');
        if (colon >= 0) cmd = cmd.substring(colon + 1);
        String feature = COMMANDS.get(cmd);
        if (feature != null && blocked(e.getPlayer(), feature)) e.setCancelled(true);
    }

    /** Selbsttest: mit Beta an sind die drei Bereiche gesperrt, mit Beta aus nicht. Fehlerbeschreibung oder null. */
    public String check() {
        boolean was = plugin.getConfig().getBoolean("beta.modus", false);
        try {
            plugin.getConfig().set("beta.modus", true);
            for (String f : new String[]{COSMETICS, FURNITURE, PETS}) {
                if (!locked(f)) return f + " ist in der Beta nicht gesperrt (beta.gesperrt)";
            }
            plugin.getConfig().set("beta.modus", false);
            if (locked(COSMETICS)) return "Cosmetics auch ohne Beta gesperrt";
        } finally {
            plugin.getConfig().set("beta.modus", was);
        }
        return null;
    }
}
