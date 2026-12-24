package de.kuby.kubyplugins.ui;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/** Zeichenstift des Itemshops: wie {@link JewelUi}, Bilder zuerst aus {@link ItemShopArt}, sonst aus dem Juwelenshop. */
public final class ItemShopUi extends JewelUi {

    /** Gekaufte und vom Markt genommene Artikel stehen dunkler da. */
    private static final TextColor PALE = TextColor.color(0x85858f);

    public ItemShopUi(String heading) {
        super(heading);
    }

    @Override
    public void plate(String name, boolean dark) {
        c.itemShopPlate(name);
    }

    @Override
    public void art(String name, int x, int y, int z) {
        if (ItemShopArt.get(name) != null) c.itemShopArt(x, y, name, z);
        else super.art(name, x, y, z);
    }

    /** Die Tasten haben links, rechts und unten 3 px Schatten, oben keinen Rand. */
    @Override
    public void button(int x, int y, int w, int h, String skin) {
        art("btn_" + w + "_" + h + "_" + skin, x - 3, y, Canvas.Z_BUTTON);
    }

    @Override
    public void fx(String scene, int x, int y) {
        c.itemShopFx(scene, x, y);
    }

    /** Artikelbild mit der Mitte cx; Materialien ohne Bild im Bogen (im Editor ergänzt) kommen aus den vorhandenen Item-Bildern. */
    public void item(int cx, int y, String id, Material material, int size, boolean pale) {
        TextColor tint = pale ? PALE : NamedTextColor.WHITE;
        if (c.itemShopItem(cx - (size + 1) / 2, y, id, size, tint)) return;
        c.item(cx - 16, y + (size - 32) / 2, material, true, KitData.Icon.PAPER, tint);
    }

    /** Taste: Klickfläche nach außen auf ganze Zeilen gerundet, damit auch flache Tasten gut zu treffen sind. */
    public void press(int x, int y, int w, int h, String tip, Consumer<Player> click) {
        int top = y / 9 * 9, bottom = (y + h + 8) / 9 * 9;
        hit(x, top, w, bottom - top, tip, click);
    }
}
