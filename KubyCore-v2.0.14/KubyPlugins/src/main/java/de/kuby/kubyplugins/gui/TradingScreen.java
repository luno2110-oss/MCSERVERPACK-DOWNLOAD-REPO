package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.TradingService;
import de.kuby.kubyplugins.service.TradingService.Candle;
import de.kuby.kubyplugins.service.TradingService.Frame;
import de.kuby.kubyplugins.service.TradingService.Order;
import de.kuby.kubyplugins.service.TradingService.OrderType;
import de.kuby.kubyplugins.service.TradingService.Position;
import de.kuby.kubyplugins.service.TradingService.Ticker;
import de.kuby.kubyplugins.service.TradingService.Trade;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/**
 * Börse als Trading-App „KubyTrade“ im dunklen Terminal-Look. Reiter: Markt (Ticker-Leiste, Kurs, Kerzen-Chart in
 * 5 Minuten, 1 Stunde oder 1 Tag, Position, Kaufen und Verkaufen, Limit, Stop-Loss, Take-Profit, offene Orders),
 * Kurse (alle Werte nach Veränderung), Depot (Positionen mit Gewinn und Verlust), Orders und Verlauf. Daten:
 * TradingService. Ohne Pack: altes Truhen-Menü.
 */
public final class TradingScreen {

