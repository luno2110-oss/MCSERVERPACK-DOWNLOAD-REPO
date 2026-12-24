package de.kuby.kubysmp.bank;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

/**
 * Kontobuch der SMP-Bank: gemeinsame Konten, Mitglieder, Einladungen, Verlauf. Kennt weder Bukkit noch Dateien, damit
 * sich jede Buchung (auch Abstürze mittendrin) in {@link BankCheck} prüfen lässt.
 *
 * <p>Geld liegt in zwei Dateien: das Konto in der Bankdatei, das Spielergeld im Spielerstand. Damit es bei einem Absturz
 * nie doppelt oder weg ist, läuft jede Buchung so ab:
 * <ol>
 * <li>Konto ändern und mit dem Vermerk „Buchung n offen, vorher war es so“ speichern,</li>
 * <li>Spielergeld ändern und den Spielerstand zusammen mit der Nummer n speichern,</li>
 * <li>Vermerk löschen und wieder speichern.</li>
 * </ol>
 * Steht beim Start noch ein Vermerk da, entscheidet die Nummer im Spielerstand: gleich n = Buchung gilt, sonst zurück auf
 * den Stand vorher ({@link #recover}). Schlägt ein Schritt fehl, ohne dass der Server stirbt, wird alles zurückgenommen.
 */
public final class BankLedger {

    public static final int NAME_MIN = 3, NAME_MAX = 24;
    /** So viele Einträge merkt sich ein Konto (das Menü zeigt die letzten 10). */
    static final int LOG_KEEP = 30;
    /** Nach einer Absage oder Rücknahme: so lange keine neue Einladung derselben Person ins selbe Konto. */
    static final long REINVITE_MS = 10 * 60_000L;
    /** Nur Zeichen, die unsere Menüschrift hat (kein Punkt am Rand, kein MiniMessage). */
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9ÄÖÜäöüß .,_&!?'+-]+");

    /** Geldbeutel des Spielers samt gespeichertem Stand. */
    public interface Purse {
        long balance(UUID id);
        /** Ändert das Geld um delta, false = nicht möglich (dann ist nichts passiert). */
        boolean add(UUID id, long delta, String label);
        long marker(UUID id);
        void marker(UUID id, long tx);
        /** Spielerstand (Geld und Nummer) in einem Zug sichern, false = nicht gespeichert. */
        boolean persist(UUID id);
    }

    /** Schreibt den ganzen Stand in einem Zug, false = alter Stand liegt noch da. */
    public interface Store {
        boolean write(Map<String, Object> state);
    }

    public record Rules(int accounts, int people, long maxBalance, long inviteMs, long pauseMs) {}

    public enum Kind { OPEN, DEPOSIT, WITHDRAW, JOIN, LEAVE, KICK, OWNER, RENAME }

    /** Verlauf: wer, was, Betrag (nur bei Geld) und Kontostand danach. */
    public record Entry(long time, Kind kind, String who, long amount, long balance) {}

    public record Invite(String name, String by, long until) {}

    /** Offene Auszahlung aus einem aufgelösten Konto. */
    public record Payout(long amount, String from) {}

    public static final class Account {
        public final int id;
        private String name;
        private UUID owner;
        private long balance;
        private final Map<UUID, String> members = new LinkedHashMap<>();
        private final Map<UUID, Invite> invites = new LinkedHashMap<>();
        private final List<Entry> log = new ArrayList<>();

        private Account(int id) { this.id = id; }

        public String name() { return name; }
        public UUID owner() { return owner; }
        public long balance() { return balance; }
        /** Wer am längsten dabei ist, steht vorn. */
        public Map<UUID, String> members() { return new LinkedHashMap<>(members); }
        public Map<UUID, Invite> invites() { return new LinkedHashMap<>(invites); }
        /** Neueste zuerst. */
        public List<Entry> log() { return List.copyOf(log); }
        public boolean isOwner(UUID id) { return owner.equals(id); }
        public boolean isMember(UUID id) { return members.containsKey(id); }

