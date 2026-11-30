package com.runrpg;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import java.util.Random;

/** Construye el lobby: una isla flotante grande con plaza, tienda, portal de inicio e islotes. */
public final class LobbyBuilder {
    private static final int TOP = 64; // altura de la superficie de la isla
    private static final Material[] FLOWERS = {Material.DANDELION, Material.POPPY, Material.AZURE_BLUET,
            Material.CORNFLOWER, Material.OXEYE_DAISY};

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
        centerpieces(w);
        lamps(w);
        trees(w);
        islets(w, rnd);
        labels(w);
        w.setTime(1000);
    }

    // ---------- Utilidades ----------
    private static void set(World w, int x, int y, int z, Material m) {
        w.getBlockAt(x, y, z).setType(m, false);
    }

    /** Radio de la isla segun el angulo (borde irregular). */
    private static double edge(int x, int z) {
        double a = Math.atan2(z, x);
        return 25 + 3 * Math.sin(3 * a) + 2 * Math.cos(5 * a + 1);
    }

    /** Altura de la superficie: plana en el centro y con colinas suaves hacia afuera. */
    private static int topY(int x, int z) {
        double d = Math.sqrt(x * x + z * z);
        double hill = Math.min(1.0, Math.max(0.0, (d - 14) / 8.0)) * (1.5 * Math.sin(x * 0.25) + 1.5 * Math.cos(z * 0.22));
        return TOP + (int) Math.round(hill);
    }

    // ---------- Pasos ----------
    private static void clear(World w) {
        for (TextDisplay t : w.getEntitiesByClass(TextDisplay.class)) t.remove();
        for (int x = -34; x <= 34; x++) {
            for (int z = -34; z <= 34; z++) {
                for (int y = 36; y <= 90; y++) {
                    Block b = w.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) b.setType(Material.AIR, false);
                }
            }
        }
    }

    private static void island(World w, Random rnd) {
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                double d = Math.sqrt(x * x + z * z);
                double e = edge(x, z);
                if (d > e) continue;
                int top = topY(x, z);
                int depth = 3 + (int) Math.round(Math.pow(1 - d / e, 0.8) * 20);
                for (int i = 0; i <= depth; i++) {
                    int y = top - i;
                    Material m;
                    if (i == 0) {
                        m = Material.GRASS_BLOCK;
                    } else if (i <= 3) {
                        m = Material.DIRT;
                    } else {
                        double r = rnd.nextDouble();
                        if (r < 0.08) m = Material.ANDESITE;
                        else if (r < 0.16) m = Material.TUFF;
                        else if (r < 0.18) m = Material.AMETHYST_BLOCK;
                        else m = y < 52 ? Material.DEEPSLATE : Material.STONE;
                    }
                    set(w, x, y, z, m);
                }
            }
        }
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
        for (int i = 10; i <= 18; i++) {
            for (int k = -1; k <= 1; k++) {
                set(w, i, topY(i, k), k, Material.DIRT_PATH);
                set(w, -i, topY(-i, k), k, Material.DIRT_PATH);
                set(w, k, topY(k, i), i, Material.DIRT_PATH);
            }
        }
    }

    private static void decorate(World w, Random rnd) {
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 11.5 || d > edge(x, z) - 1) continue;
                int top = topY(x, z);
                if (w.getBlockAt(x, top, z).getType() != Material.GRASS_BLOCK) continue;
                double r = rnd.nextDouble();
                if (r < 0.20) set(w, x, top + 1, z, Material.SHORT_GRASS);
                else if (r < 0.26) set(w, x, top + 1, z, FLOWERS[rnd.nextInt(FLOWERS.length)]);
            }
        }
    }

    private static void centerpieces(World w) {
        // Tienda: mesa de encantamientos rodeada de estanterias
        set(w, 0, TOP + 1, 0, Material.ENCHANTING_TABLE);
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                set(w, sx, TOP + 1, sz, Material.BOOKSHELF);
                set(w, sx, TOP + 2, sz, Material.BOOKSHELF);
            }
        }
        // Portal de inicio: piedra iman sobre obsidiana llorona y un arco
        for (int x = -1; x <= 1; x++) {
            for (int z = -7; z <= -5; z++) set(w, x, TOP, z, Material.CRYING_OBSIDIAN);
        }
        set(w, 0, TOP + 1, -6, Material.LODESTONE);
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
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(15 + 45 * i);
            int x = (int) Math.round(17 * Math.cos(a));
            int z = (int) Math.round(17 * Math.sin(a));
            int top = topY(x, z);
            if (w.getBlockAt(x, top, z).getType() != Material.GRASS_BLOCK) continue;
            w.generateTree(new Location(w, x, top + 1, z), types[i % 3]);
        }
    }

    private static void islets(World w, Random rnd) {
        int[][] spec = {{40, 70, 12, 6}, {-38, 76, 20, 5}, {22, 66, -44, 7}, {-30, 60, -38, 5}, {6, 82, 46, 4}};
        for (int[] s : spec) {
            int cx = s[0], cy = s[1], cz = s[2], r = s[3];
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r) continue;
                    int depth = 1 + (int) Math.round(Math.pow(1 - d / r, 0.8) * r * 1.3);
                    for (int i = 0; i <= depth; i++) {
                        Material m = i == 0 ? Material.GRASS_BLOCK : (i == 1 ? Material.DIRT
                                : (rnd.nextDouble() < 0.15 ? Material.ANDESITE : Material.STONE));
                        set(w, cx + dx, cy - i, cz + dz, m);
                    }
                }
            }
            if (r >= 5) w.generateTree(new Location(w, cx, cy + 1, cz), TreeType.TREE);
        }
    }

    private static void labels(World w) {
        label(w, 0.5, TOP + 2.8, 0.5, "TIENDA DE MEJORAS", "Clic derecho en la mesa", NamedTextColor.GOLD);
        label(w, 0.5, TOP + 2.8, -5.5, "INICIAR RUN", "Clic derecho en la piedra iman", NamedTextColor.RED);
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
