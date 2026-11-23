package basementhost.randomchad.listener;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.integration.AuraSkillsEnchantingXpIntegration;
import basementhost.randomchad.service.AnvilCostCache;
import basementhost.randomchad.util.ItemEnchantments;
import basementhost.randomchad.util.MinecraftExperience;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

public final class AuraSkillsEnchantingXpListener implements Listener {

    private static final int ANVIL_RESULT_RAW_SLOT = 2;

    private final EnchantStackPlugin plugin;
    private final AuraSkillsEnchantingXpIntegration auraSkillsXpIntegration;

    public AuraSkillsEnchantingXpListener(EnchantStackPlugin plugin) {
        this.plugin = plugin;
        this.auraSkillsXpIntegration = new AuraSkillsEnchantingXpIntegration(plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnvilResultTake(InventoryClickEvent event) {
        if (!enchantingXpEnabled()) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        if (!(event.getView() instanceof AnvilView view)) {
            return;
        }

        if (event.getRawSlot() != ANVIL_RESULT_RAW_SLOT) {
            return;
        }

        if (!isResultTakeAction(event.getAction())) {
            return;
        }

        ItemStack currentResult = event.getCurrentItem();
        if (ItemEnchantments.isEmpty(currentResult)) {
            return;
        }

        AnvilCostCache.CachedAnvilCost cachedCost = plugin.anvilCostCache().get(player, view);
        if (cachedCost != null && cachedCost.rawPayment()) {
            // Raw payments grant skill XP only when the anvil consumes the input.
            return;
        }

        int viewCostLevels = Math.max(0, view.getRepairCost());
        if (viewCostLevels <= 0 || viewCostLevels < minimumRepairCost()) {
            return;
        }

        int levelCost = cachedCost != null && cachedCost.levelCost() == viewCostLevels
                ? cachedCost.levelCost()
                : viewCostLevels;
        int rawExperienceCost = cachedCost != null && cachedCost.levelCost() == viewCostLevels
                ? cachedCost.rawExperienceCost()
                : MinecraftExperience.totalExperienceAtLevel(viewCostLevels);

        int beforeTotalExperience = MinecraftExperience.getTotalExperience(player);

        plugin.getServer().getScheduler().runTask(plugin, () -> grantAfterSuccessfulAnvilTake(
                player,
                beforeTotalExperience,
                levelCost,
                rawExperienceCost
        ));
    }

    public void scheduleGrantAfterRawPayment(Player player, AnvilCostCache.CachedAnvilCost cost) {
        if (enchantingXpEnabled() && cost.levelCost() >= minimumRepairCost()) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline() && enchantingXpEnabled()) {
                    grantEnchantingXp(player, cost.levelCost(), cost.rawExperienceCost());
                }
            });
        }
    }

    private boolean enchantingXpEnabled() {
        return plugin.getConfig().getBoolean("integrations.auraskills.enabled", true)
                && plugin.getConfig().getBoolean("integrations.auraskills.enchanting-xp.enabled", true);
    }

    private int minimumRepairCost() {
        return Math.max(0, plugin.getConfig().getInt(
                "integrations.auraskills.enchanting-xp.minimum-repair-cost", 40
        ));
    }

    private boolean isResultTakeAction(InventoryAction action) {
        return switch (action) {
            case PICKUP_ALL,
                 PICKUP_SOME,
                 PICKUP_HALF,
                 PICKUP_ONE,
                 MOVE_TO_OTHER_INVENTORY,
                 HOTBAR_SWAP -> true;
            default -> false;
        };
    }

    private void grantAfterSuccessfulAnvilTake(
            Player player,
            int beforeTotalExperience,
            int levelCost,
            int rawExperienceCost
    ) {
        if (!player.isOnline()) {
            return;
        }

        int afterTotalExperience = MinecraftExperience.getTotalExperience(player);

        // If no XP/level changed, the click probably failed, such as full-inventory shift-click
        // or another plugin denying the result. Avoid giving AuraSkills XP for failed takes.
        if (afterTotalExperience >= beforeTotalExperience) {
            return;
        }

        grantEnchantingXp(player, levelCost, rawExperienceCost);
    }

    private void grantEnchantingXp(Player player, int levelCost, int rawExperienceCost) {
        double amount = calculateAuraSkillsXp(levelCost, rawExperienceCost);
        if (amount <= 0.0D) {
            return;
        }

        boolean useRawApi = plugin.getConfig().getBoolean(
                "integrations.auraskills.enchanting-xp.use-raw-api",
                false
        );

        boolean granted = auraSkillsXpIntegration.grantEnchantingXp(player, amount, useRawApi);

        if (plugin.getConfig().getBoolean("debug.enabled", false)
                && plugin.getConfig().getBoolean("integrations.auraskills.enchanting-xp.debug", false)) {
            plugin.getLogger().info("[EnchantStack Debug] AuraSkills enchanting XP grant:"
                    + " player=" + player.getName()
                    + ", amount=" + amount
                    + ", rawApi=" + useRawApi
                    + ", levelCost=" + levelCost
                    + ", rawExperienceCost=" + rawExperienceCost
                    + ", granted=" + granted);
        }
    }

    private double calculateAuraSkillsXp(int levelCost, int rawExperienceCost) {
        String mode = plugin.getConfig().getString(
                "integrations.auraskills.enchanting-xp.amount-mode",
                "level-cost"
        );
        String normalizedMode = mode == null ? "level-cost" : mode.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');

        double base = plugin.getConfig().getDouble("integrations.auraskills.enchanting-xp.base", 0.0D);
        double multiplier = plugin.getConfig().getDouble("integrations.auraskills.enchanting-xp.multiplier", 1.0D);

        double sourceValue = switch (normalizedMode) {
            case "raw-experience-cost", "raw-xp-cost", "experience-cost" -> rawExperienceCost;
            case "fixed" -> 1.0D;
            default -> levelCost;
        };

        double amount = base + sourceValue * multiplier;

        double minimum = plugin.getConfig().getDouble("integrations.auraskills.enchanting-xp.minimum", 0.0D);
        double maximum = plugin.getConfig().getDouble("integrations.auraskills.enchanting-xp.maximum", -1.0D);

        if (amount > 0.0D) {
            amount = Math.max(minimum, amount);
        }

        if (maximum >= 0.0D) {
            amount = Math.min(maximum, amount);
        }

        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            return 0.0D;
        }

        return Math.max(0.0D, amount);
    }
}
