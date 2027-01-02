package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.ui.Aurora;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Ui2;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;

/**
 * Zeichnet die SMP-Bank in der UI 2.0 (360 × 288) im Tresorraum-Design (Archiv „SMP-Bank-Tresorraum“, ChatGPT 31.12.2026,
 * tools/assets/ui2/bank; Bilder „bank/…“ in MenuArt). Tresorrad, Münzen und Wandlicht bewegen sich (tools/build_ui2_menulicht.py).
 * Daten und Klicks kommen aus {@link BankMenus}; hier wird nur gemalt. Jede Unterseite hat unten links „Zurück“ (gilt auch für ESC).
 */
final class BankPanel {

    private static final int WHITE = 0xedf6ff, GOLD = 0xffdb79, AQUA = 0x6af4e1, SOFT = 0xb5cbe4, RED = 0xff998a, OFF = 0x899eb6;
    /** Ebene der Reihen und Kästen: über der Wand (Z_BOX), unter den Tasten. */
    private static final int Z_ROW = Canvas.Z_BOX + 1;
    private static final Consumer<Player> NOTHING = p -> { };
    /** Zeilen je Seite: Übersicht, Mitglieder, Verlauf, Einladen (zwei Spalten). */
    static final int LIST_PER = 4, MEMBER_PER = 5, LOG_PER = 10, INVITE_PER = 12;
    private static final int X = 9, W = 342, AXIS = 180, FOOT = 252;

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

    /** Rückfrage: Überschrift, bis zu vier Zeilen, Ja-Taste. icon: bisheriges Bild, das Design zeigt immer die Warnung. */
    record Ask(long money, String heading, String icon, String title, List<String> lines, String yes, Consumer<Player> go, Consumer<Player> back) {}

    // ---------------------------------------------------------------------------------------------------------------
    // Bausteine
    // ---------------------------------------------------------------------------------------------------------------

    /** Fertiger Text in der Sprache des Spielers, wird nicht noch einmal übersetzt. */
    static String t(String de, String en) {
        return Canvas.lit(I18n.context() ? en : de);
    }

    static String cash(long v) {
        return Ui2.num(v) + " $";
    }

    static String people(int n, int max) {
        return I18n.context() ? n + " of " + max + (max == 1 ? " person" : " people") : n + " von " + max + (max == 1 ? " Person" : " Leuten");
    }

    private static Component tip(String s) {
        return Component.text(Canvas.unlit(s), NamedTextColor.GRAY);
    }

    private static Component word(String s) {
        return Component.text(I18n.ctx(s), NamedTextColor.GRAY);
    }

    /** Bild aus dem Satz der Bank mit der linken oberen Ecke x, y. */
    private static void art(Canvas c, String name, int x, int y, int z) {
        c.ui2Lit(x, y, "bank/" + name, z, false, 0);
    }

    private static void icon(Canvas c, String name, int x, int y) {
        art(c, name, x, y, Canvas.Z_ICON);
    }

    /**
     * Text mit der Zeilenmitte bei mid. side: 0 beginnt bei x, 1 mittig um x, 2 endet bei x. Passt er nicht in max Pixel, kommt die
     * nächste schmalere Schrift, erst in der kleinsten wird mit „…“ gekürzt.
     */
    private static void text(Canvas c, int x, int mid, int max, String text, Aurora.Face face, int rgb, int side) {
        String s = Ui2.tr(text);
        Aurora.Face f = face;
        while (f.width(s) > max && f != SMALL) f = switch (f) {
            case TITLE -> FEATURE;
            case FEATURE -> STRONG;
            case COMPACT -> SMALL;
            default -> COMPACT;
        };
        if (f.width(s) > max) {
            while (!s.isEmpty() && f.width(s + "…") > max) s = s.substring(0, s.length() - 1);
            s = s.stripTrailing() + "…";
        }
        int w = f.width(s);
        if (!s.isEmpty()) c.auroraLabel(x - w * side / 2, mid - f.cell / 2, w, f.cell, f.encode(s), s, TextColor.color(rgb));
    }

