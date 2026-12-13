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
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * /bug als Fenster mit vier Reitern (v2.07, poliert 13.12.2026, Besitzer: „ich weiß es soll nur einen technischen Nutzen
 * erfüllen, aber ich hasse unfertige Dinge“). Gleicher Kopf auf jeder Seite (Käfer, Titel, deine Juwelen), darunter die
 * Reiter:
 * <ul>
 *   <li><b>Melden</b>: kurzer Kopf, darunter Art, Bereich und Beschreibung; passt ohne Scrollen</li>
 *   <li><b>Meine Bugs</b>: jede Meldung als Karte mit Status-Symbol, Farbstreifen, Art und Juwelen, 5 je Seite</li>
 *   <li><b>Bug-Jäger</b>: Podest für die Top 3 (Platz 1 in der Mitte, höher, golden), Plätze 4 bis 10, dein Platz</li>
 *   <li><b>Belohnungen</b>: Juwelen je Stufe als Kacheln, Boni, Abzeichen für alle Tester und Preis der Top 3</li>
 * </ul>
 */
public final class BugScreen {

    static final int W = 390, PER_PAGE = 5;
    static final TextColor CYAN = TextColor.color(0x7CF5FF), GOLD = TextColor.color(0xF8D35A), GRAY = TextColor.color(0xA0A0A8),
            LIGHT = TextColor.color(0xCAD2D4), PINK = TextColor.color(0xF08CFF), DIM = TextColor.color(0x6A6A74), GREEN = TextColor.color(0x6CE86E),
            WHITE = TextColor.color(0xF4F4F4), CREAM = TextColor.color(0xF2E8FF);
    static final TextColor SILVER = TextColor.color(0xD8DDE6), BRONZE = TextColor.color(0xE0985A), VIOLET = TextColor.color(0xD7B0FF);
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();

    /** Rand oben und zwischen den Kästen: Platz für das Neon-Leuchten (6 px je Kasten). */
    static final int GLOW = 6, HEAD_H = 44, TABS_Y = GLOW + HEAD_H + GLOW + 2, BODY_Y = TABS_Y + KitData.SMALL_H + 6;

    /** Reiter des Fensters. */
    public enum Tab {
        MELDEN("Melden"), MEINE("Meine Bugs"), JAEGER("Bug-Jäger"), BELOHNUNG("Belohnungen");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    /**
     * Ansicht: offen/ausgezahlt, Start erfolgt, Juwelen je Stufe (Normal, Schädlich, Gefährlich, Deep Exploit, Besonders),
     * Dank für Doppelfunde, Bonus im Aufgabenbereich, eigene Aufgabenbereiche, Obergrenze (0 = keine), eigene Meldungen.
     */
    public record View(long pending, long paid, boolean live, String startText, int[] rewards, int dup, int areaBonus,
                       java.util.Set<String> roles, long cap, List<BountyStore.Bug> mine) {
        long jewels() {
            return live ? paid : pending;
        }
    }

    /** Eintrag der Bestenliste: Name, Juwelen gesamt, bestätigte Bugs. */
    public record Row(String name, long jewels, long bugs) {}

    /** Eigener Platz in der Bestenliste (place 0 = noch keiner). */
    public record Me(int place, long jewels) {}

    private final KubyPlugins plugin;
    private final BugBounty bounty;

    public BugScreen(KubyPlugins plugin, BugBounty bounty) {
        this.plugin = plugin;
        this.bounty = bounty;
    }

    // =================================================================================================================
    // Öffnen
    // =================================================================================================================

    public void open(Player p) {
        String here = plugin.modes() == null ? "" : BugBounty.areaOf(String.valueOf(plugin.modes().modeOf(p.getUniqueId())));
        open(p, "", BugBounty.Category.SPIEL, here);
    }