        private void note(long now, Kind kind, String who, long amount) {
            log.add(0, new Entry(now, kind, who, amount, balance));
            while (log.size() > LOG_KEEP) log.remove(log.size() - 1);
        }
    }

    /** Offene Buchung: Nummer, Spieler und der Stand vorher. */
    private record Pending(long tx, UUID player, Map<String, Object> account, Payout payout) {}

    public static final String LOCKED = "Die Bank ist gerade gesperrt. Bitte sag dem Team Bescheid.";
    public static final String FAILED = "Die Buchung konnte nicht gespeichert werden. Dein Geld ist unverändert.";
    static final String GONE = "Dieses Konto gibt es nicht mehr.";
    static final String NO_MEMBER = "Du gehörst nicht zu diesem Konto.";
    static final String OWNER_ONLY = "Das darf nur der Besitzer des Kontos.";
    static final String WAIT = "Nicht so schnell, die letzte Buchung war gerade erst.";

    private final Purse purse;
    private final Store store;
    private volatile Rules rules;
    private final Map<Integer, Account> accounts = new LinkedHashMap<>();
    private final Map<UUID, Payout> payouts = new HashMap<>();
    private Pending pending;
    private long lastTx;
    private int lastId;
    private boolean locked;
    private final Map<UUID, Long> lastBooking = new HashMap<>();
    private final Map<String, Long> declined = new HashMap<>();

    public BankLedger(Purse purse, Store store, Rules rules) {
        this.purse = purse;
        this.store = store;
        this.rules = rules;
    }

    public Rules rules() { return rules; }
    public void rules(Rules r) { rules = r; }
    /** Datei unlesbar: nichts mehr buchen, damit der kaputte Stand nicht überschrieben wird. */
    public synchronized void lock() { locked = true; }
    public synchronized boolean locked() { return locked; }

    // ---------- Ansehen ----------

    public synchronized Account get(int id) { return accounts.get(id); }

    public synchronized List<Account> all() { return List.copyOf(accounts.values()); }

    public synchronized List<Account> of(UUID id) {
        return accounts.values().stream().filter(a -> a.isMember(id)).toList();
    }

    /** Konten mit offener Einladung für diesen Spieler. */
    public synchronized List<Account> invitesOf(UUID id, long now) {
        return accounts.values().stream().filter(a -> open(a, id, now)).toList();
    }

    public synchronized Payout payout(UUID id) { return payouts.get(id); }

    /** Freie Plätze: Mitglieder und offene Einladungen zählen. */
    public synchronized int seats(Account a, long now) {
        int open = (int) a.invites.values().stream().filter(i -> i.until() > now).count();
        return Math.max(0, rules.people() - a.members.size() - open);
    }

    /** Alles Geld in der Bank (Konten und offene Auszahlungen), für Prüfungen. */
    synchronized long total() {
        long sum = 0;
        for (Account a : accounts.values()) sum = Math.addExact(sum, a.balance);
        for (Payout p : payouts.values()) sum = Math.addExact(sum, p.amount());
        return sum;
    }

    private static boolean open(Account a, UUID id, long now) {
        Invite i = a.invites.get(id);
        return i != null && i.until() > now;
    }

    /** null = Name geht, sonst der Grund. */
    public static String nameError(String raw) {
        String n = cleanName(raw);
        if (n.length() < NAME_MIN || n.length() > NAME_MAX) return "Der Name muss 3 bis 24 Zeichen haben.";
        if (!NAME.matcher(n).matches()) return "Im Namen gehen nur Buchstaben, Zahlen und . , _ & ! ? ' + -";
        if (n.chars().noneMatch(Character::isLetterOrDigit)) return "Der Name braucht mindestens einen Buchstaben oder eine Zahl.";
        return null;
    }

    public static String cleanName(String raw) {
        return raw == null ? "" : raw.strip().replaceAll("\\s+", " ");
    }

    // ---------- Konten und Leute (kein Spielergeld im Spiel) ----------

