package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Casino-Dialoge im Stil der Referenz-Clips: roter Kopf mit Goldrand und großer Goldschrift, grüner Filz, dunkle
 * Kästen mit Goldrand, kleine Knöpfe. Nur Layout; die Spiele liefern die Daten (Views) und die Klick-Aktionen.
 */
public final class CasinoScreens {

    public static final int W = 390;

    public static final TextColor GRAY = TextColor.color(0xACA48E);
    public static final TextColor LIGHT = TextColor.color(0xE8E0D8);
    public static final TextColor GOLD = TextColor.color(0xF4D46A);
    public static final TextColor GOLD_SOFT = TextColor.color(0xF2DA90);
    public static final TextColor ON_GOLD = TextColor.color(0x2C1C06);
    public static final TextColor ON_GREEN = TextColor.color(0x06240E);
    public static final TextColor BTN_GRAY = TextColor.color(0x8E8A84);
    public static final TextColor WHITE = NamedTextColor.WHITE;
    public static final TextColor RED = TextColor.color(0xFF5A5A);
    public static final TextColor GREEN = TextColor.color(0x6BF07A);

    private static final DecimalFormatSymbols DE = DecimalFormatSymbols.getInstance(Locale.GERMANY);

    private CasinoScreens() {
    }

    public static String num(long v) {
        return new DecimalFormat("#,##0", DE).format(v);
    }

    private static Component tip(String... lines) {
        var b = Component.text();
        boolean first = true;
        for (String line : lines) {
            if (line == null || line.isEmpty()) continue;
            if (!first) b.append(Component.newline());
            b.append(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(line));
            first = false;
        }
        return b.build();
    }

    private static String mineLine(RouletteView v, String key) {
        Long m = v.mine().get(key);
        return m == null ? null : "<gray>Dein Einsatz hier: <#F2C94C>" + num(m) + " Chips";
    }

    /** Kleiner Goldchip an der rechten oberen Ecke eines Felds, wenn dort ein eigener Einsatz liegt. */
    private static void marker(Canvas c, int right, int top, RouletteView v, String key) {
        if (v.mine().containsKey(key)) c.smallIcon(right - 6, top - 4, KitData.SmallIcon.S_CHIP_GOLD);
    }

    /** Experte: Zahlenraster 0 bis 36, Kolonnen 2:1, Dutzende, einfache Chancen. Gibt die Höhe zurück. */
    private static int expertGrid(Canvas c, int fy, RouletteView v, RouletteActions a, String sets) {
        int fh = 114;
        c.box(0, fy, W, fh, v.felt());
        c.text(12, fy + 7, Canvas.caps("Zahlen setzen"), WHITE, true);
        c.textRight(377, fy + 7, List.of(Canvas.Span.of("Zahl ", GRAY), Canvas.Span.of(v.straight() + ":1", WHITE),
                Canvas.Span.of(" · Dutzend ", GRAY), Canvas.Span.of("2:1", WHITE), Canvas.Span.of(" · Rest ", GRAY),
                Canvas.Span.of("1:1", WHITE)));
        int gy = fy + 18;
        int z = Canvas.Z_BOX + 1;
        // Null über alle drei Reihen
        c.box(10, gy, 24, 52, KitData.Box.FIELD_GREEN, z);
        c.textCenter(23, gy + 22, "0", WHITE, true);
        c.action(10, gy, 24, 52, a.field("ZAHL", 0), tip("Zahl <white>0</white> · Quote <white>" + v.straight() + ":1", sets, mineLine(v, "zahl:0")));
        marker(c, 34, gy, v, "zahl:0");
        for (int col = 0; col < 12; col++) {
            for (int r = 0; r < 3; r++) {
                int n = 3 * col + (3 - r);
                int x = 36 + 26 * col, y = gy + 18 * r;
                boolean red = de.kuby.kubyplugins.casino.RouletteTable.red(n);
                c.box(x, y, 24, 16, red ? KitData.Box.FIELD_RED : KitData.Box.FIELD_BLACK, z);
                c.textCenter(x + 13, y + 4, String.valueOf(n), WHITE, true);
                c.action(x, y, 24, 16, a.field("ZAHL", n), tip("Zahl <white>" + n + "</white> · Quote <white>" + v.straight() + ":1",
                        sets, mineLine(v, "zahl:" + n)));
                marker(c, x + 24, y, v, "zahl:" + n);
            }
        }
        for (int r = 0; r < 3; r++) {
            int k = 3 - r;
            int y = gy + 18 * r;
            c.box(348, y, 32, 16, v.fieldFelt(), z);
            c.textCenter(365, y + 4, "2:1", GOLD_SOFT, true);
            c.action(348, y, 32, 16, a.field("KOLONNE", k), tip(k + ". Kolonne · Quote <white>2:1",
                    "<gray>Alle Zahlen dieser Reihe", sets, mineLine(v, "kolonne" + k + ":" + k)));
            marker(c, 380, y, v, "kolonne" + k + ":" + k);
        }
        String[] dz = {"1–12", "13–24", "25–36"};
        for (int d = 0; d < 3; d++) {
            int x = 36 + 104 * d, y = gy + 54;
            c.box(x, y, 102, 16, v.fieldFelt(), z);
            c.textCenter(x + 52, y + 4, dz[d], WHITE, true);
            c.action(x, y, 102, 16, a.field("DUTZEND", d + 1), tip((d + 1) + ". Dutzend · Quote <white>2:1",
                    "<gray>Zahlen " + dz[d], sets, mineLine(v, "dutzend" + (d + 1) + ":" + (d + 1))));
            marker(c, x + 102, y, v, "dutzend" + (d + 1) + ":" + (d + 1));
        }
        String[][] ev = {{"NIEDRIG", "1–18", "felt"}, {"GERADE", "Gerade", "felt"}, {"ROT", "Rot", "red"},
                {"SCHWARZ", "Schwarz", "black"}, {"UNGERADE", "Ungerade", "felt"}, {"HOCH", "19–36", "felt"}};
        for (int i = 0; i < ev.length; i++) {
            int x = 36 + 57 * i, y = gy + 72;
            KitData.Box st = switch (ev[i][2]) {
                case "red" -> KitData.Box.FIELD_RED;
                case "black" -> KitData.Box.FIELD_BLACK;
                default -> v.fieldFelt();
            };
            c.box(x, y, 55, 16, st, z);
            boolean range = ev[i][1].contains("–");
            String label = range ? ev[i][1] : Canvas.caps(ev[i][1]);
            c.textCenter(x + 28, y + 4, label, WHITE, range || Canvas.width(label, true) <= 49);
            String key = ev[i][0].toLowerCase() + ":0";
            c.action(x, y, 55, 16, a.field(ev[i][0], 0), tip(ev[i][1] + " · Quote <white>1:1", sets, mineLine(v, key)));
            marker(c, x + 55, y, v, key);
        }
        return fh;
    }

    /** Kopf: Icon 32 px, großer Titel, graue Unterzeile. */
    private static void head(Canvas c, KitData.Icon icon, String title, String sub) {
        c.box(0, 0, W, 51, KitData.Box.CASINO);
        c.icon(10, 10, icon, true);
        c.title(46, 11, title);
        c.text(47, 33, sub, GRAY);
    }

    // =================================================================================================================
    // Roulette
    // =================================================================================================================

    /** Ein Chip in der Auswahl: Wert (0 = eigener Betrag, -1 = alles), Icon, Beschriftung. */
    public record ChipChoice(long value, String chip, String label) {}

    public static final List<ChipChoice> CHIPS = List.of(
            new ChipChoice(10, "white", "10"), new ChipChoice(50, "red", "50"), new ChipChoice(100, "blue", "100"),
            new ChipChoice(500, "green", "500"), new ChipChoice(1000, "black", "1.000"),
            new ChipChoice(0, "purple", "EIGEN"), new ChipChoice(-1, "gold", "ALLES"));

