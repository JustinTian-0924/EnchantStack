package basementhost.randomchad.display;

import org.bukkit.entity.HumanEntity;

public interface AnvilCostDisplayService {
    void showCost(HumanEntity viewer, int realCost, int clientDisplayedCost, int rawExperienceCost);
}
