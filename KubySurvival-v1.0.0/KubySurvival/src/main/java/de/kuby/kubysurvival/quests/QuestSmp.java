package de.kuby.kubysurvival.quests;

import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.Ui2;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysurvival.quests.QuestPanel.Card;
import de.kuby.kubysurvival.quests.QuestPanel.Head;
import de.kuby.kubysurvival.quests.QuestPanel.Info;
import de.kuby.kubysurvival.quests.QuestPanel.Pic;
import de.kuby.kubysurvival.quests.QuestPanel.State;
import de.kuby.kubysurvival.quests.QuestPanel.Tile;
import de.kuby.kubysurvival.quests.QuestScreen.Area;
import de.kuby.kubysurvival.quests.QuestService.Def;
import de.kuby.kubysurvival.quests.QuestService.Mile;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * /quest im SMP mit Grafik-Pack: füllt {@link QuestPanel} (UI 2.0) mit den Daten aus QuestService. Wird von
 * {@link QuestDialogs} aufgerufen, wenn der Spieler im SMP ist; Survival und Skyblock behalten dort ihre Seiten.
 */
final class QuestSmp {

    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private static final int MILE = 0xffc68c;

    private final QuestDialogs dialogs;

    QuestSmp(QuestDialogs dialogs) {
        this.dialogs = dialogs;
    }

    static boolean on(QuestService q) {
        return ModeService.SMP.equals(q.mode());
    }

