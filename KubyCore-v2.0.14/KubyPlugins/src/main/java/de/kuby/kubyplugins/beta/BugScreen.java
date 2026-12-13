package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * /bug als Fenster (v2.07): oben die eigene Beta-Belohnung (offen bis zum Start bzw. ausgezahlt), die Juwelen je Stufe und
 * die letzten eigenen Meldungen mit Status; darunter Art des Bugs und Beschreibung, „Melden“ schickt ab.
 */
public final class BugScreen {

    static final int W = 390, ROWS = 5;
    static final TextColor CYAN = TextColor.color(0x7CF5FF), GOLD = TextColor.color(0xF8D35A), GRAY = TextColor.color(0xA0A0A8),
            LIGHT = TextColor.color(0xCAD2D4), PINK = TextColor.color(0xF08CFF), DIM = TextColor.color(0x6A6A74), GREEN = TextColor.color(0x6CE86E);
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();

    /**
     * Ansicht: offen/ausgezahlt, Start erfolgt, Juwelen je Stufe (Normal, Schädlich, Gefährlich, Deep Exploit, Besonders),
     * Dank für Doppelfunde, Bonus im Aufgabenbereich, eigene Aufgabenbereiche, Obergrenze (0 = keine), eigene Meldungen.
     */
    public record View(long pending, long paid, boolean live, String startText, int[] rewards, int dup, int areaBonus,
                       java.util.Set<String> roles, long cap, List<BountyStore.Bug> mine) {}

    private final KubyPlugins plugin;
    private final BugBounty bounty;

    public BugScreen(KubyPlugins plugin, BugBounty bounty) {
        this.plugin = plugin;
        this.bounty = bounty;
    }

    public void open(Player p) {
        String here = plugin.modes() == null ? "" : BugBounty.areaOf(String.valueOf(plugin.modes().modeOf(p.getUniqueId())));
        open(p, "", BugBounty.Category.SPIEL, here);
    }

