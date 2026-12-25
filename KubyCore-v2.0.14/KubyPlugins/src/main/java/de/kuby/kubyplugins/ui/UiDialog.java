package de.kuby.kubyplugins.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Zeigt ein Canvas-Menü als Dialog: nur der gezeichnete Körper, keine Knopfleiste (geschlossen wird mit Esc).
 * Klicks lassen den Dialog offen (afterAction NONE); die Aktion öffnet das nächste Menü oder schließt selbst.
 */
public final class UiDialog {

    private UiDialog() {
    }

    // ---------- Klick-Ablauf: Mauszeiger behalten, Klick-Ton ----------
    // Schließt eine Menü-Aktion erst den Dialog und öffnet dann das nächste Menü, schnappt Minecraft dazwischen die
    // Maus ein und setzt sie beim neuen Fenster in die Mitte. Darum wird „schließen“ während eines Menü-Klicks nur
    // vorgemerkt: öffnet die Aktion ein neues Menü (oder eine Truhe), entfällt es, sonst wird am Ende geschlossen.

    private static java.util.UUID clickPlayer;
    private static boolean closeRequested, shown, sounded;
    /** Spieler, deren Menü ganz zu ist: eine Kiste, die danach aufgeht, gehört nicht mehr zum Menü. */
    private static final java.util.Set<java.util.UUID> CLOSED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Zähler je Spieler: steigt bei jedem gezeigten oder geschlossenen Dialog (für Menüs, die sich selbst aktualisieren:
     *  hat sich der Zähler seitdem geändert, ist ein anderes Fenster offen oder der Dialog zu). */
    private static final java.util.Map<java.util.UUID, Long> GENERATION = new java.util.concurrent.ConcurrentHashMap<>();

    public static long generation(Player p) {
        return GENERATION.getOrDefault(p.getUniqueId(), 0L);
    }

    private static void bump(Player p) {
        GENERATION.merge(p.getUniqueId(), 1L, Long::sum);
    }

    public static void forget(java.util.UUID id) {
        HISTORY.remove(id);
        CLOSED.remove(id);
        LAST_CLICK.remove(id);
        GENERATION.remove(id);
        LAST.remove(id);
    }

    /** Vom Klick-Handler: eine Menü-Aktion dieses Spielers beginnt. */
    static void beginClick(Player p) {
        clickPlayer = p.getUniqueId();
        LAST_CLICK.put(p.getUniqueId(), System.currentTimeMillis());
        closeRequested = false;
        shown = false;
        sounded = false;
    }

    /** Vom Klick-Handler: Aktion fertig. Gibt zurück, ob schon ein Ton lief (sonst spielt der Handler den Klick). */
    static boolean endClick(Player p) {
        boolean s = sounded;
        boolean close = closeRequested && !shown;
        clickPlayer = null;
        closeRequested = false;
        shown = false;
        sounded = false;
        if (close && p.isOnline()) {
            // eine Truhe (oder ein anderes Fenster) hat den Dialog schon ersetzt: dann nicht schließen
            org.bukkit.event.inventory.InventoryType top = p.getOpenInventory().getTopInventory().getType();
            if (top == org.bukkit.event.inventory.InventoryType.CRAFTING || top == org.bukkit.event.inventory.InventoryType.CREATIVE) {
                bump(p);
                CLOSED.add(p.getUniqueId());
                p.closeDialog();
            }
        }
        return s;
    }

    private static boolean inClick(Player p) {
        return clickPlayer != null && p != null && clickPlayer.equals(p.getUniqueId());
    }

    /** Dialog schließen (in einer Menü-Aktion erst am Ende und nur, wenn kein neues Menü kommt). */
    public static void close(Player p) {
        if (inClick(p)) {
            closeRequested = true;
            return;
        }
        bump(p);
        CLOSED.add(p.getUniqueId());
        p.closeDialog();
    }

    /** Dialog zeigen (merkt sich in einer Menü-Aktion, dass ein neues Menü kommt). */
    public static void open(Player p, Dialog dialog) { open(p, dialog, null); }

    private static void open(Player p, Dialog dialog, Intro intro) {
        Canvas src = CANVAS.get(dialog);
        if (src != null && bedrockShow(p, src, null)) return;
        if (inClick(p)) shown = true;
        CLOSED.remove(p.getUniqueId());
        bump(p);
        // aus einem Knopf unter einem Eingabefenster (vielleicht ESC): erst abwarten, ob Shift gedrückt ist
        long gen = generation(p);
        if (!EscKey.defer(p, () -> {
            if (generation(p) == gen) present(p, dialog, src, intro);
        })) present(p, dialog, src, intro);
    }

