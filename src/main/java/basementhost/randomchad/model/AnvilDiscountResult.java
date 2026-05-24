package basementhost.randomchad.model;

public final class AnvilDiscountResult {
    private final boolean applied;
    private final String source;
    private final double traitValue;
    private final double discountPercent;
    private final int discountedLevelCost;
    private final int discountedRawExperienceCost;

    private AnvilDiscountResult(
            boolean applied,
            String source,
            double traitValue,
            double discountPercent,
            int discountedLevelCost,
            int discountedRawExperienceCost
    ) {
        this.applied = applied;
        this.source = source == null ? "none" : source;
        this.traitValue = traitValue;
        this.discountPercent = discountPercent;
        this.discountedLevelCost = discountedLevelCost;
        this.discountedRawExperienceCost = discountedRawExperienceCost;
    }

    public static AnvilDiscountResult none(int levelCost, int rawExperienceCost) {
        return new AnvilDiscountResult(false, "none", 0.0D, 0.0D, levelCost, rawExperienceCost);
    }

    public static AnvilDiscountResult applied(
            String source,
            double traitValue,
            double discountPercent,
            int discountedLevelCost,
            int discountedRawExperienceCost
    ) {
        return new AnvilDiscountResult(true, source, traitValue, discountPercent, discountedLevelCost, discountedRawExperienceCost);
    }

    public boolean applied() {
        return applied;
    }

    public String source() {
        return source;
    }

    public double traitValue() {
        return traitValue;
    }

    public double discountPercent() {
        return discountPercent;
    }

    public int discountedLevelCost() {
        return discountedLevelCost;
    }

    public int discountedRawExperienceCost() {
        return discountedRawExperienceCost;
    }
}
