package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.kuby.kubyplugins.ui.JewelArt.Art;
import de.kuby.kubyplugins.ui.JewelArt.Fx;
import de.kuby.kubyplugins.ui.JewelArt.Row;

/**
 * Bilder von Statistik und Duo-RTP (Schriften kuby:k/u*). ERZEUGT von tools/build_ui2_duo.py aus tools/assets/ui2/duo/, nicht von
 * Hand ändern. Aufbau wie {@link JewelArt}.
 */
public final class DuoArt {
    private DuoArt() {}

    /** Schritte (Ticks) des Einblendens und je Schritt, je Seite: sichtbarer Anteil in Promille, Versatz in GUI-Pixeln. */
    public static final int STEPS = 26;
    private static final int[][] CARD = {{0, -19, 6, 0, 19, 6}, {0, -19, 6, 0, 19, 6}, {379, -12, 4, 0, 19, 6}, {765, -5, 1, 0, 19, 6}, {967, -1, 0, 514, 9, 3}, {1000, 2, -1, 845, 3, 1}, {1000, 0, 0, 992, 0, 0}, {1000, 0, 0, 1000, -2, -1}, {1000, 0, 0, 1000, 1, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}, {1000, 0, 0, 1000, 0, 0}};
    /** Breiten der Trophäen-Schilder. */
    static final int[] SIGNS = {58, 67, 75, 83, 96, 104};
    /** Klingenlicht: Kachelgröße, linke Kante und Spalten je Seite; je Schritt Platz, Zeichen, Vorschub. */
    static final int FLASH_W = 28, FLASH_H = 18;
    static final int[] FLASH_X = {11, 192}, FLASH_COLS = {6, 6};
    private static final String[][] BLITZ = new String[2][26];

    private static final Map<String, String> PLATES = new LinkedHashMap<>();
    private static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static final Map<String, List<Fx>> FX = new LinkedHashMap<>();
    private static final String TILE_CODES = "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147\ue148\ue149\ue14a\ue14b\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue153\ue154\ue155\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188\ue189\ue18a\ue18b\ue18c\ue18d\ue18e\ue18f\ue190\ue191";
    private static final String TILE_ADV = "\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129";

    private static void put(Art a) {
        ARTS.put(a.name(), a);
    }