    private record Intro(int[] ticks, int end, java.util.function.IntFunction<Canvas> frame,
                         Runnable seen, java.util.function.BooleanSupplier valid, java.util.function.IntConsumer cue) {}

    /** One shot. The final dialog owns the regular click session and navigation. */
    public static void showRank(Player p, Canvas finalView, int[] ticks, int end,
            java.util.function.IntFunction<Canvas> render, Runnable seen, java.util.function.BooleanSupplier valid,
            java.util.function.IntConsumer cue) {
        if (bedrockShow(p, finalView, null)) return;
        Dialog d = dialog(p, finalView, 288);
        // cue: Töne je Schritt (Tick), -1 = der Aufstieg wird ohne Animation gezeigt
        open(p, d, new Intro(ticks.clone(), end, render, seen, valid, cue == null ? t -> { } : cue));
    }

    private static void playRank(Player p, Dialog fin, Intro intro) {
        var plugin = de.kuby.kubyplugins.KubyPlugins.get();
        Integer lines = LINES.get(fin);
        if (intro.frame() == null || lines == null || plugin == null
                || !plugin.getConfig().getBoolean("ui.open-animation", true)
                || (plugin.playerSettings() != null && !plugin.playerSettings().get(p.getUniqueId(), "menu.anim"))
                || !org.bukkit.Bukkit.getMinecraftVersion().equals("1.21.11") || !p.hasResourcePack()
                || p.getProtocolVersion() != org.bukkit.Bukkit.getUnsafe().getProtocolVersion()) {
            p.showDialog(fin);
            intro.cue().accept(-1);
            if (intro.valid().getAsBoolean()) intro.seen().run();
            return;
        }
        long gen = generation(p);
        ActionButton back = BACK.get(fin);
        // nur für Bilder im Test-Client (/kubytest rang … x<Faktor>): jeder Schritt steht entsprechend länger
        Integer slow = SLOW.remove(p.getUniqueId());
        int factor = slow == null ? 1 : Math.max(1, Math.min(60, slow));
        class Sequence implements Runnable {
            int index;
            boolean current() {
                return p.isOnline() && generation(p) == gen && !CLOSED.contains(p.getUniqueId());
            }
            void finish() {
                if (!current()) return;
                p.showDialog(fin);
                if (factor > 1) plugin.getLogger().info("[Rang-Test] Ende");
                if (intro.valid().getAsBoolean()) intro.seen().run();
            }
            public void run() {
                if (!current()) return;
                if (index >= intro.ticks().length) { finish(); return; }
                int t = intro.ticks()[index++];
                try {
                    Canvas c = intro.frame().apply(t);
                    Component body = pad(c.build(null), lines, c.width());
                    Dialog d = Dialog.create(b -> b.empty().base(base(c, body)).type(DialogType.serverLinks(back, 1, 100)));
                    p.showDialog(d);
                    intro.cue().accept(t);
                    if (factor > 1) plugin.getLogger().info("[Rang-Test] Tick " + t);   // Takt für die Bilder im Test-Client
                    int next = index < intro.ticks().length ? intro.ticks()[index] : intro.end();
                    plugin.getServer().getScheduler().runTaskLater(plugin, this, (long) Math.max(1, next - t) * factor);
                } catch (RuntimeException problem) {
                    plugin.getLogger().warning("Rank animation stopped: " + problem.getMessage());
                    finish();
                }
            }
        }
        new Sequence().run();
    }

    private static void present(Player p, Dialog dialog, Canvas src, Intro intro) {
        boolean fresh = src != null && menuSound(p, src);
        if (src != null && src.hasBack() && !BACK.containsKey(dialog)) EscKey.watch(p, ownBack(src));
        Double still = STILL.remove(p.getUniqueId());
        if (still != null && src != null) {
            Integer lines = LINES.get(dialog);
            p.showDialog(frame(src, still, lines == null ? 0 : lines, BACK.get(dialog)));
            return;
        }
        if (intro != null) { playRank(p, dialog, intro); return; }
        if (fresh && animate(p, src, dialog)) return;
        p.showDialog(dialog);
    }

    /** Nur für Bilder im Test-Client (/kubytest menu <Spieler> <t>): nächstes Menü als stehendes Zwischenbild t zeigen. */
    private static final java.util.Map<java.util.UUID, Double> STILL = new java.util.concurrent.ConcurrentHashMap<>();

    public static void showStillFrame(Player p, double t) {
        STILL.put(p.getUniqueId(), t);
    }

    // ---------- Öffnen-Animation ----------
    // Geht ein anderes Menü auf (wie beim Klang: anderer Titel oder nach einer Pause neu geöffnet), baut es sich kurz
    // auf: erst die Kästen, dann eine Welle über Knöpfe, Icons und Text (Canvas#revealFrame). Nach 4 Bildern (je Bild
    // ui.open-animation-ticks, Standard 2) steht das fertige Menü mit den gültigen Klicks. Blättern, Live-Aktualisierungen,
    // Bedrock und Fenster mit Eingabefeldern bleiben ohne. Aus: config ui.open-animation, Einstellung „Menü-Animation“.

