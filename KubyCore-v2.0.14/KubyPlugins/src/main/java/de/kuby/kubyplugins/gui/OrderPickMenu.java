package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.casino.CasinoInput;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.util.SmallCaps;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Neue Order (Luca 23.12.2026, statt nur /orders add): Item aus der Liste wählen oder suchen, dann Menge und Preis eintippen. */
public final class OrderPickMenu extends ListMenu<Material> {

    /**
     * Lässt sich das Item überhaupt liefern? Geliefert werden nur unveränderte Items: ein Trank, Buch oder Kopf ohne Inhalt
     * kommt im Spiel nicht vor. Dazu fehlt, was es nur im Kreativmodus oder mit Befehlen gibt.
     */
    private static final Set<String> NEVER = Set.of("AIR", "BARRIER", "LIGHT", "BEDROCK", "JIGSAW", "DEBUG_STICK", "STRUCTURE_BLOCK",
            "STRUCTURE_VOID", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK", "COMMAND_BLOCK_MINECART", "TEST_BLOCK",
            "TEST_INSTANCE_BLOCK", "KNOWLEDGE_BOOK", "END_PORTAL_FRAME", "SPAWNER", "TRIAL_SPAWNER", "VAULT", "REINFORCED_DEEPSLATE",
            "BUDDING_AMETHYST", "FARMLAND", "DIRT_PATH", "PETRIFIED_OAK_SLAB", "FROGSPAWN", "POTION", "SPLASH_POTION", "LINGERING_POTION",
            "TIPPED_ARROW", "ENCHANTED_BOOK", "WRITTEN_BOOK", "FILLED_MAP", "PLAYER_HEAD", "SUSPICIOUS_STEW", "FIREWORK_STAR", "BUNDLE");

    private static List<Material> all;

    static synchronized List<Material> materials() {
        if (all == null) {
            List<Material> l = new ArrayList<>();
            for (Material m : Material.values()) {
                if (m.isLegacy() || !m.isItem() || NEVER.contains(m.name()) || m.name().endsWith("_SPAWN_EGG") || m.name().startsWith("INFESTED_")) continue;
                l.add(m);
            }
            all = List.copyOf(l);
        }
        return all;
    }

    public OrderPickMenu(KubyPlugins plugin) {
        super(plugin, SmallCaps.of("Neue Order"), "orders");
    }

    @Override
    protected List<Material> entries(Player p) {
        if (search.isEmpty()) return materials();
        List<Material> out = new ArrayList<>();
        for (Material m : materials()) if (matches(search, ExtraScreens.prettyItem(m), m.name())) out.add(m);
        return out;
    }

    @Override
    protected ItemStack icon(Player p, Material m) {
        return Items.make(m, "<gold>" + name(m), List.of("<green>Klick: dieses Item bestellen"));
    }

    @Override
    protected List<String> sorts() {
        return List.of();
    }

    @Override
    protected String[] empty() {
        return new String[]{"Nichts gefunden", "Such nach einem Item"};
    }

    @Override
    protected void extras(Player p) {
        button(BAR + 8, "nein", Material.BARRIER, "<red>Abbrechen", List.of("<gray>Zurück zu den Orders"), () -> new OrdersMenu(plugin).open(p));
    }

    @Override
    protected void click(Player p, Material m) {
        ask(p, m, "", "");
    }

    private void ask(Player p, Material m, String amount, String price) {
        TextInput.ask(p, "Neue Order", List.of("<gray>Du bestellst: <white>" + name(m),
                        "<dark_gray>Der Gesamtpreis wird gleich abgebucht, beim", "<dark_gray>Abbrechen der Order bekommst du ihn zurück."),
                List.of(new TextInput.Field("Menge (1 bis 2304)", 10, amount), new TextInput.Field("Preis pro Stück", 12, price)), "Aufgeben",
                (pl, in) -> {
                    long n = CasinoInput.parse(in.get(0)), each = CasinoInput.parse(in.get(1));
                    String err = n < 0 || each < 0 ? "Menge und Preis müssen Zahlen sein." : OrdersMenu.create(plugin, pl, m, n, each);
                    if (err != null) {
                        fail(plugin, pl, err);
                        ask(pl, m, in.get(0), in.get(1));     // die Eingaben bleiben stehen
                        return;
                    }
                    Sfx.play(plugin, pl, Sfx.Kind.SUCCESS);
                    new OrdersMenu(plugin).open(pl);
                }, this::open);
    }
}
