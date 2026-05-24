package basementhost.randomchad.display;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.CostBreakdown;
import basementhost.randomchad.util.MinecraftExperience;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class PlayerAnvilCostDisplayService implements AnvilCostDisplayService {

    private final EnchantStackPlugin plugin;
    private final Map<UUID, LastNotice> lastNotices = new HashMap<>();

    public PlayerAnvilCostDisplayService(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void showCost(HumanEntity viewer, int realCost, int clientDisplayedCost, int rawExperienceCost) {
        CostBreakdown synthetic = new CostBreakdown(
                realCost,
                0,
                0,
                0,
                0,
                0,
                rawExperienceCost,
                Math.max(1, realCost)
        );
        showCost(viewer, synthetic, clientDisplayedCost);
    }

    public void showCost(HumanEntity viewer, CostBreakdown cost, int clientDisplayedCost) {
        EnchantStackSettings settings = plugin.settings();
        if (settings == null || cost == null || !settings.displayCostMessageEnabled()) {
            return;
        }

        if (cost.finalCost() < settings.displayCostMessageThreshold()
                && cost.originalFinalCost() < settings.displayCostMessageThreshold()) {
            return;
        }

        if (!(viewer instanceof Player player)) {
            return;
        }

        int realCost = cost.finalCost();
        int playerTotalXp = MinecraftExperience.getTotalExperience(player);
        int xpCost = Math.max(0, cost.rawExperienceCost());
        boolean rawPayment = settings.rawExperiencePaymentEnabled();

        int afterTotalXp = rawPayment
                ? Math.max(0, playerTotalXp - xpCost)
                : Math.max(0, MinecraftExperience.totalExperienceAtLevel(Math.max(0, player.getLevel() - realCost)));

        MinecraftExperience.LevelProgress afterProgress = MinecraftExperience.fromTotalExperience(afterTotalXp);
        int afterVanillaLevel = Math.max(0, player.getLevel() - realCost);

        long now = System.currentTimeMillis();
        LastNotice lastNotice = lastNotices.get(player.getUniqueId());
        String key = realCost + ":" + clientDisplayedCost + ":" + xpCost + ":" + player.getLevel()
                + ":" + playerTotalXp + ":" + settings.experiencePaymentMode()
                + ":" + cost.anvilDiscountApplied() + ":" + cost.anvilDiscountPercent();

        if (lastNotice != null
                && lastNotice.key().equals(key)
                && now - lastNotice.sentAtMillis() < settings.displayCostMessageCooldownMillis()) {
            return;
        }

        lastNotices.put(player.getUniqueId(), new LastNotice(key, now));

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("cost", Integer.toString(realCost));
        placeholders.put("original-cost", Integer.toString(cost.originalFinalCost()));
        placeholders.put("display-cost", Integer.toString(clientDisplayedCost));
        placeholders.put("payment-mode", settings.experiencePaymentMode());
        placeholders.put("player-level", Integer.toString(player.getLevel()));
        placeholders.put("player-total-xp", Integer.toString(playerTotalXp));
        placeholders.put("xp-cost", Integer.toString(xpCost));
        placeholders.put("original-xp-cost", Integer.toString(cost.originalRawExperienceCost()));
        placeholders.put("after-total-xp", Integer.toString(afterTotalXp));
        placeholders.put("after-level", Integer.toString(rawPayment ? afterProgress.level() : afterVanillaLevel));
        placeholders.put("after-level-exp", Integer.toString(rawPayment ? afterProgress.experienceIntoLevel() : 0));
        placeholders.put("after-level-next-exp", Integer.toString(rawPayment ? afterProgress.experienceToNextLevel() : MinecraftExperience.experienceToNextLevel(afterVanillaLevel)));
        placeholders.put("required-more", Integer.toString(Math.max(0, realCost - player.getLevel())));
        placeholders.put("required-more-xp", Integer.toString(Math.max(0, xpCost - playerTotalXp)));
        placeholders.put("discount-applied", plugin.language().raw(cost.anvilDiscountApplied() ? "general.yes" : "general.no"));
        placeholders.put("discount-source", cost.anvilDiscountSource());
        placeholders.put("discount-trait", formatDouble(cost.anvilDiscountTraitValue(), 2));
        placeholders.put("discount-percent", formatDouble(cost.anvilDiscountPercent(), 2));

        boolean canAfford = canAfford(player, realCost, xpCost, playerTotalXp, settings);
        placeholders.put("can-afford", plugin.language().raw(canAfford ? "general.yes" : "general.no"));

        String languagePath = rawPayment
                ? "display.cost.raw-experience"
                : "display.cost.vanilla-levels";

        Component message = plugin.language().component(languagePath, placeholders);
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

    private String formatDouble(double value, int decimals) {
        int safeDecimals = Math.max(0, Math.min(6, decimals));
        return String.format(Locale.ROOT, "% .".replace(" ", "") + safeDecimals + "f", value);
    }

    private record LastNotice(String key, long sentAtMillis) {
    }
}
