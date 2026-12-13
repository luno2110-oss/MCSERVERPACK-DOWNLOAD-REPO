package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.casino.Placeable;
import de.kuby.kubyplugins.casino.TableTier;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Casino-Admin (v2.07, Wunsch des Besitzers: „wie das KAdmin, nur mit Violett-Gold als UI-Textur, mit den Tisch-Kategorien:
 * dort die verschiedenfarbigen Tische holen, individuell einstellen und mit Knöpfen x, y, z verschieben; sehr übersichtlich
 * und mit allen Features“).
 *
 * <p>Reiter: <b>Übersicht</b> (Status, Jackpot, Bank je Spiel, Schnellzugriff), <b>Aufbau</b> (Kacheln je Kategorie:
 * Tische, Automaten, Service), <b>Einstellungen</b> (allgemeine Werte) und <b>Protokoll</b>. Eine Kategorie zeigt die
 * aufgestellten Teile und Knöpfe zum Aufstellen je Farbe; ein Teil lässt sich in Schritten von 0,1 bis 5 Blöcken entlang
 * x, y und z verschieben, drehen, vergrößern, umfärben (Blackjack), zum Admin holen, anfliegen und entfernen. Jede
 * Kategorie hat eigene Einstellungen (−/+/Wert, Schalter). Layout rein (Views + Nav-Schlüssel), damit SELFTEST es prüft.
 */
public final class CasinoAdmin {

    public static final int W = 390, HEIGHT = 330, PER = 8, SET_PER = 8, LOG_PER = 14;

    static final TextColor GOLD = TextColor.color(0xF4D46A), GOLD_SOFT = TextColor.color(0xF2DA90), GRAY = TextColor.color(0xB0A6BE),
            DIM = TextColor.color(0x8A7E98), LIGHT = TextColor.color(0xEDE4F4), GREEN = TextColor.color(0x6BF07A),
            RED = TextColor.color(0xFF5A5A), ON_GOLD = TextColor.color(0x2C1C06), ON_GREEN = TextColor.color(0x06240E),
            BTN_GRAY = TextColor.color(0x8E8A84), VIOLET = TextColor.color(0xC9A2F5), HEAD = TextColor.color(0xC08CF0);

    /** Klick-Ziel je Schlüssel (der Controller löst ihn auf). */
    @FunctionalInterface
    public interface Nav {
        Consumer<Player> go(String key);
    }

    public enum Tab {
        OVERVIEW("Übersicht", "tab:start"), BUILD("Aufbau", "tab:aufbau"), SETTINGS("Einstellungen", "tab:einstellungen"), LOG("Protokoll", "tab:log");

        final String label, key;

        Tab(String label, String key) {
            this.label = label;
            this.key = key;
        }
    }

    // =================================================================================================================
    // Views
    // =================================================================================================================

    public record Overview(boolean open, String jackpot, String draw, int players, List<String[]> counts, List<String[]> bank,
                           String jackpotsPaid) {}

    public record Tile(String section, String key, KitData.Icon icon, String name, String desc) {}

    /** Knopf: style GOLD = Hauptaktion, VIOLET = Nebenaktion; key null = gesperrt. */
    public record Btn(String label, KitData.Small style, TextColor color, String key, String hover) {}

    public record Row(String title, TextColor color, String sub, String key, boolean busy) {}

    public record Cat(KitData.Icon icon, String name, String desc, List<Btn> place, List<Row> rows, int page, int pages, String catKey,
                      String empty) {}

    /** Teil-Seite; turn = Drehschritt in Grad, fine = Größe in feinen Schritten (Feinsteuerung, 13.12.2026). */
    public record PieceView(KitData.Icon icon, String name, String sub, double step, boolean blocks, String size, TableTier tier,
                            boolean fetch, boolean armed, String catKey, String hint, String variant, int turn, boolean fine) {
        public PieceView(KitData.Icon icon, String name, String sub, double step, boolean blocks, String size, TableTier tier,
                         boolean fetch, boolean armed, String catKey, String hint, String variant) {
            this(icon, name, sub, step, blocks, size, tier, fetch, armed, catKey, hint, variant, 15, false);
        }

        public PieceView(KitData.Icon icon, String name, String sub, double step, boolean blocks, String size, TableTier tier,
                         boolean fetch, boolean armed, String catKey, String hint) {
            this(icon, name, sub, step, blocks, size, tier, fetch, armed, catKey, hint, null);
        }
    }

    public record SetRow(String key, String label, String value, boolean bool, boolean on, String hover) {}

    public record SettingsView(KitData.Icon icon, String title, String sub, List<SetRow> rows, int page, int pages, String back, String prefix) {}

    // =================================================================================================================
    // Bausteine
    // =================================================================================================================

    private static Canvas base() {
        return new Canvas(W).heading("Casino-Admin", HEAD);
    }

    private static boolean titleOk(String text) {
        for (char ch : text.toUpperCase(Locale.ROOT).toCharArray()) if (KitData.TITLE_CHARS.indexOf(ch) < 0) return false;
        return true;
    }

    private static int bw(String label) {
        return Canvas.width(label, true) + 14;
    }

    /** Kleiner Knopf; act null = gesperrt (grau). Gibt die Breite zurück. */
    private static int button(Canvas c, int x, int y, int w, String label, KitData.Small style, TextColor color, Consumer<Player> act, String hover) {
        if (w <= 0) w = bw(label);
        if (act == null) {
            c.smallButton(x, y, w, KitData.Small.GOLD_GRAY, label, BTN_GRAY, true);
            if (hover != null) c.action(x, y, w, 16, null, hover);
        } else {
            c.smallButton(x, y, w, style, label, color, true);
            c.action(x, y, w, 16, act, hover == null ? label : hover);
        }
        return w;
    }

    private static int button(Canvas c, int x, int y, int w, Btn b, Nav nav) {
        return button(c, x, y, w, b.label(), b.style(), b.color(), b.key() == null ? null : nav.go(b.key()), b.hover());
    }

    /** Violetter Kopf mit Goldrahmen: Icon, große Titelschrift (sonst fett), Unterzeile, rechts Zurück oder Status. */
    private static void head(Canvas c, KitData.Icon icon, String title, String sub, Nav nav, String back, Boolean open) {
        head(c, icon, title, sub, nav, back, open, false);
    }

    /** pager: rechts unten im Kopf bleibt Platz für die Blätter-Knöpfe (headPager). */
    private static void head(Canvas c, KitData.Icon icon, String title, String sub, Nav nav, String back, Boolean open, boolean pager) {
        c.box(0, 0, W, 51, KitData.Box.CV_HEAD);
        c.icon(10, 10, icon, true);
        int right = 380;
        if (back != null) {
            int w = bw("‹ Zurück");
            right -= w;
            button(c, right, 9, w, "‹ Zurück", KitData.Small.VIOLET, LIGHT, nav.go(back), "Zurück");
        } else if (open != null) {
            String l = open ? "● Offen" : "● Geschlossen";
            int w = bw(l);
            right -= w;
            button(c, right, 9, w, l, open ? KitData.Small.GREEN : KitData.Small.DARK, open ? ON_GREEN : RED, nav.go("toggle"),
                    open ? "Casino schließen (keine neuen Runden, Auszahlen geht weiter)" : "Casino wieder öffnen");
        }
        int room = right - 8 - 47;
        if (titleOk(title) && Canvas.titleWidth(title) <= room) c.title(46, 11, title);
        else c.text(47, 14, Canvas.fit(title, true, room), GOLD, true);
        c.text(47, 33, Canvas.fit(sub, false, pager ? Math.min(room, 380 - 96 - 47) : room), GRAY, false);
    }

    /** Blättern im Kopf (unter Zurück/Status): die Liste darunter passt ohne Scrollen. */
    private static void headPager(Canvas c, int page, int pages, Nav nav, String prefix) {
        if (pages <= 1) return;
        int px = 380 - 84;
        c.textCenter(px + 42, 33, (page + 1) + "/" + pages, GRAY, false);
        button(c, px, 29, 24, "‹", KitData.Small.VIOLET, LIGHT, page > 0 ? nav.go(prefix + (page - 1)) : null, page > 0 ? "Vorherige Seite" : null);
        button(c, 380 - 24, 29, 24, "›", KitData.Small.VIOLET, LIGHT, page + 1 < pages ? nav.go(prefix + (page + 1)) : null,
                page + 1 < pages ? "Nächste Seite" : null);
    }

    /** Reiter über die ganze Breite: aktiver gold, die anderen violett. */
    private static void tabs(Canvas c, Tab active, Nav nav) {
        Tab[] all = Tab.values();
        int gap = 2, text = 0;
        for (Tab t : all) text += Canvas.width(t.label, true);
        int spare = W - gap * (all.length - 1) - text, x = 0;
        for (int i = 0; i < all.length; i++) {
            Tab t = all[i];
            int w = Canvas.width(t.label, true) + spare / all.length + (i < spare % all.length ? 1 : 0);
            boolean on = t == active;
            c.smallButton(x, 55, w, on ? KitData.Small.GOLD_ON : KitData.Small.VIOLET, t.label, on ? ON_GOLD : LIGHT, true);
            if (!on) c.action(x, 55, w, 16, nav.go(t.key), t.label + " öffnen");
            x += w + gap;
        }
    }

    private static void card(Canvas c, int y, int h, String caps) {
        c.box(0, y, W, h, KitData.Box.CV_CARD);
        if (caps != null) c.text(10, y + 8, Canvas.caps(caps), GOLD, true);
    }

    // =================================================================================================================
    // Seiten
    // =================================================================================================================

