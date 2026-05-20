package basementhost.randomchad.listener;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.util.ItemEnchantments;
import basementhost.randomchad.util.MinecraftExperience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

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

        int rawExperienceCost = MinecraftExperience.totalExperienceAtLevel(anvilCostLevels);
        int beforeTotalExperience = MinecraftExperience.getTotalExperience(player);

        plugin.getServer().getScheduler().runTask(plugin, () -> applyRawExperiencePayment(
                player,
                beforeTotalExperience,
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
            int anvilCostLevels,
            int rawExperienceCost
    ) {
        if (!player.isOnline()) {
            return;
        }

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
            return;
        }

        MinecraftExperience.LevelProgress afterProgress = MinecraftExperience.fromTotalExperience(desiredTotalExperience);
        String rawMessage = settings.rawExperiencePaymentMessage()
                .replace("{cost}", Integer.toString(anvilCostLevels))
                .replace("{xp-cost}", Integer.toString(rawExperienceCost))
                .replace("{before-total-xp}", Integer.toString(beforeTotalExperience))
                .replace("{after-total-xp}", Integer.toString(desiredTotalExperience))
                .replace("{before-level}", Integer.toString(MinecraftExperience.fromTotalExperience(beforeTotalExperience).level()))
                .replace("{after-level}", Integer.toString(afterProgress.level()))
                .replace("{after-level-exp}", Integer.toString(afterProgress.experienceIntoLevel()))
                .replace("{after-level-next-exp}", Integer.toString(afterProgress.experienceToNextLevel()));

        Component message = LegacyComponentSerializer.legacyAmpersand().deserialize(rawMessage);
        player.sendMessage(message);
    }
}
