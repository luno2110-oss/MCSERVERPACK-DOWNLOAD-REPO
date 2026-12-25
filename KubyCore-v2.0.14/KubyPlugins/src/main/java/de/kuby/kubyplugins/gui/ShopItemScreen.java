package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.gui.ItemShopPages.Ask;
import de.kuby.kubyplugins.gui.ItemShopPages.Card;
import de.kuby.kubyplugins.gui.ItemShopPages.Note;
import de.kuby.kubyplugins.gui.ItemShopPages.State;
import de.kuby.kubyplugins.gui.ItemShopPages.View;
import de.kuby.kubyplugins.service.ShopService;
import de.kuby.kubyplugins.service.TradingService;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.ItemNames;
import de.kuby.kubyplugins.ui.JewelUi;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ablauf des Itemshops im SMP (Bilder: {@link ItemShopPages}): Übersicht, Bereiche, Daily Shop, Wochenende, Suche. Gekauft wird
 * mit einem Klick, das Item liegt danach in der Abholbox und die Meldung steht gut zwei Sekunden im Kopf. Vor dem Wieder-Aufnehmen
 * eines Artikels und vor einem Neuwurf kommt eine Rückfrage. Ohne Pack: ShopSectionMenu (Truhe).
 */
public final class ShopItemScreen {

    private static final int HEIGHT = 288;
    /** So lange steht eine Meldung im Kopf (Ticks). */
    private static final long NOTE_TICKS = 50;

    /** Eine Seite des Shops; from: Seite, zu der Zurück aus der Suche führt (null: Übersicht). */
    private record Place(String page, int no, String query, Place from) {}

    private final KubyPlugins plugin;

    public ShopItemScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    // =================================================================================================================
    // Öffnen
    // =================================================================================================================

    /** Übersicht (nur mit Pack, sonst öffnet TradeScreens die Truhe). */
    public void home(Player p) {
        show(p, new Place(ItemShopPages.HOME, 0, "", null), null, null);
    }

    /** Bereich öffnen (blocks, food, redstone, deco, weekend, daily). */
    public void open(Player p, String sec, int page) {
        show(p, new Place(sec, page, "", null), null, null);
    }

    /** Suchergebnisse. */
    public void search(Player p, String query) {
        show(p, new Place(ItemShopPages.SEARCH, 0, query, null), null, null);
    }

    private List<ShopService.Item> items(Player p, Place at) {
        return switch (at.page()) {
            case ItemShopPages.HOME -> List.of();
            case ItemShopPages.SEARCH -> plugin.shop().search(at.query());
            case ShopService.WEEKEND -> plugin.shop().weekendPicks(p.getUniqueId());
            case ShopService.DAILY -> plugin.shop().dailyItems(p.getUniqueId());
            default -> plugin.shop().items(at.page());
        };
    }

