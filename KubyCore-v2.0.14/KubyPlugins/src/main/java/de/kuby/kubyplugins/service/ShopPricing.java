package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;

import java.util.ArrayList;
import java.util.List;

/**
 * Mengenrabatt der Schlüssel im Juwelenshop (Archiv „Kuby-Juwelenshop-Upgrade“): Es zählt die bestellte Menge eines Artikels je
 * Kauf, bei fertigen Paketen (5 Schlüssel) die Zahl der Pakete. Zwischen Staffel und laufender Preisaktion gewinnt der höhere
 * Prozentsatz, sie werden nie zusammengezählt. Anzeige und Kauf rechnen beide hier.
 */
public final class ShopPricing {
    private ShopPricing() {
    }

    /** Ab from Stück gibt es percent Prozent. */
    public record Tier(int from, int percent) {}

    private static final List<Tier> STANDARD = List.of(new Tier(3, 3), new Tier(5, 5), new Tier(10, 10), new Tier(25, 15));

    /** Staffel aus der config.yml (jewelshop-mengenrabatt). Die Seite hat Platz für genau vier Stufen, sonst gilt der Standard. */
    public static List<Tier> tiers(KubyPlugins plugin) {
        return parse(plugin.getConfig().getStringList("jewelshop-mengenrabatt"));
    }

    static List<Tier> parse(List<String> raw) {
        List<Tier> out = new ArrayList<>();
        try {
            for (String s : raw) {
                String[] p = s.split(";");
                Tier t = new Tier(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()));
                int last = out.isEmpty() ? 1 : out.get(out.size() - 1).from();
                if (t.from() <= last || t.from() > 999 || t.percent() < 0 || t.percent() > 90) return STANDARD;
                out.add(t);
            }
        } catch (RuntimeException e) {
            return STANDARD;
        }
        return out.size() == 4 ? out : STANDARD;
    }

    /** Wählbare Mengen: 1 und die vier Stufen. */
    public static int[] amounts(List<Tier> tiers) {
        int[] out = new int[tiers.size() + 1];
        out[0] = 1;
        for (int i = 0; i < tiers.size(); i++) out[i + 1] = tiers.get(i).from();
        return out;
    }

    /** Prozent der höchsten erreichten Stufe. */
    public static int percent(List<Tier> tiers, int amount) {
        int best = 0;
        for (Tier t : tiers) if (amount >= t.from()) best = Math.max(best, t.percent());
        return best;
    }

    /** Endpreis: einmal kaufmännisch auf volle Juwelen gerundet, mindestens 1 (0 bleibt 0). */
    public static long total(long base, int percent) {
        if (base <= 0) return 0;
        return Math.max(1, Math.floorDiv(Math.addExact(Math.multiplyExact(base, 100L - percent), 50L), 100L));
    }

    /** Selbsttest: Prüffälle aus dem Archiv. Fehlerbeschreibung oder null. */
    public static String check() {
        long[][] cases = {{1, 180}, {3, 524}, {5, 855}, {10, 1620}, {25, 3825}};
        for (long[] c : cases) {
            long got = total(180 * c[0], percent(STANDARD, (int) c[0]));
            if (got != c[1]) return c[0] + "× 180 kostet " + got + " statt " + c[1];
        }
        if (total(180 * 25, Math.max(20, percent(STANDARD, 25))) != 3600) return "20 % gegen Staffel 15 %";
        if (total(1, 90) != 1 || total(0, 10) != 0) return "Mindestpreis";
        if (parse(List.of("3;3", "2;5", "10;10", "25;15")) != STANDARD || parse(List.of("3;3")) != STANDARD) return "falsche Staffel angenommen";
        return null;
    }
}
