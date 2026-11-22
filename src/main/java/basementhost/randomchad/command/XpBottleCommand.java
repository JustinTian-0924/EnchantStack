package basementhost.randomchad.command;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.service.VaultEconomyService;
import basementhost.randomchad.service.XpBottleService;
import basementhost.randomchad.util.MinecraftExperience;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public final class XpBottleCommand implements BasicCommand {

    private final EnchantStackPlugin plugin;
    private final XpBottleService xpBottleService;

    public XpBottleCommand(EnchantStackPlugin plugin, XpBottleService xpBottleService) {
        this.plugin = plugin;
        this.xpBottleService = xpBottleService;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();

        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.language().component("xpbottle.command.players-only"));
            return;
        }

        if (!xpBottleService.enabled()) {
            player.sendMessage(plugin.language().component("xpbottle.command.disabled"));
            return;
        }

        if (args.length != 2) {
            player.sendMessage(plugin.language().component("xpbottle.command.usage"));
            return;
        }

        int requestedExperience;
        int bottles;
        try {
            requestedExperience = Integer.parseInt(args[0]);
            bottles = Integer.parseInt(args[1]);
        } catch (NumberFormatException exception) {
            player.sendMessage(plugin.language().component("xpbottle.command.invalid-number"));
            return;
        }

        if (requestedExperience < xpBottleService.minExperiencePerBottle()
                || requestedExperience > xpBottleService.maxExperiencePerBottle()) {
            player.sendMessage(plugin.language().component("xpbottle.command.invalid-experience", Map.of(
                    "min", Integer.toString(xpBottleService.minExperiencePerBottle()),
                    "max", Integer.toString(xpBottleService.maxExperiencePerBottle())
            )));
            return;
        }

        if (bottles < 1 || bottles > xpBottleService.maxBottlesPerCommand()) {
            player.sendMessage(plugin.language().component("xpbottle.command.invalid-bottles", Map.of(
                    "max", Integer.toString(xpBottleService.maxBottlesPerCommand())
            )));
            return;
        }

        ItemStack hand = player.getInventory().getItem(EquipmentSlot.HAND);
        if (hand == null || hand.getType() != Material.GLASS_BOTTLE || hand.getAmount() < bottles) {
            player.sendMessage(plugin.language().component("xpbottle.command.need-glass-bottles", Map.of(
                    "bottles", Integer.toString(bottles)
            )));
            return;
        }

		int storedExperience = xpBottleService.calculateStoredExperience(requestedExperience);
		int requiredExperiencePerBottle = xpBottleService.calculateRequiredExperience(storedExperience);

		long totalRequestedLong = (long) requiredExperiencePerBottle * bottles;
		if (totalRequestedLong > Integer.MAX_VALUE) {
			player.sendMessage(plugin.language().component("xpbottle.command.too-large"));
			return;
		}

		int totalRequestedExperience = (int) totalRequestedLong;
        if (storedExperience <= 0) {
            player.sendMessage(plugin.language().component("xpbottle.command.stored-zero"));
            return;
        }

        int playerExperience = MinecraftExperience.getTotalExperience(player);
        if (playerExperience < totalRequestedExperience) {
            player.sendMessage(plugin.language().component("xpbottle.command.not-enough-xp", Map.of(
                    "required-xp", Integer.toString(totalRequestedExperience),
                    "current-xp", Integer.toString(playerExperience)
            )));
            return;
        }

        double price = xpBottleService.calculatePrice(requestedExperience, bottles);
        if (price > 0.0D) {
            VaultEconomyService economy = xpBottleService.economyService();
            if (!economy.isAvailable()) {
                player.sendMessage(plugin.language().component("xpbottle.command.economy-unavailable"));
                return;
            }

            if (!economy.has(player, price)) {
                player.sendMessage(plugin.language().component("xpbottle.command.not-enough-money", Map.of(
                        "money", economy.format(price)
                )));
                return;
            }

            VaultEconomyService.EconomyWithdrawal withdrawal = economy.withdraw(player, price);
            if (!withdrawal.success()) {
                player.sendMessage(plugin.language().component("xpbottle.command.payment-failed", Map.of(
                        "error", withdrawal.errorMessage() == null ? "unknown" : withdrawal.errorMessage()
                )));
                return;
            }
        }

        if (!xpBottleService.removeExperience(player, totalRequestedExperience)) {
            player.sendMessage(plugin.language().component("xpbottle.command.not-enough-xp", Map.of(
                    "required-xp", Integer.toString(totalRequestedExperience),
                    "current-xp", Integer.toString(MinecraftExperience.getTotalExperience(player))
            )));
            return;
        }

        int remaining = hand.getAmount() - bottles;
        if (remaining <= 0) {
            player.getInventory().setItem(EquipmentSlot.HAND, null);
        } else {
            hand.setAmount(remaining);
            player.getInventory().setItem(EquipmentSlot.HAND, hand);
        }

        xpBottleService.giveOrDrop(player, xpBottleService.createBottleItem(storedExperience, bottles));

        String formattedPrice = xpBottleService.economyService().format(price);
		player.sendMessage(plugin.language().component("xpbottle.command.success", Map.of(
				"requested-xp", Integer.toString(requestedExperience),
				"stored-xp", Integer.toString(storedExperience),
				"required-xp", Integer.toString(requiredExperiencePerBottle),
				"total-requested-xp", Integer.toString(totalRequestedExperience),
				"total-stored-xp", Integer.toString(storedExperience * bottles),
				"bottles", Integer.toString(bottles),
				"money", formattedPrice,
				"loss-rate", String.format(java.util.Locale.ROOT, "%.2f", xpBottleService.experienceLossRate() * 100.0D)
		)));
    }

    @Override
    public String permission() {
        return "enchantstack.xpbottle";
    }
}
