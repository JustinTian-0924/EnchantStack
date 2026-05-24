package basementhost.randomchad.listener;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.util.ItemEnchantments;
import basementhost.randomchad.util.MinecraftExperience;
import basementhost.randomchad.service.AnvilCostCache;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

import java.util.HashMap;
import java.util.Map;

public final class AnvilExperiencePaymentListener implements Listener {

    private static final int ANVIL_RESULT_RAW_SLOT = 2;

    private final EnchantStackPlugin plugin;

    public AnvilExperiencePaymentListener(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnvilResultTake(InventoryClickEvent event) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled() || !settings.rawExperiencePaymentEnabled()) {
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

        int anvilCostLevels = Math.max(0, view.getRepairCost());
        if (anvilCostLevels <= 0) {
            return;
        }

        AnvilCostCache.CachedAnvilCost cachedCost = plugin.anvilCostCache().get(player);
        int rawExperienceCost = cachedCost != null && cachedCost.levelCost() == anvilCostLevels
                ? cachedCost.rawExperienceCost()
                : MinecraftExperience.totalExperienceAtLevel(anvilCostLevels);
        int beforeTotalExperience = MinecraftExperience.getTotalExperience(player);
        int beforeLevel = player.getLevel();

        plugin.getServer().getScheduler().runTask(plugin, () -> applyRawExperiencePayment(
                player,
                beforeTotalExperience,
                beforeLevel,
                anvilCostLevels,
                rawExperienceCost
        ));
    }

    private boolean isResultTakeAction(InventoryAction action) {
        return switch (action) {
            case PICKUP_ALL,
                 PICKUP_SOME,
                 PICKUP_HALF,
                 PICKUP_ONE,
                 MOVE_TO_OTHER_INVENTORY,
                 HOTBAR_MOVE_AND_READD,
                 HOTBAR_SWAP -> true;
            default -> false;
        };
    }

    private void applyRawExperiencePayment(
            Player player,
            int beforeTotalExperience,
            int beforeLevel,
            int anvilCostLevels,
            int rawExperienceCost
    ) {
        if (!player.isOnline()) {
            return;
        }

        AnvilCostCache.CachedAnvilCost cachedCostBeforeRemoval = plugin.anvilCostCache().get(player);

        int afterVanillaTotalExperience = MinecraftExperience.getTotalExperience(player);

        // If vanilla did not actually take any XP/levels, the click probably did not complete.
        // Avoid charging raw XP for failed result clicks, full-inventory shift-clicks, or plugin-denied actions.
        if (afterVanillaTotalExperience >= beforeTotalExperience) {
            return;
        }

        int desiredTotalExperience = Math.max(0, beforeTotalExperience - rawExperienceCost);
        MinecraftExperience.setTotalExperience(player, desiredTotalExperience);

        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.rawExperiencePaymentMessageEnabled()) {
            plugin.anvilCostCache().remove(player);
            return;
        }

        MinecraftExperience.LevelProgress afterProgress = MinecraftExperience.fromTotalExperience(desiredTotalExperience);
        MinecraftExperience.LevelProgress beforeProgress = MinecraftExperience.fromTotalExperience(beforeTotalExperience);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("cost", Integer.toString(anvilCostLevels));
        placeholders.put("xp-cost", Integer.toString(rawExperienceCost));
        placeholders.put("before-total-xp", Integer.toString(beforeTotalExperience));
        placeholders.put("after-total-xp", Integer.toString(desiredTotalExperience));
        placeholders.put("before-level", Integer.toString(beforeLevel));
        placeholders.put("before-level-from-xp", Integer.toString(beforeProgress.level()));
        placeholders.put("after-level", Integer.toString(afterProgress.level()));
        placeholders.put("after-level-exp", Integer.toString(afterProgress.experienceIntoLevel()));
        placeholders.put("after-level-next-exp", Integer.toString(afterProgress.experienceToNextLevel()));

        if (cachedCostBeforeRemoval != null) {
            placeholders.put("original-cost", Integer.toString(cachedCostBeforeRemoval.originalLevelCost()));
            placeholders.put("original-xp-cost", Integer.toString(cachedCostBeforeRemoval.originalRawExperienceCost()));
            placeholders.put("discount-applied", plugin.language().raw(cachedCostBeforeRemoval.discountApplied() ? "general.yes" : "general.no"));
            placeholders.put("discount-source", cachedCostBeforeRemoval.discountSource());
            placeholders.put("discount-trait", String.format(java.util.Locale.ROOT, "%.2f", cachedCostBeforeRemoval.discountTraitValue()));
            placeholders.put("discount-percent", String.format(java.util.Locale.ROOT, "%.2f", cachedCostBeforeRemoval.discountPercent()));
        } else {
            placeholders.put("original-cost", Integer.toString(anvilCostLevels));
            placeholders.put("original-xp-cost", Integer.toString(rawExperienceCost));
            placeholders.put("discount-applied", plugin.language().raw("general.no"));
            placeholders.put("discount-source", "none");
            placeholders.put("discount-trait", "0.00");
            placeholders.put("discount-percent", "0.00");
        }

        Component message = plugin.language().component("payment.raw-experience.paid", placeholders);
        player.sendMessage(message);
        plugin.anvilCostCache().remove(player);
    }
}
