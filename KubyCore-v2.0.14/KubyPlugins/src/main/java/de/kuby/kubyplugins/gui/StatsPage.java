package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.service.League;
import de.kuby.kubyplugins.ui.Aurora;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.DuoUi;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.JewelUi.*;

/**
 * Statistik im SMP (Archiv „Kuby-Stats-Duo-RTP“ von ChatGPT Astra, 25.12.2026), nur Darstellung: Liga mit Fortschritt vor der
 * bewegten Burg, sechs Werte, unten Zurück, Trophäen, Vermögen und Casino. Daten und Wege kommen aus {@link StatsScreen}.
 */
public final class StatsPage {
    private StatsPage() {}

    /** own: eigenes Profil (Spielzeit und eigener Rang sind dann anklickbar). */
    public record View(String name, String status, boolean online, boolean own, long minutes, long kills, long deaths, int trophies,
                       long xp, long money, long votes, boolean motions) {}

    /** run: Befehl ohne Schrägstrich ausführen. */
    public static Canvas canvas(View v, Function<String, Consumer<Player>> run, Consumer<Player> close) {
        DuoUi u = new DuoUi("Statistik");
        u.plate(v.motions() ? "stats" : "stats_still", false);
        u.head("STATISTIK", close);
        int state = Math.min(REGULAR.width(de.kuby.kubyplugins.ui.Ui2.tr(v.status())), v.name().length() > 12 ? 76 : 90);
        int x = 53 + u.left(Canvas.lit(v.name()), 53, 33, 151 - state, STRONG, CREAM) + 6;
        u.art(v.online() ? "punkt_an" : "punkt_aus", x, 30, Canvas.Z_ICON);
        u.left(v.status(), x + 7, 33, state, REGULAR, v.online() ? GREEN : SOFT);
        u.text("Spielzeit", 279, 16, 67, SMALL, SOFT);
        String time = PlaytimeScreen.duration(v.minutes());
        u.text(SMALL.width(de.kuby.kubyplugins.ui.Ui2.tr(time)) <= 70 ? time : Msg.coins(v.minutes() / 60) + " Std.", 279, 27, 70, STRONG, CREAM);
        if (v.own()) u.hit(218, 9, 101, 27, "/spielzeit", run.apply("spielzeit"));

        league(u, v);
        u.hit(11, 45, 167, 90, tip(v), run.apply(v.own() ? "rank" : "ranking"));

        value(u, 0, "Kills", number(v.kills()), GREEN);
        value(u, 1, "Tode", number(v.deaths()), RED);
        value(u, 2, "K/D", String.format(Locale.GERMANY, "%,.2f", v.deaths() == 0 ? v.kills() : (double) v.kills() / v.deaths()), AQUA);
        value(u, 3, "Erfahrung", shorten(v.xp(), " XP"), GREEN);
        value(u, 4, "Guthaben", money(v.money()), GOLD);
        value(u, 5, "Votes", number(v.votes()), VIOLET);
        u.hit(124, 198, 112, 45, Msg.coins(v.money()) + " $", run.apply("baltop"));

        u.text("Zurück", 54.64, 263, 46, STRONG, WHITE);
        u.text("Trophäen", 143, 263, 61, STRONG, WHITE);
        u.text("Vermögen", 239.5, 263, 62, STRONG, CREAM);
        u.text("Casino", 323, 263, 45, STRONG, WHITE);
        Consumer<Player> back = run.apply("menu");
        u.hit(10, 252, 72, 27, "Zurück", back);
        u.hit(86, 252, 92, 27, "Trophäen-Rangliste", run.apply("ranking"));
        u.hit(182, 252, 93, 27, "Rangliste der reichsten Spieler", run.apply("baltop"));
        u.hit(279, 252, 71, 27, "Casino-Statistik", run.apply("casino stats"));
        u.canvas().markBack(back);
        if (v.motions()) {
            u.scene("stats_himmel", 4, 0);
            u.scene("stats_voegel", 5, 0);
            u.scene("stats", 21, 0);
            u.scene("stats_zauber");
        }
        return u.canvas();
    }