    private void show(Player p, Place at, Note note, Ask ask) {
        if (!plugin.shop().openFor(p)) {        // Fenster noch aus einem anderen Modus offen
            UiDialog.close(p);
            Msg.send(p, "<red>" + ShopService.CLOSED);
            return;
        }
        List<ShopService.Item> list = items(p, at);
        if (!plugin.uiPack().active(p)) {
            if (at.page().equals(ItemShopPages.HOME)) new ShopMenu(plugin).open(p);
            else new ShopSectionMenu(plugin, ShopService.TITLES.getOrDefault(at.page(), "Suche"), at.page(), list, at.no()).open(p);
            return;
        }
        UiDialog.show(p, I18n.as(p, () -> {
            Canvas c = ItemShopPages.canvas(view(p, at, list, note, ask), actions(at));
            c.onReturn(q -> show(q, at, null, null));
            return c;
        }), HEIGHT);
        if (note == null) return;
        long gen = UiDialog.generation(p);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && UiDialog.generation(p) == gen) UiDialog.silently(() -> show(p, at, null, null));
        }, NOTE_TICKS);
    }

    private View view(Player p, Place at, List<ShopService.Item> list, Note note, Ask ask) {
        UUID id = p.getUniqueId();
        View v = new View();
        v.page = at.page();
        v.query = at.query();
        v.coins = plugin.economy().balance(id);
        v.jewels = plugin.jewels().balance(id);
        v.box = plugin.abholbox().size(id);
        v.note = note;
        v.ask = ask;
        v.motions = Canvas.motions(p);
        v.admin = p.hasPermission("kuby.admin");
        v.offers = plugin.shop().weekendPicks(id).size();
        v.rerolls = plugin.shop().rerollsLeft(id);
        v.rerollCost = plugin.shop().rerollCost();
        for (int i = 0; i < 4; i++) v.counts[i] = plugin.shop().items(ShopService.SECTIONS.get(i)).size();
        v.total = list.size();
        int per = ItemShopPages.perPage(at.page());
        v.pages = Math.max(1, (list.size() + per - 1) / per);
        v.pageNo = Math.max(0, Math.min(at.no(), v.pages - 1));
        v.cards = new ArrayList<>();
        for (int i = v.pageNo * per; i < Math.min(list.size(), (v.pageNo + 1) * per); i++) v.cards.add(card(id, at, list.get(i), v));
        return v;
    }

    private static boolean special(String page) {
        return ShopService.WEEKEND.equals(page) || ShopService.DAILY.equals(page);
    }

    /** Anzeigename; auf Englisch entsteht er aus der Material-ID (OAK_PLANKS → Oak Planks), eigene Items behalten ihren Namen. */
    private static String name(ShopService.Item it, boolean english) {
        if (it.name() != null) return PlainTextComponentSerializer.plainText().serialize(Msg.parse(it.name()));
        return english ? ItemNames.en(it.material()) : ItemNames.de(it.material());
    }

    private long price(String page, ShopService.Item it) {
        return special(page) ? it.price() : plugin.investments().priceOf(it);
    }

    private long reactivateCost(ShopService.Item it) {
        return it.price() * plugin.getConfig().getLong("economy.reactivate-multiplier", 10);
    }

    private Card card(UUID id, Place at, ShopService.Item it, View v) {
        String page = at.page();
        boolean daily = ShopService.DAILY.equals(page), special = special(page);
        boolean active = special || plugin.investments().isActive(it.id());
        boolean bought = daily ? plugin.shop().dailyBoughtBy(id, it.id()) : special && plugin.shop().isBought(id, it.id());
        long price = active ? price(page, it) : reactivateCost(it), missing = Math.max(0, price - (daily ? v.jewels : v.coins));
        State st = bought ? State.BOUGHT : !active ? State.OFF : missing == 0 ? State.BUY : State.MISSING;
        double trend = Double.NaN;
        if (!special && plugin.trading() != null) {
            TradingService.Ticker t = plugin.trading().ticker(it.id());
            if (t != null) trend = plugin.trading().change24(t);
        }
        String name = name(it, I18n.english(id)), cost = Msg.coins(price) + (daily ? " Juwelen" : " $");
        String tip = switch (st) {
            case BOUGHT -> "Bereits gekauft · " + I18n.ctx(name);
            case OFF -> "Vom Markt genommen · Für " + cost + " wieder aufnehmen";
            default -> (special ? "" : "Nr. " + plugin.shop().slotNumber(it.id()) + " · ") + it.amount() + "× " + I18n.ctx(name) + " · " + cost;
        };
        String art = it.special() != null ? it.special() : it.material().name();
        return new Card(art, it.material(), name, it.amount(), trend, price, missing, st, tip, p -> click(p, at, it, st, price));
    }

    // =================================================================================================================
    // Klicks
    // =================================================================================================================

    private Consumer<Player> go(Sfx.Kind sound, Consumer<Player> todo) {
        return p -> {
            Sfx.play(plugin, p, sound);
            todo.accept(p);
        };
    }

    private ItemShopPages.Actions actions(Place at) {
        return new ItemShopPages.Actions() {
            public Consumer<Player> open(String page) {
                return go(Sfx.Kind.CLICK, p -> ShopItemScreen.this.open(p, page, 0));
            }

            public Consumer<Player> turn(int page) {
                return go(Sfx.Kind.TICK, p -> show(p, new Place(at.page(), page, at.query(), at.from()), null, null));
            }

            public Consumer<Player> back() {
                return go(Sfx.Kind.CLICK, p -> {
                    if (at.from() != null) show(p, at.from(), null, null);
                    else home(p);
                });
            }

            public Consumer<Player> close() {
                return UiDialog::close;
            }

            public Consumer<Player> search() {
                return go(Sfx.Kind.CLICK, p -> ask(p, at));
            }

            public Consumer<Player> box() {
                return go(Sfx.Kind.CLICK, p -> new AbholboxMenu(plugin).open(p));
            }

            public Consumer<Player> sell() {
                return go(Sfx.Kind.CLICK, p -> SellMenu.open(plugin, p));
            }

            public Consumer<Player> market() {
                return go(Sfx.Kind.CLICK, p -> new ExtraScreens(plugin).investments(p));
            }

            public Consumer<Player> edit() {
                return go(Sfx.Kind.CLICK, p -> new ShopEditorMenu(plugin).open(p));
            }

            public Consumer<Player> reroll() {
                return go(Sfx.Kind.CLICK, p -> show(p, at, null, new Ask(null, "Neu würfeln?", "Alle Angebote wechseln.",
                        Msg.coins(plugin.shop().rerollCost()) + " Juwelen zahlen", q -> ShopItemScreen.this.reroll(q, at))));
            }
        };
    }

    /** Dialogfenster können Text nur in einem eigenen Eingabefenster abfragen. */
    private void ask(Player p, Place at) {
        Place from = at.page().equals(ItemShopPages.SEARCH) ? at.from() : at.page().equals(ItemShopPages.HOME) ? null : at;
        DialogBase base = DialogBase.builder(Msg.parse("<#FFDD69><b>Artikel suchen"))
                .canCloseWithEscape(true)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .inputs(List.of(DialogInput.text("name", Msg.parse("<gray>Name, Material oder Nummer")).width(220)
                        .maxLength(60).initial(at.query()).build()))
                .build();
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        ActionButton yes = ActionButton.create(Msg.parse("<green><b>Suchen</b>"), null, 120, DialogAction.customClick((response, audience) -> {
            String text = response.getText("name");
            if (audience instanceof Player pl)
                show(pl, new Place(ItemShopPages.SEARCH, 0, text == null ? "" : text.trim(), from), null, null);
        }, once));
        ActionButton no = ActionButton.create(Msg.parse("<gray>Abbrechen"), null, 100, DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) show(pl, at, null, null);
        }, once));
        UiDialog.open(p, Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(yes, no))));
    }

    private void click(Player p, Place at, ShopService.Item it, State seen, long price) {
        boolean special = special(at.page()), active = special || plugin.investments().isActive(it.id());
        boolean en = I18n.english(p);
        // Der Kurs kann sich ändern, während das Fenster offen steht: nie zu einem anderen Preis kaufen als auf der Karte
        long now = active ? price(at.page(), it) : reactivateCost(it);
        if (active == (seen == State.OFF) || now > price) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            show(p, at, new Note("Der Preis hat sich gerade geändert", "Preis hat sich geändert", JewelUi.RED, null), null);
            return;
        }
        if (active) {
            finish(p, at, purchase(plugin, p, at.page(), it), it.amount() + "× " + name(it, en) + " in der Abholbox", "Liegt jetzt in der Abholbox", "ankunft");
            return;
        }
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        Card k = new Card(it.special() != null ? it.special() : it.material().name(), it.material(), name(it, en), it.amount(), Double.NaN, price, 0,
                State.OFF, "", null);
        show(p, at, null, new Ask(k, "Wieder aufnehmen?", name(it, en) + " · Kein Artikelkauf", Msg.coins(price) + " $ zahlen", q -> {
            if (plugin.investments().isActive(it.id())) show(q, at, new Note(name(it, en) + " ist wieder im Shop", "Wieder im Shop", JewelUi.GREEN, null), null);
            else finish(q, at, purchase(plugin, q, at.page(), it), name(it, en) + " ist wieder im Shop", "Wieder im Shop", null);
        }));
    }

    private void reroll(Player p, Place at) {
        String err = plugin.shop().reroll(p);
        int left = plugin.shop().rerollsLeft(p.getUniqueId());
        finish(p, at, err, "Neue Auswahl · Noch " + left + (left == 1 ? " Neuwurf" : " Neuwürfe"), "Neue Auswahl", "neuwurf");
    }

    /** Ergebnis in den Kopf; ein Fehler steht zusätzlich ganz im Chat, weil er im Kopf gekürzt sein kann. */
    private void finish(Player p, Place at, String err, String ok, String brief, String scene) {
        Sfx.play(plugin, p, err != null ? Sfx.Kind.ERROR : "neuwurf".equals(scene) ? Sfx.Kind.SUCCESS : Sfx.Kind.COIN);
        if (err != null) Msg.send(p, "<red>" + err);
        String text = err == null ? ok : err.startsWith("Die Abholbox ist voll") ? "Abholbox voll · Nichts abgebucht" : err;
        show(p, at, new Note(text, err != null ? "Hat nicht geklappt, siehe Chat" : brief, err != null ? JewelUi.RED : "neuwurf".equals(scene) ? JewelUi.VIOLET : JewelUi.GREEN, err == null ? scene : null), null);
    }

    /**
     * Kauf eines Shop-Items (auch für die Truhe ohne Pack): bezahlen ($ oder im Daily Shop Juwelen), in die Abholbox
     * legen, Wochenende und Daily nur einmal. Vom Markt genommene Items werden stattdessen wieder aufgenommen.
     * Gibt die Fehlermeldung zurück oder null.
     */
    public static String purchase(KubyPlugins plugin, Player p, String sec, ShopService.Item it) {
        UUID id = p.getUniqueId();
        boolean wk = ShopService.WEEKEND.equals(sec), dl = ShopService.DAILY.equals(sec);
        if (!plugin.shop().openFor(p)) return ShopService.CLOSED;   // Fenster noch aus einem anderen Modus offen
        if (!plugin.shop().buyable(it)) return "Dieses Item kann man im Shop nicht kaufen.";
        if (!wk && !dl && !plugin.investments().isActive(it.id())) return plugin.investments().reactivate(id, it);
        long price = wk || dl ? it.price() : plugin.investments().priceOf(it);
        if (wk && plugin.shop().isBought(id, it.id())) return "Dieses Angebot hast du schon gekauft.";
        if (dl && plugin.shop().dailyBoughtBy(id, it.id())) return "Dieses Angebot hast du heute schon gekauft.";
        boolean paid = dl ? plugin.jewels().take(id, price) : plugin.economy().withdraw(id, price);
        if (!paid) return dl ? "Du brauchst " + Msg.coins(price) + " Juwelen." : "Nicht genug $ (" + Msg.coins(price) + " $).";
        // OP-Werkzeuge (Bohrer, Sell-Äxte …) kommen als echtes Werkzeug mit Fähigkeit in die Abholbox
        ItemStack stack = it.special() != null && plugin.tools() != null ? plugin.tools().create(it.special(), it.amount()) : null;
        if (stack == null) stack = new ItemStack(it.material(), it.amount());
        int stacks = (stack.getAmount() + Math.max(1, stack.getMaxStackSize()) - 1) / Math.max(1, stack.getMaxStackSize());
        if (!plugin.abholbox().hasRoom(id, stacks)) {
            if (dl) plugin.jewels().add(id, price);
            else plugin.economy().deposit(id, price);
            return "Die Abholbox ist voll. Hol Items ab oder schalte eine Seite frei (XP oder Juwelen).";
        }
        plugin.abholbox().add(id, stack);
        if (wk) plugin.shop().markBought(id, it.id());
        if (!wk && !dl) plugin.investments().recordSale(it.id(), it.amount(), price);
        if (dl) plugin.shop().markDailyBought(id, it.id());
        return null;
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    private static final ItemShopPages.Actions NONE = new ItemShopPages.Actions() {
        private final Consumer<Player> no = p -> { };

        public Consumer<Player> open(String page) { return no; }
        public Consumer<Player> turn(int page) { return no; }
        public Consumer<Player> back() { return no; }
        public Consumer<Player> close() { return no; }
        public Consumer<Player> search() { return no; }
        public Consumer<Player> box() { return no; }
        public Consumer<Player> sell() { return no; }
        public Consumer<Player> market() { return no; }
        public Consumer<Player> reroll() { return no; }
        public Consumer<Player> edit() { return no; }
    };

    /** Seite mit erfundenen, möglichst breiten Werten. */
    private static View sample(String page, boolean rich) {
        View v = new View();
        v.page = page;
        v.coins = rich ? 999_999_999_999L : 0;
        v.jewels = rich ? 9_999_999 : 0;
        v.box = rich ? 225 : 0;
        v.motions = v.admin = rich;
        v.counts = new int[]{222, 38, 35, 1730};
        v.rerolls = rich ? 3 : 0;
        v.rerollCost = 50;
        v.query = rich ? "Schwarzeichenholz" : "";
        v.total = 222;
        v.pages = rich ? 28 : 1;
        v.pageNo = rich ? 9 : 0;
        Object[][] in = {{"SPRUCE_PLANKS", "Fichtenholzbretter"}, {"ENCHANTED_GOLDEN_APPLE", "Verzauberter Goldener Apfel"},
                {"bohrer3", "3x3-Bohrer"}, {"NETHERITE_SWORD", "Netheritschwert"}, {"STRIPPED_DARK_OAK_LOG", "Entrindeter Schwarzeichenstamm"},
                {"POLISHED_BLACKSTONE_BRICKS", "Polierte Schwarzsteinziegel"}, {"GLASS", "Glas"}, {"WHITE_BED", "Unheilvoller Prüfungsschlüssel"}};
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < ItemShopPages.perPage(page); i++) {
            Material m = Material.matchMaterial((String) in[i][0]);
            cards.add(new Card((String) in[i][0], m == null ? Material.DIAMOND_PICKAXE : m, (String) in[i][1], i % 2 == 0 ? 64 : 1,
                    new double[]{2.4, -1.7, 0, 12.3, -99.9, 250, Double.NaN, -0.8}[i], rich ? 999_999_999L : 300, rich ? 0 : 999_999_999L,
                    rich ? State.values()[i % (special(page) ? 3 : 4)] : State.MISSING, "64× " + in[i][1], p -> { }));
        }
        v.cards = cards;
        return v;
    }

    public static void samples(BiConsumer<String, Supplier<Canvas>> reg) {
        List<String> pages = new ArrayList<>(ShopService.SECTIONS);
        pages.add(ItemShopPages.HOME);
        pages.add(ItemShopPages.SEARCH);
        for (String page : pages) {
            for (boolean rich : new boolean[]{true, false})
                reg.accept("Itemshop " + page + (rich ? " voll" : " arm"), () -> ItemShopPages.canvas(sample(page, rich), NONE));
            if (page.equals(ItemShopPages.HOME)) continue;
            reg.accept("Itemshop " + page + " Meldung", () -> {
                View v = sample(page, true);
                v.note = new Note("64× Entrindeter Schwarzeichenstamm in der Abholbox", "Liegt jetzt in der Abholbox", JewelUi.GREEN, page.equals(ShopService.WEEKEND) ? "neuwurf" : "ankunft");
                return ItemShopPages.canvas(v, NONE);
            });
            reg.accept("Itemshop " + page + " leer", () -> {
                View v = sample(page, false);
                v.cards = List.of();
                v.total = 0;
                return ItemShopPages.canvas(v, NONE);
            });
            if (page.equals(ShopService.DAILY)) continue;
            reg.accept("Itemshop " + page + " Rückfrage", () -> {
                View v = sample(page, true);
                boolean wk = page.equals(ShopService.WEEKEND);
                v.ask = new Ask(wk ? null : v.cards.get(4), wk ? "Neu würfeln?" : "Wieder aufnehmen?", wk ? "Alle Angebote wechseln."
                        : "Entrindeter Schwarzeichenstamm · Kein Artikelkauf", wk ? "50 Juwelen zahlen" : "999.999.999 $ zahlen", p -> { });
                return ItemShopPages.canvas(v, NONE);
            });
        }
    }

    /** Selbsttest: liegt auf jeder Seite alles in der richtigen Reihenfolge, auch auf Englisch? Fehlerbeschreibung oder null. */
    public static String checkLayers() {
        List<String> bad = new ArrayList<>();
        samples((name, canvas) -> {
            for (boolean en : new boolean[]{false, true}) {
                if (bad.size() > 5) return;
                try {
                    List<String> c = en ? I18n.english(canvas).covered() : canvas.get().covered();
                    if (!c.isEmpty()) bad.add(name + (en ? " (en): " : ": ") + c.get(0));
                } catch (RuntimeException e) {
                    bad.add(name + (en ? " (en): " : ": ") + e.getMessage());
                }
            }
        });
        return bad.isEmpty() ? null : String.join(" | ", bad);
    }
}
