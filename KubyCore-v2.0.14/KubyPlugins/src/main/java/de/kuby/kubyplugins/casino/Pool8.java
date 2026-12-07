package de.kuby.kubyplugins.casino;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 8-Ball (Besitzer 07.12.: „normales 1 gegen 1 um Chips, normales Billard, also 8-Ball“): Physik und Regeln ohne
 * Bukkit, damit der SELFTEST sie prüfen kann.
 *
 * <p>Koordinaten in Blöcken auf der Spielfläche: x längs (−L/2 … +L/2, Kopfende links), y quer (−W/2 … +W/2). Kugel 0
 * ist die weiße, 1–7 Volle, 8 die schwarze, 9–15 Halbe. Physik: Rollreibung (fester Abzug plus Anteil der Geschwindigkeit),
 * Kugeln stoßen fast elastisch, Banden federn mit 0,78 zurück. Taschen: vier Ecken und zwei Mitte der langen Banden; in
 * ihrem Mundbereich fehlt die Bande, dort fängt der Taschenkreis die Kugel.
 *
 * <p>Regeln (WPA, vereinfacht): Anstoß mit Kugel in der Hand hinter der Kopflinie. Nach dem Anstoß ist der Tisch offen,
 * die erste regulär versenkte Kugel legt die Gruppen fest. Fouls: weiße versenkt, keine Kugel getroffen, zuerst eine
 * falsche Kugel getroffen (offener Tisch: die 8), nach dem Treffer weder Bande noch Tasche. Nach einem Foul hat der Gegner
 * die Kugel in der Hand (überall). Die 8 gewinnt, wenn die eigene Gruppe abgeräumt ist und kein Foul passiert, sonst
 * verliert man. Die 8 beim Anstoß wird wieder aufgesetzt.
 */
public final class Pool8 {

    public static final double L = 3.2, W = 1.6, R = 0.05;
    public static final double CORNER_JAW = 0.13, SIDE_JAW = 0.085, CORNER_R = 0.105, SIDE_R = 0.085;
    private static final double OUTER = 0.02;
    private static final double ROLL = 0.24, DRAG = 0.16, STOP = 0.02;
    private static final double BALL_E = 0.95, CUSHION_E = 0.78;
    public static final double MAX_SPEED = 8.5;
    public static final double HEAD_X = -L / 4, FOOT_X = L / 4;
    /** Taschen: Mitte (x, y) und Fangradius. */
    public static final double[][] POCKETS = {
            {-L / 2 - OUTER, -W / 2 - OUTER, CORNER_R}, {-L / 2 - OUTER, W / 2 + OUTER, CORNER_R},
            {L / 2 + OUTER, -W / 2 - OUTER, CORNER_R}, {L / 2 + OUTER, W / 2 + OUTER, CORNER_R},
            {0, -W / 2 - 0.04, SIDE_R}, {0, W / 2 + 0.04, SIDE_R}};

    public enum Group { NONE, SOLIDS, STRIPES }

    public enum Phase { BREAK, PLAY, OVER }

    public static final class Ball {
        public final int n;
        public double x, y, vx, vy;
        public boolean in;
        /** Tasche, in die sie fiel (−1 = keine). */
        public int pocket = -1;

        Ball(int n, double x, double y) {
            this.n = n;
            this.x = x;
            this.y = y;
        }

        public boolean moving() {
            return !in && (vx != 0 || vy != 0);
        }
    }

    /** Ergebnis eines Stoßes. */
    public record Shot(boolean foul, String reason, List<Integer> potted, boolean keepTurn, int winner, String note) {}

    public final Ball[] balls = new Ball[16];
    public final Group[] group = {Group.NONE, Group.NONE};
    public int turn;
    public Phase phase = Phase.BREAK;
    /** Weiße darf frei gesetzt werden (nach Foul überall, beim Anstoß hinter der Kopflinie). */
    public boolean ballInHand = true;
    public int winner = -1;

    // Verlauf des laufenden Stoßes
    private int firstHit = -1;
    private boolean railAfterHit, shooting;
    private final List<Integer> pottedNow = new ArrayList<>();
    /** Kugeln, die in diesem Schritt eine Bande oder eine andere Kugel trafen (für Klänge). */
    public final List<double[]> clicks = new ArrayList<>();

    public Pool8(Random rng) {
        rack(rng);
    }

