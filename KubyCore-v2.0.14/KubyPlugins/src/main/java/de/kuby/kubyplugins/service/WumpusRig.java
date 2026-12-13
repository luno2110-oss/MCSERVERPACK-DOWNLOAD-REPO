package de.kuby.kubyplugins.service;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Animation der Discord-Statue (13.12.2026, Besitzer: „Ersetzte das Alte Wumpus Model mit diesem hier inklusive
 * animationen“). Das Blockbench-Modell hat sechs Animationen: idle (Schleife), animation, look_around, cheer, dance,
 * bow. Ein Item-Modell kann sich nicht bewegen, darum besteht der Wumpus aus Teilen: je bewegtem Knochen eine eigene
 * Item-Anzeige (kuby:deco/wumpus_&lt;teil&gt;, gebaut von tools/build_wumpus.py), die der Server alle {@value #STEP}
 * Ticks auf die Pose dreht; der Client blendet weich dazwischen. Die Statue selbst zeigt den unbewegten Rest (beim
 * neuen Wumpus ein leeres Modell, denn auch der Rumpf bewegt sich) und trägt die Teile.
 *
 * <ul>
 *   <li>Knochen, Animationen und Rechnung: {@link RigData} aus {@code deco/wumpus_rig.json}.</li>
 *   <li>Die Ruhe-Animation läuft in Schleife, alle {@value #EXTRA_MIN} bis {@value #EXTRA_MAX} s kommt eine der
 *       anderen, danach geht es weich zurück.</li>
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
    /** Pause zwischen zwei Extra-Animationen (Umschauen, Jubeln, Tanzen, Verbeugen), Sekunden. */
    static final double EXTRA_MIN = 12, EXTRA_MAX = 30;
    static final double RANGE = 64;
    static final String MODEL_FULL = "deco/wumpus";
    public static final String RESOURCE_PATH = "deco/wumpus_rig.json";

    private final KubyPlugins plugin;
    private final NamespacedKey statueKey, partKey;
    private final RigData data;
    private final java.util.Random random = new java.util.Random();
    private final Map<UUID, Rig> rigs = new HashMap<>();
    private BukkitTask task;
    private long ticks;

    private static final class Rig {
        final ItemDisplay anchor;
        final List<ItemDisplay> parts = new ArrayList<>();
        final List<RigData.Part> of = new ArrayList<>();
        final RigData.Player player;
        /** Wann die nächste Extra-Animation kommt (Sekunden, eigene Uhr). */
        double nextExtra;

        Rig(ItemDisplay anchor, RigData.Player player, double nextExtra) {
            this.anchor = anchor;
            this.player = player;
            this.nextExtra = nextExtra;
        }
    }

    WumpusRig(KubyPlugins plugin, NamespacedKey statueKey) {
        this.plugin = plugin;
        this.statueKey = statueKey;
        this.partKey = new NamespacedKey(plugin, "wumpus_teil");
        RigData d = null;
        try (InputStream in = plugin.getResource(RESOURCE_PATH)) {
            if (in != null) d = RigData.load(in);
        } catch (Exception ex) {
            plugin.getLogger().warning("Wumpus-Animation nicht geladen: " + ex);
        }
        this.data = d;
        if (data == null || data.body() == null || data.anims.isEmpty()) return;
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
        RigData.Part body = data.body();
        // Ältere Wumpus-Statuen zeigen noch das Gesamtmodell oder den alten Körper: werden mit umgestellt
        if (model == null || !(model.equals("kuby:" + MODEL_FULL) || model.equals(body.model())
                || model.startsWith("kuby:deco/wumpus"))) return;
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
        double now = now();
        RigData.Anim idle = idleAnim();
        // Versatz je Statue, damit zwei Statuen nicht im Gleichschritt laufen
        double phase = (anchor.getUniqueId().getLeastSignificantBits() & 0xFFFF) / 65535.0 * Math.max(1, idle.length());
        Rig rig = new Rig(anchor, new RigData.Player(data, idle, now - phase), now + EXTRA_MIN + random.nextDouble() * (EXTRA_MAX - EXTRA_MIN));
        String group = anchor.getPersistentDataContainer().get(statueKey, PersistentDataType.STRING);
        anchor.setItemStack(item(data.body().model()));
        Location at = anchor.getLocation();
        for (RigData.Part p : data.parts) {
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

    private double now() {
        return ticks / 20.0;
    }

    private RigData.Anim idleAnim() {
        RigData.Anim a = data.anim(data.idle);
        return a != null ? a : data.anims.get(0);
    }

    /** Ruhe-Animation in Schleife; alle 12 bis 30 s eine der anderen (Tanzen zweimal), danach zurück zur Ruhe. */
    private void schedule(Rig rig) {
        double now = now();
        RigData.Anim idle = idleAnim();
        if (rig.player.current() != idle && rig.player.done(now)) {
            rig.player.play(idle, now, 0);
            rig.nextExtra = now + EXTRA_MIN + random.nextDouble() * (EXTRA_MAX - EXTRA_MIN);
        } else if (rig.player.current() == idle && now >= rig.nextExtra && data.anims.size() > 1) {
            RigData.Anim pick;
            do pick = data.anims.get(random.nextInt(data.anims.size())); while (pick == idle);
            rig.player.play(pick, now, 2);
        }
    }

    private void pose(Rig rig, boolean smooth) {
        schedule(rig);
        Matrix4d[] bones = data.bones(rig.player.sample(now()));
        Matrix4d base = matrix(rig.anchor.getTransformation());
        Location at = rig.anchor.getLocation();
        for (int i = 0; i < rig.parts.size(); i++) {
            ItemDisplay e = rig.parts.get(i);
            if (!e.isValid()) continue;
            Matrix4d m = new Matrix4d(base).mul(data.part(bones, rig.of.get(i).bone()));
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
}