    /** Fortschritt der Zwischenbilder. */
    private static final double[] REVEAL = {0.0, 0.3, 0.55, 0.8};
    /** Zeilen des fertigen Körpers je Dialog: die Zwischenbilder bekommen dieselbe Höhe (sonst springt das Fenster). */
    private static final java.util.Map<Dialog, Integer> LINES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static boolean animate(Player p, Canvas src, Dialog fin) {
        de.kuby.kubyplugins.KubyPlugins plugin = de.kuby.kubyplugins.KubyPlugins.get();
        Integer lines = LINES.get(fin);
        if (plugin == null || lines == null || !plugin.getConfig().getBoolean("ui.open-animation", true)) return false;
        if (plugin.playerSettings() != null && !plugin.playerSettings().get(p.getUniqueId(), "menu.anim")) return false;
        ActionButton back = BACK.get(fin);
        List<Dialog> frames = new java.util.ArrayList<>();
        try {
            for (double t : REVEAL) frames.add(frame(src, t, lines, back));
        } catch (RuntimeException e) {
            return false;                     // im Zweifel ohne Animation
        }
        // Ticks je Bild: 1 Tick (50 ms) ist im Spiel kaum zu sehen, der Client baut ein so großes Fenster nicht in jedem
        // Bild neu auf und überspringt dann Zwischenbilder. Standard 2 (das Menü steht nach 0,4 s).
        Integer slow = SLOW.remove(p.getUniqueId());
        int step = Math.max(1, Math.min(10, slow != null ? slow : plugin.getConfig().getInt("ui.open-animation-ticks", 2)));
        long gen = generation(p);
        p.showDialog(frames.get(0));
        for (int i = 1; i <= frames.size(); i++) {
            Dialog d = i < frames.size() ? frames.get(i) : fin;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                // inzwischen ein anderes Menü oder geschlossen: nichts mehr zeigen
                if (p.isOnline() && generation(p) == gen) p.showDialog(d);
            }, (long) i * step);
        }
        return true;
    }

    /** Nur für Videos im Test-Client (/kubytest menu <Spieler> x<Ticks>): nächste Animation in Zeitlupe. */
    private static final java.util.Map<java.util.UUID, Integer> SLOW = new java.util.concurrent.ConcurrentHashMap<>();

    public static void slowNextAnimation(Player p, int ticks) {
        SLOW.put(p.getUniqueId(), ticks);
    }

    /** Ein Zwischenbild als Dialog (ohne Klicks), so hoch wie das fertige Menü. */
    private static Dialog frame(Canvas src, double t, int lines, ActionButton back) {
        Canvas c = src.revealFrame(t);
        Component body = pad(c.build(null), lines, c.width());
        return Dialog.create(b -> b.empty().base(base(c, body)).type(DialogType.serverLinks(back, 1, 100)));
    }

    private static Component pad(Component body, int want, int width) {
        int lines = countLines(body);
        if (lines >= want) return body;
        TextComponent.Builder b = Component.text().append(body);
        for (int i = lines; i < want; i++) b.append(Component.newline()).append(Ui.space(width));
        return b.build();
    }

    private static DialogBase base(Canvas canvas, Component body) {
        return DialogBase.builder(canvas.heading())
                .canCloseWithEscape(true)
                // Paper verlangt: ein Dialog, der nach Klicks offen bleibt (NONE), darf das Spiel nicht pausieren
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(body, Math.min(1024, canvas.width() + 64))))
                .build();
    }

    /** Selbsttest: Zwischenbilder bauen; Fehlerbeschreibung oder null. Sie müssen genau so hoch sein wie das Menü. */
    public static String checkAnimation(Canvas canvas, int minHeight) {
        int want = Math.max(countLines(canvas.build(null)), padLines(minHeight, escBack(canvas)));
        for (double t : REVEAL) {
            Component body = pad(canvas.revealFrame(t).build(null), want, canvas.width());
            int n = countLines(body);
            if (n != want) return "Zwischenbild " + t + " hat " + n + " statt " + want + " Zeilen";
        }
        return null;
    }

    // ---------- Bedrock: Canvas-Menüs als native Formulare (de.kuby.kubyplugins.bedrock) ----------

    /** Canvas hinter einem gebauten Dialog (für open(): Bedrock-Spieler bekommen das Formular statt des Dialogs). */
    private static final java.util.Map<Dialog, Canvas> CANVAS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Bedrock-Spieler: Formular senden. true = erledigt (kein Java-Dialog). */
    private static boolean bedrockShow(Player p, Canvas canvas, java.util.function.Consumer<Player> onClose) {
        if (p == null || !de.kuby.kubyplugins.bedrock.Bedrock.forms(p)) return false;
        boolean click = inClick(p);
        if (!de.kuby.kubyplugins.bedrock.Bedrock.show(p, canvas, onClose, click)) return false;
        menuSound(p, canvas);
        if (click) shown = true;
        bump(p);
        return true;
    }

    /**
     * Bedrock-Spieler, Dialog mit Eingabefeldern: derselbe Dialog mit lesbarem Text statt der Java-Grafik (Geyser macht
     * daraus ein Bedrock-Formular mit denselben Feldern und Knöpfen); klickbare Stellen des Canvas werden zusätzliche Knöpfe.
     */
    private static Dialog bedrockInputs(Player p, Canvas canvas, List<DialogInput> inputs, List<ActionButton> buttons) {
        de.kuby.kubyplugins.bedrock.FormModel.Model m = de.kuby.kubyplugins.bedrock.FormModel.of(canvas);
        net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer leg =
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection();
        List<ActionButton> all = new java.util.ArrayList<>(buttons);
        net.kyori.adventure.text.event.ClickCallback.Options opts = net.kyori.adventure.text.event.ClickCallback.Options.builder()
                .uses(1).lifetime(java.time.Duration.ofMinutes(10)).build();
        for (de.kuby.kubyplugins.bedrock.FormModel.Button b : m.buttons()) {
            if (b.action() == null) continue;
            java.util.function.Consumer<Player> act = b.action();
            all.add(ActionButton.create(leg.deserialize(b.text().replace("\n", " ")), null, 200,
                    io.papermc.paper.registry.data.dialog.action.DialogAction.customClick((response, audience) -> {
                        if (audience instanceof Player pl) UiClicks.runAction(pl, act);
                    }, opts)));
        }
        DialogBase base = DialogBase.builder(Component.text(m.title()))
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(m.content().isEmpty() ? List.of() : List.of(DialogBody.plainMessage(leg.deserialize(m.content()), 300)))
                .inputs(inputs)
                .build();
        if (all.size() == 1) return Dialog.create(b -> b.empty().base(base).type(DialogType.notice(all.get(0))));
        return Dialog.create(b -> b.empty().base(base).type(DialogType.multiAction(all, null, 1)));
    }

    /**
     * Wie show, onExit erfährt, dass der Spieler das Menü mit ESC oder dem Knopf unten verlassen hat (für Menüs, die sich
     * selbst aktualisieren).
     */
    public static void showWithExit(Player player, Canvas canvas, int minHeight, java.util.function.Consumer<Player> onExit) {
        if (bedrockShow(player, canvas, onExit)) return;
        open(player, dialog(player, canvas, minHeight, onExit));
    }

    // ---------- Klang je Menü (MenuSounds) ----------

    /** Zuletzt gezeigtes Menü je Spieler: Titel und Zeitpunkt. */
    private record Shown(String title, long at) {}

    private static final java.util.Map<java.util.UUID, Shown> LAST = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean silent;

    /** Menü ohne Öffnungs-Klang zeigen (Live-Aktualisierung wie die Börse alle 10 s). */
    public static void silently(Runnable r) {
        boolean old = silent;
        silent = true;
        try {
            r.run();
        } finally {
            silent = old;
        }
    }

    /**
     * Klang seiner Familie, wenn ein anderes Menü aufgeht (anderer Titel) oder dasselbe nach einer Pause neu geöffnet
     * wird (Befehl, Menü-Item). Blättern im selben Menü und schnelle Animationen (Roulette, Rennen) bleiben still.
     */
    private static boolean menuSound(Player p, Canvas canvas) {
        if (p == null) return false;
        String title = canvas.heading() == null ? "" : net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                .plainText().serialize(canvas.heading());
        long now = System.currentTimeMillis();
        Shown last = LAST.put(p.getUniqueId(), new Shown(title, now));
        if (silent) return false;
        boolean other = last == null || !last.title().equals(title);
        boolean again = !inClick(p) && (last == null || now - last.at() > 4000);
        if (other || again) de.kuby.kubyplugins.util.MenuSounds.open(p, title);
        return other || again;
    }

    /** Von Sfx: in dieser Menü-Aktion lief schon ein Ton. */
    public static void soundPlayed(Player p) {
        if (inClick(p)) sounded = true;
    }

    /**
     * @param minHeight Mindesthöhe in Pixeln: Menüs einer Familie bekommen dieselbe Höhe, dann steht der Kopf beim
     *                  Blättern immer an derselben Stelle (Minecraft zentriert den Körper senkrecht).
     */
    public static void show(Player player, Canvas canvas, int minHeight) {
        if (bedrockShow(player, canvas, null)) return;
        open(player, dialog(player, canvas, minHeight));
    }

    /** Baut den Dialog (ohne ihn zu zeigen); viewer null = ohne Klicks (Selbsttest). */
    public static Dialog dialog(Player player, Canvas canvas, int minHeight) {
        return dialog(player, canvas, minHeight, null);
    }

    private static Dialog dialog(Player player, Canvas canvas, int minHeight, java.util.function.Consumer<Player> onExit) {
        ActionButton back = player == null ? null : backButton(player, canvas, minHeight, onExit);
        Component body = pad(canvas.build(player), padLines(minHeight, back != null || player == null && escBack(canvas)), canvas.width());
        DialogBase base = base(canvas, body);
        Dialog d = Dialog.create(b -> b.empty().base(base).type(DialogType.serverLinks(back, 1, 100)));
        CANVAS.put(d, canvas);
        LINES.put(d, countLines(body));
        if (back != null) BACK.put(d, back);
        return d;
    }

    // ---------- Zurück-Knopf (v2.07: „Jedes Menü benötigt einen Zurück-Knopf“) ----------
    // Fenster ohne eigenen Zurück-Knopf (Canvas#hasBack) bekommen unten einen: er führt zum vorherigen Menü (Verlauf je
    // Spieler, Blättern im selben Menü zählt nicht als neuer Schritt). Ohne vorheriges Menü und im Hauptmenü schließt er.
    // Wichtig: ESC löst im Client dieselbe Aktion aus wie dieser Knopf (Shift + ESC schließt ganz, siehe EscKey). Darum fängt der Verlauf neu an, wenn ein Menü von
    // außen aufgeht (NPC, Befehl, Item, nicht aus einem Menü-Klick): sonst führte ESC z. B. bei DJ Mia ins zuletzt
    // benutzte, ganz andere Menü.

    /** Zeit des letzten Menü-Klicks je Spieler (Menüs, die nach einem Klick etwas später aufgehen, zählen noch dazu). */
    private static final java.util.Map<java.util.UUID, Long> LAST_CLICK = new java.util.concurrent.ConcurrentHashMap<>();

    /** Eine Seite im Verlauf: Dialog (canvas, mit reopen neu gebaut) oder Truhen-Menü (nur reopen); beides null = nicht wieder zu öffnen. */
    private record Hist(String title, Canvas canvas, int minHeight, java.util.function.Consumer<Player> reopen) {}

    private static final java.util.Map<java.util.UUID, java.util.Deque<Hist>> HISTORY = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Dialog, ActionButton> BACK = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final String MAIN_TITLE = "Hauptmenü", MAIN_TITLE_EN = "Main menu";

    private static String title(Canvas c) {
        return c.heading() == null ? "" : net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(c.heading());
    }

    /** Merkt sich das Menü im Verlauf und baut den Knopf unten, den auch ESC auslöst. */
    private static ActionButton backButton(Player p, Canvas canvas, int minHeight, java.util.function.Consumer<Player> onExit) {
        String title = title(canvas);
        push(p, new Hist(title, canvas, minHeight, canvas.onReturn()), fromMenu(p));
        java.util.function.Consumer<Player> step;
        boolean previous = true;
        if (canvas.hasBack()) {
            // Fenster mit eigenem Zurück-Knopf (Luca 19.12.2026: „mit ESC zurück gehen“): ESC löst im Client nur den Knopf
            // unten aus, darum dort derselbe Klick wie oben
            if (!escBack(canvas)) return null;       // ohne Knopf merkt es EscKey.watch
            step = ownBack(canvas);
        } else {
            previous = hasPrevious(p, title);
            step = q -> goBack(q, title);
        }
        return ActionButton.create(backLabel(p, previous), null, 100,
                io.papermc.paper.registry.data.dialog.action.DialogAction.customClick((response, audience) -> {
                    if (!(audience instanceof Player pl)) return;
                    if (onExit != null) onExit.accept(pl);
                    EscKey.back(pl, step);
                }, net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).lifetime(java.time.Duration.ofMinutes(30)).build()));
    }

    /** Der eigene Zurück-Knopf des Fensters als Aktion; die Seite selbst verlässt den Verlauf. */
    private static java.util.function.Consumer<Player> ownBack(Canvas canvas) {
        java.util.function.Consumer<Player> click = canvas.backClick();
        String title = title(canvas);
        return click == null ? q -> goBack(q, title) : q -> {
            drop(q, title);
            click.accept(q);
        };
    }

    /** Unten ein Zurück-Knopf? Nur Fenster mit eigenem Zurück-Knopf, die dann scrollen müssten, bekommen keinen. */
    public static boolean escBack(Canvas canvas) {
        return !canvas.hasBack() || countLines(canvas.build(null)) * 9 <= room(true);
    }

    private static Component backLabel(Player p, boolean previous) {
        boolean en = de.kuby.kubyplugins.util.I18n.english(p);
        return Component.text(previous ? "‹ " + (en ? "Back" : "Zurück") : en ? "Close" : "Schließen",
                net.kyori.adventure.text.format.TextColor.color(0xE8E0C8));
    }

    /** Kommt das nächste Fenster aus einem Menü (Klick gerade eben)? */
    private static boolean fromMenu(Player p) {
        Long lastClick = LAST_CLICK.get(p.getUniqueId());
        return inClick(p) || lastClick != null && System.currentTimeMillis() - lastClick < 3000;
    }

    /** Klick in einem Truhen-Menü: ein Menü, das danach aufgeht, gehört dazu. */
    public static void touch(Player p) {
        LAST_CLICK.put(p.getUniqueId(), System.currentTimeMillis());
    }

    /** Merkt sich die Seite im Verlauf (gleicher Titel ersetzt den letzten Eintrag). */
    private static void push(Player p, Hist page, boolean fromMenu) {
        String title = page.title();
        java.util.Deque<Hist> d = HISTORY.computeIfAbsent(p.getUniqueId(), k -> new java.util.ArrayDeque<>());
        synchronized (d) {
            Hist top = d.peekFirst();
            // von außen geöffnet (kein Menü-Klick): neuer Verlauf; dasselbe Menü, das sich selbst aktualisiert, bleibt
            if (!fromMenu && (CLOSED.contains(p.getUniqueId()) || top == null || !top.title().equals(title))) d.clear();
            top = d.peekFirst();
            if (top != null && top.title().equals(title)) d.pollFirst();
            // war das Menü schon weiter unten im Verlauf (zurück über eigene Knöpfe), dort abschneiden: kein Kreis
            java.util.Iterator<Hist> it = d.iterator();
            int depth = 0, cut = -1;
            while (it.hasNext()) {
                if (it.next().title().equals(title)) cut = depth;
                depth++;
            }
            for (int i = 0; cut >= 0 && i <= cut; i++) d.pollFirst();
            if (MAIN_TITLE.equals(title) || MAIN_TITLE_EN.equals(title)) d.clear();      // vom Hauptmenü geht es nicht weiter zurück
            d.addFirst(page);
            while (d.size() > 10) d.pollLast();
        }
    }

    /** Ein Truhen-Menü geht auf; reopen öffnet es wieder (null = im Verlauf überspringen). */
    static void containerOpened(Player p, String key, java.util.function.Consumer<Player> reopen) {
        // Vorher ein Menü ganz geschlossen: neuer Verlauf. Steht oben aber schon eine Truhe, begann der neue Verlauf mit
        // ihr, ein Klick darin gehört dazu (sonst führte ESC nach „Menü zu, dann Truhe per Befehl“ nie zurück)
        java.util.Deque<Hist> d = HISTORY.get(p.getUniqueId());
        boolean chest = false;
        if (d != null) synchronized (d) {
            chest = !d.isEmpty() && d.peekFirst().canvas() == null;
        }
        push(p, new Hist(key, null, 0, reopen), fromMenu(p) && (chest || !CLOSED.contains(p.getUniqueId())));
    }

    /** Nimmt die Seite mit diesem Titel oben aus dem Verlauf, dazu alles, was sich nicht wieder öffnen lässt. */
    private static Hist drop(Player p, String fromTitle) {
        java.util.Deque<Hist> d = HISTORY.get(p.getUniqueId());
        if (d == null) return null;
        synchronized (d) {
            if (!d.isEmpty() && d.peekFirst().title().equals(fromTitle)) d.pollFirst();
            while (!d.isEmpty() && d.peekFirst().canvas() == null && d.peekFirst().reopen() == null) d.pollFirst();
            return d.peekFirst();
        }
    }

    /** Gibt es vor der Seite mit diesem Titel eine andere? */
    static boolean hasPrevious(Player p, String fromTitle) {
        java.util.Deque<Hist> d = HISTORY.get(p.getUniqueId());
        if (d == null) return false;
        synchronized (d) {
            boolean first = true;
            for (Hist h : d) {
                if (!(first && h.title().equals(fromTitle)) && (h.canvas() != null || h.reopen() != null)) return true;
                first = false;
            }
        }
        return false;
    }

    /** Shift + ESC: alles zu, der Verlauf beginnt neu. */
    static void shut(Player p) {
        HISTORY.remove(p.getUniqueId());
        LAST_CLICK.remove(p.getUniqueId());
        bump(p);
        p.closeDialog();
    }

    /** Ein Menü zurück (vom Menü mit diesem Titel aus; ein Titel, der nicht oben steht, führt zum obersten). */
    public static void goBack(Player p, String fromTitle) {
        de.kuby.kubyplugins.util.Sfx.play(de.kuby.kubyplugins.KubyPlugins.get(), p, de.kuby.kubyplugins.util.Sfx.Kind.CLICK);
        Hist prev = drop(p, fromTitle);
        if (prev == null) close(p);
        else if (prev.reopen() != null) prev.reopen().accept(p);
        else show(p, prev.canvas(), prev.minHeight());
    }

    public static void show(Player player, Canvas canvas) {
        show(player, canvas, 0);
    }

    /**
     * Canvas-Körper, darunter Eingabefelder und ein Minecraft-Knopf (im Pack golden), z. B. „Anfrage senden“ unter dem
     * Feld „Spielername“. Der Körper wird nicht aufgefüllt, damit die Felder direkt darunter stehen.
     */
    public static Dialog dialog(Player player, Canvas canvas, List<DialogInput> inputs, ActionButton button) {
        if (player != null && de.kuby.kubyplugins.bedrock.Bedrock.forms(player)) return bedrockInputs(player, canvas, inputs, List.of(button));
        // Der Knopf allein wäre auch die ESC-Taste (ESC schickte die Anfrage ab): darum daneben „Zurück“
        return grid(player, canvas, inputs, List.of(button), 1);
    }

    /**
     * Canvas-Körper, darunter Eingabefelder und mehrere Minecraft-Knöpfe nebeneinander (columns je Zeile, 2 px Abstand),
     * z. B. „Abschicken“ und „Zurück“ unter „Neues Ticket“.
     */
    public static Dialog dialog(Player player, Canvas canvas, List<DialogInput> inputs, List<ActionButton> buttons, int columns) {
        if (player != null && de.kuby.kubyplugins.bedrock.Bedrock.forms(player)) return bedrockInputs(player, canvas, inputs, buttons);
        return grid(player, canvas, inputs, buttons, columns);
    }

    /** Beschriftung eines Knopfs, der zurück führt oder abbricht (davor höchstens Pfeile oder Grafik). */
    private static final java.util.regex.Pattern BACK_LABEL = java.util.regex.Pattern.compile(
            "^\\W*(zurück|back|abbrechen|cancel|später weiter|schließen|close)\\b.*",
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE | java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);

    /**
     * Fenster mit Eingabefeldern: ESC löst im Client den Abbrechen-Knopf aus (Bestätigung) oder den Knopf ganz unten. Darum
     * steht der Zurück-Knopf immer dort: ein anderer Knopf und Zurück nebeneinander, sonst die übrigen darüber.
     */
    private static Dialog grid(Player player, Canvas canvas, List<DialogInput> inputs, List<ActionButton> buttons, int columns) {
        DialogBase base = DialogBase.builder(canvas.heading())
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(canvas.build(player), Math.min(1024, canvas.width() + 64))))
                .inputs(inputs)
                .build();
        // von außen geöffnet (Befehl): nicht in ein altes Menü zurück
        if (player != null && !fromMenu(player) && CLOSED.contains(player.getUniqueId())) HISTORY.remove(player.getUniqueId());
        List<ActionButton> rest = new java.util.ArrayList<>(buttons);
        ActionButton back = null;
        for (ActionButton b : buttons) {
            if (back == null && BACK_LABEL.matcher(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(b.label())).matches()) back = b;
        }
        if (back != null && buttons.size() > 1) rest.remove(back);
        else back = player == null ? buttons.get(buttons.size() - 1) : previousButton(player, canvas);
        ActionButton exit = back;
        if (rest.size() == 1) return Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(rest.get(0), exit)));
        return Dialog.create(b -> b.empty().base(base).type(DialogType.multiAction(rest, exit, Math.min(columns, rest.size()))));
    }

    /** Zurück-Knopf für Fenster, die nicht im Verlauf stehen: der eigene Zurück-Klick oder das zuletzt gezeigte Menü. */
    private static ActionButton previousButton(Player p, Canvas canvas) {
        java.util.function.Consumer<Player> click = canvas == null ? null : canvas.backClick();
        String title = canvas == null ? "" : title(canvas);
        return ActionButton.create(backLabel(p, click != null || hasPrevious(p, title)), null, 100,
                io.papermc.paper.registry.data.dialog.action.DialogAction.customClick((response, audience) -> {
                    if (audience instanceof Player pl) EscKey.back(pl, click != null ? click : q -> goBack(q, title));
                }, net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).lifetime(java.time.Duration.ofMinutes(30)).build()));
    }

    /** Für Text-Fenster ohne Grafik-Pack (Hilfe, Regeln): Knopf unten und ESC führen zum vorherigen Menü oder schließen. */
    public static ActionButton exitButton(Player p) {
        return previousButton(p, null);
    }

    /**
     * Beschriftung für einen Minecraft-Knopf: Grafik aus dem Kit (eine Kachel, bis 16 px hoch) vor dem Text, senkrecht
     * zur Schrift mittig.
     */
    public static Component label(KitData.Sprite icon, String text, net.kyori.adventure.text.format.TextColor color) {
        int shift = -Math.max(0, (icon.height - 7) / 2);
        return Component.text()
                .append(Component.text(String.valueOf(icon.chars.charAt(0)))
                        .font(net.kyori.adventure.key.Key.key("kuby", "k/i" + shift))
                        .shadowColor(net.kyori.adventure.text.format.ShadowColor.none()))
                .append(Component.text(" " + de.kuby.kubyplugins.util.I18n.ctx(text), color)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, true))
                .build();
    }

    /**
     * Beschriftung mit farbiger Fläche dahinter wie „Abschicken“ (lila) und „Zurück“ (grau) unter „Neues Ticket“: die
     * Fläche (eine Kachelreihe aus dem Kit, bis 16 px hoch) liegt hinter Grafik und Text, beides mittig darauf, der Text
     * fett und ohne Schatten. Der Knopf muss plate.width + 4 breit sein: dann füllt die Fläche ihn bis auf den Rand, und
     * Minecraft lässt die Beschriftung nicht laufen. icon darf null sein.
     */
    public static Component plate(KitData.Sprite plate, KitData.Sprite icon, String text,
                                  net.kyori.adventure.text.format.TextColor color) {
        TextComponent.Builder b = Component.text();
        int x = 0;
        for (int i = 0; i < plate.cols; i++) {
            int adv = plate.advances.charAt(i) - '0';
            b.append(tile(plate.chars.charAt(i), plate.height));
            x += adv;
            if (i + 1 < plate.cols) {
                b.append(Ui.space(32 - adv));
                x += 32 - adv;
            }
        }
        String t = (icon == null ? "" : " ") + de.kuby.kubyplugins.util.I18n.ctx(text);
        int content = (icon == null ? 0 : icon.width + 1) + Canvas.width(t, true);
        int left = (plate.width - content + 1) / 2;
        b.append(Ui.space(left - x));
        if (icon != null) b.append(tile(icon.chars.charAt(0), icon.height));
        b.append(Component.text(t, color).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, true)
                .shadowColor(net.kyori.adventure.text.format.ShadowColor.none()));
        b.append(Ui.space(plate.width - left - content));
        return b.build();
    }

    /** Eine Kachel aus dem Kit, senkrecht mittig zur Schrift (wie die Grafik in label). */
    private static Component tile(char c, int height) {
        return Component.text(String.valueOf(c))
                .font(net.kyori.adventure.key.Key.key("kuby", "k/i" + -Math.max(0, (height - 7) / 2)))
                .shadowColor(net.kyori.adventure.text.format.ShadowColor.none());
    }

    /** Höhe des Körpers in Pixeln (9 je Zeile), ohne Auffüllen. */
    /**
     * Sichtbare Höhe des Körpers in Pixeln (1080p, GUI-Größe 3: 360 px Bildschirm). Kopf mit Titel 33 px, Fuß 5 px ohne
     * Knopf, 33 px mit Zurück- oder Schließen-Knopf.
     */
    public static int room(boolean footer) {
        return footer ? 290 : 318;
    }

    /**
     * Zeilen, auf die der Körper aufgefüllt wird: minHeight, aber nie mehr, als ins Fenster passt. Vorher füllten
     * Familien mit 330 oder 357 px den Körper über den Rand, dann scrollte jedes dieser Menüs, auch wenn der Inhalt passte.
     */
    static int padLines(int minHeight, boolean footer) {
        return Math.min((minHeight + 8) / 9, room(footer) / 9);
    }

    /** Wie hoch wird der Körper mit dieser Mindesthöhe (Selbsttest)? */
    public static int bodyHeight(Canvas canvas, int minHeight) {
        return Math.max(countLines(canvas.build(null)), padLines(minHeight, escBack(canvas))) * 9;
    }

    public static int bodyHeight(Canvas canvas) {
        return countLines(canvas.build(null)) * 9;
    }

    private static int countLines(Component c) {
        int n = 1;
        if (c instanceof TextComponent t) {
            for (int i = 0; i < t.content().length(); i++) if (t.content().charAt(i) == '\n') n++;
        }
        for (Component child : c.children()) n += countLines(child) - 1;
        return n;
    }
}
