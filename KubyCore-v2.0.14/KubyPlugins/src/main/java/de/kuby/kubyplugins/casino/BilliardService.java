package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.CasinoFx;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Billard (8-Ball, Besitzer 07.12.: „normales 1 gegen 1 um Chips“). Ablauf: Klick auf einen freien Tisch, Einsatz wählen –
 * die Chips liegen dann beim Tisch (escrow, übersteht keinen Absturz: beim nächsten Start zurück). Ein zweiter Spieler
 * klickt und nimmt an, der Anstoß wird ausgelost. Steuerung (Besitzer 08.12.: WASD): der Schütze sitzt während seines Zugs
 * auf einem unsichtbaren Sitz am Tisch (Laufen aus, Kamera frei). A/D drehen den Queue um die Weiße (tippen 0,1°, halten
 * immer schneller, links/rechts so, wie man auf den Tisch schaut), W/S Kraft in 5-%-Schritten, Leertaste holt aus und
 * stößt, Shift steht auf (der Zug bleibt offen, Klick auf den Tisch setzt wieder hin). Zum Zugbeginn zeigt der Queue auf
 * die nächste erlaubte Kugel. Weiße in der Hand: WASD schiebt sie, Leertaste oder Rechtsklick legt sie hin. Je Zug 45 s, Zeit um: Foul; zweimal: verloren. Wer geht oder aufgibt, verliert. Der Gewinner bekommt beide
 * Einsätze minus Hausanteil (casino.billard.rake, 5 %).
 *
 * <p>Solo (08.12.): gegen die Haus-KI {@link #AI} ({@link BilliardAi}), mit Einsatz (Sieg zahlt casino.billard.solo-quote,
 * 1,8-fach) oder als Übung ohne Chips. Die KI überlegt kurz, dreht den Queue sichtbar ins Ziel, holt aus und stößt.
 */
public final class BilliardService implements Placeable, Listener {

    public static final long[] STAKES = {100, 500, 1_000, 5_000, 10_000, 50_000};
    private static final String GAME = "Billard";
    private static final int WAIT_TICKS = 20 * 180, WINDUP = 10, REPEAT = 5;
    /** Sitzhöhe über dem Boden: so liegen die Augen des Sitzenden etwa so hoch wie im Stehen. */
    private static final double SEAT_H = 0.6;
    private static final double NEAR = 4.4;
    /** Name der Haus-KI im Solo-Spiel. */
    public static final String AI = "Bruno (KI)";

    enum State { WAIT, PLAY, OVER }

    static final class Match {
        final UUID[] p = new UUID[2];
        final String[] name = new String[2];
        final long stake;
        State state = State.WAIT;
        Pool8 g;
        int age, turnTicks, overTicks;
        final int[] timeouts = new int[2];
        boolean placing;
        /** Kraft je Sitz (bleibt für den nächsten Stoß stehen). */
        final double[] pow = {0.5, 0.5};
        double[] aim = {1, 0};
        /** Sitz des Schützen, aufgestanden (Shift), Sitz wird gerade vom Plugin geräumt, Ausholen läuft (Ticks, -1 = nein). */
        ArmorStand seat;
        boolean stood, unseating;
        int windup = -1;
        /** Tasten A, D, W, S: gedrückt und wie lange gehalten; Drehsinn von A (beim Drücken festgelegt); Leertaste. */
        final boolean[] down = new boolean[4];
        final int[] hold = new int[4];
        int turnSign = -1;
        boolean jump;
        /** Solo gegen die KI (Sitz 1, ohne Spieler). */
        boolean solo;
        BilliardAi.Plan plan;
        int aiStart;
        double aiFrom;

        Match(Player host, long stake) {
            p[0] = host == null ? null : host.getUniqueId();
            name[0] = host == null ? "Test" : host.getName();
            this.stake = stake;
        }

        int seat(UUID id) {
            return id.equals(p[0]) ? 0 : id.equals(p[1]) ? 1 : -1;
        }
    }

    private static final class Table {
        final BilliardTable t;
        Match m;

        Table(BilliardTable t) {
            this.t = t;
        }
    }

    private final KubyPlugins plugin;
    private final File file;
    private final NamespacedKey tag, click;
    private final SecureRandom rng = new SecureRandom();
    private final Map<String, String> raw = new LinkedHashMap<>();
    private final Map<String, Table> tables = new LinkedHashMap<>();
    private final Map<UUID, Long> escrow = new HashMap<>();
    private BukkitTask task;

