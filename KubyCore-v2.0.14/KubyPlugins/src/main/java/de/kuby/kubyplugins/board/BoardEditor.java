package de.kuby.kubyplugins.board;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.board.BoardLayout.Kind;
import de.kuby.kubyplugins.board.BoardService.Board;
import de.kuby.kubyplugins.editor.EditorService;
import de.kuby.kubyplugins.staff.KadminScreens;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.FineTune;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.util.Teleports;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Bereich „Ranglisten-Tafeln“ in /kp editor (Luca 24.12.2026): alle Tafeln zusammen anordnen (Form, Radius, Abstand, Winkel,
 * Größe, Position) oder jede einzeln verschieben, drehen und in der Größe ändern. Gerechnet und gespeichert wird in
 * {@link BoardArrange} und {@link BoardService}.
 */
public final class BoardEditor implements Listener {

    private static final int W = KadminScreens.W;
    private static final TextColor GOLD = TextColor.color(0xF4D46A), GOLD_SOFT = TextColor.color(0xF2DA90), GRAY = TextColor.color(0xACA48E),
            DIM = TextColor.color(0x7E7868), LIGHT = TextColor.color(0xE8E0D8), RED = TextColor.color(0xFF5A5A), ON_GREEN = TextColor.color(0x06240E);
    private static final FineTune.Style FINE = new FineTune.Style(KitData.Small.DARK, KitData.Small.GREEN, KitData.Small.GOLD, LIGHT, ON_GREEN,
            GOLD_SOFT, GRAY);
    /** Reiter „Alle zusammen“. */
    private static final String ALL = "";

    /** Reiter: id der Tafel (leer = alle zusammen) und Beschriftung. */
    record Tab(String id, String label) {}

    /** Was die Seite zeigt; a nur bei „alle zusammen“, sonst size und sub der einen Tafel. */
    record View(List<Tab> tabs, String active, String title, String sub, BoardArrange a, double size, double step, int turn, boolean fine,
                boolean armed) {}

    private static final class Session {
        String id = ALL;
        double step = 0.5;
        int turn = 5;
        boolean fine, armed;
    }

    private final KubyPlugins plugin;
    private final BoardService boards;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public BoardEditor(KubyPlugins plugin, BoardService boards) {
        this.plugin = plugin;
        this.boards = boards;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        sessions.remove(e.getPlayer().getUniqueId());
    }

    // =================================================================================================================
    // Einträge im Editor
    // =================================================================================================================

    public List<EditorService.Tool> tools() {
        List<EditorService.Tool> out = new ArrayList<>();
        List<Board> all = boards.all();
        if (!all.isEmpty()) {
            out.add(EditorService.Tool.open("alle", "Alle Tafeln zusammen", "Form, Radius, Abstand, Winkel, Größe und Position", Material.COMPASS,
                    p -> open(p, ALL)));
        }
        for (Board b : all) {
            out.add(EditorService.Tool.open("tafel-" + b.id, "Tafel " + name(b), b.world + " · " + where(b.x, b.y, b.z), icon(b.kind), p -> open(p, b.id)));
        }
        out.add(EditorService.Tool.of("aufstellen", "Alle drei um mich aufstellen", "Halbkreis um dich, vorhandene Tafeln wandern mit", Material.OAK_SIGN,
                p -> p.performCommand("kp tafel halbkreis")));
        out.add(EditorService.Tool.open("werte", "Plätze und Sichtweite", "Plätze je Tafel, ab wann man sie sieht, wie oft sie neu zählen",
                Material.COMPARATOR, p -> new KadminScreens(plugin).config(p, "tafeln", 0)));
        for (Kind k : Kind.values()) {
            out.add(EditorService.Tool.of("neu-" + k.id, "Weitere Tafel: " + k.label, "Stellt eine zusätzliche Tafel vor dich", icon(k),
                    p -> p.performCommand("kp tafel setzen " + k.id)));
        }
        return out;
    }

    private static Material icon(Kind k) {
        return switch (k) {
            case SPIELZEIT -> Material.CLOCK;
            case TROPHAEEN -> Material.GOLD_INGOT;
            case TEAMS -> Material.SHIELD;
        };
    }

    /** „Spielzeit“, bei weiteren Tafeln derselben Art „Spielzeit 2“. */
    private static String name(Board b) {
        return b.kind.label + b.id.substring(b.kind.id.length()).replace('-', ' ');
    }

