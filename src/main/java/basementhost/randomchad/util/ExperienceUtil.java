package basementhost.randomchad.util;

import org.bukkit.entity.Player;

public final class ExperienceUtil {

	private ExperienceUtil() {
	}

	public static int totalExperienceAtLevel(int level) {
		if (level <= 0) {
			return 0;
		}

		if (level <= 16) {
			return level * level + 6 * level;
		}

		if (level <= 31) {
			return (5 * level * level - 81 * level + 720) / 2;
		}

		return (9 * level * level - 325 * level + 4440) / 2;
	}

	public static int experienceToNextLevel(int level) {
		if (level <= 15) {
			return 2 * level + 7;
		}

		if (level <= 30) {
			return 5 * level - 38;
		}

		return 9 * level - 158;
	}

	public static int getTotalExperience(Player player) {
		int level = player.getLevel();
		int base = totalExperienceAtLevel(level);
		int progress = Math.round(player.getExp() * experienceToNextLevel(level));

		return base + progress;
	}

	public static void setTotalExperience(Player player, int totalExperience) {
		int safeTotal = Math.max(0, totalExperience);

		int level = levelFromTotalExperience(safeTotal);
		int base = totalExperienceAtLevel(level);
		int progressExperience = safeTotal - base;
		int nextLevelExperience = experienceToNextLevel(level);

		float progress = nextLevelExperience <= 0
				? 0.0F
				: Math.min(1.0F, progressExperience / (float) nextLevelExperience);

		player.setLevel(level);
		player.setExp(progress);
		player.setTotalExperience(safeTotal);
	}

	public static int levelFromTotalExperience(int totalExperience) {
		int safeTotal = Math.max(0, totalExperience);

		int low = 0;
		int high = 1;

		while (totalExperienceAtLevel(high) <= safeTotal && high < 1_000_000) {
			high *= 2;
		}

		while (low + 1 < high) {
			int mid = low + (high - low) / 2;

			if (totalExperienceAtLevel(mid) <= safeTotal) {
				low = mid;
			} else {
				high = mid;
			}
		}

		return low;
	}

	public static int experienceIntoCurrentLevel(int totalExperience) {
		int level = levelFromTotalExperience(totalExperience);
		return Math.max(0, totalExperience - totalExperienceAtLevel(level));
	}

	public static int convertLevelCostToExperienceCost(int levelCost) {
		return totalExperienceAtLevel(Math.max(0, levelCost));
	}
}