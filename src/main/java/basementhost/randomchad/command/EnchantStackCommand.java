package basementhost.randomchad.command;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.Map;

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
            sender.sendMessage(plugin.language().component("commands.reload.success"));
            sender.sendMessage(plugin.language().component("commands.reload.language", Map.of(
                    "language", plugin.language().activeLanguageCode()
            )));
            sender.sendMessage(plugin.language().component("commands.reload.enchantment-rules", Map.of(
                    "count", Integer.toString(settings.maxLevels().size())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.cost-multipliers", Map.of(
                    "count", Integer.toString(settings.enchantmentCostMultipliers().size())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.over-vanilla-cost-multipliers", Map.of(
                    "count", Integer.toString(settings.overVanillaCostMultipliers().size())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.payment-mode", Map.of(
                    "mode", settings.experiencePaymentMode()
            )));
            sender.sendMessage(plugin.language().component("commands.reload.protocol-client-bypass", Map.of(
                    "enabled", Boolean.toString(settings.protocolClientBypassEnabled()),
                    "threshold", Integer.toString(settings.protocolClientBypassThreshold())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.protocol-cost-spoof", Map.of(
                    "enabled", Boolean.toString(settings.protocolCostSpoofEnabled()),
                    "threshold", Integer.toString(settings.protocolCostSpoofThreshold()),
                    "spoof", Integer.toString(settings.protocolSpoofedRepairCost())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.cost-message", Map.of(
                    "enabled", Boolean.toString(settings.displayCostMessageEnabled()),
                    "mode", settings.displayCostMessageMode(),
                    "threshold", Integer.toString(settings.displayCostMessageThreshold())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.debug", Map.of(
                    "enabled", Boolean.toString(settings.debugEnabled())
            )));

            return true;
        }

        sender.sendMessage(plugin.language().component("commands.usage"));
        return true;
    }
}
