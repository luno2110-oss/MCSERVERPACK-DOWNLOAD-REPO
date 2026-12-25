package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bilder des Juwelenshops (Schriften kuby:k/j*). ERZEUGT von tools/build_ui2_jshop.py aus tools/assets/ui2/jshop/, nicht von
 * Hand ändern: Zeichen, Größen in GUI-Pixeln und der tatsächliche Vorschub passen genau zu den Schriften im Pack.
 */
public final class JewelArt {
    private JewelArt() {}

    /** Kacheln der Platten: 40 × 36, 9 nebeneinander; Verschiebung höchstens 90. */
    public static final int TILE_W = 40, TILE_H = 36, COLS = 9, SHIFT = 90;

    /** Reihe einer Auflage: Abstand von oben, Höhe, erstes Zeichen, Höhen y mod 9 mit Zeichen im Pack (Bits), Vorschub je Teil. */
    public record Row(int y, int h, int code, int mask, int... adv) {}

    /** Auflage; cell: Breite je Teil; x: feste Lage (-1: frei); hollow: innen durchsichtig (Goldkante). */
    public record Art(String name, int w, int h, int cell, int x, boolean hollow, Row... rows) {
        /** Kann das Bild mit der Oberkante y gezeichnet werden? */
        public boolean at(int y) {
            for (Row r : rows) if ((r.mask() >> Math.floorMod(y + r.y(), 9) & 1) == 0) return false;
            return true;
        }
    }

    /** Möbel- oder Pet-Bild: Zeichen und Vorschub in 40 px (Seite) und 60 px (Quittung). */
    public record Item(char small, int smallAdv, char big, int bigAdv) {}

    /** Kachel einer Bewegung: Atlas-Bild, Lage ab dem Ausgangspunkt der Szene, belegte Fläche. */
    public record Fx(String sprite, int x, int y, int w, int h) {}

    /** Streifen einer bewegten Kulisse: Atlas-Bild, Nummer und Kennung für den Shader, Lage, Textzeile zwischen Platte und Inhalt. */
    public record Stage(String sprite, int code, int mark, int x, int y, int w, int h, int line) {}

    private static final Map<String, List<Stage>> STAGES = new LinkedHashMap<>();
    private static final Map<String, String> PLATES = new LinkedHashMap<>();
    private static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final Map<String, List<Fx>> FX = new LinkedHashMap<>();
    private static final String TILE_CODES = "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147\ue148\ue149\ue14a\ue14b\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue153\ue154\ue155\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188\ue189\ue18a\ue18b\ue18c\ue18d\ue18e\ue18f\ue190\ue191\ue192\ue193\ue194\ue195\ue196\ue197\ue198\ue199\ue19a\ue19b\ue19c\ue19d\ue19e\ue19f\ue1a0\ue1a1\ue1a2\ue1a3\ue1a4\ue1a5\ue1a6\ue1a7\ue1a8\ue1a9\ue1aa\ue1ab\ue1ac\ue1ad\ue1ae\ue1af\ue1b0\ue1b1\ue1b2\ue1b3\ue1b4\ue1b5\ue1b6\ue1b7\ue1b8\ue1b9\ue1ba\ue1bb\ue1bc\ue1bd\ue1be\ue1bf\ue1c0\ue1c1\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue1c9\ue1ca\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue1d2\ue1d3\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207\ue208\ue209\ue20a\ue20b\ue20c\ue20d\ue20e\ue20f\ue210\ue211\ue212\ue213\ue214\ue215\ue216\ue217\ue218\ue219\ue21a\ue21b\ue21c\ue21d\ue21e\ue21f\ue220\ue221\ue222\ue223\ue224\ue225\ue226\ue227\ue228\ue229\ue22a\ue22b\ue22c\ue22d\ue22e\ue22f\ue230\ue231\ue232\ue233\ue234\ue235\ue236\ue237\ue238\ue239\ue23a\ue23b\ue23c\ue23d\ue23e\ue23f\ue240\ue241\ue242\ue243\ue244\ue245\ue246\ue247\ue248\ue249\ue24a\ue24b\ue24c\ue24d\ue24e\ue24f\ue250\ue251\ue252\ue253\ue254\ue255\ue256\ue257\ue258\ue259\ue25a\ue25b\ue25c\ue25d\ue25e\ue25f\ue260\ue261\ue262\ue263\ue264\ue265\ue266\ue267\ue268\ue269\ue26a\ue26b\ue26c\ue26d\ue26e\ue26f\ue270\ue271\ue272\ue273\ue274\ue275\ue276\ue277\ue278\ue279\ue27a\ue27b\ue27c\ue27d\ue27e\ue27f\ue280\ue281\ue282\ue283\ue284\ue285\ue286\ue287\ue288\ue289\ue28a\ue28b\ue28c\ue28d\ue28e\ue28f\ue290\ue291\ue292\ue293\ue294\ue295\ue296\ue297\ue298\ue299\ue29a\ue29b\ue29c\ue29d\ue29e\ue29f\ue2a0\ue2a1\ue2a2\ue2a3\ue2a4\ue2a5\ue2a6\ue2a7\ue2a8\ue2a9\ue2aa\ue2ab\ue2ac\ue2ad\ue2ae\ue2af\ue2b0\ue2b1\ue2b2\ue2b3\ue2b4\ue2b5\ue2b6\ue2b7\ue2b8\ue2b9\ue2ba\ue2bb\ue2bc\ue2bd\ue2be\ue2bf\ue2c0\ue2c1\ue2c2\ue2c3\ue2c4\ue2c5\ue2c6\ue2c7\ue2c8\ue2c9\ue2ca\ue2cb\ue2cc\ue2cd\ue2ce\ue2cf\ue2d0\ue2d1\ue2d2\ue2d3\ue2d4\ue2d5\ue2d6\ue2d7\ue2d8\ue2d9\ue2da\ue2db\ue2dc\ue2dd\ue2de\ue2df\ue2e0\ue2e1\ue2e2\ue2e3\ue2e4\ue2e5\ue2e6\ue2e7\ue2e8\ue2e9\ue2ea\ue2eb\ue2ec\ue2ed\ue2ee\ue2ef\ue2f0\ue2f1\ue2f2\ue2f3\ue2f4\ue2f5\ue2f6\ue2f7\ue2f8\ue2f9\ue2fa\ue2fb\ue2fc\ue2fd\ue2fe\ue2ff\ue300\ue301\ue302\ue303\ue304\ue305\ue306\ue307\ue308\ue309\ue30a\ue30b\ue30c\ue30d\ue30e\ue30f\ue310\ue311\ue312\ue313\ue314\ue315\ue316\ue317\ue318\ue319\ue31a\ue31b\ue31c\ue31d\ue31e\ue31f\ue320\ue321\ue322\ue323\ue324\ue325\ue326\ue327\ue328\ue329\ue32a\ue32b\ue32c\ue32d\ue32e\ue32f\ue330\ue331\ue332\ue333\ue334\ue335\ue336\ue337\ue338\ue339\ue33a\ue33b\ue33c\ue33d\ue33e\ue33f\ue340\ue341\ue342\ue343\ue344\ue345\ue346\ue347\ue348\ue349\ue34a\ue34b\ue34c\ue34d\ue34e\ue34f\ue350\ue351\ue352\ue353\ue354\ue355\ue356\ue357\ue358\ue359\ue35a\ue35b\ue35c\ue35d\ue35e\ue35f\ue360\ue361\ue362\ue363\ue364\ue365\ue366\ue367\ue368\ue369\ue36a\ue36b\ue36c\ue36d\ue36e\ue36f\ue370\ue371\ue372\ue373\ue374\ue375\ue376\ue377\ue378\ue379\ue37a\ue37b\ue37c\ue37d\ue37e\ue37f\ue380\ue381\ue382\ue383\ue384\ue385\ue386\ue387\ue388\ue389\ue38a\ue38b\ue38c\ue38d\ue38e\ue38f\ue390\ue391\ue392\ue393\ue394\ue395\ue396\ue397\ue398\ue399\ue39a\ue39b\ue39c\ue39d\ue39e\ue39f\ue3a0\ue3a1\ue3a2\ue3a3\ue3a4\ue3a5\ue3a6\ue3a7\ue3a8\ue3a9\ue3aa\ue3ab\ue3ac\ue3ad\ue3ae\ue3af\ue3b0\ue3b1\ue3b2\ue3b3\ue3b4\ue3b5\ue3b6\ue3b7\ue3b8\ue3b9\ue3ba\ue3bb\ue3bc\ue3bd\ue3be\ue3bf\ue3c0\ue3c1\ue3c2\ue3c3\ue3c4\ue3c5\ue3c6\ue3c7\ue3c8\ue3c9\ue3ca\ue3cb\ue3cc\ue3cd\ue3ce\ue3cf\ue3d0\ue3d1\ue3d2\ue3d3\ue3d4\ue3d5\ue3d6\ue3d7\ue3d8\ue3d9\ue3da\ue3db\ue3dc\ue3dd\ue3de\ue3df\ue3e0\ue3e1\ue3e2\ue3e3\ue3e4\ue3e5\ue3e6\ue3e7\ue3e8\ue3e9\ue3ea\ue3eb\ue3ec\ue3ed\ue3ee\ue3ef\ue3f0\ue3f1\ue3f2\ue3f3\ue3f4\ue3f5\ue3f6\ue3f7\ue3f8\ue3f9\ue3fa\ue3fb\ue3fc\ue3fd\ue3fe\ue3ff\ue400\ue401\ue402\ue403\ue404\ue405\ue406\ue407\ue408\ue409\ue40a\ue40b\ue40c\ue40d\ue40e\ue40f\ue410\ue411\ue412\ue413\ue414\ue415\ue416\ue417";
    private static final String TILE_ADV = "\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129";

