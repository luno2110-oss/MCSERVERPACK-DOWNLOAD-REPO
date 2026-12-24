package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Openable;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Technobunker mit eigenem Soundsystem (v2.07, Wunsch des Besitzers: „hinter Türen und Wänden immer dumpfer, je näher am
 * Dancefloor desto lauter, der Sound soll von der Tanzfläche kommen – oder 8 bis 10 Quellen aus verschiedenen Richtungen
 * wie Dolby Atmos“).
 *
 * <p>Raumklang statt Boxen: der Track (tools/build_techno.py) ist in Spuren zerlegt, jede Spur kommt aus ihrer Richtung –
 * Kick und Bass aus der Mitte der Tanzfläche, Hi-Hats aus den vier Ecken, Synths von der Bühne links und rechts, Flächen
 * von hinten links und rechts: neun Quellen, zehn Stimmen. Minecraft spielt jede Quelle räumlich (Richtung, Entfernung).
 *
 * <p>Akustik je Spieler: für jede Quelle wird der Weg vom Kopf des Spielers zur Quelle abgetastet. Jede Wand macht den
 * Klang eine Stufe dumpfer (vorgerenderte Tiefpass-Fassungen: frei, 1,8 kHz, 700 Hz, 240 Hz); dicke Wände zählen mehr,
 * geschlossene Türen und Wolle dämpfen stark, Glas, Zäune und offene Türen kaum. Hinter vier und mehr Wänden ist nichts
 * mehr zu hören. Je näher man kommt, desto lauter (Reichweite je Spur in sounds.json: Bass trägt weiter als die Hats).
 *
 * <p>Takt: ein Teil = 2 Takte = 75 Ticks, die Teile laufen lückenlos hintereinander; die Dämpfung wird je Teil neu
 * gewählt (spätestens nach 3,75 s klingt es hinter der neuen Tür anders). Auf jedem Schlag pulsiert Licht über der
 * Tanzfläche. Lautstärke im Spiel: Regler „Jukebox/Notenblöcke“.
 */
public final class TechnoBunker {

    /** Ein Bunker: Mitte der Tanzfläche (Boden), Blick zur Bühne, Radius der Tanzfläche. */
    public static final class Floor {
        final String id;
        Location center;
        float yaw;
        double radius;
        boolean on = true;

        Floor(String id, Location center, float yaw, double radius) {
            this.id = id;
            this.center = center;
            this.yaw = yaw;
            this.radius = radius;
        }
    }

    /** Ein Teil des Ablaufs: Muster je Quellen-Gruppe. */
    record Part(List<String> mitte, String ecken, String buehne, String hinten, String name) {}

    /** Ein Song: Name, Tempo, Ticks je Teil (2 Takte), Ablauf. */
    public record Song(String id, String name, int bpm, int ticks, List<Part> parts) {
        public int seconds() {
            return parts.size() * ticks / 20;
        }
    }

    /** Wunsch in der Warteliste (v2.07: nur DJs; DJ+ landet auf Platz 2 bis 5). */
    public record Request(java.util.UUID player, String name, String song, boolean plus) {}

    private final KubyPlugins plugin;
    private final File file;
    private final List<Floor> floors = new ArrayList<>();
    private List<Part> parts = new ArrayList<>();
    private final List<Song> songs = new ArrayList<>();
    private Song song;
    private int ticksPerPart = 75;
    private int partTick;
    private final java.util.LinkedList<Request> queue = new java.util.LinkedList<>();
    /** DJ-Ränge: 1 = DJ, 2 = DJ+ (techno-dj.yml). */
    private final java.util.Map<java.util.UUID, Integer> djs = new java.util.HashMap<>();
    private final File djFile;
    private final java.util.Random rnd = new java.util.Random();
    private long tick;
    private int part;

    public TechnoBunker(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "technobunker.yml");
        this.djFile = new File(plugin.getDataFolder(), "techno-dj.yml");
        loadSongs();
        load();
        YamlConfiguration dj = YamlConfiguration.loadConfiguration(djFile);
        for (String k : dj.getKeys(false)) {
            try {
                djs.put(java.util.UUID.fromString(k), dj.getInt(k));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private void loadSongs() {
        try (InputStream in = TechnoBunker.class.getResourceAsStream("/casino/techno-songs.txt")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\\|");
                if (p.length < 5) continue;
                List<Part> ps = parse(p[4].trim());
                if (!ps.isEmpty()) songs.add(new Song(p[0], p[1], Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()), ps));
            }
        } catch (IOException | NumberFormatException e) {
            plugin.getLogger().warning("casino/techno-songs.txt nicht lesbar: " + e.getMessage());
        }
        if (!songs.isEmpty()) switchTo(songs.get(0));
    }

