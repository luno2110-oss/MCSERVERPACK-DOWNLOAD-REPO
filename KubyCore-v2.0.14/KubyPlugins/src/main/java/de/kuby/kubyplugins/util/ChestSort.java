package de.kuby.kubyplugins.util;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Kisten sortieren (Luca 23.12.2026): gleiche Items zu vollen Stapeln zusammenlegen, dann in der Reihenfolge des
 * Kreativ-Inventars, gleiche Art nach Name, große Stapel zuerst. Es geht nie etwas verloren: erst wird alles gerechnet,
 * dann geschrieben; zusammengelegt braucht der Inhalt höchstens so viele Plätze wie vorher.
 */
public final class ChestSort {

    private ChestSort() {
    }

    private record Entry(ItemStack item, String name, String data) {
    }

    /** Sortiert die Plätze 0 bis size - 1, für die slots zutrifft; die anderen bleiben unberührt. false = war schon sortiert. */
    public static boolean sort(Inventory inv, int size, IntPredicate slots) {
        List<Integer> free = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < Math.min(size, inv.getSize()); i++) {
            if (!slots.test(i)) continue;
            free.add(i);
            ItemStack it = inv.getItem(i);
            if (it != null && !it.getType().isAir()) items.add(it.clone());
        }
        List<ItemStack> sorted = arrange(items);
        if (sorted.size() > free.size()) return false;   // kann nicht vorkommen, im Zweifel nichts anfassen
        boolean changed = false;
        for (int i = 0; i < free.size(); i++) {
            ItemStack want = i < sorted.size() ? sorted.get(i) : null, have = inv.getItem(free.get(i));
            boolean empty = have == null || have.getType().isAir();
            if (want == null ? empty : want.equals(have)) continue;
            inv.setItem(free.get(i), want);
            changed = true;
        }
        return changed;
    }

    public static boolean sort(Inventory inv) {
        return sort(inv, inv.getSize(), i -> true);
    }

    private static List<ItemStack> arrange(List<ItemStack> items) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack it : items) {
            for (ItemStack m : merged) {
                if (it.getAmount() <= 0) break;
                int room = m.getMaxStackSize() - m.getAmount();
                if (room <= 0 || !m.isSimilar(it)) continue;
                int n = Math.min(room, it.getAmount());
                m.setAmount(m.getAmount() + n);
                it.setAmount(it.getAmount() - n);
            }
            if (it.getAmount() > 0) merged.add(it);
        }
        List<Entry> l = new ArrayList<>();
        for (ItemStack it : merged) {
            l.add(new Entry(it, PlainTextComponentSerializer.plainText().serialize(it.effectiveName()),
                    it.hasItemMeta() ? it.getItemMeta().getAsString() : ""));
        }
        l.sort(Comparator.comparingInt((Entry e) -> e.item().getType().ordinal()).thenComparing(Entry::name)
                .thenComparing(Entry::data).thenComparingInt(e -> -e.item().getAmount()));
        return l.stream().map(Entry::item).toList();
    }

    /** Selbsttest: zufällige Kisten sortieren, der Inhalt muss gleich bleiben. */
    public static List<String> selfTest() {
        List<String> bad = new ArrayList<>();
        java.util.Random r = new java.util.Random(7);
        org.bukkit.Material[] mats = {org.bukkit.Material.STONE, org.bukkit.Material.OAK_LOG, org.bukkit.Material.ENDER_PEARL,
                org.bukkit.Material.DIAMOND_SWORD, org.bukkit.Material.BREAD, org.bukkit.Material.POTION};
        for (int round = 0; round < 60; round++) {
            Inventory inv = org.bukkit.Bukkit.createInventory(null, round % 2 == 0 ? 27 : 54);
            for (int i = 0; i < inv.getSize(); i++) {
                if (round != 0 && r.nextInt(4) == 0) continue;
                ItemStack it = new ItemStack(mats[r.nextInt(mats.length)]);
                it.setAmount(1 + r.nextInt(it.getMaxStackSize()));
                if (r.nextInt(3) == 0) {
                    String name = "Test " + r.nextInt(2);
                    it.editMeta(m -> m.customName(net.kyori.adventure.text.Component.text(name)));
                }
                inv.setItem(i, it);
            }
            int locked = round % 3 == 0 ? 5 : -1;
            ItemStack keep = locked < 0 ? null : inv.getItem(locked);
            java.util.Map<ItemStack, Integer> before = count(inv);
            sort(inv, inv.getSize(), i -> i != locked);
            if (!before.equals(count(inv))) bad.add("Runde " + round + ": Inhalt verändert");
            if (locked >= 0 && !java.util.Objects.equals(keep, inv.getItem(locked))) bad.add("Runde " + round + ": gesperrter Platz verändert");
            if (sort(inv, inv.getSize(), i -> i != locked)) bad.add("Runde " + round + ": zweites Sortieren ändert noch etwas");
        }
        return bad;
    }

    private static java.util.Map<ItemStack, Integer> count(Inventory inv) {
        java.util.Map<ItemStack, Integer> m = new java.util.HashMap<>();
        for (ItemStack it : inv.getContents()) if (it != null && !it.getType().isAir()) m.merge(it.asOne(), it.getAmount(), Integer::sum);
        return m;
    }
}
