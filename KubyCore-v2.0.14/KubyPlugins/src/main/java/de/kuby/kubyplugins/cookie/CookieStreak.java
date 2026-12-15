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
                           double maxCps, int evenSamples, double evenCv, double evenFromCps,
                           double longCps, long longMs, long pauseMs, long lockMs,
                           double holdS, double tiredFrom, double tiredTempo, double[] tempo, double[] pause,
                           double[] upSeconds, double[] upMin) {

        public static Settings defaults() {
            return new Settings(new double[]{0, 3, 4, 5, 6, 7, 8, 9.5, 11, 12.5}, 2000, 600, 400,
                    25, 40, 0.05, 7, 9, 120_000, 400, 30_000,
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
                    v(a, "max-cps", d.maxCps()), (int) l(a, "gleichmaessig-klicks", d.evenSamples()), v(a, "gleichmaessig-streuung", d.evenCv()),
                    v(a, "gleichmaessig-ab-cps", d.evenFromCps()), v(a, "dauer-cps", d.longCps()), l(a, "dauer-sekunden", d.longMs() / 1000) * 1000,
                    l(a, "pause-ms", d.pauseMs()), l(a, "sperre-sekunden", d.lockMs() / 1000) * 1000,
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
        /** Abstände zwischen Hand-Klicks einer Serie ohne Pause. */
        final double[] gaps = new double[64];
        int gh, gn;
        long lastManual, runStart;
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
        push(s.raw, s, true, now);
        long gap = s.lastManual == 0 ? Long.MAX_VALUE : now - s.lastManual;
        s.lastManual = now;
        if (now < s.lockUntil) return null;
        // 1) unmenschlich schnell: über das ganze Fenster mehr als max-cps
        double raw = countSince(s.raw, s.rh, s.rn, now - cfg.windowMs()) * 1000.0 / cfg.windowMs();
        if (raw > cfg.maxCps()) return lock(s, cfg, now, "mehr als " + fmt(cfg.maxCps()) + " Klicks pro Sekunde");
        // Serie: Pause beendet sie
        if (gap >= cfg.pauseMs()) {
            s.gn = 0;
            s.runStart = now;
            return null;
        }
        s.gaps[s.gh] = gap;
        s.gh = (s.gh + 1) % s.gaps.length;
        s.gn = Math.min(s.gaps.length, s.gn + 1);
        // 2) zu gleichmäßig: viele Abstände fast gleich lang (Maschine), erst ab einer gewissen Rate
        int n = Math.min(s.gn, cfg.evenSamples());
        if (n >= cfg.evenSamples()) {
            double sum = 0, sq = 0;
            for (int i = 0; i < n; i++) {
                double g = s.gaps[(s.gh - 1 - i + s.gaps.length * 2) % s.gaps.length];
                sum += g;
                sq += g * g;
            }
            double mean = sum / n, sd = Math.sqrt(Math.max(0, sq / n - mean * mean));
            if (mean > 0 && 1000 / mean >= cfg.evenFromCps() && sd / mean < cfg.evenCv()) {
                return lock(s, cfg, now, "zu gleichmäßige Abstände (Streuung " + Math.round(100 * sd / mean) + " %)");
            }
        }
        // 3) zu lange ohne Pause schnell: Serie zählt nur, solange die Rate hoch bleibt
        if (raw < cfg.longCps()) s.runStart = now;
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
        s.runStart = now;
        return reason;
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
        // Menschen: 6 bis 13 Klicks pro Sekunde, Zittern 15 bis 30 %, alle paar Sekunden kurz absetzen, 3 Minuten lang
        double[][] humans = {{6, 0.25}, {8, 0.2}, {10, 0.18}, {12.5, 0.15}, {13.5, 0.16}};
        int bestHuman = 1;
        for (double[] h : humans) {
            for (int run = 0; run < 4; run++) {
                State s = new State();
                long t = 1_000_000;
                long burstEnd = t + 4000 + r.nextInt(8000);
                while (t < 1_000_000 + 180_000) {
                    double mean = 1000 / h[0];
                    t += (long) Math.max(20, mean + r.nextGaussian() * mean * h[1]);
                    if (t > burstEnd) {
                        t += 450 + r.nextInt(900);
                        burstEnd = t + 4000 + r.nextInt(8000);
                    }
                    String why = manual(s, cfg, t);
                    if (why != null) return "Mensch mit " + fmt(h[0]) + " Klicks/s fälschlich erkannt: " + why;
                    count(s, cfg, t, false);
                }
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
        // Autoclicker gleichmäßig (10 Klicks/s, der Client sendet im 20-Hz-Takt, dazu Netz-Zittern)
        if (!caught(cfg, r, 10, 0, 20_000)) return "Gleichmäßiger Autoclicker (10/s) nicht erkannt";
        // Autoclicker mit 30 Klicks/s
        if (!caught(cfg, r, 30, 0, 5_000)) return "Autoclicker mit 30 Klicks/s nicht erkannt";
        // Autoclicker mit Zufall (11 Klicks/s, 20 % Streuung) ohne Pause: spätestens nach der Dauer
        if (!caught(cfg, r, 11, 18, cfg.longMs() + 10_000)) return "Autoclicker ohne Pause nicht erkannt";
        // Halten: ohne Upgrades nie x10, mit allen x10 erreichbar, aber nicht dauerhaft
        double[] base = hold(cfg, 0, 0), full = hold(cfg, cfg.maxTempo(), cfg.maxPause());
        if (base[0] >= 10) return "Halten ohne Upgrades erreicht x10";
        if (full[0] < 10) return "Halten mit vollen Upgrades erreicht x10 nicht (nur x" + (int) full[0] + ")";
        if (full[1] > 0.6) return "Halten mit vollen Upgrades hält x10 zu lange (" + Math.round(full[1] * 100) + " % der Zeit)";
        if (full[2] < 1) return "Halten ohne Pause: der Muskel wird nie müde";
        return null;
    }

    /**
     * Autoclicker mit festem Tempo und eigenem Zittern (ms): wird er innerhalb der Zeit erkannt? Wie im Spiel kommen die
     * Klicks im 20-Hz-Takt des Clients an (alle Klicks eines Ticks zusammen), dazu ±2 ms Netz-Zittern.
     */
    private static boolean caught(Settings cfg, Random r, double cps, double jitterMs, long within) {
        State s = new State();
        long t = 1_000_000, end = t + within;
        double press = t;
        while (t < end) {
            press += Math.max(1, 1000 / cps + r.nextGaussian() * jitterMs);
            long sent = (long) (Math.ceil(press / 50) * 50 + r.nextGaussian() * 2);
            t = Math.max(t, sent);
            if (manual(s, cfg, t) != null) return true;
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
