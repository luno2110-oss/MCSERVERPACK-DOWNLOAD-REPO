package de.kuby.kubyplugins.cookie;

import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Random;

/**
 * Klick-Streak x1 bis x10 (Besitzer 15.12.2026): gemessen an den Klicks pro Sekunde der letzten Sekunden. Dazu die
 * Autoclicker-Erkennung (unmenschlich schnell, zu gleichmäßig, zu lange ohne Pause) und der Halten-Modus („gedrückt
 * halten“, freigeschaltet mit Juwelen oder VIP): der Server klickt selbst mit dem Tempo aus dem Upgrade, bis der Muskel
 * müde wird, dann folgt eine Pause (Cooldown-Upgrade). Rein rechnerisch, ohne Server: der SELFTEST simuliert Menschen,
 * Autoclicker und das Halten ({@link #selfTest}).
 */
public final class CookieStreak {

    /** Werte aus der config.yml (cookie.streak und cookie.halten). */
    public record Settings(double[] steps, long windowMs, long riseMs, long fallMs,
                           double maxCps, double avg5Cps, double avg30Cps,
                           long shortMs, double shortShare, double shortFromCps,
                           int beatClicks, int beatBlocks, double beatSdMs, double beatFromCps,
                           double longCps, long longMs, long pauseMs, double stillCps, long stillMs, long lockMs,
                           double holdS, double tiredFrom, double tiredTempo, double[] tempo, double[] pause,
                           double[] upSeconds, double[] upMin) {

        public static Settings defaults() {
            return new Settings(new double[]{0, 3, 4, 5, 6, 7, 8, 9.5, 11, 12.5}, 2000, 600, 400,
                    25, 17, 14.5,
                    15, 0.25, 12,
                    25, 20, 35, 7,
                    9, 90_000, 400, 8, 120_000, 30_000,
                    20, 0.35, 0.6, new double[]{6, 7.5, 9, 10.5, 12, 13.5}, new double[]{30, 25, 20, 15, 12, 9},
                    new double[]{600, 1800, 3600, 7200, 14400}, new double[]{5_000, 50_000, 500_000, 5_000_000, 50_000_000});
        }

        /** Aus cookie.streak und cookie.halten, fehlende Werte wie in {@link #defaults()}. */
        public static Settings from(ConfigurationSection cookie) {
            Settings d = defaults();
            if (cookie == null) return d;
            ConfigurationSection s = cookie.getConfigurationSection("streak"), h = cookie.getConfigurationSection("halten");
            ConfigurationSection a = s == null ? null : s.getConfigurationSection("autoclicker");
            return new Settings(arr(s, "stufen", d.steps(), 10), l(s, "fenster-ms", d.windowMs()), l(s, "aufbau-ms", d.riseMs()),
                    l(s, "abbau-ms", d.fallMs()),
                    v(a, "max-cps", d.maxCps()), v(a, "schnitt-5s-cps", d.avg5Cps()), v(a, "schnitt-30s-cps", d.avg30Cps()),
                    l(a, "kurz-ms", d.shortMs()), v(a, "kurz-anteil", d.shortShare()), v(a, "kurz-ab-cps", d.shortFromCps()),
                    (int) Math.max(5, l(a, "takt-klicks", d.beatClicks())), (int) Math.max(5, Math.min(30, l(a, "takt-bloecke", d.beatBlocks()))),
                    v(a, "takt-streuung-ms", d.beatSdMs()), v(a, "takt-ab-cps", d.beatFromCps()),
                    v(a, "dauer-cps", d.longCps()), l(a, "dauer-sekunden", d.longMs() / 1000) * 1000, l(a, "pause-ms", d.pauseMs()),
                    v(a, "maus-cps", d.stillCps()), l(a, "maus-sekunden", d.stillMs() / 1000) * 1000,
                    l(a, "sperre-sekunden", d.lockMs() / 1000) * 1000,
                    v(h, "ausdauer-sekunden", d.holdS()), v(h, "muede-ab", d.tiredFrom()), v(h, "muede-tempo", d.tiredTempo()),
                    arr(h, "tempo", d.tempo(), 2), arr(h, "pause-sekunden", d.pause(), 2),
                    arr(h, "upgrade-sekunden", d.upSeconds(), 1), arr(h, "upgrade-mindestpreis", d.upMin(), 1));
        }

        private static double v(ConfigurationSection c, String k, double def) {
            return c == null ? def : c.getDouble(k, def);
        }

        private static long l(ConfigurationSection c, String k, long def) {
            return c == null ? def : c.getLong(k, def);
        }

        private static double[] arr(ConfigurationSection c, String k, double[] def, int min) {
            if (c == null || !c.isList(k)) return def;
            List<Double> l = c.getDoubleList(k);
            if (l.size() < min) return def;
            double[] out = new double[l.size()];
            for (int i = 0; i < out.length; i++) out[i] = l.get(i);
            return out;
        }

        /** Höchste Stufe (x1 .. x10). */
        public int maxLevel() {
            return steps.length;
        }

        /** Stufen der Upgrades (Klick-Tempo und Erholung), ohne die Grundstufe 0. */
        public int maxTempo() {
            return Math.min(tempo.length - 1, upSeconds.length);
        }

        public int maxPause() {
            return Math.min(pause.length - 1, upSeconds.length);
        }

        public double tempo(int lvl) {
            return tempo[Math.max(0, Math.min(lvl, tempo.length - 1))];
        }

        public double pause(int lvl) {
            return pause[Math.max(0, Math.min(lvl, pause.length - 1))];
        }

        /** Klicks pro Sekunde, die man für eine Stufe braucht. */
        public double cpsFor(int level) {
            return steps[Math.max(0, Math.min(level, steps.length) - 1)];
        }

        /** Stufe zu einer Klickrate. */
        public int levelFor(double cps) {
            int lvl = 1;
            for (int i = 0; i < steps.length; i++) if (cps + 1e-9 >= steps[i]) lvl = i + 1;
            return lvl;
        }
    }

