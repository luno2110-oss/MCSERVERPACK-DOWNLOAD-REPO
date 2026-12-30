package de.kuby.kubyplugins.ui;

import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;

/**
 * Zeichenbaukasten der UI 2.0 für Battlepass und SMP-Quests (Archiv „Kuby-Battlepass-Schatzkammer“, ChatGPT 23.12.2026):
 * Rahmen mit Kopf, Reihen, Tasten, Balken, Blättern und mittige Überschriften auf der Fläche 360 × 288. Die Regeln (Abstände,
 * Schriftwahl, Mittelachse x = 180) sind aus dem Referenzrenderer Layout.java des Archivs übernommen
 * (tools/assets/ui2/pass/Layout.java), die Bilder heißen in {@link MenuArt} „pass/…“. Weitere Menüs (Spawner) nehmen denselben
 * Baukasten mit eigenem Bildersatz.
 *
 * <p>Texte werden im Sprach-Kontext übersetzt (I18n), außer mit {@link Canvas#lit} markierte Spielernamen. Zu lange Texte
 * bekommen erst eine schmalere Schrift, dann „…“.
 */
public final class Ui2 {

    public static final int WHITE = 0xfffeff, CREAM = 0xfff5dc, SOFT = 0xc5cfe3, GOLD = 0xffde69, GREEN = 0x70ffa1,
            AQUA = 0x70eaff, DIM = 0xa7b4cb, PINK = 0xeba4ff, TITLE_GOLD = 0xffff68;
    /** Banner und breite Reihen: linker Rand, gemeinsame Mittelachse. */
    public static final int BANNER_X = 9, AXIS = 180;
    private static final String PASS = "pass/";
    /** Letzte Textzeile für die Bewegungen am Podest: Schilder, Platznummern und Liste stehen alle in späteren Zeilen. */
    private static final int PODIUM_LINE = 13;
    private static final Consumer<Player> NOTHING = p -> { };

    /** Ebene des Rahmens; darüber kommen die Flächen, jede über allen früheren, die sie (auch nur mit dem Schatten) berührt. */
    private static final int Z_FRAME = -30;

    private final Canvas c;
    private final List<int[]> flats = new ArrayList<>();
    private final String set;
    private boolean rows;
    /** Käfige in Zeichenreihenfolge: jeder glimmt zu einer anderen Zeit. */
    private int cages;
    private String frame, banner;

    public Ui2(String heading) {
        this(heading, PASS);
    }

    /** set: Bildersatz in {@link MenuArt}, z. B. „spawner/“. */
    public Ui2(String heading, String set) {
        this.set = set;
        c = new Canvas(Aurora.WIDTH).heading(heading, TextColor.color(0xF2C84A));
    }

