package basementhost.randomchad.service;

import basementhost.randomchad.util.ItemEnchantments;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.persistence.PersistentDataType;

public final class OperationTracker {

    private final NamespacedKey operationCountKey;

    public OperationTracker(NamespacedKey operationCountKey) {
        this.operationCountKey = operationCountKey;
    }

    public int readOperationCount(ItemStack item) {
        if (ItemEnchantments.isEmpty(item) || !item.hasItemMeta()) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        Integer stored = meta.getPersistentDataContainer().get(
                operationCountKey,
                PersistentDataType.INTEGER
        );

        if (stored != null) {
            return Math.max(0, stored);
        }

        // Compatibility for items that already have vanilla anvil penalties.
        if (meta instanceof Repairable repairable && repairable.hasRepairCost()) {
            return inferVanillaOperationCount(repairable.getRepairCost());
        }

        return 0;
    }

    public void writeOperationPenalty(ItemStack item, int operations, int storedPenalty) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        meta.getPersistentDataContainer().set(
                operationCountKey,
                PersistentDataType.INTEGER,
                Math.max(0, operations)
        );

        if (meta instanceof Repairable repairable) {
            repairable.setRepairCost(Math.max(0, storedPenalty));
        }

        item.setItemMeta(meta);
    }

    private int inferVanillaOperationCount(int vanillaPenalty) {
        if (vanillaPenalty <= 0) {
            return 0;
        }

        // Vanilla prior-work penalty is approximately 2^n - 1, so n = log2(penalty + 1).
        double n = Math.log(vanillaPenalty + 1.0) / Math.log(2.0);
        return Math.max(0, (int) Math.round(n));
    }
}
