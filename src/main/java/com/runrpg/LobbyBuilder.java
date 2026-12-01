package com.runrpg;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Rotatable;
import org.bukkit.block.data.type.CaveVinesPlant;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Random;

/** Construye el lobby: una isla flotante grande con plaza, tienda, portal de inicio, cabana e islas tematicas. */
public final class LobbyBuilder {
    private static final int TOP = 64; // altura de la superficie de la isla
    private static final double R = 31; // radio medio de la isla
    private static final Material[] FLOWERS = {Material.DANDELION, Material.POPPY, Material.AZURE_BLUET,
            Material.CORNFLOWER, Material.OXEYE_DAISY};
    private static final String[] ORES = {"COAL_ORE", "IRON_ORE", "COPPER_ORE", "GOLD_ORE", "REDSTONE_ORE",
            "LAPIS_ORE", "DIAMOND_ORE", "EMERALD_ORE"};

    private LobbyBuilder() {
    }

    public static void build(World w) {
        clear(w);
        Random rnd = new Random(2024);
        island(w, rnd);
        plaza(w);
        pond(w);
        paths(w);
        decorate(w, rnd);
        hut(w);
        centerpieces(w);
        lamps(w);
        trees(w);
        themedIslands(w, rnd);
        labels(w);
        w.setTime(1000);
    }

    /** Particulas suaves (como luciernagas) para los jugadores que estan en el lobby. */
    public static void startAmbience(RunRPG pl) {
        Bukkit.getScheduler().runTaskTimer(pl, () -> {
            for (Player p : pl.lobby().getWorld().getPlayers()) {
                try {
                    p.spawnParticle(Particle.END_ROD, p.getLocation(), 3, 10, 5, 10, 0.0);
                } catch (Exception ignored) {
                }
            }
        }, 40L, 10L);
    }

    // ---------- Utilidades ----------
    private static void set(World w, int x, int y, int z, Material m) {
        w.getBlockAt(x, y, z).setType(m, false);
    }

    private static double edge(int x, int z) {
        double a = Math.atan2(z, x);
        return R + 3.5 * Math.sin(3 * a) + 2.5 * Math.cos(5 * a + 1);
    }

    private static int topY(int x, int z) {
        double d = Math.sqrt(x * x + z * z);
        double hill = Math.min(1.0, Math.max(0.0, (d - 16) / 10.0)) * (1.5 * Math.sin(x * 0.25) + 1.5 * Math.cos(z * 0.22));
        return TOP + (int) Math.round(hill);
    }

