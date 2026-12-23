package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.EconomyLog;
import de.kuby.kubyplugins.service.ModeData;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.SafeFile;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubysmp.KubySMP;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SMP-Bank im Spiel: verbindet das {@link BankLedger} mit Konto, Spielerstand und Datei (KubySMP/smp-bank.yml). Nur SMP,
 * ohne Verbindung zum Heiraten; die Bank in Survival (KubySurvival, marry.BankService) ist etwas Eigenes.
 */
public final class BankService {

    private static final String KEY = "smpbank";

    private final KubyPlugins core;
    private final KubySMP addon;
    private final File file;
    private final BankLedger ledger;
    /** Nummer der letzten Bankbuchung je Spieler; steht zusammen mit dem Geld im Spielerstand (siehe BankLedger). */
    private final Map<UUID, Long> markers = new HashMap<>();

    public BankService(KubyPlugins core, KubySMP addon) {
        this.core = core;
        this.addon = addon;
        this.file = new File(addon.getDataFolder(), "smp-bank.yml");
        this.ledger = new BankLedger(new CorePurse(), this::write, readRules());
        core.modes().registerExtras(List.of(new Marker()));
        load();
        core.modes().onEnter(ModeService.SMP, p -> Bukkit.getScheduler().runTaskLater(addon, () -> entered(p), 60L));
    }

    public BankLedger ledger() { return ledger; }

    /** Werte frisch aus der config, damit Änderungen ohne Neustart gelten. */
    public void refreshRules() { ledger.rules(readRules()); }

    private BankLedger.Rules readRules() {
        FileConfiguration c = core.getConfig();
        return new BankLedger.Rules(
                Math.max(1, c.getInt("smp-bank.konten-pro-spieler", 2)),
                Math.max(1, c.getInt("smp-bank.leute-pro-konto", 5)),
                Math.max(1, c.getLong("smp-bank.max-guthaben", 1_000_000_000_000L)),
                Math.max(1, c.getLong("smp-bank.einladung-stunden", 24)) * 3_600_000L,
                Math.max(0, c.getLong("smp-bank.pause-ms", 1000)));
    }

    // ---------- Sperren ----------

    public boolean smp(Player p) {
        return ModeService.SMP.equals(core.modes().modeOf(p.getUniqueId()));
    }

    /** null = darf gerade buchen, sonst der Grund. */
    public String blocked(Player p) {
        UUID id = p.getUniqueId();
        if (!smp(p)) return "Diese Bank gibt es nur im SMP.";
        if (core.pvp().isDueling(id)) return "Im Duell kannst du nichts buchen.";
        if (core.pvp().inCombat(id)) return "Im Kampf kannst du nichts buchen.";
        if (core.trades().inTrade(id)) return "Beende erst deinen Handel.";
        if (addon.bossArena() != null && addon.bossArena().istArena(p.getWorld())) return "In der Arena kannst du nichts buchen.";
        return null;
    }

    // ---------- Geld ----------

    public String deposit(Player p, int acc, long amount) {
        String err = blocked(p);
        if (err != null) return err;
        refreshRules();
        return ledger.deposit(p.getUniqueId(), acc, amount, System.currentTimeMillis());
    }

    public String withdraw(Player p, int acc, long amount) {
        String err = blocked(p);
        if (err != null) return err;
        refreshRules();
        return ledger.withdraw(p.getUniqueId(), acc, amount, System.currentTimeMillis());
    }

    /** Anteil aus einem aufgelösten Konto auszahlen, falls einer wartet und gerade nichts dagegen spricht. */
    public void payOut(Player p) {
        if (ledger.payout(p.getUniqueId()) == null || blocked(p) != null) return;
        BankLedger.Payout paid = ledger.payOut(p.getUniqueId());
        if (paid == null) return;
        Sfx.play(core, p, Sfx.Kind.COIN);
        Msg.send(p, "<gray>Dein Anteil aus dem aufgelösten Konto <white>" + Msg.escape(paid.from()) + "<gray>: <gold>" + Msg.coins(paid.amount()) + " $");
    }

    /** Konto auflösen: wer im SMP ist, bekommt den Anteil sofort, alle anderen beim nächsten Betreten. */
    public String dissolve(Player p, int acc, long seen) {
        String err = blocked(p);
        if (err != null) return err;
        BankLedger.Account a = ledger.get(acc);
        err = ledger.dissolve(p.getUniqueId(), acc, seen);
        if (err != null) return err;
        note(p, "löst Konto " + acc + " „" + a.name() + "“ mit " + a.balance() + " $ auf, Anteile " + BankLedger.shares(a));
        for (UUID m : a.members().keySet()) {
            Player o = Bukkit.getPlayer(m);
            if (o == null || !smp(o)) continue;
            if (!o.equals(p)) Msg.send(o, "<white>" + p.getName() + " <gray>hat das Konto <white>" + Msg.escape(a.name()) + " <gray>aufgelöst.");
            payOut(o);
        }
        return null;
    }

    // ---------- Betreten ----------

