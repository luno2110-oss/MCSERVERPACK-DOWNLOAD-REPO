package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Truhe mit einer langen Liste (Markt, Orders, Item-Auswahl; Luca 23.12.2026): vier Reihen Einträge, eine freie Reihe und
 * unten die Leiste mit Aktualisieren, Suchen, Sortieren und Blättern. Blättern und Sortieren bauen den Inhalt im offenen
 * Fenster neu, der Mauszeiger bleibt also stehen.
 */
abstract class ListMenu<T> extends GuiMenu {

    static final int PER = 36, BAR = 45;

    private final String window;
    protected int page;
    protected int sort;
    protected String search = "";
    /** Bis dahin werden Klicks auf Einträge überhört: nach dem Kauf rückt der nächste Eintrag unter den Mauszeiger. */
    private long lockedUntil;

    ListMenu(KubyPlugins plugin, String title, String window) {
        super(plugin, Msg.parse("<dark_gray>" + title), 6);
        this.window = window;
    }

    @Override
    protected String window() {
        return window;
    }

    /** Alle Einträge, schon gefiltert und sortiert. */
    protected abstract List<T> entries(Player p);

    protected abstract ItemStack icon(Player p, T entry);

    protected abstract void click(Player p, T entry);

    /** Namen der Sortierungen; leer = kein Sortier-Knopf. */
    protected abstract List<String> sorts();

    /** Hinweis in der Mitte, wenn die Liste leer ist: Überschrift und eine Zeile Erklärung. */
    protected abstract String[] empty();

    /** Knöpfe rechts in der Leiste (Plätze 51 bis 53). */
    protected abstract void extras(Player p);

    /** Seiten für so viele Einträge, mindestens eine. */
    static int pages(int entries, int per) {
        return Math.max(1, (entries + per - 1) / per);
    }

    /** Kommt der Suchtext in einem der Texte vor? Groß und klein ist gleich, mehrere Wörter müssen alle vorkommen. */
    static boolean matches(String search, String... texts) {
        String all = String.join(" ", texts).toLowerCase(Locale.ROOT).replace('_', ' ');
        for (String w : search.toLowerCase(Locale.ROOT).replace('_', ' ').trim().split("\\s+")) if (!all.contains(w)) return false;
        return true;
    }

    /** Item-Name als MiniMessage: der Client setzt ihn in seiner eigenen Sprache ein. */
    static String name(Material m) {
        return "<lang:" + m.translationKey() + ">";
    }

    /** Alles, wonach man ein Item suchen kann: eigener Name, deutscher und englischer Name, Verzauberungen. */
    static String searchText(ItemStack it) {
        StringBuilder b = new StringBuilder(TradeScreens.plainName(it)).append(' ')
                .append(ExtraScreens.prettyItem(it.getType())).append(' ').append(it.getType().name());
        java.util.Set<org.bukkit.enchantments.Enchantment> ench = new java.util.HashSet<>(it.getEnchantments().keySet());
        if (it.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta m) ench.addAll(m.getStoredEnchants().keySet());
        for (org.bukkit.enchantments.Enchantment e : ench) b.append(' ').append(e.getKey().getKey());
        return b.toString();
    }

    @Override
    protected void build(Player p) {
        List<T> all = entries(p);
        int pages = pages(all.size(), PER);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER && page * PER + i < all.size(); i++) {
            T entry = all.get(page * PER + i);
            set(i, icon(p, entry), e -> {
                if (System.currentTimeMillis() < lockedUntil) return;
                click(p, entry);
            });
        }
        if (all.isEmpty()) {
            String[] hint = empty();
            set(13, Items.button(styled(), "hilfe", Material.BARRIER, "<gray>" + hint[0], List.of("<gray>" + (search.isEmpty() ? hint[1]
                    : "Rechtsklick auf Suchen zeigt wieder alle"))), null);
        }

        String count = "<gray>Seite <white>" + (page + 1) + " <gray>von <white>" + pages;
        button(BAR, "neu", Material.SUNFLOWER, "<aqua>Aktualisieren", List.of("<gray>Einträge: <white>" + all.size(), count),
                () -> refresh(p));
        boolean on = !search.isEmpty();
        set(BAR + 1, Items.glow(Items.button(styled(), "suche", Material.SPYGLASS, "<yellow>Suchen", on
                ? List.of("<gray>Gesucht: <white>" + Msg.escape(search), "<yellow>Linksklick: neu suchen", "<yellow>Rechtsklick: Suche löschen")
                : List.of("<gray>Nach Namen suchen")), on), e -> {
            if (on && e.isRightClick()) {
                search = "";
                page = 0;
                refresh(p);
            } else {
                TextInput.ask(p, "Suchen", List.of("<gray>Wonach suchst du?"), List.of(new TextInput.Field("Suche", 32, "")), "Suchen",
                        (pl, in) -> {
                            search = in.getFirst();
                            page = 0;
                            open(pl);
                        }, this::open);
            }
        });
        List<String> sorts = sorts();
        if (!sorts.isEmpty()) {
            List<String> lore = new ArrayList<>();
            for (int i = 0; i < sorts.size(); i++) lore.add((i == sort ? "<gold>▶ <white>" : "<dark_gray>  ") + sorts.get(i));
            lore.add("<yellow>Klick: weiter, Rechtsklick: zurück");
            set(BAR + 2, Items.button(styled(), "filter", Material.HOPPER, "<gold>Sortieren", lore), e -> {
                sort = Math.floorMod(sort + (e.isRightClick() ? -1 : 1), sorts.size());
                page = 0;
                refresh(p);
            });
        }
        if (page > 0) button(BAR + 3, "links", Material.ARROW, "<gold>Vorherige Seite", List.of(count), () -> turn(p, -1));
        if (page + 1 < pages) button(BAR + 5, "rechts", Material.ARROW, "<gold>Nächste Seite", List.of(count), () -> turn(p, 1));
        // ohne Pack (und auf Bedrock, dort führt ESC nicht zurück) bleibt der Pfeil zum Menü
        if (!styled()) addBack(p);
        extras(p);
    }

    private void turn(Player p, int step) {
        page += step;
        refresh(p);
    }

    /** Knopf in der Leiste. */
    protected final void button(int slot, String symbol, Material fallback, String name, List<String> lore, Runnable click) {
        set(slot, Items.button(styled(), symbol, fallback, name, lore), e -> click.run());
    }

    /** Nach einem Kauf oder einer Lieferung: Liste neu, ein Doppelklick trifft nicht gleich den nächsten Eintrag. */
    protected final void done(Player p) {
        lockedUntil = System.currentTimeMillis() + 400;
        refresh(p);
    }

    protected static void fail(KubyPlugins plugin, Player p, String text) {
        Msg.send(p, "<red>" + text);
        Sfx.play(plugin, p, Sfx.Kind.ERROR);
    }
}
