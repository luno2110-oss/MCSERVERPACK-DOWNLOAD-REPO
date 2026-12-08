package de.kuby.kubyplugins.casino;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Billardtisch (8-Ball, 07.12., neu 08.12. nach dem Bild des Besitzers „nur reicher und edler“) aus Anzeigen:
 * geschlossener Korpus aus lackiertem Mahagoni, der nach unten schmaler wird, goldene Eckkappen über die ganze Höhe,
 * dicke schwarze Beine mit Goldringen, Fenster mit Goldrahmen an den langen Seiten, Chip-Einwurf an der Fußseite und
 * eine Kugelablage an der Kopfseite (versenkte Kugeln rollen sichtbar hinein), dunkler Rahmen mit Goldlinien und Rauten,
 * goldene Taschenkappen, Smaragd-Filz. Die Kugeln sind Bilder, die sich immer zur Kamera
 * drehen (sehen rund aus), der Queue sind zwei Quader (Ahorn-Schaft, Ebenholz-Griff). Darüber ein Schild mit Spielern
 * und Einsatz.
 *
 * <p>Koordinaten wie in {@link Pool8}: x längs (rechts von der Blickrichtung), y quer (Blickrichtung), Höhe h über dem
 * Boden. center = Bodenmitte unter dem Tisch.
 */
public final class BilliardTable {

    /** Filzoberkante über dem Boden. */
    public static final double TOP = 0.82;
    private static final double CUSH = 0.07, RAIL = 0.2;
    /** Breite des Tisches über alles (für Platzwahl und Admin). */
    public static final double OUT_L = Pool8.L + 2 * (CUSH + RAIL), OUT_W = Pool8.W + 2 * (CUSH + RAIL);
    /** Kugelbild: Kugel ist 12,4 von 16 Pixeln breit. */
    private static final float BALL_SCALE = (float) (2 * Pool8.R * 16 / 12.4);
    private static final double SHAFT = 1.05, BUTT = 0.42, TILT = Math.toRadians(7);

    private final String id;
    private final Location center;
    private final float yaw;
    private final NamespacedKey tag;
    private final NamespacedKey click;
    private final ItemDisplay[] balls = new ItemDisplay[16];
    private final boolean[] sunk = new boolean[16];
    private final long[] sunkAt = new long[16];
    private final int[] tray = new int[16];

    {
        java.util.Arrays.fill(tray, -1);
    }

    private int trayNext;
    private ItemDisplay shaft, butt;
    /** Ziellinie (08.12.: „klarere Linie statt der Partikel“): Linie, Laufrichtung der getroffenen Kugel, Ring der Geisterkugel. */
    private final List<BlockDisplay> guide = new ArrayList<>();
    private java.util.UUID guideFor;
    private double[] guideKey;
    private static final int RING = 16;
    /** Linie liegt flach auf dem Filz, knapp über den Taschenscheiben (TOP + 0,004). */
    private static final double GUIDE_H = TOP + 0.006;
    private TextDisplay holo;

    public BilliardTable(String id, Location center, float yaw, NamespacedKey tag, NamespacedKey click) {
        this.id = id;
        this.center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
        this.yaw = yaw;
        this.tag = tag;
        this.click = click;
    }

    public String id() {
        return id;
    }

    public Location center() {
        return center.clone();
    }

    public float yaw() {
        return yaw;
    }

    // =================================================================================================================
    // Geometrie
    // =================================================================================================================

    private Vector3f front() {
        double r = Math.toRadians(yaw);
        return new Vector3f((float) -Math.sin(r), 0, (float) Math.cos(r));
    }

    private Vector3f right() {
        Vector3f n = front();
        return new Vector3f(n.z, 0, -n.x);
    }

    /** Weltpunkt zu Tisch-Koordinaten. */
    public Location at(double x, double y, double h) {
        Vector3f r = right(), n = front();
        return center.clone().add(r.x * x + n.x * y, h, r.z * x + n.z * y);
    }

    /** Weltpunkt → Tisch (x, y). */
    public double[] local(double wx, double wz) {
        Vector3f r = right(), n = front();
        double dx = wx - center.getX(), dz = wz - center.getZ();
        return new double[]{dx * r.x + dz * r.z, dx * n.x + dz * n.z};
    }

    /** Weltrichtung → Tischrichtung. */
    public double[] localDir(double dx, double dz) {
        Vector3f r = right(), n = front();
        return new double[]{dx * r.x + dz * r.z, dx * n.x + dz * n.z};
    }

