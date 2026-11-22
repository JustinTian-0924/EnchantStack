package basementhost.randomchad.protocol;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.util.InvulnerabilityUtil;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketContainer;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.inventory.InventoryType;

import java.lang.reflect.InvocationTargetException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ProtocolLibAnvilClientBypassService implements Listener {

    private final EnchantStackPlugin plugin;
    private final Set<UUID> spoofedPlayers = new HashSet<>();

    public ProtocolLibAnvilClientBypassService(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    public void update(Player player, int realCost, boolean hasAnvilResult) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled() || !settings.protocolClientBypassEnabled()) {
            reset(player);
            return;
        }

        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        boolean shouldBypass = hasAnvilResult && realCost >= settings.protocolClientBypassThreshold();
        if (shouldBypass) {
            if (spoofedPlayers.add(player.getUniqueId())) {
                setInstantBuild(player, true);
            }
            return;
        }

        reset(player);
    }

    public void reset(Player player) {
        if (player == null || !spoofedPlayers.remove(player.getUniqueId())) {
            return;
        }

        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        setInstantBuild(player, false);
    }

    public void resetAllOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            reset(player);
        }

        spoofedPlayers.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        if (event.getInventory().getType() == InventoryType.ANVIL) {
            reset(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        spoofedPlayers.remove(event.getPlayer().getUniqueId());
    }

    private void setInstantBuild(Player player, boolean instantBuild) {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.ABILITIES);

        packet.getBooleans().write(0, InvulnerabilityUtil.isInvulnerableToGenericDamage(player));
        packet.getBooleans().write(1, player.isFlying());
        packet.getBooleans().write(2, player.getAllowFlight());
        packet.getBooleans().write(3, instantBuild);
        packet.getFloat().write(0, player.getFlySpeed() / 2.0F);
        packet.getFloat().write(1, player.getWalkSpeed() / 2.0F);

		ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet);
	}
}
