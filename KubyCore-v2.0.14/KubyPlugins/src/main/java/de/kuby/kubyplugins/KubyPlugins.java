package de.kuby.kubyplugins;

import de.kuby.kubyplugins.service.JewelStoreService;
import de.kuby.kubyplugins.service.KeyService;
import de.kuby.kubyplugins.listener.RegionListener;
import de.kuby.kubyplugins.service.HubSettingsService;
import de.kuby.kubyplugins.service.RegionService;
import de.kuby.kubyplugins.listener.EditListener;
import de.kuby.kubyplugins.service.EditModeService;
import de.kuby.kubyplugins.service.MarkerService;
import de.kuby.kubyplugins.service.CasinoService;
import de.kuby.kubyplugins.listener.BlackjackListener;
import de.kuby.kubyplugins.service.CasinoLog;
import de.kuby.kubyplugins.service.JackpotDraw;
import de.kuby.kubyplugins.service.CasinoVip;
import de.kuby.kubyplugins.service.CasinoPlay;
import de.kuby.kubyplugins.service.CasinoMusic;
import de.kuby.kubyplugins.listener.CasinoVipListener;
import de.kuby.kubyplugins.service.PokerService;
import de.kuby.kubyplugins.command.PokerCommand;
import de.kuby.kubyplugins.service.VoteService;
import de.kuby.kubyplugins.service.AchievementService;
import de.kuby.kubyplugins.service.UiPackService;
import de.kuby.kubyplugins.command.CasinoCommand;
import de.kuby.kubyplugins.service.ModuleService;
import de.kuby.kubyplugins.listener.WorldBorderListener;
import de.kuby.kubyplugins.service.WorldService;
import de.kuby.kubyplugins.listener.XpSourceListener;
import de.kuby.kubyplugins.service.TeleportEffectService;
import de.kuby.kubyplugins.service.TpaService;
import de.kuby.kubyplugins.service.PlaytimeService;
import de.kuby.kubyplugins.command.KpCommand;
import de.kuby.kubyplugins.listener.ModeListener;
import de.kuby.kubyplugins.service.VisibilityService;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.KitService;
import de.kuby.kubyplugins.listener.TotenkisteListener;
import de.kuby.kubyplugins.service.TotenkisteService;
import de.kuby.kubyplugins.gui.QuizVoteMenu;
import de.kuby.kubyplugins.service.ItemValueService;
import de.kuby.kubyplugins.service.EconomyMarketService;
import de.kuby.kubyplugins.service.HotbarDisplay;
import de.kuby.kubyplugins.listener.GuiHoldersListener;
import de.kuby.kubyplugins.service.EnderChestService;
import de.kuby.kubyplugins.service.ShopStorageService;
import de.kuby.kubyplugins.service.ShopService;
import de.kuby.kubyplugins.service.DiscordLink;
import de.kuby.kubyplugins.service.CosmeticService;
import de.kuby.kubyplugins.service.BattlepassService;
import de.kuby.kubyplugins.command.EconomyCommand;
import de.kuby.kubyplugins.command.JewelCommand;
import de.kuby.kubyplugins.command.AdminCommand;
import de.kuby.kubyplugins.command.ExtraCommand;
import de.kuby.kubyplugins.command.HelpCommand;
import de.kuby.kubyplugins.command.CoinflipCommand;
import de.kuby.kubyplugins.listener.QuizListener;
import de.kuby.kubyplugins.service.KeyAllTimer;
import de.kuby.kubyplugins.service.QuizService;
import de.kuby.kubyplugins.command.KubyCommand;
import de.kuby.kubyplugins.command.MarketCommand;
import de.kuby.kubyplugins.command.SocialCommand;
import de.kuby.kubyplugins.command.TeamCommand;
import de.kuby.kubyplugins.gui.GuiListener;
import de.kuby.kubyplugins.listener.TradeListener;
import de.kuby.kubyplugins.service.AbholboxService;
import de.kuby.kubyplugins.service.DailyService;
import de.kuby.kubyplugins.service.EconomyService;
import de.kuby.kubyplugins.service.FriendService;
import de.kuby.kubyplugins.service.HomeService;
import de.kuby.kubyplugins.service.JewelService;
import de.kuby.kubyplugins.service.MarketService;
import de.kuby.kubyplugins.service.MessageService;
import de.kuby.kubyplugins.service.OrderService;
import de.kuby.kubyplugins.service.DailyPotService;
import de.kuby.kubyplugins.service.PromptService;
import de.kuby.kubyplugins.service.RtpQueueService;
import de.kuby.kubyplugins.service.TagService;
import de.kuby.kubyplugins.service.TradeService;
import de.kuby.kubyplugins.service.BoosterService;
import de.kuby.kubyplugins.service.WeeklyService;
import de.kuby.kubyplugins.service.SellService;
import de.kuby.kubyplugins.service.StatsService;
import de.kuby.kubyplugins.service.TeamService;
import de.kuby.kubyplugins.util.Msg;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class KubyPlugins extends JavaPlugin {

    private EconomyService economy;
    private HomeService homes;
    private DailyService daily;
    private TeamService teams;
    private MarketService market;
    private SellService sell;
    private OrderService orders;
    private AbholboxService abholbox;
    private FriendService friends;
    private MessageService messages;
    private StatsService stats;
    private JewelService jewels;
    private PromptService prompts;
    private DailyPotService dailyPot;
    private TagService tags;
    private TradeService trades;
    private RtpQueueService rtpQueue;
    private BoosterService booster;
    private WeeklyService weekly;
    private BattlepassService battlepass;
    private CosmeticService cosmetics;
    private DiscordLink discord;
    private ShopService shop;
    private ShopStorageService shopStorage;
    private EnderChestService enderchests;
    private HotbarDisplay hotbar;
    private EconomyMarketService investments;
    private de.kuby.kubyplugins.service.ShopOffers shopOffers;
    private de.kuby.kubyplugins.service.TradingService trading;
    private de.kuby.kubyplugins.cookie.CookieService cookies;
    private de.kuby.kubyplugins.cookie.CookieStation cookieStation;
    private de.kuby.kubyplugins.spawner.SpawnerService spawners;
    private static KubyPlugins instance;

    /** Der Kern (für Dialoge ohne eigene Referenz). */
    public static KubyPlugins get() { return instance; }
    public de.kuby.kubyplugins.cookie.CookieService cookies() { return cookies; }
    /** Spawner-System (SMP, 15.12.2026). */
    public de.kuby.kubyplugins.spawner.SpawnerService spawners() { return spawners; }
    private de.kuby.kubyplugins.hardcore.HardcoreService hardcore;
    /** Hardcore SMP: Leben, Sperre und Wochen-Belohnung (null, solange der Kern noch startet). */
    public de.kuby.kubyplugins.hardcore.HardcoreService hardcore() { return hardcore; }
    public de.kuby.kubyplugins.cookie.CookieStation cookieStation() { return cookieStation; }
    private ItemValueService itemValues;
    private TotenkisteService totenkisten;
    private KitService kits;
    private ModeService modes;
    private de.kuby.kubyplugins.service.CustomItemService customItems;
    private de.kuby.kubyplugins.service.ModelService models;
    private VisibilityService visibility;
    private PlaytimeService playtime;
    private TpaService tpa;
    private TeleportEffectService teleportFx;
    private WorldService worlds;
    private ModuleService modules;
    private MarkerService markers;
    private CasinoService casino;
    private de.kuby.kubyplugins.casino.BlackjackService blackjack;
    private de.kuby.kubyplugins.casino.RouletteGame roulette;
    /** Roulette in Rot (High Roller) und Violett (Elite), v2.07. */
    private de.kuby.kubyplugins.casino.RouletteGame rouletteHr;
    private de.kuby.kubyplugins.casino.RouletteGame rouletteVio;
    private de.kuby.kubyplugins.casino.SlotsService slots;
    private de.kuby.kubyplugins.casino.CrashGame crash;
    private de.kuby.kubyplugins.casino.PlinkoService plinko;
    private de.kuby.kubyplugins.casino.BilliardService billard;
    private de.kuby.kubyplugins.casino.WheelService wheel;
    private de.kuby.kubyplugins.casino.RaceService race;
    private de.kuby.kubyplugins.casino.CasinoHolos casinoHolos;
    private CasinoLog casinoLog;
    private JackpotDraw jackpotDraw;
    private CasinoVip casinoVip;
    private CasinoPlay casinoPlay;
    private CasinoMusic casinoMusic;
    private de.kuby.kubyplugins.casino.CasinoNpc casinoNpc;
    private de.kuby.kubyplugins.casino.People people;
    private de.kuby.kubyplugins.casino.CasinoBots casinoBots;
    private de.kuby.kubyplugins.casino.CasinoDecor decor;
    private de.kuby.kubyplugins.casino.TechnoBunker techno;
    private PokerService poker;
    private PokerService pokerHr;
    private PokerService pokerVio;
    /** Weitere Tische je Farbe (v2.07, Wunsch des Besitzers: „mehrere Roulette- oder Poker-Tische pro Stufe“). */
    private final java.util.List<de.kuby.kubyplugins.casino.RouletteGame> moreRoulettes = new java.util.ArrayList<>();
    private final java.util.List<PokerService> morePokers = new java.util.ArrayList<>();
    private VoteService votes;
    private AchievementService achievements;
    private UiPackService uiPack;
    private EditModeService edit;
    private RegionService regions;
    private HubSettingsService hubSettings;
    private JewelStoreService jewelStore;
    private QuizService quiz;

    @Override
    public void onEnable() {
        // vorgemerktes Backup einspielen, bevor irgendein Dienst Daten lädt (/kp backup zurueck)
        de.kuby.kubyplugins.service.BackupService.applyPending(this);
        de.kuby.kubyplugins.service.LazySave.start(this);
        rescueBrokenFiles();
        getServer().getScheduler().runTaskTimer(this, de.kuby.kubyplugins.service.LazySave::flushAll, 40L, 40L);
        saveDefaultConfig();
        if (renameTrophyCommand(getConfig()) | closeSurvivalShop(getConfig())) saveConfig();
        Msg.setPrefix(getConfig().getString("prefix", ""));

        economy = new EconomyService(this);
        economyLog = new de.kuby.kubyplugins.service.EconomyLog(this);
        alerts = new de.kuby.kubyplugins.service.AlertService(this);
        homes = new HomeService(this);
        daily = new DailyService(this);
        teams = new TeamService(this);
        market = new MarketService(this);
        sell = new SellService(this);
        tools = new de.kuby.kubyplugins.tools.SpecialTools(this);
        getServer().getPluginManager().registerEvents(tools, this);
        orders = new OrderService(this);
        abholbox = new AbholboxService(this);
        friends = new FriendService(this);
        messages = new MessageService(this);
        stats = new StatsService(this);
        prompts = new PromptService(this);
        playerSettings = new de.kuby.kubyplugins.service.PlayerSettings(this);
        infoBar = new de.kuby.kubyplugins.service.InfoBar(this);
        loadLanguage();
        notifications = new de.kuby.kubyplugins.service.NotifyService(this);
        dailyPot = new DailyPotService(this);
        tags = new TagService(this);
        trades = new TradeService(this);
        rtpQueue = new RtpQueueService(this);
        booster = new BoosterService(this);
        weekly = new WeeklyService(this);
        battlepass = new BattlepassService(this);
        cosmetics = new CosmeticService(this);
        discord = new DiscordLink(this);
        discordStatue = new de.kuby.kubyplugins.service.DiscordStatue(this);
        // Modus-NPCs in der Lobby (werden beim Anschauen größer, Klick bringt in den Modus)
        modeNpcs = new de.kuby.kubyplugins.service.ModeNpcService(this);
        shop = new ShopService(this);
        shopStorage = new ShopStorageService(this);
        enderchests = new EnderChestService(this);
        hotbar = new HotbarDisplay(this);
        investments = new EconomyMarketService(this);
        shopOffers = new de.kuby.kubyplugins.service.ShopOffers(this);
        trading = new de.kuby.kubyplugins.service.TradingService(this);
        itemValues = new ItemValueService(this);
        totenkisten = new TotenkisteService(this);
        kits = new KitService(this);
        visibility = new VisibilityService(this);
        modes = new ModeService(this);
        customItems = new de.kuby.kubyplugins.service.CustomItemService(this);
        models = new de.kuby.kubyplugins.service.ModelService(this);
        worlds = new WorldService(this);
        // eigene Welten (Skyblock, mit /kp create angelegt) nach einem Neustart wieder laden, bevor Dienste sie brauchen
        worlds.loadModeWorlds();
        modules = new ModuleService(this);
        markers = new MarkerService(this);
        casino = new CasinoService(this);
        chipShop = new de.kuby.kubyplugins.casino.ChipShop(this);
        casinoLog = new CasinoLog(this);
        jackpotDraw = new JackpotDraw(this);
        jackpotDraw.start();
        casinoVip = new CasinoVip(this);
        casinoPlay = new CasinoPlay(this);
        getServer().getScheduler().runTaskTimer(this, casinoPlay::tick, 40L, 20L);
        casinoMusic = new CasinoMusic(this);
        casinoNpc = new de.kuby.kubyplugins.casino.CasinoNpc(this);
        people = new de.kuby.kubyplugins.casino.People(this);
        casinoBots = new de.kuby.kubyplugins.casino.CasinoBots(this);
        decor = new de.kuby.kubyplugins.casino.CasinoDecor(this);
        techno = new de.kuby.kubyplugins.casino.TechnoBunker(this);
        techno.start();
        poker = new PokerService(this);
        poker.start();
        // weinroter High-Roller-Pokertisch (eigene Blinds, eigene Datei poker-rot.yml)
        pokerHr = new PokerService(this, true);
        pokerHr.start();
        // violetter Elite-Pokertisch (Blinds 25.000/50.000, Buy-in bis 1 Mio., Datei poker-violett.yml)
        pokerVio = new PokerService(this, de.kuby.kubyplugins.casino.TableTier.VIOLETT);
        pokerVio.start();
        for (de.kuby.kubyplugins.casino.TableTier t : de.kuby.kubyplugins.casino.TableTier.values()) {
            for (int i = 2; i <= 40; i++) {
                if (!hasSavedTable(PokerService.fileOf(this, t, i))) continue;
                PokerService more = new PokerService(this, t, i);
                more.start();
                morePokers.add(more);
            }
        }
        votes = new VoteService(this);
        achievements = new AchievementService(this);
        achievements.start();
        uiPack = new UiPackService(this);
        de.kuby.kubyplugins.bedrock.Bedrock.init(this);
        uiPack.start();
        // Stat-Quellen für Erfolge (Addons melden weitere an, z. B. Angeln und Claims).
        registerStat("playtime", id -> playtime().minutesOf(id));
        registerStat("votes", id -> votes.votesOf(id));
        registerStat("kills", id -> (long) stats().get(id).kills);
        registerStat("casino_plus", id -> Math.max(0L, casinoLog.netOf(id)));
        // Cookie Clicker (alle Modi, eigener Stand ohne Coins und XP)
        instance = this;
        cookies = new de.kuby.kubyplugins.cookie.CookieService(this);
        cookieStation = new de.kuby.kubyplugins.cookie.CookieStation(this, cookies);
        de.kuby.kubyplugins.cookie.CookieScreen.samples(this::registerSelfTestCanvas);
        registerMainEntry(new MainEntry(org.bukkit.Material.COOKIE, "Cookie Clicker", "Kekse backen, Gebäude, Upgrades, Glückskekse, Aufstieg",
                de.kuby.kubyplugins.cookie.CookieScreen::main));
        {
            var cc = new de.kuby.kubyplugins.cookie.CookieCommand(this);
            for (String name : new String[]{"cookie", "cookiehilfe"}) {
                var cmd = getCommand(name);
                if (cmd != null) {
                    cmd.setExecutor(cc);
                    cmd.setTabCompleter(cc);
                }
            }
        }
        de.kuby.kubyplugins.gui.TradingScreen.samples(this::registerSelfTestCanvas);
        de.kuby.kubyplugins.gui.ShopItemScreen.samples(this::registerSelfTestCanvas);
        registerMainEntry(new MainEntry(org.bukkit.Material.NETHER_STAR, "Erfolge", "Fortschritt und Belohnungen",
                p -> new de.kuby.kubyplugins.gui.ProgressScreens(this).achievements(p, 0)));
        blackjack = new de.kuby.kubyplugins.casino.BlackjackService(this);
        roulette = new de.kuby.kubyplugins.casino.RouletteGame(this);
        rouletteHr = new de.kuby.kubyplugins.casino.RouletteGame(this, de.kuby.kubyplugins.casino.TableTier.ROT);
        rouletteVio = new de.kuby.kubyplugins.casino.RouletteGame(this, de.kuby.kubyplugins.casino.TableTier.VIOLETT);
        for (de.kuby.kubyplugins.casino.TableTier t : de.kuby.kubyplugins.casino.TableTier.values()) {
            for (int i = 2; i <= 40; i++) {
                if (hasSavedTable(de.kuby.kubyplugins.casino.RouletteGame.fileOf(this, t, i))) {
                    moreRoulettes.add(new de.kuby.kubyplugins.casino.RouletteGame(this, t, i));
                }
            }
        }
        slots = new de.kuby.kubyplugins.casino.SlotsService(this);
        crash = new de.kuby.kubyplugins.casino.CrashGame(this);
        plinko = new de.kuby.kubyplugins.casino.PlinkoService(this);
        billard = new de.kuby.kubyplugins.casino.BilliardService(this);
        wheel = new de.kuby.kubyplugins.casino.WheelService(this);
        race = new de.kuby.kubyplugins.casino.RaceService(this);
        casinoHolos = new de.kuby.kubyplugins.casino.CasinoHolos(this);
        edit = new EditModeService(this);
        regions = new RegionService(this);
        hubSettings = new HubSettingsService(this);
        jewelStore = new JewelStoreService(this);
        // PvP-Schnittstelle. Bis KubySMP da ist, läuft sie über die Dienste im Kern.
        pvp = de.kuby.kubyplugins.pvp.PvpApi.NONE;
        // Prüfungen für den Moduswechsel. Die PvP-Prüfungen (Kampf, Duell, RTP) wandern mit KubySMP.
        // Handel gehört zu beiden Modi und bleibt im Kern.
        modes.registerBusyCheck(p -> trades().inTrade(p.getUniqueId()));
        modes.registerBusyCheck(p -> pvp().isDueling(p.getUniqueId()));
        modes.registerBusyCheck(p -> pvp().inCombat(p.getUniqueId()));
        modes.registerBusyCheck(p -> rtpQueue().inQueue(p.getUniqueId()));
        modes.registerBusyCheck(p -> blackjack.inGame(p.getUniqueId()));
        // offener Einsatz (Roulette, Rennen, Crash …): die Chip-Konten sind je Modus getrennt, die Auszahlung landete
        // sonst im Konto des neuen Modus
        modes.registerBusyCheck(p -> casinoPlay != null && casinoPlay.hasOpen(p.getUniqueId()));
        modes.registerBusyCheck(p -> wheel != null && wheel.spinning(p.getUniqueId()));
        modes.registerBusyCheck(p -> pokerTables().stream().anyMatch(s -> s.isSeated(p.getUniqueId())));
        modes.registerExtras(java.util.List.of(homes, battlepass, cosmetics, kits, tags, daily, investments, shopStorage));
        keys = new KeyService(this);
        crates = new de.kuby.kubyplugins.service.CrateService(this);
        crateScreens = new de.kuby.kubyplugins.gui.CrateScreens(this);
        getServer().getPluginManager().registerEvents(crates, this);
        editor = new de.kuby.kubyplugins.editor.EditorService(this);
        editorScreen = new de.kuby.kubyplugins.editor.EditorScreen(this);
        getServer().getPluginManager().registerEvents(editor, this);
        de.kuby.kubyplugins.editor.CoreEditor.register(this);
        hats = new de.kuby.kubyplugins.service.HatService(this);
        getServer().getPluginManager().registerEvents(hats, this);
        // Einstellungen: was die Schalter in /settings im Spiel tun
        displaySettings = new de.kuby.kubyplugins.service.DisplaySettings(this);
        getServer().getPluginManager().registerEvents(displaySettings, this);
        // Tabliste: Logo und Statistik oben, Banner unten, Rang-Badges und Reihenfolge nach Rang
        tabList = new de.kuby.kubyplugins.service.TabListService(this);
        getServer().getPluginManager().registerEvents(tabList, this);
        translator = new de.kuby.kubyplugins.service.TranslateService(this);
        getServer().getPluginManager().registerEvents(translator, this);
        settingsScreen = new de.kuby.kubyplugins.gui.SettingsScreen(this);
        jewelShop = new de.kuby.kubyplugins.gui.JewelShopScreen(this);
        registerSelfTestCheck("Juwelenshop Ebenen", () -> jewelShop.checkLayers(de.kuby.kubyplugins.gui.JewelShopScreen.PAGES));
        registerSelfTestCheck("Itemshop Ebenen", de.kuby.kubyplugins.gui.ShopItemScreen::checkLayers);
        registerSelfTestCheck("Juwelenshop Mengenrabatt", de.kuby.kubyplugins.service.ShopPricing::check);
        registerSelfTestCheck("Juwelenshop Premium +", de.kuby.kubyplugins.service.BattlepassService::checkPacks);
        battlepassScreen = new de.kuby.kubyplugins.gui.BattlepassScreen(this);
        xpShopScreen = new de.kuby.kubyplugins.gui.XpShopScreen(this);
        guide = new de.kuby.kubyplugins.gui.GuideScreen(this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.ChatSettingsListener(this), this);
        playtime = new PlaytimeService(this);
        getServer().getPluginManager().registerEvents(playtime, this);
        tpa = new TpaService(this);
        teleportFx = new TeleportEffectService(this);
        jewels = new JewelService(this);
        quiz = new QuizService(this);

        KubyCommand kuby = new KubyCommand(this);
        for (String name : List.of("befehle", "balance", "pay", "baltop", "shop",
                "sethome", "home", "homes", "delhome", "renamehome", "daily", "rtp", "spawn")) {
            PluginCommand cmd = getCommand(name);
            if (cmd != null) {
                cmd.setExecutor(kuby);
                cmd.setTabCompleter(kuby);
            }
        }
        setAll(new TeamCommand(this), "team", "tc");
        setAll(new MarketCommand(this), "markt");
        setAll(new EconomyCommand(this), "sell", "worth", "sellmulti", "orders", "abholbox", "abholen");
        setAll(new SocialCommand(this), "friend", "friends", "msg", "r", "inbox", "bounty", "bounties",
                "stats", "ranking");
        setAll(new JewelCommand(this), "juwelen", "juwelenshop");
        setAll(new de.kuby.kubyplugins.command.KeysCommand(this), "keys");
        setAll(new de.kuby.kubyplugins.command.CosmeticsCommand(this), "cosmetics");
        support = new de.kuby.kubyplugins.support.SupportService(this);
        supportMenus = new de.kuby.kubyplugins.support.SupportMenus(this, support);
        setAll(supportMenus, "support", "discord");
        getServer().getPluginManager().registerEvents(supportMenus, this);
        cinema = new de.kuby.kubyplugins.cinema.Cinema(this);
        // Casino-Rundgang beim ersten Betreten (Gastgeber Vincent)
        casinoTour = new de.kuby.kubyplugins.casino.CasinoTourService(this);
        casinoTour.start();
        casinoSetup = new de.kuby.kubyplugins.casino.CasinoSetup(this);
        getServer().getPluginManager().registerEvents(casinoSetup, this);
        // Einführung für neue Spieler (erster Join: Kamerafahrt und Tour, je Modus Aufgaben mit Belohnung)
        intro = new de.kuby.kubyplugins.intro.IntroService(this);
        intro.samples(this::registerSelfTestCanvas);
        de.kuby.kubyplugins.staff.KadminScreens.samples(this::registerSelfTestCanvas);
        {
            PluginCommand ic = getCommand("einfuehrung");
            if (ic != null) ic.setExecutor((sender, c, label, args) -> {
                if (sender instanceof org.bukkit.entity.Player pl) intro.command(pl, args);
                return true;
            });
        }
        registerKpSub("einfuehrung", (pl, args) -> intro.admin(pl, args));
        weapons = new de.kuby.kubyplugins.weapon.WeaponService(this);
        setAll(weapons, "schwert", "kino");
        PluginCommand skipCmd = getCommand("szene");
        if (skipCmd != null) skipCmd.setExecutor((sender, c, l, args) -> {
            if (sender instanceof org.bukkit.entity.Player pl && (cinema == null || !cinema.skip(pl))) {
                de.kuby.kubyplugins.util.Msg.send(pl, "<gray>Gerade läuft keine Szene, die man überspringen kann.");
            }
            return true;
        });
        for (String c : new String[]{"schwert", "kino"}) {
            PluginCommand pc = getCommand(c);
            if (pc != null) pc.setTabCompleter(weapons);
        }
        staff = new de.kuby.kubyplugins.staff.StaffService(this);
        staffMenus = new de.kuby.kubyplugins.staff.StaffMenus(this, staff);
        setAll(staffMenus, "teambereich", "sc");
        for (String c : new String[]{"teambereich", "sc"}) {
            PluginCommand pc = getCommand(c);
            if (pc != null) pc.setTabCompleter(staffMenus);
        }
        getServer().getPluginManager().registerEvents(staffMenus, this);
        // Admin-Modus (v2.07): ADMIN über dem Namen, Fliegen, Godmode, Bann-Streitkolben, Mute-Rute
        adminMode = new de.kuby.kubyplugins.staff.AdminMode(this);
        setAll(adminMode, "adminmodus", "mute", "unmute");
        for (String c : List.of("adminmodus", "mute", "unmute")) {
            PluginCommand pc = getCommand(c);
            if (pc != null) pc.setTabCompleter(adminMode);
        }
        getServer().getPluginManager().registerEvents(adminMode, this);
        getServer().getPluginManager().registerEvents(discord, this);
        getServer().getPluginManager().registerEvents(discordStatue, this);
        getServer().getPluginManager().registerEvents(friends, this);
        setAll(new CoinflipCommand(this), "coinflip");
        setAll(new CasinoCommand(this), "casino");
        setAll(new PokerCommand(this), "poker");
        de.kuby.kubyplugins.command.RulesCommand rules = new de.kuby.kubyplugins.command.RulesCommand(this);
        setAll(rules, "regeln", "report");
        setAll((sender, c, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player pl) changelogScreen.show(pl, 0);
            return true;
        }, "changelog");
        for (String n : List.of("regeln", "report")) {
            PluginCommand rc = getCommand(n);
            if (rc != null) rc.setTabCompleter(rules);
        }
        // /hilfe und /guide: im SMP der Guide (12 Seiten), sonst die Survival-Hilfe
        for (String name : List.of("hilfe", "guide")) {
            PluginCommand gc = getCommand(name);
            if (gc == null) continue;
            gc.setExecutor((sender, c, label, args) -> {
                if (!(sender instanceof org.bukkit.entity.Player pl)) return true;
                String key = args.length > 0 ? String.join(" ", args) : null;
                if (de.kuby.kubyplugins.service.ModeService.SMP.equals(modes.modeOf(pl.getUniqueId()))) {
                    if (!guide.open(pl, key)) {
                        List<String> names = new java.util.ArrayList<>();
                        for (var pg : guide.pages(false)) names.add(pg.name());
                        de.kuby.kubyplugins.util.Msg.send(pl, "<red>Diese Seite gibt es nicht. <gray>Seiten: " + String.join(", ", names));
                    }
                    return true;
                }
                if (!de.kuby.kubyplugins.service.SurvivalHelp.open(this, pl, key)) {
                    de.kuby.kubyplugins.util.Msg.send(pl, "<red>Diese Seite gibt es nicht. <gray>Seiten: "
                            + String.join(", ", de.kuby.kubyplugins.service.SurvivalHelp.pageIds()));
                }
                return true;
            });
            gc.setTabCompleter((sender, c, label, args) -> {
                if (args.length != 1) return List.of();
                List<String> ids = new java.util.ArrayList<>();
                if (sender instanceof org.bukkit.entity.Player pl
                        && de.kuby.kubyplugins.service.ModeService.SMP.equals(modes.modeOf(pl.getUniqueId()))) {
                    for (var pg : guide.pages(false)) ids.add(pg.id());
                } else {
                    ids.addAll(de.kuby.kubyplugins.service.SurvivalHelp.pageIds());
                }
                List<String> out = new java.util.ArrayList<>();
                for (String id : ids) if (id.startsWith(args[0].toLowerCase())) out.add(id);
                return out;
            });
        }
        setAll((sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player p) votes.showLinks(p);
            return true;
        }, "vote");
        setAll((sender, command, label, args) -> {
            if (!(sender instanceof org.bukkit.entity.Player p)) return true;
            boolean bar = command.getName().equalsIgnoreCase("bossbar");
            String sub = args.length > 0 ? args[0].toLowerCase() : "";
            if (bar && (sub.equals("on") || sub.equals("an"))) {
                playerSettings.set(p.getUniqueId(), "infobar", true);
                de.kuby.kubyplugins.util.Msg.send(p, "<green>Info-Leiste an.");
            } else if (bar && (sub.equals("off") || sub.equals("aus"))) {
                playerSettings.set(p.getUniqueId(), "infobar", false);
                de.kuby.kubyplugins.util.Msg.send(p, "<gray>Info-Leiste aus. Wieder an: <white>/bossbar on");
            } else if (bar && sub.equals("reset")) {
                playerSettings.reset(p.getUniqueId(), "bar.");
                playerSettings.set(p.getUniqueId(), "infobar", true);
                de.kuby.kubyplugins.util.Msg.send(p, "<green>Info-Leiste zurückgesetzt.");
            } else if (bar && uiPack.active(p)) {
                new de.kuby.kubyplugins.gui.InfoBarScreen(this).show(p);
            } else if (bar) {
                new de.kuby.kubyplugins.gui.PlayerSettingsMenu(this, true).open(p);
            } else {
                settingsCommand(p, sub);
            }
            return true;
        }, "settings", "bossbar");
        setAll((sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player p) new de.kuby.kubyplugins.gui.ProgressScreens(this).achievements(p, 0);
            return true;
        }, "erfolge");
        registerKpSub("vote", (p, args) -> {
            if (!p.hasPermission("kuby.admin")) return;
            if (args.length < 2) {
                Msg.send(p, "<red>Nutzung: /kp vote <Spieler> (simuliert einen Vote)");
                return;
            }
            votes.handle(args[1], "Test (" + p.getName() + ")");
        });
        setAll((sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player p) casinoMusic.openMenu(p);
            return true;
        }, "music");
        setAll((sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player p) rouletteNear(p.getLocation()).open(p);
            return true;
        }, "roulette");
        // Technobunker (v2.07): Tanzfläche mit Raumklang und Wand-Dämpfung
        setAll((sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player p) techno.command(p, args);
            return true;
        }, "techno");
        setAll(crash, "cashout");
        setAll(new AdminCommand(this), "kadmin");
        setAll(new HelpCommand(this), "befehle", "menu");
        setAll(new ExtraCommand(this), "dailypot", "trade", "tags", "rtpqueue", "meta", "booster", "xpshop", "battlepass", "skypass", "gluecksrad", "turnier", "verify", "versichern", "enderchest", "invsee", "endersee", "kristaltrade", "investments", "quizvote", "totenkiste", "kits", "hub", "tpa", "tpahere", "tpaccept", "tpadeny", "spielzeit", "playtime");
        setAll(new KpCommand(this), "kp");
        backups = new de.kuby.kubyplugins.service.BackupService(this);
        alts = new de.kuby.kubyplugins.service.AltService(this);
        getServer().getPluginManager().registerEvents(alts, this);
        registerKpSub("backup", (pl, args) -> new de.kuby.kubyplugins.command.SafetyCommands(this).backup(pl, args));
        registerKpSub("alts", (pl, args) -> new de.kuby.kubyplugins.command.SafetyCommands(this).alts(pl, args));
        // Belastungstest: Menü-Klicks simulieren und Events auslösen (nur Konsole und Admins)
        setAll(new de.kuby.kubyplugins.beta.LoadTestCommand(this), "kubytest");
        registerTestEvent("Quiz", () -> quiz().ask());
        registerTestEvent("Tagespot-Ziehung", () -> dailyPot().draw());
        registerTestEvent("Jackpot-Ziehung", () -> {
            if (jackpotDraw() != null) jackpotDraw().drawNow();
        });
        // Beta-Test: Rolle, Feedback-Formular, Bug-Meldungen
        beta = new de.kuby.kubyplugins.beta.BetaService(this);
        feedbackDialog = new de.kuby.kubyplugins.beta.FeedbackDialog(this, beta);
        getServer().getPluginManager().registerEvents(beta, this);
        // Bug-Belohnungen (v2.07): Datenbank, Bewertung, Auszahlung zum offiziellen Start
        bugBounty = new de.kuby.kubyplugins.beta.BugBounty(this);
        bugBounty.importOld(beta.bugs());
        bugScreen = new de.kuby.kubyplugins.beta.BugScreen(this, bugBounty);
        betaBoard = new de.kuby.kubyplugins.beta.BetaBoard(this);
        getServer().getPluginManager().registerEvents(bugBounty, this);
        var betaCmd = new de.kuby.kubyplugins.beta.BetaCommand(this);
        setAll(betaCmd, "feedback", "bug");
        registerKpSub("beta", betaCmd::admin);
        // LuckPerms (v2.07): Kuby-Gruppen anlegen und prüfen
        luckPerms = new de.kuby.kubyplugins.service.LuckPermsSetup(this);
        registerKpSub("luckperms", luckPerms::admin);
        registerKpSub("lp", luckPerms::admin);
        // Ranglisten-Tafeln in der Welt (23.12.2026): Spielzeit, Trophäen, Teams
        boards = new de.kuby.kubyplugins.board.BoardService(this);
        getServer().getPluginManager().registerEvents(boards, this);
        registerKpSub("tafel", boards::command);
        boardEditor = new de.kuby.kubyplugins.board.BoardEditor(this, boards);
        getServer().getPluginManager().registerEvents(boardEditor, this);
        de.kuby.kubyplugins.board.BoardEditor.samples(this::registerSelfTestCanvas);
        registerKpSub("tafeln", boards::command);
        registerSaver(beta::save);
        {
            var msc = new de.kuby.kubyplugins.command.ModeSwitchCommand(this);
            for (String name : new String[]{"modus", "smp", "survival"}) {
                PluginCommand pc = getCommand(name);
                if (pc != null) {
                    pc.setExecutor(msc);
                    pc.setTabCompleter(msc);
                }
            }
        }
        getServer().getPluginManager().registerEvents(new TradeListener(this), this);
        // Beta: Cosmetics, Möbel und Pets gesperrt (beta.gesperrt), Befehle und Fenster
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.beta.BetaLocks(this), this);
        getServer().getPluginManager().registerEvents(new QuizListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.TeamStorageListener(this), this);
        new KeyAllTimer(this).start();

        getServer().getPluginManager().registerEvents(new GuiListener(), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.ui.UiClicks(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.ui.EscKey(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.ChestSortListener(this), this);
        getServer().getPluginManager().registerEvents(new GuiHoldersListener(this), this);
        getServer().getPluginManager().registerEvents(new TotenkisteListener(this), this);
        getServer().getPluginManager().registerEvents(new ModeListener(this), this);
        getServer().getPluginManager().registerEvents(new XpSourceListener(this), this);
        // XP-Shop: 3x3- und 5x5-Werkzeuge (v2.05)
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.AreaToolListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.SpawnerItemListener(this), this);
        // Spawner-System im SMP (Lager im Spawner, Stapeln, Stufen, Menü im Generator-Stil; Luca 15.12.2026)
        spawners = new de.kuby.kubyplugins.spawner.SpawnerService(this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.spawner.SpawnerListener(this, spawners), this);
        {
            var sc = new de.kuby.kubyplugins.spawner.SpawnerCommand(this);
            var cmd = getCommand("spawner");
            if (cmd != null) {
                cmd.setExecutor(sc);
                cmd.setTabCompleter(sc);
            }
        }
        de.kuby.kubyplugins.spawner.SpawnerScreen.samples(this::registerSelfTestCanvas);
        registerSelfTestCheck("Spawner-Werte", () -> de.kuby.kubyplugins.spawner.SpawnerCheck.check(spawners));
        registerMainEntry(ModeService.SMP, new MainEntry(org.bukkit.Material.SPAWNER, "Spawner", "Drops und Erfahrung im Spawner, stapeln, Stufen",
                de.kuby.kubyplugins.spawner.SpawnerScreen::overview));
        // Hardcore SMP (24.12.2026): eigener Modus mit Leben je Woche, Sperre nach dem Tod und Wochen-Belohnung
        hardcore = new de.kuby.kubyplugins.hardcore.HardcoreService(this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.hardcore.HardcoreListener(this, hardcore), this);
        {
            var hc = new de.kuby.kubyplugins.hardcore.HardcoreCommand(this, hardcore);
            var cmd = getCommand("hardcore");
            if (cmd != null) {
                cmd.setExecutor(hc);
                cmd.setTabCompleter(hc);
            }
            registerKpSub("hardcore", hc::admin);
        }
        modes.onEnter(ModeService.HARDCORE, hardcore::onEnter);
        de.kuby.kubyplugins.hardcore.HardcoreScreen.samples(this::registerSelfTestCanvas);
        registerSelfTestCheck("Hardcore SMP", () -> de.kuby.kubyplugins.hardcore.HardcoreCheck.check(hardcore));
        registerMainEntry(ModeService.HARDCORE, new MainEntry(org.bukkit.Material.NETHERITE_SWORD, "Hardcore", "Leben, Sperre, Streak und Regeln",
                pl -> de.kuby.kubyplugins.hardcore.HardcoreScreen.open(this, pl)));
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.BattlepassListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.LanguageListener(this), this);
        battlepass.start();
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.ModelListener(this), this);
        getServer().getPluginManager().registerEvents(new WorldBorderListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.ModeCommandListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.PvpModeListener(this), this);
        getServer().getPluginManager().registerEvents(new EditListener(this), this);
        getServer().getPluginManager().registerEvents(new RegionListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.listener.SpawnWorldListener(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.casino.CasinoBetaGate(this), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubyplugins.casino.SmpCasinoGuard(this), this);
        getServer().getPluginManager().registerEvents(new BlackjackListener(this), this);
        getServer().getPluginManager().registerEvents(casinoNpc, this);
        getServer().getPluginManager().registerEvents(people, this);
        getServer().getPluginManager().registerEvents(decor, this);
        // Reste alter Tisch-Anzeigen (Dealer halb im Boden nach einem Neustart) vor dem Neuaufbau entfernen
        de.kuby.kubyplugins.casino.StaleCleanup stale = new de.kuby.kubyplugins.casino.StaleCleanup(this);
        getServer().getPluginManager().registerEvents(stale, this);
        stale.sweep();
        people.start();
        getServer().getPluginManager().registerEvents(casinoBots, this);
        casinoBots.start();
        getServer().getPluginManager().registerEvents(roulette, this);
        getServer().getPluginManager().registerEvents(rouletteHr, this);
        getServer().getPluginManager().registerEvents(rouletteVio, this);
        for (de.kuby.kubyplugins.casino.RouletteGame g : moreRoulettes) getServer().getPluginManager().registerEvents(g, this);
        getServer().getPluginManager().registerEvents(blackjack, this);
        getServer().getPluginManager().registerEvents(slots, this);
        getServer().getPluginManager().registerEvents(crash, this);
        getServer().getPluginManager().registerEvents(plinko, this);
        getServer().getPluginManager().registerEvents(billard, this);
        getServer().getPluginManager().registerEvents(wheel, this);
        getServer().getPluginManager().registerEvents(race, this);
        getServer().getPluginManager().registerEvents(casinoHolos, this);
        getServer().getPluginManager().registerEvents(new CasinoVipListener(this), this);
        getServer().getPluginManager().registerEvents(votes, this);
        getServer().getPluginManager().registerEvents(uiPack, this);
        getServer().getScheduler().runTaskLater(this, () -> {
            modes.healWorlds();
            markers.respawnAll();
            casino.respawn();
            blackjack.respawn();
            roulette.respawn();
            rouletteHr.respawn();
            rouletteVio.respawn();
            for (de.kuby.kubyplugins.casino.RouletteGame g : moreRoulettes) g.respawn();
            slots.respawn();
            crash.respawn();
            plinko.respawn();
            billard.respawn();
            wheel.respawn();
            race.respawn();
            casinoHolos.respawnAll();
            decor.respawn();
            poker.respawn();
            pokerHr.respawn();
            pokerVio.respawn();
            for (PokerService s : morePokers) s.respawn();
            votes.hook();
            hubSettings.applyAll();
        }, 40L);

        // Autosave alle 5 Minuten, synchron, damit die Maps nicht parallel verändert werden
        getServer().getScheduler().runTaskTimer(this, this::saveAll, 6000L, 6000L);
    }

    /**
     * Englische Vorlagen laden (12.7): lang/en.tsv aus dem Plugin, danach plugins/KubyPlugins/lang/en.tsv
     * (eigene Ergänzungen und Korrekturen, gleiche Form: deutsch TAB englisch).
     */
    public void loadLanguage() {
        de.kuby.kubyplugins.util.I18n.resolver(id -> playerSettings != null && playerSettings.english(id));
        de.kuby.kubyplugins.util.I18n.names(n -> org.bukkit.Bukkit.getPlayerExact(n) != null
                || org.bukkit.Bukkit.getOfflinePlayerIfCached(n) != null);
        java.util.List<java.io.InputStream> in = new java.util.ArrayList<>();
        in.add(getResource("lang/en.tsv"));
        java.io.File own = new java.io.File(getDataFolder(), "lang/en.tsv");
        try {
            if (own.isFile()) in.add(new java.io.FileInputStream(own));
        } catch (java.io.FileNotFoundException ignored) {
            // nicht da
        }
        int n = de.kuby.kubyplugins.util.I18n.load(in, getLogger());
        getLogger().info("Sprache: " + n + " englische Vorlagen geladen");
    }

    /** Kein Server-Shop in Survival (Luca 24.12.2026): fehlt der Eintrag in einer alten config.yml, dort nachtragen. */
    static boolean closeSurvivalShop(org.bukkit.configuration.file.FileConfiguration c) {
        if (!c.isSet("modus-befehle") || c.isSet("modus-befehle.shop")) return false;
        c.set("modus-befehle.shop", List.of("hub", "smp", "skyblock"));
        return true;
    }

    /** /trophaeen heißt seit 23.12.2026 /rank (Luca): Modus-Sperre und Guide-Texte in alten config.yml mitziehen. */
    static boolean renameTrophyCommand(org.bukkit.configuration.file.FileConfiguration c) {
        boolean changed = false;
        if (c.isSet("modus-befehle.trophaeen")) {
            if (!c.isSet("modus-befehle.rank")) c.set("modus-befehle.rank", c.getStringList("modus-befehle.trophaeen"));
            c.set("modus-befehle.trophaeen", null);
            changed = true;
        }
        var guide = c.getConfigurationSection("guide");
        if (guide != null) for (String key : guide.getKeys(true)) {
            if (!guide.isList(key)) continue;
            List<String> old = guide.getStringList(key);
            if (old.stream().noneMatch(s -> s.contains("/trophaeen"))) continue;
            guide.set(key, old.stream().map(s -> s.replace("/trophaeen - Liga und Trophäen", "/rank - dein Rang und Belohnungen")
                    .replace("/trophaeen - league and trophies", "/rank - your rank and rewards").replace("/trophaeen", "/rank")).toList());
            changed = true;
        }
        return changed;
    }

    private void setAll(CommandExecutor executor, String... names) {
        for (String name : names) {
            PluginCommand cmd = getCommand(name);
            if (cmd != null) cmd.setExecutor(executor);
        }
    }

    @Override
    public void onDisable() {
        // welche Flächen-Grafiken in welcher Verschiebung gezeichnet wurden (Grundlage für tools/font_usage.py)
        try {
            de.kuby.kubyplugins.ui.FontUsage.dump(new java.io.File(getDataFolder(), "font-usage-seen.txt"));
        } catch (java.io.IOException | RuntimeException e) {
            getLogger().fine("font-usage-seen.txt: " + e);
        }
        off(this::returnOpenItems);
        off(() -> { if (adminMode != null) adminMode.shutdown(); });
        off(() -> { if (boards != null) boards.shutdown(); });
        off(() -> { if (betaBoard != null) betaBoard.shutdown(); });
        off(() -> { if (bugBounty != null) bugBounty.shutdown(); });
        off(() -> { if (modeNpcs != null) modeNpcs.shutdown(); });
        off(() -> { if (discordStatue != null) discordStatue.shutdown(); });
        off(() -> { if (cinema != null) cinema.shutdown(); });
        off(() -> { if (displaySettings != null) displaySettings.shutdown(); });
        off(() -> { if (casinoBots != null) casinoBots.shutdown(); });
        off(() -> blackjack.shutdown());
        off(() -> roulette.shutdown());
        off(() -> { if (casinoMusic != null) casinoMusic.shutdown(); });
        off(() -> rouletteHr.shutdown());
        off(() -> rouletteVio.shutdown());
        for (de.kuby.kubyplugins.casino.RouletteGame g : moreRoulettes) off(() -> g.shutdown());
        off(() -> slots.shutdown());
        off(() -> crash.shutdown());
        off(() -> plinko.shutdown());
        off(() -> { if (billard != null) billard.shutdown(); });
        off(() -> wheel.shutdown());
        off(() -> race.shutdown());
        off(() -> casinoHolos.shutdown());
        off(() -> { if (cookieStation != null) cookieStation.despawn(); });
        off(() -> { if (cookies != null) cookies.save(); });
        off(() -> { if (spawners != null) spawners.shutdown(); });
        off(() -> { if (intro != null) intro.save(); });
        off(() -> poker.shutdown());
        off(() -> pokerHr.shutdown());
        off(() -> pokerVio.shutdown());
        for (PokerService s : morePokers) off(() -> s.shutdown());
        off(() -> { if (casinoPlay != null) casinoPlay.shutdown(); });
        off(() -> { if (hats != null) hats.removeAll(); });
        off(() -> { if (crates != null) crates.removeLabels(); });
        off(this::saveData);
        off(() -> { if (economyLog != null) economyLog.shutdown(); });
        // zuletzt: alle Juwelen-Änderungen (auch Rückzahlungen beim Abschalten der Tische) auf die Platte
        off(() -> { if (jewels != null) jewels.shutdown(); });
    }

    /**
     * Items, die gerade in einem Plugin-Fenster liegen (Verkaufen, Markt-Angebot, Handel), vor dem Speichern zurück
     * zum Spieler: beim Server-Stopp kommt kein Schließen-Ereignis mehr an, sie wären sonst weg.
     */
    private void returnOpenItems() {
        if (trades != null) trades.shutdown();
        for (org.bukkit.entity.Player p : getServer().getOnlinePlayers()) {
            org.bukkit.inventory.Inventory top = p.getOpenInventory().getTopInventory();
            if (top.getHolder() instanceof de.kuby.kubyplugins.gui.SellMenu.Holder) {
                de.kuby.kubyplugins.gui.SellMenu.returnItems(this, p, top);
            } else if (top.getHolder() instanceof de.kuby.kubyplugins.gui.MarketListMenu.Holder) {
                de.kuby.kubyplugins.gui.MarketListMenu.returnItems(this, p, top);
            }
        }
        de.kuby.kubyplugins.gui.MarketListMenu.giveBackAll(this);
    }

    /**
     * Kaputte Datendatei retten, bevor ein Dienst sie lädt: Bukkit liest eine fehlerhafte YAML-Datei still als leer, und
     * das nächste Speichern überschriebe sie mit leeren Daten. Die Kopie „<name>.kaputt-<Zeit>“ bleibt liegen.
     */
    private void rescueBrokenFiles() {
        java.io.File[] files = getDataFolder().listFiles((d, n) -> n.endsWith(".yml") && !n.equals("config.yml"));
        if (files == null) return;
        for (java.io.File f : files) {
            if (f.length() == 0) continue;
            try {
                new org.bukkit.configuration.file.YamlConfiguration().load(f);
            } catch (org.bukkit.configuration.InvalidConfigurationException e) {
                java.io.File copy = new java.io.File(f.getParentFile(), f.getName() + ".kaputt-" + System.currentTimeMillis());
                try {
                    java.nio.file.Files.copy(f.toPath(), copy.toPath());
                    getLogger().severe("Datei " + f.getName() + " ist beschädigt und würde als leer geladen. Kopie gesichert: "
                            + copy.getName() + " (" + e.getMessage().lines().findFirst().orElse("") + ")");
                } catch (java.io.IOException io) {
                    getLogger().severe("Datei " + f.getName() + " ist beschädigt, die Kopie ist fehlgeschlagen: " + io);
                }
            } catch (java.io.IOException | RuntimeException e) {
                getLogger().warning("Datei " + f.getName() + " konnte nicht geprüft werden: " + e);
            }
        }
    }

    /** Ein Schritt beim Abschalten: ein Fehler darin darf die übrigen Schritte (vor allem das Speichern) nicht überspringen. */
    private void off(Runnable step) {
        try {
            step.run();
        } catch (Throwable t) {
            getLogger().log(java.util.logging.Level.SEVERE, "Fehler beim Abschalten, die übrigen Schritte laufen weiter", t);
        }
    }

    /** Alles speichern (Admin-Knopf „Speichern“). */
    public void saveAll() {
        saveData();
    }

    private final java.util.List<Runnable> savers = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Addons melden hier ihr Speichern an (läuft vor jedem Backup und bei „Speichern“). */
    public void registerSaver(Runnable r) {
        savers.add(r);
    }

    /** Alle Daten speichern, ohne etwas abzubauen (früher entfernte saveAll auch Hüte und Kisten-Schilder). */
    public void saveData() {
        for (Runnable r : savers) {
            try {
                r.run();
            } catch (RuntimeException ex) {
                getLogger().warning("Speichern (Addon): " + ex);
            }
        }
        if (alts != null) alts.save();
        saveCoreData();
    }

    private void saveCoreData() {
        economy.save();
        homes.save();
        daily.save();
        teams.save();
        market.save();
        sell.save();
        orders.save();
        abholbox.save();
        friends.save();
        stats.save();
        jewels.save();
        dailyPot.save();
        investments.saveNow();
        if (trading != null) trading.save();
        totenkisten.saveNow();
        modes.captureOnline();
        modes.save();
        playtime.save();
        regions.save();
        casino.save();
        casinoLog.save();
        jackpotDraw.save();
        casinoVip.save();
        if (casinoPlay != null) casinoPlay.save();
        votes.save();
        achievements.save();
        homes.save();
        shop.save();
        shopStorage.save();
        tags.save();
        weekly.save();
        battlepass.save();
        cosmetics.save();
        if (staff != null) staff.save();
        // gesammelte Schreibvorgänge (LazySave) jetzt auf die Platte: nach jedem Speichern ist alles geschrieben
        de.kuby.kubyplugins.service.LazySave.flushAll();
    }

    private de.kuby.kubyplugins.service.EconomyLog economyLog;
    private de.kuby.kubyplugins.service.AlertService alerts;
    /** Wirtschafts-Protokoll (Gutschriften, Abbuchungen, Überweisungen). */
    public de.kuby.kubyplugins.service.EconomyLog economyLog() { return economyLog; }
    /** Team-Warnungen bei Auffälligkeiten. */
    public de.kuby.kubyplugins.service.AlertService alerts() { return alerts; }
    private de.kuby.kubyplugins.service.BackupService backups;
    private de.kuby.kubyplugins.service.AltService alts;
    private de.kuby.kubyplugins.beta.BetaService beta;
    private de.kuby.kubyplugins.beta.FeedbackDialog feedbackDialog;

    public de.kuby.kubyplugins.beta.BetaService beta() { return beta; }

    private de.kuby.kubyplugins.beta.BugBounty bugBounty;
    private de.kuby.kubyplugins.beta.BugScreen bugScreen;

    public de.kuby.kubyplugins.beta.BugBounty bugBounty() { return bugBounty; }
    private de.kuby.kubyplugins.board.BoardService boards;
    private de.kuby.kubyplugins.board.BoardEditor boardEditor;
    public de.kuby.kubyplugins.board.BoardEditor boardEditor() { return boardEditor; }
    private de.kuby.kubyplugins.beta.BetaBoard betaBoard;
    public de.kuby.kubyplugins.beta.BetaBoard betaBoard() { return betaBoard; }

    private de.kuby.kubyplugins.service.LuckPermsSetup luckPerms;

    public de.kuby.kubyplugins.service.LuckPermsSetup luckPerms() { return luckPerms; }

    public de.kuby.kubyplugins.beta.BugScreen bugScreen() { return bugScreen; }

    public de.kuby.kubyplugins.beta.FeedbackDialog feedbackDialog() { return feedbackDialog; }
    public de.kuby.kubyplugins.service.BackupService backups() { return backups; }
    /** Zweitkonto-Erkennung (gleiche IP). */
    public de.kuby.kubyplugins.service.AltService alts() { return alts; }
    public EconomyService economy() { return economy; }
    public HomeService homes() { return homes; }
    public DailyService daily() { return daily; }
    public TeamService teams() { return teams; }
    public MarketService market() { return market; }
    public SellService sell() { return sell; }
    private de.kuby.kubyplugins.tools.SpecialTools tools;
    /** OP-Werkzeuge aus Daily Shop und Wochenend-Angebot (Bohrer, Sell-Äxte, Baumfäller …). */
    public de.kuby.kubyplugins.tools.SpecialTools tools() { return tools; }
    public OrderService orders() { return orders; }
    public AbholboxService abholbox() { return abholbox; }
    public FriendService friends() { return friends; }
    public MessageService messages() { return messages; }
    public StatsService stats() { return stats; }
    private de.kuby.kubyplugins.pvp.PvpApi pvp;
    public de.kuby.kubyplugins.pvp.PvpApi pvp() { return pvp; }
    /** Von KubySMP aufgerufen, sobald es die PvP-Schnittstelle übernimmt. */
    public void setPvp(de.kuby.kubyplugins.pvp.PvpApi api) { pvp = api; }
    public JewelService jewels() { return jewels; }
    public PromptService prompts() { return prompts; }
    private de.kuby.kubyplugins.service.PlayerSettings playerSettings;
    public de.kuby.kubyplugins.service.PlayerSettings playerSettings() { return playerSettings; }
    private de.kuby.kubyplugins.service.InfoBar infoBar;
    public de.kuby.kubyplugins.service.InfoBar infoBar() { return infoBar; }
    /** Eigenes Profil statt /stats (Survival-Addon): gibt true zurück, wenn es das Profil gezeigt hat. */
    private volatile java.util.function.BiPredicate<org.bukkit.entity.Player, org.bukkit.OfflinePlayer> profile;
    public void profile(java.util.function.BiPredicate<org.bukkit.entity.Player, org.bukkit.OfflinePlayer> opener) { profile = opener; }
    public java.util.function.BiPredicate<org.bukkit.entity.Player, org.bukkit.OfflinePlayer> profile() { return profile; }
    private de.kuby.kubyplugins.service.NotifyService notifications;
    private de.kuby.kubyplugins.service.DisplaySettings displaySettings;
    private de.kuby.kubyplugins.service.TranslateService translator;
    private de.kuby.kubyplugins.gui.SettingsScreen settingsScreen;
    /** Mitteilungen nur an Spieler, die sie in /settings eingeschaltet haben. */
    public de.kuby.kubyplugins.service.NotifyService notifications() { return notifications; }
    public de.kuby.kubyplugins.service.DisplaySettings displaySettings() { return displaySettings; }
    public de.kuby.kubyplugins.service.TranslateService translator() { return translator; }
    public de.kuby.kubyplugins.gui.SettingsScreen settingsScreen() { return settingsScreen; }
    private de.kuby.kubyplugins.gui.JewelShopScreen jewelShop;
    /** Juwelenshop-Dialog im SMP. */
    public de.kuby.kubyplugins.gui.JewelShopScreen jewelShop() { return jewelShop; }

    private de.kuby.kubyplugins.gui.BattlepassScreen battlepassScreen;
    private de.kuby.kubyplugins.gui.XpShopScreen xpShopScreen;
    private de.kuby.kubyplugins.casino.ChipShop chipShop;

    /** Chip-Shop im Casino (v2.07); Freischaltungen daraus gelten in allen Modi. */
    public de.kuby.kubyplugins.casino.ChipShop chipShop() { return chipShop; }

    public de.kuby.kubyplugins.gui.XpShopScreen xpShopScreen() { return xpShopScreen; }

    public de.kuby.kubyplugins.gui.BattlepassScreen battlepassScreen() { return battlepassScreen; }

    private de.kuby.kubyplugins.gui.GuideScreen guide;

    public de.kuby.kubyplugins.gui.GuideScreen guide() { return guide; }
    public HotbarDisplay hotbar() { return hotbar; }
    public DailyPotService dailyPot() { return dailyPot; }
    public TagService tags() { return tags; }
    public TradeService trades() { return trades; }
    public RtpQueueService rtpQueue() { return rtpQueue; }
    public BoosterService booster() { return booster; }
    public WeeklyService weekly() { return weekly; }
    public BattlepassService battlepass() { return battlepass; }
    public CosmeticService cosmetics() { return cosmetics; }
    public DiscordLink discord() { return discord; }

    private de.kuby.kubyplugins.service.DiscordStatue discordStatue;
    private de.kuby.kubyplugins.service.ModeNpcService modeNpcs;
    public de.kuby.kubyplugins.service.ModeNpcService modeNpcs() { return modeNpcs; }

    public de.kuby.kubyplugins.service.DiscordStatue discordStatue() { return discordStatue; }
    public ShopService shop() { return shop; }
    public ShopStorageService shopStorage() { return shopStorage; }
    public EnderChestService enderchests() { return enderchests; }
    public EconomyMarketService investments() { return investments; }
    /** Zeitlich begrenzte Shop-Angebote (Feiertage, Q4, viele Spieler …), config angebote. */
    public de.kuby.kubyplugins.service.ShopOffers shopOffers() { return shopOffers; }
    public de.kuby.kubyplugins.service.TradingService trading() { return trading; }
    public ItemValueService itemValues() { return itemValues; }
    public TotenkisteService totenkisten() { return totenkisten; }
    public KitService kits() { return kits; }
    public ModeService modes() { return modes; }
    public de.kuby.kubyplugins.service.CustomItemService customItems() { return customItems; }
    public de.kuby.kubyplugins.service.ModelService models() { return models; }
    private de.kuby.kubyplugins.editor.EditorService editor;
    private de.kuby.kubyplugins.editor.EditorScreen editorScreen;
    /** Admin-Editor (/kp editor): Addons tragen mit registerCategory/registerPlacer ihre Kategorien ein. */
    public de.kuby.kubyplugins.editor.EditorService editor() { return editor; }
    public de.kuby.kubyplugins.editor.EditorScreen editorScreen() { return editorScreen; }

    /** Werte für das Scoreboard, die ein Addon bereitstellt (z. B. Claimblöcke). */
    private final java.util.Map<String, java.util.function.Function<java.util.UUID, Long>> statProviders = new java.util.HashMap<>();
    public void registerStat(String key, java.util.function.Function<java.util.UUID, Long> fn) { statProviders.put(key, fn); }

    /** Vorteile, die Addons vergeben (z. B. "farmpass"). Der Kern fragt sie bei Steuern, Homes usw. ab. */
    private final java.util.Map<String, java.util.function.Predicate<java.util.UUID>> perks = new java.util.concurrent.ConcurrentHashMap<>();

    public void registerPerk(String key, java.util.function.Predicate<java.util.UUID> check) { perks.put(key, check); }

    public boolean hasPerk(String key, java.util.UUID id) {
        java.util.function.Predicate<java.util.UUID> c = perks.get(key);
        return c != null && c.test(id);
    }

    /** Farmpass-Vorteil in diesem Modus: der Pass gilt nur in Survival (Luca 22.12.2026). */
    public boolean farmpass(java.util.UUID id, String mode) {
        return de.kuby.kubyplugins.service.ModeService.SURVIVAL.equals(mode) && hasPerk("farmpass", id);
    }

    /** Zeichen vor dem Namen in Chat und Tab (MiniMessage), z. B. das grüne Blatt des Farmpasses. */
    private final java.util.List<java.util.function.Function<java.util.UUID, String>> namePrefixes = new java.util.concurrent.CopyOnWriteArrayList<>();

    public void registerNamePrefix(java.util.function.Function<java.util.UUID, String> fn) { namePrefixes.add(fn); }

    public String namePrefix(java.util.UUID id) {
        StringBuilder sb = new StringBuilder();
        for (java.util.function.Function<java.util.UUID, String> f : namePrefixes) {
            String s = f.apply(id);
            if (s != null && !s.isEmpty()) sb.append(s);
        }
        return sb.toString();
    }

    /** Zeichen hinter dem Namen in Chat und Tab (MiniMessage): der Haken für einen verlinkten Discord-Account. */
    public String nameSuffix(java.util.UUID id) {
        return homes().verified(id) ? " <#5865F2>✔</#5865F2>" : "";
    }

    /** Tab-Namen aktualisieren: über die Tabliste (Badge, Rangfarbe, Team, Symbole, Haken), sonst wie früher. */
    public void refreshTabName(org.bukkit.entity.Player p) {
        if (tabList != null && getConfig().getBoolean("tabliste.aktiv", true)) {
            tabList.refresh(p);
            return;
        }
        String prefix = namePrefix(p.getUniqueId());
        String suffix = nameSuffix(p.getUniqueId());
        p.playerListName(prefix.isEmpty() && suffix.isEmpty() ? null : de.kuby.kubyplugins.util.Msg.parse(prefix)
                .append(net.kyori.adventure.text.Component.text(p.getName())).append(de.kuby.kubyplugins.util.Msg.parse(suffix)));
    }

    /** /settings [reiter|schalter]: öffnet den Reiter oder schaltet einen Schalter um (für die Chat-Ansicht ohne Pack). */
    private void settingsCommand(org.bukkit.entity.Player p, String sub) {
        de.kuby.kubyplugins.service.PlayerSettings.Tab tab = switch (sub) {
            case "anfragen", "requests" -> de.kuby.kubyplugins.service.PlayerSettings.Tab.REQUESTS;
            case "mitteilungen", "notify", "alerts" -> de.kuby.kubyplugins.service.PlayerSettings.Tab.NOTIFY;
            case "anzeige", "display" -> de.kuby.kubyplugins.service.PlayerSettings.Tab.DISPLAY;
            case "sonstiges", "other" -> de.kuby.kubyplugins.service.PlayerSettings.Tab.OTHER;
            case "sprache", "language" -> null;
            default -> de.kuby.kubyplugins.service.PlayerSettings.Tab.CHAT;
        };
        if (sub.equals("sprache") || sub.equals("language")) {
            settingsScreen.openLanguage(p, de.kuby.kubyplugins.service.PlayerSettings.Tab.CHAT);
            return;
        }
        de.kuby.kubyplugins.service.PlayerSettings.Option o = de.kuby.kubyplugins.service.PlayerSettings.OPTIONS.get(sub);
        if (o != null && o.shownIn(modes.modeOf(p.getUniqueId()))) {
            if (o.multi()) playerSettings.cycle(p.getUniqueId(), o.key());
            else playerSettings.toggle(p.getUniqueId(), o.key());
            de.kuby.kubyplugins.util.Sfx.play(this, p, de.kuby.kubyplugins.util.Sfx.Kind.CLICK);
            tab = o.tab();
        }
        settingsScreen.open(p, tab);
    }

    /** Texte von Addons für Anzeigen (z. B. der aktuelle Job). Leer, wenn kein Addon den Wert liefert. */
    private final java.util.Map<String, java.util.function.Function<java.util.UUID, String>> textProviders = new java.util.HashMap<>();
    public void registerText(String key, java.util.function.Function<java.util.UUID, String> fn) { textProviders.put(key, fn); }

    /** Gutschriften von Addons, z. B. "tokens" aus Survival (für Spielzeit, Kisten). */
    private final java.util.Map<String, java.util.function.BiConsumer<java.util.UUID, Long>> givers = new java.util.HashMap<>();
    public void registerGiver(String kind, java.util.function.BiConsumer<java.util.UUID, Long> fn) { givers.put(kind, fn); }
    /** Schreibt gut, wenn ein Addon die Art kennt. False, wenn niemand sie liefert. */
    public boolean give(String kind, java.util.UUID id, long amount) {
        java.util.function.BiConsumer<java.util.UUID, Long> fn = givers.get(kind);
        if (fn == null) return false;
        fn.accept(id, amount);
        return true;
    }
    public String textValue(String key, java.util.UUID id) {
        java.util.function.Function<java.util.UUID, String> fn = textProviders.get(key);
        if (fn == null) return "";
        try {
            String v = fn.apply(id);
            return v == null ? "" : v;
        } catch (RuntimeException e) {
            return "";
        }
    }
    public boolean hasStat(String key) { return statProviders.containsKey(key); }
    public long statValue(String key, java.util.UUID id) {
        java.util.function.Function<java.util.UUID, Long> f = statProviders.get(key);
        return f == null ? 0L : f.apply(id);
    }

    /** Vertrauensprüfung für Claims (Owner, Spieler). Standard: niemand ist vertraut. */
    private java.util.function.BiPredicate<String, java.util.UUID> trustCheck = (owner, who) -> false;
    public void setTrustCheck(java.util.function.BiPredicate<String, java.util.UUID> check) { trustCheck = check; }
    public boolean isTrusted(String owner, java.util.UUID who) { return trustCheck.test(owner, who); }

    /**
     * Juwelenshop eines Modus aus einem Addon (Survival: Dialog mit Möbeln, Pets, Tokens). open(Spieler, Unterseite)
     * und gift(Spieler, Empfänger) geben false zurück, wenn das Addon nicht übernimmt (z. B. ohne Pack); dann der
     * Truhen-Shop des Kerns.
     */
    public interface JewelShopHook {
        boolean open(org.bukkit.entity.Player p, String sub);

        boolean gift(org.bukkit.entity.Player p, org.bukkit.entity.Player target);
    }

    private final java.util.Map<String, JewelShopHook> jewelShopHooks = new java.util.concurrent.ConcurrentHashMap<>();

    public void registerJewelShop(String mode, JewelShopHook hook) { jewelShopHooks.put(mode, hook); }

    public JewelShopHook jewelShopHook(String mode) { return mode == null ? null : jewelShopHooks.get(mode); }

    /** Selbsttest (/kp selftest) aus Addons: Grafik-Menüs zum Bauen und Prüfungen (Fehlertext oder null). */
    private final java.util.Map<String, java.util.function.Supplier<de.kuby.kubyplugins.ui.Canvas>> selfTestCanvases =
            new java.util.LinkedHashMap<>();
    private final java.util.Map<String, java.util.function.Supplier<String>> selfTestChecks = new java.util.LinkedHashMap<>();

    public void registerSelfTestCanvas(String name, java.util.function.Supplier<de.kuby.kubyplugins.ui.Canvas> c) { selfTestCanvases.put(name, c); }

    public void registerSelfTestCheck(String name, java.util.function.Supplier<String> check) { selfTestChecks.put(name, check); }

    /** Events, die der Belastungstest auslöst (/kubytest events): Name -> Auslöser. Addons tragen ihre ein. */
    private final java.util.Map<String, Runnable> testEvents = new java.util.LinkedHashMap<>();

    public void registerTestEvent(String name, Runnable trigger) { testEvents.put(name, trigger); }

    public java.util.Map<String, Runnable> testEvents() { return testEvents; }

    public java.util.Map<String, java.util.function.Supplier<de.kuby.kubyplugins.ui.Canvas>> selfTestCanvases() { return selfTestCanvases; }

    public java.util.Map<String, java.util.function.Supplier<String>> selfTestChecks() { return selfTestChecks; }

    /** Unterbefehle für /kp, die ein Addon bereitstellt. */
    private final java.util.Map<String, java.util.function.BiConsumer<org.bukkit.entity.Player, String[]>> kpSubs = new java.util.HashMap<>();
    public void registerKpSub(String name, java.util.function.BiConsumer<org.bukkit.entity.Player, String[]> handler) { kpSubs.put(name, handler); }
    public java.util.function.BiConsumer<org.bukkit.entity.Player, String[]> kpSub(String name) { return kpSubs.get(name); }

    /** Eintrag im Hauptmenü, den ein Addon hinzufügt; mode: nur in diesem Modus zu sehen (null = in allen). */
    public record MainEntry(org.bukkit.Material icon, String name, String desc,
                            java.util.function.Consumer<org.bukkit.entity.Player> action, String mode) {
        public MainEntry(org.bukkit.Material icon, String name, String desc, java.util.function.Consumer<org.bukkit.entity.Player> action) {
            this(icon, name, desc, action, null);
        }

        public boolean visibleIn(String m) {
            return mode == null || mode.equals(m);
        }
    }

    /** Knopf im Admin-Menü an einem festen Platz, den ein Addon hinzufügt. */
    public record AdminButton(int slot, org.bukkit.Material icon, String name, String desc,
                              java.util.function.Consumer<org.bukkit.entity.Player> action) {}

    private final java.util.List<MainEntry> mainEntries = new java.util.ArrayList<>();
    private final java.util.List<AdminButton> adminButtons = new java.util.ArrayList<>();

    public void registerMainEntry(MainEntry e) { mainEntries.add(e); }
    /** Rotes Ausrufezeichen auf einer Hauptmenü-Kachel (Name des Eintrags), wenn die Prüfung für den Spieler zutrifft. */
    private final java.util.Map<String, java.util.function.Predicate<org.bukkit.entity.Player>> menuAlerts = new java.util.HashMap<>();
    public void registerMenuAlert(String entry, java.util.function.Predicate<org.bukkit.entity.Player> check) { menuAlerts.put(entry, check); }
    public boolean menuAlert(String entry, org.bukkit.entity.Player p) {
        var c = menuAlerts.get(entry);
        try {
            return c != null && c.test(p);
        } catch (RuntimeException e) {
            return false;
        }
    }
    /** Quest-Fortschritt aus den Addons (SMP: Kills, Duelle, Turniere; Skyblock: Generatoren, Insel). Die Quests
     *  (KubySurvival, je Modus getrennt) hängen sich hier ein; ohne KubySurvival passiert nichts. */
    @FunctionalInterface
    public interface QuestHook { void progress(org.bukkit.entity.Player p, String type, Object subject, long amount); }
    private final java.util.List<QuestHook> questHooks = new java.util.concurrent.CopyOnWriteArrayList<>();
    public void registerQuestHook(QuestHook h) { questHooks.add(h); }
    public void questProgress(org.bukkit.entity.Player p, String type, Object subject, long amount) {
        if (p == null || amount <= 0) return;
        for (QuestHook h : questHooks) {
            try {
                h.progress(p, type, subject, amount);
            } catch (RuntimeException e) {
                getLogger().warning("Quest-Fortschritt (" + type + "): " + e);
            }
        }
    }
    /** Eigener Shop eines Modus (z. B. Skyblock): /shop, /sell und die Shop-Kachel landen dort statt im Server-Shop. */
    public interface ShopHook {
        void open(org.bukkit.entity.Player p);

        /** Alles Verkaufbare aus dem Inventar verkaufen, gibt den Erlös zurück. */
        long sellAll(org.bukkit.entity.Player p);
    }
    private final java.util.Map<String, ShopHook> shopHooks = new java.util.HashMap<>();
    public void registerShop(String mode, ShopHook h) { shopHooks.put(mode, h); }
    public ShopHook shopHook(org.bukkit.entity.Player p) { return shopHooks.get(modes().modeOf(p.getUniqueId())); }
    /** Eintrag nur für einen Modus (z. B. ModeService.SURVIVAL). */
    public void registerMainEntry(String mode, MainEntry e) { mainEntries.add(new MainEntry(e.icon(), e.name(), e.desc(), e.action(), mode)); }
    public void registerAdminButton(AdminButton b) { adminButtons.add(b); }
    /** Trophäen-Rangliste im SMP-Menü (meldet KubySMP an); ohne Addon null, dann zeigt /ranking die eigene Seite. */
    private java.util.function.Consumer<org.bukkit.entity.Player> trophyRanking;
    public void registerTrophyRanking(java.util.function.Consumer<org.bukkit.entity.Player> open) { trophyRanking = open; }
    public java.util.function.Consumer<org.bukkit.entity.Player> trophyRanking() { return trophyRanking; }
    public java.util.List<MainEntry> mainEntries() { return mainEntries; }
    public java.util.List<AdminButton> adminButtons() { return adminButtons; }

    /** Anzeige des Kontostands (Hotbar). Wird vom Addon KubyScoreboard überschrieben. */
    private java.util.function.Function<org.bukkit.entity.Player, String> moneyProvider;

    public void setMoneyProvider(java.util.function.Function<org.bukkit.entity.Player, String> f) { moneyProvider = f; }

    public String moneyText(org.bukkit.entity.Player p) {
        if (moneyProvider != null) return moneyProvider.apply(p);
        return "<green>" + String.format(java.util.Locale.GERMANY, "%,d", economy.balance(p.getUniqueId())) + "$";
    }
    public PlaytimeService playtime() { return playtime; }
    private KeyService keys;
    private de.kuby.kubyplugins.service.HatService hats;
    private de.kuby.kubyplugins.service.CrateService crates;
    private de.kuby.kubyplugins.gui.CrateScreens crateScreens;
    public de.kuby.kubyplugins.service.CrateService crates() { return crates; }
    public de.kuby.kubyplugins.gui.CrateScreens crateScreens() { return crateScreens; }
    public de.kuby.kubyplugins.service.HatService hats() { return hats; }
    public KeyService keys() { return keys; }
    public TpaService tpa() { return tpa; }
    public WorldService worlds() { return worlds; }
    public ModuleService modules() { return modules; }
    public MarkerService markers() { return markers; }
    public CasinoService casino() { return casino; }
    public de.kuby.kubyplugins.casino.BlackjackService blackjack() { return blackjack; }
    public de.kuby.kubyplugins.casino.RouletteGame roulette() { return roulette; }
    public de.kuby.kubyplugins.casino.RouletteGame rouletteHr() { return rouletteHr; }
    public de.kuby.kubyplugins.casino.RouletteGame rouletteVio() { return rouletteVio; }

    /** Alle Roulette-Tische: je Farbe der erste, dazu alle weiteren (v2.07). */
    public java.util.List<de.kuby.kubyplugins.casino.RouletteGame> roulettes() {
        java.util.List<de.kuby.kubyplugins.casino.RouletteGame> all = new java.util.ArrayList<>(java.util.List.of(roulette, rouletteHr, rouletteVio));
        all.addAll(moreRoulettes);
        return all;
    }

    /** Gespeicherter Tisch in einer Datei (Zeile „tisch“). */
    private static boolean hasSavedTable(java.io.File f) {
        return f.exists() && org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f).getString("tisch") != null;
    }

    /**
     * Roulette-Tisch zum Aufstellen (v2.07): ein Tisch dieser Farbe ohne Aufstellung, sonst ein neuer mit der nächsten
     * Nummer (vorher wurde der eine Tisch der Farbe nur versetzt).
     */
    public de.kuby.kubyplugins.casino.RouletteGame rouletteToPlace(de.kuby.kubyplugins.casino.TableTier t) {
        for (de.kuby.kubyplugins.casino.RouletteGame g : roulettes()) if (g.tier() == t && !g.hasTable()) return g;
        int next = 2;
        for (de.kuby.kubyplugins.casino.RouletteGame g : roulettes()) if (g.tier() == t) next = Math.max(next, g.index() + 1);
        de.kuby.kubyplugins.casino.RouletteGame g = new de.kuby.kubyplugins.casino.RouletteGame(this, t, next);
        getServer().getPluginManager().registerEvents(g, this);
        g.respawn();
        moreRoulettes.add(g);
        return g;
    }

    /** Pokertisch zum Aufstellen (v2.07): einer dieser Farbe ohne Aufstellung, sonst ein neuer. */
    public PokerService pokerToPlace(de.kuby.kubyplugins.casino.TableTier t) {
        for (PokerService s : pokerTables()) if (s.tier() == t && !s.hasTable()) return s;
        int next = 2;
        for (PokerService s : pokerTables()) if (s.tier() == t) next = Math.max(next, s.index() + 1);
        PokerService s = new PokerService(this, t, next);
        s.start();
        morePokers.add(s);
        return s;
    }

    /** Nächster Roulette-Tisch in Reichweite (sonst der grüne). */
    public de.kuby.kubyplugins.casino.RouletteGame rouletteNear(org.bukkit.Location l) {
        de.kuby.kubyplugins.casino.RouletteGame best = roulette;
        double bd = Double.MAX_VALUE;
        if (l != null) {
            for (de.kuby.kubyplugins.casino.RouletteGame g : roulettes()) {
                if (!g.hasTable() || !g.near(l)) continue;
                double d = g.table().center().distanceSquared(l);
                if (d < bd) {
                    bd = d;
                    best = g;
                }
            }
        }
        return best;
    }

    /** Roulette nach Farbe (gruen, rot, violett). */
    public de.kuby.kubyplugins.casino.RouletteGame roulette(de.kuby.kubyplugins.casino.TableTier t) {
        return t == de.kuby.kubyplugins.casino.TableTier.ROT ? rouletteHr : t == de.kuby.kubyplugins.casino.TableTier.VIOLETT ? rouletteVio : roulette;
    }
    public de.kuby.kubyplugins.casino.SlotsService slots() { return slots; }
    public de.kuby.kubyplugins.casino.CrashGame crash() { return crash; }
    public de.kuby.kubyplugins.casino.PlinkoService plinko() { return plinko; }
    public de.kuby.kubyplugins.casino.BilliardService billard() { return billard; }

    /** Glücksrad im Casino (v2.07): alle 6 Stunden ein Gratis-Dreh. */
    public de.kuby.kubyplugins.casino.WheelService wheel() { return wheel; }
    public de.kuby.kubyplugins.casino.RaceService race() { return race; }
    public de.kuby.kubyplugins.casino.CasinoHolos casinoHolos() { return casinoHolos; }
    public CasinoLog casinoLog() { return casinoLog; }
    public JackpotDraw jackpotDraw() { return jackpotDraw; }
    public CasinoVip casinoVip() { return casinoVip; }
    public CasinoPlay casinoPlay() { return casinoPlay; }
    public CasinoMusic casinoMusic() { return casinoMusic; }
    public de.kuby.kubyplugins.casino.CasinoNpc casinoNpc() { return casinoNpc; }
    public de.kuby.kubyplugins.casino.People people() { return people; }
    public de.kuby.kubyplugins.casino.CasinoBots casinoBots() { return casinoBots; }
    public de.kuby.kubyplugins.casino.CasinoDecor decor() { return decor; }
    public de.kuby.kubyplugins.casino.TechnoBunker techno() { return techno; }
    public PokerService poker() { return poker; }
    public PokerService pokerHr() { return pokerHr; }
    public PokerService pokerVio() { return pokerVio; }

    /** Alle Pokertische: je Farbe der erste, dazu alle weiteren (v2.07). */
    public java.util.List<PokerService> pokerTables() {
        java.util.List<PokerService> all = new java.util.ArrayList<>(java.util.List.of(poker, pokerHr, pokerVio));
        all.addAll(morePokers);
        return all;
    }

    /** Pokertisch für einen Spieler: an dem er sitzt, sonst der nächste aufgebaute (grün, rot oder violett). */
    public PokerService pokerFor(org.bukkit.entity.Player p) {
        for (PokerService s : pokerTables()) if (s.isSeated(p.getUniqueId())) return s;
        PokerService best = poker;
        double bd = Double.MAX_VALUE;
        org.bukkit.Location me = p.getLocation();
        for (PokerService s : pokerTables()) {
            org.bukkit.Location l = s.tableLocation();
            if (l == null || !l.getWorld().equals(me.getWorld())) continue;
            double d = l.distanceSquared(me);
            if (d < bd) {
                bd = d;
                best = s;
            }
        }
        return best;
    }
    public VoteService votes() { return votes; }
    public AchievementService achievements() { return achievements; }
    public UiPackService uiPack() { return uiPack; }
    private de.kuby.kubyplugins.service.TabListService tabList;

    public de.kuby.kubyplugins.service.TabListService tabList() { return tabList; }

    /** Addons können die Geld-/XP-Anzeige über der Hotbar für einzelne Spieler ausblenden (z. B. Survival-Leiste oben). */
    private java.util.function.Predicate<org.bukkit.entity.Player> hotbarHidden = p -> false;
    /** Addons mit eigener Leiste oben (Survival, Skyblock) melden hier, wann die Anzeige über der Hotbar entfällt (oder-verknüpft). */
    public void setHotbarHidden(java.util.function.Predicate<org.bukkit.entity.Player> check) { if (check != null) hotbarHidden = hotbarHidden.or(check); }
    public boolean hotbarHidden(org.bukkit.entity.Player p) { return hotbarHidden.test(p); }
    public EditModeService edit() { return edit; }
    public RegionService regions() { return regions; }
    public HubSettingsService hubSettings() { return hubSettings; }
    public JewelStoreService jewelStore() { return jewelStore; }
    private de.kuby.kubyplugins.support.SupportService support;
    public de.kuby.kubyplugins.support.SupportService support() { return support; }
    private de.kuby.kubyplugins.support.SupportMenus supportMenus;
    public de.kuby.kubyplugins.support.SupportMenus supportMenus() { return supportMenus; }
    private de.kuby.kubyplugins.cinema.Cinema cinema;
    private de.kuby.kubyplugins.intro.IntroService intro;
    /** Einführung für neue Spieler (Tour beim ersten Join, Aufgaben je Modus). */
    public de.kuby.kubyplugins.intro.IntroService intro() { return intro; }
    private de.kuby.kubyplugins.weapon.WeaponService weapons;
    /** Eigene Waffen (Heiliges Schwert, Schwert im Stein). */
    public de.kuby.kubyplugins.weapon.WeaponService weapons() { return weapons; }
    /** Kino-Engine für Cutscenes (Kamerafahrten nur für einen Spieler). */
    public de.kuby.kubyplugins.cinema.Cinema cinema() { return cinema; }
    private de.kuby.kubyplugins.casino.CasinoTourService casinoTour;
    public de.kuby.kubyplugins.casino.CasinoTourService casinoTour() { return casinoTour; }
    private de.kuby.kubyplugins.casino.CasinoSetup casinoSetup;
    public de.kuby.kubyplugins.casino.CasinoSetup casinoSetup() { return casinoSetup; }
    private de.kuby.kubyplugins.staff.StaffService staff;
    /** Team-Bereich (Kanäle, Meldungen, Verwarnungen); null, solange das Plugin startet. */
    public de.kuby.kubyplugins.staff.StaffService staff() { return staff; }
    private de.kuby.kubyplugins.staff.StaffMenus staffMenus;
    public de.kuby.kubyplugins.staff.StaffMenus staffMenus() { return staffMenus; }

    private de.kuby.kubyplugins.staff.AdminMode adminMode;

    public de.kuby.kubyplugins.staff.AdminMode adminMode() { return adminMode; }
    private final de.kuby.kubyplugins.service.RulesBook rulesBook = new de.kuby.kubyplugins.service.RulesBook(this);
    /** Serverregeln aus regeln.yml (/regeln). */
    public de.kuby.kubyplugins.service.RulesBook rules() { return rulesBook; }
    private final de.kuby.kubyplugins.service.Changelog changelog = new de.kuby.kubyplugins.service.Changelog(this);
    private final de.kuby.kubyplugins.gui.ChangelogScreen changelogScreen = new de.kuby.kubyplugins.gui.ChangelogScreen(this);
    /** Changelog aus changelog.yml im Jar (/changelog, Fenster nach Updates). */
    public de.kuby.kubyplugins.service.Changelog changelog() { return changelog; }
    public de.kuby.kubyplugins.gui.ChangelogScreen changelogScreen() { return changelogScreen; }
    public TeleportEffectService teleportFx() { return teleportFx; }
    public VisibilityService visibility() { return visibility; }
    public QuizService quiz() { return quiz; }
}
