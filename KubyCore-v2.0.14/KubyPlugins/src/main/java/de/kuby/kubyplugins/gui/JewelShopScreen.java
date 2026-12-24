package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.gui.JewelPages.Count;
import de.kuby.kubyplugins.gui.JewelPages.Item;
import de.kuby.kubyplugins.gui.JewelPages.Mode;
import de.kuby.kubyplugins.gui.JewelPages.Page;
import de.kuby.kubyplugins.gui.JewelPages.View;
import de.kuby.kubyplugins.service.BattlepassService;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyplugins.service.ShopOffers;
import de.kuby.kubyplugins.ui.KitData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Juwelenshop im SMP: Ränge, Schlüssel mit Mengenrabatt, Battlepass (Premium, Premium + und Upgrade), Vorteilspakete, Verschenken
 * und Store. Ablauf und Kauf in zwei Klicks: {@link JewelShop}, Zeichnen: {@link JewelPages}. Inhalt aus der config.yml
 * (jewelshop-smp). Die Bilder der Seiten stehen fest, darum haben Ränge, Schlüssel und Pakete feste Plätze nach ihrer ID.
 */
public final class JewelShopScreen extends JewelShop {

    public static final List<Page> PAGES = List.of(Page.HOME, Page.PACKS, Page.RANKS, Page.CRATES, Page.PASS, Page.GIFT, Page.STORE);
    private static final List<String> RANKS = List.of("vip", "ultimate", "warrior", "legend"),
            CRATES = List.of("legendaer", "episch", "kampf", "kosmetik", "selten"), PACKS = List.of("starter", "profi", "ultimate");

    public JewelShopScreen(KubyPlugins plugin) {
        super(plugin, Mode.SMP, ModeService.SMP);
    }

    private static ConfigurationSection in(ConfigurationSection s, String id) {
        return s == null ? null : s.getConfigurationSection(id);
    }

    /** /juwelenshop im SMP. Ohne Grafik-Pack: der Truhen-Shop. */
    @Override
    public void open(Player p, Page page) {
        if (!plugin.uiPack().active(p)) {
            new JewelStoreMenu(plugin, ModeService.SMP, 0).open(p);
            return;
        }
        super.open(p, page);
    }

    /** Ohne Grafik-Pack: Truhen-Shop für den Beschenkten. */
    @Override
    public void openGift(Player p, Player target) {
        if (plugin.uiPack().active(p)) super.openGift(p, target);
        else new JewelStoreMenu(plugin, ModeService.SMP, 0, target).open(p);
    }

    // =================================================================================================================
    // Artikel
    // =================================================================================================================

    @Override
    protected void fill(View v, State st, Player me, Player to) {
        switch (v.page) {
            case HOME, PACKS -> packs(v);
            case RANKS -> ranks(v, to);
            case CRATES -> crates(v, st);
            case PASS -> pass(v, to);
            default -> {
            }
        }
    }

    private void ranks(View v, Player to) {
        ConfigurationSection s = cfg("jewelshop-smp.ranks");
        if (s != null) onlyKnown("jewelshop-smp.ranks", s.getKeys(false), RANKS);
        int have = ownedRank(to, RANKS);
        ConfigurationSection mine = have < 0 ? null : in(s, RANKS.get(have));
        long paid = mine == null ? 0 : Math.max(0, mine.getLong("price"));
        String top = null;
        for (int i = 3; i > have && top == null; i--) if (in(s, RANKS.get(i)) != null) top = RANKS.get(i);
        for (int i = 0; i < 4; i++) {
            String id = RANKS.get(i);
            ConfigurationSection r = in(s, id);
            if (r == null) {
                v.items.add(null);
                continue;
            }
            Item it = new Item("rank:" + id);
            it.art = id;
            it.name = r.getString("name", id).replaceAll(" Rang$", "");
            it.rgb = SMP_RANK_RGB[i];
            it.lines = r.getStringList("lines");
            long full = Math.max(0, r.getLong("price"));
            if (i <= have) {
                price(it, full, null);
                it.note = i < have ? "Enthalten" : v.gift != null ? "Im Besitz" : "Dein Rang";
            } else price(it, Math.max(0, full - paid), id.equals(top) ? deal("ranks", false, id) : null);
            v.items.add(it);
        }
    }

