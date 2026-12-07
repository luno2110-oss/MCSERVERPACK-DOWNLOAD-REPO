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
 * Titel in Rot.
 *
 * <p>Oben „Now Playing“ (Song, Tempo, Abschnitt, Zeit, Ablauf-Leiste), darunter links die Songs mit „Wünschen“ (nur DJs),
 * rechts die Warteliste (DJ+ mit rotem Abzeichen, der eigene Wunsch hervorgehoben), dann „Dein Sound“ (je Richtung, wie
 * gedämpft es bei dir ankommt), unten die DJ-Ränge zum Kaufen und für Admins die Steuerung.
 */
public final class TechnoScreen {

    public static final int W = 390;

    static final TextColor RED = TextColor.color(0xFF2A3C), RED_SOFT = TextColor.color(0xFF6A74), WHITE = TextColor.color(0xF2F2F4),
            GRAY = TextColor.color(0x9A9AA6), DIM = TextColor.color(0x66666F), ACID = TextColor.color(0xB8FF3A), OFF = TextColor.color(0x5A5A62),
            JEWEL = TextColor.color(0x6BF07A);

    /** Eine Richtung: Name, Dämpfung 0..4 (4 = stumm). */
    public record Source(String name, int level) {}

    public record SongRow(String id, String name, int bpm, int secs, boolean playing) {}

    public record QueueRow(int pos, String name, String song, boolean plus, boolean mine) {}

    /**
     * Zustand: Song und Abschnitt, Teil/Zeit, Abstand (-1 = weit weg), Quellen, Songs, Warteliste (die ersten Plätze und
     * die Gesamtzahl), Rang (0 kein DJ, 1 DJ, 2 DJ+), Preise, Juwelen, Admin.
     */
    public record View(String song, int bpm, String section, List<String> sections, int active, int part, int parts, int secs,
                       int total, int dist, List<Source> sources, boolean on, boolean admin, double radius,
                       List<SongRow> songs, List<QueueRow> queue, int queueSize, int rank, long priceDj, long pricePlus, long jewels) {}

    public interface Actions {
        Consumer<Player> toggle();

        Consumer<Player> radius(int delta);

        Consumer<Player> here();

        Consumer<Player> remove();

        Consumer<Player> refresh();

        Consumer<Player> request(String song);

        Consumer<Player> cancel();

        Consumer<Player> buy(int tier);

        Consumer<Player> skip();
    }

    private TechnoScreen() {
    }

    static String time(int s) {
        return (s / 60) + ":" + String.format("%02d", s % 60);
    }

    static String levelText(int lv) {
        return switch (lv) {
            case 0 -> "FREI";
            case 1 -> "DUMPF 1";
            case 2 -> "DUMPF 2";
            case 3 -> "NUR BASS";
            default -> "STUMM";
        };
    }

    /** Höhe des Fensters für diesen Zustand. */
    public static int height(View v) {
        return layout(null, v, null);
    }

    public static Canvas canvas(View v, Actions a) {
        Canvas c = new Canvas(W).heading("Technobunker", RED);
        layout(c, v, a);
        return c;
    }