    private static String where(double x, double y, double z) {
        return FineTune.label(x) + " " + FineTune.label(y) + " " + FineTune.label(z);
    }

    // =================================================================================================================
    // Seite
    // =================================================================================================================

    private static int bw(String label) {
        return Canvas.width(label, true) + 14;
    }

    private static int button(Canvas c, int x, int y, int w, String label, KitData.Small style, TextColor color, Consumer<Player> act, String hover) {
        if (w <= 0) w = bw(label);
        c.smallButton(x, y, w, style, label, color, true);
        if (act != null) c.action(x, y, w, KitData.SMALL_H, act, hover);
        return w;
    }

    private static int gold(Canvas c, int x, int y, String label, Consumer<Player> act, String hover) {
        return button(c, x, y, 0, label, KitData.Small.GOLD, GOLD_SOFT, act, hover);
    }

    private static void card(Canvas c, int y, int h, String caps) {
        c.box(0, y, W, h, KitData.Box.CASINO_DARK);
        c.text(10, y + 7, caps, GOLD_SOFT, true);
    }

    /** „Radius  −  6,5  +“ über 180 Pixel. */
    private static void value(Canvas c, int x, int y, String label, String value, String key, String by, Function<String, Consumer<Player>> go) {
        c.text(x, y + 4, label, GRAY, false);
        button(c, x + 60, y, 22, "−", FINE.normal(), LIGHT, go.apply(key + ":-"), label + " kleiner um " + by);
        c.textCenter(x + 110, y + 4, value, LIGHT, true);
        button(c, x + 138, y, 22, "+", FINE.normal(), LIGHT, go.apply(key + ":+"), label + " größer um " + by);
    }

    static Canvas render(View v, Function<String, Consumer<Player>> go) {
        Canvas c = new Canvas(W).heading("Kadmin", TextColor.color(0xF2B829));
        c.box(0, 0, W, 51, KitData.Box.CASINO);
        c.icon(10, 10, KitData.Icon.BRUSH, true);
        int back = bw("‹ Zurück"), room = 380 - back - 8 - 47;
        c.text(47, 14, Canvas.fit(v.title(), true, room), GOLD, true);
        c.text(47, 33, Canvas.fit(v.sub(), false, 378 - 47), GRAY, false);
        button(c, 380 - back, 9, back, "‹ Zurück", KitData.Small.DARK, LIGHT, go.apply("zurueck"), "Zurück");
        // Reiter: alle zusammen oder eine einzelne Tafel
        int x = 0, y = 55;
        for (Tab t : v.tabs()) {
            int w = bw(t.label());
            if (x + w > W) break;
            boolean on = t.id().equals(v.active());
            button(c, x, y, w, t.label(), on ? KitData.Small.GREEN : KitData.Small.DARK, on ? ON_GREEN : LIGHT, on ? null : go.apply("tab:" + t.id()),
                    t.label() + " bearbeiten");
            x += w + 3;
        }
        y += 20;
        BoardArrange a = v.a();
        if (a != null) {
            card(c, y, 62, "Anordnung");
            int fx = 380;
            for (String form : new String[]{"Reihe", "Halbkreis"}) {
                boolean on = a.row() == form.equals("Reihe");
                int w = bw(form);
                fx -= w;
                button(c, fx, y + 3, w, form, on ? KitData.Small.GREEN : KitData.Small.DARK, on ? ON_GREEN : LIGHT,
                        on ? null : go.apply("form:" + form.toLowerCase(java.util.Locale.ROOT)), on ? null
                                : form.equals("Reihe") ? "Alle nebeneinander, gerade wie an einer Wand" : "Im Bogen um die Mitte, jede schaut zur Mitte");
                fx -= 3;
            }
            String by = FineTune.label(v.step());
            value(c, 10, y + 22, a.row() ? "Entfernung" : "Radius", FineTune.label(a.radius()), "radius", by, go);
            value(c, 200, y + 22, "Abstand", FineTune.label(a.gap()), "abstand", by, go);
            if (a.row()) c.text(10, y + 46, "Eine Reihe hat keinen Winkel.", DIM, false);
            else value(c, 10, y + 42, "Winkel", FineTune.label(a.angle()) + "°", "winkel", v.turn() + "°", go);
            c.textRight(380, y + 46, Canvas.fit("Werte in Blöcken", false, 170), DIM, false);
            y += 65;
        }
        card(c, y, 104, "Position");
        c.textRight(380, y + 7, "aus Sicht des Betrachters", DIM, false);
        int ry = y + 20;
        FineTune.steps(c, 10, ry, v.step(), FINE, go);
        ry += 20;
        String[][] dirs = {{"‹ Links", "links"}, {"Rechts ›", "rechts"}, {"Hoch", "hoch"}, {"Runter", "runter"}, {"Näher", "vor"}, {"Weiter", "zurueck"}};
        int dw = (W - 20 - 5 * 4) / 6;
        for (int i = 0; i < dirs.length; i++) {
            button(c, 10 + i * (dw + 4), ry, dw, dirs[i][0], KitData.Small.GOLD, GOLD_SOFT, go.apply("mv:" + dirs[i][1]),
                    dirs[i][0].replace("‹ ", "").replace(" ›", "") + " um " + FineTune.label(v.step()));
        }
        FineTune.turn(c, 10, ry + 20, v.turn(), false, FINE, go);
        FineTune.size(c, 10, ry + 40, FineTune.label(v.size()), v.fine(), FINE, go);
        y += 107;
        card(c, y, 42, "Aktionen");
        x = 10;
        x += gold(c, x, y + 20, "Zu mir holen", go.apply("hier"), a != null ? "Du stehst danach in der Mitte, alle genau geordnet" : "Fünf Blöcke vor dich") + 3;
        x += gold(c, x, y + 20, "Eintippen", go.apply("genau"), "Alle Werte genau als Zahlen eintippen") + 3;
        x += button(c, x, y + 20, 0, "Hin", KitData.Small.DARK, LIGHT, go.apply("hin"), "Davor stellen und ansehen") + 3;
        x += button(c, x, y + 20, 0, "Im Chat", KitData.Small.DARK, LIGHT, go.apply("chat"), "Knöpfe im Chat: so siehst du die Tafeln beim Einstellen") + 3;
        if (a != null) {
            button(c, x, y + 20, 0, "Ordnen", KitData.Small.DARK, LIGHT, go.apply("ordnen"), "Jede Tafel genau auf ihren Platz, einzelne Änderungen fallen weg");
        } else {
            button(c, x, y + 20, 0, v.armed() ? "Sicher?" : "Löschen", v.armed() ? KitData.Small.GOLD : KitData.Small.DARK, RED,
                    go.apply(v.armed() ? "weg!" : "weg"), v.armed() ? "Jetzt wirklich entfernen" : "Entfernen (danach noch einmal bestätigen)");
        }
        return c;
    }