    public BilliardService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "billard.yml");
        this.tag = new NamespacedKey(plugin, "billard");
        this.click = new NamespacedKey(plugin, "billard_click");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection m = yml.getConfigurationSection("tische");
        if (m != null) for (String id : m.getKeys(false)) raw.put(id, m.getString(id));
        // Nach einem Absturz: Einsätze offener Partien zurück
        ConfigurationSection e = yml.getConfigurationSection("escrow");
        int n = 0;
        if (e != null) {
            for (String k : e.getKeys(false)) {
                try {
                    long a = e.getLong(k);
                    if (a > 0) plugin.casino().giveChips(UUID.fromString(k), a);
                    n++;
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        if (n > 0) plugin.getLogger().info("Billard: " + n + " Einsätze vom letzten Lauf zurückgegeben.");
        save();
    }

    // =================================================================================================================
    // Laden, Aufbau, Speichern
    // =================================================================================================================

    private Table load(String id) {
        Table t = tables.get(id);
        if (t != null) return t;
        String line = raw.get(id);
        if (line == null) return null;
        String[] p = line.split(";");
        World w = Bukkit.getWorld(p[0]);
        if (w == null) return null;
        try {
            Location c = new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]));
            t = new Table(new BilliardTable(id, c, Float.parseFloat(p[4]), tag, click));
            tables.put(id, t);
            return t;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private void build(Table t) {
        t.t.build();
        if (t.m != null && t.m.g != null) t.t.balls(t.m.g);
        refresh(t);
    }

    public void start() {
        if (task != null) return;
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void respawn() {
        for (String id : raw.keySet()) {
            Table t = load(id);
            if (t == null) continue;
            Location c = t.t.center();
            if (c.getWorld().isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4) && !t.t.ready()) build(t);
        }
        start();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        for (String id : raw.keySet()) {
            Table t = load(id);
            if (t == null) continue;
            Location c = t.t.center();
            if (c.getWorld().equals(e.getWorld()) && (c.getBlockX() >> 4) == e.getChunk().getX() && (c.getBlockZ() >> 4) == e.getChunk().getZ()) {
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (!t.t.ready()) build(t);
                }, 5L);
            }
        }
    }

    /** Abschalten: offene Partien abbrechen, Einsätze zurück. */
    public void shutdown() {
        if (task != null) task.cancel();
        task = null;
        for (Table t : tables.values()) {
            if (t.m != null && t.m.state != State.OVER) cancel(t, "Der Server startet neu – Einsätze zurück.");
            t.m = null;
            t.t.removeAll();
        }
        save();
    }

    public boolean hasTable() {
        return !raw.isEmpty();
    }

    private void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<String, String> e : raw.entrySet()) yml.set("tische." + e.getKey(), e.getValue());
        for (Map.Entry<UUID, Long> e : escrow.entrySet()) yml.set("escrow." + e.getKey(), e.getValue());
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("billard.yml konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    private double rake() {
        return Math.max(0, Math.min(0.5, plugin.getConfig().getDouble("casino.billard.rake", 0.05)));
    }

    private int turnTicks() {
        return 20 * Math.max(10, plugin.getConfig().getInt("casino.billard.zug-sekunden", 45));
    }

    public long prize(long stake) {
        long pot = 2 * stake;
        return pot - Math.round(pot * rake());
    }

    private double soloQuote() {
        return Math.max(1.0, Math.min(3.0, plugin.getConfig().getDouble("casino.billard.solo-quote", 1.8)));
    }

    /** Auszahlung bei einem Sieg gegen die KI. */
    public long soloPrize(long stake) {
        return Math.round(stake * soloQuote());
    }

    private double aiError() {
        return Math.max(0, Math.min(10, plugin.getConfig().getDouble("casino.billard.ki-streuung", 1.2)));
    }

    // =================================================================================================================
    // Partie: herausfordern, annehmen, abbrechen
    // =================================================================================================================

    private Table matchOf(UUID id) {
        for (Table t : tables.values()) if (t.m != null && t.m.state != State.OVER && t.m.seat(id) >= 0) return t;
        return null;
    }

    private String take(Player p, long stake) {
        if (!plugin.casino().takeChips(p.getUniqueId(), stake)) return "So viele Chips hast du nicht. Tausch sie an der Kasse.";
        escrow.merge(p.getUniqueId(), stake, Long::sum);
        save();
        return null;
    }

    private void refund(UUID id) {
        Long a = escrow.remove(id);
        if (a != null && a > 0) plugin.casino().giveChips(id, a);
        save();
    }

    /** Herausfordern: Einsatz liegt beim Tisch, bis jemand annimmt. Rückgabe: Fehler oder null. */
    public String challenge(Player p, String id, long stake) {
        Table t = load(id);
        if (t == null) return "Tisch nicht gefunden.";
        String blocked = blocked(p, t);
        if (blocked != null) return blocked;
        if (t.m != null) return "An diesem Tisch wird schon gespielt.";
        if (matchOf(p.getUniqueId()) != null) return "Du spielst schon an einem Billardtisch.";
        if (stake <= 0) return "Ungültiger Einsatz.";
        String err = take(p, stake);
        if (err != null) return err;
        t.m = new Match(p, stake);
        refresh(t);
        p.playSound(p.getLocation(), Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.7f, 1.2f);
        Msg.send(p, CasinoText.PREFIX + "<gray>Du wartest auf einen Gegner · Einsatz <white>" + CasinoText.chips(stake)
                + "</white>. Zurückziehen: Klick auf den Tisch.");
        for (Player o : t.t.center().getWorld().getPlayers()) {
            if (o.equals(p) || o.getLocation().distanceSquared(t.t.center()) > 400) continue;
            Msg.send(o, CasinoText.PREFIX + "<white>" + Msg.escape(p.getName()) + "</white> <gray>sucht einen Billard-Gegner um <yellow>"
                    + CasinoText.chips(stake) + "</yellow> – Klick auf den Tisch zum Annehmen.");
        }
        return null;
    }

    /** Annehmen: zweiter Einsatz, Anstoß auslosen. */
    public String accept(Player p, String id) {
        Table t = load(id);
        if (t == null) return "Tisch nicht gefunden.";
        String blocked = blocked(p, t);
        if (blocked != null) return blocked;
        Match m = t.m;
        if (m == null || m.state != State.WAIT) return "Hier wartet gerade niemand.";
        if (m.seat(p.getUniqueId()) == 0) return "Das ist deine eigene Herausforderung.";
        if (matchOf(p.getUniqueId()) != null) return "Du spielst schon an einem Billardtisch.";
        Player host = Bukkit.getPlayer(m.p[0]);
        if (host == null) return "Der Herausforderer ist nicht mehr da.";
        String err = take(p, m.stake);
        if (err != null) return err;
        m.p[1] = p.getUniqueId();
        m.name[1] = p.getName();
        m.g = new Pool8(rng);
        m.g.turn = rng.nextInt(2);
        m.state = State.PLAY;
        m.placing = true;
        m.turnTicks = 0;
        t.t.balls(m.g);
        refresh(t);
        String breaker = m.name[m.g.turn];
        for (Player q : players(m)) {
            UiDialog.close(q);
            q.playSound(q.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
            Msg.send(q, CasinoText.PREFIX + "<#7FE08A><b>Billard</b></#7FE08A> <white>" + Msg.escape(m.name[0]) + "</white> <gray>gegen</gray> <white>"
                    + Msg.escape(m.name[1]) + "</white> <gray>um <yellow>" + CasinoText.chips(m.stake) + "</yellow> je Spieler. Anstoß: <white>"
                    + Msg.escape(breaker) + "</white>.");
            Msg.send(q, "<dark_gray> • <white>A/D</white> <gray>Queue drehen · <white>W/S</white> <gray>Kraft · <white>Leertaste</white> <gray>Stoß · <white>Shift</white> <gray>aufstehen (Klick auf den Tisch: wieder hinsetzen)");
        }
        return null;
    }

    /** Solo gegen die Haus-KI; stake 0 = Übung ohne Chips. */
    public String solo(Player p, String id, long stake) {
        Table t = load(id);
        if (t == null) return "Tisch nicht gefunden.";
        String blocked = blocked(p, t);
        if (blocked != null) return blocked;
        if (t.m != null) return "An diesem Tisch wird schon gespielt.";
        if (matchOf(p.getUniqueId()) != null) return "Du spielst schon an einem Billardtisch.";
        if (stake < 0) return "Ungültiger Einsatz.";
        if (stake > 0) {
            String err = take(p, stake);
            if (err != null) return err;
        }
        Match m = new Match(p, stake);
        m.solo = true;
        m.name[1] = AI;
        m.g = new Pool8(rng);
        m.g.turn = rng.nextInt(2);
        m.state = State.PLAY;
        m.placing = true;
        m.turnTicks = 0;
        t.m = m;
        t.t.balls(m.g);
        refresh(t);
        UiDialog.close(p);
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
        Msg.send(p, CasinoText.PREFIX + "<#7FE08A><b>Billard solo</b></#7FE08A> <gray>gegen <white>" + AI + "</white> "
                + (stake > 0 ? "um <yellow>" + CasinoText.chips(stake) + "</yellow> · Sieg zahlt <gold>" + CasinoText.chips(soloPrize(stake)) + "</gold>"
                : "· Übungspartie ohne Chips") + ". <gray>Anstoß: <white>" + (m.g.turn == 0 ? Msg.escape(p.getName()) : AI) + "</white>.");
        Msg.send(p, "<dark_gray> • <white>A/D</white> <gray>Queue drehen · <white>W/S</white> <gray>Kraft · <white>Leertaste</white> <gray>Stoß · <white>Shift</white> <gray>aufstehen (Klick auf den Tisch: wieder hinsetzen)");
        return null;
    }

    /** Herausforderung zurückziehen. */
    public String withdraw(Player p, String id) {
        Table t = load(id);
        if (t == null || t.m == null || t.m.state != State.WAIT || t.m.seat(p.getUniqueId()) != 0) return "Du wartest hier auf niemanden.";
        refund(p.getUniqueId());
        t.m = null;
        refresh(t);
        Msg.send(p, CasinoText.PREFIX + "<gray>Herausforderung zurückgezogen, Einsatz zurück.");
        return null;
    }

    /** Aufgeben: der andere gewinnt. */
    public String resign(Player p, String id) {
        Table t = load(id);
        if (t == null || t.m == null || t.m.state != State.PLAY) return "Hier läuft keine Partie von dir.";
        int seat = t.m.seat(p.getUniqueId());
        if (seat < 0) return "Hier läuft keine Partie von dir.";
        t.m.g.forfeit(seat);
        end(t, 1 - seat, Msg.escape(p.getName()) + " gibt auf");
        return null;
    }

    /** Abbruch ohne Sieger: alle Einsätze zurück. */
    private void cancel(Table t, String why) {
        Match m = t.m;
        if (m == null) return;
        for (int i = 0; i < 2; i++) {
            if (m.p[i] == null) continue;
            refund(m.p[i]);
            Player q = Bukkit.getPlayer(m.p[i]);
            if (q != null) Msg.send(q, CasinoText.PREFIX + "<gray>" + why);
        }
        unseat(m);
        t.t.hideCue();
        t.t.balls(null);
        t.m = null;
        refresh(t);
    }

    private String blocked(Player p, Table t) {
        String b = plugin.casino().checkMode(p);
        if (b != null) return b;
        return plugin.casino().closedMessage(t.t.center());
    }

    private List<Player> players(Match m) {
        List<Player> l = new ArrayList<>();
        for (UUID id : m.p) {
            Player q = id == null ? null : Bukkit.getPlayer(id);
            if (q != null) l.add(q);
        }
        return l;
    }

    // =================================================================================================================
    // Spielen
    // =================================================================================================================

    private void tick() {
        for (Table t : tables.values()) {
            Match m = t.m;
            if (m == null) continue;
            switch (m.state) {
                case WAIT -> {
                    if (++m.age > WAIT_TICKS || Bukkit.getPlayer(m.p[0]) == null) {
                        refund(m.p[0]);
                        Player h = Bukkit.getPlayer(m.p[0]);
                        if (h != null) Msg.send(h, CasinoText.PREFIX + "<gray>Niemand hat deine Billard-Herausforderung angenommen – Einsatz zurück.");
                        t.m = null;
                        refresh(t);
                    }
                }
                case PLAY -> play(t, m);
                case OVER -> {
                    if (++m.overTicks > 100) {
                        t.t.balls(null);
                        t.m = null;
                        refresh(t);
                    }
                }
            }
        }
    }

    private void play(Table t, Match m) {
        Pool8 g = m.g;
        if (!t.t.ready()) return;
        // Der Sitz gehört nur dem, der am Zug ist; während die Kugeln rollen bleibt er sitzen
        if (m.seat != null && !g.shooting()) {
            Player sp = m.p[g.turn] == null ? null : Bukkit.getPlayer(m.p[g.turn]);
            if (sp == null || !seated(m, sp)) unseat(m);
        }
        if (g.shooting()) {
            boolean moving = g.tick();
            t.t.balls(g);
            sounds(t, g.clicks);
            if (!moving) {
                int shooter = g.turn;
                Pool8.Shot s = g.finish();
                t.t.balls(g);
                after(t, shooter, s);
            }
            return;
        }
        if (m.solo && g.turn == 1) {
            ai(t, m);
            return;
        }
        Player cur = Bukkit.getPlayer(m.p[g.turn]);
        if (cur == null) return;   // Verlassen regelt onQuit
        Player other = m.p[1 - g.turn] == null ? null : Bukkit.getPlayer(m.p[1 - g.turn]);
        int left = turnTicks() - ++m.turnTicks;
        if (left <= 0) {
            timeout(t, m);
            return;
        }
        String clock = (left / 20) / 60 + ":" + String.format(Locale.ROOT, "%02d", (left / 20) % 60);
        String clockCol = left < 200 ? "<red>" : "<gray>";
        boolean seated = seated(m, cur);
        boolean near = seated || cur.getWorld().equals(t.t.center().getWorld()) && horiz(cur.getLocation(), t.t.center()) < NEAR;
        if (!seated && near && !m.stood && !cur.isInsideVehicle()) seated = sit(t, m, cur);
        if (m.placing && g.cue().in) handStart(g);
        double pw = m.pow[g.turn];
        if (m.windup >= 0) {
            // Ausholen: Queue zieht zurück (weiter, je mehr Kraft), schnellt vor, dann der Stoß
            int k = m.windup++;
            if (k < WINDUP) {
                double f = (k + 1) / (double) WINDUP;
                t.t.cue(g, m.aim[0], m.aim[1], pw * (0.3 + 0.7 * f * f * (3 - 2 * f)));
            } else if (k == WINDUP) {
                t.t.cue(g, m.aim[0], m.aim[1], 0);
            } else {
                m.windup = -1;
                shoot(t, m, pw);
                return;
            }
            cur.sendActionBar(Msg.parse("<gray>Stoß · Kraft <white>" + Math.round(pw * 100) + " %"));
            return;
        }
        if (seated) keys(t, m, cur);
        pw = m.pow[g.turn];
        String away = !near ? "<yellow>Geh an den Billardtisch – du bist dran " + clockCol + clock
                : !seated ? "<gray>Aufgestanden · <white>Klick auf den Tisch</white>: wieder hinsetzen · " + clockCol + clock : null;
        if (m.placing) {
            t.t.hideCue();
            cur.sendActionBar(Msg.parse(away != null ? away : "<white>Weiße in der Hand</white> <gray>· <white>WASD</white> verschieben"
                    + (g.phase == Pool8.Phase.BREAK ? " (hinter der Linie)" : "") + " · <white>Leertaste</white> legt sie hin · " + clockCol + clock));
        } else {
            t.t.cue(g, m.aim[0], m.aim[1], pw * 0.3);
            if (near) t.t.guide(plugin, cur, g, m.aim[0], m.aim[1]);
            else t.t.hideGuide();
            cur.sendActionBar(Msg.parse(away != null ? away : "<white>A/D</white> <gray>zielen · <white>W/S</white> <gray>Kraft " + bar(pw)
                    + " <white>" + Math.round(pw * 100) + " %</white> <gray>· <white>Leertaste</white> <gray>Stoß · " + clockCol + clock
                    + " <dark_gray>| <gray>" + groupText(m, g.turn)));
        }
        if (other != null && m.turnTicks % 20 == 1) {
            other.sendActionBar(Msg.parse("<gray>" + Msg.escape(m.name[g.turn]) + " ist dran · " + clockCol + clock
                    + " <dark_gray>| <gray>" + groupText(m, 1 - g.turn)));
        }
    }

    /** Zug der KI: kurz überlegen, Weiße legen, Queue ins Ziel drehen, ausholen, stoßen. */
    private void ai(Table t, Match m) {
        Pool8 g = m.g;
        m.turnTicks++;
        Player human = Bukkit.getPlayer(m.p[0]);
        if (human != null && m.turnTicks % 20 == 1) {
            human.sendActionBar(Msg.parse("<gray>" + AI + (m.plan == null ? " überlegt …" : " zielt …") + " <dark_gray>| <gray>" + groupText(m, 0)));
        }
        if (m.plan == null) {
            if (m.turnTicks == 1) t.t.hideCue();
            if (m.turnTicks < 30) return;
            m.plan = BilliardAi.plan(g, 1, rng, aiError());
            if (g.ballInHand && !Double.isNaN(m.plan.px()) && g.place(m.plan.px(), m.plan.py())) {
                t.t.balls(g);
                Location at = t.t.spot(m.plan.px(), m.plan.py());
                at.getWorld().playSound(at, Sound.BLOCK_CALCITE_PLACE, 0.6f, 1.6f);
            }
            m.placing = false;
            m.aiFrom = Math.atan2(m.aim[1], m.aim[0]);
            m.aiStart = m.turnTicks;
            return;
        }
        int k = m.turnTicks - m.aiStart;
        double to = Math.atan2(m.plan.dy(), m.plan.dx());
        if (k <= 24) {
            double d = Math.atan2(Math.sin(to - m.aiFrom), Math.cos(to - m.aiFrom)), f = k / 24.0;
            double a = m.aiFrom + d * f * f * (3 - 2 * f);
            m.aim = new double[]{Math.cos(a), Math.sin(a)};
            t.t.cue(g, m.aim[0], m.aim[1], 0);
        } else if (k <= 40) {
            m.aim = new double[]{Math.cos(to), Math.sin(to)};
            t.t.cue(g, m.aim[0], m.aim[1], (k - 24) / 16.0 * m.plan.power());
        } else {
            m.aim = new double[]{Math.cos(to), Math.sin(to)};
            double pw = m.plan.power();
            m.plan = null;
            shoot(t, m, pw);
        }
    }

    private static double clamp(double v, double lim) {
        return Math.max(-lim, Math.min(lim, v));
    }

    private static double horiz(Location a, Location b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    private static String bar(double p) {
        int n = (int) Math.round(p * 20);
        String col = p < 0.4 ? "<green>" : p < 0.75 ? "<yellow>" : "<red>";
        return col + "|".repeat(n) + "<dark_gray>" + "|".repeat(20 - n);
    }

    private static String groupText(Match m, int seat) {
        Pool8 g = m.g;
        Pool8.Group gr = g.group[seat];
        if (gr == Pool8.Group.NONE) return "Tisch offen";
        int left = g.left(seat);
        return "Du: " + (gr == Pool8.Group.SOLIDS ? "Volle" : "Halbe") + " · " + (left == 0 ? "jetzt die 8" : "noch " + left);
    }

    private void confirm(Player p, Table t, Match m) {
        if (!m.placing) return;
        Pool8.Ball c = m.g.cue();
        if (!m.g.canPlace(c.x, c.y)) {
            CasinoText.error(p, "Da kann die Weiße nicht liegen.");
            return;
        }
        m.placing = false;
        aimNearest(m);
        Location at = t.t.spot(c.x, c.y);
        at.getWorld().playSound(at, Sound.BLOCK_CALCITE_PLACE, 0.6f, 1.6f);
    }

    private void shoot(Table t, Match m, double power) {
        m.g.shoot(m.aim[0], m.aim[1], power);
        t.t.hideCue();
        Pool8.Ball c = m.g.cue();
        Location at = t.t.spot(c.x, c.y);
        float vol = (float) (0.5 + 0.5 * power);
        at.getWorld().playSound(at, Sound.BLOCK_BAMBOO_WOOD_HIT, vol, 1.7f);
        at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_HAT, vol * 0.6f, 1.9f);
    }

    private void sounds(Table t, List<double[]> clicks) {
        int n = 0;
        for (double[] c : clicks) {
            if (n++ >= 3) break;
            Location at = t.t.spot(c[0], c[1]);
            switch ((int) c[2]) {
                case 0 -> at.getWorld().playSound(at, Sound.BLOCK_CALCITE_HIT, 0.5f, 1.9f);
                case 1 -> {
                    at.getWorld().playSound(at, Sound.BLOCK_CALCITE_HIT, 0.9f, 1.5f);
                    at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.6f);
                }
                case 2 -> {
                    at.getWorld().playSound(at, Sound.BLOCK_WOOD_PLACE, 0.8f, 0.7f);
                    at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.4f, 1.2f);
                }
                default -> at.getWorld().playSound(at, Sound.BLOCK_WOOL_HIT, 0.7f, 0.8f);
            }
        }
    }

    /** Nach dem Stoß: Meldung, Wechsel, Sieg. */
    private void after(Table t, int shooter, Pool8.Shot s) {
        Match m = t.m;
        Pool8 g = m.g;
        String me = Msg.escape(m.name[shooter]), you = Msg.escape(m.name[1 - shooter]);
        if (g.phase == Pool8.Phase.OVER) {
            end(t, g.winner, me + " " + s.note());
            return;
        }
        StringBuilder line = new StringBuilder(CasinoText.PREFIX + "<white>" + me + "</white>");
        List<Integer> pot = new ArrayList<>(s.potted());
        pot.remove(Integer.valueOf(0));
        if (!pot.isEmpty()) {
            StringBuilder nums = new StringBuilder();
            for (int n : pot) nums.append(nums.length() == 0 ? "" : ", ").append(n);
            line.append(" <gray>versenkt <white>").append(nums).append("</white>.");
        } else {
            line.append(" <gray>").append(s.foul() ? "" : "versenkt nichts.");
        }
        if (s.note() != null) line.append(" <#7FE08A>").append(me).append(" ").append(s.note()).append(".</#7FE08A>");
        if (s.foul()) line.append(" <red>Foul: ").append(s.reason()).append("</red> – <white>").append(you).append("</white> <gray>legt die Weiße.");
        else if (s.keepTurn()) line.append(" <gray>Weiter geht's.");
        else line.append(" <white>").append(you).append("</white> <gray>ist dran.");
        for (Player q : players(m)) Msg.send(q, line.toString());
        if (s.foul()) {
            Location at = t.t.spot(0, 0);
            at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.7f);
        }
        m.turnTicks = 0;
        m.placing = g.ballInHand;
        m.stood = false;
        m.windup = -1;
        m.plan = null;
        if (!m.placing) aimNearest(m);
        refresh(t);
    }

    private void timeout(Table t, Match m) {
        Pool8 g = m.g;
        int seat = g.turn;
        if (++m.timeouts[seat] >= 2) {
            g.forfeit(seat);
            end(t, 1 - seat, Msg.escape(m.name[seat]) + " lässt zweimal die Zeit ablaufen");
            return;
        }
        g.timeout();
        t.t.hideCue();
        for (Player q : players(m)) {
            Msg.send(q, CasinoText.PREFIX + "<red>Zeit abgelaufen – Foul.</red> <white>" + Msg.escape(m.name[1 - seat])
                    + "</white> <gray>legt die Weiße. (Beim zweiten Mal ist die Partie verloren.)");
        }
        m.turnTicks = 0;
        m.placing = true;
        m.stood = false;
        m.windup = -1;
        refresh(t);
    }

    /** Partie vorbei: Topf an den Sieger, beide in die Statistik. */
    private void end(Table t, int winnerSeat, String why) {
        Match m = t.m;
        if (m == null || m.state == State.OVER) return;
        m.state = State.OVER;
        m.overTicks = 0;
        unseat(m);
        t.t.hideCue();
        // Solo: Sitz 1 ist die KI (kein Spieler, keine Chips)
        UUID w = m.p[winnerSeat], l = m.p[1 - winnerSeat];
        long prize = m.stake <= 0 ? 0 : m.solo ? soloPrize(m.stake) : prize(m.stake);
        escrow.remove(m.p[0]);
        if (m.p[1] != null) escrow.remove(m.p[1]);
        save();
        if (w != null && prize > 0) plugin.casino().giveChips(w, prize);
        if (plugin.casinoLog() != null && m.stake > 0) {
            if (w != null) plugin.casinoLog().record(GAME, w, m.stake, prize);
            if (l != null) plugin.casinoLog().record(GAME, l, m.stake, 0);
        }
        String wn = Msg.escape(m.name[winnerSeat]), ln = Msg.escape(m.name[1 - winnerSeat]);
        String gain = m.stake <= 0 ? "<gray>Übungspartie" : w == null ? "<gray>Einsatz geht ans Haus" : "<gold>+" + CasinoText.chips(prize - m.stake) + "</gold>";
        String msg = CasinoText.PREFIX + "<#7FE08A><b>" + wn + "</b></#7FE08A> <gray>gewinnt Billard gegen <white>" + ln + "</white> ("
                + why + ") · " + gain;
        Location at = t.t.spot(0, 0);
        if (m.solo) {
            for (Player o : players(m)) Msg.send(o, msg);
        } else {
            for (Player o : at.getWorld().getPlayers()) if (o.getLocation().distanceSquared(at) < 900) Msg.send(o, msg);
        }
        Player wp = w == null ? null : Bukkit.getPlayer(w), lp = l == null ? null : Bukkit.getPlayer(l);
        if (wp != null && prize > 0) {
            wp.playSound(wp.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
            if (m.stake >= 10_000) CasinoFx.show(plugin, w, at, CasinoFx.Result.BIG_WIN, prize - m.stake);
        } else if (wp != null) {
            wp.playSound(wp.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
        }
        if (lp != null) lp.playSound(lp.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
        de.kuby.kubyplugins.util.Fx.particle(plugin, at.clone().add(0, 0.4, 0), Particle.FIREWORK, 40, 0.8, 0.3, 0.5, 0.05);
        refresh(t);
    }

    // =================================================================================================================
    // Anzeige
    // =================================================================================================================

    private void refresh(Table t) {
        if (!t.t.ready()) return;
        Match m = t.m;
        String text;
        if (m == null) {
            text = "<#7FE08A><b>BILLARD</b></#7FE08A>\n<gray>8-Ball · 1 gegen 1 oder solo gegen " + AI + "\n<white>Klick auf den Tisch</white> <gray>zum Spielen";
        } else if (m.state == State.WAIT) {
            text = "<#7FE08A><b>BILLARD</b></#7FE08A>\n<white>" + Msg.escape(m.name[0]) + "</white> <gray>sucht einen Gegner\n<gray>Einsatz <yellow>"
                    + CasinoText.chips(m.stake) + "</yellow> · <white>Klick zum Annehmen";
        } else {
            Pool8 g = m.g;
            String a = side(m, 0), b = side(m, 1);
            text = "<#7FE08A><b>BILLARD</b></#7FE08A> " + (m.stake <= 0 ? "<gray>Übung" : "<gray>um <yellow>" + CasinoText.chips(m.stake) + "</yellow>")
                    + "\n" + a + " <dark_gray>gegen</dark_gray> " + b
                    + (m.state == State.OVER ? "\n<gold>" + Msg.escape(m.name[Math.max(0, g.winner)]) + " gewinnt!"
                    : "\n<gray>Am Zug: <white>" + Msg.escape(m.name[g.turn]));
        }
        t.t.holo(Msg.parse(text));
    }

    private static String side(Match m, int seat) {
        Pool8.Group gr = m.g.group[seat];
        String tag = gr == Pool8.Group.NONE ? "" : " <dark_gray>(" + (gr == Pool8.Group.SOLIDS ? "Volle " : "Halbe ") + m.g.left(seat) + ")</dark_gray>";
        return "<white>" + Msg.escape(m.name[seat]) + "</white>" + tag;
    }

    // =================================================================================================================
    // Klicks und Dialog
    // =================================================================================================================

    private void handle(Player p, String id) {
        Table t = load(id);
        if (t == null) return;
        Match m = t.m;
        if (m != null && m.state == State.PLAY && m.seat(p.getUniqueId()) == m.g.turn) {
            // Schütze klickt: aufgestanden -> wieder hinsetzen, Weiße in der Hand -> hinlegen, sonst nur der Hinweis
            if (!seated(m, p)) {
                m.stood = false;
                if (!p.isInsideVehicle()) sit(t, m, p);
            } else if (m.placing) {
                confirm(p, t, m);
            } else {
                p.sendActionBar(Msg.parse("<white>A/D</white> <gray>zielen · <white>W/S</white> <gray>Kraft · <white>Leertaste</white> <gray>stößt · Aufgeben: /casino billard aufgeben"));
            }
            return;
        }
        String blocked = plugin.casino().checkMode(p);
        if (blocked != null) {
            CasinoText.error(p, blocked);
            return;
        }
        openDialog(p, t);
    }

    private void openDialog(Player p, Table t) {
        Match m = t.m;
        UUID me = p.getUniqueId();
        int mode;
        String status;
        if (m == null) {
            mode = 0;
            status = "8-Ball · 1 gegen 1 oder solo gegen die KI";
        } else if (m.state == State.WAIT) {
            mode = m.seat(me) == 0 ? 2 : 1;
            status = mode == 2 ? "Du wartest auf einen Gegner" : Msg.escape(m.name[0]) + " sucht einen Gegner";
        } else {
            mode = m.seat(me) >= 0 && m.state == State.PLAY ? 4 : 3;
            status = m.state == State.OVER ? "Partie vorbei" : "Am Zug: " + m.name[m.g.turn];
        }
        String[] names = m == null ? new String[2] : m.name.clone();
        String[] groups = new String[2];
        int[] left = new int[2];
        int turn = -1;
        if (m != null && m.g != null) {
            for (int i = 0; i < 2; i++) {
                Pool8.Group gr = m.g.group[i];
                groups[i] = gr == Pool8.Group.NONE ? "Tisch offen" : gr == Pool8.Group.SOLIDS ? "Volle (1–7)" : "Halbe (9–15)";
                left[i] = m.g.left(i);
            }
            turn = m.state == State.PLAY ? m.g.turn : -1;
        }
        long stake = m == null ? 0 : m.stake;
        boolean solo = m != null && m.solo;
        CasinoScreens.BillardView view = new CasinoScreens.BillardView(plugin.casino().chips(me), status, mode, STAKES, stake,
                stake > 0 ? (solo ? soloPrize(stake) : prize(stake)) : 0, Math.round(rake() * 100), names, groups, left, turn,
                solo, soloQuote(), AI);
        String id = t.t.id();
        UiDialog.show(p, CasinoScreens.billard(view, new CasinoScreens.BillardActions() {
            public Consumer<Player> stake(int i) {
                return pl -> done(pl, challenge(pl, id, STAKES[i]));
            }

            public Consumer<Player> accept() {
                return pl -> done(pl, BilliardService.this.accept(pl, id));
            }

            public Consumer<Player> withdraw() {
                return pl -> done(pl, BilliardService.this.withdraw(pl, id));
            }

            public Consumer<Player> resign() {
                return pl -> done(pl, BilliardService.this.resign(pl, id));
            }

            public Consumer<Player> solo(int i) {
                return pl -> done(pl, BilliardService.this.solo(pl, id, i < 0 ? 0 : STAKES[i]));
            }
        }));
    }

    private static void done(Player p, String err) {
        UiDialog.close(p);
        if (err != null && !err.isEmpty()) CasinoText.error(p, err);
    }

    private String clickId(Entity e) {
        return e.getPersistentDataContainer().get(click, PersistentDataType.STRING);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEntityEvent e) {
        String id = clickId(e.getRightClicked());
        if (id == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        handle(e.getPlayer(), id);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAttack(PrePlayerAttackEntityEvent e) {
        String id = clickId(e.getAttacked());
        if (id == null) return;
        e.setCancelled(true);
        handle(e.getPlayer(), id);
    }

    /** Rechtsklick in die Luft oder auf einen Block: Weiße hinlegen, wenn man sie gerade setzt. */
    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        Table t = matchOf(e.getPlayer().getUniqueId());
        if (t == null || t.m.state != State.PLAY || !t.m.placing || t.m.seat(e.getPlayer().getUniqueId()) != t.m.g.turn) return;
        if (horiz(e.getPlayer().getLocation(), t.t.center()) > NEAR) return;
        e.setCancelled(true);
        confirm(e.getPlayer(), t, t.m);
    }

    /** Tasten des sitzenden Schützen (A/D, W/S, Leertaste); Shift steigt ab, das regelt {@link #onDismount}. */
    @EventHandler
    public void onInput(PlayerInputEvent e) {
        Player p = e.getPlayer();
        if (!p.isInsideVehicle()) return;
        Table t = matchOf(p.getUniqueId());
        if (t == null || t.m.state != State.PLAY || t.m.seat(p.getUniqueId()) != t.m.g.turn || !seated(t.m, p)) return;
        press(t, t.m, p, e.getInput());
    }

    /** Shift (oder Tod, Teleport): aufstehen, der Zug bleibt offen. */
    @EventHandler
    public void onDismount(EntityDismountEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Table t = matchOf(p.getUniqueId());
        if (t == null || t.m.seat == null || t.m.unseating || !e.getDismounted().equals(t.m.seat)) return;
        Match m = t.m;
        ArmorStand a = m.seat;
        m.seat = null;
        m.stood = true;
        m.windup = -1;
        Bukkit.getScheduler().runTask(plugin, a::remove);
        if (m.state == State.PLAY) {
            p.sendActionBar(Msg.parse("<gray>Aufgestanden – dein Zug bleibt offen. <white>Klick auf den Tisch</white>: wieder hinsetzen"));
        }
    }

    // =================================================================================================================
    // Sitz und Tasten (08.12.)
    // =================================================================================================================

    private static boolean seated(Match m, Player p) {
        return m.seat != null && m.seat.isValid() && m.seat.getPassengers().contains(p);
    }

    /**
     * Schützen an den Tisch setzen: unsichtbarer Sitz dort, wo er steht (aus dem Tisch heraus, höchstens 0,8 m vom
     * Rahmen). WASD bewegt ihn dann nicht mehr, die Kamera bleibt frei.
     */
    private boolean sit(Table t, Match m, Player p) {
        if (m.seat != null) unseat(m);
        Location pl = p.getLocation();
        if (!pl.getWorld().equals(t.t.center().getWorld())) return false;
        double[] lp = t.t.local(pl.getX(), pl.getZ());
        double fx = BilliardTable.OUT_L / 2 + 0.8, fy = BilliardTable.OUT_W / 2 + 0.8;
        double x = Math.max(-fx, Math.min(fx, lp[0])), y = Math.max(-fy, Math.min(fy, lp[1]));
        double hx = BilliardTable.OUT_L / 2 + 0.35, hy = BilliardTable.OUT_W / 2 + 0.35;
        if (Math.abs(x) < hx && Math.abs(y) < hy) {
            if (hx - Math.abs(x) < hy - Math.abs(y)) x = Math.copySign(hx, x == 0 ? 1 : x);
            else y = Math.copySign(hy, y == 0 ? 1 : y);
        }
        Location at = t.t.at(x, y, SEAT_H);
        Pool8.Ball c = m.g.cue();
        Location ball = t.t.spot(c.x, c.y);
        at.setYaw((float) Math.toDegrees(Math.atan2(-(ball.getX() - at.getX()), ball.getZ() - at.getZ())));
        at.setPitch(0);
        ArmorStand a = at.getWorld().spawn(at, ArmorStand.class, s -> {
            s.setMarker(true);
            s.setInvisible(true);
            s.setGravity(false);
            s.setInvulnerable(true);
            s.setSilent(true);
            s.setPersistent(false);
        });
        if (!a.addPassenger(p)) {
            a.remove();
            return false;
        }
        m.seat = a;
        m.stood = false;
        java.util.Arrays.fill(m.down, false);
        m.jump = false;
        return true;
    }

    private static void unseat(Match m) {
        if (m.seat == null) return;
        ArmorStand a = m.seat;
        m.unseating = true;
        try {
            a.eject();
        } finally {
            m.unseating = false;
        }
        a.remove();
        m.seat = null;
        m.windup = -1;
    }

    private static boolean[] held(Input in) {
        return new boolean[]{in.isLeft(), in.isRight(), in.isForward(), in.isBackward()};
    }

    /** Druckkanten: Tippen wirkt sofort einmal, Leertaste stößt (oder legt die Weiße hin). */
    private void press(Table t, Match m, Player p, Input in) {
        boolean[] h = held(in);
        for (int k = 0; k < 4; k++) {
            if (h[k] && !m.down[k]) {
                m.hold[k] = 0;
                if (k < 2) m.turnSign = leftSign(t, m, p);
                key(t, m, p, k, 0);
            }
            m.down[k] = h[k];
        }
        if (in.isJump() && !m.jump && !m.g.shooting() && m.windup < 0) {
            if (m.placing) confirm(p, t, m);
            else m.windup = 0;
        }
        m.jump = in.isJump();
    }

    /** Je Tick: gehaltene Tasten wiederholen (nach {@link #REPEAT} Ticks, immer schneller); verpasste Kanten nachholen. */
    private void keys(Table t, Match m, Player p) {
        Input in = p.getCurrentInput();
        press(t, m, p, in);
        boolean[] h = held(in);
        for (int k = 0; k < 4; k++) if (h[k] && ++m.hold[k] > REPEAT) key(t, m, p, k, m.hold[k]);
    }

    /** Blickrichtung des Spielers auf dem Tisch (waagerecht, Länge 1). */
    private static double[] view(Table t, Player p) {
        double yaw = Math.toRadians(p.getLocation().getYaw());
        double[] v = t.t.localDir(-Math.sin(yaw), Math.cos(yaw));
        double n = Math.max(1e-9, Math.hypot(v[0], v[1]));
        return new double[]{v[0] / n, v[1] / n};
    }

    /**
     * Drehsinn für A: der Queue soll auf dem Bildschirm nach links wandern. Schaut man in Stoßrichtung, ist das gegen den
     * Uhrzeigersinn von oben gesehen kleinerer Winkel, schaut man von vorn auf den Queue, umgekehrt.
     */
    private static int leftSign(Table t, Match m, Player p) {
        return leftSign(m.aim, view(t, p));
    }

    static int leftSign(double[] aim, double[] view) {
        return aim[0] * view[0] + aim[1] * view[1] >= 0 ? -1 : 1;
    }

    /** Eine Taste wirkt: k = 0 A, 1 D, 2 W, 3 S; hold = 0 beim Tippen, sonst Ticks gehalten. */
    private void key(Table t, Match m, Player p, int k, int hold) {
        Pool8 g = m.g;
        if (g.shooting() || m.windup >= 0) return;
        int over = hold - REPEAT;
        if (m.placing) {
            // Weiße schieben: W weg vom Spieler, S zu ihm, A/D seitlich (wie man auf den Tisch schaut)
            double[] v = view(t, p);
            double step = hold == 0 ? 0.004 : Math.min(0.001 + 0.0002 * over * over, 0.03);
            double dx = k == 0 ? v[1] : k == 1 ? -v[1] : k == 2 ? v[0] : -v[0];
            double dy = k == 0 ? -v[0] : k == 1 ? v[0] : k == 2 ? v[1] : -v[1];
            Pool8.Ball c = g.cue();
            double x = clamp(c.x + dx * step, Pool8.L / 2 - Pool8.R - 0.001), y = clamp(c.y + dy * step, Pool8.W / 2 - Pool8.R - 0.001);
            if (g.phase == Pool8.Phase.BREAK) x = Math.min(x, Pool8.HEAD_X);
            if (g.place(x, y)) t.t.balls(g);
            return;
        }
        if (k < 2) {
            double deg = turnStep(hold);
            double a = Math.atan2(m.aim[1], m.aim[0]) + Math.toRadians(deg) * (k == 0 ? m.turnSign : -m.turnSign);
            m.aim = new double[]{Math.cos(a), Math.sin(a)};
            return;
        }
        if (hold != 0 && over % 2 != 0) return;
        double old = m.pow[g.turn];
        double np = Math.max(0.05, Math.min(1, Math.round((old + (k == 2 ? 0.05 : -0.05)) * 20) / 20.0));
        if (np != old) {
            m.pow[g.turn] = np;
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.3f, (float) (0.7 + np));
        }
    }

    /**
     * Drehung je Tastendruck bzw. Tick (Besitzer 08.12.: „noch kleinere Bewegungen, wenn man einzeln drückt; hält man
     * gedrückt, beschleunigt es sich in einer Aufwärtskurve“): Tippen 0,1°. Gehalten nach {@link #REPEAT} Ticks
     * quadratisch steigend, erst fein (0,05° je Tick), nach 1 s knapp 1°, ab knapp 1,7 s höchstens 3° je Tick.
     */
    static double turnStep(int hold) {
        if (hold == 0) return 0.1;
        int over = Math.max(1, hold - REPEAT);
        return Math.min(0.05 + 0.004 * over * over, 3.0);
    }

    /** Zum Zugbeginn zeigt der Queue auf die nächste erlaubte Kugel. */
    private static void aimNearest(Match m) {
        Pool8 g = m.g;
        Pool8.Ball c = g.cue();
        double best = Double.MAX_VALUE;
        for (int n : BilliardAi.targets(g, g.turn)) {
            Pool8.Ball b = g.balls[n];
            double d = Math.hypot(b.x - c.x, b.y - c.y);
            if (d > 1e-6 && d < best) {
                best = d;
                m.aim = new double[]{(b.x - c.x) / d, (b.y - c.y) / d};
            }
        }
    }

    /** Weiße in der Hand, aber noch in der Tasche: auf einen freien Platz legen (beim Anstoß hinter der Linie). */
    private static void handStart(Pool8 g) {
        for (double x : new double[]{Pool8.HEAD_X, Pool8.HEAD_X - 0.25, -1.3, -0.3, 0.3, 1.0}) {
            for (double y : new double[]{0, 0.15, -0.15, 0.3, -0.3, 0.45, -0.45, 0.6, -0.6}) {
                if (g.place(x, y)) return;
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Table t = matchOf(id);
        if (t == null) return;
        if (t.m.state == State.WAIT) {
            refund(id);
            t.m = null;
            refresh(t);
        } else {
            int seat = t.m.seat(id);
            t.m.g.forfeit(seat);
            end(t, 1 - seat, Msg.escape(e.getPlayer().getName()) + " hat das Spiel verlassen");
        }
    }

    // =================================================================================================================
    // Admin, Befehl, Tests
    // =================================================================================================================

    @Override
    public List<Piece> pieces() {
        List<Piece> out = new ArrayList<>();
        int i = 1;
        for (String id : raw.keySet()) {
            Table t = load(id);
            if (t == null) continue;
            boolean busy = t.m != null;
            out.add(new Piece(id, "Billardtisch " + i++, t.t.center(), t.t.yaw(), Double.NaN,
                    t.m == null ? "frei" : t.m.state == State.WAIT ? "wartet auf Gegner" : "Partie läuft", busy));
        }
        return out;
    }

    private String rebuild(String id, String line) {
        Table t = load(id);
        if (t == null) return "Tisch nicht gefunden.";
        if (t.m != null) return "Am Tisch wird gespielt – später noch einmal.";
        t.t.removeAll();
        tables.remove(id);
        raw.put(id, line);
        save();
        Table n = load(id);
        if (n == null) return "Tisch ließ sich nicht neu laden.";
        build(n);
        return null;
    }

    @Override
    public String move(String id, double dx, double dy, double dz, float dyaw) {
        if (!raw.containsKey(id)) return "Tisch nicht gefunden.";
        return rebuild(id, Placeable.shift(raw.get(id), dx, dy, dz, dyaw));
    }

    @Override
    public String remove(String id) {
        Table t = load(id);
        if (t == null) return "Tisch nicht gefunden.";
        if (t.m != null && t.m.state != State.OVER) cancel(t, "Der Billardtisch wurde abgebaut – Einsätze zurück.");
        t.t.removeAll();
        tables.remove(id);
        raw.remove(id);
        save();
        return null;
    }

    /** Tisch aufstellen: Bodenmitte, Längsachse quer zur Blickrichtung. */
    public String place(String id, Location floorCenter, float yaw) {
        raw.put(id, floorCenter.getWorld().getName() + ";" + floorCenter.getX() + ";" + floorCenter.getY() + ";" + floorCenter.getZ() + ";" + yaw);
        save();
        Table old = tables.remove(id);
        if (old != null) old.t.removeAll();
        Table t = load(id);
        if (t == null) return "Tisch ließ sich nicht laden.";
        build(t);
        start();
        return null;
    }

    /** Testtisch (Kamera): aufbauen, Kugeln im Dreieck, Queue zielt auf die Spitze. */
    public void testTable(String id, Location floorCenter, float yaw) {
        place(id, floorCenter, yaw);
        Table t = load(id);
        if (t == null) return;
        Pool8 g = new Pool8(new java.util.Random(5));
        g.place(Pool8.HEAD_X, 0.02);
        // drei Kugeln aus der hinteren Reihe liegen schon in der Ablage an der Kopfseite (Kamera billard_ende)
        List<Pool8.Ball> back = new ArrayList<>(java.util.Arrays.asList(g.balls).subList(1, 16));
        back.sort((u, v) -> Double.compare(v.x, u.x));
        for (int i = 0; i < 3; i++) {
            back.get(i).in = true;
            back.get(i).pocket = 0;
        }
        t.t.balls(g);
        t.t.cue(g, 1, -0.01, 0.4);
    }

    /**
     * Für den Selbsttest (WASD, 08.12.): A dreht den Queue aus Sicht des Spielers nach links (von hinten und von vorn
     * geschaut), der Queue zeigt zum Zugbeginn auf die nächste erlaubte Kugel, eine Weiße in der Tasche wird gültig
     * hingelegt. Rückgabe: Fehler oder null.
     */
    public static String controlsTest() {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8, la = a + 0.3 * Math.sin(i);
            double[] aim = {Math.cos(a), Math.sin(a)};
            for (double[] v : new double[][]{{Math.cos(la), Math.sin(la)}, {-Math.cos(la), -Math.sin(la)}}) {
                double b = a + Math.toRadians(5) * leftSign(aim, v);
                // Spitze des Queues (Zielpunkt vor der Weißen) muss auf dem Bildschirm nach links wandern: links = (v.y, -v.x)
                double moved = (Math.cos(b) - aim[0]) * v[1] + (Math.sin(b) - aim[1]) * -v[0];
                if (moved <= 0) return "A dreht nach rechts (Ziel " + Math.round(Math.toDegrees(a)) + "°, Blick " + Math.round(Math.toDegrees(Math.atan2(v[1], v[0]))) + "°)";
            }
        }
        // Tippen fein, Halten steigt immer steiler an (konvex) bis zur Obergrenze
        if (turnStep(0) > 0.15) return "Tippen dreht zu grob (" + turnStep(0) + "°)";
        double prevStep = 0, prevGain = 0;
        for (int h = REPEAT + 1; turnStep(h) < 3.0; h++) {
            double st = turnStep(h), gain = st - prevStep;
            if (st <= prevStep || h > REPEAT + 1 && gain < prevGain - 1e-9) return "Halten beschleunigt nicht aufwärts gekrümmt (Tick " + h + ")";
            if (h > 200) return "Halten erreicht nie die Höchstgeschwindigkeit";
            prevGain = h == REPEAT + 1 ? 0 : gain;
            prevStep = st;
        }
        Match m = new Match(null, 0);
        m.g = new Pool8(new java.util.Random(5));
        m.g.place(Pool8.HEAD_X, 0.1);
        aimNearest(m);
        Pool8.Ball c = m.g.cue();
        double best = Double.MAX_VALUE;
        int want = -1;
        for (int n : BilliardAi.targets(m.g, m.g.turn)) {
            double d = Math.hypot(m.g.balls[n].x - c.x, m.g.balls[n].y - c.y);
            if (d < best) {
                best = d;
                want = n;
            }
        }
        Pool8.Ball w = m.g.balls[want];
        double dot = (m.aim[0] * (w.x - c.x) + m.aim[1] * (w.y - c.y)) / best;
        if (Math.abs(Math.hypot(m.aim[0], m.aim[1]) - 1) > 1e-9 || dot < 0.9999) return "Queue zeigt zum Zugbeginn nicht auf die nächste Kugel " + want;
        c.in = true;
        c.x = Pool8.POCKETS[0][0];
        c.y = Pool8.POCKETS[0][1];
        handStart(m.g);
        if (c.in || !m.g.canPlace(c.x, c.y)) return "Weiße aus der Tasche wird nicht gültig hingelegt";
        return null;
    }

    /** Für den Selbsttest: ein KI-Stoß für den Sitz am Zug (Weiße legen, stoßen). Rückgabe: Fehler oder null. */
    public static String aiShot(Pool8 g, java.util.Random r, double err) {
        BilliardAi.Plan p = BilliardAi.plan(g, g.turn, r, err);
        if (g.ballInHand) {
            if (!Double.isNaN(p.px()) && !g.place(p.px(), p.py())) return "Platz für die Weiße ungültig (" + p.px() + ", " + p.py() + ")";
        }
        if (!Double.isFinite(p.dx()) || !Double.isFinite(p.dy()) || !Double.isFinite(p.power())) return "Plan ungültig " + p;
        g.shoot(p.dx(), p.dy(), p.power());
        return null;
    }

    public Location tableCenter(String id) {
        Table t = load(id);
        return t == null ? null : t.t.center();
    }

    public int partsOf(String id) {
        Table t = load(id);
        return t == null ? 0 : t.t.parts().size();
    }

    /** Laufende Partien (Status). */
    public int running() {
        int n = 0;
        for (Table t : tables.values()) if (t.m != null && t.m.state == State.PLAY) n++;
        return n;
    }

    private Table nearest(Player p, double range) {
        Table best = null;
        double bd = range * range;
        for (String id : raw.keySet()) {
            Table t = load(id);
            if (t == null || !t.t.center().getWorld().equals(p.getWorld())) continue;
            double d = t.t.center().distanceSquared(p.getLocation());
            if (d < bd) {
                bd = d;
                best = t;
            }
        }
        return best;
    }

    /** /casino billard [tisch | entfernen | aufgeben | liste] */
    public void command(Player p, String[] args) {
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (sub.equals("aufgeben")) {
            Table t = matchOf(p.getUniqueId());
            if (t == null) {
                CasinoText.error(p, "Du spielst gerade kein Billard.");
                return;
            }
            String err = t.m.state == State.WAIT ? withdraw(p, t.t.id()) : resign(p, t.t.id());
            if (err != null) CasinoText.error(p, err);
            return;
        }
        if (!p.hasPermission("kuby.admin") || sub.isEmpty()) {
            Table t = nearest(p, 10);
            if (t == null) {
                Msg.send(p, CasinoText.PREFIX + "<gray>Billard findest du im Casino: Klick auf einen freien Tisch, Einsatz wählen und auf einen"
                        + " Gegner warten, oder solo gegen " + AI + " spielen. Aufgeben: <white>/casino billard aufgeben");
                return;
            }
            String blocked = plugin.casino().checkMode(p);
            if (blocked != null) {
                CasinoText.error(p, blocked);
                return;
            }
            openDialog(p, t);
            return;
        }
        switch (sub) {
            case "tisch" -> {
                Location l = p.getLocation();
                // Tisch mittig auf den Block, Längsachse quer zur Blickrichtung (auf 90° gerastet)
                float yaw = Math.round(l.getYaw() / 90f) * 90f;
                Location c = new Location(p.getWorld(), l.getBlockX() + 0.5, l.getBlockY(), l.getBlockZ() + 0.5);
                double r = Math.toRadians(yaw);
                c.add(-Math.sin(r) * 1.6, 0, Math.cos(r) * 1.6);
                String id = "b" + System.currentTimeMillis() % 100000;
                String err = place(id, c, Placeable.norm(yaw));
                if (err != null) {
                    Msg.send(p, "<red>" + err);
                    return;
                }
                Msg.send(p, "<green>Billardtisch aufgebaut (" + String.format(Locale.GERMAN, "%.1f x %.1f", BilliardTable.OUT_L, BilliardTable.OUT_W)
                        + " Blöcke, vor dir, Längsseite zu dir). Er hat keine Kollision: bei Bedarf Barrieren darunter setzen."
                        + " Verschieben/Drehen: Casino-Admin. Entfernen: /casino billard entfernen");
            }
            case "entfernen" -> {
                Table t = nearest(p, 6);
                if (t == null) {
                    Msg.send(p, "<red>Kein Billardtisch im Umkreis von 6 Blöcken.");
                    return;
                }
                remove(t.t.id());
                Msg.send(p, "<green>Billardtisch entfernt.");
            }
            default -> Msg.send(p, "<gray>" + raw.size() + " Billardtische, " + running() + " Partien. Aufbauen: vor die Stelle stellen und"
                    + " <white>/casino billard tisch</white> (Tisch erscheint 1,6 Blöcke vor dir, gut 4 x 2,5 Blöcke)."
                    + " Weiter: entfernen, aufgeben. Einstellungen: casino.billard.rake, casino.billard.zug-sekunden,"
                    + " casino.billard.solo-quote, casino.billard.ki-streuung.");
        }
    }
}
