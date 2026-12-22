package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.HomeService;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.util.Teleports;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * /homes: Daten und Klicks (Teleport, Umbenennen, Löschen mit Nachfrage, neues Home, Platz kaufen). Das Aussehen kommt
 * aus {@link HomesPanel} (UI 2.0, Archiv „Kuby-Homes“). Ohne Pack: HomesMenu.
 */
public final class HomesScreen {

    /** Home: Name, Welt, Position, Löschen angefragt, Klicks. */
    public record Home(String name, String world, int x, int y, int z, boolean armed, Consumer<Player> teleport,
                       Consumer<Player> delete, Consumer<Player> rename) {
        public Home(String name, String world, int x, int y, int z, boolean armed, Consumer<Player> teleport, Consumer<Player> delete) {
            this(name, world, x, y, z, armed, teleport, delete, null);
        }
    }

    /** buy: Text auf dem Kauf-Knopf (null = keiner). info: Zeilen „so bekommst du mehr“. */
    public record View(List<Home> homes, int limit, Consumer<Player> add, String buy, Consumer<Player> buyClick,
                       List<String> info, Canvas.Paging paging) {
        public View(List<Home> homes, int limit, Consumer<Player> add, String buy, Consumer<Player> buyClick, List<String> info) {
            this(homes, limit, add, buy, buyClick, info, Canvas.Paging.FIRST);
        }
    }

    private final KubyPlugins plugin;
    /** Home, dessen Löschen gerade nachgefragt wird. */
    private static final Map<UUID, String> ARMED = new HashMap<>();

    public HomesScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    public void open(Player p) {
        open(p, 0);
    }

    public void open(Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new HomesMenu(plugin).open(p);
            return;
        }
        View v = view(p, page);
        UiDialog.show(p, I18n.as(p, () -> canvas(v)), 288);
    }

    private View view(Player p, int page) {
        UUID id = p.getUniqueId();
        HomeService hs = plugin.homes();
        String armed = ARMED.get(id);
        List<Home> homes = new ArrayList<>();
        for (Map.Entry<String, Location> e : hs.homes(id).entrySet()) {
            String name = e.getKey();
            Location loc = e.getValue();
            homes.add(new Home(name, loc.getWorld() == null ? "?" : world(loc.getWorld().getName()), loc.getBlockX(), loc.getBlockY(),
                    loc.getBlockZ(), name.equals(armed), pl -> {
                ARMED.remove(pl.getUniqueId());
                de.kuby.kubyplugins.ui.UiDialog.close(pl);
                Teleports.delayed(plugin, pl, loc, name);
            }, pl -> {
                if (!name.equals(ARMED.get(pl.getUniqueId()))) {
                    ARMED.put(pl.getUniqueId(), name);
                    Sfx.play(plugin, pl, Sfx.Kind.CLICK);
                } else {
                    ARMED.remove(pl.getUniqueId());
                    hs.delete(pl.getUniqueId(), name);
                    Sfx.play(plugin, pl, Sfx.Kind.FAIL);
                    Msg.send(pl, "<gray>Home <white>" + Msg.escape(name) + " <gray>gelöscht.");
                }
                open(pl, page);
            }, pl -> {
                // Umbenennen (Luca 19.12.2026): neuen Namen im Chat abfragen, danach das Fenster wieder öffnen
                ARMED.remove(pl.getUniqueId());
                de.kuby.kubyplugins.ui.UiDialog.close(pl);
                plugin.prompts().ask(pl, "Neuer Name für " + name + " (Buchstaben, Zahlen, _ und -):", text -> {
                    String err = hs.rename(pl.getUniqueId(), name, text);
                    if (err != null) Msg.send(pl, "<red>" + Msg.escape(err));
                    else Msg.send(pl, "<green>Home umbenannt: <white>" + Msg.escape(name) + " <gray>→ <white>" + HomeService.cleanName(text));
                    open(pl, page);
                });
            }));
        }
        boolean survival = ModeService.SURVIVAL.equals(plugin.modes().modeOf(id));
        var cfg = plugin.getConfig();
        List<String> info = new ArrayList<>();
        String buy = null;
        if (survival) {
            List<String> ranks = cfg.getStringList("homes.survival.ranks");
            info.add("Jeder hat " + cfg.getInt("homes.survival.base", 1) + " Home, ab Rang "
                    + (ranks.isEmpty() ? "Platin" : cap(ranks.get(0))) + " +1 je Rang.");
            info.add("Discord verlinken (/verify): +" + cfg.getInt("homes.survival.discord-bonus", 1)
                    + " · Farmpass: +" + cfg.getInt("farmpass.extra-homes", 2));
            info.add("Nicht am Spawn, im Casino und in der Farmwelt.");
        } else {
            int bought = hs.extraBought(id);
            buy = bought >= HomeService.MAX_BOUGHT ? null : "Platz kaufen · " + Msg.coins(hs.nextCost(id)) + " XP";
            info.add("Grundplätze: " + cfg.getInt("homes.default-limit", 1) + " · Voten: +1 · /verify mit Discord: +3");
            info.add("Ränge: bis 30 Plätze · gekauft: " + bought + " / " + HomeService.MAX_BOUGHT);
        }
        return new View(homes, hs.limit(p), this::newHome, buy, pl -> {
            String err = hs.buyExtra(pl);
            Sfx.play(plugin, pl, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
            Msg.send(pl, err == null ? "<green>Ein Homeplatz mehr!" : "<red>" + err);
            open(pl, page);
        }, info, new Canvas.Paging(page, pg -> pl -> open(pl, pg)));
    }

    private static String world(String w) {
        String l = w.toLowerCase(java.util.Locale.ROOT);
        if (l.contains("nether")) return "Nether";
        if (l.endsWith("_end") || l.contains("the_end")) return "End";
        if (l.contains("bau")) return "Bauwelt";
        if (l.contains("farm")) return "Farmwelt";
        return "Oberwelt";
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void newHome(Player p) {
        Map<String, Location> list = plugin.homes().homes(p.getUniqueId());
        int n = list.size() + 1;
        while (list.containsKey("home" + n)) n++;
        String name = "home" + n;
        String blocked = plugin.homes().blockedReason(p.getLocation());
        if (blocked != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + blocked);
        } else if (plugin.homes().set(p, name, p.getLocation())) {
            Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
            Msg.send(p, "<green>Home <white>" + name + " <green>gesetzt. <gray>Eigener Name: <white>/sethome <Name>");
        } else {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>Homelimit erreicht.");
        }
        open(p);
    }

    /** Fenster in der UI 2.0 ({@link HomesPanel}). */
    public static Canvas canvas(View v) {
        return HomesPanel.render(v);
    }
}