    private View view(Player p) {
        java.time.LocalDateTime at = bounty.scheduled();
        String start = bounty.live() ? "ausgezahlt" : at == null ? "zum offiziellen Start"
                : "zum Start am " + at.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        return new View(bounty.pending(p.getUniqueId()), bounty.paid(p.getUniqueId()), bounty.live(), start,
                BugBounty.Severity.tiers().stream().mapToInt(bounty::reward).toArray(), bounty.reward(BugBounty.Severity.DOPPELT),
                bounty.areaBonus(), bounty.roles(p.getUniqueId()), bounty.maxPerPlayer(), bounty.bugsOf(p.getUniqueId()));
    }

    /** Klick auf einen Reiter: öffnet diese Seite (Melden mit leerem Entwurf). */
    private Function<Tab, Consumer<Player>> nav() {
        return t -> pl -> {
            Sfx.play(plugin, pl, Sfx.Kind.CLICK);
            switch (t) {
                case MELDEN -> open(pl);
                case MEINE -> openMine(pl, 0);
                case JAEGER -> openBoard(pl);
                case BELOHNUNG -> openRewards(pl);
            }
        };
    }

    private void open(Player p, String draft, BugBounty.Category cat, String area) {
        View v = view(p);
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
                Msg.send(pl, BugBounty.PREFIX + "<green>Bug #" + saved.id + " gespeichert. Danke! <gray>Das Team bewertet ihn, unter „Meine Bugs“ siehst du dann deine Juwelen.");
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
        List<ActionButton> buttons = List.of(
                ActionButton.create(Msg.parse("<#6CE86E><b>Melden ✔</b>"), Msg.parse("<gray>Bug abschicken (Ort und Modus kommen automatisch mit)"), 186, send),
                ActionButton.create(Msg.parse("<#ACA48E>Schließen"), null, 186, close));
        UiDialog.open(p, UiDialog.dialog(p, head(v, nav()), inputs(draft, cat, area), buttons, 2));
    }

    public void openMine(Player p, int page) {
        View v = view(p);
        int pages = Math.max(1, Canvas.pages(v.mine().size(), PER_PAGE));
        int pg = Math.max(0, Math.min(page, pages - 1));
        UiDialog.show(p, mine(v, pg, nav(), n -> pl -> openMine(pl, n)), 0);
    }

    public void openBoard(Player p) {
        List<Row> rows = new ArrayList<>();
        int place = 0;
        long mine = 0;
        UUID id = p.getUniqueId();
        List<java.util.Map.Entry<UUID, long[]>> all = bounty.top(Integer.MAX_VALUE);
        for (int i = 0; i < all.size(); i++) {
            java.util.Map.Entry<UUID, long[]> e = all.get(i);
            long[] t = e.getValue();
            if (i < 10) rows.add(new Row(bounty.nameOf(e.getKey()), t[0] + t[1], t[2]));
            if (e.getKey().equals(id)) {
                place = i + 1;
                mine = t[0] + t[1];
            }
        }
        long money = plugin.getConfig().getLong("beta.epic-tester-geld", 150_000L);
        UiDialog.show(p, board(view(p), rows, new Me(place, mine), money, nav()), 0);
    }

    public void openRewards(Player p) {
        long money = plugin.getConfig().getLong("beta.epic-tester-geld", 150_000L);
        UiDialog.show(p, rewards(view(p), money, nav()), 0);
    }

    // =================================================================================================================
    // Gemeinsamer Kopf und Reiter
    // =================================================================================================================

