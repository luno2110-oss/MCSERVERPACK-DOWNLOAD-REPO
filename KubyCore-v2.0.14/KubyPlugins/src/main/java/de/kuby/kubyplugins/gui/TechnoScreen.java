package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

/**
 * Technobunker-Fenster (v2.07, Wunsch des Besitzers: „eine Custom-UI in einem dunklen Techno-Look – mit Techno meine ich
 * Hardtech“): Schwarz und rotes Neon, gekantete Ecken wie Stahlblech (Kästen HX_HEAD, HX_CARD, HX_TILE, Knöpfe TECH),
 * Titel in Rot. Oben „Now Playing“ mit Abschnitt, Zeit, Balken und Ablauf-Leiste (Intro bis Outro, der laufende Abschnitt
 * leuchtet), darunter „Dein Sound“: je Richtung, wie gedämpft es gerade bei dir ankommt (frei, dumpf, nur Bass, stumm),
 * für Admins die Steuerung (an/aus, Radius, neu setzen, entfernen).
 */
public final class TechnoScreen {

    public static final int W = 390, HEIGHT = 290;

    static final TextColor RED = TextColor.color(0xFF2A3C), RED_SOFT = TextColor.color(0xFF6A74), WHITE = TextColor.color(0xF2F2F4),
            GRAY = TextColor.color(0x9A9AA6), DIM = TextColor.color(0x66666F), ACID = TextColor.color(0xB8FF3A), OFF = TextColor.color(0x5A5A62);

    /** Eine Richtung: Name, was von dort kommt, Dämpfung 0..4 (4 = stumm). */
    public record Source(String name, String what, int level) {}

    /**
     * section = laufender Abschnitt, sections = Ablauf, part/parts = Teil im Track, secs/total = Zeit, dist = Abstand
     * zur Tanzfläche (-1 = zu weit), on = Musik an, admin = Steuerung zeigen, radius = Tanzfläche.
     */
    public record View(String section, List<String> sections, int active, int part, int parts, int secs, int total, int dist,
                       List<Source> sources, boolean on, boolean admin, double radius) {}

    public interface Actions {
        Consumer<Player> toggle();

        Consumer<Player> radius(int delta);

        Consumer<Player> here();

        Consumer<Player> remove();

        Consumer<Player> refresh();
    }

    private TechnoScreen() {
    }

    static String time(int s) {
        return (s / 60) + ":" + String.format("%02d", s % 60);
    }

    static String levelText(int lv) {
        return switch (lv) {
            case 0 -> "FREI";
            case 1 -> "DUMPF ·1";
            case 2 -> "DUMPF ·2";
            case 3 -> "NUR BASS";
            default -> "STUMM";
        };
    }