    /**
     * Chip-Auswahl je Tischfarbe (v2.07): an den roten und violetten Tischen liegen die kleinen Chips unter dem
     * Mindesteinsatz, dort beginnt die Reihe beim Mindesteinsatz (rot 1.000 bis 100.000, violett 5.000 bis 500.000).
     */
    public static List<ChipChoice> chipsFor(long minBet) {
        long[] v = minBet >= 5_000 ? new long[]{5_000, 10_000, 50_000, 100_000, 500_000}
                : minBet >= 1_000 ? new long[]{1_000, 5_000, 10_000, 50_000, 100_000} : null;
        if (v == null) return CHIPS;
        String[] col = {"white", "red", "blue", "green", "black"};
        List<ChipChoice> out = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) out.add(new ChipChoice(v[i], col[i], v[i] >= 1_000 ? (v[i] / 1_000) + "K" : num(v[i])));
        out.add(CHIPS.get(5));
        out.add(CHIPS.get(6));
        return List.copyOf(out);
    }

    /** Ein Einsatz in der Liste "Deine Einsätze". */
    public record BetLine(String label, TextColor color, long amount) {}

    /**
     * @param mine eigene Einsätze dieser Runde je Platz ("rot:0", "zahl:17", "dutzend2:2" ...)
     * @param recent letzte Ergebnisse, neuestes zuerst
     */
    public record RouletteView(long chips, boolean expert, int history, long chipValue, int chipIndex,
                               String status, List<BetLine> bets, long roundTotal, boolean canRepeat,
                               java.util.Map<String, Long> mine, List<Integer> recent, String title, int straight,
                               List<ChipChoice> choices, long minBet, long maxRound) {
        /** Grüner Tisch (Titel ROULETTE, Volltreffer 31:1, Chips 10 bis 1.000). */
        public RouletteView(long chips, boolean expert, int history, long chipValue, int chipIndex, String status,
                            List<BetLine> bets, long roundTotal, boolean canRepeat, java.util.Map<String, Long> mine,
                            List<Integer> recent) {
            this(chips, expert, history, chipValue, chipIndex, status, bets, roundTotal, canRepeat, mine, recent, "ROULETTE", 31,
                    CHIPS, 10, 100_000);
        }

        /** Filz-Kasten in der Tischfarbe (rot: HIGH ROLLER, violett: ELITE). */
        public KitData.Box felt() {
            return title.startsWith("ELITE") ? KitData.Box.FELT_VIOLET : title.startsWith("HIGH") ? KitData.Box.FELT_RED : KitData.Box.FELT;
        }

        public KitData.Box fieldFelt() {
            return title.startsWith("ELITE") ? KitData.Box.FIELD_FELT_VIOLET
                    : title.startsWith("HIGH") ? KitData.Box.FIELD_FELT_RED : KitData.Box.FIELD_FELT;
        }
    }

    public interface RouletteActions {
        Consumer<Player> mode(boolean expert);

        Consumer<Player> history();

        Consumer<Player> color(String color);

        /** Experte: kind = Name von RouletteGame.Kind, param = Zahl, Dutzend oder Kolonne. */
        Consumer<Player> field(String kind, int param);

        Consumer<Player> chip(int index);

        Consumer<Player> custom();

        Consumer<Player> repeat();

        Consumer<Player> clear();
    }

    private static KitData.SmallIcon small(String name) {
        return KitData.SmallIcon.valueOf(name.toUpperCase(Locale.ROOT));
    }

    public static Canvas roulette(RouletteView v, RouletteActions a) {
        Canvas c = new Canvas(W).heading("Roulette", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, KitData.Icon.ROULETTE_WHEEL, v.title(), v.status());
        // rechts: Deine Chips
        // Deine Chips: Beschriftung über dem Betrag, Chip davor (auch Millionenbeträge passen, v2.07)
        String own = num(v.chips());
        c.textRight(378, 13, "Deine Chips", GRAY, false);
        c.textRight(378, 26, own, GOLD, true);
        c.smallIcon(378 - Canvas.width(own, true) - 15, 26, KitData.SmallIcon.S_CHIP_RED);

        // Reiter Einfach / Experte, Verlauf
        int ty = 54;
        c.smallButton(0, ty, 75, v.expert() ? KitData.Small.GOLD : KitData.Small.GOLD_ON);
        c.smallIcon(7, ty + 3, KitData.SmallIcon.S_CHIP_RED);
        c.text(21, ty + 4, Canvas.caps("Einfach"), v.expert() ? GOLD_SOFT : ON_GOLD, true);
        c.action(0, ty, 75, 16, a.mode(false), "Rot, Schwarz oder Grün");
        c.smallButton(79, ty, 77, v.expert() ? KitData.Small.GOLD_ON : KitData.Small.GOLD);
        c.smallIcon(86, ty + 3, KitData.SmallIcon.S_STAR);
        c.text(99, ty + 4, Canvas.caps("Experte"), v.expert() ? ON_GOLD : GOLD_SOFT, true);
        c.action(79, ty, 77, 16, a.mode(true), "Zahlen, Dutzende und mehr");
        c.text(318, ty + 4, Canvas.caps("Verlauf"), GRAY, false);
        c.smallButton(366, ty, 24, KitData.Small.GOLD_GRAY, String.valueOf(v.history()), WHITE, true);
        c.action(316, ty, 74, 16, a.history(), "Die letzten Ergebnisse");

        int fy = 72;
        String sets = v.chipValue() > 0 ? "Setzt <yellow>" + num(v.chipValue()) + " Chips" : "Erst einen Chip wählen";
        int fh = v.expert() ? expertGrid(c, fy, v, a, sets) : 60;
        if (!v.expert()) {
            // Farbe setzen
            c.box(0, fy, W, 60, v.felt());
            c.text(12, fy + 7, Canvas.caps("Farbe setzen"), WHITE, true);
            c.textRight(377, fy + 7, List.of(Canvas.Span.of("Rot/Schwarz ", GRAY), Canvas.Span.of("1:1", WHITE),
                    Canvas.Span.of(" · Grün ", GRAY), Canvas.Span.of(v.straight() + ":1", WHITE)));
            field(c, 10, fy + 18, KitData.Box.FIELD_RED, "Rot", "Quote 1:1", a.color("rot"),
                    tip("Quote <white>1:1", sets, mineLine(v, "rot:0")));
            field(c, 136, fy + 18, KitData.Box.FIELD_GREEN, "Grün · 0", "Quote " + v.straight() + ":1", a.color("gruen"),
                    tip("Quote <white>" + v.straight() + ":1", sets, mineLine(v, "zahl:0")));
            field(c, 262, fy + 18, KitData.Box.FIELD_BLACK, "Schwarz", "Quote 1:1", a.color("schwarz"),
                    tip("Quote <white>1:1", sets, mineLine(v, "schwarz:0")));
            marker(c, 10 + 118, fy + 18, v, "rot:0");
            marker(c, 136 + 118, fy + 18, v, "zahl:0");
            marker(c, 262 + 118, fy + 18, v, "schwarz:0");
        }

        // Chip wählen
        int cy = fy + fh + 3;
        c.box(0, cy, W, 60, KitData.Box.CASINO_DARK);
        c.text(12, cy + 8, Canvas.caps("Chip wählen"), WHITE, true);
        c.smallIcon(95, cy + 9, KitData.SmallIcon.S_CHIP_RED);
        c.text(107, cy + 8, "Eigener Betrag", GOLD_SOFT);
        c.action(93, cy + 6, 92, 12, a.custom(), tip("Eigenen Betrag eingeben", "<gray>Mindestens " + num(v.minBet()) + ", höchstens "
                + num(v.maxRound()) + " Chips"));
        c.textRight(378, cy + 8, List.of(Canvas.Span.of("Jeder Klick setzt ", GRAY),
                Canvas.Span.bold(v.chipValue() > 0 ? num(v.chipValue()) : "-", GOLD)));
        for (int i = 0; i < v.choices().size(); i++) {
            ChipChoice ch = v.choices().get(i);
            int cx = 38 + 52 * i;
            boolean sel = i == v.chipIndex();
            c.smallIcon(cx - 9, cy + (sel ? 21 : 24), small("c_" + ch.chip()));
            boolean word = ch.value() <= 0;
            String label = word ? Canvas.caps(ch.label()) : ch.label();
            c.textCenter(cx + 1, cy + 44, label, sel ? GOLD : GRAY, sel);
            String hover = ch.value() > 0 ? "Jeder Klick setzt <yellow>" + num(ch.value()) + " Chips"
                    : ch.value() == 0 ? "Eigenen Betrag eingeben" : "Setzt alle deine Chips";
            c.action(cx - 24, cy + 20, 48, 34, ch.value() == 0 ? a.custom() : a.chip(i), tip(hover));
        }

        // Knöpfe
        int by = cy + 63;
        c.smallButton(0, by, 196, KitData.Small.DARK);
        c.text(8, by + 4, "↻", BTN_GRAY, true);
        c.text(21, by + 4, "Letzte Einsätze wiederholen", BTN_GRAY, true);
        c.action(0, by, 196, 16, a.repeat(), v.canRepeat() ? "Setzt deine Einsätze der letzten Runde" : "Noch keine letzte Runde");
        c.smallButton(252, by, 138, KitData.Small.DARK);
        c.text(262, by + 4, "✗", RED, true);
        c.text(273, by + 4, "Alle zurücknehmen", BTN_GRAY, true);
        c.action(252, by, 138, 16, a.clear(), "Gibt dir alle Einsätze dieser Runde zurück");

        // Deine Einsätze
        int ey = by + 18;
        int rows = Math.max(1, v.bets().size());
        int eh = 33 + 10 * (rows - 1) + (v.bets().isEmpty() ? 0 : 10);
        c.box(0, ey, W, eh, KitData.Box.CASINO_DARK);
        c.smallIcon(13, ey + 8, KitData.SmallIcon.S_COIN);
        c.text(26, ey + 8, Canvas.caps("Deine Einsätze"), WHITE, true);
        if (v.bets().isEmpty()) {
            c.text(26, ey + 19, "Chip wählen, dann auf eine Farbe klicken.", LIGHT);
        } else {
            c.textRight(378, ey + 8, List.of(Canvas.Span.of("Im Topf ", GRAY), Canvas.Span.bold(num(v.roundTotal()), GOLD)));
            int y = ey + 19;
            for (BetLine b : v.bets()) {
                c.text(26, y, b.label(), b.color(), true);
                c.textRight(378, y, num(b.amount()) + " Chips", LIGHT, false);
                y += 10;
            }
        }
        return c;
    }

    /** Verlauf: die letzten 36 Ergebnisse als Felder, darunter Statistik der letzten 100 Runden. */
    public static Canvas rouletteHistory(List<Integer> history, Consumer<Player> back) {
        Canvas c = new Canvas(W).heading("Roulette", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, KitData.Icon.ROULETTE_WHEEL, "VERLAUF", "Die letzten Ergebnisse am Tisch");
        c.smallButton(318, 17, 60, KitData.Small.GOLD, "‹ Zurück", GOLD_SOFT, true);
        c.action(316, 15, 64, 20, back, "Zurück zum Roulette");
        int by = 54;
        int shown = Math.min(36, history.size());
        int rows = Math.max(1, (shown + 11) / 12);
        int bh = 22 + rows * 18 + 6;
        c.box(0, by, W, bh, KitData.Box.CASINO_DARK);
        c.text(12, by + 8, Canvas.caps("Letzte Runden"), WHITE, true);
        c.textRight(378, by + 8, List.of(Canvas.Span.of("Neueste zuerst · ", GRAY), Canvas.Span.bold(num(history.size()), GOLD),
                Canvas.Span.of(" gespielt", GRAY)));
        if (history.isEmpty()) c.text(12, by + 24, "Noch keine Runde gespielt.", LIGHT);
        for (int i = 0; i < shown; i++) {
            int n = history.get(i);
            int x = 12 + 31 * (i % 12), y = by + 21 + 18 * (i / 12);
            KitData.Box st = n == 0 ? KitData.Box.FIELD_GREEN : RouletteTable.red(n) ? KitData.Box.FIELD_RED : KitData.Box.FIELD_BLACK;
            c.box(x, y, 28, 16, st, Canvas.Z_BOX + 1);
            c.textCenter(x + 15, y + 4, String.valueOf(n), i == 0 ? GOLD : WHITE, true);
        }
        // Statistik
        int sy = by + bh + 3;
        int red = 0, black = 0, green = 0;
        int[] count = new int[37];
        int n100 = Math.min(100, history.size());
        for (int i = 0; i < n100; i++) {
            int n = history.get(i);
            count[n]++;
            if (n == 0) green++;
            else if (RouletteTable.red(n)) red++;
            else black++;
        }
        c.box(0, sy, W, 60, KitData.Box.FELT);
        c.text(12, sy + 7, Canvas.caps("Statistik"), WHITE, true);
        c.textRight(377, sy + 7, "letzte " + n100 + " Runden", GRAY, false);
        int[] parts = {red, black, green};
        String[] names = {"Rot", "Schwarz", "Grün"};
        KitData.Box[] styles = {KitData.Box.FIELD_RED, KitData.Box.FIELD_BLACK, KitData.Box.FIELD_GREEN};
        for (int i = 0; i < 3; i++) {
            int x = 10 + 126 * i;
            c.box(x, sy + 18, 118, 34, styles[i], Canvas.Z_BOX + 1);
            c.textCenter(x + 59, sy + 26, Canvas.caps(names[i]), WHITE, true);
            int pct = n100 == 0 ? 0 : Math.round(100f * parts[i] / n100);
            c.textCenter(x + 59, sy + 38, parts[i] + "x · " + pct + " %", LIGHT, false);
        }
        // heiße und kalte Zahlen
        int hy = sy + 63;
        c.box(0, hy, W, 33, KitData.Box.CASINO_DARK);
        List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i <= 36; i++) order.add(i);
        order.sort((x1, x2) -> count[x2] != count[x1] ? Integer.compare(count[x2], count[x1]) : Integer.compare(x1, x2));
        StringBuilder hot = new StringBuilder(), cold = new StringBuilder();
        for (int i = 0; i < 4 && n100 > 0; i++) hot.append(i == 0 ? "" : ", ").append(order.get(i));
        for (int i = 0; i < 4 && n100 > 0; i++) cold.append(i == 0 ? "" : ", ").append(order.get(36 - i));
        c.smallIcon(13, hy + 8, KitData.SmallIcon.S_STAR);
        c.text(26, hy + 8, Canvas.caps("Heiße Zahlen"), WHITE, true);
        c.text(26, hy + 19, n100 == 0 ? "-" : hot.toString(), GOLD, true);
        c.text(200, hy + 8, Canvas.caps("Kalte Zahlen"), WHITE, true);
        c.text(200, hy + 19, n100 == 0 ? "-" : cold.toString(), TextColor.color(0x8EC8F0), true);
        return c;
    }

    // =================================================================================================================
    // Slots: Gewinnplan
    // =================================================================================================================

    /**
     * Gewinnplan eines Automaten (v2.05: je Thema eigene Symbole und Quoten). Drei gleiche nach Gewinn sortiert in zwei
     * Spalten, dazu „2 × kleines Symbol“, „kleines Symbol genau einmal“ und die Jackpot-Zeile mit dem Symbol 9.
     */
    public static Canvas slotsPaytable(SlotTheme th, long jackpot, long bet) {
        Canvas c = new Canvas(W).heading("Slots", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, KitData.Icon.SLOT_BIG, th.title, "Gewinnplan · gewertet wird die Mittellinie");
        c.text(315, 16, "Jackpot", GRAY);
        c.textRight(378, 26, num(jackpot), GOLD, true);
        int y = 54;
        int rows = 5;
        c.box(0, y, W, 22 + rows * 20 + 4, KitData.Box.CASINO_DARK);
        c.text(12, y + 8, Canvas.caps("Drei gleiche"), WHITE, true);
        c.textRight(378, y + 8, List.of(Canvas.Span.of("Dein Einsatz ", GRAY), Canvas.Span.bold(num(bet), GOLD)));
        Integer[] order = {0, 1, 2, 3, 4, 5, 6, 7, 8};
        java.util.Arrays.sort(order, (i, j) -> Double.compare(th.three[j], th.three[i]));
        for (int i = 0; i < order.length; i++) {
            int col = i < 5 ? 0 : 1;
            int row = i < 5 ? i : i - 5;
            int x = 12 + col * 190, ry = y + 22 + row * 20;
            KitData.SmallIcon ic = small("y_" + th.symbols[order[i]]);
            for (int k = 0; k < 3; k++) c.smallIcon(x + k * 17, ry, ic);
            payRow(c, x, ry, th.names[order[i]], th.three[order[i]], bet);
        }
        // zwei kleine Symbole
        int ky = y + 22 + 4 * 20;
        int x = 12 + 190;
        KitData.SmallIcon s0 = small("y_" + th.symbols[0]);
        c.smallIcon(x, ky, s0);
        c.smallIcon(x + 17, ky, s0);
        payRow(c, x, ky, "2 " + th.plurals[0], th.two, bet);
        int y2 = y + 22 + rows * 20 + 7;
        c.box(0, y2, W, 33, KitData.Box.CASINO_DARK);
        c.smallIcon(12, y2 + 8, s0);
        c.text(32, y2 + 8, th.names[0] + " genau einmal auf der Linie", LIGHT, false);
        c.textRight(378, y2 + 8, List.of(Canvas.Span.bold(SlotTheme.mult(th.one), GOLD_SOFT),
                Canvas.Span.of(" = " + num(Math.round(bet * th.one)), GRAY)));
        c.text(32, y2 + 19, "Ansonsten ist der Einsatz weg.", GRAY, false);
        int y3 = y2 + 36;
        c.box(0, y3, W, 44, KitData.Box.FELT);
        KitData.SmallIcon jp = small("y_" + th.symbols[9]);
        for (int k = 0; k < 3; k++) c.smallIcon(12 + k * 17, y3 + 8, jp);
        c.text(68, y3 + 8, List.of(Canvas.Span.bold(Canvas.caps("Jackpot"), WHITE), Canvas.Span.of("  3 " + th.plurals[9], LIGHT)));
        c.text(68, y3 + 19, "Bei 5.000 Einsatz der ganze Topf, sonst anteilig (mind. 100x)", LIGHT, false);
        c.text(68, y3 + 29, "Jeder Dreh füllt den Topf.", GRAY, false);
        c.textCenter(W / 2, y3 + 50, "Einsatz: Knopf = höher · Schleichen + Knopf = tiefer", GRAY, false);
        return c;
    }

    // =================================================================================================================
    // Plinko (v2.05)
    // =================================================================================================================

    /** Ergebnis einer Kugel: Faktor, Fach, Netto (Auszahlung + Cashback − Einsatz). */
    public record PlinkoResult(double mult, int slot, long net) {}

    /**
     * @param levels Einsatz-Stufen, levelIndex = gewählte Stufe (-1 = eigener Einsatz)
     * @param recent letzte Kugeln des Spielers, neueste zuerst
     */
    public record PlinkoView(long chips, Plinko.Risk risk, long bet, long[] levels, int levelIndex, String status,
                             List<PlinkoResult> recent, long minBet, long maxBet) {}

    public interface PlinkoActions {
        Consumer<Player> risk(int index);

        Consumer<Player> level(int index);

        Consumer<Player> custom();

        Consumer<Player> drop();
    }

    /** Farbe je Gewinnstufe (Mitte grau … Rand violett, wie die Fächer am Brett); Stufe 5 als rotes Feld. */
    private static final KitData.Small[] PLINKO_TIER = {KitData.Small.SET_GRAY, KitData.Small.SET_BLUE, KitData.Small.SET_TEAL,
            KitData.Small.SET_GOLD, KitData.Small.SET_ORANGE, null, KitData.Small.SET_VIOLET};

    private static void tierCell(Canvas c, int x, int y, int w, int tier) {
        if (PLINKO_TIER[tier] == null) c.box(x, y, w, 16, KitData.Box.FIELD_RED, Canvas.Z_BOX + 1);
        else c.smallButton(x, y, w, PLINKO_TIER[tier]);
    }
    private static final String[] PLINKO_CHIP = {"white", "red", "blue", "green", "black", "gold", "gold"};

    public static Canvas plinko(PlinkoView v, PlinkoActions a) {
        Canvas c = new Canvas(W).heading("Plinko", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, KitData.Icon.PLINKO_BIG, "PLINKO", v.status());
        // Deine Chips: Beschriftung rückt mit der Zahl nach links
        int nw = Canvas.width(num(v.chips()), true);
        int lx = Math.min(315, 378 - nw - 4 - Canvas.width("Chips", false));
        c.smallIcon(lx - 16, 21, KitData.SmallIcon.S_CHIP_RED);
        c.text(lx, 16, "Deine", GRAY);
        c.text(lx, 26, "Chips", GRAY);
        c.textRight(378, 21, num(v.chips()), GOLD, true);

        // Risiko
        int ry = 54;
        c.box(0, ry, W, 38, KitData.Box.CASINO_DARK);
        c.text(12, ry + 8, Canvas.caps("Risiko"), WHITE, true);
        c.textRight(378, ry + 8, List.of(Canvas.Span.of("Höchster Gewinn ", GRAY), Canvas.Span.bold(Plinko.mult(v.risk().max()), GOLD)));
        String[] tips = {"Oft etwas zurück, selten viel (bis 10x)", "Ausgewogen (bis 25x)", "Meist wenig, am Rand bis 150x"};
        for (int i = 0; i < 3; i++) {
            Plinko.Risk r = Plinko.Risk.values()[i];
            boolean sel = r == v.risk();
            int x = 12 + i * 92;
            c.smallButton(x, ry + 19, 86, sel ? KitData.Small.GOLD_ON : KitData.Small.GOLD);
            c.textCenter(x + 43, ry + 23, Canvas.caps(r.label), sel ? ON_GOLD : GOLD_SOFT, true);
            c.action(x, ry + 19, 86, 16, a.risk(i), tip("<white>" + r.label, "<gray>" + tips[i],
                    "<gray>Rückfluss <white>" + String.format(java.util.Locale.GERMAN, "%.1f", r.rtp() * 100) + " %"));
        }

        // Gewinne je Fach
        int gy = ry + 41;
        c.box(0, gy, W, 44, KitData.Box.FELT);
        c.text(12, gy + 7, Canvas.caps("Gewinne"), WHITE, true);
        c.textRight(378, gy + 7, List.of(Canvas.Span.of("Mitte oft, Rand selten · ", GRAY),
                Canvas.Span.of("je Kugel ", GRAY), Canvas.Span.bold(num(v.bet()), GOLD)));
        for (int i = 0; i < Plinko.SLOTS; i++) {
            int x = 6 + i * 29;
            double m = v.risk().mult(i);
            tierCell(c, x, gy + 20, 28, Plinko.tier(i));
            String lbl = Plinko.mult(m);
            c.textCenter(x + 14, gy + 24, lbl.length() > 4 ? lbl.replace("x", "") : lbl, WHITE, true);
            c.action(x, gy + 20, 28, 16, null, tip("<white>Fach " + (i + 1) + " · " + lbl,
                    "<gray>Chance <white>" + String.format(java.util.Locale.GERMAN, "%.2f", Plinko.prob(i) * 100) + " %",
                    "<gray>Zahlt <#F2DA90>" + num(Math.round(v.bet() * m)) + " Chips"));
        }

        // Einsatz
        int ey = gy + 47;
        c.box(0, ey, W, 60, KitData.Box.CASINO_DARK);
        c.text(12, ey + 8, Canvas.caps("Einsatz"), WHITE, true);
        c.textRight(378, ey + 8, List.of(Canvas.Span.of("Jede Kugel kostet ", GRAY), Canvas.Span.bold(num(v.bet()), GOLD)));
        int n = v.levels().length;
        for (int i = 0; i <= n; i++) {
            boolean custom = i == n;
            int cx = 34 + (custom ? 6 : i) * 53;
            if (n > 6 && !custom) cx = 30 + i * 46;
            boolean sel = custom ? v.levelIndex() < 0 : i == v.levelIndex();
            String chip = custom ? "purple" : PLINKO_CHIP[Math.min(i, PLINKO_CHIP.length - 1)];
            c.smallIcon(cx - 9, ey + (sel ? 21 : 24), small("c_" + chip));
            String label = custom ? Canvas.caps(v.levelIndex() < 0 ? num(v.bet()) : "Eigen") : shortNum(v.levels()[i]);
            c.textCenter(cx + 1, ey + 44, label, sel ? GOLD : GRAY, sel);
            c.action(cx - 24, ey + 20, 48, 34, custom ? a.custom() : a.level(i), custom
                    ? tip("Eigenen Einsatz eingeben", "<gray>" + num(v.minBet()) + " bis " + num(v.maxBet()) + " Chips")
                    : tip("Jede Kugel kostet <yellow>" + num(v.levels()[i]) + " Chips"));
        }

        // Ball
        int by = ey + 63;
        c.smallButton(0, by, 190, KitData.Small.GREEN, "▼  Ball fallen lassen", ON_GREEN, true);
        c.action(0, by, 190, 16, a.drop(), tip("<white>Eine Kugel für " + num(v.bet()) + " Chips",
                "<gray>Am Brett geht es mit dem Knopf <white>BALL</white> schneller,", "<gray>bis zu 10 Kugeln gleichzeitig."));
        c.textRight(378, by + 4, "12 Reihen · 13 Fächer", GRAY, false);

        // Zuletzt
        int zy = by + 19;
        c.box(0, zy, W, 52, KitData.Box.CASINO_DARK);
        c.smallIcon(13, zy + 8, KitData.SmallIcon.S_COIN);
        c.text(26, zy + 8, Canvas.caps("Zuletzt"), WHITE, true);
        if (v.recent().isEmpty()) {
            c.text(26, zy + 22, "Noch keine Kugel gefallen.", LIGHT);
        } else {
            long sum = 0;
            for (PlinkoResult r : v.recent()) sum += r.net();
            c.textRight(378, zy + 8, List.of(Canvas.Span.of("Summe ", GRAY), Canvas.Span.bold((sum >= 0 ? "+" : "−") + num(Math.abs(sum)),
                    sum >= 0 ? GREEN : RED)));
            int shown = Math.min(10, v.recent().size());
            for (int i = 0; i < shown; i++) {
                PlinkoResult r = v.recent().get(i);
                int x = 12 + i * 37;
                tierCell(c, x, zy + 19, 34, Plinko.tier(r.slot()));
                c.textCenter(x + 17, zy + 23, Plinko.mult(r.mult()), WHITE, true);
                c.textCenter(x + 17, zy + 38, (r.net() >= 0 ? "+" : "−") + shortNum(Math.abs(r.net())), r.net() >= 0 ? GREEN : RED, false);
            }
        }
        return c;
    }

    // =================================================================================================================
    // Billard (8-Ball, 07.12.)
    // =================================================================================================================

    /**
     * @param mode 0 Tisch frei, 1 jemand wartet (annehmen), 2 ich warte, 3 Partie läuft (zuschauen), 4 ich spiele
     * @param names  Spieler (Sitz 0 und 1), groups Gruppe als Text, left übrige Kugeln, turn Sitz am Zug (−1 = keiner)
     * @param solo   laufende Partie ist ein Solo gegen die KI, soloQuote Auszahlung je Einsatz, ai Name der KI
     */
    public record BillardView(long chips, String status, int mode, long[] stakes, long stake, long prize, long rakePct,
                              String[] names, String[] groups, int[] left, int turn, boolean solo, double soloQuote, String ai) {}

    public interface BillardActions {
        Consumer<Player> stake(int index);

        Consumer<Player> accept();

        Consumer<Player> withdraw();

        Consumer<Player> resign();

        /** Solo gegen die KI mit Einsatz Nr. index, −1 = Übung ohne Chips. */
        Consumer<Player> solo(int index);
    }

    private static final String[] BILLARD_CHIP = {"blue", "green", "black", "purple", "gold", "pink"};

    public static Canvas billard(BillardView v, BillardActions a) {
        Canvas c = new Canvas(W).heading("Billard", TextColor.color(0x7FE08A));
        head(c, KitData.Icon.BILLARD_BIG, "BILLARD", v.status());
        int nw = Canvas.width(num(v.chips()), true);
        int lx = Math.min(315, 378 - nw - 4 - Canvas.width("Chips", false));
        c.smallIcon(lx - 16, 21, KitData.SmallIcon.S_CHIP_RED);
        c.text(lx, 16, "Deine", GRAY);
        c.text(lx, 26, "Chips", GRAY);
        c.textRight(378, 21, num(v.chips()), GOLD, true);

        int y = 54;
        switch (v.mode()) {
            case 0 -> {
                c.box(0, y, W, 60, KitData.Box.FELT);
                c.text(12, y + 8, Canvas.caps("Herausfordern"), WHITE, true);
                c.textRight(378, y + 8, "Einsatz je Spieler wählen", GRAY, false);
                for (int i = 0; i < v.stakes().length; i++) {
                    int cx = 40 + i * 62;
                    long s = v.stakes()[i];
                    c.smallIcon(cx - 9, y + 22, small("c_" + BILLARD_CHIP[Math.min(i, BILLARD_CHIP.length - 1)]));
                    c.textCenter(cx + 1, y + 44, shortNum(s), GOLD_SOFT, true);
                    c.action(cx - 28, y + 18, 56, 36, a.stake(i), tip("<white>Herausfordern um " + num(s) + " Chips",
                            "<gray>Dein Einsatz liegt beim Tisch, bis jemand annimmt.",
                            "<gray>Sieger bekommt <#F2DA90>" + num(2 * s - Math.round(2 * s * v.rakePct() / 100.0)) + " Chips"));
                }
                y += 63;
                // Solo gegen die Haus-KI (08.12.): Einsatz oder Übung
                c.box(0, y, W, 60, KitData.Box.CASINO_DARK);
                c.text(12, y + 8, Canvas.caps("Solo gegen " + v.ai()), WHITE, true);
                c.smallButton(290, y + 4, 88, KitData.Small.DARK, "Übung", LIGHT, true);
                c.action(290, y + 4, 88, 16, a.solo(-1), tip("<white>Übungspartie gegen " + v.ai(), "<gray>Ohne Chips, zum Lernen."));
                String quote = String.format(java.util.Locale.GERMAN, "%.1f", v.soloQuote()).replace(",0", "");
                for (int i = 0; i < v.stakes().length; i++) {
                    int cx = 40 + i * 62;
                    long s = v.stakes()[i];
                    c.smallIcon(cx - 9, y + 22, small("c_" + BILLARD_CHIP[Math.min(i, BILLARD_CHIP.length - 1)]));
                    c.textCenter(cx + 1, y + 44, shortNum(s), GOLD_SOFT, true);
                    c.action(cx - 28, y + 18, 56, 36, a.solo(i), tip("<white>Solo um " + num(s) + " Chips",
                            "<gray>Sieg gegen " + v.ai() + " zahlt das " + quote + "-Fache:",
                            "<#F2DA90>" + num(Math.round(s * v.soloQuote())) + " Chips"));
                }
                y += 63;
            }
            case 1, 2 -> {
                c.box(0, y, W, 58, KitData.Box.FELT);
                String who = v.mode() == 1 ? v.names()[0] + " fordert heraus" : "Du wartest auf einen Gegner";
                c.text(12, y + 8, Canvas.fit(who, true, 360), WHITE, true);
                c.text(12, y + 21, List.of(Canvas.Span.of("Einsatz ", GRAY), Canvas.Span.bold(num(v.stake()), GOLD),
                        Canvas.Span.of(" Chips je Spieler · Sieger bekommt ", GRAY), Canvas.Span.bold(num(v.prize()), GOLD)));
                if (v.mode() == 1) {
                    c.smallButton(12, y + 36, 170, KitData.Small.GREEN, "Annehmen (" + shortNum(v.stake()) + ")", ON_GREEN, true);
                    c.action(12, y + 36, 170, 16, a.accept(), tip("<white>Partie starten", "<gray>Kostet " + num(v.stake()) + " Chips,",
                            "<gray>der Anstoß wird ausgelost."));
                } else {
                    c.smallButton(12, y + 36, 170, KitData.Small.DARK, "Zurückziehen", RED, true);
                    c.action(12, y + 36, 170, 16, a.withdraw(), tip("<white>Herausforderung zurückziehen", "<gray>Dein Einsatz kommt zurück."));
                }
                y += 61;
            }
            default -> {
                c.box(0, y, W, 58, KitData.Box.FELT);
                c.text(12, y + 8, Canvas.caps("Partie"), WHITE, true);
                if (v.solo() && v.stake() <= 0) c.textRight(378, y + 8, "Übungspartie", GRAY, false);
                else if (v.solo()) c.textRight(378, y + 8, List.of(Canvas.Span.of("um ", GRAY), Canvas.Span.bold(num(v.stake()), GOLD),
                        Canvas.Span.of(" · Sieg ", GRAY), Canvas.Span.bold(num(v.prize()), GOLD)));
                else c.textRight(378, y + 8, List.of(Canvas.Span.of("um ", GRAY), Canvas.Span.bold(num(v.stake()), GOLD), Canvas.Span.of(" je Spieler", GRAY)));
                for (int i = 0; i < 2; i++) {
                    int ry = y + 21 + i * 15;
                    boolean on = v.turn() == i;
                    c.text(12, ry, (on ? "▶ " : "   ") + Canvas.fit(v.names()[i] == null ? "–" : v.names()[i], true, 150), on ? GOLD : LIGHT, on);
                    String g = v.groups()[i] == null ? "" : v.groups()[i];
                    c.text(180, ry, g, GRAY, false);
                    if (g.startsWith("Volle") || g.startsWith("Halbe")) {
                        c.textRight(378, ry, v.left()[i] == 0 ? "jetzt die 8" : "noch " + v.left()[i], LIGHT, false);
                    }
                }
                y += 61;
                if (v.mode() == 4) {
                    c.smallButton(0, y, 150, KitData.Small.DARK, "Aufgeben", RED, true);
                    c.action(0, y, 150, 16, a.resign(), tip("<white>Partie aufgeben", v.solo() ? "<gray>" + v.ai() + " gewinnt, der Einsatz ist weg."
                            : "<gray>Dein Gegner gewinnt den Topf."));
                    c.textRight(378, y + 4, "Auch: /casino billard aufgeben", GRAY, false);
                    y += 19;
                }
            }
        }

        // So geht's
        String[] rules = {
                "Zielen: auf den Filz schauen, der Queue zeigt dorthin.",
                "Schleichen halten lädt die Kraft, loslassen stößt.",
                "Erst deine Gruppe (Volle 1–7 oder Halbe 9–15), dann die 8.",
                "Foul (Weiße versenkt, falsche Kugel, keine Bande): Gegner legt die Weiße.",
                "Je Zug 45 Sekunden. Wer geht oder aufgibt, verliert den Topf."};
        int h = 22 + rules.length * 11;
        c.box(0, y, W, h, KitData.Box.CASINO_DARK);
        c.text(12, y + 8, Canvas.caps("So geht's"), WHITE, true);
        c.textRight(378, y + 8, List.of(Canvas.Span.of("Haus ", GRAY), Canvas.Span.bold(v.rakePct() + " %", GOLD), Canvas.Span.of(" vom Topf", GRAY)));
        for (int i = 0; i < rules.length; i++) c.text(12, y + 21 + i * 11, rules[i], LIGHT);
        return c;
    }

    // =================================================================================================================
    // Pferderennen (v2.05)
    // =================================================================================================================

    /** Eine eigene Wette: Spur, Platzwette?, Betrag, Quote. */
    public record RaceBetLine(int lane, boolean place, long amount, double odds) {}

    /**
     * @param stake eigene Einsätze je Spur: [spur][0] Sieg, [spur][1] Platz
     * @param chip gewählter Chip (0–4, 5 = eigener Betrag)
     * @param open Wetten möglich (vor dem Start)
     * @param winners letzte Sieger (Spur), neuester zuerst
     */
    public record RaceView(long chips, HorseRace.Field field, long[][] stake, List<RaceBetLine> mine, int chip, long chipValue,
                           String status, boolean open, List<Integer> winners, long minBet, long maxRound) {}

    public interface RaceActions {
        Consumer<Player> bet(int lane, boolean place);

        Consumer<Player> chip(int index);

        Consumer<Player> custom();

        Consumer<Player> clear();
    }

    /** Spurfarbe: Rot als rotes Feld, sonst kleine Knöpfe (Blau, Gold, Grün, Violett, Orange). */
    private static final KitData.Small[] LANE_STYLE = {null, KitData.Small.SET_BLUE, KitData.Small.GOLD_ON, KitData.Small.GREEN,
            KitData.Small.SET_VIOLET, KitData.Small.SET_ORANGE};

    private static void laneCell(Canvas c, int x, int y, int w, int lane) {
        if (LANE_STYLE[lane] == null) c.box(x, y, w, 16, KitData.Box.FIELD_RED, Canvas.Z_BOX + 1);
        else c.smallButton(x, y, w, LANE_STYLE[lane]);
    }

    public static Canvas race(RaceView v, RaceActions a) {
        Canvas c = new Canvas(W).heading("Pferderennen", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, KitData.Icon.RACE_BIG, "PFERDERENNEN", v.status());
        int nw = Canvas.width(num(v.chips()), true);
        int lx = Math.min(315, 378 - nw - 4 - Canvas.width("Chips", false));
        c.smallIcon(lx - 16, 21, KitData.SmallIcon.S_CHIP_RED);
        c.text(lx, 16, "Deine", GRAY);
        c.text(lx, 26, "Chips", GRAY);
        c.textRight(378, 21, num(v.chips()), GOLD, true);

        // Pferde mit Form und Quoten
        HorseRace.Field f = v.field();
        // v2.07 kompakter (Zeilen 18, Chips einzeilig, letzte Sieger oben, Wetten zweispaltig): kein Scrollen mehr
        int py = 54;
        int rowH = 18;
        c.box(0, py, W, 24 + HorseRace.HORSES * rowH + 2, KitData.Box.FELT);
        c.text(12, py + 8, Canvas.caps("Pferde"), WHITE, true);
        // Letzte Sieger rechts in der Kopfzeile
        c.text(82, py + 8, "Zuletzt", GRAY, false);
        if (v.winners().isEmpty()) c.text(124, py + 8, "noch kein Rennen gelaufen", LIGHT, false);
        for (int i = 0; i < Math.min(10, v.winners().size()); i++) {
            int lane = v.winners().get(i);
            int x = 124 + i * 25;
            laneCell(c, x, py + 4, 22, lane);
            c.textCenter(x + 11, py + 8, String.valueOf(lane + 1), WHITE, true);
        }
        for (int lane = 0; lane < HorseRace.HORSES; lane++) {
            int ry = py + 22 + lane * rowH;
            laneCell(c, 10, ry, 20, lane);
            c.textCenter(20, ry + 4, String.valueOf(lane + 1), WHITE, true);
            c.text(36, ry + 4, HorseRace.NAMES[lane], WHITE, true);
            for (int k = 0; k < f.form()[lane]; k++) c.smallIcon(126 + k * 11, ry + 3, KitData.SmallIcon.S_STAR);
            for (int kind = 0; kind < 2; kind++) {
                boolean place = kind == 1;
                int bx = kind == 0 ? 190 : 288;
                double odds = place ? f.placeOdds()[lane] : f.winOdds()[lane];
                long mineHere = v.stake()[lane][kind];
                KitData.Small st = !v.open() ? KitData.Small.GOLD_GRAY : mineHere > 0 ? KitData.Small.GOLD_ON : KitData.Small.GOLD;
                String label = (place ? "Platz " : "Sieg ") + HorseRace.fmt(odds);
                c.smallButton(bx, ry, 92, st, label, mineHere > 0 ? ON_GOLD : v.open() ? GOLD_SOFT : BTN_GRAY, true);
                double chance = place ? f.place()[lane] : f.win()[lane];
                String hover1 = "<white>" + (place ? "Platz" : "Sieg") + " · #" + (lane + 1) + " " + HorseRace.NAMES[lane];
                String hover2 = "<gray>Chance <white>" + String.format(java.util.Locale.GERMAN, "%.0f", chance * 100) + " %"
                        + " <gray>· zahlt das <#F2DA90>" + HorseRace.fmt(odds) + "-fache";
                String hover3 = v.open() ? (v.chipValue() > 0 ? "<gray>Klick setzt <yellow>" + num(v.chipValue()) + " Chips" : "<gray>Erst einen Chip wählen")
                        : "<gray>Das Rennen läuft";
                String hover4 = mineHere > 0 ? "<gray>Deine Wette hier: <#F2C94C>" + num(mineHere) + " Chips" : null;
                c.action(bx, ry, 92, 16, v.open() ? a.bet(lane, place) : null, tip(hover1, hover2 + (place ? " · Platz = unter den ersten zwei"
                        : " · Sieg = Erster"), hover3, hover4));
            }
        }

        // Chip wählen
        int cy = py + 24 + HorseRace.HORSES * rowH + 5;
        c.box(0, cy, W, 40, KitData.Box.CASINO_DARK);
        c.text(12, cy + 9, Canvas.caps("Chip wählen"), WHITE, true);
        c.text(12, cy + 22, List.of(Canvas.Span.of("Klick setzt ", GRAY),
                Canvas.Span.bold(v.chipValue() > 0 ? shortNum(v.chipValue()) : "-", GOLD)));
        String[] chipNames = {"white", "red", "blue", "green", "black", "purple"};
        String[] labels = {"10", "50", "100", "500", "1.000", "EIGEN"};
        for (int i = 0; i < 6; i++) {
            int x = 160 + 42 * i;
            boolean sel = i == v.chip();
            c.smallIcon(x - 9, cy + (sel ? 3 : 5), small("c_" + chipNames[i]));
            String label = i == 5 ? (sel && v.chipValue() > 0 ? shortNum(v.chipValue()) : Canvas.caps("Eigen")) : labels[i];
            c.textCenter(x + 1, cy + 28, Canvas.fit(label, sel, 40), sel ? GOLD : GRAY, sel);
            c.action(x - 20, cy + 2, 40, 36, i == 5 ? a.custom() : a.chip(i), i == 5
                    ? tip("Eigenen Betrag eingeben", "<gray>" + num(v.minBet()) + " bis " + num(v.maxRound()) + " Chips je Rennen")
                    : tip("Jeder Klick setzt <yellow>" + labels[i] + " Chips"));
        }

        // Deine Wetten
        int ey = cy + 43;
        int shown = Math.min(4, v.mine().size());
        int rows = Math.max(1, (shown + 1) / 2);
        int eh = 22 + 10 * rows + 4;
        c.box(0, ey, W, eh, KitData.Box.CASINO_DARK);
        c.smallIcon(13, ey + 8, KitData.SmallIcon.S_COIN);
        c.text(26, ey + 8, Canvas.caps("Deine Wetten"), WHITE, true);
        if (v.mine().isEmpty()) {
            c.text(26, ey + 20, v.open() ? "Chip wählen, dann auf Sieg oder Platz klicken." : "Keine Wetten in diesem Rennen.", LIGHT);
        } else {
            long sum = 0;
            for (RaceBetLine b : v.mine()) sum += b.amount();
            if (v.open()) {
                int bw = Canvas.width("✗ Zurücknehmen", true) + 14;
                c.smallButton(378 - bw, ey + 4, bw, KitData.Small.DARK, "✗ Zurücknehmen", BTN_GRAY, true);
                c.action(378 - bw, ey + 4, bw, 16, a.clear(), "Gibt dir alle Wetten dieses Rennens zurück");
            } else {
                c.textRight(378, ey + 8, List.of(Canvas.Span.of("Gesamt ", GRAY), Canvas.Span.bold(num(sum), GOLD)));
            }
            if (v.mine().size() > shown) c.text(130, ey + 8, "+" + (v.mine().size() - shown) + " weitere", GRAY, false);
            for (int i = 0; i < shown; i++) {
                RaceBetLine b = v.mine().get(i);
                int x = i % 2 == 0 ? 12 : 198, y = ey + 20 + 10 * (i / 2), right = x + 180;
                int nw2 = c.text(x, y, "#" + (b.lane() + 1) + " " + Canvas.fit(HorseRace.NAMES[b.lane()], true, 52), RaceBoard.color(b.lane()), true);
                c.text(x + Math.max(nw2, 62) + 4, y, (b.place() ? "Platz " : "Sieg ") + HorseRace.fmt(b.odds()), LIGHT, false);
                c.textRight(right - 6, y, List.of(Canvas.Span.of(shortNum(b.amount()) + "→", GRAY),
                        Canvas.Span.bold(shortNum(Math.round(b.amount() * b.odds())), GOLD_SOFT)));
            }
        }

        return c;
    }

    /** 1000 → „1k“, 5000 → „5k“, 2500 → „2,5k“, sonst „500“. */
    private static String shortNum(long v) {
        if (v >= 1000 && v % 100 == 0) {
            double k = v / 1000.0;
            return (k == Math.rint(k) ? String.valueOf((long) k) : String.format(java.util.Locale.GERMAN, "%.1f", k)) + "k";
        }
        return num(v);
    }

    /** Eine Zeile im Gewinnplan: Name links, „20x = 2.000“ rechts; wird es zu eng, fällt der Betrag weg. */
    private static void payRow(Canvas c, int x, int ry, String name, double mult, long bet) {
        String m = SlotTheme.mult(mult);
        String sum = " = " + num(Math.round(bet * mult));
        boolean fits = Canvas.width(name, false) + Canvas.width(m, true) + Canvas.width(sum, false) + 6 <= 114;
        c.text(x + 56, ry + 4, name, LIGHT, false);
        c.textRight(x + 170, ry + 4, fits ? List.of(Canvas.Span.bold(m, GOLD_SOFT), Canvas.Span.of(sum, GRAY))
                : List.of(Canvas.Span.bold(m, GOLD_SOFT)));
    }

    private static void field(Canvas c, int x, int y, KitData.Box style, String label, String quote, Consumer<Player> click,
                              Component hover) {
        c.box(x, y, 118, 34, style, Canvas.Z_BOX + 1);
        c.textCenter(x + 59, y + 8, Canvas.caps(label), WHITE, true);
        c.textCenter(x + 59, y + 20, quote, LIGHT, false);
        c.action(x, y, 118, 34, click, hover);
    }

    // =================================================================================================================
    // Musik
    // =================================================================================================================

    /** Ein Song im Fenster: owned = freigeschaltet; how = wie man ihn bekommt (gesperrt). */
    public record Song(String id, String name, String length, boolean owned, String how) {}

    /**
     * choice: „alle:klassik“, „alle:special“, „aus“ oder Song-ID; tab: „klassik“ oder „special“; playing: Name oder null.
     * own/all je Kategorie für die Reiter.
     */
    public record MusicView(List<Song> songs, String choice, String tab, String playing, String time, int ownK, int allK,
                            int ownS, int allS) {}

    public interface MusicActions {
        Consumer<Player> choose(String choice);

        Consumer<Player> next();

        Consumer<Player> tab(String category);

        Consumer<Player> shop();
    }

    /**
     * Casino-Musik (v2.07): Reiter Klassik und Special, eigener Knopf „Musik aus“, gesperrte Songs mit dem Weg dahin
     * (Zufallsfund, Quest mit Fortschritt, Chip-Shop mit Knopf).
     */
    public static Canvas music(MusicView v, MusicActions a) {
        Canvas c = new Canvas(W).heading("Casino-Musik", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, KitData.Icon.JUKEBOX, "CASINO", "Musik · Dein Soundtrack im Casino");
        boolean off = "aus".equals(v.choice());
        // eigener Knopf „Musik aus“ (bzw. „Musik an“), oben rechts im Kopf
        String ol = off ? "▶ Musik an" : "■ Musik aus";
        int ow = Canvas.width(ol, true) + 16;
        c.smallButton(380 - ow, 9, ow, off ? KitData.Small.GREEN : KitData.Small.DARK, ol, off ? ON_GREEN : TextColor.color(0xFF7A7A), true);
        c.action(380 - ow, 9, ow, 16, a.choose(off ? "alle:klassik" : "aus"), off ? "Musik wieder einschalten (alle Klassik-Songs)" : "Musik im Casino ausschalten");

        // Läuft gerade
        int ny = 54;
        c.box(0, ny, W, 51, KitData.Box.CASINO_DARK);
        c.icon(8, ny + 10, KitData.Icon.VINYL, true);
        c.text(46, ny + 12, Canvas.caps("Läuft gerade"), GRAY, false);
        if (v.playing() != null) {
            c.smallIcon(46, ny + 23, KitData.SmallIcon.S_NOTE_GOLD);
            c.text(59, ny + 22, Canvas.fit(v.playing(), true, 200), GOLD_SOFT, true);
            String mode = v.choice().startsWith("alle:") ? (v.choice().endsWith("special") ? "alle Special-Songs" : "alle Klassik-Songs") : "Dauerschleife";
            c.text(46, ny + 32, List.of(Canvas.Span.of(v.time(), LIGHT), Canvas.Span.of(" · " + mode, GRAY)));
        } else {
            c.text(46, ny + 22, off ? "Musik ist aus" : "Startet, sobald du im Casino bist", GRAY, true);
        }
        if (!off && v.choice().startsWith("alle:")) {
            c.smallButton(266, ny + 18, 113, KitData.Small.GOLD);
            c.text(275, ny + 22, "⏭", GOLD_SOFT, false);
            c.text(287, ny + 22, "Nächster Song", GOLD_SOFT, true);
            c.action(266, ny + 18, 113, 16, a.next(), "Springt zum nächsten Song");
        }

        // Reiter Klassik / Special
        int ty = 108, tw = (W - 3) / 2;
        String[][] tabs = {{"klassik", "Klassik " + v.ownK() + "/" + v.allK(), "Lounge, Jazz und Swing fürs Casino"},
                {"special", "Special " + v.ownS() + "/" + v.allS(), "Songs abseits vom Casino-Stil"}};
        for (int i = 0; i < 2; i++) {
            boolean on = tabs[i][0].equals(v.tab());
            int x = i * (tw + 3);
            c.smallButton(x, ty, tw, on ? KitData.Small.GOLD_ON : KitData.Small.DARK, tabs[i][1], on ? ON_GOLD : LIGHT, true);
            if (!on) c.action(x, ty, tw, 16, a.tab(tabs[i][0]), tabs[i][2]);
        }

        // Auswahl
        int ly = ty + 20;
        int n = v.songs().size() + 1;
        c.box(0, ly, W, 15 + 18 * n, KitData.Box.CASINO_DARK);
        String all = "alle:" + v.tab();
        for (int i = 0; i < n; i++) {
            int y = ly + 9 + 18 * i;
            if (i == 0) {
                boolean on = all.equals(v.choice());
                int owned = 0;
                for (Song s : v.songs()) if (s.owned()) owned++;
                c.text(15, y + 4, "⤨", WHITE, false);
                c.text(30, y + 4, "Alle " + ("special".equals(v.tab()) ? "Special" : "Klassik"), on ? GOLD_SOFT : LIGHT, true);
                c.text(149, y + 4, owned + (owned == 1 ? " Song wechselt" : " Songs wechseln sich ab"), on ? LIGHT : GRAY, false);
                choose(c, y, on, owned > 0 ? a.choose(all) : null, owned > 0 ? "Klick zum Wählen" : "Noch kein Song freigeschaltet");
                continue;
            }
            Song s = v.songs().get(i - 1);
            boolean on = s.id().equals(v.choice());
            if (s.owned()) {
                c.smallIcon(15, y + 4, on ? KitData.SmallIcon.S_NOTE_GOLD : KitData.SmallIcon.S_NOTE);
                c.text(30, y + 4, Canvas.fit(s.name(), true, 115), on ? GOLD_SOFT : LIGHT, true);
                c.text(149, y + 4, s.length() + " · in Dauerschleife", on ? LIGHT : GRAY, false);
                choose(c, y, on, a.choose(s.id()), "Nur dieser Song, immer wieder");
            } else {
                c.smallIcon(15, y + 4, KitData.SmallIcon.S_MUTE);
                c.text(30, y + 4, Canvas.fit(s.name(), true, 115), BTN_GRAY, true);
                c.text(149, y + 4, Canvas.fit(s.how(), false, 170), GRAY, false);
                if (s.how().startsWith("Chip-Shop")) {
                    c.smallButton(326, y, 51, KitData.Small.GOLD, "Shop", GOLD_SOFT, true);
                    c.action(326, y, 51, 16, a.shop(), "Im Chip-Shop kaufen (Kategorie Musik)");
                } else {
                    c.smallButton(326, y, 51, KitData.Small.GOLD_GRAY, "Zu", BTN_GRAY, true);
                    c.action(10, y, 370, 16, null, s.how().startsWith("Quest") ? s.how() + " – im Casino spielen" : s.how() + ": jede Runde im Casino hat eine kleine Chance");
                }
            }
        }
        c.textCenter(W / 2, ly + 15 + 18 * n + 7, "Lautstärke: Optionen > Musik & Töne > Jukebox/Notenblöcke", GRAY, false);
        return c;
    }

    private static void choose(Canvas c, int y, boolean on, Consumer<Player> act, String hover) {
        if (on) c.smallButton(326, y, 51, KitData.Small.GREEN, "Aktiv", ON_GREEN, true);
        else if (act == null) c.smallButton(326, y, 51, KitData.Small.GOLD_GRAY, "Wählen", BTN_GRAY, true);
        else c.smallButton(326, y, 51, KitData.Small.GOLD, "Wählen", GOLD_SOFT, true);
        c.action(10, y, 370, 16, on ? null : act, on ? "Läuft gerade" : hover);
    }

    /** Selbsttest: Klassik mit gesperrten Songs, Special, Musik aus. */
    public static void musicSamples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        MusicActions no = new MusicActions() {
            public Consumer<Player> choose(String c) {
                return p -> { };
            }

            public Consumer<Player> next() {
                return p -> { };
            }

            public Consumer<Player> tab(String t) {
                return p -> { };
            }

            public Consumer<Player> shop() {
                return p -> { };
            }
        };
        List<Song> k = List.of(new Song("velvet", "Velvet Lounge", "2:12", true, ""), new Song("golden", "Golden Hour Swing", "2:41", true, ""),
                new Song("plaza", "Champagner-Suite", "1:52", false, "Zufallsfund beim Spielen"),
                new Song("rumba", "High Roller Swing", "1:59", false, "Quest: Runden spielen 37/100"),
                new Song("neon", "Mitternachts-Piano", "2:04", false, "Chip-Shop · 150.000 Chips"));
        List<Song> sp = List.of(new Song("pixel", "Pixel-Abenteuer", "1:20", true, ""), new Song("sternenstaub", "Sternenstaub " + "W".repeat(20), "1:18", false, "Zufallsfund beim Spielen"),
                new Song("lagerfeuer", "Lagerfeuer", "1:23", false, "Chip-Shop · 100.000 Chips"));
        reg.accept("Casino-Musik Klassik", () -> music(new MusicView(k, "alle:klassik", "klassik", "Golden Hour Swing", "2:41", 2, 5, 1, 3), no));
        reg.accept("Casino-Musik Special", () -> music(new MusicView(sp, "pixel", "special", "Pixel-Abenteuer", "1:20", 2, 5, 1, 3), no));
        reg.accept("Casino-Musik aus", () -> music(new MusicView(k, "aus", "klassik", null, "", 2, 5, 0, 3), no));
    }

    // =================================================================================================================
    // Casino-Hilfe (/casino regeln)
    // =================================================================================================================

    /**
     * Eine Hilfeseite. tabs = Namen aller Seiten, active = diese Seite. rows: Rangliste (Platz, Name, Wert), sonst leer.
     */
    public record HelpView(String title, String sub, KitData.Icon icon, List<String> how, List<String[]> commands,
                           List<String[]> rows, String own, List<String> tabs, int active) {}

    public interface HelpActions {
        Consumer<Player> tab(int index);

        Consumer<Player> travel();
    }

    public static Canvas help(HelpView v, HelpActions a) {
        Canvas c = new Canvas(W).heading("Casino", net.kyori.adventure.text.format.TextColor.color(0xF2B829));
        head(c, v.icon(), v.title(), v.sub());
        int hw = Canvas.width("Hinreisen", true) + 14;
        c.smallButton(378 - hw, 9, hw, KitData.Small.GOLD, "Hinreisen", GOLD_SOFT, true);
        c.action(378 - hw, 9, hw, 16, a.travel(), "Zum Casino teleportieren (Survival und SMP)");
        // Reiter über die ganze Breite: der Rest wird gleichmäßig als Innenabstand verteilt. Passen sie nicht in eine
        // Reihe (auch nicht ohne Fettschrift), kommen sie in zwei Reihen.
        int n = v.tabs().size(), gap = 2, ty = 55;
        List<int[]> rowsOfTabs = new java.util.ArrayList<>();
        if (tabsWidth(v.tabs(), 0, n, false) + 6 * n + gap * (n - 1) <= W) {
            rowsOfTabs.add(new int[]{0, n});
        } else {
            int half = (n + 1) / 2;
            rowsOfTabs.add(new int[]{0, half});
            rowsOfTabs.add(new int[]{half, n});
        }
        for (int r = 0; r < rowsOfTabs.size(); r++) {
            int from = rowsOfTabs.get(r)[0], to = rowsOfTabs.get(r)[1], m = to - from, ry = ty + 19 * r;
            boolean bold = tabsWidth(v.tabs(), from, to, true) + 6 * m + gap * (m - 1) <= W;
            int spare = W - gap * (m - 1) - tabsWidth(v.tabs(), from, to, bold), x = 0;
            for (int i = from; i < to; i++) {
                String label = v.tabs().get(i);
                int k = i - from;
                int w = Canvas.width(label, bold) + spare / m + (k < spare % m ? 1 : 0);
                boolean on = i == v.active();
                c.smallButton(x, ry, w, on ? KitData.Small.GREEN : KitData.Small.DARK, label, on ? ON_GREEN : LIGHT, bold);
                if (!on) c.action(x, ry, w, 16, a.tab(i), "Seite " + label);
                x += w + gap;
            }
        }
        ty += 19 * (rowsOfTabs.size() - 1);
        int y = ty + 21;
        if (!v.rows().isEmpty() || v.own() != null) {
            int h = 26 + 11 * Math.max(1, v.rows().size()) + (v.own() == null ? 0 : 14);
            c.box(0, y, W, h, KitData.Box.CASINO_DARK);
            c.text(10, y + 8, Canvas.caps("Am meisten Plus"), GOLD, true);
            c.textRight(380, y + 8, "Gewinne minus Einsätze", GRAY, false);
            int ry = y + 21;
            TextColor[] medal = {TextColor.color(0xFFC83A), TextColor.color(0xC8CCD8), TextColor.color(0xE0884A)};
            if (v.rows().isEmpty()) c.text(14, ry, "Noch hat niemand gespielt.", GRAY, false);
            for (int i = 0; i < v.rows().size(); i++) {
                String[] r = v.rows().get(i);
                c.text(14, ry + 11 * i, r[0], i < 3 ? medal[i] : GRAY, true);
                c.text(40, ry + 11 * i, r[1], WHITE, false);
                c.textRight(376, ry + 11 * i, r[2], r[2].startsWith("-") ? RED : GREEN, false);
            }
            if (v.own() != null) c.text(14, y + h - 14, v.own(), GOLD_SOFT, true);
            y += h + 3;
        }
        if (!v.how().isEmpty()) {
            List<String> lines = new java.util.ArrayList<>();
            List<Boolean> starts = new java.util.ArrayList<>();
            for (String para : v.how()) {
                List<String> w = Canvas.wrap(para, W - 34);
                for (int k = 0; k < w.size(); k++) {
                    lines.add(w.get(k));
                    starts.add(k == 0);
                }
            }
            int h = 24 + 10 * lines.size();
            c.box(0, y, W, h, KitData.Box.CASINO_DARK);
            c.text(10, y + 8, Canvas.caps("So geht's"), GOLD, true);
            for (int i = 0; i < lines.size(); i++) {
                if (starts.get(i)) c.text(12, y + 20 + 10 * i, "▶", BTN_GRAY, false);
                c.text(22, y + 20 + 10 * i, lines.get(i), LIGHT, false);
            }
            y += h + 3;
        }
        if (!v.commands().isEmpty()) {
            int h = 24 + 11 * v.commands().size();
            c.box(0, y, W, h, KitData.Box.CASINO_DARK);
            c.text(10, y + 8, Canvas.caps("Befehle"), GOLD, true);
            for (int i = 0; i < v.commands().size(); i++) {
                String[] cmd = v.commands().get(i);
                c.text(14, y + 20 + 11 * i, cmd[0], TextColor.color(0x5FE3C4), false);
                c.textRight(376, y + 20 + 11 * i, cmd[1], GRAY, false);
            }
        }
        return c;
    }

    private static int tabsWidth(List<String> tabs, int from, int to, boolean bold) {
        int w = 0;
        for (int i = from; i < to; i++) w += Canvas.width(tabs.get(i), bold);
        return w;
    }
}