    /** Kopf: Navy mit Cyan-Leuchten und Glanz, Käfer, Titel und Untertitel; rechts deine Juwelen mit Juwel. */
    static Canvas frame(View v, String title, String sub, Tab tab, Function<Tab, Consumer<Player>> nav) {
        Canvas c = new Canvas(W).heading(title, CYAN);
        int y0 = GLOW;
        c.box(0, y0, W, HEAD_H, KitData.Box.NAVY);
        c.glow(0, y0, W, HEAD_H, Canvas.Fx.RING_CYAN);
        c.fx(0, y0, W, HEAD_H, Canvas.Fx.BAND);
        c.fx(8, y0 + 6, 32, 32, Canvas.Fx.ICON_BUG);
        c.headline(48, y0 + 6, title, CYAN);
        c.text(48, y0 + 29, Canvas.fit(sub, false, 220), GRAY, false);
        // rechts: Juwelen (vor dem Start offen, danach ausgezahlt)
        c.textRight(W - 10, y0 + 8, v.live() ? "Ausgezahlt" : "Deine Juwelen", GRAY, false);
        int nw = c.textRight(W - 10, y0 + 24, num(v.jewels()), v.live() ? GREEN : GOLD, true);
        c.sprite(W - 10 - nw - 12, y0 + 22, KitData.Sprite.IB_HUD_GEM);
        tabs(c, TABS_Y, tab, v.mine().size(), nav);
        return c;
    }

    /** Vier Reiter nebeneinander (Tech-Knöpfe); der aktive leuchtet, „Meine Bugs“ zeigt die Anzahl. */
    static void tabs(Canvas c, int y, Tab active, int count, Function<Tab, Consumer<Player>> nav) {
        Tab[] all = Tab.values();
        int gap = 4, w = (W - gap * (all.length - 1)) / all.length;
        for (int i = 0; i < all.length; i++) {
            Tab t = all[i];
            int x = i * (w + gap);
            boolean on = t == active;
            String label = t == Tab.MEINE && count > 0 ? t.label + " (" + count + ")" : t.label;
            c.smallButton(x, y, w, on ? KitData.Small.TECH_ON : KitData.Small.TECH, Canvas.fit(label, true, w - 8), on ? WHITE : LIGHT, true);
            if (!on && nav != null) c.action(x, y, w, KitData.SMALL_H, nav.apply(t), t.label);
        }
    }

    // =================================================================================================================
    // Melden
    // =================================================================================================================

    /** Seite „Melden“ (öffentlich für den Selbsttest): Kopf, Reiter, ein Hinweis; darunter folgen die Eingaben. */
    public static Canvas head(View v, Function<Tab, Consumer<Player>> nav) {
        String sub = v.live() ? "Danke fürs Testen!" : "Auszahlung " + v.startText();
        Canvas c = frame(v, "Bug melden", sub, Tab.MELDEN, nav);
        int y = BODY_Y;
        List<Canvas.Span> hint = new ArrayList<>();
        hint.add(Canvas.Span.of("Ort, Modus, TPS und Ping kommen automatisch mit", GRAY));
        if (v.areaBonus() > 0) {
            hint.add(Canvas.Span.of(" · ", DIM));
            hint.add(Canvas.Span.of("in deiner Aufgabe +" + num(v.areaBonus()), CYAN));
        }
        c.text(2, y, hint, W - 4);
        // Platz, damit die Eingaben nicht am Text kleben
        c.text(0, y + 12, " ", DIM, false);
        return c;
    }

    /** Alte Fassung für den Selbsttest ohne Klicks. */
    public static Canvas head(View v) {
        return head(v, null);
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
        in.add(DialogInput.text("text", Msg.parse("<#F8D35A>Was ist passiert? <gray>(Was hast du gemacht, was sollte passieren?)"))
                .width(380).maxLength(1000).initial(draft == null ? "" : draft)
                .multiline(TextDialogInput.MultilineOptions.create(5, 60)).build());
        return in;
    }

    // =================================================================================================================
    // Meine Bugs
    // =================================================================================================================

    /** Aussehen eines Status: Text, Farbe, Symbol, Farbstreifen. */
    record Look(String label, TextColor color, KitData.Icon icon, TextColor bar) {}

