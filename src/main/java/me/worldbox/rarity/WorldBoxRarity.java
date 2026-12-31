package me.worldbox.rarity;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class WorldBoxRarity extends JavaPlugin implements Listener {
    private RarityManager rarityManager;
    private DropManager dropManager;

    @Override public void onEnable() {
        saveDefaultConfig();
        rarityManager = new RarityManager(this);
        dropManager = new DropManager(this, rarityManager);
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("WorldBoxRarity enabled!");
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("worldboxrarity.admin")) {
            sender.sendMessage(ChatColor.RED + "Недостаточно прав.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.GOLD + "WorldBoxRarity " + ChatColor.GRAY + "команды:");
            sender.sendMessage(ChatColor.YELLOW + "/wbr test" + ChatColor.GRAY + " — узнать случайную редкость");
            sender.sendMessage(ChatColor.YELLOW + "/wbr drop" + ChatColor.GRAY + " — создать поставку рядом");
            sender.sendMessage(ChatColor.YELLOW + "/wbr reload" + ChatColor.GRAY + " — перезагрузить настройки");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "test" -> sender.sendMessage(ChatColor.GOLD + "Выпала редкость: " + rarityManager.roll().formatted());
            case "drop" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Эту команду может выполнить только игрок.");
                    return true;
                }
                Location loc = player.getLocation();
                dropManager.spawn(loc);
                sender.sendMessage(ChatColor.GREEN + "Поставка создана.");
            }
            case "reload" -> {
                reloadConfig();
                sender.sendMessage(ChatColor.GREEN + "Настройки WorldBoxRarity перезагружены.");
            }
            default -> sender.sendMessage(ChatColor.RED + "Неизвестная команда. Используй /wbr help");
        }
        return true;
    }

    @EventHandler public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (dropManager.isProtected(block)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "Ящик поставки защищён от разрушения!");
        }
    }
}
