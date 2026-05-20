package basementhost.randomchad.command;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class EnchantStackCommand implements CommandExecutor {

    private final EnchantStackPlugin plugin;

    public EnchantStackCommand(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("enchantstack")) {
            return false;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadLocalSettings();

            EnchantStackSettings settings = plugin.settings();
            sender.sendMessage("§a[EnchantStack] Config reloaded.");
            sender.sendMessage("§7Loaded enchantment rules: §f" + settings.maxLevels().size());
            sender.sendMessage("§7Loaded cost multiplier rules: §f" + settings.enchantmentCostMultipliers().size());
            sender.sendMessage("§7Experience payment mode: §f" + settings.experiencePaymentMode());
            sender.sendMessage("§7Protocol client bypass: §f" + settings.protocolClientBypassEnabled()
                    + " §7threshold=§f" + settings.protocolClientBypassThreshold());
            sender.sendMessage("§7Protocol cost spoof fallback: §f" + settings.protocolCostSpoofEnabled()
                    + " §7threshold=§f" + settings.protocolCostSpoofThreshold()
                    + " §7spoof=§f" + settings.protocolSpoofedRepairCost());
            sender.sendMessage("§7Cost message: §f" + settings.displayCostMessageEnabled()
                    + " §7mode=§f" + settings.displayCostMessageMode()
                    + " §7threshold=§f" + settings.displayCostMessageThreshold());
            sender.sendMessage("§7Debug mode: §f" + settings.debugEnabled());

            return true;
        }

        sender.sendMessage("§eUsage: /enchantstack reload");
        return true;
    }
}
