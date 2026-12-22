package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Zeichen der UI-2.0-Grafiken des Hauptmenüs (Archiv „Kuby-Menu-Test“). ERZEUGT von tools/build_ui2_menu.py aus
 * tools/assets/ui2/menu/assets/, nicht von Hand ändern: Codepunkte, Größen in GUI-Pixeln und der tatsächliche Vorschub
 * je Teil (letzte deckende Spalte) passen genau zu den Schriften im Pack.
 */
public final class MenuArt {
    private MenuArt() {}

    /** Erstes Zeichen des Rahmens (6 × 8 Zellen zu 60 × 36, wie die Fläche der Belohnungs-Seite). */
    public static final int FRAME = 0xF500;

    /** Durchsichtiges Zeichen (1 × 9 px, Vorschub 1, nur k/b0): spannt die unsichtbaren Klickreihen auf. */
    public static final char HIT = 0xF5FF;

    /**
     * Grafik: Fläche (Schrift k/b, verschiebbar bis 53 px) oder Symbol (k/h, bis 8 px); erstes Zeichen; Größe; Teile
     * nebeneinander (cols) und deren Größe (pw × ph); je Teil (Zeile für Zeile) der Vorschub und die erste und letzte
     * sichtbare Zeile (top bis bot, ohne durchsichtige Ränder; für die Zeilen-Zuordnung im Canvas).
     */
    public record Art(String name, boolean bg, int code, int w, int h, int cols, int pw, int ph, int[] adv, int[] top,
                      int[] bot) {
        public int rows() {
            return h / ph;
        }
    }

    private static final Map<String, Art> ART = new LinkedHashMap<>();

    private static void put(Art a) {
        ART.put(a.name(), a);
    }

