package de.kuby.kubysurvival.marry;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.EconomyLog;
import de.kuby.kubyplugins.service.ModeData;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.util.Locs;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.SafeFile;
import de.kuby.kubysurvival.KubySurvival;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Bank in Survival: Ehe-Konto (für verheiratete Paare, überall zu eröffnen) und Konten mit Freunden (nur an der Bank
 * am Spawn zu eröffnen und zu verwalten). Ein- und Auszahlen geht überall bis bank.limit-away Coins je Buchung, an
 * der Bank (beim Bankier) ohne Grenze. Alle Mitglieder dürfen ein- und auszahlen, der Verlauf zeigt, wer was gebucht
 * hat. Gespeichert in bank.yml; die Geldbuchungen selbst laufen absturzsicher über {@link BankBook}.
 */
public final class BankService {

    public enum Type { EHE, FREUNDE }

    /** Buchung: positiv = eingezahlt, negativ = abgehoben. */
    public record Entry(long time, UUID who, long amount) {}

    public static final class Account {
        public final String id;
        public final Type type;
        public String name;
        public UUID owner;
        public final List<UUID> members = new ArrayList<>();
        public long balance;
        public final Deque<Entry> log = new ArrayDeque<>();

        Account(String id, Type type, String name, UUID owner) {
            this.id = id;
            this.type = type;
            this.name = name;
            this.owner = owner;
        }

        public boolean has(UUID id) {
            return members.contains(id);
        }
    }

    private static final Pattern NAME = Pattern.compile("[\\p{L}0-9 &'._\\-]{3,20}");
    private static final String KEY = "survivalbank";
    /** Mindestabstand zweier Buchungen je Spieler: jede schreibt beide Dateien sofort auf die Platte. */
    private static final long PAUSE_MS = 300;

    private final KubySurvival addon;
    private final KubyPlugins core;
    private final SurvivalNpc npcs;
    private final File file;
    private final BankBook book;
    /** Nummer der letzten Bankbuchung je Spieler; steht zusammen mit dem Geld im Spielerstand (siehe BankBook). */
    private final Map<UUID, Long> markers = new HashMap<>();
    private final Map<UUID, Long> lastBooking = new HashMap<>();

    public BankService(KubySurvival addon, KubyPlugins core, SurvivalNpc npcs) {
        this.addon = addon;
        this.core = core;
        this.npcs = npcs;
        this.file = new File(addon.getDataFolder(), "bank.yml");
        this.book = new BankBook(this::bookMoney, this::write);
        core.modes().registerExtras(List.of(new Marker()));
        load();
    }

    // =================================================================================================================
    // Einstellungen
    // =================================================================================================================

    public long limitAway() {
        return core.getConfig().getLong("bank.limit-away", 10_000);
    }

    public int maxFriendAccounts() {
        return core.getConfig().getInt("bank.max-friend-accounts", 3);
    }

    public int maxMembers() {
        return core.getConfig().getInt("bank.max-members", 5);
    }

    private double bankRadius() {
        return core.getConfig().getDouble("bank.radius", 8);
    }

    // =================================================================================================================
    // Abfragen
    // =================================================================================================================

    public synchronized List<Account> of(UUID id) {
        List<Account> out = new ArrayList<>();
        Account ehe = marriage(id);
        if (ehe != null) out.add(ehe);
        for (Account a : book.all()) if (a.type == Type.FREUNDE && a.has(id)) out.add(a);
        return out;
    }

    public synchronized Account get(String id) {
        return book.get(id);
    }

    public synchronized Account marriage(UUID id) {
        for (Account a : book.all()) if (a.type == Type.EHE && a.has(id)) return a;
        return null;
    }

    private int friendAccountsOf(UUID id) {
        int n = 0;
        for (Account a : book.all()) if (a.type == Type.FREUNDE && a.has(id)) n++;
        return n;
    }

    /** Steht der Spieler beim Bankier? */
    public boolean atBank(Player p) {
        return npcs.nearest(p.getLocation(), SurvivalNpc.Role.BANKIER, bankRadius()) != null;
    }

    public Location bankPoint() {
        return Locs.parse(book.place());
    }

    public synchronized void setBankPoint(Location l) {
        book.place(Locs.serialize(l));
    }

