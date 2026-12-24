package de.kuby.kubyplugins.hardcore;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.hardcore.HardcoreRules.Cfg;
import de.kuby.kubyplugins.hardcore.HardcoreRules.Death;
import de.kuby.kubyplugins.hardcore.HardcoreRules.Payout;
import de.kuby.kubyplugins.hardcore.HardcoreRules.State;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Hardcore SMP (Luca, 24.12.2026): Leben je Woche, Sperre nach jedem Tod, Belohnung für Wochen ohne Tod. Die Regeln stehen
 * in {@link HardcoreRules}; hier liegen der Stand je Spieler (hardcore.yml, übersteht Neustart und Ausloggen), der Zutritt
 * zum Modus und die Auszahlung. Die Sperre gilt nur für diesen Modus: wer stirbt, kommt in die Lobby.
 */
public final class HardcoreService {

    /** Kopf der Meldungen. */
    public static final String TAG = "<#FF5A4A><b>HARDCORE</b> <dark_gray>▶ ";

    /** Anzeige für Menüs und Scoreboard (nur lesen, zahlt nichts aus). */
    public record View(int lives, int maxLives, long banLeft, int streak, int best, int minutes, int minMinutes, boolean onTrack,
                       int nextMultiplier, long nextCoins, long nextXp, long weekLeft, int weeksSurvived, int deathsTotal) {
        public boolean banned() {
            return banLeft > 0;
        }
    }

    /** Wohin Belohnungen gehen. Im Spiel aufs Hardcore-Konto; der SELFTEST schreibt nur mit, was ausgezahlt würde. */
    interface Sink {
        void coins(UUID id, long amount);

        void xp(UUID id, long amount);

        void jewels(UUID id, long amount);

        void command(UUID id, String command);
    }

    private final KubyPlugins plugin;
    private final File file;
    private Sink sink;
    private final Map<UUID, State> states = new HashMap<>();
    /** Meldungen für Spieler, die bei der Auszahlung nicht da waren. */
    private final Map<UUID, List<String>> inbox = new HashMap<>();
    private boolean dirty;
    private long week;

