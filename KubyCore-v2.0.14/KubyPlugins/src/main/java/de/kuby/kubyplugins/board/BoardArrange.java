package de.kuby.kubyplugins.board;

import java.util.ArrayList;
import java.util.List;

/**
 * Anordnung der Ranglisten-Tafeln (Luca 24.12.2026: „Abstände, Radius, Größe, Position, Winkel usw anpassen“): Mitte,
 * Blickrichtung und Form (Halbkreis oder gerade Reihe). Reine Rechnung ohne Server-Zustand, unveränderlich.
 *
 * <p>Gemerkt wird der freie Abstand zwischen zwei Tafeln; der Winkel im Halbkreis ergibt sich daraus. So überschneiden sich
 * die Tafeln nie, auch wenn man Radius oder Größe ändert.
 *
 * @param x,y,z Punkt, um den die Tafeln stehen; y = Unterkante der Tafeln
 * @param yaw   Blick von diesem Punkt zur mittleren Tafel
 * @param gap   freie Blöcke zwischen den Rändern zweier Tafeln
 */
record BoardArrange(String world, double x, double y, double z, double yaw, boolean row, double radius, double gap, double size) {

    static final double MIN_SIZE = 0.3, MAX_SIZE = 2, MIN_RADIUS = 1.5, MAX_RADIUS = 40, MAX_GAP = 30, MAX_ANGLE = 120;

    /** Platz einer Tafel: Mitte der Unterkante und Blickrichtung der Vorderseite. */
    record Spot(double x, double y, double z, double yaw) {}

    BoardArrange {
        size = clamp(size, MIN_SIZE, MAX_SIZE);
        // im Halbkreis so weit weg, dass der Abstand auch bei 120 Grad noch passt
        radius = clamp(radius, row ? MIN_RADIUS : Math.max(MIN_RADIUS, width(size) / 2 / Math.tan(Math.toRadians(MAX_ANGLE / 2)) + 0.01), MAX_RADIUS);
        gap = clamp(gap, 0, row ? MAX_GAP : Math.min(MAX_GAP, gapAt(MAX_ANGLE, radius, size)));
        yaw = norm(yaw);
    }

    /** So stellt „/kp tafel halbkreis“ die Tafeln beim ersten Mal auf: 50 Grad, Radius passend zur Größe. */
    static BoardArrange first(String world, double x, double y, double z, double yaw, double size) {
        double s = clamp(size, MIN_SIZE, MAX_SIZE), r = 6.5 * s / 0.8;
        return new BoardArrange(world, x, y, z, yaw, false, r, gapAt(50, r, s), s);
    }

    static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    static double norm(double yaw) {
        double y = yaw % 360;
        return y > 180 ? y - 360 : y <= -180 ? y + 360 : y;
    }

    /** Breite einer Tafel in Blöcken. */
    static double width(double size) {
        return BoardLayout.W * BoardService.PX * size;
    }

    /** Halber Winkel, den eine Tafel von der Mitte aus einnimmt (Bogenmaß). */
    private static double half(double radius, double size) {
        return Math.atan(width(size) / 2 / radius);
    }

    /** Freier Abstand der Ränder, wenn zwei Tafeln im Halbkreis {@code angle} Grad auseinander stehen. */
    private static double gapAt(double angle, double radius, double size) {
        return 2 * Math.hypot(radius, width(size) / 2) * Math.sin(Math.toRadians(angle) / 2 - half(radius, size));
    }

    /** Winkel zwischen zwei Tafeln im Halbkreis in Grad. */
    double angle() {
        return Math.toDegrees(2 * (half(radius, size) + Math.asin(Math.min(1, gap / 2 / Math.hypot(radius, width(size) / 2)))));
    }

    /** Platz Nummer i (von links) bei n Tafeln. */
    Spot spot(int i, int n) {
        double off = i - (n - 1) / 2.0;
        double dir = Math.toRadians(row ? yaw : yaw + off * angle()), side = row ? off * (width(size) + gap) : 0;
        return new Spot(x - Math.sin(dir) * radius - Math.cos(dir) * side, y, z + Math.cos(dir) * radius - Math.sin(dir) * side,
                norm(Math.toDegrees(dir) + 180));
    }

    /**
     * Eine Tafel von ihrem Platz in {@code from} auf denselben Platz in {@code to} mitnehmen. Was sie einzeln verschoben oder
     * gedreht wurde, bleibt erhalten.
     */
    static Spot carry(Spot now, Spot from, Spot to) {
        double turn = Math.toRadians(to.yaw - from.yaw), dx = now.x - from.x, dz = now.z - from.z;
        return new Spot(to.x + dx * Math.cos(turn) - dz * Math.sin(turn), now.y + to.y - from.y,
                to.z + dx * Math.sin(turn) + dz * Math.cos(turn), norm(now.yaw + to.yaw - from.yaw));
    }

    BoardArrange at(String w, double nx, double ny, double nz, double nyaw) {
        return new BoardArrange(w, nx, ny, nz, nyaw, row, radius, gap, size);
    }

    /** Verschieben aus Sicht von der Mitte: nach rechts, nach oben, zum Betrachter hin. */
    BoardArrange move(double right, double up, double near) {
        double r = Math.toRadians(yaw);
        return at(world, x - Math.cos(r) * right + Math.sin(r) * near, y + up, z - Math.sin(r) * right - Math.cos(r) * near, yaw);
    }

