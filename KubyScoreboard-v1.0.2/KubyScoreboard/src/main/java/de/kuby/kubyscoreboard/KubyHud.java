package de.kuby.kubyscoreboard;

import de.kuby.kubyplugins.util.SmallCaps;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Scoreboard in der UI 2.0 (Archiv „Kuby-Scoreboard-Transparent-Claude“, ChatGPT 23.12.2026) für Java-Spieler mit Pack, in zwei
 * Fassungen: Glas (durchscheinende Fläche) und Klar (ohne Fläche). Schriftzug, Fläche, Linien und Symbole sind ein Bild je Modus
 * und hängen am Titel; dieser Renderer schreibt nur die Beschriftungen und Werte.
 * Er liest die fertigen Zeilen aus {@link ScoreboardService}, ihre Nummern (ab 1) stehen in {@link #make}.
 * <p>
 * Minecraft malt hinter Titel und Zeilen ein dunkles Feld, so breit wie der breiteste Text plus 4 px. Damit es nicht durchscheint,
 * ist hier jeder Text genau {@link #NONE} = -4 px breit (Abstände rückwärts): das Feld ist dann 0 px breit. Der Anfang wird um
 * denselben Betrag nach links geholt ({@link #START}), dadurch steht alles dort, wo es bei 116 px Breite stünde.
 */
final class KubyHud {

    record Board(String title, List<String> lines) {
    }

    private record Run(String text, int width) {
    }

    private static final String OPEN = "<shadow:#00000000><font:kubyplugins:hud2>", OPEN_CLEAR = "<shadow:#00000000><font:kubyplugins:hud2_klar>", CLOSE = "</font></shadow>";
    private static final String WHITE = "F4F7FF", GOLD = "FFD368", GREEN = "83F4AB", BLUE = "80DEFF", PINK = "EBA5FF", RED = "FF8387",
            VIOLET = "BBA2FF", CHIPS = "FF93BB", LABEL = "C6D3E9";
    /** Breite jedes Textes für Minecraft (macht das dunkle Feld 0 px breit) und linker Rand der 116 px breiten Sidebar. */
    private static final int NONE = -4, START = NONE - 116;
    /** Textanfang neben dem Symbol, Breite bis zum rechten Rand. */
    private static final int TEXT = 14, FIELD = 95;
    /** Kleinster Abstand zwischen Beschriftung und Wert. */
    private static final int GAP = 4;
    /** Zeichen aus dem Pack (Symbole, Abstände) in den alten Zeilen. */
    private static final Pattern OLD = Pattern.compile("[\\uE000-\\uF8FF]");
    private static final List<String> MODES = List.of("smp", "survival", "skyblock", "hub", "casino");
    /** Zeilen aus dem Service und Zeilen des Rahmens je Modus (die letzte ist leer). */
    private static final int[] INPUT = {15, 14, 15, 14, 13}, OUTPUT = {15, 14, 15, 13, 12};
    /** Glas, Klar je Modus. */
    private static final String[][] TITLES = new String[2][MODES.size()];
    private static final String EMPTY = OPEN + move(NONE) + CLOSE;
    private static final Map<Character, Character> CAPS = new HashMap<>();

    static {
        for (char c : "abcdefghijklmnopqrstuvwxyzäöü".toCharArray()) {
            String t = SmallCaps.of(String.valueOf(c));
            if (t.length() == 1 && t.charAt(0) != c) CAPS.put(t.charAt(0), c);
        }
        for (int k = 0; k < 2 * MODES.size(); k++) {
            int m = k % MODES.size(), look = k / MODES.size();
            int[] tiles = HudMetrics.TILES[m];
            StringBuilder b = new StringBuilder((look == 1 ? OPEN_CLEAR : OPEN) + "<white>");
            int pen = 0;
            for (int i = 0; i < tiles.length; i += 2) {
                int start = START + (i % 4 == 0 ? -6 : 56);
                b.append(move(start - pen)).append((char) tiles[i]);
                pen = start + tiles[i + 1];
            }
            TITLES[look][m] = b.append(move(NONE - pen)).append(CLOSE).toString();
        }
    }

    private final String[] out;
    private final List<String> raw;

    private KubyHud(int count, List<String> source) {
        out = new String[count];
        Arrays.fill(out, EMPTY);
        raw = source;
    }

    /** clear: Fassung Klar statt Glas. null: Modus oder Zeilenzahl unbekannt, dann zeichnet das alte Aussehen ({@link SbUi}). */
    static Board make(String mode, List<String> source, boolean clear) {
        int m = MODES.indexOf("lobby".equals(mode) ? "hub" : mode);
        if (m < 0 || source.size() != INPUT[m]) return null;
        KubyHud h = new KubyHud(OUTPUT[m], source);
        h.row(2, 2, "Rang", rankColor(source.get(1)));
        switch (m) {
            case 0, 2 -> {
                h.row(3, 3, "Team", WHITE);
                h.row(5, 5, "Coins", h.money(5));
                h.row(6, 6, "Juwelen", PINK);
                h.row(7, 7, "XP", GREEN);
                if (m == 0) {
                    h.row(9, 8, "Trophäen", VIOLET);
                    h.row(10, 9, "Kills", RED);
                    h.row(11, 10, "Tode", WHITE);
                } else {
                    h.row(9, 8, "Insel", BLUE);
                    h.row(10, 9, "Generatoren", GOLD);
                    h.row(11, 10, "One-Block", GREEN);
                }
                h.row(13, 11, "Keyall in", GOLD);
                h.row(14, 14, "Online", GREEN);
            }
            case 1 -> {
                h.row(3, 3, "Level", GREEN);
                h.row(4, 4, "Job", BLUE);
                h.row(6, 6, "Coins", h.money(6));
                h.row(7, 7, "Juwelen", PINK);
                h.row(8, 8, "Tokens", GOLD);
                h.row(9, 9, "Claimblöcke", GREEN);
                h.row(10, 10, "Keyall in", GOLD);
                h.text(12, h.full(12), WHITE);
                h.text(13, h.full(13), GOLD);
            }
            case 3 -> {
                h.row(3, 4, "Juwelen", PINK);
                h.center(5, "Spieler je Modus", BLUE);
                h.row(7, 7, "SMP", WHITE);
                h.row(8, 8, "Survival", WHITE);
                h.row(9, 9, "Skyblock", WHITE);
                h.row(10, 10, "Lobby", WHITE);
                h.row(12, 13, "Online", GREEN);
            }
            default -> {
                h.text(3, h.full(3), WHITE);
                h.row(5, 5, "Coins", h.money(5));
                h.row(6, 6, "Chips", CHIPS);
                h.text(8, "Letzter Gewinn", WHITE);
                String win = h.full(9);
                h.center(9, win, win.startsWith("-") ? RED : win.startsWith("+") ? GREEN : GOLD);
                h.row(11, 11, "Im Casino", BLUE);
            }
        }
        return new Board(TITLES[clear ? 1 : 0][m], List.of(h.out));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Zeilen (dst: Zeile im Rahmen, src: Zeile aus dem Service, beide ab 1)
    // ---------------------------------------------------------------------------------------------------------------

    /** Beschriftung links, Wert rechtsbündig. */
    private void row(int dst, int src, String label, String color) {
        String s = raw.get(src - 1);
        int split = s.indexOf(": ");
        String value = normalize(split < 0 ? s : s.substring(split + 2));
        if (label.equals("Keyall in") && s.contains("<red>")) color = RED;   // Keyall ausgeschaltet
        int free = FIELD - GAP;
        if (label.equals("Generatoren") && run(value, 1).width + run(label, 1).width > free) label = "Gens";
        Run l = run(label, 1);
        if (run(value, 2).width > free - l.width) l = run(label, 2);
        Run v = fit(value, free - l.width);
        put(dst, TEXT, "<#" + LABEL + ">" + l.text + move(FIELD - l.width - v.width) + "<#" + color + ">" + v.text, FIELD);
    }

    /** Text neben dem Symbol. */
    private void text(int dst, String s, String color) {
        Run r = fit(s, FIELD);
        put(dst, TEXT, "<#" + color + ">" + r.text, r.width);
    }

    /** Mittig im Rahmen. */
    private void center(int dst, String s, String color) {
        Run r = fit(s, 106);
        put(dst, (111 - r.width) / 2, "<#" + color + ">" + r.text, r.width);
    }

    /** Inhalt (width px breit) ab x in der Sidebar, danach zurück auf die Gesamtbreite {@link #NONE}. */
    private void put(int dst, int x, String content, int width) {
        out[dst - 1] = OPEN + move(START + x) + content + move(NONE - START - x - width) + CLOSE;
    }

    private String full(int src) {
        return normalize(raw.get(src - 1));
    }

    /** In Ruhe gold, beim Zählen grün oder rot. */
    private String money(int src) {
        String s = raw.get(src - 1);
        return s.contains("<green>") ? GREEN : s.contains("<red>") ? RED : GOLD;
    }

    private static String rankColor(String s) {
        return s.contains("<red>") ? RED : s.contains("<aqua>") ? BLUE : s.contains("<light_purple>") ? PINK : s.contains("<gold>") ? GOLD : WHITE;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Schrift
    // ---------------------------------------------------------------------------------------------------------------

    /** Abstand von n Pixeln (auch rückwärts) aus Zweierpotenzen. */
    private static String move(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = Math.abs(n); i != 0; i &= i - 1) s.append((char) ((n < 0 ? 0xF801 : 0xF811) + Integer.numberOfTrailingZeros(i)));
        return s.toString();
    }

    /** Reiner Text ohne Tags und Symbole; Small Caps werden zu normalen Buchstaben mit großem Anfang. */
    private static String normalize(String s) {
        String t = OLD.matcher(ScoreboardText.plain(s)).replaceAll("").strip().replace('—', '–').replace('−', '-');
        boolean small = false;
        StringBuilder b = new StringBuilder();
        for (char c : t.toCharArray()) {
            small |= CAPS.containsKey(c);
            b.append(CAPS.getOrDefault(c, c));
        }
        if (small && !b.isEmpty()) b.setCharAt(0, Character.toUpperCase(b.charAt(0)));
        return b.toString();
    }

    /**
     * Die Buchstaben haben rundherum 1 px Platz für die schwarze Kontur: das Bild beginnt deshalb 1 px weiter links und ist 2 px
     * breiter als der Vorschub in {@link HudMetrics#ADV} (siehe tools/build_hud2.py).
     */
    private static Run run(String s, int face) {
        StringBuilder b = new StringBuilder(move(-1));
        int w = 0;
        for (int pos = 0; pos < s.length(); ) {
            int c = s.codePointAt(pos);
            pos += Character.charCount(c);
            if (Character.isWhitespace(c)) {
                b.append(move(3));
                w += 3;
                continue;
            }
            int j = HudMetrics.ABC.indexOf(c);
            if (j < 0) j = HudMetrics.ABC.indexOf('?');
            b.append((char) (0xE400 + 128 * face + j)).append(move(-2));
            w += HudMetrics.ADV[face][j];
        }
        return new Run(b.append(move(1)).toString(), w);
    }

    /** Größte Schrift, in der s passt; sonst in der kleinsten gekürzt. */
    private static Run fit(String s, int limit) {
        for (int f = 0; f <= 2; f++) {
            Run r = run(s, f);
            if (r.width <= limit) return r;
        }
        for (int n = Math.min(s.length(), Math.max(0, limit)); n >= 0; n--) {
            Run r = run(s.substring(0, n) + "…", 2);
            if (r.width <= limit) return r;
        }
        return new Run("", 0);
    }
}
