package basementhost.randomchad.listener;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.service.AnvilCostCache;
import basementhost.randomchad.util.ItemEnchantments;
import basementhost.randomchad.util.MinecraftExperience;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AnvilExperiencePaymentListener implements Listener {

    private static final int ANVIL_RESULT_RAW_SLOT = 2;

    private final EnchantStackPlugin plugin;
    private final AuraSkillsEnchantingXpListener auraSkills;
    private final Map<UUID, PendingPayment> pendingPayments = new HashMap<>();

    public AnvilExperiencePaymentListener(EnchantStackPlugin plugin, AuraSkillsEnchantingXpListener auraSkills) {
        this.plugin = plugin;
        this.auraSkills = auraSkills;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvilResultTake(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        pendingPayments.remove(player.getUniqueId());
        if (event.isCancelled() || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        if (!(event.getView() instanceof AnvilView view)) {
            return;
        }

        AnvilCostCache.CachedAnvilCost cost = plugin.anvilCostCache().get(player, view);
        if (cost == null || !cost.rawPayment()) {
            return;
        }

        ItemStack currentResult = view.getTopInventory().getResult();
        if (ItemEnchantments.isEmpty(currentResult)) {
            return;
        }

        // Double-click can collect matching stacks from slots other than the one clicked.
        // Keep a priced result in the anvil until the player takes it directly.
        if (event.getClick() == ClickType.DOUBLE_CLICK) {
            if (event.getCursor().isSimilar(currentResult)) {
                event.setCancelled(true);
            }
            return;
        }

        if (event.getRawSlot() != ANVIL_RESULT_RAW_SLOT) {
            return;
        }

        if (!cost.result().equals(currentResult)) {
            // Another listener replaced the result after we priced it.
            event.setCancelled(true);
            return;
        }

        int beforeLevel = player.getLevel();
        int balance = MinecraftExperience.getTotalExperience(player);
        int xpCost = cost.rawExperienceCost();
        if (balance < xpCost) {
            event.setCancelled(true);
            return;
        }

        int previewLevels = MinecraftExperience.levelsForRawCost(beforeLevel, balance, xpCost);
        int expectedAfterVanilla = MinecraftExperience.totalExperienceAtProgress(
                beforeLevel - previewLevels, player.getExp()
        );
        // Paper keeps the progress fraction when it subtracts whole levels. Record the difference
        // so after the take we can correct the charge without replacing other XP changes.
        int correction = (balance - xpCost) - expectedAfterVanilla;
        pendingPayments.put(player.getUniqueId(), new PendingPayment(event, cost, beforeLevel, balance, correction));
        view.setRepairCost(previewLevels);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInputsConsumed(PrepareAnvilEvent event) {
        if (!(event.getView().getPlayer() instanceof Player player)
                || !ItemEnchantments.isEmpty(event.getInventory().getItem(0))) {
            return;
        }

        PendingPayment pending = pendingPayments.remove(player.getUniqueId());
        if (pending == null || pending.cost().view() != event.getView() || pending.click().isCancelled()) {
            return;
        }

        // Taking the result clears the left input synchronously. A failed click leaves it in place.
        AnvilCostCache.CachedAnvilCost cost = pending.cost();
        applyRawExperiencePayment(player, pending);
        auraSkills.scheduleGrantAfterRawPayment(player, cost);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        pendingPayments.remove(event.getWhoClicked().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryClose(InventoryCloseEvent event) {
        pendingPayments.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onTickEnd(ServerTickEndEvent event) {
        pendingPayments.clear();
    }

    private void applyRawExperiencePayment(Player player, PendingPayment pending) {
        int currentXp = MinecraftExperience.getTotalExperience(player);
        int afterXp = Math.clamp((long) currentXp + pending.correction(), 0, Integer.MAX_VALUE);
        if (pending.cost().rawExperienceCost() > 0) {
            MinecraftExperience.setTotalExperience(player, afterXp);
        }

        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.rawExperiencePaymentMessageEnabled()) {
            return;
        }

        MinecraftExperience.LevelProgress afterProgress = MinecraftExperience.fromTotalExperience(afterXp);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("cost", Integer.toString(Math.max(0, pending.beforeLevel() - afterProgress.level())));
        placeholders.put("xp-cost", Integer.toString(pending.cost().rawExperienceCost()));
        placeholders.put("before-total-xp", Integer.toString(pending.beforeXp()));
        placeholders.put("after-total-xp", Integer.toString(afterXp));
        placeholders.put("before-level", Integer.toString(pending.beforeLevel()));
        placeholders.put("before-level-from-xp", Integer.toString(MinecraftExperience.fromTotalExperience(pending.beforeXp()).level()));
        placeholders.put("after-level", Integer.toString(afterProgress.level()));
        placeholders.put("after-level-exp", Integer.toString(afterProgress.experienceIntoLevel()));
        placeholders.put("after-level-next-exp", Integer.toString(afterProgress.experienceToNextLevel()));

        Component message = plugin.language().component("payment.raw-experience.paid", placeholders);
        player.sendMessage(message);
    }

    private record PendingPayment(InventoryClickEvent click, AnvilCostCache.CachedAnvilCost cost,
                                  int beforeLevel, int beforeXp, int correction) {
    }
}
