package de.kuby.kubysurvival.shop;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.beta.BetaLocks;
import de.kuby.kubyplugins.gui.JewelPages.Item;
import de.kuby.kubyplugins.gui.JewelPages.Mode;
import de.kuby.kubyplugins.gui.JewelPages.Page;
import de.kuby.kubyplugins.gui.JewelPages.View;
import de.kuby.kubyplugins.gui.JewelShop;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubysurvival.KubySurvival;
import de.kuby.kubysurvival.farmpass.FarmpassScreen;
import de.kuby.kubysurvival.furniture.FurnitureCatalog;
import de.kuby.kubysurvival.pets.PetService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Juwelenshop in Survival: Ränge, Schlüssel mit Mengenrabatt, Vorteilspakete, Farmpass, Möbel, Pets, Tokens, Verschenken und Store.
 * Ablauf und Kauf in zwei Klicks: {@link JewelShop} im Kern. Inhalt und Preise in der Kern-Config unter jewelshop-survival, Möbel
 * und Pets aus ihren Katalogen. Laufende Aktionen (angebote) gelten hier wie bisher nicht.
 */
public final class SurvivalShop extends JewelShop implements Listener {

    public static final List<Page> PAGES = List.of(Page.HOME, Page.PACKS, Page.RANKS, Page.CRATES, Page.FARMPASS, Page.TOKENS,
            Page.FURNITURE, Page.PETS, Page.GIFT, Page.STORE);
    private static final int PER_PAGE = 8;
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private static final String CFG = "jewelshop-survival.";
    private static final List<String> RANKS = List.of("platin", "diamant", "smaragd", "netherit"),
            CRATES = List.of("epic1", "epic5", "selten5", "legendaer1", "keyall5"), CRATE_KEYS = List.of("episch", "episch", "selten", "legendaer", "keyall"),
            PACKS = List.of("starter", "profi", "ultimate"), TOKENS = List.of("t25", "t75", "t250");
    private static final int[] RANK_RGB = {0xf5f4ff, 0x6aefff, 0x70f6a0, 0xe09aff}, TOKEN_RGB = {0x90ceff, 0xe09aff, 0xffdd69};
    /** Seltenheiten der Pets: Reiter und Farbe des Namens. */
    static final String[] RARITIES = {"common", "rare", "epic", "legendary", "mythic"};
    static final String[] RARITY_TABS = {"Gewöhnlich", "Selten", "Episch", "Legendär", "Mythisch"};
    private static final int[] RARITY_RGB = {0xf5f4ff, 0x70f6a0, 0xe09aff, 0xffb468, 0xff99da};

    private final KubySurvival addon;
    private final KubyPlugins core;

    public SurvivalShop(KubySurvival addon) {
        super(addon.core(), Mode.SURVIVAL, ModeService.SURVIVAL);
        this.addon = addon;
        this.core = addon.core();
    }

    // =================================================================================================================
    // Öffnen
    // =================================================================================================================

    /**
     * /juwelenshop in Survival mit Pack. sub: raenge, farmpass, crates, pakete, moebel, pets, tokens (leer = Übersicht).
     * Gibt false zurück, wenn der Spieler das Pack nicht hat (dann der Truhen-Shop des Kerns).
     */
    public boolean open(Player p, String sub) {
        if (!core.uiPack().active(p)) return false;
        open(p, switch (sub == null ? "" : sub.toLowerCase(Locale.ROOT)) {
            case "raenge", "ränge", "ranks" -> Page.RANKS;
            case "farmpass", "pass" -> Page.FARMPASS;
            case "crates", "kisten", "keys" -> Page.CRATES;
            case "pakete", "packages" -> Page.PACKS;
            case "moebel", "möbel", "furniture" -> Page.FURNITURE;
            case "pets", "haustiere" -> Page.PETS;
            case "tokens" -> Page.TOKENS;
            default -> Page.HOME;
        });
        return true;
    }

    /** Geschenk-Modus für target (online), dann die Übersicht. False ohne Pack. */
    public boolean gift(Player p, Player target) {
        if (!core.uiPack().active(p)) return false;
        openGift(p, target);
        return true;
    }

