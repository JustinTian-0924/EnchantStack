package basementhost.randomchad.util;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ItemEnchantments {

    private ItemEnchantments() {
    }

    public static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir() || item.getAmount() <= 0;
    }

    public static Map<Enchantment, Integer> readEnchantments(ItemStack item) {
        Map<Enchantment, Integer> result = new HashMap<>();

        if (isEmpty(item) || !item.hasItemMeta()) {
            return result;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return result;
        }

        if (meta instanceof EnchantmentStorageMeta storageMeta) {
            result.putAll(storageMeta.getStoredEnchants());
        } else {
            result.putAll(meta.getEnchants());
        }

        return result;
    }

    public static void setEnchantment(ItemStack item, Enchantment enchantment, int level) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        if (meta instanceof EnchantmentStorageMeta storageMeta) {
            storageMeta.removeStoredEnchant(enchantment);
            storageMeta.addStoredEnchant(enchantment, level, true);
            item.setItemMeta(storageMeta);
            return;
        }

        meta.removeEnchant(enchantment);
        meta.addEnchant(enchantment, level, true);
        item.setItemMeta(meta);
    }

    public static void removeEnchantment(ItemStack item, Enchantment enchantment) {
        if (isEmpty(item) || !item.hasItemMeta()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        if (meta instanceof EnchantmentStorageMeta storageMeta) {
            storageMeta.removeStoredEnchant(enchantment);
            item.setItemMeta(storageMeta);
            return;
        }

        meta.removeEnchant(enchantment);
        item.setItemMeta(meta);
    }

    /**
     * Replaces every enchantment on the target item with the exact enchantment map supplied.
     *
     * This is intentionally stronger than applying individual changes. In PrepareAnvilEvent,
     * event.getResult() may already contain a partial vanilla/Paper enchantment merge. For a
     * custom anvil plugin, that partial result can be wrong: it may have already upgraded an
     * enchantment, or it may have dropped compatible enchantments from the right item.
     *
     * The listener still uses the vanilla result to keep non-enchantment effects such as repair,
     * rename and durability combination, but this method lets EnchantStack fully own the final
     * enchantment list.
     */
    public static boolean replaceEnchantments(ItemStack target, Map<Enchantment, Integer> desiredEnchantments) {
        if (isEmpty(target)) {
            return false;
        }

        ItemMeta meta = target.getItemMeta();
        if (meta == null) {
            return false;
        }

        Map<Enchantment, Integer> before;
        if (meta instanceof EnchantmentStorageMeta storageMeta) {
            before = new HashMap<>(storageMeta.getStoredEnchants());

            Set<Enchantment> existing = new HashSet<>(storageMeta.getStoredEnchants().keySet());
            for (Enchantment enchantment : existing) {
                storageMeta.removeStoredEnchant(enchantment);
            }

            for (Map.Entry<Enchantment, Integer> entry : desiredEnchantments.entrySet()) {
                if (entry.getValue() > 0) {
                    storageMeta.addStoredEnchant(entry.getKey(), entry.getValue(), true);
                }
            }

            target.setItemMeta(storageMeta);
            return !before.equals(readEnchantments(target));
        }

        before = new HashMap<>(meta.getEnchants());

        Set<Enchantment> existing = new HashSet<>(meta.getEnchants().keySet());
        for (Enchantment enchantment : existing) {
            meta.removeEnchant(enchantment);
        }

        for (Map.Entry<Enchantment, Integer> entry : desiredEnchantments.entrySet()) {
            if (entry.getValue() > 0) {
                meta.addEnchant(entry.getKey(), entry.getValue(), true);
            }
        }

        target.setItemMeta(meta);
        return !before.equals(readEnchantments(target));
    }

    public static int countLevelIncrease(ItemStack before, ItemStack after) {
        Map<Enchantment, Integer> beforeEnchantments = readEnchantments(before);
        Map<Enchantment, Integer> afterEnchantments = readEnchantments(after);

        int increase = 0;

        for (Map.Entry<Enchantment, Integer> entry : afterEnchantments.entrySet()) {
            int oldLevel = beforeEnchantments.getOrDefault(entry.getKey(), 0);
            int newLevel = entry.getValue();

            if (newLevel > oldLevel) {
                increase += newLevel - oldLevel;
            }
        }

        return increase;
    }
}
