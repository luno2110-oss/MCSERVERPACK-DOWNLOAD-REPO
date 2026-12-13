package de.kuby.kubyplugins.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Matrix4d;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Animation der Discord-Statue (13.12.2026, Besitzer: „Die animation vom Wumpus NPC fehlt“). Das Blockbench-Modell
 * des Besitzers hat eine Animation (3,3 s: Arme, Beine, Kopf, Ohren, Augen, Nase, Deko über dem Kopf); ein einzelnes
 * Item-Modell kann sich aber nicht bewegen. Darum besteht der Wumpus jetzt aus Teilen: die bisherige Figur zeigt den
 * unbewegten Körper, für jeden bewegten Knochen kommt eine eigene Item-Anzeige dazu (kuby:deco/wumpus_&lt;teil&gt;,
 * gebaut von tools/build_wumpus.py), die der Server alle {@value #STEP} Ticks auf die Pose der Animation dreht; der
 * Client blendet weich dazwischen.
 *
 * <ul>
 *   <li>Knochen und Keyframes kommen aus {@code deco/wumpus_rig.json} (ebenfalls aus build_wumpus.py). Rechnung wie in
 *       Blockbench: Drehung = Euler ZYX aus Ruhe + Keyframe, Knochen = Eltern · T(Ursprung + Verschiebung) · R ·
 *       T(-Ursprung); linear oder Catmull-Rom zwischen den Keyframes.</li>
 *   <li>Die Animation läuft in Schleife; sie endet nicht in der Anfangshaltung, darum blendet sie in den letzten
 *       {@value #BLEND} s weich zurück, statt zu springen.</li>
 *   <li>Die Teile werden nicht gespeichert: sie entstehen, wenn die Figur geladen wird, und verschwinden mit ihr
 *       (Chunk entladen, Statue entfernt, Server aus). Sie tragen dieselbe Gruppen-ID wie die Statue, darum entfernt
 *       /kp deko remove sie mit.</li>
 *   <li>Nur wer in der Nähe ist ({@value #RANGE} Blöcke), bekommt Bewegungen geschickt; „Deko-NPCs aus“ blendet auch
 *       die Teile aus. Größe, Drehung und Lage der Figur gelten für alle Teile mit.</li>
 * </ul>
 */
public final class WumpusRig implements Listener {

    /** Ticks zwischen zwei Posen (der Client blendet so lange weich über). */
    static final int STEP = 2;
    /** Übergang vom Ende der Animation zurück zum Anfang, Sekunden. */
    static final double BLEND = 0.35;
    static final double RANGE = 64;
    static final String MODEL_FULL = "deco/wumpus";
    public static final String RESOURCE_PATH = "deco/wumpus_rig.json";

    record Key(double t, double x, double y, double z, String interp) {}

    record Bone(String name, int parent, double[] origin, double[] rest, List<Key> rot, List<Key> pos) {}

    record Part(String name, String model, int bone) {}

    record Check(double t, String part, double[] m) {}

    /** Ganzes Rig: Verschiebung des Modells, Länge der Animation, Knochen, Teile, Kontroll-Matrizen. */
    public record Data(double[] offset, double length, List<Bone> bones, List<Part> parts, List<Check> check) {
        Part body() {
            for (Part p : parts) if (p.bone() < 0) return p;
            return null;
        }
    }

    private final KubyPlugins plugin;
    private final NamespacedKey statueKey, partKey;
    private final Data data;
    private final Map<UUID, Rig> rigs = new HashMap<>();
    private BukkitTask task;
    private long ticks;

    private static final class Rig {
        final ItemDisplay anchor;
        final List<ItemDisplay> parts = new ArrayList<>();
        final List<Part> of = new ArrayList<>();
        /** Versatz je Statue, damit zwei Statuen nicht im Gleichschritt laufen. */
        final double phase;

        Rig(ItemDisplay anchor, double phase) {
            this.anchor = anchor;
            this.phase = phase;
        }
    }

    WumpusRig(KubyPlugins plugin, NamespacedKey statueKey) {
        this.plugin = plugin;
        this.statueKey = statueKey;
        this.partKey = new NamespacedKey(plugin, "wumpus_teil");
        Data d = null;
        try (InputStream in = plugin.getResource(RESOURCE_PATH)) {
            if (in != null) d = load(in);
        } catch (Exception ex) {
            plugin.getLogger().warning("Wumpus-Animation nicht geladen: " + ex);
        }
        this.data = d;
        if (data == null || data.body() == null) return;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, STEP);
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (World w : Bukkit.getWorlds()) for (ItemDisplay e : w.getEntitiesByClass(ItemDisplay.class)) consider(e);
        });
    }

    public boolean active() {
        return data != null && task != null;
    }

    /** Nimmt eine frisch gesetzte oder geladene Figur in die Animation auf. */
    void consider(Entity e) {
        if (!(e instanceof ItemDisplay d) || !e.isValid() || rigs.containsKey(e.getUniqueId())) return;
        if (!d.getPersistentDataContainer().has(statueKey, PersistentDataType.STRING)) return;
        if (d.getPersistentDataContainer().has(partKey, PersistentDataType.BYTE)) {
            d.remove();   // Teil ohne Figur (sollte es nicht geben, Teile werden nicht gespeichert)
            return;
        }
        String model = modelOf(d);
        Part body = data.body();
        if (model == null || !(model.equals("kuby:" + MODEL_FULL) || model.equals(body.model()))) return;
        attach(d);
    }

    private static String modelOf(ItemDisplay d) {
        ItemStack it = d.getItemStack();
        if (it == null || !it.hasItemMeta() || !it.getItemMeta().hasItemModel()) return null;
        NamespacedKey k = it.getItemMeta().getItemModel();
        return k == null ? null : k.toString();
    }

    private static ItemStack item(String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString(model));
        it.setItemMeta(meta);
        return it;
    }

    private void attach(ItemDisplay anchor) {
        Rig rig = new Rig(anchor, (anchor.getUniqueId().getLeastSignificantBits() & 0xFFFF) / 65535.0 * data.length());
        String group = anchor.getPersistentDataContainer().get(statueKey, PersistentDataType.STRING);
        anchor.setItemStack(item(data.body().model()));
        Location at = anchor.getLocation();
        for (Part p : data.parts()) {
            if (p.bone() < 0) continue;
            ItemDisplay e = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setSilent(true);
                d.setItemStack(item(p.model()));
                d.setItemDisplayTransform(anchor.getItemDisplayTransform());
                d.setBrightness(anchor.getBrightness());
                d.setViewRange(anchor.getViewRange());
                d.setShadowRadius(0);
                d.setInterpolationDuration(STEP);
                d.getPersistentDataContainer().set(statueKey, PersistentDataType.STRING, group == null ? "" : group);
                d.getPersistentDataContainer().set(partKey, PersistentDataType.BYTE, (byte) 1);
            });
            if (plugin.displaySettings() != null) plugin.displaySettings().markDeco(e);
            rig.parts.add(e);
            rig.of.add(p);
        }
        rigs.put(anchor.getUniqueId(), rig);
        pose(rig, false);
    }

    private void detach(Rig rig) {
        for (ItemDisplay e : rig.parts) if (e.isValid()) e.remove();
        rig.parts.clear();
    }

    private void tick() {
        ticks += STEP;
        for (var it = rigs.values().iterator(); it.hasNext(); ) {
            Rig rig = it.next();
            if (!rig.anchor.isValid()) {
                detach(rig);
                it.remove();
                continue;
            }
            if (watched(rig.anchor.getLocation())) pose(rig, true);
        }
    }

    private static boolean watched(Location at) {
        for (Player p : at.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(at) <= RANGE * RANGE) return true;
        }
        return false;
    }

    private void pose(Rig rig, boolean smooth) {
        double t = (ticks / 20.0 + rig.phase) % data.length();
        Matrix4d[] bones = bones(data, t, true);
        Matrix4d base = matrix(rig.anchor.getTransformation());
        Location at = rig.anchor.getLocation();
        for (int i = 0; i < rig.parts.size(); i++) {
            ItemDisplay e = rig.parts.get(i);
            if (!e.isValid()) continue;
            Matrix4d m = new Matrix4d(base).mul(part(data, bones, rig.of.get(i).bone()));
            if (smooth) {
                e.setInterpolationDelay(0);
                e.setInterpolationDuration(STEP);
            }
            e.setTransformationMatrix(new Matrix4f(m));
            Location l = e.getLocation();
            if (l.distanceSquared(at) > 1e-6 || l.getYaw() != at.getYaw() || l.getPitch() != at.getPitch()) e.teleport(at);
        }
    }

    private static Matrix4d matrix(Transformation t) {
        return new Matrix4d().translate(t.getTranslation().x, t.getTranslation().y, t.getTranslation().z)
                .rotate(new org.joml.Quaterniond(t.getLeftRotation().x, t.getLeftRotation().y, t.getLeftRotation().z, t.getLeftRotation().w))
                .scale(t.getScale().x, t.getScale().y, t.getScale().z)
                .rotate(new org.joml.Quaterniond(t.getRightRotation().x, t.getRightRotation().y, t.getRightRotation().z, t.getRightRotation().w));
    }

    /** Entfernt alle Teile (Server aus); die Figuren bleiben und zeigen beim nächsten Start wieder die Animation. */
    public void shutdown() {
        if (task != null) task.cancel();
        task = null;
        rigs.values().forEach(this::detach);
        rigs.clear();
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent e) {
        for (Entity en : e.getEntities()) if (en instanceof ItemDisplay) Bukkit.getScheduler().runTask(plugin, () -> consider(en));
    }

    @EventHandler
    public void onUnload(EntitiesUnloadEvent e) {
        for (Entity en : e.getEntities()) {
            Rig rig = rigs.remove(en.getUniqueId());
            if (rig != null) detach(rig);
        }
    }

    // =================================================================================================================
    // Rechnung (wie tools/build_wumpus.py; der Selbsttest vergleicht mit den Kontroll-Matrizen aus dem JSON)
    // =================================================================================================================

    public static Data load(InputStream in) {
        JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        List<Bone> bones = new ArrayList<>();
        for (JsonElement el : o.getAsJsonArray("bones")) {
            JsonObject b = el.getAsJsonObject();
            bones.add(new Bone(b.get("name").getAsString(), b.get("parent").getAsInt(), vec(b.getAsJsonArray("origin")),
                    vec(b.getAsJsonArray("rotation")), keys(b.getAsJsonArray("rot")), keys(b.getAsJsonArray("pos"))));
        }
        List<Part> parts = new ArrayList<>();
        for (JsonElement el : o.getAsJsonArray("parts")) {
            JsonObject p = el.getAsJsonObject();
            parts.add(new Part(p.get("name").getAsString(), p.get("model").getAsString(), p.get("bone").getAsInt()));
        }
        List<Check> check = new ArrayList<>();
        if (o.has("check")) {
            for (JsonElement el : o.getAsJsonArray("check")) {
                JsonObject c = el.getAsJsonObject();
                check.add(new Check(c.get("t").getAsDouble(), c.get("part").getAsString(), vec(c.getAsJsonArray("m"))));
            }
        }
        return new Data(vec(o.getAsJsonArray("offset")), o.get("length").getAsDouble(), bones, parts, check);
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

    /** Wert eines Kanals zur Zeit t (linear, Catmull-Rom oder Stufe; vor dem ersten/nach dem letzten gehalten). */
    static double[] value(List<Key> keys, double t) {
        if (keys.isEmpty()) return new double[3];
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

    /**
     * Absolute Matrix je Knochen (Blockbench-Koordinaten) zur Zeit t; t &lt; 0: Ruhe-Haltung. loop: in den letzten
     * {@value #BLEND} s weich zur Anfangshaltung überblenden.
     */
    static Matrix4d[] bones(Data d, double t, boolean loop) {
        Matrix4d[] out = new Matrix4d[d.bones().size()];
        double blend = 0;
        if (loop && t >= 0 && d.length() > BLEND && t > d.length() - BLEND) {
            double x = (t - (d.length() - BLEND)) / BLEND;
            blend = x * x * (3 - 2 * x);
        }
        for (int i = 0; i < out.length; i++) {
            Bone b = d.bones().get(i);
            double[] rot = b.rest().clone(), pos = new double[3];
            if (t >= 0) {
                double[] r = value(b.rot(), t), p = value(b.pos(), t);
                if (blend > 0) {
                    double[] r0 = value(b.rot(), 0), p0 = value(b.pos(), 0);
                    for (int j = 0; j < 3; j++) {
                        r[j] += (r0[j] - r[j]) * blend;
                        p[j] += (p0[j] - p[j]) * blend;
                    }
                }
                for (int j = 0; j < 3; j++) {
                    rot[j] += r[j];
                    pos[j] = p[j];
                }
            }
            double[] o = b.origin();
            Matrix4d m = new Matrix4d().translate(o[0] + pos[0], o[1] + pos[1], o[2] + pos[2])
                    .rotateZ(Math.toRadians(rot[2])).rotateY(Math.toRadians(rot[1])).rotateX(Math.toRadians(rot[0]))
                    .translate(-o[0], -o[1], -o[2]);
            out[i] = b.parent() < 0 ? m : new Matrix4d(out[b.parent()]).mul(m);
        }
        return out;
    }

    /** Matrix eines Teils im Anzeige-Raum (Block, Mitte der Anzeige = Modell-Punkt 8, 8, 8) aus fertigen Knochen. */
    static Matrix4d part(Data d, Matrix4d[] bones, int bone) {
        if (bone < 0) return new Matrix4d();
        double[] off = d.offset();
        Matrix4d s = new Matrix4d().scale(1 / 16.0).translate(off[0] - 8, off[1] - 8, off[2] - 8);
        Matrix4d rest = bones(d, -1, false)[bone];
        return new Matrix4d(s).mul(bones[bone]).mul(rest.invert()).mul(new Matrix4d(s).invert());
    }

    /** Selbsttest: Java-Rechnung gegen die Kontroll-Matrizen aus build_wumpus.py; gibt Abweichungen als Text zurück. */
    public static List<String> verify(Data d) {
        List<String> out = new ArrayList<>();
        if (d.body() == null) out.add("kein Körper-Teil");
        if (d.check().isEmpty()) out.add("keine Kontroll-Matrizen");
        for (Check c : d.check()) {
            Part p = null;
            for (Part q : d.parts()) if (q.name().equals(c.part())) p = q;
            if (p == null) {
                out.add("Teil " + c.part() + " fehlt");
                continue;
            }
            Matrix4d m = part(d, bones(d, c.t(), false), p.bone());
            double worst = 0;
            for (int r = 0; r < 3; r++) for (int col = 0; col < 4; col++) worst = Math.max(worst, Math.abs(m.get(col, r) - c.m()[r * 4 + col]));
            if (worst > 1e-3) out.add(c.part() + " bei " + c.t() + " s weicht um " + String.format(java.util.Locale.ROOT, "%.4f", worst) + " ab");
        }
        // Schleife: am Ende muss die Pose (fast) der Anfangs-Pose entsprechen, sonst springt der Wumpus
        Matrix4d[] end = bones(d, d.length() - 1e-6, true), start = bones(d, 0, true);
        for (Part p : d.parts()) {
            if (p.bone() < 0) continue;
            Matrix4d a = part(d, end, p.bone()), b = part(d, start, p.bone());
            double worst = 0;
            for (int r = 0; r < 3; r++) for (int col = 0; col < 4; col++) worst = Math.max(worst, Math.abs(a.get(col, r) - b.get(col, r)));
            if (worst > 1e-3) out.add(p.name() + " springt am Schleifen-Ende um " + String.format(java.util.Locale.ROOT, "%.4f", worst));
        }
        return out;
    }
}
