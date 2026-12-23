package de.kuby.kubysurvival.marry;

import de.kuby.kubysurvival.marry.BankService.Account;
import de.kuby.kubysurvival.marry.BankService.Entry;
import de.kuby.kubysurvival.marry.BankService.Type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Kontobuch der Survival-Bank ohne Bukkit und Dateien, damit {@link BankBookCheck} jeden Absturz durchspielen kann.
 *
 * <p>Das Konto liegt in bank.yml, das Spielergeld im Spielerstand (profiles.yml). Jede Buchung läuft deshalb so ab:
 * Konto ändern und mit dem Vermerk „Buchung n offen, vorher war es so“ speichern, dann Spielergeld und Nummer n in einem
 * Zug speichern, dann den Vermerk löschen. Steht beim Start noch ein Vermerk da, entscheidet die Nummer im Spielerstand:
 * gleich n = Buchung gilt, sonst zurück auf den Stand vorher.
 */
public final class BankBook {

    static final int LOG_SIZE = 30;
    static final String LOCKED = "Die Bank ist gerade gesperrt. Bitte sag dem Team Bescheid.";
    static final String FAILED = "Die Buchung konnte nicht gespeichert werden. Dein Geld ist unverändert.";
    static final String NOT_SAVED = "Das konnte nicht gespeichert werden. Bitte versuch es noch einmal.";

    /** Geld der Spieler in Survival. */
    public interface Purse {
        /**
         * Ändert das Geld aller Genannten und speichert es zusammen mit der Nummer tx beim Spieler actor, alles in einem
         * Zug. false = nichts geändert, nichts gespeichert.
         */
        boolean book(UUID actor, long tx, Map<UUID, Long> deltas, String label);
    }

    /** Schreibt den ganzen Stand in einem Zug, false = alter Stand liegt noch da. */
    public interface Store {
        boolean write(Map<String, Object> state);
    }

    /** Offene Buchung: Nummer, wer sie ausgelöst hat, wessen Geld sie ändert und das Konto vorher. */
    private record Pending(long tx, UUID actor, List<UUID> people, String id, Map<String, Object> before) {}

    /** Geklärte Buchung nach einem Absturz. */
    public record Recovered(UUID actor, List<UUID> people, boolean booked) {}

    private final Purse purse;
    private final Store store;
    private final Map<String, Account> accounts = new LinkedHashMap<>();
    /** Einträge, die sich nicht lesen lassen: bleiben genau so in der Datei stehen. */
    private final Map<String, Object> unreadable = new LinkedHashMap<>();
    private Pending pending;
    private long lastTx;
    private long nextId = 1;
    private String place;
    private boolean locked;

    public BankBook(Purse purse, Store store) {
        this.purse = purse;
        this.store = store;
    }

    /** Datei unlesbar: nichts mehr ändern, damit sie nicht überschrieben wird. */
    public synchronized void lock() { locked = true; }
    public synchronized boolean locked() { return locked; }
    public synchronized List<Account> all() { return List.copyOf(accounts.values()); }
    public synchronized Account get(String id) { return id == null ? null : accounts.get(id); }
    public synchronized Set<String> unreadable() { return new LinkedHashSet<>(unreadable.keySet()); }
    public synchronized String place() { return place; }

    public synchronized boolean save() { return !locked && store.write(export()); }

    public synchronized String place(String where) {
        if (locked) return LOCKED;
        String old = place;
        place = where;
        if (store.write(export())) return null;
        place = old;
        return NOT_SAVED;
    }

    // ---------- Konten (ohne Geld) ----------

    public synchronized String open(Type type, String name, UUID owner, List<UUID> members) {
        if (locked) return LOCKED;
        long number = nextId;
        String prefix = type == Type.EHE ? "ehe-" : "konto-";
        while (accounts.containsKey(prefix + nextId) || unreadable.containsKey(prefix + nextId)) nextId++;
        Account a = new Account(prefix + nextId++, type, name, owner);
        a.members.addAll(members);
        accounts.put(a.id, a);
        if (store.write(export())) return null;
        accounts.remove(a.id);
        nextId = number;
        return NOT_SAVED;
    }

