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
        int regularAddedLevels = calculateRegularAddedLevels(change);
        int overVanillaAddedLevels = calculateOverVanillaAddedLevels(change);

        int basePerEnchant = Math.max(0, settings.costPerAppliedEnchant());
        int perLevel = Math.max(0, settings.costPerAddedLevel());

        long regularBaseCost = (long) basePerEnchant + (long) perLevel * regularAddedLevels;
        long overVanillaBaseCost = (long) perLevel * overVanillaAddedLevels;

        double regularMultiplied = regularBaseCost * settings.costMultiplier(change.enchantmentKey());
        double overVanillaMultiplied = overVanillaBaseCost * settings.overVanillaCostMultiplier(change.enchantmentKey());

        double total = regularMultiplied + overVanillaMultiplied;
        if (total <= 0.0D || Double.isNaN(total) || Double.isInfinite(total)) {
            return 0;
        }

        return clampNonNegative((long) Math.ceil(total));
    }

    public int calculateRegularAddedLevels(MergeChange change) {
        int vanillaMax = Math.max(1, change.vanillaMaxLevel());
        int left = Math.max(0, change.leftLevel());
        int result = Math.max(left, change.resultLevel());

        int regularFrom = Math.min(left, vanillaMax);
        int regularTo = Math.min(result, vanillaMax);
        return Math.max(0, regularTo - regularFrom);
    }

    public int calculateOverVanillaAddedLevels(MergeChange change) {
        int vanillaMax = Math.max(1, change.vanillaMaxLevel());
        int left = Math.max(0, change.leftLevel());
        int result = Math.max(left, change.resultLevel());

        return Math.max(0, result - Math.max(left, vanillaMax));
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
