package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.File;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Bug-Belohnungen für Beta-Tester (v2.07). Ablauf:
 * <ol>
 *   <li>Tester melden mit {@code /bug} (Fenster mit Art und Text) oder {@code /bug <Text>}. Ort, Modus, Server-TPS, Ping,
 *   Client (Java/Bedrock), Gegenstand in der Hand und die letzten Befehle werden automatisch angehängt; ähnliche
 *   Meldungen werden erkannt und als möglicher Doppelfund markiert.</li>
 *   <li>Das Team bewertet im Kadmin (oder {@code /kp beta bewerten}): Klein, Mittel, Schwer, Kritisch, Doppelt oder
 *   Abgelehnt. Jede Stufe hat einen Juwelen-Betrag aus der Config, gedeckelt je Spieler. Der Melder bekommt sofort
 *   (oder beim nächsten Einloggen) Bescheid.</li>
 *   <li>Die Juwelen werden als Gutschrift gespeichert und erst zum offiziellen Start ausgezahlt: mit
 *   {@code /kp beta start} oder automatisch zum Zeitpunkt {@code beta.offizieller-start}. Danach bekommt jeder seine
 *   Gutschrift beim nächsten Einloggen (Titel, Sound, Chat), auch wenn Welten und Wirtschaft vorher zurückgesetzt wurden.</li>
 * </ol>
 * Alle Datenbank-Zugriffe laufen nacheinander in einem eigenen Thread; der Server-Takt arbeitet nur mit der Kopie im
 * Speicher.
 */
public final class BugBounty implements Listener {

    public static final String PREFIX = "<#7CF5FF><b>BETA</b> <dark_gray>▶ ";

    /** Art der Meldung (wählt der Tester): Schlüssel, Anzeige, vorgeschlagene Stufe fürs Team. */
    public enum Category {
        SPIEL("spiel", "Spielmechanik kaputt", "schaedlich"),
        GLITCH("glitch", "Glitch (durch Wände, Fliegen, Hängenbleiben)", "schaedlich"),
        EXPLOIT("exploit", "Exploit (Juwelen, Tokens, XP oder Geld erschleichen)", "deep"),
        ASSET("asset", "Fehlende Grafik, Textur oder Sound", "normal"),
        ANZEIGE("anzeige", "Falscher Text oder Anzeige", "normal"),
        ABSTURZ("absturz", "Absturz, Kick oder Fehlermeldung", "gefaehrlich"),
        LAG("lag", "Lag oder Ruckeln", "schaedlich"),
        SONSTIGES("sonstiges", "Sonstiges", "normal");

        public final String key, label, suggest;

        Category(String key, String label, String suggest) {
            this.key = key;
            this.label = label;
            this.suggest = suggest;
        }

        public static Category of(String key) {
            for (Category c : values()) if (c.key.equalsIgnoreCase(key)) return c;
            return SONSTIGES;
        }

        /** Feste Kategorie zu diesem Schlüssel oder Namen, sonst null (dann ist es eine eigene Kategorie). */
        public static Category find(String key) {
            if (key == null) return null;
            for (Category c : values()) if (c.key.equalsIgnoreCase(key.strip()) || c.label.equalsIgnoreCase(key.strip())) return c;
            return null;
        }

        /** Anzeigename: feste Kategorie oder die eigene, die ein Admin eingetragen hat (14.12.2026). */
        public static String labelOf(String key) {
            Category c = find(key);
            return c != null ? c.label : key == null || key.isBlank() ? SONSTIGES.label : key;
        }
    }

    /** Bearbeitungsstand (Besitzer 14.12.2026): neu, in Bearbeitung, bearbeitet, abgebrochen/archiviert. */
    public static final List<String> WORK = List.of("neu", "arbeit", "erledigt", "archiv");

    public static String workLabel(String w) {
        return switch (w) {
            case "arbeit" -> "In Bearbeitung";
            case "erledigt" -> "Bearbeitet";
            case "archiv" -> "Abgebrochen / Archiviert";
            default -> "Neu";
        };
    }

    /** Stand eines Bugs; alte Meldungen ohne Stand: „behoben“ zählt als bearbeitet. */
    public static String work(BountyStore.Bug b) {
        if (b.work != null && WORK.contains(b.work)) return b.work;
        return b.status.equals("behoben") ? "erledigt" : "neu";
    }

    /**
     * Bewertung wie im Text an die Tester (12.12.2026): Normal 100, Schädlich 300, Gefährlich 550, Deep Exploit 1000
     * (an Juwelen, Tokens, XP oder Geld kommen ohne die dafür gebauten Systeme), Besonders 2000 (fand nicht mal der
     * Code-Test). Schlüssel, Anzeige, Farbe (MiniMessage), Standard-Juwelen, neuer Status, alte Schlüssel (v2.07 früh).
     */
    public enum Severity {
        NORMAL("normal", "Normal", "#8FD3FF", 100, "bestaetigt", "klein"),
        SCHAEDLICH("schaedlich", "Schädlich", "#FFD25A", 300, "bestaetigt", "mittel"),
        GEFAEHRLICH("gefaehrlich", "Gefährlich", "#FF8A3D", 550, "bestaetigt", "schwer"),
        DEEP("deep", "Deep Exploit", "#FF4A6A", 1000, "bestaetigt", "kritisch"),
        BESONDERS("besonders", "Besonders", "#E58CFF", 2000, "bestaetigt", ""),
        DOPPELT("doppelt", "Doppelt", "#ACA48E", 10, "doppelt", ""),
        ABGELEHNT("abgelehnt", "Kein Bug", "#7E7868", 0, "abgelehnt", "");

        public final String key, label, color, status, old;
        public final int def;

        Severity(String key, String label, String color, int def, String status, String old) {
            this.key = key;
            this.label = label;
            this.color = color;
            this.def = def;
            this.status = status;
            this.old = old;
        }

