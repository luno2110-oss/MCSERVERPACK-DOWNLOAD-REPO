package de.kuby.kubyplugins.hardcore;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Regeln des Hardcore SMP (Luca, 24.12.2026), ohne Server: nur Zahlen und Zeiten, damit der SELFTEST sie prüfen kann.
 * <ul>
 * <li>Jede Woche (Montag 00:00 Uhr, Europe/Berlin) gibt es wieder alle Leben.</li>
 * <li>Jeder Tod kostet ein Leben und sperrt den Modus für die Sperrzeit. Der Tod mit dem letzten Leben sperrt bis zum
 * Wochenwechsel, mindestens aber die normale Sperrzeit (wer Sonntag um 23:50 Uhr stirbt, wartet trotzdem eine Stunde).</li>
 * <li>Eine Sperre läuft über den Wochenwechsel weiter, die Leben sind danach trotzdem wieder voll.</li>
 * <li>Eine Woche ohne Tod und mit genug Spielzeit erhöht die Streak um 1. Die Belohnung ist Grundwert mal Streak, an
 * Meilensteinen kommt etwas dazu. Ein Tod setzt die Streak auf 0. Eine Woche ohne genug Spielzeit lässt sie stehen
 * (einstellbar), bringt aber nichts.</li>
 * </ul>
 */
public final class HardcoreRules {

    public static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private HardcoreRules() {
    }

    /**
     * Einstellungen (config hardcore.*). maxMultiplier 0 = ohne Grenze; keepOnPause: eine Woche ohne genug Spielzeit lässt
     * die Streak stehen; milestones: Streak → Belohnungen (z. B. "jewels:50", "rang:vip:7").
     */
    public record Cfg(int lives, long banMillis, int minMinutes, long coins, long xp, int maxMultiplier, boolean keepOnPause,
                      Map<Integer, List<String>> milestones) {
        public int multiplier(int streak) {
            int m = Math.max(1, streak);
            return maxMultiplier > 0 ? Math.min(m, maxMultiplier) : m;
        }
    }

    /** Stand eines Spielers. week: Anfang der laufenden Woche (0 = noch nie gespielt). */
    public static final class State {
        public long week;
        public int deaths;
        public long bannedUntil;
        public int minutes;
        public int streak;
        public int best;
        public int weeksSurvived;
        public int deathsTotal;

        public State copy() {
            State s = new State();
            s.week = week;
            s.deaths = deaths;
            s.bannedUntil = bannedUntil;
            s.minutes = minutes;
            s.streak = streak;
            s.best = best;
            s.weeksSurvived = weeksSurvived;
            s.deathsTotal = deathsTotal;
            return s;
        }
    }

    /** Belohnung für eine überlebte Woche. */
    public record Payout(long week, int streak, int multiplier, long coins, long xp, List<String> extras) {
    }

    /** Ergebnis eines Todes. last: es war das letzte Leben (Sperre bis zum Wochenwechsel). */
    public record Death(int livesLeft, long bannedUntil, boolean last, int lostStreak) {
    }

    // ---------- Woche ----------

    /** Montag 00:00 Uhr (Berlin) der Woche, in der now liegt. */
    public static long weekStart(long now) {
        ZonedDateTime t = Instant.ofEpochMilli(now).atZone(ZONE);
        return t.truncatedTo(ChronoUnit.DAYS).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toInstant().toEpochMilli();
    }

    /** Anfang der Woche nach der Woche, die bei weekStart beginnt (über Kalendertage, damit die Zeitumstellung stimmt). */
    public static long nextWeek(long weekStart) {
        return Instant.ofEpochMilli(weekStart).atZone(ZONE).plusWeeks(1).toInstant().toEpochMilli();
    }

    // ---------- Stand ----------

    public static int lives(State s, Cfg c) {
        return Math.max(0, c.lives() - s.deaths);
    }

    public static boolean banned(State s, long now) {
        return s.bannedUntil > now;
    }

    public static long banLeft(State s, long now) {
        return Math.max(0, s.bannedUntil - now);
    }

    /** Zählt die Woche gerade als überlebt (kein Tod, genug gespielt)? */
    public static boolean onTrack(State s, Cfg c) {
        return s.deaths == 0 && s.minutes >= c.minMinutes();
    }

    /**
     * Zieht den Stand auf die Woche von now nach und liefert die Belohnungen der dabei abgeschlossenen Wochen. Nach langer
     * Pause zählt höchstens die erste Woche (nur in ihr kann Spielzeit stehen), der Rest sind Wochen ohne Spielzeit.
     */
    public static List<Payout> roll(State s, long now, Cfg c) {
        long cur = weekStart(now);
        if (s.week == 0 || s.week > cur) {
            s.week = cur;
            return List.of();
        }
        List<Payout> out = new ArrayList<>();
        int guard = 0;
        while (s.week < cur) {
            if (s.deaths == 0 && s.minutes >= c.minMinutes()) {
                s.streak++;
                s.weeksSurvived++;
                s.best = Math.max(s.best, s.streak);
                int m = c.multiplier(s.streak);
                out.add(new Payout(s.week, s.streak, m, c.coins() * m, c.xp() * m, c.milestones().getOrDefault(s.streak, List.of())));
            } else if (s.deaths == 0 && !c.keepOnPause()) {
                s.streak = 0;
            }
            s.deaths = 0;
            s.minutes = 0;
            s.week = nextWeek(s.week);
            // nach der ersten Runde ist alles leer: steht die Streak dann fest, gleich auf die laufende Woche springen
            guard++;
            if (guard > 520 || (guard > 1 && c.minMinutes() > 0 && (c.keepOnPause() || s.streak == 0))) s.week = cur;
        }
        return out;
    }

    /** Tod zum Zeitpunkt now (der Stand muss vorher mit {@link #roll} nachgezogen sein). */
    public static Death die(State s, long now, Cfg c) {
        int lost = s.streak;
        s.streak = 0;
        s.deaths++;
        s.deathsTotal++;
        int left = lives(s, c);
        long until = now + c.banMillis();
        if (left <= 0) until = Math.max(until, nextWeek(s.week));
        s.bannedUntil = Math.max(s.bannedUntil, until);
        return new Death(left, s.bannedUntil, left <= 0, lost);
    }

    /** Aktive Spielminute in dieser Woche. */
    public static void minute(State s) {
        s.minutes++;
    }

    // ---------- Text ----------

    /** Dauer in Worten: „2 Tage 3 Std“, „59 Min“, „40 Sek“. */
    public static String span(long millis) {
        long sec = Math.max(0, (millis + 999) / 1000);
        long d = sec / 86400, h = sec % 86400 / 3600, m = sec % 3600 / 60;
        if (d > 0) return d + (d == 1 ? " Tag" : " Tage") + (h > 0 ? " " + h + " Std" : "");
        if (h > 0) return h + " Std" + (m > 0 ? " " + m + " Min" : "");
        if (m > 0) return m + " Min";
        return sec + " Sek";
    }
}
