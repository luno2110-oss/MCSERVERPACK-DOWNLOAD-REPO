package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.gui.BattlepassScreen.Actions;
import de.kuby.kubyplugins.gui.BattlepassScreen.Cell;
import de.kuby.kubyplugins.gui.BattlepassScreen.Slot;
import de.kuby.kubyplugins.gui.BattlepassScreen.Tab;
import de.kuby.kubyplugins.gui.BattlepassScreen.View;
import de.kuby.kubyplugins.service.BattlepassService;
import de.kuby.kubyplugins.service.BattlepassService.Quest;
import de.kuby.kubyplugins.service.BattlepassService.QuestState;
import de.kuby.kubyplugins.service.BattlepassService.Reward;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.ItemNames;
import de.kuby.kubyplugins.ui.Ui2;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.ui.Ui2.*;

/**
 * Battlepass (SMP) in der UI 2.0, Archiv „Kuby-Battlepass-Schatzkammer“ (ChatGPT, 23.12.2026): Belohnungen, Aufgaben und
 * Premium auf 360 × 288. Daten und Klicks kommen unverändert aus {@link BattlepassScreen}; der Skypass (Skyblock) behält
 * dort sein eigenes Aussehen. Anordnung nach tools/assets/ui2/pass/Layout.java.
 */
final class BattlepassPanel {
    private BattlepassPanel() {}

    /** So viele Aufgaben haben Platz (Standard: 4 je Tag, 6 je Woche); mehr zeigt weiter die alte Ansicht. */
    private static final int DAILY = 4, WEEKLY = 6;
    private static final int BLUE = 0xdce9fc, BAR = 150;
    private static final TextColor NO_TINT = TextColor.color(0xFFFFFF);

    static boolean fits(View v) {
        return v.look() == BattlepassScreen.BATTLE && v.daily().size() <= DAILY && v.weekly().size() <= WEEKLY;
    }

    static Canvas render(View v, Actions a) {
        Ui2 u = new Ui2(v.look().name());
        u.questBanner(switch (v.tab()) {
            case REWARDS -> "schatz";
            case PREMIUM -> "schatz_hoch";
            case QUESTS -> null;
        });
        head(u, v, a);
        switch (v.tab()) {
            case REWARDS -> rewards(u, v, a);
            case QUESTS -> quests(u, v);
            case PREMIUM -> premium(u, v, a);
        }
        return u.canvas();
    }

    private static Consumer<Player> on(Actions a, java.util.function.Function<Actions, Consumer<Player>> f) {
        return a == null ? null : f.apply(a);
    }

