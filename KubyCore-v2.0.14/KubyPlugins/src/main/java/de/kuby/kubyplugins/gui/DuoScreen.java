package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.League;
import de.kuby.kubyplugins.service.RtpQueueService;
import de.kuby.kubyplugins.service.RtpQueueService.State;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.DuoArt;
import de.kuby.kubyplugins.ui.DuoUi;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.JewelUi.*;

/**
 * Duo-RTP (Archiv „Kuby-Stats-Duo-RTP“ von ChatGPT Astra, 25.12.2026): Darstellung und Ablauf. Die Regeln der Warteschlange stehen
 * unverändert im {@link RtpQueueService}; das offene Fenster zeigt jede Änderung von selbst. Die Namen fahren nur beim Öffnen und
 * beim echten Treffer herein. Schließen und Zurück verlassen die Warteschlange nicht. Ohne Pack: RtpQueueMenu (Truhe).
 */
public final class DuoScreen {

    private static final int HEIGHT = 288;
    /** Nach einem Treffer geht das Fenster von selbst zu (Ticks), damit niemand vor dem Menü steht, während er angegriffen wird. */
    private static final long CLOSE_TICKS = 60;
    /** So viele Schritte fährt die eigene Karte beim Öffnen herein; danach sind die Tasten da. */
    private static final int OPEN_STEPS = 17;

    public record Person(String name, int trophies) {}

    /** foe: Gegner, nur bei PAIRED. */
    public record View(State state, Person own, Person foe, boolean motions) {}

    public record Actions(Consumer<Player> back, Consumer<Player> join, Consumer<Player> leave, Consumer<Player> close) {}

    /** Offenes Fenster je Spieler: Dialog-Zähler und Blickrichtung (wie bei der Börse). */
    private record Live(long generation, float yaw, float pitch) {}

    private static final Map<UUID, Live> LIVE = new ConcurrentHashMap<>();

    private final KubyPlugins plugin;
    /** Dieser Spieler klickt gerade „Beitreten“: sein Fenster zeigt der Klick selbst. */
    private static UUID joining;

    public DuoScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    // =================================================================================================================
    // Ablauf
    // =================================================================================================================

    public void open(Player p) {
        if (!plugin.uiPack().active(p)) {
            new RtpQueueMenu(plugin).open(p);
            return;
        }
        State s = plugin.rtpQueue().state(p.getUniqueId());
        show(p, s, s == State.OPEN || s == State.PAIRED);
    }

    /** Meldung der Warteschlange: ein offenes Fenster zeigt den neuen Stand. */
    public static void changed(KubyPlugins plugin, UUID id, State state) {
        Live l = LIVE.get(id);
        if (l == null || id.equals(joining)) return;
        Player p = Bukkit.getPlayer(id);
        // wie bei der Börse: nur, wenn das Menü noch vorne ist (keine Truhe offen, Blick unverändert)
        var top = p == null ? null : p.getOpenInventory().getTopInventory().getType();
        if (p == null || top != InventoryType.CRAFTING && top != InventoryType.CREATIVE || l.generation() != UiDialog.generation(p) || Math.abs(p.getLocation().getYaw() - l.yaw()) > .5f
                || Math.abs(p.getLocation().getPitch() - l.pitch()) > .5f) {
            LIVE.remove(id);
            return;
        }
        UiDialog.silently(() -> new DuoScreen(plugin).show(p, state, state == State.PAIRED));
    }

    private Person person(OfflinePlayer p) {
        return new Person(p.getName() == null ? "Unbekannt" : p.getName(), plugin.stats().get(p.getUniqueId()).trophies);
    }

