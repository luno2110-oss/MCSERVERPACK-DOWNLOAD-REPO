package de.kuby.kubyplugins.ui;

import de.kuby.kubyplugins.bedrock.Bedrock;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * ESC in allen Menüs (Luca 23.12.2026): ESC geht eine Seite zurück, Shift + ESC schließt ganz.
 * <p>
 * Minecraft schließt das Fenster bei ESC immer selbst und meldet nur den Zurück-Knopf (Dialog) oder das Schließen (Truhe),
 * nicht die Shift-Taste. Danach liest der Client aber alle gehaltenen Tasten neu ein und schickt sie im nächsten Tick:
 * kommt gleich nach dem Schließen „schleicht“ an, war Shift gedrückt. Solange ein Fenster offen ist, schickt er keine
 * Tasten, ein Klick auf den Zurück-Knopf wird also nie verwechselt. Auf dem Mac liest Minecraft die Tasten nicht neu ein:
 * dort geht auch Shift + ESC nur zurück. Bei Truhen schließt die Inventar-Taste (E) auf demselben Weg wie ESC.
 */
public final class EscKey implements Listener {

    /** So lange wartet der Server auf die Shift-Taste, bevor er das vorherige Menü zeigt. */
    private static final long WAIT_TICKS = 2;
    /** Kommt Shift später an (langsame Leitung), wird das schon gezeigte Menü wieder geschlossen. */
    private static final long LATE_MS = 700;

    private static Plugin plugin;
    /** Zeitpunkt, zu dem der Client das letzte Fenster geschlossen hat (nanoTime). */
    private static final Map<UUID, Long> CLOSED = new ConcurrentHashMap<>();

    public EscKey(Plugin owner) {
        plugin = owner;
    }

    /** Spieler, deren Dialog-Knopf gerade ausgewertet wird. */
    private static final Set<UUID> BUTTON = ConcurrentHashMap.newKeySet();

    // ---------- Fenster ohne Knopf unten ----------
    // Etwa 20 Fenster sind so hoch, dass unten kein Knopf mehr passt, ohne dass sie scrollen. Dort meldet Minecraft ESC gar
    // nicht. Solange ein Fenster offen ist, kann der Spieler sich aber nicht umsehen und keine Tasten drücken: die erste
    // solche Meldung heißt, dass er es geschlossen hat.

    private record Watch(long generation, long since, Consumer<Player> step) {
    }

    private static final Map<UUID, Watch> WATCH = new ConcurrentHashMap<>();

    static void watch(Player p, Consumer<Player> step) {
        WATCH.put(p.getUniqueId(), new Watch(UiDialog.generation(p), System.currentTimeMillis(), step));
    }

