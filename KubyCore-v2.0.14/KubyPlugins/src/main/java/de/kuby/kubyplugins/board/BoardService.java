package de.kuby.kubyplugins.board;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.bedrock.Bedrock;
import de.kuby.kubyplugins.board.BoardLayout.Box;
import de.kuby.kubyplugins.board.BoardLayout.Kind;
import de.kuby.kubyplugins.board.BoardLayout.Line;
import de.kuby.kubyplugins.board.BoardLayout.Own;
import de.kuby.kubyplugins.board.BoardLayout.Txt;
import de.kuby.kubyplugins.service.LuckPermsSetup;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.StatsService;
import de.kuby.kubyplugins.service.TeamService;
import de.kuby.kubyplugins.staff.RankAdmin;
import de.kuby.kubyplugins.ui.FineTune;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ranglisten-Tafeln in der Welt: Spielzeit, Trophäen, Teams (Luca 23.12.2026). Aufstellen mit {@code /kp tafel}, gespeichert
 * in {@code tafeln.yml}.
 *
 * <p>Die Anzeigen stehen nur, solange jemand in der Nähe ist, und werden nie in der Welt gespeichert: nach Neustart oder
 * Absturz bleibt nichts doppelt stehen. Fläche und Rahmen sehen alle gleich; Titel gibt es je Sprache, jede aufgeschlagene
 * Seite einmal (alle Leser derselben Seite teilen sie sich), nur der eigene Platz ist je Spieler eine eigene Anzeige.
 *
 * <p>Der Client zeichnet eine Text-Anzeige nur von vorn. Wer hinter einer Tafel steht, bekommt darum ihre Rückseite: eine
 * zweite, um 180 Grad gedrehte Tafel am selben Ort (Luca 24.12.2026).
 */
public final class BoardService implements Listener {

    /** Blöcke je Schriftpixel bei Größe 1. */
    static final double PX = 0.025;
    /** Abstand der Ebenen nach vorn (Blöcke). */
    private static final double LAYER = 0.012;
    private static final double SIZE = 0.8, CLICK = 12;
    private static final int TEXT_Z = 4;

    /** Eine aufgestellte Tafel: Mitte der Unterkante, Blickrichtung, Größe. */
    static final class Board {
        final String id;
        final Kind kind;
        String world;
        double x, y, z, size;
        float yaw;
        // nur solange jemand in der Nähe ist:
        final List<Entity> shared = new ArrayList<>();
        final Map<String, Layer> layers = new HashMap<>();
        final Map<UUID, View> views = new HashMap<>();
        TextDisplay bar;
        boolean paged;
        final TextDisplay[] hover = new TextDisplay[2];
        /** Rückseite: dieselbe Tafel andersherum, nur solange jemand dahinter steht. */
        Board back;
        /** Wie oft hintereinander ein naher Spieler die Anzeigen nicht bekommen hat, und wie oft deshalb neu gebaut wurde. */
        int blind, rebuilt;
        /** Seite, mit der ein Spieler hier anfängt, der gerade um die Tafel herumgegangen ist. */
        final Map<UUID, Integer> from = new HashMap<>();

        Board(String id, Kind kind) {
            this.id = id;
            this.kind = kind;
        }

        boolean up() {
            return !shared.isEmpty();
        }
    }

    /** Anzeigen, die sich mehrere Spieler teilen (Titel einer Sprache, eine Seite). */
    private static final class Layer {
        final List<TextDisplay> parts = new ArrayList<>();
        final Set<UUID> viewers = new HashSet<>();
    }

    /** Was ein Spieler an einer Tafel gerade sieht. */
    private static final class View {
        int page;
        boolean en, gfx, bedrock;
        String head, list;
        TextDisplay own;
        int hover;
    }

    private final KubyPlugins plugin;
    private final File file;
    private final NamespacedKey tag;
    private final Map<String, Board> boards = new LinkedHashMap<>();
    private final Map<Kind, BoardData> data = new EnumMap<>(Kind.class);
    private final Map<UUID, String> teamOf = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, String> ranks = new HashMap<>();
    private final Map<UUID, Long> rankAsked = new HashMap<>();
    private final Map<UUID, Long> lastClick = new HashMap<>();
    private final Map<UUID, String> selected = new HashMap<>();
    private final RankAdmin lp;
    /** Anordnung aller Tafeln zusammen; null, solange noch keine gemerkt ist. */
    private BoardArrange arrange;
    private long loadedAt;
    private boolean dirty;
    private int ticks;