    /** Beta: Möbel und Pets gesperrt (beta.gesperrt), dann die Übersicht. */
    @Override
    protected Page allowed(Player p, Page page) {
        return page == Page.FURNITURE && BetaLocks.blocked(p, BetaLocks.FURNITURE) || page == Page.PETS && BetaLocks.blocked(p, BetaLocks.PETS)
                ? Page.HOME : page;
    }

    /** Farmpass-Menü mit den Monats-Pets. */
    @Override
    protected void extra(Player p) {
        new FarmpassScreen(addon).open(p);
    }

    @Override
    protected String storeUrl(Page page) {
        String abo = page == Page.FARMPASS ? core.getConfig().getString(CFG + "abo-url", "") : "";
        return abo.isBlank() ? super.storeUrl(page) : abo;
    }

    @Override
    protected String hint(Page page) {
        return switch (page) {
            case FURNITURE -> " <dark_gray>· <gray>Rechtsklick auf einen Block stellt es auf";
            case PETS -> " <dark_gray>· <gray>/pet";
            case CRATES, PACKS -> " <dark_gray>· <gray>Öffnen am Spawn";
            default -> "";
        };
    }

    // =================================================================================================================
    // Artikel
    // =================================================================================================================

    private ConfigurationSection in(String path, String id) {
        ConfigurationSection s = cfg(CFG + path);
        return s == null ? null : s.getConfigurationSection(id);
    }

    private void known(String path, List<String> ids) {
        ConfigurationSection s = cfg(CFG + path);
        if (s != null) onlyKnown(CFG + path, s.getKeys(false), ids);
    }

    @Override
    protected void fill(View v, State st, Player me, Player to) {
        switch (v.page) {
            case HOME, PACKS -> packs(v);
            case RANKS -> ranks(v, to);
            case CRATES -> crates(v, st);
            case FARMPASS -> farmpass(v, to);
            case TOKENS -> tokens(v, me);
            case FURNITURE -> furniture(v, st);
            case PETS -> pets(v, st, to);
            default -> {
            }
        }
    }

    private void ranks(View v, Player to) {
        known("ranks", RANKS);
        int have = ownedRank(to, RANKS);
        ConfigurationSection mine = have < 0 ? null : in("ranks", RANKS.get(have));
        long paid = mine == null ? 0 : Math.max(0, mine.getLong("price"));
        for (int i = 0; i < 4; i++) {
            ConfigurationSection r = in("ranks", RANKS.get(i));
            if (r == null) {
                v.items.add(null);
                continue;
            }
            Item it = new Item("rank:" + RANKS.get(i));
            it.art = "art_rank_" + RANKS.get(i);
            it.name = r.getString("name", RANKS.get(i)).replaceAll(" Rang$", "");
            it.rgb = RANK_RGB[i];
            it.lines = r.getStringList("lines");
            long full = Math.max(0, r.getLong("price"));
            price(it, i <= have ? full : Math.max(0, full - paid), null);
            if (i <= have) it.note = i < have ? "Enthalten" : v.gift != null ? "Im Besitz" : "Dein Rang";
            v.items.add(it);
        }
    }

    private void crates(View v, State st) {
        known("crates", CRATES);
        List<Item> items = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        boolean[] bundle = new boolean[CRATES.size()];
        for (int i = 0; i < CRATES.size(); i++) {
            ConfigurationSection r = in("crates", CRATES.get(i));
            String skin = CRATE_KEYS.get(i), name = shortName(r == null ? CRATES.get(i) : r.getString("name", CRATES.get(i)));
            int count = r == null ? 1 : Math.max(1, r.getInt("count", 1));
            labels.add(count + "× " + name);
            bundle[i] = count > 1;
            if (r == null) {
                items.add(null);
                continue;
            }
            int n = quantity(st, i);
            Item it = new Item("crate:" + CRATES.get(i));
            it.art = keyArt(skin);
            it.name = name + "-Key";
            it.rgb = keyColor(skin);
            it.lines = r.isString("line") ? List.of(r.getString("line")) : r.getStringList("lines");
            it.keys = List.of(count(r.getString("key", skin).toLowerCase(Locale.ROOT), name, count * n));
            price(it, Math.max(0, r.getLong("price")), n, null);
            items.add(it);
        }
        rack(v, st, items, labels, bundle);
    }