    /** Laufzeit-Stand eines Spielers (wird nicht gespeichert). */
    public static final class State {
        /** Gezählte Klicks (von Hand und beim Halten) für die Streak. */
        final long[] clicks = new long[128];
        int ch, cn;
        /** Rohe Klicks von Hand (auch zu schnelle) für die Erkennung. */
        final long[] raw = new long[128];
        int rh, rn;
        /** Hand-Klicks je Sekunde (letzte 64 Sekunden) für die Schnitte über 5 und 30 s. */
        final int[] perSec = new int[64];
        long lastSec;
        /** Abstände zwischen Hand-Klicks (ohne Pausen). */
        final double[] gaps = new double[64];
        int gh, gn;
        long lastManual, runStart;
        /** Takt: Dauer von Blöcken aus takt-klicks Klicks (Blöcke mit Pause zählen nicht). */
        final long[] beats = new long[32];
        int bh, bn, beatCount;
        long beatStart;
        boolean beatBroken;
        /** Maus: letzter Blick, seit wann still, Klicks seitdem. */
        float lastYaw, lastPitch;
        boolean hasLook;
        long stillStart;
        int stillClicks;
        int level = 1;
        long lastStep;
        public int best = 1;
        /** Erkennung: Streak gesperrt bis, Grund, letzte Team-Meldung. */
        public long lockUntil;
        public String lockReason;
        public long lastStaffNote;
        public int flags;
        // Halten
        long lastPing, firstPing;
        double acc;
        public double stamina = 1;
        public long tiredUntil;
        long lastHoldTick;
    }

    private CookieStreak() {
    }

    // =================================================================================================================
    // Streak
    // =================================================================================================================

    static int countSince(long[] ring, int head, int n, long since) {
        int c = 0;
        for (int i = 0; i < n; i++) {
            long t = ring[(head - 1 - i + ring.length * 2) % ring.length];
            if (t < since) break;
            c++;
        }
        return c;
    }

    private static void push(long[] ring, State s, boolean rawRing, long t) {
        if (rawRing) {
            ring[s.rh] = t;
            s.rh = (s.rh + 1) % ring.length;
            s.rn = Math.min(ring.length, s.rn + 1);
        } else {
            ring[s.ch] = t;
            s.ch = (s.ch + 1) % ring.length;
            s.cn = Math.min(ring.length, s.cn + 1);
        }
    }

    /** Gezählte Klicks pro Sekunde im Messfenster. */
    public static double cps(State s, Settings cfg, long now) {
        return countSince(s.clicks, s.ch, s.cn, now - cfg.windowMs()) * 1000.0 / cfg.windowMs();
    }

