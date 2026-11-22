package basementhost.randomchad.command;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.EnchantmentCostRule;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;

import java.util.Locale;
import java.util.Map;

public final class EnchantStackCommand implements BasicCommand {

    private final EnchantStackPlugin plugin;

    public EnchantStackCommand(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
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
            sender.sendMessage(plugin.language().component("commands.reload.debug", Map.of(
                    "enabled", Boolean.toString(settings.debugEnabled())
            )));

            return;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("rule")) {
            showRule(sender, args[1]);
            return;
        }

        sender.sendMessage(plugin.language().component("commands.usage"));
    }

    @Override
    public String permission() {
        return "enchantstack.admin";
    }

    private void showRule(CommandSender sender, String rawEnchantKey) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null) {
            sendRuleMessage(sender, "§c[EnchantStack] Settings are not loaded.");
            return;
        }

        NamespacedKey key = parseMinecraftKey(rawEnchantKey);
        if (key == null) {
            sendRuleMessage(sender, "§c[EnchantStack] Invalid enchantment key: " + rawEnchantKey);
            return;
        }

        EnchantmentCostRule rule = settings.enchantmentRule(key);
        if (rule == null) {
            sendRuleMessage(sender, "§c[EnchantStack] No rule loaded for " + key + ". Check plugins/EnchantStack/enchant.yml.");
            return;
        }

        sendRuleMessage(sender, "§e[EnchantStack] Runtime rule for §6" + key + "§e:");
        sendRuleMessage(sender, "§7Source file: §fplugins/EnchantStack/enchant.yml");
        sendRuleMessage(sender, "§7use: §f" + rule.use() + " §7max-level: §f" + rule.maxLevel());

        for (int level = 1; level <= rule.maxLevel(); level++) {
            EnchantmentCostRule.LevelCost cost = rule.costForLevel(level);
            sendRuleMessage(sender, "§8- §7" + level + ": level=§f" + cost.level()
                    + " §7experience=§f" + cost.experience());
        }
    }

    private void sendRuleMessage(CommandSender sender, String message) {
        sender.sendMessage(LegacyComponentSerializer.legacySection().deserialize(message));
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