    static Look look(BountyStore.Bug b) {
        BugBounty.Severity s = BugBounty.Severity.of(b.severity);
        return switch (b.status) {
            case "offen" -> new Look("wird geprüft", GRAY, KitData.Icon.CLOCK, TextColor.color(0xF8C84A));
            case "behoben" -> new Look("behoben", GREEN, KitData.Icon.SMITHING_TABLE, GREEN);
            case "doppelt" -> new Look("Doppelt", TextColor.color(0xACA48E), KitData.Icon.PAPER, TextColor.color(0x8A8470));
            case "abgelehnt" -> new Look("kein Bug", TextColor.color(0x9A9484), KitData.Icon.BARRIER, TextColor.color(0x5A5650));
            default -> {
                TextColor col = s == null ? WHITE : TextColor.fromHexString(s.color);
                yield new Look(s == null ? b.severity : s.label, col, KitData.Icon.DIAMOND, col);
            }
        };
    }

    /** Status als Text und Farbe (für Chat und alte Aufrufe): „wird geprüft“, „Gefährlich +550“ … */
    static String[] status(BountyStore.Bug b) {
        Look l = look(b);
        String plus = b.reward > 0 && !"offen".equals(b.status) ? " +" + b.reward : "";
        return new String[]{l.label() + plus, l.color().asHexString()};
    }

    /** Seite „Meine Bugs“ (öffentlich für den Selbsttest): Karten mit Status, 5 je Seite. */
    public static Canvas mine(View v, int page, Function<Tab, Consumer<Player>> nav, java.util.function.IntFunction<Consumer<Player>> goTo) {
        int n = v.mine().size();
        long done = v.mine().stream().filter(b -> !"offen".equals(b.status)).count();
        String sub = n == 0 ? "Noch keine Meldungen" : n + (n == 1 ? " Meldung" : " Meldungen") + " · " + done + " bewertet";
        Canvas c = frame(v, "Meine Bugs", sub, Tab.MEINE, nav);
        int y = BODY_Y;
        if (n == 0) {
            c.box(0, y, W, 58, KitData.Box.PURPLE);
            c.glow(0, y, W, 58, Canvas.Fx.RING_VIOLET);
            c.icon(14, y + 13, KitData.Icon.SPYGLASS, true);
            c.text(56, y + 14, "Noch nichts gemeldet", VIOLET, true);
            c.text(56, y + 28, "Jeder Fund hilft. Unter „Melden“ geht es los,", LIGHT, false);
            c.text(56, y + 39, "hier siehst du dann Status und Juwelen.", LIGHT, false);
            c.text(0, y + 58 + GLOW - 8, " ", DIM, false);
            return c;
        }
        List<BountyStore.Bug> list = Canvas.slice(v.mine(), page, PER_PAGE);
        for (BountyStore.Bug b : list) {
            card(c, y, b);
            y += 34;
        }
        int pages = Canvas.pages(n, PER_PAGE);
        if (pages > 1) c.pager(y + 2, page, pages, goTo, WHITE, GRAY);
        return c;
    }

    /** Eine Meldung als Karte: Farbstreifen, Status-Symbol, Nummer und Art, Text, rechts Status und Juwelen. */
    static void card(Canvas c, int y, BountyStore.Bug b) {
        Look l = look(b);
        boolean open = "offen".equals(b.status);
        c.box(0, y, W, 30, KitData.Box.NAVY);
        c.vbar(5, y + 5, 3, 20, l.bar());
        c.icon(13, y + 7, l.icon(), false);
        // rechts: Status, darunter Juwelen
        int sw = c.textRight(W - 8, y + 6, l.label(), l.color(), true);
        if (open) c.fx(W - 8 - sw - 9, y + 7, 6, 6, Canvas.Fx.DOT_AMBER);
        int rw = 0;
        if (b.reward > 0 && !open) {
            rw = c.textRight(W - 8, y + 18, "+" + num(b.reward), PINK, true);
            c.sprite(W - 8 - rw - 10, y + 16, KitData.Sprite.IB_HUD_GEM);
            rw += 12;
        } else if (open) {
            rw = c.textRight(W - 8, y + 18, "Juwelen nach Prüfung", DIM, false);
        }
        int right = W - 8 - Math.max(sw + (open ? 12 : 0), rw) - 10;
        int tx = 36 + c.text(36, y + 6, "#" + b.id, GOLD, true) + 5;
        String cat = BugBounty.Category.of(b.category).label;
        String area = b.area == null || b.area.isEmpty() ? "" : " · " + BugBounty.areaLabel(b.area);
        c.text(tx, y + 6, Canvas.fit(cat + area, false, right - tx), GRAY, false);
        c.text(36, y + 18, Canvas.fit(b.text, false, right - 36), LIGHT, false);
    }

