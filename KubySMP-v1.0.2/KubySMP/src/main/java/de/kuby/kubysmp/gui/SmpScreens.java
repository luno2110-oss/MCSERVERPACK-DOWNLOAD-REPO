package de.kuby.kubysmp.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.League;
import de.kuby.kubyplugins.service.StatsService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.Ui2;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubysmp.KubySMP;
import de.kuby.kubysmp.service.RaidInsuranceService;
import de.kuby.kubysmp.service.TournamentService;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * SMP-Dialoge: Duelle, Turnier und Trophäen (Mein Rang, Belohnungen, Rangliste) in der UI 2.0, gezeichnet von
 * {@link PvpPanel}; dazu mit eigener Optik Raid-Versicherung als Versicherungs-Büro (Policen, kündigen nach
 * Nachfrage) und Steckbriefe als Papier-Plakate „GESUCHT“. Ohne Pack: die Truhen.
 */
public final class SmpScreens {

    static final int W = 390;
    static final TextColor GOLD = TextColor.color(0xF8D35A), GREEN = TextColor.color(0x7FE08A), RED = TextColor.color(0xFF7A7A),
            CREAM = TextColor.color(0xF2EEE6), TEAL = TextColor.color(0x6FE0D8), TEALDIM = TextColor.color(0x6AA8A4),
            INK = TextColor.color(0x3A2C18), INK_RED = TextColor.color(0x9A1A1A), INK_LIGHT = TextColor.color(0x7A6448);

    private static final Map<UUID, String> ARMED = new HashMap<>();
    private final KubyPlugins plugin;

    public SmpScreens(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private static String name(UUID id) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        return op.getName() == null ? "Unbekannt" : op.getName();
    }

    // =================================================================================================================
    // Trophäen
    // =================================================================================================================

    /** Liga: Name, ab Trophäen, Coins, Juwelen, abgeholt, eigene Liga, Klick zum Abholen (null: nichts zu holen). */
    public record Rung(String name, int min, long coins, int jewels, boolean claimed, boolean current, Consumer<Player> claim) {}

    /** tab: 0 Mein Rang, 1 Belohnungen, 2 Rangliste; selected: Liga in „Belohnungen“; go/inspect: Reiter bzw. Liga öffnen. */
    public record Trophies(long coins, long jewels, int trophies, double progress, int kills, int deaths, List<Rung> rungs, int tab,
                           int selected, TrophyBoard.View board, IntFunction<Consumer<Player>> go, IntFunction<Consumer<Player>> inspect) {}

    public void trophies(Player p) {
        trophies(p, PvpPanel.RANK, -1);
    }

    /** /ranking: Trophäen mit dem Reiter „Rangliste“. */
    public void ranking(Player p) {
        trophies(p, PvpPanel.BOARD, -1);
    }

