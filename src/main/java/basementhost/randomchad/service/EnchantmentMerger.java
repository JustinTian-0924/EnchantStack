package basementhost.randomchad.service;

import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.MergeChange;
import basementhost.randomchad.model.MergeResult;
import basementhost.randomchad.util.ItemEnchantments;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EnchantmentMerger {

    private final EnchantStackSettings settings;

    public EnchantmentMerger(EnchantStackSettings settings) {
        this.settings = settings;
    }

    /**
     * Merges enchantments from right into result, using left as the authoritative baseline.
     *
     * Important:
     * PrepareAnvilEvent#getResult() may already contain vanilla/Paper anvil enchantment changes.
     * Therefore, the final enchantment list must be rebuilt deterministically:
     *
     * 1. Keep the vanilla result item itself so repair, rename and durability changes survive.
     * 2. Replace the vanilla result's enchantments with the exact left-side enchantments.
     * 3. Apply compatible right-side enchantments one by one using EnchantStack's rules.
     *
     * This prevents two classes of bugs:
     * - item + book can be upgraded twice because vanilla already changed the result;
     * - item + item can drop compatible right-side enchantments depending on input order.
     */
    public MergeResult merge(ItemStack result, ItemStack left, ItemStack right) {
        Map<Enchantment, Integer> leftEnchantments = ItemEnchantments.readEnchantments(left);
        Map<Enchantment, Integer> sourceEnchantments = ItemEnchantments.readEnchantments(right);
        Map<Enchantment, Integer> finalEnchantments = new HashMap<>(leftEnchantments);

        boolean changed = ItemEnchantments.replaceEnchantments(result, finalEnchantments);
        int addedLevels = 0;
        int appliedEnchantments = 0;

        List<MergeChange> changes = new ArrayList<>();
        List<String> skippedReasons = new ArrayList<>();

        for (Map.Entry<Enchantment, Integer> entry : sourceEnchantments.entrySet()) {
            Enchantment enchantment = entry.getKey();
            int rightLevel = entry.getValue();
            int leftLevel = leftEnchantments.getOrDefault(enchantment, 0);
            int configuredMax = settings.configuredMaxLevel(enchantment);

            if (!canApplyToResult(result, enchantment, leftLevel)) {
                skippedReasons.add(enchantment.getKey()
                        + " because it is incompatible with " + result.getType()
                        + " or conflicts with another enchantment already on the output.");
                continue;
            }

            int candidateLevel = calculateMergedLevel(leftLevel, rightLevel, configuredMax);

            if (candidateLevel <= leftLevel) {
                skippedReasons.add(enchantment.getKey()
                        + " because candidate level " + candidateLevel
                        + " is not higher than left level " + leftLevel
                        + " or has reached max " + configuredMax);
                continue;
            }

            ItemEnchantments.setEnchantment(result, enchantment, candidateLevel);
            finalEnchantments.put(enchantment, candidateLevel);
            changed = true;

            addedLevels += candidateLevel - leftLevel;
            appliedEnchantments++;

            changes.add(new MergeChange(
                    enchantment.getKey(),
                    leftLevel,
                    rightLevel,
                    candidateLevel,
                    configuredMax,
                    enchantment.getMaxLevel()
            ));
        }

        return new MergeResult(
                result,
                changed,
                addedLevels,
                appliedEnchantments,
                changes,
                skippedReasons
        );
    }

    private int calculateMergedLevel(int leftLevel, int rightLevel, int configuredMax) {
        // If the item already has a level above the configured max, preserve it but do not
        // allow this anvil operation to push it even higher.
        if (leftLevel >= configuredMax) {
            return leftLevel;
        }

        int rawLevel;
        if (leftLevel <= 0) {
            rawLevel = rightLevel;
        } else if (leftLevel == rightLevel) {
            rawLevel = leftLevel + 1;
        } else {
            rawLevel = Math.max(leftLevel, rightLevel);
        }

        return Math.min(rawLevel, configuredMax);
    }

    private boolean canApplyToResult(ItemStack result, Enchantment enchantment, int leftLevel) {
        if (result.getType() == Material.ENCHANTED_BOOK) {
            return true;
        }

        if (settings.allowUnsafeItems()) {
            return true;
        }

        ItemMeta meta = result.getItemMeta();
        if (meta == null) {
            return false;
        }

        // Existing enchantments are allowed to upgrade even if they are already above vanilla max level.
        if (leftLevel > 0) {
            return true;
        }

        if (meta.hasConflictingEnchant(enchantment)) {
            return false;
        }

        return enchantment.canEnchantItem(result);
    }
}
