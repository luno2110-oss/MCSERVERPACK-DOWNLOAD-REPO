package de.kuby.kubysmp.gui;

import de.kuby.kubyplugins.ui.Aurora.Face;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Ui2;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubysmp.gui.SmpScreens.Duels;
import de.kuby.kubysmp.gui.SmpScreens.Entrant;
import de.kuby.kubysmp.gui.SmpScreens.Fighter;
import de.kuby.kubysmp.gui.SmpScreens.Rung;
import de.kuby.kubysmp.gui.SmpScreens.Tournament;
import de.kuby.kubysmp.gui.SmpScreens.Trophies;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.Ui2.*;

/**
 * Zeichnet Duelle, Turnier und Trophäen (Mein Rang, Belohnungen, Rangliste) in der UI 2.0 (Archiv „Kuby-PvP-V2“ von ChatGPT
 * Astra, 23.12.2026) auf 360 × 288. Maße und Texte nach dem Referenzrenderer tools/assets/ui2/pvp/Layout.java, Daten und
 * Klicks kommen aus {@link SmpScreens}. Die Lichtpartikel laufen im Client.
 */
final class PvpPanel {

    static final int RED = 0xff8588;
    /** Farbe je Liga, von Bronze bis Champion. */
    private static final int[] TONE = {0xffac74, 0xe3edff, 0xffdb58, 0x68ffcf, 0x60e6ff, 0xee93ff};
    private static final String[] TABS = {"Mein Rang", "Belohnungen", "Rangliste"};
    static final int RANK = 0, REWARDS = 1, BOARD = 2;

    private static final boolean LIGHTS = !Boolean.getBoolean("kuby.ui.noParticles");
    private static final boolean SWEEP = Boolean.getBoolean("kuby.ui.rankSweep");