    private static void show(Player p, Supplier<Canvas> page) {
        UiDialog.show(p, I18n.as(p, page), 288);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Kopf und Kacheln
    // ---------------------------------------------------------------------------------------------------------------

    private static Head head(QuestService q, UUID id) {
        long tokens = q.questTokens(id);
        List<Map.Entry<String, Long>> ranks = QuestService.RANKS;
        int r = QuestService.rank(tokens);
        long from = ranks.get(r).getValue();
        if (r + 1 >= ranks.size()) return new Head(ranks.get(r).getKey(), null, tokens, tokens, 1, q.streak(id));
        long to = ranks.get(r + 1).getValue();
        return new Head(ranks.get(r).getKey(), ranks.get(r + 1).getKey(), tokens, to, (double) (tokens - from) / Math.max(1, to - from), q.streak(id));
    }

    /** „Neu in 5 Std.“, „Neu in 5 Tagen“. */
    private static String reset(String text, boolean week) {
        LocalDateTime now = LocalDateTime.now(ZONE);
        LocalDateTime next = week ? now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay()
                : now.toLocalDate().plusDays(1).atStartOfDay();
        return text + Ui2.time(Duration.between(now, next).toMillis(), false, true);
    }

    private static int percent(QuestService q, UUID id, Def team) {
        return team == null ? 0 : (int) Math.min(100, q.progressOf(id, "t:" + team.id()) * 100 / Math.max(1, team.amount()));
    }

    /** Sieben Bereiche und die Rangliste, in der Reihenfolge der Übersicht. */
    private List<Tile> tiles(QuestService q, UUID id) {
        List<String> ready = q.claimable(id);
        int[] mile = dialogs.milestoneCount(id);
        int story = q.storyIndex(id), size = q.storySize();
        Def team = q.teamDef(id);
        List<Def> day = q.dailies(id), week = q.weeklies(id);
        int place = place(q.topTokens(true, 0), id);
        return List.of(
                new Tile("event", "Event", "Gerade keins", "Aktuell", Ui2.DIM, false, open(Area.EVENT)),
                new Tile("daily", "Täglich", dialogs.claimedCount(id, "d:", day) + " / " + day.size() + " erledigt", reset("Neu in ", false),
                        Ui2.GOLD, has(ready, "d:"), open(Area.DAILY)),
                new Tile("weekly", "Wöchentlich", dialogs.claimedCount(id, "w:", week) + " / " + week.size() + " erledigt", reset("Neu in ", true),
                        Ui2.AQUA, has(ready, "w:"), open(Area.WEEKLY)),
                new Tile("main", "Hauptquests", story + " / " + size + " erledigt", story < size ? "Quest " + (story + 1) + " von " + size
                        : "Alle geschafft", Ui2.GREEN, has(ready, "s:"), open(Area.MAIN)),
                new Tile("mile", "Meilensteine", mile[0] + " / " + mile[1] + " Stufen", q.milestones().size() + " Ziele", MILE, has(ready, "m:"),
                        open(Area.MILE)),
                new Tile("team", "Team", percent(q, id, team) + " %", team == null ? "Kein Team" : "Wochenquest", team == null ? Ui2.SOFT : Ui2.AQUA,
                        has(ready, "t:"), open(Area.TEAM)),
                new Tile("geheim", "Geheim", q.secretsFound(id).size() + " / " + q.secretCount() + " gefunden", "Im Chat ansehen", Ui2.PINK,
                        has(ready, "x:"), dialogs::sides),
                new Tile("cup", "Rangliste", place > 0 ? "Platz " + place : "Top 10", "Monatswertung", Ui2.GOLD, false, p -> dialogs.ranking(p, true)));
    }

    private static boolean has(List<String> ready, String prefix) {
        return ready.stream().anyMatch(k -> k.startsWith(prefix));
    }

    private Consumer<Player> open(Area a) {
        return p -> dialogs.list(p, a, -1);
    }

    /** Platz in der Rangliste, 0 = noch nicht dabei. */
    private static int place(List<Map.Entry<UUID, Long>> all, UUID id) {
        for (int i = 0; i < all.size(); i++) if (all.get(i).getKey().equals(id)) return i + 1;
        return 0;
    }

    void overview(Player p, QuestService q) {
        UUID id = p.getUniqueId();
        QuestService.Track t = q.track(id);
        QuestPanel.Tracked tracked = null;
        if (t != null) {
            Def d = t.def();
            String area = switch (t.key().substring(0, 2)) {
                case "d:" -> "Tägliche Quest";
                case "w:" -> "Wochenquest";
                case "t:" -> "Teamquest";
                case "x:" -> "Geheime Quest";
                case "m:" -> "Meilenstein";
                default -> "Hauptquest · " + (q.storyIndex(id) + 1) + " / " + q.storySize();
            };
            tracked = new QuestPanel.Tracked(area, d.name(), d.task(), Math.min(t.progress(), d.amount()), d.amount(), d.coins(), d.tokens());
        }
        Head h = head(q, id);
        QuestPanel.Tracked now = tracked;
        List<Tile> tiles = tiles(q, id);
        show(p, () -> QuestPanel.overview(h, now, tiles, dialogs::box, dialogs::streak, pl -> dialogs.help(pl, 0)));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Listen
    // ---------------------------------------------------------------------------------------------------------------

    /** page < 0: Seite mit der aktuellen Hauptquest, sonst die erste. Gibt die gezeigte Seite zurück. */
    int list(Player p, QuestService q, Area a, int page) {
        UUID id = p.getUniqueId();
        List<Card> cards = new ArrayList<>();
        String bonus = null, empty = "", teamLine = null;
        int per = 3, focus = 0;
        switch (a) {
            case DAILY, WEEKLY -> {
                boolean daily = a == Area.DAILY;
                for (Def d : daily ? q.dailies(id) : q.weeklies(id)) cards.add(card(q, id, (daily ? "d:" : "w:") + d.id(), d, a));
                if (daily) per = 2;
                bonus = bonus(q, daily);
                empty = "Gerade gibt es hier keine Quests.";
            }
            case MAIN -> {
                int at = q.storyIndex(id), size = q.storySize();
                for (int i = 0; i < size; i++) {
                    Def d = q.storyAt(i);
                    cards.add(i == at ? card(q, id, "s:" + d.id(), d, a) : new Card(d.name(), d.task(), icon(d), i < at ? d.amount() : 0, d.amount(),
                            d.coins(), d.tokens(), i < at ? State.DONE : State.LOCKED, null));
                }
                focus = Math.max(0, Math.min(at, size - 1)) / per;
                bonus = at < size ? "Du schaltest die nächste Quest beim Abholen frei." : "Du hast alle Hauptquests geschafft.";
            }
            case MILE -> {
                for (Mile m : q.milestones()) cards.add(mile(q, id, m));
                bonus = "Jede erreichte Stufe zählt dauerhaft.";
            }
            case TEAM -> {
                Def d = q.teamDef(id);
                if (d != null) cards.add(card(q, id, "t:" + d.id(), d, a));
                teamLine = d == null ? "Kein Team" : reset("Neue Aufgabe in ", true);
                bonus = d == null ? null : "Das gesamte Team trägt zum Fortschritt bei.";
                empty = "Tritt einem SMP-Team bei, um Teamquests zu spielen.";
            }
            default -> empty = "Zurzeit läuft kein Event.";
        }
        int pages = Math.max(1, (cards.size() + per - 1) / per), at = Math.max(0, Math.min(page < 0 ? focus : page, pages - 1));
        List<Card> shown = List.copyOf(cards.subList(at * per, Math.min(cards.size(), at * per + per)));
        QuestPanel.ListView v = new QuestPanel.ListView(head(q, id), tiles(q, id), a.ordinal(), shown, per, at, pages, bonus, empty, teamLine);
        show(p, () -> QuestPanel.list(v, i -> pl -> dialogs.list(pl, a, i), dialogs::overview));
        return at;
    }

    /** „Tagesbonus · 400 $ + 2 Tokens + 1 Vote-Key“, null ohne Bonus. */
    private static String bonus(QuestService q, boolean daily) {
        long[] b = q.setBonus(daily);
        if (b == null) return null;
        List<String> parts = new ArrayList<>();
        if (b[0] > 0) parts.add(Msg.coins(b[0]) + " $");
        if (b[1] > 0) parts.add(b[1] + (b[1] == 1 ? " Token" : " Tokens"));
        parts.addAll(keys(q, q.setBonusKey(daily)));
        return parts.isEmpty() ? null : (daily ? "Tagesbonus · " : "Wochenbonus · ") + String.join(" + ", parts);
    }

    /** „1 Vote-Key“ je Schlüsselart. */
    private static List<String> keys(QuestService q, String spec) {
        List<String> out = new ArrayList<>();
        if (spec == null) return out;
        for (Map.Entry<String, Integer> e : QuestService.parseKeys(spec)) {
            var t = q.core().keys().type(e.getKey());
            out.add(e.getValue() + " " + (t != null ? t.label() : e.getKey()));
        }
        return out;
    }

    private Card card(QuestService q, UUID id, String key, Def d, Area a) {
        boolean claimed = q.isClaimed(id, key), done = q.isDone(id, key);
        QuestService.Track t = q.track(id);
        boolean tracked = t != null && t.key().equals(key);
        State s = claimed ? State.DONE : done ? State.READY : tracked ? State.TRACKED : State.OPEN;
        return new Card(d.name(), d.task(), icon(d), done ? d.amount() : Math.min(q.progressOf(id, key), d.amount()), d.amount(), d.coins(), d.tokens(), s,
                click(key, s, a));
    }

    private Card mile(QuestService q, UUID id, Mile m) {
        int tier = q.nextTier(id, m), shown = Math.min(tier, m.tiers().length);
        long goal = m.tiers()[shown - 1], have = Math.min(q.stat(m.stat(), id), goal);
        boolean all = tier > m.tiers().length;
        String key = "m:" + m.id() + ":" + tier;
        QuestService.Track t = q.track(id);
        State s = all ? State.DONE : have >= goal ? State.READY : t != null && t.key().equals(key) ? State.TRACKED : State.OPEN;
        Def d = QuestService.mileDef(m, shown);
        return new Card(d.name(), all ? "Alle Stufen erreicht" : d.task(), icon(d), QuestService.mileUnits(m, all ? goal : have), d.amount(),
                d.coins(), d.tokens(), s, click(key, s, Area.MILE));
    }

    /** Abholen, Verfolgen oder nicht mehr verfolgen; danach dieselbe Liste neu. */
    private Consumer<Player> click(String key, State s, Area a) {
        boolean story = key.startsWith("s:");
        return switch (s) {
            case DONE, LOCKED -> null;
            case READY -> p -> {
                String e = dialogs.q(p.getUniqueId()).claim(p, key);
                if (e != null) Msg.send(p, "<red>" + Msg.escape(e));
                // nach einer Hauptquest geht es mit der nächsten weiter, auch auf der nächsten Seite
                if (story) dialogs.list(p, a, -1);
                else dialogs.reopen(p);
            };
            // die Hauptquest wird ohne eigene Auswahl von selbst verfolgt, darum schaltet sie die Anzeige ganz aus
            case TRACKED -> p -> {
                dialogs.q(p.getUniqueId()).setTracked(p.getUniqueId(), story ? "-" : null);
                dialogs.reopen(p);
            };
            case OPEN -> p -> {
                dialogs.q(p.getUniqueId()).setTracked(p.getUniqueId(), key);
                dialogs.reopen(p);
            };
        };
    }

    /** Bild nach Aufgabenart; ohne passendes Symbol im Archiv das Item. */
    static Pic icon(Def d) {
        String arg = d.arg() == null ? "" : d.arg();
        String name = switch (d.type()) {
            case "pvp" -> "blade";
            case "duel" -> d.id().equals("s4") ? "team" : "swords";
            case "turnier" -> "event";
            case "turnier_sieg" -> "crown";
            case "kopfgeld" -> "geheim";
            case "enchant" -> "star";
            case "playtime" -> "rad_uhr";
            case "kill" -> switch (arg) {
                case "monster" -> d.amount() >= 200 ? "skeleton" : "zombie";
                case "CREEPER" -> "creeper";
                case "ENDERMAN" -> "enderman";
                default -> "swords";
            };
            case "break" -> switch (arg) {
                case "ores_diamond" -> "diamond";
                case "ores" -> d.id().startsWith("t_") ? "ironpick" : "pick";
                case "ANCIENT_DEBRIS" -> "ingot";
                default -> null;
            };
            case "craft" -> switch (arg) {
                case "IRON_SWORD" -> "swords";
                case "IRON_CHESTPLATE" -> "knight";
                case "GOLDEN_APPLE" -> "apple";
                case "ARROW" -> "bow";
                case "NETHERITE_INGOT" -> "ingot";
                default -> null;
            };
            case "stat" -> switch (arg) {
                case "kills" -> "swords";
                case "trophies" -> "cup";
                case "smp_xp" -> "ui_xp";
                case "playtime" -> "rad_uhr";
                case "quests_done" -> "main";
                case "quest_streak_best" -> "fire";
                case "votes" -> "vote";
                default -> "star";
            };
            default -> null;
        };
        if (name != null) return Pic.of(name);
        Material own = d.type().equals("craft") ? Material.matchMaterial(arg) : null;
        return new Pic(null, own != null ? own : d.icon());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Serie, Abholbox, Hilfe, Rangliste
    // ---------------------------------------------------------------------------------------------------------------

    void streak(Player p, QuestService q) {
        UUID id = p.getUniqueId();
        List<QuestPanel.Stage> stages = new ArrayList<>();
        q.streakRewards().entrySet().stream().sorted(Map.Entry.comparingByKey()).limit(6).forEach(e -> {
            List<String> gifts = new ArrayList<>();
            if (e.getValue() > 0) gifts.add(e.getValue() + (e.getValue() == 1 ? " Token" : " Tokens"));
            gifts.addAll(keys(q, q.streakKeys().get(e.getKey())));
            stages.add(new QuestPanel.Stage(e.getKey(), e.getValue(), gifts.isEmpty() ? null : e.getKey() + (e.getKey() == 1 ? " Tag · " : " Tage · ")
                    + String.join(" + ", gifts)));
        });
        show(p, () -> QuestPanel.streak(head(q, id), q.bestStreak(id), stages, dialogs::overview));
    }

    void box(Player p, QuestService q) {
        int free = 0;
        for (ItemStack it : p.getInventory().getStorageContents()) if (it == null || it.getType().isAir()) free++;
        int slots = free;
        show(p, () -> QuestPanel.box(head(q, p.getUniqueId()), slots, dialogs::overview));
    }

    void ranking(Player p, QuestService q, boolean month) {
        UUID id = p.getUniqueId();
        List<Map.Entry<UUID, Long>> all = q.topTokens(month, 0);
        List<QuestPanel.Score> top = new ArrayList<>();
        for (Map.Entry<UUID, Long> e : all.subList(0, Math.min(10, all.size()))) {
            String name = Bukkit.getOfflinePlayer(e.getKey()).getName();
            top.add(new QuestPanel.Score(name == null ? "?" : name, e.getValue()));
        }
        int place = place(all, id);
        long mine = month ? q.monthTokens(id) : q.questTokens(id);
        String own = (place > 0 ? "Platz " + place : "Noch ohne Platz") + " · " + Msg.coins(mine) + (mine == 1 ? " Token" : " Tokens");
        String hint = place > 0 && place <= 10 ? null : top.size() < 10 ? "Hol dir Tokens mit Quests, dann stehst du hier."
                : "Noch " + Msg.coins(Math.max(1, top.get(9).tokens() - mine + 1)) + " Tokens bis Platz 10";
        show(p, () -> QuestPanel.ranking(head(q, id), month, top, own, hint, dialogs::overview, pl -> dialogs.ranking(pl, true),
                pl -> dialogs.ranking(pl, false)));
    }

    void help(Player p, QuestService q, int page) {
        int at = Math.max(0, Math.min(page, QuestPanel.HELP.length - 1));
        show(p, () -> QuestPanel.help(head(q, p.getUniqueId()), at, tips(q, at), i -> pl -> dialogs.help(pl, i), dialogs::overview));
    }

    private static List<Info> tips(QuestService q, int page) {
        return switch (page) {
            case 0 -> List.of(new Info("main", "Quests entdecken", "Wähle einen Bereich und schau dir deine Aufgaben an."),
                    new Info("spawn", "Verfolgen", "Die verfolgte Quest steht oben in der Übersicht."),
                    new Info("pick", "Aufgaben erledigen", "Viele Ziele zählen beim Spielen automatisch mit."),
                    new Info("chest", "Abholen", "Klicke bei einer fertigen Quest auf Abholen."));
            case 1 -> List.of(new Info("daily", "Täglich und wöchentlich", "Jeden Tag gibt es " + q.dailyCount() + " Aufträge, jeden Montag " + q.weeklyCount()
                            + " neue Wochenquests."),
                    new Info("main", "Hauptquests", "Schließe alle " + q.storySize() + " Aufgaben der Reihe nach ab."),
                    new Info("team", "Team und Meilensteine", "Spiele mit dem Team und sammle dauerhafte Fortschritte."),
                    new Info("geheim", "Geheime Quests", "Unter Geheim siehst du deine Entdeckungen im Chat."));
            case 2 -> List.of(new Info("gold", "Coins und Tokens", "Coins landen auf deinem Konto. Tokens zählen für den Rang."),
                    new Info("daily", "Tagesbonus", bonusTip(q, true)), new Info("weekly", "Wochenbonus", bonusTip(q, false)),
                    new Info("fire", "Serie", "Schau unter Serie nach deiner nächsten Belohnung."));
            default -> {
                List<Map.Entry<String, Long>> r = QuestService.RANKS;
                yield List.of(new Info("token", "Dein Rang", "Erledigte Quests bringen dir Tokens für den Aufstieg."),
                        new Info("knight", "Neuling, Lehrling und Entdecker", "Du startest als Neuling. Mit " + r.get(1).getValue() + " und "
                                + r.get(2).getValue() + " Tokens steigst du auf."),
                        new Info("swords", "Abenteurer, Veteran und Held", "Diese Ränge erreichst du mit " + r.get(3).getValue() + ", " + r.get(4).getValue()
                                + " und " + r.get(5).getValue() + " Tokens."),
                        new Info("cup", "Legende", "Mit " + r.get(6).getValue() + " Tokens erreichst du den höchsten Rang."));
            }
        };
    }

    private static String bonusTip(QuestService q, boolean daily) {
        String b = bonus(q, daily);
        if (b == null) return "Zurzeit gibt es hier keinen Bonus.";
        return "Alle " + (daily ? q.dailyCount() : q.weeklyCount()) + " Aufträge bringen zusammen noch " + b.substring(b.indexOf("· ") + 2) + ".";
    }
}
