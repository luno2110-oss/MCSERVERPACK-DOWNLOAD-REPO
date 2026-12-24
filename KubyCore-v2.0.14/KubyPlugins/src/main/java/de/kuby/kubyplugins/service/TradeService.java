package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handel von Hand zu Hand als Handelstisch (v2.07, 6-Reihen-GUI mit eigenem Hintergrund, tools/build_trade_ui.py):
 * <pre>
 *   Reihe 0   Kopf · Schild → · Lampe (du) · Waage · Lampe (Partner) · ← Schild · Kopf
 *   Reihe 1-3 dein Tablett (Spalten 0-3, 12 Felder) · Countdown-Säule · Tablett des Partners (Spalten 5-8)
 *   Reihe 4   Geldschale · +100 · +1.000 · +10.000 · Säule · Geld des Partners (Schild, Schale)
 *   Reihe 5   Annehmen (3 Felder) · Status (3 Felder) · Abbrechen (3 Felder)
 * </pre>
 * Haben beide angenommen, leuchten die vier Lampen der Säule nacheinander auf, nach 5 Sekunden wird getauscht. Jede
 * Änderung (Items oder Geld) setzt die Annahmen zurück. Geld wird erst beim Abschluss abgebucht und vorher geprüft.
 */
public final class TradeService {

    public static final int CONFIRM_SLOT = 45;
    public static final int STATUS_SLOT = 49;
    public static final int CANCEL_SLOT = 53;
    static final int HEAD_SELF = 0, HEAD_OTHER = 8, LAMP_SELF = 3, LAMP_OTHER = 5, SCALE = 4;
    public static final int MONEY_SELF = 36, MONEY_OTHER = 44;
    static final int[] TIMER = {13, 22, 31, 40};
    /** Geld-Knöpfe (Reihe 4, Spalten 1-3) und ihr Schritt; Shift-Klick x10, Rechtsklick nimmt weg. */
    static final int[] MONEY_BTN = {37, 38, 39};
    static final long[] MONEY_STEP = {100, 1_000, 10_000};

    /** Dein Angebotsfeld (Reihen 1-3, Spalten 0-3)? */
    public static boolean ownOffer(int raw) {
        int row = raw / 9, col = raw % 9;
        return raw >= 0 && row >= 1 && row <= 3 && col <= 3;
    }

    public static boolean confirmSlot(int raw) {
        return raw >= 45 && raw <= 47;
    }

    public static boolean cancelSlot(int raw) {
        return raw >= 51 && raw <= 53;
    }

    /** Schritt des Geld-Knopfs in diesem Feld oder 0. */
    public static long moneyStep(int raw) {
        for (int i = 0; i < MONEY_BTN.length; i++) if (MONEY_BTN[i] == raw) return MONEY_STEP[i];
        return 0;
    }
    private static final int TIMER_SECONDS = 5;
    private static final long REQUEST_TIMEOUT_MS = 60_000L;

    public static final class TradeHolder implements InventoryHolder {
        public final TradeSession session;
        public final UUID owner;
        Inventory inv;
        /** Mit Grafik-Pack: eigener Hintergrund (v2.07), leere Felder bleiben frei statt Glasscheiben. */
        boolean themed;

        TradeHolder(TradeSession session, UUID owner) {
            this.session = session;
            this.owner = owner;
        }

        @Override
        public Inventory getInventory() { return inv; }
    }

    public static final class TradeSession {
        final UUID a;
        final UUID b;
        public final TradeHolder ha;
        public final TradeHolder hb;
        public boolean confirmA;
        public boolean confirmB;
        public boolean closing;
        long moneyA, moneyB;
        int countdown = -1;
        BukkitTask timer;

        TradeSession(UUID a, UUID b) {
            this.a = a;
            this.b = b;
            this.ha = new TradeHolder(this, a);
            this.hb = new TradeHolder(this, b);
        }

