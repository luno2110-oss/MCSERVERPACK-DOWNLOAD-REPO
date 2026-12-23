package de.kuby.kubyplugins.ui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import java.util.List;

/**
 * Eigener Hintergrund für Truhen-Fenster: ein Zeichen der Schrift kuby:chest (Bild 176 px breit, so hoch wie das
 * Fenster) vor dem Titel, verschoben auf die linke obere Ecke des Fensters. Bilder: tools/build_chest_bg.py.
 * Nur für Spieler mit Pack verwenden, sonst stehen Kästchen im Titel.
 */
public final class ChestBg {

    /** Farbwelten in der Reihenfolge von build_chest_bg.THEMES. */
    public static final List<String> THEMES = List.of("market", "shop", "storage", "pickup", "heads", "sell", "steel", "sky", "trade");

    private static final Key FONT = Key.key("kuby", "chest");

    /** Fenster mit Titelschild und Symbol-Leiste, in der Reihenfolge von build_chest2.FENSTER und build_chest3.FENSTER. */
    public static final List<String> WINDOWS = List.of("markt", "orders", "abholbox", "anbieten", "verkaufen",
            "enderchest", "teamlager", "totenkiste", "laden", "dein_laden", "koepfe",
            "rucksack1", "rucksack2", "rucksack3", "rucksack4", "rucksack5", "rucksack6");

    private ChestBg() {
    }

    /** Titel für ein Fenster aus WINDOWS (tools/build_chest2.py): der Name steht schon im Bild, deutsch oder englisch.
     *  Weiß ist Pflicht: ohne Farbe malt der Client den Titel in 404040 und das Bild wäre fast schwarz. */
    public static Component window(String name, boolean english) {
        int i = WINDOWS.indexOf(name);
        if (i < 0) throw new IllegalArgumentException("Unbekanntes Fenster: " + name);
        return Component.text("\uF808" + (char) (0xE100 + 2 * i + (english ? 1 : 0)) + "\uF8A9", net.kyori.adventure.text.format.NamedTextColor.WHITE).font(FONT);
    }

    /** Titel für p: mit Pack das Fenster aus WINDOWS, sonst der einfache Titel (MiniMessage, deutsch) in seiner Sprache. */
    public static Component windowOr(boolean pack, String name, org.bukkit.entity.Player p, String title) {
        boolean english = de.kuby.kubyplugins.util.I18n.english(p);
        if (pack) return window(name, english);
        Component t = de.kuby.kubyplugins.util.Msg.parse(title);
        return english ? de.kuby.kubyplugins.util.I18n.tr(t) : t;
    }

    /** Titel mit Hintergrund; unbekannte Farbwelt oder Reihen außerhalb 1..6: Titel unverändert. */
    public static Component title(String theme, int rows, Component title) {
        int t = THEMES.indexOf(theme);
        if (t < 0 || rows < 1 || rows > 6) return title;
        String bg = "" + (char) (0xE000 + 8 * t + rows) + "";
        // Hintergrund und Titel nebeneinander: hängt der Titel am Hintergrund-Zeichen, erbt er dessen Schrift (nur
        // Hintergrund-Bilder, keine Buchstaben) und zeigt Rechtecke (v2.07, Abholboxen)
        return Component.text().append(Component.text(bg).font(FONT)).append(title).build();
    }
}