    private void show(Player p, State state, boolean enter) {
        UUID foe = state == State.PAIRED ? plugin.rtpQueue().partner(p.getUniqueId()) : null;
        View v = new View(state, person(p), foe == null ? null : person(Bukkit.getOfflinePlayer(foe)), Canvas.motions(p));
        Actions a = new Actions(q -> {
            LIVE.remove(q.getUniqueId());
            new MainScreen(plugin).open(q);
        }, this::join, this::leave, q -> {
            LIVE.remove(q.getUniqueId());
            UiDialog.close(q);
        });
        Canvas fin = I18n.as(p, () -> {
            Canvas c = canvas(v, a, DuoArt.STEPS);
            c.onReturn(this::open);
            return c;
        });
        if (enter && v.motions()) {
            int steps = state == State.PAIRED ? DuoArt.STEPS : OPEN_STEPS;
            UiDialog.showRank(p, fin, IntStream.range(0, steps).toArray(), steps, t -> I18n.as(p, () -> canvas(v, a, t)), () -> { },
                    () -> true, null);
        } else UiDialog.show(p, fin, HEIGHT);
        long gen = UiDialog.generation(p);
        LIVE.put(p.getUniqueId(), new Live(gen, p.getLocation().getYaw(), p.getLocation().getPitch()));
        if (state == State.PAIRED) Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && UiDialog.generation(p) == gen) UiDialog.close(p);
        }, CLOSE_TICKS);
    }

    private void join(Player p) {
        joining = p.getUniqueId();
        String err;
        try {
            err = plugin.rtpQueue().join(p);
        } finally {
            joining = null;
        }
        if (err != null) Msg.send(p, "<red>" + err);
        State s = plugin.rtpQueue().state(p.getUniqueId());
        show(p, s, s == State.PAIRED);
    }

    private void leave(Player p) {
        String err = plugin.rtpQueue().leave(p.getUniqueId());
        Msg.send(p, err == null ? "<gray>Aus der Warteschlange entfernt." : "<red>" + err);
        show(p, plugin.rtpQueue().state(p.getUniqueId()), false);
    }

    // =================================================================================================================
    // Darstellung
    // =================================================================================================================

    /** step: Schritt des Einblendens (ab DuoArt.STEPS fertig). */
    public static Canvas canvas(View v, Actions a, int step) {
        State s = v.state();
        boolean queued = s == State.WAITING || s == State.RETRY, paired = s == State.PAIRED && v.foe() != null;
        DuoUi u = new DuoUi("Duo-RTP");
        u.plate("duo", false);
        u.head("DUO-RTP", a.close());
        u.left("SMP · Zufallsteleport für zwei", 54, 33, 156, LABEL, SOFT);
        u.text("1 gegen 1", 289, 22, 49, STRONG, CREAM);
        u.art(paired ? "vs_gold" : "vs", 152, 91, Canvas.Z_ICON);

        card(u, 0, v.own(), paired || s == State.OPEN ? step : DuoArt.STEPS);
        if (paired) card(u, 1, v.foe(), step);
        else u.emptyCard(1, queued ? "Suche …" : "Offen", "Gegner");
        if (paired) u.art("schwerter", 167, 154, Canvas.Z_ICON);
        else if (queued) u.art("sanduhr", 167, 154, Canvas.Z_ICON);

        String title, sub;
        int rgb;
        switch (s) {
            case WAITING -> { title = "Gegner gesucht"; sub = "Sobald jemand beitritt, werdet ihr zusammen teleportiert."; rgb = AQUA; }
            case RETRY -> { title = "Kein sicherer Ort gefunden"; sub = "Du bleibst in der Warteschlange."; rgb = GOLD; }
            case PAIRED -> { title = "Gegner gefunden"; sub = "Ihr seid am Kampfplatz. Das Duell beginnt!"; rgb = GREEN; }
            case EXPIRED -> { title = "Suche abgelaufen"; sub = "Niemand ist beigetreten. Du kannst erneut suchen."; rgb = GOLD; }
            case BUSY -> { title = "Du bist gerade beschäftigt"; sub = "Beende zuerst deine aktuelle Aktion."; rgb = 0xffb468; }
            case COMBAT -> { title = "Du bist bereits im Kampf"; sub = "Nach dem Kampf kannst du wieder beitreten."; rgb = RED; }
            default -> { title = "Bereit zum Duell?"; sub = "Der Kampf beginnt direkt nach dem Zufallsteleport."; rgb = CREAM; }
        }
        u.caption(title, rgb);
        u.text(sub, 180, 225, 323, REGULAR, WHITE);

        u.text("Zurück", 69.5, 263, 66, STRONG, WHITE);
        u.hit(10, 252, 97, 27, "Zurück", a.back());
        u.canvas().markBack(a.back());
        if (queued) u.main("Warteschlange verlassen", "red", "gates", a.leave());
        else if (s == State.PAIRED) u.main("Kampf läuft", "off", "check", null);
        else if (s == State.BUSY || s == State.COMBAT) u.main("Beitreten", "off", "gates", null);
        else u.main(s == State.EXPIRED ? "Erneut beitreten" : "Warteschlange beitreten", "blue", "gates", a.join());

        if (v.motions()) {
            u.scene("duo_himmel", 4, 0);
            u.scene("duo_sterne", 5, 0);
            u.scene("duo", 12, 0);
            if (queued) u.scene("duo_suche");
        }
        return u.canvas();
    }

    private static void card(DuoUi u, int side, Person p, int step) {
        League l = League.of(p.trophies());
        u.card(side, Canvas.lit(p.name()), l.ordinal(), l.label(), Msg.coins(p.trophies()), step);
    }

    /** Beispiele für Selbsttest und Vorschau: alle Zustände, lange Namen und jeder Schritt des Einblendens. */
    public static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        Actions a = new Actions(no, no, no, no);
        Person luca = new Person("Luca", 330), fox = new Person("VioletFox", 873);
        for (State s : State.values()) {
            View v = new View(s, luca, s == State.PAIRED ? fox : null, true);
            reg.accept("Duo-RTP " + s, () -> canvas(v, a, DuoArt.STEPS));
        }
        View lang = new View(State.PAIRED, new Person("Kuby_Network_001", 1_234_567), new Person("WWWWWWWWWWWWWWWW", 999_999_999), true);
        reg.accept("Duo-RTP lange Namen", () -> canvas(lang, a, DuoArt.STEPS));
        reg.accept("Duo-RTP ohne Bewegungen", () -> canvas(new View(State.OPEN, new Person("Luca", 0), null, false), a, DuoArt.STEPS));
        for (int t = 0; t < DuoArt.STEPS; t++) {
            int step = t;
            reg.accept("Duo-RTP Treffer Schritt " + t, () -> canvas(t(step) ? lang : new View(State.PAIRED, luca, fox, true), a, step));
        }
        reg.accept("Duo-RTP Öffnen Schritt 4", () -> canvas(new View(State.OPEN, luca, null, true), a, 4));
    }

    private static boolean t(int step) {
        return step % 2 == 1;
    }
}
