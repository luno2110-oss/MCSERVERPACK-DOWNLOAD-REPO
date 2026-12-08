package de.kuby.kubyplugins.casino;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Einfache Billard-KI für das Solo-Spiel (Besitzer 08.12.: „Solo-Modus gegen eine simple KI“). Sie sucht für jede
 * erlaubte Kugel und jede Tasche einen geraden Stoß: Weg der Weißen zur Geisterkugel frei, Weg der Kugel zur Tasche frei,
 * Schnitt nicht zu dünn. Der beste Stoß gewinnt (ab und zu nimmt sie den zweitbesten), die Kraft folgt aus Reibung und
 * Weg. Dazu kommt ein kleiner Zielfehler, damit sie schlagbar bleibt. Findet sie nichts, spielt sie die nächste eigene
 * Kugel direkt an (Sicherheitsstoß). Mit der Weißen in der Hand probiert sie ein Raster von Plätzen durch.
 */
final class BilliardAi {

    private static final double R = Pool8.R;

    /** Stoß: Richtung, Kraft 0..1, Platz für die Weiße (NaN = liegen lassen), Bewertung. */
    record Plan(double dx, double dy, double power, double px, double py, double score) {}

    private BilliardAi() {
    }

    /** Plan für Sitz seat. errDeg: Streuung der Richtung in Grad (1 = gut, 3 = schwach). */
    static Plan plan(Pool8 g, int seat, Random rng, double errDeg) {
        Plan p = g.phase == Pool8.Phase.BREAK ? breakShot(g, rng) : choose(g, seat, rng);
        double err = Math.toRadians(errDeg) * rng.nextGaussian();
        double a = Math.atan2(p.dy(), p.dx()) + err;
        double pow = Math.max(0.08, Math.min(1, p.power() * (1 + 0.06 * rng.nextGaussian())));
        return new Plan(Math.cos(a), Math.sin(a), pow, p.px(), p.py(), p.score());
    }

    private static Plan breakShot(Pool8 g, Random rng) {
        double px = Double.NaN, py = Double.NaN, cx = g.cue().x, cy = g.cue().y;
        if (g.ballInHand) {
            for (int i = 0; i < 20; i++) {
                double x = Pool8.HEAD_X - 0.02, y = (rng.nextDouble() - 0.5) * 0.5;
                if (g.canPlace(x, y)) {
                    px = cx = x;
                    py = cy = y;
                    break;
                }
            }
        }
        // Spitze des Dreiecks: die Kugel mit dem kleinsten x
        Pool8.Ball apex = null;
        for (int i = 1; i < 16; i++) {
            Pool8.Ball b = g.balls[i];
            if (!b.in && (apex == null || b.x < apex.x)) apex = b;
        }
        double tx = apex == null ? Pool8.FOOT_X : apex.x, ty = apex == null ? 0 : apex.y;
        return new Plan(tx - cx, ty - cy, 0.88 + rng.nextDouble() * 0.12, px, py, 1);
    }

    /** Erlaubte Zielkugeln: offene Tisch alle außer der 8, sonst die eigene Gruppe, abgeräumt die 8. */
    static List<Integer> targets(Pool8 g, int seat) {
        List<Integer> l = new ArrayList<>();
        Pool8.Group mine = g.group[seat];
        boolean cleared = mine != Pool8.Group.NONE && g.left(seat) == 0;
        for (int i = 1; i < 16; i++) {
            if (g.balls[i].in) continue;
            if (cleared ? i == 8 : i != 8 && (mine == Pool8.Group.NONE || Pool8.groupOf(i) == mine)) l.add(i);
        }
        return l;
    }

    private static Plan choose(Pool8 g, int seat, Random rng) {
        List<Integer> tg = targets(g, seat);
        if (g.ballInHand) {
            Plan best = null;
            for (int ix = 0; ix <= 14; ix++) {
                for (int iy = 0; iy <= 6; iy++) {
                    double x = -Pool8.L / 2 + 0.14 + ix * (Pool8.L - 0.28) / 14, y = -Pool8.W / 2 + 0.12 + iy * (Pool8.W - 0.24) / 6;
                    if (!g.canPlace(x, y)) continue;
                    Plan p = bestFrom(g, x, y, tg, rng, false);
                    if (p != null && (best == null || p.score() > best.score())) best = new Plan(p.dx(), p.dy(), p.power(), x, y, p.score());
                }
            }
            if (best != null) return best;
            // nichts gefunden: an den Kopfpunkt (oder daneben) legen und sicher spielen
            for (int k = 0; k < 40; k++) {
                double x = Pool8.HEAD_X - k * 0.02, y = (k % 2 == 0 ? 1 : -1) * (k / 2) * 0.03;
                if (g.canPlace(x, y)) return withPlace(safety(g, x, y, tg), x, y);
            }
            return safety(g, g.cue().x, g.cue().y, tg);
        }
        Plan p = bestFrom(g, g.cue().x, g.cue().y, tg, rng, true);
        return p != null ? p : safety(g, g.cue().x, g.cue().y, tg);
    }

