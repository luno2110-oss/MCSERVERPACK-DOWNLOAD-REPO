package de.kuby.kubyplugins.hardcore;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.command.ModeSwitchCommand;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Hardcore SMP: Leben, Sperre, Streak und die Regeln auf einen Blick (/hardcore info). Mit Pack als Fenster, sonst im Chat.
 * Die Bausteine sind die vorhandenen (Kasten, Balken, Knopf); ein eigenes Design von Astra gibt es noch nicht.
 */
public final class HardcoreScreen {

    public static final int W = 300, HEIGHT = 272;
    private static final TextColor EMBER = TextColor.color(0xFF7A4A), ASH = TextColor.color(0xC09078), CREAM = TextColor.color(0xF2F6E8),
            GOLD = TextColor.color(0xF8D35A), GREEN = TextColor.color(0x7FE08A), RED = TextColor.color(0xFF7A7A),
            DARK = TextColor.color(0x1A1206), GONE = TextColor.color(0x4A3A36);

    /** rules: die Regeln in kurzen Zeilen; enter: Knopf „Betreten“ (null = keiner, z. B. schon im Modus). */
    public record Model(HardcoreService.View v, List<String> rules, boolean inMode, Consumer<Player> enter) {
    }

    private HardcoreScreen() {
    }

    public static void open(KubyPlugins plugin, Player p) {
        HardcoreService sv = plugin.hardcore();
        HardcoreService.View v = sv.view(p.getUniqueId());
        boolean inMode = ModeService.HARDCORE.equals(plugin.modes().modeOf(p.getUniqueId()));
        List<String> rules = rules(sv.cfg());
        if (!plugin.uiPack().active(p)) {
            chat(p, v, rules);
            return;
        }
        Consumer<Player> enter = inMode || v.banned() ? null : pl -> {
            UiDialog.close(pl);
            ModeSwitchCommand.go(plugin, pl, ModeService.HARDCORE);
        };
        UiDialog.show(p, canvas(new Model(v, rules, inMode, enter)), HEIGHT);
    }

    /** Die Regeln mit den eingestellten Werten. */
    public static List<String> rules(HardcoreRules.Cfg c) {
        String ban = HardcoreRules.span(c.banMillis());
        return List.of(
                c.lives() + " Leben je Woche, am Montag gibt es neue",
                "Jeder Tod sperrt dich " + ban + ", der letzte bis Montag",
                "Totems wirken nicht, dein Inventar fällt zu Boden",
                "Woche ohne Tod: Coins und XP, jede Woche mehr");
    }

    static String status(HardcoreService.View v) {
        return v.banned() ? "Gesperrt: noch " + HardcoreRules.span(v.banLeft()) : "Frei";
    }