    static {
        put(new Art("rahmen", true, 0xF500, 360, 288, 6, 60, 36, new int[]{61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61}, new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, new int[]{36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36}));
        put(new Art("tabs", true, 0xF530, 348, 25, 6, 58, 25, new int[]{59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2}, new int[]{25, 25, 25, 25, 25, 25}));
        put(new Art("tabs_kurz", true, 0xF536, 288, 25, 6, 48, 25, new int[]{49, 49, 49, 49, 49, 47}, new int[]{2, 2, 2, 2, 2, 2}, new int[]{25, 25, 25, 25, 25, 25}));
        put(new Art("marke", true, 0xF53C, 104, 9, 2, 52, 9, new int[]{53, 53}, new int[]{0, 0}, new int[]{9, 9}));
        put(new Art("marke_kurz", true, 0xF53E, 84, 9, 1, 84, 9, new int[]{85}, new int[]{0}, new int[]{9}));
        put(new Art("pager", true, 0xF53F, 64, 25, 2, 32, 25, new int[]{33, 31}, new int[]{2, 2}, new int[]{25, 25}));
        put(new Art("taste", true, 0xF541, 88, 29, 2, 44, 29, new int[]{45, 43}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("karte", true, 0xF543, 72, 69, 1, 72, 69, new int[]{71}, new int[]{2}, new int[]{68}));
        put(new Art("schliessen", true, 0xF544, 26, 25, 1, 26, 25, new int[]{25}, new int[]{2}, new int[]{25}));
        put(new Art("schwerter", false, 0xEB00, 43, 41, 1, 43, 41, new int[]{42}, new int[]{1}, new int[]{40}));
        put(new Art("titel_de_0", false, 0xEB01, 66, 22, 1, 66, 22, new int[]{67}, new int[]{3}, new int[]{22}));
        put(new Art("titel_de_1", false, 0xEB02, 66, 22, 1, 66, 22, new int[]{67}, new int[]{0}, new int[]{22}));
        put(new Art("titel_en_0", false, 0xEB03, 66, 22, 1, 66, 22, new int[]{65}, new int[]{3}, new int[]{22}));
        put(new Art("titel_en_1", false, 0xEB04, 66, 22, 1, 66, 22, new int[]{63}, new int[]{3}, new int[]{22}));
        put(new Art("gold", false, 0xEB05, 19, 16, 1, 19, 16, new int[]{19}, new int[]{1}, new int[]{15}));
        put(new Art("juwelen", false, 0xEB06, 13, 15, 1, 13, 15, new int[]{13}, new int[]{0}, new int[]{15}));
        put(new Art("ui_schliessen", false, 0xEB07, 11, 11, 1, 11, 11, new int[]{12}, new int[]{0}, new int[]{11}));
        put(new Art("spawn", false, 0xEB08, 24, 23, 1, 24, 23, new int[]{24}, new int[]{2}, new int[]{21}));
        put(new Art("wildnis", false, 0xEB09, 24, 23, 1, 24, 23, new int[]{22}, new int[]{1}, new int[]{23}));
        put(new Art("homes", false, 0xEB0A, 24, 23, 1, 24, 23, new int[]{24}, new int[]{1}, new int[]{22}));
        put(new Art("enderchest", false, 0xEB0B, 20, 23, 1, 20, 23, new int[]{20}, new int[]{3}, new int[]{21}));
        put(new Art("guide", false, 0xEB0C, 23, 21, 1, 23, 21, new int[]{23}, new int[]{1}, new int[]{20}));
        put(new Art("regeln", false, 0xEB0D, 23, 21, 1, 23, 21, new int[]{22}, new int[]{1}, new int[]{21}));
        put(new Art("support", false, 0xEB0E, 23, 21, 1, 23, 21, new int[]{23}, new int[]{2}, new int[]{20}));
        put(new Art("einstellungen", false, 0xEB0F, 19, 21, 1, 19, 21, new int[]{19}, new int[]{2}, new int[]{19}));
        put(new Art("hinweis", false, 0xEB10, 17, 17, 1, 17, 17, new int[]{17}, new int[]{1}, new int[]{17}));
        put(new Art("links", false, 0xEB11, 8, 11, 1, 8, 11, new int[]{9}, new int[]{0}, new int[]{11}));
        put(new Art("rechts", false, 0xEB12, 8, 11, 1, 8, 11, new int[]{8}, new int[]{0}, new int[]{11}));
        put(new Art("spawner", false, 0xEB13, 58, 47, 1, 58, 47, new int[]{49}, new int[]{2}, new int[]{47}));
        put(new Art("quests", false, 0xEB14, 58, 47, 1, 58, 47, new int[]{56}, new int[]{3}, new int[]{46}));
        put(new Art("stats", false, 0xEB15, 58, 47, 1, 58, 47, new int[]{49}, new int[]{2}, new int[]{47}));
        put(new Art("duelle", false, 0xEB16, 58, 47, 1, 58, 47, new int[]{53}, new int[]{3}, new int[]{46}));
        put(new Art("turnier", false, 0xEB17, 58, 47, 1, 58, 47, new int[]{43}, new int[]{2}, new int[]{47}));
        put(new Art("trophaeen", false, 0xEB18, 58, 47, 1, 58, 47, new int[]{53}, new int[]{2}, new int[]{47}));
        put(new Art("versicherung", false, 0xEB19, 58, 47, 1, 58, 47, new int[]{49}, new int[]{2}, new int[]{47}));
        put(new Art("battlepass", false, 0xEB1A, 58, 47, 1, 58, 47, new int[]{56}, new int[]{3}, new int[]{46}));
        put(new Art("duo_rtp", false, 0xEB1B, 58, 47, 1, 58, 47, new int[]{57}, new int[]{3}, new int[]{46}));
        put(new Art("shop", false, 0xEB1C, 58, 47, 1, 58, 47, new int[]{56}, new int[]{3}, new int[]{46}));
        put(new Art("markt", false, 0xEB1D, 58, 47, 1, 58, 47, new int[]{56}, new int[]{3}, new int[]{46}));
        put(new Art("wirtschaft", false, 0xEB1E, 58, 47, 1, 58, 47, new int[]{55}, new int[]{3}, new int[]{46}));
        put(new Art("boerse", false, 0xEB1F, 58, 47, 1, 58, 47, new int[]{56}, new int[]{3}, new int[]{46}));
        put(new Art("xp_shop", false, 0xEB20, 58, 47, 1, 58, 47, new int[]{50}, new int[]{3}, new int[]{46}));
        put(new Art("taeglich", false, 0xEB21, 58, 47, 1, 58, 47, new int[]{52}, new int[]{3}, new int[]{46}));
        put(new Art("team", false, 0xEB22, 58, 47, 1, 58, 47, new int[]{52}, new int[]{3}, new int[]{46}));
        put(new Art("tagespot", false, 0xEB23, 58, 47, 1, 58, 47, new int[]{51}, new int[]{3}, new int[]{46}));
        put(new Art("freunde", false, 0xEB24, 58, 47, 1, 58, 47, new int[]{57}, new int[]{3}, new int[]{46}));
        put(new Art("gluecksrad", false, 0xEB25, 58, 47, 1, 58, 47, new int[]{50}, new int[]{3}, new int[]{46}));
        put(new Art("spielzeit", false, 0xEB26, 58, 47, 1, 58, 47, new int[]{47}, new int[]{2}, new int[]{47}));
        put(new Art("titel", false, 0xEB27, 58, 47, 1, 58, 47, new int[]{57}, new int[]{10}, new int[]{38}));
        put(new Art("kits", false, 0xEB28, 58, 47, 1, 58, 47, new int[]{52}, new int[]{2}, new int[]{47}));
        put(new Art("kosmetik", false, 0xEB29, 58, 47, 1, 58, 47, new int[]{55}, new int[]{3}, new int[]{46}));
        put(new Art("statistik", false, 0xEB2A, 58, 47, 1, 58, 47, new int[]{53}, new int[]{3}, new int[]{46}));
        put(new Art("cookie_clicker", false, 0xEB2B, 58, 47, 1, 58, 47, new int[]{53}, new int[]{2}, new int[]{46}));
        put(new Art("erfolge", false, 0xEB2C, 58, 47, 1, 58, 47, new int[]{49}, new int[]{2}, new int[]{47}));
    }

    /** Grafik nach Dateiname (ohne .png), null wenn unbekannt. */
    public static Art get(String name) {
        return ART.get(name);
    }

    public static Map<String, Art> all() {
        return ART;
    }
}
