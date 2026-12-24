package de.kuby.kubyplugins.casino;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Ein Slot-Automat aus Anzeigen vor einem gebauten Gehäuse (wie im Clip): drei weiße Walzen als Trommeln aus fünf
 * Flächen (drei mit Symbol), dunkle Stege, goldene Leisten oben und unten, orange Pfeile an der Gewinnlinie. Auf dem
 * Pult davor: Hebel auf Steinsockel links, schwarzer Einsatzknopf rechts, flache Einsatz-Anzeige, vorn am Pult das
 * Schild mit dem Gewinnplan. Darüber das Hologramm, davor ein Hocker.
 *
 * <p>Lage: center = Mitte des Walzenfensters an der Wand (Pult-Oberkante 0,5 darunter), front zeigt zum Spieler,
 * desk = Tiefe des Pults in Blöcken (0 = kein Pult), stool = Hocker (Boden).
 */
public final class SlotMachine {

    /** Früchte-Klassik (für ältere Aufrufer); die Symbole eines Automaten kommen aus seinem Thema ({@link #theme()}). */
    public static final String[] SYMBOLS = SlotTheme.FRUCHT.symbols;
    /** Kacheln je Walze (Trommel aus 10 Symbolen, 36° je Kachel). */
    public static final int FACES = 10;
    /** Reihenfolge der Symbole auf den drei Walzen (jede Walze anders, jedes Symbol genau einmal). */
    private static final int[][] STRIPS = {
            {0, 3, 9, 1, 6, 2, 8, 4, 7, 5},
            {9, 0, 5, 2, 7, 1, 4, 8, 3, 6},
            {2, 6, 0, 8, 3, 9, 5, 1, 7, 4}};

    public final String id;
    private final NamespacedKey tag;
    private final NamespacedKey click;
    private final Location center;
    private final Location stool;
    private final float frontYaw;
    private final double width;
    private final int desk;

    /** Stil: "klassik" (Nussholz, Gold, Kirschen), "gold" (Goldrausch), "neon" (Neon 7), "ozean" (Tiefsee) oder
     * "vulkan" (Obsidian und Lava). */
    private final String style;
    /** Symbole, Walzenfarbe und Gewinntabelle (v2.05: je Automat eigenes Thema). */
    private final SlotTheme theme;
    private final java.util.List<ItemDisplay> lights = new java.util.ArrayList<>();
    /** Walzen: je 10 Kacheln, alle mit ihrer Mitte auf der Walzenachse (drehen auf dem Kreis). */
    private final ItemDisplay[][] reels = new ItemDisplay[3][FACES];
    private final double[] reelAngle = new double[3];
    private final boolean[] reelBlur = new boolean[3];
    /** Alle Anzeigen des Automaten (zum Wackeln). */
    private final java.util.List<Display> parts = new java.util.ArrayList<>();
    private TextDisplay panel;
    private TextDisplay holo;
    /** Seitenarm: Stange und Kugel drehen um den Drehpunkt außen rechts am Gehäuse (Achse: rechts). */
    private final java.util.List<ItemDisplay> arm = new java.util.ArrayList<>();
    private final java.util.List<Vector3f[]> armShape = new java.util.ArrayList<>();
    private ArmorStand seat;

    public SlotMachine(String id, Location center, float frontYaw, double width, int desk, Location stool, NamespacedKey tag,
                       NamespacedKey click) {
        this(id, center, frontYaw, width, desk, stool, tag, click, "klassik");
    }

    public SlotMachine(String id, Location center, float frontYaw, double width, int desk, Location stool, NamespacedKey tag,
                       NamespacedKey click, String style) {
        this(id, center, frontYaw, width, desk, stool, tag, click, style, null);
    }

    public SlotMachine(String id, Location center, float frontYaw, double width, int desk, Location stool, NamespacedKey tag,
                       NamespacedKey click, String style, SlotTheme theme) {
        this.style = style == null ? "klassik" : style;
        this.theme = theme == null ? SlotTheme.forStyle(this.style) : theme;
        this.id = id;
        this.center = center.clone();
        this.frontYaw = frontYaw;
        this.width = width;
        this.desk = desk;
        this.stool = stool == null ? null : stool.clone();
        this.tag = tag;
        this.click = click;
    }

    public Location center() {
        return center.clone();
    }

    public Location stool() {
        return stool == null ? null : stool.clone();
    }

    public float frontYaw() {
        return frontYaw;
    }

    public double width() {
        return width;
    }

    public String style() {
        return style;
    }

    public SlotTheme theme() {
        return theme;
    }

    public int desk() {
        return desk;
    }

    private Vector3f front() {
        double r = Math.toRadians(frontYaw);
        return new Vector3f((float) -Math.sin(r), 0, (float) Math.cos(r));
    }