    private static void left(Canvas c, int x, int mid, int max, String text, Aurora.Face face, int rgb) {
        text(c, x, mid, max, text, face, rgb, 0);
    }

    private static void center(Canvas c, int mid, int max, String text, Aurora.Face face, int rgb) {
        text(c, AXIS, mid, max, text, face, rgb, 1);
    }

    private static void right(Canvas c, int x, int mid, int max, String text, Aurora.Face face, int rgb) {
        text(c, x, mid, max, text, face, rgb, 2);
    }

    /** Klickfläche im 9er-Raster, click null: nur der Hinweis. */
    private static void hit(Canvas c, int x, int y, int w, int h, Consumer<Player> click, Component tip) {
        c.auroraHit(x, y, w, h, click == null ? NOTHING : click, tip);
    }

    /** Taste, 27 hoch, ohne Klickfläche. kind: blue, cyan, gold, red, off; icon null: nur Text. */
    private static void button(Canvas c, int x, int y, int w, String kind, String icon, String text) {
        art(c, kind + w, x, y, Canvas.Z_BUTTON);
        if (icon != null) icon(c, icon, x + 6, y + 5);
        int rgb = switch (kind) {
            case "cyan" -> AQUA;
            case "gold" -> GOLD;
            case "red" -> RED;
            case "off" -> OFF;
            default -> WHITE;
        };
        text(c, x + w / 2 + (icon == null ? 0 : 10), y + 13, w - (icon == null ? 9 : 29), text, STRONG, rgb, 1);
    }

    /** Taste in einer Reihe: Die Klickfläche ist so hoch wie die Reihe (top bis top + 36). */
    private static void inRow(Canvas c, int x, int top, int w, String kind, String text, Consumer<Player> click, Component tip) {
        button(c, x, top + 5, w, kind, null, text);
        hit(c, x, top, w, 36, click, tip);
    }

    /** Wand, Kopf mit Tresor, Titel, Unterzeile, dem eigenen Geld und Schließen. */
    private static Canvas ui(String heading, String title, String sub, long money) {
        Canvas c = new Canvas(Aurora.WIDTH).heading(heading, TextColor.color(0xF2C84A));
        c.ui2Frame();
        art(c, "wand", 9, 36, Canvas.Z_BOX);   // sichtbar ab y 54, darüber durchsichtig
        icon(c, "tresor", 14, 6);
        left(c, 62, 20, 155, title, TITLE, GOLD);
        left(c, 62, 39, 158, sub, LABEL, SOFT);
        right(c, 320, 18, 87, t("Dein Geld", "Your money"), LABEL, SOFT);
        icon(c, "barren16", 232, 10);
        right(c, 320, 36, 90, Canvas.lit(cash(money)), FIGURE, GOLD);
        c.ui2Art(323, 14, "schliessen", Canvas.Z_BUTTON, false);
        c.ui2Art(331, 21, "ui_schliessen", Canvas.Z_ICON, false);
        hit(c, 326, 18, 20, 18, UiDialog::close, word("Schließen"));
        return c;
    }

    private static void back(Canvas c, Consumer<Player> back) {
        button(c, X, FOOT, 84, "blue", "links16", "Zurück");
        hit(c, X, FOOT, 84, 27, back, word("Zurück"));
        c.markBack(back);
    }

    private static int page(Canvas.Paging p, int size, int per) {
        return p == null ? 0 : p.page(size, per);
    }

    private static void pager(Canvas c, Canvas.Paging p, int page, int size, int per) {
        int pages = Canvas.pages(size, per);
        if (p == null || p.goTo() == null || pages <= 1) return;
        center(c, 265, 62, Canvas.lit(page + 1 + " / " + pages), STRONG, GOLD);
        if (page > 0) turn(c, 126, "links16", p.goTo().apply(page - 1), "Vorherige Seite");
        if (page + 1 < pages) turn(c, 214, "rechts16", p.goTo().apply(page + 1), "Nächste Seite");
    }

