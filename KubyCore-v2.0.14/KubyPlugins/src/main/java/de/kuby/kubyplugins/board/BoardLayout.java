package de.kuby.kubyplugins.board;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.TabArt;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;

/**
 * Aufbau der Ranglisten-Tafeln in der Welt (Luca 23.12.2026: „Kannst du noch solche Leaderboards erstellen“): Maße, Farben
 * und Texte ohne Server-Zustand. {@link BoardService} macht daraus Text-Anzeigen, die Vorschau ein Bild.
 *
 * <p>Einheit ist der Schriftpixel (0,025 Blöcke mal Größe der Tafel), Ursprung links oben. Alle Zeilen einer Tabelle stehen in
 * einer einzigen Anzeige; die Spalten entstehen aus normalen (4 px) und fetten Leerzeichen (5 px), das klappt auch ohne
 * Grafik-Pack.
 */
public final class BoardLayout {

    private BoardLayout() {
    }

    /** Breite, Zeilenabstand der Schrift, Zeilen je Seite. */
    public static final int W = 266, PITCH = 10, ROWS = 10;
    /** Oberkante der ersten Zeile. */
    static final int LIST_Y = 50;
    /** Knöpfe: Oberkante, Höhe, Breite, Abstand vom Rand. */
    static final int BTN_Y = 155, BTN_H = 17, BTN_W = 74, BTN_X = 12;
    /** Linker Rand der Tabelle (6), rechte Kante der Nummer, Rang, Name, rechte Kante des Werts. */
    private static final int X0 = 6, NUM_R = 30, RANK_X = 35, NAME_X = 89, VALUE_R = 256;

    private static final Key TITLE = Key.key("kuby", "title"), TAB = Key.key("kubytab", "ui"), SB = Key.key("kubyplugins", "sb");
    /** Pokal aus Lucas Scoreboard-Symbolen (8 px breit). */
    private static final String TROPHY = "\uE013";
    private static final TextColor WHITE = TextColor.color(0xF4F4F4), GRAY = TextColor.color(0xA9A6B8), DIM = TextColor.color(0x6E6A80),
            GOLD = TextColor.color(0xF8D35A), SILVER = TextColor.color(0xD8DDE6), BRONZE = TextColor.color(0xE0985A),
            MEMBER = TextColor.color(0xDCE4EF);

    public enum Kind {
        SPIELZEIT("spielzeit", "Spielzeit", 0xF2C84A, 0xFFE58A, 0x1B150A, 100),
        TROPHAEEN("trophaeen", "Trophäen", 0xA98BFF, 0xC9B8FF, 0x140E22, 10),
        TEAMS("teams", "Teams", 0x5ED98C, 0x9CF0BA, 0x0A1912, 100);

        public final String id, label;
        /** Rahmen und Titel, Werte, Fläche; Plätze im Standard. */
        final int accent, soft, panel;
        public final int places;

        Kind(String id, String label, int accent, int soft, int panel, int places) {
            this.id = id;
            this.label = label;
            this.accent = accent;
            this.soft = soft;
            this.panel = panel;
            this.places = places;
        }

        public static Kind of(String s) {
            for (Kind k : values()) if (k.id.equalsIgnoreCase(s) || k.label.equalsIgnoreCase(s)) return k;
            return null;
        }
    }

    /** Farbfläche; z in Ebenen vor der Tafel. */
    public record Box(double x, double y, double w, double h, int argb, int z) {}

    /** Text: linke obere Ecke, Maßstab, Breite der längsten Zeile und Zeilenzahl (bestimmen die Lage der Anzeige). */
    public record Txt(double x, double y, double scale, int width, int lines, Component text) {}

    /** Zeile der Liste; rank = Gruppe für das Badge, members nur bei Teams. */
    public record Line(int place, String name, String rank, long value, int members) {}

    /**
     * Eigener Platz: place 0 = noch nicht in der Liste, line null = kein Team bzw. noch kein Wert; gap = was bis target fehlt
     * (target 0 = schon Erster).
     */
    public record Own(Line line, long gap, int target) {}

    // =================================================================================================================
    // Flächen
    // =================================================================================================================

