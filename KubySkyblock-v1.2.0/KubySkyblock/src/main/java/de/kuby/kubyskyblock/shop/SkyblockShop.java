package de.kuby.kubyskyblock.shop;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.gui.JewelPages.Count;
import de.kuby.kubyplugins.gui.JewelPages.Item;
import de.kuby.kubyplugins.gui.JewelPages.Mode;
import de.kuby.kubyplugins.gui.JewelPages.Page;
import de.kuby.kubyplugins.gui.JewelPages.View;
import de.kuby.kubyplugins.gui.JewelShop;
import de.kuby.kubyplugins.service.JewelStoreService;
import de.kuby.kubyplugins.service.ModeService;
import de.kuby.kubyskyblock.gui.GeneratorScreen;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Juwelenshop in Skyblock: Inselränge, Schlüssel mit Mengenrabatt und Store aus jewelshop.skyblock.items der Kern-Config, dazu die
 * Taste zu den Generatoren und Boostern für Juwelen ({@link GeneratorScreen#jewels}). Ablauf: {@link JewelShop} im Kern.
 */
public final class SkyblockShop extends JewelShop implements Listener {

    public static final List<Page> PAGES = List.of(Page.HOME, Page.RANKS, Page.CRATES, Page.STORE);
    private static final List<String> RANKS = List.of("vip", "ultimate", "warrior", "legend"), CRATES = List.of("legendaer", "insel", "paket");

    public SkyblockShop(KubyPlugins core) {
        super(core, Mode.SKYBLOCK, ModeService.SKYBLOCK);
    }

    /** /juwelenshop in Skyblock. False ohne Pack (dann der Truhen-Shop). */
    public boolean open(Player p, String sub) {
        if (!plugin.uiPack().active(p)) return false;
        open(p, switch (sub == null ? "" : sub.toLowerCase(Locale.ROOT)) {
            case "raenge", "ränge", "ranks" -> Page.RANKS;
            case "crates", "kisten", "keys" -> Page.CRATES;
            default -> Page.HOME;
        });
        return true;
    }

    public boolean gift(Player p, Player target) {
        if (!plugin.uiPack().active(p)) return false;
        openGift(p, target);
        return true;
    }

    @Override
    protected Page allowed(Player p, Page page) {
        return PAGES.contains(page) ? page : Page.HOME;
    }

    @Override
    protected void extra(Player p) {
        GeneratorScreen.jewels(p);
    }

    @Override
    protected String hint(Page page) {
        return page == Page.CRATES ? " <dark_gray>· <gray>Öffnen am Spawn" : "";
    }

    private List<JewelStoreService.Item> all(String cat, List<String> known) {
        List<JewelStoreService.Item> all = plugin.jewelStore().items(ModeService.SKYBLOCK, cat);
        Set<String> ids = new HashSet<>();
        for (JewelStoreService.Item i : all) ids.add(i.id());
        onlyKnown("jewelshop.skyblock.items." + cat, ids, known);
        return all;
    }

    private static JewelStoreService.Item find(List<JewelStoreService.Item> all, String id) {
        for (JewelStoreService.Item i : all) if (i.id().equals(id)) return i;
        return null;
    }

    @Override
    protected void fill(View v, State st, Player me, Player to) {
        if (v.page == Page.RANKS) ranks(v, to);
        if (v.page == Page.CRATES) crates(v, st);
    }

    private void ranks(View v, Player to) {
        List<JewelStoreService.Item> all = all("ranks", RANKS);
        int have = ownedRank(to, RANKS);
        for (int i = 0; i < 4; i++) {
            JewelStoreService.Item r = find(all, RANKS.get(i));
            if (r == null) {
                v.items.add(null);
                continue;
            }
            Item it = new Item("rank:" + r.id());
            it.art = r.id();
            it.name = r.name();
            it.rgb = SMP_RANK_RGB[i];
            it.lines = List.of(r.lore());
            price(it, Math.max(0, r.price()), null);
            if (i <= have) it.note = i < have ? "Enthalten" : v.gift != null ? "Im Besitz" : "Dein Rang";
            v.items.add(it);
        }
    }

    private void crates(View v, State st) {
        List<JewelStoreService.Item> all = all("keys", CRATES);
        List<Item> items = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < CRATES.size(); i++) {
            String id = CRATES.get(i);
            JewelStoreService.Item r = find(all, id);
            boolean pack = id.equals("paket");
            labels.add(r == null ? id : shortName(r.name()));
            if (r == null) {
                items.add(null);
                continue;
            }
            int n = quantity(st, i);
            Item it = new Item("crate:" + id);
            it.art = pack ? "art_kiste_holz" : keyArt(id);
            it.name = pack ? labels.get(i) : labels.get(i) + "-Key";
            it.rgb = pack ? keyColor("insel") : keyColor(id);
            it.keys = keys(r.command(), n);
            StringBuilder what = new StringBuilder();
            for (Count k : it.keys) what.append(what.isEmpty() ? "" : " · ").append(k.amount()).append("× ").append(k.label());
            it.lines = List.of(pack ? what.toString() : r.lore());
            price(it, Math.max(0, r.price()), n, null);
            items.add(it);
        }
        rack(v, st, items, labels, new boolean[]{false, false, true});
    }

    /** Schlüssel aus den Befehlen "keys give %player% <Art> <Anzahl> [Modus]", mehrere mit | getrennt; Anzahl mal n. */
    private List<Count> keys(String command, int n) {
        List<Count> out = new ArrayList<>();
        for (String part : command.split("\\|")) {
            String[] w = part.trim().split("\\s+");
            try {
                if (w.length < 5 || !w[0].equalsIgnoreCase("keys") || !w[1].equalsIgnoreCase("give")) return List.of();
                out.add(count(w[3].toLowerCase(Locale.ROOT), null, Integer.parseInt(w[4]) * n));
            } catch (NumberFormatException e) {
                return List.of();
            }
        }
        return out;
    }

    @Override
    protected String deliver(Player me, Player to, Page page, Item it) {
        String key = it.id.substring(it.id.indexOf(':') + 1);
        return switch (page) {
            case RANKS -> {
                JewelStoreService.Item r = find(plugin.jewelStore().items(ModeService.SKYBLOCK, "ranks"), key);
                yield payCommands(me, to, it, r == null ? List.of() : List.of(r.command().split("\\|")));
            }
            case CRATES -> payKeys(me, to, it);
            default -> "Dieses Angebot gibt es nicht.";
        };
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        forget(e.getPlayer().getUniqueId());
    }
}
