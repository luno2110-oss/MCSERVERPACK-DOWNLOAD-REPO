package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static de.kuby.kubysmp.bank.BankPanel.cash;
import static de.kuby.kubysmp.bank.BankPanel.t;

/**
 * Menüs und Klicks der SMP-Bank. Jeder Klick holt das Konto neu und lässt das {@link BankLedger} alle Rechte prüfen;
 * was auf dem Bildschirm steht, zählt nie. Nach jeder Aktion wird die Seite frisch gezeichnet.
 */
public final class BankMenus {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.of("Europe/Berlin"));
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();
    private static final TextColor OK = TextColor.color(0x6DE288), BACK = TextColor.color(0x7CEFE3);

    private final KubyPlugins core;
    private final BankService bank;

    public BankMenus(KubyPlugins core, BankService bank) {
        this.core = core;
        this.bank = bank;
    }

    static String when(long time) {
        return WHEN.format(Instant.ofEpochMilli(time));
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private void show(Player p, Supplier<Canvas> page) {
        UiDialog.show(p, I18n.as(p, page), 288);
    }

    /** Meldung zeigen: Fehler rot, sonst grün. Gibt true zurück, wenn alles ging. */
    public boolean say(Player p, String err, String ok) {
        if (err != null) {
            Msg.send(p, "<red>" + Msg.escape(I18n.forPlayer(p, err)));
            Sfx.play(core, p, Sfx.Kind.ERROR);
            return false;
        }
        if (ok != null) {
            Msg.send(p, ok);
            Sfx.play(core, p, Sfx.Kind.SUCCESS);
        }
        return true;
    }

    /** Darf das Menü überhaupt offen sein? */
    private boolean ready(Player p) {
        if (!bank.smp(p)) return say(p, "Diese Bank gibt es nur im SMP.", null);
        if (!core.uiPack().active(p)) {
            Msg.send(p, "<gray>Für das Bank-Menü brauchst du unser Grafik-Pack. Ohne Pack: <white>/bank konten<gray>, <white>/bank einzahlen <betrag><gray>, <white>/bank abheben <betrag>");
            return false;
        }
        bank.refreshRules();
        return true;
    }

    private BankLedger.Account mine(Player p, int acc) {
        BankLedger.Account a = bank.ledger().get(acc);
        return a != null && a.isMember(p.getUniqueId()) ? a : null;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Übersicht
    // ---------------------------------------------------------------------------------------------------------------

    public void open(Player p) {
        open(p, 0);
    }

    private void open(Player p, int page) {
        if (!ready(p)) return;
        if (bank.ledger().locked()) {
            say(p, BankLedger.LOCKED, null);
            return;
        }
        bank.payOut(p);
        UUID id = p.getUniqueId();
        List<BankPanel.Line> lines = new ArrayList<>();
        List<BankLedger.Account> own = bank.ledger().of(id);
        for (BankLedger.Account a : own) {
            lines.add(BankPanel.Line.account(a.name(), a.members().size(), a.isOwner(id), a.balance(), pl -> account(pl, a.id)));
        }
        for (BankLedger.Account a : bank.ledger().invitesOf(id, now())) {
            lines.add(BankPanel.Line.invite(a.name(), a.invites().get(id).by(), pl -> {
                if (accept(pl, a.id)) account(pl, a.id);
                else open(pl, page);
            }, pl -> {
                decline(pl, a.id);
                open(pl, page);
            }));
        }
        BankLedger.Rules r = bank.ledger().rules();
        if (own.size() < r.accounts()) lines.add(BankPanel.Line.create(this::askOpen));
        show(p, () -> BankPanel.overview(new BankPanel.Overview(core.economy().balance(id), own.size(), r.accounts(), r.people(), lines,
                new Canvas.Paging(page, i -> pl -> open(pl, i)))));
    }

    public boolean accept(Player p, int acc) {
        if (!bank.smp(p)) return say(p, "Diese Bank gibt es nur im SMP.", null);
        bank.refreshRules();
        BankLedger.Account a = bank.ledger().get(acc);
        if (!say(p, bank.ledger().accept(p.getUniqueId(), p.getName(), acc, now()),
                a == null ? null : "<green>Du gehörst jetzt zum Konto <white>" + Msg.escape(a.name()) + "<green>.")) return false;
        bank.tell(a, p.getUniqueId(), "<white>" + p.getName() + " <gray>gehört jetzt zum Konto <white>" + Msg.escape(a.name()) + "<gray>.");
        bank.note(p, "tritt Konto " + acc + " „" + a.name() + "“ bei");
        return true;
    }

    public void decline(Player p, int acc) {
        BankLedger.Account a = bank.ledger().get(acc);
        if (!say(p, bank.ledger().decline(p.getUniqueId(), acc, p.getUniqueId(), now()), "<gray>Einladung abgelehnt.")) return;
        Player owner = Bukkit.getPlayer(a.owner());
        if (owner != null && bank.smp(owner)) Msg.send(owner, "<white>" + p.getName() + " <gray>möchte nicht in das Konto <white>" + Msg.escape(a.name()) + "<gray>.");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Konto
    // ---------------------------------------------------------------------------------------------------------------

    public void account(Player p, int acc) {
        if (!ready(p)) return;
        BankLedger.Account a = mine(p, acc);
        if (a == null) {
            open(p);
            return;
        }
        UUID id = p.getUniqueId();
        BankLedger.Rules r = bank.ledger().rules();
        boolean own = a.isOwner(id);
        long money = core.economy().balance(id);
        int seats = bank.ledger().seats(a, now()), n = a.members().size();
        boolean in = money > 0 && a.balance() < r.maxBalance(), out = a.balance() > 0;
        show(p, () -> BankPanel.account(new BankPanel.AccountView(money, a.name(), own, a.members().get(a.owner()), n, r.people(), seats, a.balance(),
                in ? pl -> askAmount(pl, acc, true) : null,
                in ? pl -> book(pl, acc, true, room(pl, acc)) : null,
                out ? pl -> askAmount(pl, acc, false) : null,
                out ? pl -> book(pl, acc, false, held(acc)) : null,
                pl -> members(pl, acc, 0), pl -> log(pl, acc),
                own && seats > 0 ? pl -> guests(pl, acc, 0) : null,
                own ? pl -> askRename(pl, acc) : null,
                n > 1 ? pl -> askLeave(pl, acc) : null,
                own ? pl -> askDissolve(pl, acc) : null, this::open)));
    }

    /** „Alles“ beim Einzahlen: das ganze Geld, höchstens was noch auf das Konto passt. */
    private long room(Player p, int acc) {
        return Math.min(core.economy().balance(p.getUniqueId()), bank.ledger().rules().maxBalance() - held(acc));
    }

    private long held(int acc) {
        BankLedger.Account a = bank.ledger().get(acc);
        return a == null ? 0 : a.balance();
    }

    private void book(Player p, int acc, boolean in, long amount) {
        if (!bank.smp(p)) {
            ready(p);
            return;
        }
        pay(p, acc, in, amount);
        account(p, acc);
    }

    /** Buchen und melden, auch für /bank einzahlen und abheben. */
    public void pay(Player p, int acc, boolean in, long amount) {
        BankLedger.Account a = bank.ledger().get(acc);
        String err = in ? bank.deposit(p, acc, amount) : bank.withdraw(p, acc, amount);
        if (!say(p, err, null)) return;
        Sfx.play(core, p, Sfx.Kind.COIN);
        Msg.send(p, (in ? "<green>Eingezahlt: <gold>" : "<green>Abgehoben: <gold>") + cash(amount) + " <gray>· " + Msg.escape(a.name()) + ": <gold>" + cash(held(acc)));
    }

    private void askAmount(Player p, int acc, boolean in) {
        BankLedger.Account a = mine(p, acc);
        if (!ready(p) || a == null) return;
        long max = in ? room(p, acc) : a.balance();
        input(p, () -> BankPanel.form(in ? "Einzahlen" : "Abheben", Canvas.lit(a.name()),
                        in ? t("Höchstens " + cash(max), "At most " + cash(max)) : t("Auf dem Konto: " + cash(max), "In the account: " + cash(max))),
                "Betrag, z. B. 5000, 2,5k oder 1m", "", 20, in ? "Einzahlen" : "Abheben", (pl, text) -> {
                    long v = amount(text);
                    if (v <= 0) {
                        say(pl, "Das ist kein gültiger Betrag.", null);
                        account(pl, acc);
                    } else book(pl, acc, in, v);
                }, pl -> account(pl, acc));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Mitglieder, Verlauf, Einladen
    // ---------------------------------------------------------------------------------------------------------------

    private void members(Player p, int acc, int page) {
        if (!ready(p)) return;
        BankLedger.Account a = mine(p, acc);
        if (a == null) {
            open(p);
            return;
        }
        boolean own = a.isOwner(p.getUniqueId());
        List<BankPanel.Person> list = new ArrayList<>();
        a.members().forEach((m, name) -> {
            BankPanel.Person person = new BankPanel.Person(name, a.isOwner(m), false, Bukkit.getPlayer(m) != null,
                    own && !a.isOwner(m) ? pl -> askKick(pl, acc, m, name) : null);
            if (a.isOwner(m)) list.add(0, person);
            else list.add(person);
        });
        a.invites().forEach((m, i) -> {
            if (i.until() <= now()) return;
            list.add(new BankPanel.Person(i.name(), false, true, false, own ? pl -> {
                say(pl, bank.ledger().decline(pl.getUniqueId(), acc, m, now()), "<gray>Einladung zurückgenommen.");
                members(pl, acc, page);
            } : null));
        });
        show(p, () -> BankPanel.members(new BankPanel.Members(core.economy().balance(p.getUniqueId()), a.name(), a.members().size(),
                bank.ledger().rules().people(), list, new Canvas.Paging(page, i -> pl -> members(pl, acc, i)), pl -> account(pl, acc))));
    }

    private void log(Player p, int acc) {
        if (!ready(p)) return;
        BankLedger.Account a = mine(p, acc);
        if (a == null) {
            open(p);
            return;
        }
        show(p, () -> BankPanel.log(new BankPanel.Log(core.economy().balance(p.getUniqueId()), a.name(), a.log(), pl -> account(pl, acc))));
    }

    private void guests(Player p, int acc, int page) {
        if (!ready(p)) return;
        BankLedger.Account a = mine(p, acc);
        if (a == null || !a.isOwner(p.getUniqueId())) {
            account(p, acc);
            return;
        }
        List<BankPanel.Guest> list = new ArrayList<>();
        Map<UUID, BankLedger.Invite> open = a.invites();
        Bukkit.getOnlinePlayers().stream().filter(o -> bank.smp(o) && p.canSee(o) && !a.isMember(o.getUniqueId())
                        && (!open.containsKey(o.getUniqueId()) || open.get(o.getUniqueId()).until() <= now()))
                .sorted(Comparator.comparing(o -> o.getName().toLowerCase(Locale.ROOT)))
                .forEach(o -> {
                    UUID id = o.getUniqueId();
                    String name = o.getName();
                    list.add(new BankPanel.Guest(name, pl -> {
                        invite(pl, acc, id, name);
                        account(pl, acc);
                    }));
                });
        show(p, () -> BankPanel.guests(new BankPanel.Guests(core.economy().balance(p.getUniqueId()), a.name(), bank.ledger().seats(a, now()), list,
                pl -> askGuest(pl, acc), new Canvas.Paging(page, i -> pl -> guests(pl, acc, i)), pl -> account(pl, acc))));
    }

    /** Einladen nach Name, auch wer gerade nicht da ist (muss schon einmal auf dem Server gewesen sein). */
    public void invite(Player p, int acc, String raw) {
        String name = raw == null ? "" : raw.strip();
        OfflinePlayer o = name.isEmpty() ? null : Bukkit.getPlayerExact(name);
        if (o == null && !name.isEmpty()) o = Bukkit.getOfflinePlayerIfCached(name);
        if (o == null || o.getName() == null || !o.isOnline() && !o.hasPlayedBefore()) {
            say(p, "Diesen Spieler kennt der Server nicht.", null);
            return;
        }
        invite(p, acc, o.getUniqueId(), o.getName());
    }

    private void invite(Player p, int acc, UUID target, String name) {
        if (!bank.smp(p)) {
            say(p, "Diese Bank gibt es nur im SMP.", null);
            return;
        }
        bank.refreshRules();
        if (!say(p, bank.ledger().invite(p.getUniqueId(), acc, target, name, now()), "<green>Einladung an <white>" + name + " <green>verschickt.")) return;
        Player o = Bukkit.getPlayer(target);
        if (o == null || !bank.smp(o)) return;
        Sfx.play(core, o, Sfx.Kind.CLICK);
        bank.sendInvite(o, bank.ledger().get(acc));
    }

    private void askGuest(Player p, int acc) {
        BankLedger.Account a = mine(p, acc);
        if (!ready(p) || a == null) return;
        input(p, () -> BankPanel.form("Einladen", Canvas.lit(a.name()), "Wer soll dazukommen?"), "Spielername", "", 20, "Einladen", (pl, text) -> {
            invite(pl, acc, text);
            account(pl, acc);
        }, pl -> guests(pl, acc, 0));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Eröffnen, umbenennen, austreten, entfernen, auflösen
    // ---------------------------------------------------------------------------------------------------------------

    private void askOpen(Player p) {
        if (!ready(p)) return;
        input(p, () -> BankPanel.form("Neues Konto", "Neues Konto", "Kostenlos. Leute lädst du danach ein."), "Name, 3 bis 24 Zeichen, z. B. Clan-Kasse", "",
                BankLedger.NAME_MAX, "Eröffnen", (pl, text) -> {
                    if (!bank.smp(pl)) {
                        ready(pl);
                        return;
                    }
                    if (!say(pl, bank.ledger().open(pl.getUniqueId(), pl.getName(), text, now()), "<green>Konto eröffnet: <white>" + Msg.escape(BankLedger.cleanName(text)))) {
                        open(pl);
                        return;
                    }
                    List<BankLedger.Account> own = bank.ledger().of(pl.getUniqueId());
                    BankLedger.Account a = own.get(own.size() - 1);
                    bank.note(pl, "eröffnet Konto " + a.id + " „" + a.name() + "“");
                    account(pl, a.id);
                }, this::open);
    }

    private void askRename(Player p, int acc) {
        BankLedger.Account a = mine(p, acc);
        if (!ready(p) || a == null) return;
        input(p, () -> BankPanel.form("Umbenennen", Canvas.lit(a.name()), "Neuer Name für dieses Konto"), "Name, 3 bis 24 Zeichen, z. B. Clan-Kasse", a.name(),
                BankLedger.NAME_MAX, "Speichern", (pl, text) -> {
                    if (say(pl, bank.ledger().rename(pl.getUniqueId(), acc, text, now()), "<green>Neuer Name: <white>" + Msg.escape(BankLedger.cleanName(text)))) {
                        bank.note(pl, "benennt Konto " + acc + " „" + a.name() + "“ um in „" + BankLedger.cleanName(text) + "“");
                    }
                    account(pl, acc);
                }, pl -> account(pl, acc));
    }

    private void ask(Player p, int acc, String heading, String icon, Supplier<String> title, Supplier<List<String>> lines, String yes, Consumer<Player> go,
                     Consumer<Player> back) {
        show(p, () -> BankPanel.ask(new BankPanel.Ask(core.economy().balance(p.getUniqueId()), heading, icon, title.get(), lines.get(), yes, go, back)));
    }

    private void askLeave(Player p, int acc) {
        BankLedger.Account a = mine(p, acc);
        if (!ready(p) || a == null) return;
        UUID id = p.getUniqueId();
        String heir = a.members().entrySet().stream().filter(e -> !e.getKey().equals(id)).map(Map.Entry::getValue).findFirst().orElse("");
        ask(p, acc, "Austreten", "team", () -> t(a.name() + " verlassen?", "Leave " + a.name() + "?"), () -> {
            List<String> out = new ArrayList<>(List.of(t("Die " + cash(a.balance()) + " bleiben auf dem Konto.", "The " + cash(a.balance()) + " stay in the account."),
                    t("Zurück kommst du nur mit einer neuen Einladung.", "You can only come back with a new invite.")));
            if (a.isOwner(id)) out.add(t("Neuer Besitzer wird " + heir + ".", heir + " becomes the new owner."));
            return out;
        }, "Austreten", pl -> {
            if (!say(pl, bank.ledger().leave(pl.getUniqueId(), acc, now()), "<gray>Du gehörst nicht mehr zum Konto <white>" + Msg.escape(a.name()) + "<gray>.")) {
                account(pl, acc);
                return;
            }
            bank.note(pl, "verlässt Konto " + acc + " „" + a.name() + "“");
            BankLedger.Account rest = bank.ledger().get(acc);
            if (rest != null) {
                bank.tell(rest, null, "<white>" + pl.getName() + " <gray>hat das Konto <white>" + Msg.escape(a.name()) + " <gray>verlassen.");
                Player o = a.isOwner(pl.getUniqueId()) ? Bukkit.getPlayer(rest.owner()) : null;
                if (o != null && bank.smp(o)) Msg.send(o, "<green>Das Konto <white>" + Msg.escape(a.name()) + " <green>gehört jetzt dir.");
            }
            open(pl);
        }, pl -> account(pl, acc));
    }

    private void askKick(Player p, int acc, UUID target, String name) {
        BankLedger.Account a = mine(p, acc);
        if (!ready(p) || a == null) return;
        ask(p, acc, "Entfernen", "team", () -> t(name + " entfernen?", "Remove " + name + "?"), () -> List.of(
                t("Das Geld bleibt auf dem Konto " + a.name() + ".", "The money stays in the account " + a.name() + ".")), "Entfernen", pl -> {
            if (say(pl, bank.ledger().kick(pl.getUniqueId(), acc, target, now()), "<gray>Entfernt: <white>" + name)) {
                bank.note(pl, "entfernt " + name + " aus Konto " + acc + " „" + a.name() + "“");
                Player o = Bukkit.getPlayer(target);
                if (o != null && bank.smp(o)) Msg.send(o, "<gray>Du gehörst nicht mehr zum Konto <white>" + Msg.escape(a.name()) + "<gray>.");
            }
            members(pl, acc, 0);
        }, pl -> members(pl, acc, 0));
    }

    static List<String> dissolveLines(long balance, int people, long each, long rest) {
        if (balance <= 0) return List.of(t("Das Konto ist leer und wird gelöscht.", "The account is empty and will be deleted."));
        if (people == 1) return List.of(t("Du bekommst " + cash(balance) + ".", "You get " + cash(balance) + "."));
        List<String> out = new ArrayList<>();
        out.add(t("Die " + cash(balance) + " werden gleich auf " + people + " Leute verteilt.", "The " + cash(balance) + " are split equally between " + people + " people."));
        out.add(t("Jeder bekommt " + cash(each) + ".", "Everyone gets " + cash(each) + "."));
        if (rest > 0) out.add(t("Der Rest von " + cash(rest) + " geht an dich.", "The remaining " + cash(rest) + " go to you."));
        out.add(t("Wer nicht da ist, bekommt es beim nächsten Besuch im SMP.", "Anyone who is away gets it on their next visit to SMP."));
        return out;
    }

    private void askDissolve(Player p, int acc) {
        BankLedger.Account a = mine(p, acc);
        if (!ready(p) || a == null) return;
        long seen = a.balance();
        int n = a.members().size();
        ask(p, acc, "Auflösen", "chest", () -> t(a.name() + " auflösen?", "Dissolve " + a.name() + "?"), () -> dissolveLines(seen, n, seen / n, seen % n),
                "Auflösen", pl -> {
                    if (say(pl, bank.dissolve(pl, acc, seen), "<gray>Konto <white>" + Msg.escape(a.name()) + " <gray>aufgelöst.")) open(pl);
                    else account(pl, acc);
                }, pl -> account(pl, acc));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Eingaben
    // ---------------------------------------------------------------------------------------------------------------

    private void input(Player p, Supplier<Canvas> head, String label, String initial, int max, String yes, BiConsumer<Player, String> done, Consumer<Player> back) {
        I18n.as(p, () -> {
            DialogInput field = DialogInput.text("wert", Component.text(I18n.ctx(label), TextColor.color(0x9FA1A7))).width(300).maxLength(max).initial(initial).build();
            ActionButton ok = ActionButton.create(Component.text("✔ " + I18n.ctx(yes), OK), null, 149, DialogAction.customClick((response, audience) -> {
                if (audience instanceof Player pl) done.accept(pl, response.getText("wert"));
            }, ONCE));
            ActionButton no = ActionButton.create(Component.text("⇦ " + I18n.ctx("Zurück"), BACK), null, 149, DialogAction.customClick((response, audience) -> {
                if (audience instanceof Player pl) back.accept(pl);
            }, ONCE));
            UiDialog.open(p, UiDialog.dialog(p, head.get(), List.of(field), List.of(ok, no), 2));
        });
    }

    /**
     * „5000“, „5.000“, „5,000 $“, „2,5k“, „1.5m“, „3 mio“, „1 mrd“ → Betrag, sonst -1. Lieber ablehnen als raten: „1.50“ oder
     * „1.000k“ sind nicht eindeutig.
     */
    public static long amount(String raw) {
        if (raw == null) return -1;
        String s = raw.strip().toLowerCase(Locale.ROOT).replace("$", "").replaceAll("\\s+", "");
        long factor = 1;
        String[] units = {"mrd", "mio", "k", "m", "b"};
        long[] by = {1_000_000_000L, 1_000_000L, 1_000L, 1_000_000L, 1_000_000_000L};
        for (int i = 0; i < units.length && factor == 1; i++) {
            if (!s.endsWith(units[i])) continue;
            factor = by[i];
            s = s.substring(0, s.length() - units[i].length());
        }
        try {
            if (s.matches("\\d{1,3}(\\.\\d{3})+|\\d{1,3}(,\\d{3})+") && factor == 1) s = s.replaceAll("[.,]", "");
            else if (factor == 1 ? !s.matches("\\d{1,19}") : !s.matches("\\d{1,15}([.,]\\d{1,2})?")) return -1;
            return new BigDecimal(s.replace(',', '.')).multiply(BigDecimal.valueOf(factor)).longValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            return -1;
        }
    }

    /** Selbsttest der Betrags-Eingabe, null = in Ordnung. */
    static String amountTest() {
        Object[][] cases = {{"5000", 5000L}, {"5.000", 5000L}, {"5,000 $", 5000L}, {"1.234.567", 1_234_567L}, {"2,5k", 2500L}, {"2.5k", 2500L}, {"1m", 1_000_000L},
                {"3 Mio", 3_000_000L}, {"1mrd", 1_000_000_000L}, {"0", 0L}, {"-5", -1L}, {"1.50", -1L}, {"1.000k", -1L}, {"1e9", -1L}, {"", -1L}, {"k", -1L}, {null, -1L},
                {"9223372036854775807", Long.MAX_VALUE}, {"9223372036854775808", -1L}, {"999999999999999b", -1L}, {"٣", -1L}, {"NaN", -1L}};
        for (Object[] c : cases) {
            long got = amount((String) c[0]);
            if (got != (Long) c[1]) return "Betrag „" + c[0] + "“ wird zu " + got;
        }
        return null;
    }
}