    static final int W = 390;
    static final TextColor TEXT = TextColor.color(0xE8EEF6), DIM = TextColor.color(0x7A8AA0), UP = TextColor.color(0x3AD86A),
            DOWN = TextColor.color(0xF2545B), CYAN = TextColor.color(0x64D8FF), GOLD = TextColor.color(0xF8D35A),
            GRID = TextColor.color(0x2A3850), WICK = TextColor.color(0x9AA8BC);
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.of("Europe/Berlin"));

    /** Was der Spieler gerade sieht. */
    static final class State {
        String tab = "markt", ticker;
        Frame frame = Frame.H1;
        int page, listPage;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** Offene Börse je Spieler: Dialog-Zähler und Blickrichtung beim Zeigen (für die Live-Aktualisierung). */
    private record Live(long generation, float yaw, float pitch) {}

    private static final Map<UUID, Live> LIVE = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Nach jedem Kurs-Schritt: offene Börsen-Menüs mit den neuen Kursen neu zeigen. Nur, wenn seitdem kein anderes
     * Fenster (Menü, Eingabe, Truhe) offen ist, der Spieler nicht „Schließen“/Esc gedrückt und sich nicht umgesehen hat
     * (bei offenem Menü bewegt sich der Blick nicht). Der Mauszeiger bleibt dabei, wo er ist.
     */
    public static void refreshViewers(KubyPlugins plugin) {
        if (LIVE.isEmpty()) return;
        for (Map.Entry<UUID, Live> e : new ArrayList<>(LIVE.entrySet())) {
            Player p = org.bukkit.Bukkit.getPlayer(e.getKey());
            Live l = e.getValue();
            if (p == null || !p.isOnline() || l.generation() != UiDialog.generation(p)) {
                LIVE.remove(e.getKey());
                continue;
            }
            org.bukkit.event.inventory.InventoryType top = p.getOpenInventory().getTopInventory().getType();
            boolean otherWindow = top != org.bukkit.event.inventory.InventoryType.CRAFTING && top != org.bukkit.event.inventory.InventoryType.CREATIVE;
            boolean looked = Math.abs(p.getLocation().getYaw() - l.yaw()) > 0.5f || Math.abs(p.getLocation().getPitch() - l.pitch()) > 0.5f;
            if (otherWindow || looked) {
                LIVE.remove(e.getKey());
                continue;
            }
            UiDialog.silently(() -> new TradingScreen(plugin).open(p));
        }
    }

    public enum Tab {
        MARKT("markt", "Markt"), KURSE("kurse", "Kurse"), DEPOT("depot", "Depot"), ORDERS("orders", "Orders"), VERLAUF("verlauf", "Verlauf");

        final String key, label;

        Tab(String key, String label) {
            this.key = key;
            this.label = label;
        }
    }

    // ---- Daten für die Darstellung (auch für Vorschau und Selbsttest) ----

    public record Chip(String symbol, double price, double change, boolean selected, Consumer<Player> click) {}

    public record Bar(double o, double h, double l, double c) {}

    public record Head(long cash, long depot, long pnl, double pnlPct) {}

    /** Markt-Ansicht des gewählten Werts. */
    public record Market(Head head, List<Chip> chips, boolean prev, boolean next, Consumer<Player> prevPage, Consumer<Player> nextPage,
                         org.bukkit.Material icon, String symbol, String name, double price, double change, double hi, double lo, Frame frame,
                         List<Bar> bars, String position, long posPnl, List<String[]> orders, List<Consumer<Player>> cancels,
                         Map<String, Consumer<Player>> actions, Map<Frame, Consumer<Player>> frames, double fee, List<NewsLine> news,
                         int pressure, boolean isShort) {
        public Market(Head head, List<Chip> chips, boolean prev, boolean next, Consumer<Player> prevPage, Consumer<Player> nextPage,
                      org.bukkit.Material icon, String symbol, String name, double price, double change, double hi, double lo, Frame frame,
                      List<Bar> bars, String position, long posPnl, List<String[]> orders, List<Consumer<Player>> cancels,
                      Map<String, Consumer<Player>> actions, Map<Frame, Consumer<Player>> frames, double fee, List<NewsLine> news) {
            this(head, chips, prev, next, prevPage, nextPage, icon, symbol, name, price, change, hi, lo, frame, bars, position, posPnl, orders,
                    cancels, actions, frames, fee, news, -1, false);
        }

        public Market(Head head, List<Chip> chips, boolean prev, boolean next, Consumer<Player> prevPage, Consumer<Player> nextPage,
                      org.bukkit.Material icon, String symbol, String name, double price, double change, double hi, double lo, Frame frame,
                      List<Bar> bars, String position, long posPnl, List<String[]> orders, List<Consumer<Player>> cancels,
                      Map<String, Consumer<Player>> actions, Map<Frame, Consumer<Player>> frames, double fee) {
            this(head, chips, prev, next, prevPage, nextPage, icon, symbol, name, price, change, hi, lo, frame, bars, position, posPnl, orders,
                    cancels, actions, frames, fee, List.of());
        }
    }

    /** Nachricht im Markt: Uhrzeit, Symbol (leer = ganzer Markt), Text, Veränderung in Prozent. */
    public record NewsLine(String time, String symbol, String text, double pct) {}

    public record Row(String symbol, String name, double price, double change, String extra, long pnl, Consumer<Player> click) {}

    private final KubyPlugins plugin;

    public TradingScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private State state(Player p) {
        return STATES.computeIfAbsent(p.getUniqueId(), k -> new State());
    }

    private Consumer<Player> go(Consumer<Player> c) {
        return pl -> {
            c.accept(pl);
            open(pl);
        };
    }

    private void feedback(Player p, String err, String ok) {
        Sfx.play(plugin, p, err == null ? Sfx.Kind.COIN : Sfx.Kind.ERROR);
        Msg.send(p, err == null ? "<green>" + ok : "<red>" + err);
    }

    // =================================================================================================================
    // Öffnen
    // =================================================================================================================

    public void open(Player p) {
        TradingService ts = plugin.trading();
        ts.ensureTickers();
        List<Ticker> all = ts.tickers();
        if (all.isEmpty()) {
            Msg.send(p, "<red>Die Börse hat noch keine Werte (Shop-Bereiche sind leer).");
            return;
        }
        State st = state(p);
        if (st.ticker == null || ts.ticker(st.ticker) == null) st.ticker = all.get(0).id;
        Head head = head(p);
        Canvas c = switch (st.tab) {
            case "kurse" -> list(head, Tab.KURSE, "Alle Werte · nach Veränderung (24 h)", rowsKurse(p, all), st.listPage, tabs(p),
                    page(p, -1), page(p, 1));
            case "depot" -> list(head, Tab.DEPOT, "Deine Positionen", rowsDepot(p), st.listPage, tabs(p), page(p, -1), page(p, 1));
            case "orders" -> list(head, Tab.ORDERS, "Offene Orders · werden bei jedem Kurs-Schritt geprüft", rowsOrders(p), st.listPage, tabs(p), page(p, -1), page(p, 1));
            case "verlauf" -> list(head, Tab.VERLAUF, "Deine letzten Trades", rowsHistory(p), st.listPage, tabs(p), page(p, -1), page(p, 1));
            default -> market(market(p, all, head), tabs(p));
        };
        // Live: Kurse aktualisieren sich von selbst, bis der Spieler schließt oder ein anderes Fenster öffnet
        UiDialog.showWithExit(p, c, 330, pl -> LIVE.remove(pl.getUniqueId()));
        LIVE.put(p.getUniqueId(), new Live(UiDialog.generation(p), p.getLocation().getYaw(), p.getLocation().getPitch()));
    }

    private Consumer<Player> page(Player p, int d) {
        return go(pl -> state(pl).listPage = Math.max(0, state(pl).listPage + d));
    }

    private Map<Tab, Consumer<Player>> tabs(Player p) {
        Map<Tab, Consumer<Player>> m = new java.util.EnumMap<>(Tab.class);
        for (Tab t : Tab.values()) m.put(t, go(pl -> {
            state(pl).tab = t.key;
            state(pl).listPage = 0;
        }));
        return m;
    }

    private Head head(Player p) {
        TradingService ts = plugin.trading();
        UUID id = p.getUniqueId();
        String mode = plugin.modes().modeOf(id);
        double value = 0, cost = 0;
        for (Map.Entry<String, Position> e : ts.positions(id, mode).entrySet()) {
            Ticker t = ts.ticker(e.getKey());
            if (t == null) continue;
            value += e.getValue().qty * t.price;
            cost += e.getValue().qty * e.getValue().avg;
        }
        for (Map.Entry<String, TradingService.Short> e : ts.shorts(id, mode).entrySet()) {
            Ticker t = ts.ticker(e.getKey());
            if (t == null) continue;
            value += e.getValue().value(t.price);
            cost += e.getValue().margin;
        }
        return new Head(plugin.economy().balance(id), Math.round(value), Math.round(value - cost), cost <= 0 ? 0 : (value - cost) / cost * 100);
    }

    private Market market(Player p, List<Ticker> all, Head head) {
        TradingService ts = plugin.trading();
        State st = state(p);
        UUID id = p.getUniqueId();
        String mode = plugin.modes().modeOf(id);
        Ticker t = ts.ticker(st.ticker);
        int per = 5, pages = (all.size() + per - 1) / per;
        int sel = all.indexOf(t);
        if (st.page * per > sel || sel >= (st.page + 1) * per) st.page = Math.max(0, sel / per);
        List<Chip> chips = new ArrayList<>();
        for (int i = st.page * per; i < Math.min(all.size(), (st.page + 1) * per); i++) {
            Ticker k = all.get(i);
            chips.add(new Chip(k.symbol, k.price, ts.change24(k), k == t, go(pl -> state(pl).ticker = k.id)));
        }
        List<Bar> bars = new ArrayList<>();
        for (Candle c : t.candles(st.frame)) bars.add(new Bar(c.o, c.h, c.l, c.c));
        Position pos = ts.positions(id, mode).get(t.id);
        TradingService.Short sh = ts.shorts(id, mode).get(t.id);
        boolean isLong = pos != null && pos.qty > 1e-9, isShort = sh != null && sh.qty > 1e-9;
        String posText = null;
        long posPnl = 0;
        if (isLong) {
            double value = pos.qty * t.price;
            posPnl = Math.round(value - pos.qty * pos.avg);
            double pct = pos.avg <= 0 ? 0 : (t.price - pos.avg) / pos.avg * 100;
            posText = "LONG " + TradingService.fmt(pos.qty) + " " + t.symbol + " · Ø " + TradingService.money(pos.avg) + " · Wert " + Msg.coins(Math.round(value))
                    + " $ · " + (posPnl >= 0 ? "+" : "") + Msg.coins(posPnl) + " $ (" + String.format(Locale.GERMANY, "%+.1f", pct) + " %)";
        } else if (isShort) {
            long value = sh.value(t.price);
            posPnl = value - sh.margin;
            double pct = sh.margin <= 0 ? 0 : posPnl * 100.0 / sh.margin;
            posText = "SHORT " + TradingService.fmt(sh.qty) + " " + t.symbol + " · Ø " + TradingService.money(sh.avg) + " · " + (posPnl >= 0 ? "+" : "")
                    + Msg.coins(posPnl) + " $ (" + String.format(Locale.GERMANY, "%+.1f", pct) + " %) · Liquidation " + TradingService.money(sh.liquidation());
        }
        List<String[]> ord = new ArrayList<>();
        List<Consumer<Player>> cancels = new ArrayList<>();
        for (Order o : ts.orders(id, mode)) {
            if (!o.ticker().equals(t.id)) continue;
            ord.add(new String[]{o.type().label, TradingService.money(o.trigger()),
                    o.type() == OrderType.LIMIT_BUY ? Msg.coins(o.coins()) + " $" : TradingService.fmt(o.qty()) + " " + t.symbol});
            cancels.add(go(pl -> feedback(pl, ts.cancel(pl, o.id()), "Order storniert.")));
        }
        Map<String, Consumer<Player>> act = new java.util.LinkedHashMap<>();
        for (long amount : new long[]{100, 1_000, 10_000}) {
            act.put("buy" + amount, go(pl -> feedback(pl, ts.buy(pl, t.id, amount), "Gekauft: " + Msg.coins(amount) + " $ in " + t.symbol)));
        }
        act.put("buyX", pl -> ask(pl, "Kaufen: " + t.symbol, "Betrag in $", 1, v -> {
            feedback(pl, ts.buy(pl, t.id, Math.round(v)), "Gekauft: " + Msg.coins(Math.round(v)) + " $ in " + t.symbol);
            open(pl);
        }));
        for (long amount : new long[]{100, 1_000, 10_000}) {
            act.put("short" + amount, go(pl -> feedback(pl, ts.openShort(pl, t.id, amount), "Short: " + Msg.coins(amount) + " $ auf fallende " + t.symbol)));
        }
        act.put("shortX", pl -> ask(pl, "Short: " + t.symbol, "Sicherheit in $ (Gewinn, wenn der Kurs fällt)", 1000, v -> {
            feedback(pl, ts.openShort(pl, t.id, Math.round(v)), "Short: " + Msg.coins(Math.round(v)) + " $ auf fallende " + t.symbol);
            open(pl);
        }));
        if (isLong || isShort) {
            for (int pct : new int[]{25, 50, 100}) {
                String what = (pct == 100 ? "Alles" : pct + " %") + " von " + t.symbol;
                act.put("close" + pct, go(pl -> {
                    TradingService.Short s2 = ts.shorts(pl.getUniqueId(), plugin.modes().modeOf(pl.getUniqueId())).get(t.id);
                    if (s2 != null && s2.qty > 1e-9) feedback(pl, ts.closeShort(pl, t.id, pct / 100.0), "Short geschlossen: " + what + ".");
                    else feedback(pl, ts.sell(pl, t.id, pct / 100.0), what + " verkauft.");
                }));
            }
        }
        act.put("limitBuy", pl -> ask(pl, "Limit-Kauf " + t.symbol, "Kaufen, wenn der Kurs fällt auf (aktuell " + TradingService.money(t.price) + ")",
                t.price * 0.97, trig -> ask(pl, "Limit-Kauf " + t.symbol, "Betrag in $ (wird reserviert)", 1000, coins -> {
                    feedback(pl, ts.place(pl, t.id, OrderType.LIMIT_BUY, trig, Math.round(coins), 1), "Limit-Kauf angelegt.");
                    open(pl);
                })));
        if (isLong) act.put("stop", pl -> ask(pl, "Stop-Loss " + t.symbol, "Alles verkaufen, wenn der Kurs fällt auf (aktuell " + TradingService.money(t.price) + ")",
                t.price * 0.95, trig -> {
                    feedback(pl, ts.place(pl, t.id, OrderType.STOP_LOSS, trig, 0, 1), "Stop-Loss gesetzt.");
                    open(pl);
                }));
        if (isLong) act.put("tp", pl -> ask(pl, "Take-Profit " + t.symbol, "Alles verkaufen, wenn der Kurs steigt auf (aktuell " + TradingService.money(t.price) + ")",
                t.price * 1.05, trig -> {
                    feedback(pl, ts.place(pl, t.id, OrderType.TAKE_PROFIT, trig, 0, 1), "Take-Profit gesetzt.");
                    open(pl);
                }));
        if (isLong) act.put("limitSell", pl -> ask(pl, "Limit-Verkauf " + t.symbol, "Hälfte verkaufen bei (aktuell " + TradingService.money(t.price) + ")",
                t.price * 1.03, trig -> {
                    feedback(pl, ts.place(pl, t.id, OrderType.LIMIT_SELL, trig, 0, 0.5), "Limit-Verkauf angelegt.");
                    open(pl);
                }));
        act.put("refresh", go(pl -> { }));
        Map<Frame, Consumer<Player>> frames = new java.util.EnumMap<>(Frame.class);
        for (Frame f : Frame.values()) frames.put(f, go(pl -> state(pl).frame = f));
        double[] range = ts.range24(t);
        return new Market(head, chips, st.page > 0, st.page + 1 < pages, go(pl -> state(pl).page = Math.max(0, state(pl).page - 1)),
                go(pl -> state(pl).page++), t.material, t.symbol, t.name, t.price, ts.change24(t), range[0], range[1],
                st.frame, bars, posText, posPnl, ord, cancels, act, frames, ts.feePercent(), newsLines(ts.news(t.symbol, 3)), ts.buyPressure(t), isShort);
    }

    private static List<NewsLine> newsLines(List<TradingService.News> ns) {
        List<NewsLine> out = new ArrayList<>();
        java.time.format.DateTimeFormatter hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
        for (TradingService.News n : ns) {
            String time = java.time.Instant.ofEpochMilli(n.t()).atZone(java.time.ZoneId.systemDefault()).format(hm);
            out.add(new NewsLine(time, n.symbol(), n.text(), n.pct()));
        }
        return out;
    }

    private List<Row> rowsKurse(Player p, List<Ticker> all) {
        TradingService ts = plugin.trading();
        List<Ticker> sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparingDouble((Ticker k) -> -ts.change24(k)));
        List<Row> rows = new ArrayList<>();
        for (Ticker k : sorted) rows.add(new Row(k.symbol, k.name, k.price, ts.change24(k), null, 0, go(pl -> {
            state(pl).ticker = k.id;
            state(pl).tab = "markt";
        })));
        return rows;
    }

    private List<Row> rowsDepot(Player p) {
        TradingService ts = plugin.trading();
        String mode = plugin.modes().modeOf(p.getUniqueId());
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<String, Position> e : ts.positions(p.getUniqueId(), mode).entrySet()) {
            Ticker k = ts.ticker(e.getKey());
            if (k == null) continue;
            Position pos = e.getValue();
            long value = Math.round(pos.qty * k.price);
            long pnl = Math.round(pos.qty * (k.price - pos.avg));
            rows.add(new Row(k.symbol, TradingService.fmt(pos.qty) + " · Ø " + TradingService.money(pos.avg), k.price, ts.change24(k),
                    Msg.coins(value) + " $", pnl, go(pl -> {
                        state(pl).ticker = k.id;
                        state(pl).tab = "markt";
                    })));
        }
        for (Map.Entry<String, TradingService.Short> e : ts.shorts(p.getUniqueId(), mode).entrySet()) {
            Ticker k = ts.ticker(e.getKey());
            if (k == null) continue;
            TradingService.Short s = e.getValue();
            long value = s.value(k.price);
            rows.add(new Row(k.symbol, "SHORT " + TradingService.fmt(s.qty) + " · Ø " + TradingService.money(s.avg), k.price, ts.change24(k),
                    Msg.coins(value) + " $", value - s.margin, go(pl -> {
                        state(pl).ticker = k.id;
                        state(pl).tab = "markt";
                    })));
        }
        return rows;
    }

    private List<Row> rowsOrders(Player p) {
        TradingService ts = plugin.trading();
        String mode = plugin.modes().modeOf(p.getUniqueId());
        List<Row> rows = new ArrayList<>();
        for (Order o : ts.orders(p.getUniqueId(), mode)) {
            Ticker k = ts.ticker(o.ticker());
            String sym = k == null ? o.ticker() : k.symbol;
            rows.add(new Row(sym, o.type().label + " bei " + TradingService.money(o.trigger()), k == null ? 0 : k.price, 0,
                    o.type() == OrderType.LIMIT_BUY ? Msg.coins(o.coins()) + " $" : TradingService.fmt(o.qty()) + " St.", Long.MIN_VALUE,
                    go(pl -> feedback(pl, ts.cancel(pl, o.id()), "Order storniert."))));
        }
        return rows;
    }

    private List<Row> rowsHistory(Player p) {
        TradingService ts = plugin.trading();
        String mode = plugin.modes().modeOf(p.getUniqueId());
        List<Row> rows = new ArrayList<>();
        for (Trade tr : ts.history(p.getUniqueId(), mode)) {
            rows.add(new Row(tr.ticker(), tr.side() + " · " + TIME.format(Instant.ofEpochMilli(tr.t())) + " · " + TradingService.fmt(tr.qty()) + " St.",
                    tr.price(), 0, Msg.coins(tr.coins()) + " $", tr.side().equals("Kauf") || tr.side().equals("Long") || tr.side().equals("Short")
                            ? Long.MIN_VALUE : tr.pnl(), null));
        }
        return rows;
    }

    /** Zahl eingeben (Kurs oder Betrag, mit Komma). */
    private void ask(Player p, String title, String text, double initial, DoubleConsumer then) {
        DialogBase base = DialogBase.builder(Msg.parse("<#64D8FF><b>" + Msg.escape(title) + "</b>"))
                .canCloseWithEscape(true)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .body(List.of(DialogBody.plainMessage(Msg.parse("<gray>" + Msg.escape(text)), 260)))
                .inputs(List.of(DialogInput.text("wert", Msg.parse("<gray>Wert")).width(160).maxLength(16)
                        .initial(String.format(Locale.GERMANY, initial >= 1000 ? "%.0f" : "%.2f", initial)).build()))
                .build();
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        ActionButton ok = ActionButton.create(Msg.parse("<green><b>OK</b>"), null, 100, DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player pl)) return;
            String raw = response.getText("wert");
            double v;
            try {
                String s = raw == null ? "" : raw.trim().replace(" ", "").replace("$", "");
                if (s.endsWith("k")) v = Double.parseDouble(s.substring(0, s.length() - 1).replace(".", "").replace(',', '.')) * 1000;
                // "12.500" ohne Komma sind Tausenderpunkte (wurde als 12,5 gelesen)
                else if (!s.contains(",") && s.matches("\\d{1,3}(\\.\\d{3})+")) v = Double.parseDouble(s.replace(".", ""));
                else v = Double.parseDouble(s.replace(".", s.contains(",") ? "" : ".").replace(',', '.'));
                if (!Double.isFinite(v)) throw new NumberFormatException("keine Zahl");
            } catch (NumberFormatException e) {
                feedback(pl, "Bitte eine Zahl eingeben.", "");
                open(pl);
                return;
            }
            if (v <= 0) {
                feedback(pl, "Bitte eine Zahl über 0 eingeben.", "");
                open(pl);
                return;
            }
            then.accept(v);
        }, once));
        ActionButton no = ActionButton.create(Msg.parse("<gray>Abbrechen"), null, 100, DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player pl) open(pl);
        }, once));
        de.kuby.kubyplugins.ui.UiDialog.open(p, Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(ok, no))));
    }

    // =================================================================================================================
    // Darstellung
    // =================================================================================================================

    static TextColor sign(double v) {
        return v > 0 ? UP : v < 0 ? DOWN : DIM;
    }

    static String pct(double v) {
        return String.format(Locale.GERMANY, "%+.2f %%", v);
    }

    /** Kopf mit Logo, Guthaben, Depot und Gewinn, darunter die Reiter. */
    private static int top(Canvas c, Head h, Tab active, Map<Tab, Consumer<Player>> tabs) {
        c.box(0, 0, W, 46, KitData.Box.TERMINAL);
        c.sprite(8 + (32 - KitData.Sprite.HB_TRADE.width) / 2, 7 + (32 - KitData.Sprite.HB_TRADE.height) / 2, KitData.Sprite.HB_TRADE);
        c.headline(46, 7, "KubyTrade", CYAN);
        c.text(46, 31, "● Live", UP, true);
        c.text(46 + Canvas.width("● Live", true) + 4, 31, "Kurse bewegen sich", DIM, false);
        c.textRight(W - 8, 7, Msg.coins(h.cash()) + " $", GOLD, true);
        c.textRight(W - 8, 18, "Depot " + Msg.coins(h.depot()) + " $", TEXT, false);
        c.textRight(W - 8, 29, (h.pnl() >= 0 ? "+" : "") + Msg.coins(h.pnl()) + " $ (" + String.format(Locale.GERMANY, "%+.1f", h.pnlPct()) + " %)",
                sign(h.pnl()), true);
        int x = 0, y = 50, tw = (W - 4 * 3) / 5;
        for (Tab t : Tab.values()) {
            boolean on = t == active;
            c.smallButton(x, y, tw, on ? KitData.Small.GOLD : KitData.Small.DARK, t.label, on ? GOLD : DIM, on);
            if (!on && tabs != null && tabs.get(t) != null) c.action(x, y, tw, KitData.SMALL_H, tabs.get(t), t.label);
            x += tw + 3;
        }
        return y + KitData.SMALL_H + 6;
    }

    public static Canvas market(Market m, Map<Tab, Consumer<Player>> tabs) {
        Canvas c = new Canvas(W).heading("KubyTrade", CYAN);
        int y = top(c, m.head(), Tab.MARKT, tabs);

        // v2.07: kompakt ohne Scrollen. Wert wechseln mit ‹ ›, Chart links, Handel rechts daneben.
        Chip prevChip = null, nextChip = null;
        for (int i = 0; i < m.chips().size(); i++) {
            if (!m.chips().get(i).selected()) continue;
            if (i > 0) prevChip = m.chips().get(i - 1);
            if (i + 1 < m.chips().size()) nextChip = m.chips().get(i + 1);
        }
        Consumer<Player> goPrev = prevChip != null ? prevChip.click() : m.prev() ? m.prevPage() : null;
        Consumer<Player> goNext = nextChip != null ? nextChip.click() : m.next() ? m.nextPage() : null;

        // Kurs
        c.smallButton(0, y + 2, 16, KitData.Small.DARK, "‹", goPrev != null ? TEXT : GRID, true);
        if (goPrev != null) c.action(0, y + 2, 16, KitData.SMALL_H, goPrev, prevChip != null ? "Voriger Wert: " + prevChip.symbol() : "Vorige Werte");
        c.item(20, y, m.icon(), false, KitData.Icon.PAPER);
        int nw = c.text(40, y + 4, m.symbol(), CYAN, true);
        c.text(40 + nw + 6, y + 4, Canvas.fit(m.name(), false, 130), DIM, false);
        c.smallButton(W - 16, y + 2, 16, KitData.Small.DARK, "›", goNext != null ? TEXT : GRID, true);
        if (goNext != null) c.action(W - 16, y + 2, 16, KitData.SMALL_H, goNext, nextChip != null ? "Nächster Wert: " + nextChip.symbol() : "Weitere Werte");
        c.textRight(W - 22, y, TradingService.money(m.price()), TEXT, true);
        c.textRight(W - 22, y + 10, pct(m.change()) + " · 24h", sign(m.change()), false);
        y += 24;
        int hx = c.text(2, y, "Hoch " + TradingService.money(m.hi()) + " · Tief " + TradingService.money(m.lo()), DIM, false);
        if (m.pressure() >= 0) {
            // Spieler-Druck der letzten Stunde: Anteil Käufe am Umsatz (über 50 % treibt den Kurs nach oben)
            hx += c.text(2 + hx, y, " · Spieler: ", DIM, false);
            c.text(2 + hx, y, m.pressure() + " % Kauf", m.pressure() > 55 ? UP : m.pressure() < 45 ? DOWN : DIM, true);
        }
        int fx = W - 3 * 34;
        for (Frame f : Frame.values()) {
            boolean on = f == m.frame();
            c.smallButton(fx, y - 4, 32, on ? KitData.Small.GOLD : KitData.Small.DARK, f.label, on ? GOLD : DIM, on);
            if (!on && m.frames() != null) c.action(fx, y - 4, 32, KitData.SMALL_H, m.frames().get(f), "Zeitrahmen " + f.label);
            fx += 34;
        }
        y += 15;

        // Kerzen-Chart links
        int ch = 118, cwid = 196, plotX = 6, plotW = 120;
        c.box(0, y, cwid, ch, KitData.Box.TERMINAL);
        int top = y + 6, bottom = y + ch - 22, plotH = bottom - top;
        List<Bar> bars = m.bars();
        int n = Math.min(bars.size(), plotW / 5);
        List<Bar> vis = bars.subList(bars.size() - n, bars.size());
        double hi = m.price(), lo = m.price();
        for (Bar b : vis) {
            hi = Math.max(hi, b.h());
            lo = Math.min(lo, b.l());
        }
        double pad = (hi - lo) * 0.06 + 1e-9;
        hi += pad;
        lo -= pad;
        final double H = hi, L = lo;
        java.util.function.DoubleToIntFunction py = v -> top + (int) Math.round((H - v) / (H - L) * plotH);
        int priceY = py.applyAsInt(m.price());
        for (int g = 0; g <= 3; g++) {
            int gy = top + plotH * g / 3;
            for (int gx = plotX; gx < plotX + plotW; gx += 6) c.line(gx, gy, 3, GRID);
            double v = H - (H - L) * g / 3;
            // Achsen-Wert ausblenden, wo das Kursschild steht (sonst lagen beide Zahlen übereinander)
            if (Math.abs(gy - priceY) >= 11) c.text(plotX + plotW + 4, gy - 4, Canvas.fit(TradingService.money(v), false, cwid - plotX - plotW - 8), DIM, false);
        }
        for (int i = 0; i < vis.size(); i++) {
            Bar b = vis.get(i);
            int bx = plotX + i * 5;
            boolean up = b.c() >= b.o();
            TextColor col = up ? UP : DOWN;
            int yh = py.applyAsInt(b.h()), yl = py.applyAsInt(b.l());
            c.vbar(bx + 1, yh, 1, Math.max(1, yl - yh + 1), up ? TextColor.color(0x2AA850) : TextColor.color(0xC03A40));
            int yo = py.applyAsInt(b.o()), yc = py.applyAsInt(b.c());
            c.vbar(bx, Math.min(yo, yc), 3, Math.max(1, Math.abs(yc - yo) + 1), col);
        }
        int cy = py.applyAsInt(m.price());
        for (int gx = plotX; gx < plotX + plotW; gx += 4) c.line(gx, cy, 2, CYAN);
        c.box(plotX + plotW + 1, cy - 6, cwid - plotX - plotW - 4, 13, KitData.Box.TERMINAL_ROW, Canvas.Z_ICON);
        c.text(plotX + plotW + 4, cy - 3, Canvas.fit(TradingService.money(m.price()), true, cwid - plotX - plotW - 8), CYAN, true);
        // Position unter dem Chart
        int posY = y + ch - 14;
        if (m.position() != null) {
            int pw = c.text(6, posY, "Position: ", DIM, false);
            c.text(6 + pw, posY, Canvas.fit(m.position(), false, cwid - 12 - pw), sign(m.posPnl()), false);
        } else {
            c.text(6, posY, Canvas.fit("Keine Position · Gebühr " + String.format(Locale.GERMANY, "%.1f", m.fee()) + " % je Trade", false, cwid - 12), DIM, false);
        }

        // Handel rechts: Long (auf steigende Kurse), Short (auf fallende Kurse), Position schließen
        Map<String, Consumer<Player>> a = m.actions();
        String[][] amounts = {{"100", "100 $", "100 $"}, {"1000", "1k $", "1.000 $"}, {"10000", "10k $", "10.000 $"}, {"X", "Betrag", "eigener Betrag"}};
        String[][] close = {{"close25", "25 %"}, {"close50", "50 %"}, {"close100", "Alles"}};
        int px = cwid + 4, pw = W - px, bw = (pw - 12 - 9) / 4;
        c.box(px, y, pw, ch, KitData.Box.TERMINAL);
        int ry = y + 6;
        c.text(px + 6, ry, "LONG ▲", UP, true);
        c.textRight(W - 6, ry, "steigt: Gewinn", DIM, false);
        int bx = px + 6;
        for (String[] b : amounts) {
            c.smallButton(bx, ry + 10, bw, KitData.Small.GREEN, b[1], TEXT, true);
            if (a.get("buy" + b[0]) != null) c.action(bx, ry + 10, bw, KitData.SMALL_H, a.get("buy" + b[0]), "Long (kaufen): " + b[2]);
            bx += bw + 3;
        }
        ry += 30;
        c.text(px + 6, ry, "SHORT ▼", DOWN, true);
        c.textRight(W - 6, ry, "fällt: Gewinn", DIM, false);
        bx = px + 6;
        for (String[] b : amounts) {
            c.smallButton(bx, ry + 10, bw, KitData.Small.DARK, b[1], DOWN, true);
            if (a.get("short" + b[0]) != null) c.action(bx, ry + 10, bw, KitData.SMALL_H, a.get("short" + b[0]), "Short (auf fallende Kurse): " + b[2]);
            bx += bw + 3;
        }
        ry += 30;
        c.text(px + 6, ry, "SCHLIESSEN", m.position() != null ? CYAN : GRID, true);
        bx = px + 6;
        for (String[] b : close) {
            boolean on = a.get(b[0]) != null;
            c.smallButton(bx, ry + 10, bw, KitData.Small.DARK, b[1], on ? CYAN : GRID, true);
            if (on) c.action(bx, ry + 10, bw, KitData.SMALL_H, a.get(b[0]), (m.isShort() ? "Short schließen: " : "Verkaufen: ") + b[1]);
            bx += bw + 3;
        }
        c.smallButton(bx, ry + 10, bw, KitData.Small.DARK, "↻", CYAN, true);
        if (a.get("refresh") != null) c.action(bx, ry + 10, bw, KitData.SMALL_H, a.get("refresh"), "Kurse aktualisieren sich von selbst (Klick: sofort)");
        y += ch + 3;
        String[][] ord = {{"limitBuy", "Limit-Kauf"}, {"stop", "Stop-Loss"}, {"tp", "Take-Profit"}, {"limitSell", "Limit-Verkauf"}};
        int ow = (W - 9) / 4;
        bx = 0;
        for (String[] o : ord) {
            boolean on = a.get(o[0]) != null;
            c.smallButton(bx, y, ow, KitData.Small.DARK, o[1], on ? CYAN : GRID, false);
            if (on && a.get(o[0]) != null) c.action(bx, y, ow, KitData.SMALL_H, a.get(o[0]), o[1]);
            bx += ow + 3;
        }
        y += KitData.SMALL_H + 3;

        // offene Orders zu diesem Wert und Nachrichten, so viele wie ohne Scrollen passen
        int room = MARKET_BOTTOM - y;
        int shownOrders = Math.min(m.orders().size(), Math.max(0, room / 20));
        for (int i = 0; i < shownOrders; i++) {
            String[] o = m.orders().get(i);
            c.box(0, y, W, 18, KitData.Box.TERMINAL_ROW);
            c.text(6, y + 5, o[0], o[0].equals("Stop-Loss") ? DOWN : CYAN, true);
            c.text(110, y + 5, "bei " + o[1], TEXT, false);
            c.text(220, y + 5, Canvas.fit(o[2] + (i == shownOrders - 1 && m.orders().size() > shownOrders
                    ? " · +" + (m.orders().size() - shownOrders) + " im Reiter Orders" : ""), false, W - 24 - 224), DIM, false);
            c.smallButton(W - 24, y + 1, 20, KitData.Small.DARK, "×", DOWN, true);
            if (m.cancels() != null && i < m.cancels().size()) c.action(W - 24, y + 1, 20, KitData.SMALL_H, m.cancels().get(i), "Order stornieren");
            y += 20;
        }
        int newsN = Math.min(m.news().size(), Math.max(0, (MARKET_BOTTOM - y - 12) / 11));
        if (newsN > 0) {
            c.box(0, y, W, 8 + 11 * newsN + 4, KitData.Box.TERMINAL);
            int ny = y + 6;
            for (int i = 0; i < newsN; i++) {
                NewsLine nl = m.news().get(i);
                int nx = 6;
                nx += c.text(nx, ny, nl.time(), DIM, false) + 6;
                nx += c.text(nx, ny, nl.symbol().isEmpty() ? "MARKT" : nl.symbol(), CYAN, true) + 6;
                String pct = String.format(Locale.GERMANY, "%+.1f %%", nl.pct());
                nx += c.text(nx, ny, pct, sign(nl.pct()), true) + 6;
                c.text(nx, ny, Canvas.fit(nl.text(), false, W - nx - 6), TEXT, false);
                ny += 11;
            }
        }
        return c;
    }

    /** Unterkante des Markt-Reiters: darunter folgt der Zurück-Knopf, nichts soll scrollen. */
    static final int MARKET_BOTTOM = 274;

    private static String pctShort(double v) {
        return String.format(Locale.GERMANY, "%+.1f%%", v);
    }

    static final int LIST_PER = 7;

    /** Listen-Reiter (Kurse, Depot, Orders, Verlauf). */
    public static Canvas list(Head head, Tab tab, String sub, List<Row> rows, int page, Map<Tab, Consumer<Player>> tabs,
                              Consumer<Player> prev, Consumer<Player> next) {
        Canvas c = new Canvas(W).heading("KubyTrade", CYAN);
        int y = top(c, head, tab, tabs);
        c.text(2, y, sub, DIM, false);
        y += 13;
        int per = LIST_PER; // v2.07: 7 Zeilen je Seite, alle Reiter (vorher 12 und 30, das scrollte)
        int pages = Math.max(1, (rows.size() + per - 1) / per);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = page * per; i < Math.min(rows.size(), (page + 1) * per); i++) {
            Row r = rows.get(i);
            c.box(0, y, W, 22, KitData.Box.TERMINAL_ROW);
            c.text(6, y + 7, r.symbol(), CYAN, true);
            c.text(58, y + 7, Canvas.fit(r.name(), false, 150), TEXT, false);
            if (tab == Tab.ORDERS) {
                c.text(214, y + 7, r.extra(), DIM, false);
                c.smallButton(W - 76, y + 3, 70, KitData.Small.DARK, "Stornieren", DOWN, false);
                if (r.click() != null) c.action(W - 76, y + 3, 70, KitData.SMALL_H, r.click(), "Order stornieren");
            } else {
                c.textRight(276, y + 7, TradingService.money(r.price()), TEXT, false);
                if (r.extra() != null) c.textRight(W - 6, y + 2, r.extra(), TEXT, true);
                if (r.pnl() != Long.MIN_VALUE && tab != Tab.KURSE) {
                    c.textRight(W - 6, y + 12, (r.pnl() >= 0 ? "+" : "") + Msg.coins(r.pnl()) + " $", sign(r.pnl()), false);
                } else if (tab == Tab.KURSE) {
                    // mit Zusatzzeile oben: Änderung darunter (sonst lagen beide übereinander)
                    if (r.extra() != null) c.textRight(W - 6, y + 12, pct(r.change()), sign(r.change()), false);
                    else c.textRight(W - 6, y + 7, pct(r.change()), sign(r.change()), true);
                }
                if (r.click() != null) c.action(0, y, W, 22, r.click(), r.symbol() + " ansehen");
            }
            y += 24;
        }
        if (rows.isEmpty()) {
            c.box(0, y, W, 26, KitData.Box.TERMINAL_ROW);
            c.text(8, y + 9, Canvas.fit(switch (tab) {
                case DEPOT -> "Noch keine Positionen. Kauf im Reiter Markt deinen ersten Wert.";
                case ORDERS -> "Keine offenen Orders. Limit und Stop-Loss setzt du im Reiter Markt.";
                case VERLAUF -> "Noch keine Trades.";
                default -> "Keine Werte.";
            }, false, W - 16), DIM, false);
            y += 30;
        }
        if (pages > 1) {
            c.smallButton(W / 2 - 80, y + 2, 40, KitData.Small.DARK, "‹", page > 0 ? TEXT : GRID, true);
            if (page > 0 && prev != null) c.action(W / 2 - 80, y + 2, 40, KitData.SMALL_H, prev, "Vorige Seite");
            c.textCenter(W / 2, y + 6, (page + 1) + " / " + pages, DIM, false);
            c.smallButton(W / 2 + 40, y + 2, 40, KitData.Small.DARK, "›", page + 1 < pages ? TEXT : GRID, true);
            if (page + 1 < pages && next != null) c.action(W / 2 + 40, y + 2, 40, KitData.SMALL_H, next, "Nächste Seite");
        }
        return c;
    }

    // =================================================================================================================
    // Selbsttest
    // =================================================================================================================

    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        Head h = new Head(999_999_999L, 999_999_999L, -999_999_999L, -99.9);
        List<Chip> chips = new ArrayList<>();
        for (int i = 0; i < 5; i++) chips.add(new Chip("WWWW", 999_999.99, -99.9, i == 2, no));
        java.util.Random r = new java.util.Random(4);
        List<Bar> bars = new ArrayList<>();
        double p = 100;
        for (int i = 0; i < 96; i++) {
            double o = p, c = p * (1 + r.nextGaussian() * 0.03);
            bars.add(new Bar(o, Math.max(o, c) * 1.01, Math.min(o, c) * 0.99, c));
            p = c;
        }
        final double last = p;
        Map<String, Consumer<Player>> act = new HashMap<>();
        List<String[]> ord = new ArrayList<>();
        List<Consumer<Player>> can = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            ord.add(new String[]{"Take-Profit", "999.999 $", "999.999.999 $"});
            can.add(no);
        }
        reg.accept("Börse Markt", () -> market(new Market(h, chips, true, true, no, no, org.bukkit.Material.DIAMOND, "WWWW", "W".repeat(30), last, 12.3, 999_999,
                0.01, Frame.H1, bars, "W".repeat(80), -5, ord, can, act, null, 0.5,
                List.of(new NewsLine("23:59", "WWWW", "W".repeat(60), -99.9), new NewsLine("00:00", "", "W".repeat(60), 99.9),
                        new NewsLine("12:00", "WWWW", "W".repeat(60), 5.5))), null));
        Map<String, Consumer<Player>> actS = new HashMap<>();
        for (String k : new String[]{"buy100", "buy1000", "buy10000", "buyX", "short100", "short1000", "short10000", "shortX", "close25", "close50",
                "close100", "limitBuy", "refresh"}) actS.put(k, no);
        reg.accept("Börse Markt Short", () -> market(new Market(h, chips, true, true, no, no, org.bukkit.Material.DIAMOND, "WWWW", "W".repeat(30), last, -12.3,
                999_999, 0.01, Frame.M5, bars, "SHORT " + "W".repeat(80), 999_999, List.of(), List.of(), actS, null, 0.5, List.of(), 99, true), null));
        reg.accept("Börse Markt leer", () -> market(new Market(new Head(0, 0, 0, 0), List.of(), false, false, no, no, org.bukkit.Material.PAPER, "X", "X",
                1, 0, 1, 1, Frame.M5, List.of(), null, 0, List.of(), List.of(), act, null, 0.5), null));
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < 40; i++) rows.add(new Row("WWWW", "W".repeat(40), 999_999.99, -99.9, "999.999.999 $", -999_999_999L, no));
        for (Tab t : Tab.values()) {
            if (t == Tab.MARKT) continue;
            reg.accept("Börse " + t.label, () -> list(h, t, "W".repeat(60), rows, 99, null, no, no));
            reg.accept("Börse " + t.label + " leer", () -> list(h, t, "", List.of(), 0, null, null, null));
        }
    }
}