    private void packs(View v) {
        known("packages", PACKS);
        Map<String, Double> unit = new HashMap<>();
        ConfigurationSection c = cfg(CFG + "crates");
        if (c != null) for (String id : c.getKeys(false)) {
            ConfigurationSection r = c.getConfigurationSection(id);
            if (r != null && r.getLong("price") > 0)
                unit.merge(r.getString("key", id).toLowerCase(Locale.ROOT), (double) r.getLong("price") / Math.max(1, r.getInt("count", 1)), Math::min);
        }
        for (int i = 0; i < 3; i++) {
            ConfigurationSection r = in("packages", PACKS.get(i));
            if (r == null) {
                v.items.add(null);
                continue;
            }
            Item it = new Item("pack:" + PACKS.get(i));
            it.art = new String[]{"starter", "profi", "royal"}[i];
            it.name = r.getString("name", PACKS.get(i));
            it.keys = contents(r);
            price(it, Math.max(0, r.getLong("price")), null);
            v.items.add(it);
        }
        bestPack(v, unit);
    }

    private void tokens(View v, Player me) {
        known("tokens", TOKENS);
        v.tokens = me == null || addon.tokens() == null ? 0 : addon.tokens().balance(me.getUniqueId());
        for (int i = 0; i < 3; i++) {
            ConfigurationSection r = in("tokens", TOKENS.get(i));
            if (r == null || r.getInt("tokens") <= 0) {
                v.items.add(null);
                continue;
            }
            Item it = new Item("tokens:" + TOKENS.get(i));
            it.art = "art_tok_" + TOKENS.get(i).substring(1);
            it.amount = r.getInt("tokens");
            it.name = it.amount + " Tokens";
            it.rgb = TOKEN_RGB[i];
            it.instead = Math.max(0, r.getLong("instead"));
            price(it, Math.max(0, r.getLong("price")), null);
            v.items.add(it);
        }
    }

    private void furniture(View v, State st) {
        List<FurnitureCatalog.Tab> tabs = FurnitureCatalog.tabs();
        if (tabs.size() > 7) tabs = tabs.subList(0, 7);
        v.tabs = tabs.stream().map(FurnitureCatalog.Tab::name).toList();
        v.tab = Math.max(0, Math.min(st.tab, tabs.size() - 1));
        List<FurnitureCatalog.Def> list = tabs.isEmpty() ? List.of() : FurnitureCatalog.inTab(tabs.get(v.tab).id());
        for (FurnitureCatalog.Def d : cut(v, st, list)) {
            Item it = new Item("furniture:" + d.id());
            it.art = "f_" + d.id();
            it.name = d.name();
            it.rgb = 0xfff0c8;
            price(it, d.price(), null);
            v.items.add(it);
        }
    }

    private void pets(View v, State st, Player to) {
        v.tabs = new ArrayList<>(List.of(RARITY_TABS));
        v.tabs.add(0, "Alle");
        v.tab = Math.max(0, Math.min(st.tab, RARITIES.length));
        List<PetService.Kind> list = new ArrayList<>();
        if (addon.pets() != null) for (PetService.Kind k : addon.pets().shopKinds())
            if (v.tab == 0 || RARITIES[v.tab - 1].equals(k.rarity())) list.add(k);
        for (PetService.Kind k : cut(v, st, list)) {
            Item it = new Item("pet:" + k.id());
            it.art = "p_" + k.id();
            it.name = k.name();
            it.rgb = RARITY_RGB[Math.max(0, List.of(RARITIES).indexOf(k.rarity()))];
            price(it, k.jewels(), null);
            if (to != null && addon.pets().owns(to, k)) it.note = "Im Besitz";
            v.items.add(it);
        }
    }

    private static <T> List<T> cut(View v, State st, List<T> list) {
        v.count = list.size();
        v.pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        v.pageNo = Math.max(0, Math.min(st.pageNo, v.pages - 1));
        return list.subList(v.pageNo * PER_PAGE, Math.min(list.size(), (v.pageNo + 1) * PER_PAGE));
    }