    /** Ändern und sofort speichern; geht das Speichern schief, gilt der Stand vorher. */
    private String commit(Runnable change) {
        Map<String, Object> before = export();
        change.run();
        if (store.write(export())) return null;
        restore(before);
        return "Das konnte nicht gespeichert werden. Bitte versuch es noch einmal.";
    }

    private String owned(UUID id, Account a) {
        if (locked) return LOCKED;
        if (a == null) return GONE;
        if (!a.isMember(id)) return NO_MEMBER;
        return a.isOwner(id) ? null : OWNER_ONLY;
    }

    public synchronized String open(UUID id, String player, String name, long now) {
        if (locked) return LOCKED;
        String err = nameError(name);
        if (err != null) return err;
        if (of(id).size() >= rules.accounts()) return "Du hast schon so viele Konten, wie erlaubt sind.";
        String clean = cleanName(name);
        for (Account a : of(id)) if (a.name.equalsIgnoreCase(clean)) return "Du hast schon ein Konto mit diesem Namen.";
        return commit(() -> {
            Account a = new Account(++lastId);
            a.name = clean;
            a.owner = id;
            a.members.put(id, player);
            a.note(now, Kind.OPEN, player, 0);
            accounts.put(a.id, a);
        });
    }

    public synchronized String rename(UUID id, int acc, String name, long now) {
        Account a = accounts.get(acc);
        String err = owned(id, a);
        if (err == null) err = nameError(name);
        if (err != null) return err;
        String clean = cleanName(name);
        if (clean.equals(a.name)) return "So heißt das Konto schon.";
        return commit(() -> {
            a.name = clean;
            a.note(now, Kind.RENAME, a.members.get(id), 0);
        });
    }

    public synchronized String invite(UUID id, int acc, UUID target, String targetName, long now) {
        Account a = accounts.get(acc);
        String err = owned(id, a);
        if (err != null) return err;
        if (a.isMember(target)) return "Diese Person gehört schon zum Konto.";
        if (open(a, target, now)) return "Diese Person ist schon eingeladen.";
        if (seats(a, now) <= 0) return "In diesem Konto ist kein Platz mehr frei.";
        Long no = declined.get(acc + ":" + target);
        if (no != null && now - no < REINVITE_MS) return "Warte ein paar Minuten, bevor du diese Person noch einmal einlädst.";
        return commit(() -> {
            a.invites.values().removeIf(i -> i.until() <= now);
            a.invites.put(target, new Invite(targetName, a.members.get(id), now + rules.inviteMs()));
        });
    }

    public synchronized String accept(UUID id, String player, int acc, long now) {
        if (locked) return LOCKED;
        Account a = accounts.get(acc);
        if (a == null) return GONE;
        if (!open(a, id, now)) return "Diese Einladung gibt es nicht mehr.";
        if (of(id).size() >= rules.accounts()) return "Du hast schon so viele Konten, wie erlaubt sind.";
        if (a.members.size() >= rules.people()) return "In diesem Konto ist kein Platz mehr frei.";
        return commit(() -> {
            a.invites.remove(id);
            a.members.put(id, player);
            a.note(now, Kind.JOIN, player, 0);
        });
    }

    /** Einladung ablehnen (als Eingeladener) oder zurücknehmen (als Besitzer). */
    public synchronized String decline(UUID actor, int acc, UUID target, long now) {
        if (locked) return LOCKED;
        Account a = accounts.get(acc);
        if (a == null) return GONE;
        if (!actor.equals(target) && !a.isOwner(actor)) return OWNER_ONLY;
        if (!a.invites.containsKey(target)) return "Diese Einladung gibt es nicht mehr.";
        String err = commit(() -> a.invites.remove(target));
        if (err == null) {
            declined.values().removeIf(t -> now - t >= REINVITE_MS);
            declined.put(acc + ":" + target, now);
        }
        return err;
    }

