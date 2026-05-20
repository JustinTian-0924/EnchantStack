package basementhost.randomchad.model;

import org.bukkit.NamespacedKey;

public final class MergeChange {

    private final NamespacedKey enchantmentKey;
    private final int leftLevel;
    private final int rightLevel;
    private final int resultLevel;
    private final int configuredMaxLevel;

    public MergeChange(
            NamespacedKey enchantmentKey,
            int leftLevel,
            int rightLevel,
            int resultLevel,
            int configuredMaxLevel
    ) {
        this.enchantmentKey = enchantmentKey;
        this.leftLevel = leftLevel;
        this.rightLevel = rightLevel;
        this.resultLevel = resultLevel;
        this.configuredMaxLevel = configuredMaxLevel;
    }

    public NamespacedKey enchantmentKey() {
        return enchantmentKey;
    }

    public int leftLevel() {
        return leftLevel;
    }

    public int rightLevel() {
        return rightLevel;
    }

    public int resultLevel() {
        return resultLevel;
    }

    public int configuredMaxLevel() {
        return configuredMaxLevel;
    }

    public int addedLevels() {
        return Math.max(0, resultLevel - leftLevel);
    }
}