        /** Echter Fund (zählt für Bonus und Bestenliste). */
        public boolean real() {
            return status.equals("bestaetigt");
        }

        public static Severity of(String key) {
            if (key == null || key.isBlank()) return null;
            String k = key.strip().replace(" ", "").replace("-", "").replace("_", "");
            for (Severity s : values()) {
                if (s.key.equalsIgnoreCase(k) || s.label.replace(" ", "").equalsIgnoreCase(k) || (!s.old.isEmpty() && s.old.equalsIgnoreCase(k))
                        || (s == DEEP && k.equalsIgnoreCase("deepexploit")) || (s == GEFAEHRLICH && k.equalsIgnoreCase("gefährlich"))
                        || (s == SCHAEDLICH && k.equalsIgnoreCase("schädlich"))) return s;
            }
            return null;
        }

        /** Die fünf Stufen echter Funde (ohne Doppelt und Kein Bug). */
        public static List<Severity> tiers() {
            return List.of(NORMAL, SCHAEDLICH, GEFAEHRLICH, DEEP, BESONDERS);
        }
    }

    /** Bereiche, in denen getestet wird (Rollen der Tester). */
    public static final List<String> AREAS = List.of("smp", "survival", "skyblock", "lobby");

    public static String areaLabel(String area) {
        return switch (area == null ? "" : area) {
            case "smp" -> "SMP";
            case "survival" -> "Survival";
            case "skyblock" -> "Skyblock";
            case "lobby", "hub" -> "Lobby";
            default -> area == null || area.isEmpty() ? "?" : area;
        };
    }

    /** Bereich aus einem Modus (hub → lobby), unbekannt → leer. */
    public static String areaOf(String mode) {
        if (mode == null) return "";
        String m = mode.toLowerCase(Locale.ROOT);
        if (m.equals("hub")) return "lobby";
        return AREAS.contains(m) ? m : "";
    }

