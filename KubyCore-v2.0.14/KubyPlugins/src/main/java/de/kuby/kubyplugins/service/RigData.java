package de.kuby.kubyplugins.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4d;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bewegliches Modell aus Blockbench (13.12.2026: Wumpus mit sechs Animationen, Kisten): Knochen, Animationen, Teile
 * und Kontroll-Matrizen, gebaut von tools/rig_build.py. Jedes Teil ist ein eigenes Item-Modell auf einer Item-Anzeige,
 * das der Server je Pose mit einer Matrix bewegt.
 *
 * <p>Rechnung wie in Blockbench: Drehung = Euler ZYX aus Ruhe + Keyframe; Knochen = Eltern · T(Ursprung + Verschiebung)
 * · R · S · T(-Ursprung); linear, Catmull-Rom oder Stufe zwischen Keyframes. {@link Player} spielt Animationen ab und
 * blendet beim Wechsel {@value #BLEND} s weich über.
 */
public final class RigData {

    /** Übergang zwischen zwei Animationen und vom Ende einer Schleife zum Anfang, Sekunden. */
    public static final double BLEND = 0.35;

    /**
     * Matrix eines Teils als Display-Transformation, ohne Minecrafts eigene Zerlegung (Besitzer 13.12.2026: „die
     * Animation vom Öffnen ist komplett Kaputt bei allen“). setTransformationMatrix zerlegt per SVD in Drehung links,
     * Größe, Drehung rechts; bei gleichmäßiger Größe ist das nicht eindeutig und springt von Bild zu Bild, der Client
     * blendet dann zwischen verschiedenen Zerlegungen und die Teile taumeln. Hier: ganze Drehung links (aus den
     * normierten Spalten), Größe = Spaltenlängen, rechts keine Drehung; so blendet der Client sauber.
     */
    /**
     * Minecraft dreht das Modell einer ItemDisplay selbst um 180° um Y, bevor unsere Transformation wirkt
     * (Gegenstands-Anzeigen schauen sonst „nach hinten“). Drehpunkte aus Blockbench (Deckel-Scharnier hinten,
     * Flügelhalter) lägen dadurch gespiegelt auf der anderen Seite: Deckel klappte über die Schnauze auf, Flügel
     * drehten um den Halter der Gegenseite und lösten sich (Lucas Nachtest 14.12.2026). Darum die Teil-Matrix mit
     * derselben Drehung umschließen: FLIP · Teil · FLIP. In Ruhe (Einheitsmatrix) ändert sich nichts.
     */
    public static final Matrix4d FLIP = new Matrix4d().scale(-1, 1, -1);

    public static Matrix4d display(Matrix4d part) {
        return new Matrix4d(FLIP).mul(part).mul(FLIP);
    }

    /** Wie Minecraft einen Rig-Punkt (Blockbench-Pixel) mit der Teil-Matrix zeichnet, für den Selbsttest. */
    public org.joml.Vector3d rendered(Matrix4d[] bones, int bone, double x, double y, double z) {
        Matrix4d s = new Matrix4d().scale(1 / 16.0).translate(0, -8, 0).scale(k)
                .translate(offset[0] - 8, offset[1], offset[2] - 8);
        Matrix4d restPose = bone < 0 ? new Matrix4d() : new Matrix4d(rest[bone]);
        return display(part(bones, bone)).mul(FLIP).mul(s).mul(restPose).transformPosition(new org.joml.Vector3d(x, y, z));
    }

    public static org.bukkit.util.Transformation transform(Matrix4d m) {
        org.joml.Vector3d t = m.getTranslation(new org.joml.Vector3d());
        org.joml.Matrix3d l = m.get3x3(new org.joml.Matrix3d());
        double sx = l.getColumn(0, new org.joml.Vector3d()).length();
        double sy = l.getColumn(1, new org.joml.Vector3d()).length();
        double sz = l.getColumn(2, new org.joml.Vector3d()).length();
        if (l.determinant() < 0) sx = -sx;
        org.joml.Quaternionf q = new org.joml.Quaternionf();
        if (Math.abs(sx) > 1e-9 && sy > 1e-9 && sz > 1e-9) {
            org.joml.Matrix3d r = new org.joml.Matrix3d(l).scale(1 / sx, 1 / sy, 1 / sz);
            q.set(r.getNormalizedRotation(new org.joml.Quaterniond()));
        }
        return new org.bukkit.util.Transformation(new org.joml.Vector3f((float) t.x, (float) t.y, (float) t.z), q,
                new org.joml.Vector3f((float) sx, (float) sy, (float) sz), new org.joml.Quaternionf());
    }

    record Key(double t, double x, double y, double z, String interp) {}

    public record Bone(String name, int parent, double[] origin, double[] rest) {}

    record Chan(List<Key> rot, List<Key> pos, List<Key> sca) {}

    public record Anim(String name, double length, boolean loop, Map<Integer, Chan> bones) {}

    public record Part(String name, String model, int bone) {}

    record Check(String anim, double t, String part, double[] m) {}

    public final double[] offset;
    /** Verkleinerung um (8, 0, 8) wie in tools/bbmodel_to_java.py (Kisten über 32 hoch), sonst 1. */
    public final double k;
    public final List<Bone> bones = new ArrayList<>();
    public final List<Anim> anims = new ArrayList<>();
    public final List<Part> parts = new ArrayList<>();
    final List<Check> check = new ArrayList<>();
    public final String idle;
    private final Matrix4d[] rest;

    private RigData(JsonObject o) {
        offset = vec(o.getAsJsonArray("offset"));
        k = o.has("k") ? o.get("k").getAsDouble() : 1.0;
        for (JsonElement el : o.getAsJsonArray("bones")) {
            JsonObject b = el.getAsJsonObject();
            bones.add(new Bone(b.get("name").getAsString(), b.get("parent").getAsInt(), vec(b.getAsJsonArray("origin")),
                    vec(b.getAsJsonArray("rotation"))));
        }
        for (JsonElement el : o.getAsJsonArray("anims")) {
            JsonObject a = el.getAsJsonObject();
            Map<Integer, Chan> m = new HashMap<>();
            for (var e : a.getAsJsonObject("bones").entrySet()) {
                JsonObject c = e.getValue().getAsJsonObject();
                m.put(Integer.parseInt(e.getKey()), new Chan(keys(c.getAsJsonArray("rot")), keys(c.getAsJsonArray("pos")),
                        keys(c.getAsJsonArray("sca"))));
            }
            anims.add(new Anim(a.get("name").getAsString(), a.get("length").getAsDouble(), a.get("loop").getAsBoolean(), m));
        }
        for (JsonElement el : o.getAsJsonArray("parts")) {
            JsonObject p = el.getAsJsonObject();
            parts.add(new Part(p.get("name").getAsString(), p.get("model").getAsString(), p.get("bone").getAsInt()));
        }
        if (o.has("check")) {
            for (JsonElement el : o.getAsJsonArray("check")) {
                JsonObject c = el.getAsJsonObject();
                check.add(new Check(c.get("anim").getAsString(), c.get("t").getAsDouble(), c.get("part").getAsString(),
                        vec(c.getAsJsonArray("m"))));
            }
        }
        idle = o.has("idle") ? o.get("idle").getAsString() : null;
        rest = bones(null);
    }

    public static RigData load(InputStream in) {
        return new RigData(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
    }

    public Anim anim(String name) {
        if (name == null) return null;
        for (Anim a : anims) if (a.name().equalsIgnoreCase(name)) return a;
        return null;
    }

    /** Teil ohne eigenen Knochen (bleibt stehen, trägt die anderen); null, wenn es keins gibt. */
    public Part body() {
        for (Part p : parts) if (p.bone() < 0) return p;
        return null;
    }

    // =================================================================================================================
    // Pose: je Knochen 9 Werte (Drehung xyz, Verschiebung xyz, Größe xyz)
    // =================================================================================================================

    /** Pose einer Animation zur Zeit t (ohne Schleifen-Übergang). */
    public double[][] pose(Anim a, double t) {
        double[][] out = new double[bones.size()][];
        for (int i = 0; i < out.length; i++) {
            Chan c = a == null ? null : a.bones().get(i);
            double[] r = c == null ? new double[3] : value(c.rot(), t, 0);
            double[] p = c == null ? new double[3] : value(c.pos(), t, 0);
            double[] s = c == null ? new double[]{1, 1, 1} : value(c.sca(), t, 1);
            out[i] = new double[]{r[0], r[1], r[2], p[0], p[1], p[2], s[0], s[1], s[2]};
        }
        return out;
    }

    /** Pose in Schleife: in den letzten {@value #BLEND} s weich zur Anfangshaltung, damit das Ende nicht springt. */
    public double[][] loopPose(Anim a, double t) {
        double len = a.length();
        if (len <= 0) return pose(a, 0);
        t = ((t % len) + len) % len;
        double[][] p = pose(a, t);
        if (len > BLEND && t > len - BLEND) {
            double x = (t - (len - BLEND)) / BLEND;
            p = mix(p, pose(a, 0), x * x * (3 - 2 * x));
        }
        return p;
    }

    public static double[][] mix(double[][] a, double[][] b, double w) {
        double[][] out = new double[a.length][9];
        for (int i = 0; i < a.length; i++) for (int j = 0; j < 9; j++) out[i][j] = a[i][j] + (b[i][j] - a[i][j]) * w;
        return out;
    }

    static double[] value(List<Key> keys, double t, double def) {
        if (keys.isEmpty()) return new double[]{def, def, def};
        Key first = keys.get(0), last = keys.get(keys.size() - 1);
        if (t <= first.t()) return xyz(first);
        if (t >= last.t()) return xyz(last);
        int i = 0;
        while (i < keys.size() - 2 && t > keys.get(i + 1).t()) i++;
        Key a = keys.get(i), b = keys.get(i + 1);
        double w = b.t() > a.t() ? (t - a.t()) / (b.t() - a.t()) : 0;
        if (a.interp().equals("step")) return xyz(a);
        double[] va = xyz(a), vb = xyz(b), out = new double[3];
        if (a.interp().equals("catmullrom") || b.interp().equals("catmullrom")) {
            double[] p0 = xyz(i > 0 ? keys.get(i - 1) : a), p3 = xyz(i + 2 < keys.size() ? keys.get(i + 2) : b);
            double w2 = w * w, w3 = w2 * w;
            for (int j = 0; j < 3; j++) {
                double v0 = (vb[j] - p0[j]) * 0.5, v1 = (p3[j] - va[j]) * 0.5;
                out[j] = (2 * va[j] - 2 * vb[j] + v0 + v1) * w3 + (-3 * va[j] + 3 * vb[j] - 2 * v0 - v1) * w2 + v0 * w + va[j];
            }
            return out;
        }
        for (int j = 0; j < 3; j++) out[j] = va[j] + (vb[j] - va[j]) * w;
        return out;
    }

    private static double[] xyz(Key k) {
        return new double[]{k.x(), k.y(), k.z()};
    }

    /** Absolute Matrix je Knochen (Blockbench-Koordinaten); pose null = Ruhe-Haltung. */
    public Matrix4d[] bones(double[][] pose) {
        Matrix4d[] out = new Matrix4d[bones.size()];
        for (int i = 0; i < out.length; i++) {
            Bone b = bones.get(i);
            double[] v = pose == null ? new double[]{0, 0, 0, 0, 0, 0, 1, 1, 1} : pose[i];
            double[] o = b.origin(), r = b.rest();
            Matrix4d m = new Matrix4d().translate(o[0] + v[3], o[1] + v[4], o[2] + v[5])
                    .rotateZ(Math.toRadians(r[2] + v[2])).rotateY(Math.toRadians(r[1] + v[1])).rotateX(Math.toRadians(r[0] + v[0]))
                    .scale(v[6], v[7], v[8])
                    .translate(-o[0], -o[1], -o[2]);
            out[i] = b.parent() < 0 ? m : new Matrix4d(out[b.parent()]).mul(m);
        }
        return out;
    }

    /** Matrix eines Teils im Anzeige-Raum (Block, Mitte der Anzeige = Modell-Punkt 8, 8, 8). */
    public Matrix4d part(Matrix4d[] bones, int bone) {
        if (bone < 0) return new Matrix4d();
        Matrix4d s = new Matrix4d().scale(1 / 16.0).translate(0, -8, 0).scale(k)
                .translate(offset[0] - 8, offset[1], offset[2] - 8);
        return new Matrix4d(s).mul(bones[bone]).mul(new Matrix4d(rest[bone]).invert()).mul(new Matrix4d(s).invert());
    }

    /** Selbsttest: Java-Rechnung gegen die Kontroll-Matrizen aus tools/rig_build.py; Abweichungen als Text. */
    public List<String> verify() {
        List<String> out = new ArrayList<>();
        if (parts.isEmpty()) out.add("keine Teile");
        if (anims.isEmpty()) out.add("keine Animation");
        if (idle != null && anim(idle) == null) out.add("Ruhe-Animation " + idle + " fehlt");
        if (check.isEmpty()) out.add("keine Kontroll-Matrizen");
        for (Check c : check) {
            Part p = null;
            for (Part q : parts) if (q.name().equals(c.part())) p = q;
            Anim a = anim(c.anim());
            if (p == null || a == null) {
                out.add("Teil " + c.part() + " oder Animation " + c.anim() + " fehlt");
                continue;
            }
            Matrix4d m = part(bones(pose(a, c.t())), p.bone());
            double worst = 0;
            for (int r = 0; r < 3; r++) for (int col = 0; col < 4; col++) worst = Math.max(worst, Math.abs(m.get(col, r) - c.m()[r * 4 + col]));
            if (worst > 1e-3) out.add(c.anim() + "/" + c.part() + " bei " + c.t() + " s weicht um "
                    + String.format(Locale.ROOT, "%.4f", worst) + " ab");
        }
        // Schleifen: Ende (mit Übergang) = Anfang, sonst springt die Figur
        for (Anim a : anims) {
            if (!a.loop()) continue;
            Matrix4d[] end = bones(loopPose(a, a.length() - 1e-6)), start = bones(loopPose(a, 0));
            for (Part p : parts) {
                if (p.bone() < 0) continue;
                Matrix4d x = part(end, p.bone()), y = part(start, p.bone());
                double worst = 0;
                for (int r = 0; r < 3; r++) for (int col = 0; col < 4; col++) worst = Math.max(worst, Math.abs(x.get(col, r) - y.get(col, r)));
                if (worst > 1e-3) out.add(a.name() + ": " + p.name() + " springt am Schleifen-Ende");
            }
        }
        return out;
    }

    private static double[] vec(JsonArray a) {
        double[] v = new double[a.size()];
        for (int i = 0; i < v.length; i++) v[i] = a.get(i).getAsDouble();
        return v;
    }

    private static List<Key> keys(JsonArray a) {
        List<Key> out = new ArrayList<>();
        if (a == null) return out;
        for (JsonElement el : a) {
            JsonArray k = el.getAsJsonArray();
            out.add(new Key(k.get(0).getAsDouble(), k.get(1).getAsDouble(), k.get(2).getAsDouble(), k.get(3).getAsDouble(),
                    k.get(4).getAsString()));
        }
        return out;
    }

    // =================================================================================================================
    // Abspielen
    // =================================================================================================================

    /**
     * Spielt Animationen eines Rigs ab: eine Ruhe-Animation in Schleife, dazwischen einzelne Animationen; beim Wechsel
     * wird von der aktuellen Pose {@value #BLEND} s weich übergeblendet. Zeiten in Sekunden (vom Aufrufer gezählt).
     */
    public static final class Player {
        private final RigData rig;
        private Anim current;
        private double start, until, blendFrom = -1, blendLen = BLEND;
        private double[][] from;

        public Player(RigData rig, Anim first, double now) {
            this.rig = rig;
            this.current = first;
            this.start = now;
            this.until = Double.MAX_VALUE;
        }

        public Anim current() {
            return current;
        }

        /** Animation starten (null = Ruhe-Haltung); loop-Animationen laufen times-mal (0 = ohne Ende), andere einmal. */
        public void play(Anim a, double now, int times) {
            play(a, now, times, BLEND);
        }

        /** Wie play, mit eigener Überblend-Zeit (Kisten schließen langsamer). */
        public void play(Anim a, double now, int times, double blend) {
            from = sample(now);
            blendLen = Math.max(0.05, blend);
            blendFrom = now;
            current = a;
            start = now;
            until = a == null ? Double.MAX_VALUE : a.loop() && times > 0 ? now + a.length() * times : a.loop() ? Double.MAX_VALUE : now + a.length();
        }

        /** True, wenn die laufende Animation fertig ist (einmalige am Ende, Schleifen nach ihren Durchläufen). */
        public boolean done(double now) {
            return now >= until;
        }

        public double[][] sample(double now) {
            double t = now - start;
            double[][] p = current == null ? rig.pose(null, 0)
                    : current.loop() ? rig.loopPose(current, t) : rig.pose(current, Math.min(t, current.length()));
            if (from != null && now - blendFrom < blendLen) {
                double x = (now - blendFrom) / blendLen;
                p = mix(from, p, x * x * (3 - 2 * x));
            }
            return p;
        }
    }
}