    static int listEnd() {
        return LIST_Y + ROWS * PITCH;
    }

    /** Höhe; Tafeln mit nur einer Seite haben keine Knopfreihe. */
    public static int height(boolean paged) {
        return ownTop(paged) + 46;
    }

    private static int ownTop(boolean paged) {
        return paged ? BTN_Y + BTN_H + 7 : listEnd() + 5;
    }

    /** Alles, was für jeden gleich ist: Fläche, Medaillen-Zeilen, Rahmen, Ecken, Trennlinie, Knöpfe. */
    public static List<Box> boxes(Kind k, boolean paged) {
        List<Box> out = new ArrayList<>();
        int h = height(paged), a = 0xFF000000 | k.accent, in = 5;
        int bg = 0xD2000000 | k.panel;
        // Flächen liegen nebeneinander, nie übereinander: durchscheinende Anzeigen hintereinander zeichnet der Client in
        // beliebiger Reihenfolge, dann hätte die hintere Löcher
        double iw = W - 2 * in, r = LIST_Y - 1.5;
        out.add(new Box(in, in, iw, r - in, bg, 0));
        int[] medal = {0xD2574618, 0xD2434852, 0xD24E3220};
        for (int i = 0; i < 3; i++) out.add(new Box(in, r + i * PITCH, iw, PITCH, medal[i], 0));
        out.add(new Box(in, r + 3 * PITCH, iw, h - in - r - 3 * PITCH, bg, 0));
        // doppelter Rahmen mit Luft dazwischen
        frame(out, 0, 0, W, h, 2, a, 1);
        frame(out, in - 1, in - 1, W - 2 * in + 2, h - 2 * in + 2, 1, 0xFF000000 | shade(k.accent, 0.55), 1);
        // Nieten an den Ecken
        for (int c = 0; c < 4; c++) {
            double x = c % 2 == 0 ? -2 : W - 6, y = c < 2 ? -2 : h - 6;
            out.add(new Box(x, y, 8, 8, a, 2));
            out.add(new Box(x + 2, y + 2, 4, 4, 0xFF000000 | shade(k.accent, 0.4), 3));
        }
        out.add(new Box(14, ownTop(paged), W - 28, 1, 0xFF000000 | shade(k.accent, 0.55), 1));
        out.add(new Box(bar(1).x(), bar(1).y(), bar(1).w(), bar(1).h(), 0xFF000000 | shade(k.accent, 0.3), 1));
        if (paged) {
            for (int s = 0; s < 2; s++) {
                Box b = button(s == 1);
                out.add(new Box(b.x(), b.y(), b.w(), b.h(), a, 1));
                out.add(new Box(b.x() + 1, b.y() + 1, b.w() - 2, b.h() - 2, 0xFF000000 | shade(k.accent, 0.16), 2));
            }
        }
        return out;
    }

    private static void frame(List<Box> out, double x, double y, double w, double h, double t, int argb, int z) {
        out.add(new Box(x, y, w, t, argb, z));
        out.add(new Box(x, y + h - t, w, t, argb, z));
        out.add(new Box(x, y + t, t, h - 2 * t, argb, z));
        out.add(new Box(x + w - t, y + t, t, h - 2 * t, argb, z));
    }

    /** Balken unter dem Titel: läuft bis zur nächsten Aktualisierung voll. */
    public static Box bar(double part) {
        double w = 72;
        return new Box((W - w) / 2, 42, Math.max(0.5, w * Math.max(0, Math.min(1, part))), 2, 0, 2);
    }

    /** Fläche eines Knopfs (für Bild und Klick). */
    public static Box button(boolean next) {
        return new Box(next ? W - BTN_X - BTN_W : BTN_X, BTN_Y, BTN_W, BTN_H, 0, 0);
    }

    /** Heller Knopf, solange man darauf schaut. */
    public static Box hover(Kind k, boolean next) {
        Box b = button(next);
        return new Box(b.x() + 1, b.y() + 1, b.w() - 2, b.h() - 2, 0xFF000000 | shade(k.accent, 0.42), 3);
    }

