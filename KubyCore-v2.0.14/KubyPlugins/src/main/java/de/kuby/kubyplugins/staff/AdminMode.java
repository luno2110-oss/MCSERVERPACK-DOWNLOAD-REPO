package de.kuby.kubyplugins.staff;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Admin-Modus (v2.07, Wunsch des Besitzers): „ADMIN“ fett über dem Namen, Fliegen auch in Survival, Godmode und die
 * Bann-Rute. Wer mit der Rute geschlagen wird, ist 1 Tag gebannt (Teammitglieder nicht). Nach dem Bann kommt im Chat
 * „Rückgängig“; jeder Bann steht im Team-Feed. An und aus: {@code /adminmodus} oder die Kachel im Kadmin.
 *
 * <p>Der Modus bleibt bis zum Ausschalten, auch über Weltwechsel und neu Einloggen (nicht über einen Neustart). Das
 * Schild ist ein Text-Display als Mitfahrer über dem Namen, für den Admin selbst unsichtbar.
 */
public final class AdminMode implements Listener, CommandExecutor, TabCompleter {

    public static final String PERM = "kuby.admin";
    /** Bann-Dauer der Rute. */
    public static final Duration BAN = Duration.ofDays(1);
    static final String TAG_TEXT = "<#FF3B3B><b>ADMIN</b>";

    private final KubyPlugins plugin;
    private final NamespacedKey rodKey;
    private final Set<UUID> active = new HashSet<>();
    private final Map<UUID, TextDisplay> tags = new HashMap<>();
    /** Zuletzt gebannt (Ziel → Zeit), gegen doppelte Treffer in derselben Sekunde. */
    private final Map<UUID, Long> recent = new HashMap<>();

