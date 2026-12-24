package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Zeitlich begrenzte Angebote im Juwelen-, XP- und Token-Shop (config.yml, angebote.liste): an Feiertagen, in Q4, an
 * Weihnachten, im Sommer, am Wochenende, bei vielen Spielern online usw.
 *
 * <p>Eine Regel: {@code "id;Name|Name EN;Bedingung;Shops;Art;Wert;Ziel"}
 * <ul>
 *   <li>Bedingung (mehrere mit &amp;, alle müssen gelten): {@code immer}, {@code datum:12-20..12-26} (über
 *   Neujahr erlaubt), {@code monat:6,7,8}, {@code quartal:4}, {@code wochentag:SA,SO}, {@code spieler:20} (ab so
 *   vielen online), {@code ostern:-2..1} (Tage um Ostersonntag), {@code blackfriday} (Freitag nach dem vierten
 *   Donnerstag im November bis Montag)</li>
 *   <li>Shops: {@code juwelen}, {@code xp}, {@code token}, {@code angeln} (mehrere mit Komma) oder {@code *}</li>
 *   <li>Art und Wert: {@code mehr;25} (25 % mehr Menge zum selben Preis: Geld, Juwelen, Keys),
 *   {@code rabatt;20} (20 % billiger), {@code extra;xp:500} (dazu geschenkt: xp, cash oder tokens)</li>
 *   <li>Ziel: {@code *} oder Kategorien, Arten oder Angebots-IDs mit Komma (z. B. {@code geld,juwelen,booster},
 *   {@code crates,packs}, {@code Claim-Blöcke})</li>
 * </ul>
 * Gilt für ein Angebot mehr als eine Regel, zählt die erste. Ein Angebot liegt je Kategorie nur auf dem einen besten
 * Stück (bestes Preis-Leistungs-Verhältnis, sonst das teuerste), das auch den Neon-Rahmen trägt; die Shops wählen es aus.
 */
public final class ShopOffers {

    public enum Type { MORE, DISCOUNT, EXTRA }

    /** Ein laufendes Angebot. extraKind: xp, cash oder tokens (nur bei EXTRA). */
    public record Deal(String id, String name, String nameEn, Type type, int percent, String extraKind, long extraAmount) {

        public String name(boolean en) {
            return en ? nameEn : name;
        }

        /** Preis nach Rabatt (mindestens 1). */
        public long price(long price) {
            if (type != Type.DISCOUNT || price <= 0) return price;
            return Math.max(1, Math.round(price * (100 - percent) / 100.0));
        }

        /** Menge nach „mehr zum selben Preis“. */
        public long amount(long amount) {
            if (type != Type.MORE) return amount;
            return amount + Math.round(amount * percent / 100.0);
        }

        /** Kurzes Schild: „-20 %“, „+25 % mehr“, „+500 XP gratis“. */
        public String badge(boolean en) {
            return switch (type) {
                case DISCOUNT -> "-" + percent + " %";
                case MORE -> "+" + percent + (en ? " % more" : " % mehr");
                case EXTRA -> "+" + de.kuby.kubyplugins.util.Msg.coins(extraAmount) + " " + extraLabel(en) + (en ? " free" : " gratis");
            };
        }

        public String extraLabel(boolean en) {
            return switch (extraKind) {
                case "xp" -> "XP";
                case "tokens" -> "Tokens";
                default -> "$";
            };
        }
    }

    private record Rule(String id, String name, String nameEn, String condition, List<String> shops, Type type, int percent,
                        String extraKind, long extraAmount, List<String> targets) {}

    /** Tokens gibt es nur in KubySurvival: das Addon trägt hier ein, wie man sie gutschreibt. */
    public static volatile BiConsumer<UUID, Long> tokenSink;

    private final KubyPlugins plugin;
    private List<Rule> rules = List.of();
    /** Für Tests: fester Tag und feste Spielerzahl statt heute und online (null bzw. -1 = echt). */
    private LocalDate testDay;
    private int testOnline = -1;

    public ShopOffers(KubyPlugins plugin) {
        this.plugin = plugin;
        reload();
    }

    /** Nach /reload (neues Config-Objekt) die Regeln neu lesen. */
    private Object loadedFrom;

    private void ensure() {
        if (loadedFrom != plugin.getConfig()) reload();
    }

    public void reload() {
        loadedFrom = plugin.getConfig();
        List<Rule> out = new ArrayList<>();
        if (!plugin.getConfig().getBoolean("angebote.aktiv", true)) {
            rules = out;
            return;
        }
        for (String raw : plugin.getConfig().getStringList("angebote.liste")) {
            Rule r = parse(raw);
            if (r == null) plugin.getLogger().warning("Angebote: Regel fehlerhaft: " + raw);
            else out.add(r);
        }
        rules = out;
    }

