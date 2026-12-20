package de.kuby.kubysmp.boss;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Boss-Kit (Luca 20.12.2026): In der Arena kämpft jeder mit demselben SMP-Loadout ohne Blöcke, Spitzhacke und Elytra.
 * Die eigenen Sachen werden vorher in {@code plugins/KubySMP/boss/inventare/<uuid>.yml} gesichert (übersteht Absturz und
 * Neustart) und nach dem Kampf, beim Tod oder beim Verlassen zurückgegeben. Kit-Items tragen die Marke „boss_kit“ und
 * verschwinden dabei. Die Beute (Götterhammer beim allerersten Sieg, sonst Herobrines Streitkolben) trägt „boss_beute“:
 * wer sie am Ende hat, behält sie (bei vollem Inventar in die Abholbox).
 */
public final class BossKit {

    private final BossArena arena;
    private final NamespacedKey keyKit, keyBeute;
    private final File ordner;

    public BossKit(BossArena arena) {
        this.arena = arena;
        this.keyKit = new NamespacedKey(arena.plugin(), "boss_kit");
        this.keyBeute = new NamespacedKey(arena.plugin(), "boss_beute");
        this.ordner = new File(arena.plugin().getDataFolder(), "boss/inventare");
        ordner.mkdirs();
    }

    private File datei(UUID id) {
        return new File(ordner, id + ".yml");
    }

    public boolean gesichert(UUID id) {
        return datei(id).isFile();
    }

    /** Eigene Sachen sichern und das Kit anlegen. */
    public void ausruesten(Player p) {
        if (!gesichert(p.getUniqueId())) {
            YamlConfiguration y = new YamlConfiguration();
            ItemStack[] inhalt = p.getInventory().getContents();
            for (int i = 0; i < inhalt.length; i++) if (inhalt[i] != null && !inhalt[i].getType().isAir()) y.set("inv." + i, inhalt[i]);
            y.set("groesse", inhalt.length);
            y.set("level", p.getLevel());          // Vanilla-Level: die XP-Fläschchen aus dem Kit sollen nichts einbringen
            y.set("exp", (double) p.getExp());
            try {
                y.save(datei(p.getUniqueId()));
            } catch (IOException e) {
                arena.plugin().getLogger().warning("[Boss] Inventar von " + p.getName() + " nicht gesichert: " + e.getMessage());
                return;                         // ohne Sicherung kein Kit (sonst wären die Sachen weg)
            }
        }
        p.getInventory().clear();
        var inv = p.getInventory();
        inv.setHelmet(kit(Material.DIAMOND_HELMET, Enchantment.PROTECTION, 4, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1,
                Enchantment.RESPIRATION, 3, Enchantment.AQUA_AFFINITY, 1));
        inv.setChestplate(kit(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 4, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1));
        inv.setLeggings(kit(Material.DIAMOND_LEGGINGS, Enchantment.PROTECTION, 4, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1));
        inv.setBoots(kit(Material.DIAMOND_BOOTS, Enchantment.PROTECTION, 4, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1,
                Enchantment.FEATHER_FALLING, 4, Enchantment.DEPTH_STRIDER, 3));
        // Inhalt nach Luca (20.12.2026)
        inv.setItemInOffHand(kit(Material.TOTEM_OF_UNDYING));
        inv.setItem(0, kit(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 5, Enchantment.FIRE_ASPECT, 2, Enchantment.SWEEPING_EDGE, 3,
                Enchantment.KNOCKBACK, 1, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1));
        inv.setItem(1, kit(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 5, Enchantment.EFFICIENCY, 5, Enchantment.UNBREAKING, 3,
                Enchantment.MENDING, 1));
        inv.setItem(2, kit(Material.BOW, Enchantment.POWER, 5, Enchantment.PUNCH, 2, Enchantment.FLAME, 1, Enchantment.INFINITY, 1,
                Enchantment.UNBREAKING, 3));
        inv.setItem(3, menge(kit(Material.GOLDEN_APPLE), 32));
        inv.setItem(4, menge(kit(Material.ENDER_PEARL), 16));
        inv.setItem(5, menge(kit(Material.WIND_CHARGE), 64));
        inv.setItem(6, menge(kit(Material.GOLDEN_CARROT), 64));
        inv.setItem(7, trank(PotionType.STRONG_HEALING));
        inv.setItem(8, kit(Material.TOTEM_OF_UNDYING));
        inv.setItem(9, trank(PotionType.STRONG_HEALING));
        inv.setItem(10, trank(PotionType.STRONG_HEALING));
        inv.setItem(11, trank(PotionType.STRONG_STRENGTH));
        inv.setItem(12, trank(PotionType.STRONG_STRENGTH));
        inv.setItem(13, trank(PotionType.STRONG_STRENGTH));
        inv.setItem(14, trank(PotionType.STRONG_SWIFTNESS));
        inv.setItem(15, trank(PotionType.STRONG_SWIFTNESS));
        inv.setItem(16, trank(PotionType.STRONG_SWIFTNESS));
        for (int i = 18; i < 24; i++) inv.setItem(i, kit(Material.TOTEM_OF_UNDYING));
        inv.setItem(24, kit(Material.SHIELD));
        inv.setItem(25, menge(kit(Material.EXPERIENCE_BOTTLE), 64));
        inv.setItem(26, kit(Material.ARROW));
        inv.setItem(17, menge(kit(Material.ENDER_PEARL), 16));   // zweiter Stapel Enderperlen (Luca)
        var max = p.getAttribute(Attribute.MAX_HEALTH);
        if (max != null) p.setHealth(max.getValue());
        p.setFoodLevel(20);
        p.setSaturation(20);
        p.setFireTicks(0);
    }

