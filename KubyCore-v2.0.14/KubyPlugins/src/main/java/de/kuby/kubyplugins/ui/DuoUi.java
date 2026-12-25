package de.kuby.kubyplugins.ui;

import org.bukkit.entity.Player;

import java.util.function.Consumer;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;

/**
 * Zeichenstift von Statistik und Duo-RTP (Archiv „Kuby-Stats-Duo-RTP“): wie {@link JewelUi}, Bilder aus {@link DuoArt}.
 */
public final class DuoUi extends JewelUi {

    /** Farbe je Liga (0 Bronze bis 5 Champion). */
    private static final int[] LEAGUE = {0xffb27b, 0xdfeeff, 0xffd359, 0x67ffdc, 0x6deaff, 0xed96ff};
    private static final int CARD_Y = 151, SIGN_GOLD = 0xffdd70;
    /** Fläche der Namenskarte im Entwurf in Bildpunkten (Anschnitt beim Hereinfahren). */
    private static final int CUT_W = 378, CUT_H = 180, CUT_RUN = 482, CUT_SLANT = 104;

    public DuoUi(String heading) {
        super(heading);
    }

    public static int league(int i) {
        return LEAGUE[Math.max(0, Math.min(LEAGUE.length - 1, i))];
    }

    @Override
    public void plate(String name, boolean dark) {
        c.duoPlate(name);
    }

    @Override
    public void art(String name, int x, int y, int z) {
        c.duoArt(x, y, name, z);
    }

    /** Bewegung an ihrer festen Stelle; line: höchstens in dieser Textzeile (alles aus späteren Zeilen liegt darüber). */
    public void scene(String name, int line, int order) {
        c.duoFx(name, line, order);
    }

    public void scene(String name) {
        c.duoFx(name, Integer.MAX_VALUE, 0);
    }

    /** Kopf: Titel, Schließen. */
    public void head(String title, Consumer<Player> close) {
        left(title, 53, 16, 150, TITLE, TITLE_INK);
        hit(327, 9, 20, 27, "Schließen", close);
    }

    /** Strecke aus Stücken von 64 bis 1 px. */
    private void strip(String name, int x, int y, int w, int z) {
        for (int n = 64; n > 0; n /= 2) while (w >= n) {
            art(name + n, x, y, z);
            x += n;
            w -= n;
        }
    }

    /** Liga-Balken der Statistik: erst voll, dann deckt der Rest das Fehlende ab (so läuft der Glanz nur im gefüllten Teil). */
    public void progress(int league, double part, boolean motions) {
        int w = part <= 0 ? 0 : Math.max(1, (int) Math.round(135 * Math.min(1, part)));
        if (w == 0) return;
        c.duoArt(26, 98, "balken_" + league, Canvas.Z_BUTTON, 11);
        if (motions) scene("balken", 11, 0);
        strip("rest_", 26 + w, 109, 135 - w, Canvas.Z_FILL);
    }

    /** Überschrift mit den beiden Linien daneben. */
    public void caption(String s, int rgb) {
        String t = Ui2.tr(s);
        int half = (int) Math.round(Math.min(228, FEATURE.width(t)) / 2.0) + 12;
        text(s, 180, 204, 228, FEATURE, rgb);
        strip("strich_l_", 22, 203, 158 - half, Canvas.Z_BOX);
        strip("strich_r_", 180 + half, 203, 158 - half, Canvas.Z_BOX);
        art("raute_l", 180 - half - 1, 203, Canvas.Z_FILL);
        art("raute_r", 180 + half - 1, 203, Canvas.Z_FILL);
    }

    /** Karte ohne Gegner: Portal-Bild statt Wappen. */
    public void emptyCard(int side, String title, String sub) {
        int x = side == 0 ? 18 : 222;
        art("karte_" + side + "_offen", x - 3, CARD_Y - 3, Canvas.Z_BOX);
        left(title, x + 36, CARD_Y + 9.5, 79, STRONG, side == 0 ? AQUA : VIOLET);
        left(sub, x + 36, CARD_Y + 20.4, 79, SMALL, WHITE);
    }

    /** Namenskarte mit Liga und Trophäen im Schritt step des Einblendens (ab DuoArt.STEPS: fertig). */
    public void card(int side, String name, int league, String leagueName, String trophies, int step) {
        int[] pose = step >= DuoArt.STEPS ? new int[]{1000, 0, 0} : DuoArt.card(side, step);
        int clip = pose[0], x = (side == 0 ? 18 : 222) + pose[1], y = CARD_Y + pose[2], mid = x + 60;
        if (clip > 0) {
            String cut = "schnitt_" + side + "_" + step;
            boolean whole = DuoArt.get(cut) == null;
            art(whole ? "karte_" + side : cut, x - 3, y - 3, Canvas.Z_BOX);
            if (whole || open(side, clip, 1, 29, 60)) art("liga_" + league, x + 1, y, Canvas.Z_ICON);
            if (whole || open(side, clip, 36, 36 + Math.min(79, STRONG.width(Ui2.tr(name))), 45)) left(name, x + 36, y + 9.5, 79, STRONG, CREAM);
            if (whole || open(side, clip, 36, 36 + Math.min(79, SMALL.width(Ui2.tr(leagueName))), 55))
                left(leagueName, x + 36, y + 20.4, 79, SMALL, league(league));
            int w = DuoArt.SIGNS[DuoArt.SIGNS.length - 1];
            for (int i = DuoArt.SIGNS.length - 1; i >= 0; i--) if (DuoArt.SIGNS[i] >= FEATURE.width(trophies) + 31) w = DuoArt.SIGNS[i];
            if (whole || open(side, clip, 60 - w / 2 - 16, 60 + w / 2 + 16, 25)) {
                art("schild_" + w, mid - (w + 34) / 2, y - 29, Canvas.Z_BOX);
                text(trophies, mid + 9, y - 15, w - 26, FEATURE, SIGN_GOLD);
            }
        }
        if (step < DuoArt.STEPS) c.duoFlash(side, step);
    }

    /** Ist beim Hereinfahren der Teil x0 bis x1 (ab der Karte, unten bei y ab dem Schild) schon ganz zu sehen? */
    private static boolean open(int side, int clip, int x0, int x1, int y) {
        double edge = CUT_RUN * clip / 1000.0 - CUT_SLANT * (y * 3.0) / CUT_H;
        return (side == 0 ? (x1 + 3) * 3 : CUT_W - (x0 + 3) * 3) <= edge;
    }

    /** Große Taste unten mit Bild und Text; click null: ruhig, ohne Klick. */
    public void main(String label, String skin, String icon, Consumer<Player> click) {
        int w = Math.min(193, STRONG.width(Ui2.tr(label)));
        art("knopf_" + skin, 109, 247, Canvas.Z_BUTTON);
        art("bild_" + icon, (int) Math.round(228 - w / 2.0 - 9) - 10, 253, Canvas.Z_ICON);
        text(label, 244, 263, 193, STRONG, click == null ? SOFT : WHITE);
        if (click != null) hit(112, 252, 238, 27, label, click);
    }
}
