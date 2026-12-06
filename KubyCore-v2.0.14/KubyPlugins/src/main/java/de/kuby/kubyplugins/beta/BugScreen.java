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

    /** Ansicht: offen/ausgezahlt, Start erfolgt, Juwelen je Stufe (klein, mittel, schwer, kritisch), eigene Meldungen. */
    public record View(long pending, long paid, boolean live, String startText, int[] rewards, long cap, List<BountyStore.Bug> mine) {}

    private final KubyPlugins plugin;
    private final BugBounty bounty;

    public BugScreen(KubyPlugins plugin, BugBounty bounty) {
        this.plugin = plugin;
        this.bounty = bounty;
    }

    public void open(Player p) {
        open(p, "", BugBounty.Category.SPIEL);
    }

    private void open(Player p, String draft, BugBounty.Category cat) {
        java.time.LocalDateTime at = bounty.scheduled();
        String start = bounty.live() ? "ausgezahlt" : at == null ? "zum offiziellen Start"
                : "zum Start am " + at.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        View v = new View(bounty.pending(p.getUniqueId()), bounty.paid(p.getUniqueId()), bounty.live(), start,
                new int[]{bounty.reward(BugBounty.Severity.KLEIN), bounty.reward(BugBounty.Severity.MITTEL), bounty.reward(BugBounty.Severity.SCHWER),
                        bounty.reward(BugBounty.Severity.KRITISCH)}, bounty.maxPerPlayer(), bounty.bugsOf(p.getUniqueId()));
        DialogAction send = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl)) return;
            String text = response.getText("text");
            BugBounty.Category c = BugBounty.Category.of(response.getText("art"));
            String err = bounty.report(pl, c, text, saved -> {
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
                open(pl, text == null ? "" : text, c);
                return;
            }
            UiDialog.close(pl);
        }, ONCE);
        DialogAction close = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) UiDialog.close(pl);
        }, ONCE);
        List<ActionButton> buttons = List.of(
                ActionButton.create(Msg.parse("<#6CE86E><b>Melden ✔</b>"), Msg.parse("<gray>Bug abschicken (Ort und Modus kommen automatisch mit)"), 150, send),
                ActionButton.create(Msg.parse("<#ACA48E>Schließen"), null, 150, close));
        UiDialog.open(p, UiDialog.dialog(p, head(v), inputs(draft, cat), buttons, 2));
    }

    /** Eingaben: Art des Bugs und Beschreibung (öffentlich für den Selbsttest). */
    public static List<DialogInput> inputs(String draft, BugBounty.Category cat) {
        List<SingleOptionDialogInput.OptionEntry> opts = new ArrayList<>();
        for (BugBounty.Category c : BugBounty.Category.values()) {
            opts.add(SingleOptionDialogInput.OptionEntry.create(c.key, Component.text(c.label, NamedTextColor.WHITE), c == cat));
        }
        List<DialogInput> in = new ArrayList<>();
        in.add(DialogInput.singleOption("art", Msg.parse("<#F8D35A>Was für ein Bug?"), opts).width(380).build());
        in.add(DialogInput.text("text", Msg.parse("<#F8D35A>Was ist passiert? <gray>(Was hast du gemacht, was sollte passieren, was ist passiert?)"))
                .width(380).maxLength(1000).initial(draft == null ? "" : draft)
                .multiline(TextDialogInput.MultilineOptions.create(6, 70)).build());
        return in;
    }

    /** Kopf mit Belohnung und eigenen Meldungen (öffentlich für den Selbsttest). */
    public static Canvas head(View v) {
        int shown = Math.min(ROWS, v.mine().size());
        int listH = v.mine().isEmpty() ? 26 : 20 + 12 * shown + (v.mine().size() > ROWS ? 10 : 0);
        Canvas c = new Canvas(W).heading("Bug melden", CYAN);
        c.box(0, 0, W, 80, KitData.Box.NAVY);
        c.icon(10, 10, KitData.Icon.SPIDER_EYE, true);
        c.headline(50, 10, "Bug melden", CYAN);
        c.textRight(380, 12, "Beta-Test", GRAY, false);
        if (v.live()) {
            c.text(50, 32, Canvas.fit("Beta-Belohnung: " + num(v.paid()) + " Juwelen", true, 330), GREEN, true);
            c.text(12, 45, "Ausgezahlt zum offiziellen Start. Danke fürs Testen!", LIGHT, false);
        } else {
            c.text(50, 32, Canvas.fit("Deine Belohnung: " + num(v.pending()) + " Juwelen", true, 330), GOLD, true);
            c.text(12, 45, Canvas.fit("Auszahlung " + v.startText() + ", auch nach einem Reset", false, 366), LIGHT, false);
        }
        c.text(12, 56, Canvas.fit("Juwelen je Bug: Klein " + v.rewards()[0] + " · Mittel " + v.rewards()[1] + " · Schwer " + v.rewards()[2]
                + " · Kritisch " + v.rewards()[3], false, 366), LIGHT, false);
        c.text(12, 67, Canvas.fit("Doppelfund: kleiner Dank · höchstens " + num(v.cap()) + " je Spieler", false, 366), GRAY, false);
        int y = 83;
        c.box(0, y, W, listH, KitData.Box.NAVY);
        c.text(10, y + 7, Canvas.caps("Deine Meldungen") + " (" + v.mine().size() + ")", CYAN, true);
        if (v.mine().isEmpty()) {
            c.text(12, y + 17, "Noch nichts gemeldet. Jeder Fund hilft!", GRAY, false);
        }
        for (int i = 0; i < shown; i++) {
            BountyStore.Bug b = v.mine().get(i);
            int ry = y + 19 + 12 * i;
            String[] st = status(b);
            int sw = Canvas.width(st[0], true);
            int tx = 12 + c.text(12, ry, "#" + b.id, GOLD, true) + 6;
            c.text(tx, ry, Canvas.fit(b.text, false, 376 - tx - sw - 10), LIGHT, false);
            c.textRight(378, ry, st[0], TextColor.fromHexString(st[1]), true);
        }
        if (v.mine().size() > ROWS) c.text(12, y + 19 + 12 * shown, "… und " + (v.mine().size() - ROWS) + " ältere", DIM, false);
        return c;
    }

    /** Status als Text und Farbe: „offen“, „Schwer +200“, „Doppelt“, „kein Bug“, „behoben +75“. */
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
        String[][] rows = {{"offen", ""}, {"bestaetigt", "kritisch"}, {"behoben", "mittel"}, {"doppelt", "doppelt"}, {"abgelehnt", "abgelehnt"},
                {"bestaetigt", "klein"}, {"bestaetigt", "schwer"}};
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
        int[] rw = {25, 75, 200, 500};
        reg.accept("Bug melden leer", () -> head(new View(0, 0, false, "zum offiziellen Start", rw, 5000, List.of())));
        reg.accept("Bug melden voll", () -> head(new View(1_234_567, 0, false, "zum Start am 12.12.2026", rw, 5000, mine)));
        reg.accept("Bug melden nach Start", () -> head(new View(0, 99_999, true, "ausgezahlt", rw, 5000, mine.subList(0, 3))));
    }
}