    /** Besitzer entfernt jemanden. Das Geld bleibt im Konto. */
    public synchronized String kick(UUID id, int acc, UUID target, long now) {
        Account a = accounts.get(acc);
        String err = owned(id, a);
        if (err != null) return err;
        if (id.equals(target)) return "Dich selbst kannst du nicht entfernen.";
        if (!a.isMember(target)) return "Diese Person gehört nicht mehr zum Konto.";
        return commit(() -> a.note(now, Kind.KICK, a.members.remove(target), 0));
    }

    /** Austreten, das Geld bleibt. Geht der Besitzer, übernimmt, wer am längsten dabei ist. */
    public synchronized String leave(UUID id, int acc, long now) {
        if (locked) return LOCKED;
        Account a = accounts.get(acc);
        if (a == null) return GONE;
        if (!a.isMember(id)) return NO_MEMBER;
        if (a.members.size() == 1) return "Du bist allein in diesem Konto. Lös es auf, dann bekommst du das Geld.";
        return commit(() -> {
            a.note(now, Kind.LEAVE, a.members.remove(id), 0);
            if (a.owner.equals(id)) {
                a.owner = a.members.keySet().iterator().next();
                a.note(now, Kind.OWNER, a.members.get(a.owner), 0);
            }
        });
    }

    /**
     * Auflösen: alle bekommen gleich viel, den Rest der Teilung der Besitzer. Die Anteile werden erst als offene
     * Auszahlung gespeichert (in einem Zug mit dem Löschen) und dann mit {@link #payOut} gutgeschrieben, sobald jemand
     * im SMP ist. seen = Kontostand, den der Besitzer bei der Rückfrage gesehen hat.
     */
    public synchronized String dissolve(UUID id, int acc, long seen) {
        Account a = accounts.get(acc);
        String err = owned(id, a);
        if (err != null) return err;
        if (a.balance != seen) return "Der Kontostand hat sich gerade geändert. Schau noch einmal nach.";
        Map<UUID, Long> shares = shares(a);
        for (Map.Entry<UUID, Long> s : shares.entrySet()) {
            Payout old = payouts.get(s.getKey());
            if (old != null && old.amount() > Long.MAX_VALUE - s.getValue()) return FAILED;
        }
        return commit(() -> {
            shares.forEach((m, share) -> {
                if (share <= 0) return;
                Payout old = payouts.get(m);
                payouts.put(m, new Payout((old == null ? 0 : old.amount()) + share, a.name));
            });
            accounts.remove(a.id);
        });
    }

    /** Anteile beim Auflösen. */
    public static Map<UUID, Long> shares(Account a) {
        Map<UUID, Long> out = new LinkedHashMap<>();
        long each = a.balance / a.members.size(), rest = a.balance % a.members.size();
        for (UUID m : a.members.keySet()) out.put(m, each + (m.equals(a.owner) ? rest : 0));
        return out;
    }

    /** Neuen Spielernamen übernehmen (nur im Speicher, landet beim nächsten Speichern in der Datei). */
    public synchronized void seen(UUID id, String player) {
        for (Account a : accounts.values()) {
            if (a.members.containsKey(id)) a.members.put(id, player);
        }
    }

    // ---------- Geld ----------

    public synchronized String deposit(UUID id, int acc, long amount, long now) {
        Account a = accounts.get(acc);
        String err = bookable(id, a, amount, now);
        if (err != null) return err;
        if (purse.balance(id) < amount) return "So viel Geld hast du nicht.";
        if (amount > rules.maxBalance() - a.balance) return "So viel passt nicht mehr auf dieses Konto.";
        err = transact(id, a, -amount, "Bank: Einzahlung " + a.name, () -> {
            a.balance += amount;
            a.note(now, Kind.DEPOSIT, a.members.get(id), amount);
        });
        if (err == null) lastBooking.put(id, now);
        return err;
    }

    public synchronized String withdraw(UUID id, int acc, long amount, long now) {
        Account a = accounts.get(acc);
        String err = bookable(id, a, amount, now);
        if (err != null) return err;
        if (a.balance < amount) return "So viel Geld liegt nicht auf dem Konto.";
        if (purse.balance(id) > Long.MAX_VALUE - amount) return "So viel Geld kannst du nicht tragen.";
        err = transact(id, a, amount, "Bank: Abhebung " + a.name, () -> {
            a.balance -= amount;
            a.note(now, Kind.WITHDRAW, a.members.get(id), amount);
        });
        if (err == null) lastBooking.put(id, now);
        return err;
    }