    /** Rechts aus Sicht des Spielers, der auf den Automaten schaut. */
    private Vector3f right() {
        Vector3f n = front();
        return new Vector3f(n.z, 0, -n.x);
    }

    private Location off(double r, double up, double f) {
        Vector3f rr = right(), n = front();
        return center.clone().add(rr.x * r + n.x * f, up, rr.z * r + n.z * f);
    }

    private float faceAngle() {
        Vector3f n = front();
        return (float) Math.atan2(n.x, n.z);
    }

    /** Abstand der Walzen (Mitte zu Mitte). */
    private double pitch() {
        return width / 3;
    }

    /** Radius der Walzen-Trommel. */
    private double radius() {
        return Math.min(0.45, pitch() * 0.5);
    }

    /** Pult-Oberkante relativ zur Fenstermitte. */
    private static final double DESK_TOP = -0.5;

    private static ItemStack model(String name) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        meta.setItemModel(new NamespacedKey("kuby", "casino/" + name));
        it.setItemMeta(meta);
        return it;
    }

    private void mark(Entity e, String role) {
        if (e instanceof Display d) parts.add(d);
        e.setPersistent(false);
        e.getPersistentDataContainer().set(tag, PersistentDataType.STRING, id + ":" + role);
    }

    private ItemDisplay box(Location c, Quaternionf q, float w, float h, float d, String material) {
        return c.getWorld().spawn(c, ItemDisplay.class, e -> {
            e.setItemStack(model("m_" + material));
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(q), new Vector3f(w, h, d), new Quaternionf()));
            mark(e, "static");
        });
    }

    private void interaction(Location at, float w, float h, String what) {
        at.getWorld().spawn(at, Interaction.class, e -> {
            e.setInteractionWidth(w);
            e.setInteractionHeight(h);
            e.setResponsive(true);
            mark(e, "click");
            e.getPersistentDataContainer().set(click, PersistentDataType.STRING, id + ":" + what);
        });
    }

    // =================================================================================================================
    // Aufbau
    // =================================================================================================================

    public void build(String[][] start) {
        if (center.getWorld() == null) return;
        removeAll();
        double s = pitch();
        double rad = radius();
        double apothem = rad * Math.cos(Math.toRadians(18));
        float chord = (float) (2 * rad * Math.sin(Math.toRadians(18)) * 1.03);
        float rw = (float) (s - 0.08);
        float symScale = (float) Math.min(0.3, chord * 0.86);
        Quaternionf face = new Quaternionf().rotateY(faceAngle());
        parts.clear();
        lights.clear();
        for (int i = 0; i < 3; i++) {
            Location axis = off((i - 1) * s, 0, 0);
            for (int k = 0; k < FACES; k++) {
                String sym = theme.symbols[STRIPS[i][k]];
                int col = i, fk = k;
                reels[i][k] = center.getWorld().spawn(axis, ItemDisplay.class, e -> {
                    e.setItemStack(model("sr_" + sym));
                    e.setInterpolationDuration(1);
                    mark(e, "reel:" + col + ":" + fk);
                });
            }
            reelBlur[i] = false;
            String mid = start == null ? theme.symbols[STRIPS[i][0]] : start[i][1];
            reel(i, stopAngle(i, mid), false, 0);
        }
        // Stege zwischen den Walzen, Leisten oben und unten
        float depth = (float) (rad * 0.92);
        // Rückseite 2 mm vor der der Leisten (lag in derselben Ebene, v2.04)
        for (int i = 0; i < 2; i++) box(off((i - 0.5) * s, 0, depth / 2 + 0.002), face, 0.06f, (float) (2 * rad + 0.04), depth, "black");
        float barW = (float) (3 * s + 0.12);
        box(off(0, rad + 0.035, (rad + 0.1) / 2), face, barW, 0.05f, (float) (rad + 0.1), "gold");
        box(off(0, -rad - 0.035, (rad + 0.1) / 2), face, barW, 0.05f, (float) (rad + 0.1), "gold");
        // Pfeile an der Gewinnlinie
        for (int side = -1; side <= 1; side += 2) {
            Location al = off(side * (1.5 * s + 0.05), -0.07, rad + 0.03);
            String arrow = side < 0 ? "▶" : "◀";
            al.getWorld().spawn(al, TextDisplay.class, e -> {
                e.text(Component.text(arrow, TextColor.color(0xF89A1C)));
                e.setBillboard(Display.Billboard.FIXED);
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setShadowed(false);
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(face), new Vector3f(0.55f, 0.55f, 0.55f),
                        new Quaternionf()));
                mark(e, "static");
            });
        }
        // Pult: Einsatz-Anzeige flach vorn, Hebel links, Knopf rechts
        double front = desk > 0 ? Math.max(rad + 0.4, desk - 0.08) : rad + 0.5;
        // über der Pultplatte (Oberkante DESK_TOP + 0,019): bei + 0,012 steckte die vordere Hälfte mit der Zahlenreihe in
        // der Platte (Besitzer 07.12.: „Einsatz-Anzeige hängt bei jeder Slot-Maschine in der Grafik“)
        Location pl = off(0, DESK_TOP + 0.026, front);
        panel = pl.getWorld().spawn(pl, TextDisplay.class, e -> {
            e.setBillboard(Display.Billboard.FIXED);
            e.setBackgroundColor(Color.fromARGB(225, 10, 24, 28));
            e.setShadowed(false);
            e.setLineWidth(220);
            // liegt fast flach, Oberkante zur Wand
            Quaternionf q = new Quaternionf(face).rotateX((float) Math.toRadians(-78));
            e.setTransformation(new Transformation(new Vector3f(), q, new Vector3f(0.3f, 0.3f, 0.3f), new Quaternionf()));
            mark(e, "panel");
        });
        interaction(off(0, DESK_TOP - 0.02, front - 0.1), 0.4f, 0.08f, "panel");
        double ctrl = rad + 0.26;
        sideArm(face, s, rad);
        Location bt = off(1.5 * s - 0.17, DESK_TOP + 0.05, ctrl);
        box(bt, face, 0.3f, 0.1f, 0.24f, "black");
        box(bt.clone().add(0, 0.065, 0), face, 0.17f, 0.04f, 0.13f, "screen");
        interaction(bt.clone().add(0, -0.05, 0), 0.32f, 0.2f, "button");
        // Schild vorn am Pult (Gewinnplan), auch am eigenen Pult ohne gebaute Blöcke
        double dd = deskDepth();
        {
            Location sl = off(0, DESK_TOP - 0.5, dd + 0.02);
            box(sl, face, (float) Math.min(1.2, 3 * s * 0.45), 0.42f, 0.04f,
                    style.equals("gold") ? "hd_gold" : style.equals("neon") || style.equals("ozean") ? "hd_neon_cyan"
                            : style.equals("vulkan") ? "hd_lava" : "rack");
            box(sl.clone().add(0, 0, 0), face, (float) Math.min(1.12, 3 * s * 0.45 - 0.08), 0.34f, 0.05f,
                    style.equals("gold") ? "hd_dark" : style.equals("neon") ? "hd_purple" : style.equals("ozean") ? "hd_ocean"
                            : style.equals("vulkan") ? "hd_obsidian" : "wood");
            Vector3f n = front();
            interaction(sl.clone().add(n.x * 0.1, -0.25, n.z * 0.1), 0.5f, 0.5f, "sign");
        }
        // Hologramm über dem Dach
        Location hl = off(0, rad + 1.6, Math.max(0.5, front * 0.6));
        holo = hl.getWorld().spawn(hl, TextDisplay.class, e -> {
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            e.setShadowed(true);
            e.setLineWidth(300);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.6f, 0.6f, 0.6f),
                    new Quaternionf()));
            mark(e, "holo");
        });
        // Hocker
        if (stool != null) {
            Quaternionf sq = new Quaternionf().rotateY(faceAngle());
            String leg = style.equals("gold") || style.equals("ozean") || style.equals("klassik") ? "hd_gold"
                    : style.equals("neon") || style.equals("vulkan") ? "hd_dark" : "white";
            String top = style.equals("gold") || style.equals("klassik") ? "hd_velvet" : style.equals("neon") ? "hd_purple"
                    : style.equals("ozean") ? "hd_ocean" : style.equals("vulkan") ? "hd_obsidian" : "white";
            box(stool.clone().add(0, 0.03, 0), sq, 0.42f, 0.06f, 0.42f, leg);
            box(stool.clone().add(0, 0.33, 0), sq, 0.12f, 0.56f, 0.12f, leg);
            box(stool.clone().add(0, 0.64, 0), sq, 0.5f, 0.1f, 0.5f, top);
            if (style.equals("neon")) lights.add(box(stool.clone().add(0, 0.585, 0), sq, 0.52f, 0.02f, 0.52f, "hd_neon_cyan"));
            if (style.equals("vulkan")) lights.add(box(stool.clone().add(0, 0.585, 0), sq, 0.52f, 0.02f, 0.52f, "hd_lava"));
            interaction(stool.clone(), 0.6f, 0.75f, "seat");
        }
        // Gehäuse mit Unterbau bei allen Stilen (07.12.: „bei den Slots fehlt der komplette Außenkörper“, auch Klassik)
        cabinet(face, s, rad);
    }

    /** Pult-Tiefe: die gebauten Pult-Blöcke, ohne sie (frei aufgestellt) das eigene Pult bis vor die Anzeige. */
    private double deskDepth() {
        return desk > 0 ? desk : freeDeskDepth(width);
    }

    /** Tiefe des eigenen Pults ohne gebaute Pult-Blöcke (Anzeige liegt bei Radius + 0,5, davor 0,16 Rand). */
    public static double freeDeskDepth(double width) {
        double rad = Math.min(0.45, width / 3 * 0.5);
        return Math.ceil((rad + 0.5 + 0.16) * 10) / 10.0;
    }

    /** Boden unter dem Automaten: Höhe des Hockers, sonst ein Block unter der Pultkante. */
    private double floorY() {
        double fy = stool != null ? stool.getY() : center.getY() + DESK_TOP - 1;
        return Math.max(center.getY() + DESK_TOP - 3, Math.min(center.getY() + DESK_TOP - 0.3, fy));
    }

    /**
     * Eigenes Gehäuse aller Stile: Seitensäulen, Rückwand, Dach, Leuchtschild oben, Zierleisten (leuchten beim Drehen),
     * Pultplatte, Pultfront und Unterbau bis zum Boden, hinten geschlossen. Steht damit auch frei im Raum.
     */
    private void cabinet(Quaternionf face, double s, double rad) {
        boolean gold = style.equals("gold");
        boolean ozean = style.equals("ozean");
        boolean klassik = style.equals("klassik");
        boolean vulkan = style.equals("vulkan");
        String body = gold ? "hd_dark" : ozean ? "hd_ocean" : klassik ? "hd_walnut" : vulkan ? "hd_obsidian" : "hd_purple";
        String trim = gold || klassik ? "hd_gold" : ozean ? "hd_neon_cyan" : vulkan ? "hd_lava" : "hd_neon_pink";
        String trim2 = gold || ozean || klassik ? "hd_gold" : vulkan ? "hd_lava" : "hd_neon_cyan";
        double W = 3 * s + 0.16;
        double colW = 0.16;
        double top = rad + 0.25;
        double depth = Math.max(rad + 0.12, 0.5);
        // Rückwand hinter den Walzen
        box(off(0, 0.0, -0.06), face, (float) W, (float) (2 * rad + 0.3), 0.06f, body);
        // Seitensäulen von der Pultplatte bis über das Fenster
        double colH = top - DESK_TOP + 0.1;
        for (int side = -1; side <= 1; side += 2) {
            double x = side * (W / 2 + colW / 2);
            box(off(x, DESK_TOP + colH / 2, depth / 2 - 0.05), face, (float) colW, (float) colH, (float) depth, body);
            // Leuchtleiste vorn an der Säule
            lights.add(box(off(x, DESK_TOP + colH / 2, depth - 0.04), face, 0.05f, (float) (colH - 0.1), 0.03f, side < 0 ? trim : trim2));
        }
        // Dach über dem Fenster und Zierleiste darunter
        // Dach 2 mm größer als die Säulen außen: gleiche Seitenflächen flackerten (v2.04)
        box(off(0, top + 0.06, depth / 2 - 0.05), face, (float) (W + 2 * colW + 0.004), 0.12f, (float) depth + 0.004f, body);
        lights.add(box(off(0, top - 0.01, depth - 0.03), face, (float) (W + 2 * colW), 0.03f, 0.03f, trim2));
        // Leuchtschild über dem Dach (senkrecht, Vorderseite zum Spieler)
        double signW = W + 2 * colW;
        double signH = signW * 6 / 16.0;
        Quaternionf upright = new Quaternionf(face).rotateX((float) Math.toRadians(90)).rotateY((float) Math.PI);
        ItemDisplay sign = center.getWorld().spawn(off(0, top + 0.12 + signH / 2, depth / 2), ItemDisplay.class, e -> {
            e.setItemStack(model("sl_" + style + "_top"));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setTransformation(new Transformation(new Vector3f(), upright, new Vector3f((float) signW, 1f, (float) signW), new Quaternionf()));
            e.setBrightness(new Display.Brightness(15, 15));
            mark(e, "static");
        });
        lights.add(sign);
        box(off(0, top + 0.12 + signH / 2, depth / 2 - 0.04), face, (float) signW, (float) signH, 0.05f, body);
        lights.add(box(off(0, top + 0.13 + signH, depth / 2), face, (float) signW + 0.004f, 0.03f, 0.08f, trim));
        float fullW = (float) (W + 2 * colW + 0.004);
        double floorRel = floorY() + 0.002 - center.getY();
        // Rückwand über die ganze Höhe (Boden bis Schild) hinter der alten Rückwand: vor einer Wand steckt sie in der
        // Wand, frei aufgestellt schließt sie den Automaten hinten
        double backTop = top + 0.12 + signH;
        box(off(0, (floorRel + backTop) / 2, -0.07), face, fullW, (float) (backTop - floorRel), 0.06f, body);
        // Pultplatte, Unterbau und Pultfront
        {
            double d = deskDepth();
            // Unterbau vom Boden bis knapp unter die Pultplatte, 2 mm vor den gebauten Pult-Blöcken
            double lowH = DESK_TOP - 0.003 - floorRel;
            if (lowH > 0.05) {
                double z0 = -0.04, z1 = d + 0.022;
                // seitlich 2 mm über die gebauten Pult-Blöcke hinaus: sonst steckten die Seitenteile in den Blöcken und
                // von der Seite sah man nur Deepslate (Besitzer 07.12.: „fehlende Seitenteile am unteren Teil“)
                double hl = deskSide(-1, fullW / 2.0, floorRel, d), hr = deskSide(1, fullW / 2.0, floorRel, d);
                box(off((hr - hl) / 2, floorRel + lowH / 2, (z0 + z1) / 2), face, (float) (hl + hr), (float) lowH,
                        (float) (z1 - z0), body);
            }
            // Pultplatte 2 mm breiter und 1,2 mm tiefer: Unterkante lag bündig mit Säulen, Hebel- und Knopfsockel (v2.04)
            box(off(0, DESK_TOP + 0.01 - 0.0012, d / 2 + 0.02), face, (float) (W + 2 * colW + 0.004), 0.02f, (float) d, body);
            lights.add(box(off(0, DESK_TOP + 0.025, d + 0.02), face, (float) (W + 2 * colW), 0.03f, 0.03f, trim));
            Quaternionf frontQ = new Quaternionf(face).rotateX((float) Math.toRadians(90)).rotateY((float) Math.PI);
            float fw = (float) (W + 2 * colW);
            center.getWorld().spawn(off(0, DESK_TOP - 0.5, d + 0.03), ItemDisplay.class, e -> {
                e.setItemStack(model("sl_" + style + "_front"));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                // Fläche 16 x 8: Breite fw, Höhe fw / 2 -> auf 0,96 Höhe begrenzen
                float sc = Math.min(fw, 1.9f);
                e.setTransformation(new Transformation(new Vector3f(), frontQ, new Vector3f(fw, 1f, sc), new Quaternionf()));
                mark(e, "static");
            });
        }
        for (ItemDisplay l : lights) l.setBrightness(new Display.Brightness(15, 15));
    }

    /**
     * Halbe Breite des Unterbaus nach links (-1) oder rechts (1): mindestens {@code half}; stehen unter der Kante
     * feste Blöcke (gebautes Pult, auch breiter als der Automat), bis 2 mm über die Außenseite des letzten Blocks ohne
     * Lücke, höchstens 2 Blöcke mehr. Tastet alle Höhen vom Boden bis unter die Pultplatte und die ganze Pulttiefe ab,
     * unabhängig davon, ob beim Aufstellen ein Pult erkannt wurde (Besitzer 07.12.: Seiten fehlten immer noch).
     */
    private double deskSide(int side, double half, double floorRel, double depthF) {
        if (center.getWorld() == null) return half;
        Vector3f rr = right();
        double best = half;
        for (double up = floorRel + 0.25; up < DESK_TOP - 0.05; up += 0.5) {
            for (double f = 0.1; f < depthF; f += 0.4) {
                double t = half - 0.02;
                int guard = 0;
                while (t < half + 2 && guard++ < 6) {
                    org.bukkit.block.Block b = off(side * t, up, f).getBlock();
                    if (!b.getType().isSolid()) break;
                    double ext = t;
                    for (int cx = 0; cx <= 1; cx++) {
                        for (int cz = 0; cz <= 1; cz++) {
                            double lat = (b.getX() + cx - center.getX()) * rr.x + (b.getZ() + cz - center.getZ()) * rr.z;
                            ext = Math.max(ext, side * lat);
                        }
                    }
                    best = Math.max(best, ext + 0.002);
                    if (ext <= t + 1e-3) break;
                    t = ext + 0.05;
                }
            }
        }
        return Math.min(best, half + 2);
    }

    public void removeAll() {
        if (center.getWorld() == null) return;
        for (Entity e : center.getWorld().getNearbyEntities(center, 4, 4, 4)) {
            String v = e.getPersistentDataContainer().get(tag, PersistentDataType.STRING);
            if (v != null && v.startsWith(id + ":")) {
                if (e instanceof ArmorStand a) a.eject();
                e.remove();
            }
        }
        seat = null;
    }

    public boolean ready() {
        return panel != null && panel.isValid();
    }

    // =================================================================================================================
    // Anzeige
    // =================================================================================================================

    // ---------- Walzen ----------

    /** Symbol auf Kachel k der Walze i. */
    public String symbolAt(int reel, int k) {
        return theme.symbols[STRIPS[reel][((k % FACES) + FACES) % FACES]];
    }

    /** Walzenwinkel, bei dem sym genau auf der Gewinnlinie steht (Kachel k bei θ + 36k = 0). */
    public double stopAngle(int reel, String sym) {
        for (int k = 0; k < FACES; k++) if (symbolAt(reel, k).equals(sym)) return -36.0 * k;
        return 0;
    }

    /** Was die Walze bei diesem Winkel oben, in der Mitte und unten zeigt. */
    public String[] visible(int reel, double angle) {
        int mid = (int) Math.round(-angle / 36.0);
        return new String[]{symbolAt(reel, mid - 1), symbolAt(reel, mid), symbolAt(reel, mid + 1)};
    }

    public double reelAngle(int reel) {
        return reelAngle[reel];
    }

    /**
     * Walze i auf Winkel angle (Grad; kleiner = Symbole wandern nach unten) stellen, interp = Überblendung in Ticks.
     * Bei hoher Geschwindigkeit zeigen die Kacheln die verwischten Symbole.
     */
    public void reel(int i, double angle, boolean blur, int interp) {
        reelAngle[i] = angle;
        double rad = radius();
        float rw = (float) (pitch() - 0.08);
        float sc = (float) (2 * rad);
        Quaternionf face = new Quaternionf().rotateY(faceAngle());
        boolean swap = blur != reelBlur[i];
        reelBlur[i] = blur;
        for (int k = 0; k < FACES; k++) {
            ItemDisplay d = reels[i][k];
            if (d == null || !d.isValid()) continue;
            double a = Math.toRadians(angle + 36.0 * k);
            // Kachel zeigt nach (hoch sin a, vor cos a); das Modell liegt bei +Z, die Anzeige dreht es um 180°
            Quaternionf q = new Quaternionf(face).rotateX((float) -a).rotateY((float) Math.PI);
            if (swap) d.setItemStack(model("sr_" + symbolAt(i, k) + (blur ? "_blur" : "")));
            // jede zweite Kachel 2,4 mm schmaler (je Seite 1,2 mm): die Stirnseiten liegen sonst in einer Ebene und
            // überlappen (v2.04). Fester Abstand statt 0,15 %: beim kleinen Automaten war der Versatz zu klein (v2.05)
            d.setTransformation(new Transformation(new Vector3f(), q, new Vector3f(k % 2 == 0 ? rw : rw - 0.0024f, sc, sc), new Quaternionf()));
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(interp);
        }
    }

    /** Für die Kamera: Mitte der Vorderseite von Walze i, ihre Blickrichtung (zum Spieler) und oben. */
    public Location reelFront(int i) {
        Location l = off((i - 1) * pitch(), 0, radius());
        l.setYaw(frontYaw);
        return l;
    }

    public org.bukkit.util.Vector frontVector() {
        Vector3f n = front();
        return new org.bukkit.util.Vector(n.x, 0, n.z);
    }

    private final java.util.Map<Display, Location> shakeRest = new java.util.HashMap<>();
    private int shakeRuns;

    /**
     * Gehäuse wackeln lassen (Rumpeln beim Gewinn, kurzer Ruck beim Einrasten): alle Anzeigen springen um ihre
     * Ruheposition, die Stärke klingt ab. amp in Blöcken.
     */
    public void shake(org.bukkit.plugin.Plugin plugin, int ticks, double amp) {
        // Ruheposition nur merken, wenn gerade nichts wackelt: ein zweites Wackeln nahm sonst die verschobene Lage
        // als Ruhelage, die Teile wanderten dauerhaft
        if (shakeRuns == 0) {
            shakeRest.clear();
            for (Display d : parts) if (d.isValid()) shakeRest.put(d, d.getLocation());
        }
        shakeRuns++;
        java.util.Map<Display, Location> base = shakeRest;
        java.util.Random rnd = new java.util.Random();
        for (int t = 0; t <= ticks; t++) {
            final int tt = t;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                double k = tt >= ticks ? 0 : amp * (1 - tt / (double) ticks);
                double dx = (rnd.nextDouble() * 2 - 1) * k, dy = (rnd.nextDouble() * 2 - 1) * k * 0.6, dz = (rnd.nextDouble() * 2 - 1) * k;
                for (var e : base.entrySet()) {
                    Display d = e.getKey();
                    if (!d.isValid()) continue;
                    d.setTeleportDuration(1);
                    d.teleport(e.getValue().clone().add(dx, dy, dz));
                }
                if (tt >= ticks) shakeRuns = Math.max(0, shakeRuns - 1);
            }, t);
        }
    }

    /** Münzregen: Münzen schießen aus dem Automaten und fallen rundherum (nicht aufhebbar, verschwinden wieder). */
    public void coinBurst(org.bukkit.plugin.Plugin plugin, int count) {
        Location from = effectLocation();
        java.util.Random rnd = new java.util.Random();
        Vector3f n = front();
        for (int i = 0; i < count; i++) {
            final int delay = i / 6;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (from.getWorld() == null) return;
                org.bukkit.entity.Item it = from.getWorld().dropItem(from, model(rnd.nextInt(4) == 0 ? "slot_chip" : "slot_coin"), e -> {
                    e.setPickupDelay(Integer.MAX_VALUE);
                    e.setCanMobPickup(false);
                    e.setPersistent(false);
                    e.setInvulnerable(true);
                    double side = (rnd.nextDouble() * 2 - 1) * 0.35, up = 0.35 + rnd.nextDouble() * 0.35, out = 0.05 + rnd.nextDouble() * 0.25;
                    Vector3f r = right();
                    e.setVelocity(new org.bukkit.util.Vector(r.x * side + n.x * out, up, r.z * side + n.z * out));
                });
                plugin.getServer().getScheduler().runTaskLater(plugin, it::remove, 50L + rnd.nextInt(30));
            }, delay);
        }
    }

    public void panel(long[] levels, int selected) {
        if (panel == null || !panel.isValid()) return;
        TextComponent.Builder b = Component.text();
        b.append(Component.text("ᴇɪɴꜱᴀᴛᴢ", NamedTextColor.GRAY)).append(Component.newline());
        for (int i = 0; i < levels.length; i++) {
            if (i > 0) b.append(Component.text("  "));
            String v = levels[i] >= 1000 ? (levels[i] / 1000) + "k" : String.valueOf(levels[i]);
            if (i == selected) {
                b.append(Component.text("▸" + v + "◂", TextColor.color(0xF6E23A)).decorate(TextDecoration.BOLD));
            } else {
                b.append(Component.text(v, TextColor.color(0xC8CCD0)));
            }
        }
        panel.text(b.build());
    }

    public void holo(long jackpot, long min, long max) {
        if (holo == null || !holo.isValid()) return;
        Key chip = Key.key("kuby", "k/i-5");
        TextComponent.Builder b = Component.text();
        b.append(Component.text(String.valueOf(de.kuby.kubyplugins.ui.KitData.SmallIcon.C_RED.c)).font(chip).color(NamedTextColor.WHITE));
        String title = " " + theme.title + " ";
        int tcol = theme == SlotTheme.GOLD ? 0xF2C23A : theme == SlotTheme.NEON ? 0xFF4FA8 : theme == SlotTheme.OZEAN ? 0x3EC4E4 : 0xF0303E;
        b.append(Component.text(de.kuby.kubyplugins.ui.Canvas.titleChars(title, false)).font(Key.key("kuby", "title"))
                .color(TextColor.color(tcol)));
        b.append(Component.text(String.valueOf(de.kuby.kubyplugins.ui.KitData.SmallIcon.C_RED.c)).font(chip).color(NamedTextColor.WHITE));
        // Der Titel-Font ist 23 px hoch (Grundlinie bei 15): eine Leerzeile, damit er nicht in die Jackpot-Zeile ragt
        b.append(Component.newline()).append(Component.newline());
        b.append(Component.text("Jackpot ", NamedTextColor.GRAY)).append(Component.text(CasinoText.num(jackpot), NamedTextColor.YELLOW)
                .decorate(TextDecoration.BOLD)).append(Component.text(" Chips", NamedTextColor.YELLOW)).append(Component.newline());
        b.append(Component.text("Einsatz " + CasinoText.num(min) + " bis " + CasinoText.num(max), NamedTextColor.WHITE)).append(Component.newline());
        b.append(Component.text("➜ ", NamedTextColor.YELLOW)).append(Component.text("Hebel ziehen", NamedTextColor.WHITE)).append(Component.newline());
        b.append(Component.text("Gewinnplan: Schleichen + Schild", NamedTextColor.GRAY)).append(Component.newline());
        b.append(Component.text("anklicken", NamedTextColor.GRAY));
        holo.text(b.build());
    }

    /** Hebel nach unten (gezogen) oder oben. */
    /** Seitenarm ziehen (nach vorn unten zum Spieler) oder zurückfedern lassen, weich interpoliert. */
    public void lever(boolean pulled) {
        Quaternionf q = armRotation(pulled);
        for (int k = 0; k < arm.size(); k++) {
            ItemDisplay e = arm.get(k);
            if (!e.isValid()) continue;
            Vector3f[] sh = armShape.get(k);
            e.setInterpolationDelay(0);
            e.setInterpolationDuration(pulled ? 3 : 6);
            e.setTransformation(new Transformation(q.transform(new Vector3f(sh[0])), new Quaternionf(q), new Vector3f(sh[1]),
                    new Quaternionf()));
        }
    }

    private Quaternionf armRotation(boolean pulled) {
        // in Ruhe 8° nach hinten geneigt, gezogen 70° nach vorn (lokal +Z = zum Spieler, Achse lokal +X = rechts)
        return new Quaternionf().rotateY(faceAngle()).rotateX((float) Math.toRadians(pulled ? 70 : -8));
    }

    /**
     * Seitenarm statt Minecraft-Hebel (Besitzer 07.12.: „dieser Hebel nervt“): klassischer Slot-Arm außen an der rechten
     * Säule, Lagerbock im Gehäuseton, Chromstange (Goldrausch, Klassik: Gold) und Kugel (rot, bei Neon pink, bei Vulkan
     * Lava). Länge wächst mit dem Automaten.
     */
    private void sideArm(Quaternionf face, double s, double rad) {
        arm.clear();
        armShape.clear();
        double W = 3 * s + 0.16, colW = 0.16;
        double depth = Math.max(rad + 0.12, 0.5);
        double x = W / 2 + colW + 0.06;
        Location pivot = off(x, -0.02, depth / 2 - 0.05);
        String bodyCol = style.equals("gold") ? "hd_dark" : style.equals("ozean") ? "hd_ocean" : style.equals("klassik")
                ? "hd_walnut" : style.equals("vulkan") ? "hd_obsidian" : "hd_purple";
        String rodCol = style.equals("gold") || style.equals("klassik") ? "hd_gold" : "hd_chrome";
        String ballCol = style.equals("neon") ? "hd_neon_pink" : style.equals("vulkan") ? "hd_lava" : "hd_ball";
        // Lagerbock an der Säule und Achskappe
        box(off(x - 0.03, -0.02, depth / 2 - 0.05), face, 0.06f, 0.26f, 0.22f, bodyCol);
        box(off(x + 0.02, -0.02, depth / 2 - 0.05), face, 0.06f, 0.14f, 0.14f, rodCol);
        float len = (float) (0.36 + rad * 0.5);
        armPart(pivot, new Vector3f(0.025f, len / 2, 0), new Vector3f(0.05f, len, 0.05f), rodCol);
        armPart(pivot, new Vector3f(0.025f, len + 0.07f, 0), new Vector3f(0.15f, 0.15f, 0.15f), ballCol);
        lever(false);
        interaction(pivot.clone().add(0, -0.1, 0), 0.4f, len + 0.3f, "lever");
    }

    private void armPart(Location pivot, Vector3f local, Vector3f size, String material) {
        Quaternionf q = armRotation(false);
        ItemDisplay e = pivot.getWorld().spawn(pivot, ItemDisplay.class, d -> {
            d.setItemStack(model("m_" + material));
            d.setTransformation(new Transformation(q.transform(new Vector3f(local)), new Quaternionf(q), new Vector3f(size),
                    new Quaternionf()));
            if (material.equals("hd_lava") || material.equals("hd_neon_pink")) d.setBrightness(new Display.Brightness(15, 15));
            mark(d, "lever");
        });
        arm.add(e);
        armShape.add(new Vector3f[]{local, size});
    }

    public ArmorStand seat() {
        if (seat != null && seat.isValid()) return seat;
        if (stool == null) return null;
        // Reiter sitzt 0,6 unter dem Sitzpunkt, Hüfte 0,7 über seinen Füßen: Hüfte genau auf dem Hocker (0,69)
        Location l = stool.clone().add(0, 0.6, 0);
        l.setYaw(frontYaw + 180);
        seat = l.getWorld().spawn(l, ArmorStand.class, e -> {
            e.setInvisible(true);
            e.setMarker(true);
            e.setGravity(false);
            e.setSmall(true);
            e.setInvulnerable(true);
            mark(e, "vehicle");
        });
        return seat;
    }

    public Location effectLocation() {
        return off(0, 0.1, radius() + 0.25);
    }

    /** Leuchtleisten des Gehäuses beim Drehen an- oder ausschalten. */
    public void lamps(boolean on) {
        if (center.getWorld() == null) return;
        // Leuchtleisten: beim Drehen auf die helle Textur (…_lit) umschalten. Früher Glow-Umriss: im echten Client
        // ersetzte der die Textur durch eine flache Farbe (beim Gold-Automaten texturlos, beim Neon dunkelrot).
        for (ItemDisplay l : lights) {
            if (!l.isValid()) continue;
            l.setGlowing(false);
            ItemStack it = l.getItemStack();
            if (it == null || !it.hasItemMeta() || !it.getItemMeta().hasItemModel()) continue;
            String key = it.getItemMeta().getItemModel().getKey();       // casino/m_hd_gold(_lit)
            if (!key.startsWith("casino/m_hd_gold") && !key.startsWith("casino/m_hd_neon_") && !key.startsWith("casino/m_hd_lava")) continue;
            String base = key.substring("casino/".length()).replace("_lit", "");
            l.setItemStack(model(on ? base + "_lit" : base));
        }
    }
}
