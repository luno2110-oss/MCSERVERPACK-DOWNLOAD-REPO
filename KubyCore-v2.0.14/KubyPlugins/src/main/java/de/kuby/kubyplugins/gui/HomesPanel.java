package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.ui.Aurora;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Homes-Seite in der UI 2.0 (Archiv „Kuby-Homes“, ChatGPT 22.12.2026): 360 × 288 GUI-Pixel. {@link HomesLayout} ordnet
 * an, diese Klasse zeichnet die Ebenen mit den Pack-Grafiken (tools/build_ui2_menu.py) und hängt die echten Klicks aus
 * {@link HomesScreen.View} an. Rahmen, Schließen-Feld und Schrift teilt sie sich mit dem Hauptmenü ({@link MenuPanel}).
 */
public final class HomesPanel {
    private HomesPanel() {}

    /** Grafiken, die es schon vom Hauptmenü gibt (bytegleich). */
    private static final Set<String> SHARED = Set.of("rahmen", "schliessen", "ui_schliessen");

    public static Canvas render(HomesScreen.View v) {
        List<HomesLayout.Entry> entries = new ArrayList<>();
        for (HomesScreen.Home h : v.homes())
            entries.add(new HomesLayout.Entry(h.name(), I18n.ctx(h.world()), h.x(), h.y(), h.z(), h.armed(), h.rename() != null));
        HomesLayout.Result r = HomesLayout.build(
                new HomesLayout.View(entries, v.limit(), v.paging() == null ? 0 : v.paging().page(),
                        v.buy() == null ? null : I18n.ctx(v.buy()), v.info().stream().map(I18n::ctx).toList()),
                (face, s) -> Aurora.Face.valueOf(face).width(Aurora.letters(s)), HomesPanel::tr);

        Canvas c = new Canvas(Aurora.WIDTH).heading("Homes", TextColor.color(0xF2C84A));
        for (HomesLayout.Draw d : r.layers()) {
            if (d instanceof HomesLayout.Png g) image(c, g);
            else if (d instanceof HomesLayout.Text t) text(c, t);
        }
        for (HomesLayout.Hit h : r.hits()) c.auroraHit(h.x(), h.y(), h.w(), h.h(), click(v, h), h.tip());
        return c;
    }

    /** „Freier Platz“ heißt im Casino „Free seat“, hier ist es ein Home-Platz. */
    private static String tr(String s) {
        return I18n.context() && s.equals("Freier Platz") ? "Free slot" : I18n.ctx(s);
    }

    private static Consumer<Player> click(HomesScreen.View v, HomesLayout.Hit h) {
        return switch (h.action()) {
            case CLOSE -> UiDialog::close;
            case ADD -> v.add();
            case BUY -> v.buyClick();
            case TELEPORT -> v.homes().get(h.index()).teleport();
            case RENAME -> v.homes().get(h.index()).rename();
            case DELETE, CONFIRM_DELETE -> v.homes().get(h.index()).delete();
            case PAGE -> v.paging() == null || v.paging().goTo() == null ? null : v.paging().goTo().apply(h.index());
        };
    }

    /** Bilder ohne eigenen Klick: die Klickreihen decken ihre Fläche ganz ab. */
    private static void image(Canvas c, HomesLayout.Png g) {
        if (g.asset().equals("rahmen")) {
            c.ui2Frame();
            return;
        }
        int z = switch (g.asset()) {
            case "home", "home_rot", "frei", "neu", "neu_breit", "kaufen", "meer", "fassung", "pfeil", "aus", "schliessen" -> Canvas.Z_BUTTON;
            case "edit", "loeschen", "sicher" -> Canvas.Z_FILL;
            default -> Canvas.Z_ICON;
        };
        // Haus, „Mehr Homes“ und Flasche bewegen sich (tools/assets/ui2/homes/licht), alle anderen Bilder stehen still
        c.ui2Lit(g.x(), g.y(), SHARED.contains(g.asset()) ? g.asset() : "homes/" + g.asset(), z, false, 0);
    }

    private static void text(Canvas c, HomesLayout.Text t) {
        Aurora.Face f = Aurora.Face.valueOf(t.face());
        String s = Aurora.letters(t.value());
        int w = f.width(s), top = t.y() - f.asc;
        if (t.x() < 0 || t.x() + w > Aurora.WIDTH + 1 || top < 0 || top + f.cell > Aurora.HEIGHT)
            throw new IllegalArgumentException("Text außerhalb: " + t.id() + " " + s);
        if (!s.isEmpty()) c.auroraLabel(t.x(), top, w, f.cell, f.encode(s), s, TextColor.color(t.rgb()));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Testansicht (Selbsttest und /kubytest homes2): Daten des Referenzbilds, 9 von 30 Plätzen
    // ---------------------------------------------------------------------------------------------------------------

    /** Klick in der Testansicht: nur Nachricht und Zeile im Server-Log, danach wieder die Seite zeigen. */
    private static Consumer<Player> logged(String what, int page, int armed) {
        return p -> {
            p.sendMessage(net.kyori.adventure.text.Component.text("UI 2.0 Testklick: " + what,
                    net.kyori.adventure.text.format.NamedTextColor.GRAY));
            org.bukkit.Bukkit.getLogger().info("[UI2-Homes] Klick " + p.getName() + ": " + what);
            showTest(p, page, armed);
        };
    }

    /** armed: Index des Homes, dessen Löschen nachgefragt wird (-1 = keins). */
    public static void showTest(Player p, int page, int armed) {
        HomesScreen.View v = testView(page, armed, pg -> pl -> showTest(pl, pg, armed));
        UiDialog.show(p, I18n.as(p, () -> render(v)), 288);
    }

    public static HomesScreen.View testView(int page, int armed, java.util.function.IntFunction<Consumer<Player>> go) {
        Object[][] data = {{"Basis", "Oberwelt", 120, 64, -340}, {"Farm", "Oberwelt", -812, 71, 455}, {"Nether", "Nether", 88, 70, 12},
                {"Mine", "Oberwelt", 301, 12, 77}, {"EndFarm", "End", 1004, 62, -18}, {"Dorf", "Oberwelt", -2210, 68, 903},
                {"home1", "Oberwelt", 182469, 63, 206968}, {"FakeStash", "Oberwelt", 984415, -22, 533627}, {"Raid", "Oberwelt", 895761, 183, 915494}};
        List<HomesScreen.Home> homes = new ArrayList<>();
        for (int i = 0; i < data.length; i++) {
            Object[] d = data[i];
            homes.add(new HomesScreen.Home((String) d[0], (String) d[1], (int) d[2], (int) d[3], (int) d[4], i == armed,
                    logged("Teleport " + d[0], page, -1), logged((i == armed ? "Löschen bestätigt " : "Löschen ") + d[0], page, i == armed ? -1 : i),
                    logged("Umbenennen " + d[0], page, -1)));
        }
        return new HomesScreen.View(homes, 30, logged("Neues Home", page, -1), "Platz kaufen · 1.500 XP", logged("Platz kaufen", page, -1),
                List.of("Grundplätze: 1 · Voten: +1 · /verify mit Discord: +3", "Ränge: bis 30 Plätze · gekauft: 2 / 3"),
                new Canvas.Paging(page, go));
    }
}
