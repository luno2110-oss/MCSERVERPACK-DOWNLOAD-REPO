package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.ui.Aurora;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.MenuArt;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;

/**
 * Hauptmenü im SMP in der UI 2.0 (Archiv „Kuby-Menu-Test“, ChatGPT 22.12.2026): 360 × 288 GUI-Pixel, Ursprung links
 * oben im Panel, Grafiken in dreifacher Dichte (tools/assets/ui2/menu, Pack: tools/build_ui2_menu.py).
 *
 * <p>Inhalt bleibt dynamisch aus {@link MainScreen.View}: Spieler, Modus, Guthaben, Schnellzugriffe, Reiter mit ihren
 * Einträgen (Reihenfolge, Berechtigungen, Tooltips, Klicks), Hinweise und Fußleiste. Raster: bis zu fünf Karten je
 * Reihe, höchstens zehn je Seite; bei mehr als fünf Einträgen zwei Reihen (die obere bekommt bei ungerader Zahl den
 * zusätzlichen). Die anderen Modi behalten bis zu eigener Gestaltung das bisherige Menü ({@link MainScreen#canvas}).
 */
public final class MenuPanel {
    private MenuPanel() {}

    /** Karten je Seite in diesem Raster. */
    public static final int PER_PAGE = 10;

    private static final int NAME = 0xc5cfe3, COINS = 0xffde69, JEWELS = 0x70ffa1, CREAM = 0xfff5dc, TILE = 0xfffeff,
            TAB_ON = 0xffde69, TAB_OFF = 0xc5cfe3;
    /** Rechte Kante der Beträge und verfügbare Breite (Archiv: beide enden bei x = 321, 74 GUI-Einheiten Platz). */
    private static final int AMOUNT_END = 321, AMOUNT_MAX = 74;

    /** Bild je Eintrag (stabiler deutscher Name, nicht der übersetzte Text). */
    public static String asset(String name) {
        return switch (name) {
            case "Spawner" -> "spawner";
            case "Quests" -> "quests";
            case "Stats" -> "stats";
            case "Duelle" -> "duelle";
            case "Turnier" -> "turnier";
            case "Trophäen" -> "trophaeen";
            case "Versicherung" -> "versicherung";
            case "Battlepass" -> "battlepass";
            case "Duo-RTP" -> "duo_rtp";
            case "Shop" -> "shop";
            case "Markt" -> "markt";
            case "Wirtschaft" -> "wirtschaft";
            case "Bank" -> "wirtschaft";   // bis es ein eigenes Bild gibt
            case "Börse" -> "boerse";
            case "XP-Shop" -> "xp_shop";
            case "Täglich" -> "taeglich";
            case "Team" -> "team";
            case "Tagespot" -> "tagespot";
            case "Freunde" -> "freunde";
            case "Glücksrad" -> "gluecksrad";
            case "Spielzeit" -> "spielzeit";
            case "Titel" -> "titel";
            case "Kits" -> "kits";
            case "Kosmetik" -> "kosmetik";
            case "Statistik" -> "statistik";
            case "Cookie Clicker" -> "cookie_clicker";
            case "Erfolge" -> "erfolge";
            // Schnellzugriff und Fußleiste
            case "Spawn" -> "spawn";
            case "Wildnis" -> "wildnis";
            case "Homes" -> "homes";
            case "Enderchest" -> "enderchest";
            case "Guide" -> "guide";
            case "Regeln" -> "regeln";
            case "Support" -> "support";
            case "Einstellungen" -> "einstellungen";
            default -> null;
        };
    }

    /** Passt die Ansicht in dieses Raster (drei Reiter, je vier Schnellzugriffe und Fußleisten-Knöpfe)? */
    public static boolean fits(MainScreen.View v) {
        return v.sections().size() == 3 && v.quick().size() == 4 && v.footer().size() == 4;
    }

    /** Reiter (auch leere: „Alltag · 0“ mit leerem Raster). */
    private static List<MainScreen.Section> sections(MainScreen.View v) {
        return v.sections();
    }

    private static String tr(String s) {
        return Aurora.letters(I18n.ctx(s));
    }