    private void entered(Player p) {
        if (!p.isOnline() || !smp(p)) return;
        ledger.seen(p.getUniqueId(), p.getName());
        payOut(p);
        for (BankLedger.Account a : ledger.invitesOf(p.getUniqueId(), System.currentTimeMillis())) sendInvite(p, a);
    }

    /** Einladung im Chat mit Annehmen und Ablehnen. */
    public void sendInvite(Player to, BankLedger.Account a) {
        BankLedger.Invite i = a.invites().get(to.getUniqueId());
        if (i == null) return;
        Msg.send(to, "<white>" + Msg.escape(i.by()) + " <gray>lädt dich in das Bankkonto <white>" + Msg.escape(a.name()) + " <gray>ein.");
        Msg.raw(to, "<click:run_command:'/smpbank annehmen " + a.id + "'><green><b>[Annehmen]</b></click> <click:run_command:'/smpbank ablehnen "
                + a.id + "'><red><b>[Ablehnen]</b></click>");
    }

    /** Nachricht an alle Mitglieder, die gerade im SMP sind (außer except). */
    public void tell(BankLedger.Account a, UUID except, String mini) {
        for (UUID m : a.members().keySet()) {
            Player o = m.equals(except) ? null : Bukkit.getPlayer(m);
            if (o != null && smp(o)) Msg.send(o, mini);
        }
    }

    /** Vorgänge ohne Geldbuchung stehen im Server-Log, Buchungen im Wirtschafts-Protokoll. */
    public void note(Player p, String what) {
        addon.getLogger().info("[SMP-Bank] " + p.getName() + " " + what);
    }

    // ---------- Datei ----------

    private boolean write(Map<String, Object> state) {
        try {
            SafeFile.write(file, new Yaml().dump(state), true);
            return true;
        } catch (IOException e) {
            addon.getLogger().severe("[SMP-Bank] smp-bank.yml konnte nicht gespeichert werden: " + e.getMessage());
            return false;
        }
    }

    public void save() { ledger.save(); }

    private void load() {
        if (!file.exists()) return;
        try {
            org.yaml.snakeyaml.LoaderOptions big = new org.yaml.snakeyaml.LoaderOptions();
            big.setCodePointLimit(Integer.MAX_VALUE);   // sonst ist bei 3 MB Schluss und die Bank wäre gesperrt
            Map<String, Object> state = new Yaml(big).load(Files.readString(file.toPath(), StandardCharsets.UTF_8));
            ledger.load(state);
        } catch (IOException | RuntimeException e) {
            ledger.lock();
            addon.getLogger().severe("[SMP-Bank] smp-bank.yml ist nicht lesbar, die Bank bleibt gesperrt und die Datei unverändert: " + e);
            return;
        }
        boolean[] booked = {false};
        UUID hit = ledger.recover((id, tx) -> booked[0] = stored(id) == tx);
        if (hit == null) return;
        // gilt die Buchung, kann economy.yml noch das Geld von davor haben. Gilt sie nicht, bleibt economy.yml, wie es ist
        long money = core.modes().storedMoney(hit, ModeService.SMP);
        if (booked[0] && money >= 0 && ModeService.SMP.equals(core.modes().modeOf(hit)) && core.economy().balance(hit) != money) core.economy().set(hit, money);
        OfflinePlayer op = Bukkit.getOfflinePlayer(hit);
        addon.getLogger().warning("[SMP-Bank] Unterbrochene Buchung von " + (op.getName() == null ? hit : op.getName()) + " geklärt, Geld stimmt.");
    }

    private long stored(UUID id) {
        return ModeData.lng(core.modes().storedExtra(id, ModeService.SMP, KEY).get("nummer"));
    }

    private final class Marker implements ModeData {
        @Override public String key() { return KEY; }

        @Override public Map<String, Object> export(UUID id) {
            Map<String, Object> out = new HashMap<>();
            if (!ModeService.SMP.equals(core.modes().modeOf(id))) return out;
            long tx = markers.containsKey(id) ? markers.get(id) : stored(id);
            if (tx > 0) out.put("nummer", tx);
            return out;
        }

        @Override public void importData(UUID id, Map<String, Object> data) {
            if (data == null || !data.containsKey("nummer")) markers.remove(id);
            else markers.put(id, ModeData.lng(data.get("nummer")));
        }
    }

    private final class CorePurse implements BankLedger.Purse {
        @Override public long balance(UUID id) { return core.economy().balance(id); }

        @Override public boolean add(UUID id, long delta, String label) {
            boolean[] ok = {false};
            EconomyLog.with(label, () -> {
                if (delta < 0) ok[0] = core.economy().withdraw(id, -delta);
                else if (delta > 0 && core.economy().balance(id) <= Long.MAX_VALUE - delta) {
                    core.economy().deposit(id, delta);
                    ok[0] = true;
                }
            });
            return ok[0];
        }

        @Override public long marker(UUID id) { return markers.containsKey(id) ? markers.get(id) : stored(id); }

        @Override public void marker(UUID id, long tx) { markers.put(id, tx); }

        @Override public boolean persist(UUID id) {
            if (!core.modes().persistNow(id)) return false;
            core.economy().save();
            return true;
        }
    }
}