    static Rule parse(String raw) {
        String[] f = raw.split(";");
        if (f.length < 7) return null;
        try {
            String[] names = f[1].split("\\|", 2);
            List<String> shops = new ArrayList<>();
            for (String s : f[3].split(",")) if (!s.isBlank()) shops.add(s.trim().toLowerCase(Locale.ROOT));
            List<String> targets = new ArrayList<>();
            for (String s : f[6].split(",")) if (!s.isBlank()) targets.add(s.trim().toLowerCase(Locale.ROOT));
            Type type;
            int pct = 0;
            String ek = "";
            long ea = 0;
            switch (f[4].trim().toLowerCase(Locale.ROOT)) {
                case "mehr", "more" -> {
                    type = Type.MORE;
                    pct = Integer.parseInt(f[5].trim());
                }
                case "rabatt", "discount" -> {
                    type = Type.DISCOUNT;
                    pct = Integer.parseInt(f[5].trim());
                }
                case "extra" -> {
                    type = Type.EXTRA;
                    String[] e = f[5].trim().toLowerCase(Locale.ROOT).split(":");
                    ek = switch (e[0]) {
                        case "xp" -> "xp";
                        case "tokens", "token" -> "tokens";
                        case "cash", "geld", "coins" -> "cash";
                        default -> throw new IllegalArgumentException("extra: xp, cash oder tokens");
                    };
                    ea = Long.parseLong(e[1]);
                }
                default -> {
                    return null;
                }
            }
            if ((type != Type.EXTRA && (pct <= 0 || pct >= 100)) || (type == Type.EXTRA && ea <= 0)) return null;
            return new Rule(f[0].trim(), names[0].trim(), names.length > 1 ? names[1].trim() : names[0].trim(),
                    f[2].trim().toLowerCase(Locale.ROOT), shops, type, pct, ek, ea, targets);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private LocalDate today() {
        if (testDay != null) return testDay;
        String zone = plugin.getConfig().getString("angebote.zeitzone", "Europe/Berlin");
        try {
            return LocalDate.now(ZoneId.of(zone));
        } catch (RuntimeException e) {
            return LocalDate.now();
        }
    }

    private int online() {
        return testOnline >= 0 ? testOnline : Bukkit.getOnlinePlayers().size();
    }

    /** Selbsttest: Tag und Spielerzahl festlegen (null / -1 = echt). */
    public void testWith(LocalDate day, int players) {
        testDay = day;
        testOnline = players;
    }

    /** Gilt die Bedingung heute? */
    boolean active(String condition) {
        LocalDate d = today();
        for (String part : condition.split("&")) {
            if (!one(part.trim(), d)) return false;
        }
        return true;
    }

    private boolean one(String c, LocalDate d) {
        if (c.isEmpty() || c.equals("immer") || c.equals("always")) return true;
        int colon = c.indexOf(':');
        String key = colon < 0 ? c : c.substring(0, colon);
        String arg = colon < 0 ? "" : c.substring(colon + 1);
        switch (key) {
            case "datum", "date" -> {
                String[] ab = arg.split("\\.\\.");
                MonthDay from = MonthDay.parse("--" + ab[0].trim());
                MonthDay to = MonthDay.parse("--" + (ab.length > 1 ? ab[1] : ab[0]).trim());
                MonthDay now = MonthDay.from(d);
                return from.isAfter(to) ? !now.isBefore(from) || !now.isAfter(to) : !now.isBefore(from) && !now.isAfter(to);
            }
            case "monat", "month" -> {
                for (String m : arg.split(",")) if (Integer.parseInt(m.trim()) == d.getMonthValue()) return true;
                return false;
            }
            case "quartal", "quarter" -> {
                for (String q : arg.split(",")) if (Integer.parseInt(q.trim()) == (d.getMonthValue() - 1) / 3 + 1) return true;
                return false;
            }
            case "wochentag", "weekday" -> {
                for (String w : arg.split(",")) if (day(w.trim()) == d.getDayOfWeek()) return true;
                return false;
            }
            case "spieler", "players" -> {
                return online() >= Integer.parseInt(arg.trim());
            }
            case "ostern", "easter" -> {
                String[] ab = arg.isEmpty() ? new String[]{"0"} : arg.split("\\.\\.");
                long off = ChronoUnit.DAYS.between(easter(d.getYear()), d);
                long from = Long.parseLong(ab[0].trim()), to = Long.parseLong((ab.length > 1 ? ab[1] : ab[0]).trim());
                return off >= from && off <= to;
            }
            case "blackfriday" -> {
                LocalDate thanks = LocalDate.of(d.getYear(), 11, 1).with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY));
                LocalDate fri = thanks.plusDays(1);
                return !d.isBefore(fri) && !d.isAfter(fri.plusDays(3));
            }
            default -> {
                return false;
            }
        }
    }

    private static DayOfWeek day(String w) {
        return switch (w.toUpperCase(Locale.ROOT)) {
            case "MO", "MON" -> DayOfWeek.MONDAY;
            case "DI", "TUE" -> DayOfWeek.TUESDAY;
            case "MI", "WED" -> DayOfWeek.WEDNESDAY;
            case "DO", "THU" -> DayOfWeek.THURSDAY;
            case "FR", "FRI" -> DayOfWeek.FRIDAY;
            case "SA", "SAT" -> DayOfWeek.SATURDAY;
            default -> DayOfWeek.SUNDAY;
        };
    }

