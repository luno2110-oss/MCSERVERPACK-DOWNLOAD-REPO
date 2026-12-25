package de.kuby.kubyplugins.command;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.casino.CasinoScreens;
import de.kuby.kubyplugins.gui.CosmeticsScreen;
import de.kuby.kubyplugins.gui.CrateScreens;
import de.kuby.kubyplugins.gui.FriendsScreen;
import de.kuby.kubyplugins.gui.PlaytimeScreen;
import de.kuby.kubyplugins.gui.StatsScreen;
import de.kuby.kubyplugins.service.CosmeticService;
import de.kuby.kubyplugins.service.SurvivalHelp;
import de.kuby.kubyplugins.support.SupportScreen;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * /kp selftest (Konsole): baut alle Grafik-Menüs und die Eingabe-Dialoge mit dem echten Server-Code, ohne sie
 * zu zeigen. Prüft so die Regeln von Paper für Dialoge (z. B. Pause/after_action, Breiten, Eingaben). Der CI-Server-Test
 * ruft das nach dem Start auf und sucht im Log nach "SELFTEST FEHLER".
 */
final class SelfTest {

    private SelfTest() {
    }

    private static final Consumer<Player> NO = p -> { };

    static void run(KubyPlugins plugin, CommandSender out) {
        List<String> fails = new ArrayList<>();
        List<String> layout = new ArrayList<>();
        List<String> bedrock = new ArrayList<>();
        StringBuilder forms = new StringBuilder();
        int[] ok = {0};
        int[] scroll = {0, 0};
        int[] bf = {0, 0, 0};   // Formulare, Knöpfe, Knöpfe mit Bild
        java.util.function.BiConsumer<String, Supplier<Canvas>> canvas = (name, c) -> {
            try {
                Canvas cv = c.get();
                for (String issue : cv.lint()) layout.add(name + ": " + issue);
                // Bedrock: dasselbe Menü als Formular (Knopf je klickbarem Bereich, lesbare Beschriftung)
                de.kuby.kubyplugins.bedrock.FormModel.Model fm = de.kuby.kubyplugins.bedrock.FormModel.of(cv);
                long clicks = cv.clicks().stream().filter(k -> k.action() != null || k.url() != null).count();
                if (fm.buttons().size() != clicks) bedrock.add(name + ": " + fm.buttons().size() + " Knöpfe statt " + clicks);
                if (fm.content().isEmpty() && fm.buttons().isEmpty()) bedrock.add(name + ": leeres Formular");
                for (de.kuby.kubyplugins.bedrock.FormModel.Button b : fm.buttons()) {
                    String t = de.kuby.kubyplugins.bedrock.FormModel.plain(b.text().replaceAll("§.", ""));
                    if (t.isEmpty() || t.equals("›")) bedrock.add(name + ": Knopf ohne Beschriftung (" + b.hover() + ")");
                    if (b.image() != null) bf[2]++;
                }
                bf[0]++;
                bf[1] += fm.buttons().size();
                forms.append("=== ").append(name).append(" | ").append(fm.title()).append('\n').append(fm.content()).append('\n');
                for (de.kuby.kubyplugins.bedrock.FormModel.Button b : fm.buttons()) {
                    forms.append("  [").append(b.text().replace("\n", " / ")).append("]").append(b.image() == null ? "" : " <" + b.image() + ">").append('\n');
                }
                Dialog d = UiDialog.dialog(null, cv, 330);
                if (d == null) throw new IllegalStateException("kein Dialog");
                String anim = UiDialog.checkAnimation(cv, 330);
                if (anim != null) fails.add(name + ": Öffnen-Animation: " + anim);
                // Fenster, die bei GUI-Größe 3 auf 1080p (360 px hoch) scrollen müssen: Kopf 33 px, Fuß 33 px mit dem
                // Zurück-Knopf unten, 5 px ohne ihn (Fenster mit eigenem Zurück-Pfeil), dazu ~4 px Rand
                // Messung mit Mindesthöhe 330 wie die meisten Familien: die Auffüllung darf nie selbst zum Scrollen führen
                int bh = UiDialog.bodyHeight(cv, 330);
                int room = UiDialog.room(UiDialog.escBack(cv));
                scroll[1]++;
                if (bh > room) {
                    scroll[0]++;
                    plugin.getLogger().info("[Scrollen] " + name + ": " + bh + " px (Platz " + room + ")");
                }
                ok[0]++;
            } catch (Throwable t) {
                fails.add(name + ": " + t);
            }
        };
        SurvivalHelp.Actions ha = new SurvivalHelp.Actions() {
            public Consumer<Player> page(int index) { return NO; }
            public Consumer<Player> act(int index) { return NO; }
            public Consumer<Player> overview() { return NO; }
        };
        canvas.accept("Hilfe-Übersicht", () -> SurvivalHelp.overview(ha));
        for (int i = 0; i < SurvivalHelp.pageIds().size(); i++) {
            int k = i;
            canvas.accept("Hilfe " + SurvivalHelp.pageIds().get(i), () -> SurvivalHelp.screen(k, ha));
        }
        for (de.kuby.kubyplugins.casino.SlotTheme th : de.kuby.kubyplugins.casino.SlotTheme.ALL) {
            canvas.accept("Casino-Gewinntabelle " + th.key, () -> CasinoScreens.slotsPaytable(th, 100000, 100));
            canvas.accept("Casino-Gewinntabelle " + th.key + " 5000", () -> CasinoScreens.slotsPaytable(th, 2500000, 5000));
        }
        canvas.accept("Roulette-Verlauf", () -> CasinoScreens.rouletteHistory(List.of(0, 17, 32), NO));
        // Casino-Hilfe mit allen Reitern (v2.07: zwölf Seiten, Reiter in zwei Reihen)
        CasinoScreens.HelpActions hla = new CasinoScreens.HelpActions() {
            @Override
            public java.util.function.Consumer<org.bukkit.entity.Player> tab(int index) {
                return pl -> {};
            }

            @Override
            public java.util.function.Consumer<org.bukkit.entity.Player> travel() {
                return pl -> {};
            }
        };
        List<String> helpTabs = List.of("Casino", "Blackjack", "Roulette", "Slots", "Crash", "Plinko", "Rennen", "Losbude", "Poker", "Glücksrad",
                "Chip-Shop", "Rangliste");
        canvas.accept("Casino-Hilfe Poker", () -> CasinoScreens.help(new CasinoScreens.HelpView("POKER", "Texas Hold'em in der VIP-Lounge, bis 6 Spieler",
                de.kuby.kubyplugins.ui.KitData.Icon.CHIP_GREEN,
                List.of("Rechtsklick auf einen freien Stuhl oder /poker sitzen <Chips>: du kaufst dich mit Chips ein (ohne Angabe 100 Big Blinds).",
                        "Jeder bekommt zwei Karten, dazu kommen fünf offene in der Mitte. Die beste Hand aus fünf Karten gewinnt den Pot.",
                        "Bist du dran, klickst du die Knöpfe vor deinem Platz: Fold, Check, Call, Raise oder All-in.",
                        "Blinds je Tisch: Grün 5/10 (Buy-in bis 100.000), Rot 5.000/10.000 (Buy-in bis 500.000), Violett 25.000/50.000 (Buy-in bis 1.000.000).",
                        "Pause behält deinen Platz, Nachkaufen geht zwischen den Händen. Beim Aufstehen nimmst du deinen Stack mit."),
                List.of(new String[]{"/poker sitzen <Chips>", "Am nächsten Tisch hinsetzen"}, new String[]{"/poker raise <Betrag>", "Erhöhen (oder fold, check, call, allin)"},
                        new String[]{"/poker aufstehen", "Aufstehen, Stack mitnehmen"}),
                List.of(), null, helpTabs, 8), hla));
        CasinoScreens.PlinkoActions pla = new CasinoScreens.PlinkoActions() {
            public Consumer<Player> risk(int i) { return NO; }
            public Consumer<Player> level(int i) { return NO; }
            public Consumer<Player> custom() { return NO; }
            public Consumer<Player> drop() { return NO; }
        };
        for (de.kuby.kubyplugins.casino.Plinko.Risk rk : de.kuby.kubyplugins.casino.Plinko.Risk.values()) {
            List<CasinoScreens.PlinkoResult> rec = new java.util.ArrayList<>();
            for (int sl : new int[]{6, 0, 3, 12, 7, 5, 9, 6, 2, 10, 11}) rec.add(new CasinoScreens.PlinkoResult(rk.mult(sl), sl, Math.round(5000 * rk.mult(sl)) - 5000));
            canvas.accept("Plinko " + rk.label, () -> CasinoScreens.plinko(new CasinoScreens.PlinkoView(12_345_678, rk, 5000,
                    de.kuby.kubyplugins.casino.PlinkoService.LEVELS, 5, "3 Kugeln im Fall", rec, 10, 15_000), pla));
        }
        CasinoScreens.RaceActions rca = new CasinoScreens.RaceActions() {
            public Consumer<Player> bet(int lane, boolean place) { return NO; }
            public Consumer<Player> chip(int index) { return NO; }
            public Consumer<Player> custom() { return NO; }
            public Consumer<Player> clear() { return NO; }
        };
        {
            java.util.Random rr = new java.util.Random(3);
            var rf = de.kuby.kubyplugins.casino.HorseRace.field(rr);
            long[][] stake = new long[6][2];
            stake[2][0] = 1000;
            stake[4][1] = 250;
            List<CasinoScreens.RaceBetLine> mine = List.of(new CasinoScreens.RaceBetLine(2, false, 1000, rf.winOdds()[2]),
                    new CasinoScreens.RaceBetLine(4, true, 250, rf.placeOdds()[4]), new CasinoScreens.RaceBetLine(4, false, 15000, rf.winOdds()[4]));
            canvas.accept("Pferderennen offen", () -> CasinoScreens.race(new CasinoScreens.RaceView(12_345_678, rf, stake, mine, 5, 15000,
                    "Wetten offen · Start in 23 s", true, List.of(2, 0, 4, 2, 1, 5, 3, 0, 1, 2, 3), 10, 60_000), rca));
            canvas.accept("Pferderennen läuft", () -> CasinoScreens.race(new CasinoScreens.RaceView(0, rf, new long[6][2], List.of(), 2, 100,
                    "Das Rennen läuft", false, List.of(), 10, 20_000), rca));
        }
        canvas.accept("Plinko leer, eigener Einsatz", () -> CasinoScreens.plinko(new CasinoScreens.PlinkoView(0, de.kuby.kubyplugins.casino.Plinko.Risk.MITTEL,
                2500, new long[]{10, 50, 100, 500, 1000, 5000, 15000}, -1, "Wähle Risiko und Einsatz, dann BALL", List.of(), 10, 15_000), pla));
        // Billard (8-Ball, 07.12.): Dialog in allen Zuständen, dazu Physik und Regeln ohne Welt
        CasinoScreens.BillardActions bla = new CasinoScreens.BillardActions() {
            public Consumer<Player> stake(int i) { return NO; }
            public Consumer<Player> accept() { return NO; }
            public Consumer<Player> withdraw() { return NO; }
            public Consumer<Player> resign() { return NO; }
            public Consumer<Player> solo(int i) { return NO; }
        };
        long[] bst = de.kuby.kubyplugins.casino.BilliardService.STAKES;
        String[] bn = {"Wwwwwwwwwwwwwwww", "Spieler_Zwei"};
        canvas.accept("Billard frei", () -> CasinoScreens.billard(new CasinoScreens.BillardView(12_345_678, "8-Ball · 1 gegen 1 um Chips", 0, bst,
                0, 0, 5, new String[2], new String[2], new int[2], -1, false, 1.8, "Bruno (KI)"), bla));
        canvas.accept("Billard annehmen", () -> CasinoScreens.billard(new CasinoScreens.BillardView(900, bn[0] + " sucht einen Gegner", 1, bst,
                50_000, 95_000, 5, bn, new String[2], new int[2], -1, false, 1.8, "Bruno (KI)"), bla));
        canvas.accept("Billard wartet", () -> CasinoScreens.billard(new CasinoScreens.BillardView(900, "Du wartest auf einen Gegner", 2, bst,
                1_000, 1_900, 5, bn, new String[2], new int[2], -1, false, 1.8, "Bruno (KI)"), bla));
        canvas.accept("Billard Partie", () -> CasinoScreens.billard(new CasinoScreens.BillardView(900, "Am Zug: " + bn[1], 4, bst,
                10_000, 19_000, 5, bn, new String[]{"Volle (1–7)", "Halbe (9–15)"}, new int[]{0, 5}, 1, false, 1.8, "Bruno (KI)"), bla));
        canvas.accept("Billard Solo", () -> CasinoScreens.billard(new CasinoScreens.BillardView(900, "Am Zug: Bruno (KI)", 4, bst,
                5_000, 9_000, 5, new String[]{bn[0], "Bruno (KI)"}, new String[]{"Halbe (9–15)", "Volle (1–7)"}, new int[]{3, 2}, 1, true, 1.8,
                "Bruno (KI)"), bla));
        {
            java.util.Random r = new java.util.Random(7);
            de.kuby.kubyplugins.casino.Pool8 g = new de.kuby.kubyplugins.casino.Pool8(r);
            if (!g.place(de.kuby.kubyplugins.casino.Pool8.HEAD_X, 0)) fails.add("Billard: Weiße lässt sich zum Anstoß nicht setzen");
            g.shoot(1, 0.003, 1.0);
            int t = 0;
            while (g.tick() && t < 1200) t++;
            if (t >= 1200) fails.add("Billard: Kugeln kommen nach dem Anstoß nicht zur Ruhe");
            g.finish();
            for (de.kuby.kubyplugins.casino.Pool8.Ball b : g.balls) {
                if (!b.in && (Math.abs(b.x) > de.kuby.kubyplugins.casino.Pool8.L / 2 + 1e-3 || Math.abs(b.y) > de.kuby.kubyplugins.casino.Pool8.W / 2 + 1e-3)) {
                    fails.add("Billard: Kugel " + b.n + " liegt nach dem Anstoß außerhalb des Tisches");
                }
            }
            if (g.phase == de.kuby.kubyplugins.casino.Pool8.Phase.OVER) fails.add("Billard: der Anstoß beendet die Partie");
            // Weiße direkt in die Ecktasche: Foul, Wechsel, Gegner hat die Kugel in der Hand
            de.kuby.kubyplugins.casino.Pool8 f = new de.kuby.kubyplugins.casino.Pool8(new java.util.Random(3));
            f.place(-1.0, -0.4);
            double[] pk = de.kuby.kubyplugins.casino.Pool8.POCKETS[0];
            f.shoot(pk[0] + 1.0, pk[1] + 0.4, 0.5);
            t = 0;
            while (f.tick() && t < 1200) t++;
            de.kuby.kubyplugins.casino.Pool8.Shot sh = f.finish();
            if (!sh.foul() || f.turn != 1 || !f.ballInHand || f.cue().in) {
                fails.add("Billard: versenkte Weiße ist kein Foul mit Wechsel und Kugel in der Hand (Foul " + sh.foul() + ", am Zug " + f.turn + ")");
            }
            // Solo-KI (08.12.): KI gegen KI über viele Stöße – keine Fehler, Kugeln fallen, die Partie kommt voran
            int potted = 0, shots = 0, over = 0;
            for (int game = 0; game < 4; game++) {
                java.util.Random ar = new java.util.Random(11 + game);
                de.kuby.kubyplugins.casino.Pool8 a = new de.kuby.kubyplugins.casino.Pool8(ar);
                for (int k = 0; k < 120 && a.phase != de.kuby.kubyplugins.casino.Pool8.Phase.OVER; k++) {
                    String err = de.kuby.kubyplugins.casino.BilliardService.aiShot(a, ar, 1.2);
                    if (err != null) {
                        fails.add("Billard-KI: " + err);
                        break;
                    }
                    shots++;
                    t = 0;
                    while (a.tick() && t < 2400) t++;
                    if (t >= 2400) {
                        fails.add("Billard-KI: Kugeln kommen nicht zur Ruhe");
                        break;
                    }
                    potted += a.finish().potted().size();
                }
                if (a.phase == de.kuby.kubyplugins.casino.Pool8.Phase.OVER) over++;
            }
            if (potted < 12) fails.add("Billard-KI: in " + shots + " Stößen nur " + potted + " Kugeln versenkt (zu schwach)");
            if (over < 2) fails.add("Billard-KI: nur " + over + " von 4 Partien KI gegen KI beendet");
            String ctl = de.kuby.kubyplugins.casino.BilliardService.controlsTest();
            if (ctl != null) fails.add("Billard-Steuerung: " + ctl);
            plugin.getLogger().info("[Billard-KI] 4 Partien KI gegen KI: " + shots + " Stöße, " + potted + " Kugeln versenkt, " + over + " beendet");
        }
        FriendsScreen.Actions fa = new FriendsScreen.Actions() {
            public Consumer<Player> tab(FriendsScreen.Tab t, boolean sent) { return NO; }
            public Consumer<Player> accept(String n) { return NO; }
            public Consumer<Player> deny(String n) { return NO; }
            public Consumer<Player> jump(String n) { return NO; }
            public Consumer<Player> write(String n) { return NO; }
            public Consumer<Player> remove(String n) { return NO; }
            public Consumer<Player> request(String n) { return NO; }
            public Consumer<Player> page(int p) { return NO; }
        };
        for (FriendsScreen.Tab t : FriendsScreen.Tab.values()) {
            for (boolean full : new boolean[]{false, true}) {
                canvas.accept("Freunde " + t + (full ? " voll" : " leer"), () -> FriendsScreen.canvas(new FriendsScreen.View(t, full,
                        "Survival", full ? List.of(new FriendsScreen.Row("Test", true, true, "Spawn")) : List.of(),
                        full ? List.of(new FriendsScreen.Req("Test2", true), new FriendsScreen.Req("Test3", false)) : List.of(),
                        full ? List.of(new FriendsScreen.Near("Test4", 12), new FriendsScreen.Near("WWWWWWWWWWWWWWWW", 99, "angefragt"),
                                new FriendsScreen.Near("Test6", 51, "fragt dich an"), new FriendsScreen.Near("Test7", 64), new FriendsScreen.Near("Test8", 70),
                                new FriendsScreen.Near("Test9", 80), new FriendsScreen.Near("Test10", 95)) : List.of(), 25, 0, null, 100), fa));
            }
        }
        // Team-Bereich: alle Seiten mit langen Namen und vollen Listen
        {
            de.kuby.kubyplugins.staff.StaffScreen.Nav sn = k -> NO;
            var red = de.kuby.kubyplugins.staff.StaffScreen.color("#FF5A5A");
            var sf = new de.kuby.kubyplugins.staff.StaffScreen.Frame("Moderator", red, 12, 120, 99, 7, true, true);
            String ww = "WWWWWWWWWWWWWWWW";
            List<de.kuby.kubyplugins.staff.StaffScreen.ChannelRow> chs = new ArrayList<>();
            for (de.kuby.kubyplugins.staff.StaffService.Channel ch : de.kuby.kubyplugins.staff.StaffService.Channel.values()) {
                chs.add(new de.kuby.kubyplugins.staff.StaffScreen.ChannelRow(ch.key, ch.desc, 150, true));
            }
            List<de.kuby.kubyplugins.staff.StaffScreen.Member> mem = new ArrayList<>();
            List<de.kuby.kubyplugins.staff.StaffScreen.Feed> feed = new ArrayList<>();
            List<de.kuby.kubyplugins.staff.StaffScreen.Line> lines = new ArrayList<>();
            List<de.kuby.kubyplugins.staff.StaffScreen.ReportRow> reps = new ArrayList<>();
            List<de.kuby.kubyplugins.staff.StaffScreen.TicketRow> tks = new ArrayList<>();
            List<de.kuby.kubyplugins.staff.StaffScreen.PlayerRow> prs = new ArrayList<>();
            String longText = "Sehr lange Nachricht ".repeat(14);
            for (int i = 0; i < 30; i++) {
                mem.add(new de.kuby.kubyplugins.staff.StaffScreen.Member(ww, "Admin", red, "survival", "akte:x"));
                feed.add(new de.kuby.kubyplugins.staff.StaffScreen.Feed(i % 2 == 0 ? "meldung" : "strafe", longText, "vor 12 Tagen"));
                lines.add(new de.kuby.kubyplugins.staff.StaffScreen.Line(ww, red, "vor 12 Tagen", longText));
                reps.add(new de.kuby.kubyplugins.staff.StaffScreen.ReportRow(9999, ww, ww, longText, "bei " + ww, red, "vor 12 Tagen"));
                tks.add(new de.kuby.kubyplugins.staff.StaffScreen.TicketRow(9999, longText, "beim Team", red, longText, "vor 12 Tagen"));
                prs.add(new de.kuby.kubyplugins.staff.StaffScreen.PlayerRow(ww, red, "skyblock", 99, 99, "akte:x"));
            }
            List<String[]> facts = new ArrayList<>();
            for (int i = 0; i < 7; i++) facts.add(new String[]{"Spielzeit", longText});
            List<String[]> notes = new ArrayList<>();
            for (int i = 0; i < 5; i++) notes.add(new String[]{longText, "vor 12 Tagen"});
            canvas.accept("Team-Bereich Übersicht voll", () -> de.kuby.kubyplugins.staff.StaffScreen.home(
                    new de.kuby.kubyplugins.staff.StaffScreen.Home(sf, chs, 999, 999, 999, 999, mem, feed), sn));
            canvas.accept("Team-Bereich Übersicht leer", () -> de.kuby.kubyplugins.staff.StaffScreen.home(
                    new de.kuby.kubyplugins.staff.StaffScreen.Home(new de.kuby.kubyplugins.staff.StaffScreen.Frame("Team", red, 1, 0, 0, 0, false, false),
                            chs.subList(0, 2), 0, 0, 0, 0, List.of(), List.of()), sn));
            canvas.accept("Team-Bereich Kanal voll", () -> de.kuby.kubyplugins.staff.StaffScreen.channel(
                    new de.kuby.kubyplugins.staff.StaffScreen.ChannelView(sf, chs, "ankündigungen", longText, false, true, lines, 5), sn));
            canvas.accept("Team-Bereich Kanal leer", () -> de.kuby.kubyplugins.staff.StaffScreen.channel(
                    new de.kuby.kubyplugins.staff.StaffScreen.ChannelView(sf, chs, "allgemein", "", true, false, List.of(), 0), sn));
            canvas.accept("Team-Bereich Schreiben", () -> de.kuby.kubyplugins.staff.StaffScreen.write("allgemein", longText, lines));
            canvas.accept("Team-Bereich Meldungen", () -> de.kuby.kubyplugins.staff.StaffScreen.reports(
                    new de.kuby.kubyplugins.staff.StaffScreen.Reports(sf, false, reps.subList(0, 8), 3, 9, 999, 999, 9999), sn));
            canvas.accept("Team-Bereich Meldung", () -> de.kuby.kubyplugins.staff.StaffScreen.report(
                    new de.kuby.kubyplugins.staff.StaffScreen.ReportDetail(sf, 9999, ww, true, "x", ww, "09.11.2026 18:42", "vor 12 Tagen",
                            "skyblock_nether · -29999999 320 -29999999", longText, "in Arbeit", red, ww, longText, 999, true, true, true), sn));
            canvas.accept("Team-Bereich Tickets", () -> de.kuby.kubyplugins.staff.StaffScreen.tickets(
                    new de.kuby.kubyplugins.staff.StaffScreen.Tickets(sf, "arbeit", true, 999, 999, 999, tks.subList(0, 6), 2, 5, mem), sn));
            canvas.accept("Team-Bereich Spieler", () -> de.kuby.kubyplugins.staff.StaffScreen.players(
                    new de.kuby.kubyplugins.staff.StaffScreen.Players(sf, prs.subList(0, 22), 0, 3, 999), sn));
            canvas.accept("Team-Bereich Akte", () -> de.kuby.kubyplugins.staff.StaffScreen.akte(
                    new de.kuby.kubyplugins.staff.StaffScreen.Akte(sf, ww, "x", false, longText, facts, notes, 999, notes, 999, true, true, false), sn));
            canvas.accept("Team-Bereich Akte ohne Rechte", () -> de.kuby.kubyplugins.staff.StaffScreen.akte(
                    new de.kuby.kubyplugins.staff.StaffScreen.Akte(sf, "Test", "x", true, "online", facts.subList(0, 2), List.of(), 0, List.of(), 0,
                            false, false, true), sn));
            List<de.kuby.kubyplugins.staff.StaffScreen.Tile> tiles = new ArrayList<>(de.kuby.kubyplugins.staff.StaffScreen.coreTiles());
            tiles.add(new de.kuby.kubyplugins.staff.StaffScreen.Tile("Verwaltung", org.bukkit.Material.IRON_SWORD, ww, longText, "addon0"));
            // Rang-Verwaltung und Admin-Modus (v2.07)
            List<de.kuby.kubyplugins.staff.KadminScreens.Page> rp = de.kuby.kubyplugins.staff.RankAdmin.samples(plugin);
            for (int ri = 0; ri < rp.size(); ri++) {
                var rpPage = rp.get(ri);
                canvas.accept("Kadmin Ränge " + ri, () -> de.kuby.kubyplugins.staff.KadminScreens.render(rpPage));
            }
            de.kuby.kubyplugins.service.CasinoAdmin.samples(canvas);
            de.kuby.kubyplugins.gui.KristalTradeScreen.samples(canvas);
            de.kuby.kubyplugins.gui.SellMultiScreen.samples(canvas);
            de.kuby.kubyplugins.gui.ChestCheck.run(plugin, fails);
            de.kuby.kubyplugins.gui.TeleportEffectScreen.samples(canvas);
            de.kuby.kubyplugins.gui.KitPreviewScreen.samples(canvas);
            de.kuby.kubyplugins.gui.RtpScreen.samples(canvas);
            de.kuby.kubyplugins.gui.TechnoScreen.samples(canvas);
            de.kuby.kubyplugins.beta.BugScreen.samples(canvas);
            de.kuby.kubyplugins.gui.ExtraScreens.metaSamples(canvas);
            de.kuby.kubyplugins.casino.CasinoScreens.musicSamples(canvas);
            canvas.accept("Kadmin", () -> de.kuby.kubyplugins.staff.StaffScreen.kadmin(
                    new de.kuby.kubyplugins.staff.StaffScreen.Kadmin(sf, "2.0.14", 999, tiles), sn));
            canvas.accept("Team-Bereich Eingabe", () -> de.kuby.kubyplugins.staff.StaffScreen.prompt(KitData.Icon.BELL, "VERWARNEN", longText,
                    List.of(longText)));
        }
        canvas.accept("Spielzeit", () -> PlaytimeScreen.canvas(new PlaytimeScreen.View(90, List.of(
                new PlaytimeScreen.Row(1, "Neuling", "grau", 60, List.of(new PlaytimeScreen.Reward("100 Coins",
                        TextColor.color(0xFCD45D), "+100 Coins", "gold")), PlaytimeScreen.State.READY),
                new PlaytimeScreen.Row(2, "Legende der Spielzeit", "rot", 90000, List.of(), PlaytimeScreen.State.LOCKED)),
                "Discord fehlt", -1), new PlaytimeScreen.Actions() {
                            public Consumer<Player> claim(int n) { return NO; }
                            public Consumer<Player> claimAll() { return NO; }
                            public Consumer<Player> verify() { return NO; }
                            public Consumer<Player> page(int p) { return NO; }
                        }));
        canvas.accept("Kosmetik", () -> CosmeticsScreen.canvas(new CosmeticsScreen.View(List.<String[]>of(new String[]{"HAT", "Hüte"}),
                "HAT", List.of(new CosmeticsScreen.Tile("x", "Zylinder", CosmeticService.Rarity.RARE, KitData.Icon.STAR, true,
                CosmeticsScreen.State.BUY, "60 Juwelen")), 10, true, 0, "Hinweis"), new CosmeticsScreen.Actions() {
                    public Consumer<Player> tab(String k) { return NO; }
                    public Consumer<Player> click(String id) { return NO; }
                    public Consumer<Player> pets() { return NO; }
                    public Consumer<Player> page(int p) { return NO; }
                }));
        canvas.accept("Kisten-Inhalt", () -> CrateScreens.preview(new CrateScreens.PreviewView("Test", TextColor.color(0xFFFFFF),
                List.of(new CrateScreens.Line(KitData.Icon.EMERALD, "1 Juwel", 50)), 1, true), NO, NO));
        canvas.accept("Schlüssel", () -> CrateScreens.keys(new CrateScreens.KeysView("Survival", List.of(
                new CrateScreens.KeyRow("vote", "Vote-Schlüssel", TextColor.color(0xFFFFFF), 1))), id -> NO, NO));
        canvas.accept("Statistik", () -> StatsScreen.canvas(new StatsScreen.View("Test", "online", true, List.of(
                new StatsScreen.Cell(KitData.Icon.CLOCK, "Spielzeit", "1 Std.", TextColor.color(0xFFFFFF))),
                List.of(new StatsScreen.Board("Reichste", "baltop"))), c -> NO));

        // Einstellungen: alle Reiter in SMP und Survival, Deutsch und Englisch, und die Sprachseite
        de.kuby.kubyplugins.gui.SettingsScreen.Actions sa = new de.kuby.kubyplugins.gui.SettingsScreen.Actions() {
            public Consumer<Player> tab(de.kuby.kubyplugins.service.PlayerSettings.Tab t) { return NO; }
            public Consumer<Player> click(String key) { return NO; }
            public Consumer<Player> language() { return NO; }
            public Consumer<Player> translate() { return NO; }
        };
        java.util.UUID nobody = new java.util.UUID(0, 1);
        for (String mode : List.of(de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SURVIVAL)) {
            for (de.kuby.kubyplugins.service.PlayerSettings.Tab t : de.kuby.kubyplugins.service.PlayerSettings.Tab.values()) {
                canvas.accept("Einstellungen " + mode + " " + t, () -> de.kuby.kubyplugins.gui.SettingsScreen.canvas(
                        plugin.settingsScreen().view(nobody, t, mode), sa));
            }
        }
        canvas.accept("Einstellungen englisch", () -> {
            de.kuby.kubyplugins.gui.SettingsScreen.View v = plugin.settingsScreen().view(nobody,
                    de.kuby.kubyplugins.service.PlayerSettings.Tab.DISPLAY, de.kuby.kubyplugins.service.ModeService.SMP);
            return de.kuby.kubyplugins.gui.SettingsScreen.canvas(new de.kuby.kubyplugins.gui.SettingsScreen.View(v.tab(), v.tiles(),
                    v.on(), v.total(), true, "English", true, true), sa);
        });
        canvas.accept("Sprache", () -> de.kuby.kubyplugins.gui.SettingsScreen.languageCanvas(List.of("Deutsch", "English"), 0, false,
                i -> NO, NO));

        // Juwelenshop (SMP): alle Seiten in allen Zuständen mit dem Inhalt aus der config.yml
        plugin.jewelShop().samples("Juwelenshop", de.kuby.kubyplugins.gui.JewelShopScreen.PAGES, canvas);

        // Battle-Pass: alle Reiter mit dem Inhalt aus der config.yml, dazu Belohnungen mit Premium und englisch
        de.kuby.kubyplugins.gui.BattlepassScreen.Actions ba = new de.kuby.kubyplugins.gui.BattlepassScreen.Actions() {
            public Consumer<Player> tab(de.kuby.kubyplugins.gui.BattlepassScreen.Tab t) { return NO; }
            public Consumer<Player> page(int page) { return NO; }
            public Consumer<Player> claim() { return NO; }
            public Consumer<Player> premium() { return NO; }
            public Consumer<Player> amount(int delta) { return NO; }
            public Consumer<Player> buy() { return NO; }
        };
        for (de.kuby.kubyplugins.gui.BattlepassScreen.Tab t : de.kuby.kubyplugins.gui.BattlepassScreen.Tab.values()) {
            canvas.accept("Battlepass " + t, () -> de.kuby.kubyplugins.gui.BattlepassScreen.canvas(plugin.battlepassScreen().sample(t), ba));
            // Skypass (Skyblock): gleiche Seiten im Himmel-Stil
            canvas.accept("Skypass " + t, () -> de.kuby.kubyplugins.gui.BattlepassScreen.canvas(plugin.battlepassScreen().sample(t,
                    de.kuby.kubyplugins.service.BattlepassService.SKYPASS), ba));
        }
        canvas.accept("Battlepass englisch", () -> {
            de.kuby.kubyplugins.gui.BattlepassScreen.View v = plugin.battlepassScreen().sample(de.kuby.kubyplugins.gui.BattlepassScreen.Tab.PREMIUM);
            return de.kuby.kubyplugins.gui.BattlepassScreen.canvas(new de.kuby.kubyplugins.gui.BattlepassScreen.View(v.look(), v.tab(), true,
                    v.season(), v.seasonLeft(), 100, 0, v.perLevel(), true, 14, v.pages(), List.of(), List.of(), 3, v.daily(),
                    v.weekly(), v.dailyLeft(), v.weeklyLeft(), v.premiumPrice(), v.freeCount(), v.premCount(), v.perks(),
                    12_345, 7, v.levelPrice(), 0, "levels"), ba);
        });

        // Guide (SMP): alle Seiten; jede muss in den Textkasten passen
        de.kuby.kubyplugins.gui.GuideScreen.Actions ga = new de.kuby.kubyplugins.gui.GuideScreen.Actions() {
            public Consumer<Player> page(int index) { return NO; }
            public String url(String target) { return "https://discord.gg/kuby"; }
        };
        for (String gm : new String[]{null, de.kuby.kubyplugins.service.ModeService.SKYBLOCK})
        for (boolean en : new boolean[]{false, true}) {
            List<de.kuby.kubyplugins.gui.GuideScreen.Page> guide = plugin.guide().pages(en, gm);
            if (guide.isEmpty()) fails.add("Guide: keine Seiten in guide.pages");
            String lang = (gm == null ? "" : " " + gm) + (en ? " (englisch)" : "");
            for (int i = 0; i < guide.size(); i++) {
                final int k = i;
                de.kuby.kubyplugins.gui.GuideScreen.Page pg = guide.get(i);
                int used = de.kuby.kubyplugins.gui.GuideScreen.usedLines(pg, plugin.guide().discordLink());
                if (used > de.kuby.kubyplugins.gui.GuideScreen.maxLines()) {
                    fails.add("Guide " + pg.id() + lang + ": " + used + " Zeilen, Platz für "
                            + de.kuby.kubyplugins.gui.GuideScreen.maxLines());
                }
                canvas.accept("Guide " + pg.id() + lang, () -> de.kuby.kubyplugins.gui.GuideScreen.canvas(guide, k, en,
                        plugin.guide().discordLink(), ga));
            }
        }

        // Sprache (12.7): Vorlagen geladen, Stichproben (Werte, Großschrift, Klick-Befehle bleiben unverändert)
        // Leute im Casino (v2.07): Figuren-Liste und Pools je Tätigkeit
        if (plugin.people() != null) for (String t : plugin.people().selfTest()) fails.add("Leute: " + t);
        // KI-Gäste (v2.07): Kennungen, Poker-Entscheidungen
        for (String t : de.kuby.kubyplugins.casino.CasinoBots.selfTest()) fails.add("Casino-Gäste: " + t);
        if (plugin.decor() != null) for (String t : plugin.decor().selfTest()) fails.add("Casino-Möbel: " + t);
        if (plugin.techno() != null) for (String t : plugin.techno().selfTest()) fails.add("Technobunker: " + t);
        if (plugin.luckPerms() != null) for (String t : plugin.luckPerms().selfTest()) fails.add("LuckPerms: " + t);
        for (String t : de.kuby.kubyplugins.board.BoardService.selfTest()) fails.add("Tafeln: " + t);
        if (plugin.kits() != null) for (String t : plugin.kits().selfTest()) fails.add("Kits: " + t);
        {
            // Bug-Belohnungen (v2.07): Datenbank-Runde (melden, bewerten, ändern, einmal auszahlen) mit eigener Testdatei
            List<String> bt = de.kuby.kubyplugins.beta.BugBounty.selfTest(plugin.getDataFolder());
            plugin.getLogger().info("SELFTEST Bug-Datenbank: " + bt.get(0) + ", im Betrieb: " + plugin.bugBounty().storeKind());
            for (String t : bt.subList(1, bt.size())) fails.add("Bug-Datenbank: " + t);
        }
        for (String t : List.of("Zurück", "Zurück zum Shop", "‹ Zurück", "Back to the shop", "Main menu", "Hauptmenü")) {
            if (!de.kuby.kubyplugins.ui.Canvas.isBackText(t)) fails.add("ESC: „" + t + "“ gilt nicht als Zurück-Knopf");
        }
        for (String t : List.of("Zurücksetzen", "Zurückziehen", "Zurücknehmen", "Zurück: Jobs", "Back: Jobs", "Backpack", "Vorige Seite")) {
            if (de.kuby.kubyplugins.ui.Canvas.isBackText(t)) fails.add("ESC: „" + t + "“ gilt als Zurück-Knopf");
        }
        for (String t : de.kuby.kubyplugins.util.ChestSort.selfTest()) fails.add("Kisten sortieren: " + t);
        if (I18n.size() < 4000) fails.add("Sprache: nur " + I18n.size() + " englische Vorlagen");
        String[][] probes = {
                {"<green>Tag 5 abgeholt: <gold>+500$", "<green>Day 5 claimed: <gold>+500$"},
                {"Tagesaufgaben", "Daily quests"},
                {"SPIELZEIT", "PLAYTIME"},
                {"<click:run_command:'/job waehlen Verzauberer'><yellow>[Verzauberer werden]</click>",
                        "<click:run_command:'/job waehlen Verzauberer'><yellow>[Become Enchanter]</click>"}};
        for (String[] pr : probes) {
            String got = I18n.tr(pr[0]);
            if (!got.equals(pr[1])) fails.add("Sprache: \"" + pr[0] + "\" -> \"" + got + "\"");
        }

        // Eingabe-Dialoge wie in Support, Freunde, Casino, Heiraten, Köpfe (Bestätigung, CLOSE, Text und mehrzeilig)
        try {
            DialogBase base = DialogBase.builder(Msg.parse("<b>Test"))
                    .canCloseWithEscape(true)
                    .afterAction(DialogBase.DialogAfterAction.CLOSE)
                    .body(List.of(DialogBody.plainMessage(Msg.parse("Text"), 300)))
                    .inputs(List.of(DialogInput.text("titel", Msg.parse("Titel")).width(300).maxLength(40).initial("").build(),
                            DialogInput.text("frage", Msg.parse("Frage")).width(300).maxLength(500).initial("")
                                    .multiline(TextDialogInput.MultilineOptions.create(6, 90)).build(),
                            DialogInput.text("betrag", Msg.parse("Betrag")).width(160).maxLength(10).initial("").build()))
                    .build();
            ActionButton yes = ActionButton.create(Msg.parse("Ja"), null, 120, DialogAction.customClick((r, a) -> { }, net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).build()));
            ActionButton no = ActionButton.create(Msg.parse("Nein"), null, 100, DialogAction.customClick((r, a) -> { }, net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).build()));
            Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(yes, no)));
            ok[0]++;
        } catch (Throwable t) {
            fails.add("Eingabe-Dialog: " + t);
        }

        // Paragraphen-Zeichen in Chat-Texten (Regeln, Verwarnungen): darf MiniMessage nicht als alten Farbcode abbrechen
        try {
            Msg.parse("<green><b>§3 Spam</b> <click:run_command:'/regeln 4'>[Weiter zu §4]</click> §a §k");
            Msg.item("Spam im Chat (§3)");
            ok[0]++;
        } catch (Throwable t) {
            fails.add("Paragraphen-Zeichen: " + t);
        }

        // Beta-Feedback: jede Formular-Seite als echter Dialog (Umschalt-Felder, mehrzeilige Textfelder) und der Kopf
        {
            List<de.kuby.kubyplugins.beta.FeedbackQuestions.Page> fps = de.kuby.kubyplugins.beta.FeedbackQuestions.pages();
            java.util.Set<String> keys = new java.util.HashSet<>();
            for (int i = 0; i < fps.size(); i++) {
                de.kuby.kubyplugins.beta.FeedbackQuestions.Page fp = fps.get(i);
                for (de.kuby.kubyplugins.beta.FeedbackQuestions.Question q : fp.questions()) {
                    if (!keys.add(q.key())) fails.add("Beta-Feedback: Schlüssel doppelt: " + q.key());
                }
                int idx = i;
                canvas.accept("Beta-Feedback Kopf " + (i + 1), () -> de.kuby.kubyplugins.beta.FeedbackDialog.header(idx, fps.size(),
                        fp.title(), fp.sub(), 99, 99, idx % 2 == 0));
                try {
                    java.util.Map<String, String> filled = new java.util.HashMap<>();
                    for (de.kuby.kubyplugins.beta.FeedbackQuestions.Question q : fp.questions()) filled.put(q.key(), q.type()
                            == de.kuby.kubyplugins.beta.FeedbackQuestions.Type.STARS ? "6" : "W".repeat(1000));
                    for (java.util.Map<String, String> vals : List.of(java.util.Map.<String, String>of(), filled)) {
                        DialogBase base = DialogBase.builder(Msg.parse("<b>Beta-Feedback"))
                                .canCloseWithEscape(true)
                                .pause(false)
                                .afterAction(DialogBase.DialogAfterAction.NONE)
                                .body(List.of(DialogBody.plainMessage(Msg.parse("Kopf"), 454)))
                                .inputs(de.kuby.kubyplugins.beta.FeedbackDialog.inputs(fp, vals))
                                .build();
                        ActionButton b1 = ActionButton.create(Msg.parse("Weiter"), null, 124, DialogAction.customClick((r, a) -> { },
                                net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).build()));
                        Dialog.create(b -> b.empty().base(base).type(DialogType.multiAction(List.of(b1, b1, b1), null, 3)));
                    }
                    ok[0]++;
                } catch (Throwable t) {
                    fails.add("Beta-Feedback Seite " + (i + 1) + ": " + t);
                }
            }
        }

        // Spielzeit: alle Seiten mit den echten Stufen; jede Schlüssel-Belohnung braucht ihre Art und eine Kiste im Modus
        PlaytimeScreen pts = new PlaytimeScreen(plugin);
        for (String mode : List.of("survival", "smp")) {
            for (int pg = 0; pg < pts.pageCount(mode); pg++) {
                int page = pg;
                canvas.accept("Spielzeit " + mode + " Seite " + (pg + 1), () -> pts.preview(mode, 300, page));
            }
            List<String> bad = new ArrayList<>();
            for (de.kuby.kubyplugins.service.PlaytimeService.Stage st : plugin.playtime().stages(mode)) {
                for (de.kuby.kubyplugins.service.PlaytimeService.Prize pr : st.prizes()) {
                    if (!pr.kind().equals("key")) continue;
                    boolean crate = plugin.crates().crates(mode).stream().anyMatch(c -> c.key().equalsIgnoreCase(pr.value()));
                    if (plugin.keys().type(pr.value()) == null || !crate) bad.add(st.number() + ":" + pr.value());
                }
            }
            if (bad.isEmpty()) ok[0]++;
            else fails.add("Spielzeit " + mode + ": Schlüssel ohne Art oder Kiste " + bad);
        }

        // Kisten (v2.07): jeder Gewinn jeder Kiste lesbar und im Modus gültig, Vorschau aller Kisten mit dem echten Inhalt
        for (String mode : List.of("survival", "smp", "skyblock")) {
            List<String> bad = new ArrayList<>();
            java.util.Set<String> cosm = new java.util.HashSet<>();
            for (var it : plugin.cosmetics().catalogue(mode)) cosm.add(it.id());
            for (var it : plugin.cosmetics().casino()) cosm.add(it.id());
            List<de.kuby.kubyplugins.service.CrateService.Crate> cs = plugin.crates().crates(mode);
            if (cs.isEmpty()) bad.add("keine Kisten");
            for (de.kuby.kubyplugins.service.CrateService.Crate c : cs) {
                int raw = plugin.getConfig().getStringList("crates." + mode + "." + c.id() + ".rewards").size();
                if (raw != c.rewards().size()) bad.add(c.id() + ": " + (raw - c.rewards().size()) + " Zeilen unlesbar");
                if (plugin.keys().type(c.key()) == null) bad.add(c.id() + ": Schlüsselart " + c.key() + " fehlt");
                for (de.kuby.kubyplugins.service.CrateService.Reward r : c.rewards()) {
                    String why = switch (r.kind()) {
                        case "cosmetic" -> cosm.contains(r.value()) ? null : "Kosmetik nicht im Katalog des Modus";
                        case "tag" -> plugin.tags().displayOf(r.value()) != null ? null : "Titel fehlt in tags";
                        case "key" -> plugin.keys().type(r.value()) != null && cs.stream().anyMatch(x -> x.key().equals(r.value()))
                                ? null : "Schlüssel ohne Art oder Kiste im Modus";
                        case "item" -> org.bukkit.Material.matchMaterial(de.kuby.kubyplugins.service.CrateService.material(r)) != null
                                ? null : "unbekanntes Item";
                        case "tokens", "pet", "furniture" -> mode.equals("survival") ? null : "gibt es nur in Survival";
                        case "xp" -> mode.equals("survival") ? "XP gibt es nicht in Survival" : null;
                        default -> null;
                    };
                    if (why != null) bad.add(c.id() + "/" + r.kind() + ":" + r.value() + " (" + why + ")");
                }
                List<CrateScreens.Line> lines = new ArrayList<>();
                for (de.kuby.kubyplugins.service.CrateService.Reward r : c.rewards())
                    lines.add(new CrateScreens.Line(plugin.crateScreens().iconOf(c, r), r.name(), c.chance(r)));
                KitData.Icon keyIcon = de.kuby.kubyplugins.service.KeyService.iconFor(plugin.crates().keyArtOf(c));
                canvas.accept("Kiste " + mode + "/" + c.id(), () -> CrateScreens.preview(new CrateScreens.PreviewView(c.name(),
                        TextColor.color(0xF8D35A), lines, 3, true, keyIcon), NO, NO));
            }
            if (bad.isEmpty()) ok[0]++;
            else fails.add("Kisten " + mode + ": " + bad);
        }

        // Kisten-Schlüssel (Luca 14.12.2026, GPT-Icons): jede Kiste hat ihr eigenes Schlüssel-Bild, mit Menü-Icon im
        // Kit und Item-Modell im Pack; die Schlüssel-Art (öffnet die Kiste) bleibt davon unberührt
        {
            List<String> bad = new ArrayList<>();
            java.util.Map<String, String> used = new java.util.HashMap<>();
            for (String mode : List.of("survival", "smp", "skyblock")) {
                for (de.kuby.kubyplugins.service.CrateService.Crate c : plugin.crates().crates(mode)) {
                    String art = plugin.crates().keyArtOf(c);
                    String where = mode + "/" + c.id();
                    if (art == null) { bad.add(where + ": kein Schlüssel-Bild"); continue; }
                    if (de.kuby.kubyplugins.service.KeyService.iconFor(art) == KitData.Icon.TRIAL_KEY) bad.add(where + ": Icon KEY_" + art + " fehlt im Kit");
                    String before = used.put(art, where);
                    if (before != null) bad.add(where + " und " + before + " teilen den Schlüssel " + art);
                    if (!art.equals(plugin.keys().art(mode, c.key()))) bad.add(where + ": Schlüssel-Art " + c.key() + " zeigt " + plugin.keys().art(mode, c.key()));
                }
            }
            if (de.kuby.kubyplugins.service.CrateService.KEY_ART.size() != 20) bad.add(de.kuby.kubyplugins.service.CrateService.KEY_ART.size() + " statt 20 Bilder");
            for (String a : de.kuby.kubyplugins.service.CrateService.KEY_ART)
                if (de.kuby.kubyplugins.service.KeyService.iconFor(a) == KitData.Icon.TRIAL_KEY) bad.add("Icon KEY_" + a + " fehlt");
            if (bad.isEmpty()) ok[0]++;
            else fails.add("Kisten-Schlüssel: " + bad);
        }

        // Beta-Sperren (v2.07): Cosmetics, Möbel und Pets in der Beta zu, sonst offen
        try {
            String err = new de.kuby.kubyplugins.beta.BetaLocks(plugin).check();
            if (err == null) ok[0]++;
            else fails.add("Beta-Sperren: " + err);
        } catch (Throwable t) {
            fails.add("Beta-Sperren: " + t);
        }

        // Handelstisch (v2.07): 12 Felder je Seite, keine Überschneidung mit Knöpfen, Geld oder Countdown
        try {
            int own = 0;
            String err = null;
            for (int slot = 0; slot < 54; slot++) {
                boolean o = de.kuby.kubyplugins.service.TradeService.ownOffer(slot);
                if (o) own++;
                boolean btn = de.kuby.kubyplugins.service.TradeService.confirmSlot(slot) || de.kuby.kubyplugins.service.TradeService.cancelSlot(slot)
                        || de.kuby.kubyplugins.service.TradeService.moneyStep(slot) > 0 || slot == de.kuby.kubyplugins.service.TradeService.MONEY_SELF;
                if (o && btn) err = "Feld " + slot + " ist Angebot und Knopf";
                if (o && slot % 9 >= 4) err = "Feld " + slot + " liegt nicht auf deinem Tablett";
            }
            if (own != 12) err = own + " statt 12 Angebotsfelder";
            if (err == null) ok[0]++;
            else fails.add("Handelstisch: " + err);
        } catch (Throwable t) {
            fails.add("Handelstisch: " + t);
        }

        // Shop-Angebote (v2.07): Regeln lesbar, Feiertage, Q4, Ostern, Black Friday und Spielerzahl richtig erkannt
        try {
            String err = plugin.shopOffers().check();
            if (err == null) {
                ok[0]++;
                plugin.getLogger().info("[Angebote] " + plugin.getConfig().getStringList("angebote.liste").size()
                        + " Regeln ok, heute aktiv: juwelen " + plugin.shopOffers().running("juwelen").size() + ", xp "
                        + plugin.shopOffers().running("xp").size() + ", token " + plugin.shopOffers().running("token").size());
            } else {
                fails.add("Angebote: " + err);
            }
            if (de.kuby.kubyplugins.ui.ShopArt.bestValue(java.util.List.of(new long[]{1000, 500}, new long[]{5000, 2300},
                    new long[]{100000, 40000})) != 2) fails.add("Angebote: bestes Preis-Leistungs-Verhältnis falsch");
            if (de.kuby.kubyplugins.ui.ShopArt.money(3) == null || de.kuby.kubyplugins.ui.ShopArt.jewels(3) == null
                    || de.kuby.kubyplugins.ui.ShopArt.booster("xp:2:30") == null) fails.add("Shop-Bilder (GI_*) fehlen im Pack");
        } catch (Throwable t) {
            fails.add("Angebote: " + t);
        }

        // Key-Quellen (v2.07): jede Key-Art einer Kiste lässt sich kostenlos erspielen und (außer Vote) mit Juwelen kaufen
        try {
            org.bukkit.configuration.file.FileConfiguration kc = plugin.getConfig();
            java.util.regex.Pattern keyPat = java.util.regex.Pattern.compile("key:([a-z_]+)");
            java.util.regex.Pattern givePat = java.util.regex.Pattern.compile("keys give %player% ([a-z_]+)(?: \\d+)?(?: ([a-z]+))?");
            List<String> kbad = new ArrayList<>();
            StringBuilder kinfo = new StringBuilder();
            for (String mode : List.of(de.kuby.kubyplugins.service.ModeService.SURVIVAL, de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SKYBLOCK)) {
                java.util.Map<String, java.util.Set<String>> free = new java.util.TreeMap<>(), paid = new java.util.TreeMap<>();
                java.util.function.BiConsumer<String, String> scan = (src, text) -> {
                    java.util.regex.Matcher m = keyPat.matcher(text);
                    while (m.find()) free.computeIfAbsent(m.group(1), k -> new java.util.TreeSet<>()).add(src);
                };
                org.bukkit.configuration.ConfigurationSection cs = kc.getConfigurationSection("crates." + mode);
                if (cs != null) for (String id : cs.getKeys(false)) for (String r : cs.getStringList(id + ".rewards")) scan.accept("Kiste", r);
                for (String r : kc.getStringList("playtime.stages." + mode)) scan.accept("Spielzeit", r);
                String wheel = de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode) ? de.kuby.kubyplugins.casino.Wheel.CASINO : mode;
                for (String r : kc.getStringList("gluecksrad." + wheel + ".felder")) scan.accept("Glücksrad", r);
                for (String r : kc.getStringList("daily.keys")) scan.accept("Tagesbelohnung", r);
                if (de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode)) scan.accept("Farmpass", kc.getString("farmpass.weekly-chest.keys", ""));
                if (de.kuby.kubyplugins.service.BattlepassService.enabled(mode)) {
                    for (var r : plugin.battlepass().rewards(de.kuby.kubyplugins.service.BattlepassService.passOf(mode))) {
                        if ("KEY".equals(r.type())) scan.accept("Pass", "key:" + r.value());
                        else if ("COMMAND".equals(r.type())) {
                            java.util.regex.Matcher m = givePat.matcher(r.value());
                            if (m.find()) scan.accept("Pass", "key:" + m.group(1));
                        }
                    }
                }
                for (String r : kc.getStringList("xp-shop.angebote." + mode + ".keys")) {
                    String[] p = r.split(";");
                    if (p.length > 3 && "KEY".equals(p[2].trim())) scan.accept("XP-Shop", "key:" + p[3].trim());
                }
                if (kc.getInt("vote.keys", 0) > 0) scan.accept("Vote", "key:vote");
                java.util.regex.Matcher km = givePat.matcher(kc.getString("keyall.command", ""));
                if (km.find()) scan.accept("Keyall", "key:" + km.group(1));
                // Juwelen
                java.util.function.BiConsumer<String, String> buy = (art, src) -> paid.computeIfAbsent(art, k -> new java.util.TreeSet<>()).add(src);
                for (String r : kc.getStringList("jewelshop." + de.kuby.kubyplugins.service.JewelStoreService.normalize(mode) + ".items.keys")) {
                    for (String part : r.split("\\|")) {
                        java.util.regex.Matcher m = givePat.matcher(part);
                        if (m.find() && (m.group(2) == null || m.group(2).equals(mode))) buy.accept(m.group(1), "Juwelenshop");
                    }
                }
                String dlg = de.kuby.kubyplugins.service.ModeService.SMP.equals(mode) ? "jewelshop-smp" : de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode) ? "jewelshop-survival" : null;
                if (dlg != null) {
                    org.bukkit.configuration.ConfigurationSection js = kc.getConfigurationSection(dlg + ".crates");
                    if (js != null) for (String id : js.getKeys(false)) buy.accept(js.getString(id + ".key", ""), "Juwelen-Dialog");
                    org.bukkit.configuration.ConfigurationSection jp = kc.getConfigurationSection(dlg + ".packages");
                    if (jp != null) for (String id : jp.getKeys(false))
                        for (String ct : jp.getStringList(id + ".contents")) buy.accept(ct.split(";")[0].trim(), "Paket");
                }
                // 13.12.2026 (SMP 10, Survival 5, Skyblock 3 Kisten): jeder vergebene oder verkaufte Schlüssel öffnet im Modus
                // eine Kiste (direkt oder über keys.ersatz)
                java.util.Set<String> crateKeys = new java.util.TreeSet<>();
                for (var c : plugin.crates().crates(mode)) crateKeys.add(c.key());
                java.util.Set<String> handed = new java.util.TreeSet<>(free.keySet());
                handed.addAll(paid.keySet());
                for (String art : handed) {
                    if (!crateKeys.contains(plugin.keys().resolve(mode, art))) kbad.add(mode + "/" + art + " öffnet keine Kiste " + free.getOrDefault(art, paid.get(art)));
                }
                int want = de.kuby.kubyplugins.service.ModeService.SMP.equals(mode) ? 10 : de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode) ? 5 : 3;
                if (crateKeys.size() != want) kbad.add(mode + ": " + crateKeys.size() + " statt " + want + " Kisten");
                kinfo.append(de.kuby.kubyplugins.service.ModeService.label(mode)).append(":");
                java.util.Set<String> seen = new java.util.TreeSet<>();
                for (var c : plugin.crates().crates(mode)) {
                    if (!seen.add(c.key())) continue;
                    var f = free.getOrDefault(c.key(), java.util.Set.of());
                    var pd = paid.getOrDefault(c.key(), java.util.Set.of());
                    if (f.isEmpty()) kbad.add(mode + "/" + c.key() + " nicht kostenlos zu bekommen");
                    if (pd.isEmpty() && !"vote".equals(c.key())) kbad.add(mode + "/" + c.key() + " nicht für Juwelen zu kaufen");
                    kinfo.append(' ').append(c.key()).append(' ').append(f.size()).append('/').append(pd.size());
                }
                kinfo.append("; ");
            }
            plugin.getLogger().info("[Key-Quellen] kostenlos/Juwelen je Art: " + kinfo + " (dazu Quests aus KubySurvival)");
            if (kbad.isEmpty()) ok[0]++;
            else fails.add("Key-Quellen: " + kbad);
        } catch (Throwable t) {
            fails.add("Key-Quellen: " + t);
        }

        // Regeln: Übersicht und alle Paragraphen aus regeln.yml
        de.kuby.kubyplugins.service.RulesBook.Book book = plugin.rules().book();
        de.kuby.kubyplugins.gui.RulesScreen.Actions ra = new de.kuby.kubyplugins.gui.RulesScreen.Actions() {
            public Consumer<Player> paragraph(int i) { return NO; }
            public Consumer<Player> overview() { return NO; }
        };
        if (book.paragraphs().isEmpty()) fails.add("Regeln: regeln.yml ohne Paragraphen");
        canvas.accept("Regeln", () -> de.kuby.kubyplugins.gui.RulesScreen.overview(book, ra));
        for (int i = 0; i < book.paragraphs().size(); i++) {
            int k = i;
            canvas.accept("Regeln §" + (i + 1), () -> de.kuby.kubyplugins.gui.RulesScreen.paragraph(book, k, ra));
        }

        // Changelog: jede Version aus changelog.yml, mit allen Knöpfen
        java.util.List<de.kuby.kubyplugins.service.Changelog.Version> cl = plugin.changelog().versions();
        if (cl.isEmpty()) fails.add("Changelog: changelog.yml leer oder nicht lesbar");
        for (int i = 0; i < cl.size(); i++) {
            int k = i;
            canvas.accept("Changelog " + cl.get(i).id(),
                    () -> de.kuby.kubyplugins.gui.ChangelogScreen.page(cl.get(k), k, cl.size(), NO, NO, NO));
        }
        // Spieler-Sicht: ohne Admin-Abschnitte, und keine Admin-Zeile darf durchrutschen
        for (de.kuby.kubyplugins.service.Changelog.Version v : plugin.changelog().versions(false)) {
            for (de.kuby.kubyplugins.service.Changelog.Section sec : v.sections()) {
                if (sec.admin()) fails.add("Changelog " + v.id() + ": Admin-Abschnitt in der Spieler-Sicht");
            }
        }

        // Support: alle Seiten leer und voll, Neues Ticket mit Feldern und zwei Knöpfen (Fläche hinter der Beschriftung)
        SupportScreen.Actions su = (SupportScreen.Actions) java.lang.reflect.Proxy.newProxyInstance(
                SupportScreen.Actions.class.getClassLoader(), new Class<?>[]{SupportScreen.Actions.class}, (o, m, args) -> NO);
        TextColor blue = TextColor.color(0x7BC4FC);
        List<SupportScreen.Item> items = List.of(new SupportScreen.Item(14, "Testfrage mit einem langen Titel bis vierzig",
                "neue Antwort", blue, "27.10. 14:03 · Helfer: Test · 3 Nachrichten", true),
                new SupportScreen.Item(9, "Kurz", "offen", blue, "26.10. 20:11 · noch kein Helfer · 1 Nachricht", false));
        for (boolean full : new boolean[]{false, true}) {
            String n = full ? " voll" : " leer";
            List<SupportScreen.Item> its = full ? items : List.of();
            canvas.accept("Support" + n, () -> SupportScreen.home(new SupportScreen.Home(full ? 2 : 0, 3, its, its.size(), full ? 1 : 0,
                    full, full ? 4 : 0, 50, "https://discord.gg/"), su));
            canvas.accept("Support Meine Tickets" + n, () -> SupportScreen.mine(full ? 2 : 0, 3, its, su));
            canvas.accept("Support Helfen" + n, () -> SupportScreen.queue(new SupportScreen.Queue(full ? "team" : "offen", full,
                    new int[]{2, 0, 1}, its), su));
            canvas.accept("Support Bestenliste" + n, () -> SupportScreen.board(new SupportScreen.Board(full, full
                    ? List.of(new SupportScreen.Place("Test", 12), new SupportScreen.Place("Test2", 1)) : List.of(),
                    "Du bist kein Ingame-Helfer."), su));
            canvas.accept("Support Helfer werden" + n, () -> SupportScreen.become(new SupportScreen.Become(full ? 4000 : 699, 50,
                    full, false), su));
        }
        canvas.accept("Support Helfer", () -> SupportScreen.become(new SupportScreen.Become(4000, 50, true, true), su));
        canvas.accept("Support Ticket", () -> SupportScreen.ticket(new SupportScreen.Detail(14, "Testfrage", "Test", "27.10. 14:03",
                "in Arbeit", blue, true, List.of(new SupportScreen.Line("Test", "spieler", "27.10. 14:03", "Wie geht das? ".repeat(30)),
                new SupportScreen.Line("Test2 kümmert sich um dein Ticket.", "system", "27.10. 14:05", ""),
                new SupportScreen.Line("Test2", "helfer", "27.10. 14:06", "So geht das.")), 0, true, true, true, true, true), su));
        canvas.accept("Support Bewerten", () -> SupportScreen.rate(14, "Test2", su));
        try {
            ActionButton send = ActionButton.create(UiDialog.plate(KitData.Sprite.SU_PLATE_PURPLE, KitData.Sprite.SU_PENCIL,
                    "Abschicken", SupportScreen.ON), null, 199, DialogAction.customClick((r, a) -> { },
                    net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).build()));
            ActionButton back = ActionButton.create(UiDialog.plate(KitData.Sprite.SU_PLATE_GRAY, null, "‹ Zurück",
                    SupportScreen.ON), null, 199, DialogAction.customClick((r, a) -> { },
                    net.kyori.adventure.text.event.ClickCallback.Options.builder().uses(1).build()));
            UiDialog.dialog(null, SupportScreen.ask(su), List.of(
                    DialogInput.text("titel", Msg.parse("Titel")).width(400).maxLength(40).initial("").build(),
                    DialogInput.text("frage", Msg.parse("Frage")).width(400).maxLength(200).initial("")
                            .multiline(TextDialogInput.MultilineOptions.create(5, 52)).build()), List.of(send, back), 2);
            ok[0]++;
        } catch (Throwable t) {
            fails.add("Support Neues Ticket: " + t);
        }

        // Info-Leiste: alle Designs, an und aus, eigene Reihenfolge
        de.kuby.kubyplugins.gui.InfoBarScreen.Actions ia = (de.kuby.kubyplugins.gui.InfoBarScreen.Actions)
                java.lang.reflect.Proxy.newProxyInstance(de.kuby.kubyplugins.gui.InfoBarScreen.Actions.class.getClassLoader(),
                        new Class<?>[]{de.kuby.kubyplugins.gui.InfoBarScreen.Actions.class}, (o, m, args) -> NO);
        for (de.kuby.kubyplugins.service.InfoBar.Design d : de.kuby.kubyplugins.service.InfoBar.Design.values()) {
            boolean on = d.ordinal() % 2 == 0;
            List<de.kuby.kubyplugins.service.InfoBar.Element> order = new ArrayList<>(de.kuby.kubyplugins.service.InfoBar.Element.group(d.sky));
            java.util.Collections.rotate(order, d.ordinal());
            List<Boolean> vis = new ArrayList<>();
            for (int i = 0; i < order.size(); i++) vis.add(i % 3 != 0);
            // Skyblock: mit großer Insel (Level, Platz) und ohne Insel
            de.kuby.kubyplugins.service.InfoBar.IslandLine isl = on
                    ? new de.kuby.kubyplugins.service.InfoBar.IslandLine(true, 12_345, 87, 104, 12, 12, "x2 59:59")
                    : de.kuby.kubyplugins.service.InfoBar.IslandLine.NONE;
            canvas.accept((d.sky ? "Insel-Leiste " : "Info-Leiste ") + d.label, () -> de.kuby.kubyplugins.gui.InfoBarScreen.canvas(
                    new de.kuby.kubyplugins.gui.InfoBarScreen.View(on, d, order, vis, new de.kuby.kubyplugins.gui.InfoBarScreen.Sample(
                            "1.234.567", "320", on ? new de.kuby.kubyplugins.service.InfoBar.JobLine("Holzfäller", 12, 45, 1200, 3060)
                            : de.kuby.kubyplugins.service.InfoBar.JobLine.NONE, isl)), ia));
        }

        // Modus-Wahl (Kompass): alle Modi, einer aktiv, viele Spieler, lange Zeilen
        canvas.accept("Modus-Wahl", () -> {
            java.util.function.Consumer<org.bukkit.entity.Player> nop = pl -> { };
            List<de.kuby.kubyplugins.gui.ModeSelectScreen.Card> cards = new ArrayList<>();
            String[] names = {"SMP", "Survival", "Skyblock"};
            org.bukkit.Material[] icons = {org.bukkit.Material.IRON_SWORD, org.bukkit.Material.GRASS_BLOCK, org.bukkit.Material.OAK_SAPLING};
            KitData.Box[] boxes = {KitData.Box.RED, KitData.Box.GREEN, KitData.Box.TEAL};
            for (int i = 0; i < 3; i++) {
                cards.add(new de.kuby.kubyplugins.gui.ModeSelectScreen.Card(names[i], icons[i], boxes[i],
                        net.kyori.adventure.text.format.TextColor.color(0xFF6A5A), List.of("W".repeat(30), "Jobs, Angeln, Farmen", "x"),
                        i * 999, i == 1, nop));
            }
            return de.kuby.kubyplugins.gui.ModeSelectScreen.canvas(new de.kuby.kubyplugins.gui.ModeSelectScreen.View(cards, 1998,
                    new de.kuby.kubyplugins.gui.ModeSelectScreen.Hard("W".repeat(60), 20, 20, 9999, "", 999, false, nop)));
        });
        canvas.accept("Modus-Wahl Hardcore gesperrt", () -> de.kuby.kubyplugins.gui.ModeSelectScreen.canvas(
                new de.kuby.kubyplugins.gui.ModeSelectScreen.View(List.of(), 3, new de.kuby.kubyplugins.gui.ModeSelectScreen.Hard(
                        "3 Leben je Woche · Tod = 1 Std Sperre", 0, 3, 0, "Gesperrt: noch 6 Tage 23 Std", 0, false, pl -> { }))));
        canvas.accept("Modus-Wahl ohne Hardcore", () -> de.kuby.kubyplugins.gui.ModeSelectScreen.canvas(
                new de.kuby.kubyplugins.gui.ModeSelectScreen.View(List.of(), 3, null)));

        // Hauptmenü: lange Namen, große Zahlen, volle Bereiche
        {
            List<de.kuby.kubyplugins.gui.MainScreen.Tile> tiles = new ArrayList<>();
            for (int i = 0; i < 13; i++) {
                tiles.add(new de.kuby.kubyplugins.gui.MainScreen.Tile("WWWWWWWWWWWWWWWW", "W".repeat(80),
                        de.kuby.kubyplugins.ui.KitData.Icon.values()[i * 7], NO));
            }
            List<de.kuby.kubyplugins.gui.MainScreen.Quick> qs = List.of(
                    new de.kuby.kubyplugins.gui.MainScreen.Quick("WWWWWWWWWWWW", de.kuby.kubyplugins.ui.KitData.Icon.COMPASS,
                            de.kuby.kubyplugins.ui.KitData.Button.TEAL, NO),
                    new de.kuby.kubyplugins.gui.MainScreen.Quick("Einstellungen", de.kuby.kubyplugins.ui.KitData.Icon.COMPARATOR,
                            de.kuby.kubyplugins.ui.KitData.Button.GOLD_LINE, NO));
            List<de.kuby.kubyplugins.gui.MainScreen.Section> secs = List.of(
                    new de.kuby.kubyplugins.gui.MainScreen.Section("WWWWWWWWWWWW", net.kyori.adventure.text.format.TextColor.color(0x7FE08A),
                            de.kuby.kubyplugins.ui.KitData.Box.GREEN, tiles),
                    new de.kuby.kubyplugins.gui.MainScreen.Section("Leer", net.kyori.adventure.text.format.TextColor.color(0x64C0FF),
                            de.kuby.kubyplugins.ui.KitData.Box.NAVY, List.of()));
            canvas.accept("Hauptmenü", () -> de.kuby.kubyplugins.gui.MainScreen.canvas(new de.kuby.kubyplugins.gui.MainScreen.View(
                    "_WWWWWWWWWWWWWWW", "Skyblock", 999_999_999_999L, 999_999_999L, qs, secs, qs)));
        }

        // UI 2.0 Hauptmenü (SMP): die acht Vergleichszustände des Archivs, dazu 0/1/5/6/12 Einträge, lange Namen,
        // riesige Beträge (Kurzform mit Tooltip) und Einträge ohne eigenes Bild
        for (String n : de.kuby.kubyplugins.gui.MenuPanel.TESTS)
            canvas.accept("Hauptmenü UI2 " + n, () -> de.kuby.kubyplugins.gui.MenuPanel.render(
                    de.kuby.kubyplugins.gui.MenuPanel.testView(n, null), de.kuby.kubyplugins.gui.MenuPanel.TEST_ART));
        for (int count : new int[]{0, 1, 5, 6, 12}) {
            final int nTiles = count;
            canvas.accept("Hauptmenü UI2 " + count + " Einträge", () -> {
                var base = de.kuby.kubyplugins.gui.MenuPanel.testView("Alltag", null);
                List<de.kuby.kubyplugins.gui.MainScreen.Tile> ts = new ArrayList<>();
                for (int i = 0; i < nTiles; i++)
                    ts.add(i % 2 == 0 ? base.sections().get(1).tiles().get(i % 10)
                            : new de.kuby.kubyplugins.gui.MainScreen.Tile("WWWWWWWWWWWWWWWW", "W".repeat(80),
                            de.kuby.kubyplugins.ui.KitData.Icon.values()[i * 5], NO));
                var secs = List.of(base.sections().get(0), new de.kuby.kubyplugins.gui.MainScreen.Section("Alltag",
                        base.sections().get(1).color(), base.sections().get(1).box(), ts), base.sections().get(2));
                return de.kuby.kubyplugins.gui.MenuPanel.render(new de.kuby.kubyplugins.gui.MainScreen.View(
                        "_WWWWWWWWWWWWWWW", "SMP", 999_999_999_999_999L, 999_999_999_999L, base.quick(), secs, base.footer(),
                        null, null, 1, nTiles > 10 ? 1 : 0, null));
            });
        }

        // Homes: volle Liste mit langen Namen, Kauf-Knopf; leer ohne Platz
        {
            // Boni zählen auch mit Rang: 30 + 1 (Voten) + 3 (/verify) + 3 (gekauft) = 37, ohne Rang 1 + 1 + 3 + 3 = 8
            if (de.kuby.kubyplugins.service.HomeService.total(1, 30, true, true, 3) != 37
                    || de.kuby.kubyplugins.service.HomeService.total(1, 0, true, true, 3) != 8
                    || de.kuby.kubyplugins.service.HomeService.total(1, 30, false, false, 3) != 33) fails.add("Homes: Plätze falsch gerechnet");
            List<de.kuby.kubyplugins.gui.HomesScreen.Home> hs = new ArrayList<>();
            for (int i = 0; i < 30; i++) {
                hs.add(new de.kuby.kubyplugins.gui.HomesScreen.Home("WWWWWWWWWWWWWWWW", "WWWWWWWWWWWW", -29_999_999, 320, 29_999_999,
                        i == 1, NO, NO));
            }
            canvas.accept("Homes voll", () -> de.kuby.kubyplugins.gui.HomesScreen.canvas(new de.kuby.kubyplugins.gui.HomesScreen.View(
                    hs, 30, NO, "Platz kaufen · 999.999.999 XP", NO, List.of("W".repeat(100), "W".repeat(100)), de.kuby.kubyplugins.ui.Canvas.Paging.sample(1))));
            canvas.accept("Homes leer", () -> de.kuby.kubyplugins.gui.HomesScreen.canvas(new de.kuby.kubyplugins.gui.HomesScreen.View(
                    List.of(), 0, NO, null, null, List.of())));
            canvas.accept("Homes Vorlage", () -> de.kuby.kubyplugins.gui.HomesPanel.render(
                    de.kuby.kubyplugins.gui.HomesPanel.testView(1, -1, null)));
            // Survival: drei Infozeilen, kein Kaufen; letztes Home der letzten Seite zum Löschen markiert
            canvas.accept("Homes Survival", () -> de.kuby.kubyplugins.gui.HomesScreen.canvas(new de.kuby.kubyplugins.gui.HomesScreen.View(
                    hs.subList(0, 7), 7, NO, null, null, List.of("W".repeat(100), "i".repeat(100), "W i ".repeat(25)),
                    de.kuby.kubyplugins.ui.Canvas.Paging.sample(1))));
        }

        // Tageskalender, Tagespot, Bestenlisten, Erfolge, Titel, Kits: Grenzwerte und leer
        {
            long[] rw = new long[30];
            java.util.Arrays.fill(rw, 999_999_999L);
            canvas.accept("Tageskalender", () -> de.kuby.kubyplugins.gui.DailyScreens.calendar(
                    new de.kuby.kubyplugins.gui.DailyScreens.Calendar(29, true, rw, NO, new boolean[]{false, false, true, false, false, false, true,
                            false, false, true, false, false, false, true, false, false, false, false, false, true, true, false, false,
                            false, false, false, false, false, false, true})));
            canvas.accept("Tageskalender fertig", () -> de.kuby.kubyplugins.gui.DailyScreens.calendar(
                    new de.kuby.kubyplugins.gui.DailyScreens.Calendar(30, false, rw, NO)));
            canvas.accept("Tagespot", () -> de.kuby.kubyplugins.gui.DailyScreens.pot(new de.kuby.kubyplugins.gui.DailyScreens.Pot(
                    999_999_999_999L, 50, 9_999_999L, 999_999L, 50, 23, 1439, n -> NO)));
            List<de.kuby.kubyplugins.gui.TopListScreen.Entry> top = new ArrayList<>();
            for (int i = 1; i <= 10; i++) top.add(new de.kuby.kubyplugins.gui.TopListScreen.Entry(i, "_WWWWWWWWWWWWWWW", "999.999.999.999$", "WWWWWWWWWWWW · 99999/99999"));
            canvas.accept("Bestenliste", () -> de.kuby.kubyplugins.gui.TopListScreen.canvas(new de.kuby.kubyplugins.gui.TopListScreen.View(
                    "WWWWWWWWWWWW", "W".repeat(60), de.kuby.kubyplugins.ui.KitData.Icon.STAR, net.kyori.adventure.text.format.TextColor.color(0xF8D35A),
                    top, "W".repeat(80))));
            canvas.accept("Bestenliste leer", () -> de.kuby.kubyplugins.gui.TopListScreen.canvas(new de.kuby.kubyplugins.gui.TopListScreen.View(
                    "Vermögen", "", de.kuby.kubyplugins.ui.KitData.Icon.GOLD_INGOT, net.kyori.adventure.text.format.TextColor.color(0xF8D35A),
                    List.of(), null)));
            List<de.kuby.kubyplugins.gui.ProgressScreens.Ach> ach = new ArrayList<>();
            for (int i = 0; i < de.kuby.kubyplugins.gui.ProgressScreens.ACH_PER; i++) ach.add(new de.kuby.kubyplugins.gui.ProgressScreens.Ach("W".repeat(30), "W".repeat(60),
                    de.kuby.kubyplugins.ui.KitData.Icon.STAR, 999_999_999L, 999_999_999L, 999_999L, i % 2 == 0));
            canvas.accept("Erfolge", () -> de.kuby.kubyplugins.gui.ProgressScreens.achievements(
                    new de.kuby.kubyplugins.gui.ProgressScreens.Achievements(9999, 9999, ach, 98, 99, n -> NO)));
            List<de.kuby.kubyplugins.gui.ProgressScreens.Tag> tg = new ArrayList<>();
            for (int i = 0; i < 30; i++) tg.add(new de.kuby.kubyplugins.gui.ProgressScreens.Tag("W".repeat(30),
                    net.kyori.adventure.text.format.TextColor.color(0xFF55FF), i % 3 != 0, i == 1, i % 3 != 0 ? NO : null));
            canvas.accept("Titel", () -> de.kuby.kubyplugins.gui.ProgressScreens.tags(new de.kuby.kubyplugins.gui.ProgressScreens.Tags("W".repeat(40), tg, NO,
                    de.kuby.kubyplugins.ui.Canvas.Paging.sample(1))));
            canvas.accept("Titel leer", () -> de.kuby.kubyplugins.gui.ProgressScreens.tags(new de.kuby.kubyplugins.gui.ProgressScreens.Tags(null, List.of(), NO)));
            List<de.kuby.kubyplugins.gui.ProgressScreens.KitRow> kr = new ArrayList<>();
            for (int i = 0; i < 8; i++) kr.add(new de.kuby.kubyplugins.gui.ProgressScreens.KitRow("W".repeat(30), de.kuby.kubyplugins.ui.KitData.Icon.IRON_CHESTPLATE,
                    "W".repeat(80), "9999 Std.", "WWWWWWWWWWWW", i % 2 == 0, "W".repeat(40), i % 2 == 0, NO, NO));
            canvas.accept("Kits", () -> de.kuby.kubyplugins.gui.ProgressScreens.kits(kr, null, de.kuby.kubyplugins.ui.Canvas.Paging.sample(1)));
            canvas.accept("Kits leer", () -> de.kuby.kubyplugins.gui.ProgressScreens.kits(List.of()));
            canvas.accept("Kits Admin", () -> de.kuby.kubyplugins.gui.ProgressScreens.kits(kr, pl -> { }, de.kuby.kubyplugins.ui.Canvas.Paging.sample(0)));
        }

        // Team, XP-Shop, Investments, Duo-RTP, Quiz: Grenzwerte und leer
        {
            List<de.kuby.kubyplugins.gui.TeamScreen.Member> ms = new ArrayList<>();
            for (int i = 0; i < 20; i++) ms.add(new de.kuby.kubyplugins.gui.TeamScreen.Member("_WWWWWWWWWWWWWWW", i == 0, i % 2 == 0));
            canvas.accept("Team", () -> de.kuby.kubyplugins.gui.TeamScreen.canvas(new de.kuby.kubyplugins.gui.TeamScreen.View(
                    "WWWWWWWWWWWWWWWW", 999, 0.5, ms, 999, 999_999_999_999L, 6, 99, 99, true, 999_999_999L, true,
                    NO, NO, NO, NO, NO, NO, NO)));
            canvas.accept("Team keins", () -> de.kuby.kubyplugins.gui.TeamScreen.canvas(new de.kuby.kubyplugins.gui.TeamScreen.View(
                    null, 0, 0, List.of(), 0, 0, 0, 0, 0, false, 999_999_999L, false, null, null, null, null, null, null, null)));
            // XP-Shop (v2.05): Übersicht und jede Kategorie je Modus, englisch, leer
            de.kuby.kubyplugins.gui.XpShopScreen.Actions xa = new de.kuby.kubyplugins.gui.XpShopScreen.Actions() {
                public Consumer<Player> home() { return NO; }
                public Consumer<Player> category(String id) { return NO; }
                public Consumer<Player> page(int page) { return NO; }
                public Consumer<Player> buy(String id) { return NO; }
                public Consumer<Player> amount(String id, int amount) { return NO; }
            };
            for (String xm : new String[]{de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SKYBLOCK}) {
                canvas.accept("XP-Shop " + xm, () -> de.kuby.kubyplugins.gui.XpShopScreen.canvas(
                        de.kuby.kubyplugins.gui.XpShopScreen.sample(plugin.getConfig(), xm, null, 999_999_999L, false), xa));
                for (var xc : de.kuby.kubyplugins.gui.XpShopScreen.categories(plugin.getConfig(), xm)) {
                    canvas.accept("XP-Shop " + xm + " " + xc.id(), () -> de.kuby.kubyplugins.gui.XpShopScreen.canvas(
                            de.kuby.kubyplugins.gui.XpShopScreen.sample(plugin.getConfig(), xm, xc.id(), 5_000, false), xa));
                    canvas.accept("XP-Shop " + xm + " " + xc.id() + " englisch", () -> de.kuby.kubyplugins.gui.XpShopScreen.canvas(
                            de.kuby.kubyplugins.gui.XpShopScreen.sample(plugin.getConfig(), xm, xc.id(), 999_999_999L, true), xa));
                }
            }
            // Chip-Shop (v2.07): Übersicht und jede Kategorie, mit wenig und mit vielen Chips
            de.kuby.kubyplugins.casino.ChipShop.Actions cha = new de.kuby.kubyplugins.casino.ChipShop.Actions() {
                public Consumer<Player> home() { return NO; }
                public Consumer<Player> category(String id) { return NO; }
                public Consumer<Player> page(int page) { return NO; }
                public Consumer<Player> buy(String id) { return NO; }
            };
            canvas.accept("Chip-Shop", () -> de.kuby.kubyplugins.casino.ChipShop.canvas(
                    de.kuby.kubyplugins.casino.ChipShop.sample(plugin.getConfig(), null, 9_999_999_999L), cha));
            for (var cc : de.kuby.kubyplugins.casino.ChipShop.categories(plugin.getConfig())) {
                canvas.accept("Chip-Shop " + cc.id(), () -> de.kuby.kubyplugins.casino.ChipShop.canvas(
                        de.kuby.kubyplugins.casino.ChipShop.sample(plugin.getConfig(), cc.id(), 100_000), cha));
                canvas.accept("Chip-Shop " + cc.id() + " reich", () -> de.kuby.kubyplugins.casino.ChipShop.canvas(
                        de.kuby.kubyplugins.casino.ChipShop.sample(plugin.getConfig(), cc.id(), 9_999_999_999L), cha));
            }
            // Losbude (v2.07): Übersicht, halb aufgedecktes Los, Niete
            List<Canvas> lose = de.kuby.kubyplugins.casino.Losbude.samples();
            for (int li = 0; li < lose.size(); li++) {
                Canvas lc = lose.get(li);
                canvas.accept("Losbude " + li, () -> lc);
            }
            // Glücksrad-Fenster (v2.07): Casino und SMP, bereit, Wartezeit, Gold-Dreh, nach dem Gewinn
            de.kuby.kubyplugins.casino.WheelScreen.Actions wha = new de.kuby.kubyplugins.casino.WheelScreen.Actions() {
                public Consumer<Player> spin() { return NO; }
                public Consumer<Player> refresh() { return NO; }
                public Consumer<Player> casino() { return NO; }
                public Consumer<Player> buy(boolean gold) { return NO; }
            };
            for (String wheel : new String[]{"casino", "smp"}) {
                for (String state : new String[]{"ready", "wait", "gold", "win", "bought", "vip"}) {
                    canvas.accept("Glücksrad " + wheel + " " + state, () -> de.kuby.kubyplugins.casino.WheelScreen.canvas(
                            de.kuby.kubyplugins.casino.WheelScreen.sample(plugin.getConfig(), wheel, state), wha));
                }
            }
            canvas.accept("XP-Shop leer", () -> de.kuby.kubyplugins.gui.XpShopScreen.canvas(
                    de.kuby.kubyplugins.gui.XpShopScreen.sample(plugin.getConfig(), "keinmodus", null, 0, false), xa));
            List<de.kuby.kubyplugins.gui.ExtraScreens.Stock> st = new ArrayList<>();
            for (int i = 0; i < 20; i++) st.add(new de.kuby.kubyplugins.gui.ExtraScreens.Stock(org.bukkit.Material.DIAMOND,
                    "W".repeat(30), i % 3 != 0, 999_999_999L, 9999.99, 99999.99, 999_999_999L, i % 2 == 0 ? 999_999_999L : -999_999_999L, NO, NO, NO));
            canvas.accept("Investments", () -> de.kuby.kubyplugins.gui.ExtraScreens.investments(
                    new de.kuby.kubyplugins.gui.ExtraScreens.Portfolio(999_999_999_999L, 1, 1_000_000, st,
                            de.kuby.kubyplugins.ui.Canvas.Paging.sample(1))));
            canvas.accept("Investments leer", () -> de.kuby.kubyplugins.gui.ExtraScreens.investments(
                    new de.kuby.kubyplugins.gui.ExtraScreens.Portfolio(0, 0, 1000, List.of())));
            de.kuby.kubyplugins.gui.DuoScreen.samples(canvas);
            de.kuby.kubyplugins.gui.StatsPage.samples(canvas);
            List<de.kuby.kubyplugins.gui.ExtraScreens.Category> qc = new ArrayList<>();
            for (int i = 0; i < 7; i++) qc.add(new de.kuby.kubyplugins.gui.ExtraScreens.Category("W".repeat(20),
                    de.kuby.kubyplugins.ui.KitData.Icon.BOOK, 99_999, i == 0, NO));
            canvas.accept("Quiz-Abstimmung", () -> de.kuby.kubyplugins.gui.ExtraScreens.quiz(
                    new de.kuby.kubyplugins.gui.ExtraScreens.Quiz("W".repeat(30), 99_999, qc)));
        }

        // Cutscene „Das Schwert im Stein“: jedes Bild berechnen, Kamera und Teile müssen endliche Werte haben
        try {
            String err = cutsceneCheck(new de.kuby.kubyplugins.cinema.scenes.SwordInStone(new de.kuby.kubyplugins.cinema.V3(0.5, 64, 0.5),
                    new de.kuby.kubyplugins.cinema.V3(0.4, 0, -1), 11, 42L, 30f));
            if (err != null) fails.add("Cutscene Schwert: " + err);
            else ok[0]++;
        } catch (Throwable t) {
            fails.add("Cutscene Schwert: " + t);
        }
        for (int tier = 0; tier < 4; tier++) {
            try {
                String err = cutsceneCheck(new de.kuby.kubyplugins.cinema.scenes.CrateReveal(new de.kuby.kubyplugins.cinema.V3(0.5, 64, 0.5),
                        new de.kuby.kubyplugins.cinema.V3(0.5, 64, 0.5), tier, "minecraft:diamond", "W".repeat(22), "0,1 %", 7L));
                if (err != null) fails.add("Cutscene Kiste " + tier + ": " + err);
                else ok[0]++;
            } catch (Throwable t) {
                fails.add("Cutscene Kiste " + tier + ": " + t);
            }
        }

        // Prüfungen aus den Addons (z. B. Survival-Juwelenshop, Möbel- und Pet-Katalog)
        for (java.util.Map.Entry<String, Supplier<Canvas>> en : plugin.selfTestCanvases().entrySet()) {
            canvas.accept(en.getKey(), en.getValue());
        }
        for (java.util.Map.Entry<String, Supplier<String>> en : plugin.selfTestChecks().entrySet()) {
            try {
                String err = en.getValue().get();
                if (err != null) fails.add(en.getKey() + ": " + err);
                else ok[0]++;
            } catch (Throwable t) {
                fails.add(en.getKey() + ": " + t);
            }
        }

        // Währungen und Pässe je Modus (v2.05): XP nur SMP/Skyblock, Tokens nur Survival; Battlepass SMP, Skypass Skyblock
        try {
            String smp = de.kuby.kubyplugins.service.ModeService.SMP, sky = de.kuby.kubyplugins.service.ModeService.SKYBLOCK,
                    surv = de.kuby.kubyplugins.service.ModeService.SURVIVAL;
            if (!de.kuby.kubyplugins.service.ModeService.hasCurrency(smp, "xp") || !de.kuby.kubyplugins.service.ModeService.hasCurrency(sky, "xp")
                    || de.kuby.kubyplugins.service.ModeService.hasCurrency(surv, "xp")) fails.add("Währung: XP nicht nur in SMP und Skyblock");
            if (!de.kuby.kubyplugins.service.ModeService.hasCurrency(surv, "tokens") || de.kuby.kubyplugins.service.ModeService.hasCurrency(smp, "tokens")
                    || de.kuby.kubyplugins.service.ModeService.hasCurrency(sky, "tokens")) fails.add("Währung: Tokens nicht nur in Survival");
            if (!de.kuby.kubyplugins.service.BattlepassService.enabled(smp) || !de.kuby.kubyplugins.service.BattlepassService.enabled(sky)
                    || de.kuby.kubyplugins.service.BattlepassService.enabled(surv)) fails.add("Pässe: Battlepass/Skypass falsch freigegeben");
            if (!"skypass".equals(de.kuby.kubyplugins.service.BattlepassService.passOf(sky))
                    || !"battlepass".equals(de.kuby.kubyplugins.service.BattlepassService.passOf(smp))) fails.add("Pässe: falscher Pass je Modus");
            var bpq = plugin.battlepass().pool(de.kuby.kubyplugins.service.BattlepassService.Period.DAILY, "battlepass");
            var spq = plugin.battlepass().pool(de.kuby.kubyplugins.service.BattlepassService.Period.DAILY, "skypass");
            if (spq.isEmpty() || spq.stream().map(q -> q.id()).toList().equals(bpq.stream().map(q -> q.id()).toList()))
                fails.add("Skypass: keine eigenen Tagesaufgaben");
            if (plugin.battlepass().rewardLevels(de.kuby.kubyplugins.service.BattlepassService.PREMIUM, "skypass") < 50)
                fails.add("Skypass: zu wenige Premium-Belohnungen");
        } catch (Throwable t) {
            fails.add("Währungen/Pässe: " + t);
        }

        // XP-Shop (v2.05): jedes Angebot gültig (Items, Verzauberungen, Schlüssel, Booster), SMP mit PvP/Bauen/Team/Survival,
        // Skyblock mit Insel, beide mit 3x3- und 5x5-Spitzhacke
        try {
            for (String xm : new String[]{de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SKYBLOCK}) {
                var cats = de.kuby.kubyplugins.gui.XpShopScreen.categories(plugin.getConfig(), xm);
                java.util.Set<String> ids = new java.util.HashSet<>();
                for (var cat : cats) ids.add(cat.id());
                for (String need : new String[]{"geld", "juwelen", "keys", "booster", "optools"}) {
                    if (!ids.contains(need)) fails.add("XP-Shop " + xm + ": Kategorie " + need + " fehlt");
                }
                for (String need : xm.equals(de.kuby.kubyplugins.service.ModeService.SMP)
                        ? new String[]{"pvp", "bauen", "team", "survival"} : new String[]{"insel"}) {
                    if (!ids.contains(need)) fails.add("XP-Shop " + xm + ": Kategorie " + need + " fehlt");
                }
                java.util.Set<String> seen = new java.util.HashSet<>();
                int area3 = 0, area5 = 0;
                for (var o : de.kuby.kubyplugins.gui.XpShopScreen.allOffers(plugin.getConfig(), xm)) {
                    if (!seen.add(o.id())) fails.add("XP-Shop " + xm + ": doppelte ID " + o.id());
                    String err = de.kuby.kubyplugins.gui.XpShopScreen.check(plugin, o);
                    if (err != null) fails.add("XP-Shop " + xm + " " + o.id() + ": " + err);
                    if ("ITEM".equals(o.kind()) && err == null) {
                        for (var it : de.kuby.kubyplugins.gui.XpShopScreen.items(o)) {
                            int ar = de.kuby.kubyplugins.listener.AreaToolListener.area(it);
                            if (ar == 3) area3++;
                            if (ar == 5) area5++;
                        }
                    }
                }
                if (area3 == 0 || area5 == 0) fails.add("XP-Shop " + xm + ": 3x3- oder 5x5-Spitzhacke fehlt");
            }
            // Fläche: 5x5 = 24 weitere Blöcke, 3x3 = 8, je Ebene
            var w = org.bukkit.Bukkit.getWorlds().get(0);
            var b = w.getBlockAt(0, 200, 0);
            for (org.bukkit.block.BlockFace f : new org.bukkit.block.BlockFace[]{org.bukkit.block.BlockFace.UP, org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.EAST}) {
                var pl3 = de.kuby.kubyplugins.listener.AreaToolListener.plane(b, f, 3);
                var pl5 = de.kuby.kubyplugins.listener.AreaToolListener.plane(b, f, 5);
                if (pl3.size() != 8 || pl5.size() != 24) fails.add("Flächen-Werkzeug " + f + ": " + pl3.size() + "/" + pl5.size() + " statt 8/24");
                for (var x : pl5) {
                    int dx = x.getX() - b.getX(), dy = x.getY() - b.getY(), dz = x.getZ() - b.getZ();
                    boolean inPlane = switch (f) {
                        case UP -> dy == 0;
                        case EAST -> dx == 0;
                        default -> dz == 0;
                    };
                    if (!inPlane || Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) > 2) {
                        fails.add("Flächen-Werkzeug " + f + ": Block außerhalb der Ebene");
                        break;
                    }
                }
            }
        } catch (Throwable t) {
            fails.add("XP-Shop: " + t);
        }

        // Chip-Shop (v2.07): fünf Kategorien, jedes Angebot gültig (Kosmetik als CASINO, Titel, Booster, Ränge),
        // Preise 30.000 bis über 1,5 Mio., Casino-Kosmetik in jedem Modus im Katalog
        try {
            var cats = de.kuby.kubyplugins.casino.ChipShop.categories(plugin.getConfig());
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (var cat : cats) ids.add(cat.id());
            for (String need : new String[]{"kosmetik", "effekte", "booster", "raenge", "titel"}) {
                if (!ids.contains(need)) fails.add("Chip-Shop: Kategorie " + need + " fehlt");
            }
            long min = Long.MAX_VALUE, max = 0;
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (var o : de.kuby.kubyplugins.casino.ChipShop.allOffers(plugin.getConfig())) {
                if (!seen.add(o.id())) fails.add("Chip-Shop: doppelte ID " + o.id());
                String err = de.kuby.kubyplugins.casino.ChipShop.check(plugin, o);
                if (err != null) fails.add("Chip-Shop " + o.id() + ": " + err);
                min = Math.min(min, o.price());
                max = Math.max(max, o.price());
            }
            if (min < 30_000 || max < 1_500_000) fails.add("Chip-Shop: Preise " + min + " bis " + max + " (erwartet ab 30.000 bis mindestens 1,5 Mio.)");
            for (String m : new String[]{de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SURVIVAL,
                    de.kuby.kubyplugins.service.ModeService.SKYBLOCK, de.kuby.kubyplugins.service.ModeService.HUB}) {
                boolean in = plugin.cosmetics().catalogue(m).stream().anyMatch(i -> i.id().equals("c_chipkrone"));
                if (!in) fails.add("Chip-Shop: Casino-Kosmetik fehlt im Katalog von " + m);
            }
        } catch (Throwable t) {
            fails.add("Chip-Shop: " + t);
        }

        // Casino: Juwelen nur in den freigegebenen Spielen, sonst immer Chips (auch wenn der Spieler Juwelen gewählt hat)
        try {
            var cp = plugin.casinoPlay();
            if (cp != null) {
                if (!cp.jewelGame("blackjack")) fails.add("Casino: Blackjack muss Juwelen erlauben");
                for (String g : new String[]{"roulette", "slots", "crash", "plinko", "rennen", "losbude"}) {
                    if (cp.jewelGame(g)) fails.add("Casino: " + g + " darf keine Juwelen erlauben");
                    if (cp.cur(java.util.UUID.randomUUID(), g) != de.kuby.kubyplugins.service.CasinoPlay.Cur.CHIPS)
                        fails.add("Casino: " + g + " spielt nicht mit Chips");
                }
            }
        } catch (Throwable t) {
            fails.add("Casino-Währung: " + t);
        }

        // High-Roller (weinrot): Serie +0,5x bis x8, normal bis x2,5; Juwelen auch am High-Roller-Blackjack
        try {
            var cp = plugin.casinoPlay();
            if (cp != null) {
                if (Math.abs(cp.streakMult("blackjack_hr", 14) - 8.0) > 1e-9) fails.add("High-Roller-Serie nach 14 Siegen: " + cp.streakMult("blackjack_hr", 14));
                if (cp.streakMult("blackjack_hr", 30) > 8.0) fails.add("High-Roller-Serie über x8");
                if (Math.abs(cp.streakMult("blackjack", 30) - 2.5) > 1e-9) fails.add("normale Serie nicht bei x2,5: " + cp.streakMult("blackjack", 30));
                if (!cp.jewelGame("blackjack_hr")) fails.add("High-Roller-Blackjack erlaubt keine Juwelen");
            }
            if (plugin.pokerHr() == null || !plugin.pokerHr().isHighRoller()) fails.add("High-Roller-Pokertisch fehlt");
            if (plugin.pokerVio() == null || plugin.pokerVio().tier() != de.kuby.kubyplugins.casino.TableTier.VIOLETT) fails.add("Violetter Pokertisch fehlt");
            // Tisch-Stufen: Pflicht- und Höchsteinsatz wie vorgegeben (grün 10/100k, rot 10k/500k, violett 50k/1 Mio.)
            long[][] want = {{10, 100_000}, {10_000, 500_000}, {50_000, 1_000_000}};
            for (var t : de.kuby.kubyplugins.casino.TableTier.values()) {
                long[] w = want[t.ordinal()];
                if (t.minBet(plugin) != w[0] || t.maxBet(plugin) != w[1])
                    fails.add("Tisch-Stufe " + t.key + ": " + t.minBet(plugin) + "–" + t.maxBet(plugin) + " statt " + w[0] + "–" + w[1]);
                if (!cp.jewelGame("blackjack" + t.suffix)) fails.add("Juwelen am Blackjack-Tisch " + t.key + " nicht erlaubt");
            }
            if (Math.abs(cp.streakMult("blackjack_violett_hr", 14) - 8.0) > 1e-9) fails.add("Violette Serie nicht bis x8");
        } catch (Throwable t) {
            fails.add("High-Roller: " + t);
        }

        // Roulette: jede Wettart hat an jeder Tischfarbe Hausvorteil, auch Zahlen mit Blitz-Bonus (x2 bis x5) und mit dem
        // Cashback der Farbe auf verlorene Einsätze (grün 1–3 Blitz-Zahlen, rot 3, violett 3–5; v2.07)
        try {
            double blitzAvg = (2 + 2 + 3 + 3 + 4 + 5) / 6.0;
            for (de.kuby.kubyplugins.casino.RouletteGame g : plugin.roulettes()) {
                int[] br = g.blitzRange();
                double blitzCount = (br[0] + br[1]) / 2.0;
                double cb = plugin.casinoPlay().cashbackRate(g.game());
                for (var k : de.kuby.kubyplugins.casino.RouletteGame.Kind.values()) {
                    int hits = 0;
                    for (int n = 0; n <= 36; n++) {
                        if (new de.kuby.kubyplugins.casino.RouletteGame.Bet(null, "", k, k == de.kuby.kubyplugins.casino.RouletteGame.Kind.ZAHL ? 7
                                : k == de.kuby.kubyplugins.casino.RouletteGame.Kind.DUTZEND || k == de.kuby.kubyplugins.casino.RouletteGame.Kind.KOLONNE ? 1 : 0, 1).wins(n)) hits++;
                    }
                    double ev = hits / 37.0 * g.mult(k);
                    if (k == de.kuby.kubyplugins.casino.RouletteGame.Kind.ZAHL) ev *= 1 + blitzCount / 37.0 * (blitzAvg - 1);
                    ev += cb * (37 - hits) / 37.0;
                    if (ev >= 1.0) fails.add("Roulette " + g.tier().key + " " + k.label + ": Spieler im Vorteil (Erwartung " + String.format("%.3f", ev) + ")");
                    else ok[0]++;
                }
                if (g.minBetValue() <= 0 || g.maxRoundValue() < g.minBetValue()) fails.add("Roulette " + g.tier().key + ": Einsatzgrenzen falsch");
            }
            var gs = plugin.roulettes();
            if (!(gs.get(0).minBetValue() < gs.get(1).minBetValue() && gs.get(1).minBetValue() < gs.get(2).minBetValue()))
                fails.add("Roulette: Mindesteinsatz steigt nicht von grün über rot zu violett");
            if (!(gs.get(0).blitzRange()[1] <= gs.get(1).blitzRange()[1] && gs.get(1).blitzRange()[1] < gs.get(2).blitzRange()[1]))
                fails.add("Roulette: Blitz-Zahlen steigen nicht mit der Tischfarbe");
            if (!(plugin.casinoPlay().cashbackRate("roulette") < plugin.casinoPlay().cashbackRate("roulette_hr")
                    && plugin.casinoPlay().cashbackRate("roulette_hr") < plugin.casinoPlay().cashbackRate("roulette_violett_hr")))
                fails.add("Cashback steigt nicht mit der Tischfarbe");
        } catch (Throwable t) {
            fails.add("Roulette-Quoten: " + t);
        }

        // OP-Werkzeuge: jedes lässt sich bauen und trägt seine Art; jedes Shop-Angebot mit Werkzeug kennt es
        try {
            for (String k : de.kuby.kubyplugins.tools.SpecialTools.all().keySet()) {
                org.bukkit.inventory.ItemStack it = plugin.tools().create(k, 1);
                if (it == null || !k.equals(plugin.tools().kind(it))) fails.add("Werkzeug " + k + ": falsch gebaut");
                else ok[0]++;
            }
            // Shop für die Beta gefüllt: jeder feste Bereich hat genug Angebote
            for (String sec : de.kuby.kubyplugins.service.EconomyMarketService.DYNAMIC) {
                int n = plugin.shop().items(sec).size();
                if (n < 20) fails.add("Shop " + sec + ": nur " + n + " Angebote (mindestens 20 erwartet)");
                else ok[0]++;
            }
            for (String sec : de.kuby.kubyplugins.service.ShopService.SECTIONS) {
                for (de.kuby.kubyplugins.service.ShopService.Item it : plugin.shop().items(sec)) {
                    if (it.special() != null && de.kuby.kubyplugins.tools.SpecialTools.def(it.special()) == null) {
                        fails.add("Shop " + sec + ": unbekanntes Werkzeug " + it.special());
                    }
                }
            }
            // Shop-Fehler Luca 15.12.2026: nichts doppelt in der Suche, keine Wochenend-/Daily-Töpfe, keine Erze,
            // Köpfe, Leuchtfeuer, Bücher oder End-Sachen kaufbar
            for (org.bukkit.Material m : new org.bukkit.Material[] {org.bukkit.Material.DIAMOND, org.bukkit.Material.NETHERITE_INGOT,
                    org.bukkit.Material.NETHERITE_BLOCK, org.bukkit.Material.GOLD_INGOT, org.bukkit.Material.DRAGON_HEAD,
                    org.bukkit.Material.BEACON, org.bukkit.Material.ENCHANTED_BOOK, org.bukkit.Material.ELYTRA,
                    org.bukkit.Material.SHULKER_BOX, org.bukkit.Material.SHULKER_SHELL, org.bukkit.Material.DIAMOND_ORE,
                    org.bukkit.Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE}) {
                if (plugin.shop().buyable(m)) fails.add("Shop: " + m + " ist kaufbar (soll gesperrt sein)");
                else ok[0]++;
            }
            for (String q : new String[] {"diamond", "netherite", "gold", "bohrer", "sell", "head", "shulker"}) {
                java.util.Set<String> seenKeys = new java.util.HashSet<>();
                for (de.kuby.kubyplugins.service.ShopService.Item it : plugin.shop().search(q)) {
                    String sec = plugin.shop().sectionOf(it.id());
                    String key = it.special() != null ? "tool:" + it.special() : it.material().name();
                    if (!plugin.shop().buyable(it)) fails.add("Shop-Suche „" + q + "“: gesperrtes Item " + key);
                    else if (de.kuby.kubyplugins.service.ShopService.WEEKEND.equals(sec) || de.kuby.kubyplugins.service.ShopService.DAILY.equals(sec))
                        fails.add("Shop-Suche „" + q + "“: Angebot aus " + sec + " (" + key + ")");
                    else if (!seenKeys.add(key)) fails.add("Shop-Suche „" + q + "“: " + key + " doppelt");
                    else ok[0]++;
                }
            }
            if (plugin.trading() != null) {
                for (var t : plugin.trading().tickers()) {
                    var it = plugin.shop().byId(t.id);
                    if (it != null && !plugin.shop().buyable(it)) fails.add("Börse: gesperrtes Item " + it.material() + " als Wert");
                }
            }
        } catch (Throwable t) {
            fails.add("Werkzeuge: " + t);
        }

        // Modus-Welt: Spawn in einer anders benannten Welt zählt als Survival-Welt (Claims, Läden, Warps)
        try {
            String keyW = "modes.survival.world", keyS = "modes.survival.spawn";
            Object oldW = plugin.getConfig().get(keyW), oldS = plugin.getConfig().get(keyS);
            org.bukkit.World w0 = org.bukkit.Bukkit.getWorlds().get(0);
            try {
                plugin.getConfig().set(keyW, "gibt_es_nicht_" + w0.getName());
                plugin.getConfig().set(keyS, w0.getName() + ";0.5;64;0.5;0;0");
                if (!plugin.modes().isWorldOf(de.kuby.kubyplugins.service.ModeService.SURVIVAL, w0)) {
                    fails.add("Survival-Welt: Spawn-Welt " + w0.getName() + " wird nicht erkannt (Claims gingen dort nicht)");
                } else ok[0]++;
                plugin.getConfig().set(keyS, null);
                if (plugin.modes().isWorldOf(de.kuby.kubyplugins.service.ModeService.SURVIVAL, w0)) {
                    fails.add("Survival-Welt: fremde Welt " + w0.getName() + " zählt als Survival-Welt");
                } else ok[0]++;
            } finally {
                plugin.getConfig().set(keyW, oldW);
                plugin.getConfig().set(keyS, oldS);
            }
        } catch (Throwable t) {
            fails.add("Modus-Welt: " + t);
        }

        // Poker-Regeln (v2.02): Handbewertung mit allen Blattklassen, Kicker, A-2-3-4-5, 7 Karten, geteilter Pot
        try {
            List<String> pk = de.kuby.kubyplugins.service.PokerService.selfCheck();
            if (pk.isEmpty()) ok[0]++;
            for (String e : pk) fails.add("Poker: " + e);
        } catch (Throwable t) {
            fails.add("Poker-Regeln: " + t);
        }

        // Roulette-Physik (v2.04): 400 Würfe, jede Kugel im richtigen Fach, im Kessel, ohne Sprünge, Sprungdauer 0–5 s
        try {
            List<String> rl = de.kuby.kubyplugins.casino.RouletteTable.selfCheck();
            if (rl.isEmpty()) ok[0]++;
            for (String e : rl) fails.add("Roulette-Physik: " + e);
            plugin.getLogger().info("[Roulette-Physik] " + (rl.isEmpty() ? "ok, " : rl.size() + " Fehler, ")
                    + de.kuby.kubyplugins.casino.RouletteTable.lastStats);
        } catch (Throwable t) {
            fails.add("Roulette-Physik: " + t);
        }

        // Pferderennen (v2.05): Quoten höchstens 95 % je Wette, Platz-Chancen stimmen, 300 Rennen wie geplant
        try {
            List<String> hr = de.kuby.kubyplugins.casino.HorseRace.selfCheck();
            if (hr.isEmpty()) ok[0]++;
            for (String e : hr) fails.add("Pferderennen: " + e);
            plugin.getLogger().info("[Pferderennen] " + (hr.isEmpty() ? "ok, " : hr.size() + " Fehler, ") + de.kuby.kubyplugins.casino.HorseRace.lastStats);
        } catch (Throwable t) {
            fails.add("Pferderennen: " + t);
        }

        // Plinko (v2.05): drei Risikostufen mit 95–97 % Rückfluss, 600 Bahnen im richtigen Fach, nie durch einen Stift
        try {
            List<String> pl = de.kuby.kubyplugins.casino.Plinko.selfCheck();
            if (pl.isEmpty()) ok[0]++;
            for (String e : pl) fails.add("Plinko: " + e);
            plugin.getLogger().info("[Plinko] " + (pl.isEmpty() ? "ok, " : pl.size() + " Fehler, ") + de.kuby.kubyplugins.casino.Plinko.lastStats);
        } catch (Throwable t) {
            fails.add("Plinko: " + t);
        }

        // Glücksräder (v2.07, Casino und SMP): je 12 gültige Felder, Ziehung nach Gewicht, jede geplante Drehung landet
        // auf dem gezogenen Feld (die Nadel zeigt frei darauf), läuft nur vorwärts und wird langsamer; Gold-Dreh doppelt
        try {
            List<String> we = new ArrayList<>(de.kuby.kubyplugins.casino.WheelService.checkFields(plugin));
            StringBuilder info = new StringBuilder();
            for (String wheel : de.kuby.kubyplugins.casino.Wheel.ALL) {
                var wf = de.kuby.kubyplugins.casino.Wheel.fields(plugin.getConfig(), wheel);
                for (String e : de.kuby.kubyplugins.casino.Wheel.selfCheck(wf)) we.add(wheel + ": " + e);
                info.append(wheel).append(" im Schnitt ").append(Math.round(de.kuby.kubyplugins.casino.Wheel.expectedChips(wf)))
                        .append(" je Dreh, Hauptgewinn Feld ").append(de.kuby.kubyplugins.casino.Wheel.jackpot(wf)).append("; ");
            }
            if (!"chips:20000".equals(de.kuby.kubyplugins.casino.Wheel.doubled("chips:10000"))
                    || !"key:selten:6".equals(de.kuby.kubyplugins.casino.Wheel.doubled("key:selten:3"))
                    || !"booster:xp:2:120".equals(de.kuby.kubyplugins.casino.Wheel.doubled("booster:xp:2:60"))
                    || !"booster:xp:2:120+sell:2:120".equals(de.kuby.kubyplugins.casino.Wheel.doubled("booster:xp:2:60+sell:2:60"))
                    || !"chips:20000+key:selten:2".equals(de.kuby.kubyplugins.casino.Wheel.doubled("chips:10000+key:selten:1")))
                we.add("Gold-Dreh verdoppelt falsch");
            // Gold-Dreh zeigt den verdoppelten Gewinn an (Fix 13.12.2026), nicht den einfachen Feldnamen
            if (!"20.000 Chips (x2)".equals(de.kuby.kubyplugins.casino.Wheel.goldLabel(
                    new de.kuby.kubyplugins.casino.Wheel.Field(1, "chips:10000", "10.000 Chips")))
                    || !"6 Selten-Keys (x2)".equals(de.kuby.kubyplugins.casino.Wheel.goldLabel(
                    new de.kuby.kubyplugins.casino.Wheel.Field(1, "key:selten:3", "3 Selten-Keys")))
                    || !"HAUPTGEWINN 2.000.000 Chips (x2)".equals(de.kuby.kubyplugins.casino.Wheel.goldLabel(
                    new de.kuby.kubyplugins.casino.Wheel.Field(1, "chips:1000000", "HAUPTGEWINN 1.000.000 Chips"))))
                we.add("Gold-Dreh zeigt den Gewinn nicht verdoppelt an");
            if (we.isEmpty()) ok[0]++;
            for (String e : we) fails.add("Glücksrad: " + e);
            plugin.getLogger().info("[Glücksrad] " + (we.isEmpty() ? "ok" : we.size() + " Fehler") + ", " + info);
        } catch (Throwable t) {
            fails.add("Glücksrad: " + t);
        }

        // Wumpus-Animation (13.12.2026, sechs Animationen): Java rechnet dieselben Teil-Matrizen wie rig_build.py
        try (java.io.InputStream in = plugin.getResource(de.kuby.kubyplugins.service.WumpusRig.RESOURCE_PATH)) {
            List<String> wu = new ArrayList<>();
            if (in == null) wu.add("deco/wumpus_rig.json fehlt");
            else wu.addAll(de.kuby.kubyplugins.service.RigData.load(in).verify());
            if (plugin.discordStatue() != null && !plugin.discordStatue().animated()) wu.add("Animation nicht gestartet");
            if (wu.isEmpty()) ok[0]++;
            for (String e : wu) fails.add("Wumpus-Animation: " + e);
            plugin.getLogger().info("[Wumpus] " + (wu.isEmpty() ? "ok" : wu.size() + " Fehler"));
        } catch (Throwable t) {
            fails.add("Wumpus-Animation: " + t);
        }

        // Hub-Weltgrenze (13.12.2026, Spieler starben nach Neustart an der Grenze): Spawn innen, kein Schaden, Grenze
        // schrumpft nicht beim erneuten Anwenden
        try {
            org.bukkit.World hw = plugin.hubSettings().world();
            if (hw != null) {
                List<String> hb = new ArrayList<>();
                double before = hw.getWorldBorder().getSize();
                plugin.hubSettings().applyAll();
                org.bukkit.WorldBorder wb = hw.getWorldBorder();
                org.bukkit.Location sp = plugin.modes().spawnOf(de.kuby.kubyplugins.service.ModeService.HUB);
                if (sp != null && sp.getWorld() != null && sp.getWorld().equals(hw) && !wb.isInside(sp)) hb.add("Spawn liegt außerhalb der Grenze");
                if (wb.getDamageAmount() > 0) hb.add("Grenze macht Schaden");
                if (before < 5.9e7 && wb.getSize() + 1e-6 < before) hb.add("Grenze geschrumpft: " + before + " → " + wb.getSize());
                if (hb.isEmpty()) ok[0]++;
                for (String e : hb) fails.add("Hub-Weltgrenze: " + e);
                plugin.getLogger().info("[Hub-Grenze] " + (hb.isEmpty() ? "ok, " + (int) wb.getSize() : hb.size() + " Fehler"));
            }
        } catch (Throwable t) {
            fails.add("Hub-Weltgrenze: " + t);
        }

        // Kisten-Animationen (13.12.2026): alle 18 Rigs geladen, Rechnung wie tools/build_crate_rigs.py, Öffnen vorhanden
        try {
            List<String> cr = new ArrayList<>();
            var all = plugin.crates().rigs().all();
            if (all.size() != 18) cr.add(all.size() + " statt 18 Rigs geladen");
            // Kisten VII: jede Kiste je Modus mit eigenem Modell (Luca 13.12.2026)
            for (String mode : List.of("survival", "smp", "skyblock")) {
                java.util.Map<String, String> seen = new java.util.HashMap<>();
                for (var c : plugin.crates().crates(mode)) {
                    String m = plugin.crates().modelOf(c);
                    String before = m == null ? null : seen.put(m, c.id());
                    if (m == null) cr.add(mode + ":" + c.id() + " ohne Modell");
                    else if (before != null) cr.add(mode + ": " + before + " und " + c.id() + " gleiches Modell " + m);
                    else if (!all.containsKey(m)) cr.add(mode + ":" + c.id() + " Modell " + m + " ohne Animation");
                }
            }
            for (var e : all.entrySet()) {
                for (String f : e.getValue().verify()) cr.add(e.getKey() + ": " + f);
                if (e.getValue().anim("open") == null) cr.add(e.getKey() + ": keine Animation open");
                if (e.getValue().body() == null) cr.add(e.getKey() + ": kein Körper-Teil");
                // Steuerung (Besitzer 14.12.2026): nur idle und open, nach dem Öffnen sauber zurück in idle
                if (!de.kuby.kubyplugins.service.CrateRigs.CLIPS.equals(java.util.List.of("idle", "open")))
                    cr.add("Steuerung startet andere Clips als idle/open: " + de.kuby.kubyplugins.service.CrateRigs.CLIPS);
                {
                    var rg = e.getValue();
                    var idle = rg.anim(rg.idle);
                    var opn = rg.anim("open");
                    if (idle != null && !idle.loop()) cr.add(e.getKey() + ": idle läuft nicht in Schleife");
                    if (opn != null) {
                        var pl = new de.kuby.kubyplugins.service.RigData.Player(rg, idle, 0);
                        pl.play(opn, 2.0, 1);
                        double back = 2.0 + opn.length() + 3.0;
                        pl.play(idle, back, 0, de.kuby.kubyplugins.service.CrateRigs.CLOSE_BLEND);
                        double t = back + de.kuby.kubyplugins.service.CrateRigs.CLOSE_BLEND + 1.0;
                        double[][] got = pl.sample(t), want = idle == null ? rg.pose(null, 0) : rg.loopPose(idle, t - back);
                        double dev = 0;
                        for (int i = 0; i < got.length; i++) for (int j = 0; j < got[i].length; j++) dev = Math.max(dev, Math.abs(got[i][j] - want[i][j]));
                        if (dev > 1e-6 || pl.current() != idle) cr.add(e.getKey() + ": nach dem Schließen nicht sauber in idle");
                    }
                }
                // Eigene Zerlegung (statt Minecrafts SVD, die beim Blenden taumeln ließ) gibt jede Teil-Matrix zurück
                var rd = e.getValue();
                var op = rd.anim("open");
                for (int s = 0; op != null && s <= 8; s++) {
                    org.joml.Matrix4d[] bs = rd.bones(rd.pose(op, op.length() * s / 8.0));
                    for (var pt : rd.parts) {
                        if (pt.bone() < 0) continue;
                        org.joml.Matrix4d m = rd.part(bs, pt.bone());
                        var tf = de.kuby.kubyplugins.service.RigData.transform(m);
                        org.joml.Matrix4d back = new org.joml.Matrix4d().translate(tf.getTranslation().x, tf.getTranslation().y,
                                tf.getTranslation().z).rotate(new org.joml.Quaterniond(tf.getLeftRotation()))
                                .scale(tf.getScale().x, tf.getScale().y, tf.getScale().z);
                        double dev = 0;
                        for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) dev = Math.max(dev, Math.abs(back.get(c, r) - m.get(c, r)));
                        if (dev > 1e-4) { cr.add(e.getKey() + ": Zerlegung weicht ab (" + pt.name() + ")"); s = 99; break; }
                    }
                }
            }
            // Wache gegen Lucas Fehlerbild (13.12.2026, „Deckel läuft durch den Korpus“, Flügel klappen nach innen):
            // Blockbench spiegelt Keyframes (Drehung -x/-y, Verschiebung -x). Drache am Ende von open: Deckel-
            // Vorderkante hinter dem Scharnier (z 8.7) und oben, Flügelspitzen außen neben der Kiste.
            var dr = all.get("dragon");
            if (dr != null && dr.anim("open") != null) {
                var op = dr.anim("open");
                org.joml.Matrix4d[] end = dr.bones(dr.pose(op, op.length())), rest = dr.bones(null);
                int lid = -1, wl = -1, wr = -1;
                for (int i = 0; i < dr.bones.size(); i++) {
                    String n = dr.bones.get(i).name();
                    if (n.equals("uppercase")) lid = i;
                    if (n.equals("wing-1")) wl = i;
                    if (n.equals("wing1")) wr = i;
                }
                if (lid < 0 || wl < 0 || wr < 0) cr.add("dragon: Deckel/Flügel-Knochen fehlen");
                else {
                    org.joml.Vector3d f = new org.joml.Matrix4d(end[lid]).mul(new org.joml.Matrix4d(rest[lid]).invert())
                            .transformPosition(new org.joml.Vector3d(0, 21.5, -9.6));
                    if (f.z < 8.7 || f.y < 15) cr.add(String.format(java.util.Locale.ROOT, "dragon: Deckel offen falsch (Vorderkante y %.1f z %.1f)", f.y, f.z));
                    double xl = end[wl].transformPosition(new org.joml.Vector3d(-17, 20, -2)).x;
                    double xr = end[wr].transformPosition(new org.joml.Vector3d(17, 20, -2)).x;
                    if (xl > -9 || xr < 9) cr.add(String.format(java.util.Locale.ROOT, "dragon: Flügel klappen nach innen (x %.1f / %.1f)", xl, xr));
                    // Nachtest 14.12.2026: so, wie Minecraft zeichnet (ItemDisplay dreht selbst um 180°), müssen
                    // Scharnier und Flügelhalter beim Öffnen an ihrer Stelle bleiben (vorher wanderten sie zur Gegenseite).
                    java.util.Map<String, double[]> pins = new java.util.LinkedHashMap<>();
                    pins.put("uppercase", new double[]{0, 11.2, 8.7});
                    pins.put("mount_wing-1", new double[]{-12.16, 16, -1.69});
                    pins.put("wing-1", new double[]{-12.16, 16, -1.69});
                    pins.put("mount_wing1", new double[]{12.16, 16, -1.69});
                    pins.put("wing1", new double[]{12.16, 16, -1.69});
                    for (org.joml.Matrix4d[] pose : new org.joml.Matrix4d[][]{end, dr.bones(dr.pose(op, op.length() * 0.4))}) {
                        for (int i = 0; i < dr.bones.size(); i++) {
                            double[] pin = pins.containsKey(dr.bones.get(i).name()) ? dr.bones.get(i).origin() : null;
                            if (pin == null) continue;
                            org.joml.Vector3d a = dr.rendered(pose, dr.bones.get(i).parent(), pin[0], pin[1], pin[2]);
                            org.joml.Vector3d b = dr.rendered(pose, i, pin[0], pin[1], pin[2]);
                            if (a.distance(b) > 0.01) cr.add(String.format(java.util.Locale.ROOT,
                                    "dragon: Drehpunkt %s löst sich im Spiel um %.2f Blöcke", dr.bones.get(i).name(), a.distance(b)));
                        }
                    }
                }
            }
            if (cr.isEmpty()) ok[0]++;
            for (String e : cr) fails.add("Kisten-Animation: " + e);
            plugin.getLogger().info("[Kisten-Animation] " + (cr.isEmpty() ? "ok, " + all.size() + " Kisten" : cr.size() + " Fehler"));
        } catch (Throwable t) {
            fails.add("Kisten-Animation: " + t);
        }

        // /keys giveall und Kadmin „Alle Kisten-Keys“ (14.12.2026): je Modus jede Kiste genau ein Schlüssel, alle Arten bekannt
        try {
            var per = plugin.keys().crateKeys();
            List<String> ke = new ArrayList<>();
            for (String m : List.of(de.kuby.kubyplugins.service.ModeService.SMP, de.kuby.kubyplugins.service.ModeService.SURVIVAL, de.kuby.kubyplugins.service.ModeService.SKYBLOCK)) {
                var want = new java.util.LinkedHashSet<String>();
                for (var c : plugin.crates().crates(m)) want.add(c.key());
                var got = per.getOrDefault(m, List.of());
                if (!new java.util.LinkedHashSet<>(got).equals(want)) ke.add(m + ": " + got + " statt " + want);
            }
            if (ke.isEmpty()) ok[0]++;
            for (String e : ke) fails.add("Alle Kisten-Keys: " + e);
            plugin.getLogger().info("[Alle Kisten-Keys] " + per);
        } catch (Throwable t) {
            fails.add("Alle Kisten-Keys: " + t);
        }

        // Spieler-Bugs (14.12.2026): alles verkaufbar ohne Gewinn-Schleife, eine Abholbox mit Seiten, letzter Ort
        try {
            List<String> se = new ArrayList<>();
            var sell = plugin.sell();
            int zero = 0;
            String zeroEx = "";
            for (org.bukkit.Material m : org.bukkit.Material.values()) {
                if (m.isLegacy() || !de.kuby.kubyplugins.service.SellService.sellable(m)) continue;
                if (sell.pieceValue(m) <= 0) {
                    zero++;
                    zeroEx = m.name();
                }
            }
            if (zero > 0) se.add(zero + " Items ohne Verkaufspreis, z. B. " + zeroEx);
            if (sell.pieceValue(org.bukkit.Material.COMMAND_BLOCK) != 0 || sell.pieceValue(org.bukkit.Material.PIG_SPAWN_EGG) != 0)
                se.add("Admin-Items verkaufbar");
            // „Alles verkaufen“ lässt Ausrüstung liegen, Rohstoffe nicht
            if (!de.kuby.kubyplugins.service.SellService.gear(new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND_SWORD))
                    || !de.kuby.kubyplugins.service.SellService.gear(new org.bukkit.inventory.ItemStack(org.bukkit.Material.TOTEM_OF_UNDYING))
                    || de.kuby.kubyplugins.service.SellService.gear(new org.bukkit.inventory.ItemStack(org.bukkit.Material.COBBLESTONE, 64)))
                se.add("Alles verkaufen: Ausrüstung falsch erkannt");
            if (sell.pieceValue(org.bukkit.Material.IRON_BLOCK) < sell.pieceValue(org.bukkit.Material.IRON_INGOT) * 5)
                se.add("Eisenblock zu billig (" + sell.pieceValue(org.bukkit.Material.IRON_BLOCK) + ")");
            double top = (1.0 + plugin.getConfig().getInt("sellmulti.max-level", 10) * plugin.getConfig().getDouble("sellmulti.step", 0.05))
                    * 1.25 * 1.5;   // höchste Stufe, Wochen-Meta, starker Verkaufs-Booster
            // schlimmster Fall: Netherit-Sell-Axt ×4, Booster ×2, höchste Stufe, Wochen-Meta (Bug-Suche 14.12.2026)
            java.util.UUID sellTester = java.util.UUID.nameUUIDFromBytes("selftest-verkauf".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            double worst = top / 1.5 * 2.0 * 4.0;
            outer:
            for (String sec : de.kuby.kubyplugins.service.EconomyMarketService.DYNAMIC) {
                for (var it : plugin.shop().items(sec)) {
                    if (it.special() != null) continue;
                    double buy = plugin.investments().priceOf(it);
                    double pay = sell.payout(sellTester, new org.bukkit.inventory.ItemStack(it.material(), it.amount()), worst);
                    if (pay >= buy) {
                        se.add("Kaufen und Verkaufen bringt Gewinn: " + it.material() + " (" + Math.round(buy) + " $ → " + Math.round(pay) + " $)");
                        break outer;
                    }
                }
            }
            // Gewinn über ein Rezept: Bretter aus gekauften Stämmen, Leuchtfeuer usw.
            for (org.bukkit.Material m : List.of(org.bukkit.Material.OAK_PLANKS, org.bukkit.Material.STICK, org.bukkit.Material.CHEST,
                    org.bukkit.Material.STONE_BRICK_SLAB, org.bukkit.Material.IRON_BLOCK, org.bukkit.Material.PACKED_ICE)) {
                double cost = sell.buyCost(m);
                if (cost < Double.POSITIVE_INFINITY && sell.payout(sellTester, new org.bukkit.inventory.ItemStack(m, 1), worst) >= cost)
                    se.add("Rezept-Gewinn: " + m);
            }
            java.util.UUID t = java.util.UUID.nameUUIDFromBytes("selftest-abholbox".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            var box = plugin.abholbox();
            box.takeAll(t);
            box.add(t, new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIRT, 40));
            box.add(t, new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIRT, 40));
            box.add(t, new org.bukkit.inventory.ItemStack(org.bukkit.Material.STONE, 200));
            if (box.size(t) != 2 + 4) se.add("Abholbox stapelt falsch: " + box.size(t) + " Stapel statt 6");
            if (box.capacity(t) != de.kuby.kubyplugins.service.AbholboxService.PAGE || !box.hasRoom(t, 39) || box.hasRoom(t, 40))
                se.add("Abholbox-Platz falsch: " + box.capacity(t));
            if (box.cost(2, false) <= 0 || box.cost(2, true) <= 0 || box.maxPages() < 2) se.add("Abholbox-Seiten ohne Preis");
            var first = box.take(t, 0);
            if (first == null || first.getType() != org.bukkit.Material.DIRT || first.getAmount() != 64) se.add("Abholbox: Entnehmen");
            box.takeAll(t);
            var hub = org.bukkit.Bukkit.getWorld(plugin.modes().worldOf(de.kuby.kubyplugins.service.ModeService.HUB));
            if (hub != null && plugin.modes().belongsTo(de.kuby.kubyplugins.service.ModeService.SMP, hub)
                    && !plugin.modes().worldOf(de.kuby.kubyplugins.service.ModeService.SMP).equals(hub.getName()))
                se.add("Lobby zählt als SMP-Welt");
            if (se.isEmpty()) ok[0]++;
            for (String e : se) fails.add("Spieler-Bugs: " + e);
            plugin.getLogger().info("[Verkauf] Beispiele: Erde " + sell.pieceValue(org.bukkit.Material.DIRT) + ", Eisenblock "
                    + sell.pieceValue(org.bukkit.Material.IRON_BLOCK) + ", Fackel " + sell.pieceValue(org.bukkit.Material.TORCH)
                    + ", Diamantschwert " + sell.pieceValue(org.bukkit.Material.DIAMOND_SWORD) + ", Leuchtfeuer "
                    + sell.pieceValue(org.bukkit.Material.BEACON) + ", Bücherregal " + sell.pieceValue(org.bukkit.Material.BOOKSHELF));
        } catch (Throwable th) {
            fails.add("Spieler-Bugs: " + th);
        }

        // Bug-Verwaltung (14.12.2026): Kategorie frei anpassen, Stand neu / in Bearbeitung / bearbeitet / archiviert
        try {
            List<String> be = new ArrayList<>();
            de.kuby.kubyplugins.beta.BountyStore.Bug x = new de.kuby.kubyplugins.beta.BountyStore.Bug();
            x.status = "offen";
            if (!de.kuby.kubyplugins.beta.BugBounty.work(x).equals("neu") || !de.kuby.kubyplugins.beta.BugBounty.matches(x, "offen")) be.add("neue Meldung nicht offen/neu");
            x.work = "arbeit";
            if (!de.kuby.kubyplugins.beta.BugBounty.matches(x, "arbeit") || de.kuby.kubyplugins.beta.BugBounty.matches(x, "erledigt")) be.add("Filter In Arbeit");
            x.work = "archiv";
            if (!de.kuby.kubyplugins.beta.BugBounty.matches(x, "archiv") || de.kuby.kubyplugins.beta.BugBounty.matches(x, "alle")
                    || de.kuby.kubyplugins.beta.BugBounty.matches(x, "offen")) be.add("Archiv taucht außerhalb des Archivs auf");
            x.work = "";
            x.status = "behoben";
            if (!de.kuby.kubyplugins.beta.BugBounty.work(x).equals("erledigt")) be.add("alte behobene Meldung nicht als bearbeitet");
            if (!de.kuby.kubyplugins.beta.BugBounty.Category.labelOf("glitch").startsWith("Glitch")
                    || !de.kuby.kubyplugins.beta.BugBounty.Category.labelOf("Kistenfehler").equals("Kistenfehler")) be.add("Kategorie-Namen");
            if (!de.kuby.kubyplugins.staff.KadminScreens.chosenCategory("eigene", " Kistenfehler ").equals("Kistenfehler")
                    || !de.kuby.kubyplugins.staff.KadminScreens.chosenCategory("lag", "egal").equals("lag")) be.add("Auswahl der Kategorie");
            for (String w : de.kuby.kubyplugins.beta.BugBounty.WORK)
                if (de.kuby.kubyplugins.beta.BugBounty.workLabel(w).isEmpty()) be.add("Stand ohne Namen: " + w);
            if (be.isEmpty()) ok[0]++;
            for (String e : be) fails.add("Bug-Verwaltung: " + e);
        } catch (Throwable t) {
            fails.add("Bug-Verwaltung: " + t);
        }

        // Tabliste (14.12.2026): jedes Rang-Badge da, keine leeren Klammern, Team gekürzt, Spalten 19/19/18 bei 56 Spielern
        try {
            List<String> te = new ArrayList<>();
            var plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
            for (var g : plugin.luckPerms().groups())
                if (!de.kuby.kubyplugins.ui.TabArt.badge(g.name()).id().equals(g.name())) te.add("kein Badge für Gruppe " + g.name());
            String solo = plain.serialize(de.kuby.kubyplugins.service.TabListService.line("vip", "Steve", null, "", false, false));
            if (!solo.equals("VIP Steve")) te.add("Zeile ohne Team/Haken: '" + solo + "'");
            String full = plain.serialize(de.kuby.kubyplugins.service.TabListService.line("owner", "Luca", "Drachenfeuerbande", "", true, false));
            if (!full.equals("OWNER Luca [Drachenfe…] ✔")) te.add("Zeile mit Team/Haken: '" + full + "'");
            String gfx = plain.serialize(de.kuby.kubyplugins.service.TabListService.line("legend", "Alex", "", "", false, true));
            if (gfx.contains("[") || !gfx.endsWith(" Alex")) te.add("Grafik-Zeile: '" + gfx + "'");
            String longRow = plain.serialize(de.kuby.kubyplugins.service.TabListService.line("netherit", "Abcdefghijklmnop", "Sehr_langer_Clanname", "", true, true));
            if (longRow.contains("\n") || !longRow.contains("[Sehr_lang…]")) te.add("lange Zeile (16 Zeichen, langer Clan): '" + longRow + "'");
            // Tab-Fix 14.12.: Grafik-Schrift nur an den Grafikzeichen, nie an Name, Clan oder Statistik (sonst Kästchen)
            {
                var row = de.kuby.kubyplugins.service.TabListService.line("admin", "Luca", "Bergbau", "", true, true);
                List<String> bad = new ArrayList<>();
                java.util.function.BiConsumer<net.kyori.adventure.text.Component, net.kyori.adventure.key.Key>[] walk = new java.util.function.BiConsumer[1];
                walk[0] = (comp, inherited) -> {
                    var font = comp.font() != null ? comp.font() : inherited;
                    if (comp instanceof net.kyori.adventure.text.TextComponent tc && !tc.content().isEmpty()) {
                        boolean pua = tc.content().codePoints().allMatch(cp -> cp >= 0xE000 && cp <= 0xF8FF);
                        boolean gfxFont = font != null && font.namespace().equals("kubytab");
                        if (pua != gfxFont) bad.add("'" + tc.content() + "' in " + font);
                    }
                    for (var ch : comp.children()) walk[0].accept(ch, font);
                };
                walk[0].accept(row, null);
                walk[0].accept(de.kuby.kubyplugins.service.TabListService.head(de.kuby.kubyplugins.service.ModeService.SURVIVAL, 3, 2, 20, true, 3), null);
                walk[0].accept(de.kuby.kubyplugins.service.TabListService.foot(true, true), null);
                for (String x : bad) te.add("Schrift vererbt: " + x);
                if (!plain.serialize(row).contains(" Luca [Bergbau] ")) te.add("Zeile mit Grafik: '" + plain.serialize(row) + "'");
                // Logo unter den Bossbars (Info-Leiste, Abstand, Quest, Nebenquest): Oberkante 10 + 9·Zeilen − 36 ≥ 19·Balken + 2
                for (int bars = 0; bars <= 4; bars++) {
                    int top = 10 + 9 * de.kuby.kubyplugins.service.TabListService.linesAbove(bars, true) - 36;
                    if (top < 19 * bars + 2) te.add(bars + " Bossbars: Logo-Oberkante " + top + " überdeckt");
                }
                if (de.kuby.kubyplugins.service.TabListService.linesAbove(0, true) != 5) te.add("ohne Bossbar nicht 5 Leerzeilen");
            }
            String head = plain.serialize(de.kuby.kubyplugins.service.TabListService.head(de.kuby.kubyplugins.service.ModeService.SMP, 86, 56, 39, true));
            if (!head.contains("NETZWERK 86") || !head.contains("SMP 56") || !head.contains("PING 39ms")) te.add("Kopf: '" + head.replace("\n", "/") + "'");
            String foot = plain.serialize(de.kuby.kubyplugins.service.TabListService.foot(false, true));
            for (String cmd : List.of("vote", "juwelenshop", "discord"))
                if (!foot.contains("/" + cmd) || plugin.getCommand(cmd) == null) te.add("Fuß: Befehl /" + cmd + " fehlt");
            java.util.Map<Integer, String> cols = java.util.Map.of(6, "[6]", 20, "[20]", 21, "[11, 10]", 56, "[19, 19, 18]", 80, "[20, 20, 20, 20]");
            for (var c : cols.entrySet()) {
                String got = java.util.Arrays.toString(de.kuby.kubyplugins.service.TabListService.columns(c.getKey()));
                if (!got.equals(c.getValue())) te.add(c.getKey() + " Spieler: Spalten " + got + " statt " + c.getValue());
            }
            if (te.isEmpty()) ok[0]++;
            for (String e : te) fails.add("Tabliste: " + e);
        } catch (Throwable t) {
            fails.add("Tabliste: " + t);
        }

        // Feinsteuerung (13.12.2026): Zahlen mit Komma oder Punkt, Anzeige mit zwei Nachkommastellen, Schritt-Grenzen
        try {
            List<String> fe = new ArrayList<>();
            Double a = de.kuby.kubyplugins.ui.FineTune.parse(" 12,35 "), b = de.kuby.kubyplugins.ui.FineTune.parse("-3.05");
            if (a == null || Math.abs(a - 12.35) > 1e-9 || b == null || Math.abs(b + 3.05) > 1e-9) fe.add("Komma/Punkt falsch gelesen");
            if (de.kuby.kubyplugins.ui.FineTune.parse("abc") != null || de.kuby.kubyplugins.ui.FineTune.parse("") != null) fe.add("Unsinn als Zahl gelesen");
            if (!"0,01".equals(de.kuby.kubyplugins.ui.FineTune.label(0.01)) || !"12,5".equals(de.kuby.kubyplugins.ui.FineTune.label(12.5))
                    || !"3".equals(de.kuby.kubyplugins.ui.FineTune.label(3.0))) fe.add("Anzeige falsch");
            if (de.kuby.kubyplugins.ui.FineTune.clampStep(0.001) != 0.01 || de.kuby.kubyplugins.ui.FineTune.clampStep(9) != 5) fe.add("Schritt-Grenzen falsch");
            if (fe.isEmpty()) ok[0]++;
            for (String e : fe) fails.add("Feinsteuerung: " + e);
        } catch (Throwable t) {
            fails.add("Feinsteuerung: " + t);
        }

        // Chip-Racks (v2.07): Gewinne werden in Rack-Chips zerlegt (größte zuerst, höchstens 10 Chips fürs Bild)
        try {
            long[] vals = {10, 50, 100, 500, 1_000, 5_000};
            List<String> re = new ArrayList<>();
            for (long amt : new long[]{10, 60, 5_660, 1_234, 49_990}) {
                long sum = 0;
                var b = de.kuby.kubyplugins.casino.ChipRack.breakdown(amt, vals, 10);
                for (int t : b) sum += vals[t];
                if (b.isEmpty() || b.size() > 10 || sum > amt) re.add(amt + " → " + b.size() + " Chips, Summe " + sum);
                if (amt <= 5_660 && amt % 10 == 0 && sum != amt) re.add(amt + " nicht genau (" + sum + ")");
            }
            if (re.isEmpty()) ok[0]++;
            for (String e : re) fails.add("Chip-Rack: " + e);
        } catch (Throwable t) {
            fails.add("Chip-Rack: " + t);
        }

        // Slot-Tempo (v2.06): jede Runde anders lang, Walzen rasten trotzdem genau und in Reihenfolge ein
        try {
            List<String> sp = de.kuby.kubyplugins.casino.SlotSpin.selfCheck();
            if (sp.isEmpty()) ok[0]++;
            for (String e : sp) fails.add("Slot-Tempo: " + e);
        } catch (Throwable t) {
            fails.add("Slot-Tempo: " + t);
        }

        // Slot-Themen (v2.05): je Automat eigene Symbole und Gewinne, jede Tabelle mit 93–97 % Rückfluss
        try {
            List<String> st = de.kuby.kubyplugins.casino.SlotTheme.selfCheck();
            if (st.isEmpty()) ok[0]++;
            for (String e : st) fails.add("Slot-Themen: " + e);
            plugin.getLogger().info("[Slot-Themen] " + (st.isEmpty() ? "ok, " : st.size() + " Fehler, ")
                    + de.kuby.kubyplugins.casino.SlotTheme.stats());
        } catch (Throwable t) {
            fails.add("Slot-Themen: " + t);
        }

        // Aufstehen von Sitzen (v2.02): Füße auf der Bodenoberkante, nie im Block darunter, Wand vor dem Sitz umgehen
        try {
            org.bukkit.World w0 = org.bukkit.Bukkit.getWorlds().get(0);
            org.bukkit.Location sp = w0.getSpawnLocation();
            int x0 = sp.getBlockX(), z0 = sp.getBlockZ(), y0 = w0.getMaxHeight() - 12;
            java.util.Map<org.bukkit.block.Block, org.bukkit.block.data.BlockData> keep = new java.util.LinkedHashMap<>();
            java.util.function.BiConsumer<org.bukkit.block.Block, org.bukkit.Material> put = (b, m) -> {
                keep.putIfAbsent(b, b.getBlockData());
                b.setType(m, false);
            };
            try {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        put.accept(w0.getBlockAt(x0 + dx, y0, z0 + dz), org.bukkit.Material.STONE);
                        for (int dy = 1; dy <= 3; dy++) put.accept(w0.getBlockAt(x0 + dx, y0 + dy, z0 + dz), org.bukkit.Material.AIR);
                    }
                }
                org.bukkit.Location seat = new org.bukkit.Location(w0, x0 + 0.5, y0 + 1, z0 + 0.5);
                // /sit: Ständer 0,1 unter den Füßen -> Füße wieder genau auf den Stein
                org.bukkit.Location r1 = de.kuby.kubyplugins.util.SafeStand.find(seat, null);
                if (r1 == null || Math.abs(r1.getY() - (y0 + 1)) > 1e-6 || r1.distanceSquared(seat) > 1e-6) {
                    fails.add("Aufstehen: /sit landet bei " + r1 + " statt auf dem Boden");
                } else ok[0]++;
                // Teppich: auf den Teppich, nicht hinein
                put.accept(w0.getBlockAt(x0, y0 + 1, z0), org.bukkit.Material.RED_CARPET);
                org.bukkit.Location r2 = de.kuby.kubyplugins.util.SafeStand.find(seat, null);
                if (r2 == null || Math.abs(r2.getY() - (y0 + 1.0625)) > 1e-6) fails.add("Aufstehen: Teppich -> " + r2);
                else ok[0]++;
                // Wand vor dem Möbel (+X): nicht in die Wand, sondern daneben auf den Boden
                for (int dy = 1; dy <= 2; dy++) put.accept(w0.getBlockAt(x0 + 1, y0 + dy, z0), org.bukkit.Material.STONE);
                org.bukkit.Location r3 = de.kuby.kubyplugins.util.SafeStand.find(seat, new org.bukkit.util.Vector(0.7, 0, 0));
                boolean inWall = r3 != null && w0.hasCollisionsIn(new org.bukkit.util.BoundingBox(r3.getX() - 0.3, r3.getY() + 0.001,
                        r3.getZ() - 0.3, r3.getX() + 0.3, r3.getY() + 1.8, r3.getZ() + 0.3));
                if (r3 == null || inWall || r3.getY() < y0 + 1 - 1e-6) fails.add("Aufstehen: Wand vor dem Sitz -> " + r3);
                else ok[0]++;
            } finally {
                java.util.List<org.bukkit.block.Block> order = new java.util.ArrayList<>(keep.keySet());
                java.util.Collections.reverse(order);
                for (org.bukkit.block.Block b : order) b.setBlockData(keep.get(b), false);
            }
        } catch (Throwable t) {
            fails.add("Aufstehen: " + t);
        }

        // Backup: Packen und Entpacken einmal echt ausprobieren
        try {
            String err = de.kuby.kubyplugins.service.BackupService.selfCheck(plugin);
            if (err != null) fails.add("Backup: " + err);
            else ok[0]++;
        } catch (Throwable t) {
            fails.add("Backup: " + t);
        }

        // Layout: Text außerhalb des Fensters, über einem Kastenrand oder über anderem Text
        java.util.LinkedHashSet<String> uniq = new java.util.LinkedHashSet<>(layout);
        plugin.getLogger().info("[Scrollen] gesamt: " + scroll[0] + " von " + scroll[1] + " Menüs");
        out.sendMessage("SELFTEST LAYOUT " + uniq.size() + " Auffälligkeiten");
        int shown = 0;
        for (String l : uniq) {
            if (shown++ >= 600) break;
            out.sendMessage("SELFTEST LAYOUT " + l);
        }
        java.util.LinkedHashSet<String> buniq = new java.util.LinkedHashSet<>(bedrock);
        out.sendMessage("SELFTEST BEDROCK " + bf[0] + " Formulare, " + bf[1] + " Knöpfe, davon " + bf[2] + " mit Bild, "
                + buniq.size() + " Auffälligkeiten");
        int bshown = 0;
        for (String l : buniq) {
            if (bshown++ >= 200) break;
            out.sendMessage("SELFTEST BEDROCK " + l);
        }
        try {
            java.nio.file.Files.writeString(new java.io.File(plugin.getDataFolder(), "bedrock-formulare.txt").toPath(), forms.toString());
        } catch (java.io.IOException ignored) {
            // nur zum Nachsehen
        }
        // Schrift-Tabelle (Ladezeit des Packs): was die Menüs gezeichnet haben, und ob eine Verschiebung im Pack fehlte
        for (String m : de.kuby.kubyplugins.ui.FontUsage.misses()) {
            fails.add("Schrift-Tabelle veraltet: Zeichen und Verschiebung " + m + " fehlen im Pack (tools/font_usage.py)");
        }
        try {
            int n = de.kuby.kubyplugins.ui.FontUsage.dump(new java.io.File(plugin.getDataFolder(), "font-usage-seen.txt"));
            out.sendMessage("SELFTEST SCHRIFT " + n + " Flächen-Zeichen gezeichnet, " + de.kuby.kubyplugins.ui.FontUsage.size()
                    + " in der Tabelle");
        } catch (java.io.IOException e) {
            out.sendMessage("SELFTEST SCHRIFT font-usage-seen.txt: " + e.getMessage());
        }
        out.sendMessage("SELFTEST " + ok[0] + " Dialoge gebaut, " + fails.size() + " Fehler");
        for (String f : fails) out.sendMessage("SELFTEST FEHLER " + f);
        plugin.getLogger().info("SELFTEST " + (fails.isEmpty() ? "OK" : "FEHLER (" + fails.size() + ")"));
    }

    private static boolean bad(double v) {
        return Double.isNaN(v) || Double.isInfinite(v);
    }

    /** Spielt ein Drehbuch rechnerisch ab; null = in Ordnung, sonst der erste Fehler. */
    static String cutsceneCheck(de.kuby.kubyplugins.cinema.Script s) {
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (int t = 0; t < s.length(); t++) {
            de.kuby.kubyplugins.cinema.Frame f = new de.kuby.kubyplugins.cinema.Frame();
            s.frame(t, f);
            if (bad(f.cam.x()) || bad(f.cam.y()) || bad(f.cam.z()) || bad(f.camYaw) || bad(f.camPitch)) return "Kamera ungültig bei Tick " + t;
            if (f.actor != null && (bad(f.actor.x()) || bad(f.actor.y()) || bad(f.headYaw))) return "Figur ungültig bei Tick " + t;
            keys.clear();
            for (de.kuby.kubyplugins.cinema.Prop p : f.props) {
                if (!keys.add(p.id())) return "Teil doppelt: " + p.id() + " bei Tick " + t;
                if (bad(p.pos().x()) || bad(p.pos().y()) || bad(p.scale().x()) || bad(p.scale().y()) || bad(p.rot()[3])) {
                    return "Teil " + p.id() + " ungültig bei Tick " + t;
                }
            }
        }
        return null;
    }
}
