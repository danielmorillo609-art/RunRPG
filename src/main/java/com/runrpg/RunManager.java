package com.runrpg;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

public class RunManager {
    private final RunRPG pl;
    private final LootValues values;

    // Mundo compartido ("pool"): varias runs usan el mismo mundo, cada una en una zona distinta
    private final File poolFile;
    private String poolName;
    private int used;

    // Estado de la run actual
    private World runWorld;
    private World nextWorld;
    private Location nextSpawn;
    private int nextToken;
    private boolean preparing;
    private int regionCx, regionCz, regionRadius;
    private BukkitTask regionTask;
    private BossBar bar;
    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> ready = new HashSet<>();
    private final Map<UUID, BukkitTask> charging = new HashMap<>();

    public RunManager(RunRPG pl) {
        this.pl = pl;
        this.values = new LootValues(pl);
        poolFile = new File(pl.getDataFolder(), "pool.yml");
        YamlConfiguration c = YamlConfiguration.loadConfiguration(poolFile);
        poolName = c.getString("world", null);
        used = c.getInt("used", 0);
        // Borra mundos compartidos viejos que ya no se usan
        File[] fs = Bukkit.getWorldContainer().listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (f.isDirectory() && f.getName().startsWith("runpool_") && !f.getName().equals(poolName)) {
                    deleteFolder(f);
                }
            }
        }
        if (poolName != null && !new File(Bukkit.getWorldContainer(), poolName).exists()) {
            poolName = null;
            used = 0;
        }
        // Prepara la primera run en segundo plano cuando el servidor ya arranco
        Bukkit.getScheduler().runTaskLater(pl, this::prepareNext, 100L);
    }

    public boolean isActive() {
        return runWorld != null;
    }

    public boolean isParticipant(UUID id) {
        return participants.contains(id);
    }

    // ---------- Mundo compartido ----------
    private void savePool() {
        YamlConfiguration c = new YamlConfiguration();
        if (poolName != null) c.set("world", poolName);
        c.set("used", used);
        try {
            c.save(poolFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Devuelve el mundo compartido; si ya se usaron todas sus zonas, borra el viejo y crea uno nuevo. */
    private World ensurePool() {
        int size = pl.getConfig().getInt("runs.pool-size", 50);
        if (poolName != null && used >= size) retirePool();
        if (poolName == null) {
            poolName = "runpool_" + System.currentTimeMillis();
            used = 0;
            savePool();
        }
        World w = Bukkit.getWorld(poolName);
        if (w == null) {
            WorldCreator wc = new WorldCreator(poolName);
            wc.environment(World.Environment.NORMAL);
            w = wc.createWorld();
        }
        if (w != null) {
            w.setGameRule(GameRule.REDUCED_DEBUG_INFO, true);
            w.setDifficulty(Difficulty.NORMAL);
        }
        return w;
    }

    /** Descarga el mundo compartido y borra su carpeta. */
    private void retirePool() {
        if (poolName == null) return;
        String name = poolName;
        poolName = null;
        used = 0;
        nextSpawn = null;
        nextWorld = null;
        nextToken++;
        preparing = false;
        savePool();
        World w = Bukkit.getWorld(name);
        File folder = new File(Bukkit.getWorldContainer(), name);
        if (w != null) {
            for (Player p : new ArrayList<>(w.getPlayers())) {
                if (!p.isDead()) p.teleport(pl.lobby());
            }
            folder = w.getWorldFolder();
            if (!Bukkit.unloadWorld(w, false)) return; // si no se pudo, se borra al reiniciar
        }
        File f = folder;
        Bukkit.getScheduler().runTaskAsynchronously(pl, () -> deleteFolder(f));
    }

    // ---------- Inicio ----------
    public void start(Collection<? extends Player> list) {
        if (list.isEmpty() || runWorld != null) return;
        World w = ensurePool();
        if (w == null) {
            for (Player p : list) p.sendMessage(RunRPG.text("No se pudo crear el mundo de la run.", NamedTextColor.RED));
            return;
        }
        runWorld = w;

        // Cada run usa una zona distinta de la cuadricula del mundo
        regionRadius = pl.getConfig().getInt("runs.region-radius", 2000);
        int[] rc = region();
        regionCx = rc[0];
        regionCz = rc[1];
        used++;
        savePool();

        w.setTime(0);
        w.setStorm(false);
        // Si la zona ya se preparo en segundo plano usamos ese punto; si no, se busca ahora
        Location spawn;
        if (nextSpawn != null && w.equals(nextWorld)) spawn = nextSpawn;
        else spawn = findSpawn(w, regionCx, regionCz);
        nextSpawn = null;
        nextWorld = null;
        nextToken++;
        preparing = false;

        bar = BossBar.bossBar(Component.text("Listos para salir: 0/" + list.size()), 0f,
                BossBar.Color.PURPLE, BossBar.Overlay.PROGRESS);

        for (Player p : list) {
            PlayerData d = pl.data(p);
            // Guardamos el inventario del lobby para devolverlo al volver
            d.stash = p.getInventory().getContents().clone();
            d.save();
            participants.add(p.getUniqueId());
            p.setGameMode(GameMode.SURVIVAL);
            pl.prepareInventory(p);
            p.getInventory().setItem(0, pl.shard());
            giveStartFood(p, d.foodLevel);
            pl.applyHealth(p);
            p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
            p.setFoodLevel(20);
            p.teleport(spawn);
            p.showBossBar(bar);
            p.sendMessage(RunRPG.text("Run iniciada. Carga el Eco Shard para volver con tu botin.", NamedTextColor.AQUA));
        }
        updateBar();
        regionTask = Bukkit.getScheduler().runTaskTimer(pl, this::enforceRegion, 20L, 20L);
        Bukkit.getScheduler().runTaskLater(pl, () -> w.removePluginChunkTickets(pl), 100L);
    }

    // ---------- Preparacion en segundo plano ----------
    /** Zona (centro x, z) que le toca a la siguiente run. */
    private int[] region() {
        int size = pl.getConfig().getInt("runs.pool-size", 50);
        int spacing = pl.getConfig().getInt("runs.region-spacing", 8000);
        int side = (int) Math.ceil(Math.sqrt(size));
        int idx = used % (side * side);
        return new int[]{(idx % side - side / 2) * spacing, (idx / side - side / 2) * spacing};
    }

    /** Crea el mundo y genera el terreno de la siguiente zona sin congelar el servidor. */
    public void prepareNext() {
        if (runWorld != null || preparing) return;
        World w = ensurePool();
        if (w == null) return;
        int[] c = region();
        preparing = true;
        nextSpawn = null;
        nextWorld = null;
        probe(w, c[0], c[1], 0, ++nextToken);
    }

    private void probe(World w, int cx, int cz, int i, int token) {
        if (token != nextToken) return;
        int ring = i == 0 ? 0 : (i - 1) / 8 + 1;
        if (ring > 25) {
            // No se encontro tierra: usamos el centro de la zona
            w.getChunkAtAsync(cx >> 4, cz >> 4).thenAccept(ch -> Bukkit.getScheduler().runTask(pl, () ->
                    finishPrepare(w, new Location(w, cx + 0.5, w.getHighestBlockYAt(cx, cz) + 1, cz + 0.5), token)));
            return;
        }
        int k = i == 0 ? 0 : (i - 1) % 8;
        double a = Math.PI / 4 * k;
        int x = cx + (int) Math.round(ring * 48 * Math.cos(a));
        int z = cz + (int) Math.round(ring * 48 * Math.sin(a));
        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(ch -> Bukkit.getScheduler().runTask(pl, () -> {
            if (token != nextToken) return;
            Block b = w.getHighestBlockAt(x, z);
            Material t = b.getType();
            if (!b.isLiquid() && t.isSolid() && !Tag.LEAVES.isTagged(t)) {
                finishPrepare(w, new Location(w, x + 0.5, b.getY() + 1, z + 0.5), token);
            } else {
                probe(w, cx, cz, i + 1, token);
            }
        }));
    }

    private void finishPrepare(World w, Location spawn, int token) {
        if (token != nextToken) return;
        nextWorld = w;
        nextSpawn = spawn;
        int scx = spawn.getBlockX() >> 4;
        int scz = spawn.getBlockZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                w.addPluginChunkTicket(scx + dx, scz + dz, pl); // las mantiene cargadas hasta empezar
                w.getChunkAtAsync(scx + dx, scz + dz);
            }
        }
        preparing = false;
    }

    /** Busca suelo firme (no agua, no arboles) cerca del centro de la zona. */
    private Location findSpawn(World w, int cx, int cz) {
        for (int r = 0; r <= 1200; r += 48) {
            int points = r == 0 ? 1 : 8;
            for (int i = 0; i < points; i++) {
                double a = Math.PI / 4 * i;
                int x = cx + (int) Math.round(r * Math.cos(a));
                int z = cz + (int) Math.round(r * Math.sin(a));
                Block b = w.getHighestBlockAt(x, z);
                Material t = b.getType();
                if (!b.isLiquid() && t.isSolid() && !Tag.LEAVES.isTagged(t)) {
                    return new Location(w, x + 0.5, b.getY() + 1, z + 0.5);
                }
            }
        }
        return new Location(w, cx + 0.5, w.getHighestBlockYAt(cx, cz) + 1, cz + 0.5);
    }

    /** Mantiene a los jugadores dentro de su zona para que no entren en la de otra run. */
    private void enforceRegion() {
        if (runWorld == null) return;
        int r = regionRadius;
        for (UUID id : participants) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || p.isDead() || !p.getWorld().equals(runWorld)) continue;
            Location l = p.getLocation();
            if (Math.abs(l.getX() - regionCx) <= r && Math.abs(l.getZ() - regionCz) <= r) continue;
            int nx = Math.max(regionCx - r + 5, Math.min(regionCx + r - 5, l.getBlockX()));
            int nz = Math.max(regionCz - r + 5, Math.min(regionCz + r - 5, l.getBlockZ()));
            Block b = runWorld.getHighestBlockAt(nx, nz);
            p.teleport(new Location(runWorld, nx + 0.5, b.getY() + 1, nz + 0.5, l.getYaw(), l.getPitch()));
            p.sendActionBar(RunRPG.text("Limite de la zona de la run", NamedTextColor.RED));
        }
    }

    private void giveStartFood(Player p, int lvl) {
        PlayerInventory inv = p.getInventory();
        switch (lvl) {
            case 1 -> inv.addItem(new ItemStack(Material.BREAD, 6));
            case 2 -> inv.addItem(new ItemStack(Material.COOKED_BEEF, 8));
            case 3 -> {
                inv.addItem(new ItemStack(Material.COOKED_BEEF, 12));
                inv.addItem(new ItemStack(Material.GOLDEN_APPLE, 3));
            }
            default -> { }
        }
    }

    // ---------- Eco Shard ----------
    public void tryCharge(Player p) {
        UUID id = p.getUniqueId();
        if (!participants.contains(id) || charging.containsKey(id)) return;
        if (ready.contains(id)) {
            p.sendActionBar(RunRPG.text("Ya estas listo. Esperando al resto.", NamedTextColor.GREEN));
            return;
        }
        int total = pl.getConfig().getInt("shard.charge-seconds", 5);
        BukkitTask task = new BukkitRunnable() {
            int s = 0;

            @Override
            public void run() {
                if (!p.isOnline() || !participants.contains(id) || !pl.isShard(p.getInventory().getItemInMainHand())) {
                    cancel();
                    charging.remove(id);
                    if (p.isOnline()) p.sendActionBar(RunRPG.text("Carga interrumpida", NamedTextColor.RED));
                    return;
                }
                s++;
                p.sendActionBar(RunRPG.text("Cargando Eco Shard... " + s + "/" + total, NamedTextColor.AQUA));
                if (s >= total) {
                    cancel();
                    charging.remove(id);
                    ready.add(id);
                    p.sendMessage(RunRPG.text("Eco Shard cargado.", NamedTextColor.GREEN));
                    updateBar();
                    checkReady();
                }
            }
        }.runTaskTimer(pl, 20L, 20L);
        charging.put(id, task);
    }

    private void updateBar() {
        if (bar == null) return;
        bar.name(Component.text("Listos para salir: " + ready.size() + "/" + participants.size()));
        bar.progress(participants.isEmpty() ? 0f : (float) ready.size() / participants.size());
    }

    private void checkReady() {
        if (!participants.isEmpty() && ready.containsAll(participants)) finish();
    }

    // ---------- Fin de run ----------
    private void finish() {
        for (UUID id : new ArrayList<>(participants)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) cashOut(p);
        }
        participants.clear();
        ready.clear();
        cleanup();
    }

    private void cashOut(Player p) {
        PlayerData d = pl.data(p);
        double total = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null || pl.isLock(it) || pl.isShard(it) || isSpecial(it)) continue;
            total += values.value(it.getType()) * it.getAmount();
        }
        long gained = total > 0 ? Math.max(1L, Math.round(total)) : 0L;
        d.xp += gained;
        d.runsWon++;
        d.save();
        if (bar != null) p.hideBossBar(bar);
        pl.returnFromRun(p);
        p.sendMessage(RunRPG.text("Volviste con vida. XP ganada: " + gained + " | Total: " + d.xp, NamedTextColor.GOLD));
    }

    /** Objetos con descripcion o nombre con color/estilo (imposible en survival): no dan XP. */
    private boolean isSpecial(ItemStack it) {
        if (!it.hasItemMeta()) return false;
        ItemMeta m = it.getItemMeta();
        if (m.hasLore()) return true;
        if (m.hasDisplayName()) {
            Component n = m.displayName();
            return n != null && styled(n);
        }
        return false;
    }

    private static boolean styled(Component c) {
        if (!c.style().isEmpty()) return true;
        for (Component ch : c.children()) {
            if (styled(ch)) return true;
        }
        return false;
    }

    /** El jugador "muere": pierde la run y vuelve al lobby sin pasar por la pantalla de muerte. */
    public void fail(Player p) {
        if (!participants.contains(p.getUniqueId())) return;
        leave(p, true);
        pl.returnFromRun(p);
        p.showTitle(Title.title(Component.text("RUN PERDIDA", NamedTextColor.RED),
                Component.text("Vuelves sin el botin", NamedTextColor.GRAY)));
    }

    /** Muerte o desconexion. */
    public void leave(Player p, boolean lost) {
        UUID id = p.getUniqueId();
        if (!participants.remove(id)) return;
        ready.remove(id);
        BukkitTask t = charging.remove(id);
        if (t != null) t.cancel();
        if (bar != null) p.hideBossBar(bar);
        if (lost) {
            PlayerData d = pl.data(p);
            d.runsLost++;
            d.save();
        }
        if (participants.isEmpty()) {
            cleanup();
        } else {
            updateBar();
            checkReady();
        }
    }

    public void abort() {
        for (UUID id : new ArrayList<>(participants)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                if (bar != null) p.hideBossBar(bar);
                pl.returnFromRun(p);
            }
        }
        charging.values().forEach(BukkitTask::cancel);
        charging.clear();
        participants.clear();
        ready.clear();
        cleanup();
    }

    /** Termina la run: el mundo NO se borra, se reutiliza hasta agotar sus zonas. */
    private void cleanup() {
        World w = runWorld;
        runWorld = null;
        bar = null;
        if (regionTask != null) {
            regionTask.cancel();
            regionTask = null;
        }
        if (w == null) return;
        for (Player p : new ArrayList<>(w.getPlayers())) {
            if (!p.isDead()) p.teleport(pl.lobby());
        }
        if (poolName != null && used >= pl.getConfig().getInt("runs.pool-size", 50)) retirePool();
        Bukkit.getScheduler().runTaskLater(pl, this::prepareNext, 40L);
    }

    public static void deleteFolder(File dir) {
        try (var s = Files.walk(dir.toPath())) {
            s.sorted(Comparator.reverseOrder()).map(java.nio.file.Path::toFile).forEach(File::delete);
        } catch (IOException ignored) {
        }
    }
}
