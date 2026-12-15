package de.kuby.kubysmp.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.gui.GuiMenu;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubyplugins.util.SmallCaps;
import de.kuby.kubysmp.KubySMP;
import de.kuby.kubysmp.service.SkillService;
import de.kuby.kubysmp.service.SkillService.Klasse;
import de.kuby.kubysmp.service.SkillService.Skill;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Stats (nur SMP) als Trainingsraum: zehn Karten in zwei Spalten (jede Zeile eine Klasse) mit Stufe, Wirkung, Balken
 * und Knopf „Steigern“ (Preis in XP), oben Klasse und Lauftempo. Seit 15.12. kompakter (42 statt 54 px je Karte),
 * damit alles ohne Scrollen passt. Dazu das Fenster „Klasse wählen“. Ohne Grafik-Pack: Truhen mit denselben Werten.
 */
public final class SkillScreen {

    static final int W = 390, CARD_W = 192, CARD_H = 42, GAP = 3;
    static final TextColor SUB = TextColor.color(0x9FA1A7), DESC = TextColor.color(0xD1D2D5),
            LIME = TextColor.color(0xB5EC3C), WHITE = TextColor.color(0xF4F4F4), DIM = TextColor.color(0x6A7A88),
            GOLD = TextColor.color(0xF8D35A), GREEN = TextColor.color(0x7FE08A), AQUA = TextColor.color(0x7FD8FF);

    /** Ein Stat für die Ansicht: Klick null = ausgebaut. prio = Priority-Skill der eigenen Klasse. */
    public record Row(Skill skill, int level, int max, boolean prio, String effect, String next, String detail, long cost,
                      boolean affordable, boolean armed, Consumer<Player> upgrade) {}

    /** Eine Klasse im Wahl-Fenster. */
    public record ClassRow(Klasse klasse, boolean current, boolean armed, Consumer<Player> choose) {}

    /** Erster Klick fragt nach („Sicher?“), der zweite innerhalb von 8 Sekunden kauft. */
    private static final java.util.Map<java.util.UUID, Object> ARMED = new java.util.HashMap<>();
    private static final java.util.Map<java.util.UUID, Long> ARMED_AT = new java.util.HashMap<>();

    /** tempoFull = volle Tempo-Wirkung in Prozent (0 = noch keine Stufe), tempoPct = gewähltes Tempo. */
    public record View(long xp, boolean inSmp, Klasse klasse, List<Row> rows, int tempoFull, int tempoPct,
                       Consumer<Player> tempoCycle, Consumer<Player> classes) {}

    public record ClassView(long jewels, Klasse current, String price, boolean inSmp, List<ClassRow> rows) {}

    private final KubyPlugins plugin;

    public SkillScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private SkillService skills() {
        return KubySMP.get().skills();
    }

    /** Ohne Klasse kommt zuerst die Klassenwahl (Luca 15.12.). */
    public void open(Player p) {
        if (skills().klasse(p.getUniqueId()) == null) {
            openClasses(p);
            return;
        }
        if (!plugin.uiPack().active(p)) {
            new Chest(plugin, this).open(p);
            return;
        }
        UiDialog.show(p, canvas(view(p)), 300);
    }

    public void openClasses(Player p) {
        if (!plugin.uiPack().active(p)) {
            new ClassChest(plugin, this).open(p);
            return;
        }
        UiDialog.show(p, classCanvas(classView(p)), 300);
    }

    View view(Player p) {
        SkillService s = skills();
        java.util.UUID id = p.getUniqueId();
        long xp = plugin.stats().get(id).xp;
        boolean smp = s.inSmp(p);
        Klasse kl = s.klasse(id);
        List<Row> rows = new ArrayList<>();
        for (Skill k : Skill.values()) {
            int lv = s.level(id, k);
            long cost = s.cost(id, k);
            rows.add(new Row(k, lv, s.max(id, k), kl != null && kl.has(k), k.effect(lv), cost < 0 ? null : k.effect(lv + 1),
                    k.detail(lv), cost, smp && cost >= 0 && xp >= cost, armed(p, k), cost < 0 ? null : pl -> click(pl, k)));
        }
        return new View(xp, smp, kl, rows, s.tempoFull(id), s.tempoPercent(id), pl -> cycleTempo(pl, true), this::openClasses);
    }