    private String bookable(UUID id, Account a, long amount, long now) {
        if (locked) return LOCKED;
        if (a == null) return GONE;
        if (!a.isMember(id)) return NO_MEMBER;
        if (amount <= 0) return "Gib einen Betrag über 0 ein.";
        Long last = lastBooking.get(id);
        return last != null && now >= last && now - last < rules.pauseMs() ? WAIT : null;
    }

    /** Offene Auszahlung gutschreiben. Gibt sie zurück, wenn Geld geflossen ist, sonst null. */
    public synchronized Payout payOut(UUID id) {
        Payout p = payouts.get(id);
        if (locked || p == null || purse.balance(id) > Long.MAX_VALUE - p.amount()) return null;
        return transact(id, null, p.amount(), "Bank: Auflösung " + p.from(), () -> payouts.remove(id)) == null ? p : null;
    }

    /** Die einzige Stelle, an der Geld zwischen Spieler und Bank wandert (Ablauf siehe oben). */
    private String transact(UUID id, Account a, long delta, String label, Runnable change) {
        Map<String, Object> before = export();
        pending = new Pending(++lastTx, id, a == null ? null : write(a), payouts.get(id));
        long tx = lastTx, oldMarker = purse.marker(id);
        change.run();
        if (!store.write(export())) {
            restore(before);
            return FAILED;
        }
        if (!purse.add(id, delta, label)) {
            restore(before);
            store.write(export());
            return FAILED;
        }
        purse.marker(id, tx);
        if (!purse.persist(id)) {
            purse.marker(id, oldMarker);
            purse.add(id, -delta, "Bank: Buchung zurückgenommen");
            restore(before);
            store.write(export());
            return FAILED;
        }
        pending = null;
        store.write(export());   // schlägt das fehl, löscht das nächste Speichern den Vermerk; die Buchung gilt schon
        return null;
    }

    /**
     * Nach dem Laden: offene Buchung abschließen oder zurücknehmen. booked sagt, ob die Nummer im gespeicherten
     * Spielerstand steht. Gibt den betroffenen Spieler zurück oder null.
     */
    public synchronized UUID recover(BiPredicate<UUID, Long> booked) {
        if (pending == null) return null;
        Pending p = pending;
        if (!booked.test(p.player(), p.tx())) {
            if (p.account() != null) {
                Account old = read(p.account());
                accounts.put(old.id, old);
            }
            if (p.payout() != null) payouts.put(p.player(), p.payout());
        }
        pending = null;
        if (!store.write(export())) {
            pending = p;
            locked = true;
        }
        return p.player();
    }

    // ---------- Speichern und Laden ----------

    public synchronized boolean save() {
        return !locked && store.write(export());
    }