    /** selected -1: eigene Liga. */
    private void trophies(Player p, int tab, int selected) {
        if (!plugin.uiPack().active(p)) {
            new TrophyMenu(plugin).open(p);
            return;
        }
        StatsService.Stats s = plugin.stats().get(p.getUniqueId());
        League cur = League.of(s.trophies), next = cur.next();
        List<Rung> rungs = new ArrayList<>();
        for (League l : League.values()) {
            boolean claimed = s.claimed.contains(l.name());
            rungs.add(new Rung(l.label(), l.min(), l.coins(), l.jewels(), claimed, l == cur, s.trophies >= l.min() && !claimed ? pl -> {
                StatsService.Stats st = plugin.stats().get(pl.getUniqueId());
                if (!de.kuby.kubyplugins.service.ModeService.SMP.equals(plugin.modes().modeOf(pl.getUniqueId()))) {
                    Msg.send(pl, "<red>Liga-Belohnungen holst du im SMP ab.");
                } else if (st.trophies >= l.min() && !st.claimed.contains(l.name())) {
                    st.claimed.add(l.name());
                    plugin.economy().deposit(pl.getUniqueId(), l.coins());
                    if (l.jewels() > 0) plugin.jewels().add(pl.getUniqueId(), l.jewels());
                    plugin.stats().save();
                    Sfx.play(plugin, pl, Sfx.Kind.LEVEL_UP);
                    Msg.send(pl, "<green>Liga-Belohnung " + l.display() + " <green>erhalten!");
                }
                trophies(pl, PvpPanel.REWARDS, l.ordinal());
            } : null));
        }
        double prog = next == null ? 1 : Math.max(0, Math.min(1, (s.trophies - cur.min()) / (double) (next.min() - cur.min())));
        // die sortierte Liste nur für den Reiter lesen, der sie zeigt; Top 10 und eigener Platz kommen aus demselben Stand
        TrophyBoard.View board = tab != PvpPanel.BOARD ? TrophyBoard.View.EMPTY : TrophyBoard.fromSorted(
                plugin.stats().topTrophies(Integer.MAX_VALUE).stream().map(e -> new TrophyBoard.Score(e.getKey(), e.getValue().trophies)).toList(),
                p.getUniqueId(), de.kuby.kubyplugins.gui.TopListScreen::name);
        Trophies v = new Trophies(plugin.economy().balance(p.getUniqueId()), plugin.jewels().balance(p.getUniqueId()), s.trophies, prog,
                s.kills, s.deaths, rungs, tab, selected < 0 ? cur.ordinal() : selected, board, i -> pl -> trophies(pl, i, -1),
                i -> pl -> trophies(pl, PvpPanel.REWARDS, i));
        Canvas rankView = I18n.as(p, () -> PvpPanel.trophies(v));
        if (tab != PvpPanel.RANK) {
            UiDialog.show(p, rankView, 288);
            return;
        }
        int start = Math.max(0, s.lastRankView), finish = v.trophies();
        int previous = League.of(start).ordinal(), target = cur.ordinal();
        boolean promotion = target > previous;
        Runnable acknowledge = () -> {
            if (s.lastRankView != finish) {
                s.lastRankView = finish;
                if (promotion || target < previous) plugin.stats().save();
            }
        };
        if (!promotion) {
            UiDialog.show(p, rankView, 288);
            acknowledge.run();
            return;
        }
        UiDialog.showRank(p, rankView, PvpPanel.RISE_TICKS, 110,
                tick -> I18n.as(p, () -> PvpPanel.rankFrame(v, start, previous, target, tick)),
                acknowledge, () -> s.trophies == finish && plugin.stats().get(p.getUniqueId()) == s, tick -> rankSound(p, tick));
    }

    /**
     * Töne zum Rangaufstieg, je Schritt passend zur Phase: Zähler lädt auf (immer höher), Leiste voll, Rückstoß, Funken,
     * Lichtströme steigen zum Wappen, Blitz, neues Wappen, Rest zählt hoch. -1 = Aufstieg ohne Animation gezeigt.
     * Sfx beachtet die Einstellung „Sounds“ des Spielers.
     */
    private void rankSound(Player p, int tick) {
        switch (tick) {
            case -1, 65 -> Sfx.play(plugin, p, Sfx.Kind.RANK_UP);
            case 0, 6, 11, 16, 20, 24, 28, 31, 34, 37 -> Sfx.play(plugin, p, Sfx.Kind.RANK_CHARGE, 0.7f + tick / 37f * 1.1f);
            case 40 -> Sfx.play(plugin, p, Sfx.Kind.RANK_READY);
            case 43 -> Sfx.play(plugin, p, Sfx.Kind.RANK_RECOIL);
            case 46 -> Sfx.play(plugin, p, Sfx.Kind.RANK_SPARKS);
            case 49 -> Sfx.play(plugin, p, Sfx.Kind.RANK_STREAM);
            case 52, 55, 57, 59 -> Sfx.play(plugin, p, Sfx.Kind.RANK_CHIME, 1.0f + (tick - 52) / 7f * 0.8f);
            case 61 -> Sfx.play(plugin, p, Sfx.Kind.RANK_FLASH);
            case 74, 80, 89 -> Sfx.play(plugin, p, Sfx.Kind.RANK_CHARGE, 1.2f + (tick - 74) / 15f * 0.4f);
            default -> { }
        }
    }