    /**
     * Stufe nachziehen: höchstens eine Stufe hoch je aufbau-ms, eine runter je abbau-ms. „Combo-Meister“ (Sternen-Baum):
     * schneller hoch und langsamer runter. Gesperrt (Autoclicker-Verdacht): x1.
     */
    public static int update(State s, Settings cfg, long now, boolean master) {
        int target = now < s.lockUntil ? 1 : cfg.levelFor(cps(s, cfg, now));
        long rise = master ? cfg.riseMs() * 3 / 4 : cfg.riseMs(), fall = master ? cfg.fallMs() * 3 / 2 : cfg.fallMs();
        if (now < s.lockUntil) {
            s.level = 1;
            s.lastStep = now;
        } else if (target > s.level) {
            int steps = (int) Math.min(10, (now - s.lastStep) / Math.max(1, rise));
            if (steps > 0) {
                s.level = Math.min(target, s.level + steps);
                s.lastStep = now;
            }
        } else if (target < s.level) {
            int steps = (int) Math.min(10, (now - s.lastStep) / Math.max(1, fall));
            if (steps > 0) {
                s.level = Math.max(target, s.level - steps);
                s.lastStep += steps * fall;
            }
        } else {
            s.lastStep = now;
        }
        s.best = Math.max(s.best, s.level);
        return s.level;
    }

    /** Gezählter Klick (von Hand oder beim Halten). Gibt die Stufe danach zurück. */
    public static int count(State s, Settings cfg, long now, boolean master) {
        push(s.clicks, s, false, now);
        return update(s, cfg, now, master);
    }

    // =================================================================================================================
    // Autoclicker
    // =================================================================================================================

    /**
     * Klick von Hand für die Erkennung melden (vor dem Zählen, auch zu schnelle Klicks). Gibt bei neuem Verdacht den
     * Grund zurück (dann ist die Streak für sperre-sekunden auf x1), sonst null.
     */
    public static String manual(State s, Settings cfg, long now) {
        return manual(s, cfg, now, Float.NaN, Float.NaN);
    }

    /** Anzahl der kurzen Abstände, die für „sehr kurze Abstände“ verglichen werden. */
    static final int SHORT_SAMPLES = 40;