    public HardcoreService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "hardcore.yml");
        load();
        sink = new Sink() {
            @Override public void coins(UUID id, long amount) { plugin.modes().depositIn(id, ModeService.HARDCORE, amount); }
            @Override public void xp(UUID id, long amount) { plugin.modes().xpIn(id, ModeService.HARDCORE, amount); }
            @Override public void jewels(UUID id, long amount) { plugin.jewels().add(id, amount); }
            @Override public void command(UUID id, String command) { console(command, id); }
        };
        week = HardcoreRules.weekStart(System.currentTimeMillis());
        plugin.modes().registerGate(ModeService.HARDCORE, this::gate);
        plugin.registerSaver(this::save);
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 20L * 30, 20L * 30);
    }

    // ---------- Einstellungen ----------

    public boolean enabled() {
        return plugin.getConfig().getBoolean("hardcore.aktiv", true);
    }

    private Cfg cached;
    private long cachedAt;

    /** Einstellungen aus der config.yml (2 Sekunden gemerkt: Scoreboard und Menüs fragen oft). */
    public synchronized Cfg cfg() {
        long now = System.currentTimeMillis();
        if (cached == null || now - cachedAt > 2000) {
            cached = readCfg();
            cachedAt = now;
        }
        return cached;
    }

    private Cfg readCfg() {
        var c = plugin.getConfig();
        Map<Integer, List<String>> ms = new TreeMap<>();
        for (String raw : c.getStringList("hardcore.belohnung.meilensteine")) {
            String[] parts = raw.split(";");
            List<String> prizes = new ArrayList<>();
            for (int i = 1; i < parts.length; i++) if (!parts[i].isBlank()) prizes.add(parts[i].trim());
            try {
                int n = Integer.parseInt(parts[0].trim());
                if (n > 0 && !prizes.isEmpty()) ms.put(n, prizes);
            } catch (NumberFormatException ignored) {
                plugin.getLogger().warning("hardcore.belohnung.meilensteine: \"" + raw + "\" beginnt nicht mit einer Zahl.");
            }
        }
        return new Cfg(Math.max(1, c.getInt("hardcore.leben", 3)), Math.max(0, c.getLong("hardcore.sperre-minuten", 60)) * 60_000L,
                Math.max(1, c.getInt("hardcore.belohnung.mindest-minuten", 120)), Math.max(0, c.getLong("hardcore.belohnung.coins", 2500)),
                Math.max(0, c.getLong("hardcore.belohnung.xp", 500)), Math.max(0, c.getInt("hardcore.belohnung.multiplikator-max", 0)),
                c.getBoolean("hardcore.belohnung.pause-behaelt-streak", true), ms);
    }

    // ---------- Stand ----------

    /** Stand ohne Auszahlung, auf die laufende Woche gerechnet (auch für Spieler, die noch nie im Modus waren). */
    public synchronized View view(UUID id) {
        return view(id, System.currentTimeMillis());
    }

    synchronized View view(UUID id, long now) {
        Cfg c = cfg();
        State s = states.containsKey(id) ? states.get(id).copy() : new State();
        HardcoreRules.roll(s, now, c);
        int next = c.multiplier(s.streak + 1);
        return new View(HardcoreRules.lives(s, c), c.lives(), HardcoreRules.banLeft(s, now), s.streak, s.best, s.minutes, c.minMinutes(),
                HardcoreRules.onTrack(s, c), next, c.coins() * next, c.xp() * next, HardcoreRules.nextWeek(s.week) - now, s.weeksSurvived,
                s.deathsTotal);
    }

    public synchronized boolean known(UUID id) {
        return states.containsKey(id);
    }

    /** Stand zum Ändern: zieht die Woche nach und zahlt dabei fällige Belohnungen aus. Nur im Server-Thread. */
    private State own(UUID id, long now) {
        State s = states.computeIfAbsent(id, k -> new State());
        settle(id, s, now);
        return s;
    }

    private void settle(UUID id, State s, long now) {
        long before = s.week;
        List<Payout> pays = HardcoreRules.roll(s, now, cfg());
        if (s.week != before) dirty = true;
        for (Payout p : pays) pay(id, p);
    }

    // ---------- Zutritt ----------

    /** Meldung, wenn der Spieler gerade nicht in den Modus darf, sonst null. */
    public synchronized String gate(Player p) {
        if (!enabled()) return p.hasPermission("kuby.admin") ? null : "Hardcore SMP ist gerade geschlossen.";
        State s = states.get(p.getUniqueId());
        if (s == null) return null;
        long now = System.currentTimeMillis();
        settle(p.getUniqueId(), s, now);
        return closedText(s, now);
    }

    private String closedText(State s, long now) {
        if (!HardcoreRules.banned(s, now)) return null;
        Cfg c = cfg();
        String left = HardcoreRules.span(HardcoreRules.banLeft(s, now));
        int lives = HardcoreRules.lives(s, c);
        if (lives <= 0) return "Hardcore SMP: Alle Leben sind weg. Du bist noch " + left + " gesperrt, dann hast du wieder " + c.lives() + " Leben.";
        return "Hardcore SMP: Du bist noch " + left + " gesperrt. Leben: " + lives + " von " + c.lives() + ".";
    }

    public synchronized boolean banned(UUID id) {
        State s = states.get(id);
        return s != null && HardcoreRules.banned(s, System.currentTimeMillis());
    }

    // ---------- Tod ----------

    /** Tod im Modus: Leben weg, Sperre, Streak auf 0. Der Aufrufer bringt den Spieler in die Lobby. */
    public synchronized Death die(UUID id) {
        return die(id, System.currentTimeMillis());
    }

    synchronized Death die(UUID id, long now) {
        State s = own(id, now);
        Death d = HardcoreRules.die(s, now, cfg());
        dirty = true;
        plugin.modes().forgetLocation(id, ModeService.HARDCORE);
        save();
        return d;
    }

    /** Text nach einem Tod (für den Spieler). */
    public String deathText(Death d) {
        Cfg c = cfg();
        String left = HardcoreRules.span(d.bannedUntil() - System.currentTimeMillis());
        String streak = d.lostStreak() > 0 ? " <gray>Deine Streak von <white>" + d.lostStreak() + "</white> ist weg." : "";
        if (d.last()) {
            return TAG + "<red>Das war dein letztes Leben. <gray>Du bist <white>" + left + "</white> gesperrt, dann hast du wieder <white>"
                    + c.lives() + "</white> Leben." + streak;
        }
        return TAG + "<red>Du bist gestorben. <gray>Noch <white>" + d.livesLeft() + " von " + c.lives() + "</white> Leben. Hardcore SMP ist für dich <white>"
                + left + "</white> gesperrt." + streak;
    }

    // ---------- Spielzeit ----------

    /** Aktive Minute eines Spielers (PlaytimeService): zählt für die Wochen-Belohnung, wenn er im Modus ist. */
    public synchronized void activeMinute(Player p) {
        UUID id = p.getUniqueId();
        if (!ModeService.HARDCORE.equals(plugin.modes().modeOf(id))) return;
        Cfg c = cfg();
        State s = own(id, System.currentTimeMillis());
        HardcoreRules.minute(s);
        dirty = true;
        if (s.minutes == c.minMinutes() && s.deaths == 0) {
            int m = c.multiplier(s.streak + 1);
            String coins = Msg.coins(c.coins() * m), xp = Msg.coins(c.xp() * m);
            Msg.send(p, TAG + "<gray>Genug gespielt für diese Woche. Überlebst du bis Montag, gibt es <gold>" + coins
                    + " Coins</gold> und <green>" + xp + " XP</green>.");
        }
    }

    // ---------- Woche ----------

    private synchronized void tick() {
        long now = System.currentTimeMillis();
        long cur = HardcoreRules.weekStart(now);
        if (cur != week) {
            week = cur;
            rollAll(now);
        }
        if (dirty) save();
    }

    /** Wochenwechsel für alle bekannten Spieler (auch die, die gerade nicht da sind). */
    private void rollAll(long now) {
        int paid = 0;
        for (Map.Entry<UUID, State> e : new ArrayList<>(states.entrySet())) {
            int before = e.getValue().weeksSurvived;
            settle(e.getKey(), e.getValue(), now);
            if (e.getValue().weeksSurvived > before) paid++;
        }
        plugin.getLogger().info("Hardcore SMP: neue Woche, " + states.size() + " Spieler haben wieder alle Leben, " + paid + " Belohnungen.");
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ModeService.HARDCORE.equals(plugin.modes().modeOf(p.getUniqueId()))) {
                Msg.send(p, TAG + "<gray>Neue Woche: Du hast wieder <white>" + cfg().lives() + "</white> Leben.");
            }
        }
    }

    private void pay(UUID id, Payout p) {
        dirty = true;
        sink.coins(id, p.coins());
        sink.xp(id, p.xp());
        List<String> lines = new ArrayList<>();
        lines.add(TAG + "<green>Woche überlebt! <gray>Streak <white>" + p.streak() + "</white>, Belohnung mal <white>" + p.multiplier()
                + "</white>: <gold>" + Msg.coins(p.coins()) + " Coins</gold> und <green>" + p.xp() + " XP</green> auf dein Hardcore-Konto.");
        for (String prize : p.extras()) {
            String line = give(id, prize, p.streak());
            if (line != null) lines.add(line);
        }
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            for (String l : lines) Msg.send(online, l);
            Sfx.play(plugin, online, Sfx.Kind.SUCCESS_BIG);
        } else {
            inbox.computeIfAbsent(id, k -> new ArrayList<>()).addAll(lines);
        }
    }

    /** Meilenstein-Belohnung vergeben: jewels:N, coins:N, xp:N, rang:gruppe:tage, cmd:Befehl. Liefert die Meldung dazu. */
    private String give(UUID id, String prize, int streak) {
        String[] a = prize.split(":", 2);
        String kind = a[0].trim().toLowerCase(Locale.ROOT), arg = a.length > 1 ? a[1].trim() : "";
        String head = TAG + "<gray>Meilenstein <white>" + streak + " Wochen</white>: ";
        try {
            switch (kind) {
                case "jewels", "juwelen" -> {
                    long n = Long.parseLong(arg);
                    sink.jewels(id, n);
                    return head + "<light_purple>" + n + " Juwelen";
                }
                case "coins" -> {
                    long n = Long.parseLong(arg);
                    sink.coins(id, n);
                    return head + "<gold>" + Msg.coins(n) + " Coins";
                }
                case "xp" -> {
                    long n = Long.parseLong(arg);
                    sink.xp(id, n);
                    return head + "<green>" + n + " XP";
                }
                case "rang", "rank" -> {
                    String[] r = arg.split(":");
                    int days = Integer.parseInt(r[1].trim());
                    String group = r[0].trim().toLowerCase(Locale.ROOT);
                    if (!group.matches("[a-z0-9_-]+") || days <= 0) throw new IllegalArgumentException(prize);
                    sink.command(id, plugin.getConfig().getString("hardcore.belohnung.rang-befehl", "lp user %uuid% parent addtemp %rang% %tage%d accumulate")
                            .replace("%rang%", group).replace("%tage%", String.valueOf(days)));
                    return head + "<aqua>Rang " + group.toUpperCase(Locale.ROOT) + "</aqua> für <white>" + days + " Tage";
                }
                case "cmd" -> {
                    if (arg.isBlank()) throw new IllegalArgumentException(prize);
                    sink.command(id, arg);
                    return null;
                }
                default -> throw new IllegalArgumentException(prize);
            }
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Hardcore SMP: Meilenstein-Belohnung \"" + prize + "\" ist ungültig (" + e + ").");
            return null;
        }
    }

    private void console(String command, UUID id) {
        String name = Bukkit.getOfflinePlayer(id).getName();
        String cmd = command.replace("%uuid%", id.toString()).replace("%player%", name == null ? id.toString() : name);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.startsWith("/") ? cmd.substring(1) : cmd);
    }

    /** Beim Betreten des Servers: Meldungen über Belohnungen, die in der Abwesenheit ausgezahlt wurden. */
    public synchronized void onJoin(Player p) {
        State s = states.get(p.getUniqueId());
        if (s != null) settle(p.getUniqueId(), s, System.currentTimeMillis());
        List<String> lines = inbox.remove(p.getUniqueId());
        if (lines == null || lines.isEmpty()) return;
        dirty = true;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            for (String l : lines) Msg.send(p, l);
            Sfx.play(plugin, p, Sfx.Kind.SUCCESS_BIG);
        }, 60L);
    }

    /** Modus betreten: Stand anlegen (ab jetzt zählt die Woche) und kurz zeigen, wie viele Leben da sind. */
    public synchronized void onEnter(Player p) {
        boolean first = !states.containsKey(p.getUniqueId());
        own(p.getUniqueId(), System.currentTimeMillis());
        dirty = true;
        View v = view(p.getUniqueId());
        if (first) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (p.isOnline() && ModeService.HARDCORE.equals(plugin.modes().modeOf(p.getUniqueId()))) HardcoreScreen.open(plugin, p);
            }, 30L);
        } else {
            Msg.send(p, TAG + "<gray>Leben: <white>" + v.lives() + " von " + v.maxLives() + "</white> · Streak: <white>" + v.streak()
                    + "</white> · <click:run_command:'/hardcore info'><#FF5A4A>[Regeln]</click>");
        }
    }

    // ---------- Admin ----------

    /** Leben setzen (0 bis Höchstwert); hebt die Sperre nicht auf. */
    public synchronized int setLives(UUID id, int lives) {
        Cfg c = cfg();
        State s = own(id, System.currentTimeMillis());
        s.deaths = Math.max(0, c.lives() - Math.max(0, Math.min(c.lives(), lives)));
        dirty = true;
        save();
        return HardcoreRules.lives(s, c);
    }

    /** Sperre aufheben. Sind keine Leben mehr da, gibt es eins zurück (sonst wäre der nächste Tod kein letzter mehr). */
    public synchronized boolean unban(UUID id) {
        State s = states.get(id);
        if (s == null) return false;
        Cfg c = cfg();
        settle(id, s, System.currentTimeMillis());
        boolean was = s.bannedUntil > System.currentTimeMillis();
        s.bannedUntil = 0;
        if (HardcoreRules.lives(s, c) <= 0) s.deaths = c.lives() - 1;
        dirty = true;
        save();
        return was;
    }

    /** Alles zurücksetzen: volle Leben, keine Sperre; Streak und Spielzeit nur mit all. */
    public synchronized void reset(UUID id, boolean all) {
        State s = own(id, System.currentTimeMillis());
        s.deaths = 0;
        s.bannedUntil = 0;
        if (all) {
            s.streak = 0;
            s.minutes = 0;
        }
        dirty = true;
        save();
    }

    public synchronized void setStreak(UUID id, int streak) {
        State s = own(id, System.currentTimeMillis());
        s.streak = Math.max(0, streak);
        s.best = Math.max(s.best, s.streak);
        dirty = true;
        save();
    }

    public synchronized void setMinutes(UUID id, int minutes) {
        State s = own(id, System.currentTimeMillis());
        s.minutes = Math.max(0, minutes);
        dirty = true;
        save();
    }

    /**
     * Wochenwechsel für einen Spieler vorziehen (zum Testen): die laufende Woche wird abgerechnet, als wäre schon Montag.
     * Sperren, die spätestens am Montag enden, sind danach vorbei. Liefert, ob es eine Belohnung gab.
     */
    public synchronized boolean endWeekNow(UUID id) {
        long now = System.currentTimeMillis();
        State s = own(id, now);
        int before = s.weeksSurvived;
        if (s.bannedUntil <= HardcoreRules.nextWeek(s.week)) s.bannedUntil = 0;
        s.week = HardcoreRules.weekStart(s.week - 1);
        settle(id, s, now);
        dirty = true;
        save();
        return s.weeksSurvived > before;
    }

    /** Alle bekannten Spieler (für Admin-Listen und die spätere Rangliste). */
    public synchronized Map<UUID, View> all() {
        Map<UUID, View> out = new HashMap<>();
        for (UUID id : states.keySet()) out.put(id, view(id));
        return out;
    }

    // ---------- Datei ----------

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection ps = y.getConfigurationSection("spieler");
        if (ps == null) return;
        for (String key : ps.getKeys(false)) {
            ConfigurationSection c = ps.getConfigurationSection(key);
            if (c == null) continue;
            try {
                UUID id = UUID.fromString(key);
                State s = new State();
                s.week = c.getLong("woche");
                s.deaths = c.getInt("tode");
                s.bannedUntil = c.getLong("gesperrt-bis");
                s.minutes = c.getInt("minuten");
                s.streak = c.getInt("streak");
                s.best = c.getInt("beste-streak");
                s.weeksSurvived = c.getInt("wochen");
                s.deathsTotal = c.getInt("tode-gesamt");
                states.put(id, s);
                List<String> msgs = c.getStringList("meldungen");
                if (!msgs.isEmpty()) inbox.put(id, new ArrayList<>(msgs));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("hardcore.yml: Eintrag " + key + " übersprungen.");
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, State> e : states.entrySet()) {
            String b = "spieler." + e.getKey() + ".";
            State s = e.getValue();
            y.set(b + "woche", s.week);
            y.set(b + "tode", s.deaths);
            y.set(b + "gesperrt-bis", s.bannedUntil);
            y.set(b + "minuten", s.minutes);
            y.set(b + "streak", s.streak);
            y.set(b + "beste-streak", s.best);
            y.set(b + "wochen", s.weeksSurvived);
            y.set(b + "tode-gesamt", s.deathsTotal);
            List<String> msgs = inbox.get(e.getKey());
            if (msgs != null && !msgs.isEmpty()) y.set(b + "meldungen", msgs);
        }
        try {
            y.save(file);
            dirty = false;
        } catch (IOException ex) {
            plugin.getLogger().warning("hardcore.yml ließ sich nicht speichern: " + ex.getMessage());
        }
    }

    // ---------- SELFTEST ----------

    /** Ist die Meilenstein-Belohnung lesbar (jewels:N, coins:N, xp:N, rang:gruppe:tage, cmd:Befehl)? */
    static boolean validPrize(String prize) {
        String[] a = prize.split(":", 2);
        String arg = a.length > 1 ? a[1].trim() : "";
        return switch (a[0].trim().toLowerCase(Locale.ROOT)) {
            case "jewels", "juwelen", "coins", "xp" -> arg.matches("\\d{1,12}");
            case "rang", "rank" -> arg.matches("[A-Za-z0-9_-]+:[1-9]\\d{0,3}");
            case "cmd" -> !arg.isBlank();
            default -> false;
        };
    }

    /**
     * Spielt einen Ablauf mit einem erfundenen Spieler durch, ohne etwas auszuzahlen: die Belohnungen landen in out
     * („coins 2500“, „xp 500“, „jewels 50“, „cmd …“). Danach ist der Spieler wieder vergessen.
     */
    synchronized void dryRun(UUID id, List<String> out, java.util.function.Consumer<UUID> steps) {
        Sink real = sink;
        sink = new Sink() {
            @Override public void coins(UUID i, long amount) { out.add("coins " + amount); }
            @Override public void xp(UUID i, long amount) { out.add("xp " + amount); }
            @Override public void jewels(UUID i, long amount) { out.add("jewels " + amount); }
            @Override public void command(UUID i, String command) { out.add("cmd " + command); }
        };
        try {
            steps.accept(id);
        } finally {
            sink = real;
            states.remove(id);
            inbox.remove(id);
            save();   // der erfundene Spieler stand kurz in der Datei
        }
    }

    /** Nur im {@link #dryRun}: wartende Meldungen, Stand direkt setzen, Woche zu einem Zeitpunkt abrechnen. */
    synchronized List<String> inboxOf(UUID id) {
        return List.copyOf(inbox.getOrDefault(id, List.of()));
    }

    synchronized State raw(UUID id) {
        return states.computeIfAbsent(id, k -> new State());
    }

    synchronized void settleAt(UUID id, long now) {
        State s = states.get(id);
        if (s != null) settle(id, s, now);
    }
}
