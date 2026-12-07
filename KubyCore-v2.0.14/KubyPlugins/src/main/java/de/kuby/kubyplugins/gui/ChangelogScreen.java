package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.Changelog;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Changelog-Fenster (07.12.) im Stil von /regeln: Kopf mit Buch, „NEU AUF KUBY“ und Datum, je Abschnitt ein farbiger
 * Kasten mit Punkten, unten Ältere / Alles klar! / Neuere. Ohne Pack: Text im Chat. Admin-Abschnitte (admin: true)
 * sehen nur Admins, rechts mit „Nur für Admins sichtbar“.
 */
public final class ChangelogScreen {

    private static final int W = 390, TEXT_RIGHT = 380, LINE = 10, ITEM = 12;
    private static final TextColor BODY = TextColor.color(0xD1D2D5), GRAY = TextColor.color(0x9FA1A7),
            NAV = TextColor.color(0xC0C4CB), ON = TextColor.color(0x201400), GOLD = TextColor.color(0xFCD45D);

    private record Look(KitData.Box box, TextColor color) {}

    private static Look look(String color) {
        return switch (color.toLowerCase(Locale.ROOT)) {
            case "rot" -> new Look(KitData.Box.RG_RED, TextColor.color(0xFC7986));
            case "gold" -> new Look(KitData.Box.RG_GOLD, GOLD);
            case "braun" -> new Look(KitData.Box.RG_BROWN, TextColor.color(0xEFB16A));
            case "grau" -> new Look(KitData.Box.RG_GRAY, NAV);
            case "lila" -> new Look(KitData.Box.RG_PURPLE, TextColor.color(0xCD89FC));
            case "blau" -> new Look(KitData.Box.RG_BLUE, TextColor.color(0x62CAFC));
            case "tuerkis", "türkis" -> new Look(KitData.Box.RG_TEAL, TextColor.color(0x6DE5D7));
            default -> new Look(KitData.Box.RG_GREEN, TextColor.color(0x6DE288));
        };
    }

    private final KubyPlugins plugin;

    public ChangelogScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    /** Version index (0 = neueste) als Fenster, ohne Pack im Chat. */
    public void show(Player p, int index) {
        List<Changelog.Version> vs = plugin.changelog().versions(p);
        if (vs.isEmpty()) {
            Msg.send(p, "<gray>Noch keine Neuigkeiten.");
            return;
        }
        int i = Math.max(0, Math.min(vs.size() - 1, index));
        if (!plugin.uiPack().active(p)) {
            chat(p, vs.get(i));
            return;
        }
        Consumer<Player> older = i + 1 < vs.size() ? pl -> show(pl, i + 1) : null;
        Consumer<Player> newer = i > 0 ? pl -> show(pl, i - 1) : null;
        UiDialog.show(p, page(vs.get(i), i, vs.size(), older, UiDialog::close, newer));
    }

    /** Ohne Pack: Kopf und Punkte im Chat. */
    public static void chat(Player p, Changelog.Version v) {
        Msg.send(p, "<#FCD45D><b>NEU AUF KUBY</b> <gray>" + v.date() + " · <white>" + v.title());
        for (Changelog.Section s : v.sections()) {
            Msg.send(p, "<#9FA1A7>" + s.name() + (s.admin() ? " <dark_gray>(nur für Admins)" : "") + ":");
            for (String pt : s.points()) Msg.send(p, "<dark_gray> • <white>" + pt);
        }
        Msg.send(p, "<dark_gray>Alle Versionen: <gray>/changelog");
    }

    /** older/newer null: Knopf fehlt. */
    public static Canvas page(Changelog.Version v, int index, int total, Consumer<Player> older,
                              Consumer<Player> close, Consumer<Player> newer) {
        Canvas c = new Canvas(W).heading("Neu auf Kuby", GOLD);
        c.box(0, 0, W, 52, KitData.Box.RG_GOLD);
        c.sprite(9, 12, KitData.Sprite.RG_BOOK);
        c.text(47, 16, "NEU AUF KUBY", GOLD, true);
        String sub = v.date() + (v.title().isEmpty() ? "" : " · " + v.title());
        c.text(47, 29, Canvas.fit(sub, false, 250), GRAY, false);
        String nr = index == 0 ? "Neueste Version" : "Version " + (total - index) + " von " + total;
        c.text(W - 10 - Canvas.width(nr, false), 16, nr, GRAY, false);

        int y = 54;
        for (Changelog.Section s : v.sections()) {
            Look lk = look(s.color());
            int ty = y + 10;
            c.text(10, ty, s.name().toUpperCase(Locale.GERMAN), lk.color(), true);
            if (s.admin()) {
                String tag = "Nur für Admins sichtbar";
                c.text(W - 10 - Canvas.width(tag, false), ty, tag, GRAY, false);
            }
            for (String pt : s.points()) {
                ty += ITEM + 2;
                bullet(c, 13, ty + 3, lk.color());
                List<String> lines = Canvas.wrap(pt, TEXT_RIGHT - 24);
                for (int i = 0; i < lines.size(); i++) {
                    c.text(24, ty, lines.get(i), BODY, false);
                    if (i + 1 < lines.size()) ty += LINE;
                }
            }
            int h = Math.max(16, ty - y + 15);
            c.box(0, y, W, h, lk.box());
            y += h + 5;
        }

        int ny = y - 1;
        if (older != null) {
            String t = "‹ Ältere";
            int w = Canvas.width(t, false) + 16;
            c.box(0, ny, w, 20, KitData.Box.RG_NAV);
            c.text(7, ny + 6, t, NAV, false);
            c.action(0, ny, w, 20, older, "Vorige Version");
        }
        c.box(154, ny, 82, 20, KitData.Box.RG_ALL_GOLD);
        c.textCenter(195, ny + 6, "Alles klar!", ON, true);
        c.action(154, ny, 82, 20, close, "Schließen");
        if (newer != null) {
            String t = "Neuere ›";
            int w = Canvas.width(t, false) + 16;
            c.box(W - w, ny, w, 20, KitData.Box.RG_NAV);
            c.text(W - w + 8, ny + 6, t, NAV, false);
            c.action(W - w, ny, w, 20, newer, "Nächste Version");
        }
        return c;
    }

    /** Aufzählungspunkt 3 x 2 px mit Schatten wie Schrift. */
    private static void bullet(Canvas c, int x, int y, TextColor color) {
        TextColor shadow = TextColor.color(color.red() / 4, color.green() / 4, color.blue() / 4);
        c.line(x + 1, y + 2, 3, shadow);
        c.line(x + 3, y + 1, 1, shadow);
        c.line(x, y, 3, color);
        c.line(x, y + 1, 3, color);
    }
}
