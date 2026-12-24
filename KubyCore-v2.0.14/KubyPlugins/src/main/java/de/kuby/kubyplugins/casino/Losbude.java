package de.kuby.kubyplugins.casino;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.gui.JewelShopScreen;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Canvas.Span;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Losbude wie im Clip ("Lose kaufst du mit Chips · Sofort aufdecken, sofort wissen · Mehrere Sorten, mehrere
 * Preisklassen"): eigenes Fenster (v2.07) mit Bronze-, Silber- und Gold-Los als Karten und dem Gewinnplan, danach das
 * Rubbellos mit neun Feldern zum Aufdecken (einzeln oder alle). Bilder: Präfix lb_ (tools/build_losbude_art.py).
 * Drei gleiche Symbole gewinnen (Kirsche 1x, Zitrone 2x, Glocke 5x, Stern 10x, Sieben 50x des Lospreises).
 * Das Ergebnis steht beim Kauf fest und wird sofort gutgeschrieben; Aufdecken ist nur die Show.
 * Rückfluss etwa 88 %.
 */
public final class Losbude {

    /** Sorten: Name, Farbe, Preis, Item (Bild lb_<model>), Kasten-Stil. */
    public record Kind(String name, String color, long price, String model, String style) {
        TextColor text() {
            return TextColor.fromHexString(color);
        }
    }

    public static final List<Kind> KINDS = List.of(
            new Kind("Bronze-Los", "#E0A060", 100, "los_bronze", "red"),
            new Kind("Silber-Los", "#D8DEE8", 1000, "los_silber", "blue"),
            new Kind("Gold-Los", "#F6D23A", 10000, "los_gold", "gold"));

    static final String[] SYMBOLS = {"cherry", "lemon", "bell", "star", "seven"};
    static final String[] SYMBOL_NAMES = {"Kirsche", "Zitrone", "Glocke", "Stern", "Sieben"};
    static final int[] MULT = {1, 2, 5, 10, 50};
    /** Gewinnwahrscheinlichkeit je Symbol (sonst Niete). */
    private static final double[] CHANCE = {0.18, 0.11, 0.045, 0.016, 0.002};
    private static final SecureRandom RNG = new SecureRandom();

    private Losbude() {
    }

    /** Gewinnendes Symbol (Index) oder -1 für eine Niete. */
    static int draw() {
        double r = RNG.nextDouble();
        for (int i = SYMBOLS.length - 1; i >= 0; i--) {
            if (r < CHANCE[i]) return i;
            r -= CHANCE[i];
        }
        return -1;
    }

    /** Neun Felder passend zum Ergebnis: bei Gewinn genau dreimal das Symbol, sonst kein Symbol öfter als zweimal. */
    static int[] grid(int win) {
        List<Integer> cells = new ArrayList<>(9);
        int[] count = new int[SYMBOLS.length];
        if (win >= 0) {
            for (int i = 0; i < 3; i++) cells.add(win);
            count[win] = 3;
        }
        while (cells.size() < 9) {
            int s = RNG.nextInt(SYMBOLS.length);
            if (s == win || count[s] >= 2) continue;
            count[s]++;
            cells.add(s);
        }
        Collections.shuffle(cells, RNG);
        int[] g = new int[9];
        for (int i = 0; i < 9; i++) g[i] = cells.get(i);
        return g;
    }

    public static void open(KubyPlugins plugin, Player p) {
        String blocked = plugin.casino().checkMode(p);
        if (blocked != null) {
            CasinoText.error(p, blocked);
            return;
        }
        TICKETS.remove(p.getUniqueId());
        show(plugin, p);
    }

    // =================================================================================================================
    // Fenster
    // =================================================================================================================

    static final int W = 390, HEIGHT = 280;
    private static final TextColor SUB = TextColor.color(0x9FA1A7), DESC = TextColor.color(0xD1D2D5),
            WHITE = TextColor.color(0xFFFFFF), GOLD = TextColor.color(0xF2C94C), CHIP = TextColor.color(0xFF8AD0),
            GREEN = TextColor.color(0x5AE878), RED = TextColor.color(0xFF5A5A), BUY = TextColor.color(0x5AE878),
            TIP_CLICK = TextColor.color(0xF2C94C);

    /** Das gerade gekaufte Rubbellos je Spieler (bis zum nächsten Kauf oder bis er zur Losbude zurückgeht). */
    static final class Ticket {
        final Kind kind;
        final int[] grid;
        final int win;
        final long prize;
        final boolean[] open = new boolean[9];
        boolean told;

        Ticket(Kind kind, int[] grid, int win, long prize) {
            this.kind = kind;
            this.grid = grid;
            this.win = win;
            this.prize = prize;
        }

        boolean allOpen() {
            for (boolean b : open) if (!b) return false;
            return true;
        }

        int opened() {
            int n = 0;
            for (boolean b : open) if (b) n++;
            return n;
        }
    }

    private static final Map<UUID, Ticket> TICKETS = new ConcurrentHashMap<>();

    public static void forget(UUID id) {
        TICKETS.remove(id);
    }

    private static void show(KubyPlugins plugin, Player p) {
        long chips = plugin.casino().chips(p.getUniqueId());
        Ticket t = TICKETS.get(p.getUniqueId());
        // der Gewinn ist schon gebucht: bis das Los fertig gerubbelt ist, den Stand ohne ihn zeigen (verriet sonst das Ergebnis)
        if (t != null && !t.told && t.prize > 0) chips = Math.max(0, chips - t.prize);
        UiDialog.show(p, t == null ? home(plugin, chips) : scratch(plugin, t, chips), HEIGHT);
    }

    /** Für Bilder im echten Client (kubytest zeige): Losbude oder ein halb aufgedecktes Gold-Los, ohne Kauf. */
    public static void preview(KubyPlugins plugin, Player p, boolean ticket) {
        TICKETS.remove(p.getUniqueId());
        if (ticket) {
            Ticket t = new Ticket(KINDS.get(2), grid(4), 4, KINDS.get(2).price() * MULT[4]);
            t.open[0] = t.open[4] = t.open[7] = true;
            t.told = true;
            TICKETS.put(p.getUniqueId(), t);
        }
        show(plugin, p);
    }

    /** Selbsttest: beide Fenster ohne Spieler bauen. */
    public static List<Canvas> samples() {
        Ticket t = new Ticket(KINDS.get(2), grid(4), 4, KINDS.get(2).price() * MULT[4]);
        t.open[0] = t.open[4] = t.open[8] = true;
        Ticket done = new Ticket(KINDS.get(0), grid(-1), -1, 0);
        for (int i = 0; i < 9; i++) done.open[i] = true;
        return List.of(home(null, 12_500), scratch(null, t, 12_500), scratch(null, done, 50));
    }

    private static KitData.Sprite art(String name) {
        try {
            return KitData.Sprite.valueOf("LB_" + name.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return KitData.Sprite.JS_GIFT;
        }
    }

    private static void center(Canvas c, int cx, int y, String text, TextColor color, boolean bold) {
        int w = Canvas.width(Canvas.clean(text), bold);
        c.text(cx - (w + 1) / 2, y, text, color, bold);
    }

    private static void center(Canvas c, int cx, int y, List<Span> spans) {
        int w = 0;
        for (Span s : spans) w += Canvas.width(Canvas.clean(s.text()), s.bold());
        c.text(cx - (w + 1) / 2, y, spans);
    }

    private static void sprite(Canvas c, int cx, int cy, KitData.Sprite s) {
        c.sprite(cx - (s.width + 1) / 2, cy - (s.height + 1) / 2, s);
    }

    /** Kopf: Bild, Titel, Untertitel, rechts die Chips. */
    private static void head(Canvas c, KitData.Sprite icon, String title, TextColor color, String line, long chips) {
        c.box(0, 0, W, 46, KitData.Box.CASINO_DARK);
        sprite(c, 24, 23, icon);
        c.text(46, 11, title, color, true);
        c.text(46, 26, Canvas.fit(line, false, 210), SUB, false);
        ChipShop.balance(c, chips);
    }

    private static Component tip(String title, String text, String click) {
        net.kyori.adventure.text.TextComponent.Builder b = Component.text();
        b.append(Component.text(title, WHITE).decorate(TextDecoration.BOLD));
        for (String l : Canvas.wrap(text, 200)) b.append(Component.newline()).append(Component.text(l, DESC));
        if (click != null) b.append(Component.newline()).append(Component.newline()).append(Component.text(click, TIP_CLICK));
        return b.build();
    }

    /** Losbude: drei Los-Karten, darunter der Gewinnplan. plugin null = ohne Klicks (Selbsttest). */
    static Canvas home(KubyPlugins plugin, long chips) {
        Canvas c = new Canvas(W).heading("Losbude", GOLD);
        head(c, art("los_gold"), "LOSBUDE", GOLD, "Sofort aufdecken, sofort wissen", chips);
        int cw = 126, ch = 150, y = 50;
        for (int i = 0; i < KINDS.size(); i++) {
            Kind k = KINDS.get(i);
            int x = i * (cw + 6), cx = x + cw / 2;
            KitData.Box b = JewelShopScreen.box(k.style());
            c.box(x, y, cw, ch, b);
            sprite(c, cx, y + 24, art(k.model()));
            center(c, cx, y + 46, k.name().toUpperCase(java.util.Locale.GERMAN), k.text(), true);
            center(c, cx, y + 60, List.of(Span.of("Preis ", SUB), Span.bold(CasinoText.num(k.price()), CHIP), Span.of(" Chips", SUB)));
            center(c, cx, y + 80, "Hauptgewinn", SUB, false);
            center(c, cx, y + 91, CasinoText.num(k.price() * MULT[MULT.length - 1]) + " Chips", GOLD, true);
            center(c, cx, y + 106, "Chance etwa 1 zu 3", DESC, false);
            boolean can = chips >= k.price();
            int bx = x + 6, by = y + ch - 24, bw = cw - 12;
            c.box(bx, by, bw, 18, can ? KitData.Box.JS_GREEN : KitData.Box.JS_GRAY, 1);
            if (can) center(c, cx, by + 5, "LOS KAUFEN", BUY, true);
            else center(c, cx, by + 5, List.of(Span.of("Dir fehlen ", DESC), Span.of(CasinoText.num(k.price() - chips), CHIP)));
            if (plugin != null && can) c.action(bx, by, bw, 18, pl -> buy(plugin, pl, k),
                    tip(k.name(), "Preis " + CasinoText.num(k.price()) + " Chips. Danach rubbelst du neun Felder frei.", "Klick: kaufen"));
        }
        // Gewinnplan: fünf Symbole mit Vielfachem des Lospreises
        int py = y + ch + 4;
        c.box(0, py, W, 54, KitData.Box.CASINO_DARK);
        c.text(9, py + 6, "GEWINNPLAN", GOLD, true);
        c.textRight(381, py + 6, "3 gleiche Symbole · Vielfaches des Lospreises", SUB, false);
        for (int i = 0; i < SYMBOLS.length; i++) {
            int s = SYMBOLS.length - 1 - i;
            int x = 10 + i * 76;
            c.sprite(x, py + 17, art(SYMBOLS[s]));
            c.text(x + 36, py + 21, MULT[s] + "x", s >= 3 ? GOLD : WHITE, true);
            c.text(x + 36, py + 32, SYMBOL_NAMES[s], SUB, false);
        }
        center(c, W / 2, py + 60, "Das Ergebnis steht beim Kauf fest, der Gewinn kommt sofort auf dein Konto.", SUB, false);
        return c;
    }

    /** Rubbellos: neun Felder links, rechts Stand, Ergebnis und Knöpfe. plugin null = ohne Klicks. */
    static Canvas scratch(KubyPlugins plugin, Ticket t, long chips) {
        Kind k = t.kind;
        Canvas c = new Canvas(W).heading("Losbude", GOLD);
        head(c, art(k.model()), k.name().toUpperCase(java.util.Locale.GERMAN), k.text(), "Rubbel drei gleiche Symbole frei", chips);
        int y = 50, size = 176;
        c.box(0, y, size, size, JewelShopScreen.box(k.style()));
        boolean all = t.allOpen();
        for (int i = 0; i < 9; i++) {
            int cx = 12 + (i % 3) * 52, cy = y + 12 + (i / 3) * 52;
            boolean hit = all && t.grid[i] == t.win;
            c.box(cx, cy, 48, 48, hit ? KitData.Box.JS_GREEN : KitData.Box.CASINO_DARK, 1);
            if (t.open[i]) {
                sprite(c, cx + 24, cy + 24, art(SYMBOLS[t.grid[i]]));
            } else {
                sprite(c, cx + 24, cy + 24, art("cover"));
                int idx = i;
                if (plugin != null) c.action(cx, cy, 48, 48, pl -> reveal(plugin, pl, idx), tip("Feld " + (i + 1), "Rubbel das Feld frei.", "Klick: aufdecken"));
            }
        }
        // rechts: Stand, Ergebnis, Knöpfe
        int rx = size + 6, rw = W - rx;
        c.box(rx, y, rw, size, KitData.Box.CASINO_DARK);
        int mid = rx + rw / 2;
        center(c, mid, y + 10, List.of(Span.of("Aufgedeckt ", SUB), Span.bold(t.opened() + " / 9", WHITE)));
        if (!all) {
            center(c, mid, y + 40, "Drei gleiche gewinnen", DESC, false);
            center(c, mid, y + 52, List.of(Span.of("Hauptgewinn ", SUB), Span.bold(CasinoText.num(k.price() * MULT[MULT.length - 1]), GOLD)));
            c.box(rx + 10, y + 82, rw - 20, 18, KitData.Box.JS_GOLD, 1);
            center(c, mid, y + 87, "ALLES AUFDECKEN", GOLD, true);
            if (plugin != null) c.action(rx + 10, y + 82, rw - 20, 18, pl -> revealAll(plugin, pl), tip("Alles aufdecken", "Alle neun Felder auf einmal.", "Klick: aufdecken"));
        } else if (t.prize > 0) {
            center(c, mid, y + 32, "GEWONNEN!", GREEN, true);
            sprite(c, mid, y + 60, art(SYMBOLS[t.win]));
            center(c, mid, y + 82, "3x " + SYMBOL_NAMES[t.win] + " · " + MULT[t.win] + "-fach", DESC, false);
            center(c, mid, y + 95, "+" + CasinoText.num(t.prize) + " Chips", GOLD, true);
        } else {
            center(c, mid, y + 40, "LEIDER NICHTS", RED, true);
            center(c, mid, y + 56, "Diesmal keine drei gleichen", DESC, false);
            center(c, mid, y + 68, "Nächstes Mal vielleicht!", SUB, false);
        }
        if (all) {
            boolean can = chips >= k.price();
            int by = y + 118;
            c.box(rx + 10, by, rw - 20, 18, can ? KitData.Box.JS_GREEN : KitData.Box.JS_GRAY, 1);
            if (can) center(c, mid, by + 5, List.of(Span.bold("NOCH EIN LOS · ", BUY), Span.bold(CasinoText.num(k.price()), BUY)));
            else center(c, mid, by + 5, List.of(Span.of("Dir fehlen ", DESC), Span.of(CasinoText.num(k.price() - chips), CHIP)));
            if (plugin != null && can) c.action(rx + 10, by, rw - 20, 18, pl -> buy(plugin, pl, k), tip("Noch ein " + k.name(),
                    "Preis " + CasinoText.num(k.price()) + " Chips.", "Klick: kaufen"));
        }
        int by = y + size - 26;
        c.box(rx + 10, by, rw - 20, 18, KitData.Box.JS_GRAY, 1);
        center(c, mid, by + 5, "‹ ZUR LOSBUDE", DESC, true);
        if (plugin != null) c.action(rx + 10, by, rw - 20, 18, pl -> {
            de.kuby.kubyplugins.util.Sfx.play(plugin, pl, de.kuby.kubyplugins.util.Sfx.Kind.CLICK);
            finish(pl, TICKETS.remove(pl.getUniqueId()));
            show(plugin, pl);
        }, "Zurück zur Losbude");
        center(c, W / 2, y + size + 8, "Kirsche 1x · Zitrone 2x · Glocke 5x · Stern 10x · Sieben 50x des Lospreises", SUB, false);
        return c;
    }

    static void buy(KubyPlugins plugin, Player p, Kind k) {
        String closed = plugin.casino().closedMessage(p.getLocation());
        if (closed != null) {
            CasinoText.error(p, closed);
            return;
        }
        Ticket old = TICKETS.remove(p.getUniqueId());
        if (old != null) finish(p, old);
        String err = plugin.casinoPlay().take(p, "losbude", k.price(), de.kuby.kubyplugins.service.CasinoPlay.Cur.CHIPS);
        if (err != null) {
            CasinoText.error(p, err);
            show(plugin, p);
            return;
        }
        int win = draw();
        long prize = win < 0 ? 0 : k.price() * MULT[win];
        de.kuby.kubyplugins.service.CasinoPlay.Outcome o = plugin.casinoPlay().settle(p.getUniqueId(), "losbude", k.price(), prize);
        Ticket t = new Ticket(k, grid(win), win, o.payout());
        TICKETS.put(p.getUniqueId(), t);
        p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.2f);
        show(plugin, p);
        // Ergebnis (Serie, Bonus, Cashback) erst nach dem Aufdecken zeigen, nicht vorher verraten
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> plugin.casinoPlay().feedback(p, o, null), 60L);
        // nie aufgedeckt (Fenster zu): das Ergebnis trotzdem nennen, gutgeschrieben ist es schon
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!t.told && p.isOnline()) finish(p, t);
        }, 20L * 30);
    }

    private static void reveal(KubyPlugins plugin, Player p, int i) {
        Ticket t = TICKETS.get(p.getUniqueId());
        if (t == null || t.open[i]) {
            show(plugin, p);
            return;
        }
        t.open[i] = true;
        p.playSound(p.getLocation(), Sound.ITEM_BRUSH_BRUSHING_GENERIC, 0.9f, 1.3f);
        if (t.allOpen()) finish(p, t);
        show(plugin, p);
    }

    private static void revealAll(KubyPlugins plugin, Player p) {
        Ticket t = TICKETS.get(p.getUniqueId());
        if (t == null) {
            show(plugin, p);
            return;
        }
        for (int i = 0; i < 9; i++) t.open[i] = true;
        p.playSound(p.getLocation(), Sound.ITEM_BRUSH_BRUSHING_SAND, 0.8f, 1.2f);
        finish(p, t);
        show(plugin, p);
    }

    private static void finish(Player p, Ticket t) {
        if (t == null || t.told) return;
        t.told = true;
        if (t.prize > 0) {
            boolean big = t.prize >= t.kind.price() * 10;
            p.playSound(p.getLocation(), big ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
            CasinoText.send(p, "<green>Gewonnen!</green> 3x " + SYMBOL_NAMES[t.win] + " · <#F6E23A>+" + CasinoText.chips(t.prize));
        } else {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.7f);
            CasinoText.send(p, "Leider nichts – diesmal keine drei gleichen.");
        }
    }
}
