package com.runrpg;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * XP que vale cada objeto de Minecraft al volver al lobby.
 * La primera vez genera plugins/RunRPG/values.yml con TODOS los objetos que se consiguen en survival;
 * despues puedes editar ese archivo a tu gusto.
 */
public final class LootValues {

    // Formato: valor seguido de los nombres de objetos que lo tienen
    private static final String TABLE = """
            0.02 STICK SHORT_GRASS
            0.05 DIRT COARSE_DIRT ROOTED_DIRT GRASS_BLOCK PODZOL MYCELIUM COBBLESTONE STONE DEEPSLATE COBBLED_DEEPSLATE GRANITE DIORITE ANDESITE TUFF CALCITE DRIPSTONE_BLOCK POINTED_DRIPSTONE GRAVEL SAND RED_SAND SANDSTONE RED_SANDSTONE NETHERRACK BASALT SMOOTH_BASALT BLACKSTONE SOUL_SAND SOUL_SOIL END_STONE MUD PACKED_MUD SNOW_BLOCK SNOWBALL FERN TALL_GRASS LARGE_FERN DEAD_BUSH SEAGRASS BAMBOO LADDER SCAFFOLDING GLASS_PANE WHEAT_SEEDS BEETROOT_SEEDS MELON_SEEDS PUMPKIN_SEEDS
            0.1 ROTTEN_FLESH BONE_MEAL GLASS GLASS_BOTTLE SUGAR SUGAR_CANE CACTUS KELP LEVER TORCH EGG POISONOUS_POTATO MELON_SLICE VINE MUSHROOM_STEM RED_MUSHROOM_BLOCK BROWN_MUSHROOM_BLOCK CRIMSON_NYLIUM WARPED_NYLIUM CLAY_BALL HANGING_ROOTS MOSS_CARPET NETHER_SPROUTS
            0.2 FLINT FEATHER POTATO CARROT BEETROOT WHEAT SWEET_BERRIES DRIED_KELP COCOA_BEANS DANDELION POPPY BLUE_ORCHID ALLIUM AZURE_BLUET RED_TULIP ORANGE_TULIP WHITE_TULIP PINK_TULIP OXEYE_DAISY CORNFLOWER LILY_OF_THE_VALLEY SUNFLOWER LILAC ROSE_BUSH PEONY PINK_PETALS LILY_PAD PAPER CRAFTING_TABLE ICE MOSS_BLOCK NETHER_BRICK WEEPING_VINES TWISTING_VINES COOKIE SOUL_TORCH SMALL_DRIPLEAF
            0.3 STRING BONE ARROW RABBIT_HIDE BEEF PORKCHOP MUTTON CHICKEN RABBIT COD SALMON RAIL CLAY RED_MUSHROOM BROWN_MUSHROOM CHEST BARREL PUMPKIN NETHER_WART_BLOCK WARPED_WART_BLOCK
            0.4 INK_SAC FURNACE FLOWER_POT BAKED_POTATO GLOW_BERRIES CARVED_PUMPKIN IRON_NUGGET
            0.5 LEATHER SPIDER_EYE BREAD COOKED_COD COOKED_SALMON COOKED_CHICKEN COOKED_RABBIT PACKED_ICE ITEM_FRAME PAINTING CRIMSON_FUNGUS WARPED_FUNGUS GLOW_LICHEN AZALEA BIG_DRIPLEAF SEA_PICKLE JACK_O_LANTERN CHARCOAL RED_NETHER_BRICKS PURPUR_BLOCK SCULK_VEIN
            0.6 COOKED_MUTTON IRON_BARS
            0.7 COOKED_BEEF COOKED_PORKCHOP GOLD_NUGGET
            0.8 APPLE NETHER_WART BOOK FLOWERING_AZALEA CAMPFIRE
            0.9 MELON
            1 COAL RAW_COPPER REDSTONE GUNPOWDER WIND_CHARGE FIREWORK_ROCKET FIREWORK_STAR HONEYCOMB TRIPWIRE_HOOK TROPICAL_FISH CHORUS_FRUIT DROPPER NOTE_BLOCK MUSHROOM_STEW BEETROOT_SOUP SPECTRAL_ARROW PRISMARINE_SHARD GLOWSTONE_DUST BOW LOOM CARTOGRAPHY_TABLE FLETCHING_TABLE ARMOR_STAND CHAIN SCULK MAGMA_BLOCK DISPENSER SOUL_CAMPFIRE RESIN_CLUMP RESIN_BRICK TRAPPED_CHEST FISHING_ROD WRITTEN_BOOK POPPED_CHORUS_FRUIT
            1.5 COPPER_INGOT FERMENTED_SPIDER_EYE GLOW_INK_SAC COBWEB LEAD PUMPKIN_PIE REPEATER PISTON FIRE_CHARGE COAL_ORE DEEPSLATE_COAL_ORE GLOW_ITEM_FRAME LAPIS_LAZULI WRITABLE_BOOK
            2 PUFFERFISH SLIME_BALL RABBIT_STEW SUSPICIOUS_STEW MINECART COPPER_ORE DEEPSLATE_COPPER_ORE HONEY_BOTTLE SMOKER BRUSH PRISMARINE_CRYSTALS TORCHFLOWER_SEEDS PITCHER_POD
            3 RAW_IRON QUARTZ POTION CAKE MAGMA_CREAM TNT GRINDSTONE STONECUTTER SMITHING_TABLE OBSIDIAN SHIELD FLINT_AND_STEEL SHEARS CROSSBOW BEEHIVE LIGHTNING_ROD TORCHFLOWER PITCHER_PLANT BOOKSHELF DECORATED_POT TINTED_GLASS CHEST_MINECART FURNACE_MINECART MAP FILLED_MAP GLISTERING_MELON_SLICE SHROOMLIGHT SPORE_BLOSSOM CARROT_ON_A_STICK WARPED_FUNGUS_ON_A_STICK BLUE_ICE
            3.5 IRON_ORE DEEPSLATE_IRON_ORE NETHER_QUARTZ_ORE STICKY_PISTON
            4 IRON_INGOT AMETHYST_SHARD GOLDEN_CARROT GLOWSTONE COMPARATOR DAYLIGHT_DETECTOR POWERED_RAIL LANTERN NETHER_GOLD_ORE BLAZE_POWDER SOUL_LANTERN SMALL_AMETHYST_BUD MEDIUM_AMETHYST_BUD TARGET
            5 RAW_GOLD PHANTOM_MEMBRANE REDSTONE_ORE DEEPSLATE_REDSTONE_ORE LARGE_AMETHYST_BUD HEAVY_WEIGHTED_PRESSURE_PLATE SPYGLASS END_ROD SCUTE TURTLE_SCUTE ARMADILLO_SCUTE TNT_MINECART
            5.5 GOLD_ORE DEEPSLATE_GOLD_ORE
            6 GOLD_INGOT IRON_DOOR BREWING_STAND TURTLE_EGG
            8 SPONGE WET_SPONGE ENDER_PEARL BLAZE_ROD RABBIT_FOOT SEA_LANTERN LIGHT_WEIGHTED_PRESSURE_PLATE CRYING_OBSIDIAN OMINOUS_BOTTLE
            9 LAPIS_ORE DEEPSLATE_LAPIS_ORE COAL_BLOCK REDSTONE_BLOCK RAW_COPPER_BLOCK RESIN_BLOCK
            10 NAME_TAG TRIAL_KEY EXPERIENCE_BOTTLE BEE_NEST TADPOLE_BUCKET HOPPER
            12 SADDLE QUARTZ_BLOCK QUARTZ_BRICKS QUARTZ_PILLAR CHISELED_QUARTZ_BLOCK SMOOTH_QUARTZ COMPASS IRON_TRAPDOOR
            13 COPPER_BLOCK LAPIS_BLOCK
            14 ENDER_EYE AMETHYST_BLOCK
            15 GOLDEN_APPLE GHAST_TEAR SCULK_CATALYST
            16 AMETHYST_CLUSTER
            17 CLOCK
            18 SLIME_BLOCK
            19 CAULDRON
            20 OMINOUS_TRIAL_KEY SNIFFER_EGG WOLF_ARMOR
            25 ECHO_SHARD NAUTILUS_SHELL ENDER_CHEST END_CRYSTAL ENCHANTED_BOOK GOAT_HORN DRAGON_BREATH
            27 RAW_IRON_BLOCK
            30 CREAKING_HEART JUKEBOX
            36 IRON_BLOCK
            40 DIAMOND DIAMOND_ORE DEEPSLATE_DIAMOND_ORE SHULKER_SHELL ZOMBIE_HEAD CREEPER_HEAD SKELETON_SKULL PIGLIN_HEAD
            30 EMERALD EMERALD_ORE DEEPSLATE_EMERALD_ORE
            45 RAW_GOLD_BLOCK RESPAWN_ANCHOR
            54 GOLD_BLOCK
            60 NETHERITE_SCRAP HEAVY_CORE NETHERITE_UPGRADE_SMITHING_TEMPLATE
            75 ENCHANTING_TABLE
            80 HEART_OF_THE_SEA TRIDENT
            85 ANVIL
            100 ANCIENT_DEBRIS TOTEM_OF_UNDYING
            120 ELYTRA WITHER_SKELETON_SKULL
            150 ENCHANTED_GOLDEN_APPLE MACE DRAGON_HEAD RECOVERY_COMPASS
            175 LODESTONE
            250 NETHERITE_INGOT
            270 EMERALD_BLOCK
            280 CONDUIT
            300 NETHER_STAR
            320 BEACON
            360 DIAMOND_BLOCK
            500 DRAGON_EGG
            2250 NETHERITE_BLOCK
            55 CHIPPED_ANVIL
            30 DAMAGED_ANVIL
            2 LEATHER_HORSE_ARMOR
            6 IRON_HORSE_ARMOR
            10 GOLDEN_HORSE_ARMOR
            30 DIAMOND_HORSE_ARMOR
            28 TURTLE_HELMET
            4 SPLASH_POTION
            5 LINGERING_POTION
            2 TIPPED_ARROW
            20 BELL
            7 BLAST_FURNACE
            """;