    private List<Part> parse(String path) throws IOException {
        List<Part> out = new ArrayList<>();
        try (InputStream in = TechnoBunker.class.getResourceAsStream(path)) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\\|", -1);
                if (p.length < 4) continue;
                List<String> mid = new ArrayList<>();
                for (String x : p[0].split("\\+")) if (!x.isBlank()) mid.add(x);
                out.add(new Part(mid, blank(p[1]), blank(p[2]), blank(p[3]), p.length > 4 ? blank(p[4]) : null));
            }
        }
        return out;
    }

    private void switchTo(Song s) {
        song = s;
        parts = s.parts();
        ticksPerPart = s.ticks();
        part = 0;
        partTick = 0;
    }

    public List<Song> songs() {
        return songs;
    }

    public Song song() {
        return song;
    }

    public List<Request> queue() {
        return queue;
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Zeilen von Tanzflächen, deren Welt beim Laden fehlte: unverändert wieder mitschreiben. */
    private final List<String> unresolved = new ArrayList<>();

    private void load() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String line : y.getStringList("bunker")) {
            String[] p = line.split(";");
            if (p.length < 7) continue;
            World w = plugin.getServer().getWorld(p[1]);
            if (w == null) {
                unresolved.add(line);                       // Welt (noch) nicht geladen: Zeile behalten, save() löschte sie sonst
                continue;
            }
            try {
                Floor f = new Floor(p[0], new Location(w, Double.parseDouble(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4])),
                        Float.parseFloat(p[5]), Double.parseDouble(p[6]));
                f.on = p.length < 8 || !p[7].equals("aus");
                floors.add(f);
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        List<String> out = new ArrayList<>();
        for (Floor f : floors) {
            out.add(String.format(Locale.ROOT, "%s;%s;%.2f;%.2f;%.2f;%.1f;%.1f;%s", f.id, f.center.getWorld().getName(), f.center.getX(),
                    f.center.getY(), f.center.getZ(), f.yaw, f.radius, f.on ? "an" : "aus"));
        }
        out.addAll(unresolved);
        y.set("bunker", out);
        try {
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("technobunker.yml: " + e.getMessage());
        }
    }

    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 40L, 1L);
    }

    // =================================================================================================================
    // Takt
    // =================================================================================================================

    private void tick() {
        tick++;
        if (floors.isEmpty() || parts.isEmpty()) return;
        if (partTick == 0) {
            if (part >= parts.size()) nextSong();
            Part p = parts.get(part);
            for (Floor f : floors) if (f.on) play(f, p);
        }
        // Licht auf jedem Schlag (Ticks je Schlag = Teil / 8, bei 128 BPM 9,375, bei 150 BPM 8)
        double beatTicks = ticksPerPart / 8.0;
        long beat = (long) Math.floor(partTick / beatTicks);
        long beatStart = (long) Math.ceil(beat * beatTicks);
        if (partTick == beatStart) {
            Part cur = parts.get(Math.min(part, parts.size() - 1));
            if (cur.mitte().stream().anyMatch(m -> m.contains("kick"))) for (Floor f : floors) if (f.on) pulse(f, (int) beat, cur);
        }
        if (++partTick >= ticksPerPart) {
            partTick = 0;
            part++;
        }
    }

    /** Song zu Ende: der nächste Wunsch aus der Warteliste, sonst der nächste Song der Reihe. */
    private void nextSong() {
        Request r = queue.poll();
        Song next = null;
        if (r != null) for (Song s : songs) if (s.id().equals(r.song())) next = s;
        if (next == null) next = songs.get((songs.indexOf(song) + 1) % songs.size());
        switchTo(next);
        String msg = "<#FF2A3C>♫ TECHNOBUNKER</#FF2A3C> <gray>›</gray> <white>" + next.name() + "</white> <dark_gray>(" + next.bpm()
                + " BPM)</dark_gray>" + (r != null ? " <gray>· gewünscht von</gray> <white>" + Msg.escape(r.name()) + "</white>"
                + (r.plus() ? " <#FF6A74>[DJ+]</#FF6A74>" : " <#FF6A74>[DJ]</#FF6A74>") : "");
        for (Floor f : floors) {
            if (f.center.getWorld() == null) continue;
            for (Player pl : f.center.getWorld().getPlayers()) if (pl.getLocation().distanceSquared(f.center) < 72 * 72) Msg.send(pl, msg);
        }
    }

    /** Nächster Song sofort (Admins). */
    public void skip() {
        part = parts.size();
        partTick = 0;
    }

    // =================================================================================================================
    // DJ-Ränge und Warteliste (v2.07: „die Songs können nur Leute mit dem Extra-Rang DJ steuern; mehrere Anfragen kommen in
    // eine Warteliste und werden nacheinander drangenommen; DJ+ bekommt immer eine Position zwischen 5 und 2“)
    // =================================================================================================================

    /** 0 = kein DJ, 1 = DJ, 2 = DJ+ (Admins zählen als DJ+). */
    public int rank(Player p) {
        if (p.hasPermission("kuby.admin")) return 2;
        return djs.getOrDefault(p.getUniqueId(), 0);
    }

    public long price(int tier) {
        return tier >= 2 ? plugin.getConfig().getLong("techno.preis-djplus", 950) : plugin.getConfig().getLong("techno.preis-dj", 450);
    }

    /** Rang kaufen; vom DJ auf DJ+ zahlt man nur die Differenz. null = gekauft, sonst der Grund. */
    public String buy(Player p, int tier) {
        int have = djs.getOrDefault(p.getUniqueId(), 0);
        if (have >= tier) return "Den Rang hast du schon.";
        long cost = price(tier) - (have >= 1 ? price(1) : 0);
        if (!plugin.jewels().take(p.getUniqueId(), cost)) return "Dafür fehlen dir Juwelen (" + cost + " nötig).";
        djs.put(p.getUniqueId(), tier);
        YamlConfiguration y = new YamlConfiguration();
        for (var e : djs.entrySet()) y.set(e.getKey().toString(), e.getValue());
        try {
            y.save(djFile);
        } catch (IOException e) {
            plugin.getLogger().warning("techno-dj.yml: " + e.getMessage());
        }
        Msg.send(p, "<#FF2A3C>♫ TECHNOBUNKER</#FF2A3C> <gray>›</gray> <white>Du bist jetzt " + (tier >= 2 ? "DJ+" : "DJ")
                + "!</white> <gray>Wünsche Songs im Fenster (/techno)." + (tier >= 2 ? " Deine Wünsche landen auf Platz 2 bis 5." : ""));
        return null;
    }

    /**
     * Song wünschen. Nur DJs; jeder hat höchstens einen offenen Wunsch. DJ: ans Ende der Warteliste. DJ+: auf einen
     * zufälligen Platz zwischen 2 und 5 (bei kürzerer Liste ans Ende). Rückgabe: Platz oder Grund (negativ = Fehler).
     */
    public String request(Player p, String songId) {
        int r = rank(p);
        if (r == 0) return "Songs wünschen dürfen nur DJs (Rang DJ oder DJ+ im Fenster /techno).";
        Song s = null;
        for (Song x : songs) if (x.id().equalsIgnoreCase(songId) || x.name().equalsIgnoreCase(songId)) s = x;
        if (s == null) return "Diesen Song gibt es nicht.";
        for (Request q : queue) if (q.player().equals(p.getUniqueId())) return "Du hast schon einen Wunsch in der Warteliste (Platz "
                + (queue.indexOf(q) + 1) + ").";
        if (queue.size() >= 20) return "Die Warteliste ist voll (20 Wünsche).";
        Request req = new Request(p.getUniqueId(), p.getName(), s.id(), r >= 2);
        int idx = queue.size();
        if (r >= 2 && queue.size() >= 1) idx = Math.min(queue.size(), 1 + rnd.nextInt(4));   // Platz 2..5
        queue.add(idx, req);
        Msg.send(p, "<#FF2A3C>♫ TECHNOBUNKER</#FF2A3C> <gray>›</gray> <white>" + s.name() + "</white> <gray>ist auf Platz</gray> <white>"
                + (idx + 1) + "</white> <gray>der Warteliste.</gray>");
        return null;
    }

    /** Eigenen Wunsch zurückziehen. */
    public void cancel(Player p) {
        queue.removeIf(q -> q.player().equals(p.getUniqueId()));
    }

    /** Quellen eines Bunkers: Gruppe -> Orte (relativ zur Mitte, zur Bühne gedreht). */
    List<Location> sources(Floor f, String group) {
        double r = f.radius;
        return switch (group) {
            case "mitte" -> List.of(at(f, 0, 1.6, 0));
            case "ecken" -> List.of(at(f, -r, 3.0, -r), at(f, r, 3.0, -r), at(f, -r, 3.0, r), at(f, r, 3.0, r));
            case "buehne" -> List.of(at(f, -r * 0.8, 2.6, r + 1.5), at(f, r * 0.8, 2.6, r + 1.5));
            default -> List.of(at(f, -r, 3.2, -r - 1.5), at(f, r, 3.2, -r - 1.5));
        };
    }

    /** Punkt (x quer, y hoch, z Richtung Bühne) relativ zur Mitte. */
    private static Location at(Floor f, double x, double y, double z) {
        double a = Math.toRadians(f.yaw);
        double fx = -Math.sin(a), fz = Math.cos(a);           // vorn = Blickrichtung zur Bühne
        double rx = -fz, rz = fx;                             // rechts
        return f.center.clone().add(rx * x + fx * z, y, rz * x + fz * z);
    }

    private void play(Floor f, Part p) {
        World w = f.center.getWorld();
        if (w == null || !f.center.isChunkLoaded()) return;
        double hear = 72;
        for (Player pl : w.getPlayers()) {
            if (pl.getLocation().distanceSquared(f.center) > hear * hear) continue;
            Location eye = pl.getEyeLocation();
            for (String m : p.mitte()) emit(pl, eye, sources(f, "mitte"), m, 1.0f);
            if (p.ecken() != null) emit(pl, eye, sources(f, "ecken"), p.ecken(), 0.8f);
            if (p.buehne() != null) emit(pl, eye, sources(f, "buehne"), p.buehne(), 0.9f);
            if (p.hinten() != null) emit(pl, eye, sources(f, "hinten"), p.hinten(), 0.9f);
        }
    }

    private void emit(Player pl, Location eye, List<Location> where, String pattern, float vol) {
        for (Location src : where) {
            int lv = level(eye, src);
            if (lv > 3) continue;
            pl.playSound(src, "kuby:techno." + pattern + "_" + lv, SoundCategory.RECORDS, vol, 1.0f);
        }
    }

    /**
     * Dämpfungsstufe zwischen Ohr und Quelle: Strahl in 0,2-Block-Schritten, jede durchquerte Wand zählt.
     * Wand = zusammenhängende feste Blöcke auf dem Strahl; jede Wand 1, jede weitere Blockreihe derselben Wand +0,5 (drei Blöcke dick
     * klingt wie zwei Wände); Wolle, Teppich und geschlossene Türen 1,5; Glas, Zäune, Gitter 0,25; offene Türen und Luft 0.
     */
    static double occlusion(Location from, Location to) {
        World w = from.getWorld();
        if (w == null || to.getWorld() != w) return 99;
        Vector d = to.toVector().subtract(from.toVector());
        double len = d.length();
        if (len < 0.5) return 0;
        d.multiply(1 / len);
        double total = 0;
        boolean inWall = false;
        int wallBlocks = 0;
        Set<Long> seen = new HashSet<>();
        for (double s = 0.2; s < len - 0.2; s += 0.2) {
            int x = (int) Math.floor(from.getX() + d.getX() * s), y = (int) Math.floor(from.getY() + d.getY() * s),
                    z = (int) Math.floor(from.getZ() + d.getZ() * s);
            long key = ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | (y & 0xFFF);
            if (!seen.add(key)) continue;
            Block b = w.getBlockAt(x, y, z);
            double cost = cost(b);
            if (cost <= 0) {
                inWall = false;
                wallBlocks = 0;
                continue;
            }
            if (!inWall) {
                total += cost;
                inWall = true;
                wallBlocks = 1;
            } else {
                wallBlocks++;
                total += 0.5 * Math.min(1, cost);          // jede weitere Blockreihe derselben Wand: +0,5
            }
            if (total >= 4) return total;                  // ab 4 ist es die höchste Stufe (stumm): Rest des Strahls sparen
        }
        return total;
    }

    private static double cost(Block b) {
        Material m = b.getType();
        if (m.isAir()) return 0;
        String n = m.name();
        if (b.getBlockData() instanceof Openable o && (n.endsWith("_DOOR") || n.endsWith("_TRAPDOOR") || n.endsWith("_GATE"))) {
            return o.isOpen() ? 0 : 1.5;
        }
        if (!m.isSolid()) return 0;                // Teppich, Fackeln, Pflanzen, Schilder
        if (n.endsWith("_WOOL")) return 1.5;       // Wolle schluckt Schall
        if (n.contains("GLASS") || n.endsWith("_FENCE") || n.endsWith("_BARS") || n.contains("LEAVES")) return 0.25;
        if (!m.isOccluding()) return 0.5;          // Stufen, Platten …
        return 1;
    }

    static int level(Location eye, Location src) {
        double o = occlusion(eye, src);
        return o < 0.6 ? 0 : o < 1.6 ? 1 : o < 2.6 ? 2 : o < 4 ? 3 : 4;
    }

    /** Licht auf dem Schlag: farbige Punkte über der Tanzfläche, Farbe wechselt mit dem Teil. */
    private void pulse(Floor f, int beat, Part p) {
        World w = f.center.getWorld();
        if (w == null || !f.center.isChunkLoaded()) return;
        if (w.getPlayers().stream().noneMatch(pl -> pl.getLocation().distanceSquared(f.center) < 40 * 40)) return;
        Color[] pal = p.buehne() != null && p.buehne().equals("acid")
                ? new Color[]{Color.fromRGB(0x7CFF3A), Color.fromRGB(0xF8FF3A)}
                : new Color[]{Color.fromRGB(0xFF2E9A), Color.fromRGB(0x2EC8FF), Color.fromRGB(0x9A4CFF)};
        Color c = pal[beat % pal.length];
        Particle.DustOptions dust = new Particle.DustOptions(c, 1.6f);
        int n = (int) Math.max(8, f.radius * 6);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n + beat * 0.3;
            double rr = f.radius * (beat % 2 == 0 ? 0.55 : 0.9);
            w.spawnParticle(Particle.DUST, f.center.clone().add(Math.cos(a) * rr, 0.15, Math.sin(a) * rr), 1, 0, 0, 0, 0, dust);
        }
        w.spawnParticle(Particle.DUST, f.center.clone().add(0, 3.2, 0), 6, f.radius * 0.5, 0.2, f.radius * 0.5, 0, dust);
    }

    // =================================================================================================================
    // Befehl
    // =================================================================================================================

    // =================================================================================================================
    // Fenster (Hardtech-Look)
    // =================================================================================================================

    /** Abschnitte in Reihenfolge (Intro, Aufbau, Drop …) und je Teil der Abschnitts-Index. */
    private List<String> sections(int[] partToSection) {
        List<String> out = new ArrayList<>();
        String last = null;
        for (int i = 0; i < parts.size(); i++) {
            String n = parts.get(i).name() == null ? "?" : parts.get(i).name();
            if (!n.equals(last)) {
                out.add(n);
                last = n;
            }
            if (partToSection != null) partToSection[i] = out.size() - 1;
        }
        return out;
    }

    /** /techno ohne Zusatz: Fenster; ohne Grafik-Pack die Zeile im Chat. */
    public void open(Player p) {
        if (plugin.uiPack() == null || !plugin.uiPack().active(p)) {
            command(p, new String[]{"info"});
            return;
        }
        Floor f = nearest(p.getLocation());
        int cur = parts.isEmpty() ? 0 : Math.min(part, parts.size() - 1);
        int[] map = new int[parts.size()];
        List<String> secs = sections(map);
        boolean playing = f != null && f.on;
        String name = playing && !parts.isEmpty() ? parts.get(cur).name() : null;
        int active = playing && !parts.isEmpty() ? map[cur] : -1;
        List<de.kuby.kubyplugins.gui.TechnoScreen.Source> src = new ArrayList<>();
        String[][] groups = {{"mitte", "Mitte"}, {"ecken", "Ecken"}, {"buehne", "Bühne"}, {"hinten", "Hinten"}};
        for (String[] g : groups) {
            int best = 4;
            if (f != null && f.center.getWorld() == p.getWorld() && p.getLocation().distance(f.center) < 72) {
                for (Location s : sources(f, g[0])) best = Math.min(best, level(p.getEyeLocation(), s));
            }
            src.add(new de.kuby.kubyplugins.gui.TechnoScreen.Source(g[1], best));
        }
        int dist = f == null || f.center.getWorld() != p.getWorld() ? -1 : (int) p.getLocation().distance(f.center);
        List<de.kuby.kubyplugins.gui.TechnoScreen.SongRow> rows = new ArrayList<>();
        for (Song s : songs) rows.add(new de.kuby.kubyplugins.gui.TechnoScreen.SongRow(s.id(), s.name(), s.bpm(), s.seconds(), s == song));
        List<de.kuby.kubyplugins.gui.TechnoScreen.QueueRow> q = new ArrayList<>();
        for (int i = 0; i < queue.size() && i < 5; i++) {
            Request r = queue.get(i);
            String sn = r.song();
            for (Song s : songs) if (s.id().equals(r.song())) sn = s.name();
            q.add(new de.kuby.kubyplugins.gui.TechnoScreen.QueueRow(i + 1, r.name(), sn, r.plus(), r.player().equals(p.getUniqueId())));
        }
        // eigener Wunsch hinter Platz 5: als sechste Zeile zeigen
        for (int i = 5; i < queue.size(); i++) {
            Request r = queue.get(i);
            if (!r.player().equals(p.getUniqueId())) continue;
            String sn = r.song();
            for (Song s : songs) if (s.id().equals(r.song())) sn = s.name();
            q.add(new de.kuby.kubyplugins.gui.TechnoScreen.QueueRow(i + 1, r.name(), sn, r.plus(), true));
        }
        int sec = (int) ((long) cur * ticksPerPart / 20);
        var view = new de.kuby.kubyplugins.gui.TechnoScreen.View(song == null ? "—" : song.name(), song == null ? 0 : song.bpm(), name,
                secs, active, cur, parts.size(), sec, song == null ? 0 : song.seconds(), dist, src, playing, p.hasPermission("kuby.admin"),
                f == null ? 4 : f.radius, rows, q, queue.size(), rank(p), price(1), price(2), plugin.jewels().balance(p.getUniqueId()));
        var self = this;
        de.kuby.kubyplugins.ui.UiDialog.show(p, de.kuby.kubyplugins.gui.TechnoScreen.canvas(view, new de.kuby.kubyplugins.gui.TechnoScreen.Actions() {
            public java.util.function.Consumer<Player> toggle() {
                return pl -> {
                    Floor n = nearest(pl.getLocation());
                    command(pl, new String[]{n != null && n.on ? "aus" : "an"});
                    open(pl);
                };
            }

            public java.util.function.Consumer<Player> radius(int d) {
                return pl -> {
                    Floor n = nearest(pl.getLocation());
                    if (n != null && pl.hasPermission("kuby.admin")) {
                        n.radius = Math.max(2, Math.min(12, n.radius + d));
                        save();
                    }
                    open(pl);
                };
            }

            public java.util.function.Consumer<Player> here() {
                return pl -> {
                    Floor n = nearest(pl.getLocation());
                    if (n != null && pl.hasPermission("kuby.admin")) {
                        n.center = pl.getLocation().clone();
                        n.yaw = pl.getLocation().getYaw();
                        save();
                    } else {
                        command(pl, new String[]{"setzen"});
                    }
                    open(pl);
                };
            }

            public java.util.function.Consumer<Player> remove() {
                return pl -> command(pl, new String[]{"entfernen"});
            }

            public java.util.function.Consumer<Player> refresh() {
                return self::open;
            }

            public java.util.function.Consumer<Player> request(String id) {
                return pl -> {
                    String err = self.request(pl, id);
                    if (err != null) Msg.send(pl, "<red>" + err);
                    open(pl);
                };
            }

            public java.util.function.Consumer<Player> cancel() {
                return pl -> {
                    self.cancel(pl);
                    open(pl);
                };
            }

            public java.util.function.Consumer<Player> buy(int tier) {
                return pl -> {
                    String err = self.buy(pl, tier);
                    if (err != null) Msg.send(pl, "<red>" + err);
                    open(pl);
                };
            }

            public java.util.function.Consumer<Player> skip() {
                return pl -> {
                    if (pl.hasPermission("kuby.admin")) self.skip();
                    plugin.getServer().getScheduler().runTaskLater(plugin, () -> open(pl), 2L);
                };
            }
        }), de.kuby.kubyplugins.gui.TechnoScreen.height(view));
    }

    /** /techno [setzen [radius] | entfernen | an | aus | info] (ohne Zusatz: Fenster) */
    public void command(Player p, String[] args) {
        if (args.length == 0) {
            open(p);
            return;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("wunsch") || sub.equals("wünschen") || sub.equals("wuenschen")) {
            String err = args.length > 1 ? request(p, args[1]) : "Nutzung: /techno wunsch <song> (" + String.join(", ",
                    songs.stream().map(Song::id).toList()) + ")";
            if (err != null) Msg.send(p, "<red>" + err);
            return;
        }
        if (sub.equals("dj")) {
            String err = buy(p, args.length > 1 && args[1].toLowerCase(Locale.ROOT).contains("plus") ? 2 : 1);
            if (err != null) Msg.send(p, "<red>" + err);
            return;
        }
        if (sub.equals("skip")) {
            if (!p.hasPermission("kuby.admin")) {
                Msg.send(p, "<red>Nur Admins.");
                return;
            }
            skip();
            Msg.send(p, "<green>Nächster Song.");
            return;
        }
        if (!sub.equals("info") && !p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur Admins.");
            return;
        }
        Floor near = nearest(p.getLocation());
        switch (sub) {
            case "setzen" -> {
                double r = 4;
                if (args.length > 1) {
                    try {
                        r = Math.max(2, Math.min(12, Double.parseDouble(args[1].replace(',', '.'))));
                    } catch (NumberFormatException ignored) {
                    }
                }
                Location c = p.getLocation().clone();
                Floor f = new Floor("t" + (floors.size() + 1) + "_" + (System.currentTimeMillis() % 10000), c, c.getYaw(), r);
                floors.add(f);
                save();
                Msg.send(p, "<green>Tanzfläche gesetzt (Radius " + r + "). Mitte da, wo du stehst; die Bühne liegt in deiner Blickrichtung."
                        + " Neun Klangquellen: Mitte (Kick, Bass), vier Ecken (Hats), Bühne (Synths), hinten (Flächen). /techno info zeigt,"
                        + " wie gedämpft es bei dir ankommt.");
            }
            case "entfernen" -> {
                if (near == null) {
                    Msg.send(p, "<red>Kein Technobunker in der Nähe.");
                    return;
                }
                floors.remove(near);
                save();
                Msg.send(p, "<green>Tanzfläche entfernt.");
            }
            case "an", "aus" -> {
                if (near == null) {
                    Msg.send(p, "<red>Kein Technobunker in der Nähe.");
                    return;
                }
                near.on = sub.equals("an");
                save();
                Msg.send(p, "<green>Musik " + (near.on ? "an" : "aus") + ".");
            }
            default -> {
                if (near == null) {
                    Msg.send(p, "<gray>Kein Technobunker in der Nähe. Admins: /techno setzen [radius]");
                    return;
                }
                StringBuilder b = new StringBuilder("<gray>Technobunker · Abstand <white>"
                        + (int) p.getLocation().distance(near.center) + "</white> · Dämpfung je Quelle: ");
                for (String g : List.of("mitte", "ecken", "buehne", "hinten")) {
                    b.append("<white>").append(g).append("</white> ");
                    for (Location s : sources(near, g)) {
                        int lv = level(p.getEyeLocation(), s);
                        b.append(lv == 0 ? "<green>frei</green> " : lv > 3 ? "<dark_gray>stumm</dark_gray> " : "<yellow>" + lv + "</yellow> ");
                    }
                }
                Msg.send(p, b.toString());
            }
        }
    }

    private Floor nearest(Location l) {
        Floor best = null;
        double bd = 40 * 40;
        for (Floor f : floors) {
            if (f.center.getWorld() != l.getWorld()) continue;
            double d = f.center.distanceSquared(l);
            if (d < bd) {
                bd = d;
                best = f;
            }
        }
        return best;
    }

    /** Für den Test: Tanzfläche ohne Befehl anlegen. */
    public Floor testFloor(Location c, float yaw, double r) {
        Floor f = new Floor("test", c, yaw, r);
        floors.removeIf(x -> x.id.equals("test"));
        floors.add(f);
        return f;
    }

    /**
     * Akustik-Test in echter Welt (hoch über dem Spawn, danach wieder Luft): Ohr und Quelle 6 Blöcke auseinander, dazwischen
     * nichts, eine Steinwand, zwei Wände, eine dicke Wand (3), geschlossene und offene Tür, Glas, Wolle.
     */
    public List<String> acousticTest(World w) {
        List<String> err = new ArrayList<>();
        int y = w.getMaxHeight() - 12, x0 = w.getSpawnLocation().getBlockX(), z0 = w.getSpawnLocation().getBlockZ();
        Location ear = new Location(w, x0 + 0.5, y + 0.5, z0 + 0.5), src = new Location(w, x0 + 6.5, y + 0.5, z0 + 0.5);
        java.util.function.Consumer<int[]> clear = xs -> {
            for (int dx = 1; dx <= 5; dx++) {
                w.getBlockAt(x0 + dx, y, z0).setType(Material.AIR, false);
                w.getBlockAt(x0 + dx, y + 1, z0).setType(Material.AIR, false);
            }
        };
        record Case(String name, int expect, Runnable build) {}
        List<Case> cases = List.of(
                new Case("frei", 0, () -> { }),
                new Case("eine Wand", 1, () -> w.getBlockAt(x0 + 3, y, z0).setType(Material.STONE, false)),
                new Case("zwei Wände", 2, () -> {
                    w.getBlockAt(x0 + 2, y, z0).setType(Material.STONE, false);
                    w.getBlockAt(x0 + 4, y, z0).setType(Material.STONE, false);
                }),
                new Case("dicke Wand", 2, () -> {
                    for (int dx = 2; dx <= 4; dx++) w.getBlockAt(x0 + dx, y, z0).setType(Material.STONE, false);
                }),
                new Case("Glas", 0, () -> w.getBlockAt(x0 + 3, y, z0).setType(Material.GLASS, false)),
                new Case("Wolle", 1, () -> w.getBlockAt(x0 + 3, y, z0).setType(Material.WHITE_WOOL, false)),
                new Case("Tür zu", 1, () -> door(w, x0 + 3, y, z0, false)),
                new Case("Tür auf", 0, () -> door(w, x0 + 3, y, z0, true)));
        StringBuilder log = new StringBuilder();
        for (Case c : cases) {
            clear.accept(null);
            c.build().run();
            int lv = level(ear, src);
            log.append(c.name()).append('=').append(lv).append(' ');
            if (lv != c.expect()) err.add("Akustik " + c.name() + ": Stufe " + lv + " statt " + c.expect());
        }
        clear.accept(null);
        plugin.getLogger().info("[Techno-Test] Dämpfung " + log.toString().trim());
        return err;
    }

    private static void door(World w, int x, int y, int z, boolean open) {
        Block lo = w.getBlockAt(x, y, z), hi = w.getBlockAt(x, y + 1, z);
        org.bukkit.block.data.type.Door d = (org.bukkit.block.data.type.Door) Material.OAK_DOOR.createBlockData();
        d.setFacing(org.bukkit.block.BlockFace.EAST);
        d.setOpen(open);
        d.setHalf(org.bukkit.block.data.Bisected.Half.BOTTOM);
        lo.setBlockData(d, false);
        org.bukkit.block.data.type.Door u = (org.bukkit.block.data.type.Door) d.clone();
        u.setHalf(org.bukkit.block.data.Bisected.Half.TOP);
        hi.setBlockData(u, false);
    }

    /** Selbsttest: Ablauf geladen, Stufen-Logik. */
    public List<String> selfTest() {
        List<String> err = new ArrayList<>();
        World w0 = plugin.getServer().getWorlds().isEmpty() ? null : plugin.getServer().getWorlds().get(0);
        if (w0 != null) err.addAll(acousticTest(w0));
        if (songs.size() < 2) err.add("techno-songs.txt: nur " + songs.size() + " Songs");
        for (Song sg : songs) if (sg.parts().size() < 32) err.add(sg.id() + ": nur " + sg.parts().size() + " Teile");
        for (Part p : songs.stream().flatMap(sg -> sg.parts().stream()).toList()) {
            for (String m : p.mitte()) if (!m.contains("kick") && !m.contains("bass")) err.add("unbekanntes Muster in der Mitte: " + m);
        }
        return err;
    }
}