    /** Farmpass: die Vorteile mit den Werten aus der Config; to = Käufer oder Beschenkter (null im Selbsttest). */
    private void farmpass(View v, Player to) {
        v.farmPrice = core.getConfig().getString(CFG + "farmpass-price", "9,99 € im Monat");
        v.perks = farmpassPerks();
        v.farmNote = "Abo im Store verwalten";
        if (to != null && addon.farmpass() != null && addon.farmpass().active(to.getUniqueId())) {
            v.farmNote = "Aktiv bis " + DateTimeFormatter.ofPattern("dd.MM.yyyy").format(
                    Instant.ofEpochMilli(addon.farmpass().until(to.getUniqueId())).atZone(ZONE));
        }
    }

    public List<String[]> farmpassPerks() {
        var c = core.getConfig();
        int daily = addon.quests() == null ? 3 : addon.quests().dailyCount();
        int extra = addon.quests() == null ? 0 : addon.quests().farmpassExtraDaily();
        List<String[]> out = new ArrayList<>();
        if (extra > 0) out.add(new String[]{(daily + extra) + " Daily-Quests", "Statt " + daily + " am Tag"});
        out.add(new String[]{"Fliegen", "Spawn, Casino und Claim"});
        out.add(new String[]{"Längeres Grab", c.getLong("graves.farmpass-minutes", 60) + " statt " + c.getLong("graves.minutes", 30) + " Minuten"});
        out.add(new String[]{"Nebenjob", "Ein zweiter Beruf"});
        out.add(new String[]{"Werkbank und Endertruhe", "Überall verfügbar"});
        out.add(new String[]{"Keine Gebühren", "Auch das Casino ist steuerfrei"});
        out.add(new String[]{"Zusätzliche Plätze", "Auktionshaus und Homes"});
        out.add(new String[]{"Wochenkiste und Pets", "Jede Woche Beute, jeden Monat ein Pet"});
        out.add(new String[]{"Claim-Blöcke", "+" + c.getLong("farmpass.claim-blocks-per-month", 250) + " pro Monat"});
        out.add(new String[]{"Grünes Blatt", "Im Tab und im Chat"});
        return out;
    }

    // =================================================================================================================
    // Übergabe
    // =================================================================================================================

    @Override
    protected String deliver(Player me, Player to, Page page, Item it) {
        String key = it.id.substring(it.id.indexOf(':') + 1);
        return switch (page) {
            case RANKS -> {
                ConfigurationSection r = in("ranks", key);
                yield payCommands(me, to, it, r == null ? List.of() : r.getStringList("commands"));
            }
            case CRATES, PACKS -> payKeys(me, to, it);
            case TOKENS -> addon.tokens() == null ? "Dieses Token-Paket gibt es nicht."
                    : pay(me, it, () -> addon.tokens().give(to.getUniqueId(), it.amount, "Juwelenshop"));
            case FURNITURE -> {
                FurnitureCatalog.Def d = FurnitureCatalog.get(key);
                if (d == null || addon.furniture() == null) yield "Dieses Möbel gibt es nicht.";
                yield pay(me, it, () -> {
                    if (ModeService.SURVIVAL.equals(core.modes().modeOf(to.getUniqueId()))) addon.furniture().give(to, d);
                    else core.modes().abholboxIn(to.getUniqueId(), ModeService.SURVIVAL, addon.furniture().item(d));
                });
            }
            case PETS -> {
                PetService.Kind k = addon.pets() == null ? null : addon.pets().kind(key);
                if (k == null || k.jewels() <= 0) yield "Dieses Haustier gibt es nicht.";
                if (addon.pets().owns(to, k)) yield to.equals(me) ? "Das hast du schon." : to.getName() + " hat " + k.name() + " schon.";
                yield pay(me, it, () -> addon.pets().grant(to.getUniqueId(), k.id()));
            }
            default -> "Dieses Angebot gibt es nicht.";
        };
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        forget(e.getPlayer().getUniqueId());
    }
}