    // =================================================================================================================
    // Bug-Jäger (Bestenliste)
    // =================================================================================================================

    /** Seite „Bug-Jäger“ (öffentlich für den Selbsttest): Podest 2 | 1 | 3, Plätze 4 bis 10, eigener Platz. */
    public static Canvas board(View v, List<Row> rows, Me me, long money, Function<Tab, Consumer<Player>> nav) {
        Canvas c = frame(v, "Bug-Jäger", "Top 3 zum Start: Epic Tester + " + num(money) + " $", Tab.JAEGER, nav);
        int y = BODY_Y;
        int pw = (W - 8) / 3, tall = 74;
        int[][] pod = {{1, 0, 14}, {0, pw + 4, 0}, {2, 2 * (pw + 4), 22}};
        TextColor[] medal = {GOLD, SILVER, BRONZE};
        KitData.Box[] boxes = {KitData.Box.GOLD, KitData.Box.GRAY, KitData.Box.WOOD_CARD};
        for (int[] pd : pod) {
            int rank = pd[0], x = pd[1], top = y + pd[2], h = tall - pd[2];
            Row r = rank < rows.size() ? rows.get(rank) : null;
            c.box(x, top, pw, h, boxes[rank]);
            String no = "#" + (rank + 1);
            c.title(x + (pw - Canvas.titleWidth(no)) / 2, top + 6, no, rank == 0, rank == 0 ? null : medal[rank]);
            c.textCenter(x + pw / 2, top + 28, r == null ? "noch frei" : Canvas.fit(Canvas.lit(r.name()), true, pw - 12),
                    r == null ? DIM : CREAM, r != null);
            if (r != null && h >= 50) {
                int vw = Canvas.width(num(r.jewels()), true) + 12;
                int vx = x + (pw - vw) / 2;
                c.sprite(vx, top + 38, KitData.Sprite.IB_HUD_GEM);
                c.text(vx + 12, top + 40, num(r.jewels()), PINK, true);
                if (h >= 60) c.textCenter(x + pw / 2, top + 52, r.bugs() + (r.bugs() == 1 ? " Bug" : " Bugs"), GRAY, false);
            }
        }
        y += tall + 6;
        // Plätze 4 bis 10 in zwei Spalten (4–7 links, 8–10 rechts, unten rechts der eigene Platz)
        int cw = (W - 4) / 2;
        for (int i = 3; i < 10; i++) {
            Row r = i < rows.size() ? rows.get(i) : null;
            int col = (i - 3) / 4, x = col * (cw + 4), ry = y + ((i - 3) % 4) * 20;
            c.box(x, ry, cw, 18, KitData.Box.NAVY);
            c.textRight(x + 26, ry + 5, "#" + (i + 1), GRAY, true);
            if (r != null) {
                int vw = c.textRight(x + cw - 8, ry + 5, num(r.jewels()), PINK, true);
                c.text(x + 34, ry + 5, Canvas.fit(Canvas.lit(r.name()), false, cw - 8 - vw - 8 - 34), LIGHT, false);
            } else {
                c.text(x + 34, ry + 5, "—", DIM, false);
            }
        }
        // eigener Platz (unten rechts, golden umrandet)
        int mx = cw + 4, my = y + 3 * 20;
        c.box(mx, my, cw, 18, KitData.Box.GOLD);
        String mt = me.place() > 0 ? "Du: Platz " + me.place() + " · " + num(me.jewels()) : "Du: noch kein Platz";
        c.textCenter(mx + cw / 2, my + 5, Canvas.fit(mt, true, cw - 12), GOLD, true);
        c.text(0, y + 4 * 20 + 2, " ", DIM, false);
        return c;
    }

