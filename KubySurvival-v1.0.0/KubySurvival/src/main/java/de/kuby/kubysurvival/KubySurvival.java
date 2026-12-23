package de.kuby.kubysurvival;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysurvival.claim.ClaimCommand;
import de.kuby.kubysurvival.claim.ClaimListener;
import de.kuby.kubysurvival.claim.ClaimService;
import de.kuby.kubysurvival.claim.ClaimTool;
import de.kuby.kubysurvival.angeln.AngelCommand;
import de.kuby.kubysurvival.angeln.AngelDealer;
import de.kuby.kubysurvival.angeln.AngelFx;
import de.kuby.kubysurvival.angeln.AngelHolo;
import de.kuby.kubysurvival.angeln.AngelListener;
import de.kuby.kubysurvival.angeln.AngelMenus;
import de.kuby.kubysurvival.hud.SurvivalHud;
import de.kuby.kubysurvival.intro.IntroService;
import de.kuby.kubysurvival.jobs.Job;
import de.kuby.kubysurvival.jobs.JobCommand;
import de.kuby.kubysurvival.jobs.JobListener;
import de.kuby.kubysurvival.jobs.JobMenu;
import de.kuby.kubysurvival.jobs.JobService;
import de.kuby.kubysurvival.jobs.LevelCommand;
import de.kuby.kubysurvival.jobs.TokenShopMenu;
import de.kuby.kubysurvival.heads.HeadService;
import de.kuby.kubysurvival.graves.GraveCommand;
import de.kuby.kubysurvival.furniture.FurnitureCatalog;
import de.kuby.kubysurvival.furniture.FurnitureCommand;
import de.kuby.kubysurvival.furniture.FurnitureService;
import de.kuby.kubysurvival.graves.GraveService;
import de.kuby.kubysurvival.marry.BankService;
import de.kuby.kubysurvival.marry.MarryCommand;
import de.kuby.kubysurvival.marry.MarryMenus;
import de.kuby.kubysurvival.marry.MarryService;
import de.kuby.kubysurvival.marry.SurvivalNpc;
import de.kuby.kubysurvival.angeln.AngelService;
import de.kuby.kubysurvival.farm.FarmWorldService;
import de.kuby.kubysurvival.farmpass.FarmpassCommand;
import de.kuby.kubysurvival.farmpass.FarmpassMenu;
import de.kuby.kubysurvival.farmpass.FarmpassService;
import de.kuby.kubysurvival.pets.PetCommand;
import de.kuby.kubysurvival.pets.PetMenu;
import de.kuby.kubysurvival.pets.PetService;
import de.kuby.kubysurvival.tokens.BackpackService;
import de.kuby.kubysurvival.tokens.TokenService;
import de.kuby.kubysurvival.shops.ChestShopCommand;
import de.kuby.kubysurvival.shops.ChestShopService;
import de.kuby.kubysurvival.shops.SwCommand;
import de.kuby.kubysurvival.shops.WarpMenu;
import de.kuby.kubysurvival.shops.WarpService;
import de.kuby.kubysurvival.quests.QuestCommand;
import de.kuby.kubysurvival.quests.QuestListener;
import de.kuby.kubysurvival.quests.QuestMenu;
import de.kuby.kubysurvival.quests.QuestService;
import de.kuby.kubysurvival.quests.SideQuestCommand;
import de.kuby.kubysurvival.quests.SideQuestService;
import de.kuby.kubysurvival.shop.SurvivalShop;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Survival-Teil: Angeln, Landclaims, Jobs, Quests, Haustiere, Heiraten und Bank und mehr. Braucht KubyCore. */
public final class KubySurvival extends JavaPlugin {

    private KubyPlugins core;
    private AngelService angeln;
    private AngelMenus angelMenus;
    private AngelHolo angelHolo;
    private de.kuby.kubysurvival.angeln.AngelWorld angelWorld;
    private ClaimService claims;
    private ClaimTool claimTool;
    private SurvivalHud hud;
    private JobService jobs;
    private IntroService intro;
    private QuestService quests;
    /** Eigene Quests für SMP und Skyblock (andere Aufgaben, Daten und Belohnungen als Survival). */
    private QuestService questsSmp, questsSkyblock;
    private SideQuestService sideQuests;
    private de.kuby.kubysurvival.quests.EventService events;
    private de.kuby.kubysurvival.quests.QuestDialogs questDialogs;
    private de.kuby.kubysurvival.shops.WarpDialogs warpDialogs;
    private FarmWorldService farm;
    private WarpService warps;
    private TokenService tokens;
    private de.kuby.kubysurvival.stats.SurvivalStats survivalStats;
    private FarmpassService farmpass;
    private PetService pets;
    private BackpackService backpacks;
    private ChestShopService chestShops;
    private MarryService marry;
    private BankService bank;
    private GraveService graves;
    private FurnitureService furniture;