    ClassView classView(Player p) {
        SkillService s = skills();
        Klasse cur = s.klasse(p.getUniqueId());
        List<ClassRow> rows = new ArrayList<>();
        for (Klasse k : Klasse.values()) {
            rows.add(new ClassRow(k, k == cur, armed(p, k), k == cur ? null : pl -> pick(pl, k)));
        }
        return new ClassView(plugin.jewels().balance(p.getUniqueId()), cur, s.switchPrice(p).label(), s.inSmp(p), rows);
    }

    /** Lauftempo eine Wahl weiter schalten (aus, jede Stufe, Speed I, voll). */
    void cycleTempo(Player p, boolean screen) {
        int pct = skills().cycleTempo(p);
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        Msg.send(p, "<gray>Lauftempo: <white>" + SkillService.tempoLabel(pct)
                + (pct == skills().tempoFull(p.getUniqueId()) ? " <gray>(voll)" : ""));
        if (screen) open(p);
    }

    private static boolean armed(Player p, Object k) {
        Long at = ARMED_AT.get(p.getUniqueId());
        return k == ARMED.get(p.getUniqueId()) && at != null && System.currentTimeMillis() - at < 8000;
    }

    private static void arm(Player p, Object k) {
        ARMED.put(p.getUniqueId(), k);
        ARMED_AT.put(p.getUniqueId(), System.currentTimeMillis());
    }

    void click(Player p, Skill k) {
        if (armed(p, k)) {
            ARMED.remove(p.getUniqueId());
            buy(p, k, true);
            return;
        }
        arm(p, k);
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        open(p);
    }

    /** Klasse: die erste Wahl sofort, ein Wechsel erst nach „Sicher?“. */
    void pick(Player p, Klasse k) {
        if (skills().klasse(p.getUniqueId()) != null && !armed(p, k)) {
            arm(p, k);
            Sfx.play(plugin, p, Sfx.Kind.CLICK);
            openClasses(p);
            return;
        }
        ARMED.remove(p.getUniqueId());
        choose(p, k, true);
    }

