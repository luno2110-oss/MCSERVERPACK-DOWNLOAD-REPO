package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Ui2;
import de.kuby.kubyplugins.util.I18n;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.Ui2.*;

/**
 * Zeichnet die SMP-Bank in der UI 2.0 (360 × 288) mit den vorhandenen Bildern des Battlepass-Satzes. Daten und Klicks
 * kommen aus {@link BankMenus}; hier wird nur gemalt. Jede Unterseite hat unten links „Zurück“ (gilt auch für ESC).
 */
final class BankPanel {

    static final int RED = 0xff8588;
    /** Zeilen je Seite: Übersicht, Mitglieder, Verlauf, Einladen (zwei Spalten). */
    static final int LIST_PER = 4, MEMBER_PER = 5, LOG_PER = 10, INVITE_PER = 12;
    private static final int X = BANNER_X, W = 342, FOOT = 252;

    private BankPanel() {}

    /** Zeile der Übersicht: Konto (open), Einladung (accept und decline) oder „Konto eröffnen“ (create). */
    record Line(String name, String by, int people, boolean mine, long balance, Consumer<Player> open, Consumer<Player> accept,
                Consumer<Player> decline, Consumer<Player> create) {
        static Line account(String name, int people, boolean mine, long balance, Consumer<Player> open) {
            return new Line(name, null, people, mine, balance, open, null, null, null);
        }

        static Line invite(String name, String by, Consumer<Player> accept, Consumer<Player> decline) {
            return new Line(name, by, 0, false, 0, null, accept, decline, null);
        }

        static Line create(Consumer<Player> create) {
            return new Line(null, null, 0, false, 0, null, null, null, create);
        }
    }

    record Overview(long money, int used, int max, int people, List<Line> lines, Canvas.Paging paging) {}

    /** Klicks null: nicht erlaubt (nur Besitzer) oder gerade nicht möglich. */
    record AccountView(long money, String name, boolean mine, String owner, int people, int max, int seats, long balance,
                       Consumer<Player> deposit, Consumer<Player> depositAll, Consumer<Player> withdraw, Consumer<Player> withdrawAll,
                       Consumer<Player> members, Consumer<Player> log, Consumer<Player> invite, Consumer<Player> rename,
                       Consumer<Player> leave, Consumer<Player> dissolve, Consumer<Player> back) {}

    /** Mitglied oder offene Einladung (invited), remove null: nicht erlaubt. */
    record Person(String name, boolean owner, boolean invited, boolean online, Consumer<Player> remove) {}

    record Members(long money, String account, int people, int max, List<Person> list, Canvas.Paging paging, Consumer<Player> back) {}

    record Log(long money, String account, List<BankLedger.Entry> entries, Consumer<Player> back) {}

    record Guest(String name, Consumer<Player> invite) {}

    record Guests(long money, String account, int seats, List<Guest> list, Consumer<Player> byName, Canvas.Paging paging, Consumer<Player> back) {}

    /** Rückfrage: Überschrift, bis zu vier Zeilen, Ja-Taste. */
    record Ask(long money, String heading, String icon, String title, List<String> lines, String yes, Consumer<Player> go, Consumer<Player> back) {}

    // ---------------------------------------------------------------------------------------------------------------
    // Bausteine
    // ---------------------------------------------------------------------------------------------------------------

    /** Fertiger Text in der Sprache des Spielers, wird nicht noch einmal übersetzt. */
    static String t(String de, String en) {
        return Canvas.lit(I18n.context() ? en : de);
    }

    static String cash(long v) {
        return num(v) + " $";
    }

    static String people(int n, int max) {
        return I18n.context() ? n + " of " + max + (max == 1 ? " person" : " people") : n + " von " + max + (max == 1 ? " Person" : " Leuten");
    }

    private static Component tip(String s) {
        return Component.text(Canvas.unlit(s), NamedTextColor.GRAY);
    }

    private static Ui2 ui(String heading, String title, String sub, long money) {
        Ui2 u = new Ui2(heading);
        u.header("chest39", title, sub, SOFT);
        u.right(321, 14, 74, t("Dein Geld", "Your money"), LABEL, SOFT);
        u.mid("gold12", 238, 33);
        u.wallet(30, Canvas.lit(cash(money)), GOLD);
        return u;
    }