        TradeHolder holder(UUID id) { return id.equals(a) ? ha : hb; }
        Inventory inv(UUID id) { return holder(id).inv; }
        UUID other(UUID id) { return id.equals(a) ? b : a; }
        boolean confirmed(UUID id) { return id.equals(a) ? confirmA : confirmB; }
        boolean bothConfirmed() { return confirmA && confirmB; }
        long money(UUID id) { return id.equals(a) ? moneyA : moneyB; }
        void money(UUID id, long v) {
            if (id.equals(a)) moneyA = v;
            else moneyB = v;
        }
    }

    private record Request(UUID from, long at) {}

    private final KubyPlugins plugin;
    private final Map<UUID, Request> requests = new ConcurrentHashMap<>();
    private final Map<UUID, TradeSession> sessions = new ConcurrentHashMap<>();

    public TradeService(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    public boolean inTrade(UUID id) {
        return sessions.containsKey(id);
    }

    /** Gibt null bei Erfolg zurück, sonst eine Fehlermeldung. */
    public synchronized String request(Player from, Player to) {
        if (from.equals(to)) return "Du kannst nicht mit dir selbst handeln.";
        String mode = plugin.modes().modeOf(from.getUniqueId());
        if (ModeService.HUB.equals(mode)) return "In der Lobby wird nicht gehandelt.";
        if (!mode.equals(plugin.modes().modeOf(to.getUniqueId()))) return to.getName() + " spielt gerade in einem anderen Modus.";
        if (busy(from.getUniqueId()) || busy(to.getUniqueId())) return "Einer der beiden ist gerade beschäftigt.";
        if (!plugin.playerSettings().get(to.getUniqueId(), "trade") && !plugin.friends().areFriends(from.getUniqueId(), to.getUniqueId())) {
            return to.getName() + " nimmt gerade keine Handelsanfragen an.";
        }
        requests.put(to.getUniqueId(), new Request(from.getUniqueId(), System.currentTimeMillis()));
        Msg.send(to, "<gold>" + from.getName() + " <gray>möchte mit dir handeln. Annehmen mit <white>/trade accept");
        Sfx.play(plugin, to, Sfx.Kind.PING);
        return null;
    }

    public synchronized String accept(Player to) {
        Request r = requests.remove(to.getUniqueId());
        if (r == null) return "Keine Handelsanfrage.";
        if (System.currentTimeMillis() - r.at() > REQUEST_TIMEOUT_MS) return "Die Anfrage ist abgelaufen.";
        Player from = Bukkit.getPlayer(r.from());
        if (from == null) return "Der Anfragende ist offline.";
        if (busy(from.getUniqueId()) || busy(to.getUniqueId())) return "Einer der beiden ist gerade beschäftigt.";
        if (!plugin.modes().modeOf(from.getUniqueId()).equals(plugin.modes().modeOf(to.getUniqueId()))) {
            return "Ihr seid gerade in verschiedenen Modi.";
        }
        start(from, to);
        return null;
    }

    private boolean busy(UUID id) {
        return inTrade(id) || plugin.pvp().isDueling(id);
    }

    private void start(Player a, Player b) {
        TradeSession s = new TradeSession(a.getUniqueId(), b.getUniqueId());
        s.ha.inv = Bukkit.createInventory(s.ha, 54, title(s.ha, a, b));
        s.hb.inv = Bukkit.createInventory(s.hb, 54, title(s.hb, b, a));
        sessions.put(a.getUniqueId(), s);
        sessions.put(b.getUniqueId(), s);
        refresh(s);
        a.openInventory(s.ha.inv);
        b.openInventory(s.hb.inv);
        Sfx.play(plugin, a, Sfx.Kind.TRADE);
        Sfx.play(plugin, b, Sfx.Kind.TRADE);
    }

    /**
     * Fenstertitel. Mit Grafik-Pack der Handelstisch (ChestBg „trade“) und darüber „Dein Angebot“ links, der Name des
     * Partners über seinem Tablett (ab x = 98, Spalte 5). Abstand aus Ui.width.
     */
    private net.kyori.adventure.text.Component title(TradeHolder h, Player self, Player partner) {
        if (!plugin.uiPack().active(self)) return Msg.parse("<dark_gray>Tausch mit " + partner.getName());
        h.themed = true;
        net.kyori.adventure.text.Component t = net.kyori.adventure.text.Component.text()
                .append(net.kyori.adventure.text.Component.text("Dein Angebot", net.kyori.adventure.text.format.TextColor.color(0xCFF2C8)))
                .append(de.kuby.kubyplugins.ui.Ui.space(Math.max(4, 98 - 8 - de.kuby.kubyplugins.ui.Ui.width("Dein Angebot", false))))
                .append(net.kyori.adventure.text.Component.text(partner.getName(), net.kyori.adventure.text.format.TextColor.color(0xC8DCF4)))
                .build();
        return de.kuby.kubyplugins.ui.ChestBg.title("trade", 6, t);
    }

    /** Spiegelt das Partner-Angebot, Geld, Lampen, Countdown und die Knöpfe. */
    private void refresh(TradeSession s) {
        for (UUID id : List.of(s.a, s.b)) {
            UUID other = s.other(id);
            Inventory mine = s.inv(id);
            Inventory theirs = s.inv(other);
            boolean themed = s.holder(id).themed;
            Player me = Bukkit.getPlayer(id), them = Bukkit.getPlayer(other);
            String themName = them == null ? "Partner" : them.getName();

            // alles außer dem eigenen Tablett neu setzen (ohne Pack: Glas als Rahmen)
            for (int slot = 0; slot < 54; slot++) {
                if (!ownOffer(slot)) mine.setItem(slot, themed ? null : Items.filler());
            }
            // Tablett des Partners spiegeln
            for (int row = 1; row <= 3; row++) {
                for (int c = 0; c < 4; c++) {
                    ItemStack it = theirs.getItem(row * 9 + c);
                    mine.setItem(row * 9 + 5 + c, it == null ? null : it.clone());
                }
            }

            boolean mineOk = s.confirmed(id), theirOk = s.confirmed(other);
            if (me != null) mine.setItem(HEAD_SELF, Items.head(me, "<#CFF2C8>Du", List.of("<gray>Links liegt dein Angebot")));
            if (them != null) mine.setItem(HEAD_OTHER, Items.head(them, "<#C8DCF4>" + themName, List.of("<gray>Rechts liegt sein Angebot")));
            mine.setItem(LAMP_SELF, ui(themed, mineOk ? "lamp_green" : "lamp_red", mineOk ? Material.LIME_DYE : Material.RED_DYE,
                    mineOk ? "<green>Du hast angenommen" : "<red>Du hast noch nicht angenommen", List.of()));
            mine.setItem(LAMP_OTHER, ui(themed, theirOk ? "lamp_green" : "lamp_red", theirOk ? Material.LIME_DYE : Material.RED_DYE,
                    theirOk ? "<green>" + themName + " hat angenommen" : "<red>" + themName + " hat noch nicht angenommen", List.of()));
            mine.setItem(SCALE, ui(themed, "scale", Material.GOLD_INGOT, "<gold>Handelstisch",
                    List.of("<gray>Leg deine Items auf das grüne Tablett", "<gray>und Geld mit den Münz-Knöpfen.",
                            "<gray>Beide nehmen an, dann 5 Sekunden", "<dark_gray>Jede Änderung setzt die Annahmen zurück")));

            // Countdown: vier Lampen in der Säule
            int lit = s.countdown < 0 ? 0 : Math.min(TIMER.length, TIMER_SECONDS - s.countdown);
            for (int i = 0; i < TIMER.length; i++) {
                boolean on = i < lit;
                if (themed || on) {
                    mine.setItem(TIMER[i], ui(themed, on ? "lamp_gold" : "lamp_off", on ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                            s.countdown >= 0 ? "<yellow>Abschluss in " + s.countdown + " s" : "<gray>Wartet auf beide", List.of()));
                }
            }

            // Geld
            long myMoney = s.money(id), theirMoney = s.money(other);
            mine.setItem(MONEY_SELF, ui(themed, "coins_full", Material.GOLD_INGOT, "<gold>Dein Geld: <white>" + Msg.coins(myMoney) + " $",
                    List.of("<gray>Kontostand: <white>" + Msg.coins(plugin.economy().balance(id)) + " $",
                            "<gray>Knöpfe rechts: hinzufügen", "<gray>Rechtsklick nimmt weg, Shift x10",
                            "<gray>Klick hier: Geld zurücknehmen")));
            for (int i = 0; i < MONEY_BTN.length; i++) {
                String step = Msg.coins(MONEY_STEP[i]);
                mine.setItem(MONEY_BTN[i], ui(themed, "coins_" + (i + 1), Material.GOLD_NUGGET, "<gold>+" + step + " $",
                        List.of("<gray>Linksklick: +" + step + " $", "<gray>Rechtsklick: -" + step + " $",
                                "<gray>Shift: zehnfach", "<dark_gray>Im Angebot: " + Msg.coins(myMoney) + " $")));
            }
            ItemStack otherMoney = ui(themed, theirMoney > 0 ? "coins_full" : "blank", Material.GOLD_INGOT,
                    "<gold>Geld von " + themName + ": <white>" + Msg.coins(theirMoney) + " $", List.of());
            mine.setItem(MONEY_OTHER, otherMoney);
            for (int slot = 41; slot <= 43; slot++) mine.setItem(slot, ui(themed, "blank", Material.GOLD_NUGGET,
                    "<gold>Geld von " + themName + ": <white>" + Msg.coins(theirMoney) + " $", List.of()));

            // Knopfreihe: je drei Felder, das mittlere zeigt das Bild
            List<String> status = new ArrayList<>();
            status.add("<gray>Du: " + (mineOk ? "<green>angenommen" : "<red>offen"));
            status.add("<gray>" + themName + ": " + (theirOk ? "<green>angenommen" : "<red>offen"));
            if (s.countdown >= 0) status.add("<yellow>Abschluss in " + s.countdown + " s");
            status.add("<dark_gray>Änderungen setzen Annahmen zurück");
            for (int slot = 45; slot <= 47; slot++) {
                mine.setItem(slot, ui(themed, slot == 46 ? (mineOk ? "ok_on" : "ok") : "blank", Material.LIME_CONCRETE,
                        mineOk ? "<green>✔ Angenommen" : "<green>✔ Annehmen",
                        List.of(mineOk ? "<gray>Warte auf " + themName : "<gray>Klick: Handel annehmen")));
            }
            for (int slot = 48; slot <= 50; slot++) {
                mine.setItem(slot, ui(themed, slot == 49 ? (s.countdown >= 0 ? "run" : "wait") : "blank", Material.CLOCK,
                        "<white>Status", status));
            }
            for (int slot = 51; slot <= 53; slot++) {
                mine.setItem(slot, ui(themed, slot == 52 ? "cancel" : "blank", Material.RED_CONCRETE, "<red>✘ Abbrechen",
                        List.of("<gray>Jederzeit möglich, alles geht zurück")));
            }
            if (!themed) {
                // ohne Pack: nur die mittleren Knöpfe als Block, Rest Glas
                for (int slot : new int[]{45, 47, 48, 50, 51, 53, 41, 42, 43}) mine.setItem(slot, Items.filler());
                if (theirMoney <= 0) mine.setItem(MONEY_OTHER, Items.filler());
            }
        }
    }

    /** Knopf oder Anzeige: mit Pack eigenes Bild kuby:trade/<model>, ohne Pack das Vanilla-Item. */
    private static ItemStack ui(boolean themed, String model, Material fallback, String name, List<String> lore) {
        ItemStack it = Items.make(themed ? Material.PAPER : fallback, name, lore);
        if (themed) {
            var meta = it.getItemMeta();
            meta.setItemModel(new org.bukkit.NamespacedKey("kuby", "trade/" + model));
            it.setItemMeta(meta);
        }
        return it;
    }

    /** Geld-Knopf: +/- Schritt (Shift x10), höchstens der Kontostand. Klick auf die Schale nimmt alles zurück. */
    public synchronized void money(Player p, int raw, boolean right, boolean shift) {
        TradeSession s = sessions.get(p.getUniqueId());
        if (s == null || s.closing) return;
        long cur = s.money(p.getUniqueId());
        long next;
        if (raw == MONEY_SELF) {
            next = 0;
        } else {
            long step = moneyStep(raw) * (shift ? 10 : 1);
            if (step <= 0) return;
            next = right ? Math.max(0, cur - step) : cur + step;
            long bal = plugin.economy().balance(p.getUniqueId());
            if (next > bal) {
                next = bal;
                if (cur >= bal) {
                    Msg.send(p, "<red>So viel Geld hast du nicht. <gray>(Kontostand " + Msg.coins(bal) + " $)");
                    Sfx.play(plugin, p, Sfx.Kind.ERROR);
                    return;
                }
            }
        }
        if (next == cur) return;
        s.money(p.getUniqueId(), next);
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        changed(s);
    }

    /** Wird nach jeder Änderung am Angebot aufgerufen. Stoppt einen laufenden Timer. */
    public synchronized void changed(TradeSession s) {
        if (s.closing) return;
        stopTimer(s);
        s.confirmA = false;
        s.confirmB = false;
        refresh(s);
    }

    public synchronized void confirm(Player p) {
        TradeSession s = sessions.get(p.getUniqueId());
        if (s == null || s.closing) return;
        if (p.getUniqueId().equals(s.a)) s.confirmA = true;
        else s.confirmB = true;
        if (s.bothConfirmed() && s.timer == null) startCountdown(s);
        else refresh(s);
    }

    public synchronized void cancel(Player p) {
        TradeSession s = sessions.get(p.getUniqueId());
        if (s != null) abort(s, "<gray>Handel abgebrochen.");
    }

    private void startCountdown(TradeSession s) {
        s.countdown = TIMER_SECONDS;
        s.timer = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> tick(s), 20L, 20L);
        notifyBoth(s, "<gold>Tausch wird abgeschlossen in <white>" + s.countdown + "<gold>... <gray>(Abbrechen jederzeit)");
        refresh(s);
    }