    public static Canvas canvas(Model m) {
        HardcoreService.View v = m.v();
        Canvas c = new Canvas(W).heading("Hardcore SMP", EMBER);
        c.box(0, 0, W, 54, KitData.Box.EMBER);
        c.item(10, 11, Material.NETHERITE_SWORD, true, KitData.Icon.NETHERITE_SWORD);
        c.headline(50, 12, "Hardcore SMP", EMBER);
        c.text(50, 36, "Wenige Leben, echtes Risiko", ASH, false);

        // Leben und Sperre
        int y = 60;
        c.box(0, y, W, 50, KitData.Box.EMBER_CARD);
        c.text(12, y + 9, "Deine Leben", ASH, true);
        int shown = Math.min(v.maxLives(), 8);
        for (int i = 0; i < shown; i++) {
            c.icon(12 + i * 18, y + 23, KitData.Icon.P_HEART, false, i < v.lives() ? TextColor.color(0xFFFFFF) : GONE);
        }
        c.text(12 + shown * 18 + 6, y + 27, v.lives() + " von " + v.maxLives(), v.lives() > 0 ? CREAM : RED, true);
        c.textRight(W - 12, y + 9, "Zutritt", ASH, true);
        c.textRight(W - 12, y + 27, Canvas.fit(status(v), true, 130), v.banned() ? RED : GREEN, true);

        // Woche, Streak und Belohnung
        y += 54;
        c.box(0, y, W, 66, KitData.Box.EMBER_CARD);
        c.text(12, y + 9, "Diese Woche", ASH, true);
        c.textRight(W - 12, y + 9, Canvas.fit("Streak " + v.streak() + " · Rekord " + v.best(), true, 150), GOLD, true);
        int min = Math.min(v.minutes(), v.minMinutes());
        c.bar(12, y + 23, W - 24, v.minMinutes() <= 0 ? 1 : (double) min / v.minMinutes(), v.onTrack() ? KitData.Fill.GREEN : KitData.Fill.RED);
        String played = v.lives() < v.maxLives() ? "Diese Woche gab es einen Tod: keine Belohnung"
                : v.onTrack() ? "Genug gespielt, jetzt bis Montag überleben"
                : "Gespielt: " + min + " von " + v.minMinutes() + " Min für die Belohnung";
        c.text(12, y + 35, Canvas.fit(played, false, W - 24), v.onTrack() ? GREEN : CREAM, false);
        c.text(12, y + 48, Canvas.fit("Belohnung mal " + v.nextMultiplier() + ": " + Msg.coins(v.nextCoins()) + " Coins und " + Canvas.num(v.nextXp()) + " XP",
                false, W - 24), GOLD, false);

        // Regeln
        y += 70;
        c.box(0, y, W, 62, KitData.Box.EMBER_CARD);
        int ly = y + 9;
        for (String line : m.rules()) {
            c.text(12, ly, Canvas.fit("· " + line, false, W - 24), CREAM, false);
            ly += 12;
        }

        y += 66;
        if (m.enter() != null) {
            c.button(0, y, W, KitData.Button.GOLD, "Hardcore SMP betreten", DARK, true);
            c.action(0, y, W, 22, m.enter(), "Hardcore SMP betreten");
        } else {
            c.button(0, y, W, KitData.Button.DARK, m.inMode() ? "Neue Woche in " + HardcoreRules.span(v.weekLeft()) : Canvas.fit(status(v), true, W - 24),
                    ASH, true);
        }
        return c;
    }

    /** Ohne Pack (und für Bedrock ohne Fenster): dieselben Angaben im Chat. */
    private static void chat(Player p, HardcoreService.View v, List<String> rules) {
        Msg.send(p, HardcoreService.TAG + "<gray>Leben: <white>" + v.lives() + " von " + v.maxLives() + "</white> · Zutritt: "
                + (v.banned() ? "<red>" : "<green>") + status(v));
        Msg.send(p, "<gray>Streak: <white>" + v.streak() + "</white> (Rekord " + v.best() + ") · gespielt: <white>" + v.minutes() + " von "
                + v.minMinutes() + " Min</white> · neue Woche in <white>" + HardcoreRules.span(v.weekLeft()));
        Msg.send(p, "<gray>Belohnung für diese Woche ohne Tod: <gold>" + Msg.coins(v.nextCoins()) + " Coins und " + Canvas.num(v.nextXp())
                + " XP</gold> (mal " + v.nextMultiplier() + ")");
        for (String line : rules) Msg.send(p, "<dark_gray>· <gray>" + line);
    }

    /** Beispiele für den SELFTEST: frei, gesperrt, mit langen Werten. */
    public static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        List<String> rules = List.of("3 Leben je Woche, am Montag gibt es neue", "Jeder Tod sperrt dich 1 Std, der letzte bis Montag",
                "Totems wirken nicht, dein Inventar fällt zu Boden", "Woche ohne Tod: Coins und XP, jede Woche mehr");
        reg.accept("Hardcore frei", () -> canvas(new Model(new HardcoreService.View(3, 3, 0, 2, 5, 45, 120, false, 3, 7500, 1500,
                3 * 86_400_000L, 5, 1), rules, false, no)));
        reg.accept("Hardcore im Modus", () -> canvas(new Model(new HardcoreService.View(3, 3, 0, 0, 0, 130, 120, true, 1, 2500, 500,
                86_400_000L, 0, 0), rules, true, null)));
        reg.accept("Hardcore gesperrt", () -> canvas(new Model(new HardcoreService.View(0, 3, 6 * 86_400_000L + 7_200_000L, 0, 12, 300, 120,
                false, 1, 2500, 500, 6 * 86_400_000L + 7_200_000L, 12, 40), rules, false, null)));
        String w = "W".repeat(60);
        reg.accept("Hardcore lange Werte", () -> canvas(new Model(new HardcoreService.View(20, 20, 0, 9999, 9999, 99_999, 99_999, true, 9999,
                999_999_999_999L, 999_999_999_999L, 7 * 86_400_000L, 9999, 9999), List.of(w, w, w, w), false, no)));
    }
}