    private void open(Player p, String draft, BugBounty.Category cat, String area) {
        java.time.LocalDateTime at = bounty.scheduled();
        String start = bounty.live() ? "ausgezahlt" : at == null ? "zum offiziellen Start"
                : "zum Start am " + at.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        View v = new View(bounty.pending(p.getUniqueId()), bounty.paid(p.getUniqueId()), bounty.live(), start,
                BugBounty.Severity.tiers().stream().mapToInt(bounty::reward).toArray(), bounty.reward(BugBounty.Severity.DOPPELT),
                bounty.areaBonus(), bounty.roles(p.getUniqueId()), bounty.maxPerPlayer(), bounty.bugsOf(p.getUniqueId()));
        DialogAction send = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl)) return;
            String text = response.getText("text");
            BugBounty.Category c = BugBounty.Category.of(response.getText("art"));
            String a = response.getText("bereich");
            String err = bounty.report(pl, c, a, text, saved -> {
                if (!pl.isOnline()) return;
                if (saved == null) {
                    Msg.send(pl, BugBounty.PREFIX + "<red>Speichern ging gerade nicht. Bitte gleich nochmal versuchen.");
                    return;
                }
                Sfx.play(plugin, pl, Sfx.Kind.SUCCESS);
                Msg.send(pl, BugBounty.PREFIX + "<green>Bug #" + saved.id + " gespeichert. Danke! <gray>Das Team bewertet ihn, dann siehst du hier deine Juwelen.");
                if (saved.diag.contains("ähnlich wie #")) {
                    Msg.send(pl, BugBounty.PREFIX + "<gray>Hinweis: ein ähnlicher Bug wurde schon gemeldet. Ist es derselbe, gibt es nur den kleinen Dank für Doppelfunde.");
                }
            });
            if (err != null) {
                Sfx.play(plugin, pl, Sfx.Kind.ERROR);
                Msg.send(pl, BugBounty.PREFIX + "<red>" + Msg.escape(err));
                open(pl, text == null ? "" : text, c, a);
                return;
            }
            UiDialog.close(pl);
        }, ONCE);
        DialogAction close = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) UiDialog.close(pl);
        }, ONCE);
        DialogAction board = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) openBoard(pl);
        }, ONCE);
        List<ActionButton> buttons = List.of(
                ActionButton.create(Msg.parse("<#6CE86E><b>Melden ✔</b>"), Msg.parse("<gray>Bug abschicken (Ort und Modus kommen automatisch mit)"), 120, send),
                ActionButton.create(Msg.parse("<#F8D35A>Bestenliste</#F8D35A>"), Msg.parse("<gray>Top 10 der Bug-Jäger"), 120, board),
                ActionButton.create(Msg.parse("<#ACA48E>Schließen"), null, 120, close));
        UiDialog.open(p, UiDialog.dialog(p, head(v), inputs(draft, cat, area), buttons, 3));
    }

    /** Eintrag der Bestenliste: Name, Juwelen gesamt, bestätigte Bugs. */
    public record Row(String name, long jewels, long bugs) {}

    public void openBoard(Player p) {
        List<Row> rows = new ArrayList<>();
        for (java.util.Map.Entry<java.util.UUID, long[]> e : bounty.top(10)) {
            long[] t = e.getValue();
            rows.add(new Row(bounty.nameOf(e.getKey()), t[0] + t[1], t[2]));
        }
        long money = plugin.getConfig().getLong("beta.epic-tester-geld", 150_000L);
        UiDialog.open(p, UiDialog.dialog(p, board(rows, bounty.live(), money), 0));
    }

    static final TextColor SILVER = TextColor.color(0xD8DDE6), BRONZE = TextColor.color(0xE0985A);

    /** Bestenliste der Bug-Jäger (öffentlich für den Selbsttest): Top 10 nach Juwelen, Top 3 hervorgehoben. */
    public static Canvas board(List<Row> rows, boolean live, long money) {
        int n = Math.min(10, rows.size());
        int listH = 22 + Math.max(1, n) * 12 + 4;
        Canvas c = new Canvas(W).heading("Bug-Jäger", GOLD);
        int y0 = GLOW;
        c.box(0, y0, W, 46, KitData.Box.NAVY);
        c.glow(0, y0, W, 46, Canvas.Fx.RING_CYAN);
        c.fx(10, y0 + 7, 32, 32, Canvas.Fx.ICON_BUG);
        c.headline(50, y0 + 8, "Bug-Jäger", GOLD);
        c.textRight(380, y0 + 10, "Top 10 nach Juwelen", GRAY, false);
        c.text(50, y0 + 30, Canvas.fit((live ? "Die Top 3 zum Start: " : "Zum Start bekommen die Top 3: ")
                + "Titel Epic Tester und " + num(money) + " $", false, 330), CYAN, false);
        int y = y0 + 46 + 2 * GLOW;
        c.box(0, y, W, listH, KitData.Box.PURPLE);
        c.glow(0, y, W, listH, Canvas.Fx.RING_VIOLET);
        c.text(10, y + 7, Canvas.caps("Rang"), VIOLET, true);
        c.text(48, y + 7, Canvas.caps("Name"), VIOLET, true);
        c.textRight(300, y + 7, Canvas.caps("Juwelen"), VIOLET, true);
        c.textRight(378, y + 7, Canvas.caps("Bugs"), VIOLET, true);
        if (n == 0) c.text(12, y + 21, "Noch keine bewerteten Bugs. Der erste Platz ist frei!", GRAY, false);
        for (int i = 0; i < n; i++) {
            Row r = rows.get(i);
            int ry = y + 21 + 12 * i;
            TextColor col = i == 0 ? GOLD : i == 1 ? SILVER : i == 2 ? BRONZE : LIGHT;
            c.text(12, ry, (i + 1) + ".", col, i < 3);
            c.text(48, ry, Canvas.fit(r.name(), i < 3, 190), col, i < 3);
            c.textRight(300, ry, num(r.jewels()), PINK, false);
            c.textRight(378, ry, String.valueOf(r.bugs()), GRAY, false);
        }
        c.text(0, y + listH + GLOW - 8, " ", DIM, false);
        return c;
    }

    /** Eingaben: Art des Bugs, Bereich (vorgewählt: wo der Spieler gerade ist) und Beschreibung (öffentlich für den Selbsttest). */
    public static List<DialogInput> inputs(String draft, BugBounty.Category cat, String area) {
        List<SingleOptionDialogInput.OptionEntry> opts = new ArrayList<>();
        for (BugBounty.Category c : BugBounty.Category.values()) {
            opts.add(SingleOptionDialogInput.OptionEntry.create(c.key, Component.text(c.label, NamedTextColor.WHITE), c == cat));
        }
        List<DialogInput> in = new ArrayList<>();
        in.add(DialogInput.singleOption("art", Msg.parse("<#F8D35A>Was für ein Bug?"), opts).width(380).build());
        List<SingleOptionDialogInput.OptionEntry> areas = new ArrayList<>();
        String sel = area == null || !BugBounty.AREAS.contains(area) ? BugBounty.AREAS.get(0) : area;
        for (String a : BugBounty.AREAS) {
            areas.add(SingleOptionDialogInput.OptionEntry.create(a, Component.text(BugBounty.areaLabel(a), NamedTextColor.WHITE), a.equals(sel)));
        }
        in.add(DialogInput.singleOption("bereich", Msg.parse("<#F8D35A>Wo ist der Bug?"), areas).width(380).build());
        in.add(DialogInput.text("text", Msg.parse("<#F8D35A>Was ist passiert? <gray>(Was hast du gemacht, was sollte passieren, was ist passiert?)"))
                .width(380).maxLength(1000).initial(draft == null ? "" : draft)
                .multiline(TextDialogInput.MultilineOptions.create(6, 70)).build());
        return in;
    }

    /** Rand oben und zwischen den Kästen: Platz für das Neon-Leuchten (6 px je Kasten). */
    static final int GLOW = 6, HEAD_H = 92;
    static final TextColor VIOLET = TextColor.color(0xD7B0FF);

    /**
     * Kopf mit Belohnung und eigenen Meldungen (öffentlich für den Selbsttest). Oben Navy mit Käfer-Icon, Cyan-Leuchten
     * und einem Glanz, der über den Kasten zieht; die Meldungen violett mit Leuchten, an dem ein Funke entlangläuft.
     */
    public static Canvas head(View v) {
        int shown = Math.min(ROWS, v.mine().size());
        int listH = v.mine().isEmpty() ? 26 : 20 + 12 * shown + (v.mine().size() > ROWS ? 10 : 0);
        Canvas c = new Canvas(W).heading("Bug melden", CYAN);
        int y0 = GLOW;
        c.box(0, y0, W, HEAD_H, KitData.Box.NAVY);
        c.glow(0, y0, W, HEAD_H, Canvas.Fx.RING_CYAN);
        c.fx(0, y0, W, HEAD_H, Canvas.Fx.BAND);
        c.fx(10, y0 + 9, 32, 32, Canvas.Fx.ICON_BUG);
        c.headline(50, y0 + 10, "Bug melden", CYAN);
        c.textRight(380, y0 + 12, "Beta-Test", GRAY, false);
        if (v.live()) {
            c.text(50, y0 + 32, Canvas.fit("Beta-Belohnung: " + num(v.paid()) + " Juwelen", true, 330), GREEN, true);
            c.text(12, y0 + 45, "Ausgezahlt zum offiziellen Start. Danke fürs Testen!", LIGHT, false);
        } else {
            c.text(50, y0 + 32, Canvas.fit("Deine Belohnung: " + num(v.pending()) + " Juwelen", true, 330), GOLD, true);
            c.text(12, y0 + 45, Canvas.fit("Auszahlung " + v.startText() + ", auch nach einem Reset", false, 366), LIGHT, false);
        }
        List<BugBounty.Severity> tiers = BugBounty.Severity.tiers();
        List<Canvas.Span> a = new ArrayList<>(), b = new ArrayList<>();
        a.add(Canvas.Span.of("Juwelen je Bug: ", LIGHT));
        for (int i = 0; i < tiers.size(); i++) {
            List<Canvas.Span> row = i < 3 ? a : b;
            if (i != 0 && i != 3) row.add(Canvas.Span.of(" · ", DIM));
            row.add(Canvas.Span.of(tiers.get(i).label + " ", TextColor.fromHexString(tiers.get(i).color)));
            row.add(Canvas.Span.of(num(i < v.rewards().length ? v.rewards()[i] : tiers.get(i).def), LIGHT));
        }
        if (v.areaBonus() > 0) {
            b.add(Canvas.Span.of(" · ", DIM));
            b.add(Canvas.Span.of("in deiner Aufgabe +" + num(v.areaBonus()), CYAN));
        }
        c.text(12, y0 + 56, a, 366);
        c.text(12, y0 + 67, b, 366);
        String roles = v.roles().isEmpty() ? "noch keine" : String.join(", ", v.roles().stream().map(BugBounty::areaLabel).toList());
        c.text(12, y0 + 78, Canvas.fit("Deine Aufgabe: " + roles + " · Doppelfund: " + v.dup() + " Dank"
                + (v.cap() > 0 ? " · höchstens " + num(v.cap()) : ""), false, 366), GRAY, false);
        int y = y0 + HEAD_H + 2 * GLOW;
        c.box(0, y, W, listH, KitData.Box.PURPLE);
        c.glow(0, y, W, listH, Canvas.Fx.RING_VIOLET);
        c.text(10, y + 7, Canvas.caps("Deine Meldungen") + " (" + v.mine().size() + ")", VIOLET, true);
        if (v.mine().isEmpty()) {
            c.text(12, y + 17, "Noch nichts gemeldet. Jeder Fund hilft!", GRAY, false);
        }
        for (int i = 0; i < shown; i++) {
            BountyStore.Bug bug = v.mine().get(i);
            int ry = y + 19 + 12 * i;
            String[] st = status(bug);
            int sw = Canvas.width(st[0], true);
            boolean open = "offen".equals(bug.status);
            int tx = 12 + c.text(12, ry, "#" + bug.id, GOLD, true) + 6;
            c.text(tx, ry, Canvas.fit(bug.text, false, 376 - tx - sw - 10 - (open ? 10 : 0)), LIGHT, false);
            c.textRight(378, ry, st[0], TextColor.fromHexString(st[1]), true);
            if (open) c.fx(378 - sw - 10, ry + 1, 6, 6, Canvas.Fx.DOT_AMBER);
        }
        if (v.mine().size() > ROWS) c.text(12, y + 19 + 12 * shown, "… und " + (v.mine().size() - ROWS) + " ältere", DIM, false);
        // Platz unter dem letzten Kasten, damit das Leuchten nicht an den Eingaben klebt
        c.text(0, y + listH + GLOW - 8, " ", DIM, false);
        return c;
    }

    /** Status als Text und Farbe: „wird geprüft“, „Gefährlich +550“, „Doppelt +10“, „kein Bug“, „behoben +300“. */
    static String[] status(BountyStore.Bug b) {
        BugBounty.Severity s = BugBounty.Severity.of(b.severity);
        String plus = b.reward > 0 ? " +" + b.reward : "";
        return switch (b.status) {
            case "offen" -> new String[]{"wird geprüft", "#A0A0A8"};
            case "behoben" -> new String[]{"behoben" + plus, "#6CE86E"};
            case "doppelt" -> new String[]{"Doppelt" + plus, "#ACA48E"};
            case "abgelehnt" -> new String[]{"kein Bug", "#7E7868"};
            default -> new String[]{(s == null ? b.severity : s.label) + plus, s == null ? "#FFFFFF" : s.color};
        };
    }

    static String num(long n) {
        return String.format(java.util.Locale.GERMANY, "%,d", n);
    }

    /** Selbsttest: leer, gefüllt (lange Texte, alle Stufen), nach dem Start. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        List<BountyStore.Bug> mine = new ArrayList<>();
        String[][] rows = {{"offen", ""}, {"bestaetigt", "deep"}, {"behoben", "schaedlich"}, {"doppelt", "doppelt"}, {"abgelehnt", "abgelehnt"},
                {"bestaetigt", "besonders"}, {"bestaetigt", "gefaehrlich"}};
        for (int i = 0; i < rows.length; i++) {
            BountyStore.Bug b = new BountyStore.Bug();
            b.id = 1234 - i;
            b.status = rows[i][0];
            b.severity = rows[i][1];
            BugBounty.Severity s = BugBounty.Severity.of(rows[i][1]);
            b.reward = s == null ? 0 : s.def;
            b.text = "Wenn man im Casino an der Kasse Chips kauft und gleichzeitig das Inventar öffnet, " + "W".repeat(i * 10);
            mine.add(b);
        }
        int[] rw = {100, 300, 550, 1000, 2000};
        java.util.Set<String> none = java.util.Set.of(), two = new java.util.LinkedHashSet<>(List.of("survival", "skyblock"));
        reg.accept("Bug melden leer", () -> head(new View(0, 0, false, "zum offiziellen Start", rw, 10, 300, none, 0, List.of())));
        reg.accept("Bug melden voll", () -> head(new View(1_234_567, 0, false, "zum Start am 12.12.2026", rw, 10, 300, two, 0, mine)));
        reg.accept("Bug melden nach Start", () -> head(new View(0, 99_999, true, "ausgezahlt", rw, 10, 300, two, 50_000, mine.subList(0, 3))));
        List<Row> top = new ArrayList<>();
        for (int i = 0; i < 10; i++) top.add(new Row(i == 0 ? "Ein_sehr_langer_Name" : "Tester" + i, 12_000L - i * 1_100L, 12 - i));
        reg.accept("Bug-Jäger leer", () -> board(List.of(), false, 150_000));
        reg.accept("Bug-Jäger voll", () -> board(top, true, 150_000));
    }
}
