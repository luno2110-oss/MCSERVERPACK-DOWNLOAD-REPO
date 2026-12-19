package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Verkaufs-Bonus (/sellmulti) als eigenes Fenster (Wunsch Luca 14.12.2026: „Dem Sellmulti fehlt noch ein Custom UI
 * Menü“). Eigene Farbwelt Wiese/Moos (sonst von keinem Menü genutzt): großer Bonus in Prozent, Stufen-Balken, nächste
 * Stufe mit Preis, ein Rechenbeispiel mit echten Verkaufspreisen und Knöpfe Kaufen, Verkaufen, Preise.
 * Ohne Grafik-Pack bleibt die Truhe (SellMultiMenu).
 */
public final class SellMultiScreen {

    public static final int W = 390, HEIGHT = 236;

    static final TextColor GOLD = TextColor.color(0xF4D46A), GREEN = TextColor.color(0xB8F08A), GRAY = TextColor.color(0xB9C8AE),
            DIM = TextColor.color(0x8FA088), LIGHT = TextColor.color(0xEEF6E6), BTN_GRAY = TextColor.color(0x8E8A84),
            RED = TextColor.color(0xFF7A6A), CYAN = TextColor.color(0x8EE6E0);

    /**
     * level/max = Stufe, step = Bonus je Stufe (0.05), booster = laufender Verkaufs-Booster (1.0 = keiner), cost = Preis der
     * nächsten Stufe, money = Kontostand, examplePiece = Verkaufswert eines Eisenbarrens ohne Bonus.
     */
    public record View(int level, int max, double step, double booster, long cost, long money, double examplePiece) {
        double mult(int lvl) {
            return (1.0 + lvl * step) * booster;
        }

        boolean maxed() {
            return level >= max;
        }

        boolean affordable() {
            return !maxed() && money >= cost;
        }
    }

    public interface Actions {
        Consumer<Player> buy();

        Consumer<Player> sell();

        Consumer<Player> prices();

        Consumer<Player> back();
    }

    private SellMultiScreen() {
    }

    static String pct(double mult) {
        return "+" + Math.round((mult - 1.0) * 100) + "%";
    }

    static String times(double v) {
        return "×" + String.format(Locale.GERMANY, "%.2f", v);
    }

    public static Canvas canvas(View v, Actions a) {
        Canvas c = new Canvas(W).heading("Verkaufs-Bonus", TextColor.color(0x8BD650));
        c.box(0, 0, W, 51, KitData.Box.MEADOW);
        c.item(10, 10, Material.EMERALD, true, KitData.Icon.EMERALD);
        c.title(46, 11, "VERKAUFS-BONUS");
        c.text(47, 33, "Jede Stufe bringt +" + Math.round(v.step() * 100) + " % auf alles, was du verkaufst", GRAY, false);
        int bw = Canvas.width("‹ Zurück", true) + 14;
        c.smallButton(380 - bw, 9, bw, KitData.Small.GREEN, "‹ Zurück", LIGHT, true);
        c.action(380 - bw, 9, bw, 16, a.back(), "Zum Menü");

        // Dein Bonus: große Zahl links, Stufen-Balken rechts
        int y = 55;
        c.box(0, y, W, 66, KitData.Box.MOSS);
        c.text(10, y + 8, Canvas.caps("Dein Bonus"), GOLD, true);
        c.title(10, y + 26, pct(v.mult(v.level())), true, null);
        c.textRight(380, y + 8, List.of(Canvas.Span.of("Stufe ", GRAY), Canvas.Span.bold(v.level() + " / " + v.max(), LIGHT)));
        c.bar(150, y + 26, 230, v.max() <= 0 ? 1 : v.level() / (double) v.max(), KitData.Fill.GREEN);
        if (v.booster() > 1.0001) {
            c.text(150, y + 42, List.of(Canvas.Span.of("Booster aktiv: ", GRAY), Canvas.Span.bold(times(v.booster()), CYAN),
                    Canvas.Span.of(" (XP-Shop)", DIM)), 230);
        } else {
            c.text(150, y + 42, Canvas.fit("Noch mehr mit Booster (XP-Shop)", false, 230), DIM, false);
        }

        // Nächste Stufe
        y += 70;
        c.box(0, y, W, 44, KitData.Box.MOSS);
        c.text(10, y + 8, Canvas.caps("Nächste Stufe"), GOLD, true);
        if (v.maxed()) {
            c.text(10, y + 24, List.of(Canvas.Span.bold("Höchste Stufe erreicht", GREEN), Canvas.Span.of("  ·  du verkaufst mit ", GRAY),
                    Canvas.Span.bold(times(v.mult(v.level())), LIGHT)), W - 20);
        } else {
            c.text(10, y + 24, List.of(Canvas.Span.bold(pct(v.mult(v.level())), LIGHT), Canvas.Span.of("  ›  ", GRAY),
                    Canvas.Span.bold(pct(v.mult(v.level() + 1)), GREEN)), 160);
            c.textRight(380, y + 8, List.of(Canvas.Span.of("Kosten ", GRAY), Canvas.Span.bold(Msg.coins(v.cost()) + " $", GOLD)));
            c.textRight(380, y + 24, List.of(Canvas.Span.of("Du hast ", GRAY),
                    Canvas.Span.bold(Msg.coins(v.money()) + " $", v.affordable() ? LIGHT : RED)));
        }

        // Rechenbeispiel mit echten Preisen (64 Eisenbarren)
        y += 48;
        c.box(0, y, W, 30, KitData.Box.MOSS);
        c.item(8, y + 7, Material.IRON_INGOT, false, KitData.Icon.GOLD_INGOT);
        long now = (long) Math.floor(v.examplePiece() * 64 * v.mult(v.level()));
        if (v.maxed()) {
            c.text(30, y + 11, List.of(Canvas.Span.of("64 Eisenbarren bringen dir ", GRAY), Canvas.Span.bold(Msg.coins(now) + " $", GOLD)), W - 40);
        } else {
            long next = (long) Math.floor(v.examplePiece() * 64 * v.mult(v.level() + 1));
            c.text(30, y + 11, List.of(Canvas.Span.of("64 Eisenbarren: jetzt ", GRAY), Canvas.Span.bold(Msg.coins(now) + " $", LIGHT),
                    Canvas.Span.of(", danach ", GRAY), Canvas.Span.bold(Msg.coins(next) + " $", GREEN),
                    Canvas.Span.of(" (+" + Msg.coins(next - now) + " $)", DIM)), W - 40);
        }

        // Knöpfe: Kaufen (breit), Verkaufen, Preise
        y += 34;
        int gap = 4, wBuy = 170, wRest = (W - wBuy - 2 * gap) / 2;
        String buyLabel = v.maxed() ? "Höchste Stufe" : "Stufe kaufen · " + Msg.coins(v.cost()) + " $";
        if (v.affordable()) {
            c.smallButton(0, y, wBuy, KitData.Small.GREEN, buyLabel, LIGHT, true);
            c.action(0, y, wBuy, 16, a.buy(), "Stufe " + (v.level() + 1) + " für " + Msg.coins(v.cost()) + " $ kaufen");
        } else {
            c.smallButton(0, y, wBuy, KitData.Small.GOLD_GRAY, buyLabel, BTN_GRAY, true);
            c.action(0, y, wBuy, 16, null, v.maxed() ? "Mehr geht nicht" : "Dir fehlen " + Msg.coins(v.cost() - v.money()) + " $");
        }
        c.smallButton(wBuy + gap, y, wRest, KitData.Small.GOLD, "Verkaufen", TextColor.color(0xF2DA90), true);
        c.action(wBuy + gap, y, wRest, 16, a.sell(), "Items ins Fenster legen und verkaufen (/sell)");
        c.smallButton(wBuy + 2 * gap + wRest, y, wRest, KitData.Small.DARK, "Preise", LIGHT, true);
        c.action(wBuy + 2 * gap + wRest, y, wRest, 16, a.prices(), "Was deine Items wert sind (/worth)");
        return c;
    }

