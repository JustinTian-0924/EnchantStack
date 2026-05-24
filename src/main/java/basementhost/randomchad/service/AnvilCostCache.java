package basementhost.randomchad.service;

import basementhost.randomchad.model.CostBreakdown;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AnvilCostCache {

    private final Map<UUID, CachedAnvilCost> costs = new ConcurrentHashMap<>();

    public void put(Player player, CostBreakdown cost) {
        if (player == null || cost == null) {
            return;
        }

        costs.put(player.getUniqueId(), new CachedAnvilCost(
                cost.finalCost(),
                cost.originalFinalCost(),
                cost.rawExperienceCost(),
                cost.originalRawExperienceCost(),
                cost.anvilDiscountApplied(),
                cost.anvilDiscountSource(),
                cost.anvilDiscountTraitValue(),
                cost.anvilDiscountPercent(),
                System.currentTimeMillis()
        ));
    }

    public CachedAnvilCost get(Player player) {
        if (player == null) {
            return null;
        }

        CachedAnvilCost cached = costs.get(player.getUniqueId());
        if (cached == null) {
            return null;
        }

        // Avoid using stale costs from an old anvil interaction.
        if (System.currentTimeMillis() - cached.createdAtMillis() > 30_000L) {
            costs.remove(player.getUniqueId());
            return null;
        }

        return cached;
    }

    public void remove(Player player) {
        if (player != null) {
            costs.remove(player.getUniqueId());
        }
    }

    public void clear() {
        costs.clear();
    }

    public record CachedAnvilCost(
            int levelCost,
            int originalLevelCost,
            int rawExperienceCost,
            int originalRawExperienceCost,
            boolean discountApplied,
            String discountSource,
            double discountTraitValue,
            double discountPercent,
            long createdAtMillis
    ) {
    }
}
