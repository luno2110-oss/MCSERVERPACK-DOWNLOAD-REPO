package de.kuby.kubyplugins.ui;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.kuby.kubyplugins.ui.JewelArt.Art;
import de.kuby.kubyplugins.ui.JewelArt.Fx;
import de.kuby.kubyplugins.ui.JewelArt.Row;
import de.kuby.kubyplugins.ui.JewelArt.Stage;

/**
 * Bilder des Itemshops (Schriften kuby:k/s*). ERZEUGT von tools/build_ui2_ishop.py aus tools/assets/ui2/ishop/, nicht von Hand
 * ändern. Aufbau wie {@link JewelArt}.
 */
public final class ItemShopArt {
    private ItemShopArt() {}

    /** Item-Bild: Nummer im Bogen, Zellgröße, letzte deckende Spalte. */
    private record Item(int index, int cell, int pen) {}

    private static final Map<String, String> PLATES = new LinkedHashMap<>();
    private static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new HashMap<>();
    private static final Map<String, List<Fx>> FX = new LinkedHashMap<>();
    private static final Map<String, List<Stage>> STAGES = new LinkedHashMap<>();
    private static final String TILE_CODES = "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147\ue148\ue149\ue14a\ue14b\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue153\ue154\ue155\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188\ue189\ue18a\ue18b\ue18c\ue18d\ue18e\ue18f\ue190\ue191\ue192\ue193\ue194\ue195\ue196\ue197\ue198\ue199\ue19a\ue19b\ue19c\ue19d\ue19e\ue19f\ue1a0\ue1a1\ue1a2\ue1a3\ue1a4\ue1a5\ue1a6\ue1a7\ue1a8\ue1a9\ue1aa\ue1ab\ue1ac\ue1ad\ue1ae\ue1af\ue1b0\ue1b1\ue1b2\ue1b3\ue1b4\ue1b5\ue1b6\ue1b7\ue1b8\ue1b9\ue1ba\ue1bb\ue1bc\ue1bd\ue1be\ue1bf\ue1c0\ue1c1\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue1c9\ue1ca\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue1d2\ue1d3\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207\ue208\ue209\ue20a\ue20b\ue20c\ue20d\ue20e\ue20f\ue210\ue211\ue212\ue213\ue214\ue215\ue216\ue217\ue218\ue219\ue21a\ue21b\ue21c\ue21d\ue21e\ue21f\ue220\ue221\ue222\ue223\ue224\ue225\ue226\ue227\ue228\ue229\ue22a\ue22b\ue22c\ue22d\ue22e\ue22f\ue230\ue231\ue232\ue233\ue234\ue235\ue236\ue237\ue238\ue239\ue23a\ue23b\ue23c\ue23d\ue23e\ue23f\ue240\ue241";
    private static final String TILE_ADV = "\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129\u0129";
    /** Material oder Kuby-Werkzeug : Zellgröße : letzte deckende Spalte. */
    private static final String IDS = "COBBLESTONE:64:60 OAK_PLANKS:64:60 GLASS:64:60 STONE_BRICKS:64:60 SPRUCE_PLANKS:64:60 "
            + "BIRCH_PLANKS:64:60 JUNGLE_PLANKS:64:60 ACACIA_PLANKS:64:60 DARK_OAK_PLANKS:64:60 MANGROVE_PLANKS:64:60 "
            + "CHERRY_PLANKS:64:60 PALE_OAK_PLANKS:64:60 BAMBOO_PLANKS:64:60 CRIMSON_PLANKS:64:60 WARPED_PLANKS:64:60 "
            + "OAK_LOG:64:60 SPRUCE_LOG:64:60 BIRCH_LOG:64:60 JUNGLE_LOG:64:60 ACACIA_LOG:64:60 "
            + "DARK_OAK_LOG:64:60 MANGROVE_LOG:64:60 CHERRY_LOG:64:60 PALE_OAK_LOG:64:60 STRIPPED_OAK_LOG:64:60 "
            + "STRIPPED_SPRUCE_LOG:64:60 STRIPPED_BIRCH_LOG:64:60 STRIPPED_DARK_OAK_LOG:64:60 STRIPPED_CHERRY_LOG:64:60 BAMBOO_MOSAIC:64:60 "
            + "STONE:64:60 SMOOTH_STONE:64:60 MOSSY_STONE_BRICKS:64:60 CRACKED_STONE_BRICKS:64:60 CHISELED_STONE_BRICKS:64:60 "
            + "MOSSY_COBBLESTONE:64:60 ANDESITE:64:60 POLISHED_ANDESITE:64:60 DIORITE:64:60 POLISHED_DIORITE:64:60 "
            + "GRANITE:64:60 POLISHED_GRANITE:64:60 DEEPSLATE:64:60 COBBLED_DEEPSLATE:64:60 POLISHED_DEEPSLATE:64:60 "
            + "DEEPSLATE_BRICKS:64:60 DEEPSLATE_TILES:64:60 CHISELED_DEEPSLATE:64:60 TUFF:64:60 POLISHED_TUFF:64:60 "
            + "TUFF_BRICKS:64:60 CHISELED_TUFF:64:60 CALCITE:64:60 DRIPSTONE_BLOCK:64:60 BLACKSTONE:64:60 "
            + "POLISHED_BLACKSTONE:64:60 POLISHED_BLACKSTONE_BRICKS:64:60 CHISELED_POLISHED_BLACKSTONE:64:60 BASALT:64:60 SMOOTH_BASALT:64:60 "
            + "POLISHED_BASALT:64:60 SAND:64:60 RED_SAND:64:60 SANDSTONE:64:60 SMOOTH_SANDSTONE:64:60 "
            + "CUT_SANDSTONE:64:60 CHISELED_SANDSTONE:64:60 RED_SANDSTONE:64:60 SMOOTH_RED_SANDSTONE:64:60 CUT_RED_SANDSTONE:64:60 "
            + "BRICKS:64:60 MUD_BRICKS:64:60 PACKED_MUD:64:60 NETHER_BRICKS:64:60 RED_NETHER_BRICKS:64:60 "
            + "CHISELED_NETHER_BRICKS:64:60 QUARTZ_BLOCK:64:60 SMOOTH_QUARTZ:64:60 QUARTZ_BRICKS:64:60 QUARTZ_PILLAR:64:60 "
            + "CHISELED_QUARTZ_BLOCK:64:60 PRISMARINE:64:60 PRISMARINE_BRICKS:64:60 DARK_PRISMARINE:64:60 COPPER_BLOCK:64:60 "
            + "CUT_COPPER:64:60 EXPOSED_COPPER:64:60 WEATHERED_COPPER:64:60 OXIDIZED_COPPER:64:60 WAXED_COPPER_BLOCK:64:60 "
            + "WAXED_CUT_COPPER:64:60 CHISELED_COPPER:64:60 COPPER_GRATE:64:60 WHITE_CONCRETE:64:60 WHITE_CONCRETE_POWDER:64:60 "
            + "WHITE_TERRACOTTA:64:60 WHITE_GLAZED_TERRACOTTA:64:60 WHITE_WOOL:64:60 WHITE_STAINED_GLASS:64:60 LIGHT_GRAY_CONCRETE:64:60 "
            + "LIGHT_GRAY_CONCRETE_POWDER:64:60 LIGHT_GRAY_TERRACOTTA:64:60 LIGHT_GRAY_GLAZED_TERRACOTTA:64:60 LIGHT_GRAY_WOOL:64:60 LIGHT_GRAY_STAINED_GLASS:64:60 "
            + "GRAY_CONCRETE:64:60 GRAY_CONCRETE_POWDER:64:60 GRAY_TERRACOTTA:64:60 GRAY_GLAZED_TERRACOTTA:64:60 GRAY_WOOL:64:60 "
            + "GRAY_STAINED_GLASS:64:60 BLACK_CONCRETE:64:60 BLACK_CONCRETE_POWDER:64:60 BLACK_TERRACOTTA:64:60 BLACK_GLAZED_TERRACOTTA:64:60 "
            + "BLACK_WOOL:64:60 BLACK_STAINED_GLASS:64:60 BROWN_CONCRETE:64:60 BROWN_CONCRETE_POWDER:64:60 BROWN_TERRACOTTA:64:60 "
            + "BROWN_GLAZED_TERRACOTTA:64:60 BROWN_WOOL:64:60 BROWN_STAINED_GLASS:64:60 RED_CONCRETE:64:60 RED_CONCRETE_POWDER:64:60 "
            + "RED_TERRACOTTA:64:60 RED_GLAZED_TERRACOTTA:64:60 RED_WOOL:64:60 RED_STAINED_GLASS:64:60 ORANGE_CONCRETE:64:60 "
            + "ORANGE_CONCRETE_POWDER:64:60 ORANGE_TERRACOTTA:64:60 ORANGE_GLAZED_TERRACOTTA:64:60 ORANGE_WOOL:64:60 ORANGE_STAINED_GLASS:64:60 "
            + "YELLOW_CONCRETE:64:60 YELLOW_CONCRETE_POWDER:64:60 YELLOW_TERRACOTTA:64:60 YELLOW_GLAZED_TERRACOTTA:64:60 YELLOW_WOOL:64:60 "
            + "YELLOW_STAINED_GLASS:64:60 LIME_CONCRETE:64:60 LIME_CONCRETE_POWDER:64:60 LIME_TERRACOTTA:64:60 LIME_GLAZED_TERRACOTTA:64:60 "
            + "LIME_WOOL:64:60 LIME_STAINED_GLASS:64:60 GREEN_CONCRETE:64:60 GREEN_CONCRETE_POWDER:64:60 GREEN_TERRACOTTA:64:60 "
            + "GREEN_GLAZED_TERRACOTTA:64:60 GREEN_WOOL:64:60 GREEN_STAINED_GLASS:64:60 CYAN_CONCRETE:64:60 CYAN_CONCRETE_POWDER:64:60 "
            + "CYAN_TERRACOTTA:64:60 CYAN_GLAZED_TERRACOTTA:64:60 CYAN_WOOL:64:60 CYAN_STAINED_GLASS:64:60 LIGHT_BLUE_CONCRETE:64:60 "
            + "LIGHT_BLUE_CONCRETE_POWDER:64:60 LIGHT_BLUE_TERRACOTTA:64:60 LIGHT_BLUE_GLAZED_TERRACOTTA:64:60 LIGHT_BLUE_WOOL:64:60 LIGHT_BLUE_STAINED_GLASS:64:60 "
            + "BLUE_CONCRETE:64:60 BLUE_CONCRETE_POWDER:64:60 BLUE_TERRACOTTA:64:60 BLUE_GLAZED_TERRACOTTA:64:60 BLUE_WOOL:64:60 "
            + "BLUE_STAINED_GLASS:64:60 PURPLE_CONCRETE:64:60 PURPLE_CONCRETE_POWDER:64:60 PURPLE_TERRACOTTA:64:60 PURPLE_GLAZED_TERRACOTTA:64:60 "
            + "PURPLE_WOOL:64:60 PURPLE_STAINED_GLASS:64:60 MAGENTA_CONCRETE:64:60 MAGENTA_CONCRETE_POWDER:64:60 MAGENTA_TERRACOTTA:64:60 "
            + "MAGENTA_GLAZED_TERRACOTTA:64:60 MAGENTA_WOOL:64:60 MAGENTA_STAINED_GLASS:64:60 PINK_CONCRETE:64:60 PINK_CONCRETE_POWDER:64:60 "
            + "PINK_TERRACOTTA:64:60 PINK_GLAZED_TERRACOTTA:64:60 PINK_WOOL:64:60 PINK_STAINED_GLASS:64:60 TERRACOTTA:64:60 "
            + "TINTED_GLASS:64:60 GLASS_PANE:64:64 DIRT:64:60 COARSE_DIRT:64:60 ROOTED_DIRT:64:60 "
            + "GRASS_BLOCK:64:60 PODZOL:64:60 MYCELIUM:64:60 MUD:64:60 CLAY:64:60 "
            + "GRAVEL:64:60 MOSS_BLOCK:64:60 PALE_MOSS_BLOCK:64:60 SNOW_BLOCK:64:60 PACKED_ICE:64:60 "
            + "BLUE_ICE:64:60 OBSIDIAN:64:60 CRYING_OBSIDIAN:64:60 NETHERRACK:64:60 SOUL_SAND:64:60 "
            + "SOUL_SOIL:64:60 GLOWSTONE:64:60 SEA_LANTERN:64:60 SHROOMLIGHT:64:60 OCHRE_FROGLIGHT:64:60 "
            + "VERDANT_FROGLIGHT:64:60 PEARLESCENT_FROGLIGHT:64:60 HAY_BLOCK:64:60 HONEYCOMB_BLOCK:64:60 BONE_BLOCK:64:60 "
            + "AMETHYST_BLOCK:64:60 RESIN_BRICKS:64:60 BREAD:64:60 COOKED_BEEF:64:60 GOLDEN_CARROT:64:64 "
            + "APPLE:64:56 COOKED_PORKCHOP:64:60 COOKED_CHICKEN:64:60 COOKED_MUTTON:64:56 COOKED_RABBIT:64:64 "
            + "COOKED_COD:64:60 COOKED_SALMON:64:60 BAKED_POTATO:64:60 CARROT:64:64 POTATO:64:56 "
            + "BEETROOT:64:52 MELON_SLICE:64:56 DRIED_KELP:64:64 COOKIE:64:60 PUMPKIN_PIE:64:60 "
            + "CAKE:64:64 MUSHROOM_STEW:64:56 BEETROOT_SOUP:64:56 RABBIT_STEW:64:56 HONEY_BOTTLE:64:52 "
            + "MILK_BUCKET:64:56 GOLDEN_APPLE:64:56 GLISTERING_MELON_SLICE:64:60 WHEAT_SEEDS:64:56 BEETROOT_SEEDS:64:56 "
            + "PUMPKIN_SEEDS:64:56 MELON_SEEDS:64:56 COCOA_BEANS:64:56 TORCHFLOWER_SEEDS:64:60 PITCHER_POD:64:60 "
            + "WHEAT:64:64 SUGAR:64:56 EGG:64:52 PUMPKIN:64:60 MELON:64:60 "
            + "REDSTONE:64:56 REPEATER:64:56 PISTON:64:60 OBSERVER:64:60 HOPPER:64:60 "
            + "REDSTONE_TORCH:64:40 REDSTONE_BLOCK:64:60 COMPARATOR:64:56 STICKY_PISTON:64:60 DISPENSER:64:60 "
            + "DROPPER:64:60 LEVER:64:36 STONE_BUTTON:64:41 OAK_BUTTON:64:41 STONE_PRESSURE_PLATE:64:57 "
            + "OAK_PRESSURE_PLATE:64:57 LIGHT_WEIGHTED_PRESSURE_PLATE:64:57 HEAVY_WEIGHTED_PRESSURE_PLATE:64:57 TRIPWIRE_HOOK:64:44 STRING:64:60 "
            + "DAYLIGHT_DETECTOR:64:60 TARGET:64:60 TRAPPED_CHEST:64:57 SLIME_BLOCK:64:60 HONEY_BLOCK:64:60 "
            + "SCULK_SENSOR:64:60 CALIBRATED_SCULK_SENSOR:64:60 RAIL:64:60 POWERED_RAIL:64:60 DETECTOR_RAIL:64:60 "
            + "ACTIVATOR_RAIL:64:60 MINECART:64:60 CHEST_MINECART:64:60 HOPPER_MINECART:64:60 FURNACE_MINECART:64:60 "
            + "FLOWER_POT:64:52 PAINTING:64:60 LANTERN:64:44 CANDLE:64:48 WHITE_CARPET:64:60 "
            + "LIGHT_GRAY_CARPET:64:60 GRAY_CARPET:64:60 BLACK_CARPET:64:60 BROWN_CARPET:64:60 RED_CARPET:64:60 "
            + "ORANGE_CARPET:64:60 YELLOW_CARPET:64:60 LIME_CARPET:64:60 GREEN_CARPET:64:60 CYAN_CARPET:64:60 "
            + "LIGHT_BLUE_CARPET:64:60 BLUE_CARPET:64:60 PURPLE_CARPET:64:60 MAGENTA_CARPET:64:60 PINK_CARPET:64:60 "
            + "DANDELION:64:44 POPPY:64:48 BLUE_ORCHID:64:60 ALLIUM:64:44 AZURE_BLUET:64:48 "
            + "RED_TULIP:64:48 ORANGE_TULIP:64:40 WHITE_TULIP:64:44 PINK_TULIP:64:40 OXEYE_DAISY:64:44 "
            + "CORNFLOWER:64:44 LILY_OF_THE_VALLEY:64:52 WITHER_ROSE:64:48 TORCHFLOWER:64:64 PINK_PETALS:64:64 "
            + "WILDFLOWERS:64:64 SUNFLOWER:64:48 LILAC:64:56 ROSE_BUSH:64:60 PEONY:64:56 "
            + "PITCHER_PLANT:64:52 SPORE_BLOSSOM:64:56 FLOWERING_AZALEA:64:60 AZALEA:64:60 CACTUS_FLOWER:64:60 "
            + "OPEN_EYEBLOSSOM:64:52 CLOSED_EYEBLOSSOM:64:48 FERN:64:60 LARGE_FERN:64:56 SHORT_GRASS:64:64 "
            + "TALL_GRASS:64:60 DEAD_BUSH:64:60 BUSH:64:64 FIREFLY_BUSH:64:64 LILY_PAD:64:60 "
            + "VINE:64:64 GLOW_LICHEN:64:64 HANGING_ROOTS:64:64 MOSS_CARPET:64:60 PALE_MOSS_CARPET:64:60 "
            + "PALE_HANGING_MOSS:64:64 BIG_DRIPLEAF:64:60 SMALL_DRIPLEAF:64:57 SEA_PICKLE:64:40 KELP:64:60 "
            + "SEAGRASS:64:60 BAMBOO:64:60 SUGAR_CANE:64:60 CACTUS:64:59 SWEET_BERRIES:64:60 "
            + "GLOW_BERRIES:64:56 BROWN_MUSHROOM:64:48 RED_MUSHROOM:64:48 CRIMSON_FUNGUS:64:52 WARPED_FUNGUS:64:52 "
            + "CRIMSON_ROOTS:64:60 WARPED_ROOTS:64:60 NETHER_SPROUTS:64:60 TWISTING_VINES:64:52 WEEPING_VINES:64:60 "
            + "OAK_LEAVES:64:60 SPRUCE_LEAVES:64:60 BIRCH_LEAVES:64:60 JUNGLE_LEAVES:64:60 ACACIA_LEAVES:64:60 "
            + "DARK_OAK_LEAVES:64:60 MANGROVE_LEAVES:64:60 CHERRY_LEAVES:64:60 PALE_OAK_LEAVES:64:60 AZALEA_LEAVES:64:60 "
            + "FLOWERING_AZALEA_LEAVES:64:60 OAK_SAPLING:64:60 SPRUCE_SAPLING:64:52 BIRCH_SAPLING:64:56 JUNGLE_SAPLING:64:48 "
            + "CHERRY_SAPLING:64:60 PALE_OAK_SAPLING:64:56 TUBE_CORAL_BLOCK:64:60 BRAIN_CORAL_BLOCK:64:60 BUBBLE_CORAL_BLOCK:64:60 "
            + "FIRE_CORAL_BLOCK:64:60 HORN_CORAL_BLOCK:64:60 TORCH:64:36 SOUL_TORCH:64:36 SOUL_LANTERN:64:44 "
            + "CAMPFIRE:64:60 SOUL_CAMPFIRE:64:60 REDSTONE_LAMP:64:60 IRON_CHAIN:64:36 COPPER_BULB:64:60 "
            + "LIGHTNING_ROD:64:39 WHITE_CANDLE:64:48 RED_CANDLE:64:48 ORANGE_CANDLE:64:48 YELLOW_CANDLE:64:48 "
            + "LIME_CANDLE:64:48 LIGHT_BLUE_CANDLE:64:48 PURPLE_CANDLE:64:48 PINK_CANDLE:64:48 BLACK_CANDLE:64:48 "
            + "DECORATED_POT:64:56 ITEM_FRAME:64:60 GLOW_ITEM_FRAME:64:60 ARMOR_STAND:64:48 BOOKSHELF:64:60 "
            + "CHISELED_BOOKSHELF:64:60 LECTERN:64:59 BARREL:64:60 CHEST:64:57 CRAFTING_TABLE:64:60 "
            + "LOOM:64:60 CARTOGRAPHY_TABLE:64:60 SMOKER:64:60 BLAST_FURNACE:64:60 ANVIL:64:55 "
            + "GRINDSTONE:64:50 STONECUTTER:64:60 BELL:64:56 CAULDRON:64:52 COMPOSTER:64:60 "
            + "BEEHIVE:64:60 SCAFFOLDING:64:60 LADDER:64:60 IRON_BARS:64:64 OAK_FENCE:64:51 "
            + "SPRUCE_FENCE:64:51 DARK_OAK_FENCE:64:51 CHERRY_FENCE:64:51 OAK_TRAPDOOR:64:60 SPRUCE_TRAPDOOR:64:60 "
            + "IRON_TRAPDOOR:64:60 COPPER_TRAPDOOR:64:60 OAK_DOOR:64:52 SPRUCE_DOOR:64:52 IRON_DOOR:64:52 "
            + "WHITE_BED:64:62 RED_BED:64:62 BLUE_BED:64:62 WHITE_BANNER:64:46 RED_BANNER:64:46 "
            + "BLUE_BANNER:64:46 BLACK_BANNER:64:46 OAK_SIGN:64:60 OAK_HANGING_SIGN:64:60 CHERRY_HANGING_SIGN:64:60 "
            + "POINTED_DRIPSTONE:64:48 AMETHYST_CLUSTER:64:64 JUKEBOX:64:60 NOTE_BLOCK:64:60 CRAFTER:64:60 "
            + "HEAVY_CORE:64:55 CREAKING_HEART:64:60 VAULT:64:60 ENCHANTED_GOLDEN_APPLE:64:56 TNT:64:60 "
            + "TOTEM_OF_UNDYING:64:60 ENDER_PEARL:64:60 TRIDENT:64:60 MACE:64:64 SNIFFER_EGG:64:64 "
            + "OMINOUS_TRIAL_KEY:64:56 EXPERIENCE_BOTTLE:64:56 SADDLE:64:60 NAME_TAG:64:60 bohrer3:54:51 "
            + "bohrer5:54:54 donnerklinge:54:51 enterhaken:54:53 erntesense:54:54 holzfaeller:54:52 "
            + "schmelzhacke:54:54 sellaxt_diamant:54:52 sellaxt_eisen:54:52 sellaxt_gold:54:51 sellaxt_netherit:54:52 "
            + "vampirklinge:54:52 waldfresser:54:52";

