package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bug-Jäger-Bestenliste als Hologramm (Besitzer 13.12.2026): Top 10 nach Juwelen als Text-Anzeige an
 * {@code beta.bestenliste-ort} ("welt;x;y;z"), setzen mit /kp beta bestenliste hier, entfernen mit … aus.
 * Nicht gespeichert (wird nach jedem Start neu erzeugt), aktualisiert alle 30 Sekunden.
 */
public final class BetaBoard {

    private final KubyPlugins plugin;
    private TextDisplay display;
    private BukkitTask task;
    private BukkitTask quick;

    public BetaBoard(KubyPlugins plugin) {
        this.plugin = plugin;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 100L, 600L);
        // Tafel fehlt nach dem Entladen ihres Chunks: alle 2 s nur prüfen, ob sie wieder hin muss (statt bis zu 30 s Lücke)
        quick = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (display != null && display.isValid()) return;
            Location l = location();
            if (l != null && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) refresh();
        }, 140L, 40L);
    }

    public Location location() {
        String raw = plugin.getConfig().getString("beta.bestenliste-ort", "");
        String[] p = raw.split(";");
        if (p.length < 4) return null;
        World w = Bukkit.getWorld(p[0]);
        if (w == null) return null;
        try {
            return new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void set(Location l) {
        plugin.getConfig().set("beta.bestenliste-ort", l == null ? ""
                : l.getWorld().getName() + ";" + Math.round(l.getX() * 10) / 10.0 + ";" + Math.round(l.getY() * 10) / 10.0 + ";" + Math.round(l.getZ() * 10) / 10.0);
        plugin.saveConfig();
        remove();
        refresh();
    }

    public void refresh() {
        Location at = location();
        BugBounty bb = plugin.bugBounty();
        if (at == null || bb == null) {
            remove();
            return;
        }
        if (!at.isChunkLoaded()) return;
        String text = text(bb);
        if (display == null || !display.isValid()) {
            display = at.getWorld().spawn(at, TextDisplay.class, d -> {
                d.setPersistent(false);
                d.setBillboard(Display.Billboard.VERTICAL);
                d.setBackgroundColor(org.bukkit.Color.fromARGB(150, 12, 14, 30));
                d.setShadowed(true);
                d.setLineWidth(260);
                d.setViewRange(1.2f);
            });
        }
        display.text(Msg.parse(text));
    }

    static String text(BugBounty bb) {
        StringBuilder sb = new StringBuilder("<b><gradient:#7CF5FF:#FFD25A>🐞 BUG-JÄGER</gradient></b>\n<gray>Top 10 nach Juwelen · /bug\n");
        List<Map.Entry<UUID, long[]>> top = bb.top(10);
        if (top.isEmpty()) sb.append("\n<gray>Noch keine bewerteten Bugs.\n<white>Der erste Platz ist frei!");
        String[] col = {"<#F8D35A>", "<#D8DDE6>", "<#E0985A>"};
        for (int i = 0; i < top.size(); i++) {
            long[] t = top.get(i).getValue();
            sb.append("\n").append(i < 3 ? col[i] + "<b>" : "<white>").append(i + 1).append(". ")
                    .append(Msg.escape(bb.nameOf(top.get(i).getKey()))).append(i < 3 ? "</b>" : "")
                    .append(" <dark_gray>· <#F08CFF>").append(Msg.coins(t[0] + t[1])).append(" Juwelen");
        }
        return sb.toString();
    }

    public void remove() {
        if (display != null) display.remove();
        display = null;
    }

    public void shutdown() {
        if (task != null) task.cancel();
        if (quick != null) quick.cancel();
        remove();
    }
}