    public AdminMode(KubyPlugins plugin) {
        this.plugin = plugin;
        this.rodKey = new NamespacedKey(plugin, "bann_rute");
        // Fliegen und Schild jede Sekunde nachziehen: andere Teile (Modus-Wechsel, Kampf, Welten) können Fliegen abstellen
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public boolean isActive(Player p) {
        return active.contains(p.getUniqueId());
    }

    // =================================================================================================================
    // An und aus
    // =================================================================================================================

    public void toggle(Player p) {
        if (isActive(p)) disable(p, true);
        else enable(p);
    }

    public void enable(Player p) {
        if (!p.hasPermission(PERM)) {
            Msg.send(p, "<red>Nur für Admins.");
            return;
        }
        active.add(p.getUniqueId());
        apply(p);
        giveRod(p);
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.4f);
        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 24, 0.4, 0.8, 0.4, 0.02);
        Msg.send(p, "<#FF3B3B><b>Admin-Modus an</b> <gray>· Fliegen, unverwundbar, <white>ADMIN</white> über deinem Namen. "
                + "Bann-Rute im Inventar: Treffer = 1 Tag Bann. Aus: <yellow>/adminmodus");
        if (plugin.staff() != null) plugin.staff().event("info", p.getName() + " ist jetzt im Admin-Modus");
    }

    public void disable(Player p, boolean tell) {
        active.remove(p.getUniqueId());
        removeTag(p.getUniqueId());
        takeRods(p);
        if (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) {
            p.setFlying(false);
            p.setAllowFlight(false);
            p.setFallDistance(0);
        }
        if (tell) {
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 1.2f);
            Msg.send(p, "<gray>Admin-Modus <red>aus</red>. Fliegen und Godmode sind beendet, die Bann-Rute ist weg.");
        }
    }

    /** Fliegen an, Hunger und Feuer weg, Schild da. */
    private void apply(Player p) {
        if (!p.getAllowFlight()) p.setAllowFlight(true);
        p.setFireTicks(0);
        if (p.getFoodLevel() < 20) p.setFoodLevel(20);
        TextDisplay t = tags.get(p.getUniqueId());
        if (t == null || !t.isValid() || t.getWorld() != p.getWorld()) {
            if (t != null) t.remove();
            t = spawnTag(p);
            tags.put(p.getUniqueId(), t);
        } else if (!p.equals(t.getVehicle())) {
            t.teleport(p.getLocation());
            p.addPassenger(t);
        }
        p.hideEntity(plugin, t);   // der Admin selbst sieht sein Schild nicht (stünde sonst im Blick)
    }

    private TextDisplay spawnTag(Player p) {
        Location at = p.getLocation();
        TextDisplay d = at.getWorld().spawn(at, TextDisplay.class, t -> {
            t.setPersistent(false);
            t.setBillboard(Display.Billboard.CENTER);
            t.setSeeThrough(false);
            t.setShadowed(true);
            t.setDefaultBackground(false);
            t.setBackgroundColor(org.bukkit.Color.fromARGB(110, 30, 0, 0));
            t.text(Msg.parse(TAG_TEXT));
            // über dem Namensschild (das sitzt etwa 0,5 über dem Kopf), etwas größer als der Name
            t.setTransformation(new Transformation(new Vector3f(0, 0.78f, 0), new AxisAngle4f(), new Vector3f(1.15f, 1.15f, 1.15f),
                    new AxisAngle4f()));
            t.setBrightness(new Display.Brightness(15, 15));
        });
        p.addPassenger(d);
        return d;
    }

    private void removeTag(UUID id) {
        TextDisplay t = tags.remove(id);
        if (t != null) t.remove();
    }

    private void tick() {
        for (UUID id : Set.copyOf(active)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                removeTag(id);
                continue;
            }
            if (!p.hasPermission(PERM)) {   // Rechte verloren: Modus aus
                disable(p, true);
                continue;
            }
            apply(p);
            // Unsichtbare Admins (Vanish) zeigen ihr Schild auch niemandem
            TextDisplay t = tags.get(id);
            if (t == null) continue;
            for (Player v : Bukkit.getOnlinePlayers()) {
                if (v.equals(p)) continue;
                if (v.canSee(p) && p.getGameMode() != GameMode.SPECTATOR) v.showEntity(plugin, t);
                else v.hideEntity(plugin, t);
            }
        }
        recent.values().removeIf(t -> System.currentTimeMillis() - t > 5000);
    }

    public void shutdown() {
        for (UUID id : Set.copyOf(tags.keySet())) removeTag(id);
    }

    // =================================================================================================================
    // Bann-Rute
    // =================================================================================================================

    public ItemStack rod() {
        ItemStack it = new ItemStack(Material.BLAZE_ROD);
        ItemMeta m = it.getItemMeta();
        m.displayName(Msg.item("<#FF3B3B><b>Bann-Rute"));
        m.lore(List.of(Msg.item("<gray>Schlag einen Spieler: <white>1 Tag Bann"),
                Msg.item("<gray>Teammitglieder sind geschützt."),
                Msg.item("<dark_gray>Nur im Admin-Modus")));
        m.addEnchant(Enchantment.UNBREAKING, 1, true);
        m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(rodKey, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    public boolean isRod(ItemStack it) {
        return it != null && it.getType() == Material.BLAZE_ROD && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(rodKey, PersistentDataType.BYTE);
    }

    private void giveRod(Player p) {
        for (ItemStack it : p.getInventory().getContents()) if (isRod(it)) return;
        ItemStack rod = rod();
        if (p.getInventory().getItem(8) == null) p.getInventory().setItem(8, rod);
        else if (!p.getInventory().addItem(rod).isEmpty()) Msg.send(p, "<red>Inventar voll: keine Bann-Rute. Platz machen und /adminmodus neu.");
    }

    private void takeRods(Player p) {
        ItemStack[] inv = p.getInventory().getContents();
        for (int i = 0; i < inv.length; i++) if (isRod(inv[i])) p.getInventory().setItem(i, null);
        if (isRod(p.getItemOnCursor())) p.setItemOnCursor(null);
    }

    /** Treffer mit der Rute (auch in Schutzzonen, deshalb früh und auch bei schon abgebrochenem Schaden). */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player admin) || !(e.getEntity() instanceof Player target)) return;
        if (!isRod(admin.getInventory().getItemInMainHand())) return;
        e.setCancelled(true);
        if (!isActive(admin) || !admin.hasPermission(PERM)) {
            Msg.send(admin, "<red>Die Bann-Rute geht nur im Admin-Modus.");
            return;
        }
        Long last = recent.get(target.getUniqueId());
        if (last != null && System.currentTimeMillis() - last < 3000) return;
        if (target.hasPermission("kuby.staff") || target.hasPermission(PERM) || target.hasPermission("kuby.support.team")) {
            Msg.send(admin, "<red>" + target.getName() + " ist im Team und kann nicht mit der Rute gebannt werden.");
            Sfx.play(plugin, admin, Sfx.Kind.ERROR);
            return;
        }
        recent.put(target.getUniqueId(), System.currentTimeMillis());
        ban(admin, target);
    }

    private void ban(Player admin, Player target) {
        String name = target.getName();
        UUID id = target.getUniqueId();
        String reason = "Bann-Rute von " + admin.getName() + " (1 Tag)";
        target.getWorld().strikeLightningEffect(target.getLocation());
        target.getWorld().spawnParticle(Particle.FLAME, target.getLocation().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.05);
        target.ban(reason, BAN, admin.getName(), false);
        target.kick(Msg.parse("<#FF3B3B><b>Du bist für 1 Tag gebannt.</b>\n\n<gray>Von: <white>" + Msg.escape(admin.getName())
                + "\n<gray>Einspruch: im Discord ein Ticket öffnen."));
        plugin.getLogger().info("[Admin-Modus] " + admin.getName() + " bannt " + name + " für 1 Tag (Bann-Rute)");
        if (plugin.staff() != null) plugin.staff().event("strafe", admin.getName() + " bannt " + name + " für 1 Tag (Bann-Rute)",
                "/tb spieler " + name, true);
        admin.playSound(admin.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1.4f);
        Component undo = Msg.parse("<#6DE288><b>[Rückgängig]</b>")
                .hoverEvent(HoverEvent.showText(Msg.parse("<gray>Bann von " + Msg.escape(name) + " sofort aufheben")))
                .clickEvent(ClickEvent.callback(a -> {
                    if (a instanceof Player pl && pl.hasPermission(PERM)) unban(pl, id, name);
                }, ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(30)).build()));
        Msg.send(admin, Msg.parse("<#FF3B3B>" + Msg.escape(name) + " ist für 1 Tag gebannt. ").append(undo));
    }

    void unban(Player by, UUID id, String name) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "pardon " + name);
        Msg.send(by, "<green>Bann von " + Msg.escape(name) + " aufgehoben.");
        Sfx.play(plugin, by, Sfx.Kind.SUCCESS);
        if (plugin.staff() != null) plugin.staff().event("strafe", by.getName() + " hebt den Bann von " + name + " auf", "/tb spieler " + name, false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (isRod(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
            Msg.actionBar(e.getPlayer(), "<red>Die Bann-Rute kann man nicht wegwerfen.");
        }
    }

    // =================================================================================================================
    // Godmode und Fliegen
    // =================================================================================================================

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && isActive(p)) {
            e.setCancelled(true);
            p.setFireTicks(0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && isActive(p) && e.getFoodLevel() < p.getFoodLevel()) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent e) {
        if (e.getTarget() instanceof Player p && isActive(p)) e.setCancelled(true);
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent e) {
        if (isActive(e.getPlayer())) plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (e.getPlayer().isOnline() && isActive(e.getPlayer())) apply(e.getPlayer());
        }, 2L);
    }

    @EventHandler
    public void onGameMode(PlayerGameModeChangeEvent e) {
        if (isActive(e.getPlayer())) plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (e.getPlayer().isOnline() && isActive(e.getPlayer())) apply(e.getPlayer());
        }, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!isActive(p)) {
            takeRods(p);   // alte Rute aus einer früheren Sitzung weg
            return;
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            if (!p.hasPermission(PERM)) {
                disable(p, false);
                return;
            }
            apply(p);
            giveRod(p);
            Msg.send(p, "<#FF3B3B>Admin-Modus ist noch an. <gray>Aus: <yellow>/adminmodus");
        }, 10L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        removeTag(e.getPlayer().getUniqueId());
    }

    /** Mitfahrer, die beim Absteigen (z. B. Teleport) übrig bleiben, nicht als Weltobjekt liegen lassen. */
    public boolean isTag(Entity e) {
        return e instanceof TextDisplay t && tags.containsValue(t);
    }

    // =================================================================================================================
    // Befehl
    // =================================================================================================================

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Nur im Spiel.");
            return true;
        }
        if (!p.hasPermission(PERM)) {
            Msg.send(p, "<red>Nur für Admins.");
            return true;
        }
        String a = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (a) {
            case "an", "on" -> {
                if (!isActive(p)) enable(p);
            }
            case "aus", "off" -> {
                if (isActive(p)) disable(p, true);
            }
            case "rute" -> {
                if (isActive(p)) giveRod(p);
                else Msg.send(p, "<red>Erst den Admin-Modus anschalten.");
            }
            default -> toggle(p);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) return List.of("an", "aus", "rute").stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        return List.of();
    }
}