    /** Knopf unter dem Punkt (Tafel-Pixel): -1 Zurück, 1 Weiter, 0 keiner. */
    public static int hit(double x, double y) {
        for (int s = 0; s < 2; s++) {
            Box b = button(s == 1);
            if (x >= b.x() - 1 && x <= b.x() + b.w() + 1 && y >= b.y() - 1 && y <= b.y() + b.h() + 1) return s == 1 ? 1 : -1;
        }
        return 0;
    }

    static int shade(int rgb, double f) {
        int r = (int) Math.round((rgb >> 16 & 255) * f), g = (int) Math.round((rgb >> 8 & 255) * f), b = (int) Math.round((rgb & 255) * f);
        return r << 16 | g << 8 | b;
    }

    // =================================================================================================================
    // Texte
    // =================================================================================================================

    /** Titel und Untertitel. */
    public static List<Txt> head(Kind k, int places, boolean en, boolean gfx) {
        String a = "TOP " + places + " ", b = switch (k) {
            case SPIELZEIT -> en ? "PLAYTIME" : "SPIELZEIT";
            case TROPHAEEN -> en ? "TROPHIES" : "TROPHÄEN";
            case TEAMS -> "TEAMS";
        };
        String sub = switch (k) {
            case SPIELZEIT -> en ? "Who has been around the longest" : "Wer am längsten dabei ist";
            case TROPHAEEN -> en ? "The best fighters in the SMP" : "Die besten Kämpfer im SMP";
            case TEAMS -> en ? "The strongest SMP teams by trophies" : "Die stärksten SMP-Teams nach Trophäen";
        };
        List<Txt> out = new ArrayList<>();
        TextColor acc = TextColor.color(k.accent);
        if (gfx) {
            // große Titelschrift aus dem Pack: Großbuchstaben 17 hoch, 3 über der Zeilenoberkante
            int w = title(a) + title(b);
            double s = Math.min(0.75, 200.0 / w);
            Component c = Component.text().append(glyphs(a, WHITE)).append(glyphs(b, acc)).build();
            out.add(new Txt((W - w * s) / 2, 11 + 3 * s, s, w, 1, c));
        } else {
            int w = Canvas.width(Canvas.lit(a + b), true);
            double s = 1.6;
            Component c = Component.text().append(Component.text(a, WHITE, TextDecoration.BOLD))
                    .append(Component.text(b, acc, TextDecoration.BOLD)).build();
            out.add(new Txt((W - w * s) / 2, 13, s, w, 1, c));
        }
        int w = width(sub, false);
        out.add(new Txt((W - w) / 2.0, 30, 1, w, 1, Component.text(sub, GRAY)));
        return out;
    }

    private static int title(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += Canvas.titleWidth(String.valueOf(c));
        return w;
    }