    private static final Map<String, Double> EXPLICIT = parse(TABLE);

    private static final Set<String> NO = new HashSet<>(Arrays.asList(
            "BEDROCK", "BARRIER", "LIGHT", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
            "COMMAND_BLOCK_MINECART", "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW", "DEBUG_STICK",
            "KNOWLEDGE_BOOK", "SPAWNER", "TRIAL_SPAWNER", "VAULT", "REINFORCED_DEEPSLATE", "END_PORTAL_FRAME",
            "PETRIFIED_OAK_SLAB", "BUDDING_AMETHYST", "CHORUS_PLANT", "FARMLAND", "FROGSPAWN", "PLAYER_HEAD",
            "SUSPICIOUS_SAND", "SUSPICIOUS_GRAVEL", "TEST_BLOCK", "TEST_INSTANCE_BLOCK"));

    private static final String[] TIERS = {"WOODEN", "STONE", "LEATHER", "CHAINMAIL", "IRON", "GOLDEN", "DIAMOND", "NETHERITE"};
    private static final double[] UNIT = {0.1, 0.1, 0.5, 3, 4, 6, 40, 40};
    private static final String[] PIECES = {"PICKAXE", "AXE", "SHOVEL", "HOE", "SWORD", "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
    private static final int[] COUNT = {3, 3, 1, 2, 2, 5, 8, 7, 4};

    private final Map<Material, Double> values = new EnumMap<>(Material.class);

    public LootValues(RunRPG pl) {
        File f = new File(pl.getDataFolder(), "values.yml");
        if (!f.exists()) generate(f, pl);
        YamlConfiguration c = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection s = c.getConfigurationSection("values");
        if (s != null) {
            for (String k : s.getKeys(false)) {
                Material m = Material.matchMaterial(k);
                if (m != null) values.put(m, s.getDouble(k));
            }
        }
    }

    /** XP de un objeto. Si no esta en values.yml (por ejemplo objetos de una version nueva) usa el valor por defecto. */
    public double value(Material m) {
        Double v = values.get(m);
        return v != null ? v : defaultValue(m);
    }

    // ---------- Generacion ----------
    private static void generate(File f, RunRPG pl) {
        Map<String, Double> all = new TreeMap<>();
        for (Material m : Material.values()) {
            if (m.isLegacy() || !m.isItem() || m.isAir()) continue;
            if (unobtainable(m.name())) continue;
            all.put(m.name(), defaultValue(m));
        }
        YamlConfiguration c = new YamlConfiguration();
        for (Map.Entry<String, Double> e : all.entrySet()) c.set("values." + e.getKey(), e.getValue());
        try {
            c.save(f);
        } catch (IOException ex) {
            pl.getLogger().warning("No se pudo crear values.yml: " + ex.getMessage());
        }
    }

    private static Map<String, Double> parse(String table) {
        Map<String, Double> map = new HashMap<>();
        for (String line : table.split("\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            String[] p = t.split("\\s+");
            double v;
            try {
                v = Double.parseDouble(p[0]);
            } catch (NumberFormatException e) {
                continue;
            }
            for (int i = 1; i < p.length; i++) map.put(p[i], v);
        }
        return map;
    }

    private static boolean unobtainable(String n) {
        return NO.contains(n) || n.startsWith("INFESTED_") || n.endsWith("_SPAWN_EGG") || n.startsWith("LEGACY_");
    }

    static double defaultValue(Material m) {
        String n = m.name();
        if (unobtainable(n)) return 0;
        Double e = EXPLICIT.get(n);
        return e != null ? e : rule(n);
    }

    /** Herramientas y armaduras: ~70% del coste de sus materiales, asi crafteas no sale rentable. */
    private static double gear(String n) {
        for (int i = 0; i < TIERS.length; i++) {
            for (int j = 0; j < PIECES.length; j++) {
                if (n.equals(TIERS[i] + "_" + PIECES[j])) {
                    double v = COUNT[j] * UNIT[i];
                    if (i == 7) v += 250; // netherite: pieza de diamante + lingote
                    return Math.max(0.1, Math.round(v * 0.7 * 10) / 10.0);
                }
            }
        }
        return -1;
    }

    /** Reglas por nombre para todo lo que no esta en la tabla. */
    private static double rule(String n) {
        double g = gear(n);
        if (g >= 0) return g;
        if (n.startsWith("MUSIC_DISC_")) return 20;
        if (n.endsWith("_ARMOR_TRIM_SMITHING_TEMPLATE")) return 25;
        if (n.endsWith("_POTTERY_SHERD")) return 8;
        if (n.endsWith("_BANNER_PATTERN")) return 10;
        if (n.endsWith("_SHULKER_BOX")) return 45;
        if (n.endsWith("_BUNDLE")) return 2;
        if (n.endsWith("_BUCKET")) return 9;
        if (n.endsWith("_BANNER")) return 1;
        if (n.endsWith("_BED")) return 2;
        if (n.endsWith("_CANDLE")) return 0.5;
        if (n.endsWith("_DYE")) return 0.3;
        if (n.endsWith("_GLAZED_TERRACOTTA")) return 0.3;
        if (n.endsWith("_TERRACOTTA") || n.endsWith("_CONCRETE") || n.endsWith("_CONCRETE_POWDER") || n.endsWith("_WOOL")) return 0.15;
        if (n.endsWith("_CARPET") || n.endsWith("_STAINED_GLASS_PANE")) return 0.1;
        if (n.endsWith("_STAINED_GLASS")) return 0.2;
        if (n.contains("CORAL")) return 0.5;
        if (n.contains("COPPER")) return 3;
        if (n.endsWith("_LOG") || n.endsWith("_WOOD") || n.endsWith("_STEM") || n.endsWith("_HYPHAE")) return 0.2;
        if (n.endsWith("_PLANKS") || n.endsWith("_SLAB") || n.endsWith("_LEAVES")) return 0.05;
        if (n.endsWith("_CHEST_BOAT")) return 0.5;
        if (n.endsWith("_BOAT")) return 0.3;
        if (n.endsWith("_SAPLING") || n.endsWith("_PROPAGULE")) return 0.3;
        if (n.endsWith("_SEEDS")) return 0.05;
        if (n.endsWith("_HEAD") || n.endsWith("_SKULL")) return 40;
        if (n.endsWith("_ORE")) return 3;
        return 0.1; // stairs, walls, puertas, ladrillos, bloques de construccion, etc.
    }
}