    // =================================================================================================================
    // Bedienung
    // =================================================================================================================

    private Session session(Player p) {
        return sessions.computeIfAbsent(p.getUniqueId(), k -> new Session());
    }

    private void open(Player p, String id) {
        Session s = session(p);
        s.id = id;
        s.armed = false;
        if (plugin.uiPack().active(p)) {
            show(p);
            return;
        }
        // ohne Pack: dieselben Einstellungen als Knöpfe im Chat
        chat(p, boards.board(id));
    }

    private void chat(Player p, Board b) {
        if (b == null) boards.panel(p, "<green>Alle Tafeln zusammen.");
        else boards.done(p, b, "<green>Tafel „" + name(b) + "“ gewählt.");
    }

    private void show(Player p) {
        Session s = session(p);
        List<Board> all = boards.all();
        if (all.isEmpty()) {
            plugin.editorScreen().category(p, "tafeln", 0);
            return;
        }
        Board b = boards.board(s.id);
        if (b == null) s.id = ALL;
        List<Tab> tabs = new ArrayList<>(List.of(new Tab(ALL, "Alle")));
        for (Board x : all) tabs.add(new Tab(x.id, name(x)));
        BoardArrange a = b == null ? boards.arrange(p) : null;
        String at = b == null ? a.world() + " · Mitte " + where(a.x(), a.y(), a.z()) + " · Blick " + FineTune.label(a.yaw()) + "°"
                : b.world + " · " + where(b.x, b.y, b.z) + " · Blick " + FineTune.label(b.yaw) + "°";
        UiDialog.show(p, render(new View(tabs, s.id, b == null ? "Alle Tafeln zusammen" : "Tafel " + name(b), at, a, b == null ? a.size() : b.size,
                s.step, s.turn, s.fine, s.armed), this::nav), KadminScreens.HEIGHT);
    }

    private Consumer<Player> nav(String key) {
        return p -> {
            if (p.hasPermission("kuby.admin")) go(p, key);
        };
    }

