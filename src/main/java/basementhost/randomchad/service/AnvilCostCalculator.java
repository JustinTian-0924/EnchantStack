package basementhost.randomchad.service;

import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.CostBreakdown;
import basementhost.randomchad.model.MergeChange;
import basementhost.randomchad.model.MergeResult;

public final class AnvilCostCalculator {

    private final EnchantStackSettings settings;

    public AnvilCostCalculator(EnchantStackSettings settings) {
        this.settings = settings;
    }

    public CostBreakdown calculate(
            int vanillaViewCost,
            int fallbackAddedLevels,
            int operations,
            MergeResult mergeResult
    ) {
        int storedPenalty = calculateStoredPenalty(operations);
        int enchantmentCost = calculateEnchantmentCost(fallbackAddedLevels, mergeResult);

        long baseCost = settings.costBase();

        if (settings.useVanillaCostWhenHigher()) {
            baseCost = Math.max(baseCost, Math.max(0, vanillaViewCost));
        }

        long rawCost = baseCost + storedPenalty + enchantmentCost;

        int finalCost = clampPositive(rawCost);
        int maxRepairCostHint = Math.max(settings.maximumRepairCost(), finalCost);

        return new CostBreakdown(finalCost, storedPenalty, enchantmentCost, maxRepairCostHint);
    }

    public int calculateStoredPenalty(int operations) {
        long value = (long) settings.penaltyMultiplier() * Math.max(0, operations)
                + settings.penaltyOffset();

        if (value < 0) {
            return 0;
        }

        return (int) Math.min(value, Integer.MAX_VALUE);
    }

    public int calculateChangeCost(MergeChange change) {
        int addedLevels = Math.max(0, change.addedLevels());
        int baseEnchantCost = Math.max(0, settings.costPerAppliedEnchant())
                + Math.max(0, settings.costPerAddedLevel()) * addedLevels;

        if (baseEnchantCost <= 0) {
            return 0;
        }

        double multiplier = settings.costMultiplier(change.enchantmentKey());
        double multiplied = baseEnchantCost * multiplier;

        if (multiplied <= 0.0D) {
            return 0;
        }

        return clampNonNegative((long) Math.ceil(multiplied));
    }

    private int calculateEnchantmentCost(int fallbackAddedLevels, MergeResult mergeResult) {
        long total = 0L;

        if (!mergeResult.changes().isEmpty()) {
            for (MergeChange change : mergeResult.changes()) {
                total += calculateChangeCost(change);
            }
            return clampNonNegative(total);
        }

        long fallbackCost = (long) settings.costPerAddedLevel() * Math.max(0, fallbackAddedLevels)
                + (long) settings.costPerAppliedEnchant() * Math.max(0, mergeResult.appliedEnchantments());

        return clampNonNegative(fallbackCost);
    }

    private int clampPositive(long value) {
        if (value < 1) {
            return 1;
        }

        return (int) Math.min(value, Integer.MAX_VALUE - 1L);
    }

    private int clampNonNegative(long value) {
        if (value < 0) {
            return 0;
        }

        return (int) Math.min(value, Integer.MAX_VALUE - 1L);
    }
}
