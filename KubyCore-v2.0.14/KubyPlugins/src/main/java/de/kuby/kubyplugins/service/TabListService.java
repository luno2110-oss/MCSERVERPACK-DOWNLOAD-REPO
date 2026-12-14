package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.TabArt;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tabliste (Besitzer 14.12.2026, Kuby-Tabliste-V2.zip, Grafiken von Luca in assets/kubytab, Schrift kubytab:ui):
 * oben das Modus-Logo (SMP: Lucas KUBY-SMP) und die Zeile
 * „✦ NETZWERK 86 · SMP 56 · PING 39ms ✦“, unten das Banner mit /vote, /juwelenshop und /discord. Je Spieler eine Zeile:
 * Kopf (Minecraft) → genau ein Rang-Badge → Name in Rangfarbe → [Team] → Symbole der Addons (Farmpass-Blatt, Herz)
 * → grüner Haken bei verlinktem Discord → Verbindungsbalken (Minecraft).
 *
 * Zuständig: Kopf, Fuß, Listennamen und Reihenfolge setzt nur dieser Dienst (sonst niemand im Projekt; ein fremdes
 * TAB-Plugin würde dagegen arbeiten, PLUGINS.md). Reihenfolge: höchster Rang zuerst (Gewicht aus luckperms.gruppen),
 * bei gleichem Rang sortiert Minecraft stabil nach Namen. Spalten verteilt Minecraft selbst (bis 20 Zeilen je Spalte,
 * 56 Spieler = 19 / 19 / 18). Namen werden nur neu gesetzt, wenn sich etwas ändert (kein Springen bei Ping-Updates).
 * Ohne Pack (oder tabliste.grafik: false) gibt es eine Textvariante.
 */
public final class TabListService implements Listener {

    private static final Key TAB = Key.key("kubytab", "ui");
    private static final Key SB = Key.key("kubyplugins", "sb");
    private static final TextColor STAR = TextColor.color(0xF2B829), NET = TextColor.color(0xFF9A2E), MODE = TextColor.color(0x5BD65B),
            PING = TextColor.color(0x7FD3FF), LIME = TextColor.color(0xA6F23A), CHECK = TextColor.color(0x55E05A);
    /** Längster Team-Name in der Liste; bei Platzmangel wird zuerst das Team gekürzt (Auftrag). */
    public static final int TEAM_MAX = 10;

    private final KubyPlugins plugin;
    private final Map<UUID, String> lastName = new HashMap<>();

