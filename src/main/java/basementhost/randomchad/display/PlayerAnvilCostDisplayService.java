package basementhost.randomchad.display;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.util.MinecraftExperience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerAnvilCostDisplayService implements AnvilCostDisplayService {

    private final EnchantStackPlugin plugin;
    private final Map<UUID, LastNotice> lastNotices = new HashMap<>();

    public PlayerAnvilCostDisplayService(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void showCost(HumanEntity viewer, int realCost, int clientDisplayedCost) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || !settings.displayCostMessageEnabled()) {
            return;
        }

        if (realCost < settings.displayCostMessageThreshold()) {
            return;
        }

        if (!(viewer instanceof Player player)) {
            return;
        }

        int playerTotalXp = MinecraftExperience.getTotalExperience(player);
        int xpCost = MinecraftExperience.totalExperienceAtLevel(realCost);
        int afterTotalXp = Math.max(0, playerTotalXp - xpCost);
        MinecraftExperience.LevelProgress afterProgress = MinecraftExperience.fromTotalExperience(afterTotalXp);

        long now = System.currentTimeMillis();
        LastNotice lastNotice = lastNotices.get(player.getUniqueId());
        String key = realCost + ":" + clientDisplayedCost + ":" + player.getLevel() + ":" + playerTotalXp + ":" + settings.experiencePaymentMode();

        if (lastNotice != null
                && lastNotice.key().equals(key)
                && now - lastNotice.sentAtMillis() < settings.displayCostMessageCooldownMillis()) {
            return;
        }

        lastNotices.put(player.getUniqueId(), new LastNotice(key, now));

        String rawMessage = settings.displayCostMessage()
                .replace("{cost}", Integer.toString(realCost))
                .replace("{display-cost}", Integer.toString(clientDisplayedCost))
                .replace("{payment-mode}", settings.experiencePaymentMode())
                .replace("{player-level}", Integer.toString(player.getLevel()))
                .replace("{player-total-xp}", Integer.toString(playerTotalXp))
                .replace("{xp-cost}", Integer.toString(xpCost))
                .replace("{after-total-xp}", Integer.toString(afterTotalXp))
                .replace("{after-level}", Integer.toString(afterProgress.level()))
                .replace("{after-level-exp}", Integer.toString(afterProgress.experienceIntoLevel()))
                .replace("{after-level-next-exp}", Integer.toString(afterProgress.experienceToNextLevel()))
                .replace("{required-more}", Integer.toString(Math.max(0, realCost - player.getLevel())))
                .replace("{required-more-xp}", Integer.toString(Math.max(0, xpCost - playerTotalXp)))
                .replace("{can-afford}", canAfford(player, realCost, xpCost, playerTotalXp, settings) ? "yes" : "no");

        Component message = LegacyComponentSerializer.legacyAmpersand().deserialize(rawMessage);
        String mode = settings.displayCostMessageMode();

        if (mode.equals("actionbar") || mode.equals("both")) {
            player.sendActionBar(message);
        }

        if (mode.equals("chat") || mode.equals("both")) {
            player.sendMessage(message);
        }
    }

    private boolean canAfford(
            Player player,
            int realCost,
            int xpCost,
            int playerTotalXp,
            EnchantStackSettings settings
    ) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return true;
        }

        if (settings.rawExperiencePaymentEnabled()) {
            return playerTotalXp >= xpCost;
        }

        return player.getLevel() >= realCost;
    }

    private record LastNotice(String key, long sentAtMillis) {
    }
}
