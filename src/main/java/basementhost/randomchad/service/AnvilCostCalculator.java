package basementhost.randomchad.service;

import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.CostBreakdown;
import basementhost.randomchad.model.EnchantmentCostRule;
import basementhost.randomchad.model.MergeChange;
import basementhost.randomchad.model.MergeResult;
import basementhost.randomchad.util.MinecraftExperience;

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
        EnchantmentCostParts enchantmentCost = calculateEnchantmentCost(fallbackAddedLevels, mergeResult);

        long levelBaseCost = settings.costBase();
        if (settings.useVanillaCostWhenHigher()) {
            levelBaseCost = Math.max(levelBaseCost, Math.max(0, vanillaViewCost));
        }

        long directLevelCost = levelBaseCost + storedPenalty + enchantmentCost.levelCost();
        int safeDirectLevelCost = clampNonNegative(directLevelCost);

        int experienceCostAsLevels = experienceToWholeLevels(enchantmentCost.experienceCost());
        int finalCost = clampPositive((long) safeDirectLevelCost + experienceCostAsLevels);

        int rawExperienceCost = clampNonNegative(
                (long) MinecraftExperience.totalExperienceAtLevel(safeDirectLevelCost)
                        + enchantmentCost.experienceCost()
        );

        int maxRepairCostHint = Math.max(settings.maximumRepairCost(), finalCost);

        return new CostBreakdown(
                finalCost,
                storedPenalty,
                clampNonNegative((long) enchantmentCost.levelCost() + experienceCostAsLevels),
                enchantmentCost.levelCost(),
                enchantmentCost.experienceCost(),
                experienceCostAsLevels,
                rawExperienceCost,
                maxRepairCostHint
        );
    }

    public int calculateStoredPenalty(int operations) {
        long value = (long) settings.penaltyMultiplier() * Math.max(0, operations)
                + settings.penaltyOffset();

        if (value < 0) {
            return 0;
        }

        return (int) Math.min(value, Integer.MAX_VALUE);
    }

    public EnchantmentCostRule.CostParts calculateChangeCostParts(MergeChange change) {
        EnchantmentCostRule rule = settings.enchantmentRule(change.enchantmentKey());
        if (rule == null) {
            // Fallback for enchantments not listed in enchant.yml.
            return new EnchantmentCostRule.CostParts(Math.max(0, change.addedLevels()), 0);
        }

        return rule.costPartsForLevel(change.resultLevel());
    }

    public int calculateChangeCost(MergeChange change) {
        EnchantmentCostRule.CostParts parts = calculateChangeCostParts(change);
        return clampNonNegative((long) parts.levelCost() + experienceToWholeLevels(parts.experienceCost()));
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

    private EnchantmentCostParts calculateEnchantmentCost(int fallbackAddedLevels, MergeResult mergeResult) {
        long levelCost = 0L;
        long experienceCost = 0L;

        if (!mergeResult.changes().isEmpty()) {
            for (MergeChange change : mergeResult.changes()) {
                EnchantmentCostRule.CostParts parts = calculateChangeCostParts(change);
                levelCost += parts.levelCost();
                experienceCost += parts.experienceCost();
            }

            return new EnchantmentCostParts(
                    clampNonNegative(levelCost),
                    clampNonNegative(experienceCost)
            );
        }

        return new EnchantmentCostParts(Math.max(0, fallbackAddedLevels), 0);
    }

    private int experienceToWholeLevels(int experienceCost) {
        if (experienceCost <= 0) {
            return 0;
        }

        return MinecraftExperience.fromTotalExperience(experienceCost).level();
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

    private record EnchantmentCostParts(int levelCost, int experienceCost) {
    }
}