    // =================================================================================================================
    // Duelle
    // =================================================================================================================

    /** head: Ersatzkopf 0 bis 15 ({@link PvpPanel#head}). */
    public record Fighter(String name, int head, boolean busy, Consumer<Player> challenge) {}

    public record Duels(long coins, long jewels, String challenger, Consumer<Player> accept, List<Fighter> players, Canvas.Paging paging) {}

    /** Spieler je Seite (fünf Reihen zu drei Karten passen ohne Scrollen). */
    static final int DUEL_PER = 15, CUP_PER = 12, POLICY_PER = 4, WANTED_PER = 6;

    public void duels(Player p) {
        duels(p, 0);
    }

    public void duels(Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new DuelMenu(plugin).open(p);
            return;
        }
        var ds = KubySMP.get().duels();
        UUID from = ds.pendingChallengerOf(p.getUniqueId());
        List<Fighter> list = new ArrayList<>();
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(p)) continue;
            boolean busy = ds.isDueling(other.getUniqueId());
            list.add(new Fighter(other.getName(), PvpPanel.head(other.getUniqueId()), busy, busy ? null : pl -> {
                String err = KubySMP.get().duels().challenge(pl, other, 0);
                Msg.send(pl, err == null ? "<green>Herausforderung an <white>" + other.getName() + " <green>gesendet." : "<red>" + err);
                duels(pl, page);
            }));
        }
        Duels v = new Duels(plugin.economy().balance(p.getUniqueId()), plugin.jewels().balance(p.getUniqueId()), from == null ? null : name(from), from == null ? null : pl -> {
            String err = KubySMP.get().duels().accept(pl);
            if (err != null) Msg.send(pl, "<red>" + err);
            de.kuby.kubyplugins.ui.UiDialog.close(pl);
        }, list, new Canvas.Paging(page, pg -> pl -> duels(pl, pg)));
        UiDialog.show(p, I18n.as(p, () -> PvpPanel.duels(v)), 288);
    }

    // =================================================================================================================
    // Turnier
    // =================================================================================================================

    public record Entrant(String name, int head) {}

    /** stateColor: 0xRRGGBB. */
    public record Tournament(long coins, long jewels, String state, int stateColor, long reward, int trophiesPerWin, List<Entrant> entrants,
                             boolean registration, boolean joined, Consumer<Player> toggle, Consumer<Player> admin,
                             Canvas.Paging paging) {}

    public void tournament(Player p) {
        tournament(p, 0);
    }

    public void tournament(Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new TournamentMenu(plugin).open(p);
            return;
        }
        TournamentService t = KubySMP.get().tournaments();
        UUID me = p.getUniqueId();
        List<Entrant> names = new ArrayList<>();
        for (UUID id : t.entrants()) names.add(new Entrant(name(id), PvpPanel.head(id)));
        TournamentService.State st = t.state();
        String state = switch (st) {
            case CLOSED -> "Kein Turnier";
            case REGISTRATION -> "Anmeldung offen";
            case RUNNING -> "Läuft · Runde " + t.round();
        };
        int sc = st == TournamentService.State.REGISTRATION ? Ui2.GREEN : st == TournamentService.State.RUNNING ? Ui2.GOLD : Ui2.SOFT;
        boolean joined = t.entrants().contains(me);
        Tournament v = new Tournament(plugin.economy().balance(me), plugin.jewels().balance(me), state, sc, plugin.getConfig().getLong("tournament.reward", 5000),
                plugin.getConfig().getInt("tournament.trophies-per-win", 50), names, st == TournamentService.State.REGISTRATION, joined,
                pl -> {
                    TournamentService tt = KubySMP.get().tournaments();
                    String err = tt.entrants().contains(pl.getUniqueId()) ? tt.leave(pl.getUniqueId()) : tt.join(pl);
                    Sfx.play(plugin, pl, err == null ? Sfx.Kind.SUCCESS : Sfx.Kind.ERROR);
                    if (err != null) Msg.send(pl, "<red>" + err);
                    tournament(pl, page);
                }, p.hasPermission("kuby.admin") ? pl -> {
                    de.kuby.kubyplugins.ui.UiDialog.close(pl);
                    new SmpAdminScreens(plugin).tournament(pl);
                } : null, new Canvas.Paging(page, pg -> pl -> tournament(pl, pg)));
        UiDialog.show(p, I18n.as(p, () -> PvpPanel.tournament(v)), 288);
    }

    // =================================================================================================================
    // Raid-Versicherung
    // =================================================================================================================

    public record Policy(String where, String world, long value, long payout, long hours, boolean armed, Consumer<Player> cancel) {}

    public record Insurance(int payoutPercent, int premiumPercent, int days, List<Policy> policies, Canvas.Paging paging) {}

    public void insurance(Player p) {
        insurance(p, 0);
    }

    public void insurance(Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new InsuranceMenu(plugin).open(p);
            return;
        }
        RaidInsuranceService ins = KubySMP.get().insurance();
        String armed = ARMED.get(p.getUniqueId());
        List<Policy> list = new ArrayList<>();
        for (RaidInsuranceService.Policy pol : ins.ownedBy(p.getUniqueId())) {
            String key = pol.world() + ":" + pol.x() + ":" + pol.y() + ":" + pol.z();
            long hours = Math.max(0, (pol.expires() - System.currentTimeMillis()) / 3_600_000L);
            list.add(new Policy(pol.x() + " / " + pol.y() + " / " + pol.z(), pol.world(), pol.value(), ins.payoutOf(pol), hours,
                    key.equals(armed), pl -> {
                if (!key.equals(ARMED.get(pl.getUniqueId()))) {
                    ARMED.put(pl.getUniqueId(), key);
                } else {
                    ARMED.remove(pl.getUniqueId());
                    String err = KubySMP.get().insurance().cancel(pl.getUniqueId(), pol);
                    Sfx.play(plugin, pl, err == null ? Sfx.Kind.CLICK : Sfx.Kind.ERROR);
                    Msg.send(pl, err == null ? "<gray>Versicherung gekündigt." : "<red>" + err);
                }
                insurance(pl, page);
            }));
        }
        UiDialog.show(p, insurance(new Insurance(ins.payoutPercent(), ins.premiumPercent(), ins.days(), list,
                new Canvas.Paging(page, pg -> pl -> insurance(pl, pg)))), 300);
    }

    public static Canvas insurance(Insurance v) {
        Canvas c = new Canvas(W).heading("Raid-Versicherung", TEAL);
        c.box(0, 0, W, 54, KitData.Box.TEAL);
        c.icon(10, 11, KitData.Icon.IRON_CHESTPLATE, true);
        c.headline(50, 12, "Versicherung", TEAL);
        c.text(50, 36, "Schau auf eine Kiste und tippe /versichern", TEALDIM, false);
        int y = 60, fw = (W - 6) / 3;
        stat(c, 0, y, fw, "Auszahlung", v.payoutPercent() + " %", "des Kistenwerts");
        stat(c, fw + 3, y, fw, "Prämie", v.premiumPercent() + " %", "einmal beim Abschluss");
        stat(c, 2 * (fw + 3), y, fw, "Laufzeit", v.days() + (v.days() == 1 ? " Tag" : " Tage"), "danach neu versichern");
        y += 40 + 8;
        String t = Canvas.caps("Deine Policen") + " · " + v.policies().size();
        c.text(2, y, t, TEAL, true);
        c.line(Canvas.width(t, true) + 8, y + 3, W - Canvas.width(t, true) - 10, TEALDIM);
        y += 12;
        for (Policy pol : Canvas.slice(v.policies(), v.paging(), POLICY_PER)) {
            c.box(0, y, W, 32, pol.armed() ? KitData.Box.RED : KitData.Box.TERMINAL_ROW);
            c.icon(8, y + 8, KitData.Icon.CHEST_BLOCK, false);
            // rechts zuerst, links auf den Rest gekürzt (lange Koordinaten und Weltnamen liefen in die Werte)
            int w1 = c.textRight(300, y + 6, "Wert " + Canvas.num(pol.value()) + "$", GOLD, false);
            int w2 = c.textRight(300, y + 18, "Auszahlung " + Canvas.num(pol.payout()) + "$", GREEN, false);
            c.text(30, y + 6, Canvas.fit("Kiste " + pol.where(), true, 300 - w1 - 36), CREAM, true);
            c.text(30, y + 18, Canvas.fit(pol.world() + " · läuft ab in " + pol.hours() + " Std.", false, 300 - w2 - 36), TEALDIM, false);
            String l = pol.armed() ? "Wirklich?" : "Kündigen";
            c.smallButton(W - 76, y + 8, 68, pol.armed() ? KitData.Small.GOLD_ON : KitData.Small.DARK, l,
                    pol.armed() ? TextColor.color(0x3A2A06) : RED, false);
            c.action(W - 76, y + 8, 68, KitData.SMALL_H, pol.cancel(), "Kündigen (ohne Erstattung)");
            y += 32 + 3;
        }
        if (v.policies().isEmpty()) c.text(4, y, "Keine versicherten Kisten.", TEALDIM, false);
        else c.pager(y + 1, v.paging(), v.policies().size(), POLICY_PER, CREAM, TEALDIM);
        return c;
    }

    private static void stat(Canvas c, int x, int y, int w, String label, String value, String sub) {
        c.box(x, y, w, 40, KitData.Box.TERMINAL_ROW);
        c.text(x + 8, y + 6, Canvas.caps(label), TEALDIM, false);
        c.text(x + 8, y + 17, Canvas.fit(value, true, w - 14), CREAM, true);
        c.text(x + 8, y + 28, Canvas.fit(sub, false, w - 14), TEALDIM, false);
    }

    // =================================================================================================================
    // Steckbriefe
    // =================================================================================================================

    public record Wanted(String name, long bounty, String where) {}

    public void bounties(Player p) {
        bounties(p, 0);
    }

    public void bounties(Player p, int page) {
        if (!plugin.uiPack().active(p)) {
            new BountiesMenu(plugin).open(p);
            return;
        }
        Map<UUID, Long> all = KubySMP.get().bounties().allIn(plugin.modes().modeOf(p.getUniqueId()));
        List<Wanted> list = new ArrayList<>();
        all.entrySet().stream().sorted(Map.Entry.<UUID, Long>comparingByValue().reversed()).limit(24).forEach(e -> {
            OfflinePlayer op = Bukkit.getOfflinePlayer(e.getKey());
            Player on = op.getPlayer();
            String where = on == null ? "offline" : on.getWorld().getName() + " " + on.getLocation().getBlockX() + " / "
                    + on.getLocation().getBlockZ();
            list.add(new Wanted(op.getName() == null ? "Unbekannt" : op.getName(), e.getValue(), where));
        });
        UiDialog.show(p, bounties(list, new Canvas.Paging(page, pg -> pl -> bounties(pl, pg))), 300);
    }

    /** Schritte, bei denen {@link #rankSound} etwas spielt. Fehlt einer im Takt des Aufstiegs, bliebe er stumm. */
    private static final int[] SOUND_TICKS = {0, 6, 11, 16, 20, 24, 28, 31, 34, 37, 40, 43, 46, 49, 52, 55, 57, 59, 61, 65, 74, 80, 89};

    /** Selbsttest: alle SMP-Seiten mit Grenzwerten und leer. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        reg.accept("SMP Rangaufstieg Töne", () -> {
            for (int tick : SOUND_TICKS)
                if (java.util.Arrays.binarySearch(PvpPanel.RISE_TICKS, tick) < 0) throw new IllegalStateException("Ton bei Tick " + tick + " fehlt im Takt");
            return bounties(List.of());
        });
        Consumer<Player> no = p -> { };
        IntFunction<Consumer<Player>> any = i -> no;
        List<TrophyBoard.Line> best = new ArrayList<>();
        for (int i = 0; i < TrophyBoard.TOP; i++) best.add(new TrophyBoard.Line(new UUID(0, i), "_WWWWWWWWWWWWWWW", Integer.MAX_VALUE - i));
        League[] ls = League.values();
        for (int k = 0; k < ls.length; k++) {
            int own = k;
            List<Rung> rungs = new ArrayList<>();
            // jede dritte Liga noch offen: auch frühere Belohnungen können liegen bleiben
            for (int i = 0; i < ls.length; i++) rungs.add(new Rung(ls[i].label(), ls[i].min(), ls[i].coins(), ls[i].jewels(), i <= own && i % 3 != 0,
                    i == own, i <= own && i % 3 == 0 ? no : null));
            int pts = own == 5 ? Integer.MAX_VALUE : ls[own + 1].min() - 1;
            for (int tab = 0; tab < 3; tab++) {
                int page = tab;
                reg.accept("SMP Trophäen " + ls[own].label() + " " + (tab + 1), () -> PvpPanel.trophies(new Trophies(999_999_999_999L, 99_999_999L, pts,
                        own == 5 ? 1 : .99, Integer.MAX_VALUE, Integer.MAX_VALUE, rungs, page, 5 - own, new TrophyBoard.View(best, own == 0 ? 999_999 : own), any, any)));
            }
            // Rangaufstieg (Effektarchiv V1): Zwischenbilder beim Aufladen, mit Welle, beim Wechsel und beim Restfortschritt
            if (own > 0) {
                int from = ls[own - 1].min() + (ls[own].min() - ls[own - 1].min()) / 2, now = ls[own].min() + 34;
                Trophies end = new Trophies(999_999_999_999L, 99_999_999L, now, .1, Integer.MAX_VALUE, Integer.MAX_VALUE, rungs, PvpPanel.RANK, own,
                        new TrophyBoard.View(best, own), any, any);
                for (int tick : new int[]{0, 20, 41, 46, 55, 63, 65, 80, 98, 109})
                    reg.accept("SMP Rangaufstieg " + ls[own].label() + " Tick " + tick, () -> PvpPanel.rankFrame(end, from, own - 1, own, tick));
            }
            if (own == 0) reg.accept("SMP Rangliste leer", () -> PvpPanel.trophies(new Trophies(0, 0, 0, 0, 0, 0, rungs, PvpPanel.BOARD, 0,
                    TrophyBoard.View.EMPTY, any, any)));
        }
        List<Fighter> fs = new ArrayList<>();
        for (int i = 0; i < 60; i++) fs.add(new Fighter("_WWWWWWWWWWWWWWW", i % 16, i % 2 == 0, i % 2 == 0 ? null : no));
        reg.accept("SMP Duelle", () -> PvpPanel.duels(new Duels(999_999_999_999L, 99_999_999L, "_WWWWWWWWWWWWWWW", no, fs, Canvas.Paging.sample(1))));
        reg.accept("SMP Duelle leer", () -> PvpPanel.duels(new Duels(0, 0, null, null, List.of(), Canvas.Paging.FIRST)));
        List<Entrant> names = new ArrayList<>();
        for (int i = 0; i < 64; i++) names.add(new Entrant("_WWWWWWWWWWWWWWW", i % 16));
        reg.accept("SMP Turnier", () -> PvpPanel.tournament(new Tournament(999_999_999_999L, 99_999_999L, "W".repeat(30), Ui2.GOLD, 999_999_999_999L, 99_999,
                names, true, true, no, no, Canvas.Paging.sample(1))));
        reg.accept("SMP Turnier leer", () -> PvpPanel.tournament(new Tournament(0, 0, "Kein Turnier", Ui2.SOFT, 0, 0, List.of(), false, false, no, null,
                Canvas.Paging.FIRST)));
        List<Policy> pol = new ArrayList<>();
        for (int i = 0; i < 20; i++) pol.add(new Policy("-29999999 / 320 / 29999999", "W".repeat(20), 999_999_999L, 999_999_999L, 99_999, i == 0, no));
        reg.accept("SMP Versicherung", () -> insurance(new Insurance(100, 100, 999, pol, Canvas.Paging.sample(1))));
        reg.accept("SMP Versicherung leer", () -> insurance(new Insurance(50, 10, 1, List.of(), Canvas.Paging.FIRST)));
        List<Wanted> wl = new ArrayList<>();
        for (int i = 0; i < 24; i++) wl.add(new Wanted("_WWWWWWWWWWWWWWW", 999_999_999_999L, "W".repeat(40)));
        reg.accept("SMP Steckbriefe", () -> bounties(wl, Canvas.Paging.sample(1)));
        reg.accept("SMP Steckbriefe leer", () -> bounties(List.of()));
    }

    public static Canvas bounties(List<Wanted> list) {
        return bounties(list, Canvas.Paging.FIRST);
    }

    public static Canvas bounties(List<Wanted> all, Canvas.Paging paging) {
        List<Wanted> list = Canvas.slice(all, paging, WANTED_PER);
        Canvas c = new Canvas(W).heading("Steckbriefe", RED);
        c.box(0, 0, W, 54, KitData.Box.RED);
        c.icon(10, 11, KitData.Icon.SKULL_BANNER_PATTERN, true);
        c.headline(50, 12, "Gesucht", RED);
        c.text(50, 36, "Kopfgeld aussetzen: /bounty <Spieler> <Betrag>", TextColor.color(0xC08080), false);
        int y = 60, cols = 2, cw = (W - 4) / cols, ch = 66;
        for (int i = 0; i < list.size(); i++) {
            Wanted w = list.get(i);
            int x = (i % cols) * (cw + 4), wy = y + (i / cols) * (ch + 4);
            c.box(x, wy, cw, ch, KitData.Box.PAPER);
            String g = "GESUCHT";
            c.title(x + (cw - Canvas.titleWidth(g)) / 2, wy + 6, g, false, INK_RED);
            String n = Canvas.fit(Canvas.lit(w.name()), true, cw - 10);
            c.textFlat(x + (cw - Canvas.width(n, true)) / 2, wy + 28, n, INK, true);
            String b = Msg.coins(w.bounty()) + "$";
            c.textFlat(x + (cw - Canvas.width(b, true)) / 2, wy + 40, b, INK_RED, true);
            String wh = Canvas.fit(w.where(), false, cw - 10);
            c.textFlat(x + (cw - Canvas.width(wh, false)) / 2, wy + 52, wh, INK_LIGHT, false);
        }
        if (list.isEmpty()) c.text(4, y, "Keine Steckbriefe. Gerade wird niemand gesucht.", TextColor.color(0xC08080), false);
        else c.pager(y + ((list.size() + cols - 1) / cols) * (ch + 4), paging, all.size(), WANTED_PER, CREAM, TextColor.color(0xC08080));
        return c;
    }
}
