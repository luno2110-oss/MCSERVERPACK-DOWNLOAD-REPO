package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.PokerService;
import de.kuby.kubyplugins.util.Msg;
import io.papermc.paper.entity.LookAnchor;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * KI-Gäste an Blackjack, Roulette und Poker (Wunsch des Besitzers, 08.12.: „damit es befüllt aussieht und Spieler sich
 * alleine nicht so solo fühlen“). Je Tisch kommen zufällig 1 bis 3 Gäste, solange ein Spieler in der Nähe ist. Sie
 * spielen ohne Ende mit unendlich Chips: an Blackjack und Roulette ohne Geldfluss (nur fürs Bild), am Poker echt um den
 * Pot (ein Spieler kann gegen sie gewinnen oder verlieren). Ihr Platz ist nicht belegt: Rechtsklick auf einen Gast, und
 * er macht Platz – läuft gerade eine Runde, spielt er sie zu Ende, der Spieler wird benachrichtigt und bekommt den Platz
 * danach.
 *
 * <p>Routen (Admin-Werkzeug „Routen-Stab“, /casino route): eine Folge von Punkten, Punkt 1 am Tisch, der letzte dort, wo
 * die Gäste verschwinden. Ein Gast erscheint am Ende einer Route nahe seinem Tisch, läuft sie rückwärts zum Tisch und
 * beim Gehen vorwärts bis zum Ende, dort verschwindet er. Ohne Route erscheint er direkt am Platz.
 *
 * <p>Gäste sind nicht dauerhaft (nach einem Neustart weg) und haben feste Kennungen ({@link #isBot}), damit kein Spiel
 * ihnen je Chips gutschreibt, sie sichert oder zurückgibt.
 */
public final class CasinoBots implements Listener {

    /** „KUBYBT“ in den oberen 48 Bit der Kennung: erkennt Gäste auch ohne Liste (Sicherungen, alte Einsätze). */
    private static final long MAGIC = 0x4B5542594254L;
    private static final Random RND = new Random();
    private static final double SPEED = 0.11;
    private static final double TURN = 25;
    private static final double ROUTE_RANGE = 20;
    private static final String WAND = "Routen-Stab";

    public static boolean isBot(UUID id) {
        return id != null && (id.getMostSignificantBits() >>> 16) == MAGIC;
    }

    static UUID newId() {
        return new UUID((MAGIC << 16) | RND.nextInt(0x10000), RND.nextLong());
    }

    private enum State { ARRIVING, SEATED, LEAVING }

    private static final class Bot {
        final UUID id = newId();
        final String name;
        final People.Variant v;
        Mannequin m;
        Desk desk;
        int slot;
        State state = State.ARRIVING;
        final List<Location> path = new ArrayList<>();
        int idx;
        /** Route in Vorwärts-Richtung (Tisch -> Ausgang), null = keine. */
        List<Location> route;
        boolean registered, leaveAfter;
        UUID reserved;
        long betAt, nextBlink, blinkEnd = -1, nextLook;

        Bot(People.Variant v) {
            this.v = v;
            this.name = v.name();
        }
    }

    private final KubyPlugins plugin;
    private final NamespacedKey botKey, wandKey;
    private final File file;
    private final Map<UUID, Bot> bots = new LinkedHashMap<>();
    private final Map<Object, Desk> desks = new IdentityHashMap<>();
    private final Map<String, List<Location>> routes = new LinkedHashMap<>();
    /** Route in Bearbeitung je Admin: Name und Punkte. */
    private final Map<UUID, String> editName = new HashMap<>();
    private final Map<UUID, List<Location>> editPoints = new HashMap<>();
    /** /casino route zeigen: bis wann die Route für den Admin sichtbar ist. */
    private final Map<UUID, Long> showUntil = new HashMap<>();
    private final Map<UUID, String> showName = new HashMap<>();
    private long tick;

    public CasinoBots(KubyPlugins plugin) {
        this.plugin = plugin;
        this.botKey = new NamespacedKey(plugin, "casino_gast");
        this.wandKey = new NamespacedKey(plugin, "routen_stab");
        this.file = new File(plugin.getDataFolder(), "casino-routen.yml");
        load();
    }

    public void start() {
        for (World w : plugin.getServer().getWorlds()) for (Entity e : w.getEntities()) stale(e);
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 40L, 1L);
    }

    /** Beim Herunterfahren: alle Gäste weg (sie sind ohnehin nicht dauerhaft). */
    public void shutdown() {
        for (Bot b : bots.values()) if (b.m != null && b.m.isValid()) b.m.remove();
        bots.clear();
    }

    private void stale(Entity e) {
        if (e instanceof Mannequin && e.getPersistentDataContainer().has(botKey, PersistentDataType.STRING) && !bots.containsKey(idOf(e))) e.remove();
    }

    private UUID idOf(Entity e) {
        String s = e.getPersistentDataContainer().get(botKey, PersistentDataType.STRING);
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent e) {
        for (Entity en : e.getEntities()) stale(en);
    }

    // =================================================================================================================
    // Einstellungen
    // =================================================================================================================

    public boolean enabled() {
        if (!plugin.getConfig().getBoolean("casino.gaeste.aktiv", true)) return false;
        // auf dem Testserver (Spieltests der CI) nur auf Wunsch: Gäste würden dort Plätze der Test-Spieler belegen
        return !plugin.getConfig().getBoolean("kubytest.erlaubt", false) || plugin.getConfig().getBoolean("casino.gaeste.test", false);
    }

    private int maxPerTable() {
        return (int) Math.max(1, Math.min(5, plugin.getConfig().getLong("casino.gaeste.max", 3)));
    }

    private double range() {
        return plugin.getConfig().getDouble("casino.gaeste.reichweite", 28);
    }

    // =================================================================================================================
    // Tische
    // =================================================================================================================

    /** Ein Tisch aus Sicht der Gäste. */
    private abstract class Desk {
        int target;
        long rerollAt, nextSpawnAt, lastNear;

        abstract String label();

        abstract Location center();

        abstract boolean ready();

        abstract List<Integer> freeSlots();

        abstract Location slotFloor(int slot);

        abstract boolean sits();

        abstract boolean seat(Bot b);

        abstract void unseat(Bot b);

        abstract boolean busy(Bot b);

        abstract Location look();

        abstract void claim(Player p, int slot);

        void play(Bot b) {
        }

        float slotYaw(int slot) {
            Location s = slotFloor(slot), c = center();
            return yawTo(s, c);
        }

        /** Punkt hinter dem Platz (von der Tischmitte weg), von dem aus der Gast sich setzt. */
        Location approach(int slot) {
            Location s = slotFloor(slot), c = center();
            Vector out = new Vector(s.getX() - c.getX(), 0, s.getZ() - c.getZ());
            if (out.lengthSquared() < 1e-6) out = new Vector(0, 0, 1);
            out.normalize().multiply(sits() ? 0.8 : 0.9);
            Location a = s.clone().add(out);
            a.setY(c.getY());
            return a;
        }

        int count() {
            int n = 0;
            for (Bot b : bots.values()) if (b.desk == this && b.state != State.LEAVING) n++;
            return n;
        }

        Set<Integer> botSlots() {
            Set<Integer> out = new HashSet<>();
            for (Bot b : bots.values()) if (b.desk == this && b.state != State.LEAVING) out.add(b.slot);
            return out;
        }
    }

    private final class BjDesk extends Desk {
        final BlackjackGame g;

        BjDesk(BlackjackGame g) {
            this.g = g;
        }

        String label() {
            return "Blackjack " + g.name;
        }

        Location center() {
            return g.table.origin();
        }

        boolean ready() {
            return g.table.ready();
        }

        List<Integer> freeSlots() {
            List<Integer> out = new ArrayList<>();
            Set<Integer> mine = botSlots();
            for (int i = 0; i < BlackjackTable.SEATS; i++) if (g.botCanSit(i) && !mine.contains(i)) out.add(i);
            return out;
        }

        Location slotFloor(int slot) {
            return g.table.seatLocation(slot);
        }

        boolean sits() {
            return true;
        }

        boolean seat(Bot b) {
            return g.botSit(b.id, b.name, b.m, b.slot);
        }

        void unseat(Bot b) {
            g.leave(b.id, false);
        }

        boolean busy(Bot b) {
            return g.botBusy(b.id);
        }

        Location look() {
            return g.table.origin().add(0, 0.9, 0);
        }

        void claim(Player p, int slot) {
            g.sit(p, slot);
        }

        @Override
        void play(Bot b) {
            if (!g.botWantsBet(b.id)) {
                b.betAt = 0;
                return;
            }
            long now = System.currentTimeMillis();
            if (b.betAt == 0) b.betAt = now + 1200 + RND.nextInt(3500);
            else if (now >= b.betAt) {
                b.betAt = 0;
                g.botBet(b.id);
            }
        }
    }

    private final class PokerDesk extends Desk {
        final PokerService pk;

        PokerDesk(PokerService pk) {
            this.pk = pk;
        }

        String label() {
            return "Poker " + pk.tier().key + (pk.index() > 1 ? " " + pk.index() : "");
        }

        Location center() {
            return pk.tableLocation();
        }

        boolean ready() {
            return pk.deskReady();
        }

        List<Integer> freeSlots() {
            List<Integer> out = pk.freePositions();
            out.removeAll(botSlots());
            return out;
        }

        Location slotFloor(int slot) {
            return pk.seatFloor(slot);
        }

        boolean sits() {
            return true;
        }

        boolean seat(Bot b) {
            return pk.botSit(b.id, b.slot, b.m);
        }

        void unseat(Bot b) {
            pk.botStand(b.id);
        }

        boolean busy(Bot b) {
            return pk.botBusy(b.id);
        }

        Location look() {
            return pk.tableLocation().add(0, 0.9, 0);
        }

        void claim(Player p, int slot) {
            pk.offerSeat(p, slot);
        }
    }

    private final class RouletteDesk extends Desk {
        /** Stehplätze an der Spielerseite (längs des Tableaus). */
        final double[] u = {-0.75, 0.25, 1.25, 2.2};
        final RouletteGame g;

        RouletteDesk(RouletteGame g) {
            this.g = g;
        }

        String label() {
            return "Roulette " + g.tier().key + (g.index() > 1 ? " " + g.index() : "");
        }

        Location center() {
            return g.table().center();
        }

        boolean ready() {
            return g.table().ready();
        }

        List<Integer> freeSlots() {
            List<Integer> out = new ArrayList<>();
            Set<Integer> mine = botSlots();
            for (int i = 0; i < u.length; i++) if (!mine.contains(i)) out.add(i);
            return out;
        }

        Location slotFloor(int slot) {
            return g.table().local(u[slot], -1.45, 0);
        }

        @Override
        float slotYaw(int slot) {
            return g.table().yaw();
        }

        @Override
        Location approach(int slot) {
            Location s = slotFloor(slot);
            Vector back = new Location(s.getWorld(), 0, 0, 0, g.table().yaw(), 0).getDirection().multiply(-0.9);
            return s.add(back);
        }

        boolean sits() {
            return false;
        }

        boolean seat(Bot b) {
            return true;
        }

        void unseat(Bot b) {
        }

        boolean busy(Bot b) {
            return g.botBusy(b.id);
        }

        Location look() {
            Location l = g.table().layoutCenter();
            return l == null ? center().add(0, 0.9, 0) : l;
        }

        void claim(Player p, int slot) {
            g.open(p);
        }

        @Override
        void play(Bot b) {
            if (!g.acceptsBets() || g.botHasBet(b.id)) {
                b.betAt = 0;
                return;
            }
            long now = System.currentTimeMillis();
            if (b.betAt == 0) b.betAt = now + 1500 + RND.nextInt(6000);
            else if (now >= b.betAt) {
                b.betAt = 0;
                g.botBet(b.id, b.name);
                if (b.m != null && b.m.isValid()) b.m.swingMainHand();
            }
        }
    }

    private List<Desk> desks() {
        List<Desk> out = new ArrayList<>();
        if (plugin.blackjack() != null) for (BlackjackGame g : plugin.blackjack().games()) out.add(desks.computeIfAbsent(g, k -> new BjDesk(g)));
        for (RouletteGame g : plugin.roulettes()) if (g != null) out.add(desks.computeIfAbsent(g, k -> new RouletteDesk(g)));
        for (PokerService s : plugin.pokerTables()) if (s != null) out.add(desks.computeIfAbsent(s, k -> new PokerDesk(s)));
        return out;
    }

    // =================================================================================================================
    // Takt
    // =================================================================================================================

    private void tick() {
        tick++;
        for (Iterator<Bot> it = bots.values().iterator(); it.hasNext(); ) {
            Bot b = it.next();
            if (b.m == null || !b.m.isValid()) {
                if (b.registered) safeUnseat(b);
                it.remove();
                continue;
            }
            try {
                if (b.state == State.ARRIVING) {
                    if (walk(b)) arrive(b);
                } else if (b.state == State.LEAVING) {
                    if (walk(b)) {
                        if (b.route == null && b.desk != null) puff(b.m.getLocation());
                        b.m.remove();
                        it.remove();
                    }
                } else if (tick % 5 == 0) {
                    idle(b);
                }
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("[Casino-Gäste] " + b.name + ": " + ex);
                if (b.registered) safeUnseat(b);
                b.m.remove();
                it.remove();
            }
        }
        if (tick % 20 == 0) second();
        if (tick % 10 == 0) showRoutes();
    }

    private void second() {
        boolean on = enabled();
        long now = System.currentTimeMillis();
        for (Desk d : desks()) {
            Location c;
            try {
                c = d.ready() ? d.center() : null;
            } catch (RuntimeException ex) {
                c = null;
            }
            boolean open = on && c != null && c.getWorld() != null && plugin.casino() != null && plugin.casino().closedMessage(c) == null;
            if (!open) {
                vanish(d);
                continue;
            }
            if (playerNear(c, range())) d.lastNear = now;
            else if (now - d.lastNear > 30_000) {
                vanish(d);
                continue;
            }
            if (now - d.lastNear > 2000) continue;          // gerade niemand da: keine neuen Gäste
            if (now >= d.rerollAt) {
                d.target = 1 + RND.nextInt(maxPerTable());
                d.rerollAt = now + 240_000 + RND.nextInt(300_000);
            }
            int count = d.count();
            if (count < d.target && now >= d.nextSpawnAt) {
                List<Integer> free = d.freeSlots();
                if (!free.isEmpty()) {
                    spawn(d, free.get(RND.nextInt(free.size())));
                    d.nextSpawnAt = now + (boost ? 1500 : 8000 + RND.nextInt(17000));
                }
            } else if (count > d.target) {
                for (Bot b : bots.values()) {
                    if (b.desk == d && b.state == State.SEATED && !b.leaveAfter) {
                        b.leaveAfter = true;
                        break;
                    }
                }
            }
        }
        for (Bot b : new ArrayList<>(bots.values())) {
            if (b.state != State.SEATED) continue;
            if (b.leaveAfter && !b.desk.busy(b)) {
                leave(b);
                continue;
            }
            if (!b.leaveAfter) b.desk.play(b);
        }
    }

    private boolean playerNear(Location c, double r) {
        for (Player p : c.getWorld().getPlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR && !boost) continue;     // Testserver: die Kamera ist Zuschauer
            if (p.getLocation().distanceSquared(c) <= r * r) return true;
        }
        return false;
    }

    // =================================================================================================================
    // Kommen, Sitzen, Gehen
    // =================================================================================================================

    private People.Variant pickVariant(Desk d) {
        if (plugin.people() == null) return null;
        List<People.Variant> pool = new ArrayList<>(plugin.people().group("gast"));
        pool.removeIf(v -> v.id().equals("gast_11") || v.id().equals("gast_12"));   // Pechvögel spielen nicht
        Set<String> used = new HashSet<>();
        for (Bot b : bots.values()) used.add(b.v.id());
        List<People.Variant> fresh = new ArrayList<>(pool);
        fresh.removeIf(v -> used.contains(v.id()));
        if (!fresh.isEmpty()) pool = fresh;
        return pool.isEmpty() ? null : pool.get(RND.nextInt(pool.size()));
    }

    private void spawn(Desk d, int slot) {
        People.Variant v = pickVariant(d);
        if (v == null) return;
        if (boost) plugin.getLogger().info("[Gäste-Test] " + d.label() + ": " + v.name() + " kommt an Platz " + slot);
        Bot b = new Bot(v);
        b.desk = d;
        b.slot = slot;
        b.route = pickRoute(d.center());
        Location start;
        if (b.route != null) {
            for (int i = b.route.size() - 1; i >= 0; i--) b.path.add(b.route.get(i));
            start = b.path.get(0).clone();
        } else {
            start = d.approach(slot);
        }
        b.path.add(d.approach(slot));
        if (!d.sits()) b.path.add(d.slotFloor(slot));
        if (b.path.size() > 1) start.setYaw(yawTo(start, b.path.get(1)));
        Mannequin m = plugin.people().mannequin(start, v.name(), v.skin(), v.slim());
        m.setPersistent(false);
        m.getPersistentDataContainer().set(botKey, PersistentDataType.STRING, b.id.toString());
        if (v.hat() != null) m.getEquipment().setHelmet(People.model(v.hat()));
        b.m = m;
        b.nextBlink = tick + 40 + RND.nextInt(80);
        bots.put(b.id, b);
        if (b.route == null) puff(start);
    }

    /** Am Ziel: hinsetzen (Blackjack, Poker) oder an den Roulette-Tisch stellen. */
    private void arrive(Bot b) {
        Desk d = b.desk;
        if (!d.ready()) {
            leave(b);
            return;
        }
        if (d.sits()) {
            if (!d.seat(b)) {
                if (boost) plugin.getLogger().info("[Gäste-Test] " + d.label() + ": " + b.name + " kann sich nicht setzen (Platz " + b.slot + ")");
                leave(b);
                return;
            }
        } else {
            Location at = d.slotFloor(b.slot);
            at.setYaw(d.slotYaw(b.slot));
            b.m.teleport(at);
            d.seat(b);
        }
        b.registered = true;
        b.state = State.SEATED;
        b.m.setBodyYaw(d.slotYaw(b.slot));
        b.nextLook = tick + 20;
        if (b.leaveAfter && !d.busy(b)) leave(b);
    }

    /** Aufstehen und weggehen (die Route vorwärts, ohne Route: verschwinden). Noch unterwegs: umdrehen. */
    private void leave(Bot b) {
        Desk d = b.desk;
        UUID reserved = b.reserved;
        boolean arriving = b.state == State.ARRIVING;
        if (b.registered) safeUnseat(b);
        b.registered = false;
        b.state = State.LEAVING;
        b.leaveAfter = false;
        b.reserved = null;
        if (arriving) {
            // den bisherigen Weg zurück (ohne Route: einfach verschwinden)
            List<Location> back = new ArrayList<>();
            if (b.route != null) for (int i = Math.min(b.idx, b.path.size()) - 1; i >= 0; i--) back.add(b.path.get(i));
            b.path.clear();
            b.idx = 0;
            b.path.addAll(back);
            if (back.isEmpty()) puff(b.m.getLocation());
            return;
        }
        if (b.m.isInsideVehicle()) b.m.leaveVehicle();
        b.path.clear();
        b.idx = 0;
        Location from = d.approach(b.slot);
        from.setYaw(Placeable.norm(d.slotYaw(b.slot) + 180));
        b.m.teleport(from);
        if (b.route != null) b.path.addAll(b.route);
        else {
            // ohne Route: zwei Schritte weg, dann verschwinden
            Vector out = from.toVector().subtract(d.center().toVector()).setY(0);
            if (out.lengthSquared() < 1e-6) out = new Vector(0, 0, 1);
            b.path.add(from.clone().add(out.normalize().multiply(1.6)));
        }
        if (reserved != null) {
            Player p = plugin.getServer().getPlayer(reserved);
            Location c = d.center();
            if (p != null && p.getWorld().equals(c.getWorld()) && p.getLocation().distanceSquared(c) <= 144) {
                CasinoText.send(p, "<white>" + Msg.escape(b.name) + "</white> macht dir Platz.");
                int slot = b.slot;
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (p.isOnline() && p.getWorld().equals(c.getWorld()) && p.getLocation().distanceSquared(c) <= 144) d.claim(p, slot);
                }, 4L);
            }
        }
    }

    private void safeUnseat(Bot b) {
        try {
            b.desk.unseat(b);
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("[Casino-Gäste] Aufstehen " + b.name + ": " + ex);
        }
    }

    /** Alle Gäste eines Tischs sofort weg (niemand mehr in der Nähe, Casino zu, Tisch abgebaut). */
    private void vanish(Desk d) {
        for (Iterator<Bot> it = bots.values().iterator(); it.hasNext(); ) {
            Bot b = it.next();
            if (b.desk != d) continue;
            if (b.registered) safeUnseat(b);
            if (b.m != null && b.m.isValid()) b.m.remove();
            it.remove();
        }
    }

    /** Gäste an einem Tisch sofort weg (z. B. bevor der Tisch verschoben wird). */
    public void vanishAt(Object game) {
        Desk d = desks.get(game);
        if (d != null) vanish(d);
    }

    /** Ein Schritt auf dem Weg; true, wenn das Ende erreicht ist. */
    private boolean walk(Bot b) {
        if (b.idx >= b.path.size()) return true;
        Location cur = b.m.getLocation();
        Location tgt = b.path.get(b.idx);
        if (!cur.getWorld().equals(tgt.getWorld())) return true;
        Vector d = tgt.toVector().subtract(cur.toVector());
        double len = d.length();
        Location next;
        if (len <= SPEED) {
            next = tgt.clone();
            b.idx++;
        } else {
            next = cur.clone().add(d.multiply(SPEED / len));
        }
        float yaw = cur.getYaw();
        double hx = tgt.getX() - cur.getX(), hz = tgt.getZ() - cur.getZ();
        if (hx * hx + hz * hz > 1e-4) {
            float want = (float) Math.toDegrees(Math.atan2(-hx, hz));
            float diff = Placeable.norm(want - yaw);
            yaw = Placeable.norm(yaw + (float) Math.max(-TURN, Math.min(TURN, diff)));
        }
        next.setYaw(yaw);
        next.setPitch(0);
        b.m.teleport(next);
        b.m.setBodyYaw(yaw);
        if (tick % 5 == 0) blink(b);
        return b.idx >= b.path.size();
    }

    /** Am Platz: blinzeln, umherschauen (Karten, Mitspieler, Spieler in der Nähe). */
    private void idle(Bot b) {
        blink(b);
        if (tick < b.nextLook) return;
        b.nextLook = tick + 40 + RND.nextInt(80);
        Location eye = b.m.getEyeLocation();
        Location target;
        int r = RND.nextInt(10);
        Player near = null;
        double best = 36;
        for (Player p : eye.getWorld().getPlayers()) {
            double dd = p.getLocation().distanceSquared(eye);
            if (dd < best) {
                best = dd;
                near = p;
            }
        }
        if (r < 2 && near != null) target = near.getEyeLocation();
        else if (r < 8) target = b.desk.look().add(RND.nextGaussian() * 0.35, 0, RND.nextGaussian() * 0.35);
        else {
            float yaw = b.desk.slotYaw(b.slot) + (RND.nextFloat() * 2 - 1) * 70;
            target = eye.clone().add(new Location(eye.getWorld(), 0, 0, 0, yaw, RND.nextInt(16) - 4).getDirection().multiply(4));
        }
        b.m.lookAt(target.getX(), target.getY(), target.getZ(), LookAnchor.EYES);
        b.m.setBodyYaw(b.desk.slotYaw(b.slot));
    }

    private void blink(Bot b) {
        if (b.blinkEnd >= 0 && tick >= b.blinkEnd) {
            b.m.setProfile(People.profile(b.name, b.v.skin(), b.v.slim()));
            b.blinkEnd = -1;
            b.nextBlink = tick + (RND.nextInt(6) == 0 ? 6 : 60 + RND.nextInt(70));
        } else if (b.blinkEnd < 0 && tick >= b.nextBlink) {
            b.m.setProfile(People.profile(b.name, b.v.skin() + "_b", b.v.slim()));
            b.blinkEnd = tick + 3;
        }
    }

    private static void puff(Location at) {
        if (at.getWorld() != null) at.getWorld().spawnParticle(Particle.CLOUD, at.clone().add(0, 1, 0), 8, 0.2, 0.4, 0.2, 0.01);
    }

    static float yawTo(Location from, Location to) {
        return Placeable.norm((float) Math.toDegrees(Math.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ())));
    }

    // =================================================================================================================
    // Spieler klickt einen Gast an
    // =================================================================================================================

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEntityEvent e) {
        Bot b = byEntity(e.getRightClicked());
        if (b == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        request(e.getPlayer(), b);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAttack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e) {
        if (byEntity(e.getAttacked()) != null) e.setCancelled(true);
    }

    private Bot byEntity(Entity e) {
        if (!(e instanceof Mannequin)) return null;
        UUID id = idOf(e);
        return id == null ? null : bots.get(id);
    }

    /**
     * Ein Spieler will den Platz eines Gasts (Klick auf den Gast oder seinen Platz). Läuft keine Runde, steht der Gast
     * sofort auf und der Spieler setzt sich; sonst spielt der Gast die Runde zu Ende und macht dann Platz.
     */
    public boolean request(Player p, UUID botId) {
        Bot b = bots.get(botId);
        if (b == null) return false;
        request(p, b);
        return true;
    }

    private void request(Player p, Bot b) {
        if (b.state == State.LEAVING) {
            p.sendActionBar(Msg.parse("<gray>" + Msg.escape(b.name) + " geht gerade."));
            return;
        }
        if (b.reserved != null && !b.reserved.equals(p.getUniqueId()) && plugin.getServer().getPlayer(b.reserved) != null) {
            CasinoText.send(p, "Den Platz von <white>" + Msg.escape(b.name) + "</white> hat schon ein anderer Spieler angefragt.");
            return;
        }
        String blocked = plugin.casino().checkMode(p);
        if (blocked != null) {
            CasinoText.error(p, blocked);
            return;
        }
        b.m.lookAt(p.getEyeLocation().getX(), p.getEyeLocation().getY(), p.getEyeLocation().getZ(), LookAnchor.EYES);
        b.nextLook = tick + 60;
        if (b.state == State.ARRIVING) {
            // noch unterwegs: dreht um, der Platz ist gleich frei
            leave(b);
            p.sendActionBar(Msg.parse("<white>" + Msg.escape(b.name) + " <gray>lässt dir den Platz."));
            return;
        }
        if (b.desk.busy(b)) {
            b.leaveAfter = true;
            b.reserved = p.getUniqueId();
            b.m.swingMainHand();
            CasinoText.send(p, "<white>" + Msg.escape(b.name) + "</white> spielt noch diese Runde. Warte bis zum Ende der Runde – "
                    + "dann wird der Platz für dich frei.");
            return;
        }
        b.reserved = p.getUniqueId();
        leave(b);
    }

    /** Für die Spiele: Name eines Gasts (oder null). */
    public String name(UUID id) {
        Bot b = bots.get(id);
        return b == null ? null : b.name;
    }

    /** Kleine Reaktion nach dem Ergebnis: Gewinner hebt die Hand, Verlierer schaut kurz nach unten. */
    public void react(UUID id, boolean won) {
        Bot b = bots.get(id);
        if (b == null || b.m == null || !b.m.isValid() || b.state != State.SEATED) return;
        if (won) {
            b.m.swingMainHand();
            if (RND.nextBoolean()) plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (b.m.isValid()) b.m.swingOffHand();
            }, 6L);
        } else {
            Location eye = b.m.getEyeLocation();
            Location down = eye.clone().add(new Location(eye.getWorld(), 0, 0, 0, b.desk.slotYaw(b.slot), 55).getDirection().multiply(3));
            b.m.lookAt(down.getX(), down.getY(), down.getZ(), LookAnchor.EYES);
            b.nextLook = tick + 50;
        }
    }

    /** Testserver: an jedem Tisch gleich 3 Gäste, kurz nacheinander. */
    public void testBoost() {
        boost = true;
        for (Desk d : desks()) {
            d.target = Math.min(3, maxPerTable());
            d.rerollAt = Long.MAX_VALUE;
            d.nextSpawnAt = 0;
            d.lastNear = System.currentTimeMillis();
        }
        for (long delay : new long[]{100L, 400L}) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                for (Desk d : desks()) plugin.getLogger().info("[Gäste-Test] " + d.label() + ": " + why(d));
            }, delay);
        }
    }

    /** Warum an einem Tisch (keine) Gäste sitzen – für /casino gaeste status und den Testserver. */
    private String why(Desk d) {
        int n = d.count();
        String head = n + " Gäste (Ziel " + d.target + ")";
        if (!enabled()) return head + ", Gäste aus";
        Location c;
        try {
            if (!d.ready()) return head + ", Tisch nicht bereit";
            c = d.center();
        } catch (RuntimeException e) {
            return head + ", Tisch-Fehler " + e;
        }
        if (c == null || c.getWorld() == null) return head + ", kein Ort";
        String closed = plugin.casino() == null ? "kein Casino" : plugin.casino().closedMessage(c);
        if (closed != null) return head + ", zu: " + closed;
        if (!playerNear(c, range())) return head + ", niemand in " + (int) range() + " Blöcken";
        if (plugin.people() == null || plugin.people().group("gast").isEmpty()) return head + ", keine Gast-Figuren";
        if (n < d.target && d.freeSlots().isEmpty()) return head + ", kein freier Platz";
        return head + ", ok";
    }

    private boolean boost;

    public int count() {
        return bots.size();
    }

    // =================================================================================================================
    // Routen
    // =================================================================================================================

    private void load() {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = yml.getConfigurationSection("routen");
        if (s == null) return;
        for (String name : s.getKeys(false)) {
            List<Location> pts = new ArrayList<>();
            for (String raw : s.getStringList(name)) {
                Location l = parse(raw);
                if (l != null) pts.add(l);
            }
            if (!pts.isEmpty()) routes.put(name, pts);
        }
    }

    private void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<String, List<Location>> e : routes.entrySet()) {
            List<String> out = new ArrayList<>();
            for (Location l : e.getValue()) out.add(format(l));
            yml.set("routen." + e.getKey(), out);
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("casino-routen.yml konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    static String format(Location l) {
        return String.format(Locale.ROOT, "%s;%.2f;%.2f;%.2f", l.getWorld().getName(), l.getX(), l.getY(), l.getZ());
    }

    private Location parse(String raw) {
        String[] p = raw.split(";");
        if (p.length < 4) return null;
        World w = plugin.getServer().getWorld(p[0]);
        if (w == null) return null;
        try {
            return new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Eine Route, deren erster Punkt nahe am Tisch liegt (zufällig, wenn es mehrere gibt). */
    private List<Location> pickRoute(Location table) {
        List<List<Location>> near = new ArrayList<>();
        for (List<Location> r : routes.values()) {
            Location first = r.get(0);
            if (first.getWorld() != null && first.getWorld().equals(table.getWorld()) && first.distanceSquared(table) <= ROUTE_RANGE * ROUTE_RANGE) {
                near.add(r);
            }
        }
        if (near.isEmpty()) return null;
        List<Location> out = new ArrayList<>();
        for (Location l : near.get(RND.nextInt(near.size()))) out.add(l.clone());
        return out;
    }

    private ItemStack wand() {
        ItemStack it = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Msg.parse("<!italic><gold>" + WAND));
        meta.lore(List.of(Msg.parse("<!italic><gray>Rechtsklick auf Block: Punkt setzen"),
                Msg.parse("<!italic><gray>Schleichen + Rechtsklick: letzten Punkt weg"),
                Msg.parse("<!italic><gray>Punkt 1 am Tisch, letzter Punkt = Ausgang"),
                Msg.parse("<!italic><gray>Speichern: <white>/casino route fertig")));
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(meta);
        return it;
    }

    private boolean isWand(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }

    private void takeWand(Player p) {
        for (ItemStack it : p.getInventory().getContents()) if (isWand(it)) p.getInventory().remove(it);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onWand(PlayerInteractEvent e) {
        if (!isWand(e.getItem())) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        List<Location> pts = editPoints.get(p.getUniqueId());
        if (pts == null) {
            Msg.send(p, "<red>Keine Route in Bearbeitung. Start: <white>/casino route neu <Name>");
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK && e.getAction() != Action.RIGHT_CLICK_AIR) return;
        if (p.isSneaking()) {
            if (pts.isEmpty()) return;
            pts.remove(pts.size() - 1);
            p.sendActionBar(Msg.parse("<yellow>Punkt entfernt <gray>· noch " + pts.size()));
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_WOOD_BREAK, 0.6f, 1.4f);
            return;
        }
        Location at;
        if (e.getClickedBlock() != null) {
            BlockFace f = e.getBlockFace();
            at = f == BlockFace.UP ? e.getClickedBlock().getLocation().add(0.5, 1, 0.5)
                    : e.getClickedBlock().getRelative(f).getLocation().add(0.5, 0, 0.5);
        } else {
            at = p.getLocation().clone();
        }
        addPoint(p, pts, at);
    }

    private void addPoint(Player p, List<Location> pts, Location at) {
        Location l = new Location(at.getWorld(), at.getX(), at.getY(), at.getZ());
        if (!pts.isEmpty() && pts.get(pts.size() - 1).distanceSquared(l) < 0.04) return;
        pts.add(l);
        p.sendActionBar(Msg.parse("<green>Punkt " + pts.size() + " gesetzt"
                + (pts.size() == 1 ? " <gray>(am Tisch: hier setzen sich die Gäste ab)" : "")));
        p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.2f + Math.min(0.8f, pts.size() * 0.05f));
    }

    /** Alle 10 Takte: Route für Admins mit Stab (in Bearbeitung) oder nach /casino route zeigen. */
    private void showRoutes() {
        long now = System.currentTimeMillis();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            List<Location> pts = null;
            if (editPoints.containsKey(p.getUniqueId()) && (isWand(p.getInventory().getItemInMainHand()) || isWand(p.getInventory().getItemInOffHand()))) {
                pts = editPoints.get(p.getUniqueId());
            } else if (showUntil.getOrDefault(p.getUniqueId(), 0L) > now) {
                pts = routes.get(showName.get(p.getUniqueId()));
            }
            if (pts != null && !pts.isEmpty()) draw(p, pts);
        }
    }

    private void draw(Player p, List<Location> pts) {
        Particle.DustOptions line = new Particle.DustOptions(Color.fromRGB(0xF2C94C), 0.7f);
        for (int i = 0; i < pts.size(); i++) {
            Location a = pts.get(i);
            if (!a.getWorld().equals(p.getWorld()) || a.distanceSquared(p.getLocation()) > 64 * 64) continue;
            Color c = i == 0 ? Color.fromRGB(0x5BE07A) : i == pts.size() - 1 ? Color.fromRGB(0xFF5A5A) : Color.fromRGB(0xF2C94C);
            p.spawnParticle(Particle.DUST, a.clone().add(0, 0.15, 0), 6, 0.08, 0.1, 0.08, 0, new Particle.DustOptions(c, 1.4f));
            if (i + 1 < pts.size()) {
                Location b = pts.get(i + 1);
                if (!b.getWorld().equals(a.getWorld())) continue;
                double len = a.distance(b);
                int n = (int) Math.min(60, Math.ceil(len / 0.4));
                for (int k = 1; k < n; k++) {
                    double t = k / (double) n;
                    p.spawnParticle(Particle.DUST, a.getX() + (b.getX() - a.getX()) * t, a.getY() + 0.15 + (b.getY() - a.getY()) * t,
                            a.getZ() + (b.getZ() - a.getZ()) * t, 1, 0, 0, 0, 0, line);
                }
            }
        }
    }

    /** /casino route neu|bearbeiten|punkt|zurueck|fertig|abbrechen|liste|zeigen|test|entfernen */
    public void routeCommand(Player p, String[] args) {
        if (!p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur Admins können Routen für die Casino-Gäste setzen.");
            return;
        }
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "hilfe";
        String name = args.length > 2 ? args[2].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "") : null;
        UUID me = p.getUniqueId();
        switch (sub) {
            case "neu", "bearbeiten" -> {
                if (name == null || name.isEmpty()) {
                    Msg.send(p, "<red>Name fehlt: <white>/casino route " + sub + " <Name>");
                    return;
                }
                if (sub.equals("bearbeiten") && !routes.containsKey(name)) {
                    Msg.send(p, "<red>Keine Route „" + name + "“. Liste: /casino route liste");
                    return;
                }
                List<Location> pts = new ArrayList<>();
                if (sub.equals("bearbeiten")) for (Location l : routes.get(name)) pts.add(l.clone());
                editName.put(me, name);
                editPoints.put(me, pts);
                takeWand(p);
                p.getInventory().addItem(wand());
                Msg.send(p, "<gold>Route „" + name + "“ " + (sub.equals("neu") ? "angelegt" : "in Bearbeitung") + ".");
                Msg.send(p, "<gray>Mit dem <gold>Routen-Stab</gold> auf den Boden klicken: <white>Punkt 1 neben den Tisch</white>, dann den Weg "
                        + "entlang, der <white>letzte Punkt</white> ist der Ausgang (dort verschwinden die Gäste). Schleichen + Klick nimmt den "
                        + "letzten Punkt weg, <white>/casino route punkt</white> setzt einen Punkt an deiner Position. Speichern: "
                        + "<click:run_command:'/casino route fertig'><green>[/casino route fertig]</green></click>");
            }
            case "punkt" -> {
                List<Location> pts = editPoints.get(me);
                if (pts == null) Msg.send(p, "<red>Keine Route in Bearbeitung. Start: /casino route neu <Name>");
                else addPoint(p, pts, p.getLocation());
            }
            case "zurueck", "zurück" -> {
                List<Location> pts = editPoints.get(me);
                if (pts == null || pts.isEmpty()) Msg.send(p, "<red>Kein Punkt zum Entfernen.");
                else {
                    pts.remove(pts.size() - 1);
                    Msg.send(p, "<yellow>Letzten Punkt entfernt (noch " + pts.size() + ").");
                }
            }
            case "fertig" -> {
                List<Location> pts = editPoints.get(me);
                if (pts == null) {
                    Msg.send(p, "<red>Keine Route in Bearbeitung.");
                    return;
                }
                if (pts.size() < 2) {
                    Msg.send(p, "<red>Eine Route braucht mindestens 2 Punkte (Tisch und Ausgang).");
                    return;
                }
                String n = editName.remove(me);
                routes.put(n, new ArrayList<>(pts));
                editPoints.remove(me);
                takeWand(p);
                save();
                Desk d = nearestDesk(pts.get(0));
                Msg.send(p, "<green>Route „" + n + "“ gespeichert (" + pts.size() + " Punkte, " + String.format(Locale.ROOT, "%.0f", length(pts))
                        + " Blöcke)." + (d == null ? " <yellow>Kein Tisch in " + (int) ROUTE_RANGE + " Blöcken um Punkt 1 – die Route wird so nicht benutzt."
                        : " <gray>Gilt für Tische nahe Punkt 1, z. B. <white>" + d.label() + "</white>."));
            }
            case "abbrechen" -> {
                editName.remove(me);
                editPoints.remove(me);
                takeWand(p);
                Msg.send(p, "<gray>Bearbeitung abgebrochen.");
            }
            case "liste" -> {
                if (routes.isEmpty()) {
                    Msg.send(p, "<gray>Noch keine Routen. Neu: <white>/casino route neu <Name>");
                    return;
                }
                Msg.send(p, "<gold>Routen der Casino-Gäste:");
                for (Map.Entry<String, List<Location>> e : routes.entrySet()) {
                    Desk d = nearestDesk(e.getValue().get(0));
                    Msg.send(p, "<white>" + e.getKey() + " <gray>· " + e.getValue().size() + " Punkte · "
                            + String.format(Locale.ROOT, "%.0f", length(e.getValue())) + " Blöcke · " + (d == null ? "<yellow>kein Tisch in der Nähe" : d.label())
                            + " <click:run_command:'/casino route zeigen " + e.getKey() + "'><aqua>[zeigen]</aqua></click>"
                            + " <click:run_command:'/casino route test " + e.getKey() + "'><green>[testen]</green></click>"
                            + " <click:suggest_command:'/casino route entfernen " + e.getKey() + "'><red>[entfernen]</red></click>");
                }
            }
            case "zeigen" -> {
                if (name == null || !routes.containsKey(name)) {
                    Msg.send(p, "<red>Keine Route „" + name + "“.");
                    return;
                }
                showName.put(me, name);
                showUntil.put(me, System.currentTimeMillis() + 20_000);
                Msg.send(p, "<gray>Route „" + name + "“ wird 20 s angezeigt: <green>grün</green> = am Tisch, <red>rot</red> = Ausgang.");
            }
            case "test" -> {
                if (name == null || !routes.containsKey(name)) {
                    Msg.send(p, "<red>Keine Route „" + name + "“.");
                    return;
                }
                testWalk(routes.get(name));
                Msg.send(p, "<gray>Ein Gast läuft die Route vom Ausgang zum Tisch und wieder zurück.");
            }
            case "entfernen", "loeschen", "löschen" -> {
                if (name == null || routes.remove(name) == null) {
                    Msg.send(p, "<red>Keine Route „" + name + "“.");
                    return;
                }
                save();
                Msg.send(p, "<green>Route „" + name + "“ entfernt.");
            }
            default -> {
                Msg.send(p, "<gold>Routen für die Casino-Gäste:");
                Msg.send(p, "<white>/casino route neu <Name> <gray>· Routen-Stab holen, Punkte setzen");
                Msg.send(p, "<white>/casino route fertig <gray>· speichern · <white>abbrechen");
                Msg.send(p, "<white>/casino route liste | zeigen | test | bearbeiten | entfernen <Name>");
                Msg.send(p, "<gray>Punkt 1 neben den Tisch, der letzte ist der Ausgang. Gäste kommen den Weg rückwärts und gehen ihn vorwärts.");
            }
        }
    }

    /** /casino gaeste [an|aus|weg|anzahl <1-5>] */
    public void guestCommand(Player p, String[] args) {
        if (!p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur für Admins.");
            return;
        }
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "status";
        switch (sub) {
            case "an", "aus" -> {
                plugin.getConfig().set("casino.gaeste.aktiv", sub.equals("an"));
                plugin.saveConfig();
                if (sub.equals("aus")) clearAll();
                Msg.send(p, sub.equals("an") ? "<green>Casino-Gäste an." : "<yellow>Casino-Gäste aus.");
            }
            case "weg" -> {
                clearAll();
                Msg.send(p, "<gray>Alle Gäste sind weg (neue kommen, solange die Gäste an sind).");
            }
            case "anzahl", "max" -> {
                try {
                    int n = Math.max(1, Math.min(5, Integer.parseInt(args[2])));
                    plugin.getConfig().set("casino.gaeste.max", n);
                    plugin.saveConfig();
                    for (Desk d : desks.values()) d.rerollAt = 0;
                    Msg.send(p, "<green>Je Tisch zufällig 1 bis " + n + " Gäste.");
                } catch (RuntimeException e) {
                    Msg.send(p, "<red>/casino gaeste anzahl <1-5>");
                }
            }
            default -> {
                Msg.send(p, "<gold>Casino-Gäste: " + (enabled() ? "<green>an" : "<red>aus") + " <gray>· je Tisch 1 bis " + maxPerTable()
                        + " · gerade " + bots.size() + " Gäste · " + routes.size() + " Routen");
                for (Desk d : desks()) {
                    Msg.send(p, "<gray>· " + d.label() + ": <white>" + why(d));
                }
                Msg.send(p, "<gray>/casino gaeste an | aus | weg | anzahl <1-5> · Routen: /casino route");
            }
        }
    }

    private void clearAll() {
        for (Desk d : new ArrayList<>(desks.values())) vanish(d);
        for (Bot b : new ArrayList<>(bots.values())) if (b.m != null) b.m.remove();
        bots.clear();
    }

    public List<String> tab(String[] args) {
        if (args.length == 2) return List.of("neu", "bearbeiten", "punkt", "zurueck", "fertig", "abbrechen", "liste", "zeigen", "test", "entfernen");
        if (args.length == 3) return new ArrayList<>(routes.keySet());
        return List.of();
    }

    /** Vorschau: ein Gast läuft die Route rückwärts und vorwärts, ohne sich zu setzen. */
    private void testWalk(List<Location> route) {
        People.Variant v = pickVariant(null);
        if (v == null) return;
        Bot b = new Bot(v);
        List<Location> back = new ArrayList<>();
        for (int i = route.size() - 1; i >= 0; i--) back.add(route.get(i).clone());
        b.path.addAll(back);
        for (int i = 1; i < route.size(); i++) b.path.add(route.get(i).clone());
        Location start = back.get(0).clone();
        if (back.size() > 1) start.setYaw(yawTo(start, back.get(1)));
        Mannequin m = plugin.people().mannequin(start, v.name(), v.skin(), v.slim());
        m.setPersistent(false);
        m.getPersistentDataContainer().set(botKey, PersistentDataType.STRING, b.id.toString());
        b.m = m;
        b.state = State.LEAVING;
        bots.put(b.id, b);
    }

    private Desk nearestDesk(Location l) {
        Desk best = null;
        double bd = ROUTE_RANGE * ROUTE_RANGE;
        for (Desk d : desks()) {
            Location c;
            try {
                c = d.center();
            } catch (RuntimeException e) {
                continue;
            }
            if (c == null || c.getWorld() == null || !c.getWorld().equals(l.getWorld())) continue;
            double dd = c.distanceSquared(l);
            if (dd <= bd) {
                bd = dd;
                best = d;
            }
        }
        return best;
    }

    static double length(List<Location> pts) {
        double s = 0;
        for (int i = 1; i < pts.size(); i++) {
            Location a = pts.get(i - 1), b = pts.get(i);
            s += Math.sqrt(Math.pow(a.getX() - b.getX(), 2) + Math.pow(a.getY() - b.getY(), 2) + Math.pow(a.getZ() - b.getZ(), 2));
        }
        return s;
    }

    // =================================================================================================================
    // Poker-Entscheidung (rein, prüfbar)
    // =================================================================================================================

    /** Stärke zweier Startkarten (Ränge 2–14), 0 bis 1. */
    public static double preflop(int r1, int r2, boolean suited) {
        int a = Math.max(r1, r2), b = Math.min(r1, r2);
        double s;
        if (a == b) s = 0.55 + a / 14.0 * 0.4;
        else s = (a + b) / 28.0 * 0.6 + (a == 14 ? 0.08 : 0);
        if (suited) s += 0.05;
        if (a - b == 1) s += 0.04;
        return Math.min(1, s);
    }

    /** Stärke nach dem Flop aus der Kategorie (0 Höchste Karte … 8 Straight Flush) und der des Boards allein. */
    public static double postflop(int category, int boardCategory) {
        double[] base = {0.18, 0.5, 0.7, 0.8, 0.86, 0.89, 0.94, 0.98, 0.995};
        int c = Math.max(0, Math.min(8, category));
        if (c <= boardCategory) return Math.min(0.3, base[c]);     // spielt nur das Board
        return base[c];
    }

    /**
     * Entscheidung: "fold", "check", "call" oder "raise:&lt;Anteil vom Pot&gt;". s Stärke 0–1, toCall zu zahlen, pot im
     * Topf, bb Big Blind, r Zufall 0–1.
     */
    public static String pokerChoice(double s, long toCall, long pot, long bb, boolean canRaise, double r) {
        if (toCall <= 0) {
            if (canRaise && s > 0.75 && r < 0.7) return "raise:" + (s > 0.9 ? "0.9" : "0.6");
            if (canRaise && s < 0.3 && r < 0.07) return "raise:0.5";      // kleiner Bluff
            return "check";
        }
        double odds = toCall / (double) Math.max(1, pot + toCall);
        if (canRaise && s > 0.85 && r < 0.45) return "raise:1.0";
        if (s >= odds + 0.15 || (s > 0.5 && toCall <= bb * 4)) return "call";
        if (r < 0.05) return "call";
        return "fold";
    }

    /** Selbsttest: Poker-Entscheidungen, Kennungen, Routenlänge. */
    public static List<String> selfTest() {
        List<String> fails = new ArrayList<>();
        UUID b = newId();
        if (!isBot(b)) fails.add("Gast-Kennung wird nicht erkannt");
        if (isBot(UUID.randomUUID())) fails.add("Spieler-Kennung gilt als Gast");
        if (preflop(14, 14, false) < 0.9) fails.add("AA zu schwach: " + preflop(14, 14, false));
        if (preflop(7, 2, false) > 0.4) fails.add("72 zu stark: " + preflop(7, 2, false));
        if (!pokerChoice(0.1, 500, 100, 20, true, 0.5).equals("fold")) fails.add("Müll gegen großen Einsatz passt nicht");
        if (pokerChoice(0.95, 0, 100, 20, true, 0.1).equals("check")) fails.add("Monster schiebt nur");
        if (!pokerChoice(0.6, 20, 60, 20, true, 0.9).equals("call")) fails.add("mittlere Hand geht billig nicht mit");
        if (postflop(1, 1) > 0.3) fails.add("Board-Paar zählt als eigenes Paar");
        int raises = 0;
        Random r = new Random(7);
        for (int i = 0; i < 1000; i++) if (pokerChoice(r.nextDouble(), r.nextInt(3) * 20, 200, 20, true, r.nextDouble()).startsWith("raise")) raises++;
        if (raises < 80 || raises > 450) fails.add("Erhöhungen unplausibel: " + raises + " von 1000");
        return fails;
    }
}