    private static void league(DuoUi u, View v) {
        League now = League.of(v.trophies()), next = now.next();
        int i = now.ordinal(), hue = DuoUi.league(i);
        u.art("wappen_" + i, 20, 54, Canvas.Z_ICON);
        u.left(I18n.ctx(now.label()).toUpperCase(Locale.ROOT), 76, 68, 99, TITLE, hue);
        u.left(Msg.coins(v.trophies()) + " Trophäen", 92, 90, 88, STRONG, CREAM);
        u.progress(i, next == null ? 1 : (v.trophies() - now.min()) / (double) (next.min() - now.min()), v.motions());
        u.left(next == null ? "Höchste Liga erreicht" : "Noch " + Msg.coins(next.min() - v.trophies()) + " bis " + next.label(),
                25, 126, 150, REGULAR, WHITE);
        if (v.motions()) u.scene("wappen_" + i);
    }

    private static String tip(View v) {
        League now = League.of(v.trophies()), next = now.next();
        return I18n.ctx(now.label()) + " · " + Msg.coins(v.trophies()) + (next == null ? "" : " / " + Msg.coins(next.min())) + " " + I18n.ctx("Trophäen");
    }

    private static void value(DuoUi u, int i, String label, String value, int rgb) {
        int x = new int[]{54, 167, 281}[i % 3], y = i < 3 ? 176 : 220;
        u.left(label, x, y - 8, 63, REGULAR, SOFT);
        Aurora.Face f = FEATURE.width(value) <= 64 ? FEATURE : FIGURE;
        u.left(value, x, y + 8, 64, f, rgb);
    }

    /** Ganze Zahl, sehr große gekürzt (12,35 Mio.), damit nie eine Stelle abgeschnitten wird. */
    private static String number(long v) {
        return shorten(v, "");
    }

    private static String money(long v) {
        return shorten(v, " $");
    }

    private static String shorten(long v, String unit) {
        String full = Msg.coins(v) + unit;
        if (SMALL.width(full) <= 60) return full;
        double d = v;
        int i = 0;
        String[] big = {"Mio.", "Mrd.", "Bio.", "Brd."};
        for (d /= 1e6; d >= 1000 && i < big.length - 1; i++) d /= 1000;
        return (d < 100 ? String.format(Locale.GERMANY, "%.2f", Math.floor(d * 100) / 100) : Msg.coins((long) d)) + " " + big[i] + unit;
    }

    /** Beispiele für Selbsttest und Vorschau: die acht Zustände aus dem Archiv und Grenzwerte. */
    public static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        Object[][] all = {
                {"eigenes Profil", new View("Luca", "Online", true, true, 1605, 24, 12, 330, 26500, 65730, 19, true)},
                {"neu", new View("NeuSpieler", "Online", true, false, 3, 0, 0, 0, 0, 0, 0, true)},
                {"Silber", new View("MiroTV", "Online", true, false, 4000, 16, 0, 299, 15760, 138000, 15, true)},
                {"offline", new View("VioletFox", "Vor 3 Tagen online", false, false, 31321, 217, 64, 873, 84200, 15_200_000, 178, true)},
                {"Diamant", new View("Saphira", "Online", true, false, 44421, 390, 82, 1648, 92340, 1_045_600, 202, true)},
                {"Champion", new View("SkyLevi", "Online", true, false, 88940, 1420, 335, 2415, 550_122, 26_584_000, 360, true)},
                {"lange Werte", new View("MaximilianMC_123", "Vor 12 Tagen online", false, false, 1_234_567, 1_056_398, 141_433, 1_234_567,
                        123_456_789, 3_414_639_765L, 123_456, true)},
                {"nie online", new View("Nordwind", "Noch nie online", false, false, 0, 0, 0, 0, 0, 0, 0, true)},
                {"ohne Bewegungen", new View("Luca", "Online", true, true, 1605, 24, 12, 330, 26500, 65730, 19, false)},
                {"Grenzwerte", new View("WWWWWWWWWWWWWWWW", "Vor 999 Stunden online", false, true, 999_999_999L, 999_999_999L, 1, 999_999_999,
                        999_999_999_999L, 999_999_999_999_999L, 999_999_999L, true)}};
        for (Object[] s : all) reg.accept("Statistik SMP " + s[0], () -> canvas((View) s[1], c -> no, no));
    }
}