    private static void put(Art a) {
        ARTS.put(a.name(), a);
    }

    static {
        PLATES.put("home", "\ue100\ue101\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue109\ue10a\ue10b\ue10c\ue10d\ue10e\ue10f\ue110\ue111\ue112\ue113\ue114\ue115\ue116\ue117\ue118\ue119\ue11a\ue11b\ue11c\ue11d\ue11e\ue11f\ue120\ue121\ue122\ue123\ue124\ue125\ue126\ue127\ue128\ue129\ue12a\ue12b\ue12c\ue12d\ue12e\ue12f\ue130\ue131\ue132\ue133\ue134\ue135\ue136\ue137\ue138\ue139\ue13a\ue13b\ue13c\ue13d\ue13e\ue13f\ue140\ue141\ue142\ue143\ue144\ue145\ue146\ue147");
        PLATES.put("blocks", "\ue148\ue149\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue14a\ue14b\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue153\ue154\ue155\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188");
        PLATES.put("food", "\ue189\ue18a\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue18b\ue18c\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue18d\ue18e\ue18f\ue156\ue157\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188");
        PLATES.put("redstone", "\ue190\ue191\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue192\ue193\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue18d\ue194\ue195\ue196\ue197\ue158\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188");
        PLATES.put("deco", "\ue198\ue199\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue19a\ue19b\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue18d\ue194\ue155\ue156\ue19c\ue19d\ue159\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188");
        PLATES.put("daily", "\ue19e\ue19f\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue1a0\ue1a1\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue18d\ue194\ue155\ue156\ue157\ue1a2\ue1a3\ue15a\ue15b\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188");
        PLATES.put("weekend", "\ue1a4\ue1a5\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue1a6\ue1a7\ue14c\ue14d\ue14e\ue14f\ue150\ue151\ue152\ue18d\ue194\ue155\ue156\ue157\ue158\ue1a8\ue1a9\ue1aa\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue182\ue183\ue184\ue185\ue186\ue187\ue188");
        PLATES.put("search", "\ue1ab\ue1ac\ue102\ue103\ue104\ue105\ue106\ue107\ue108\ue1ad\ue1ae\ue1af\ue1b0\ue1b1\ue1b2\ue1b3\ue1b4\ue1b5\ue18d\ue1b6\ue1b7\ue156\ue1b8\ue1b9\ue1ba\ue1bb\ue1bc\ue15c\ue15d\ue15e\ue15f\ue160\ue161\ue162\ue163\ue164\ue165\ue166\ue167\ue168\ue169\ue16a\ue16b\ue16c\ue16d\ue16e\ue16f\ue170\ue171\ue172\ue173\ue174\ue175\ue176\ue177\ue178\ue179\ue17a\ue17b\ue17c\ue17d\ue17e\ue17f\ue180\ue181\ue1bd\ue1be\ue1bf\ue185\ue186\ue187\ue188");
        PLATES.put("frage_blocks", "\ue1c0\ue1c1\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue1c9\ue1ca\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue1d2\ue1d3\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207");
        PLATES.put("frage_food", "\ue208\ue209\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue20a\ue20b\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue20c\ue20d\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207");
        PLATES.put("frage_redstone", "\ue20e\ue20f\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue210\ue211\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue20c\ue20d\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207");
        PLATES.put("frage_deco", "\ue212\ue213\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue214\ue215\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue1d0\ue1d1\ue20c\ue20d\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue1d9\ue1da\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207");
        PLATES.put("frage_search", "\ue216\ue217\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue218\ue219\ue1cb\ue1cc\ue1cd\ue1ce\ue1cf\ue21a\ue21b\ue20c\ue20d\ue1d4\ue1d5\ue1d6\ue1d7\ue1d8\ue21c\ue21d\ue1db\ue1dc\ue1dd\ue1de\ue1df\ue1e0\ue1e1\ue1e2\ue1e3\ue1e4\ue1e5\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue1eb\ue1ec\ue1ed\ue1ee\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue1f4\ue1f5\ue1f6\ue1f7\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue1fd\ue1fe\ue1ff\ue200\ue21e\ue21f\ue220\ue204\ue205\ue206\ue207");
        PLATES.put("frage_weekend", "\ue221\ue222\ue1c2\ue1c3\ue1c4\ue1c5\ue1c6\ue1c7\ue1c8\ue223\ue224\ue1cb\ue225\ue226\ue227\ue1cf\ue1d0\ue1d1\ue228\ue229\ue1d4\ue22a\ue22b\ue22c\ue1d8\ue22d\ue22e\ue22f\ue230\ue1dd\ue231\ue232\ue233\ue1e1\ue234\ue235\ue236\ue237\ue1e6\ue1e7\ue1e8\ue1e9\ue1ea\ue238\ue239\ue23a\ue23b\ue1ef\ue1f0\ue1f1\ue1f2\ue1f3\ue23c\ue23d\ue23e\ue23f\ue1f8\ue1f9\ue1fa\ue1fb\ue1fc\ue240\ue241\ue1ff\ue200\ue201\ue202\ue203\ue204\ue205\ue206\ue207");
        put(new Art("karte_regal", 88, 78, 44, -1, false, new Row(0, 78, 0xE242, 0x48, 45, 43)));
        put(new Art("karte_daily", 116, 88, 58, -1, false, new Row(0, 66, 0xE244, 0x108, 59, 57), new Row(66, 22, 0xE246, 0x44, 59, 57)));
        put(new Art("karte_weekend", 88, 131, 44, -1, false, new Row(0, 66, 0xE248, 0x10, 45, 43), new Row(66, 65, 0xE24A, 0x80, 45, 43)));
        put(new Art("btn_74_13_blue", 80, 16, 80, -1, false, new Row(0, 16, 0xE24C, 0x104, 79)));
        put(new Art("btn_74_13_red", 80, 16, 80, -1, false, new Row(0, 16, 0xE24D, 0x104, 79)));
        put(new Art("btn_74_13_off", 80, 16, 80, -1, false, new Row(0, 16, 0xE24E, 0x104, 79)));
        put(new Art("btn_102_14_green", 108, 17, 54, -1, false, new Row(0, 17, 0xE24F, 0x110, 55, 53)));
        put(new Art("btn_102_14_off", 108, 17, 54, -1, false, new Row(0, 17, 0xE251, 0x110, 55, 53)));
        put(new Art("btn_74_20_gold", 80, 23, 80, -1, false, new Row(0, 23, 0xE253, 0x40, 79)));
        put(new Art("btn_74_20_off", 80, 23, 80, -1, false, new Row(0, 23, 0xE254, 0x40, 79)));
        put(new Art("wuerfeln", 193, 23, 65, -1, false, new Row(0, 23, 0xE255, 0x4, 66, 66, 62)));
        put(new Art("wuerfeln_aus", 193, 23, 65, -1, false, new Row(0, 23, 0xE258, 0x4, 66, 66, 62)));
        put(new Art("box_voll_home", 88, 40, 44, -1, false, new Row(0, 40, 0xE25B, 0x10, 45, 45)));
        put(new Art("box_voll", 88, 26, 44, -1, false, new Row(0, 26, 0xE25D, 0x1, 45, 43)));
        put(new Art("blatt_l_dark", 29, 17, 29, -1, false, new Row(0, 17, 0xE25F, 0x40, 28)));
        put(new Art("blatt_r_dark", 29, 17, 29, -1, false, new Row(0, 17, 0xE260, 0x40, 28)));
        put(new Art("blatt_l_off", 29, 17, 29, -1, false, new Row(0, 17, 0xE261, 0x40, 28)));
        put(new Art("blatt_r_off", 29, 17, 29, -1, false, new Row(0, 17, 0xE262, 0x40, 28)));
        put(new Art("preis", 9, 10, 9, -1, false, new Row(0, 10, 0xE263, 0x108, 10)));
        put(new Art("strich", 258, 9, 65, -1, false, new Row(0, 9, 0xE264, 0x10, 66, 66, 66, 64)));
        put(new Art("leer", 56, 56, 56, -1, false, new Row(0, 56, 0xE268, 0x40, 53)));
        put(new Art("zeiger", 24, 24, 24, -1, false, new Row(0, 24, 0xE269, 0x84, 15)));
        FX.put("start", List.of(new Fx("a128", 75, 104, 19, 19), new Fx("b128", 263, 103, 21, 22), new Fx("b129", 39, 171, 23, 14), new Fx("a129", 120, 164, 19, 19), new Fx("b130", 227, 173, 18, 24), new Fx("b131", 291, 185, 26, 22)));
        FX.put("uhr", List.of(new Fx("a130", 22, 19, 19, 19)));
        FX.put("ankunft", List.of(new Fx("b132", 184, 254, 26, 10)));
        FX.put("neuwurf", List.of(new Fx("b133", 27, 104, 43, 43), new Fx("b134", 69, 104, 7, 43), new Fx("b135", 27, 146, 43, 6), new Fx("b136", 113, 104, 43, 43), new Fx("b137", 155, 104, 6, 43), new Fx("b138", 113, 146, 43, 6), new Fx("b139", 199, 104, 43, 43), new Fx("b140", 241, 104, 6, 43), new Fx("b141", 199, 146, 43, 6), new Fx("b142", 285, 104, 43, 43), new Fx("b143", 327, 104, 7, 43), new Fx("b144", 285, 146, 43, 6)));
        FX.put("glanz", List.of(new Fx("a131", 6, 3, 36, 42)));
        STAGES.put("home", List.of(new Stage("stg/k5", 160, 220, 12, 57, 336, 51, 1), new Stage("stg/k5", 160, 221, 12, 108, 336, 36, 3), new Stage("stg/k5", 160, 222, 12, 144, 336, 13, 7)));
        for (String s : IDS.split(" ")) {
            String[] p = s.split(":");
            ITEMS.put(p[0], new Item(ITEMS.size(), Integer.parseInt(p[1]), Integer.parseInt(p[2])));
        }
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

    /** Gibt es ein Bild für dieses Material (Bukkit-Name) oder Kuby-Werkzeug? */
    public static boolean has(String id) {
        return ITEMS.containsKey(id);
    }

    /** Zeichen des Item-Bilds in 25, 29, 48 oder 58 px. */
    static char itemCode(String id, int size) {
        return (char) (ITEMS.get(id).index() + switch (size) {
            case 25 -> 0xE26A;
            case 29 -> 0xE456;
            case 48 -> 0xE642;
            case 58 -> 0xE82E;
            default -> throw new IllegalArgumentException("Item-Bild gibt es nicht in " + size + " px");
        });
    }

    static int itemAdvance(String id, int size) {
        Item it = ITEMS.get(id);
        return (int) (.5 + it.pen() * (double) size / it.cell()) + 1;
    }

    public static List<Fx> fx(String scene) {
        return FX.getOrDefault(scene, List.of());
    }

    /** Bewegte Kulissen einer Platte. */
    static List<Stage> stages(String plate) {
        return STAGES.getOrDefault(plate, List.of());
    }
}
