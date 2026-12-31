package me.worldbox.rarity;

import java.util.concurrent.ThreadLocalRandom;

public final class RarityManager {
    private final WorldBoxRarity plugin;
    public RarityManager(WorldBoxRarity plugin) { this.plugin = plugin; }

    public Rarity roll() {
        double total = 0;
        for (Rarity rarity : Rarity.values())
            total += Math.max(0, plugin.getConfig().getDouble("rarity-chances." + rarity.name(), 0));
        if (total <= 0) return Rarity.COMMON;
        double value = ThreadLocalRandom.current().nextDouble(total);
        for (Rarity rarity : Rarity.values()) {
            value -= Math.max(0, plugin.getConfig().getDouble("rarity-chances." + rarity.name(), 0));
            if (value < 0) return rarity;
        }
        return Rarity.COMMON;
    }
}