    private static void put(Art a) {
        ARTS.put(a.name(), a);
    }

    private static void item(String id, int small, int smallAdv, int big, int bigAdv) {
        ITEMS.put(id, new Item((char) small, smallAdv, (char) big, bigAdv));
    }

    static {
        PLATES.put("home_smp", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147");
        PLATES.put("home_surv", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue148\ue149\ue14a\ue14b\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue153\ue154\ue155\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147");
        PLATES.put("home_sky", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188\ue189\ue18a\ue18b\ue18c\ue18d\ue18e\ue18f\ue190\ue191\ue192\ue193\ue194\ue195\ue196\ue197\ue198\ue199\ue19a\ue19b\ue19c\ue19d\ue19e\ue19f\ue1a0\ue1a1");
        PLATES.put("pakete", "\ue1a2\ue1a3\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue1a4\ue1a5\ue1a6\ue1a7\ue1a8\ue1a9\ue1aa\ue1ab\ue1ac\ue1ad\ue1ae\ue1af\ue1b0\ue1b1\ue1b2\ue1b3\ue1b4\ue1b5\ue1b6\ue1b7\ue1b8\ue1b9\ue1ba\ue1bb\ue1bc\ue1bd\ue1be\ue1bf\ue1c0\ue1c1\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue1c9\ue1ca\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue1d2\ue1d3\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("raenge_smp", "\ue1e3\ue1e4\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207\ue208\ue209\ue20a\ue20b\ue20c\ue20d\ue20e\ue20f\ue210\ue211\ue212\ue213\ue214\ue215\ue216\ue217\ue218\ue219\ue21a\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("raenge_surv", "\ue1e3\ue1e4\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue21b\ue21c\ue21d\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue21e\ue21f\ue220\ue221\ue222\ue223\ue224\ue225\ue226\ue227\ue228\ue229\ue22a\ue22b\ue22c\ue22d\ue22e\ue22f\ue230\ue231\ue232\ue233\ue234\ue235\ue236\ue237\ue238\ue239\ue23a\ue23b\ue20c\ue20d\ue20e\ue20f\ue210\ue211\ue23c\ue23d\ue23e\ue215\ue216\ue217\ue218\ue219\ue21a\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("keys_smp", "\ue23f\ue240\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue241\ue242\ue243\ue244\ue245\ue246\ue247\ue248\ue249\ue24a\ue24b\ue24c\ue24d\ue24e\ue24f\ue250\ue251\ue252\ue253\ue254\ue255\ue256\ue257\ue258\ue259\ue25a\ue25b\ue25c\ue25d\ue25e\ue25f\ue260\ue261\ue262\ue263\ue264\ue265\ue266\ue267\ue268\ue269\ue26a\ue26b\ue26c\ue26d\ue26e\ue26f\ue270\ue271\ue272\ue273\ue274\ue275\ue276\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("keys_surv", "\ue23f\ue240\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue277\ue278\ue243\ue244\ue279\ue27a\ue27b\ue27c\ue27d\ue27e\ue27f\ue24c\ue24d\ue280\ue281\ue282\ue283\ue284\ue253\ue254\ue255\ue256\ue257\ue285\ue286\ue287\ue25b\ue25c\ue25d\ue25e\ue25f\ue260\ue261\ue262\ue263\ue264\ue265\ue266\ue267\ue268\ue269\ue26a\ue26b\ue26c\ue26d\ue26e\ue26f\ue270\ue271\ue272\ue273\ue274\ue275\ue276\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("keys_sky", "\ue23f\ue240\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue288\ue289\ue28a\ue28b\ue28c\ue28d\ue28e\ue28f\ue290\ue291\ue292\ue293\ue294\ue295\ue296\ue297\ue298\ue299\ue29a\ue29b\ue29c\ue29d\ue29e\ue29f\ue2a0\ue2a1\ue2a2\ue25c\ue25d\ue25e\ue25f\ue260\ue261\ue262\ue263\ue264\ue265\ue266\ue267\ue268\ue269\ue26a\ue26b\ue26c\ue26d\ue26e\ue26f\ue270\ue271\ue272\ue273\ue274\ue275\ue276\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("pass", "\ue2a3\ue2a4\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue2a5\ue2a6\ue2a7\ue2a8\ue2a9\ue2aa\ue2ab\ue2ac\ue2ad\ue2ae\ue2af\ue2b0\ue2b1\ue2b2\ue2b3\ue2b4\ue2b5\ue2b6\ue2b7\ue2b8\ue2b9\ue2ba\ue2bb\ue2bc\ue2bd\ue2be\ue2bf\ue2c0\ue2c1\ue2c2\ue2c3\ue2c4\ue2c5\ue2c6\ue2c7\ue2c8\ue2c9\ue2ca\ue2cb\ue2cc\ue2cd\ue2ce\ue2cf\ue2d0\ue2d1\ue2d2\ue2d3\ue2d4\ue2d5\ue2d6\ue2d7\ue2d8\ue2d9\ue2da\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("pass_aktion", "\ue2a3\ue2a4\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue2a5\ue2db\ue2dc\ue2dd\ue2a9\ue2aa\ue2de\ue2df\ue2e0\ue2ae\ue2e1\ue2e2\ue2e3\ue2b2\ue2e4\ue2e5\ue2e6\ue2e7\ue2b7\ue2e8\ue2e9\ue2ea\ue2bb\ue2eb\ue2ec\ue2ed\ue2bf\ue2c0\ue2c1\ue2c2\ue2c3\ue2c4\ue2c5\ue2c6\ue2c7\ue2c8\ue2c9\ue2ca\ue2cb\ue2cc\ue2cd\ue2ce\ue2cf\ue2d0\ue2d1\ue2d2\ue2d3\ue2d4\ue2d5\ue2d6\ue2d7\ue2d8\ue2d9\ue2da\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("farmpass", "\ue2ee\ue2ef\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue2f0\ue2f1\ue2f2\ue2f3\ue2f4\ue2f5\ue2f6\ue2f7\ue2f8\ue2f9\ue2fa\ue2fb\ue2fc\ue2fd\ue2fe\ue2ff\ue300\ue301\ue302\ue303\ue304\ue305\ue306\ue307\ue308\ue309\ue30a\ue30b\ue30c\ue30d\ue30e\ue30f\ue310\ue311\ue312\ue313\ue314\ue315\ue316\ue317\ue318\ue319\ue31a\ue31b\ue31c\ue31d\ue31e\ue31f\ue320\ue321\ue322\ue323\ue324\ue325\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("tokens", "\ue326\ue327\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue328\ue329\ue32a\ue32b\ue32c\ue32d\ue32e\ue32f\ue330\ue331\ue332\ue333\ue334\ue335\ue336\ue337\ue338\ue339\ue33a\ue33b\ue33c\ue33d\ue33e\ue33f\ue340\ue341\ue342\ue343\ue344\ue345\ue346\ue347\ue348\ue349\ue34a\ue34b\ue34c\ue34d\ue34e\ue34f\ue350\ue351\ue352\ue353\ue354\ue355\ue356\ue357\ue358\ue359\ue35a\ue35b\ue35c\ue35d\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("moebel", "\ue35e\ue35f\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue360\ue361\ue362\ue363\ue364\ue365\ue366\ue367\ue368\ue369\ue36a\ue36b\ue36c\ue36d\ue36e\ue36f\ue370\ue371\ue372\ue373\ue374\ue375\ue376\ue377\ue378\ue379\ue37a\ue37b\ue37c\ue37d\ue37e\ue37f\ue380\ue381\ue382\ue383\ue384\ue385\ue386\ue387\ue388\ue389\ue38a\ue38b\ue38c\ue38d\ue38e\ue38f\ue390\ue391\ue392\ue393\ue394\ue395\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("pets", "\ue396\ue397\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue398\ue399\ue39a\ue39b\ue39c\ue39d\ue39e\ue39f\ue3a0\ue3a1\ue3a2\ue3a3\ue3a4\ue3a5\ue3a6\ue3a7\ue3a8\ue3a9\ue372\ue373\ue374\ue375\ue376\ue377\ue378\ue379\ue37a\ue37b\ue37c\ue37d\ue37e\ue37f\ue380\ue381\ue382\ue383\ue384\ue385\ue386\ue387\ue388\ue389\ue38a\ue38b\ue38c\ue38d\ue38e\ue38f\ue390\ue391\ue392\ue393\ue394\ue395\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("geschenk", "\ue3aa\ue3ab\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue3ac\ue3ad\ue3ae\ue3af\ue3b0\ue3b1\ue3b2\ue3b3\ue3b4\ue3b5\ue3b6\ue3b7\ue3b8\ue3b9\ue3ba\ue3bb\ue3bc\ue3bd\ue3be\ue3bf\ue3c0\ue3c1\ue3c2\ue3c3\ue3c4\ue3c5\ue3c6\ue3c7\ue3c8\ue3c9\ue3ca\ue3cb\ue3cc\ue3cd\ue3ce\ue3cf\ue3d0\ue3d1\ue3d2\ue3d3\ue3d4\ue3d5\ue3d6\ue3d7\ue3d8\ue3d9\ue3da\ue3db\ue3dc\ue3dd\ue3de\ue3df\ue3e0\ue3e1\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        PLATES.put("store", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue3e2\ue3e3\ue3e4\ue3e5\ue3e6\ue3e7\ue3e8\ue3e9\ue3ea\ue3eb\ue3ec\ue3ed\ue3ee\ue3ef\ue3f0\ue3f1\ue3f2\ue3f3\ue3f4\ue3f5\ue3f6\ue3f7\ue3f8\ue3f9\ue3fa\ue3fb\ue3fc\ue3fd\ue3fe\ue3ff\ue400\ue401\ue402\ue403\ue404\ue405\ue406\ue407\ue408\ue409\ue40a\ue40b\ue40c\ue40d\ue40e\ue40f\ue410\ue411\ue412\ue413\ue414\ue415\ue416\ue417\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2");
        arts0();
        arts1();
        arts2();
        items();
        fx();
        stages();
    }

    private static void arts0() {
        put(new Art("btn_76_19_red", 82, 25, 82, -1, false, new Row(0, 25, 0xE418, 0x10, 81)));
        put(new Art("btn_79_19_dark", 85, 25, 85, -1, false, new Row(0, 25, 0xE419, 0x10, 84)));
        put(new Art("btn_142_19_dark", 148, 25, 74, -1, false, new Row(0, 25, 0xE41A, 0x10, 75, 73)));
        put(new Art("btn_138_19_gold", 144, 25, 72, -1, false, new Row(0, 25, 0xE41C, 0x10, 73, 71)));
        put(new Art("btn_144_19_dark", 150, 25, 75, -1, false, new Row(0, 25, 0xE41E, 0x10, 76, 74)));
        put(new Art("btn_80_19_dark", 86, 25, 43, -1, false, new Row(0, 25, 0xE420, 0x10, 44, 42)));
        put(new Art("btn_150_19_green", 156, 25, 78, -1, false, new Row(0, 25, 0xE422, 0x10, 79, 77)));
        put(new Art("btn_97_19_dark", 103, 25, 52, -1, false, new Row(0, 25, 0xE424, 0x10, 53, 50)));
        put(new Art("blatt_l_dark", 34, 25, 34, -1, false, new Row(0, 25, 0xE426, 0x10, 33)));
        put(new Art("blatt_r_dark", 34, 25, 34, -1, false, new Row(0, 25, 0xE427, 0x10, 33)));
        put(new Art("blatt_l_off", 34, 25, 34, -1, false, new Row(0, 25, 0xE428, 0x10, 33)));
        put(new Art("blatt_r_off", 34, 25, 34, -1, false, new Row(0, 25, 0xE429, 0x10, 33)));
        put(new Art("btn_98_17_gold", 104, 23, 52, -1, false, new Row(0, 23, 0xE42A, 0x100, 53, 51)));
        put(new Art("btn_98_17_green", 104, 23, 52, -1, false, new Row(0, 23, 0xE42C, 0x100, 53, 51)));
        put(new Art("btn_98_17_off", 104, 23, 52, -1, false, new Row(0, 23, 0xE42E, 0x100, 53, 51)));
        put(new Art("btn_81_16_gold", 87, 22, 44, -1, false, new Row(0, 22, 0xE430, 0xD1, 45, 42)));
        put(new Art("btn_81_16_blue", 87, 22, 44, -1, false, new Row(0, 22, 0xE432, 0xD1, 45, 42)));
        put(new Art("btn_81_16_green", 87, 22, 44, -1, false, new Row(0, 22, 0xE434, 0xD1, 45, 42)));
        put(new Art("btn_81_16_off", 87, 22, 44, -1, false, new Row(0, 22, 0xE436, 0xD1, 45, 42)));
        put(new Art("btn_108_22_gold", 114, 28, 57, -1, false, new Row(0, 28, 0xE438, 0x40, 58, 56)));
        put(new Art("btn_108_22_green", 114, 28, 57, -1, false, new Row(0, 28, 0xE43A, 0x40, 58, 56)));
        put(new Art("btn_108_22_off", 114, 28, 57, -1, false, new Row(0, 28, 0xE43C, 0x40, 58, 56)));
        put(new Art("btn_146_23_gold", 152, 29, 76, -1, false, new Row(0, 29, 0xE43E, 0x40, 77, 75)));
        put(new Art("btn_146_23_blue", 152, 29, 76, -1, false, new Row(0, 29, 0xE440, 0x40, 77, 75)));
        put(new Art("btn_146_23_green", 152, 29, 76, -1, false, new Row(0, 29, 0xE442, 0x40, 77, 75)));
        put(new Art("btn_146_23_off", 152, 29, 76, -1, false, new Row(0, 29, 0xE444, 0x40, 77, 75)));
        put(new Art("btn_102_21_gold", 108, 27, 54, -1, false, new Row(0, 27, 0xE446, 0x142, 55, 53)));
        put(new Art("btn_102_21_green", 108, 27, 54, -1, false, new Row(0, 27, 0xE448, 0x142, 55, 53)));
        put(new Art("btn_102_21_off", 108, 27, 54, -1, false, new Row(0, 27, 0xE44A, 0x142, 55, 53)));
        put(new Art("btn_72_14_gold", 78, 20, 78, -1, false, new Row(0, 20, 0xE44C, 0x44, 77)));
        put(new Art("btn_72_14_green", 78, 20, 78, -1, false, new Row(0, 20, 0xE44D, 0x44, 77)));
        put(new Art("btn_72_14_off", 78, 20, 78, -1, false, new Row(0, 20, 0xE44E, 0x44, 77)));
        put(new Art("btn_57_23_green", 63, 29, 63, -1, false, new Row(0, 29, 0xE44F, 0x10, 62)));
        put(new Art("btn_65_20_dark", 71, 26, 71, -1, false, new Row(0, 26, 0xE450, 0x1, 70)));
        put(new Art("btn_128_22_green", 134, 28, 67, -1, false, new Row(0, 28, 0xE451, 0x2, 68, 66)));
        put(new Art("btn_200_20_green", 206, 26, 69, -1, false, new Row(0, 26, 0xE453, 0x20, 70, 70, 67)));
        put(new Art("btn_200_20_off", 206, 26, 69, -1, false, new Row(0, 26, 0xE456, 0x20, 70, 70, 67)));
        put(new Art("juwel16", 16, 16, 16, -1, false, new Row(0, 16, 0xE459, 0x1FF, 16)));
        put(new Art("juwel15", 15, 15, 15, -1, false, new Row(0, 15, 0xE45A, 0x1FF, 14)));
        put(new Art("juwel12", 12, 12, 12, -1, false, new Row(0, 12, 0xE45B, 0x1FF, 12)));
        put(new Art("juwel9", 9, 9, 9, -1, false, new Row(0, 9, 0xE45C, 0x1FF, 9)));
        put(new Art("schloss", 10, 11, 10, -1, false, new Row(0, 11, 0xE45D, 0x1FF, 11)));
        put(new Art("key14_legendaer", 14, 14, 14, -1, false, new Row(0, 14, 0xE45E, 0x1FF, 15)));
        put(new Art("key14_episch", 14, 14, 14, -1, false, new Row(0, 14, 0xE45F, 0x1FF, 15)));
        put(new Art("key14_kampf", 14, 14, 14, -1, false, new Row(0, 14, 0xE460, 0x1FF, 15)));
        put(new Art("key14_kosmetik", 14, 14, 14, -1, false, new Row(0, 14, 0xE461, 0x1FF, 15)));
        put(new Art("key14_selten", 14, 14, 14, -1, false, new Row(0, 14, 0xE462, 0x1FF, 15)));
        put(new Art("key14_keyall", 14, 14, 14, -1, false, new Row(0, 14, 0xE463, 0x1FF, 15)));
        put(new Art("key14_insel", 14, 14, 14, -1, false, new Row(0, 14, 0xE464, 0x1FF, 14)));
        put(new Art("key14_paket", 14, 14, 14, -1, false, new Row(0, 14, 0xE465, 0x1FF, 15)));
        put(new Art("truhe_0_starter", 70, 58, 70, -1, false, new Row(0, 58, 0xE466, 0x40, 71)));
        put(new Art("truhe_0_profi", 70, 58, 70, -1, false, new Row(0, 58, 0xE467, 0x40, 71)));
        put(new Art("truhe_0_royal", 70, 58, 70, -1, false, new Row(0, 58, 0xE468, 0x40, 71)));
        put(new Art("truhe_1_starter", 70, 58, 70, -1, false, new Row(0, 58, 0xE469, 0x40, 71)));
        put(new Art("truhe_1_starter_gross", 72, 58, 72, -1, false, new Row(0, 58, 0xE46A, 0x10, 73)));
        put(new Art("truhe_1_profi", 70, 58, 70, -1, false, new Row(0, 58, 0xE46B, 0x40, 71)));
        put(new Art("truhe_1_profi_gross", 72, 58, 72, -1, false, new Row(0, 58, 0xE46C, 0x10, 73)));
        put(new Art("truhe_1_royal", 70, 58, 70, -1, false, new Row(0, 58, 0xE46D, 0x40, 71)));
        put(new Art("truhe_1_royal_gross", 72, 58, 72, -1, false, new Row(0, 58, 0xE46E, 0x10, 73)));
        put(new Art("truhe_2_starter", 70, 58, 70, -1, false, new Row(0, 58, 0xE46F, 0x40, 71)));
    }

    private static void arts1() {
        put(new Art("truhe_2_profi", 70, 58, 70, -1, false, new Row(0, 58, 0xE470, 0x40, 71)));
        put(new Art("truhe_2_royal", 70, 58, 70, -1, false, new Row(0, 58, 0xE471, 0x40, 71)));
        put(new Art("siegel", 78, 19, 78, -1, false, new Row(0, 19, 0xE472, 0x100, 79)));
        put(new Art("goldkante", 110, 190, 55, -1, true, new Row(0, 60, 0xE473, 0x10, 56, 56), new Row(60, 60, 0xE475, 0x2, 56, 56), new Row(120, 70, 0xE477, 0x80, 56, 56)));
        put(new Art("eckschild", 43, 41, 43, -1, false, new Row(0, 41, 0xE479, 0x8, 44)));
        put(new Art("band", 55, 15, 55, -1, false, new Row(0, 15, 0xE47A, 0x1A2, 56)));
        put(new Art("fach_smp_0", 71, 63, 71, 7, false, new Row(0, 63, 0xE47B, 0x2, 72)));
        put(new Art("fach_smp_1", 72, 63, 72, 75, false, new Row(0, 63, 0xE47C, 0x2, 73)));
        put(new Art("fach_smp_2", 72, 63, 72, 144, false, new Row(0, 63, 0xE47D, 0x2, 73)));
        put(new Art("fach_smp_3", 72, 63, 72, 213, false, new Row(0, 63, 0xE47E, 0x2, 73)));
        put(new Art("fach_smp_4", 71, 63, 71, 282, false, new Row(0, 63, 0xE47F, 0x2, 72)));
        put(new Art("fach_surv_0", 71, 63, 71, 7, false, new Row(0, 63, 0xE480, 0x2, 72)));
        put(new Art("fach_surv_1", 72, 63, 72, 75, false, new Row(0, 63, 0xE481, 0x2, 73)));
        put(new Art("fach_surv_2", 72, 63, 72, 144, false, new Row(0, 63, 0xE482, 0x2, 73)));
        put(new Art("fach_surv_3", 72, 63, 72, 213, false, new Row(0, 63, 0xE483, 0x2, 73)));
        put(new Art("fach_surv_4", 71, 63, 71, 282, false, new Row(0, 63, 0xE484, 0x2, 72)));
        put(new Art("fach_sky_0", 117, 63, 59, 7, false, new Row(0, 63, 0xE485, 0x2, 60, 59)));
        put(new Art("fach_sky_1", 118, 63, 59, 121, false, new Row(0, 63, 0xE487, 0x2, 60, 60)));
        put(new Art("fach_sky_2", 117, 63, 59, 236, false, new Row(0, 63, 0xE489, 0x2, 60, 59)));
        put(new Art("bild_legendaer", 107, 124, 54, -1, false, new Row(0, 84, 0xE48B, 0x20, 55, 54), new Row(84, 40, 0xE48D, 0x100, 55, 54)));
        put(new Art("frei_legendaer", 107, 124, 54, -1, false, new Row(0, 84, 0xE48F, 0x20, 55, 41), new Row(84, 40, 0xE491, 0x100, 43, 1)));
        put(new Art("bild_episch", 107, 124, 54, -1, false, new Row(0, 84, 0xE493, 0x20, 55, 54), new Row(84, 40, 0xE495, 0x100, 55, 54)));
        put(new Art("frei_episch", 107, 124, 54, -1, false, new Row(0, 84, 0xE497, 0x20, 55, 41), new Row(84, 40, 0xE499, 0x100, 41, 1)));
        put(new Art("bild_kampf", 107, 124, 54, -1, false, new Row(0, 84, 0xE49B, 0x20, 55, 54), new Row(84, 40, 0xE49D, 0x100, 55, 54)));
        put(new Art("frei_kampf", 107, 124, 54, -1, false, new Row(0, 84, 0xE49F, 0x20, 55, 40), new Row(84, 40, 0xE4A1, 0x100, 46, 1)));
        put(new Art("bild_kosmetik", 107, 124, 54, -1, false, new Row(0, 84, 0xE4A3, 0x20, 55, 54), new Row(84, 40, 0xE4A5, 0x100, 55, 54)));
        put(new Art("frei_kosmetik", 107, 124, 54, -1, false, new Row(0, 84, 0xE4A7, 0x20, 55, 54), new Row(84, 40, 0xE4A9, 0x100, 55, 54)));
        put(new Art("bild_selten", 107, 124, 54, -1, false, new Row(0, 84, 0xE4AB, 0x20, 55, 54), new Row(84, 40, 0xE4AD, 0x100, 55, 54)));
        put(new Art("frei_selten", 107, 124, 54, -1, false, new Row(0, 84, 0xE4AF, 0x20, 55, 41), new Row(84, 40, 0xE4B1, 0x100, 44, 1)));
        put(new Art("bild_keyall", 107, 124, 54, -1, false, new Row(0, 84, 0xE4B3, 0x20, 55, 54), new Row(84, 40, 0xE4B5, 0x100, 55, 54)));
        put(new Art("frei_keyall", 107, 124, 54, -1, false, new Row(0, 84, 0xE4B7, 0x20, 55, 41), new Row(84, 40, 0xE4B9, 0x100, 42, 1)));
        put(new Art("bild_insel", 107, 124, 54, -1, false, new Row(0, 84, 0xE4BB, 0x20, 55, 54), new Row(84, 40, 0xE4BD, 0x100, 55, 54)));
        put(new Art("frei_insel", 107, 124, 54, -1, false, new Row(0, 84, 0xE4BF, 0x20, 55, 35), new Row(84, 40, 0xE4C1, 0x100, 55, 1)));
        put(new Art("bild_paket", 107, 124, 54, -1, false, new Row(0, 84, 0xE4C3, 0x20, 55, 54), new Row(84, 40, 0xE4C5, 0x100, 55, 54)));
        put(new Art("frei_paket", 107, 124, 54, -1, false, new Row(0, 84, 0xE4C7, 0x20, 55, 41), new Row(84, 40, 0xE4C9, 0x100, 55, 41)));
        put(new Art("menge_0", 45, 34, 45, 131, false, new Row(0, 34, 0xE4CB, 0x100, 46)));
        put(new Art("menge_1", 45, 34, 45, 172, false, new Row(0, 34, 0xE4CC, 0x100, 46)));
        put(new Art("menge_2", 46, 34, 46, 213, false, new Row(0, 34, 0xE4CD, 0x100, 47)));
        put(new Art("menge_3", 45, 34, 45, 255, false, new Row(0, 34, 0xE4CE, 0x100, 46)));
        put(new Art("menge_4", 45, 34, 45, 296, false, new Row(0, 34, 0xE4CF, 0x100, 46)));
        put(new Art("reiter_moebel_0", 52, 24, 52, 7, false, new Row(0, 24, 0xE4D0, 0x2, 53)));
        put(new Art("reiter_moebel_1", 52, 24, 52, 56, false, new Row(0, 24, 0xE4D1, 0x2, 53)));
        put(new Art("reiter_moebel_2", 52, 24, 52, 105, false, new Row(0, 24, 0xE4D2, 0x2, 53)));
        put(new Art("reiter_moebel_3", 52, 24, 52, 154, false, new Row(0, 24, 0xE4D3, 0x2, 53)));
        put(new Art("reiter_moebel_4", 52, 24, 52, 203, false, new Row(0, 24, 0xE4D4, 0x2, 53)));
        put(new Art("reiter_moebel_5", 52, 24, 52, 252, false, new Row(0, 24, 0xE4D5, 0x2, 53)));
        put(new Art("reiter_moebel_6", 52, 24, 52, 301, false, new Row(0, 24, 0xE4D6, 0x2, 53)));
        put(new Art("reiter_pets_0", 61, 24, 61, 7, false, new Row(0, 24, 0xE4D7, 0x2, 62)));
        put(new Art("reiter_pets_1", 61, 24, 61, 64, false, new Row(0, 24, 0xE4D8, 0x2, 62)));
        put(new Art("reiter_pets_2", 61, 24, 61, 121, false, new Row(0, 24, 0xE4D9, 0x2, 62)));
        put(new Art("reiter_pets_3", 61, 24, 61, 178, false, new Row(0, 24, 0xE4DA, 0x2, 62)));
        put(new Art("reiter_pets_4", 61, 24, 61, 235, false, new Row(0, 24, 0xE4DB, 0x2, 62)));
        put(new Art("reiter_pets_5", 61, 24, 61, 292, false, new Row(0, 24, 0xE4DC, 0x2, 62)));
        put(new Art("kachel", 88, 88, 44, -1, false, new Row(0, 64, 0xE4DD, 0x22, 45, 43), new Row(64, 24, 0xE4DF, 0x44, 45, 43)));
        put(new Art("quittung", 262, 190, 66, -1, false, new Row(0, 78, 0xE4E1, 0x10, 67, 67, 67, 63), new Row(78, 50, 0xE4E5, 0x2, 67, 67, 67, 63), new Row(128, 62, 0xE4E9, 0x40, 67, 67, 67, 63)));
        put(new Art("gekauft_starter", 88, 66, 44, -1, false, new Row(0, 66, 0xE4ED, 0x20, 45, 39)));
        put(new Art("gekauft_profi", 88, 66, 44, -1, false, new Row(0, 66, 0xE4EF, 0x20, 45, 38)));
        put(new Art("gekauft_royal", 88, 66, 44, -1, false, new Row(0, 66, 0xE4F1, 0x20, 45, 39)));
        put(new Art("gekauft_ticket", 88, 66, 44, -1, false, new Row(0, 66, 0xE4F3, 0x20, 45, 43)));
        put(new Art("gekauft_passplus", 88, 66, 44, -1, false, new Row(0, 66, 0xE4F5, 0x20, 45, 43)));
    }

    private static void arts2() {
        put(new Art("gekauft_vip", 88, 66, 44, -1, false, new Row(0, 66, 0xE4F7, 0x20, 45, 31)));
        put(new Art("gekauft_ultimate", 88, 66, 44, -1, false, new Row(0, 66, 0xE4F9, 0x20, 45, 37)));
        put(new Art("gekauft_warrior", 88, 66, 44, -1, false, new Row(0, 66, 0xE4FB, 0x20, 45, 33)));
        put(new Art("gekauft_legend", 88, 66, 44, -1, false, new Row(0, 66, 0xE4FD, 0x20, 45, 34)));
        put(new Art("gekauft_art_rank_platin", 88, 66, 44, -1, false, new Row(0, 66, 0xE4FF, 0x20, 45, 36)));
        put(new Art("gekauft_art_rank_diamant", 88, 66, 44, -1, false, new Row(0, 66, 0xE501, 0x20, 45, 37)));
        put(new Art("gekauft_art_rank_smaragd", 88, 66, 44, -1, false, new Row(0, 66, 0xE503, 0x20, 45, 37)));
        put(new Art("gekauft_art_rank_netherit", 88, 66, 44, -1, false, new Row(0, 66, 0xE505, 0x20, 45, 37)));
        put(new Art("gekauft_art_tok_25", 88, 66, 44, -1, false, new Row(0, 66, 0xE507, 0x20, 45, 36)));
        put(new Art("gekauft_art_tok_75", 88, 66, 44, -1, false, new Row(0, 66, 0xE509, 0x20, 45, 37)));
        put(new Art("gekauft_art_tok_250", 88, 66, 44, -1, false, new Row(0, 66, 0xE50B, 0x20, 45, 33)));
        put(new Art("gekauft_art_ov_furniture", 88, 66, 44, -1, false, new Row(0, 66, 0xE50D, 0x20, 45, 35)));
        put(new Art("gekauft_art_ov_pets", 88, 66, 44, -1, false, new Row(0, 66, 0xE50F, 0x20, 45, 29)));
        put(new Art("gekauft_keyleg", 88, 66, 44, -1, false, new Row(0, 66, 0xE511, 0x20, 45, 32)));
        put(new Art("gekauft_keyepi", 88, 66, 44, -1, false, new Row(0, 66, 0xE513, 0x20, 45, 33)));
        put(new Art("gekauft_keywar", 88, 66, 44, -1, false, new Row(0, 66, 0xE515, 0x20, 45, 31)));
        put(new Art("gekauft_keycos", 88, 66, 44, -1, false, new Row(0, 66, 0xE517, 0x20, 45, 31)));
        put(new Art("gekauft_keyrar", 88, 66, 44, -1, false, new Row(0, 66, 0xE519, 0x20, 45, 32)));
        put(new Art("gekauft_key_keyall", 88, 66, 44, -1, false, new Row(0, 66, 0xE51B, 0x20, 45, 33)));
        put(new Art("gekauft_art_key_farm", 88, 66, 44, -1, false, new Row(0, 66, 0xE51D, 0x20, 45, 27)));
        put(new Art("gekauft_art_kiste_holz", 88, 66, 44, -1, false, new Row(0, 66, 0xE51F, 0x20, 45, 35)));
    }

    private static void items() {
        item("f_aktenkoffer", 0xE521, 41, 0xE5DF, 61);
        item("f_anrichte", 0xE522, 41, 0xE5E0, 61);
        item("f_anzeigetafel", 0xE523, 38, 0xE5E1, 57);
        item("f_bank_gruen", 0xE524, 41, 0xE5E2, 61);
        item("f_bank_weiss", 0xE525, 41, 0xE5E3, 61);
        item("f_bankschild", 0xE526, 41, 0xE5E4, 61);
        item("f_banner_1", 0xE527, 28, 0xE5E5, 41);
        item("f_banner_2", 0xE528, 28, 0xE5E6, 41);
        item("f_banner_3", 0xE529, 26, 0xE5E7, 39);
        item("f_banner_4", 0xE52A, 26, 0xE5E8, 39);
        item("f_banner_5", 0xE52B, 34, 0xE5E9, 51);
        item("f_banner_6", 0xE52C, 34, 0xE5EA, 51);
        item("f_banner_7", 0xE52D, 36, 0xE5EB, 53);
        item("f_banner_8", 0xE52E, 32, 0xE5EC, 47);
        item("f_banner_9", 0xE52F, 32, 0xE5ED, 47);
        item("f_barhocker", 0xE530, 40, 0xE5EE, 59);
        item("f_bauerntisch", 0xE531, 41, 0xE5EF, 61);
        item("f_beistelltisch", 0xE532, 40, 0xE5F0, 59);
        item("f_blumenhocker_1", 0xE533, 37, 0xE5F1, 55);
        item("f_blumenhocker_2", 0xE534, 38, 0xE5F2, 57);
        item("f_buerostuhl", 0xE535, 34, 0xE5F3, 51);
        item("f_bunte_stoffe", 0xE536, 41, 0xE5F4, 61);
        item("f_casino_hocker", 0xE537, 34, 0xE5F5, 51);
        item("f_chip_vitrine", 0xE538, 41, 0xE5F6, 61);
        item("f_chipstapel", 0xE539, 41, 0xE5F7, 61);
        item("f_computer", 0xE53A, 38, 0xE5F8, 57);
        item("f_esstisch", 0xE53B, 41, 0xE5F9, 61);
        item("f_felsen_1", 0xE53C, 37, 0xE5FA, 55);
        item("f_felsen_2", 0xE53D, 40, 0xE5FB, 59);
        item("f_fliegenpilz", 0xE53E, 41, 0xE5FC, 61);
        item("f_geldautomat", 0xE53F, 32, 0xE5FD, 47);
        item("f_geldbuendel", 0xE540, 41, 0xE5FE, 61);
        item("f_geldkoffer", 0xE541, 41, 0xE5FF, 61);
        item("f_geldstapel", 0xE542, 40, 0xE600, 59);
        item("f_haengepflanze_1", 0xE543, 32, 0xE601, 47);
        item("f_haengepflanze_2", 0xE544, 32, 0xE602, 47);
        item("f_haengepflanze_3", 0xE545, 32, 0xE603, 47);
        item("f_haengepflanze_4", 0xE546, 32, 0xE604, 47);
        item("f_haengepflanze_5", 0xE547, 32, 0xE605, 47);
        item("f_haengepflanze_6", 0xE548, 32, 0xE606, 47);
        item("f_haengepflanze_7", 0xE549, 32, 0xE607, 47);
        item("f_haengepflanze_8", 0xE54A, 32, 0xE608, 47);
        item("f_haengepflanze_9", 0xE54B, 33, 0xE609, 49);
        item("f_handkarren_1", 0xE54C, 41, 0xE60A, 61);
        item("f_handkarren_2", 0xE54D, 41, 0xE60B, 61);
        item("f_holzbank", 0xE54E, 41, 0xE60C, 61);
        item("f_holzstuhl", 0xE54F, 34, 0xE60D, 51);
        item("f_holztafel", 0xE550, 41, 0xE60E, 61);
        item("f_holztisch", 0xE551, 40, 0xE60F, 59);
        item("f_holzwand", 0xE552, 37, 0xE610, 55);
        item("f_kaktus", 0xE553, 30, 0xE611, 45);
        item("f_kamera", 0xE554, 41, 0xE612, 61);
        item("f_kissenstapel", 0xE555, 41, 0xE613, 61);
        item("f_klapphocker", 0xE556, 41, 0xE614, 61);
        item("f_kleiderpuppe_1", 0xE557, 34, 0xE615, 51);
        item("f_kleiderpuppe_2", 0xE558, 33, 0xE616, 49);
        item("f_kleiderpuppe_3", 0xE559, 36, 0xE617, 53);
        item("f_kleiderpuppe_4", 0xE55A, 30, 0xE618, 45);
        item("f_kleiderschrank", 0xE55B, 34, 0xE619, 51);
        item("f_kleiderstange_1", 0xE55C, 41, 0xE61A, 61);
        item("f_kleiderstange_2", 0xE55D, 36, 0xE61B, 53);
        item("f_kommode", 0xE55E, 41, 0xE61C, 61);
        item("f_kuby_apfelkiste", 0xE55F, 40, 0xE61D, 59);
        item("f_kuby_bank_blau", 0xE560, 40, 0xE61E, 59);
        item("f_kuby_bank_gruen", 0xE561, 40, 0xE61F, 59);
        item("f_kuby_bank_rot", 0xE562, 40, 0xE620, 59);
        item("f_kuby_baumtopf_1", 0xE563, 33, 0xE621, 49);
        item("f_kuby_baumtopf_2", 0xE564, 34, 0xE622, 51);
        item("f_kuby_baumtopf_3", 0xE565, 34, 0xE623, 51);
        item("f_kuby_baumtopf_4", 0xE566, 34, 0xE624, 51);
        item("f_kuby_birkentopf_2", 0xE567, 34, 0xE625, 51);
        item("f_kuby_birkentopf_3", 0xE568, 34, 0xE626, 51);
        item("f_kuby_blumentopf_1", 0xE569, 33, 0xE627, 49);
        item("f_kuby_blumentopf_2", 0xE56A, 34, 0xE628, 51);
        item("f_kuby_holzbank", 0xE56B, 40, 0xE629, 59);
        item("f_kuby_holzstuhl", 0xE56C, 33, 0xE62A, 49);
        item("f_kuby_obstkiste", 0xE56D, 40, 0xE62B, 59);
        item("f_kuby_obstkiste_schraeg", 0xE56E, 40, 0xE62C, 59);
        item("f_kuby_stuhl_blau", 0xE56F, 33, 0xE62D, 49);
        item("f_kuby_stuhl_gruen", 0xE570, 36, 0xE62E, 53);
        item("f_kuby_stuhl_rot", 0xE571, 33, 0xE62F, 49);
        item("f_kuby_topf_gross", 0xE572, 40, 0xE630, 59);
        item("f_kuby_topf_klein", 0xE573, 40, 0xE631, 59);
        item("f_kuby_topf_mittel", 0xE574, 40, 0xE632, 59);
        item("f_ladenschild", 0xE575, 41, 0xE633, 61);
        item("f_lehnbank", 0xE576, 37, 0xE634, 55);
        item("f_lehnstuhl", 0xE577, 33, 0xE635, 49);
        item("f_marktstand_1", 0xE578, 41, 0xE636, 61);
        item("f_marktstand_2", 0xE579, 41, 0xE637, 61);
        item("f_marktstand_3", 0xE57A, 41, 0xE638, 61);
        item("f_marktstand_4", 0xE57B, 41, 0xE639, 61);
        item("f_obstkorb", 0xE57C, 34, 0xE63A, 51);
        item("f_offenes_fach", 0xE57D, 38, 0xE63B, 57);
        item("f_papierstapel", 0xE57E, 41, 0xE63C, 61);
        item("f_pflanzbrett", 0xE57F, 41, 0xE63D, 61);
        item("f_pflanzkasten", 0xE580, 40, 0xE63E, 59);
        item("f_pilzchen_braun", 0xE581, 41, 0xE63F, 61);
        item("f_pilzchen_rot", 0xE582, 41, 0xE640, 61);
        item("f_pilzgruppe_braun", 0xE583, 41, 0xE641, 61);
        item("f_pilzgruppe_rot", 0xE584, 41, 0xE642, 61);
        item("f_pinnwand", 0xE585, 37, 0xE643, 55);
        item("f_puppenkopf", 0xE586, 36, 0xE644, 53);
        item("f_ranke_1", 0xE587, 30, 0xE645, 45);
        item("f_ranke_2", 0xE588, 34, 0xE646, 51);
        item("f_ranke_3", 0xE589, 28, 0xE647, 41);
        item("f_ranke_4", 0xE58A, 30, 0xE648, 45);
        item("f_ranke_5", 0xE58B, 34, 0xE649, 51);
        item("f_ranke_6", 0xE58C, 28, 0xE64A, 41);
        item("f_ranke_7", 0xE58D, 30, 0xE64B, 45);
        item("f_ranke_8", 0xE58E, 34, 0xE64C, 51);
        item("f_ranke_9", 0xE58F, 28, 0xE64D, 41);
        item("f_schliessfach", 0xE590, 37, 0xE64E, 55);
        item("f_schranke", 0xE591, 37, 0xE64F, 55);
        item("f_schreibtisch", 0xE592, 41, 0xE650, 61);
        item("f_servierwagen", 0xE593, 38, 0xE651, 57);
        item("f_spiegel", 0xE594, 29, 0xE652, 43);
        item("f_stehlampe", 0xE595, 33, 0xE653, 49);
        item("f_steinpilz", 0xE596, 41, 0xE654, 61);
        item("f_stoffbahn_1", 0xE597, 41, 0xE655, 61);
        item("f_stoffbahn_2", 0xE598, 40, 0xE656, 59);
        item("f_stoffstapel_1", 0xE599, 41, 0xE657, 61);
        item("f_stoffstapel_2", 0xE59A, 41, 0xE658, 61);
        item("f_stuhl_blau", 0xE59B, 34, 0xE659, 51);
        item("f_stuhl_weiss", 0xE59C, 34, 0xE65A, 51);
        item("f_tafel_gruen", 0xE59D, 41, 0xE65B, 61);
        item("f_tafel_weiss", 0xE59E, 41, 0xE65C, 61);
        item("f_tisch_gruen", 0xE59F, 40, 0xE65D, 59);
        item("f_tisch_weiss", 0xE5A0, 40, 0xE65E, 59);
        item("f_tischchen", 0xE5A1, 40, 0xE65F, 59);
        item("f_topfpflanze_1", 0xE5A2, 33, 0xE660, 49);
        item("f_topfpflanze_10", 0xE5A3, 33, 0xE661, 49);
        item("f_topfpflanze_11", 0xE5A4, 29, 0xE662, 43);
        item("f_topfpflanze_12", 0xE5A5, 29, 0xE663, 43);
        item("f_topfpflanze_13", 0xE5A6, 33, 0xE664, 49);
        item("f_topfpflanze_14", 0xE5A7, 34, 0xE665, 51);
        item("f_topfpflanze_15", 0xE5A8, 34, 0xE666, 51);
        item("f_topfpflanze_16", 0xE5A9, 41, 0xE667, 61);
        item("f_topfpflanze_17", 0xE5AA, 41, 0xE668, 61);
        item("f_topfpflanze_18", 0xE5AB, 36, 0xE669, 53);
        item("f_topfpflanze_19", 0xE5AC, 30, 0xE66A, 45);
        item("f_topfpflanze_2", 0xE5AD, 30, 0xE66B, 45);
        item("f_topfpflanze_20", 0xE5AE, 33, 0xE66C, 49);
        item("f_topfpflanze_3", 0xE5AF, 34, 0xE66D, 51);
        item("f_topfpflanze_4", 0xE5B0, 33, 0xE66E, 49);
        item("f_topfpflanze_5", 0xE5B1, 29, 0xE66F, 43);
        item("f_topfpflanze_6", 0xE5B2, 32, 0xE670, 47);
        item("f_topfpflanze_7", 0xE5B3, 36, 0xE671, 53);
        item("f_topfpflanze_8", 0xE5B4, 33, 0xE672, 49);
        item("f_topfpflanze_9", 0xE5B5, 32, 0xE673, 47);
        item("f_tresortuer", 0xE5B6, 36, 0xE674, 53);
        item("f_vitrine", 0xE5B7, 41, 0xE675, 61);
        item("f_vorhang_1", 0xE5B8, 29, 0xE676, 43);
        item("f_vorhang_2", 0xE5B9, 28, 0xE677, 41);
        item("f_vorhang_3", 0xE5BA, 33, 0xE678, 49);
        item("f_vorhang_4", 0xE5BB, 29, 0xE679, 43);
        item("f_vorhang_5", 0xE5BC, 28, 0xE67A, 41);
        item("f_vorhang_6", 0xE5BD, 33, 0xE67B, 49);
        item("f_vorratskiste_1", 0xE5BE, 40, 0xE67C, 59);
        item("f_vorratskiste_10", 0xE5BF, 38, 0xE67D, 57);
        item("f_vorratskiste_11", 0xE5C0, 38, 0xE67E, 57);
        item("f_vorratskiste_12", 0xE5C1, 40, 0xE67F, 59);
        item("f_vorratskiste_13", 0xE5C2, 40, 0xE680, 59);
        item("f_vorratskiste_14", 0xE5C3, 40, 0xE681, 59);
        item("f_vorratskiste_15", 0xE5C4, 40, 0xE682, 59);
        item("f_vorratskiste_16", 0xE5C5, 40, 0xE683, 59);
        item("f_vorratskiste_17", 0xE5C6, 40, 0xE684, 59);
        item("f_vorratskiste_18", 0xE5C7, 41, 0xE685, 61);
        item("f_vorratskiste_19", 0xE5C8, 41, 0xE686, 61);
        item("f_vorratskiste_2", 0xE5C9, 40, 0xE687, 59);
        item("f_vorratskiste_20", 0xE5CA, 41, 0xE688, 61);
        item("f_vorratskiste_21", 0xE5CB, 41, 0xE689, 61);
        item("f_vorratskiste_22", 0xE5CC, 41, 0xE68A, 61);
        item("f_vorratskiste_23", 0xE5CD, 41, 0xE68B, 61);
        item("f_vorratskiste_24", 0xE5CE, 41, 0xE68C, 61);
        item("f_vorratskiste_25", 0xE5CF, 41, 0xE68D, 61);
        item("f_vorratskiste_26", 0xE5D0, 41, 0xE68E, 61);
        item("f_vorratskiste_3", 0xE5D1, 40, 0xE68F, 59);
        item("f_vorratskiste_4", 0xE5D2, 40, 0xE690, 59);
        item("f_vorratskiste_5", 0xE5D3, 40, 0xE691, 59);
        item("f_vorratskiste_6", 0xE5D4, 37, 0xE692, 55);
        item("f_vorratskiste_7", 0xE5D5, 40, 0xE693, 59);
        item("f_vorratskiste_8", 0xE5D6, 40, 0xE694, 59);
        item("f_vorratskiste_9", 0xE5D7, 40, 0xE695, 59);
        item("f_waage", 0xE5D8, 36, 0xE696, 53);
        item("f_wegweiser_1", 0xE5D9, 33, 0xE697, 49);
        item("f_wegweiser_2", 0xE5DA, 33, 0xE698, 49);
        item("f_wegweiser_3", 0xE5DB, 40, 0xE699, 59);
        item("f_wegweiser_4", 0xE5DC, 33, 0xE69A, 49);
        item("f_wegweiser_5", 0xE5DD, 33, 0xE69B, 49);
        item("f_wegweiser_6", 0xE5DE, 40, 0xE69C, 59);
        item("p_anzuki", 0xE69D, 38, 0xE6CE, 57);
        item("p_baby_creeper", 0xE69E, 41, 0xE6CF, 61);
        item("p_baby_enderman", 0xE69F, 38, 0xE6D0, 57);
        item("p_baby_phoenix", 0xE6A0, 40, 0xE6D1, 59);
        item("p_baby_warden", 0xE6A1, 37, 0xE6D2, 55);
        item("p_baby_wither", 0xE6A2, 41, 0xE6D3, 61);
        item("p_baby_zombie", 0xE6A3, 40, 0xE6D4, 59);
        item("p_basaltling", 0xE6A4, 37, 0xE6D5, 55);
        item("p_chorusling", 0xE6A5, 41, 0xE6D6, 61);
        item("p_donnerzahn", 0xE6A6, 37, 0xE6D7, 55);
        item("p_dunkelzahn", 0xE6A7, 37, 0xE6D8, 55);
        item("p_eiszahn", 0xE6A8, 37, 0xE6D9, 55);
        item("p_endfunke", 0xE6A9, 38, 0xE6DA, 57);
        item("p_endportalchen", 0xE6AA, 36, 0xE6DB, 53);
        item("p_endsteinchen", 0xE6AB, 36, 0xE6DC, 53);
        item("p_frostmagierin", 0xE6AC, 37, 0xE6DD, 55);
        item("p_goldhamster", 0xE6AD, 40, 0xE6DE, 59);
        item("p_hexenkatze", 0xE6AE, 38, 0xE6DF, 57);
        item("p_hexlein", 0xE6AF, 36, 0xE6E0, 53);
        item("p_kampftiger", 0xE6B0, 37, 0xE6E1, 55);
        item("p_karmesinpilz", 0xE6B1, 36, 0xE6E2, 53);
        item("p_knarzi", 0xE6B2, 41, 0xE6E3, 61);
        item("p_knochenmagier", 0xE6B3, 36, 0xE6E4, 53);
        item("p_kristallini", 0xE6B4, 36, 0xE6E5, 53);
        item("p_laubdrache", 0xE6B5, 37, 0xE6E6, 55);
        item("p_magmadrache", 0xE6B6, 36, 0xE6E7, 53);
        item("p_magmara", 0xE6B7, 36, 0xE6E8, 53);
        item("p_miauberer", 0xE6B8, 34, 0xE6E9, 51);
        item("p_mondzahn", 0xE6B9, 37, 0xE6EA, 55);
        item("p_nachtdrache", 0xE6BA, 36, 0xE6EB, 53);
        item("p_nebelzahn", 0xE6BB, 37, 0xE6EC, 55);
        item("p_netherknirps", 0xE6BC, 36, 0xE6ED, 53);
        item("p_perlchen", 0xE6BD, 37, 0xE6EE, 55);
        item("p_portalchen", 0xE6BE, 33, 0xE6EF, 49);
        item("p_rabenkoenig", 0xE6BF, 38, 0xE6F0, 57);
        item("p_roboflitz", 0xE6C0, 38, 0xE6F1, 57);
        item("p_schwarzsteinchen", 0xE6C1, 34, 0xE6F2, 51);
        item("p_seelenfunke", 0xE6C2, 37, 0xE6F3, 55);
        item("p_shulki", 0xE6C3, 36, 0xE6F4, 53);
        item("p_sonnendrache", 0xE6C4, 36, 0xE6F5, 53);
        item("p_steindrache", 0xE6C5, 36, 0xE6F6, 53);
        item("p_sumpfhexe", 0xE6C6, 36, 0xE6F7, 53);
        item("p_truhling", 0xE6C7, 36, 0xE6F8, 53);
        item("p_waldwaechter", 0xE6C8, 40, 0xE6F9, 59);
        item("p_wasserdrache", 0xE6C9, 36, 0xE6FA, 53);
        item("p_winddrache", 0xE6CA, 41, 0xE6FB, 61);
        item("p_wirrpilz", 0xE6CB, 37, 0xE6FC, 55);
        item("p_wunschbaer", 0xE6CC, 41, 0xE6FD, 61);
        item("p_zauberspinne", 0xE6CD, 40, 0xE6FE, 59);
    }

    private static void fx() {
        FX.put("schatzkammer", List.of(new Fx("b0", 73, 94, 18, 18), new Fx("b1", 129, 102, 14, 15), new Fx("b2", 96, 62, 12, 13), new Fx("b3", 217, 102, 16, 16), new Fx("b4", 270, 99, 19, 19), new Fx("b5", 137, 82, 20, 21), new Fx("b6", 219, 95, 17, 16), new Fx("b7", 205, 88, 20, 20), new Fx("b8", 128, 100, 18, 18), new Fx("b9", 252, 62, 12, 12), new Fx("b10", 72, 91, 21, 21), new Fx("b11", 138, 105, 13, 13), new Fx("b12", 272, 101, 16, 17), new Fx("b13", 18, 95, 18, 19), new Fx("b14", 49, 112, 23, 22), new Fx("b15", 57, 122, 20, 20), new Fx("b16", 311, 93, 23, 23), new Fx("b17", 306, 104, 18, 18), new Fx("b18", 284, 117, 22, 21)));
        FX.put("krone", List.of(new Fx("b19", 132, 75, 44, 43), new Fx("b20", 175, 75, 44, 43), new Fx("b21", 218, 75, 10, 43), new Fx("b22", 132, 117, 44, 3), new Fx("b23", 175, 117, 44, 3)));
        FX.put("siegel", List.of(new Fx("b24", 142, 142, 44, 16), new Fx("b25", 185, 142, 33, 16)));
        FX.put("truhe_starter", List.of(new Fx("b26", 147, 89, 33, 32), new Fx("b27", 179, 89, 33, 32), new Fx("b28", 211, 89, 4, 32), new Fx("b29", 147, 120, 33, 7), new Fx("b30", 179, 120, 33, 7), new Fx("b31", 211, 120, 4, 7)));
        FX.put("truhe_profi", List.of(new Fx("b32", 143, 80, 33, 32), new Fx("b33", 175, 80, 34, 32), new Fx("b34", 208, 80, 9, 32), new Fx("b35", 143, 111, 33, 19), new Fx("b36", 175, 111, 34, 19), new Fx("b37", 208, 111, 9, 19)));
        FX.put("pakete", List.of(new Fx("b38", 27, 72, 18, 18), new Fx("b39", 212, 98, 16, 15), new Fx("b40", 261, 70, 17, 17), new Fx("b41", 142, 72, 19, 18), new Fx("b42", 96, 97, 18, 18), new Fx("b43", 325, 95, 20, 20), new Fx("b44", 22, 87, 14, 14), new Fx("b45", 136, 85, 17, 17), new Fx("b46", 252, 86, 15, 14)));
        FX.put("paketlinie", List.of(new Fx("b47", 0, 80, 43, 23), new Fx("b48", 43, 80, 43, 23), new Fx("b49", 85, 80, 25, 23)));
        FX.put("eckschild", List.of(new Fx("b50", -43, -4, 44, 43), new Fx("b51", 0, -4, 6, 43)));
        FX.put("band", List.of(new Fx("b52", -3, 0, 44, 19), new Fx("b53", 40, 0, 18, 19)));
        FX.put("eiskrone", List.of(new Fx("b54", 19, 108, 44, 38), new Fx("b55", 62, 108, 9, 38)));
        FX.put("premium", List.of(new Fx("b56", 204, 62, 44, 43), new Fx("b57", 247, 62, 44, 43), new Fx("b58", 290, 62, 38, 43), new Fx("b59", 204, 104, 44, 24), new Fx("b60", 247, 104, 44, 24), new Fx("b61", 290, 104, 38, 24)));
        FX.put("premium_aktion", List.of(new Fx("b62", 215, 74, 36, 36), new Fx("b63", 250, 74, 36, 36), new Fx("b64", 285, 74, 32, 36), new Fx("b65", 215, 109, 36, 20), new Fx("b66", 250, 109, 36, 20), new Fx("b67", 285, 109, 32, 20)));
        FX.put("ernte", List.of(new Fx("b68", 18, 183, 43, 43), new Fx("b69", 60, 183, 22, 43), new Fx("b70", 18, 225, 43, 16), new Fx("b71", 60, 225, 22, 16)));
        FX.put("fluegel", List.of(new Fx("b72", 95, 59, 43, 31), new Fx("b73", 138, 59, 1, 31)));
        FX.put("sakura_fach", List.of(new Fx("b74", 218, 64, 20, 18), new Fx("b75", 218, 81, 20, 14), new Fx("b76", 237, 81, 3, 14), new Fx("b77", 260, 83, 20, 16)));
        FX.put("sakura_bild", List.of(new Fx("b78", 14, 133, 22, 22), new Fx("b79", 14, 154, 22, 17), new Fx("b80", 35, 154, 4, 17), new Fx("b81", 70, 176, 22, 18)));
        FX.put("lorbeer", List.of(new Fx("b82", 113, 59, 43, 43), new Fx("b83", 198, 59, 44, 43), new Fx("b84", 241, 59, 6, 43), new Fx("b85", 113, 101, 43, 21), new Fx("b86", 198, 101, 44, 21), new Fx("b87", 241, 101, 6, 21)));
    }

    private static void stages() {
        STAGES.put("home_smp", List.of(new Stage("stg/k0", 0, 220, 12, 60, 336, 48, 1), new Stage("stg/k0", 0, 221, 12, 108, 336, 36, 3), new Stage("stg/k0", 0, 222, 12, 144, 336, 23, 7)));
        STAGES.put("home_sky", List.of(new Stage("stg/k1", 32, 220, 12, 60, 336, 48, 1), new Stage("stg/k1", 32, 221, 12, 108, 336, 36, 3), new Stage("stg/k1", 32, 222, 12, 144, 336, 8, 7)));
        STAGES.put("keys_smp", List.of(new Stage("stg/k1", 33, 220, 12, 122, 107, 22, 3), new Stage("stg/k1", 33, 221, 12, 144, 107, 36, 7), new Stage("stg/k1", 33, 222, 12, 180, 107, 36, 11), new Stage("stg/k1", 33, 223, 12, 216, 107, 30, 15)));
        STAGES.put("farmpass", List.of(new Stage("stg/k1", 34, 220, 12, 60, 336, 48, 1), new Stage("stg/k1", 34, 221, 12, 108, 336, 13, 3)));
        STAGES.put("pass", List.of(new Stage("stg/k1", 35, 220, 12, 60, 164, 48, 1), new Stage("stg/k1", 35, 221, 12, 108, 164, 36, 3), new Stage("stg/k1", 35, 222, 12, 144, 164, 8, 7), new Stage("stg/k3", 96, 220, 184, 60, 164, 48, 1), new Stage("stg/k3", 96, 221, 184, 108, 164, 36, 3), new Stage("stg/k3", 96, 222, 184, 144, 164, 8, 7)));
        STAGES.put("pass_aktion", List.of(new Stage("stg/k1", 36, 220, 12, 60, 164, 48, 1), new Stage("stg/k1", 36, 221, 12, 108, 164, 36, 3), new Stage("stg/k1", 36, 222, 12, 144, 164, 8, 7), new Stage("stg/k3", 97, 220, 184, 60, 164, 48, 1), new Stage("stg/k3", 97, 221, 184, 108, 164, 36, 3), new Stage("stg/k3", 97, 222, 184, 144, 164, 8, 7)));
        STAGES.put("store", List.of(new Stage("stg/k2", 64, 220, 12, 60, 336, 48, 1), new Stage("stg/k2", 64, 221, 12, 108, 336, 36, 3), new Stage("stg/k2", 64, 222, 12, 144, 336, 6, 7)));
        STAGES.put("geschenk", List.of(new Stage("stg/k3", 98, 220, 12, 60, 108, 48, 1), new Stage("stg/k3", 98, 221, 12, 108, 108, 36, 3), new Stage("stg/k3", 98, 222, 12, 144, 108, 36, 7), new Stage("stg/k3", 98, 223, 12, 180, 108, 36, 11), new Stage("stg/k3", 98, 224, 12, 216, 108, 29, 15)));
        STAGES.put("raenge_smp", List.of(new Stage("stg/k4", 128, 220, 12, 108, 336, 36, 3), new Stage("stg/k4", 128, 221, 12, 144, 336, 5, 7)));
        STAGES.put("home_surv", List.of(new Stage("stg/k0", 0, 220, 12, 60, 336, 48, 1), new Stage("stg/k0", 0, 221, 12, 108, 336, 36, 3), new Stage("stg/k0", 0, 222, 12, 144, 336, 23, 7)));
        STAGES.put("keys_surv", List.of(new Stage("stg/k1", 33, 220, 12, 122, 107, 22, 3), new Stage("stg/k1", 33, 221, 12, 144, 107, 36, 7), new Stage("stg/k1", 33, 222, 12, 180, 107, 36, 11), new Stage("stg/k1", 33, 223, 12, 216, 107, 30, 15)));
        STAGES.put("keys_sky", List.of(new Stage("stg/k1", 33, 220, 12, 122, 107, 22, 3), new Stage("stg/k1", 33, 221, 12, 144, 107, 36, 7), new Stage("stg/k1", 33, 222, 12, 180, 107, 36, 11), new Stage("stg/k1", 33, 223, 12, 216, 107, 30, 15)));
    }

    /** Zeichen einer Platte, Zeile für Zeile; null wenn unbekannt. */
    public static String plate(String name) {
        return PLATES.get(name);
    }

    public static java.util.Set<String> plates() {
        return PLATES.keySet();
    }

    static int tileAdvance(char c) {
        return TILE_ADV.charAt(java.util.Arrays.binarySearch(TILE_CODES.toCharArray(), c)) - 0x100;
    }

    public static Art get(String name) {
        return ARTS.get(name);
    }

    public static Map<String, Art> all() {
        return ARTS;
    }

    /** Artikelbild nach Dateiname („f_stuhl_blau“, „p_baby_creeper“); null wenn unbekannt. */
    public static Item item(String id) {
        return ITEMS.get(id);
    }

    public static List<Fx> fx(String scene) {
        return FX.getOrDefault(scene, List.of());
    }

    /** Bewegte Kulissen einer Platte. */
    public static List<Stage> stages(String plate) {
        return STAGES.getOrDefault(plate, List.of());
    }
}