    private void go(Player p, String key) {
        Session s = session(p);
        boolean armed = s.armed;
        s.armed = false;
        String[] k = key.split(":", 2);
        String arg = k.length > 1 ? k[1] : "";
        int sign = arg.equals("-") ? -1 : 1;
        Board b = boards.board(s.id);
        if (b == null && !s.id.equals(ALL)) {
            // inzwischen von jemand anderem entfernt
            open(p, ALL);
            return;
        }
        switch (k[0]) {
            case "zurueck" -> {
                plugin.editorScreen().category(p, "tafeln", 0);
                return;
            }
            case "tab" -> s.id = arg;
            case "step" -> s.step = FineTune.clampStep(Double.parseDouble(arg));
            case "turn" -> s.turn = Integer.parseInt(arg);
            case "fine" -> s.fine = !s.fine;
            case "mv" -> change(p, b, arg, s.step);
            case "rot" -> change(p, b, "drehen", (double) sign * s.turn);
            case "size" -> change(p, b, "groesse", (b != null ? b.size : boards.arrange(p).size()) + sign * (s.fine ? 0.01 : 0.1));
            case "radius" -> change(p, b, "radius", boards.arrange(p).radius() + sign * s.step);
            case "abstand" -> change(p, b, "abstand", boards.arrange(p).gap() + sign * s.step);
            case "winkel" -> change(p, b, "winkel", boards.arrange(p).angle() + sign * s.turn);
            case "form" -> boards.apply(boards.arrange(p).withRow(arg.equals("reihe")), false);
            case "hier" -> {
                if (b != null) boards.change(b, p, "hier", null);
                else boards.apply(BoardService.changeAll(boards.arrange(p), p, "hier", null), true);
                Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
            }
            case "ordnen" -> {
                boards.apply(boards.arrange(p), true);
                Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
            }
            case "genau" -> {
                exact(p, b);
                return;
            }
            case "hin" -> goTo(p, b);
            case "chat" -> {
                UiDialog.close(p);
                chat(p, b);
                return;
            }
            case "weg" -> s.armed = true;
            case "weg!" -> {
                if (armed && b != null) {
                    boards.remove(b);
                    s.id = ALL;
                    Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
                    Msg.send(p, "<green>Tafel „" + name(b) + "“ entfernt.");
                }
            }
            default -> { }
        }
        show(p);
    }

    private void change(Player p, Board b, String op, double n) {
        if (b != null) boards.change(b, p, op, n);
        else boards.apply(BoardService.changeAll(boards.arrange(p), p, op, n), false);
    }

    /** Vor die Tafel stellen, bei allen zusammen in die Mitte. */
    private void goTo(Player p, Board b) {
        BoardArrange a = b == null ? boards.arrange(p) : null;
        World w = Bukkit.getWorld(b == null ? a.world() : b.world);
        if (w == null) {
            Msg.send(p, "<red>Diese Welt ist gerade nicht geladen.");
            return;
        }
        double r = b == null ? 0 : Math.toRadians(b.yaw), dist = b == null ? 0 : 6.25 * b.size;
        Location to = b == null ? new Location(w, a.x(), a.y() - 0.4, a.z(), (float) a.yaw(), 0)
                : new Location(w, b.x - Math.sin(r) * dist, b.y - 0.4, b.z + Math.cos(r) * dist, Location.normalizeYaw(b.yaw + 180), 0);
        Teleports.free(p).teleport(to);
    }

