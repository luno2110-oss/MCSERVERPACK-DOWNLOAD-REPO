package de.kuby.kubysmp;

import java.util.UUID;
import org.bukkit.command.CommandExecutor;
import org.bukkit.entity.Player;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubysmp.listener.InsuranceListener;
import de.kuby.kubyplugins.pvp.PvpApi;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubysmp.command.BountyCommand;
import de.kuby.kubysmp.command.DuelCommand;
import de.kuby.kubysmp.command.TurnierCommand;
import de.kuby.kubysmp.command.VersichernCommand;
import de.kuby.kubysmp.gui.AdminCombatMenu;
import de.kuby.kubysmp.gui.DuelMenu;
import de.kuby.kubysmp.gui.InsuranceMenu;
import de.kuby.kubysmp.gui.TournamentAdminMenu;
import de.kuby.kubysmp.gui.TournamentMenu;
import de.kuby.kubysmp.gui.TrophyMenu;
import de.kuby.kubysmp.listener.CombatListener;
import de.kuby.kubysmp.service.BountyService;
import de.kuby.kubysmp.service.CombatService;
import de.kuby.kubysmp.service.DuelService;
import de.kuby.kubysmp.service.RaidInsuranceService;
import de.kuby.kubysmp.service.TournamentService;
import de.kuby.kubysmp.service.TrophyService;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/** PvP-Teil: Kampf, Duelle, Kopfgelder, Trophäen, Turniere und Raid-Versicherung. Braucht KubyCore. */
public final class KubySMP extends JavaPlugin {

    private static KubySMP instance;

    private KubyPlugins core;
    private BountyService bounties;
    private CombatService combat;
    private DuelService duels;
    private TrophyService trophies;
    private TournamentService tournaments;
    private RaidInsuranceService insurance;
    private de.kuby.kubysmp.service.SkillService skills;
    private de.kuby.kubysmp.waffen.Waffen waffen;
    private de.kuby.kubysmp.waffen.WaffenListener waffenListener;
    private de.kuby.kubysmp.boss.BossArena bossArena;
    private de.kuby.kubysmp.boss.Stalker stalker;
    private de.kuby.kubysmp.bank.BankService bank;

    public static KubySMP get() { return instance; }

    public BountyService bounties() { return bounties; }
    public CombatService combat() { return combat; }
    public DuelService duels() { return duels; }
    public TrophyService trophies() { return trophies; }
    public TournamentService tournaments() { return tournaments; }
    public RaidInsuranceService insurance() { return insurance; }
    public de.kuby.kubysmp.service.SkillService skills() { return skills; }
    public de.kuby.kubysmp.boss.BossArena bossArena() { return bossArena; }

