package basementhost.randomchad.protocol.packetevents;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.protocol.AnvilPacketProvider;
import basementhost.randomchad.protocol.AnvilWindowTracker;
import basementhost.randomchad.util.InvulnerabilityUtil;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerAbilities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowProperty;
import org.bukkit.entity.Player;

public final class PacketEventsPacketProvider implements AnvilPacketProvider {

    private static final int ANVIL_REPAIR_COST_PROPERTY_ID = 0;

    private final EnchantStackPlugin plugin;
    private final AnvilWindowTracker windowTracker;

    private PacketListenerCommon listenerHandle;
    private boolean registered;

    public PacketEventsPacketProvider(
            EnchantStackPlugin plugin,
            AnvilWindowTracker windowTracker
    ) {
        this.plugin = plugin;
        this.windowTracker = windowTracker;

        if (PacketEvents.getAPI() == null || !PacketEvents.getAPI().isInitialized()) {
            throw new IllegalStateException("PacketEvents API is not initialized.");
        }
    }

    @Override
    public String name() {
        return "PacketEvents";
    }

    @Override
    public void register() {
        if (registered) {
            return;
        }

        PacketListenerAbstract listener = new PacketListenerAbstract(PacketListenerPriority.NORMAL) {
            @Override
            public void onPacketSend(PacketSendEvent event) {
                rewriteAnvilCostPacket(event);
            }
        };

        listenerHandle = PacketEvents.getAPI()
                .getEventManager()
                .registerListener(listener);
        registered = true;
    }

    @Override
    public void unregister() {
        if (!registered || listenerHandle == null || PacketEvents.getAPI() == null) {
            return;
        }

        PacketEvents.getAPI().getEventManager().unregisterListener(listenerHandle);
        listenerHandle = null;
        registered = false;
    }

    @Override
    public void sendInstantBuild(Player player, boolean instantBuild) {
        WrapperPlayServerPlayerAbilities packet = new WrapperPlayServerPlayerAbilities(
                InvulnerabilityUtil.isInvulnerableToGenericDamage(player),
                player.isFlying(),
                player.getAllowFlight(),
                instantBuild,
                player.getFlySpeed() / 2.0F,
                player.getWalkSpeed() / 2.0F
        );

        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

    private void rewriteAnvilCostPacket(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.WINDOW_PROPERTY) {
            return;
        }

        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled() || !settings.protocolCostSpoofEnabled()) {
            return;
        }

        Object rawPlayer = event.getPlayer();
        if (!(rawPlayer instanceof Player player)
                || !windowTracker.isViewingAnvil(player.getUniqueId())) {
            return;
        }

        WrapperPlayServerWindowProperty packet = new WrapperPlayServerWindowProperty(event);
        if (packet.getId() != ANVIL_REPAIR_COST_PROPERTY_ID) {
            return;
        }

        int realCostSentToClient = packet.getValue();
        if (realCostSentToClient < settings.protocolCostSpoofThreshold()) {
            return;
        }

        int spoofedCost = Math.max(1, Math.min(39, settings.protocolSpoofedRepairCost()));
        packet.setValue(spoofedCost);
        event.markForReEncode(true);

        if (settings.debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] PacketEvents spoofed anvil UI cost for "
                    + player.getName()
                    + ": realClientPacketCost=" + realCostSentToClient
                    + ", spoofed=" + spoofedCost);
        }
    }
}
