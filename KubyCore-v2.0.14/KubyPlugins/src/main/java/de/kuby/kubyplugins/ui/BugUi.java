package de.kuby.kubyplugins.ui;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;

/**
 * Zeichenstift des Bug-Menüs (Archiv „Kuby-Bugmenue“): wie {@link JewelUi}, Bilder aus {@link BugArt}.
 */
public final class BugUi extends JewelUi {

    private static final int[] TAB_X = {14, 98, 182, 266}, TAB_W = {80, 80, 81, 81};

    public BugUi(String heading) {
        super(heading);
    }

    @Override
    public void plate(String name, boolean dark) {
        c.bugPlate(name);
    }

    @Override
    public void art(String name, int x, int y, int z) {
        c.bugArt(x, y, name, z);
    }

    /** Bewegungen einer Szene, alle Stufen übereinander. line: höchstens in dieser Textzeile, alles aus späteren Zeilen liegt darüber. */
    public void scene(String name, int dy, int line) {
        scene(c, name, dy, line);
    }

    public static void scene(Canvas c, String name, int dy, int line) {
        for (int i = 0; !BugArt.fx(name + i).isEmpty(); i++) c.bugFx(name + i, dy, line, i);
    }

    /** Kopf: Titel, Zeile darunter, Juwelen, Schließen und die vier Reiter (der aktive ohne Klick). */
    public void head(String title, String sub, int subInk, long jewels, String jewelTip, List<String> tabs, int active,
                     IntFunction<Consumer<Player>> nav, Consumer<Player> close) {
        left(Canvas.lit(Ui2.tr(title).toUpperCase(java.util.Locale.ROOT)), 61.5, 17, 210, TITLE, TITLE_INK);
        left(sub, 62, 31.7, 208, LABEL, subInk);
        String n = Ui2.num(jewels), s = SMALL.width(n) <= 25 ? n : shortNum(jewels);
        boolean big = s.length() < 5 && FIGURE.width(s) <= 22;
        art(big ? "juwel_gross" : "juwel_klein", big ? 282 : 283, 15, Canvas.Z_ICON);
        text(Canvas.lit(s), 308, 22.4, big ? 22 : 25, big ? FIGURE : COMPACT, GOLD);
        hit(279, 13, 44, 19, jewelTip, null);
        if (close != null) hit(327, 11, 22, 22, "Schließen", close);
        for (int i = 0; i < tabs.size(); i++) {
            text(tabs.get(i), TAB_X[i] + TAB_W[i] / 2.0, 53.15, TAB_W[i] - 5, STRONG, i == active ? GOLD : WHITE);
            if (i != active && nav != null) hit(TAB_X[i], 44, TAB_W[i], 20, tabs.get(i), nav.apply(i));
        }
    }

    /** 12.345 → „12,3k“ (der volle Betrag steht im Hinweis beim Zeigen). */
    private static String shortNum(long n) {
        String[] unit = {"", "k", "M", "Mrd.", "Bio.", "Brd.", "Tr."};
        double a = n;
        int i = 0;
        for (; a >= 1000 && i < unit.length - 1; i++) a /= 1000;
        double cut = a >= 100 || i > 2 ? Math.floor(a) : Math.floor(a * 10) / 10;
        return String.format(java.util.Locale.GERMANY, cut == Math.floor(cut) ? "%.0f%s" : "%.1f%s", cut, unit[i]);
    }

    /** Kleines Juwel und Betrag, rechts bis x. */
    public void reward(int n, int x, double y) {
        String s = "+" + Ui2.num(n);
        int w = Math.min(53, STRONG.width(s));
        art("juwel", x - w - 7 - 5, (int) Math.round(y - 5), Canvas.Z_ICON);
        right(Canvas.lit(s), x, y, 53, STRONG, GREEN);
    }

    /** Blättern: Pfeile an x und x + w, dazwischen die Seite. */
    public void pager(int x, int y, int w, int page, int pages, IntFunction<Consumer<Player>> go) {
        boolean l = page > 0, r = page < pages - 1;
        art(l ? "blatt_links" : "blatt_links_aus", x - 3, y - 3, Canvas.Z_BUTTON);
        art(r ? "blatt_rechts" : "blatt_rechts_aus", x + w - 26, y - 3, Canvas.Z_BUTTON);
        text("Seite " + (page + 1) + " / " + pages, x + w / 2.0, y + 10, w - 49, STRONG, WHITE);
        if (go == null) return;
        if (l) hit(x, y, 23, 20, "Vorherige Seite", go.apply(page - 1));
        if (r) hit(x + w - 23, y, 23, 20, "Nächste Seite", go.apply(page + 1));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Texte der Spieler
    // ---------------------------------------------------------------------------------------------------------------

    /** Paare: Zeichen aus dem Text, Zeichen der Schrift. */
    private static final String SWAP = "„'“'”'‚'‘'`'´'\"'—–‐-−-<(>)[(](;,*·@a{(})\\/~-^'\t \n \r ";

    /**
     * Nur für die Anzeige: Zeichen, die es in der Schrift nicht gibt, durch ähnliche ersetzen und Leerzeichen zusammenfassen.
     * Gespeichert und im Hinweis beim Zeigen steht immer der ganze Text.
     */
    public static String plain(String s) {
        StringBuilder b = new StringBuilder();
        (s == null ? "" : s).codePoints().forEach(cp -> {
            char ch = cp > 0xffff ? '·' : (char) cp;
            if (cp == 0xfe0f || cp == 0x200d) return;
            if (Aurora.ABC.indexOf(ch) < 0) for (int i = 0; i < SWAP.length(); i += 2) if (SWAP.charAt(i) == ch) {
                ch = SWAP.charAt(i + 1);
                break;
            }
            if (ch != ' ' && Aurora.ABC.indexOf(ch) < 0) {
                String base = java.text.Normalizer.normalize(String.valueOf(ch), java.text.Normalizer.Form.NFD);
                ch = Aurora.ABC.indexOf(base.charAt(0)) >= 0 ? base.charAt(0) : '·';
            }
            if (ch == ' ' && (b.isEmpty() || b.charAt(b.length() - 1) == ' ')) return;
            b.append(ch);
        });
        return b.toString().stripTrailing();
    }

    /** Auf max Pixel gekürzt, mit „…“. */
    public static String shorten(String s, int max, Aurora.Face f) {
        if (f.width(s) <= max) return s;
        int n = s.length();
        while (n > 0 && f.width(s.substring(0, n)) + f.width("…") > max) n--;
        return s.substring(0, n).stripTrailing() + "…";
    }

    /** Umbruch an Wörtern; zu lange Wörter werden geteilt. */
    public static List<String> wrap(String s, int max, Aurora.Face f) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (!line.isEmpty() && f.width(line + " " + word) > max) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            for (char ch : word.toCharArray()) {
                if (f.width(line.toString() + ch) > max) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                line.append(ch);
            }
        }
        if (!line.isEmpty()) out.add(line.toString());
        return out;
    }
}