    @Override
    public void onEnable() {
        if (!(getServer().getPluginManager().getPlugin("KubyCore") instanceof KubyPlugins c)) {
            getLogger().severe("KubyCore fehlt oder ist nicht geladen. KubySMP wird deaktiviert.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        instance = this;
        core = c;

        bounties = new BountyService(core);
        combat = new CombatService(core);
        duels = new DuelService(core);
        trophies = new TrophyService(core);
        tournaments = new TournamentService(core);
        insurance = new RaidInsuranceService(core);
        skills = new de.kuby.kubysmp.service.SkillService(core, this);
        // Werte für SMP-Quests (stat:...) und Erfolge
        core.registerStat("trophies", id -> (long) core.stats().get(id).trophies);
        core.registerStat("smp_xp", id -> core.stats().get(id).xp);
        core.registerStat("deaths_smp", id -> (long) core.stats().get(id).deaths);

        core.setPvp(new PvpApi() {
            @Override public boolean inCombat(java.util.UUID id) { return combat.inCombat(id); }
            @Override public boolean isDueling(java.util.UUID id) { return duels.isDueling(id); }
            @Override public void tagCombat(java.util.UUID id) { combat.tag(id); }
            @Override public String startTournamentMatch(org.bukkit.entity.Player a, org.bukkit.entity.Player b) { return duels.startMatch(a, b); }
            @Override public long claimBounty(java.util.UUID id) { return bounties.claim(id); }
        });

        command("duell", new DuelCommand(core));
        command("bounty", new BountyCommand(core));
        command("bounties", new BountyCommand(core));
        command("rank", (sender, cmd, label, args) -> {
            if (sender instanceof Player pl) new de.kuby.kubysmp.gui.SmpScreens(core).trophies(pl);
            else sender.sendMessage("Nur Spieler können diesen Befehl nutzen.");
            return true;
        });
        command("turnier", new TurnierCommand(core));
        command("versichern", new VersichernCommand(core));
        command("skills", (sender, cmd, label, args) -> {
            if (!(sender instanceof Player pl)) return true;
            if (args.length >= 1 && args[0].equalsIgnoreCase("tempo")) {
                // /skills tempo [aus|speed1|speed2|voll|1-5]: Lauftempo selbst wählen (Luca 15.12.)
                java.util.UUID id = pl.getUniqueId();
                if (skills.tempoFull(id) <= 0) {
                    de.kuby.kubyplugins.util.Msg.send(pl, "<red>Du hast noch keine Stufe Geschwindigkeit.");
                    return true;
                }
                int pct = args.length >= 2 ? skills.parseTempo(id, String.join("", java.util.Arrays.copyOfRange(args, 1, args.length))) : -2;
                if (pct == -1) {
                    de.kuby.kubyplugins.util.Msg.send(pl, "<red>Unbekannt. <gray>Nimm: aus, speed1, speed2, speed3, voll oder eine Stufe.");
                    return true;
                }
                if (pct == -2) skills.cycleTempo(pl);
                else skills.setTempo(pl, pct);
                int now = skills.tempoPercent(id);
                de.kuby.kubyplugins.util.Msg.send(pl, "<gray>Lauftempo: <white>" + de.kuby.kubysmp.service.SkillService.tempoLabel(now)
                        + (now == skills.tempoFull(id) ? " <gray>(voll)" : "")
                        + (pct > skills.tempoFull(id) ? " <gray>- mehr hast du noch nicht gekauft" : ""));
                return true;
            }
            if (args.length >= 1 && (args[0].equalsIgnoreCase("klasse") || args[0].equalsIgnoreCase("klassen"))) {
                // /skills klasse: Klasse wählen oder wechseln (Luca 15.12.)
                new de.kuby.kubysmp.gui.SkillScreen(core).openClasses(pl);
                return true;
            }
            new de.kuby.kubysmp.gui.SkillScreen(core).open(pl);
            return true;
        });

        getServer().getPluginManager().registerEvents(new CombatListener(core), this);
        getServer().getPluginManager().registerEvents(new InsuranceListener(core), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubysmp.listener.DuelGuard(core), this);
        getServer().getPluginManager().registerEvents(new de.kuby.kubysmp.listener.SkillListener(skills), this);
        // legendäre Waffen (Luca 20.12.2026): Drachenklinge, Götterhammer, Kraftschwert, je nur einmal, nur SMP
        waffen = new de.kuby.kubysmp.waffen.Waffen(core, this);
        waffenListener = new de.kuby.kubysmp.waffen.WaffenListener(waffen);
        getServer().getPluginManager().registerEvents(waffenListener, this);
        command("waffe", new de.kuby.kubysmp.command.WaffeCommand(waffen, waffenListener));
        // Herobrine-Bosskampf (Luca 20.12.2026): Altar im SMP, Arena in eigener Welt, Stalker vorher
        bossArena = new de.kuby.kubysmp.boss.BossArena(core, this, waffen);
        stalker = new de.kuby.kubysmp.boss.Stalker(bossArena);
        de.kuby.kubysmp.boss.BossAltar altar = new de.kuby.kubysmp.boss.BossAltar(bossArena);
        getServer().getPluginManager().registerEvents(new de.kuby.kubysmp.boss.BossListener(bossArena, altar, stalker), this);
        getServer().getPluginManager().registerEvents(bossArena.hero(), this);
        de.kuby.kubysmp.boss.SeelenBogen seelenBogen = new de.kuby.kubysmp.boss.SeelenBogen(core, this, bossArena.hero());
        getServer().getPluginManager().registerEvents(seelenBogen, this);
        // Herobrines Streitkolben: Seelen-Geschosse, Himmelssprung mit Blitz, Ult Rage (Luca 21.12.2026)
        getServer().getPluginManager().registerEvents(new de.kuby.kubysmp.boss.HeroStreitkolben(core, this, seelenBogen), this);
        command("boss", new de.kuby.kubysmp.command.BossCommand(bossArena, stalker, altar));
        // vor jedem Backup mitspeichern
        // Belastungstest: Turnier reihum öffnen, starten, abbrechen
        core.registerTestEvent("SMP: Turnier", () -> {
            TournamentService t = tournaments;
            if (t == null) return;
            switch (t.state()) {
                case CLOSED -> t.open();
                case REGISTRATION -> {
                    if (t.start() != null) t.cancel();
                }
                case RUNNING -> t.cancel();
            }
        });
        core.registerSaver(() -> {
            if (bounties != null) bounties.save();
            if (insurance != null) insurance.save();
            if (skills != null) skills.save();
            if (waffen != null) waffen.save();
        });
        // nach einem Neuladen: Sachen aus unterbrochenen Duellen zurück, Kit-Items weg
        for (org.bukkit.entity.Player online : getServer().getOnlinePlayers()) duels.onJoin(online);

        de.kuby.kubysmp.gui.SmpScreens.samples(core::registerSelfTestCanvas);
        de.kuby.kubysmp.gui.SkillScreen.samples(core::registerSelfTestCanvas);
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.EXPERIENCE_BOTTLE, "Stats", "Klasse wählen, Skills mit XP steigern",
                p -> new de.kuby.kubysmp.gui.SkillScreen(core).open(p)));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.IRON_SWORD, "Duelle", "Duelle starten oder annehmen",
                p -> new de.kuby.kubysmp.gui.SmpScreens(core).duels(p)));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.TOTEM_OF_UNDYING, "Turnier", "K.O.-Turnier anmelden",
                p -> new de.kuby.kubysmp.gui.SmpScreens(core).tournament(p)));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.NETHER_STAR, "Trophäen", "Trophäen und Ligen",
                p -> new de.kuby.kubysmp.gui.SmpScreens(core).trophies(p)));
        core.registerTrophyRanking(p -> new de.kuby.kubysmp.gui.SmpScreens(core).ranking(p));
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.SHIELD, "Versicherung", "Raid-Versicherung für Kisten",
                p -> new de.kuby.kubysmp.gui.SmpScreens(core).insurance(p)));
        bank();
        core.registerAdminButton(new KubyPlugins.AdminButton(19, Material.IRON_SWORD, "Kampf", "Kopfgelder und laufende Duelle",
                p -> new de.kuby.kubysmp.gui.SmpAdminScreens(core).combat(p)));
        core.registerAdminButton(new KubyPlugins.AdminButton(21, Material.TOTEM_OF_UNDYING, "Turnier", "Turnier steuern",
                p -> new de.kuby.kubysmp.gui.SmpAdminScreens(core).tournament(p)));
        core.registerAdminButton(new KubyPlugins.AdminButton(23, Material.BOW, "Seelenbogen", "Tempo, Schaden, Reichweite, Winkel",
                p -> new de.kuby.kubysmp.gui.SmpAdminScreens(core).seelenbogen(p)));
        // Custom Waffen ansehen und geben (Luca 21.12.2026), auch /waffe menu
        de.kuby.kubysmp.gui.WaffenMenu waffenMenu = new de.kuby.kubysmp.gui.WaffenMenu(core, waffen, bossArena.hero());
        de.kuby.kubysmp.command.WaffeCommand.menu = waffenMenu::open;
        core.registerAdminButton(new KubyPlugins.AdminButton(43, Material.NETHERITE_SWORD, "Custom Waffen", "Alle eigenen Waffen ansehen und geben",
                waffenMenu::open));

        getLogger().info("KubySMP aktiv.");
    }

    /** Gemeinsame Bankkonten nur im SMP (Luca 23.12.2026), unabhängig von der Bank in Survival. */
    private void bank() {
        bank = new de.kuby.kubysmp.bank.BankService(core, this);
        de.kuby.kubysmp.bank.BankMenus menus = new de.kuby.kubysmp.bank.BankMenus(core, bank);
        de.kuby.kubysmp.bank.BankCommand cmd = new de.kuby.kubysmp.bank.BankCommand(core, bank, menus);
        command("smpbank", cmd);
        // /bank gehört KubySurvival: erst wenn alle Plugins laufen, im SMP hierher leiten
        getServer().getScheduler().runTask(this, cmd::share);
        de.kuby.kubysmp.bank.BankNpc npc = new de.kuby.kubysmp.bank.BankNpc(this, menus);
        getServer().getPluginManager().registerEvents(npc, this);
        core.registerKpSub("smpbank", npc::admin);
        core.registerSaver(bank::save);
        de.kuby.kubysmp.bank.BankSelfTest.register(core, bank);
        core.registerMainEntry(de.kuby.kubyplugins.service.ModeService.SMP, new KubyPlugins.MainEntry(Material.GOLD_INGOT, "Bank", "Gemeinsame Konten mit Freunden",
                menus::open));
    }

    private void command(String name, org.bukkit.command.CommandExecutor exec) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) cmd.setExecutor(exec);
    }

    @Override
    public void onDisable() {
        // laufende Duelle abbrechen: Inventar und Einsätze zurück (früher waren die Originalsachen nach einem Neustart weg)
        if (duels != null) duels.shutdown();
        if (waffenListener != null) waffenListener.shutdown();
        if (stalker != null) stalker.shutdown();
        if (bossArena != null) bossArena.shutdown();
        if (bounties != null) bounties.save();
        if (bank != null) bank.save();
        if (insurance != null) insurance.save();
        if (skills != null) {
            skills.save();
            for (Player online : getServer().getOnlinePlayers()) skills.clear(online);
        }
    }
}
