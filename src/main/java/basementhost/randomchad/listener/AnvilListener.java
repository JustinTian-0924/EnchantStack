package basementhost.randomchad.listener;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.display.PlayerAnvilCostDisplayService;
import basementhost.randomchad.integration.AuraSkillsAnvilDiscountIntegration;
import basementhost.randomchad.protocol.AnvilClientBypassService;
import basementhost.randomchad.model.CostBreakdown;
import basementhost.randomchad.model.EnchantmentCostRule;
import basementhost.randomchad.model.MergeResult;
import basementhost.randomchad.service.AnvilCostCalculator;
import basementhost.randomchad.service.EnchantmentMerger;
import basementhost.randomchad.service.OperationTracker;
import basementhost.randomchad.util.ItemEnchantments;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

public final class AnvilListener implements Listener {

    private final EnchantStackPlugin plugin;
    private final OperationTracker operationTracker;
    private final AnvilClientBypassService clientBypassService;
    private final PlayerAnvilCostDisplayService displayService;
    private final AuraSkillsAnvilDiscountIntegration auraSkillsIntegration;

    public AnvilListener(
            EnchantStackPlugin plugin,
            OperationTracker operationTracker,
            AnvilClientBypassService clientBypassService
    ) {
        this.plugin = plugin;
        this.operationTracker = operationTracker;
        this.clientBypassService = clientBypassService;
        this.displayService = new PlayerAnvilCostDisplayService(plugin);
        this.auraSkillsIntegration = new AuraSkillsAnvilDiscountIntegration(plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled()) {
            return;
        }

        AnvilView view = event.getView();

        // Paper API: allow the anvil view to keep enchantments above vanilla max level.
        view.bypassEnchantmentLevelRestriction(true);
        view.setMaximumRepairCost(settings.maximumRepairCost());

        ItemStack left = event.getInventory().getItem(0);
        ItemStack right = event.getInventory().getItem(1);

        if (ItemEnchantments.isEmpty(left) || ItemEnchantments.isEmpty(right)) {
            resetClientBypass(event);
            return;
        }

        ItemStack vanillaResult = event.getResult();
        boolean hasVanillaResult = !ItemEnchantments.isEmpty(vanillaResult);
        boolean supportedEnchantOperation = isSupportedEnchantOperation(left, right);

        if (!hasVanillaResult && !supportedEnchantOperation) {
            resetClientBypass(event);
            return;
        }

        int vanillaViewCost = Math.max(0, view.getRepairCost());

        ItemStack result = hasVanillaResult ? vanillaResult.clone() : left.clone();
        result.setAmount(1);

        MergeResult mergeResult = MergeResult.noChange(result);

        if (supportedEnchantOperation && !ItemEnchantments.readEnchantments(right).isEmpty()) {
            EnchantmentMerger merger = new EnchantmentMerger(settings);
            mergeResult = merger.merge(result, left, right);
            result = mergeResult.item();
        }

        if (!mergeResult.changed() && !hasVanillaResult) {
            resetClientBypass(event);
            return;
        }

        int operations = Math.max(
                operationTracker.readOperationCount(left),
                operationTracker.readOperationCount(right)
        ) + 1;

        int levelIncrease = Math.max(
                mergeResult.addedLevels(),
                ItemEnchantments.countLevelIncrease(left, result)
        );

        AnvilCostCalculator costCalculator = new AnvilCostCalculator(settings);
        CostBreakdown cost = costCalculator.calculate(
                vanillaViewCost,
                levelIncrease,
                operations,
                mergeResult
        );

        if (event.getView().getPlayer() instanceof org.bukkit.entity.Player player) {
            cost = auraSkillsIntegration.apply(player, cost, settings);
        }

        operationTracker.writeOperationPenalty(result, operations, cost.storedPenalty());

        if (supportedEnchantOperation) {
            view.setRepairItemCountCost(1);
        }

        // Important: keep the server-side cost as the real full cost.
        // The active packet provider only spoofs the cost sent to the vanilla client so the UI does not say "Too Expensive".
        view.setRepairCost(cost.finalCost());
        view.setMaximumRepairCost(Math.max(settings.maximumRepairCost(), cost.finalCost()));

        event.setResult(result);

        if (event.getView().getPlayer() instanceof org.bukkit.entity.Player player) {
            clientBypassService.update(player, cost.finalCost(), !ItemEnchantments.isEmpty(result));
            plugin.anvilCostCache().put(player, cost);
        }

        int visibleCost = settings.protocolCostSpoofEnabled()
                ? settings.protocolSpoofedRepairCost()
                : cost.finalCost();

        displayService.showCost(
                event.getView().getPlayer(),
                cost.finalCost(),
                visibleCost,
                cost.rawExperienceCost()
        );

        debug(event, mergeResult, cost, costCalculator, operations, levelIncrease, vanillaViewCost);
    }


