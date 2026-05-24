package basementhost.randomchad.command;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.EnchantmentCostRule;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.Locale;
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
                    "count", Integer.toString(settings.enchantmentRules().size())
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
            sender.sendMessage(plugin.language().component("commands.reload.auraskills", Map.of(
                    "enabled", Boolean.toString(settings.auraSkillsIntegrationEnabled()),
                    "discount-enabled", Boolean.toString(settings.auraSkillsAnvilDiscountEnabled()),
                    "max-percent", String.format(java.util.Locale.ROOT, "%.2f", settings.auraSkillsAnvilDiscountMaxPercent())
            )));
            sender.sendMessage(plugin.language().component("commands.reload.debug", Map.of(
                    "enabled", Boolean.toString(settings.debugEnabled())
            )));

            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("rule")) {
            showRule(sender, args[1]);
            return true;
        }

        sender.sendMessage(plugin.language().component("commands.usage"));
        return true;
    }

    private void showRule(CommandSender sender, String rawEnchantKey) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null) {
            sender.sendMessage("§c[EnchantStack] Settings are not loaded.");
            return;
        }

        NamespacedKey key = parseMinecraftKey(rawEnchantKey);
        if (key == null) {
            sender.sendMessage("§c[EnchantStack] Invalid enchantment key: " + rawEnchantKey);
            return;
        }

        EnchantmentCostRule rule = settings.enchantmentRule(key);
        if (rule == null) {
            sender.sendMessage("§c[EnchantStack] No rule loaded for " + key + ". Check plugins/EnchantStack/enchant.yml.");
            return;
        }

        sender.sendMessage("§e[EnchantStack] Runtime rule for §6" + key + "§e:");
        sender.sendMessage("§7Source file: §fplugins/EnchantStack/enchant.yml");
        sender.sendMessage("§7use: §f" + rule.use() + " §7max-level: §f" + rule.maxLevel());

        for (int level = 1; level <= rule.maxLevel(); level++) {
            EnchantmentCostRule.LevelCost cost = rule.costForLevel(level);
            sender.sendMessage("§8- §7" + level + ": level=§f" + cost.level()
                    + " §7experience=§f" + cost.experience());
        }
    }

    private NamespacedKey parseMinecraftKey(String input) {
        if (input == null) {
            return null;
        }

        String normalized = input.trim()
                .toLowerCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');

        if (normalized.equals("changeling")) {
            normalized = "channeling";
        } else if (normalized.equals("curse_of_binding")) {
            normalized = "binding_curse";
        } else if (normalized.equals("curse_of_vanishing")) {
            normalized = "vanishing_curse";
        }

        try {
            if (normalized.contains(":")) {
                return NamespacedKey.fromString(normalized);
            }
            return NamespacedKey.minecraft(normalized);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
