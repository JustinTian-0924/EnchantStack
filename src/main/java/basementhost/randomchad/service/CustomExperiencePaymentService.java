package basementhost.randomchad.service;

import basementhost.randomchad.util.ExperienceUtil;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CustomExperiencePaymentService implements Listener {

	private static final LegacyComponentSerializer LEGACY =
			LegacyComponentSerializer.legacyAmpersand();

	private final JavaPlugin plugin;
	private final Map<UUID, PendingPayment> pendingPayments = new HashMap<>();
	private final Map<UUID, Long> lastPreviewMessageAt = new HashMap<>();

	public CustomExperiencePaymentService(JavaPlugin plugin) {
		this.plugin = plugin;
	}

	public boolean isExperienceMode() {
		return plugin.getConfig()
				.getString("payment.mode", "levels")
				.equalsIgnoreCase("experience");
	}

	public int getVanillaRepairCostInExperienceMode() {
		return Math.max(
				0,
				plugin.getConfig().getInt("payment.experience-mode.vanilla-repair-cost", 0)
		);
	}

	public void remember(Player player, int levelCost, int displayCost) {
		if (!isExperienceMode()) {
			pendingPayments.remove(player.getUniqueId());
			return;
		}

		if (levelCost <= 0) {
			pendingPayments.remove(player.getUniqueId());
			return;
		}

		int xpCost = ExperienceUtil.convertLevelCostToExperienceCost(levelCost);

		PendingPayment payment = new PendingPayment(levelCost, xpCost, displayCost);
		pendingPayments.put(player.getUniqueId(), payment);

		sendPreviewMessage(player, payment);
	}

	public void forget(Player player) {
		pendingPayments.remove(player.getUniqueId());
		lastPreviewMessageAt.remove(player.getUniqueId());
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onAnvilResultClickCheck(InventoryClickEvent event) {
		if (!isExperienceMode()) {
			return;
		}

		if (!(event.getWhoClicked() instanceof Player player)) {
			return;
		}

		if (event.getView().getTopInventory().getType() != InventoryType.ANVIL) {
			return;
		}

		// 铁砧结果槽 raw slot = 2
		if (event.getRawSlot() != 2) {
			return;
		}

		ItemStack current = event.getCurrentItem();
		if (current == null || current.getType() == Material.AIR) {
			return;
		}

		if (isCreativeFree(player)) {
			return;
		}

		PendingPayment payment = pendingPayments.get(player.getUniqueId());
		if (payment == null) {
			return;
		}

		int playerTotalXp = ExperienceUtil.getTotalExperience(player);

		if (playerTotalXp < payment.xpCost()) {
			event.setCancelled(true);
			sendNotEnoughMessage(player, payment, playerTotalXp);
		}
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onAnvilResultClickCharge(InventoryClickEvent event) {
		if (!isExperienceMode()) {
			return;
		}

		if (!(event.getWhoClicked() instanceof Player player)) {
			return;
		}

		if (event.getView().getTopInventory().getType() != InventoryType.ANVIL) {
			return;
		}

		if (event.getRawSlot() != 2) {
			return;
		}

		ItemStack current = event.getCurrentItem();
		if (current == null || current.getType() == Material.AIR) {
			return;
		}

		if (isCreativeFree(player)) {
			pendingPayments.remove(player.getUniqueId());
			return;
		}

		PendingPayment payment = pendingPayments.remove(player.getUniqueId());
		if (payment == null) {
			return;
		}

		plugin.getServer().getScheduler().runTask(plugin, () -> {
			if (!player.isOnline()) {
				return;
			}

			int before = ExperienceUtil.getTotalExperience(player);
			int after = Math.max(0, before - payment.xpCost());

			ExperienceUtil.setTotalExperience(player, after);
			sendChargedMessage(player, payment, after);
		});
	}

	@EventHandler
	public void onInventoryClose(InventoryCloseEvent event) {
		if (event.getView().getTopInventory().getType() != InventoryType.ANVIL) {
			return;
		}

		if (event.getPlayer() instanceof Player player) {
			forget(player);
		}
	}

	private boolean isCreativeFree(Player player) {
		boolean chargeCreative = plugin.getConfig()
				.getBoolean("payment.experience-mode.charge-creative", false);

		return !chargeCreative && player.getGameMode() == GameMode.CREATIVE;
	}

	private void sendPreviewMessage(Player player, PendingPayment payment) {
		FileConfiguration config = plugin.getConfig();

		if (!config.getBoolean("payment.experience-mode.message.enabled", true)) {
			return;
		}

		long cooldownMillis = Math.max(
				0L,
				config.getLong("payment.experience-mode.message.cooldown-millis", 1500L)
		);

		long now = System.currentTimeMillis();
		long last = lastPreviewMessageAt.getOrDefault(player.getUniqueId(), 0L);

		if (now - last < cooldownMillis) {
			return;
		}

		lastPreviewMessageAt.put(player.getUniqueId(), now);

		String template = config.getString(
				"payment.experience-mode.message.preview",
				"&e[EnchantStack] This operation costs &6{level-cost} levels &7= &6{xp-cost} XP&7."
		);

		send(player, applyPlaceholders(player, template, payment, ExperienceUtil.getTotalExperience(player)));
	}

	private void sendChargedMessage(Player player, PendingPayment payment, int remainingXp) {
		FileConfiguration config = plugin.getConfig();

		if (!config.getBoolean("payment.experience-mode.message.enabled", true)) {
			return;
		}

		String template = config.getString(
				"payment.experience-mode.message.charged",
				"&a[EnchantStack] Charged &6{xp-cost} XP&7."
		);

		send(player, applyPlaceholders(player, template, payment, remainingXp));
	}

	private void sendNotEnoughMessage(Player player, PendingPayment payment, int playerTotalXp) {
		FileConfiguration config = plugin.getConfig();

		if (!config.getBoolean("payment.experience-mode.message.enabled", true)) {
			return;
		}

		String template = config.getString(
				"payment.experience-mode.message.not-enough",
				"&c[EnchantStack] Not enough experience. Required: &6{xp-cost} XP&c, you have: &e{player-xp} XP&c."
		);

		send(player, applyPlaceholders(player, template, payment, playerTotalXp));
	}

	private String applyPlaceholders(
			Player player,
			String template,
			PendingPayment payment,
			int remainingOrCurrentXp
	) {
		int currentXp = ExperienceUtil.getTotalExperience(player);
		int remainingAfterPayment = Math.max(0, currentXp - payment.xpCost());

		int remainingLevel = ExperienceUtil.levelFromTotalExperience(remainingAfterPayment);
		int remainingProgress = ExperienceUtil.experienceIntoCurrentLevel(remainingAfterPayment);
		int requiredMore = Math.max(0, payment.xpCost() - currentXp);

		return template
				.replace("{level-cost}", String.valueOf(payment.levelCost()))
				.replace("{xp-cost}", String.valueOf(payment.xpCost()))
				.replace("{display-cost}", String.valueOf(payment.displayCost()))
				.replace("{player-level}", String.valueOf(player.getLevel()))
				.replace("{player-xp}", String.valueOf(currentXp))
				.replace("{remaining-xp}", String.valueOf(remainingAfterPayment))
				.replace("{remaining-level}", String.valueOf(remainingLevel))
				.replace("{remaining-progress}", String.valueOf(remainingProgress))
				.replace("{required-more}", String.valueOf(requiredMore))
				.replace("{value}", String.valueOf(remainingOrCurrentXp));
	}

	private void send(Player player, String message) {
		player.sendMessage(LEGACY.deserialize(message));
	}

	private record PendingPayment(
			int levelCost,
			int xpCost,
			int displayCost
	) {
	}
}