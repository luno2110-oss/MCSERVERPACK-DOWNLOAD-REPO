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
 *   <li>Ruhe: {@code idle} in Schleife (Kisten V5), sonst still.</li>
 *   <li>Steht ein Spieler mit passendem Schlüssel in {@value #KEY_RANGE} Blöcken, wackelt die Kiste ab und zu einmal
 *       ({@code shake}, alle 5 bis 9 s; vorher ohne Pause, Besitzer 13.12.2026: „animationen Gespamt“).</li>
 *   <li>Ab und zu (alle 25 bis 45 s, wenn sonst nichts läuft) dreht sich die Kiste einmal ({@code 360}).</li>
 *   <li>Beim Öffnen (Besitzer 13.12.2026: „es gibt verschiedene Animationen nicht vergessen!“): normal {@code full}
 *       (Anlauf, der Deckel springt mit dem Gewinn auf), seltener Gewinn: Wackeln während des Drehens, dann
 *       {@code open_shaking} bzw. {@code open_jumping}; schnelles Öffnen (Schleichen) und Kino: {@code open}. Der
 *       Deckel bleibt offen, bis die Belohnung gezeigt ist, dann schließt er langsam. Erneutes Öffnen währenddessen
 *       verlängert nur, statt die Animation neu zu starten.</li>
 *   <li>Nur mit Spielern in {@value #RANGE} Blöcken wird bewegt. Teile werden nicht gespeichert und mit der Kiste
 *       entfernt (CrateService ruft {@link #detach}).</li>
 * </ul>
 */
public final class CrateRigs {

    static final int STEP = 2;
    static final double RANGE = 48, KEY_RANGE = 5, CLOSE_BLEND = 0.7;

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
        double openUntil, nextShake, nextSpin, pendingAt;
        RigData.Anim pending;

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
        l.nextShake = now() + phase % 4;          // nicht alle Kisten im selben Moment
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

    /** Art des Öffnens: schnell (Schleichen, Kino), normal (mit Anlauf), selten (großer Gewinn). */
    enum Style { QUICK, NORMAL, RARE }

    /** Zeitpunkt (s nach dem Klick), zu dem die Belohnung stehen bleibt (CrateService.animate). */
    static final double REVEAL = 3.0;

    private RigData.Anim first(RigData rig, String... names) {
        for (String n : names) {
            RigData.Anim a = rig.anim(n);
            if (a != null) return a;
        }
        return null;
    }

    /** Öffnen; der Deckel bleibt mindestens hold Sekunden offen (so lange läuft die Belohnung). */
    void open(String place, double hold, Style style) {
        Live l = live.get(place);
        if (l == null) return;
        double now = now();
        if (l.opening) {                                  // läuft schon: nur länger offen halten
            l.openUntil = Math.max(l.openUntil, now + hold);
            return;
        }
        RigData.Anim quick = first(l.rig, "open", "full");
        RigData.Anim a = switch (style) {
            case QUICK -> quick;
            case NORMAL -> first(l.rig, "full", "open");
            case RARE -> first(l.rig, "open_shaking", "open_jumping", "open");
        };
        if (a == null) return;
        double delay = 0;
        if (style == Style.RARE && a != quick) {
            // Während des Drehens wackeln, dann zum Gewinn wild aufspringen (Deckel öffnet ab 0,5 s im Clip)
            RigData.Anim shake = l.rig.anim("shake");
            delay = Math.max(0, REVEAL - 0.5);
            l.player.play(shake, now, 0);
            l.pending = a;
            l.pendingAt = now + delay;
        } else {
            l.player.play(a, now, 1);
            l.pending = null;
        }
        l.opening = true;
        l.openUntil = now + Math.max(delay + a.length(), hold);
    }

    public void shutdown() {
        if (task != null) task.cancel();
        task = null;
        for (String k : new ArrayList<>(live.keySet())) detach(k);
    }

    private void tick() {
        ticks++;
        boolean even = ticks % STEP == 0, check = ticks % 20 == 0;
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
            boolean watched = false, keyNear = false;
            for (Player p : at.getWorld().getPlayers()) {
                double d = p.getLocation().distanceSquared(at);
                if (d <= RANGE * RANGE) watched = true;
                if (check && d <= KEY_RANGE * KEY_RANGE && plugin.keys().count(p.getUniqueId(), l.mode, l.key) > 0) keyNear = true;
            }
            if (!watched) continue;
            schedule(l, check, keyNear);
            pose(l, true, l.opening ? 1 : STEP);
        }
    }

    private void schedule(Live l, boolean check, boolean keyNear) {
        double now = now();
        RigData.Anim idle = l.rig.anim(l.rig.idle), shake = l.rig.anim("shake"), spin = l.rig.anim("360");
        var rnd = java.util.concurrent.ThreadLocalRandom.current();
        if (l.opening) {
            if (l.pending != null && now >= l.pendingAt) {
                l.player.play(l.pending, now, 1, 0.15);
                l.pending = null;
            }
            if (now >= l.openUntil) {
                l.opening = false;
                l.openUntil = 0;
                l.nextShake = now + 4;
                l.nextSpin = Math.max(l.nextSpin, now + 20);
                l.player.play(idle, now, 0, CLOSE_BLEND);
            }
            return;
        }
        RigData.Anim cur = l.player.current();
        if (cur != null && cur != idle && l.player.done(now)) {   // Wackeln oder Drehen vorbei
            l.player.play(idle, now, 0);
            cur = idle;
        }
        if (!check || (cur != null && cur != idle)) return;
        if (shake != null && keyNear && now >= l.nextShake) {
            l.player.play(shake, now, 1);
            l.nextShake = now + shake.length() + 5 + rnd.nextDouble(4);
        } else if (spin != null && now >= l.nextSpin) {
            if (l.nextSpin > 0) l.player.play(spin, now, 1);
            l.nextSpin = now + 25 + rnd.nextDouble(20);
        }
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
            if (smooth) {
                e.setInterpolationDelay(0);
                e.setInterpolationDuration(dur);
            }
            e.setTransformation(RigData.transform(m));
            Location pl = e.getLocation();
            if (pl.distanceSquared(at) > 1e-6 || Math.abs(Location.normalizeYaw(pl.getYaw() - at.getYaw())) > 0.01f) e.teleport(at);
        }
    }
}
