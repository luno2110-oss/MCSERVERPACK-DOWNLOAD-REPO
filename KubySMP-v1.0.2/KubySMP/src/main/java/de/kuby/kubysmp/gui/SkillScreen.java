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
import de.kuby.kubysmp.service.SkillService.Skill;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Stats (nur SMP) als Trainingsraum: acht Karten in zwei Spalten mit Stufe, Wirkung, Balken und Knopf
 * „Steigern“ (Preis in XP). Ohne Grafik-Pack: Truhe mit denselben Werten.
 */
public final class SkillScreen {

    static final int W = 390, CARD_W = 192, CARD_H = 54;
    static final TextColor SUB = TextColor.color(0x9FA1A7), DESC = TextColor.color(0xD1D2D5),
            LIME = TextColor.color(0xB5EC3C), WHITE = TextColor.color(0xF4F4F4), DIM = TextColor.color(0x6A7A88),
            GOLD = TextColor.color(0xF8D35A), GREEN = TextColor.color(0x7FE08A);

    /** Ein Stat für die Ansicht: Klick null = ausgebaut. */
    public record Row(Skill skill, int level, String effect, String next, long cost, boolean affordable, boolean armed,
                      Consumer<Player> upgrade) {}

    /** Erster Klick fragt nach („Sicher?“), der zweite innerhalb von 8 Sekunden kauft. */
    private static final java.util.Map<java.util.UUID, Skill> ARMED = new java.util.HashMap<>();
    private static final java.util.Map<java.util.UUID, Long> ARMED_AT = new java.util.HashMap<>();

    /** tempoFull = volle Tempo-Wirkung in Prozent (0 = noch keine Stufe), tempoPct = gewähltes Tempo. */
    public record View(long xp, boolean inSmp, int reserve, int reserveMax, List<Row> rows, int tempoFull, int tempoPct,
                       Consumer<Player> tempoCycle) {
        public View(long xp, boolean inSmp, int reserve, int reserveMax, List<Row> rows) {
            this(xp, inSmp, reserve, reserveMax, rows, 0, 0, null);
        }
    }

    private final KubyPlugins plugin;