    void choose(Player p, Klasse k, boolean screen) {
        String err = skills().choose(p, k);
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + err);
            if (screen) openClasses(p);
            return;
        }
        Sfx.play(plugin, p, Sfx.Kind.LEVEL_UP);
        Msg.send(p, "<green>Deine Klasse: <white>" + k.label + "<green>. " + k.a.label + " " + Klasse.perk(k.a)
                + ", " + k.b.label + " " + Klasse.perk(k.b) + ".");
        if (screen) open(p);
    }

    void buy(Player p, Skill k, boolean screen) {
        String err = skills().upgrade(p, k);
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + err);
        } else {
            Sfx.play(plugin, p, Sfx.Kind.LEVEL_UP);
            Msg.send(p, "<green>" + k.label + " ist jetzt auf Stufe <white>" + skills().level(p.getUniqueId(), k)
                    + "<green>: <white>" + k.detail(skills().level(p.getUniqueId(), k)));
        }
        if (screen) open(p);
    }

    public static Canvas canvas(View v) {
        Canvas c = new Canvas(W).heading("Stats", LIME);
        c.box(0, 0, W, 48, KitData.Box.STEEL);
        c.icon(10, 8, KitData.Icon.EXPERIENCE, true);
        c.headline(50, 9, "Stats", LIME);
        if (!v.inSmp()) c.text(50, 31, "Wirken nur im SMP", GOLD, false);
        else if (v.klasse() != null) c.text(50, 31, Canvas.fit("Klasse " + v.klasse().label, false, 132), v.klasse().color, false);
        else c.text(50, 31, "Noch keine Klasse", GOLD, false);
        // Klasse und Lauftempo als kleine Knöpfe in der Mitte, XP rechts
        int bx = 188, bw = 96;
        c.smallButton(bx, 6, bw, KitData.Small.GOLD, "Klasse", WHITE, true);
        if (v.classes() != null) c.action(bx, 6, bw, 16, v.classes(), "Klasse wählen oder wechseln");
        if (v.tempoFull() > 0) {
            boolean on = v.tempoPct() > 0;
            c.smallButton(bx, 26, bw, on ? KitData.Small.GREEN : KitData.Small.DARK,
                    Canvas.fit("Tempo " + tempoShort(v.tempoPct()), true, bw - 10), on ? WHITE : DIM, true);
            if (v.tempoCycle() != null) c.action(bx, 26, bw, 16, v.tempoCycle(), "Lauftempo umschalten: aus, Speed I, voll");
        }
        c.textRight(378, 7, Msg.coins(v.xp()), LIME, true);
        c.textRight(378, 18, Canvas.caps("XP"), SUB, false);
        int y0 = 52;
        for (int i = 0; i < v.rows().size(); i++) {
            Row r = v.rows().get(i);
            int x = (i % 2) * (CARD_W + 6), y = y0 + (i / 2) * (CARD_H + GAP);
            boolean max = r.upgrade() == null;
            c.box(x, y, CARD_W, CARD_H, max ? KitData.Box.GOLD : KitData.Box.STEEL_CARD);
            c.icon(x + 8, y + 5, r.skill().icon, false);
            if (r.prio()) c.icon8(x + 19, y + 16, KitData.Icon.STAR);
            c.text(x + 30, y + 4, Canvas.fit(r.skill().label, true, 96), r.skill().color, true);
            c.textRight(x + CARD_W - 8, y + 4, max ? "MAX" : r.level() + "/" + r.max(), max ? GOLD : r.prio() ? GOLD : SUB, max);
            c.text(x + 30, y + 15, Canvas.fit(r.level() > 0 ? r.effect() : r.skill().line, false, CARD_W - 38),
                    r.level() > 0 ? WHITE : DIM, false);
            if (max) {
                c.bar(x + 8, y + 29, CARD_W - 16, 1, KitData.Fill.GOLD);
            } else {
                c.bar(x + 8, y + 29, 88, r.level() / (double) r.max(), KitData.Fill.GREEN);
                if (r.armed()) c.smallButton(x + 102, y + 24, 82, KitData.Small.GOLD, "Sicher?", WHITE, true);
                else c.smallButton(x + 102, y + 24, 82, r.affordable() ? KitData.Small.GREEN : KitData.Small.DARK,
                        Canvas.num(r.cost()) + " XP", r.affordable() ? WHITE : DIM, true);
                c.action(x, y, CARD_W, CARD_H, r.upgrade(), r.skill().label + " steigern: " + Msg.coins(r.cost())
                        + " XP. Nächste Stufe: " + r.next() + (r.level() > 0 ? ". Jetzt: " + r.detail() : ""));
            }
        }
        return c;
    }

    /** Kurz für den Knopf: „Aus“, „+16 %“, „Speed I“. */
    static String tempoShort(int pct) {
        if (pct <= 0) return "Aus";
        if (pct == SkillService.SPEED_I) return "Speed I";
        if (pct == SkillService.SPEED_II) return "Speed II";
        if (pct == SkillService.SPEED_III) return "Speed III";
        return "+" + pct + " %";
    }

    public static Canvas classCanvas(ClassView v) {
        Canvas c = new Canvas(W).heading("Klasse wählen", LIME);
        c.box(0, 0, W, 48, KitData.Box.STEEL);
        c.icon(10, 8, KitData.Icon.STAR, true);
        c.headline(50, 9, "Klasse wählen", LIME);
        c.text(50, 31, Canvas.fit(v.inSmp() ? "Zwei Skills: mehr Stufen oder billiger" : "Klassen wählst du im SMP",
                false, 200), v.inSmp() ? SUB : GOLD, false);
        c.textRight(378, 7, Canvas.fit(v.current() == null ? "Kostenlos" : v.price(), true, 100), GOLD, true);
        c.textRight(378, 18, Canvas.caps("Wechsel"), SUB, false);
        c.textRight(378, 31, Msg.coins(v.jewels()) + " Juwelen", AQUA, false);
        int y0 = 52, h = 40;
        for (int i = 0; i < v.rows().size(); i++) {
            ClassRow r = v.rows().get(i);
            Klasse k = r.klasse();
            int y = y0 + i * (h + GAP);
            c.box(0, y, W, h, r.current() ? KitData.Box.GOLD : KitData.Box.STEEL_CARD);
            c.icon(8, y + 5, k.icon, false);
            c.text(30, y + 4, k.label, k.color, true);
            c.text(30, y + 15, Canvas.fit(k.line, false, 250), DESC, false);
            c.icon(30, y + 23, k.a.icon, false);
            c.text(48, y + 27, Canvas.fit(k.a.label + " " + Klasse.perk(k.a), false, 120), WHITE, false);
            c.icon(170, y + 23, k.b.icon, false);
            c.text(188, y + 27, Canvas.fit(k.b.label + " " + Klasse.perk(k.b), false, 104), WHITE, false);
            if (r.current()) {
                c.smallButton(W - 92, y + 12, 84, KitData.Small.GOLD, "Deine", WHITE, true);
            } else {
                String label = r.armed() ? "Sicher?" : v.current() == null ? "Wählen" : "Wechseln";
                c.smallButton(W - 92, y + 12, 84, r.armed() ? KitData.Small.GOLD : KitData.Small.GREEN, label, WHITE, true);
                c.action(0, y, W, h, r.choose(), (v.current() == null ? "Klasse wählen: " : "Wechseln zu ") + k.label
                        + (v.current() == null ? "" : " (" + v.price() + ")"));
            }
        }
        return c;
    }

    /** Beispiele für den SELFTEST (längste Texte, höchste Preise, gemischte Stufen). */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        Klasse kl = Klasse.JAEGER;
        List<Row> rows = new ArrayList<>();
        for (Skill k : Skill.values()) {
            int max = kl.has(k) ? k.maxBonus() : k.max();
            int lv = k.ordinal() % 3 == 0 ? max : max - 1;
            boolean full = lv == max;
            rows.add(new Row(k, lv, max, kl.has(k), k.effect(lv), full ? null : k.effect(lv + 1), k.detail(lv),
                    full ? -1 : 999_999, true, k.ordinal() == 1, full ? null : no));
        }
        reg.accept("SMP Stats", () -> canvas(new View(999_999_999_999L, true, kl, rows, 60, 47, no, no)));
        reg.accept("SMP Stats Tempo aus", () -> canvas(new View(5_000, true, Klasse.ENTDECKER, rows, 24, 0, no, no)));
        List<Row> fresh = new ArrayList<>();
        for (Skill k : Skill.values()) fresh.add(new Row(k, 0, k.max(), false, k.effect(0), k.effect(1), k.detail(0), k.cost(0),
                false, false, no));
        reg.accept("SMP Stats neu", () -> canvas(new View(0, false, null, fresh, 0, 0, null, no)));
        List<ClassRow> cr = new ArrayList<>();
        for (Klasse k : Klasse.values()) cr.add(new ClassRow(k, k == Klasse.WAECHTER, k == Klasse.BERGMANN, k == Klasse.WAECHTER ? null : no));
        reg.accept("SMP Klasse wechseln", () -> classCanvas(new ClassView(999_999_999L, Klasse.WAECHTER, "550 Juwelen", true, cr)));
        List<ClassRow> first = new ArrayList<>();
        for (Klasse k : Klasse.values()) first.add(new ClassRow(k, false, false, no));
        reg.accept("SMP Klasse wählen", () -> classCanvas(new ClassView(0, null, "Kostenlos", false, first)));
    }

    static Material material(Skill k) {
        return switch (k) {
            case STAERKE -> Material.DIAMOND_SWORD;
            case SCHWERT -> Material.NETHERITE_SWORD;
            case BOGEN -> Material.BOW;
            case TEMPO -> Material.FEATHER;
            case VERTEIDIGUNG -> Material.IRON_CHESTPLATE;
            case LEBEN -> Material.GOLDEN_APPLE;
            case ABBAU -> Material.DIAMOND_PICKAXE;
            case AUSDAUER -> Material.COOKED_BEEF;
            case FLUG -> Material.ELYTRA;
            case LUNGE -> Material.NAUTILUS_SHELL;
        };
    }

    static Material material(Klasse k) {
        return switch (k) {
            case KRIEGER -> Material.NETHERITE_SWORD;
            case JAEGER -> Material.BOW;
            case WAECHTER -> Material.DIAMOND_CHESTPLATE;
            case BERGMANN -> Material.NETHERITE_PICKAXE;
            case ENTDECKER -> Material.COMPASS;
        };
    }

    /** Truhe ohne Grafik-Pack: je Klasse ein Paar nebeneinander. */
    static final class Chest extends GuiMenu {
        private static final int[] SLOTS = {10, 11, 13, 14, 16, 19, 21, 22, 24, 25};
        private final SkillScreen screen;

        Chest(KubyPlugins plugin, SkillScreen screen) {
            super(plugin, Msg.parse("<dark_gray>" + SmallCaps.of("Stats")), 4);
            this.screen = screen;
        }

        @Override
        protected void build(Player p) {
            View v = screen.view(p);
            set(4, Items.make(Material.EXPERIENCE_BOTTLE, "<green>" + SmallCaps.of("Deine XP"), List.of(
                    "<gray>XP: <green>" + Msg.coins(v.xp()),
                    v.inSmp() ? "<gray>Mit XP steigern, gilt nicht in Duellen." : "<gold>Stats wirken nur im SMP.")), null);
            set(2, Items.make(Material.NETHER_STAR, "<gold>Klasse" + (v.klasse() == null ? "" : ": " + v.klasse().label), List.of(
                    "<gray>Zwei Skills deiner Klasse (Stern) bekommen",
                    "<gray>mehr Stufen oder werden billiger.",
                    "<yellow>Klick: Klasse wählen oder wechseln")), e -> screen.openClasses(p));
            for (int i = 0; i < v.rows().size() && i < SLOTS.length; i++) {
                Row r = v.rows().get(i);
                List<String> lore = new ArrayList<>();
                if (r.prio()) lore.add("<gold>★ Skill deiner Klasse");
                lore.add("<gray>Stufe <white>" + r.level() + "/" + r.max());
                lore.add("<gray>Jetzt: <white>" + r.detail());
                if (r.upgrade() == null) {
                    lore.add("<gold>Ausgebaut!");
                } else {
                    lore.add("<gray>Nächste: <white>" + r.next());
                    lore.add((r.affordable() ? "<yellow>Klick: steigern für " : "<red>Kosten: ") + Msg.coins(r.cost()) + " XP");
                }
                Skill k = r.skill();
                set(SLOTS[i], Items.make(material(k), (r.prio() ? "<gold>★ " : "<white>") + k.label, lore), e -> {
                    screen.buy(p, k, false);
                    open(p);
                });
            }
            if (v.tempoFull() > 0) {
                set(6, Items.make(Material.SUGAR, "<aqua>Lauftempo", List.of(
                        "<gray>Jetzt: <white>" + SkillService.tempoLabel(v.tempoPct()),
                        "<gray>Voll: <white>" + SkillService.tempoLabel(v.tempoFull()),
                        "<yellow>Klick: umschalten (aus, Speed I, voll)")), e -> {
                    screen.cycleTempo(p, false);
                    open(p);
                });
            }
            addBack(p);
        }
    }

    /** Klassenwahl als Truhe. */
    static final class ClassChest extends GuiMenu {
        private final SkillScreen screen;

        ClassChest(KubyPlugins plugin, SkillScreen screen) {
            super(plugin, Msg.parse("<dark_gray>" + SmallCaps.of("Klasse wählen")), 3);
            this.screen = screen;
        }

        @Override
        protected void build(Player p) {
            ClassView v = screen.classView(p);
            for (int i = 0; i < v.rows().size(); i++) {
                ClassRow r = v.rows().get(i);
                Klasse k = r.klasse();
                List<String> lore = new ArrayList<>();
                lore.add("<gray>" + k.line);
                lore.add("<white>" + k.a.label + " <gold>" + Klasse.perk(k.a));
                lore.add("<white>" + k.b.label + " <gold>" + Klasse.perk(k.b));
                if (r.current()) lore.add("<gold>Deine Klasse");
                else if (r.armed()) lore.add("<gold>Nochmal klicken: wechseln (" + v.price() + ")");
                else lore.add("<yellow>Klick: " + (v.current() == null ? "wählen (kostenlos)" : "wechseln (" + v.price() + ")"));
                set(11 + i, Items.make(material(k), (r.current() ? "<gold>" : "<white>") + k.label, lore), r.current() ? null : e -> {
                    if (v.current() != null && !armed(p, k)) {
                        arm(p, k);
                        open(p);
                        return;
                    }
                    ARMED.remove(p.getUniqueId());
                    screen.choose(p, k, false);
                    if (KubySMP.get().skills().klasse(p.getUniqueId()) == k) screen.open(p);
                    else open(p);
                });
            }
            addBack(p);
        }
    }
}