    private void rack(Random rng) {
        balls[0] = new Ball(0, HEAD_X, 0);
        // Dreieck mit Spitze am Fußpunkt, 8 in der Mitte, hinten eine Volle und eine Halbe in den Ecken
        List<Integer> rest = new ArrayList<>();
        for (int i = 1; i <= 15; i++) if (i != 8 && i != 1 && i != 9) rest.add(i);
        java.util.Collections.shuffle(rest, rng);
        int[] order = new int[15];
        // Reihenfolge der Plätze: Reihe 1 (1 Kugel) … Reihe 5 (5 Kugeln); Platz 4 = Mitte der 3. Reihe
        boolean flip = rng.nextBoolean();
        int k = 0;
        for (int i = 0; i < 15; i++) {
            if (i == 4) order[i] = 8;
            else if (i == 10) order[i] = flip ? 1 : 9;
            else if (i == 14) order[i] = flip ? 9 : 1;
            else order[i] = rest.get(k++);
        }
        double dx = 2 * R * Math.sqrt(3) / 2 + 0.001, dy = 2 * R + 0.001;
        int idx = 0;
        for (int row = 0; row < 5; row++) {
            for (int j = 0; j <= row; j++) {
                int n = order[idx++];
                balls[n] = new Ball(n, FOOT_X + row * dx, (j - row / 2.0) * dy);
            }
        }
    }

    public Ball cue() {
        return balls[0];
    }

    public static Group groupOf(int n) {
        return n >= 1 && n <= 7 ? Group.SOLIDS : n >= 9 ? Group.STRIPES : Group.NONE;
    }

    /** Übrige Kugeln der Gruppe des Spielers (0 = abgeräumt, dann zählt die 8). */
    public int left(int player) {
        Group g = group[player];
        if (g == Group.NONE) return 7;
        int c = 0;
        for (int i = 1; i <= 15; i++) if (groupOf(i) == g && !balls[i].in) c++;
        return c;
    }

    // =================================================================================================================
    // Weiße setzen und stoßen
    // =================================================================================================================

    /** Darf die weiße hier liegen? (frei, auf dem Tisch, beim Anstoß hinter der Kopflinie) */
    public boolean canPlace(double x, double y) {
        if (Math.abs(x) > L / 2 - R || Math.abs(y) > W / 2 - R) return false;
        if (phase == Phase.BREAK && x > HEAD_X) return false;
        for (int i = 1; i < 16; i++) {
            Ball b = balls[i];
            if (!b.in && sq(b.x - x) + sq(b.y - y) < sq(2 * R + 0.004)) return false;
        }
        return true;
    }

    public boolean place(double x, double y) {
        if (!ballInHand || !canPlace(x, y)) return false;
        Ball c = cue();
        c.x = x;
        c.y = y;
        c.in = false;
        c.pocket = -1;
        c.vx = c.vy = 0;
        return true;
    }

    /** Stoß: Richtung (dx, dy) normiert, Kraft 0..1. */
    public void shoot(double dx, double dy, double power) {
        double len = Math.hypot(dx, dy);
        if (len < 1e-6 || phase == Phase.OVER) return;
        Ball c = cue();
        if (c.in) return;
        double v = 0.35 + Math.max(0, Math.min(1, power)) * (MAX_SPEED - 0.35);
        c.vx = dx / len * v;
        c.vy = dy / len * v;
        firstHit = -1;
        railAfterHit = false;
        pottedNow.clear();
        ballInHand = false;
        shooting = true;
    }

    public boolean shooting() {
        return shooting;
    }

    public boolean anyMoving() {
        for (Ball b : balls) if (b.moving()) return true;
        return false;
    }

    // =================================================================================================================
    // Physik
    // =================================================================================================================

    /** Ein Server-Tick (0,05 s) in kleinen Schritten. Gibt true zurück, solange sich etwas bewegt. */
    public boolean tick() {
        clicks.clear();
        int steps = 40;
        double dt = 0.05 / steps;
        for (int s = 0; s < steps; s++) step(dt);
        return anyMoving();
    }

