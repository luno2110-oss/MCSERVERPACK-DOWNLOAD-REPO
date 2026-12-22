package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Zeichen der UI-2.0-Grafiken: Hauptmenü (Name ohne Vorsatz), Homes („homes/…“), Battlepass und Quests („pass/…“). ERZEUGT von
 * tools/build_ui2_menu.py aus tools/assets/ui2/, nicht von Hand ändern: Codepunkte, Größen in GUI-Pixeln und der tatsächliche Vorschub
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
        menu();
        homes();
        pass();
    }

    private static void menu() {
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

    private static void homes() {
        put(new Art("homes/home", true, 0xF545, 174, 37, 3, 58, 37, new int[]{59, 59, 57}, new int[]{1, 1, 1}, new int[]{37, 37, 37}));
        put(new Art("homes/home_rot", true, 0xF548, 174, 37, 3, 58, 37, new int[]{59, 59, 57}, new int[]{1, 1, 1}, new int[]{37, 37, 37}));
        put(new Art("homes/frei", true, 0xF54B, 174, 37, 3, 58, 37, new int[]{59, 59, 57}, new int[]{1, 1, 1}, new int[]{37, 37, 37}));
        put(new Art("homes/neu", true, 0xF54E, 174, 27, 3, 58, 27, new int[]{59, 59, 57}, new int[]{1, 1, 1}, new int[]{27, 27, 27}));
        put(new Art("homes/kaufen", true, 0xF551, 174, 27, 3, 58, 27, new int[]{59, 59, 57}, new int[]{1, 1, 1}, new int[]{27, 27, 27}));
        put(new Art("homes/neu_breit", true, 0xF554, 350, 27, 5, 70, 27, new int[]{71, 71, 71, 71, 66}, new int[]{1, 1, 1, 1, 1}, new int[]{27, 27, 27, 27, 27}));
        put(new Art("homes/meer", true, 0xF559, 345, 72, 5, 69, 36, new int[]{70, 70, 70, 70, 66, 70, 70, 70, 70, 66}, new int[]{1, 1, 1, 1, 1, 0, 0, 0, 0, 0}, new int[]{36, 36, 36, 36, 36, 36, 36, 36, 36, 36}));
        put(new Art("homes/pfeil", true, 0xF563, 28, 16, 1, 28, 16, new int[]{29}, new int[]{0}, new int[]{16}));
        put(new Art("homes/aus", true, 0xF564, 28, 16, 1, 28, 16, new int[]{29}, new int[]{0}, new int[]{16}));
        put(new Art("homes/edit", true, 0xF565, 14, 14, 1, 14, 14, new int[]{15}, new int[]{0}, new int[]{14}));
        put(new Art("homes/loeschen", true, 0xF566, 14, 14, 1, 14, 14, new int[]{15}, new int[]{0}, new int[]{14}));
        put(new Art("homes/sicher", true, 0xF567, 14, 14, 1, 14, 14, new int[]{15}, new int[]{0}, new int[]{14}));
        put(new Art("homes/fassung", true, 0xF568, 82, 8, 1, 82, 8, new int[]{83}, new int[]{0}, new int[]{8}));
        put(new Art("homes/homes", false, 0xEB2D, 46, 42, 1, 46, 42, new int[]{45}, new int[]{2}, new int[]{42}));
        put(new Art("homes/titel", false, 0xEB2E, 74, 22, 1, 74, 22, new int[]{75}, new int[]{3}, new int[]{22}));
        put(new Art("homes/ui_bett", false, 0xEB2F, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("homes/ui_frei", false, 0xEB30, 28, 28, 1, 28, 28, new int[]{28}, new int[]{1}, new int[]{28}));
        put(new Art("homes/ui_plus", false, 0xEB31, 17, 17, 1, 17, 17, new int[]{18}, new int[]{0}, new int[]{17}));
        put(new Art("homes/ui_xp", false, 0xEB32, 18, 20, 1, 18, 20, new int[]{18}, new int[]{0}, new int[]{20}));
        put(new Art("homes/ui_stift", false, 0xEB33, 11, 11, 1, 11, 11, new int[]{11}, new int[]{0}, new int[]{11}));
        put(new Art("homes/ui_papierkorb", false, 0xEB34, 11, 11, 1, 11, 11, new int[]{11}, new int[]{0}, new int[]{11}));
        put(new Art("homes/hinweis", false, 0xEB35, 11, 11, 1, 11, 11, new int[]{11}, new int[]{0}, new int[]{11}));
        put(new Art("homes/ui_zurueck", false, 0xEB36, 9, 12, 1, 9, 12, new int[]{10}, new int[]{0}, new int[]{12}));
        put(new Art("homes/ui_zurueck_inaktiv", false, 0xEB37, 9, 12, 1, 9, 12, new int[]{10}, new int[]{0}, new int[]{12}));
        put(new Art("homes/ui_weiter", false, 0xEB38, 9, 12, 1, 9, 12, new int[]{9}, new int[]{0}, new int[]{12}));
        put(new Art("homes/ui_weiter_inaktiv", false, 0xEB39, 9, 12, 1, 9, 12, new int[]{10}, new int[]{0}, new int[]{12}));
        put(new Art("homes/gold", false, 0xEB3A, 1, 7, 1, 1, 7, new int[]{2}, new int[]{0}, new int[]{4}));
        put(new Art("homes/kerbe", false, 0xEB3B, 1, 7, 1, 1, 7, new int[]{2}, new int[]{0}, new int[]{4}));
    }

    private static void pass() {
        put(new Art("pass/btn_105_23_dark", true, 0xF600, 111, 29, 3, 37, 29, new int[]{38, 38, 36}, new int[]{2, 2, 2}, new int[]{29, 29, 29}));
        put(new Art("pass/btn_111_23_dark", true, 0xF603, 117, 29, 3, 39, 29, new int[]{40, 40, 38}, new int[]{2, 2, 2}, new int[]{29, 29, 29}));
        put(new Art("pass/btn_111_23_gold", true, 0xF606, 117, 29, 3, 39, 29, new int[]{40, 40, 38}, new int[]{2, 2, 2}, new int[]{29, 29, 29}));
        put(new Art("pass/btn_111_23_off", true, 0xF609, 117, 29, 3, 39, 29, new int[]{40, 40, 38}, new int[]{2, 2, 2}, new int[]{29, 29, 29}));
        put(new Art("pass/btn_126_23_blue", true, 0xF60C, 132, 29, 2, 66, 29, new int[]{67, 65}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_126_23_gold", true, 0xF60E, 132, 29, 2, 66, 29, new int[]{67, 65}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_150_23_gold", true, 0xF610, 156, 29, 2, 78, 29, new int[]{79, 77}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_150_23_green", true, 0xF612, 156, 29, 2, 78, 29, new int[]{79, 77}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_150_23_royal", true, 0xF614, 156, 29, 2, 78, 29, new int[]{79, 77}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_168_23_dark", true, 0xF616, 174, 29, 3, 58, 29, new int[]{59, 59, 57}, new int[]{2, 2, 2}, new int[]{29, 29, 29}));
        put(new Art("pass/btn_168_23_gold", true, 0xF619, 174, 29, 3, 58, 29, new int[]{59, 59, 57}, new int[]{2, 2, 2}, new int[]{29, 29, 29}));
        put(new Art("pass/btn_20_16_blue", true, 0xF61C, 26, 22, 1, 26, 22, new int[]{25}, new int[]{2}, new int[]{22}));
        put(new Art("pass/btn_20_16_dark", true, 0xF61D, 26, 22, 1, 26, 22, new int[]{25}, new int[]{2}, new int[]{22}));
        put(new Art("pass/btn_20_16_gold", true, 0xF61E, 26, 22, 1, 26, 22, new int[]{25}, new int[]{2}, new int[]{22}));
        put(new Art("pass/btn_30_23_dark", true, 0xF61F, 36, 29, 1, 36, 29, new int[]{35}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_30_23_off", true, 0xF620, 36, 29, 1, 36, 29, new int[]{35}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_55_23_dark", true, 0xF621, 61, 29, 1, 61, 29, new int[]{60}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_55_23_gold", true, 0xF622, 61, 29, 1, 61, 29, new int[]{60}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_72_23_blue", true, 0xF623, 78, 29, 1, 78, 29, new int[]{77}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_72_23_dark", true, 0xF624, 78, 29, 1, 78, 29, new int[]{77}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_72_23_gold", true, 0xF625, 78, 29, 1, 78, 29, new int[]{77}, new int[]{2}, new int[]{29}));
        put(new Art("pass/btn_84_23_dark", true, 0xF626, 90, 29, 2, 45, 29, new int[]{46, 44}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_84_23_gold", true, 0xF628, 90, 29, 2, 45, 29, new int[]{46, 44}, new int[]{2, 2}, new int[]{29, 29}));
        put(new Art("pass/btn_90_16_dark", true, 0xF62A, 96, 22, 2, 48, 22, new int[]{49, 47}, new int[]{2, 2}, new int[]{22, 22}));
        put(new Art("pass/btn_90_16_royal", true, 0xF62C, 96, 22, 2, 48, 22, new int[]{49, 47}, new int[]{2, 2}, new int[]{22, 22}));
        put(new Art("pass/hline", true, 0xF62E, 40, 7, 1, 40, 7, new int[]{41}, new int[]{0}, new int[]{3}));
        put(new Art("pass/row_111_55", true, 0xF62F, 117, 92, 3, 39, 46, new int[]{40, 40, 38, 40, 40, 38}, new int[]{2, 2, 2, 0, 0, 0}, new int[]{46, 46, 46, 14, 14, 14}));
        put(new Art("pass/row_168_26", true, 0xF635, 174, 32, 3, 58, 32, new int[]{59, 59, 57}, new int[]{2, 2, 2}, new int[]{31, 31, 31}));
        put(new Art("pass/row_168_27", true, 0xF638, 174, 33, 3, 58, 33, new int[]{59, 59, 57}, new int[]{2, 2, 2}, new int[]{32, 32, 32}));
        put(new Art("pass/row_204_102", true, 0xF63B, 210, 123, 3, 70, 41, new int[]{71, 71, 69, 71, 71, 69, 71, 71, 69}, new int[]{2, 2, 2, 0, 0, 0, 0, 0, 0}, new int[]{41, 41, 41, 41, 41, 41, 25, 25, 25}));
        put(new Art("pass/row_342_150", true, 0xF644, 348, 156, 6, 58, 39, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, new int[]{39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 39, 38, 38, 38, 38, 38, 38}));
        put(new Art("pass/row_342_24", true, 0xF65C, 348, 30, 6, 58, 30, new int[]{59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2}, new int[]{29, 29, 29, 29, 29, 29}));
        put(new Art("pass/row_342_34", true, 0xF662, 348, 40, 6, 58, 40, new int[]{59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2}, new int[]{39, 39, 39, 39, 39, 39}));
        put(new Art("pass/row_342_42", true, 0xF668, 348, 48, 6, 58, 48, new int[]{59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2}, new int[]{47, 47, 47, 47, 47, 47}));
        put(new Art("pass/row_342_62", true, 0xF66E, 348, 110, 6, 58, 55, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0}, new int[]{55, 55, 55, 55, 55, 55, 12, 12, 12, 12, 12, 12}));
        put(new Art("pass/row_342_70", true, 0xF67A, 348, 76, 6, 58, 38, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0}, new int[]{38, 38, 38, 38, 38, 38, 37, 37, 37, 37, 37, 37}));
        put(new Art("pass/row_82_56", true, 0xF686, 88, 70, 2, 44, 35, new int[]{45, 43, 45, 43}, new int[]{2, 2, 0, 0}, new int[]{35, 35, 26, 26}));
        put(new Art("pass/row_cell_40_dark", true, 0xF68A, 46, 46, 1, 46, 46, new int[]{45}, new int[]{2}, new int[]{46}));
        put(new Art("pass/row_cell_40_gold", true, 0xF68B, 46, 46, 1, 46, 46, new int[]{45}, new int[]{2}, new int[]{46}));
        put(new Art("pass/row_cell_40_green", true, 0xF68C, 46, 46, 1, 46, 46, new int[]{45}, new int[]{2}, new int[]{46}));
        put(new Art("pass/row_cell_40_off", true, 0xF68D, 46, 46, 1, 46, 46, new int[]{45}, new int[]{2}, new int[]{46}));
        put(new Art("pass/row_cell_40_royal", true, 0xF68E, 46, 46, 1, 46, 46, new int[]{45}, new int[]{2}, new int[]{46}));
        put(new Art("pass/row_guild_66", true, 0xF68F, 348, 72, 6, 58, 24, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, new int[]{24, 24, 24, 24, 24, 24, 24, 24, 24, 24, 24, 24, 23, 23, 23, 23, 23, 23}));
        put(new Art("pass/row_trail_66", true, 0xF6A1, 348, 72, 6, 58, 36, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0}, new int[]{36, 36, 36, 36, 36, 36, 35, 35, 35, 35, 35, 35}));
        put(new Art("pass/row_vault_51", true, 0xF6AD, 348, 58, 6, 58, 29, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0}, new int[]{29, 29, 29, 29, 29, 29, 27, 27, 27, 27, 27, 27}));
        put(new Art("pass/row_vault_80", true, 0xF6B9, 348, 86, 6, 58, 43, new int[]{59, 59, 59, 59, 59, 57, 59, 59, 59, 59, 59, 57}, new int[]{2, 2, 2, 2, 2, 2, 0, 0, 0, 0, 0, 0}, new int[]{43, 43, 43, 43, 43, 43, 42, 42, 42, 42, 42, 42}));
        put(new Art("pass/apple18", false, 0xEB3C, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/apple24", false, 0xEB3D, 24, 24, 1, 24, 24, new int[]{24}, new int[]{1}, new int[]{24}));
        put(new Art("pass/apple30", false, 0xEB3E, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("pass/apple39", false, 0xEB3F, 39, 39, 1, 39, 39, new int[]{38}, new int[]{1}, new int[]{39}));
        put(new Art("pass/battlepass", false, 0xEB40, 43, 40, 1, 43, 40, new int[]{43}, new int[]{3}, new int[]{38}));
        put(new Art("pass/blade18", false, 0xEB41, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/blade24", false, 0xEB42, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/blade30", false, 0xEB43, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("pass/blade39", false, 0xEB44, 39, 39, 1, 39, 39, new int[]{39}, new int[]{1}, new int[]{39}));
        put(new Art("pass/bow18", false, 0xEB45, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/bow30", false, 0xEB46, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("pass/bow39", false, 0xEB47, 39, 39, 1, 39, 39, new int[]{39}, new int[]{1}, new int[]{39}));
        put(new Art("pass/bp_free12", false, 0xEB48, 12, 12, 1, 12, 12, new int[]{11}, new int[]{2}, new int[]{12}));
        put(new Art("pass/bp_free30", false, 0xEB49, 30, 30, 1, 30, 30, new int[]{31}, new int[]{5}, new int[]{29}));
        put(new Art("pass/bp_premium12", false, 0xEB4A, 12, 12, 1, 12, 12, new int[]{12}, new int[]{0}, new int[]{12}));
        put(new Art("pass/bp_premium24", false, 0xEB4B, 24, 24, 1, 24, 24, new int[]{22}, new int[]{1}, new int[]{24}));
        put(new Art("pass/bp_premium30", false, 0xEB4C, 30, 30, 1, 30, 30, new int[]{28}, new int[]{1}, new int[]{29}));
        put(new Art("pass/check10", false, 0xEB4D, 10, 10, 1, 10, 10, new int[]{11}, new int[]{1}, new int[]{10}));
        put(new Art("pass/check12", false, 0xEB4E, 12, 12, 1, 12, 12, new int[]{13}, new int[]{1}, new int[]{12}));
        put(new Art("pass/check15", false, 0xEB4F, 15, 15, 1, 15, 15, new int[]{15}, new int[]{1}, new int[]{14}));
        put(new Art("pass/chest18", false, 0xEB50, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/chest24", false, 0xEB51, 24, 24, 1, 24, 24, new int[]{24}, new int[]{1}, new int[]{24}));
        put(new Art("pass/chest30", false, 0xEB52, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("pass/chest39", false, 0xEB53, 39, 39, 1, 39, 39, new int[]{39}, new int[]{1}, new int[]{39}));
        put(new Art("pass/chest45", false, 0xEB54, 45, 45, 1, 45, 45, new int[]{45}, new int[]{1}, new int[]{45}));
        put(new Art("pass/crate_episch24", false, 0xEB55, 24, 24, 1, 24, 24, new int[]{24}, new int[]{2}, new int[]{24}));
        put(new Art("pass/crate_kampf24", false, 0xEB56, 24, 24, 1, 24, 24, new int[]{24}, new int[]{2}, new int[]{23}));
        put(new Art("pass/crate_kosmetik24", false, 0xEB57, 24, 24, 1, 24, 24, new int[]{24}, new int[]{2}, new int[]{24}));
        put(new Art("pass/crate_legendaer24", false, 0xEB58, 24, 24, 1, 24, 24, new int[]{24}, new int[]{2}, new int[]{23}));
        put(new Art("pass/crate_legendaer39", false, 0xEB59, 39, 39, 1, 39, 39, new int[]{39}, new int[]{3}, new int[]{38}));
        put(new Art("pass/crate_selten24", false, 0xEB5A, 24, 24, 1, 24, 24, new int[]{24}, new int[]{2}, new int[]{23}));
        put(new Art("pass/creeper18", false, 0xEB5B, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/creeper30", false, 0xEB5C, 30, 30, 1, 30, 30, new int[]{30}, new int[]{2}, new int[]{30}));
        put(new Art("pass/creeper39", false, 0xEB5D, 39, 39, 1, 39, 39, new int[]{38}, new int[]{2}, new int[]{39}));
        put(new Art("pass/crown12", false, 0xEB5E, 12, 12, 1, 12, 12, new int[]{13}, new int[]{1}, new int[]{12}));
        put(new Art("pass/crown21", false, 0xEB5F, 21, 21, 1, 21, 21, new int[]{22}, new int[]{2}, new int[]{21}));
        put(new Art("pass/crown24", false, 0xEB60, 24, 24, 1, 24, 24, new int[]{25}, new int[]{2}, new int[]{24}));
        put(new Art("pass/crown30", false, 0xEB61, 30, 30, 1, 30, 30, new int[]{31}, new int[]{2}, new int[]{29}));
        put(new Art("pass/cup18", false, 0xEB62, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/cup24", false, 0xEB63, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/cup30", false, 0xEB64, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/cup39", false, 0xEB65, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/daily12", false, 0xEB66, 12, 12, 1, 12, 12, new int[]{13}, new int[]{1}, new int[]{12}));
        put(new Art("pass/daily24", false, 0xEB67, 24, 24, 1, 24, 24, new int[]{25}, new int[]{2}, new int[]{24}));
        put(new Art("pass/daily30", false, 0xEB68, 30, 30, 1, 30, 30, new int[]{31}, new int[]{2}, new int[]{29}));
        put(new Art("pass/darkpick18", false, 0xEB69, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/darkpick24", false, 0xEB6A, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/darkpick30", false, 0xEB6B, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/darkpick39", false, 0xEB6C, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/diamond18", false, 0xEB6D, 18, 18, 1, 18, 18, new int[]{19}, new int[]{2}, new int[]{18}));
        put(new Art("pass/diamond30", false, 0xEB6E, 30, 30, 1, 30, 30, new int[]{31}, new int[]{3}, new int[]{28}));
        put(new Art("pass/diamond39", false, 0xEB6F, 39, 39, 1, 39, 39, new int[]{40}, new int[]{4}, new int[]{37}));
        put(new Art("pass/enderman18", false, 0xEB70, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/enderman30", false, 0xEB71, 30, 30, 1, 30, 30, new int[]{29}, new int[]{2}, new int[]{30}));
        put(new Art("pass/enderman39", false, 0xEB72, 39, 39, 1, 39, 39, new int[]{37}, new int[]{2}, new int[]{39}));
        put(new Art("pass/event30", false, 0xEB73, 30, 30, 1, 30, 30, new int[]{29}, new int[]{1}, new int[]{30}));
        put(new Art("pass/event45", false, 0xEB74, 45, 45, 1, 45, 45, new int[]{44}, new int[]{1}, new int[]{45}));
        put(new Art("pass/fill_22bbff_1", false, 0xEB75, 1, 7, 1, 1, 7, new int[]{2}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_22bbff_128", false, 0xEB76, 128, 7, 2, 64, 7, new int[]{65, 65}, new int[]{0, 0}, new int[]{4, 4}));
        put(new Art("pass/fill_22bbff_16", false, 0xEB78, 16, 7, 1, 16, 7, new int[]{17}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_22bbff_2", false, 0xEB79, 2, 7, 1, 2, 7, new int[]{3}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_22bbff_32", false, 0xEB7A, 32, 7, 1, 32, 7, new int[]{33}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_22bbff_4", false, 0xEB7B, 4, 7, 1, 4, 7, new int[]{5}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_22bbff_64", false, 0xEB7C, 64, 7, 1, 64, 7, new int[]{65}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_22bbff_8", false, 0xEB7D, 8, 7, 1, 8, 7, new int[]{9}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_1", false, 0xEB7E, 1, 7, 1, 1, 7, new int[]{2}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_128", false, 0xEB7F, 128, 7, 2, 64, 7, new int[]{65, 65}, new int[]{0, 0}, new int[]{4, 4}));
        put(new Art("pass/fill_82e04a_16", false, 0xEB81, 16, 7, 1, 16, 7, new int[]{17}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_2", false, 0xEB82, 2, 7, 1, 2, 7, new int[]{3}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_32", false, 0xEB83, 32, 7, 1, 32, 7, new int[]{33}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_4", false, 0xEB84, 4, 7, 1, 4, 7, new int[]{5}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_64", false, 0xEB85, 64, 7, 1, 64, 7, new int[]{65}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_82e04a_8", false, 0xEB86, 8, 7, 1, 8, 7, new int[]{9}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_1", false, 0xEB87, 1, 7, 1, 1, 7, new int[]{2}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_128", false, 0xEB88, 128, 7, 2, 64, 7, new int[]{65, 65}, new int[]{0, 0}, new int[]{4, 4}));
        put(new Art("pass/fill_ffae20_16", false, 0xEB8A, 16, 7, 1, 16, 7, new int[]{17}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_2", false, 0xEB8B, 2, 7, 1, 2, 7, new int[]{3}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_32", false, 0xEB8C, 32, 7, 1, 32, 7, new int[]{33}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_4", false, 0xEB8D, 4, 7, 1, 4, 7, new int[]{5}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_64", false, 0xEB8E, 64, 7, 1, 64, 7, new int[]{65}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fill_ffae20_8", false, 0xEB8F, 8, 7, 1, 8, 7, new int[]{9}, new int[]{0}, new int[]{4}));
        put(new Art("pass/fire15", false, 0xEB90, 15, 15, 1, 15, 15, new int[]{14}, new int[]{1}, new int[]{15}));
        put(new Art("pass/fire18", false, 0xEB91, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/fire24", false, 0xEB92, 24, 24, 1, 24, 24, new int[]{23}, new int[]{1}, new int[]{24}));
        put(new Art("pass/fire30", false, 0xEB93, 30, 30, 1, 30, 30, new int[]{29}, new int[]{1}, new int[]{30}));
        put(new Art("pass/fire39", false, 0xEB94, 39, 39, 1, 39, 39, new int[]{37}, new int[]{1}, new int[]{39}));
        put(new Art("pass/gold10", false, 0xEB95, 10, 10, 1, 10, 10, new int[]{11}, new int[]{1}, new int[]{9}));
        put(new Art("pass/gold12", false, 0xEB96, 12, 12, 1, 12, 12, new int[]{13}, new int[]{1}, new int[]{11}));
        put(new Art("pass/gold24", false, 0xEB97, 24, 24, 1, 24, 24, new int[]{24}, new int[]{4}, new int[]{22}));
        put(new Art("pass/help18", false, 0xEB98, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/help30", false, 0xEB99, 30, 30, 1, 30, 30, new int[]{29}, new int[]{1}, new int[]{30}));
        put(new Art("pass/help39", false, 0xEB9A, 39, 39, 1, 39, 39, new int[]{38}, new int[]{1}, new int[]{39}));
        put(new Art("pass/hinweis", false, 0xEB9B, 11, 11, 1, 11, 11, new int[]{11}, new int[]{0}, new int[]{11}));
        put(new Art("pass/ingot18", false, 0xEB9C, 18, 18, 1, 18, 18, new int[]{19}, new int[]{2}, new int[]{17}));
        put(new Art("pass/ingot24", false, 0xEB9D, 24, 24, 1, 24, 24, new int[]{25}, new int[]{3}, new int[]{23}));
        put(new Art("pass/ingot30", false, 0xEB9E, 30, 30, 1, 30, 30, new int[]{31}, new int[]{4}, new int[]{28}));
        put(new Art("pass/ingot39", false, 0xEB9F, 39, 39, 1, 39, 39, new int[]{40}, new int[]{4}, new int[]{36}));
        put(new Art("pass/ironpick18", false, 0xEBA0, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/ironpick24", false, 0xEBA1, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/ironpick30", false, 0xEBA2, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/ironpick39", false, 0xEBA3, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/juwelen", false, 0xEB06, 13, 15, 1, 13, 15, new int[]{13}, new int[]{0}, new int[]{15}));
        put(new Art("pass/juwelen12", false, 0xEBA4, 12, 12, 1, 12, 12, new int[]{12}, new int[]{0}, new int[]{12}));
        put(new Art("pass/juwelen24", false, 0xEBA5, 24, 24, 1, 24, 24, new int[]{22}, new int[]{1}, new int[]{24}));
        put(new Art("pass/juwelen39", false, 0xEBA6, 39, 39, 1, 39, 39, new int[]{36}, new int[]{1}, new int[]{39}));
        put(new Art("pass/keyall18", false, 0xEBA7, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/keyall24", false, 0xEBA8, 24, 24, 1, 24, 24, new int[]{23}, new int[]{1}, new int[]{24}));
        put(new Art("pass/keyall30", false, 0xEBA9, 30, 30, 1, 30, 30, new int[]{29}, new int[]{1}, new int[]{30}));
        put(new Art("pass/keyall39", false, 0xEBAA, 39, 39, 1, 39, 39, new int[]{38}, new int[]{1}, new int[]{39}));
        put(new Art("pass/knight18", false, 0xEBAB, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/knight24", false, 0xEBAC, 24, 24, 1, 24, 24, new int[]{24}, new int[]{1}, new int[]{24}));
        put(new Art("pass/knight30", false, 0xEBAD, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("pass/knight39", false, 0xEBAE, 39, 39, 1, 39, 39, new int[]{38}, new int[]{1}, new int[]{39}));
        put(new Art("pass/links", false, 0xEB11, 8, 11, 1, 8, 11, new int[]{9}, new int[]{0}, new int[]{11}));
        put(new Art("pass/main18", false, 0xEBAF, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/main24", false, 0xEBB0, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/main30", false, 0xEBB1, 30, 30, 1, 30, 30, new int[]{31}, new int[]{2}, new int[]{30}));
        put(new Art("pass/main39", false, 0xEBB2, 39, 39, 1, 39, 39, new int[]{40}, new int[]{2}, new int[]{39}));
        put(new Art("pass/mile30", false, 0xEBB3, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/pearl18", false, 0xEBB4, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/pearl24", false, 0xEBB5, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/pearl30", false, 0xEBB6, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/pearl39", false, 0xEBB7, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/pick18", false, 0xEBB8, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/pick24", false, 0xEBB9, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/pick30", false, 0xEBBA, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/pick39", false, 0xEBBB, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/quests", false, 0xEBBC, 41, 40, 1, 41, 40, new int[]{41}, new int[]{4}, new int[]{37}));
        put(new Art("pass/rad_uhr18", false, 0xEBBD, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/rad_uhr30", false, 0xEBBE, 30, 30, 1, 30, 30, new int[]{28}, new int[]{1}, new int[]{30}));
        put(new Art("pass/rad_uhr39", false, 0xEBBF, 39, 39, 1, 39, 39, new int[]{37}, new int[]{1}, new int[]{39}));
        put(new Art("pass/rahmen", true, 0xF500, 360, 288, 6, 60, 36, new int[]{61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61, 61}, new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, new int[]{36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36, 36}));
        put(new Art("pass/rail_108", false, 0xEBC0, 108, 7, 2, 54, 7, new int[]{55, 55}, new int[]{0, 0}, new int[]{6, 6}));
        put(new Art("pass/rail_120", false, 0xEBC2, 120, 7, 2, 60, 7, new int[]{61, 61}, new int[]{0, 0}, new int[]{6, 6}));
        put(new Art("pass/rail_150", false, 0xEBC4, 150, 7, 2, 75, 7, new int[]{76, 76}, new int[]{0, 0}, new int[]{6, 6}));
        put(new Art("pass/rail_84", false, 0xEBC6, 84, 7, 1, 84, 7, new int[]{85}, new int[]{0}, new int[]{6}));
        put(new Art("pass/rail_96", false, 0xEBC7, 96, 7, 2, 48, 7, new int[]{49, 49}, new int[]{0, 0}, new int[]{6, 6}));
        put(new Art("pass/rechts", false, 0xEB12, 8, 11, 1, 8, 11, new int[]{8}, new int[]{0}, new int[]{11}));
        put(new Art("pass/rod24", false, 0xEBC9, 24, 24, 1, 24, 24, new int[]{23}, new int[]{1}, new int[]{24}));
        put(new Art("pass/schliessen", true, 0xF544, 26, 25, 1, 26, 25, new int[]{25}, new int[]{2}, new int[]{25}));
        put(new Art("pass/secret24", false, 0xEBCA, 24, 24, 1, 24, 24, new int[]{24}, new int[]{1}, new int[]{24}));
        put(new Art("pass/secret30", false, 0xEBCB, 30, 30, 1, 30, 30, new int[]{29}, new int[]{1}, new int[]{30}));
        put(new Art("pass/shell24", false, 0xEBCC, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/skeleton18", false, 0xEBCD, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/skeleton30", false, 0xEBCE, 30, 30, 1, 30, 30, new int[]{30}, new int[]{2}, new int[]{30}));
        put(new Art("pass/skeleton39", false, 0xEBCF, 39, 39, 1, 39, 39, new int[]{38}, new int[]{2}, new int[]{39}));
        put(new Art("pass/spawn18", false, 0xEBD0, 18, 18, 1, 18, 18, new int[]{19}, new int[]{2}, new int[]{18}));
        put(new Art("pass/spawn24", false, 0xEBD1, 24, 24, 1, 24, 24, new int[]{24}, new int[]{3}, new int[]{23}));
        put(new Art("pass/spawn30", false, 0xEBD2, 30, 30, 1, 30, 30, new int[]{30}, new int[]{3}, new int[]{28}));
        put(new Art("pass/spawn39", false, 0xEBD3, 39, 39, 1, 39, 39, new int[]{39}, new int[]{4}, new int[]{36}));
        put(new Art("pass/star12", false, 0xEBD4, 12, 12, 1, 12, 12, new int[]{13}, new int[]{1}, new int[]{12}));
        put(new Art("pass/star18", false, 0xEBD5, 18, 18, 1, 18, 18, new int[]{19}, new int[]{2}, new int[]{18}));
        put(new Art("pass/star21", false, 0xEBD6, 21, 21, 1, 21, 21, new int[]{22}, new int[]{2}, new int[]{20}));
        put(new Art("pass/star24", false, 0xEBD7, 24, 24, 1, 24, 24, new int[]{25}, new int[]{2}, new int[]{23}));
        put(new Art("pass/star30", false, 0xEBD8, 30, 30, 1, 30, 30, new int[]{31}, new int[]{3}, new int[]{29}));
        put(new Art("pass/star39", false, 0xEBD9, 39, 39, 1, 39, 39, new int[]{40}, new int[]{3}, new int[]{37}));
        put(new Art("pass/swords18", false, 0xEBDA, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/swords24", false, 0xEBDB, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/swords30", false, 0xEBDC, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/swords39", false, 0xEBDD, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/team18", false, 0xEBDE, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/team24", false, 0xEBDF, 24, 24, 1, 24, 24, new int[]{23}, new int[]{1}, new int[]{24}));
        put(new Art("pass/team30", false, 0xEBE0, 30, 30, 1, 30, 30, new int[]{29}, new int[]{1}, new int[]{30}));
        put(new Art("pass/team39", false, 0xEBE1, 39, 39, 1, 39, 39, new int[]{38}, new int[]{1}, new int[]{39}));
        put(new Art("pass/team45", false, 0xEBE2, 45, 45, 1, 45, 45, new int[]{43}, new int[]{1}, new int[]{45}));
        put(new Art("pass/titel_bp_0", false, 0xEBE3, 74, 22, 1, 74, 22, new int[]{75}, new int[]{3}, new int[]{22}));
        put(new Art("pass/titel_bp_1", false, 0xEBE4, 74, 22, 1, 74, 22, new int[]{75}, new int[]{3}, new int[]{22}));
        put(new Art("pass/titel_q_0", false, 0xEBE5, 45, 22, 1, 45, 22, new int[]{46}, new int[]{3}, new int[]{22}));
        put(new Art("pass/titel_q_1", false, 0xEBE6, 45, 22, 1, 45, 22, new int[]{46}, new int[]{3}, new int[]{22}));
        put(new Art("pass/token10", false, 0xEBE7, 10, 10, 1, 10, 10, new int[]{11}, new int[]{0}, new int[]{10}));
        put(new Art("pass/token12", false, 0xEBE8, 12, 12, 1, 12, 12, new int[]{13}, new int[]{0}, new int[]{12}));
        put(new Art("pass/token15", false, 0xEBE9, 15, 15, 1, 15, 15, new int[]{15}, new int[]{1}, new int[]{15}));
        put(new Art("pass/token18", false, 0xEBEA, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/token24", false, 0xEBEB, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/token30", false, 0xEBEC, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/token39", false, 0xEBED, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/totem18", false, 0xEBEE, 18, 18, 1, 18, 18, new int[]{19}, new int[]{1}, new int[]{18}));
        put(new Art("pass/totem24", false, 0xEBEF, 24, 24, 1, 24, 24, new int[]{25}, new int[]{1}, new int[]{24}));
        put(new Art("pass/totem30", false, 0xEBF0, 30, 30, 1, 30, 30, new int[]{31}, new int[]{1}, new int[]{30}));
        put(new Art("pass/totem39", false, 0xEBF1, 39, 39, 1, 39, 39, new int[]{40}, new int[]{1}, new int[]{39}));
        put(new Art("pass/ui_schliessen", false, 0xEB07, 11, 11, 1, 11, 11, new int[]{12}, new int[]{0}, new int[]{11}));
        put(new Art("pass/ui_schloss", false, 0xEBF2, 9, 9, 1, 9, 9, new int[]{9}, new int[]{0}, new int[]{9}));
        put(new Art("pass/ui_xp18", false, 0xEBF3, 18, 18, 1, 18, 18, new int[]{17}, new int[]{1}, new int[]{18}));
        put(new Art("pass/ui_xp24", false, 0xEBF4, 24, 24, 1, 24, 24, new int[]{22}, new int[]{1}, new int[]{24}));
        put(new Art("pass/ui_xp30", false, 0xEBF5, 30, 30, 1, 30, 30, new int[]{28}, new int[]{1}, new int[]{30}));
        put(new Art("pass/ui_xp39", false, 0xEBF6, 39, 39, 1, 39, 39, new int[]{36}, new int[]{1}, new int[]{39}));
        put(new Art("pass/ui_zurueck", false, 0xEBF7, 12, 12, 1, 12, 12, new int[]{11}, new int[]{0}, new int[]{12}));
        put(new Art("pass/vote18", false, 0xEBF8, 18, 18, 1, 18, 18, new int[]{17}, new int[]{1}, new int[]{18}));
        put(new Art("pass/vote24", false, 0xEBF9, 24, 24, 1, 24, 24, new int[]{23}, new int[]{1}, new int[]{24}));
        put(new Art("pass/vote30", false, 0xEBFA, 30, 30, 1, 30, 30, new int[]{28}, new int[]{1}, new int[]{30}));
        put(new Art("pass/vote39", false, 0xEBFB, 39, 39, 1, 39, 39, new int[]{36}, new int[]{1}, new int[]{39}));
        put(new Art("pass/weekly12", false, 0xEBFC, 12, 12, 1, 12, 12, new int[]{13}, new int[]{0}, new int[]{12}));
        put(new Art("pass/weekly24", false, 0xEBFD, 24, 24, 1, 24, 24, new int[]{24}, new int[]{1}, new int[]{24}));
        put(new Art("pass/weekly30", false, 0xEBFE, 30, 30, 1, 30, 30, new int[]{30}, new int[]{1}, new int[]{30}));
        put(new Art("pass/zombie18", false, 0xEBFF, 18, 18, 1, 18, 18, new int[]{18}, new int[]{1}, new int[]{18}));
        put(new Art("pass/zombie30", false, 0xEC00, 30, 30, 1, 30, 30, new int[]{30}, new int[]{2}, new int[]{30}));
        put(new Art("pass/zombie39", false, 0xEC01, 39, 39, 1, 39, 39, new int[]{38}, new int[]{2}, new int[]{39}));
    }

    /** Grafik nach Dateiname (ohne .png, weitere Menüs mit Vorsatz wie „homes/“), null wenn unbekannt. */
    public static Art get(String name) {
        return ART.get(name);
    }

    public static Map<String, Art> all() {
        return ART;
    }

    /** Erster sichtbarer Bildpunkt (Drittel GUI-Pixel, Deckung > 127) der Symbole, die mit Text zusammen mittig stehen. */
    static int ink(String name) {
        return switch (name) {
            case "pass/gold10" -> 1;
            case "pass/check12" -> 1;
            case "pass/juwelen12" -> 5;
            default -> 0;
        };
    }
}
