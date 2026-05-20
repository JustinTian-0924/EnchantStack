package basementhost.randomchad.model;

public final class CostBreakdown {

    private final int finalCost;
    private final int storedPenalty;
    private final int enchantmentCost;
    private final int maximumRepairCostHint;

    public CostBreakdown(int finalCost, int storedPenalty, int enchantmentCost, int maximumRepairCostHint) {
        this.finalCost = finalCost;
        this.storedPenalty = storedPenalty;
        this.enchantmentCost = enchantmentCost;
        this.maximumRepairCostHint = maximumRepairCostHint;
    }

    public int finalCost() {
        return finalCost;
    }

    public int storedPenalty() {
        return storedPenalty;
    }

    public int enchantmentCost() {
        return enchantmentCost;
    }

    public int maximumRepairCostHint() {
        return maximumRepairCostHint;
    }
}