    public KubyPlugins core() { return core; }
    public AngelService angeln() { return angeln; }
    public AngelMenus angelMenus() { return angelMenus; }
    /** Angelwelt (null, wenn ausgeschaltet). */
    public de.kuby.kubysurvival.angeln.AngelWorld angelWorld() { return angelWorld; }
    public ClaimService claims() { return claims; }
    public ClaimTool claimTool() { return claimTool; }
    public JobService jobs() { return jobs; }
    public IntroService intro() { return intro; }
    /** Survival-Quests (Events, Farmpass und Profil hängen daran). */
    public QuestService quests() { return quests; }
    /** Quests des Modus, in dem der Spieler gerade ist (null in der Lobby). */
    public QuestService quests(java.util.UUID id) { return questsOf(core.modes().modeOf(id)); }
    public QuestService quests(org.bukkit.entity.Player p) { return quests(p.getUniqueId()); }
    public QuestService questsOf(String mode) {
        if (de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode)) return quests;
        if (de.kuby.kubyplugins.service.ModeService.SMP.equals(mode)) return questsSmp;
        if (de.kuby.kubyplugins.service.ModeService.SKYBLOCK.equals(mode)) return questsSkyblock;
        return null;
    }
    public java.util.List<QuestService> allQuests() {
        java.util.List<QuestService> out = new java.util.ArrayList<>();
        for (QuestService q : new QuestService[]{quests, questsSmp, questsSkyblock}) if (q != null) out.add(q);
        return out;
    }
    /** Quest-Aktion melden: geht an die Quests des Modus, in dem der Spieler gerade ist. */
    public void questProgress(org.bukkit.entity.Player p, String type, Object subject, long amount) {
        QuestService q = quests(p);
        if (q != null) q.progress(p, type, subject, amount);
    }
    public SideQuestService sideQuests() { return sideQuests; }
    public de.kuby.kubysurvival.quests.EventService events() { return events; }
    public de.kuby.kubysurvival.quests.QuestDialogs questDialogs() { return questDialogs; }
    public de.kuby.kubysurvival.shops.WarpDialogs warpDialogs() { return warpDialogs; }
    public FarmWorldService farm() { return farm; }
    public WarpService warps() { return warps; }
    public TokenService tokens() { return tokens; }
    public FarmpassService farmpass() { return farmpass; }
    public PetService pets() { return pets; }
    public BackpackService backpacks() { return backpacks; }
    public ChestShopService chestShops() { return chestShops; }
    public MarryService marry() { return marry; }
    public BankService bank() { return bank; }
    public GraveService graves() { return graves; }
    public FurnitureService furniture() { return furniture; }

    private static de.kuby.kubysurvival.angeln.AngelMarketScreen.Actions marketNav() {
        return (de.kuby.kubysurvival.angeln.AngelMarketScreen.Actions) java.lang.reflect.Proxy.newProxyInstance(
                KubySurvival.class.getClassLoader(), new Class<?>[]{de.kuby.kubysurvival.angeln.AngelMarketScreen.Actions.class},
                (o, m, args) -> (java.util.function.Consumer<org.bukkit.entity.Player>) pl -> { });
    }

    private static de.kuby.kubysurvival.angeln.AngelPassScreen.Actions passNav() {
        return (de.kuby.kubysurvival.angeln.AngelPassScreen.Actions) java.lang.reflect.Proxy.newProxyInstance(
                KubySurvival.class.getClassLoader(), new Class<?>[]{de.kuby.kubysurvival.angeln.AngelPassScreen.Actions.class},
                (o, m, args) -> (java.util.function.Consumer<org.bukkit.entity.Player>) pl -> { });
    }

    /** Events für den Belastungstest (/kubytest events). */
    private de.kuby.kubysurvival.angeln.FishGame fishGame;

    private void testEvents() {
        core.registerTestEvent("Survival: Angel-Minispiel", () -> {
            if (fishGame == null) return;
            getLogger().info("[Angel-Minispiel] Test-Runde gestartet für " + fishGame.startTest(3) + " Spieler in Survival");
        });
        core.registerTestEvent("Survival: Event-Kapitel laden", () -> {
            if (events != null) events.loadNextForTest();
        });
        core.registerTestEvent("Survival: Sammel-Regen und Feuerwerk", () -> {
            if (events == null) return;
            events.tickCandy();
            events.rain(events.active(), 15);
            events.fireworks(4);
        });
        core.registerTestEvent("Survival: Angel-Turnier", () -> {
            if (angeln != null && !angeln.tournamentRunning()) angeln.startTournament(2);
        });
    }

    /** /kp selftest: alle Seiten des Survival-Juwelenshops bauen, Kataloge und Bilder prüfen. */
    private void selfTests() {
        core.registerSelfTestCheck("Survival-Bank Buchungen", de.kuby.kubysurvival.marry.BankBookCheck::run);
        core.registerSelfTestCheck("Survival-Bank Datei", () -> bank == null ? "Bank fehlt" : bank.problem());
        // Angel-Shop: alle gekauft und keine, Juwelen-Seite mit scharfem Kauf-Knopf
        de.kuby.kubysurvival.angeln.AngelScreens.Nav an = (de.kuby.kubysurvival.angeln.AngelScreens.Nav) java.lang.reflect.Proxy
                .newProxyInstance(getClass().getClassLoader(), new Class<?>[]{de.kuby.kubysurvival.angeln.AngelScreens.Nav.class},
                        (o, m, args) -> (java.util.function.Consumer<org.bukkit.entity.Player>) pl -> { });
        int rn = de.kuby.kubysurvival.angeln.Rod.values().length;
        boolean[] none = new boolean[rn], all = new boolean[rn];
        java.util.Arrays.fill(all, true);
        for (int tab = 0; tab < 2; tab++) {
            int t = tab;
            core.registerSelfTestCanvas("Angel-Shop " + tab + " leer", () -> de.kuby.kubysurvival.angeln.AngelScreens.shop(
                    new de.kuby.kubysurvival.angeln.AngelScreens.ShopView(t, none, none, null, 999_999_999, 999_999, "rod:void", false, 0,
                            new de.kuby.kubysurvival.angeln.AngelScreens.Featured(t == 1 ? "rod:goettlich" : "rod:netherite", "-30 %", 30, 0)), an));
            core.registerSelfTestCanvas("Angel-Shop " + tab + " voll", () -> de.kuby.kubysurvival.angeln.AngelScreens.shop(
                    new de.kuby.kubysurvival.angeln.AngelScreens.ShopView(t, all, all, de.kuby.kubysurvival.angeln.Rod.GOETTLICH, 0, 0, null), an));
        }
        // Rute & Upgrades: nichts gekauft (scharfe Knöpfe) und alles gekauft mit laufendem Boost
        core.registerSelfTestCanvas("Angel-Rute leer", () -> de.kuby.kubysurvival.angeln.AngelScreens.rod(
                new de.kuby.kubysurvival.angeln.AngelScreens.RodView(999.9, 99, 99.9, new int[4], false, 99_999, "boost", 999_999_999,
                        999_999, false, false, 99_999, 999_999_999, 0, 99_999, 99, true, false, true, 5_000_000, 350,
                        new de.kuby.kubysurvival.angeln.AngelScreens.Featured("autoangel", "+500 XP gratis", 0, 0)), an));
        core.registerSelfTestCanvas("Angel-Rute voll", () -> de.kuby.kubysurvival.angeln.AngelScreens.rod(
                new de.kuby.kubysurvival.angeln.AngelScreens.RodView(999.9, 99, 99.9, new int[] {99, 99, 99, 99}, true, 150, null, 0,
                        0, true, true, 250, 0, 86_399, 450, 5, false, true, false, 5_000_000, 350, de.kuby.kubysurvival.angeln.AngelScreens.Featured.NONE), an));
        core.registerSelfTestCanvas("Angel-Rute Autoangel an", () -> de.kuby.kubysurvival.angeln.AngelScreens.rod(
                new de.kuby.kubysurvival.angeln.AngelScreens.RodView(12, 20, 1.7, new int[] {2, 1, 0, 3}, true, 150, "autoangel:c", 4_000_000,
                        120, false, false, 250, 999, 0, 450, 5, false, true, true, 5_000_000, 350,
                        new de.kuby.kubysurvival.angeln.AngelScreens.Featured("up:GROSSFANG", null, 0, 0)), an));
        core.registerSelfTestCanvas("Angel-Köder Angebot", () -> de.kuby.kubysurvival.angeln.AngelScreens.baits(
                new de.kuby.kubysurvival.angeln.AngelScreens.BaitView(new int[de.kuby.kubysurvival.angeln.Bait.values().length],
                        de.kuby.kubysurvival.angeln.Bait.values()[0], new boolean[de.kuby.kubysurvival.angeln.Bait.values().length],
                        new String[de.kuby.kubysurvival.angeln.Bait.values().length], null, true,
                        new de.kuby.kubysurvival.angeln.AngelScreens.Featured("bait:" + de.kuby.kubysurvival.angeln.AngelService.featuredBait().name(), "+30 % mehr", 0, 30)), an));
        // Angelpass: ohne Pass (scharfer Kauf-Knopf), mit Pass auf jeder Seite, alles abgeholt
        for (int pg = 0; pg < 5; pg++) {
            int page = pg;
            core.registerSelfTestCanvas("Angelpass Seite " + (pg + 1), () -> {
                boolean[] cl = new boolean[de.kuby.kubysurvival.angeln.AngelPass.MAX];
                for (int i = 0; i < 20; i++) cl[i] = true;
                return de.kuby.kubysurvival.angeln.AngelPassScreen.canvas(new de.kuby.kubysurvival.angeln.AngelPassScreen.View(true, 74,
                        999_999_999, 2000, 75, 550, 999_999, 999_999_999, page, cl, "level"), passNav());
            });
        }
        core.registerSelfTestCanvas("Fisch-Markt voll", () -> {
            java.util.List<de.kuby.kubysurvival.angeln.AngelMarketScreen.Card> cards = new java.util.ArrayList<>();
            for (int i = 0; i < 8; i++) {
                cards.add(new de.kuby.kubysurvival.angeln.AngelMarketScreen.Card("" + i, de.kuby.kubysurvival.angeln.FishSpecies.ALL.get(i * 9),
                        i == 3 ? 6 : 5, de.kuby.kubysurvival.angeln.FishVariant.values()[i % 4], 9999.9, 99.99, 999_999_999_999.0,
                        "WWWWWWWWWWWWWWWW", 999_999_999, i % 3 == 0));
            }
            return de.kuby.kubysurvival.angeln.AngelMarketScreen.canvas(new de.kuby.kubysurvival.angeln.AngelMarketScreen.View(cards, 1, 9,
                    999_999_999, 5, "buy:1"), marketNav());
        });
        core.registerSelfTestCanvas("Fisch-Markt leer", () -> de.kuby.kubysurvival.angeln.AngelMarketScreen.canvas(
                new de.kuby.kubysurvival.angeln.AngelMarketScreen.View(java.util.List.of(), 0, 1, 0, 0, null), marketNav()));
        core.registerSelfTestCanvas("Angelpass ohne Pass", () -> de.kuby.kubysurvival.angeln.AngelPassScreen.canvas(
                new de.kuby.kubysurvival.angeln.AngelPassScreen.View(false, 0, 0, 2000, 0, 550, 25, 999_999_999, 0,
                        new boolean[de.kuby.kubysurvival.angeln.AngelPass.MAX], "pass"), passNav()));
        // Angelwelt: alle offen (lange Namen), alle gesperrt, nicht eingerichtet
        for (int k = 0; k < 3; k++) {
            int mode = k;
            core.registerSelfTestCanvas("Angelwelt " + (mode == 0 ? "offen" : mode == 1 ? "gesperrt" : "fehlt"), () -> {
                java.util.List<de.kuby.kubysurvival.angeln.AngelScreens.SpotCard> cards = new java.util.ArrayList<>();
                String[] fish = {"rotauge", "saibling", "axolotl", "clownfisch", "seeteufel", "groenlandhai", "phoenixfisch", "ur_koi"};
                for (int i = 0; i < 8; i++) {
                    boolean open = mode == 0;
                    cards.add(new de.kuby.kubysurvival.angeln.AngelScreens.SpotCard("s" + i,
                            i == 3 ? "Sehr lange Korallen-Lagune am Riff" : "Gewässer " + (i + 1), 0x9AD8FF, "Warme Gewässer",
                            de.kuby.kubysurvival.angeln.FishSpecies.byId(fish[i]),
                            "Glück +30 % · Tempo +15 % · viel größere Fische · Schätze +3 %",
                            java.util.List.of(new de.kuby.kubysurvival.angeln.AngelScreens.SpotReq("Ab Netheriteangel", open),
                                    new de.kuby.kubysurvival.angeln.AngelScreens.SpotReq("Glitzerköder · Level 35", open)),
                            open, open && i == 0));
                }
                return de.kuby.kubysurvival.angeln.AngelScreens.world(
                        new de.kuby.kubysurvival.angeln.AngelScreens.WorldView(cards, mode == 0 ? 100 : 1, mode != 2), an);
            });
        }
        for (de.kuby.kubysurvival.shop.ShopCanvas.Page pg : de.kuby.kubysurvival.shop.ShopCanvas.Page.values()) {
            core.registerSelfTestCanvas("Survival-Juwelenshop " + pg,
                    () -> de.kuby.kubysurvival.shop.ShopCanvas.canvas(shop.sample(pg), null));
        }
        // Profil: alle Reiter, mit hohen Zahlen (große Ziffern, lange Balken)
        de.kuby.kubysurvival.stats.ProfileScreen.Head ph = new de.kuby.kubysurvival.stats.ProfileScreen.Head("Test", "Legend", true, 123);
        de.kuby.kubysurvival.stats.ProfileScreen.Actions pa = t -> p -> { };
        core.registerSelfTestCanvas("Profil Übersicht", () -> de.kuby.kubysurvival.stats.ProfileScreen.overview(ph,
                new de.kuby.kubysurvival.stats.ProfileScreen.Overview(123, 5000, 36900, "123 Std. 4 Min.", "17.10.2026", "Legend",
                        "Testteam", 12_345_678, 9_999, 25, 7, 20, "Partner", "aktiv"), pa));
        java.util.List<de.kuby.kubysurvival.stats.ProfileScreen.JobCard> pjobs = new java.util.ArrayList<>();
        for (de.kuby.kubysurvival.jobs.Job j : de.kuby.kubysurvival.stats.ProfileScreen.ORDER) {
            pjobs.add(new de.kuby.kubysurvival.stats.ProfileScreen.JobCard(j, 99, 0.5, j == de.kuby.kubysurvival.jobs.Job.MINER));
        }
        core.registerSelfTestCanvas("Profil Berufe", () -> de.kuby.kubysurvival.stats.ProfileScreen.jobs(ph,
                new de.kuby.kubysurvival.stats.ProfileScreen.Jobs(pjobs, 1_234_567, 98_765, 3), pa));
        core.registerSelfTestCanvas("Profil Quests", () -> de.kuby.kubysurvival.stats.ProfileScreen.quests(ph,
                new de.kuby.kubysurvival.stats.ProfileScreen.Quests(9999, 1234, 30, 365), pa));
        core.registerSelfTestCanvas("Profil Welt", () -> de.kuby.kubysurvival.stats.ProfileScreen.world(ph,
                new de.kuby.kubysurvival.stats.ProfileScreen.World(9_876_543, 321, 1_000_000, 12, 4000, 4000), pa));
        // Spielerwarps: lange Namen, Besitzer, Orte, Beschreibungen und große Zahlen; leer; Meine Warps; Kopf-Varianten
        de.kuby.kubysurvival.shops.WarpScreen.Actions wa = (de.kuby.kubysurvival.shops.WarpScreen.Actions) java.lang.reflect.Proxy
                .newProxyInstance(getClass().getClassLoader(), new Class<?>[]{de.kuby.kubysurvival.shops.WarpScreen.Actions.class},
                        (o, m, args) -> (java.util.function.Consumer<org.bukkit.entity.Player>) pl -> { });
        java.util.List<de.kuby.kubysurvival.shops.WarpScreen.Card> wcards = new java.util.ArrayList<>();
        for (WarpService.Category wc : new WarpService.Category[]{WarpService.Category.BUECHER, WarpService.Category.MOBFARM,
                WarpService.Category.PARKOUR}) {
            wcards.add(new de.kuby.kubysurvival.shops.WarpScreen.Card("WWWWWWWWWWWWWWWW", 0xFCA800, "MMMMMMMMMMMMMMMM", wc,
                    "WWWWWWWWWWWWWWWWWWWWWWWW", "-29999999, 320, -29999999", 999_999, 9_999_999,
                    "W".repeat(60), wc == WarpService.Category.MOBFARM));
        }
        core.registerSelfTestCanvas("Spielerwarps Liste", () -> de.kuby.kubysurvival.shops.WarpScreen.list(
                new de.kuby.kubysurvival.shops.WarpScreen.ListView(999_999_999, WarpService.Category.SPIELE, false,
                        "eine sehr lange Suche nach etwas", wcards, 1, 99), wa));
        core.registerSelfTestCanvas("Spielerwarps leer", () -> de.kuby.kubysurvival.shops.WarpScreen.list(
                new de.kuby.kubysurvival.shops.WarpScreen.ListView(0, null, true, "", java.util.List.of(), 0, 1), wa));
        core.registerSelfTestCanvas("Spielerwarps Meine", () -> de.kuby.kubysurvival.shops.WarpScreen.mine(
                new de.kuby.kubysurvival.shops.WarpScreen.MineView(999_999_999, java.util.List.of(
                        new de.kuby.kubysurvival.shops.WarpScreen.Slot(1, 50_000, wcards.get(0), false, 0),
                        new de.kuby.kubysurvival.shops.WarpScreen.Slot(2, 150_000, null, true, 0),
                        new de.kuby.kubysurvival.shops.WarpScreen.Slot(3, 500_000, null, false, 0))), wa));
        core.registerSelfTestCanvas("Spielerwarps Meine fehlt", () -> de.kuby.kubysurvival.shops.WarpScreen.mine(
                new de.kuby.kubysurvival.shops.WarpScreen.MineView(0, java.util.List.of(
                        new de.kuby.kubysurvival.shops.WarpScreen.Slot(1, 999_999_999, null, true, 999_999_999),
                        new de.kuby.kubysurvival.shops.WarpScreen.Slot(2, 999_999_999, null, false, 0))), wa));
        core.registerSelfTestCanvas("Spielerwarps Suche", de.kuby.kubysurvival.shops.WarpScreen::searchHead);
        core.registerSelfTestCanvas("Spielerwarps Formular", () -> de.kuby.kubysurvival.shops.WarpScreen.formHead(999_999_999,
                "WWWWWWWWWWWWWWWW", "„WWWWWWWWWWWWWWWW“ wirklich löschen? Die Coins gibt es nicht zurück."));
        // Quests: alle Seiten mit Grenzwerten
        de.kuby.kubysurvival.quests.QuestSamples.register(core::registerSelfTestCanvas);
        de.kuby.kubysurvival.jobs.JobScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubysurvival.claim.ClaimScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubysurvival.pets.PetScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubysurvival.farmpass.FarmpassScreen.samples(core::registerSelfTestCanvas);
        de.kuby.kubysurvival.angeln.AngelScreens.samples(core::registerSelfTestCanvas);
        core.registerSelfTestCheck("Möbel-Katalog", () -> {
            int n = 0;
            for (FurnitureCatalog.Tab t : FurnitureCatalog.tabs()) {
                int k = FurnitureCatalog.inTab(t.id()).size();
                if (k == 0) return "Reiter " + t.id() + " leer";
                n += k;
            }
            // 168 aus den Referenzbildern und 22 eigene Modelle des Besitzers (Kuby_Models.zip, v2.05)
            return FurnitureCatalog.tabs().size() == 7 && n == 190 ? null
                    : FurnitureCatalog.tabs().size() + " Reiter, " + n + " Möbel (erwartet 7 und 190)";
        });
        core.registerSelfTestCheck("Shop-Pets", () -> {
            List<PetService.Kind> list = pets.shopKinds();
            if (list.size() != 49) return list.size() + " Pets (erwartet 49)";
            for (PetService.Kind k : list) if (k.model() == null || k.rarity().isBlank()) return k.id() + " ohne Bild oder Seltenheit";
            return null;
        });
        core.registerSelfTestCheck("Shop-Bilder", () -> {
            for (FurnitureCatalog.Tab t : FurnitureCatalog.tabs()) {
                for (FurnitureCatalog.Def d : FurnitureCatalog.inTab(t.id())) {
                    try {
                        de.kuby.kubyplugins.ui.KitData.Sprite.valueOf("JSS_F_" + d.id().toUpperCase(java.util.Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        return "kein Bild für Möbel " + d.id();
                    }
                }
            }
            for (PetService.Kind k : pets.shopKinds()) {
                try {
                    de.kuby.kubyplugins.ui.KitData.Sprite.valueOf("JSS_P_" + k.id().toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    return "kein Bild für Pet " + k.id();
                }
            }
            return null;
        });
        core.registerSelfTestCheck("Survival-Shop Schlüssel", () -> {
            for (String key : List.of("episch", "farm")) if (core.keys().type(key) == null) return "Schlüssel-Art " + key + " fehlt in keys.types";
            return shop.sample(de.kuby.kubysurvival.shop.ShopCanvas.Page.CRATES).rows().size() >= 3 ? null : "Kisten fehlen in jewelshop-survival.crates";
        });
        core.registerSelfTestCheck("Quests je Modus", () -> {
            if (allQuests().size() != 3) return "Quests fehlen für einen Modus";
            for (QuestService q : allQuests()) {
                String err = q.check();
                if (err != null) return err;
            }
            return null;
        });
        core.registerSelfTestCheck("Farmpass-Seite", () -> {
            List<String[]> perks = shop.farmpassPerks();
            if (quests.farmpassExtraDaily() > 0 && !perks.get(0)[0].endsWith("Daily-Quests")) return "Daily-Quests fehlen";
            return perks.size() >= 2 ? null : "zu wenige Vorteile";
        });
    }
    private SurvivalShop shop;
    public SurvivalShop shop() { return shop; }

    @Override
    public void onEnable() {
        if (!(getServer().getPluginManager().getPlugin("KubyCore") instanceof KubyPlugins c)) {
            getLogger().severe("KubyCore fehlt oder ist nicht geladen. KubySurvival wird deaktiviert.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        core = c;
        angeln = new AngelService(this, core);
        claims = new ClaimService(this, core);
        claimTool = new ClaimTool(this);
        jobs = new JobService(this, core);
        // Angebote in den Shops von KubyCore können Tokens schenken (config angebote, extra;tokens:N)
        de.kuby.kubyplugins.service.ShopOffers.tokenSink = (id, n) -> jobs.addTokens(id, n);
        quests = new QuestService(this, core);
        questsSmp = new QuestService(this, core, de.kuby.kubyplugins.service.ModeService.SMP);
        questsSkyblock = new QuestService(this, core, de.kuby.kubyplugins.service.ModeService.SKYBLOCK);
        // SMP (Kills, Duelle, Turniere, Kopfgeld) und Skyblock (Generatoren, Insel) melden ihre Aktionen über den Kern.
        core.registerQuestHook(this::questProgress);
        sideQuests = new SideQuestService(this, core);
        events = new de.kuby.kubysurvival.quests.EventService(this, core);
        farm = new FarmWorldService(this, core);
        warps = new WarpService(this, core);
        farmpass = new FarmpassService(this, core);
        getServer().getPluginManager().registerEvents(farmpass, this);
        pets = new PetService(this, core);
        getServer().getPluginManager().registerEvents(pets, this);
        tokens = new TokenService(this, core);
        survivalStats = new de.kuby.kubysurvival.stats.SurvivalStats(this, core);
        getServer().getPluginManager().registerEvents(survivalStats, this);
        // Tokens als Belohnung im Kern (Spielzeit-Stufen, Kisten)
        core.registerGiver("tokens", (id, n) -> tokens.give(id, n, "Belohnung"));
        getServer().getPluginManager().registerEvents(tokens, this);
        backpacks = new BackpackService(this, core);
        getServer().getPluginManager().registerEvents(backpacks, this);
        chestShops = new ChestShopService(this, core);
        getServer().getPluginManager().registerEvents(chestShops, this);
        SurvivalNpc npcs = new SurvivalNpc(this);
        getServer().getPluginManager().registerEvents(npcs, this);
        marry = new MarryService(this, core, npcs);
        bank = new BankService(this, core, npcs);
        MarryMenus marryMenus = new MarryMenus(this, core, marry, bank);
        marry.wire(bank, marryMenus);
        getServer().getPluginManager().registerEvents(marry, this);
        MarryCommand marryCommand = new MarryCommand(core, marry, bank, marryMenus, npcs);
        getServer().getPluginManager().registerEvents(farm, this);
        core.homes().registerBlock(l -> farm.isFarm(l.getWorld()) ? "In der Farmwelt kannst du kein Home setzen. Sie wird jede Woche neu erstellt." : null);
        core.homes().registerBlock(l -> {
            Location spawn = core.modes().spawnOf(de.kuby.kubyplugins.service.ModeService.SURVIVAL);
            int r = core.getConfig().getInt("homes.survival.spawn-radius", 80);
            if (spawn != null && spawn.getWorld() == l.getWorld() && spawn.distanceSquared(l) <= (double) r * r) {
                return "Am Spawn kannst du kein Home setzen.";
            }
            for (String id : core.getConfig().getStringList("homes.survival.blocked-regions")) {
                var reg = core.regions().find(id);
                if (reg != null && reg.contains(l)) return id.equalsIgnoreCase("casino") ? "Im Casino kannst du kein Home setzen." : "Hier kannst du kein Home setzen.";
            }
            return null;
        });
        getServer().getPluginManager().registerEvents(sideQuests, this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubysurvival.quests.EventListener(events), this);
        // Candy Corn am Spawn: alle 5 Sekunden prüfen, verteilt wird im Takt des Events
        getServer().getScheduler().runTaskTimer(this, events::tick, 100L, 100L);
        getServer().getPluginManager().registerEvents(new QuestListener(this), this);
        intro = new IntroService(this, core);
        getServer().getPluginManager().registerEvents(intro, this);

        angelMenus = new AngelMenus(this, core, angeln);
        // Angelwelt: Unter-Modus mit 8 Gewässern (Boni, manche nur mit Angel, Köder und Level)
        if (core.getConfig().getBoolean("angeln.welt.aktiv", true)) {
            angelWorld = new de.kuby.kubysurvival.angeln.AngelWorld(this, core);
            angeln.world(angelWorld);
            getServer().getPluginManager().registerEvents(angelWorld, this);
        }
        angelHolo = new AngelHolo(this);
        AngelDealer angelDealer = new AngelDealer(this);
        AngelFx angelFx = new AngelFx(this, core, angeln);
        fishGame = new de.kuby.kubysurvival.angeln.FishGame(this, core, angeln, angelFx);
        getServer().getPluginManager().registerEvents(fishGame, this);
        getServer().getPluginManager().registerEvents(new AngelListener(this, core, angeln, angelFx, angelMenus, angelDealer, fishGame), this);
        AngelCommand angelCommand = new AngelCommand(core, angeln, angelMenus, angelHolo, angelDealer);
        angelCommand.game(fishGame);
        // Orte für die Kamerafahrt der Einführung (Survival): Priester, Bankier, Angel-Händler am Spawn
        if (core.intro() != null) {
            core.intro().registerPoints(mode -> {
                if (!de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode)) return java.util.List.of();
                org.bukkit.Location spawn = core.modes().spawnOf(mode);
                if (spawn == null || spawn.getWorld() == null) return java.util.List.of();
                java.util.List<de.kuby.kubyplugins.intro.IntroService.TourPoint> out = new java.util.ArrayList<>();
                org.bukkit.entity.Entity pr = npcs.nearest(spawn, SurvivalNpc.Role.PRIESTER, 200);
                if (pr != null) out.add(new de.kuby.kubyplugins.intro.IntroService.TourPoint(pr.getLocation().add(0, 1.4, 0), "Priester",
                        "<gray>Heiraten mit Antrag und Ja-Wort <dark_gray>· <white>/marry"));
                org.bukkit.entity.Entity bk = npcs.nearest(spawn, SurvivalNpc.Role.BANKIER, 200);
                if (bk != null) out.add(new de.kuby.kubyplugins.intro.IntroService.TourPoint(bk.getLocation().add(0, 1.4, 0), "Bankier",
                        "<gray>Ehe- und Freundes-Konten <dark_gray>· <white>/bank"));
                for (org.bukkit.entity.Entity e : spawn.getWorld().getNearbyEntities(spawn, 200, 60, 200)) {
                    if (angelDealer.is(e)) {
                        out.add(new de.kuby.kubyplugins.intro.IntroService.TourPoint(e.getLocation().add(0, 1.4, 0), "Angel-Händler",
                                "<gray>Angeln, Köder und das Fischbuch <dark_gray>· <white>/angeln"));
                        break;
                    }
                }
                return out;
            });
        }
        getServer().getPluginManager().registerEvents(new ClaimListener(this, core), this);
        getServer().getPluginManager().registerEvents(new JobListener(this, jobs), this);
        hud = new SurvivalHud(this, core);
        getServer().getPluginManager().registerEvents(hud, this);
        command("angeln", angelCommand);
        PluginCommand angelnCmd = getCommand("angeln");
        if (angelnCmd != null) angelnCmd.setTabCompleter(angelCommand);
        command("claim", new ClaimCommand(this));
        command("bauwelt", (sender, cmd, label, args) -> {
            if (sender instanceof Player p) intro.toBuildWorld(p);
            return true;
        });
        // /tutorial führt jetzt zur neuen Einführung im Kern (Willkommens-Tour bzw. Einführung des Modus)
        command("tutorial", (sender, cmd, label, args) -> {
            if (!(sender instanceof Player p)) return true;
            if (core.intro() != null) core.intro().command(p, args);
            else intro.start(p);
            return true;
        });
        core.registerKpSub("tutorial", (p, args) -> {
            if (p.hasPermission("kuby.admin")) intro.admin(p, args);
            else Msg.send(p, "<red>Nur Admins.");
        });
        core.registerKpSub("bauwelt", (p, args) -> {
            if (!p.hasPermission("kuby.admin")) Msg.send(p, "<red>Nur Admins.");
            else if (args.length > 1 && args[1].equalsIgnoreCase("setzen")) intro.setBuildWorld(p);
            else Msg.send(p, "<white>/kp bauwelt setzen <gray>Bauwelt-Punkt an deiner Position. Brunnen: Region <white>bauwelt-brunnen");
        });
        JobCommand jobCommand = new JobCommand(this);
        command("job", jobCommand);
        PluginCommand jobCmd = getCommand("job");
        if (jobCmd != null) jobCmd.setTabCompleter(jobCommand);
        questDialogs = new de.kuby.kubysurvival.quests.QuestDialogs(this);
        warpDialogs = new de.kuby.kubysurvival.shops.WarpDialogs(this);
        QuestCommand questCommand = new QuestCommand(this);
        command("quest", questCommand);
        PluginCommand questCmd = getCommand("quest");
        if (questCmd != null) questCmd.setTabCompleter(questCommand);
        command("farmwelt", (sender, cmd, label, args) -> {
            if (!(sender instanceof Player p)) return true;
            if (args.length > 0 && args[0].equalsIgnoreCase("info")) farm.info(p);
            else if (args.length > 0 && args[0].equalsIgnoreCase("reset") && p.hasPermission("kuby.admin")) farm.reset();
            else farm.travel(p);
            return true;
        });
        SwCommand swCommand = new SwCommand(this);
        command("sw", swCommand);
        PluginCommand swCmd = getCommand("sw");
        if (swCmd != null) swCmd.setTabCompleter(swCommand);
        command("chestshop", new ChestShopCommand(this));
        SideQuestCommand sideCommand = new SideQuestCommand(this);
        command("sidequests", sideCommand);
        PluginCommand sideCmd = getCommand("sidequests");
        if (sideCmd != null) sideCmd.setTabCompleter(sideCommand);
        core.registerKpSub("event", (p, args) -> {
            if (p.hasPermission("kuby.admin")) events.admin(p, args);
            else Msg.send(p, "<red>Nur Admins.");
        });
        core.registerKpSub("figur", (p, args) -> {
            if (p.hasPermission("kuby.admin")) sideQuests.admin(p, args);
            else Msg.send(p, "<red>Nur Admins.");
        });
        core.registerStat("quests_done", id -> quests.total(id));
        core.registerStat("quest_streak", id -> (long) quests.streak(id));
        PetCommand petCommand = new PetCommand(this);
        command("pet", petCommand);
        PluginCommand petCmd = getCommand("pet");
        if (petCmd != null) petCmd.setTabCompleter(petCommand);
        FarmpassCommand farmpassCommand = new FarmpassCommand(this);
        command("farmpass", farmpassCommand);
        command("werkbank", farmpassCommand);
        command("endertruhe", farmpassCommand);
        PluginCommand fpCmd = getCommand("farmpass");
        if (fpCmd != null) fpCmd.setTabCompleter(farmpassCommand);
        LevelCommand levelCommand = new LevelCommand(this);
        command("level", levelCommand);
        PluginCommand levelCmd = getCommand("level");
        if (levelCmd != null) levelCmd.setTabCompleter(levelCommand);
        command("tokens", (sender, cmd, label, args) -> {
            // Admin: /tokens give|take|set <Spieler> <Anzahl> (auch aus der Konsole), /tokens <Spieler> zeigt den Stand
            if (args.length >= 1 && sender.hasPermission("kuby.admin")) {
                String sub = args[0].toLowerCase(java.util.Locale.ROOT);
                if (java.util.List.of("give", "take", "set").contains(sub)) {
                    if (args.length < 3) {
                        sender.sendMessage(Msg.parse("<red>/tokens " + sub + " <Spieler> <Anzahl>"));
                        return true;
                    }
                    org.bukkit.OfflinePlayer t = getServer().getOfflinePlayerIfCached(args[1]);
                    if (t == null) {
                        sender.sendMessage(Msg.parse("<red>Spieler " + Msg.escape(args[1]) + " unbekannt."));
                        return true;
                    }
                    long n;
                    try {
                        n = Long.parseLong(args[2]);
                    } catch (NumberFormatException e) {
                        n = -1;
                    }
                    if (n < 0) {
                        sender.sendMessage(Msg.parse("<red>Anzahl muss eine Zahl ab 0 sein."));
                        return true;
                    }
                    UUID tid = t.getUniqueId();
                    long before = tokens.balance(tid);
                    switch (sub) {
                        case "give" -> tokens.give(tid, n, "vom Team");
                        case "take" -> jobs.addTokens(tid, -Math.min(n, before));
                        default -> jobs.addTokens(tid, n - before);
                    }
                    jobs.save();
                    sender.sendMessage(Msg.parse("<green>" + t.getName() + ": <light_purple>" + before + " → "
                            + tokens.balance(tid) + " Tokens"));
                    return true;
                }
                org.bukkit.OfflinePlayer t = getServer().getOfflinePlayerIfCached(args[0]);
                if (t != null) {
                    sender.sendMessage(Msg.parse("<gray>" + t.getName() + ": <light_purple>" + tokens.balance(t.getUniqueId()) + " Tokens"));
                    return true;
                }
            }
            if (!(sender instanceof Player p)) return true;
            UUID id = p.getUniqueId();
            Msg.send(p, "<light_purple><b>Tokens: " + jobs.worker(id).tokens + "</b>");
            Msg.send(p, "<gray>Nächster Token in <white>" + tokens.minutesToNext(id) + " Min. <gray>Spielzeit in Survival · Serie: <white>"
                    + tokens.streak(id) + " Tage");
            Msg.send(p, "<gray>Tokens gibt es: <white>1 pro Stunde<gray>, <white>Tagesbonus<gray>, Extra für Tage in Folge, beim <white>Voten<gray>, "
                    + "für Quests sowie Job- und Level-Aufstiege. Kaufen oder tauschen kann man sie nicht.");
            Msg.send(p, "<click:run_command:'/tokenshop'><light_purple>[Token-Shop öffnen]</click>");
            return true;
        });
        command("backpack", (sender, cmd, label, args) -> {
            if (!(sender instanceof Player p)) return true;
            if (args.length > 0 && args[0].equalsIgnoreCase("item")) {
                if (backpacks.rows(p.getUniqueId()) <= 0) {
                    Msg.send(p, "<gray>Du hast noch keinen Rucksack. Freischalten im <white>/tokenshop<gray>.");
                } else {
                    core.abholbox().give(p, backpacks.item());
                    Msg.send(p, "<green>Rucksack-Item erhalten. <gray>Rechtsklick öffnet ihn.");
                }
            } else {
                backpacks.open(p);
            }
            return true;
        });
        command("tokenshop", (sender, cmd, label, args) -> {
            if (sender instanceof Player p) new de.kuby.kubysurvival.jobs.JobScreen(this).open(p, de.kuby.kubysurvival.jobs.JobScreen.Tab.SHOP);
            return true;
        });

        command("marry", marryCommand);
        // vor jedem Backup (und bei „Speichern“ im Admin-Menü) mitspeichern, ohne etwas abzubauen
        core.registerSaver(() -> {
            if (angeln != null) angeln.save();
            if (claims != null) claims.save();
            if (jobs != null) jobs.save();
            for (QuestService q : allQuests()) q.save();
            if (sideQuests != null) sideQuests.save();
            if (events != null) events.save();
            if (farm != null) farm.save();
            if (warps != null) warps.save();
            if (chestShops != null) chestShops.save();
            if (tokens != null) tokens.save();
            if (survivalStats != null) survivalStats.save();
            if (backpacks != null) backpacks.save();
            if (intro != null) intro.save();
            if (marry != null) marry.save();
            if (bank != null) bank.save();
            if (graves != null) graves.save();
        });
        command("bank", marryCommand);
        for (String name : new String[]{"marry", "bank"}) {
            PluginCommand pc = getCommand(name);
            if (pc != null) pc.setTabCompleter(marryCommand);
        }
        core.registerKpSub("heiraten", (p, args) -> {
            if (p.hasPermission("kuby.admin")) marryCommand.adminMarry(p, args);
            else Msg.send(p, "<red>Nur Admins.");
        });
        core.registerKpSub("bank", (p, args) -> {
            if (p.hasPermission("kuby.admin")) marryCommand.adminBank(p, args);
            else Msg.send(p, "<red>Nur Admins.");
        });
        graves = new GraveService(this, core);
        getServer().getPluginManager().registerEvents(graves, this);
        command("grab", new GraveCommand(core, graves));
        // Modell-Möbel aus dem Juwelenshop (moebel.yml, generiert von tools/build_furniture.py)
        try (java.io.InputStream in = getResource("moebel.yml")) {
            if (in != null) {
                int n = FurnitureCatalog.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                getLogger().info("Möbel-Katalog: " + n + " Modelle in " + FurnitureCatalog.tabs().size() + " Reitern");
            }
        } catch (java.io.IOException e) {
            getLogger().warning("moebel.yml konnte nicht gelesen werden: " + e.getMessage());
        }
        furniture = new FurnitureService(this, core);
        getServer().getPluginManager().registerEvents(furniture, this);
        FurnitureCommand furnitureCommand = new FurnitureCommand(furniture);
        for (String name : new String[]{"sit", "lay", "moebel"}) {
            command(name, furnitureCommand);
            PluginCommand pc = getCommand(name);
            if (pc != null) pc.setTabCompleter(furnitureCommand);
        }
        // Möbel im Truhen-Juwelenshop (ohne Pack): nur die Block-Möbel, Preis nach Größe, Kauf gibt das Möbel-Item
        core.jewelStore().registerCategory(de.kuby.kubyplugins.service.ModeService.SURVIVAL,
                new de.kuby.kubyplugins.service.JewelStoreService.Cat("moebel", "Möbel", Material.OAK_STAIRS, "ITEMS", true), () -> {
                    java.util.List<de.kuby.kubyplugins.service.JewelStoreService.Item> list = new java.util.ArrayList<>();
                    for (FurnitureCatalog.Def d : FurnitureCatalog.blocks()) {
                        list.add(new de.kuby.kubyplugins.service.JewelStoreService.Item(d.id(), d.name(), d.icon(), d.size().price,
                                "moebel give %player% " + d.id(), "Möbel · " + d.size().label + (d.seat() ? " · Sitzplatz" : "")));
                    }
                    return list;
                });
        // Juwelenshop in Survival (Dialog wie in der Referenz, mit Pack KubyUI)
        shop = new SurvivalShop(this);
        getServer().getPluginManager().registerEvents(shop, this);
        core.registerJewelShop(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.JewelShopHook() {
            public boolean open(Player p, String sub) {
                return shop.open(p, sub);
            }

            public boolean gift(Player p, Player target) {
                return shop.openGift(p, target);
            }
        });
        selfTests();
        testEvents();
        HeadService heads = new HeadService(this, core);
        command("heads", heads);
        PluginCommand headsCmd = getCommand("heads");
        if (headsCmd != null) headsCmd.setTabCompleter(heads);
        core.registerKpSub("heads", (p, args) -> {
            if (p.hasPermission("kuby.admin")) heads.admin(p, args);
            else Msg.send(p, "<red>Nur Admins.");
        });
        core.registerKpSub("angel", angelCommand::admin);
        core.registerStat("claimblocks", claims::available);
        // Werte für die Erfolge im Kern.
        core.registerStat("fish_caught", id -> (long) angeln.profile(id).catches);
        core.registerStat("angel_level", id -> (long) angeln.profile(id).level());
        core.registerStat("claims", id -> (long) claims.claimsOf(id).size());
        // Profil statt Statistik in Survival (/stats)
        core.profile(new de.kuby.kubysurvival.stats.ProfileScreen(this, core)::open);
        // Level, Job und Tokens für Scoreboard und Erfolge.
        core.registerStat("player_level", id -> (long) JobService.playerLevel(jobs.worker(id)));
        core.registerStat("tokens", id -> jobs.worker(id).tokens);
        core.registerStat("job_level", id -> {
            JobService.Worker w = jobs.worker(id);
            return w.job == null ? 0L : (long) jobs.jobLevel(w, w.job);
        });
        core.registerText("job", id -> {
            Job j = jobs.worker(id).job;
            return j == null ? "" : j.display;
        });
        // Ort für die Freundesliste: Spawn, Farmwelt, Nether, End, Grundstück, Wildnis.
        core.registerText("place", this::placeOf);
        // Regionen im Kern fragen hierüber, wem ein Besitzer vertraut.
        core.setTrustCheck((owner, who) -> {
            try {
                return claims.isTrusted(UUID.fromString(owner), who);
            } catch (IllegalArgumentException e) {
                return false;
            }
        });
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.FISHING_ROD, "Angeln", "Fischbuch, Rute, Köder, Händler, Bestenliste",
                p -> angelMenus.open(p)));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.IRON_PICKAXE, "Jobs", "Job wählen, Level, Tokens und Token-Shop",
                p -> new de.kuby.kubysurvival.jobs.JobScreen(this).open(p)));
        core.registerMenuAlert("Quests", p -> !questDialogs.alerts(p.getUniqueId()).isEmpty());
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.WRITABLE_BOOK, "Quests", "Tages-, Wochen- und Team-Quests, Geschichte",
                p -> { if (!questDialogs.open(p)) new QuestMenu(this).open(p); }));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.WRITABLE_BOOK, "Quests", "PvP-Aufträge, Duelle, Turniere und die SMP-Geschichte",
                p -> { if (!questDialogs.open(p)) new QuestMenu(this).open(p); }));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SKYBLOCK, new KubyPlugins.MainEntry(Material.WRITABLE_BOOK, "Quests", "Insel-Aufträge, Generatoren und die Skyblock-Geschichte",
                p -> { if (!questDialogs.open(p)) new QuestMenu(this).open(p); }));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.LEAD, "Haustiere", "Begleiter rufen, reiten, umbenennen",
                p -> new de.kuby.kubysurvival.pets.PetScreen(this).open(p)));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.LILY_PAD, "Farmpass", "Monats-Pass mit Vorteilen",
                p -> new de.kuby.kubysurvival.farmpass.FarmpassScreen(this).open(p)));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.ENDER_PEARL, "Spieler-Warps", "Läden und Bauwerke anderer besuchen",
                p -> { if (!warpDialogs.open(p)) new WarpMenu(this, false, 0).open(p); }));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.GOLDEN_AXE, "Grundstücke", "Landclaims sichern",
                p -> p.performCommand("claim")));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.POPPY, "Heiraten", "Antrag, Hochzeit und Ehe-Konto",
                marryMenus::marry));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SURVIVAL, new KubyPlugins.MainEntry(Material.GOLD_INGOT, "Bank", "Ehe-Konto und Konten mit Freunden",
                marryMenus::bank));

        getServer().getScheduler().runTaskTimer(this, () -> {
            angeln.tick();
            claims.tick();
        }, 1200L, 1200L);
        getServer().getScheduler().runTaskTimer(this, () -> {
            angeln.save();
            claims.save();
            jobs.save();
            for (QuestService q : allQuests()) q.save();
            sideQuests.save();
            events.saveIfDirty();
            farm.save();
            warps.save();
            chestShops.save();
            tokens.save();
            backpacks.save();
            farmpass.save();
            pets.save();
            marry.save();
            bank.save();
            graves.save();
            furniture.save();
        }, 6000L, 6000L);
        getServer().getScheduler().runTaskLater(this, () -> {
            for (AngelService.Zone z : angeln.zones()) angelHolo.spawn(z);
        }, 60L);
        getLogger().info("KubySurvival aktiv.");
    }

    @Override
    public void onDisable() {
        if (hud != null) hud.shutdown();
        if (angelWorld != null) angelWorld.shutdown();
        if (angeln != null) angeln.save();
        if (claims != null) claims.save();
        if (jobs != null) jobs.save();
        for (QuestService q : allQuests()) q.save();
        if (sideQuests != null) sideQuests.save();
        if (events != null) {
            events.clearCandy();
            events.save();
        }
        if (farm != null) farm.save();
        if (warps != null) warps.save();
        if (chestShops != null) chestShops.save();
        if (tokens != null) tokens.save();
        if (survivalStats != null) survivalStats.save();
        if (farmpass != null) farmpass.shutdown();
        if (pets != null) pets.shutdown();
        if (backpacks != null) backpacks.shutdown();
        if (intro != null) intro.save();
        if (marry != null) marry.save();
        if (bank != null) bank.save();
        if (graves != null) graves.save();
        if (furniture != null) furniture.shutdown();
    }

    private void command(String name, org.bukkit.command.CommandExecutor exec) {
        PluginCommand cmd = getCommand(name);
        if (cmd == null) return;
        // Survival-Währung und -Pässe (v2.05, Vorgabe des Besitzers): Tokens, Token-Shop und Farmpass gibt es nur in
        // Survival. Spieler in SMP, Skyblock oder Hub bekommen einen Hinweis; Konsole und Admin-Befehle mit Argumenten
        // (/tokens give …) bleiben überall möglich.
        if (SURVIVAL_ONLY.contains(name)) {
            org.bukkit.command.CommandExecutor inner = exec;
            exec = (sender, c, label, args) -> {
                if (sender instanceof org.bukkit.entity.Player p && !(args.length > 0 && p.hasPermission("kuby.admin"))
                        && !de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(core.modes().modeOf(p.getUniqueId()))) {
                    String what = name.startsWith("token") ? "Tokens und den Token-Shop" : "Den Farmpass";
                    Msg.send(p, "<red>" + de.kuby.kubyplugins.service.ModeService.onlyIn(what, de.kuby.kubyplugins.service.ModeService.SURVIVAL)
                            + " <gray>Mit <white>/survival</white> kommst du hin.");
                    return true;
                }
                return inner.onCommand(sender, c, label, args);
            };
        }
        cmd.setExecutor(exec);
    }

    private static final java.util.Set<String> SURVIVAL_ONLY = java.util.Set.of("tokens", "tokenshop", "farmpass");

    /** Grober Ort eines Spielers in Survival (für Freunde sichtbar), leer außerhalb von Survival. */
    private String placeOf(UUID id) {
        org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(id);
        if (p == null || !de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(core.modes().modeOf(id))) return "";
        org.bukkit.Location l = p.getLocation();
        org.bukkit.Location spawn = core.modes().spawnOf(de.kuby.kubyplugins.service.ModeService.SURVIVAL);
        int r = core.getConfig().getInt("survival-hud.spawn-radius", 80);
        if (spawn != null && spawn.getWorld() == l.getWorld() && spawn.distanceSquared(l) <= (double) r * r) return "Spawn";
        if (farm != null && farm.isFarm(l.getWorld())) return "Farmwelt";
        switch (l.getWorld().getEnvironment()) {
            case NETHER -> {
                return "Nether";
            }
            case THE_END -> {
                return "End";
            }
            default -> {
            }
        }
        ClaimService.Claim c = claims.at(l);
        if (c != null) {
            String owner = org.bukkit.Bukkit.getOfflinePlayer(c.owner()).getName();
            return c.owner().equals(id) ? "eigenes Grundstück" : owner == null ? "Grundstück" : "Grundstück von " + owner;
        }
        return "Wildnis";
    }
}
