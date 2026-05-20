package basementhost.randomchad.display;

import basementhost.randomchad.config.EnchantStackSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.HumanEntity;

public final class ActionBarAnvilCostDisplayService implements AnvilCostDisplayService {

    private final EnchantStackSettings settings;

    public ActionBarAnvilCostDisplayService(EnchantStackSettings settings) {
        this.settings = settings;
    }

    @Override
    public void showCost(HumanEntity viewer, int realCost, int clientDisplayedCost) {
        if (!settings.displayCostMessageEnabled()) {
            return;
        }

        if (realCost < settings.displayCostMessageThreshold()) {
            return;
        }

        String rawMessage = settings.displayCostMessage()
                .replace("{cost}", Integer.toString(realCost))
                .replace("{display-cost}", Integer.toString(clientDisplayedCost));

        Component message = LegacyComponentSerializer.legacyAmpersand().deserialize(rawMessage);
        viewer.sendActionBar(message);
    }
}
