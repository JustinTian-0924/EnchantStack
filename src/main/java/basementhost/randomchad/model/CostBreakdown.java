package basementhost.randomchad.model;

public final class CostBreakdown {

    private final int finalCost;
    private final int originalFinalCost;
    private final int storedPenalty;
    private final int enchantmentCost;
    private final int enchantmentLevelCost;
    private final int enchantmentExperienceCost;
    private final int experienceCostAsLevels;
    private final int rawExperienceCost;
    private final int originalRawExperienceCost;
    private final int maximumRepairCostHint;
    private final boolean anvilDiscountApplied;
    private final String anvilDiscountSource;
    private final double anvilDiscountTraitValue;
    private final double anvilDiscountPercent;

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
        this(
                finalCost,
                finalCost,
                storedPenalty,
                enchantmentCost,
                enchantmentLevelCost,
                enchantmentExperienceCost,
                experienceCostAsLevels,
                rawExperienceCost,
                rawExperienceCost,
                maximumRepairCostHint,
                false,
                "none",
                0.0D,
                0.0D
        );
    }

    private CostBreakdown(
            int finalCost,
            int originalFinalCost,
            int storedPenalty,
            int enchantmentCost,
            int enchantmentLevelCost,
            int enchantmentExperienceCost,
            int experienceCostAsLevels,
            int rawExperienceCost,
            int originalRawExperienceCost,
            int maximumRepairCostHint,
            boolean anvilDiscountApplied,
            String anvilDiscountSource,
            double anvilDiscountTraitValue,
            double anvilDiscountPercent
    ) {
        this.finalCost = finalCost;
        this.originalFinalCost = originalFinalCost;
        this.storedPenalty = storedPenalty;
        this.enchantmentCost = enchantmentCost;
        this.enchantmentLevelCost = enchantmentLevelCost;
        this.enchantmentExperienceCost = enchantmentExperienceCost;
        this.experienceCostAsLevels = experienceCostAsLevels;
        this.rawExperienceCost = rawExperienceCost;
        this.originalRawExperienceCost = originalRawExperienceCost;
        this.maximumRepairCostHint = maximumRepairCostHint;
        this.anvilDiscountApplied = anvilDiscountApplied;
        this.anvilDiscountSource = anvilDiscountSource == null ? "none" : anvilDiscountSource;
        this.anvilDiscountTraitValue = anvilDiscountTraitValue;
        this.anvilDiscountPercent = anvilDiscountPercent;
    }

    public CostBreakdown withDiscount(AnvilDiscountResult discount, int maximumRepairCost) {
        if (discount == null || !discount.applied()) {
            return this;
        }

        int discountedFinalCost = Math.max(1, discount.discountedLevelCost());
        int discountedRawExperienceCost = Math.max(0, discount.discountedRawExperienceCost());

        return new CostBreakdown(
                discountedFinalCost,
                this.originalFinalCost,
                this.storedPenalty,
                this.enchantmentCost,
                this.enchantmentLevelCost,
                this.enchantmentExperienceCost,
                this.experienceCostAsLevels,
                discountedRawExperienceCost,
                this.originalRawExperienceCost,
                Math.max(Math.max(1, maximumRepairCost), discountedFinalCost),
                true,
                discount.source(),
                discount.traitValue(),
                discount.discountPercent()
        );
    }

    public int finalCost() {
        return finalCost;
    }

    public int originalFinalCost() {
        return originalFinalCost;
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

    public int originalRawExperienceCost() {
        return originalRawExperienceCost;
    }

    public int maximumRepairCostHint() {
        return maximumRepairCostHint;
    }

    public boolean anvilDiscountApplied() {
        return anvilDiscountApplied;
    }

    public String anvilDiscountSource() {
        return anvilDiscountSource;
    }

    public double anvilDiscountTraitValue() {
        return anvilDiscountTraitValue;
    }

    public double anvilDiscountPercent() {
        return anvilDiscountPercent;
    }
}