    private void crates(View v, State st) {
        ConfigurationSection s = cfg("jewelshop-smp.crates");
        if (s != null) onlyKnown("jewelshop-smp.crates", s.getKeys(false), CRATES);
        // die Aktion liegt nur auf dem teuersten Schlüssel
        String top = null;
        long most = -1;
        for (String id : CRATES) if (in(s, id) != null && in(s, id).getLong("price") > most) {
            most = in(s, id).getLong("price");
            top = id;
        }
        List<Item> items = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < CRATES.size(); i++) {
            String id = CRATES.get(i);
            ConfigurationSection r = in(s, id);
            labels.add(shortName(r == null ? id : r.getString("name", id)));
            if (r == null) {
                items.add(null);
                continue;
            }
            int n = quantity(st, i);
            String key = r.getString("key", id).toLowerCase(Locale.ROOT);
            Item it = new Item("crate:" + id);
            it.art = keyArt(id);
            it.name = labels.get(i) + "-Key";
            it.rgb = keyColor(id);
            it.lines = r.isString("line") ? List.of(r.getString("line")) : r.getStringList("lines");
            it.keys = List.of(count(key, labels.get(i), n));
            price(it, Math.max(0, r.getLong("price")), n, id.equals(top) ? deal("crates", true, id, key) : null);
            items.add(it);
        }
        rack(v, st, items, labels, new boolean[CRATES.size()]);
    }

    private void packs(View v) {
        ConfigurationSection s = cfg("jewelshop-smp.packages"), c = cfg("jewelshop-smp.crates");
        if (s != null) onlyKnown("jewelshop-smp.packages", s.getKeys(false), PACKS);
        Map<String, Double> unit = new HashMap<>();
        if (c != null) for (String id : c.getKeys(false)) if (in(c, id) != null && in(c, id).getLong("price") > 0)
            unit.merge(in(c, id).getString("key", id).toLowerCase(Locale.ROOT), (double) in(c, id).getLong("price"), Math::min);
        for (int i = 0; i < 3; i++) v.items.add(pack(in(s, PACKS.get(i)), i, null));
        bestPack(v, unit);
        // eine laufende Aktion liegt nur auf dem besten Paket, ohne klaren Sieger auf dem teuersten
        int at = v.best;
        if (at < 0) for (int i = 0; i < 3; i++) if (v.items.get(i) != null && (at < 0 || v.items.get(i).price > v.items.get(at).price)) at = i;
        ShopOffers.Deal d = at < 0 ? null : deal("packs", true, PACKS.get(at));
        if (d == null) return;
        v.items.set(at, pack(in(s, PACKS.get(at)), at, d));
        bestPack(v, unit);
    }

    private Item pack(ConfigurationSection r, int i, ShopOffers.Deal d) {
        if (r == null) return null;
        Item it = new Item("pack:" + PACKS.get(i));
        it.art = JewelPages.TRUHEN[i];
        it.name = r.getString("name", PACKS.get(i));
        it.keys = contents(r);
        price(it, Math.max(0, r.getLong("price")), d);
        return it;
    }

    private void pass(View v, Player to) {
        ConfigurationSection a = cfg("jewelshop-smp.battlepass"), b = cfg("jewelshop-smp.battlepass-plus");
        BattlepassService bp = plugin.battlepass();
        UUID id = to == null ? null : to.getUniqueId();
        boolean has = id != null && bp.hasPremium(id);
        int level = id == null ? 0 : bp.level(id), owned = id == null ? 0 : bp.plusLevels(id), season = id == null ? 0 : bp.seasonOf(id);
        Item one = null, two = null;
        if (a != null) {
            one = new Item("battlepass");
            one.art = "ticket";
            one.name = "Battlepass Premium";
            one.active = has;
            if (has) one.note = "Schon aktiv";
            price(one, Math.max(0, a.getLong("price")), null);
        }
        if (b != null) {
            two = new Item("battlepass_plus");
            two.art = "passplus";
            two.plus = true;
            two.active = owned > 0;
            two.owned = owned;
            two.upgrade = has && owned == 0;
            two.amount = Math.max(1, Math.min(BattlepassService.MAX_LEVEL, b.getInt("levels", 25)));
            ShopOffers.Deal d = two.active ? null : passDeal();
            price(two, Math.max(0, b.getLong(two.upgrade ? "upgrade-price" : "price")), d);
            if (d != null && d.type() == ShopOffers.Type.MORE) {
                two.more = Math.max(0, b.getInt("bonus-stufen", 5));
                two.amount += two.more;
                two.badge = two.more > 0 ? "+" + two.more + " Stufen" : "";
            }
            two.name = two.upgrade ? "Upgrade +" + two.amount + " Stufen" : "Premium + " + two.amount + " Stufen";
            if (two.active) two.note = "Schon aktiv";
            else if (id != null && two.amount > bp.levelsLeftToday(id)) two.note = "Zu wenige Stufen frei";
        }
        for (Item it : new Item[]{one, two}) {
            if (it != null) {
                it.level = level;
                it.season = season;
            }
            v.items.add(it);
        }
    }

    /** Aktion für „Premium +“. „Mehr“ zählt nur, wenn die Regel den Pass ausdrücklich nennt. */
    private ShopOffers.Deal passDeal() {
        ShopOffers so = plugin.shopOffers();
        ShopOffers.Deal d = so == null ? null : so.deal("juwelen", "pass", "battlepass", "battlepass_plus");
        return d != null && d.type() == ShopOffers.Type.MORE && !so.named(d, "pass", "battlepass", "battlepass_plus") ? null : d;
    }

    /** Laufendes Angebot (service/ShopOffers, Shop „juwelen“) für Kategorie, ID oder Schlüssel-Art. */
    private ShopOffers.Deal deal(String page, boolean more, String... keys) {
        ShopOffers so = plugin.shopOffers();
        if (so == null) return null;
        String[] all = new String[keys.length + 1];
        all[0] = page;
        System.arraycopy(keys, 0, all, 1, keys.length);
        ShopOffers.Deal d = so.deal("juwelen", all);
        return d != null && d.type() == ShopOffers.Type.MORE && !more ? null : d;
    }

    // =================================================================================================================
    // Übergabe
    // =================================================================================================================

    @Override
    protected String deliver(Player me, Player to, Page page, Item it) {
        String key = it.id.substring(it.id.indexOf(':') + 1);
        return switch (page) {
            case RANKS -> {
                ConfigurationSection r = in(cfg("jewelshop-smp.ranks"), key);
                yield payCommands(me, to, it, List.of(r == null ? "" : r.getString("command", "")));
            }
            case CRATES, PACKS -> payKeys(me, to, it);
            case PASS -> switch (plugin.battlepass().buyPack(me.getUniqueId(), to.getUniqueId(), it.plus, it.upgrade, (int) it.amount, it.price)) {
                case DONE -> null;
                case OWNED -> "Das ist schon freigeschaltet.";
                case NO_PREMIUM -> "Der Pass hat sich gerade geändert. Schau noch einmal nach.";
                case NO_ROOM -> "Dafür sind nicht genug Stufen frei.";
                case NO_JEWELS -> "Dir fehlen Juwelen.";
            };
            default -> "Dieses Angebot gibt es nicht.";
        };
    }

    // =================================================================================================================
    // Bilder für andere Läden (Chip-Shop, XP-Shop, Losbude)
    // =================================================================================================================

    public static KitData.Box box(String style) {
        try {
            return KitData.Box.valueOf("JS_" + style.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return KitData.Box.JS_GOLD;
        }
    }

    static KitData.Sprite sprite(String name) {
        // Bilder aus dem GPT-Icon-Bogen: "gi_<name>" (z. B. gi_lore_gold, gi_trank_rot)
        if (name.toLowerCase(Locale.ROOT).startsWith("gi_")) {
            KitData.Sprite g = de.kuby.kubyplugins.ui.ShopArt.sprite(name);
            if (g != null) return g;
        }
        try {
            return KitData.Sprite.valueOf("JS_" + name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return KitData.Sprite.JS_EMERALD;
        }
    }
}