    private PvpPanel() {
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Bausteine
    // ---------------------------------------------------------------------------------------------------------------

    /** Fertiger Text in der Sprache des Spielers, wird nicht noch einmal übersetzt. */
    private static String t(String de, String en) {
        return Canvas.lit(I18n.context() ? en : de);
    }

    /** Übersetztes Wort in einem zusammengesetzten Text. */
    private static String w(String s) {
        return I18n.ctx(s);
    }

    /** Ersatzkopf, je Spieler immer derselbe. */
    static int head(UUID id) {
        return Math.floorMod(id.hashCode(), 16);
    }

    private static Ui2 ui(String title, String art, String english, String sub, long coins, long jewels) {
        return ui(title, art, english, sub, coins, jewels, null);
    }

    /** banner: bewegtes Banner im Rahmen (Ui2#questBanner) oder null. */
    private static Ui2 ui(String title, String art, String english, String sub, long coins, long jewels, String banner) {
        Ui2 u = new Ui2(title, "pvp/");
        if (banner != null) u.questBanner(banner);
        else if (!art.equals("turnier")) u.frame("rahmen_ohne_linie");
        u.header(art, I18n.context() ? english : art, sub, SOFT);
        u.sprite("gold", 229, 11);
        u.wallet(16, Canvas.lit(num(coins)), GOLD);
        u.sprite("juwelen", 232, 30);
        u.wallet(34, Canvas.lit(num(jewels)), GREEN);
        return u;
    }

    /** Taste mit Text; w × h ist die Klickfläche. */
    private static void action(Ui2 u, int x, int y, int h, String kind, String text, Consumer<Player> click, String tip) {
        int bh = h == 18 ? 17 : 22;
        u.sprite("btn_98_" + bh + "_" + kind, x, y + (h - bh) / 2);
        u.center(x + 49, y + h / 2 - 4, text, STRONG, 90, WHITE);
        u.hit(x, y, 98, h, click, tip);
    }

    private static void pager(Ui2 u, Canvas.Paging paging, int page, int size, int per) {
        if (paging != null && paging.goTo() != null) u.pager(AXIS, 252, 27, page, Canvas.pages(size, per), paging.goTo());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Duelle
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas duels(Duels v) {
        Ui2 u = ui("Duelle", "duelle", "DUELS", "Eins gegen eins", v.coins(), v.jewels());
        u.banner("banner_0_", 6, 51, LIGHTS ? "pvp/h3" : null);
        if (v.challenger() == null) {
            u.center(AXIS, 64, "Wähle deinen Gegner", FEATURE, 196, CREAM);
            u.center(AXIS, 81, "Klick für ein Duell ohne Einsatz", REGULAR, 192, WHITE);
        } else {
            u.center(AXIS, 60, t(v.challenger() + " fordert dich heraus!", v.challenger() + " challenges you!"), STRONG, 221, WHITE);
            action(u, 131, 72, 18, "green", "Annehmen", v.accept(), plain(t("Duell gegen " + v.challenger() + " annehmen",
                    "Accept the duel against " + v.challenger())));
        }
        int n = v.players().size(), per = SmpScreens.DUEL_PER, page = v.paging() == null ? 0 : v.paging().page(n, per);
        u.left(11, 104, 121, t("Spieler online · " + num(n), "Players online · " + num(n)), STRONG, AQUA);
        u.right(349, 104, 207, "Mit Einsatz · /duell Spieler Betrag", COMPACT, SOFT);
        for (int i = 0; i < per && page * per + i < n; i++) {
            Fighter f = v.players().get(page * per + i);
            int x = 9 + i % 3 * 115, y = 117 + i / 3 * 27;
            boolean busy = f.busy() || f.challenge() == null;
            u.sprite(busy ? "row_busy" : "row_free", x, y + 1);
            u.mid("kopf" + f.head(), x + 14, y + 13);
            u.left(x + 28, y + 5, 80, Canvas.lit(f.name()), STRONG, busy ? SOFT : WHITE);
            u.left(x + 28, y + 15, 80, busy ? "Im Duell" : "Herausfordern", COMPACT, busy ? RED : GREEN);
            if (!busy) u.hit(x, y, 112, 27, f.challenge(), plain(t(f.name() + " ohne Einsatz herausfordern", "Challenge " + f.name() + " without a bet")));
        }
        if (n == 0) {
            u.mid("duelle", AXIS, 159);
            u.center(AXIS, 189, "Gerade ist niemand sonst online.", STRONG, 307, WHITE);
        }
        pager(u, v.paging(), page, n, per);
        if (n <= per) u.center(AXIS, 261, "Duell ohne Einsatz", REGULAR, 225, SOFT);
        return u.canvas();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Turnier
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas tournament(Tournament v) {
        Ui2 u = ui("Turnier", "turnier", "TOURNAMENT", "K.-o.-Turnier · SMP", v.coins(), v.jewels());
        u.banner("banner_1_", 6, 51, LIGHTS ? "pvp/h4" : null);
        u.center(AXIS, 61, v.state(), FEATURE, 199, v.stateColor());
        u.center(AXIS, 80, t("Siegerpreis · ", "Winner's prize · ") + num(v.reward()) + " $", FEATURE, 200, GOLD);
        u.center(AXIS, 98, t("+" + num(v.trophiesPerWin()) + " Trophäen je Sieg", "+" + num(v.trophiesPerWin()) + " trophies per win"), STRONG, 194, WHITE);
        int n = v.entrants().size(), per = SmpScreens.CUP_PER, page = v.paging() == null ? 0 : v.paging().page(n, per);
        u.left(11, 126, 130, t("Teilnehmer · " + num(n), "Participants · " + num(n)), STRONG, CREAM);
        if (v.registration()) {
            String l = v.joined() ? "Abmelden" : "Jetzt anmelden";
            action(u, 252, 117, 27, v.joined() ? "red" : "green", l, v.toggle(), l);
        }
        if (v.admin() != null) action(u, 150, 117, 27, "violet", "Verwaltung", v.admin(), "Turnier verwalten");
        for (int i = 0; i < per && page * per + i < n; i++) {
            Entrant e = v.entrants().get(page * per + i);
            int x = 9 + i % 3 * 115, y = 145 + i / 3 * 26;
            u.sprite("row_player", x, y);
            u.mid("klein" + e.head(), x + 13, y + 10);
            u.left(x + 26, y + 7, 81, Canvas.lit(e.name()), STRONG, WHITE);
        }
        if (n == 0) {
            u.mid("turnier", AXIS, 185);
            u.center(AXIS, 212, v.registration() ? "Noch niemand angemeldet." : "Aktuell findet kein Turnier statt.", STRONG, 280, SOFT);
        }
        pager(u, v.paging(), page, n, per);
        if (n <= per) u.center(AXIS, 261, "Wer verliert, scheidet aus.", REGULAR, 301, SOFT);
        return u.canvas();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Trophäen
    // ---------------------------------------------------------------------------------------------------------------

    static final int[] RISE_TICKS = {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40,41,42,43,44,45,46,47,48,49,50,51,52,53,54,55,56,57,58,59,60,61,62,63,64,65,66,67,68,69,70,71,72,73,74,75,76,77,78,79,80,81,82,83,84,85,86,87,88,89,90,91,92,93,94,95,96,97,98,99,100,101,102,103,104,105,106,107,108,109};

    /** Display-only count. Never writes trophies or touches the claim list. */
    static Canvas rankFrame(Trophies source, int oldPoints, int oldRank, int target, int tick) {
        boolean arrived = tick >= 65;
        int tier = arrived ? target : oldRank;
        int lo = source.rungs().get(tier).min();
        int hi = tier + 1 == source.rungs().size() ? lo : source.rungs().get(tier+1).min();
        double progress;
        int displayed;
        if (!arrived) {
            double u = Math.max(0, Math.min(1, (tick-3.6)/36.0));
            double f = .32*u + .68*u*u*(3-2*u);
            displayed = oldPoints + (int)Math.floor((hi-oldPoints)*f+1e-5);
        } else {
            double u = Math.max(0, Math.min(1, (tick-68.8)/26.0));
            displayed = lo + (int)Math.round((source.trophies()-lo)*u*u*(3-2*u));
        }
        progress = hi==lo ? 1 : Math.max(0, Math.min(1, (displayed-lo)/(double)(hi-lo)));
        var snapshot = new Trophies(source.coins(),source.jewels(),displayed,progress,source.kills(),source.deaths(),
                source.rungs(),RANK,tier,source.board(),source.go(),source.inspect());
        Canvas result = trophies(snapshot,tier,tick);
        if (tick >= 40 && tick <= 98) result.rankFlash(target,tick);
        return result;
    }

    static Canvas trophies(Trophies v) { return trophies(v, -1, -1); }

    private static Canvas trophies(Trophies v, int visual, int tick) {
        String kills = num(v.kills()), deaths = num(v.deaths());
        Ui2 u = ui("Trophäen", "trophaeen", "TROPHIES", t("Kills " + kills + " · Tode " + deaths, "Kills " + kills + " · Deaths " + deaths),
                v.coins(), v.jewels(), v.tab() == BOARD && LIGHTS ? "podest" : null);
        for (int i = 0; i < 3; i++) {
            int x = 9 + 115 * i;
            boolean on = i == v.tab();
            u.sprite(on ? "btn_tab" : "btn_idle", x, 54);
            u.center(x + 56, 59, TABS[i], STRONG, 102, on ? GOLD : WHITE);
            if (!on) u.hit(x, 54, 112, 18, v.go().apply(i), TABS[i]);
        }
        int own = 0;
        for (int i = 0; i < v.rungs().size(); i++) if (v.rungs().get(i).current()) own = i;
        switch (v.tab()) {
            case REWARDS -> rewards(u, v, own, Math.max(0, Math.min(v.rungs().size() - 1, v.selected())));
            case BOARD -> board(u, v);
            default -> rank(u, v, visual < 0 ? own : visual, tick);
        }
        return u.canvas();
    }

    private static void rank(Ui2 u, Trophies v, int own, int tick) {
        List<Rung> rungs = v.rungs();
        Rung cur = rungs.get(own), next = own + 1 < rungs.size() ? rungs.get(own + 1) : null;
        // Nordlicht, Sterne, Wolken und Fahnen laufen in den oberen drei Reihen, auch während des Rangaufstiegs
        u.layer("halle", 6, 72, LIGHTS ? "pvp/h5" : null, 3);
        u.layer("rang" + own, 115, 72);
        u.center(AXIS, 170, Canvas.lit(w(cur.name()).toUpperCase(Locale.ROOT)), TITLE, 146, TONE[own]);
        u.symbolText(AXIS, 193, "tinyCup", 6, 198, 17, t(num(v.trophies()) + " Trophäen", num(v.trophies()) + " trophies"), FEATURE, 160, WHITE);
        for (int i : new int[]{own - 1, own + 1}) {
            if (i < 0 || i >= rungs.size()) continue;
            int x = i < own ? 85 : 275;
            Rung r = rungs.get(i);
            u.at("nachbar" + i, x - 39, 106, Canvas.Z_ICON);
            u.center(x, 161, r.name(), STRONG, 72, TONE[i]);
            u.center(x, 174, t("ab " + num(r.min()), "from " + num(r.min())), REGULAR, 72, SOFT);
            u.hit(x - 34, 108, 68, 81, v.inspect().apply(i), plain(t("Belohnung für " + r.name() + " ansehen", "View the reward for " + w(r.name()))));
        }
        int shineX = -1;
        boolean win = tick >= 65 && tick < 96;
        if (next != null) {
            u.at("rail0", 74, 220, Canvas.Z_BUTTON);
            u.at("rail1", 180, 220, Canvas.Z_BUTTON);
            int n = Math.min(209, Math.max(v.progress() > 0 ? 1 : 0, (int) Math.round(210 * v.progress()))), at = 75;
            for (int bit = 128; bit >= 1; bit /= 2) {
                if ((n & bit) == 0) continue;
                u.at("fill_22bbff_" + bit, at, 221, Canvas.Z_FILL);
                at += bit;
            }
            if (n > 0) { u.mid("licht", at, 224); shineX = at; }
            u.right(68, 220, 43, Canvas.lit(num(cur.min())), FIGURE, SOFT);
            u.left(292, 220, 43, Canvas.lit(num(next.min())), FIGURE, SOFT);
            String left = more(next.min() - v.trophies());
            if (tick >= 40 && tick < 65) u.center(AXIS, 242, t("Rangaufstieg bereit", "Rank up ready"), FEATURE, 280, GOLD);
            else if (!win) u.center(AXIS, 243, t("Noch " + left + " bis " + next.name(), left + " to " + w(next.name())), STRONG, 294, CREAM);
        } else {
            if (!win) u.center(AXIS, 235, "Höchster Rang erreicht!", FEATURE, 280, GOLD);
        }
        if (win) u.center(AXIS, 239, t("RANGAUFSTIEG", "RANK UP"), TITLE, 264, GOLD);
        u.canvas().sceneMotion(Canvas.MotionScene.RANK, own, shineX, LIGHTS, tick < 0 && SWEEP);
    }

    private static void rewards(Ui2 u, Trophies v, int own, int sel) {
        u.layer("karten" + sel, 7, 72);
        for (int i = 0; i < v.rungs().size(); i++) {
            Rung r = v.rungs().get(i);
            int x = 10 + 57 * i, y = i == sel ? 79 : 84;
            u.center(x + 27, y + 8, r.name(), STRONG, 50, TONE[i]);
            u.at("liga" + i, x + 7, y + 21, Canvas.Z_ICON);
            u.center(x + 27, y + 64, t("ab " + num(r.min()), "from " + num(r.min())), COMPACT, 50, WHITE);
            // eigener Rang und Abholstatus sind unabhängig: auch frühere Ligen können noch offen sein
            boolean open = r.claim() != null;
            u.center(x + 27, y + 77, i == own ? "Dein Rang" : r.claimed() ? "Abgeholt" : open ? "Abholbar" : "Gesperrt", SMALL, 49,
                    i == own || open ? GOLD : r.claimed() ? GREEN : DIM);
            if (i != sel) u.hit(x, 81, 54, 90, v.inspect().apply(i), plain(t(r.name() + " ansehen", "View " + w(r.name()))));
        }
        Rung r = v.rungs().get(sel);
        u.layer("kasten", 6, 180);
        u.at("nachbar" + sel, 7, 202, Canvas.Z_ICON);
        u.left(85, 204, 119, r.name(), FEATURE, TONE[sel]);
        u.left(85, 221, 122, t("Ab " + num(r.min()) + " Trophäen", "From " + num(r.min()) + " trophies"), REGULAR, SOFT);
        u.mid("gold", 94, 247);
        u.left(108, 243, 62, Canvas.lit(num(r.coins()) + " $"), STRONG, GOLD);
        if (r.jewels() > 0) {
            u.mid("juwelen", 172, 247);
            u.left(184, 243, 29, Canvas.lit(num(r.jewels())), STRONG, GREEN);
        }
        boolean open = r.claim() != null, got = !open && r.claimed();
        String missing = more(r.min() - v.trophies());
        u.center(287, 211, got ? "Schon erhalten" : open ? "Bereit für dich" : t("Noch " + missing, missing), COMPACT, 110,
                got ? GREEN : open ? GOLD : SOFT);
        u.sprite(open ? "btn_claim" : "btn_block", 239, 231);
        u.center(287, 239, got ? "Abgeholt" : open ? "Abholen" : "Gesperrt", STRONG, 91, open ? GOLD : got ? GREEN : DIM);
        if (open) u.hit(239, 225, 96, 36, r.claim(), plain(t(r.name() + " abholen", "Claim " + w(r.name()))));
        u.canvas().sceneMotion(Canvas.MotionScene.REWARDS, sel, -1, LIGHTS, SWEEP);
    }

    private static void board(Ui2 u, Trophies v) {
        // mit Bewegungen steckt das Podest schon im Rahmen
        if (!LIGHTS) for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) u.layer("podest_" + i + "_" + j, 6 + 116 * i, 73 + 102 * j);
        List<TrophyBoard.Line> top = v.board().top();
        int own = v.board().own();
        int[] pos = {180, 96, 264};
        for (int i = 0; i < 3; i++) {
            TrophyBoard.Line l = i < top.size() ? top.get(i) : null;
            int x = pos[i], y = i == 0 ? 173 : 177, w = i == 0 ? 60 : 53;
            u.layer("schild" + (i + 1), x - (i == 0 ? 32 : 28), y);
            u.mid("platz" + (i + 1), x, i == 0 ? 165 : 171);
            u.center(x, y + (l == null ? 7 : 2), l == null ? "Noch frei" : Canvas.lit(l.name()), STRONG, w, l != null && own == i + 1 ? GOLD : WHITE);
            if (l == null) continue;
            String val = num(l.trophies());
            boolean cup = SMALL.width(val) <= w - 11;
            u.symbolText(x, y + (i == 0 ? 13 : 11), cup ? "miniCup" : null, 4, y + (i == 0 ? 17 : 15), cup ? 11 : 0, Canvas.lit(val), FIGURE,
                    cup ? w - 11 : w, GOLD);
        }
        for (int i = 3; i < 11; i++) {
            int x = i < 7 ? 11 : 182, y = 217 + (i - 3) % 4 * 15;
            boolean self = i == 10;
            for (int j = 0; j < 2; j++) u.layer("list_" + (self ? "gold" : "dark") + j, x - 3 + 86 * j, y - 3);
            TrophyBoard.Line l = i < top.size() && !self ? top.get(i) : null;
            if (self) {
                u.left(x + 8, y + 3, 101, own == 0 ? "Du · Noch kein Platz" : t("Du · Platz " + num(own), "You · Place " + num(own)), STRONG, GOLD);
            } else {
                u.left(x + 7, y + 3, 19, Canvas.lit(i + 1 + "."), STRONG, SOFT);
                u.left(x + 27, y + 3, 73, Canvas.lit(l == null ? "–" : l.name()), STRONG, l != null && own == i + 1 ? GOLD : WHITE);
            }
            if (l == null && (!self || own == 0)) continue;
            String score = num(self ? v.trophies() : l.trophies());
            Face f = Ui2.fitted(score, FIGURE, 47);
            u.mid("miniCup", x + 152 - f.width(score), y + 7);
            u.right(x + 159, y + 3, 47, Canvas.lit(score), FIGURE, GOLD);
        }
    }

    /** Fehlende Trophäen: „57 Trophäen“, „1 Trophäe“, englisch „57 more trophies“. */
    private static String more(int missing) {
        int n = Math.max(0, missing);
        return num(n) + (I18n.context() ? n == 1 ? " more trophy" : " more trophies" : n == 1 ? " Trophäe" : " Trophäen");
    }

    /** Tooltip ohne das Zeichen „nicht übersetzen“. */
    private static String plain(String s) {
        return Canvas.unlit(s);
    }
}