    public BoardService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "tafeln.yml");
        this.tag = new NamespacedKey(plugin, "tafel");
        this.lp = new RankAdmin(plugin, null);
        for (Kind k : Kind.values()) data.put(k, BoardData.EMPTY);
        load();
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 60L, 4L);
    }

    // =================================================================================================================
    // Datei
    // =================================================================================================================

    private void load() {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection o = yml.getConfigurationSection("anordnung");
        if (o != null && o.getString("welt") != null) {
            arrange = new BoardArrange(o.getString("welt"), o.getDouble("x"), o.getDouble("y"), o.getDouble("z"), o.getDouble("blick"),
                    "reihe".equals(o.getString("form")), o.getDouble("radius", 6.5), o.getDouble("abstand", 0.5), o.getDouble("groesse", SIZE));
        }
        ConfigurationSection all = yml.getConfigurationSection("tafeln");
        if (all == null) return;
        for (String id : all.getKeys(false)) {
            Kind k = Kind.of(all.getString(id + ".art", ""));
            String w = all.getString(id + ".welt");
            if (k == null || w == null) {
                plugin.getLogger().warning("tafeln.yml: Tafel „" + id + "“ ohne gültige Art oder Welt, übersprungen");
                continue;
            }
            Board b = new Board(id, k);
            b.world = w;
            b.x = all.getDouble(id + ".x");
            b.y = all.getDouble(id + ".y");
            b.z = all.getDouble(id + ".z");
            b.yaw = (float) all.getDouble(id + ".drehung");
            b.size = clampSize(all.getDouble(id + ".groesse", SIZE));
            boards.put(id, b);
        }
    }

    private void save() {
        YamlConfiguration yml = new YamlConfiguration();
        if (arrange != null) {
            yml.set("anordnung.form", arrange.row() ? "reihe" : "halbkreis");
            yml.set("anordnung.welt", arrange.world());
            yml.set("anordnung.x", round(arrange.x()));
            yml.set("anordnung.y", round(arrange.y()));
            yml.set("anordnung.z", round(arrange.z()));
            yml.set("anordnung.blick", round(arrange.yaw()));
            yml.set("anordnung.radius", round(arrange.radius()));
            yml.set("anordnung.abstand", round(arrange.gap()));
            yml.set("anordnung.groesse", round(arrange.size()));
        }
        for (Board b : boards.values()) {
            String p = "tafeln." + b.id + ".";
            yml.set(p + "art", b.kind.id);
            yml.set(p + "welt", b.world);
            yml.set(p + "x", round(b.x));
            yml.set(p + "y", round(b.y));
            yml.set(p + "z", round(b.z));
            yml.set(p + "drehung", round(b.yaw));
            yml.set(p + "groesse", round(b.size));
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("tafeln.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }

    private static double clampSize(double s) {
        return Math.max(0.3, Math.min(2, s));
    }

    // =================================================================================================================
    // Daten
    // =================================================================================================================

    private int places(Kind k) {
        return Math.max(1, Math.min(1000, plugin.getConfig().getInt("tafeln.plaetze." + k.id, k.places)));
    }

    private boolean paged(Kind k) {
        return places(k) > BoardLayout.ROWS;
    }

    private long interval() {
        return Math.max(10, plugin.getConfig().getInt("tafeln.aktualisieren-sekunden", 60)) * 1000L;
    }

    private void reload() {
        loadedAt = System.currentTimeMillis();
        List<BoardData.Entry> time = new ArrayList<>();
        plugin.playtime().allMinutes().forEach((id, m) -> {
            if (m > 0) time.add(new BoardData.Entry(id.toString(), m, 0));
        });
        time.sort(ORDER);
        data.put(Kind.SPIELZEIT, new BoardData(time));

        // gleiche Reihenfolge wie /ranking, auch bei Gleichstand
        List<BoardData.Entry> cups = new ArrayList<>();
        Map<UUID, Integer> cupOf = new HashMap<>();
        for (Map.Entry<UUID, StatsService.Stats> e : plugin.stats().topTrophies(Integer.MAX_VALUE)) {
            cups.add(new BoardData.Entry(e.getKey().toString(), e.getValue().trophies, 0));
            cupOf.put(e.getKey(), e.getValue().trophies);
        }
        data.put(Kind.TROPHAEEN, new BoardData(cups));

        // Trophäen gibt es nur im SMP: also die SMP-Teams, Summe aller Mitglieder
        List<BoardData.Entry> teams = new ArrayList<>();
        teamOf.clear();
        for (TeamService.Team t : plugin.teams().all()) {
            if (!ModeService.SMP.equals(t.mode())) continue;
            long sum = 0;
            for (UUID m : t.members()) {
                sum += cupOf.getOrDefault(m, 0);
                teamOf.put(m, t.name());
            }
            teams.add(new BoardData.Entry(t.name(), sum, t.members().size()));
        }
        teams.sort(ORDER);
        data.put(Kind.TEAMS, new BoardData(teams));
        for (Player p : Bukkit.getOnlinePlayers()) {
            names.put(p.getUniqueId(), p.getName());
            ranks.put(p.getUniqueId(), plugin.tabList().rank(p).id());
        }
        dirty = true;
    }

    private static final Comparator<BoardData.Entry> ORDER = Comparator.comparingLong(BoardData.Entry::value).reversed()
            .thenComparing(BoardData.Entry::key);

    /** Name eines Spielers; einmal nachgesehen, dann gemerkt (Offline-Namen liest Bukkit sonst jedes Mal von der Platte). */
    private String name(UUID id) {
        String n = names.get(id);
        if (n == null) {
            n = Bukkit.getOfflinePlayer(id).getName();
            if (n == null) n = "Unbekannt";
            names.put(id, n);
        }
        return n;
    }

    /** Rang eines Spielers; für Offline-Spieler fragt LuckPerms im Hintergrund nach, bis dahin „mitglied“. */
    private String rank(UUID id) {
        long now = System.currentTimeMillis();
        Long asked = rankAsked.get(id);
        if ((asked == null || now - asked > 10 * 60_000L) && Bukkit.getPlayer(id) == null
                && Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            rankAsked.put(id, now);
            lp.load(id).whenComplete((groups, err) -> {
                if (groups == null || !plugin.isEnabled()) return;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    String r = top(groups, plugin.luckPerms().groups(), Instant.now());
                    if (!r.equals(ranks.put(id, r))) dirty = true;
                });
            });
        }
        return ranks.getOrDefault(id, "mitglied");
    }

    /** Höchste noch gültige Gruppe nach Gewicht, wie in der Tabliste. */
    static String top(List<RankAdmin.Member> mine, List<LuckPermsSetup.Group> groups, Instant now) {
        String best = "mitglied";
        int weight = Integer.MIN_VALUE;
        for (RankAdmin.Member m : mine) {
            if (m.expiry() != null && m.expiry().isBefore(now)) continue;
            for (LuckPermsSetup.Group g : groups) {
                if (g.name().equals(m.group()) && g.weight() > weight) {
                    best = g.name();
                    weight = g.weight();
                }
            }
        }
        return best;
    }

    private Line line(Kind k, BoardData d, BoardData.Entry e) {
        if (k == Kind.TEAMS) return new Line(d.place(e.key()), e.key(), null, e.value(), e.members());
        UUID id = UUID.fromString(e.key());
        return new Line(d.place(e.key()), name(id), rank(id), e.value(), 0);
    }

    private List<Line> lines(Kind k, int page) {
        BoardData d = data.get(k);
        List<Line> out = new ArrayList<>();
        for (BoardData.Entry e : d.page(page, places(k))) out.add(line(k, d, e));
        return out;
    }

    private Own own(Kind k, UUID id) {
        BoardData d = data.get(k);
        String key = k == Kind.TEAMS ? teamOf.get(id) : id.toString();
        BoardData.Entry e = d.get(key);
        return e == null ? new Own(null, 0, 0) : new Own(line(k, d, e), d.gap(key), d.target(key));
    }

    // =================================================================================================================
    // Takt
    // =================================================================================================================

    private void tick() {
        ticks++;
        if (boards.isEmpty()) return;
        boolean on = plugin.getConfig().getBoolean("tafeln.aktiv", true);
        double range = Math.max(8, Math.min(96, plugin.getConfig().getDouble("tafeln.reichweite", 48)));
        boolean seen = false;
        Map<Board, List<Player>> near = new LinkedHashMap<>();
        for (Board b : boards.values()) {
            List<Player> ps = new ArrayList<>(), behind = new ArrayList<>();
            World w = on ? Bukkit.getWorld(b.world) : null;
            if (w != null && w.isChunkLoaded((int) Math.floor(b.x) >> 4, (int) Math.floor(b.z) >> 4)) {
                for (Player p : w.getPlayers()) {
                    // etwas Spielraum beim Weggehen, damit es an der Grenze nicht flackert
                    UUID id = p.getUniqueId();
                    View front = b.views.get(id), rear = b.back == null ? null : b.back.views.get(id);
                    double r = range + (front != null || rear != null ? 4 : 0);
                    if (p.getLocation().distanceSquared(new Location(w, b.x, b.y, b.z)) > r * r) continue;
                    // Nach Teleport oder Betreten ist der Spieler oft eher da als der Chunk bei ihm. Anzeigen, die davor
                    // gezeigt werden, kommen manchmal nie an: warten, bis der Chunk geschickt ist
                    if (!p.isChunkSent(Chunk.getChunkKey((int) Math.floor(b.x) >> 4, (int) Math.floor(b.z) >> 4))) continue;
                    // Bedrock-Text dreht sich immer zum Spieler, da gibt es kein Hinten
                    boolean hind = !Bedrock.is(p) && behind(b, p.getEyeLocation(), rear != null);
                    (hind ? behind : ps).add(p);
                    if (hind && front != null) back(b).from.put(id, front.page);
                    if (!hind && rear != null) b.from.put(id, rear.page);
                }
            }
            near.put(b, ps);
            if (!behind.isEmpty() || b.back != null) near.put(back(b), behind);
            seen |= !ps.isEmpty() || !behind.isEmpty();
        }
        if (seen && System.currentTimeMillis() - loadedAt >= interval()) reload();
        boolean refresh = dirty;
        dirty = false;
        for (Map.Entry<Board, List<Player>> e : near.entrySet()) update(e.getKey(), e.getValue(), refresh);
    }

    /** Steht das Auge hinter der Tafel? Etwas Spielraum, damit es genau auf der Kante nicht hin und her springt. */
    static boolean behind(Board b, Location eye, boolean now) {
        double yaw = Math.toRadians(b.yaw), front = -Math.sin(yaw) * (eye.getX() - b.x) + Math.cos(yaw) * (eye.getZ() - b.z);
        return front < (now ? 0.05 : -0.05);
    }

    private static Board back(Board b) {
        if (b.back == null) {
            Board x = new Board(b.id, b.kind);
            x.world = b.world;
            x.x = b.x;
            x.y = b.y;
            x.z = b.z;
            x.size = b.size;
            x.yaw = Location.normalizeYaw(b.yaw + 180);
            b.back = x;
        }
        return b.back;
    }

    /** Alle Vorder- und Rückseiten. */
    private List<Board> sides() {
        List<Board> out = new ArrayList<>(boards.values());
        for (Board b : boards.values()) if (b.back != null) out.add(b.back);
        return out;
    }

    private void update(Board b, List<Player> ps, boolean refresh) {
        if (b.up() && (ps.isEmpty() || !b.shared.get(0).isValid() || b.paged != paged(b.kind))) clear(b);
        if (ps.isEmpty()) return;
        if (!b.up()) build(b);
        Set<UUID> here = new HashSet<>();
        for (Player p : ps) here.add(p.getUniqueId());
        for (UUID id : new ArrayList<>(b.views.keySet())) if (!here.contains(id)) leave(b, id);
        if (refresh) refresh(b);
        for (Player p : ps) {
            show(b, p, refresh);
            hover(b, p);
        }
        if (ticks % 5 != 0) return;
        bar(b);
        if (!blind(b, ps)) {
            b.blind = b.rebuilt = 0;
        } else if (++b.blind >= 3 && b.rebuilt < 3) {
            plugin.getLogger().warning("Tafel „" + b.id + "“ kam bei einem Spieler nicht an und wird neu aufgebaut");
            b.blind = 0;
            b.rebuilt++;
            Map<UUID, Integer> pages = new HashMap<>();
            b.views.forEach((id, v) -> pages.put(id, v.page));
            clear(b);
            b.from.putAll(pages);
        }
    }

    /** Steht ein Java-Spieler direkt davor, dem der Server die Tafel nicht geschickt hat? */
    private boolean blind(Board b, List<Player> ps) {
        for (Player p : ps) {
            View v = b.views.get(p.getUniqueId());
            if (v != null && !v.bedrock && p.getLocation().distanceSquared(base(b)) < 16 * 16 && !b.shared.get(0).isTrackedBy(p)) return true;
        }
        return false;
    }

    /** Titel, Seite und eigenen Platz passend zu Sprache, Pack und Seite zeigen. */
    private void show(Board b, Player p, boolean refresh) {
        UUID id = p.getUniqueId();
        View v = b.views.get(id);
        boolean en = I18n.english(p), bed = Bedrock.is(p), gfx = !bed && plugin.uiPack().javaPack(p);
        boolean fresh = v == null || v.bedrock != bed;
        if (fresh) {
            if (v != null) leave(b, id);
            v = new View();
            v.bedrock = bed;
            v.page = b.from.getOrDefault(id, 0);
            b.from.remove(id);
            b.views.put(id, v);
            if (!bed) for (Entity e : b.shared) if (e instanceof TextDisplay) p.showEntity(plugin, e);
        }
        boolean changed = fresh || v.en != en || v.gfx != gfx;
        v.en = en;
        v.gfx = gfx;
        BoardData d = data.get(b.kind);
        int places = places(b.kind), pages = d.pages(places);
        if (v.page >= pages) {
            v.page = pages - 1;
            changed = true;
        }
        if (bed) {
            if (changed || refresh || v.own == null) {
                Component c = BoardLayout.bedrock(b.kind, places, lines(b.kind, v.page), v.page, pages, own(b.kind, id), en);
                if (v.own == null) {
                    v.own = bedrockText(b);
                    p.showEntity(plugin, v.own);
                }
                v.own.text(c);
            }
            return;
        }
        String head = "head|" + en + "|" + gfx, list = "page|" + en + "|" + gfx + "|" + v.page;
        v.head = swap(b, p, v.head, head, () -> BoardLayout.head(b.kind, places, en, gfx));
        int page = v.page;
        v.list = swap(b, p, v.list, list, () -> List.of(pageText(b.kind, page, en, gfx)));
        if (changed || refresh) {
            Txt t = BoardLayout.own(b.kind, own(b.kind, id), paged(b.kind), en, gfx);
            if (v.own == null) {
                v.own = text(b, t);
                p.showEntity(plugin, v.own);
            } else {
                place(b, v.own, t);
            }
        }
    }

    private Txt pageText(Kind k, int page, boolean en, boolean gfx) {
        return BoardLayout.page(k, lines(k, page), page, data.get(k).pages(places(k)), paged(k), en, gfx);
    }

    /** Von einer geteilten Anzeige zur anderen wechseln; ungenutzte verschwinden. */
    private String swap(Board b, Player p, String before, String now, java.util.function.Supplier<List<Txt>> make) {
        if (now.equals(before)) return now;
        Layer l = b.layers.get(now);
        if (l == null) {
            l = new Layer();
            for (Txt t : make.get()) l.parts.add(text(b, t));
            b.layers.put(now, l);
        }
        l.viewers.add(p.getUniqueId());
        for (TextDisplay d : l.parts) p.showEntity(plugin, d);
        drop(b, p.getUniqueId(), before);
        return now;
    }

    private void drop(Board b, UUID id, String key) {
        Layer l = key == null ? null : b.layers.get(key);
        if (l == null) return;
        l.viewers.remove(id);
        if (l.viewers.isEmpty()) {
            for (TextDisplay d : l.parts) d.remove();
            b.layers.remove(key);
            return;
        }
        Player p = Bukkit.getPlayer(id);
        if (p != null) for (TextDisplay d : l.parts) p.hideEntity(plugin, d);
    }

    /** Neue Werte in die offenen Seiten schreiben (der Client bekommt nur, was sich geändert hat). */
    private void refresh(Board b) {
        int pages = data.get(b.kind).pages(places(b.kind));
        for (Map.Entry<String, Layer> e : b.layers.entrySet()) {
            String[] k = e.getKey().split("\\|");
            if (!k[0].equals("page")) continue;
            int page = Integer.parseInt(k[3]);
            if (page < pages) place(b, e.getValue().parts.get(0), pageText(b.kind, page, Boolean.parseBoolean(k[1]), Boolean.parseBoolean(k[2])));
        }
    }

    private void leave(Board b, UUID id) {
        View v = b.views.remove(id);
        if (v == null) return;
        if (v.own != null) v.own.remove();
        drop(b, id, v.head);
        drop(b, id, v.list);
        Player p = Bukkit.getPlayer(id);
        if (p != null) for (Entity e : b.shared) p.hideEntity(plugin, e);
        if (p != null) for (TextDisplay h : b.hover) if (h != null) p.hideEntity(plugin, h);
    }

    private void hover(Board b, Player p) {
        View v = b.views.get(p.getUniqueId());
        if (v == null || v.bedrock || !paged(b.kind)) return;
        int h = 0;
        double[] at = aim(b, p, CLICK);
        if (at != null) h = BoardLayout.hit(at[0], at[1]);
        if (h != 0 && !can(b, v, h)) h = 0;
        if (h == v.hover) return;
        if (v.hover != 0) p.hideEntity(plugin, b.hover[v.hover > 0 ? 1 : 0]);
        if (h != 0) p.showEntity(plugin, b.hover[h > 0 ? 1 : 0]);
        v.hover = h;
    }

    private boolean can(Board b, View v, int dir) {
        int to = v.page + dir;
        return to >= 0 && to < data.get(b.kind).pages(places(b.kind));
    }

    private void bar(Board b) {
        if (b.bar == null || !b.bar.isValid()) return;
        // der Balken wächst jede Sekunde ein Stück; beim Zurückspringen ohne Bewegung
        double part = (System.currentTimeMillis() - loadedAt) / (double) interval();
        Transformation t = transform(b, BoardLayout.bar(part));
        Transformation old = b.bar.getTransformation();
        if (old.equals(t)) return;
        b.bar.setInterpolationDuration(t.getScale().x() < old.getScale().x() ? 0 : 20);
        b.bar.setInterpolationDelay(0);
        b.bar.setTransformation(t);
    }

    // =================================================================================================================
    // Anzeigen
    // =================================================================================================================

    private Location base(Board b) {
        return new Location(Bukkit.getWorld(b.world), b.x, b.y, b.z, b.yaw, 0);
    }

    private void build(Board b) {
        b.paged = paged(b.kind);
        for (Box x : BoardLayout.boxes(b.kind, paged(b.kind))) b.shared.add(box(b, x));
        double part = (System.currentTimeMillis() - loadedAt) / (double) interval();
        Box first = BoardLayout.bar(part);
        b.bar = box(b, new Box(first.x(), first.y(), first.w(), first.h(), 0xFF000000 | b.kind.accent, first.z()));
        b.shared.add(b.bar);
        if (!paged(b.kind)) return;
        for (int s = 0; s < 2; s++) {
            boolean next = s == 1;
            b.hover[s] = box(b, BoardLayout.hover(b.kind, next));
            // Trefferflächen für den Rechtsklick (Luftklick rechts meldet der Client nicht). Sie sind immer gerade
            // ausgerichtet, darum mehrere kleine nebeneinander; welcher Knopf gemeint ist, entscheidet der Blick
            Box r = BoardLayout.button(next);
            double k = k(b), side = r.h() * k;
            int n = Math.max(1, (int) Math.ceil(r.w() / r.h()));
            for (int i = 0; i < n; i++) {
                Location at = point(b, r.x() + r.w() * (i + 0.5) / n, r.y() + r.h());
                b.shared.add(at.getWorld().spawn(at, Interaction.class, e -> {
                    e.setPersistent(false);
                    e.setInteractionWidth((float) side);
                    e.setInteractionHeight((float) side);
                    e.setResponsive(true);
                    e.getPersistentDataContainer().set(tag, PersistentDataType.STRING, b.id);
                }));
            }
        }
    }

    /** Beide Seiten abbauen, vor jeder Änderung an Ort, Drehung oder Größe. */
    private void down(Board b) {
        clear(b);
        if (b.back != null) clear(b.back);
        b.back = null;
    }

    private void clear(Board b) {
        for (UUID id : new ArrayList<>(b.views.keySet())) leave(b, id);
        for (Layer l : b.layers.values()) for (TextDisplay d : l.parts) d.remove();
        b.layers.clear();
        for (Entity e : b.shared) e.remove();
        b.shared.clear();
        for (TextDisplay h : b.hover) if (h != null) h.remove();
        Arrays.fill(b.hover, null);
        b.bar = null;
    }

    private static double k(Board b) {
        return PX * b.size;
    }

    /** Punkt der Tafel (Pixel) in der Welt. */
    private Location point(Board b, double px, double py) {
        double yaw = Math.toRadians(b.yaw), side = (px - BoardLayout.W / 2.0) * k(b);
        Location l = base(b).add(Math.cos(yaw) * side, (BoardLayout.height(paged(b.kind)) - py) * k(b), Math.sin(yaw) * side);
        l.setYaw(0);
        return l;
    }

    private TextDisplay spawn(Board b, Component text, Color bg, Transformation t) {
        Location at = base(b);
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setBillboard(Display.Billboard.FIXED);
            d.setAlignment(TextDisplay.TextAlignment.LEFT);
            d.setLineWidth(2000);
            d.setBackgroundColor(bg);
            d.setShadowed(bg.getAlpha() == 0);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setInterpolationDuration(0);
            d.setTransformation(t);
            d.text(text);
            d.getPersistentDataContainer().set(tag, PersistentDataType.STRING, b.id);
        });
    }

    /** Farbfläche: Hintergrund einer Anzeige mit einem Leerzeichen (5 x 10 Pixel, von 2 links bis 3 rechts der Mitte). */
    private TextDisplay box(Board b, Box x) {
        return spawn(b, Component.text(" "), Color.fromARGB(x.argb()), transform(b, x));
    }

    private Transformation transform(Board b, Box x) {
        double k = k(b), sx = x.w() / 5, sy = x.h() / 10;
        return transformation((x.x() + 2 * sx - BoardLayout.W / 2.0) * k, (BoardLayout.height(paged(b.kind)) - x.y() - x.h()) * k,
                x.z() * LAYER, sx * b.size, sy * b.size);
    }

    private Transformation transform(Board b, Txt t) {
        // der Client zeichnet Zeilen ab 1 - Breite/2 und (10 je Zeile - 1) über dem Ursprung
        double k = k(b), s = t.scale();
        return transformation((t.x() - BoardLayout.W / 2.0 + s * (t.width() / 2.0 - 1)) * k,
                (BoardLayout.height(paged(b.kind)) - t.y() - s * (10 * t.lines() - 1)) * k, TEXT_Z * LAYER, s * b.size, s * b.size);
    }

    private static Transformation transformation(double x, double y, double z, double sx, double sy) {
        return new Transformation(new Vector3f((float) x, (float) y, (float) z), new Quaternionf(),
                new Vector3f((float) sx, (float) sy, 1), new Quaternionf());
    }

    private TextDisplay text(Board b, Txt t) {
        return spawn(b, t.text(), Color.fromARGB(0, 0, 0, 0), transform(b, t));
    }

    private void place(Board b, TextDisplay d, Txt t) {
        d.text(t.text());
        Transformation n = transform(b, t);
        if (!d.getTransformation().equals(n)) d.setTransformation(n);
    }

    private TextDisplay bedrockText(Board b) {
        Location at = base(b).add(0, 0.6, 0);
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.setLineWidth(400);
            d.setShadowed(true);
            d.getPersistentDataContainer().set(tag, PersistentDataType.STRING, b.id);
        });
    }

    // =================================================================================================================
    // Klicks
    // =================================================================================================================

    /** Blickpunkt auf der Tafel in Pixeln, null wenn der Spieler nicht (von vorn, unverdeckt) darauf schaut. */
    private double[] aim(Board b, Player p, double reach) {
        Location eye = p.getEyeLocation();
        if (!eye.getWorld().getName().equals(b.world)) return null;
        double yaw = Math.toRadians(b.yaw);
        double[] at = ray(eye.getX() - b.x, eye.getY() - b.y, eye.getZ() - b.z, eye.getDirection(), yaw, k(b),
                BoardLayout.height(paged(b.kind)), reach);
        if (at == null || at[0] < 0 || at[0] > BoardLayout.W || at[1] < 0 || at[1] > BoardLayout.height(paged(b.kind))) return null;
        if (BoardLayout.hit(at[0], at[1]) == 0) return at;
        RayTraceResult wall = eye.getWorld().rayTraceBlocks(eye, eye.getDirection(), at[2], FluidCollisionMode.NEVER, true);
        return wall != null && wall.getHitBlock() != null && wall.getHitPosition().distance(eye.toVector()) < at[2] - 0.1 ? null : at;
    }

    /** Schnitt des Blicks mit der Tafel: Pixel x, Pixel y, Entfernung. dx/dy/dz = Auge von der Mitte der Unterkante aus. */
    static double[] ray(double dx, double dy, double dz, Vector dir, double yaw, double k, int height, double reach) {
        double nx = -Math.sin(yaw), nz = Math.cos(yaw);
        double toward = dir.getX() * nx + dir.getZ() * nz, dist = dx * nx + dz * nz;
        if (toward > -1e-4 || dist <= 0) return null;
        double t = dist / -toward;
        if (t > reach) return null;
        double hx = dx + dir.getX() * t, hy = dy + dir.getY() * t, hz = dz + dir.getZ() * t;
        return new double[]{(hx * Math.cos(yaw) + hz * Math.sin(yaw)) / k + BoardLayout.W / 2.0, height - hy / k, t};
    }

    @EventHandler
    public void onSwing(io.papermc.paper.event.player.PlayerArmSwingEvent e) {
        if (e.getHand() == EquipmentSlot.HAND) click(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Interaction) || !e.getRightClicked().getPersistentDataContainer().has(tag)) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND) click(e.getPlayer());
    }

    private void click(Player p) {
        Board hit = null;
        int dir = 0;
        double best = Double.MAX_VALUE;
        for (Board b : sides()) {
            View v = b.views.get(p.getUniqueId());
            if (v == null) continue;
            double[] at = aim(b, p, CLICK);
            if (at == null || at[2] >= best) continue;
            // Bedrock sieht keine Knöpfe: überall auf der Tafel antippen blättert weiter
            int h = v.bedrock ? 1 : BoardLayout.hit(at[0], at[1]);
            best = at[2];
            hit = h == 0 ? null : b;
            dir = h;
        }
        if (hit == null || !paged(hit.kind)) return;
        // ein Klick meldet sich oft doppelt (Schwung und Treffer), gedrückt halten schwingt dauernd
        long now = System.currentTimeMillis();
        Long last = lastClick.put(p.getUniqueId(), now);
        if (last != null && now - last < 150) return;
        View v = hit.views.get(p.getUniqueId());
        int pages = data.get(hit.kind).pages(places(hit.kind));
        if (v.bedrock) {
            if (pages < 2) return;
            v.page = (v.page + 1) % pages;
            v.own.remove();
            v.own = null;
        } else {
            if (!can(hit, v, dir)) return;
            v.page += dir;
        }
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        show(hit, p, false);
        hover(hit, p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        for (Board b : sides()) {
            leave(b, id);
            b.from.remove(id);
        }
        lastClick.remove(id);
        selected.remove(id);
        rankAsked.remove(id);
    }

    public void shutdown() {
        for (Board b : boards.values()) down(b);
    }

    // =================================================================================================================
    // Befehl /kp tafel
    // =================================================================================================================

    /** Verschieben, Drehen, Größe: gilt für eine Tafel und mit „alle“ davor für alle zusammen. */
    private static final Set<String> OPS = Set.of("links", "rechts", "hoch", "runter", "vor", "zurueck", "zurück", "drehen", "groesse", "größe", "hier");
    private static final Set<String> ALL_OPS = Set.of("radius", "abstand", "winkel", "form", "ordnen");

    public void command(Player p, String[] args) {
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        String val = args.length > 2 ? args[2].toLowerCase(Locale.ROOT).replace(',', '.') : null;
        switch (sub) {
            case "setzen" -> {
                Kind k = val == null ? null : Kind.of(val.replace("trophäen", "trophaeen"));
                if (k == null) {
                    Msg.send(p, "<red>Nutzung: /kp tafel setzen <spielzeit|trophaeen|teams>");
                    return;
                }
                Board b = add(k);
                front(b, p, 5);
                save();
                done(p, b, "<green>Tafel „" + k.label + "“ aufgestellt.");
            }
            case "halbkreis" -> {
                // vorhandene Tafeln wandern mit, es entstehen keine doppelten
                BoardArrange a = arrange(p);
                Set<Kind> have = new HashSet<>();
                for (Board b : boards.values()) have.add(b.kind);
                for (Kind k : Kind.values()) if (!have.contains(k)) add(k);
                apply(here(a, p).withRow(false), true);
                panel(p, "<green>Alle drei Tafeln stehen im Halbkreis um dich.");
            }
            case "liste" -> list(p);
            case "alle" -> {
                String op = val == null ? "" : val, v = args.length > 3 ? args[3].toLowerCase(Locale.ROOT).replace(',', '.') : null;
                if (boards.isEmpty()) {
                    Msg.send(p, "<gray>Noch keine Tafel. Alle drei auf einmal: <white>/kp tafel halbkreis");
                    return;
                }
                if (!OPS.contains(op) && !ALL_OPS.contains(op)) {
                    panel(p, "<green>Alle Tafeln zusammen.");
                    return;
                }
                BoardArrange a = arrange(p), to;
                if (op.equals("form")) {
                    to = a.withRow(v == null ? !a.row() : v.equals("reihe"));
                } else {
                    double[] n = number(p, v);
                    if (n == null) return;
                    to = changeAll(a, p, op, v == null ? null : n[0]);
                }
                apply(to, op.equals("ordnen") || op.equals("hier"));
                Msg.actionBar(p, "<green>Alle Tafeln <gray>· " + facts(to));
            }
            case "waehlen", "wählen" -> {
                Board b = val != null ? boards.get(val) : looked(p);
                if (b == null) Msg.send(p, "<red>Keine Tafel gefunden. Schau eine an oder nimm /kp tafel liste.");
                else done(p, b, "<green>Tafel „" + b.kind.label + "“ gewählt.");
            }
            default -> {
                if (!OPS.contains(sub) && !sub.equals("entfernen")) {
                    help(p);
                    return;
                }
                Board b = target(p);
                if (b == null) {
                    Msg.send(p, "<red>Keine Tafel in der Nähe. Alle zeigt /kp tafel liste.");
                    return;
                }
                if (sub.equals("entfernen")) {
                    remove(b);
                    Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
                    Msg.send(p, "<green>Tafel „" + b.kind.label + "“ entfernt.");
                    return;
                }
                double[] n = number(p, val);
                if (n == null) return;
                change(b, p, sub, val == null ? null : n[0]);
                selected.put(p.getUniqueId(), b.id);
                Msg.actionBar(p, "<green>" + b.kind.label + " <gray>· Größe <white>" + FineTune.label(b.size)
                        + " <gray>· Drehung <white>" + FineTune.label(b.yaw) + "°");
            }
        }
    }

    /** Zahl eines Befehls; leer = {0}, null mit Meldung bei Unsinn. */
    private static double[] number(Player p, String val) {
        if (val == null) return new double[1];
        Double n = FineTune.parse(val);
        if (n != null && Math.abs(n) <= 360) return new double[]{n};
        Msg.send(p, "<red>„" + Msg.escape(val) + "“ ist keine passende Zahl.");
        return null;
    }

    private void help(Player p) {
        Msg.send(p, "<gold>Ranglisten-Tafeln");
        Msg.send(p, "<gray><click:run_command:'/kp editor tafeln'>/kp editor tafeln</click> <dark_gray>- <gray>Menü: Abstand, Radius, Winkel, Größe, Position");
        Msg.send(p, "<gray><click:suggest_command:'/kp tafel halbkreis'>/kp tafel halbkreis</click> <dark_gray>- <gray>alle drei um dich herum aufstellen");
        Msg.send(p, "<gray>/kp tafel setzen <spielzeit|trophaeen|teams> <dark_gray>- <gray>eine Tafel vor dich stellen");
        Msg.send(p, "<gray>/kp tafel links|rechts|hoch|runter|vor|zurueck [Blöcke] <dark_gray>- <gray>verschieben");
        Msg.send(p, "<gray>/kp tafel drehen [Grad] · groesse <0.3-2> · hier <dark_gray>- <gray>drehen, Größe, zu dir holen");
        Msg.send(p, "<gray>/kp tafel alle <dark_gray>- <gray>dasselbe für alle zusammen, dazu radius · abstand · winkel · form · ordnen");
        Msg.send(p, "<gray>/kp tafel liste · waehlen · entfernen <dark_gray>- <gray>alle zeigen, angeschaute wählen, löschen");
    }

    private void list(Player p) {
        if (boards.isEmpty()) {
            Msg.send(p, "<gray>Noch keine Tafel. Alle drei auf einmal: <white>/kp tafel halbkreis");
            return;
        }
        Msg.send(p, "<gold>Tafeln: <white>" + boards.size() + " <white><click:run_command:'/kp tafel alle'>[Alle zusammen bearbeiten]</click>");
        for (Board b : boards.values()) {
            Msg.send(p, "<gray>- <white>" + b.id + " <dark_gray>(" + b.world + " " + Math.round(b.x) + " " + Math.round(b.y) + " " + Math.round(b.z)
                    + ") <white><click:run_command:'/kp tafel waehlen " + b.id + "'>[Bearbeiten]</click>");
        }
    }

    // =================================================================================================================
    // Ändern (Befehl und Editor-Menü)
    // =================================================================================================================

    List<Board> all() {
        return new ArrayList<>(boards.values());
    }

    Board board(String id) {
        return boards.get(id);
    }

    void remove(Board b) {
        down(b);
        boards.remove(b.id);
        selected.values().removeIf(b.id::equals);
        save();
    }

    /** Die Tafeln, die zusammen angeordnet werden: je Art die erste, von links Spielzeit, Trophäen, Teams. */
    private List<Board> group() {
        List<Board> out = new ArrayList<>();
        for (Kind k : Kind.values()) boards.values().stream().filter(b -> b.kind == k).findFirst().ifPresent(out::add);
        return out;
    }

    /** Die gemerkte Anordnung; fehlt sie (oder steht dort nichts mehr), aus den Tafeln geschätzt, ohne Tafeln um den Spieler. */
    BoardArrange arrange(Player p) {
        List<Board> g = group();
        if (g.isEmpty()) return arrange != null ? arrange : here(BoardArrange.first("", 0, 0, 0, 0, SIZE), p);
        BoardArrange a = arrange;
        if (a != null && g.stream().anyMatch(b -> b.world.equals(a.world()))) return a;
        int mid = (g.size() - 1) / 2;
        Board b = g.get(mid);
        // Anker ist die mittlere Tafel; was bei den anderen abweicht, bleibt beim Ändern erhalten
        BoardArrange f = BoardArrange.first(b.world, 0, b.y, 0, 0, b.size);
        BoardArrange.Spot s = f.spot(mid, g.size());
        f = f.turn(b.yaw - s.yaw());
        s = f.spot(mid, g.size());
        return f.at(b.world, b.x - s.x(), b.y, b.z - s.z(), f.yaw());
    }

    /** Dieselbe Anordnung um den Spieler herum. */
    private static BoardArrange here(BoardArrange a, Player p) {
        Location l = p.getLocation();
        return a.at(l.getWorld().getName(), l.getX(), l.getY() + 0.5, l.getZ(), Math.round(l.getYaw() / 5) * 5);
    }

    /** Eine Änderung an allen zusammen; n null = Standardschritt. */
    static BoardArrange changeAll(BoardArrange a, Player p, String op, Double n) {
        double step = n == null ? 0.25 : n;
        return switch (op) {
            case "links" -> a.move(-step, 0, 0);
            case "rechts" -> a.move(step, 0, 0);
            case "hoch" -> a.move(0, step, 0);
            case "runter" -> a.move(0, -step, 0);
            case "vor" -> a.move(0, 0, step);
            case "zurueck", "zurück" -> a.move(0, 0, -step);
            case "drehen" -> a.turn(n == null ? 15 : n);
            case "groesse", "größe" -> a.withSize(n == null ? SIZE : n);
            case "radius" -> n == null ? a : a.withRadius(n);
            case "abstand" -> n == null ? a : a.withGap(n);
            case "winkel" -> n == null ? a : a.withAngle(n);
            case "hier" -> here(a, p);
            default -> a;
        };
    }

    /**
     * Anordnung übernehmen und speichern. {@code exact}: alle Tafeln genau auf ihren Platz, sonst bleibt erhalten, was
     * einzelne Tafeln davon abweichen (und Tafeln in anderen Welten bleiben stehen).
     */
    void apply(BoardArrange to, boolean exact) {
        List<Board> g = group();
        // beim genauen Ordnen zählt der alte Platz nicht (frisch angelegte Tafeln haben noch keinen)
        BoardArrange from = exact ? to : arrange(null);
        for (int i = 0; i < g.size(); i++) {
            Board b = g.get(i);
            if (!exact && !b.world.equals(from.world())) continue;
            down(b);
            BoardArrange.Spot s = to.spot(i, g.size());
            if (!exact) s = BoardArrange.carry(new BoardArrange.Spot(b.x, b.y, b.z, b.yaw), from.spot(i, g.size()), s);
            b.world = to.world();
            b.x = s.x();
            b.y = s.y();
            b.z = s.z();
            b.yaw = (float) s.yaw();
            b.size = exact ? to.size() : clampSize(b.size * to.size() / from.size());
        }
        arrange = to;
        save();
    }

    /** Eine einzelne Tafel ändern und speichern; n null = Standardschritt. Richtungen aus Sicht des Betrachters. */
    void change(Board b, Player p, String op, Double n) {
        double rad = Math.toRadians(b.yaw), step = n == null ? 0.25 : n;
        down(b);
        switch (op) {
            case "links", "rechts" -> {
                double s = op.equals("rechts") ? step : -step;
                b.x += Math.cos(rad) * s;
                b.z += Math.sin(rad) * s;
            }
            case "hoch" -> b.y += step;
            case "runter" -> b.y -= step;
            case "vor", "zurueck", "zurück" -> {
                double s = op.equals("vor") ? step : -step;
                b.x -= Math.sin(rad) * s;
                b.z += Math.cos(rad) * s;
            }
            case "drehen" -> b.yaw = Location.normalizeYaw((float) (b.yaw + (n == null ? 15 : n)));
            case "groesse", "größe" -> b.size = clampSize(n == null ? SIZE : n);
            default -> front(b, p, 5);
        }
        save();
    }

    /** Eine einzelne Tafel genau hinstellen. */
    void put(Board b, double x, double y, double z, double yaw, double size) {
        down(b);
        b.x = x;
        b.y = y;
        b.z = z;
        b.yaw = (float) BoardArrange.norm(yaw);
        b.size = clampSize(size);
        save();
    }

    private Board add(Kind k) {
        String id = k.id;
        for (int i = 2; boards.containsKey(id); i++) id = k.id + "-" + i;
        Board b = new Board(id, k);
        b.size = SIZE;
        boards.put(id, b);
        return b;
    }

    /** Vor den Spieler stellen (dist Blöcke), Vorderseite zu ihm. */
    private void front(Board b, Player p, double dist) {
        down(b);
        Location l = p.getLocation();
        double yaw = Math.round(l.getYaw() / 5) * 5, rad = Math.toRadians(yaw);
        b.world = l.getWorld().getName();
        b.x = l.getX() - Math.sin(rad) * dist;
        b.y = l.getY() + 0.5;
        b.z = l.getZ() + Math.cos(rad) * dist;
        b.yaw = Location.normalizeYaw((float) yaw + 180);
    }

    private Board looked(Player p) {
        Board best = null;
        double d = 64;
        for (Board b : sides()) {
            double[] at = aim(b, p, 64);
            if (at != null && at[2] < d) {
                d = at[2];
                best = boards.get(b.id);
            }
        }
        return best;
    }

    /** Die gewählte Tafel, sonst die angeschaute, sonst die nächste im Umkreis von 15 Blöcken. */
    private Board target(Player p) {
        Board b = boards.get(selected.getOrDefault(p.getUniqueId(), ""));
        if (b != null && b.world.equals(p.getWorld().getName()) && base(b).distance(p.getLocation()) <= 48) return b;
        b = looked(p);
        if (b != null) return b;
        double best = 15;
        for (Board x : boards.values()) {
            if (!x.world.equals(p.getWorld().getName())) continue;
            double d = base(x).distance(p.getLocation());
            if (d < best) {
                best = d;
                b = x;
            }
        }
        return b;
    }

    /** Meldung mit anklickbaren Knöpfen zum Feinschliff (Richtungen aus Sicht des Betrachters). */
    void done(Player p, Board b, String msg) {
        selected.put(p.getUniqueId(), b.id);
        Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
        Msg.send(p, msg + " <gray>Zum Ausrichten anklicken:");
        Msg.raw(p, " " + btn("← links", "links") + btn("rechts →", "rechts") + btn("↑ hoch", "hoch") + btn("↓ runter", "runter"));
        Msg.raw(p, " " + btn("näher", "vor") + btn("weiter weg", "zurueck") + btn("⟲ drehen", "drehen -5") + btn("⟳ drehen", "drehen 5"));
        Msg.raw(p, " " + btn("kleiner", "groesse " + round(clampSize(b.size - 0.1))) + btn("größer", "groesse " + round(clampSize(b.size + 0.1)))
                + btn("zu mir holen", "hier") + "<red><click:suggest_command:'/kp tafel entfernen'>[entfernen]</click></red>");
    }

    /** Wie {@link #done}, für alle Tafeln zusammen: so sieht man die Tafeln, während man sie einstellt. */
    void panel(Player p, String msg) {
        BoardArrange a = arrange(p);
        Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
        Msg.send(p, msg + " <gray>Zum Ausrichten anklicken:");
        Msg.raw(p, " " + btn("← links", "alle links") + btn("rechts →", "alle rechts") + btn("↑ hoch", "alle hoch") + btn("↓ runter", "alle runter")
                + btn("näher", "alle vor") + btn("weiter weg", "alle zurueck"));
        Msg.raw(p, " " + set("Radius", "alle radius ", a.radius(), 0.5) + (a.row() ? "" : set("Winkel", "alle winkel ", a.angle(), 5))
                + set("Abstand", "alle abstand ", a.gap(), 0.25) + set("Größe", "alle groesse ", a.size(), 0.1));
        Msg.raw(p, " " + btn("⟲ drehen", "alle drehen -5") + btn("⟳ drehen", "alle drehen 5") + btn(a.row() ? "als Halbkreis" : "als Reihe",
                "alle form " + (a.row() ? "halbkreis" : "reihe")) + btn("zu mir holen", "alle hier") + btn("genau ordnen", "alle ordnen")
                + btn("Werte neu zeigen", "alle"));
    }

    private static String set(String label, String cmd, double now, double step) {
        return "<gray>" + label + " <white>" + FineTune.label(now) + " " + btn("−", cmd + round(now - step)) + btn("+", cmd + round(now + step));
    }

    /** Werte der Anordnung in einer Zeile. */
    static String facts(BoardArrange a) {
        return "Radius <white>" + FineTune.label(a.radius()) + (a.row() ? "" : " <gray>· Winkel <white>" + FineTune.label(a.angle()) + "°")
                + " <gray>· Abstand <white>" + FineTune.label(a.gap()) + " <gray>· Größe <white>" + FineTune.label(a.size());
    }

    private static String btn(String label, String cmd) {
        return "<yellow><click:run_command:'/kp tafel " + cmd + "'>[" + label + "]</click></yellow> ";
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    /** Breiten, Plätze, Lücken, Blättern, Klickpunkte und Ränge mit Extremwerten. Leer = alles gut. */
    public static List<String> selfTest() {
        List<String> bad = new ArrayList<>(BoardArrange.selfTest());
        // Leerzeichen treffen jede Lücke auf 1 bis 3 px genau und werden nie zu breit
        for (int px = 0; px <= 260; px++) {
            int[] s = BoardLayout.spaces(px);
            int w = 4 * s[0] + 5 * s[1];
            if (w > px || px - w > (px < 12 ? 3 : 0)) bad.add("Lücke " + px + " wird " + w);
        }
        String[] names = {"WWWWWWWWWWWWWWWW", ".MMMMMMMMMMMMMMMM", "i", "Unbekannt", "_x_"};
        long[] values = {0, 1, 59, 60, 5999, 59999, 123_456_789L};
        for (Kind k : Kind.values()) for (boolean paged : new boolean[]{false, true})
            for (boolean en : new boolean[]{false, true}) for (boolean gfx : new boolean[]{false, true}) {
                String where = k.id + (en ? " en" : " de") + (gfx ? " Grafik" : " Text");
                for (Txt t : BoardLayout.head(k, 100, en, gfx)) fits(bad, where + " Titel", t, paged);
                fits(bad, where + " leer", BoardLayout.page(k, List.of(), 0, 1, paged, en, gfx), paged);
                fits(bad, where + " ohne Platz", BoardLayout.own(k, new Own(null, 0, 0), paged, en, gfx), paged);
                for (de.kuby.kubyplugins.ui.TabArt.Badge badge : de.kuby.kubyplugins.ui.TabArt.BADGES) {
                    for (long v : values) {
                        List<Line> ls = new ArrayList<>();
                        for (int i = 0; i < 10; i++) ls.add(new Line(91 + i, names[i % names.length], badge.id(), v, 1 + i * 11));
                        fits(bad, where + " " + badge.id() + " " + v, BoardLayout.page(k, ls, 9, 10, paged, en, gfx), paged);
                        Line me = new Line(123_456, names[0], badge.id(), v, 10);
                        fits(bad, where + " eigener Platz", BoardLayout.own(k, new Own(me, v + 1, 10), paged, en, gfx), paged);
                        fits(bad, where + " Erster", BoardLayout.own(k, new Own(me, 0, 0), paged, en, gfx), paged);
                    }
                }
                BoardLayout.bedrock(k, 100, List.of(new Line(1, names[0], "vip", 5, 2)), 0, 2, new Own(null, 0, 0), en);
            }
        // Plätze und Abstand
        List<BoardData.Entry> es = new ArrayList<>();
        for (int i = 0; i < 25; i++) es.add(new BoardData.Entry("s" + i, 200 - 5 * i, 0));
        BoardData d = new BoardData(es);
        if (d.place("s0") != 1 || d.target("s0") != 0 || d.gap("s0") != 0) bad.add("Erster falsch");
        if (d.target("s4") != 4 || d.gap("s4") != 6) bad.add("Platz 5: Ziel " + d.target("s4") + ", fehlt " + d.gap("s4"));
        if (d.target("s20") != 10 || d.gap("s20") != 56) bad.add("Platz 21: Ziel " + d.target("s20") + ", fehlt " + d.gap("s20"));
        if (d.place("fremd") != 0 || d.get(null) != null) bad.add("Unbekannter hat einen Platz");
        if (d.pages(100) != 3 || d.pages(10) != 1 || BoardData.EMPTY.pages(100) != 1) bad.add("Seitenzahl falsch");
        if (d.page(2, 100).size() != 5 || d.page(3, 100).size() != 0 || d.page(1, 12).size() != 2) bad.add("Seitenlänge falsch");
        // Blick auf beide Knöpfe aus schrägen Winkeln trifft den richtigen, von hinten keinen
        int h = BoardLayout.height(true);
        double k = PX * SIZE;
        for (int yaw = -180; yaw < 180; yaw += 15) for (int dir = -1; dir <= 1; dir += 2) for (int side = -2; side <= 2; side++) {
            double rad = Math.toRadians(yaw);
            Box b = BoardLayout.button(dir > 0);
            double s = (b.x() + b.w() / 2 - BoardLayout.W / 2.0) * k, up = (h - b.y() - b.h() / 2) * k;
            Vector goal = new Vector(Math.cos(rad) * s, up, Math.sin(rad) * s);
            Vector eye = new Vector(Math.cos(rad) * side - Math.sin(rad) * 4, 1.1, Math.sin(rad) * side + Math.cos(rad) * 4);
            double[] at = ray(eye.getX(), eye.getY(), eye.getZ(), goal.clone().subtract(eye).normalize(), rad, k, h, 12);
            if (at == null || BoardLayout.hit(at[0], at[1]) != dir) bad.add("Klick bei Drehung " + yaw + " trifft den falschen Knopf");
            Vector back = goal.clone().multiply(2).subtract(eye);
            if (ray(back.getX(), back.getY(), back.getZ(), goal.clone().subtract(back).normalize(), rad, k, h, 12) != null)
                bad.add("Klick von hinten bei Drehung " + yaw);
        }
        // vorn oder hinten: rund um die Tafel, die Rückseite schaut genau andersherum
        for (int yaw = -180; yaw < 180; yaw += 15) {
            Board b = new Board("t", Kind.TEAMS);
            b.yaw = yaw;
            double rad = Math.toRadians(yaw), nx = -Math.sin(rad), nz = Math.cos(rad);
            Location front = new Location(null, nx + 3 * nz, 1, nz - 3 * nx), rear = new Location(null, 3 * nz - nx, 1, -nz - 3 * nx);
            if (behind(b, front, false) || behind(b, front, true) || !behind(b, rear, false) || !behind(b, rear, true)
                    || behind(back(b), rear, false) || !behind(back(b), front, false)) bad.add("Vorn und hinten bei Drehung " + yaw + " vertauscht");
        }
        // Rang: höchstes Gewicht, abgelaufene zählen nicht
        List<LuckPermsSetup.Group> gs = List.of(new LuckPermsSetup.Group("vip", 10, "", "VIP", "", List.of()),
                new LuckPermsSetup.Group("legend", 40, "", "Legend", "", List.of()));
        Instant now = Instant.now();
        if (!top(List.of(new RankAdmin.Member("vip", null), new RankAdmin.Member("legend", now.minusSeconds(5))), gs, now).equals("vip")
                || !top(List.of(new RankAdmin.Member("vip", null), new RankAdmin.Member("legend", null)), gs, now).equals("legend")
                || !top(List.of(), gs, now).equals("mitglied")) bad.add("Rang falsch gewählt");
        return bad;
    }

    private static void fits(List<String> bad, String what, Txt t, boolean paged) {
        if (t.x() < 0 || t.x() + t.width() * t.scale() > BoardLayout.W - 6) bad.add(what + ": " + t.width() + " px zu breit");
        if (t.y() + t.lines() * 10 * t.scale() > BoardLayout.height(paged)) bad.add(what + ": ragt unten heraus");
    }
}
