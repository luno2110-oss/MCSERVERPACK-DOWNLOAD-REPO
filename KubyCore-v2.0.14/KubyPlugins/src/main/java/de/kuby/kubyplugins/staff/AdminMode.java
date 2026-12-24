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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Admin-Modus (v2.07, Wunsch des Besitzers): „ADMIN“ fett über dem Namen, Fliegen auch in Survival, Godmode und die
 * Bann-Streitkolben (bis 21.12.2026 eine Lohenrute; seitdem ist die Rute die Mute-Rute, siehe unten). Wer mit dem Streitkolben geschlagen wird, ist 1 Tag gebannt (Teammitglieder nicht). Nach dem Bann kommt im Chat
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
    /** Mute-Rute (Luca 21.12.2026): stumm im Spielerchat und in Simple Voice Chat. */
    private final NamespacedKey muteKey;
    /** Stumm bis (Ziel → Zeitpunkt in ms), gespeichert in mutes.yml, übersteht Neustarts. */
    private final Map<UUID, Long> mutes = new HashMap<>();
    private final Map<UUID, org.bukkit.permissions.PermissionAttachment> voiceBlocks = new HashMap<>();
    private final java.io.File muteFile;
    private final Set<UUID> active = new HashSet<>();
    private final Map<UUID, TextDisplay> tags = new HashMap<>();
    /** Zuletzt gebannt (Ziel → Zeit), gegen doppelte Treffer in derselben Sekunde. */
    private final Map<UUID, Long> recent = new HashMap<>();

    public AdminMode(KubyPlugins plugin) {
        this.plugin = plugin;
        this.rodKey = new NamespacedKey(plugin, "bann_rute");
        this.muteKey = new NamespacedKey(plugin, "mute_rute");
        this.muteFile = new java.io.File(plugin.getDataFolder(), "mutes.yml");
        loadMutes();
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
                + "Bann-Streitkolben: Treffer = 1 Tag Bann. Mute-Rute: Treffer = stumm in Chat und Voice. Aus: <yellow>/adminmodus");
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
            Msg.send(p, "<gray>Admin-Modus <red>aus</red>. Fliegen und Godmode sind beendet, Streitkolben und Rute sind weg.");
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
        expireMutes();
    }

    public void shutdown() {
        for (UUID id : Set.copyOf(tags.keySet())) removeTag(id);
    }

    // =================================================================================================================
    // Bann-Streitkolben und Mute-Rute
    // =================================================================================================================

    public ItemStack rod() {
        ItemStack it = new ItemStack(Material.MACE);
        ItemMeta m = it.getItemMeta();
        m.displayName(Msg.item("<#FF3B3B><b>Bann-Streitkolben"));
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
        return it != null && it.getType() == Material.MACE && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(rodKey, PersistentDataType.BYTE);
    }

    /** Alle Admin-Werkzeuge, auch die alte Bann-Rute (Lohenrute) aus früheren Versionen. */
    private boolean isTool(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return false;
        var pdc = it.getItemMeta().getPersistentDataContainer();
        return pdc.has(rodKey, PersistentDataType.BYTE) || pdc.has(muteKey, PersistentDataType.BYTE);
    }

    public ItemStack muteRod() {
        ItemStack it = new ItemStack(Material.BLAZE_ROD);
        ItemMeta m = it.getItemMeta();
        m.displayName(Msg.item("<#F2B829><b>Mute-Rute"));
        m.lore(List.of(Msg.item("<gray>Schlag einen Spieler: <white>" + muteMinutes() + " Min. stumm"),
                Msg.item("<gray>im Chat und im Voice Chat."),
                Msg.item("<gray>Nochmal schlagen: <white>Stumm aufheben"),
                Msg.item("<dark_gray>Nur im Admin-Modus")));
        m.addEnchant(Enchantment.UNBREAKING, 1, true);
        m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(muteKey, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    public boolean isMuteRod(ItemStack it) {
        return it != null && it.getType() == Material.BLAZE_ROD && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(muteKey, PersistentDataType.BYTE);
    }

    private void giveRod(Player p) {
        ItemStack[] inv = p.getInventory().getContents();
        boolean ban = false, mute = false;
        for (int i = 0; i < inv.length; i++) {
            if (isRod(inv[i])) ban = true;
            else if (isMuteRod(inv[i])) mute = true;
            else if (isTool(inv[i])) p.getInventory().setItem(i, null);   // alte Bann-Rute (Lohenrute) weg
        }
        if (!ban) give(p, rod(), 8, "Bann-Streitkolben");
        if (!mute) give(p, muteRod(), 7, "Mute-Rute");
    }

    private void give(Player p, ItemStack it, int slot, String name) {
        if (p.getInventory().getItem(slot) == null) p.getInventory().setItem(slot, it);
        else if (!p.getInventory().addItem(it).isEmpty()) Msg.send(p, "<red>Inventar voll: kein " + name + ". Platz machen und /adminmodus rute.");
    }

    private void takeRods(Player p) {
        ItemStack[] inv = p.getInventory().getContents();
        for (int i = 0; i < inv.length; i++) if (isTool(inv[i])) p.getInventory().setItem(i, null);
        if (isTool(p.getItemOnCursor())) p.setItemOnCursor(null);
    }

    /** Treffer mit der Rute (auch in Schutzzonen, deshalb früh und auch bei schon abgebrochenem Schaden). */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player admin) || !(e.getEntity() instanceof Player target)) return;
        ItemStack hand = admin.getInventory().getItemInMainHand();
        boolean muteRod = isMuteRod(hand);
        if (!isRod(hand) && !muteRod) return;
        e.setCancelled(true);
        if (!isActive(admin) || !admin.hasPermission(PERM)) {
            Msg.send(admin, "<red>" + (muteRod ? "Die Mute-Rute" : "Der Bann-Streitkolben") + " geht nur im Admin-Modus.");
            return;
        }
        Long last = recent.get(target.getUniqueId());
        if (last != null && System.currentTimeMillis() - last < 3000) return;
        if (target.hasPermission("kuby.staff") || target.hasPermission(PERM) || target.hasPermission("kuby.support.team")) {
            Msg.send(admin, "<red>" + target.getName() + " ist im Team und kann nicht " + (muteRod ? "stummgeschaltet" : "gebannt") + " werden.");
            Sfx.play(plugin, admin, Sfx.Kind.ERROR);
            return;
        }
        recent.put(target.getUniqueId(), System.currentTimeMillis());
        if (muteRod) {
            if (isMuted(target.getUniqueId())) unmute(admin, target.getUniqueId(), target.getName());
            else mute(admin, target, muteMinutes());
        } else {
            ban(admin, target);
        }
    }

    private void ban(Player admin, Player target) {
        String name = target.getName();
        UUID id = target.getUniqueId();
        String reason = "Bann-Streitkolben von " + admin.getName() + " (1 Tag)";
        target.getWorld().strikeLightningEffect(target.getLocation());
        target.getWorld().spawnParticle(Particle.FLAME, target.getLocation().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.05);
        target.ban(reason, BAN, admin.getName(), false);
        target.kick(Msg.parse("<#FF3B3B><b>Du bist für 1 Tag gebannt.</b>\n\n<gray>Von: <white>" + Msg.escape(admin.getName())
                + "\n<gray>Einspruch: im Discord ein Ticket öffnen."));
        plugin.getLogger().info("[Admin-Modus] " + admin.getName() + " bannt " + name + " für 1 Tag (Bann-Streitkolben)");
        if (plugin.staff() != null) plugin.staff().event("strafe", admin.getName() + " bannt " + name + " für 1 Tag (Bann-Streitkolben)",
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
        if (isTool(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
            Msg.actionBar(e.getPlayer(), "<red>Admin-Werkzeuge kann man nicht wegwerfen.");
        }
    }

    // =================================================================================================================
    // Stummschalten (Mute-Rute, /mute, /unmute): Spielerchat, private Nachrichten und Simple Voice Chat
    // =================================================================================================================

    /** Befehle, mit denen Stumme trotzdem schreiben könnten. */
    private static final Set<String> CHAT_COMMANDS = Set.of("msg", "tell", "w", "whisper", "r", "reply", "me", "say",
            "minecraft:msg", "minecraft:tell", "minecraft:w", "minecraft:me", "minecraft:say", "teammsg", "tm", "minecraft:teammsg", "tc");

    private int muteMinutes() {
        return Math.max(1, plugin.getConfig().getInt("adminmodus.mute-minuten", 30));
    }

    public synchronized boolean isMuted(UUID id) {
        Long until = mutes.get(id);
        return until != null && until > System.currentTimeMillis();
    }

    private synchronized long minutesLeft(UUID id) {
        Long until = mutes.get(id);
        return until == null ? 0 : Math.max(1, (until - System.currentTimeMillis() + 59_999) / 60_000);
    }

    public void mute(CommandSender by, Player target, int minutes) {
        UUID id = target.getUniqueId();
        synchronized (this) {
            mutes.put(id, System.currentTimeMillis() + minutes * 60_000L);
        }
        saveMutes();
        voice(target);
        String name = target.getName();
        Msg.send(target, "<#F2B829><b>Du bist für " + minutes + " Minuten stummgeschaltet</b> <gray>(Chat und Voice Chat). Von: <white>"
                + Msg.escape(by.getName()));
        target.playSound(target.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
        target.getWorld().spawnParticle(Particle.SMOKE, target.getLocation().add(0, 2.1, 0), 14, 0.2, 0.1, 0.2, 0.01);
        plugin.getLogger().info("[Admin-Modus] " + by.getName() + " schaltet " + name + " für " + minutes + " Min. stumm");
        if (plugin.staff() != null) plugin.staff().event("strafe", by.getName() + " schaltet " + name + " für " + minutes + " Min. stumm",
                "/tb spieler " + name, false);
        if (by instanceof Player admin) {
            admin.playSound(admin.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.2f);
            Component undo = Msg.parse("<#6DE288><b>[Aufheben]</b>")
                    .hoverEvent(HoverEvent.showText(Msg.parse("<gray>Stumm von " + Msg.escape(name) + " sofort aufheben")))
                    .clickEvent(ClickEvent.callback(a -> {
                        if (a instanceof Player pl && pl.hasPermission(PERM)) unmute(pl, id, name);
                    }, ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(30)).build()));
            Msg.send(admin, Msg.parse("<#F2B829>" + Msg.escape(name) + " ist " + minutes + " Min. stumm (Chat und Voice). ").append(undo));
        } else {
            Msg.send(by, "<#F2B829>" + Msg.escape(name) + " ist " + minutes + " Min. stumm (Chat und Voice).");
        }
    }

    public void unmute(CommandSender by, UUID id, String name) {
        boolean was;
        synchronized (this) {
            was = mutes.remove(id) != null;
        }
        saveMutes();
        Player t = Bukkit.getPlayer(id);
        if (t != null) {
            voice(t);
            Msg.send(t, "<#6DE288>Du kannst wieder schreiben und sprechen.");
        }
        Msg.send(by, was ? "<green>Stumm von " + Msg.escape(name) + " aufgehoben." : "<gray>" + Msg.escape(name) + " war nicht stumm.");
        if (by instanceof Player pl) Sfx.play(plugin, pl, Sfx.Kind.SUCCESS);
        if (was && plugin.staff() != null) plugin.staff().event("strafe", by.getName() + " hebt das Stumm von " + name + " auf",
                "/tb spieler " + name, false);
    }

    /**
     * Simple Voice Chat fragt bei jedem Sprach-Paket die Berechtigung „voicechat.speak“ ab. Ein Anhang mit false nimmt
     * sie Stummen weg (keine Bibliothek nötig; ohne Voice-Chat-Plugin bleibt es wirkungslos).
     */
    private void voice(Player p) {
        org.bukkit.permissions.PermissionAttachment old = voiceBlocks.remove(p.getUniqueId());
        if (old != null) {
            try {
                p.removeAttachment(old);
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (isMuted(p.getUniqueId())) {
            voiceBlocks.put(p.getUniqueId(), p.addAttachment(plugin, "voicechat.speak", false));
        }
        p.recalculatePermissions();
    }

    /** Läuft jede Sekunde mit: abgelaufene Mutes aufheben. */
    private void expireMutes() {
        List<UUID> done = new ArrayList<>();
        synchronized (this) {
            long now = System.currentTimeMillis();
            mutes.entrySet().removeIf(en -> {
                if (en.getValue() > now) return false;
                done.add(en.getKey());
                return true;
            });
        }
        if (done.isEmpty()) return;
        saveMutes();
        for (UUID id : done) {
            Player t = Bukkit.getPlayer(id);
            if (t == null) continue;
            voice(t);
            Msg.send(t, "<#6DE288>Dein Stumm ist abgelaufen. Du kannst wieder schreiben und sprechen.");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(io.papermc.paper.event.player.AsyncChatEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        if (!isMuted(id)) return;
        e.setCancelled(true);
        Msg.send(e.getPlayer(), "<#F2B829>Du bist stummgeschaltet. <gray>Noch " + minutesLeft(id) + " Min.");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChatCommand(org.bukkit.event.player.PlayerCommandPreprocessEvent e) {
        if (!isMuted(e.getPlayer().getUniqueId())) return;
        String cmd = e.getMessage().length() > 1 ? e.getMessage().substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT) : "";
        // "kubycore:msg" wie "msg" behandeln (der Namensraum umging die Sperre)
        int ns = cmd.indexOf(':');
        if (!CHAT_COMMANDS.contains(cmd) && !(ns >= 0 && CHAT_COMMANDS.contains(cmd.substring(ns + 1)))) return;
        e.setCancelled(true);
        Msg.send(e.getPlayer(), "<#F2B829>Du bist stummgeschaltet. <gray>Noch " + minutesLeft(e.getPlayer().getUniqueId()) + " Min.");
    }

    private synchronized void loadMutes() {
        org.bukkit.configuration.file.YamlConfiguration y = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(muteFile);
        for (String k : y.getKeys(false)) {
            try {
                mutes.put(UUID.fromString(k), y.getLong(k));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private synchronized void saveMutes() {
        org.bukkit.configuration.file.YamlConfiguration y = new org.bukkit.configuration.file.YamlConfiguration();
        mutes.forEach((k, v) -> y.set(k.toString(), v));
        try {
            plugin.getDataFolder().mkdirs();
            y.save(muteFile);
        } catch (java.io.IOException ex) {
            plugin.getLogger().warning("mutes.yml konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    /** /mute <Spieler> [Minuten] und /unmute <Spieler> (Admins). */
    public boolean muteCommand(CommandSender s, boolean on, String[] args) {
        if (!s.hasPermission(PERM)) {
            Msg.send(s, "<red>Nur für Admins.");
            return true;
        }
        if (args.length < 1) {
            Msg.send(s, on ? "<gray>/mute <Spieler> [Minuten]" : "<gray>/unmute <Spieler>");
            return true;
        }
        if (!on) {
            org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(args[0]);
            if (op == null) Msg.send(s, "<red>Spieler „" + Msg.escape(args[0]) + "“ ist unbekannt.");
            else unmute(s, op.getUniqueId(), op.getName() == null ? args[0] : op.getName());
            return true;
        }
        Player t = Bukkit.getPlayerExact(args[0]);
        if (t == null) {
            Msg.send(s, "<red>" + Msg.escape(args[0]) + " ist nicht online.");
            return true;
        }
        if (t.hasPermission("kuby.staff") || t.hasPermission(PERM) || t.hasPermission("kuby.support.team")) {
            Msg.send(s, "<red>" + t.getName() + " ist im Team und kann nicht stummgeschaltet werden.");
            return true;
        }
        int min = muteMinutes();
        if (args.length > 1) {
            try {
                min = Math.max(1, Math.min(10080, Integer.parseInt(args[1])));
            } catch (NumberFormatException ex) {
                Msg.send(s, "<red>Minuten als Zahl, z. B. /mute " + t.getName() + " 30");
                return true;
            }
        }
        mute(s, t, min);
        return true;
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
        if (isMuted(p.getUniqueId())) voice(p);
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
        voiceBlocks.remove(e.getPlayer().getUniqueId());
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
        String cn = cmd.getName().toLowerCase(Locale.ROOT);
        if (cn.equals("mute") || cn.equals("unmute")) return muteCommand(sender, cn.equals("mute"), args);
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
        String cn = cmd.getName().toLowerCase(Locale.ROOT);
        if (cn.equals("mute") || cn.equals("unmute")) {
            if (!sender.hasPermission(PERM)) return List.of();
            if (args.length == 2 && cn.equals("mute")) return List.of("10", "30", "60", "1440");
            if (args.length != 1) return List.of();
            return Bukkit.getOnlinePlayers().stream().filter(p -> !cn.equals("unmute") || isMuted(p.getUniqueId()))
                    .map(Player::getName).filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 1) return List.of("an", "aus", "rute").stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        return List.of();
    }
}