    public static Canvas overview(Overview v, Nav nav) {
        Canvas c = base();
        head(c, KitData.Icon.ROULETTE_WHEEL, "CASINO-ADMIN", "Tische, Automaten, Einstellungen und Protokoll", nav, null, v.open());
        tabs(c, Tab.OVERVIEW, nav);
        int y = 76;
        card(c, y, 62, "Status");
        c.text(10, y + 21, List.of(Canvas.Span.of("Jackpot ", GRAY), Canvas.Span.bold(v.jackpot(), GOLD),
                Canvas.Span.of(" · Ziehung " + v.draw() + " · " + v.players() + " Teilnehmer", GRAY)), W - 20);
        c.text(10, y + 33, List.of(Canvas.Span.of("Ausgezahlte Jackpots ", GRAY), Canvas.Span.of(v.jackpotsPaid(), LIGHT)), W - 20);
        StringBuilder sb = new StringBuilder();
        for (String[] k : v.counts()) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(k[1]).append(' ').append(k[0]);
        }
        c.text(10, y + 45, Canvas.fit(sb.length() == 0 ? "Noch nichts aufgestellt – Reiter „Aufbau“." : "Aufgestellt: " + sb, false, W - 20),
                sb.length() == 0 ? DIM : LIGHT, false);
        y += 65;
        int rows = Math.max(1, (Math.min(10, v.bank().size()) + 1) / 2);
        int h = 22 + 11 * rows + 4;
        card(c, y, h, "Bank je Spiel");
        c.textRight(380, y + 8, "Runden · Plus der Bank", DIM, false);
        if (v.bank().isEmpty()) c.text(10, y + 22, "Noch keine Runden gespielt.", DIM, false);
        for (int i = 0; i < Math.min(10, v.bank().size()); i++) {
            String[] b = v.bank().get(i);
            int x = i % 2 == 0 ? 10 : 200, ry = y + 22 + 11 * (i / 2);
            c.text(x, ry, Canvas.fit(b[0], true, 70), GOLD_SOFT, true);
            c.text(x + 74, ry, Canvas.fit(b[1], false, 40), GRAY, false);
            c.textRight(x + 180, ry, b[2], b[2].startsWith("-") ? RED : GREEN, true);
        }
        y += h + 3;
        card(c, y, 42, "Schnellzugriff");
        int x = 10;
        x += button(c, x, y + 20, 0, "Jackpot ziehen", KitData.Small.GOLD, GOLD_SOFT, nav.go("jackpot"), "Zieht sofort unter den Teilnehmern") + 4;
        x += button(c, x, y + 20, 0, "Einrichten", KitData.Small.VIOLET, LIGHT, nav.go("cmd:casino einrichten"),
                "Einrichtungs-Assistent: Schritt für Schritt alles aufstellen") + 4;
        x += button(c, x, y + 20, 0, "Rundgang", KitData.Small.VIOLET, LIGHT, nav.go("cmd:casino rundgang"), "Den Rundgang mit Vincent ansehen") + 4;
        button(c, x, y + 20, 0, "Chip-Shop", KitData.Small.VIOLET, LIGHT, nav.go("cmd:casino shop"), "Chip-Shop öffnen");
        return c;
    }

    public static Canvas build(List<Tile> tiles, boolean open, Nav nav) {
        Canvas c = base();
        head(c, KitData.Icon.ROULETTE_WHEEL, "AUFBAU", "Kategorie wählen: aufstellen, verschieben, einstellen", nav, null, open);
        tabs(c, Tab.BUILD, nav);
        Map<String, List<Tile>> sections = new java.util.LinkedHashMap<>();
        for (Tile t : tiles) sections.computeIfAbsent(t.section(), s -> new ArrayList<>()).add(t);
        int y = 76, tw = (W - 20 - 2 * 4) / 3;
        for (Map.Entry<String, List<Tile>> e : sections.entrySet()) {
            int rows = (e.getValue().size() + 2) / 3;
            int h = 18 + 26 * rows + 1;
            card(c, y, h, e.getKey());
            for (int i = 0; i < e.getValue().size(); i++) {
                Tile t = e.getValue().get(i);
                int x = 10 + (i % 3) * (tw + 4), ty = y + 17 + 26 * (i / 3);
                c.box(x, ty, tw, 24, KitData.Box.CV_TILE, Canvas.Z_BOX + 1);
                c.icon(x + 4, ty + 4, t.icon(), false);
                c.text(x + 25, ty + 4, Canvas.fit(t.name(), true, tw - 29), GOLD_SOFT, true);
                c.text(x + 25, ty + 14, Canvas.fit(t.desc(), false, tw - 29), t.desc().startsWith("noch") ? DIM : GRAY, false);
                c.action(x, ty, tw, 24, nav.go("kat:" + t.key()), t.name() + " · " + t.desc());
            }
            y += h + 3;
        }
        return c;
    }

    /** Zeilen der Aufstell-Knöpfe (wie in category umbrochen). */
    static int placeRows(List<Btn> place) {
        int x = 0, rows = place.isEmpty() ? 0 : 1;
        for (Btn b : place) {
            if (b == BREAK) {
                x = 0;
                rows++;
                continue;
            }
            int w = placeWidth(b);
            if (x + w > W) {
                x = 0;
                rows++;
            }
            x += w + 3;
        }
        return rows;
    }

    /** Einträge je Seite: jede Knopfzeile über zwei kostet einen Eintrag (Figuren-Kategorie „Leute“ hat drei). */
    static int perPage(List<Btn> place) {
        return PER - Math.max(0, placeRows(place) - 2);
    }

    public static Canvas category(Cat v, Nav nav) {
        Canvas c = base();
        head(c, v.icon(), v.name().toUpperCase(Locale.ROOT), v.desc(), nav, "tab:aufbau", null, v.pages() > 1);
        headPager(c, v.page(), v.pages(), nav, "kat:" + v.catKey() + ":");
        int x = 0, y = 55;
        for (Btn b : v.place()) {
            if (b == BREAK) {
                x = 0;
                y += 19;
                continue;
            }
            int w = placeWidth(b);
            if (x + w > W) {
                x = 0;
                y += 19;
            }
            if ("lbl".equals(b.key())) {
                c.text(x + 1, y + 4, b.label(), b.color(), true);
                x += w + 3;
            } else x += button(c, x, y, w, b, nav) + 3;
        }
        y += 21;
        if (v.rows().isEmpty()) {
            c.box(0, y, W, 26, KitData.Box.CV_CARD);
            c.text(10, y + 9, Canvas.fit(v.empty(), false, W - 20), GRAY, false);
            y += 30;
        }
        for (Row r : v.rows()) {
            c.box(0, y, W, 22, KitData.Box.CV_CARD);
            int right = W - 6;
            String[][] bs = {{"Bewegen", "teil:" + r.key()}, {"Hin", "hin:" + r.key()}};
            for (int i = bs.length - 1; i >= 0; i--) {
                boolean gold = i == 0;
                int w = bw(bs[i][0]);
                right -= w;
                button(c, right, y + 3, w, bs[i][0], gold ? KitData.Small.GOLD : KitData.Small.VIOLET, gold ? GOLD_SOFT : LIGHT, nav.go(bs[i][1]),
                        gold ? "Verschieben, drehen, Größe, Farbe, entfernen" : "Hinfliegen");
                right -= 3;
            }
            int max = right - 3 - 10;
            c.text(10, y + 3, Canvas.fit(r.title(), true, max), r.color() == null ? GOLD_SOFT : r.color(), true);
            c.text(10, y + 12, Canvas.fit(r.sub(), false, max), r.busy() ? TextColor.color(0xFF9A4A) : GRAY, false);
            c.action(0, y, Math.max(40, right - 3), 22, nav.go("teil:" + r.key()), r.title() + " · " + r.sub());
            y += 24;
        }
        return c;
    }

    /** Feinsteuerung im Casino-Stil (violette Knöpfe, gewählter Schritt golden). */
    static final de.kuby.kubyplugins.ui.FineTune.Style FINE = new de.kuby.kubyplugins.ui.FineTune.Style(KitData.Small.VIOLET,
            KitData.Small.GOLD_ON, KitData.Small.GOLD, LIGHT, ON_GOLD, GOLD_SOFT, GRAY);

    public static Canvas piece(PieceView v, Nav nav) {
        Canvas c = base();
        head(c, v.icon(), v.name(), v.sub(), nav, "kat:" + v.catKey(), null);
        int y = 55;
        // Verschieben (Feinsteuerung 13.12.2026: Schritte 0,01 bis 5, Drehschritt 1° bis 90°, feine Größe)
        int h = v.size() != null || v.tier() != null ? 104 : 84;
        card(c, y, h, "Verschieben");
        c.textRight(380, y + 8, v.blocks() ? "ganze Blöcke · 90°" : "x = Ost · y = hoch · z = Süd", DIM, false);
        int ry = y + 20;
        de.kuby.kubyplugins.ui.FineTune.steps(c, 10, ry, v.step(), FINE, nav::go);
        ry += 20;
        de.kuby.kubyplugins.ui.FineTune.axes(c, 10, ry, W - 20, v.step(), FINE, nav::go);
        ry += 20;
        de.kuby.kubyplugins.ui.FineTune.turn(c, 10, ry, v.turn(), v.blocks(), FINE, nav::go);
        if (v.size() != null) {
            ry += 20;
            de.kuby.kubyplugins.ui.FineTune.size(c, 10, ry, v.size(), v.fine(), FINE, nav::go);
        }
        if (v.tier() != null) {
            int tx = v.size() != null ? 200 : 10;
            if (v.size() == null) ry += 20;
            c.text(tx, ry + 4, "Farbe", GRAY, false);
            tx += Canvas.width("Farbe", false) + 6;
            for (TableTier t : TableTier.values()) {
                boolean on = t == v.tier();
                String l = t == TableTier.GRUEN ? "Grün" : t == TableTier.ROT ? "Rot" : "Violett";
                int w = bw(l);
                c.smallButton(tx, ry, w, on ? KitData.Small.GOLD_ON : KitData.Small.VIOLET, l, on ? ON_GOLD : LIGHT, true);
                if (!on) c.action(tx, ry, w, 16, nav.go("tier:" + t.key), "Tisch in " + l + " umbauen (Filz, Limits, Chips)");
                tx += w + 3;
            }
        }
        y += h + 3;
        if (v.variant() != null) {
            // Figuren (v2.07): Variante wechseln (Haut, Haare, Kleidung)
            card(c, y, 42, "Variante");
            int bx = 10;
            bx += button(c, bx, y + 20, 0, "‹ Vorige", KitData.Small.VIOLET, LIGHT, nav.go("var:-"), "Vorige Variante") + 4;
            bx += button(c, bx, y + 20, 0, "Nächste ›", KitData.Small.GOLD, GOLD_SOFT, nav.go("var:+"), "Nächste Variante") + 8;
            c.text(bx, y + 24, Canvas.fit(v.variant(), true, W - bx - 10), LIGHT, true);
            y += 45;
        }
        // Aktionen
        card(c, y, 42, "Aktionen");
        int x = 10;
        x += button(c, x, y + 20, 0, "Zu mir holen", KitData.Small.GOLD, GOLD_SOFT, v.fetch() ? nav.go("fetch") : null,
                v.fetch() ? "Auf deinen Standplatz (Blickrichtung bleibt)" : "Hängt an einer Wand: dort neu aufstellen") + 4;
        x += button(c, x, y + 20, 0, "Eintippen", KitData.Small.GOLD, GOLD_SOFT, nav.go("exact"),
                "X, Y, Z, Blick" + (v.size() != null ? " und Größe" : "") + " genau als Zahlen eintippen") + 4;
        x += button(c, x, y + 20, 0, "Hinfliegen", KitData.Small.VIOLET, LIGHT, nav.go("goto"), "Zu diesem Teil teleportieren") + 4;
        button(c, x, y + 20, 0, v.armed() ? "Sicher? Entfernen!" : "Entfernen", v.armed() ? KitData.Small.GOLD : KitData.Small.DARK, RED,
                nav.go(v.armed() ? "del!" : "del"), v.armed() ? "Jetzt wirklich entfernen" : "Entfernen (danach noch einmal bestätigen)");
        y += 45;
        if (v.hint() != null) {
            c.box(0, y, W, 24, KitData.Box.CV_CARD);
            c.text(10, y + 8, Canvas.fit(v.hint(), false, W - 20), DIM, false);
        }
        return c;
    }

    public static Canvas settings(SettingsView v, boolean open, Nav nav) {
        Canvas c = base();
        boolean main = v.back() == null;
        head(c, v.icon(), v.title(), v.sub(), nav, v.back(), main ? open : null, v.pages() > 1);
        headPager(c, v.page(), v.pages(), nav, v.prefix());
        int y = 55;
        if (main) {
            tabs(c, Tab.SETTINGS, nav);
            y = 76;
        }
        for (SetRow r : v.rows()) {
            c.box(0, y, W, 22, KitData.Box.CV_CARD);
            int right = W - 6;
            if (r.bool()) {
                String l = r.on() ? "An" : "Aus";
                int w = 44;
                right -= w;
                c.smallButton(right, y + 3, w, r.on() ? KitData.Small.GREEN : KitData.Small.DARK, l, r.on() ? ON_GREEN : BTN_GRAY, true);
                c.action(right, y + 3, w, 16, nav.go("set:" + r.key() + ":toggle"), r.on() ? "Ausschalten" : "Einschalten");
            } else {
                int w = bw("Wert");
                right -= w;
                button(c, right, y + 3, w, "Wert", KitData.Small.GOLD, GOLD_SOFT, nav.go("set:" + r.key() + ":edit"), "Wert eingeben");
                right -= 3 + 24;
                button(c, right, y + 3, 24, "+", KitData.Small.VIOLET, LIGHT, nav.go("set:" + r.key() + ":+"), "Mehr");
                right -= 3 + 24;
                button(c, right, y + 3, 24, "−", KitData.Small.VIOLET, LIGHT, nav.go("set:" + r.key() + ":-"), "Weniger");
                right -= 6;
                right -= c.textRight(right, y + 7, r.value(), GOLD, true) + 6;
            }
            int max = right - 10;
            c.text(10, y + (r.hover() == null ? 7 : 3), Canvas.fit(r.label(), true, max), GOLD_SOFT, true);
            if (r.hover() != null) c.text(10, y + 12, Canvas.fit(r.hover(), false, max), DIM, false);
            c.action(0, y, Math.max(40, max), 22, null, r.label() + (r.hover() == null ? "" : " · " + r.hover()));
            y += 24;
        }
        return c;
    }

    public static Canvas log(List<String> lines, int page, int pages, boolean open, Nav nav) {
        Canvas c = base();
        head(c, KitData.Icon.ROULETTE_WHEEL, "PROTOKOLL", "Neueste zuerst · vollständig in casino-log.txt", nav, null, open, pages > 1);
        headPager(c, page, pages, nav, "log:");
        tabs(c, Tab.LOG, nav);
        List<String> shown = lines.subList(0, Math.min(LOG_PER, lines.size()));
        int y = 76, h = 12 + 13 * Math.max(1, shown.size());
        card(c, y, h, null);
        if (lines.isEmpty()) c.text(10, y + 7, "Noch keine Einträge seit dem Start.", DIM, false);
        for (int i = 0; i < shown.size(); i++) {
            c.text(10, y + 7 + 13 * i, Canvas.fit(shown.get(i), false, W - 20), LIGHT, false);
            c.action(6, y + 5 + 13 * i, W - 12, 12, null, shown.get(i));
        }
        return c;
    }

    // =================================================================================================================
    // Selbsttest: Grenzwerte (lange Namen, viele Teile, große Zahlen)
    // =================================================================================================================

    public static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        Nav nav = k -> p -> { };
        List<String[]> bank = new ArrayList<>();
        for (String g : new String[]{"Blackjack", "Roulette", "Slots", "Crash", "Plinko", "Rennen", "Losbude", "Roulette_violett_hr", "Glücksrad", "X"}) {
            bank.add(new String[]{g, "12.345", "-1.234.567"});
        }
        reg.accept("Casino-Admin Übersicht", () -> overview(new Overview(true, "12.345.678", "Sa 18:00", 120,
                List.of(new String[]{"Blackjack", "3"}, new String[]{"Roulette", "3"}, new String[]{"Poker", "3"}, new String[]{"Slots", "12"},
                        new String[]{"Plinko", "2"}, new String[]{"Rennen", "1"}, new String[]{"Crash", "1"}, new String[]{"Glücksrad", "1"}),
                bank, "4 (1.234.567 Chips)"), nav));
        reg.accept("Casino-Admin Aufbau", () -> build(tiles(k -> 3), true, nav));
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < PER; i++) rows.add(new Row("Blackjack-Tisch " + (i + 1) + " · Elite " + "W".repeat(20), TextColor.color(0xC08CF0),
                "12345,5 64 -9876,5 · 135° · Radius 4,5 · Runde läuft " + "W".repeat(20), "blackjack:0:t" + i, i % 2 == 0));
        reg.accept("Casino-Admin Kategorie", () -> category(new Cat(KitData.Icon.CHIP_GREEN, "Blackjack", "Tische in Grün, Rot und Violett",
                List.of(new Btn("Grün hier", KitData.Small.GOLD, GOLD_SOFT, "x", "h"), new Btn("Rot hier", KitData.Small.GOLD, GOLD_SOFT, "x", "h"),
                        new Btn("Violett hier", KitData.Small.GOLD, GOLD_SOFT, "x", "h"), new Btn("Einstellungen", KitData.Small.VIOLET, LIGHT, "x", "h")),
                rows, 1, 3, "blackjack", "leer"), nav));
        List<Btn> many = new ArrayList<>();
        for (Kind k : KINDS) if (k.key().equals("leute")) many.addAll(k.place());
        List<Row> fewer = new ArrayList<>(rows.subList(0, Math.min(rows.size(), perPage(many))));
        reg.accept("Casino-Admin Kategorie Leute", () -> category(new Cat(KitData.Icon.STAR, "Leute", "Gäste und Security mit Tätigkeiten",
                many, fewer, 0, 2, "leute", "leer"), nav));
        List<Btn> slots = new ArrayList<>(slotButtons());
        slots.add(new Btn("Einstellungen", KitData.Small.VIOLET, LIGHT, "x", "h"));
        reg.accept("Casino-Admin Kategorie Slots", () -> category(new Cat(KitData.Icon.SLOT_BIG, "Slots", "Automaten an der Wand",
                slots, rows.subList(0, Math.min(rows.size(), perPage(slots))), 0, 2, "slots", "leer"), nav));
        reg.accept("Casino-Admin Kategorie leer", () -> category(new Cat(KitData.Icon.STAR, "Glücksrad", "Bühne", List.of(), List.of(), 0, 1,
                "gluecksrad", "Noch nichts aufgestellt."), nav));
        reg.accept("Casino-Admin Teil", () -> piece(new PieceView(KitData.Icon.CHIP_GREEN, "Blackjack-Tisch 12 · High Roller " + "W".repeat(10),
                "12345,5 64 -9876,5 · Blick 135° · frei " + "W".repeat(30), 0.5, false, "4,5", TableTier.ROT, true, true, "blackjack",
                "Tipp: Spieler am Tisch? Verschieben geht erst nach der Runde."), nav));
        reg.accept("Casino-Admin Teil Figur", () -> piece(new PieceView(KitData.Icon.STAR, "Viktor · Gruppe", "1 64 2 · Blick 90° · in einer Gruppe",
                0.5, false, null, null, true, true, "leute", "Variante › wechselt die Person.", "Croupière (3/3) " + "W".repeat(12)), nav));
        reg.accept("Casino-Admin Teil Poker", () -> piece(new PieceView(KitData.Icon.CHIP_RED, "Pokertisch Elite", "1 64 2", 1, true, null, null,
                false, false, "poker", null), nav));
        // Feinsteuerung (13.12.2026): kleinster Schritt, 1°, feine Größe mit langem Wert, Farbe daneben
        reg.accept("Casino-Admin Teil fein", () -> piece(new PieceView(KitData.Icon.CHIP_GREEN, "Blackjack-Tisch 3",
                "-12345,67 64,05 -9876,55 · Blick -179,5° · frei", 0.01, false, "4,55", TableTier.VIOLETT, true, false, "blackjack",
                null, null, 1, true), nav));
        List<SetRow> set = new ArrayList<>();
        for (int i = 0; i < SET_PER; i++) {
            set.add(i % 3 == 0 ? new SetRow("k" + i, "Schalter " + "W".repeat(30), "", true, i % 2 == 0, null)
                    : new SetRow("k" + i, "Höchsteinsatz roter Tisch " + "W".repeat(20), "2.000.000.000", false, false, i % 2 == 0 ? "Hinweis " + "W".repeat(40) : null));
        }
        reg.accept("Casino-Admin Einstellungen", () -> settings(new SettingsView(KitData.Icon.COMPARATOR, "EINSTELLUNGEN", "Allgemein", set, 0, 3,
                null, "einst:"), true, nav));
        reg.accept("Casino-Admin Kategorie-Einstellungen", () -> settings(new SettingsView(KitData.Icon.ROULETTE_WHEEL, "Roulette · Einstellungen",
                "Grün, Rot, Violett", set, 1, 2, "kat:roulette", "kset:roulette:"), false, nav));
        List<String> log = new ArrayList<>();
        for (int i = 0; i < LOG_PER; i++) log.add("2026-11-24 12:00 Blackjack " + "W".repeat(60));
        reg.accept("Casino-Admin Protokoll", () -> log(log, 2, 5, false, nav));
    }

    // =================================================================================================================
    // Kategorien (was es gibt, wie man es aufstellt, welche Einstellungen)
    // =================================================================================================================

    /** Quelle von Teilen: Dienst, Name der Farbe (oder null), Farbe der Zeile, ob „zu mir holen“ passt (Bodenteile). */
    private record Source(Placeable p, String tier, TextColor color, boolean floor) {}

    private static String tierName(TableTier t) {
        return t == TableTier.ROT ? "Rot" : t == TableTier.VIOLETT ? "Violett" : "Grün";
    }

    private static TextColor tierColor(TableTier t) {
        return t == TableTier.ROT ? T_RED : t == TableTier.VIOLETT ? T_VIOLET : T_GREEN;
    }

    /** Einstellung: kind 0 = ganze Zahl, 1 = Prozent (gespeichert als Anteil), 2 = Kommazahl, 3 = Schalter. */
    private record Setting(String path, String label, double def, double step, double min, double max, int kind, String hint) {}

    private record Kind(String key, String section, KitData.Icon icon, String name, String desc, List<Btn> place,
                        java.util.function.Function<KubyPlugins, List<Source>> sources, List<Setting> settings, String hint) {}

    private static final TextColor T_GREEN = TextColor.color(0x6BF07A), T_RED = TextColor.color(0xFF6A6A), T_VIOLET = TextColor.color(0xC08CF0);

    private static Btn place(String label, String cmd, String hover) {
        return new Btn(label, KitData.Small.GOLD, GOLD_SOFT, "cmd:" + cmd, hover);
    }

    /** In der Aufstell-Reihe: neue Zeile beginnen. */
    static final Btn BREAK = new Btn("", null, null, "br", null);

    /** In der Aufstell-Reihe: Beschriftung vor einer Knopfgruppe (kein Knopf). */
    private static Btn label(String text) {
        return new Btn(text, null, GOLD_SOFT, "lbl", null);
    }

    private static int placeWidth(Btn b) {
        return "lbl".equals(b.key()) ? Canvas.width(b.label(), true) + 4 : bw(b.label());
    }

    /** Slot-Automaten: die fünf Automaten (Stil und Symbole) je normal und klein. */
    private static List<Btn> slotButtons() {
        String[][] st = {{"Klassik", "klassik", "Früchte"}, {"Goldrausch", "gold", "Gold-Symbole"},
                {"Neon 7", "neon", "Neon-Symbole"}, {"Tiefsee", "ozean", "Meeres-Symbole"}, {"Vulkan", "vulkan", "Feuer-Symbole"}};
        List<Btn> out = new ArrayList<>();
        out.add(label("Normal"));
        for (String[] a : st) out.add(place(a[0], "casino slots automat " + a[1],
                a[0] + " (" + a[2] + "), normale Breite: auf die Wand über der Pult-Mitte schauen (Pult 1 hoch, 3 breit)"));
        out.add(BREAK);
        out.add(label("Klein"));
        for (String[] a : st) out.add(place(a[0], "casino slots automat klein " + a[1],
                a[0] + " (" + a[2] + "), halbe Breite: auf die Wand über dem Pult schauen"));
        return out;
    }

    private static Setting i(String path, String label, double def, double step, double min, double max) {
        return new Setting(path, label, def, step, min, max, 0, null);
    }

    private static Setting pct(String path, String label, double def, double step, double max, String hint) {
        return new Setting(path, label, def, step, 0, max, 1, hint);
    }

    private static Setting dec(String path, String label, double def, double step, double min, double max) {
        return new Setting(path, label, def, step, min, max, 2, null);
    }

    private static Setting bool(String path, String label, boolean def, String hint) {
        return new Setting(path, label, def ? 1 : 0, 0, 0, 1, 3, hint);
    }

    private static final List<Kind> KINDS = List.of(
            new Kind("blackjack", "Tische", KitData.Icon.CHIP_GREEN, "Blackjack", "Tische in Grün, Rot und Violett",
                    List.of(place("Grün hier", "casino blackjack tisch", "An die gerade Kante (Dealer-Seite) stellen, Blick zu den Spielern"),
                            place("Rot hier", "casino blackjack tisch rot", "High Roller: an die Dealer-Seite stellen, Blick zu den Spielern"),
                            place("Violett hier", "casino blackjack tisch violett", "Elite: an die Dealer-Seite stellen, Blick zu den Spielern")),
                    pl -> List.of(new Source(pl.blackjack(), null, null, true)),
                    List.of(i("casino.tische.gruen.min-einsatz", "Grün: Mindesteinsatz", 10, 10, 1, 1_000_000),
                            i("casino.tische.gruen.max-einsatz", "Grün: Höchsteinsatz", 100_000, 10_000, 100, 100_000_000),
                            i("casino.tische.rot.min-einsatz", "Rot: Mindesteinsatz", 10_000, 1_000, 1, 10_000_000),
                            i("casino.tische.rot.max-einsatz", "Rot: Höchsteinsatz", 500_000, 50_000, 100, 100_000_000),
                            i("casino.tische.violett.min-einsatz", "Violett: Mindesteinsatz", 50_000, 5_000, 1, 10_000_000),
                            i("casino.tische.violett.max-einsatz", "Violett: Höchsteinsatz", 1_000_000, 100_000, 100, 1_000_000_000),
                            i("casino.blackjack.bet-seconds", "Countdown nach dem ersten Einsatz (s)", 8, 1, 3, 60),
                            i("casino.blackjack.turn-seconds", "Zeit je Zug (s)", 15, 1, 5, 120)),
                    "Die Tischgrenzen gelten auch für Poker (Blinds) der gleichen Farbe."),
            new Kind("roulette", "Tische", KitData.Icon.ROULETTE_WHEEL, "Roulette", "Grün, High Roller, Elite",
                    List.of(place("Grün hier", "casino roulette-tisch", "Spielerseite, Blick zum Croupier; Tischmitte 2 Blöcke vor dir"),
                            place("Rot hier", "casino roulette-tisch rot", "High Roller: Spielerseite, Blick zum Croupier"),
                            place("Violett hier", "casino roulette-tisch violett", "Elite: Spielerseite, Blick zum Croupier")),
                    pl -> pl.roulettes().stream().map(g -> new Source(g, tierName(g.tier()), tierColor(g.tier()), true)).toList(),
                    List.of(i("casino.roulette.wait-seconds", "Wartezeit bis zum Wurf (s)", 20, 5, 5, 120),
                            i("casino.roulette.min-bet", "Grün: Mindesteinsatz", 10, 10, 1, 1_000_000),
                            i("casino.roulette.max-round", "Grün: Höchstens je Runde", 100_000, 10_000, 100, 100_000_000),
                            i("casino.roulette.blitz-min", "Grün: Blitz-Zahlen mindestens", 1, 1, 0, 12),
                            i("casino.roulette.blitz-max", "Grün: Blitz-Zahlen höchstens", 3, 1, 0, 12),
                            i("casino.roulette.zahl-quote", "Grün: Volltreffer zahlt …:1", 31, 1, 2, 35),
                            i("casino.roulette.rot.min-bet", "Rot: Mindesteinsatz", 1_000, 500, 1, 10_000_000),
                            i("casino.roulette.rot.max-round", "Rot: Höchstens je Runde", 500_000, 50_000, 100, 100_000_000),
                            i("casino.roulette.rot.blitz-min", "Rot: Blitz-Zahlen mindestens", 3, 1, 0, 12),
                            i("casino.roulette.rot.blitz-max", "Rot: Blitz-Zahlen höchstens", 3, 1, 0, 12),
                            i("casino.roulette.rot.zahl-quote", "Rot: Volltreffer zahlt …:1", 29, 1, 2, 35),
                            i("casino.roulette.violett.min-bet", "Violett: Mindesteinsatz", 5_000, 1_000, 1, 10_000_000),
                            i("casino.roulette.violett.max-round", "Violett: Höchstens je Runde", 2_000_000, 100_000, 100, 1_000_000_000),
                            i("casino.roulette.violett.blitz-min", "Violett: Blitz-Zahlen mindestens", 3, 1, 0, 12),
                            i("casino.roulette.violett.blitz-max", "Violett: Blitz-Zahlen höchstens", 5, 1, 0, 12),
                            i("casino.roulette.violett.zahl-quote", "Violett: Volltreffer zahlt …:1", 27, 1, 2, 35)),
                    "Mehr Blitz-Zahlen brauchen eine kleinere Volltreffer-Quote, sonst gewinnt die Bank nicht (SELFTEST prüft es)."),
            new Kind("poker", "Tische", KitData.Icon.CHIP_RED, "Poker", "Texas Hold'em, drei Farben",
                    List.of(place("Grün hier", "casino poker-tisch gruen", "Auf die Tischmitte stellen, Blick zur Seite der Dealerin"),
                            place("Rot hier", "casino poker-tisch rot", "High Roller: Tischmitte, Blick zur Dealerin"),
                            place("Violett hier", "casino poker-tisch violett", "Elite: Tischmitte, Blick zur Dealerin")),
                    pl -> pl.pokerTables().stream().map(s -> new Source(s, tierName(s.tier()), tierColor(s.tier()), true)).toList(),
                    List.of(i("casino.poker.min-buyin-bb", "Kleinstes Buy-in (Big Blinds)", 40, 5, 10, 200),
                            i("casino.poker.turn-seconds", "Grün: Zeit je Zug (s)", 30, 5, 10, 180),
                            i("casino.poker-rot.turn-seconds", "Rot: Zeit je Zug (s)", 30, 5, 10, 180),
                            i("casino.poker-violett.turn-seconds", "Violett: Zeit je Zug (s)", 40, 5, 10, 180)),
                    "Verschieben, drehen (15° oder 90°) und Größe ändern geht nur, wenn niemand am Tisch sitzt."),
            new Kind("billard", "Tische", KitData.Icon.BILLARD_BIG, "Billard", "8-Ball, 1 gegen 1 um Chips",
                    List.of(place("Tisch", "casino billard tisch", "Der Tisch erscheint 1,6 Blöcke vor dir, Längsseite zu dir")),
                    pl -> List.of(new Source(pl.billard(), null, null, false)),
                    List.of(pct("casino.billard.rake", "Hausanteil vom Topf", 0.05, 0.01, 0.5, null),
                            i("casino.billard.zug-sekunden", "Zeit je Zug (s)", 45, 5, 10, 180)),
                    "Verschieben und drehen geht nur, wenn am Tisch niemand spielt oder wartet."),
            new Kind("slots", "Automaten", KitData.Icon.SLOT_BIG, "Slots", "Automaten an der Wand",
                    slotButtons(),
                    pl -> List.of(new Source(pl.slots(), null, null, false)),
                    List.of(i("casino.slots.jackpot-start", "Jackpot-Start (drei Siebener)", 20_000, 5_000, 0, 100_000_000),
                            pct("casino.slots.jackpot-share", "Anteil jedes Drehs für den Jackpot", 0.02, 0.005, 0.2, null),
                            dec("casino.slots.hocker-platz", "Luft zwischen Hocker und Pult (Blöcke)", 0.45, 0.05, 0, 1.5),
                            bool("casino.slots.kino", "Kino-Kamera bei zwei gleichen", true, "Spannung auf der letzten Walze"),
                            bool("casino.slots.tempo-wechsel", "Dreh-Tempo wechselt jede Runde", true, null)),
                    "Automaten hängen an einer Wand: zum Neu-Aufstellen auf die Wand schauen."),
            new Kind("plinko", "Automaten", KitData.Icon.PLINKO_BIG, "Plinko", "Bretter an der Wand",
                    List.of(place("Brett", "casino plinko automat", "Auf die Wand schauen, an die das Brett soll")),
                    pl -> List.of(new Source(pl.plinko(), null, null, false)),
                    List.of(i("casino.plinko.min-bet", "Mindesteinsatz", 10, 10, 1, 1_000_000), i("casino.plinko.max-bet", "Höchsteinsatz", 5_000, 500, 10, 10_000_000)),
                    null),
            new Kind("rennen", "Automaten", KitData.Icon.EGG_HORSE, "Pferderennen", "Rennbildschirm",
                    List.of(place("Bildschirm", "casino rennen bildschirm", "Auf eine Wand schauen (gut 7 breit, 4 hoch)")),
                    pl -> List.of(new Source(pl.race(), null, null, false)),
                    List.of(i("casino.rennen.wait-seconds", "Countdown ab der ersten Wette (s)", 25, 5, 5, 180),
                            i("casino.rennen.min-bet", "Mindesteinsatz", 10, 10, 1, 1_000_000),
                            i("casino.rennen.max-round", "Höchstens je Spieler und Rennen", 20_000, 5_000, 10, 100_000_000)),
                    null),
            new Kind("crash", "Automaten", KitData.Icon.CHIP_BLACK, "Crash", "Bildschirm, Titel, Info, Schilder",
                    List.of(place("Bildschirm", "casino crash bildschirm", "Auf die Mitte der dunklen Bildfläche schauen"),
                            place("Titel", "casino crash titel", "Auf die Stelle schauen, wo „CRASH“ stehen soll"),
                            place("Runden", "casino crash runden", "Auf die Stelle für „Letzte Runden“ schauen"),
                            place("Info", "casino crash info", "Auf die Wand für die Info schauen"),
                            place("Schild", "casino crash schild", "Auf ein Schild schauen")),
                    pl -> List.of(new Source(pl.crash(), null, null, false)),
                    List.of(i("casino.crash.min-bet", "Mindesteinsatz", 10, 10, 1, 1_000_000),
                            i("casino.crash.max-bet", "Höchsteinsatz", 100_000, 10_000, 10, 100_000_000),
                            i("casino.crash.wait-seconds", "Countdown (s)", 10, 1, 3, 60),
                            dec("casino.crash.rate", "Grundtempo", 0.07, 0.01, 0.01, 0.5),
                            i("casino.crash.max-multiplier", "Höchstwert (x)", 50, 5, 2, 1000),
                            pct("casino.crash.house-edge", "Hausvorteil", 0.03, 0.005, 0.2, "Rückfluss = 100 % minus Hausvorteil")),
                    "Verschieben nimmt Bildschirm, Titel, „Letzte Runden“ und Info mit; Schilder sind echte Blöcke."),
            new Kind("gluecksrad", "Automaten", KitData.Icon.STAR, "Glücksrad", "Große Bühne",
                    List.of(place("Bühne hier", "casino gluecksrad aufstellen", "Vor eine Wand stellen, Blick zur Wand (Bühne gut 7 breit)"),
                            place("Info", "casino gluecksrad info", "Auf die Wand über oder neben der Bühne schauen: Info wie bei Crash")),
                    pl -> List.of(new Source(pl.wheel(), null, null, true)),
                    List.of(i("gluecksrad.casino.stunden", "Casino: Stunden bis zum nächsten Dreh", 6, 1, 1, 168),
                            i("gluecksrad.casino.serie-stunden", "Casino: Serie reißt nach (h)", 48, 1, 1, 336),
                            i("gluecksrad.casino.gold-dreh", "Casino: jeder …-te Dreh golden", 7, 1, 2, 50),
                            i("gluecksrad.casino.ansage-ab", "Casino: Ansage ab (Chips)", 100_000, 10_000, 0, 100_000_000),
                            i("gluecksrad.smp.stunden", "SMP: Stunden bis zum nächsten Dreh", 6, 1, 1, 168),
                            i("gluecksrad.smp.gold-dreh", "SMP: jeder …-te Dreh golden", 7, 1, 2, 50)),
                    null),
            new Kind("figuren", "Service", KitData.Icon.CHIP_PINK, "Figuren", "Kasse, Croupier, Mia …",
                    List.of(place("Kasse", "casino npc kasse", "Figur an deinem Standplatz, Blick wie du"),
                            place("Croupier", "casino npc croupier", "Figur an deinem Standplatz"),
                            place("Crash", "casino npc crash", "Creeper an deinem Standplatz"),
                            place("Mia", "casino npc mia", "DJ Mia an deinem Standplatz"),
                            place("Losbude", "casino npc losbude", "Losbude an deinem Standplatz"),
                            place("Chip-Shop", "casino npc chipshop", "Chip-Shop an deinem Standplatz"),
                            place("Jukebox", "casino npc musik", "Jukebox an deinem Standplatz"),
                            place("Barkeeper", "casino barkeeper", "Barkeeper an deinem Standplatz")),
                    pl -> List.of(new Source(pl.casinoNpc(), null, null, true)),
                    List.of(), "Figur antippen: „Variante ›“ wechselt Haut, Haare und Kleidung. Nur geladene Chunks."),
            new Kind("leute", "Service", KitData.Icon.STAR, "Leute", "Gäste und Security mit Tätigkeiten",
                    List.of(place("Gruppe", "casino leute gruppe", "Drei Gäste im Kreis um dich, unterhalten sich"),
                            place("Trinkt", "casino leute trinken", "Gast mit Glas an deinem Standplatz"),
                            place("Telefoniert", "casino leute telefon", "Geht in Blickrichtung auf und ab"),
                            place("Bestellt", "casino leute bestellen", "An die Bar stellen, Blick zur Theke"),
                            place("Wartet", "casino leute warten", "Wartet auf Freunde, Blick wie du"),
                            place("Bank", "casino leute bank", "Auf die Bank/den Hocker stellen"),
                            place("Boden", "casino leute boden", "Sitzt am Boden, Blick wie du"),
                            place("Wand", "casino leute wand", "Rücken zur Wand stellen"),
                            place("Verzweifelt", "casino leute verzweifelt", "Pechvogel am Boden, bettelt"),
                            place("Zuschauer", "casino leute zuschauer", "Neben einen Tisch: fiebert und jubelt mit"),
                            place("Security", "casino leute security", "Steht Wache, Blick wie du"),
                            place("Streife", "casino leute streife", "Läuft in Blickrichtung auf und ab")),
                    pl -> List.of(new Source(pl.people(), null, null, true)),
                    List.of(), "Variante › wechselt die Person, Größe = Weglänge (Streife, Telefon). Rechtsklick: sie reden mit dir."),
            new Kind("moebel", "Service", KitData.Icon.CHIP_GREEN, "Möbel", "Hocker, Bänke, Tische, Pflanzen, Lampen",
                    List.of(place("Barhocker", "casino moebel barhocker", "Barhocker an deinem Standplatz, Vorderseite zu dir"),
                            place("Casino-Hocker", "casino moebel casino_hocker", "Casino-Hocker an deinem Standplatz"),
                            place("Lehnbank", "casino moebel lehnbank", "Lehnbank (2 Plätze) an deinem Standplatz"),
                            place("Tisch", "casino moebel tisch_gruen", "Tisch an deinem Standplatz"),
                            place("Pflanze", "casino moebel topfpflanze_7", "Topfpflanze an deinem Standplatz"),
                            new Btn("Katalog", KitData.Small.VIOLET, LIGHT, "cmd:casino moebel liste", "Alle 190 Möbel nach Reitern im Chat (anklicken stellt auf)")),
                    pl -> List.of(new Source(pl.decor(), null, null, true)),
                    List.of(), "Variante ‹ › tauscht gegen ein anderes Stück desselben Reiters. Frei platziert: Schritt 0,1 für Feinarbeit."),
            new Kind("hologramme", "Service", KitData.Icon.BELL, "Hologramme", "Jackpot, Ranking, Eingang",
                    List.of(place("Jackpot", "casino holo jackpot", "Hologramm an deinem Standplatz"),
                            place("Ranking", "casino holo ranking", "Auf die Wand schauen (Mitte der Tafel)"),
                            place("Eingang", "casino holo eingang", "Schriftzug an deinem Standplatz")),
                    pl -> List.of(new Source(pl.casinoHolos(), null, null, true)),
                    List.of(bool("casino.jackpot-ticker.aktiv", "Jackpot zählt sichtbar hoch", true, null),
                            bool("casino.jackpot-ticker.ton", "Münzklang beim Hochzählen", true, null)),
                    null));

    private static final List<Setting> GENERAL = List.of(
            bool("casino.bedrock-gesperrt", "Casino für Bedrock gesperrt", true, "Hinweisfenster statt Spiel"),
            i("casino.cashout-tax-percent", "Steuer beim Auszahlen (%)", 5, 1, 0, 50),
            i("casino.jackpot-start", "Jackpot-Start", 10_000, 5_000, 0, 1_000_000_000),
            pct("casino.jackpot-share", "Jackpot-Anteil jedes Einsatzes", 0.01, 0.005, 0.1, null),
            pct("casino.bonus.cashback", "Cashback grün und übrige Spiele", 0.03, 0.005, 0.039, "Über 4 % verliert die Bank beim Roulette"),
            pct("casino.bonus.cashback-rot", "Cashback rote Tische", 0.035, 0.005, 0.039, null),
            pct("casino.bonus.cashback-violett", "Cashback violette Tische", 0.0375, 0.0025, 0.039, null),
            dec("casino.bonus.serie-schritt", "Siegesserie: Plus je Sieg (x)", 0.2, 0.05, 0, 2),
            dec("casino.bonus.serie-max", "Siegesserie: höchstens (x)", 2.5, 0.25, 1, 20),
            i("casino.bonus.comeback-ab", "Comeback ab Niederlagen in Folge", 3, 1, 1, 20),
            pct("casino.bonus.comeback-bonus", "Comeback-Bonus", 0.25, 0.05, 2, null),
            dec("casino.bonus.max-gesamt", "Alle Faktoren zusammen höchstens (x)", 6, 0.5, 1, 50),
            dec("casino.highroller.serie-max", "High Roller: Serie höchstens (x)", 8, 0.5, 1, 50),
            bool("casino.goldene-zeit.aktiv", "Goldene Zeit", true, "Bonus-Stunden am Abend"),
            i("casino.goldene-zeit.von", "Goldene Zeit von (Uhr)", 17, 1, 0, 23),
            i("casino.goldene-zeit.bis", "Goldene Zeit bis (Uhr)", 22, 1, 0, 24),
            dec("casino.goldene-zeit.faktor", "Goldene Zeit: Faktor", 2, 0.25, 1, 10),
            i("casino.vip.daily-chips", "VIP: tägliche Chips", 500, 100, 0, 10_000_000),
            dec("casino.music.volume", "Musik-Lautstärke", 0.6, 0.1, 0, 1),
            bool("casino.rundgang.aktiv", "Rundgang beim ersten Betreten", true, null));

    private static List<Tile> tiles(java.util.function.ToIntFunction<Kind> count) {
        List<Tile> out = new ArrayList<>();
        for (Kind k : KINDS) {
            int n = count.applyAsInt(k);
            out.add(new Tile(k.section(), k.key(), k.icon(), k.name(), n == 0 ? "noch keiner" : n + " aufgestellt"));
        }
        return out;
    }

    private static Kind kind(String key) {
        for (Kind k : KINDS) if (k.key().equals(key)) return k;
        return null;
    }

    // =================================================================================================================
    // Controller
    // =================================================================================================================

    private static final class Session {
        double step = 0.5;
        /** Drehschritt in Grad und feine Größe (Feinsteuerung). */
        int turn = 15;
        boolean fine;
        String cat;
        int src;
        String piece;
        boolean armed;
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static Session session(Player p) {
        return SESSIONS.computeIfAbsent(p.getUniqueId(), k -> new Session());
    }

    public static void open(KubyPlugins plugin, Player p) {
        if (!p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur Admins.");
            return;
        }
        overview(plugin, p);
    }

    private static Nav nav(KubyPlugins plugin) {
        return key -> pl -> {
            if (!pl.hasPermission("kuby.admin")) return;
            try {
                go(plugin, pl, key);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Casino-Admin (" + key + "): " + e);
                Msg.send(pl, "<red>Fehler: " + Msg.escape(String.valueOf(e.getMessage())));
            }
        };
    }

    private static boolean isOpen(KubyPlugins plugin) {
        return plugin.getConfig().getBoolean("casino.open", true);
    }

    private static void show(Player p, Canvas c) {
        UiDialog.show(p, c, HEIGHT);
    }

    private static void go(KubyPlugins plugin, Player p, String key) {
        Session s = session(p);
        String[] k = key.split(":", 2);
        String arg = k.length > 1 ? k[1] : "";
        switch (k[0]) {
            case "tab" -> {
                switch (arg) {
                    case "aufbau" -> build(plugin, p);
                    case "einstellungen" -> general(plugin, p, 0);
                    case "log" -> log(plugin, p, 0);
                    default -> overview(plugin, p);
                }
            }
            case "toggle" -> {
                boolean now = !isOpen(plugin);
                plugin.getConfig().set("casino.open", now);
                plugin.saveConfig();
                Sfx.play(plugin, p, now ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
                Msg.send(p, now ? "<green>Das Casino ist wieder offen." : "<red>Das Casino ist geschlossen (Auszahlen geht weiter).");
                overview(plugin, p);
            }
            case "jackpot" -> {
                plugin.jackpotDraw().drawNow();
                overview(plugin, p);
            }
            case "cmd" -> {
                UiDialog.close(p);
                p.performCommand(arg);
                // Kategorie danach wieder zeigen (neues Teil in der Liste)
                if (s.cat != null && arg.startsWith("casino ") && !arg.equals("casino einrichten") && !arg.equals("casino rundgang")
                        && !arg.equals("casino shop")) {
                    String cat = s.cat;
                    plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                        if (p.isOnline()) category(plugin, p, cat, 0);
                    }, 10L);
                }
            }
            case "kat" -> {
                String[] a = arg.split(":");
                category(plugin, p, a[0], a.length > 1 ? parseInt(a[1]) : 0);
            }
            case "kset" -> {
                String[] a = arg.split(":");
                kindSettings(plugin, p, a[0], a.length > 1 ? parseInt(a[1]) : 0);
            }
            case "einst" -> general(plugin, p, parseInt(arg));
            case "log" -> log(plugin, p, parseInt(arg));
            case "teil", "hin" -> {
                String[] a = arg.split(":", 3);
                if (a.length < 3) return;
                s.cat = a[0];
                s.src = parseInt(a[1]);
                s.piece = a[2];
                s.armed = false;
                if (k[0].equals("hin")) teleport(plugin, p);
                else piece(plugin, p);
            }
            case "step" -> {
                s.step = de.kuby.kubyplugins.ui.FineTune.clampStep(Double.parseDouble(arg));
                piece(plugin, p);
            }
            case "turn" -> {
                s.turn = Math.max(1, Math.min(90, parseInt(arg)));
                piece(plugin, p);
            }
            case "fine" -> {
                s.fine = !s.fine;
                piece(plugin, p);
            }
            case "exact" -> exact(plugin, p);
            case "mv" -> {
                double d = arg.endsWith("-") ? -s.step : s.step;
                double dx = arg.startsWith("x") ? d : 0, dy = arg.startsWith("y") ? d : 0, dz = arg.startsWith("z") ? d : 0;
                act(plugin, p, src -> src.p().move(s.piece, dx2(src, dx), dx2(src, dy), dx2(src, dz), 0));
            }
            case "rot" -> {
                // „rot:-“ / „rot:+“ um den gewählten Drehschritt, sonst Gradzahl
                int t = s.turn;
                float r = arg.equals("-") ? -t : arg.equals("+") ? t : Float.parseFloat(arg);
                act(plugin, p, src -> src.p().move(s.piece, 0, 0, 0, r));
            }
            case "size" -> act(plugin, p, src -> src.p().resize(s.piece, (arg.equals("-") ? -1 : 1) * src.p().sizeStep() * (s.fine ? 0.1 : 1)));
            case "var" -> act(plugin, p, src -> src.p().variant(s.piece, arg.equals("-") ? -1 : 1));
            case "tier" -> {
                TableTier t = TableTier.parse(arg);
                act(plugin, p, src -> src.p() instanceof de.kuby.kubyplugins.casino.BlackjackService bj && t != null ? bj.tier(s.piece, t)
                        : "Nur Blackjack-Tische wechseln die Farbe.");
            }
            case "fetch" -> act(plugin, p, src -> {
                Placeable.Piece pc = find(src, s.piece);
                if (pc == null || pc.at() == null) return "Nicht gefunden.";
                Location me = p.getLocation(), at = pc.at();
                if (!me.getWorld().equals(at.getWorld())) return "Du bist in einer anderen Welt.";
                double tx = me.getBlockX() + 0.5, tz = me.getBlockZ() + 0.5;
                return src.p().move(s.piece, tx - at.getX(), me.getBlockY() - at.getY(), tz - at.getZ(), 0);
            });
            case "goto" -> teleport(plugin, p);
            case "del" -> {
                s.armed = true;
                piece(plugin, p);
            }
            case "del!" -> {
                Source src = source(plugin, s);
                String err = src == null ? "Nicht gefunden." : src.p().remove(s.piece);
                if (err != null) {
                    Sfx.play(plugin, p, Sfx.Kind.ERROR);
                    Msg.send(p, "<red>" + err);
                    s.armed = false;
                    piece(plugin, p);
                    return;
                }
                Sfx.play(plugin, p, Sfx.Kind.SUCCESS);
                Msg.send(p, "<green>Entfernt.");
                s.piece = null;
                category(plugin, p, s.cat, 0);
            }
            case "set" -> setting(plugin, p, arg);
            default -> overview(plugin, p);
        }
    }

    /** Poker steht auf ganzen Blöcken: kleine Schritte auf 1 aufrunden. */
    private static double dx2(Source src, double d) {
        return d;   // Poker rückt seit 07.12. auch in 0,1 und 0,5
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Source source(KubyPlugins plugin, Session s) {
        Kind k = kind(s.cat);
        if (k == null) return null;
        List<Source> l = k.sources().apply(plugin);
        return s.src >= 0 && s.src < l.size() ? l.get(s.src) : null;
    }

    private static Placeable.Piece find(Source src, String id) {
        for (Placeable.Piece pc : src.p().pieces()) if (pc.id().equals(id)) return pc;
        return null;
    }

    /** Aktion auf dem gewählten Teil, Meldung bei Fehler, dann die Teil-Seite neu. */
    private static void act(KubyPlugins plugin, Player p, java.util.function.Function<Source, String> f) {
        Session s = session(p);
        s.armed = false;
        Source src = source(plugin, s);
        String err = src == null ? "Nicht gefunden." : f.apply(src);
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + err);
        } else {
            Sfx.play(plugin, p, Sfx.Kind.CLICK);
        }
        piece(plugin, p);
    }

    private static void teleport(KubyPlugins plugin, Player p) {
        Session s = session(p);
        Source src = source(plugin, s);
        Placeable.Piece pc = src == null ? null : find(src, s.piece);
        if (pc == null || pc.at() == null || pc.at().getWorld() == null) {
            Msg.send(p, "<red>Nicht gefunden.");
            return;
        }
        double r = Math.toRadians(pc.yaw());
        Location to = pc.at().clone().add(-Math.sin(r) * 3, 0.1, Math.cos(r) * 3);
        to.setYaw(Placeable.norm(pc.yaw() + 180f));
        to.setPitch(15);
        de.kuby.kubyplugins.util.Teleports.free(p).teleport(to);
        piece(plugin, p);
    }

    // ---------- Seiten mit Daten ----------

    private static int count(KubyPlugins plugin, Kind k) {
        int n = 0;
        for (Source s : k.sources().apply(plugin)) {
            try {
                n += s.p().pieces().size();
            } catch (RuntimeException ignored) {
            }
        }
        return n;
    }

    private static void overview(KubyPlugins plugin, Player p) {
        session(p).cat = null;
        List<String[]> counts = new ArrayList<>();
        for (Kind k : KINDS) {
            int n = count(plugin, k);
            if (n > 0) counts.add(new String[]{k.name(), String.valueOf(n)});
        }
        List<String[]> bank = new ArrayList<>();
        Map<String, CasinoLog.Totals> totals = plugin.casinoLog().totals();
        for (Map.Entry<String, CasinoLog.Totals> e : totals.entrySet()) {
            long house = e.getValue().staked - e.getValue().paid;
            bank.add(new String[]{e.getKey(), Msg.coins(e.getValue().rounds), (house >= 0 ? "+" : "") + Msg.coins(house)});
        }
        String jp = Msg.coins(plugin.casino().jackpot());
        show(p, overview(new Overview(isOpen(plugin), jp, plugin.jackpotDraw().nextDrawLabel(), plugin.jackpotDraw().participantCount(),
                counts, bank, plugin.casinoLog().jackpotsPaid() + " (" + Msg.coins(plugin.casinoLog().jackpotMoney()) + ")"), nav(plugin)));
    }

    private static void build(KubyPlugins plugin, Player p) {
        session(p).cat = null;
        show(p, build(tiles(k -> count(plugin, k)), isOpen(plugin), nav(plugin)));
    }

    private static void category(KubyPlugins plugin, Player p, String key, int page) {
        Kind k = kind(key);
        if (k == null) {
            build(plugin, p);
            return;
        }
        Session s = session(p);
        s.cat = key;
        List<Row> all = new ArrayList<>();
        List<Source> sources = k.sources().apply(plugin);
        for (int si = 0; si < sources.size(); si++) {
            Source src = sources.get(si);
            for (Placeable.Piece pc : src.p().pieces()) {
                TextColor col = src.color();
                String name = pc.name();
                if (src.p() instanceof de.kuby.kubyplugins.casino.BlackjackService bj) {
                    TableTier t = bj.tierOf(pc.id());
                    col = t == TableTier.ROT ? T_RED : t == TableTier.VIOLETT ? T_VIOLET : T_GREEN;
                }
                StringBuilder sub = new StringBuilder(Placeable.where(pc.at()));
                if (pc.at() != null && pc.at().getWorld() != null && !pc.at().getWorld().equals(p.getWorld())) sub.append(" (").append(pc.at().getWorld().getName()).append(")");
                sub.append(" · ").append(Math.round(pc.yaw())).append("°");
                if (!Double.isNaN(pc.size())) sub.append(" · Größe ").append(Placeable.short1(pc.size()));
                if (pc.info() != null && !pc.info().isEmpty()) sub.append(" · ").append(pc.info());
                all.add(new Row(name, col, sub.toString(), key + ":" + si + ":" + pc.id(), pc.busy()));
            }
        }
        List<Btn> place = new ArrayList<>(k.place());
        if (!k.settings().isEmpty()) place.add(new Btn("Einstellungen", KitData.Small.VIOLET, LIGHT, "kset:" + key, k.name() + ": Werte einstellen"));
        int per = perPage(place);
        int pages = Math.max(1, (all.size() + per - 1) / per), pg = Math.max(0, Math.min(page, pages - 1));
        show(p, category(new Cat(k.icon(), k.name(), k.desc(), place, all.subList(pg * per, Math.min(all.size(), (pg + 1) * per)), pg, pages, key,
                "Noch nichts aufgestellt. Oben „… hier“ drücken: es wird an deinem Standplatz bzw. Blickpunkt aufgebaut."), nav(plugin)));
    }

    private static void piece(KubyPlugins plugin, Player p) {
        Session s = session(p);
        Kind k = kind(s.cat);
        Source src = source(plugin, s);
        Placeable.Piece pc = src == null ? null : find(src, s.piece);
        if (k == null || pc == null) {
            if (k != null) category(plugin, p, k.key(), 0);
            else build(plugin, p);
            return;
        }
        TableTier tier = src.p() instanceof de.kuby.kubyplugins.casino.BlackjackService bj ? bj.tierOf(pc.id()) : null;
        String size = src.p().sizeStep() > 0 && !Double.isNaN(pc.size()) ? de.kuby.kubyplugins.ui.FineTune.label(pc.size()) : null;
        // Ort und Blick genau (zwei Nachkommastellen), damit auch 0,01-Schritte sichtbar sind
        String sub = de.kuby.kubyplugins.ui.FineTune.where(pc.at()) + " · Blick " + de.kuby.kubyplugins.ui.FineTune.label(pc.yaw()) + "°"
                + (pc.info() == null || pc.info().isEmpty() ? "" : " · " + pc.info());
        String hint = pc.busy() ? "Gerade in Benutzung: Verschieben geht erst danach." : k.hint();
        String name = pc.name() + (src.tier() != null && !pc.name().contains("High") && !pc.name().contains("Elite") && !src.tier().equals("Grün")
                ? " · " + src.tier() : "");
        show(p, piece(new PieceView(k.icon(), name, sub, s.step, false, size, tier, src.floor(), s.armed,
                s.cat, hint, src.p().variantName(pc.id()), s.turn, s.fine), nav(plugin)));
    }

    /**
     * „Genau eingeben“ (Feinsteuerung 13.12.2026): X, Y, Z, Blick und Größe als Zahlen, vorbefüllt mit den jetzigen
     * Werten. Übernommen wird der Unterschied zum jetzigen Stand (verschieben, drehen, Größe), danach die Teil-Seite.
     */
    private static void exact(KubyPlugins plugin, Player p) {
        Session s = session(p);
        Source src = source(plugin, s);
        Placeable.Piece pc = src == null ? null : find(src, s.piece);
        if (pc == null || pc.at() == null) {
            Msg.send(p, "<red>Nicht gefunden.");
            piece(plugin, p);
            return;
        }
        boolean sized = src.p().sizeStep() > 0 && !Double.isNaN(pc.size());
        Canvas head = base();
        head.box(0, 0, W, 40, KitData.Box.CV_HEAD);
        head.icon(10, 4, KitData.Icon.COMPASS, true);
        head.text(47, 9, Canvas.fit("Genau eingeben: " + pc.name(), true, W - 57), GOLD, true);
        head.text(47, 22, Canvas.fit("Blöcke mit Komma oder Punkt · Blick in Grad" + (sized ? " · Größe als Zahl" : ""), false, W - 57), GRAY, false);
        String id = s.piece;
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        DialogAction ok = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl) || !pl.hasPermission("kuby.admin")) return;
            String[] err = new String[1];
            de.kuby.kubyplugins.ui.FineTune.Values v = de.kuby.kubyplugins.ui.FineTune.read(response, sized, err);
            Session ss = session(pl);
            Source now = source(plugin, ss);
            Placeable.Piece cur = now == null || !id.equals(ss.piece) ? null : find(now, id);
            if (v == null || cur == null || cur.at() == null) {
                Sfx.play(plugin, pl, Sfx.Kind.ERROR);
                Msg.send(pl, "<red>" + (v == null ? Msg.escape(err[0]) : "Teil nicht mehr gefunden."));
                piece(plugin, pl);
                return;
            }
            double dx = v.x() - cur.at().getX(), dy = v.y() - cur.at().getY(), dz = v.z() - cur.at().getZ();
            float dyaw = Placeable.norm(v.yaw() - cur.yaw());
            String fail = null;
            if (Math.abs(dx) > 1e-6 || Math.abs(dy) > 1e-6 || Math.abs(dz) > 1e-6 || Math.abs(dyaw) > 1e-4) {
                fail = now.p().move(id, dx, dy, dz, dyaw);
            }
            if (fail == null && v.size() != null && Math.abs(v.size() - cur.size()) > 1e-6) fail = now.p().resize(id, v.size() - cur.size());
            if (fail != null) {
                Sfx.play(plugin, pl, Sfx.Kind.ERROR);
                Msg.send(pl, "<red>" + fail);
            } else {
                Sfx.play(plugin, pl, Sfx.Kind.SUCCESS);
            }
            piece(plugin, pl);
        }, once);
        DialogAction cancel = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) piece(plugin, pl);
        }, once);
        ActionButton yes = ActionButton.create(Msg.parse("<#F4D46A><b>Übernehmen</b>"), null, 150, ok);
        ActionButton no = ActionButton.create(Msg.parse("<#B0A6BE>‹ Zurück"), null, 150, cancel);
        UiDialog.open(p, UiDialog.dialog(p, head, de.kuby.kubyplugins.ui.FineTune.inputs(pc.at(), pc.yaw(), sized ? pc.size() : Double.NaN),
                List.of(yes, no), 2));
    }

    // ---------- Einstellungen ----------

    private static String value(KubyPlugins plugin, Setting st) {
        double v = plugin.getConfig().getDouble(st.path(), st.def());
        return switch (st.kind()) {
            case 1 -> new java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols.getInstance(Locale.GERMANY)).format(v * 100) + " %";
            case 2 -> new java.text.DecimalFormat("0.###", java.text.DecimalFormatSymbols.getInstance(Locale.GERMANY)).format(v);
            default -> Msg.coins(Math.round(v));
        };
    }

    private static List<SetRow> rows(KubyPlugins plugin, List<Setting> list, int from, int to) {
        List<SetRow> out = new ArrayList<>();
        for (int i = from; i < to; i++) {
            Setting st = list.get(i);
            boolean on = st.kind() == 3 && plugin.getConfig().getBoolean(st.path(), st.def() > 0);
            out.add(new SetRow(st.path(), st.label(), st.kind() == 3 ? "" : value(plugin, st), st.kind() == 3, on, st.hint()));
        }
        return out;
    }

    private static void general(KubyPlugins plugin, Player p, int page) {
        session(p).cat = null;
        int pages = Math.max(1, (GENERAL.size() + SET_PER - 1) / SET_PER), pg = Math.max(0, Math.min(page, pages - 1));
        show(p, settings(new SettingsView(KitData.Icon.COMPARATOR, "EINSTELLUNGEN", "Allgemein: Jackpot, Boni, Cashback, Goldene Zeit",
                rows(plugin, GENERAL, pg * SET_PER, Math.min(GENERAL.size(), (pg + 1) * SET_PER)), pg, pages, null, "einst:"), isOpen(plugin), nav(plugin)));
    }

    private static void kindSettings(KubyPlugins plugin, Player p, String key, int page) {
        Kind k = kind(key);
        if (k == null || k.settings().isEmpty()) {
            category(plugin, p, key, 0);
            return;
        }
        session(p).cat = key;
        int pages = Math.max(1, (k.settings().size() + SET_PER - 1) / SET_PER), pg = Math.max(0, Math.min(page, pages - 1));
        show(p, settings(new SettingsView(k.icon(), k.name() + " · Einstellungen", k.desc(),
                rows(plugin, k.settings(), pg * SET_PER, Math.min(k.settings().size(), (pg + 1) * SET_PER)), pg, pages, "kat:" + key,
                "kset:" + key + ":"), isOpen(plugin), nav(plugin)));
    }

    private static Setting settingOf(String path) {
        for (Setting s : GENERAL) if (s.path().equals(path)) return s;
        for (Kind k : KINDS) for (Setting s : k.settings()) if (s.path().equals(path)) return s;
        return null;
    }

    /** set:&lt;pfad&gt;:+|-|toggle|edit */
    private static void setting(KubyPlugins plugin, Player p, String arg) {
        int c = arg.lastIndexOf(':');
        if (c < 0) return;
        String path = arg.substring(0, c), op = arg.substring(c + 1);
        Setting st = settingOf(path);
        if (st == null) return;
        if (op.equals("edit")) {
            ask(plugin, p, st);
            return;
        }
        if (st.kind() == 3) {
            plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path, st.def() > 0));
        } else {
            double v = plugin.getConfig().getDouble(path, st.def()) + (op.equals("-") ? -st.step() : st.step());
            store(plugin, st, v);
        }
        plugin.saveConfig();
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        back(plugin, p, st);
    }

    private static void store(KubyPlugins plugin, Setting st, double v) {
        v = Math.max(st.min(), Math.min(st.max(), v));
        if (st.kind() == 0) plugin.getConfig().set(st.path(), Math.round(v));
        else plugin.getConfig().set(st.path(), Math.round(v * 100000.0) / 100000.0);
    }

    /** Nach einer Änderung zur Seite der Einstellung zurück. */
    private static void back(KubyPlugins plugin, Player p, Setting st) {
        int gi = GENERAL.indexOf(st);
        if (gi >= 0) {
            general(plugin, p, gi / SET_PER);
            return;
        }
        for (Kind k : KINDS) {
            int i = k.settings().indexOf(st);
            if (i >= 0) {
                kindSettings(plugin, p, k.key(), i / SET_PER);
                return;
            }
        }
    }

    private static void ask(KubyPlugins plugin, Player p, Setting st) {
        Canvas head = base();
        head.box(0, 0, W, 40, KitData.Box.CV_HEAD);
        head.icon(10, 4, KitData.Icon.NAME_TAG, true);
        head.text(47, 9, Canvas.fit(st.label(), true, W - 57), GOLD, true);
        String range = st.kind() == 1 ? "0 bis " + Placeable.short1(st.max() * 100) + " (Prozent)"
                : Placeable.short1(st.min()) + " bis " + Placeable.short1(st.max());
        head.text(47, 22, Canvas.fit("Jetzt " + value(plugin, st) + " · erlaubt " + range, false, W - 57), GRAY, false);
        String init = st.kind() == 1 ? Placeable.short1(plugin.getConfig().getDouble(st.path(), st.def()) * 100)
                : st.kind() == 0 ? String.valueOf(Math.round(plugin.getConfig().getDouble(st.path(), st.def())))
                : Placeable.short1(plugin.getConfig().getDouble(st.path(), st.def()));
        List<DialogInput> inputs = List.of(DialogInput.text("v", Msg.parse("<#B0A6BE>Neuer Wert")).width(300).maxLength(20).initial(init).build());
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        DialogAction ok = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl) || !pl.hasPermission("kuby.admin")) return;
            String raw = response.getText("v");
            try {
                double v = Double.parseDouble(raw.trim().replace(".", "").replace(',', '.').replace("%", "").replace("k", "000"));
                if (st.kind() == 1) v /= 100.0;
                store(plugin, st, v);
                plugin.saveConfig();
                Sfx.play(plugin, pl, Sfx.Kind.SUCCESS);
            } catch (NumberFormatException e) {
                Sfx.play(plugin, pl, Sfx.Kind.ERROR);
                Msg.send(pl, "<red>Keine Zahl: " + Msg.escape(raw));
            }
            back(plugin, pl, st);
        }, once);
        DialogAction cancel = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) back(plugin, pl, st);
        }, once);
        ActionButton yes = ActionButton.create(Msg.parse("<#F4D46A><b>Übernehmen</b>"), null, 150, ok);
        ActionButton no = ActionButton.create(Msg.parse("<#B0A6BE>‹ Zurück"), null, 150, cancel);
        Dialog d = UiDialog.dialog(p, head, inputs, List.of(yes, no), 2);
        UiDialog.open(p, d);
    }

    private static void log(KubyPlugins plugin, Player p, int page) {
        session(p).cat = null;
        List<String> all = plugin.casinoLog().recent();
        int pages = Math.max(1, (all.size() + LOG_PER - 1) / LOG_PER), pg = Math.max(0, Math.min(page, pages - 1));
        show(p, log(new ArrayList<>(all.subList(pg * LOG_PER, Math.min(all.size(), (pg + 1) * LOG_PER))), pg, pages, isOpen(plugin), nav(plugin)));
    }

    @SuppressWarnings("unused")
    private static final TextColor WHITE = NamedTextColor.WHITE;
}