    private static Component glyphs(String s, TextColor color) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) sb.append(Canvas.titleChars(String.valueOf(c), false));
        return Component.text(sb.toString(), color).font(TITLE);
    }

    /** Eine Seite: zehn Zeilen, bei mehreren Seiten darunter die Beschriftung der Knöpfe. */
    public static Txt page(Kind k, List<Line> lines, int page, int pages, boolean paged, boolean en, boolean gfx) {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < ROWS; i++) {
            Row r = new Row();
            if (i < lines.size()) line(r, k, lines.get(i), en, gfx);
            else if (page == 0 && i < 3) {
                // freie Medaillen-Plätze
                r.at(NUM_R - 8).text((i + 1) + ".", i == 0 ? GOLD : i == 1 ? SILVER : BRONZE, false);
                r.at(RANK_X).text("—", DIM, false);
            } else if (i == 4 && lines.isEmpty()) r.center(empty(k, en), GRAY, false);
            rows.add(r);
        }
        if (paged) {
            rows.add(new Row());
            Row r = new Row();
            TextColor on = TextColor.color(k.soft);
            Box l = button(false), n = button(true);
            r.centerAt(l.x() + l.w() / 2, en ? "< BACK" : "< ZURÜCK", page > 0 ? on : DIM, false);
            r.centerAt(W / 2.0, (en ? "Page " : "Seite ") + (page + 1) + " / " + pages, WHITE, false);
            r.centerAt(n.x() + n.w() / 2, en ? "NEXT >" : "WEITER >", page + 1 < pages ? on : DIM, false);
            rows.add(r);
        }
        return table(rows, LIST_Y);
    }

    static String empty(Kind k, boolean en) {
        return switch (k) {
            case SPIELZEIT, TROPHAEEN -> en ? "Nobody here yet. First place is free!" : "Noch niemand hier. Platz 1 ist frei!";
            case TEAMS -> en ? "No teams yet. /team shows you how." : "Noch keine Teams. /team zeigt dir, wie es geht.";
        };
    }

    /** Unterer Teil für einen Spieler: Überschrift, eigene Zeile, was noch fehlt. */
    public static Txt own(Kind k, Own o, boolean paged, boolean en, boolean gfx) {
        List<Row> rows = new ArrayList<>();
        Row head = new Row();
        head.center(k == Kind.TEAMS ? (en ? "YOUR TEAM" : "DEIN TEAM") : (en ? "YOUR PLACE" : "DEIN PLATZ"), TextColor.color(k.accent), true);
        rows.add(head);
        Row r = new Row(), hint = new Row();
        if (o.line() == null) {
            if (k == Kind.TEAMS) {
                r.center(en ? "No team" : "Kein Team", GRAY, false);
                hint.centerParts(List.of("/team", en ? " shows you how it works." : " zeigt dir, wie es geht."), List.of(GOLD, GRAY));
            } else {
                r.center(en ? "Not ranked yet" : "Noch kein Platz", GRAY, false);
                hint.center(en ? "Just play, then you will show up here." : "Einfach spielen, dann stehst du bald hier.", GRAY, false);
            }
        } else {
            // eigene Zeile in der Mitte statt in den Spalten der Liste (Luca 24.12.2026): erst messen, dann schreiben
            Row probe = new Row();
            ownLine(probe, k, o.line(), en, gfx);
            r.at((W - (probe.x - X0)) / 2.0);
            ownLine(r, k, o.line(), en, gfx);
            if (o.target() == 0) {
                hint.center(en ? "First place! Nobody is ahead of you." : "Platz 1! Niemand ist vor dir.", GOLD, false);
            } else {
                String gap = k == Kind.SPIELZEIT ? time(o.gap(), en) : Msg.coins(o.gap()) + (gfx ? "" : en ? " trophies" : " Trophäen");
                String pre = en ? "" : "Noch ", post = (en ? "to place " : "bis Platz ");
                int w = width(pre, false) + width(gap, false) + (k != Kind.SPIELZEIT && gfx ? 13 : 0) + 4
                        + width(post + o.target(), false);
                hint.at((W - w) / 2.0).text(pre, GRAY, false).text(gap, GOLD, false);
                if (k != Kind.SPIELZEIT && gfx) hint.text(" ", GRAY, false).trophy();
                hint.text(" " + post, GRAY, false).text(String.valueOf(o.target()), WHITE, false);
            }
        }
        rows.add(r);
        rows.add(hint);
        return table(rows, ownTop(paged) + 7);
    }

    private static TextColor medal(Line l) {
        return l.place() == 1 ? GOLD : l.place() == 2 ? SILVER : l.place() == 3 ? BRONZE : GRAY;
    }

    private static String members(Line l, boolean en) {
        return l.members() + (en ? (l.members() == 1 ? " member" : " members") : (l.members() == 1 ? " Mitglied" : " Mitglieder"));
    }

    private static void badge(Row r, TabArt.Badge b, boolean gfx) {
        if (gfx) r.glyph(TAB, b.glyph(), badgeWidth(b.id()));
        else r.text(b.word(), b.id().equals("mitglied") ? GRAY : TextColor.color(b.nameColor()), false);
    }

    /** Eigene Zeile ohne Spalten, dicht hintereinander: Platz, Rang, Name, Wert. */
    private static void ownLine(Row r, Kind k, Line l, boolean en, boolean gfx) {
        String value = k == Kind.SPIELZEIT ? time(l.value(), en) : Msg.coins(l.value()), m = members(l, en);
        boolean cup = k != Kind.SPIELZEIT && gfx;
        int start = r.x, rest = 12 + width(value, false) + (cup ? 13 : 0) + (k == Kind.TEAMS ? 8 + width(m, false) : 0);
        r.text(Msg.coins(l.place()) + ".", medal(l), false);
        r.at(r.x + 8);
        TextColor name = l.place() <= 3 ? medal(l) : WHITE;
        if (k != Kind.TEAMS) {
            TabArt.Badge b = TabArt.badge(l.rank());
            badge(r, b, gfx);
            r.at(r.x + 4);
            name = b.id().equals("mitglied") ? MEMBER : TextColor.color(b.nameColor());
        }
        r.text(fit(l.name(), VALUE_R - X0 - (r.x - start) - rest), name, false);
        if (k == Kind.TEAMS) r.at(r.x + 8).text(m, GRAY, false);
        r.at(r.x + 12).text(value, TextColor.color(k.soft), false);
        if (cup) r.text(" ", GRAY, false).trophy();
    }

    private static void line(Row r, Kind k, Line l, boolean en, boolean gfx) {
        TextColor num = medal(l);
        String n = Msg.coins(l.place()) + ".";
        r.at(NUM_R - width(n, false)).text(n, num, false);
        String value = k == Kind.SPIELZEIT ? time(l.value(), en) : Msg.coins(l.value());
        boolean cup = k != Kind.SPIELZEIT && gfx;
        int vx = VALUE_R - width(value, false) - (cup ? 13 : 0);
        if (k == Kind.TEAMS) {
            String m = members(l, en);
            int mw = width(m, false);
            r.at(RANK_X).text(fit(l.name(), vx - 12 - mw - 8 - r.x), l.place() <= 3 ? num : WHITE, false);
            r.at(r.x + 8).text(m, GRAY, false);
        } else {
            TabArt.Badge b = TabArt.badge(l.rank());
            badge(r.at(RANK_X), b, gfx);
            r.at(Math.max(NAME_X, r.x + 4)).text(fit(l.name(), vx - 4 - r.x), b.id().equals("mitglied") ? MEMBER : TextColor.color(b.nameColor()), false);
        }
        r.at(vx).text(value, TextColor.color(k.soft), false);
        if (cup) r.text(" ", GRAY, false).trophy();
    }

    /** Vorschub der Rang-Bilder (Bildbreite + 1), assets/kubytab/textures/tab/ranks. */
    static int badgeWidth(String id) {
        return switch (id) {
            case "owner" -> 32;
            case "admin", "media" -> 29;
            case "moderator" -> 22;
            case "beta" -> 27;
            case "builder" -> 38;
            case "netherit" -> 45;
            case "legend" -> 36;
            case "warrior" -> 39;
            case "diamant" -> 40;
            case "ultimate" -> 46;
            case "platin" -> 34;
            case "vip" -> 19;
            default -> 42;   // mitglied, smaragd, supporter
        };
    }

    /** „5 Std 50 Min“, ab 1.000 Stunden ohne Minuten. */
    static String time(long minutes, boolean en) {
        long h = minutes / 60, m = minutes % 60;
        String std = en ? " h" : " Std", min = en ? " min" : " Min";
        if (h == 0) return m + min;
        if (h >= 1000 || m == 0) return Msg.coins(h) + std;
        return h + std + " " + m + min;
    }

    static int width(String s, boolean bold) {
        return Canvas.width(Canvas.lit(s), bold);
    }

    static String fit(String s, int max) {
        return Canvas.unlit(Canvas.fit(Canvas.lit(s), false, max));
    }

    /** Text für Bedrock: eine einzelne schwebende Schrift ohne Spalten (Geyser zeigt sie wie ein Namensschild). */
    public static Component bedrock(Kind k, int places, List<Line> lines, int page, int pages, Own o, boolean en) {
        TextComponent.Builder b = Component.text();
        b.append(Component.text("TOP " + places + " ", WHITE, TextDecoration.BOLD)).append(Component.text(switch (k) {
            case SPIELZEIT -> en ? "PLAYTIME" : "SPIELZEIT";
            case TROPHAEEN -> en ? "TROPHIES" : "TROPHÄEN";
            case TEAMS -> "TEAMS";
        }, TextColor.color(k.accent), TextDecoration.BOLD));
        if (lines.isEmpty()) b.append(Component.newline()).append(Component.text(empty(k, en), GRAY));
        for (Line l : lines) b.append(Component.newline()).append(plain(k, l, en));
        if (pages > 1) b.append(Component.newline()).append(Component.text((en ? "Page " : "Seite ") + (page + 1) + " / " + pages
                + (en ? " · tap for more" : " · Antippen: weiter"), GRAY));
        b.append(Component.newline()).append(Component.newline());
        if (o.line() == null) b.append(Component.text(k == Kind.TEAMS ? (en ? "No team · /team" : "Kein Team · /team")
                : (en ? "You are not ranked yet" : "Du hast noch keinen Platz"), GRAY));
        else b.append(Component.text(en ? "You: " : "Du: ", GRAY)).append(plain(k, o.line(), en));
        return b.build();
    }

    private static Component plain(Kind k, Line l, boolean en) {
        TextColor num = l.place() == 1 ? GOLD : l.place() == 2 ? SILVER : l.place() == 3 ? BRONZE : GRAY;
        TextColor name = k == Kind.TEAMS ? WHITE : TextColor.color(TabArt.badge(l.rank()).nameColor());
        String v = k == Kind.SPIELZEIT ? time(l.value(), en) : Msg.coins(l.value());
        return Component.text().append(Component.text(Msg.coins(l.place()) + ". ", num)).append(Component.text(l.name(), name))
                .append(Component.text(" · ", DIM)).append(Component.text(v, TextColor.color(k.soft))).build();
    }

    // =================================================================================================================
    // Zeilen aus Leerzeichen und Text
    // =================================================================================================================

    private static Txt table(List<Row> rows, double y) {
        TextComponent.Builder b = Component.text();
        int w = 0;
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) b.append(Component.newline());
            b.append(rows.get(i).c.build());
            w = Math.max(w, rows.get(i).x - X0);
        }
        return new Txt(X0, y, 1, w, rows.size(), b.build());
    }

    /** Eine Zeile; x = Stelle auf der Tafel, an der weitergeschrieben wird. */
    static final class Row {
        final TextComponent.Builder c = Component.text();
        int x = X0;

        /** Bis zur Stelle mit Leerzeichen auffüllen (auf 1 px genau, kleine Lücken wie 6 oder 7 px etwas kürzer). */
        Row at(double to) {
            int[] s = spaces((int) Math.round(to) - x);
            if (s[0] > 0) c.append(Component.text(" ".repeat(s[0])).decoration(TextDecoration.BOLD, false));
            if (s[1] > 0) c.append(Component.text(" ".repeat(s[1])).decoration(TextDecoration.BOLD, true));
            x += 4 * s[0] + 5 * s[1];
            return this;
        }

        Row text(String s, TextColor color, boolean bold) {
            c.append(Component.text(s, color).decoration(TextDecoration.BOLD, bold));
            x += width(s, bold);
            return this;
        }

        Row glyph(Key font, String ch, int adv) {
            c.append(Component.text(ch, NamedTextColor.WHITE).font(font).decoration(TextDecoration.BOLD, false).shadowColor(ShadowColor.none()));
            x += adv;
            return this;
        }

        Row trophy() {
            return glyph(SB, TROPHY, 9);
        }

        Row center(String s, TextColor color, boolean bold) {
            return centerAt(W / 2.0, s, color, bold);
        }

        Row centerAt(double mid, String s, TextColor color, boolean bold) {
            return at(mid - width(s, bold) / 2.0).text(s, color, bold);
        }

        void centerParts(List<String> parts, List<TextColor> colors) {
            int w = 0;
            for (String s : parts) w += width(s, false);
            at((W - w) / 2.0);
            for (int i = 0; i < parts.size(); i++) text(parts.get(i), colors.get(i), false);
        }
    }

    /** Normale (4 px) und fette (5 px) Leerzeichen für höchstens px Pixel. */
    static int[] spaces(int px) {
        for (int n = px; n > 0; n--) {
            for (int bold = 0; bold < 4 && bold * 5 <= n; bold++) {
                if ((n - bold * 5) % 4 == 0) return new int[]{(n - bold * 5) / 4, bold};
            }
        }
        return new int[]{0, 0};
    }
}
