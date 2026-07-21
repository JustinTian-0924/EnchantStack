package basementhost.randomchad.protocol;

import basementhost.randomchad.EnchantStackPlugin;
import org.bukkit.plugin.PluginManager;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/**
 * Selects exactly one packet library at runtime.
 *
 * Concrete provider classes are loaded by name so the JVM never needs to
 * resolve classes belonging to an absent optional dependency.
 */
public final class PacketProviderFactory {

    private static final String PACKET_EVENTS_PLUGIN = "packetevents";
    private static final String PROTOCOL_LIB_PLUGIN = "ProtocolLib";

    private static final String PACKET_EVENTS_PROVIDER =
            "basementhost.randomchad.protocol.packetevents.PacketEventsPacketProvider";
    private static final String PROTOCOL_LIB_PROVIDER =
            "basementhost.randomchad.protocol.protocollib.ProtocolLibPacketProvider";

    private PacketProviderFactory() {
    }

    public static AnvilPacketProvider createAndRegister(
            EnchantStackPlugin plugin,
            AnvilWindowTracker windowTracker
    ) {
        PluginManager pluginManager = plugin.getServer().getPluginManager();

        if (pluginManager.isPluginEnabled(PACKET_EVENTS_PLUGIN)) {
            AnvilPacketProvider provider = tryCreateAndRegister(
                    plugin,
                    windowTracker,
                    PACKET_EVENTS_PROVIDER,
                    "PacketEvents"
            );
            if (provider != null) {
                return provider;
            }
        }

        if (pluginManager.isPluginEnabled(PROTOCOL_LIB_PLUGIN)) {
            AnvilPacketProvider provider = tryCreateAndRegister(
                    plugin,
                    windowTracker,
                    PROTOCOL_LIB_PROVIDER,
                    "ProtocolLib"
            );
            if (provider != null) {
                return provider;
            }
        }

        return null;
    }

    private static AnvilPacketProvider tryCreateAndRegister(
            EnchantStackPlugin plugin,
            AnvilWindowTracker windowTracker,
            String providerClassName,
            String providerName
    ) {
        AnvilPacketProvider provider = null;

        try {
            Class<?> rawClass = Class.forName(
                    providerClassName,
                    true,
                    plugin.getClass().getClassLoader()
            );

            if (!AnvilPacketProvider.class.isAssignableFrom(rawClass)) {
                throw new IllegalStateException(providerClassName
                        + " does not implement AnvilPacketProvider.");
            }

            Constructor<?> constructor = rawClass.getConstructor(
                    EnchantStackPlugin.class,
                    AnvilWindowTracker.class
            );

            provider = (AnvilPacketProvider) constructor.newInstance(plugin, windowTracker);
            provider.register();

            plugin.getLogger().info("Using " + provider.name() + " as the packet provider.");
            return provider;
        } catch (Throwable throwable) {
            if (provider != null) {
                try {
                    provider.unregister();
                } catch (Throwable ignored) {
                    // The original provider startup failure is more useful.
                }
            }

            Throwable cause = unwrap(throwable);
            plugin.getLogger().warning(providerName
                    + " was detected but its EnchantStack provider could not start: "
                    + cause.getClass().getSimpleName()
                    + ": " + safeMessage(cause));
            return null;
        }
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current instanceof InvocationTargetException
                && ((InvocationTargetException) current).getCause() != null) {
            current = ((InvocationTargetException) current).getCause();
        }
        return current;
    }

    private static String safeMessage(Throwable throwable) {
        String message = throwable.getMessage();
        return message == null || message.isBlank() ? "no additional details" : message;
    }
}
