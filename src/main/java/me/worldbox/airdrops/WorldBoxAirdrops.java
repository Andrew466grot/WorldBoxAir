package me.worldbox.airdrops;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Barrel;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import java.util.*;

public final class WorldBoxAirdrops extends JavaPlugin implements Listener, CommandExecutor {
    private final Random random = new Random();
    private final Set<Location> drops = new HashSet<>();
    private BukkitTask timer;
    private boolean automatic;

    @Override public void onEnable() {
        saveDefaultConfig();
        automatic = getConfig().getString("mode", "auto").equalsIgnoreCase("auto");
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("wba")).setExecutor(this);
        if (automatic) startTimer();
        getLogger().info("WorldBoxAirdrops enabled.");
    }
    @Override public void onDisable() {
        if (timer != null) timer.cancel();
        for (Location loc : new HashSet<>(drops)) removeDrop(loc, false);
    }
    private void startTimer() {
        if (timer != null) timer.cancel();
        long ticks = Math.max(60, getConfig().getLong("interval-seconds", 1200)) * 20L;
        timer = Bukkit.getScheduler().runTaskTimer(this, this::spawnDrop, ticks, ticks);
    }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("worldboxairdrops.admin")) { sender.sendMessage("§cНедостаточно прав."); return true; }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage("§6/wba now §7| §6/wba mode auto/manual §7| §6/wba status"); return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "now" -> { spawnDrop(); sender.sendMessage("§aПопытка создать аирдроп выполнена."); }
            case "mode" -> {
                if (args.length < 2 || !(args[1].equalsIgnoreCase("auto") || args[1].equalsIgnoreCase("manual"))) {
                    sender.sendMessage("§e/wba mode auto или /wba mode manual"); return true;
                }
                automatic = args[1].equalsIgnoreCase("auto");
                getConfig().set("mode", automatic ? "auto" : "manual"); saveConfig();
                if (automatic) startTimer(); else if (timer != null) { timer.cancel(); timer = null; }
                sender.sendMessage(automatic ? "§aАвтоспавн включён." : "§eАвтоспавн выключен.");
            }
            case "status" -> sender.sendMessage("§6WorldBoxAirdrops §7| " + (automatic ? "§aAUTO" : "§eMANUAL") + " §7| Ящиков: §f" + drops.size());
            default -> sender.sendMessage("§cНеизвестная команда. /wba help");
        }
        return true;
    }
    private void spawnDrop() {
        World world = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        if (world == null) return;
        Location center = world.getSpawnLocation();
        int radius = Math.max(1, getConfig().getInt("radius", 1000));
        Location chosen = null;
        for (int attempt = 0; attempt < 50; attempt++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            if ((long) dx * dx + (long) dz * dz > (long) radius * radius) continue;
            int x = center.getBlockX() + dx, z = center.getBlockZ() + dz;
            int y = world.getHighestBlockYAt(x, z) + 1;
            if (y < world.getMinHeight() || y >= world.getMaxHeight()) continue;
            Block ground = world.getBlockAt(x, y - 1, z), target = world.getBlockAt(x, y, z);
            if (ground.getType().isSolid() && target.isEmpty()) { chosen = new Location(world, x, y, z); break; }
        }
        if (chosen == null) { Bukkit.broadcastMessage("§c[WorldBox] Не удалось найти место для аирдропа."); return; }
        final Location dropLoc = chosen;
        String tier = chooseTier();
        Block block = dropLoc.getBlock();
        block.setType(Material.BARREL, false);
        Barrel barrel = (Barrel) block.getState();
        fill(barrel.getInventory(), tier);
        barrel.update(true, false);
        drops.add(dropLoc);
        long seconds = getConfig().getLong("despawn-seconds", 180);
        Bukkit.broadcastMessage("§6✦ §eWORLD§fBOX AIRDROP §8» " + tierName(tier) + " §7появился: §f" +
            dropLoc.getBlockX() + " " + dropLoc.getBlockY() + " " + dropLoc.getBlockZ() +
            " §7(" + world.getName() + "). Исчезнет через " + seconds + " сек.");
        world.playSound(dropLoc, Sound.BLOCK_ENDER_CHEST_OPEN, 1f, 0.8f);
        Bukkit.getScheduler().runTaskLater(this, () -> removeDrop(dropLoc, true), seconds * 20L);
    }
    private String chooseTier() {
        int c = Math.max(0, getConfig().getInt("chances.common", 80));
        int r = Math.max(0, getConfig().getInt("chances.rare", 15));
        int e = Math.max(0, getConfig().getInt("chances.epic", 4));
        int l = Math.max(0, getConfig().getInt("chances.legendary", 1));
        int total = c + r + e + l;
        if (total <= 0) return "common";
        int n = random.nextInt(total);
        if ((n -= c) < 0) return "common";
        if ((n -= r) < 0) return "rare";
        if ((n -= e) < 0) return "epic";
        return "legendary";
    }
    private String tierName(String tier) {
        return switch (tier) { case "rare" -> "§9РЕДКИЙ"; case "epic" -> "§5ЭПИЧЕСКИЙ"; case "legendary" -> "§6ЛЕГЕНДАРНЫЙ"; default -> "§aОБЫЧНЫЙ"; };
    }
    private void fill(Inventory inv, String tier) {
        List<ItemStack> loot = new ArrayList<>();
        switch (tier) {
            case "legendary" -> { loot.add(new ItemStack(Material.TOTEM_OF_UNDYING, 2)); loot.add(new ItemStack(Material.NETHERITE_INGOT, 4)); loot.add(new ItemStack(Material.MACE)); loot.add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 8)); loot.add(new ItemStack(Material.TRIDENT, 2)); loot.add(new ItemStack(Material.NETHERITE_CHESTPLATE)); }
            case "epic" -> { loot.add(new ItemStack(Material.TOTEM_OF_UNDYING)); loot.add(new ItemStack(Material.DIAMOND_BLOCK, 12)); loot.add(new ItemStack(Material.TRIDENT)); loot.add(new ItemStack(Material.GOLDEN_APPLE, 16)); loot.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 32)); loot.add(new ItemStack(Material.NETHERITE_INGOT, 2)); }
            case "rare" -> { loot.add(new ItemStack(Material.DIAMOND, 24)); loot.add(new ItemStack(Material.GOLDEN_APPLE, 8)); loot.add(new ItemStack(Material.EMERALD, 24)); loot.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 16)); loot.add(new ItemStack(Material.DIAMOND_CHESTPLATE)); }
            default -> { loot.add(new ItemStack(Material.IRON_INGOT, 32)); loot.add(new ItemStack(Material.GOLD_INGOT, 24)); loot.add(new ItemStack(Material.EMERALD, 12)); loot.add(new ItemStack(Material.GOLDEN_CARROT, 16)); loot.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 8)); }
        }
        Collections.shuffle(loot); for (ItemStack item : loot) inv.addItem(item);
    }
    private void removeDrop(Location loc, boolean announce) {
        if (!drops.remove(loc)) return;
        if (loc.getWorld() != null && loc.getBlock().getType() == Material.BARREL) {
            loc.getBlock().setType(Material.AIR, false);
            if (announce) {
                loc.getWorld().playSound(loc, Sound.BLOCK_BARREL_CLOSE, 0.8f, 0.7f);
                Bukkit.broadcastMessage("§8[WorldBox] Аирдроп §7" + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ() + " §8исчез.");
            }
        }
    }
    private boolean isDrop(Block block) { return drops.contains(block.getLocation()); }
    @EventHandler public void onBreak(BlockBreakEvent e) { if (isDrop(e.getBlock())) { e.setCancelled(true); e.getPlayer().sendMessage("§cАирдроп нельзя сломать!"); } }
    @EventHandler public void onBurn(BlockBurnEvent e) { if (isDrop(e.getBlock())) e.setCancelled(true); }
    @EventHandler public void onExplode(EntityExplodeEvent e) { e.blockList().removeIf(this::isDrop); }
    @EventHandler public void onBlockExplode(BlockExplodeEvent e) { e.blockList().removeIf(this::isDrop); }
    @EventHandler public void onExtend(BlockPistonExtendEvent e) { if (e.getBlocks().stream().anyMatch(this::isDrop)) e.setCancelled(true); }
    @EventHandler public void onRetract(BlockPistonRetractEvent e) { if (e.getBlocks().stream().anyMatch(this::isDrop)) e.setCancelled(true); }
}