    // ---------- Limpieza ----------
    private static void clear(World w) {
        for (TextDisplay t : w.getEntitiesByClass(TextDisplay.class)) t.remove();
        for (int x = -46; x <= 46; x++) {
            for (int z = -46; z <= 46; z++) {
                for (int y = 26; y <= 82; y++) {
                    Block b = w.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) b.setType(Material.AIR, false);
                }
            }
        }
        // Islotes de la version anterior del lobby
        int[][] old = {{40, 70, 12}, {-38, 76, 20}, {22, 66, -44}, {-30, 60, -38}, {6, 82, 46}};
        for (int[] s : old) {
            for (int dx = -9; dx <= 9; dx++) {
                for (int dz = -9; dz <= 9; dz++) {
                    for (int dy = -14; dy <= 16; dy++) {
                        Block b = w.getBlockAt(s[0] + dx, s[1] + dy, s[2] + dz);
                        if (b.getType() != Material.AIR) b.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    // ---------- Isla principal ----------
    private static Material underground(Random rnd, int y) {
        double r = rnd.nextDouble();
        if (r < 0.04) {
            int o = (int) (Math.pow(rnd.nextDouble(), 2) * ORES.length);
            return Material.valueOf(y < 52 ? "DEEPSLATE_" + ORES[o] : ORES[o]);
        }
        if (r < 0.12) return Material.ANDESITE;
        if (r < 0.20) return Material.TUFF;
        if (r < 0.22) return Material.AMETHYST_BLOCK;
        return y < 52 ? Material.DEEPSLATE : Material.STONE;
    }

    private static void island(World w, Random rnd) {
        for (int x = -38; x <= 38; x++) {
            for (int z = -38; z <= 38; z++) {
                double d = Math.sqrt(x * x + z * z);
                double e = edge(x, z);
                if (d > e) continue;
                int top = topY(x, z);
                int depth = 3 + (int) Math.round(Math.pow(1 - d / e, 0.8) * 20);
                for (int i = 0; i <= depth; i++) {
                    int y = top - i;
                    Material m;
                    if (i == 0) m = Material.GRASS_BLOCK;
                    else if (i <= 3) m = Material.DIRT;
                    else m = underground(rnd, y);
                    set(w, x, y, z, m);
                }
                // Decoracion de la parte de abajo: lianas con bayas y cristales colgando
                int below = top - depth - 1;
                double r = rnd.nextDouble();
                if (r < 0.07 && depth >= 4) vine(w, x, below, z, 2 + rnd.nextInt(9), rnd);
                else if (r < 0.085) cluster(w, x, below, z);
            }
        }
    }

    private static void vine(World w, int x, int y, int z, int len, Random rnd) {
        boolean berries = rnd.nextDouble() < 0.35;
        for (int j = 0; j < len; j++) {
            Material m = (j == len - 1) ? Material.CAVE_VINES : Material.CAVE_VINES_PLANT;
            BlockData data = m.createBlockData();
            if (berries && data instanceof CaveVinesPlant cv) cv.setBerries(rnd.nextBoolean());
            w.getBlockAt(x, y - j, z).setBlockData(data, false);
        }
    }

    private static void cluster(World w, int x, int y, int z) {
        Directional d = (Directional) Material.AMETHYST_CLUSTER.createBlockData();
        d.setFacing(BlockFace.DOWN);
        w.getBlockAt(x, y, z).setBlockData(d, false);
    }

    private static void plaza(World w) {
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 10) continue;
                Material m;
                if (d <= 1.8) m = Material.AMETHYST_BLOCK;
                else if (d >= 8.5) m = Material.SMOOTH_STONE;
                else m = (((x + z) & 1) == 0) ? Material.STONE_BRICKS : Material.POLISHED_ANDESITE;
                set(w, x, TOP, z, m);
            }
        }
    }

    private static void pond(World w) {
        int cx = -9, cz = -9;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.sqrt(dx * dx + dz * dz) > 2.2) continue;
                set(w, cx + dx, TOP, cz + dz, Material.WATER);
                set(w, cx + dx, TOP - 1, cz + dz, Material.WATER);
            }
        }
        set(w, cx, TOP + 1, cz, Material.LILY_PAD);
    }

    private static void paths(World w) {
        for (int i = 10; i <= 22; i++) {
            for (int k = -1; k <= 1; k++) {
                set(w, i, topY(i, k), k, Material.DIRT_PATH);
                set(w, -i, topY(-i, k), k, Material.DIRT_PATH);
                set(w, k, topY(k, i), i, Material.DIRT_PATH);
            }
        }
    }

    private static void decorate(World w, Random rnd) {
        for (int x = -38; x <= 38; x++) {
            for (int z = -38; z <= 38; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 11.5 || d > edge(x, z) - 1) continue;
                int top = topY(x, z);
                if (w.getBlockAt(x, top, z).getType() != Material.GRASS_BLOCK) continue;
                double r = rnd.nextDouble();
                if (r < 0.22) set(w, x, top + 1, z, Material.SHORT_GRASS);
                else if (r < 0.29) set(w, x, top + 1, z, FLOWERS[rnd.nextInt(FLOWERS.length)]);
            }
        }
    }

    // ---------- Cabana ----------
    private static void hut(World w) {
        int cx = -14, cz = 9;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                for (int y = topY(x, z) + 1; y < TOP; y++) set(w, x, y, z, Material.COBBLESTONE);
                set(w, x, TOP, z, Material.GRASS_BLOCK);
                for (int y = TOP + 1; y <= TOP + 10; y++) set(w, x, y, z, Material.AIR);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                set(w, cx + dx, TOP, cz + dz, Material.SPRUCE_PLANKS);
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (!wall) continue;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                boolean window = (Math.abs(dx) == 3 && Math.abs(dz) == 1) || (Math.abs(dz) == 3 && Math.abs(dx) == 1);
                for (int h = 1; h <= 4; h++) {
                    Material m = corner ? Material.SPRUCE_LOG
                            : (window && h == 2 ? Material.GLASS_PANE : Material.SPRUCE_PLANKS);
                    set(w, cx + dx, TOP + h, cz + dz, m);
                }
            }
        }
        // Puerta (abierta) hacia la plaza
        set(w, cx + 3, TOP + 1, cz, Material.AIR);
        set(w, cx + 3, TOP + 2, cz, Material.AIR);
        // Techo en piramide
        for (int layer = 0; layer <= 4; layer++) {
            int half = 4 - layer;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    set(w, cx + dx, TOP + 5 + layer, cz + dz, Material.DARK_OAK_PLANKS);
                }
            }
        }
        // Interior
        set(w, cx - 2, TOP + 1, cz - 2, Material.SMITHING_TABLE);
        set(w, cx - 2, TOP + 2, cz - 2, Material.LANTERN);
        set(w, cx - 2, TOP + 1, cz - 1, Material.BLAST_FURNACE);
        set(w, cx - 2, TOP + 1, cz, Material.ANVIL);
        set(w, cx - 2, TOP + 1, cz + 2, Material.CRAFTING_TABLE);
        set(w, cx + 2, TOP + 1, cz - 2, Material.BARREL);
        set(w, cx + 2, TOP + 1, cz + 2, Material.BOOKSHELF);
    }

    // ---------- Centro: tienda y portal ----------
    private static void centerpieces(World w) {
        set(w, 0, TOP + 1, 0, Material.ENCHANTING_TABLE);
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                set(w, sx, TOP + 1, sz, Material.BOOKSHELF);
                set(w, sx, TOP + 2, sz, Material.BOOKSHELF);
            }
        }
        // Portal de inicio: cartel sobre obsidiana llorona, con un arco detras
        for (int x = -1; x <= 1; x++) {
            for (int z = -7; z <= -5; z++) set(w, x, TOP, z, Material.CRYING_OBSIDIAN);
        }
        sign(w, 0, TOP + 1, -6);
        for (int h = 1; h <= 5; h++) {
            set(w, -3, TOP + h, -9, Material.DEEPSLATE_BRICKS);
            set(w, 3, TOP + h, -9, Material.DEEPSLATE_BRICKS);
        }
        for (int x = -3; x <= 3; x++) set(w, x, TOP + 6, -9, Material.DEEPSLATE_BRICKS);
        set(w, -3, TOP + 7, -9, Material.SEA_LANTERN);
        set(w, 3, TOP + 7, -9, Material.SEA_LANTERN);
        Lantern hang = (Lantern) Material.LANTERN.createBlockData();
        hang.setHanging(true);
        w.getBlockAt(-1, TOP + 5, -9).setBlockData(hang, false);
        w.getBlockAt(1, TOP + 5, -9).setBlockData(hang, false);
    }

    /** Cartel de inicio: al darle clic derecho empieza la run. */
    private static void sign(World w, int x, int y, int z) {
        Block b = w.getBlockAt(x, y, z);
        Rotatable r = (Rotatable) Material.OAK_SIGN.createBlockData();
        r.setRotation(BlockFace.SOUTH);
        b.setBlockData(r, false);
        if (b.getState() instanceof Sign s) {
            SignSide side = s.getSide(Side.FRONT);
            side.line(1, Component.text("INICIAR RUN", NamedTextColor.DARK_RED, TextDecoration.BOLD));
            side.line(2, Component.text("Clic derecho", NamedTextColor.DARK_GRAY));
            s.setWaxed(true);
            s.update(true, false);
        }
    }

    private static void lamps(World w) {
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(20 + 60 * i);
            int x = (int) Math.round(11 * Math.cos(a));
            int z = (int) Math.round(11 * Math.sin(a));
            set(w, x, TOP + 1, z, Material.DARK_OAK_FENCE);
            set(w, x, TOP + 2, z, Material.DARK_OAK_FENCE);
            set(w, x, TOP + 3, z, Material.LANTERN);
        }
    }

    private static void trees(World w) {
        TreeType[] types = {TreeType.TREE, TreeType.BIRCH, TreeType.CHERRY};
        int n = 0;
        for (int ring = 0; ring < 2; ring++) {
            int count = ring == 0 ? 8 : 12;
            int radius = ring == 0 ? 17 : 25;
            double start = ring == 0 ? 15 : 10;
            double step = 360.0 / count;
            for (int i = 0; i < count; i++) {
                double a = Math.toRadians(start + step * i);
                int x = (int) Math.round(radius * Math.cos(a));
                int z = (int) Math.round(radius * Math.sin(a));
                if (Math.sqrt(x * x + z * z) > edge(x, z) - 3) continue;
                if (x >= -19 && x <= -9 && z >= 4 && z <= 14) continue; // cabana
                int top = topY(x, z);
                if (w.getBlockAt(x, top, z).getType() != Material.GRASS_BLOCK) continue;
                w.generateTree(new Location(w, x, top + 1, z), types[n++ % 3]);
            }
        }
    }

    // ---------- Islas tematicas (futuro) ----------
    private static Material rock(Random rnd) {
        double r = rnd.nextDouble();
        if (r < 0.1) return Material.ANDESITE;
        if (r < 0.2) return Material.TUFF;
        if (r < 0.23) return Material.AMETHYST_BLOCK;
        return Material.STONE;
    }

    private static void isle(World w, Random rnd, int cx, int cy, int cz, int r, Material top) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r) continue;
                int depth = 1 + (int) Math.round(Math.pow(1 - d / r, 0.8) * r * 1.4);
                for (int i = 0; i <= depth; i++) {
                    Material m = i == 0 ? top : (i == 1 ? Material.DIRT : rock(rnd));
                    set(w, cx + dx, cy - i, cz + dz, m);
                }
                if (depth >= 3 && rnd.nextDouble() < 0.10) {
                    vine(w, cx + dx, cy - depth - 1, cz + dz, 2 + rnd.nextInt(6), rnd);
                }
            }
        }
    }

    private static void themedIslands(World w, Random rnd) {
        bossIsland(w, rnd, 54, 78, -8);
        gamesIsland(w, rnd, -54, 74, 6);
        questsIsland(w, rnd, 6, 82, 56);
        minesIsland(w, rnd, -28, 70, -52);
        forgeIsland(w, rnd, 34, 72, -50);
        int[][] tiny = {{42, 92, 30, 4}, {-40, 90, -30, 4}, {-46, 86, 40, 3}};
        for (int[] s : tiny) {
            isle(w, rnd, s[0], s[1], s[2], s[3], Material.GRASS_BLOCK);
            if (s[3] >= 4) w.generateTree(new Location(w, s[0], s[1] + 1, s[2]), TreeType.TREE);
        }
    }

    private static void bossIsland(World w, Random rnd, int cx, int cy, int cz) {
        isle(w, rnd, cx, cy, cz, 9, Material.POLISHED_BLACKSTONE_BRICKS);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) set(w, cx + dx, cy, cz + dz, Material.CRYING_OBSIDIAN);
        }
        set(w, cx, cy + 1, cz, Material.WITHER_SKELETON_SKULL);
        for (int sx = -5; sx <= 5; sx += 10) {
            for (int sz = -5; sz <= 5; sz += 10) {
                for (int h = 1; h <= 4; h++) set(w, cx + sx, cy + h, cz + sz, Material.POLISHED_BLACKSTONE);
                set(w, cx + sx, cy + 5, cz + sz, Material.SOUL_LANTERN);
            }
        }
    }

    private static void gamesIsland(World w, Random rnd, int cx, int cy, int cz) {
        isle(w, rnd, cx, cy, cz, 9, Material.LIME_CONCRETE);
        Material[] wool = {Material.RED_WOOL, Material.YELLOW_WOOL, Material.LIME_WOOL,
                Material.LIGHT_BLUE_WOOL, Material.PURPLE_WOOL, Material.ORANGE_WOOL};
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (Math.sqrt(dx * dx + dz * dz) > 6) continue;
                set(w, cx + dx, cy, cz + dz, wool[Math.floorMod(dx + dz, wool.length)]);
            }
        }
        for (int sx = -7; sx <= 7; sx += 14) {
            for (int h = 1; h <= 5; h++) set(w, cx + sx, cy + h, cz, Material.OAK_FENCE);
            set(w, cx + sx, cy + 6, cz, Material.RED_WOOL);
            set(w, cx + sx, cy + 7, cz, Material.YELLOW_WOOL);
        }
        set(w, cx, cy + 1, cz, Material.NOTE_BLOCK);
    }

    private static void questsIsland(World w, Random rnd, int cx, int cy, int cz) {
        isle(w, rnd, cx, cy, cz, 8, Material.GRASS_BLOCK);
        for (int sx = -3; sx <= 3; sx += 6) {
            for (int sz = -3; sz <= 3; sz += 6) {
                for (int h = 1; h <= 4; h++) set(w, cx + sx, cy + h, cz + sz, Material.OAK_FENCE);
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) set(w, cx + dx, cy + 5, cz + dz, Material.OAK_PLANKS);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) set(w, cx + dx, cy + 6, cz + dz, Material.OAK_PLANKS);
        }
        set(w, cx, cy + 1, cz, Material.LECTERN);
        set(w, cx - 2, cy + 1, cz, Material.BOOKSHELF);
        set(w, cx + 2, cy + 1, cz, Material.BOOKSHELF);
    }

    private static void minesIsland(World w, Random rnd, int cx, int cy, int cz) {
        isle(w, rnd, cx, cy, cz, 8, Material.STONE);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                if (Math.sqrt(dx * dx + dz * dz) > 7) continue;
                if (rnd.nextDouble() < 0.35) {
                    int o = (int) (Math.pow(rnd.nextDouble(), 1.5) * ORES.length);
                    set(w, cx + dx, cy, cz + dz, Material.valueOf(ORES[o]));
                }
            }
        }
        for (int i = 0; i < 7; i++) {
            int dx = rnd.nextInt(11) - 5, dz = rnd.nextInt(11) - 5;
            set(w, cx + dx, cy + 1, cz + dz, Material.AMETHYST_CLUSTER);
        }
        for (int i = -3; i <= 3; i++) set(w, cx + i, cy + 1, cz + 6, Material.RAIL);
        set(w, cx - 4, cy + 1, cz + 5, Material.LANTERN);
        set(w, cx + 4, cy + 1, cz + 5, Material.LANTERN);
    }

    private static void forgeIsland(World w, Random rnd, int cx, int cy, int cz) {
        isle(w, rnd, cx, cy, cz, 8, Material.COBBLESTONE);
        Material[] row = {Material.ANVIL, Material.SMITHING_TABLE, Material.BLAST_FURNACE,
                Material.GRINDSTONE, Material.CAULDRON};
        for (int i = 0; i < row.length; i++) set(w, cx - 4 + i * 2, cy + 1, cz, row[i]);
        for (int sx = -6; sx <= 6; sx += 12) {
            set(w, cx + sx, cy + 1, cz - 3, Material.OAK_FENCE);
            set(w, cx + sx, cy + 2, cz - 3, Material.OAK_FENCE);
            set(w, cx + sx, cy + 3, cz - 3, Material.LANTERN);
        }
    }

    // ---------- Carteles flotantes ----------
    private static void labels(World w) {
        label(w, 0.5, TOP + 2.8, 0.5, "TIENDA DE MEJORAS", "Clic derecho en la mesa", NamedTextColor.GOLD);
        label(w, 0.5, TOP + 2.8, -5.5, "INICIAR RUN", "Clic derecho en el cartel", NamedTextColor.RED);
        label(w, -13.5, TOP + 11.5, 9.5, "HERRERO", "Proximamente", NamedTextColor.GRAY);
        label(w, 54.5, 78 + 7.5, -7.5, "ARENA DE JEFES", "Proximamente", NamedTextColor.DARK_RED);
        label(w, -53.5, 74 + 9.5, 6.5, "MINIJUEGOS", "Proximamente", NamedTextColor.GREEN);
        label(w, 6.5, 82 + 8.5, 56.5, "TABLON DE MISIONES", "Proximamente", NamedTextColor.YELLOW);
        label(w, -27.5, 70 + 4.5, -51.5, "MINAS", "Proximamente", NamedTextColor.AQUA);
        label(w, 34.5, 72 + 5.5, -49.5, "FORJA", "Proximamente", NamedTextColor.GOLD);
    }

    private static void label(World w, double x, double y, double z, String title, String sub, NamedTextColor color) {
        Component text = Component.text(title, color, TextDecoration.BOLD)
                .append(Component.newline())
                .append(Component.text(sub, NamedTextColor.GRAY));
        w.spawn(new Location(w, x, y, z), TextDisplay.class, td -> {
            td.text(text);
            td.setBillboard(Display.Billboard.CENTER);
            td.setPersistent(true);
        });
    }
}
