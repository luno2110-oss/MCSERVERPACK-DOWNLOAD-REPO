package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.KubyPlugins;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pulsive Boost (Luca 21.12.2026): zweite Elytra-Verzauberung neben Flares, man wählt eine von beiden. Mit einer
 * Heronite-Rakete in der Hand gibt ein Rechtsklick im Flug einen einzigen Überschall-Stoß (kein Dauerantrieb wie eine
 * normale Rakete). Höchstens 3 Raketen im Inventar, 1:30 Abklingzeit zwischen zwei Stößen. Rakete: 8 Feuerwerksraketen
 * um einen Spectrical Orb. Werte in der KubyCore-config unter pulsiv.*.
 */
public final class PulsivBoost implements Listener {

    public static final NamespacedKey KEY_PULSIV = new NamespacedKey("kubysmp", "pulsiv");
    public static final NamespacedKey KEY_PULSIV_BUCH = new NamespacedKey("kubysmp", "pulsiv_buch");
    public static final NamespacedKey KEY_RAKETE = new NamespacedKey("kubysmp", "heronite_rakete");
    /** FE-15 Elytra (Luca 21.12.2026): Flares und Pulsive Boost zusammen, 22 Flares, 5 Raketen, nur 5 auf dem Server. */
    public static final NamespacedKey KEY_FE15 = new NamespacedKey("kubysmp", "fe15");
    public static final int FE15_MAX = 5, FE15_FLARES = 22, FE15_RAKETEN = 5;
    static final String CFG_CD = "pulsiv.cooldown-sekunden", CFG_MAX = "pulsiv.max-raketen", CFG_STAERKE = "pulsiv.staerke";

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final KubyPlugins core;
    private final JavaPlugin plugin;
    private final Map<UUID, Long> bereitAb = new HashMap<>();