    /** Fenster öffnen; ohne Grafik-Pack die Truhe. */
    public static void open(KubyPlugins plugin, Player p) {
        if (!plugin.uiPack().active(p)) {
            new SellMultiMenu(plugin).open(p);
            return;
        }
        UUID id = p.getUniqueId();
        var sell = plugin.sell();
        View v = new View(sell.level(id), sell.maxLevel(), plugin.getConfig().getDouble("sellmulti.step", 0.05),
                plugin.booster().sellMultiplier(id), sell.upgradeCost(id), plugin.economy().balance(id), sell.pieceValue(Material.IRON_INGOT));
        UiDialog.show(p, canvas(v, new Actions() {
            @Override
            public Consumer<Player> buy() {
                return pl -> {
                    String err = plugin.sell().upgrade(pl.getUniqueId());
                    Sfx.play(plugin, pl, err == null ? Sfx.Kind.LEVEL_UP : Sfx.Kind.ERROR);
                    Msg.send(pl, err == null ? "<green>Verkaufs-Bonus erhöht!" : "<red>" + err);
                    open(plugin, pl);
                };
            }

            @Override
            public Consumer<Player> sell() {
                return pl -> pl.performCommand("sell");
            }

            @Override
            public Consumer<Player> prices() {
                return pl -> new WorthMenu(plugin).open(pl);
            }

            @Override
            public Consumer<Player> back() {
                return pl -> new MainScreen(plugin).open(pl);   // nicht das Truhen-Hauptmenü (Luca 19.12.2026)
            }
        }), HEIGHT);
    }

    /** Selbsttest: Anfang, mit Booster und wenig Geld, Höchststufe, riesige Zahlen. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Actions no = new Actions() {
            public Consumer<Player> buy() {
                return p -> { };
            }

            public Consumer<Player> sell() {
                return p -> { };
            }

            public Consumer<Player> prices() {
                return p -> { };
            }

            public Consumer<Player> back() {
                return p -> { };
            }
        };
        reg.accept("Verkaufs-Bonus Anfang", () -> canvas(new View(0, 10, 0.05, 1.0, 500, 800, 20), no));
        reg.accept("Verkaufs-Bonus Booster", () -> canvas(new View(4, 10, 0.05, 1.5, 2500, 300, 20), no));
        reg.accept("Verkaufs-Bonus Maximal", () -> canvas(new View(10, 10, 0.05, 1.0, 0, 5000, 20), no));
        reg.accept("Verkaufs-Bonus riesig", () -> canvas(new View(99, 100, 0.05, 2.5, 999_999_999, 9_999_999_999L, 99_999), no));
    }
}
