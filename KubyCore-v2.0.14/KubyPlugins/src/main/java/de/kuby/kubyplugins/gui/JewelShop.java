package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.gui.JewelPages.Count;
import de.kuby.kubyplugins.gui.JewelPages.Item;
import de.kuby.kubyplugins.gui.JewelPages.Mode;
import de.kuby.kubyplugins.gui.JewelPages.Page;
import de.kuby.kubyplugins.gui.JewelPages.Receipt;
import de.kuby.kubyplugins.gui.JewelPages.StorePack;
import de.kuby.kubyplugins.gui.JewelPages.View;
import de.kuby.kubyplugins.service.ShopOffers;
import de.kuby.kubyplugins.service.ShopPricing;
import de.kuby.kubyplugins.ui.Canvas;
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
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ablauf des Juwelenshops für alle Modi: Seiten, Auswahl, Kauf in zwei Klicks (innerhalb von 8 Sekunden), Verschenken, Quittung.
 * Der Modus liefert die Artikel ({@link #fill}) und die Übergabe ({@link #give}). Jeder Klick rechnet die Seite neu; ändern sich
 * Preis, Menge, Empfänger, Besitz oder Aktion zwischen den Klicks, muss neu bestätigt werden.
 */
public abstract class JewelShop {

    private static final long ARM_MS = 8000;
    private static final int HEIGHT = 288;

    /** Farbe und Bild je Schlüssel-Art, wie im Entwurf. */
    private static final Map<String, Integer> KEY_RGB = Map.of("legendaer", JewelUi.GOLD, "episch", JewelUi.VIOLET, "kampf", 0xff7789,
            "kosmetik", 0xff9fe9, "selten", 0x81d9ff, "keyall", 0xfed64a, "insel", 0x68ffd1);
    private static final Map<String, String> KEY_ART = Map.of("legendaer", "keyleg", "episch", "keyepi", "kampf", "keywar", "kosmetik",
            "keycos", "selten", "keyrar", "keyall", "key_keyall", "insel", "art_key_farm");
    protected static final int[] SMP_RANK_RGB = {JewelUi.GOLD, JewelUi.AQUA, JewelUi.RED, 0xffad38};

    protected static final class State {
        Page page = Page.HOME, from = Page.HOME;
        int sel, quantity = 1;
        public int tab, pageNo;
        String armed = "", armedId = "";
        long armedAt;
        UUID gift;
        String giftName, error = "";
        Receipt receipt;

        void disarm() {
            armed = armedId = "";
        }
    }

    protected final KubyPlugins plugin;
    protected final Mode mode;
    /** Modus wie in ModeService. */
    protected final String modeId;
    private final Map<UUID, State> states = new HashMap<>();
    private final Set<String> warned = new HashSet<>();

    protected JewelShop(KubyPlugins plugin, Mode mode, String modeId) {
        this.plugin = plugin;
        this.mode = mode;
        this.modeId = modeId;
    }

    // =================================================================================================================
    // Vom Modus
    // =================================================================================================================

    /** Artikel der Seite. me, to: null im Selbsttest. */
    protected abstract void fill(View v, State st, Player me, Player to);

    /** Bezahlen ({@link #pay}) und übergeben. Fehlermeldung oder null. */
    protected abstract String deliver(Player me, Player to, Page page, Item it);

    protected Page allowed(Player p, Page page) {
        return page;
    }

    protected void extra(Player p) {
    }

    /** Hinweis hinter der Kaufmeldung im Chat. */
    protected String hint(Page page) {
        return "";
    }

    protected String storeUrl(Page page) {
        return plugin.getConfig().getString("jewels.store-url", "");
    }

    // =================================================================================================================
    // Öffnen
    // =================================================================================================================

    protected final State state(Player p) {
        return states.computeIfAbsent(p.getUniqueId(), k -> new State());
    }

    public void forget(UUID id) {
        states.remove(id);
    }

    public void open(Player p, Page page) {
        State st = state(p);
        st.receipt = null;
        if (page == Page.STORE && st.page != Page.STORE) st.from = st.page;
        if (page == Page.STORE && UiDialog.generation(p) == 0) st.from = Page.HOME;
        st.page = page;
        st.sel = st.tab = st.pageNo = 0;
        st.quantity = 1;
        st.error = "";
        st.disarm();
        show(p);
    }

    /** Alles, was gekauft wird, geht an target, bezahlt von p. */
    public void openGift(Player p, Player target) {
        State st = state(p);
        st.gift = target.getUniqueId();
        st.giftName = target.getName();
        open(p, Page.HOME);
    }

    protected final void show(Player p) {
        State st = state(p);
        recipient(p, st);
        st.page = allowed(p, st.page);
        if (System.currentTimeMillis() - st.armedAt > ARM_MS) st.disarm();
        UiDialog.show(p, I18n.as(p, () -> JewelPages.canvas(view(p, st), actions())), HEIGHT);
        if (st.armed.isEmpty()) return;
        // nach 8 Sekunden steht wieder „Kaufen“ da, wenn das Fenster noch dasselbe ist
        long gen = UiDialog.generation(p), at = st.armedAt;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && UiDialog.generation(p) == gen && st.armedAt == at) {
                st.disarm();
                show(p);
            }
        }, ARM_MS / 50 + 2);
    }

    /** Empfänger; ist der Beschenkte weg, endet das Geschenk (nie still für sich selbst weiterkaufen). */
    private Player recipient(Player p, State st) {
        if (st.gift == null) return p;
        Player other = Bukkit.getPlayer(st.gift);
        if (other != null) return other;
        Msg.send(p, "<red>" + st.giftName + " ist nicht mehr online. Das Geschenk ist beendet.");
        st.gift = null;
        st.giftName = null;
        st.disarm();
        return p;
    }

    private View view(Player p, State st) {
        View v = new View();
        v.jewels = plugin.jewels().balance(p.getUniqueId());
        v.gift = st.giftName;
        v.receipt = st.receipt;
        v.error = st.error;
        if (st.page == Page.GIFT) {
            for (Player o : Bukkit.getOnlinePlayers()) if (!o.equals(p) && p.canSee(o) && v.online.size() < 3) {
                if (v.online.isEmpty()) v.online = new ArrayList<>();
                v.online.add(o.getName());
            }
        }
        Player to = recipient(p, st);
        load(v, st, p, to);
        for (Item it : v.items) if (it != null && it.id.equals(st.armedId)) v.armed = it.id;
        return v;
    }

    private void load(View v, State st, Player me, Player to) {
        v.mode = mode;
        v.page = st.page;
        v.url = link(st.page);
        if (st.page == Page.STORE) v.store = storePacks();
        fill(v, st, me, to);
        for (Item it : v.items) if (it != null && it.price <= 0 && it.note.isEmpty()) it.note = "Nicht käuflich";
    }

    /** Nur echte Web-Adressen; sonst bleibt die Taste aus. */
    private String link(Page page) {
        String u = storeUrl(page).trim();
        try {
            java.net.URI x = java.net.URI.create(u);
            return ("https".equalsIgnoreCase(x.getScheme()) || "http".equalsIgnoreCase(x.getScheme())) && x.getHost() != null ? u : "";
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private List<StorePack> storePacks() {
        List<StorePack> out = new ArrayList<>();
        for (String raw : plugin.getConfig().getStringList("jewels.packages")) {
            String[] p = raw.split(";");
            try {
                if (p.length >= 3 && out.size() < 3) out.add(new StorePack(Long.parseLong(p[2].trim()), p[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    // =================================================================================================================
    // Klicks
    // =================================================================================================================

    private Consumer<Player> step(Sfx.Kind sound, BiConsumer<Player, State> todo) {
        return p -> {
            Sfx.play(plugin, p, sound);
            State st = state(p);
            st.disarm();
            todo.accept(p, st);
        };
    }

    private JewelPages.Actions actions() {
        return new JewelPages.Actions() {
            public Consumer<Player> page(Page page) {
                return step(Sfx.Kind.CLICK, (p, st) -> open(p, page));
            }

            public Consumer<Player> back() {
                return step(Sfx.Kind.CLICK, (p, st) -> open(p, st.from == Page.STORE ? Page.HOME : st.from));
            }

            public Consumer<Player> buy(String id) {
                return p -> click(p, id);
            }

            public Consumer<Player> cancel() {
                return step(Sfx.Kind.CLICK, (p, st) -> {
                    st.receipt = null;
                    show(p);
                });
            }

            public Consumer<Player> select(int slot) {
                return step(Sfx.Kind.TICK, (p, st) -> {
                    st.sel = slot;
                    st.quantity = 1;
                    show(p);
                });
            }

            public Consumer<Player> amount(int n) {
                return step(Sfx.Kind.TICK, (p, st) -> {
                    st.quantity = n;
                    show(p);
                });
            }

            public Consumer<Player> tab(int tab) {
                return step(Sfx.Kind.TICK, (p, st) -> {
                    st.tab = tab;
                    st.pageNo = 0;
                    show(p);
                });
            }

            public Consumer<Player> turn(int page) {
                return step(Sfx.Kind.TICK, (p, st) -> {
                    st.pageNo = page;
                    show(p);
                });
            }

            public Consumer<Player> gift() {
                return step(Sfx.Kind.CLICK, (p, st) -> {
                    boolean on = st.gift != null;
                    st.gift = null;
                    st.giftName = null;
                    open(p, on ? Page.HOME : Page.GIFT);
                });
            }

            public Consumer<Player> giftTo(String name) {
                return step(Sfx.Kind.CLICK, (p, st) -> pick(p, name));
            }

            public Consumer<Player> giftName() {
                return step(Sfx.Kind.CLICK, (p, st) -> askGift(p));
            }

            public Consumer<Player> extra() {
                return step(Sfx.Kind.CLICK, (p, st) -> JewelShop.this.extra(p));
            }
        };
    }

    private void pick(Player p, String name) {
        Player t = name == null || name.isBlank() ? null : Bukkit.getPlayerExact(name.trim());
        if (t != null && !t.equals(p) && p.canSee(t)) {
            openGift(p, t);
            return;
        }
        Sfx.play(plugin, p, Sfx.Kind.ERROR);
        State st = state(p);
        st.page = Page.GIFT;
        st.error = t != null && t.equals(p) ? "Du kannst dir selbst nichts schenken." : "Dieser Spieler ist gerade offline.";
        show(p);
    }

    /** Dialogfenster können Text nur in einem eigenen Eingabefenster abfragen. */
    private void askGift(Player p) {
        DialogBase base = DialogBase.builder(Msg.parse("<#6DE288><b>Verschenken"))
                .canCloseWithEscape(true)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .inputs(List.of(DialogInput.text("name", Msg.parse("<gray>Für wen? (Spieler online)")).width(220)
                        .maxLength(16).initial("").build()))
                .build();
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        ActionButton yes = ActionButton.create(Msg.parse("<green><b>Weiter</b>"), null, 120,
                DialogAction.customClick((response, audience) -> {
                    if (audience instanceof Player pl) pick(pl, response.getText("name"));
                }, once));
        ActionButton no = ActionButton.create(Msg.parse("<gray>Abbrechen"), null, 100,
                DialogAction.customClick((response, audience) -> {
                    if (audience instanceof Player pl) open(pl, Page.GIFT);
                }, once));
        UiDialog.open(p, Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(yes, no))));
    }

    // =================================================================================================================
    // Kaufen
    // =================================================================================================================

    private void click(Player p, String id) {
        State st = state(p);
        if (st.receipt != null) return;
        Player to = recipient(p, st);
        Page page = allowed(p, st.page);
        View v = view(p, st);
        Item it = null;
        for (Item x : v.items) if (x != null && x.id.equals(id)) it = x;
        if (it == null || page != st.page || !it.note.isEmpty()) {
            st.disarm();
            show(p);
            return;
        }
        if (v.jewels < it.price) {
            st.disarm();
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>Dir fehlen <white>" + Msg.coins(it.price - v.jewels) + "</white> Juwelen.");
            show(p);
            return;
        }
        String print = it.fingerprint() + '|' + to.getUniqueId();
        long now = System.currentTimeMillis();
        if (!print.equals(st.armed) || now - st.armedAt > ARM_MS) {
            st.armed = print;
            st.armedId = id;
            st.armedAt = now;
            Sfx.play(plugin, p, Sfx.Kind.TICK);
            show(p);
            return;
        }
        st.disarm();
        String err = buy(p, to, page, it, st);
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + err);
        }
        show(p);
    }

    private String buy(Player me, Player to, Page page, Item it, State st) {
        String err = deliver(me, to, page, it);
        if (err != null) return err;
        String extra = "";
        if (it.deal != null && it.deal.type() == ShopOffers.Type.EXTRA) {
            plugin.shopOffers().giveExtra(me, it.deal);
            extra = "+" + Msg.coins(it.deal.extraAmount()) + " " + it.deal.extraLabel(false);
        }
        boolean self = to.equals(me);
        st.receipt = new Receipt(it, self ? null : to.getName(), extra, info(me, page, it));
        plugin.getLogger().info("Juwelenshop (" + modeId + "): " + me.getName() + " kauft " + it.id + " x" + it.quantity + " für " + it.price
                + " Juwelen" + (self ? "" : ", Geschenk an " + to.getName()));
        Sfx.play(plugin, me, Sfx.Kind.SUCCESS_BIG);
        String what = Msg.escape(it.quantity > 1 ? it.quantity + "× " + it.name : it.name);
        if (self) {
            Msg.send(me, "<green>Gekauft: <white>" + what + " <gray>(" + Msg.coins(it.price) + " Juwelen)" + hint(page));
        } else {
            Msg.send(me, "<green>Du hast <white>" + to.getName() + "</white> " + what + " geschenkt <gray>(" + Msg.coins(it.price) + " Juwelen).");
            Msg.send(to, "<light_purple><b>Geschenk!</b> <white>" + me.getName() + " <gray>hat dir <white>" + what + " <gray>geschenkt." + hint(page));
            Sfx.play(plugin, to, Sfx.Kind.SUCCESS_BIG);
        }
        return null;
    }

    /** Zieht die Juwelen ab und übergibt; scheitert die Übergabe, kommen sie zurück. */
    protected final String pay(Player me, Item it, Runnable give) {
        if (!plugin.jewels().take(me.getUniqueId(), it.price)) return "Dir fehlen Juwelen.";
        try {
            give.run();
            return null;
        } catch (RuntimeException e) {
            plugin.jewels().add(me.getUniqueId(), it.price);
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Juwelenshop: Übergabe von " + it.id + " an " + me.getName() + " gescheitert", e);
            return "Das hat nicht geklappt, du hast deine Juwelen zurück.";
        }
    }

    private String info(Player me, Page page, Item it) {
        if (page == Page.PASS) {
            if (it.upgrade) return "Von Stufe " + it.level + " auf Stufe " + (it.level + it.amount);
            return "Premium freigeschaltet" + (it.amount > 0 ? " · +" + it.amount + " Stufen" : "");
        }
        if (page == Page.TOKENS) return Msg.coins(it.amount) + " Tokens";
        if (!it.keys.isEmpty()) {
            StringBuilder b = new StringBuilder();
            for (Count k : it.keys) b.append(b.isEmpty() ? "" : " · ").append(k.amount()).append("× ").append(k.label());
            return b.toString();
        }
        return "Guthaben · " + Msg.coins(plugin.jewels().balance(me.getUniqueId())) + " Juwelen";
    }

    // =================================================================================================================
    // Bausteine für die Modi
    // =================================================================================================================

    /** Abschnitt der config.yml; fehlt er in einer älteren Datei, gilt der aus dem Plugin. */
    protected final ConfigurationSection cfg(String path) {
        if (plugin.getConfig().get(path, null) instanceof ConfigurationSection cs) return cs;
        var defaults = plugin.getConfig().getDefaults();
        return defaults == null ? null : defaults.getConfigurationSection(path);
    }

    /** Die Bilder der Seite stehen fest: unbekannte Einträge der config.yml einmal in der Konsole melden. */
    protected final void onlyKnown(String path, Set<String> ids, List<String> known) {
        for (String id : ids) if (!known.contains(id) && warned.add(path + id))
            plugin.getLogger().warning("Juwelenshop: " + path + "." + id + " hat keinen Platz auf der Seite (vorgesehen: " + String.join(", ", known) + ")");
    }

    /** „Legendär Crate Schlüssel“, „Epic Crate-Key“ → „Legendär“, „Epic“. */
    protected static String shortName(String name) {
        String s = name.replaceAll("[ -](Crate[ -])?(Key|Keys|Schlüssel)$", "").replaceAll(" \\(.*\\)$", "").trim();
        return s.isEmpty() ? name : s;
    }

    protected static int keyColor(String key) {
        return KEY_RGB.getOrDefault(key, JewelUi.WHITE);
    }

    protected static String keyArt(String key) {
        return KEY_ART.getOrDefault(key, "art_kiste_holz");
    }

    protected final Count count(String key, String label, int amount) {
        var t = plugin.keys().type(key);
        String name = label != null ? shortName(label) : t == null ? key : t.name();
        return new Count(key, KEY_RGB.containsKey(key) ? key : "", name, keyColor(key), amount);
    }

    /** Inhalt eines Pakets: "Schlüssel-Art;Anzahl[;Name;Farbe]". */
    protected final List<Count> contents(ConfigurationSection r) {
        List<Count> out = new ArrayList<>();
        for (String raw : r.getStringList("contents")) {
            String[] p = raw.split(";");
            try {
                if (p.length >= 2) out.add(count(p[0].trim().toLowerCase(Locale.ROOT), p.length > 2 ? p[2].trim() : null, Integer.parseInt(p[1].trim())));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    /** Preis eines Schlüssel-Artikels: Staffel oder Aktion, je nachdem, was mehr spart. */
    protected final void price(Item it, long unit, int quantity, ShopOffers.Deal deal) {
        it.quantity = quantity;
        it.base = unit * quantity;
        it.tier = ShopPricing.percent(ShopPricing.tiers(plugin), quantity);
        it.sale = deal != null && deal.type() == ShopOffers.Type.DISCOUNT ? deal.percent() : 0;
        it.price = ShopPricing.total(it.base, Math.max(it.tier, it.sale));
        if (deal == null) return;
        boolean sale = deal.type() == ShopOffers.Type.DISCOUNT;
        if (sale && it.sale <= it.tier) return;                 // die Staffel spart mehr, kein Aktionsschild
        it.deal = deal;
        if (sale) it.badge = deal.percent() + " % Rabatt";
        else if (deal.type() == ShopOffers.Type.EXTRA) it.badge = "+" + Msg.coins(deal.extraAmount()) + " " + deal.extraLabel(false);
        else more(it, deal);
    }

    /** Aktion auf einen festen Preis (Ränge, Pakete, Pass). */
    protected final void price(Item it, long base, ShopOffers.Deal deal) {
        it.base = base;
        it.price = deal == null ? base : deal.price(base);
        if (deal == null) return;
        it.deal = deal;
        if (deal.type() == ShopOffers.Type.DISCOUNT) it.badge = deal.percent() + " % Rabatt";
        else if (deal.type() == ShopOffers.Type.EXTRA) it.badge = "+" + Msg.coins(deal.extraAmount()) + " " + deal.extraLabel(false);
        else if (!it.keys.isEmpty()) more(it, deal);
    }

    /** „Mehr zum selben Preis“: erhöht die Schlüssel; bei zu kleiner Menge steht da, ab wann es Zugaben gibt. */
    private void more(Item it, ShopOffers.Deal deal) {
        List<Count> keys = new ArrayList<>();
        int plus = 0, before = 0;
        for (Count k : it.keys) {
            int n = (int) deal.amount(k.amount());
            before += k.amount();
            plus += n - k.amount();
            keys.add(new Count(k.key(), k.skin(), k.label(), k.rgb(), n));
        }
        it.keys = keys;
        if (plus > 0) {
            it.badge = "+" + plus + (plus == 1 ? " Key" : " Keys");
            return;
        }
        int from = before;
        while (from < 1000 && deal.amount(from) == from) from++;
        it.badge = from < 1000 ? "Bonus ab " + from : "";
    }

    /** Schlüsselseite: Fächer, Mengen, gewählter Artikel. items: ein Artikel je Fach mit Menge 1. */
    protected final void rack(View v, State st, List<Item> items, List<String> labels, boolean[] bundle) {
        List<ShopPricing.Tier> tiers = ShopPricing.tiers(plugin);
        v.items = items;
        v.racks = labels;
        v.sel = Math.max(0, Math.min(st.sel, items.size() - 1));
        v.bundle = bundle[v.sel];
        v.amounts = ShopPricing.amounts(tiers);
        v.tiers = new int[v.amounts.length];
        for (int i = 0; i < v.amounts.length; i++) v.tiers[i] = ShopPricing.percent(tiers, v.amounts[i]);
    }

    /** Menge für Fach slot: die gewählte, sonst 1; nur Mengen, die es auf der Seite gibt. */
    protected final int quantity(State st, int slot) {
        if (slot != st.sel) return 1;
        for (int n : ShopPricing.amounts(ShopPricing.tiers(plugin))) if (n == st.quantity) return n;
        return 1;
    }

    /**
     * Bestes Paket: Inhalt einzeln gerechnet je Juwel, nur wenn eines mindestens 1 % vorn liegt. unit: billigster Preis je
     * Schlüssel; ohne Preis zählt der Schlüssel nicht mit.
     */
    protected static void bestPack(View v, Map<String, Double> unit) {
        double[] ratio = new double[3];
        int rated = 0;
        for (int i = 0; i < 3; i++) {
            Item it = i < v.items.size() ? v.items.get(i) : null;
            if (it == null || it.price <= 0) continue;
            double worth = 0;
            for (Count k : it.keys) worth += k.amount() * unit.getOrDefault(k.key(), 0.0);
            ratio[i] = worth / it.price;
            if (ratio[i] > 0) rated++;
        }
        List<Integer> by = new ArrayList<>(List.of(0, 1, 2));
        by.sort((a, b) -> ratio[a] == ratio[b] ? a - b : Double.compare(ratio[b], ratio[a]));
        v.best = rated >= 2 && ratio[by.get(0)] > ratio[by.get(1)] * 1.01 ? by.get(0) : -1;
        v.order = v.best < 0 ? new int[]{1, 2, 0} : new int[]{by.get(1), by.get(0), by.get(2)};
    }

    /** Index des höchsten Rangs aus der Liste, den der Spieler hat (LuckPerms group.x oder kuby.rank.x), sonst -1. */
    protected static int ownedRank(Player p, List<String> ranks) {
        if (p == null) return -1;
        for (int i = ranks.size() - 1; i >= 0; i--) {
            String r = ranks.get(i).toLowerCase(Locale.ROOT);
            if (p.hasPermission("group." + r) || p.hasPermission("kuby.rank." + r)) return i;
        }
        return -1;
    }

    /** Alle Schlüssel des Artikels bezahlen und dem Empfänger gutschreiben. */
    protected final String payKeys(Player me, Player to, Item it) {
        if (it.keys.isEmpty()) return "Dieses Angebot ist nicht eingerichtet.";
        for (Count k : it.keys) if (plugin.keys().type(k.key()) == null) return "Diesen Schlüssel gibt es nicht.";
        return pay(me, it, () -> {
            for (Count k : it.keys) plugin.keys().give(to.getUniqueId(), modeId, k.key(), k.amount());
        });
    }

    /** Befehle bezahlen und über die Konsole ausführen (%player% = Empfänger). */
    protected final String payCommands(Player me, Player to, Item it, List<String> commands) {
        List<String> run = commands.stream().filter(c -> !c.isBlank()).toList();
        if (run.isEmpty()) return "Dieses Angebot ist nicht eingerichtet.";
        return pay(me, it, () -> {
            for (String c : run) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.trim().replace("%player%", to.getName()));
        });
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    /** Artikel einer Seite ohne Spieler. */
    public View sample(Page page) {
        State st = new State();
        st.page = page;
        View v = new View();
        load(v, st, null, null);
        return v;
    }

    /** Alle Seiten in allen Zuständen: arm und reich, beim Bestätigen, als Geschenk, Quittung, größte Menge. */
    public void samples(String title, List<Page> pages, BiConsumer<String, Supplier<Canvas>> out) {
        JewelPages.Actions a = actions();
        for (Page page : pages) {
            out.accept(title + " " + page, () -> JewelPages.canvas(sample(page), a));
            out.accept(title + " " + page + " reich", () -> {
                View v = sample(page);
                v.jewels = 1_234_567;
                v.gift = "MaxMustermann_16";
                v.online = List.of("MaxMustermann_16", "Lina", "WWWWWWWWWWWWWWWW");
                return JewelPages.canvas(v, a);
            });
            View any = sample(page);
            for (int i = 0; i < any.items.size(); i++) {
                int n = i;
                if (any.items.get(i) == null) continue;
                if (page == Page.HOME) break;
                out.accept(title + " " + page + " bestätigen " + i, () -> {
                    View v = select(page, n);
                    v.jewels = 1_234_567;
                    v.armed = v.items.get(n).id;
                    return JewelPages.canvas(v, a);
                });
                out.accept(title + " " + page + " Quittung " + i, () -> {
                    View v = select(page, n);
                    v.jewels = 1_234_567;
                    v.receipt = new Receipt(v.items.get(n), n % 2 == 0 ? null : "MaxMustermann_16", n % 2 == 0 ? "" : "+500 XP", "3× Legendär · 2× Selten");
                    return JewelPages.canvas(v, a);
                });
            }
        }
    }

    private View select(Page page, int slot) {
        if (page != Page.CRATES) return sample(page);
        State st = new State();
        st.page = page;
        st.sel = slot;
        st.quantity = ShopPricing.amounts(ShopPricing.tiers(plugin))[slot % 5];
        View v = new View();
        load(v, st, null, null);
        return v;
    }

    /** Selbsttest: liegt auf jeder Seite alles in der richtigen Reihenfolge? Fehlerbeschreibung oder null. */
    public String checkLayers(List<Page> pages) {
        List<String> bad = new ArrayList<>();
        samples("", pages, (name, canvas) -> {
            for (boolean en : new boolean[]{false, true}) {
                if (bad.size() > 5) return;
                try {
                    List<String> c = en ? I18n.english(canvas).covered() : canvas.get().covered();
                    if (!c.isEmpty()) bad.add(name.trim() + (en ? " (en): " : ": ") + c.get(0));
                } catch (RuntimeException e) {
                    bad.add(name.trim() + (en ? " (en): " : ": ") + e.getMessage());
                }
            }
        });
        return bad.isEmpty() ? null : String.join(" | ", bad);
    }
}
