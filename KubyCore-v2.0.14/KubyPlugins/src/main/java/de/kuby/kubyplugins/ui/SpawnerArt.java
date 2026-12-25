package de.kuby.kubyplugins.ui;

import java.util.List;

/** Bewegte Bilder im Spawner-Menü. ERZEUGT von tools/build_ui2_spawner.py, nicht von Hand ändern. */
final class SpawnerArt {
    private SpawnerArt() {}

    private static final List<String> MOBS = List.of("blaze", "cave_spider", "chicken", "cow", "creeper", "drowned", "enderman", "glow_squid", "guardian", "husk", "iron_golem", "magma_cube", "mooshroom", "pig", "rabbit", "sheep", "silverfish", "skeleton", "slime", "spider", "squid", "stray", "witch", "wither_skeleton", "zombie", "zombified_piglin");
    private static final List<String> MINES = List.of("mine_90", "mine_63", "mine_51");

    /** Sprite unter block/fx/spw/ zu einem Bild des Satzes „spawner/“, null: steht still. */
    static String live(String name) {
        if (name.equals("cage_header")) return "g104";
        if (name.equals("cage_count")) return "g105";
        if (name.startsWith("mine_")) return MINES.contains(name) ? "h" + MINES.indexOf(name) : null;
        int mob = name.startsWith("cage_") ? MOBS.indexOf(name.substring(7)) : -1;
        return mob < 0 ? null : "g" + ((name.charAt(5) - '0') * 26 + mob);
    }
}
