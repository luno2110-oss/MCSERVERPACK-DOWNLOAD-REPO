package de.kuby.kubyplugins.hardcore;

import de.kuby.kubyplugins.hardcore.HardcoreRules.Cfg;
import de.kuby.kubyplugins.hardcore.HardcoreRules.Death;
import de.kuby.kubyplugins.hardcore.HardcoreRules.Payout;
import de.kuby.kubyplugins.hardcore.HardcoreRules.State;
import de.kuby.kubyplugins.service.ModeService;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SELFTEST des Hardcore SMP: Leben, Sperrzeiten, Wochenwechsel, Streak und Belohnung mit festen Zeitpunkten (auch über
 * die Zeitumstellung), dazu ein Durchlauf im echten Dienst mit einem erfundenen Spieler, der nichts auszahlt.
 */
public final class HardcoreCheck {

    private static final long MIN = 60_000L, HOUR = 60 * MIN, DAY = 24 * HOUR;

    private HardcoreCheck() {
    }

    private static long at(int y, int mo, int d, int h, int mi) {
        return ZonedDateTime.of(y, mo, d, h, mi, 0, 0, HardcoreRules.ZONE).toInstant().toEpochMilli();
    }

    private static Cfg cfg(boolean keep, int maxMult) {
        return new Cfg(3, HOUR, 120, 2500, 500, maxMult, keep, Map.of(2, List.of("jewels:50"), 4, List.of("jewels:100", "rang:vip:7")));
    }

    public static String check(HardcoreService sv) {
        List<String> err = new ArrayList<>();
        rules(err);
        if (sv == null) err.add("Dienst nicht gestartet");
        else service(sv, err);
        return err.isEmpty() ? null : String.join("; ", err);
    }