    private void resetClientBypass(PrepareAnvilEvent event) {
        if (event.getView().getPlayer() instanceof org.bukkit.entity.Player player) {
            clientBypassService.reset(player);
            plugin.anvilCostCache().remove(player);
        }
    }

    private boolean isSupportedEnchantOperation(ItemStack left, ItemStack right) {
        if (ItemEnchantments.isEmpty(left) || ItemEnchantments.isEmpty(right)) {
            return false;
        }

        boolean leftBook = left.getType() == Material.ENCHANTED_BOOK;
        boolean rightBook = right.getType() == Material.ENCHANTED_BOOK;

        // item + enchanted_book, or enchanted_book + enchanted_book
        if (rightBook) {
            return true;
        }

        // Do not allow enchanted_book + item to extract enchantments from the item.
        if (leftBook) {
            return false;
        }

        // item + same item
        return left.getType() == right.getType();
    }

    private void debug(
            PrepareAnvilEvent event,
            MergeResult mergeResult,
            CostBreakdown cost,
            AnvilCostCalculator costCalculator,
            int operations,
            int levelIncrease,
            int vanillaViewCost
    ) {
        EnchantStackSettings settings = plugin.settings();
        if (!settings.debugEnabled()) {
            return;
        }

        String summary = "[EnchantStack Debug] "
                + "vanillaCost=" + vanillaViewCost
                + ", operations=" + operations
                + ", storedPenalty=" + cost.storedPenalty()
                + ", levelIncrease=" + levelIncrease
                + ", appliedEnchantments=" + mergeResult.appliedEnchantments()
                + ", enchantmentCost=" + cost.enchantmentCost()
                + ", enchantmentLevelCost=" + cost.enchantmentLevelCost()
                + ", enchantmentExperienceCost=" + cost.enchantmentExperienceCost()
                + ", experienceCostAsLevels=" + cost.experienceCostAsLevels()
                + ", rawExperienceCost=" + cost.rawExperienceCost()
                + ", originalRawExperienceCost=" + cost.originalRawExperienceCost()
                + ", finalCost=" + cost.finalCost()
                + ", originalFinalCost=" + cost.originalFinalCost()
                + ", anvilDiscountApplied=" + cost.anvilDiscountApplied()
                + ", anvilDiscountSource=" + cost.anvilDiscountSource()
                + ", anvilDiscountTrait=" + String.format(java.util.Locale.ROOT, "%.4f", cost.anvilDiscountTraitValue())
                + ", anvilDiscountPercent=" + String.format(java.util.Locale.ROOT, "%.2f", cost.anvilDiscountPercent())
                + ", maxRepairCost=" + cost.maximumRepairCostHint();

        plugin.getLogger().info(summary);

        mergeResult.changes().forEach(change -> {
            EnchantmentCostRule rule = settings.enchantmentRule(change.enchantmentKey());
            String ruleUse = rule == null ? "<missing>" : rule.use();

            plugin.getLogger().info(
                    "[EnchantStack Debug] Applied "
                            + change.enchantmentKey()
                            + ": left=" + change.leftLevel()
                            + ", right=" + change.rightLevel()
                            + ", result=" + change.resultLevel()
                            + ", addedLevels=" + change.addedLevels()
                            + ", vanillaMax=" + change.vanillaMaxLevel()
                            + ", ruleUse=" + ruleUse
                            + ", levelCost=" + costCalculator.calculateChangeCostParts(change).levelCost()
                            + ", experienceCost=" + costCalculator.calculateChangeCostParts(change).experienceCost()
                            + ", changeCostAsLevels=" + costCalculator.calculateChangeCost(change)
                            + ", configuredMax=" + change.configuredMaxLevel()
            );
        });

        if (settings.debugLogSkippedEnchantments()) {
            mergeResult.skippedReasons().forEach(reason ->
                    plugin.getLogger().info("[EnchantStack Debug] Skipped " + reason)
            );
        }

        if (settings.debugNotifyPlayer()) {
            HumanEntity player = event.getView().getPlayer();
            player.sendMessage(LegacyComponentSerializer.legacySection().deserialize(
                    "§8[EnchantStack Debug] §7Cost=§f" + cost.finalCost()
                    + " §7Ops=§f" + operations
                    + " §7Penalty=§f" + cost.storedPenalty()
                    + " §7Changed=§f" + mergeResult.changed()));
        }
    }
}