    public static Canvas render(MainScreen.View v) {
        return render(v, Map.of());
    }

    /** extra: zusätzliche Bilder je Name (nur für die Testansichten, z. B. „Test 11“ mit Pokal). */
    public static Canvas render(MainScreen.View v, Map<String, String> extra) {
        Canvas c = new Canvas(Aurora.WIDTH).heading(I18n.ctx("Hauptmenü"), TextColor.color(0xF2C84A));
        c.ui2Lit(0, 0, "rahmen", -1, false, 0);
        header(c, v);
        row(c, 54, v.quick());
        tabs(c, v, extra);
        row(c, 249, v.footer());
        return c;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Text: Face wählen (größte, die passt), unten bündig zur Zeile der bevorzugten Schrift
    // ---------------------------------------------------------------------------------------------------------------

    private record Fit(Aurora.Face face, String text, int width) {}

    private static Fit fit(String text, Aurora.Face first, int max) {
        String s = text;
        List<Aurora.Face> faces = first == LABEL ? List.of(LABEL, COMPACT, SMALL) : List.of(first, COMPACT, SMALL);
        for (Aurora.Face f : faces) if (f.width(s) <= max) return new Fit(f, s, f.width(s));
        Aurora.Face f = SMALL;
        while (!s.isEmpty() && f.width(s + "…") > max) s = s.substring(0, s.length() - 1);
        s = s.stripTrailing() + "…";
        return new Fit(f, s, f.width(s));
    }

    /** Text mit linker Kante x; bottom = Unterkante der Zeichenzelle (FIGURE/LABEL: y + 12). */
    private static void put(Canvas c, int x, int bottom, Fit f, int rgb) {
        int top = bottom - f.face().cell;
        if (x < 0 || x + f.width() > Aurora.WIDTH + 1 || top < 0)
            throw new IllegalArgumentException("Text außerhalb: " + f.text());
        c.auroraLabel(x, top, f.width(), f.face().cell, f.face().encode(f.text()), f.text(), TextColor.color(rgb));
    }

    /** Mittig um center (gleiche Regel wie Aurora.place: Start = Mitte − (Breite − 1) / 2). */
    private static void center(Canvas c, int center, int bottom, Fit f, int rgb) {
        put(c, center - (f.width() - 1) / 2, bottom, f, rgb);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Kopf: Bild, Titel (de/en aus zwei Hälften), Spieler · Modus, Coins und Juwelen, Schließen
    // ---------------------------------------------------------------------------------------------------------------

    private static void header(Canvas c, MainScreen.View v) {
        c.ui2Lit(18, 8, "schwerter", Canvas.Z_ICON, true, 0);
        String lang = I18n.context() ? "en" : "de";
        c.ui2Art(66, 11, "titel_" + lang + "_0", Canvas.Z_ICON);
        c.ui2Art(132, 11, "titel_" + lang + "_1", Canvas.Z_ICON);
        put(c, 68, 47, fit(Aurora.letters(v.player()) + " · " + tr(v.mode()), LABEL, 155), NAME);
        c.ui2Art(229, 11, "gold", Canvas.Z_ICON);
        c.ui2Art(232, 30, "juwelen", Canvas.Z_ICON);
        amount(c, 26, v.coins(), COINS, "Coins");
        amount(c, 44, v.jewels(), JEWELS, "Juwelen");
        c.ui2Art(323, 14, "schliessen", Canvas.Z_BUTTON);
        c.ui2Art(331, 21, "ui_schliessen", Canvas.Z_ICON);
        c.auroraHit(326, 18, 20, 18, UiDialog::close, I18n.ctx("Schließen"));
    }

    /** Betrag rechtsbündig bis x = 321: FIGURE, dann COMPACT, SMALL, sonst kurz (1,2 Mrd.) mit vollem Betrag im Tooltip. */
    private static void amount(Canvas c, int bottom, long value, int rgb, String what) {
        String full = num(value);
        Fit f = null;
        for (Aurora.Face face : List.of(FIGURE, COMPACT, SMALL)) {
            if (face.width(full) <= AMOUNT_MAX) {
                f = new Fit(face, full, face.width(full));
                break;
            }
        }
        if (f == null) {
            String s = shortNum(value);
            f = fit(s, FIGURE, AMOUNT_MAX);
            c.action(AMOUNT_END - f.width(), bottom - 12, f.width(), 12, null, I18n.ctx(what) + " · " + full);
        }
        put(c, AMOUNT_END - f.width(), bottom, f, rgb);
    }

    static String num(long n) {
        return String.format(Locale.GERMANY, "%,d", n);
    }

    private static String shortNum(long n) {
        String[] scales = {"", "k", "M", "Mrd.", "Bio.", "Brd.", "Tr."};
        double a = n;
        int i = 0;
        while (Math.abs(a) >= 1000 && i < scales.length - 1) {
            a /= 1000;
            i++;
        }
        return String.format(Locale.GERMANY, Math.abs(a) >= 100 ? "%.0f %s" : "%.1f %s", a, scales[i]).trim();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Schnellzugriff (y = 54) und Fußleiste (y = 249): vier Tasten zu 88 × 29 im Abstand von 86
    // ---------------------------------------------------------------------------------------------------------------

    private static void row(Canvas c, int y, List<MainScreen.Quick> qs) {
        for (int i = 0; i < qs.size() && i < 4; i++) {
            MainScreen.Quick q = qs.get(i);
            int bx = 7 + 86 * i;
            c.ui2Art(bx, y, "taste", Canvas.Z_BUTTON);
            String name = asset(q.label());
            MenuArt.Art icon = name == null ? null : MenuArt.get(name);
            int iw = icon != null ? icon.w() : 16;
            // Bild und Text als Gruppe mittig; Abstand 3, bei knappem Platz 1, sonst schmalere Schrift
            String label = tr(q.label());
            Fit f = null;
            int gap = 3;
            for (Aurora.Face face : List.of(FIGURE, COMPACT, SMALL)) {
                int w = face.width(label);
                if (iw + 3 + w <= 77) {
                    f = new Fit(face, label, w);
                    gap = 3;
                    break;
                }
                if (iw + 1 + w <= 78) {
                    f = new Fit(face, label, w);
                    gap = 1;
                    break;
                }
            }
            if (f == null) {
                f = fit(label, SMALL, 78 - iw - 1);
                gap = 1;
            }
            int center = bx + 44;
            int start = Math.floorDiv(2 * center - (iw + gap + f.width()), 2);
            if (icon != null) c.ui2Lit(start, y + (29 - icon.h()) / 2, name, Canvas.Z_ICON, true, 0);
            else if (q.art() != null) c.sprite(start + (16 - q.art().width) / 2, y + 6 + (16 - q.art().height) / 2, q.art());
            else c.icon(start, y + 6, q.icon(), false);
            put(c, start + iw + gap, y + 21, f, CREAM);
            // Klickfläche 82 × 27 in der Taste, auf das 9-px-Raster des Dialogs gelegt (Archiv: 54 bzw. 252)
            c.auroraHit(bx + 3, (y + 3) / 9 * 9, 82, 27, q.click(), label);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Reiter, Blättern und Karten
    // ---------------------------------------------------------------------------------------------------------------

    private static void tabs(Canvas c, MainScreen.View v, Map<String, String> extra) {
        List<MainScreen.Section> secs = sections(v);
        if (secs.isEmpty()) return;
        int tab = Math.max(0, Math.min(v.tab(), secs.size() - 1));
        MainScreen.Section cur = secs.get(tab);
        int pages = Canvas.pages(cur.tiles().size(), PER_PAGE);
        int page = Canvas.clampPage(v.page(), cur.tiles().size(), PER_PAGE);
        boolean pager = pages > 1;
        int tw = pager ? 94 : 114;
        c.ui2Art(6, 82, pager ? "tabs_kurz" : "tabs", Canvas.Z_BUTTON);
        for (int i = 0; i < secs.size() && i < 3; i++) {
            MainScreen.Section s = secs.get(i);
            int x0 = 9 + i * tw, mid = x0 + tw / 2;
            boolean on = i == tab;
            center(c, mid, 101, fit(tr(s.title()) + " · " + s.tiles().size(), FIGURE, tw - 10), on ? TAB_ON : TAB_OFF);
            if (on) {
                String mark = pager ? "marke_kurz" : "marke";
                c.ui2Lit(mid - MenuArt.get(mark).w() / 2, 98, mark, Canvas.Z_LINE, false, 0);
            } else {
                if (s.tiles().stream().anyMatch(MainScreen.Tile::alert)) c.ui2Lit(x0 + tw - 18, 81, "hinweis", Canvas.Z_LINE + 1, true, 0);
                if (v.go() != null) c.auroraHit(x0, 81, tw, 27, v.go().apply(i, 0), tr(s.title()));
            }
        }
        if (pager) {
            c.ui2Art(290, 82, "pager", Canvas.Z_BUTTON);
            center(c, 322, 101, fit((page + 1) + "/" + pages, LABEL, 30), CREAM);
            if (page > 0) {
                c.ui2Art(299, 89, "links", Canvas.Z_ICON);
                if (v.go() != null) c.auroraHit(293, 81, 18, 27, v.go().apply(tab, page - 1), I18n.ctx("Zurück"));
            }
            if (page < pages - 1) {
                c.ui2Art(338, 89, "rechts", Canvas.Z_ICON);
                if (v.go() != null) c.auroraHit(333, 81, 18, 27, v.go().apply(tab, page + 1), I18n.ctx("Weiter"));
            }
        }
        List<MainScreen.Tile> tiles = Canvas.slice(cur.tiles(), page, PER_PAGE);
        int n = tiles.size();
        int[] perRow = n <= 5 ? new int[]{n} : new int[]{(n + 1) / 2, n / 2};
        int k = 0;
        for (int r = 0; r < perRow.length; r++) {
            int count = perRow[r];
            int hx0 = 9 + Math.floorDiv((5 - count) * 69, 2), hy = 108 + 72 * r;
            for (int j = 0; j < count; j++, k++) card(c, tiles.get(k), hx0 + 69 * j, hy, extra, k);
        }
    }

    /** Karte: Klickfläche 66 × 63 bei (hx, hy), Grafik mit 3 px Schatten-Rand, Bild 58 × 47, Name darunter. slot: Platz auf der Seite. */
    private static void card(Canvas c, MainScreen.Tile t, int hx, int hy, Map<String, String> extra, int slot) {
        c.ui2Art(hx - 3, hy - 3, "karte", Canvas.Z_BUTTON);
        String name = extra.getOrDefault(t.name(), asset(t.name()));
        if (name != null && MenuArt.get(name) != null) c.ui2Lit(hx + 4, hy + 2, name, Canvas.Z_ICON, true, slot);
        else if (t.art() != null) c.sprite(hx + 33 - t.art().width / 2, hy + 26 - t.art().height / 2, t.art());
        else c.icon(hx + 17, hy + 10, t.icon(), true);
        String label = tr(t.name());
        Fit f = FIGURE.width(label) <= 62 ? new Fit(FIGURE, label, FIGURE.width(label)) : fit(label, COMPACT, 63);
        center(c, hx + 33, hy + 59, f, TILE);
        if (t.alert()) c.ui2Lit(hx + 48, hy + 1, "hinweis", Canvas.Z_LINE + 1, true, 0);
        c.auroraHit(hx, hy, 66, 63, t.click(), label + " · " + tr(t.desc()));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Testansichten (nur Selbsttest und /kubytest menu2): Daten der Referenzbilder des Archivs
    // ---------------------------------------------------------------------------------------------------------------

    /** Namen der acht Vergleichszustände (wie refs/*.png im Archiv). */
    public static final List<String> TESTS = List.of("SMP", "Alltag", "Fortschritt", "Alltag-Null", "Alltag-Lang",
            "Alltag-OhneHinweis", "Alltag-11-Seite1", "Alltag-11-Seite2");

    /** Zusätzliches Bild der Testdaten: „Test 11“ zeigt den Pokal. */
    public static final Map<String, String> TEST_ART = Map.of("Test 11", "trophaeen");

    /** Klick in der Testansicht: Nachricht an den Spieler und Zeile im Server-Log (Klick-Protokoll für den Vergleich). */
    private static Consumer<Player> logged(String what) {
        return p -> {
            p.sendMessage(net.kyori.adventure.text.Component.text("UI 2.0 Testklick: " + what,
                    net.kyori.adventure.text.format.NamedTextColor.GRAY));
            org.bukkit.Bukkit.getLogger().info("[UI2-Menü] Klick " + p.getName() + ": " + what);
        };
    }

    /** Testansicht im Spiel öffnen (/kubytest menu2): Reiter und Blättern wechseln innerhalb der Testdaten. */
    public static void showTest(Player p, String name, int tab, int page) {
        MainScreen.View base = testView(name, (t, pg) -> pl -> showTest(pl, name, t, pg));
        MainScreen.View v = tab < 0 ? base : base.at(tab, page);
        UiDialog.show(p, I18n.as(p, () -> render(v, TEST_ART)), 288);
    }

    public static MainScreen.View testView(String name, java.util.function.BiFunction<Integer, Integer, Consumer<Player>> go) {
        java.util.function.Function<String, MainScreen.Tile> t = s -> new MainScreen.Tile(s, "Testeintrag", de.kuby.kubyplugins.ui.KitData.Icon.STAR,
                null, logged(s), false);
        List<MainScreen.Tile> smp = new ArrayList<>();
        for (String s : List.of("Spawner", "Quests", "Stats", "Duelle", "Turnier", "Trophäen", "Versicherung", "Battlepass", "Duo-RTP"))
            smp.add(t.apply(s));
        List<MainScreen.Tile> daily = new ArrayList<>();
        for (String s : List.of("Shop", "Markt", "Wirtschaft", "Börse", "XP-Shop", "Täglich", "Team", "Tagespot", "Freunde"))
            daily.add(t.apply(s));
        daily.add(new MainScreen.Tile("Glücksrad", "Testeintrag", de.kuby.kubyplugins.ui.KitData.Icon.STAR, null, logged("Glücksrad"),
                !name.equals("Alltag-OhneHinweis")));
        if (name.startsWith("Alltag-11")) daily.add(t.apply("Test 11"));
        List<MainScreen.Tile> prog = new ArrayList<>();
        for (String s : List.of("Spielzeit", "Titel", "Kits", "Kosmetik", "Statistik", "Cookie Clicker", "Erfolge"))
            prog.add(t.apply(s));
        List<MainScreen.Section> secs = List.of(
                new MainScreen.Section("SMP", TextColor.color(0xFF7A6A), de.kuby.kubyplugins.ui.KitData.Box.RED, smp),
                new MainScreen.Section("Alltag", TextColor.color(0x64C0FF), de.kuby.kubyplugins.ui.KitData.Box.NAVY, daily),
                new MainScreen.Section("Fortschritt", TextColor.color(0xD08CFF), de.kuby.kubyplugins.ui.KitData.Box.PURPLE, prog));
        List<MainScreen.Quick> quick = new ArrayList<>();
        for (String s : List.of("Spawn", "Wildnis", "Homes", "Enderchest"))
            quick.add(new MainScreen.Quick(s, de.kuby.kubyplugins.ui.KitData.Icon.COMPASS, null, de.kuby.kubyplugins.ui.KitData.Button.DARK, logged(s)));
        List<MainScreen.Quick> footer = new ArrayList<>();
        for (String s : List.of("Guide", "Regeln", "Support", "Einstellungen"))
            footer.add(new MainScreen.Quick(s, de.kuby.kubyplugins.ui.KitData.Icon.COMPASS, null, de.kuby.kubyplugins.ui.KitData.Button.GOLD_LINE, logged(s)));
        boolean lang = name.equals("Alltag-Lang"), zero = name.equals("Alltag-Null");
        int tab = name.equals("SMP") ? 0 : name.equals("Fortschritt") ? 2 : 1;
        int page = name.equals("Alltag-11-Seite2") ? 1 : 0;
        return new MainScreen.View(lang ? "JustKuby_0123456" : "JustKuby", "SMP",
                zero ? 0 : lang ? 9_999_999_999L : 1_987_906_976L, zero ? 0 : lang ? 1_234_567L : 912L,
                quick, secs, footer, null, null, tab, page, go);
    }
}