    /**
     * Taste in einer 34 hohen Reihe (top: Klickreihe, 36 hoch, ein Vielfaches von 9; die Reihe liegt 1 px tiefer). Klickreihen
     * gibt es nur im 9er-Raster, darum getrennt vom Bild.
     */
    private static void inRow(Ui2 u, int x, int top, int w, String kind, String text, int rgb, Consumer<Player> click, Component tip) {
        u.button(x, top + 5, w, 27, kind, null, text, rgb, null, (Component) null);
        if (click != null) u.hit(x, top, w, 36, click, tip);
    }

    private static Component word(String s) {
        return Component.text(I18n.ctx(s), NamedTextColor.GRAY);
    }

    private static void back(Ui2 u, Consumer<Player> back) {
        u.button(X, FOOT, 84, 27, "dark", "ui_zurueck", "Zurück", WHITE, back, "Zurück");
        u.canvas().markBack(back);
    }

    private static int page(Canvas.Paging p, int size, int per) {
        return p == null ? 0 : p.page(size, per);
    }

    private static void pager(Ui2 u, Canvas.Paging p, int page, int size, int per) {
        if (p != null && p.goTo() != null) u.pager(AXIS, FOOT, 27, page, Canvas.pages(size, per), p.goTo());
    }

    /** Kleines Zeichen aus dem Homes-Satz mit der Mitte bei x, y (11 × 11). */
    private static void homes(Ui2 u, String name, int size, int x, int y) {
        u.canvas().ui2Art(x - size / 2, y - size / 2, "homes/" + name, Canvas.Z_ICON, false);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Übersicht
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas overview(Overview v) {
        Ui2 u = ui("Bank", "Bank", t("Gemeinsame Konten im SMP", "Shared accounts in SMP"), v.money());
        u.left(X + 3, 57, 180, t("Deine Konten · " + v.used() + "/" + v.max(), "Your accounts · " + v.used() + "/" + v.max()), STRONG, AQUA);
        int n = v.lines().size(), page = page(v.paging(), n, LIST_PER);
        for (int i = 0; i < LIST_PER && page * LIST_PER + i < n; i++) {
            Line l = v.lines().get(page * LIST_PER + i);
            int y = 72 + 36 * i;
            u.row(W, 34, X, y + 1);
            if (l.create() != null) create(u, v, l, y);
            else if (l.open() != null) account(u, v, l, y);
            else invited(u, l, y);
        }
        if (n <= LIST_PER) {
            u.center(AXIS, 254, t("Jeder kann in " + v.max() + " Konten sein, jedes Konto hat Platz für " + v.people() + " Leute.",
                    "Everyone can be in " + v.max() + " accounts, each account has room for " + v.people() + " people."), REGULAR, 334, SOFT);
            u.center(AXIS, 266, t("Dein eigenes Geld steht oben rechts und gehört nicht zur Bank.",
                    "Your own money is shown at the top right and is not part of the bank."), REGULAR, 334, SOFT);
        }
        pager(u, v.paging(), page, n, LIST_PER);
        return u.canvas();
    }

    private static void account(Ui2 u, Overview v, Line l, int y) {
        u.mid("chest24", X + 20, y + 18);
        u.left(X + 38, y + 9, 140, Canvas.lit(l.name()), STRONG, WHITE);
        String who = people(l.people(), v.people());
        u.left(X + 38, y + 21, 140, t(who + (l.mine() ? " · Dein Konto" : " · Mitglied"), who + (l.mine() ? " · Your account" : " · Member")),
                COMPACT, l.mine() ? GREEN : SOFT);
        u.right(X + 258, y + 15, 80, Canvas.lit(cash(l.balance())), FIGURE, GOLD);
        String open = t("Konto „" + l.name() + "“ öffnen", "Open account “" + l.name() + "”");
        inRow(u, X + 265, y, 72, "gold", "Öffnen", GOLD, null, null);
        u.hit(X, y, W, 36, l.open(), tip(open));
    }

    private static void create(Ui2 u, Overview v, Line l, int y) {
        int free = Math.max(0, v.max() - v.used());
        homes(u, "ui_plus", 17, X + 20, y + 18);
        u.left(X + 38, y + 9, 200, "Konto eröffnen", STRONG, WHITE);
        u.left(X + 38, y + 21, 200, t("Noch " + free + " frei · kostenlos", free + " left · free of charge"), COMPACT, GREEN);
        inRow(u, X + 265, y, 72, "dark", "Eröffnen", WHITE, null, null);
        u.hit(X, y, W, 36, l.create(), "Neues Konto eröffnen");
    }

    private static void invited(Ui2 u, Line l, int y) {
        u.mid("team24", X + 20, y + 18);
        u.left(X + 38, y + 9, 122, Canvas.lit(l.name()), STRONG, WHITE);
        u.left(X + 38, y + 21, 122, t("Einladung von " + l.by(), "Invited by " + l.by()), COMPACT, AQUA);
        inRow(u, X + 165, y, 84, "gold", "Annehmen", GOLD, l.accept(), tip(t("Dem Konto „" + l.name() + "“ beitreten", "Join account “" + l.name() + "”")));
        inRow(u, X + 253, y, 84, "dark", t("Ablehnen", "Decline"), WHITE, l.decline(), word("Einladung ablehnen"));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Konto
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas account(AccountView v) {
        Ui2 u = ui("Konto", t("Konto", "Account"), v.mine() ? t("Du bist der Besitzer", "You are the owner")
                : t("Besitzer: " + v.owner(), "Owner: " + v.owner()), v.money());
        u.row(W, 42, X, 54);
        u.mid("chest30", X + 23, 75);
        u.left(X + 45, 64, 170, Canvas.lit(v.name()), FEATURE, WHITE);
        u.left(X + 45, 80, 170, Canvas.lit(people(v.people(), v.max())), COMPACT, SOFT);
        u.right(X + 331, 62, 110, t("Kontostand", "Balance"), LABEL, SOFT);
        u.right(X + 331, 77, 110, Canvas.lit(cash(v.balance())), FIGURE, GOLD);

        u.row(W, 34, X, 100);
        u.left(X + 12, 108, 145, "Einzahlen", STRONG, WHITE);
        u.left(X + 12, 120, 145, t("Du hast " + cash(v.money()), "You have " + cash(v.money())), COMPACT, SOFT);
        if (v.deposit() == null) inRow(u, X + 226, 99, 111, "off", v.money() <= 0 ? "Kein Geld" : "Konto ist voll", SOFT, null, null);
        else {
            inRow(u, X + 165, 99, 84, "gold", "Betrag", GOLD, v.deposit(), word("Betrag zum Einzahlen eingeben"));
            inRow(u, X + 253, 99, 84, "dark", "Alles", WHITE, v.depositAll(), word("Dein ganzes Geld einzahlen"));
        }
        u.row(W, 34, X, 136);
        u.left(X + 12, 144, 145, "Abheben", STRONG, WHITE);
        u.left(X + 12, 156, 145, t("Auf dem Konto: " + cash(v.balance()), "In the account: " + cash(v.balance())), COMPACT, SOFT);
        if (v.withdraw() == null) inRow(u, X + 226, 135, 111, "off", "Konto ist leer", SOFT, null, null);
        else {
            inRow(u, X + 165, 135, 84, "gold", "Betrag", GOLD, v.withdraw(), word("Betrag zum Abheben eingeben"));
            inRow(u, X + 253, 135, 84, "dark", "Alles", WHITE, v.withdrawAll(), word("Das ganze Geld vom Konto abheben"));
        }
        tile(u, 0, 0, "Mitglieder", v.members(), t("Wer dabei ist", "Who is in"));
        tile(u, 1, 0, "Verlauf", v.log(), t("Die letzten 10 Buchungen", "The last 10 entries"));
        tile(u, 2, 0, t("Einladen (" + v.seats() + " frei)", "Invite (" + v.seats() + " free)"), v.invite(),
                v.mine() ? v.seats() > 0 ? t("Leute in das Konto holen", "Bring people into the account") : t("Kein Platz mehr frei", "No room left") : null);
        tile(u, 0, 1, "Umbenennen", v.rename(), v.mine() ? t("Neuer Name für das Konto", "New name for the account") : null);
        tile(u, 1, 1, "Austreten", v.leave(), v.leave() == null ? t("Du bist allein. Lös das Konto auf, dann bekommst du das Geld.",
                "You are the only member. Dissolve it to get the money.") : t("Das Geld bleibt auf dem Konto", "The money stays in the account"));
        tile(u, 2, 1, "Auflösen", v.dissolve(), v.mine() ? t("Das Geld wird an alle verteilt", "The money is split between everyone") : null);
        back(u, v.back());
        u.left(X + 94, FOOT + 10, 245, t("Alle Mitglieder dürfen einzahlen und abheben.", "All members can deposit and withdraw."), REGULAR, SOFT);
        return u.canvas();
    }

    /** why null: nur der Besitzer darf das. */
    private static void tile(Ui2 u, int col, int row, String text, Consumer<Player> click, String why) {
        u.button(X + 1 + 114 * col, 180 + 27 * row, 111, 27, click == null ? "off" : "dark", null, text, click == null ? SOFT : WHITE, click,
                tip(why == null ? t("Nur der Besitzer darf das", "Only the owner can do this") : why));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Mitglieder, Verlauf, Einladen
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas members(Members v) {
        Ui2 u = ui("Mitglieder", t("Mitglieder", "Members"), Canvas.lit(v.account()), v.money());
        int n = v.list().size(), page = page(v.paging(), n, MEMBER_PER);
        for (int i = 0; i < MEMBER_PER && page * MEMBER_PER + i < n; i++) {
            Person p = v.list().get(page * MEMBER_PER + i);
            int y = 54 + 36 * i;
            u.row(W, 34, X, y + 1);
            u.mid(p.owner() ? "crown21" : "team24", X + 20, y + 18);
            u.left(X + 38, y + 9, 200, Canvas.lit(p.name()), STRONG, WHITE);
            u.left(X + 38, y + 21, 200, p.invited() ? t("Eingeladen, noch keine Antwort", "Invited, no answer yet") : p.owner() ? t("Besitzer", "Owner") : t("Mitglied", "Member"),
                    COMPACT, p.owner() ? GOLD : p.invited() ? AQUA : SOFT);
            if (p.remove() != null) {
                String what = p.invited() ? t("Zurücknehmen", "Take back") : "Entfernen";
                inRow(u, X + 253, y, 84, "dark", what, RED, p.remove(), tip(p.invited()
                        ? t("Einladung an " + p.name() + " zurücknehmen", "Take back the invite to " + p.name())
                        : t(p.name() + " aus dem Konto entfernen", "Remove " + p.name() + " from the account")));
            } else if (!p.invited()) u.right(X + 331, y + 15, 80, p.online() ? "online" : "offline", COMPACT, p.online() ? GREEN : DIM);
        }
        back(u, v.back());
        pager(u, v.paging(), page, n, MEMBER_PER);
        u.right(X + 339, FOOT + 10, 100, Canvas.lit(people(v.people(), v.max())), REGULAR, SOFT);
        return u.canvas();
    }

    static Canvas log(Log v) {
        Ui2 u = ui("Verlauf", t("Verlauf", "History"), Canvas.lit(v.account()), v.money());
        u.left(X + 7, 57, 55, "Wann", LABEL, AQUA);
        u.left(X + 72, 57, 100, "Was", LABEL, AQUA);
        u.right(X + 263, 57, 60, "Betrag", LABEL, AQUA);
        u.right(X + 336, 57, 60, "Danach", LABEL, AQUA);
        u.row(W, 150, X, 69);
        if (v.entries().isEmpty()) u.center(AXIS, 140, "Noch keine Einträge.", STRONG, 300, SOFT);
        for (int i = 0; i < Math.min(LOG_PER, v.entries().size()); i++) {
            BankLedger.Entry e = v.entries().get(i);
            int y = 76 + 14 * i;
            u.left(X + 7, y, 60, Canvas.lit(BankMenus.when(e.time())), COMPACT, SOFT);
            u.left(X + 72, y, 115, what(e), COMPACT, WHITE);
            boolean in = e.kind() == BankLedger.Kind.DEPOSIT, out = e.kind() == BankLedger.Kind.WITHDRAW;
            if (in || out) u.right(X + 263, y, 74, Canvas.lit((in ? "+" : "-") + cash(e.amount())), COMPACT, in ? GREEN : RED);
            u.right(X + 336, y, 69, Canvas.lit(cash(e.balance())), COMPACT, GOLD);
        }
        back(u, v.back());
        u.right(X + 339, FOOT + 10, 240, t("Die letzten 10 Einträge, neueste oben", "The last 10 entries, newest first"), REGULAR, SOFT);
        return u.canvas();
    }

    private static String what(BankLedger.Entry e) {
        String n = e.who();
        return switch (e.kind()) {
            case OPEN -> t(n + " eröffnet", n + " opened");
            case DEPOSIT -> t(n + " zahlt ein", n + " deposits");
            case WITHDRAW -> t(n + " hebt ab", n + " withdraws");
            case JOIN -> t(n + " tritt bei", n + " joins");
            case LEAVE -> t(n + " tritt aus", n + " leaves");
            case KICK -> t(n + " entfernt", n + " removed");
            case OWNER -> t(n + " ist Besitzer", n + " is owner");
            case RENAME -> t(n + " benennt um", n + " renames");
        };
    }

    static Canvas guests(Guests v) {
        Ui2 u = ui("Einladen", t("Einladen", "Invite"), Canvas.lit(v.account()), v.money());
        u.left(X + 3, 57, 330, t("Spieler im SMP · noch " + v.seats() + " frei", "Players in SMP · " + v.seats() + " left"), STRONG, AQUA);
        int n = v.list().size(), page = page(v.paging(), n, INVITE_PER);
        for (int i = 0; i < INVITE_PER && page * INVITE_PER + i < n; i++) {
            Guest g = v.list().get(page * INVITE_PER + i);
            int x = X + i % 2 * 174, y = 72 + i / 2 * 27;
            u.row(168, 26, x, y);
            u.mid("team18", x + 15, y + 13);
            u.left(x + 29, y + 10, 132, Canvas.lit(g.name()), STRONG, WHITE);
            u.hit(x, y, 168, 27, g.invite(), tip(t(g.name() + " einladen", "Invite " + g.name())));
        }
        if (n == 0) u.empty("team", "Niemand da", "Gerade ist niemand im SMP, den du einladen kannst.");
        back(u, v.back());
        pager(u, v.paging(), page, n, INVITE_PER);
        u.button(X + 231, FOOT, 111, 27, "dark", null, "Name eingeben", WHITE, v.byName(), "Jemanden einladen, der gerade nicht im SMP ist");
        return u.canvas();
    }

    static Canvas ask(Ask v) {
        Ui2 u = ui(v.heading(), v.heading(), t("Bitte bestätigen", "Please confirm"), v.money());
        u.row(W, 150, X, 70);
        u.pic(v.icon(), 45, AXIS, 98);
        u.center(AXIS, 126, v.title(), FEATURE, 320, WHITE);
        for (int i = 0; i < v.lines().size(); i++) u.center(AXIS, 146 + 14 * i, v.lines().get(i), REGULAR, 320, i == 0 ? CREAM : SOFT);
        back(u, v.back());
        u.button(X + 231, FOOT, 111, 27, "gold", null, v.yes(), GOLD, v.go(), v.yes());
        return u.canvas();
    }

    /** Kopf über einem Eingabefeld. */
    static Canvas form(String heading, String title, String line) {
        Canvas c = new Canvas(300).heading(heading, net.kyori.adventure.text.format.TextColor.color(0xF2C84A));
        c.box(0, 0, 300, 38, de.kuby.kubyplugins.ui.KitData.Box.NAVY);
        c.text(10, 10, Canvas.fit(title, true, 280), net.kyori.adventure.text.format.TextColor.color(GOLD), true);
        c.text(10, 22, Canvas.fit(line, false, 280), net.kyori.adventure.text.format.TextColor.color(SOFT), false);
        return c;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Beispiele für den Selbsttest: normale und längste Werte
    // ---------------------------------------------------------------------------------------------------------------

    static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        IntFunction<Consumer<Player>> any = i -> no;
        Canvas.Paging one = new Canvas.Paging(0, any);
        String longName = "W".repeat(24), who = "_WWWWWWWWWWWWWWW";
        long big = 999_999_999_999_999L, now = 1_798_000_000_000L;
        reg.accept("SMP-Bank Übersicht", () -> overview(new Overview(25_400, 1, 2, 5, List.of(
                Line.account("Shop-Kasse", 3, true, 1_250_000, no), Line.invite("Clan-Kasse", "Notch", no, no), Line.create(no)), one)));
        reg.accept("SMP-Bank Übersicht leer", () -> overview(new Overview(0, 0, 2, 5, List.of(Line.create(no)), one)));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < 9; i++) lines.add(i % 2 == 0 ? Line.account(longName, 99, i % 4 == 0, big, no) : Line.invite(longName, who, no, no));
        reg.accept("SMP-Bank Übersicht lang", () -> overview(new Overview(big, 99, 99, 99, lines, Canvas.Paging.sample(1))));
        reg.accept("SMP-Bank Konto", () -> account(new AccountView(25_400, "Shop-Kasse", true, "Alex", 3, 5, 2, 1_250_000,
                no, no, no, no, no, no, no, no, no, no, no)));
        reg.accept("SMP-Bank Konto leer", () -> account(new AccountView(0, "Shop-Kasse", false, "Alex", 1, 5, 4, 0,
                null, null, null, null, no, no, null, null, null, null, no)));
        reg.accept("SMP-Bank Konto lang", () -> account(new AccountView(big, longName, false, who, 99, 99, 99, big,
                no, no, no, no, no, no, no, no, no, no, no)));
        List<Person> team = List.of(new Person("Alex", true, false, true, null), new Person("Steve", false, false, true, no),
                new Person("Notch", false, true, false, no));
        reg.accept("SMP-Bank Mitglieder", () -> members(new Members(25_400, "Shop-Kasse", 2, 5, team, one, no)));
        List<Person> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) many.add(new Person(who, i == 0, i % 3 == 1, false, i % 3 == 0 ? null : no));
        reg.accept("SMP-Bank Mitglieder lang", () -> members(new Members(big, longName, 99, 99, many, Canvas.Paging.sample(1), no)));
        List<BankLedger.Entry> log = new ArrayList<>(), wide = new ArrayList<>();
        BankLedger.Kind[] ks = BankLedger.Kind.values();
        log.add(new BankLedger.Entry(now, BankLedger.Kind.WITHDRAW, "Steve", 50_000, 1_250_000));
        log.add(new BankLedger.Entry(now - 600_000, BankLedger.Kind.DEPOSIT, "Alex", 300_000, 1_300_000));
        log.add(new BankLedger.Entry(now - 9_000_000, BankLedger.Kind.DEPOSIT, "Steve", 1_000_000, 1_000_000));
        log.add(new BankLedger.Entry(now - 9_600_000, BankLedger.Kind.JOIN, "Steve", 0, 0));
        log.add(new BankLedger.Entry(now - 9_900_000, BankLedger.Kind.OPEN, "Alex", 0, 0));
        for (int i = 0; i < 10; i++) wide.add(new BankLedger.Entry(now, ks[i % ks.length], who, 1_000_000_000_000L, 1_000_000_000_000L));
        reg.accept("SMP-Bank Verlauf", () -> log(new Log(25_400, "Shop-Kasse", log, no)));
        reg.accept("SMP-Bank Verlauf lang", () -> log(new Log(big, longName, wide, no)));
        reg.accept("SMP-Bank Verlauf leer", () -> log(new Log(0, "abc", List.of(), no)));
        List<Guest> gs = new ArrayList<>();
        for (int i = 0; i < 30; i++) gs.add(new Guest(who, no));
        reg.accept("SMP-Bank Einladen", () -> guests(new Guests(big, longName, 99, gs, no, Canvas.Paging.sample(1), no)));
        reg.accept("SMP-Bank Einladen leer", () -> guests(new Guests(0, "Shop-Kasse", 4, List.of(), no, one, no)));
        reg.accept("SMP-Bank Rückfrage", () -> ask(new Ask(big, "Auflösen", "chest", t(longName + " auflösen?", "Dissolve " + longName + "?"),
                BankMenus.dissolveLines(big, 99, big / 99, big % 99), "Auflösen", no, no)));
        reg.accept("SMP-Bank Eingabe", () -> form("Einzahlen", longName, t("Du hast " + cash(big), "You have " + cash(big))));
    }
}
