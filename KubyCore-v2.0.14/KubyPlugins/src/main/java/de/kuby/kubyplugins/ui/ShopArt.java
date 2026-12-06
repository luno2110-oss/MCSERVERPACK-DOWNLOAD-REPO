package de.kuby.kubyplugins.ui;

import java.util.List;
import java.util.Locale;

/**
 * Shop-Bilder aus dem GPT-Icon-Bogen (tools/assets/gpt_icons, Sprites GI_*) und die Wahl des besten
 * Preis-Leistungs-Angebots (bekommt den Neon-Rahmen).
 * <ul>
 *   <li>Geld in Stufen: Goldmünzen, Goldbarren, Goldsack, Goldlore</li>
 *   <li>Juwelen in Stufen: Juwel, Edelsteine, Juwelenbeutel, Juwelenlore</li>
 *   <li>Booster: Tränke (XP grün, XP x3 violett, Verkauf blau, Verkauf x2 rot, Cashback gelbgrün)</li>
 * </ul>
 */
public final class ShopArt {
    private ShopArt() {}

    private static final String[] MONEY = {"GI_MUENZEN", "GI_BARREN_GOLD", "GI_BEUTEL_GOLD", "GI_LORE_GOLD"};
    private static final String[] JEWELS = {"JS_EMERALD", "GI_EDELSTEIN_GRUEN", "GI_BEUTEL_GRUEN", "GI_LORE_JUWEL"};

    /** Sprite nach Namen oder null (fehlt im Pack). */
    public static KitData.Sprite sprite(String name) {
        try {
            return KitData.Sprite.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Stufe 0 bis n-1 einer Menge unter allen Mengen derselben Art (kleinste = 0, ab der vierten die größte). */
    public static int tier(long amount, List<Long> all) {
        int below = 0;
        for (long a : all) if (a < amount) below++;
        return Math.min(3, below);
    }

    public static KitData.Sprite money(int tier) {
        return sprite(MONEY[Math.max(0, Math.min(3, tier))]);
    }

    public static KitData.Sprite jewels(int tier) {
        return sprite(JEWELS[Math.max(0, Math.min(3, tier))]);
    }

    /** Booster-Wert wie "xp:2:30", "sell:1.5:30", "cashback:3:60", mehrere mit +. */
    public static KitData.Sprite booster(String value) {
        String v = value == null ? "" : value.toLowerCase(Locale.ROOT);
        if (v.contains("+")) return sprite("GI_TRANK_VIOLETT");
        String[] p = v.split(":");
        double f = 2;
        try {
            if (p.length > 1) f = Double.parseDouble(p[1]);
        } catch (NumberFormatException ignored) {
            // Standard
        }
        return switch (p[0]) {
            case "xp" -> sprite(f >= 3 ? "GI_TRANK_VIOLETT" : "GI_TRANK_GRUEN");
            case "sell" -> sprite(f >= 2 ? "GI_TRANK_ROT" : "GI_TRANK_BLAU");
            case "cashback" -> sprite(f >= 3 ? "GI_TRANK_VIOLETT" : "GI_TRANK_GRUEN");
            default -> sprite("GI_TRANK_BLAU");
        };
    }

    /**
     * Bestes Preis-Leistungs-Verhältnis: Index des Angebots mit dem höchsten Wert je Preis (value / price), aber nur,
     * wenn es mindestens 2 vergleichbare Angebote gibt und das beste spürbar (mehr als 1 %) vor dem zweiten liegt.
     * Sonst -1 (kein Neon). value 0 oder price 0 zählt nicht mit.
     */
    public static int bestValue(List<long[]> valueAndPrice) {
        int best = -1, count = 0;
        double bestR = 0, second = 0;
        for (int i = 0; i < valueAndPrice.size(); i++) {
            long[] vp = valueAndPrice.get(i);
            if (vp == null || vp[0] <= 0 || vp[1] <= 0) continue;
            count++;
            double r = (double) vp[0] / vp[1];
            if (r > bestR) {
                second = bestR;
                bestR = r;
                best = i;
            } else if (r > second) {
                second = r;
            }
        }
        if (count < 2 || bestR <= second * 1.01) return -1;
        return best;
    }
}
