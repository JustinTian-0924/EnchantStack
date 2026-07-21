package basementhost.randomchad.protocol;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps packet listeners from calling Bukkit inventory methods from a network
 * thread. Packet providers only need to query this thread-safe UUID set.
 */
public final class AnvilWindowTracker implements Listener {

    private final Set<UUID> anvilViewers = ConcurrentHashMap.newKeySet();

    public boolean isViewingAnvil(UUID playerId) {
        return playerId != null && anvilViewers.contains(playerId);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getInventory().getType() == InventoryType.ANVIL
                && event.getPlayer() instanceof Player player) {
            anvilViewers.add(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getType() == InventoryType.ANVIL
                && event.getPlayer() instanceof Player player) {
            anvilViewers.remove(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        anvilViewers.remove(event.getPlayer().getUniqueId());
    }

    public void clear() {
        anvilViewers.clear();
    }
}