    /** Der Spieler bewegt sich wieder. shift = mit gedrückter Shift-Taste: dann bleibt alles zu. */
    private static void moved(Player p, boolean shift) {
        Watch w = WATCH.get(p.getUniqueId());
        if (w == null) return;
        if (w.generation != UiDialog.generation(p)) {      // inzwischen ein anderes Fenster oder geschlossen
            WATCH.remove(p.getUniqueId());
            return;
        }
        // Meldungen, die beim Öffnen noch unterwegs waren; im Fahrzeug dreht sich der Blick von selbst
        if (System.currentTimeMillis() - w.since < 300 + p.getPing() || p.isInsideVehicle()) return;
        WATCH.remove(p.getUniqueId());
        if (shift) shut(p);
        else back(p, w.step);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLook(org.bukkit.event.player.PlayerMoveEvent e) {
        if (WATCH.isEmpty() || e instanceof org.bukkit.event.player.PlayerTeleportEvent) return;
        if (e.getFrom().getYaw() != e.getTo().getYaw() || e.getFrom().getPitch() != e.getTo().getPitch()) moved(e.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTeleport(org.bukkit.event.player.PlayerTeleportEvent e) {
        WATCH.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(org.bukkit.event.entity.PlayerDeathEvent e) {
        WATCH.remove(e.getEntity().getUniqueId());
    }

    /** Ein Knopf unter einem Dialog wurde gemeldet: angeklickt oder mit ESC ausgelöst, das ist nicht zu unterscheiden. */
    static void button(Player p) {
        // Doppelklick: den Zeitstempel des ersten Klicks behalten, sonst verfällt dessen wartender Schritt und der
        // Knopf tut gar nichts mehr
        Long old = CLOSED.get(p.getUniqueId());
        if (old == null || System.nanoTime() - old > 150_000_000L) mark(p);
        UiDialog.touch(p);
        BUTTON.add(p.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> BUTTON.remove(p.getUniqueId()));
    }

    /**
     * Öffnet dieser Knopf selbst das nächste Fenster, kommt es erst nach der Wartezeit: ginge es sofort auf, würde der
     * Client die Shift-Taste gar nicht mehr melden. false = kein Knopf im Spiel, gleich zeigen.
     */
    static boolean defer(Player p, Runnable show) {
        Long at = CLOSED.get(p.getUniqueId());
        if (at == null || !BUTTON.contains(p.getUniqueId())) return false;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Long t = CLOSED.get(p.getUniqueId());
            if (!p.isOnline() || !at.equals(t)) return;
            if (p.getCurrentInput().isSneak()) shut(p);
            else show.run();
        }, WAIT_TICKS);
        return true;
    }

    private static long mark(Player p) {
        long now = System.nanoTime();
        CLOSED.put(p.getUniqueId(), now);
        return now;
    }

    /** ESC: kurz auf Shift warten, dann step ausführen (das vorherige Menü öffnen). */
    static void back(Player p, Consumer<Player> step) {
        long at = mark(p);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Long t = CLOSED.get(p.getUniqueId());
            if (!p.isOnline() || t == null || t != at) return;   // mit Shift geschlossen oder schon ein neuer Klick
            if (p.getCurrentInput().isSneak()) {
                shut(p);
                return;
            }
            InventoryType top = p.getOpenInventory().getTopInventory().getType();
            if (top != InventoryType.CRAFTING && top != InventoryType.CREATIVE) return;   // inzwischen ein anderes Fenster offen
            UiClicks.runAction(p, step);
        }, WAIT_TICKS);
    }

    private static void shut(Player p) {
        CLOSED.remove(p.getUniqueId());
        UiDialog.shut(p);
        if (ours(p.getOpenInventory().getTopInventory())) p.closeInventory();
    }

    @EventHandler
    public void onInput(PlayerInputEvent e) {
        org.bukkit.Input in = e.getInput();
        if (in.isSneak() || in.isForward() || in.isBackward() || in.isLeft() || in.isRight() || in.isJump()) moved(e.getPlayer(), in.isSneak());
        if (!in.isSneak()) return;
        Long t = CLOSED.get(e.getPlayer().getUniqueId());
        if (t != null && System.nanoTime() - t < LATE_MS * 1_000_000L) shut(e.getPlayer());
    }

    // ---------- Truhen-Menüs ----------

    /** Fenster aus unseren Plugins (nicht die Kisten der Welt)? */
    private static boolean ours(Inventory inv) {
        InventoryHolder h = inv.getHolder(false);
        return h != null && (h.getClass().getName().startsWith("de.kuby.") || h.getClass().getName().startsWith("de.kp."));
    }

    /** Name im Verlauf: Klasse und Titel ohne Zahlen (Blättern ist kein neuer Schritt). */
    private static String key(InventoryHolder h, net.kyori.adventure.text.Component title) {
        return h.getClass().getName() + "|" + net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(title).replaceAll("\\d+", "");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p) || !ours(e.getInventory())) return;
        InventoryHolder h = e.getInventory().getHolder(false);
        // Fenster mit eingelegten Items (Verkaufen, Tausch) lassen sich nicht einfach wieder öffnen: im Verlauf übersprungen
        UiDialog.containerOpened(p, key(h, e.getView().title()),
                h instanceof de.kuby.kubyplugins.gui.GuiMenu menu ? menu::open : null);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent e) {
        if (e.getReason() != InventoryCloseEvent.Reason.PLAYER || !(e.getPlayer() instanceof Player p)) return;
        // Bedrock kennt kein Shift + ESC: dort schließt das Kreuz wie bisher ganz
        if (!ours(e.getInventory()) || Bedrock.is(p)) return;
        String key = key(e.getInventory().getHolder(false), e.getView().title());
        if (UiDialog.hasPrevious(p, key)) back(p, q -> UiDialog.goBack(q, key));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        CLOSED.remove(e.getPlayer().getUniqueId());
        BUTTON.remove(e.getPlayer().getUniqueId());
        WATCH.remove(e.getPlayer().getUniqueId());
    }
}