    private final KubyPlugins plugin;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Kuby-BugDB");
        t.setDaemon(true);
        return t;
    });
    private BountyStore store;
    private final Map<Integer, BountyStore.Bug> bugs = new LinkedHashMap<>();
    private final List<BountyStore.Credit> credits = new ArrayList<>();
    private final Map<String, String> meta = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<String>> lastCommands = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastReport = new ConcurrentHashMap<>();
    private final Set<UUID> paying = ConcurrentHashMap.newKeySet();
    private String error;

    public BugBounty(KubyPlugins plugin) {
        this.plugin = plugin;
        migrate();
        open();
        // offizieller Start nach Zeitplan (beta.offizieller-start), jede Minute geprüft
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::checkSchedule, 20L * 30, 20L * 60);
    }

    // =================================================================================================================
    // Datenbank
    // =================================================================================================================

    /**
     * Alte Belohnungs-Schlüssel (klein/mittel/schwer/kritisch, Obergrenze 5000) auf die Stufen aus dem Text an die
     * Tester umstellen: Normal 100, Schädlich 300, Gefährlich 550, Deep Exploit 1000, Besonders 2000, +300 im
     * Aufgabenbereich, keine Obergrenze.
     */
    private void migrate() {
        FileConfiguration c = plugin.getConfig();
        if (!c.isSet("beta.belohnung.klein")) return;
        for (String old : List.of("klein", "mittel", "schwer", "kritisch")) c.set("beta.belohnung." + old, null);
        for (Severity s : Severity.values()) c.set("beta.belohnung." + s.key, s.def);
        c.set("beta.belohnung.aufgabenbereich", 300);
        c.set("beta.belohnung.max-pro-spieler", 0);
        plugin.saveConfig();
        plugin.getLogger().info("Beta-Belohnungen auf die neuen Stufen umgestellt (Normal 100 bis Besonders 2000, +300 Aufgabenbereich).");
    }

    private void open() {
        FileConfiguration c = plugin.getConfig();
        String type = c.getString("beta.datenbank.typ", "sqlite").toLowerCase(Locale.ROOT);
        File dir = plugin.getDataFolder();
        try {
            if (type.equals("mysql") || type.equals("mariadb")) {
                store = BountyStore.Sql.mysql(c.getString("beta.datenbank.host", "localhost"), c.getInt("beta.datenbank.port", 3306),
                        c.getString("beta.datenbank.name", "kuby"), c.getString("beta.datenbank.benutzer", "kuby"),
                        c.getString("beta.datenbank.passwort", ""));
            } else if (type.equals("datei") || type.equals("yaml")) {
                store = new BountyStore.Yaml(new File(dir, "beta-belohnungen.yml"));
            } else {
                store = BountyStore.Sql.sqlite(new File(dir, "beta-belohnungen.db"));
            }
        } catch (Throwable e) {
            error = e.getClass().getSimpleName() + ": " + e.getMessage();
            plugin.getLogger().severe("Bug-Belohnungen: Datenbank (" + type + ") nicht erreichbar, nutze beta-belohnungen.yml (" + error
                    + "). ACHTUNG: was in dieser Sitzung gemeldet und bewertet wird, steht nur in der Datei und wird NICHT"
                    + " in die Datenbank übernommen. Datenbank prüfen und neu starten.");
            store = new BountyStore.Yaml(new File(dir, "beta-belohnungen.yml"));
        }
        try {
            for (BountyStore.Bug b : store.loadBugs()) bugs.put(b.id, b);
            credits.addAll(store.loadCredits());
            meta.putAll(store.loadMeta());
        } catch (Exception e) {
            error = e.getMessage();
            plugin.getLogger().severe("Bug-Belohnungen: Laden fehlgeschlagen: " + e.getMessage());
        }
        plugin.getLogger().info("Bug-Belohnungen: " + store.kind() + ", " + bugs.size() + " Bugs, " + credits.size() + " Gutschriften"
                + (live() ? ", offizieller Start ist erfolgt" : ""));
    }

    /** Alte Bug-Meldungen aus beta.yml (v1.56) einmalig übernehmen. */
    public synchronized void importOld(List<BetaService.Bug> old) {
        if (old.isEmpty() || "1".equals(meta.get("import-beta-yml"))) return;
        for (BetaService.Bug o : old) {
            BountyStore.Bug b = new BountyStore.Bug();
            b.player = o.player();
            b.name = o.name();
            b.created = o.time();
            b.mode = o.mode();
            b.where = o.where();
            b.text = o.text();
            b.diag = "aus beta.yml übernommen (alte Nummer #" + o.id() + ")";
            enqueueInsert(b, null);
        }
        meta.put("import-beta-yml", "1");
        io.execute(() -> run(() -> store.setMeta("import-beta-yml", "1")));
    }

    public String storeKind() {
        return store.kind();
    }

    /** Fehler beim Öffnen der Datenbank (null = alles gut). */
    public String error() {
        return error;
    }

    private interface Job {
        void run() throws Exception;
    }

    private void run(Job j) {
        try {
            j.run();
        } catch (Exception e) {
            plugin.getLogger().warning("Bug-Belohnungen: " + e.getMessage());
        }
    }

    private void enqueueInsert(BountyStore.Bug b, Consumer<BountyStore.Bug> done) {
        io.execute(() -> {
            try {
                b.id = store.insertBug(b);
            } catch (Exception e) {
                plugin.getLogger().warning("Bug-Belohnungen: Meldung nicht gespeichert: " + e.getMessage());
                if (done != null) Bukkit.getScheduler().runTask(plugin, () -> done.accept(null));
                return;
            }
            BountyStore.Bug copy = b.copy();
            Bukkit.getScheduler().runTask(plugin, () -> {
                synchronized (this) {
                    bugs.put(copy.id, copy);
                }
                if (done != null) done.accept(copy);
            });
        });
    }

    /** Beim Abschalten: alles Ausstehende schreiben, dann schließen. */
    public void shutdown() {
        io.shutdown();
        try {
            io.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        store.close();
    }

    // =================================================================================================================
    // Melden
    // =================================================================================================================

    public int reward(Severity s) {
        return Math.max(0, plugin.getConfig().getInt("beta.belohnung." + s.key, s.def));
    }

    /** Obergrenze je Spieler (0 = keine, Standard; im Text an die Tester gibt es keine). */
    public long maxPerPlayer() {
        return Math.max(0, plugin.getConfig().getLong("beta.belohnung.max-pro-spieler", 0));
    }

    /** Bonus je echtem Bug im eigenen Aufgabenbereich („Jeder Bug in deiner Aufgabenkategorie: 300 Juwelen“). */
    public int areaBonus() {
        return Math.max(0, plugin.getConfig().getInt("beta.belohnung.aufgabenbereich", 300));
    }

    /** Aufgabenbereiche eines Testers (aus /kp beta rolle oder LuckPerms kuby.beta.bereich.&lt;bereich&gt;). */
    public Set<String> roles(UUID player) {
        return plugin.beta() == null ? Set.of() : plugin.beta().rolesOf(player);
    }

    /**
     * Meldung aufnehmen. Gibt einen Fehlertext zurück (zu kurz, zu schnell, Tageslimit) oder null; done bekommt die
     * gespeicherte Meldung mit ID (oder null, wenn die Datenbank streikt).
     */
    public String report(Player p, Category cat, String text, Consumer<BountyStore.Bug> done) {
        return report(p, cat, null, text, done);
    }

    /** area: Bereich des Bugs (smp, survival, skyblock, lobby; null = der Modus, in dem der Spieler gerade ist). */
    public String report(Player p, Category cat, String area, String text, Consumer<BountyStore.Bug> done) {
        text = text == null ? "" : text.strip().replaceAll("\\s+", " ");
        int min = plugin.getConfig().getInt("beta.bug-min-zeichen", 10);
        if (text.length() < min) return "Bitte beschreib den Bug etwas genauer (mindestens " + min + " Zeichen).";
        long now = System.currentTimeMillis();
        long wait = plugin.getConfig().getLong("beta.bug-wartezeit-sekunden", 30) * 1000L;
        Long last = lastReport.get(p.getUniqueId());
        if (last != null && now - last < wait && !p.hasPermission("kuby.admin")) {
            return "Kurz warten: nächste Meldung in " + ((wait - (now - last)) / 1000 + 1) + " s.";
        }
        int perDay = plugin.getConfig().getInt("beta.bugs-pro-tag", 15);
        if (countToday(p.getUniqueId()) >= perDay && !p.hasPermission("kuby.admin")) {
            return "Du hast heute schon " + perDay + " Bugs gemeldet. Danke! Morgen geht es weiter.";
        }
        lastReport.put(p.getUniqueId(), now);
        BountyStore.Bug b = new BountyStore.Bug();
        b.player = p.getUniqueId();
        b.name = p.getName();
        b.created = now;
        Location l = p.getLocation();
        b.where = l.getWorld().getName() + " " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ();
        b.mode = plugin.modes() == null ? "?" : String.valueOf(plugin.modes().modeOf(p.getUniqueId()));
        b.category = cat.key;
        b.area = area != null && AREAS.contains(area) ? area : areaOf(b.mode);
        b.text = text.length() > 1000 ? text.substring(0, 1000) : text;
        BountyStore.Bug similar = similar(b.text, b.mode);
        b.diag = diagnose(p) + (similar == null ? "" : " · ähnlich wie #" + similar.id);
        b.notified = true;
        enqueueInsert(b, saved -> {
            if (saved == null) {
                if (done != null) done.accept(null);
                return;
            }
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (o.hasPermission("kuby.admin") && !o.equals(p)) {
                    Msg.send(o, "<#7CF5FF><b>BUG #" + saved.id + "</b> <dark_gray>▶ <white>" + saved.name + " <gray>(" + cat.label + ", " + areaLabel(saved.area) + "): <white>"
                            + Msg.escape(cut(saved.text, 120)) + " <click:run_command:'/kadmin bugs'><yellow>[Bewerten]</click>");
                }
            }
            webhook("🐞 **Bug #" + saved.id + "** von **" + saved.name + "** (" + cat.label + ", " + areaLabel(saved.area) + ")\n" + saved.text
                    + (similar == null ? "" : "\n_ähnlich wie #" + similar.id + "_"));
            if (done != null) done.accept(saved);
        });
        return null;
    }

    private synchronized int countToday(UUID id) {
        long day = LocalDateTime.now().toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        int n = 0;
        for (BountyStore.Bug b : bugs.values()) if (b.player.equals(id) && b.created >= day) n++;
        return n;
    }

    /** Server-Zustand und Spieler-Kontext zum Nachstellen des Bugs. */
    private String diagnose(Player p) {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("TPS ").append(String.format(Locale.ROOT, "%.1f", Math.min(20, Bukkit.getTPS()[0])));
            sb.append(" · MSPT ").append(String.format(Locale.ROOT, "%.1f", Bukkit.getAverageTickTime()));
        } catch (Throwable ignored) {
            // nicht auf jedem Server verfügbar
        }
        sb.append(" · Ping ").append(p.getPing());
        boolean bedrock = false;
        try {
            bedrock = de.kuby.kubyplugins.bedrock.Bedrock.is(p);
        } catch (Throwable ignored) {
            // ohne Floodgate
        }
        sb.append(" · ").append(bedrock ? "Bedrock" : "Java");
        sb.append(" · ").append(Bukkit.getOnlinePlayers().size()).append(" online");
        sb.append(" · ").append(p.getGameMode().name().toLowerCase(Locale.ROOT));
        if (!p.getInventory().getItemInMainHand().isEmpty()) sb.append(" · Hand ").append(p.getInventory().getItemInMainHand().getType().name().toLowerCase(Locale.ROOT));
        Deque<String> cmds = lastCommands.get(p.getUniqueId());
        if (cmds != null && !cmds.isEmpty()) sb.append(" · zuletzt ").append(String.join(", ", cmds));
        sb.append(" · v").append(plugin.getPluginMeta().getVersion());
        return sb.toString();
    }

    /** Ähnlichste nicht abgelehnte Meldung im selben Modus (Wörter ab 4 Buchstaben, Jaccard ab 0,45). */
    public synchronized BountyStore.Bug similar(String text, String mode) {
        Set<String> a = words(text);
        if (a.size() < 2) return null;
        BountyStore.Bug best = null;
        double bestScore = 0.45;
        for (BountyStore.Bug b : bugs.values()) {
            if (b.status.equals("abgelehnt") || !b.mode.equals(mode)) continue;
            Set<String> w = words(b.text);
            if (w.isEmpty()) continue;
            Set<String> inter = new HashSet<>(a);
            inter.retainAll(w);
            Set<String> union = new HashSet<>(a);
            union.addAll(w);
            double s = (double) inter.size() / union.size();
            if (s >= bestScore) {
                bestScore = s;
                best = b;
            }
        }
        return best;
    }

    static Set<String> words(String text) {
        Set<String> out = new HashSet<>();
        for (String w : text.toLowerCase(Locale.GERMAN).split("[^\\p{L}\\p{N}]+")) if (w.length() >= 4) out.add(w);
        return out;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        String msg = e.getMessage();
        String[] parts = msg.split(" ");
        String label = parts[0].toLowerCase(Locale.ROOT);
        if (label.equals("/bug") || label.equals("/login") || label.equals("/register")) return;
        // private Nachrichten nur mit Befehl, ohne Inhalt
        boolean priv = Set.of("/msg", "/r", "/tell", "/w", "/whisper", "/m").contains(label);
        String entry = priv || parts.length < 2 ? label : label + " " + cut(parts[1], 20);
        Deque<String> d = lastCommands.computeIfAbsent(e.getPlayer().getUniqueId(), k -> new ArrayDeque<>());
        synchronized (d) {
            d.addLast(entry);
            while (d.size() > 5) d.removeFirst();
        }
    }

    // =================================================================================================================
    // Bewerten und Gutschriften
    // =================================================================================================================

    public synchronized BountyStore.Bug bug(int id) {
        BountyStore.Bug b = bugs.get(id);
        return b == null ? null : b.copy();
    }

    /** Alle Meldungen, neueste zuerst; filter: offen, bewertet, alle. */
    public synchronized List<BountyStore.Bug> bugs(String filter) {
        List<BountyStore.Bug> out = new ArrayList<>();
        for (BountyStore.Bug b : bugs.values()) {
            if (matches(b, filter)) out.add(b.copy());
        }
        out.sort(Comparator.comparingInt((BountyStore.Bug b) -> b.id).reversed());
        return out;
    }

    public synchronized List<BountyStore.Bug> bugsOf(UUID player) {
        List<BountyStore.Bug> out = new ArrayList<>();
        for (BountyStore.Bug b : bugs.values()) if (b.player.equals(player)) out.add(b.copy());
        out.sort(Comparator.comparingInt((BountyStore.Bug b) -> b.id).reversed());
        return out;
    }

    /**
     * Filter der Admin-Liste: offen (nicht bewertet), bewertet, arbeit, erledigt, archiv, alle. Archivierte Meldungen
     * stehen nur unter „Archiv“.
     */
    public static boolean matches(BountyStore.Bug b, String filter) {
        String w = work(b);
        if (filter.equals("archiv")) return w.equals("archiv");
        if (w.equals("archiv")) return false;
        boolean open = b.status.equals("offen");
        return switch (filter) {
            case "offen" -> open;
            case "bewertet" -> !open;
            case "arbeit", "erledigt" -> w.equals(filter);
            default -> true;
        };
    }

    public synchronized int count(String filter) {
        int n = 0;
        for (BountyStore.Bug b : bugs.values()) if (matches(b, filter)) n++;
        return n;
    }

    /**
     * Kategorie und Bearbeitungsstand ändern (ohne Bewertung, ohne Juwelen). category: feste Kategorie oder eigener Text
     * (2 bis 32 Zeichen). Bearbeitet + schon als echter Fund bewertet = behoben, der Melder bekommt Bescheid.
     */
    public String manage(int id, String category, String work, String reviewer) {
        String cat = category == null ? "" : category.replaceAll("[<>§&]", "").strip();
        Category fixed = Category.find(cat);
        if (fixed != null) cat = fixed.key;
        else if (cat.length() < 2 || cat.length() > 32) return "Eigene Kategorie: 2 bis 32 Zeichen.";
        if (!WORK.contains(work)) return "Unbekannter Stand: " + work;
        BountyStore.Bug copy;
        boolean tell = false;
        synchronized (this) {
            BountyStore.Bug b = bugs.get(id);
            if (b == null) return "Bug #" + id + " gibt es nicht.";
            b.category = cat;
            b.work = work.equals("neu") ? "" : work;
            if (work.equals("erledigt") && b.status.equals("bestaetigt")) {
                b.status = "behoben";
                b.reviewer = reviewer;
                b.notified = false;
                tell = true;
            } else if (!work.equals("erledigt") && b.status.equals("behoben")) {
                b.status = "bestaetigt";
            }
            copy = b.copy();
        }
        io.execute(() -> run(() -> store.updateBug(copy)));
        Player p = tell ? Bukkit.getPlayer(copy.player) : null;
        if (p != null) notifyRated(p, copy);
        return null;
    }

    public synchronized int openCount() {
        int n = 0;
        for (BountyStore.Bug b : bugs.values()) if (matches(b, "offen")) n++;
        return n;
    }

    /** Offene (noch nicht ausgezahlte) Juwelen eines Spielers. */
    public synchronized long pending(UUID player) {
        long n = 0;
        for (BountyStore.Credit c : credits) if (c.player.equals(player) && c.paid == 0) n += c.amount;
        return n;
    }

    public synchronized long paid(UUID player) {
        long n = 0;
        for (BountyStore.Credit c : credits) if (c.player.equals(player) && c.paid != 0) n += c.amount;
        return n;
    }

    /** Summen je Spieler: {offen, ausgezahlt, Anzahl Bugs bestätigt}, sortiert nach Gesamtsumme. */
    public synchronized List<Map.Entry<UUID, long[]>> totals() {
        Map<UUID, long[]> m = new LinkedHashMap<>();
        for (BountyStore.Credit c : credits) {
            long[] t = m.computeIfAbsent(c.player, k -> new long[3]);
            if (c.paid == 0) t[0] += c.amount;
            else t[1] += c.amount;
        }
        for (BountyStore.Bug b : bugs.values()) {
            if (b.status.equals("bestaetigt") || b.status.equals("behoben")) m.computeIfAbsent(b.player, k -> new long[3])[2]++;
        }
        List<Map.Entry<UUID, long[]>> out = new ArrayList<>(m.entrySet());
        out.sort((x, y) -> Long.compare(y.getValue()[0] + y.getValue()[1], x.getValue()[0] + x.getValue()[1]));
        return out;
    }

    /** Bestenliste: die besten n nach Juwelen (offen + ausgezahlt), nur wer schon etwas bekommen hat. */
    public List<Map.Entry<UUID, long[]>> top(int n) {
        List<Map.Entry<UUID, long[]>> out = new ArrayList<>();
        for (Map.Entry<UUID, long[]> e : totals()) {
            if (e.getValue()[0] + e.getValue()[1] <= 0) continue;
            out.add(e);
            if (out.size() >= n) break;
        }
        return out;
    }

    public String meta(String key) {
        return meta.get(key);
    }

    public void setMeta(String key, String value) {
        meta.put(key, value);
        io.execute(() -> run(() -> store.setMeta(key, value)));
    }

    public synchronized String nameOf(UUID id) {
        for (BountyStore.Credit c : credits) if (c.player.equals(id) && !c.name.isEmpty()) return c.name;
        for (BountyStore.Bug b : bugs.values()) if (b.player.equals(id)) return b.name;
        String n = Bukkit.getOfflinePlayer(id).getName();
        return n == null ? id.toString().substring(0, 8) : n;
    }

    /**
     * Bug bewerten. dupOf nur bei „doppelt“ (0 = unbekannt). Gibt einen Fehlertext oder null zurück. Ersetzt eine noch
     * offene Gutschrift für denselben Bug; war sie schon ausgezahlt, kommt nur ein Plus als neue Gutschrift dazu.
     */
    public String rate(int id, Severity s, int dupOf, String note, String reviewer) {
        return rate(id, s, dupOf, note, reviewer, null);
    }

    /**
     * Wie oben; area korrigiert den Bereich (null = bleibt). Belohnung = Stufe + Aufgabenbereich-Bonus, wenn der Bug in
     * einem Bereich des Melders liegt und ein echter Fund ist (nicht doppelt, nicht abgelehnt).
     */
    public String rate(int id, Severity s, int dupOf, String note, String reviewer, String area) {
        BountyStore.Bug b;
        long amount;
        BountyStore.Credit credit = null;
        boolean newCredit = false;
        synchronized (this) {
            b = bugs.get(id);
            if (b == null) return "Bug #" + id + " gibt es nicht.";
            b.severity = s.key;
            b.status = s.status;
            b.dupOf = s == Severity.DOPPELT ? Math.max(0, dupOf) : 0;
            b.note = note == null ? "" : cut(note.strip(), 500);
            b.reviewer = reviewer;
            b.reviewed = System.currentTimeMillis();
            b.notified = false;
            if (area != null && AREAS.contains(area)) b.area = area;
            int bonus = s.real() && !b.area.isEmpty() && roles(b.player).contains(b.area) ? areaBonus() : 0;
            b.bonus = bonus;
            long base = reward(s) + bonus;
            // Deckel je Spieler: alle anderen Gutschriften zählen mit
            long others = 0, paidForBug = 0;
            for (BountyStore.Credit c : credits) {
                if (!c.player.equals(b.player)) continue;
                if (c.bugId == id) {
                    if (c.paid == 0) credit = c;
                    else paidForBug += c.amount;
                } else {
                    others += c.amount;
                }
            }
            long cap = maxPerPlayer() <= 0 ? Long.MAX_VALUE : maxPerPlayer() - others;
            amount = Math.max(0, Math.min(base, cap) - paidForBug);
            b.reward = (int) Math.min(Integer.MAX_VALUE, amount + paidForBug);
            if (credit != null) {
                credit.amount = amount;
                credit.reason = "Bug #" + id + " (" + s.label + (bonus > 0 ? " + Aufgabenbereich" : "") + ")";
            } else if (amount > 0) {
                credit = new BountyStore.Credit();
                credit.player = b.player;
                credit.name = b.name;
                credit.amount = amount;
                credit.reason = "Bug #" + id + " (" + s.label + (bonus > 0 ? " + Aufgabenbereich" : "") + ")";
                credit.bugId = id;
                credit.created = System.currentTimeMillis();
                credits.add(credit);
                newCredit = true;
            }
        }
        BountyStore.Bug copy = b.copy();
        BountyStore.Credit cc = credit;
        boolean insert = newCredit;
        io.execute(() -> run(() -> {
            store.updateBug(copy);
            if (cc != null) {
                if (insert) {
                    int cid = store.insertCredit(cc);
                    synchronized (BugBounty.this) {
                        cc.id = cid;
                    }
                } else {
                    store.updateCredit(cc);
                }
            }
        }));
        webhook("✅ Bug **#" + id + "** bewertet: **" + s.label + "** (" + copy.reward + " Juwelen für " + copy.name + ")"
                + (copy.note.isEmpty() ? "" : "\n" + copy.note));
        Player p = Bukkit.getPlayer(b.player);
        if (p != null) {
            notifyRated(p, copy);
            payIfLive(p);
        }
        return null;
    }

    /** Als behoben markieren (Belohnung bleibt). */
    public String fixed(int id, String reviewer) {
        BountyStore.Bug copy;
        synchronized (this) {
            BountyStore.Bug b = bugs.get(id);
            if (b == null) return "Bug #" + id + " gibt es nicht.";
            if (b.status.equals("offen")) return "Bug #" + id + " ist noch nicht bewertet.";
            // Doppelte und abgelehnte Meldungen bleiben, was sie sind: nur als erledigt abhaken (wurden sonst zu Funden)
            boolean noFind = b.status.equals("doppelt") || b.status.equals("abgelehnt");
            if (!noFind) {
                b.status = "behoben";
                b.notified = false;
            }
            b.work = "erledigt";
            b.reviewer = reviewer;
            copy = b.copy();
        }
        io.execute(() -> run(() -> store.updateBug(copy)));
        Player p = Bukkit.getPlayer(copy.player);
        if (p != null && copy.status.equals("behoben")) notifyRated(p, copy);
        return null;
    }

    /** Gutschrift von Hand (z. B. für einen sehr guten Vorschlag) oder fürs Feedback-Formular. */
    public void credit(UUID player, String name, long amount, String reason) {
        if (amount <= 0) return;
        BountyStore.Credit c = new BountyStore.Credit();
        c.player = player;
        c.name = name;
        c.amount = amount;
        c.reason = cut(reason, 200);
        c.created = System.currentTimeMillis();
        synchronized (this) {
            credits.add(c);
        }
        io.execute(() -> run(() -> {
            int cid = store.insertCredit(c);
            synchronized (BugBounty.this) {
                c.id = cid;
            }
        }));
        Player p = Bukkit.getPlayer(player);
        if (p != null) payIfLive(p);
    }

    private void notifyRated(Player p, BountyStore.Bug b) {
        Severity s = Severity.of(b.severity);
        String line;
        if (b.status.equals("behoben")) {
            line = "<green>Bug #" + b.id + " ist behoben. Danke für den Fund!";
        } else if (s == Severity.ABGELEHNT) {
            line = "<gray>Bug #" + b.id + " wurde geprüft: kein Bug." + (b.note.isEmpty() ? "" : " <dark_gray>(" + Msg.escape(b.note) + ")");
        } else {
            line = "<white>Bug #" + b.id + " bewertet: <" + (s == null ? "white" : s.color) + "><b>" + (s == null ? b.severity : s.label) + "</b>"
                    + (b.reward > 0 ? " <light_purple>+" + b.reward + " Juwelen" + (b.bonus > 0 ? " <gray>(davon " + b.bonus + " Aufgabenbereich)" : "")
                    + (live() ? "" : " <gray>zum offiziellen Start") : "")
                    + (b.note.isEmpty() ? "" : " <dark_gray>(" + Msg.escape(b.note) + ")");
        }
        Msg.send(p, PREFIX + line + " <click:run_command:'/bug'><yellow>[Meine Bugs]</click>");
        Sfx.play(plugin, p, b.reward > 0 ? Sfx.Kind.SUCCESS : Sfx.Kind.CLICK);
        synchronized (this) {
            BountyStore.Bug live = bugs.get(b.id);
            if (live != null) live.notified = true;
        }
        BountyStore.Bug copy = b.copy();
        copy.notified = true;
        io.execute(() -> run(() -> store.updateBug(copy)));
    }

    // =================================================================================================================
    // Offizieller Start und Auszahlung
    // =================================================================================================================

    public boolean live() {
        return "live".equals(meta.get("phase"));
    }

    public long startedAt() {
        try {
            return Long.parseLong(meta.getOrDefault("start", "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Geplanter Start aus beta.offizieller-start („2027-01-10 18:00“), sonst null. */
    public LocalDateTime scheduled() {
        String s = plugin.getConfig().getString("beta.offizieller-start", "");
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDateTime.parse(s.strip(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        } catch (Exception e) {
            return null;
        }
    }

    private void checkSchedule() {
        LocalDateTime at = scheduled();
        if (at != null && !live() && !LocalDateTime.now().isBefore(at)) start("Zeitplan");
    }

    /** Offizieller Start: ab jetzt werden alle Gutschriften ausgezahlt (sofort für alle online, sonst beim Einloggen). */
    public void start(String by) {
        if (live()) return;
        long now = System.currentTimeMillis();
        meta.put("phase", "live");
        meta.put("start", String.valueOf(now));
        io.execute(() -> run(() -> {
            store.setMeta("phase", "live");
            store.setMeta("start", String.valueOf(now));
        }));
        plugin.getLogger().info("Bug-Belohnungen: offizieller Start (" + by + "), Gutschriften werden ausgezahlt.");
        webhook("🚀 Offizieller Start: Beta-Belohnungen werden jetzt ausgezahlt.");
        // Top 3 der Bug-Jäger zum Start festhalten (bekommen Epic Tester + Geld, siehe BetaAwards)
        StringBuilder top = new StringBuilder();
        for (Map.Entry<UUID, long[]> e : top(3)) top.append(top.length() == 0 ? "" : ",").append(e.getKey());
        setMeta("top3", top.toString());
        for (Player p : Bukkit.getOnlinePlayers()) payIfLive(p);
    }

    /** Zurück in die Beta (nur zum Testen; Auszahlungen bleiben bezahlt). */
    public void stop() {
        meta.put("phase", "beta");
        io.execute(() -> run(() -> store.setMeta("phase", "beta")));
    }

    /** Nach dem Start: offene Gutschriften des Spielers auszahlen (Datenbank markiert sie zuerst als bezahlt). */
    public void payIfLive(Player p) {
        if (live()) BetaAwards.grant(plugin, this, p);
        if (!live() || !paying.add(p.getUniqueId())) return;
        UUID id = p.getUniqueId();
        io.execute(() -> {
            List<BountyStore.Credit> got;
            try {
                got = store.claim(id, System.currentTimeMillis());
            } catch (Exception e) {
                plugin.getLogger().warning("Bug-Belohnungen: Auszahlung für " + p.getName() + " fehlgeschlagen: " + e.getMessage());
                paying.remove(id);
                return;
            }
            Runnable book = () -> {
                paying.remove(id);
                if (got.isEmpty()) return;
                long sum = 0;
                synchronized (this) {
                    for (BountyStore.Credit g : got) {
                        sum += g.amount;
                        for (BountyStore.Credit c : credits) if (c.id == g.id) c.paid = g.paid;
                    }
                }
                plugin.jewels().add(id, sum);
                plugin.getLogger().info("Bug-Belohnungen: " + p.getName() + " +" + sum + " Juwelen (" + got.size() + " Gutschriften)");
                if (!p.isOnline()) return;
                Sfx.play(plugin, p, Sfx.Kind.EPIC);
                p.showTitle(Title.title(Msg.parse("<b><gradient:#7CF5FF:#FFD25A>+" + sum + " JUWELEN</gradient></b>"),
                        Component.text("Danke fürs Testen in der Beta!", NamedTextColor.GRAY),
                        Title.Times.times(java.time.Duration.ofMillis(200), java.time.Duration.ofMillis(3500), java.time.Duration.ofMillis(600))));
                Msg.send(p, PREFIX + "<white>Deine Beta-Belohnung ist da: <light_purple>+" + sum + " Juwelen <gray>(" + got.size()
                        + (got.size() == 1 ? " Gutschrift" : " Gutschriften") + "). Danke fürs Testen!");
            };
            try {
                Bukkit.getScheduler().runTask(plugin, book);
            } catch (org.bukkit.plugin.IllegalPluginAccessException stopping) {
                // Server stoppt gerade: die Gutschriften sind in der Datenbank schon als bezahlt vermerkt, also die
                // Juwelen jetzt direkt buchen (sonst wären sie für immer weg); Titel und Meldung entfallen
                long sum = 0;
                for (BountyStore.Credit g : got) sum += g.amount;
                if (sum > 0) plugin.jewels().add(id, sum);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            List<BountyStore.Bug> unseen = new ArrayList<>();
            synchronized (this) {
                for (BountyStore.Bug b : bugs.values()) if (b.player.equals(p.getUniqueId()) && !b.notified) unseen.add(b.copy());
            }
            for (BountyStore.Bug b : unseen) notifyRated(p, b);
            payIfLive(p);
        }, 100L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        lastCommands.remove(e.getPlayer().getUniqueId());
        if (plugin.bugScreen() != null) plugin.bugScreen().forget(e.getPlayer().getUniqueId());
    }

    // =================================================================================================================
    // Discord (optional)
    // =================================================================================================================

    private void webhook(String text) {
        String url = plugin.getConfig().getString("beta.discord-webhook", "");
        if (url == null || url.isBlank() || !url.startsWith("https://")) return;
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("content", cut(text, 1900));
        o.addProperty("username", "Kuby Beta");
        // eigener Faden: auf dem Datenbank-Faden hielt ein langsames Discord Schreiben und Auszahlungen auf
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url.strip()))
                        .timeout(java.time.Duration.ofSeconds(8)).header("Content-Type", "application/json")
                        .POST(java.net.http.HttpRequest.BodyPublishers.ofString(o.toString())).build();
                client.send(req, java.net.http.HttpResponse.BodyHandlers.discarding());
            } catch (Exception ex) {
                plugin.getLogger().fine("Discord-Webhook: " + ex.getMessage());
            }
        });
    }

    // =================================================================================================================
    // Export und Selbsttest
    // =================================================================================================================

    /** CSV-Teil für /kp beta export: Bugs mit Bewertung und die Summen je Spieler. */
    public synchronized void exportCsv(java.io.PrintWriter w, java.text.SimpleDateFormat df) {
        w.println("Bug;Spieler;Zeit;Modus;Bereich;Ort;Art;Text;Status;Stufe;Juwelen;davon Bonus;Doppelt zu;Notiz;Diagnose");
        for (BountyStore.Bug b : bugs.values()) {
            w.println(b.id + ";" + csv(b.name) + ";" + df.format(new java.util.Date(b.created)) + ";" + csv(b.mode) + ";" + csv(areaLabel(b.area)) + ";"
                    + csv(b.where) + ";" + csv(Category.labelOf(b.category)) + ";" + csv(b.text) + ";" + b.status + ";" + b.severity + ";" + b.reward + ";" + b.bonus + ";"
                    + (b.dupOf > 0 ? b.dupOf : "") + ";" + csv(b.note) + ";" + csv(b.diag));
        }
        w.println();
        w.println("Spieler;Offen (Juwelen);Ausgezahlt (Juwelen);Bestätigte Bugs");
        for (Map.Entry<UUID, long[]> e : totals()) {
            w.println(csv(nameOf(e.getKey())) + ";" + e.getValue()[0] + ";" + e.getValue()[1] + ";" + e.getValue()[2]);
        }
    }

    private static String csv(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\"";
    }

    static String cut(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    /**
     * Selbsttest mit einer eigenen Datenbank im Datenordner (wird danach gelöscht): Melden, Bewerten, Deckel je Spieler,
     * Neu-Bewerten, Auszahlung nur einmal. Gibt Fehler zurück (leer = alles gut) und als erstes die Art der Datenbank.
     */
    public static List<String> selfTest(File dir) {
        List<String> err = new ArrayList<>();
        File db = new File(dir, "selftest-bugs.db");
        BountyStore s;
        String kind;
        try {
            s = BountyStore.Sql.sqlite(db);
            kind = "SQLite";
        } catch (Throwable e) {
            s = new BountyStore.Yaml(new File(dir, "selftest-bugs.yml"));
            kind = "Datei (kein SQLite-Treiber: " + e.getClass().getSimpleName() + ")";
        }
        err.add(kind);
        try (BountyStore st = s) {
            UUID a = UUID.fromString("00000000-0000-0000-0000-00000000beef");
            BountyStore.Bug b = new BountyStore.Bug();
            b.player = a;
            b.name = "Test";
            b.created = 1;
            b.text = "Kiste dupliziert Items beim Schließen";
            int id = st.insertBug(b);
            if (id <= 0) err.add("keine Bug-ID");
            b.id = id;
            b.status = "bestaetigt";
            b.severity = "deep";
            b.reward = 1300;
            b.area = "survival";
            b.bonus = 300;
            b.work = "arbeit";
            b.category = "Kistenfehler";
            st.updateBug(b);
            BountyStore.Bug back = st.loadBugs().stream().filter(x -> x.id == id).findFirst().orElse(null);
            if (back == null || !back.severity.equals("deep") || back.reward != 1300) err.add("Bewertung nicht gespeichert");
            if (back != null && (!back.area.equals("survival") || back.bonus != 300)) err.add("Bereich/Bonus nicht gespeichert");
            if (back != null && (!back.work.equals("arbeit") || !back.category.equals("Kistenfehler"))) err.add("Stand/eigene Kategorie nicht gespeichert");
            BountyStore.Credit c = new BountyStore.Credit();
            c.player = a;
            c.name = "Test";
            c.amount = 500;
            c.bugId = id;
            c.reason = "Bug";
            c.id = st.insertCredit(c);
            c.amount = 200;
            st.updateCredit(c);
            long sum = st.loadCredits().stream().filter(x -> x.player.equals(a) && x.paid == 0).mapToLong(x -> x.amount).sum();
            if (sum != 200) err.add("Gutschrift nicht geändert (" + sum + ")");
            List<BountyStore.Credit> first = st.claim(a, 10), second = st.claim(a, 11);
            if (first.size() != 1 || first.get(0).amount != 200) err.add("Auszahlung falsch (" + first.size() + ")");
            if (!second.isEmpty()) err.add("doppelt ausgezahlt");
            c.amount = 999;
            st.updateCredit(c);
            if (st.loadCredits().stream().anyMatch(x -> x.amount == 999)) err.add("bezahlte Gutschrift geändert");
            st.setMeta("phase", "live");
            if (!"live".equals(st.loadMeta().get("phase"))) err.add("Meta nicht gespeichert");
        } catch (Exception e) {
            err.add("Fehler: " + e);
        } finally {
            for (String n : new String[]{"selftest-bugs.db", "selftest-bugs.db-wal", "selftest-bugs.db-shm", "selftest-bugs.yml"}) {
                new File(dir, n).delete();
            }
        }
        if (Severity.of("kritisch") != Severity.DEEP || Severity.of("Deep Exploit") != Severity.DEEP || Severity.of("gefährlich") != Severity.GEFAEHRLICH)
            err.add("Stufen-Namen werden nicht erkannt");
        if (Severity.NORMAL.def != 100 || Severity.SCHAEDLICH.def != 300 || Severity.GEFAEHRLICH.def != 550 || Severity.DEEP.def != 1000
                || Severity.BESONDERS.def != 2000) err.add("Stufen passen nicht zum Text an die Tester");
        if (similarScore("Die Kiste dupliziert Items beim Schließen", "Kiste dupliziert Items wenn man sie schließt") < 0.3) err.add("Ähnlichkeit erkennt Doppelfund nicht");
        return err;
    }

    static double similarScore(String x, String y) {
        Set<String> a = words(x), b = words(y);
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0 : (double) inter.size() / union.size();
    }
}
