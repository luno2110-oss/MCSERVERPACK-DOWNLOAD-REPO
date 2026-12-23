package de.kuby.kubysurvival.marry;

import de.kuby.kubysurvival.marry.BankService.Account;
import de.kuby.kubysurvival.marry.BankService.Type;
import org.yaml.snakeyaml.Yaml;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Geldtests der Survival-Bank: Absturz und Schreibfehler an jedem Schritt, alte Dateien, Zufallsbuchungen. */
public final class BankBookCheck {

    private static final class Crash extends RuntimeException {}

    /** Zwei „Dateien“ als Text (wie auf der Platte) und das Geld im Speicher. Jeder Schreibzugriff ist ein Schritt. */
    private static final class World implements BankBook.Purse, BankBook.Store {
        String bankFile;
        Map<UUID, Long> money = new HashMap<>(), savedMoney = new HashMap<>();
        Map<UUID, Long> savedMarker = new HashMap<>();
        int step, crashAt = -1, failAt = -1;
        boolean crashAfter;

        /** true = Schreiben klappt. Absturz vor oder nach dem Schreiben. */
        private boolean disk(Runnable write) {
            int s = step++;
            if (s == failAt) return false;
            if (s == crashAt && !crashAfter) throw new Crash();
            write.run();
            if (s == crashAt) throw new Crash();
            return true;
        }

        @Override public boolean write(Map<String, Object> state) {
            String text = new Yaml().dump(state);
            return disk(() -> bankFile = text);
        }

        @Override public boolean book(UUID actor, long tx, Map<UUID, Long> deltas, String label) {
            Map<UUID, Long> next = new HashMap<>(money);
            for (var d : deltas.entrySet()) {
                long n = Math.addExact(next.getOrDefault(d.getKey(), 0L), d.getValue());
                if (n < 0) return false;
                next.put(d.getKey(), n);
            }
            if (!disk(() -> {
                savedMoney = new HashMap<>(next);
                savedMarker.put(actor, tx);
            })) return false;
            money = next;
            return true;
        }

        BankBook start() {
            step = 0;
            crashAt = failAt = -1;
            money = new HashMap<>(savedMoney);
            BankBook b = new BankBook(this, this);
            if (bankFile != null) b.load(new Yaml().load(bankFile));
            b.recover((id, tx) -> savedMarker.getOrDefault(id, 0L).equals(tx));
            return b;
        }

        long total(BankBook b) {
            long sum = 0;
            for (Account a : b.all()) sum += a.balance;
            for (long m : money.values()) sum += m;
            return sum;
        }
    }

    private interface Act {
        String run(BankBook b, Account a);
    }

    private static final UUID A = new UUID(1, 1), B = new UUID(1, 2), C = new UUID(1, 3);

    private BankBookCheck() {}

    public static void main(String[] args) {
        String e = run();
        System.out.println(e == null ? "Survival-Bank: alles in Ordnung" : e);
        if (e != null) System.exit(1);
    }

    /** null = alles in Ordnung, sonst der erste Fehler. */
    public static String run() {
        try {
            steps();
            files();
            random();
            return null;
        } catch (IllegalStateException e) {
            return e.getMessage();
        }
    }

    private static void need(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("Survival-Bank: " + what);
    }

    private static World world() {
        World w = new World();
        for (UUID u : List.of(A, B, C)) w.savedMoney.put(u, 1000L);
        BankBook b = w.start();
        need(b.open(Type.FREUNDE, "Kasse", A, List.of(A, B, C)) == null, "eröffnen");
        need(b.move(b.all().get(0), A, 500, 1) == null, "erste Einzahlung");
        return w;
    }

