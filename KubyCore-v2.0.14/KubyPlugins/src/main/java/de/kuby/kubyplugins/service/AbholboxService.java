package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Die eine Abholbox (seit 14.12.2026, vorher gab es dazu die Shop-Abholbox mit XP-Seiten): Shop-Käufe, XP-Shop,
 * Order-Lieferungen, Belohnungen und alles, was bei vollem Inventar nicht passt, wartet hier. Inhalt je Modus (über
 * ModeService), Seiten für alle Modi gemeinsam. Seite 1 ist frei, weitere gibt es für XP oder Juwelen.
 * Lieferungen gehen nie verloren: auch über die Seiten hinaus wird eingelagert, nur Shop-Käufe brauchen freien Platz.
 */
public final class AbholboxService {

    /** Plätze (Stapel) je Seite. */
    public static final int PAGE = 45;

    private final KubyPlugins plugin;
    private final File file;
    private final File pagesFile;
    private final Map<UUID, List<ItemStack>> boxes = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pages = new ConcurrentHashMap<>();

    public AbholboxService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "abholbox.yml");
        this.pagesFile = new File(plugin.getDataFolder(), "abholbox_seiten.yml");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String key : yml.getKeys(false)) {
            List<ItemStack> items = new ArrayList<>();
            for (Object o : yml.getList(key, List.of())) {
                if (o instanceof ItemStack item) items.add(item);
            }
            boxes.put(UUID.fromString(key), items);
        }
        YamlConfiguration p = YamlConfiguration.loadConfiguration(pagesFile);
        for (String key : p.getKeys(false)) pages.put(UUID.fromString(key), Math.max(1, p.getInt(key)));
    }

    // ---------- Inhalt ----------

    /** Legt ein Item ab (stapelt auf gleiche Items). Nimmt immer an, auch über die freigeschalteten Seiten hinaus. */
    public synchronized void add(UUID id, ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) return;
        List<ItemStack> list = box(id);
        ItemStack rest = item.clone();
        for (ItemStack have : list) {
            if (rest.getAmount() <= 0) break;
            if (!have.isSimilar(rest)) continue;
            int room = have.getMaxStackSize() - have.getAmount();
            if (room <= 0) continue;
            int move = Math.min(room, rest.getAmount());
            have.setAmount(have.getAmount() + move);
            rest.setAmount(rest.getAmount() - move);
        }
        while (rest.getAmount() > 0) {
            ItemStack part = rest.clone();
            part.setAmount(Math.min(rest.getAmount(), Math.max(1, rest.getMaxStackSize())));
            rest.setAmount(rest.getAmount() - part.getAmount());
            list.add(part);
        }
        save();
    }

    private List<ItemStack> box(UUID id) {
        drainLegacy(id);
        return boxes.computeIfAbsent(id, k -> new ArrayList<>());
    }

    /** Alte Shop-Abholbox (shopstorage.yml) einmalig hierher umziehen: Items und freigeschaltete Seiten. */
    private void drainLegacy(UUID id) {
        ShopStorageService old = plugin.shopStorage();
        if (old == null) return;
        int oldPages = old.unlockedPages(id);
        if (oldPages > 1 && pages.getOrDefault(id, 1) < oldPages) {
            pages.put(id, Math.min(maxPages(), oldPages));
            savePages();
        }
        List<ItemStack> moved = old.drain(id);
        if (moved.isEmpty()) return;
        List<ItemStack> list = boxes.computeIfAbsent(id, k -> new ArrayList<>());
        for (ItemStack it : moved) if (it != null && !it.getType().isAir()) list.add(it.clone());
        save();
    }

    public synchronized List<ItemStack> items(UUID id) {
        return new ArrayList<>(box(id));
    }

    public synchronized int size(UUID id) {
        return box(id).size();
    }

    /** Nimmt den Stapel an Stelle index heraus (null, wenn es ihn nicht gibt). */
    public synchronized ItemStack take(UUID id, int index) {
        List<ItemStack> list = box(id);
        if (index < 0 || index >= list.size()) return null;
        ItemStack it = list.remove(index);
        save();
        return it;
    }

    /** Entnimmt alle Items. Der Aufrufer muss nicht Passendes wieder einlagern. */
    public synchronized List<ItemStack> takeAll(UUID id) {
        drainLegacy(id);
        List<ItemStack> items = boxes.remove(id);
        save();
        return items == null ? new ArrayList<>() : items;
    }

    public synchronized void importItems(UUID id, List<ItemStack> list) {
        if (list == null || list.isEmpty()) boxes.remove(id);
        else boxes.put(id, new ArrayList<>(list));
        save();
    }

    // ---------- Geben (Inventar zuerst, Rest in die Abholbox) ----------

    /**
     * Gibt Items ins Inventar. Was nicht passt, kommt in die Abholbox statt auf den Boden (Bug-Meldung 14.12.2026:
     * XP-Shop bei vollem Inventar). Sagt dem Spieler Bescheid und gibt die Zahl der eingelagerten Stapel zurück.
     */
    public int give(Player p, ItemStack... items) {
        int boxed = 0;
        for (ItemStack it : items) {
            if (it == null || it.getType().isAir()) continue;
            for (ItemStack rest : p.getInventory().addItem(it.clone()).values()) {
                add(p.getUniqueId(), rest);
                boxed++;
            }
        }
        if (boxed > 0) Msg.send(p, "<yellow>Inventar voll: <white>" + boxed + (boxed == 1 ? " Stapel liegt" : " Stapel liegen")
                + " in deiner Abholbox. <gray>/abholbox");
        return boxed;
    }

    /** Ist Platz für so viele neue Stapel (für Shop-Käufe)? */
    public synchronized boolean hasRoom(UUID id, int stacks) {
        return size(id) + stacks <= capacity(id);
    }

    // ---------- Seiten ----------

    public int maxPages() {
        return Math.max(1, plugin.getConfig().getInt("abholbox.max-seiten", 5));
    }

    public synchronized int unlockedPages(UUID id) {
        drainLegacy(id);
        return Math.min(maxPages(), pages.getOrDefault(id, 1));
    }

    public synchronized int capacity(UUID id) {
        return unlockedPages(id) * PAGE;
    }

    /** Preis der Seite (2 bis max) in XP oder Juwelen. */
    public long cost(int page, boolean jewels) {
        List<Long> list = plugin.getConfig().getLongList(jewels ? "abholbox.juwelen" : "abholbox.xp");
        if (list.isEmpty()) list = jewels ? List.of(100L, 250L, 500L, 900L) : List.of(2000L, 5000L, 10000L, 20000L);
        int i = Math.max(0, Math.min(list.size() - 1, page - 2));
        return list.get(i);
    }

    /** Nächste Seite freischalten, mit XP oder Juwelen. Gibt null bei Erfolg zurück, sonst die Fehlermeldung. */
    public synchronized String unlock(Player p, boolean jewels) {
        UUID id = p.getUniqueId();
        int next = unlockedPages(id) + 1;
        if (next > maxPages()) return "Deine Abholbox hat schon alle " + maxPages() + " Seiten.";
        long cost = cost(next, jewels);
        if (jewels) {
            if (!plugin.jewels().take(id, cost)) return "Dir fehlen Juwelen (" + Msg.coins(cost) + " nötig).";
        } else {
            var stats = plugin.stats().get(id);
            if (stats.xp < cost) return "Dir fehlen noch " + Msg.coins(cost - stats.xp) + " XP.";
            stats.xp -= cost;
            plugin.stats().save();
        }
        pages.put(id, next);
        savePages();
        return null;
    }

    private void savePages() {
        YamlConfiguration out = new YamlConfiguration();
        pages.forEach((id, n) -> {
            if (n > 1) out.set(id.toString(), n);
        });
        try {
            plugin.getDataFolder().mkdirs();
            out.save(pagesFile);
        } catch (IOException e) {
            plugin.getLogger().warning("abholbox_seiten.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    /** Sammelt das Schreiben (siehe LazySave): viele Änderungen kurz nacheinander schreiben die Datei nur einmal. */
    private final LazySave lazy = new LazySave(this::writeNow);

    public void save() {
        lazy.mark();
    }

    private synchronized void writeNow() {
        YamlConfiguration out = new YamlConfiguration();
        boxes.forEach((id, items) -> {
            if (!items.isEmpty()) out.set(id.toString(), items);
        });
        try {
            plugin.getDataFolder().mkdirs();
            out.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("abholbox.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