    /** Mitglied aufnehmen (in = true) oder entfernen. Das Geld bleibt im Konto. */
    public synchronized String member(Account a, UUID who, boolean in) {
        if (locked) return LOCKED;
        List<UUID> before = List.copyOf(a.members);
        if (in) a.members.add(who);
        else a.members.remove(who);
        if (store.write(export())) return null;
        a.members.clear();
        a.members.addAll(before);
        return NOT_SAVED;
    }

    // ---------- Geld ----------

    /** delta positiv = einzahlen, negativ = abheben. */
    public synchronized String move(Account a, UUID who, long delta, long now) {
        if (locked) return LOCKED;
        if (delta == 0 || delta == Long.MIN_VALUE || accounts.get(a.id) != a || !a.has(who)) return FAILED;
        if (delta < 0 ? a.balance < -delta : a.balance > Long.MAX_VALUE / 4 - delta) return FAILED;
        String label = (delta > 0 ? "Bank: Einzahlung " : "Bank: Abhebung ") + a.name;
        return transact(a, who, Map.of(who, -delta), label, () -> {
            a.balance += delta;
            a.log.addFirst(new Entry(now, who, delta));
            while (a.log.size() > LOG_SIZE) a.log.removeLast();
        });
    }

    /** Konto löschen und das Geld gleichmäßig verteilen, der Rest der Teilung geht an rest. */
    public synchronized String close(Account a, UUID actor, UUID rest) {
        if (locked) return LOCKED;
        if (accounts.get(a.id) != a) return FAILED;
        Map<UUID, Long> shares = shares(a, rest);
        if (!shares.isEmpty()) return transact(a, actor, shares, "Bank: Auflösung " + a.name, () -> accounts.remove(a.id));
        Map<String, Account> before = new LinkedHashMap<>(accounts);
        accounts.remove(a.id);
        if (store.write(export())) return null;
        accounts.clear();
        accounts.putAll(before);
        return NOT_SAVED;
    }

    public static Map<UUID, Long> shares(Account a, UUID rest) {
        Map<UUID, Long> out = new LinkedHashMap<>();
        if (a.balance <= 0 || a.members.isEmpty()) return out;
        long each = a.balance / a.members.size(), left = a.balance % a.members.size();
        UUID to = a.members.contains(rest) ? rest : a.members.get(0);
        for (UUID m : a.members) {
            long amount = each + (m.equals(to) ? left : 0);
            if (amount > 0) out.merge(m, amount, Long::sum);
        }
        return out;
    }

    /** Die einzige Stelle, an der Geld zwischen Spieler und Bank wandert. */
    private String transact(Account a, UUID actor, Map<UUID, Long> deltas, String label, Runnable change) {
        Map<String, Account> list = new LinkedHashMap<>(accounts);
        long balance = a.balance;
        List<Entry> log = List.copyOf(a.log);
        pending = new Pending(++lastTx, actor, List.copyOf(deltas.keySet()), a.id, write(a));
        change.run();
        boolean noted = store.write(export());
        if (noted && purse.book(actor, lastTx, deltas, label)) {
            pending = null;
            store.write(export());   // schlägt das fehl, löscht das nächste Speichern den Vermerk; die Buchung gilt schon
            return null;
        }
        accounts.clear();
        accounts.putAll(list);
        a.balance = balance;
        a.log.clear();
        a.log.addAll(log);
        pending = null;
        if (noted) store.write(export());
        return FAILED;
    }

    /** Nach dem Laden: offene Buchung klären. booked = steht die Nummer im gespeicherten Spielerstand? */
    public synchronized Recovered recover(BiPredicate<UUID, Long> booked) {
        if (pending == null || locked) return null;
        Pending p = pending;
        boolean ok = booked.test(p.actor(), p.tx());
        if (!ok) accounts.put(p.id(), read(p.id(), p.before()));
        pending = null;
        if (!store.write(export())) {
            pending = p;
            locked = true;
        }
        return new Recovered(p.actor(), p.people(), ok);
    }

