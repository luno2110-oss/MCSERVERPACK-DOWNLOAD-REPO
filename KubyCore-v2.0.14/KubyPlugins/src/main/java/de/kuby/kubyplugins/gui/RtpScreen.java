package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.SmallCaps;
import de.kuby.kubyplugins.util.Teleports;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * RTP-Menü (Luca 21.12.2026: „RTP-Menü, bei dem man zwischen Oberwelt, Nether und End wählen kann … der RTP im End wäre
 * bei den End Citys … jeder RTP soll ein Bild von der Dimension haben“). /rtp öffnet es. Drei Karten nebeneinander, jede
 * mit Bildfeld oben, Name, zwei Zeilen und „Los!“. Das Bildfeld zeigt bis zur Freigabe der großen Dimensions-Bilder das
 * Pack-Icon der Dimension. Ohne Grafik-Pack eine Truhe mit drei Feldern.
 */
public final class RtpScreen {

    public static final int W = 390, HEIGHT = 230;

    static final TextColor SKY = TextColor.color(0xE8F4FF), DIM = TextColor.color(0xB7C6D6), WHITE = TextColor.color(0xF4F4F4),
            GRAY = TextColor.color(0x8E8A84);

    public record Card(String name, String line1, String line2, KitData.Sprite icon, KitData.Box box, KitData.Box picture,
                       KitData.Button button, TextColor color, Consumer<Player> go) {}

    private RtpScreen() {
    }

    public static Canvas canvas(List<Card> cards) {
        Canvas c = new Canvas(W).heading("Zufalls-Teleport", SKY);
        c.box(0, 0, W, 44, KitData.Box.SKY);
        c.sprite(10, 7, KitData.Sprite.HB_DUO_RTP);
        c.headline(48, 8, "Zufalls-Teleport", SKY);
        c.text(48, 29, "Wähle eine Dimension, 3 Sekunden stillstehen", DIM, false);
        int cw = (W - 8) / 3, y = 48, ch = 176;
        for (int i = 0; i < cards.size(); i++) {
            Card k = cards.get(i);
            int x = i * (cw + 4);
            c.box(x, y, cw, ch, k.box());
            c.box(x + 5, y + 5, cw - 10, 78, k.picture(), Canvas.Z_BOX + 1);   // Bildkasten in der Karte: eine Ebene höher
            c.sprite(x + cw / 2 - k.icon().width / 2, y + 44 - k.icon().height / 2, k.icon());
            c.textCenter(x + cw / 2, y + 90, Canvas.fit(k.name(), true, cw - 12), k.color(), true);
            c.textCenter(x + cw / 2, y + 106, Canvas.fit(k.line1(), false, cw - 12), WHITE, false);
            c.textCenter(x + cw / 2, y + 118, Canvas.fit(k.line2(), false, cw - 12), DIM, false);
            int by = y + ch - KitData.BTN_H - 8;
            if (k.go() != null) {
                c.button(x + 8, by, cw - 16, k.button(), "Los!", WHITE, true);
                c.action(x + 8, by, cw - 16, KitData.BTN_H, k.go(), "Teleport: " + k.name());
            } else {
                c.smallButton(x + 8, by + 3, cw - 16, KitData.Small.GOLD_GRAY, "Nicht in diesem Modus", GRAY, false);
                c.action(x + 8, by + 3, cw - 16, KitData.SMALL_H, null, "Diese Dimension gibt es hier nicht");
            }
        }
        return c;
    }

    static List<Card> cards(KubyPlugins plugin, Player p) {
        int r = plugin.getConfig().getInt("rtp.radius", 5000), nr = plugin.getConfig().getInt("rtp.nether-radius", 1000);
        List<Card> out = new ArrayList<>();
        for (Teleports.Dim d : Teleports.Dim.values()) {
            Consumer<Player> go = p == null || Teleports.dimWorld(plugin, p, d) != null ? pl -> {
                UiDialog.close(pl);
                Teleports.randomTeleport(plugin, pl, d);
            } : null;
            out.add(card(d, go, r, nr));
        }
        return out;
    }

    static Card card(Teleports.Dim d, Consumer<Player> go, int r, int nr) {
        return switch (d) {
            case OVERWORLD -> new Card("Oberwelt", "Wälder, Berge, Meere", "bis " + num(r) + " Blöcke weit", KitData.Sprite.HB_IS_BIOM,
                    KitData.Box.MEADOW, KitData.Box.MOSS, KitData.Button.GREEN, TextColor.color(0xB8F08A), go);
            case NETHER -> new Card("Nether", "Festungen, Bastionen", "bis " + num(nr) + " Blöcke weit", KitData.Sprite.HB_ST_NETHER,
                    KitData.Box.EMBER_CARD, KitData.Box.BRICK, KitData.Button.RED, TextColor.color(0xFF9A6A), go);
            case END -> new Card("End", "Endstädte mit Elytren", "Landung an der Stadt", KitData.Sprite.HB_ST_END,
                    KitData.Box.PLUM_CARD, KitData.Box.PLUM, KitData.Button.PURPLE, TextColor.color(0xE0B8FF), go);
        };
    }

    static String num(int n) {
        return String.format(Locale.GERMANY, "%,d", n);
    }

    public static void open(KubyPlugins plugin, Player p) {
        if (!plugin.uiPack().active(p)) {
            new Menu(plugin).open(p);
            return;
        }
        UiDialog.show(p, canvas(cards(plugin, p)), HEIGHT);
    }

    /** Selbsttest: alle drei frei, End fehlt. */
    public static void samples(java.util.function.BiConsumer<String, java.util.function.Supplier<Canvas>> reg) {
        Consumer<Player> go = pl -> { };
        reg.accept("RTP", () -> canvas(List.of(card(Teleports.Dim.OVERWORLD, go, 5000, 1000),
                card(Teleports.Dim.NETHER, go, 5000, 1000), card(Teleports.Dim.END, go, 5000, 1000))));
        reg.accept("RTP ohne End", () -> canvas(List.of(card(Teleports.Dim.OVERWORLD, go, 25000, 1000),
                card(Teleports.Dim.NETHER, null, 5000, 1000), card(Teleports.Dim.END, null, 5000, 1000))));
    }

    /** Truhe ohne Grafik-Pack (Bedrock): drei Felder. */
    static final class Menu extends GuiMenu {
        Menu(KubyPlugins plugin) {
            super(plugin, Msg.parse("<dark_gray>" + SmallCaps.of("zufalls-teleport")), 3);
        }

        @Override
        protected void build(Player p) {
            for (int i = 0; i < 27; i++) set(i, Items.make(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()), null);
            Material[] icons = {Material.GRASS_BLOCK, Material.NETHERRACK, Material.END_STONE};
            int[] slots = {11, 13, 15};
            int r = plugin.getConfig().getInt("rtp.radius", 5000), nr = plugin.getConfig().getInt("rtp.nether-radius", 1000);
            for (Teleports.Dim d : Teleports.Dim.values()) {
                boolean ok = Teleports.dimWorld(plugin, p, d) != null;
                Card k = card(d, null, r, nr);
                List<String> lore = new ArrayList<>(List.of("<gray>" + k.line1(), "<gray>" + k.line2(), ""));
                lore.add(ok ? "<green>Klick: Los!" : "<red>Gibt es in diesem Modus nicht");
                set(slots[d.ordinal()], Items.make(icons[d.ordinal()], "<" + k.color().asHexString() + "><b>" + k.name(), lore),
                        ok ? e -> { p.closeInventory(); Teleports.randomTeleport(plugin, p, d); } : null);
            }
        }
    }
}