    static {
        PLATES.put("stats", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147");
        PLATES.put("stats_still", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue148\ue149\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue14a\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue14b\ue14c\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147");
        PLATES.put("duo", "\ue14d\ue14e\ue102\ue103\ue104\ue14f\ue150\ue151\ue152\ue153\ue154\ue155\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188\ue189\ue18a\ue18b\ue18c\ue18d\ue18e\ue18f\ue190\ue191");
        put(new Art("wappen_0", 50, 50, 50, -1, false, new Row(0, 50, 0xE192, 0x1, 46)));
        put(new Art("liga_0", 28, 28, 28, -1, false, new Row(0, 28, 0xE193, 0x1FF, 25)));
        put(new Art("balken_0", 135, 16, 68, -1, false, new Row(0, 16, 0xE194, 0x100, 69, 68)));
        put(new Art("wappen_1", 50, 50, 50, -1, false, new Row(0, 50, 0xE196, 0x1, 50)));
        put(new Art("liga_1", 28, 28, 28, -1, false, new Row(0, 28, 0xE197, 0x1FF, 28)));
        put(new Art("balken_1", 135, 16, 68, -1, false, new Row(0, 16, 0xE198, 0x100, 69, 68)));
        put(new Art("wappen_2", 50, 50, 50, -1, false, new Row(0, 50, 0xE19A, 0x1, 48)));
        put(new Art("liga_2", 28, 28, 28, -1, false, new Row(0, 28, 0xE19B, 0x1FF, 27)));
        put(new Art("balken_2", 135, 16, 68, -1, false, new Row(0, 16, 0xE19C, 0x100, 69, 68)));
        put(new Art("wappen_3", 50, 50, 50, -1, false, new Row(0, 50, 0xE19E, 0x1, 51)));
        put(new Art("liga_3", 28, 28, 28, -1, false, new Row(0, 28, 0xE19F, 0x1FF, 28)));
        put(new Art("balken_3", 135, 16, 68, -1, false, new Row(0, 16, 0xE1A0, 0x100, 69, 68)));
        put(new Art("wappen_4", 50, 50, 50, -1, false, new Row(0, 50, 0xE1A2, 0x1, 51)));
        put(new Art("liga_4", 28, 28, 28, -1, false, new Row(0, 28, 0xE1A3, 0x1FF, 28)));
        put(new Art("balken_4", 135, 16, 68, -1, false, new Row(0, 16, 0xE1A4, 0x100, 69, 68)));
        put(new Art("wappen_5", 50, 50, 50, -1, false, new Row(0, 50, 0xE1A6, 0x1, 51)));
        put(new Art("liga_5", 28, 28, 28, -1, false, new Row(0, 28, 0xE1A7, 0x1FF, 28)));
        put(new Art("balken_5", 135, 16, 68, -1, false, new Row(0, 16, 0xE1A8, 0x100, 69, 68)));
        put(new Art("rest_64", 64, 5, 64, -1, false, new Row(0, 5, 0xE1AA, 0x2, 65)));
        put(new Art("rest_32", 32, 5, 32, -1, false, new Row(0, 5, 0xE1AB, 0x2, 33)));
        put(new Art("rest_16", 16, 5, 16, -1, false, new Row(0, 5, 0xE1AC, 0x2, 17)));
        put(new Art("rest_8", 8, 5, 8, -1, false, new Row(0, 5, 0xE1AD, 0x2, 9)));
        put(new Art("rest_4", 4, 5, 4, -1, false, new Row(0, 5, 0xE1AE, 0x2, 5)));
        put(new Art("rest_2", 2, 5, 2, -1, false, new Row(0, 5, 0xE1AF, 0x2, 3)));
        put(new Art("rest_1", 1, 5, 1, -1, false, new Row(0, 5, 0xE1B0, 0x2, 2)));
        put(new Art("punkt_an", 5, 5, 5, -1, false, new Row(0, 5, 0xE1B1, 0x8, 5)));
        put(new Art("punkt_aus", 5, 5, 5, -1, false, new Row(0, 5, 0xE1B2, 0x8, 5)));
        put(new Art("vs", 56, 32, 56, -1, false, new Row(0, 32, 0xE1B3, 0x2, 54)));
        put(new Art("vs_gold", 56, 32, 56, -1, false, new Row(0, 32, 0xE1B4, 0x2, 54)));
        put(new Art("karte_0", 126, 34, 63, -1, false, new Row(0, 34, 0xE1B5, 0x1B8, 64, 62)));
        put(new Art("karte_0_offen", 126, 34, 63, -1, false, new Row(0, 34, 0xE1B7, 0x10, 64, 62)));
        put(new Art("schnitt_0_2", 126, 34, 63, -1, false, new Row(0, 34, 0xE1B9, 0x100, 46, 1)));
        put(new Art("schnitt_0_3", 126, 34, 63, -1, false, new Row(0, 34, 0xE1BB, 0x20, 64, 45)));
        put(new Art("schnitt_0_4", 126, 34, 63, -1, false, new Row(0, 34, 0xE1BD, 0x10, 64, 62)));
        put(new Art("karte_1", 126, 34, 63, -1, false, new Row(0, 34, 0xE1BF, 0x1B8, 64, 62)));
        put(new Art("karte_1_offen", 126, 34, 63, -1, false, new Row(0, 34, 0xE1C1, 0x10, 64, 62)));
        put(new Art("schnitt_1_4", 126, 34, 63, -1, false, new Row(0, 34, 0xE1C3, 0x80, 64, 59)));
        put(new Art("schnitt_1_5", 126, 34, 63, -1, false, new Row(0, 34, 0xE1C5, 0x20, 64, 62)));
        put(new Art("schnitt_1_6", 126, 34, 63, -1, false, new Row(0, 34, 0xE1C7, 0x10, 64, 62)));
        put(new Art("schild_58", 92, 28, 46, -1, false, new Row(0, 28, 0xE1C9, 0x171, 47, 46)));
        put(new Art("schild_67", 101, 28, 51, -1, false, new Row(0, 28, 0xE1CB, 0x171, 52, 50)));
        put(new Art("schild_75", 109, 28, 55, -1, false, new Row(0, 28, 0xE1CD, 0x171, 56, 54)));
        put(new Art("schild_83", 117, 28, 59, -1, false, new Row(0, 28, 0xE1CF, 0x171, 60, 58)));
        put(new Art("schild_96", 130, 28, 65, -1, false, new Row(0, 28, 0xE1D1, 0x171, 66, 65)));
        put(new Art("schild_104", 138, 28, 69, -1, false, new Row(0, 28, 0xE1D3, 0x171, 70, 69)));
        put(new Art("schwerter", 26, 24, 26, -1, false, new Row(0, 24, 0xE1D5, 0x2, 26)));
        put(new Art("sanduhr", 26, 24, 26, -1, false, new Row(0, 24, 0xE1D6, 0x2, 21)));
        put(new Art("strich_l_64", 64, 3, 64, -1, false, new Row(0, 3, 0xE1D7, 0x20, 65)));
        put(new Art("strich_l_32", 32, 3, 32, -1, false, new Row(0, 3, 0xE1D8, 0x20, 33)));
        put(new Art("strich_l_16", 16, 3, 16, -1, false, new Row(0, 3, 0xE1D9, 0x20, 17)));
        put(new Art("strich_l_8", 8, 3, 8, -1, false, new Row(0, 3, 0xE1DA, 0x20, 9)));
        put(new Art("strich_l_4", 4, 3, 4, -1, false, new Row(0, 3, 0xE1DB, 0x20, 5)));
        put(new Art("strich_l_2", 2, 3, 2, -1, false, new Row(0, 3, 0xE1DC, 0x20, 3)));
        put(new Art("strich_l_1", 1, 3, 1, -1, false, new Row(0, 3, 0xE1DD, 0x20, 2)));
        put(new Art("strich_r_64", 64, 3, 64, -1, false, new Row(0, 3, 0xE1DE, 0x20, 65)));
        put(new Art("strich_r_32", 32, 3, 32, -1, false, new Row(0, 3, 0xE1DF, 0x20, 33)));
        put(new Art("strich_r_16", 16, 3, 16, -1, false, new Row(0, 3, 0xE1E0, 0x20, 17)));
        put(new Art("strich_r_8", 8, 3, 8, -1, false, new Row(0, 3, 0xE1E1, 0x20, 9)));
        put(new Art("strich_r_4", 4, 3, 4, -1, false, new Row(0, 3, 0xE1E2, 0x20, 5)));
        put(new Art("strich_r_2", 2, 3, 2, -1, false, new Row(0, 3, 0xE1E3, 0x20, 3)));
        put(new Art("strich_r_1", 1, 3, 1, -1, false, new Row(0, 3, 0xE1E4, 0x20, 2)));
        put(new Art("raute_l", 3, 3, 3, -1, false, new Row(0, 3, 0xE1E5, 0x20, 4)));
        put(new Art("raute_r", 3, 3, 3, -1, false, new Row(0, 3, 0xE1E6, 0x20, 4)));
        put(new Art("knopf_blue", 244, 32, 82, -1, false, new Row(0, 32, 0xE1E7, 0x10, 83, 83, 79)));
        put(new Art("knopf_red", 244, 32, 82, -1, false, new Row(0, 32, 0xE1EA, 0x10, 83, 83, 79)));
        put(new Art("knopf_off", 244, 32, 82, -1, false, new Row(0, 32, 0xE1ED, 0x10, 83, 83, 79)));
        put(new Art("bild_gates", 20, 20, 20, -1, false, new Row(0, 20, 0xE1F0, 0x2, 21)));
        put(new Art("bild_check", 20, 20, 20, -1, false, new Row(0, 20, 0xE1F1, 0x2, 21)));
        FX.put("stats_himmel", List.of(new Fx("c1", 125, 46, 109, 21)));
        FX.put("stats_voegel", List.of(new Fx("a0", 153, 50, 11, 11), new Fx("a1", 163, 50, 12, 11), new Fx("a2", 174, 50, 12, 11), new Fx("a3", 174, 60, 12, 11), new Fx("a4", 185, 60, 11, 11), new Fx("a5", 195, 60, 12, 11), new Fx("a6", 206, 60, 12, 11), new Fx("a7", 217, 60, 11, 11), new Fx("a8", 227, 60, 12, 11), new Fx("a9", 249, 50, 11, 11), new Fx("a10", 238, 60, 12, 11), new Fx("a11", 249, 60, 11, 11), new Fx("a12", 259, 50, 12, 11), new Fx("a13", 259, 60, 12, 11), new Fx("a14", 185, 71, 11, 2), new Fx("a15", 195, 71, 12, 2)));
        FX.put("stats", List.of(new Fx("a16", 235, 58, 9, 6), new Fx("a17", 160, 117, 11, 11), new Fx("a18", 170, 117, 12, 11), new Fx("a19", 160, 127, 11, 12), new Fx("a20", 170, 127, 12, 12), new Fx("a21", 181, 117, 12, 11), new Fx("a22", 181, 127, 12, 12), new Fx("a23", 181, 138, 12, 5), new Fx("a24", 192, 138, 6, 5), new Fx("a25", 190, 105, 12, 12), new Fx("a26", 201, 105, 11, 12), new Fx("a27", 190, 116, 12, 10), new Fx("a28", 201, 116, 11, 10), new Fx("a29", 211, 105, 3, 12), new Fx("a30", 281, 61, 11, 11), new Fx("a31", 291, 61, 12, 11), new Fx("a32", 281, 71, 11, 11), new Fx("a33", 291, 71, 12, 11), new Fx("a34", 302, 61, 11, 11), new Fx("a35", 313, 61, 11, 11), new Fx("a36", 302, 71, 11, 11), new Fx("a37", 313, 71, 11, 11), new Fx("b0", 323, 61, 23, 21), new Fx("a38", 345, 61, 4, 11), new Fx("a39", 345, 71, 4, 11), new Fx("a40", 281, 81, 11, 12), new Fx("a41", 291, 81, 12, 12), new Fx("a42", 281, 92, 11, 11), new Fx("a43", 291, 92, 12, 11), new Fx("b1", 302, 81, 22, 22), new Fx("b2", 323, 81, 23, 22), new Fx("a44", 345, 81, 4, 12), new Fx("a45", 345, 92, 4, 11), new Fx("a46", 281, 102, 11, 11), new Fx("a47", 291, 102, 12, 11), new Fx("a48", 281, 112, 11, 8), new Fx("a49", 291, 112, 12, 8), new Fx("a50", 302, 102, 11, 11), new Fx("a51", 313, 102, 11, 11), new Fx("a52", 302, 112, 11, 8), new Fx("a53", 313, 112, 11, 8), new Fx("a54", 323, 102, 12, 11), new Fx("a55", 334, 102, 11, 11), new Fx("a56", 323, 112, 12, 8), new Fx("a57", 334, 112, 11, 8), new Fx("a58", 345, 102, 4, 11), new Fx("a59", 345, 112, 4, 8), new Fx("a60", 227, 128, 11, 7), new Fx("a61", 237, 128, 2, 7), new Fx("a62", 253, 125, 11, 9), new Fx("a63", 263, 125, 2, 9), new Fx("a64", 285, 127, 7, 7), new Fx("a65", 314, 120, 6, 5), new Fx("a66", 315, 127, 11, 10), new Fx("a67", 325, 127, 6, 10), new Fx("b3", 327, 129, 22, 17), new Fx("a68", 348, 129, 1, 11), new Fx("a69", 348, 139, 1, 8), new Fx("a70", 236, 81, 9, 9), new Fx("a71", 212, 95, 9, 8), new Fx("a72", 227, 86, 8, 8), new Fx("a73", 242, 80, 8, 8)));
        FX.put("stats_zauber", List.of(new Fx("a74", 230, 98, 12, 11), new Fx("a75", 241, 98, 11, 11), new Fx("a76", 230, 108, 12, 11), new Fx("a77", 241, 108, 11, 11), new Fx("b4", 251, 98, 15, 21), new Fx("a78", 230, 118, 12, 12), new Fx("a79", 241, 118, 11, 12), new Fx("a80", 241, 129, 11, 1), new Fx("a81", 251, 118, 12, 12)));
        FX.put("wappen_0", List.of(new Fx("a82", 30, 65, 12, 11)));
        FX.put("wappen_1", List.of(new Fx("a83", 30, 65, 12, 11)));
        FX.put("wappen_2", List.of(new Fx("a84", 30, 65, 12, 11)));
        FX.put("wappen_3", List.of(new Fx("a85", 30, 65, 12, 11)));
        FX.put("wappen_4", List.of(new Fx("a86", 30, 65, 12, 11)));
        FX.put("wappen_5", List.of(new Fx("a87", 30, 65, 12, 11)));
        FX.put("balken", List.of(new Fx("a88", 26, 109, 11, 5), new Fx("a89", 36, 109, 12, 5), new Fx("a90", 47, 109, 12, 5), new Fx("a91", 58, 109, 11, 5), new Fx("a92", 68, 109, 12, 5), new Fx("a93", 79, 109, 11, 5), new Fx("a94", 90, 109, 11, 5), new Fx("a95", 100, 109, 12, 5), new Fx("a96", 111, 109, 11, 5), new Fx("a97", 122, 109, 11, 5), new Fx("a98", 132, 109, 12, 5), new Fx("a99", 143, 109, 12, 5), new Fx("a100", 154, 109, 7, 5)));
        FX.put("duo_himmel", List.of(new Fx("c0", 67, 46, 226, 18)));
        FX.put("duo_sterne", List.of(new Fx("a101", 66, 46, 7, 5), new Fx("a102", 87, 60, 2, 2), new Fx("a103", 138, 51, 1, 1), new Fx("a104", 147, 70, 7, 7), new Fx("a105", 108, 51, 1, 2), new Fx("a106", 110, 58, 1, 1), new Fx("a107", 185, 53, 7, 8), new Fx("a108", 202, 63, 1, 2), new Fx("a109", 215, 49, 1, 1), new Fx("a110", 220, 48, 8, 8), new Fx("a111", 282, 58, 1, 1), new Fx("a112", 273, 63, 2, 2), new Fx("a113", 143, 49, 11, 11), new Fx("a114", 132, 60, 12, 8), new Fx("a115", 143, 60, 11, 8), new Fx("a116", 153, 49, 12, 11), new Fx("a117", 164, 49, 8, 11)));
        FX.put("duo", List.of(new Fx("a118", 150, 141, 7, 11), new Fx("a119", 150, 151, 7, 11), new Fx("a120", 150, 162, 7, 11), new Fx("a121", 150, 172, 7, 11), new Fx("a122", 200, 129, 12, 11), new Fx("a123", 200, 140, 12, 11), new Fx("a124", 221, 129, 11, 11), new Fx("a125", 221, 140, 11, 11), new Fx("a126", 200, 150, 12, 11), new Fx("a127", 200, 160, 12, 11), new Fx("a128", 211, 160, 11, 11), new Fx("a129", 200, 171, 12, 11), new Fx("a130", 200, 181, 12, 3), new Fx("a131", 25, 68, 11, 12), new Fx("a132", 36, 68, 11, 12), new Fx("a133", 46, 58, 12, 11), new Fx("a134", 57, 58, 12, 11), new Fx("a135", 46, 68, 12, 12), new Fx("a136", 57, 68, 12, 12), new Fx("a137", 78, 58, 12, 11), new Fx("a138", 68, 68, 11, 12), new Fx("a139", 78, 68, 12, 12), new Fx("a140", 100, 58, 7, 11), new Fx("a141", 89, 68, 11, 12), new Fx("a142", 100, 68, 7, 12), new Fx("a143", 25, 79, 11, 11), new Fx("a144", 36, 79, 11, 11), new Fx("a145", 25, 89, 11, 11), new Fx("a146", 36, 89, 11, 11), new Fx("b5", 46, 79, 22, 21), new Fx("a147", 68, 79, 11, 11), new Fx("a148", 78, 79, 12, 11), new Fx("a149", 68, 89, 11, 11), new Fx("a150", 78, 89, 12, 11), new Fx("a151", 89, 79, 11, 11), new Fx("a152", 100, 79, 7, 11), new Fx("a153", 89, 89, 11, 11), new Fx("a154", 100, 89, 7, 11), new Fx("a155", 25, 99, 11, 12), new Fx("a156", 36, 99, 11, 12), new Fx("a157", 36, 110, 11, 11), new Fx("b6", 46, 99, 22, 22), new Fx("a158", 68, 99, 11, 12), new Fx("a159", 78, 99, 12, 12), new Fx("a160", 68, 110, 11, 11), new Fx("a161", 78, 110, 12, 11), new Fx("a162", 89, 99, 11, 12), new Fx("a163", 100, 99, 7, 12), new Fx("a164", 36, 120, 11, 11), new Fx("a165", 36, 130, 11, 11), new Fx("b7", 46, 120, 22, 21), new Fx("a166", 68, 120, 11, 11), new Fx("a167", 264, 55, 12, 11), new Fx("a168", 254, 66, 11, 11), new Fx("a169", 264, 66, 12, 11), new Fx("a170", 275, 66, 11, 11), new Fx("a171", 286, 66, 11, 11), new Fx("a172", 296, 55, 12, 11), new Fx("a173", 307, 55, 11, 11), new Fx("a174", 296, 66, 12, 11), new Fx("a175", 307, 66, 11, 11), new Fx("a176", 318, 66, 11, 11), new Fx("a177", 328, 66, 8, 11), new Fx("a178", 254, 76, 11, 11), new Fx("a179", 264, 76, 12, 11), new Fx("a180", 254, 86, 11, 12), new Fx("a181", 264, 86, 12, 12), new Fx("b8", 275, 76, 22, 21), new Fx("b9", 296, 76, 23, 21), new Fx("a182", 318, 76, 11, 11), new Fx("a183", 328, 76, 8, 11), new Fx("a184", 318, 86, 11, 12), new Fx("a185", 328, 86, 8, 12), new Fx("a186", 254, 97, 11, 11), new Fx("a187", 264, 97, 12, 11), new Fx("a188", 264, 107, 12, 11), new Fx("a189", 275, 97, 11, 11), new Fx("a190", 286, 97, 11, 11), new Fx("a191", 275, 107, 11, 11), new Fx("a192", 286, 107, 11, 11), new Fx("b10", 296, 97, 23, 21), new Fx("a193", 318, 97, 11, 11), new Fx("a194", 328, 97, 8, 11), new Fx("a195", 318, 107, 11, 11), new Fx("a196", 275, 117, 11, 12), new Fx("a197", 286, 117, 11, 12), new Fx("a198", 286, 128, 11, 11), new Fx("b11", 296, 117, 23, 22), new Fx("a199", 318, 117, 11, 12), new Fx("a200", 318, 128, 11, 11), new Fx("a201", 286, 138, 11, 3), new Fx("a202", 296, 138, 12, 3), new Fx("a203", 307, 138, 11, 3)));
        FX.put("duo_suche", List.of(new Fx("a204", 160, 166, 11, 2), new Fx("a205", 170, 166, 12, 2), new Fx("a206", 181, 166, 12, 2), new Fx("a207", 192, 166, 8, 2)));
        flash();
    }

    private static void flash() {
        BLITZ[0][1] = "\u010d\ue1f2\u0115\u0113\ue1f3\u0117\u0124\ue1f4\u011d\u0125\ue1f5\u011a\u012a\ue1f6\u0117";
        BLITZ[0][2] = "\u010c\ue1f7\u011d\u010d\ue1f8\u011d\u010e\ue1f9\u0105\u0112\ue1fa\u011d\u0113\ue1fb\u011d\u0114\ue1fc\u0106\u0119\ue1fd\u011c\u011b\ue1fe\u011b\u011f\ue1ff\u011d\u0120\ue200\u011d\u0121\ue201\u011c\u0124\ue202\u011d\u0125\ue203\u011d\u0126\ue204\u0110\u012a\ue205\u0113";
        BLITZ[0][3] = "\u010c\ue206\u011d\u010d\ue207\u011d\u010e\ue208\u0109\u0112\ue209\u011d\u0113\ue20a\u011d\u0114\ue20b\u0109\u0118\ue20c\u011d\u0119\ue20d\u011d\u011a\ue20e\u0104\u011b\ue20f\u011d\u011c\ue210\u011d\u011d\ue211\u0104\u011f\ue212\u011d\u0120\ue213\u011d\u0121\ue214\u011d\u0122\ue215\u011d\u0124\ue216\u011d\u0125\ue217\u011d\u0126\ue218\u0114\u012a\ue219\u0113";
        BLITZ[0][4] = "\u0107\ue21a\u0115\u010c\ue21b\u011d\u010d\ue21c\u011d\u010e\ue21d\u010a\u0112\ue21e\u011d\u0113\ue21f\u011d\u0114\ue220\u010d\u0116\ue221\u011d\u0117\ue222\u010b\u0118\ue223\u011d\u0119\ue224\u011d\u011a\ue225\u010a\u011b\ue226\u011d\u011c\ue227\u011d\u011d\ue228\u010e\u011f\ue229\u011d\u0120\ue22a\u011d\u0121\ue22b\u011d\u0122\ue22c\u0107\u0124\ue22d\u011d\u0125\ue22e\u011d\u0126\ue22f\u0111\u012a\ue230\u0116";
        BLITZ[0][5] = "\u0107\ue231\u0116\u010c\ue232\u011d\u010d\ue233\u011d\u010e\ue234\u010a\u0112\ue235\u011d\u0113\ue236\u011d\u0114\ue237\u0114\u0118\ue238\u011d\u0119\ue239\u011d\u011a\ue23a\u0111\u011b\ue23b\u011d\u011c\ue23c\u011d\u011d\ue23d\u010a\u011f\ue23e\u0117\u0120\ue23f\u011d\u0121\ue240\u011d\u0122\ue241\u010a\u0124\ue242\u0114\u0125\ue243\u011c\u0126\ue244\u010e\u012a\ue245\u011d\u012b\ue246\u0101";
        BLITZ[0][6] = "\u0107\ue247\u0115\u010c\ue248\u011d\u010d\ue249\u011d\u010e\ue24a\u010a\u0112\ue24b\u011d\u0113\ue24c\u011d\u0114\ue24d\u011a\u0118\ue24e\u011d\u0119\ue24f\u011d\u011a\ue250\u0117\u011b\ue251\u011c\u011c\ue252\u011d\u011d\ue253\u0105\u011f\ue254\u0116\u0120\ue255\u011a\u0121\ue256\u011c\u0122\ue257\u0102\u0124\ue258\u0116\u0125\ue259\u011d\u0126\ue25a\u010e\u012a\ue25b\u011c";
        BLITZ[0][7] = "\u010c\ue25c\u011d\u010d\ue25d\u011d\u010e\ue25e\u0108\u0112\ue25f\u011d\u0113\ue260\u011d\u0114\ue261\u011d\u0115\ue262\u0103\u0118\ue263\u011d\u0119\ue264\u011d\u011a\ue265\u011c\u011b\ue266\u011d\u011c\ue267\u010a\u011f\ue268\u011c\u0120\ue269\u011a\u0121\ue26a\u011c\u0124\ue26b\u0116\u0125\ue26c\u011d\u0126\ue26d\u010d\u012a\ue26e\u011b";
        BLITZ[0][8] = "\u010c\ue26f\u011d\u010d\ue270\u011d\u010e\ue271\u0104\u0112\ue272\u011d\u0113\ue273\u011d\u0114\ue274\u0110\u0115\ue275\u0107\u0119\ue276\u011a\u011a\ue277\u011d\u011b\ue278\u011d\u011c\ue279\u010b\u011f\ue27a\u011d\u0120\ue27b\u011d\u0121\ue27c\u011b\u0124\ue27d\u0118\u0125\ue27e\u0115\u0126\ue27f\u010d\u012a\ue280\u011b";
        BLITZ[0][9] = "\u010d\ue281\u0112\u0113\ue282\u011a\u0114\ue283\u0112\u0115\ue284\u010b\u0119\ue285\u010f\u011a\ue286\u0119\u011b\ue287\u011d\u011c\ue288\u010b\u011f\ue289\u011d\u0120\ue28a\u011d\u0121\ue28b\u011a\u0124\ue28c\u0118\u0125\ue28d\u0115\u0126\ue28e\u010c\u0127\ue28f\u011a";
        BLITZ[0][10] = "\u0113\ue290\u011a\u0114\ue291\u0114\u0115\ue292\u010c\u0119\ue293\u010e\u011a\ue294\u011b\u011b\ue295\u010f\u011c\ue296\u010c\u011f\ue297\u0116\u0120\ue298\u011c\u0121\ue299\u010b\u0124\ue29a\u0118\u0125\ue29b\u0116\u0126\ue29c\u0109\u0127\ue29d\u011a\u012c\ue29e\u010c";
        BLITZ[0][11] = "\u0113\ue29f\u011b\u0114\ue2a0\u0115\u0115\ue2a1\u010e\u0119\ue2a2\u010f\u011a\ue2a3\u0112\u011b\ue2a4\u0111\u011c\ue2a5\u010c\u011f\ue2a6\u0112\u0120\ue2a7\u011d\u0121\ue2a8\u010d\u0122\ue2a9\u0103\u0124\ue2aa\u0119\u0125\ue2ab\u0116\u0126\ue2ac\u011d\u0127\ue2ad\u011a\u012c\ue2ae\u010c";
        BLITZ[0][12] = "\u0113\ue2af\u011b\u0114\ue2b0\u0117\u0115\ue2b1\u0111\u0119\ue2b2\u010e\u011a\ue2b3\u0113\u011b\ue2b4\u0114\u011c\ue2b5\u0104\u011f\ue2b6\u0112\u0120\ue2b7\u011d\u0121\ue2b8\u010f\u0122\ue2b9\u0104\u0124\ue2ba\u0119\u0125\ue2bb\u0116\u0126\ue2bc\u011c\u0127\ue2bd\u011a\u012a\ue2be\u0119\u012c\ue2bf\u010c";
        BLITZ[0][13] = "\u0113\ue2c0\u011c\u0114\ue2c1\u0118\u0115\ue2c2\u0112\u0119\ue2c3\u010e\u011a\ue2c4\u0114\u011b\ue2c5\u0115\u011c\ue2c6\u0104\u011f\ue2c7\u0112\u0120\ue2c8\u011d\u0121\ue2c9\u0111\u0122\ue2ca\u0104\u0124\ue2cb\u0119\u0125\ue2cc\u0117\u0126\ue2cd\u011d\u0127\ue2ce\u0110\u012a\ue2cf\u0119";
        BLITZ[0][14] = "\u0113\ue2d0\u011c\u0114\ue2d1\u0119\u0119\ue2d2\u0114\u011a\ue2d3\u0115\u011b\ue2d4\u0117\u011f\ue2d5\u0112\u0120\ue2d6\u011d\u0121\ue2d7\u0112\u0122\ue2d8\u0104\u0125\ue2d9\u0117\u0126\ue2da\u011d\u0127\ue2db\u0112\u012a\ue2dc\u0119";
        BLITZ[0][15] = "\u0113\ue2dd\u011c\u0114\ue2de\u0119\u0119\ue2df\u0114\u011a\ue2e0\u0115\u011b\ue2e1\u0118\u011f\ue2e2\u0111\u0120\ue2e3\u011d\u0121\ue2e4\u0112\u0125\ue2e5\u0117\u0126\ue2e6\u011d\u0127\ue2e7\u0113";
        BLITZ[0][16] = "\u0113\ue2e8\u011c\u0114\ue2e9\u011a\u0119\ue2ea\u0114\u011a\ue2eb\u0116\u011b\ue2ec\u0119\u011f\ue2ed\u0105\u0120\ue2ee\u011d\u0121\ue2ef\u0112\u0125\ue2f0\u0117\u0126\ue2f1\u010b\u0127\ue2f2\u0113";
        BLITZ[0][17] = "\u0113\ue2f3\u011d\u0114\ue2f4\u011a\u0119\ue2f5\u0114\u011a\ue2f6\u011a\u011b\ue2f7\u0119\u011f\ue2f8\u0105\u0120\ue2f9\u010e\u0121\ue2fa\u0104\u0125\ue2fb\u0117\u0126\ue2fc\u010c\u0127\ue2fd\u0112";
        BLITZ[0][18] = "\u0113\ue2fe\u011d\u0114\ue2ff\u011a\u0119\ue300\u0114\u011a\ue301\u011a\u011b\ue302\u0119\u011f\ue303\u0105\u0120\ue304\u010e\u0121\ue305\u0104\u0125\ue306\u0117\u0126\ue307\u010c\u0127\ue308\u0112";
        BLITZ[0][19] = "\u0113\ue309\u011d\u0114\ue30a\u011a\u0119\ue30b\u0114\u011a\ue30c\u011a\u011b\ue30d\u0119\u011f\ue30e\u0105\u0120\ue30f\u010e\u0121\ue310\u0104\u0125\ue311\u0117\u0126\ue312\u010c\u0127\ue313\u0112";
        BLITZ[0][20] = "\u0113\ue314\u011d\u0114\ue315\u011a\u0119\ue316\u0114\u011a\ue317\u011a\u011b\ue318\u0119\u011f\ue319\u0105\u0120\ue31a\u010e\u0121\ue31b\u0104\u0125\ue31c\u0117\u0126\ue31d\u010c\u0127\ue31e\u0112";
        BLITZ[1][3] = "\u010f\ue31f\u011d\u0110\ue320\u0111\u0115\ue321\u011d\u0116\ue322\u0112\u0121\ue323\u0113\u0127\ue324\u011d\u0128\ue325\u011d\u0129\ue326\u0109\u012e\ue327\u011d\u012f\ue328\u010f";
        BLITZ[1][4] = "\u010f\ue329\u011d\u0110\ue32a\u0118\u0115\ue32b\u011d\u0116\ue32c\u0119\u0119\ue32d\u011b\u011b\ue32e\u011d\u011c\ue32f\u0113\u011f\ue330\u011d\u0120\ue331\u011d\u0121\ue332\u0117\u0127\ue333\u011d\u0128\ue334\u011d\u0129\ue335\u0109\u012e\ue336\u011d\u012f\ue337\u010f";
        BLITZ[1][5] = "\u010a\ue338\u0107\u010f\ue339\u011d\u0110\ue33a\u011b\u0112\ue33b\u011a\u0115\ue33c\u011d\u0116\ue33d\u011b\u0118\ue33e\u011d\u0119\ue33f\u011b\u011b\ue340\u011d\u011c\ue341\u0117\u011e\ue342\u0119\u011f\ue343\u011d\u0120\ue344\u011d\u0121\ue345\u0115\u0126\ue346\u011d\u0127\ue347\u011d\u0128\ue348\u011d\u0129\ue349\u0106\u012e\ue34a\u011d\u012f\ue34b\u0109";
        BLITZ[1][6] = "\u0109\ue34c\u011d\u010a\ue34d\u010c\u010f\ue34e\u011d\u0110\ue34f\u011c\u0112\ue350\u0116\u0115\ue351\u011d\u0116\ue352\u011c\u0118\ue353\u011d\u0119\ue354\u011d\u011a\ue355\u010a\u011b\ue356\u011d\u011c\ue357\u0118\u011f\ue358\u011d\u0120\ue359\u011d\u0121\ue35a\u011d\u0122\ue35b\u0104\u0127\ue35c\u011d\u0128\ue35d\u011d\u0129\ue35e\u0103\u012e\ue35f\u011a";
        BLITZ[1][7] = "\u0109\ue360\u011d\u010a\ue361\u010c\u010f\ue362\u011d\u0110\ue363\u011c\u0114\ue364\u011c\u0115\ue365\u011d\u0116\ue366\u011c\u0118\ue367\u011d\u0119\ue368\u011a\u011a\ue369\u011d\u011b\ue36a\u011d\u011c\ue36b\u0118\u011f\ue36c\u011d\u0120\ue36d\u011a\u0121\ue36e\u011d\u0122\ue36f\u0104\u0127\ue370\u0115\u0128\ue371\u011d\u012e\ue372\u0119";
        BLITZ[1][8] = "\u0109\ue373\u011d\u010a\ue374\u0109\u010f\ue375\u011d\u0110\ue376\u011b\u0114\ue377\u0119\u0115\ue378\u011d\u0116\ue379\u011c\u0118\ue37a\u0115\u0119\ue37b\u0115\u011a\ue37c\u011d\u011b\ue37d\u011d\u011c\ue37e\u0117\u011f\ue37f\u011b\u0120\ue380\u0118\u0121\ue381\u011d\u0122\ue382\u0104\u0127\ue383\u011d\u0128\ue384\u011c\u012e\ue385\u0119";
        BLITZ[1][9] = "\u010f\ue386\u011d\u0110\ue387\u0119\u0114\ue388\u0115\u0115\ue389\u011d\u0116\ue38a\u0119\u0119\ue38b\u0114\u011a\ue38c\u011d\u011b\ue38d\u011d\u011c\ue38e\u0114\u011f\ue38f\u011a\u0120\ue390\u011d\u0121\ue391\u011d\u0122\ue392\u0103\u0127\ue393\u011c\u0128\ue394\u011a\u012e\ue395\u0119";
        BLITZ[1][10] = "\u010f\ue396\u011d\u0110\ue397\u0113\u0114\ue398\u0111\u0115\ue399\u011d\u0116\ue39a\u0114\u0119\ue39b\u0113\u011a\ue39c\u011d\u011b\ue39d\u011d\u011c\ue39e\u0112\u011f\ue39f\u011a\u0120\ue3a0\u011d\u0121\ue3a1\u011d\u0122\ue3a2\u010c\u0125\ue3a3\u011a\u0127\ue3a4\u011b\u0128\ue3a5\u011a\u012e\ue3a6\u0116";
        BLITZ[1][11] = "\u0114\ue3a7\u010d\u0115\ue3a8\u0117\u0116\ue3a9\u0110\u0119\ue3aa\u0112\u011a\ue3ab\u011d\u011b\ue3ac\u010e\u011c\ue3ad\u0112\u011f\ue3ae\u0116\u0120\ue3af\u011d\u0121\ue3b0\u011d\u0122\ue3b1\u010c\u0125\ue3b2\u0119\u0127\ue3b3\u011a\u0128\ue3b4\u0119";
        BLITZ[1][12] = "\u0114\ue3b5\u011d\u0115\ue3b6\u0116\u0116\ue3b7\u0109\u0119\ue3b8\u0112\u011a\ue3b9\u011a\u011b\ue3ba\u010d\u011c\ue3bb\u0112\u0120\ue3bc\u011d\u0121\ue3bd\u011d\u0122\ue3be\u0111\u0125\ue3bf\u0119\u0126\ue3c0\u0116\u0127\ue3c1\u011d\u0128\ue3c2\u0118\u012d\ue3c3\u010a";
        BLITZ[1][13] = "\u0114\ue3c4\u011b\u0115\ue3c5\u0116\u0116\ue3c6\u0103\u0119\ue3c7\u0111\u011a\ue3c8\u0110\u011b\ue3c9\u010c\u011c\ue3ca\u0112\u011f\ue3cb\u0111\u0120\ue3cc\u011c\u0121\ue3cd\u011d\u0122\ue3ce\u0111\u0125\ue3cf\u0119\u0126\ue3d0\u0118\u0127\ue3d1\u011d\u0128\ue3d2\u0118\u012d\ue3d3\u0110";
        BLITZ[1][14] = "\u0114\ue3d4\u011a\u0115\ue3d5\u0115\u0116\ue3d6\u0103\u0119\ue3d7\u011d\u011a\ue3d8\u0110\u011b\ue3d9\u010b\u011c\ue3da\u0112\u011f\ue3db\u0111\u0120\ue3dc\u0118\u0121\ue3dd\u011d\u0122\ue3de\u0112\u0125\ue3df\u0118\u0126\ue3e0\u0117\u0127\ue3e1\u011d\u0128\ue3e2\u0118\u012d\ue3e3\u0109\u012e\ue3e4\u0118";
        BLITZ[1][15] = "\u0114\ue3e5\u0119\u0115\ue3e6\u0115\u0116\ue3e7\u0103\u0119\ue3e8\u011b\u011a\ue3e9\u0104\u011b\ue3ea\u0103\u011c\ue3eb\u0112\u011f\ue3ec\u0111\u0120\ue3ed\u0116\u0121\ue3ee\u011d\u0122\ue3ef\u0112\u0126\ue3f0\u0116\u0127\ue3f1\u011d\u0128\ue3f2\u0117\u012e\ue3f3\u0117";
        BLITZ[1][16] = "\u0114\ue3f4\u0118\u0115\ue3f5\u0115\u0116\ue3f6\u0103\u0119\ue3f7\u011a\u011a\ue3f8\u011d\u011b\ue3f9\u0102\u011c\ue3fa\u0112\u011f\ue3fb\u0110\u0120\ue3fc\u0115\u0121\ue3fd\u010a\u0122\ue3fe\u0112\u0126\ue3ff\u0115\u0127\ue400\u011d\u0128\ue401\u0107\u012e\ue402\u0117";
        BLITZ[1][17] = "\u0114\ue403\u0118\u0115\ue404\u0115\u0119\ue405\u011d\u011a\ue406\u011d\u011b\ue407\u0102\u011c\ue408\u0112\u0120\ue409\u0114\u0121\ue40a\u0109\u0122\ue40b\u0113\u0126\ue40c\u0114\u0127\ue40d\u011d\u0128\ue40e\u010d";
        BLITZ[1][18] = "\u0114\ue40f\u0117\u0115\ue410\u0115\u0119\ue411\u011d\u011a\ue412\u011d\u011b\ue413\u0101\u011c\ue414\u0112\u0120\ue415\u0113\u0121\ue416\u0109\u0122\ue417\u0113\u0126\ue418\u0114\u0127\ue419\u011d\u0128\ue41a\u010d";
        BLITZ[1][19] = "\u0114\ue41b\u0117\u0115\ue41c\u0114\u0119\ue41d\u011d\u011a\ue41e\u011d\u011c\ue41f\u0112\u0120\ue420\u0113\u0121\ue421\u0108\u0122\ue422\u0113\u0126\ue423\u0114\u0127\ue424\u011d\u0128\ue425\u010d";
        BLITZ[1][20] = "\u0114\ue426\u0117\u0115\ue427\u0114\u0119\ue428\u011d\u011a\ue429\u011d\u011c\ue42a\u0112\u0120\ue42b\u0113\u0121\ue42c\u0108\u0122\ue42d\u0113\u0126\ue42e\u0114\u0127\ue42f\u011d\u0128\ue430\u010d";
        BLITZ[1][21] = "\u0114\ue431\u0117\u0115\ue432\u0114\u0119\ue433\u011d\u011a\ue434\u011d\u011c\ue435\u0112\u0120\ue436\u0113\u0121\ue437\u0108\u0122\ue438\u0113\u0126\ue439\u0113\u0127\ue43a\u011d\u0128\ue43b\u010d";
        BLITZ[1][22] = "\u0114\ue43c\u0117\u0115\ue43d\u0114\u0119\ue43e\u011d\u011a\ue43f\u011d\u011c\ue440\u0112\u0120\ue441\u0113\u0121\ue442\u0108\u0122\ue443\u0113\u0126\ue444\u0113\u0127\ue445\u011d\u0128\ue446\u010d";
    }

    static String plate(String name) {
        return PLATES.get(name);
    }

    static int tileAdvance(char c) {
        return TILE_ADV.charAt(java.util.Arrays.binarySearch(TILE_CODES.toCharArray(), c)) - 0x100;
    }

    public static Art get(String name) {
        return ARTS.get(name);
    }

    static Map<String, Art> all() {
        return ARTS;
    }

    public static List<Fx> fx(String scene) {
        return FX.getOrDefault(scene, List.of());
    }

    static String flash(int side, int step) {
        String s = step < 0 || step >= STEPS ? null : BLITZ[side][step];
        return s == null ? "" : s;
    }

    /** Lage der Namenskarte im Schritt step: {sichtbar in Promille, dx, dy}. */
    static int[] card(int side, int step) {
        int[] c = CARD[Math.min(step, STEPS - 1)];
        return new int[]{c[side * 3], c[side * 3 + 1], c[side * 3 + 2]};
    }
}
