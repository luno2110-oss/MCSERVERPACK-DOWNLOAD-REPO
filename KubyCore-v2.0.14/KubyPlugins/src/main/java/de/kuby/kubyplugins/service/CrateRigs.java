package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.joml.Matrix4d;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bewegliche Kisten (13.12.2026, Besitzer: „Alles Crates die es gibt elementials und die neuen haben Animationen das
 * auch intigrieren!“). Für jedes Kisten-Modell mit Blockbench-Animationen liegt ein Rig in {@code crates/rig_<modell>.json}
 * (tools/build_crate_rigs.py). Die Modell-Anzeige der Kiste zeigt dann den unbewegten Körper, die bewegten Teile
 * (Deckel, Flügel, Zahnräder ...) kommen als eigene Anzeigen dazu und werden alle {@value #STEP} Ticks gestellt.
 *
 * <ul>
 *   <li>Ruhe: nur {@code idle} in Endlosschleife (Flügelschlag, Kopf, schwebende Teile); Kisten ohne idle stehen
 *       still. Besitzer 14.12.2026: kein {@code 360}, kein {@code shake}, keine Zufallsauswahl.</li>
 *   <li>Öffnen: nur {@code open}. Der Deckel bleibt offen, bis die Belohnung gezeigt ist, dann blendet die Kiste
 *       langsam zurück in {@code idle}. Erneutes Öffnen währenddessen verlängert nur, statt neu zu starten.</li>
 *   <li>Immer genau ein Clip aktiv: ein Wechsel blendet von der eingefrorenen letzten Haltung über, zwei Clips
 *       bewegen nie gleichzeitig dieselben Knochen. Gestartet wird nur bei einem Wechsel, nie pro Tick.</li>
 *   <li>Nur mit Spielern in {@value #RANGE} Blöcken wird bewegt. Teile werden nicht gespeichert und mit der Kiste
 *       entfernt (CrateService ruft {@link #detach}).</li>
 * </ul>
 */
public final class CrateRigs {

    static final int STEP = 2;
    static final double RANGE = 48;
    public static final double CLOSE_BLEND = 0.7;

    /** Die einzigen Clips, die die Steuerung startet (Selbsttest prüft das). */
    public static final List<String> CLIPS = List.of("idle", "open");

    private final KubyPlugins plugin;
    private final Map<String, RigData> rigs = new HashMap<>();
    private final Map<String, Live> live = new HashMap<>();
    private BukkitTask task;
    private long ticks;

    private static final class Live {
        final ItemDisplay anchor;
        final RigData rig;
        final String mode, key;
        final List<ItemDisplay> parts = new ArrayList<>();
        final List<RigData.Part> of = new ArrayList<>();
        final RigData.Player player;
        final Matrix4d base;
        boolean opening;
        double openUntil;

        Live(ItemDisplay anchor, RigData rig, String mode, String key, RigData.Player player, Matrix4d base) {
            this.anchor = anchor;
            this.rig = rig;
            this.mode = mode;
            this.key = key;
            this.player = player;
            this.base = base;
        }
    }

    CrateRigs(KubyPlugins plugin) {
        this.plugin = plugin;
        for (String m : List.of("earth", "fire", "water", "wind", "pink_green", "red_golden", "purple_light_purple", "sakura",
                "dragon", "royal", "chronos", "kitsune", "abyss", "honey", "phantom", "grove", "phoenix", "yule")) {
            try (InputStream in = plugin.getResource("crates/rig_" + m + ".json")) {
                if (in != null) rigs.put(m, RigData.load(in));
            } catch (Exception ex) {
                plugin.getLogger().warning("Kisten-Animation " + m + " nicht geladen: " + ex);
            }
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 5L, 1L);
    }

    /** Alle geladenen Rigs (für den Selbsttest). */
    public Map<String, RigData> all() {
        return rigs;
    }

    public boolean has(String model) {
        return plugin.getConfig().getBoolean("crates.animationen", true) && rigs.containsKey(model);
    }

    /** Körper-Modell des Rigs (zeigt die Modell-Anzeige der Kiste statt des ganzen Modells). */
    public String bodyModel(String model) {
        RigData r = rigs.get(model);
        return r == null || r.body() == null ? null : r.body().model();
    }

    private double now() {
        return ticks / 20.0;
    }

    /** Teile an die frisch gesetzte Modell-Anzeige hängen; scale = crates.modell-groesse. */
    void attach(String place, ItemDisplay anchor, String model, String mode, String key, float scale) {
        detach(place);
        RigData rig = rigs.get(model);
        if (rig == null) return;
        // Das Rig ist (wie das Modell) um k verkleinert, damit Java es annimmt: hier wieder auf volle Größe, um die
        // Mitte unten (Kisten-Boden bleibt, wo er ist)
        double s = scale / rig.k;
        Matrix4d base = new Matrix4d().translate(0, (s - 1) * 0.5, 0).scale(s);
        anchor.setTransformation(RigData.transform(base));
        RigData.Anim idle = rig.anim(rig.idle);
        double phase = (anchor.getUniqueId().getLeastSignificantBits() & 0xFFFF) / 65535.0 * (idle == null ? 1 : idle.length());
        Live l = new Live(anchor, rig, mode, key, new RigData.Player(rig, idle, now() - phase), base);
        Location at = anchor.getLocation();
        for (RigData.Part p : rig.parts) {
            if (p.bone() < 0) continue;
            ItemStack it = new ItemStack(org.bukkit.Material.PAPER);
            it.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, net.kyori.adventure.key.Key.key(p.model()));
            ItemDisplay e = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setSilent(true);
                d.setItemStack(it);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setRotation(at.getYaw(), 0);
                d.setViewRange(anchor.getViewRange());
                d.setShadowRadius(0);
                d.setInterpolationDuration(STEP);
            });
            l.parts.add(e);
            l.of.add(p);
        }
        live.put(place, l);
        pose(l, false);
    }

    void detach(String place) {
        Live l = live.remove(place);
        if (l != null) for (ItemDisplay e : l.parts) if (e.isValid()) e.remove();
    }

    /** Öffnen mit {@code open}; der Deckel bleibt mindestens hold Sekunden offen (so lange läuft die Belohnung). */
    void open(String place, double hold) {
        Live l = live.get(place);
        if (l == null) return;
        double now = now();
        if (l.opening) {                                  // läuft schon: nur länger offen halten, nicht neu starten
            l.openUntil = Math.max(l.openUntil, now + hold);
            return;
        }
        RigData.Anim a = l.rig.anim("open");
        if (a == null) return;
        l.player.play(a, now, 1);
        l.opening = true;
        l.openUntil = now + Math.max(a.length(), hold);
    }

    public void shutdown() {
        if (task != null) task.cancel();
        task = null;
        for (String k : new ArrayList<>(live.keySet())) detach(k);
    }

    private void tick() {
        ticks++;
        boolean even = ticks % STEP == 0;
        for (var it = live.entrySet().iterator(); it.hasNext(); ) {
            Live l = it.next().getValue();
            if (!l.anchor.isValid()) {
                for (ItemDisplay e : l.parts) if (e.isValid()) e.remove();
                it.remove();
                continue;
            }
            // Beim Öffnen jeden Tick (schnelle Deckel-Drehung bleibt rund), sonst jeden zweiten
            if (!even && !l.opening) continue;
            Location at = l.anchor.getLocation();
            boolean watched = false;
            for (Player p : at.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(at) <= RANGE * RANGE) {
                    watched = true;
                    break;
                }
            }
            if (!watched) continue;
            schedule(l);
            pose(l, true, l.opening ? 1 : STEP);
        }
    }

    /** Nach dem Öffnen zurück in idle; sonst läuft idle ungestört weiter (kein Neustart). */
    private void schedule(Live l) {
        if (!l.opening || now() < l.openUntil) return;
        l.opening = false;
        l.openUntil = 0;
        l.player.play(l.rig.anim(l.rig.idle), now(), 0, CLOSE_BLEND);
    }

    /**
     * Zittern nach dem Öffnen (Luca 21.12.2026): q und -q sind dieselbe Drehung, der Client blendet aber zwischen den
     * Zahlen. Steht ein Deckel weit offen (nahe 180°), springt die berechnete Drehung von Tick zu Tick zwischen q und -q,
     * und das Teil dreht sich dazwischen einmal ganz herum. Deshalb immer das Vorzeichen nehmen, das zur letzten Drehung
     * passt.
     */
    static org.bukkit.util.Transformation sameHemisphere(org.bukkit.util.Transformation old, org.bukkit.util.Transformation now) {
        org.joml.Quaternionf l = new org.joml.Quaternionf(now.getLeftRotation()), r = new org.joml.Quaternionf(now.getRightRotation());
        if (old != null) {
            if (old.getLeftRotation().dot(l) < 0) l.mul(-1f);
            if (old.getRightRotation().dot(r) < 0) r.mul(-1f);
        }
        return new org.bukkit.util.Transformation(now.getTranslation(), l, now.getScale(), r);
    }

    /**
     * Haltung an eine Anzeige schicken, aber nur, wenn sie sich ändert. Zittern der Kistendeckel (Luca 21. und
     * 23.12.2026): setInterpolationDelay wird immer verschickt, auch bei gleichem Wert, eine gleiche Haltung dagegen nicht.
     * Der Client startet dann die letzte Bewegung noch einmal (Display.updateStartTick), bei offenem Deckel jeden Tick.
     */
    static void show(ItemDisplay e, org.bukkit.util.Transformation next, boolean smooth, int dur) {
        org.bukkit.util.Transformation old = e.getTransformation();
        if (same(old, next)) return;
        if (smooth) {
            e.setInterpolationDelay(0);
            e.setInterpolationDuration(dur);
        }
        e.setTransformation(sameHemisphere(old, next));
    }

    /** Gleiche Haltung (q und -q sind dieselbe Drehung); Abweichungen unter 1/6000 Block sieht niemand. */
    static boolean same(org.bukkit.util.Transformation a, org.bukkit.util.Transformation b) {
        return near(a.getTranslation(), b.getTranslation()) && near(a.getScale(), b.getScale())
                && near(a.getLeftRotation(), b.getLeftRotation()) && near(a.getRightRotation(), b.getRightRotation());
    }

    private static final float EPS = 1.5e-4f;

    private static boolean near(org.joml.Vector3f a, org.joml.Vector3f b) {
        return Math.abs(a.x - b.x) < EPS && Math.abs(a.y - b.y) < EPS && Math.abs(a.z - b.z) < EPS;
    }

    private static boolean near(org.joml.Quaternionf a, org.joml.Quaternionf b) {
        float s = a.dot(b) < 0 ? -1 : 1;
        return Math.abs(a.x - s * b.x) < EPS && Math.abs(a.y - s * b.y) < EPS && Math.abs(a.z - s * b.z) < EPS
                && Math.abs(a.w - s * b.w) < EPS;
    }

    private void pose(Live l, boolean smooth) {
        pose(l, smooth, STEP);
    }

    private void pose(Live l, boolean smooth, int dur) {
        Matrix4d[] bones = l.rig.bones(l.player.sample(now()));
        Location at = l.anchor.getLocation();
        for (int i = 0; i < l.parts.size(); i++) {
            ItemDisplay e = l.parts.get(i);
            if (!e.isValid()) continue;
            Matrix4d m = new Matrix4d(l.base).mul(RigData.display(l.rig.part(bones, l.of.get(i).bone())));
            show(e, RigData.transform(m), smooth, dur);
            Location pl = e.getLocation();
            if (pl.distanceSquared(at) > 1e-6 || Math.abs(Location.normalizeYaw(pl.getYaw() - at.getYaw())) > 0.01f) e.teleport(at);
        }
    }
}