    public static Canvas canvas(View v, Actions a) {
        Canvas c = new Canvas(W).heading("Technobunker", RED);
        // Kopf: Platte, Titel in Rot, Untertitel
        c.box(0, 0, W, 51, KitData.Box.HX_HEAD);
        c.item(10, 10, Material.MUSIC_DISC_5, true, KitData.Icon.STAR);
        c.title(46, 11, "TECHNOBUNKER", false, RED);
        c.text(47, 33, "HARDTECH · 128 BPM · RAUMKLANG AUS 9 QUELLEN", GRAY, false);
        String st = v.on() ? "● LIVE" : "○ AUS";
        c.textRight(380, 12, st, v.on() ? RED : OFF, true);
        c.smallButton(380 - 54, 26, 54, KitData.Small.TECH, "↻ Neu", WHITE, true);
        c.action(380 - 54, 26, 54, 16, a.refresh(), "Anzeige auffrischen");

        // Now Playing
        int y = 55;
        c.box(0, y, W, 84, KitData.Box.HX_CARD);
        c.text(10, y + 8, Canvas.caps("Now Playing"), RED_SOFT, true);
        c.textRight(380, y + 8, "Teil " + (v.part() + 1) + "/" + v.parts(), DIM, false);
        String sec = v.section() == null ? "—" : v.section().toUpperCase(java.util.Locale.ROOT);
        c.text(10, y + 22, sec, v.section() != null && v.section().startsWith("Acid") ? ACID : WHITE, true);
        c.textRight(380, y + 22, time(v.secs()) + " / " + time(v.total()), GRAY, false);
        c.bar(10, y + 37, W - 20, v.total() == 0 ? 0 : v.secs() / (double) v.total(), KitData.Fill.RED);
        // Ablauf-Leiste: Abschnitte als Kacheln, der laufende leuchtet rot
        int n = Math.max(1, v.sections().size()), gap = 3, bw = (W - 20 - gap * (n - 1)) / n;
        for (int i = 0; i < v.sections().size(); i++) {
            String s = v.sections().get(i);
            boolean cur = i == v.active();
            int x = 10 + i * (bw + gap);
            c.smallButton(x, y + 52, bw, cur ? KitData.Small.TECH_ON : KitData.Small.TECH, Canvas.fit(s, true, bw - 8),
                    cur ? WHITE : GRAY, true);
        }
        c.text(10, y + 72, Canvas.fit("Kick und Bass: Mitte · Hats: Ecken · Synths: Bühne · Flächen: hinten", false, W - 20), DIM, false);

        // Dein Sound
        y += 88;
        c.box(0, y, W, 24 + 16 * v.sources().size(), KitData.Box.HX_CARD);
        c.text(10, y + 8, Canvas.caps("Dein Sound"), RED_SOFT, true);
        c.textRight(380, y + 8, v.dist() < 0 ? "zu weit weg" : v.dist() + " Blöcke zur Tanzfläche", GRAY, false);
        int ry = y + 22;
        for (Source s : v.sources()) {
            c.text(10, ry + 2, s.name(), WHITE, true);
            c.text(78, ry + 2, s.what(), DIM, false);
            int bx = 190, barW = 120;
            c.bar(bx, ry + 2, barW, Math.max(0, 4 - s.level()) / 4.0, KitData.Fill.RED);
            TextColor col = s.level() == 0 ? RED : s.level() >= 4 ? OFF : s.level() == 3 ? RED_SOFT : GRAY;
            c.textRight(380, ry + 2, levelText(s.level()), col, true);
            ry += 16;
        }

        // Steuerung (Admins) bzw. Hinweis
        y = ry + 6;
        if (v.admin()) {
            c.box(0, y, W, 42, KitData.Box.HX_TILE);
            c.text(10, y + 6, Canvas.caps("Steuerung"), RED_SOFT, true);
            int x = 10, by = y + 20;
            int w1 = 78;
            c.smallButton(x, by, w1, v.on() ? KitData.Small.TECH_ON : KitData.Small.TECH, v.on() ? "Musik AN" : "Musik AUS", WHITE, true);
            c.action(x, by, w1, 16, a.toggle(), v.on() ? "Musik ausschalten" : "Musik einschalten");
            x += w1 + 4;
            c.smallButton(x, by, 22, KitData.Small.TECH, "−", WHITE, true);
            c.action(x, by, 22, 16, a.radius(-1), "Tanzfläche kleiner (Quellen rücken zusammen)");
            x += 25;
            String r = "Radius " + (int) v.radius();
            c.text(x + 2, by + 4, r, GRAY, false);
            x += Canvas.width(r, false) + 6;
            c.smallButton(x, by, 22, KitData.Small.TECH, "+", WHITE, true);
            c.action(x, by, 22, 16, a.radius(1), "Tanzfläche größer");
            x += 26;
            int w2 = 96;
            c.smallButton(x, by, w2, KitData.Small.TECH, "Hier setzen", WHITE, true);
            c.action(x, by, w2, 16, a.here(), "Mitte da, wo du stehst; Bühne in Blickrichtung");
            x += w2 + 4;
            int w3 = 380 - x;
            c.smallButton(x, by, w3, KitData.Small.DARK, "Entfernen", RED, true);
            c.action(x, by, w3, 16, a.remove(), "Tanzfläche entfernen");
        } else {
            c.box(0, y, W, 26, KitData.Box.HX_TILE);
            c.text(10, y + 9, Canvas.fit("Näher ran = lauter · hinter Wänden dumpfer · Regler: Jukebox", false, W - 20), DIM, false);
        }
        return c;
    }

    /** Selbsttest: Admin, Gast, stumm, Acid. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Actions no = new Actions() {
            public Consumer<Player> toggle() {
                return p -> { };
            }

            public Consumer<Player> radius(int d) {
                return p -> { };
            }

            public Consumer<Player> here() {
                return p -> { };
            }

            public Consumer<Player> remove() {
                return p -> { };
            }

            public Consumer<Player> refresh() {
                return p -> { };
            }
        };
        List<String> secs = List.of("Intro", "Aufbau", "Drop", "Break", "Aufbau", "Acid", "Outro");
        List<Source> near = List.of(new Source("Mitte", "Kick, Bass", 0), new Source("Ecken", "Hats, Claps", 1),
                new Source("Bühne", "Synths", 2), new Source("Hinten", "Flächen", 3));
        List<Source> far = List.of(new Source("Mitte", "Kick, Bass", 3), new Source("Ecken", "Hats, Claps", 4),
                new Source("Bühne", "Synths", 4), new Source("Hinten", "Flächen", 4));
        reg.accept("Technobunker Admin", () -> canvas(new View("Drop", secs, 2, 23, 68, 86, 255, 4, near, true, true, 12), no));
        reg.accept("Technobunker Gast", () -> canvas(new View("Acid", secs, 5, 52, 68, 195, 255, 37, far, true, false, 4), no));
        reg.accept("Technobunker aus", () -> canvas(new View(null, secs, -1, 0, 68, 0, 255, -1, far, false, true, 4), no));
    }
}