    public TabListService(KubyPlugins plugin) {
        this.plugin = plugin;
        int every = Math.max(20, plugin.getConfig().getInt("tabliste.intervall-ticks", 40));
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, every);
    }

    private boolean on() {
        return plugin.getConfig().getBoolean("tabliste.aktiv", true);
    }

    private boolean graphics() {
        return plugin.getConfig().getBoolean("tabliste.grafik", true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!e.getPlayer().isOnline()) return;
            refresh(e.getPlayer());
            header(e.getPlayer());
        }, 10L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        lastName.remove(e.getPlayer().getUniqueId());
    }

    private void tick() {
        if (!on()) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            refresh(p);
            header(p);
        }
    }

    // =================================================================================================================
    // Rang
    // =================================================================================================================

    /** Ein Rang mit Gewicht (höher = weiter oben). */
    public record Rank(String id, int weight) {}

    /** Höchster anzuzeigender Rang: LuckPerms-Gruppen nach Gewicht, nur ausdrücklich gesetzte Rechte (OP zählt nicht). */
    public Rank rank(Player p) {
        List<LuckPermsSetup.Group> gs = new ArrayList<>(plugin.luckPerms() == null ? List.of() : plugin.luckPerms().groups());
        gs.sort(Comparator.comparingInt(LuckPermsSetup.Group::weight).reversed());
        for (LuckPermsSetup.Group g : gs) {
            if (has(p, "group." + g.name()) || (!g.perms().isEmpty() && !g.perms().get(0).equals("*") && has(p, g.perms().get(0))))
                return new Rank(g.name(), g.weight());
        }
        return new Rank("mitglied", 0);
    }

    private static boolean has(Player p, String perm) {
        return p.isPermissionSet(perm) && p.hasPermission(perm);
    }

    // =================================================================================================================
    // Zeile je Spieler
    // =================================================================================================================

    /** Listenname neu setzen, wenn er sich geändert hat (Rang, Team, Haken, Addon-Symbole). */
    public void refresh(Player p) {
        if (!on()) {
            p.playerListName(null);
            return;
        }
        Rank r = rank(p);
        TeamService.Team t = plugin.teams() == null ? null : plugin.teams().of(p.getUniqueId());
        String extra = plugin.namePrefix(p.getUniqueId());
        boolean verified = plugin.homes().verified(p.getUniqueId());
        Component c = line(r.id(), p.getName(), t == null ? null : t.name(), extra, verified, graphics());
        String key = r.id() + "|" + (t == null ? "" : t.name()) + "|" + extra + "|" + verified + "|" + graphics() + "|" + r.weight();
        if (!key.equals(lastName.get(p.getUniqueId()))) {
            lastName.put(p.getUniqueId(), key);
            p.playerListName(c);
            try {
                p.setPlayerListOrder(r.weight());
            } catch (Throwable ignored) {
                // ältere Server ohne Reihenfolge: Minecraft sortiert dann nur nach Namen
            }
        }
    }

    /** Lucas Grafik als Zeichen der Schrift kubytab:ui: weiß, ohne Schatten (seine Bilder bringen Kontur und Licht mit). */
    static Component glyph(String ch) {
        return Component.text(ch).font(TAB).color(NamedTextColor.WHITE).decoration(TextDecoration.BOLD, false)
                .shadowColor(ShadowColor.none());
    }

    /** Eine Zeile ohne Server-Zustand (für den Selbsttest): Badge, Name, [Team], Addon-Symbole, Haken. */
    public static Component line(String rankId, String name, String team, String extraMini, boolean verified, boolean graphics) {
        TabArt.Badge b = TabArt.badge(rankId);
        Component c = graphics ? glyph(b.glyph())
                : Component.text(b.word()).color(TextColor.color(b.faceColor())).decoration(TextDecoration.BOLD, true);
        c = c.append(Component.text(" " + name).color(TextColor.color(b.nameColor())).decoration(TextDecoration.BOLD, false));
        if (team != null && !team.isBlank()) {
            String tn = team.length() > TEAM_MAX ? team.substring(0, TEAM_MAX - 1) + "…" : team;
            c = c.append(Component.text(" [" + tn + "]", TextColor.color(0xC9D1DC)));
        }
        if (extraMini != null && !extraMini.isEmpty()) c = c.append(Component.text(" ")).append(Msg.parse(extraMini));
        if (verified) c = c.append(Component.text(" ")).append(graphics ? glyph(TabArt.CHECK) : Component.text("✔", CHECK));
        return c;
    }

    /** Spalten wie Minecraft sie verteilt (höchstens 20 Zeilen je Spalte): 56 Spieler = 19 / 19 / 18. */
    public static int[] columns(int players) {
        int cols = 1, rows = players;
        while (rows > 20) {
            cols++;
            rows = (players + cols - 1) / cols;
        }
        int[] out = new int[cols];
        for (int i = 0; i < players; i++) out[i / Math.max(1, rows)]++;
        return out;
    }

    // =================================================================================================================
    // Kopf und Fuß
    // =================================================================================================================

    private void header(Player viewer) {
        if (!on()) return;
        String mode = plugin.modes().modeOf(viewer.getUniqueId());
        int net = 0, here = 0;
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (!viewer.canSee(o)) continue;
            net++;
            if (mode.equals(plugin.modes().modeOf(o.getUniqueId()))) here++;
        }
        boolean gfx = graphics() && plugin.uiPack() != null && plugin.uiPack().javaPack(viewer);
        viewer.sendPlayerListHeaderAndFooter(head(mode, net, here, viewer.getPing(), gfx),
                foot(gfx, plugin.getConfig().getBoolean("tabliste.banner", true)));
    }

    /**
     * Kopf: Logo, Luft, Statistik. Die Werte ändern sich, das Layout bleibt stehen. Lucas Logo ist 50 hoch und steht 43
     * über der Grundlinie: fünf Leerzeilen darüber, eine darunter (Vorgabe V2, „je fünf zusätzliche Zeilen“).
     */
    public static Component head(String mode, int net, int here, int ping, boolean graphics) {
        Component nl = Component.newline();
        Component logo;
        int pre, pad;
        if (!graphics) {
            logo = Component.text("KUBY " + ModeService.label(mode).toUpperCase(java.util.Locale.ROOT), STAR).decoration(TextDecoration.BOLD, true);
            pre = 1;
            pad = 0;
        } else if (ModeService.SMP.equals(mode)) {
            logo = glyph(TabArt.LOGO_SMP);
            pre = 5;
            pad = 1;
        } else {
            String g = switch (mode) {
                case ModeService.SURVIVAL -> "\uE051";
                case ModeService.SKYBLOCK -> "\uE054";
                default -> "\uE052";     // Hub
            };
            logo = Component.text(g).font(SB).color(NamedTextColor.WHITE);
            pre = 4;                     // Scoreboard-Logo steht über der Grundlinie (ascent 31)
            pad = 0;
        }
        Component dot = Component.text("  ·  ", NamedTextColor.DARK_GRAY);
        Component stats = Component.text("✦ ", STAR)
                .append(Component.text("NETZWERK ", NET))
                .append(Component.text(net, NamedTextColor.WHITE)).append(dot)
                .append(Component.text(ModeService.label(mode).toUpperCase(java.util.Locale.ROOT) + " ", MODE))
                .append(Component.text(here, NamedTextColor.WHITE)).append(dot)
                .append(Component.text("PING ", PING))
                .append(Component.text(ping + "ms", NamedTextColor.WHITE))
                .append(Component.text(" ✦", STAR));
        Component c = Component.text("");
        for (int i = 0; i < pre; i++) c = c.append(nl);
        c = c.append(logo);
        for (int i = 0; i < pad; i++) c = c.append(nl);
        return c.append(nl).append(stats).append(nl);
    }

    /** Fuß: Lucas Banner (52 hoch, 44 über der Grundlinie: fünf Leerzeilen darüber) und die echten Befehle als Text. */
    public static Component foot(boolean graphics, boolean banner) {
        Component nl = Component.newline();
        Component dot = Component.text("   ·   ", NamedTextColor.DARK_GRAY);
        Component cmds = Component.text("/vote", LIME).append(dot).append(Component.text("/juwelenshop", LIME)).append(dot)
                .append(Component.text("/discord", LIME));
        Component c = Component.text("");
        if (graphics && banner) {
            for (int i = 0; i < 5; i++) c = c.append(nl);
            c = c.append(glyph(TabArt.FOOTER)).append(nl);
        } else {
            c = c.append(nl).append(Component.text("Unterstütze Kuby SMP mit Votes oder im Juwelenshop!", NamedTextColor.WHITE));
        }
        return c.append(nl).append(cmds).append(nl);
    }
}