    public PulsivBoost(KubyPlugins core, JavaPlugin plugin, HeroItems hero) {
        this.core = core;
        this.plugin = plugin;
        core.getConfig().addDefault(CFG_CD, 90L);
        core.getConfig().addDefault(CFG_MAX, 3L);
        core.getConfig().addDefault(CFG_STAERKE, 34L);
        NamespacedKey rk = new NamespacedKey(plugin, "heronite_rakete");
        Bukkit.removeRecipe(rk);
        ItemStack drei = rakete(3);
        ShapedRecipe r = new ShapedRecipe(rk, drei);
        r.shape("RRR", "ROR", "RRR");
        r.setIngredient('R', Material.FIREWORK_ROCKET);
        r.setIngredient('O', new RecipeChoice.ExactChoice(hero.orb()));
        Bukkit.addRecipe(r);
        hero.erlaubeRezept(rk);
        // Mehr als erlaubt im Inventar (Truhe, Craften, Handel …): Überschuss fällt vor die Füße
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) kappen(p);
        }, 40L, 20L);
    }

    private int cooldown() {
        return (int) Math.max(0, Math.min(3600, core.getConfig().getLong(CFG_CD, 90)));
    }

    private int maxRaketen() {
        return (int) Math.max(1, Math.min(64, core.getConfig().getLong(CFG_MAX, 3)));
    }

    /** 3 Raketen, wer eine FE-15 Elytra dabei hat (angezogen oder im Inventar): 5. */
    private int maxRaketen(Player p) {
        if (istFe15(p.getInventory().getChestplate())) return Math.max(maxRaketen(), FE15_RAKETEN);
        for (ItemStack it : p.getInventory().getContents()) if (istFe15(it)) return Math.max(maxRaketen(), FE15_RAKETEN);
        return maxRaketen();
    }

    /** Stoß in Blöcken pro Sekunde geteilt durch 20 (34 = 68 Blöcke/s Anfangstempo). */
    private double staerke() {
        return Math.max(5, Math.min(100, core.getConfig().getLong(CFG_STAERKE, 34))) / 10.0;
    }

    // ---------- Items ----------

    public static ItemStack pulsivBuch() {
        ItemStack it = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta m = it.getItemMeta();
        m.displayName(MM.deserialize("<!i><#8A6BFF><b>Verzauberung: Pulsive Boost"));
        m.lore(List.of(MM.deserialize("<!i><gray>Zieh das Buch auf eine <white>Elytra</white>."),
                MM.deserialize("<!i><gray>Im Flug: Rechtsklick mit einer <#14FFF7>Heronite-Rakete</#14FFF7>"),
                MM.deserialize("<!i><gray>= ein Überschall-Stoß nach vorn."),
                MM.deserialize("<!i><dark_gray>1:30 Abklingzeit · höchstens 3 Raketen"),
                MM.deserialize("<!i><red>Nur eins: Flares oder Pulsive Boost")));
        m.setEnchantmentGlintOverride(true);
        m.getPersistentDataContainer().set(KEY_PULSIV_BUCH, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    public static ItemStack rakete(int n) {
        ItemStack it = new ItemStack(Material.FIREWORK_ROCKET);
        ItemMeta m = it.getItemMeta();
        m.displayName(MM.deserialize("<!i><#14FFF7><b>Heronite-Rakete"));
        m.lore(List.of(MM.deserialize("<!i><gray>Nur mit <#8A6BFF>Pulsive Boost</#8A6BFF> auf der Elytra."),
                MM.deserialize("<!i><gray>Im Flug Rechtsklick: Überschall-Stoß."),
                MM.deserialize("<!i><dark_gray>Kein Dauerantrieb · höchstens 3 dabei")));
        m.setEnchantmentGlintOverride(true);
        m.getPersistentDataContainer().set(KEY_RAKETE, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        it.setAmount(Math.max(1, Math.min(64, n)));
        return it;
    }

    public static boolean istRakete(ItemStack it) {
        return it != null && it.getType() == Material.FIREWORK_ROCKET && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(KEY_RAKETE, PersistentDataType.BYTE);
    }

    static boolean istBuch(ItemStack it) {
        return it != null && it.getType() == Material.ENCHANTED_BOOK && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(KEY_PULSIV_BUCH, PersistentDataType.BYTE);
    }

    public static boolean hatPulsiv(ItemStack it) {
        return it != null && it.getType() == Material.ELYTRA && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(KEY_PULSIV, PersistentDataType.BYTE);
    }

    public static boolean istFe15(ItemStack it) {
        return it != null && it.getType() == Material.ELYTRA && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(KEY_FE15, PersistentDataType.STRING);
    }

    // ---------- FE-15 Elytra (nur 5 auf dem Server) ----------

    /** Die FE-15 Elytra mit Seriennummer (1 bis 5; 0 = Admin-Test, zählt nicht). */
    public static ItemStack fe15(int nr) {
        ItemStack it = new ItemStack(Material.ELYTRA);
        ItemMeta m = it.getItemMeta();
        m.displayName(MM.deserialize("<!i><gradient:#FF3B3B:#FFB02E><b>FE-15 Elytra</b></gradient>"));
        m.lore(List.of(MM.deserialize("<!i><#FFB02E>Flares <dark_gray>· <gray>22 Stück"),
                MM.deserialize("<!i><#8A6BFF>Pulsive Boost <dark_gray>· <gray>5 Heronite-Raketen"),
                MM.deserialize("<!i><gray>Beides zusammen, nur auf dieser Elytra."),
                MM.deserialize(nr > 0 ? "<!i><dark_gray>Nr. " + nr + " von " + FE15_MAX + " auf dem Server" : "<!i><dark_gray>Test-Exemplar")));
        m.setEnchantmentGlintOverride(true);
        m.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true);
        m.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        m.getPersistentDataContainer().set(SeelenBogen.KEY_FLARES, PersistentDataType.BYTE, (byte) 1);
        m.getPersistentDataContainer().set(KEY_PULSIV, PersistentDataType.BYTE, (byte) 1);
        m.getPersistentDataContainer().set(KEY_FE15, PersistentDataType.STRING, nr + ":" + UUID.randomUUID());
        it.setItemMeta(m);
        return it;
    }

    /** Wie viele FE-15 sind schon ausgegeben? */
    public static int fe15Ausgegeben(JavaPlugin plugin) {
        return org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new java.io.File(plugin.getDataFolder(), "fe15.yml")).getInt("ausgegeben", 0);
    }

    /**
     * Neue FE-15 ausgeben (Kiste, später zweiter End-Boss), wenn noch eine der 5 frei ist; sonst null. Wird gezählt und mit
     * Spieler und Grund in fe15.yml notiert, auch wenn eine verloren geht.
     */
    public static synchronized ItemStack neueFe15(JavaPlugin plugin, String spieler, String grund) {
        java.io.File f = new java.io.File(plugin.getDataFolder(), "fe15.yml");
        org.bukkit.configuration.file.YamlConfiguration y = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f);
        int n = y.getInt("ausgegeben", 0);
        if (n >= FE15_MAX) return null;
        y.set("ausgegeben", n + 1);
        y.set("liste." + (n + 1), spieler + " · " + grund + " · " + java.time.LocalDate.now());
        try {
            y.save(f);
        } catch (java.io.IOException e) {
            return null;
        }
        plugin.getLogger().info("[FE-15] Elytra " + (n + 1) + "/" + FE15_MAX + " an " + spieler + " (" + grund + ")");
        return fe15(n + 1);
    }

    // ---------- Buch auf die Elytra ----------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBuch(InventoryClickEvent e) {
        ItemStack buch = e.getCursor(), ziel = e.getCurrentItem();
        if (!istBuch(buch) || ziel == null || ziel.getType() != Material.ELYTRA) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (hatPulsiv(ziel)) {
            p.sendActionBar(MM.deserialize("<gray>Diese Elytra hat schon Pulsive Boost."));
            return;
        }
        if (SeelenBogen.hatFlares(ziel)) {
            p.sendActionBar(MM.deserialize("<red>Nur eins geht: <white>Flares</white> oder <white>Pulsive Boost</white>. Diese Elytra hat Flares."));
            p.playSound(p.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.6f, 1.4f);
            return;
        }
        ItemMeta m = ziel.getItemMeta();
        m.getPersistentDataContainer().set(KEY_PULSIV, PersistentDataType.BYTE, (byte) 1);
        List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
        lore.add(0, MM.deserialize("<!i><#8A6BFF>Pulsive Boost"));
        m.lore(lore);
        ziel.setItemMeta(m);
        e.setCurrentItem(ziel);
        buch.setAmount(buch.getAmount() - 1);
        p.setItemOnCursor(buch.getAmount() <= 0 ? null : buch);
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1.2f);
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.4f);
        p.sendMessage(MM.deserialize("<#8A6BFF>Pulsive Boost</#8A6BFF> <gray>auf die Elytra gebracht. Im Flug Rechtsklick mit einer "
                + "<#14FFF7>Heronite-Rakete</#14FFF7> = Überschall-Stoß (alle " + zeit(cooldown()) + ")."));
    }

    // ---------- Stoß ----------

    @EventHandler(priority = EventPriority.LOWEST)
    public void onKlick(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack hand = e.getItem();
        if (!istRakete(hand)) return;
        // nie wie eine normale Rakete zünden (kein Dauerantrieb, kein Feuerwerk am Boden)
        e.setCancelled(true);
        e.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        Player p = e.getPlayer();
        if (!p.isGliding()) {
            p.sendActionBar(MM.deserialize("<gray>Heronite-Raketen zünden nur im Flug mit der Elytra."));
            return;
        }
        if (!hatPulsiv(p.getInventory().getChestplate())) {
            p.sendActionBar(MM.deserialize("<red>Deine Elytra braucht <#8A6BFF>Pulsive Boost</#8A6BFF>."));
            p.playSound(p.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.6f, 1.4f);
            return;
        }
        long jetzt = System.currentTimeMillis();
        long ab = bereitAb.getOrDefault(p.getUniqueId(), 0L);
        if (ab > jetzt) {
            p.sendActionBar(MM.deserialize("<gray>Pulsive Boost lädt · noch <white>" + zeit((int) ((ab - jetzt + 999) / 1000)) + "</white>"));
            p.playSound(p.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.5f, 1.8f);
            return;
        }
        bereitAb.put(p.getUniqueId(), jetzt + cooldown() * 1000L);
        hand.setAmount(hand.getAmount() - 1);
        stoss(p);
    }

    /** Ein einziger Stoß: 3 Ticks lang Tempo halten (gegen den Luftwiderstand), danach gleitet man frei weiter. */
    private void stoss(Player p) {
        Vector dir = p.getLocation().getDirection().normalize();
        double v = staerke();
        Location hinten = p.getLocation().add(0, 0.6, 0).subtract(dir.clone().multiply(1.5));
        SeelenBogen.schockwelle(plugin, hinten, dir.clone(), 1.3);
        p.playSound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 1.5f, 0.7f);
        p.setVelocity(dir.clone().multiply(v));
        p.sendActionBar(MM.deserialize("<#8A6BFF><b>PULSIVE BOOST</b> <gray>· nächster in <white>" + zeit(cooldown()) + "</white>"));
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (++t > 3 || !p.isOnline() || !p.isGliding()) {
                    cancel();
                    return;
                }
                Vector d = p.getLocation().getDirection().normalize();
                if (p.getVelocity().length() < v * 0.92) p.setVelocity(d.multiply(v * 0.92));
                p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, 0.6, 0), 6, 0.3, 0.3, 0.3, 0.02, null, true);
                p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 0.6, 0), 4, 0.2, 0.2, 0.2, 0.05, null, true);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    // ---------- höchstens 3 Raketen ----------

    private int anzahl(Player p) {
        int n = 0;
        for (ItemStack it : p.getInventory().getContents()) if (istRakete(it)) n += it.getAmount();
        if (istRakete(p.getItemOnCursor())) n += p.getItemOnCursor().getAmount();
        return n;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p) || !istRakete(e.getItem().getItemStack())) return;
        int frei = maxRaketen(p) - anzahl(p);
        ItemStack stack = e.getItem().getItemStack();
        if (frei <= 0) {
            e.setCancelled(true);
            return;
        }
        if (stack.getAmount() > frei) {
            e.setCancelled(true);
            if (p.getInventory().addItem(rakete(frei)).isEmpty()) {
                stack.setAmount(stack.getAmount() - frei);
                e.getItem().setItemStack(stack);
            }
        }
    }

    private void kappen(Player p) {
        int zuviel = anzahl(p) - maxRaketen(p);
        if (zuviel <= 0) return;
        int weg = zuviel;
        ItemStack[] inv = p.getInventory().getContents();
        for (int i = inv.length - 1; i >= 0 && zuviel > 0; i--) {
            if (!istRakete(inv[i])) continue;
            int n = Math.min(zuviel, inv[i].getAmount());
            inv[i].setAmount(inv[i].getAmount() - n);
            p.getInventory().setItem(i, inv[i].getAmount() <= 0 ? null : inv[i]);
            zuviel -= n;
        }
        if (zuviel > 0 && istRakete(p.getItemOnCursor())) {
            ItemStack c = p.getItemOnCursor();
            int n = Math.min(zuviel, c.getAmount());
            c.setAmount(c.getAmount() - n);
            p.setItemOnCursor(c.getAmount() <= 0 ? null : c);
            zuviel -= n;
        }
        int gedroppt = weg - zuviel;
        if (gedroppt > 0) p.getWorld().dropItemNaturally(p.getLocation(), rakete(gedroppt));
        p.sendActionBar(MM.deserialize("<gray>Du kannst höchstens <white>" + maxRaketen(p) + "</white> Heronite-Raketen tragen."));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (bereitAb.getOrDefault(e.getPlayer().getUniqueId(), 0L) < System.currentTimeMillis()) bereitAb.remove(e.getPlayer().getUniqueId());
    }

    private static String zeit(int s) {
        return s >= 60 ? (s / 60) + ":" + String.format("%02d", s % 60) + " min" : s + " s";
    }
}
