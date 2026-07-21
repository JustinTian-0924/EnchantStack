package basementhost.randomchad.protocol;

import org.bukkit.entity.Player;

/**
 * Provides the packet operations EnchantStack needs without exposing a
 * specific packet library to the rest of the plugin.
 */
public interface AnvilPacketProvider {

    String name();

    void register();

    void unregister();

    void sendInstantBuild(Player player, boolean instantBuild);
}