    private static void turn(Canvas c, int x, String icon, Consumer<Player> click, String tip) {
        art(c, "blue20", x, FOOT, Canvas.Z_BUTTON);
        icon(c, icon, x + 2, FOOT + 5);
        hit(c, x, FOOT, 20, 27, click, word(tip));
    }

    /** Reihe mit Bild links, top: Anfang der Klickreihe (36 hoch), die Reihe selbst liegt 1 px tiefer. */
    private static void row(Canvas c, int top, String icon) {
        art(c, "reihe", X, top + 1, Z_ROW);
        icon(c, icon, 15, top + 6);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Übersicht
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas overview(Overview v) {
        Canvas c = ui("Bank", "Bank", t("Gemeinsame Konten im SMP", "Shared accounts in SMP"), v.money());
        left(c, 22, 62, 310, t("Deine Konten · " + v.used() + "/" + v.max(), "Your accounts · " + v.used() + "/" + v.max()), STRONG, AQUA);
        int n = v.lines().size(), page = page(v.paging(), n, LIST_PER);
        for (int i = 0; i < LIST_PER && page * LIST_PER + i < n; i++) {
            Line l = v.lines().get(page * LIST_PER + i);
            int y = 72 + 36 * i;
            if (l.create() != null) create(c, v, l, y);
            else if (l.open() != null) account(c, v, l, y);
            else invited(c, l, y);
        }
        if (n <= LIST_PER) {
            center(c, 258, 330, t("Jeder kann in " + v.max() + " Konten sein, jedes Konto hat Platz für " + v.people() + " Leute.",
                    "Everyone can be in " + v.max() + " accounts, each account has room for " + v.people() + " people."), REGULAR, SOFT);
            center(c, 271, 330, t("Dein eigenes Geld steht oben rechts und gehört nicht zur Bank.",
                    "Your own money is shown at the top right and is not part of the bank."), REGULAR, SOFT);
        }
        pager(c, v.paging(), page, n, LIST_PER);
        return c;
    }

    private static void account(Canvas c, Overview v, Line l, int y) {
        row(c, y, "konto");
        left(c, 48, y + 12, 125, Canvas.lit(l.name()), STRONG, WHITE);
        left(c, 48, y + 25, 74, Canvas.lit(people(l.people(), v.people())), COMPACT, SOFT);
        left(c, 124, y + 25, 50, l.mine() ? t("Dein Konto", "Your account") : t("Mitglied", "Member"), COMPACT, AQUA);
        right(c, 269, y + 15, 99, Canvas.lit(cash(l.balance())), FIGURE, GOLD);
        button(c, 274, y + 5, 72, "gold", null, t("Öffnen", "Open"));
        hit(c, X, y, W, 36, l.open(), tip(t("Konto „" + l.name() + "“ öffnen", "Open account “" + l.name() + "”")));
    }

    private static void create(Canvas c, Overview v, Line l, int y) {
        int free = Math.max(0, v.max() - v.used());
        row(c, y, "neu");
        left(c, 48, y + 12, 210, t("Konto eröffnen", "Open an account"), STRONG, WHITE);
        left(c, 48, y + 25, 210, t("Noch " + free + " frei · kostenlos", free + " left · free of charge"), COMPACT, AQUA);
        button(c, 274, y + 5, 72, "cyan", null, t("Eröffnen", "Open"));
        hit(c, X, y, W, 36, l.create(), word("Neues Konto eröffnen"));
    }

    private static void invited(Canvas c, Line l, int y) {
        row(c, y, "brief");
        left(c, 48, y + 12, 122, Canvas.lit(l.name()), STRONG, WHITE);
        left(c, 48, y + 25, 122, t("Einladung von " + l.by(), "Invited by " + l.by()), COMPACT, AQUA);
        inRow(c, 174, y, 84, "cyan", t("Annehmen", "Accept"), l.accept(), tip(t("Dem Konto „" + l.name() + "“ beitreten", "Join account “" + l.name() + "”")));
        inRow(c, 262, y, 84, "blue", t("Ablehnen", "Decline"), l.decline(), word("Einladung ablehnen"));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Konto
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas account(AccountView v) {
        Canvas c = ui("Konto", t("Konto", "Account"), v.mine() ? t("Du bist der Besitzer", "You are the owner")
                : t("Besitzer: " + v.owner(), "Owner: " + v.owner()), v.money());
        art(c, "saldo", X, 54, Z_ROW);
        icon(c, "konto", 15, 63);
        left(c, 48, 68, 170, Canvas.lit(v.name()), FEATURE, WHITE);
        left(c, 48, 84, 170, Canvas.lit(people(v.people(), v.max())), REGULAR, AQUA);
        right(c, 341, 66, 119, t("Kontostand", "Balance"), LABEL, SOFT);
        right(c, 341, 83, 119, Canvas.lit(cash(v.balance())), FIGURE, GOLD);

        row(c, 99, "ein");
        left(c, 48, 111, 120, t("Einzahlen", "Deposit"), STRONG, WHITE);
        left(c, 48, 124, 122, t("Du hast " + cash(v.money()), "You have " + cash(v.money())), COMPACT, SOFT);
        if (v.deposit() == null) button(c, 235, 104, 111, "off", null, v.money() <= 0 ? t("Kein Geld", "No money") : t("Konto ist voll", "Account is full"));
        else {
            inRow(c, 174, 99, 84, "cyan", t("Betrag", "Amount"), v.deposit(), word("Betrag zum Einzahlen eingeben"));
            inRow(c, 262, 99, 84, "blue", t("Alles", "All"), v.depositAll(), word("Dein ganzes Geld einzahlen"));
        }
        row(c, 135, "aus");
        left(c, 48, 147, 120, t("Abheben", "Withdraw"), STRONG, WHITE);
        left(c, 48, 160, 122, t("Konto: " + cash(v.balance()), "Balance: " + cash(v.balance())), COMPACT, SOFT);
        if (v.withdraw() == null) button(c, 235, 140, 111, "off", null, t("Konto ist leer", "Account is empty"));
        else {
            inRow(c, 174, 135, 84, "gold", t("Betrag", "Amount"), v.withdraw(), word("Betrag zum Abheben eingeben"));
            inRow(c, 262, 135, 84, "blue", t("Alles", "All"), v.withdrawAll(), word("Das ganze Geld vom Konto abheben"));
        }
        tile(c, 0, 0, "mitglied", t("Mitglieder", "Members"), v.members(), t("Wer dabei ist", "Who is in"));
        tile(c, 1, 0, "buch", t("Verlauf", "History"), v.log(), t("Die letzten 10 Buchungen", "The last 10 entries"));
        tile(c, 2, 0, "brief", t("Einladen (" + v.seats() + " frei)", "Invite (" + v.seats() + " free)"), v.invite(),
                v.mine() ? v.seats() > 0 ? t("Leute in das Konto holen", "Bring people into the account") : t("Kein Platz mehr frei", "No room left") : null);
        tile(c, 0, 1, "stift", t("Umbenennen", "Rename"), v.rename(), v.mine() ? t("Neuer Name für das Konto", "New name for the account") : null);
        tile(c, 1, 1, "raus", t("Austreten", "Leave"), v.leave(), v.leave() == null ? t("Du bist allein. Lös das Konto auf, dann bekommst du das Geld.",
                "You are the only member. Dissolve it to get the money.") : t("Das Geld bleibt auf dem Konto", "The money stays in the account"));
        tile(c, 2, 1, "warnung", t("Auflösen", "Dissolve"), v.dissolve(), v.mine() ? t("Das Geld wird an alle verteilt", "The money is split between everyone") : null);
        back(c, v.back());
        right(c, 348, 265, 248, t("Alle Mitglieder dürfen einzahlen und abheben.", "All members can deposit and withdraw."), REGULAR, SOFT);
        return c;
    }

    /** Taste mit Symbol (icon16, gesperrt iconoff). why null: nur der Besitzer darf das. */
    private static void tile(Canvas c, int col, int row, String icon, String text, Consumer<Player> click, String why) {
        int x = 10 + 114 * col, y = 180 + 27 * row;
        button(c, x, y, 111, click == null ? "off" : icon.equals("warnung") ? "red" : "blue", icon + (click == null ? "off" : "16"), text);
        hit(c, x, y, 111, 27, click, tip(why == null ? t("Nur der Besitzer darf das", "Only the owner can do this") : why));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Mitglieder, Verlauf, Einladen
    // ---------------------------------------------------------------------------------------------------------------

    static Canvas members(Members v) {
        Canvas c = ui("Mitglieder", t("Mitglieder", "Members"), Canvas.lit(v.account()), v.money());
        int n = v.list().size(), page = page(v.paging(), n, MEMBER_PER);
        for (int i = 0; i < MEMBER_PER && page * MEMBER_PER + i < n; i++) {
            Person p = v.list().get(page * MEMBER_PER + i);
            int y = 54 + 36 * i;
            row(c, y, p.invited() ? "brief" : p.owner() ? "besitzer" : "mitglied");
            left(c, 48, y + 12, 190, Canvas.lit(p.name()), STRONG, WHITE);
            left(c, 48, y + 25, 194, p.invited() ? t("Eingeladen, noch keine Antwort", "Invited, no answer yet") : p.owner() ? t("Besitzer", "Owner") : t("Mitglied", "Member"),
                    COMPACT, p.invited() ? AQUA : p.owner() ? GOLD : SOFT);
            if (!p.invited()) right(c, 254, y + 18, 50, Canvas.lit(p.online() ? "online" : "offline"), COMPACT, p.online() ? AQUA : SOFT);
            if (p.remove() != null) inRow(c, 262, y, 84, "red", p.invited() ? t("Zurücknehmen", "Take back") : t("Entfernen", "Remove"), p.remove(), tip(p.invited()
                    ? t("Einladung an " + p.name() + " zurücknehmen", "Take back the invite to " + p.name())
                    : t(p.name() + " aus dem Konto entfernen", "Remove " + p.name() + " from the account")));
        }
        right(c, 348, 265, 108, Canvas.lit(people(v.people(), v.max())), REGULAR, SOFT);
        back(c, v.back());
        pager(c, v.paging(), page, n, MEMBER_PER);
        return c;
    }

    static Canvas log(Log v) {
        Canvas c = ui("Verlauf", t("Verlauf", "History"), Canvas.lit(v.account()), v.money());
        left(c, 14, 62, 50, t("Wann", "When"), LABEL, AQUA);
        left(c, 65, 62, 100, t("Was", "What"), LABEL, AQUA);
        right(c, 257, 62, 62, t("Betrag", "Amount"), LABEL, AQUA);
        right(c, 347, 62, 62, t("Danach", "After"), LABEL, AQUA);
        int n = Math.min(LOG_PER, v.entries().size());
        if (n == 0) {
            art(c, "leer", X, 69, Z_ROW);
            icon(c, "buch", 168, 114);
            center(c, 155, 300, t("Noch keine Einträge.", "No entries yet."), STRONG, SOFT);
        } else for (int i = 0; i < LOG_PER; i++) {
            int y = 72 + 16 * i, mid = y + 8;
            art(c, "zeile" + i % 2, X, y, Z_ROW);
            if (i >= n) continue;
            BankLedger.Entry e = v.entries().get(i);
            boolean in = e.kind() == BankLedger.Kind.DEPOSIT, out = e.kind() == BankLedger.Kind.WITHDRAW;
            left(c, 14, mid, 49, Canvas.lit(BankMenus.when(e.time())), COMPACT, SOFT);
            left(c, 65, mid, in || out ? 103 : 177, what(e), COMPACT, WHITE);
            if (in || out) right(c, 257, mid, 87, Canvas.lit((in ? "+" : "-") + cash(e.amount())), COMPACT, in ? AQUA : RED);
            right(c, 347, mid, 86, Canvas.lit(cash(e.balance())), COMPACT, GOLD);
        }
        right(c, 348, 265, 240, t("Die letzten 10 Einträge, neueste oben", "The last 10 entries, newest first"), REGULAR, SOFT);
        back(c, v.back());
        return c;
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
        Canvas c = ui("Einladen", t("Einladen", "Invite"), Canvas.lit(v.account()), v.money());
        left(c, 22, 62, 310, t("Spieler im SMP · noch " + v.seats() + " frei", "Players in SMP · " + v.seats() + " left"), STRONG, AQUA);
        int n = v.list().size(), page = page(v.paging(), n, INVITE_PER);
        for (int i = 0; i < INVITE_PER && page * INVITE_PER + i < n; i++) {
            Guest g = v.list().get(page * INVITE_PER + i);
            int x = X + i % 2 * 174, y = 72 + i / 2 * 27;
            art(c, "gastfeld", x, y, Z_ROW);
            icon(c, "gast16", x + 8, y + 5);
            left(c, x + 30, y + 13, 130, Canvas.lit(g.name()), STRONG, WHITE);
            hit(c, x, y, 168, 27, g.invite(), tip(t(g.name() + " einladen", "Invite " + g.name())));
        }
        if (n == 0) {
            art(c, "leer", X, 87, Z_ROW);
            icon(c, "brief45", 158, 103);
            center(c, 165, 310, t("Niemand da", "Nobody here"), FEATURE, WHITE);
            center(c, 188, 320, t("Gerade ist niemand im SMP, den du einladen kannst.", "There is nobody in SMP you can invite right now."), REGULAR, SOFT);
        }
        back(c, v.back());
        pager(c, v.paging(), page, n, INVITE_PER);
        button(c, 240, FOOT, 111, "cyan", null, t("Name eingeben", "Enter name"));
        hit(c, 240, FOOT, 111, 27, v.byName(), word("Jemanden einladen, der gerade nicht im SMP ist"));
        return c;
    }

    static Canvas ask(Ask v) {
        Canvas c = ui(v.heading(), v.heading(), t("Bitte bestätigen", "Please confirm"), v.money());
        art(c, "frage", X, 70, Z_ROW);
        icon(c, "warnung45", 158, 76);
        center(c, 133, 320, v.title(), FEATURE, WHITE);
        for (int i = 0; i < v.lines().size(); i++) center(c, 153 + 15 * i, 320, v.lines().get(i), REGULAR, i == 0 ? GOLD : SOFT);
        back(c, v.back());
        button(c, 240, FOOT, 111, "red", null, v.yes());
        hit(c, 240, FOOT, 111, 27, v.go(), word(v.yes()));
        return c;
    }

    /** Kopf über einem Eingabefeld. */
    static Canvas form(String heading, String title, String line) {
        Canvas c = new Canvas(300).heading(heading, net.kyori.adventure.text.format.TextColor.color(0xF2C84A));
        c.box(0, 0, 300, 38, de.kuby.kubyplugins.ui.KitData.Box.NAVY);
        c.text(10, 10, Canvas.fit(title, true, 280), net.kyori.adventure.text.format.TextColor.color(Ui2.GOLD), true);
        c.text(10, 22, Canvas.fit(line, false, 280), net.kyori.adventure.text.format.TextColor.color(Ui2.SOFT), false);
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
