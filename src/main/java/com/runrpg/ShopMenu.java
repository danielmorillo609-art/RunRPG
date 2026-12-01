package com.runrpg;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Tienda de mejoras permanentes (inventario de 54 slots con secciones). */
public class ShopMenu implements InventoryHolder {

    private record Def(String id, String name, Material icon, int slot, NamedTextColor color, String[] desc,
                       int base, int step, int max, IntFunction<String> effect) {
    }

    private record Soon(String name, Material icon, int slot, String desc) {
    }

    private static final List<Def> DEFS = List.of(
            // Supervivencia
            new Def("health", "Vida máxima", Material.GOLDEN_APPLE, 10, NamedTextColor.RED,
                    new String[]{"Aumenta tu vida máxima.", "Cada nivel suma un corazón."},
                    100, 75, 10, l -> "+" + l + " corazones"),
            new Def("regen", "Regeneración", Material.GHAST_TEAR, 11, NamedTextColor.LIGHT_PURPLE,
                    new String[]{"Recuperas vida poco a poco", "mientras dura la run."},
                    150, 100, 4, l -> l == 0 ? "Normal" : "½ corazón cada " + (12 - 2 * l) + " s"),
            new Def("hunger", "Estómago fuerte", Material.COOKED_BEEF, 12, NamedTextColor.GOLD,
                    new String[]{"La barra de hambre baja", "más despacio."},
                    120, 100, 4, l -> "-" + (15 * l) + "% de hambre"),
            new Def("fall", "Caída suave", Material.FEATHER, 13, NamedTextColor.WHITE,
                    new String[]{"Reduce el daño por caída."},
                    100, 80, 4, l -> "-" + (20 * l) + "% de daño"),
            new Def("night", "Ojos de gato", Material.GOLDEN_CARROT, 14, NamedTextColor.DARK_AQUA,
                    new String[]{"Empiezas la run con", "visión nocturna."},
                    120, 120, 3, l -> l == 0 ? "Ninguna" : (30 * l) + " s al empezar"),
            // Utilidad
            new Def("slots", "Slots de inventario", Material.CHEST, 19, NamedTextColor.AQUA,
                    new String[]{"Más espacio para llevar botín", "durante la run."},
                    150, 40, 33, l -> (3 + l) + " slots"),
            new Def("shard", "Eco Shard veloz", Material.ECHO_SHARD, 20, NamedTextColor.AQUA,
                    new String[]{"El Eco Shard carga más rápido."},
                    200, 250, 3, l -> "Carga en " + Math.max(2, 5 - l) + " s"),
            new Def("magnet", "Imán de objetos", Material.LODESTONE, 21, NamedTextColor.GRAY,
                    new String[]{"Los objetos cercanos vuelan", "hacia ti."},
                    180, 150, 4, l -> l == 0 ? "Ninguno" : "Radio de " + (1 + 2 * l) + " bloques"),
            // Inicio de run
            new Def("food", "Comida inicial", Material.BREAD, 28, NamedTextColor.YELLOW,
                    new String[]{"Empiezas la run con comida."},
                    200, 400, 3, l -> switch (l) {
                        case 0 -> "Ninguna";
                        case 1 -> "6 panes";
                        case 2 -> "8 carnes asadas";
                        default -> "12 carnes y 3 manzanas doradas";
                    }),
            new Def("torches", "Antorchas iniciales", Material.TORCH, 29, NamedTextColor.GOLD,
                    new String[]{"Empiezas la run con antorchas."},
                    80, 80, 3, l -> l == 0 ? "Ninguna" : (16 * l) + " antorchas"),
            new Def("armor", "Armadura inicial", Material.IRON_CHESTPLATE, 30, NamedTextColor.GRAY,
                    new String[]{"Empiezas la run con armadura", "(no cuenta como botín)."},
                    300, 500, 3, l -> switch (l) {
                        case 0 -> "Ninguna";
                        case 1 -> "Cuero";
                        case 2 -> "Cota de malla";
                        default -> "Hierro";
                    }),
            // Botín
            new Def("loot", "Botín valioso", Material.EMERALD, 37, NamedTextColor.GREEN,
                    new String[]{"Ganas más XP por el botín", "con el que vuelves."},
                    250, 300, 5, l -> "+" + (10 * l) + "% de XP"),
            new Def("insurance", "Seguro de vida", Material.TOTEM_OF_UNDYING, 38, NamedTextColor.YELLOW,
                    new String[]{"Si pierdes la run, recibes", "parte del valor de tu botín."},
                    300, 400, 5, l -> l == 0 ? "Ninguno" : (10 * l) + "% del botín si pierdes")
    );

