package de.kuby.kubyplugins.casino;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Billardtisch (8-Ball, 07.12.) aus Anzeigen: Nussholz-Beine und Zarge, grüner Filz, Banden, Nussholz-Rahmen mit
 * Goldkante und goldenen Rauten, sechs Taschen mit Leder-Beutel. Die Kugeln sind Bilder, die sich immer zur Kamera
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
    private ItemDisplay shaft, butt;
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

    public void build() {
        if (center.getWorld() == null) return;
        removeAll();
        double L = Pool8.L, W = Pool8.W, hl = L / 2, hw = W / 2;
        // Beine mit Goldfuß, Zarge
        double legH = TOP - 0.26;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                double x = sx * (hl - 0.22), y = sy * (hw - 0.14);
                box(x, y, legH / 2, 0.2, legH, 0.2, 0, "hd_walnut");
                box(x, y, 0.025, 0.26, 0.05, 0.26, 0, "hd_gold");
                box(x, y, legH - 0.06, 0.24, 0.04, 0.24, 0, "hd_gold");
            }
        }
        box(0, 0, TOP - 0.17, L + 0.24, 0.2, W + 0.24, 0, "hd_walnut");
        // Filz (Schieferplatte)
        box(0, 0, TOP - 0.035, L, 0.07, W, 0, "hd_pool_felt");
        // Banden zwischen den Taschen
        double cj = Pool8.CORNER_JAW, sj = Pool8.SIDE_JAW, ch = TOP + 0.015;
        for (int sy = -1; sy <= 1; sy += 2) {
            double seg = hl - cj - sj;
            box(-(sj + seg / 2), sy * (hw + CUSH / 2), ch, seg, 0.05, CUSH, 0, "hd_pool_cushion");
            box(sj + seg / 2, sy * (hw + CUSH / 2), ch, seg, 0.05, CUSH, 0, "hd_pool_cushion");
        }
        for (int sx = -1; sx <= 1; sx += 2) box(sx * (hl + CUSH / 2), 0, ch, CUSH, 0.05, W - 2 * cj, 0, "hd_pool_cushion");
        // Rahmen aus Nussholz mit Goldkante außen
        double rh = TOP - 0.02, rt = 0.14, oy = hw + CUSH + RAIL / 2, ox = hl + CUSH + RAIL / 2;
        for (int s = -1; s <= 1; s += 2) {
            box(0, s * oy, rh, OUT_L, rt, RAIL, 0, "hd_walnut");
            box(s * ox, 0, rh, RAIL, rt, W + 2 * CUSH, 0, "hd_walnut");
            box(0, s * (OUT_W / 2 - 0.012), TOP + 0.052, OUT_L - 0.02, 0.006, 0.018, 0, "hd_gold");
            box(s * (OUT_L / 2 - 0.012), 0, TOP + 0.052, 0.018, 0.006, OUT_W - 0.02, 0, "hd_gold");
        }
        // Rauten: je Hälfte der langen Bande drei, an den kurzen drei
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 1; k <= 3; k++) {
                double x = hl * k / 4;
                box(-x, s * oy, TOP + 0.052, 0.034, 0.006, 0.034, 45, "hd_gold");
                box(x, s * oy, TOP + 0.052, 0.034, 0.006, 0.034, 45, "hd_gold");
            }
            for (int k = -1; k <= 1; k++) box(s * ox, k * W / 4, TOP + 0.052, 0.034, 0.006, 0.034, 45, "hd_gold");
        }
        // Taschen: Loch im Filz und im Rahmen (Achteck aus zwei Quadraten), darunter der Lederbeutel
        for (double[] pk : Pool8.POCKETS) {
            double r = pk[2] * 1.05;
            for (double hh : new double[]{TOP + 0.002, TOP + 0.053}) {
                box(pk[0], pk[1], hh, 2 * r * 0.83, 0.004, 2 * r * 0.83, 0, "hd_pool_hole");
                box(pk[0], pk[1], hh, 2 * r * 0.83, 0.004, 2 * r * 0.83, 45, "hd_pool_hole");
            }
            double ux = Math.abs(pk[0]) > 0.1 ? Math.signum(pk[0]) * 0.1 : 0, uy = Math.signum(pk[1]) * 0.1;
            box(pk[0] + ux, pk[1] + uy, TOP - 0.17, 0.2, 0.16, 0.2, 0, "hd_pool_hole");
            box(pk[0] + ux, pk[1] + uy, TOP - 0.085, 0.22, 0.012, 0.22, 0, "hd_gold");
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
        java.util.Arrays.fill(balls, null);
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
                continue;
            }
            if (b.in) {
                if (e != null && e.isValid() && !sunk[n]) sink(e, b);
                sunk[n] = true;
                continue;
            }
            Location to = at(b.x, b.y, TOP + Pool8.R);
            if (e == null || !e.isValid() || sunk[n]) {
                if (e != null) e.remove();
                int k = n;
                balls[n] = center.getWorld().spawn(to, ItemDisplay.class, d -> {
                    d.setItemStack(model("bb_" + k));
                    d.setBillboard(Display.Billboard.CENTER);
                    d.setTeleportDuration(1);
                    d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                            new Vector3f(BALL_SCALE, BALL_SCALE, BALL_SCALE), new Quaternionf()));
                    mark(d, "ball");
                });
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
        if (shaft != null) shaft.remove();
        if (butt != null) butt.remove();
        shaft = butt = null;
    }

    /** Zielhilfe nur für den Schützen: Linie zur Geisterkugel, Kreis, Laufrichtung der getroffenen Kugel. */
    public void aimHelp(Player p, Pool8 g, double dx, double dy) {
        Pool8.Ball c = g.cue();
        if (c.in) return;
        double[] a = g.aim(dx, dy);
        double h = TOP + Pool8.R;
        double lx = a[0] - c.x, ly = a[1] - c.y, len = Math.hypot(lx, ly);
        Particle.DustOptions white = new Particle.DustOptions(Color.fromRGB(240, 240, 230), 0.4f);
        for (double t = 0.08; t < len; t += 0.08) {
            p.spawnParticle(Particle.DUST, at(c.x + lx * t / len, c.y + ly * t / len, h), 1, 0, 0, 0, 0, white);
        }
        if (a[2] < 0) return;
        for (int i = 0; i < 10; i++) {
            double w = i * Math.PI / 5;
            p.spawnParticle(Particle.DUST, at(a[0] + Math.cos(w) * Pool8.R, a[1] + Math.sin(w) * Pool8.R, h), 1, 0, 0, 0, 0, white);
        }
        Pool8.Ball o = g.balls[(int) a[2]];
        Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(250, 210, 90), 0.4f);
        for (double t = 0.08; t < 0.45; t += 0.07) {
            p.spawnParticle(Particle.DUST, at(o.x + a[3] * t, o.y + a[4] * t, h), 1, 0, 0, 0, 0, gold);
        }
    }

    /** Weltort einer Kugel (für Klänge). */
    public Location spot(double x, double y) {
        return at(x, y, TOP + Pool8.R);
    }
}