    private static Plan withPlace(Plan p, double x, double y) {
        return new Plan(p.dx(), p.dy(), p.power(), x, y, p.score());
    }

    /** Bester Lochstoß von (cx, cy); sometimesSecond: ab und zu den zweitbesten nehmen (einfache KI). */
    private static Plan bestFrom(Pool8 g, double cx, double cy, List<Integer> tg, Random rng, boolean sometimesSecond) {
        Plan best = null, second = null;
        for (int n : tg) {
            Pool8.Ball t = g.balls[n];
            for (int k = 0; k < Pool8.POCKETS.length; k++) {
                double[] pk = Pool8.POCKETS[k];
                double ux = pk[0] - t.x, uy = pk[1] - t.y, dTP = Math.hypot(ux, uy);
                if (dTP < 1e-6) continue;
                ux /= dTP;
                uy /= dTP;
                // Mitteltaschen nur fast senkrecht anspielen
                if (k >= 4 && Math.abs(uy) < 0.55) continue;
                double gx = t.x - ux * 2 * R, gy = t.y - uy * 2 * R;
                if (Math.abs(gx) > Pool8.L / 2 - R || Math.abs(gy) > Pool8.W / 2 - R) continue;
                double vx = gx - cx, vy = gy - cy, dCG = Math.hypot(vx, vy);
                if (dCG < 1e-6) continue;
                vx /= dCG;
                vy /= dCG;
                double cos = vx * ux + vy * uy;
                if (cos < 0.25) continue;
                if (!clear(g, cx, cy, gx, gy, 0, n) || !clear(g, t.x, t.y, pk[0], pk[1], 0, n)) continue;
                double score = cos * cos / (1 + 0.5 * dCG + 0.7 * dTP) * (k >= 4 ? 0.8 : 1);
                Plan p = new Plan(vx, vy, power(dCG, dTP, cos), Double.NaN, Double.NaN, score);
                if (best == null || score > best.score()) {
                    second = best;
                    best = p;
                } else if (second == null || score > second.score()) {
                    second = p;
                }
            }
        }
        if (sometimesSecond && second != null && rng.nextDouble() < 0.25) return second;
        return best;
    }

    /** Sicherheitsstoß: nächste erlaubte Kugel mit freiem Weg direkt anspielen, mittlere Kraft. */
    private static Plan safety(Pool8 g, double cx, double cy, List<Integer> tg) {
        Pool8.Ball pick = null;
        double bd = Double.MAX_VALUE;
        boolean pickClear = false;
        for (int n : tg) {
            Pool8.Ball b = g.balls[n];
            double d = Math.hypot(b.x - cx, b.y - cy);
            boolean c = clear(g, cx, cy, b.x, b.y, 0, n);
            if ((c && !pickClear) || (c == pickClear && d < bd)) {
                pick = b;
                bd = d;
                pickClear = c;
            }
        }
        if (pick == null) return new Plan(1, 0, 0.4, Double.NaN, Double.NaN, 0);
        return new Plan(pick.x - cx, pick.y - cy, Math.min(0.6, 0.3 + bd * 0.08), Double.NaN, Double.NaN, 0);
    }

    /** Ist der Weg einer Kugel von a nach b frei (Abstand zu jeder anderen Kugel mindestens 2R)? */
    static boolean clear(Pool8 g, double ax, double ay, double bx, double by, int skip1, int skip2) {
        double dx = bx - ax, dy = by - ay, len2 = dx * dx + dy * dy;
        for (Pool8.Ball o : g.balls) {
            if (o.in || o.n == skip1 || o.n == skip2) continue;
            double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((o.x - ax) * dx + (o.y - ay) * dy) / len2));
            double px = ax + dx * t - o.x, py = ay + dy * t - o.y;
            if (px * px + py * py < 4 * R * R * 0.98) return false;
        }
        return true;
    }

    /** Laufweg bis zum Stillstand bei Anfangstempo v (Reibung wie in Pool8). */
    static double travel(double v) {
        double a = Pool8.ROLL, b = Pool8.DRAG;
        return v / b - a / (b * b) * Math.log(1 + b * v / a);
    }

    /** Tempo, das für den Weg s nötig ist (Umkehrung von travel). */
    static double speedFor(double s) {
        double lo = 0, hi = Pool8.MAX_SPEED * 2;
        for (int i = 0; i < 40; i++) {
            double m = (lo + hi) / 2;
            if (travel(m) < s) lo = m;
            else hi = m;
        }
        return hi;
    }

    /** Kraft (0..1): die getroffene Kugel soll gut 30 cm über die Tasche hinaus laufen können. */
    static double power(double dCG, double dTP, double cos) {
        double vObj = speedFor(dTP + 0.3);
        double vHit = vObj / ((1 + Pool8.BALL_E) / 2 * Math.max(0.3, cos));
        double v0 = speedFor(dCG + travel(vHit));
        return Math.max(0.1, Math.min(1, (v0 * 1.1 - 0.35) / (Pool8.MAX_SPEED - 0.35)));
    }
}