    public SkillScreen(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private SkillService skills() {
        return KubySMP.get().skills();
    }

    public void open(Player p) {
        if (!plugin.uiPack().active(p)) {
            new Chest(plugin, this).open(p);
            return;
        }
        UiDialog.show(p, canvas(view(p)), 300);
    }

    View view(Player p) {
        SkillService s = skills();
        long xp = plugin.stats().get(p.getUniqueId()).xp;
        boolean smp = s.inSmp(p);
        List<Row> rows = new ArrayList<>();
        for (Skill k : Skill.values()) {
            int lv = s.level(p.getUniqueId(), k);
            long cost = k.cost(lv);
            rows.add(new Row(k, lv, k.effect(lv), cost < 0 ? null : k.effect(lv + 1), cost, smp && cost >= 0 && xp >= cost,
                    armed(p, k), cost < 0 ? null : pl -> click(pl, k)));
        }
        return new View(xp, smp, s.reserve(p.getUniqueId()), s.reserveMax(p.getUniqueId()), rows,
                s.tempoFull(p.getUniqueId()), s.tempoPercent(p.getUniqueId()), pl -> cycleTempo(pl, true));
    }

    /** Lauftempo eine Wahl weiter schalten (aus, jede Stufe, Speed I, voll). */
    void cycleTempo(Player p, boolean screen) {
        int pct = skills().cycleTempo(p);
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        Msg.send(p, "<gray>Lauftempo: <white>" + SkillService.tempoLabel(pct)
                + (pct == skills().tempoFull(p.getUniqueId()) ? " <gray>(voll)" : ""));
        if (screen) open(p);
    }

    private static boolean armed(Player p, Skill k) {
        Long at = ARMED_AT.get(p.getUniqueId());
        return k == ARMED.get(p.getUniqueId()) && at != null && System.currentTimeMillis() - at < 8000;
    }

    void click(Player p, Skill k) {
        if (armed(p, k)) {
            ARMED.remove(p.getUniqueId());
            buy(p, k, true);
            return;
        }
        ARMED.put(p.getUniqueId(), k);
        ARMED_AT.put(p.getUniqueId(), System.currentTimeMillis());
        Sfx.play(plugin, p, Sfx.Kind.CLICK);
        open(p);
    }

    void buy(Player p, Skill k, boolean screen) {
        String err = skills().upgrade(p, k);
        if (err != null) {
            Sfx.play(plugin, p, Sfx.Kind.ERROR);
            Msg.send(p, "<red>" + err);
        } else {
            Sfx.play(plugin, p, Sfx.Kind.LEVEL_UP);
            Msg.send(p, "<green>" + k.label + " ist jetzt auf Stufe <white>" + skills().level(p.getUniqueId(), k)
                    + "<green>: <white>" + k.effect(skills().level(p.getUniqueId(), k)));
        }
        if (screen) open(p);
    }

    public static Canvas canvas(View v) {
        Canvas c = new Canvas(W).heading("Stats", LIME);
        c.box(0, 0, W, 48, KitData.Box.STEEL);
        c.icon(10, 8, KitData.Icon.EXPERIENCE, true);
        c.headline(50, 9, "Stats", LIME);
        c.text(50, 31, v.inSmp() ? "Mit XP steigern · nicht in Duellen" : "Stats wirken nur im SMP", v.inSmp() ? SUB : GOLD, false);
        c.textRight(378, 7, Msg.coins(v.xp()), LIME, true);
        c.textRight(378, 18, Canvas.caps("XP"), SUB, false);
        if (v.reserveMax() > 0) c.textRight(378, 31, "Hunger-Vorrat " + v.reserve() + "/" + v.reserveMax(), DESC, false);
        int y0 = 52;
        for (int i = 0; i < v.rows().size(); i++) {
            Row r = v.rows().get(i);
            int x = (i % 2) * (CARD_W + 6), y = y0 + (i / 2) * (CARD_H + 3);
            boolean max = r.upgrade() == null;
            c.box(x, y, CARD_W, CARD_H, max ? KitData.Box.GOLD : KitData.Box.STEEL_CARD);
            c.icon(x + 8, y + 5, r.skill().icon, false);
            c.text(x + 30, y + 4, Canvas.fit(r.skill().label, true, 100), r.skill().color, true);
            c.textRight(x + CARD_W - 8, y + 4, max ? "MAX" : "Stufe " + r.level() + "/" + r.skill().max(), max ? GOLD : SUB, max);
            c.text(x + 30, y + 15, Canvas.fit(r.level() > 0 ? r.effect() : r.skill().line, false, CARD_W - 38),
                    r.level() > 0 ? WHITE : DIM, false);
            c.bar(x + 8, y + 26, CARD_W - 16, r.level() / (double) r.skill().max(), max ? KitData.Fill.GOLD : KitData.Fill.GREEN);
            if (max) {
                c.text(x + 8, y + 37, "Ausgebaut!", GOLD, true);
            } else {
                c.text(x + 8, y + 33, Canvas.fit("Nächste:", false, 80), SUB, false);
                c.text(x + 8, y + 43, Canvas.fit(r.next(), false, 92), DESC, false);
                if (r.armed()) c.smallButton(x + 102, y + 35, 82, KitData.Small.GOLD, "Sicher?", WHITE, true);
                else c.smallButton(x + 102, y + 35, 82, r.affordable() ? KitData.Small.GREEN : KitData.Small.DARK,
                        Canvas.num(r.cost()) + " XP", r.affordable() ? WHITE : DIM, true);
                c.action(x, y, CARD_W, CARD_H, r.upgrade(), r.skill().label + " steigern: " + Msg.coins(r.cost()) + " XP");
            }
        }
        if (v.tempoFull() > 0) {
            int y = y0 + 4 * (CARD_H + 3);
            boolean full = v.tempoPct() >= v.tempoFull();
            c.box(0, y, W, 26, KitData.Box.STEEL_CARD);
            c.icon(8, y + 5, Skill.TEMPO.icon, false);
            c.text(30, y + 4, "Lauftempo", Skill.TEMPO.color, true);
            c.text(30, y + 14, Canvas.fit("Jetzt: " + SkillService.tempoLabel(v.tempoPct()) + (full ? " (voll)" : ""),
                    false, 230), v.tempoPct() > 0 ? WHITE : DIM, false);
            c.smallButton(W - 98, y + 5, 90, v.tempoPct() > 0 ? KitData.Small.GREEN : KitData.Small.DARK, "Umschalten", WHITE, true);
            if (v.tempoCycle() != null) c.action(0, y, W, 26, v.tempoCycle(), "Lauftempo umschalten: aus, Speed I, voll");
        }
        return c;
    }

    /** Beispiele für den SELFTEST (längste Texte, höchste Preise, gemischte Stufen). */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> no = p -> { };
        List<Row> rows = new ArrayList<>();
        for (Skill k : Skill.values()) {
            int lv = k.ordinal() % 3 == 0 ? k.max() : k.max() - 1;
            boolean max = lv == k.max();
            rows.add(new Row(k, lv, k.effect(lv), max ? null : k.effect(lv + 1), max ? -1 : 999_999, true, k.ordinal() == 1,
                    max ? null : no));
        }
        reg.accept("SMP Stats", () -> canvas(new View(999_999_999_999L, true, 20, 20, rows, 40, 20, no)));
        reg.accept("SMP Stats Tempo aus", () -> canvas(new View(5_000, true, 0, 0, rows, 24, 0, no)));
        List<Row> fresh = new ArrayList<>();
        for (Skill k : Skill.values()) fresh.add(new Row(k, 0, k.effect(0), k.effect(1), k.cost(0), false, false, no));
        reg.accept("SMP Stats neu", () -> canvas(new View(0, false, 0, 0, fresh)));
    }