    private static final List<Soon> SOON = List.of(
            new Soon("Brújula con checkpoints", Material.COMPASS, 23, "Guarda puntos y localiza lugares."),
            new Soon("Licencias de herramientas", Material.DIAMOND_PICKAXE, 32, "Sube de nivel tus herramientas."),
            new Soon("Material de herramientas", Material.ANVIL, 41, "Mejora madera, hierro, diamante..."),
            new Soon("Revivir compañeros", Material.RESPAWN_ANCHOR, 42, "Para jugar en cooperativo.")
    );

    private static final int[] LABEL_SLOTS = {9, 18, 27, 36};
    private static final String[] LABELS = {"SUPERVIVENCIA", "UTILIDAD", "INICIO DE RUN", "BOTÍN"};
    private static final Material[] LABEL_PANES = {Material.RED_STAINED_GLASS_PANE, Material.CYAN_STAINED_GLASS_PANE,
            Material.LIME_STAINED_GLASS_PANE, Material.YELLOW_STAINED_GLASS_PANE};
    private static final NamedTextColor[] LABEL_COLORS = {NamedTextColor.RED, NamedTextColor.AQUA,
            NamedTextColor.GREEN, NamedTextColor.YELLOW};

    private final RunRPG pl;
    private final Player p;
    private final Inventory inv;