    BoardArrange turn(double degrees) {
        return at(world, x, y, z, yaw + degrees);
    }

    BoardArrange withRow(boolean r) {
        return new BoardArrange(world, x, y, z, yaw, r, radius, gap, size);
    }

    BoardArrange withRadius(double r) {
        return new BoardArrange(world, x, y, z, yaw, row, r, gap, size);
    }

    BoardArrange withGap(double g) {
        return new BoardArrange(world, x, y, z, yaw, row, radius, g, size);
    }

    BoardArrange withAngle(double a) {
        return withGap(gapAt(clamp(a, 0, MAX_ANGLE), radius, size));
    }

    BoardArrange withSize(double s) {
        return new BoardArrange(world, x, y, z, yaw, row, radius, gap, s);
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    static List<String> selfTest() {
        List<String> bad = new ArrayList<>();
        BoardArrange a = first("w", 0.5, 64.5, 0.5, 0, 0.8);
        // Grundstellung wie bisher: Radius 6,5 und 50 Grad
        if (Math.abs(a.angle() - 50) > 1e-6 || Math.abs(a.radius - 6.5) > 1e-9) bad.add("Grundstellung: " + a.angle() + " Grad, Radius " + a.radius);
        near(bad, "links", a.spot(0, 3), new Spot(0.5 + 6.5 * Math.sin(Math.toRadians(50)), 64.5, 0.5 + 6.5 * Math.cos(Math.toRadians(50)), 130));
        near(bad, "Mitte", a.spot(1, 3), new Spot(0.5, 64.5, 7, 180));
        // Winkel und Abstand rechnen hin und zurück, Tafeln überschneiden sich nie, der Abstand stimmt in der Welt
        for (double size : new double[]{0.3, 0.8, 1.3, 2}) for (double radius : new double[]{0, 4, 9, 40}) for (double gap : new double[]{-3, 0, 0.5, 4, 99})
            for (boolean row : new boolean[]{false, true}) for (int yaw = -180; yaw < 180; yaw += 60) {
                BoardArrange b = new BoardArrange("w", 3, 70, -8, yaw, row, radius, gap, size);
                String where = "Größe " + size + " Radius " + radius + " Abstand " + gap + (row ? " Reihe" : " Halbkreis");
                if (b.gap < 0 || !row && (b.angle() > MAX_ANGLE + 1e-6 || Double.isNaN(b.angle()))) bad.add(where + ": Abstand " + b.gap + ", Winkel " + b.angle());
                if (!row && Math.abs(b.withAngle(b.angle()).gap - b.gap) > 1e-6) bad.add(where + ": Winkel rechnet nicht zurück");
                Spot l = b.spot(0, 2), r = b.spot(1, 2);
                double[] le = edge(l, size, 1), re = edge(r, size, -1);
                if (Math.abs(Math.hypot(le[0] - re[0], le[1] - re[1]) - b.gap) > 1e-6) bad.add(where + ": Lücke in der Welt falsch");
                // mitnehmen: gerade Tafeln landen genau auf dem neuen Platz, einzelne Verschiebung bleibt in der Länge gleich
                BoardArrange c = b.move(1, 2, 3).turn(25).withSize(1);
                near(bad, where + " mitnehmen", carry(b.spot(1, 3), b.spot(1, 3), c.spot(1, 3)), c.spot(1, 3));
                Spot s = b.spot(1, 3), t = carry(new Spot(s.x + 0.3, s.y + 0.2, s.z - 0.4, s.yaw + 10), s, c.spot(1, 3)), g = c.spot(1, 3);
                if (Math.abs(Math.hypot(t.x - g.x, t.z - g.z) - 0.5) > 1e-6 || Math.abs(t.y - g.y - 0.2) > 1e-6 || Math.abs(norm(t.yaw - g.yaw) - 10) > 1e-6)
                    bad.add(where + ": einzelne Verschiebung geht verloren");
                if (!bad.isEmpty()) return bad;
            }
        // rechts ist rechts aus Sicht der Mitte (Blick Süden: Westen), näher kommt auf einen zu
        BoardArrange m = a.move(1, 0, 0), n = a.move(0, 0, 1);
        if (Math.abs(m.x + 0.5) > 1e-9 || Math.abs(n.z + 0.5) > 1e-9) bad.add("Richtungen vertauscht");
        return bad;
    }

    /** Rand einer Tafel am Boden; side 1 = rechter Rand aus Sicht des Betrachters. */
    private static double[] edge(Spot s, double size, int side) {
        double r = Math.toRadians(s.yaw), w = width(size) / 2 * side;
        return new double[]{s.x + Math.cos(r) * w, s.z + Math.sin(r) * w};
    }

    private static void near(List<String> bad, String what, Spot a, Spot b) {
        if (Math.abs(a.x - b.x) > 1e-6 || Math.abs(a.y - b.y) > 1e-6 || Math.abs(a.z - b.z) > 1e-6 || Math.abs(norm(a.yaw - b.yaw)) > 1e-6)
            bad.add(what + ": " + a + " statt " + b);
    }
}