    /**
     * Punkt auf dem Filz, auf den der Spieler schaut (Höhe der Kugelmitten), oder null, wenn er nicht nach unten auf den
     * Tisch schaut.
     */
    public double[] lookPoint(Player p) {
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection();
        double plane = center.getY() + TOP + Pool8.R;
        if (d.getY() > -0.03) return null;
        double t = (plane - eye.getY()) / d.getY();
        if (t <= 0 || t > 9) return null;
        return local(eye.getX() + d.getX() * t, eye.getZ() + d.getZ() * t);
    }

    private Quaternionf turn() {
        Vector3f n = front();
        return new Quaternionf().rotateY((float) Math.atan2(n.x, n.z));
    }

    private void mark(Entity e, String role) {
        e.setPersistent(false);
        e.getPersistentDataContainer().set(tag, PersistentDataType.STRING, id + ":" + role);
    }

    private static ItemStack model(String name) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        meta.setItemModel(new NamespacedKey("kuby", "casino/" + name));
        it.setItemMeta(meta);
        return it;
    }

    /** Quader: Mitte (x, y, h), Länge lx längs, Höhe hy, Tiefe ly quer, um spin Grad gedreht. */
    private ItemDisplay box(double x, double y, double h, double lx, double hy, double ly, double spin, String mat) {
        Quaternionf q = turn().rotateY((float) Math.toRadians(spin));
        return center.getWorld().spawn(at(x, y, h), ItemDisplay.class, e -> {
            e.setItemStack(model("m_" + mat));
            e.setTransformation(new Transformation(new Vector3f(), q, new Vector3f((float) lx, (float) hy, (float) ly), new Quaternionf()));
            mark(e, "static");
        });
    }

    // =================================================================================================================
    // Aufbau
    // =================================================================================================================

    public boolean ready() {
        return holo != null && holo.isValid();
    }

    /**
     * Quader, der sich neigt: Mitte (x, y, h), Maße wie {@link #box}, die Oberkante steht um (leanX, leanY) je Meter Höhe
     * versetzt (Korpuswände, die nach unten schmaler werden).
     */
    private ItemDisplay lean(double x, double y, double h, double lx, double hy, double ly, double leanX, double leanY, String mat) {
        Vector3f r = right(), n = front();
        Vector3f up = new Vector3f((float) (r.x * leanX + n.x * leanY), 1f, (float) (r.z * leanX + n.z * leanY)).normalize();
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), up).mul(turn());
        return center.getWorld().spawn(at(x, y, h), ItemDisplay.class, e -> {
            e.setItemStack(model("m_" + mat));
            e.setTransformation(new Transformation(new Vector3f(), q, new Vector3f((float) lx, (float) hy, (float) ly), new Quaternionf()));
            mark(e, "static");
        });
    }

    // Korpus (nach dem Bild des Besitzers vom 08.12.: Münztisch-Form, „nur reicher und edler“)
    /** Unterkante und Oberkante des Korpus, Einzug je Seite unten, Wandstärke. */
    private static final double CAB_LO = 0.34, CAB_HI = TOP - 0.09, TAPER = 0.07, WALL = 0.04;

    /** Außenkante des Korpus in Höhe h (halbe Länge bzw. Breite). */
    private static double cabEdge(double half, double h) {
        return half - 0.02 - TAPER * (CAB_HI - h) / (CAB_HI - CAB_LO);
    }

    /** Ablage der versenkten Kugeln an der Kopfseite: Höhe der Kugelmitte. */
    private static final double TRAY_H = CAB_LO + 0.07 + 0.0125 + Pool8.R;

    public void build() {
        if (center.getWorld() == null) return;
        removeAll();
        double L = Pool8.L, W = Pool8.W, hl = L / 2, hw = W / 2;
        double hoL = OUT_L / 2, hoW = OUT_W / 2;
        double cabH = CAB_HI - CAB_LO, mid = (CAB_LO + CAB_HI) / 2, tilt = TAPER / cabH, slant = cabH / Math.cos(Math.atan(tilt));
        // Beine: schwarzer Lack, dick, mit Goldring oben und Goldfuß, darunter ein dunkler Stellfuß
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                double x = sx * (hoL - 0.42), y = sy * (hoW - 0.36);
                box(x, y, 0.02, 0.27, 0.04, 0.27, 0, "hd_pool_rail");
                box(x, y, 0.06, 0.25, 0.04, 0.25, 0, "hd_pool_brass");
                box(x, y, (0.08 + CAB_LO) / 2, 0.21, CAB_LO - 0.08, 0.21, 0, "hd_pool_leg");
                box(x, y, CAB_LO - 0.035, 0.235, 0.03, 0.235, 0, "hd_pool_brass");
            }
        }
        // Kern (füllt den Korpus, damit an den Fugen nichts durchscheint) und Boden
        box(0, 0, mid, OUT_L - 0.04 - 2 * TAPER - 0.03, cabH, OUT_W - 0.04 - 2 * TAPER - 0.03, 0, "hd_pool_cab");
        // Wände: lackiertes Mahagoni, oben breiter als unten
        // so lang wie die Unterkante: unten bündig, oben decken die Eckkappen die Lücke
        double wl = OUT_L - 0.04 - 2 * TAPER, ww = OUT_W - 0.04 - 2 * TAPER;
        for (int s = -1; s <= 1; s += 2) {
            double oy = cabEdge(hoW, mid) - WALL / 2, ox = cabEdge(hoL, mid) - WALL / 2;
            lean(0, s * oy, mid, wl, slant, WALL, 0, s * tilt, "hd_pool_cab");
            lean(s * ox, 0, mid, WALL, slant, ww, s * tilt, 0, "hd_pool_cab");
            // Goldene Zierlinie oben um den ganzen Korpus
            double hz = CAB_HI - 0.05;
            lean(0, s * (cabEdge(hoW, hz) + 0.003), hz, wl - 0.06, 0.012, 0.006, 0, s * tilt, "hd_pool_brass");
            lean(s * (cabEdge(hoL, hz) + 0.003), 0, hz, 0.006, 0.012, ww - 0.06, s * tilt, 0, "hd_pool_brass");
            // Unten eine dunkle Sockelleiste mit Goldkante
            double hs = CAB_LO + 0.02;
            lean(0, s * (cabEdge(hoW, hs) - 0.005), hs, wl - 0.1, 0.04, 0.03, 0, s * tilt, "hd_pool_rail");
            lean(s * (cabEdge(hoL, hs) - 0.005), 0, hs, 0.03, 0.04, ww - 0.1, s * tilt, 0, "hd_pool_rail");
        }
        // Ecken: goldene Kappen über die ganze Korpushöhe, schräg nach außen wie die Wände, 4 mm vor der Wand
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                double x = sx * (cabEdge(hoL, mid) - 0.046), y = sy * (cabEdge(hoW, mid) - 0.046);
                lean(x, y, mid, 0.1, cabH / Math.cos(Math.atan(tilt * Math.sqrt(2))), 0.1, sx * tilt, sy * tilt, "hd_pool_brass");
            }
        }
        // Lange Seiten: je zwei dunkle Fenster mit Goldrahmen (wie die Schlitze im Bild)
        for (int s = -1; s <= 1; s += 2) {
            for (int k = -1; k <= 1; k += 2) {
                double hwin = mid - 0.01, oy = cabEdge(hoW, hwin);
                lean(k * 0.95, s * (oy + 0.004), hwin, 0.62, 0.13, 0.008, 0, s * tilt, "hd_pool_brass");
                lean(k * 0.95, s * (oy + 0.009), hwin, 0.56, 0.08, 0.008, 0, s * tilt, "hd_pool_hole");
            }
        }
        // Kopfseite: Kugelablage (dunkle Öffnung, goldene Leiste, auf der die versenkten Kugeln liegen)
        {
            double ho = TRAY_H + 0.03, ox = -cabEdge(hoL, ho);
            lean(ox - 0.004, 0, ho, 0.008, 0.17, 1.22, -tilt, 0, "hd_pool_brass");
            lean(ox - 0.009, 0, ho + 0.005, 0.008, 0.12, 1.14, -tilt, 0, "hd_pool_hole");
            double hl2 = CAB_LO + 0.07, lx = -cabEdge(hoL, hl2) - 0.045;
            box(lx, 0, hl2, 0.1, 0.025, 1.22, 0, "hd_pool_brass");
            box(lx - 0.048, 0, hl2 + 0.022, 0.012, 0.02, 1.22, 0, "hd_pool_brass");
        }
        // Fußseite: Chip-Einwurf (Goldplatte, dunkles Feld, drei Schieber)
        {
            double hc = mid + 0.02, ox = cabEdge(hoL, hc);
            lean(ox + 0.004, 0, hc, 0.008, 0.22, 0.42, tilt, 0, "hd_pool_brass");
            lean(ox + 0.009, 0, hc, 0.008, 0.17, 0.37, tilt, 0, "hd_pool_hole");
            for (int k = -1; k <= 1; k++) lean(ox + 0.016, k * 0.11, hc, 0.012, 0.11, 0.05, tilt, 0, "hd_pool_brass");
        }
        // Filz (Schieferplatte) bis unter die Banden: an den Taschen-Ecken zwischen Bandenende und Rahmen lag sonst kein Stoff
        box(0, 0, TOP - 0.035, L + 2 * CUSH, 0.07, W + 2 * CUSH, 0, "hd_pool_felt");
        // Banden zwischen den Taschen
        double cj = Pool8.CORNER_JAW, sj = Pool8.SIDE_JAW, ch = TOP + 0.015;
        for (int sy = -1; sy <= 1; sy += 2) {
            double seg = hl - cj - sj;
            box(-(sj + seg / 2), sy * (hw + CUSH / 2), ch, seg, 0.05, CUSH, 0, "hd_pool_cushion");
            box(sj + seg / 2, sy * (hw + CUSH / 2), ch, seg, 0.05, CUSH, 0, "hd_pool_cushion");
        }
        for (int sx = -1; sx <= 1; sx += 2) box(sx * (hl + CUSH / 2), 0, ch, CUSH, 0.05, W - 2 * cj, 0, "hd_pool_cushion");
        // Rahmen: dunkler Lack, außen eine goldene Linie oben und ein goldenes Band an der Kante
        double rh = TOP - 0.02, rt = 0.14, oy = hw + CUSH + RAIL / 2, ox = hl + CUSH + RAIL / 2;
        for (int s = -1; s <= 1; s += 2) {
            box(0, s * oy, rh, OUT_L, rt, RAIL, 0, "hd_pool_rail");
            box(s * ox, 0, rh, RAIL, rt, W + 2 * CUSH, 0, "hd_pool_rail");
            box(0, s * (hoW - 0.012), TOP + 0.052, OUT_L - 0.02, 0.006, 0.018, 0, "hd_pool_brass");
            box(s * (hoL - 0.012), 0, TOP + 0.052, 0.018, 0.006, OUT_W - 0.02, 0, "hd_pool_brass");
            box(0, s * (hoW + 0.004), TOP + 0.022, OUT_L, 0.026, 0.008, 0, "hd_pool_brass");
            box(s * (hoL + 0.004), 0, TOP + 0.022, 0.008, 0.026, OUT_W, 0, "hd_pool_brass");
        }
        // Rauten: je Hälfte der langen Bande drei, an den kurzen drei
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 1; k <= 3; k++) {
                double x = hl * k / 4;
                box(-x, s * oy, TOP + 0.052, 0.034, 0.006, 0.034, 45, "hd_pool_brass");
                box(x, s * oy, TOP + 0.052, 0.034, 0.006, 0.034, 45, "hd_pool_brass");
            }
            for (int k = -1; k <= 1; k++) box(s * ox, k * W / 4, TOP + 0.052, 0.034, 0.006, 0.034, 45, "hd_pool_brass");
        }
        // Taschen: goldene Eckkappen (L-förmig um die Ecke) und Mittelkappen, darauf das Loch. Der zweite Schenkel ist
        // 4 mm flacher und 2 mm schmaler: vorher lagen Ober- und Außenflächen beider Schenkel genau aufeinander und
        // flackerten (Z-Fighting, Besitzer 08.12.)
        double capH = TOP + 0.06, capT = 0.03;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                double a0 = hl - 0.07, a1 = hoL + 0.006, b0 = hw + CUSH, b1 = hoW + 0.006;
                box(sx * (a0 + a1) / 2, sy * (b0 + b1) / 2, capH, a1 - a0, capT, b1 - b0, 0, "hd_pool_brass");
                double c0 = hw - 0.07, c1 = hoW + 0.004, d0 = hl + CUSH, d1 = hoL + 0.004;
                box(sx * (d0 + d1) / 2, sy * (c0 + c1) / 2, capH - 0.002, d1 - d0, capT - 0.004, c1 - c0, 0, "hd_pool_brass");
            }
        }
        for (int sy = -1; sy <= 1; sy += 2) {
            double b0 = hw + CUSH, b1 = hoW + 0.006;
            box(0, sy * (b0 + b1) / 2, capH, 0.34, capT, b1 - b0, 0, "hd_pool_brass");
        }
        // Taschenloch: runde Scheibe auf dem Filz (Rahmen und Kappe decken den äußeren Teil ab) und auf der Kappe nur der
        // Teil, unter dem die Kappe liegt. Die Textur zeigt mit (+u, +v) nach außen; ItemDisplays drehen Modelle um 180°,
        // darum zeigt sie ohne Drehung zur Ecke (-x, -y).
        for (double[] pk : Pool8.POCKETS) {
            double d = 2 * pk[2] * 0.95 * 0.92;
            box(pk[0], pk[1], TOP + 0.002, d, 0.004, d, 0, "hd_pool_pocket");
            boolean corner = pk[0] != 0;
            double spin = corner ? (pk[0] < 0 ? (pk[1] < 0 ? 0 : 90) : (pk[1] > 0 ? 180 : -90)) : (pk[1] < 0 ? 0 : 180);
            box(pk[0], pk[1], capH + capT / 2 + 0.002, d, 0.004, d, spin, corner ? "hd_pool_pocket_corner" : "hd_pool_pocket_side");
        }
        // Schild über dem Tisch
        holo = center.getWorld().spawn(at(0, 0, TOP + 1.45), TextDisplay.class, e -> {
            e.setBillboard(Display.Billboard.CENTER);
            e.setBackgroundColor(Color.fromARGB(120, 12, 20, 14));
            e.setShadowed(true);
            e.setLineWidth(260);
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.8f, 0.8f, 0.8f), new Quaternionf()));
            mark(e, "holo");
        });
        // Klickflächen über dem Tisch (4 × 2)
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 2; j++) {
                Location l = at(-1.29 + i * 0.86, j == 0 ? -0.5 : 0.5, 0.05);
                l.getWorld().spawn(l, Interaction.class, e -> {
                    e.setInteractionWidth(0.98f);
                    e.setInteractionHeight((float) TOP + 0.12f);
                    e.setResponsive(true);
                    mark(e, "click");
                    e.getPersistentDataContainer().set(click, PersistentDataType.STRING, id);
                });
            }
        }
    }

    public void removeAll() {
        if (center.getWorld() == null) return;
        for (Entity e : parts()) e.remove();
        holo = null;
        shaft = butt = null;
        guide.clear();
        guideFor = null;
        guideKey = null;
        java.util.Arrays.fill(balls, null);
        java.util.Arrays.fill(sunk, false);
        java.util.Arrays.fill(tray, -1);
        trayNext = 0;
    }

    /** Alle Teile (für Abbau und Tests). */
    public List<Entity> parts() {
        List<Entity> l = new ArrayList<>();
        if (center.getWorld() == null) return l;
        for (Entity e : center.getWorld().getNearbyEntities(center, 4, 3, 4)) {
            String v = e.getPersistentDataContainer().get(tag, PersistentDataType.STRING);
            if (v != null && v.startsWith(id + ":")) l.add(e);
        }
        return l;
    }

    public void holo(Component text) {
        if (holo != null && holo.isValid()) holo.text(text);
    }

    // =================================================================================================================
    // Kugeln und Queue
    // =================================================================================================================

    /** Kugeln auf den Stand des Spiels bringen (null: alle weg). */
    public void balls(Pool8 g) {
        for (int n = 0; n < 16; n++) {
            Pool8.Ball b = g == null ? null : g.balls[n];
            ItemDisplay e = balls[n];
            if (b == null) {
                if (e != null) e.remove();
                balls[n] = null;
                sunk[n] = false;
                trayNext = 0;
                continue;
            }
            if (b.in) {
                long now = center.getWorld().getGameTime();
                if (e == null || !e.isValid()) {
                    // Tisch neu aufgebaut: versenkte Kugeln liegen gleich in der Ablage
                    if (n != 0) {
                        if (tray[n] < 0 || !sunk[n]) tray[n] = trayNext++;
                        balls[n] = spawnBall(n, trayAt(tray[n]));
                    }
                    sunk[n] = true;
                    sunkAt[n] = now - 100;
                    continue;
                }
                if (!sunk[n]) {
                    if (e != null && e.isValid()) sink(e, b);
                    sunk[n] = true;
                    sunkAt[n] = now;
                    tray[n] = -1;
                } else if (n != 0 && tray[n] < 0 && now - sunkAt[n] >= 8 && e != null && e.isValid()) {
                    // nach dem Fallen rollt sie in die Ablage an der Kopfseite
                    tray[n] = trayNext++;
                    toTray(e, tray[n]);
                }
                continue;
            }
            Location to = at(b.x, b.y, TOP + Pool8.R);
            if (e == null || !e.isValid() || sunk[n]) {
                if (e != null) e.remove();
                balls[n] = spawnBall(n, to);
                sunk[n] = false;
            } else if (e.getLocation().distanceSquared(to) > 1e-6) {
                e.teleport(to);
            }
        }
    }

    /** Kugel fällt in die Tasche: hinunter und klein. */
    private void sink(ItemDisplay e, Pool8.Ball b) {
        double[] pk = Pool8.POCKETS[Math.max(0, b.pocket)];
        e.teleport(at(pk[0], pk[1], TOP - 0.06));
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(6);
        e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0, 0, 0), new Quaternionf()));
    }

    private ItemDisplay spawnBall(int n, Location to) {
        return center.getWorld().spawn(to, ItemDisplay.class, d -> {
            d.setItemStack(model("bb_" + n));
            d.setBillboard(Display.Billboard.CENTER);
            d.setTeleportDuration(1);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(BALL_SCALE, BALL_SCALE, BALL_SCALE), new Quaternionf()));
            mark(d, "ball");
        });
    }

    /** Platz k in der Ablage (von links, eng wie in einer echten Rinne). */
    private Location trayAt(int k) {
        return at(-cabEdge(OUT_L / 2, TRAY_H) - 0.055, -0.52 + Math.min(14, k) * 0.075, TRAY_H);
    }

    /** Kugel rollt in die Ablage. */
    private void toTray(ItemDisplay e, int k) {
        e.teleport(trayAt(k));
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(4);
        e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                new Vector3f(BALL_SCALE, BALL_SCALE, BALL_SCALE), new Quaternionf()));
    }

    /** Queue hinter der weißen in Richtung (dx, dy), pull = Ausholen (0..1). */
    public void cue(Pool8 g, double dx, double dy, double pull) {
        Pool8.Ball c = g.cue();
        if (c.in) {
            hideCue();
            return;
        }
        Vector3f r = right(), n = front();
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) return;
        double wx = (r.x * dx + n.x * dy) / len, wz = (r.z * dx + n.z * dy) / len;
        double bx = -wx, bz = -wz;
        double ca = Math.cos(TILT), sa = Math.sin(TILT);
        Location ball = at(c.x, c.y, TOP + Pool8.R);
        double gap = 0.03 + pull * 0.22;
        Quaternionf q = new Quaternionf().rotateY((float) Math.atan2(-bz, bx)).rotateZ((float) TILT);
        shaft = place(shaft, ball, bx, bz, ca, sa, gap + SHAFT / 2, SHAFT, 0.018f, q, "hd_pool_cue");
        butt = place(butt, ball, bx, bz, ca, sa, gap + SHAFT + BUTT / 2, BUTT, 0.026f, q, "hd_pool_butt");
    }

    private ItemDisplay place(ItemDisplay e, Location ball, double bx, double bz, double ca, double sa, double along, double len,
                              float thick, Quaternionf q, String mat) {
        Location at = ball.clone().add(bx * ca * along, sa * along, bz * ca * along);
        Transformation tr = new Transformation(new Vector3f(), q, new Vector3f((float) len, thick, thick), new Quaternionf());
        if (e == null || !e.isValid()) {
            return center.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setItemStack(model("m_" + mat));
                d.setTeleportDuration(1);
                d.setTransformation(tr);
                mark(d, "cue");
            });
        }
        e.teleport(at);
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(1);
        e.setTransformation(tr);
        return e;
    }

    public void hideCue() {
        hideGuide();
        if (shaft != null) shaft.remove();
        if (butt != null) butt.remove();
        shaft = butt = null;
    }

    /**
     * Zielhilfe nur für den Schützen: weiße Linie von der Weißen bis zur Geisterkugel, ein Ring dort, wo die Weiße die
     * Kugel trifft, und eine gelbe Linie, wohin die getroffene Kugel läuft. Dünne leuchtende Block-Displays flach auf dem
     * Filz (vorher Staubpartikel, die flimmerten). Alle hängen an der Tischmitte, nur ihre Transformation ändert sich,
     * und nur wenn sich Ziel oder Weiße bewegen. Andere Spieler sehen sie nicht.
     */
    public void guide(Plugin plugin, Player p, Pool8 g, double dx, double dy) {
        Pool8.Ball c = g.cue();
        if (c.in || Math.hypot(dx, dy) < 1e-6) {
            hideGuide();
            return;
        }
        if (!p.getUniqueId().equals(guideFor) || guide.isEmpty() || !guide.get(0).isValid()) {
            hideGuide();
            guideFor = p.getUniqueId();
            Location at = at(0, 0, GUIDE_H);
            for (int i = 0; i < 2 + RING; i++) {
                Material mat = i == 1 ? Material.YELLOW_CONCRETE : Material.WHITE_CONCRETE;
                BlockDisplay d = center.getWorld().spawn(at, BlockDisplay.class, e -> {
                    e.setBlock(mat.createBlockData());
                    e.setBrightness(new Display.Brightness(15, 15));
                    e.setVisibleByDefault(false);
                    e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
                    mark(e, "guide");
                });
                p.showEntity(plugin, d);
                guide.add(d);
            }
        }
        double[] a = g.aim(dx, dy);
        double[] key = {c.x, c.y, a[0], a[1], a[2], a.length > 4 ? a[3] : 0, a.length > 4 ? a[4] : 0};
        if (java.util.Arrays.equals(key, guideKey)) return;
        guideKey = key;
        double lx = a[0] - c.x, ly = a[1] - c.y, len = Math.hypot(lx, ly);
        boolean hit = a[2] >= 0;
        if (len < 2 * Pool8.R) {
            seg(guide.get(0), 0, 0, 0, 0, 0);
        } else {
            double ux = lx / len, uy = ly / len, end = hit ? Pool8.R : 0;
            seg(guide.get(0), c.x + ux * Pool8.R, c.y + uy * Pool8.R, a[0] - ux * end, a[1] - uy * end, 0.008f);
        }
        if (hit) {
            Pool8.Ball o = g.balls[(int) a[2]];
            seg(guide.get(1), o.x + a[3] * Pool8.R, o.y + a[4] * Pool8.R, o.x + a[3] * 0.5, o.y + a[4] * 0.5, 0.008f);
            for (int i = 0; i < RING; i++) {
                double w0 = 2 * Math.PI * i / RING, w1 = 2 * Math.PI * (i + 1.08) / RING;
                seg(guide.get(2 + i), a[0] + Math.cos(w0) * Pool8.R, a[1] + Math.sin(w0) * Pool8.R,
                        a[0] + Math.cos(w1) * Pool8.R, a[1] + Math.sin(w1) * Pool8.R, 0.006f);
            }
        } else {
            for (int i = 1; i < guide.size(); i++) seg(guide.get(i), 0, 0, 0, 0, 0);
        }
    }

    public void hideGuide() {
        for (BlockDisplay d : guide) d.remove();
        guide.clear();
        guideFor = null;
        guideKey = null;
    }

    /** Flacher Streifen auf dem Filz von (x1, y1) nach (x2, y2), Breite w (0 = ausblenden). */
    private void seg(BlockDisplay d, double x1, double y1, double x2, double y2, float w) {
        double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy);
        Transformation tr;
        if (w <= 0 || len < 1e-4) {
            tr = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf());
        } else {
            Quaternionf q = turn().rotateY((float) Math.atan2(-dy, dx));
            Vector3f sc = new Vector3f((float) len, 0.002f, w);
            // Block-Displays beginnen an der Ecke (0, 0, 0): erst zentrieren, dann zur Mitte des Streifens schieben
            Vector3f t = new Vector3f(-sc.x / 2, -sc.y / 2, -sc.z / 2).rotate(q);
            Vector3f r = right(), n = front();
            double mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
            t.add((float) (r.x * mx + n.x * my), 0, (float) (r.z * mx + n.z * my));
            tr = new Transformation(t, q, sc, new Quaternionf());
        }
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(1);
        d.setTransformation(tr);
    }

    /** Weltort einer Kugel (für Klänge). */
    public Location spot(double x, double y) {
        return at(x, y, TOP + Pool8.R);
    }
}
