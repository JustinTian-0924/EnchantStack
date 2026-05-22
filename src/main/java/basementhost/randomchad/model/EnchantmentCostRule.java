package basementhost.randomchad.model;

import org.bukkit.NamespacedKey;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class EnchantmentCostRule {

    private final NamespacedKey enchantmentKey;
    private final String use;
    private final int maxLevel;
    private final Map<Integer, LevelCost> levelCosts;

    public EnchantmentCostRule(
            NamespacedKey enchantmentKey,
            String use,
            int maxLevel,
            Map<Integer, LevelCost> levelCosts
    ) {
        this.enchantmentKey = enchantmentKey;
        this.use = normalizeUse(use);
        this.maxLevel = Math.max(1, maxLevel);
        this.levelCosts = Collections.unmodifiableMap(new HashMap<>(levelCosts));
    }

    public NamespacedKey enchantmentKey() {
        return enchantmentKey;
    }

    public String use() {
        return use;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public Map<Integer, LevelCost> levelCosts() {
        return levelCosts;
    }

    public LevelCost costForLevel(int level) {
        int safeLevel = Math.max(1, level);
        LevelCost exact = levelCosts.get(safeLevel);
        if (exact != null) {
            return exact;
        }

        // Graceful fallback for partially written configs: use the closest lower level.
        LevelCost closestLower = null;
        int closestLevel = 0;
        for (Map.Entry<Integer, LevelCost> entry : levelCosts.entrySet()) {
            int configuredLevel = entry.getKey();
            if (configuredLevel <= safeLevel && configuredLevel > closestLevel) {
                closestLevel = configuredLevel;
                closestLower = entry.getValue();
            }
        }

        if (closestLower != null) {
            return closestLower;
        }

        return new LevelCost(0, 0);
    }

    public CostParts costPartsForLevel(int level) {
        LevelCost cost = costForLevel(level);
        return switch (use) {
            case "experience" -> new CostParts(0, cost.experience());
            case "both" -> new CostParts(cost.level(), cost.experience());
            case "level" -> new CostParts(cost.level(), 0);
            default -> new CostParts(cost.level(), 0);
        };
    }

    private String normalizeUse(String rawUse) {
        if (rawUse == null) {
            return "level";
        }

        String normalized = rawUse.trim().toLowerCase(Locale.ROOT).replace('_', '-');

        if (normalized.equals("level") || normalized.equals("levels")) {
            return "level";
        }

        if (normalized.equals("experience")
                || normalized.equals("exp")
                || normalized.equals("xp")
                || normalized.equals("raw-experience")
                || normalized.equals("experience-points")) {
            return "experience";
        }

        if (normalized.equals("both")
                || normalized.equals("level-and-experience")
                || normalized.equals("levels-and-experience")
                || normalized.equals("level+experience")
                || normalized.equals("levels+experience")) {
            return "both";
        }

        return "level";
    }

    public record LevelCost(int level, int experience) {
        public LevelCost {
            level = Math.max(0, level);
            experience = Math.max(0, experience);
        }
    }

    public record CostParts(int levelCost, int experienceCost) {
        public CostParts {
            levelCost = Math.max(0, levelCost);
            experienceCost = Math.max(0, experienceCost);
        }
    }
}