    /**
     * Wie {@link #manual(State, Settings, long)}, mit Blickrichtung (yaw/pitch, NaN = unbekannt, z. B. Bedrock: dann gilt
     * die Maus-Regel nicht).
     * <p>
     * Wichtig: der Minecraft-Client verarbeitet Klicks einmal je Tick (20 Hz), mehrere Klicks eines Ticks kommen fast
     * gleichzeitig an. Einzelne Abstände sind deshalb auf 50 ms gerastert, auch bei Menschen. Die Regeln schauen darum auf
     * längere Strecken: der Takt über Blöcke von 25 Klicks (eine Maschine bleibt bis auf das Raster gleich, ein Mensch
     * schwankt), Schnitte über 5 und 30 Sekunden, viele Klicks im selben Augenblick und lange ohne Mausbewegung.
     */
    public static String manual(State s, Settings cfg, long now, float yaw, float pitch) {
        push(s.raw, s, true, now);
        long gap = s.lastManual == 0 ? Long.MAX_VALUE : now - s.lastManual;
        s.lastManual = now;
        // Klicks je Sekunde (für die Schnitte)
        long sec = now / 1000;
        if (sec - s.lastSec >= s.perSec.length) java.util.Arrays.fill(s.perSec, 0);
        else for (long k = s.lastSec + 1; k <= sec; k++) s.perSec[(int) (k % s.perSec.length)] = 0;
        s.lastSec = sec;
        s.perSec[(int) (sec % s.perSec.length)]++;
        // Maus: Blick geändert, lange Pause oder unbekannt → neu zählen
        boolean known = !Float.isNaN(yaw) && !Float.isNaN(pitch);
        boolean moved = !known || !s.hasLook || Math.abs(yaw - s.lastYaw) + Math.abs(pitch - s.lastPitch) > 0.0005f;
        if (known) {
            s.lastYaw = yaw;
            s.lastPitch = pitch;
            s.hasLook = true;
        }
        if (moved || gap > 3000) {
            s.stillStart = now;
            s.stillClicks = 0;
        } else s.stillClicks++;
        // Takt-Blöcke: nach langer Ruhe neu, ein Block mit Pause zählt nicht
        if (gap > 10_000) {
            s.bn = 0;
            s.beatStart = now;
            s.beatCount = 0;
            s.beatBroken = false;
        } else {
            if (gap >= cfg.pauseMs()) s.beatBroken = true;
            if (++s.beatCount >= cfg.beatClicks()) {
                if (!s.beatBroken) {
                    s.beats[s.bh] = now - s.beatStart;
                    s.bh = (s.bh + 1) % s.beats.length;
                    s.bn = Math.min(s.beats.length, s.bn + 1);
                }
                s.beatStart = now;
                s.beatCount = 0;
                s.beatBroken = false;
            }
        }
        if (gap < cfg.pauseMs()) {
            s.gaps[s.gh] = gap;
            s.gh = (s.gh + 1) % s.gaps.length;
            s.gn = Math.min(s.gaps.length, s.gn + 1);
        }
        if (now < s.lockUntil) return null;
        // 1) unmenschlich schnell: über das ganze Fenster mehr als max-cps
        double raw = countSince(s.raw, s.rh, s.rn, now - cfg.windowMs()) * 1000.0 / cfg.windowMs();
        if (raw > cfg.maxCps()) return lock(s, cfg, now, "mehr als " + fmt(cfg.maxCps()) + " Klicks pro Sekunde");
        // 2) Klickrate über längere Zeit: Schnitt der letzten 5 und 30 vollen Sekunden
        if (avg(s, sec, 5) > cfg.avg5Cps()) return lock(s, cfg, now, "5 s lang im Schnitt über " + fmt(cfg.avg5Cps()) + " Klicks pro Sekunde");
        if (avg(s, sec, 30) > cfg.avg30Cps()) return lock(s, cfg, now, "30 s lang im Schnitt über " + fmt(cfg.avg30Cps()) + " Klicks pro Sekunde");
        // 3) sehr kurze Abstände: viele Klicks im selben Augenblick (mehrere je Client-Tick)
        if (s.gn >= SHORT_SAMPLES && raw >= cfg.shortFromCps()) {
            int shortN = 0;
            for (int i = 0; i < SHORT_SAMPLES; i++) if (s.gaps[(s.gh - 1 - i + s.gaps.length * 2) % s.gaps.length] < cfg.shortMs()) shortN++;
            if (shortN >= cfg.shortShare() * SHORT_SAMPLES) {
                return lock(s, cfg, now, shortN + " von " + SHORT_SAMPLES + " Klicks im selben Augenblick");
            }
        }
        // 4) gleichmäßiger Takt: Blöcke aus takt-klicks Klicks dauern fast gleich lang (nur das 20-Hz-Raster schwankt)
        if (s.bn >= cfg.beatBlocks()) {
            double sum = 0, sq = 0;
            for (int i = 0; i < cfg.beatBlocks(); i++) {
                double b = s.beats[(s.bh - 1 - i + s.beats.length * 2) % s.beats.length];
                sum += b;
                sq += b * b;
            }
            double mean = sum / cfg.beatBlocks(), sd = Math.sqrt(Math.max(0, sq / cfg.beatBlocks() - mean * mean));
            if (mean > 0 && cfg.beatClicks() * 1000.0 / mean >= cfg.beatFromCps() && sd < cfg.beatSdMs()) {
                return lock(s, cfg, now, "zu gleichmäßiger Takt (" + cfg.beatBlocks() + " x " + cfg.beatClicks() + " Klicks, nur ±"
                        + Math.round(sd) + " ms)");
            }
        }
        // 5) lange klicken, ohne die Maus zu bewegen
        if (known && now - s.stillStart >= cfg.stillMs() && s.stillClicks >= cfg.stillCps() * cfg.stillMs() / 1000.0) {
            return lock(s, cfg, now, Math.round(cfg.stillMs() / 1000.0) + " s schnell geklickt, ohne die Maus zu bewegen");
        }
        // 6) zu lange ohne Pause schnell: Serie zählt nur, solange die Rate hoch bleibt
        if (gap >= cfg.pauseMs() || raw < cfg.longCps()) s.runStart = now;
        else if (s.runStart > 0 && now - s.runStart > cfg.longMs()) {
            return lock(s, cfg, now, Math.round(cfg.longMs() / 1000.0) + " s ohne Pause über " + fmt(cfg.longCps()) + " Klicks pro Sekunde");
        }
        return null;
    }

