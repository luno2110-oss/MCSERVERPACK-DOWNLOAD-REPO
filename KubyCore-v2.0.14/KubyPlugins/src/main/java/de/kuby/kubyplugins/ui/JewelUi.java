package de.kuby.kubyplugins.ui;

import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;

/**
 * Zeichenstift des Juwelenshops (Archiv „Kuby-Juwelenshop-Upgrade“): rechnet wie canvas.js dort, y ist immer die Mitte der Zeile.
 * Bilder kommen aus {@link JewelArt}, Texte aus den Schriften der UI 2.0. Zu lange Texte bekommen erst eine schmalere Schrift,
 * dann „…“.
 */
public class JewelUi {

    public static final int WHITE = 0xf5f4ff, GOLD = 0xffdd69, SOFT = 0xb7c5df, AQUA = 0x6aefff, VIOLET = 0xe09aff, RED = 0xff727c,
            GREEN = 0x70f6a0, BLUE = 0x90ceff, CREAM = 0xfff0c8;
    /** Farbverlauf der Überschriften statt einer Farbe. */
    public static final int TITLE_INK = -1;
    private static final Consumer<Player> NOTHING = p -> { };

    protected final Canvas c;

    public JewelUi(String heading) {
        c = new Canvas(Aurora.WIDTH).heading(heading, TextColor.color(0xF2C84A));
    }

    public Canvas canvas() {
        return c;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Text
    // ---------------------------------------------------------------------------------------------------------------

    private static String cut(String s, int max) {
        if (SMALL.width(s) <= max) return s;
        while (!s.isEmpty() && SMALL.width(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s.stripTrailing() + "…";
    }

    private static Aurora.Face face(String s, Aurora.Face want, int max) {
        if (want.width(s) <= max) return want;
        if (want == TITLE && FEATURE.width(s) <= max) return FEATURE;
        return COMPACT.width(s) <= max ? COMPACT : SMALL;
    }

    /** align: 0 mittig, 1 links ab x, 2 rechts bis x. */
    private int put(String text, double x, double y, int max, Aurora.Face want, int rgb, int align) {
        String s = cut(Ui2.tr(text), max);
        if (s.isEmpty()) return 0;
        Aurora.Face f = face(s, want, max);
        int w = f.width(s), left = (int) Math.round(align == 0 ? x - w / 2.0 : align == 2 ? x - w : x);
        int top = (int) Math.round(y - f.cell / 2.0);
        if (left < 0 || left + w > Aurora.WIDTH || top < 0 || top + f.cell > Aurora.HEIGHT)
            throw new IllegalArgumentException("Juwelenshop-Text außerhalb: " + s);
        boolean big = f == TITLE || f == FEATURE;
        if (big && rgb != TITLE_INK) c.jewelLabel(left, top, f, s, TextColor.color(rgb));
        else c.auroraLabel(left, top, w, f.cell, f.encode(s), s, TextColor.color(rgb != TITLE_INK ? rgb : big ? 0xffffff : CREAM));
        return w;
    }

    public void text(String s, double x, double y, int max, Aurora.Face f, int rgb) {
        put(s, x, y, max, f, rgb, 0);
    }

    /** Liefert die Breite. */
    public int left(String s, double x, double y, int max, Aurora.Face f, int rgb) {
        return put(s, x, y, max, f, rgb, 1);
    }

    public void right(String s, double x, double y, int max, Aurora.Face f, int rgb) {
        put(s, x, y, max, f, rgb, 2);
    }

    /** Juwel und Zahl, zusammen mittig um cx. */
    public void jewel(double cx, double y, long n, Aurora.Face want, int max) {
        String s = Msg.coins(n);
        Aurora.Face f = want;
        int size = icon(f);
        for (Aurora.Face t : new Aurora.Face[]{want, FIGURE, COMPACT, SMALL}) {
            f = t;
            size = icon(t);
            if (t.width(s) + size + 3 <= max) break;
        }
        int w = f.width(s) + size + 3, x = (int) Math.round(cx - w / 2.0);
        art("juwel" + size, x, (int) Math.round(y - size / 2.0), Canvas.Z_TEXT);
        put(s, x + size + 3, y, Math.max(12, max - size - 3), f, GREEN, 1);
    }

    private static int icon(Aurora.Face f) {
        return f == FEATURE ? 16 : f == SMALL ? 9 : 12;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bilder und Klicks
    // ---------------------------------------------------------------------------------------------------------------

    /** dark: abgedunkelt hinter der Quittung. */
    public void plate(String name, boolean dark) {
        c.jewelPlate(name, dark ? TextColor.color(0x333338) : null);
    }

    /** Die Kulissen der Platte bewegen sich (nur auf einer hellen Platte). */
    public void stages(String name) {
        c.jewelStages(name);
    }

    public void art(String name, int x, int y, int z) {
        c.jewelArt(x, y, name, z);
    }

    /** Bild vor einer bewegten Kulisse, free: dasselbe ohne Hintergrund. */
    public void artStaged(String name, String free, int x, int y, int z) {
        c.jewelArtStaged(x, y, name, free, z);
    }

    /** Taste mit w × h sichtbaren Pixeln (das Bild hat 3 px Schattenrand je Seite). */
    public void button(int x, int y, int w, int h, String skin) {
        art("btn_" + w + "_" + h + "_" + skin, x - 3, y - 3, Canvas.Z_BUTTON);
    }

    public void fx(String scene, int x, int y) {
        c.jewelFx(scene, x, y);
    }

    protected static int row(double v) {
        return (int) Math.round(v / 9) * 9;
    }

    protected static Component tip(String s) {
        return Component.text(Canvas.isLit(s) ? s.substring(1) : I18n.ctx(s), NamedTextColor.GRAY);
    }

    /** Klickfläche, auf die 9-px-Zeilen des Fensters gerundet. click null: nur der Hinweis. */
    public void hit(double x, double y, double w, double h, String tip, Consumer<Player> click) {
        int top = row(y), bottom = Math.max(top + 9, row(y + h)), left = (int) Math.round(x);
        c.auroraHit(left, top, (int) Math.round(x + w) - left, bottom - top, click == null ? NOTHING : click, tip(tip));
    }

    public void link(int x, int y, int w, int h, String tip, String url) {
        int top = row(y);
        c.auroraLink(x, top, w, Math.max(9, row(y + h) - top), url, tip(tip));
    }
}