    /** Truhe ohne Grafik-Pack. */
    static final class Chest extends GuiMenu {
        private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 22};
        private static final Material[] ICONS = {Material.DIAMOND_SWORD, Material.IRON_CHESTPLATE, Material.GOLDEN_APPLE,
                Material.FEATHER, Material.COOKED_BEEF, Material.NAUTILUS_SHELL, Material.ELYTRA, Material.DIAMOND_PICKAXE};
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
                    v.inSmp() ? "<gray>Mit XP steigern, gilt nicht in Duellen." : "<gold>Stats wirken nur im SMP.",
                    v.reserveMax() > 0 ? "<gray>Hunger-Vorrat: <white>" + v.reserve() + "/" + v.reserveMax() : "")), null);
            for (int i = 0; i < v.rows().size() && i < SLOTS.length; i++) {
                Row r = v.rows().get(i);
                List<String> lore = new ArrayList<>();
                lore.add("<gray>Stufe <white>" + r.level() + "/" + r.skill().max());
                lore.add("<gray>Jetzt: <white>" + r.effect());
                if (r.upgrade() == null) {
                    lore.add("<gold>Ausgebaut!");
                } else {
                    lore.add("<gray>Nächste: <white>" + r.next());
                    lore.add((r.affordable() ? "<yellow>Klick: steigern für " : "<red>Kosten: ") + Msg.coins(r.cost()) + " XP");
                }
                Skill k = r.skill();
                set(SLOTS[i], Items.make(ICONS[i], "<white>" + k.label, lore), e -> {
                    screen.buy(p, k, false);
                    open(p);
                });
            }
            if (v.tempoFull() > 0) {
                set(24, Items.make(Material.SUGAR, "<aqua>Lauftempo", List.of(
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
}
