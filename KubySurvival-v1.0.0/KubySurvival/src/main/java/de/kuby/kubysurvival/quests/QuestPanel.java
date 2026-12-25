package de.kuby.kubysurvival.quests;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.Ui2;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.Ui2.*;

/**
 * Quests im SMP in der UI 2.0, Archiv „Kuby-Battlepass-Schatzkammer“ (ChatGPT, 23.12.2026): Übersicht, Listen, Teamquest
 * (Gildenhaus), Serie, Rangliste, Abholbox und Hilfe auf 360 × 288. Nur Zeichnen; Daten und Klicks kommen aus
 * {@link QuestSmp}. Survival und Skyblock behalten {@link QuestScreen}. Anordnung nach tools/assets/ui2/pass/Layout.java.
 */
final class QuestPanel {
    private QuestPanel() {}

    /** Kopf: Quest-Rang, nächster Rang (null = höchster), Tokens, Tokens für den nächsten Rang, Fortschritt dahin, Serie. */
    record Head(String rank, String next, long tokens, long target, double progress, int streak) {}

    /** Verfolgte Quest: Zeile darüber („Hauptquest · 5 / 14“), Name, Aufgabe, Stand, Belohnung. */
    record Tracked(String area, String name, String task, long value, long goal, long coins, long tokens) {}

    /** Kachel der Übersicht und Reiter der Listen: Bild, Name, Stand, Zusatz (Unterzeile und Tooltip), Ausrufezeichen. */
    record Tile(String icon, String name, String note, String detail, int tint, boolean alert, Consumer<Player> click) {}

    enum State { OPEN, TRACKED, READY, DONE, LOCKED }

    /** Bild einer Quest: Symbol des Archivs, sonst das Item. */
    record Pic(String name, Material item) {
        static Pic of(String name) {
            return new Pic(name, null);
        }
    }

    record Card(String name, String text, Pic icon, long value, long goal, long coins, long tokens, State state, Consumer<Player> click) {}

    /** Karten dieser Seite; per 2 = hohe Karten; bonus: Leiste unter den Karten (null = keine); empty: Text ohne Karten. */
    record ListView(Head head, List<Tile> tabs, int selected, List<Card> cards, int per, int page, int pages, String bonus, String empty,
                    String teamLine) {}

    record Stage(int days, long tokens, String tip) {}

    record Score(String name, long tokens) {}

    record Info(String icon, String title, String text) {}

    private static final int FIRE = 0xffac60, BRONZE = 0xffab7a;
    static final String[] HELP = {"Start", "Arten", "Lohn", "Rang"};

    private static Ui2 page(Head h, String sub) {
        return page(h, sub, null);
    }

    /** banner: „tal“, „gilde“ oder null. */
    private static Ui2 page(Head h, String sub, String banner) {
        Ui2 u = new Ui2("Quests");
        u.questBanner(banner);
        u.header("quests", "q", sub, GOLD);
        u.mid("fire15", 238, 17);
        u.wallet(13, h.streak() + (h.streak() == 1 ? " Tag" : " Tage"), FIRE);
        u.mid("token15", 238, 36);
        u.wallet(32, num(h.tokens()) + (h.tokens() == 1 ? " Token" : " Tokens"), AQUA);
        return u;
    }