    /**
     * Eigene Sachen zurück, Kit weg. Beute bleibt nur nach einem Sieg beim Spieler (bei vollem Inventar Abholbox).
     * Gibt false zurück, wenn nichts gesichert war.
     */
    public boolean zurueck(Player p, boolean behalteBeute) {
        File f = datei(p.getUniqueId());
        if (!f.isFile()) return false;
        List<ItemStack> beute = new ArrayList<>();
        // Beute nur nach einem Sieg; einen Seelenbogen (höchstens 3 auf dem Server) behält man immer
        for (ItemStack it : p.getInventory().getContents())
            if ((behalteBeute && istBeute(it)) || arena.hero().istBogen(it)) beute.add(it);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        ItemStack[] inhalt = new ItemStack[Math.max(p.getInventory().getSize(), y.getInt("groesse", 41))];
        var sek = y.getConfigurationSection("inv");
        if (sek != null) for (String k : sek.getKeys(false)) {
            try {
                int i = Integer.parseInt(k);
                if (i >= 0 && i < inhalt.length) inhalt[i] = sek.getItemStack(k);
            } catch (NumberFormatException ignored) {
            }
        }
        p.getInventory().clear();
        ItemStack[] passend = new ItemStack[p.getInventory().getContents().length];
        System.arraycopy(inhalt, 0, passend, 0, Math.min(inhalt.length, passend.length));
        p.getInventory().setContents(passend);
        p.setLevel(y.getInt("level", p.getLevel()));
        p.setExp((float) y.getDouble("exp", p.getExp()));
        f.delete();
        if (!beute.isEmpty()) {
            arena.core().abholbox().give(p, beute.toArray(new ItemStack[0]));      // bei vollem Inventar: Abholbox
        }
        return true;
    }

    public boolean istKit(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(keyKit, PersistentDataType.BYTE);
    }

    public boolean istBeute(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(keyBeute, PersistentDataType.BYTE);
    }

    /** Ein Item als Beute markieren (Götterhammer oder Streitkolben). */
    public ItemStack alsBeute(ItemStack it) {
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(keyBeute, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack kit(Material mat, Object... ench) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        for (int i = 0; i + 1 < ench.length; i += 2) m.addEnchant((Enchantment) ench[i], (Integer) ench[i + 1], true);
        m.getPersistentDataContainer().set(keyKit, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    private static ItemStack menge(ItemStack it, int n) {
        it.setAmount(n);
        return it;
    }

    private ItemStack trank(PotionType typ) {
        ItemStack it = kit(Material.SPLASH_POTION);
        PotionMeta m = (PotionMeta) it.getItemMeta();
        m.setBasePotionType(typ);
        it.setItemMeta(m);
        return it;
    }
}