    // =================================================================================================================
    // Belohnungen
    // =================================================================================================================

    /** Seite „Belohnungen“ (öffentlich für den Selbsttest): Stufen als Kacheln, Boni, Abzeichen, Preis der Top 3. */
    public static Canvas rewards(View v, long money, Function<Tab, Consumer<Player>> nav) {
        Canvas c = frame(v, "Belohnungen", "Juwelen je bestätigtem Bug", Tab.BELOHNUNG, nav);
        int y = BODY_Y;
        List<BugBounty.Severity> tiers = BugBounty.Severity.tiers();
        int gap = 4, tw = (W - gap * (tiers.size() - 1)) / tiers.size();
        for (int i = 0; i < tiers.size(); i++) {
            BugBounty.Severity s = tiers.get(i);
            int x = i * (tw + gap);
            TextColor col = TextColor.fromHexString(s.color);
            c.box(x, y, tw, 40, KitData.Box.NAVY);
            c.line(x + 6, y + 4, tw - 12, col);
            c.textCenter(x + tw / 2, y + 9, Canvas.fit(s.label, true, tw - 6), col, true);
            String val = num(i < v.rewards().length ? v.rewards()[i] : s.def);
            int vw = Canvas.width(val, true) + 12;
            int vx = x + (tw - vw) / 2;
            c.sprite(vx, y + 21, KitData.Sprite.IB_HUD_GEM);
            c.text(vx + 12, y + 23, val, WHITE, true);
        }
        y += 46;
        // Boni und Regeln in einer Zeile
        List<Canvas.Span> extra = new ArrayList<>();
        if (v.areaBonus() > 0) {
            extra.add(Canvas.Span.bold("+" + num(v.areaBonus()), CYAN));
            extra.add(Canvas.Span.of(" in deiner Aufgabe", LIGHT));
            extra.add(Canvas.Span.of("  ·  ", DIM));
        }
        extra.add(Canvas.Span.bold("+" + v.dup(), TextColor.color(0xACA48E)));
        extra.add(Canvas.Span.of(" Dank für Doppelfunde", LIGHT));
        if (v.cap() > 0) {
            extra.add(Canvas.Span.of("  ·  ", DIM));
            extra.add(Canvas.Span.of("höchstens " + num(v.cap()), GRAY));
        }
        c.text(2, y, extra, W - 4);
        String roles = v.roles().isEmpty() ? "noch keine" : String.join(", ", v.roles().stream().map(BugBounty::areaLabel).toList());
        c.text(2, y + 12, Canvas.fit("Deine Aufgabe: " + roles, false, W - 4), GRAY, false);
        y += 30;
        // Abzeichen für alle Tester
        int bh = 56;
        c.box(0, y, W, bh, KitData.Box.PURPLE);
        c.glow(0, y, W, bh, Canvas.Fx.RING_VIOLET);
        c.text(10, y + 6, Canvas.caps(v.live() ? "Deine Abzeichen" : "Abzeichen für alle Tester"), VIOLET, true);
        c.textRight(W - 10, y + 6, v.live() ? "erhalten" : "gibt es nie wieder", GRAY, false);
        String[][] badges = {{"Beta-Tester", "Titel"}, {"Beta-Kappe", "Hut"}, {"Beta-Funken", "Spur"}};
        int bw = (W - 20 - 2 * 6) / 3;
        for (int i = 0; i < badges.length; i++) {
            int x = 10 + i * (bw + 6);
            c.smallButton(x, y + 20, bw, KitData.Small.TECH);
            c.textCenter(x + bw / 2, y + 24, badges[i][0], CYAN, true);
            c.textCenter(x + bw / 2, y + 40, badges[i][1], GRAY, false);
        }
        y += bh + 2 * GLOW;
        // Preis der Top 3
        c.box(0, y, W, 22, KitData.Box.GOLD);
        c.textCenter(W / 2, y + 7, Canvas.fit("Top 3 der Bug-Jäger: Titel Epic Tester und " + num(money) + " $", true, W - 16), GOLD, true);
        return c;
    }

