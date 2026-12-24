package de.kuby.kubyplugins.ui;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Welche Flächen-Grafik (Schrift k/b0 bis k/b53) in welcher Verschiebung wirklich gebraucht wird.
 *
 * <p>Hintergrund (Ladezeit des Packs): der Client liest ein Bild für JEDEN Schrift-Eintrag neu ein. Die großen Bilder
 * der UI-2.0-Menüs standen in allen 54 Verschiebungen im Pack, gebraucht werden je Bild nur wenige. Die Tabelle
 * {@code ui-font-usage.txt} (erzeugt von {@code tools/font_usage.py} aus einem Server-Test) nennt je Zeichen die
 * Verschiebungen, die im ausgelieferten Pack bleiben; {@code tools/prune_fonts.py} streicht beim Packen den Rest.
 *
 * <p>Der Canvas hält sich an dieselbe Tabelle: braucht ein gelistetes Zeichen eine Verschiebung, die fehlt, nimmt er
 * eine frühere Zeile mit vorhandener Verschiebung. Gibt es keine, wird das gemeldet (Log und Selbsttest), dann muss die
 * Tabelle neu erzeugt werden. Zeichen, die nicht in der Tabelle stehen, sind in allen Verschiebungen im Pack.
 */
public final class FontUsage {

    private FontUsage() {
    }

    /** Verschiebungen 0 bis 53 passen in ein long. */
    private static final int SHIFTS = KitData.B_MAX + 1;

    private static final Map<Character, Long> PACK = load();
    private static final AtomicLongArray SEEN = new AtomicLongArray(0x10000);
    private static final Map<String, Boolean> MISSES = new ConcurrentHashMap<>();

    private static Map<Character, Long> load() {
        Map<Character, Long> out = new HashMap<>();
        try (InputStream in = FontUsage.class.getClassLoader().getResourceAsStream("ui-font-usage.txt")) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\s+", 2);
                out.put((char) Integer.parseInt(p[0], 16), p.length < 2 ? 0L : parse(p[1]));
            }
        } catch (IOException | RuntimeException e) {
            // lieber ohne Tabelle (alle Verschiebungen erlaubt) als mit einer halben
            org.bukkit.Bukkit.getLogger().warning("ui-font-usage.txt nicht lesbar: " + e);
            out.clear();
        }
        return out;
    }

    /** "0,9,18-20" als Bitmaske. */
    static long parse(String list) {
        long mask = 0;
        for (String part : list.split(",")) {
            part = part.strip();
            if (part.isEmpty()) continue;
            int dash = part.indexOf('-', 1);
            int a = Integer.parseInt(dash < 0 ? part : part.substring(0, dash));
            int b = dash < 0 ? a : Integer.parseInt(part.substring(dash + 1));
            for (int s = a; s <= b; s++) if (s >= 0 && s < SHIFTS) mask |= 1L << s;
        }
        return mask;
    }

    /** Steht das Zeichen in der Tabelle (nur dann fehlen Verschiebungen im Pack)? */
    public static boolean restricted(char c) {
        return !PACK.isEmpty() && PACK.containsKey(c);
    }

    private static boolean has(long mask, int shift) {
        return shift >= 0 && shift < SHIFTS && (mask >> shift & 1) != 0;
    }

    /**
     * Zeile für ein gelistetes Zeichen an y: die gewünschte, sonst die späteste frühere (bis lowest) mit einer
     * Verschiebung, die im Pack liegt. Ohne Treffer bleibt die gewünschte Zeile und der Fall wird gemeldet.
     */
    public static int fit(char c, int y, int line, int lowest, int lineHeight) {
        Long mask = PACK.get(c);
        if (mask == null) return line;
        for (int l = line; l >= lowest; l--) if (has(mask, y - l * lineHeight)) return l;
        int shift = y - line * lineHeight;
        if (MISSES.putIfAbsent(String.format("%04X %d", (int) c, shift), Boolean.TRUE) == null) {
            org.bukkit.Bukkit.getLogger().warning("Schrift-Tabelle: Zeichen " + String.format("%04X", (int) c)
                    + " braucht Verschiebung " + shift + ", die im Pack fehlt (python3 tools/font_usage.py neu laufen lassen)");
        }
        return line;
    }

    /** Merkt sich, dass ein Flächen-Zeichen mit dieser Verschiebung gezeichnet wurde (für die Tabelle). */
    public static void seen(char c, int shift) {
        if (shift < 0 || shift >= SHIFTS) return;
        long bit = 1L << shift;
        for (; ; ) {
            long old = SEEN.get(c);
            if ((old & bit) != 0 || SEEN.compareAndSet(c, old, old | bit)) return;
        }
    }

    /** Fälle, in denen eine Verschiebung fehlte ("Zeichen Verschiebung"). Leer = Tabelle und Menüs passen. */
    public static List<String> misses() {
        List<String> out = new ArrayList<>(MISSES.keySet());
        out.sort(null);
        return out;
    }

    /** Anzahl der Zeichen mit eingeschränkten Verschiebungen. */
    public static int size() {
        return PACK.size();
    }

    /** Schreibt alles bisher Gezeichnete als "Zeichen Verschiebungen" (Eingabe für tools/font_usage.py). */
    public static int dump(File file) throws IOException {
        Map<Integer, Long> all = new TreeMap<>();
        for (int c = 0; c < SEEN.length(); c++) {
            long m = SEEN.get(c);
            if (m != 0) all.put(c, m);
        }
        StringBuilder sb = new StringBuilder("# Flächen-Zeichen (Schrift k/b) und ihre Verschiebungen aus diesem Server-Lauf\n");
        for (Map.Entry<Integer, Long> e : all.entrySet()) {
            sb.append(String.format("%04X ", e.getKey()));
            boolean first = true;
            for (int s = 0; s < SHIFTS; s++) {
                if ((e.getValue() >> s & 1) == 0) continue;
                if (!first) sb.append(',');
                sb.append(s);
                first = false;
            }
            sb.append('\n');
        }
        File dir = file.getParentFile();
        if (dir != null) dir.mkdirs();
        Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
        return all.size();
    }
}