    private static void rules(List<String> err) {
        Cfg c = cfg(true, 0);
        // Woche: Donnerstag, 24.12.2026 liegt in der Woche ab Montag, 21.12., 00:00 Uhr
        long thu = at(2026, 12, 24, 15, 30), mon = at(2026, 12, 21, 0, 0), next = at(2026, 12, 28, 0, 0);
        if (HardcoreRules.weekStart(thu) != mon) err.add("Wochenanfang falsch");
        if (HardcoreRules.weekStart(mon) != mon || HardcoreRules.weekStart(next - 1) != mon) err.add("Wochengrenze falsch");
        if (HardcoreRules.nextWeek(mon) != next) err.add("nächste Woche falsch");
        // Zeitumstellung: die Woche ab 23.03.2026 hat 167 Stunden, die ab 19.10.2026 hat 169
        if (HardcoreRules.nextWeek(at(2026, 3, 23, 0, 0)) - at(2026, 3, 23, 0, 0) != 167 * HOUR) err.add("Sommerzeit-Woche falsch");
        if (HardcoreRules.nextWeek(at(2026, 10, 19, 0, 0)) - at(2026, 10, 19, 0, 0) != 169 * HOUR) err.add("Winterzeit-Woche falsch");

        // drei Tode: 1 Stunde, 1 Stunde, dann bis zum Wochenwechsel
        State s = new State();
        HardcoreRules.roll(s, thu, c);
        if (HardcoreRules.lives(s, c) != 3 || HardcoreRules.banned(s, thu)) err.add("neuer Spieler nicht mit 3 Leben und frei");
        Death d1 = HardcoreRules.die(s, thu, c);
        if (d1.livesLeft() != 2 || d1.last() || d1.bannedUntil() != thu + HOUR) err.add("1. Tod: nicht 2 Leben und 1 Stunde Sperre");
        if (!HardcoreRules.banned(s, thu + HOUR - 1) || HardcoreRules.banned(s, thu + HOUR)) err.add("Sperre endet nicht nach genau 1 Stunde");
        Death d2 = HardcoreRules.die(s, thu + 2 * HOUR, c);
        if (d2.livesLeft() != 1 || d2.last() || d2.bannedUntil() != thu + 3 * HOUR) err.add("2. Tod: nicht 1 Leben und 1 Stunde Sperre");
        Death d3 = HardcoreRules.die(s, thu + 4 * HOUR, c);
        if (d3.livesLeft() != 0 || !d3.last() || d3.bannedUntil() != next) err.add("3. Tod: nicht bis zum Wochenwechsel gesperrt");
        if (!HardcoreRules.banned(s, next - 1) || HardcoreRules.banned(s, next)) err.add("Wochen-Sperre endet nicht am Montag um 00:00 Uhr");
        // neue Woche: wieder alle Leben, keine Belohnung (es gab Tode), Streak 0
        List<Payout> none = HardcoreRules.roll(s, next + MIN, c);
        if (!none.isEmpty() || HardcoreRules.lives(s, c) != 3 || s.streak != 0 || s.week != next) err.add("Wochenwechsel nach Toden falsch");

        // letzter Tod kurz vor dem Wochenwechsel: trotzdem die volle Stunde, danach sind die Leben wieder da
        State late = new State();
        HardcoreRules.roll(late, thu, c);
        late.deaths = 2;
        Death dl = HardcoreRules.die(late, next - 10 * MIN, c);
        if (!dl.last() || dl.bannedUntil() != next + 50 * MIN) err.add("letzter Tod kurz vor Montag: nicht 1 Stunde Sperre");
        HardcoreRules.roll(late, next + MIN, c);
        if (HardcoreRules.lives(late, c) != 3 || !HardcoreRules.banned(late, next + MIN)) err.add("Sperre läuft nicht über den Wochenwechsel weiter");
        // Tod genau zum Wochenwechsel zählt zur neuen Woche
        State edge = new State();
        HardcoreRules.roll(edge, thu, c);
        edge.minutes = 500;
        List<Payout> pe = HardcoreRules.roll(edge, next, c);
        HardcoreRules.die(edge, next, c);
        if (pe.size() != 1 || edge.week != next || edge.deaths != 1 || edge.streak != 0) err.add("Tod genau zum Wochenwechsel falsch gezählt");

        // Wochen ohne Tod: Streak 1, 2, 3 mit Belohnung mal 1, 2, 3 und Meilenstein bei 2
        State w = new State();
        HardcoreRules.roll(w, thu, c);
        long t = thu;
        for (int k = 1; k <= 3; k++) {
            w.minutes = 120;
            t += 7 * DAY;
            List<Payout> p = HardcoreRules.roll(w, t, c);
            if (p.size() != 1 || p.get(0).streak() != k || p.get(0).multiplier() != k || p.get(0).coins() != 2500L * k || p.get(0).xp() != 500L * k) {
                err.add("Belohnung in Woche " + k + " falsch");
                break;
            }
            if ((k == 2) != p.get(0).extras().equals(List.of("jewels:50"))) err.add("Meilenstein bei Streak " + k + " falsch");
        }
        // zu wenig gespielt: keine Belohnung, die Streak bleibt (oder fällt, wenn so eingestellt)
        w.minutes = 119;
        State strict = w.copy();
        if (!HardcoreRules.roll(w, t + 7 * DAY, c).isEmpty() || w.streak != 3) err.add("Woche mit zu wenig Spielzeit falsch (Streak bleibt)");
        if (!HardcoreRules.roll(strict, t + 7 * DAY, cfg(false, 0)).isEmpty() || strict.streak != 0) err.add("Woche mit zu wenig Spielzeit falsch (Streak fällt)");
        // ein Tod setzt die Streak auf 0, die Woche bringt nichts mehr
        w.minutes = 300;
        Death dw = HardcoreRules.die(w, t + 8 * DAY, c);
        if (dw.lostStreak() != 3 || w.streak != 0 || !HardcoreRules.roll(w, t + 14 * DAY, c).isEmpty()) err.add("Tod beendet Streak und Belohnung nicht");
        // lange Pause: nur die gespielte Woche zählt, danach kommt nichts mehr
        State gone = new State();
        HardcoreRules.roll(gone, thu, c);
        gone.minutes = 200;
        List<Payout> pg = HardcoreRules.roll(gone, thu + 70 * DAY, c);
        if (pg.size() != 1 || gone.streak != 1 || gone.week != HardcoreRules.weekStart(thu + 70 * DAY) || gone.minutes != 0) err.add("lange Pause falsch abgerechnet");
        State gone2 = new State();
        HardcoreRules.roll(gone2, thu, c);
        gone2.minutes = 200;
        if (HardcoreRules.roll(gone2, thu + 70 * DAY, cfg(false, 0)).size() != 1 || gone2.streak != 0) err.add("lange Pause mit fallender Streak falsch");
        // Obergrenze des Multiplikators
        if (cfg(true, 2).multiplier(5) != 2 || cfg(true, 0).multiplier(5) != 5 || cfg(true, 0).multiplier(0) != 1) err.add("Multiplikator-Grenze falsch");
        // Texte
        if (!HardcoreRules.span(HOUR).equals("1 Std") || !HardcoreRules.span(59 * MIN).equals("59 Min")
                || !HardcoreRules.span(2 * DAY + 3 * HOUR).equals("2 Tage 3 Std") || !HardcoreRules.span(40_000).equals("40 Sek")) err.add("Dauer-Texte falsch");
    }