    /** Zeichnet (c != null) bzw. misst nur (c == null); gibt die Höhe zurück. */
    private static int layout(Canvas c, View v, Actions a) {
        boolean draw = c != null;
        // Kopf
        if (draw) {
            c.box(0, 0, W, 51, KitData.Box.HX_HEAD);
            c.item(10, 10, Material.MUSIC_DISC_5, true, KitData.Icon.STAR);
            c.title(46, 11, "TECHNOBUNKER", false, RED);
            c.text(47, 33, "HARDTECH · RAUMKLANG AUS 9 QUELLEN", GRAY, false);
            c.textRight(380, 12, v.on() ? "● LIVE" : "○ AUS", v.on() ? RED : OFF, true);
            c.smallButton(380 - 54, 26, 54, KitData.Small.TECH, "↻ Neu", WHITE, true);
            c.action(380 - 54, 26, 54, 16, a.refresh(), "Anzeige auffrischen");
        }
        // Now Playing (kompakt: ohne Scrollen, auch mit Zurück-Knopf)
        int y = 55;
        if (draw) {
            c.box(0, y, W, 58, KitData.Box.HX_CARD);
            c.text(10, y + 7, Canvas.caps("Now Playing"), RED_SOFT, true);
            c.textRight(380, y + 7, v.bpm() + " BPM · Teil " + (v.part() + 1) + "/" + v.parts() + " · " + time(v.secs()) + " / " + time(v.total()),
                    DIM, false);
            String sec = v.section() == null ? "" : "  ·  " + v.section().toUpperCase(java.util.Locale.ROOT);
            boolean drop = v.section() != null && (v.section().startsWith("Acid") || v.section().startsWith("Drop"));
            c.text(10, y + 18, List.of(Canvas.Span.bold(v.on() ? v.song() : "—", WHITE), Canvas.Span.bold(sec, drop ? ACID : RED_SOFT)), W - 20);
            c.bar(10, y + 29, W - 20, v.total() == 0 ? 0 : v.secs() / (double) v.total(), KitData.Fill.RED);
            int n = Math.max(1, v.sections().size()), gap = 3, bw = (W - 20 - gap * (n - 1)) / n;
            for (int i = 0; i < v.sections().size(); i++) {
                boolean cur = i == v.active();
                int x = 10 + i * (bw + gap);
                c.smallButton(x, y + 38, bw, cur ? KitData.Small.TECH_ON : KitData.Small.TECH, Canvas.fit(v.sections().get(i), true, bw - 8),
                        cur ? WHITE : GRAY, true);
            }
        }
        y += 62;
        // Songs (links) und Warteliste (rechts): je Zeile eine Zeile Text, Warteliste bis 3 Plätze, Fußzeile nur bei Bedarf
        int shownQ = Math.min(3, v.queue().size());
        boolean mine = false;
        for (int i = 0; i < shownQ; i++) mine |= v.queue().get(i).mine();
        boolean more = v.queueSize() > shownQ, foot = more || mine;
        int rows = Math.max(v.songs().size(), Math.max(2, shownQ)), ch = 22 + 18 * rows + (foot ? 18 : 0), half = (W - 4) / 2;
        if (draw) {
            c.box(0, y, half, ch, KitData.Box.HX_CARD);
            c.text(10, y + 7, Canvas.caps("Songs"), RED_SOFT, true);
            c.textRight(half - 10, y + 7, v.rank() > 0 ? "du darfst wünschen" : "nur für DJs", DIM, false);
            int ry = y + 21;
            for (SongRow s : v.songs()) {
                int bw = 64, bx = half - 8 - bw;
                int nw = c.text(10, ry + 4, Canvas.fit(s.name(), true, half - 100), s.playing() ? RED : WHITE, true);
                c.text(14 + nw, ry + 4, Canvas.fit(s.bpm() + " BPM", false, bx - 18 - nw), DIM, false);
                c.action(10, ry, bx - 14, 16, null, s.name() + " · " + s.bpm() + " BPM · " + time(s.secs()));
                if (s.playing()) {
                    c.smallButton(bx, ry, bw, KitData.Small.TECH_ON, "▶ läuft", WHITE, true);
                    if (v.rank() > 0) c.action(bx, ry, bw, 16, a.request(s.id()), "Läuft gerade; trotzdem noch einmal wünschen");
                } else if (v.rank() > 0) {
                    c.smallButton(bx, ry, bw, KitData.Small.TECH, "Wünschen", WHITE, true);
                    c.action(bx, ry, bw, 16, a.request(s.id()), v.rank() >= 2 ? "In die Warteliste (DJ+: Platz 2 bis 5)"
                            : "Ans Ende der Warteliste");
                } else {
                    c.smallButton(bx, ry, bw, KitData.Small.DARK, "nur DJ", OFF, true);
                    c.action(bx, ry, bw, 16, null, "Songs wünschen dürfen nur DJs: Rang unten kaufen");
                }
                ry += 18;
            }
            int qx = half + 4;
            c.box(qx, y, half, ch, KitData.Box.HX_CARD);
            c.text(qx + 10, y + 7, Canvas.caps("Warteliste"), RED_SOFT, true);
            c.textRight(W - 10, y + 7, v.queueSize() + (v.queueSize() == 1 ? " Wunsch" : " Wünsche"), DIM, false);
            ry = y + 21;
            if (v.queue().isEmpty()) {
                c.text(qx + 10, ry + 4, "Leer – nach dem Song läuft", DIM, false);
                c.text(qx + 10, ry + 14, "der nächste der Reihe.", DIM, false);
            }
            for (QueueRow q : v.queue().subList(0, shownQ)) {
                c.text(qx + 10, ry + 4, "#" + q.pos(), q.mine() ? RED : GRAY, true);
                int nx = qx + 30, right = W - 10 - (q.plus() ? 26 : 0);
                c.text(nx, ry + 4, Canvas.fit(q.name(), true, right - nx), q.mine() ? WHITE : GRAY, true);
                if (q.plus()) c.textRight(W - 10, ry + 4, "DJ+", RED, true);
                c.action(qx + 6, ry, half - 12, 16, null, "#" + q.pos() + " " + q.name() + " wünscht " + q.song());
                ry += 18;
            }
            if (foot) {
                int fy = y + ch - 21;
                if (more) c.text(qx + 10, fy + 4, "+" + (v.queueSize() - shownQ) + " weitere", DIM, false);
                if (mine) {
                    int bw = 84;
                    c.smallButton(W - 10 - bw, fy, bw, KitData.Small.DARK, "Zurückziehen", RED_SOFT, true);
                    c.action(W - 10 - bw, fy, bw, 16, a.cancel(), "Deinen Wunsch aus der Warteliste nehmen");
                }
            }
        }
        y += ch + 4;
        // unten zwei Hälften: links Steuerung (Admins) oder Dein Sound, rechts Dein Sound (Admins) oder DJ-Rang
        int half2 = (W - 4) / 2, bh = 42;
        if (draw) {
            int sx = v.admin() ? half2 + 4 : 0;
            c.box(sx, y, half2, bh, KitData.Box.HX_CARD);
            c.text(sx + 8, y + 6, Canvas.caps("Dein Sound"), RED_SOFT, true);
            c.textRight(sx + half2 - 8, y + 6, v.dist() < 0 ? "zu weit weg" : v.dist() + " Blöcke", GRAY, false);
            int cw = (half2 - 16) / 4;
            for (int i = 0; i < v.sources().size() && i < 4; i++) {
                Source s = v.sources().get(i);
                int x = sx + 8 + i * cw;
                TextColor col = s.level() == 0 ? RED : s.level() >= 4 ? OFF : s.level() == 3 ? RED_SOFT : GRAY;
                c.text(x, y + 19, Canvas.fit(s.name(), false, cw - 4), col, false);
                c.bar(x, y + 30, cw - 4, Math.max(0, 4 - s.level()) / 4.0, KitData.Fill.RED);
                c.action(x, y + 17, cw - 2, 20, null, s.name() + ": " + levelText(s.level()));
            }
            if (v.admin()) {
                c.box(0, y, half2, bh, KitData.Box.HX_TILE);
                int x = 6, by = y + 4;
                c.smallButton(x, by, 72, v.on() ? KitData.Small.TECH_ON : KitData.Small.TECH, v.on() ? "Musik AN" : "Musik AUS", WHITE, true);
                c.action(x, by, 72, 16, a.toggle(), v.on() ? "Musik ausschalten" : "Musik einschalten");
                c.smallButton(x + 75, by, 50, KitData.Small.TECH, "Skip ›", WHITE, true);
                c.action(x + 75, by, 50, 16, a.skip(), "Nächster Song (Warteliste oder Reihe)");
                c.smallButton(x + 128, by, half2 - 140, KitData.Small.TECH, "Hier", WHITE, true);
                c.action(x + 128, by, half2 - 140, 16, a.here(), "Tanzfläche hier setzen: Mitte da, wo du stehst; Bühne in Blickrichtung");
                by += 20;
                c.smallButton(x, by, 22, KitData.Small.TECH, "−", WHITE, true);
                c.action(x, by, 22, 16, a.radius(-1), "Tanzfläche kleiner (Quellen rücken zusammen)");
                c.textCenter(x + 41, by + 4, "R " + (int) v.radius(), GRAY, false);
                c.smallButton(x + 60, by, 22, KitData.Small.TECH, "+", WHITE, true);
                c.action(x + 60, by, 22, 16, a.radius(1), "Tanzfläche größer");
                c.smallButton(x + 88, by, half2 - 100, KitData.Small.DARK, "Entfernen", RED, true);
                c.action(x + 88, by, half2 - 100, 16, a.remove(), "Tanzfläche entfernen");
            } else {
                int dx = half2 + 4;
                c.box(dx, y, half2, bh, KitData.Box.HX_TILE);
                c.text(dx + 8, y + 6, Canvas.caps("DJ-Rang"), RED_SOFT, true);
                c.textRight(W - 8, y + 6, v.jewels() + " Juwelen", JEWEL, false);
                int by = y + 20;
                if (v.rank() == 0) {
                    int w1 = (half2 - 20) / 2;
                    c.smallButton(dx + 8, by, w1, KitData.Small.TECH, "DJ · " + v.priceDj(), WHITE, true);
                    c.action(dx + 8, by, w1, 16, a.buy(1), "DJ: Songs in die Warteliste wünschen (" + v.priceDj() + " Juwelen)");
                    c.smallButton(dx + 12 + w1, by, w1, KitData.Small.TECH_ON, "DJ+ · " + v.pricePlus(), WHITE, true);
                    c.action(dx + 12 + w1, by, w1, 16, a.buy(2), "DJ+: Wünsche landen immer auf Platz 2 bis 5 (" + v.pricePlus() + " Juwelen)");
                } else if (v.rank() == 1) {
                    long up = v.pricePlus() - v.priceDj();
                    c.text(dx + 8, by + 4, "Du bist DJ", WHITE, true);
                    int w2 = 96;
                    c.smallButton(W - 8 - w2, by, w2, KitData.Small.TECH_ON, "DJ+ · " + up, WHITE, true);
                    c.action(W - 8 - w2, by, w2, 16, a.buy(2), "Auf DJ+: Wünsche auf Platz 2 bis 5 (" + up + " Juwelen)");
                } else {
                    c.text(dx + 8, by + 4, List.of(Canvas.Span.bold("Du bist DJ+", RED), Canvas.Span.of(" · Platz 2 bis 5", GRAY)), half2 - 16);
                }
            }
        }
        y += bh + 4;
        return y;
    }

