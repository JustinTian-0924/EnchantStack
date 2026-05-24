package basementhost.randomchad.model;

public final class AnvilDiscountResult {

    private static final AnvilDiscountResult NONE = new AnvilDiscountResult(
            false,
            "none",
            0.0D,
            0.0D,
            0,
            0,
            0,
            0
    );

    private final boolean applied;
    private final String source;
    private final double traitValue;
    private final double discountPercent;
    private final int originalLevelCost;
    private final int discountedLevelCost;
    private final int originalRawExperienceCost;
    private final int discountedRawExperienceCost;

    private AnvilDiscountResult(
            boolean applied,
            String source,
            double traitValue,
            double discountPercent,
            int originalLevelCost,
            int discountedLevelCost,
            int originalRawExperienceCost,
            int discountedRawExperienceCost
    ) {
        this.applied = applied;
        this.source = source == null ? "none" : source;
        this.traitValue = traitValue;
        this.discountPercent = discountPercent;
        this.originalLevelCost = originalLevelCost;
        this.discountedLevelCost = discountedLevelCost;
        this.originalRawExperienceCost = originalRawExperienceCost;
        this.discountedRawExperienceCost = discountedRawExperienceCost;
    }

    public static AnvilDiscountResult none() {
        return NONE;
    }

    public static AnvilDiscountResult applied(
            String source,
            double traitValue,
            double discountPercent,
            int originalLevelCost,
            int discountedLevelCost,
            int originalRawExperienceCost,
            int discountedRawExperienceCost
    ) {
        return new AnvilDiscountResult(
                true,
                source,
                traitValue,
                discountPercent,
                originalLevelCost,
                discountedLevelCost,
                originalRawExperienceCost,
                discountedRawExperienceCost
        );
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

    public int originalLevelCost() {
        return originalLevelCost;
    }

    public int discountedLevelCost() {
        return discountedLevelCost;
    }

    public int originalRawExperienceCost() {
        return originalRawExperienceCost;
    }

    public int discountedRawExperienceCost() {
        return discountedRawExperienceCost;
    }
}