    /** Alle Werte als Zahlen eintippen, vorbefüllt mit den jetzigen. */
    private void exact(Player p, Board b) {
        BoardArrange a = b == null ? boards.arrange(p) : null;
        String id = b == null ? ALL : b.id;
        Canvas head = new Canvas(W).heading("Kadmin", TextColor.color(0xF2B829));
        head.box(0, 0, W, 40, KitData.Box.CASINO);
        head.icon(10, 4, KitData.Icon.COMPASS, true);
        head.text(47, 9, Canvas.fit("Genau eingeben: " + (b == null ? "alle Tafeln" : "Tafel " + name(b)), true, W - 57), GOLD, true);
        head.text(47, 22, Canvas.fit("Blöcke mit Komma oder Punkt · Blick und Winkel in Grad", false, W - 57), GRAY, false);
        Location at = b == null ? new Location(null, a.x(), a.y(), a.z()) : new Location(null, b.x, b.y, b.z);
        List<DialogInput> in = new ArrayList<>(FineTune.inputs(at, b == null ? (float) a.yaw() : b.yaw, b == null ? a.size() : b.size));
        if (a != null) {
            in.add(FineTune.text("radius", a.row() ? "Entfernung" : "Radius", FineTune.exact(a.radius())));
            in.add(FineTune.text("abstand", "Abstand zwischen den Tafeln", FineTune.exact(a.gap())));
            if (!a.row()) in.add(FineTune.text("winkel", "Winkel <gray>(statt Abstand)", FineTune.exact(a.angle())));
        }
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        DialogAction ok = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl) || !pl.hasPermission("kuby.admin")) return;
            String err = take(pl, id, a, response);
            Sfx.play(plugin, pl, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
            if (err != null) Msg.send(pl, "<red>" + Msg.escape(err));
            show(pl);
        }, once);
        DialogAction cancel = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) show(pl);
        }, once);
        UiDialog.open(p, UiDialog.dialog(p, head, in, List.of(ActionButton.create(Msg.parse("<#F4D46A><b>Übernehmen</b>"), null, 150, ok),
                ActionButton.create(Msg.parse("<#B0A6BE>‹ Zurück"), null, 150, cancel)), 2));
    }

    /** Eingaben übernehmen; Rückgabe: Fehler oder null. */
    private String take(Player p, String id, BoardArrange a, DialogResponseView r) {
        String[] err = new String[1];
        FineTune.Values v = FineTune.read(r, true, err);
        if (v == null) return err[0];
        if (Math.abs(v.x()) > 29_000_000 || Math.abs(v.z()) > 29_000_000 || v.y() < -128 || v.y() > 512) return "Dieser Ort liegt außerhalb der Welt.";
        if (a == null) {
            Board b = boards.board(id);
            if (b == null) return "Diese Tafel gibt es nicht mehr.";
            boards.put(b, v.x(), v.y(), v.z(), v.yaw(), v.size());
            return null;
        }
        Double radius = FineTune.parse(r.getText("radius")), gap = FineTune.parse(r.getText("abstand")), angle = a.row() ? null : FineTune.parse(r.getText("winkel"));
        if (radius == null || gap == null || !a.row() && angle == null) return (radius == null ? "Radius" : gap == null ? "Abstand" : "Winkel") + " ist keine Zahl.";
        BoardArrange to = a.at(a.world(), v.x(), v.y(), v.z(), v.yaw()).withSize(v.size()).withRadius(radius).withGap(gap);
        // Abstand und Winkel hängen zusammen: der Winkel gilt nur, wenn er geändert wurde
        if (angle != null && Math.abs(angle - a.angle()) > 0.001) to = to.withAngle(angle);
        boards.apply(to, false);
        return null;
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    /** Seiten mit kleinsten und größten Werten für Selbsttest und Bedrock-Prüfung. */
    public static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        List<Tab> tabs = List.of(new Tab(ALL, "Alle"), new Tab("spielzeit", "Spielzeit"), new Tab("trophaeen", "Trophäen"), new Tab("teams", "Teams"),
                new Tab("spielzeit-2", "Spielzeit 2"), new Tab("trophaeen-2", "Trophäen 2"), new Tab("teams-2", "Teams 2"));
        String far = "world_the_nether · -28999999,99 -128,75 -28999999,99 · Blick -179,99°";
        BoardArrange a = BoardArrange.first("hub", 0.5, 64.5, 0.5, 0, 0.8);
        reg.accept("Tafel-Editor Halbkreis", () -> render(new View(tabs.subList(0, 4), ALL, "Alle Tafeln zusammen", "hub · Mitte 0,5 64,5 0,5 · Blick 0°",
                a, 0.8, 0.5, 5, false, false), k -> p -> { }));
        reg.accept("Tafel-Editor Halbkreis groß", () -> render(new View(tabs, ALL, "Alle Tafeln zusammen", far,
                a.withSize(1.87).withRadius(38.75).withAngle(111.11), 1.87, 0.01, 90, true, false), k -> p -> { }));
        reg.accept("Tafel-Editor Reihe", () -> render(new View(tabs, ALL, "Alle Tafeln zusammen", far, a.withRow(true).withRadius(39.99).withGap(29.99),
                1.99, 5, 15, true, false), k -> p -> { }));
        for (boolean armed : new boolean[]{false, true}) {
            reg.accept("Tafel-Editor einzeln" + (armed ? " löschen" : ""), () -> render(new View(tabs, "trophaeen-2", "Tafel Trophäen 2", far, null, 1.99,
                    0.05, 1, armed, armed), k -> p -> { }));
        }
    }
}