    /** Selbsttest: Admin, Gast ohne Rang, DJ mit Wunsch, aus. */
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

            public Consumer<Player> request(String s) {
                return p -> { };
            }

            public Consumer<Player> cancel() {
                return p -> { };
            }

            public Consumer<Player> buy(int t) {
                return p -> { };
            }

            public Consumer<Player> skip() {
                return p -> { };
            }
        };
        List<String> secs = List.of("Intro", "Aufbau", "Drop", "Break", "Aufbau", "Drop 2", "Outro");
        List<Source> near = List.of(new Source("Mitte", 0), new Source("Ecken", 1), new Source("Bühne", 2), new Source("Hinten", 3));
        List<Source> far = List.of(new Source("Mitte", 3), new Source("Ecken", 4), new Source("Bühne", 4), new Source("Hinten", 4));
        List<SongRow> songs = List.of(new SongRow("bunker", "Bunker Dub", 128, 255, false),
                new SongRow("rotterdam", "Rotterdam Rave", 150, 204, true));
        List<QueueRow> q = List.of(new QueueRow(1, "JustKuby", "Bunker Dub", false, false),
                new QueueRow(2, "Rave_Queen_2026_XX", "Rotterdam Rave", true, true),
                new QueueRow(3, "Bassline", "Bunker Dub", false, false), new QueueRow(4, "Techno4Life", "Rotterdam Rave", true, false),
                new QueueRow(5, "Nachtschicht", "Bunker Dub", false, false));
        reg.accept("Technobunker Admin", () -> canvas(new View("Rotterdam Rave", 150, "Drop", secs, 2, 23, 64, 73, 204, 4, near, true, true,
                12, songs, q, 9, 2, 450, 950, 12_345), no));
        reg.accept("Technobunker Gast", () -> canvas(new View("Rotterdam Rave", 150, "Drop 2", secs, 5, 52, 64, 166, 204, 37, far, true,
                false, 4, songs, List.of(), 0, 0, 450, 950, 300), no));
        reg.accept("Technobunker DJ", () -> canvas(new View("Bunker Dub", 128, "Break", secs, 3, 33, 68, 123, 255, 2, near, true, false, 4,
                songs, q.subList(0, 2), 2, 1, 450, 950, 999_999), no));
        reg.accept("Technobunker aus", () -> canvas(new View("Bunker Dub", 128, null, secs, -1, 0, 68, 0, 255, -1, far, false, true, 4,
                songs, List.of(), 0, 2, 450, 950, 0), no));
    }
}
