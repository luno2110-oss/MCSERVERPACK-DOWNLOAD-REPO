package de.kuby.kubyplugins.spawner;

import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** SELFTEST der Spawner: Tiere und Drops gültig, Shop-Preise, Stufen werden teurer und besser, Items behalten alles. */
public final class SpawnerCheck {

    private SpawnerCheck() {
    }

    public static String check(SpawnerService sv) {
        if (sv == null) return "Spawner-System nicht gestartet";
        List<String> err = new ArrayList<>();
        SpawnerMobs mobs = sv.mobs();
        if (mobs.shop().size() < 10) err.add("zu wenige Spawner im Shop (" + mobs.shop().size() + ")");
        for (SpawnerMobs.Mob m : mobs.all()) {
            if (!m.type().isAlive() || !m.type().isSpawnable()) err.add(m.type() + " ist kein Mob");
            if (m.buyable() && m.price() <= 0) err.add(m.type() + " ohne Preis");
            for (SpawnerMobs.Drop d : m.drops()) {
                if (d.max() < d.min() || d.chance() <= 0) err.add(m.type() + " Drop " + d.item() + " ungültig");
            }
        }
        // die Kisten-Spawner gibt es alle im System
        for (EntityType t : new EntityType[]{EntityType.PIG, EntityType.COW, EntityType.CHICKEN, EntityType.SHEEP, EntityType.ZOMBIE,
                EntityType.SKELETON, EntityType.SPIDER, EntityType.CAVE_SPIDER, EntityType.CREEPER, EntityType.BLAZE, EntityType.MAGMA_CUBE,
                EntityType.IRON_GOLEM}) {
            if (!mobs.known(t)) err.add("Kisten-Spawner " + t + " fehlt");
        }
        // Stufen: jede teurer, schneller und mit größerem Lager
        SpawnerService.Spawner s = new SpawnerService.Spawner("test", 0, 0, 0, EntityType.ZOMBIE);
        long lastPrice = 0, lastCap = 0;
        double lastRate = 0;
        for (int lvl = 1; lvl <= sv.maxLevel(); lvl++) {
            s.level = lvl;
            long price = sv.upgradePrice(s);
            long cap = sv.capacity(s);
            double rate = sv.mobsPerMinute(s);
            if (lvl < sv.maxLevel() && price <= lastPrice) err.add("Upgrade auf Stufe " + (lvl + 1) + " nicht teurer");
            if (lvl == sv.maxLevel() && price != -1) err.add("höchste Stufe hat noch ein Upgrade");
            if (cap <= lastCap || rate <= lastRate) err.add("Stufe " + lvl + " nicht besser");
            lastPrice = price;
            lastCap = cap;
            lastRate = rate;
        }
        // Qualitäten: jede besser und teurer
        long lastJewels = 0;
        for (SpawnerService.Quality q : SpawnerService.Quality.values()) {
            if (q == SpawnerService.Quality.NORMAL) continue;
            if (sv.jewels(q) <= lastJewels) err.add("Qualität " + q + " nicht teurer");
            lastJewels = sv.jewels(q);
        }
        // Items: Stapel mit Stufe und Qualität bleibt erhalten, schlichte Spawner und Kisten-Spawner werden erkannt
        ItemStack packed = sv.item(EntityType.BLAZE, 37, 4, SpawnerService.Quality.GOLD);
        SpawnerService.Info pi = sv.read(packed);
        if (pi == null || pi.type() != EntityType.BLAZE || pi.count() != 37 || pi.level() != 4 || pi.quality() != SpawnerService.Quality.GOLD) {
            err.add("Stapel-Item verliert Werte: " + pi);
        }
        SpawnerService.Info plain = sv.read(sv.plain(EntityType.COW, 5));
        if (plain == null || plain.type() != EntityType.COW || plain.count() != 1 || !plain.plain()) err.add("schlichter Spawner falsch: " + plain);
        if (sv.plain(EntityType.COW, 5).getAmount() != 5) err.add("schlichte Spawner nicht stapelbar");
        // Gold-Spawner: volles Lager wird verkauft, danach passt der Rest ins Lager (Geld bleibt im Spawner bereit)
        SpawnerService.Spawner g = new SpawnerService.Spawner("test", 0, 0, 0, EntityType.ZOMBIE);
        g.quality = SpawnerService.Quality.GOLD;
        long gcap = sv.capacity(g);
        g.items.put(org.bukkit.Material.ROTTEN_FLESH, gcap + 50);
        g.items.put(org.bukkit.Material.IRON_INGOT, 10L);
        long before = sv.storeValue(g);
        sv.autoSellFull(g);
        if (g.itemCount() > gcap) err.add("Auto-Verkauf lässt das Lager übervoll (" + g.itemCount() + " / " + gcap + ")");
        if (before > 0 && g.money < 1) err.add("Auto-Verkauf bei vollem Lager zahlt nichts");
        // Spawner-Drops: markiert, bringen weniger, bleiben aber verkaufbar (kein Sonder-Item)
        ItemStack drop = sv.drop(org.bukkit.Material.ROTTEN_FLESH, 5);
        if (SpawnerService.dropFactor(drop) >= 1) err.add("Spawner-Drops nicht markiert (Verkauf zum vollen Preis)");
        if (SpawnerService.dropFactor(new ItemStack(org.bukkit.Material.ROTTEN_FLESH, 5)) != 1) err.add("normale Items werden wie Spawner-Drops bewertet");
        if (de.kuby.kubyplugins.service.SellService.special(drop)) err.add("Spawner-Drops gelten als Sonder-Item (unverkäuflich)");
        // Filter: ausgeschaltete Drops kommen nicht ins Lager
        SpawnerService.Spawner f = new SpawnerService.Spawner("test", 0, 0, 0, EntityType.ZOMBIE);
        f.blocked.add(org.bukkit.Material.ROTTEN_FLESH);
        f.last = System.currentTimeMillis() - 3_600_000L;
        f.owner = new java.util.UUID(0, 1);
        f.quality = SpawnerService.Quality.SILBER;
        sv.produce(f, System.currentTimeMillis());
        if (f.items.containsKey(org.bukkit.Material.ROTTEN_FLESH)) err.add("Filter lässt ausgeschaltete Drops ins Lager");
        // Schnelle Klicks (Menü neu öffnen) legen nichts nach
        long t0 = System.currentTimeMillis();
        f.blocked.clear();
        f.items.clear();
        f.progress = 0;
        f.last = t0;
        for (int i = 0; i < 50; i++) sv.produce(f, t0 + i * 50L);
        if (f.itemCount() > 0) err.add("schnelle Klicks legen Drops nach (" + f.itemCount() + ")");
        // Würfeln: viele Mobs geben ungefähr den erwarteten Wert
        SpawnerMobs.Mob zombie = mobs.of(EntityType.ZOMBIE);
        long flesh = SpawnerMobs.roll(zombie, 10_000).getOrDefault(org.bukkit.Material.ROTTEN_FLESH, 0L);
        if (flesh < 8_000 || flesh > 12_000) err.add("Zombie-Drops weichen ab (" + flesh + " Fleisch für 10.000 Mobs)");
        return err.isEmpty() ? null : String.join("; ", err);
    }
}