    private static String lock(State s, Settings cfg, long now, String reason) {
        s.flags++;
        // jeder weitere Verdacht sperrt länger (30 s, 60 s, 90 s … höchstens das Zehnfache)
        s.lockUntil = now + cfg.lockMs() * Math.min(10, s.flags);
        s.lockReason = reason;
        s.level = 1;
        s.lastStep = now;
        s.gn = 0;
        s.bn = 0;
        s.beatCount = 0;
        s.beatStart = now;
        s.beatBroken = false;
        s.stillStart = now;
        s.stillClicks = 0;
        s.runStart = now;
        java.util.Arrays.fill(s.perSec, 0);
        return reason;
    }

    /** Schnitt der Hand-Klicks je Sekunde über die letzten n vollen Sekunden (die laufende zählt nicht mit). */
    static double avg(State s, long sec, int n) {
        int sum = 0;
        for (int k = 1; k <= n; k++) sum += s.perSec[(int) ((sec - k) % s.perSec.length)];
        return sum / (double) n;
    }

    static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(java.util.Locale.GERMANY, "%.1f", v);
    }

    // =================================================================================================================
    // Halten
    // =================================================================================================================

    /** Ab so viel Stille gilt die Taste als losgelassen (der Client wiederholt den Rechtsklick alle 4 Ticks). */
    public static final long RELEASE_MS = 350;

    /** Rechtsklick gedrückt: Signal vom Client. Gibt true zurück, wenn es ein neuer Druck ist (vorher losgelassen). */
    public static boolean ping(State s, long now) {
        boolean fresh = now - s.lastPing > RELEASE_MS;
        if (fresh) s.firstPing = now;
        s.lastPing = now;
        return fresh;
    }

    /** Hält der Spieler gerade (mindestens zwei Signale, das letzte frisch)? */
    public static boolean holding(State s, long now) {
        return now - s.lastPing <= RELEASE_MS && s.lastPing - s.firstPing >= 100;
    }

    /** Tempo-Faktor des Muskels: voll, bis die Ausdauer unter muede-ab fällt, dann bis muede-tempo herunter. */
    public static double tiredness(Settings cfg, double stamina) {
        if (stamina >= cfg.tiredFrom()) return 1;
        return cfg.tiredTempo() + (1 - cfg.tiredTempo()) * Math.max(0, stamina) / Math.max(1e-6, cfg.tiredFrom());
    }

    /** Ergebnis eines Halten-Schritts: Klicks in diesem Schritt, gerade erschöpft? */
    public record Hold(int clicks, boolean exhausted) {}

    /**
     * Ein Schritt (Server-Tick, dt in ms). Halten verbraucht Ausdauer (voll in ausdauer-sekunden), bei 0 folgt die Pause
     * aus dem Erholungs-Upgrade, in der Halten nichts tut. Loslassen erholt den Muskel in derselben Zeit.
     */
    public static Hold holdStep(State s, Settings cfg, long now, long dt, int tempoLvl, int pauseLvl) {
        double pauseS = cfg.pause(pauseLvl);
        if (now < s.tiredUntil) {
            s.acc = 0;
            s.stamina = 1 - (s.tiredUntil - now) / (pauseS * 1000.0);
            return new Hold(0, false);
        }
        if (s.tiredUntil > 0) {
            s.tiredUntil = 0;
            s.stamina = 1;
        }
        if (!holding(s, now)) {
            s.acc = 0;
            s.stamina = Math.min(1, s.stamina + dt / (pauseS * 1000.0));
            return new Hold(0, false);
        }
        s.stamina -= dt / (cfg.holdS() * 1000.0);
        if (s.stamina <= 0) {
            s.stamina = 0;
            s.acc = 0;
            s.tiredUntil = now + (long) (pauseS * 1000);
            return new Hold(0, true);
        }
        s.acc += cfg.tempo(tempoLvl) * tiredness(cfg, s.stamina) * dt / 1000.0;
        int n = (int) Math.floor(s.acc);
        s.acc -= n;
        return new Hold(n, false);
    }

    /** Preis eines Halten-Upgrades (Stufe 1 bis 5): Sekunden der eigenen Produktion, mindestens der Grundpreis. */
    public static double upgradePrice(Settings cfg, int nextLvl, double cps) {
        int i = Math.max(0, Math.min(nextLvl - 1, cfg.upSeconds().length - 1));
        double p = Math.max(cfg.upMin()[Math.min(i, cfg.upMin().length - 1)], cps * cfg.upSeconds()[i]);
        double mag = Math.pow(10, Math.max(0, Math.floor(Math.log10(p)) - 1));
        return Math.ceil(p / mag) * mag;
    }

    // =================================================================================================================
    // SELFTEST
    // =================================================================================================================

    /**
     * Simuliert Menschen (verschiedene Tempi, mit Zittern und Pausen), Autoclicker (gleichmäßig, zu schnell, endlos) und
     * das Halten mit und ohne Upgrades. null = alles wie gewollt, sonst der Fehler.
     */
    public static String selfTest(Settings cfg) {
        if (cfg.maxLevel() != 10) return "Streak hat " + cfg.maxLevel() + " Stufen statt 10";
        for (int i = 1; i < cfg.steps().length; i++) if (cfg.steps()[i] <= cfg.steps()[i - 1]) return "Streak-Stufen nicht aufsteigend";
        Random r = new Random(42);
        // Menschen: 6 bis 13,5 Klicks pro Sekunde, Zittern 12 bis 25 %, Tempo schwankt, alle paar Sekunden kurz absetzen,
        // ab und zu länger; Maus wackelt beim Klicken (selten). Wie im Spiel im 20-Hz-Takt des Clients. 4 Minuten lang.
        double[][] humans = {{6, 0.25}, {8, 0.2}, {10, 0.18}, {12, 0.12}, {12.5, 0.15}, {13.5, 0.16}};
        int bestHuman = 1;
        for (double[] h : humans) {
            for (int run = 0; run < 6; run++) {
                State s = new State();
                String why = human(s, cfg, r, h[0], h[1], 240_000);
                if (why != null) return "Mensch mit " + fmt(h[0]) + " Klicks/s fälschlich erkannt: " + why;
                bestHuman = Math.max(bestHuman, s.best);
            }
        }
        if (bestHuman < 10) return "Schnelle Menschen erreichen x10 nicht (nur x" + bestHuman + ")";
        // Langsamer Mensch: kommt nicht auf x10
        State slow = new State();
        long t0 = 1_000_000;
        for (int i = 0; i < 600; i++) {
            t0 += (long) Math.max(20, 125 + r.nextGaussian() * 25);
            manual(slow, cfg, t0);
            count(slow, cfg, t0, false);
        }
        if (slow.best >= 10) return "Mit 8 Klicks/s schon x10 (zu leicht)";
        // Autoclicker (Spieler bewegt nebenbei die Maus, außer wo „still“ steht)
        Object[][] bots = {
                {"fest 10/s", 10.0, 0.0, 0L, true, 60_000L}, {"fest 12/s", 12.0, 0.0, 0L, true, 60_000L},
                {"fest 15/s mit Pausen", 15.0, 0.0, 6_000L, true, 120_000L}, {"fest 20/s", 20.0, 0.0, 0L, true, 10_000L},
                {"30/s", 30.0, 0.0, 0L, true, 5_000L}, {"Zufall 11/s, Maus still", 11.0, 18.0, 0L, false, cfg.stillMs() + 10_000},
                {"Zufall 11/s ohne Pause", 11.0, 18.0, 0L, true, cfg.longMs() + 10_000},
                {"Zufall 15/s", 15.0, 15.0, 0L, true, 40_000L}};
        for (Object[] b : bots) {
            if (!caught(cfg, r, (double) b[1], (double) b[2], (long) b[3], (boolean) b[4], (long) b[5])) {
                return "Autoclicker „" + b[0] + "“ nicht erkannt";
            }
        }
        // Halten: ohne Upgrades nie x10, mit allen x10 erreichbar, aber nicht dauerhaft
        double[] base = hold(cfg, 0, 0), full = hold(cfg, cfg.maxTempo(), cfg.maxPause());
        if (base[0] >= 10) return "Halten ohne Upgrades erreicht x10";
        if (full[0] < 10) return "Halten mit vollen Upgrades erreicht x10 nicht (nur x" + (int) full[0] + ")";
        if (full[1] > 0.6) return "Halten mit vollen Upgrades hält x10 zu lange (" + Math.round(full[1] * 100) + " % der Zeit)";
        if (full[2] < 1) return "Halten ohne Pause: der Muskel wird nie müde";
        return null;
    }

    /** Zeitpunkt, zu dem ein Klick beim Server ankommt: nächster Client-Tick (50 ms), dazu ±2 ms Netz-Zittern. */
    private static long arrive(Random r, double press, long last) {
        return Math.max(last, (long) (Math.ceil(press / 50) * 50 + r.nextGaussian() * 2));
    }

    /** Ein Mensch klickt eine Weile (siehe selfTest). Gibt den Grund eines falschen Verdachts zurück, sonst null. */
    static String human(State s, Settings cfg, Random r, double cps, double cv, long dur) {
        long t = 1_000_000, end = t + dur;
        double press = t, phase = r.nextDouble() * 6.3, period = 8000 + r.nextInt(12000), walk = 0;
        long burstEnd = t + 4000 + r.nextInt(8000);
        float yaw = r.nextFloat() * 360, pitch = 10;
        while (t < end) {
            walk = Math.max(-0.08, Math.min(0.08, walk + r.nextGaussian() * 0.004));
            double factor = 1 + 0.06 * Math.sin(phase + 2 * Math.PI * (press - 1_000_000) / period) + walk;
            double mean = 1000 / (cps * factor);
            press += Math.max(15, mean + r.nextGaussian() * mean * cv);
            if (press > burstEnd) {
                press += r.nextInt(100) < 15 ? 2000 + r.nextInt(3000) : 450 + r.nextInt(900);
                burstEnd = (long) press + 4000 + r.nextInt(8000);
            }
            if (r.nextInt(1000) < 8) yaw += (float) (r.nextGaussian() * 0.6);
            t = arrive(r, press, t);
            String why = manual(s, cfg, t, yaw, pitch);
            if (why != null) return why;
            count(s, cfg, t, false);
        }
        return null;
    }

    /**
     * Autoclicker mit festem Tempo, eigenem Zittern (ms), optional einer Pause von 1 s alle pauseEvery ms und mit oder
     * ohne Mausbewegung: wird er innerhalb der Zeit erkannt? Ankunft wie beim Menschen im 20-Hz-Takt.
     */
    private static boolean caught(Settings cfg, Random r, double cps, double jitterMs, long pauseEvery, boolean mouse, long within) {
        State s = new State();
        long t = 1_000_000, end = t + within, nextPause = pauseEvery > 0 ? t + pauseEvery : Long.MAX_VALUE;
        double press = t;
        float yaw = 90;
        while (t < end) {
            press += Math.max(1, 1000 / cps + r.nextGaussian() * jitterMs);
            if (press > nextPause) {
                press += 1000;
                nextPause = (long) press + pauseEvery;
            }
            if (mouse && r.nextInt(100) < 5) yaw += 0.3f;
            t = arrive(r, press, t);
            if (manual(s, cfg, t, yaw, 5) != null) return true;
            count(s, cfg, t, false);
        }
        return false;
    }

    /** Halten 5 Minuten lang (Taste immer gedrückt): beste Stufe, Anteil der Zeit auf x10, Zahl der Pausen. */
    private static double[] hold(Settings cfg, int tempo, int pause) {
        State s = new State();
        long t = 1_000_000, end = t + 300_000;
        int atMax = 0, steps = 0, pauses = 0;
        s.firstPing = t;
        while (t < end) {
            t += 50;
            if ((t / 50) % 4 == 0) s.lastPing = t;
            Hold h = holdStep(s, cfg, t, 50, tempo, pause);
            if (h.exhausted()) pauses++;
            for (int i = 0; i < h.clicks(); i++) count(s, cfg, t, false);
            int lvl = update(s, cfg, t, false);
            steps++;
            if (lvl >= 10) atMax++;
        }
        return new double[]{s.best, atMax / (double) steps, pauses};
    }
}
