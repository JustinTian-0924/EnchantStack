package basementhost.randomchad.protocol;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

public final class ProtocolLibAnvilCostPacketAdapter {

    private static final int ANVIL_REPAIR_COST_PROPERTY_ID = 0;

    private final EnchantStackPlugin plugin;
    private ProtocolManager protocolManager;
    private PacketAdapter packetAdapter;
    private boolean registered;

    public ProtocolLibAnvilCostPacketAdapter(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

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
        plugin.getLogger().info("ProtocolLib anvil cost packet adapter enabled.");
    }

    public void unregister() {
        if (!registered || protocolManager == null || packetAdapter == null) {
            return;
        }

        protocolManager.removePacketListener(packetAdapter);
        registered = false;
        plugin.getLogger().info("ProtocolLib anvil cost packet adapter disabled.");
    }

    private void rewriteAnvilCostPacket(PacketEvent event) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.enabled() || !settings.protocolCostSpoofEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        if (player == null || player.getOpenInventory().getTopInventory().getType() != InventoryType.ANVIL) {
            return;
        }

        PacketContainer packet = event.getPacket();
        PacketCostAccessor accessor = resolveCostAccessor(packet);
        if (accessor == null) {
            return;
        }

        if (accessor.propertyId() != ANVIL_REPAIR_COST_PROPERTY_ID) {
            return;
        }

        int realCostSentToClient = accessor.value();
        if (realCostSentToClient < settings.protocolCostSpoofThreshold()) {
            return;
        }

        int spoofedCost = Math.max(1, Math.min(39, settings.protocolSpoofedRepairCost()));
        accessor.write(spoofedCost);

        if (settings.debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] Spoofed anvil UI cost packet for "
                    + player.getName()
                    + ": realClientPacketCost=" + realCostSentToClient
                    + ", spoofed=" + spoofedCost);
        }
    }

    private PacketCostAccessor resolveCostAccessor(PacketContainer packet) {
        // Some mappings expose WINDOW_DATA/ContainerSetData as shorts: property id + value.
        if (packet.getShorts().size() >= 2) {
            return new ShortCostAccessor(packet);
        }

        // Older or remapped ProtocolLib versions may expose window id, property id, value as integers.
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