    private synchronized void tick(TradeSession s) {
        if (s.closing || !s.bothConfirmed() || s.timer == null) {
            stopTimer(s);
            return;
        }
        s.countdown--;
        for (UUID id : List.of(s.a, s.b)) {
            Player pl = Bukkit.getPlayer(id);
            if (pl != null) Sfx.play(plugin, pl, Sfx.Kind.TICK, 0.6f + (TIMER_SECONDS - s.countdown) * 0.2f);
        }
        if (s.countdown <= 0) {
            complete(s);
            return;
        }
        notifyBoth(s, "<gold>Tausch wird abgeschlossen in <white>" + s.countdown + "<gold>... <gray>(Abbrechen jederzeit)");
        refresh(s);
    }

    private void stopTimer(TradeSession s) {
        if (s.timer != null) {
            s.timer.cancel();
            s.timer = null;
        }
        s.countdown = -1;
    }

    private void notifyBoth(TradeSession s, String text) {
        for (UUID id : List.of(s.a, s.b)) {
            Player pl = Bukkit.getPlayer(id);
            if (pl != null) pl.sendActionBar(Msg.parse(text));
        }
    }

    /** Server stoppt: alle offenen Handel abbrechen, damit die angebotenen Items vor dem Speichern zurück sind. */
    public synchronized void shutdown() {
        for (TradeSession s : new java.util.HashSet<>(sessions.values())) abort(s, "<gray>Handel abgebrochen: der Server startet neu.");
    }