    private static void back(Ui2 u, Consumer<Player> click) {
        u.button(13, 252, 105, 27, "dark", "ui_zurueck", "Quests", CREAM, click, "Zurück zur Questübersicht");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Übersicht
    // ---------------------------------------------------------------------------------------------------------------

    /** tiles: genau acht Kacheln. */
    static Canvas overview(Head h, Tracked t, List<Tile> tiles, Consumer<Player> box, Consumer<Player> streak, Consumer<Player> help) {
        Ui2 u = page(h, "Rang " + Ui2.tr(h.rank()) + " · SMP", "tal");
        if (t != null) {
            u.banner(61, t.area(), LABEL, 158, GOLD);
            u.banner(73, t.name(), FEATURE, 160, WHITE);
            u.banner(87, t.task(), REGULAR, 155, CREAM);
            u.bannerMeter(99, t.value(), t.goal());
            u.bannerReward(109, t.coins(), t.tokens());
        } else {
            u.banner(69, h.rank(), FEATURE, 160, WHITE);
            u.banner(85, h.next() == null ? "Höchster Rang" : num(h.target() - h.tokens()) + " Tokens bis " + Ui2.tr(h.next()), REGULAR, 163, AQUA);
            u.meter(AXIS - 60, 100, 120, h.progress(), false, false);
        }
        for (int i = 0; i < tiles.size(); i++) {
            Tile a = tiles.get(i);
            int x = 10 + i % 4 * 86, y = 125 + i / 4 * 60, mid = x + 41;
            u.row(82, 56, x, y);
            u.mid(a.icon() + "30", mid, y + 17);
            u.center(mid, y + 33, a.name(), STRONG, 77, CREAM);
            u.center(mid, y + 44, a.note(), COMPACT, 77, a.tint());
            if (a.alert()) u.mid("hinweis", x + 75, y + 7);
            u.hit(x, i < 4 ? 126 : 180, 82, i < 4 ? 54 : 63, a.click(), Ui2.tr(a.name()) + " · " + Ui2.tr(a.detail()));
        }
        u.button(12, 252, 111, 27, "dark", "chest18", "Abholbox", CREAM, box, "Abholbox öffnen");
        u.button(125, 252, 111, 27, "dark", "fire18", "Serie", CREAM, streak, "Deine tägliche Serie");
        u.button(238, 252, 111, 27, "dark", "help18", "Hilfe", CREAM, help, "Hilfe öffnen");
        return u.canvas();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Listen
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas list(ListView v, IntFunction<Consumer<Player>> go, Consumer<Player> back) {
        Tile a = v.tabs().get(v.selected());
        boolean team = a.icon().equals("team");
        Ui2 u = page(v.head(), Ui2.tr(a.name()) + " · " + Ui2.tr(a.detail()), team ? "gilde" : null);
        for (int i = 0; i < 6; i++) {
            Tile t = v.tabs().get(i);
            int x = 10 + i * 57;
            boolean on = i == v.selected();
            u.sprite("btn_55_23_" + (on ? "gold" : "dark"), x, 56);
            u.center(x + 28, 64, t.name(), LABEL, 49, on ? GOLD : SOFT);
            if (!on) u.hit(x, 54, 55, 27, t.click(), Ui2.tr(t.name()) + " · " + Ui2.tr(t.note()));
        }
        if (team) {
            u.mid("team30", AXIS, 103);
            u.banner(120, "Teamquest", FEATURE, 168, WHITE);
            u.banner(135, v.teamLine(), COMPACT, 164, CREAM);
        }
        if (v.cards().isEmpty()) {
            if (team) {
                u.row(342, 70, BANNER_X, 158);
                u.banner(190, v.empty(), REGULAR, 316, SOFT);
            } else {
                u.empty(a.icon(), a.name(), v.empty());
            }
            back(u, back);
            return u.canvas();
        }
        boolean high = v.per() == 2 || team;
        int gap = v.per() == 2 ? 72 : 45;
        for (int i = 0; i < v.cards().size(); i++) card(u, v.cards().get(i), 82 + (team ? 72 : 0) + i * gap, high);
        if (v.bonus() != null) {
            u.row(342, 24, 9, 219);
            u.mid("chest18", 31, 231);
            u.center(187, 228, v.bonus(), LABEL, 293, GOLD);
        }
        back(u, back);
        u.pager(AXIS, 252, 27, v.page(), v.pages(), go);
        u.right(341, 262, 100, a.note(), STRONG, a.tint());
        return u.canvas();
    }

    private static void card(Ui2 u, Card t, int y, boolean high) {
        int h = high ? 62 : 42, cy = y + h / 2;
        u.row(342, h, 9, y);
        if (!u.pic(t.icon().name(), high ? 39 : 30, 35, cy) && t.icon().item() != null) u.canvas().item(19, cy - 16, t.icon().item(), true, KitData.Icon.BUNDLE);
        boolean done = t.state() == State.DONE, locked = t.state() == State.LOCKED, ready = t.state() == State.READY, tracked = t.state() == State.TRACKED;
        int accent = locked ? DIM : done ? GREEN : ready ? GOLD : tracked ? AQUA : CREAM;
        u.left(59, cy - (high ? 22 : 15), 144, t.name(), STRONG, accent);
        u.left(59, cy - (high ? 6 : 4), 148, t.text(), REGULAR, locked ? DIM : SOFT);
        int by = cy + (high ? 12 : 8);
        if (locked) {
            u.left(59, by - 1, 143, "Erst die vorige Quest abholen", SMALL, DIM);
        } else {
            u.meter(59, by, 96, (double) t.value() / Math.max(1, t.goal()), done, false);
            u.right(202, by - 1, 45, Ui2.count(t.value(), t.goal(), 45), COMPACT, accent);
        }
        int up = t.tokens() > 0 ? 7 : 0;
        u.mid("gold12", 217, cy - up);
        u.left(226, cy - 3 - up, 42, num(t.coins()) + " $", LABEL, GOLD);
        if (t.tokens() > 0) {
            u.mid("token12", 217, cy + 7);
            u.left(226, cy + 4, 42, "+" + num(t.tokens()), LABEL, AQUA);
        }
        // gekürzter Name oder Text: ganz im Tooltip über der linken Hälfte
        if (!Ui2.fits(t.name(), 144) || !Ui2.fits(t.text(), 148)) {
            int top = (y + 8) / 9 * 9;
            u.hit(9, top, 200, (y + h - top) / 9 * 9, null, Ui2.tr(t.name()) + ": " + Ui2.tr(t.text()));
        }
        if (locked || done) {
            u.mid(done ? "check15" : "ui_schloss", 305, cy - 4);
            u.center(305, cy + 5, done ? "Abgeholt" : "Gesperrt", COMPACT, 64, accent);
            return;
        }
        String mode = ready ? "Abholen" : tracked ? "Verfolgt" : "Verfolgen";
        u.button(270, (y + (high ? 17 : 8)) / 9 * 9, 72, 27, ready ? "gold" : tracked ? "blue" : "dark", null, mode, ready ? GOLD : tracked ? AQUA : WHITE, t.click(),
                Ui2.tr(mode) + " · " + Ui2.tr(t.name()));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Serie, Rangliste, Abholbox, Hilfe
    // ---------------------------------------------------------------------------------------------------------------

    /** Höchstens sechs Stufen. */
    static Canvas streak(Head h, int best, List<Stage> stages, Consumer<Player> back) {
        Ui2 u = page(h, "Tägliche Serie", "tal");
        int days = h.streak();
        u.banner(69, days + (days == 1 ? " Tag" : " Tage") + " in Folge", FEATURE, 150, WHITE);
        u.banner(86, "Dein Rekord · " + best + (best == 1 ? " Tag" : " Tage"), REGULAR, 158, GOLD);
        u.banner(101, "Erledige jeden Tag eine Quest", COMPACT, 183, CREAM);
        int next = 0;
        for (int i = 0; i < stages.size(); i++) {
            Stage s = stages.get(i);
            int x = 10 + i % 3 * 114, y = 126 + i / 3 * 60, left = s.days() - days;
            boolean done = left <= 0, first = !done && next == 0;
            if (first) next = left;
            u.row(111, 55, x, y);
            u.mid("token30", x + 23, y + 27);
            u.left(x + 43, y + 11, 64, s.days() + (s.days() == 1 ? " Tag" : " Tage"), STRONG, done ? GREEN : first ? GOLD : WHITE);
            u.left(x + 43, y + 24, 64, "+" + num(s.tokens()) + (s.tokens() == 1 ? " Token" : " Tokens"), COMPACT, AQUA);
            u.left(x + 43, y + 37, 64, done ? "Erreicht" : "Noch " + left + (left == 1 ? " Tag" : " Tage"), SMALL, done ? GREEN : DIM);
            if (s.tip() != null) u.hit(x, i < 3 ? 126 : 189, 111, i < 3 ? 54 : 45, null, s.tip());
        }
        back(u, back);
        u.right(341, 262, 206, next > 0 ? "Nächste Stufe in " + next + (next == 1 ? " Tag" : " Tagen") : "Alle Stufen erreicht", LABEL, GOLD);
        return u.canvas();
    }

    static Canvas ranking(Head h, boolean month, List<Score> top, String own, String hint, Consumer<Player> back, Consumer<Player> toMonth, Consumer<Player> toAll) {
        Ui2 u = page(h, "Quest-Rangliste");
        u.button(10, 54, 168, 27, month ? "gold" : "dark", null, "Monat", month ? GOLD : WHITE, toMonth, month ? null : "Monatswertung");
        u.button(182, 54, 168, 27, month ? "dark" : "gold", null, "Gesamt", month ? WHITE : GOLD, toAll, month ? "Gesamtwertung" : null);
        for (int i = 0; i < 10; i++) {
            int x = i < 5 ? 10 : 182, y = 84 + 32 * (i % 5);
            Score s = i < top.size() ? top.get(i) : null;
            u.row(168, 27, x, y);
            u.left(x + 8, y + 10, 18, (i + 1) + ".", STRONG, i == 0 ? GOLD : i == 1 ? SOFT : i == 2 ? BRONZE : DIM);
            u.left(x + 25, y + 10, 88, s == null ? "Noch frei" : Canvas.lit(s.name()), LABEL, CREAM);
            if (s != null) u.right(x + 159, y + 10, 44, num(s.tokens()), STRONG, AQUA);
        }
        back(u, back);
        u.right(341, 262, 210, own, STRONG, GOLD);
        if (hint != null) u.hit(141, 252, 200, 27, null, hint);
        return u.canvas();
    }

    static Canvas box(Head h, int free, Consumer<Player> back) {
        Ui2 u = page(h, "Abholbox");
        u.empty("chest", "Deine Abholbox ist leer", free == 1 ? "Im Inventar ist noch 1 Platz frei." : "Im Inventar sind noch " + free + " Plätze frei.");
        back(u, back);
        return u.canvas();
    }

    static Canvas help(Head h, int page, List<Info> tips, IntFunction<Consumer<Player>> go, Consumer<Player> back) {
        Ui2 u = page(h, "Hilfe · " + Ui2.tr(HELP[page]));
        for (int i = 0; i < 4; i++) {
            boolean on = i == page;
            u.button(9 + i * 86, 54, 84, 27, on ? "gold" : "dark", null, HELP[i], on ? GOLD : WHITE, on ? null : go.apply(i), on ? null : HELP[i]);
        }
        for (int i = 0; i < tips.size(); i++) {
            Info t = tips.get(i);
            int y = 83 + 40 * i;
            u.row(342, 34, 9, y);
            u.pic(t.icon(), 24, 31, y + 17);
            u.left(52, y + 7, 280, t.title(), STRONG, CREAM);
            u.left(52, y + 20, 287, t.text(), REGULAR, SOFT);
            if (!Ui2.fits(t.text(), 287)) u.hit(9, (y + 8) / 9 * 9, 342, 27, null, t.text());
        }
        back(u, back);
        return u.canvas();
    }
}
