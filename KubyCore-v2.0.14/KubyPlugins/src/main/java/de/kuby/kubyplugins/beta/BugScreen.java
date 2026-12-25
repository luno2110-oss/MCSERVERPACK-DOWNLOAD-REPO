package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.BugUi;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.JewelUi.*;

/**
 * /bug als Fenster mit vier Reitern in der UI 2.0 (Archiv „Kuby-Bugmenue“, Entwurf ChatGPT Astra 25.12.2026), 360 × 288:
 * <ul>
 *   <li><b>Melden</b>: Art und Bereich (eigene Auswahlseiten), Beschreibung (eigenes Eingabefenster, Dialoge haben Textfelder nur
 *       unter dem Bild), Absenden. Der Entwurf bleibt je Spieler, bis er abgeschickt oder das Menü geschlossen wird.</li>
 *   <li><b>Meine Bugs</b>: 5 Meldungen je Seite mit Status und Juwelen, ein Klick zeigt die ganze Meldung</li>
 *   <li><b>Bug-Jäger</b>: Podest für die Top 3, Plätze 4 bis 10, eigener Platz</li>
 *   <li><b>Belohnungen</b>: {@link RewardPanel}</li>
 * </ul>
 * Bilder und Bewegungen: {@link de.kuby.kubyplugins.ui.BugArt} (tools/build_ui2_bug.py).
 */
public final class BugScreen {

    static final int PER_PAGE = 5, MAX_TEXT = 1000;
    private static final int LINES = 7, INK = 0xc6d3e6, HINT = 0x8fa2bf;
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();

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

    /** Entwurf der Meldung. error: Hinweis unter dem Feld, busy: wird gerade gespeichert. */
    public record Draft(BugBounty.Category cat, String area, String text, String error, boolean busy) {
        Draft with(String error, boolean busy) {
            return new Draft(cat, area, text, error, busy);
        }
    }

    /** Klicks des Formulars. */
    public record Form(Consumer<Player> back, Consumer<Player> cat, Consumer<Player> area, Consumer<Player> edit, Consumer<Player> send) {}

    private final KubyPlugins plugin;
    private final BugBounty bounty;
    private final Map<UUID, Draft> drafts = new ConcurrentHashMap<>();

    public BugScreen(KubyPlugins plugin, BugBounty bounty) {
        this.plugin = plugin;
        this.bounty = bounty;
    }

    /** Spieler ist weg: der Entwurf auch. */
    void forget(UUID id) {
        drafts.remove(id);
    }

    // =================================================================================================================
    // Öffnen
    // =================================================================================================================

    private Draft draft(Player p) {
        return drafts.computeIfAbsent(p.getUniqueId(), id -> {
            String here = plugin.modes() == null ? "" : BugBounty.areaOf(String.valueOf(plugin.modes().modeOf(id)));
            return new Draft(BugBounty.Category.SPIEL, here.isEmpty() ? BugBounty.AREAS.get(0) : here, "", null, false);
        });
    }

    private View view(Player p) {
        java.time.LocalDateTime at = bounty.scheduled();
        String start = bounty.live() ? "ausgezahlt" : at == null ? "zum offiziellen Start"
                : "zum Start am " + at.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        return new View(bounty.pending(p.getUniqueId()), bounty.paid(p.getUniqueId()), bounty.live(), start,
                BugBounty.Severity.tiers().stream().mapToInt(bounty::reward).toArray(), bounty.reward(BugBounty.Severity.DOPPELT),
                bounty.areaBonus(), bounty.roles(p.getUniqueId()), bounty.maxPerPlayer(), bounty.bugsOf(p.getUniqueId()));
    }

    /** Klick auf einen Reiter: öffnet diese Seite. */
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

    /** Ganz zu: der Entwurf wird nicht mehr gebraucht. */
    private void close(Player p) {
        forget(p.getUniqueId());
        UiDialog.close(p);
    }

    private void show(Player p, java.util.function.Supplier<Canvas> page, Consumer<Player> again) {
        UiDialog.show(p, I18n.as(p, () -> {
            Canvas c = page.get();
            c.onReturn(again);
            return c;
        }), 288);
    }

    /** Das Formular mit dem Entwurf des Spielers. */
    public void open(Player p) {
        Draft d = draft(p);
        View v = view(p);
        Form f = d.busy() ? null : new Form(q -> {
            forget(q.getUniqueId());
            UiDialog.goBack(q, "Bug melden");
        }, q -> choose(q, true), q -> choose(q, false), this::ask, this::send);
        show(p, () -> report(v, d, f, d.busy() ? null : nav(), this::close, Canvas.motions(p)), this::open);
    }