    /** Bricht ab und gibt jedem seine Angebote zurück. Mehrfacher Aufruf ist harmlos. */
    public synchronized void abort(TradeSession s, String message) {
        if (s.closing) return;
        s.closing = true;
        stopTimer(s);
        sessions.remove(s.a);
        sessions.remove(s.b);
        giveOffer(s.a, takeOffer(s.inv(s.a)));
        giveOffer(s.b, takeOffer(s.inv(s.b)));
        for (UUID id : List.of(s.a, s.b)) {
            Player pl = Bukkit.getPlayer(id);
            if (pl != null) {
                Msg.send(pl, message);
                pl.closeInventory();
            }
        }
    }

    private void complete(TradeSession s) {
        // Geld zuerst: reicht es bei einem nicht mehr, wird nichts getauscht
        if (s.moneyA > 0 || s.moneyB > 0) {
            if (plugin.economy().balance(s.a) < s.moneyA || plugin.economy().balance(s.b) < s.moneyB) {
                abort(s, "<red>Handel abgebrochen: <gray>nicht mehr genug Geld für das Angebot.");
                return;
            }
            if (s.moneyA > 0 && !plugin.economy().withdraw(s.a, s.moneyA)) {
                abort(s, "<red>Handel abgebrochen: <gray>Geld konnte nicht abgebucht werden.");
                return;
            }
            if (s.moneyB > 0 && !plugin.economy().withdraw(s.b, s.moneyB)) {
                plugin.economy().deposit(s.a, s.moneyA);
                abort(s, "<red>Handel abgebrochen: <gray>Geld konnte nicht abgebucht werden.");
                return;
            }
            plugin.economy().deposit(s.b, s.moneyA);
            plugin.economy().deposit(s.a, s.moneyB);
        }
        stopTimer(s);
        s.closing = true;
        sessions.remove(s.a);
        sessions.remove(s.b);
        List<ItemStack> fromA = takeOffer(s.inv(s.a));
        List<ItemStack> fromB = takeOffer(s.inv(s.b));
        giveOffer(s.b, fromA);
        giveOffer(s.a, fromB);
        for (UUID id : List.of(s.a, s.b)) {
            Player pl = Bukkit.getPlayer(id);
            if (pl != null) {
                Msg.send(pl, "<green>Tausch abgeschlossen!");
                Sfx.play(plugin, pl, Sfx.Kind.SUCCESS);
                pl.closeInventory();
            }
        }
        plugin.battlepass().progress(s.a, "trade", 1);
        plugin.battlepass().progress(s.b, "trade", 1);
    }

    private static List<ItemStack> takeOffer(Inventory inv) {
        List<ItemStack> items = new ArrayList<>();
        for (int row = 1; row <= 3; row++) {
            for (int c = 0; c < 4; c++) {
                int slot = row * 9 + c;
                ItemStack it = inv.getItem(slot);
                if (it != null && !it.getType().isAir()) items.add(it.clone());
                inv.setItem(slot, null);
            }
        }
        return items;
    }

    /** Ins Inventar, was nicht passt, oder bei Offline-Spielern direkt in die Abholbox. */
    private void giveOffer(UUID id, List<ItemStack> items) {
        Player pl = Bukkit.getPlayer(id);
        for (ItemStack it : items) {
            // tot: das Inventar wird gleich geleert, die Items wären weg
            if (pl == null || pl.isDead()) {
                plugin.abholbox().add(id, it);
            } else {
                pl.getInventory().addItem(it).values().forEach(rest -> plugin.abholbox().add(id, rest));
            }
        }
    }
}