    /** Ostersonntag (Gauß, gregorianisch). */
    static LocalDate easter(int y) {
        int a = y % 19, b = y / 100, c = y % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31, day = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(y, month, day);
    }

    /**
     * Angebot für eine Ware oder null. shop: juwelen, xp oder token; keys: Kategorie, Art und ID der Ware (passt eine,
     * gilt die Regel).
     */
    public Deal deal(String shop, String... keys) {
        ensure();
        for (Rule r : rules) {
            if (!r.shops().contains("*") && !r.shops().contains(shop)) continue;
            if (!matches(r, keys)) continue;
            try {
                if (!active(r.condition())) continue;
            } catch (RuntimeException e) {
                continue;
            }
            return new Deal(r.id(), r.name(), r.nameEn(), r.type(), r.percent(), r.extraKind(), r.extraAmount());
        }
        return null;
    }

    private static boolean matches(Rule r, String[] keys) {
        if (r.targets().contains("*")) return true;
        for (String k : keys) if (k != null && r.targets().contains(k.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    /** Nennt die Regel eine dieser Kategorien oder IDs ausdrücklich (nicht nur „*“)? */
    public boolean named(Deal d, String... keys) {
        for (Rule r : rules) if (d != null && r.id().equals(d.id())) {
            for (String k : keys) if (r.targets().contains(k.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    /** Laufende Angebote eines Shops (für den Hinweis im Kopf): Namen ohne Doppelte. */
    public List<Deal> running(String shop) {
        List<Deal> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        ensure();
        for (Rule r : rules) {
            if (!r.shops().contains("*") && !r.shops().contains(shop)) continue;
            if (seen.contains(r.id())) continue;
            try {
                if (!active(r.condition())) continue;
            } catch (RuntimeException e) {
                continue;
            }
            seen.add(r.id());
            out.add(new Deal(r.id(), r.name(), r.nameEn(), r.type(), r.percent(), r.extraKind(), r.extraAmount()));
        }
        return out;
    }

    /** Extra eines EXTRA-Angebots gutschreiben (nach dem Kauf). */
    public void giveExtra(Player p, Deal d) {
        if (d == null || d.type() != Type.EXTRA) return;
        UUID id = p.getUniqueId();
        switch (d.extraKind()) {
            case "xp" -> {
                plugin.stats().get(id).xp += d.extraAmount();
                plugin.stats().save();
            }
            case "tokens" -> {
                BiConsumer<UUID, Long> sink = tokenSink;
                if (sink != null) sink.accept(id, d.extraAmount());
                else plugin.stats().get(id).xp += d.extraAmount();        // ohne Survival: als XP
            }
            default -> plugin.economy().deposit(id, d.extraAmount());
        }
        de.kuby.kubyplugins.util.Msg.send(p, "<gold>Angebot „" + d.name(plugin.playerSettings().english(id)) + "“: <white>"
                + d.badge(plugin.playerSettings().english(id)));
    }

    /** Selbsttest: Regeln der config.yml prüfen, Bedingungen an festen Tagen. Fehlerbeschreibung oder null. */
    public String check() {
        for (String raw : plugin.getConfig().getStringList("angebote.liste")) {
            if (parse(raw) == null) return "Regel fehlerhaft: " + raw;
        }
        LocalDate keep = testDay;
        int keepOn = testOnline;
        try {
            testWith(LocalDate.of(2026, 12, 24), 0);
            if (!active("datum:12-20..12-26")) return "Weihnachten nicht erkannt";
            if (!active("quartal:4")) return "Q4 nicht erkannt";
            testWith(LocalDate.of(2027, 1, 2), 0);
            if (!active("datum:12-27..01-03")) return "Zeitraum über Neujahr nicht erkannt";
            testWith(LocalDate.of(2026, 4, 5), 0);
            if (!active("ostern:0")) return "Ostern 2026 (5. April) nicht erkannt";
            testWith(LocalDate.of(2026, 11, 27), 0);
            if (!active("blackfriday")) return "Black Friday 2026 (27. November) nicht erkannt";
            testWith(LocalDate.of(2026, 7, 15), 25);
            if (!active("monat:6,7,8 & spieler:20")) return "Sommer bei 25 Spielern nicht erkannt";
            if (active("spieler:30")) return "Spielerzahl falsch";
            Deal d = new Deal("t", "t", "t", Type.DISCOUNT, 20, "", 0);
            if (d.price(1000) != 800) return "Rabatt falsch gerechnet";
            Deal m = new Deal("t", "t", "t", Type.MORE, 25, "", 0);
            if (m.amount(1000) != 1250) return "Mehr-Menge falsch gerechnet";
        } finally {
            testWith(keep, keepOn);
        }
        return null;
    }
}
