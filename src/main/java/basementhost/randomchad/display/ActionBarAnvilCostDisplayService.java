package basementhost.randomchad.display;

import basementhost.randomchad.config.EnchantStackSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.HumanEntity;

/**
 * Legacy fallback display service kept for compatibility with earlier Phase 5 code.
 * The active implementation is PlayerAnvilCostDisplayService, which supports i18n and payment-mode-specific messages.
 */
public final class ActionBarAnvilCostDisplayService implements AnvilCostDisplayService {

    private final EnchantStackSettings settings;

    public ActionBarAnvilCostDisplayService(EnchantStackSettings settings) {
        this.settings = settings;
    }

    @Override
    public void showCost(HumanEntity viewer, int realCost, int clientDisplayedCost, int rawExperienceCost) {
        if (!settings.displayCostMessageEnabled()) {
            return;
        }

        if (realCost < settings.displayCostMessageThreshold()) {
            return;
        }

        String rawMessage = "&e[EnchantStack] Cost: &6{cost} &elevels &7(UI shows {display-cost})"
                .replace("{cost}", Integer.toString(realCost))
                .replace("{display-cost}", Integer.toString(clientDisplayedCost));

        Component message = LegacyComponentSerializer.legacyAmpersand().deserialize(rawMessage);
        viewer.sendActionBar(message);
    }
}
