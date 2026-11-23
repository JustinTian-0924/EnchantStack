package basementhost.randomchad.service;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AnvilCostCache {

    private final Map<UUID, CachedAnvilCost> costs = new HashMap<>();

    public void put(Player player, AnvilView view, ItemStack result, int levelCost, int rawExperienceCost, boolean rawPayment) {
        costs.put(player.getUniqueId(), new CachedAnvilCost(view, result.clone(), levelCost, rawExperienceCost, rawPayment));
    }

    public CachedAnvilCost get(Player player, AnvilView view) {
        CachedAnvilCost cached = costs.get(player.getUniqueId());
        return cached != null && cached.view() == view ? cached : null;
    }

    public void remove(Player player) {
        if (player != null) {
            costs.remove(player.getUniqueId());
        }
    }

    public void clear() {
        costs.clear();
    }

    public Collection<CachedAnvilCost> activeCosts() {
        return new ArrayList<>(costs.values());
    }

    public record CachedAnvilCost(AnvilView view, ItemStack result, int levelCost, int rawExperienceCost, boolean rawPayment) {
    }
}