    public ShopMenu(RunRPG pl, Player p) {
        this.pl = pl;
        this.p = p;
        this.inv = Bukkit.createInventory(this, 54,
                Component.text("✦ Mejoras permanentes ✦", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));
        render();
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public void open() {
        p.openInventory(inv);
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
    }

    // ---------- Datos ----------
    private int max(Def d) {
        return pl.getConfig().getInt("shop." + d.id() + ".max-level", d.max());
    }

    private int cost(Def d, int lvl) {
        return pl.getConfig().getInt("shop." + d.id() + ".base-cost", d.base())
                + pl.getConfig().getInt("shop." + d.id() + ".cost-step", d.step()) * lvl;
    }

    // ---------- Dibujo ----------
    private void render() {
        PlayerData data = pl.data(p);
        inv.clear();
        for (int i = 0; i < 54; i++) {
            boolean edge = i < 9 || i >= 45;
            inv.setItem(i, pane(edge ? Material.MAGENTA_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE, " "));
        }
        inv.setItem(4, header(data));
        inv.setItem(49, simple(Material.BARRIER, "Cerrar", NamedTextColor.RED, List.of()));
        for (int i = 0; i < LABEL_SLOTS.length; i++) {
            inv.setItem(LABEL_SLOTS[i], pane(LABEL_PANES[i], LABELS[i], LABEL_COLORS[i]));
        }
        for (Def d : DEFS) inv.setItem(d.slot(), upgradeItem(d, data));
        for (Soon s : SOON) {
            inv.setItem(s.slot(), simple(s.icon(), s.name(), NamedTextColor.DARK_GRAY, List.of(
                    RunRPG.text(s.desc(), NamedTextColor.GRAY),
                    Component.empty(),
                    RunRPG.text("Próximamente", NamedTextColor.DARK_GRAY))));
        }
    }

    private ItemStack header(PlayerData d) {
        return simple(Material.EXPERIENCE_BOTTLE, "XP disponible: " + d.xp, NamedTextColor.GOLD, List.of(
                RunRPG.text("Runs completadas: " + d.runsWon, NamedTextColor.GREEN),
                RunRPG.text("Runs perdidas: " + d.runsLost, NamedTextColor.RED),
                Component.empty(),
                RunRPG.text("Las mejoras son permanentes.", NamedTextColor.GRAY)));
    }

    private ItemStack upgradeItem(Def def, PlayerData d) {
        int lvl = d.lvl(def.id());
        int max = max(def);
        boolean maxed = lvl >= max;
        int cost = cost(def, lvl);
        boolean afford = d.xp >= cost;

        List<Component> lore = new ArrayList<>();
        for (String line : def.desc()) lore.add(RunRPG.text(line, NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(RunRPG.text("Nivel " + lvl + "/" + max + "  ", maxed ? NamedTextColor.GREEN : NamedTextColor.YELLOW)
                .append(bar(lvl, max)));
        lore.add(RunRPG.text("Ahora: " + def.effect().apply(lvl), NamedTextColor.WHITE));
        if (maxed) {
            lore.add(Component.empty());
            lore.add(RunRPG.text("★ NIVEL MÁXIMO ★", NamedTextColor.GREEN));
        } else {
            lore.add(RunRPG.text("Siguiente: " + def.effect().apply(lvl + 1), NamedTextColor.AQUA));
            lore.add(Component.empty());
            lore.add(RunRPG.text("Costo: " + cost + " XP", afford ? NamedTextColor.GOLD : NamedTextColor.RED));
            lore.add(RunRPG.text(afford ? "Clic para comprar" : "Te faltan " + (cost - d.xp) + " XP",
                    afford ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY));
        }
        ItemStack it = simple(def.icon(), def.name(), def.color(), lore);
        if (maxed) {
            ItemMeta m = it.getItemMeta();
            m.setEnchantmentGlintOverride(true);
            it.setItemMeta(m);
        }
        return it;
    }

    private static Component bar(int lvl, int max) {
        int len = Math.min(max, 10);
        int filled = max <= 10 ? lvl : (int) Math.round(10.0 * lvl / max);
        return Component.text("█".repeat(filled), NamedTextColor.GREEN)
                .append(Component.text("░".repeat(Math.max(0, len - filled)), NamedTextColor.DARK_GRAY));
    }

    private ItemStack pane(Material m, String name) {
        return pane(m, name, NamedTextColor.WHITE);
    }

    private ItemStack pane(Material m, String name, NamedTextColor color) {
        return simple(m, name, color, List.of());
    }

    private ItemStack simple(Material m, String name, NamedTextColor color, List<Component> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(RunRPG.text(name, color).decoration(TextDecoration.BOLD, !name.isBlank()));
        if (!lore.isEmpty()) meta.lore(lore);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    // ---------- Clics ----------
    public void click(int slot) {
        if (slot == 49) {
            p.closeInventory();
            return;
        }
        for (Soon s : SOON) {
            if (s.slot() == slot) {
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
                p.sendMessage(RunRPG.text("Esta mejora llegará en una próxima versión.", NamedTextColor.GRAY));
                return;
            }
        }
        for (Def def : DEFS) {
            if (def.slot() != slot) continue;
            PlayerData d = pl.data(p);
            int lvl = d.lvl(def.id());
            int cost = cost(def, lvl);
            if (lvl >= max(def)) {
                p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1f);
                p.sendMessage(RunRPG.text("Ya está al máximo.", NamedTextColor.YELLOW));
            } else if (d.xp < cost) {
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
                p.sendMessage(RunRPG.text("No tienes suficiente XP.", NamedTextColor.RED));
            } else {
                d.xp -= cost;
                d.levelUp(def.id());
                d.save();
                pl.applyHealth(p);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
                p.sendMessage(RunRPG.text("Mejora comprada: " + def.name() + " (nivel " + (lvl + 1) + ")",
                        NamedTextColor.GREEN));
            }
            render();
            return;
        }
    }
}
