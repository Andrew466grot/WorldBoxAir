package me.worldbox.rarity;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataType;

import java.util.concurrent.ThreadLocalRandom;

public final class DropManager {
    private final WorldBoxRarity plugin;
    private final RarityManager rarityManager;
    private final RewardManager rewards = new RewardManager();
    private final NamespacedKey key;

    public DropManager(WorldBoxRarity plugin, RarityManager rarityManager) {
        this.plugin = plugin;
        this.rarityManager = rarityManager;
        this.key = new NamespacedKey(plugin, "airdrop");
    }

    public void spawn(Location center) {
        World world = center.getWorld();
        if (world == null) return;
        int radius = Math.max(5, plugin.getConfig().getInt("airdrop.radius", 35));
        int x = center.getBlockX() + ThreadLocalRandom.current().nextInt(-radius, radius + 1);
        int z = center.getBlockZ() + ThreadLocalRandom.current().nextInt(-radius, radius + 1);
        int y = world.getHighestBlockYAt(x, z) + 1;
        Location location = new Location(world, x, y, z);
        Block block = location.getBlock();
        if (!block.getType().isAir()) block = world.getBlockAt(x, y + 1, z);
        block.setType(Material.CHEST);
        if (!(block.getState() instanceof Container container)) return;

        Rarity rarity = rarityManager.roll();
        container.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        container.update();
        Inventory inventory = container.getInventory();
        rewards.fill(inventory, rarity);

        world.spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 1, 0.5), 35, 0.5, 0.6, 0.5, 0.05);
        world.playSound(block.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        if (plugin.getConfig().getBoolean("airdrop.announce", true)) {
            Bukkit.broadcastMessage(ChatColor.DARK_GRAY + "[" + ChatColor.GOLD + "WorldBox" + ChatColor.DARK_GRAY + "] "
                    + ChatColor.YELLOW + "Появилась поставка: " + rarity.formatted()
                    + ChatColor.GRAY + " (" + x + ", " + y + ", " + z + ")");
        }
    }

    public boolean isProtected(Block block) {
        if (!plugin.getConfig().getBoolean("airdrop.protect-container", true)) return false;
        if (!(block.getState() instanceof Container container)) return false;
        return container.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
}