    /** Der echte Dienst mit den Werten aus der config.yml, ein erfundener Spieler, keine Auszahlung. */
    private static void service(HardcoreService sv, List<String> err) {
        Cfg c = sv.cfg();
        if (c.lives() < 1 || c.banMillis() < 0 || c.minMinutes() < 1) err.add("config: Leben, Sperre oder Mindestzeit ungültig");
        for (Map.Entry<Integer, List<String>> m : c.milestones().entrySet()) {
            for (String prize : m.getValue()) if (!HardcoreService.validPrize(prize)) err.add("config: Meilenstein " + m.getKey() + " mit \"" + prize + "\"");
        }
        if (HardcoreScreen.rules(c).size() != 4) err.add("Regel-Zeilen fehlen");
        if (!ModeService.PLAY_MODES.contains(ModeService.HARDCORE) || !ModeService.label(ModeService.HARDCORE).equals("Hardcore SMP")
                || !ModeService.hasCurrency(ModeService.HARDCORE, "xp")) err.add("Modus nicht vollständig angemeldet");

        UUID id = UUID.randomUUID();
        List<String> paid = new ArrayList<>();
        sv.dryRun(id, paid, x -> {
            long now = System.currentTimeMillis();
            if (sv.view(x).lives() != c.lives() || sv.banned(x)) err.add("Dienst: neuer Spieler nicht frei mit allen Leben");
            // alle Leben verlieren
            Death last = null;
            for (int i = 0; i < c.lives(); i++) last = sv.die(x, now + i);
            HardcoreService.View v = sv.view(x);
            if (last == null || !last.last() || v.lives() != 0 || (c.banMillis() > 0 && !sv.banned(x))) err.add("Dienst: nach allen Toden nicht gesperrt");
            if (last != null && last.bannedUntil() < HardcoreRules.nextWeek(HardcoreRules.weekStart(now))) err.add("Dienst: letzte Sperre endet vor dem Wochenwechsel");
            if (sv.deathText(last).isBlank()) err.add("Dienst: Text zum Tod fehlt");
            // Admin: entsperren gibt ein Leben zurück, reset alle
            sv.unban(x);
            if (sv.banned(x) || sv.view(x).lives() != 1) err.add("Dienst: entsperren falsch");
            sv.reset(x, true);
            if (sv.view(x).lives() != c.lives() || sv.view(x).streak() != 0) err.add("Dienst: reset falsch");
            if (sv.setLives(x, 1) != 1) err.add("Dienst: Leben setzen falsch");
            sv.reset(x, true);
            // eine volle Woche ohne Tod: Belohnung mal 1 aufs Konto, Meldung wartet, bis der Spieler kommt
            State s = sv.raw(x);
            s.week = HardcoreRules.weekStart(HardcoreRules.weekStart(now) - 1);
            s.minutes = c.minMinutes();
            paid.clear();
            sv.settleAt(x, now);
            if (!paid.contains("coins " + c.coins()) || !paid.contains("xp " + c.xp())) err.add("Dienst: Wochen-Belohnung nicht ausgezahlt (" + paid + ")");
            if (sv.view(x).streak() != 1 || sv.inboxOf(x).isEmpty()) err.add("Dienst: Streak oder Meldung nach der Woche fehlt");
            // Admin-Test „Woche jetzt“: zweite Woche, Belohnung mal 2
            sv.setMinutes(x, c.minMinutes());
            paid.clear();
            boolean again = sv.endWeekNow(x);
            int m = c.multiplier(2);
            if (!again || !paid.contains("coins " + c.coins() * m) || sv.view(x).streak() != 2) err.add("Dienst: zweite Woche falsch (" + paid + ")");
            for (String prize : c.milestones().getOrDefault(2, List.of())) {
                if (prize.startsWith("jewels:") && !paid.contains("jewels " + prize.substring(7).trim())) err.add("Dienst: Meilenstein-Juwelen fehlen");
            }
            // zu wenig gespielt: nichts
            paid.clear();
            if (sv.endWeekNow(x) || !paid.isEmpty()) err.add("Dienst: Belohnung ohne Spielzeit");
        });
        if (sv.known(id)) err.add("Dienst: Test-Spieler nicht entfernt");
    }
}
