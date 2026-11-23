package basementhost.randomchad.util;

import org.bukkit.entity.Player;

public final class MinecraftExperience {

    private MinecraftExperience() {
    }

    public static int totalExperienceAtLevel(int level) {
        int safeLevel = Math.max(0, level);

        if (safeLevel <= 16) {
            return safeLevel * safeLevel + 6 * safeLevel;
        }

        if (safeLevel <= 31) {
            return (int) Math.floor(2.5D * safeLevel * safeLevel - 40.5D * safeLevel + 360.0D);
        }

        return (int) Math.floor(4.5D * safeLevel * safeLevel - 162.5D * safeLevel + 2220.0D);
    }

    public static int experienceToNextLevel(int level) {
        int safeLevel = Math.max(0, level);

        if (safeLevel >= 30) {
            return 9 * safeLevel - 158;
        }

        if (safeLevel >= 15) {
            return 5 * safeLevel - 38;
        }

        return 2 * safeLevel + 7;
    }

    public static int getTotalExperience(Player player) {
        return totalExperienceAtProgress(player.getLevel(), player.getExp());
    }

    public static int totalExperienceAtProgress(int level, float expProgress) {
        int base = totalExperienceAtLevel(level);
        int progress = Math.round(expProgress * experienceToNextLevel(level));
        long total = (long) base + Math.max(0, progress);
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    public static int levelsForRawCost(int currentLevel, int totalExperience, int cost) {
        if (totalExperience >= cost) {
            return Math.max(0, currentLevel - fromTotalExperience(totalExperience - cost).level());
        }

        // When XP is short, show the first whole level that holds enough XP from zero.
        LevelProgress required = fromTotalExperience(cost);
        return required.level() + (required.experienceIntoLevel() > 0 ? 1 : 0);
    }

    public static LevelProgress fromTotalExperience(int totalExperience) {
        int safeTotal = Math.max(0, totalExperience);

        int low = 0;
        int high = 1;

        while (high < 1_000_000 && totalExperienceAtLevel(high) <= safeTotal) {
            high *= 2;
        }

        high = Math.min(high, 1_000_000);

        while (low + 1 < high) {
            int mid = low + (high - low) / 2;
            if (totalExperienceAtLevel(mid) <= safeTotal) {
                low = mid;
            } else {
                high = mid;
            }
        }

        int level = low;
        int levelBase = totalExperienceAtLevel(level);
        int intoLevel = Math.max(0, safeTotal - levelBase);
        int nextLevel = Math.max(1, experienceToNextLevel(level));
        float progress = Math.min(1.0F, Math.max(0.0F, intoLevel / (float) nextLevel));

        return new LevelProgress(safeTotal, level, intoLevel, nextLevel, progress);
    }

    public static void setTotalExperience(Player player, int totalExperience) {
        LevelProgress progress = fromTotalExperience(totalExperience);

        // Reset all three Bukkit experience fields first, then apply a consistent state.
        player.setExp(0.0F);
        player.setLevel(0);
        player.setTotalExperience(0);

        player.setLevel(progress.level());
        player.setExp(progress.progress());
        player.setTotalExperience(progress.totalExperience());
    }

    public record LevelProgress(
            int totalExperience,
            int level,
            int experienceIntoLevel,
            int experienceToNextLevel,
            float progress
    ) {
    }
}