    // =================================================================================================================

    static String num(long n) {
        return String.format(java.util.Locale.GERMANY, "%,d", n);
    }

    /** Selbsttest: alle Seiten leer und gefüllt (lange Texte, alle Stufen), nach dem Start, Blättern. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        List<BountyStore.Bug> mine = new ArrayList<>();
        String[][] rows = {{"offen", ""}, {"bestaetigt", "deep"}, {"behoben", "schaedlich"}, {"doppelt", "doppelt"}, {"abgelehnt", "abgelehnt"},
                {"bestaetigt", "besonders"}, {"bestaetigt", "gefaehrlich"}};
        String[] cats = {"spiel", "exploit", "glitch", "asset", "anzeige", "absturz", "lag"};
        String[] areas = {"survival", "skyblock", "smp", "", "survival", "lobby", "skyblock"};
        for (int i = 0; i < rows.length; i++) {
            BountyStore.Bug b = new BountyStore.Bug();
            b.id = 1234 - i;
            b.status = rows[i][0];
            b.severity = rows[i][1];
            b.category = cats[i];
            b.area = areas[i];
            BugBounty.Severity s = BugBounty.Severity.of(rows[i][1]);
            b.reward = s == null ? 0 : s.def + (i == 2 ? 300 : 0);
            b.text = "Wenn man im Casino an der Kasse Chips kauft und gleichzeitig das Inventar öffnet, " + "W".repeat(i * 10);
            mine.add(b);
        }
        int[] rw = {100, 300, 550, 1000, 2000};
        java.util.Set<String> none = java.util.Set.of(), two = new java.util.LinkedHashSet<>(List.of("survival", "skyblock"));
        View empty = new View(0, 0, false, "zum offiziellen Start", rw, 10, 300, none, 0, List.of());
        View full = new View(1_234_567, 0, false, "zum Start am 12.12.2026", rw, 10, 300, two, 0, mine);
        View after = new View(0, 99_999, true, "ausgezahlt", rw, 10, 300, two, 50_000, mine.subList(0, 3));
        reg.accept("Bug melden leer", () -> head(empty));
        reg.accept("Bug melden voll", () -> head(full));
        reg.accept("Bug melden nach Start", () -> head(after));
        reg.accept("Meine Bugs leer", () -> mine(empty, 0, null, null));
        reg.accept("Meine Bugs Seite 1", () -> mine(full, 0, null, Canvas.Paging.sample(0).goTo()));
        reg.accept("Meine Bugs Seite 2", () -> mine(full, 1, null, Canvas.Paging.sample(1).goTo()));
        reg.accept("Meine Bugs nach Start", () -> mine(after, 0, null, null));
        List<Row> top = new ArrayList<>();
        for (int i = 0; i < 10; i++) top.add(new Row(i == 0 ? "Ein_sehr_langer_Name" : "Tester" + i, 12_000L - i * 1_100L, 12 - i));
        reg.accept("Bug-Jäger leer", () -> board(empty, List.of(), new Me(0, 0), 150_000, null));
        reg.accept("Bug-Jäger voll", () -> board(full, top, new Me(4, 8_700), 150_000, null));
        reg.accept("Bug-Jäger zwei", () -> board(full, top.subList(0, 2), new Me(2, 10_900), 150_000, null));
        reg.accept("Bug-Belohnungen", () -> rewards(full, 150_000, null));
        reg.accept("Bug-Belohnungen nach Start", () -> rewards(after, 150_000, null));
    }
}
