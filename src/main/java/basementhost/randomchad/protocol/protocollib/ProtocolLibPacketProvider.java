package basementhost.randomchad.protocol.protocollib;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.protocol.AnvilPacketProvider;
import basementhost.randomchad.protocol.AnvilWindowTracker;
import basementhost.randomchad.util.InvulnerabilityUtil;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import org.bukkit.entity.Player;

public final class ProtocolLibPacketProvider implements AnvilPacketProvider {

    private static final int ANVIL_REPAIR_COST_PROPERTY_ID = 0;

    private final EnchantStackPlugin plugin;
    private final AnvilWindowTracker windowTracker;

    private ProtocolManager protocolManager;
    private PacketAdapter packetAdapter;
    private boolean registered;

    public ProtocolLibPacketProvider(
            EnchantStackPlugin plugin,
            AnvilWindowTracker windowTracker
    ) {
        this.plugin = plugin;
        this.windowTracker = windowTracker;
    }

    @Override
    public String name() {
        return "ProtocolLib";
    }

    @Override
    public void register() {
        if (registered) {
            return;
        }

        protocolManager = ProtocolLibrary.getProtocolManager();
        packetAdapter = new PacketAdapter(
                plugin,
                ListenerPriority.NORMAL,
                PacketType.Play.Server.WINDOW_DATA
        ) {
            @Override
            public void onPacketSending(PacketEvent event) {
                rewriteAnvilCostPacket(event);
            }
        };

        protocolManager.addPacketListener(packetAdapter);
        registered = true;
    }

    @Override
    public void unregister() {
        if (!registered || protocolManager == null || packetAdapter == null) {
            return;
        }

        protocolManager.removePacketListener(packetAdapter);
        packetAdapter = null;
        protocolManager = null;
        registered = false;
    }

    @Override
    public void sendInstantBuild(Player player, boolean instantBuild) {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.ABILITIES);

        packet.getBooleans().write(0, InvulnerabilityUtil.isInvulnerableToGenericDamage(player));
        packet.getBooleans().write(1, player.isFlying());
        packet.getBooleans().write(2, player.getAllowFlight());
        packet.getBooleans().write(3, instantBuild);
        packet.getFloat().write(0, player.getFlySpeed() / 2.0F);
        packet.getFloat().write(1, player.getWalkSpeed() / 2.0F);

        ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet);
    }

    private void rewriteAnvilCostPacket(PacketEvent event) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled() || !settings.protocolCostSpoofEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        if (player == null || !windowTracker.isViewingAnvil(player.getUniqueId())) {
            return;
        }

        PacketCostAccessor accessor = resolveCostAccessor(event.getPacket());
        if (accessor == null || accessor.propertyId() != ANVIL_REPAIR_COST_PROPERTY_ID) {
            return;
        }

        int realCostSentToClient = accessor.value();
        if (realCostSentToClient < settings.protocolCostSpoofThreshold()) {
            return;
        }

        int spoofedCost = Math.max(1, Math.min(39, settings.protocolSpoofedRepairCost()));
        accessor.write(spoofedCost);
        logSpoof(player, realCostSentToClient, spoofedCost);
    }

    private void logSpoof(Player player, int realCost, int spoofedCost) {
        EnchantStackSettings settings = plugin.settings();
        if (settings != null && settings.debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] ProtocolLib spoofed anvil UI cost for "
                    + player.getName()
                    + ": realClientPacketCost=" + realCost
                    + ", spoofed=" + spoofedCost);
        }
    }

    private PacketCostAccessor resolveCostAccessor(PacketContainer packet) {
        if (packet.getShorts().size() >= 2) {
            return new ShortCostAccessor(packet);
        }

        if (packet.getIntegers().size() >= 3) {
            return new IntegerCostAccessor(packet);
        }

        return null;
    }

    private interface PacketCostAccessor {
        int propertyId();

        int value();

        void write(int value);
    }

    private static final class ShortCostAccessor implements PacketCostAccessor {
        private final PacketContainer packet;

        private ShortCostAccessor(PacketContainer packet) {
            this.packet = packet;
        }

        @Override
        public int propertyId() {
            return packet.getShorts().read(0);
        }

        @Override
        public int value() {
            return packet.getShorts().read(1);
        }

        @Override
        public void write(int value) {
            packet.getShorts().write(1, (short) value);
        }
    }

    private static final class IntegerCostAccessor implements PacketCostAccessor {
        private final PacketContainer packet;

        private IntegerCostAccessor(PacketContainer packet) {
            this.packet = packet;
        }

        @Override
        public int propertyId() {
            return packet.getIntegers().read(1);
        }

        @Override
        public int value() {
            return packet.getIntegers().read(2);
        }

        @Override
        public void write(int value) {
            packet.getIntegers().write(2, value);
        }
    }
}