    private static void steps() {
        Map<String, Act> acts = new LinkedHashMap<>();
        acts.put("Einzahlen", (b, a) -> b.move(a, B, 100, 2));
        acts.put("Abheben", (b, a) -> b.move(a, B, -100, 2));
        acts.put("Auflösen", (b, a) -> b.close(a, A, A));
        acts.put("Scheidung", (b, a) -> b.close(a, B, C));
        for (var act : acts.entrySet()) {
            // ohne Störung: das ist der Stand danach
            World ref = world();
            String before = ref.bankFile + ref.savedMoney;
            BankBook done = ref.start();
            need(act.getValue().run(done, done.all().get(0)) == null, act.getKey() + " klappt nicht");
            need(ref.step == 3, act.getKey() + " braucht " + ref.step + " Schritte statt 3");
            need(ref.total(done) == 3000, act.getKey() + " ändert die Geldmenge");
            Map<UUID, Long> after = new HashMap<>(ref.money);
            for (int s = 0; s < 3; s++) {
                for (int mode = 0; mode < 3; mode++) {
                    String name = act.getKey() + ", " + (mode == 0 ? "Fehler bei" : mode == 1 ? "Absturz vor" : "Absturz nach") + " Schritt " + (s + 1);
                    World w = world();
                    BankBook b = w.start();
                    if (mode == 0) w.failAt = s;
                    else w.crashAt = s;
                    w.crashAfter = mode == 2;
                    String err = null;
                    try {
                        err = act.getValue().run(b, b.all().get(0));
                        need(mode == 0, name + ": kein Absturz");
                        need((err == null) == (s == 2), name + ": falsche Meldung");
                        need(w.total(b) == 3000, name + ": Geldmenge im Speicher");
                        need(w.money.equals(err == null ? after : world().savedMoney), name + ": Geldbeutel falsch");
                    } catch (Crash c) {
                        need(mode != 0, name + ": Absturz");
                    }
                    BankBook again = w.start();
                    need(w.total(again) == 3000, name + ": Geldmenge nach Neustart " + w.total(again));
                    boolean booked = s == 2 || (s == 1 && mode == 2);
                    need(w.money.equals(booked ? after : world().savedMoney), name + ": Geldbeutel nach Neustart");
                    need(!again.export().containsKey("offen"), name + ": Vermerk bleibt stehen");
                    BankBook third = w.start();
                    need(w.total(third) == 3000, name + ": Geldmenge nach zweitem Neustart");
                    if (!third.all().isEmpty()) need(third.move(third.all().get(0), C, 7, 3) == null && w.total(third) == 3000, name + ": danach buchen");
                    if (!booked) need(third.all().size() == 1, name + ": Konto fehlt");
                }
            }
            need(!before.isEmpty(), "Ausgangsstand");
        }
        // Klärung selbst wird unterbrochen
        World w = world();
        BankBook b = w.start();
        w.crashAt = 1;
        try {
            b.close(b.all().get(0), A, A);
        } catch (Crash ignored) { }
        w.step = 0;
        w.failAt = 0;
        w.money = new HashMap<>(w.savedMoney);
        BankBook stuck = new BankBook(w, w);
        stuck.load(new Yaml().load(w.bankFile));
        stuck.recover((id, tx) -> w.savedMarker.getOrDefault(id, 0L).equals(tx));
        need(stuck.locked() && stuck.move(stuck.all().get(0), A, 1, 1) != null, "Bank nach gescheiterter Klärung nicht gesperrt");
        BankBook ok = w.start();
        need(!ok.locked() && w.total(ok) == 3000, "Klärung im zweiten Anlauf");
        // Grenzen
        Account a = ok.all().get(0);
        need(ok.move(a, A, 0, 1) != null && ok.move(a, A, 100_000, 1) != null && ok.move(a, A, -501, 1) != null
                && ok.move(a, new UUID(9, 9), -1, 1) != null && ok.move(a, A, Long.MIN_VALUE, 1) != null, "ungültige Buchung geht durch");
        need(w.total(ok) == 3000 && a.balance == 500, "ungültige Buchung ändert Geld");
        Map<UUID, Long> sh = BankBook.shares(a, B);
        need(sh.get(A) == 166 && sh.get(B) == 168 && sh.get(C) == 166, "Anteile falsch");
        need(ok.close(a, A, A) == null && ok.close(a, A, A) != null && w.total(ok) == 3000, "doppelt aufgelöst");
    }

    private static void files() {
        // Datei, wie sie die alte Bank geschrieben hat, dazu ein kaputtes Konto
        World w = new World();
        w.bankFile = "next-id: 4\nbank-ort: world;1.0;64.0;2.0;0.0;0.0\nkonten:\n  ehe-1:\n    typ: EHE\n    name: Ehe-Konto\n    besitzer: " + A
                + "\n    mitglieder:\n    - " + A + "\n    - " + B + "\n    stand: 12345\n    verlauf:\n    - 17;" + A + ";12345\n  konto-3:\n    typ: FREUNDE\n"
                + "    name: Kaputt\n    besitzer: niemand\n    stand: 777\n";
        BankBook b = w.start();
        need(b.all().size() == 1 && b.get("ehe-1").balance == 12345 && b.get("ehe-1").log.size() == 1 && b.get("ehe-1").type == Type.EHE, "alte Datei");
        need("world;1.0;64.0;2.0;0.0;0.0".equals(b.place()), "Ort der Bank");
        need(b.save() && w.bankFile.contains("777") && w.bankFile.contains("niemand"), "unlesbares Konto geht verloren");
        need(b.open(Type.FREUNDE, "Neu", A, List.of(A)) == null && b.get("konto-4") != null, "Nummer des neuen Kontos");
        String good = w.bankFile;
        b.lock();
        need(b.open(Type.FREUNDE, "X", A, List.of(A)) != null && !b.save() && b.move(b.get("ehe-1"), A, -1, 1) != null
                && b.close(b.get("ehe-1"), A, A) != null && good.equals(w.bankFile), "gesperrte Bank ändert die Datei");
        // Schreibfehler bei Mitgliedern
        BankBook c = w.start();
        w.failAt = 0;
        need(c.member(c.get("ehe-1"), C, true) != null && !c.get("ehe-1").has(C), "Mitglied trotz Schreibfehler");
    }

    private static void random() {
        Random r = new Random(5);
        World w = world();
        BankBook b = w.start();
        UUID[] who = {A, B, C};
        for (int i = 0; i < 1500; i++) {
            w.step = 0;
            w.failAt = r.nextInt(12);
            w.crashAt = r.nextInt(12);
            w.crashAfter = r.nextBoolean();
            try {
                if (b.all().isEmpty()) b.open(Type.FREUNDE, "K" + i, A, List.of(A, B, C));
                else if (r.nextInt(20) == 0) b.close(b.all().get(0), who[r.nextInt(3)], A);
                else b.move(b.all().get(0), who[r.nextInt(3)], r.nextInt(801) - 400, i);
            } catch (Crash c) {
                b = w.start();
            }
            need(w.total(b) == 3000, "Zufallstest Runde " + i + ": " + w.total(b));
        }
    }
}