    public Canvas canvas() {
        return c;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Text
    // ---------------------------------------------------------------------------------------------------------------

    /** Übersetzt und auf die Zeichen der UI-2.0-Schrift gebracht. */
    public static String tr(String s) {
        if (s == null) return "";
        return Aurora.letters(Canvas.isLit(s) ? s.substring(1) : I18n.ctx(s));
    }

    public static String num(long v) {
        return Msg.coins(v);
    }

    /** Restzeit in Worten: „8 Tage“, „5 Std.“, „12 Min.“; dative: „5 Tagen“. */
    public static String time(long ms, boolean en, boolean dative) {
        long min = Math.max(0, ms) / 60_000, h = min / 60, d = h / 24;
        if (d >= 1) return d + (en ? d == 1 ? " day" : " days" : d == 1 ? " Tag" : dative ? " Tagen" : " Tage");
        if (h >= 1) return h + (en ? " h" : " Std.");
        return Math.max(1, min) + (en ? " min" : " Min.");
    }

    /** „187/250“; passt das nicht, ab 10.000 in Tausendern („16k/50k“), damit das Ziel nie abgeschnitten wird. */
    public static String count(long value, long goal, int max) {
        String s = num(value) + "/" + num(goal);
        return SMALL.width(s) <= max ? s : kilo(value) + "/" + kilo(goal);
    }

    private static String kilo(long v) {
        return v >= 10_000_000 ? num(v / 1_000_000) + "M" : v >= 10_000 ? num(v / 1000) + "k" : num(v);
    }

    private static String ell(String s, int max) {
        if (SMALL.width(s) <= max) return s;
        while (!s.isEmpty() && SMALL.width(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s.stripTrailing() + "…";
    }

    /** Passt der Text in der kleinsten Schrift ganz in max Pixel? */
    public static boolean fits(String s, int max) {
        return SMALL.width(tr(s)) <= max;
    }

    /** Schrift, in der s in max Pixel passt (gewünschte, schmale, kleinste). */
    public static Aurora.Face fitted(String s, Aurora.Face face, int max) {
        if (face.width(s) <= max) return face;
        return COMPACT.width(s) <= max ? COMPACT : SMALL;
    }

    /** y: Oberkante der Großbuchstaben (nicht der Zeichenzelle). */
    private void label(int x, int y, String s, Aurora.Face f, int rgb) {
        int w = f.width(s), top = y - f.asc;
        if (x < 0 || x + w > Aurora.WIDTH + 1 || top < 0 || top + f.cell > Aurora.HEIGHT)
            throw new IllegalArgumentException("UI 2.0 Text außerhalb: " + s);
        if (!s.isEmpty()) c.auroraLabel(x, top, w, f.cell, f.encode(s), s, TextColor.color(rgb));
    }

    public void center(int mid, int y, String text, Aurora.Face face, int max, int rgb) {
        String s = ell(tr(text), max);
        Aurora.Face f = fitted(s, face, max);
        label(mid - (f.width(s) - 1) / 2, y + (f != face ? 1 : 0), s, f, rgb);
    }

    public void left(int x, int y, int max, String text, Aurora.Face face, int rgb) {
        String s = ell(tr(text), max);
        Aurora.Face f = fitted(s, face, max);
        label(x, y + (f == SMALL ? 1 : 0), s, f, rgb);
    }

    public void right(int x, int y, int max, String text, Aurora.Face face, int rgb) {
        String s = ell(tr(text), max);
        Aurora.Face f = fitted(s, face, max);
        label(x - f.width(s), y + (f == SMALL ? 1 : 0), s, f, rgb);
    }

    /** Zahl oben rechts im Kopf, rechtsbündig an x = 321. */
    public void wallet(int y, String text, int rgb) {
        String s = ell(tr(text), 74);
        Aurora.Face f = fitted(s, FIGURE, 74);
        label(321 - f.width(s), y + (f == FIGURE ? 0 : 1), s, f, rgb);
    }

    /**
     * Anfang einer Zeile, deren sichtbare Bildpunkte mittig auf {@link #AXIS} liegen. lead: Vorschub vor dem Text (Symbol,
     * Balken), leadInk: erster sichtbarer Bildpunkt davon (-1: kein Vorlauf).
     */
    private static int start(Aurora.Face f, String s, int lead, int leadInk) {
        int lo = leadInk >= 0 ? leadInk : Integer.MAX_VALUE, hi = 0, cursor = 3 * lead;
        for (char ch : s.toCharArray()) {
            if (ch != ' ' && AuroraInk.right(f, ch) > 0) {
                lo = Math.min(lo, cursor + AuroraInk.left(f, ch));
                hi = Math.max(hi, cursor + AuroraInk.right(f, ch));
            }
            cursor += 3 * f.advance(ch);
        }
        return hi == 0 ? AXIS - cursor / 6 : AXIS - Math.round((lo + hi) / 6f);
    }

    /** Zeile eines Banners, nach dem sichtbaren Schriftbild mittig. */
    public void banner(int y, String text, Aurora.Face face, int max, int rgb) {
        String s = ell(tr(text), max);
        Aurora.Face f = fitted(s, face, max);
        label(start(f, s, 0, -1), y + (f != face ? 1 : 0), s, f, rgb);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bilder
    // ---------------------------------------------------------------------------------------------------------------

    private MenuArt.Art art(String name) {
        MenuArt.Art a = MenuArt.get(set + name);
        if (a == null) throw new IllegalArgumentException("UI 2.0 Grafik fehlt: " + name);
        return a;
    }

    public boolean has(String name) {
        return MenuArt.get(set + name) != null;
    }

    /** Bild ohne eigenen Klick (die Klickreihen decken die Fläche ab). Tasten und Reihen haben 3 px Schattenrand. */
    public void sprite(String name, int x, int y) {
        int z = Canvas.Z_ICON;
        // Flächen und die Tasten, die vor der ersten Fläche kommen (Reiter oben): in der gezeichneten Reihenfolge
        boolean panel = name.startsWith("row_") || name.startsWith("mine_");
        rows |= panel;
        if (panel || !rows && name.startsWith("btn_")) z = flat(x - 3, y - 3, art(name));
        else if (name.equals("hline")) z = Canvas.Z_BOX + 1;
        else if (name.startsWith("btn_") || name.equals("schliessen")) z = Canvas.Z_BUTTON;
        else if (name.startsWith("rail_") || name.startsWith("load_")) z = Canvas.Z_FILL;
        else if (name.equals("track")) z = Canvas.Z_BUTTON;
        // kleine Zeichen in der Ecke eines anderen Bilds
        else if (name.equals("hinweis") || name.equals("check10") || name.equals("ui_schloss") || name.equals("control_lock")) z = Canvas.Z_LINE;
        int d = panel || name.startsWith("btn_") || name.equals("schliessen") ? 3 : 0;
        art(name);
        String live = set.equals("spawner/") ? SpawnerArt.live(name) : null;
        if (live == null) c.ui2Art(x - d, y - d, set + name, z, false);
        else c.liveArt(x - d, y - d, set + name, z, live, name.startsWith("mine_") ? 216 : 200 + cages++ % 8);
    }

    /** Eigenes Zeichen des Bildersatzes, sonst das gemeinsame. */
    private String own(String name, String common) {
        return has(name) ? name : common;
    }

    /** Eigener Rahmen des Bildersatzes statt des gemeinsamen (vor {@link #header}). */
    public void frame(String name) {
        art(name);
        frame = name;
    }

    /** Große Fläche ohne Schattenrand (Banner, Kulisse, Podest), über allen früheren Flächen, die sie berührt. */
    public void layer(String name, int x, int y) {
        rows = true;
        c.ui2Art(x, y, set + name, flat(x, y, art(name)), false);
    }

    /**
     * Banner aus drei Stücken name0 bis name2 nebeneinander (wie {@link #layer}). live: Sprite, das ein Client mit Bewegungen
     * stattdessen sieht (tools/build_ui2_arena.py), null: immer das Standbild.
     */
    public void banner(String name, int x, int y, String live) {
        rows = true;
        java.util.List<String> parts = new java.util.ArrayList<>();
        int z = 0, w = 0;
        for (int i = 0; i < 3; i++) {
            MenuArt.Art a = art(name + i);
            z = Math.max(z, flat(x + w, y, a));
            parts.add(set + name + i);
            w += a.w();
        }
        if (live != null) c.liveArt(x, y, parts, z, live, 216);
        else for (int i = 0; i < 3; i++) c.ui2Art(x + i * w / 3, y, parts.get(i), z, false);
    }

    /**
     * Große Fläche wie {@link #layer}, deren obere Reihen ein Client mit Bewegungen als Effekt sieht (tools/build_ui2_arena.py).
     * live null: immer das Standbild.
     */
    public void layer(String name, int x, int y, String live, int liveRows) {
        if (live == null) {
            layer(name, x, y);
            return;
        }
        rows = true;
        c.liveArt(x, y, java.util.List.of(set + name), flat(x, y, art(name)), live, 216, liveRows);
    }

    /** Bild auf einer festen Ebene (Canvas.Z_…). */
    public void at(String name, int x, int y, int z) {
        art(name);
        c.ui2Art(x, y, set + name, z, false);
    }

    /** Symbol und Text zusammen mittig um mid: Symbolmitte dx nach dem Anfang, der Text nach lead Pixeln. icon null: nur Text. */
    public void symbolText(int mid, int y, String icon, int dx, int iconY, int lead, String text, Aurora.Face face, int max, int rgb) {
        String s = ell(tr(text), max);
        Aurora.Face f = fitted(s, face, max);
        int x = mid - (f.width(s) + lead) / 2;
        if (icon != null) mid(icon, x + dx, iconY);
        label(x + lead, y, s, f, rgb);
    }

    /** Kleine Taste auf einer anderen Taste (An/Aus im Filter), ohne Klick. */
    public void chip(String name, int x, int y) {
        c.ui2Art(x - 3, y - 3, set + name, Canvas.Z_FILL, false);
    }

    private int flat(int x, int y, MenuArt.Art a) {
        int z = Z_FRAME + 1;
        // nebeneinander auf gleicher Höhe (nur die Schattenränder berühren sich): gleiche Ebene, da entscheidet schon links
        // vor rechts (Canvas.buildLine)
        for (int[] f : flats)
            if (x < f[2] && f[0] < x + a.w() && y < f[3] && f[1] < y + a.h()) z = Math.max(z, f[1] == y && f[2] - x <= 6 ? f[4] : f[4] + 1);
        if (z >= Canvas.Z_BOX) throw new IllegalStateException("UI 2.0: zu viele Flächen übereinander");
        flats.add(new int[]{x, y, x + a.w(), y + a.h(), z});
        return z;
    }

    /** Symbol mit der Mitte bei x, y. */
    public void mid(String name, int x, int y) {
        MenuArt.Art a = art(name);
        sprite(name, x - 3 * a.w() / 6, y - 3 * a.h() / 6);
    }

    /**
     * Symbol in der gewünschten Größe, sonst die nächstkleinere (Symbole im Archiv: 18, 24, 30, 39, 45). false, wenn es keins gibt.
     */
    public boolean pic(String name, int size, int x, int y) {
        if (name == null) return false;
        for (int s : new int[]{45, 39, 30, 24, 18}) {
            if (s <= size && has(name + s)) {
                mid(name + s, x, y);
                return true;
            }
        }
        return false;
    }

    /** Fläche mit w × h sichtbaren Pixeln. */
    public void row(int w, int h, int x, int y) {
        sprite("row_" + w + "_" + h, x, y);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Klicks
    // ---------------------------------------------------------------------------------------------------------------

    /** click null: nur Tooltip. */
    public void hit(int x, int y, int w, int h, Consumer<Player> click, String tip) {
        hit(x, y, w, h, click, Component.text(I18n.ctx(tip), NamedTextColor.GRAY));
    }

    public void hit(int x, int y, int w, int h, Consumer<Player> click, Component tip) {
        c.auroraHit(x, y, w, h, click == null ? NOTHING : click, tip);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bausteine
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * Vor {@link #header}: Rahmen mit bewegtem Banner („tal“ ab y 55, „gilde“ ab y 83, „schatz“ und „schatz_hoch“ ab y 82, „podest“
     * ab y 73). Ohne
     * Bewegung bleibt das Bild stehen.
     */
    public void questBanner(String name) {
        banner = name;
    }

    /** Rahmen, Kopfbild (null: keins), Titelbild (zwei Teile; ohne Bild der Text selbst), Unterzeile und Schließen. */
    public void header(String picture, String title, String sub, int rgb) {
        // höhere Rahmenteile, wenn ein Menü viele Ebenen übereinander hat (Spawner-Übersicht)
        if (banner != null) {
            c.bannerPlate("quest_" + banner);
            // Podest der Trophäen: Bewegungen der Seite „Bug-Jäger“, einen Pixel tiefer
            if (banner.equals("podest")) BugUi.scene(c, "jaeger", 1, PODIUM_LINE);
            else c.questFx(banner, banner.equals("tal") ? 5 : 8);
        } else if (frame != null) c.ui2Art(0, 0, set + frame, Z_FRAME, false);
        else if (has("rahmen_hoch")) c.ui2Art(0, 0, set + "rahmen_hoch", Z_FRAME, false);
        else c.ui2Frame(Z_FRAME);
        if (picture != null) mid(picture, 38, 27);
        if (has("titel_" + title + "_0")) {
            sprite("titel_" + title + "_0", 65, 10);
            sprite("titel_" + title + "_1", 65 + art("titel_" + title + "_0").w(), 10);
        } else {
            left(66, 15, 156, title, TITLE, CREAM);
        }
        left(66, 36, 156, sub, LABEL, rgb);
        sprite("schliessen", 326, 17);
        sprite(own("control_close", "ui_schliessen"), 331, 21);
        hit(326, 18, 20, 18, UiDialog::close, "Schließen");
    }

    /** Balken: Blau, fertig Gold; lime: Grün (abgeholt), gold: immer Gold. */
    public void meter(int x, int y, int w, double part, boolean lime, boolean gold) {
        sprite("rail_" + w, x, y);
        String color = lime ? "82e04a" : gold || part >= .999 ? "ffae20" : "22bbff";
        int n = (int) Math.round(Math.max(0, Math.min(1, part)) * (w - 2));
        if (part > 0) n = Math.max(1, n);
        if (part >= .999) n = w - 2;
        int sx = x + 1;
        for (int bit = 128; bit >= 1; bit /= 2) {
            if ((n & bit) == 0) continue;
            sprite("fill_" + color + "_" + bit, sx, y + 1);
            sx += bit;
        }
    }

    /** Taste; w × h ist die Klickfläche. kind: dark, gold, blue, green, royal, off (Spawner auch amber, violet). click und tip null: keine Klickfläche. */
    public void button(int x, int y, int w, int h, String kind, String icon, String text, int rgb, Consumer<Player> click, Component tip) {
        button(x, y, w, h, kind, icon, text, rgb, click, tip, false);
    }

    public void button(int x, int y, int w, int h, String kind, String icon, String text, int rgb, Consumer<Player> click, String tip) {
        button(x, y, w, h, kind, icon, text, rgb, click, tip == null ? null : Component.text(I18n.ctx(tip), NamedTextColor.GRAY), false);
    }

    /** Taste, deren Symbol und Text zusammen sichtbar mittig auf der Achse stehen (Freischalten). */
    public void axisButton(int x, int y, int w, int h, String kind, String icon, String text, int rgb, Consumer<Player> click, Component tip) {
        button(x, y, w, h, kind, icon, text, rgb, click, tip, true);
    }

    private void button(int x, int y, int w, int h, String kind, String icon, String text, int rgb, Consumer<Player> click, Component tip,
                        boolean axis) {
        // hohe Tasten (36, Übersicht der Spawner) sind 28 hoch gezeichnet, in der untersten Reihe 1 px tiefer
        int bh = h == 36 ? 28 : 23, cy = y + h / 2 + (h == 36 && y == 243 ? 1 : 0);
        sprite("btn_" + w + "_" + bh + "_" + kind, x, cy - bh / 2);
        int lead = icon == null ? 0 : art(icon).w() + 3, max = w - lead - 10;
        String s = ell(tr(text), max);
        Aurora.Face f = fitted(s, STRONG, max);
        int from = axis ? start(f, s, lead, icon == null ? -1 : MenuArt.ink(set + icon)) : x + (w - lead - f.width(s) + 1) / 2;
        if (icon != null) mid(icon, from + (lead - 3) / 2, cy);
        label(from + lead, cy - (f == SMALL ? 2 : 3), s, f, rgb);
        if (tip != null) hit(x, y, w, h, click, tip);
    }

    /** „Seite 2 / 5“ mit Pfeilen links und rechts (nur, wo es weitergeht). */
    public void pager(int mid, int y, int h, int page, int pages, IntFunction<Consumer<Player>> go) {
        if (pages <= 1) return;
        center(mid, y + h / 2 - 3, "Seite " + (page + 1) + " / " + pages, REGULAR, 68, SOFT);
        for (int a : new int[]{-1, 1}) {
            if (page + a < 0 || page + a >= pages) continue;
            int x = mid + 44 * a - 10;
            sprite("btn_20_16_dark", x, y + h / 2 - 8);
            mid(a < 0 ? own("control_prev", "links") : own("control_next", "rechts"), x + 10, y + h / 2);
            hit(x, y, 20, h, go.apply(page + a), a < 0 ? "Vorherige Seite" : "Nächste Seite");
        }
    }

    /** Großer Hinweis, wenn es nichts zu zeigen gibt. */
    public void empty(String icon, String title, String message) {
        row(342, 150, 9, 88);
        pic(icon, 45, 180, 136);
        center(180, 168, title, FEATURE, 310, WHITE);
        center(180, 190, message, REGULAR, 320, SOFT);
    }

    /** Balken mit Zähler daneben, zusammen mittig auf der Achse. */
    public void bannerMeter(int y, long value, long goal) {
        String s = ell(num(value) + " / " + num(goal), 62);
        Aurora.Face f = fitted(s, STRONG, 62);
        int x = start(f, s, 114, 0);
        meter(x, y, 108, (double) value / Math.max(1, goal), false, false);
        label(x + 114, y + (f == SMALL ? 1 : 0), s, f, WHITE);
    }

    /** Belohnung einer Quest (Coins und Tokens) mittig auf der Achse. */
    public void bannerReward(int y, long coins, long tokens) {
        String cash = ell(num(coins) + " $", 71), tok = tokens > 0 ? ell(tr("+" + tokens + (tokens == 1 ? " Token" : " Tokens")), 65) : "";
        Aurora.Face cf = fitted(cash, COMPACT, 71), tf = fitted(tok, COMPACT, 65);
        int at = 13 + cf.width(cash) + 10, ink = MenuArt.ink(set + "gold10");
        int x = tokens > 0 ? start(tf, tok, at + 12, ink) : start(cf, cash, 13, ink);
        mid("gold10", x + 5, y + 3);
        label(x + 13, y + (cf == SMALL ? 1 : 0), cash, cf, GOLD);
        if (tokens <= 0) return;
        mid("token10", x + at + 5, y + 3);
        label(x + at + 12, y + (tf == SMALL ? 1 : 0), tok, tf, AQUA);
    }
}
