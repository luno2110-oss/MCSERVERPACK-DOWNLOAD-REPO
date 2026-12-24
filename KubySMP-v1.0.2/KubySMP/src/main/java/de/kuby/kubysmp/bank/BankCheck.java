package de.kuby.kubysmp.bank;

import org.yaml.snakeyaml.Yaml;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Selbsttest der SMP-Bank: rechnet mit erfundenen Spielern und einer Platte im Speicher durch, dass nie Geld entsteht
 * oder verschwindet. Absturz heißt hier: an einer beliebigen Stelle abbrechen und nur mit dem weitermachen, was auf der
 * Platte liegt. Läuft im SELFTEST und lokal über {@link #main}.
 */
public final class BankCheck {

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3), D = new UUID(0, 4);
    private static final BankLedger.Rules RULES = new BankLedger.Rules(2, 3, 1_000_000, 60_000, 1000);

    private BankCheck() {}

    private static final class Crash extends RuntimeException {}

    /** Geldbeutel und Platte. step zählt jeden Zugriff, bei crashAt bricht alles ab, bei failAt schlägt er nur fehl. */
    private static final class World implements BankLedger.Purse, BankLedger.Store {
        final Map<UUID, Long> money = new HashMap<>(), marker = new HashMap<>();
        Map<UUID, Long> diskMoney = new HashMap<>(), diskMarker = new HashMap<>();
        String diskBank;
        int step, crashAt = -1, failAt = -1;
        BankLedger bank = new BankLedger(this, this, RULES);

        World(long each) {
            for (UUID id : new UUID[]{A, B, C, D}) money.put(id, each);
            diskMoney.putAll(money);
            write(bank.export());
            step = 0;
        }

        /** false = dieser Schritt soll fehlschlagen. */
        private boolean step() {
            int s = step++;
            if (s == crashAt) throw new Crash();
            return s != failAt;
        }

        @Override public boolean write(Map<String, Object> state) {
            if (!step()) return false;
            diskBank = new Yaml().dump(state);
            step();   // Absturz direkt nach dem Schreiben
            return true;
        }

        @Override public long balance(UUID id) { return money.getOrDefault(id, 0L); }

        @Override public boolean add(UUID id, long delta, String label) {
            if (!step() || balance(id) + delta < 0) return false;
            money.merge(id, delta, Long::sum);
            return true;
        }

        @Override public long marker(UUID id) { return marker.getOrDefault(id, 0L); }

        @Override public void marker(UUID id, long tx) { marker.put(id, tx); }

        @Override public boolean persist(UUID id) {
            if (!step()) return false;
            diskMoney = new HashMap<>(money);
            diskMarker = new HashMap<>(marker);
            step();
            return true;
        }

        /** Neustart: nur was auf der Platte liegt, zählt. */
        void restart() {
            crashAt = failAt = -1;
            money.clear();
            money.putAll(diskMoney);
            marker.clear();
            marker.putAll(diskMarker);
            bank = new BankLedger(this, this, RULES);
            bank.load(new Yaml().load(diskBank));
            bank.recover((id, tx) -> marker(id) == tx);
        }

        long total() {
            long sum = bank.total();
            for (long v : money.values()) sum += v;
            return sum;
        }

        int account() { return bank.all().get(0).id; }
    }

    /** null = alles in Ordnung, sonst was nicht stimmt. */
    public static String run() {
        try {
            limits();
            people();
            dissolve();
            for (int kind = 0; kind < 3; kind++) crashes(kind);
            random();
            threads();
            broken();
            return null;
        } catch (IllegalStateException e) {
            return "SMP-Bank: " + e.getMessage();
        }
    }

    private static void ok(String err) {
        if (err != null) throw new IllegalStateException("ging nicht: " + err);
    }

    private static void no(String what, String err) {
        if (err == null) throw new IllegalStateException(what + " hätte nicht gehen dürfen");
    }

    private static void same(String what, long want, long got) {
        if (want != got) throw new IllegalStateException(what + ": erwartet " + want + ", ist " + got);
    }

    private static World shared(long each, long inBank) {
        World w = new World(each);
        ok(w.bank.open(A, "Anna", "Shop-Kasse", 0));
        join(w, B, "Ben");
        if (inBank > 0) ok(w.bank.deposit(A, w.account(), inBank, 0));
        w.step = 0;
        return w;
    }

    private static void join(World w, UUID id, String name) {
        ok(w.bank.invite(A, w.account(), id, name, 0));
        ok(w.bank.accept(id, name, w.account(), 0));
    }

    /** Beträge, Doppelklick, Grenzen, Überlauf. */
    private static void limits() {
        World w = shared(5000, 0);
        int acc = w.account();
        for (long bad : new long[]{0, -1, -5000, Long.MIN_VALUE}) {
            no("Einzahlung " + bad, w.bank.deposit(A, acc, bad, 0));
            no("Abhebung " + bad, w.bank.withdraw(A, acc, bad, 0));
        }
        no("Einzahlung ohne Geld", w.bank.deposit(A, acc, 5001, 0));
        ok(w.bank.deposit(A, acc, 2000, 0));
        no("Doppelklick", w.bank.deposit(A, acc, 2000, 50));
        ok(w.bank.withdraw(B, acc, 1500, 50));   // zwei Leute gleichzeitig: beide sehen 2000
        no("Abheben, was schon weg ist", w.bank.withdraw(A, acc, 2000, 2000));
        same("Konto", 500, w.bank.get(acc).balance());
        same("Ben", 6500, w.balance(B));
        no("Fremder zahlt ein", w.bank.deposit(C, acc, 10, 0));
        no("Fremder hebt ab", w.bank.withdraw(C, acc, 10, 0));
        no("Konto, das es nicht gibt", w.bank.deposit(A, 999, 10, 9000));
        same("Summe", 20_000, w.total());

        World full = shared(3_000_000, 1_000_000);
        no("volles Konto", full.bank.deposit(B, full.account(), 1, 5000));
        same("Summe volles Konto", 12_000_000, full.total());
        full.money.put(B, Long.MAX_VALUE - 5);
        no("voller Geldbeutel", full.bank.withdraw(B, full.account(), 6, 5000));
        ok(full.bank.withdraw(B, full.account(), 5, 5000));
        same("Geldbeutel", Long.MAX_VALUE, full.balance(B));
    }

    /** Rechte, Plätze, Austritt des Besitzers. */
    private static void people() {
        World w = shared(1000, 700);
        BankLedger b = w.bank;
        int acc = w.account();
        no("Mitglied lädt ein", b.invite(B, acc, C, "Cem", 0));
        no("Mitglied entfernt", b.kick(B, acc, A, 0));
        no("Mitglied benennt um", b.rename(B, acc, "Neuer Name", 0));
        no("Mitglied löst auf", b.dissolve(B, acc, 700));
        no("Annehmen ohne Einladung", b.accept(C, "Cem", acc, 0));
        ok(b.invite(A, acc, C, "Cem", 0));
        no("Einladung über dem Limit", b.invite(A, acc, D, "Dora", 0));
        no("abgelaufene Einladung", b.accept(C, "Cem", acc, 60_000));
        ok(b.invite(A, acc, C, "Cem", 60_000));
        ok(b.decline(C, acc, C, 60_001));
        no("gleich wieder eingeladen", b.invite(A, acc, C, "Cem", 60_002));
        ok(b.invite(A, acc, D, "Dora", 60_002));
        ok(b.accept(D, "Dora", acc, 60_003));
        ok(b.leave(A, acc, 60_004));
        if (!b.get(acc).isOwner(B)) throw new IllegalStateException("Nach dem Austritt gehört das Konto nicht dem ältesten Mitglied");
        no("Austritt, dann abheben", b.withdraw(A, acc, 1, 90_000));
        same("Geld nach Austritt", 700, b.get(acc).balance());
        ok(b.kick(B, acc, D, 90_000));
        no("letzte Person tritt aus", b.leave(B, acc, 90_000));
        same("Summe", 4000, w.total());
        ok(b.open(B, "Ben", "Zweites", 90_000));
        no("drittes Konto", b.open(B, "Ben", "Drittes", 90_000));
        for (String bad : new String[]{null, "", "ab", "  a  ", "x".repeat(25), "<red>Bank", "a;b;c", "...", "Zeile\nzwei\u0000"}) {
            no("Name " + bad, BankLedger.nameError(bad));
        }
        ok(BankLedger.nameError("Größte Kasse & Co!"));
    }

    /** Auflösen mit Rest, offline und mit falschem Stand. */
    private static void dissolve() {
        World w = shared(1000, 0);
        join(w, C, "Cem");
        int acc = w.account();
        ok(w.bank.deposit(A, acc, 1000, 5000));
        no("veraltete Rückfrage", w.bank.dissolve(A, acc, 999));
        ok(w.bank.dissolve(A, acc, 1000));
        same("Summe mit offenen Auszahlungen", 4000, w.total());
        w.restart();
        if (w.bank.payOut(A) == null || w.bank.payOut(B) == null) throw new IllegalStateException("Auszahlung fehlt");
        if (w.bank.payOut(A) != null) throw new IllegalStateException("Auszahlung doppelt");
        same("Besitzer bekommt den Rest", 334, w.balance(A));
        same("Ben", 1333, w.balance(B));
        w.restart();   // Cem war offline
        if (w.bank.payOut(C) == null) throw new IllegalStateException("Auszahlung für Offline-Spieler fehlt");
        same("Cem", 1333, w.balance(C));
        same("Summe", 4000, w.total());
    }

    private static void act(World w, int kind) {
        int acc = kind == 2 ? 0 : w.account();
        if (kind == 0) w.bank.deposit(B, acc, 300, 9000);
        else if (kind == 1) w.bank.withdraw(B, acc, 300, 9000);
        else w.bank.payOut(B);
    }

    /** An jeder Stelle einer Buchung abstürzen oder das Speichern scheitern lassen. */
    private static void crashes(int kind) {
        String name = new String[]{"Einzahlung", "Abhebung", "Auszahlung"}[kind];
        for (int at = 0; at < 14; at++) {
            for (boolean crash : new boolean[]{true, false}) {
                World w = shared(1000, 700);
                if (kind == 2) ok(w.bank.dissolve(A, w.account(), 700));
                w.step = 0;
                if (crash) w.crashAt = at;
                else w.failAt = at;
                try {
                    act(w, kind);
                } catch (Crash e) {
                    // genau das wird geprüft
                }
                String where = name + (crash ? ", Absturz bei Schritt " : ", Fehler bei Schritt ") + at;
                if (!crash) {
                    same(where, 4000, w.total());
                    w.failAt = -1;
                }
                w.restart();
                same(where + " nach Neustart", 4000, w.total());
                w.restart();
                same(where + " nach zweitem Neustart", 4000, w.total());
                act(w, kind);   // danach geht es normal weiter
                same(where + " und weiter", 4000, w.total());
            }
        }
    }

    /** Viele zufällige Aktionen mit Abstürzen und Fehlern dazwischen: die Summe bleibt immer gleich. */
    private static void random() {
        Random r = new Random(20261223);
        UUID[] ids = {A, B, C, D};
        World w = new World(100_000);
        long now = 0;
        for (int i = 0; i < 3000; i++) {
            now += 700;
            w.step = 0;
            w.crashAt = r.nextInt(6) == 0 ? r.nextInt(8) : -1;
            w.failAt = r.nextInt(6) == 0 ? r.nextInt(8) : -1;
            UUID p = ids[r.nextInt(4)], q = ids[r.nextInt(4)];
            var list = w.bank.all();
            BankLedger.Account a = list.isEmpty() ? null : list.get(r.nextInt(list.size()));
            int acc = a == null ? 0 : a.id;
            long amount = r.nextInt(60_000) - 1000L;
            boolean crashed = false;
            try {
                switch (r.nextInt(12)) {
                    case 0 -> w.bank.open(p, "P" + p.getLeastSignificantBits(), "Konto " + i, now);
                    case 1, 2, 3 -> w.bank.deposit(p, acc, amount, now);
                    case 4, 5, 6 -> w.bank.withdraw(p, acc, amount, now);
                    case 7 -> w.bank.invite(p, acc, q, "Q", now);
                    case 8 -> w.bank.accept(p, "P", acc, now);
                    case 9 -> w.bank.leave(p, acc, now);
                    case 10 -> {
                        if (a != null && r.nextInt(4) == 0) w.bank.dissolve(a.owner(), acc, a.balance());
                        else w.bank.kick(p, acc, q, now);
                    }
                    default -> w.bank.payOut(p);
                }
            } catch (Crash e) {
                crashed = true;
            }
            if (crashed) w.restart();
            w.crashAt = w.failAt = -1;
            same("Zufall, Schritt " + i, 400_000, w.total());
            for (UUID id : ids) if (w.balance(id) < 0) throw new IllegalStateException("negatives Geld in Schritt " + i);
        }
    }

    /** Zwei Threads heben gleichzeitig ab: zusammen nie mehr, als da ist. */
    private static void threads() {
        World w = shared(10_000, 10_000);
        w.bank.rules(new BankLedger.Rules(2, 3, 1_000_000, 60_000, 0));
        int acc = w.account();
        AtomicInteger done = new AtomicInteger();
        Thread[] ts = new Thread[2];
        for (int t = 0; t < 2; t++) {
            UUID id = t == 0 ? A : B;
            ts[t] = new Thread(() -> {
                for (int i = 0; i < 150; i++) if (w.bank.withdraw(id, acc, 100, i) == null) done.incrementAndGet();
            });
            ts[t].start();
        }
        for (Thread t : ts) {
            try {
                t.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException("unterbrochen");
            }
        }
        same("gleichzeitige Abhebungen", 100, done.get());
        same("Summe", 40_000, w.total());
    }

    /** Kaputte Datei wird abgelehnt, statt mit falschem Geld weiterzulaufen. */
    private static void broken() {
        World w = shared(1000, 500);
        for (String bad : new String[]{w.diskBank.replace("stand: 500", "stand: -500"), w.diskBank.replace("stand: 500", "stand: abc"),
                "", w.diskBank.substring(0, w.diskBank.indexOf("konten"))}) {
            boolean refused = false;
            try {
                Map<String, Object> m = new Yaml().load(bad);
                new BankLedger(w, w, RULES).load(m);
            } catch (RuntimeException e) {
                refused = true;
            }
            if (!refused) throw new IllegalStateException("kaputte Datei angenommen");
        }
        w.bank.lock();
        no("Buchung bei gesperrter Bank", w.bank.withdraw(A, w.account(), 1, 99_000));
    }

    public static void main(String[] args) {
        String err = run();
        System.out.println(err == null ? "SMP-Bank: alles in Ordnung" : err);
        if (err != null) System.exit(1);
    }
}
