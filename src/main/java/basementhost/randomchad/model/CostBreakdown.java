package basementhost.randomchad.model;

public final class CostBreakdown {

    private final int finalCost;
    private final int storedPenalty;
    private final int enchantmentCost;
    private final int enchantmentLevelCost;
    private final int enchantmentExperienceCost;
    private final int experienceCostAsLevels;
    private final int rawExperienceCost;
    private final int maximumRepairCostHint;

    public CostBreakdown(
            int finalCost,
            int storedPenalty,
            int enchantmentCost,
            int enchantmentLevelCost,
            int enchantmentExperienceCost,
            int experienceCostAsLevels,
            int rawExperienceCost,
            int maximumRepairCostHint
    ) {
        this.finalCost = finalCost;
        this.storedPenalty = storedPenalty;
        this.enchantmentCost = enchantmentCost;
        this.enchantmentLevelCost = enchantmentLevelCost;
        this.enchantmentExperienceCost = enchantmentExperienceCost;
        this.experienceCostAsLevels = experienceCostAsLevels;
        this.rawExperienceCost = rawExperienceCost;
        this.maximumRepairCostHint = maximumRepairCostHint;
    }

    public int finalCost() {
        return finalCost;
    }

    public int storedPenalty() {
        return storedPenalty;
    }

    /**
     * Level-form enchantment cost used by the anvil UI.
     * This includes direct level costs plus the level-equivalent of configured experience costs.
     */
    public int enchantmentCost() {
        return enchantmentCost;
    }

    public int enchantmentLevelCost() {
        return enchantmentLevelCost;
    }

    public int enchantmentExperienceCost() {
        return enchantmentExperienceCost;
    }

    public int experienceCostAsLevels() {
        return experienceCostAsLevels;
    }

    /**
     * Exact raw XP cost used by experience-payment.mode: raw-experience.
     */
    public int rawExperienceCost() {
        return rawExperienceCost;
    }

    public int maximumRepairCostHint() {
        return maximumRepairCostHint;
    }
}