    public static String nameOf(UUID id) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        return op.getName() == null ? "?" : op.getName();
    }

    private boolean survival(Player p) {
        return ModeService.SURVIVAL.equals(core.modes().modeOf(p.getUniqueId()));
    }

    // =================================================================================================================
    // Konten anlegen und verwalten
    // =================================================================================================================

    /** Ehe-Konto für das Paar eröffnen (partner = Ehepartner von p). Null bei Erfolg, sonst Fehlermeldung. */
    public synchronized String openMarriage(Player p, UUID partner) {
        if (!survival(p)) return "Die Bank gibt es nur in Survival.";
        if (partner == null) return "Ein Ehe-Konto könnt ihr erst nach der Hochzeit eröffnen.";
        if (marriage(p.getUniqueId()) != null) return "Ihr habt schon ein Ehe-Konto.";
        return book.open(Type.EHE, "Ehe-Konto", p.getUniqueId(), List.of(p.getUniqueId(), partner));
    }

    /** Konto mit Freunden eröffnen (nur an der Bank). */
    public synchronized String create(Player p, String name) {
        if (!survival(p)) return "Die Bank gibt es nur in Survival.";
        if (!atBank(p)) return "Konten mit Freunden eröffnest du an der Bank am Spawn.";
        String n = name == null ? "" : name.trim();
        if (!NAME.matcher(n).matches()) return "Der Name braucht 3 bis 20 Zeichen (Buchstaben, Zahlen, Leerzeichen).";
        if (friendAccountsOf(p.getUniqueId()) >= maxFriendAccounts()) {
            return "Du bist schon in " + maxFriendAccounts() + " Konten mit Freunden. Mehr gehen nicht.";
        }
        for (Account a : book.all()) {
            if (a.type == Type.FREUNDE && a.has(p.getUniqueId()) && a.name.equalsIgnoreCase(n)) return "So heißt schon eins deiner Konten.";
        }
        return book.open(Type.FREUNDE, n, p.getUniqueId(), List.of(p.getUniqueId()));
    }

    /** Freund ins Konto aufnehmen (nur Besitzer, nur an der Bank, nur Freunde). */
    public synchronized String addMember(Player p, Account a, UUID target) {
        if (a == null || a.type != Type.FREUNDE) return "Dieses Konto gibt es nicht mehr.";
        if (!a.owner.equals(p.getUniqueId())) return "Nur wer das Konto eröffnet hat, nimmt neue Mitglieder auf.";
        if (!atBank(p)) return "Mitglieder nimmst du an der Bank am Spawn auf.";
        if (a.has(target)) return nameOf(target) + " ist schon dabei.";
        if (!core.friends().areFriends(p.getUniqueId(), target)) return "Aufnehmen kannst du nur Freunde (/friend add).";
        if (a.members.size() >= maxMembers()) return "Ein Konto hat höchstens " + maxMembers() + " Mitglieder.";
        if (friendAccountsOf(target) >= maxFriendAccounts()) return nameOf(target) + " ist schon in " + maxFriendAccounts() + " Konten.";
        String err = book.member(a, target, true);
        if (err != null) return err;
        Player t = Bukkit.getPlayer(target);
        if (t != null) {
            Msg.send(t, "<gold><b>BANK</b> <dark_gray>▶ <white>" + Msg.escape(p.getName()) + " <gray>hat dich ins Konto <white>"
                    + Msg.escape(a.name) + " <gray>aufgenommen. <click:run_command:'/bank'><yellow>[Bank öffnen]</click>");
        }
        return null;
    }

    public synchronized String removeMember(Player p, Account a, UUID target) {
        if (a == null || a.type != Type.FREUNDE) return "Dieses Konto gibt es nicht mehr.";
        if (!a.owner.equals(p.getUniqueId())) return "Nur wer das Konto eröffnet hat, entfernt Mitglieder.";
        if (!atBank(p)) return "Mitglieder entfernst du an der Bank am Spawn.";
        if (target.equals(a.owner)) return "Du kannst dich nicht selbst entfernen. Löse das Konto auf.";
        if (!a.has(target)) return nameOf(target) + " ist nicht dabei.";
        String err = book.member(a, target, false);
        if (err != null) return err;
        Player t = Bukkit.getPlayer(target);
        if (t != null) Msg.send(t, "<gold><b>BANK</b> <dark_gray>▶ <gray>Du bist nicht mehr im Konto <white>" + Msg.escape(a.name) + "<gray>.");
        return null;
    }

    /** Mitglied verlässt ein Konto mit Freunden (das Geld bleibt im Konto). */
    public synchronized String leave(Player p, Account a) {
        if (a == null || a.type != Type.FREUNDE) return "Dieses Konto gibt es nicht mehr.";
        if (a.owner.equals(p.getUniqueId())) return "Als Besitzer löst du das Konto an der Bank auf.";
        if (!a.has(p.getUniqueId())) return "Du bist nicht in diesem Konto.";
        return book.member(a, p.getUniqueId(), false);
    }

    /** Besitzer löst ein Konto mit Freunden auf: das Guthaben wird gleichmäßig verteilt (Rest an den Besitzer). */
    public synchronized String close(Player p, Account a) {
        if (a == null || a.type != Type.FREUNDE) return "Dieses Konto gibt es nicht mehr.";
        if (!a.owner.equals(p.getUniqueId())) return "Nur wer das Konto eröffnet hat, löst es auf.";
        if (!atBank(p)) return "Konten löst du an der Bank am Spawn auf.";
        return payOut(p, a, a.owner, "Das Konto " + a.name + " wurde aufgelöst");
    }

    /**
     * Scheidung (p lässt sich scheiden): Ehe-Konto halbieren, jeder bekommt seinen Teil (auch offline). Gibt die geteilte
     * Summe zurück, 0 ohne Geld oder Konto, -1 wenn es nicht gespeichert werden konnte (dann ist nichts passiert).
     */
    public synchronized long splitMarriage(Player p, UUID other) {
        if (book.locked()) return -1;
        Account acc = marriage(p.getUniqueId());
        if (acc == null) return 0;
        long total = acc.balance;
        return payOut(p, acc, other, "Das Ehe-Konto wurde bei der Scheidung geteilt") == null ? total : -1;
    }

    /** Löscht das Konto und verteilt das Guthaben gleichmäßig auf alle Mitglieder (Rest an rest), auch offline. */
    private String payOut(Player actor, Account a, UUID rest, String why) {
        Map<UUID, Long> shares = BankBook.shares(a, rest);
        String err = book.close(a, actor.getUniqueId(), rest);
        if (err != null) return err;
        shares.forEach((m, amount) -> {
            Player online = Bukkit.getPlayer(m);
            if (online != null) {
                Msg.send(online, "<gold><b>BANK</b> <dark_gray>▶ <gray>" + Msg.escape(why) + ". Dein Anteil: <gold>"
                        + Msg.coins(amount) + " Coins");
            }
        });
        return null;
    }

    // =================================================================================================================
    // Buchungen
    // =================================================================================================================

    public synchronized String deposit(Player p, Account a, long amount) {
        String err = check(p, a, amount);
        if (err != null) return err;
        if (a.balance > Long.MAX_VALUE / 4 - amount) return "Mehr passt nicht auf dieses Konto.";
        if (core.economy().balance(p.getUniqueId()) < amount) return "So viele Coins hast du nicht.";
        return move(p, a, amount);
    }

    public synchronized String withdraw(Player p, Account a, long amount) {
        String err = check(p, a, amount);
        if (err != null) return err;
        if (amount > a.balance) return "So viel ist nicht auf dem Konto.";
        return move(p, a, -amount);
    }

    private String check(Player p, Account a, long amount) {
        if (!survival(p)) return "Die Bank gibt es nur in Survival.";
        if (a == null || book.get(a.id) != a) return "Dieses Konto gibt es nicht mehr.";
        if (!a.has(p.getUniqueId())) return "Du bist nicht in diesem Konto.";
        if (amount <= 0) return "Der Betrag muss größer als 0 sein.";
        if (amount > limitAway() && !atBank(p)) {
            return "Unterwegs gehen höchstens " + Msg.coins(limitAway()) + " Coins je Buchung. Mehr an der Bank am Spawn.";
        }
        return null;
    }

    private String move(Player p, Account a, long amount) {
        long now = System.currentTimeMillis();
        Long last = lastBooking.get(p.getUniqueId());
        if (last != null && now >= last && now - last < PAUSE_MS) return "Nicht so schnell, die letzte Buchung war gerade erst.";
        String err = book.move(a, p.getUniqueId(), amount, now);
        if (err != null) return err;
        lastBooking.put(p.getUniqueId(), now);
        String what = amount >= 0 ? "eingezahlt" : "abgehoben";
        for (UUID m : a.members) {
            if (m.equals(p.getUniqueId())) continue;
            Player o = Bukkit.getPlayer(m);
            if (o != null) {
                Msg.send(o, "<gold><b>BANK</b> <dark_gray>▶ <white>" + Msg.escape(p.getName()) + " <gray>hat <gold>"
                        + Msg.coins(Math.abs(amount)) + " Coins <gray>" + what + " (" + Msg.escape(a.name) + ", Stand <gold>"
                        + Msg.coins(a.balance) + "<gray>).");
            }
        }
        return null;
    }

    // =================================================================================================================
    // Speichern
    // =================================================================================================================

    /** Fehler im Kontobuch oder in der Datei, null = alles gut (Selbsttest). */
    public String problem() {
        if (book.locked()) return "bank.yml ist nicht lesbar, die Survival-Bank ist gesperrt";
        return book.save() ? null : "bank.yml lässt sich nicht speichern";
    }

    public void save() {
        book.save();
    }

    private boolean write(Map<String, Object> state) {
        try {
            SafeFile.write(file, new Yaml().dump(state), true);
            return true;
        } catch (IOException e) {
            addon.getLogger().severe("bank.yml konnte nicht gespeichert werden: " + e.getMessage());
            return false;
        }
    }

    private void load() {
        if (!file.exists()) return;
        try {
            org.yaml.snakeyaml.LoaderOptions big = new org.yaml.snakeyaml.LoaderOptions();
            big.setCodePointLimit(Integer.MAX_VALUE);   // sonst ist bei 3 MB Schluss und die Bank wäre gesperrt
            Map<String, Object> state = new Yaml(big).load(Files.readString(file.toPath(), StandardCharsets.UTF_8));
            if (state != null) book.load(state);
        } catch (IOException | RuntimeException e) {
            book.lock();
            addon.getLogger().severe("bank.yml ist nicht lesbar, die Bank bleibt gesperrt und die Datei unverändert: " + e);
            return;
        }
        for (String id : book.unreadable()) addon.getLogger().warning("bank.yml: Konto " + id + " ist nicht lesbar und bleibt unverändert in der Datei.");
        BankBook.Recovered hit = book.recover((id, tx) -> stored(id) == tx);
        if (hit == null) return;
        // gilt die Buchung, kann economy.yml noch das Geld von davor haben; der Spielerstand ist neuer
        if (hit.booked()) {
            for (UUID id : hit.people()) {
                long money = core.modes().storedMoney(id, ModeService.SURVIVAL);
                if (money >= 0 && ModeService.SURVIVAL.equals(core.modes().modeOf(id)) && core.economy().balance(id) != money) core.economy().set(id, money);
            }
        }
        addon.getLogger().warning("Unterbrochene Bankbuchung von " + nameOf(hit.actor()) + (hit.booked() ? " abgeschlossen." : " zurückgenommen."));
    }

    // =================================================================================================================
    // Spielergeld
    // =================================================================================================================

    private boolean bookMoney(UUID actor, long tx, Map<UUID, Long> deltas, String label) {
        long old = marker(actor);
        markers.put(actor, tx);
        boolean[] ok = {false};
        EconomyLog.with(label, () -> ok[0] = core.modes().bookNow(actor, ModeService.SURVIVAL, deltas));
        if (ok[0]) {
            core.economy().save();
            return true;
        }
        markers.put(actor, old);
        core.modes().captureOnline();
        return false;
    }

    private long marker(UUID id) {
        return markers.containsKey(id) ? markers.get(id) : stored(id);
    }

    private long stored(UUID id) {
        return ModeData.lng(core.modes().storedExtra(id, ModeService.SURVIVAL, KEY).get("nummer"));
    }

    private final class Marker implements ModeData {
        @Override public String key() { return KEY; }

        @Override public Map<String, Object> export(UUID id) {
            Map<String, Object> out = new HashMap<>();
            long tx = ModeService.SURVIVAL.equals(core.modes().modeOf(id)) ? marker(id) : 0;
            if (tx > 0) out.put("nummer", tx);
            return out;
        }

        @Override public void importData(UUID id, Map<String, Object> data) {
            if (data == null || !data.containsKey("nummer")) markers.remove(id);
            else markers.put(id, ModeData.lng(data.get("nummer")));
        }
    }
}
