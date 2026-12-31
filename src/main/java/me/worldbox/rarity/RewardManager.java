package me.worldbox.rarity;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

public final class RewardManager {
    public void fill(Inventory inv, Rarity rarity) {
        switch (rarity) {
            case COMMON -> {
                add(inv, Material.IRON_INGOT, 8, 16);
                add(inv, Material.COOKED_BEEF, 8, 16);
                add(inv, Material.GOLD_INGOT, 3, 8);
            }
            case UNCOMMON -> {
                add(inv, Material.DIAMOND, 2, 5);
                add(inv, Material.GOLDEN_APPLE, 1, 2);
                add(inv, Material.EXPERIENCE_BOTTLE, 8, 16);
            }
            case RARE -> {
                add(inv, Material.DIAMOND, 5, 10);
                add(inv, Material.ENCHANTED_GOLDEN_APPLE, 1, 1);
                add(inv, Material.TOTEM_OF_UNDYING, 1, 1);
            }
            case EPIC -> {
                add(inv, Material.NETHERITE_INGOT, 1, 2);
                add(inv, Material.TRIDENT, 1, 1);
                add(inv, Material.TOTEM_OF_UNDYING, 1, 2);
                add(inv, Material.EXPERIENCE_BOTTLE, 16, 32);
            }
            case LEGENDARY -> {
                add(inv, Material.NETHERITE_INGOT, 3, 5);
                add(inv, Material.ELYTRA, 1, 1);
                add(inv, Material.MACE, 1, 1);
                add(inv, Material.TOTEM_OF_UNDYING, 2, 3);
            }
        }
    }

    private void add(Inventory inv, Material material, int min, int max) {
        int amount = min == max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);
        ItemStack item = new ItemStack(material, amount);
        inv.addItem(item);
    }
}