    private static void head(Ui2 u, View v, Actions a) {
        boolean en = v.english();
        String left = v.seasonLeft() < 0 ? "" : en ? " · " + time(v.seasonLeft(), true, false) + " left" : " · noch " + time(v.seasonLeft(), false, false);
        u.header("battlepass", "bp", "Season " + v.season() + left, 0xffd18c);
        u.sprite("btn_90_16_" + (v.premium() ? "royal" : "dark"), 230, 9);
        u.mid(v.premium() ? "bp_premium12" : "bp_free12", 240, 17);
        u.center(281, 14, v.premium() ? "Premium-Pass" : "Free-Pass", LABEL, 71, v.premium() ? GOLD : BLUE);
        if (v.tab() != Tab.PREMIUM) u.hit(230, 9, 90, 18, on(a, x -> x.tab(Tab.PREMIUM)), BattlepassScreen.passTip(v));
        u.mid("juwelen", 238, 36);
        u.wallet(32, num(v.jewels()), GREEN);
        int i = 0;
        for (Tab t : Tab.values()) {
            boolean now = v.tab() == t;
            String label = BattlepassScreen.tabLabel(t, en);
            u.button(10 + i++ * 114, 54, 111, 27, now ? "gold" : "dark", null, label, now ? GOLD : WHITE, now ? null : on(a, x -> x.tab(t)), now ? null : label);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Belohnungen
    // ---------------------------------------------------------------------------------------------------------------

    private static void rewards(Ui2 u, View v, Actions a) {
        boolean en = v.english(), max = v.level() >= BattlepassService.MAX_LEVEL;
        u.banner(90, (en ? "Level " : "Stufe ") + v.level(), FEATURE, 160, TITLE_GOLD);
        u.meter(AXIS - BAR / 2, 105, BAR, max ? 1 : (double) v.points() / Math.max(1, v.perLevel()), false, true);
        u.banner(117, max ? en ? "Highest level reached" : "Höchste Stufe erreicht"
                : num(v.points()) + " / " + num(v.perLevel()) + (en ? " pass XP" : " Pass-XP"), STRONG, 151, CREAM);
        for (int i = 0; i < 2; i++) {
            int y = 137 + 63 * i;
            u.mid(i == 0 ? "bp_free30" : "bp_premium30", 31, y + 13);
            u.center(31, y + 29, i == 0 ? "Free" : "Premium", LABEL, 43, i == 0 ? BLUE : GOLD);
        }
        int first = v.page() * BattlepassScreen.PER_PAGE + 1, count = Math.min(v.free().size(), v.prem().size());
        if (count > 0 && count <= 2) showcase(u, v, v.prem().get(count - 1));
        for (int i = 0; i < count; i++) {
            int n = first + i, x = 54 + 42 * i;
            if (i < count - 1) u.sprite("hline", x + 20, 186);
            u.sprite("btn_20_16_" + (n == v.level() ? "gold" : n < v.level() ? "blue" : "dark"), x + 10, 180);
            u.center(x + 20, 185, String.valueOf(n), LABEL, 18, n == v.level() ? GOLD : n < v.level() ? AQUA : SOFT);
            slot(u, v, a, x, 137, v.free().get(i), false);
            slot(u, v, a, x, 200, v.prem().get(i), true);
        }
        if (count > 0) u.left(15, 262, 102, (en ? "Levels " : "Stufen ") + first + "–" + (first + count - 1), LABEL, SOFT);
        u.pager(AXIS, 252, 27, v.page(), v.pages(), pg -> on(a, x -> x.page(pg)));
        boolean ready = v.claimable() > 0;
        u.button(238, 252, 111, 27, ready ? "gold" : "off", "chest18", ready ? (en ? "Claim (" : "Abholen (") + v.claimable() + ")" : en ? "Claimed" : "Abgeholt",
                ready ? GOLD : SOFT, ready ? on(a, Actions::claim) : null, ready ? BattlepassScreen.claimTip(en) : null);
    }

    private static void slot(Ui2 u, View v, Actions a, int x, int y, Cell cell, boolean premium) {
        Slot s = cell.state();
        boolean ready = s == Slot.READY, done = s == Slot.CLAIMED;
        u.sprite("row_cell_40_" + (s == Slot.EMPTY ? "off" : ready ? "gold" : done ? "green" : premium ? "royal" : "dark"), x, y);
        if (s == Slot.EMPTY) {
            u.center(x + 20, y + 16, "–", STRONG, 22, 0x8293ab);
            return;
        }
        Reward r = cell.rewards().get(0);
        if (!u.pic(icon(r), 24, x + 20, y + 15)) BattlepassScreen.drawReward(u.canvas(), x + 12, y + 7, r, false, NO_TINT, BattlepassScreen.mode(v.look()));
        int more = cell.rewards().size();
        u.center(x + 20, y + 28, more > 1 ? more + (v.english() ? " extras" : " Extras") : num(amount(r)) + (r.type().equals("XP") ? " XP" : ""), LABEL, 36,
                ready ? GOLD : done ? GREEN : CREAM);
        if (!ready) u.mid(done ? "check10" : "ui_schloss", x + 34, y + 6);
        u.hit(x, premium ? 198 : 135, 40, 45, ready ? on(a, Actions::claim) : s == Slot.NO_PREMIUM ? on(a, t -> t.tab(Tab.PREMIUM)) : null,
                BattlepassScreen.slotTip(v, cell, premium));
    }

    /** Letzte Seite: neben den ein oder zwei Stufen, was die letzte Premium-Stufe gibt. */
    private static void showcase(Ui2 u, View v, Cell last) {
        u.row(204, 102, 145, 137);
        u.mid("bp_premium24", 247, 151);
        u.center(247, 165, "Premium · " + (v.english() ? "Level " : "Stufe ") + last.level(), FEATURE, 190, TITLE_GOLD);
        List<Reward> gifts = last.rewards();
        int n = Math.min(3, gifts.size());
        for (int j = 0; j < n; j++) {
            Reward r = gifts.get(j);
            int cx = 247 + 65 * j - 65 * (n - 1) / 2;
            if (!u.pic(icon(r), 39, cx, 196))
                BattlepassScreen.drawReward(u.canvas(), cx - 16, 180, r, true, NO_TINT, BattlepassScreen.mode(v.look()));
            u.center(cx, 216, num(amount(r)) + " ×", STRONG, 60, GOLD);
            u.center(cx, 227, name(r, v.english()), COMPACT, 62, j == 0 ? SOFT : j == 1 ? GREEN : GOLD);
        }
    }

    /** Symbol aus dem Archiv ohne Größe, null: eigenes Bild aus der Konfiguration oder kein passendes. */
    private static String icon(Reward r) {
        if (!r.icon().isEmpty() && !r.icon().equals("bp_key")) return null;
        String v = r.value().split(":")[0].trim();
        return switch (r.type()) {
            case "XP" -> "ui_xp";
            case "JEWELS" -> "juwelen";
            case "COINS" -> "gold";
            case "KEY" -> v.equals("vote") || v.equals("keyall") ? v : "crate_" + v.toLowerCase(Locale.ROOT);
            case "ITEM" -> switch (v.toUpperCase(Locale.ROOT)) {
                case "IRON_PICKAXE" -> "ironpick";
                case "DIAMOND_PICKAXE" -> "pick";
                case "NETHERITE_PICKAXE" -> "darkpick";
                case "DIAMOND_SWORD" -> "blade";
                case "GOLDEN_APPLE" -> "apple";
                case "DIAMOND" -> "diamond";
                case "ENDER_PEARL" -> "pearl";
                case "TOTEM_OF_UNDYING" -> "totem";
                case "NETHERITE_INGOT" -> "ingot";
                case "BLAZE_ROD" -> "rod";
                case "SHULKER_SHELL" -> "shell";
                default -> null;
            };
            default -> null;
        };
    }

    static long amount(Reward r) {
        String[] p = r.value().split(":");
        try {
            return switch (r.type()) {
                case "XP", "JEWELS", "COINS" -> Long.parseLong(p[0].trim());
                case "KEY", "ITEM" -> p.length > 1 ? Long.parseLong(p[1].trim()) : 1;
                default -> 1;
            };
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** Name ohne Menge („Legendär-Key“, „Netheritbarren“). */
    private static String name(Reward r, boolean en) {
        if (!r.name().isEmpty()) return r.name().replaceFirst("^\\d+x ", "");
        return switch (r.type()) {
            case "XP" -> "XP";
            case "JEWELS" -> en ? "Jewels" : "Juwelen";
            case "COINS" -> "Coins";
            case "ITEM" -> {
                Material m = Material.matchMaterial(r.value().split(":")[0]);
                String raw = r.value().split(":")[0].toLowerCase(Locale.ROOT).replace('_', ' ');
                yield m != null && !en ? ItemNames.de(m) : raw.isEmpty() ? "?" : Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
            }
            default -> en ? "Special reward" : "Extra";
        };
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Aufgaben (reine Anzeige, die Punkte kommen von selbst)
    // ---------------------------------------------------------------------------------------------------------------

    private static void quests(Ui2 u, View v) {
        boolean en = v.english();
        for (int g = 0; g < 2; g++) {
            List<QuestState> list = g == 0 ? v.daily() : v.weekly();
            int y = g == 0 ? 83 : 151, tint = g == 0 ? AQUA : GOLD;
            u.mid(g == 0 ? "daily12" : "weekly12", 21, y + 5);
            u.left(31, y + 2, 130, g == 0 ? en ? "Daily quests" : "Tagesaufgaben" : en ? "Weekly quests" : "Wochenaufgaben", STRONG, tint);
            u.right(345, y + 2, 155, (en ? "New in " : "Neu in ") + time(g == 0 ? v.dailyLeft() : v.weeklyLeft(), en, true), COMPACT, SOFT);
            for (int i = 0; i < list.size(); i++) {
                QuestState q = list.get(i);
                int x = 10 + i % 2 * 172, top = y + 13 + i / 2 * 27, goal = q.quest().target();
                boolean done = q.done() || q.progress() >= goal;
                u.row(168, 26, x, top);
                if (!u.pic(icon(q.quest(), g == 1), 18, x + 15, top + 13))
                    BattlepassScreen.drawIcon(u.canvas(), x + 7, top + 5, q.quest().icon().isEmpty() ? "paper" : q.quest().icon(), false, NO_TINT);
                String label = q.quest().label(en);
                u.left(x + 28, top + 4, 90, label, LABEL, done ? GREEN : WHITE);
                u.right(x + 161, top + 4, 46, "+" + num(q.quest().points()) + " XP", COMPACT, done ? GREEN : tint);
                u.meter(x + 28, top + 15, 84, (double) q.progress() / Math.max(1, goal), done, false);
                u.right(x + 161, top + 14, 45, Ui2.count(Math.min(q.progress(), goal), goal, 45), SMALL, done ? GREEN : SOFT);
                // gekürzter Name: ganz im Tooltip
                if (!Ui2.fits(label, 90)) u.hit(x, (top + 9) / 9 * 9, 168, 18, null, label);
            }
        }
        u.mid("star18", 86, 265);
        u.center(189, 262, en ? "You get pass XP automatically" : "Pass-XP erhältst du automatisch", LABEL, 245, CREAM);
    }

    private static String icon(Quest q, boolean week) {
        String arg = q.arg() == null ? "" : q.arg().toUpperCase(Locale.ROOT);
        return switch (q.type().toUpperCase(Locale.ROOT)) {
            case "KILL" -> switch (arg) {
                case "ZOMBIE", "MONSTER" -> "zombie";
                case "SKELETON" -> "skeleton";
                case "CREEPER" -> "creeper";
                case "ENDERMAN" -> "enderman";
                case "BOSS" -> "knight";
                default -> "swords";
            };
            case "DUEL" -> "blade";
            case "MINE" -> arg.equals("LOG") ? null : week ? "pick" : "ironpick";
            case "COLLECT" -> "ironpick";
            case "CRATE" -> "chest";
            case "LEVELS" -> "ui_xp";
            case "PLAYTIME" -> "rad_uhr";
            case "TRAVEL" -> "spawn";
            case "VOTE" -> "vote";
            default -> null;
        };
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Premium und Stufen kaufen
    // ---------------------------------------------------------------------------------------------------------------

    private static void premium(Ui2 u, View v, Actions a) {
        boolean en = v.english(), yes = "premium".equals(v.armed()) && !v.premium(), confirm = "levels".equals(v.armed());
        u.banner(92, "Premium-Pass", FEATURE, 168, TITLE_GOLD);
        u.banner(106, v.perks(), REGULAR, 179, CREAM);
        u.banner(118, v.premCount() + (en ? " instead of " : " statt ") + v.freeCount() + (en ? " reward levels" : " Belohnungsstufen"), COMPACT, 178, 0xffdbad);
        String label = v.premium() ? en ? "Premium active" : "Premium aktiv"
                : (yes ? en ? "Sure? · " : "Sicher? · " : en ? "Unlock · " : "Freischalten · ") + num(v.premiumPrice());
        u.axisButton(AXIS - BAR / 2, 126, BAR, 27, v.premium() ? "green" : yes ? "gold" : "royal", v.premium() ? "check12" : "juwelen12", label,
                v.premium() ? GREEN : yes ? GOLD : CREAM, v.premium() ? null : on(a, Actions::premium), v.premium() ? null : BattlepassScreen.premiumTip(v));
        u.row(342, 70, 9, 170);
        u.mid("star21", 29, 185);
        u.left(45, 181, 137, en ? "Buy levels" : "Stufen kaufen", STRONG, CREAM);
        u.right(340, 181, 150, num(v.levelPrice()) + (en ? " jewels per level" : " Juwelen pro Stufe"), LABEL, GREEN);
        int amount = v.amount(), max = Math.max(1, v.leftToday());
        int[] at = {17, 48, 150, 181}, delta = {-5, -1, 1, 5};
        for (int i = 0; i < 4; i++) {
            int d = delta[i];
            boolean ok = amount + d >= 1 && amount + d <= max;
            String t = (d > 0 ? "+" : "") + d;
            u.button(at[i], 198, 30, 27, ok ? "dark" : "off", null, t, ok ? WHITE : DIM, ok ? on(a, x -> x.amount(d)) : null,
                    ok ? t + BattlepassScreen.levels(Math.abs(d), en) : null);
        }
        u.center(114, 208, amount + BattlepassScreen.levels(amount, en), STRONG, 68, GOLD);
        u.button(216, 198, 126, 27, confirm ? "gold" : "blue", "juwelen12", (confirm ? en ? "Sure? · " : "Sicher? · " : en ? "Buy · " : "Kaufen · ")
                + num(v.levelPrice() * amount), confirm ? GOLD : WHITE, on(a, Actions::buy), BattlepassScreen.levelsTip(v));
        u.center(180, 227, en ? num(v.leftToday()) + " left today · Bought levels give no XP"
                : "Heute noch " + num(v.leftToday()) + " · Gekaufte Stufen geben keine XP", COMPACT, 306, SOFT);
        u.center(180, 262, yes || confirm ? en ? "Click again within 8 seconds" : "Innerhalb von 8 Sekunden erneut klicken"
                : en ? "Premium also covers levels you already reached" : "Premium gilt auch für bereits erreichte Stufen", LABEL, 318, yes || confirm ? GOLD : CREAM);
    }
}