    private void choose(Player p, boolean cat) {
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        View v = view(p);
        Draft d = draft(p);
        show(p, () -> choose(v, d, cat, key -> q -> {
            Sfx.play(plugin, q, Sfx.Kind.CLICK);
            Draft o = draft(q);
            if (!o.busy()) drafts.put(q.getUniqueId(), new Draft(cat ? BugBounty.Category.of(key) : o.cat(), cat ? o.area() : key, o.text(), null, false));
            open(q);
        }, q -> {
            Sfx.play(plugin, q, Sfx.Kind.CLICK);
            open(q);
        }, nav(), this::close), this::open);
    }

    /** Dialogfenster können Text nur in einem eigenen Eingabefenster abfragen. */
    private void ask(Player p) {
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        boolean en = I18n.english(p);
        DialogBase base = DialogBase.builder(Msg.parse(en ? "<#FFDD69><b>What happened?" : "<#FFDD69><b>Was ist passiert?"))
                .canCloseWithEscape(true)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .inputs(List.of(DialogInput.text("text", Msg.parse(en ? "<gray>What did you do and what did you expect?"
                                : "<gray>Was hast du gemacht und was hast du erwartet?")).width(320).maxLength(MAX_TEXT)
                        .initial(draft(p).text()).multiline(TextDialogInput.MultilineOptions.create(null, 130)).build()))
                .build();
        ActionButton yes = ActionButton.create(Msg.parse(en ? "<green><b>Apply</b>" : "<green><b>Übernehmen</b>"), null, 130,
                DialogAction.customClick((response, audience) -> {
                    if (!(audience instanceof Player q)) return;
                    String text = response.getText("text");
                    Draft o = draft(q);
                    if (text != null && !o.busy())
                        drafts.put(q.getUniqueId(), new Draft(o.cat(), o.area(), text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text, null, false));
                    open(q);
                }, ONCE));
        ActionButton no = ActionButton.create(Msg.parse(en ? "<gray>Cancel" : "<gray>Abbrechen"), null, 110, DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player q) open(q);
        }, ONCE));
        UiDialog.open(p, Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(yes, no))));
    }

    private void send(Player p) {
        UUID id = p.getUniqueId();
        Draft d = draft(p);
        if (d.busy()) return;
        Draft busy = d.with(null, true);
        drafts.put(id, busy);
        long[] shown = {0};
        String err = bounty.report(p, d.cat(), d.area(), d.text(), saved -> {
            boolean here = p.isOnline() && UiDialog.generation(p) == shown[0];
            if (saved == null) {
                drafts.replace(id, busy, d.with("Speichern fehlgeschlagen. Dein Entwurf bleibt erhalten.", false));
                if (!p.isOnline()) return;
                Sfx.play(plugin, p, Sfx.Kind.ERROR);
                Msg.send(p, BugBounty.PREFIX + "<red>Speichern ging gerade nicht. Bitte gleich nochmal versuchen.");
                if (here) UiDialog.silently(() -> open(p));
                return;
            }
            drafts.remove(id, busy);
            if (!p.isOnline()) return;
            Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
            Msg.send(p, BugBounty.PREFIX + "<green>Bug #" + saved.id + " gespeichert. Danke! <gray>Das Team bewertet ihn, unter „Meine Bugs“ siehst du dann deine Juwelen.");
            if (saved.diag.contains("ähnlich wie #")) {
                Msg.send(p, BugBounty.PREFIX + "<gray>Hinweis: ein ähnlicher Bug wurde schon gemeldet. Ist es derselbe, gibt es nur den kleinen Dank für Doppelfunde.");
            }
            if (here) saved(p, saved.id);
        });
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            drafts.put(id, d.with(err, false));
        }
        open(p);
        shown[0] = UiDialog.generation(p);
    }

    public void openMine(Player p, int page) {
        View v = view(p);
        show(p, () -> minePage(v, page, null, -1, Canvas.motions(p)), q -> openMine(q, page));
    }

    /** Liste nach dem Speichern: die neue Meldung oben funkelt einmal. */
    private void saved(Player p, int id) {
        View v = view(p);
        String note = I18n.as(p, () -> I18n.ctx("Bug #" + id + " gespeichert"));
        boolean motions = Canvas.motions(p);
        Canvas fin = I18n.as(p, () -> {
            Canvas c = minePage(v, 0, note, -1, motions);
            c.onReturn(q -> openMine(q, 0));
            return c;
        });
        if (!motions) UiDialog.show(p, fin, 288);
        else UiDialog.showRank(p, fin, IntStream.range(0, SPARKS).map(i -> i * 2).toArray(), 2 * SPARKS,
                t -> I18n.as(p, () -> minePage(v, 0, note, t, true)), () -> { }, () -> true, null);
    }

    private Canvas minePage(View v, int page, String note, int spark, boolean motions) {
        return mine(v, page, note, spark, nav(), n -> q -> {
            Sfx.play(plugin, q, Sfx.Kind.CLICK);
            openMine(q, n);
        }, b -> q -> {
            Sfx.play(plugin, q, Sfx.Kind.CLICK);
            openBug(q, b, 0, page);
        }, this::close, motions);
    }

    /** Eine eigene Meldung, immer frisch aus der eigenen Liste. */
    private void openBug(Player p, int id, int part, int from) {
        View v = view(p);
        BountyStore.Bug b = v.mine().stream().filter(x -> x.id == id).findFirst().orElse(null);
        if (b == null) {
            openMine(p, from);
            return;
        }
        show(p, () -> detail(v, b, part, nav(), n -> q -> {
            Sfx.play(plugin, q, Sfx.Kind.CLICK);
            openBug(q, id, n, from);
        }, q -> {
            Sfx.play(plugin, q, Sfx.Kind.CLICK);
            openMine(q, from);
        }, this::close), q -> openBug(q, id, part, from));
    }

    public void openBoard(Player p) {
        List<Row> rows = new ArrayList<>();
        int place = 0;
        long mine = 0;
        UUID id = p.getUniqueId();
        List<Map.Entry<UUID, long[]>> all = bounty.top(Integer.MAX_VALUE);
        for (int i = 0; i < all.size(); i++) {
            Map.Entry<UUID, long[]> e = all.get(i);
            long[] t = e.getValue();
            if (i < 10) rows.add(new Row(bounty.nameOf(e.getKey()), t[0] + t[1], t[2]));
            if (e.getKey().equals(id)) {
                place = i + 1;
                mine = t[0] + t[1];
            }
        }
        View v = view(p);
        Me me = new Me(place, mine);
        show(p, () -> board(v, rows, me, money(), nav(), this::close, Canvas.motions(p)), this::openBoard);
    }

    private long money() {
        return plugin.getConfig().getLong("beta.epic-tester-geld", 150_000L);
    }

    public void openRewards(Player p) {
        View v = view(p);
        show(p, () -> RewardPanel.render(v, money(), nav(), this::close, Canvas.motions(p)), this::openRewards);
    }

    // =================================================================================================================
    // Seiten
    // =================================================================================================================

    static BugUi page(View v, String heading, String title, String sub, int ink, Tab tab, Function<Tab, Consumer<Player>> nav,
                              Consumer<Player> close) {
        BugUi u = new BugUi(heading);
        List<String> tabs = new ArrayList<>();
        for (Tab t : Tab.values()) {
            String s = I18n.ctx(t.label);
            tabs.add(Canvas.lit(t == Tab.MEINE && !v.mine().isEmpty() ? s + " (" + v.mine().size() + ")" : s));
        }
        u.head(title, sub, ink, v.jewels(), I18n.ctx(v.live() ? "Ausgezahlte Juwelen" : "Deine Juwelen") + ": " + num(v.jewels()), tabs, tab.ordinal(),
                nav == null ? null : i -> nav.apply(Tab.values()[i]), close);
        return u;
    }

    /** Kurzer Name der Bug-Art; eigene Arten vom Team stehen so da, wie sie heißen. */
    static String category(String key) {
        BugBounty.Category c = BugBounty.Category.find(key);
        if (c == null) return key == null || key.isBlank() ? I18n.ctx("Sonstiges") : BugUi.plain(key);
        return I18n.ctx(switch (c) {
            case SPIEL -> "Spielmechanik";
            case GLITCH -> "Glitch";
            case EXPLOIT -> "Exploit";
            case ASSET -> "Grafik oder Ton";
            case ANZEIGE -> "Text oder Anzeige";
            case ABSTURZ -> "Absturz oder Kick";
            case LAG -> "Lag oder Ruckeln";
            case SONSTIGES -> "Sonstiges";
        });
    }

    private static String about(BugBounty.Category c) {
        return switch (c) {
            case SPIEL -> "Eine Spielfunktion ist kaputt.";
            case GLITCH -> "Du steckst z. B. in einer Wand.";
            case EXPLOIT -> "Ein Fehler bringt unfaire Vorteile.";
            case ASSET -> "Ein Bild oder ein Ton fehlt.";
            case ANZEIGE -> "Ein Text oder ein Wert ist falsch.";
            case ABSTURZ -> "Absturz, Kick oder Fehlermeldung.";
            case LAG -> "Das Spiel reagiert verzögert.";
            case SONSTIGES -> "Keine andere Art trifft zu.";
        };
    }

    /** Seite „Melden“ (öffentlich für den Selbsttest). f null: ohne Klicks. */
    public static Canvas report(View v, Draft d, Form f, Function<Tab, Consumer<Player>> nav, Consumer<Player> close, boolean motions) {
        BugUi u = page(v, "Bug melden", "Bug melden", v.live() ? "Danke fürs Testen!" : "Auszahlung " + v.startText(), SOFT, Tab.MELDEN, nav, close);
        u.plate(motions ? "melden" : "melden_still", false);
        if (motions) {
            u.scene("nacht", 0, 8);
            u.scene("lupe", 0, 8);
        }
        if (v.areaBonus() > 0 && v.roles().contains(d.area())) {
            u.text(Canvas.lit(I18n.ctx("Deine Aufgabe") + " · " + BugBounty.areaLabel(d.area())), 180, 94, 174, FEATURE, CREAM);
            String s = "+" + num(v.areaBonus()) + " " + I18n.ctx("je bestätigtem Bug");
            u.art("juwel", 180 - Math.min(125, STRONG.width(s)) / 2 - 2 - 5, 107, Canvas.Z_ICON);
            u.text(Canvas.lit(s), 186, 112, 125, STRONG, AQUA);
        } else {
            u.text("Bug gefunden?", 180, 94, 140, FEATURE, CREAM);
            u.text("So hilfst du beim Testen", 180, 112, 140, STRONG, WHITE);
        }
        select(u, 10, d.cat().key, "Bug-Art", category(d.cat().key), f == null ? null : f.cat());
        select(u, 182, d.area(), "Bereich", BugBounty.areaLabel(d.area()), f == null ? null : f.area());
        u.left("Was ist passiert?", 17, 191, 164, STRONG, CREAM);
        int n = d.text().length();
        u.right(Canvas.lit(num(n) + " / " + num(MAX_TEXT)), 342, 191, 99, COMPACT, n >= MAX_TEXT ? GOLD : SOFT);
        String text = BugUi.plain(d.text());
        if (text.isEmpty()) u.left("Was hast du gemacht und was hast du erwartet?", 20, 206, 315, REGULAR, HINT);
        List<String> lines = BugUi.wrap(text, 316, REGULAR);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            String s = lines.get(i);
            if (i == 2 && lines.size() > 3) s = BugUi.shorten(s + " …", 316, REGULAR);
            u.left(Canvas.lit(s), 20, 206 + 10.2 * i, 320, REGULAR, WHITE);
        }
        if (f != null) u.hit(16, 199, 328, 36, text.isEmpty() ? "Beschreibung schreiben" : Canvas.lit(d.text()), f.edit());
        if (d.error() != null) u.text(d.error(), 180, 246.5, 330, COMPACT, RED);
        else {
            String s = "Ort, Modus, TPS und Ping werden automatisch erfasst.";
            int w = Math.min(314, COMPACT.width(de.kuby.kubyplugins.ui.Ui2.tr(s)));
            u.art("info", 180 - w / 2 - 7 - 5, 241, Canvas.Z_ICON);
            u.left(s, 180 - w / 2 + 1, 246.5, 314, COMPACT, SOFT);
        }
        u.text("Zurück", 80, 266.5, 88, STRONG, WHITE);
        if (d.busy()) {
            u.art("taste_warten", 136, 252, Canvas.Z_BUTTON);
            u.text("Wird gespeichert …", 253, 266.5, 170, STRONG, SOFT);
        } else u.text("Bug melden", 253, 266.5, 170, STRONG, CREAM);
        if (f != null) {
            u.hit(10, 255, 124, 23, "Zurück", f.back());
            u.hit(139, 255, 211, 23, "Bug melden", f.send());
            u.canvas().markBack(f.back());
        }
        return u.canvas();
    }

    private static void select(BugUi u, int x, String icon, String top, String value, Consumer<Player> click) {
        u.art("icon_" + icon, x + 2, 146, Canvas.Z_ICON);
        u.left(top, x + 34, 155, 117, COMPACT, SOFT);
        u.left(Canvas.lit(value), x + 34, 167, 116, STRONG, CREAM);
        if (click != null) u.hit(x, 145, 168, 32, I18n.ctx(top) + " " + I18n.ctx("ändern"), click);
    }

    /** Auswahl der Bug-Art (cat) oder des Bereichs. */
    public static Canvas choose(View v, Draft d, boolean cat, Function<String, Consumer<Player>> pick, Consumer<Player> back,
                                Function<Tab, Consumer<Player>> nav, Consumer<Player> close) {
        BugUi u = page(v, "Bug melden", "Bug melden", v.live() ? "Danke fürs Testen!" : "Auszahlung " + v.startText(), SOFT, Tab.MELDEN, nav, close);
        u.plate(cat ? "wahl_art" : "wahl_bereich", false);
        u.text(cat ? "Welche Art von Bug?" : "Wo ist der Bug aufgetreten?", 180, 85, 300, FEATURE, CREAM);
        List<String> keys = cat ? java.util.Arrays.stream(BugBounty.Category.values()).map(c -> c.key).toList() : BugBounty.AREAS;
        for (int i = 0; i < ORDER[cat ? 0 : 1].length; i++) {
            String key = ORDER[cat ? 0 : 1][i];
            if (!keys.contains(key)) continue;
            int x = 10 + i % 2 * 172, y = 100 + i / 2 * (cat ? 37 : 73);
            boolean on = key.equals(cat ? d.cat().key : d.area());
            if (on) u.art("gold_" + key, x - 3, y - 3, Canvas.Z_BUTTON);
            if (cat) {
                u.left(Canvas.lit(category(key)), x + 33, y + 11, 129, STRONG, on ? CREAM : WHITE);
                u.left(about(BugBounty.Category.of(key)), x + 33, y + 23, 131, SMALL, on ? CREAM : SOFT);
            } else u.left(Canvas.lit(BugBounty.areaLabel(key)), x + 69, y + 34, 94, FEATURE, on ? CREAM : WHITE);
            if (pick != null) u.hit(x, y, 168, cat ? 33 : 68, Canvas.lit(cat ? category(key) : BugBounty.areaLabel(key)), pick.apply(key));
        }
        u.text("Zurück", 188, 266.5, 118, STRONG, WHITE);
        if (back != null) {
            u.hit(101, 255, 158, 23, "Zurück", back);
            u.canvas().markBack(back);
        }
        return u.canvas();
    }

    /** Reihenfolge auf den Auswahlseiten (wie die Platten gezeichnet sind). */
    private static final String[][] ORDER = {{"spiel", "glitch", "exploit", "asset", "anzeige", "absturz", "lag", "sonstiges"},
            {"smp", "survival", "skyblock", "lobby"}};

    /** Aussehen einer Meldung: Text, Farbe, Bild. */
    record Look(String label, int ink, String art) {}

    static Look look(BountyStore.Bug b) {
        return switch (b.status) {
            case "offen" -> new Look("Wird geprüft", GOLD, "offen");
            case "behoben" -> new Look("Behoben", GREEN, "behoben");
            case "doppelt" -> new Look("Doppelt", 0xeac29e, "doppelt");
            case "abgelehnt" -> new Look("Kein Bug", 0xff8088, "abgelehnt");
            default -> {
                BugBounty.Severity s = BugBounty.Severity.of(b.severity);
                yield s == null || !s.real() ? new Look("Bestätigt", AQUA, "normal") : new Look(s.label, switch (s) {
                    case SCHAEDLICH -> 0xffdb63;
                    case GEFAEHRLICH -> 0xff9859;
                    case DEEP -> 0xff5d7b;
                    case BESONDERS -> 0xeda6ff;
                    default -> 0x8bdcff;
                }, s.key);
            }
        };
    }

    private static void reward(BugUi u, BountyStore.Bug b, int x, double y, int max) {
        if (b.reward > 0) u.reward(b.reward, x, y);
        else u.right("offen".equals(b.status) ? "Prämie offen" : "Keine Juwelen", x, y, max, COMPACT, SOFT);
    }

    /** Bilder des Funkelns nach dem Speichern (jedes zweite von 19). */
    private static final int SPARKS = 10;

    /** Seite „Meine Bugs“ (öffentlich für den Selbsttest). note: Zeile unter dem Titel, spark: Schritt des Funkelns oder -1. */
    public static Canvas mine(View v, int at, String note, int spark, Function<Tab, Consumer<Player>> nav, IntFunction<Consumer<Player>> goTo,
                              IntFunction<Consumer<Player>> open, Consumer<Player> close, boolean motions) {
        int n = v.mine().size(), pages = Math.max(1, Canvas.pages(n, PER_PAGE)), page = Math.max(0, Math.min(at, pages - 1));
        long done = v.mine().stream().filter(b -> !"offen".equals(b.status)).count();
        String sub = n == 0 ? "Noch keine Meldungen" : num(n) + (n == 1 ? " Meldung" : " Meldungen") + " · " + num(done) + " bewertet";
        BugUi u = page(v, "Meine Bugs", "Meine Bugs", note == null ? sub : Canvas.lit(note), note == null ? SOFT : GREEN, Tab.MEINE, nav, close);
        if (n == 0) {
            u.plate(motions ? "leer" : "leer_still", false);
            if (motions) u.scene("nacht", 25, 8);
            u.text("Noch keine Meldungen", 180, 198, 312, FEATURE, CREAM);
            u.text("Hier siehst du den Status deiner Bugs und deine Juwelen.", 180, 219, 314, REGULAR, SOFT);
            u.text("Ersten Bug melden", 188, 260.5, 176, STRONG, CREAM);
            if (nav != null) u.hit(72, 246, 216, 29, "Bug melden", nav.apply(Tab.MELDEN));
            return u.canvas();
        }
        u.plate("meine", false);
        List<BountyStore.Bug> list = Canvas.slice(v.mine(), page, PER_PAGE);
        boolean sand = motions;
        for (int i = 0; i < list.size(); i++) {
            BountyStore.Bug b = list.get(i);
            Look l = look(b);
            int y = 71 + 35 * i;
            u.art("zeile_" + l.art(), 7, y - 3, Canvas.Z_BOX);
            String no = "#" + b.id;
            int nw = Math.min(43, STRONG.width(no));
            u.left(Canvas.lit(no), 48, y + 10, 43, STRONG, GOLD);
            String title = category(b.category), area = b.area == null || b.area.isEmpty() ? "" : BugBounty.areaLabel(b.area);
            int w = u.left(Canvas.lit(title), 53 + nw, y + 10, 128 - nw / 2, STRONG, WHITE);
            if (!area.isEmpty()) u.left(Canvas.lit("· " + area), 58 + nw + w, y + 10, 189 - nw - w, COMPACT, SOFT);
            u.left(Canvas.lit(BugUi.shorten(BugUi.plain(b.text), 196, REGULAR)), 48, y + 22, 197, REGULAR, INK);
            u.right(l.label(), 330, y + 10, 75, STRONG, l.ink());
            reward(u, b, 330, y + 22, 75);
            if (open != null) u.hit(10, y, 340, 32, Canvas.lit(title + " · " + I18n.ctx(l.label())), open.apply(b.id));
            if (sand && l.art().equals("offen")) {
                BugUi.scene(u.canvas(), "sand", 35 * i, Integer.MAX_VALUE);
                sand = false;
            }
        }
        if (spark >= 0) u.art("saved_" + spark, 9, 71, Canvas.Z_FX);
        if (pages > 1) u.pager(11, 253, 158, page, pages, goTo);
        else u.left("Seite 1 / 1", 18, 263, 135, REGULAR, SOFT);
        u.text("Bug melden", 274, 263, 128, STRONG, CREAM);
        if (nav != null) u.hit(182, 251, 168, 24, "Bug melden", nav.apply(Tab.MELDEN));
        return u.canvas();
    }

    private static String verdict(BountyStore.Bug b) {
        return switch (b.status) {
            case "offen" -> "Das Team prüft deine Meldung.";
            case "doppelt" -> "Diesen Bug hat bereits jemand gemeldet.";
            case "abgelehnt" -> "Das Team hat keinen Bug festgestellt.";
            case "behoben" -> "Dieser Fehler wurde behoben.";
            default -> "Das Team hat den Bug bestätigt.";
        };
    }

    /** Aufgabenbonus in der Prämie (0 = keiner oder nicht eindeutig). */
    private static int bonus(View v, BountyStore.Bug b) {
        BugBounty.Severity s = BugBounty.Severity.of(b.severity);
        int i = s == null ? -1 : BugBounty.Severity.tiers().indexOf(s);
        return i >= 0 && i < v.rewards().length && v.areaBonus() > 0 && b.reward - v.rewards()[i] == v.areaBonus() ? v.areaBonus() : 0;
    }

    /** Eine Meldung ganz (öffentlich für den Selbsttest). Notizen des Teams stehen hier nie. */
    public static Canvas detail(View v, BountyStore.Bug b, int at, Function<Tab, Consumer<Player>> nav, IntFunction<Consumer<Player>> turn,
                                Consumer<Player> back, Consumer<Player> close) {
        long done = v.mine().stream().filter(x -> !"offen".equals(x.status)).count();
        int n = v.mine().size();
        BugUi u = page(v, "Bug #" + b.id, "Meine Bugs", num(n) + (n == 1 ? " Meldung" : " Meldungen") + " · " + num(done) + " bewertet", SOFT, Tab.MEINE, nav, close);
        Look l = look(b);
        u.plate("detail", false);
        u.art("kopf_" + l.art(), 12, 73, Canvas.Z_BOX);
        u.left(Canvas.lit("Bug #" + b.id), 61, 87, 160, FEATURE, CREAM);
        String area = b.area == null || b.area.isEmpty() ? "" : " · " + BugBounty.areaLabel(b.area);
        u.left(Canvas.lit(category(b.category) + area), 61, 103, 175, REGULAR, SOFT);
        u.right(l.label(), 339, 87, 99, STRONG, l.ink());
        reward(u, b, 339, 103, 95);
        List<String> lines = BugUi.wrap(BugUi.plain(b.text), 312, REGULAR);
        int pages = Math.max(1, Canvas.pages(lines.size(), LINES)), part = Math.max(0, Math.min(at, pages - 1));
        u.left("Deine Beschreibung", 21, 136, 188, STRONG, CREAM);
        if (pages > 1) u.right(Canvas.lit(part + 1 + " / " + pages), 339, 136, 62, COMPACT, SOFT);
        List<String> shown = Canvas.slice(lines, part, LINES);
        for (int i = 0; i < shown.size(); i++) u.left(Canvas.lit(shown.get(i)), 21, 154 + 10.7 * i, 314, REGULAR, WHITE);
        if (close != null) u.hit(14, 148, 332, 82, Canvas.lit(b.text), null);
        int extra = bonus(v, b);
        u.text(extra > 0 ? "Enthält " + num(extra) + " Juwelen Aufgabenbonus" : verdict(b), 180, 244, 326, COMPACT, extra > 0 ? AQUA : SOFT);
        u.text("Meine Bugs", 99, 266, 122, STRONG, WHITE);
        if (back != null) {
            u.hit(10, 255, 162, 22, "Zurück", back);
            u.canvas().markBack(back);
        }
        if (pages > 1) u.pager(182, 256, 167, part, pages, turn);
        else {
            u.art("taste_lohn", 179, 252, Canvas.Z_BUTTON);
            u.text("Belohnungen", 274, 266, 128, STRONG, WHITE);
            if (nav != null) u.hit(182, 255, 168, 22, "Belohnungen", nav.apply(Tab.BELOHNUNG));
        }
        return u.canvas();
    }

    /** Seite „Bug-Jäger“ (öffentlich für den Selbsttest): Podest, Plätze 4 bis 10, eigener Platz. */
    public static Canvas board(View v, List<Row> rows, Me me, long money, Function<Tab, Consumer<Player>> nav, Consumer<Player> close, boolean motions) {
        BugUi u = page(v, "Bug-Jäger", "Bug-Jäger", "Top 3 · Epic Tester und " + num(money) + " $", SOFT, Tab.JAEGER, nav, close);
        u.plate(motions ? "jaeger" : "jaeger_still", false);
        if (motions) u.scene("jaeger", 0, 15);
        for (int i = 0; i < 3; i++) {
            int x = i == 0 ? 180 : i == 1 ? 96 : 264;
            Row r = i < rows.size() ? rows.get(i) : null;
            u.text(r == null ? "Noch frei" : Canvas.lit(r.name()), x, i == 0 ? 177 : 181, 52, STRONG, r == null ? SOFT : WHITE);
            if (r != null) u.text(Canvas.lit(num(r.jewels())), x, i == 0 ? 189 : 191, 51, SMALL, GOLD);
        }
        for (int i = 3; i < 10; i++) {
            Row r = i < rows.size() ? rows.get(i) : null;
            place(u, i - 3, "#" + (i + 1), r == null ? null : Canvas.lit(r.name()), r == null ? 0 : r.jewels(), i + 1 == me.place());
        }
        if (me.place() > 0) place(u, 7, "#" + num(me.place()), "Du", me.jewels(), true);
        else u.text("Du: noch kein Platz", 266.5, 271.5, 155, STRONG, CREAM);
        return u.canvas();
    }

    private static void place(BugUi u, int i, String no, String name, long jewels, boolean own) {
        int x = i < 4 ? 9 : 182;
        double y = 225 + i % 4 * 15.5;
        u.left(Canvas.lit(no), x + 6, y, 25, STRONG, i == 7 ? GOLD : SOFT);
        if (name == null) {
            u.left(Canvas.lit("–"), x + 33, y, 73, STRONG, SOFT);
            return;
        }
        u.left(name, x + 33, y, 76, STRONG, own ? GOLD : WHITE);
        u.right(Canvas.lit(num(jewels)), x + 162, y, 49, COMPACT, i == 7 ? CREAM : AQUA);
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
            b.text = i == 1 ? ("Beim Teleport zum „Home“ lande ich im Boden; das passiert nur auf Stufen (5 × getestet) 😀 " + "LangerTestname".repeat(5) + " ").repeat(8).strip()
                    : "Wenn man im Casino an der Kasse Chips kauft und gleichzeitig das Inventar öffnet, " + "W".repeat(i * 10);
            mine.add(b);
        }
        int[] rw = {100, 300, 550, 1000, 2000};
        java.util.Set<String> none = java.util.Set.of(), two = new java.util.LinkedHashSet<>(List.of("survival", "skyblock"));
        View empty = new View(0, 0, false, "zum offiziellen Start", rw, 10, 300, none, 0, List.of());
        View full = new View(1_234_567, 0, false, "zum Start am 12.12.2026", rw, 10, 300, two, 0, mine);
        View after = new View(0, 99_999, true, "ausgezahlt", rw, 10, 300, two, 50_000, mine.subList(0, 3));
        Consumer<Player> no = p -> { };
        Function<Tab, Consumer<Player>> nav = t -> no;
        Form f = new Form(no, no, no, no, no);
        BugBounty.Category spiel = BugBounty.Category.SPIEL;
        Draft first = new Draft(spiel, "smp", "", null, false), text = new Draft(BugBounty.Category.ABSTURZ, "survival", mine.get(1).text, null, false);
        reg.accept("Bug melden leer", () -> report(empty, first, f, nav, no, true));
        reg.accept("Bug melden voll", () -> report(full, text, f, nav, no, true));
        reg.accept("Bug melden Fehler", () -> report(after, text.with("Bitte beschreib den Bug etwas genauer (mindestens 10 Zeichen).", false), f, nav, no, false));
        reg.accept("Bug melden wartet", () -> report(full, text.with(null, true), null, null, no, true));
        reg.accept("Bug-Art wählen", () -> choose(full, first, true, k -> no, no, nav, no));
        reg.accept("Bug-Bereich wählen", () -> choose(full, first, false, k -> no, no, nav, no));
        reg.accept("Meine Bugs leer", () -> mine(empty, 0, null, -1, nav, i -> no, i -> no, no, true));
        reg.accept("Meine Bugs Seite 1", () -> mine(full, 0, null, -1, nav, i -> no, i -> no, no, true));
        reg.accept("Meine Bugs Seite 2", () -> mine(full, 1, null, -1, nav, i -> no, i -> no, no, true));
        reg.accept("Meine Bugs gespeichert", () -> mine(after, 0, "Bug #1.234 gespeichert", 6, nav, i -> no, i -> no, no, true));
        for (int i = 0; i < mine.size(); i++) {
            BountyStore.Bug b = mine.get(i);
            reg.accept("Bug ansehen " + (i + 1), () -> detail(full, b, 1, nav, k -> no, no, no));
        }
        List<Row> top = new ArrayList<>();
        for (int i = 0; i < 10; i++) top.add(new Row(i == 0 ? "Ein_langer_Name1" : "Tester" + i, 12_000L - i * 1_100L, 12 - i));
        reg.accept("Bug-Jäger leer", () -> board(empty, List.of(), new Me(0, 0), 150_000, nav, no, true));
        reg.accept("Bug-Jäger voll", () -> board(full, top, new Me(4, 8_700), 150_000, nav, no, true));
        reg.accept("Bug-Jäger zwei", () -> board(full, top.subList(0, 2), new Me(1_234, 10_900), 150_000, nav, no, false));
        reg.accept("Bug-Belohnungen", () -> RewardPanel.render(full, 150_000, nav, no, true));
        reg.accept("Bug-Belohnungen nach Start", () -> RewardPanel.render(after, 150_000, nav, no, false));
    }
}