    private void step(double dt) {
        for (Ball b : balls) {
            if (b.in || (b.vx == 0 && b.vy == 0)) continue;
            double sp = Math.hypot(b.vx, b.vy);
            double ns = sp - (ROLL + DRAG * sp) * dt;
            if (ns < STOP) {
                b.vx = b.vy = 0;
                continue;
            }
            b.vx *= ns / sp;
            b.vy *= ns / sp;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            cushions(b);
            for (int p = 0; p < POCKETS.length; p++) {
                double[] pk = POCKETS[p];
                if (sq(b.x - pk[0]) + sq(b.y - pk[1]) < sq(pk[2])) {
                    b.in = true;
                    b.pocket = p;
                    b.vx = b.vy = 0;
                    pottedNow.add(b.n);
                    clicks.add(new double[]{b.x, b.y, 2});
                    break;
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            Ball a = balls[i];
            if (a.in) continue;
            for (int j = i + 1; j < 16; j++) {
                Ball b = balls[j];
                if (b.in) continue;
                double dx = b.x - a.x, dy = b.y - a.y, d2 = dx * dx + dy * dy;
                if (d2 >= 4 * R * R || d2 == 0) continue;
                double d = Math.sqrt(d2), nx = dx / d, ny = dy / d;
                double rel = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny;
                // auseinanderschieben
                double push = (2 * R - d) / 2;
                a.x -= nx * push;
                a.y -= ny * push;
                b.x += nx * push;
                b.y += ny * push;
                if (rel <= 0) continue;
                double imp = rel * (1 + BALL_E) / 2;
                a.vx -= imp * nx;
                a.vy -= imp * ny;
                b.vx += imp * nx;
                b.vy += imp * ny;
                if (shooting && firstHit < 0 && (i == 0 || j == 0)) firstHit = i == 0 ? j : i;
                if (rel > 0.15) clicks.add(new double[]{(a.x + b.x) / 2, (a.y + b.y) / 2, rel > 2 ? 1 : 0});
            }
        }
    }

    private void cushions(Ball b) {
        double hx = L / 2 - R, hy = W / 2 - R;
        boolean cornerX = Math.abs(b.x) > L / 2 - CORNER_JAW, cornerY = Math.abs(b.y) > W / 2 - CORNER_JAW;
        boolean side = Math.abs(b.x) < SIDE_JAW;
        // lange Banden (oben/unten): fehlen in den Ecken und an der Mitteltasche
        double limY = (cornerX && cornerY) || side ? W / 2 + OUTER : hy;
        double limX = cornerX && cornerY ? L / 2 + OUTER : hx;
        if (b.y > limY && b.vy > 0) bounceY(b, limY);
        else if (b.y < -limY && b.vy < 0) bounceY(b, -limY);
        if (b.x > limX && b.vx > 0) bounceX(b, limX);
        else if (b.x < -limX && b.vx < 0) bounceX(b, -limX);
    }

    private void bounceY(Ball b, double lim) {
        b.y = lim;
        b.vy = -b.vy * CUSHION_E;
        b.vx *= 0.94;
        rail(b);
    }

    private void bounceX(Ball b, double lim) {
        b.x = lim;
        b.vx = -b.vx * CUSHION_E;
        b.vy *= 0.94;
        rail(b);
    }

    private void rail(Ball b) {
        if (shooting && firstHit >= 0) railAfterHit = true;
        if (Math.hypot(b.vx, b.vy) > 0.3) clicks.add(new double[]{b.x, b.y, 3});
    }

    // =================================================================================================================
    // Regeln
    // =================================================================================================================

    /** Nach dem Stoß (alles steht): Foul, Gruppen, Wechsel, Sieg. */
    public Shot finish() {
        shooting = false;
        int me = turn, other = 1 - turn;
        boolean wasBreak = phase == Phase.BREAK;
        List<Integer> potted = new ArrayList<>(pottedNow);
        boolean cueIn = potted.contains(0), eightIn = potted.contains(8);
        String reason = null;
        Group mine = group[me];
        if (cueIn) reason = "Weiße versenkt";
        else if (firstHit < 0) reason = "keine Kugel getroffen";
        else if (!wasBreak) {
            if (mine == Group.NONE && firstHit == 8) reason = "zuerst die 8 getroffen";
            else if (mine != Group.NONE && left(me) + (potted.stream().anyMatch(n -> groupOf(n) == mine) ? countIn(potted, mine) : 0) > 0
                    && groupOf(firstHit) != mine) reason = "zuerst eine fremde Kugel getroffen";
            else if (mine != Group.NONE && left(me) + countIn(potted, mine) == 0 && firstHit != 8) reason = "zuerst nicht die 8 getroffen";
            else if (potted.isEmpty() && !railAfterHit) reason = "nach dem Treffer keine Bande";
        }
        boolean foul = reason != null;

        // 8 versenkt
        if (eightIn) {
            if (wasBreak) {
                respot8();
            } else {
                boolean cleared = mine != Group.NONE && left(me) == 0;
                phase = Phase.OVER;
                winner = cleared && !foul ? me : other;
                if (cueIn) balls[0].in = true;
                return new Shot(foul, reason, potted, false, winner, winner == me ? "versenkt die 8 und gewinnt!"
                        : cleared ? "versenkt die 8 mit einem Foul (" + reason + ")" : "versenkt die 8 zu früh");
            }
        }
        phase = Phase.PLAY;

        // Gruppen festlegen (nicht beim Anstoß): erste reguläre Kugel
        String note = null;
        if (!foul && !wasBreak && mine == Group.NONE) {
            for (int n : potted) {
                Group g = groupOf(n);
                if (g != Group.NONE) {
                    group[me] = g;
                    group[other] = g == Group.SOLIDS ? Group.STRIPES : Group.SOLIDS;
                    note = "spielt die " + (g == Group.SOLIDS ? "Vollen" : "Halben");
                    break;
                }
            }
        }
        boolean scored;
        if (group[me] == Group.NONE) scored = potted.stream().anyMatch(n -> n != 0 && n != 8);
        else scored = countIn(potted, group[me]) > 0;
        boolean keep = !foul && scored;
        if (!keep) turn = other;
        if (foul) {
            ballInHand = true;
            if (balls[0].in) {
                balls[0].in = false;
                balls[0].pocket = -1;
                spotCue();
            }
        }
        return new Shot(foul, reason, potted, keep, -1, note);
    }

    private static int countIn(List<Integer> potted, Group g) {
        int c = 0;
        for (int n : potted) if (groupOf(n) == g) c++;
        return c;
    }

    private void respot8() {
        Ball e = balls[8];
        e.in = false;
        e.pocket = -1;
        double x = FOOT_X;
        while (!free(x, 0, 8) && x < L / 2 - R) x += 0.01;
        e.x = x;
        e.y = 0;
    }

    private void spotCue() {
        Ball c = balls[0];
        double x = HEAD_X;
        while (!free(x, 0, 0) && x > -L / 2 + R) x -= 0.01;
        c.x = x;
        c.y = 0;
    }

    private boolean free(double x, double y, int self) {
        for (Ball b : balls) {
            if (b.n == self || b.in) continue;
            if (sq(b.x - x) + sq(b.y - y) < sq(2 * R + 0.004)) return false;
        }
        return true;
    }

    /** Aufgeben oder Zeit: der andere gewinnt. */
    public void forfeit(int player) {
        phase = Phase.OVER;
        winner = 1 - player;
    }

    /** Zeit abgelaufen: Foul, der Gegner hat die Kugel in der Hand. */
    public void timeout() {
        shooting = false;
        turn = 1 - turn;
        ballInHand = true;
        if (phase == Phase.BREAK) phase = Phase.PLAY;
    }

    // =================================================================================================================
    // Zielhilfe
    // =================================================================================================================

    /**
     * Erster Treffer der weißen in Richtung (dx, dy): {x, y der weißen beim Treffer, getroffene Kugel oder −1, Richtung
     * der getroffenen Kugel dx, dy}. Ohne Kugel: Punkt an der Bande.
     */
    public double[] aim(double dx, double dy) {
        double len = Math.hypot(dx, dy);
        dx /= len;
        dy /= len;
        Ball c = cue();
        double best = Double.MAX_VALUE;
        int hit = -1;
        for (int i = 1; i < 16; i++) {
            Ball b = balls[i];
            if (b.in) continue;
            double ox = b.x - c.x, oy = b.y - c.y;
            double t = ox * dx + oy * dy;
            if (t <= 0) continue;
            double perp2 = ox * ox + oy * oy - t * t;
            double rr = 4 * R * R;
            if (perp2 > rr) continue;
            double tt = t - Math.sqrt(rr - perp2);
            if (tt < best) {
                best = tt;
                hit = i;
            }
        }
        double tx = (L / 2 - R - c.x * Math.signum(dx)) / Math.max(1e-6, Math.abs(dx));
        double ty = (W / 2 - R - c.y * Math.signum(dy)) / Math.max(1e-6, Math.abs(dy));
        double wall = Math.min(dx == 0 ? Double.MAX_VALUE : tx, dy == 0 ? Double.MAX_VALUE : ty);
        if (hit < 0 || best > wall) return new double[]{c.x + dx * wall, c.y + dy * wall, -1, 0, 0};
        double gx = c.x + dx * best, gy = c.y + dy * best;
        Ball b = balls[hit];
        double nx = b.x - gx, ny = b.y - gy, nl = Math.hypot(nx, ny);
        return new double[]{gx, gy, hit, nx / nl, ny / nl};
    }

    private static double sq(double v) {
        return v * v;
    }
}
