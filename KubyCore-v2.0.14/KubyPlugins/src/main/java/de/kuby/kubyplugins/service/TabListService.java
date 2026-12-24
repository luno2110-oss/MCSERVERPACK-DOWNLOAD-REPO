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
    private static final Key MODI = Key.key("kubytab", "modi");
    /** Normale Schrift: Name, Clan und Statistik bekommen sie ausdrücklich, damit keine Grafik-Schrift weitervererbt wird. */
    private static final Key DEFAULT = Key.key("minecraft", "default");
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

    /**
     * Grafik-Badges in den Listennamen? Der Listenname ist für alle Zuschauer gleich. Hat ein Java-Spieler online das
     * Pack abgelehnt (oder konnte es nicht laden), sähe er Kästchen: dann bekommen alle die Textvariante, bis er geht.
     * Wer das Pack noch lädt, zählt nicht (kein Umschalten bei jedem Join).
     */
    private boolean listGraphics() {
        if (!graphics()) return false;
        if (plugin.uiPack() == null) return true;
        for (Player o : Bukkit.getOnlinePlayers()) if (plugin.uiPack().refused(o)) return false;
        return true;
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
        boolean gfx = listGraphics();
        Component c = line(r.id(), p.getName(), t == null ? null : t.name(), extra, verified, gfx);
        String key = r.id() + "|" + (t == null ? "" : t.name()) + "|" + extra + "|" + verified + "|" + gfx + "|" + r.weight();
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

    /** Lucas Grafik als einzelnes Zeichen: nur dieses Zeichen bekommt die Grafik-Schrift, weiß, ohne Schatten. */
    static Component glyph(Key font, String ch) {
        return Component.text(ch).font(font).color(NamedTextColor.WHITE).decoration(TextDecoration.BOLD, false)
                .shadowColor(ShadowColor.none());
    }

    static Component glyph(String ch) {
        return glyph(TAB, ch);
    }

    /** Normaler Text in minecraft:default (eigene Komponente, erbt nichts vom Nachbarn). */
    static Component plain(String text, TextColor color) {
        return Component.text(text).font(DEFAULT).color(color).decoration(TextDecoration.BOLD, false);
    }

    /**
     * Eine Zeile ohne Server-Zustand (für den Selbsttest): Badge, Name, [Clan], Addon-Symbole, Haken. Tab-Fix 14.12.: Der
     * Elternknoten ist leer und steht in minecraft:default; Badge, Name, Clan und Haken sind Geschwister. Vorher hing der
     * Name am Badge-Zeichen und erbte dessen Schrift kubytab:ui, dadurch kamen im Spiel nur Kästchen.
     */
    public static Component line(String rankId, String name, String team, String extraMini, boolean verified, boolean graphics) {
        TabArt.Badge b = TabArt.badge(rankId);
        Component c = Component.text("").font(DEFAULT);
        c = c.append(graphics ? glyph(b.glyph())
                : plain(b.word(), TextColor.color(b.faceColor())).decoration(TextDecoration.BOLD, true));
        c = c.append(plain(" " + name, TextColor.color(b.nameColor())));
        if (team != null && !team.isBlank()) {
            String tn = team.length() > TEAM_MAX ? team.substring(0, TEAM_MAX - 1) + "…" : team;
            c = c.append(plain(" [" + tn + "]", TextColor.color(0xC9D1DC)));
        }
        if (extraMini != null && !extraMini.isEmpty()) c = c.append(plain(" ", NamedTextColor.WHITE)).append(Msg.parse(extraMini));
        if (verified) c = c.append(plain(" ", NamedTextColor.WHITE)).append(graphics ? glyph(TabArt.CHECK) : plain("✔", CHECK));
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
        int bars = 0;
        for (Object ignored : viewer.activeBossBars()) bars++;
        boolean gfx = graphics() && plugin.uiPack() != null && plugin.uiPack().javaPack(viewer);
        viewer.sendPlayerListHeaderAndFooter(head(mode, net, here, viewer.getPing(), gfx, bars),
                foot(gfx, plugin.getConfig().getBoolean("tabliste.banner", true)));
    }

    /** Wie {@link #head(String, int, int, int, boolean, int)} ohne Bossbars oben. */
    public static Component head(String mode, int net, int here, int ping, boolean graphics) {
        return head(mode, net, here, ping, graphics, 0);
    }

    /**
     * Leerzeilen über dem Logo. Die Kopfzeilen beginnen bei y = 10, jede ist 9 hoch; das Logo (50 hoch, ascent 43) ragt
     * 36 über seine Zeile. Bossbars (Info-Leiste, Abstand, Quest, Nebenquest) liegen ab y = 12 je 19 tiefer und werden
     * über die Tabliste gezeichnet (Survival-Beleg Tab-12). Darum: Logo-Oberkante ≥ 19 · Balken + 2, mindestens fünf
     * Zeilen (Vorgabe V2). Ohne Bossbar bleibt alles wie bisher.
     */
    public static int linesAbove(int bars, boolean graphics) {
        if (!graphics) return Math.max(1, (int) Math.ceil((19.0 * bars - 8) / 9));
        return Math.max(5, (int) Math.ceil((40.0 + 19 * bars) / 9));
    }

    /** Logo des Modus: SMP in kubytab:ui, Hub/Survival/Skyblock in kubytab:modi. */
    static Component logo(String mode) {
        return switch (mode) {
            case ModeService.SMP, ModeService.HARDCORE -> glyph(TAB, TabArt.LOGO_SMP);   // Hardcore: vorerst das SMP-Logo
            case ModeService.SURVIVAL -> glyph(MODI, TabArt.LOGO_SURVIVAL);
            case ModeService.SKYBLOCK -> glyph(MODI, TabArt.LOGO_SKYBLOCK);
            default -> glyph(MODI, TabArt.LOGO_HUB);
        };
    }

    /** Kopf: Leerzeilen, Logo, Leerzeile, Statistik. Die Werte ändern sich, das Layout bleibt stehen. */
    public static Component head(String mode, int net, int here, int ping, boolean graphics, int bars) {
        Component nl = Component.newline();
        Component c = Component.text("").font(DEFAULT);
        for (int i = 0; i < linesAbove(bars, graphics); i++) c = c.append(nl);
        if (graphics) c = c.append(logo(mode)).append(nl);
        else c = c.append(plain("KUBY " + ModeService.label(mode).toUpperCase(java.util.Locale.ROOT), STAR).decoration(TextDecoration.BOLD, true));
        Component dot = plain("  ·  ", NamedTextColor.DARK_GRAY);
        Component stats = plain("✦ ", STAR)
                .append(plain("NETZWERK ", NET)).append(plain(String.valueOf(net), NamedTextColor.WHITE)).append(dot)
                .append(plain(ModeService.label(mode).toUpperCase(java.util.Locale.ROOT) + " ", MODE))
                .append(plain(String.valueOf(here), NamedTextColor.WHITE)).append(dot)
                .append(plain("PING ", PING)).append(plain(ping + "ms", NamedTextColor.WHITE))
                .append(plain(" ✦", STAR));
        return c.append(nl).append(stats).append(nl);
    }

    /** Fuß: Lucas Banner (52 hoch, 44 über der Grundlinie: fünf Leerzeilen darüber) und die echten Befehle als Text. */
    public static Component foot(boolean graphics, boolean banner) {
        Component nl = Component.newline();
        Component dot = plain("   ·   ", NamedTextColor.DARK_GRAY);
        Component cmds = Component.text("").font(DEFAULT).append(plain("/vote", LIME)).append(dot).append(plain("/juwelenshop", LIME))
                .append(dot).append(plain("/discord", LIME));
        Component c = Component.text("").font(DEFAULT);
        if (graphics && banner) {
            for (int i = 0; i < 5; i++) c = c.append(nl);
            c = c.append(glyph(TabArt.FOOTER)).append(nl);
        } else {
            c = c.append(nl).append(plain("Unterstütze Kuby SMP mit Votes oder im Juwelenshop!", NamedTextColor.WHITE));
        }
        return c.append(nl).append(cmds).append(nl);
    }
}