    // ---------- Speichern und Laden (gleiches Format wie bisher, dazu „nummer“ und „offen“) ----------

    synchronized Map<String, Object> export() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("next-id", nextId);
        out.put("nummer", lastTx);
        if (place != null) out.put("bank-ort", place);
        Map<String, Object> list = new LinkedHashMap<>(unreadable);
        for (Account a : accounts.values()) list.put(a.id, write(a));
        out.put("konten", list);
        if (pending != null) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nummer", pending.tx());
            m.put("spieler", pending.actor().toString());
            m.put("betroffen", pending.people().stream().map(UUID::toString).toList());
            m.put("id", pending.id());
            m.put("konto", pending.before());
            out.put("offen", m);
        }
        return out;
    }

    /** Wirft bei einem kaputten Vermerk oder Aufbau, dann gehört die Bank gesperrt. Einzelne kaputte Konten bleiben liegen. */
    synchronized void load(Map<String, Object> state) {
        nextId = Math.max(1, num(state.get("next-id"), 1));
        lastTx = num(state.get("nummer"), 0);
        place = state.get("bank-ort") == null ? null : state.get("bank-ort").toString();
        if (state.get("konten") != null) {
            map(state.get("konten")).forEach((id, v) -> {
                try {
                    accounts.put(id, read(id, map(v)));
                } catch (RuntimeException e) {
                    unreadable.put(id, v);
                }
            });
        }
        if (state.get("offen") == null) return;
        Map<String, Object> m = map(state.get("offen"));
        List<UUID> people = new ArrayList<>();
        for (Object o : (List<?>) m.get("betroffen")) people.add(UUID.fromString(o.toString()));
        String id = m.get("id").toString();
        Map<String, Object> before = map(m.get("konto"));
        read(id, before);
        long tx = num(m.get("nummer"), -1);
        if (tx <= 0) throw new IllegalStateException("Vermerk ohne Nummer");
        pending = new Pending(tx, UUID.fromString(m.get("spieler").toString()), people, id, before);
    }

    private static Map<String, Object> write(Account a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("typ", a.type.name());
        m.put("name", a.name);
        m.put("besitzer", a.owner.toString());
        m.put("mitglieder", a.members.stream().map(UUID::toString).toList());
        m.put("stand", a.balance);
        List<Object> log = new ArrayList<>();
        for (Entry e : a.log) log.add(e.time() + ";" + e.who() + ";" + e.amount());
        m.put("verlauf", log);
        return m;
    }

    private static Account read(String id, Map<String, Object> m) {
        Object name = m.get("name");
        Account a = new Account(id, Type.valueOf(String.valueOf(m.getOrDefault("typ", "FREUNDE"))), name == null ? "Konto" : name.toString(),
                UUID.fromString(String.valueOf(m.get("besitzer"))));
        if (m.get("mitglieder") != null) for (Object o : (List<?>) m.get("mitglieder")) a.members.add(UUID.fromString(o.toString()));
        a.balance = Math.max(0, num(m.get("stand"), 0));
        if (m.get("verlauf") != null) {
            for (Object o : (List<?>) m.get("verlauf")) {
                String[] p = o.toString().split(";");
                if (p.length == 3) a.log.addLast(new Entry(Long.parseLong(p[0]), UUID.fromString(p[1]), Long.parseLong(p[2])));
            }
        }
        return a;
    }

    private static long num(Object o, long missing) {
        if (o == null) return missing;
        if (o instanceof Number n && !(o instanceof java.math.BigInteger)) return n.longValue();
        throw new IllegalStateException("Zahl unlesbar: " + o);
    }

    private static Map<String, Object> map(Object o) {
        if (!(o instanceof Map<?, ?> m)) throw new IllegalStateException("Abschnitt fehlt");
        Map<String, Object> out = new LinkedHashMap<>();
        m.forEach((k, v) -> out.put(String.valueOf(k), v));
        return out;
    }
}