    synchronized Map<String, Object> export() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("nummer", lastTx);
        out.put("konto-nummer", lastId);
        List<Object> list = new ArrayList<>();
        for (Account a : accounts.values()) list.add(write(a));
        out.put("konten", list);
        Map<String, Object> pay = new LinkedHashMap<>();
        payouts.forEach((id, p) -> pay.put(id.toString(), write(p)));
        out.put("auszahlungen", pay);
        if (pending != null) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nummer", pending.tx());
            m.put("spieler", pending.player().toString());
            if (pending.account() != null) m.put("konto", pending.account());
            if (pending.payout() != null) m.put("auszahlung", write(pending.payout()));
            out.put("offen", m);
        }
        return out;
    }

    /** Stand übernehmen. Wirft bei kaputten Daten, dann bleibt die Bank besser gesperrt. */
    synchronized void load(Map<String, Object> state) {
        restore(state);
        lastTx = num(state.get("nummer"));
        Object o = state.get("offen");
        if (o != null) {
            Map<String, Object> m = map(o);
            pending = new Pending(num(m.get("nummer")), UUID.fromString(str(m.get("spieler"))),
                    m.get("konto") == null ? null : map(m.get("konto")),
                    m.get("auszahlung") == null ? null : payout(map(m.get("auszahlung"))));
        }
    }

    /** Zurück auf einen früheren Stand. Die Buchungsnummer zählt weiter, damit keine zweimal vorkommt. */
    private void restore(Map<String, Object> state) {
        // erst alles lesen, dann übernehmen: bei kaputten Daten bleibt der Stand unangetastet
        Map<Integer, Account> acc = new LinkedHashMap<>();
        for (Object o : (List<?>) state.get("konten")) {
            Account a = read(map(o));
            if (acc.put(a.id, a) != null) throw new IllegalStateException("Konto " + a.id + " doppelt");
        }
        Map<UUID, Payout> pay = new HashMap<>();
        map(state.get("auszahlungen")).forEach((k, v) -> pay.put(UUID.fromString(k), payout(map(v))));
        lastId = (int) num(state.get("konto-nummer"));
        accounts.clear();
        accounts.putAll(acc);
        payouts.clear();
        payouts.putAll(pay);
        pending = null;
    }

    private static Map<String, Object> write(Payout p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("betrag", p.amount());
        m.put("konto", p.from());
        return m;
    }

    private static Payout payout(Map<String, Object> m) {
        return new Payout(positive(num(m.get("betrag"))), str(m.get("konto")));
    }

    private static Map<String, Object> write(Account a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.id);
        m.put("name", a.name);
        m.put("besitzer", a.owner.toString());
        m.put("stand", a.balance);
        Map<String, Object> mem = new LinkedHashMap<>();
        a.members.forEach((id, n) -> mem.put(id.toString(), n));
        m.put("mitglieder", mem);
        List<Object> inv = new ArrayList<>();
        a.invites.forEach((id, i) -> inv.add(id + ";" + i.until() + ";" + i.name() + ";" + i.by()));
        m.put("einladungen", inv);
        List<Object> log = new ArrayList<>();
        for (Entry e : a.log) log.add(e.time() + ";" + e.kind() + ";" + e.amount() + ";" + e.balance() + ";" + e.who());
        m.put("verlauf", log);
        return m;
    }

    private static Account read(Map<String, Object> m) {
        Account a = new Account((int) num(m.get("id")));
        a.name = str(m.get("name"));
        a.owner = UUID.fromString(str(m.get("besitzer")));
        a.balance = positive(num(m.get("stand")));
        map(m.get("mitglieder")).forEach((k, v) -> a.members.put(UUID.fromString(k), str(v)));
        if (!a.members.containsKey(a.owner)) throw new IllegalStateException("Konto " + a.id + " ohne Besitzer");
        for (Object o : (List<?>) m.get("einladungen")) {
            String[] p = str(o).split(";", 4);
            a.invites.put(UUID.fromString(p[0]), new Invite(p[2], p[3], Long.parseLong(p[1])));
        }
        for (Object o : (List<?>) m.get("verlauf")) {
            String[] p = str(o).split(";", 5);
            a.log.add(new Entry(Long.parseLong(p[0]), Kind.valueOf(p[1]), p[4], Long.parseLong(p[2]), Long.parseLong(p[3])));
        }
        return a;
    }

    private static long positive(long v) {
        if (v < 0) throw new IllegalStateException("Negativer Betrag " + v);
        return v;
    }

    private static long num(Object o) {
        if (o instanceof Number n) return n.longValue();
        throw new IllegalStateException("Zahl fehlt");
    }

    private static String str(Object o) {
        if (o == null) throw new IllegalStateException("Text fehlt");
        return o.toString();
    }

    private static Map<String, Object> map(Object o) {
        if (!(o instanceof Map<?, ?> m)) throw new IllegalStateException("Abschnitt fehlt");
        Map<String, Object> out = new LinkedHashMap<>();
        m.forEach((k, v) -> out.put(String.valueOf(k), v));
        return out;
    }
}
