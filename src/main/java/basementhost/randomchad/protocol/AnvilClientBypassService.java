package basementhost.randomchad.protocol;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maintains the temporary client-side instant-build flag used to bypass the
 * vanilla anvil "Too Expensive" restriction. The actual packet is sent by the
 * selected packet provider.
 */
public final class AnvilClientBypassService implements Listener {

    private final EnchantStackPlugin plugin;
    private final AnvilPacketProvider packetProvider;
    private final Set<UUID> spoofedPlayers = ConcurrentHashMap.newKeySet();

    public AnvilClientBypassService(
            EnchantStackPlugin plugin,
            AnvilPacketProvider packetProvider
    ) {
        this.plugin = plugin;
        this.packetProvider = packetProvider;
    }

    public void update(Player player, int realCost, boolean hasAnvilResult) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled() || !settings.protocolClientBypassEnabled()) {
            reset(player);
            return;
        }

        if (player.getGameMode() == GameMode.CREATIVE) {
            spoofedPlayers.remove(player.getUniqueId());
            return;
        }

        boolean shouldBypass = hasAnvilResult
                && realCost >= settings.protocolClientBypassThreshold();

        if (shouldBypass) {
            if (spoofedPlayers.add(player.getUniqueId())) {
                packetProvider.sendInstantBuild(player, true);
            }
            return;
        }

        reset(player);
    }

    public void reset(Player player) {
        if (player == null || !spoofedPlayers.remove(player.getUniqueId())) {
            return;
        }

        if (player.getGameMode() != GameMode.CREATIVE && player.isOnline()) {
            packetProvider.sendInstantBuild(player, false);
        }
    }

    public void resetAllOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            reset(player);
        }

        spoofedPlayers.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getType() == InventoryType.ANVIL
                && event.getPlayer() instanceof Player player) {
            reset(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        spoofedPlayers.remove(event.getPlayer().getUniqueId());
    }
}
